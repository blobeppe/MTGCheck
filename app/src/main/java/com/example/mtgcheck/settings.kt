package com.example.mtgcheck

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Switch
import androidx.appcompat.app.AppCompatActivity

class Settings : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val switchArtwork = findViewById<Switch>(R.id.switchArtwork)
        val switchGrayscale = findViewById<Switch>(R.id.switchGrayscale)
        val spinnerStyle = findViewById<Spinner>(R.id.spinnerBitmapStyle)
        val spinnerLanguage = findViewById<Spinner>(R.id.spinnerLanguage)

        // Configurazione Selettore Lingua
        val langDisplay = arrayOf(
            "Predefinito di sistema / System Default",
            "Italiano (Italian)",
            "English (Inglese)"
        )

        val langKeys = arrayOf(
            AppSettings.LANG_SYSTEM,
            AppSettings.LANG_ITALIAN,
            AppSettings.LANG_ENGLISH
        )

        val langAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            langDisplay
        )
        spinnerLanguage.adapter = langAdapter

        val currentLang = AppSettings.getLanguage(this)
        val initialLangIndex = langKeys.indexOf(currentLang).coerceAtLeast(0)
        spinnerLanguage.setSelection(initialLangIndex)

        spinnerLanguage.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                val selectedLang = langKeys.getOrElse(position) { AppSettings.LANG_SYSTEM }
                if (selectedLang != AppSettings.getLanguage(this@Settings)) {
                    AppSettings.setLanguage(this@Settings, selectedLang)
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Applicazione colori distinti per i pulsanti quando sono attivi
        val artworkThumbColors = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(Color.parseColor("#2E7D32"), Color.parseColor("#757575"))
        )
        val artworkTrackColors = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(Color.parseColor("#81C784"), Color.parseColor("#BDBDBD"))
        )
        switchArtwork.thumbTintList = artworkThumbColors
        switchArtwork.trackTintList = artworkTrackColors

        val grayscaleThumbColors = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(Color.parseColor("#1565C0"), Color.parseColor("#757575"))
        )
        val grayscaleTrackColors = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(Color.parseColor("#64B5F6"), Color.parseColor("#BDBDBD"))
        )
        switchGrayscale.thumbTintList = grayscaleThumbColors
        switchGrayscale.trackTintList = grayscaleTrackColors

        switchArtwork.isChecked = AppSettings.isPrintArtworkEnabled(this)
        switchGrayscale.isChecked = AppSettings.isGrayscaleEnabled(this)

        switchArtwork.setOnCheckedChangeListener { _, checked ->
            AppSettings.setPrintArtworkEnabled(this, checked)
        }

        switchGrayscale.setOnCheckedChangeListener { _, checked ->
            AppSettings.setGrayscaleEnabled(this, checked)
        }

        val stylesDisplay = arrayOf(
            "Atkinson Dithering (Consigliato)",
            "Floyd-Steinberg Dithering",
            "Stucki Dithering (Alta Definizione)",
            "Jarvis-Judice-Ninke Dithering",
            "Burkes Dithering (Veloce)",
            "Sierra Dithering (Equilibrato)",
            "Halftone (Bayer Retino)",
            "Soglia Bianco/Nero (High Contrast)"
        )

        val stylesKeys = arrayOf(
            AppSettings.STYLE_ATKINSON,
            AppSettings.STYLE_FLOYD_STEINBERG,
            AppSettings.STYLE_STUCKI,
            AppSettings.STYLE_JARVIS,
            AppSettings.STYLE_BURKES,
            AppSettings.STYLE_SIERRA,
            AppSettings.STYLE_HALFTONE,
            AppSettings.STYLE_THRESHOLD
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            stylesDisplay
        )
        spinnerStyle.adapter = adapter

        val currentStyle = AppSettings.getBitmapStyle(this)
        val initialIndex = stylesKeys.indexOf(currentStyle).coerceAtLeast(0)
        spinnerStyle.setSelection(initialIndex)

        spinnerStyle.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                val selectedKey = stylesKeys.getOrElse(position) { AppSettings.STYLE_ATKINSON }
                AppSettings.setBitmapStyle(this@Settings, selectedKey)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }
}
