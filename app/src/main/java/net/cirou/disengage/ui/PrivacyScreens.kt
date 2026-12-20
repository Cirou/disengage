package net.cirou.disengage.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.cirou.disengage.R

/**
 * Spiega l'uso dell'accessibilità e chiede il consenso, come richiesto da Google Play.
 * Uscire in qualsiasi modo diverso da "Accetto" equivale a un rifiuto.
 */
@Composable
fun ConsentScreen(onAccept: () -> Unit, onDecline: () -> Unit, onPrivacy: () -> Unit) {
    BackHandler(onBack = onDecline)
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.consent_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.consent_intro), style = MaterialTheme.typography.bodyLarge)
            Sections(stringArrayResource(R.array.consent_sections))
            TextButton(onClick = onPrivacy) { Text(stringResource(R.string.privacy_title)) }
        }
        Button(onClick = onAccept, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.consent_accept))
        }
        OutlinedButton(onClick = onDecline, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.consent_decline))
        }
    }
}

@Composable
fun PrivacyScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.privacy_title), style = MaterialTheme.typography.headlineSmall)
            Sections(stringArrayResource(R.array.privacy_sections))
        }
        Button(onClick = onClose, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.close))
        }
    }
}

/** Titoli e testi alternati. */
@Composable
private fun Sections(items: Array<String>) = items.toList().chunked(2).forEach { (title, body) ->
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
