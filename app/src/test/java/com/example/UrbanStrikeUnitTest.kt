package com.example

import com.example.data.WeaponType
import com.example.data.enemyCountForLevel
import com.example.data.isBossLevel
import com.example.game.map.UrbanMapGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrbanStrikeUnitTest {

    @Test
    fun `unlimited level progression puts boss every 3rd level`() {
        assertFalse(isBossLevel(1))
        assertFalse(isBossLevel(2))
        assertTrue(isBossLevel(3))
        assertFalse(isBossLevel(4))
        assertFalse(isBossLevel(5))
        assertTrue(isBossLevel(6))
        assertTrue(isBossLevel(300))

        assertEquals(1, enemyCountForLevel(1))
        assertEquals(2, enemyCountForLevel(2))
        assertEquals(4, enemyCountForLevel(4))
        assertEquals(5, enemyCountForLevel(5))
        assertTrue(enemyCountForLevel(3) >= 1)
    }

    @Test
    fun `500m urban map contains dense blocks, enterable stairs, rooftops, and boss arena`() {
        val map = UrbanMapGenerator.generate()
        assertEquals(500f, map.mapSize)
        assertEquals(10, map.gridCount)
        assertTrue(map.minimapBlocks.any { it.isEnterable })
        assertTrue(map.minimapBlocks.any { it.isBossArena })
        assertTrue(map.rooftopSpawns.isNotEmpty())
        assertTrue(map.streetSpawns.size >= 100)
        assertTrue(map.streetLights.size >= 100)

        // Verify perimeter wall stops raycast at 500m boundary
        val hitDist = map.raycastStatic(495f, 1.5f, 250f, 1f, 0f, 0f, 50f)
        assertTrue(hitDist < 10f)
    }

    @Test
    fun `all 5 weapon types are configured with valid headshot damage and ammo`() {
        assertEquals(5, WeaponType.entries.size)
        WeaponType.entries.forEach { w ->
            assertTrue(w.damage > 0)
            assertTrue(w.bossHeadshotDamage > 0)
            assertTrue(w.magSize > 0)
            assertTrue(w.reserveMax >= w.magSize)
        }
    }
}
