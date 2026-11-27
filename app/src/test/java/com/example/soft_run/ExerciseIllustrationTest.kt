package com.example.soft_run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseIllustrationTest {
    @Test fun kneeFramesUseStableExerciseIdsAndExactVariants() {
        assertEquals(ExerciseFrames(R.drawable.knee_kr05_start, R.drawable.knee_kr05_end),
            kneeExerciseFrames("zone_6_practice_2"))
        val sideSteps = ExerciseFrames(R.drawable.knee_kr25_start, R.drawable.knee_kr25_end)
        assertEquals(sideSteps, kneeExerciseFrames("zone_6_practice_5"))
        assertEquals(sideSteps, kneeExerciseFrames("zone_7_practice_2"))
        // Isometric extension, banded clamshell, bridge progression and ligaments
        // must not inherit a similar-looking illustration of a different technique.
        listOf(null, "zone_6_practice_1", "zone_7_practice_1", "zone_7_practice_3",
            "zone_7_practice_4", "zone_13_practice_1", "zone_14_practice_1").forEach {
            assertNull(kneeExerciseFrames(it))
        }
    }
}
