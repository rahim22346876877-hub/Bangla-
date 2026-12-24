package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LipiDao {
    @Query("SELECT * FROM history_entries ORDER BY timestamp DESC LIMIT 100")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: HistoryEntity)

    @Query("DELETE FROM history_entries WHERE id = :id")
    suspend fun deleteHistoryItem(id: Long)

    @Query("DELETE FROM history_entries")
    suspend fun clearHistory()

    @Query("SELECT proverbId FROM favorite_proverbs ORDER BY savedAt DESC")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteProverbEntity)

    @Query("DELETE FROM favorite_proverbs WHERE proverbId = :proverbId")
    suspend fun removeFavorite(proverbId: String)
}
