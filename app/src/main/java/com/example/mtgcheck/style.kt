package com.example.mtgcheck

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class style : Application() {

    override fun onCreate() {
        super.onCreate()

        AppCompatDelegate.setDefaultNightMode(
            AppCompatDelegate.MODE_NIGHT_YES
        )
    }
}