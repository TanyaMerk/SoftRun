package com.example.soft_run

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

@Composable
internal fun BrandHeader(onAccent: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Light)) { append("SOFT") }
            withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append("RUN") }
        }, style = MaterialTheme.typography.displayMedium, fontStyle = FontStyle.Italic,
            color = if (onAccent) com.example.soft_run.ui.theme.WarmIvory else MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.design_header_caption), style = MaterialTheme.typography.bodyMedium,
            color = if (onAccent) com.example.soft_run.ui.theme.WarmIvory else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
