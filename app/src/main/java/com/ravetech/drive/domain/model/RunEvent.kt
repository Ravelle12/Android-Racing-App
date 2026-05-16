package com.ravetech.drive.domain.model

sealed class RunEvent {
    data object LaunchDetected : RunEvent()
    data object RunAborted : RunEvent()
    data class SplitUpdate(
        val distanceM: Double,
        val speedKph: Double,
        val elapsedS: Double,
        val splits: Map<String, Double>
    ) : RunEvent()
    data class RunComplete(val run: RaceRun) : RunEvent()
}
