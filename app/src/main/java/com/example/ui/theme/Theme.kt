package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DebtManagerColorScheme = lightColorScheme(
    primary = DeepPink,
    onPrimary = PureWhite,
    primaryContainer = PinkTintContainer,
    onPrimaryContainer = DeepPinkDark,
    secondary = DeepPinkBright,
    onSecondary = PureWhite,
    secondaryContainer = SoftPinkSurface,
    onSecondaryContainer = DeepPink,
    tertiary = DeepPinkDark,
    onTertiary = PureWhite,
    tertiaryContainer = PinkTintContainer,
    onTertiaryContainer = DeepPinkDark,
    background = PureWhite,
    onBackground = InkBlack,
    surface = PureWhite,
    onSurface = InkBlack,
    surfaceVariant = SoftPinkSurface,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = PureWhite,
    surfaceContainer = PureWhite,
    surfaceContainerHigh = SoftPinkSurface,
    surfaceContainerHighest = PinkTintContainer,
    outline = PinkBorderSubtle,
    outlineVariant = NeutralOutline,
    error = DeepPinkDark,
    onError = PureWhite,
    errorContainer = PinkTintContainer,
    onErrorContainer = DeepPinkDark
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DebtManagerTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DebtManagerColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
