package com.example.soft_run

import java.time.Instant
import java.time.LocalDate

data class ScoreOverview(val first: Int?, val last: Int?, val count: Int) {
    val change: Int? get() = if (count >= 2 && first != null && last != null) last - first else null
}

data class WeeklyZoneOverview(val zone: SelectedZone, val during: ScoreOverview,
                              val evening: ScoreOverview, val morning: ScoreOverview,
                              val after: ScoreOverview)

data class WeeklyOverview(val number: Int, val from: LocalDate, val through: LocalDate,
                          val completedDays: Int, val recordedDays: Int,
                          val zones: List<WeeklyZoneOverview>, val quality: ScoreOverview)

/** Read-only summaries: missing values are never converted to zero or averaged across contexts. */
fun TrainingCycle.weeklyOverview(now: Instant): List<WeeklyOverview> {
    val first = dateAt(startedAt)
    val last = dateAt(endsAt.minusNanos(1))
    val cutoff = minOf(dateAt(now), closedAt?.let(::dateAt) ?: last, last)
    fun summarize(values: List<Int>) = ScoreOverview(values.firstOrNull(), values.lastOrNull(), values.size)
    return (0..2).mapNotNull { week ->
        val from = first.plusDays(week * 7L)
        if (from > cutoff) return@mapNotNull null
        val through = if (week == 2) last else from.plusDays(6)
        val records = checks.filter { it.date >= from && it.date <= minOf(through, cutoff) }.sortedBy { it.date }
        val zones = if (mode == CycleMode.PAIN) zones.map { zone ->
            WeeklyZoneOverview(zone, summarize(records.mapNotNull { it.during[zone.key] }),
                summarize(records.mapNotNull { it.evening[zone.key] }),
                summarize(records.mapNotNull { it.morning[zone.key] }),
                summarize(records.mapNotNull { it.after[zone.key] }))
        } else emptyList()
        WeeklyOverview(week + 1, from, minOf(through, cutoff), records.count { it.completed },
            records.count { it.completed || it.during.isNotEmpty() || it.evening.isNotEmpty() ||
                it.morning.isNotEmpty() || it.after.isNotEmpty() || it.quality != null }, zones,
            summarize(records.mapNotNull { it.quality }))
    }
}
