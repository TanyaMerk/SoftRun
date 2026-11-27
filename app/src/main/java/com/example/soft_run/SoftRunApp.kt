@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.soft_run

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.soft_run.ui.theme.LocalCyclePalette
import com.example.soft_run.ui.theme.Accent
import com.example.soft_run.ui.theme.PreventionSelection
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun SoftRunApp() {
    val context = LocalContext.current
    val store = remember { LocalStore(context) }
    val scope = rememberCoroutineScope()
    var catalog by remember { mutableStateOf<List<ZoneContent>>(emptyList()) }
    var cycles by remember { mutableStateOf<List<TrainingCycle>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var now by remember { mutableStateOf(Instant.now()) }

    fun persist(next: List<TrainingCycle>, onSaved: () -> Unit = {}) {
        if (saving || loadError) return
        saving = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { store.save(next) } }
            if (result.isSuccess) { cycles = next; saveError = false; onSaved() } else saveError = true
            saving = false
        }
    }
    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val contents = loadCatalog(context)
                val loaded = store.load()
                val updated = loaded.map { it.closeIfExpired(Instant.now()) }
                if (updated != loaded) store.save(updated)
                contents to updated
            }
        }
        result.onSuccess { catalog = it.first; cycles = it.second }.onFailure { loadError = true }
        loading = false
    }
    LaunchedEffect(loading) {
        if (!loading && !loadError) while (true) {
            now = Instant.now()
            if (!saving) {
                val updated = cycles.map { it.closeIfExpired(now) }
                if (updated != cycles) persist(updated)
            }
            delay(1_000)
        }
    }
    val goHome: () -> Unit = { creating = false; selectedId = null }
    BackHandler(creating || selectedId != null, onBack = goHome)
    val homeScreen = !creating && selectedId == null
    Surface(Modifier.fillMaxSize(), color = if (homeScreen) Accent else MaterialTheme.colorScheme.background,
        contentColor = if (homeScreen) com.example.soft_run.ui.theme.WarmIvory else MaterialTheme.colorScheme.onBackground) {
        val screenScroll = rememberScrollState()
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(20.dp)) {
        if (creating || selectedId != null) {
            OutlinedButton(colors = canvasButtonColors(), onClick = goHome, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.home))
            }
            Spacer(Modifier.height(8.dp))
        }
        Column(Modifier.weight(1f).fillMaxWidth()
            .then(if (creating) Modifier else Modifier.verticalScroll(screenScroll)),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!creating) BrandHeader(onAccent = homeScreen)
            if (saving) CircularProgressIndicator()
            if (saveError) Text(stringResource(R.string.save_error), color = MaterialTheme.colorScheme.error)
            when {
                loading -> CircularProgressIndicator()
                loadError -> Text(stringResource(R.string.load_error), color = MaterialTheme.colorScheme.error)
                creating -> CreateCycle(catalog, saving, { creating = false }) { cycle ->
                    persist(cycles + cycle) { creating = false; selectedId = cycle.id }
                }
                selectedId != null -> cycles.find { it.id == selectedId }?.let { cycle ->
                    CycleDetails(cycle, catalog, now, saving, { selectedId = null }, goHome) { updated, onSaved ->
                        persist(cycles.map { if (it.id == updated.id) updated else it }, onSaved)
                    }
                }
                else -> {
                    HomeOverview(cycles.count { it.isActive(now) }, cycles.sumOf { cycle -> cycle.checks.count { it.completed } })
                    Button(onClick = { creating = true }, enabled = !saving,
                        modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text(stringResource(R.string.new_cycle), style = MaterialTheme.typography.labelLarge)
                    }
                    if (cycles.none { it.isActive(now) }) Text(stringResource(R.string.no_active_cycles))
                    Text(stringResource(R.string.active_cycles), style = MaterialTheme.typography.titleLarge)
                    cycles.filter { it.isActive(now) }.forEach { CycleTile(it, catalog) { selectedId = it.id } }
                    if (cycles.any { !it.isActive(now) }) Text(stringResource(R.string.archive), style = MaterialTheme.typography.titleLarge)
                    cycles.filterNot { it.isActive(now) }.forEach { CycleTile(it, catalog) { selectedId = it.id } }
                }
            }
            if (!creating) Spacer(Modifier.height(24.dp))
        }
        }
    }
}

