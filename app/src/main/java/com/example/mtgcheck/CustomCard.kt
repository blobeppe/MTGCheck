package com.example.mtgcheck

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.mtgcheck.PrintManager.printBitmap

class CustomCard : AppCompatActivity() {

    private var selectedArtwork: Bitmap? = null
    private var generatedCardBitmap: Bitmap? = null

    private val pickImage =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            uri?.let {
                contentResolver.openInputStream(it)?.use { stream ->
                    selectedArtwork = BitmapFactory.decodeStream(stream)
                    Toast.makeText(this, "Artwork selezionata!", Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_custom_card)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val nameInput = findViewById<EditText>(R.id.nameInput)
        val manaInput = findViewById<EditText>(R.id.manaInput)
        val typeInput = findViewById<EditText>(R.id.typeInput)
        val rulesInput = findViewById<EditText>(R.id.rulesInput)
        val powerInput = findViewById<EditText>(R.id.powerInput)
        val toughnessInput = findViewById<EditText>(R.id.toughnessInput)

        val selectImageButton = findViewById<Button>(R.id.selectImageButton)
        val removeImageButton = findViewById<Button>(R.id.removeImageButton)
        val generateButton = findViewById<Button>(R.id.generateButton)
        val printButton = findViewById<Button>(R.id.printButton)
        val printArtworkOnlyButton = findViewById<Button>(R.id.printArtworkOnlyButton)
        val helpButton = findViewById<TextView>(R.id.helpButton)
        val previewImage = findViewById<ImageView>(R.id.previewImage)
        val spinnerDithering = findViewById<Spinner>(R.id.spinnerDitheringStyle)

        // Spinner per la selezione dello stile Dithering in-page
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

        spinnerDithering.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedKey = stylesKeys.getOrElse(position) { AppSettings.STYLE_ATKINSON }
                if (selectedKey != AppSettings.getBitmapStyle(this@CustomCard)) {
                    AppSettings.setBitmapStyle(this@CustomCard, selectedKey)
                    if (previewImage.visibility == View.VISIBLE) {
                        generateButton.performClick()
                    }
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        selectImageButton.setOnClickListener {
            pickImage.launch("image/*")
        }

        removeImageButton.setOnClickListener {
            selectedArtwork = null
            Toast.makeText(this, "Artwork rimossa", Toast.LENGTH_SHORT).show()
        }

        // Tasto ? per la guida alla formattazione dei simboli
        helpButton.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Guida Simboli Carta")
                .setMessage(
                    """
                    Per far apparire i simboli nel costo di mana o nel testo dell'oracolo, usa le parentesi graffe { }:

                    Simboli Mana:
                    • {W} = Bianco ☀️
                    • {U} = Blu 💧
                    • {B} = Nero 💀
                    • {R} = Rosso 🔥
                    • {G} = Verde 🌲
                    • {C} = Incolore 💎
                    • {0} .. {20} = Mana Generico (es. {1}, {2}, {3})
                    • {X}, {Y}, {Z} = Mana Variabile

                    Simboli Azione & Speciali:
                    • {T} = Simbolo TAP (Tappata) ↩
                    • {Q} = Simbolo UNTAP (Stappata) ↪
                    • {P} = Simbolo Zampa (Paw) 🐾
                    • {∞} = Simbolo Infinito ∞

                    Mana Firexiano e Ibrido:
                    • {W/P}, {U/P}, {B/P}, {R/P}, {G/P} = Firexiano
                    • {W/U}, {B/R}, {G/W}... = Mana Ibrido
                    """.trimIndent()
                )
                .setPositiveButton("Capito", null)
                .show()
        }

        // Generazione dell'anteprima della carta custom
        generateButton.setOnClickListener {
            val custom = CustomCardFace(
                name = nameInput.text.toString().ifBlank { "Carta Custom" },
                manaCost = manaInput.text.toString(),
                typeLine = typeInput.text.toString().ifBlank { "Creature" },
                oracleText = rulesInput.text.toString(),
                power = powerInput.text.toString(),
                toughness = toughnessInput.text.toString(),
                artwork = selectedArtwork
            )

            val card = CardResponse(
                name = custom.name,
                mana_cost = custom.manaCost,
                type_line = custom.typeLine,
                oracle_text = custom.oracleText,
                power = custom.power,
                toughness = custom.toughness,
                image_uris = null,
                card_faces = null,
                loyalty = null,
                defense = null,
                layout = "normal",
                keywords = null
            )

            HistoryManager.addHistoryItem(this@CustomCard, card, "CUSTOM")

            val artworkMap = mutableMapOf<String, Bitmap>()
            selectedArtwork?.let {
                artworkMap[card.name] = it
            }

            val bitmap = CardRenderer.createCardBitmap(
                context = this,
                card = card,
                showArtwork = AppSettings.isPrintArtworkEnabled(this),
                artworkMap = artworkMap
            )

            generatedCardBitmap = bitmap
            previewImage.visibility = View.VISIBLE
            previewImage.setImageBitmap(bitmap)
            printButton.isEnabled = true
        }

        // Stampa della carta generata
        printButton.setOnClickListener @androidx.annotation.RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT) {
            val bitmap = generatedCardBitmap
            if (bitmap != null) {
                printBitmap(this@CustomCard, bitmap)
            } else {
                Toast.makeText(this, "Genera prima l'anteprima della carta!", Toast.LENGTH_SHORT).show()
            }
        }

        // Stampa solo artwork in formato carta Magic
        printArtworkOnlyButton.setOnClickListener @androidx.annotation.RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT) {
            val artwork = selectedArtwork
            if (artwork != null) {
                val artworkCardBitmap = CardRenderer.createArtworkOnlyBitmap(this@CustomCard, artwork)
                printBitmap(this@CustomCard, artworkCardBitmap)
            } else {
                Toast.makeText(this@CustomCard, "Seleziona prima un'artwork con 'Scegli artwork'!", Toast.LENGTH_SHORT).show()
            }
        }

        // Se aperto dallo storico per "Modifica", precompila i campi e genera la carta
        if (intent.hasExtra("EXTRA_EDIT_NAME")) {
            nameInput.setText(intent.getStringExtra("EXTRA_EDIT_NAME") ?: "")
            manaInput.setText(intent.getStringExtra("EXTRA_EDIT_MANA") ?: "")
            typeInput.setText(intent.getStringExtra("EXTRA_EDIT_TYPE") ?: "")
            rulesInput.setText(intent.getStringExtra("EXTRA_EDIT_ORACLE") ?: "")
            powerInput.setText(intent.getStringExtra("EXTRA_EDIT_POWER") ?: "")
            toughnessInput.setText(intent.getStringExtra("EXTRA_EDIT_TOUGHNESS") ?: "")

            generateButton.performClick()
        }
    }
}
