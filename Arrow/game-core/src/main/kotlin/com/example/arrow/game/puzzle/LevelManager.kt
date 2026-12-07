package com.example.arrow.game.puzzle

sealed class MoveOutcome {
    data class Success(
        val state: PuzzleState,
        val removedCube: CubeEntity,
        val exitSteps: Int
    ) : MoveOutcome()

    data class Blocked(
        val cube: CubeEntity,
        val blockingCube: CubeEntity,
        val state: PuzzleState
    ) : MoveOutcome()

    data object Invalid : MoveOutcome()
}

sealed class UndoOutcome {
    data class Restored(
        val state: PuzzleState,
        val restoredCubeId: String
    ) : UndoOutcome()

    data object Empty : UndoOutcome()
}

class LevelManager(
    customLevels: List<LevelDefinition>? = null
) {
    private val levels: List<LevelDefinition> = (customLevels ?: LevelCatalog.allLevels).also { list ->
        require(list.isNotEmpty()) { "LevelManager requires at least one level" }
        val ids = HashSet<Int>()
        for (level in list) {
            require(ids.add(level.id)) { "Duplicate level id: ${level.id}" }
            if (customLevels != null) {
                require(PuzzleSolver.isSolvable(level)) {
                    "Level ${level.id} (${level.title}) failed solvability validation"
                }
            }
        }
    }

    fun getLevels(): List<LevelDefinition> = levels

    fun getLevelsByWorld(world: WorldTier): List<LevelDefinition> =
        levels.filter { it.world == world }

    fun getLevel(levelId: Int): LevelDefinition =
        levels.firstOrNull { it.id == levelId } ?: levels.first()

    fun nextLevelId(currentLevelId: Int): Int? {
        val idx = levels.indexOfFirst { it.id == currentLevelId }
        return if (idx in 0 until levels.lastIndex) levels[idx + 1].id else null
    }

    fun createInitialState(levelId: Int): PuzzleState {
        val level = getLevel(levelId)
        val grid = PuzzleGrid.create(level.bounds, level.cubes)
        return PuzzleState(level = level, grid = grid)
    }

    fun applyMove(state: PuzzleState, cubeId: String): MoveOutcome {
        return when (val result = MoveValidator.validateExit(state.grid, cubeId)) {
            is MoveValidationResult.Clear -> {
                val updatedGrid = state.grid.withCubeRemoved(cubeId)
                val updatedState = state.copy(
                    grid = updatedGrid,
                    movesCount = state.movesCount + 1,
                    removedCubeIds = state.removedCubeIds + cubeId
                )
                MoveOutcome.Success(
                    state = updatedState,
                    removedCube = result.cube,
                    exitSteps = result.exitSteps
                )
            }
            is MoveValidationResult.Blocked -> MoveOutcome.Blocked(
                cube = result.cube,
                blockingCube = result.blockingCube,
                state = state.copy(blockedAttempts = state.blockedAttempts + 1)
            )
            MoveValidationResult.InvalidCube -> MoveOutcome.Invalid
        }
    }

    fun undo(state: PuzzleState): UndoOutcome {
        val lastRemovedId = state.removedCubeIds.lastOrNull() ?: return UndoOutcome.Empty
        val restoredGrid = state.grid.withCubeRestored(lastRemovedId)
        val updatedState = state.copy(
            grid = restoredGrid,
            movesCount = (state.movesCount - 1).coerceAtLeast(0),
            undosUsed = state.undosUsed + 1,
            removedCubeIds = state.removedCubeIds.dropLast(1)
        )
        return UndoOutcome.Restored(
            state = updatedState,
            restoredCubeId = lastRemovedId
        )
    }

    fun markHintUsed(state: PuzzleState): PuzzleState =
        state.copy(hintsUsed = state.hintsUsed + 1)
}