@Composable
private fun ZoneName(zone: SelectedZone, catalog: List<ZoneContent>): String = stringResource(
    R.string.zone_side, catalog.first { it.id == zone.zoneId }.name,
    stringResource(if (zone.side == BodySide.LEFT) R.string.left_side else R.string.right_side))

@Composable
private fun CycleModeBadge(mode: CycleMode) {
    val modeColor = if (mode == CycleMode.PAIN) PreventionSelection
        else MaterialTheme.colorScheme.primaryContainer
    Surface(
        color = lerp(MaterialTheme.colorScheme.surface, modeColor, 0.55f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            stringResource(if (mode == CycleMode.PAIN) R.string.pain_cycle else R.string.prevention),
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
private fun CycleTile(cycle: TrainingCycle, catalog: List<ZoneContent>, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = LocalCyclePalette.current.cycleSurface,
            contentColor = LocalCyclePalette.current.onCycleSurface)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CycleModeBadge(cycle.mode)
            cycle.zones.forEach { Text(ZoneName(it, catalog)) }
            Text(stringResource(R.string.design_cycle_since,
                cycle.dateAt(cycle.startedAt).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))),
                style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.design_open_cycle), style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ColumnScope.CreateCycle(catalog: List<ZoneContent>, saving: Boolean, onBack: () -> Unit,
                        onCreate: (TrainingCycle) -> Unit) {
    var mode by remember { mutableStateOf(CycleMode.PAIN) }
    var chosen by remember { mutableStateOf<List<SelectedZone>>(emptyList()) }
    var baseline by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var showZoneList by remember { mutableStateOf(false) }
    var assessing by remember { mutableStateOf(false) }
    val formScroll = rememberScrollState()
    LaunchedEffect(assessing) { formScroll.scrollTo(0) }
    BackHandler(assessing && !saving) { assessing = false }
    val toggle: (SelectedZone) -> Unit = { zone ->
        chosen = toggleZone(chosen, zone)
        baseline = baseline.filterKeys { key -> chosen.any { it.key == key } }
    }
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(formScroll),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(colors = canvasButtonColors(), onClick = { if (assessing) assessing = false else onBack() }, enabled = !saving) {
            Text(stringResource(R.string.back))
        }
        if (!assessing) {
        Text(stringResource(R.string.choose_mode), style = MaterialTheme.typography.titleLarge)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(mode == CycleMode.PAIN, { mode = CycleMode.PAIN }, colors = canvasChipColors(), label = { Text(stringResource(R.string.pain_cycle)) })
            FilterChip(mode == CycleMode.PREVENTION, { mode = CycleMode.PREVENTION }, colors = canvasChipColors(), label = { Text(stringResource(R.string.prevention)) })
        }
        Text(stringResource(R.string.choose_zones, chosen.size))
        BodyMapPicker(catalog, chosen, mode, toggle)
        chosen.forEach { zone ->
            TextButton(colors = canvasButtonColors(), onClick = { toggle(zone) }) {
                Text(stringResource(R.string.remove_zone, ZoneName(zone, catalog)))
            }
        }
        TextButton(colors = canvasButtonColors(), onClick = { showZoneList = !showZoneList }) {
            Text(stringResource(if (showZoneList) R.string.hide_zone_list else R.string.show_zone_list))
        }
        if (showZoneList) catalog.forEach { content ->
            Text(content.name, style = MaterialTheme.typography.titleMedium)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BodySide.entries.forEach { side ->
                    val zone = SelectedZone(content.id, side)
                    FilterChip(zone in chosen, {
                        toggle(zone)
                    }, enabled = zone in chosen || chosen.size < MAX_SELECTED_ZONES, colors = canvasChipColors(), label = {
                        Text(stringResource(if (side == BodySide.LEFT) R.string.left_side else R.string.right_side))
                    })
                }
            }
        }
        } else {
            Text(stringResource(R.string.baseline_step), style = MaterialTheme.typography.titleLarge)
            chosen.forEach { zone ->
                Score(ZoneName(zone, catalog), baseline[zone.key], R.string.pain_scale) { baseline = baseline + (zone.key to it) }
            }
        }
    }
    val missingScores = chosen.count { it.key !in baseline }
    if (chosen.isEmpty()) Text(stringResource(R.string.start_choose_zone))
    else if (assessing && missingScores > 0) {
        Text(stringResource(R.string.start_missing_scores, missingScores),
            color = MaterialTheme.colorScheme.primary)
    }
    Button(modifier = Modifier.fillMaxWidth(), enabled = !saving && chosen.isNotEmpty() &&
        (!assessing || missingScores == 0), onClick = {
        if (mode == CycleMode.PAIN && !assessing) {
            assessing = true
        } else {
        onCreate(TrainingCycle(mode = mode, zones = chosen, startedAt = Instant.now(),
            timeZone = ZoneId.systemDefault().id, baseline = if (mode == CycleMode.PAIN) baseline else emptyMap()))
        }
    }) { Text(stringResource(if (mode == CycleMode.PAIN && !assessing) R.string.to_baseline else R.string.start_cycle)) }
}

