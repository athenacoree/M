package com.example

import com.example.ble.BleProtocol
import com.example.model.AmbientLightState
import com.example.model.AppActivity
import com.example.model.HeadphoneType
import com.example.model.InAppAction
import com.example.model.LocalDevicePulse
import com.example.model.MobileNetworkGen
import com.example.model.MoodTag
import com.example.model.MotionState
import com.example.model.MusicStatus
import com.example.model.NetworkType
import com.example.model.ProximityZone
import com.example.model.RingerModeState
import com.example.model.formatBatteryTempLabel
import com.example.model.formatMediaVolumeLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BleProtocolTest {

    @Test
    fun everyBatteryPercentGeneratesUniqueBleNameAndDualSequenceMergesCleanly() {
        val generatedNames = mutableSetOf<String>()
        for (percent in 0..100) {
            val headphone =
                when (percent % 3) {
                    1 -> HeadphoneType.BLUETOOTH
                    2 -> HeadphoneType.WIRED
                    else -> HeadphoneType.NONE
                }
            val motion =
                when (percent % 3) {
                    1 -> MotionState.WALKING
                    2 -> MotionState.MOVING
                    else -> MotionState.STILL
                }
            val pulse = LocalDevicePulse(
                customName = "Sofia",
                batteryPercent = percent,
                isCharging = percent % 2 == 0,
                isScreenOn = percent % 3 != 0,
                networkType = NetworkType.WIFI_AND_DATA,
                ringerMode = RingerModeState.VIBRATE,
                mood = MoodTag.ON_THE_WAY,
                activeApp = AppActivity.WHATSAPP,
                inAppAction = InAppAction.TYPING,
                musicStatus = MusicStatus.LARK_PLAYER,
                headphoneType = headphone,
                mediaVolumePercent = 72,
                wifiSignalBars = 4,
                mobileSignalBars = 3,
                mobileNetworkGen = MobileNetworkGen.G5,
                batteryTempTenthsC = 320,
                ambientLight = AmbientLightState.DARK,
                motionState = motion,
                wifiDirectReady = true,
                pingCounter = percent,
            )
            val bleName = BleProtocol.buildBleName(pulse)
            assertTrue("Duplicate BLE name for $percent%", generatedNames.add(bleName))
            assertTrue("BLE name too long: ${bleName.length}", bleName.length <= 29)
            assertTrue("Missing M-B prefix", bleName.startsWith("M-B"))

            val frame1 = BleProtocol.encodeSequenceFrame1(pulse)
            val frame2 = BleProtocol.encodeSequenceFrame2(pulse)
            assertTrue("Frame 1 exceeds 20 bytes", frame1.size <= 20)
            assertTrue("Frame 2 exceeds 20 bytes", frame2.size <= 20)

            val afterFrame1 = BleProtocol.decodeFromServiceData(
                data = frame1,
                rawDeviceName = bleName,
                deviceAddress = "AA:BB:CC:DD:EE:FF",
                rssi = -52,
            )
            assertNotNull(afterFrame1)

            val afterFrame2 = BleProtocol.decodeFromServiceData(
                data = frame2,
                rawDeviceName = bleName,
                deviceAddress = "AA:BB:CC:DD:EE:FF",
                rssi = -52,
                existingDevice = afterFrame1,
            )
            assertNotNull(afterFrame2)
            assertEquals(percent, afterFrame2?.batteryPercent)
            assertEquals(pulse.isCharging, afterFrame2?.isCharging)
            assertEquals(pulse.isScreenOn, afterFrame2?.isScreenOn)
            assertEquals(RingerModeState.VIBRATE, afterFrame2?.ringerMode)
            assertEquals(MoodTag.ON_THE_WAY, afterFrame2?.mood)
            assertEquals(AppActivity.WHATSAPP, afterFrame2?.activeApp)
            assertEquals(pulse.effectiveAction, afterFrame2?.inAppAction)
            assertEquals(MusicStatus.LARK_PLAYER, afterFrame2?.musicStatus)
            assertEquals(headphone, afterFrame2?.headphoneType)
            assertEquals(headphone.isConnected, afterFrame2?.headphonesConnected)
            assertEquals(72, afterFrame2?.mediaVolumePercent)
            assertEquals(4, afterFrame2?.wifiSignalBars)
            assertEquals(3, afterFrame2?.mobileSignalBars)
            assertEquals(MobileNetworkGen.G5, afterFrame2?.mobileNetworkGen)
            assertEquals(320, afterFrame2?.batteryTempTenthsC)
            assertEquals(AmbientLightState.DARK, afterFrame2?.ambientLight)
            assertEquals(motion, afterFrame2?.motionState)
            assertEquals(true, afterFrame2?.wifiDirectReady)
            assertEquals(ProximityZone.VERY_CLOSE, afterFrame2?.proximityZone)
        }
        assertEquals(101, generatedNames.size)
        assertEquals("Vol alto · 80%", formatMediaVolumeLabel(80))
        assertEquals("Vol medio · 50%", formatMediaVolumeLabel(50))
        assertEquals("Vol bajo · 20%", formatMediaVolumeLabel(20))
        assertEquals("39°C · Calentándose", formatBatteryTempLabel(395))
        assertEquals("30°C · Normal", formatBatteryTempLabel(300))
    }
}
