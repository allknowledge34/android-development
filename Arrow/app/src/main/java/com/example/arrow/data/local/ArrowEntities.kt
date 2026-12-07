package com.example.arrow.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_progress")
data class PlayerProgressEntity(
    @PrimaryKey val id: Int = 1,
    val currentLevelId: Int = 1,
    val highestUnlockedLevelId: Int = 1,
    val totalStars: Int = 0,
    val totalScore: Long = 0L,
    val lastPlayedAtMillis: Long = 0L
)

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelId: Int,
    val isUnlocked: Boolean = false,
    val isCompleted: Boolean = false,
    val bestMoves: Int? = null,
    val bestScore: Int = 0,
    val starsEarned: Int = 0,
    val completedAtMillis: Long? = null
)

@Entity(tableName = "game_statistics")
data class GameStatisticsEntity(
    @PrimaryKey val id: Int = 1,
    val gamesPlayed: Int = 0,
    val levelsCompleted: Int = 0,
    val totalMoves: Int = 0,
    val totalPlayTimeSeconds: Long = 0L
)
