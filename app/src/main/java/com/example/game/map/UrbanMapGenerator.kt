package com.example.game.map

import kotlin.random.Random

/**
 * Generates a dense 500m x 500m urbanized city grid (10x10 blocks of 50m x 50m).
 * Zero empty open fields: every block contains multi-floor buildings, narrow streets,
 * alleyways, enterable interiors with corridors/rooms/stairs/rooftops, graffiti walls,
 * posters, cars, streetlights, benches, shipping containers, and a central Boss Arena.
 */
object UrbanMapGenerator {

    private const val MAP_SIZE = 500f
    private const val CELL_SIZE = 50f
    private const val GRID_COUNT = 10

    // Tile indices in 4x4 texture atlas
    const val TILE_ASPHALT = 0
    const val TILE_SIDEWALK = 1
    const val TILE_BRICK = 2
    const val TILE_SKYSCRAPER = 3
    const val TILE_GRAFFITI = 4
    const val TILE_POSTERS = 5
    const val TILE_INTERIOR = 6
    const val TILE_ROOF = 7
    const val TILE_CONTAINER = 8
    const val TILE_CAR = 9
    const val TILE_BARRIER = 10
    const val TILE_METAL = 11
    const val TILE_NEON = 12

    private class CellAccumulator {
        val colliders = ArrayList<BoxCollider>()
        val ramps = ArrayList<RampCollider>()
        val propColliders = ArrayList<BoxCollider>()
        val staticVerts = ArrayList<Float>()
        val propVerts = ArrayList<Float>()
    }

    fun generate(): UrbanWorldMap {
        val rng = Random(202608L)
        val grid = Array(GRID_COUNT) { Array(GRID_COUNT) { CellAccumulator() } }
        val minimapBlocks = ArrayList<MinimapBlock>()
        val streetSpawns = ArrayList<SpawnPoint>()
        val rooftopSpawns = ArrayList<SpawnPoint>()
        val bossArenaSpawns = ArrayList<SpawnPoint>()
        val streetLights = ArrayList<StreetLightPos>()

        // 1. Generate 10x10 city blocks
        for (gx in 0 until GRID_COUNT) {
            for (gz in 0 until GRID_COUNT) {
                val acc = grid[gx][gz]
                val bx = gx * CELL_SIZE
                val bz = gz * CELL_SIZE

                // Road ground plane for this 50x50 cell
                addQuadUp(
                    acc.staticVerts,
                    bx, 0f, bz,
                    bx + CELL_SIZE, 0f, bz + CELL_SIZE,
                    TILE_ASPHALT, 4f, 4f, 0f
                )

                // Raised sidewalk slab (inner 40x40m, leaves 5m street half-width on all 4 sides = 10m full street)
                val swMinX = bx + 4.5f
                val swMaxX = bx + 45.5f
                val swMinZ = bz + 4.5f
                val swMaxZ = bz + 45.5f
                addBoxMesh(
                    acc.staticVerts,
                    swMinX, 0f, swMinZ,
                    swMaxX, 0.18f, swMaxZ,
                    TILE_SIDEWALK, 6f, 6f, 0f, includeBottom = false
                )

                // Streetlights on two corners of every block
                addStreetLight(acc, swMinX + 0.6f, 0.18f, swMinZ + 0.6f, 1f, streetLights)
                addStreetLight(acc, swMaxX - 0.6f, 0.18f, swMaxZ - 0.6f, -1f, streetLights)

                // Parked cars and tactical barriers along the narrow streets
                if ((gx + gz) % 2 == 0) {
                    addParkedCar(acc, bx + 2.2f, 0f, bz + 16f + rng.nextFloat() * 14f, alongZ = true, rng)
                } else {
                    addParkedCar(acc, bx + 16f + rng.nextFloat() * 14f, 0f, bz + 47.8f, alongZ = false, rng)
                }

                // Benches & concrete barriers on sidewalk
                addBench(acc, swMinX + 0.8f, 0.18f, bz + 24f)
                if (rng.nextFloat() < 0.7f) {
                    addBarrier(acc, bx + 24f, 0f, bz + 2.2f)
                }

                // Street spawn points around block avenues
                streetSpawns.add(SpawnPoint(bx + 2.5f, 0f, bz + 25f))
                streetSpawns.add(SpawnPoint(bx + 25f, 0f, bz + 2.5f))

                // Special Central Boss Arena spanning blocks (4,4) and (5,4)? Better:
                // Keep (4,4) as the dedicated Boss Combat Plaza surrounded by tall towers!
                if (gx == 4 && gz == 4) {
                    buildBossArenaBlock(acc, bx, bz, minimapBlocks, bossArenaSpawns)
                    continue
                }

                // Decide if this block has an enterable multi-floor building with stairs & rooftop
                val isEnterableBlock = (gx in 1..8 && gz in 1..8) && ((gx + gz * 2) % 3 == 0 || (gx == 1 && gz == 1))
                if (isEnterableBlock) {
                    buildEnterableBuildingBlock(acc, bx, bz, rng, minimapBlocks, rooftopSpawns)
                } else {
                    buildDenseUrbanBlock(acc, bx, bz, rng, minimapBlocks)
                }
            }
        }

        // 2. Add Perimeter Boundary Walls at 0m and 500m
        addPerimeterWalls(grid)

        // 3. Convert accumulators into final UrbanCell grid
        val cells = Array(GRID_COUNT) { gx ->
            Array(GRID_COUNT) { gz ->
                val acc = grid[gx][gz]
                UrbanCell(
                    gx = gx,
                    gz = gz,
                    colliders = acc.colliders,
                    ramps = acc.ramps,
                    propColliders = acc.propColliders,
                    staticFloats = acc.staticVerts.toFloatArray(),
                    propFloats = acc.propVerts.toFloatArray()
                )
            }
        }

        val playerSpawn = SpawnPoint(52.5f, 0.1f, 52.5f)
        val bossCenter = SpawnPoint(225f, 0.25f, 225f)

        return UrbanWorldMap(
            mapSize = MAP_SIZE,
            cellSize = CELL_SIZE,
            gridCount = GRID_COUNT,
            cells = cells,
            minimapBlocks = minimapBlocks,
            streetSpawns = streetSpawns,
            rooftopSpawns = rooftopSpawns,
            bossArenaCenter = bossCenter,
            bossArenaSpawns = bossArenaSpawns,
            streetLights = streetLights,
            playerDefaultSpawn = playerSpawn
        )
    }

