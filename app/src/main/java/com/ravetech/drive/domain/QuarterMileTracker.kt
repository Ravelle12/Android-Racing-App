package com.ravetech.drive.domain

import com.ravetech.drive.domain.model.DraggyFrame
import com.ravetech.drive.domain.model.RaceRun
import com.ravetech.drive.domain.model.RunEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Quarter-mile split distances in metres */
private object Splits {
    const val FT60 = 18.288
    const val FT330 = 100.584
    const val FT660 = 201.168
    const val FT1000 = 304.8
    const val FT1320 = 402.336  // quarter mile — run complete
}

private object VelBenchmarks {
    const val KPH60 = 60.0
    const val KPH100 = 100.0
    const val KPH160 = 160.0
    const val KPH200 = 200.0
}

@Singleton
class QuarterMileTracker @Inject constructor() {

    fun track(frames: Flow<DraggyFrame>): Flow<RunEvent> = flow {
        var running = false
        var distanceM = 0.0
        var startTime = 0L
        var lastSpeedKph = 0.0
        var lastFrameTime = 0L

        val splits = mutableMapOf<String, Double>()
        val benchmarks = mutableMapOf<String, Double>()
        val splitFired = mutableSetOf<String>()
        val benchmarkFired = mutableSetOf<String>()

        fun reset() {
            running = false
            distanceM = 0.0
            startTime = 0L
            lastSpeedKph = 0.0
            lastFrameTime = 0L
            splits.clear()
            benchmarks.clear()
            splitFired.clear()
            benchmarkFired.clear()
        }

        frames.collect { frame ->
            val currentSpeedKph = when (frame) {
                is DraggyFrame.Speed -> frame.kph
                is DraggyFrame.Position -> frame.speedKph
            }
            val now = System.currentTimeMillis()

            if (!running) {
                // Launch detection: speed exceeds 8 km/h from near-zero
                if (lastSpeedKph < 3.0 && currentSpeedKph >= 8.0) {
                    running = true
                    startTime = now
                    lastFrameTime = now
                    lastSpeedKph = currentSpeedKph
                    emit(RunEvent.LaunchDetected)
                }
                lastSpeedKph = currentSpeedKph
                return@collect
            }

            // Integrate distance
            val dtSeconds = if (lastFrameTime > 0) (now - lastFrameTime) / 1000.0 else 0.0
            lastFrameTime = now

            val avgSpeedMs = ((lastSpeedKph + currentSpeedKph) / 2.0) / 3.6
            val deltaDist = avgSpeedMs * dtSeconds
            distanceM += deltaDist

            val elapsedS = (now - startTime) / 1000.0

            // Velocity benchmarks
            checkBenchmark(KPH60 = VelBenchmarks.KPH60, lastKph = lastSpeedKph, nowKph = currentSpeedKph,
                key = "0to60", elapsedS = elapsedS, fired = benchmarkFired, benchmarks = benchmarks)
            checkBenchmark(KPH60 = VelBenchmarks.KPH100, lastKph = lastSpeedKph, nowKph = currentSpeedKph,
                key = "0to100", elapsedS = elapsedS, fired = benchmarkFired, benchmarks = benchmarks)
            checkBenchmark(KPH60 = VelBenchmarks.KPH160, lastKph = lastSpeedKph, nowKph = currentSpeedKph,
                key = "0to160", elapsedS = elapsedS, fired = benchmarkFired, benchmarks = benchmarks)
            checkBenchmark(KPH60 = VelBenchmarks.KPH200, lastKph = lastSpeedKph, nowKph = currentSpeedKph,
                key = "0to200", elapsedS = elapsedS, fired = benchmarkFired, benchmarks = benchmarks)

            // Distance splits
            checkSplit(Splits.FT60, "60ft", distanceM, elapsedS, splitFired, splits)
            checkSplit(Splits.FT330, "330ft", distanceM, elapsedS, splitFired, splits)
            checkSplit(Splits.FT660, "660ft", distanceM, elapsedS, splitFired, splits)
            checkSplit(Splits.FT1000, "1000ft", distanceM, elapsedS, splitFired, splits)

            val allSplits = splits.toMap() + benchmarks.toMap()
            emit(
                RunEvent.SplitUpdate(
                    distanceM = distanceM,
                    speedKph = currentSpeedKph,
                    elapsedS = elapsedS,
                    splits = allSplits
                )
            )

            // Run complete at 1320ft
            if (distanceM >= Splits.FT1320 && "1320ft" !in splitFired) {
                splitFired.add("1320ft")
                val run = RaceRun(
                    id = UUID.randomUUID().toString(),
                    et = elapsedS,
                    trapSpeedKph = currentSpeedKph,
                    split60ft = splits["60ft"],
                    split330ft = splits["330ft"],
                    split660ft = splits["660ft"],
                    split1000ft = splits["1000ft"],
                    split1320ft = elapsedS,
                    time0to60 = benchmarks["0to60"],
                    time0to100 = benchmarks["0to100"],
                    time0to160 = benchmarks["0to160"],
                    time0to200 = benchmarks["0to200"],
                    timestampMs = System.currentTimeMillis()
                )
                emit(RunEvent.RunComplete(run))
                reset()
                return@collect
            }

            lastSpeedKph = currentSpeedKph
        }
    }

    private fun checkSplit(
        threshold: Double,
        key: String,
        distanceM: Double,
        elapsedS: Double,
        fired: MutableSet<String>,
        splits: MutableMap<String, Double>
    ) {
        if (distanceM >= threshold && key !in fired) {
            fired.add(key)
            splits[key] = elapsedS
        }
    }

    private fun checkBenchmark(
        KPH60: Double,
        lastKph: Double,
        nowKph: Double,
        key: String,
        elapsedS: Double,
        fired: MutableSet<String>,
        benchmarks: MutableMap<String, Double>
    ) {
        if (lastKph < KPH60 && nowKph >= KPH60 && key !in fired) {
            fired.add(key)
            benchmarks[key] = elapsedS
        }
    }
}
