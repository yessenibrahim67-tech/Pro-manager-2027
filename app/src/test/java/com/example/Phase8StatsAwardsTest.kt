package com.example

import com.example.data.engine.GameEngine
import com.example.data.engine.StatsAwardsEngine
import com.example.data.model.PlayerMatchRating
import com.example.data.model.StatsMetric
import com.example.data.model.WorldAwardCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Phase8StatsAwardsTest {

    private fun sampleSession(state: com.example.data.model.GameState, goalsForFirst: Int = 2) =
        GameEngine.prepareLiveMatch(state, Random(42))!!.second.let { s ->
            val ratings = state.myTeam.players.take(11).mapIndexed { idx, p ->
                PlayerMatchRating(
                    playerId = p.id,
                    name = p.name,
                    posCode = if (idx == 0) "GK" else p.posCode,
                    rating = if (idx == 10) 8.4f else 7.2f,
                    goalsScored = if (idx == 10) goalsForFirst else 0,
                    yellowCards = if (idx == 4) 1 else 0,
                    redCard = false,
                    injured = false,
                    isSub = false,
                    finalStamina = 85,
                    minutesPlayed = 90,
                )
            }
            s.copy(ratings = ratings)
        }

    @Test
    fun recordMatchStats_tracksPlayerMetrics_andGeneratesMonthlyAwardsAtRound4() {
        var state = GameEngine.newGame(0, Random(11))
        for (r in 1..4) {
            val sess = sampleSession(state, goalsForFirst = 1)
            state = StatsAwardsEngine.recordMatchStats(
                state = state,
                session = sess,
                myScored = 1,
                myAgainst = if (r % 2 == 0) 0 else 1,
                roundCompleted = r,
                random = Random(100 + r),
            ).first
        }

        val sa = state.statsAwards
        assertNotNull(sa)
        assertTrue(sa!!.playerStats.any { it.isMine && it.appearances == 4 && it.minutes == 360 })
        assertTrue(sa.playerStats.any { it.isMine && it.cleanSheets >= 1 && it.posCode == "GK" })
        assertTrue("Monthly awards should be generated at round 4", sa.monthlyAwards.size >= 4)
        assertEquals(4, sa.allTimeCareerGoals)
        assertEquals(4, sa.allTimeCareerMatches)

        val topGoals = StatsAwardsEngine.leaderboard(state, StatsMetric.GOALS, onlyMine = true)
        assertTrue(topGoals.isNotEmpty())
        assertTrue(topGoals.first().goals >= 4)
    }

    @Test
    fun leagueAwards_teamOfTheSeason_andContinentalAwards_areComplete() {
        var state = GameEngine.newGame(0, Random(12))
        val sess = sampleSession(state, goalsForFirst = 3)
        state = StatsAwardsEngine.recordMatchStats(state, sess, myScored = 3, myAgainst = 0, roundCompleted = 1, random = Random(12)).first

        val (leagueAwards, tots) = StatsAwardsEngine.computeLeagueSeasonAwards(state, myPos = 1)
        assertEquals(7, leagueAwards.size)
        assertTrue("TOTS should contain up to 11 players", tots.size in 8..11)
        assertEquals("GK", tots.first().posCode)

        val contAwards = StatsAwardsEngine.computeContinentalAwards(state)
        assertEquals(3, contAwards.size)
    }

    @Test
    fun worldAwardsCeremony_coversAll7Awards_withShortlists_andHallOfFamePersists() {
        var state = GameEngine.newGame(0, Random(13))
        val sess = sampleSession(state, goalsForFirst = 2)
        state = StatsAwardsEngine.recordMatchStats(state, sess, myScored = 2, myAgainst = 0, roundCompleted = 1, random = Random(13)).first

        val ceremony = StatsAwardsEngine.runWorldAwardsCeremony(state, myPos = 1, random = Random(13))
        assertEquals(WorldAwardCategory.entries.size, ceremony.size)
        ceremony.forEach { res ->
            assertTrue("Shortlist should not be empty for ${res.category}", res.shortlist.isNotEmpty())
            assertTrue("Votes should be > 0 for winner of ${res.category}", res.shortlist.first().votesPct > 0)
        }

        val transitioned = StatsAwardsEngine.onSeasonTransition(state, myPos = 1, random = Random(13))
        val sa = transitioned.statsAwards!!
        assertEquals(7, sa.worldCeremonyResults.size)
        assertTrue(sa.worldAwardsHistory.size >= 7)
        assertTrue("Hall of Fame should record season champion and Ballon d'Or", sa.hallOfFame.size >= 2)
        assertTrue("Season stats reset for new season", sa.playerStats.isEmpty())
    }

    @Test
    fun legacySave_withNullStatsAwards_migratesSafely() {
        val legacy = GameEngine.newGame(0, Random(14)).copy(statsAwards = null)
        val migrated = StatsAwardsEngine.ensureInitial(legacy)
        assertNotNull(migrated.statsAwards)
        assertTrue(migrated.statsAwards!!.playerStats.isEmpty())
    }
}
