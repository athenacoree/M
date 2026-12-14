package com.example.ble

import android.os.ParcelUuid
import com.example.model.AmbientLightState
import com.example.model.AppActivity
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
import java.nio.charset.StandardCharsets
import java.util.UUID

object BleProtocol {
    // 16-bit custom service UUID (0xA7A1) for compact 31-byte legacy BLE advertising compatibility
    val SERVICE_UUID: ParcelUuid =
        ParcelUuid(UUID.fromString("0000A7A1-0000-1000-8000-00805F9B34FB"))

    private const val FRAME_SEQ_1: Int = 0xB0 // Sequence 1/2: core status, app, action, music, name
    private const val FRAME_SEQ_2: Int = 0xC0 // Sequence 2/2: audio, signal bars, light, motion, temp, P2P, ping

    private const val FLAG_CHARGING: Int = 0x01
    private const val FLAG_SCREEN_ON: Int = 0x02
    private const val FLAG_MUSIC_ACTIVE: Int = 0x04

    private const val F2_HEADPHONE_MASK: Int = 0x03
    private const val F2_WIFI_DIRECT: Int = 0x04

    private const val MAX_NAME_BYTES: Int = 13

    private val BLE_NAME_V2_REGEX =
        Regex("^M-B(\\d{3})(C?)-([A-Z])-([A-Z0-9]{2})-([A-Z0-9]{2})-(.+)$")

    fun batteryBleTag(batteryPercent: Int, isCharging: Boolean): String {
        val clamped = batteryPercent.coerceIn(0, 100)
        val suffix = if (isCharging) "C" else ""
        return "B${clamped.toString().padStart(3, '0')}$suffix"
    }

    fun buildBleName(pulse: LocalDevicePulse): String {
        val batteryTag = batteryBleTag(pulse.batteryPercent, pulse.isCharging)
        val cleanName = sanitizeDisplayName(pulse.customName).ifBlank { "M" }
        val prefix =
            "M-$batteryTag-${pulse.networkType.shortCode}-${pulse.effectiveApp.shortCode}-${pulse.effectiveAction.shortCode}-"
        val maxUserLen = (29 - prefix.length).coerceAtLeast(3)
        val trimmedName = cleanName.take(maxUserLen)
        return "$prefix$trimmedName"
    }

    /**
     * Sequence Frame 1/2 (<= 20 bytes):
     * [0] 0xB0 | flags(charging, screenOn, music)
     * [1] battery (0..100)
     * [2] packed(net 2b, ringer 2b, mood 4b)
     * [3] activeApp
     * [4] inAppAction
     * [5] musicStatus
     * [6] pingCounter
     * [7..19] UTF-8 customName
     */
    fun encodeSequenceFrame1(pulse: LocalDevicePulse): ByteArray {
        val battery = pulse.batteryPercent.coerceIn(0, 100).toByte()
        var headerFlags = FRAME_SEQ_1
        if (pulse.isCharging) headerFlags = headerFlags or FLAG_CHARGING
        if (pulse.isScreenOn) headerFlags = headerFlags or FLAG_SCREEN_ON
        if (pulse.effectiveMusic.isPlaying) headerFlags = headerFlags or FLAG_MUSIC_ACTIVE

        val packedNetRingerMood =
            (pulse.networkType.code.toInt() and 0x03) or
                ((pulse.ringerMode.code and 0x03) shl 2) or
                ((pulse.mood.code and 0x0F) shl 4)

        val cleanName = sanitizeDisplayName(pulse.customName).ifBlank { "M" }
        val nameBytes = trimUtf8Bytes(cleanName, MAX_NAME_BYTES)

        val payload = ByteArray(7 + nameBytes.size)
        payload[0] = headerFlags.toByte()
        payload[1] = battery
        payload[2] = packedNetRingerMood.toByte()
        payload[3] = pulse.effectiveApp.code
        payload[4] = pulse.effectiveAction.code
        payload[5] = pulse.effectiveMusic.code
        payload[6] = (pulse.pingCounter and 0xFF).toByte()
        System.arraycopy(nameBytes, 0, payload, 7, nameBytes.size)
        return payload
    }

