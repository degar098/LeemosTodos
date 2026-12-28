package dev.edgardeleonortega.leemostodos.i18n

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import java.util.Locale

/** [tag] null = follow the phone. */
enum class AppLanguage(val tag: String?, val nativeName: String) {
    SYSTEM(null, ""),
    SPANISH("es", "Español"),
    ENGLISH("en", "English"),
    GERMAN("de", "Deutsch"),
    FRENCH("fr", "Français"),
    ITALIAN("it", "Italiano"),
    CHINESE("zh-CN", "中文（简体）"),
    JAPANESE("ja", "日本語"),
}

/**
 * Language picked in Settings. Applied by wrapping each activity's context (attachBaseContext)
 * and the context [tr] uses outside screens.
 */
object AppLocale {
    private const val PREFS = "app_language"
    private const val KEY = "language"

    fun current(context: Context): AppLanguage {
        val name = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return AppLanguage.entries.firstOrNull { it.name == name } ?: AppLanguage.SYSTEM
    }

    /** Recreates the activity so it shows the new language. */
    fun change(activity: Activity, language: AppLanguage) {
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, language.name).commit()
        L10n.init(activity.applicationContext)
        activity.recreate()
    }

    /** Unchanged when following the phone. */
    fun wrap(base: Context): Context {
        val language = current(base)
        val locale = language.tag?.let(Locale::forLanguageTag) ?: systemLocale()
        // Dates, numbers and sorting follow it too.
        Locale.setDefault(locale)
        if (language == AppLanguage.SYSTEM) return base
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }

    fun systemLocale(): Locale = Resources.getSystem().configuration.locales[0] ?: Locale.getDefault()
}

/** Context for strings built outside screens (errors, notifications...). */
object L10n {
    @Volatile
    private var context: Context? = null

    fun init(appContext: Context) {
        context = AppLocale.wrap(appContext.applicationContext ?: appContext)
    }

    internal val resources: Resources
        get() = checkNotNull(context) { "L10n.init() was not called" }.resources
}

/** Like getString, but usable anywhere. */
fun tr(@StringRes id: Int, vararg args: Any): String = L10n.resources.getString(id, *args)

/** [count] is also passed as the first format arg when there are no others. */
fun trPlural(@PluralsRes id: Int, count: Int, vararg args: Any): String =
    if (args.isEmpty()) L10n.resources.getQuantityString(id, count, count)
    else L10n.resources.getQuantityString(id, count, *args)
