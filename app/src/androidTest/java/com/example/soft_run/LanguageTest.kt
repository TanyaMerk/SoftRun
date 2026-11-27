package com.example.soft_run

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class LanguageTest {
    @get:Rule val ui = createEmptyComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferences get() = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    private var originalLanguage: String? = null
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before fun prepare() {
        originalLanguage = preferences.getString("language", null)
        preferences.edit().putString("language", "ru").commit()
    }

    @After fun restore() {
        scenario?.close()
        preferences.edit().putString("language", originalLanguage).commit()
    }

    private fun waitFor(text: String) {
        ui.waitUntil(15_000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun languageSwitch_translatesAndSurvivesRelaunch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitFor("Мое движение")
        ui.onNodeWithText("English").performClick()
        waitFor("My movement")
        ui.onNodeWithText("My movement").assertIsDisplayed()
        scenario?.close()
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitFor("My movement")
        ui.onNodeWithText("Русский").performClick()
        waitFor("Мое движение")
    }

    @Test fun translatedCatalog_preservesPrescriptionsAndImageAssignments() {
        fun catalog(language: String): List<ZoneContent> {
            val config = Configuration(context.resources.configuration)
            config.setLocale(Locale.forLanguageTag(language))
            return loadCatalog(context.createConfigurationContext(config))
        }
        val russian = catalog("ru")
        val english = catalog("en")
        assertEquals(russian.map { it.id }, english.map { it.id })
        russian.zip(english).forEach { (ru, en) ->
            assertEquals(ru.practices.map { Triple(it.id, it.frequency, it.kind) },
                en.practices.map { Triple(it.id, it.frequency, it.kind) })
            assertEquals(ru.drills.size, en.drills.size)
            assertFalse((listOf(en.name, en.massage, en.restriction) + en.drills +
                en.practices.map { it.prescription }).any { Regex("[А-Яа-яЁё]").containsMatchIn(it) })
            ru.practices.zip(en.practices).forEach { (original, translated) ->
                assertEquals(original.id, exerciseImage(original.prescription), exerciseImage(translated.prescription))
            }
        }
    }
}
