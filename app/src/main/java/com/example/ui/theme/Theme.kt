package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CoachingLightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = SoftIceBlue,
    onPrimaryContainer = RoyalBlue,
    secondary = AzureBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = DeepNavy,
    tertiary = SuccessTeal,
    onTertiary = Color.White,
    tertiaryContainer = SuccessSurface,
    onTertiaryContainer = Color(0xFF064E3B),
    background = IceBackground,
    onBackground = DeepNavy,
    surface = SurfaceWhite,
    onSurface = DeepNavy,
    surfaceVariant = SoftIceBlue,
    onSurfaceVariant = SlateText,
    outline = BorderBlue,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorSurface,
    onErrorContainer = Color(0xFF7F1D1D)
)

val CoachingShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SmartCoachingTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CoachingLightColorScheme,
        typography = AppTypography,
        shapes = CoachingShapes,
        content = content
    )
}
