package com.example.soft_run

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.soft_run.ui.theme.Accent
import com.example.soft_run.ui.theme.WarmIvory

@Composable
internal fun HomeOverview(activeCount: Int, completedCount: Int) {
    LanguageSwitcher()
    Surface(color = WarmIvory, contentColor = com.example.soft_run.ui.theme.DeepForest,
        shape = RoundedCornerShape(50)) {
        Text(stringResource(R.string.design_home_title), Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            style = MaterialTheme.typography.headlineMedium)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OverviewMetric(activeCount, R.string.design_active_count, Modifier.weight(1f))
        OverviewMetric(completedCount, R.string.design_completed_count, Modifier.weight(1f))
    }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Accent,
            contentColor = androidx.compose.ui.graphics.Color.White)) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = WarmIvory,
                contentColor = com.example.soft_run.ui.theme.DeepForest, shape = RoundedCornerShape(50)) {
                Text(stringResource(R.string.design_coming_soon), Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium)
            }
            Text(stringResource(R.string.design_program_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.design_program_description), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.design_program_access), style = MaterialTheme.typography.labelLarge)
        }
    }
    Text(stringResource(R.string.design_cycle_intro), style = MaterialTheme.typography.bodyMedium,
        color = WarmIvory)
}

@Composable
private fun OverviewMetric(value: Int, label: Int, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = WarmIvory,
        contentColor = com.example.soft_run.ui.theme.DeepForest)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall,
                color = com.example.soft_run.ui.theme.DeepForest)
            Text(stringResource(label), style = MaterialTheme.typography.bodySmall,
                color = com.example.soft_run.ui.theme.DeepForest)
        }
    }
}
