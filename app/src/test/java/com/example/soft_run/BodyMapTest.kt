package com.example.soft_run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyMapTest {
    @Test fun rearHeelAndAchillesAreSeparateNonOverlappingSelectionsOnEachSide() {
        BodySide.entries.forEach { side ->
            val regions = bodyRegions(BodyView.BACK)
            val heel = regions.single { it.zone == SelectedZone(10, side) }
            val achilles = regions.single { it.zone == SelectedZone(11, side) }
            assertTrue(achilles.top + achilles.height < heel.top)
            val chosen = toggleZone(toggleZone(emptyList(), heel.zone), achilles.zone)
            assertEquals(2, chosen.size)
            assertTrue(heel.zone.key != achilles.zone.key)
            assertEquals(listOf(achilles.zone), toggleZone(chosen, heel.zone))
        }
    }

    @Test fun entireImageFitsPortraitAndLandscapeViewportsWithoutCropping() {
        BodyView.entries.forEach { view ->
            val panel = referencePanel(view)
            listOf(180f to 240f, 320f to 420f, 600f to 180f).forEach { (width, height) ->
                val fitted = fitReference(view, width, height)
                assertTrue(fitted.width <= width + .001f && fitted.height <= height + .001f)
                assertEquals(panel.width.toFloat() / panel.height, fitted.width / fitted.height, .0001f)
                assertEquals(0, panel.left)
                assertEquals(0, panel.top)
            }
        }
    }

    @Test fun innerViewsOnlyExposeMedialRegionsOfTheSpecifiedLeg() {
        listOf(BodyView.INNER_LEFT to BodySide.LEFT, BodyView.INNER_RIGHT to BodySide.RIGHT).forEach { (view, side) ->
            val zones = bodyMarkers(view).map { it.zone }
            assertTrue(zones.all { it.side == side })
            assertEquals(setOf(5, MEDIAL_KNEE_LIGAMENT, 8, 10), zones.map { it.zoneId }.toSet())
            val knee = bodyRegions(view).single { it.zone.zoneId == MEDIAL_KNEE_LIGAMENT }
            if (view == BodyView.INNER_LEFT) assertTrue(knee.left + knee.width < .5f)
            else assertTrue(knee.left > .5f)
        }
        val left = bodyMarkers(BodyView.INNER_LEFT)
        val right = bodyMarkers(BodyView.INNER_RIGHT)
        left.zip(right).forEach { (a, b) -> assertEquals(1f, a.x + b.x, .0001f) }
    }

    @Test fun clickableRegionsStayInsideReferenceAtEveryScreenSize() {
        BodyView.entries.forEach { view ->
            val regions = bodyRegions(view)
            assertEquals(bodyMarkers(view).map { it.zone }, regions.map { it.zone })
            regions.forEach { region ->
                listOf(180f, 240f, 320f, 600f).forEach { width ->
                    assertTrue(region.left * width >= 0f)
                    assertTrue((region.left + region.width) * width <= width + .001f)
                    assertTrue(region.top >= 0f && region.top + region.height <= 1.00001f)
                }
            }
        }
    }

    @Test fun everyZoneAndSideIsReachableWithoutDuplicateMarkersInOneView() {
        val all = BodyView.entries.flatMap { bodyMarkers(it) }
        assertEquals((1..BODY_ZONE_COUNT).flatMap { id -> BodySide.entries.map { SelectedZone(id, it) } }.toSet(),
            all.map { it.zone }.toSet())
        BodyView.entries.forEach { view ->
            val markers = bodyMarkers(view)
            assertEquals(markers.size, markers.map { it.zone }.distinct().size)
            assertTrue(markers.all { it.x in 0f..1f && it.y in 0f..1f })
        }
    }

    @Test fun frontAndBackRespectAthletesSide() {
        val front = bodyMarkers(BodyView.FRONT).first { it.zone == SelectedZone(3, BodySide.RIGHT) }
        val back = bodyMarkers(BodyView.BACK).first { it.zone == SelectedZone(3, BodySide.RIGHT) }
        assertTrue(front.x < .5f)
        assertTrue(back.x > .5f)
        assertTrue(bodyMarkers(BodyView.LEFT).all { it.zone.side == BodySide.LEFT })
        assertTrue(bodyMarkers(BodyView.RIGHT).all { it.zone.side == BodySide.RIGHT })
    }

    @Test fun changingFullLegViewDoesNotCreateAnotherFootZone() {
        val top = bodyMarkers(BodyView.FRONT).first { it.zone == SelectedZone(10, BodySide.LEFT) }.zone
        val sole = bodyMarkers(BodyView.BACK).first { it.zone == SelectedZone(10, BodySide.LEFT) }.zone
        assertEquals(top, sole)
        assertTrue(toggleZone(toggleZone(emptyList(), top), sole).isEmpty())
    }

    @Test fun selectionLimitAllowsRemovalAndSeparateSides() {
        val three = listOf(SelectedZone(1, BodySide.LEFT), SelectedZone(1, BodySide.RIGHT), SelectedZone(10, BodySide.LEFT))
        val four = toggleZone(three, SelectedZone(10, BodySide.RIGHT))
        assertEquals(4, four.size)
        assertEquals(four, toggleZone(four, SelectedZone(6, BodySide.RIGHT)))
        assertEquals(3, toggleZone(four, four.first()).size)
    }

    @Test fun collateralLigamentsHaveFourIndependentKeysAndDoNotOverlapOtherKneeRegions() {
        var chosen = emptyList<SelectedZone>()
        listOf(BodyView.LEFT, BodyView.RIGHT, BodyView.INNER_LEFT, BodyView.INNER_RIGHT).forEach { view ->
            val internal = view == BodyView.INNER_LEFT || view == BodyView.INNER_RIGHT
            val id = if (internal) MEDIAL_KNEE_LIGAMENT else LATERAL_KNEE_LIGAMENT
            val expectedSide = if (view == BodyView.LEFT || view == BodyView.INNER_LEFT) BodySide.LEFT else BodySide.RIGHT
            val regions = bodyRegions(view)
            val knee = regions.single { it.zone.zoneId == id }
            assertEquals(expectedSide, knee.zone.side)
            assertTrue(regions.none { it.zone.zoneId == if (internal) LATERAL_KNEE_LIGAMENT else MEDIAL_KNEE_LIGAMENT })
            regions.filter { it.zone.zoneId in listOf(6, 7) }.forEach { other ->
                assertTrue(knee.left + knee.width <= other.left || other.left + other.width <= knee.left ||
                    knee.top + knee.height <= other.top || other.top + other.height <= knee.top)
            }
            chosen = toggleZone(chosen, knee.zone)
        }
        assertEquals(4, chosen.size)
        assertEquals(4, chosen.map { it.key }.distinct().size)
    }
}
