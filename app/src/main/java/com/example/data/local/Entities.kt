package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "history_entries")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val sourceText: String,
    val outputText: String,
    val metaLabel: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_proverbs")
data class FavoriteProverbEntity(
    @PrimaryKey val proverbId: String,
    val savedAt: Long = System.currentTimeMillis()
)
