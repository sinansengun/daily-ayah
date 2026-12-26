package com.cufica.dailyayah.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [DailyAyahEntity::class, CacheReferenceEntity::class, TafsirAyahEntity::class, SurahCacheEntity::class],
    version = 2,
    exportSchema = false
)
abstract class DailyAyahDatabase : RoomDatabase() {
    abstract fun dailyAyahDao(): DailyAyahDao
}