    private fun buildDenseUrbanBlock(
        acc: CellAccumulator,
        bx: Float,
        bz: Float,
        rng: Random,
        minimapBlocks: MutableList<MinimapBlock>
    ) {
        // Divide the 37x37m interior (bx+6.5..bx+43.5) into 4 tight buildings separated by a 4m cross-alley!
        val splits = listOf(
            QuadRect(bx + 6.5f, bz + 6.5f, bx + 22.8f, bz + 22.8f),
            QuadRect(bx + 27.2f, bz + 6.5f, bx + 43.5f, bz + 22.8f),
            QuadRect(bx + 6.5f, bz + 27.2f, bx + 22.8f, bz + 43.5f),
            QuadRect(bx + 27.2f, bz + 27.2f, bx + 43.5f, bz + 43.5f)
        )

        splits.forEachIndexed { idx, r ->
            val floors = 2 + rng.nextInt(5) // 2 to 6 floors (8m to 24m)
            val height = floors * 4.0f
            val wallTile = if ((idx + (bx / 50).toInt()) % 2 == 0) TILE_BRICK else TILE_SKYSCRAPER
            val uScale = (r.maxX - r.minX) / 6f
            val vScale = height / 6f

            // Main tower body
            addBoxMesh(
                acc.staticVerts,
                r.minX, 0.18f, r.minZ,
                r.maxX, height, r.maxZ,
                wallTile, uScale, vScale, 0f, includeTop = false, includeBottom = false
            )
            // Rooftop slab
            addQuadUp(
                acc.staticVerts,
                r.minX, height, r.minZ,
                r.maxX, height, r.maxZ,
                TILE_ROOF, 2f, 2f, 0f
            )
            // Rooftop HVAC unit for visual skyline silhouette
            if (rng.nextFloat() < 0.75f) {
                addBoxMesh(
                    acc.staticVerts,
                    r.minX + 3f, height, r.minZ + 3f,
                    r.minX + 6.5f, height + 1.8f, r.minZ + 6.5f,
                    TILE_METAL, 1f, 1f, 0f, includeBottom = false
                )
            }

            // Graffiti & posters on lower street-facing walls
            addWallGraffitiAndPosters(acc, r.minX, r.minZ, r.maxX, r.maxZ, rng)

            // Neon storefront signage above ground floor
            if (idx % 2 == 0) {
                addBoxMesh(
                    acc.staticVerts,
                    r.minX + 2f, 3.2f, r.minZ - 0.18f,
                    r.minX + 8f, 4.1f, r.minZ,
                    TILE_NEON, 1f, 0.5f, 0.85f
                )
            }

            acc.colliders.add(
                BoxCollider(r.minX, 0f, r.minZ, r.maxX, height + 2f, r.maxZ, blocksBullets = true, isBuildingFootprint = true)
            )
            minimapBlocks.add(
                MinimapBlock(r.minX, r.minZ, r.maxX - r.minX, r.maxZ - r.minZ, isEnterable = false)
            )
        }

        // Shipping container inside the narrow cross-alley for tactical cover
        addShippingContainer(acc, bx + 23.4f, 0.18f, bz + 12f, alongZ = true)
    }

