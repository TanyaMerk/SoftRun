package com.example.soft_run.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun style(size: Int, height: Int, weight: FontWeight = FontWeight.Normal,
                  spacing: Float = 0f) = TextStyle(
    fontFamily = FontFamily.SansSerif, fontWeight = weight,
    fontSize = size.sp, lineHeight = height.sp, letterSpacing = spacing.sp
)

val Typography = Typography(
    displayMedium = style(32, 38, FontWeight.Bold, -1f),
    displaySmall = style(36, 42, FontWeight.Bold, -1f),
    headlineLarge = style(32, 38, FontWeight.Bold, -.8f),
    headlineMedium = style(28, 34, FontWeight.Bold, -.6f),
    headlineSmall = style(25, 32, FontWeight.SemiBold, -.4f),
    titleLarge = style(20, 28, FontWeight.SemiBold, -.3f),
    titleMedium = style(16, 24, FontWeight.SemiBold, -.2f),
    titleSmall = style(15, 22, FontWeight.SemiBold),
    bodyLarge = style(16, 24),
    bodyMedium = style(14, 22),
    bodySmall = style(13, 20),
    labelLarge = style(15, 21, FontWeight.SemiBold),
    labelMedium = style(13, 18, FontWeight.Medium),
    labelSmall = style(11, 16, FontWeight.Medium)
)
