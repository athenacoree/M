package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SignalWifiOff
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AmbientLightState
import com.example.model.AppActivity
import com.example.model.HeadphoneType
import com.example.model.InAppAction
import com.example.model.MobileNetworkGen
import com.example.model.MotionState
import com.example.model.MusicStatus
import com.example.model.NetworkType
import com.example.model.ProximityZone
import com.example.model.RingerModeState
import com.example.ui.MScreenTab
import com.example.ui.theme.AmberSpark
import com.example.ui.theme.CoralGlow
import com.example.ui.theme.DeepRoyalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalCrystalTokens
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MintBright
import com.example.ui.theme.MintPulse
import com.example.ui.theme.PearlWhiteBg
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.SkyBlueLight
import com.example.ui.theme.SoftLavender
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CrystalAuroraBackdrop(
    isLightTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "crystal_backdrop")
    val drift by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 15000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "backdrop_drift",
        )

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(if (isLightTheme) PearlWhiteBg else MidnightVoid)
    ) {
        val drawableRes =
            if (isLightTheme) R.drawable.img_white_glass_bg_1797268548633
            else R.drawable.img_aurora_glass_bg_1797267500909

        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier.fillMaxSize()
                    .alpha(if (isLightTheme) 0.80f else 0.65f)
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(22.dp)
                        else Modifier
                    ),
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val orb1Color = if (isLightTheme) SkyBlueLight.copy(alpha = 0.25f) else ElectricCyan.copy(alpha = 0.26f)
            val orb2Color = if (isLightTheme) DeepRoyalBlue.copy(alpha = 0.14f) else SoftLavender.copy(alpha = 0.26f)
            val orb3Color = if (isLightTheme) Color(0xFF93D5FF).copy(alpha = 0.30f) else MintBright.copy(alpha = 0.14f)

            val c1 = Offset(w * (0.20f + 0.08f * cos(drift)), h * (0.18f + 0.06f * sin(drift)))
            drawCircle(
                brush = Brush.radialGradient(listOf(orb1Color, Color.Transparent), c1, w * 0.65f),
                radius = w * 0.65f,
                center = c1,
            )
            val c2 = Offset(w * (0.82f - 0.08f * sin(drift)), h * (0.60f + 0.07f * cos(drift)))
            drawCircle(
                brush = Brush.radialGradient(listOf(orb2Color, Color.Transparent), c2, w * 0.68f),
                radius = w * 0.68f,
                center = c2,
            )
            val c3 = Offset(w * (0.45f + 0.09f * sin(drift * 0.75f)), h * (0.88f - 0.05f * cos(drift)))
            drawCircle(
                brush = Brush.radialGradient(listOf(orb3Color, Color.Transparent), c3, w * 0.52f),
                radius = w * 0.52f,
                center = c3,
            )
        }
    }
}

/**
 * Soft organic floating glass capsule (34.dp squircle) replacing boxy square containers.
 */
@Composable
fun OrganicGlassCapsule(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 34.dp,
    highlightTint: Color? = null,
    paddingHorizontal: Dp = 20.dp,
    paddingVertical: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalCrystalTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    val topHighlight =
        highlightTint?.copy(alpha = if (tokens.isLight) 0.12f else 0.18f) ?: tokens.panelHighlight
    val glassGradient =
        Brush.verticalGradient(
            colors = listOf(topHighlight, tokens.panelBaseTop, tokens.panelBaseBottom)
        )
    val specularBorder =
        Brush.linearGradient(
            colors =
                listOf(
                    tokens.panelBorderTop,
                    tokens.panelBorderBottom,
                    highlightTint?.copy(alpha = 0.30f) ?: tokens.panelBorderBottom,
                )
        )

    Surface(
        modifier =
            modifier
                .clip(shape)
                .background(glassGradient, shape)
                .border(BorderStroke(1.2.dp, specularBorder), shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        color = Color.Transparent,
        shape = shape,
        tonalElevation = 0.dp,
        shadowElevation = if (tokens.isLight) 6.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = paddingHorizontal, vertical = paddingVertical),
            content = content,
        )
    }
}

