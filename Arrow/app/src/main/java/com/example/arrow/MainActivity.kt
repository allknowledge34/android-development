package com.example.arrow

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.arrow.data.local.GameStatisticsEntity
import com.example.arrow.data.local.PlayerProgressEntity
import com.example.arrow.data.preferences.UserSettings
import com.example.arrow.ui.navigation.ArrowNavHost
import com.example.arrow.ui.navigation.ArrowRoutes
import com.example.arrow.ui.theme.ArrowTheme
import com.example.arrow.ui.theme.resolveIsDarkTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as ArrowApplication).container
        container.consentManager.gatherConsent(this) { permitted ->
            if (permitted) {
                container.adManager.initializeIfPermitted()
            }
        }

        setContent {
            val settings by container.preferencesRepository.settingsFlow
                .collectAsStateWithLifecycle(initialValue = UserSettings())
            val playerProgress by container.progressRepository.observePlayerProgress()
                .collectAsStateWithLifecycle(initialValue = PlayerProgressEntity())
            val levelProgressList by container.progressRepository.observeLevelProgress()
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val statistics by container.progressRepository.observeStatistics()
                .collectAsStateWithLifecycle(initialValue = GameStatisticsEntity())
            val privacyRequired by container.consentManager.privacyOptionsRequired
                .collectAsStateWithLifecycle(initialValue = false)

            val levelProgressMap = remember(levelProgressList) {
                levelProgressList.associateBy { it.levelId }
            }
            val levels = remember { container.levelManager.getLevels() }
            val isDarkTheme = resolveIsDarkTheme(settings.themePreference)
            LaunchedEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }
            val scope = rememberCoroutineScope()
            val navController = rememberNavController()

            val gameLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val data = result.data
                    val completedLevelId = data?.getIntExtra(GameActivity.RESULT_LEVEL_ID, 1) ?: 1
                    val movesCount = data?.getIntExtra(GameActivity.RESULT_MOVES_COUNT, 1) ?: 1
                    val parMoves = data?.getIntExtra(GameActivity.RESULT_PAR_MOVES, 1) ?: 1
                    val score = data?.getIntExtra(GameActivity.RESULT_SCORE, 100) ?: 100
                    val stars = data?.getIntExtra(GameActivity.RESULT_STARS, 3) ?: 3
                    navController.navigate(
                        ArrowRoutes.levelComplete(
                            levelId = completedLevelId,
                            movesCount = movesCount,
                            parMoves = parMoves,
                            score = score,
                            stars = stars
                        )
                    )
                }
            }

            ArrowTheme(darkTheme = isDarkTheme) {
                ArrowNavHost(
                    navController = navController,
                    levelManager = container.levelManager,
                    levels = levels,
                    playerProgress = playerProgress,
                    levelProgressMap = levelProgressMap,
                    statistics = statistics,
                    settings = settings,
                    privacyOptionsRequired = privacyRequired,
                    onLaunchGame = { levelId ->
                        val intent = GameActivity.createIntent(
                            context = this@MainActivity,
                            levelId = levelId,
                            isDarkTheme = isDarkTheme,
                            settings = settings
                        )
                        gameLauncher.launch(intent)
                    },
                    onThemeChanged = { pref ->
                        scope.launch { container.preferencesRepository.setThemePreference(pref) }
                    },
                    onSoundChanged = { enabled ->
                        scope.launch { container.preferencesRepository.setSoundEnabled(enabled) }
                    },
                    onMusicChanged = { enabled ->
                        scope.launch { container.preferencesRepository.setMusicEnabled(enabled) }
                    },
                    onVibrationChanged = { enabled ->
                        scope.launch { container.preferencesRepository.setVibrationEnabled(enabled) }
                    },
                    onGraphicsQualityChanged = { quality ->
                        scope.launch { container.preferencesRepository.setGraphicsQuality(quality) }
                    },
                    onOpenPrivacyOptions = {
                        container.consentManager.showPrivacyOptionsForm(this@MainActivity)
                    }
                )
            }
        }
    }
}
