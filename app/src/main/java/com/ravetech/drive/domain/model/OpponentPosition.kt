package com.ravetech.drive.domain.model

data class OpponentPosition(
    val progress: Double,  // 0.0–1.0
    val speedKph: Double,
    val timestamp: Long
)
