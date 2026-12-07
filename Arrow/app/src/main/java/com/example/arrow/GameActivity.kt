package com.example.arrow

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.example.arrow.data.preferences.UserSettings
import com.example.arrow.game.engine.ArrowPuzzleGame
import com.example.arrow.game.engine.GameConfig
import com.example.arrow.game.engine.GameSessionCallbacks
import com.example.arrow.game.engine.GraphicsQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameActivity : AndroidApplication(), GameSessionCallbacks {

    private lateinit var game: ArrowPuzzleGame
    private lateinit var worldText: TextView
    private lateinit var titleText: TextView
    private lateinit var movesText: TextView
    private lateinit var statusText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var undoButton: Button
    private lateinit var pauseOverlay: FrameLayout
    private lateinit var pauseSubtitleText: TextView

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var vibrationEnabled: Boolean = true
    private var totalCubes: Int = 1
    private var isPausedOverlayVisible: Boolean = false
    private var activePlayAccumulatedMs: Long = 0L
    private var activeSegmentStartMs: Long = 0L
    private var backCallback: OnBackInvokedCallback? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val levelId = intent.getIntExtra(EXTRA_LEVEL_ID, 1)
        val isDarkTheme = intent.getBooleanExtra(EXTRA_DARK_THEME, true)
        val soundEnabled = intent.getBooleanExtra(EXTRA_SOUND_ENABLED, true)
        val musicEnabled = intent.getBooleanExtra(EXTRA_MUSIC_ENABLED, true)
        vibrationEnabled = intent.getBooleanExtra(EXTRA_VIBRATION_ENABLED, true)
        val graphicsQuality = intent.getStringExtra(EXTRA_GRAPHICS_QUALITY)?.let { raw ->
            GraphicsQuality.entries.firstOrNull { it.name == raw }
        } ?: GraphicsQuality.HIGH

        activeSegmentStartMs = SystemClock.elapsedRealtime()

        val gdxConfig = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useGyroscope = false
            useImmersiveMode = false
            numSamples = 2
        }

        val gameConfig = GameConfig(
            levelId = levelId,
            isDarkTheme = isDarkTheme,
            soundEnabled = soundEnabled,
            musicEnabled = musicEnabled,
            vibrationEnabled = vibrationEnabled,
            graphicsQuality = graphicsQuality
        )

        game = ArrowPuzzleGame(gameConfig, this)
        val gameSurfaceView = initializeForView(game, gdxConfig)

        val rootLayout = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            addView(
                gameSurfaceView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }

        val hudOverlay = buildHudOverlay(isDarkTheme)
        rootLayout.addView(
            hudOverlay,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        pauseOverlay = buildPauseOverlay(isDarkTheme)
        pauseOverlay.visibility = View.GONE
        rootLayout.addView(
            pauseOverlay,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(rootLayout)
        configureSystemBars(rootLayout, hudOverlay, isDarkTheme)
        registerBackHandler()
    }

    private fun buildHudOverlay(isDarkTheme: Boolean): FrameLayout {
        val pillBgColor = if (isDarkTheme) Color.argb(216, 23, 30, 44) else Color.argb(230, 255, 255, 255)
        val textColor = if (isDarkTheme) Color.rgb(235, 240, 247) else Color.rgb(19, 25, 35)
        val subTextColor = if (isDarkTheme) Color.rgb(165, 180, 204) else Color.rgb(75, 86, 107)
        val accentColor = if (isDarkTheme) Color.rgb(86, 204, 242) else Color.rgb(11, 111, 164)
        val trackColor = if (isDarkTheme) Color.rgb(42, 52, 74) else Color.rgb(218, 226, 238)

        val hudRoot = FrameLayout(this)

        val topCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = createPillBackground(pillBgColor, dp(16).toFloat())
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val pauseButton = createHudButton("Pause", textColor, accentColor) {
            setPaused(true)
        }

        val infoColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(8), 0, dp(8), 0)
        }
        worldText = TextView(this).apply {
            setTextColor(accentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            text = "World 1"
        }
        titleText = TextView(this).apply {
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            text = "Level"
        }
        movesText = TextView(this).apply {
            setTextColor(subTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            text = "Moves: 0"
        }
        infoColumn.addView(worldText)
        infoColumn.addView(titleText)
        infoColumn.addView(movesText)

        val camButton = createHudButton("Cam", accentColor, accentColor) {
            game.requestResetCamera()
        }

        topBar.addView(pauseButton)
        topBar.addView(
            infoColumn,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        topBar.addView(camButton)

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressDrawable = LayerDrawable(
                arrayOf(
                    createPillBackground(trackColor, dp(4).toFloat()),
                    ClipDrawable(
                        createPillBackground(accentColor, dp(4).toFloat()),
                        Gravity.START,
                        ClipDrawable.HORIZONTAL
                    )
                )
            )
        }
        val progressParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(5)
        ).apply {
            topMargin = dp(6)
        }

        topCard.addView(topBar)
        topCard.addView(progressBar, progressParams)

        val topCardParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP
        ).apply {
            setMargins(dp(14), dp(10), dp(14), 0)
        }
        hudRoot.addView(topCard, topCardParams)

        val bottomContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        statusText = TextView(this).apply {
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(7), dp(14), dp(7))
            background = createPillBackground(pillBgColor, dp(16).toFloat())
            text = "Tap cube to exit · Drag to orbit · Pinch to zoom"
        }

        val controlsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = createPillBackground(pillBgColor, dp(20).toFloat())
        }

        undoButton = createHudButton("Undo", textColor, accentColor) {
            game.requestUndo()
        }
        updateUndoButtonState(enabled = false)

        val hintButton = createHudButton("Hint", accentColor, accentColor) {
            game.requestHint()
        }
        val restartButton = createHudButton("Restart", textColor, accentColor) {
            activePlayAccumulatedMs = 0L
            activeSegmentStartMs = SystemClock.elapsedRealtime()
            game.requestResetLevel()
        }

        controlsBar.addView(undoButton)
        controlsBar.addView(hintButton)
        controlsBar.addView(restartButton)

        bottomContainer.addView(
            statusText,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            }
        )
        bottomContainer.addView(
            controlsBar,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val bottomParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM
        ).apply {
            setMargins(dp(14), 0, dp(14), dp(16))
        }
        hudRoot.addView(bottomContainer, bottomParams)

        return hudRoot
    }

    private fun buildPauseOverlay(isDarkTheme: Boolean): FrameLayout {
        val cardBgColor = if (isDarkTheme) Color.rgb(23, 30, 44) else Color.rgb(255, 255, 255)
        val textColor = if (isDarkTheme) Color.rgb(235, 240, 247) else Color.rgb(19, 25, 35)
        val subTextColor = if (isDarkTheme) Color.rgb(165, 180, 204) else Color.rgb(75, 86, 107)
        val accentColor = if (isDarkTheme) Color.rgb(86, 204, 242) else Color.rgb(11, 111, 164)
        val onAccentColor = if (isDarkTheme) Color.rgb(0, 37, 51) else Color.WHITE
        val secondaryBtnBg = if (isDarkTheme) Color.rgb(35, 44, 63) else Color.rgb(228, 234, 243)

        val overlay = FrameLayout(this).apply {
            setBackgroundColor(Color.argb(165, 8, 11, 18))
            isClickable = true
            isFocusable = true
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(24), dp(24), dp(20))
            background = createPillBackground(cardBgColor, dp(22).toFloat())
        }

        val heading = TextView(this).apply {
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            text = "Game Paused"
        }
        pauseSubtitleText = TextView(this).apply {
            setTextColor(subTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, dp(4), 0, dp(18))
            text = ""
        }

        val resumeBtn = Button(this).apply {
            text = "Resume"
            isAllCaps = false
            setTextColor(onAccentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            background = createPillBackground(accentColor, dp(14).toFloat())
            setOnClickListener { setPaused(false) }
        }

        val restartBtn = Button(this).apply {
            text = "Restart Level"
            isAllCaps = false
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            background = createPillBackground(secondaryBtnBg, dp(14).toFloat())
            setOnClickListener {
                setPaused(false)
                activePlayAccumulatedMs = 0L
                activeSegmentStartMs = SystemClock.elapsedRealtime()
                game.requestResetLevel()
            }
        }

        val exitBtn = Button(this).apply {
            text = "Exit to Levels"
            isAllCaps = false
            setTextColor(subTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { handleExitRequested() }
        }

        val btnParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(48)
        ).apply {
            bottomMargin = dp(10)
        }

        card.addView(heading)
        card.addView(pauseSubtitleText)
        card.addView(resumeBtn, btnParams)
        card.addView(restartBtn, btnParams)
        card.addView(
            exitBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44))
        )

        overlay.addView(
            card,
            FrameLayout.LayoutParams(dp(290), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        )
        return overlay
    }

    private fun setPaused(paused: Boolean) {
        if (isPausedOverlayVisible == paused) return
        isPausedOverlayVisible = paused
        if (paused) {
            activePlayAccumulatedMs += (SystemClock.elapsedRealtime() - activeSegmentStartMs).coerceAtLeast(0L)
            pauseSubtitleText.text = titleText.text
            pauseOverlay.visibility = View.VISIBLE
        } else {
            activeSegmentStartMs = SystemClock.elapsedRealtime()
            pauseOverlay.visibility = View.GONE
        }
        game.requestSetPaused(paused)
    }

    private fun updateUndoButtonState(enabled: Boolean) {
        undoButton.isEnabled = enabled
        undoButton.alpha = if (enabled) 1f else 0.38f
    }

    private fun createHudButton(
        label: String,
        textColor: Int,
        rippleTint: Int,
        onClick: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setBackgroundColor(Color.TRANSPARENT)
            minWidth = dp(60)
            minimumWidth = dp(60)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            highlightColor = Color.argb(
                40,
                Color.red(rippleTint),
                Color.green(rippleTint),
                Color.blue(rippleTint)
            )
            setOnClickListener { onClick() }
        }
    }

    private fun createPillBackground(color: Int, cornerRadiusPx: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = cornerRadiusPx
        }
    }

    private fun configureSystemBars(rootView: View, hudOverlay: View, isDarkTheme: Boolean) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, rootView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.isAppearanceLightStatusBars = !isDarkTheme
        controller.isAppearanceLightNavigationBars = !isDarkTheme
        controller.hide(WindowInsetsCompat.Type.systemBars())

        ViewCompat.setOnApplyWindowInsetsListener(hudOverlay) { view, insets ->
            val safeInsets = insets.getInsets(
                WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.systemBars()
            )
            view.setPadding(
                safeInsets.left,
                safeInsets.top,
                safeInsets.right,
                safeInsets.bottom
            )
            insets
        }
    }

    private fun registerBackHandler() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val callback = OnBackInvokedCallback { handleBackNavigation() }
            backCallback = callback
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback
            )
        }
    }

    @Deprecated("Deprecated in Android API 33+")
    override fun onBackPressed() {
        handleBackNavigation()
    }

    private fun handleBackNavigation() {
        if (isPausedOverlayVisible) {
            handleExitRequested()
        } else {
            setPaused(true)
        }
    }

    private fun handleExitRequested() {
        setResult(RESULT_CANCELED)
        finish()
    }

    override fun onLevelLoaded(
        levelId: Int,
        worldTitle: String,
        title: String,
        totalCubes: Int,
        parMoves: Int
    ) {
        this.totalCubes = totalCubes
        runOnUiThread {
            worldText.text = worldTitle
            titleText.text = "Level $levelId · $title"
            movesText.text = "Moves: 0 · Left: $totalCubes/$totalCubes"
            progressBar.progress = 0
            updateUndoButtonState(false)
            statusText.text = "Tap cube to exit · Drag to orbit · Pinch to zoom"
        }
    }

    override fun onCubeSelected(cubeId: String?, directionLabel: String?, canExit: Boolean) {
        runOnUiThread {
            statusText.text = if (cubeId == null) {
                "Tap cube to exit · Drag to orbit · Pinch to zoom"
            } else {
                val state = if (canExit) "Path Clear" else "Path Blocked"
                "Selected $cubeId ($directionLabel) · $state"
            }
        }
    }

    override fun onMoveMade(movesCount: Int, remainingCubes: Int, canUndo: Boolean) {
        triggerHaptic(isError = false)
        runOnUiThread {
            movesText.text = "Moves: $movesCount · Left: $remainingCubes/$totalCubes"
            progressBar.progress = computeProgressPercent(remainingCubes)
            updateUndoButtonState(canUndo)
        }
    }

    override fun onUndoPerformed(movesCount: Int, remainingCubes: Int, canUndo: Boolean) {
        triggerHaptic(isError = false)
        runOnUiThread {
            movesText.text = "Moves: $movesCount · Left: $remainingCubes/$totalCubes"
            progressBar.progress = computeProgressPercent(remainingCubes)
            updateUndoButtonState(canUndo)
            statusText.text = "Undid last move"
        }
    }

    override fun onHintShown(cubeId: String, directionLabel: String) {
        triggerHaptic(isError = false)
        runOnUiThread {
            statusText.text = "Hint: tap highlighted cube $cubeId ($directionLabel)"
        }
    }

    override fun onMoveBlocked(cubeId: String, blockingCubeId: String) {
        triggerHaptic(isError = true)
        runOnUiThread {
            statusText.text = "Blocked by $blockingCubeId"
        }
    }

    override fun onLevelCompleted(
        levelId: Int,
        movesCount: Int,
        parMoves: Int,
        blockedAttempts: Int,
        hintsUsed: Int,
        undosUsed: Int
    ) {
        val segmentMs = if (isPausedOverlayVisible) {
            0L
        } else {
            (SystemClock.elapsedRealtime() - activeSegmentStartMs).coerceAtLeast(0L)
        }
        val elapsedSeconds = ((activePlayAccumulatedMs + segmentMs) / 1000L).coerceAtLeast(1L)
        val container = (application as ArrowApplication).container
        val nextLevelId = container.levelManager.nextLevelId(levelId)

        activityScope.launch {
            val summary = withContext(Dispatchers.IO + NonCancellable) {
                container.progressRepository.recordLevelCompletion(
                    levelId = levelId,
                    movesCount = movesCount,
                    totalCubes = totalCubes,
                    blockedAttempts = blockedAttempts,
                    hintsUsed = hintsUsed,
                    undosUsed = undosUsed,
                    nextLevelId = nextLevelId,
                    elapsedSeconds = elapsedSeconds
                )
            }
            val resultIntent = Intent().apply {
                putExtra(RESULT_LEVEL_ID, levelId)
                putExtra(RESULT_MOVES_COUNT, movesCount)
                putExtra(RESULT_PAR_MOVES, parMoves)
                putExtra(RESULT_SCORE, summary.score)
                putExtra(RESULT_STARS, summary.stars)
            }
            setResult(RESULT_OK, resultIntent)
            finish()
        }
    }

    private fun computeProgressPercent(remainingCubes: Int): Int {
        if (totalCubes <= 0) return 100
        return (((totalCubes - remainingCubes).toFloat() / totalCubes.toFloat()) * 100f)
            .toInt()
            .coerceIn(0, 100)
    }

    private fun triggerHaptic(isError: Boolean) {
        if (!vibrationEnabled) return
        val durationMs = if (isError) 45L else 20L
        val effect = VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(VibratorManager::class.java)
            vm?.defaultVibrator?.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(effect)
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
            backCallback = null
        }
        activityScope.cancel()
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()

    companion object {
        const val EXTRA_LEVEL_ID = "extra_level_id"
        const val EXTRA_DARK_THEME = "extra_dark_theme"
        const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
        const val EXTRA_MUSIC_ENABLED = "extra_music_enabled"
        const val EXTRA_VIBRATION_ENABLED = "extra_vibration_enabled"
        const val EXTRA_GRAPHICS_QUALITY = "extra_graphics_quality"

        const val RESULT_LEVEL_ID = "result_level_id"
        const val RESULT_MOVES_COUNT = "result_moves_count"
        const val RESULT_PAR_MOVES = "result_par_moves"
        const val RESULT_SCORE = "result_score"
        const val RESULT_STARS = "result_stars"

        fun createIntent(
            context: Context,
            levelId: Int,
            isDarkTheme: Boolean,
            settings: UserSettings
        ): Intent {
            return Intent(context, GameActivity::class.java).apply {
                putExtra(EXTRA_LEVEL_ID, levelId)
                putExtra(EXTRA_DARK_THEME, isDarkTheme)
                putExtra(EXTRA_SOUND_ENABLED, settings.soundEnabled)
                putExtra(EXTRA_MUSIC_ENABLED, settings.musicEnabled)
                putExtra(EXTRA_VIBRATION_ENABLED, settings.vibrationEnabled)
                putExtra(EXTRA_GRAPHICS_QUALITY, settings.graphicsQuality.name)
            }
        }
    }
}
