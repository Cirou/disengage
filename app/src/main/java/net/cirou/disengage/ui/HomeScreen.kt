package net.cirou.disengage.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.cirou.disengage.R
import net.cirou.disengage.core.AppState
import net.cirou.disengage.core.Engine
import net.cirou.disengage.core.MINUTE_MS
import net.cirou.disengage.data.AppInfo
import net.cirou.disengage.data.Apps

private const val COLUMNS = 4

@Composable
fun HomeScreen(
    state: AppState,
    sessionLeftMs: Long,
    pauseLeftMs: Long,
    serviceOn: Boolean,
    onEnableService: () -> Unit,
    onOpenApp: (String) -> Unit,
    onEndSession: () -> Unit,
    onEdit: () -> Unit,
    onPrivacy: () -> Unit,
) {
    val context = LocalContext.current
    val apps by produceState(emptyList<AppInfo>(), state.rules.blocked) {
        value = Apps.find(context, state.rules.blocked)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(COLUMNS),
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!serviceOn) item(span = { GridItemSpan(COLUMNS) }) { ServiceCard(onEnableService) }
        item(span = { GridItemSpan(COLUMNS) }) {
            Dial(state, sessionLeftMs, pauseLeftMs, serviceOn, onEndSession)
        }
        items(apps, key = { it.pkg }) { app ->
            Column(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpenApp(app.pkg) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Image(app.icon, null, Modifier.size(52.dp).alpha(if (state.session == null) 0.45f else 1f))
                Text(
                    app.label,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item(span = { GridItemSpan(COLUMNS) }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.pending != null) {
                    Text(
                        stringResource(R.string.pending_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                TextButton(onClick = onEdit) { Text(stringResource(R.string.edit_rules)) }
                TextButton(onClick = onPrivacy) { Text(stringResource(R.string.privacy_title)) }
            }
        }
    }
}

@Composable
private fun Dial(
    state: AppState,
    sessionLeftMs: Long,
    pauseLeftMs: Long,
    serviceOn: Boolean,
    onEndSession: () -> Unit,
) {
    val session = state.session
    val total = session?.durationMs ?: (state.rules.budgetMinutes * MINUTE_MS)
    val left = if (session != null) sessionLeftMs else state.budgetLeftMs

    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Con il servizio spento le app non sono sotto controllo: lo dice già la scheda in alto.
        if (session != null || serviceOn) {
            Text(
                stringResource(
                    when {
                        session == null -> R.string.session_closed
                        session.running -> R.string.session_open
                        else -> R.string.session_paused
                    },
                ),
                style = MaterialTheme.typography.titleLarge,
            )
        }
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { (left.toFloat() / total).coerceIn(0f, 1f) },
                modifier = Modifier.size(208.dp),
                strokeWidth = 10.dp,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(clock(left), style = MaterialTheme.typography.displayMedium)
                if (session == null) {
                    Text(
                        stringResource(R.string.left_today, state.rules.budgetMinutes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            stringResource(
                when {
                    session != null -> R.string.open_hint_session
                    Engine.sessionOptions(state).isEmpty() -> R.string.wall_empty_title
                    else -> R.string.open_hint
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (session != null) {
            Button(onClick = onEndSession) { Text(stringResource(R.string.session_end)) }
            Text(
                if (session.running) {
                    stringResource(R.string.session_end_hint)
                } else {
                    stringResource(R.string.session_pause_hint, clock(pauseLeftMs))
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ServiceCard(onEnable: () -> Unit) {
    Card(
        Modifier.padding(top = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.service_off_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.service_off_body), style = MaterialTheme.typography.bodyMedium)
            // Android limita l'accessibilità solo alle app installate fuori dal Play Store.
            if (!Apps.isFromPlayStore(LocalContext.current)) {
                Text(stringResource(R.string.service_off_restricted), style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = onEnable) { Text(stringResource(R.string.service_off_action)) }
        }
    }
}
