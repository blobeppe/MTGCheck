package com.example.mtgcheck

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object AppSettings {

    private const val PREFS_NAME = "mtg_settings"

    private const val KEY_PRINT_ARTWORK = "print_artwork"
    private const val KEY_GRAYSCALE = "grayscale"
    private const val KEY_BITMAP_STYLE = "bitmap_style"
    private const val KEY_LANGUAGE = "app_language"

    const val STYLE_ATKINSON = "ATKINSON"
    const val STYLE_FLOYD_STEINBERG = "FLOYD_STEINBERG"
    const val STYLE_STUCKI = "STUCKI"
    const val STYLE_JARVIS = "JARVIS"
    const val STYLE_BURKES = "BURKES"
    const val STYLE_SIERRA = "SIERRA"
    const val STYLE_HALFTONE = "HALFTONE"
    const val STYLE_THRESHOLD = "THRESHOLD"

    const val LANG_SYSTEM = "system"
    const val LANG_ITALIAN = "it"
    const val LANG_ENGLISH = "en"

    fun isPrintArtworkEnabled(context: Context): Boolean {
        return context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PRINT_ARTWORK, true)
    }

    fun setPrintArtworkEnabled(
        context: Context,
        enabled: Boolean
    ) {
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PRINT_ARTWORK, enabled)
            .apply()
    }

    fun isGrayscaleEnabled(context: Context): Boolean {
        return context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_GRAYSCALE, false)
    }

    fun setGrayscaleEnabled(
        context: Context,
        enabled: Boolean
    ) {
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_GRAYSCALE, enabled)
            .apply()
    }

    fun getBitmapStyle(context: Context): String {
        return context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BITMAP_STYLE, STYLE_ATKINSON) ?: STYLE_ATKINSON
    }

    fun setBitmapStyle(context: Context, style: String) {
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BITMAP_STYLE, style)
            .apply()
    }

    fun getLanguage(context: Context): String {
        return context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, LANG_SYSTEM) ?: LANG_SYSTEM
    }

    fun setLanguage(context: Context, lang: String) {
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, lang)
            .apply()

        val localeList = if (lang == LANG_SYSTEM || lang.isBlank()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(lang)
        }
        AppCompatDelegate.setApplicationLocales(localeList)
    }
}
