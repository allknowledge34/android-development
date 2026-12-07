package com.example.arrow.game.puzzle

object LevelCatalog {

    val allLevels: List<LevelDefinition> by lazy { buildAll100Levels() }

    private fun buildAll100Levels(): List<LevelDefinition> {
        val result = ArrayList<LevelDefinition>(100)
        val signatures = HashSet<String>(128)

        for (level in HandcraftedLevels.firstTwenty()) {
            require(PuzzleSolver.isSolvable(level)) { "Handcrafted level ${level.id} unsolvable" }
            val sig = PuzzleSolver.canonicalSignature(level)
            require(signatures.add(sig)) { "Duplicate signature in handcrafted level ${level.id}" }
            result.add(level)
        }

        val shapes = PuzzleShape.entries
        for (id in 21..100) {
            val world = worldForLevelId(id)
            val spec = buildSpecForId(id, world, shapes[(id - 21) % shapes.size])
            val generated = PuzzleGenerator.generate(spec, signatures)
            signatures.add(PuzzleSolver.canonicalSignature(generated))
            result.add(generated)
        }

        return result
    }

    private fun worldForLevelId(id: Int): WorldTier = when (id) {
        in 1..10 -> WorldTier.WORLD_1
        in 11..25 -> WorldTier.WORLD_2
        in 26..40 -> WorldTier.WORLD_3
        in 41..55 -> WorldTier.WORLD_4
        in 56..70 -> WorldTier.WORLD_5
        in 71..85 -> WorldTier.WORLD_6
        else -> WorldTier.WORLD_7
    }

    private fun buildSpecForId(id: Int, world: WorldTier, shape: PuzzleShape): GeneratorSpec {
        val (w, h, d, count, bias) = when (world) {
            WorldTier.WORLD_1 -> listOf(2, 2, 2, 6, 1)
            WorldTier.WORLD_2 -> listOf(3, 2, 3, 11 + (id - 21), 2)
            WorldTier.WORLD_3 -> {
                val progress = id - 26
                listOf(3, 3, 3, 14 + (progress % 6), 3)
            }
            WorldTier.WORLD_4 -> {
                val progress = id - 41
                listOf(3, 3, 3, 20 + (progress % 8), 3)
            }
            WorldTier.WORLD_5 -> {
                val progress = id - 56
                listOf(4, 3, 3, 26 + (progress % 10), 4)
            }
            WorldTier.WORLD_6 -> {
                val progress = id - 71
                listOf(4, 4, 3, 34 + (progress % 14), 4)
            }
            WorldTier.WORLD_7 -> {
                val progress = id - 86
                listOf(4, 4, 4, 44 + ((progress * 20) / 14), 5)
            }
        }
        val title = "${world.title} ${((id - 1) % 15) + 1}"
        return GeneratorSpec(
            levelId = id,
            title = title,
            world = world,
            width = w,
            height = h,
            depth = d,
            targetCubes = count,
            shape = shape,
            seed = 10_000L + id * 137L,
            dependencyBias = bias
        )
    }
}
