package com.example.ui

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ble.AuraLinkBleService
import com.example.ble.AuraLinkContainer
import com.example.ble.BleProtocol
import com.example.data.UserPreferences
import com.example.model.LocalDevicePulse
import com.example.model.MoodTag
import com.example.model.NearbyDevicePulse
import com.example.p2p.WifiDirectState
import com.example.telemetry.TelemetrySnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MScreenTab {
    NEARBY,
    MY_PULSE,
}

data class MUiState(
    val activeTab: MScreenTab = MScreenTab.NEARBY,
    val isLightTheme: Boolean = true,
    val autoShareEnabled: Boolean = true,
    val autoWifiDirectEnabled: Boolean = true,
    val showOnlyActiveDetails: Boolean = true,
    val wigglesEnabled: Boolean = true,
    val localPulse: LocalDevicePulse = LocalDevicePulse(),
    val currentBleName: String = "M-B085-W-MA-AC-Mi Teléfono",
    val isBluetoothEnabled: Boolean = false,
    val isAdvertising: Boolean = false,
    val isSearching: Boolean = false,
    val wifiDirectState: WifiDirectState = WifiDirectState.IDLE,
    val hasBlePermissions: Boolean = false,
    val hasWifiDirectPermission: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val hasAccessibilityEnabled: Boolean = false,
    val renameSystemBluetooth: Boolean = true,
    val bleStatusMessage: String? = null,
    val nearbyDevices: List<NearbyDevicePulse> = emptyList(),
    val selectedDeviceId: String? = null,
) {
    val selectedDevice: NearbyDevicePulse?
        get() =
            nearbyDevices.firstOrNull { it.id == selectedDeviceId }
                ?: nearbyDevices.firstOrNull()
}

class AuraLinkViewModel(application: Application) : AndroidViewModel(application) {

    init {
        AuraLinkContainer.init(application)
    }

    private val repo = AuraLinkContainer.preferencesRepository
    private val telemetry = AuraLinkContainer.telemetryMonitor
    private val ble = AuraLinkContainer.bleEngine
    private val wifiDirect = AuraLinkContainer.wifiDirectEngine

    private val activeTab = MutableStateFlow(MScreenTab.NEARBY)
    private val selectedDeviceId = MutableStateFlow<String?>(null)
    private val hasBlePermissions = MutableStateFlow(ble.hasBlePermissions())
    private val hasWifiDirectPermission = MutableStateFlow(wifiDirect.hasWifiDirectPermission())

    private val connectivityBundleFlow =
        combine(
            ble.isBluetoothEnabled,
            ble.isAdvertising,
            ble.isSearching,
            ble.bleStatusMessage,
            wifiDirect.state,
            AuraLinkContainer.mergedNearbyDevicesFlow(),
        ) { values ->
            ConnectivityBundle(
                btEnabled = values[0] as Boolean,
                isAdvertising = values[1] as Boolean,
                isSearching = values[2] as Boolean,
                message = values[3] as String?,
                wifiDirectState = values[4] as WifiDirectState,
                devices = values[5] as List<NearbyDevicePulse>,
            )
        }

