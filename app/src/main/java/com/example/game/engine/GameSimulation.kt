package com.example.game.engine

import com.example.audio.SoundEngine
import com.example.data.EnvironmentTime
import com.example.data.GameSettings
import com.example.data.PlayerProgress
import com.example.data.WeaponType
import com.example.data.enemyCountForLevel
import com.example.data.isBossLevel
import com.example.game.map.BoxCollider
import com.example.game.map.UrbanWorldMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class EnemyAiState {
    PATROL,
    CHASE,
    ATTACK
}

data class EnemyEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float,
    val isBoss: Boolean,
    val outfitVariant: Int,
    var hp: Int,
    val maxHp: Int,
    var alive: Boolean = true,
    var state: EnemyAiState = EnemyAiState.PATROL,
    var walkPhase: Float = 0f,
    var patrolAngle: Float = 0f,
    var aiTimer: Float = 0f,
    var fireCooldown: Float = 1.0f,
    var hitFlashTimer: Float = 0f
) {
    val scale: Float get() = if (isBoss) 1.48f else 1.0f
    val headCenterY: Float get() = y + 1.62f * scale
    val headRadius: Float get() = if (isBoss) 0.40f else 0.28f
    val bodyHalfWidth: Float get() = if (isBoss) 0.60f else 0.40f
    val bodyTopY: Float get() = y + 1.38f * scale
}

data class TracerBolt(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var dx: Float = 0f,
    var dy: Float = 0f,
    var dz: Float = 1f,
    var speed: Float = 95f,
    var life: Float = 0f,
    var isEnemy: Boolean = false
)

data class Particle(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var life: Float = 0f,
    var size: Float = 0.1f,
    var r: Float = 1f,
    var g: Float = 0.2f,
    var b: Float = 0.2f
)

data class MinimapBlip(
    val x: Float,
    val z: Float,
    val isBoss: Boolean
)

data class HudSnapshot(
    val level: Int = 1,
    val isBossOperation: Boolean = false,
    val playerHp: Int = 100,
    val playerMaxHp: Int = 100,
    val playerX: Float = 52.5f,
    val playerZ: Float = 52.5f,
    val playerYaw: Float = 0f,
    val activeSlot: Int = 1,
    val activeWeapon: WeaponType = WeaponType.ASSAULT_RIFLE,
    val secondaryWeapon: WeaponType = WeaponType.PISTOL,
    val magAmmo: Int = 30,
    val reserveAmmo: Int = 180,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isAiming: Boolean = false,
    val isCrouching: Boolean = false,
    val enemiesRemaining: Int = 1,
    val totalLevelEnemies: Int = 1,
    val bossActive: Boolean = false,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 1,
    val headshots: Int = 0,
    val shotsFired: Int = 0,
    val feedbackText: String = "",
    val feedbackIsHeadshot: Boolean = false,
    val feedbackAlpha: Float = 0f,
    val hitmarkerAlpha: Float = 0f,
    val hitmarkerIsHeadshot: Boolean = false,
    val damageFlashAlpha: Float = 0f,
    val isPaused: Boolean = false,
    val isVictory: Boolean = false,
    val isDefeat: Boolean = false,
    val enemyBlips: List<MinimapBlip> = emptyList()
)

