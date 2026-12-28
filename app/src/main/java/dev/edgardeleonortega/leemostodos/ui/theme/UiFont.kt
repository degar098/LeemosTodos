package dev.edgardeleonortega.leemostodos.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import dev.edgardeleonortega.leemostodos.R

/**
 * Interface fonts (not used for document content). [scale] evens out visual size: VT323 and
 * Jacquard run small and Silkscreen runs wide. All under the SIL OFL (assets/licenses).
 * Glyphs a font lacks (Chinese, Japanese) fall back to the system font.
 */
enum class UiFont(val displayName: String?, val scale: Float, familyProvider: () -> FontFamily) {
    SYSTEM(null, 1f, { FontFamily.Default }),
    ANTA("Anta", 1f, { FontFamily(Font(R.font.anta_regular, FontWeight.Normal)) }),
    PIXELIFY_SANS("Pixelify Sans", 1.05f, {
        FontFamily(
            Font(R.font.pixelify_sans_regular, FontWeight.Normal),
            Font(R.font.pixelify_sans_medium, FontWeight.Medium),
            Font(R.font.pixelify_sans_semibold, FontWeight.SemiBold),
            Font(R.font.pixelify_sans_bold, FontWeight.Bold),
        )
    }),
    SILKSCREEN("Silkscreen", 0.85f, {
        FontFamily(
            Font(R.font.silkscreen_regular, FontWeight.Normal),
            Font(R.font.silkscreen_bold, FontWeight.Bold),
        )
    }),
    VT323("VT323", 1.3f, { FontFamily(Font(R.font.vt323_regular, FontWeight.Normal)) }),
    JACQUARD_12("Jacquard 12", 1.3f, { FontFamily(Font(R.font.jacquard12_regular, FontWeight.Normal)) });

    val family: FontFamily by lazy(familyProvider)
}

/** Changing it redraws the whole app immediately. */
object UiFontPrefs {
    private const val PREFS = "app_appearance"
    private const val KEY = "ui_font"
    val DEFAULT = UiFont.ANTA

    var current: UiFont by mutableStateOf(DEFAULT)
        private set

    fun init(context: Context) {
        val name = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        current = UiFont.entries.firstOrNull { it.name == name } ?: DEFAULT
    }

    fun set(context: Context, font: UiFont) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, font.name).apply()
        current = font
    }
}
