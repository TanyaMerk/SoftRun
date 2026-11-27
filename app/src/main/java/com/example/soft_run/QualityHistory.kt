package com.example.soft_run

import java.time.Instant
import java.time.LocalDate

data class DailyQuality(val date: LocalDate, val score: Int)

/** Missing ratings remain gaps; old prevention checks without a rating are still valid. */
fun TrainingCycle.qualityHistory(at: Instant): List<DailyQuality> {
    val first = dateAt(startedAt)
    val last = dateAt(minOf(at, closedAt ?: endsAt, endsAt.minusNanos(1)))
    return checks.filter { it.date in first..last }.sortedBy { it.date }
        .mapNotNull { check -> check.quality?.let { DailyQuality(check.date, it) } }
}
