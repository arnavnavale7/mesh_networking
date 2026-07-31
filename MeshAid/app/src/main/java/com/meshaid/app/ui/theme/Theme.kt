package com.meshaid.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * MeshAid dark theme.
 *
 * Dark mode default for several reasons:
 * - Saves battery on OLED screens (critical during disasters)
 * - Better visibility in low-light conditions
 * - Reduces eye strain during extended use
 * - High contrast for emergency information
 */
private val DarkColorScheme = darkColorScheme(
    // Primary: Safety orange — SOS, primary actions
    primary = Orange60,
    onPrimary = Color.Black,
    primaryContainer = Orange40,
    onPrimaryContainer = Orange80,

    // Secondary: Teal — safe status, positive actions
    secondary = Teal60,
    onSecondary = Color.Black,
    secondaryContainer = Teal40,
    onSecondaryContainer = Teal80,

    // Tertiary: Blue-gray — info, neutral
    tertiary = BlueGray60,
    onTertiary = Color.White,
    tertiaryContainer = BlueGray40,
    onTertiaryContainer = BlueGray80,

    // Background & Surface
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,

    // Error
    error = SosRed,
    onError = Color.White,
    errorContainer = SosRedDark,
    onErrorContainer = Color(0xFFFFDAD6),

    // Outline
    outline = TextTertiary,
    outlineVariant = DarkSurfaceElevated
)

@Composable
fun MeshAidTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = MeshAidTypography,
        content = content
    )
}
