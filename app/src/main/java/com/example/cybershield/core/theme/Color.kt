package com.example.cybershield.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
internal data class StatusColors(
    val mutedText: Color,
    val success: Color,
    val successBackground: Color,
    val warningBackground: Color,
    val errorBackground: Color
)

internal val DarkStatusColors = StatusColors(
    mutedText = Color(0xFF8A9E92),
    success = Color(0xFF10B981),
    successBackground = Color(0xFF0F261E),
    warningBackground = Color(0xFF2E2415),
    errorBackground = Color(0xFF2D1515)
)

internal val LightStatusColors = StatusColors(
    mutedText = Color(0xFF545F58),
    success = Color(0xFF23604A),
    successBackground = Color(0xFFE2EFE7),
    warningBackground = Color(0xFFF5E8D4),
    errorBackground = Color(0xFFF6E4E3)
)

internal val LocalStatusColors = staticCompositionLocalOf { DarkStatusColors }
internal val LocalCyberLightTheme = staticCompositionLocalOf { false }
val IsCyberLightTheme: Boolean @Composable get() = LocalCyberLightTheme.current

val AppBackground: Color @Composable get() = MaterialTheme.colorScheme.background
val CardSurface: Color @Composable get() = MaterialTheme.colorScheme.surface
val CardSurfaceVariant: Color @Composable get() = MaterialTheme.colorScheme.surfaceVariant
val OutlineColor: Color @Composable get() = MaterialTheme.colorScheme.outline
val BorderColor: Color @Composable get() =
    if (IsCyberLightTheme) MaterialTheme.colorScheme.outlineVariant else OutlineColor

val TextPrimary: Color @Composable get() = MaterialTheme.colorScheme.onSurface
val TextSecondary: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val TextMuted: Color @Composable get() = LocalStatusColors.current.mutedText

val PrimaryAccent: Color @Composable get() = MaterialTheme.colorScheme.primary
val PrimaryBlue: Color @Composable get() = PrimaryAccent
val PrimaryBlueVariant: Color @Composable get() = PrimaryAccent
val ContentIconColor: Color @Composable get() = if (IsCyberLightTheme) TextSecondary else PrimaryAccent
val AccentCyan: Color @Composable get() = PrimaryAccent
val OnAccent: Color @Composable get() = MaterialTheme.colorScheme.onPrimary

val AttentionColor: Color @Composable get() = MaterialTheme.colorScheme.tertiary
val SuccessGreen: Color @Composable get() = LocalStatusColors.current.success
val SuccessGreenBg: Color @Composable get() = LocalStatusColors.current.successBackground
val WarningOrange: Color @Composable get() = AttentionColor
val WarningOrangeBg: Color @Composable get() = LocalStatusColors.current.warningBackground
val DangerRed: Color @Composable get() = MaterialTheme.colorScheme.error
val DangerRedBg: Color @Composable get() = LocalStatusColors.current.errorBackground

val CyberGlow: Color @Composable get() = PrimaryAccent.copy(alpha = 0.2f)
