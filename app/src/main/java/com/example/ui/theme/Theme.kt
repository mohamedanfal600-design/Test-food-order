package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = TerracottaOnPrimary,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = TerracottaOnContainer,
    secondary = BasilSecondary,
    onSecondary = BasilOnSecondary,
    secondaryContainer = BasilContainer,
    onSecondaryContainer = BasilOnContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberOnContainer,
    background = CreamBackground,
    onBackground = EspressoText,
    surface = CreamBackground,
    onSurface = EspressoText,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = MutedStoneText,
    surfaceContainerLowest = SurfaceCardLight,
    surfaceContainerLow = CreamBackground,
    surfaceContainer = SurfaceVariantLight,
    surfaceContainerHigh = SurfaceVariantHighLight,
    outline = WarmOutlineLight,
    outlineVariant = WarmOutlineVariantLight,
    error = ErrorRed,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaDark,
    onPrimary = TerracottaOnDark,
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = TerracottaOnContainerDark,
    secondary = BasilDark,
    onSecondary = BasilOnDark,
    secondaryContainer = BasilContainerDark,
    onSecondaryContainer = BasilOnContainerDark,
    tertiary = AmberDark,
    onTertiary = AmberOnDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = AmberOnContainerDark,
    background = EspressoBackground,
    onBackground = CreamOnDark,
    surface = EspressoBackground,
    onSurface = CreamOnDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = MutedStoneDark,
    surfaceContainerLowest = EspressoBackground,
    surfaceContainerLow = SurfaceCardDark,
    surfaceContainer = SurfaceVariantDark,
    surfaceContainerHigh = SurfaceVariantHighDark,
    outline = WarmOutlineDark,
    outlineVariant = WarmOutlineVariantDark,
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AnfalOrdersTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Use brand-consistent hospitality palette rather than overriding with random wallpaper hues
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
