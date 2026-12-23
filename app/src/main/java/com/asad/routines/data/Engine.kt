package com.asad.routines.data

import kotlin.math.abs
import kotlin.math.max

/** All the timing rules, as plain functions so they're easy to test. */
object Engine {

    const val MINUTE = 60_000L

    fun start(routine: Routine, now: Long): RunState =
        RunState(
            routineId = routine.id,
            stepIndex = 0,
            startedAt = now,
            stepEndsAt = now + stepMs(routine, 0),
        )

    fun stepMs(routine: Routine, index: Int): Long =
        (routine.steps.getOrNull(index)?.minutes ?: 0) * MINUTE

    /** Time left in the current step. Negative when the step has gone over time. */
    fun leftMs(run: RunState, now: Long): Long = run.pausedLeftMs ?: (run.stepEndsAt - now)

    /** How far through the current step we are, from 0 to 1 (stays at 1 when over time). */
    fun progress(routine: Routine, run: RunState, now: Long): Float {
        val total = stepMs(routine, run.stepIndex)
        if (total <= 0) return 1f
        val done = total - leftMs(run, now)
        return (done.toFloat() / total).coerceIn(0f, 1f)
    }

    fun isOverTime(run: RunState, now: Long): Boolean = leftMs(run, now) < 0

    fun isLastStep(routine: Routine, run: RunState): Boolean = run.stepIndex >= routine.steps.lastIndex

    /** Moves to the next step, or returns null when the routine is finished. */
    fun next(routine: Routine, run: RunState, now: Long): RunState? {
        val nextIndex = run.stepIndex + 1
        if (nextIndex > routine.steps.lastIndex) return null
        return run.copy(
            stepIndex = nextIndex,
            stepEndsAt = now + stepMs(routine, nextIndex),
            pausedLeftMs = null,
        )
    }

    fun addMinute(run: RunState): RunState =
        if (run.pausedLeftMs != null) run.copy(pausedLeftMs = run.pausedLeftMs + MINUTE)
        else run.copy(stepEndsAt = run.stepEndsAt + MINUTE)

    fun pause(run: RunState, now: Long): RunState =
        if (run.isPaused) run else run.copy(pausedLeftMs = run.stepEndsAt - now)

    fun resume(run: RunState, now: Long): RunState {
        val left = run.pausedLeftMs ?: return run
        return run.copy(stepEndsAt = now + left, pausedLeftMs = null)
    }

    /** When the whole routine will be done if every remaining step takes its planned time. */
    fun expectedFinish(routine: Routine, run: RunState, now: Long): Long {
        val rest = routine.steps.drop(run.stepIndex + 1).sumOf { it.minutes } * MINUTE
        return now + max(leftMs(run, now), 0L) + rest
    }

    /**
     * Minutes ahead of (positive) or behind (negative) the routine's "finish by" time,
     * or null if the routine has no finish-by time.
     * [nowMinuteOfDay] is the local clock right now, in minutes after midnight.
     */
    fun minutesAhead(routine: Routine, run: RunState, now: Long, nowMinuteOfDay: Int): Int? {
        val target = routine.finishBy ?: return null
        val finishInMs = expectedFinish(routine, run, now) - now
        val finishMinuteOfDay = nowMinuteOfDay + (finishInMs / MINUTE).toInt()
        var diff = target - finishMinuteOfDay
        // Handle routines that cross midnight (e.g. a bedtime routine finishing at 00:30).
        if (diff > 12 * 60) diff -= 24 * 60
        if (diff < -12 * 60) diff += 24 * 60
        return diff
    }

    /** Days in a row (ending today, or yesterday if nothing was done yet today) with a finished routine. */
    fun streak(completions: List<Completion>, today: Long): Int {
        val days = completions.map { it.day }.toHashSet()
        var day = if (today in days) today else today - 1
        var count = 0
        while (day in days) {
            count++
            day--
        }
        return count
    }

    /** "4:05" or "-0:42" style countdown text. */
    fun clock(ms: Long): String {
        val totalSeconds = (abs(ms) + 999) / 1000
        val text = "${totalSeconds / 60}:${two(totalSeconds % 60)}"
        return if (ms < 0 && totalSeconds > 0) "+$text" else text
    }

    /** "8:05 AM" style text for a minute of the day. */
    fun timeOfDay(minuteOfDay: Int): String {
        val m = ((minuteOfDay % (24 * 60)) + 24 * 60) % (24 * 60)
        val h = m / 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "$h12:${two((m % 60).toLong())} ${if (h < 12) "AM" else "PM"}"
    }

    private fun two(n: Long): String = n.toString().padStart(2, '0')

    /** "1 hr 5 min" / "25 min" */
    fun duration(minutes: Int): String = when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} hr"
        else -> "${minutes / 60} hr ${minutes % 60} min"
    }

    /**
     * How many days from today the next reminder rings (0 = later today), or null if none.
     * [weekday] is today's day, 1 = Monday … 7 = Sunday; [nowMinute] is minutes after midnight.
     */
    fun daysUntilReminder(remindAt: Int?, days: Set<Int>, weekday: Int, nowMinute: Int): Int? {
        if (remindAt == null || days.isEmpty()) return null
        for (ahead in 0..7) {
            val day = (weekday - 1 + ahead) % 7 + 1
            if (day !in days) continue
            if (ahead == 0 && remindAt <= nowMinute) continue
            return ahead
        }
        return null
    }

    /** "Every day", "Weekdays", "Weekends" or e.g. "Mon, Wed, Fri". */
    fun daysLabel(days: Set<Int>): String = when (days) {
        ALL_DAYS -> "Every day"
        setOf(1, 2, 3, 4, 5) -> "Weekdays"
        setOf(6, 7) -> "Weekends"
        else -> days.sorted().joinToString(", ") { DAY_SHORT[it - 1] }
    }

    val DAY_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
}