@Composable
private fun Score(title: String, value: Int?, hint: Int, enabled: Boolean = true, onChange: (Int) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleSmall)
    Text(if (value == null) stringResource(R.string.choose_score) else stringResource(R.string.score_value, value))
    Slider(value = (value ?: 1).toFloat(), onValueChange = { onChange(it.roundToInt()) }, valueRange = 1f..10f, steps = 8, enabled = enabled)
    TextButton(colors = canvasButtonColors(), onClick = { onChange(1) }, enabled = enabled) { Text(stringResource(R.string.set_one)) }
    Text(stringResource(hint), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun CycleDetails(cycle: TrainingCycle, catalog: List<ZoneContent>, now: Instant, saving: Boolean,
                         onBack: () -> Unit, onHome: () -> Unit,
                         onChange: (TrainingCycle, () -> Unit) -> Unit) {
    var page by remember(cycle.id) { mutableStateOf(0) }
    var closing by remember { mutableStateOf(false) }
    var preview by remember(cycle.id, cycle.checks) { mutableStateOf<ProgressArtifact?>(null) }
    val active = cycle.isActive(now)
    TextButton(colors = canvasButtonColors(), onClick = onBack) { Text(stringResource(R.string.back)) }
    CycleModeBadge(cycle.mode)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(R.string.practices, R.string.calendar, R.string.progress).forEachIndexed { index, label ->
            FilterChip(page == index, { page = index }, colors = canvasChipColors(), label = { Text(stringResource(label)) })
        }
    }
    if (page == 0) Prescription(cycle, catalog, now, onHome) else if (page == 1) {
        CycleCalendar(cycle, now)
        if (active) CheckForm(cycle, catalog, now, saving, onChange)
        else Text(stringResource(R.string.closed_read_only))
        cycle.checks.sortedByDescending { it.date }.forEach { check ->
            Text(stringResource(R.string.day_status, check.date.toString(),
                stringResource(if (check.completed) R.string.completed else R.string.not_completed)))
            if (cycle.mode == CycleMode.PAIN) cycle.zones.forEach { zone ->
                Text(stringResource(R.string.day_scores, ZoneName(zone, catalog),
                    check.during[zone.key]?.toString() ?: "—", check.after[zone.key]?.toString() ?: "—"))
            }
        }
    } else {
        if (active) Button(onClick = { preview = cycle.progress(Instant.now()) }) { Text(stringResource(R.string.generate_progress)) }
        val artifact = cycle.artifact ?: preview ?: cycle.progress(now)
        run {
            if (cycle.mode == CycleMode.PREVENTION) {
                CompletionGraph(cycle, artifact.generatedAt)
                QualityGraph(cycle, artifact.generatedAt)
            }
            artifact.zones.forEach { result ->
                Text(ZoneName(cycle.zones.first { it.key == result.key }, catalog), style = MaterialTheme.typography.titleMedium)
                PainGraph(cycle, result.key, artifact.generatedAt)
            }
            Text(stringResource(R.string.completed_days, artifact.completedDays))
            artifact.zones.forEach { result ->
                Text(ZoneName(cycle.zones.first { it.key == result.key }, catalog), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.progress_scores, result.initial?.toString() ?: "—",
                    result.latest?.toString() ?: "—", result.difference?.toString() ?: "—", result.filledDays))
                if (result.filledDays == 0) Text(stringResource(R.string.insufficient_data))
            }
        }
        WeeklyReview(cycle, catalog, now)
    }
    if (active) OutlinedButton(colors = canvasButtonColors(), onClick = { closing = true }, enabled = !saving) { Text(stringResource(R.string.close_cycle)) }
    if (closing) AlertDialog(onDismissRequest = { closing = false }, title = { Text(stringResource(R.string.close_cycle)) },
        text = { Text(stringResource(R.string.close_confirmation)) },
        confirmButton = { TextButton(colors = canvasButtonColors(), onClick = { onChange(cycle.close(Instant.now())) {}; closing = false }, enabled = !saving) {
            Text(stringResource(R.string.close_cycle))
        } }, dismissButton = {
            FlowRow {
                TextButton(colors = canvasButtonColors(), onClick = { closing = false }) { Text(stringResource(R.string.cancel)) }
                TextButton(colors = canvasButtonColors(), onClick = onHome, enabled = !saving) { Text(stringResource(R.string.home)) }
            }
        })
}

