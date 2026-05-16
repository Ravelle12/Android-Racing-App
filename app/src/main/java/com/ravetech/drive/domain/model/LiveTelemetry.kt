package com.ravetech.drive.domain.model

data class LiveTelemetry(
    val speedKph: Double = 0.0,
    val gForce: Double = 0.0,
    val distanceM: Double = 0.0,
    val elapsedS: Double = 0.0,
    val peakSpeedKph: Double = 0.0,
    val peakGForce: Double = 0.0,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val time0to60: Double? = null,
    val time0to100: Double? = null,
    val time0to160: Double? = null,
    val time0to200: Double? = null,
    val split60ft: Double? = null,
    val split330ft: Double? = null,
    val split660ft: Double? = null,
    val split1000ft: Double? = null,
    val split1320ft: Double? = null,
    val trapSpeedKph: Double? = null
)
