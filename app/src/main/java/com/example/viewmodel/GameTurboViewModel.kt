package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.GameItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class PerformanceProfile {
    PERFORMANCE, BALANCED, BATTERY_SAVER
}

enum class BoostState {
    STABLE, OPTIMIZING, OPTIMIZED
}

data class DashboardState(
    val selectedProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val selectedRefreshRate: Int = 90, // 60, 90, 120, 144
    val currentFps: Int = 90,
    val cpuUsage: Int = 38,
    val gpuUsage: Int = 29,
    val ramUsedGb: Double = 4.9,
    val ramTotalGb: Double = 8.0,
    val currentTempCelsius: Int = 41,
    val gamesList: List<GameItem> = emptyList(),
    val boostState: BoostState = BoostState.STABLE,
    val boostProgress: Float = 0f,
    val boostKilledProcessesCount: Int = 0,
    val boostRamFreedGb: Double = 0.0,
    val launchedGame: GameItem? = null,
    val isAutoRefresherActive: Boolean = true,
    // Historical stats (for drawing live rolling charts)
    val fpsHistory: List<Int> = List(15) { 90 },
    val cpuHistory: List<Int> = List(15) { 38 }
)

class GameTurboViewModel : ViewModel() {

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    private var simulationJob: Job? = null

    init {
        // Core game roster
        val defaultGames = listOf(
            GameItem("1", "Genshin Impact", "RPG", 8, 4.7f, "#FF2E55"),
            GameItem("2", "PUBG Mobile", "Battle Royale", 24, 4.6f, "#FFFFD6"),
            GameItem("3", "Call of Duty", "Shooter", 15, 4.8f, "#00E5FF"),
            GameItem("4", "Asphalt Legends", "Racing", 5, 4.5f, "#00E676"),
            GameItem("5", "Minecraft", "Sandbox", 12, 4.9f, "#00E5FF")
        )
        _state.update { it.copy(gamesList = defaultGames) }
        startStatsSimulation()
    }

    private fun startStatsSimulation() {
        simulationJob?.cancel()
        simulationJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                if (_state.value.boostState != BoostState.OPTIMIZING) {
                    _state.update { currState ->
                        val (targetFps, activeCpuSpread, activeGpuSpread, targetTemp) = when (currState.selectedProfile) {
                            PerformanceProfile.PERFORMANCE -> {
                                Quadruple(currState.selectedRefreshRate, 65..85, 55..75, 52)
                            }
                            PerformanceProfile.BALANCED -> {
                                val balancedFps = if (currState.selectedRefreshRate > 90) 90 else currState.selectedRefreshRate
                                Quadruple(balancedFps, 30..45, 25..38, 41)
                            }
                            PerformanceProfile.BATTERY_SAVER -> {
                                Quadruple(60, 15..25, 12..20, 34)
                            }
                        }

                        // Jitter simulator
                        val randomJitter = if (Random.nextBoolean()) Random.nextInt(-2, 1) else 0
                        val rawFps = targetFps + randomJitter
                        val finalFps = if (rawFps < 10) 10 else rawFps

                        val nextCpu = Random.nextInt(activeCpuSpread.first, activeCpuSpread.last + 1)
                        val nextGpu = Random.nextInt(activeGpuSpread.first, activeGpuSpread.last + 1)
                        
                        // Drift temp toward target
                        val tempDiff = targetTemp - currState.currentTempCelsius
                        val tempShift = when {
                            tempDiff > 0 -> 1
                            tempDiff < 0 -> -1
                            else -> 0
                        }
                        val nextTemp = currState.currentTempCelsius + tempShift

                        // RAM utilization drift
                        val ramShift = Random.nextDouble(-0.1, 0.1)
                        val nextRawRam = currState.ramUsedGb + ramShift
                        val finalRam = nextRawRam.coerceIn(2.5, currState.ramTotalGb - 0.5)

                        // Rolling limits to 15 entries
                        val nextFpsHist = (currState.fpsHistory.drop(1) + finalFps)
                        val nextCpuHist = (currState.cpuHistory.drop(1) + nextCpu)

                        currState.copy(
                            currentFps = finalFps,
                            cpuUsage = nextCpu,
                            gpuUsage = nextGpu,
                            currentTempCelsius = nextTemp,
                            ramUsedGb = String.format("%.1f", finalRam).toDouble(),
                            fpsHistory = nextFpsHist,
                            cpuHistory = nextCpuHist
                        )
                    }
                }
            }
        }
    }

    fun selectProfile(profile: PerformanceProfile) {
        _state.update {
            val defaultFps = when (profile) {
                PerformanceProfile.PERFORMANCE -> it.selectedRefreshRate
                PerformanceProfile.BALANCED -> if (it.selectedRefreshRate > 90) 90 else it.selectedRefreshRate
                PerformanceProfile.BATTERY_SAVER -> 60
            }
            it.copy(selectedProfile = profile, currentFps = defaultFps)
        }
    }

    fun setRefreshRate(hz: Int) {
        _state.update {
            val adjustedFps = when (it.selectedProfile) {
                PerformanceProfile.PERFORMANCE -> hz
                PerformanceProfile.BALANCED -> if (hz > 90) 90 else hz
                PerformanceProfile.BATTERY_SAVER -> 60
            }
            it.copy(selectedRefreshRate = hz, currentFps = adjustedFps)
        }
    }

    fun addCustomGame(name: String, genre: String, selectColorIndex: Int) {
        if (name.isBlank()) return
        val colors = listOf("#00E5FF", "#FF2E55", "#00E676", "#FFFFD6")
        val colorHex = colors.getOrElse(selectColorIndex) { "#00E5FF" }
        _state.update {
            val updated = it.gamesList.toMutableList().apply {
                add(0, GameItem(
                    id = System.currentTimeMillis().toString(),
                    name = name,
                    genre = genre,
                    accentColorHex = colorHex
                ))
            }
            it.copy(gamesList = updated)
        }
    }

    fun incrementPlayCount(gameId: String) {
        _state.update { state ->
            val updated = state.gamesList.map { game ->
                if (game.id == gameId) game.copy(playCount = game.playCount + 1) else game
            }
            state.copy(gamesList = updated)
        }
    }

    fun requestPerformanceBoost() {
        if (_state.value.boostState == BoostState.OPTIMIZING) return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    boostState = BoostState.OPTIMIZING,
                    boostProgress = 0f
                )
            }

            // Simulate progress ticks for glorious animation
            for (i in 1..10) {
                delay(220)
                _state.update { it.copy(boostProgress = i * 0.1f) }
            }

            val processesKilled = (8..19).random()
            val savedGb = String.format("%.1f", Random.nextDouble(1.1, 1.8)).toDouble()

            _state.update {
                val postRam = (it.ramUsedGb - savedGb).coerceIn(2.5, it.ramTotalGb)
                it.copy(
                    boostState = BoostState.OPTIMIZED,
                    boostRamFreedGb = savedGb,
                    boostKilledProcessesCount = processesKilled,
                    ramUsedGb = String.format("%.1f", postRam).toDouble(),
                    // Spike stats temporarily down reflecting optimization
                    cpuUsage = Random.nextInt(12, 19),
                    gpuUsage = Random.nextInt(8, 14)
                )
            }

            // Keep optimized screen visible for a beautiful review, then restore
            delay(3000)
            _state.update { it.copy(boostState = BoostState.STABLE) }
        }
    }

    fun selectGameToLaunch(game: GameItem?) {
        _state.update { it.copy(launchedGame = game) }
        if (game != null) {
            incrementPlayCount(game.id)
        }
    }

    data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
