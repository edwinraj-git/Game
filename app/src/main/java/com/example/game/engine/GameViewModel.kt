package com.example.game.engine

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.GameSaveRepository
import com.example.data.GameSettings
import com.example.data.PlayerProgress
import com.example.data.WeaponType
import com.example.game.map.UrbanMapGenerator
import com.example.game.map.UrbanWorldMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameSaveRepository(application)
    val soundEngine = SoundEngine(application)
    val worldMap: UrbanWorldMap = UrbanMapGenerator.generate()
    val simulation = GameSimulation(worldMap, soundEngine)

    val progress: StateFlow<PlayerProgress> = repository.progressFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProgress())

    val settings: StateFlow<GameSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GameSettings())

    private val _hudSnapshot = MutableStateFlow(HudSnapshot())
    val hudSnapshot: StateFlow<HudSnapshot> = _hudSnapshot.asStateFlow()

    private val _lastVictoryResult = MutableStateFlow<VictorySummary?>(null)
    val lastVictoryResult: StateFlow<VictorySummary?> = _lastVictoryResult.asStateFlow()

    init {
        viewModelScope.launch {
            settings.collect { s ->
                simulation.settings = s
                soundEngine.setVolume(s.soundVolume)
            }
        }

        simulation.onLevelCompleted = { level, kills, headshots, creditsEarned ->
            viewModelScope.launch(Dispatchers.IO) {
                val unlocked = repository.recordLevelComplete(level, kills, headshots, creditsEarned)
                _lastVictoryResult.value = VictorySummary(
                    level = level,
                    kills = kills,
                    headshots = headshots,
                    creditsEarned = creditsEarned,
                    newlyUnlockedWeapons = unlocked
                )
            }
        }

        // Poll simulation snapshot at ~30Hz for Compose HUD without allocating inside GL draw
        viewModelScope.launch {
            while (isActive) {
                _hudSnapshot.value = simulation.snapshot()
                delay(33L)
            }
        }
    }

    fun startMission(level: Int) {
        _lastVictoryResult.value = null
        viewModelScope.launch {
            repository.selectLevel(level)
        }
        simulation.startLevel(level, progress.value, settings.value)
        _hudSnapshot.value = simulation.snapshot()
    }

    fun selectLevel(level: Int) {
        viewModelScope.launch {
            repository.selectLevel(level)
        }
    }

    fun equipWeapon(slot: Int, weapon: WeaponType) {
        viewModelScope.launch {
            repository.equipWeapon(slot, weapon)
        }
    }

    fun unlockWeaponWithCredits(weapon: WeaponType) {
        viewModelScope.launch {
            repository.unlockWeaponWithCredits(weapon)
        }
    }

    fun updateSettings(newSettings: GameSettings) {
        viewModelScope.launch {
            repository.updateSettings(newSettings)
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetProgress()
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}

data class VictorySummary(
    val level: Int,
    val kills: Int,
    val headshots: Int,
    val creditsEarned: Int,
    val newlyUnlockedWeapons: List<WeaponType>
)