    /**
     * Sequence Frame 2/2 (<= 19 bytes):
     * [0] 0xC0 | headphoneType(2b) | wifiDirectReady(1b)
     * [1] mediaVolumePercent (0..100)
     * [2] packed(wifiSignalBars 3b, ambientLight 2b, motionState 2b)
     * [3] batteryTempEncoded ((tempTenthsC - 100) / 2, covers 10.0°C..60.0°C)
     * [4] packed(mobileSignalBars 3b, mobileNetworkGen 2b)
     * [5] pingCounter
     * [6..18] UTF-8 customName
     */
    fun encodeSequenceFrame2(pulse: LocalDevicePulse): ByteArray {
        var headerFlags = FRAME_SEQ_2 or (pulse.headphoneType.code and F2_HEADPHONE_MASK)
        if (pulse.wifiDirectReady) headerFlags = headerFlags or F2_WIFI_DIRECT

        val packedWifiLightMotion =
            (pulse.wifiSignalBars.coerceIn(0, 4) and 0x07) or
                ((pulse.ambientLight.code and 0x03) shl 3) or
                ((pulse.motionState.code and 0x03) shl 5)

        val packedMobileSignal =
            (pulse.mobileSignalBars.coerceIn(0, 4) and 0x07) or
                ((pulse.mobileNetworkGen.code and 0x03) shl 3)

        val encodedTemp = (((pulse.batteryTempTenthsC - 100).coerceIn(0, 500)) / 2).toByte()
        val cleanName = sanitizeDisplayName(pulse.customName).ifBlank { "M" }
        val nameBytes = trimUtf8Bytes(cleanName, MAX_NAME_BYTES)

        val payload = ByteArray(6 + nameBytes.size)
        payload[0] = headerFlags.toByte()
        payload[1] = pulse.mediaVolumePercent.coerceIn(0, 100).toByte()
        payload[2] = packedWifiLightMotion.toByte()
        payload[3] = encodedTemp
        payload[4] = packedMobileSignal.toByte()
        payload[5] = (pulse.pingCounter and 0xFF).toByte()
        System.arraycopy(nameBytes, 0, payload, 6, nameBytes.size)
        return payload
    }

    // Backwards-compatible alias
    fun encodeServiceData(pulse: LocalDevicePulse): ByteArray = encodeSequenceFrame1(pulse)

