package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TerraLightColors = lightColorScheme(
    primary = MeadowGreen,
    onPrimary = CreamSurfaceLowest,
    primaryContainer = MeadowGreenContainer,
    onPrimaryContainer = OnMeadowGreenContainer,
    secondary = SunGold,
    onSecondary = InkText,
    secondaryContainer = SunGoldContainer,
    onSecondaryContainer = OnSunGoldContainer,
    tertiary = LaserCyan,
    onTertiary = CreamSurfaceLowest,
    tertiaryContainer = LaserCyanContainer,
    onTertiaryContainer = OnLaserCyanContainer,
    error = DangerRed,
    onError = CreamSurfaceLowest,
    errorContainer = DangerRedContainer,
    onErrorContainer = OnDangerRedContainer,
    background = CreamSurface,
    onBackground = InkText,
    surface = CreamSurface,
    onSurface = InkText,
    surfaceVariant = CreamSurfaceHigh,
    onSurfaceVariant = InkMuted,
    outline = InkOutline,
)

private val TerraDarkColors = darkColorScheme(
    primary = MeadowGreen,
    onPrimary = CreamSurfaceLowest,
    primaryContainer = MeadowGreenDark,
    onPrimaryContainer = MeadowGreenContainer,
    secondary = SunGold,
    onSecondary = InkText,
    secondaryContainer = SunGoldDark,
    onSecondaryContainer = SunGoldContainer,
    tertiary = LaserCyanBright,
    onTertiary = OnLaserCyanContainer,
    tertiaryContainer = OnLaserCyanContainer,
    onTertiaryContainer = LaserCyanContainer,
    error = DangerRed,
    onError = CreamSurfaceLowest,
    background = DarkSoilSurface,
    onBackground = DarkInkText,
    surface = DarkSoilCard,
    onSurface = DarkInkText,
    surfaceVariant = DarkSoilHigh,
    onSurfaceVariant = DarkInkMuted,
    outline = SunGold,
)

val TerraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TerraClashTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) TerraDarkColors else TerraLightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = TerraShapes,
        content = content,
    )
}
