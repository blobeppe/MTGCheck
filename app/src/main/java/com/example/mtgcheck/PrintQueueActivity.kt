package com.example.mtgcheck

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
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

class PrintQueueActivity : AppCompatActivity() {

    private lateinit var recycler: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var titleText: TextView
    private lateinit var clearButton: Button
    private lateinit var importButton: Button
    private lateinit var printAllButton: Button
    private var adapter: QueueAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_print_queue)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        recycler = findViewById(R.id.queueRecycler)
        emptyText = findViewById(R.id.emptyQueueText)
        titleText = findViewById(R.id.queueTitle)
        clearButton = findViewById(R.id.clearQueueButton)
        importButton = findViewById(R.id.importDecklistButton)
        printAllButton = findViewById(R.id.printAllQueueButton)

        recycler.layoutManager = LinearLayoutManager(this)

        clearButton.setOnClickListener {
            PrintQueueManager.clearQueue(this)
            loadQueue()
            Toast.makeText(this, "Coda svuotata", Toast.LENGTH_SHORT).show()
        }

        importButton.setOnClickListener {
            showImportDecklistDialog()
        }

        printAllButton.setOnClickListener @androidx.annotation.RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT) {
            lifecycleScope.launch {
                PrintQueueManager.printAllQueue(this@PrintQueueActivity)
            }
        }

        loadQueue()
    }

    private fun loadQueue() {
        val items = PrintQueueManager.getQueue(this)
        val totalCount = items.sumOf { it.quantity }

        titleText.text = "Coda di Stampa ($totalCount carte)"

        if (items.isEmpty()) {
            emptyText.visibility = View.VISIBLE
            recycler.visibility = View.GONE
        } else {
            emptyText.visibility = View.GONE
            recycler.visibility = View.VISIBLE

            adapter = QueueAdapter(
                items = items.toMutableList(),
                onIncrease = { item ->
                    PrintQueueManager.updateQuantity(this, item.id, item.quantity + 1)
                    loadQueue()
                },
                onDecrease = { item ->
                    PrintQueueManager.updateQuantity(this, item.id, item.quantity - 1)
                    loadQueue()
                },
                onDelete = { item ->
                    PrintQueueManager.removeFromQueue(this, item.id)
                    loadQueue()
                }
            )
            recycler.adapter = adapter
        }
    }

    private fun showImportDecklistDialog() {
        val editText = EditText(this).apply {
            hint = "Incolla qui la tua decklist (es.\n4 Sol Ring\n2 Counterspell\nLightning Bolt)"
            minLines = 6
            gravity = android.view.Gravity.TOP
        }

        AlertDialog.Builder(this)
            .setTitle("Importa Decklist")
            .setView(editText)
            .setPositiveButton("Importa e Cerca") { _, _ ->
                val text = editText.text.toString()
                if (text.isNotBlank()) {
                    parseAndImportDecklist(text)
                }
            }
            .setNegativeButton("Annulla", null)
            .show()
    }

    private fun parseAndImportDecklist(text: String) {
        lifecycleScope.launch {
            val lines = text.split("\n")
            var importedCount = 0

            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.isBlank() || trimmed.startsWith("//") || trimmed.startsWith("#")) continue

                // Pattern: "4 Sol Ring" -> qty=4, name="Sol Ring"
                val regex = Regex("^(\\d+)\\s+(.+)$")
                val match = regex.find(trimmed)

                val qty = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
                val cardName = match?.groupValues?.getOrNull(2) ?: trimmed

                try {
                    val card = RetrofitClient.api.getCard(cardName)
                    PrintQueueManager.addToQueue(this@PrintQueueActivity, card, qty)
                    importedCount += qty
                } catch (_: Exception) {
                    Toast.makeText(this@PrintQueueActivity, "Carta non trovata: $cardName", Toast.LENGTH_SHORT).show()
                }
            }

            Toast.makeText(this@PrintQueueActivity, "Importate $importedCount carte nella coda!", Toast.LENGTH_LONG).show()
            loadQueue()
        }
    }
}

class QueueAdapter(
    private val items: MutableList<QueueItem>,
    private val onIncrease: (QueueItem) -> Unit,
    private val onDecrease: (QueueItem) -> Unit,
    private val onDelete: (QueueItem) -> Unit
) : RecyclerView.Adapter<QueueAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val qty: TextView = view.findViewById(R.id.queueQuantityText)
        val name: TextView = view.findViewById(R.id.queueCardName)
        val type: TextView = view.findViewById(R.id.queueCardType)
        val incBtn: Button = view.findViewById(R.id.queueIncreaseButton)
        val decBtn: Button = view.findViewById(R.id.queueDecreaseButton)
        val deleteBtn: Button = view.findViewById(R.id.queueDeleteButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_queue, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.qty.text = "${item.quantity}x"
        holder.name.text = item.card.name
        holder.type.text = item.card.type_line ?: ""

        holder.incBtn.setOnClickListener { onIncrease(item) }
        holder.decBtn.setOnClickListener { onDecrease(item) }
        holder.deleteBtn.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size
}