    fun decodeFromServiceData(
        data: ByteArray,
        rawDeviceName: String?,
        deviceAddress: String,
        rssi: Int,
        existingDevice: NearbyDevicePulse? = null,
        nowMillis: Long = System.currentTimeMillis(),
    ): NearbyDevicePulse? {
        if (data.size < 6) return null
        val header = data[0].toInt() and 0xFF
        val version = header and 0xF0

        if (version == FRAME_SEQ_1 && data.size >= 7) {
            val isCharging = (header and FLAG_CHARGING) != 0
            val isScreenOn = (header and FLAG_SCREEN_ON) != 0
            val battery = (data[1].toInt() and 0xFF).coerceIn(0, 100)
            val packed = data[2].toInt() and 0xFF
            val network = NetworkType.fromCode(packed and 0x03)
            val ringer = RingerModeState.fromCode((packed shr 2) and 0x03)
            val mood = MoodTag.fromCode((packed shr 4) and 0x0F)
            val app = AppActivity.fromCode(data[3])
            val action = InAppAction.fromCode(data[4])
            val music = MusicStatus.fromCode(data[5])
            val pingCounter = data[6].toInt() and 0xFF

            val decodedName =
                if (data.size > 7) {
                    String(data, 7, data.size - 7, StandardCharsets.UTF_8).trim()
                } else {
                    ""
                }
            val fallback = rawDeviceName?.let { extractNameFromBleName(it) }.orEmpty()
            val finalName = decodedName.ifBlank { fallback }.ifBlank { "Persona cerca" }

            val canonicalBleName =
                if (!rawDeviceName.isNullOrBlank() && rawDeviceName.startsWith("M-B")) {
                    rawDeviceName
                } else {
                    buildBleName(
                        LocalDevicePulse(
                            customName = finalName,
                            batteryPercent = battery,
                            isCharging = isCharging,
                            isScreenOn = isScreenOn,
                            networkType = network,
                            ringerMode = ringer,
                            mood = mood,
                            activeApp = app,
                            inAppAction = action,
                            musicStatus = music,
                        )
                    )
                }

            return (existingDevice ?: NearbyDevicePulse(
                id = deviceAddress,
                customName = finalName,
                bleBroadcastName = canonicalBleName,
                batteryPercent = battery,
                isCharging = isCharging,
                isScreenOn = isScreenOn,
                networkType = network,
                ringerMode = ringer,
                mood = mood,
                activeApp = app,
                inAppAction = action,
                musicStatus = music,
                rssi = rssi,
                lastSeenMillis = nowMillis,
            )).copy(
                customName = finalName,
                bleBroadcastName = canonicalBleName,
                batteryPercent = battery,
                isCharging = isCharging,
                isScreenOn = isScreenOn,
                networkType = network,
                ringerMode = ringer,
                mood = mood,
                activeApp = app,
                inAppAction = action,
                musicStatus = music,
                pingCounter = pingCounter,
                rssi = rssi,
                lastSeenMillis = nowMillis,
            )
        } else if (version == FRAME_SEQ_2 && data.size >= 6) {
            val headphoneType = HeadphoneType.fromCode(header and F2_HEADPHONE_MASK)
            val wifiDirectReady = (header and F2_WIFI_DIRECT) != 0
            val volume = (data[1].toInt() and 0xFF).coerceIn(0, 100)
            val packedWifiLightMotion = data[2].toInt() and 0xFF
            val wifiBars = (packedWifiLightMotion and 0x07).coerceIn(0, 4)
            val ambientLight = AmbientLightState.fromCode((packedWifiLightMotion shr 3) and 0x03)
            val motionState = MotionState.fromCode((packedWifiLightMotion shr 5) and 0x03)
            val tempTenthsC = 100 + ((data[3].toInt() and 0xFF) * 2)
            val packedMobileSignal = data[4].toInt() and 0xFF
            val mobileBars = (packedMobileSignal and 0x07).coerceIn(0, 4)
            val mobileGen = MobileNetworkGen.fromCode((packedMobileSignal shr 3) and 0x03)
            val pingCounter = data[5].toInt() and 0xFF
            val decodedName =
                if (data.size > 6) {
                    String(data, 6, data.size - 6, StandardCharsets.UTF_8).trim()
                } else {
                    ""
                }
            val finalName =
                decodedName
                    .ifBlank { existingDevice?.customName.orEmpty() }
                    .ifBlank { rawDeviceName?.let { extractNameFromBleName(it) }.orEmpty() }
                    .ifBlank { "Persona cerca" }

            val fallbackMeta = rawDeviceName?.let { BLE_NAME_V2_REGEX.matchEntire(it.trim()) }
            val fallbackBattery =
                existingDevice?.batteryPercent
                    ?: fallbackMeta?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 100)
                    ?: 0
            val fallbackCharging =
                existingDevice?.isCharging ?: (fallbackMeta?.groupValues?.getOrNull(2) == "C")

            val base =
                existingDevice
                    ?: NearbyDevicePulse(
                        id = deviceAddress,
                        customName = finalName,
                        bleBroadcastName = rawDeviceName ?: buildBleName(LocalDevicePulse(customName = finalName, batteryPercent = fallbackBattery, isCharging = fallbackCharging)),
                        batteryPercent = fallbackBattery,
                        isCharging = fallbackCharging,
                        isScreenOn = false,
                        networkType = NetworkType.NONE,
                        ringerMode = RingerModeState.NORMAL,
                        mood = MoodTag.NONE,
                        activeApp = AppActivity.IDLE,
                        inAppAction = InAppAction.SCREEN_OFF,
                        musicStatus = MusicStatus.NONE,
                        rssi = rssi,
                        lastSeenMillis = nowMillis,
                    )

            return base.copy(
                customName = finalName,
                headphoneType = headphoneType,
                mediaVolumePercent = volume,
                wifiSignalBars = wifiBars,
                mobileSignalBars = mobileBars,
                mobileNetworkGen = mobileGen,
                batteryTempTenthsC = tempTenthsC,
                ambientLight = ambientLight,
                motionState = motionState,
                wifiDirectReady = wifiDirectReady,
                pingCounter = pingCounter,
                rssi = rssi,
                lastSeenMillis = nowMillis,
            )
        }
        return null
    }

    fun decodeFromBleName(
        bleName: String,
        deviceAddress: String,
        rssi: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ): NearbyDevicePulse? {
        val trimmed = bleName.trim()
        val matchV2 = BLE_NAME_V2_REGEX.matchEntire(trimmed) ?: return null
        val battery = matchV2.groupValues[1].toIntOrNull()?.coerceIn(0, 100) ?: return null
        val isCharging = matchV2.groupValues[2] == "C"
        val network = NetworkType.fromShortCode(matchV2.groupValues[3])
        val app = AppActivity.fromShortCode(matchV2.groupValues[4])
        val action = InAppAction.fromShortCode(matchV2.groupValues[5])
        val name = matchV2.groupValues[6].trim().ifBlank { "Persona cerca" }
        val inferredMusic =
            when {
                app == AppActivity.LARK_PLAYER -> MusicStatus.LARK_PLAYER
                app == AppActivity.SPOTIFY -> MusicStatus.SPOTIFY
                app == AppActivity.YOUTUBE_MUSIC -> MusicStatus.YOUTUBE_MUSIC
                action == InAppAction.LISTENING_MUSIC -> MusicStatus.PLAYING
                else -> MusicStatus.NONE
            }

        return NearbyDevicePulse(
            id = deviceAddress,
            customName = name,
            bleBroadcastName = trimmed,
            batteryPercent = battery,
            isCharging = isCharging,
            isScreenOn = action != InAppAction.SCREEN_OFF,
            networkType = network,
            ringerMode = RingerModeState.NORMAL,
            mood = MoodTag.NONE,
            activeApp = app,
            inAppAction = action,
            musicStatus = inferredMusic,
            rssi = rssi,
            lastSeenMillis = nowMillis,
        )
    }

    private fun extractNameFromBleName(bleName: String): String? {
        val trimmed = bleName.trim()
        BLE_NAME_V2_REGEX.matchEntire(trimmed)?.let { return it.groupValues[6].trim() }
        return null
    }

    private fun sanitizeDisplayName(input: String): String {
        return input.replace(Regex("[\\r\\n\\t]"), " ").trim()
    }

    private fun trimUtf8Bytes(text: String, maxBytes: Int): ByteArray {
        val raw = text.toByteArray(StandardCharsets.UTF_8)
        if (raw.size <= maxBytes) return raw
        var end = text.length
        while (end > 0) {
            val candidate = text.substring(0, end).toByteArray(StandardCharsets.UTF_8)
            if (candidate.size <= maxBytes) return candidate
            end--
        }
        return ByteArray(0)
    }
}
