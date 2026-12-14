package com.example.ble

import android.content.Context
import com.example.data.UserPreferencesRepository
import com.example.model.ConnectionChannel
import com.example.model.LocalDevicePulse
import com.example.model.NearbyDevicePulse
import com.example.p2p.WifiDirectState
import com.example.p2p.WifiDirectSyncEngine
import com.example.telemetry.DeviceTelemetryMonitor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

object AuraLinkContainer {
    @Volatile
    private var initialized = false

    lateinit var preferencesRepository: UserPreferencesRepository
        private set
    lateinit var telemetryMonitor: DeviceTelemetryMonitor
        private set
    lateinit var bleEngine: AuraLinkBleEngine
        private set
    lateinit var wifiDirectEngine: WifiDirectSyncEngine
        private set

    val pingCounter = MutableStateFlow(0)

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            preferencesRepository = UserPreferencesRepository(appCtx)
            telemetryMonitor = DeviceTelemetryMonitor(appCtx)
            bleEngine = AuraLinkBleEngine(appCtx)
            wifiDirectEngine = WifiDirectSyncEngine(appCtx)
            telemetryMonitor.start()
            initialized = true
        }
    }

    fun sendGreetingPing() {
        pingCounter.update { (it + 1) and 0xFF }
    }

    fun localPulseFlow(): Flow<LocalDevicePulse> =
        combine(
            preferencesRepository.preferencesFlow,
            telemetryMonitor.snapshot,
            wifiDirectEngine.state,
            pingCounter,
        ) { prefs, telemetry, p2pState, ping ->
            val pulse =
                LocalDevicePulse(
                    customName = prefs.deviceName,
                    batteryPercent = telemetry.batteryPercent,
                    isCharging = telemetry.isCharging,
                    isScreenOn = telemetry.isScreenOn,
                    networkType = telemetry.networkType,
                    ringerMode = telemetry.ringerMode,
                    mood = prefs.mood,
                    activeApp = telemetry.activeApp,
                    inAppAction = telemetry.inAppAction,
                    detectedPackageLabel = telemetry.activeAppLabel,
                    musicStatus = telemetry.musicStatus,
                    headphoneType = telemetry.headphoneType,
                    mediaVolumePercent = telemetry.mediaVolumePercent,
                    wifiSignalBars = telemetry.wifiSignalBars,
                    mobileSignalBars = telemetry.mobileSignalBars,
                    mobileNetworkGen = telemetry.mobileNetworkGen,
                    batteryTempTenthsC = telemetry.batteryTempTenthsC,
                    ambientLight = telemetry.ambientLight,
                    motionState = telemetry.motionState,
                    wifiDirectReady =
                        prefs.autoWifiDirectEnabled && p2pState != WifiDirectState.UNAVAILABLE,
                    pingCounter = ping,
                )
            wifiDirectEngine.updateLocalPulse(pulse)
            pulse
        }

    fun mergedNearbyDevicesFlow(): Flow<List<NearbyDevicePulse>> =
        combine(bleEngine.nearbyDevices, wifiDirectEngine.p2pPeerPulse) { bleList, p2pPulse ->
            if (p2pPulse == null) {
                bleList
            } else {
                val matchingIndex =
                    bleList.indexOfFirst {
                        it.customName.equals(p2pPulse.customName, ignoreCase = true)
                    }
                if (matchingIndex >= 0) {
                    bleList.mapIndexed { idx, existing ->
                        if (idx == matchingIndex) {
                            p2pPulse.copy(
                                id = existing.id,
                                rssi = existing.rssi,
                                receivedGreetingAtMillis =
                                    maxOf(existing.receivedGreetingAtMillis, p2pPulse.receivedGreetingAtMillis),
                                connectionChannel = ConnectionChannel.BLE_AND_WIFI_DIRECT,
                            )
                        } else {
                            existing
                        }
                    }
                } else {
                    listOf(p2pPulse) + bleList
                }
            }
        }
}
