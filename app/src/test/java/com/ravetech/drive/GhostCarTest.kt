package com.ravetech.drive

import com.ravetech.drive.domain.GhostCar
import com.ravetech.drive.domain.model.RaceRun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GhostCarTest {

    private fun makeRun(et: Double) = RaceRun(
        id = "test",
        et = et,
        split60ft = et * (18.288 / 402.336),
        split330ft = et * (100.584 / 402.336),
        split660ft = et * (201.168 / 402.336),
        split1000ft = et * (304.8 / 402.336),
        split1320ft = et,
        trapSpeedKph = 180.0,
        timestampMs = 0L
    )

    @Test
    fun `ghost progress is 0 at start`() {
        val ghost = GhostCar()
        ghost.loadPersonalBest(makeRun(12.0))
        assertEquals(0.0, ghost.progressAt(0.0), 0.001)
    }

    @Test
    fun `ghost progress is 1 at full ET`() {
        val ghost = GhostCar()
        ghost.loadPersonalBest(makeRun(12.0))
        assertEquals(1.0, ghost.progressAt(12.0), 0.001)
    }

    @Test
    fun `ghost progress is 0_5 at half ET`() {
        val ghost = GhostCar()
        ghost.loadPersonalBest(makeRun(12.0))
        assertEquals(0.5, ghost.progressAt(6.0), 0.001)
    }

    @Test
    fun `safe progress returns null when no run loaded`() {
        val ghost = GhostCar()
        assertNull(ghost.safeProgressAt(5.0))
    }

    @Test
    fun `delta at 660ft is positive when slower than PB`() {
        val ghost = GhostCar()
        val run = makeRun(12.0)
        ghost.loadPersonalBest(run)
        val pb660 = run.split660ft!!
        val myTime = pb660 + 0.3
        val delta = ghost.deltaAt660ft(myTime)
        assertEquals(0.3, delta, 0.001)
    }

    @Test
    fun `delta at 660ft is negative when faster than PB`() {
        val ghost = GhostCar()
        val run = makeRun(12.0)
        ghost.loadPersonalBest(run)
        val pb660 = run.split660ft!!
        val myTime = pb660 - 0.2
        val delta = ghost.deltaAt660ft(myTime)
        assertTrue("Delta should be negative when ahead of PB", delta < 0.0)
    }
}
