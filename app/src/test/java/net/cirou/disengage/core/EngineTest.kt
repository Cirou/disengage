package net.cirou.disengage.core

import net.cirou.disengage.data.StateCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest {
    private val t0 = Moment(wallMs = 1_000_000_000, elapsedMs = 500_000, bootCount = 3, day = 100)
    private val base = AppState(setupDone = true, rules = Rules(setOf("ig", "tt"), 40), day = 100)

    private fun Moment.plusMin(m: Long) = copy(wallMs = wallMs + m * MINUTE_MS, elapsedMs = elapsedMs + m * MINUTE_MS)

    @Test fun blocksContainerAppsOnlyWithoutSession() {
        assertTrue(Engine.isBlocked(base, "ig"))
        assertFalse(Engine.isBlocked(base, "maps"))
        val s = Engine.startSession(base, 10, t0)
        assertFalse(Engine.isBlocked(s, "ig"))
        assertFalse(Engine.isBlocked(s, "tt"))
    }

    @Test fun nothingIsBlockedBeforeSetup() {
        assertFalse(Engine.isBlocked(base.copy(setupDone = false), "ig"))
    }

    @Test fun sessionExpires() {
        val s = Engine.startSession(base, 10, t0)
        assertNotNull(Engine.refresh(s, t0.plusMin(9)).session)
        val after = Engine.refresh(s, t0.plusMin(10))
        assertNull(after.session)
        assertEquals(30 * MINUTE_MS, after.budgetLeftMs)
    }

    @Test fun changingTheClockDoesNotExtendASession() {
        val s = Engine.startSession(base, 10, t0)
        val later = t0.plusMin(10).copy(wallMs = t0.wallMs - 60 * MINUTE_MS)
        assertNull(Engine.refresh(s, later).session)
    }

    @Test fun rebootFallsBackToWallClock() {
        val s = Engine.startSession(base, 10, t0)
        val rebooted = t0.plusMin(4).copy(elapsedMs = 1_000, bootCount = 4)
        assertEquals(6 * MINUTE_MS, Engine.sessionLeftMs(s, rebooted))
        assertEquals(0, Engine.sessionLeftMs(s, rebooted.copy(wallMs = t0.wallMs - 1)))
    }

    @Test fun endingEarlyRefundsUnusedTime() {
        val s = Engine.endSession(Engine.startSession(base, 15, t0), t0.plusMin(5))
        assertNull(s.session)
        assertEquals(35 * MINUTE_MS, s.budgetLeftMs)
        assertEquals(1, s.sessionsToday)
    }

    @Test fun timeStopsWhilePaused() {
        val started = Engine.startSession(base, 10, t0)
        val paused = Engine.setInUse(started, false, t0.plusMin(1))
        assertEquals(9 * MINUTE_MS, Engine.sessionLeftMs(paused, t0.plusMin(4)))
        assertEquals(2 * MINUTE_MS, Engine.pauseLeftMs(paused, t0.plusMin(4)))
        val resumed = Engine.setInUse(paused, true, t0.plusMin(4))
        assertEquals(7 * MINUTE_MS, Engine.sessionLeftMs(resumed, t0.plusMin(6)))
        assertNull(Engine.refresh(resumed, t0.plusMin(13)).session)
    }

    @Test fun longPauseClosesTheSessionAndRefunds() {
        val paused = Engine.setInUse(Engine.startSession(base, 10, t0), false, t0.plusMin(1))
        assertNotNull(Engine.refresh(paused, t0.plusMin(5)).session)
        val closed = Engine.setInUse(paused, true, t0.plusMin(6))
        assertNull(closed.session)
        assertTrue(Engine.isBlocked(closed, "ig"))
        assertEquals(39 * MINUTE_MS, closed.budgetLeftMs)
    }

    @Test fun repeatedUpdatesDoNotRestartThePause() {
        val paused = Engine.setInUse(Engine.startSession(base, 10, t0), false, t0.plusMin(1))
        assertEquals(paused, Engine.setInUse(paused, false, t0.plusMin(3)))
    }

    @Test fun pauseAcrossMidnightDoesNotRefundTheNewDay() {
        val paused = Engine.setInUse(Engine.startSession(base, 10, t0), false, t0.plusMin(1))
        val nextDay = Engine.refresh(paused, t0.plusMin(10).copy(day = 101))
        assertNull(nextDay.session)
        assertEquals(40 * MINUTE_MS, nextDay.budgetLeftMs)
    }

    @Test fun readsSessionsSavedBeforePauseExisted() {
        val old = """{"setupDone":true,"rules":{"blocked":["ig"],"budgetMinutes":40},"day":100,"usedMs":600000,
            "sessionsToday":1,"session":{"startWallMs":1000000000,"startElapsedMs":500000,"bootCount":3,"day":100,
            "durationMs":600000}}"""
        assertEquals(8 * MINUTE_MS, Engine.sessionLeftMs(StateCodec.decode(old), t0.plusMin(2)))
        assertEquals("chi aggiorna deve dare il consenso", false, StateCodec.decode(old).consent)
    }

    @Test fun optionsFollowRemainingBudget() {
        fun left(min: Int) = Engine.sessionOptions(base.copy(usedMs = (40 - min) * MINUTE_MS))
        assertEquals(listOf(5, 10, 15), left(40))
        assertEquals(listOf(5, 10, 15), left(15))
        assertEquals(listOf(5, 7), left(7))
        assertEquals(listOf(3), left(3))
        assertEquals(emptyList<Int>(), left(0))
    }

    @Test fun cannotStartBeyondBudgetOrTwice() {
        val broke = base.copy(usedMs = 40 * MINUTE_MS)
        assertNull(Engine.startSession(broke, 5, t0).session)
        val s = Engine.startSession(base, 5, t0)
        assertEquals(s, Engine.startSession(s, 10, t0))
    }

    @Test fun waitGrowsAndIsCapped() {
        val waits = (0..7).map { Engine.waitSeconds(base.copy(sessionsToday = it)) }
        assertEquals(listOf(10, 30, 60, 120, 240, 300, 300, 300), waits)
    }

    @Test fun newDayResetsBudgetAndWait() {
        val s = base.copy(usedMs = 40 * MINUTE_MS, sessionsToday = 4)
        val next = Engine.refresh(s, t0.copy(day = 101))
        assertEquals(40 * MINUTE_MS, next.budgetLeftMs)
        assertEquals(0, next.sessionsToday)
    }

    @Test fun movingDateBackKeepsUsedBudget() {
        val s = base.copy(usedMs = 30 * MINUTE_MS)
        val back = Engine.refresh(s, t0.copy(day = 90))
        assertEquals(90L, back.day)
        assertEquals(10 * MINUTE_MS, back.budgetLeftMs)
    }

    @Test fun stricterRulesApplyNow() {
        val target = Rules(setOf("ig", "tt", "yt"), 20)
        val s = Engine.changeRules(base, target, t0)
        assertEquals(target, s.rules)
        assertNull(s.pending)
    }

    @Test fun looserRulesWaitUntilTomorrow() {
        val target = Rules(setOf("ig"), 60)
        val s = Engine.changeRules(base, target, t0)
        assertEquals(base.rules, s.rules)
        assertEquals(target, s.targetRules)
        assertEquals(base.rules, Engine.refresh(s, t0.plusMin(60)).rules)
        val tomorrow = Engine.refresh(s, t0.copy(day = 101))
        assertEquals(target, tomorrow.rules)
        assertNull(tomorrow.pending)
    }

    @Test fun mixedChangeIsSplit() {
        val s = Engine.changeRules(base, Rules(setOf("ig", "yt"), 20), t0)
        assertEquals(Rules(setOf("ig", "tt", "yt"), 20), s.rules)
        assertEquals(Rules(setOf("ig", "yt"), 20), s.targetRules)
    }

    @Test fun undoingALooserChangeCancelsIt() {
        val loosened = Engine.changeRules(base, Rules(base.rules.blocked, 90), t0)
        assertNull(Engine.changeRules(loosened, base.rules, t0).pending)
    }

    @Test fun codecRoundTrip() {
        val s = Engine.changeRules(Engine.startSession(base, 10, t0), Rules(setOf("ig"), 60), t0)
        assertEquals(s, StateCodec.decode(StateCodec.encode(s)))
        assertEquals(AppState(), StateCodec.decode(StateCodec.encode(AppState())))
        assertEquals(true, StateCodec.decode(StateCodec.encode(s.copy(consent = true))).consent)
    }
}