    /**
     * Builds an enterable 2-story + accessible rooftop tactical compound inside a 50x50m block:
     * - Ground floor open doorways on North/South sides
     * - Interior corridor & side room walls
     * - Sloped stair ramp from Ground (0.18m) -> 2nd Floor (4.2m) -> Rooftop (8.2m)
     * - Rooftop parapet cover walls
     * - Adjacent smaller solid building to keep block densely urban
     */
    private fun buildEnterableBuildingBlock(
        acc: CellAccumulator,
        bx: Float,
        bz: Float,
        rng: Random,
        minimapBlocks: MutableList<MinimapBlock>,
        rooftopSpawns: MutableList<SpawnPoint>
    ) {
        // Left half: Enterable 2-story + Rooftop Building (bx+6.5..bx+25.5, bz+6.5..bz+43.5)
        val x0 = bx + 6.5f
        val x1 = bx + 25.5f
        val z0 = bz + 6.5f
        val z1 = bz + 43.5f
        val wallThick = 0.6f
        val f1Y = 0.18f
        val f2Y = 4.2f
        val roofY = 8.2f

        // Ground interior floor
        addQuadUp(acc.staticVerts, x0, f1Y + 0.02f, z0, x1, f1Y + 0.02f, z1, TILE_INTERIOR, 4f, 8f, 0f)

        // Exterior walls with wide entry doorways on z0 (South) and z1 (North) and East alley
        // West wall (solid)
        addWallWithCollider(acc, x0, f1Y, z0, x0 + wallThick, roofY, z1, TILE_BRICK)
        // East wall with doorway gap in middle (bz+22..bz+27)
        addWallWithCollider(acc, x1 - wallThick, f1Y, z0, x1, roofY, bz + 22f, TILE_BRICK)
        addWallWithCollider(acc, x1 - wallThick, f1Y, bz + 27f, x1, roofY, z1, TILE_BRICK)
        addWallWithCollider(acc, x1 - wallThick, f1Y + 3.1f, bz + 22f, x1, roofY, bz + 27f, TILE_BRICK)

        // South wall with wide doorway (bx+13..bx+19)
        addWallWithCollider(acc, x0, f1Y, z0, bx + 13f, roofY, z0 + wallThick, TILE_BRICK)
        addWallWithCollider(acc, bx + 19f, f1Y, z0, x1, roofY, z0 + wallThick, TILE_BRICK)
        addWallWithCollider(acc, bx + 13f, f1Y + 3.1f, z0, bx + 19f, roofY, z0 + wallThick, TILE_BRICK)

        // North wall with wide doorway (bx+13..bx+19)
        addWallWithCollider(acc, x0, f1Y, z1 - wallThick, bx + 13f, roofY, z1, TILE_BRICK)
        addWallWithCollider(acc, bx + 19f, f1Y, z1 - wallThick, x1, roofY, z1, TILE_BRICK)
        addWallWithCollider(acc, bx + 13f, f1Y + 3.1f, z1 - wallThick, bx + 19f, roofY, z1, TILE_BRICK)

        // Interior room partition walls (ground & 2nd floor) creating tactical corridor + flanking room
        addWallWithCollider(acc, bx + 13.5f, f1Y, bz + 15f, bx + 14.0f, f2Y, bz + 33f, TILE_INTERIOR)
        addWallWithCollider(acc, bx + 14.0f, f1Y, bz + 22f, x1 - 4f, f2Y, bz + 22.5f, TILE_INTERIOR)

        // 2nd Floor Slab (leaving stairwell opening on West side: x0+0.8..x0+4.8, bz+12..bz+24)
        addFloorSlab(acc, x0 + 5.0f, f2Y - 0.25f, z0 + 0.6f, x1 - 0.6f, f2Y, z1 - 0.6f, TILE_INTERIOR)
        addFloorSlab(acc, x0 + 0.6f, f2Y - 0.25f, z0 + 0.6f, x0 + 5.0f, f2Y, bz + 12f, TILE_INTERIOR)
        addFloorSlab(acc, x0 + 0.6f, f2Y - 0.25f, bz + 24f, x0 + 5.0f, f2Y, z1 - 0.6f, TILE_INTERIOR)

        // Stairs 1: Ground -> 2nd Floor (climbs +Z from bz+12 to bz+24 along West wall)
        addStairRamp(acc, x0 + 0.8f, x0 + 4.8f, bz + 12f, bz + 24f, f1Y, f2Y, axis = 2)

        // Rooftop Slab (leaving stairwell opening on West side: x0+0.8..x0+4.8, bz+25..bz+37)
        addFloorSlab(acc, x0 + 5.0f, roofY - 0.25f, z0 + 0.6f, x1 - 0.6f, roofY, z1 - 0.6f, TILE_ROOF)
        addFloorSlab(acc, x0 + 0.6f, roofY - 0.25f, z0 + 0.6f, x0 + 5.0f, roofY, bz + 25f, TILE_ROOF)
        addFloorSlab(acc, x0 + 0.6f, roofY - 0.25f, bz + 37f, x0 + 5.0f, roofY, z1 - 0.6f, TILE_ROOF)

        // Stairs 2: 2nd Floor -> Rooftop (climbs +Z from bz+25 to bz+37)
        addStairRamp(acc, x0 + 0.8f, x0 + 4.8f, bz + 25f, bz + 37f, f2Y, roofY, axis = 2)

        // Rooftop low parapet walls (cover height 1.1m)
        addWallWithCollider(acc, x0, roofY, z0, x1, roofY + 1.1f, z0 + 0.4f, TILE_ROOF)
        addWallWithCollider(acc, x0, roofY, z1 - 0.4f, x1, roofY + 1.1f, z1, TILE_ROOF)
        addWallWithCollider(acc, x0, roofY, z0, x0 + 0.4f, roofY + 1.1f, z1, TILE_ROOF)
        addWallWithCollider(acc, x1 - 0.4f, roofY, z0, x1, roofY + 1.1f, z1, TILE_ROOF)

        // Graffiti on exterior walls
        addWallGraffitiAndPosters(acc, x0, z0, x1, z1, rng)

        // Rooftop sniper/guard spawn
        rooftopSpawns.add(SpawnPoint(bx + 18f, roofY + 0.1f, bz + 25f))
        minimapBlocks.add(MinimapBlock(x0, z0, x1 - x0, z1 - z0, isEnterable = true))

        // Right half of block: 2 dense multi-story towers separated by 4m alley
        val rightBuildings = listOf(
            QuadRect(bx + 29.5f, bz + 6.5f, bx + 43.5f, bz + 23f),
            QuadRect(bx + 29.5f, bz + 27f, bx + 43.5f, bz + 43.5f)
        )
        rightBuildings.forEach { r ->
            val h = (3 + rng.nextInt(3)) * 4f
            addBoxMesh(acc.staticVerts, r.minX, 0.18f, r.minZ, r.maxX, h, r.maxZ, TILE_SKYSCRAPER, 2.5f, h / 6f, 0f, includeBottom = false)
            addWallGraffitiAndPosters(acc, r.minX, r.minZ, r.maxX, r.maxZ, rng)
            acc.colliders.add(BoxCollider(r.minX, 0f, r.minZ, r.maxX, h, r.maxZ, blocksBullets = true, isBuildingFootprint = true))
            minimapBlocks.add(MinimapBlock(r.minX, r.minZ, r.maxX - r.minX, r.maxZ - r.minZ, isEnterable = false))
        }
    }

