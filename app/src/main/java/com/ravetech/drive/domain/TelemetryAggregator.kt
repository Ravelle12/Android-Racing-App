package com.ravetech.drive.domain

import com.ravetech.drive.domain.model.DraggyFrame
import com.ravetech.drive.domain.model.LiveTelemetry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TelemetryAggregator @Inject constructor() {

    private val _telemetry = MutableStateFlow(LiveTelemetry())
    val telemetry: StateFlow<LiveTelemetry> = _telemetry.asStateFlow()

    private var distanceM = 0.0
    private var startTime = 0L
    private var lastSpeedKph = 0.0
    private var lastFrameTime = 0L
    private var running = false

    private var split60ft: Double? = null
    private var split330ft: Double? = null
    private var split660ft: Double? = null
    private var split1000ft: Double? = null
    private var split1320ft: Double? = null
    private var trapSpeedKph: Double? = null

    private var time0to60: Double? = null
    private var time0to100: Double? = null
    private var time0to160: Double? = null
    private var time0to200: Double? = null

    private val splitFired = mutableSetOf<String>()
    private val benchmarkFired = mutableSetOf<String>()

    fun reset() {
        distanceM = 0.0
        startTime = 0L
        lastSpeedKph = 0.0
        lastFrameTime = 0L
        running = false
        split60ft = null
        split330ft = null
        split660ft = null
        split1000ft = null
        split1320ft = null
        trapSpeedKph = null
        time0to60 = null
        time0to100 = null
        time0to160 = null
        time0to200 = null
        splitFired.clear()
        benchmarkFired.clear()
        _telemetry.value = LiveTelemetry()
    }

    fun onLaunch() {
        running = true
        startTime = System.currentTimeMillis()
        lastFrameTime = startTime
    }

    fun onSplitUpdate(splitDistanceM: Double, elapsedS: Double) {
        when {
            splitDistanceM >= 18.288 && "60ft" !in splitFired -> {
                splitFired.add("60ft"); split60ft = elapsedS
            }
            splitDistanceM >= 100.584 && "330ft" !in splitFired -> {
                splitFired.add("330ft"); split330ft = elapsedS
            }
            splitDistanceM >= 201.168 && "660ft" !in splitFired -> {
                splitFired.add("660ft"); split660ft = elapsedS
            }
            splitDistanceM >= 304.8 && "1000ft" !in splitFired -> {
                splitFired.add("1000ft"); split1000ft = elapsedS
            }
        }
    }

    fun update(frame: DraggyFrame) {
        val speedKph = when (frame) {
            is DraggyFrame.Speed -> frame.kph
            is DraggyFrame.Position -> frame.speedKph
        }

        val now = System.currentTimeMillis()
        val current = _telemetry.value

        // G-force calculation
        val dtSeconds = if (lastFrameTime > 0 && lastFrameTime != startTime) {
            (now - lastFrameTime) / 1000.0
        } else 0.0

        val gForce = if (dtSeconds > 0) {
            val deltaSpeedMs = (speedKph - lastSpeedKph) / 3.6
            (deltaSpeedMs / dtSeconds / 9.81).coerceIn(-5.0, 5.0)
        } else current.gForce

        lastFrameTime = now

        val elapsedS = if (running && startTime > 0) (now - startTime) / 1000.0 else current.elapsedS

        if (running) {
            val dtDist = if (lastFrameTime > 0) {
                val avgMs = ((lastSpeedKph + speedKph) / 2.0) / 3.6
                avgMs * dtSeconds
            } else 0.0
            distanceM += dtDist

            // Velocity benchmarks
            if (lastSpeedKph < 60.0 && speedKph >= 60.0 && "0to60" !in benchmarkFired) {
                benchmarkFired.add("0to60"); time0to60 = elapsedS
            }
            if (lastSpeedKph < 100.0 && speedKph >= 100.0 && "0to100" !in benchmarkFired) {
                benchmarkFired.add("0to100"); time0to100 = elapsedS
            }
            if (lastSpeedKph < 160.0 && speedKph >= 160.0 && "0to160" !in benchmarkFired) {
                benchmarkFired.add("0to160"); time0to160 = elapsedS
            }
            if (lastSpeedKph < 200.0 && speedKph >= 200.0 && "0to200" !in benchmarkFired) {
                benchmarkFired.add("0to200"); time0to200 = elapsedS
            }

            // Distance splits
            if (distanceM >= 18.288 && "60ft" !in splitFired) {
                splitFired.add("60ft"); split60ft = elapsedS
            }
            if (distanceM >= 100.584 && "330ft" !in splitFired) {
                splitFired.add("330ft"); split330ft = elapsedS
            }
            if (distanceM >= 201.168 && "660ft" !in splitFired) {
                splitFired.add("660ft"); split660ft = elapsedS
            }
            if (distanceM >= 304.8 && "1000ft" !in splitFired) {
                splitFired.add("1000ft"); split1000ft = elapsedS
            }
            if (distanceM >= 402.336 && "1320ft" !in splitFired) {
                splitFired.add("1320ft")
                split1320ft = elapsedS
                trapSpeedKph = speedKph
            }
        }

        lastSpeedKph = speedKph

        val lat = (frame as? DraggyFrame.Position)?.lat
        val lon = (frame as? DraggyFrame.Position)?.lon

        _telemetry.value = current.copy(
            speedKph = speedKph,
            gForce = if (dtSeconds > 0) gForce else current.gForce,
            distanceM = distanceM,
            elapsedS = elapsedS,
            peakSpeedKph = maxOf(current.peakSpeedKph, speedKph),
            peakGForce = maxOf(current.peakGForce, kotlin.math.abs(gForce)),
            latitude = lat ?: current.latitude,
            longitude = lon ?: current.longitude,
            time0to60 = time0to60,
            time0to100 = time0to100,
            time0to160 = time0to160,
            time0to200 = time0to200,
            split60ft = split60ft,
            split330ft = split330ft,
            split660ft = split660ft,
            split1000ft = split1000ft,
            split1320ft = split1320ft,
            trapSpeedKph = trapSpeedKph
        )
    }
}
