package com.example.mtgcheck

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch

class HistoryActivity : AppCompatActivity() {

    private lateinit var recycler: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var clearAllButton: Button
    private var adapter: HistoryAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_history)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        recycler = findViewById(R.id.historyRecycler)
        emptyText = findViewById(R.id.emptyHistoryText)
        clearAllButton = findViewById(R.id.clearAllButton)

        recycler.layoutManager = LinearLayoutManager(this)

        clearAllButton.setOnClickListener {
            val items = HistoryManager.getHistory(this)
            if (items.isEmpty()) return@setOnClickListener

            AlertDialog.Builder(this)
                .setTitle("Elimina tutto lo storico")
                .setMessage("Sei sicuro di voler eliminare tutte le carte dallo storico?")
                .setPositiveButton("Sì, Elimina Tutti") { _, _ ->
                    HistoryManager.clearAllHistory(this)
                    loadHistory()
                    Toast.makeText(this, "Storico svuotato", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Annulla", null)
                .show()
        }

        loadHistory()
    }

    private fun loadHistory() {
        val items = HistoryManager.getHistory(this)
        if (items.isEmpty()) {
            emptyText.visibility = View.VISIBLE
            recycler.visibility = View.GONE
        } else {
            emptyText.visibility = View.GONE
            recycler.visibility = View.VISIBLE

            adapter = HistoryAdapter(
                items = items.toMutableList(),
                onDeleteSingle = { item ->
                    HistoryManager.deleteHistoryItem(this, item.id)
                    loadHistory()
                },
                onPrintItem = { item ->
                    printHistoryCard(item)
                },
                onEditItem = { item ->
                    editHistoryCard(item)
                }
            )
            recycler.adapter = adapter
        }
    }

    private fun editHistoryCard(item: HistoryItem) {
        val card = item.card
        val face = card.card_faces?.getOrNull(0)

        val intent = Intent(this, CustomCard::class.java).apply {
            putExtra("EXTRA_EDIT_NAME", face?.name ?: card.name)
            putExtra("EXTRA_EDIT_MANA", face?.mana_cost ?: card.mana_cost ?: "")
            putExtra("EXTRA_EDIT_TYPE", face?.type_line ?: card.type_line ?: "")
            putExtra("EXTRA_EDIT_ORACLE", face?.oracle_text ?: card.oracle_text ?: "")
            putExtra("EXTRA_EDIT_POWER", face?.power ?: card.power ?: "")
            putExtra("EXTRA_EDIT_TOUGHNESS", face?.toughness ?: card.toughness ?: "")
        }
        startActivity(intent)
    }

    private fun printHistoryCard(item: HistoryItem) {
        lifecycleScope.launch {
            try {
                val showArtwork = AppSettings.isPrintArtworkEnabled(this@HistoryActivity)
                val bitmap = CardRenderer.createCardBitmap(
                    context = this@HistoryActivity,
                    card = item.card,
                    showArtwork = showArtwork,
                    artworkMap = emptyMap()
                )

                PrintManager.printBitmap(this@HistoryActivity, bitmap)
            } catch (e: Exception) {
                Toast.makeText(this@HistoryActivity, "Errore stampa: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

class HistoryAdapter(
    private val items: MutableList<HistoryItem>,
    private val onDeleteSingle: (HistoryItem) -> Unit,
    private val onPrintItem: (HistoryItem) -> Unit,
    private val onEditItem: (HistoryItem) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val badge: TextView = view.findViewById(R.id.historyBadge)
        val date: TextView = view.findViewById(R.id.historyDate)
        val name: TextView = view.findViewById(R.id.historyCardName)
        val type: TextView = view.findViewById(R.id.historyCardType)
        val editBtn: Button = view.findViewById(R.id.editHistoryButton)
        val deleteBtn: Button = view.findViewById(R.id.deleteSingleButton)
        val printBtn: Button = view.findViewById(R.id.printHistoryButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.badge.text = item.source
        holder.date.text = item.timestamp
        holder.name.text = item.cardName
        holder.type.text = item.card.type_line ?: ""

        holder.editBtn.setOnClickListener {
            onEditItem(item)
        }

        holder.deleteBtn.setOnClickListener {
            onDeleteSingle(item)
        }

        holder.printBtn.setOnClickListener {
            onPrintItem(item)
        }
    }

    override fun getItemCount(): Int = items.size
}
