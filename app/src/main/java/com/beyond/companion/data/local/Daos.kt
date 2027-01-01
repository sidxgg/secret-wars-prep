package com.beyond.companion.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProgressDao {
    @Query("SELECT * FROM user_progress")
    fun observeAll(): Flow<List<UserProgressEntity>>

    @Query("SELECT * FROM user_progress")
    suspend fun getAllOnce(): List<UserProgressEntity>

    @Query("SELECT * FROM user_progress WHERE contentId = :contentId")
    fun observeById(contentId: String): Flow<UserProgressEntity?>

    @Query("SELECT * FROM user_progress WHERE contentId = :contentId")
    suspend fun getByIdOnce(contentId: String): UserProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<UserProgressEntity>)

    @Query("DELETE FROM user_progress")
    suspend fun clearAll()
}

@Dao
interface EpisodeProgressDao {
    @Query("SELECT * FROM episode_progress")
    fun observeAll(): Flow<List<EpisodeProgressEntity>>

    @Query("SELECT * FROM episode_progress")
    suspend fun getAllOnce(): List<EpisodeProgressEntity>

    @Query("SELECT * FROM episode_progress WHERE contentId = :contentId")
    fun observeForContent(contentId: String): Flow<List<EpisodeProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EpisodeProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<EpisodeProgressEntity>)

    @Query("DELETE FROM episode_progress")
    suspend fun clearAll()
}

@Dao
interface ViewingHistoryDao {
    @Query("SELECT * FROM viewing_history ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<ViewingHistoryEntity>>

    @Query("SELECT * FROM viewing_history ORDER BY timestampMillis DESC")
    suspend fun getAllOnce(): List<ViewingHistoryEntity>

    @Query("SELECT * FROM viewing_history WHERE contentId = :contentId ORDER BY timestampMillis DESC")
    fun observeForContent(contentId: String): Flow<List<ViewingHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ViewingHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ViewingHistoryEntity>)

    @Query("DELETE FROM viewing_history")
    suspend fun clearAll()
}

@Dao
interface ComicProgressDao {
    @Query("SELECT * FROM comic_progress")
    fun observeAll(): Flow<List<ComicProgressEntity>>

    @Query("SELECT * FROM comic_progress")
    suspend fun getAllOnce(): List<ComicProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ComicProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ComicProgressEntity>)

    @Query("DELETE FROM comic_progress")
    suspend fun clearAll()
}

@Dao
interface PaletteCacheDao {
    @Query("SELECT * FROM palette_cache WHERE contentId = :contentId")
    suspend fun getById(contentId: String): PaletteCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PaletteCacheEntity)
}

@Dao
interface UserPreferencesDao {
    @Query("SELECT * FROM user_preferences WHERE id = 1")
    fun observe(): Flow<UserPreferencesEntity?>

    @Query("SELECT * FROM user_preferences WHERE id = 1")
    suspend fun getOnce(): UserPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserPreferencesEntity)

    @Query("DELETE FROM user_preferences")
    suspend fun clearAll()
}
