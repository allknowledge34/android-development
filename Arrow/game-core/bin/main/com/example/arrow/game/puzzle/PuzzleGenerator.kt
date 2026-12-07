package com.example.arrow.game.puzzle

import kotlin.random.Random

enum class PuzzleShape {
    FULL_PRISM,
    HOLLOW_SHELL,
    STAIRCASE,
    CROSS_TOWER,
    BRIDGE_ARCH,
    CONNECTED_CLUSTER
}

data class GeneratorSpec(
    val levelId: Int,
    val title: String,
    val world: WorldTier,
    val width: Int,
    val height: Int,
    val depth: Int,
    val targetCubes: Int,
    val shape: PuzzleShape,
    val seed: Long,
    val dependencyBias: Int = 2
)

object PuzzleGenerator {

    fun generate(
        spec: GeneratorSpec,
        existingSignatures: Set<String> = emptySet()
    ): LevelDefinition {
        var attempt = 0
        while (attempt < 64) {
            val candidate = generateCandidate(spec, attempt)
            val signature = PuzzleSolver.canonicalSignature(candidate)
            val solution = PuzzleSolver.findSolution(candidate)
            if (solution != null &&
                PuzzleSolver.verifySolution(candidate, solution) &&
                signature !in existingSignatures
            ) {
                return candidate
            }
            attempt++
        }
        error("Failed to generate unique solvable level ${spec.levelId} (${spec.title})")
    }

    private fun generateCandidate(spec: GeneratorSpec, attempt: Int): LevelDefinition {
        val rng = Random(spec.seed + attempt * 7919L)
        val bounds = GridBounds(
            minX = 0,
            maxX = spec.width - 1,
            minY = 0,
            maxY = spec.height - 1,
            minZ = 0,
            maxZ = spec.depth - 1
        )

        val positions = buildShapePositions(
            bounds = bounds,
            shape = spec.shape,
            targetCount = spec.targetCubes,
            rng = rng
        )

        val occupied = positions.toMutableSet()
        val removed = HashSet<GridPosition>(positions.size)
        val directionCounts = IntArray(CubeDirection.entries.size)
        val generatedCubes = ArrayList<CubeEntity>(positions.size)
        var cubeCounter = 1

        while (occupied.isNotEmpty()) {
            val candidates = ArrayList<Pair<GridPosition, List<CubeDirection>>>()
            for (pos in occupied) {
                val clearDirs = CubeDirection.entries.filter { dir ->
                    isRayClearInSet(pos, dir, bounds, occupied)
                }
                if (clearDirs.isNotEmpty()) {
                    candidates.add(pos to clearDirs)
                }
            }

            // Pick among exposed positions; bias slightly toward outer/varied faces
            val chosenPair = candidates[rng.nextInt(candidates.size)]
            val pos = chosenPair.first
            val clearDirs = chosenPair.second

            val chosenDir = clearDirs.maxByOrNull { dir ->
                val hitsRemovedCount = countRayHitsInSet(pos, dir, bounds, removed)
                val freqPenalty = directionCounts[dir.ordinal] * 2
                val depScore = hitsRemovedCount * spec.dependencyBias * 5
                depScore - freqPenalty + rng.nextInt(6)
            } ?: clearDirs.first()

            directionCounts[chosenDir.ordinal]++
            occupied.remove(pos)
            removed.add(pos)

            generatedCubes.add(
                CubeEntity(
                    id = "c$cubeCounter",
                    position = pos,
                    direction = chosenDir,
                    colorIndex = (pos.x + pos.y * 2 + pos.z + chosenDir.ordinal) % 6
                )
            )
            cubeCounter++
        }

        val orderedCubes = generatedCubes.sortedWith(
            compareBy<CubeEntity>({ it.position.y }, { it.position.z }, { it.position.x })
        )

        return LevelDefinition(
            id = spec.levelId,
            title = spec.title,
            difficulty = spec.world.difficulty,
            bounds = bounds,
            cubes = orderedCubes,
            parMoves = orderedCubes.size,
            world = spec.world
        )
    }

