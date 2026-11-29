package com.example.cybershield.core.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryBlue,
    secondary = AccentCyan,
    tertiary = WarningOrange,
    background = DarkBackground,
    surface = DarkCardSurface,
    surfaceVariant = DarkCardSurfaceVariant,
    onPrimary = TextPrimary,
    onSecondary = DarkBackground,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = DangerRed,
    outline = BorderColor
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimaryBlue,
    secondary = LightAccentCyan,
    tertiary = WarningOrange,
    background = LightBackground,
    surface = LightCardSurface,
    surfaceVariant = LightCardSurfaceVariant,
    onPrimary = Color.White,
    onSecondary = LightBackground,
    onBackground = LightTextPrimary,
    onSurface = LightTextPrimary,
    error = DangerRed,
    outline = LightBorderColor
)

@Composable
fun CyberShieldTheme(
    lightMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (lightMode) LightColorScheme else DarkColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = lightMode
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
