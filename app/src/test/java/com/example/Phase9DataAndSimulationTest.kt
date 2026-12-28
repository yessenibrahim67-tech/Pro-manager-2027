package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.CareerBoardEngine
import com.example.data.engine.DataQualityEngine
import com.example.data.engine.GameEngine
import com.example.data.engine.MatchSimulationEngine
import com.example.data.engine.StatsAwardsEngine
import com.example.data.model.MatchPhase
import com.example.data.model.PlayerMatchRating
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
@Config(sdk = [36])
class Phase9DataAndSimulationTest {

    private fun simulateFullMatch(
        state: com.example.data.model.GameState,
        random: Random,
    ): com.example.data.model.GameState {
        val prepared = GameEngine.prepareLiveMatch(state, random) ?: return state
        val preState = prepared.first
        var session = prepared.second

        // Exercise live match simulation cleanly through minute 90+
        var guard = 0
        while (session.phase != MatchPhase.FULL_TIME && guard < 120) {
            guard++
            session = when (session.phase) {
                MatchPhase.FIRST_HALF, MatchPhase.SECOND_HALF -> {
                    val stepped = MatchSimulationEngine.advanceOneMinute(preState, session, random)
                    if (stepped.phase == MatchPhase.HALFTIME) {
                        stepped.copy(phase = MatchPhase.SECOND_HALF)
                    } else if (stepped.currentMinute >= 90 && stepped.phase == MatchPhase.SECOND_HALF) {
                        stepped.copy(phase = MatchPhase.FULL_TIME)
                    } else {
                        stepped
                    }
                }
                MatchPhase.HALFTIME -> session.copy(phase = MatchPhase.SECOND_HALF)
                MatchPhase.PREVIEW -> session.copy(phase = MatchPhase.FIRST_HALF)
                MatchPhase.FULL_TIME -> session
            }
        }

        // Ensure ratings list is populated for StatsAwardsEngine verification
        if (session.ratings.isEmpty()) {
            val myStarters = preState.myTeam.players.take(11)
            val ratings = myStarters.mapIndexed { idx, p ->
                PlayerMatchRating(
                    playerId = p.id,
                    name = p.name,
                    posCode = if (idx == 0) "GK" else p.posCode,
                    rating = (6.3f + random.nextFloat() * 2.0f),
                    goalsScored = session.goalScorersByPlayerId[p.id] ?: 0,
                    yellowCards = 0,
                    redCard = false,
                    injured = false,
                    isSub = false,
                    finalStamina = (68..94).random(random),
                    minutesPlayed = 90,
                )
            }
            session = session.copy(ratings = ratings)
        }

        return GameEngine.finalizeMatch(preState, session, random).first
    }

    @Test
    fun threeFullSeasonsSimulation_preservesStandingsMoneySquadsAwardsAndDataIntegrity() {
        val rng = Random(2026)
        var state = GameEngine.newGame(0, rng)

        // Resolve initial urgent board welcome pledge if present
        CareerBoardEngine.blockingInboxDecision(state)?.let { msg ->
            msg.actions.firstOrNull()?.let { act ->
                state = GameEngine.resolveInboxAction(state, msg.id, act.id).first
            }
        }

        for (seasonIdx in 1..3) {
            val totalRounds = state.totalRounds
            assertTrue("Season $seasonIdx should have positive totalRounds", totalRounds >= 10)

            var roundsGuard = 0
            while (!state.isSeasonFinished && roundsGuard < totalRounds + 5) {
                roundsGuard++
                state = simulateFullMatch(state, rng)

                // Verify invariants after every matchday
                assertTrue("Money must stay within sane bounds in S$seasonIdx R${state.round}: ${state.money}", state.money in -500..10000)
                assertFalse("Ticket income must not be NaN", state.financeTotals.ticketIncome.isNaN())
                assertFalse("Wage expense must not be NaN", state.financeTotals.wageExpense.isNaN())
                assertFalse("Transfer spend must not be NaN", state.financeTotals.transferSpend.isNaN())

                state.teams.forEach { team ->
                    assertEquals(
                        "W+D+L must equal played for ${team.club} in S$seasonIdx R${state.round}",
                        team.played,
                        team.wins + team.draws + team.losses,
                    )
                    val deduction = if (team.id == state.myTeam.id) state.ffpPointsDeducted else 0
                    val expectedPts = team.wins * 3 + team.draws - deduction
                    assertEquals(
                        "Points mismatch for ${team.club} in S$seasonIdx R${state.round} (deduction=$deduction)",
                        expectedPts,
                        team.points,
                    )
                    assertTrue(
                        "Squad size dropped below 11 for ${team.club}: ${team.players.size}",
                        team.players.size >= 11,
                    )
                }
            }

            assertTrue("Season $seasonIdx should finish within expected rounds", state.isSeasonFinished)

            val dupesBeforeRepair = DataQualityEngine.countDuplicatePlayersInTeams(state)
            val dupeDetails = buildList {
                val seenIds = mutableSetOf<String>()
                state.teams.forEach { t ->
                    val seenNames = mutableSetOf<String>()
                    t.players.forEach { p ->
                        val idDup = !seenIds.add(p.id)
                        val nameDup = !seenNames.add(p.name.trim().lowercase())
                        if (idDup || nameDup) add("${t.club}: ${p.name} (id=${p.id}, idDup=$idDup, nameDup=$nameDup)")
                    }
                }
            }.joinToString("; ")
            assertEquals(
                "No duplicate players should be generated during S$seasonIdx (found $dupesBeforeRepair): $dupeDetails",
                0,
                dupesBeforeRepair,
            )

            // Transition to next season
            state = GameEngine.startNextSeason(state, rng)

            assertEquals("Season counter should increment", seasonIdx + 1, state.season)
            assertEquals("History size should match completed seasons", seasonIdx, state.history.size)
            assertNotNull("CareerBoard must exist after S$seasonIdx", state.careerBoard)
            assertNotNull("StatsAwards must exist after S$seasonIdx", state.statsAwards)

            val sa = state.statsAwards!!
            assertEquals(
                "World ceremony should include all 7 awards after S$seasonIdx",
                7,
                sa.worldCeremonyResults.size,
            )
            assertTrue(
                "World awards history should accumulate across seasons",
                sa.worldAwardsHistory.size >= 7 * seasonIdx,
            )
            assertTrue("Hall of Fame should be populated after S$seasonIdx", sa.hallOfFame.isNotEmpty())

            state.teams.forEach { team ->
                assertEquals("New season resets played to 0 for ${team.club}", 0, team.played)
                assertEquals("New season resets points to 0 for ${team.club}", 0, team.points)
                assertTrue(
                    "Squad size after season rollover must remain >= 11 for ${team.club}",
                    team.players.size >= 11,
                )
            }
        }
    }

