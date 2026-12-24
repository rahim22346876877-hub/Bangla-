package com.example.data.local

import android.content.Context
import com.example.data.model.DictionaryEntry
import com.example.data.model.HistoryType
import com.example.data.model.Proverb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray

class LipiRepository(
    private val context: Context,
    private val dao: LipiDao
) {
    val history: Flow<List<HistoryEntity>> = dao.observeHistory()
    val favoriteIds: Flow<Set<String>> = dao.observeFavoriteIds().map { it.toSet() }

    private var cachedProverbs: List<Proverb>? = null
    private var cachedDictionary: List<DictionaryEntry>? = null

    suspend fun loadProverbs(): List<Proverb> = withContext(Dispatchers.IO) {
        cachedProverbs?.let { return@withContext it }
        val json = context.assets.open("proverbs.json").bufferedReader().use { it.readText() }
        val array = JSONArray(json)
        val result = buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    Proverb(
                        id = obj.getString("id"),
                        language = obj.getString("language"),
                        category = obj.getString("category"),
                        original = obj.getString("original"),
                        transliteration = obj.optString("transliteration", ""),
                        literalMeaning = obj.getString("literalMeaning"),
                        contextualMeaning = obj.getString("contextualMeaning"),
                        counterpart = obj.getString("counterpart"),
                        counterpartMeaning = obj.getString("counterpartMeaning")
                    )
                )
            }
        }
        cachedProverbs = result
        result
    }

    suspend fun loadDictionary(): List<DictionaryEntry> = withContext(Dispatchers.IO) {
        cachedDictionary?.let { return@withContext it }
        val json = context.assets.open("offline_dictionary.json").bufferedReader().use { it.readText() }
        val array = JSONArray(json)
        val result = buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    DictionaryEntry(
                        en = obj.getString("en"),
                        bn = obj.getString("bn"),
                        ar = obj.getString("ar"),
                        hi = obj.getString("hi"),
                        es = obj.getString("es")
                    )
                )
            }
        }
        cachedDictionary = result
        result
    }

    suspend fun recordHistory(
        type: HistoryType,
        sourceText: String,
        outputText: String,
        metaLabel: String
    ) {
        if (sourceText.isBlank() || outputText.isBlank()) return
        dao.insertHistory(
            HistoryEntity(
                type = type.name,
                sourceText = sourceText.trim(),
                outputText = outputText.trim(),
                metaLabel = metaLabel
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) = dao.deleteHistoryItem(id)

    suspend fun clearHistory() = dao.clearHistory()

    suspend fun toggleFavorite(proverbId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.removeFavorite(proverbId)
        } else {
            dao.addFavorite(FavoriteProverbEntity(proverbId = proverbId))
        }
    }
}
