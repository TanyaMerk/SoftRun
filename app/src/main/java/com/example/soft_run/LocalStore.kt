package com.example.soft_run

import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalDate

data class ZoneContent(
    val id: Int,
    val name: String,
    val practices: List<PracticeContent>,
    val massage: String,
    val drills: List<String>,
    val restriction: String
)

fun loadCatalog(context: Context): List<ZoneContent> {
    val catalogFile = if (context.resources.configuration.locales[0].language == "en")
        "catalog_en.json" else "catalog.json"
    val root = JSONObject(context.assets.open(catalogFile).bufferedReader().use { it.readText() })
    require(root.getInt("version") == 3)
    val entries = root.getJSONArray("zones")
    return (0 until entries.length()).map { index ->
        val entry = entries.getJSONObject(index)
        ZoneContent(entry.getInt("id"), entry.getString("name"),
            entry.getJSONArray("practices").let { practices ->
                (0 until practices.length()).map { practiceIndex ->
                    val practice = practices.getJSONObject(practiceIndex)
                    PracticeContent(practice.getString("id"), practice.getString("prescription"),
                        PracticeFrequency.valueOf(practice.getString("frequency")),
                        PracticeKind.valueOf(practice.getString("kind")))
                }
            }, entry.getString("massage"),
            entry.getJSONArray("drills").strings(), entry.getString("restriction"))
    }
}

private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
private fun Map<String, Int>.json(): JSONObject = JSONObject(this)
private fun JSONObject.scores(): Map<String, Int> = keys().asSequence().associateWith { getInt(it) }

/** A single atomic replacement preserves the previous history if a write fails. */
class LocalStore(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "cycles.json"))

    fun load(): List<TrainingCycle> {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) return emptyList()
        val root = JSONObject(file.openRead().bufferedReader().use { it.readText() })
        require(root.getInt("version") == 1)
        val entries = root.getJSONArray("cycles")
        return (0 until entries.length()).map { index -> decode(entries.getJSONObject(index)) }
    }

    fun save(cycles: List<TrainingCycle>) {
        val root = JSONObject().put("version", 1)
            .put("cycles", JSONArray(cycles.map { encode(it) }))
        val stream = file.startWrite()
        try {
            stream.write(root.toString().toByteArray(Charsets.UTF_8))
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
    }

    private fun encode(cycle: TrainingCycle): JSONObject = JSONObject()
        .put("id", cycle.id).put("mode", cycle.mode.name)
        .put("startedAt", cycle.startedAt.toString()).put("timeZone", cycle.timeZone)
        .put("closedAt", cycle.closedAt?.toString()).put("baseline", cycle.baseline.json())
        .put("zones", JSONArray(cycle.zones.map { JSONObject().put("id", it.zoneId).put("side", it.side.name) }))
        .put("checks", JSONArray(cycle.checks.map { check ->
            JSONObject().put("date", check.date.toString()).put("completed", check.completed)
                .put("during", check.during.json()).put("evening", check.evening.json())
                .put("morning", check.morning.json()).put("quality", check.quality)
                .put("after", check.after.json())
        })).apply {
            cycle.artifact?.let { artifact ->
                put("artifact", JSONObject().put("generatedAt", artifact.generatedAt.toString())
                    .put("completedDays", artifact.completedDays)
                    .put("zones", JSONArray(artifact.zones.map {
                        JSONObject().put("key", it.key).put("initial", it.initial)
                            .put("latest", it.latest).put("filledDays", it.filledDays)
                    })))
            }
        }

    private fun decode(entry: JSONObject): TrainingCycle {
        val zones = entry.getJSONArray("zones")
        val checks = entry.getJSONArray("checks")
        val artifact = entry.optJSONObject("artifact")?.let { value ->
            val progressZones = value.getJSONArray("zones")
            ProgressArtifact(Instant.parse(value.getString("generatedAt")), value.getInt("completedDays"),
                (0 until progressZones.length()).map {
                    val zone = progressZones.getJSONObject(it)
                    ZoneProgress(zone.getString("key"), zone.nullableInt("initial"),
                        zone.nullableInt("latest"), zone.getInt("filledDays"))
                })
        }
        return TrainingCycle(
            id = entry.getString("id"), mode = CycleMode.valueOf(entry.getString("mode")),
            zones = (0 until zones.length()).map { index ->
                val zone = zones.getJSONObject(index)
                SelectedZone(zone.getInt("id"), BodySide.valueOf(zone.getString("side")))
            }, startedAt = Instant.parse(entry.getString("startedAt")), timeZone = entry.getString("timeZone"),
            baseline = entry.getJSONObject("baseline").scores(),
            checks = (0 until checks.length()).map { index ->
                val check = checks.getJSONObject(index)
                DailyCheck(LocalDate.parse(check.getString("date")), check.getBoolean("completed"),
                    check.getJSONObject("during").scores(), check.getJSONObject("evening").scores(),
                    check.getJSONObject("morning").scores(), check.nullableInt("quality"),
                    check.optJSONObject("after")?.scores() ?: emptyMap())
            }, closedAt = entry.optString("closedAt").takeIf { it.isNotEmpty() }?.let(Instant::parse),
            artifact = artifact
        )
    }
}

private fun JSONObject.nullableInt(key: String): Int? = if (isNull(key) || !has(key)) null else getInt(key)
