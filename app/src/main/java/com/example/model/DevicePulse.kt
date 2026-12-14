package com.example.model

enum class NetworkType(
    val code: Byte,
    val shortCode: String,
    val displayName: String,
) {
    NONE(0, "N", "Sin red"),
    WIFI(1, "W", "Wi-Fi"),
    MOBILE_DATA(2, "D", "Datos móviles"),
    WIFI_AND_DATA(3, "B", "Wi-Fi + Datos"),
    ;

    companion object {
        fun fromCode(code: Int): NetworkType = entries.firstOrNull { it.code.toInt() == code } ?: NONE
        fun fromShortCode(short: String): NetworkType =
            entries.firstOrNull { it.shortCode.equals(short, ignoreCase = true) } ?: NONE
    }
}

enum class AppActivity(
    val code: Byte,
    val shortCode: String,
    val displayName: String,
    val packageHints: List<String>,
) {
    IDLE(0, "ID", "Pantalla inicial", emptyList()),
    M_APP(1, "MA", "En M", listOf("com.aistudio.auralink", "com.example")),
    WHATSAPP(2, "WA", "WhatsApp", listOf("com.whatsapp", "com.whatsapp.w4b")),
    LARK_PLAYER(3, "LP", "Lark Player", listOf("com.dywx.larkplayer")),
    SPOTIFY(4, "SP", "Spotify", listOf("com.spotify.music")),
    YOUTUBE(5, "YT", "YouTube", listOf("com.google.android.youtube")),
    YOUTUBE_MUSIC(6, "YM", "YT Music", listOf("com.google.android.apps.youtube.music")),
    INSTAGRAM(7, "IG", "Instagram", listOf("com.instagram.android")),
    TIKTOK(8, "TT", "TikTok", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")),
    TELEGRAM(9, "TG", "Telegram", listOf("org.telegram.messenger", "org.telegram.plus")),
    FACEBOOK(10, "FB", "Facebook / Messenger", listOf("com.facebook.orca", "com.facebook.katana")),
    CHROME(11, "CH", "Navegador", listOf("com.android.chrome")),
    OTHER(12, "OT", "Otra app", emptyList()),
    ;

    companion object {
        fun fromCode(code: Byte): AppActivity = entries.firstOrNull { it.code == code } ?: OTHER
        fun fromShortCode(short: String): AppActivity =
            entries.firstOrNull { it.shortCode.equals(short, ignoreCase = true) } ?: OTHER

        fun fromPackageName(packageName: String?): AppActivity {
            if (packageName.isNullOrBlank()) return IDLE
            if (packageName.startsWith("com.aistudio.auralink") || packageName == "com.example") {
                return M_APP
            }
            return entries.firstOrNull { activity ->
                activity.packageHints.any { hint -> packageName.startsWith(hint) }
            } ?: OTHER
        }
    }
}

enum class InAppAction(
    val code: Byte,
    val shortCode: String,
    val displayName: String,
) {
    ACTIVE(0, "AC", "Usando la app"),
    TYPING(1, "TP", "Escribiendo"),
    CHATTING(2, "CH", "En chat"),
    LISTENING_MUSIC(3, "LM", "Escuchando música"),
    WATCHING_VIDEO(4, "WV", "Viendo video"),
    IN_CALL(5, "CL", "En llamada"),
    BROWSING(6, "BR", "Explorando"),
    SCREEN_OFF(7, "SO", "Pantalla apagada"),
    ;

    companion object {
        fun fromCode(code: Byte): InAppAction = entries.firstOrNull { it.code == code } ?: ACTIVE
        fun fromShortCode(short: String): InAppAction =
            entries.firstOrNull { it.shortCode.equals(short, ignoreCase = true) } ?: ACTIVE
    }
}

enum class MusicStatus(
    val code: Byte,
    val shortCode: String,
    val displayName: String,
) {
    NONE(0, "M0", "Sin música"),
    PLAYING(1, "M1", "Escuchando música"),
    LARK_PLAYER(2, "ML", "Lark Player"),
    SPOTIFY(3, "MS", "Spotify"),
    YOUTUBE_MUSIC(4, "MY", "YT Music"),
    YOUTUBE(5, "MV", "YouTube Audio"),
    ;

    val isPlaying: Boolean get() = this != NONE

    companion object {
        fun fromCode(code: Byte): MusicStatus = entries.firstOrNull { it.code == code } ?: NONE
        fun fromShortCode(short: String): MusicStatus =
            entries.firstOrNull { it.shortCode.equals(short, ignoreCase = true) } ?: NONE
    }
}

enum class RingerModeState(
    val code: Int,
    val displayName: String,
) {
    NORMAL(0, "Sonido"),
    VIBRATE(1, "Vibración"),
    SILENT(2, "Silencio"),
    ;

    companion object {
        fun fromCode(code: Int): RingerModeState = entries.firstOrNull { it.code == code } ?: NORMAL
    }
}

enum class MoodTag(
    val code: Int,
    val displayName: String,
) {
    NONE(0, "Sin estado"),
    AVAILABLE(1, "Disponible"),
    ON_THE_WAY(2, "En camino"),
    BUSY(3, "Ocupado"),
    STUDYING(4, "Estudiando"),
    GAMING(5, "Jugando"),
    ;

    companion object {
        fun fromCode(code: Int): MoodTag = entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class AmbientLightState(
    val code: Int,
    val displayName: String,
) {
    UNKNOWN(0, "Ambiente"),
    DARK(1, "Lugar oscuro"),
    INDOOR(2, "Luz interior"),
    BRIGHT(3, "Mucha luz"),
    ;

    companion object {
        fun fromCode(code: Int): AmbientLightState = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

enum class HeadphoneType(
    val code: Int,
    val displayName: String,
) {
    NONE(0, "Altavoz"),
    WIRED(1, "Audífonos cable"),
    BLUETOOTH(2, "Audífonos BT"),
    ;

    val isConnected: Boolean get() = this != NONE

    companion object {
        fun fromCode(code: Int): HeadphoneType = entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class MobileNetworkGen(
    val code: Int,
    val label: String,
) {
    GENERIC(0, "Datos"),
    G3(1, "3G"),
    G4(2, "4G"),
    G5(3, "5G"),
    ;

    companion object {
        fun fromCode(code: Int): MobileNetworkGen = entries.firstOrNull { it.code == code } ?: GENERIC
    }
}

enum class MotionState(
    val code: Int,
    val displayName: String,
) {
    STILL(0, "Quieto"),
    WALKING(1, "Caminando"),
    MOVING(2, "En movimiento"),
    ;

    companion object {
        fun fromCode(code: Int): MotionState = entries.firstOrNull { it.code == code } ?: STILL
    }
}

enum class ConnectionChannel(val displayName: String) {
    BLE("BLE"),
    BLE_AND_WIFI_DIRECT("BLE + Wi-Fi Direct"),
}

enum class ProximityZone(
    val label: String,
    val detail: String,
    val level: Float,
) {
    VERY_CLOSE("Muy cerca", "< 1 m", 1.0f),
    CLOSE("Cerca", "1 – 3 m", 0.74f),
    MEDIUM("Algo lejos", "3 – 8 m", 0.45f),
    FAR("Lejos", "> 8 m", 0.20f),
    ;

    companion object {
        fun fromRssi(rssi: Int): ProximityZone =
            when {
                rssi >= -55 -> VERY_CLOSE
                rssi >= -70 -> CLOSE
                rssi >= -84 -> MEDIUM
                else -> FAR
            }
    }
}

fun formatMediaVolumeLabel(percent: Int): String =
    when {
        percent <= 0 -> "Vol silenciado · 0%"
        percent < 35 -> "Vol bajo · $percent%"
        percent <= 70 -> "Vol medio · $percent%"
        else -> "Vol alto · $percent%"
    }

fun formatBatteryTempLabel(tenthsC: Int): String {
    val deg = tenthsC / 10
    return when {
        tenthsC >= 390 -> "$deg°C · Calentándose"
        tenthsC >= 355 -> "$deg°C · Tibio"
        else -> "$deg°C · Normal"
    }
}

data class LocalDevicePulse(
    val customName: String = "Mi Teléfono",
    val batteryPercent: Int = 85,
    val isCharging: Boolean = false,
    val isScreenOn: Boolean = true,
    val networkType: NetworkType = NetworkType.WIFI,
    val ringerMode: RingerModeState = RingerModeState.NORMAL,
    val mood: MoodTag = MoodTag.AVAILABLE,
    val activeApp: AppActivity = AppActivity.M_APP,
    val inAppAction: InAppAction = InAppAction.ACTIVE,
    val detectedPackageLabel: String? = null,
    val musicStatus: MusicStatus = MusicStatus.NONE,
    val headphoneType: HeadphoneType = HeadphoneType.NONE,
    val mediaVolumePercent: Int = 50,
    val wifiSignalBars: Int = 3,
    val mobileSignalBars: Int = 0,
    val mobileNetworkGen: MobileNetworkGen = MobileNetworkGen.GENERIC,
    val batteryTempTenthsC: Int = 300,
    val ambientLight: AmbientLightState = AmbientLightState.INDOOR,
    val motionState: MotionState = MotionState.STILL,
    val wifiDirectReady: Boolean = false,
    val pingCounter: Int = 0,
) {
    val headphonesConnected: Boolean get() = headphoneType.isConnected
    val effectiveApp: AppActivity get() = activeApp
    val effectiveMusic: MusicStatus get() = musicStatus
    val effectiveAction: InAppAction
        get() = if (!isScreenOn) InAppAction.SCREEN_OFF else inAppAction
}

data class NearbyDevicePulse(
    val id: String,
    val customName: String,
    val bleBroadcastName: String,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val isScreenOn: Boolean,
    val networkType: NetworkType,
    val ringerMode: RingerModeState,
    val mood: MoodTag,
    val activeApp: AppActivity,
    val inAppAction: InAppAction,
    val musicStatus: MusicStatus,
    val headphoneType: HeadphoneType = HeadphoneType.NONE,
    val mediaVolumePercent: Int = 50,
    val wifiSignalBars: Int = 0,
    val mobileSignalBars: Int = 0,
    val mobileNetworkGen: MobileNetworkGen = MobileNetworkGen.GENERIC,
    val batteryTempTenthsC: Int = 300,
    val ambientLight: AmbientLightState = AmbientLightState.UNKNOWN,
    val motionState: MotionState = MotionState.STILL,
    val wifiDirectReady: Boolean = false,
    val connectionChannel: ConnectionChannel = ConnectionChannel.BLE,
    val pingCounter: Int = 0,
    val receivedGreetingAtMillis: Long = 0L,
    val rssi: Int,
    val lastSeenMillis: Long,
) {
    val headphonesConnected: Boolean get() = headphoneType.isConnected
    val proximityZone: ProximityZone get() = ProximityZone.fromRssi(rssi)
    val isLowBattery: Boolean get() = batteryPercent <= 15 && !isCharging
    val batteryTempCelsius: Float get() = batteryTempTenthsC / 10f
}
