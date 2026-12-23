package com.asad.routines.data

// Plain Kotlin only in this package (no Android imports), so it can be shared with an iPhone version later.

data class Step(
    val id: String,
    val title: String,
    val emoji: String,
    val minutes: Int,
)

data class Routine(
    val id: String,
    val name: String,
    val emoji: String,
    val steps: List<Step>,
    /** Optional "finish by" time, in minutes after midnight (e.g. 8:05 → 485). */
    val finishBy: Int? = null,
    /** Optional daily reminder to start this routine, in minutes after midnight. Premium. */
    val remindAt: Int? = null,
    /** Days the reminder rings on, 1 = Monday … 7 = Sunday. */
    val remindDays: Set<Int> = ALL_DAYS,
) {
    val totalMinutes: Int get() = steps.sumOf { it.minutes }
}

/** One finished run of a routine. [day] is the local date as days since 1970-01-01. */
data class Completion(
    val routineId: String,
    val day: Long,
    val at: Long,
    val tookMs: Long,
)

/**
 * A routine that is running right now. Saved, so it survives the app being closed.
 *
 * While running, the current step ends at [stepEndsAt]. While paused, [pausedLeftMs] holds the time
 * that was left (negative if the step was already over time).
 */
data class RunState(
    val routineId: String,
    val stepIndex: Int,
    val startedAt: Long,
    val stepEndsAt: Long,
    val pausedLeftMs: Long? = null,
) {
    val isPaused: Boolean get() = pausedLeftMs != null
}

/** Free plan limit. Premium removes it. */
const val FREE_ROUTINE_LIMIT = 2

const val MAX_STEP_MINUTES = 120

val ALL_DAYS: Set<Int> = (1..7).toSet()
