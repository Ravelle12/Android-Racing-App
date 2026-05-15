package com.ravetech.drive

import com.ravetech.drive.domain.QuarterMileTracker
import com.ravetech.drive.domain.model.DraggyFrame
import com.ravetech.drive.domain.model.RunEvent
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuarterMileTrackerTest {

    private fun makeFrames(vararg pairs: Pair<Double, Long>) = flow {
        for ((speed, ts) in pairs) emit(DraggyFrame.Speed(speed))
    }

    @Test
    fun `launch is detected when speed crosses 8 kph from below 3 kph`() = runTest {
        val tracker = QuarterMileTracker()
        val frames = flow {
            emit(DraggyFrame.Speed(2.0))
            emit(DraggyFrame.Speed(9.0))
        }
        val events = tracker.track(frames).toList()
        assertTrue("Launch event expected", events.any { it is RunEvent.LaunchDetected })
    }

    @Test
    fun `no launch when speed does not cross from below 3 kph`() = runTest {
        val tracker = QuarterMileTracker()
        val frames = flow {
            emit(DraggyFrame.Speed(5.0))
            emit(DraggyFrame.Speed(9.0))
        }
        val events = tracker.track(frames).toList()
        assertTrue("No launch expected", events.none { it is RunEvent.LaunchDetected })
    }

    @Test
    fun `split updates are emitted after launch`() = runTest {
        val tracker = QuarterMileTracker()
        val frames = flow {
            emit(DraggyFrame.Speed(2.0))
            repeat(100) { emit(DraggyFrame.Speed(130.0)) }
        }
        val events = tracker.track(frames).toList()
        assertTrue("SplitUpdate events expected after launch",
            events.any { it is RunEvent.SplitUpdate })
    }

    @Test
    fun `run complete is emitted after full distance`() = runTest {
        val tracker = QuarterMileTracker()
        val frames = flow {
            emit(DraggyFrame.Speed(2.0))
            // ~180 kph sustained should cover 402m in ~8 seconds at 50ms ticks
            repeat(600) { emit(DraggyFrame.Speed(180.0)) }
        }
        val events = tracker.track(frames).toList()
        assertTrue("RunComplete expected", events.any { it is RunEvent.RunComplete })
    }
}
