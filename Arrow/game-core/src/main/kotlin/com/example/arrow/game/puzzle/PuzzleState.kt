package com.example.arrow.game.puzzle

enum class LevelDifficulty {
    TUTORIAL,
    EASY,
    MEDIUM,
    HARD
}

enum class WorldTier(
    val worldNumber: Int,
    val title: String,
    val subtitle: String,
    val difficulty: LevelDifficulty
) {
    WORLD_1(1, "Beginner", "Core directions & clear exits", LevelDifficulty.TUTORIAL),
    WORLD_2(2, "Easy", "Multi-cube chains & 3D turns", LevelDifficulty.EASY),
    WORLD_3(3, "Medium", "Layered 3x3 structures", LevelDifficulty.MEDIUM),
    WORLD_4(4, "Advanced", "Dense interlocking clusters", LevelDifficulty.MEDIUM),
    WORLD_5(5, "Expert", "Deep multi-layer towers", LevelDifficulty.HARD),
    WORLD_6(6, "Master", "Large 4x4 spatial vaults", LevelDifficulty.HARD),
    WORLD_7(7, "Challenge", "Grand 3D cube labyrinths", LevelDifficulty.HARD)
}

data class LevelDefinition(
    val id: Int,
    val title: String,
    val difficulty: LevelDifficulty,
    val bounds: GridBounds,
    val cubes: List<CubeEntity>,
    val parMoves: Int,
    val world: WorldTier = WorldTier.WORLD_1
)

data class PuzzleState(
    val level: LevelDefinition,
    val grid: PuzzleGrid,
    val movesCount: Int = 0,
    val blockedAttempts: Int = 0,
    val hintsUsed: Int = 0,
    val undosUsed: Int = 0,
    val removedCubeIds: List<String> = emptyList()
) {
    val totalCubes: Int get() = level.cubes.size
    val remainingCubes: Int get() = grid.activeCubes().size
    val isSolved: Boolean get() = remainingCubes == 0
    val canUndo: Boolean get() = removedCubeIds.isNotEmpty()
    val progressFraction: Float
        get() = if (totalCubes == 0) 1f else (totalCubes - remainingCubes).toFloat() / totalCubes.toFloat()
}
