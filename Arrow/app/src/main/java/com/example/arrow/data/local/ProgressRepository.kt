package com.example.arrow.data.local

import androidx.room.withTransaction
import com.example.arrow.game.puzzle.LevelScoreSummary
import com.example.arrow.game.puzzle.ScoreCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProgressRepository(
    private val database: ArrowDatabase
) {
    private val playerDao = database.playerProgressDao()
    private val levelDao = database.levelProgressDao()
    private val statsDao = database.gameStatisticsDao()

    fun observePlayerProgress(): Flow<PlayerProgressEntity> =
        playerDao.observe().map { it ?: PlayerProgressEntity() }

    fun observeLevelProgress(): Flow<List<LevelProgressEntity>> =
        levelDao.observeAll()

    fun observeStatistics(): Flow<GameStatisticsEntity> =
        statsDao.observe().map { it ?: GameStatisticsEntity() }

    suspend fun ensureInitialized(levelIds: List<Int>) {
        if (levelIds.isEmpty()) return
        database.withTransaction {
            if (playerDao.getOnce() == null) {
                playerDao.upsert(
                    PlayerProgressEntity(
                        id = 1,
                        currentLevelId = levelIds.first(),
                        highestUnlockedLevelId = levelIds.first(),
                        totalStars = 0,
                        totalScore = 0L,
                        lastPlayedAtMillis = 0L
                    )
                )
            }
            if (statsDao.getOnce() == null) {
                statsDao.upsert(GameStatisticsEntity())
            }
            val initialEntries = levelIds.mapIndexed { index, id ->
                LevelProgressEntity(
                    levelId = id,
                    isUnlocked = index == 0
                )
            }
            levelDao.insertAllIfAbsent(initialEntries)
        }
    }

    suspend fun recordLevelCompletion(
        levelId: Int,
        movesCount: Int,
        totalCubes: Int,
        blockedAttempts: Int,
        hintsUsed: Int,
        undosUsed: Int,
        nextLevelId: Int?,
        elapsedSeconds: Long = 0L
    ): LevelScoreSummary {
        val now = System.currentTimeMillis()
        val summary = ScoreCalculator.calculate(
            totalCubes = totalCubes,
            blockedAttempts = blockedAttempts,
            hintsUsed = hintsUsed,
            undosUsed = undosUsed,
            elapsedSeconds = elapsedSeconds
        )

        database.withTransaction {
            val existingLevel = levelDao.getByLevelId(levelId)
            val bestMoves = existingLevel?.bestMoves?.let { minOf(it, movesCount) } ?: movesCount
            val bestScore = maxOf(existingLevel?.bestScore ?: 0, summary.score)
            val bestStars = maxOf(existingLevel?.starsEarned ?: 0, summary.stars)
            levelDao.upsert(
                LevelProgressEntity(
                    levelId = levelId,
                    isUnlocked = true,
                    isCompleted = true,
                    bestMoves = bestMoves,
                    bestScore = bestScore,
                    starsEarned = bestStars,
                    completedAtMillis = existingLevel?.completedAtMillis ?: now
                )
            )

            if (nextLevelId != null) {
                val nextExisting = levelDao.getByLevelId(nextLevelId)
                if (nextExisting == null) {
                    levelDao.upsert(LevelProgressEntity(levelId = nextLevelId, isUnlocked = true))
                } else if (!nextExisting.isUnlocked) {
                    levelDao.upsert(nextExisting.copy(isUnlocked = true))
                }
            }

            val totalStars = levelDao.sumStars()
            val totalScore = levelDao.sumBestScores()
            val completedCount = levelDao.countCompleted()
            val currentPlayer = playerDao.getOnce() ?: PlayerProgressEntity()
            val targetCurrent = nextLevelId ?: levelId
            playerDao.upsert(
                currentPlayer.copy(
                    currentLevelId = targetCurrent,
                    highestUnlockedLevelId = maxOf(
                        currentPlayer.highestUnlockedLevelId,
                        nextLevelId ?: levelId
                    ),
                    totalStars = totalStars,
                    totalScore = totalScore,
                    lastPlayedAtMillis = now
                )
            )

            val stats = statsDao.getOnce() ?: GameStatisticsEntity()
            statsDao.upsert(
                stats.copy(
                    gamesPlayed = stats.gamesPlayed + 1,
                    levelsCompleted = completedCount,
                    totalMoves = stats.totalMoves + movesCount,
                    totalPlayTimeSeconds = stats.totalPlayTimeSeconds + elapsedSeconds.coerceAtLeast(0L)
                )
            )
        }
        return summary
    }
}