/**
 * Floating collapsible accordion glass panel for grouping settings cleanly without clutter.
 */
@Composable
fun CollapsibleGlassAccordion(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalCrystalTokens.current
    val chevronRotation by
        animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            animationSpec = tween(240),
            label = "accordion_chevron",
        )

    OrganicGlassCapsule(
        modifier = modifier.fillMaxWidth().testTag(testTag),
        cornerRadius = 30.dp,
        highlightTint = if (expanded) accent else null,
        paddingHorizontal = 18.dp,
        paddingVertical = 14.dp,
        onClick = onToggle,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(42.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (tokens.isLight) 0.14f else 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(21.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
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

            Box(
                modifier =
                    Modifier.size(34.dp)
                        .clip(CircleShape)
                        .background(tokens.accentPrimary.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Contraer" else "Desplegar",
                    tint = tokens.accentPrimary,
                    modifier = Modifier.rotate(chevronRotation),
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }
}

@Composable
fun FloatingPillTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "",
) {
    val tokens = LocalCrystalTokens.current
    val bg =
        if (tokens.isLight) Color.White.copy(alpha = 0.78f)
        else Color.White.copy(alpha = 0.08f)

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .border(1.dp, tokens.pillBorder, RoundedCornerShape(99.dp))
                .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(99.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = tokens.accentPrimary,
                modifier = Modifier.size(18.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textMuted.copy(alpha = 0.65f),
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(color = tokens.textStrong),
                    cursorBrush = SolidColor(tokens.accentPrimary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun CircularBatteryAvatar(
    name: String,
    batteryPercent: Int,
    isCharging: Boolean,
    wigglesEnabled: Boolean,
    size: Dp = 74.dp,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCrystalTokens.current
    val ringColor = batteryAccentColor(batteryPercent, tokens.isLight)
    val animatedSweep by
        animateFloatAsState(
            targetValue = (batteryPercent.coerceIn(0, 100) / 100f) * 360f,
            animationSpec = tween(700, easing = FastOutSlowInEasing),
            label = "battery_arc",
        )

    FloatingWiggleBox(
        modifier = modifier,
        enabled = wigglesEnabled,
        amplitudeDp = 3f,
        wiggleDegrees = 2.8f,
        durationMillis = 2700,
    ) {
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 5.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
                drawArc(
                    color = ringColor.copy(alpha = 0.16f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(SkyBlueLight, ringColor, SkyBlueLight)),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }

            Box(
                modifier =
                    Modifier.size(size - 14.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(DeepRoyalBlue, SkyBlueLight))),
                contentAlignment = Alignment.Center,
            ) {
                val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"
                Text(
                    text = initial,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (isCharging) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Cargando",
                    tint = SkyBlueLight,
                    modifier =
                        Modifier.align(Alignment.BottomEnd)
                            .offset { IntOffset(2, 2) }
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(3.dp),
                )
            }
        }
    }
}

@Composable
fun FloatingWiggleBox(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    amplitudeDp: Float = 4f,
    wiggleDegrees: Float = 2.4f,
    durationMillis: Int = 2600,
    phaseOffset: Float = 0f,
    content: @Composable BoxScope.() -> Unit,
) {
    if (!enabled) {
        Box(modifier = modifier, content = content)
        return
    }
    val transition = rememberInfiniteTransition(label = "wiggle_box")
    val phase by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = durationMillis, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "wiggle_phase",
        )
    val yFloat = sin(phase + phaseOffset) * amplitudeDp
    val rot = cos(phase + phaseOffset) * wiggleDegrees

    Box(
        modifier =
            modifier.graphicsLayer {
                translationY = yFloat * density
                rotationZ = rot
            },
        content = content,
    )
}

@Composable
fun DynamicTopGlassPill(
    isBroadcasting: Boolean,
    isSearching: Boolean,
    bleName: String,
    isLightTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCrystalTokens.current
    val dotColor by
        animateColorAsState(
            targetValue =
                when {
                    isBroadcasting -> MintPulse
                    isSearching -> SkyBlueLight
                    else -> tokens.accentPrimary
                },
            label = "pill_dot_color",
        )

    val transition = rememberInfiniteTransition(label = "top_pill_pulse")
    val pulseScale by
        transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.28f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(1050, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "pill_pulse",
        )

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier =
                Modifier.widthIn(max = 560.dp)
                    .border(
                        width = 1.dp,
                        brush =
                            Brush.horizontalGradient(
                                listOf(tokens.pillBorder, SkyBlueLight.copy(alpha = 0.45f), tokens.pillBorder)
                            ),
                        shape = RoundedCornerShape(99.dp),
                    ),
            shape = RoundedCornerShape(99.dp),
            color = tokens.pillContainer,
            shadowElevation = if (tokens.isLight) 8.dp else 4.dp,
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier =
                            Modifier.size(12.dp)
                                .scale(if (isBroadcasting || isSearching) pulseScale else 1f)
                                .clip(CircleShape)
                                .background(dotColor.copy(alpha = 0.28f))
                    )
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text =
                            when {
                                isBroadcasting -> "M · Autónomo en vivo"
                                isSearching -> "M · Buscando cerca"
                                else -> "M"
                            },
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.textStrong,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = bleName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tokens.isLight) SkyAzure else ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (isBroadcasting) {
                    WiggleEqualizerBars(color = MintPulse, active = true)
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.size(40.dp).testTag("top_theme_toggle"),
                ) {
                    Icon(
                        imageVector = if (isLightTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = if (isLightTheme) "Modo oscuro" else "Modo blanco",
                        tint = tokens.accentPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingGlassBottomBar(
    activeTab: MScreenTab,
    nearbyCount: Int,
    onSelectTab: (MScreenTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCrystalTokens.current
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier =
                Modifier.widthIn(max = 340.dp)
                    .border(1.dp, tokens.pillBorder, RoundedCornerShape(99.dp)),
            shape = RoundedCornerShape(99.dp),
            color = tokens.pillContainer,
            shadowElevation = 14.dp,
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BottomDockPillItem(
                    label = stringResource(R.string.nav_nearby),
                    icon = Icons.Rounded.People,
                    selected = activeTab == MScreenTab.NEARBY,
                    badgeCount = nearbyCount,
                    testTag = "nav_tab_nearby",
                    onClick = { onSelectTab(MScreenTab.NEARBY) },
                    modifier = Modifier.weight(1f),
                )
                BottomDockPillItem(
                    label = stringResource(R.string.nav_my_pulse),
                    icon = Icons.Rounded.Person,
                    selected = activeTab == MScreenTab.MY_PULSE,
                    badgeCount = 0,
                    testTag = "nav_tab_my_pulse",
                    onClick = { onSelectTab(MScreenTab.MY_PULSE) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BottomDockPillItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCrystalTokens.current
    val bgBrush =
        if (selected) {
            if (tokens.isLight) {
                Brush.horizontalGradient(listOf(DeepRoyalBlue, Color(0xFF1E4EAE)))
            } else {
                Brush.horizontalGradient(listOf(ElectricCyan.copy(alpha = 0.28f), SoftLavender.copy(alpha = 0.28f)))
            }
        } else {
            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
        }

    val contentColor by
        animateColorAsState(
            targetValue = if (selected) Color.White else tokens.textMuted,
            label = "dock_item_color",
        )

    Box(
        modifier =
            modifier
                .height(48.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(bgBrush)
                .then(
                    if (selected && !tokens.isLight) {
                        Modifier.border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                    } else {
                        Modifier
                    }
                )
                .clickable(onClick = onClick)
                .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(19.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
            if (badgeCount > 0) {
                Box(
                    modifier =
                        Modifier.clip(CircleShape)
                            .background(if (selected) SkyBlueLight else DeepRoyalBlue)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun WiggleEqualizerBars(
    color: Color,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val h1 by
        transition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
            label = "h1",
        )
    val h2 by
        transition.animateFloat(
            initialValue = 0.9f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
            label = "h2",
        )
    val h3 by
        transition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(360), RepeatMode.Reverse),
            label = "h3",
        )

    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val heights = if (active) listOf(h1, h2, h3, (h1 + h2) * 0.5f) else listOf(0.25f, 0.25f, 0.25f, 0.25f)
        heights.forEach { fraction ->
            Box(
                modifier =
                    Modifier.width(3.dp)
                        .height((14f * fraction).dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(color)
            )
        }
    }
}

@Composable
fun GlassBadgeChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCrystalTokens.current
    Surface(
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(99.dp)),
        shape = RoundedCornerShape(99.dp),
        color = accent.copy(alpha = if (tokens.isLight) 0.11f else 0.18f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = tokens.textStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

fun batteryAccentColor(percent: Int, isLight: Boolean = true): Color =
    when {
        percent >= 55 -> if (isLight) DeepRoyalBlue else MintBright
        percent >= 20 -> AmberSpark
        else -> CoralGlow
    }

fun proximityAccent(zone: ProximityZone, isLight: Boolean): Color =
    when (zone) {
        ProximityZone.VERY_CLOSE -> MintPulse
        ProximityZone.CLOSE -> if (isLight) SkyAzure else ElectricCyan
        ProximityZone.MEDIUM -> AmberSpark
        ProximityZone.FAR -> CoralGlow
    }

fun networkIcon(networkType: NetworkType): ImageVector =
    when (networkType) {
        NetworkType.WIFI -> Icons.Rounded.Wifi
        NetworkType.MOBILE_DATA -> Icons.Rounded.CellTower
        NetworkType.WIFI_AND_DATA -> Icons.Rounded.Wifi
        NetworkType.NONE -> Icons.Rounded.SignalWifiOff
    }

fun networkAccent(networkType: NetworkType, isLight: Boolean = true): Color =
    when (networkType) {
        NetworkType.WIFI -> if (isLight) SkyAzure else ElectricCyan
        NetworkType.MOBILE_DATA -> if (isLight) DeepRoyalBlue else SoftLavender
        NetworkType.WIFI_AND_DATA -> MintPulse
        NetworkType.NONE -> CoralGlow
    }

fun appActivityIcon(app: AppActivity): ImageVector =
    when (app) {
        AppActivity.WHATSAPP -> Icons.Rounded.ChatBubble
        AppActivity.LARK_PLAYER -> Icons.Rounded.Headphones
        AppActivity.SPOTIFY -> Icons.Rounded.GraphicEq
        AppActivity.YOUTUBE, AppActivity.YOUTUBE_MUSIC -> Icons.Rounded.PlayCircle
        AppActivity.INSTAGRAM, AppActivity.TIKTOK -> Icons.Rounded.PhotoCamera
        AppActivity.TELEGRAM, AppActivity.FACEBOOK -> Icons.Rounded.ChatBubble
        AppActivity.CHROME -> Icons.Rounded.Language
        AppActivity.M_APP -> Icons.Rounded.Bluetooth
        AppActivity.IDLE, AppActivity.OTHER -> Icons.Rounded.PhoneAndroid
    }

fun appActivityAccent(app: AppActivity, isLight: Boolean = true): Color =
    when (app) {
        AppActivity.WHATSAPP -> MintPulse
        AppActivity.LARK_PLAYER -> AmberSpark
        AppActivity.SPOTIFY -> MintPulse
        AppActivity.YOUTUBE, AppActivity.YOUTUBE_MUSIC -> CoralGlow
        AppActivity.INSTAGRAM -> Color(0xFFEC4899)
        AppActivity.TIKTOK -> if (isLight) SkyAzure else ElectricCyan
        AppActivity.TELEGRAM -> SkyAzure
        AppActivity.FACEBOOK -> DeepRoyalBlue
        AppActivity.M_APP -> if (isLight) DeepRoyalBlue else ElectricCyan
        else -> SoftLavender
    }

fun inAppActionIcon(action: InAppAction): ImageVector =
    when (action) {
        InAppAction.TYPING -> Icons.Rounded.Edit
        InAppAction.CHATTING -> Icons.Rounded.ChatBubble
        InAppAction.LISTENING_MUSIC -> Icons.Rounded.MusicNote
        InAppAction.WATCHING_VIDEO -> Icons.Rounded.PlayCircle
        InAppAction.IN_CALL -> Icons.Rounded.Call
        InAppAction.BROWSING -> Icons.Rounded.Explore
        InAppAction.SCREEN_OFF -> Icons.Rounded.Lock
        InAppAction.ACTIVE -> Icons.Rounded.PhoneAndroid
    }

fun ringerModeIcon(mode: RingerModeState): ImageVector =
    when (mode) {
        RingerModeState.NORMAL -> Icons.Rounded.NotificationsActive
        RingerModeState.VIBRATE -> Icons.Rounded.Vibration
        RingerModeState.SILENT -> Icons.Rounded.NotificationsOff
    }

fun musicIcon(music: MusicStatus): ImageVector =
    when (music) {
        MusicStatus.LARK_PLAYER -> Icons.Rounded.Headphones
        else -> Icons.Rounded.MusicNote
    }

fun musicAccent(music: MusicStatus, isLight: Boolean = true): Color =
    when (music) {
        MusicStatus.NONE -> if (isLight) Color(0xFF64748B) else Color(0xFF7281A8)
        MusicStatus.LARK_PLAYER -> AmberSpark
        MusicStatus.SPOTIFY -> MintPulse
        MusicStatus.YOUTUBE_MUSIC, MusicStatus.YOUTUBE -> CoralGlow
        MusicStatus.PLAYING -> if (isLight) SkyAzure else ElectricCyan
    }

fun ambientLightIcon(light: AmbientLightState): ImageVector =
    when (light) {
        AmbientLightState.DARK -> Icons.Rounded.Nightlight
        AmbientLightState.BRIGHT -> Icons.Rounded.WbSunny
        else -> Icons.Rounded.BrightnessHigh
    }

fun networkStatusLabel(
    networkType: NetworkType,
    wifiBars: Int,
    mobileBars: Int,
    mobileGen: MobileNetworkGen,
): String =
    when (networkType) {
        NetworkType.WIFI -> if (wifiBars > 0) "Wi-Fi · $wifiBars/4" else "Wi-Fi"
        NetworkType.MOBILE_DATA ->
            if (mobileBars > 0) "${mobileGen.label} · $mobileBars/4" else mobileGen.label
        NetworkType.WIFI_AND_DATA -> {
            val w = if (wifiBars > 0) "Wi-Fi $wifiBars/4" else "Wi-Fi"
            val m = if (mobileBars > 0) "${mobileGen.label} $mobileBars/4" else mobileGen.label
            "$w · $m"
        }
        NetworkType.NONE -> "Sin red"
    }

fun motionIcon(motion: MotionState): ImageVector =
    when (motion) {
        MotionState.STILL -> Icons.Rounded.AccessibilityNew
        MotionState.WALKING -> Icons.AutoMirrored.Rounded.DirectionsWalk
        MotionState.MOVING -> Icons.AutoMirrored.Rounded.DirectionsRun
    }

fun motionAccent(motion: MotionState, isLight: Boolean = true): Color =
    when (motion) {
        MotionState.STILL -> if (isLight) DeepRoyalBlue else SkyBlueLight
        MotionState.WALKING -> MintPulse
        MotionState.MOVING -> AmberSpark
    }

fun headphoneIcon(type: HeadphoneType): ImageVector =
    when (type) {
        HeadphoneType.BLUETOOTH -> Icons.Rounded.BluetoothAudio
        HeadphoneType.WIRED -> Icons.Rounded.Headphones
        HeadphoneType.NONE -> Icons.AutoMirrored.Rounded.VolumeUp
    }

fun volumeIcon(): ImageVector = Icons.AutoMirrored.Rounded.VolumeUp
fun tempIcon(): ImageVector = Icons.Rounded.Thermostat
fun headphonesIcon(): ImageVector = Icons.Rounded.Headphones
fun proximityIcon(): ImageVector = Icons.Rounded.NearMe
fun chargingIcon(): ImageVector = Icons.Rounded.BatteryChargingFull
