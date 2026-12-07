package com.example.arrow.game.puzzle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleEngineTest {

    @Test
    fun directionOppositeAndVectorsAreConsistent() {
        assertEquals(6, CubeDirection.entries.size)
        for (dir in CubeDirection.entries) {
            val opp = dir.opposite()
            assertEquals(0, dir.dx + opp.dx)
            assertEquals(0, dir.dy + opp.dy)
            assertEquals(0, dir.dz + opp.dz)
            assertEquals(dir.axis(), opp.axis())
            assertEquals(dir, opp.opposite())
        }
    }

    @Test
    fun allSixDirectionsExitAndBlockAccuratelyIn3DGrid() {
        val bounds = GridBounds(-1, 1, -1, 1, -1, 1)
        val center = CubeEntity("center", GridPosition(0, 0, 0), CubeDirection.POS_X)

        for (dir in CubeDirection.entries) {
            val testCube = center.copy(direction = dir)
            val blockerPos = GridPosition(0, 0, 0) + dir
            val blocker = CubeEntity("blocker", blockerPos, dir)

            val blockedGrid = PuzzleGrid.create(bounds, listOf(testCube, blocker))
            val blocked = MoveValidator.validateExit(blockedGrid, "center")
            assertTrue("Expected $dir to be blocked", blocked is MoveValidationResult.Blocked)
            assertEquals("blocker", (blocked as MoveValidationResult.Blocked).blockingCube.id)

            val clearGrid = blockedGrid.withCubeRemoved("blocker")
            val clear = MoveValidator.validateExit(clearGrid, "center")
            assertTrue("Expected $dir to be clear", clear is MoveValidationResult.Clear)
        }
    }

    @Test
    fun gridPositionStepAppliesDirectionVector() {
        val origin = GridPosition(1, 2, 3)
        assertEquals(GridPosition(2, 2, 3), origin + CubeDirection.POS_X)
        assertEquals(GridPosition(0, 2, 3), origin + CubeDirection.NEG_X)
        assertEquals(GridPosition(1, 5, 3), origin.step(CubeDirection.POS_Y, 3))
        assertEquals(GridPosition(1, 2, 1), origin.step(CubeDirection.NEG_Z, 2))
        assertEquals(3, origin.manhattanDistance(GridPosition(2, 3, 4)))
    }

    @Test
    fun solverDetectsUnsolvableDeadlockCycle() {
        val bounds = GridBounds(0, 1, 0, 0, 0, 0)
        val deadlockLevel = LevelDefinition(
            id = 999,
            title = "Deadlock",
            difficulty = LevelDifficulty.EASY,
            bounds = bounds,
            cubes = listOf(
                CubeEntity("a", GridPosition(0, 0, 0), CubeDirection.POS_X),
                CubeEntity("b", GridPosition(1, 0, 0), CubeDirection.NEG_X)
            ),
            parMoves = 2
        )

        assertFalse(PuzzleSolver.isSolvable(deadlockLevel))
        assertNull(PuzzleSolver.findSolution(deadlockLevel))
        assertTrue(PuzzleSolver.hasDeadlock(PuzzleGrid.create(bounds, deadlockLevel.cubes)))
    }

    @Test
    fun undoAndRestartRestoreExactValidPuzzleState() {
        val manager = LevelManager()
        val initial = manager.createInitialState(4)
        assertFalse(initial.canUndo)
        assertEquals(UndoOutcome.Empty, manager.undo(initial))

        val hintId = PuzzleSolver.findNextHint(initial)
        assertNotNull(hintId)

        val moveOutcome = manager.applyMove(initial, hintId!!)
        assertTrue(moveOutcome is MoveOutcome.Success)
        val afterMove = (moveOutcome as MoveOutcome.Success).state
        assertTrue(afterMove.canUndo)
        assertEquals(1, afterMove.movesCount)
        assertEquals(initial.totalCubes - 1, afterMove.remainingCubes)
        assertNull(afterMove.grid.cubeAt(afterMove.grid.cubeById(hintId)!!.position))

        val undoOutcome = manager.undo(afterMove)
        assertTrue(undoOutcome is UndoOutcome.Restored)
        val afterUndo = (undoOutcome as UndoOutcome.Restored).state
        assertEquals(hintId, undoOutcome.restoredCubeId)
        assertFalse(afterUndo.canUndo)
        assertEquals(0, afterUndo.movesCount)
        assertEquals(initial.totalCubes, afterUndo.remainingCubes)
        assertEquals(1, afterUndo.undosUsed)
        assertNotNull(afterUndo.grid.cubeAt(afterUndo.grid.cubeById(hintId)!!.position))

        val restarted = manager.createInitialState(4)
        assertEquals(initial.totalCubes, restarted.remainingCubes)
        assertEquals(0, restarted.movesCount)
        assertEquals(0, restarted.undosUsed)
    }

    @Test
    fun hintAlwaysReturnsImmediatelyRemovableCube() {
        val manager = LevelManager()
        var state = manager.createInitialState(10)
        while (!state.isSolved) {
            val hint = PuzzleSolver.findNextHint(state)
            assertNotNull("Expected valid hint before solved", hint)
            val marked = manager.markHintUsed(state)
            assertEquals(state.hintsUsed + 1, marked.hintsUsed)
            val outcome = manager.applyMove(marked, hint!!)
            assertTrue(outcome is MoveOutcome.Success)
            state = (outcome as MoveOutcome.Success).state
        }
        assertTrue(state.isSolved)
        assertNull(PuzzleSolver.findNextHint(state))
    }

    @Test
    fun proceduralGeneratorIsDeterministicAndSupportsAllShapes() {
        for ((idx, shape) in PuzzleShape.entries.withIndex()) {
            val spec = GeneratorSpec(
                levelId = 500 + idx,
                title = "Gen $shape",
                world = WorldTier.WORLD_3,
                width = 3,
                height = 3,
                depth = 3,
                targetCubes = 16,
                shape = shape,
                seed = 9001L + idx
            )
            val first = PuzzleGenerator.generate(spec)
            val second = PuzzleGenerator.generate(spec)
            assertEquals(first.cubes, second.cubes)
            val solution = PuzzleSolver.findSolution(first)
            assertNotNull("Shape $shape should produce solvable level", solution)
            assertTrue(PuzzleSolver.verifySolution(first, solution!!))
        }
    }

    @Test
    fun catalogContains100UniqueSolvableLevelsAcrossSevenWorlds() {
        val manager = LevelManager()
        val levels = manager.getLevels()
        assertEquals(100, levels.size)

        val worldsPresent = levels.map { it.world }.toSet()
        assertEquals(WorldTier.entries.toSet(), worldsPresent)

        val signatures = HashSet<String>(128)
        for (i in levels.indices) {
            val level = levels[i]
            assertEquals(i + 1, level.id)
            assertTrue(
                "Duplicate canonical arrangement at level ${level.id}",
                signatures.add(PuzzleSolver.canonicalSignature(level))
            )

            val solution = PuzzleSolver.findSolution(level)
            assertNotNull("Expected valid solution for level ${level.id}", solution)
            assertTrue(
                "Solution failed verification for level ${level.id}",
                PuzzleSolver.verifySolution(level, solution!!)
            )

            val expectedNext = if (level.id < 100) level.id + 1 else null
            assertEquals(expectedNext, manager.nextLevelId(level.id))
        }
    }

    @Test
    fun scoreCalculatorAwardsThreeTwoAndOneStarsAppropriately() {
        val perfect = ScoreCalculator.calculate(
            totalCubes = 10,
            blockedAttempts = 0,
            hintsUsed = 0,
            undosUsed = 0,
            elapsedSeconds = 12L
        )
        assertEquals(3, perfect.stars)
        assertTrue(perfect.score > 1200)

        val moderate = ScoreCalculator.calculate(
            totalCubes = 10,
            blockedAttempts = 2,
            hintsUsed = 0,
            undosUsed = 0,
            elapsedSeconds = 40L
        )
        assertEquals(2, moderate.stars)
        assertTrue(perfect.score > moderate.score)

        val heavyPenalty = ScoreCalculator.calculate(
            totalCubes = 10,
            blockedAttempts = 6,
            hintsUsed = 3,
            undosUsed = 2,
            elapsedSeconds = 150L
        )
        assertEquals(1, heavyPenalty.stars)
        assertTrue(heavyPenalty.score >= 1200)
    }
}
