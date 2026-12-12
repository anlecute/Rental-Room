package com.example.rentalapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// The reference UI currently defines a light palette only.
private val RentalColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = CardBackground,
    secondary = PrimaryLight,
    onSecondary = TextPrimary,
    tertiary = ThumbnailBackground,
    onTertiary = TextPrimary,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = CardBackground,
    onSurface = TextPrimary,
    surfaceVariant = SubCardBackground,
    onSurfaceVariant = TextSecondary,
    outline = InputBorder,
    outlineVariant = BorderLight,
    error = ErrorText,
    onError = CardBackground,
    errorContainer = ErrorBackground,
    onErrorContainer = ErrorText
)

private val RentalShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(AppSizes.inputRadius),
    medium = RoundedCornerShape(AppSizes.buttonRadius),
    large = RoundedCornerShape(AppSizes.cardRadius),
    extraLarge = RoundedCornerShape(AppSizes.cardRadius)
)

@Composable
fun RentalAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RentalColorScheme,
        typography = Typography,
        shapes = RentalShapes,
        content = content
    )
}
