package com.example.game.engine

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.EnvironmentTime
import com.example.data.ReloadStyle
import com.example.data.WeaponType
import com.example.game.map.UrbanMapGenerator
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class UrbanRenderer(
    private val simulation: GameSimulation
) : GLSurfaceView.Renderer {

    private lateinit var shader: ShaderProgram
    private var atlasTexId: Int = 0

    // Static 10x10 city VBO meshes
    private lateinit var cellStaticMeshes: Array<Array<GpuMesh>>
    private lateinit var cellPropMeshes: Array<Array<GpuMesh>>

    // Reusable dynamic primitives
    private lateinit var boxEnemyArmor: GpuMesh
    private lateinit var boxEnemyBoss: GpuMesh
    private lateinit var boxEnemySkin: GpuMesh
    private lateinit var boxMetal: GpuMesh
    private lateinit var boxNeon: GpuMesh
    private lateinit var boxShadow: GpuMesh
    private lateinit var boxParticle: GpuMesh

    // First-person weapon meshes
    private val weaponMeshes = HashMap<WeaponType, GpuMesh>()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16)

    private var surfaceWidth = 1280
    private var surfaceHeight = 720
    private var currentFov = 72f
    private var lastFrameNs = System.nanoTime()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        shader = ShaderProgram()
        atlasTexId = TextureAtlasGenerator.createUrbanAtlasTexture()
        Matrix.setIdentityM(identityMatrix, 0)

        val map = simulation.map
        cellStaticMeshes = Array(map.gridCount) { gx ->
            Array(map.gridCount) { gz ->
                MeshBuilder.uploadStaticFloats(map.cells[gx][gz].staticFloats)
            }
        }
        cellPropMeshes = Array(map.gridCount) { gx ->
            Array(map.gridCount) { gz ->
                MeshBuilder.uploadStaticFloats(map.cells[gx][gz].propFloats)
            }
        }

        boxEnemyArmor = MeshBuilder.buildUnitBoxMesh(13)
        boxEnemyBoss = MeshBuilder.buildUnitBoxMesh(14)
        boxEnemySkin = MeshBuilder.buildUnitBoxMesh(15)
        boxMetal = MeshBuilder.buildUnitBoxMesh(UrbanMapGenerator.TILE_METAL)
        boxNeon = MeshBuilder.buildUnitBoxMesh(UrbanMapGenerator.TILE_NEON, emissive = 1.0f)
        boxShadow = MeshBuilder.buildUnitBoxMesh(UrbanMapGenerator.TILE_ASPHALT)
        boxParticle = MeshBuilder.buildUnitBoxMesh(UrbanMapGenerator.TILE_NEON, emissive = 0.85f)

        WeaponType.entries.forEach { w ->
            weaponMeshes[w] = MeshBuilder.buildFirstPersonWeaponMesh(w)
        }
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs

        // Step simulation at frame rate
        simulation.step(dt)

        val settings = simulation.settings
        val isNight = settings.environmentTime == EnvironmentTime.NIGHT
        val snap = simulation.snapshot()

        // Smooth FOV transition for ADS / Sniper scope
        val targetFov = if (snap.isAiming) snap.activeWeapon.adsFov else 72f
        currentFov += (targetFov - currentFov) * (dt * 14f).coerceAtMost(1f)

        val aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        val drawDist = settings.graphicsQuality.drawDistance
        Matrix.perspectiveM(projMatrix, 0, currentFov, aspect, 0.12f, drawDist)

        // Clear sky + atmospheric fog color
        if (isNight) {
            GLES30.glClearColor(0.04f, 0.06f, 0.11f, 1f)
        } else {
            GLES30.glClearColor(0.46f, 0.62f, 0.80f, 1f)
        }
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        // Camera look matrix
        val camX = simulation.playerX
        val camY = simulation.playerY + simulation.eyeHeight + sin(simulation.walkBobPhase) * 0.03f
        val camZ = simulation.playerZ
        val pitch = (simulation.playerPitch + simulation.recoilOffset * 0.045f).coerceIn(-1.4f, 1.4f)
        val yaw = simulation.playerYaw

        val lookX = camX + sin(yaw) * cos(pitch)
        val lookY = camY + sin(pitch)
        val lookZ = camZ + cos(yaw) * cos(pitch)

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        shader.use()
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, atlasTexId)
        GLES30.glUniform1i(shader.uTexHandle, 0)

        // Lighting uniforms
        if (isNight) {
            GLES30.glUniform3f(shader.uSunDirHandle, -0.4f, 0.75f, 0.5f)
            GLES30.glUniform3f(shader.uSunColorHandle, 0.35f, 0.45f, 0.68f)
            GLES30.glUniform3f(shader.uAmbientColorHandle, 0.24f, 0.28f, 0.38f)
            GLES30.glUniform3f(shader.uFogColorHandle, 0.04f, 0.06f, 0.11f)
        } else {
            GLES30.glUniform3f(shader.uSunDirHandle, 0.55f, 0.82f, 0.35f)
            GLES30.glUniform3f(shader.uSunColorHandle, 0.95f, 0.90f, 0.82f)
            GLES30.glUniform3f(shader.uAmbientColorHandle, 0.45f, 0.48f, 0.54f)
            GLES30.glUniform3f(shader.uFogColorHandle, 0.46f, 0.62f, 0.80f)
        }
        GLES30.glUniform1f(shader.uFogStartHandle, drawDist * 0.42f)
        GLES30.glUniform1f(shader.uFogEndHandle, drawDist * 0.96f)
        GLES30.glUniform3f(shader.uCamPosHandle, camX, camY, camZ)
        GLES30.glUniform4f(shader.uTintColorHandle, 1f, 1f, 1f, 1f)
        GLES30.glUniform1f(shader.uFlashIntensityHandle, simulation.muzzleFlash)

        // 1. Render visible 50m x 50m static city cells (Spatial Culling + LOD Prop Distance)
        val map = simulation.map
        val cellRadius = (drawDist / map.cellSize).toInt() + 1
        val camGx = (camX / map.cellSize).toInt().coerceIn(0, map.gridCount - 1)
        val camGz = (camZ / map.cellSize).toInt().coerceIn(0, map.gridCount - 1)
        val propRange = drawDist * (0.35f + settings.graphicsQuality.propDensity * 0.14f)

        GLES30.glUniformMatrix4fv(shader.uModelHandle, 1, false, identityMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uMvpHandle, 1, false, vpMatrix, 0)

        for (gx in (camGx - cellRadius).coerceAtLeast(0)..(camGx + cellRadius).coerceAtMost(map.gridCount - 1)) {
            for (gz in (camGz - cellRadius).coerceAtLeast(0)..(camGz + cellRadius).coerceAtMost(map.gridCount - 1)) {
                val cellCenterX = (gx + 0.5f) * map.cellSize
                val cellCenterZ = (gz + 0.5f) * map.cellSize
                val dx = cellCenterX - camX
                val dz = cellCenterZ - camZ
                val distSq = dx * dx + dz * dz
                if (distSq > (drawDist + 40f) * (drawDist + 40f)) continue

                cellStaticMeshes[gx][gz].draw()
                if (distSq <= propRange * propRange) {
                    cellPropMeshes[gx][gz].draw()
                }
            }
        }

        // 2. Render bulky articulated 3D enemies & bosses
        renderEnemies(drawDist, settings.graphicsQuality.renderShadows)

        // 3. Render bullet tracers & pooled particles
        renderTracersAndParticles()

        // 4. Render First-Person Hands & Active 3D Weapon in View Space (unless scoped in with Sniper)
        if (!(snap.isAiming && snap.activeWeapon == WeaponType.SNIPER_RIFLE)) {
            renderFirstPersonWeapon(snap)
        }
    }

    private fun renderEnemies(drawDist: Float, renderShadows: Boolean) {
        val camX = simulation.playerX
        val camZ = simulation.playerZ
        val maxDistSq = drawDist * drawDist

        for (e in simulation.enemies) {
            if (!e.alive) continue
            val dx = e.x - camX
            val dz = e.z - camZ
            if (dx * dx + dz * dz > maxDistSq) continue

            val s = e.scale
            val yawDeg = Math.toDegrees(e.yaw.toDouble()).toFloat()

            // Outfit tint variation
            val outfitTint = when {
                e.hitFlashTimer > 0f -> floatArrayOf(1.6f, 0.5f, 0.5f, 1f)
                e.isBoss -> floatArrayOf(1.1f, 0.9f, 0.9f, 1f)
                e.outfitVariant == 0 -> floatArrayOf(0.85f, 0.90f, 0.98f, 1f) // Urban Spec-Ops
                e.outfitVariant == 1 -> floatArrayOf(1.15f, 0.98f, 0.72f, 1f) // Desert Mercenary
                else -> floatArrayOf(0.80f, 1.05f, 0.95f, 1f)                  // Syndicate Recon
            }

            // Ground shadow blob
            if (renderShadows) {
                GLES30.glUniform4f(shader.uTintColorHandle, 0.2f, 0.2f, 0.2f, 0.8f)
                drawTransformedBox(boxShadow, e.x, e.y + 0.02f, e.z, yawDeg, 0f, 0.9f * s, 0.04f, 0.9f * s)
            }

            val armorMesh = if (e.isBoss) boxEnemyBoss else boxEnemyArmor
            GLES30.glUniform4f(shader.uTintColorHandle, outfitTint[0], outfitTint[1], outfitTint[2], outfitTint[3])

            // Animated stride legs
            val legSwing = sin(e.walkPhase) * 22f
            drawTransformedBox(armorMesh, e.x, e.y + 0.42f * s, e.z, yawDeg, legSwing, 0.24f * s, 0.78f * s, 0.26f * s, localOffsetX = -0.17f * s)
            drawTransformedBox(armorMesh, e.x, e.y + 0.42f * s, e.z, yawDeg, -legSwing, 0.24f * s, 0.78f * s, 0.26f * s, localOffsetX = 0.17f * s)

            // Bulky armored torso & tactical chest rig
            drawTransformedBox(armorMesh, e.x, e.y + 1.05f * s, e.z, yawDeg, 0f, 0.62f * s, 0.66f * s, 0.36f * s)

            // Bulky shoulder pauldrons
            drawTransformedBox(armorMesh, e.x, e.y + 1.30f * s, e.z, yawDeg, 0f, 0.24f * s, 0.24f * s, 0.30f * s, localOffsetX = -0.40f * s)
            drawTransformedBox(armorMesh, e.x, e.y + 1.30f * s, e.z, yawDeg, 0f, 0.24f * s, 0.24f * s, 0.30f * s, localOffsetX = 0.40f * s)

            // Arms & enemy rifle pointing forward
            drawTransformedBox(armorMesh, e.x, e.y + 1.10f * s, e.z, yawDeg, -18f, 0.18f * s, 0.46f * s, 0.20f * s, localOffsetX = 0.38f * s, localOffsetZ = 0.15f * s)
            drawTransformedBox(armorMesh, e.x, e.y + 1.10f * s, e.z, yawDeg, -22f, 0.18f * s, 0.46f * s, 0.20f * s, localOffsetX = -0.35f * s, localOffsetZ = 0.18f * s)

            GLES30.glUniform4f(shader.uTintColorHandle, 1f, 1f, 1f, 1f)
            drawTransformedBox(boxMetal, e.x, e.y + 1.12f * s, e.z, yawDeg, 0f, 0.10f * s, 0.14f * s, 0.72f * s, localOffsetX = 0.16f * s, localOffsetZ = 0.40f * s)

            // Distinct Head + Tactical Helmet/Visor (Headshot Target!)
            GLES30.glUniform4f(shader.uTintColorHandle, 1f, 1f, 1f, 1f)
            drawTransformedBox(boxEnemySkin, e.x, e.y + 1.56f * s, e.z, yawDeg, 0f, 0.34f * s, 0.34f * s, 0.34f * s)

            if (e.isBoss) {
                // Boss glowing crimson-amber visor & armored helmet crest
                drawTransformedBox(boxEnemyBoss, e.x, e.y + 1.72f * s, e.z, yawDeg, 0f, 0.42f * s, 0.20f * s, 0.42f * s)
                drawTransformedBox(boxNeon, e.x, e.y + 1.58f * s, e.z, yawDeg, 0f, 0.32f * s, 0.10f * s, 0.08f * s, localOffsetZ = 0.18f * s)
            } else {
                // Tactical combat helmet + glowing goggle band for clear headshot readability
                drawTransformedBox(boxMetal, e.x, e.y + 1.70f * s, e.z, yawDeg, 0f, 0.38f * s, 0.16f * s, 0.38f * s)
                drawTransformedBox(boxNeon, e.x, e.y + 1.59f * s, e.z, yawDeg, 0f, 0.28f * s, 0.07f * s, 0.06f * s, localOffsetZ = 0.17f * s)
            }
        }
        GLES30.glUniform4f(shader.uTintColorHandle, 1f, 1f, 1f, 1f)
    }

    private fun renderTracersAndParticles() {
        GLES30.glUniform4f(shader.uTintColorHandle, 1f, 0.85f, 0.35f, 1f)
        for (t in simulation.tracers) {
            if (!t.active) continue
            if (t.isEnemy) {
                GLES30.glUniform4f(shader.uTintColorHandle, 1f, 0.28f, 0.20f, 1f)
            } else {
                GLES30.glUniform4f(shader.uTintColorHandle, 1f, 0.90f, 0.45f, 1f)
            }
            drawTransformedBox(boxNeon, t.x, t.y, t.z, 0f, 0f, 0.08f, 0.08f, 0.38f)
        }

        for (p in simulation.particles) {
            if (!p.active) continue
            GLES30.glUniform4f(shader.uTintColorHandle, p.r, p.g, p.b, 1f)
            drawTransformedBox(boxParticle, p.x, p.y, p.z, 0f, 0f, p.size, p.size, p.size)
        }
        GLES30.glUniform4f(shader.uTintColorHandle, 1f, 1f, 1f, 1f)
    }

    private fun renderFirstPersonWeapon(snap: HudSnapshot) {
        val weaponMesh = weaponMeshes[snap.activeWeapon] ?: return

        // Clear depth buffer so first-person hands & gun never clip into nearby city walls
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)

        val aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 62f, aspect, 0.05f, 5f)
        Matrix.setIdentityM(viewMatrix, 0)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES30.glUniform3f(shader.uCamPosHandle, 0f, 0f, 0f)
        GLES30.glUniform1f(shader.uFogStartHandle, 100f)
        GLES30.glUniform1f(shader.uFogEndHandle, 200f)
        GLES30.glUniform4f(shader.uTintColorHandle, 1f, 1f, 1f, 1f)

        val bobX = cos(simulation.walkBobPhase * 0.5f) * 0.008f
        val bobY = sin(simulation.walkBobPhase) * 0.008f
        val adsLerp = if (snap.isAiming) 1f else 0f

        val baseX = 0.21f * (1f - adsLerp * 0.92f) + bobX * (1f - adsLerp * 0.7f)
        val baseY = -0.19f * (1f - adsLerp * 0.45f) + bobY * (1f - adsLerp * 0.7f)
        val baseZ = -0.44f + simulation.recoilOffset * 0.065f

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, baseX, baseY, baseZ)

        // Distinct weapon-specific reload animations
        if (snap.isReloading) {
            val p = snap.reloadProgress
            val wave = sin(p * PI.toFloat())
            when (snap.activeWeapon.reloadStyle) {
                ReloadStyle.PISTOL_SLIDE -> {
                    Matrix.rotateM(modelMatrix, 0, wave * 38f, 0f, 0f, 1f)
                    Matrix.translateM(modelMatrix, 0, 0f, -wave * 0.09f, 0f)
                }
                ReloadStyle.RIFLE_MAG -> {
                    Matrix.rotateM(modelMatrix, 0, wave * 32f, 1f, 0f, 0f)
                    Matrix.rotateM(modelMatrix, 0, -wave * 24f, 0f, 1f, 0f)
                    Matrix.translateM(modelMatrix, 0, 0f, -wave * 0.11f, 0f)
                }
                ReloadStyle.SHOTGUN_PUMP -> {
                    Matrix.rotateM(modelMatrix, 0, wave * 28f, 0f, 0f, 1f)
                    Matrix.translateM(modelMatrix, 0, -wave * 0.06f, -wave * 0.08f, sin(p * PI.toFloat() * 3f) * 0.04f)
                }
                ReloadStyle.SMG_QUICK_MAG -> {
                    Matrix.rotateM(modelMatrix, 0, wave * 42f, 0f, 1f, 0f)
                    Matrix.translateM(modelMatrix, 0, 0f, -wave * 0.08f, 0f)
                }
                ReloadStyle.SNIPER_BOLT_MAG -> {
                    Matrix.rotateM(modelMatrix, 0, -wave * 36f, 0f, 0f, 1f)
                    Matrix.rotateM(modelMatrix, 0, wave * 22f, 1f, 0f, 0f)
                    Matrix.translateM(modelMatrix, 0, 0f, -wave * 0.12f, 0f)
                }
            }
        } else {
            // Firing recoil pitch-up kick
            Matrix.rotateM(modelMatrix, 0, simulation.recoilOffset * 9f, 1f, 0f, 0f)
        }

        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uModelHandle, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uMvpHandle, 1, false, mvpMatrix, 0)
        weaponMesh.draw()

        // Muzzle flash cone at weapon barrel tip
        if (simulation.muzzleFlash > 0.2f) {
            val barrelZ = when (snap.activeWeapon) {
                WeaponType.PISTOL -> -0.28f
                WeaponType.SNIPER_RIFLE -> -0.88f
                WeaponType.SHOTGUN -> -0.62f
                WeaponType.SMG -> -0.46f
                WeaponType.ASSAULT_RIFLE -> -0.66f
            }
            Matrix.translateM(modelMatrix, 0, 0f, 0.03f, barrelZ)
            val s = 0.06f + simulation.muzzleFlash * 0.07f
            Matrix.scaleM(modelMatrix, 0, s, s, s * 1.8f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(shader.uModelHandle, 1, false, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(shader.uMvpHandle, 1, false, mvpMatrix, 0)
            GLES30.glUniform4f(shader.uTintColorHandle, 1f, 0.78f, 0.28f, 1f)
            boxNeon.draw()
            GLES30.glUniform4f(shader.uTintColorHandle, 1f, 1f, 1f, 1f)
        }
    }

    private fun drawTransformedBox(
        mesh: GpuMesh,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        pitchDeg: Float,
        sx: Float, sy: Float, sz: Float,
        localOffsetX: Float = 0f,
        localOffsetZ: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (localOffsetX != 0f || localOffsetZ != 0f) {
            Matrix.translateM(modelMatrix, 0, localOffsetX, 0f, localOffsetZ)
        }
        if (pitchDeg != 0f) {
            Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        }
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uModelHandle, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uMvpHandle, 1, false, mvpMatrix, 0)
        mesh.draw()
    }
}
