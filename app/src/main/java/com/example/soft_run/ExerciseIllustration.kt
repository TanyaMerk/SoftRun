package com.example.soft_run

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal data class ExerciseFrames(val start: Int, val end: Int)

// Bind the exact technique to stable catalog IDs, independent of translation and leg side.
internal fun kneeExerciseFrames(practiceId: String?): ExerciseFrames? = when (practiceId) {
    "zone_6_practice_2" -> ExerciseFrames(R.drawable.knee_kr05_start, R.drawable.knee_kr05_end)
    "zone_6_practice_5", "zone_7_practice_2" ->
        ExerciseFrames(R.drawable.knee_kr25_start, R.drawable.knee_kr25_end)
    else -> null
}

@Composable
internal fun ExerciseIllustration(practiceId: String?, prescription: String, height: Dp) {
    val frames = kneeExerciseFrames(practiceId)
    if (frames != null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(R.string.exercise_start_position to frames.start,
                R.string.exercise_end_position to frames.end).forEach { (label, resource) ->
                Column(Modifier.weight(1f)) {
                    Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
                    Image(painterResource(resource),
                        contentDescription = stringResource(R.string.exercise_frame_description,
                            prescription, stringResource(label)),
                        modifier = Modifier.fillMaxWidth().height(height))
                }
            }
        }
        Text(stringResource(R.string.image_reference), style = MaterialTheme.typography.bodySmall)
    } else {
        exerciseImage(prescription)?.let { resource ->
            Image(painterResource(resource), contentDescription = prescription,
                modifier = Modifier.fillMaxWidth().height(height).padding(4.dp))
            Text(stringResource(R.string.image_reference), style = MaterialTheme.typography.bodySmall)
        }
    }
}
