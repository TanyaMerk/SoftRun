package com.example.soft_run

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CycleFlowTest {
    @get:Rule val ui = createEmptyComposeRule()
    private val context: Context get() = languageContext(InstrumentationRegistry.getInstrumentation().targetContext)
    private val store get() = LocalStore(context)
    private var original = emptyList<TrainingCycle>()
    private var scenario: ActivityScenario<MainActivity>? = null
    private fun text(id: Int) = context.getString(id)
    private val zone get() = context.getString(R.string.zone_side,
        loadCatalog(context).first { it.id == 4 }.name, text(R.string.left_side))

    @Before fun prepare() {
        original = store.load()
        store.save(emptyList())
        launch()
    }

    @After fun restore() {
        scenario?.close()
        store.save(original)
    }

    private fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        ui.waitUntil(10_000) {
            ui.onAllNodesWithText(text(R.string.new_cycle)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun click(id: Int) {
        val node = ui.onNodeWithText(text(id))
        if (!node.isDisplayed()) node.performScrollTo()
        node.performClick()
        ui.waitForIdle()
    }

    private fun create(mode: CycleMode) {
        click(R.string.new_cycle)
        if (mode == CycleMode.PREVENTION) click(R.string.prevention)
        ui.onNodeWithContentDescription(zone).performScrollTo().performClick()
        if (mode == CycleMode.PAIN) {
            click(R.string.to_baseline)
            ui.onNodeWithText(text(R.string.start_cycle)).assertIsNotEnabled()
            click(R.string.set_one)
        }
        click(R.string.start_cycle)
        ui.waitUntil(10_000) { store.load().size == 1 }
        ui.onNodeWithText(text(R.string.open_slides)).assertExists()
    }

    @Test fun prevention_createReadSaveRelaunchAndArchive() {
        create(CycleMode.PREVENTION)
        click(R.string.open_slides)
        ui.onNodeWithText(context.getString(R.string.slide_number, 1, 7)).assertExists()
        click(R.string.slide_next)
        click(R.string.exit_slides)
        click(R.string.calendar)
        ui.onAllNodesWithText(text(R.string.save_check)).assertCountEquals(1)
        ui.onNodeWithText(text(R.string.save_check)).assertIsNotEnabled()
        ui.onNodeWithText(text(R.string.during)).assertDoesNotExist()
        ui.onNodeWithText(text(R.string.after_training)).assertDoesNotExist()
        click(R.string.set_one)
        ui.onNode(isToggleable()).performScrollTo().performClick()
        ui.onAllNodesWithText(text(R.string.save_check))[0].performScrollTo().performClick()
        ui.waitForIdle()
        ui.waitUntil(10_000) { store.load().single().checks.singleOrNull()?.completed == true }
        assertEquals(1, store.load().single().checks.single().quality)
        ui.onNodeWithText(text(R.string.save_check)).assertIsNotEnabled()
        // A new Activity reads the persisted history; no in-memory UI state is retained.
        scenario?.close()
        launch()
        ui.onNodeWithText(zone).performScrollTo().performClick()
        click(R.string.progress)
        ui.onNodeWithText(text(R.string.completion_graph)).assertExists()
        ui.onNodeWithText(text(R.string.quality_graph)).assertExists()
        ui.onNodeWithText(context.getString(R.string.completed_days, 1)).assertExists()
        click(R.string.close_cycle)
        ui.onNode(hasText(text(R.string.close_cycle)) and hasClickAction() and
            hasAnyAncestor(isDialog())).performClick()
        ui.waitForIdle()
        ui.waitUntil(10_000) { store.load().single().closedAt != null }
        scenario?.close()
        launch()
        ui.onNodeWithText(zone).performScrollTo().performClick()
        click(R.string.calendar)
        ui.onNodeWithText(text(R.string.closed_read_only)).assertExists()
        assertEquals(1, store.load().single().artifact?.completedDays)
    }

    @Test fun pain_requiresBaselineAndKeepsIndependentContextScores() {
        create(CycleMode.PAIN)
        click(R.string.calendar)
        repeat(3) { index ->
            ui.onAllNodesWithText(text(R.string.set_one))[index].performScrollTo().performClick()
        }
        ui.onNode(isToggleable()).performScrollTo().performClick()
        ui.onAllNodesWithText(text(R.string.save_check))[0].performScrollTo().performClick()
        ui.waitForIdle()
        ui.waitUntil(10_000) { store.load().single().checks.isNotEmpty() }
        ui.onAllNodesWithText(text(R.string.save_check)).fetchSemanticsNodes().indices.forEach { index ->
            ui.onAllNodesWithText(text(R.string.save_check))[index].assertIsNotEnabled()
        }
        ui.onNodeWithText(text(R.string.edit_check)).assertExists()
        ui.onNodeWithText(text(R.string.morning)).assertDoesNotExist()
        ui.onNodeWithText(text(R.string.evening)).assertDoesNotExist()
        click(R.string.edit_check)
        ui.onAllNodesWithText(text(R.string.save_check))[0].assertIsEnabled()
        ui.onAllNodes(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.SetProgress))[1]
            .performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(7f) }
        ui.onAllNodesWithText(text(R.string.save_check))[0].performScrollTo().performClick()
        ui.waitForIdle()
        ui.onNodeWithText(text(R.string.edit_check)).assertExists()
        val cycle = store.load().single()
        assertEquals(mapOf(cycle.zones.single().key to 1), cycle.baseline)
        val check = cycle.checks.single()
        assertEquals(1, check.during[cycle.zones.single().key])
        assertEquals(7, check.after[cycle.zones.single().key])
        assertTrue(check.evening.isEmpty())
        assertTrue(check.morning.isEmpty())
        assertEquals(1, check.quality)
        scenario?.close()
        launch()
        ui.onNodeWithText(zone).performScrollTo().performClick()
        click(R.string.calendar)
        ui.onNode(isToggleable()).assertIsOn()
    }

    @Test fun bundledImagesDecodeAndFullLibraryIsNotExposed() {
        // The tested app cannot depend on network access for its catalog or history.
        val permissions = context.packageManager.getPackageInfo(context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse(permissions.contains(android.Manifest.permission.INTERNET))
        ui.onNodeWithText("Библиотека упражнений").assertDoesNotExist()
        val images = listOf(R.drawable.knee_kr05_start, R.drawable.knee_kr05_end,
            R.drawable.knee_kr25_start, R.drawable.knee_kr25_end,
            R.drawable.exercise_bird_dog, R.drawable.exercise_chair_squat,
            R.drawable.exercise_straight_leg_raise, R.drawable.exercise_band_side_steps,
            R.drawable.exercise_short_foot, R.drawable.exercise_clamshell,
            R.drawable.exercise_calf_raise, R.drawable.exercise_romanian_deadlift,
            R.drawable.exercise_ball_squeeze, R.drawable.exercise_band_dorsiflexion,
            R.drawable.softrun_icon)
        images.forEach { resource ->
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resource, options)
            assertTrue(options.outWidth > 0 && options.outHeight > 0)
        }
        assertNull(exerciseImage("румынская тяга без веса (2×10)"))
        assertNull(exerciseImage("инверсия стопы с лентой (2×12)"))
        assertNotNull(exerciseImage("clamshell с лентой (2×12)"))
        assertNotNull(exerciseImage("подъёмы на носки (2×12)"))
    }

    @Test fun homeIsAvailableFromCreationCycleTabsSlidesAndCloseDialog() {
        click(R.string.new_cycle)
        click(R.string.home)
        assertTrue(store.load().isEmpty())
        create(CycleMode.PAIN)
        listOf(R.string.practices, R.string.calendar, R.string.progress).forEach { page ->
            click(page)
            ui.onNodeWithText(text(R.string.home)).assertIsDisplayed()
            click(R.string.home)
            ui.onNodeWithText(text(R.string.new_cycle)).performScrollTo().assertIsDisplayed()
            ui.onNodeWithText(zone).performScrollTo().performClick()
        }
        click(R.string.open_slides)
        ui.onNode(hasText(text(R.string.home)) and hasAnyAncestor(isDialog())).performClick()
        ui.waitForIdle()
        ui.onNodeWithText(text(R.string.new_cycle)).performScrollTo().assertIsDisplayed()
        ui.onNodeWithText(zone).performScrollTo().performClick()
        click(R.string.close_cycle)
        ui.onNode(hasText(text(R.string.home)) and hasAnyAncestor(isDialog())).performClick()
        ui.waitForIdle()
        ui.onNodeWithText(text(R.string.new_cycle)).performScrollTo().assertIsDisplayed()
        assertNull(store.load().single().closedAt)
        assertEquals(1, store.load().size)
    }

    @Test fun kneeIllustrationsAppearInPrescriptionAndSlidesIncludingFifthExercise() {
        scenario?.close()
        val selected = SelectedZone(6, BodySide.LEFT)
        store.save(listOf(TrainingCycle(mode = CycleMode.PAIN, zones = listOf(selected),
            startedAt = java.time.Instant.now(), timeZone = "Europe/Moscow",
            baseline = mapOf(selected.key to 1))))
        launch()
        val catalog = loadCatalog(context)
        val knee = catalog.first { it.id == 6 }
        val kneeName = context.getString(R.string.zone_side, knee.name, text(R.string.left_side))
        ui.onNodeWithText(kneeName).performScrollTo().performClick()
        val raise = knee.practices[1].prescription
        val steps = knee.practices[4].prescription
        fun frame(prescription: String, label: Int) = context.getString(
            R.string.exercise_frame_description, prescription, text(label))
        ui.onNodeWithContentDescription(frame(raise, R.string.exercise_start_position))
            .performScrollTo().assertIsDisplayed()
        ui.onNodeWithText(steps).performScrollTo().assertIsDisplayed()
        ui.onNodeWithContentDescription(frame(steps, R.string.exercise_end_position))
            .performScrollTo().assertIsDisplayed()
        click(R.string.open_slides)
        click(R.string.slide_next)
        ui.onNode(hasContentDescription(frame(raise, R.string.exercise_start_position)) and
            hasAnyAncestor(isDialog()))
            .performScrollTo().assertIsDisplayed()
        repeat(3) { click(R.string.slide_next) }
        ui.onNode(hasContentDescription(frame(steps, R.string.exercise_end_position)) and
            hasAnyAncestor(isDialog()))
            .performScrollTo().assertIsDisplayed()
        val screenshots = java.io.File(context.getExternalFilesDir(null), "screenshots")
        screenshots.mkdirs()
        java.io.File(screenshots, "knee-side-steps.png").outputStream().use { output ->
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
                .compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)
        }
        assertEquals(knee.practices[4].id, "zone_6_practice_5")
    }

    @Test fun fourCollateralLigamentsCanBeSelectedScoredAndRestoredIndependently() {
        click(R.string.new_cycle)
        val projections = listOf(
            Triple(R.string.view_left, LATERAL_KNEE_LIGAMENT, BodySide.LEFT),
            Triple(R.string.view_right, LATERAL_KNEE_LIGAMENT, BodySide.RIGHT),
            Triple(R.string.view_inner_left, MEDIAL_KNEE_LIGAMENT, BodySide.LEFT),
            Triple(R.string.view_inner_right, MEDIAL_KNEE_LIGAMENT, BodySide.RIGHT))
        val catalog = loadCatalog(context)
        projections.forEach { (view, id, side) ->
            click(view)
            val name = context.getString(R.string.zone_side, catalog.first { it.id == id }.name,
                text(if (side == BodySide.LEFT) R.string.left_side else R.string.right_side))
            ui.onNodeWithContentDescription(name).performScrollTo().performClick()
            ui.waitForIdle()
            ui.onNodeWithContentDescription(name).assertIsSelected()
        }
        click(R.string.to_baseline)
        repeat(4) { index ->
            ui.onAllNodesWithText(text(R.string.set_one))[index].performScrollTo().performClick()
            ui.waitForIdle()
        }
        click(R.string.start_cycle)
        ui.waitUntil(10_000) { store.load().size == 1 }
        val saved = store.load().single()
        assertEquals(projections.map { SelectedZone(it.second, it.third) }.toSet(), saved.zones.toSet())
        assertEquals(saved.zones.map { it.key }.toSet(), saved.baseline.keys)
        ui.onNodeWithText(text(R.string.open_slides)).assertDoesNotExist()
        ui.onAllNodesWithText(text(R.string.zone_content_pending)).assertCountEquals(4)
        scenario?.close()
        launch()
        assertEquals(saved, store.load().single())
    }
}

