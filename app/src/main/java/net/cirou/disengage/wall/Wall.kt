package net.cirou.disengage.wall

import androidx.compose.runtime.Composable
import net.cirou.disengage.core.AppState

/**
 * Prova da superare prima di aprire una sessione.
 * Per aggiungere un nuovo tipo di muro basta implementare questa interfaccia.
 */
interface Wall {
    @Composable
    fun Content(state: AppState, onPassed: () -> Unit)
}
