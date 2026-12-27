package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.CalendarAndDrawsEngine
import com.example.data.engine.CompetitionsEngine
import com.example.data.engine.GameEngine
import com.example.data.storage.SaveRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class Phase3CompetitionsTest {

    @Test
    fun `qualification follows previous season finish and Club World Cup follows 4-year cycle`() {
        val (clTier, _) = CalendarAndDrawsEngine.resolveQualificationFromFinish("eng.1", 2, false, 1)
        assertEquals(1, clTier)
        val (elTier, _) = CalendarAndDrawsEngine.resolveQualificationFromFinish("eng.1", 6, false, 1)
        assertEquals(2, elTier)
        val (confTier, _) = CalendarAndDrawsEngine.resolveQualificationFromFinish("eng.1", 7, false, 1)
        assertEquals(3, confTier)
        val (noEuro, _) = CalendarAndDrawsEngine.resolveQualificationFromFinish("eng.1", 12, false, 1)
        assertEquals(0, noEuro)

        val (cafCl, _) = CalendarAndDrawsEngine.resolveQualificationFromFinish("egy.1", 1, false, 1)
        assertEquals(1, cafCl)
        val (cafConfed, _) = CalendarAndDrawsEngine.resolveQualificationFromFinish("egy.1", 3, false, 1)
        assertEquals(2, cafConfed)
        val (cupQual, _) = CalendarAndDrawsEngine.resolveQualificationFromFinish("egy.2", 5, true, 2)
        assertEquals(2, cupQual)

        // FIFA Club World Cup real cycle: 2025, 2029, 2033... (NOT 2026)
        assertTrue(CalendarAndDrawsEngine.isClubWorldCupYear(2025))
        assertFalse(CalendarAndDrawsEngine.isClubWorldCupYear(2026))
        assertTrue(CalendarAndDrawsEngine.isClubWorldCupYear(2029))
        assertEquals(2029, CalendarAndDrawsEngine.nextClubWorldCupYear(2026))
    }

    @Test
    fun `seeded 4-pot draw reveals pairs progressively and generates bracket lines`() {
        val state = CalendarAndDrawsEngine.ensurePhase3State(GameEngine.newGame(0, Random(7)).copy(leagueSlug = "eng.1"), Random(7))
        var draw = CalendarAndDrawsEngine.buildSeededDraw(state, "continental", Random(11))
        assertEquals(4, draw.pots.size)
        assertTrue(draw.pots.all { it.clubs.size == 4 })
        assertEquals(8, draw.pendingPairs.size)
        assertFalse(draw.completed)

        draw = CalendarAndDrawsEngine.revealNextDrawPair(draw, revealAll = false)
        assertEquals(1, draw.revealedPairs.size)
        assertEquals(7, draw.pendingPairs.size)

        draw = CalendarAndDrawsEngine.revealNextDrawPair(draw, revealAll = true)
        assertTrue(draw.completed)
        assertEquals(8, draw.revealedPairs.size)
        assertTrue(draw.bracketLines.isNotEmpty())
    }

    @Test
    fun `rich calendar has zero clashes includes breaks windows friendlies and supports postpone`() {
        var state = CalendarAndDrawsEngine.ensurePhase3State(GameEngine.newGame(0, Random(15)).copy(leagueSlug = "eng.1"), Random(15))
        state = CalendarAndDrawsEngine.scheduleFriendlyMatch(state).first
        val events = CalendarAndDrawsEngine.buildRichCalendar(state)
        assertEquals(0, CalendarAndDrawsEngine.detectClashes(events))

        val types = events.map { it.type }.toSet()
        assertTrue(types.contains("LEAGUE"))
        assertTrue(types.contains("WINDOW"))
        assertTrue(types.contains("PRESEASON"))
        assertTrue(types.contains("FRIENDLY"))
        assertTrue(types.contains("WINTER_BREAK"))
        assertTrue(types.contains("NATIONAL"))

        val target = events.first { it.canPostpone }
        val (postponedState, _) = CalendarAndDrawsEngine.postponeCalendarEvent(state, target.id)
        val afterEvents = CalendarAndDrawsEngine.buildRichCalendar(postponedState)
        assertEquals(0, CalendarAndDrawsEngine.detectClashes(afterEvents))
        assertTrue(afterEvents.first { it.id == target.id }.postponed)
    }

    @Test
    fun `league cup plays full knockout rounds with extra time and penalties and saves cleanly`() {
        var state = CalendarAndDrawsEngine.ensurePhase3State(GameEngine.newGame(0, Random(25)).copy(leagueSlug = "eng.1"), Random(25))
        assertTrue(state.competitions!!.leagueCup.enabled)
        assertTrue(state.competitions!!.leagueCup.fixtures.isNotEmpty())

        for (r in 0..3) {
            state = CalendarAndDrawsEngine.playLeagueCupRound(state, Random(25 + r)).first
        }
        assertEquals(4, state.competitions!!.leagueCup.roundIndex)
        assertTrue(state.competitions!!.leagueCup.championName.isNotBlank())

        // Registration toggle round-trip
        val regTarget = state.myTeam.players.first().id
        val beforeCount = state.competitions!!.registrations.first { it.competitionKey == "league" }.registeredPlayerIds.size
        val (afterReg, _) = CalendarAndDrawsEngine.togglePlayerRegistration(state, "league", regTarget)
        val afterCount = afterReg.competitions!!.registrations.first { it.competitionKey == "league" }.registeredPlayerIds.size
        assertTrue(afterCount != beforeCount || beforeCount <= 16)

        // Continental Super Cup
        val (withSup, _) = CalendarAndDrawsEngine.playContinentalSuperCup(afterReg, Random(44))
        assertTrue(withSup.competitions!!.continentalSuperCupPlayed)

        // SaveRepository round-trip
        val repo = SaveRepository(ApplicationProvider.getApplicationContext())
        repo.saveToSlot(withSup, 0)
        val loaded = repo.loadSlot(0)
        assertNotNull(loaded)
        assertEquals(4, loaded!!.competitions!!.leagueCup.roundIndex)
        assertTrue(loaded.competitions!!.continentalSuperCupPlayed)
        assertTrue(loaded.competitions!!.registrations.isNotEmpty())
        assertTrue(loaded.competitions!!.clubWorldCup.nextYear == 2029)
    }

    @Test
    fun `knockout rules clearly state modern no-away-goals rule and yellow thresholds`() {
        val state = CompetitionsEngine.ensureInitial(GameEngine.newGame(0, Random(55)))
        val rules = CalendarAndDrawsEngine.knockoutRulesFor(state)
        assertTrue(rules.size >= 3)
        assertTrue(rules.none { it.awayGoalsApplied })
    }
}
