package com.example.telemetry

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.telephony.TelephonyManager
import com.example.model.AmbientLightState
import com.example.model.AppActivity
import com.example.model.HeadphoneType
import com.example.model.InAppAction
import com.example.model.MobileNetworkGen
import com.example.model.MotionState
import com.example.model.MusicStatus
import com.example.model.NetworkType
import com.example.model.RingerModeState
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TelemetrySnapshot(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val batteryTempTenthsC: Int = 0,
    val isScreenOn: Boolean = false,
    val networkType: NetworkType = NetworkType.NONE,
    val wifiSignalBars: Int = 0,
    val mobileSignalBars: Int = 0,
    val mobileNetworkGen: MobileNetworkGen = MobileNetworkGen.GENERIC,
    val ringerMode: RingerModeState = RingerModeState.NORMAL,
    val activeApp: AppActivity = AppActivity.IDLE,
    val inAppAction: InAppAction = InAppAction.ACTIVE,
    val activeAppLabel: String? = null,
    val musicStatus: MusicStatus = MusicStatus.NONE,
    val headphoneType: HeadphoneType = HeadphoneType.NONE,
    val mediaVolumePercent: Int = 0,
    val ambientLight: AmbientLightState = AmbientLightState.UNKNOWN,
    val motionState: MotionState = MotionState.STILL,
    val hasUsageAccess: Boolean = false,
    val hasAccessibilityEnabled: Boolean = false,
)