@Composable
private fun WeeklyReview(cycle: TrainingCycle, catalog: List<ZoneContent>, now: Instant) {
    var expanded by remember(cycle.id) { mutableStateOf<Int?>(null) }
    Text(stringResource(R.string.weekly_review), style = MaterialTheme.typography.titleLarge)
    Text(stringResource(R.string.weekly_explanation), style = MaterialTheme.typography.bodySmall)
    cycle.weeklyOverview(now).forEach { week ->
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.weekly_dates, week.number, week.from.toString(), week.through.toString()),
                    style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.weekly_completion, week.completedDays, week.recordedDays))
                if (cycle.mode == CycleMode.PAIN) {
                    TextButton(colors = canvasButtonColors(), onClick = { expanded = if (expanded == week.number) null else week.number }) {
                        Text(stringResource(if (expanded == week.number) R.string.weekly_hide else R.string.weekly_details))
                    }
                    if (expanded == week.number) {
                        week.zones.forEach { zone ->
                            Text(ZoneName(zone.zone, catalog), style = MaterialTheme.typography.titleSmall)
                            ScoreSummary(stringResource(R.string.during), zone.during)
                            ScoreSummary(stringResource(R.string.after_training), zone.after)

                        }
                        ScoreSummary(stringResource(R.string.quality), week.quality)
                    }
                } else {
                    ScoreSummary(stringResource(R.string.quality), week.quality)
                }
            }
        }
    }
}

