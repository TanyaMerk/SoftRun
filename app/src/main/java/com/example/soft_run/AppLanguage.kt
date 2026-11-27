package com.example.soft_run

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import com.example.soft_run.ui.theme.WarmIvory
import java.util.Locale

internal fun languageContext(context: Context): Context {
    val language = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
        .getString("language", "ru") ?: "ru"
    val configuration = Configuration(context.resources.configuration)
    configuration.setLocales(LocaleList(Locale.forLanguageTag(language)))
    return context.createConfigurationContext(configuration)
}

@Composable
internal fun LanguageSwitcher() {
    val context = LocalContext.current
    val selected = LocalConfiguration.current.locales[0].language
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        listOf("ru" to "Русский", "en" to "English").forEachIndexed { index, (language, label) ->
            SegmentedButton(
                selected = selected == language,
                onClick = {
                    if (selected != language) {
                        context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
                            .edit().putString("language", language).apply()
                        (context as? MainActivity)?.recreate()
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(index, 2),
                colors = SegmentedButtonDefaults.colors(
                    inactiveContainerColor = WarmIvory,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text(label) }
        }
    }
}
