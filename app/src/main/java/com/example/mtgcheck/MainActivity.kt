package com.example.mtgcheck

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private var autocompleteJob: Job? = null
    private var selectedCardName: String? = null
    private var currentCard: CardResponse? = null

    // Dati Paginazione Risultati Ricerca
    private var allSearchResults: List<CardResponse> = emptyList()
    private var currentPage: Int = 1
    private val pageSize: Int = 10

    private lateinit var searchRecycler: RecyclerView
    private lateinit var paginationLayout: LinearLayout
    private lateinit var textPageCounter: TextView
    private lateinit var btnPrevPage: Button
    private lateinit var btnNextPage: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val input = findViewById<AutoCompleteTextView>(R.id.cardNameInput)
        val spinnerOrder = findViewById<Spinner>(R.id.spinnerSortOrder)
        val spinnerDithering = findViewById<Spinner>(R.id.spinnerDitheringStyle)
        val button = findViewById<Button>(R.id.searchButton)

        searchRecycler = findViewById(R.id.searchResultsRecycler)
        paginationLayout = findViewById(R.id.paginationLayout)
        textPageCounter = findViewById(R.id.textPageCounter)
        btnPrevPage = findViewById(R.id.btnPrevPage)
        btnNextPage = findViewById(R.id.btnNextPage)

        searchRecycler.layoutManager = LinearLayoutManager(this)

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

        // Spinner per la selezione dello stile Dithering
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

        // Funzione per mostrare e preparare la carta selezionata per la stampa
        fun selectAndDisplayCard(card: CardResponse) {
            currentCard = card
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

        spinnerDithering.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedKey = stylesKeys.getOrElse(position) { AppSettings.STYLE_ATKINSON }
                if (selectedKey != AppSettings.getBitmapStyle(this@MainActivity)) {
                    AppSettings.setBitmapStyle(this@MainActivity, selectedKey)
                    currentCard?.let { selectAndDisplayCard(it) }
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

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

        // Funzione di aggiornamento della pagina corrente della RecyclerView (10 carte per pagina)
        fun updateResultsPage() {
            val totalPages = (allSearchResults.size + pageSize - 1) / pageSize
            if (totalPages == 0) {
                searchRecycler.visibility = View.GONE
                paginationLayout.visibility = View.GONE
                return
            }

            currentPage = currentPage.coerceIn(1, totalPages)

            val fromIndex = (currentPage - 1) * pageSize
            val toIndex = (fromIndex + pageSize).coerceAtMost(allSearchResults.size)
            val pageList = allSearchResults.subList(fromIndex, toIndex)

            textPageCounter.text = "Pagina $currentPage di $totalPages (${allSearchResults.size} carte)"
            btnPrevPage.isEnabled = currentPage > 1
            btnNextPage.isEnabled = currentPage < totalPages

            searchRecycler.visibility = View.VISIBLE
            paginationLayout.visibility = View.VISIBLE

            searchRecycler.adapter = SearchResultsAdapter(
                cards = pageList,
                onSelectCard = { card ->
                    selectAndDisplayCard(card)
                },
                onPrintDirectly = { card ->
                    selectAndDisplayCard(card)
                    printButton.performClick()
                },
                onAddToQueue = { card ->
                    PrintQueueManager.addToQueue(this@MainActivity, card, 1)
                }
            )
        }

        btnPrevPage.setOnClickListener {
            if (currentPage > 1) {
                currentPage--
                updateResultsPage()
            }
        }

        btnNextPage.setOnClickListener {
            val totalPages = (allSearchResults.size + pageSize - 1) / pageSize
            if (currentPage < totalPages) {
                currentPage++
                updateResultsPage()
            }
        }

        button.setOnClickListener {
            lifecycleScope.launch {
                val query = input.text.toString().trim()
                val selectedOrderKey = sortKeys.getOrElse(spinnerOrder.selectedItemPosition) { "name" }

                try {
                    if (query.isBlank()) {
                        val card = RetrofitClient.api.getRandomCard("")
                        allSearchResults = listOf(card)
                        currentPage = 1
                        updateResultsPage()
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
                            }

                            allSearchResults = results
                            currentPage = 1
                            updateResultsPage()

                            // Se vi è una sola carta, mostrala direttamente
                            if (results.size == 1) {
                                selectAndDisplayCard(results[0])
                            }

                        } catch (_: Exception) {
                            val card = RetrofitClient.api.getCard(input.text.toString().trim())
                            allSearchResults = listOf(card)
                            currentPage = 1
                            updateResultsPage()
                            selectAndDisplayCard(card)
                        }
                    }
                } catch (e: Exception) {
                    preview.setImageDrawable(null)
                    printButton.isEnabled = false
                    searchRecycler.visibility = View.GONE
                    paginationLayout.visibility = View.GONE
                    Toast.makeText(this@MainActivity, "Carta non trovata: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

class SearchResultsAdapter(
    private val cards: List<CardResponse>,
    private val onSelectCard: (CardResponse) -> Unit,
    private val onPrintDirectly: (CardResponse) -> Unit,
    private val onAddToQueue: (CardResponse) -> Unit
) : RecyclerView.Adapter<SearchResultsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val image: ImageView = view.findViewById(R.id.searchCardImage)
        val name: TextView = view.findViewById(R.id.searchCardName)
        val type: TextView = view.findViewById(R.id.searchCardType)
        val oracle: TextView = view.findViewById(R.id.searchCardOracle)
        val btnSelect: Button = view.findViewById(R.id.btnSelectCard)
        val btnPrint: Button = view.findViewById(R.id.btnPrintCard)
        val btnQueue: Button = view.findViewById(R.id.btnQueueCard)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_search_card, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val card = cards[position]
        holder.name.text = "${card.name} ${card.mana_cost ?: ""}"
        holder.type.text = card.type_line ?: ""
        holder.oracle.text = card.oracle_text ?: ""

        val imgUrl = card.image_uris?.artCrop
            ?: card.card_faces?.getOrNull(0)?.image_uris?.artCrop
        holder.image.load(imgUrl)

        holder.btnSelect.setOnClickListener { onSelectCard(card) }
        holder.btnPrint.setOnClickListener { onPrintDirectly(card) }
        holder.btnQueue.setOnClickListener { onAddToQueue(card) }
    }

    override fun getItemCount(): Int = cards.size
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
