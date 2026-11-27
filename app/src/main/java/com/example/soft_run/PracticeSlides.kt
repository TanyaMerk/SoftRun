@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.soft_run

import com.example.soft_run.ui.theme.LocalCyclePalette
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

data class PracticeSlide(val title: String, val prescription: String, val restriction: String,
                         val practiceId: String? = null)

@Composable
fun PracticeSlides(slides: List<PracticeSlide>, onHome: () -> Unit, onDismiss: () -> Unit) {
    if (slides.isEmpty()) return
    var position by rememberSaveable(slides) { mutableIntStateOf(0) }
    val index = position.coerceIn(slides.indices)
    val slide = slides[index]
    Dialog(onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().systemBarsPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(colors = canvasButtonColors(), onClick = onHome) { Text(stringResource(R.string.home)) }
                    TextButton(colors = canvasButtonColors(), onClick = onDismiss) { Text(stringResource(R.string.exit_slides)) }
                }
                Text(stringResource(R.string.slide_number, index + 1, slides.size),
                    style = MaterialTheme.typography.labelLarge)
                // Recreate scrolling for each card so the next instruction starts at the top.
                androidx.compose.runtime.key(index) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(slide.title, style = MaterialTheme.typography.headlineSmall)
                        if (kneeExerciseFrames(slide.practiceId) != null || exerciseImage(slide.prescription) != null) {
                            Surface(color = LocalCyclePalette.current.exerciseSurface,
                                shape = MaterialTheme.shapes.large) {
                                Column(Modifier.padding(12.dp)) {
                                    ExerciseIllustration(slide.practiceId, slide.prescription, 244.dp)
                                }
                            }
                        }
                        Text(slide.prescription, style = MaterialTheme.typography.bodyLarge)

                    }
                }
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(colors = canvasButtonColors(), onClick = { position = index - 1 }, enabled = index > 0) {
                        Text(stringResource(R.string.slide_previous))
                    }
                    Button(onClick = { if (index == slides.lastIndex) onDismiss() else position = index + 1 }) {
                        Text(stringResource(if (index == slides.lastIndex) R.string.finish_slides else R.string.slide_next))
                    }
                }
                Text(stringResource(R.string.slides_completion_hint), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

