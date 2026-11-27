package com.example.soft_run

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class QualityHistoryTest {
    private val start = Instant.parse("2026-10-18T07:00:00Z")
    private fun cycle() = TrainingCycle(mode = CycleMode.PREVENTION,
        zones = listOf(SelectedZone(10, BodySide.LEFT)), startedAt = start, timeZone = "Europe/Moscow")

    @Test fun keepsRatingsInDateOrderWithoutInventingRatingsForMissingDays() {
        val original = cycle()
        val first = original.dateAt(start)
        val saved = original.copy(checks = listOf(
            DailyCheck(first.plusDays(3), true, quality = 3),
            DailyCheck(first, true, quality = 7),
            DailyCheck(first.plusDays(1), true)))
        assertEquals(listOf(DailyQuality(first, 7), DailyQuality(first.plusDays(3), 3)),
            saved.qualityHistory(start.plusSeconds(4 * 86400)))
        assertEquals(3, saved.progress(start.plusSeconds(4 * 86400)).completedDays)
        assertTrue(saved.progress(start).zones.isEmpty())
    }

    @Test fun sameDayEditingReplacesDifficultyAndClosedHistoryUsesItsCutoff() {
        val original = cycle()
        val date = original.dateAt(start)
        val saved = original.record(DailyCheck(date, true, quality = 8), start)
            .record(DailyCheck(date, true, quality = 2), start.plusSeconds(30))
        assertEquals(listOf(DailyQuality(date, 2)), saved.qualityHistory(start.plusSeconds(60)))
        val closed = saved.close(start.plusSeconds(60)).copy(checks = saved.checks +
            DailyCheck(date.plusDays(1), true, quality = 9))
        assertEquals(listOf(DailyQuality(date, 2)), closed.qualityHistory(start.plusSeconds(2 * 86400)))
        assertThrows(IllegalArgumentException::class.java) {
            original.record(DailyCheck(date, true, during = mapOf(original.zones.single().key to 2), quality = 3), start)
        }
    }
}
