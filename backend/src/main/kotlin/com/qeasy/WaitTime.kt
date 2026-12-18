package com.qeasy

import kotlin.math.ceil

object WaitTime {
    const val DEFAULT_MINUTES = 5.0
    private const val MIN_MINUTES = 1.0
    private const val MAX_MINUTES = 60.0
    private const val NEW_WEIGHT = 0.3   // how much the latest real service time counts

    // Minutes until a person with [peopleAhead] people in front of them is called.
    // Counters work in parallel, so more counters means a shorter wait. Rounded up so we never under-promise.
    fun estimateMinutes(peopleAhead: Int, avgServiceMinutes: Double, counters: Int): Int {
        if (peopleAhead <= 0) return 0
        val perCounter = ceil(peopleAhead.toDouble() / counters.coerceAtLeast(1))
        return ceil(perCounter * avgServiceMinutes).toInt()
    }

    // Moves the average toward what the last service really took, so estimates improve as the day goes on.
    fun updatedAverage(current: Double, observedMinutes: Double): Double {
        val observed = observedMinutes.coerceIn(MIN_MINUTES, MAX_MINUTES)
        return (current * (1 - NEW_WEIGHT) + observed * NEW_WEIGHT).coerceIn(MIN_MINUTES, MAX_MINUTES)
    }
}