    /**
     * Special Boss Arena embedded inside the city at block (4,4) [200..250, 200..250]:
     * Reinforced concrete courtyard with tactical cover containers, flanking elevated catwalks
     * accessible by ramps, neon boss banners, and high perimeter towers.
     */
    private fun buildBossArenaBlock(
        acc: CellAccumulator,
        bx: Float,
        bz: Float,
        minimapBlocks: MutableList<MinimapBlock>,
        bossArenaSpawns: MutableList<SpawnPoint>
    ) {
        val a0X = bx + 5.5f
        val a1X = bx + 44.5f
        val a0Z = bz + 5.5f
        val a1Z = bz + 44.5f

        // Arena concrete deck
        addQuadUp(acc.staticVerts, a0X, 0.2f, a0Z, a1X, 0.2f, a1Z, TILE_SIDEWALK, 6f, 6f, 0f)

        // Corner guard towers & perimeter cover walls with wide 8m entry gates on all 4 sides
        val wallH = 4.5f
        // South & North walls with center entrance
        addWallWithCollider(acc, a0X, 0.2f, a0Z, bx + 20f, wallH, a0Z + 1f, TILE_GRAFFITI)
        addWallWithCollider(acc, bx + 30f, 0.2f, a0Z, a1X, wallH, a0Z + 1f, TILE_POSTERS)
        addWallWithCollider(acc, a0X, 0.2f, a1Z - 1f, bx + 20f, wallH, a1Z, TILE_POSTERS)
        addWallWithCollider(acc, bx + 30f, 0.2f, a1Z - 1f, a1X, wallH, a1Z, TILE_GRAFFITI)

        // West & East walls with center entrance
        addWallWithCollider(acc, a0X, 0.2f, a0Z, a0X + 1f, wallH, bz + 20f, TILE_BRICK)
        addWallWithCollider(acc, a0X, 0.2f, bz + 30f, a0X + 1f, wallH, a1Z, TILE_BRICK)
        addWallWithCollider(acc, a1X - 1f, 0.2f, a0Z, a1X, wallH, bz + 20f, TILE_BRICK)
        addWallWithCollider(acc, a1X - 1f, 0.2f, bz + 30f, a1X, wallH, a1Z, TILE_BRICK)

        // Elevated tactical catwalk on West side of Boss Arena with ramp
        addFloorSlab(acc, a0X + 1.5f, 3.0f, bz + 14f, a0X + 6.5f, 3.3f, bz + 36f, TILE_METAL)
        addStairRamp(acc, a0X + 1.5f, a0X + 6.5f, bz + 8f, bz + 14f, 0.2f, 3.3f, axis = 2)

        // Tactical shipping containers inside Boss Arena for cover from Boss fire
        addShippingContainer(acc, bx + 14f, 0.2f, bz + 15f, alongZ = true)
        addShippingContainer(acc, bx + 34f, 0.2f, bz + 30f, alongZ = true)
        addBarrier(acc, bx + 25f, 0.2f, bz + 14f)
        addBarrier(acc, bx + 25f, 0.2f, bz + 36f)

        // Glowing arena neon beacons on corners
        addBoxMesh(acc.staticVerts, a0X, wallH, a0Z, a0X + 1.2f, wallH + 2.2f, a0Z + 1.2f, TILE_NEON, 1f, 1f, 0.9f)
        addBoxMesh(acc.staticVerts, a1X - 1.2f, wallH, a1Z - 1.2f, a1X, wallH + 2.2f, a1Z, TILE_NEON, 1f, 1f, 0.9f)

        bossArenaSpawns.add(SpawnPoint(bx + 25f, 0.2f, bz + 25f))
        bossArenaSpawns.add(SpawnPoint(bx + 16f, 0.2f, bz + 34f))
        bossArenaSpawns.add(SpawnPoint(bx + 34f, 0.2f, bz + 16f))
        bossArenaSpawns.add(SpawnPoint(a0X + 4f, 3.3f, bz + 25f))

        minimapBlocks.add(MinimapBlock(a0X, a0Z, a1X - a0X, a1Z - a0Z, isEnterable = true, isBossArena = true))
    }

