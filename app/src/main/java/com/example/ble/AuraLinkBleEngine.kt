package com.example.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.example.model.LocalDevicePulse
import com.example.model.NearbyDevicePulse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AuraLinkBleEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val _isBluetoothEnabled = MutableStateFlow(isAdapterEnabled())
    val isBluetoothEnabled: StateFlow<Boolean> = _isBluetoothEnabled.asStateFlow()

    private val _isAdvertising = MutableStateFlow(false)
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _bleStatusMessage = MutableStateFlow<String?>(null)
    val bleStatusMessage: StateFlow<String?> = _bleStatusMessage.asStateFlow()

    private val _currentBroadcastBleName = MutableStateFlow("M-B085-W-MA-AC-Mi Teléfono")
    val currentBroadcastBleName: StateFlow<String> = _currentBroadcastBleName.asStateFlow()

    private val deviceMap = LinkedHashMap<String, NearbyDevicePulse>()
    private val _nearbyDevices = MutableStateFlow<List<NearbyDevicePulse>>(emptyList())
    val nearbyDevices: StateFlow<List<NearbyDevicePulse>> = _nearbyDevices.asStateFlow()

    private var lastEncodedSignature: String? = null
    private var originalAdapterName: String? = null
    private var pruneJob: Job? = null
    private var stateReceiverRegistered = false

    private val btStateReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    val enabled = state == BluetoothAdapter.STATE_ON
                    _isBluetoothEnabled.value = enabled
                    if (!enabled) {
                        _isAdvertising.value = false
                        _isSearching.value = false
                        lastEncodedSignature = null
                        _bleStatusMessage.value = "Enciende Bluetooth para conectar automáticamente"
                    } else {
                        _bleStatusMessage.value = null
                    }
                }
            }
        }

    private val advertiseCallback =
        object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                _isAdvertising.value = true
                _bleStatusMessage.value = null
            }

            override fun onStartFailure(errorCode: Int) {
                _isAdvertising.value = false
                _bleStatusMessage.value =
                    when (errorCode) {
                        ADVERTISE_FAILED_DATA_TOO_LARGE -> "Paquete BLE excedió 31 bytes"
                        ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "Demasiados transmisores BLE activos"
                        ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "Hardware no soporta transmisión BLE"
                        else -> "Error BLE ($errorCode)"
                    }
            }
        }

    private val scanCallback =
        object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                handleScanResult(result)
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach { handleScanResult(it) }
            }

            override fun onScanFailed(errorCode: Int) {
                _isSearching.value = false
                _bleStatusMessage.value = "No se pudo buscar cerca ($errorCode)"
            }
        }

    init {
        registerBluetoothReceiver()
    }

    fun refreshBluetoothState() {
        _isBluetoothEnabled.value = isAdapterEnabled()
    }

    fun hasBlePermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hasPerm(Manifest.permission.BLUETOOTH_SCAN) &&
                hasPerm(Manifest.permission.BLUETOOTH_ADVERTISE) &&
                hasPerm(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            hasPerm(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    @SuppressLint("MissingPermission")
    fun startOrUpdateAdvertisingSequence(
        pulse: LocalDevicePulse,
        sequenceIndex: Int,
        renameAdapter: Boolean,
    ) {
        val bleName = BleProtocol.buildBleName(pulse)
        _currentBroadcastBleName.value = bleName

        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _isBluetoothEnabled.value = false
            _isAdvertising.value = false
            _bleStatusMessage.value = "Enciende Bluetooth para compartir automáticamente"
            return
        }
        _isBluetoothEnabled.value = true

        if (!hasAdvertisePermission()) {
            _bleStatusMessage.value = "Falta permiso de Bluetooth"
            return
        }

        val advertiser: BluetoothLeAdvertiser? = adapter.bluetoothLeAdvertiser
        if (advertiser == null) {
            _isAdvertising.value = false
            _bleStatusMessage.value = "Hardware no compatible con transmisión BLE"
            return
        }

        val serviceData =
            if (sequenceIndex % 2 == 0) BleProtocol.encodeSequenceFrame1(pulse)
            else BleProtocol.encodeSequenceFrame2(pulse)

        val signature = "$bleName|${sequenceIndex % 2}|${serviceData.joinToString(",")}"
        if (signature == lastEncodedSignature && _isAdvertising.value) {
            return
        }
        lastEncodedSignature = signature

        if (renameAdapter && hasConnectPermission()) {
            try {
                if (originalAdapterName == null) {
                    originalAdapterName = adapter.name
                }
                if (adapter.name != bleName) {
                    adapter.name = bleName
                }
            } catch (_: SecurityException) {
            } catch (_: Exception) {
            }
        }

        try {
            advertiser.stopAdvertising(advertiseCallback)
        } catch (_: Exception) {
        }

        val settings =
            AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                .setConnectable(false)
                .setTimeout(0)
                .build()

        val advertiseData =
            AdvertiseData.Builder()
                .setIncludeDeviceName(false)
                .setIncludeTxPowerLevel(false)
                .addServiceUuid(BleProtocol.SERVICE_UUID)
                .addServiceData(BleProtocol.SERVICE_UUID, serviceData)
                .build()

        val scanResponse =
            AdvertiseData.Builder()
                .setIncludeDeviceName(true)
                .build()

        try {
            advertiser.startAdvertising(settings, advertiseData, scanResponse, advertiseCallback)
        } catch (_: SecurityException) {
            _isAdvertising.value = false
            _bleStatusMessage.value = "Permiso Bluetooth denegado"
        } catch (e: Exception) {
            _isAdvertising.value = false
            _bleStatusMessage.value = "Error BLE: ${e.message ?: "desconocido"}"
        }
    }

    @SuppressLint("MissingPermission")
    fun stopAdvertising() {
        lastEncodedSignature = null
        val adapter = bluetoothAdapter
        if (adapter != null && hasAdvertisePermission()) {
            try {
                adapter.bluetoothLeAdvertiser?.stopAdvertising(advertiseCallback)
            } catch (_: Exception) {
            }
        }
        if (adapter != null && originalAdapterName != null && hasConnectPermission()) {
            try {
                adapter.name = originalAdapterName
            } catch (_: Exception) {
            } finally {
                originalAdapterName = null
            }
        }
        _isAdvertising.value = false
    }

    @SuppressLint("MissingPermission")
    fun startSearching() {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _isBluetoothEnabled.value = false
            _isSearching.value = false
            return
        }
        _isBluetoothEnabled.value = true

        if (!hasScanPermission() || _isSearching.value) return

        val scanner = adapter.bluetoothLeScanner ?: return
        val settings =
            ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .setReportDelay(0)
                .build()

        try {
            scanner.startScan(null, settings, scanCallback)
            _isSearching.value = true
            _bleStatusMessage.value = null
            startPruningLoop()
        } catch (_: Exception) {
            _isSearching.value = false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopSearching() {
        pruneJob?.cancel()
        pruneJob = null
        val adapter = bluetoothAdapter
        if (adapter != null && hasScanPermission()) {
            try {
                adapter.bluetoothLeScanner?.stopScan(scanCallback)
            } catch (_: Exception) {
            }
        }
        _isSearching.value = false
    }

    @SuppressLint("MissingPermission")
    private fun handleScanResult(result: ScanResult) {
        val record = result.scanRecord ?: return
        val address = result.device?.address ?: return
        val rawName =
            record.deviceName ?: run {
                if (hasConnectPermission()) {
                    try {
                        result.device?.name
                    } catch (_: SecurityException) {
                        null
                    }
                } else {
                    null
                }
            }

        val serviceBytes = record.getServiceData(BleProtocol.SERVICE_UUID)
        val previous = synchronized(deviceMap) { deviceMap[address] }

        val parsed =
            if (serviceBytes != null) {
                BleProtocol.decodeFromServiceData(
                    data = serviceBytes,
                    rawDeviceName = rawName,
                    deviceAddress = address,
                    rssi = result.rssi,
                    existingDevice = previous,
                )
            } else if (!rawName.isNullOrBlank() && rawName.startsWith("M-B")) {
                BleProtocol.decodeFromBleName(
                    bleName = rawName,
                    deviceAddress = address,
                    rssi = result.rssi,
                )
            } else {
                null
            }

        if (parsed != null) {
            var shouldVibrate = false
            synchronized(deviceMap) {
                val prev = deviceMap[parsed.id]
                val smoothedRssi =
                    if (prev != null) ((prev.rssi * 2 + parsed.rssi) / 3) else parsed.rssi
                val now = System.currentTimeMillis()
                val greetingTimestamp =
                    if (prev != null && parsed.pingCounter != prev.pingCounter && parsed.pingCounter > 0) {
                        shouldVibrate = true
                        now
                    } else {
                        prev?.receivedGreetingAtMillis ?: 0L
                    }
                deviceMap[parsed.id] =
                    parsed.copy(
                        rssi = smoothedRssi,
                        receivedGreetingAtMillis = greetingTimestamp,
                    )
                _nearbyDevices.value = deviceMap.values.sortedByDescending { it.rssi }
            }
            if (shouldVibrate) {
                triggerGentleGreetingVibration()
            }
        }
    }

    private fun triggerGentleGreetingVibration() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(140L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createOneShot(140L, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(140L)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun startPruningLoop() {
        pruneJob?.cancel()
        pruneJob =
            scope.launch {
                while (isActive) {
                    delay(4000L)
                    val cutoff = System.currentTimeMillis() - 22_000L
                    synchronized(deviceMap) {
                        val removed = deviceMap.entries.removeIf { it.value.lastSeenMillis < cutoff }
                        if (removed) {
                            _nearbyDevices.value = deviceMap.values.sortedByDescending { it.rssi }
                        }
                    }
                }
            }
    }

    private fun registerBluetoothReceiver() {
        if (stateReceiverRegistered) return
        stateReceiverRegistered = true
        context.registerReceiver(btStateReceiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
    }

    private fun isAdapterEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    private fun hasPerm(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun hasAdvertisePermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) hasPerm(Manifest.permission.BLUETOOTH_ADVERTISE)
        else true

    private fun hasScanPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) hasPerm(Manifest.permission.BLUETOOTH_SCAN)
        else hasPerm(Manifest.permission.ACCESS_FINE_LOCATION)

    private fun hasConnectPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) hasPerm(Manifest.permission.BLUETOOTH_CONNECT)
        else true
}
