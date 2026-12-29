package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BabyAiDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = IceWhite,
    primaryContainer = DeepVioletContainer,
    onPrimaryContainer = SoftLavender,
    secondary = CyberSapphire,
    onSecondary = IceWhite,
    secondaryContainer = DeepBlueContainer,
    onSecondaryContainer = IceWhite,
    tertiary = AuroraCyan,
    onTertiary = ObsidianBlack,
    tertiaryContainer = DeepCyanContainer,
    onTertiaryContainer = CyanGlow,
    background = ObsidianBlack,
    onBackground = IceWhite,
    surface = DeepSpace,
    onSurface = IceWhite,
    surfaceVariant = MidnightViolet,
    onSurfaceVariant = MutedLavender,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = DeepSpace,
    surfaceContainer = MidnightViolet,
    surfaceContainerHigh = SurfaceIndigo,
    surfaceContainerHighest = SurfaceIndigoHigh,
    outline = OutlineViolet,
    outlineVariant = OutlineSubtle,
    error = CoralError,
    onError = ObsidianBlack,
)

val BabyAiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BabyAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BabyAiDarkColorScheme,
        typography = AppTypography,
        shapes = BabyAiShapes,
        content = content
    )
}
