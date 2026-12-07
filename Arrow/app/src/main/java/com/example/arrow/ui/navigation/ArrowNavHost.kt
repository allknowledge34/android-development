package com.example.arrow.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.arrow.data.local.GameStatisticsEntity
import com.example.arrow.data.local.LevelProgressEntity
import com.example.arrow.data.local.PlayerProgressEntity
import com.example.arrow.data.preferences.ThemePreference
import com.example.arrow.data.preferences.UserSettings
import com.example.arrow.game.engine.GraphicsQuality
import com.example.arrow.game.puzzle.LevelDefinition
import com.example.arrow.game.puzzle.LevelManager
import com.example.arrow.ui.screens.LevelCompleteScreen
import com.example.arrow.ui.screens.LevelSelectionScreen
import com.example.arrow.ui.screens.MainMenuScreen
import com.example.arrow.ui.screens.SettingsScreen
import com.example.arrow.ui.screens.SplashScreen

object ArrowRoutes {
    const val SPLASH = "splash"
    const val MAIN_MENU = "main_menu"
    const val LEVEL_SELECTION = "level_selection"
    const val SETTINGS = "settings"
    const val LEVEL_COMPLETE = "level_complete/{levelId}/{movesCount}/{parMoves}/{score}/{stars}"

    fun levelComplete(
        levelId: Int,
        movesCount: Int,
        parMoves: Int,
        score: Int,
        stars: Int
    ): String = "level_complete/$levelId/$movesCount/$parMoves/$score/$stars"
}

@Composable
fun ArrowNavHost(
    navController: NavHostController,
    levelManager: LevelManager,
    levels: List<LevelDefinition>,
    playerProgress: PlayerProgressEntity,
    levelProgressMap: Map<Int, LevelProgressEntity>,
    statistics: GameStatisticsEntity,
    settings: UserSettings,
    privacyOptionsRequired: Boolean,
    onLaunchGame: (Int) -> Unit,
    onThemeChanged: (ThemePreference) -> Unit,
    onSoundChanged: (Boolean) -> Unit,
    onMusicChanged: (Boolean) -> Unit,
    onVibrationChanged: (Boolean) -> Unit,
    onGraphicsQualityChanged: (GraphicsQuality) -> Unit,
    onOpenPrivacyOptions: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = ArrowRoutes.SPLASH
    ) {
        composable(ArrowRoutes.SPLASH) {
            SplashScreen(
                onFinished = {
                    navController.navigate(ArrowRoutes.MAIN_MENU) {
                        popUpTo(ArrowRoutes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(ArrowRoutes.MAIN_MENU) {
            MainMenuScreen(
                playerProgress = playerProgress,
                statistics = statistics,
                totalLevelsCount = levels.size,
                onPlayCurrentLevel = onLaunchGame,
                onOpenLevelSelection = { navController.navigate(ArrowRoutes.LEVEL_SELECTION) },
                onOpenSettings = { navController.navigate(ArrowRoutes.SETTINGS) }
            )
        }

        composable(ArrowRoutes.LEVEL_SELECTION) {
            LevelSelectionScreen(
                levels = levels,
                progressByLevelId = levelProgressMap,
                onSelectLevel = onLaunchGame,
                onBack = { navController.popBackStack() }
            )
        }

        composable(ArrowRoutes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                privacyOptionsRequired = privacyOptionsRequired,
                onThemeChanged = onThemeChanged,
                onSoundChanged = onSoundChanged,
                onMusicChanged = onMusicChanged,
                onVibrationChanged = onVibrationChanged,
                onGraphicsQualityChanged = onGraphicsQualityChanged,
                onOpenPrivacyOptions = onOpenPrivacyOptions,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = ArrowRoutes.LEVEL_COMPLETE,
            arguments = listOf(
                navArgument("levelId") { type = NavType.IntType },
                navArgument("movesCount") { type = NavType.IntType },
                navArgument("parMoves") { type = NavType.IntType },
                navArgument("score") { type = NavType.IntType },
                navArgument("stars") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val levelId = backStackEntry.arguments?.getInt("levelId") ?: 1
            val movesCount = backStackEntry.arguments?.getInt("movesCount") ?: 1
            val parMoves = backStackEntry.arguments?.getInt("parMoves") ?: 1
            val score = backStackEntry.arguments?.getInt("score") ?: 100
            val stars = backStackEntry.arguments?.getInt("stars") ?: 3
            val level = levelManager.getLevel(levelId)
            val nextLevelId = levelManager.nextLevelId(levelId)

            LevelCompleteScreen(
                levelId = levelId,
                worldTitle = "World ${level.world.worldNumber}: ${level.world.title}",
                levelTitle = level.title,
                movesCount = movesCount,
                parMoves = parMoves,
                score = score,
                stars = stars,
                nextLevelId = nextLevelId,
                onNextLevel = { nextId ->
                    navController.popBackStack()
                    onLaunchGame(nextId)
                },
                onReplayLevel = { id ->
                    navController.popBackStack()
                    onLaunchGame(id)
                },
                onBackToLevels = {
                    val poppedToSelection = navController.popBackStack(
                        ArrowRoutes.LEVEL_SELECTION,
                        inclusive = false
                    )
                    if (!poppedToSelection) {
                        navController.navigate(ArrowRoutes.LEVEL_SELECTION) {
                            popUpTo(ArrowRoutes.MAIN_MENU) { inclusive = false }
                        }
                    }
                }
            )
        }
    }
}