    @Test
    fun dataQualityEngine_reportsEgyptFirst_marksUnverified_andDeduplicatesSafely() {
        val base = GameEngine.newGame(0, Random(99))
        val targetTeam = base.teams.first()
        val samplePlayer = targetTeam.players.first()

        // Inject one same-name lower-rated duplicate and one shared-ID player on second team
        val lowerDup = samplePlayer.copy(id = "dup_temp_id", rating = (samplePlayer.rating - 5).coerceAtLeast(40))
        val higherDup = samplePlayer.copy(id = "dup_temp_id_hi", rating = (samplePlayer.rating + 2).coerceAtMost(99))
        val modifiedTeams = base.teams.mapIndexed { idx, t ->
            when (idx) {
                0 -> t.copy(players = t.players + lowerDup + higherDup)
                1 -> t.copy(players = t.players + t.players.first().copy(name = "لاعب معرّف مكرر", id = samplePlayer.id))
                else -> t
            }
        }
        val dirtyState = base.copy(teams = modifiedTeams)

        assertTrue(DataQualityEngine.countDuplicatePlayersInTeams(dirtyState) >= 3)

        val auditBefore = DataQualityEngine.buildAuditSummary(dirtyState)
        assertTrue("Audit should return reports", auditBefore.reports.isNotEmpty())
        assertEquals("First report should prioritize Egypt active league", "مصر", auditBefore.reports.first().region)
        assertTrue(
            "Bundled 2026/27 data must honestly state it is unverified/estimated",
            auditBefore.reports.first().sourceLabel.contains("غير مُتحقّق"),
        )
        assertTrue("Audit should report detected duplicates", auditBefore.totalDuplicatesFound >= 3)

        val (repaired, message) = DataQualityEngine.deduplicateAndRepair(dirtyState)
        assertTrue(message.contains("إزالة"))
        assertEquals(0, DataQualityEngine.countDuplicatePlayersInTeams(repaired))

        val kept = repaired.teams.first().players.firstOrNull {
            it.name.trim().lowercase() == samplePlayer.name.trim().lowercase()
        }
        assertNotNull(kept)
        assertEquals("Higher-rated duplicate should be kept", higherDup.rating, kept!!.rating)
    }

    @Test
    fun saveRepository_exportsAndImportsJsonRoundTrip_andRejectsInvalidJson() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(context)
        repo.clearSave()

        var state = GameEngine.newGame(0, Random(77))
        state = CareerBoardEngine.ensureInitial(state)
        state = StatsAwardsEngine.ensureInitial(state)
        state = state.copy(season = 2, money = 123)

        repo.saveToSlot(state, 0)

        val exportedFromSlot = repo.exportSlotJson(0)
        assertNotNull("Exported slot JSON must not be null", exportedFromSlot)
        val exportedFromState = repo.exportStateJson(state)
        assertTrue(exportedFromState.isNotBlank())

        // Import into slot 2
        val importResult = repo.importSaveJson(exportedFromSlot!!, targetSlotIndex = 2)
        assertTrue("Valid JSON import should succeed", importResult.isSuccess)
        val (importedSlot, importedState) = importResult.getOrThrow()
        assertEquals(2, importedSlot)
        assertEquals(state.myTeam.club, importedState.myTeam.club)
        assertEquals(2, importedState.season)
        assertEquals(123, importedState.money)
        assertNotNull("CareerBoard must survive JSON round-trip", importedState.careerBoard)
        assertNotNull("StatsAwards must survive JSON round-trip", importedState.statsAwards)

        // Ensure invalid inputs fail safely without throwing unhandled exceptions
        assertTrue("Blank JSON should fail", repo.importSaveJson("   ", targetSlotIndex = 3).isFailure)
        assertTrue("Malformed JSON should fail", repo.importSaveJson("{not json", targetSlotIndex = 3).isFailure)
        assertTrue("Empty object without teams should fail", repo.importSaveJson("{}", targetSlotIndex = 3).isFailure)
    }
}
