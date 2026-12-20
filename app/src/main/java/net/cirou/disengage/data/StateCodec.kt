package net.cirou.disengage.data

import net.cirou.disengage.core.AppState
import net.cirou.disengage.core.Mark
import net.cirou.disengage.core.PendingRules
import net.cirou.disengage.core.Rules
import net.cirou.disengage.core.Session
import org.json.JSONArray
import org.json.JSONObject

object StateCodec {
    fun encode(s: AppState): String = JSONObject().apply {
        put("setupDone", s.setupDone)
        put("consent", s.consent)
        put("rules", rules(s.rules))
        s.pending?.let { put("pending", JSONObject().put("rules", rules(it.rules)).put("fromDay", it.fromDay)) }
        put("day", s.day)
        put("usedMs", s.usedMs)
        put("sessionsToday", s.sessionsToday)
        s.session?.let {
            put(
                "session",
                JSONObject()
                    .put("day", it.day)
                    .put("durationMs", it.durationMs)
                    .put("spentMs", it.spentMs)
                    .put("running", it.running)
                    .put("startWallMs", it.since.wallMs)
                    .put("startElapsedMs", it.since.elapsedMs)
                    .put("bootCount", it.since.bootCount),
            )
        }
    }.toString()

    fun decode(text: String): AppState {
        val o = JSONObject(text)
        return AppState(
            setupDone = o.getBoolean("setupDone"),
            // Assente prima della 0.2.0: il consenso va chiesto.
            consent = o.optBoolean("consent", false),
            rules = rules(o.getJSONObject("rules")),
            pending = o.optJSONObject("pending")?.let {
                PendingRules(rules(it.getJSONObject("rules")), it.getLong("fromDay"))
            },
            day = o.getLong("day"),
            usedMs = o.getLong("usedMs"),
            sessionsToday = o.getInt("sessionsToday"),
            session = o.optJSONObject("session")?.let {
                Session(
                    day = it.getLong("day"),
                    durationMs = it.getLong("durationMs"),
                    // Assenti nei dati salvati dalla 0.1.0, che non aveva la pausa.
                    spentMs = it.optLong("spentMs", 0),
                    running = it.optBoolean("running", true),
                    since = Mark(it.getLong("startWallMs"), it.getLong("startElapsedMs"), it.getInt("bootCount")),
                )
            },
        )
    }

    private fun rules(r: Rules) = JSONObject()
        .put("blocked", JSONArray(r.blocked.sorted()))
        .put("budgetMinutes", r.budgetMinutes)

    private fun rules(o: JSONObject): Rules {
        val list = o.getJSONArray("blocked")
        return Rules(
            blocked = (0 until list.length()).map(list::getString).toSet(),
            budgetMinutes = o.getInt("budgetMinutes"),
        )
    }
}
