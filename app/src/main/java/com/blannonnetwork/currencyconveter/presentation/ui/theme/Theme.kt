package com.blannonnetwork.currencyconveter.presentation.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Every Material colour role is set so no stock purple or lavender shows anywhere
 * (navigation bar, chips, sheets, switches, text fields).
 */
private val MonitoRateColors =
    lightColorScheme(
        primary = OrangeSecondary,
        onPrimary = Color.White,
        primaryContainer = PeachSoft,
        onPrimaryContainer = OrangeDeeper,
        inversePrimary = Glow,
        secondary = OrangePrimary,
        onSecondary = Ink,
        secondaryContainer = PeachSoft,
        onSecondaryContainer = OrangeDeeper,
        tertiary = Ink,
        onTertiary = Color.White,
        tertiaryContainer = Paper2,
        onTertiaryContainer = Ink,
        background = Paper,
        onBackground = Ink,
        surface = Paper,
        onSurface = Ink,
        surfaceVariant = Paper2,
        onSurfaceVariant = Mute,
        surfaceTint = Color.Transparent,
        inverseSurface = Ink,
        inverseOnSurface = Paper,
        error = Bad,
        onError = Color.White,
        outline = LineColor,
        outlineVariant = LineColor,
        scrim = Ink,
        surfaceBright = Color.White,
        surfaceDim = Paper2,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color.White,
        surfaceContainer = Color.White,
        surfaceContainerHigh = Paper,
        surfaceContainerHighest = Paper2,
    )

private val MonitoRateShapes =
    Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

@Composable
fun CurrencyConverterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonitoRateColors,
        typography = Typography,
        shapes = MonitoRateShapes,
        content = content,
    )
}
