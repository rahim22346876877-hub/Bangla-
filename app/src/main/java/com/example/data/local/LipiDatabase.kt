package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HistoryEntity::class, FavoriteProverbEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LipiDatabase : RoomDatabase() {
    abstract fun lipiDao(): LipiDao

    companion object {
        @Volatile
        private var INSTANCE: LipiDatabase? = null

        fun getInstance(context: Context): LipiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LipiDatabase::class.java,
                    "lipi_keyboard.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
