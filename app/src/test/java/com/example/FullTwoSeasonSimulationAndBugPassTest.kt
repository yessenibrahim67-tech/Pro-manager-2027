package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.CompetitionsEngine
import com.example.data.engine.DressingRoomEngine
import com.example.data.engine.FitnessFatigueEngine
import com.example.data.engine.GameConstants
import com.example.data.engine.GameEngine
import com.example.data.engine.MedicalCentreEngine
import com.example.data.engine.PositionSystemEngine
import com.example.data.engine.SeasonCalendarEngine
import com.example.data.engine.SquadDevelopmentEngine
import com.example.data.engine.VerifiedPositionsCatalog
import com.example.data.model.InjuryRecord
import com.example.data.model.MatchPhase
import com.example.data.model.PitchCondition
import com.example.data.model.Player
import com.example.data.model.RehabPlan
import com.example.data.storage.SaveRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class FullTwoSeasonSimulationAndBugPassTest {

    private fun baseState(seed: Long = 2026L) =
        GameEngine.newGame(clubIndex = 0, random = Random(seed))
            .let { CompetitionsEngine.ensureInitial(it) }
            .let { DressingRoomEngine.ensureInitial(it, Random(seed)) }
            .let { MedicalCentreEngine.ensureInitial(it) }
            .let { SquadDevelopmentEngine.ensureInitial(it, Random(seed)) }
            .let { SeasonCalendarEngine.ensureCalendar(it) }

    @Test
    fun verifiedPositions_mbappeAtStNoWarning_andDumfriesIsRbNotLb() {
        val wrongMbappe = Player(
            id = "mbappe",
            name = "Kylian Mbappé",
            group = "هجوم",
            posCode = "LW",
            rating = 91,
            age = 27,
            secondaryPosCodes = emptyList(),
            preferredFoot = "يمين",
        )
        val wrongDumfries = Player(
            id = "dumfries",
            name = "Denzel Dumfries",
            group = "دفاع",
            posCode = "LB",
            rating = 82,
            age = 29,
            secondaryPosCodes = emptyList(),
            preferredFoot = "شمال",
        )
        val fixedMbappe = PositionSystemEngine.migratePlayerPositions(wrongMbappe)
        assertEquals("ST", fixedMbappe.posCode)
        assertTrue(fixedMbappe.secondaryPosCodes.contains("LW"))
        assertTrue(fixedMbappe.secondaryPosCodes.contains("SS"))
        assertFalse(PositionSystemEngine.evaluatePosition(fixedMbappe, "ST").familiarity.isWarning)
        assertFalse(PositionSystemEngine.evaluatePosition(fixedMbappe, "LW").familiarity.isWarning)
        assertFalse(PositionSystemEngine.evaluatePosition(fixedMbappe, "SS").familiarity.isWarning)

        val fixedDumfries = PositionSystemEngine.migratePlayerPositions(wrongDumfries)
        assertEquals("RB", fixedDumfries.posCode)
        assertTrue(fixedDumfries.secondaryPosCodes.contains("RWB"))
        assertTrue(fixedDumfries.secondaryPosCodes.contains("RM"))
        assertEquals("يمين", fixedDumfries.preferredFoot)
        assertFalse(PositionSystemEngine.evaluatePosition(fixedDumfries, "RB").familiarity.isWarning)
        assertFalse(PositionSystemEngine.evaluatePosition(fixedDumfries, "RWB").familiarity.isWarning)
        assertFalse(PositionSystemEngine.evaluatePosition(fixedDumfries, "RM").familiarity.isWarning)
        assertTrue(PositionSystemEngine.evaluatePosition(fixedDumfries, "LB").familiarity.isWarning)

        // Ensure pitch left/right slots are not swapped
        val f433 = GameConstants.FORMATIONS[0]
        val rbSpot = f433.spots[f433.slotPosCodes.indexOf("RB")]
        val lbSpot = f433.spots[f433.slotPosCodes.indexOf("LB")]
        assertTrue("RB x (${rbSpot.x}) must be on right flank (>0.5)", rbSpot.x > 0.5f)
        assertTrue("LB x (${lbSpot.x}) must be on left flank (<0.5)", lbSpot.x < 0.5f)
        val rwSpot = f433.spots[f433.slotPosCodes.indexOf("RW")]
        val lwSpot = f433.spots[f433.slotPosCodes.indexOf("LW")]
        assertTrue("RW x (${rwSpot.x}) must be on right flank (>0.5)", rwSpot.x > 0.5f)
        assertTrue("LW x (${lwSpot.x}) must be on left flank (<0.5)", lwSpot.x < 0.5f)
    }

    @Test
    fun saveMigration_preservesManualOverride_andUpdatesUnverifiedPlayers() {
        val state = baseState(11L)
        val p0 = state.myTeam.players[0]
        val manual = state.copy(
            teams = state.teams.mapIndexed { idx, t ->
                if (idx == 0) t.copy(
                    players = t.players.mapIndexed { pIdx, p ->
                        when (pIdx) {
                            1 -> p.copy(name = "Denzel Dumfries", posCode = "LB", secondaryPosCodes = emptyList(), positionVerifiedByUser = false)
                            2 -> p.copy(name = "Kylian Mbappé", posCode = "CB", secondaryPosCodes = emptyList(), positionVerifiedByUser = true, positionReportNote = "تعديل يدوي")
                            else -> p
                        }
                    }
                ) else t
            }
        )
        val migrated = PositionSystemEngine.migrateSavePositions(manual)
        assertEquals("RB", migrated.myTeam.players[1].posCode)
        // Manual override must NOT be overwritten
        assertEquals("CB", migrated.myTeam.players[2].posCode)
        assertTrue(migrated.myTeam.players[2].positionVerifiedByUser)
        assertNotNull(VerifiedPositionsCatalog.lookup("Kylian Mbappé"))
        assertEquals(p0.id, migrated.myTeam.players[0].id)
    }

    @Test
    fun step6_injuries_noDoubleDecrement_andPreMatchMedicalReport() {
        var state = baseState(99L)
        val p = state.myTeam.players[5]
        val injRecord = InjuryRecord(
            playerId = p.id,
            playerName = p.name,
            posCode = p.posCode,
            injuryName = "شد عضلي بالخلفية",
            severity = 1,
            matchesTotal = 2,
            matchesRemaining = 2,
            rehabPlan = RehabPlan.BALANCED,
            estimatedMinMatches = 2,
            estimatedMaxMatches = 4,
            uncertaintyNote = "قد يتغير الموعد",
            causeLabel = "إجهاد عضلي",
        )
        state = state.copy(
            teams = state.teams.mapIndexed { idx, t ->
                if (idx == 0) t.copy(players = t.players.map { if (it.id == p.id) it.copy(outMatches = 2, outReason = "مصاب") else it }) else t
            },
            medicalCentre = state.medicalCentre?.copy(activeInjuries = listOf(injRecord)),
        )
        val report = MedicalCentreEngine.buildPreMatchMedicalReport(state, PitchCondition.WORN)
        assertTrue(report.any { it.playerId == p.id && it.isUnavailable })

        // Simulate 1 match: outMatches must drop 2 -> 1 (NOT 2 -> 0!)
        val prep = requireNotNull(GameEngine.prepareLiveMatch(state, Random(5)))
        var (st, sess) = prep
        sess = sess.copy(phase = MatchPhase.FULL_TIME)
        val (after1, _) = GameEngine.finalizeMatch(st, sess, Random(5))
        val pAfter1 = after1.myTeam.players.first { it.id == p.id }
        assertEquals("Injury must decrement by exactly 1 match, not double-decrement", 1, pAfter1.outMatches)
        assertEquals("مصاب", pAfter1.outReason)

        // Second match: outMatches drops 1 -> 0 and player recovers with reduced sharpness
        val prep2 = requireNotNull(GameEngine.prepareLiveMatch(after1, Random(6)))
        val (st2, sess2) = prep2
        val (after2, _) = GameEngine.finalizeMatch(st2, sess2.copy(phase = MatchPhase.FULL_TIME), Random(6))
        val pAfter2 = after2.myTeam.players.first { it.id == p.id }
        assertEquals(0, pAfter2.outMatches)
        assertEquals("", pAfter2.outReason)
        assertTrue("Recovered player should have reduced sharpness", pAfter2.matchSharpness <= 68)
    }

    @Test
    fun step7_partnershipsGrowFromMinutes_andSaveLoadRoundTripsNewFields() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val repo = SaveRepository(ctx)
        var state = baseState(33L)
        val pairIds = state.myTeam.players.take(4).map { it.id }.toSet()
        val (afterTick, _) = DressingRoomEngine.onMatchdayTick(
            state = state,
            won = true,
            draw = false,
            roundCompleted = 1,
            random = Random(33L),
            playedPlayerIds = pairIds,
        )
        assertTrue(afterTick.dressingRoom?.friendships.orEmpty().isNotEmpty())

        // Persist and reload
        val withInj = afterTick.copy(
            medicalCentre = afterTick.medicalCentre?.copy(
                activeInjuries = listOf(
                    InjuryRecord(
                        playerId = state.myTeam.players[0].id,
                        playerName = state.myTeam.players[0].name,
                        posCode = "GK",
                        injuryName = "التواء في الكاحل",
                        severity = 2,
                        matchesTotal = 3,
                        matchesRemaining = 3,
                        estimatedMinMatches = 2,
                        estimatedMaxMatches = 4,
                        uncertaintyNote = "±1 مباراة",
                        causeLabel = "احتكاك",
                    )
                )
            )
        )
        repo.saveToSlot(withInj, 2)
        val loaded = requireNotNull(repo.loadSlot(2))
        val loadedInj = requireNotNull(loaded.medicalCentre).activeInjuries.first()
        assertEquals(2, loadedInj.estimatedMinMatches)
        assertEquals(4, loadedInj.estimatedMaxMatches)
        assertEquals("±1 مباراة", loadedInj.uncertaintyNote)
        assertEquals("احتكاك", loadedInj.causeLabel)
    }

    @Test
    fun simulateTwoFullConsecutiveSeasons_checksTablesCupsBudgetsSquadsAndResets() {
        val rng = Random(202604L)
        var state = baseState(202604L)
        val initialTeamCount = state.teams.size

        for (seasonIdx in 1..2) {
            var guard = 0
            while (!state.isSeasonFinished && guard < 40) {
                guard++
                // Advance a couple days to exercise FitnessFatigueEngine recovery
                if (!state.isMatchDay && state.pendingActionInboxCount == 0) {
                    state = GameEngine.advanceDay(state, rng).first
                }
                val prep = requireNotNull(GameEngine.prepareLiveMatch(state, rng)) {
                    "Season $seasonIdx round ${state.round} failed to prepare match"
                }
                val (clean, sessStart) = prep
                var sess = sessStart.copy(phase = MatchPhase.FIRST_HALF, currentMinute = 1)
                var tickGuard = 0
                while (sess.phase != MatchPhase.FULL_TIME && tickGuard < 900) {
                    tickGuard++
                    if (sess.phase == MatchPhase.HALFTIME) {
                        sess = sess.copy(phase = MatchPhase.SECOND_HALF, currentMinute = 46, isPaused = false)
                    } else {
                        sess = GameEngine.stepMatchMinute(clean, sess, rng)
                    }
                }
                assertEquals(
                    "Match stuck in season $seasonIdx round ${state.round} min=${sess.currentMinute} stop=${sess.stoppageElapsed}/${sess.stoppageMinutes} hl=${sess.activeHighlight != null}",
                    MatchPhase.FULL_TIME,
                    sess.phase,
                )
                val (afterMatch, _) = GameEngine.finalizeMatch(clean, sess, rng)
                state = afterMatch

                // Invariant checks every round
                assertTrue("Squad must stay healthy size", state.myTeam.players.size in 11..45)
                assertTrue("Money must stay finite", state.money > -500 && state.money < 50_000)
                state.myTeam.players.forEach { p ->
                    assertTrue("outMatches cannot be negative", p.outMatches >= 0)
                    assertTrue("condition bounded", p.condition in 0..100)
                    assertTrue("fatigue bounded", p.accumulatedFatigue in 0..100)
                    assertTrue("sharpness bounded", p.matchSharpness in 0..100)
                }
            }

            assertTrue("Season $seasonIdx should complete within 40 rounds", state.isSeasonFinished)
            val standings = GameEngine.standings(state)
            assertEquals(initialTeamCount, standings.size)
            val expectedMatchesPerClub = (initialTeamCount - 1) * 2
            standings.forEach { t ->
                assertEquals("Club ${t.club} played count mismatch", expectedMatchesPerClub, t.played)
                assertEquals("Club ${t.club} W+D+L mismatch", t.played, t.wins + t.draws + t.losses)
                assertEquals("Club ${t.club} points mismatch", t.wins * 3 + t.draws, t.points)
            }
            val totalGoalsFor = standings.sumOf { it.goalsFor }
            val totalGoalsAgainst = standings.sumOf { it.goalsAgainst }
            assertEquals("League GF must equal GA", totalGoalsFor, totalGoalsAgainst)

            // Transition to next season
            val prevSeason = state.season
            state = GameEngine.startNextSeason(state, rng)
            assertEquals(prevSeason + 1, state.season)
            assertEquals(0, state.round)
            assertNotNull("Season calendar must be rebuilt for season ${state.season}", state.seasonCalendar)
            assertEquals(state.season, state.seasonCalendar?.season)
            state.myTeam.players.forEach { p ->
                assertEquals("Condition reset on season transition", 100, p.condition)
                assertEquals("Fatigue reset on season transition", 0, p.accumulatedFatigue)
                assertEquals("outMatches reset on season transition", 0, p.outMatches)
                assertEquals("yellowCards reset on season transition", 0, p.yellowCards)
            }
            assertTrue("Competitions state active", state.competitions != null)
        }
    }
}
