package com.example.arrow.game.engine

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import kotlin.math.abs

class ArrowTextureSet(
    val lateralArrowTexture: Texture,
    val tipCapTexture: Texture,
    val tailCapTexture: Texture,
    val groundGridTexture: Texture
) {
    fun dispose() {
        lateralArrowTexture.dispose()
        tipCapTexture.dispose()
        tailCapTexture.dispose()
        groundGridTexture.dispose()
    }
}

object ArrowTextureFactory {

    fun create(isDarkTheme: Boolean): ArrowTextureSet {
        return ArrowTextureSet(
            lateralArrowTexture = createLateralArrowTexture(),
            tipCapTexture = createTipCapTexture(),
            tailCapTexture = createTailCapTexture(),
            groundGridTexture = createGroundGridTexture(isDarkTheme)
        )
    }

    private fun createLateralArrowTexture(size: Int = 512): Texture {
        val pixmap = Pixmap(size, size, Pixmap.Format.RGBA8888)
        pixmap.setColor(Color(0.92f, 0.95f, 0.99f, 1f))
        pixmap.fill()

        val outerBorder = 16
        pixmap.setColor(Color(0.80f, 0.85f, 0.91f, 1f))
        pixmap.fillRectangle(0, 0, size, outerBorder)
        pixmap.fillRectangle(0, size - outerBorder, size, outerBorder)
        pixmap.fillRectangle(0, 0, outerBorder, size)
        pixmap.fillRectangle(size - outerBorder, 0, outerBorder, size)

        val innerInset = outerBorder + 8
        pixmap.setColor(Color(0.985f, 0.992f, 1f, 1f))
        pixmap.fillRectangle(innerInset, innerInset, size - innerInset * 2, size - innerInset * 2)

        val cy = size / 2
        val shaftHalfH = 44
        val shaftStartX = 96
        val shaftEndX = 286
        val headStartX = 272
        val headTipX = 428
        val headHalfH = 118

        // Subtle recessed drop shadow offset by 6px
        pixmap.setColor(Color(0.75f, 0.80f, 0.88f, 1f))
        pixmap.fillCircle(shaftStartX, cy + 6, shaftHalfH)
        pixmap.fillRectangle(shaftStartX, cy - shaftHalfH + 6, shaftEndX - shaftStartX, shaftHalfH * 2)
        pixmap.fillTriangle(
            headStartX, cy - headHalfH + 6,
            headStartX, cy + headHalfH + 6,
            headTipX, cy + 6
        )

        // Crisp dark geometric arrow pointing toward +X (+U)
        pixmap.setColor(Color(0.10f, 0.13f, 0.20f, 1f))
        pixmap.fillCircle(shaftStartX, cy, shaftHalfH)
        pixmap.fillRectangle(shaftStartX, cy - shaftHalfH, shaftEndX - shaftStartX, shaftHalfH * 2)
        pixmap.fillTriangle(
            headStartX, cy - headHalfH,
            headStartX, cy + headHalfH,
            headTipX, cy
        )

        // Subtle crisp center spine highlight for tactile depth
        pixmap.setColor(Color(0.22f, 0.27f, 0.37f, 1f))
        pixmap.fillRectangle(shaftStartX + 12, cy - 10, shaftEndX - shaftStartX - 24, 20)

        val texture = Texture(pixmap, true).apply {
            setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
        }
        pixmap.dispose()
        return texture
    }

    private fun createTipCapTexture(size: Int = 512): Texture {
        val pixmap = Pixmap(size, size, Pixmap.Format.RGBA8888)
        pixmap.setColor(Color(0.95f, 0.97f, 1f, 1f))
        pixmap.fill()

        val border = 20
        pixmap.setColor(Color(0.80f, 0.85f, 0.91f, 1f))
        pixmap.fillRectangle(0, 0, size, border)
        pixmap.fillRectangle(0, size - border, size, border)
        pixmap.fillRectangle(0, 0, border, size)
        pixmap.fillRectangle(size - border, 0, border, size)

        val inner = border + 8
        pixmap.setColor(Color(0.99f, 0.995f, 1f, 1f))
        pixmap.fillRectangle(inner, inner, size - inner * 2, size - inner * 2)

        val c = size / 2
        pixmap.setColor(Color(0.10f, 0.13f, 0.20f, 1f))
        pixmap.fillCircle(c, c, 94)
        pixmap.setColor(Color(0.985f, 0.992f, 1f, 1f))
        pixmap.fillCircle(c, c, 54)
        pixmap.setColor(Color(0.10f, 0.13f, 0.20f, 1f))
        pixmap.fillCircle(c, c, 26)

        val texture = Texture(pixmap, true).apply {
            setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
        }
        pixmap.dispose()
        return texture
    }

    private fun createTailCapTexture(size: Int = 512): Texture {
        val pixmap = Pixmap(size, size, Pixmap.Format.RGBA8888)
        pixmap.setColor(Color(0.87f, 0.90f, 0.95f, 1f))
        pixmap.fill()

        val border = 20
        pixmap.setColor(Color(0.73f, 0.78f, 0.85f, 1f))
        pixmap.fillRectangle(0, 0, size, border)
        pixmap.fillRectangle(0, size - border, size, border)
        pixmap.fillRectangle(0, 0, border, size)
        pixmap.fillRectangle(size - border, 0, border, size)

        val c = size / 2
        val barHalf = 74
        val thickness = 28
        pixmap.setColor(Color(0.22f, 0.26f, 0.34f, 1f))
        pixmap.fillRectangle(c - thickness / 2, c - barHalf, thickness, barHalf * 2)
        pixmap.fillRectangle(c - barHalf, c - thickness / 2, barHalf * 2, thickness)

        val texture = Texture(pixmap, true).apply {
            setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
        }
        pixmap.dispose()
        return texture
    }

    private fun createGroundGridTexture(isDarkTheme: Boolean, size: Int = 512): Texture {
        val pixmap = Pixmap(size, size, Pixmap.Format.RGBA8888)
        val base = if (isDarkTheme) {
            Color(0.13f, 0.16f, 0.22f, 1f)
        } else {
            Color(0.80f, 0.84f, 0.90f, 1f)
        }
        val line = if (isDarkTheme) {
            Color(0.28f, 0.34f, 0.45f, 1f)
        } else {
            Color(0.56f, 0.62f, 0.72f, 1f)
        }
        val subLine = if (isDarkTheme) {
            Color(0.19f, 0.23f, 0.31f, 1f)
        } else {
            Color(0.70f, 0.75f, 0.83f, 1f)
        }

        pixmap.setColor(base)
        pixmap.fill()

        val step = size / 4
        for (i in 0 until size) {
            val isMajor = i < 5 || abs(i - size) < 5
            val isMinor = (i % step) < 3
            if (isMajor) {
                pixmap.setColor(line)
                pixmap.drawLine(i, 0, i, size - 1)
                pixmap.drawLine(0, i, size - 1, i)
            } else if (isMinor) {
                pixmap.setColor(subLine)
                pixmap.drawLine(i, 0, i, size - 1)
                pixmap.drawLine(0, i, size - 1, i)
            }
        }

        val texture = Texture(pixmap, true).apply {
            setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat)
            setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
        }
        pixmap.dispose()
        return texture
    }
}
