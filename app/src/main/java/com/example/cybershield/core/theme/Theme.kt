package com.example.cybershield.core.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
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
    primary = Color(0xFF174A39),
    onPrimary = Color(0xFFF8FCF9),
    primaryContainer = Color(0xFFDFEBE3),
    onPrimaryContainer = Color(0xFF14382D),
    inversePrimary = Color(0xFFB4DEC6),
    secondary = Color(0xFF505E56),
    onSecondary = Color(0xFFF8FAF8),
    secondaryContainer = Color(0xFFE7EBE6),
    onSecondaryContainer = Color(0xFF27322D),
    tertiary = Color(0xFF75490D),
    onTertiary = Color(0xFFFFFAF1),
    tertiaryContainer = Color(0xFFF5E8D4),
    onTertiaryContainer = Color(0xFF4E3011),
    background = Color(0xFFF0F2EF),
    onBackground = Color(0xFF222823),
    surface = Color(0xFFF9FAF8),
    onSurface = Color(0xFF222823),
    surfaceVariant = Color(0xFFE7EBE6),
    onSurfaceVariant = Color(0xFF49534D),
    surfaceContainerLowest = Color(0xFFFBFCFA),
    surfaceContainerLow = Color(0xFFF6F7F4),
    surfaceContainer = Color(0xFFEFF1ED),
    surfaceContainerHigh = Color(0xFFE9EDE8),
    surfaceContainerHighest = Color(0xFFE3E8E2),
    surfaceDim = Color(0xFFDDE3DD),
    surfaceBright = Color(0xFFF9FAF8),
    surfaceTint = Color(0xFF68766D),
    inverseSurface = Color(0xFF2A332E),
    inverseOnSurface = Color(0xFFF1F5F1),
    outline = Color(0xFF767F78),
    outlineVariant = Color(0xFFD3DAD4),
    error = Color(0xFFA02D32),
    onError = Color(0xFFFFF8F6),
    errorContainer = Color(0xFFF6E4E3),
    onErrorContainer = Color(0xFF662128)
)

private val LightShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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

    CompositionLocalProvider(
        LocalStatusColors provides if (dark) DarkStatusColors else LightStatusColors,
        LocalCyberLightTheme provides !dark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = if (dark) MaterialTheme.shapes else LightShapes,
            content = content
        )
    }
}
