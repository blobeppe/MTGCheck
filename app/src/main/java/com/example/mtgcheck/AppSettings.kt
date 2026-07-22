package com.example.mtgcheck

import android.content.Context

object AppSettings {

    private const val PREFS_NAME = "mtg_settings"

    private const val KEY_PRINT_ARTWORK = "print_artwork"
    private const val KEY_GRAYSCALE = "grayscale"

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
}