    private fun addWallGraffitiAndPosters(
        acc: CellAccumulator,
        minX: Float,
        minZ: Float,
        maxX: Float,
        maxZ: Float,
        rng: Random
    ) {
        val offset = 0.04f
        val w = maxX - minX
        val d = maxZ - minZ
        if (w > 6f) {
            val gx0 = minX + 1.5f
            val gx1 = (minX + 6.5f).coerceAtMost(maxX - 1f)
            val tileS = if (rng.nextBoolean()) TILE_GRAFFITI else TILE_POSTERS
            addVerticalQuadZ(acc.staticVerts, gx0, 0.4f, gx1, 3.0f, minZ - offset, -1f, tileS)
            val tileN = if (rng.nextBoolean()) TILE_POSTERS else TILE_GRAFFITI
            addVerticalQuadZ(acc.staticVerts, gx0, 0.4f, gx1, 3.0f, maxZ + offset, 1f, tileN)
        }
        if (d > 6f) {
            val gz0 = minZ + 2f
            val gz1 = (minZ + 7f).coerceAtMost(maxZ - 1f)
            addVerticalQuadX(acc.staticVerts, gz0, 0.4f, gz1, 3.0f, minX - offset, -1f, TILE_GRAFFITI)
            addVerticalQuadX(acc.staticVerts, gz0, 0.4f, gz1, 3.0f, maxX + offset, 1f, TILE_POSTERS)
        }
    }

    private fun addWallWithCollider(
        acc: CellAccumulator,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        tile: Int
    ) {
        val u = ((maxX - minX) + (maxZ - minZ)) / 5f
        val v = (maxY - minY) / 4f
        addBoxMesh(acc.staticVerts, minX, minY, minZ, maxX, maxY, maxZ, tile, u.coerceAtLeast(0.5f), v.coerceAtLeast(0.5f), 0f)
        acc.colliders.add(BoxCollider(minX, minY, minZ, maxX, maxY, maxZ, blocksBullets = true))
    }

    private fun addFloorSlab(
        acc: CellAccumulator,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        tile: Int
    ) {
        addBoxMesh(acc.staticVerts, minX, minY, minZ, maxX, maxY, maxZ, tile, 2f, 2f, 0f)
        acc.colliders.add(BoxCollider(minX, minY, minZ, maxX, maxY, maxZ, blocksBullets = true))
    }

    private fun addStairRamp(
        acc: CellAccumulator,
        minX: Float, maxX: Float,
        minZ: Float, maxZ: Float,
        lowY: Float, highY: Float,
        axis: Int
    ) {
        // Render stepped stair geometry for crisp 3D stairs
        val steps = 12
        for (i in 0 until steps) {
            val t0 = i.toFloat() / steps
            val t1 = (i + 1).toFloat() / steps
            val yTop = lowY + (highY - lowY) * t1
            val yBot = (lowY + (highY - lowY) * t0 - 0.15f).coerceAtLeast(lowY)
            when (axis) {
                2 -> { // climbs +Z
                    val sz0 = minZ + (maxZ - minZ) * t0
                    val sz1 = minZ + (maxZ - minZ) * t1
                    addBoxMesh(acc.staticVerts, minX, yBot, sz0, maxX, yTop, sz1, TILE_METAL, 1f, 0.3f, 0f)
                }
                else -> {
                    val sx0 = minX + (maxX - minX) * t0
                    val sx1 = minX + (maxX - minX) * t1
                    addBoxMesh(acc.staticVerts, sx0, yBot, minZ, sx1, yTop, maxZ, TILE_METAL, 1f, 0.3f, 0f)
                }
            }
        }
        acc.ramps.add(RampCollider(minX, maxX, minZ, maxZ, lowY, highY, axis))
    }

    private fun addShippingContainer(
        acc: CellAccumulator,
        cx: Float,
        baseY: Float,
        cz: Float,
        alongZ: Boolean
    ) {
        val halfW = if (alongZ) 1.25f else 3.0f
        val halfD = if (alongZ) 3.0f else 1.25f
        val topY = baseY + 2.6f
        addBoxMesh(
            acc.propVerts,
            cx - halfW, baseY, cz - halfD,
            cx + halfW, topY, cz + halfD,
            TILE_CONTAINER, 2f, 1f, 0f, includeBottom = false
        )
        acc.propColliders.add(
            BoxCollider(cx - halfW, baseY, cz - halfD, cx + halfW, topY, cz + halfD, blocksBullets = true)
        )
    }

