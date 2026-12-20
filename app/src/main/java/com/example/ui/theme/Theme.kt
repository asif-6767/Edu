package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EduuLightColorScheme = lightColorScheme(
    primary = EduuPrimary,
    onPrimary = Color.White,
    primaryContainer = EduuPrimarySoft,
    onPrimaryContainer = EduuInk,
    secondary = EduuEmerald,
    onSecondary = Color.White,
    secondaryContainer = EduuEmeraldSoft,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = EduuAmber,
    onTertiary = Color.White,
    tertiaryContainer = EduuAmberSoft,
    onTertiaryContainer = Color(0xFF78350F),
    background = EduuBackground,
    onBackground = EduuTextPrimary,
    surface = EduuSurface,
    onSurface = EduuTextPrimary,
    surfaceVariant = EduuSurfaceVariant,
    onSurfaceVariant = EduuTextSecondary,
    outline = EduuBorder,
    outlineVariant = Color(0xFFCBD5E1),
    error = EduuCrimson,
    onError = Color.White,
    errorContainer = EduuCrimsonSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

val EduuShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EduuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EduuLightColorScheme,
        typography = EduuTypography,
        shapes = EduuShapes,
        content = content
    )
}
