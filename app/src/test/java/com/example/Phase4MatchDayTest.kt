package com.example

import com.example.data.engine.GameEngine
import com.example.data.engine.MatchAtmosphereEngine
import com.example.data.engine.MatchSimulationEngine
import com.example.data.model.ActiveHighlight
import com.example.data.model.HighlightFrame
import com.example.data.model.HighlightStepKind
import com.example.data.model.MatchEventKind
import com.example.data.model.MatchPhase
import com.example.data.model.MatchWeather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Phase4MatchDayTest {

    private fun simulateFullMatch(seed: Long, forceWeakVsStrong: Boolean = false): com.example.data.model.LiveMatchSession {
        val random = Random(seed)
        val state0 = GameEngine.newGame(0, random)
        val prepared = GameEngine.prepareLiveMatch(state0, random)!!
        var session = prepared.second

        if (forceWeakVsStrong) {
            // Boost home team significantly and weaken away team slightly to check upset distribution
            session = session.copy(
                liveHomePlayers = session.liveHomePlayers.map { it.copy(baseRating = (it.baseRating + 8).coerceAtMost(92)) },
                liveAwayPlayers = session.liveAwayPlayers.map { it.copy(baseRating = (it.baseRating - 8).coerceAtLeast(52)) },
            )
        }

        session = session.copy(phase = MatchPhase.FIRST_HALF, currentMinute = 1, isPaused = false)
        var guard = 0
        while (session.phase != MatchPhase.FULL_TIME && guard < 500) {
            guard++
            session = if (session.phase == MatchPhase.HALFTIME) {
                MatchSimulationEngine.applyHalftimeTalk(prepared.first, session, talkIndex = 2, random = random)
            } else {
                val stepped = MatchSimulationEngine.advanceOneMinute(prepared.first, session, random)
                // Always clear forced pause so the simulation completes full 90 minutes
                stepped.copy(isPaused = false, forcedPauseReason = null)
            }
        }
        return session
    }

    @Test
    fun realism_500_simulated_matches_have_realistic_goals_cards_injuries_and_upsets() {
        val totalMatches = 500
        var totalGoals = 0
        var totalYellows = 0
        var totalReds = 0
        var totalInjuries = 0
        var totalVarChecks = 0
        var totalVarOverturned = 0
        var totalPenalties = 0
        var totalOffsides = 0
        var totalFreeKicks = 0
        var totalThrowIns = 0
        var weakUpsets = 0
        var bigGapMatches = 0

        for (i in 1..totalMatches) {
            val isGapTest = i <= 150
            val session = simulateFullMatch(seed = 4000L + i, forceWeakVsStrong = isGapTest)
            assertEquals("Match $i should finish at FULL_TIME", MatchPhase.FULL_TIME, session.phase)

            val matchGoals = session.homeGoals + session.awayGoals
            val yellows = session.stats.homeYellows + session.stats.awayYellows
            val reds = session.stats.homeReds + session.stats.awayReds
            val injuries = (session.liveHomePlayers + session.liveAwayPlayers).count { it.injured }

            totalGoals += matchGoals
            totalYellows += yellows
            totalReds += reds
            totalInjuries += injuries
            totalVarChecks += session.analytics.varChecks
            totalVarOverturned += session.analytics.varOverturned
            totalPenalties += session.analytics.penaltiesHome + session.analytics.penaltiesAway
            totalOffsides += session.analytics.offsidesHome + session.analytics.offsidesAway
            totalFreeKicks += session.analytics.freeKicksHome + session.analytics.freeKicksAway
            totalThrowIns += session.analytics.throwInsHome + session.analytics.throwInsAway

            if (isGapTest) {
                bigGapMatches++
                if (session.awayGoals > session.homeGoals) weakUpsets++
            }
        }

        val avgGoals = totalGoals.toDouble() / totalMatches
        val avgYellows = totalYellows.toDouble() / totalMatches
        val avgReds = totalReds.toDouble() / totalMatches
        val avgInjuries = totalInjuries.toDouble() / totalMatches
        val upsetRate = weakUpsets.toDouble() / bigGapMatches

        println(
            "PHASE4_500_STATS: matches=$totalMatches avgGoals=${"%.2f".format(avgGoals)} " +
                "avgYellows=${"%.2f".format(avgYellows)} avgReds=${"%.3f".format(avgReds)} " +
                "avgInjuries=${"%.3f".format(avgInjuries)} upsetRateBigGap=${"%.3f".format(upsetRate)} " +
                "varChecks=$totalVarChecks varOverturned=$totalVarOverturned penalties=$totalPenalties " +
                "offsides=$totalOffsides freeKicks=$totalFreeKicks throwIns=$totalThrowIns"
        )

        assertTrue("Expected realistic avg goals (1.8..4.0), got $avgGoals", avgGoals in 1.8..4.0)
        assertTrue("Expected realistic avg yellow cards (1.8..6.0), got $avgYellows", avgYellows in 1.8..6.0)
        assertTrue("Expected realistic avg red cards (0.04..0.50), got $avgReds", avgReds in 0.04..0.50)
        assertTrue("Expected realistic avg injuries (0.02..0.60), got $avgInjuries", avgInjuries in 0.02..0.60)
        assertTrue("Expected stronger team to win majority & weaker team still capable of rare upset (0.01..0.35), got $upsetRate", upsetRate in 0.01..0.35)
        assertTrue("VAR checks should trigger across 500 matches", totalVarChecks > 0)
        assertTrue("Penalties should trigger across 500 matches", totalPenalties > 0)
        assertTrue("Offsides should trigger across 500 matches", totalOffsides > 0)
    }

    @Test
    fun pre_match_atmosphere_press_and_team_talk_work() {
        val state = GameEngine.newGame(0, Random(77))
        val (_, session) = GameEngine.prepareLiveMatch(state, Random(77))!!

        assertTrue(session.atmosphere.homePredictedLineup.size == 11)
        assertTrue(session.atmosphere.awayPredictedLineup.size == 11)
        assertTrue(session.atmosphere.opponentReport.isNotBlank())
        assertTrue(session.atmosphere.attendance in 1..session.atmosphere.capacity)
        assertTrue(session.preMatchPressQuestions.size >= 2)

        val talked = MatchAtmosphereEngine.applyPreMatchTeamTalk(session, talkIndex = 0)
        assertEquals("الفوز ولا غيره", talked.preMatchTalkApplied)
        assertTrue(talked.preMatchTalkAttackMult > 1.0)
        assertTrue(talked.myTeamMoraleLive >= session.myTeamMoraleLive)
    }

    @Test
    fun replay_does_not_double_commit_score_or_stats() {
        val state = GameEngine.newGame(0, Random(19))
        val (_, base) = GameEngine.prepareLiveMatch(state, Random(19))!!
        val scorer = base.liveHomePlayers.first()
        val goalHl = ActiveHighlight(
            id = "hl_test",
            minute = 12,
            attackingSide = 0,
            primaryPlayerId = scorer.playerId,
            primaryPlayerName = scorer.name,
            frames = listOf(
                HighlightFrame(HighlightStepKind.SHOT, 0.85f, 0.5f, 0.8f, 0.5f, attackingSide = 0, lineText = "تسديدة"),
                HighlightFrame(HighlightStepKind.GOAL_NET, 0.99f, 0.5f, 0.8f, 0.5f, attackingSide = 0, lineText = "هدف", triggerNetRipple = true),
            ),
            outcomeKind = MatchEventKind.GOAL,
            outcomeCommentary = "هدف",
            causesGoal = true,
            causesShot = true,
            causesShotOnTarget = true,
        )

        var session = base.copy(phase = MatchPhase.FIRST_HALF, activeHighlight = goalHl, currentMinute = 12)
        // Advance through original highlight -> commits 1 goal
        session = MatchSimulationEngine.advanceHighlightStep(session)
        session = MatchSimulationEngine.advanceHighlightStep(session)
        assertEquals(1, session.homeGoals)
        assertNotNull(session.lastReplayHighlight)

        // Start replay and run to end -> MUST stay 1 goal!
        var replaySession = session.copy(
            activeHighlight = session.lastReplayHighlight!!.copy(currentFrameIndex = 0, committed = true),
            isReplaying = true,
        )
        replaySession = MatchSimulationEngine.advanceHighlightStep(replaySession)
        replaySession = MatchSimulationEngine.advanceHighlightStep(replaySession)
        assertEquals(1, replaySession.homeGoals)
        assertEquals(1, replaySession.stats.homeShots)
        assertFalse(replaySession.isReplaying)
    }

    @Test
    fun heat_map_pass_map_and_post_match_analysis_are_populated() {
        val state = GameEngine.newGame(0, Random(101))
        val (_, started) = GameEngine.prepareLiveMatch(state, Random(101))!!
        var session = started.copy(phase = MatchPhase.FIRST_HALF, currentMinute = 1)
        var guard = 0
        while (session.phase != MatchPhase.FULL_TIME && guard < 500) {
            guard++
            session = if (session.phase == MatchPhase.HALFTIME) {
                MatchSimulationEngine.applyHalftimeTalk(state, session, 2, Random(101 + guard))
            } else {
                MatchSimulationEngine.advanceOneMinute(state, session, Random(101 + guard))
                    .copy(isPaused = false, forcedPauseReason = null)
            }
        }
        val (_, finalized) = GameEngine.finalizeMatch(state, session, Random(999))
        assertTrue(finalized.analytics.homeHeatGrid.sum() > 0)
        assertTrue(finalized.analytics.awayHeatGrid.sum() > 0)
        assertTrue(finalized.analytics.passLinks.isNotEmpty())
        assertTrue(finalized.postMatchAnalysis.isNotEmpty())
        assertTrue(finalized.fanReactionText.isNotBlank())
        assertTrue(finalized.atmosphere.weather in MatchWeather.entries)
    }

    @Test
    fun tempo_width_and_time_wasting_affect_tactical_multipliers() {
        val state = GameEngine.newGame(0, Random(55))
        val (_, base) = GameEngine.prepareLiveMatch(state, Random(55))!!

        val slowWaste = base.copy(liveTempoIndex = 0, liveWidthIndex = 0, liveTimeWasting = true)
        val fastWide = base.copy(liveTempoIndex = 3, liveWidthIndex = 2, liveTimeWasting = false)

        val (slowAtt, slowDef) = MatchSimulationEngine.computeLiveTacticFactors(slowWaste)
        val (fastAtt, fastDef) = MatchSimulationEngine.computeLiveTacticFactors(fastWide)

        assertTrue("Fast wide tempo should have higher attack factor than slow time-wasting", fastAtt > slowAtt)
        assertTrue("Time-wasting slow setup should concede lower defensive factor than ultra-fast", slowDef < fastDef)
    }
}
