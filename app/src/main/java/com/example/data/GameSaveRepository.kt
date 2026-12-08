package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.urbanStrikeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "urban_strike_save"
)

class GameSaveRepository(private val context: Context) {

    private object Keys {
        val HIGHEST_LEVEL = intPreferencesKey("highest_unlocked_level")
        val SELECTED_LEVEL = intPreferencesKey("selected_level")
        val CREDITS = intPreferencesKey("credits")
        val TOTAL_KILLS = intPreferencesKey("total_kills")
        val TOTAL_HEADSHOTS = intPreferencesKey("total_headshots")
        val UNLOCKED_WEAPONS = stringSetPreferencesKey("unlocked_weapons")
        val SLOT1_WEAPON = stringPreferencesKey("slot1_weapon")
        val SLOT2_WEAPON = stringPreferencesKey("slot2_weapon")

        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val SENSITIVITY = floatPreferencesKey("sensitivity")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val ENVIRONMENT_TIME = stringPreferencesKey("environment_time")
        val INVERT_Y = booleanPreferencesKey("invert_y")
    }

    val progressFlow: Flow<PlayerProgress> = context.urbanStrikeDataStore.data.map { prefs ->
        val defaultUnlocked = setOf(WeaponType.PISTOL.id, WeaponType.ASSAULT_RIFLE.id)
        val unlocked = prefs[Keys.UNLOCKED_WEAPONS]?.takeIf { it.isNotEmpty() } ?: defaultUnlocked
        PlayerProgress(
            highestUnlockedLevel = (prefs[Keys.HIGHEST_LEVEL] ?: 1).coerceAtLeast(1),
            selectedLevel = (prefs[Keys.SELECTED_LEVEL] ?: 1).coerceAtLeast(1),
            credits = (prefs[Keys.CREDITS] ?: 0).coerceAtLeast(0),
            totalKills = (prefs[Keys.TOTAL_KILLS] ?: 0).coerceAtLeast(0),
            totalHeadshots = (prefs[Keys.TOTAL_HEADSHOTS] ?: 0).coerceAtLeast(0),
            unlockedWeaponIds = unlocked + defaultUnlocked,
            slot1WeaponId = prefs[Keys.SLOT1_WEAPON] ?: WeaponType.ASSAULT_RIFLE.id,
            slot2WeaponId = prefs[Keys.SLOT2_WEAPON] ?: WeaponType.PISTOL.id
        )
    }

