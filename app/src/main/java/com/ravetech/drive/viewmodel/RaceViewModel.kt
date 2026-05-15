package com.ravetech.drive.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ravetech.drive.domain.TelemetryAggregator
import com.ravetech.drive.domain.model.DraggyFrame
import com.ravetech.drive.domain.model.LiveTelemetry
import com.ravetech.drive.domain.model.RaceRun
import com.ravetech.drive.domain.model.RunEvent
import com.ravetech.drive.service.DriveService
import com.ravetech.drive.ui.screen.RaceTab
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.min

@HiltViewModel
class RaceViewModel @Inject constructor(
    private val aggregator: TelemetryAggregator
) : ViewModel() {

    val telemetry: StateFlow<LiveTelemetry> = DriveService.telemetry
    val personalBest: StateFlow<RaceRun?> = DriveService.personalBest

    private val _ghostProgress = MutableStateFlow(-1.0)
    val ghostProgress: StateFlow<Double> = _ghostProgress.asStateFlow()

    private val _ghostEnabled = MutableStateFlow(false)
    val ghostEnabled: StateFlow<Boolean> = _ghostEnabled.asStateFlow()

    private val _ghostDelta = MutableStateFlow<Double?>(null)
    val ghostDelta: StateFlow<Double?> = _ghostDelta.asStateFlow()

    private val _selectedTab = MutableStateFlow(RaceTab.RACE)
    val selectedTab: StateFlow<RaceTab> = _selectedTab.asStateFlow()

    private val _locationLabel = MutableStateFlow("Any location")
    val locationLabel: StateFlow<String> = _locationLabel.asStateFlow()

    private val _commentaryText = MutableStateFlow<String?>(null)
    val commentaryText: StateFlow<String?> = _commentaryText.asStateFlow()

    private var simulateJob: Job? = null

    init {
        viewModelScope.launch {
            DriveService.runEvents.collect { event ->
                if (event is RunEvent.RunComplete) {
                    val run = event.run
                    _commentaryText.value =
                        "Run complete: ET ${String.format("%.3f", run.et)}s, " +
                        "trap ${run.trapSpeedKph?.let { "${it.toInt()} km/h" } ?: "—"}"
                }
            }
        }

        viewModelScope.launch {
            DriveService.telemetry.collect { t ->
                val pb = personalBest.value
                if (_ghostEnabled.value && pb != null && t.distanceM >= 201.0) {
                    val pbTime660 = pb.split660ft
                    val myTime660 = t.split660ft
                    if (pbTime660 != null && myTime660 != null) {
                        _ghostDelta.value = myTime660 - pbTime660
                    }
                }

                // Update location label based on coords (Dezzi Raceway: lat≈-29.7, lon≈31.0)
                val lat = t.latitude ?: return@collect
                val lon = t.longitude ?: return@collect
                if (lat in -29.8..-29.6 && lon in 30.9..31.1) {
                    _locationLabel.value = "Dezzi Raceway"
                } else {
                    _locationLabel.value = "Any location"
                }
            }
        }
    }

    fun selectTab(tab: RaceTab) { _selectedTab.value = tab }

    fun toggleGhost() {
        _ghostEnabled.value = !_ghostEnabled.value
        if (!_ghostEnabled.value) {
            _ghostProgress.value = -1.0
            _ghostDelta.value = null
        }
    }

    fun simulateRun() {
        simulateJob?.cancel()
        aggregator.reset()
        simulateJob = viewModelScope.launch(Dispatchers.Default) {
            aggregator.onLaunch()
            var timeMs = 0L
            // Acceleration curve: targets 0→60 in ~2.3s, 0→100 in ~5.4s, 0→160 in ~9.1s, ET~11.78s at ~178kph
            while (timeMs <= 12500) {
                val t = timeMs / 1000.0
                val speedKph = simulatedSpeedKph(t)
                val frame = DraggyFrame.Position(
                    speedKph = speedKph,
                    lat = -29.7,
                    lon = 31.0,
                    timestamp = System.currentTimeMillis()
                )
                aggregator.update(frame)

                val pb = personalBest.value
                if (_ghostEnabled.value && pb != null) {
                    val pbET = pb.et
                    val ghostT = min(t / pbET, 1.0)
                    _ghostProgress.value = ghostT
                }

                delay(50)
                timeMs += 50
            }
        }
    }

    fun resetRun() {
        simulateJob?.cancel()
        aggregator.reset()
        _ghostProgress.value = if (_ghostEnabled.value) 0.0 else -1.0
        _ghostDelta.value = null
        _commentaryText.value = null
    }

    /** Smooth speed curve matching real-world drag run targets */
    private fun simulatedSpeedKph(t: Double): Double {
        return when {
            t <= 0.0 -> 0.0
            t <= 2.3 -> t * (60.0 / 2.3)
            t <= 5.4 -> 60.0 + (t - 2.3) * (40.0 / 3.1)
            t <= 9.1 -> 100.0 + (t - 5.4) * (60.0 / 3.7)
            t <= 11.78 -> 160.0 + (t - 9.1) * (18.0 / 2.68)
            else -> 178.0
        }
    }
}