class DeviceTelemetryMonitor(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val batteryManager =
        context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    private val _snapshot = MutableStateFlow(TelemetrySnapshot())
    val snapshot: StateFlow<TelemetrySnapshot> = _snapshot.asStateFlow()

    private var isStarted = false
    private var pollingJob: Job? = null
    private var lastKnownMusicPlayer: AppActivity? = null
    private var usesLinearAccel = false
    private val gravity = FloatArray(3)
    private var motionEma = 0f
    private var lastMovementMillis = 0L

    private val lightSensorListener =
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val lux = event?.values?.firstOrNull() ?: return
                val state =
                    when {
                        lux < 25f -> AmbientLightState.DARK
                        lux <= 450f -> AmbientLightState.INDOOR
                        else -> AmbientLightState.BRIGHT
                    }
                _snapshot.update { it.copy(ambientLight = state) }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

    private val motionSensorListener =
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val v = event?.values ?: return
                if (v.size < 3) return
                val mag =
                    if (usesLinearAccel) {
                        sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                    } else {
                        val alpha = 0.8f
                        gravity[0] = alpha * gravity[0] + (1f - alpha) * v[0]
                        gravity[1] = alpha * gravity[1] + (1f - alpha) * v[1]
                        gravity[2] = alpha * gravity[2] + (1f - alpha) * v[2]
                        val lx = v[0] - gravity[0]
                        val ly = v[1] - gravity[1]
                        val lz = v[2] - gravity[2]
                        sqrt(lx * lx + ly * ly + lz * lz)
                    }

                motionEma = (0.72f * motionEma) + (0.28f * mag)
                val now = System.currentTimeMillis()
                if (mag >= 0.45f) {
                    lastMovementMillis = now
                }
                val newState =
                    when {
                        (now - lastMovementMillis) > 3500L || motionEma < 0.35f -> MotionState.STILL
                        motionEma < 2.20f -> MotionState.WALKING
                        else -> MotionState.MOVING
                    }
                if (_snapshot.value.motionState != newState) {
                    _snapshot.update { it.copy(motionState = newState) }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

    private val systemStateReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_BATTERY_CHANGED -> parseBatteryIntent(intent)
                    Intent.ACTION_SCREEN_ON -> _snapshot.update { it.copy(isScreenOn = true) }
                    Intent.ACTION_SCREEN_OFF ->
                        _snapshot.update {
                            it.copy(isScreenOn = false, inAppAction = InAppAction.SCREEN_OFF)
                        }
                    AudioManager.RINGER_MODE_CHANGED_ACTION -> refreshAudioMetrics()
                }
            }
        }

    private val networkCallback =
        object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = refreshNetworkState()
            override fun onLost(network: Network) = refreshNetworkState()
            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) = refreshNetworkState()
        }

    private val playbackCallback =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
                    refreshRichActivityState()
                    refreshAudioMetrics()
                }
            }
        } else {
            null
        }

    fun start() {
        if (isStarted) return
        isStarted = true

        val filter =
            IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            }
        val sticky = context.registerReceiver(systemStateReceiver, filter)
        if (sticky != null && sticky.action == Intent.ACTION_BATTERY_CHANGED) {
            parseBatteryIntent(sticky)
        } else {
            val level =
                batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
            _snapshot.update { it.copy(batteryPercent = level) }
        }

        sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)?.let { lightSensor ->
            sensorManager.registerListener(lightSensorListener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
        }
        val linearSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        if (linearSensor != null) {
            usesLinearAccel = true
            sensorManager?.registerListener(motionSensorListener, linearSensor, SensorManager.SENSOR_DELAY_NORMAL)
        } else {
            sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { accel ->
                usesLinearAccel = false
                sensorManager.registerListener(motionSensorListener, accel, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }

        refreshAudioMetrics()
        refreshNetworkState()
        try {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && playbackCallback != null) {
            audioManager.registerAudioPlaybackCallback(playbackCallback, null)
        }

        pollingJob =
            scope.launch {
                while (isActive) {
                    refreshNetworkState()
                    refreshAudioMetrics()
                    refreshRichActivityState()
                    delay(1200L)
                }
            }
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        pollingJob?.cancel()
        pollingJob = null
        try {
            context.unregisterReceiver(systemStateReceiver)
        } catch (_: Exception) {
        }
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
        try {
            sensorManager?.unregisterListener(lightSensorListener)
            sensorManager?.unregisterListener(motionSensorListener)
        } catch (_: Exception) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && playbackCallback != null) {
            audioManager.unregisterAudioPlaybackCallback(playbackCallback)
        }
    }

    fun refreshNow() {
        refreshNetworkState()
        refreshAudioMetrics()
        refreshRichActivityState()
    }

    fun checkUsageAccessGranted(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun checkAccessibilityEnabled(): Boolean {
        if (MAccessibilityService.isServiceEnabled.value) return true
        val enabledServices =
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
        return enabledServices.contains(context.packageName) &&
            enabledServices.contains("MAccessibilityService")
    }

    private fun parseBatteryIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val percent =
            if (level >= 0 && scale > 0) ((level * 100) / scale).coerceIn(0, 100)
            else batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging =
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

        val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
        val temp = rawTemp.takeIf { it in 100..600 } ?: 0

        _snapshot.update {
            it.copy(
                batteryPercent = percent,
                isCharging = charging,
                batteryTempTenthsC = temp,
            )
        }
    }

    private fun refreshAudioMetrics() {
        val ringer =
            when (audioManager.ringerMode) {
                AudioManager.RINGER_MODE_VIBRATE -> RingerModeState.VIBRATE
                AudioManager.RINGER_MODE_SILENT -> RingerModeState.SILENT
                else -> RingerModeState.NORMAL
            }

        val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val volPercent = ((currentVol * 100) / maxVol).coerceIn(0, 100)

        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val hasBluetoothHeadset =
            outputs.any { device ->
                when (device.type) {
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> true
                    else ->
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            (device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                                device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                }
            }
        val hasWiredHeadset =
            outputs.any { device ->
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    device.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
        val headphoneType =
            when {
                hasBluetoothHeadset -> HeadphoneType.BLUETOOTH
                hasWiredHeadset -> HeadphoneType.WIRED
                else -> HeadphoneType.NONE
            }

        _snapshot.update {
            it.copy(
                ringerMode = ringer,
                mediaVolumePercent = volPercent,
                headphoneType = headphoneType,
            )
        }
    }

    private fun refreshNetworkState() {
        var hasWifi = false
        var hasCellular = false
        var wifiRssi = Int.MIN_VALUE
        var cellRssi = Int.MIN_VALUE
        var unmeteredCellular = false

        @Suppress("DEPRECATION")
        val allNetworks = connectivityManager.allNetworks
        for (network in allNetworks) {
            val caps = connectivityManager.getNetworkCapabilities(network) ?: continue
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                hasWifi = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val sig = caps.signalStrength
                    if (sig != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
                        wifiRssi = maxOf(wifiRssi, sig)
                    }
                }
            }
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                hasCellular = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val sig = caps.signalStrength
                    if (sig != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
                        cellRssi = maxOf(cellRssi, sig)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_TEMPORARILY_NOT_METERED)
                ) {
                    unmeteredCellular = true
                }
            }
        }

        val activeCaps =
            connectivityManager.activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        if (activeCaps != null && activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            if (activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                hasWifi = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val sig = activeCaps.signalStrength
                    if (sig != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
                        wifiRssi = maxOf(wifiRssi, sig)
                    }
                }
            }
            if (activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                hasCellular = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val sig = activeCaps.signalStrength
                    if (sig != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
                        cellRssi = maxOf(cellRssi, sig)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_TEMPORARILY_NOT_METERED)
                ) {
                    unmeteredCellular = true
                }
            }
        }

        val wifiBars =
            if (!hasWifi) 0
            else if (wifiRssi != Int.MIN_VALUE) {
                when {
                    wifiRssi >= -55 -> 4
                    wifiRssi >= -67 -> 3
                    wifiRssi >= -78 -> 2
                    else -> 1
                }
            } else {
                @Suppress("DEPRECATION")
                val fallbackRssi = wifiManager?.connectionInfo?.rssi ?: Int.MIN_VALUE
                if (fallbackRssi == Int.MIN_VALUE || fallbackRssi == -127) 0 else when {
                    fallbackRssi >= -55 -> 4
                    fallbackRssi >= -67 -> 3
                    fallbackRssi >= -78 -> 2
                    else -> 1
                }
            }

        val mobileBars =
            if (!hasCellular) 0
            else if (cellRssi != Int.MIN_VALUE) {
                when {
                    cellRssi >= -85 -> 4
                    cellRssi >= -95 -> 3
                    cellRssi >= -105 -> 2
                    else -> 1
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    (telephonyManager?.signalStrength?.level ?: 0).coerceIn(0, 4)
                } catch (_: Exception) {
                    0
                }
            } else {
                0
            }

        val mobileGen =
            if (!hasCellular) {
                MobileNetworkGen.GENERIC
            } else {
                val rawType =
                    try {
                        @Suppress("MissingPermission")
                        telephonyManager?.dataNetworkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN
                    } catch (_: SecurityException) {
                        TelephonyManager.NETWORK_TYPE_UNKNOWN
                    }
                when (rawType) {
                    TelephonyManager.NETWORK_TYPE_NR -> MobileNetworkGen.G5
                    TelephonyManager.NETWORK_TYPE_LTE,
                    TelephonyManager.NETWORK_TYPE_IWLAN -> MobileNetworkGen.G4
                    TelephonyManager.NETWORK_TYPE_UMTS,
                    TelephonyManager.NETWORK_TYPE_HSDPA,
                    TelephonyManager.NETWORK_TYPE_HSUPA,
                    TelephonyManager.NETWORK_TYPE_HSPA,
                    TelephonyManager.NETWORK_TYPE_HSPAP -> MobileNetworkGen.G3
                    else -> MobileNetworkGen.GENERIC
                }
            }

        val networkType =
            when {
                hasWifi && hasCellular -> NetworkType.WIFI_AND_DATA
                hasWifi -> NetworkType.WIFI
                hasCellular -> NetworkType.MOBILE_DATA
                else -> NetworkType.NONE
            }

        _snapshot.update {
            it.copy(
                networkType = networkType,
                wifiSignalBars = wifiBars,
                mobileSignalBars = mobileBars,
                mobileNetworkGen = mobileGen,
            )
        }
    }

    private fun refreshRichActivityState() {
        val screenOn = powerManager.isInteractive
        val hasUsage = checkUsageAccessGranted()
        val hasA11y = checkAccessibilityEnabled()
        val a11yCtx = MAccessibilityService.liveContext.value
        val now = System.currentTimeMillis()

        val foregroundPkg =
            when {
                hasA11y && a11yCtx != null -> a11yCtx.packageName
                hasUsage -> detectForegroundPackage()
                else -> context.packageName
            }

        val detectedApp =
            when {
                !screenOn -> AppActivity.IDLE
                hasA11y && a11yCtx != null -> a11yCtx.appActivity
                hasUsage && foregroundPkg != null -> AppActivity.fromPackageName(foregroundPkg)
                else -> AppActivity.M_APP
            }

        if (
            detectedApp == AppActivity.LARK_PLAYER ||
                detectedApp == AppActivity.SPOTIFY ||
                detectedApp == AppActivity.YOUTUBE_MUSIC ||
                detectedApp == AppActivity.YOUTUBE
        ) {
            lastKnownMusicPlayer = detectedApp
        }

        val inCall =
            audioManager.mode == AudioManager.MODE_IN_CALL ||
                audioManager.mode == AudioManager.MODE_IN_COMMUNICATION
        val mediaPlaying = isMediaCurrentlyPlaying()

        val musicStatus =
            when {
                !mediaPlaying -> MusicStatus.NONE
                detectedApp == AppActivity.LARK_PLAYER || lastKnownMusicPlayer == AppActivity.LARK_PLAYER ->
                    MusicStatus.LARK_PLAYER
                detectedApp == AppActivity.SPOTIFY || lastKnownMusicPlayer == AppActivity.SPOTIFY ->
                    MusicStatus.SPOTIFY
                detectedApp == AppActivity.YOUTUBE_MUSIC || lastKnownMusicPlayer == AppActivity.YOUTUBE_MUSIC ->
                    MusicStatus.YOUTUBE_MUSIC
                detectedApp == AppActivity.YOUTUBE -> MusicStatus.YOUTUBE
                else -> MusicStatus.PLAYING
            }

        val resolvedAction =
            when {
                !screenOn -> InAppAction.SCREEN_OFF
                inCall -> InAppAction.IN_CALL
                hasA11y && a11yCtx != null -> {
                    if (a11yCtx.inAppAction == InAppAction.TYPING && (now - a11yCtx.lastTypingMillis) > 4000L) {
                        if (detectedApp == AppActivity.WHATSAPP || detectedApp == AppActivity.TELEGRAM) {
                            InAppAction.CHATTING
                        } else {
                            InAppAction.BROWSING
                        }
                    } else {
                        a11yCtx.inAppAction
                    }
                }
                mediaPlaying -> InAppAction.LISTENING_MUSIC
                detectedApp == AppActivity.WHATSAPP || detectedApp == AppActivity.TELEGRAM -> InAppAction.CHATTING
                detectedApp == AppActivity.YOUTUBE || detectedApp == AppActivity.TIKTOK -> InAppAction.WATCHING_VIDEO
                detectedApp == AppActivity.LARK_PLAYER || detectedApp == AppActivity.SPOTIFY -> InAppAction.LISTENING_MUSIC
                else -> InAppAction.ACTIVE
            }

        val label =
            if ((hasA11y || hasUsage) && foregroundPkg != null && screenOn) {
                resolveAppLabel(foregroundPkg, detectedApp)
            } else {
                detectedApp.displayName
            }

        _snapshot.update {
            it.copy(
                isScreenOn = screenOn,
                activeApp = detectedApp,
                inAppAction = resolvedAction,
                activeAppLabel = label,
                musicStatus = musicStatus,
                hasUsageAccess = hasUsage,
                hasAccessibilityEnabled = hasA11y,
            )
        }
    }

    private fun isMediaCurrentlyPlaying(): Boolean {
        if (audioManager.isMusicActive) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val activeConfigs = audioManager.activePlaybackConfigurations
            return activeConfigs.any { cfg ->
                val usage = cfg.audioAttributes.usage
                usage == AudioAttributes.USAGE_MEDIA || usage == AudioAttributes.USAGE_GAME
            }
        }
        return false
    }

    private fun detectForegroundPackage(): String? {
        val usm = usageStatsManager ?: return null
        val endTime = System.currentTimeMillis()
        val startTime = endTime - 15_000L
        val events =
            try {
                usm.queryEvents(startTime, endTime)
            } catch (_: Exception) {
                return null
            } ?: return null

        val event = UsageEvents.Event()
        var latestPackage: String? = null
        var latestTimestamp = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResume =
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                        event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
            if (isResume && event.timeStamp >= latestTimestamp) {
                latestTimestamp = event.timeStamp
                latestPackage = event.packageName
            }
        }
        return latestPackage
    }

    private fun resolveAppLabel(packageName: String, fallbackActivity: AppActivity): String {
        if (fallbackActivity != AppActivity.OTHER) return fallbackActivity.displayName
        return try {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }
}
