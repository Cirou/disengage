package net.cirou.disengage.core

/** Un istante, letto da più orologi per non dipendere dall'ora di sistema. */
data class Moment(
    val wallMs: Long,
    /** Tempo dall'avvio del telefono: cambiare l'ora non lo altera. */
    val elapsedMs: Long,
    val bootCount: Int,
    /** Giorno locale, come numero progressivo. */
    val day: Long,
)

data class Rules(
    val blocked: Set<String> = emptySet(),
    val budgetMinutes: Int = 40,
)

data class PendingRules(val rules: Rules, val fromDay: Long)

/** Una sessione scorre solo mentre si usa un'app del contenitore; altrimenti è in pausa. */
data class Session(
    val day: Long,
    val durationMs: Long,
    /** Tempo consumato prima della fase attuale. */
    val spentMs: Long,
    val running: Boolean,
    /** Inizio della fase attuale, di uso o di pausa. */
    val since: Mark,
)

/** Un istante da cui misurare il tempo trascorso. */
data class Mark(val wallMs: Long, val elapsedMs: Long, val bootCount: Int) {
    constructor(now: Moment) : this(now.wallMs, now.elapsedMs, now.bootCount)

    fun elapsedAt(now: Moment): Long {
        val ms = if (now.bootCount == bootCount) now.elapsedMs - elapsedMs else now.wallMs - wallMs
        // Tempo negativo: orologio manomesso, si considera passato tutto il tempo possibile.
        return if (ms < 0) Long.MAX_VALUE / 2 else ms
    }
}

data class AppState(
    val setupDone: Boolean = false,
    /** Senza consenso il servizio di accessibilità non fa nulla, anche se è attivo. */
    val consent: Boolean = false,
    val rules: Rules = Rules(),
    val pending: PendingRules? = null,
    val day: Long = 0,
    /** Budget già impegnato oggi. La durata di una sessione viene scalata subito. */
    val usedMs: Long = 0,
    val sessionsToday: Int = 0,
    val session: Session? = null,
) {
    /** Le regole che l'utente ha chiesto, anche se non ancora tutte in vigore. */
    val targetRules: Rules get() = pending?.rules ?: rules

    val budgetLeftMs: Long get() = (rules.budgetMinutes * MINUTE_MS - usedMs).coerceAtLeast(0)
}

const val MINUTE_MS = 60_000L

/** Pausa massima: oltre, la sessione si chiude e per rientrare si ripassa dal muro. */
const val MAX_PAUSE_MS = 5 * MINUTE_MS

/** Tutte le regole dell'app, senza dipendenze da Android. */
object Engine {
    private val sessionMinutes = listOf(5, 10, 15)
    private val waitSeconds = listOf(10, 30, 60, 120, 240, 300)

    /** Porta lo stato al momento [now]: nuovo giorno, regole in attesa, sessione scaduta. */
    fun refresh(state: AppState, now: Moment): AppState {
        var s = state
        if (now.day > s.day) {
            s = s.copy(day = now.day, usedMs = 0, sessionsToday = 0)
        } else if (now.day < s.day) {
            // Data spostata indietro: si torna al giorno giusto, ma senza regalare budget.
            s = s.copy(day = now.day)
        }
        s.pending?.let { p ->
            s = when {
                now.day >= p.fromDay -> s.copy(rules = p.rules, pending = null)
                p.fromDay > now.day + 1 -> s.copy(pending = p.copy(fromDay = now.day + 1))
                else -> s
            }
        }
        val session = s.session ?: return s
        return when {
            sessionLeftMs(s, now) <= 0 -> s.copy(session = null)
            !session.running && session.since.elapsedAt(now) >= MAX_PAUSE_MS -> close(s, session, now)
            else -> s
        }
    }

    fun sessionLeftMs(state: AppState, now: Moment): Long {
        val session = state.session ?: return 0
        val current = if (session.running) session.since.elapsedAt(now) else 0
        return (session.durationMs - session.spentMs - current).coerceAtLeast(0)
    }

    /** Quanto manca alla chiusura automatica. Zero se la sessione non è in pausa. */
    fun pauseLeftMs(state: AppState, now: Moment): Long {
        val session = state.session ?: return 0
        return if (session.running) 0 else (MAX_PAUSE_MS - session.since.elapsedAt(now)).coerceAtLeast(0)
    }

    /** Fa scorrere la sessione se un'app del contenitore è in uso, altrimenti la mette in pausa. */
    fun setInUse(state: AppState, inUse: Boolean, now: Moment): AppState {
        val s = refresh(state, now)
        val session = s.session ?: return s
        if (session.running == inUse) return s
        val spent = session.spentMs + if (session.running) session.since.elapsedAt(now) else 0
        return s.copy(session = session.copy(spentMs = spent, running = inUse, since = Mark(now)))
    }

    /** Durate proponibili con il budget rimasto. Vuota se il budget è finito. */
    fun sessionOptions(state: AppState): List<Int> {
        val left = (state.budgetLeftMs / MINUTE_MS).toInt()
        val options = sessionMinutes.filter { it <= left }
        return if (left in 1 until sessionMinutes.last() && left !in options) options + left else options
    }

    /** Attesa richiesta per la prossima sessione: cresce con quelle già aperte oggi. */
    fun waitSeconds(state: AppState): Int =
        waitSeconds[state.sessionsToday.coerceIn(0, waitSeconds.lastIndex)]

    fun isBlocked(state: AppState, pkg: String): Boolean =
        state.setupDone && state.session == null && pkg in state.rules.blocked

    fun startSession(state: AppState, minutes: Int, now: Moment): AppState {
        val s = refresh(state, now)
        if (s.session != null || minutes !in sessionOptions(s)) return s
        val duration = minutes * MINUTE_MS
        return s.copy(
            usedMs = s.usedMs + duration,
            sessionsToday = s.sessionsToday + 1,
            session = Session(now.day, duration, spentMs = 0, running = true, since = Mark(now)),
        )
    }

    /** Chiude la sessione in anticipo e restituisce al budget i minuti non usati. */
    fun endSession(state: AppState, now: Moment): AppState {
        val s = refresh(state, now)
        return s.session?.let { close(s, it, now) } ?: s
    }

    private fun close(s: AppState, session: Session, now: Moment): AppState {
        val refund = if (session.day == s.day) sessionLeftMs(s, now) else 0
        return s.copy(session = null, usedMs = (s.usedMs - refund).coerceAtLeast(0))
    }

    /**
     * Applica subito la parte più severa di [target]; quella più permissiva parte da domani.
     * Durante la configurazione iniziale vale tutto subito.
     */
    fun changeRules(state: AppState, target: Rules, now: Moment): AppState {
        val s = refresh(state, now)
        if (!s.setupDone) return s.copy(rules = target, pending = null)
        val immediate = Rules(
            blocked = s.rules.blocked + target.blocked,
            budgetMinutes = minOf(s.rules.budgetMinutes, target.budgetMinutes),
        )
        val pending = if (immediate == target) null else PendingRules(target, now.day + 1)
        return s.copy(rules = immediate, pending = pending)
    }
}
