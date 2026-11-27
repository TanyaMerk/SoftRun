package com.example.soft_run

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class CycleCalendarTest {
    private val start = Instant.parse("2026-10-18T07:00:00Z")
    private fun cycle() = TrainingCycle(mode = CycleMode.PREVENTION,
        zones = listOf(SelectedZone(10, BodySide.LEFT)), startedAt = start, timeZone = "Europe/Moscow")

    @Test fun includesBothPartialDatesOfTheExactInterval() {
        val cycle = cycle()
        val days = cycle.calendarDays(start)
        assertEquals(22, days.size)
        assertEquals(cycle.dateAt(start), days.first().date)
        assertEquals(cycle.dateAt(cycle.endsAt.minusNanos(1)), days.last().date)
        assertEquals(CalendarStatus.TODAY, days.first().status)
        assertEquals(CalendarStatus.UPCOMING, days.last().status)
    }

    @Test fun distinguishesCompletedMissingAndFutureWithoutCreatingChecks() {
        val cycle = cycle().record(DailyCheck(cycle().dateAt(start), completed = true), start)
        val days = cycle.calendarDays(start.plusSeconds(2 * 86400))
        assertEquals(CalendarStatus.COMPLETED, days[0].status)
        assertEquals(CalendarStatus.MISSING, days[1].status)
        assertEquals(CalendarStatus.TODAY, days[2].status)
        assertEquals(CalendarStatus.UPCOMING, days[3].status)
        assertEquals(1, cycle.checks.size)
    }

    @Test fun earlyClosureDoesNotMarkRemainingDaysAsMissed() {
        val closed = cycle().close(start.plusSeconds(86400))
        val days = closed.calendarDays(start.plusSeconds(5 * 86400))
        assertEquals(CalendarStatus.MISSING, days[0].status)
        assertEquals(CalendarStatus.CLOSED, days[2].status)
    }

    @Test fun distinguishesPainRecordsFromEmptySavedForms() {
        val zone = SelectedZone(10, BodySide.LEFT)
        val cycle = cycle().copy(mode = CycleMode.PAIN, baseline = mapOf(zone.key to 4))
        val recorded = cycle.record(DailyCheck(cycle.dateAt(start), during = mapOf(zone.key to 3)), start)
        assertEquals(CalendarStatus.RECORDED, recorded.calendarDays(start).first().status)
        val empty = cycle.record(DailyCheck(cycle.dateAt(start)), start)
        assertEquals(CalendarStatus.TODAY, empty.calendarDays(start).first().status)
    }
}
