package com.example.soft_run

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class WeeklyOverviewTest {
    private val start = Instant.parse("2026-10-18T07:00:00Z")
    private val zone = SelectedZone(10, BodySide.LEFT)
    private fun cycle() = TrainingCycle(mode = CycleMode.PAIN, zones = listOf(zone),
        startedAt = start, timeZone = "Europe/Moscow", baseline = mapOf(zone.key to 8))

    @Test fun keepsContextsSeparateAndIgnoresMissingDates() {
        val original = cycle()
        val first = original.dateAt(start)
        val saved = original.copy(checks = listOf(
            DailyCheck(first, true, during = mapOf(zone.key to 6), evening = mapOf(zone.key to 8)),
            DailyCheck(first.plusDays(2), false, during = mapOf(zone.key to 4), quality = 3)))
        val week = saved.weeklyOverview(start.plusSeconds(3 * 86400)).single()
        assertEquals(1, week.completedDays)
        assertEquals(2, week.recordedDays)
        assertEquals(-2, week.zones.single().during.change)
        assertEquals(2, week.zones.single().during.count)
        assertNull(week.zones.single().evening.change)
        assertNull(week.zones.single().morning.first)
        assertNull(week.quality.change)
    }

    @Test fun partitionsCalendarDatesWithoutDoubleCountingLastPartialDay() {
        val original = cycle()
        val first = original.dateAt(start)
        val saved = original.copy(checks = listOf(0L, 6L, 7L, 14L, 21L).map {
            DailyCheck(first.plusDays(it), completed = true)
        })
        val weeks = saved.weeklyOverview(original.endsAt)
        assertEquals(listOf(2, 1, 2), weeks.map { it.completedDays })
        assertEquals(first.plusDays(21), weeks.last().through)
        assertEquals(weeks[0].through.plusDays(1), weeks[1].from)
        assertEquals(weeks[1].through.plusDays(1), weeks[2].from)
    }

    @Test fun preventionKeepsDifficultyWithoutPainAndEarlyClosureOmitsFutureWeeks() {
        val original = cycle().copy(mode = CycleMode.PREVENTION, baseline = emptyMap())
        val saved = original.record(DailyCheck(original.dateAt(start), completed = true, quality = 4), start)
            .close(start.plusSeconds(86400))
        val week = saved.weeklyOverview(start.plusSeconds(20 * 86400)).single()
        assertTrue(week.zones.isEmpty())
        assertEquals(1, week.quality.count)
        assertEquals(4, week.quality.first)
        assertEquals(1, week.completedDays)
        assertEquals(original.dateAt(start).plusDays(1), week.through)
    }
}
