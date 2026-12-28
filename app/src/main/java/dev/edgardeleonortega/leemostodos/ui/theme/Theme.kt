package dev.edgardeleonortega.leemostodos.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val PaperColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    // FABs ("Open file", "New folder").
    primaryContainer = Navy,
    onPrimaryContainer = Color.White,
    inversePrimary = Yellow,
    secondary = SkyDeep,
    onSecondary = Color.White,
    secondaryContainer = SkyLight,
    onSecondaryContainer = SkyInk,
    tertiary = LeafDeep,
    onTertiary = Color.White,
    tertiaryContainer = LeafLight,
    onTertiaryContainer = Color(0xFF0C2E16),
    error = BerryDeep,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD8),
    onErrorContainer = Color(0xFF410006),
    background = PaperBackground,
    onBackground = Ink,
    surface = PaperBackground,
    onSurface = Ink,
    surfaceVariant = PaperHighest,
    onSurfaceVariant = PaperInkSoft,
    surfaceTint = Navy,
    inverseSurface = NightContainer,
    inverseOnSurface = NightText,
    outline = Ink,
    outlineVariant = PaperLine,
    scrim = Color.Black,
    surfaceBright = PaperLowest,
    surfaceDim = PaperHigh,
    surfaceContainerLowest = PaperLowest,
    surfaceContainerLow = PaperLow,
    surfaceContainer = PaperContainer,
    surfaceContainerHigh = PaperHigh,
    surfaceContainerHighest = PaperHighest,
)

private val NightColors = darkColorScheme(
    primary = Yellow,
    onPrimary = YellowInk,
    // FABs ("Open file", "New folder").
    primaryContainer = SkyDeep,
    onPrimaryContainer = Color.White,
    inversePrimary = Navy,
    secondary = Sky,
    onSecondary = SkyInk,
    secondaryContainer = Navy,
    onSecondaryContainer = SkyLight,
    tertiary = LeafLight,
    onTertiary = Color(0xFF0C2E16),
    tertiaryContainer = LeafDeep,
    onTertiaryContainer = Color(0xFFC8F5D2),
    error = BerryLight,
    onError = Color(0xFF410006),
    errorContainer = BerryDeep,
    onErrorContainer = Color(0xFFFFDAD8),
    background = NightBackground,
    onBackground = NightText,
    surface = NightBackground,
    onSurface = NightText,
    surfaceVariant = NightHighest,
    onSurfaceVariant = NightTextSoft,
    surfaceTint = Yellow,
    inverseSurface = PaperContainer,
    inverseOnSurface = Ink,
    outline = NightLine,
    outlineVariant = NightLineSoft,
    scrim = Color.Black,
    surfaceBright = NightHighest,
    surfaceDim = NightLowest,
    surfaceContainerLowest = NightLowest,
    surfaceContainerLow = NightLow,
    surfaceContainer = NightContainer,
    surfaceContainerHigh = NightHigh,
    surfaceContainerHighest = NightHighest,
)

@Composable
fun LeemosTodosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Wallpaper colors (Android 12+) are off so the app keeps its own palette.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> NightColors
        else -> PaperColors
    }

    val font = UiFontPrefs.current
    val typography = remember(font) { typographyFor(font) }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        content = content
    )
}
