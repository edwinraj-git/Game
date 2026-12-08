package com.example.game.map

data class BoxCollider(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val blocksBullets: Boolean = true,
    val isBuildingFootprint: Boolean = false
) {
    fun containsXZ(x: Float, z: Float, radius: Float): Boolean {
        return x + radius > minX && x - radius < maxX && z + radius > minZ && z - radius < maxZ
    }
}

/**
 * Walkable sloped ramp (stairs) connecting lowerY at start to upperY at end.
 * Axis: 0 = climbs along +X, 1 = climbs along -X, 2 = climbs along +Z, 3 = climbs along -Z.
 */
data class RampCollider(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val lowY: Float,
    val highY: Float,
    val axis: Int
) {
    fun sampleHeight(x: Float, z: Float): Float? {
        if (x < minX || x > maxX || z < minZ || z > maxZ) return null
        val t = when (axis) {
            0 -> ((x - minX) / (maxX - minX)).coerceIn(0f, 1f)
            1 -> (1f - (x - minX) / (maxX - minX)).coerceIn(0f, 1f)
            2 -> ((z - minZ) / (maxZ - minZ)).coerceIn(0f, 1f)
            else -> (1f - (z - minZ) / (maxZ - minZ)).coerceIn(0f, 1f)
        }
        return lowY + (highY - lowY) * t
    }
}

data class MinimapBlock(
    val x: Float,
    val z: Float,
    val w: Float,
    val d: Float,
    val isEnterable: Boolean,
    val isBossArena: Boolean = false
)

data class SpawnPoint(
    val x: Float,
    val y: Float,
    val z: Float
)

data class StreetLightPos(
    val x: Float,
    val y: Float,
    val z: Float
)

class UrbanCell(
    val gx: Int,
    val gz: Int,
    val colliders: List<BoxCollider>,
    val ramps: List<RampCollider>,
    val propColliders: List<BoxCollider>,
    var staticFloats: FloatArray = FloatArray(0),
    var propFloats: FloatArray = FloatArray(0)
)

