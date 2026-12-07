package com.example.arrow.game.puzzle

data class GridBounds(
    val minX: Int,
    val maxX: Int,
    val minY: Int,
    val maxY: Int,
    val minZ: Int,
    val maxZ: Int
) {
    init {
        require(minX <= maxX) { "minX ($minX) must be <= maxX ($maxX)" }
        require(minY <= maxY) { "minY ($minY) must be <= maxY ($maxY)" }
        require(minZ <= maxZ) { "minZ ($minZ) must be <= maxZ ($maxZ)" }
    }

    fun contains(position: GridPosition): Boolean =
        position.x in minX..maxX &&
            position.y in minY..maxY &&
            position.z in minZ..maxZ

    companion object {
        fun fromCubes(cubes: Collection<CubeEntity>, padding: Int = 0): GridBounds {
            require(cubes.isNotEmpty()) { "Cannot compute bounds from empty cube collection" }
            val minX = cubes.minOf { it.position.x } - padding
            val maxX = cubes.maxOf { it.position.x } + padding
            val minY = cubes.minOf { it.position.y } - padding
            val maxY = cubes.maxOf { it.position.y } + padding
            val minZ = cubes.minOf { it.position.z } - padding
            val maxZ = cubes.maxOf { it.position.z } + padding
            return GridBounds(minX, maxX, minY, maxY, minZ, maxZ)
        }
    }
}

class PuzzleGrid private constructor(
    val bounds: GridBounds,
    private val cubesById: Map<String, CubeEntity>,
    private val activePositions: Map<GridPosition, String>
) {
    fun allCubes(): List<CubeEntity> = cubesById.values.toList()

    fun activeCubes(): List<CubeEntity> = cubesById.values.filterNot { it.isRemoved }

    fun cubeById(id: String): CubeEntity? = cubesById[id]

    fun cubeAt(position: GridPosition): CubeEntity? = activePositions[position]?.let(cubesById::get)

    fun isInsideBounds(position: GridPosition): Boolean = bounds.contains(position)

    fun withCubeRemoved(id: String): PuzzleGrid {
        val target = cubesById[id] ?: return this
        if (target.isRemoved) return this
        val updated = cubesById.toMutableMap()
        updated[id] = target.copy(isRemoved = true)
        val updatedPositions = activePositions.toMutableMap()
        updatedPositions.remove(target.position)
        return PuzzleGrid(bounds, updated, updatedPositions)
    }

    fun withCubeRestored(id: String): PuzzleGrid {
        val target = cubesById[id] ?: return this
        if (!target.isRemoved) return this
        require(!activePositions.containsKey(target.position)) {
            "Cannot restore cube $id: position ${target.position} is occupied"
        }
        val updated = cubesById.toMutableMap()
        updated[id] = target.copy(isRemoved = false)
        val updatedPositions = activePositions.toMutableMap()
        updatedPositions[target.position] = id
        return PuzzleGrid(bounds, updated, updatedPositions)
    }

    companion object {
        fun create(bounds: GridBounds, cubes: List<CubeEntity>): PuzzleGrid {
            val byId = LinkedHashMap<String, CubeEntity>(cubes.size)
            val byPos = HashMap<GridPosition, String>(cubes.size)
            for (cube in cubes) {
                require(bounds.contains(cube.position)) {
                    "Cube ${cube.id} at ${cube.position} is outside grid bounds $bounds"
                }
                require(!byId.containsKey(cube.id)) {
                    "Duplicate cube id: ${cube.id}"
                }
                if (!cube.isRemoved) {
                    require(!byPos.containsKey(cube.position)) {
                        "Duplicate active cube at position ${cube.position}"
                    }
                    byPos[cube.position] = cube.id
                }
                byId[cube.id] = cube
            }
            return PuzzleGrid(bounds, byId, byPos)
        }
    }
}
