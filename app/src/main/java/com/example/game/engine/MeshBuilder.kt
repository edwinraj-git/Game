package com.example.game.engine

import android.opengl.GLES30
import com.example.data.WeaponType
import com.example.game.map.UrbanMapGenerator
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

class GpuMesh(val vaoId: Int, val vboId: Int, val vertexCount: Int) {
    fun draw() {
        if (vertexCount <= 0) return
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, vertexCount)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

object MeshBuilder {
    const val STRIDE_FLOATS = 9
    private const val STRIDE_BYTES = STRIDE_FLOATS * 4

    fun uploadStaticFloats(data: FloatArray): GpuMesh {
        if (data.isEmpty()) return GpuMesh(0, 0, 0)
        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)

        GLES30.glBindVertexArray(vaos[0])
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbos[0])

        val buf: FloatBuffer = ByteBuffer
            .allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(data)
        buf.position(0)

        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, buf, GLES30.GL_STATIC_DRAW)

        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, STRIDE_BYTES, 0)

        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, STRIDE_BYTES, 3 * 4)

        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, STRIDE_BYTES, 6 * 4)

        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 1, GLES30.GL_FLOAT, false, STRIDE_BYTES, 8 * 4)

        GLES30.glBindVertexArray(0)
        return GpuMesh(vaos[0], vbos[0], data.size / STRIDE_FLOATS)
    }

    fun buildUnitBoxMesh(tile: Int, emissive: Float = 0f): GpuMesh {
        val verts = ArrayList<Float>(36 * STRIDE_FLOATS)
        UrbanMapGenerator.addBoxMesh(verts, -0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, tile, 1f, 1f, emissive)
        return uploadStaticFloats(verts.toFloatArray())
    }

    /**
     * Builds distinct 3D first-person weapon meshes + tactical gloved left & right hands.
     */
    fun buildFirstPersonWeaponMesh(weapon: WeaponType): GpuMesh {
        val v = ArrayList<Float>(512)
        val metal = UrbanMapGenerator.TILE_METAL
        val glove = 15 // Tile 15: Tactical Gloves & Skin
        val accent = UrbanMapGenerator.TILE_NEON

        // Right gloved hand gripping pistol grip
        UrbanMapGenerator.addBoxMesh(v, -0.045f, -0.15f, -0.02f, 0.045f, -0.02f, 0.08f, glove)
        // Right forearm extending back
        UrbanMapGenerator.addBoxMesh(v, -0.04f, -0.22f, 0.05f, 0.045f, -0.08f, 0.34f, 13)

        when (weapon) {
            WeaponType.PISTOL -> {
                // Slide
                UrbanMapGenerator.addBoxMesh(v, -0.026f, 0.01f, -0.24f, 0.026f, 0.062f, 0.04f, metal)
                // Frame & Grip
                UrbanMapGenerator.addBoxMesh(v, -0.022f, -0.025f, -0.21f, 0.022f, 0.01f, 0.03f, metal)
                UrbanMapGenerator.addBoxMesh(v, -0.024f, -0.12f, -0.03f, 0.024f, 0.01f, 0.035f, glove)
                // Glowing tritium front sight
                UrbanMapGenerator.addBoxMesh(v, -0.005f, 0.062f, -0.23f, 0.005f, 0.075f, -0.21f, accent, emissive = 0.9f)
                // Left support hand
                UrbanMapGenerator.addBoxMesh(v, -0.06f, -0.14f, -0.05f, -0.01f, -0.04f, 0.05f, glove)
            }
            WeaponType.ASSAULT_RIFLE -> {
                // Upper/Lower receiver
                UrbanMapGenerator.addBoxMesh(v, -0.032f, -0.02f, -0.22f, 0.032f, 0.065f, 0.14f, metal)
                // Handguard & Barrel
                UrbanMapGenerator.addBoxMesh(v, -0.026f, 0.00f, -0.48f, 0.026f, 0.052f, -0.22f, metal)
                UrbanMapGenerator.addBoxMesh(v, -0.012f, 0.016f, -0.62f, 0.012f, 0.040f, -0.48f, metal)
                // Curved magazine
                UrbanMapGenerator.addBoxMesh(v, -0.018f, -0.17f, -0.14f, 0.018f, -0.02f, -0.06f, metal)
                // Reflex Optic on rail
                UrbanMapGenerator.addBoxMesh(v, -0.024f, 0.065f, -0.08f, 0.024f, 0.105f, 0.02f, metal)
                UrbanMapGenerator.addBoxMesh(v, -0.004f, 0.080f, -0.04f, 0.004f, 0.090f, -0.02f, accent, emissive = 0.95f)
                // Left support hand on handguard
                UrbanMapGenerator.addBoxMesh(v, -0.055f, -0.04f, -0.34f, 0.01f, 0.02f, -0.24f, glove)
                UrbanMapGenerator.addBoxMesh(v, -0.16f, -0.18f, -0.28f, -0.04f, -0.06f, 0.16f, 13)
            }
            WeaponType.SHOTGUN -> {
                // Heavy Receiver
                UrbanMapGenerator.addBoxMesh(v, -0.036f, -0.025f, -0.18f, 0.036f, 0.06f, 0.16f, metal)
                // Twin barrel + under-tube
                UrbanMapGenerator.addBoxMesh(v, -0.016f, 0.02f, -0.58f, 0.016f, 0.054f, -0.18f, metal)
                UrbanMapGenerator.addBoxMesh(v, -0.015f, -0.014f, -0.52f, 0.015f, 0.016f, -0.18f, metal)
                // Pump forend (textured dark grip)
                UrbanMapGenerator.addBoxMesh(v, -0.028f, -0.025f, -0.44f, 0.028f, 0.025f, -0.26f, UrbanMapGenerator.TILE_BARRIER)
                // Left hand on pump
                UrbanMapGenerator.addBoxMesh(v, -0.055f, -0.045f, -0.40f, 0.02f, 0.015f, -0.28f, glove)
                UrbanMapGenerator.addBoxMesh(v, -0.17f, -0.19f, -0.30f, -0.04f, -0.07f, 0.16f, 13)
            }
            WeaponType.SMG -> {
                // Compact boxy receiver
                UrbanMapGenerator.addBoxMesh(v, -0.028f, -0.02f, -0.24f, 0.028f, 0.06f, 0.10f, metal)
                // Suppressor barrel
                UrbanMapGenerator.addBoxMesh(v, -0.018f, 0.005f, -0.42f, 0.018f, 0.042f, -0.24f, metal)
                // Extended stick magazine
                UrbanMapGenerator.addBoxMesh(v, -0.014f, -0.19f, -0.18f, 0.014f, -0.02f, -0.12f, metal)
                // Holo sight
                UrbanMapGenerator.addBoxMesh(v, -0.022f, 0.06f, -0.09f, 0.022f, 0.098f, 0.01f, metal)
                UrbanMapGenerator.addBoxMesh(v, -0.004f, 0.075f, -0.05f, 0.004f, 0.085f, -0.03f, accent, emissive = 0.95f)
                // Left hand on foregrip
                UrbanMapGenerator.addBoxMesh(v, -0.05f, -0.05f, -0.24f, 0.01f, 0.01f, -0.15f, glove)
            }
            WeaponType.SNIPER_RIFLE -> {
                // Long precision chassis (olive/container tone)
                UrbanMapGenerator.addBoxMesh(v, -0.034f, -0.028f, -0.32f, 0.034f, 0.052f, 0.18f, UrbanMapGenerator.TILE_CONTAINER)
                // Heavy fluted barrel & muzzle brake
                UrbanMapGenerator.addBoxMesh(v, -0.013f, 0.014f, -0.78f, 0.013f, 0.042f, -0.32f, metal)
                UrbanMapGenerator.addBoxMesh(v, -0.020f, 0.010f, -0.84f, 0.020f, 0.046f, -0.78f, metal)
                // Scope mounts & long magnified scope tube
                UrbanMapGenerator.addBoxMesh(v, -0.024f, 0.070f, -0.26f, 0.024f, 0.118f, 0.06f, metal)
                UrbanMapGenerator.addBoxMesh(v, -0.028f, 0.066f, -0.30f, 0.028f, 0.122f, -0.24f, metal)
                // Left hand supporting stock
                UrbanMapGenerator.addBoxMesh(v, -0.055f, -0.04f, -0.36f, 0.015f, 0.015f, -0.26f, glove)
                UrbanMapGenerator.addBoxMesh(v, -0.17f, -0.19f, -0.30f, -0.04f, -0.07f, 0.16f, 13)
            }
        }

        return uploadStaticFloats(v.toFloatArray())
    }
}
