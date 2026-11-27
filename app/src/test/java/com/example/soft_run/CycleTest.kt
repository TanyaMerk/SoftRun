package com.example.soft_run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CycleTest {
    private val start = Instant.parse("2026-10-18T07:00:00Z")
    private val left = SelectedZone(10, BodySide.LEFT)
    private val right = SelectedZone(10, BodySide.RIGHT)
    private fun cycle(mode: CycleMode = CycleMode.PAIN) = TrainingCycle(
        mode = mode, zones = listOf(left, right), startedAt = start, timeZone = "Europe/Moscow",
        baseline = if (mode == CycleMode.PAIN) mapOf(left.key to 6, right.key to 4) else emptyMap()
    )

    @Test fun closesAtExactly21Times24HoursAndKeepsItsArtifact() {
        val original = cycle()
        assertTrue(original.isActive(original.endsAt.minusSeconds(1)))
        assertFalse(original.isActive(original.endsAt))
        val closed = original.closeIfExpired(original.endsAt.plusSeconds(100))
        assertEquals(original.endsAt, closed.closedAt)
        assertNotNull(closed.artifact)
        assertEquals(closed, closed.closeIfExpired(original.endsAt.plusSeconds(200)))
    }

    @Test fun editsAreAllowedUntilLocalMidnightAndNeverOnTheFollowingDay() {
        val original = cycle()
        val date = original.dateAt(start)
        val saved = original.record(DailyCheck(date, true, during = mapOf(left.key to 5),
            after = mapOf(left.key to 4), quality = 2), start)
        val midnight = date.plusDays(1).atStartOfDay(java.time.ZoneId.of(original.timeZone)).toInstant()
        val edited = saved.record(saved.checks.single().copy(after = mapOf(left.key to 3)), midnight.minusNanos(1))
        assertEquals(3, edited.checks.single().after[left.key])
        assertTrue(edited.canEditCheck(date, midnight.minusNanos(1)))
        assertFalse(edited.canEditCheck(date, midnight))
        assertThrows(IllegalArgumentException::class.java) {
            edited.record(edited.checks.single(), midnight)
        }
        assertThrows(IllegalArgumentException::class.java) {
            edited.record(DailyCheck(date, morning = mapOf(left.key to 2)), midnight)
        }
    }

    @Test fun historicalEveningAndMorningRemainSeparateFromAfterTraining() {
        val original = cycle()
        val old = DailyCheck(original.dateAt(start), evening = mapOf(left.key to 7), morning = mapOf(left.key to 6))
        val loaded = original.copy(checks = listOf(old))
        val updated = loaded.record(old.copy(after = mapOf(left.key to 3)), start.plusSeconds(1)).checks.single()
        assertEquals(7, updated.evening[left.key])
        assertEquals(6, updated.morning[left.key])
        assertEquals(3, updated.after[left.key])
    }
    @Test fun pastDaysAndClosedCyclesCannotBeEdited() {
        val original = cycle()
        val day = original.dateAt(start)
        assertThrows(IllegalArgumentException::class.java) {
            original.record(DailyCheck(day, true), start.plusSeconds(86400))
        }
        assertThrows(IllegalArgumentException::class.java) {
            original.close(start.plusSeconds(10)).record(DailyCheck(day, true), start.plusSeconds(20))
        }
    }

    @Test fun preventionHasNoPainScores() {
        val original = cycle(CycleMode.PREVENTION)
        val saved = original.record(DailyCheck(original.dateAt(start), true), start)
        assertEquals(1, saved.progress(start).completedDays)
        assertTrue(saved.progress(start).zones.isEmpty())
        assertThrows(IllegalArgumentException::class.java) {
            original.record(DailyCheck(original.dateAt(start), during = mapOf(left.key to 1)), start)
        }
    }

    @Test fun missingDaysAreNotZeroPainOrImprovement() {
        val original = cycle()
        val now = start.plusSeconds(3 * 86400)
        val saved = original.record(DailyCheck(original.dateAt(now), during = mapOf(left.key to 5)), now)
        val progress = saved.progress(now)
        assertEquals(1, progress.zones.first().filledDays)
        assertEquals(-1, progress.zones.first().difference)
        assertEquals(0, progress.zones.last().filledDays)
        assertEquals(4, progress.zones.last().latest)
        assertEquals(0, progress.completedDays)
    }

    @Test fun repeatedSaveReplacesTheDayInsteadOfDoubleCounting() {
        val original = cycle()
        val check = DailyCheck(original.dateAt(start), true)
        val saved = original.record(check, start).record(check, start.plusSeconds(1))
        assertEquals(1, saved.checks.size)
        assertEquals(1, saved.progress(start).completedDays)
        assertNull(original.artifact)
    }

    @Test fun acceptsFourSymmetricZonesAndRejectsFifthOrDuplicate() {
        val four = listOf(left, right, SelectedZone(6, BodySide.LEFT), SelectedZone(6, BodySide.RIGHT))
        assertEquals(4, cycle().copy(zones = four, baseline = four.associate { it.key to 3 }).zones.size)
        assertEquals(4, cycle(CycleMode.PREVENTION).copy(zones = four).zones.size)
        assertThrows(IllegalArgumentException::class.java) {
            cycle(CycleMode.PREVENTION).copy(zones = four + SelectedZone(1, BodySide.LEFT))
        }
        assertThrows(IllegalArgumentException::class.java) { cycle().copy(zones = listOf(left, left)) }
    }

    @Test fun strengthAppearsTwicePerSevenDayBlock() {
        val original = cycle()
        val first = original.dateAt(start)
        assertEquals(listOf(0, 3, 7, 10, 14, 17), (0 until 21).filter { original.isStrengthDay(first.plusDays(it.toLong())) })
    }

    @Test fun painScaleRejectsZero() {
        assertThrows(IllegalArgumentException::class.java) { DailyCheck(cycle().dateAt(start), during = mapOf(left.key to 0)) }
    }
}

