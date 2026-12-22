package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PitaquiExtraColors(
    val success: Color = PitaquiGreen,
    val successSoft: Color = PitaquiGreenSoft,
    val warning: Color = PitaquiAmber,
    val warningSoft: Color = PitaquiAmberSoft,
    val danger: Color = PitaquiRed,
    val dangerSoft: Color = PitaquiRedSoft,
    val info: Color = PitaquiBlue,
    val infoSoft: Color = PitaquiBlueSoft,
    val orangeSoft: Color = PitaquiOrangeSoft,
    val cardBorder: Color = PitaquiBorderGray,
    val mutedText: Color = PitaquiMutedText
)

val LocalPitaquiColors = staticCompositionLocalOf { PitaquiExtraColors() }

private val LightColorScheme = lightColorScheme(
    primary = PitaquiOrange,
    onPrimary = PitaquiWhite,
    primaryContainer = PitaquiOrangeSoft,
    onPrimaryContainer = PitaquiOrangeDark,
    secondary = PitaquiBlack,
    onSecondary = PitaquiWhite,
    secondaryContainer = PitaquiLightGray,
    onSecondaryContainer = PitaquiBlack,
    tertiary = PitaquiGreen,
    onTertiary = PitaquiWhite,
    tertiaryContainer = PitaquiGreenSoft,
    onTertiaryContainer = Color(0xFF0E5A36),
    background = PitaquiWhite,
    onBackground = PitaquiBlack,
    surface = PitaquiWhite,
    onSurface = PitaquiBlack,
    surfaceVariant = PitaquiLightGray,
    onSurfaceVariant = PitaquiSecondaryGray,
    outline = PitaquiBorderGray,
    error = PitaquiRed,
    onError = PitaquiWhite,
    errorContainer = PitaquiRedSoft,
    onErrorContainer = PitaquiRed
)

private val DarkColorScheme = darkColorScheme(
    primary = PitaquiOrange,
    onPrimary = PitaquiBlack,
    primaryContainer = PitaquiOrangeContainerDark,
    onPrimaryContainer = Color(0xFFFFCBA3),
    secondary = PitaquiWhite,
    onSecondary = PitaquiBlack,
    secondaryContainer = PitaquiSurfaceVariantDark,
    onSecondaryContainer = PitaquiWhite,
    tertiary = PitaquiGreen,
    onTertiary = PitaquiWhite,
    tertiaryContainer = Color(0xFF123A27),
    onTertiaryContainer = Color(0xFF8BE2B6),
    background = PitaquiBlack,
    onBackground = PitaquiWhite,
    surface = PitaquiSurfaceDark,
    onSurface = PitaquiWhite,
    surfaceVariant = PitaquiSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFB5B5B5),
    outline = Color(0xFF383838),
    error = Color(0xFFFF6B6B),
    onError = PitaquiBlack,
    errorContainer = Color(0xFF471B1B),
    onErrorContainer = Color(0xFFFFB4B4)
)

private val PitaquiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PitaquiTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) {
        PitaquiExtraColors(
            success = Color(0xFF36C27D),
            successSoft = Color(0xFF153626),
            warning = Color(0xFFF3A73B),
            warningSoft = Color(0xFF3C2B0E),
            danger = Color(0xFFFF6B6B),
            dangerSoft = Color(0xFF411B1B),
            info = Color(0xFF6EA1FF),
            infoSoft = Color(0xFF1A2A4A),
            orangeSoft = PitaquiOrangeContainerDark,
            cardBorder = Color(0xFF333333),
            mutedText = Color(0xFFB3B3B3)
        )
    } else {
        PitaquiExtraColors()
    }

    CompositionLocalProvider(LocalPitaquiColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PitaquiTypography,
            shapes = PitaquiShapes,
            content = content
        )
    }
}
