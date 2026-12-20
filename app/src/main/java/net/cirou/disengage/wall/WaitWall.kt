package net.cirou.disengage.wall

import android.content.res.Configuration
import android.os.SystemClock
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import net.cirou.disengage.R
import net.cirou.disengage.core.AppState
import net.cirou.disengage.core.Engine
import net.cirou.disengage.ui.PhraseStyle
import net.cirou.disengage.ui.clock
import kotlinx.coroutines.delay

private const val PHRASE_MS = 10_000L

/** Attesa che cresce a ogni sessione, accompagnata da frasi. Uscire dalla schermata la fa ripartire. */
object WaitWall : Wall {
    @Composable
    override fun Content(state: AppState, onPassed: () -> Unit) {
        val totalMs = Engine.waitSeconds(state) * 1000L
        val passed by rememberUpdatedState(onPassed)
        var visible by remember { mutableStateOf(false) }
        var leftMs by remember(totalMs) { mutableLongStateOf(totalMs) }

        val phrases = stringArrayResource(R.array.wall_phrases)
        val order = remember(visible) { phrases.indices.shuffled() }

        // Start e non resume: un nuovo evento dell'app sotto mette in pausa il muro per un attimo.
        LifecycleStartEffect(Unit) {
            visible = true
            onStopOrDispose { visible = false }
        }
        LaunchedEffect(visible, totalMs) {
            leftMs = totalMs
            if (!visible) return@LaunchedEffect
            val end = SystemClock.elapsedRealtime() + totalMs
            while (leftMs > 0) {
                delay(50)
                leftMs = (end - SystemClock.elapsedRealtime()).coerceAtLeast(0)
            }
            passed()
        }

        // In orizzontale l'altezza è poca: il cerchio lascia spazio alla frase.
        val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { leftMs.toFloat() / totalMs },
                    modifier = Modifier.size(if (landscape) 96.dp else 152.dp),
                    strokeWidth = 8.dp,
                )
                Text(
                    clock(leftMs),
                    style = with(MaterialTheme.typography) { if (landscape) headlineMedium else displayMedium },
                )
            }
            // All'ultimo istante l'attesa è a zero: si resta sulla frase già mostrata.
            val shown = ((totalMs - leftMs).coerceAtMost(totalMs - 1) / PHRASE_MS).toInt()
            Phrase(phrases[order[shown % order.size]])
            Text(
                stringResource(R.string.wall_waiting),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Phrase(text: String) = Surface(
    Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.tertiaryContainer,
) {
    // Altezza di tre righe, così il resto non si sposta quando cambia frase.
    val minHeight = with(LocalDensity.current) { PhraseStyle.lineHeight.toDp() * 3 }
    Crossfade(text, Modifier.padding(horizontal = 20.dp, vertical = 16.dp), label = "phrase") { phrase ->
        Box(Modifier.fillMaxWidth().heightIn(min = minHeight), contentAlignment = Alignment.Center) {
            Text(phrase, style = PhraseStyle, textAlign = TextAlign.Center)
        }
    }
}
