package com.example.mtgcheck

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private var autocompleteJob: Job? = null
    private var selectedCardName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val input = findViewById<AutoCompleteTextView>(R.id.cardNameInput)
        val spinnerOrder = findViewById<Spinner>(R.id.spinnerSortOrder)
        val button = findViewById<Button>(R.id.searchButton)

        val topText = findViewById<TextView>(R.id.topText)
        val bottomText = findViewById<TextView>(R.id.bottomText)
        val secondTopText = findViewById<TextView>(R.id.secondTopText)
        val secondBotText = findViewById<TextView>(R.id.secondBotText)
        val firstImage = findViewById<ImageView>(R.id.firstImage)
        val secondImage = findViewById<ImageView>(R.id.secondImage)
        val printButton = findViewById<Button>(R.id.print)
        val preview = findViewById<ImageView>(R.id.previewImage)

        printButton.isEnabled = false

        // Spinner per i metodi di ordinamento Scryfall
        val sortLabels = arrayOf(
            "Nome (A-Z)",
            "Più recenti",
            "Costo Mana (CMC)",
            "Rarità",
            "Popolarità (EDHREC)"
        )
        val sortKeys = arrayOf(
            "name",
            "released",
            "cmc",
            "rarity",
            "edhrec"
        )

        val sortAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            sortLabels
        )
        spinnerOrder.adapter = sortAdapter

        // Autocomplete da Scryfall
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val query = s.toString()
                if (query == selectedCardName || query.length < 2) {
                    autocompleteJob?.cancel()
                    return
                }

                autocompleteJob?.cancel()
                autocompleteJob = lifecycleScope.launch {
                    delay(400)
                    try {
                        val result = RetrofitClient.api.autocomplete(query)
                        val adapter = ArrayAdapter(
                            this@MainActivity,
                            android.R.layout.simple_dropdown_item_1line,
                            result.data
                        )
                        input.setAdapter(adapter)
                        input.showDropDown()
                    } catch (_: Exception) {}
                }
            }
        })

        input.setOnItemClickListener { _, _, position, _ ->
            selectedCardName = input.adapter.getItem(position).toString()
            input.dismissDropDown()
        }

        // Funzione per mostrare e preparare la carta selezionata per la stampa
        fun selectAndDisplayCard(card: CardResponse) {
            HistoryManager.addHistoryItem(this@MainActivity, card, "RICERCA")
            lifecycleScope.launch {
                CardUiHelper.displayCard(
                    this@MainActivity,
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
                    activity = this@MainActivity,
                    card = card,
                    printButton = printButton,
                    previewImage = preview,
                    firstImage = firstImage,
                    secondImage = secondImage
                )
            }
        }

        button.setOnClickListener {
            lifecycleScope.launch {
                val query = input.text.toString().trim()
                val selectedOrderKey = sortKeys.getOrElse(spinnerOrder.selectedItemPosition) { "name" }

                try {
                    if (query.isBlank()) {
                        val card = RetrofitClient.api.getRandomCard("")
                        selectAndDisplayCard(card)
                    } else {
                        try {
                            val searchResponse = RetrofitClient.api.searchCards(
                                query = query,
                                order = selectedOrderKey
                            )

                            val results = searchResponse.data
                            if (results.isEmpty()) {
                                throw Exception("Nessun risultato")
                            } else if (results.size == 1) {
                                selectAndDisplayCard(results[0])
                            } else {
                                // Mostra lista di carte trovate da selezionare
                                val displayTitles = results.map { c ->
                                    val type = c.type_line ?: ""
                                    if (type.isNotBlank()) "${c.name} (${type})" else c.name
                                }.toTypedArray()

                                AlertDialog.Builder(this@MainActivity)
                                    .setTitle("Seleziona una carta (${results.size} trovate):")
                                    .setItems(displayTitles) { _, which ->
                                        selectAndDisplayCard(results[which])
                                    }
                                    .setNegativeButton("Annulla", null)
                                    .show()
                            }
                        } catch (_: Exception) {
                            // Se la ricerca per query fallisce, tenta il puntamento esatto per nome
                            val card = RetrofitClient.api.getCard(query)
                            selectAndDisplayCard(card)
                        }
                    }
                } catch (e: Exception) {
                    preview.setImageDrawable(null)
                    printButton.isEnabled = false
                    Toast.makeText(this@MainActivity, "Carta non trovata: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

fun buildStats(
    power: String?,
    toughness: String?,
    loyalty: String?,
    defense: String?
): String {
    return when {
        !power.isNullOrBlank() && !toughness.isNullOrBlank() -> "$power/$toughness"
        !loyalty.isNullOrBlank() -> "{ $loyalty }"
        !defense.isNullOrBlank() -> "{ $defense }"
        else -> ""
    }
}
