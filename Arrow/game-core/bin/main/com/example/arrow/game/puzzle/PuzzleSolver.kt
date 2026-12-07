package com.example.arrow.game.puzzle

object PuzzleSolver {

    fun findValidMoves(grid: PuzzleGrid): List<CubeEntity> {
        return grid.activeCubes().filter { cube ->
            MoveValidator.validateExit(grid, cube.id) is MoveValidationResult.Clear
        }
    }

    fun hasDeadlock(grid: PuzzleGrid): Boolean =
        grid.activeCubes().isNotEmpty() && findValidMoves(grid).isEmpty()

    fun isSolvable(level: LevelDefinition): Boolean = findSolution(level) != null

    fun findSolution(level: LevelDefinition): List<String>? {
        if (level.cubes.isEmpty()) return emptyList()

        var grid = try {
            PuzzleGrid.create(level.bounds, level.cubes)
        } catch (_: IllegalArgumentException) {
            return null
        }

        val solution = ArrayList<String>(level.cubes.size)
        while (grid.activeCubes().isNotEmpty()) {
            val nextClear = findValidMoves(grid).firstOrNull() ?: return null
            solution.add(nextClear.id)
            grid = grid.withCubeRemoved(nextClear.id)
        }
        return solution
    }

    fun verifySolution(level: LevelDefinition, solution: List<String>): Boolean {
        if (solution.size != level.cubes.size) return false
        var grid = try {
            PuzzleGrid.create(level.bounds, level.cubes)
        } catch (_: IllegalArgumentException) {
            return false
        }

        for (cubeId in solution) {
            if (MoveValidator.validateExit(grid, cubeId) !is MoveValidationResult.Clear) {
                return false
            }
            grid = grid.withCubeRemoved(cubeId)
        }
        return grid.activeCubes().isEmpty()
    }

    fun findNextHint(state: PuzzleState): String? {
        val validMoves = findValidMoves(state.grid)
        if (validMoves.isEmpty()) return null
        if (validMoves.size == 1) return validMoves.first().id

        // Prefer a clear cube that immediately unblocks the most remaining cubes.
        return validMoves.maxByOrNull { candidate ->
            val afterRemoval = state.grid.withCubeRemoved(candidate.id)
            findValidMoves(afterRemoval).size
        }?.id
    }

    fun canonicalSignature(level: LevelDefinition): String {
        if (level.cubes.isEmpty()) return "empty"
        val minX = level.cubes.minOf { it.position.x }
        val minY = level.cubes.minOf { it.position.y }
        val minZ = level.cubes.minOf { it.position.z }
        return level.cubes
            .map { cube ->
                val nx = cube.position.x - minX
                val ny = cube.position.y - minY
                val nz = cube.position.z - minZ
                "$nx,$ny,$nz:${cube.direction.name}"
            }
            .sorted()
            .joinToString("|")
    }
}