    val settingsFlow: Flow<GameSettings> = context.urbanStrikeDataStore.data.map { prefs ->
        GameSettings(
            graphicsQuality = GraphicsQuality.fromName(prefs[Keys.GRAPHICS_QUALITY]),
            sensitivity = (prefs[Keys.SENSITIVITY] ?: 1.0f).coerceIn(0.3f, 2.5f),
            soundVolume = (prefs[Keys.SOUND_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            environmentTime = EnvironmentTime.fromName(prefs[Keys.ENVIRONMENT_TIME]),
            invertY = prefs[Keys.INVERT_Y] ?: false
        )
    }

    suspend fun selectLevel(level: Int) {
        context.urbanStrikeDataStore.edit { prefs ->
            prefs[Keys.SELECTED_LEVEL] = level.coerceAtLeast(1)
        }
    }

    suspend fun recordLevelComplete(
        completedLevel: Int,
        kills: Int,
        headshots: Int,
        creditsEarned: Int
    ): List<WeaponType> {
        val newlyUnlocked = mutableListOf<WeaponType>()
        context.urbanStrikeDataStore.edit { prefs ->
            val currentHighest = prefs[Keys.HIGHEST_LEVEL] ?: 1
            val nextLevel = completedLevel + 1
            if (nextLevel > currentHighest) {
                prefs[Keys.HIGHEST_LEVEL] = nextLevel
            }
            prefs[Keys.SELECTED_LEVEL] = nextLevel
            prefs[Keys.CREDITS] = (prefs[Keys.CREDITS] ?: 0) + creditsEarned
            prefs[Keys.TOTAL_KILLS] = (prefs[Keys.TOTAL_KILLS] ?: 0) + kills
            prefs[Keys.TOTAL_HEADSHOTS] = (prefs[Keys.TOTAL_HEADSHOTS] ?: 0) + headshots

            val existing = prefs[Keys.UNLOCKED_WEAPONS]
                ?: setOf(WeaponType.PISTOL.id, WeaponType.ASSAULT_RIFLE.id)
            val updated = existing.toMutableSet()
            WeaponType.entries.forEach { weapon ->
                if (nextLevel >= weapon.unlockLevel && weapon.id !in updated) {
                    updated.add(weapon.id)
                    newlyUnlocked.add(weapon)
                }
            }
            prefs[Keys.UNLOCKED_WEAPONS] = updated
        }
        return newlyUnlocked
    }

    suspend fun unlockWeaponWithCredits(weapon: WeaponType): Boolean {
        var success = false
        context.urbanStrikeDataStore.edit { prefs ->
            val credits = prefs[Keys.CREDITS] ?: 0
            val unlocked = (prefs[Keys.UNLOCKED_WEAPONS]
                ?: setOf(WeaponType.PISTOL.id, WeaponType.ASSAULT_RIFLE.id)).toMutableSet()
            if (weapon.id in unlocked) {
                success = true
            } else if (credits >= weapon.creditUnlockCost) {
                prefs[Keys.CREDITS] = credits - weapon.creditUnlockCost
                unlocked.add(weapon.id)
                prefs[Keys.UNLOCKED_WEAPONS] = unlocked
                success = true
            }
        }
        return success
    }

    suspend fun equipWeapon(slotIndex: Int, weapon: WeaponType) {
        context.urbanStrikeDataStore.edit { prefs ->
            val currentSlot1 = prefs[Keys.SLOT1_WEAPON] ?: WeaponType.ASSAULT_RIFLE.id
            val currentSlot2 = prefs[Keys.SLOT2_WEAPON] ?: WeaponType.PISTOL.id
            if (slotIndex == 1) {
                if (currentSlot2 == weapon.id) {
                    prefs[Keys.SLOT2_WEAPON] = currentSlot1
                }
                prefs[Keys.SLOT1_WEAPON] = weapon.id
            } else {
                if (currentSlot1 == weapon.id) {
                    prefs[Keys.SLOT1_WEAPON] = currentSlot2
                }
                prefs[Keys.SLOT2_WEAPON] = weapon.id
            }
        }
    }

    suspend fun updateSettings(settings: GameSettings) {
        context.urbanStrikeDataStore.edit { prefs ->
            prefs[Keys.GRAPHICS_QUALITY] = settings.graphicsQuality.name
            prefs[Keys.SENSITIVITY] = settings.sensitivity.coerceIn(0.3f, 2.5f)
            prefs[Keys.SOUND_VOLUME] = settings.soundVolume.coerceIn(0f, 1f)
            prefs[Keys.ENVIRONMENT_TIME] = settings.environmentTime.name
            prefs[Keys.INVERT_Y] = settings.invertY
        }
    }

    suspend fun resetProgress() {
        context.urbanStrikeDataStore.edit { prefs ->
            prefs[Keys.HIGHEST_LEVEL] = 1
            prefs[Keys.SELECTED_LEVEL] = 1
            prefs[Keys.CREDITS] = 0
            prefs[Keys.TOTAL_KILLS] = 0
            prefs[Keys.TOTAL_HEADSHOTS] = 0
            prefs[Keys.UNLOCKED_WEAPONS] = setOf(WeaponType.PISTOL.id, WeaponType.ASSAULT_RIFLE.id)
            prefs[Keys.SLOT1_WEAPON] = WeaponType.ASSAULT_RIFLE.id
            prefs[Keys.SLOT2_WEAPON] = WeaponType.PISTOL.id
        }
    }
}
