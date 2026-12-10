package com.baduklens.app.feature.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.data.AppSettings
import com.baduklens.app.ui.text.Formats
import com.baduklens.core.model.RuleSet

/** Settings of the game: the rule set and the komi (White's compensation for playing second). */
@Composable
internal fun RuleSettings(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    SettingsGroup(stringResource(R.string.settings_rules)) {
        ChoiceChips(
            choices = RuleSet.entries,
            selected = settings.rules,
            label = { rules -> stringResource(ruleName(rules)) },
            // Each rule set has its usual komi; choosing the rules sets it.
            onChoose = { rules -> onChange { it.copy(rules = rules, komi = rules.defaultKomi) } },
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingLabel(stringResource(R.string.settings_komi), stringResource(R.string.settings_komi_help), Modifier.weight(1f))
            FilledTonalIconButton(onClick = { onChange { it.withKomi(it.komi - KOMI_STEP) } }) {
                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.settings_komi_less))
            }
            Text(Formats.number(settings.komi), Modifier.width(56.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            FilledTonalIconButton(onClick = { onChange { it.withKomi(it.komi + KOMI_STEP) } }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.settings_komi_more))
            }
        }
    }
}

private const val KOMI_STEP = 0.5

private fun AppSettings.withKomi(komi: Double) = copy(komi = komi.coerceIn(AppSettings.MIN_KOMI, AppSettings.MAX_KOMI))

private fun ruleName(rules: RuleSet): Int = when (rules) {
    RuleSet.KOREAN -> R.string.rules_korean
    RuleSet.JAPANESE -> R.string.rules_japanese
    RuleSet.CHINESE -> R.string.rules_chinese
    RuleSet.AGA -> R.string.rules_aga
    RuleSet.NEW_ZEALAND -> R.string.rules_new_zealand
    RuleSet.TROMP_TAYLOR -> R.string.rules_tromp_taylor
}
