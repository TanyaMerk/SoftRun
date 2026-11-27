package com.example.soft_run

enum class PracticeFrequency { DAILY, STRENGTH_DAYS }
enum class PracticeKind { LFK, STRENGTH }

data class PracticeContent(val id: String, val prescription: String,
                           val frequency: PracticeFrequency, val kind: PracticeKind)

fun List<PracticeContent>.forSession(mode: CycleMode, strengthDay: Boolean,
                                     archived: Boolean = false): List<PracticeContent> = filter { practice ->
    if (mode == CycleMode.PAIN) practice.kind == PracticeKind.LFK
    else archived || strengthDay ||
        (practice.kind != PracticeKind.STRENGTH && practice.frequency == PracticeFrequency.DAILY)
}

fun includesDrills(mode: CycleMode, strengthDay: Boolean, archived: Boolean = false): Boolean =
    mode == CycleMode.PREVENTION && (strengthDay || archived)
