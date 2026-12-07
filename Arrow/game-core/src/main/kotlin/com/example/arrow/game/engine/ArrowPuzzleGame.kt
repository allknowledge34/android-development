package com.example.arrow.game.engine

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.InputMultiplexer
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelBatch
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight
import com.badlogic.gdx.graphics.g3d.environment.DirectionalShadowLight
import com.badlogic.gdx.graphics.g3d.utils.DepthShaderProvider
import com.badlogic.gdx.input.GestureDetector
import com.badlogic.gdx.math.Intersector
import com.badlogic.gdx.math.Vector3
import com.example.arrow.game.puzzle.LevelManager
import com.example.arrow.game.puzzle.MoveOutcome
import com.example.arrow.game.puzzle.MoveValidationResult
import com.example.arrow.game.puzzle.MoveValidator
import com.example.arrow.game.puzzle.PuzzleSolver
import com.example.arrow.game.puzzle.PuzzleState
import com.example.arrow.game.puzzle.UndoOutcome
import kotlin.math.max

class ArrowPuzzleGame(
    initialConfig: GameConfig,
    private val callbacks: GameSessionCallbacks
) : ApplicationAdapter() {

    private var config: GameConfig = initialConfig
    private val levelManager = LevelManager()
    private lateinit var puzzleState: PuzzleState

    private lateinit var cameraController: CameraController
    private lateinit var cubeEnvironment: Environment
    private lateinit var groundEnvironment: Environment
    private lateinit var modelBatch: ModelBatch
    private var shadowLight: DirectionalShadowLight? = null
    private var shadowBatch: ModelBatch? = null

    private lateinit var textures: ArrowTextureSet
    private lateinit var cubeModel: Model
    private lateinit var groundModel: Model
    private lateinit var groundInstance: ModelInstance
    private lateinit var audioManager: GameAudioManager

    private val cubeVisuals = LinkedHashMap<String, CubeVisualState>()
    private val puzzleCenter = Vector3()
    private var selectedCubeId: String? = null
    private var hintedCubeId: String? = null
    private var completionDispatched = false
    private var gameplayPaused = false
    private val gridSpacing = 1.05f

    private var pendingLevelId: Int? = null
    private var pendingReset = false
    private var pendingResetCamera = false
    private var pendingUndo = false
    private var pendingHint = false
    private var pendingPaused: Boolean? = null
    private var lastPinchDistance = 0f

    override fun create() {
        cameraController = CameraController(
            viewportWidth = Gdx.graphics.width.toFloat().coerceAtLeast(1f),
            viewportHeight = Gdx.graphics.height.toFloat().coerceAtLeast(1f)
        )

        audioManager = GameAudioManager(
            soundEnabled = config.soundEnabled,
            musicEnabled = config.musicEnabled
        )
        audioManager.initializeIfAssetsPresent()

        textures = ArrowTextureFactory.create(config.isDarkTheme)
        cubeModel = CubeMeshFactory.createArrowCubeModel(textures)
        groundModel = CubeMeshFactory.createGroundPlaneModel(textures)
        groundInstance = ModelInstance(groundModel)

        setupLighting()
        modelBatch = ModelBatch()
        loadLevelInternal(config.levelId)
        setupInput()
    }

    private fun setupLighting() {
        val ambientR = if (config.isDarkTheme) 0.36f else 0.40f
        val ambientG = if (config.isDarkTheme) 0.38f else 0.42f
        val ambientB = if (config.isDarkTheme) 0.44f else 0.46f

        cubeEnvironment = Environment().apply {
            set(ColorAttribute(ColorAttribute.AmbientLight, ambientR, ambientG, ambientB, 1f))
            add(DirectionalLight().set(0.76f, 0.75f, 0.72f, -0.55f, -0.82f, -0.45f))
            add(DirectionalLight().set(0.24f, 0.28f, 0.36f, 0.5f, -0.3f, 0.6f))
        }

        groundEnvironment = Environment().apply {
            set(ColorAttribute(ColorAttribute.AmbientLight, ambientR, ambientG, ambientB, 1f))
            add(DirectionalLight().set(0.20f, 0.24f, 0.30f, 0.5f, -0.3f, 0.6f))
        }

        if (config.graphicsQuality != GraphicsQuality.LOW) {
            val shadowRes = if (config.graphicsQuality == GraphicsQuality.HIGH) 1024 else 512
            val sLight = DirectionalShadowLight(shadowRes, shadowRes, 10f, 10f, 1.0f, 22f)
            sLight.set(0.72f, 0.72f, 0.70f, -0.55f, -0.82f, -0.45f)
            groundEnvironment.add(sLight)
            groundEnvironment.shadowMap = sLight
            shadowLight = sLight
            shadowBatch = ModelBatch(DepthShaderProvider())
        } else {
            groundEnvironment.add(
                DirectionalLight().set(0.72f, 0.72f, 0.70f, -0.55f, -0.82f, -0.45f)
            )
        }
    }

    private fun setupInput() {
        val gestureDetector = GestureDetector(object : GestureDetector.GestureAdapter() {
            override fun tap(x: Float, y: Float, count: Int, button: Int): Boolean {
                lastPinchDistance = 0f
                if (!gameplayPaused) {
                    handleTap(x, y)
                }
                return true
            }

            override fun pan(x: Float, y: Float, deltaX: Float, deltaY: Float): Boolean {
                lastPinchDistance = 0f
                if (!gameplayPaused) {
                    cameraController.orbit(deltaX, deltaY)
                }
                return true
            }

            override fun zoom(initialDistance: Float, distance: Float): Boolean {
                if (gameplayPaused) return true
                if (lastPinchDistance <= 0f) {
                    lastPinchDistance = initialDistance
                }
                if (lastPinchDistance > 0f) {
                    cameraController.zoom(distance / lastPinchDistance)
                }
                lastPinchDistance = distance
                return true
            }

            override fun pinchStop() {
                lastPinchDistance = 0f
            }
        })

        val scrollAdapter = object : InputAdapter() {
            override fun scrolled(amountX: Float, amountY: Float): Boolean {
                if (!gameplayPaused) {
                    cameraController.zoom(if (amountY > 0f) 0.92f else 1.08f)
                }
                return true
            }
        }

        Gdx.input.inputProcessor = InputMultiplexer(gestureDetector, scrollAdapter)
    }

    private fun loadLevelInternal(levelId: Int) {
        puzzleState = levelManager.createInitialState(levelId)
        cubeVisuals.clear()
        selectedCubeId = null
        hintedCubeId = null
        completionDispatched = false

        val bounds = puzzleState.level.bounds
        val cubes = puzzleState.grid.activeCubes()
        val delayStep = if (cubes.size > 20) 0.008f else 0.018f
        cubes.forEachIndexed { index, cube ->
            val instance = ModelInstance(cubeModel)
            val color = CubeMeshFactory.colorForIndex(cube.colorIndex)
            val layerDelay = (cube.position.y - bounds.minY) * 0.04f
            val staggerDelay = (layerDelay + index * delayStep).coerceAtMost(0.45f)
            cubeVisuals[cube.id] = CubeVisualState(cube, instance, color, gridSpacing, staggerDelay)
        }

        val centerX = (bounds.minX + bounds.maxX) * 0.5f * gridSpacing
        val centerY = (bounds.minY + bounds.maxY) * 0.5f * gridSpacing
        val centerZ = (bounds.minZ + bounds.maxZ) * 0.5f * gridSpacing

        val spanX = (bounds.maxX - bounds.minX + 1)
        val spanY = (bounds.maxY - bounds.minY + 1)
        val spanZ = (bounds.maxZ - bounds.minZ + 1)
        val maxSpan = max(spanX, max(spanY, spanZ)).toFloat()
        val idealDistance = if (cubes.size == 1) 4.2f else 3.8f + maxSpan * 1.55f

        val groundY = bounds.minY * gridSpacing - CubeMeshFactory.CUBE_SIZE * 0.5f - 0.04f
        groundInstance.transform.idt().translate(centerX, groundY, centerZ)

        puzzleCenter.set(centerX, centerY, centerZ)
        cameraController.setTargetAndDistance(puzzleCenter, idealDistance, animate = false)
        callbacks.onLevelLoaded(
            levelId = puzzleState.level.id,
            worldTitle = "World ${puzzleState.level.world.worldNumber}: ${puzzleState.level.world.title}",
            title = puzzleState.level.title,
            totalCubes = puzzleState.totalCubes,
            parMoves = puzzleState.level.parMoves
        )
        callbacks.onCubeSelected(null, null, false)
    }

    private fun handleTap(screenX: Float, screenY: Float) {
        if (completionDispatched || gameplayPaused) return

        val ray = cameraController.getPickRay(screenX, screenY)
        val hitPoint = Vector3()
        var closestVisual: CubeVisualState? = null
        var closestDistanceSq = Float.MAX_VALUE

        for (visual in cubeVisuals.values) {
            if (visual.isExiting || visual.isFinished) continue
            if (Intersector.intersectRayBounds(ray, visual.boundingBox, hitPoint)) {
                val distSq = hitPoint.dst2(cameraController.camera.position)
                if (distSq < closestDistanceSq) {
                    closestDistanceSq = distSq
                    closestVisual = visual
                }
            }
        }

        val picked = closestVisual
        if (picked == null) {
            setSelectedCube(null)
            callbacks.onCubeSelected(null, null, false)
            return
        }

        clearHintHighlight()
        setSelectedCube(picked.entity.id)
        val previewValidation = MoveValidator.validateExit(puzzleState.grid, picked.entity.id)
        callbacks.onCubeSelected(
            cubeId = picked.entity.id,
            directionLabel = picked.entity.direction.label,
            canExit = previewValidation is MoveValidationResult.Clear
        )

        when (val outcome = levelManager.applyMove(puzzleState, picked.entity.id)) {
            is MoveOutcome.Success -> {
                puzzleState = outcome.state
                picked.startExit(outcome.exitSteps)
                audioManager.playSlide()
                callbacks.onMoveMade(
                    movesCount = puzzleState.movesCount,
                    remainingCubes = puzzleState.remainingCubes,
                    canUndo = puzzleState.canUndo
                )
            }
            is MoveOutcome.Blocked -> {
                puzzleState = outcome.state
                picked.startBlockedShake()
                audioManager.playBlocked()
                callbacks.onMoveBlocked(outcome.cube.id, outcome.blockingCube.id)
            }
            MoveOutcome.Invalid -> Unit
        }
    }

    private fun setSelectedCube(cubeId: String?) {
        selectedCubeId?.let { prev -> cubeVisuals[prev]?.setSelected(false) }
        selectedCubeId = cubeId
        cubeId?.let { next -> cubeVisuals[next]?.setSelected(true) }
        if (cubeId != null) {
            audioManager.playSelect()
        }
    }

    private fun clearHintHighlight() {
        hintedCubeId?.let { prev -> cubeVisuals[prev]?.setHinted(false) }
        hintedCubeId = null
    }

    override fun render() {
        processPendingCommands()

        val delta = Gdx.graphics.deltaTime.coerceAtMost(0.05f)
        if (!gameplayPaused) {
            cameraController.update(delta)
            for (visual in cubeVisuals.values) {
                visual.update(delta)
            }
        }

        if (!completionDispatched && puzzleState.isSolved) {
            val allExited = cubeVisuals.values.all { it.isFinished }
            if (allExited) {
                completionDispatched = true
                audioManager.playComplete()
                callbacks.onLevelCompleted(
                    levelId = puzzleState.level.id,
                    movesCount = puzzleState.movesCount,
                    parMoves = puzzleState.level.parMoves,
                    blockedAttempts = puzzleState.blockedAttempts,
                    hintsUsed = puzzleState.hintsUsed,
                    undosUsed = puzzleState.undosUsed
                )
            }
        }

        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL)
        Gdx.gl.glViewport(0, 0, Gdx.graphics.width, Gdx.graphics.height)
        if (config.isDarkTheme) {
            Gdx.gl.glClearColor(0.07f, 0.09f, 0.13f, 1f)
        } else {
            Gdx.gl.glClearColor(0.93f, 0.95f, 0.98f, 1f)
        }
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)

        val sLight = shadowLight
        val sBatch = shadowBatch
        if (sLight != null && sBatch != null) {
            sLight.begin(puzzleCenter, Vector3.Zero)
            sBatch.begin(sLight.camera)
            for (visual in cubeVisuals.values) {
                if (!visual.isFinished) {
                    sBatch.render(visual.instance)
                }
            }
            sBatch.end()
            sLight.end()
        }

        modelBatch.begin(cameraController.camera)
        modelBatch.render(groundInstance, groundEnvironment)
        for (visual in cubeVisuals.values) {
            if (!visual.isFinished) {
                modelBatch.render(visual.instance, cubeEnvironment)
            }
        }
        modelBatch.end()
    }

    private fun processPendingCommands() {
        val pausedRequest = pendingPaused
        if (pausedRequest != null) {
            pendingPaused = null
            gameplayPaused = pausedRequest
            if (pausedRequest) audioManager.pause() else audioManager.resume()
        }

        val nextLevel = pendingLevelId
        if (nextLevel != null) {
            pendingLevelId = null
            pendingReset = false
            pendingUndo = false
            pendingHint = false
            loadLevelInternal(nextLevel)
        } else if (pendingReset) {
            pendingReset = false
            pendingUndo = false
            pendingHint = false
            loadLevelInternal(puzzleState.level.id)
        }

        if (pendingUndo) {
            pendingUndo = false
            if (!completionDispatched && !gameplayPaused) {
                when (val outcome = levelManager.undo(puzzleState)) {
                    is UndoOutcome.Restored -> {
                        puzzleState = outcome.state
                        clearHintHighlight()
                        setSelectedCube(null)
                        cubeVisuals[outcome.restoredCubeId]?.startRestore()
                        audioManager.playSelect()
                        callbacks.onUndoPerformed(
                            movesCount = puzzleState.movesCount,
                            remainingCubes = puzzleState.remainingCubes,
                            canUndo = puzzleState.canUndo
                        )
                    }
                    UndoOutcome.Empty -> Unit
                }
            }
        }

        if (pendingHint) {
            pendingHint = false
            if (!completionDispatched && !gameplayPaused) {
                val hintId = PuzzleSolver.findNextHint(puzzleState)
                if (hintId != null) {
                    puzzleState = levelManager.markHintUsed(puzzleState)
                    clearHintHighlight()
                    setSelectedCube(null)
                    hintedCubeId = hintId
                    val visual = cubeVisuals[hintId]
                    visual?.setHinted(true)
                    audioManager.playSelect()
                    val dirLabel = visual?.entity?.direction?.label ?: ""
                    callbacks.onHintShown(hintId, dirLabel)
                }
            }
        }

        if (pendingResetCamera) {
            pendingResetCamera = false
            cameraController.resetToIsometric()
        }
    }

    fun requestLoadLevel(levelId: Int) {
        pendingLevelId = levelId
    }

    fun requestResetLevel() {
        pendingReset = true
    }

    fun requestResetCamera() {
        pendingResetCamera = true
    }

    fun requestUndo() {
        pendingUndo = true
    }

    fun requestHint() {
        pendingHint = true
    }

    fun requestSetPaused(paused: Boolean) {
        pendingPaused = paused
    }

    fun updateAudioPreferences(soundEnabled: Boolean, musicEnabled: Boolean) {
        config = config.copy(soundEnabled = soundEnabled, musicEnabled = musicEnabled)
        if (::audioManager.isInitialized) {
            audioManager.updatePreferences(soundEnabled, musicEnabled)
        }
    }

    override fun resize(width: Int, height: Int) {
        cameraController.resize(width.toFloat(), height.toFloat())
    }

    override fun pause() {
        if (::audioManager.isInitialized) {
            audioManager.pause()
        }
    }

    override fun resume() {
        if (!gameplayPaused && ::audioManager.isInitialized) {
            audioManager.resume()
        }
    }

    override fun dispose() {
        modelBatch.dispose()
        shadowBatch?.dispose()
        shadowLight?.dispose()
        cubeModel.dispose()
        groundModel.dispose()
        textures.dispose()
        audioManager.dispose()
    }
}
