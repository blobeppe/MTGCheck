package com.example.mtgcheck

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.content.Context
import android.widget.Switch

class Settings : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val switchArtwork =
            findViewById<Switch>(R.id.switchArtwork)

        val switchGrayscale =
            findViewById<Switch>(R.id.switchGrayscale)

        switchArtwork.isChecked =
            AppSettings.isPrintArtworkEnabled(this)

        switchGrayscale.isChecked =
            AppSettings.isGrayscaleEnabled(this)

        switchArtwork.setOnCheckedChangeListener { _, checked ->
            AppSettings.setPrintArtworkEnabled(
                this,
                checked
            )
        }

        switchGrayscale.setOnCheckedChangeListener { _, checked ->
            AppSettings.setGrayscaleEnabled(
                this,
                checked
            )
        }


    }
}


