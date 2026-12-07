package com.example.arrow.game.puzzle

object HandcraftedLevels {

    fun firstTwenty(): List<LevelDefinition> = listOf(
        // World 1: Beginner (Levels 1-10)
        LevelDefinition(
            id = 1,
            title = "Test Cube",
            difficulty = LevelDifficulty.TUTORIAL,
            bounds = GridBounds(-1, 1, 0, 1, -1, 1),
            cubes = listOf(
                CubeEntity("c1", GridPosition(0, 0, 0), CubeDirection.POS_X, 0)
            ),
            parMoves = 1,
            world = WorldTier.WORLD_1
        ),
        LevelDefinition(
            id = 2,
            title = "Clear the Path",
            difficulty = LevelDifficulty.TUTORIAL,
            bounds = GridBounds(0, 1, 0, 0, 0, 1),
            cubes = listOf(
                CubeEntity("c1", GridPosition(0, 0, 0), CubeDirection.POS_X, 0),
                CubeEntity("c2", GridPosition(1, 0, 0), CubeDirection.POS_Z, 1)
            ),
            parMoves = 2,
            world = WorldTier.WORLD_1
        ),
        LevelDefinition(
            id = 3,
            title = "Triple Cross",
            difficulty = LevelDifficulty.TUTORIAL,
            bounds = GridBounds(0, 1, 0, 1, 0, 1),
            cubes = listOf(
                CubeEntity("c1", GridPosition(0, 0, 0), CubeDirection.POS_Y, 0),
                CubeEntity("c2", GridPosition(0, 1, 0), CubeDirection.POS_X, 1),
                CubeEntity("c3", GridPosition(1, 1, 0), CubeDirection.POS_Z, 2)
            ),
            parMoves = 3,
            world = WorldTier.WORLD_1
        ),
        LevelDefinition(
            id = 4,
            title = "Cube Cluster",
            difficulty = LevelDifficulty.TUTORIAL,
            bounds = GridBounds(0, 1, 0, 1, 0, 1),
            cubes = listOf(
                CubeEntity("c1", GridPosition(0, 0, 0), CubeDirection.POS_X, 0),
                CubeEntity("c2", GridPosition(1, 0, 0), CubeDirection.POS_Y, 1),
                CubeEntity("c3", GridPosition(1, 1, 0), CubeDirection.POS_Z, 2),
                CubeEntity("c4", GridPosition(1, 1, 1), CubeDirection.NEG_X, 3)
            ),
            parMoves = 4,
            world = WorldTier.WORLD_1
        ),
        LevelDefinition(
            id = 5,
            title = "Reverse Line",
            difficulty = LevelDifficulty.TUTORIAL,
            bounds = GridBounds(0, 3, 0, 0, 0, 0),
            cubes = listOf(
                CubeEntity("c1", GridPosition(0, 0, 0), CubeDirection.POS_X, 0),
                CubeEntity("c2", GridPosition(1, 0, 0), CubeDirection.POS_X, 1),
                CubeEntity("c3", GridPosition(2, 0, 0), CubeDirection.POS_X, 2),
                CubeEntity("c4", GridPosition(3, 0, 0), CubeDirection.POS_Z, 3)
            ),
            parMoves = 4,
            world = WorldTier.WORLD_1
        ),
        LevelDefinition(
            id = 6,
            title = "Vertical Lift",
            difficulty = LevelDifficulty.TUTORIAL,
            bounds = GridBounds(0, 1, 0, 2, 0, 1),
            cubes = listOf(
                CubeEntity("c1", GridPosition(0, 0, 0), CubeDirection.POS_Y, 0),
                CubeEntity("c2", GridPosition(0, 1, 0), CubeDirection.POS_Y, 1),
                CubeEntity("c3", GridPosition(0, 2, 0), CubeDirection.NEG_Z, 2),
                CubeEntity("c4", GridPosition(1, 0, 0), CubeDirection.NEG_X, 3),
                CubeEntity("c5", GridPosition(1, 1, 0), CubeDirection.POS_Z, 4)
            ),
            parMoves = 5,
            world = WorldTier.WORLD_1
        ),
        LevelDefinition(
            id = 7,
            title = "Six Directions",
            difficulty = LevelDifficulty.TUTORIAL,
            bounds = GridBounds(0, 2, 0, 1, 0, 2),
            cubes = listOf(
                CubeEntity("c1", GridPosition(1, 0, 1), CubeDirection.POS_Y, 0),
                CubeEntity("c2", GridPosition(1, 1, 1), CubeDirection.POS_X, 1),
                CubeEntity("c3", GridPosition(2, 1, 1), CubeDirection.POS_Z, 2),
                CubeEntity("c4", GridPosition(2, 1, 2), CubeDirection.NEG_Y, 3),
                CubeEntity("c5", GridPosition(2, 0, 2), CubeDirection.NEG_X, 4),
                CubeEntity("c6", GridPosition(0, 0, 2), CubeDirection.NEG_Z, 5)
            ),
            parMoves = 6,
            world = WorldTier.WORLD_1
        ),
        LevelDefinition(
            id = 8,
            title = "Corner Peel",
            difficulty = LevelDifficulty.TUTORIAL,
            bounds = GridBounds(0, 1, 0, 1, 0, 1),
            cubes = listOf(
                CubeEntity("c1", GridPosition(0, 0, 0), CubeDirection.POS_Z, 0),
                CubeEntity("c2", GridPosition(0, 0, 1), CubeDirection.POS_X, 1),
                CubeEntity("c3", GridPosition(1, 0, 1), CubeDirection.POS_Y, 2),
                CubeEntity("c4", GridPosition(1, 1, 1), CubeDirection.NEG_Z, 3),
                CubeEntity("c5", GridPosition(1, 1, 0), CubeDirection.NEG_X, 4),
                CubeEntity("c6", GridPosition(0, 1, 0), CubeDirection.POS_Y, 5)
            ),
            parMoves = 6,
            world = WorldTier.WORLD_1
        ),
        LevelDefinition(
            id = 9,
            title = "Twin Columns",
            difficulty = LevelDifficulty.TUTORIAL,
            bounds = GridBounds(0, 2, 0, 2, 0, 1),
            cubes = listOf(
                CubeEntity("c1", GridPosition(0, 0, 0), CubeDirection.POS_Y, 0),
                CubeEntity("c2", GridPosition(0, 1, 0), CubeDirection.POS_X, 1),
                CubeEntity("c3", GridPosition(0, 2, 0), CubeDirection.POS_Z, 2),
                CubeEntity("c4", GridPosition(2, 0, 0), CubeDirection.POS_Z, 3),
                CubeEntity("c5", GridPosition(2, 1, 0), CubeDirection.NEG_Y, 4),
                CubeEntity("c6", GridPosition(2, 2, 0), CubeDirection.NEG_Z, 5),
                CubeEntity("c7", GridPosition(1, 1, 0), CubeDirection.POS_Z, 0)
            ),
            parMoves = 7,
            world = WorldTier.WORLD_1
        ),
        LevelDefinition(
            id = 10,
            title = "Beginner Gate",
            difficulty = LevelDifficulty.TUTORIAL,
            bounds = GridBounds(0, 1, 0, 1, 0, 1),
            cubes = listOf(
                CubeEntity("c1", GridPosition(0, 0, 0), CubeDirection.POS_X, 0),
                CubeEntity("c2", GridPosition(1, 0, 0), CubeDirection.POS_Z, 1),
                CubeEntity("c3", GridPosition(1, 0, 1), CubeDirection.POS_Y, 2),
                CubeEntity("c4", GridPosition(1, 1, 1), CubeDirection.NEG_X, 3),
                CubeEntity("c5", GridPosition(0, 1, 1), CubeDirection.NEG_Z, 4),
                CubeEntity("c6", GridPosition(0, 1, 0), CubeDirection.POS_Y, 5),
                CubeEntity("c7", GridPosition(0, 0, 1), CubeDirection.POS_X, 0),
                CubeEntity("c8", GridPosition(1, 1, 0), CubeDirection.POS_Y, 1)
            ),
            parMoves = 8,
            world = WorldTier.WORLD_1
        ),

        // World 2: Easy (Levels 11-20 curated)
        PuzzleGenerator.generate(
            GeneratorSpec(11, "Step One", WorldTier.WORLD_2, 3, 2, 2, 7, PuzzleShape.STAIRCASE, 2011L, 1)
        ),
        PuzzleGenerator.generate(
            GeneratorSpec(12, "Box Frame", WorldTier.WORLD_2, 2, 2, 2, 8, PuzzleShape.FULL_PRISM, 2012L, 2)
        ),
        PuzzleGenerator.generate(
            GeneratorSpec(13, "Small Arch", WorldTier.WORLD_2, 3, 2, 2, 8, PuzzleShape.BRIDGE_ARCH, 2013L, 2)
        ),
        PuzzleGenerator.generate(
            GeneratorSpec(14, "Crossroads", WorldTier.WORLD_2, 3, 2, 3, 9, PuzzleShape.CROSS_TOWER, 2014L, 2)
        ),
        PuzzleGenerator.generate(
            GeneratorSpec(15, "Twin Steps", WorldTier.WORLD_2, 3, 2, 2, 9, PuzzleShape.CONNECTED_CLUSTER, 2015L, 2)
        ),
        PuzzleGenerator.generate(
            GeneratorSpec(16, "Deck Stack", WorldTier.WORLD_2, 3, 2, 2, 10, PuzzleShape.FULL_PRISM, 2016L, 2)
        ),
        PuzzleGenerator.generate(
            GeneratorSpec(17, "Hollow Ring", WorldTier.WORLD_2, 3, 2, 3, 10, PuzzleShape.HOLLOW_SHELL, 2017L, 2)
        ),
        PuzzleGenerator.generate(
            GeneratorSpec(18, "Corner Rise", WorldTier.WORLD_2, 3, 3, 2, 10, PuzzleShape.STAIRCASE, 2018L, 2)
        ),
        PuzzleGenerator.generate(
            GeneratorSpec(19, "Cross Hatch", WorldTier.WORLD_2, 3, 2, 3, 11, PuzzleShape.CROSS_TOWER, 2019L, 2)
        ),
        PuzzleGenerator.generate(
            GeneratorSpec(20, "Easy Summit", WorldTier.WORLD_2, 3, 2, 2, 12, PuzzleShape.FULL_PRISM, 2020L, 3)
        )
    )
}
