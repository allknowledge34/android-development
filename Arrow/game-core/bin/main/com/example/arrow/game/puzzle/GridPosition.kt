package com.example.arrow.game.puzzle

import kotlin.math.abs

data class GridPosition(
    val x: Int,
    val y: Int,
    val z: Int
) {
    operator fun plus(direction: CubeDirection): GridPosition = GridPosition(
        x = x + direction.dx,
        y = y + direction.dy,
        z = z + direction.dz
    )

    fun step(direction: CubeDirection, distance: Int = 1): GridPosition = GridPosition(
        x = x + direction.dx * distance,
        y = y + direction.dy * distance,
        z = z + direction.dz * distance
    )

    fun manhattanDistance(other: GridPosition): Int =
        abs(x - other.x) + abs(y - other.y) + abs(z - other.z)
}
