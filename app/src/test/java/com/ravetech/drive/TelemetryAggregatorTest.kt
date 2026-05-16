package com.ravetech.drive

import com.ravetech.drive.domain.TelemetryAggregator
import com.ravetech.drive.domain.model.DraggyFrame
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryAggregatorTest {

    @Test
    fun `speed is updated from frame`() = runTest {
        val aggregator = TelemetryAggregator()
        aggregator.update(DraggyFrame.Position(75.0, -29.7, 31.0, System.currentTimeMillis()))
        assertEquals(75.0, aggregator.telemetry.value.speedKph, 0.1)
    }

    @Test
    fun `peak speed is tracked correctly`() = runTest {
        val aggregator = TelemetryAggregator()
        val now = System.currentTimeMillis()
        aggregator.update(DraggyFrame.Position(50.0, 0.0, 0.0, now))
        aggregator.update(DraggyFrame.Position(120.0, 0.0, 0.0, now + 100))
        aggregator.update(DraggyFrame.Position(80.0, 0.0, 0.0, now + 200))
        assertEquals(120.0, aggregator.telemetry.value.peakSpeedKph, 0.1)
    }

    @Test
    fun `g-force is calculated correctly`() = runTest {
        val aggregator = TelemetryAggregator()
        val now = System.currentTimeMillis()
        // 0 → 36 km/h in 1 second = 10 m/s/s ≈ 1.019 G
        aggregator.update(DraggyFrame.Position(0.0, 0.0, 0.0, now))
        Thread.sleep(1000)
        aggregator.update(DraggyFrame.Position(36.0, 0.0, 0.0, now + 1000))
        val gForce = aggregator.telemetry.value.gForce
        assertEquals(1.019, gForce, 0.1)
    }

    @Test
    fun `reset clears all state`() = runTest {
        val aggregator = TelemetryAggregator()
        aggregator.update(DraggyFrame.Speed(100.0))
        aggregator.reset()
        assertEquals(0.0, aggregator.telemetry.value.speedKph, 0.01)
        assertEquals(0.0, aggregator.telemetry.value.distanceM, 0.01)
        assertEquals(0.0, aggregator.telemetry.value.peakSpeedKph, 0.01)
    }

    @Test
    fun `g-force is coerced within plus-minus 5g`() = runTest {
        val aggregator = TelemetryAggregator()
        val now = System.currentTimeMillis()
        aggregator.update(DraggyFrame.Position(0.0, 0.0, 0.0, now))
        Thread.sleep(1)
        // Absurd speed jump over ~1ms
        aggregator.update(DraggyFrame.Position(1000.0, 0.0, 0.0, now + 1))
        val gForce = aggregator.telemetry.value.gForce
        assertTrue("G-force should be coerced to max 5g, was $gForce", gForce <= 5.0)
    }
}
