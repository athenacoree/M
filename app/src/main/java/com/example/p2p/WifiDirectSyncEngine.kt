package com.example.p2p

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.NetworkInfo
import android.net.wifi.WpsInfo
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.net.wifi.p2p.nsd.WifiP2pDnsSdServiceInfo
import android.net.wifi.p2p.nsd.WifiP2pDnsSdServiceRequest
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.ble.BleProtocol
import com.example.model.AmbientLightState
import com.example.model.AppActivity
import com.example.model.ConnectionChannel
import com.example.model.HeadphoneType
import com.example.model.InAppAction
import com.example.model.LocalDevicePulse
import com.example.model.MobileNetworkGen
import com.example.model.MoodTag
import com.example.model.MotionState
import com.example.model.MusicStatus
import com.example.model.NearbyDevicePulse
import com.example.model.NetworkType
import com.example.model.RingerModeState
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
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

enum class WifiDirectState(val displayName: String) {
    IDLE("En espera"),
    DISCOVERING("Buscando enlace P2P"),
    CONNECTING("Conectando por Wi-Fi Direct"),
    CONNECTED("Conectado por Wi-Fi Direct"),
    UNAVAILABLE("Wi-Fi Direct apagado"),
}

class WifiDirectSyncEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val manager = context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private var channel: WifiP2pManager.Channel? = null

    private val _state = MutableStateFlow(WifiDirectState.IDLE)
    val state: StateFlow<WifiDirectState> = _state.asStateFlow()

    private val _p2pPeerPulse = MutableStateFlow<NearbyDevicePulse?>(null)
    val p2pPeerPulse: StateFlow<NearbyDevicePulse?> = _p2pPeerPulse.asStateFlow()

    private var isStarted = false
    private var receiverRegistered = false
    private var latestLocalPulse = LocalDevicePulse()
    private val discoveredMDevices = mutableSetOf<String>()
    private var connectAttemptedFor = mutableSetOf<String>()
    @Volatile private var lastConnectAttemptMillis = 0L
    private var socketJob: Job? = null
    @Volatile private var activeServerSocket: ServerSocket? = null
    @Volatile private var activeClientSocket: Socket? = null
    private var discoveryLoopJob: Job? = null

    private val p2pReceiver =
        object : BroadcastReceiver() {
            @SuppressLint("MissingPermission")
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                        val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                        if (state != WifiP2pManager.WIFI_P2P_STATE_ENABLED) {
                            _state.value = WifiDirectState.UNAVAILABLE
                            closeSocket()
                        } else if (isStarted && _state.value == WifiDirectState.UNAVAILABLE) {
                            _state.value = WifiDirectState.DISCOVERING
                        }
                    }

                    WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                        if (hasWifiDirectPermission()) {
                            manager?.requestPeers(channel) { peers ->
                                val match =
                                    peers.deviceList.firstOrNull { device ->
                                        discoveredMDevices.contains(device.deviceAddress) ||
                                            device.deviceName?.startsWith("M-B") == true
                                    }
                                if (match != null && !connectAttemptedFor.contains(match.deviceAddress)) {
                                    connectAttemptedFor.add(match.deviceAddress)
                                    connectToPeer(match.deviceAddress)
                                }
                            }
                        }
                    }

                    WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                        @Suppress("DEPRECATION")
                        val networkInfo =
                            intent.getParcelableExtra<NetworkInfo>(WifiP2pManager.EXTRA_NETWORK_INFO)
                        if (networkInfo?.isConnected == true) {
                            manager?.requestConnectionInfo(channel) { info ->
                                if (info != null && info.groupFormed) {
                                    startSocketSession(info)
                                }
                            }
                        } else {
                            closeSocket()
                            _p2pPeerPulse.value = null
                            connectAttemptedFor.clear()
                            if (isStarted) _state.value = WifiDirectState.DISCOVERING
                        }
                    }
                }
            }
        }

    fun updateLocalPulse(pulse: LocalDevicePulse) {
        latestLocalPulse = pulse
    }

    fun hasWifiDirectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (isStarted) return
        val mgr = manager ?: return
        if (!hasWifiDirectPermission()) {
            _state.value = WifiDirectState.IDLE
            return
        }
        isStarted = true
        channel = mgr.initialize(context, Looper.getMainLooper(), null)
        registerReceiver()
        registerLocalDnsService()
        startServiceDiscoveryLoop()
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        discoveryLoopJob?.cancel()
        discoveryLoopJob = null
        closeSocket()
        _p2pPeerPulse.value = null
        _state.value = WifiDirectState.IDLE
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(p2pReceiver)
            } catch (_: Exception) {
            }
            receiverRegistered = false
        }
        try {
            manager?.clearLocalServices(channel, null)
            manager?.clearServiceRequests(channel, null)
            manager?.stopPeerDiscovery(channel, null)
        } catch (_: Exception) {
        }
    }

    private fun registerReceiver() {
        if (receiverRegistered) return
        val filter =
            IntentFilter().apply {
                addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
            }
        context.registerReceiver(p2pReceiver, filter)
        receiverRegistered = true
    }

    @SuppressLint("MissingPermission")
    private fun registerLocalDnsService() {
        val mgr = manager ?: return
        val ch = channel ?: return
        val record = mapOf("app" to "M", "port" to P2P_PORT.toString())
        val serviceInfo = WifiP2pDnsSdServiceInfo.newInstance("_m_pulse", "_m_pulse._tcp", record)
        mgr.addLocalService(ch, serviceInfo, null)

        mgr.setDnsSdResponseListeners(
            ch,
            { instanceName, _, srcDevice ->
                if (instanceName == "_m_pulse" && srcDevice != null) {
                    discoveredMDevices.add(srcDevice.deviceAddress)
                    if (!connectAttemptedFor.contains(srcDevice.deviceAddress)) {
                        connectAttemptedFor.add(srcDevice.deviceAddress)
                        connectToPeer(srcDevice.deviceAddress)
                    }
                }
            },
            { _, _, _ -> },
        )
    }

    @SuppressLint("MissingPermission")
    private fun startServiceDiscoveryLoop() {
        discoveryLoopJob?.cancel()
        discoveryLoopJob =
            scope.launch {
                val mgr = manager ?: return@launch
                val ch = channel ?: return@launch
                while (isActive) {
                    if (_state.value == WifiDirectState.CONNECTING &&
                        System.currentTimeMillis() - lastConnectAttemptMillis > 25_000L
                    ) {
                        connectAttemptedFor.clear()
                        _state.value = WifiDirectState.DISCOVERING
                    }
                    if (_state.value != WifiDirectState.CONNECTED &&
                        _state.value != WifiDirectState.CONNECTING && hasWifiDirectPermission()
                    ) {
                        _state.value = WifiDirectState.DISCOVERING
                        val request = WifiP2pDnsSdServiceRequest.newInstance()
                        mgr.clearServiceRequests(ch, object : WifiP2pManager.ActionListener {
                            override fun onSuccess() {
                                mgr.addServiceRequest(ch, request, object : WifiP2pManager.ActionListener {
                                    override fun onSuccess() {
                                        mgr.discoverServices(ch, null)
                                    }

                                    override fun onFailure(reason: Int) = Unit
                                })
                            }

                            override fun onFailure(reason: Int) = Unit
                        })
                        mgr.discoverPeers(ch, null)
                    }
                    delay(20_000L)
                }
            }
    }

    @SuppressLint("MissingPermission")
    private fun connectToPeer(deviceAddress: String) {
        val mgr = manager ?: return
        val ch = channel ?: return
        if (!hasWifiDirectPermission()) return
        _state.value = WifiDirectState.CONNECTING
        lastConnectAttemptMillis = System.currentTimeMillis()
        val config =
            WifiP2pConfig().apply {
                this.deviceAddress = deviceAddress
                wps.setup = WpsInfo.PBC
            }
        mgr.connect(ch, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() = Unit
            override fun onFailure(reason: Int) {
                connectAttemptedFor.remove(deviceAddress)
                if (isStarted) _state.value = WifiDirectState.DISCOVERING
            }
        })
    }

    private fun startSocketSession(info: WifiP2pInfo) {
        closeSocket()
        socketJob =
            scope.launch {
                _state.value = WifiDirectState.CONNECTED
                while (isActive) {
                    var serverSocket: ServerSocket? = null
                    var socket: Socket? = null
                    try {
                        if (info.isGroupOwner) {
                            serverSocket = ServerSocket(P2P_PORT)
                            activeServerSocket = serverSocket
                            socket = serverSocket.accept()
                        } else {
                            delay(600L)
                            socket = Socket()
                            activeClientSocket = socket
                            socket.connect(
                                InetSocketAddress(info.groupOwnerAddress.hostAddress, P2P_PORT),
                                4000,
                            )
                        }
                        val activeSocket = socket ?: continue
                        activeClientSocket = activeSocket
                        val reader = BufferedReader(InputStreamReader(activeSocket.getInputStream()))
                        val writer = BufferedWriter(OutputStreamWriter(activeSocket.getOutputStream()))

                        val readerJob =
                            launch {
                                while (isActive) {
                                    val line = reader.readLine() ?: break
                                    decodeWireLine(line)?.let { _p2pPeerPulse.value = it }
                                }
                            }

                        while (isActive && !activeSocket.isClosed) {
                            writer.write(encodeWireLine(latestLocalPulse))
                            writer.newLine()
                            writer.flush()
                            delay(900L)
                        }
                        readerJob.cancel()
                    } catch (_: Exception) {
                        delay(2000L)
                    } finally {
                        try { socket?.close() } catch (_: Exception) { }
                        try { serverSocket?.close() } catch (_: Exception) { }
                        if (activeClientSocket === socket) activeClientSocket = null
                        if (activeServerSocket === serverSocket) activeServerSocket = null
                    }
                }
            }
    }

    private fun closeSocket() {
        socketJob?.cancel()
        socketJob = null
        try { activeClientSocket?.close() } catch (_: Exception) { }
        activeClientSocket = null
        try { activeServerSocket?.close() } catch (_: Exception) { }
        activeServerSocket = null
    }

    private fun encodeWireLine(pulse: LocalDevicePulse): String {
        val safeName = pulse.customName.replace("|", " ").replace("\n", " ").ifBlank { "M" }
        return listOf(
            "M2",
            safeName,
            pulse.batteryPercent,
            if (pulse.isCharging) 1 else 0,
            if (pulse.isScreenOn) 1 else 0,
            pulse.networkType.code,
            pulse.ringerMode.code,
            pulse.mood.code,
            pulse.effectiveApp.code,
            pulse.effectiveAction.code,
            pulse.effectiveMusic.code,
            if (pulse.headphonesConnected) 1 else 0,
            pulse.mediaVolumePercent,
            pulse.wifiSignalBars,
            pulse.batteryTempTenthsC,
            pulse.ambientLight.code,
            pulse.pingCounter,
            pulse.headphoneType.code,
            pulse.mobileSignalBars,
            pulse.mobileNetworkGen.code,
            pulse.motionState.code,
        ).joinToString("|")
    }

    private fun decodeWireLine(line: String): NearbyDevicePulse? {
        val parts = line.split("|")
        if (parts.size < 17 || parts[0] != "M2") return null
        return try {
            val name = parts[1].ifBlank { "Persona cerca" }
            val battery = parts[2].toInt().coerceIn(0, 100)
            val charging = parts[3] == "1"
            val screenOn = parts[4] == "1"
            val network = NetworkType.fromCode(parts[5].toInt())
            val ringer = RingerModeState.fromCode(parts[6].toInt())
            val mood = MoodTag.fromCode(parts[7].toInt())
            val app = AppActivity.fromCode(parts[8].toByte())
            val action = InAppAction.fromCode(parts[9].toByte())
            val music = MusicStatus.fromCode(parts[10].toByte())
            val legacyHeadphones = parts[11] == "1"
            val vol = parts[12].toInt().coerceIn(0, 100)
            val wifiBars = parts[13].toInt().coerceIn(0, 4)
            val temp = parts[14].toInt()
            val light = AmbientLightState.fromCode(parts[15].toInt())
            val ping = parts[16].toInt()
            val headphoneType =
                if (parts.size > 17) HeadphoneType.fromCode(parts[17].toInt())
                else if (legacyHeadphones) HeadphoneType.BLUETOOTH
                else HeadphoneType.NONE
            val mobileBars = if (parts.size > 18) parts[18].toInt().coerceIn(0, 4) else 0
            val mobileGen =
                if (parts.size > 19) MobileNetworkGen.fromCode(parts[19].toInt())
                else MobileNetworkGen.GENERIC
            val motion =
                if (parts.size > 20) MotionState.fromCode(parts[20].toInt())
                else MotionState.STILL

            val bleName =
                BleProtocol.buildBleName(
                    LocalDevicePulse(
                        customName = name,
                        batteryPercent = battery,
                        isCharging = charging,
                        isScreenOn = screenOn,
                        networkType = network,
                        activeApp = app,
                        inAppAction = action,
                        musicStatus = music,
                    )
                )

            NearbyDevicePulse(
                id = "p2p_$name",
                customName = name,
                bleBroadcastName = bleName,
                batteryPercent = battery,
                isCharging = charging,
                isScreenOn = screenOn,
                networkType = network,
                ringerMode = ringer,
                mood = mood,
                activeApp = app,
                inAppAction = action,
                musicStatus = music,
                headphoneType = headphoneType,
                mediaVolumePercent = vol,
                wifiSignalBars = wifiBars,
                mobileSignalBars = mobileBars,
                mobileNetworkGen = mobileGen,
                batteryTempTenthsC = temp,
                ambientLight = light,
                motionState = motion,
                wifiDirectReady = true,
                connectionChannel = ConnectionChannel.BLE_AND_WIFI_DIRECT,
                pingCounter = ping,
                rssi = -45,
                lastSeenMillis = System.currentTimeMillis(),
            )
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val P2P_PORT = 47821
    }
}
