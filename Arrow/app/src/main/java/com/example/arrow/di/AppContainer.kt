package com.example.arrow.di

import android.content.Context
import com.example.arrow.data.local.ArrowDatabase
import com.example.arrow.data.local.ProgressRepository
import com.example.arrow.data.preferences.UserPreferencesRepository
import com.example.arrow.game.puzzle.LevelManager
import com.example.arrow.monetization.AdManager
import com.example.arrow.monetization.ConsentManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val levelManager: LevelManager = LevelManager()
    val database: ArrowDatabase = ArrowDatabase.create(appContext)
    val progressRepository: ProgressRepository = ProgressRepository(database)
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(appContext)
    val consentManager: ConsentManager = ConsentManager(appContext)
    val adManager: AdManager = AdManager(appContext, consentManager)
}
