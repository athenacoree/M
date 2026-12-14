package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class CrystalThemeTokens(
    val isLight: Boolean,
    val panelHighlight: Color,
    val panelBaseTop: Color,
    val panelBaseBottom: Color,
    val panelBorderTop: Color,
    val panelBorderBottom: Color,
    val pillContainer: Color,
    val pillBorder: Color,
    val accentPrimary: Color,
    val accentLight: Color,
    val textStrong: Color,
    val textMuted: Color,
)

val LocalCrystalTokens =
    staticCompositionLocalOf {
        CrystalThemeTokens(
            isLight = true,
            panelHighlight = Color.White,
            panelBaseTop = Color.White,
            panelBaseBottom = IceBlueTint,
            panelBorderTop = Color.White,
            panelBorderBottom = SkyBlueLight,
            pillContainer = Color.White,
            pillBorder = SkyBlueLight,
            accentPrimary = DeepRoyalBlue,
            accentLight = SkyBlueLight,
            textStrong = NavyInk,
            textMuted = SlateBlueSecondary,
        )
    }

private val CrystalLightColorScheme =
    lightColorScheme(
        primary = DeepRoyalBlue,
        onPrimary = Color.White,
        primaryContainer = IceBlueTint,
        onPrimaryContainer = NavyInk,
        secondary = SkyBlueLight,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD6E9FF),
        onSecondaryContainer = DeepRoyalBlue,
        tertiary = MintPulse,
        onTertiary = Color.White,
        background = PearlWhiteBg,
        onBackground = NavyInk,
        surface = Color.White,
        onSurface = NavyInk,
        surfaceVariant = IceBlueTint,
        onSurfaceVariant = SlateBlueSecondary,
        outline = Color(0x45123468),
        outlineVariant = Color(0x22123468),
        error = CoralGlow,
        onError = Color.White,
    )

private val CrystalDarkColorScheme =
    darkColorScheme(
        primary = ElectricCyan,
        onPrimary = MidnightVoid,
        primaryContainer = GlassSurfaceHigh,
        onPrimaryContainer = TextPrimaryDark,
        secondary = SoftLavender,
        onSecondary = MidnightVoid,
        secondaryContainer = GlassSurfaceLow,
        onSecondaryContainer = TextPrimaryDark,
        tertiary = MintBright,
        onTertiary = MidnightVoid,
        background = MidnightVoid,
        onBackground = TextPrimaryDark,
        surface = DeepGlassBase,
        onSurface = TextPrimaryDark,
        surfaceVariant = GlassSurfaceLow,
        onSurfaceVariant = TextSecondaryDark,
        outline = GlassBorderSpecular,
        outlineVariant = GlassBorderSoft,
        error = CoralGlow,
        onError = Color.White,
    )

@Composable
fun MAppTheme(
    isLightTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val tokens =
        if (isLightTheme) {
            CrystalThemeTokens(
                isLight = true,
                panelHighlight = Color.White.copy(alpha = 0.92f),
                panelBaseTop = Color.White.copy(alpha = 0.78f),
                panelBaseBottom = IceBlueTint.copy(alpha = 0.68f),
                panelBorderTop = Color.White.copy(alpha = 0.95f),
                panelBorderBottom = SkyBlueLight.copy(alpha = 0.35f),
                pillContainer = Color(0xEBFFFFFF),
                pillBorder = DeepRoyalBlue.copy(alpha = 0.14f),
                accentPrimary = DeepRoyalBlue,
                accentLight = SkyBlueLight,
                textStrong = NavyInk,
                textMuted = SlateBlueSecondary,
            )
        } else {
            CrystalThemeTokens(
                isLight = false,
                panelHighlight = Color.White.copy(alpha = 0.14f),
                panelBaseTop = Color(0xFF172244).copy(alpha = 0.58f),
                panelBaseBottom = Color(0xFF0D142B).copy(alpha = 0.72f),
                panelBorderTop = GlassBorderSpecular,
                panelBorderBottom = GlassBorderSoft,
                pillContainer = Color(0xD6121A34),
                pillBorder = GlassBorderSpecular,
                accentPrimary = ElectricCyan,
                accentLight = SoftSkyGlow,
                textStrong = TextPrimaryDark,
                textMuted = TextSecondaryDark,
            )
        }

    CompositionLocalProvider(LocalCrystalTokens provides tokens) {
        MaterialTheme(
            colorScheme = if (isLightTheme) CrystalLightColorScheme else CrystalDarkColorScheme,
            typography = AuraTypography,
            content = content,
        )
    }
}
