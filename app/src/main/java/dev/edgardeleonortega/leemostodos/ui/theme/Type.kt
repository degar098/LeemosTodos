package dev.edgardeleonortega.leemostodos.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily

/** Document content (TXT, cells...) stays on the system font; it's easier for long reading. */
val ReadingFontFamily: FontFamily = FontFamily.Default

/** App-wide text styles in the font chosen in Settings. */
fun typographyFor(font: UiFont): Typography {
    val base = Typography()
    if (font == UiFont.SYSTEM) return base
    val family = font.family
    val scale = font.scale
    // Line height grows slower than the font so lists and buttons don't stretch.
    val lineScale = if (scale > 1f) 1f + (scale - 1f) * 0.6f else scale
    fun TextStyle.withFont() = copy(
        fontFamily = family,
        fontSize = fontSize * scale,
        lineHeight = lineHeight * lineScale,
    )
    return Typography(
        displayLarge = base.displayLarge.withFont(),
        displayMedium = base.displayMedium.withFont(),
        displaySmall = base.displaySmall.withFont(),
        headlineLarge = base.headlineLarge.withFont(),
        headlineMedium = base.headlineMedium.withFont(),
        headlineSmall = base.headlineSmall.withFont(),
        titleLarge = base.titleLarge.withFont(),
        titleMedium = base.titleMedium.withFont(),
        titleSmall = base.titleSmall.withFont(),
        bodyLarge = base.bodyLarge.withFont(),
        bodyMedium = base.bodyMedium.withFont(),
        bodySmall = base.bodySmall.withFont(),
        labelLarge = base.labelLarge.withFont(),
        labelMedium = base.labelMedium.withFont(),
        labelSmall = base.labelSmall.withFont(),
    )
}
