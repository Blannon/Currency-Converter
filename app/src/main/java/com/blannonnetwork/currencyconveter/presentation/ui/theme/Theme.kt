package com.blannonnetwork.currencyconveter.presentation.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun CurrencyConverterTheme(content: @Composable () -> Unit) {
    val colors =
        lightColorScheme(
            primary = OrangePrimary,
            onPrimary = OrangeOnPrimary,
            primaryContainer = OrangePrimaryContainer,
            secondary = OrangeSecondary,
            surface = Color.White,
            onSurface = Color.Black,
        )

    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        content = content,
    )
}
