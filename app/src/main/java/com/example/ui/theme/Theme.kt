package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SecureVpnDarkColorScheme = darkColorScheme(
    primary = EmeraldNeon,
    onPrimary = DeepSpaceBg,
    primaryContainer = CardSurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = CyanSky,
    onSecondary = DeepSpaceBg,
    secondaryContainer = CardSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = VioletNeon,
    onTertiary = TextPrimary,
    background = DeepSpaceBg,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = CardBorder,
    outlineVariant = DividerSubtle,
    error = CrimsonAlert,
    onError = TextPrimary
)

private val SecureVpnShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun SecureVpnTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SecureVpnDarkColorScheme,
        typography = AppTypography,
        shapes = SecureVpnShapes,
        content = content
    )
}
