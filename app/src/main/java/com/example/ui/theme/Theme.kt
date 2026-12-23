package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SmartAiDarkColorScheme = darkColorScheme(
    primary = MintTeal,
    onPrimary = OnMintTeal,
    primaryContainer = MintTealContainer,
    onPrimaryContainer = MintTealBright,
    secondary = MintTealBright,
    onSecondary = OnMintTeal,
    secondaryContainer = SurfaceCardElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = SuccessGreen,
    onTertiary = OnMintTeal,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianBg,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SurfaceNav,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceCardElevated,
    surfaceContainerHighest = SurfaceChip,
    outline = HairlineStrong,
    outlineVariant = HairlineBorder,
    error = DangerRed,
    onError = TextPrimary
)

val SmartAiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SmartAiKeyboardTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SmartAiDarkColorScheme,
        typography = Typography,
        shapes = SmartAiShapes,
        content = content
    )
}
