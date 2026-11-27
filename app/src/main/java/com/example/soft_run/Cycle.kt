package com.example.soft_run

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

enum class CycleMode { PAIN, PREVENTION }
enum class BodySide { LEFT, RIGHT }

const val MAX_SELECTED_ZONES = 4

data class SelectedZone(val zoneId: Int, val side: BodySide)

data class DailyCheck(
    val date: LocalDate,
    val completed: Boolean = false,
    val during: Map<String, Int> = emptyMap(),
    val evening: Map<String, Int> = emptyMap(),
    val morning: Map<String, Int> = emptyMap(),
    val quality: Int? = null,
    val after: Map<String, Int> = emptyMap()
) {
    init {
        require((during.values + evening.values + morning.values + after.values).all { it in 1..10 })
        require(quality == null || quality in 1..10)
    }
}

data class ZoneProgress(val key: String, val initial: Int?, val latest: Int?, val filledDays: Int) {
    val difference: Int? get() = if (initial != null && latest != null) latest - initial else null
}

data class ProgressArtifact(
    val generatedAt: Instant,
    val completedDays: Int,
    val zones: List<ZoneProgress>
)

data class TrainingCycle(
    val id: String = UUID.randomUUID().toString(),
    val mode: CycleMode,
    val zones: List<SelectedZone>,
    val startedAt: Instant,
    val timeZone: String,
    val baseline: Map<String, Int> = emptyMap(),
    val checks: List<DailyCheck> = emptyList(),
    val closedAt: Instant? = null,
    val artifact: ProgressArtifact? = null
) {
    init {
        require(zones.size in 1..MAX_SELECTED_ZONES && zones.distinct().size == zones.size)
        require(zones.all { it.zoneId in 1..BODY_ZONE_COUNT })
        require(baseline.values.all { it in 1..10 })
        require(mode != CycleMode.PREVENTION || baseline.isEmpty())
        require(mode != CycleMode.PAIN || baseline.keys == zones.map { it.key }.toSet())
    }

    val endsAt: Instant get() = startedAt.plusSeconds(21L * 24 * 60 * 60)
    fun dateAt(now: Instant): LocalDate = now.atZone(ZoneId.of(timeZone)).toLocalDate()
    fun isActive(now: Instant): Boolean = closedAt == null && now < endsAt

    // Two strength/SBU sessions in each seven-day block, relative to the cycle start.
    fun isStrengthDay(date: LocalDate): Boolean {
        val first = dateAt(startedAt)
        val day = java.time.temporal.ChronoUnit.DAYS.between(first, date)
        return day >= 0 && day % 7 in listOf(0L, 3L)
    }

    fun canEditCheck(date: LocalDate, now: Instant): Boolean =
        isActive(now) && date == dateAt(now) && date >= dateAt(startedAt)

    fun record(check: DailyCheck, now: Instant): TrainingCycle {
        require(isActive(now))
        val keys = zones.map { it.key }.toSet()
        require(check.date >= dateAt(startedAt))
        require((check.during.keys + check.evening.keys + check.morning.keys + check.after.keys).all { it in keys })
        require(mode != CycleMode.PREVENTION ||
            (check.during.isEmpty() && check.after.isEmpty() && check.evening.isEmpty() && check.morning.isEmpty()))
        val existing = checks.find { it.date == check.date } ?: DailyCheck(check.date)
        require(canEditCheck(check.date, now))
        require(check.evening == existing.evening && check.morning == existing.morning)
        val updated = check
        return copy(checks = (checks.filterNot { it.date == updated.date } + updated).sortedBy { it.date })
    }

    fun progress(now: Instant): ProgressArtifact = ProgressArtifact(
        generatedAt = now,
        completedDays = checks.count { it.completed },
        zones = if (mode == CycleMode.PREVENTION) emptyList() else zones.map { zone ->
            val values = checks.sortedBy { it.date }.mapNotNull { it.during[zone.key] }
            ZoneProgress(zone.key, baseline[zone.key], values.lastOrNull() ?: baseline[zone.key], values.size)
        }
    )

    fun close(now: Instant): TrainingCycle {
        if (closedAt != null) return this
        require(now >= startedAt)
        return copy(closedAt = minOf(now, endsAt), artifact = progress(now))
    }

    fun closeIfExpired(now: Instant): TrainingCycle = if (closedAt == null && now >= endsAt) close(now) else this
}

val SelectedZone.key: String get() = "$zoneId:${side.name}"