    private fun buildShapePositions(
        bounds: GridBounds,
        shape: PuzzleShape,
        targetCount: Int,
        rng: Random
    ): List<GridPosition> {
        val all = ArrayList<GridPosition>()
        for (y in bounds.minY..bounds.maxY) {
            for (z in bounds.minZ..bounds.maxZ) {
                for (x in bounds.minX..bounds.maxX) {
                    all.add(GridPosition(x, y, z))
                }
            }
        }

        val desired = targetCount.coerceIn(1, all.size)
        val filtered = when (shape) {
            PuzzleShape.FULL_PRISM -> all
            PuzzleShape.HOLLOW_SHELL -> all.filter { pos ->
                pos.x == bounds.minX || pos.x == bounds.maxX ||
                    pos.y == bounds.minY || pos.y == bounds.maxY ||
                    pos.z == bounds.minZ || pos.z == bounds.maxZ
            }
            PuzzleShape.STAIRCASE -> all.filter { pos ->
                pos.y <= (bounds.maxX - pos.x) + (bounds.maxZ - pos.z) / 2
            }
            PuzzleShape.CROSS_TOWER -> {
                val cx = (bounds.minX + bounds.maxX) / 2
                val cz = (bounds.minZ + bounds.maxZ) / 2
                all.filter { pos -> pos.x == cx || pos.z == cz || pos.y == 0 }
            }
            PuzzleShape.BRIDGE_ARCH -> all.filter { pos ->
                pos.y == bounds.maxY || pos.x == bounds.minX || pos.x == bounds.maxX
            }
            PuzzleShape.CONNECTED_CLUSTER -> growConnectedCluster(bounds, desired, rng)
        }

        if (filtered.size == desired) return filtered
        if (filtered.size > desired) {
            // Keep bottom-heavy support + random selection up to desired size
            val shuffled = filtered.shuffled(rng)
            return shuffled.sortedBy { it.y }.take(desired)
        }
        val remaining = (all - filtered.toSet()).shuffled(rng)
        return (filtered + remaining).take(desired)
    }

    private fun growConnectedCluster(
        bounds: GridBounds,
        desired: Int,
        rng: Random
    ): List<GridPosition> {
        val start = GridPosition(
            (bounds.minX + bounds.maxX) / 2,
            bounds.minY,
            (bounds.minZ + bounds.maxZ) / 2
        )
        val cluster = LinkedHashSet<GridPosition>()
        cluster.add(start)
        val frontier = ArrayList<GridPosition>()

        fun addNeighbors(p: GridPosition) {
            for (dir in CubeDirection.entries) {
                val n = p + dir
                if (bounds.contains(n) && n !in cluster && n !in frontier) {
                    frontier.add(n)
                }
            }
        }

        addNeighbors(start)
        while (cluster.size < desired && frontier.isNotEmpty()) {
            val pick = frontier.removeAt(rng.nextInt(frontier.size))
            cluster.add(pick)
            addNeighbors(pick)
        }
        return cluster.toList()
    }

    private fun isRayClearInSet(
        origin: GridPosition,
        dir: CubeDirection,
        bounds: GridBounds,
        occupied: Set<GridPosition>
    ): Boolean {
        var cursor = origin + dir
        while (bounds.contains(cursor)) {
            if (cursor in occupied) return false
            cursor += dir
        }
        return true
    }

    private fun countRayHitsInSet(
        origin: GridPosition,
        dir: CubeDirection,
        bounds: GridBounds,
        removed: Set<GridPosition>
    ): Int {
        var hits = 0
        var cursor = origin + dir
        while (bounds.contains(cursor)) {
            if (cursor in removed) hits++
            cursor += dir
        }
        return hits
    }
}
