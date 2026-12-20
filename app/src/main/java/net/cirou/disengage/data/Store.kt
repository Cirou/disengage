package net.cirou.disengage.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import net.cirou.disengage.core.AppState
import net.cirou.disengage.core.Engine
import net.cirou.disengage.core.Moment
import net.cirou.disengage.core.Rules
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Unica fonte dello stato, condivisa da schermate e servizio. I dati restano sul telefono. */
class Store private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("state", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(
        prefs.getString(KEY, null)?.let { runCatching { StateCodec.decode(it) }.getOrNull() } ?: AppState(),
    )
    val state: StateFlow<AppState> = _state.asStateFlow()

    fun now() = Moment(
        wallMs = System.currentTimeMillis(),
        elapsedMs = SystemClock.elapsedRealtime(),
        bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0),
        day = LocalDate.now().toEpochDay(),
    )

    fun refresh(): AppState = update(Engine::refresh)
    fun startSession(minutes: Int) = update { s, now -> Engine.startSession(s, minutes, now) }
    fun endSession() = update(Engine::endSession)
    fun setInUse(inUse: Boolean) = update { s, now -> Engine.setInUse(s, inUse, now) }
    fun changeRules(rules: Rules) = update { s, now -> Engine.changeRules(s, rules, now) }
    fun finishSetup() = update { s, now -> Engine.refresh(s, now).copy(setupDone = true) }
    fun setConsent(given: Boolean) = update { s, _ -> s.copy(consent = given) }
    fun sessionLeftMs(): Long = Engine.sessionLeftMs(_state.value, now())
    fun pauseLeftMs(): Long = Engine.pauseLeftMs(_state.value, now())

    @Synchronized
    private fun update(change: (AppState, Moment) -> AppState): AppState {
        val next = change(_state.value, now())
        if (next != _state.value) {
            prefs.edit().putString(KEY, StateCodec.encode(next)).apply()
            _state.value = next
        }
        return next
    }

    companion object {
        private const val KEY = "state"

        @Volatile private var instance: Store? = null

        fun get(context: Context): Store = instance ?: synchronized(this) {
            instance ?: Store(context.applicationContext).also { instance = it }
        }
    }
}
