package com.example.mtgcheck

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class discord : AppCompatActivity() {

    private var currentCard: CardResponse? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_discord)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val button = findViewById<Button>(R.id.discord)
        val topText = findViewById<TextView>(R.id.topText)
        val bottomText = findViewById<TextView>(R.id.bottomText)
        val secondTopText = findViewById<TextView>(R.id.secondTopText)
        val secondBotText = findViewById<TextView>(R.id.secondBotText)
        val firstImage = findViewById<ImageView>(R.id.firstImage)
        val secondImage = findViewById<ImageView>(R.id.secondImage)
        val printButton = findViewById<Button>(R.id.print)
        val preview = findViewById<ImageView>(R.id.previewImage)
        val spinnerDithering = findViewById<Spinner>(R.id.spinnerDitheringStyle)

        printButton.isEnabled = false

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
        val ditherAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            stylesDisplay
        )
        spinnerDithering.adapter = ditherAdapter

        val currentStyle = AppSettings.getBitmapStyle(this)
        val initialDitherIndex = stylesKeys.indexOf(currentStyle).coerceAtLeast(0)
        spinnerDithering.setSelection(initialDitherIndex)

        fun displayCurrentCard(card: CardResponse) {
            currentCard = card
            lifecycleScope.launch {
                CardUiHelper.displayCard(
                    this@discord,
                    card,
                    topText,
                    bottomText,
                    secondTopText,
                    secondBotText,
                    firstImage,
                    secondImage,
                    preview
                )

                CardUiHelper.setupPrintButton(
                    activity = this@discord,
                    card = card,
                    printButton = printButton,
                    previewImage = preview,
                    firstImage = firstImage,
                    secondImage = secondImage
                )
            }
        }

        spinnerDithering.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedKey = stylesKeys.getOrElse(position) { AppSettings.STYLE_ATKINSON }
                if (selectedKey != AppSettings.getBitmapStyle(this@discord)) {
                    AppSettings.setBitmapStyle(this@discord, selectedKey)
                    currentCard?.let { displayCurrentCard(it) }
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        button.setOnClickListener {
            lifecycleScope.launch {
                try {
                    val card = RetrofitClient.api.getRandomCard("-t:land game:paper")
                    HistoryManager.addHistoryItem(this@discord, card, "DISCORD")
                    displayCurrentCard(card)
                } catch (e: Exception) {
                    printButton.isEnabled = false
                    topText.text = e.toString()
                    firstImage.setImageDrawable(null)
                    secondImage.setImageDrawable(null)
                    bottomText.text = ""
                    secondTopText.text = ""
                    secondBotText.text = ""
                }
            }
        }
    }
}