    private fun addParkedCar(
        acc: CellAccumulator,
        cx: Float,
        baseY: Float,
        cz: Float,
        alongZ: Boolean,
        rng: Random
    ) {
        val hw = if (alongZ) 1.05f else 2.25f
        val hd = if (alongZ) 2.25f else 1.05f
        // Lower chassis
        addBoxMesh(acc.propVerts, cx - hw, baseY + 0.25f, cz - hd, cx + hw, baseY + 1.0f, cz + hd, TILE_CAR, 1f, 1f, 0f)
        // Upper cabin
        val cw = hw * 0.85f
        val cd = hd * 0.55f
        addBoxMesh(acc.propVerts, cx - cw, baseY + 1.0f, cz - cd, cx + cw, baseY + 1.65f, cz + cd, TILE_CAR, 1f, 0.8f, 0f)
        // 4 wheels
        val wx = if (alongZ) hw - 0.1f else hw * 0.6f
        val wz = if (alongZ) hd * 0.6f else hd - 0.1f
        val offsets = listOf(-wx to -wz, wx to -wz, -wx to wz, wx to wz)
        offsets.forEach { (ox, oz) ->
            addBoxMesh(acc.propVerts, cx + ox - 0.22f, baseY, cz + oz - 0.28f, cx + ox + 0.22f, baseY + 0.5f, cz + oz + 0.28f, TILE_METAL, 0.5f, 0.5f, 0f)
        }
        // Headlight glow strip
        if (rng.nextBoolean()) {
            val frontZ = if (alongZ) cz + hd else cz + hd * 0.8f
            addBoxMesh(acc.propVerts, cx - hw * 0.6f, baseY + 0.5f, frontZ, cx + hw * 0.6f, baseY + 0.7f, frontZ + 0.06f, TILE_NEON, 1f, 0.2f, 0.7f)
        }

        acc.propColliders.add(
            BoxCollider(cx - hw, baseY, cz - hd, cx + hw, baseY + 1.65f, cz + hd, blocksBullets = true)
        )
    }

    private fun addStreetLight(
        acc: CellAccumulator,
        x: Float,
        baseY: Float,
        z: Float,
        armDir: Float,
        lightsList: MutableList<StreetLightPos>
    ) {
        // Pole
        addBoxMesh(acc.propVerts, x - 0.12f, baseY, z - 0.12f, x + 0.12f, baseY + 5.8f, z + 0.12f, TILE_METAL, 0.2f, 2f, 0f)
        // Overhang arm
        val armX0 = if (armDir > 0) x else x - 1.4f
        val armX1 = if (armDir > 0) x + 1.4f else x
        addBoxMesh(acc.propVerts, armX0, baseY + 5.65f, z - 0.1f, armX1, baseY + 5.85f, z + 0.1f, TILE_METAL, 0.5f, 0.2f, 0f)
        // Emissive lamp fixture
        val lx = if (armDir > 0) x + 1.1f else x - 1.1f
        addBoxMesh(acc.propVerts, lx - 0.25f, baseY + 5.5f, z - 0.2f, lx + 0.25f, baseY + 5.68f, z + 0.2f, TILE_NEON, 0.5f, 0.5f, 1.0f)
        lightsList.add(StreetLightPos(lx, baseY + 5.5f, z))
    }

    private fun addBench(acc: CellAccumulator, x: Float, baseY: Float, z: Float) {
        addBoxMesh(acc.propVerts, x - 0.35f, baseY, z - 1.0f, x + 0.35f, baseY + 0.55f, z + 1.0f, TILE_BARRIER, 1f, 0.5f, 0f)
        acc.propColliders.add(BoxCollider(x - 0.35f, baseY, z - 1.0f, x + 0.35f, baseY + 0.55f, z + 1.0f, blocksBullets = false))
    }

    private fun addBarrier(acc: CellAccumulator, x: Float, baseY: Float, z: Float) {
        addBoxMesh(acc.propVerts, x - 1.4f, baseY, z - 0.35f, x + 1.4f, baseY + 1.05f, z + 0.35f, TILE_BARRIER, 1f, 1f, 0f)
        acc.propColliders.add(BoxCollider(x - 1.4f, baseY, z - 0.35f, x + 1.4f, baseY + 1.05f, z + 0.35f, blocksBullets = true))
    }

    private fun addPerimeterWalls(grid: Array<Array<CellAccumulator>>) {
        val h = 9f
        for (i in 0 until GRID_COUNT) {
            val s = i * CELL_SIZE
            val e = s + CELL_SIZE
            // West wall (x = 0)
            addWallWithCollider(grid[0][i], -1.5f, 0f, s, 0.2f, h, e, TILE_BARRIER)
            // East wall (x = 500)
            addWallWithCollider(grid[GRID_COUNT - 1][i], MAP_SIZE - 0.2f, 0f, s, MAP_SIZE + 1.5f, h, e, TILE_BARRIER)
            // South wall (z = 0)
            addWallWithCollider(grid[i][0], s, 0f, -1.5f, e, h, 0.2f, TILE_BARRIER)
            // North wall (z = 500)
            addWallWithCollider(grid[i][GRID_COUNT - 1], s, 0f, MAP_SIZE - 0.2f, e, h, MAP_SIZE + 1.5f, TILE_BARRIER)
        }
    }

