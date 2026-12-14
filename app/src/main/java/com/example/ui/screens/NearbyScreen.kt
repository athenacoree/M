package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AmbientLightState
import com.example.model.ConnectionChannel
import com.example.model.HeadphoneType
import com.example.model.MoodTag
import com.example.model.MotionState
import com.example.model.NearbyDevicePulse
import com.example.model.NetworkType
import com.example.model.RingerModeState
import com.example.model.formatBatteryTempLabel
import com.example.model.formatMediaVolumeLabel
import com.example.ui.MUiState
import com.example.ui.components.CircularBatteryAvatar
import com.example.ui.components.FloatingWiggleBox
import com.example.ui.components.GlassBadgeChip
import com.example.ui.components.OrganicGlassCapsule
import com.example.ui.components.WiggleEqualizerBars
import com.example.ui.components.ambientLightIcon
import com.example.ui.components.appActivityAccent
import com.example.ui.components.appActivityIcon
import com.example.ui.components.batteryAccentColor
import com.example.ui.components.headphoneIcon
import com.example.ui.components.inAppActionIcon
import com.example.ui.components.motionAccent
import com.example.ui.components.motionIcon
import com.example.ui.components.musicAccent
import com.example.ui.components.musicIcon
import com.example.ui.components.networkAccent
import com.example.ui.components.networkIcon
import com.example.ui.components.networkStatusLabel
import com.example.ui.components.proximityAccent
import com.example.ui.components.ringerModeIcon
import com.example.ui.components.tempIcon
import com.example.ui.components.volumeIcon
import com.example.ui.theme.CoralGlow
import com.example.ui.theme.DeepRoyalBlue
import com.example.ui.theme.LocalCrystalTokens
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.SkyBlueLight

