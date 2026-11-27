package com.example.soft_run.ui.theme

import androidx.compose.ui.graphics.Color

val Forest = Color(0xFF0B5545)
val Accent = Color(0xFF32876C)
val DeepForest = Color(0xFF073F34)
val Sage = Color(0xFFE7F2EA)
val WarmIvory = Color(0xFFF7F6F1)
val Copper = Color(0xFF92502D)
val Peach = Color(0xFFFFDBBC)

// Shared by body-map selections and the cycle mode badges.
val PainSelection = Color(0xFFF0ACA8)
val PreventionSelection = Color(0xFFF4C69F)

data class CyclePalette(
    val cycleSurface: Color,
    val onCycleSurface: Color,
    val exerciseSurface: Color,
    val onExerciseSurface: Color
)

val LocalCyclePalette = androidx.compose.runtime.staticCompositionLocalOf {
    CyclePalette(WarmIvory, Color(0xFF102D32), Color(0xFFE7F2EA), Color(0xFF073F34))
}
