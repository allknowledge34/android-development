package com.example.arrow.game.engine

enum class GraphicsQuality {
    LOW,
    MEDIUM,
    HIGH
}

data class GameConfig(
    val levelId: Int = 1,
    val isDarkTheme: Boolean = true,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
)
