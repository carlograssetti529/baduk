package com.baduklens.app.feature.about

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.text.shownLocale

/** The software inside the app. A tap on an entry opens its licence. */
@Composable
internal fun LicenseList(licenses: List<License>, onOpen: (License) -> Unit) {
    if (licenses.isEmpty()) return
    val language = shownLocale().language
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.about_licenses), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        licenses.forEach { license ->
            Column(Modifier.fillMaxWidth().clickable { onOpen(license) }.padding(vertical = 8.dp)) {
                Text(license.name.inLanguage(language), style = MaterialTheme.typography.bodyLarge)
                Text(
                    license.usedFor.inLanguage(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The full text of one licence. */
@Composable
internal fun LicenseDialog(open: OpenLicense, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(open.license.name.inLanguage(shownLocale().language)) },
        text = {
            Text(
                open.text,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.about_close)) } },
    )
}
