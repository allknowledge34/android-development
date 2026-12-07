package com.example.arrow.game.engine

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.math.collision.BoundingBox
import com.example.arrow.game.puzzle.CubeEntity
import kotlin.math.sin

class CubeVisualState(
    val entity: CubeEntity,
    val instance: ModelInstance,
    val baseColor: Color,
    val gridSpacing: Float = 1.05f,
    entranceDelaySeconds: Float = 0f
) {
    val restPosition = Vector3(
        entity.position.x * gridSpacing,
        entity.position.y * gridSpacing,
        entity.position.z * gridSpacing
    )
    val worldPosition = Vector3(restPosition)
    val boundingBox = BoundingBox()

    var isSelected: Boolean = false
        private set

    var isHinted: Boolean = false
        private set

    var isExiting: Boolean = false
        private set

    var isFinished: Boolean = false
        private set

    private var entranceDelay = entranceDelaySeconds.coerceAtLeast(0f)
    private var entranceElapsed = 0f
    private val entranceDuration = 0.28f
    private var isEntering = true

    private var exitElapsed = 0f
    private val exitDuration = 0.42f
    private var exitDistance = 4.5f

    private var shakeElapsed = 0f
    private val shakeDuration = 0.28f

    private var hintPulseTime = 0f

    init {
        if (entranceDelay > 0f) {
            syncTransform(scale = 0.001f)
        } else {
            syncTransform(scale = 0.05f)
        }
        updateColor()
    }

    fun setSelected(selected: Boolean) {
        if (isSelected == selected) return
        isSelected = selected
        updateColor()
    }

    fun setHinted(hinted: Boolean) {
        if (isHinted == hinted) return
        isHinted = hinted
        hintPulseTime = 0f
        updateColor()
    }

    fun startExit(exitSteps: Int) {
        if (isExiting || isFinished) return
        isEntering = false
        isExiting = true
        isHinted = false
        exitElapsed = 0f
        exitDistance = (exitSteps + 2.8f) * gridSpacing
    }

    fun startRestore() {
        isExiting = false
        isFinished = false
        isHinted = false
        isSelected = false
        isEntering = true
        entranceDelay = 0f
        entranceElapsed = 0f
        worldPosition.set(restPosition)
        updateColor()
    }

    fun startBlockedShake() {
        if (isExiting || isFinished) return
        shakeElapsed = shakeDuration
    }

    fun update(delta: Float) {
        if (isFinished) return

        var scale = 1f
        if (isEntering) {
            if (entranceDelay > 0f) {
                entranceDelay = (entranceDelay - delta).coerceAtLeast(0f)
                syncTransform(0.001f)
                return
            }
            entranceElapsed += delta
            val progress = (entranceElapsed / entranceDuration).coerceIn(0f, 1f)
            val eased = Interpolation.swingOut.apply(progress)
            scale = eased.coerceAtLeast(0.05f)
            val dropOffset = (1f - Interpolation.pow2Out.apply(progress)) * 0.35f
            worldPosition.set(restPosition.x, restPosition.y + dropOffset, restPosition.z)
            if (progress >= 1f) {
                isEntering = false
                worldPosition.set(restPosition)
                scale = 1f
            }
        } else if (isExiting) {
            exitElapsed += delta
            val progress = (exitElapsed / exitDuration).coerceIn(0f, 1f)
            val eased = Interpolation.pow2In.apply(progress)
            val dir = entity.direction
            worldPosition.set(
                restPosition.x + dir.dx * exitDistance * eased,
                restPosition.y + dir.dy * exitDistance * eased,
                restPosition.z + dir.dz * exitDistance * eased
            )
            scale = 1f - 0.38f * eased
            if (progress >= 1f) {
                isFinished = true
            }
        } else if (shakeElapsed > 0f) {
            shakeElapsed = (shakeElapsed - delta).coerceAtLeast(0f)
            val progress = 1f - (shakeElapsed / shakeDuration)
            val offset = sin(progress * MathUtils.PI * 3f) * 0.09f * (1f - progress)
            val dir = entity.direction
            worldPosition.set(
                restPosition.x + dir.dx * offset,
                restPosition.y + dir.dy * offset,
                restPosition.z + dir.dz * offset
            )
            updateColor(blockedPulse = 1f - progress)
            if (shakeElapsed == 0f) {
                worldPosition.set(restPosition)
                updateColor()
            }
        } else if (isHinted) {
            hintPulseTime += delta
            val pulse = 0.5f + 0.5f * sin(hintPulseTime * 5.2f)
            scale = 1f + 0.05f * pulse
            updateColor(hintPulse = pulse)
        }

        syncTransform(scale)
    }

    private fun syncTransform(scale: Float) {
        instance.transform.idt()
        instance.transform.translate(worldPosition)
        CubeMeshFactory.applyDirectionRotation(instance.transform, entity.direction)
        if (scale != 1f) {
            instance.transform.scale(scale, scale, scale)
        }

        val half = CubeMeshFactory.CUBE_SIZE * 0.5f * scale
        boundingBox.set(
            Vector3(worldPosition.x - half, worldPosition.y - half, worldPosition.z - half),
            Vector3(worldPosition.x + half, worldPosition.y + half, worldPosition.z + half)
        )
    }

    private fun updateColor(blockedPulse: Float = 0f, hintPulse: Float = 0f) {
        val displayColor = Color(baseColor)
        if (blockedPulse > 0f) {
            displayColor.lerp(Color(0.95f, 0.25f, 0.25f, 1f), blockedPulse * 0.7f)
        } else if (isHinted) {
            displayColor.lerp(Color(1.0f, 0.92f, 0.45f, 1f), 0.35f + 0.35f * hintPulse)
        } else if (isSelected) {
            displayColor.lerp(Color.WHITE, 0.22f)
        }

        val emissive = when {
            blockedPulse > 0f -> Color(0.28f * blockedPulse, 0.04f, 0.04f, 1f)
            isHinted -> Color(0.30f + 0.25f * hintPulse, 0.24f + 0.20f * hintPulse, 0.04f, 1f)
            isSelected -> Color(0.16f, 0.20f, 0.28f, 1f)
            else -> Color(0.03f, 0.03f, 0.04f, 1f)
        }

        for (material in instance.materials) {
            material.set(ColorAttribute.createDiffuse(displayColor))
            material.set(ColorAttribute.createEmissive(emissive))
        }
    }
}
