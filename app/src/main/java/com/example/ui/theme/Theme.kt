package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FarmDirectLightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = SageMist,
    onPrimaryContainer = SageInk,
    secondary = Terracotta,
    onSecondary = Color.White,
    secondaryContainer = TerracottaSoft,
    onSecondaryContainer = Color(0xFF4A1B05),
    tertiary = HarvestGold,
    onTertiary = HarvestGoldInk,
    tertiaryContainer = HarvestGoldSoft,
    onTertiaryContainer = HarvestGoldInk,
    background = ParchmentBg,
    onBackground = EspressoInk,
    surface = ParchmentBg,
    onSurface = EspressoInk,
    surfaceVariant = OatSurface,
    onSurfaceVariant = MutedEarth,
    surfaceContainerLowest = WarmWhite,
    surfaceContainerLow = Color(0xFFF6F0E6),
    surfaceContainer = OatSurface,
    surfaceContainerHigh = Color(0xFFECE4D6),
    surfaceContainerHighest = Color(0xFFE5DBC9),
    outline = SandBorder,
    outlineVariant = Color(0xFFEAE1CF),
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorBlush,
    onErrorContainer = Color(0xFF410E0B)
)

private val FarmDirectDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = Color(0xFFCFF3D5),
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = Color(0xFFFFE1B8),
    tertiary = HarvestGold,
    onTertiary = HarvestGoldInk,
    tertiaryContainer = Color(0xFF4C3300),
    onTertiaryContainer = HarvestGoldSoft,
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkBg,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = Color(0xFF0E120E),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = Color(0xFF2B352B),
    surfaceContainerHighest = Color(0xFF333E33),
    outline = DarkBorder,
    outlineVariant = Color(0xFF283228),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

val FarmDirectShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FarmDirectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FarmDirectDarkColorScheme else FarmDirectLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = FarmDirectShapes,
        content = content
    )
}