    // --- Atlas UV & Quad Geometry Helpers (9 floats/vertex: x, y, z, nx, ny, nz, u, v, emissive) ---

    private fun tileBounds(tile: Int): FloatArray {
        val col = tile % 4
        val row = tile / 4
        val u0 = col * 0.25f + 0.002f
        val v0 = row * 0.25f + 0.002f
        val u1 = (col + 1) * 0.25f - 0.002f
        val v1 = (row + 1) * 0.25f - 0.002f
        return floatArrayOf(u0, v0, u1, v1)
    }

    private fun addVertex(
        out: MutableList<Float>,
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
        emissive: Float
    ) {
        out.add(x); out.add(y); out.add(z)
        out.add(nx); out.add(ny); out.add(nz)
        out.add(u); out.add(v)
        out.add(emissive)
    }

    private fun addQuadUp(
        out: MutableList<Float>,
        minX: Float, y: Float, minZ: Float,
        maxX: Float, y2: Float, maxZ: Float,
        tile: Int, uScale: Float, vScale: Float, emissive: Float
    ) {
        val uv = tileBounds(tile)
        // Use tile's UV directly (clamped inside tile cell so atlas bleeding never occurs)
        val u0 = uv[0]; val v0 = uv[1]; val u1 = uv[2]; val v1 = uv[3]
        // Triangle 1
        addVertex(out, minX, y, minZ, 0f, 1f, 0f, u0, v0, emissive)
        addVertex(out, minX, y, maxZ, 0f, 1f, 0f, u0, v1, emissive)
        addVertex(out, maxX, y2, maxZ, 0f, 1f, 0f, u1, v1, emissive)
        // Triangle 2
        addVertex(out, minX, y, minZ, 0f, 1f, 0f, u0, v0, emissive)
        addVertex(out, maxX, y2, maxZ, 0f, 1f, 0f, u1, v1, emissive)
        addVertex(out, maxX, y2, minZ, 0f, 1f, 0f, u1, v0, emissive)
    }

    private fun addVerticalQuadZ(
        out: MutableList<Float>,
        x0: Float, y0: Float, x1: Float, y1: Float, z: Float, nz: Float, tile: Int
    ) {
        val uv = tileBounds(tile)
        val u0 = uv[0]; val v0 = uv[1]; val u1 = uv[2]; val v1 = uv[3]
        if (nz < 0f) {
            addVertex(out, x0, y0, z, 0f, 0f, -1f, u0, v1, 0f)
            addVertex(out, x0, y1, z, 0f, 0f, -1f, u0, v0, 0f)
            addVertex(out, x1, y1, z, 0f, 0f, -1f, u1, v0, 0f)
            addVertex(out, x0, y0, z, 0f, 0f, -1f, u0, v1, 0f)
            addVertex(out, x1, y1, z, 0f, 0f, -1f, u1, v0, 0f)
            addVertex(out, x1, y0, z, 0f, 0f, -1f, u1, v1, 0f)
        } else {
            addVertex(out, x1, y0, z, 0f, 0f, 1f, u0, v1, 0f)
            addVertex(out, x1, y1, z, 0f, 0f, 1f, u0, v0, 0f)
            addVertex(out, x0, y1, z, 0f, 0f, 1f, u1, v0, 0f)
            addVertex(out, x1, y0, z, 0f, 0f, 1f, u0, v1, 0f)
            addVertex(out, x0, y1, z, 0f, 0f, 1f, u1, v0, 0f)
            addVertex(out, x0, y0, z, 0f, 0f, 1f, u1, v1, 0f)
        }
    }

    private fun addVerticalQuadX(
        out: MutableList<Float>,
        z0: Float, y0: Float, z1: Float, y1: Float, x: Float, nx: Float, tile: Int
    ) {
        val uv = tileBounds(tile)
        val u0 = uv[0]; val v0 = uv[1]; val u1 = uv[2]; val v1 = uv[3]
        if (nx < 0f) {
            addVertex(out, x, y0, z1, -1f, 0f, 0f, u0, v1, 0f)
            addVertex(out, x, y1, z1, -1f, 0f, 0f, u0, v0, 0f)
            addVertex(out, x, y1, z0, -1f, 0f, 0f, u1, v0, 0f)
            addVertex(out, x, y0, z1, -1f, 0f, 0f, u0, v1, 0f)
            addVertex(out, x, y1, z0, -1f, 0f, 0f, u1, v0, 0f)
            addVertex(out, x, y0, z0, -1f, 0f, 0f, u1, v1, 0f)
        } else {
            addVertex(out, x, y0, z0, 1f, 0f, 0f, u0, v1, 0f)
            addVertex(out, x, y1, z0, 1f, 0f, 0f, u0, v0, 0f)
            addVertex(out, x, y1, z1, 1f, 0f, 0f, u1, v0, 0f)
            addVertex(out, x, y0, z0, 1f, 0f, 0f, u0, v1, 0f)
            addVertex(out, x, y1, z1, 1f, 0f, 0f, u1, v0, 0f)
            addVertex(out, x, y0, z1, 1f, 0f, 0f, u1, v1, 0f)
        }
    }

