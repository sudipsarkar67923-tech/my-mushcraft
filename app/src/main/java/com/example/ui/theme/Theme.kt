package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightFarmColorScheme = lightColorScheme(
    primary = ForestDeep,
    onPrimary = PureCreamWhite,
    primaryContainer = ForestMint,
    onPrimaryContainer = ForestDeep,
    secondary = ForestAccent,
    onSecondary = PureCreamWhite,
    secondaryContainer = CreamCardHigh,
    onSecondaryContainer = SoilInk,
    tertiary = HarvestGold,
    onTertiary = PureCreamWhite,
    tertiaryContainer = HarvestGoldContainer,
    onTertiaryContainer = SoilInk,
    background = CreamCanvas,
    onBackground = SoilInk,
    surface = PureCreamWhite,
    onSurface = SoilInk,
    surfaceVariant = CreamSurface,
    onSurfaceVariant = SoilMuted,
    outline = SoilBorder,
    outlineVariant = CreamCardHigh,
    error = AlertUrgent,
    onError = PureCreamWhite,
    errorContainer = AlertUrgentContainer,
    onErrorContainer = AlertUrgent
)

private val ColorErrorDark = androidx.compose.ui.graphics.Color(0xFFFCA5A5)

private val DarkFarmColorScheme = darkColorScheme(
    primary = DarkForestPrimary,
    onPrimary = DarkForestOnPrimary,
    primaryContainer = ForestRich,
    onPrimaryContainer = ForestMint,
    secondary = ForestMint,
    onSecondary = DarkForestOnPrimary,
    secondaryContainer = DarkGrowCard,
    onSecondaryContainer = DarkCreamInk,
    tertiary = HarvestGoldBright,
    onTertiary = DarkGrowCanvas,
    tertiaryContainer = HarvestGold,
    onTertiaryContainer = PureCreamWhite,
    background = DarkGrowCanvas,
    onBackground = DarkCreamInk,
    surface = DarkGrowSurface,
    onSurface = DarkCreamInk,
    surfaceVariant = DarkGrowCard,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkBorder,
    outlineVariant = DarkGrowCard,
    error = ColorErrorDark,
    onError = DarkGrowCanvas,
    errorContainer = AlertUrgent,
    onErrorContainer = PureCreamWhite
)

private val FarmShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MushroomFarmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isBengali: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkFarmColorScheme else LightFarmColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildAppTypography(isBengali = isBengali),
        shapes = FarmShapes,
        content = content
    )
}
