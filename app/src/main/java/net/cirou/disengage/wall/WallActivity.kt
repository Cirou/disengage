package net.cirou.disengage.wall

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.cirou.disengage.R
import net.cirou.disengage.core.AppState
import net.cirou.disengage.core.Engine
import net.cirou.disengage.core.MINUTE_MS
import net.cirou.disengage.data.Store
import net.cirou.disengage.ui.DisengageTheme

/** Copre un'app del contenitore finché non si apre una sessione. */
class WallActivity : ComponentActivity() {
    private val store by lazy { Store.get(this) }
    private var target by mutableStateOf("")
    private val wall: Wall = WaitWall

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        target = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        setContent {
            DisengageTheme {
                val state by store.state.collectAsStateWithLifecycle()
                BackHandler { leave() }
                WallScreen(state, remember(target) { label(target) }, wall, onLeave = ::leave, onStart = ::open)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        target = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Il muro non viene ricreato: le icone delle barre vanno riadattate al tema chiaro o scuro.
        enableEdgeToEdge()
    }

    override fun onResume() {
        super.onResume()
        // Una sessione aperta altrove rende inutile il muro.
        if (store.refresh().session != null) finishAndRemoveTask()
    }

    private fun open(minutes: Int) {
        if (store.startSession(minutes).session == null) return
        packageManager.getLaunchIntentForPackage(target)?.let(::startActivity)
        finishAndRemoveTask()
    }

    private fun leave() {
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finishAndRemoveTask()
    }

    private fun label(pkg: String): String = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    companion object {
        private const val EXTRA_PACKAGE = "package"

        fun show(context: Context, pkg: String) = context.startActivity(
            Intent(context, WallActivity::class.java)
                .putExtra(EXTRA_PACKAGE, pkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
        )
    }
}

@Composable
private fun WallScreen(state: AppState, app: String, wall: Wall, onLeave: () -> Unit, onStart: (Int) -> Unit) {
    val options = Engine.sessionOptions(state)
    var passed by remember { mutableStateOf(false) }
    // Chi esce dopo aver superato il muro deve ripassarci.
    LifecycleStartEffect(Unit) { onStopOrDispose { passed = false } }

    // Movable: passando da verticale a orizzontale la prova cambia posto ma non riparte.
    val challenge = remember(wall) {
        movableContentOf { current: AppState -> wall.Content(current) { passed = true } }
    }
    val heading = @Composable {
        if (options.isEmpty()) {
            Title(stringResource(R.string.wall_empty_title))
            Body(stringResource(R.string.wall_empty_body))
        } else {
            Title(stringResource(R.string.wall_title, app))
            Body(stringResource(R.string.wall_session_number, state.sessionsToday + 1))
        }
    }
    val action = @Composable {
        if (passed) SessionChoice(state, options, onStart) else challenge(state)
    }
    val leave = @Composable {
        Button(onClick = onLeave, Modifier.fillMaxWidth().heightIn(min = 72.dp)) {
            Text(
                stringResource(if (options.isEmpty()) R.string.wall_go_home else R.string.wall_leave),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Surface(Modifier.fillMaxSize()) {
        val screen = Modifier.safeDrawingPadding().padding(24.dp)
        if (landscape && options.isNotEmpty()) {
            Row(screen, horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Centered(Modifier.weight(1f)) { heading() }
                    leave()
                }
                Centered(Modifier.weight(1f).fillMaxHeight()) { action() }
            }
        } else {
            Column(screen, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Centered(Modifier.weight(1f)) {
                    heading()
                    if (options.isNotEmpty()) action()
                }
                leave()
            }
        }
    }
}

@Composable
private fun Centered(modifier: Modifier, content: @Composable () -> Unit) = Column(
    modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically),
) { content() }

@Composable
private fun SessionChoice(state: AppState, options: List<Int>, onStart: (Int) -> Unit) {
    Text(stringResource(R.string.wall_choose), style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { minutes ->
            OutlinedButton(onClick = { onStart(minutes) }, Modifier.heightIn(min = 56.dp)) {
                Text(stringResource(R.string.wall_minutes, minutes), maxLines = 1)
            }
        }
    }
    Body(stringResource(R.string.wall_left, (state.budgetLeftMs / MINUTE_MS).toInt()))
}

@Composable
private fun Title(text: String) =
    Text(text, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)

@Composable
private fun Body(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyLarge,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
)