    fun addBoxMesh(
        out: MutableList<Float>,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        tile: Int,
        @Suppress("UNUSED_PARAMETER") uScale: Float = 1f,
        @Suppress("UNUSED_PARAMETER") vScale: Float = 1f,
        emissive: Float = 0f,
        includeTop: Boolean = true,
        includeBottom: Boolean = true
    ) {
        val uv = tileBounds(tile)
        val u0 = uv[0]; val v0 = uv[1]; val u1 = uv[2]; val v1 = uv[3]

        // Front (+Z)
        addVertex(out, minX, minY, maxZ, 0f, 0f, 1f, u0, v1, emissive)
        addVertex(out, maxX, minY, maxZ, 0f, 0f, 1f, u1, v1, emissive)
        addVertex(out, maxX, maxY, maxZ, 0f, 0f, 1f, u1, v0, emissive)
        addVertex(out, minX, minY, maxZ, 0f, 0f, 1f, u0, v1, emissive)
        addVertex(out, maxX, maxY, maxZ, 0f, 0f, 1f, u1, v0, emissive)
        addVertex(out, minX, maxY, maxZ, 0f, 0f, 1f, u0, v0, emissive)

        // Back (-Z)
        addVertex(out, maxX, minY, minZ, 0f, 0f, -1f, u0, v1, emissive)
        addVertex(out, minX, minY, minZ, 0f, 0f, -1f, u1, v1, emissive)
        addVertex(out, minX, maxY, minZ, 0f, 0f, -1f, u1, v0, emissive)
        addVertex(out, maxX, minY, minZ, 0f, 0f, -1f, u0, v1, emissive)
        addVertex(out, minX, maxY, minZ, 0f, 0f, -1f, u1, v0, emissive)
        addVertex(out, maxX, maxY, minZ, 0f, 0f, -1f, u0, v0, emissive)

        // Left (-X)
        addVertex(out, minX, minY, minZ, -1f, 0f, 0f, u0, v1, emissive)
        addVertex(out, minX, minY, maxZ, -1f, 0f, 0f, u1, v1, emissive)
        addVertex(out, minX, maxY, maxZ, -1f, 0f, 0f, u1, v0, emissive)
        addVertex(out, minX, minY, minZ, -1f, 0f, 0f, u0, v1, emissive)
        addVertex(out, minX, maxY, maxZ, -1f, 0f, 0f, u1, v0, emissive)
        addVertex(out, minX, maxY, minZ, -1f, 0f, 0f, u0, v0, emissive)

        // Right (+X)
        addVertex(out, maxX, minY, maxZ, 1f, 0f, 0f, u0, v1, emissive)
        addVertex(out, maxX, minY, minZ, 1f, 0f, 0f, u1, v1, emissive)
        addVertex(out, maxX, maxY, minZ, 1f, 0f, 0f, u1, v0, emissive)
        addVertex(out, maxX, minY, maxZ, 1f, 0f, 0f, u0, v1, emissive)
        addVertex(out, maxX, maxY, minZ, 1f, 0f, 0f, u1, v0, emissive)
        addVertex(out, maxX, maxY, maxZ, 1f, 0f, 0f, u0, v0, emissive)

        if (includeTop) {
            addVertex(out, minX, maxY, maxZ, 0f, 1f, 0f, u0, v1, emissive)
            addVertex(out, maxX, maxY, maxZ, 0f, 1f, 0f, u1, v1, emissive)
            addVertex(out, maxX, maxY, minZ, 0f, 1f, 0f, u1, v0, emissive)
            addVertex(out, minX, maxY, maxZ, 0f, 1f, 0f, u0, v1, emissive)
            addVertex(out, maxX, maxY, minZ, 0f, 1f, 0f, u1, v0, emissive)
            addVertex(out, minX, maxY, minZ, 0f, 1f, 0f, u0, v0, emissive)
        }
        if (includeBottom) {
            addVertex(out, minX, minY, minZ, 0f, -1f, 0f, u0, v1, emissive)
            addVertex(out, maxX, minY, minZ, 0f, -1f, 0f, u1, v1, emissive)
            addVertex(out, maxX, minY, maxZ, 0f, -1f, 0f, u1, v0, emissive)
            addVertex(out, minX, minY, minZ, 0f, -1f, 0f, u0, v1, emissive)
            addVertex(out, maxX, minY, maxZ, 0f, -1f, 0f, u1, v0, emissive)
            addVertex(out, minX, minY, maxZ, 0f, -1f, 0f, u0, v0, emissive)
        }
    }

    private data class QuadRect(val minX: Float, val minZ: Float, val maxX: Float, val maxZ: Float)
}
