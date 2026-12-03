package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.KeyboardAccentTheme

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun AfMirTyperboardTheme(
    darkTheme: Boolean = true,
    accentTheme: KeyboardAccentTheme = KeyboardAccentTheme.NEON_GREEN,
    content: @Composable () -> Unit
) {
    val primaryColor = when (accentTheme) {
        KeyboardAccentTheme.NEON_GREEN -> EmeraldGreen
        KeyboardAccentTheme.CYBER_CYAN -> NeonCyan
        KeyboardAccentTheme.CORAL_PULSE -> CoralAlert
        KeyboardAccentTheme.SOLAR_AMBER -> AmberGold
    }

    val colorScheme = darkColorScheme(
        primary = primaryColor,
        onPrimary = Color(0xFF031A0E),
        primaryContainer = primaryColor.copy(alpha = 0.18f),
        onPrimaryContainer = primaryColor,
        secondary = WhatsAppGreen,
        onSecondary = Color(0xFF031A0E),
        secondaryContainer = WhatsAppGreen.copy(alpha = 0.18f),
        onSecondaryContainer = MintGlow,
        tertiary = AmberGold,
        onTertiary = Color(0xFF1A1000),
        background = PitchBlackBg,
        onBackground = TextWhite,
        surface = CarbonSurface,
        onSurface = TextWhite,
        surfaceVariant = CarbonSurfaceHigh,
        onSurfaceVariant = TextMuted,
        outline = CarbonBorder,
        error = CoralAlert,
        onError = Color.White
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
