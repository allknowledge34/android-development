package com.example.arrow.game.engine

interface GameSessionCallbacks {
    fun onLevelLoaded(
        levelId: Int,
        worldTitle: String,
        title: String,
        totalCubes: Int,
        parMoves: Int
    )
    fun onCubeSelected(cubeId: String?, directionLabel: String?, canExit: Boolean)
    fun onMoveMade(movesCount: Int, remainingCubes: Int, canUndo: Boolean)
    fun onUndoPerformed(movesCount: Int, remainingCubes: Int, canUndo: Boolean)
    fun onHintShown(cubeId: String, directionLabel: String)
    fun onMoveBlocked(cubeId: String, blockingCubeId: String)
    fun onLevelCompleted(
        levelId: Int,
        movesCount: Int,
        parMoves: Int,
        blockedAttempts: Int,
        hintsUsed: Int,
        undosUsed: Int
    )
}
