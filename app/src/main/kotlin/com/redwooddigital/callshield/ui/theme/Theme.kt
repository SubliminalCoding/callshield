package com.redwooddigital.callshield.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Central CallShield theme — the single source of truth for color, type, and
 * shape. BOLD & CONFIDENT: high-contrast warm neutrals, one committed jewel
 * violet accent, and a full first-class dark mode. Every screen built on the component
 * kit consumes this; do not introduce a parallel design language.
 *
 * We deliberately do NOT use Material You dynamic color — the brand accent is
 * part of the product identity and must stay consistent across devices.
 */

private val LightColors = lightColorScheme(
    primary = Amethyst600,
    onPrimary = White,
    primaryContainer = Amethyst100,
    onPrimaryContainer = Amethyst900,
    secondary = Sapphire700,
    onSecondary = White,
    secondaryContainer = Mist,
    onSecondaryContainer = Sapphire700,
    tertiary = ProtectedGreen,
    onTertiary = White,
    background = Parchment,
    onBackground = Ink,
    surface = Bone,
    onSurface = Ink,
    surfaceVariant = Mist,
    onSurfaceVariant = InkSoft,
    outline = Color(0xFFD9D5CC),
    outlineVariant = Color(0xFFE3DED4),
    error = DangerRed,
    onError = White,
)

private val DarkColors = darkColorScheme(
    primary = Amethyst300,
    onPrimary = NightBg,
    primaryContainer = Amethyst700,
    onPrimaryContainer = Amethyst100,
    secondary = Sapphire400,
    onSecondary = NightBg,
    secondaryContainer = Color(0xFF1E2F4A),
    onSecondaryContainer = Color(0xFFD8E5F8),
    tertiary = ProtectedGreenDark,
    onTertiary = Color(0xFF06230F),
    background = NightBg,
    onBackground = NightOn,
    surface = NightSurface,
    onSurface = NightOn,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = NightOnSoft,
    outline = Color(0xFF2F3440),
    outlineVariant = Color(0xFF262B35),
    error = DangerRedDark,
    onError = Color(0xFF2A0606),
)

/**
 * Brand status colors that live outside the Material scheme. Reached via
 * [callShieldColors] so the status hero and toggles stay on-brand in both modes.
 */
data class CallShieldExtraColors(
    val protected: Color,
    val onProtected: Color,
    val paused: Color,
    val onPaused: Color,
    val danger: Color,
    val heroGradientTop: Color,
    val heroGradientBottom: Color,
)

private val LightExtraColors = CallShieldExtraColors(
    protected = ProtectedGreen,
    onProtected = White,
    paused = PausedAmber,
    onPaused = White,
    danger = DangerRed,
    heroGradientTop = Amethyst600,
    heroGradientBottom = Sapphire700,
)

private val DarkExtraColors = CallShieldExtraColors(
    protected = ProtectedGreenDark,
    onProtected = Color(0xFF06230F),
    paused = PausedAmberDark,
    onPaused = Color(0xFF2A1A00),
    danger = DangerRedDark,
    heroGradientTop = Amethyst700,
    heroGradientBottom = Amethyst900,
)

private val LocalCallShieldExtraColors = staticCompositionLocalOf { LightExtraColors }

/** Access the brand status colors from any composable inside [CallShieldTheme]. */
object CallShieldTheme {
    val extraColors: CallShieldExtraColors
        @Composable get() = LocalCallShieldExtraColors.current

    val motion: CallShieldMotionScheme
        @Composable get() = LocalCallShieldMotion.current
}

@Composable
fun CallShieldTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors
    val motion = rememberCallShieldMotionScheme()

    CompositionLocalProvider(
        LocalCallShieldExtraColors provides extraColors,
        LocalCallShieldMotion provides motion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CallShieldTypography,
            shapes = CallShieldShapes,
            content = content,
        )
    }
}
