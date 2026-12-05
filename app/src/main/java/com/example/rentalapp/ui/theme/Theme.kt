package com.example.rentalapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// The reference UI currently defines a light palette only.
private val RentalColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = CardBackground,
    secondary = PrimaryLight,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = CardBackground,
    onSurface = TextPrimary,
    error = ErrorText
)

@Composable
fun RentalAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RentalColorScheme,
        typography = Typography,
        content = content
    )
}
