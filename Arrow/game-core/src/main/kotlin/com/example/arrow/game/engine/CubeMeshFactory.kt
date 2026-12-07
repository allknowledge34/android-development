package com.example.arrow.game.engine

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.VertexAttributes
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.attributes.DepthTestAttribute
import com.badlogic.gdx.graphics.g3d.attributes.FloatAttribute
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.math.Vector3
import com.example.arrow.game.puzzle.CubeDirection

object CubeMeshFactory {

    const val CUBE_SIZE = 0.86f
    private const val BEVEL_RATIO = 0.068f

    private val CUBE_PALETTE = listOf(
        Color(0.24f, 0.68f, 0.96f, 1f), // Sky Blue
        Color(0.98f, 0.52f, 0.24f, 1f), // Coral Orange
        Color(0.20f, 0.80f, 0.62f, 1f), // Emerald Mint
        Color(0.96f, 0.76f, 0.22f, 1f), // Amber Gold
        Color(0.66f, 0.48f, 0.96f, 1f), // Vivid Violet
        Color(0.95f, 0.42f, 0.62f, 1f)  // Rose Coral
    )

    fun colorForIndex(index: Int): Color =
        CUBE_PALETTE[Math.floorMod(index, CUBE_PALETTE.size)]

    /**
     * Builds a beveled/chamfered 3D cube model whose lateral face UVs orient the arrow toward +X.
     */
    fun createArrowCubeModel(textures: ArrowTextureSet, size: Float = CUBE_SIZE): Model {
        val h = size * 0.5f
        val bevel = size * BEVEL_RATIO
        val f = h - bevel

        val attrs = (
            VertexAttributes.Usage.Position or
                VertexAttributes.Usage.Normal or
                VertexAttributes.Usage.TextureCoordinates
            ).toLong()

        val lateralMaterial = Material(
            TextureAttribute.createDiffuse(textures.lateralArrowTexture),
            ColorAttribute.createDiffuse(Color.WHITE),
            ColorAttribute.createSpecular(0.35f, 0.35f, 0.35f, 1f),
            FloatAttribute.createShininess(28f),
            DepthTestAttribute(GL20.GL_LEQUAL, true)
        )
        val tipMaterial = Material(
            TextureAttribute.createDiffuse(textures.tipCapTexture),
            ColorAttribute.createDiffuse(Color.WHITE),
            ColorAttribute.createSpecular(0.35f, 0.35f, 0.35f, 1f),
            FloatAttribute.createShininess(28f),
            DepthTestAttribute(GL20.GL_LEQUAL, true)
        )
        val tailMaterial = Material(
            TextureAttribute.createDiffuse(textures.tailCapTexture),
            ColorAttribute.createDiffuse(Color.WHITE),
            ColorAttribute.createSpecular(0.25f, 0.25f, 0.25f, 1f),
            FloatAttribute.createShininess(18f),
            DepthTestAttribute(GL20.GL_LEQUAL, true)
        )
        val bevelMaterial = Material(
            ColorAttribute.createDiffuse(Color(0.94f, 0.96f, 0.99f, 1f)),
            ColorAttribute.createSpecular(0.45f, 0.45f, 0.45f, 1f),
            FloatAttribute.createShininess(36f),
            DepthTestAttribute(GL20.GL_LEQUAL, true)
        )

        val builder = ModelBuilder()
        builder.begin()

        // Top (+Y): +U = +X
        builder.part("top", GL20.GL_TRIANGLES, attrs, lateralMaterial).apply {
            setUVRange(0f, 0f, 1f, 1f)
            rect(-f, h, f, f, h, f, f, h, -f, -f, h, -f, 0f, 1f, 0f)
        }

        // Bottom (-Y): +U = +X
        builder.part("bottom", GL20.GL_TRIANGLES, attrs, lateralMaterial).apply {
            setUVRange(0f, 0f, 1f, 1f)
            rect(-f, -h, -f, f, -h, -f, f, -h, f, -f, -h, f, 0f, -1f, 0f)
        }

        // Front (+Z): +U = +X
        builder.part("front", GL20.GL_TRIANGLES, attrs, lateralMaterial).apply {
            setUVRange(0f, 0f, 1f, 1f)
            rect(-f, -f, h, f, -f, h, f, f, h, -f, f, h, 0f, 0f, 1f)
        }

        // Back (-Z): +U = +X
        builder.part("back", GL20.GL_TRIANGLES, attrs, lateralMaterial).apply {
            setUVRange(0f, 0f, 1f, 1f)
            rect(-f, f, -h, f, f, -h, f, -f, -h, -f, -f, -h, 0f, 0f, -1f)
        }

        // Tip (+X)
        builder.part("tip", GL20.GL_TRIANGLES, attrs, tipMaterial).apply {
            setUVRange(0f, 0f, 1f, 1f)
            rect(h, -f, f, h, -f, -f, h, f, -f, h, f, f, 1f, 0f, 0f)
        }

        // Tail (-X)
        builder.part("tail", GL20.GL_TRIANGLES, attrs, tailMaterial).apply {
            setUVRange(0f, 0f, 1f, 1f)
            rect(-h, -f, -f, -h, -f, f, -h, f, f, -h, f, -f, -1f, 0f, 0f)
        }

        // 12 chamfer edges + 8 chamfer corners
        val bevelPart = builder.part("bevels", GL20.GL_TRIANGLES, attrs, bevelMaterial)

        // Edges parallel to X (y in {±1}, z in {±1})
        for (sy in listOf(-1f, 1f)) {
            for (sz in listOf(-1f, 1f)) {
                val n = Vector3(0f, sy, sz).nor()
                emitOutwardQuad(
                    bevelPart,
                    Vector3(-f, sy * h, sz * f),
                    Vector3(f, sy * h, sz * f),
                    Vector3(f, sy * f, sz * h),
                    Vector3(-f, sy * f, sz * h),
                    n
                )
            }
        }

        // Edges parallel to Y (x in {±1}, z in {±1})
        for (sx in listOf(-1f, 1f)) {
            for (sz in listOf(-1f, 1f)) {
                val n = Vector3(sx, 0f, sz).nor()
                emitOutwardQuad(
                    bevelPart,
                    Vector3(sx * h, -f, sz * f),
                    Vector3(sx * h, f, sz * f),
                    Vector3(sx * f, f, sz * h),
                    Vector3(sx * f, -f, sz * h),
                    n
                )
            }
        }

        // Edges parallel to Z (x in {±1}, y in {±1})
        for (sx in listOf(-1f, 1f)) {
            for (sy in listOf(-1f, 1f)) {
                val n = Vector3(sx, sy, 0f).nor()
                emitOutwardQuad(
                    bevelPart,
                    Vector3(sx * h, sy * f, -f),
                    Vector3(sx * h, sy * f, f),
                    Vector3(sx * f, sy * h, f),
                    Vector3(sx * f, sy * h, -f),
                    n
                )
            }
        }

        // 8 Corner chamfer triangles
        for (sx in listOf(-1f, 1f)) {
            for (sy in listOf(-1f, 1f)) {
                for (sz in listOf(-1f, 1f)) {
                    val n = Vector3(sx, sy, sz).nor()
                    emitOutwardTriangle(
                        bevelPart,
                        Vector3(sx * h, sy * f, sz * f),
                        Vector3(sx * f, sy * h, sz * f),
                        Vector3(sx * f, sy * f, sz * h),
                        n
                    )
                }
            }
        }

        return builder.end()
    }