class UrbanWorldMap(
    val mapSize: Float = 500f,
    val cellSize: Float = 50f,
    val gridCount: Int = 10,
    val cells: Array<Array<UrbanCell>>,
    val minimapBlocks: List<MinimapBlock>,
    val streetSpawns: List<SpawnPoint>,
    val rooftopSpawns: List<SpawnPoint>,
    val bossArenaCenter: SpawnPoint,
    val bossArenaSpawns: List<SpawnPoint>,
    val streetLights: List<StreetLightPos>,
    val playerDefaultSpawn: SpawnPoint
) {
    fun getCell(x: Float, z: Float): UrbanCell? {
        val gx = (x / cellSize).toInt()
        val gz = (z / cellSize).toInt()
        if (gx !in 0 until gridCount || gz !in 0 until gridCount) return null
        return cells[gx][gz]
    }

    fun queryNearbyColliders(x: Float, z: Float, radius: Float, includeProps: Boolean = true): List<BoxCollider> {
        val minGx = ((x - radius) / cellSize).toInt().coerceIn(0, gridCount - 1)
        val maxGx = ((x + radius) / cellSize).toInt().coerceIn(0, gridCount - 1)
        val minGz = ((z - radius) / cellSize).toInt().coerceIn(0, gridCount - 1)
        val maxGz = ((z + radius) / cellSize).toInt().coerceIn(0, gridCount - 1)
        val result = ArrayList<BoxCollider>(32)
        for (gx in minGx..maxGx) {
            for (gz in minGz..maxGz) {
                val cell = cells[gx][gz]
                result.addAll(cell.colliders)
                if (includeProps) {
                    result.addAll(cell.propColliders)
                }
            }
        }
        return result
    }

    fun queryNearbyRamps(x: Float, z: Float, radius: Float): List<RampCollider> {
        val minGx = ((x - radius) / cellSize).toInt().coerceIn(0, gridCount - 1)
        val maxGx = ((x + radius) / cellSize).toInt().coerceIn(0, gridCount - 1)
        val minGz = ((z - radius) / cellSize).toInt().coerceIn(0, gridCount - 1)
        val maxGz = ((z + radius) / cellSize).toInt().coerceIn(0, gridCount - 1)
        val result = ArrayList<RampCollider>(8)
        for (gx in minGx..maxGx) {
            for (gz in minGz..maxGz) {
                result.addAll(cells[gx][gz].ramps)
            }
        }
        return result
    }

    /**
     * Ray vs world static geometry (3D DDA-like cell stepping + exact AABB test).
     * Returns distance t along normalized ray (dx,dy,dz) to closest wall/floor hit, or maxDist if clear.
     */
    fun raycastStatic(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float,
        includeProps: Boolean = true
    ): Float {
        var bestT = maxDist
        val step = 12f
        val numSteps = (maxDist / step).toInt() + 1
        var lastGx = -1
        var lastGz = -1
        val visited = HashSet<Int>(16)

        for (i in 0..numSteps) {
            val dist = (i * step).coerceAtMost(maxDist)
            val px = ox + dx * dist
            val py = oy + dy * dist
            val pz = oz + dz * dist
            if (py < -1f) break
            val gx = (px / cellSize).toInt().coerceIn(0, gridCount - 1)
            val gz = (pz / cellSize).toInt().coerceIn(0, gridCount - 1)
            if (gx != lastGx || gz != lastGz) {
                lastGx = gx
                lastGz = gz
                for (oxCell in (gx - 1).coerceAtLeast(0)..(gx + 1).coerceAtMost(gridCount - 1)) {
                    for (ozCell in (gz - 1).coerceAtLeast(0)..(gz + 1).coerceAtMost(gridCount - 1)) {
                        val key = oxCell * 16 + ozCell
                        if (visited.add(key)) {
                            val cell = cells[oxCell][ozCell]
                            for (box in cell.colliders) {
                                if (!box.blocksBullets) continue
                                val t = intersectRayBox(ox, oy, oz, dx, dy, dz, box)
                                if (t in 0.05f..bestT) {
                                    bestT = t
                                }
                            }
                            if (includeProps) {
                                for (box in cell.propColliders) {
                                    if (!box.blocksBullets) continue
                                    val t = intersectRayBox(ox, oy, oz, dx, dy, dz, box)
                                    if (t in 0.05f..bestT) {
                                        bestT = t
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (dist > bestT) break
        }

        // Ground plane check at y = 0
        if (dy < -0.0001f && oy > 0f) {
            val tGround = -oy / dy
            if (tGround in 0.05f..bestT) bestT = tGround
        }
        return bestT
    }

    companion object {
        fun intersectRayBox(
            ox: Float, oy: Float, oz: Float,
            dx: Float, dy: Float, dz: Float,
            b: BoxCollider
        ): Float {
            val invDx = if (kotlin.math.abs(dx) < 1e-6f) 1e6f else 1f / dx
            val invDy = if (kotlin.math.abs(dy) < 1e-6f) 1e6f else 1f / dy
            val invDz = if (kotlin.math.abs(dz) < 1e-6f) 1e6f else 1f / dz

            val t1 = (b.minX - ox) * invDx
            val t2 = (b.maxX - ox) * invDx
            val t3 = (b.minY - oy) * invDy
            val t4 = (b.maxY - oy) * invDy
            val t5 = (b.minZ - oz) * invDz
            val t6 = (b.maxZ - oz) * invDz

            val tMin = maxOf(minOf(t1, t2), minOf(t3, t4), minOf(t5, t6))
            val tMax = minOf(maxOf(t1, t2), maxOf(t3, t4), maxOf(t5, t6))

            if (tMax < 0f || tMin > tMax) return Float.MAX_VALUE
            return if (tMin >= 0f) tMin else Float.MAX_VALUE
        }
    }
}
