package app.simplifymy.player.util

import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import android.content.res.Resources
import android.icu.util.ULocale
import androidx.annotation.StringRes
import app.simplifymy.player.R
import java.util.Locale

/** The shipped locales. A language is picked, or left to the system. */
enum class Language(val tag: String, @StringRes val label: Int) {
    System("", R.string.language_system),
    English("en", R.string.language_en),
    Ukrainian("uk", R.string.language_uk);

    val locale: Locale? get() = tag.takeIf { it.isNotEmpty() }?.let(Locale::forLanguageTag)
}

/** True when the locale is normally written in Cyrillic, whatever subtags it carries. */
fun Locale.usesCyrillic(): Boolean =
    ULocale.addLikelySubtags(ULocale.forLocale(this)).script == "Cyrl"

object Locales {
    /** Always the platform's own choice, whatever the app has set as the JVM default. */
    private val systemLocale: Locale
        get() = Resources.getSystem().configuration.locales[0]

    /**
     * A context whose resources speak [language]. Also moves the JVM default, so date and number
     * formatting follows the same choice instead of the platform's.
     *
     * It wraps [context] rather than replacing it: permission and file-picker launchers find their
     * registry by walking up from the context to the activity, and a detached one breaks that.
     */
    fun wrap(context: Context, language: Language): Context {
        val locale = language.locale ?: systemLocale
        Locale.setDefault(locale)
        val configuration = Configuration(context.resources.configuration).apply { setLocale(locale) }
        return ContextThemeWrapper(context, 0).apply { applyOverrideConfiguration(configuration) }
    }
}
