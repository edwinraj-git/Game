package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.MinimapBlip
import com.example.game.map.MinimapBlock
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCrimson
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalTextMuted
import kotlin.math.PI

@Composable
fun MinimapCanvas(
    playerX: Float,
    playerZ: Float,
    playerYaw: Float,
    blocks: List<MinimapBlock>,
    enemyBlips: List<MinimapBlip>,
    modifier: Modifier = Modifier
) {
    val radarRange = 75f // meters radius shown on minimap

    Box(
        modifier = modifier
            .size(116.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(TacticalObsidian.copy(alpha = 0.78f))
            .border(1.5.dp, TacticalBorder, RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val scale = (w * 0.5f) / radarRange

            // Subtle grid rings
            drawCircle(
                color = TacticalBorder.copy(alpha = 0.45f),
                radius = w * 0.25f,
                center = Offset(cx, cy),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
            )
            drawCircle(
                color = TacticalBorder.copy(alpha = 0.45f),
                radius = w * 0.46f,
                center = Offset(cx, cy),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
            )

            // Rotate radar around player's facing direction (up on radar = forward)
            val deg = (playerYaw * 180f / PI.toFloat())
            rotate(degrees = deg, pivot = Offset(cx, cy)) {
                // Draw nearby city buildings
                for (b in blocks) {
                    val dx = b.x - playerX
                    val dz = b.z - playerZ
                    if (dx > radarRange + 40f || dx + b.w < -radarRange - 40f) continue
                    if (dz > radarRange + 40f || dz + b.d < -radarRange - 40f) continue

                    val rx = cx - (dx + b.w) * scale
                    val ry = cy - (dz + b.d) * scale
                    val rw = b.w * scale
                    val rd = b.d * scale
                    val blockColor = when {
                        b.isBossArena -> TacticalCrimson.copy(alpha = 0.36f)
                        b.isEnterable -> TacticalCyan.copy(alpha = 0.35f)
                        else -> Color(0xFF3A475C).copy(alpha = 0.72f)
                    }
                    drawRect(
                        color = blockColor,
                        topLeft = Offset(rx, ry),
                        size = Size(rw, rd)
                    )
                }

                // Draw enemy & boss blips
                for (blip in enemyBlips) {
                    val rx = (cx - (blip.x - playerX) * scale).coerceIn(6f, w - 6f)
                    val ry = (cy - (blip.z - playerZ) * scale).coerceIn(6f, h - 6f)
                    drawCircle(
                        color = if (blip.isBoss) TacticalAmber else TacticalCrimson,
                        radius = if (blip.isBoss) 6.5f else 4f,
                        center = Offset(rx, ry)
                    )
                    if (blip.isBoss) {
                        drawCircle(
                            color = Color.White,
                            radius = 6.5f,
                            center = Offset(rx, ry),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                        )
                    }
                }
            }

            // Player directional triangle in center (always pointing up)
            val tri = Path().apply {
                moveTo(cx, cy - 8f)
                lineTo(cx - 5.5f, cy + 5.5f)
                lineTo(cx + 5.5f, cy + 5.5f)
                close()
            }
            drawPath(tri, color = TacticalCyan)
        }

        Text(
            text = "RADAR",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = TacticalTextMuted,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
        )
    }
}
