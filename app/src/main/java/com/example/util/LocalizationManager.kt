package com.example.util

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val shortLabel: String
) {
    ENGLISH("en", "English", "EN"),
    PORTUGUESE("pt", "Português", "PT"),
    FRENCH("fr", "Français", "FR");

    companion object {
        fun fromRaw(raw: String?): AppLanguage {
            val normalized = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return when {
                normalized.startsWith("pt") -> PORTUGUESE
                normalized.startsWith("fr") -> FRENCH
                normalized.startsWith("en") -> ENGLISH
                else -> ENGLISH
            }
        }

        fun systemDefault(): AppLanguage = fromRaw(Locale.getDefault().language)
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

/**
 * Returns the localized string matching the active [AppLanguage] synchronously inside Compose.
 */
@Composable
@ReadOnlyComposable
fun tr(en: String, pt: String, fr: String): String = when (LocalAppLanguage.current) {
    AppLanguage.ENGLISH -> en
    AppLanguage.PORTUGUESE -> pt
    AppLanguage.FRENCH -> fr
}

/**
 * Non-composable helper for ViewModel snackbars, validation messages, and helpers.
 */
fun trLang(language: AppLanguage, en: String, pt: String, fr: String): String = when (language) {
    AppLanguage.ENGLISH -> en
    AppLanguage.PORTUGUESE -> pt
    AppLanguage.FRENCH -> fr
}

/**
 * Creates a locale-scoped Context so Android stringResource() calls immediately reflect
 * the user's selected in-app language without recreating the Activity.
 */
fun Context.withAppLanguage(language: AppLanguage): Context {
    val locale = Locale.forLanguageTag(language.code)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    return createConfigurationContext(config)
}