@Composable
fun NearbyScreen(
    uiState: MUiState,
    onRequestPermissions: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onSelectDevice: (String) -> Unit,
    onSendGreeting: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCrystalTokens.current

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!uiState.hasBlePermissions) {
                item {
                    OrganicGlassCapsule(highlightTint = SkyBlueLight) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier.size(46.dp)
                                        .clip(CircleShape)
                                        .background(SkyBlueLight.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bluetooth,
                                    contentDescription = null,
                                    tint = tokens.accentPrimary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Activa los permisos para empezar",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textStrong,
                                )
                                Text(
                                    text = "M funcionará de forma autónoma apenas concedas acceso.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textMuted,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onRequestPermissions,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("grant_ble_permissions_button"),
                            shape = RoundedCornerShape(99.dp),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = DeepRoyalBlue,
                                    contentColor = Color.White,
                                ),
                        ) {
                            Text("Activar ahora", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (!uiState.isBluetoothEnabled) {
                item {
                    OrganicGlassCapsule(highlightTint = CoralGlow) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BluetoothDisabled,
                                contentDescription = null,
                                tint = CoralGlow,
                                modifier = Modifier.size(30.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bluetooth apagado",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textStrong,
                                )
                                Text(
                                    text = "Enciéndelo para conectar automáticamente con personas cercanas.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textMuted,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onOpenBluetoothSettings,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_bt_settings_button"),
                            shape = RoundedCornerShape(99.dp),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = CoralGlow,
                                    contentColor = Color.White,
                                ),
                        ) {
                            Text("Encender Bluetooth", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            val heroDevice = uiState.selectedDevice
            if (heroDevice == null) {
                item {
                    EmptyNearbyOrb(
                        isSearching = uiState.isSearching,
                        wigglesEnabled = uiState.wigglesEnabled,
                    )
                }
            } else {
                item(key = "hero_${heroDevice.id}") {
                    AnimatedContent(
                        targetState = heroDevice,
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                        label = "hero_device_transition",
                    ) { device ->
                        HeroOrganicNearbyCard(
                            device = device,
                            showOnlyActive = uiState.showOnlyActiveDetails,
                            wigglesEnabled = uiState.wigglesEnabled,
                            onSendGreeting = onSendGreeting,
                        )
                    }
                }

                if (uiState.nearbyDevices.size > 1) {
                    item {
                        OrganicGlassCapsule(cornerRadius = 30.dp, highlightTint = SkyBlueLight) {
                            Text(
                                text = "También cerca (${uiState.nearbyDevices.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.textMuted,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.nearbyDevices.forEach { device ->
                                    NearbyCompactPillRow(
                                        device = device,
                                        selected = device.id == heroDevice.id,
                                        onClick = { onSelectDevice(device.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroOrganicNearbyCard(
    device: NearbyDevicePulse,
    showOnlyActive: Boolean,
    wigglesEnabled: Boolean,
    onSendGreeting: () -> Unit,
) {
    val tokens = LocalCrystalTokens.current
    val batteryColor = batteryAccentColor(device.batteryPercent, tokens.isLight)
    val appColor = appActivityAccent(device.activeApp, tokens.isLight)
    val musicColor = musicAccent(device.musicStatus, tokens.isLight)
    val proxColor = proximityAccent(device.proximityZone, tokens.isLight)
    val greetingActive = (System.currentTimeMillis() - device.receivedGreetingAtMillis) < 5500L

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AnimatedVisibility(visible = greetingActive) {
            OrganicGlassCapsule(
                cornerRadius = 99.dp,
                highlightTint = SkyBlueLight,
                paddingHorizontal = 18.dp,
                paddingVertical = 12.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FloatingWiggleBox(enabled = wigglesEnabled, amplitudeDp = 3f, wiggleDegrees = 14f, durationMillis = 650) {
                        Icon(
                            imageVector = Icons.Rounded.WavingHand,
                            contentDescription = "Saludo recibido",
                            tint = SkyBlueLight,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        text = "¡${device.customName} te saludó!",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textStrong,
                    )
                }
            }
        }

        // Main Organic Capsule
        OrganicGlassCapsule(
            cornerRadius = 36.dp,
            highlightTint = if (device.isLowBattery) CoralGlow else SkyBlueLight,
        ) {
            // Identity + Circular Battery Arc
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CircularBatteryAvatar(
                    name = device.customName,
                    batteryPercent = device.batteryPercent,
                    isCharging = device.isCharging,
                    wigglesEnabled = wigglesEnabled,
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = device.customName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.textStrong,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (device.mood != MoodTag.NONE) {
                            FloatingWiggleBox(enabled = wigglesEnabled, amplitudeDp = 2f, wiggleDegrees = 3f) {
                                GlassBadgeChip(
                                    icon = Icons.Rounded.AutoAwesome,
                                    label = device.mood.displayName,
                                    accent = SkyBlueLight,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${device.batteryPercent}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = batteryColor,
                            fontWeight = FontWeight.Bold,
                        )
                        if (device.isCharging) {
                            GlassBadgeChip(
                                icon = Icons.Rounded.Bolt,
                                label = "Cargando",
                                accent = SkyAzure,
                            )
                        } else if (device.isLowBattery) {
                            GlassBadgeChip(
                                icon = Icons.Rounded.BatteryAlert,
                                label = "Batería baja",
                                accent = CoralGlow,
                            )
                        }
                        GlassBadgeChip(
                            icon = Icons.Rounded.NearMe,
                            label = "${device.proximityZone.label} (${device.proximityZone.detail})",
                            accent = proxColor,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Active Now Spotlight Pill (Shows ONLY what they are actively doing right now!)
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = appColor.copy(alpha = if (tokens.isLight) 0.14f else 0.22f),
                modifier =
                    Modifier.fillMaxWidth()
                        .border(1.dp, appColor.copy(alpha = 0.35f), RoundedCornerShape(99.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FloatingWiggleBox(enabled = wigglesEnabled, amplitudeDp = 2.5f, wiggleDegrees = 4f) {
                        Icon(
                            imageVector = appActivityIcon(device.activeApp),
                            contentDescription = device.activeApp.displayName,
                            tint = appColor,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (device.isScreenOn) device.activeApp.displayName else "Teléfono en reposo",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textStrong,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = inAppActionIcon(device.inAppAction),
                                contentDescription = null,
                                tint = appColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = device.inAppAction.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textMuted,
                            )
                        }
                    }
                    if (device.musicStatus.isPlaying) {
                        WiggleEqualizerBars(color = musicColor, active = true)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Flowing Organic Active-Only Wiggle Pills (No boxy squares!)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Connection + Signal Bars (Wi-Fi / 4G / 5G)
                if (!showOnlyActive || device.networkType != NetworkType.NONE) {
                    GlassBadgeChip(
                        icon = networkIcon(device.networkType),
                        label =
                            networkStatusLabel(
                                networkType = device.networkType,
                                wifiBars = device.wifiSignalBars,
                                mobileBars = device.mobileSignalBars,
                                mobileGen = device.mobileNetworkGen,
                            ),
                        accent = networkAccent(device.networkType, tokens.isLight),
                    )
                }

                // Current Motion (Quieto / Caminando / En movimiento)
                val isMovingNow = device.motionState != MotionState.STILL
                FloatingWiggleBox(
                    enabled = wigglesEnabled && isMovingNow,
                    amplitudeDp = 2.5f,
                    wiggleDegrees = 3.5f,
                    durationMillis = 1200,
                ) {
                    GlassBadgeChip(
                        icon = motionIcon(device.motionState),
                        label = device.motionState.displayName,
                        accent = motionAccent(device.motionState, tokens.isLight),
                    )
                }

                // Music pill (only when actually playing if showOnlyActive is on)
                if (device.musicStatus.isPlaying || !showOnlyActive) {
                    GlassBadgeChip(
                        icon = musicIcon(device.musicStatus),
                        label = device.musicStatus.displayName,
                        accent = musicColor,
                    )
                }

                // Headphones pill (Bluetooth vs Wired vs Speaker)
                if (device.headphonesConnected || !showOnlyActive) {
                    GlassBadgeChip(
                        icon = headphoneIcon(device.headphoneType),
                        label = device.headphoneType.displayName,
                        accent = if (device.headphoneType == HeadphoneType.BLUETOOTH) SkyAzure else DeepRoyalBlue,
                    )
                }

                // Media Volume level (Bajo / Medio / Alto + %)
                if (device.musicStatus.isPlaying || device.headphonesConnected || device.mediaVolumePercent > 0 || !showOnlyActive) {
                    GlassBadgeChip(
                        icon = volumeIcon(),
                        label = formatMediaVolumeLabel(device.mediaVolumePercent),
                        accent = DeepRoyalBlue,
                    )
                }

                // Ambient Light sensor level
                if (device.ambientLight != AmbientLightState.UNKNOWN) {
                    GlassBadgeChip(
                        icon = ambientLightIcon(device.ambientLight),
                        label = device.ambientLight.displayName,
                        accent = SkyBlueLight,
                    )
                }

                // Battery temperature (Normal / Tibio / Calentándose)
                if (device.batteryTempTenthsC > 0) {
                    GlassBadgeChip(
                        icon = tempIcon(),
                        label = formatBatteryTempLabel(device.batteryTempTenthsC),
                        accent = if (device.batteryTempTenthsC >= 390) CoralGlow else SkyAzure,
                    )
                }

                // Ringer Mode (shown when vibrate/silent or all-mode)
                if (device.ringerMode != RingerModeState.NORMAL || !showOnlyActive) {
                    GlassBadgeChip(
                        icon = ringerModeIcon(device.ringerMode),
                        label = device.ringerMode.displayName,
                        accent = DeepRoyalBlue,
                    )
                }

                // Connection channel & unique BLE battery code
                if (device.connectionChannel == ConnectionChannel.BLE_AND_WIFI_DIRECT) {
                    GlassBadgeChip(
                        icon = Icons.Rounded.WifiTethering,
                        label = "Wi-Fi Direct ⚡",
                        accent = MintPulse,
                    )
                }

                GlassBadgeChip(
                    icon = Icons.Rounded.Bluetooth,
                    label = device.bleBroadcastName,
                    accent = tokens.accentPrimary,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sleek Pill Greeting Action
            Surface(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onSendGreeting)
                        .testTag("send_greeting_button"),
                shape = RoundedCornerShape(99.dp),
                color = DeepRoyalBlue,
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WavingHand,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Enviar saludo",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun NearbyCompactPillRow(
    device: NearbyDevicePulse,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalCrystalTokens.current
    val batteryColor = batteryAccentColor(device.batteryPercent, tokens.isLight)
    Surface(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(99.dp))
                .border(
                    width = 1.dp,
                    color = if (selected) SkyBlueLight else tokens.pillBorder,
                    shape = RoundedCornerShape(99.dp),
                )
                .clickable(onClick = onClick)
                .testTag("nearby_device_${device.id}"),
        color =
            if (selected) SkyBlueLight.copy(alpha = 0.16f)
            else if (tokens.isLight) Color.White.copy(alpha = 0.58f)
            else Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(99.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(36.dp)
                        .clip(CircleShape)
                        .background(batteryColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${device.batteryPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = batteryColor,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.customName,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textStrong,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${device.proximityZone.label} · ${device.activeApp.displayName} · ${device.inAppAction.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EmptyNearbyOrb(
    isSearching: Boolean,
    wigglesEnabled: Boolean,
) {
    val tokens = LocalCrystalTokens.current
    val transition = rememberInfiniteTransition(label = "nearby_ripples")
    val ring1 by
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
            label = "ring1",
        )
    val ring2 by
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    tween(2400, delayMillis = 1100, easing = LinearEasing),
                    RepeatMode.Restart,
                ),
            label = "ring2",
        )

    OrganicGlassCapsule(cornerRadius = 38.dp, highlightTint = SkyBlueLight) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.size(144.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxR = size.minDimension / 2f
                    if (isSearching) {
                        drawCircle(
                            color = SkyBlueLight.copy(alpha = (1f - ring1) * 0.55f),
                            radius = maxR * ring1,
                            style = Stroke(width = 3.5f),
                        )
                        drawCircle(
                            color = DeepRoyalBlue.copy(alpha = (1f - ring2) * 0.35f),
                            radius = maxR * ring2,
                            style = Stroke(width = 3f),
                        )
                    }
                }

                FloatingWiggleBox(enabled = wigglesEnabled, amplitudeDp = 4f, wiggleDegrees = 4f) {
                    Box(
                        modifier =
                            Modifier.size(74.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(DeepRoyalBlue, SkyBlueLight)))
                                .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isSearching) Icons.Rounded.BluetoothSearching else Icons.Rounded.People,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isSearching) "Buscando personas cerca…" else "Esperando conexión cercana",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textStrong,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Cuando otro teléfono con M esté cerca, aparecerá aquí automáticamente sin tocar nada.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}
