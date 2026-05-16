package com.ravetech.drive.domain

import com.ravetech.drive.domain.model.RaceRun
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GhostCar @Inject constructor() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _ghostProgress = MutableStateFlow(0.0)
    val ghostProgress: StateFlow<Double> = _ghostProgress.asStateFlow()

    private var ghostDeltaAt660ft: Double? = null

    private var replayJob: Job? = null
    private var personalBestRun: RaceRun? = null

    fun loadPersonalBest(run: RaceRun?) {
        personalBestRun = run
    }

    fun startReplay() {
        val pb = personalBestRun ?: return
        replayJob?.cancel()
        _ghostProgress.value = 0.0

        replayJob = scope.launch {
            val totalEt = pb.et
            val tickMs = 50L
            var elapsed = 0.0

            while (elapsed <= totalEt) {
                val progress = (elapsed / totalEt).coerceIn(0.0, 1.0)
                _ghostProgress.value = progress
                delay(tickMs)
                elapsed += tickMs / 1000.0
            }
            _ghostProgress.value = 1.0
        }
    }

    fun stopReplay() {
        replayJob?.cancel()
        _ghostProgress.value = 0.0
    }

    fun computeDeltaAt660ft(currentSplit660: Double?) {
        val pbSplit660 = personalBestRun?.split660ft ?: return
        val current = currentSplit660 ?: return
        ghostDeltaAt660ft = current - pbSplit660  // positive = you're slower
    }

    fun getDeltaAt660ft(): Double? = ghostDeltaAt660ft

    /** Compute progress (0.0–1.0) for a given elapsed time based on the loaded PB's ET. */
    fun progressAt(elapsedS: Double): Double {
        val pb = personalBestRun ?: return 0.0
        return (elapsedS / pb.et).coerceIn(0.0, 1.0)
    }

    /** Returns null when no run is loaded; otherwise delegates to [progressAt]. */
    fun safeProgressAt(elapsedS: Double): Double? {
        if (personalBestRun == null) return null
        return progressAt(elapsedS)
    }

    /** Delta in seconds at 660ft: positive = slower than PB, negative = ahead of PB. */
    fun deltaAt660ft(myTime660: Double): Double {
        val pbSplit660 = personalBestRun?.split660ft ?: return 0.0
        return myTime660 - pbSplit660
    }
}