@Composable
private fun ScoreSummary(label: String, score: ScoreOverview) {
    Text(stringResource(R.string.weekly_scores, label, score.first?.toString() ?: "—",
        score.last?.toString() ?: "—", score.change?.toString() ?: "—", score.count))
    if (score.count < 2) Text(stringResource(R.string.weekly_not_enough), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun CycleCalendar(cycle: TrainingCycle, now: Instant) {
    val days = cycle.calendarDays(now)
    Text(stringResource(R.string.calendar_interval), style = MaterialTheme.typography.bodySmall)
    days.chunked(7).forEach { week ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            week.forEach { day ->
                val label = when (day.status) {
                    CalendarStatus.COMPLETED -> R.string.calendar_completed
                    CalendarStatus.RECORDED -> R.string.calendar_recorded
                    CalendarStatus.MISSING -> R.string.calendar_missing
                    CalendarStatus.TODAY -> R.string.calendar_today
                    CalendarStatus.UPCOMING -> R.string.calendar_upcoming
                    CalendarStatus.CLOSED -> R.string.calendar_closed
                }
                Surface(modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.small,
                    color = if (day.status == CalendarStatus.COMPLETED) Accent
                        else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (day.status == CalendarStatus.COMPLETED) androidx.compose.ui.graphics.Color.White
                        else MaterialTheme.colorScheme.onSurface) {
                    Column(Modifier.padding(4.dp)) {
                        Text("${day.date.dayOfMonth}.${day.date.monthValue}", style = MaterialTheme.typography.labelSmall)
                        Text(stringResource(label), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    Text(stringResource(R.string.calendar_legend), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun Prescription(cycle: TrainingCycle, catalog: List<ZoneContent>, now: Instant, onHome: () -> Unit) {
    val strengthDay = cycle.isStrengthDay(cycle.dateAt(now))
    val drillsAllowed = includesDrills(cycle.mode, strengthDay, !cycle.isActive(now))
    var viewing by remember(cycle.id) { mutableStateOf(false) }
    val slides = cycle.zones.flatMap { zone ->
        val content = catalog.first { it.id == zone.zoneId }
        val title = ZoneName(zone, catalog)
        content.practices.forSession(cycle.mode, strengthDay, !cycle.isActive(now)).map { PracticeSlide(title, it.prescription, content.restriction, it.id) } +
            listOfNotNull(content.massage.takeIf { it.isNotBlank() }?.let {
                PracticeSlide(title, it, content.restriction)
            })
    } + if (drillsAllowed) {
        cycle.zones.flatMap { zone ->
            val content = catalog.first { it.id == zone.zoneId }
            val title = stringResource(R.string.drills) + " · " + ZoneName(zone, catalog)
            content.drills.map { PracticeSlide(title, it, content.restriction) }
        }.take(3)
    } else emptyList()
    if (slides.isNotEmpty()) Button(onClick = { viewing = true }) { Text(stringResource(R.string.open_slides)) }
    if (viewing) PracticeSlides(slides, onHome = onHome) { viewing = false }
    Text(stringResource(if (cycle.mode == CycleMode.PAIN) R.string.pain_practices_day
        else if (strengthDay) R.string.strength_day else R.string.daily_day))
    cycle.zones.forEach { zone ->
        val content = catalog.first { it.id == zone.zoneId }
        Text(ZoneName(zone, catalog), style = MaterialTheme.typography.titleLarge)
        if (content.practices.isEmpty() && content.massage.isBlank() && content.drills.isEmpty()) {
            Text(stringResource(R.string.zone_content_pending))
        }

        content.practices.forSession(cycle.mode, strengthDay, !cycle.isActive(now)).forEach { practice ->
            val prescription = practice.prescription
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                containerColor = LocalCyclePalette.current.exerciseSurface,
                contentColor = LocalCyclePalette.current.onExerciseSurface)) {
                Column(Modifier.padding(12.dp)) {
                    Text(prescription)
                    ExerciseIllustration(practice.id, prescription, 160.dp)
                }
            }
        }
        Text(content.massage)
    }
    if (drillsAllowed) {
        Text(stringResource(R.string.drills), style = MaterialTheme.typography.titleLarge)
        cycle.zones.flatMap { zone -> catalog.first { it.id == zone.zoneId }.drills }.take(3).forEach { Text(it) }
    }
}

@Composable
private fun CheckForm(cycle: TrainingCycle, catalog: List<ZoneContent>, now: Instant, saving: Boolean,
                      onChange: (TrainingCycle, () -> Unit) -> Unit) {
    val date = cycle.dateAt(now)
    val saved = cycle.checks.find { it.date == date }
    val old = saved ?: DailyCheck(date)
    var editing by remember(cycle.id, date) { mutableStateOf(saved == null) }
    var completed by remember(cycle.id, date, cycle.checks) { mutableStateOf(old.completed) }
    var during by remember(cycle.id, date, cycle.checks) { mutableStateOf(old.during) }
    var after by remember(cycle.id, date, cycle.checks) { mutableStateOf(old.after) }
    var quality by remember(cycle.id, date, cycle.checks) { mutableStateOf(old.quality) }
    var rejected by remember(cycle.id, date) { mutableStateOf(false) }
    val editable = editing && !saving && cycle.canEditCheck(date, now)
    val complete = quality != null && (cycle.mode == CycleMode.PREVENTION ||
        cycle.zones.all { it.key in during && it.key in after })
    val draft = old.copy(completed = completed, during = during, after = after, quality = quality)
    val save: () -> Unit = {
        runCatching { cycle.record(draft, Instant.now()) }
            .onSuccess { updated ->
                rejected = false
                onChange(updated) { editing = false }
            }.onFailure { rejected = true }
    }
    Text(date.toString(), style = MaterialTheme.typography.titleMedium)
    if (saved != null && !editing) {
        Text(stringResource(R.string.check_saved), color = MaterialTheme.colorScheme.primary)
        OutlinedButton(colors = canvasButtonColors(), onClick = { editing = true }, enabled = !saving && cycle.canEditCheck(date, now)) {
            Icon(painterResource(R.drawable.ic_edit), contentDescription = null)
            Spacer(Modifier.padding(4.dp))
            Text(stringResource(R.string.edit_check))
        }
        Text(stringResource(R.string.edit_until_midnight), style = MaterialTheme.typography.bodySmall)
    } else Text(stringResource(R.string.check_confirm_hint), style = MaterialTheme.typography.bodySmall)
    if (cycle.mode == CycleMode.PAIN) Button(onClick = save, modifier = Modifier.fillMaxWidth(), enabled = editable && complete) {
        Text(stringResource(if (saving) R.string.check_saving else R.string.save_check))
    }
    Row {
        Checkbox(completed, { completed = it }, enabled = editable)
        Text(stringResource(R.string.training_completed), modifier = Modifier.padding(top = 12.dp))
    }
    if (cycle.mode == CycleMode.PAIN) {
        cycle.zones.forEach { zone ->
            Text(ZoneName(zone, catalog), style = MaterialTheme.typography.titleMedium)
            Score(stringResource(R.string.during), during[zone.key], R.string.pain_scale, editable) {
                during = during + (zone.key to it)
            }
            Score(stringResource(R.string.after_training), after[zone.key], R.string.pain_scale, editable) {
                after = after + (zone.key to it)
            }
        }
    }
    Score(stringResource(R.string.quality), quality, R.string.quality_scale, editable) { quality = it }
    Button(onClick = save, modifier = Modifier.fillMaxWidth(), enabled = editable && complete) {
        Text(stringResource(if (saving) R.string.check_saving else R.string.save_check))
    }
    if (rejected) Text(stringResource(R.string.check_time_changed), color = MaterialTheme.colorScheme.error)
}
@Composable
private fun CompletionGraph(cycle: TrainingCycle, generatedAt: Instant) {
    val color = MaterialTheme.colorScheme.primary
    val axis = MaterialTheme.colorScheme.outlineVariant
    val days = cycle.calendarDays(generatedAt).takeWhile { it.date <= cycle.dateAt(generatedAt) &&
        (cycle.closedAt == null || it.date <= cycle.dateAt(cycle.closedAt)) }
    Text(stringResource(R.string.completion_graph), style = MaterialTheme.typography.titleMedium)
    Canvas(Modifier.fillMaxWidth().height(180.dp)) {
        val bottom = size.height - 8f
        drawLine(axis, Offset(0f, bottom), Offset(size.width, bottom))
        var count = 0
        var previous = Offset(0f, bottom)
        days.forEachIndexed { index, day ->
            if (day.status == CalendarStatus.COMPLETED) count++
            val point = Offset(size.width * (index + 1) / 22f, bottom - count / 22f * (bottom - 8))
            drawLine(color, previous, point, strokeWidth = 3f)
            drawCircle(color, 3f, point)
            previous = point
        }
    }
    Text(stringResource(R.string.completion_graph_hint), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun PainGraph(cycle: TrainingCycle, key: String, generatedAt: Instant) {
    val colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.error)
    val axis = MaterialTheme.colorScheme.outlineVariant
    Text(stringResource(R.string.graph_legend), style = MaterialTheme.typography.bodySmall)
    Canvas(Modifier.fillMaxWidth().height(180.dp)) {
        val first = cycle.dateAt(cycle.startedAt)
        val last = cycle.dateAt(minOf(generatedAt, cycle.closedAt ?: cycle.endsAt))
        val count = java.time.temporal.ChronoUnit.DAYS.between(first, last).toInt().coerceIn(0, 21) + 1
        val bottom = size.height - 8f
        drawLine(axis, Offset(0f, bottom), Offset(size.width, bottom))
        drawLine(axis, Offset(0f, 8f), Offset(0f, bottom))
        (0..1).forEach { context ->
            val points = (0..count).map { index ->
                val check = cycle.checks.find { it.date == first.plusDays(index.toLong() - 1) }
                val score = if (index == 0) cycle.baseline[key] else when (context) {
                    0 -> check?.during?.get(key)
                    1 -> check?.after?.get(key)
                    else -> null
                }
                Offset(size.width * index / 22f, bottom - (score ?: 0) / 10f * (bottom - 8))
            }
            points.zipWithNext().forEach { (from, to) -> drawLine(colors[context], from, to, strokeWidth = 3f) }
            points.forEach { drawCircle(colors[context], 3f, it) }
        }
    }
    Text(stringResource(R.string.graph_zero), style = MaterialTheme.typography.bodySmall)
}

internal fun exerciseImage(text: String): Int? = when {
    text.startsWith("Straight-knee calf raises", ignoreCase = true) ||
        text == "Calf raises (2×12)" ||
        text.startsWith("Slow calf raises on a level floor", ignoreCase = true) -> R.drawable.exercise_calf_raise
    text.startsWith("Squat to a chair", ignoreCase = true) -> R.drawable.exercise_chair_squat
    text.startsWith("Straight leg raise", ignoreCase = true) -> R.drawable.exercise_straight_leg_raise
    text.startsWith("Side steps", ignoreCase = true) -> R.drawable.exercise_band_side_steps
    text.contains("clamshell", ignoreCase = true) -> R.drawable.exercise_clamshell
    text.contains("подъёмы на носки с прямыми коленями", ignoreCase = true) ||
        text == "подъёмы на носки (2×12)" ||
        text.contains("медленные подъёмы на носки на ровном полу", ignoreCase = true) -> R.drawable.exercise_calf_raise
    text.contains("bird dog", ignoreCase = true) -> R.drawable.exercise_bird_dog
    text.contains("присед до стула", ignoreCase = true) -> R.drawable.exercise_chair_squat
    text.contains("подъём прямой ноги", ignoreCase = true) -> R.drawable.exercise_straight_leg_raise
    text.contains("боковые шаги", ignoreCase = true) -> R.drawable.exercise_band_side_steps
    text.contains("short foot", ignoreCase = true) -> R.drawable.exercise_short_foot
    else -> null
}

