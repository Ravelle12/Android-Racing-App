package com.ravetech.drive.domain.model

sealed class DraggyFrame {
    data class Speed(val kph: Double) : DraggyFrame()
    data class Position(
        val speedKph: Double,
        val lat: Double,
        val lon: Double,
        val timestamp: Long
    ) : DraggyFrame()
}
