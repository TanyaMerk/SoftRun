@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.soft_run

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Curved muscle envelopes; joint areas keep a distinct rounded contour. */
private fun anatomyRegionShape(zoneId: Int, view: BodyView) = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    when (zoneId) {
        3, 6, LATERAL_KNEE_LIGAMENT, MEDIAL_KNEE_LIGAMENT -> addOval(Rect(0f, 0f, w, h))
        1, 2 -> {
            moveTo(0f, h * .35f)
            cubicTo(w * .25f, 0f, w * .75f, 0f, w, h * .35f)
            lineTo(w * .85f, h)
            quadraticTo(w * .5f, h * .65f, w * .15f, h)
            close()
        }
        10 -> {
            if (view == BodyView.BACK) {
                addOval(Rect(0f, 0f, w, h))
            } else {
            moveTo(w * .2f, 0f)
            cubicTo(w * .8f, 0f, w, h * .2f, w, h * .6f)
            cubicTo(w, h, w * .7f, h, w * .35f, h)
            cubicTo(0f, h, 0f, h * .4f, w * .2f, 0f)
            close()
            }
        }
        else -> {
            val belly = if (zoneId == 9) .4f else .3f
            val tip = if (zoneId == 5 || zoneId == 8 || zoneId == 11) .48f else .38f
            moveTo(w * .45f, 0f)
            cubicTo(w * .85f, 0f, w, h * belly, w * .85f, h * .6f)
            cubicTo(w * .75f, h * .82f, w * .65f, h, w * .55f, h)
            cubicTo(w * tip, h, 0f, h * .45f, w * .1f, h * .2f)
            quadraticTo(w * .15f, 0f, w * .45f, 0f)
            close()
        }
    }
}

@Composable
fun BodyMapPicker(catalog: List<ZoneContent>, chosen: List<SelectedZone>, mode: CycleMode,
                  onToggle: (SelectedZone) -> Unit) {
    var view by remember { mutableStateOf(BodyView.FRONT) }
    val labels = mapOf(BodyView.FRONT to R.string.view_front, BodyView.RIGHT to R.string.view_right,
        BodyView.LEFT to R.string.view_left, BodyView.BACK to R.string.view_back,
        BodyView.INNER_LEFT to R.string.view_inner_left, BodyView.INNER_RIGHT to R.string.view_inner_right)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BodyView.entries.forEach { candidate ->
            FilterChip(view == candidate, { view = candidate }, colors = canvasChipColors(), label = { Text(stringResource(labels.getValue(candidate))) })
        }
    }
    Text(stringResource(R.string.map_orientation), style = MaterialTheme.typography.bodySmall)
    val reference = when (view) {
        BodyView.FRONT -> R.drawable.body_front
        BodyView.BACK -> R.drawable.body_back
        BodyView.LEFT -> R.drawable.body_left
        BodyView.RIGHT -> R.drawable.body_right
        BodyView.INNER_LEFT -> R.drawable.body_inner_left
        BodyView.INNER_RIGHT -> R.drawable.body_inner_right
    }
    val selection = if (mode == CycleMode.PAIN) com.example.soft_run.ui.theme.PainSelection
        else com.example.soft_run.ui.theme.PreventionSelection
    val outline = Color(0xFF795C50)
    val availableHeight = (LocalConfiguration.current.screenHeightDp * .42f).coerceIn(180f, 420f).dp
    BoxWithConstraints(Modifier.fillMaxWidth().height(availableHeight), contentAlignment = Alignment.Center) {
        val viewport = fitReference(view, maxWidth.value, maxHeight.value)
        val mapWidth = viewport.width.dp
        val mapHeight = viewport.height.dp
        Box(Modifier.size(mapWidth, mapHeight)) {
            Image(painterResource(reference), contentDescription = stringResource(labels.getValue(view)),
                contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            bodyRegions(view).forEach { region ->
                val zone = region.zone
                val name = if (view == BodyView.BACK && zone.zoneId == 10) stringResource(R.string.heel)
                    else catalog.first { it.id == zone.zoneId }.name
                val description = stringResource(R.string.zone_side, name,
                    stringResource(if (zone.side == BodySide.LEFT) R.string.left_side else R.string.right_side))
                val isSelected = zone in chosen
                Surface(onClick = { onToggle(zone) }, enabled = isSelected || chosen.size < MAX_SELECTED_ZONES,
                    modifier = Modifier.offset(mapWidth * region.left, mapHeight * region.top)
                        .size(mapWidth * region.width, mapHeight * region.height)
                        .semantics { contentDescription = description; selected = isSelected },
                    shape = remember(zone.zoneId, view) { anatomyRegionShape(zone.zoneId, view) },
                    color = if (isSelected) selection.copy(alpha = .8f) else Color.White.copy(alpha = .12f),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, outline.copy(alpha = .65f))) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(zone.zoneId.toString(), color = Color(0xFF49372F), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
    Text(stringResource(R.string.map_legend), style = MaterialTheme.typography.bodySmall)
    if (view in listOf(BodyView.LEFT, BodyView.RIGHT, BodyView.INNER_LEFT, BodyView.INNER_RIGHT)) {
        Text(stringResource(if (view == BodyView.LEFT || view == BodyView.RIGHT)
            R.string.lateral_knee_hint else R.string.medial_knee_hint),
            style = MaterialTheme.typography.bodyMedium)
    }
    if (view == BodyView.BACK) Text(stringResource(R.string.heel_achilles_hint),
        style = MaterialTheme.typography.bodyMedium)
    bodyMarkers(view).map { it.zone.zoneId }.distinct().forEach { id ->
        val name = if (view == BodyView.BACK && id == 10) stringResource(R.string.heel)
            else catalog.first { it.id == id }.name
        Text("$id · $name", style = MaterialTheme.typography.bodySmall)
    }
    if (chosen.size == MAX_SELECTED_ZONES) Text(stringResource(R.string.zone_limit), color = MaterialTheme.colorScheme.primary)
}
