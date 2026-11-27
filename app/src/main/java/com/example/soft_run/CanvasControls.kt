package com.example.soft_run

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.Composable
import com.example.soft_run.ui.theme.DeepForest
import com.example.soft_run.ui.theme.WarmIvory

@Composable
internal fun canvasButtonColors() = ButtonDefaults.outlinedButtonColors(
    containerColor = WarmIvory,
    contentColor = DeepForest,
    disabledContainerColor = WarmIvory,
    disabledContentColor = DeepForest.copy(alpha = 0.38f)
)

@Composable
internal fun canvasChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = WarmIvory,
    labelColor = DeepForest,
    disabledContainerColor = WarmIvory
)
