package com.example.game.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.opengl.GLES30
import android.opengl.GLUtils
import kotlin.random.Random

/**
 * Procedurally paints a crisp 1024x1024 4x4 urban texture atlas at GL initialization:
 * 0: Asphalt, 1: Sidewalk, 2: Brick + Windows, 3: Glass Skyscraper,
 * 4: Graffiti Wall, 5: Posters/Stickers Wall, 6: Interior Plaster, 7: Rooftop,
 * 8: Shipping Container, 9: Car Paint/Glass, 10: Hazard Barrier, 11: Gunmetal/Steel,
 * 12: Neon/Lamp Emissive, 13: Enemy Tactical Armor, 14: Boss Crimson-Gold Armor, 15: Gloves/Skin/Shadow
 */
object TextureAtlasGenerator {

    fun createUrbanAtlasTexture(): Int {
        val size = 1024
        val tile = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(42)

        fun tileOrigin(idx: Int): Pair<Float, Float> {
            return ((idx % 4) * tile).toFloat() to ((idx / 4) * tile).toFloat()
        }

        // 0: Asphalt road with lane dashes
        run {
            val (ox, oy) = tileOrigin(0)
            paint.color = Color.rgb(42, 46, 52)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            for (i in 0 until 220) {
                val shade = 34 + rng.nextInt(26)
                paint.color = Color.rgb(shade, shade + 2, shade + 4)
                canvas.drawRect(ox + rng.nextInt(tile), oy + rng.nextInt(tile), ox + rng.nextInt(tile) + 3f, oy + rng.nextInt(tile) + 3f, paint)
            }
            // Yellow center line dashes
            paint.color = Color.rgb(230, 175, 40)
            canvas.drawRect(ox + 123f, oy + 16f, ox + 133f, oy + 96f, paint)
            canvas.drawRect(ox + 123f, oy + 144f, ox + 133f, oy + 224f, paint)
        }

        // 1: Sidewalk concrete paving slabs
        run {
            val (ox, oy) = tileOrigin(1)
            paint.color = Color.rgb(122, 126, 132)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            paint.color = Color.rgb(92, 96, 102)
            paint.strokeWidth = 3f
            for (g in 0..4) {
                val p = g * 64f
                canvas.drawLine(ox + p, oy, ox + p, oy + tile, paint)
                canvas.drawLine(ox, oy + p, ox + tile, oy + p, paint)
            }
        }

        // 2: Brick apartment wall + recessed windows
        run {
            val (ox, oy) = tileOrigin(2)
            paint.color = Color.rgb(128, 74, 58)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            paint.color = Color.rgb(104, 58, 45)
            for (r in 0 until 16) {
                val ry = oy + r * 16f
                canvas.drawLine(ox, ry, ox + tile, ry, paint)
            }
            for (wy in 0 until 2) {
                for (wx in 0 until 3) {
                    val x = ox + 24f + wx * 78f
                    val y = oy + 28f + wy * 120f
                    paint.color = Color.rgb(34, 42, 54)
                    canvas.drawRect(x, y, x + 52f, y + 76f, paint)
                    paint.color = if ((wx + wy) % 2 == 0) Color.rgb(255, 200, 110) else Color.rgb(75, 115, 150)
                    canvas.drawRect(x + 5f, y + 6f, x + 47f, y + 68f, paint)
                }
            }
        }

        // 3: Modern Steel & Glass Skyscraper facade
        run {
            val (ox, oy) = tileOrigin(3)
            paint.color = Color.rgb(48, 58, 72)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            for (wy in 0 until 4) {
                for (wx in 0 until 4) {
                    val x = ox + 10f + wx * 62f
                    val y = oy + 10f + wy * 62f
                    val lit = rng.nextFloat() < 0.45f
                    paint.color = when {
                        lit && rng.nextBoolean() -> Color.rgb(110, 215, 235)
                        lit -> Color.rgb(245, 190, 95)
                        else -> Color.rgb(28, 42, 58)
                    }
                    canvas.drawRect(x, y, x + 50f, y + 48f, paint)
                }
            }
        }

        // 4: Graffiti Concrete Wall
        run {
            val (ox, oy) = tileOrigin(4)
            paint.color = Color.rgb(112, 115, 120)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            // Spray paint splashes
            paint.color = Color.rgb(255, 90, 20)
            canvas.drawCircle(ox + 85f, oy + 135f, 48f, paint)
            paint.color = Color.rgb(0, 220, 255)
            canvas.drawCircle(ox + 158f, oy + 115f, 42f, paint)
            paint.color = Color.rgb(240, 210, 30)
            canvas.drawOval(RectF(ox + 35f, oy + 70f, ox + 225f, oy + 180f), paint)
            paint.color = Color.rgb(20, 20, 25)
            paint.textSize = 44f
            paint.isFakeBoldText = true
            canvas.drawText("STRIKE", ox + 46f, oy + 142f, paint)
            paint.color = Color.rgb(255, 50, 90)
            canvas.drawText("07", ox + 170f, oy + 215f, paint)
        }

        // 5: Street Posters & Stickers Wall
        run {
            val (ox, oy) = tileOrigin(5)
            paint.color = Color.rgb(96, 100, 108)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            // Posters
            val posterColors = listOf(
                Color.rgb(235, 70, 55),
                Color.rgb(45, 175, 230),
                Color.rgb(245, 195, 45),
                Color.rgb(80, 210, 120)
            )
            posterColors.forEachIndexed { idx, col ->
                val px = ox + 18f + (idx % 2) * 114f
                val py = oy + 18f + (idx / 2) * 114f
                paint.color = col
                canvas.drawRect(px, py, px + 96f, py + 96f, paint)
                paint.color = Color.rgb(22, 26, 32)
                canvas.drawRect(px + 10f, py + 14f, px + 86f, py + 42f, paint)
                paint.color = Color.WHITE
                canvas.drawRect(px + 12f, py + 54f, px + 80f, py + 64f, paint)
                canvas.drawRect(px + 12f, py + 72f, px + 65f, py + 82f, paint)
            }
        }

        // 6: Interior Plaster & Wainscot
        run {
            val (ox, oy) = tileOrigin(6)
            paint.color = Color.rgb(176, 174, 166)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            paint.color = Color.rgb(92, 98, 106)
            canvas.drawRect(ox, oy + 150f, ox + tile, oy + tile, paint)
            paint.color = Color.rgb(230, 130, 30)
            canvas.drawRect(ox, oy + 144f, ox + tile, oy + 152f, paint)
        }

        // 7: Rooftop Tar & Gravel
        run {
            val (ox, oy) = tileOrigin(7)
            paint.color = Color.rgb(74, 78, 84)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            for (i in 0 until 200) {
                val c = 56 + rng.nextInt(40)
                paint.color = Color.rgb(c, c, c)
                canvas.drawRect(ox + rng.nextInt(tile), oy + rng.nextInt(tile), ox + rng.nextInt(tile) + 4f, oy + rng.nextInt(tile) + 4f, paint)
            }
        }

        // 8: Corrugated Shipping Container (Industrial Teal)
        run {
            val (ox, oy) = tileOrigin(8)
            paint.color = Color.rgb(34, 105, 122)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            for (x in 0 until 16) {
                paint.color = if (x % 2 == 0) Color.rgb(24, 78, 92) else Color.rgb(52, 135, 152)
                canvas.drawRect(ox + x * 16f, oy, ox + x * 16f + 8f, oy + tile, paint)
            }
        }

        // 9: Car Paint & Tinted Glass
        run {
            val (ox, oy) = tileOrigin(9)
            paint.color = Color.rgb(58, 72, 94)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            paint.color = Color.rgb(24, 34, 48)
            canvas.drawRect(ox + 16f, oy + 24f, ox + tile - 16f, oy + 128f, paint)
        }

        // 10: Concrete Hazard Barrier
        run {
            val (ox, oy) = tileOrigin(10)
            paint.color = Color.rgb(140, 142, 146)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            for (i in 0 until 8) {
                paint.color = if (i % 2 == 0) Color.rgb(245, 155, 20) else Color.rgb(32, 34, 38)
                canvas.drawRect(ox + i * 32f, oy, ox + (i + 1) * 32f, oy + 52f, paint)
            }
        }

        // 11: Gunmetal / Steel
        run {
            val (ox, oy) = tileOrigin(11)
            paint.shader = LinearGradient(ox, oy, ox + tile, oy + tile, Color.rgb(66, 72, 82), Color.rgb(36, 40, 48), Shader.TileMode.CLAMP)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            paint.shader = null
        }

        // 12: Emissive Neon / Streetlamp
        run {
            val (ox, oy) = tileOrigin(12)
            paint.color = Color.rgb(255, 225, 150)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            paint.color = Color.rgb(0, 235, 255)
            canvas.drawRect(ox + 12f, oy + 12f, ox + tile - 12f, oy + 76f, paint)
        }

        // 13: Enemy Tactical Armor Camo
        run {
            val (ox, oy) = tileOrigin(13)
            paint.color = Color.rgb(52, 62, 56)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            paint.color = Color.rgb(34, 40, 36)
            canvas.drawRect(ox + 20f, oy + 20f, ox + 110f, oy + 90f, paint)
            canvas.drawRect(ox + 130f, oy + 120f, ox + 230f, oy + 210f, paint)
        }

        // 14: Boss Crimson-Gold Exo Armor
        run {
            val (ox, oy) = tileOrigin(14)
            paint.color = Color.rgb(120, 24, 30)
            canvas.drawRect(ox, oy, ox + tile, oy + tile, paint)
            paint.color = Color.rgb(240, 175, 40)
            canvas.drawRect(ox, oy + 100f, ox + tile, oy + 132f, paint)
        }

        // 15: Tactical Gloves & Skin
        run {
            val (ox, oy) = tileOrigin(15)
            paint.color = Color.rgb(42, 46, 52)
            canvas.drawRect(ox, oy, ox + tile, oy + 128f, paint)
            paint.color = Color.rgb(198, 152, 122)
            canvas.drawRect(ox, oy + 128f, ox + tile, oy + tile, paint)
        }

        val texIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texIds[0])
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        bmp.recycle()
        return texIds[0]
    }
}