    val uiState: StateFlow<MUiState> =
        combine(
            activeTab,
            AuraLinkContainer.localPulseFlow(),
            repo.preferencesFlow,
            telemetry.snapshot,
            connectivityBundleFlow,
            selectedDeviceId,
            hasBlePermissions,
            hasWifiDirectPermission,
        ) { values ->
            val tab = values[0] as MScreenTab
            val pulse = values[1] as LocalDevicePulse
            val prefs = values[2] as UserPreferences
            val snap = values[3] as TelemetrySnapshot
            val conn = values[4] as ConnectivityBundle
            val selectedId = values[5] as String?
            val blePerm = values[6] as Boolean
            val p2pPerm = values[7] as Boolean

            MUiState(
                activeTab = tab,
                isLightTheme = prefs.isLightTheme,
                autoShareEnabled = prefs.autoShareEnabled,
                autoWifiDirectEnabled = prefs.autoWifiDirectEnabled,
                showOnlyActiveDetails = prefs.showOnlyActiveDetails,
                wigglesEnabled = prefs.wigglesEnabled,
                localPulse = pulse,
                currentBleName = BleProtocol.buildBleName(pulse),
                isBluetoothEnabled = conn.btEnabled,
                isAdvertising = conn.isAdvertising,
                isSearching = conn.isSearching,
                wifiDirectState = conn.wifiDirectState,
                hasBlePermissions = blePerm,
                hasWifiDirectPermission = p2pPerm,
                hasUsageAccess = snap.hasUsageAccess,
                hasAccessibilityEnabled = snap.hasAccessibilityEnabled,
                renameSystemBluetooth = prefs.renameSystemBluetoothAdapter,
                bleStatusMessage = conn.message,
                nearbyDevices = conn.devices,
                selectedDeviceId = selectedId,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = MUiState(),
        )

    fun selectTab(tab: MScreenTab) {
        activeTab.value = tab
    }

    fun selectNearbyDevice(deviceId: String) {
        selectedDeviceId.value = deviceId
    }

    fun refreshAndStartAutonomousSync() {
        val bleGranted = ble.hasBlePermissions()
        val p2pGranted = wifiDirect.hasWifiDirectPermission()
        hasBlePermissions.value = bleGranted
        hasWifiDirectPermission.value = p2pGranted
        ble.refreshBluetoothState()
        telemetry.refreshNow()

        viewModelScope.launch {
            val prefs = repo.preferencesFlow.first()
            val ctx = getApplication<Application>()
            if (bleGranted && ble.isBluetoothEnabled.value) {
                if (!ble.isSearching.value) {
                    ble.startSearching()
                }
                if (prefs.autoShareEnabled && !ble.isAdvertising.value) {
                    AuraLinkBleService.start(ctx)
                }
            }
            if (p2pGranted && prefs.autoShareEnabled && prefs.autoWifiDirectEnabled) {
                wifiDirect.start()
            }
        }
    }

    fun updateDeviceName(newName: String) {
        viewModelScope.launch { repo.setDeviceName(newName) }
    }

    fun setAutoShareEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setAutoShareEnabled(enabled)
            val ctx = getApplication<Application>()
            if (enabled) {
                AuraLinkBleService.start(ctx)
            } else {
                AuraLinkBleService.stop(ctx)
                ble.stopAdvertising()
                wifiDirect.stop()
            }
        }
    }

    fun setRenameBluetoothAdapter(enabled: Boolean) {
        viewModelScope.launch { repo.setRenameBluetoothAdapter(enabled) }
    }

    fun setAutoWifiDirectEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setAutoWifiDirectEnabled(enabled)
            if (enabled && wifiDirect.hasWifiDirectPermission()) {
                wifiDirect.start()
            } else if (!enabled) {
                wifiDirect.stop()
            }
        }
    }

    fun setShowOnlyActiveDetails(enabled: Boolean) {
        viewModelScope.launch { repo.setShowOnlyActiveDetails(enabled) }
    }

    fun setWigglesEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setWigglesEnabled(enabled) }
    }

    fun setLightTheme(isLight: Boolean) {
        viewModelScope.launch { repo.setLightTheme(isLight) }
    }

    fun selectMood(mood: MoodTag) {
        viewModelScope.launch { repo.setMood(mood) }
    }

    fun sendGreetingPulse() {
        AuraLinkContainer.sendGreetingPing()
    }

    fun openUsageAccessSettings() {
        val ctx = getApplication<Application>()
        val intent =
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        try {
            ctx.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun openAccessibilitySettings() {
        val ctx = getApplication<Application>()
        val intent =
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        try {
            ctx.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private data class ConnectivityBundle(
        val btEnabled: Boolean,
        val isAdvertising: Boolean,
        val isSearching: Boolean,
        val message: String?,
        val wifiDirectState: WifiDirectState,
        val devices: List<NearbyDevicePulse>,
    )
}
