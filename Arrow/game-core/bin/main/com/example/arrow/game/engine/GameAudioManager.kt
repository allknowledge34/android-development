package com.example.arrow.game.engine

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.Disposable

class GameAudioManager(
    private var soundEnabled: Boolean,
    private var musicEnabled: Boolean
) : Disposable {

    private var selectSound: Sound? = null
    private var slideSound: Sound? = null
    private var blockedSound: Sound? = null
    private var completeSound: Sound? = null
    private var backgroundMusic: Music? = null
    private var initialized = false

    fun initializeIfAssetsPresent() {
        if (initialized) return
        initialized = true
        selectSound = loadOptionalSound("audio/select.ogg")
        slideSound = loadOptionalSound("audio/slide.ogg")
        blockedSound = loadOptionalSound("audio/blocked.ogg")
        completeSound = loadOptionalSound("audio/complete.ogg")
        backgroundMusic = loadOptionalMusic("audio/ambient.ogg")?.apply {
            isLooping = true
            volume = 0.35f
            if (musicEnabled) play()
        }
    }

    fun updatePreferences(soundEnabled: Boolean, musicEnabled: Boolean) {
        this.soundEnabled = soundEnabled
        this.musicEnabled = musicEnabled
        val music = backgroundMusic ?: return
        if (musicEnabled) {
            if (!music.isPlaying) music.play()
        } else if (music.isPlaying) {
            music.pause()
        }
    }

    fun playSelect() {
        if (soundEnabled) selectSound?.play(0.6f)
    }

    fun playSlide() {
        if (soundEnabled) slideSound?.play(0.8f)
    }

    fun playBlocked() {
        if (soundEnabled) blockedSound?.play(0.75f)
    }

    fun playComplete() {
        if (soundEnabled) completeSound?.play(0.9f)
    }

    fun pause() {
        backgroundMusic?.let {
            if (it.isPlaying) it.pause()
        }
    }

    fun resume() {
        if (musicEnabled) {
            backgroundMusic?.let {
                if (!it.isPlaying) it.play()
            }
        }
    }

    override fun dispose() {
        selectSound?.dispose()
        slideSound?.dispose()
        blockedSound?.dispose()
        completeSound?.dispose()
        backgroundMusic?.dispose()
        selectSound = null
        slideSound = null
        blockedSound = null
        completeSound = null
        backgroundMusic = null
        initialized = false
    }

    private fun loadOptionalSound(path: String): Sound? {
        val handle = Gdx.files.internal(path)
        return if (handle.exists()) Gdx.audio.newSound(handle) else null
    }

    private fun loadOptionalMusic(path: String): Music? {
        val handle = Gdx.files.internal(path)
        return if (handle.exists()) Gdx.audio.newMusic(handle) else null
    }
}
