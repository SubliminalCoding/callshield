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
 * shape. BOLD & CONFIDENT: high-contrast surfaces, one committed deep-violet
 * accent, and a full first-class dark mode. Every screen built on the component
 * kit consumes this; do not introduce a parallel design language.
 *
 * We deliberately do NOT use Material You dynamic color — the brand accent is
 * part of the product identity and must stay consistent across devices.
 */

private val LightColors = lightColorScheme(
    primary = Violet600,
    onPrimary = White,
    primaryContainer = Violet100,
    onPrimaryContainer = Violet900,
    secondary = Violet700,
    onSecondary = White,
    secondaryContainer = Violet100,
    onSecondaryContainer = Violet800,
    tertiary = ProtectedGreen,
    onTertiary = White,
    background = Cloud,
    onBackground = Ink,
    surface = White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEDEBF3),
    onSurfaceVariant = InkSoft,
    outline = Color(0xFFCFCAD9),
    outlineVariant = Color(0xFFE4E1EC),
    error = DangerRed,
    onError = White,
)

private val DarkColors = darkColorScheme(
    primary = Violet300,
    onPrimary = Violet900,
    primaryContainer = Violet700,
    onPrimaryContainer = Violet100,
    secondary = Violet400,
    onSecondary = Violet900,
    secondaryContainer = Violet800,
    onSecondaryContainer = Violet100,
    tertiary = ProtectedGreenDark,
    onTertiary = Color(0xFF06230F),
    background = NightBg,
    onBackground = NightOn,
    surface = NightSurface,
    onSurface = NightOn,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = NightOnSoft,
    outline = Color(0xFF433C57),
    outlineVariant = Color(0xFF2C2640),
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
    heroGradientTop = Violet600,
    heroGradientBottom = Violet800,
)

private val DarkExtraColors = CallShieldExtraColors(
    protected = ProtectedGreenDark,
    onProtected = Color(0xFF06230F),
    paused = PausedAmberDark,
    onPaused = Color(0xFF2A1A00),
    danger = DangerRedDark,
    heroGradientTop = Violet700,
    heroGradientBottom = Violet900,
)

private val LocalCallShieldExtraColors = staticCompositionLocalOf { LightExtraColors }

/** Access the brand status colors from any composable inside [CallShieldTheme]. */
object CallShieldTheme {
    val extraColors: CallShieldExtraColors
        @Composable get() = LocalCallShieldExtraColors.current
}

@Composable
fun CallShieldTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalCallShieldExtraColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CallShieldTypography,
            shapes = CallShieldShapes,
            content = content,
        )
    }
}
