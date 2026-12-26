package com.example

import com.example.data.engine.EconomyEngine
import com.example.data.engine.GameEngine
import com.example.data.engine.LivingWorldEngine
import com.example.data.model.ClubMomentum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LivingWorldEngineTest {

    @Test
    fun legacyNullSaveMigratesSafely() {
        val base = GameEngine.newGame(0, Random(7)).copy(livingWorld = null)
        val migrated = LivingWorldEngine.ensureInitial(base, Random(11))
        val lw = migrated.livingWorld
        assertNotNull(lw)
        assertEquals(base.teams.size - 1, lw!!.managers.size)
        assertEquals(base.teams.size, lw.clubStatuses.size)
        assertTrue(lw.records.size >= 5)
        assertTrue(lw.events.isNotEmpty())
        assertTrue(lw.managers.none { it.clubId == base.myTeam.id })
    }

    @Test
    fun underperformingAiManagerGetsSackedAndReplaced() {
        val start = GameEngine.newGame(0, Random(42))
        val lw = start.livingWorld!!
        val targetMgr = lw.managers.first()

        // Make the target club sit last in the table with high pressure
        val lastTeams = start.teams.mapIndexed { idx, team ->
            if (team.id == targetMgr.clubId) {
                team.copy(points = 0, played = 10, losses = 10, goalsFor = 2, goalsAgainst = 25, reputation = 88)
            } else {
                team.copy(points = 20 + idx, played = 10, wins = 6)
            }
        }
        val stressedState = start.copy(
            teams = lastTeams,
            livingWorld = lw.copy(
                managers = lw.managers.map {
                    if (it.clubId == targetMgr.clubId) it.copy(pressure = 92) else it
                }
            ),
        )

        var current = stressedState
        var sacked = false
        for (seed in 1..25) {
            val (next, _) = LivingWorldEngine.onMatchdayTick(current, roundCompleted = 10, random = Random(seed))
            val updatedMgr = next.livingWorld!!.managers.first { it.clubId == targetMgr.clubId }
            if (updatedMgr.sackedBefore > targetMgr.sackedBefore) {
                assertNotEquals(targetMgr.name, updatedMgr.name)
                assertTrue(updatedMgr.pressure < 40)
                assertTrue(next.livingWorld!!.events.any { it.kind == "SACKING" })
                sacked = true
                break
            }
            current = next
        }
        assertTrue("Expected pressured AI manager to be sacked and replaced", sacked)
    }

    @Test
    fun takeoverChangesBudgetWithinLeagueBounds() {
        val start = GameEngine.newGame(0, Random(100))
        val profile = EconomyEngine.profileForLeague(start.leagueSlug, start.competitions?.leagueTier ?: 1)
        var current = start
        var sawTakeover = false

        for (round in 5..80) {
            val (next, _) = LivingWorldEngine.onMatchdayTick(current, roundCompleted = round, random = Random(round * 31 + 7))
            next.teams.forEach { t ->
                assertTrue(
                    "Club ${t.club} budget ${t.budgetMillions} out of safe bounds",
                    t.budgetMillions in profile.minSafeBudget.toFloat()..profile.maxHealthyBudget.toFloat()
                )
            }
            if (next.livingWorld!!.events.any { it.kind == "TAKEOVER" }) {
                sawTakeover = true
                assertTrue(next.livingWorld!!.clubStatuses.any { it.takeoverCount > 0 })
                break
            }
            current = next
        }
        assertTrue("Expected at least one AI club takeover across simulated rounds", sawTakeover)
    }

    @Test
    fun transferGoalStreakAndPointsRecordsCanBeBroken() {
        val start = GameEngine.newGame(0, Random(19))
        val lw0 = start.livingWorld!!
        val feeRec = lw0.records.first { it.id == "rec_fee" }
        val bigFee = feeRec.numericValue.toInt() + 15

        val afterTransfer = LivingWorldEngine.checkTransferRecord(
            state = start,
            playerName = "نجم قياسي",
            toClub = start.myTeam.club,
            fee = bigFee,
        )
        val newFeeRec = afterTransfer.livingWorld!!.records.first { it.id == "rec_fee" }
        assertTrue(newFeeRec.isBrokenInSave)
        assertEquals("نجم قياسي", newFeeRec.holderName)
        assertEquals(bigFee.toFloat(), newFeeRec.numericValue, 0.01f)

        // Break goals, streak & points records on matchday tick
        val boostedTeams = afterTransfer.teams.mapIndexed { idx, team ->
            if (idx == 0) {
                val boostedPlayers = team.players.mapIndexed { pIdx, p ->
                    if (pIdx == 9) p.copy(goals = 32) else p
                }
                team.copy(players = boostedPlayers, points = 99)
            } else team
        }
        val boosted = afterTransfer.copy(
            teams = boostedTeams,
            stats = afterTransfer.stats.copy(bestStreak = 14),
        )
        val (afterTick, _) = LivingWorldEngine.onMatchdayTick(boosted, roundCompleted = 12, random = Random(5))
        val recs = afterTick.livingWorld!!.records.associateBy { it.id }
        assertTrue(recs["rec_goals"]!!.isBrokenInSave)
        assertTrue(recs["rec_streak"]!!.isBrokenInSave)
        assertTrue(recs["rec_pts"]!!.isBrokenInSave)
    }

    @Test
    fun seasonTransitionUpdatesMomentumAndChampionManager() {
        val start = GameEngine.newGame(0, Random(23))
        val rankedIds = start.teams.map { it.id }
        val aiChampId = start.livingWorld!!.managers.first().clubId
        val orderedIds = listOf(aiChampId) + rankedIds.filter { it != aiChampId }
        val oldChampMgr = start.livingWorld!!.managers.first { it.clubId == aiChampId }
        val oldChampStatus = start.livingWorld!!.clubStatuses.first { it.clubId == aiChampId }
        val bottomId = orderedIds.last()
        val oldBottomStatus = start.livingWorld!!.clubStatuses.first { it.clubId == bottomId }

        val (next, news) = LivingWorldEngine.onSeasonTransition(start, orderedIds, Random(99))
        val lw = next.livingWorld!!
        val nextChampMgr = lw.managers.first { it.clubId == aiChampId }
        val nextChampStatus = lw.clubStatuses.first { it.clubId == aiChampId }
        val nextBottomStatus = lw.clubStatuses.first { it.clubId == bottomId }

        assertEquals(oldChampMgr.trophies + 1, nextChampMgr.trophies)
        assertTrue(nextChampMgr.reputation >= oldChampMgr.reputation)
        assertTrue(nextChampStatus.trendScore > oldChampStatus.trendScore)
        assertTrue(nextBottomStatus.trendScore < oldBottomStatus.trendScore)
        assertTrue(news.isNotEmpty())
        assertTrue(
            "Bottom club should decline or enter crisis over repeated poor seasons",
            run {
                var s = next
                repeat(2) {
                    s = LivingWorldEngine.onSeasonTransition(s, orderedIds, Random(it + 50)).first
                }
                val mom = s.livingWorld!!.clubStatuses.first { it.clubId == bottomId }.momentum
                mom == ClubMomentum.DECLINING || mom == ClubMomentum.CRISIS
            }
        )
    }
}
