package net.cirou.disengage.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import net.cirou.disengage.R
import net.cirou.disengage.core.AppState
import net.cirou.disengage.core.Rules
import net.cirou.disengage.data.AppInfo
import net.cirou.disengage.data.Apps
import kotlin.math.roundToInt

private val SetSaver = listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() })

/** Scelta di app e minuti. Con [onCancel] nullo è la configurazione iniziale. */
@Composable
fun RulesScreen(state: AppState, onSave: (Rules) -> Unit, onCancel: (() -> Unit)?) {
    val context = LocalContext.current
    val apps by produceState(emptyList<AppInfo>()) { value = Apps.installed(context) }
    var selected by rememberSaveable(stateSaver = SetSaver) { mutableStateOf(state.targetRules.blocked) }
    var budget by rememberSaveable { mutableIntStateOf(state.targetRules.budgetMinutes) }
    val setup = onCancel == null
    val (suggested, other) = apps.partition { it.suggested }

    val row: @Composable (AppInfo) -> Unit = { app ->
        val leaving = !setup && app.pkg in state.rules.blocked && app.pkg !in selected
        AppRow(
            app = app,
            checked = app.pkg in selected,
            note = if (leaving) stringResource(R.string.rules_removed_tomorrow) else null,
            onChange = { on -> selected = if (on) selected + app.pkg else selected - app.pkg },
        )
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        LazyColumn(Modifier.weight(1f).padding(horizontal = 20.dp)) {
            item {
                Column(Modifier.padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(if (setup) R.string.setup_title else R.string.rules_title),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Muted(stringResource(if (setup) R.string.setup_intro else R.string.rules_note))
                    Text(
                        stringResource(R.string.rules_budget, budget),
                        Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Slider(
                        value = budget.toFloat(),
                        onValueChange = { budget = (it / 5).roundToInt() * 5 },
                        valueRange = 5f..120f,
                        steps = 22,
                    )
                    if (!setup && budget > state.rules.budgetMinutes) {
                        Muted(stringResource(R.string.rules_budget_until_tomorrow, state.rules.budgetMinutes))
                    }
                }
            }
            section(R.string.rules_suggested, suggested, row)
            section(R.string.rules_other, other, row)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onCancel != null) TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
            Button(onClick = { onSave(Rules(selected, budget)) }, enabled = !setup || selected.isNotEmpty()) {
                Text(stringResource(if (setup) R.string.setup_done else R.string.save))
            }
        }
    }
}

private fun LazyListScope.section(@StringRes title: Int, apps: List<AppInfo>, row: @Composable (AppInfo) -> Unit) {
    if (apps.isEmpty()) return
    item(key = title) {
        Text(
            stringResource(title),
            Modifier.padding(top = 12.dp, bottom = 4.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    items(apps, key = { it.pkg }) { row(it) }
}

@Composable
private fun AppRow(app: AppInfo, checked: Boolean, note: String?, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Image(app.icon, null, Modifier.size(40.dp))
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.bodyLarge)
            if (note != null) Muted(note)
        }
        Checkbox(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun Muted(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)
