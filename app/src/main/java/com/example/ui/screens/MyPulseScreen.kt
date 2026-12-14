package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import com.example.ble.BleProtocol
import com.example.model.AmbientLightState
import com.example.model.MoodTag
import com.example.model.NetworkType
import com.example.model.formatBatteryTempLabel
import com.example.model.formatMediaVolumeLabel
import com.example.ui.MUiState
import com.example.ui.components.CircularBatteryAvatar
import com.example.ui.components.CollapsibleGlassAccordion
import com.example.ui.components.FloatingPillTextInput
import com.example.ui.components.GlassBadgeChip
import com.example.ui.components.OrganicGlassCapsule
import com.example.ui.components.ambientLightIcon
import com.example.ui.components.appActivityAccent
import com.example.ui.components.appActivityIcon
import com.example.ui.components.headphoneIcon
import com.example.ui.components.inAppActionIcon
import com.example.ui.components.motionAccent
import com.example.ui.components.motionIcon
import com.example.ui.components.musicAccent
import com.example.ui.components.musicIcon
import com.example.ui.components.networkAccent
import com.example.ui.components.networkIcon
import com.example.ui.components.networkStatusLabel
import com.example.ui.components.tempIcon
import com.example.ui.components.volumeIcon
import com.example.ui.theme.CoralGlow
import com.example.ui.theme.DeepRoyalBlue
import com.example.ui.theme.LocalCrystalTokens
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.SkyBlueLight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyPulseScreen(
    uiState: MUiState,
    onNameChange: (String) -> Unit,
    onToggleAutoShare: (Boolean) -> Unit,
    onToggleRenameBluetooth: (Boolean) -> Unit,
    onToggleAutoWifiDirect: (Boolean) -> Unit,
    onToggleLightTheme: (Boolean) -> Unit,
    onToggleOnlyActive: (Boolean) -> Unit,
    onToggleWiggles: (Boolean) -> Unit,
    onSelectMood: (MoodTag) -> Unit,
    onSendGreeting: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCrystalTokens.current
    val pulse = uiState.localPulse
    var nameDraft by remember { mutableStateOf(pulse.customName) }
    LaunchedEffect(pulse.customName) {
        if (pulse.customName != nameDraft && nameDraft.isEmpty()) {
            nameDraft = pulse.customName
        }
    }

    var expandAppearance by remember { mutableStateOf(false) }
    var expandConnection by remember { mutableStateOf(false) }
    var expandDetection by remember { mutableStateOf(false) }
    var expandMood by remember { mutableStateOf(false) }
    var showCreatorName by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Clean Hero Identity Capsule + Live Active-Only Preview
            item {
                val batteryTag = BleProtocol.batteryBleTag(pulse.batteryPercent, pulse.isCharging)
                OrganicGlassCapsule(cornerRadius = 36.dp, highlightTint = SkyBlueLight) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CircularBatteryAvatar(
                            name = nameDraft.ifBlank { pulse.customName },
                            batteryPercent = pulse.batteryPercent,
                            isCharging = pulse.isCharging,
                            wigglesEnabled = uiState.wigglesEnabled,
                            size = 66.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text =
                                    if (uiState.isAdvertising) "Compartiendo solo en segundo plano"
                                    else "Transmisión pausada",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textStrong,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            GlassBadgeChip(
                                icon = Icons.Rounded.Bluetooth,
                                label = "$batteryTag · ${uiState.currentBleName}",
                                accent = tokens.accentPrimary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FloatingPillTextInput(
                        value = nameDraft,
                        onValueChange = { updated ->
                            val clean = updated.take(16)
                            nameDraft = clean
                            onNameChange(clean)
                        },
                        placeholder = "Escribe tu nombre aquí",
                        testTag = "device_name_input",
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Active-only preview pills of what the other phone sees right now
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!uiState.showOnlyActiveDetails || pulse.networkType != NetworkType.NONE) {
                            GlassBadgeChip(
                                icon = networkIcon(pulse.networkType),
                                label =
                                    networkStatusLabel(
                                        networkType = pulse.networkType,
                                        wifiBars = pulse.wifiSignalBars,
                                        mobileBars = pulse.mobileSignalBars,
                                        mobileGen = pulse.mobileNetworkGen,
                                    ),
                                accent = networkAccent(pulse.networkType, tokens.isLight),
                            )
                        }
                        GlassBadgeChip(
                            icon = appActivityIcon(pulse.effectiveApp),
                            label = pulse.detectedPackageLabel ?: pulse.effectiveApp.displayName,
                            accent = appActivityAccent(pulse.effectiveApp, tokens.isLight),
                        )
                        GlassBadgeChip(
                            icon = inAppActionIcon(pulse.effectiveAction),
                            label = pulse.effectiveAction.displayName,
                            accent = SkyAzure,
                        )
                        GlassBadgeChip(
                            icon = motionIcon(pulse.motionState),
                            label = pulse.motionState.displayName,
                            accent = motionAccent(pulse.motionState, tokens.isLight),
                        )
                        if (pulse.effectiveMusic.isPlaying) {
                            GlassBadgeChip(
                                icon = musicIcon(pulse.effectiveMusic),
                                label = pulse.effectiveMusic.displayName,
                                accent = musicAccent(pulse.effectiveMusic, tokens.isLight),
                            )
                        }
                        if (pulse.headphonesConnected) {
                            GlassBadgeChip(
                                icon = headphoneIcon(pulse.headphoneType),
                                label = pulse.headphoneType.displayName,
                                accent = DeepRoyalBlue,
                            )
                        }
                        if (pulse.mediaVolumePercent > 0 || !uiState.showOnlyActiveDetails) {
                            GlassBadgeChip(
                                icon = volumeIcon(),
                                label = formatMediaVolumeLabel(pulse.mediaVolumePercent),
                                accent = DeepRoyalBlue,
                            )
                        }
                        if (pulse.ambientLight != AmbientLightState.UNKNOWN) {
                            GlassBadgeChip(
                                icon = ambientLightIcon(pulse.ambientLight),
                                label = pulse.ambientLight.displayName,
                                accent = SkyBlueLight,
                            )
                        }
                        if (pulse.batteryTempTenthsC > 0) {
                            GlassBadgeChip(
                                icon = tempIcon(),
                                label = formatBatteryTempLabel(pulse.batteryTempTenthsC),
                                accent = if (pulse.batteryTempTenthsC >= 390) CoralGlow else SkyAzure,
                            )
                        }
                    }
                }
            }

            // 2. Collapsible Floating Accordion: Mood & Greeting
            item {
                CollapsibleGlassAccordion(
                    title = "Estado flotante y saludo",
                    subtitle = pulse.mood.displayName,
                    icon = Icons.Rounded.AutoAwesome,
                    accent = SkyBlueLight,
                    expanded = expandMood,
                    onToggle = { expandMood = !expandMood },
                    testTag = "accordion_mood",
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MoodTag.entries.forEach { mood ->
                            val selected = pulse.mood == mood
                            Surface(
                                modifier =
                                    Modifier.height(38.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .border(
                                            1.dp,
                                            if (selected) DeepRoyalBlue else tokens.pillBorder,
                                            RoundedCornerShape(99.dp),
                                        )
                                        .clickable { onSelectMood(mood) }
                                        .testTag("chip_mood_${mood.name.lowercase()}"),
                                shape = RoundedCornerShape(99.dp),
                                color =
                                    if (selected) DeepRoyalBlue
                                    else if (tokens.isLight) Color.White.copy(alpha = 0.65f)
                                    else Color.White.copy(alpha = 0.08f),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = mood.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White else tokens.textStrong,
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onSendGreeting,
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("my_pulse_greeting_button"),
                        shape = RoundedCornerShape(99.dp),
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = DeepRoyalBlue,
                                contentColor = Color.White,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WavingHand,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Enviar saludo por BLE", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 3. Collapsible Floating Accordion: Autonomous BLE & Wi-Fi Direct
            item {
                CollapsibleGlassAccordion(
                    title = "Conexión autónoma",
                    subtitle = "${if (uiState.autoShareEnabled) "BLE activo" else "Pausado"} · ${uiState.wifiDirectState.displayName}",
                    icon = Icons.Rounded.Sensors,
                    accent = MintPulse,
                    expanded = expandConnection,
                    onToggle = { expandConnection = !expandConnection },
                    testTag = "accordion_connection",
                ) {
                    AccordionSwitchRow(
                        title = "Compartir automáticamente",
                        subtitle = "Envía estado por BLE sin tocar nada",
                        checked = uiState.autoShareEnabled,
                        onCheckedChange = onToggleAutoShare,
                        testTag = "switch_auto_share",
                    )
                    AccordionSwitchRow(
                        title = "Wi-Fi Direct automático",
                        subtitle = uiState.wifiDirectState.displayName,
                        checked = uiState.autoWifiDirectEnabled,
                        onCheckedChange = onToggleAutoWifiDirect,
                        testTag = "switch_wifi_direct",
                    )
                    AccordionSwitchRow(
                        title = "Nombre BLE único por batería",
                        subtitle = "Código M-B000…M-B100 según porcentaje",
                        checked = uiState.renameSystemBluetooth,
                        onCheckedChange = onToggleRenameBluetooth,
                        testTag = "rename_bt_switch",
                    )
                }
            }

            // 4. Collapsible Floating Accordion: Appearance & Crystal Effects
            item {
                CollapsibleGlassAccordion(
                    title = "Apariencia y cristal",
                    subtitle = if (uiState.isLightTheme) "Modo Blanco Cristalino" else "Modo Oscuro",
                    icon = Icons.Rounded.Palette,
                    accent = DeepRoyalBlue,
                    expanded = expandAppearance,
                    onToggle = { expandAppearance = !expandAppearance },
                    testTag = "accordion_appearance",
                ) {
                    AccordionSwitchRow(
                        title = "Modo Blanco Cristalino",
                        subtitle = "Blanco perlado con azul oscuro y clarito",
                        checked = uiState.isLightTheme,
                        onCheckedChange = onToggleLightTheme,
                        testTag = "light_theme_switch",
                    )
                    AccordionSwitchRow(
                        title = "Mostrar solo lo activo",
                        subtitle = "Oculta tarjetas cuando no están en uso",
                        checked = uiState.showOnlyActiveDetails,
                        onCheckedChange = onToggleOnlyActive,
                        testTag = "switch_only_active",
                    )
                    AccordionSwitchRow(
                        title = "Animaciones flotantes (Wiggles)",
                        subtitle = "Movimiento suave en burbujas y avatares",
                        checked = uiState.wigglesEnabled,
                        onCheckedChange = onToggleWiggles,
                        testTag = "switch_wiggles",
                    )
                }
            }

            // 5. Collapsible Floating Accordion: Deep App Detection (Accessibility + Usage)
            item {
                CollapsibleGlassAccordion(
                    title = "Detección en segundo plano",
                    subtitle =
                        if (uiState.hasAccessibilityEnabled) "Accesibilidad activa"
                        else "Opcional · Toca para configurar",
                    icon =
                        if (uiState.hasAccessibilityEnabled) Icons.Rounded.CheckCircle
                        else Icons.Rounded.AccessibilityNew,
                    accent = if (uiState.hasAccessibilityEnabled) MintPulse else SkyAzure,
                    expanded = expandDetection,
                    onToggle = { expandDetection = !expandDetection },
                    testTag = "accordion_detection",
                ) {
                    Text(
                        text =
                            if (uiState.hasAccessibilityEnabled)
                                "Accesibilidad de M está activa: detecta la app y lo que estás haciendo en segundo plano."
                            else
                                "Activa «M · Detección de actividad» en Accesibilidad para saber qué app usas y si estás escribiendo, viendo video o en música.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textMuted,
                    )
                    Button(
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("open_accessibility_button"),
                        shape = RoundedCornerShape(99.dp),
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = DeepRoyalBlue,
                                contentColor = Color.White,
                            ),
                    ) {
                        Text(
                            text =
                                if (uiState.hasAccessibilityEnabled) "Ajustes de Accesibilidad"
                                else "Activar Accesibilidad",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (!uiState.hasUsageAccess) {
                        Button(
                            onClick = onOpenUsageAccess,
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("open_usage_access_button"),
                            shape = RoundedCornerShape(99.dp),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = SkyBlueLight.copy(alpha = 0.22f),
                                    contentColor = tokens.textStrong,
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Acceso de uso (respaldo)")
                        }
                    }
                }
            }
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.clickable { showCreatorName = !showCreatorName }.testTag("creator_credit_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Creado por MBM", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = "Mostrar nombre", tint = tokens.textMuted, modifier = Modifier.size(16.dp))
                    }
                    if (showCreatorName) Text("Marlon Baez Mendez", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted, modifier = Modifier.testTag("creator_credit_name"))
                }
            }
        }
    }
}

@Composable
private fun AccordionSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val tokens = LocalCrystalTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = tokens.textStrong,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = DeepRoyalBlue,
                ),
        )
    }
}
