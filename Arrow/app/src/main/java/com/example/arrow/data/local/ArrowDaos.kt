package com.example.arrow.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerProgressDao {
    @Query("SELECT * FROM player_progress WHERE id = 1")
    fun observe(): Flow<PlayerProgressEntity?>

    @Query("SELECT * FROM player_progress WHERE id = 1")
    suspend fun getOnce(): PlayerProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PlayerProgressEntity)
}

@Dao
interface LevelProgressDao {
    @Query("SELECT * FROM level_progress ORDER BY levelId ASC")
    fun observeAll(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress WHERE levelId = :levelId")
    suspend fun getByLevelId(levelId: Int): LevelProgressEntity?

    @Query("SELECT COALESCE(SUM(starsEarned), 0) FROM level_progress")
    suspend fun sumStars(): Int

    @Query("SELECT COALESCE(SUM(bestScore), 0) FROM level_progress")
    suspend fun sumBestScores(): Long

    @Query("SELECT COUNT(*) FROM level_progress WHERE isCompleted = 1")
    suspend fun countCompleted(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LevelProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfAbsent(entities: List<LevelProgressEntity>)
}

@Dao
interface GameStatisticsDao {
    @Query("SELECT * FROM game_statistics WHERE id = 1")
    fun observe(): Flow<GameStatisticsEntity?>

    @Query("SELECT * FROM game_statistics WHERE id = 1")
    suspend fun getOnce(): GameStatisticsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: GameStatisticsEntity)
}
