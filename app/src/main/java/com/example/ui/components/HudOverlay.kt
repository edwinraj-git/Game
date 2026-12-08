package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.South
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EnvironmentTime
import com.example.data.GameSettings
import com.example.data.WeaponType
import com.example.game.engine.GameSimulation
import com.example.game.engine.HudSnapshot
import com.example.game.engine.VictorySummary
import com.example.game.map.MinimapBlock
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCrimson
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalTextMuted
import com.example.ui.theme.TacticalTextPrimary
import kotlin.math.sqrt

@Composable
fun HudOverlay(
    snap: HudSnapshot,
    settings: GameSettings,
    minimapBlocks: List<MinimapBlock>,
    simulation: GameSimulation,
    victorySummary: VictorySummary?,
    onUpdateSettings: (GameSettings) -> Unit,
    onRestartLevel: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onExitToMenu: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Right-side Camera Look Touch Pad (covers right 55% behind buttons)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.58f)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var prev = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val delta = change.position - prev
                            prev = change.position
                            simulation.addLookDelta(delta.x, delta.y)
                            change.consume()
                        }
                    }
                }
        )

        // 2. Sniper Scope Overlay when aiming with Sniper Rifle
        if (snap.isAiming && snap.activeWeapon == WeaponType.SNIPER_RIFLE) {
            SniperScopeOverlay()
        }

        // 3. Damage Screen Flash
        if (snap.damageFlashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TacticalCrimson.copy(alpha = snap.damageFlashAlpha * 0.35f))
            )
        }

        // 4. Center Crosshair & Hitmarker
        CrosshairReticle(
            isAiming = snap.isAiming,
            hitmarkerAlpha = snap.hitmarkerAlpha,
            hitmarkerIsHeadshot = snap.hitmarkerIsHeadshot,
            modifier = Modifier.align(Alignment.Center)
        )

        // 5. Safe-area HUD Chrome & Controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // TOP LEFT: Minimap + HP Bar + Pause Button
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                MinimapCanvas(
                    playerX = snap.playerX,
                    playerZ = snap.playerZ,
                    playerYaw = snap.playerYaw,
                    blocks = minimapBlocks,
                    enemyBlips = snap.enemyBlips
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Pause Button + Level Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(TacticalObsidian.copy(alpha = 0.78f))
                                .border(1.5.dp, TacticalBorder, RoundedCornerShape(10.dp))
                                .clickable { simulation.setPaused(true) }
                                .testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = "Pause game",
                                tint = TacticalTextPrimary
                            )
                        }

                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(TacticalObsidian.copy(alpha = 0.78f))
                                .border(1.dp, TacticalBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (snap.isBossOperation) "LVL ${snap.level} • BOSS OP" else "LEVEL ${snap.level}",
                                fontFamily = ChakraPetchFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (snap.isBossOperation) TacticalCrimson else TacticalAmber
                            )
                            Text(
                                text = "HOSTILES: ${snap.enemiesRemaining}/${snap.totalLevelEnemies}  •  HS: ${snap.headshots}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = TacticalTextPrimary
                            )
                        }
                    }

                    // Player Health Bar
                    Column(
                        modifier = Modifier
                            .width(196.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TacticalObsidian.copy(alpha = 0.78f))
                            .border(1.dp, TacticalBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ARMOR / HP",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = TacticalTextMuted
                            )
                            Text(
                                text = "${snap.playerHp}/${snap.playerMaxHp}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (snap.playerHp < 35) TacticalCrimson else TacticalEmerald
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (snap.playerHp.toFloat() / snap.playerMaxHp).coerceIn(0f, 1f) },
                            color = if (snap.playerHp < 35) TacticalCrimson else TacticalEmerald,
                            trackColor = TacticalSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            // TOP CENTER: Boss Health Bar + Headshot/Bodyshot Feedback Banner
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 2.dp)
            ) {
                if (snap.bossActive) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(260.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TacticalObsidian.copy(alpha = 0.85f))
                            .border(1.5.dp, TacticalCrimson, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "WARDEN JUGGERNAUT",
                                fontFamily = ChakraPetchFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = TacticalCrimson
                            )
                            Text(
                                text = "${snap.bossHp}/${snap.bossMaxHp}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = TacticalGold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (snap.bossHp.toFloat() / snap.bossMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = TacticalCrimson,
                            trackColor = TacticalSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }

                if (snap.feedbackAlpha > 0.05f && snap.feedbackText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                (if (snap.feedbackIsHeadshot) TacticalAmber else TacticalObsidian)
                                    .copy(alpha = 0.88f * snap.feedbackAlpha)
                            )
                            .border(
                                1.dp,
                                if (snap.feedbackIsHeadshot) TacticalGold else TacticalBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = snap.feedbackText,
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (snap.feedbackIsHeadshot) TacticalObsidian else TacticalTextPrimary
                        )
                    }
                }
            }

            // TOP RIGHT: Active Weapon & Ammo Counter + Swap Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(TacticalObsidian.copy(alpha = 0.80f))
                        .border(1.dp, TacticalBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = snap.activeWeapon.displayName,
                        fontFamily = ChakraPetchFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TacticalCyan
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (snap.isReloading) "RELOADING" else "${snap.magAmmo}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (snap.isReloading) 14.sp else 20.sp,
                            color = if (snap.magAmmo == 0 || snap.isReloading) TacticalAmber else TacticalTextPrimary
                        )
                        if (!snap.isReloading) {
                            Text(
                                text = " / ${snap.reserveAmmo}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                color = TacticalTextMuted,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                }

                // SWAP WEAPON BUTTON
                TacticalCircleButton(
                    size = 54.dp,
                    label = "SWAP",
                    subLabel = "S${if (snap.activeSlot == 1) 2 else 1}",
                    accent = TacticalCyan,
                    testTag = "swap_button",
                    onClick = { simulation.triggerSwapWeapon() }
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "Swap weapon",
                        tint = TacticalCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // BOTTOM LEFT: Circular Movement Joystick
            MovementJoystick(
                onMove = { jx, jy -> simulation.setJoystick(jx, jy) },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 8.dp)
            )

            // BOTTOM RIGHT: Two-Thumb Ergonomic Action Cluster (FIRE, AIM, RELOAD, JUMP, CROUCH)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(230.dp, 185.dp)
            ) {
                // FIRE Button (large primary thumb target)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 10.dp)
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(TacticalAmber.copy(alpha = 0.85f))
                        .border(2.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                simulation.setFiring(true)
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    if (ev.changes.none { it.pressed }) break
                                }
                                simulation.setFiring(false)
                            }
                        }
                        .testTag("fire_button")
                ) {
                    Text(
                        text = "FIRE",
                        fontFamily = ChakraPetchFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = TacticalObsidian
                    )
                }

                // Circular AIM (ADS) Button
                TacticalCircleButton(
                    size = 58.dp,
                    label = "AIM",
                    accent = if (snap.isAiming) TacticalGold else TacticalCyan,
                    isActive = snap.isAiming,
                    testTag = "aim_button",
                    onClick = { simulation.toggleAim() },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 16.dp, top = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = "Aim weapon",
                        tint = if (snap.isAiming) TacticalObsidian else TacticalCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // RELOAD Button
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 14.dp, top = 6.dp)
                ) {
                    TacticalCircleButton(
                        size = 56.dp,
                        label = "RELOAD",
                        accent = TacticalAmber,
                        isActive = snap.isReloading,
                        testTag = "reload_button",
                        onClick = { simulation.triggerReload() }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reload weapon",
                            tint = if (snap.isReloading) TacticalObsidian else TacticalAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (snap.isReloading) {
                        Canvas(modifier = Modifier.size(56.dp)) {
                            drawArc(
                                color = TacticalGold,
                                startAngle = -90f,
                                sweepAngle = snap.reloadProgress * 360f,
                                useCenter = false,
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // JUMP Button
                TacticalCircleButton(
                    size = 52.dp,
                    label = "JUMP",
                    accent = TacticalTextPrimary,
                    testTag = "jump_button",
                    onClick = { simulation.triggerJump() },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(end = 26.dp, top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = "Jump",
                        tint = TacticalTextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // CROUCH Button
                TacticalCircleButton(
                    size = 52.dp,
                    label = "CROUCH",
                    accent = if (snap.isCrouching) TacticalEmerald else TacticalTextPrimary,
                    isActive = snap.isCrouching,
                    testTag = "crouch_button",
                    onClick = { simulation.toggleCrouch() },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 36.dp, bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.South,
                        contentDescription = "Crouch",
                        tint = if (snap.isCrouching) TacticalObsidian else TacticalTextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 6. Modals: Pause, Victory, Defeat
        if (snap.isPaused && !snap.isVictory && !snap.isDefeat) {
            PauseModal(
                settings = settings,
                onResume = { simulation.setPaused(false) },
                onUpdateSettings = onUpdateSettings,
                onRestart = onRestartLevel,
                onMainMenu = onExitToMenu
            )
        } else if (snap.isVictory) {
            VictoryModal(
                level = snap.level,
                summary = victorySummary,
                onNextLevel = { onNextLevel(snap.level + 1) },
                onMainMenu = onExitToMenu
            )
        } else if (snap.isDefeat) {
            DefeatModal(
                level = snap.level,
                headshots = snap.headshots,
                onRetry = onRestartLevel,
                onMainMenu = onExitToMenu
            )
        }
    }
}

@Composable
private fun MovementJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val radiusPx = 115f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(134.dp)
            .clip(CircleShape)
            .background(TacticalObsidian.copy(alpha = 0.55f))
            .border(2.dp, TacticalBorder, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val diff = change.position - center
                        val dist = sqrt(diff.x * diff.x + diff.y * diff.y)
                        val clamped = if (dist > radiusPx) {
                            Offset(diff.x / dist * radiusPx, diff.y / dist * radiusPx)
                        } else {
                            diff
                        }
                        knobOffset = clamped
                        // +Y up on screen = forward (+1f)
                        onMove(clamped.x / radiusPx, -clamped.y / radiusPx)
                        change.consume()
                    }
                    knobOffset = Offset.Zero
                    onMove(0f, 0f)
                }
            }
            .testTag("movement_joystick")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = TacticalBorder.copy(alpha = 0.5f),
                radius = size.minDimension * 0.34f,
                center = c,
                style = Stroke(width = 1.5f)
            )
            drawCircle(
                color = TacticalAmber.copy(alpha = 0.88f),
                radius = 24.dp.toPx(),
                center = c + knobOffset
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.7f),
                radius = 24.dp.toPx(),
                center = c + knobOffset,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun TacticalCircleButton(
    size: Dp,
    label: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    isActive: Boolean = false,
    iconContent: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (isActive) accent else TacticalObsidian.copy(alpha = 0.78f))
            .border(1.5.dp, accent.copy(alpha = 0.85f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        verticalArrangement = Arrangement.Center
    ) {
        iconContent()
        Text(
            text = subLabel ?: label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            color = if (isActive) TacticalObsidian else TacticalTextPrimary
        )
    }
}

@Composable
private fun CrosshairReticle(
    isAiming: Boolean,
    hitmarkerAlpha: Float,
    hitmarkerIsHeadshot: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(48.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val gap = if (isAiming) 5f else 11f
        val arm = if (isAiming) 11f else 18f
        val color = if (isAiming) TacticalAmber else Color.White.copy(alpha = 0.9f)

        drawCircle(color = color, radius = 2.5f, center = Offset(cx, cy))
        drawLine(color, Offset(cx - arm, cy), Offset(cx - gap, cy), strokeWidth = 2.2f)
        drawLine(color, Offset(cx + gap, cy), Offset(cx + arm, cy), strokeWidth = 2.2f)
        drawLine(color, Offset(cx, cy - arm), Offset(cx, cy - gap), strokeWidth = 2.2f)
        drawLine(color, Offset(cx, cy + gap), Offset(cx, cy + arm), strokeWidth = 2.2f)

        if (hitmarkerAlpha > 0.05f) {
            val hmColor = (if (hitmarkerIsHeadshot) TacticalCrimson else Color.White).copy(alpha = hitmarkerAlpha)
            val d1 = 7f
            val d2 = 19f
            drawLine(hmColor, Offset(cx - d2, cy - d2), Offset(cx - d1, cy - d1), strokeWidth = 3.5f)
            drawLine(hmColor, Offset(cx + d1, cy - d1), Offset(cx + d2, cy - d2), strokeWidth = 3.5f)
            drawLine(hmColor, Offset(cx - d2, cy + d2), Offset(cx - d1, cy + d1), strokeWidth = 3.5f)
            drawLine(hmColor, Offset(cx + d1, cy + d1), Offset(cx + d2, cy + d2), strokeWidth = 3.5f)
        }
    }
}

@Composable
private fun SniperScopeOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.42f

        // Dark scope vignette border
        drawCircle(
            color = Color.Black.copy(alpha = 0.94f),
            radius = size.maxDimension,
            center = Offset(cx, cy),
            style = Stroke(width = (size.maxDimension - radius) * 2f)
        )
        drawCircle(
            color = TacticalCyan.copy(alpha = 0.5f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 3f)
        )
        // Mildot crosshair lines
        drawLine(Color.Black, Offset(cx - radius, cy), Offset(cx + radius, cy), strokeWidth = 2f)
        drawLine(Color.Black, Offset(cx, cy - radius), Offset(cx, cy + radius), strokeWidth = 2f)
        drawCircle(TacticalCrimson, radius = 3.5f, center = Offset(cx, cy))
    }
}

@Composable
private fun PauseModal(
    settings: GameSettings,
    onResume: () -> Unit,
    onUpdateSettings: (GameSettings) -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalObsidian.copy(alpha = 0.78f))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(380.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(TacticalSlate)
                .border(1.5.dp, TacticalAmber, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Text(
                text = "OPERATION PAUSED",
                fontFamily = ChakraPetchFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = TacticalAmber
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("LOOK SENSITIVITY", fontFamily = RajdhaniFamily, color = TacticalTextMuted)
                Text(
                    text = String.format("%.1fx", settings.sensitivity),
                    fontFamily = JetBrainsMonoFamily,
                    color = TacticalCyan
                )
            }
            Slider(
                value = settings.sensitivity,
                onValueChange = { onUpdateSettings(settings.copy(sensitivity = it)) },
                valueRange = 0.3f..2.5f,
                colors = SliderDefaults.colors(thumbColor = TacticalAmber, activeTrackColor = TacticalAmber)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ENVIRONMENT", fontFamily = RajdhaniFamily, color = TacticalTextMuted)
                OutlinedButton(
                    onClick = {
                        val next = if (settings.environmentTime == EnvironmentTime.DAY) {
                            EnvironmentTime.NIGHT
                        } else {
                            EnvironmentTime.DAY
                        }
                        onUpdateSettings(settings.copy(environmentTime = next))
                    }
                ) {
                    Text(settings.environmentTime.label, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onResume,
                colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = TacticalObsidian),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button")
            ) {
                Text("RESUME", fontFamily = ChakraPetchFamily, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("RESTART", fontFamily = ChakraPetchFamily)
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("MAIN MENU", fontFamily = ChakraPetchFamily)
                }
            }
        }
    }
}

@Composable
private fun VictoryModal(
    level: Int,
    summary: VictorySummary?,
    onNextLevel: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalObsidian.copy(alpha = 0.84f))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(410.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(TacticalSlate)
                .border(2.dp, TacticalEmerald, RoundedCornerShape(16.dp))
                .padding(22.dp)
        ) {
            Text(
                text = "SECTOR SECURED",
                fontFamily = ChakraPetchFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = TacticalEmerald
            )
            Text(
                text = "LEVEL $level COMPLETE",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 13.sp,
                color = TacticalTextMuted
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (summary != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBadge("HEADSHOTS", "${summary.headshots}", TacticalAmber)
                    StatBadge("ELIMINATED", "${summary.kills}", TacticalCyan)
                    StatBadge("CREDITS", "+${summary.creditsEarned}", TacticalGold)
                }

                if (summary.newlyUnlockedWeapons.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(TacticalAmber.copy(alpha = 0.18f))
                            .border(1.dp, TacticalAmber, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "WEAPON UNLOCKED: ${summary.newlyUnlockedWeapons.joinToString { it.displayName }}",
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = TacticalGold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("MAIN MENU", fontFamily = ChakraPetchFamily)
                }
                Button(
                    onClick = onNextLevel,
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = TacticalObsidian),
                    modifier = Modifier.weight(1.4f).height(48.dp).testTag("next_level_button")
                ) {
                    Text("NEXT LEVEL (${level + 1})", fontFamily = ChakraPetchFamily, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DefeatModal(
    level: Int,
    headshots: Int,
    onRetry: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalObsidian.copy(alpha = 0.85f))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(360.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(TacticalSlate)
                .border(2.dp, TacticalCrimson, RoundedCornerShape(16.dp))
                .padding(22.dp)
        ) {
            Text(
                text = "OPERATOR DOWN",
                fontFamily = ChakraPetchFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 25.sp,
                color = TacticalCrimson
            )
            Text(
                text = "LEVEL $level • $headshots HEADSHOTS",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                color = TacticalTextMuted
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("MAIN MENU", fontFamily = ChakraPetchFamily)
                }
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = TacticalObsidian),
                    modifier = Modifier.weight(1.2f).height(48.dp).testTag("retry_button")
                ) {
                    Text("RETRY", fontFamily = ChakraPetchFamily, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = color)
        Text(text = label, fontFamily = RajdhaniFamily, fontSize = 11.sp, color = TacticalTextMuted)
    }
}
