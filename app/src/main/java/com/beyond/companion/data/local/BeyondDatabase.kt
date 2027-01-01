package com.beyond.companion.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProgressEntity::class,
        EpisodeProgressEntity::class,
        ViewingHistoryEntity::class,
        ComicProgressEntity::class,
        PaletteCacheEntity::class,
        UserPreferencesEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BeyondDatabase : RoomDatabase() {
    abstract fun userProgressDao(): UserProgressDao
    abstract fun episodeProgressDao(): EpisodeProgressDao
    abstract fun viewingHistoryDao(): ViewingHistoryDao
    abstract fun comicProgressDao(): ComicProgressDao
    abstract fun paletteCacheDao(): PaletteCacheDao
    abstract fun userPreferencesDao(): UserPreferencesDao

    companion object {
        fun build(context: Context): BeyondDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                BeyondDatabase::class.java,
                "beyond_companion.db"
            ).fallbackToDestructiveMigration(dropAllTables = false).build()
    }
}
