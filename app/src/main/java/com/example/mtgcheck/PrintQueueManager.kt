package com.example.mtgcheck

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.annotation.RequiresPermission
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class QueueItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    var quantity: Int = 1,
    val card: CardResponse
)

object PrintQueueManager {

    private const val PREFS_NAME = "mtg_queue_prefs"
    private const val KEY_QUEUE = "print_queue_list"
    private val gson = Gson()

    fun getQueue(context: Context): List<QueueItem> {
        val json = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_QUEUE, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<QueueItem>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveQueue(context: Context, list: List<QueueItem>) {
        val json = gson.toJson(list)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUEUE, json)
            .apply()
    }

    fun addToQueue(context: Context, card: CardResponse, quantity: Int = 1) {
        val currentList = getQueue(context).toMutableList()
        val existing = currentList.firstOrNull { it.card.name.equals(card.name, ignoreCase = true) }

        if (existing != null) {
            existing.quantity += quantity
        } else {
            currentList.add(QueueItem(quantity = quantity, card = card))
        }

        saveQueue(context, currentList)
        Toast.makeText(context, "Aggiunta alla coda (${card.name})", Toast.LENGTH_SHORT).show()
    }

    fun removeFromQueue(context: Context, id: String) {
        val currentList = getQueue(context).toMutableList()
        currentList.removeAll { it.id == id }
        saveQueue(context, currentList)
    }

    fun clearQueue(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_QUEUE)
            .apply()
    }

    fun updateQuantity(context: Context, id: String, quantity: Int) {
        val currentList = getQueue(context).toMutableList()
        val item = currentList.firstOrNull { it.id == id }
        if (item != null) {
            if (quantity <= 0) {
                currentList.removeAll { it.id == id }
            } else {
                item.quantity = quantity
            }
            saveQueue(context, currentList)
        }
    }

    /**
     * Stampa in sequenza tutte le carte presenti nella coda.
     */
    @RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
    suspend fun printAllQueue(context: Context) {
        val items = getQueue(context)
        if (items.isEmpty()) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "La coda di stampa è vuota!", Toast.LENGTH_SHORT).show()
            }
            return
        }

        val showArtwork = AppSettings.isPrintArtworkEnabled(context)

        for (queueItem in items) {
            val card = queueItem.card
            val bitmap = CardRenderer.createCardBitmap(
                context = context,
                card = card,
                showArtwork = showArtwork,
                artworkMap = emptyMap()
            )

            repeat(queueItem.quantity) {
                PrintManager.printBitmap(context, bitmap)
                kotlinx.coroutines.delay(1200) // Pausa tra le stampe
            }
        }
    }
}
