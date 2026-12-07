package com.example.arrow.game.puzzle

sealed class MoveValidationResult {
    data class Clear(
        val cube: CubeEntity,
        val exitSteps: Int
    ) : MoveValidationResult()

    data class Blocked(
        val cube: CubeEntity,
        val blockingCube: CubeEntity
    ) : MoveValidationResult()

    data object InvalidCube : MoveValidationResult()
}

object MoveValidator {
    fun validateExit(grid: PuzzleGrid, cubeId: String): MoveValidationResult {
        val cube = grid.cubeById(cubeId) ?: return MoveValidationResult.InvalidCube
        if (cube.isRemoved) return MoveValidationResult.InvalidCube

        var cursor = cube.position + cube.direction
        var steps = 1
        while (grid.isInsideBounds(cursor)) {
            val occupant = grid.cubeAt(cursor)
            if (occupant != null) {
                return MoveValidationResult.Blocked(cube = cube, blockingCube = occupant)
            }
            cursor += cube.direction
            steps++
        }
        return MoveValidationResult.Clear(cube = cube, exitSteps = steps)
    }
}
