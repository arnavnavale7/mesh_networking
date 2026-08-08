package com.meshaid.app.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class AppTheme {
    LIGHT, DARK, SYSTEM
}

object ThemeManager {
    private val _theme = MutableStateFlow(AppTheme.SYSTEM)
    val theme: StateFlow<AppTheme> = _theme

    fun init(context: Context) {
        val prefs = context.getSharedPreferences("meshaid_settings", Context.MODE_PRIVATE)
        val themeStr = prefs.getString("selected_theme", AppTheme.SYSTEM.name) ?: AppTheme.SYSTEM.name
        _theme.value = try {
            AppTheme.valueOf(themeStr)
        } catch (e: Exception) {
            AppTheme.SYSTEM
        }
    }

    fun setTheme(context: Context, newTheme: AppTheme) {
        _theme.value = newTheme
        val prefs = context.getSharedPreferences("meshaid_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("selected_theme", newTheme.name).apply()
    }
}

private val DarkColorScheme = darkColorScheme(
    primary = Orange60,
    onPrimary = Color.Black,
    primaryContainer = Orange40,
    onPrimaryContainer = Orange80,

    secondary = Teal60,
    onSecondary = Color.Black,
    secondaryContainer = Teal40,
    onSecondaryContainer = Teal80,

    tertiary = BlueGray60,
    onTertiary = Color.White,
    tertiaryContainer = BlueGray40,
    onTertiaryContainer = BlueGray80,

    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,

    error = SosRed,
    onError = Color.White,
    errorContainer = SosRedDark,
    onErrorContainer = Color(0xFFFFDAD6),

    outline = TextTertiary,
    outlineVariant = DarkSurfaceElevated
)

private val LightColorScheme = lightColorScheme(
    primary = Orange60,
    onPrimary = Color.White,
    primaryContainer = Orange80,
    onPrimaryContainer = Orange40,

    secondary = Teal60,
    onSecondary = Color.White,
    secondaryContainer = Teal80,
    onSecondaryContainer = Teal40,

    tertiary = BlueGray60,
    onTertiary = Color.White,
    tertiaryContainer = BlueGray80,
    onTertiaryContainer = BlueGray40,

    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,

    error = SosRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFEBE9),
    onErrorContainer = SosRedDark,

    outline = LightTextTertiary,
    outlineVariant = LightSurfaceElevated
)

@Composable
fun MeshAidTheme(
    theme: AppTheme = AppTheme.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (theme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MeshAidTypography,
        content = content
    )
}