class GameSimulation(
    val map: UrbanWorldMap,
    private val soundEngine: SoundEngine
) {
    private val lock = Any()
    private val rng = Random(System.currentTimeMillis())

    @Volatile
    var settings: GameSettings = GameSettings()

    // Player state
    var playerX = 52.5f
    var playerY = 0.2f
    var playerZ = 52.5f
    var playerVy = 0f
    var playerYaw = 0f
    var playerPitch = 0f
    var isGrounded = true
    var isCrouching = false
    var eyeHeight = 1.68f
    var playerHp = 100
    val playerMaxHp = 100

    // Weapon state
    private var slot1Weapon = WeaponType.ASSAULT_RIFLE
    private var slot2Weapon = WeaponType.PISTOL
    private var activeSlot = 1
    private var magAmmo1 = 30
    private var reserveAmmo1 = 180
    private var magAmmo2 = 12
    private var reserveAmmo2 = 84

    private var lastFireTimeMs = 0L
    private var isReloading = false
    private var reloadStartMs = 0L
    private var isAiming = false
    private var firingHeld = false
    private var singleFirePending = false
    var recoilOffset = 0f
    var muzzleFlash = 0f
    var walkBobPhase = 0f

    // Input state
    private var joyX = 0f
    private var joyY = 0f

    // Level & Enemies
    private var currentLevel = 1
    private var totalLevelEnemies = 1
    private var remainingQueuedSpawns = 0
    private var headshots = 0
    private var kills = 0
    private var shotsFired = 0
    private var isPaused = false
    private var isVictory = false
    private var isDefeat = false

    val enemies = ArrayList<EnemyEntity>(24)
    private var nextEnemyId = 1
    val tracers = Array(48) { TracerBolt() }
    val particles = Array(128) { Particle() }

    // Feedback timers
    private var feedbackText = ""
    private var feedbackIsHeadshot = false
    private var feedbackTimer = 0f
    private var hitmarkerTimer = 0f
    private var hitmarkerIsHeadshot = false
    private var damageFlashTimer = 0f

    // Callbacks
    var onLevelCompleted: ((level: Int, kills: Int, headshots: Int, credits: Int) -> Unit)? = null
    private var victoryNotified = false

    fun startLevel(level: Int, progress: PlayerProgress, currentSettings: GameSettings) {
        synchronized(lock) {
            settings = currentSettings
            currentLevel = level.coerceAtLeast(1)
            slot1Weapon = progress.slot1Weapon
            slot2Weapon = progress.slot2Weapon
            activeSlot = 1
            magAmmo1 = slot1Weapon.magSize
            reserveAmmo1 = slot1Weapon.reserveMax
            magAmmo2 = slot2Weapon.magSize
            reserveAmmo2 = slot2Weapon.reserveMax

            playerHp = playerMaxHp
            playerVy = 0f
            isGrounded = true
            isCrouching = false
            eyeHeight = 1.68f
            isReloading = false
            isAiming = false
            firingHeld = false
            singleFirePending = false
            recoilOffset = 0f
            muzzleFlash = 0f

            headshots = 0
            kills = 0
            shotsFired = 0
            isPaused = false
            isVictory = false
            isDefeat = false
            victoryNotified = false
            feedbackTimer = 0f
            hitmarkerTimer = 0f
            damageFlashTimer = 0f

            enemies.clear()
            tracers.forEach { it.active = false }
            particles.forEach { it.active = false }

            val bossOp = isBossLevel(currentLevel)
            totalLevelEnemies = enemyCountForLevel(currentLevel)

            if (bossOp) {
                // Position player at South approach outside Boss Arena for immediate confrontation
                playerX = 225f
                playerY = 0.1f
                playerZ = 192f
                playerYaw = 0f // facing +Z into Boss Arena (225, 225)
                playerPitch = 0f

                val bossTier = (currentLevel / 3).coerceAtLeast(1)
                val bossMaxHp = 420 + bossTier * 210
                val arenaCenter = map.bossArenaCenter
                enemies.add(
                    EnemyEntity(
                        id = nextEnemyId++,
                        x = arenaCenter.x,
                        y = arenaCenter.y,
                        z = arenaCenter.z,
                        yaw = PI.toFloat(),
                        isBoss = true,
                        outfitVariant = 3,
                        hp = bossMaxHp,
                        maxHp = bossMaxHp,
                        state = EnemyAiState.CHASE
                    )
                )
                // Add escort guards on higher boss tiers
                val escorts = (totalLevelEnemies - 1).coerceAtLeast(0)
                for (i in 0 until escorts) {
                    val sp = map.bossArenaSpawns[(i + 1) % map.bossArenaSpawns.size]
                    enemies.add(
                        EnemyEntity(
                            id = nextEnemyId++,
                            x = sp.x,
                            y = sp.y,
                            z = sp.z,
                            yaw = PI.toFloat(),
                            isBoss = false,
                            outfitVariant = i % 3,
                            hp = 100,
                            maxHp = 100,
                            state = EnemyAiState.PATROL,
                            patrolAngle = rng.nextFloat() * 6.28f
                        )
                    )
                }
                remainingQueuedSpawns = 0
                showFeedback("BOSS OPERATION — HEADSHOTS ONLY!", isHeadshot = true)
            } else {
                // Rotate starting city sector based on level so every mission feels fresh across the 500m map
                val sectorOffset = ((currentLevel - 1) % 4)
                val startPositions = listOf(
                    Triple(52.5f, 0.1f, 52.5f),
                    Triple(152.5f, 0.1f, 102.5f),
                    Triple(352.5f, 0.1f, 152.5f),
                    Triple(102.5f, 0.1f, 352.5f)
                )
                val sp = startPositions[sectorOffset]
                playerX = sp.first
                playerY = sp.second
                playerZ = sp.third
                playerYaw = 0f
                playerPitch = 0f

                val initialWave = totalLevelEnemies.coerceAtMost(12)
                remainingQueuedSpawns = (totalLevelEnemies - initialWave).coerceAtLeast(0)
                for (i in 0 until initialWave) {
                    spawnNormalEnemyNearPlayer(minDist = 26f, maxDist = 85f, index = i)
                }
                showFeedback("LEVEL $currentLevel — ELIMINATE $totalLevelEnemies HOSTILES (HEADSHOTS ONLY)", isHeadshot = false)
            }
        }
    }

    private fun spawnNormalEnemyNearPlayer(minDist: Float, maxDist: Float, index: Int) {
        val candidates = (map.streetSpawns + map.rooftopSpawns).filter { s ->
            val dx = s.x - playerX
            val dz = s.z - playerZ
            val d = sqrt(dx * dx + dz * dz)
            d in minDist..maxDist
        }
        val chosen = if (candidates.isNotEmpty()) {
            candidates[rng.nextInt(candidates.size)]
        } else {
            map.streetSpawns[rng.nextInt(map.streetSpawns.size)]
        }
        enemies.add(
            EnemyEntity(
                id = nextEnemyId++,
                x = chosen.x,
                y = chosen.y,
                z = chosen.z,
                yaw = rng.nextFloat() * 6.28f,
                isBoss = false,
                outfitVariant = index % 3,
                hp = 100,
                maxHp = 100,
                state = EnemyAiState.PATROL,
                patrolAngle = rng.nextFloat() * 6.28f
            )
        )
    }

    fun setJoystick(jx: Float, jy: Float) {
        joyX = jx.coerceIn(-1f, 1f)
        joyY = jy.coerceIn(-1f, 1f)
    }

    fun addLookDelta(dx: Float, dy: Float) {
        synchronized(lock) {
            if (isPaused || isVictory || isDefeat) return
            val aimScale = if (isAiming) 0.55f else 1.0f
            val sens = 0.0042f * settings.sensitivity * aimScale
            playerYaw += dx * sens
            val ySign = if (settings.invertY) 1f else -1f
            playerPitch = (playerPitch + dy * sens * ySign).coerceIn(-1.35f, 1.35f)
        }
    }

    fun setFiring(active: Boolean) {
        synchronized(lock) {
            if (active && !firingHeld) {
                singleFirePending = true
            }
            firingHeld = active
        }
    }

    fun toggleAim() {
        synchronized(lock) {
            if (!isPaused && !isVictory && !isDefeat) {
                isAiming = !isAiming
            }
        }
    }

    fun triggerJump() {
        synchronized(lock) {
            if (!isPaused && !isVictory && !isDefeat && isGrounded) {
                playerVy = 8.6f
                isGrounded = false
                isCrouching = false
            }
        }
    }

    fun toggleCrouch() {
        synchronized(lock) {
            if (!isPaused && !isVictory && !isDefeat) {
                isCrouching = !isCrouching
            }
        }
    }

    fun triggerReload() {
        synchronized(lock) {
            if (isPaused || isVictory || isDefeat || isReloading) return
            val weapon = currentWeapon()
            val mag = currentMag()
            val reserve = currentReserve()
            if (mag < weapon.magSize && reserve > 0) {
                isReloading = true
                isAiming = false
                reloadStartMs = System.currentTimeMillis()
                soundEngine.playReload()
            }
        }
    }

    fun triggerSwapWeapon() {
        synchronized(lock) {
            if (isPaused || isVictory || isDefeat) return
            activeSlot = if (activeSlot == 1) 2 else 1
            isReloading = false
            isAiming = false
            soundEngine.playReload()
        }
    }

    fun setPaused(paused: Boolean) {
        synchronized(lock) {
            isPaused = paused
            if (paused) {
                firingHeld = false
                joyX = 0f
                joyY = 0f
            }
        }
    }

    fun step(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        synchronized(lock) {
            if (isPaused || isVictory || isDefeat) return

            val nowMs = System.currentTimeMillis()

            // Smooth crouch eye height
            val targetEye = if (isCrouching) 1.02f else 1.68f
            eyeHeight += (targetEye - eyeHeight) * (dt * 12f).coerceAtMost(1f)

            // Decay visual timers
            recoilOffset = (recoilOffset - dt * 4.5f).coerceAtLeast(0f)
            muzzleFlash = (muzzleFlash - dt * 16f).coerceAtLeast(0f)
            feedbackTimer = (feedbackTimer - dt).coerceAtLeast(0f)
            hitmarkerTimer = (hitmarkerTimer - dt).coerceAtLeast(0f)
            damageFlashTimer = (damageFlashTimer - dt * 2.2f).coerceAtLeast(0f)

            // Check reload completion
            if (isReloading) {
                val weapon = currentWeapon()
                if (nowMs - reloadStartMs >= weapon.reloadDurationMs) {
                    completeReload()
                }
            }

            updatePlayerMovement(dt)
            handlePlayerFiring(nowMs)
            updateEnemies(dt, nowMs)
            updateTracers(dt)
            updateParticles(dt)
        }
    }

    private fun updatePlayerMovement(dt: Float) {
        val speedBase = when {
            isCrouching -> 3.6f
            isAiming -> 4.3f
            (joyX * joyX + joyY * joyY) > 0.72f -> 8.2f // outer joystick ring sprint
            else -> 6.0f
        }

        // Forward vector in XZ plane from playerYaw (yaw=0 looks toward +Z)
        val fwdX = sin(playerYaw)
        val fwdZ = cos(playerYaw)
        val rightX = -cos(playerYaw)
        val rightZ = sin(playerYaw)

        // joyY: up on joystick is negative screen Y -> caller passes +forward in joyY
        val moveX = (fwdX * joyY + rightX * joyX) * speedBase * dt
        val moveZ = (fwdZ * joyY + rightZ * joyX) * speedBase * dt

        val radius = 0.42f
        val colliders = map.queryNearbyColliders(playerX, playerZ, 8f, includeProps = true)

        // Move X with wall sliding
        val tryX = (playerX + moveX).coerceIn(1.2f, map.mapSize - 1.2f)
        if (!collidesHorizontally(tryX, playerY, playerZ, radius, colliders)) {
            playerX = tryX
        }
        // Move Z with wall sliding
        val tryZ = (playerZ + moveZ).coerceIn(1.2f, map.mapSize - 1.2f)
        if (!collidesHorizontally(playerX, playerY, tryZ, radius, colliders)) {
            playerZ = tryZ
        }

        // Walk bob & footsteps
        val movingMag = sqrt(moveX * moveX + moveZ * moveZ)
        if (isGrounded && movingMag > 0.01f) {
            walkBobPhase += dt * (if (speedBase > 7f) 13f else 9f)
            soundEngine.playFootstep()
        }

        // Vertical physics + stairs/ramps/rooftops floor support
        playerVy -= 22f * dt
        val nextY = playerY + playerVy * dt
        val floorY = computeSupportFloorY(playerX, playerY, playerZ, radius, colliders)

        if (nextY <= floorY) {
            playerY = floorY
            playerVy = 0f
            isGrounded = true
        } else {
            playerY = nextY
            isGrounded = false
        }
    }

    private fun collidesHorizontally(
        x: Float,
        feetY: Float,
        z: Float,
        radius: Float,
        colliders: List<BoxCollider>
    ): Boolean {
        val playerHeadY = feetY + eyeHeight + 0.15f
        val stepTolerance = 0.45f
        for (b in colliders) {
            if (b.maxY <= feetY + stepTolerance) continue // can step over low curb/sidewalk
            if (b.minY >= playerHeadY) continue // under ceiling/overhang
            if (b.containsXZ(x, z, radius)) {
                return true
            }
        }
        return false
    }

    private fun computeSupportFloorY(
        x: Float,
        feetY: Float,
        z: Float,
        radius: Float,
        colliders: List<BoxCollider>
    ): Float {
        var highest = 0f
        // Check stair ramps
        val ramps = map.queryNearbyRamps(x, z, 4f)
        for (r in ramps) {
            val ry = r.sampleHeight(x, z)
            if (ry != null && ry <= feetY + 0.85f && ry > highest) {
                highest = ry
            }
        }
        // Check floor slabs, cars, containers, roofs
        for (b in colliders) {
            if (b.containsXZ(x, z, radius * 0.7f)) {
                if (b.maxY <= feetY + 0.6f && b.maxY > highest) {
                    highest = b.maxY
                }
            }
        }
        return highest
    }

    private fun handlePlayerFiring(nowMs: Long) {
        if (isReloading) {
            singleFirePending = false
            return
        }
        val weapon = currentWeapon()
        val wantsShot = if (weapon.isAutomatic) firingHeld else singleFirePending
        if (!wantsShot) return
        singleFirePending = false

        if (nowMs - lastFireTimeMs < weapon.fireIntervalMs) return

        val mag = currentMag()
        if (mag <= 0) {
            triggerReload()
            return
        }

        lastFireTimeMs = nowMs
        setCurrentMag(mag - 1)
        shotsFired++
        soundEngine.playWeaponShot(weapon)
        recoilOffset = (recoilOffset + if (weapon == WeaponType.SNIPER_RIFLE) 1.0f else 0.35f).coerceAtMost(1.2f)
        muzzleFlash = 1.0f

        val camX = playerX
        val camY = playerY + eyeHeight
        val camZ = playerZ
        val spreadScale = if (isAiming) 0.3f else 1.0f

        for (p in 0 until weapon.pelletCount) {
            val sx = (rng.nextFloat() - 0.5f) * weapon.baseSpread * spreadScale
            val sy = (rng.nextFloat() - 0.5f) * weapon.baseSpread * spreadScale
            val sz = (rng.nextFloat() - 0.5f) * weapon.baseSpread * spreadScale

            val cosPitch = cos(playerPitch)
            var dx = sin(playerYaw) * cosPitch + sx
            var dy = sin(playerPitch) + sy
            var dz = cos(playerYaw) * cosPitch + sz
            val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.0001f)
            dx /= len; dy /= len; dz /= len

            performShotRaycast(camX, camY, camZ, dx, dy, dz, weapon, p == 0)
        }

        if (currentMag() == 0 && currentReserve() > 0) {
            triggerReload()
        }
    }

    private fun performShotRaycast(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        weapon: WeaponType,
        spawnVisualTracer: Boolean
    ) {
        val wallDist = map.raycastStatic(ox, oy, oz, dx, dy, dz, weapon.rangeMeters, includeProps = true)

        var bestEnemy: EnemyEntity? = null
        var bestT = wallDist
        var hitWasHead = false

        for (e in enemies) {
            if (!e.alive) continue

            // 1. Test Head Sphere Hitbox
            val tHead = intersectRaySphere(
                ox, oy, oz, dx, dy, dz,
                e.x, e.headCenterY, e.z,
                e.headRadius
            )
            if (tHead < bestT) {
                bestT = tHead
                bestEnemy = e
                hitWasHead = true
            }

            // 2. Test Body Box Hitbox (torso/legs)
            val bodyBox = BoxCollider(
                e.x - e.bodyHalfWidth, e.y + 0.05f, e.z - e.bodyHalfWidth,
                e.x + e.bodyHalfWidth, e.bodyTopY, e.z + e.bodyHalfWidth
            )
            val tBody = UrbanWorldMap.intersectRayBox(ox, oy, oz, dx, dy, dz, bodyBox)
            if (tBody < bestT && tBody < tHead) {
                bestT = tBody
                bestEnemy = e
                hitWasHead = false
            }
        }

        if (spawnVisualTracer) {
            spawnTracer(ox + dx * 0.6f, oy - 0.1f + dy * 0.6f, oz + dz * 0.6f, dx, dy, dz, isEnemy = false)
        }

        val hitX = ox + dx * bestT
        val hitY = oy + dy * bestT
        val hitZ = oz + dz * bestT

        if (bestEnemy != null) {
            if (hitWasHead) {
                // HEADSHOT HIT!
                soundEngine.playHeadshot()
                hitmarkerTimer = 0.25f
                hitmarkerIsHeadshot = true
                bestEnemy.hitFlashTimer = 0.18f
                spawnParticleBurst(hitX, hitY, hitZ, count = 14, r = 1f, g = 0.18f, b = 0.12f)

                if (bestEnemy.isBoss) {
                    val dmg = weapon.bossHeadshotDamage
                    bestEnemy.hp = (bestEnemy.hp - dmg).coerceAtLeast(0)
                    bestEnemy.state = EnemyAiState.CHASE
                    if (bestEnemy.hp <= 0) {
                        eliminateEnemy(bestEnemy, isHeadshot = true)
                    } else {
                        showFeedback("BOSS HEADSHOT! -$dmg HP (${bestEnemy.hp}/${bestEnemy.maxHp})", isHeadshot = true)
                    }
                } else {
                    eliminateEnemy(bestEnemy, isHeadshot = true)
                }
            } else {
                // BODY SHOT — DOES NOT ELIMINATE!
                soundEngine.playArmorPing()
                hitmarkerTimer = 0.16f
                hitmarkerIsHeadshot = false
                bestEnemy.state = EnemyAiState.CHASE
                bestEnemy.hitFlashTimer = 0.12f
                spawnParticleBurst(hitX, hitY, hitZ, count = 6, r = 1f, g = 0.78f, b = 0.25f)
                showFeedback("ARMOR HIT — HEADSHOTS ONLY!", isHeadshot = false)
            }
        } else if (wallDist < weapon.rangeMeters) {
            // Wall spark impact
            spawnParticleBurst(hitX, hitY, hitZ, count = 4, r = 0.85f, g = 0.82f, b = 0.75f)
        }
    }

    private fun eliminateEnemy(enemy: EnemyEntity, isHeadshot: Boolean) {
        if (!enemy.alive) return
        enemy.alive = false
        kills++
        if (isHeadshot) headshots++

        showFeedback(
            if (enemy.isBoss) "BOSS ELIMINATED! OPERATION COMPLETE" else "HEADSHOT! ELIMINATED ($kills/$totalLevelEnemies)",
            isHeadshot = true
        )

        // Reinforce queued wave enemies for ultra-high infinite levels
        if (remainingQueuedSpawns > 0) {
            remainingQueuedSpawns--
            spawnNormalEnemyNearPlayer(minDist = 30f, maxDist = 90f, index = kills + remainingQueuedSpawns)
            // Replenish a bit of reserve ammo on kills during long infinite levels
            reserveAmmo1 = (reserveAmmo1 + 15).coerceAtMost(slot1Weapon.reserveMax)
            reserveAmmo2 = (reserveAmmo2 + 8).coerceAtMost(slot2Weapon.reserveMax)
        }

        val anyAlive = enemies.any { it.alive }
        if (!anyAlive && remainingQueuedSpawns == 0 && !victoryNotified) {
            isVictory = true
            victoryNotified = true
            soundEngine.playVictory()
            val creditsEarned = 100 + currentLevel * 35 + headshots * 10 + if (isBossLevel(currentLevel)) 200 else 0
            onLevelCompleted?.invoke(currentLevel, kills, headshots, creditsEarned)
        }
    }

    private fun updateEnemies(dt: Float, nowMs: Long) {
        val difficultyScale = (1f + currentLevel * 0.04f).coerceAtMost(2.2f)
        for (e in enemies) {
            if (!e.alive) continue
            e.hitFlashTimer = (e.hitFlashTimer - dt).coerceAtLeast(0f)

            val dx = playerX - e.x
            val dz = playerZ - e.z
            val dy = (playerY + eyeHeight * 0.8f) - (e.y + 1.4f * e.scale)
            val distXZ = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            val dist3D = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)

            // Line-of-sight check when within 85m
            var hasLos = false
            if (distXZ < 85f) {
                val rdx = dx / dist3D
                val rdy = dy / dist3D
                val rdz = dz / dist3D
                val wallT = map.raycastStatic(e.x, e.y + 1.4f * e.scale, e.z, rdx, rdy, rdz, dist3D, includeProps = false)
                hasLos = wallT >= dist3D - 1.2f
            }

            if (hasLos && distXZ < 68f) {
                e.state = if (distXZ < 28f) EnemyAiState.ATTACK else EnemyAiState.CHASE
            } else if (e.state == EnemyAiState.ATTACK && distXZ > 34f) {
                e.state = EnemyAiState.CHASE
            }

            val speed = (if (e.isBoss) 3.4f else 3.8f) * (0.95f + difficultyScale * 0.1f)
            var moveDirX = 0f
            var moveDirZ = 0f

            when (e.state) {
                EnemyAiState.PATROL -> {
                    e.aiTimer -= dt
                    if (e.aiTimer <= 0f) {
                        // Gently bias patrol toward player sector so enemies don't wander across 500m forever
                        val toPlayerYaw = atan2(dx, dz)
                        e.patrolAngle = toPlayerYaw + (rng.nextFloat() - 0.5f) * 1.4f
                        e.aiTimer = 2.5f + rng.nextFloat() * 2.5f
                    }
                    moveDirX = sin(e.patrolAngle)
                    moveDirZ = cos(e.patrolAngle)
                    e.yaw = e.patrolAngle
                }
                EnemyAiState.CHASE -> {
                    val toPlayerYaw = atan2(dx, dz)
                    e.yaw = toPlayerYaw
                    moveDirX = dx / distXZ
                    moveDirZ = dz / distXZ
                }
                EnemyAiState.ATTACK -> {
                    e.yaw = atan2(dx, dz)
                    // Strafe slightly if very close, or advance slowly if far
                    if (distXZ > 16f && !hasLos) {
                        moveDirX = dx / distXZ
                        moveDirZ = dz / distXZ
                    }
                    e.fireCooldown -= dt
                    if (e.fireCooldown <= 0f && hasLos) {
                        e.fireCooldown = if (e.isBoss) {
                            (0.65f / difficultyScale).coerceAtLeast(0.35f)
                        } else {
                            (1.35f / difficultyScale).coerceAtLeast(0.65f)
                        }
                        fireEnemyShot(e, dx, dy, dz, dist3D, difficultyScale)
                    }
                }
            }

            if (moveDirX != 0f || moveDirZ != 0f) {
                val stepDist = speed * dt
                val cols = map.queryNearbyColliders(e.x, e.z, 6f, includeProps = true)
                val nextX = (e.x + moveDirX * stepDist).coerceIn(2f, map.mapSize - 2f)
                val nextZ = (e.z + moveDirZ * stepDist).coerceIn(2f, map.mapSize - 2f)
                var moved = false
                if (!collidesHorizontally(nextX, e.y, e.z, 0.55f * e.scale, cols)) {
                    e.x = nextX
                    moved = true
                }
                if (!collidesHorizontally(e.x, e.y, nextZ, 0.55f * e.scale, cols)) {
                    e.z = nextZ
                    moved = true
                }
                if (!moved && e.state == EnemyAiState.PATROL) {
                    e.patrolAngle += 1.6f
                }
                if (moved) {
                    e.walkPhase += dt * 7.5f
                }
            }
        }
    }

    private fun fireEnemyShot(
        e: EnemyEntity,
        dx: Float, dy: Float, dz: Float,
        dist3D: Float,
        difficultyScale: Float
    ) {
        soundEngine.playEnemyShot()
        val spread = if (e.isBoss) 0.08f else 0.11f
        val rdx = dx / dist3D + (rng.nextFloat() - 0.5f) * spread
        val rdy = dy / dist3D + (rng.nextFloat() - 0.5f) * spread * 0.5f
        val rdz = dz / dist3D + (rng.nextFloat() - 0.5f) * spread
        val len = sqrt(rdx * rdx + rdy * rdy + rdz * rdz).coerceAtLeast(0.001f)

        spawnTracer(e.x, e.y + 1.4f * e.scale, e.z, rdx / len, rdy / len, rdz / len, isEnemy = true)

        // Hit chance scales reasonably with distance & crouch cover
        val crouchMod = if (isCrouching) 0.72f else 1.0f
        val hitProb = ((1f - dist3D / 60f).coerceIn(0.18f, 0.65f)) * crouchMod * (0.75f + difficultyScale * 0.12f)
        if (rng.nextFloat() < hitProb) {
            val dmg = if (e.isBoss) (10 + currentLevel / 3 * 2).coerceAtMost(22) else (6 + currentLevel / 4).coerceAtMost(14)
            playerHp = (playerHp - dmg).coerceAtLeast(0)
            damageFlashTimer = 1.0f
            soundEngine.playPlayerHit()
            if (playerHp <= 0) {
                isDefeat = true
                showFeedback("OPERATOR DOWN — MISSION FAILED", isHeadshot = false)
            }
        }
    }

    private fun updateTracers(dt: Float) {
        for (t in tracers) {
            if (!t.active) continue
            t.x += t.dx * t.speed * dt
            t.y += t.dy * t.speed * dt
            t.z += t.dz * t.speed * dt
            t.life -= dt
            if (t.life <= 0f || t.y < 0f) {
                t.active = false
            }
        }
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.vy -= 12f * dt
            p.life -= dt
            if (p.life <= 0f) p.active = false
        }
    }

    private fun spawnTracer(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, isEnemy: Boolean) {
        for (t in tracers) {
            if (!t.active) {
                t.active = true
                t.x = ox; t.y = oy; t.z = oz
                t.dx = dx; t.dy = dy; t.dz = dz
                t.speed = if (isEnemy) 48f else 120f
                t.life = 0.45f
                t.isEnemy = isEnemy
                return
            }
        }
    }

    private fun spawnParticleBurst(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        val maxAllowed = settings.graphicsQuality.maxParticles
        var spawned = 0
        for (i in 0 until maxAllowed.coerceAtMost(particles.size)) {
            val p = particles[i]
            if (!p.active) {
                p.active = true
                p.x = x; p.y = y; p.z = z
                p.vx = (rng.nextFloat() - 0.5f) * 5.5f
                p.vy = rng.nextFloat() * 4.5f + 1.0f
                p.vz = (rng.nextFloat() - 0.5f) * 5.5f
                p.life = 0.35f + rng.nextFloat() * 0.25f
                p.size = 0.09f + rng.nextFloat() * 0.08f
                p.r = r; p.g = g; p.b = b
                spawned++
                if (spawned >= count) return
            }
        }
    }

    private fun showFeedback(text: String, isHeadshot: Boolean) {
        feedbackText = text
        feedbackIsHeadshot = isHeadshot
        feedbackTimer = 1.8f
    }

    private fun completeReload() {
        val weapon = currentWeapon()
        val mag = currentMag()
        val reserve = currentReserve()
        val needed = (weapon.magSize - mag).coerceAtMost(reserve)
        setCurrentMag(mag + needed)
        setCurrentReserve(reserve - needed)
        isReloading = false
    }

    fun currentWeapon(): WeaponType = if (activeSlot == 1) slot1Weapon else slot2Weapon
    private fun secondaryWeapon(): WeaponType = if (activeSlot == 1) slot2Weapon else slot1Weapon
    private fun currentMag(): Int = if (activeSlot == 1) magAmmo1 else magAmmo2
    private fun currentReserve(): Int = if (activeSlot == 1) reserveAmmo1 else reserveAmmo2
    private fun setCurrentMag(v: Int) { if (activeSlot == 1) magAmmo1 = v else magAmmo2 = v }
    private fun setCurrentReserve(v: Int) { if (activeSlot == 1) reserveAmmo1 = v else reserveAmmo2 = v }

    fun getReloadAnimProgress(): Float {
        if (!isReloading) return 0f
        val elapsed = System.currentTimeMillis() - reloadStartMs
        return (elapsed.toFloat() / currentWeapon().reloadDurationMs).coerceIn(0f, 1f)
    }

    fun snapshot(): HudSnapshot {
        synchronized(lock) {
            val boss = enemies.firstOrNull { it.isBoss && it.alive }
            val aliveList = enemies.filter { it.alive }
            val remainingCount = aliveList.size + remainingQueuedSpawns
            val reloadProg = getReloadAnimProgress()

            return HudSnapshot(
                level = currentLevel,
                isBossOperation = isBossLevel(currentLevel),
                playerHp = playerHp,
                playerMaxHp = playerMaxHp,
                playerX = playerX,
                playerZ = playerZ,
                playerYaw = playerYaw,
                activeSlot = activeSlot,
                activeWeapon = currentWeapon(),
                secondaryWeapon = secondaryWeapon(),
                magAmmo = currentMag(),
                reserveAmmo = currentReserve(),
                isReloading = isReloading,
                reloadProgress = reloadProg,
                isAiming = isAiming,
                isCrouching = isCrouching,
                enemiesRemaining = remainingCount,
                totalLevelEnemies = totalLevelEnemies,
                bossActive = boss != null,
                bossHp = boss?.hp ?: 0,
                bossMaxHp = boss?.maxHp ?: 1,
                headshots = headshots,
                shotsFired = shotsFired,
                feedbackText = feedbackText,
                feedbackIsHeadshot = feedbackIsHeadshot,
                feedbackAlpha = (feedbackTimer / 0.5f).coerceIn(0f, 1f),
                hitmarkerAlpha = (hitmarkerTimer / 0.2f).coerceIn(0f, 1f),
                hitmarkerIsHeadshot = hitmarkerIsHeadshot,
                damageFlashAlpha = damageFlashTimer.coerceIn(0f, 1f),
                isPaused = isPaused,
                isVictory = isVictory,
                isDefeat = isDefeat,
                enemyBlips = aliveList.map { MinimapBlip(it.x, it.z, it.isBoss) }
            )
        }
    }

    private fun intersectRaySphere(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        cx: Float, cy: Float, cz: Float,
        radius: Float
    ): Float {
        val fx = ox - cx
        val fy = oy - cy
        val fz = oz - cz
        val b = 2f * (fx * dx + fy * dy + fz * dz)
        val c = fx * fx + fy * fy + fz * fz - radius * radius
        val disc = b * b - 4f * c
        if (disc < 0f) return Float.MAX_VALUE
        val sqrtD = sqrt(disc)
        val t1 = (-b - sqrtD) * 0.5f
        val t2 = (-b + sqrtD) * 0.5f
        return when {
            t1 > 0.05f -> t1
            t2 > 0.05f -> t2
            else -> Float.MAX_VALUE
        }
    }
}
