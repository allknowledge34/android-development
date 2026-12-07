package com.example.arrow.game.puzzle

data class LevelScoreSummary(
    val score: Int,
    val stars: Int
)

object ScoreCalculator {

    fun calculate(
        totalCubes: Int,
        blockedAttempts: Int,
        hintsUsed: Int,
        undosUsed: Int,
        elapsedSeconds: Long
    ): LevelScoreSummary {
        val safeCubes = totalCubes.coerceAtLeast(1)
        val penalties = blockedAttempts.coerceAtLeast(0) +
            hintsUsed.coerceAtLeast(0) * 2 +
            undosUsed.coerceAtLeast(0)

        val threeStarAllowance = if (safeCubes >= 14) 1 else 0
        val twoStarAllowance = (safeCubes / 3).coerceAtLeast(2)
        val stars = when {
            penalties <= threeStarAllowance -> 3
            penalties <= twoStarAllowance -> 2
            else -> 1
        }

        val baseScore = safeCubes * 120
        val accuracyBonus = ((safeCubes * 40) - penalties * 35).coerceAtLeast(0)
        val timeBudget = (safeCubes * 4 + 45).coerceAtLeast(60)
        val timeBonus = ((timeBudget - elapsedSeconds.toInt()) * 2).coerceIn(0, 240)
        return LevelScoreSummary(
            score = baseScore + accuracyBonus + timeBonus,
            stars = stars
        )
    }
}
