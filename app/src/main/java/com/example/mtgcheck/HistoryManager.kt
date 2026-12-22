package com.example.mtgcheck

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class HistoryItem(
    val id: String = UUID.randomUUID().toString(),
    val cardName: String,
    val source: String, // "RICERCA", "CUSTOM", "DISCORD", "MOMIR"
    val timestamp: String = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date()),
    val card: CardResponse
)

object HistoryManager {

    private const val PREFS_NAME = "mtg_history_prefs"
    private const val KEY_HISTORY_LIST = "history_list"
    private val gson = Gson()

    fun getHistory(context: Context): List<HistoryItem> {
        val json = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY_LIST, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<HistoryItem>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addHistoryItem(context: Context, card: CardResponse, source: String) {
        try {
            val currentList = getHistory(context).toMutableList()
            currentList.removeAll { it.cardName.equals(card.name, ignoreCase = true) && it.source == source }
            val newItem = HistoryItem(
                cardName = card.name,
                source = source,
                card = card
            )
            currentList.add(0, newItem)

            val trimmedList = currentList.take(100)

            val json = gson.toJson(trimmedList)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_HISTORY_LIST, json)
                .apply()
        } catch (_: Exception) {}
    }

    fun deleteHistoryItem(context: Context, id: String) {
        try {
            val currentList = getHistory(context).toMutableList()
            currentList.removeAll { it.id == id }
            val json = gson.toJson(currentList)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_HISTORY_LIST, json)
                .apply()
        } catch (_: Exception) {}
    }

    fun clearAllHistory(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_HISTORY_LIST)
            .apply()
    }
}
