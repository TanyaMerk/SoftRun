package com.example.soft_run

import kotlin.math.min

enum class BodyView { FRONT, RIGHT, LEFT, BACK, INNER_LEFT, INNER_RIGHT }

const val LATERAL_KNEE_LIGAMENT = 13
const val MEDIAL_KNEE_LIGAMENT = 14
const val BODY_ZONE_COUNT = 14

data class BodyMarker(val zone: SelectedZone, val x: Float, val y: Float)
data class ReferencePanel(val left: Int, val top: Int, val width: Int, val height: Int)
data class MapViewport(val width: Float, val height: Float)
data class BodyRegion(val zone: SelectedZone, val left: Float, val top: Float,
                      val width: Float, val height: Float)

/** Standalone panels contain complete legs and feet. No runtime source cropping. */
fun referencePanel(view: BodyView): ReferencePanel = ReferencePanel(0, 0, when (view) {
    BodyView.FRONT -> 375
    BodyView.BACK -> 290
    BodyView.LEFT -> 250
    BodyView.RIGHT -> 255
    BodyView.INNER_LEFT, BodyView.INNER_RIGHT -> 306
}, 880)

fun fitReference(view: BodyView, availableWidth: Float, availableHeight: Float): MapViewport {
    val panel = referencePanel(view)
    val scale = min(availableWidth.coerceAtLeast(0f) / panel.width,
        availableHeight.coerceAtLeast(0f) / panel.height)
    return MapViewport(panel.width * scale, panel.height * scale)
}

/** Projection-specific regions: only structures visible in that projection are selectable. */
fun bodyRegions(view: BodyView): List<BodyRegion> {
    fun region(id: Int, side: BodySide, x: Float, y: Float, w: Float, h: Float) =
        BodyRegion(SelectedZone(id, side), x - w / 2, y - h / 2, w, h)
    fun pair(id: Int, x: Float, y: Float, w: Float, h: Float): List<BodyRegion> =
        BodySide.entries.map { side ->
            val onLeft = if (view == BodyView.FRONT) side == BodySide.RIGHT else side == BodySide.LEFT
            region(id, side, if (onLeft) x else 1f - x, y, w, h)
        }
    return when (view) {
        BodyView.FRONT -> pair(2, .28f, .115f, .22f, .085f) +
            pair(3, .18f, .23f, .12f, .12f) + pair(4, .29f, .36f, .19f, .23f) +
            pair(5, .39f, .34f, .10f, .18f) + pair(6, .29f, .53f, .19f, .095f) +
            pair(8, .29f, .72f, .15f, .25f) + pair(10, .27f, .943f, .27f, .075f)
        BodyView.BACK -> pair(1, .36f, .04f, .23f, .065f) +
            pair(2, .22f, .10f, .20f, .07f) + pair(3, .27f, .19f, .36f, .18f) +
            pair(12, .27f, .40f, .30f, .24f) + pair(7, .18f, .51f, .10f, .10f) +
            pair(9, .27f, .67f, .25f, .23f) + pair(11, .27f, .84f, .15f, .10f) +
            pair(10, .27f, .944f, .23f, .065f)
        BodyView.LEFT, BodyView.RIGHT -> {
            val side = if (view == BodyView.LEFT) BodySide.LEFT else BodySide.RIGHT
            fun lateral(id: Int, x: Float, y: Float, w: Float, h: Float) =
                region(id, side, if (view == BodyView.RIGHT) x else 1f - x, y, w, h)
            listOf(lateral(1, .63f, .04f, .30f, .065f), lateral(2, .35f, .12f, .32f, .09f),
                lateral(3, .62f, .21f, .44f, .14f), lateral(4, .34f, .37f, .22f, .20f),
                lateral(12, .67f, .37f, .20f, .20f), lateral(7, .49f, .42f, .13f, .17f),
                lateral(6, .28f, .535f, .14f, .08f),
                lateral(LATERAL_KNEE_LIGAMENT, .50f, .55f, .16f, .08f),
                lateral(8, .55f, .735f, .12f, .19f),
                lateral(9, .64f, .69f, .28f, .21f), lateral(11, .68f, .855f, .20f, .10f),
                lateral(10, .47f, .943f, .69f, .075f))
        }
        BodyView.INNER_LEFT, BodyView.INNER_RIGHT -> {
            val side = if (view == BodyView.INNER_LEFT) BodySide.LEFT else BodySide.RIGHT
            fun medial(id: Int, x: Float, y: Float, w: Float, h: Float) =
                region(id, side, if (view == BodyView.INNER_LEFT) x else 1f - x, y, w, h)
            // Only the medial surface of the foreground leg; the other leg is not interactive.
            listOf(medial(5, .23f, .34f, .17f, .22f),
                medial(MEDIAL_KNEE_LIGAMENT, .28f, .55f, .16f, .08f),
                medial(8, .40f, .73f, .14f, .21f),
                medial(10, .32f, .947f, .48f, .065f))
        }
    }
}

fun bodyMarkers(view: BodyView): List<BodyMarker> = bodyRegions(view).map {
    BodyMarker(it.zone, it.left + it.width / 2, it.top + it.height / 2)
}

fun toggleZone(chosen: List<SelectedZone>, zone: SelectedZone): List<SelectedZone> = when {
    zone in chosen -> chosen - zone
    chosen.size < MAX_SELECTED_ZONES -> chosen + zone
    else -> chosen
}