    private fun emitOutwardQuad(
        part: MeshPartBuilder,
        p0: Vector3,
        p1: Vector3,
        p2: Vector3,
        p3: Vector3,
        normal: Vector3
    ) {
        val e1 = Vector3(p1).sub(p0)
        val e2 = Vector3(p2).sub(p0)
        val cross = e1.crs(e2)
        if (cross.dot(normal) >= 0f) {
            part.rect(p0, p1, p2, p3, normal)
        } else {
            part.rect(p0, p3, p2, p1, normal)
        }
    }

    private fun emitOutwardTriangle(
        part: MeshPartBuilder,
        p0: Vector3,
        p1: Vector3,
        p2: Vector3,
        normal: Vector3
    ) {
        val e1 = Vector3(p1).sub(p0)
        val e2 = Vector3(p2).sub(p0)
        val cross = e1.crs(e2)
        val v0 = MeshPartBuilder.VertexInfo().setPos(p0).setNor(normal).setUV(0.5f, 0.5f)
        val v1 = MeshPartBuilder.VertexInfo().setPos(p1).setNor(normal).setUV(0.5f, 0.5f)
        val v2 = MeshPartBuilder.VertexInfo().setPos(p2).setNor(normal).setUV(0.5f, 0.5f)
        if (cross.dot(normal) >= 0f) {
            part.triangle(v0, v1, v2)
        } else {
            part.triangle(v0, v2, v1)
        }
    }

    fun createGroundPlaneModel(
        textures: ArrowTextureSet,
        size: Float = 14f,
        tileRepeat: Float = 13f
    ): Model {
        val h = size * 0.5f
        val attrs = (
            VertexAttributes.Usage.Position or
                VertexAttributes.Usage.Normal or
                VertexAttributes.Usage.TextureCoordinates
            ).toLong()

        val groundMaterial = Material(
            TextureAttribute.createDiffuse(textures.groundGridTexture),
            ColorAttribute.createDiffuse(Color.WHITE),
            ColorAttribute.createSpecular(0.05f, 0.05f, 0.05f, 1f),
            FloatAttribute.createShininess(4f),
            DepthTestAttribute(GL20.GL_LEQUAL, true)
        )

        val builder = ModelBuilder()
        builder.begin()
        builder.part("ground", GL20.GL_TRIANGLES, attrs, groundMaterial).apply {
            setUVRange(0f, 0f, tileRepeat, tileRepeat)
            rect(
                -h, 0f, h,
                h, 0f, h,
                h, 0f, -h,
                -h, 0f, -h,
                0f, 1f, 0f
            )
        }
        return builder.end()
    }

    fun applyDirectionRotation(
        transform: com.badlogic.gdx.math.Matrix4,
        direction: CubeDirection
    ) {
        when (direction) {
            CubeDirection.POS_X -> Unit
            CubeDirection.NEG_X -> transform.rotate(0f, 1f, 0f, 180f)
            CubeDirection.POS_Y -> transform.rotate(0f, 0f, 1f, 90f)
            CubeDirection.NEG_Y -> transform.rotate(0f, 0f, 1f, -90f)
            CubeDirection.POS_Z -> transform.rotate(0f, 1f, 0f, -90f)
            CubeDirection.NEG_Z -> transform.rotate(0f, 1f, 0f, 90f)
        }
    }
}
