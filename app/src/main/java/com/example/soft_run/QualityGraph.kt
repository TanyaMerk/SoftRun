package com.example.soft_run

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.temporal.ChronoUnit

@Composable
internal fun QualityGraph(cycle: TrainingCycle, generatedAt: Instant) {
    val ratings = cycle.qualityHistory(generatedAt)
    Text(stringResource(R.string.quality_graph), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.quality_graph_hint), style = MaterialTheme.typography.bodySmall)
    if (ratings.isEmpty()) {
        Text(stringResource(R.string.quality_graph_empty))
        return
    }
    val description = ratings.map {
        stringResource(R.string.quality_graph_rating, it.date.toString(), it.score)
    }.joinToString("; ")
    val color = MaterialTheme.colorScheme.tertiary
    val axis = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(180.dp).semantics { contentDescription = description }) {
        val margin = 10.dp.toPx()
        val bottom = size.height - margin
        val chartWidth = (size.width - 2 * margin).coerceAtLeast(0f)
        drawLine(axis, Offset(margin, margin), Offset(margin, bottom))
        drawLine(axis, Offset(margin, bottom), Offset(size.width - margin, bottom))
        fun point(rating: DailyQuality): Offset {
            val day = ChronoUnit.DAYS.between(cycle.dateAt(cycle.startedAt), rating.date).toFloat()
            return Offset(margin + chartWidth * day / 21f,
                bottom - (rating.score - 1) / 9f * (bottom - margin))
        }
        ratings.zipWithNext().forEach { (from, to) ->
            if (ChronoUnit.DAYS.between(from.date, to.date) == 1L) {
                drawLine(color, point(from), point(to), strokeWidth = 3.dp.toPx())
            }
        }
        ratings.forEach { drawCircle(color, 4.dp.toPx(), point(it)) }
    }
    Text(description, style = MaterialTheme.typography.bodySmall)
}
