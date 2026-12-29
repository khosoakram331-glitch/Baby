package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalIsDarkTheme = staticCompositionLocalOf { true }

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

private val BabyAiLightColorScheme = lightColorScheme(
    primary = DeepVioletPrimary,
    onPrimary = IceWhite,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightTextPrimary,
    secondary = DeepSapphireSecondary,
    onSecondary = IceWhite,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightTextPrimary,
    tertiary = DeepCyanTertiary,
    onTertiary = IceWhite,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightTextPrimary,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextMuted,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceContainer,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightOutlineSubtle,
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle,
    error = CoralError,
    onError = LightTextPrimary,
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
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) BabyAiDarkColorScheme else BabyAiLightColorScheme,
            typography = AppTypography,
            shapes = BabyAiShapes,
            content = content
        )
    }
}
