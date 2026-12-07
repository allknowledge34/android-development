package com.example.arrow.game.puzzle

data class CubeEntity(
    val id: String,
    val position: GridPosition,
    val direction: CubeDirection,
    val colorIndex: Int = 0,
    val isRemoved: Boolean = false
)
