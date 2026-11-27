package com.example.soft_run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrescriptionRulesTest {
    private val lfk = PracticeContent("lfk", "original dose", PracticeFrequency.STRENGTH_DAYS, PracticeKind.LFK)
    private val strength = PracticeContent("strength", "original dose", PracticeFrequency.DAILY, PracticeKind.STRENGTH)

    @Test fun painAlwaysExcludesStrengthAndDrillsIncludingArchive() {
        listOf(false, true).forEach { strengthDay ->
            listOf(false, true).forEach { archived ->
                assertEquals(listOf(lfk), listOf(lfk, strength).forSession(CycleMode.PAIN, strengthDay, archived))
                assertFalse(includesDrills(CycleMode.PAIN, strengthDay, archived))
            }
        }
    }

    @Test fun preventionRetainsScheduledStrengthAndDrills() {
        assertEquals(listOf(lfk, strength), listOf(lfk, strength).forSession(CycleMode.PREVENTION, true))
        assertTrue(includesDrills(CycleMode.PREVENTION, true))
        assertTrue(listOf(lfk, strength).forSession(CycleMode.PREVENTION, false).isEmpty())
        assertFalse(includesDrills(CycleMode.PREVENTION, false))
    }
}
