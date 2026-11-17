package com.asad.routines

import com.asad.routines.data.Completion
import com.asad.routines.data.Engine
import com.asad.routines.data.Routine
import com.asad.routines.data.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest {
    private val m = Engine.MINUTE
    private val routine = Routine(
        id = "r", name = "Morning", emoji = "☀️", finishBy = 8 * 60,
        steps = listOf(Step("a", "Teeth", "🪥", 3), Step("b", "Dress", "👕", 5), Step("c", "Eat", "🥣", 10)),
    )

    @Test fun startsAtFirstStep() {
        val run = Engine.start(routine, 1_000)
        assertEquals(0, run.stepIndex)
        assertEquals(1_000 + 3 * m, run.stepEndsAt)
        assertEquals(3 * m, Engine.leftMs(run, 1_000))
        assertEquals(0f, Engine.progress(routine, run, 1_000), 0.001f)
    }

    @Test fun nextAndFinish() {
        var run = Engine.start(routine, 0)
        run = Engine.next(routine, run, 2 * m)!!
        assertEquals(1, run.stepIndex)
        assertEquals(2 * m + 5 * m, run.stepEndsAt)
        run = Engine.next(routine, run, 7 * m)!!
        assertTrue(Engine.isLastStep(routine, run))
        assertNull(Engine.next(routine, run, 20 * m))
    }

    @Test fun overTimeIsNegative() {
        val run = Engine.start(routine, 0)
        assertFalse(Engine.isOverTime(run, 3 * m))
        assertTrue(Engine.isOverTime(run, 3 * m + 1))
        assertEquals("+0:42", Engine.clock(Engine.leftMs(run, 3 * m + 42_000)))
        assertEquals(1f, Engine.progress(routine, run, 10 * m), 0.001f)
    }

    @Test fun pauseKeepsTimeLeft() {
        var run = Engine.start(routine, 0)
        run = Engine.pause(run, 1 * m)
        assertEquals(2 * m, Engine.leftMs(run, 50 * m))
        run = Engine.addMinute(run)
        assertEquals(3 * m, Engine.leftMs(run, 50 * m))
        run = Engine.resume(run, 50 * m)
        assertEquals(50 * m + 3 * m, run.stepEndsAt)
        assertFalse(run.isPaused)
    }

    @Test fun expectedFinishAndAhead() {
        val run = Engine.start(routine, 0)
        // 18 minutes of steps. Starting at 7:30 → done 7:48 → 12 min early for 8:00.
        assertEquals(18 * m, Engine.expectedFinish(routine, run, 0))
        assertEquals(12, Engine.minutesAhead(routine, run, 0, 7 * 60 + 30))
        // Starting at 7:50 → done 8:08 → 8 behind.
        assertEquals(-8, Engine.minutesAhead(routine, run, 0, 7 * 60 + 50))
        // Over time counts as zero left, not negative.
        assertEquals(10 * m + 15 * m, Engine.expectedFinish(routine, run, 10 * m))
    }

    @Test fun aheadAcrossMidnight() {
        val bedtime = routine.copy(finishBy = 30) // 00:30
        val run = Engine.start(bedtime, 0)
        // 23:50 + 18 min = 00:08 → 22 min early
        assertEquals(22, Engine.minutesAhead(bedtime, run, 0, 23 * 60 + 50))
    }

    @Test fun streakCountsDaysInARow() {
        fun c(day: Long) = Completion("r", day, 0, 0)
        assertEquals(0, Engine.streak(emptyList(), 100))
        assertEquals(3, Engine.streak(listOf(c(98), c(99), c(100), c(100)), 100))
        // Nothing yet today: yesterday's streak still counts.
        assertEquals(2, Engine.streak(listOf(c(98), c(99)), 100))
        assertEquals(0, Engine.streak(listOf(c(97)), 100))
    }

    @Test fun textHelpers() {
        assertEquals("4:05", Engine.clock(4 * m + 5_000))
        assertEquals("0:01", Engine.clock(400))
        assertEquals("0:00", Engine.clock(0))
        assertEquals("8:05 AM", Engine.timeOfDay(8 * 60 + 5))
        assertEquals("12:00 PM", Engine.timeOfDay(12 * 60))
        assertEquals("12:30 AM", Engine.timeOfDay(30))
        assertEquals("1 hr 5 min", Engine.duration(65))
        assertEquals("25 min", Engine.duration(25))
    }
}
