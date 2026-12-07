package com.example.arrow.game.engine

import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.math.collision.Ray
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class CameraController(
    viewportWidth: Float,
    viewportHeight: Float
) {
    val camera: PerspectiveCamera = PerspectiveCamera(45f, viewportWidth, viewportHeight).apply {
        near = 0.2f
        far = 100f
    }

    private val currentTarget = Vector3(0f, 0f, 0f)
    private val desiredTarget = Vector3(0f, 0f, 0f)

    private var currentYaw = 45f
    private var desiredYaw = 45f
    private var currentPitch = 35.264f
    private var desiredPitch = 35.264f
    private var currentDistance = 6.2f
    private var desiredDistance = 6.2f
    private var defaultDistance = 6.2f

    private val minPitch = 12f
    private val maxPitch = 82f
    private val minDistance = 3.0f
    private val maxDistance = 24f

    init {
        applySphericalPosition()
    }

    fun setTargetAndDistance(center: Vector3, idealDistance: Float, animate: Boolean = false) {
        desiredTarget.set(center)
        defaultDistance = idealDistance.coerceIn(minDistance, maxDistance)
        desiredYaw = 45f
        desiredPitch = 35.264f
        desiredDistance = defaultDistance
        if (!animate) {
            currentTarget.set(desiredTarget)
            currentYaw = desiredYaw
            currentPitch = desiredPitch
            currentDistance = desiredDistance
            applySphericalPosition()
        }
    }

    fun resetToIsometric() {
        desiredYaw = 45f
        desiredPitch = 35.264f
        desiredDistance = defaultDistance
    }

    fun orbit(deltaX: Float, deltaY: Float) {
        desiredYaw -= deltaX * 0.35f
        desiredPitch = MathUtils.clamp(desiredPitch + deltaY * 0.30f, minPitch, maxPitch)
    }

    fun zoom(scaleFactor: Float) {
        if (scaleFactor <= 0f) return
        desiredDistance = MathUtils.clamp(desiredDistance / scaleFactor, minDistance, maxDistance)
    }

    fun update(delta: Float) {
        val factor = 1f - exp(-14f * delta)
        currentYaw += (desiredYaw - currentYaw) * factor
        currentPitch += (desiredPitch - currentPitch) * factor
        currentDistance += (desiredDistance - currentDistance) * factor
        currentTarget.lerp(desiredTarget, factor)
        applySphericalPosition()
    }

    fun resize(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        camera.viewportWidth = width
        camera.viewportHeight = height
        camera.update()
    }

    fun getPickRay(screenX: Float, screenY: Float): Ray = camera.getPickRay(screenX, screenY)

    private fun applySphericalPosition() {
        val yawRad = currentYaw * MathUtils.degreesToRadians
        val pitchRad = currentPitch * MathUtils.degreesToRadians
        val horiz = currentDistance * cos(pitchRad)
        val x = currentTarget.x + horiz * sin(yawRad)
        val y = currentTarget.y + currentDistance * sin(pitchRad)
        val z = currentTarget.z + horiz * cos(yawRad)

        camera.position.set(x, y, z)
        camera.up.set(Vector3.Y)
        camera.lookAt(currentTarget)
        camera.update()
    }
}
