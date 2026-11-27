package com.example.soft_run

import java.time.Instant
import java.time.LocalDate

enum class CalendarStatus { COMPLETED, RECORDED, MISSING, TODAY, UPCOMING, CLOSED }

data class CycleCalendarDay(val date: LocalDate, val status: CalendarStatus)

/** Calendar dates intersecting the exact 21 × 24-hour interval in the cycle's time zone. */
fun TrainingCycle.calendarDays(now: Instant): List<CycleCalendarDay> {
    val first = dateAt(startedAt)
    val last = dateAt(endsAt.minusNanos(1))
    val today = dateAt(now)
    val checksByDate = checks.associateBy { it.date }
    return generateSequence(first) { it.plusDays(1) }.takeWhile { it <= last }.map { date ->
        val check = checksByDate[date]
        val status = when {
            check?.completed == true -> CalendarStatus.COMPLETED
            check != null && (check.during.isNotEmpty() || check.after.isNotEmpty() || check.evening.isNotEmpty() ||
                check.morning.isNotEmpty() || check.quality != null) -> CalendarStatus.RECORDED
            closedAt != null && date > dateAt(closedAt) -> CalendarStatus.CLOSED
            date > today -> CalendarStatus.UPCOMING
            date == today && isActive(now) -> CalendarStatus.TODAY
            else -> CalendarStatus.MISSING
        }
        CycleCalendarDay(date, status)
    }.toList()
}
