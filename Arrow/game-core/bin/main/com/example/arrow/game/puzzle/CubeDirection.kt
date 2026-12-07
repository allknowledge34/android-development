package com.example.arrow.game.puzzle

enum class Axis {
    X,
    Y,
    Z
}

enum class CubeDirection(
    val dx: Int,
    val dy: Int,
    val dz: Int,
    val label: String
) {
    POS_X(1, 0, 0, "+X"),
    NEG_X(-1, 0, 0, "-X"),
    POS_Y(0, 1, 0, "+Y"),
    NEG_Y(0, -1, 0, "-Y"),
    POS_Z(0, 0, 1, "+Z"),
    NEG_Z(0, 0, -1, "-Z");

    fun axis(): Axis = when (this) {
        POS_X, NEG_X -> Axis.X
        POS_Y, NEG_Y -> Axis.Y
        POS_Z, NEG_Z -> Axis.Z
    }

    fun opposite(): CubeDirection = when (this) {
        POS_X -> NEG_X
        NEG_X -> POS_X
        POS_Y -> NEG_Y
        NEG_Y -> POS_Y
        POS_Z -> NEG_Z
        NEG_Z -> POS_Z
    }
}
