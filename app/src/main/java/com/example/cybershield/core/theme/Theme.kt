package com.example.cybershield.core.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppAppearance(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("Use device setting")
}

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFB5F4C5),
    onPrimary = Color(0xFF101816),
    primaryContainer = Color(0xFF284739),
    onPrimaryContainer = Color(0xFFDBF8E3),
    secondary = Color(0xFFB5F4C5),
    onSecondary = Color(0xFF101816),
    secondaryContainer = Color(0xFF243630),
    onSecondaryContainer = Color(0xFFD3E9D9),
    tertiary = Color(0xFFE8B76A),
    background = Color(0xFF101816),
    onBackground = Color(0xFFF3F5F1),
    surface = Color(0xFF1C2924),
    onSurface = Color(0xFFF3F5F1),
    surfaceVariant = Color(0xFF243630),
    onSurfaceVariant = Color(0xFFA5B6AC),
    surfaceContainerLowest = Color(0xFF101816),
    surfaceContainerLow = Color(0xFF18231F),
    surfaceContainer = Color(0xFF1C2924),
    surfaceContainerHigh = Color(0xFF243630),
    surfaceContainerHighest = Color(0xFF2C4137),
    error = Color(0xFFFF7373),
    outline = Color(0xFF2D4239)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF15543E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F2DF),
    onPrimaryContainer = Color(0xFF123D2D),
    secondary = Color(0xFF366451),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDECE2),
    onSecondaryContainer = Color(0xFF18382C),
    tertiary = Color(0xFF7D4A0B),
    background = Color(0xFFF2F7F2),
    onBackground = Color(0xFF142D23),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF142D23),
    surfaceVariant = Color(0xFFE4EFE7),
    onSurfaceVariant = Color(0xFF3C5549),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F6F0),
    surfaceContainer = Color(0xFFE9F2EB),
    surfaceContainerHigh = Color(0xFFE2EEE5),
    surfaceContainerHighest = Color(0xFFDCE8DF),
    error = Color(0xFF9A2424),
    outline = Color(0xFFA2B5A8)
)

@Composable
fun CyberShieldTheme(
    appearance: AppAppearance,
    content: @Composable () -> Unit
) {
    val dark = when (appearance) {
        AppAppearance.DARK -> true
        AppAppearance.LIGHT -> false
        AppAppearance.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (dark) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    val window = (view.context as? Activity)?.window
    if (!view.isInEditMode && window != null) {
        SideEffect {
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(LocalStatusColors provides if (dark) DarkStatusColors else LightStatusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
