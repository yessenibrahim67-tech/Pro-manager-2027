package com.example

import com.example.data.engine.GameEngine
import com.example.data.engine.MatchSimulationEngine
import com.example.data.model.ActiveHighlight
import com.example.data.model.HighlightFrame
import com.example.data.model.HighlightStepKind
import com.example.data.model.IndividualTalkType
import com.example.data.model.MatchEventKind
import com.example.data.model.MatchPhase
import com.example.data.model.TouchlineShoutType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MatchSimulationEngineTest {

    @Test
    fun `score does not change until ball reaches goal net frame`() {
        val state = GameEngine.newGame(0, Random(42))
        val (_, baseSession) = GameEngine.prepareLiveMatch(state, Random(42))!!
        val attacker = baseSession.myLivePlayers.first { it.isOnPitch && it.group == "هجوم" }

        val hl = ActiveHighlight(
            id = "test_hl",
            minute = 22,
            attackingSide = baseSession.mySideIndex,
            primaryPlayerId = attacker.playerId,
            primaryPlayerName = attacker.name,
            frames = listOf(
                HighlightFrame(HighlightStepKind.BUILD_UP, 0.5f, 0.5f, 0.5f, 0.5f, attackingSide = baseSession.mySideIndex, lineText = "build"),
                HighlightFrame(HighlightStepKind.SHOT, 0.85f, 0.5f, 0.8f, 0.5f, attackingSide = baseSession.mySideIndex, lineText = "shot"),
                HighlightFrame(HighlightStepKind.GOAL_NET, 0.99f, 0.5f, 0.8f, 0.5f, attackingSide = baseSession.mySideIndex, lineText = "goal", triggerNetRipple = true),
            ),
            xg = 0.42,
            outcomeKind = MatchEventKind.GOAL,
            outcomeCommentary = "GOAL!",
            causesGoal = true,
            causesShot = true,
            causesShotOnTarget = true,
        )

        var session = baseSession.copy(phase = MatchPhase.FIRST_HALF, currentMinute = 22, activeHighlight = hl)
        // Step from BUILD_UP -> SHOT: score MUST still be 0-0
        session = MatchSimulationEngine.advanceHighlightStep(session, Random(1))
        assertEquals(0, session.myGoalsNow)
        assertEquals(0, session.stats.homeShots + session.stats.awayShots)

        // Step from SHOT -> GOAL_NET: ball enters net, score MUST now become 1-0!
        session = MatchSimulationEngine.advanceHighlightStep(session, Random(1))
        assertEquals(1, session.myGoalsNow)
        assertEquals(1, session.stats.homeShots + session.stats.awayShots)
    }

    @Test
    fun `substitution rules enforce 5 subs in 3 windows and halftime is free`() {
        var state = GameEngine.newGame(0, Random(7))
        var (_, session) = GameEngine.prepareLiveMatch(state, Random(7))!!
        session = session.copy(phase = MatchPhase.HALFTIME, currentMinute = 45)

        // Halftime sub is FREE (does not consume a window)
        val htOut = session.myLivePlayers.first { it.isOnPitch && it.group != "حارس" }
        val htIn = session.myLivePlayers.first { !it.isOnPitch && it.subbedOutAt < 0 }
        val (s1, sess1) = MatchSimulationEngine.executeLiveSubstitution(state, session, htOut.playerId, htIn.playerId)
        state = s1; session = sess1
        assertEquals(1, session.subsUsed)
        assertEquals(0, session.subWindowsUsed)

        // Second half: double sub in ONE pause window counts as 1 window, 2 subs
        session = session.copy(phase = MatchPhase.SECOND_HALF, currentMinute = 60, isPaused = true, windowOpenThisPause = false)
        val out2 = session.myLivePlayers.first { it.isOnPitch && it.group != "حارس" }
        val in2 = session.myLivePlayers.first { !it.isOnPitch && it.subbedOutAt < 0 }
        val (s2, sess2) = MatchSimulationEngine.executeLiveSubstitution(state, session, out2.playerId, in2.playerId)
        state = s2; session = sess2
        val out3 = session.myLivePlayers.first { it.isOnPitch && it.group != "حارس" }
        val in3 = session.myLivePlayers.first { !it.isOnPitch && it.subbedOutAt < 0 }
        val (s3, sess3) = MatchSimulationEngine.executeLiveSubstitution(state, session, out3.playerId, in3.playerId)
        state = s3; session = sess3
        assertEquals(3, session.subsUsed)
        assertEquals(1, session.subWindowsUsed)
        assertTrue(session.windowOpenThisPause)

        // Resume & pause for window 2 and window 3
        session = session.copy(windowOpenThisPause = false, currentMinute = 70)
        val out4 = session.myLivePlayers.first { it.isOnPitch && it.group != "حارس" }
        val in4 = session.myLivePlayers.first { !it.isOnPitch && it.subbedOutAt < 0 }
        session = MatchSimulationEngine.executeLiveSubstitution(state, session, out4.playerId, in4.playerId).second
        assertEquals(4, session.subsUsed)
        assertEquals(2, session.subWindowsUsed)

        session = session.copy(windowOpenThisPause = false, currentMinute = 80)
        val out5 = session.myLivePlayers.first { it.isOnPitch && it.group != "حارس" }
        val in5 = session.myLivePlayers.first { !it.isOnPitch && it.subbedOutAt < 0 }
        session = MatchSimulationEngine.executeLiveSubstitution(state, session, out5.playerId, in5.playerId).second
        assertEquals(5, session.subsUsed)
        assertEquals(3, session.subWindowsUsed)
        assertFalse(session.canOpenSubWindow)
    }

    @Test
    fun `tactics shouts talks and red cards genuinely affect simulation`() {
        val state = GameEngine.newGame(0, Random(99))
        val (_, base) = GameEngine.prepareLiveMatch(state, Random(99))!!
        val running = base.copy(phase = MatchPhase.FIRST_HALF, currentMinute = 15)

        val defPoss = MatchSimulationEngine.computeLiveHomePossessionChance(
            running.copy(liveMentalityIndex = 0, livePressingIndex = 4)
        )
        val attPoss = MatchSimulationEngine.computeLiveHomePossessionChance(
            running.copy(liveMentalityIndex = 4, livePressingIndex = 3)
        )
        assertTrue("Attacking high press should shift possession", attPoss != defPoss)

        val shouted = MatchSimulationEngine.applyTouchlineShout(running, TouchlineShoutType.ENCOURAGE)
        assertTrue(shouted.lastShoutSummary != null)
        assertTrue(shouted.feed.isNotEmpty())

        val targetPlayer = shouted.myLivePlayers.first { it.isOnPitch && !it.redCard }
        val talked = MatchSimulationEngine.applyIndividualTalk(shouted, targetPlayer.playerId, IndividualTalkType.PRAISE)
        val afterP = talked.myLivePlayers.first { it.playerId == targetPlayer.playerId }
        assertNotEquals("", afterP.lastReactionText)

        val fullStr = MatchSimulationEngine.computeEffectiveSideStrength(running.myLivePlayers, "", 60, true)
        val reducedPlayers = running.myLivePlayers.mapIndexed { i, p -> if (i == 5) p.copy(redCard = true, isOnPitch = false) else p }
        val redStr = MatchSimulationEngine.computeEffectiveSideStrength(reducedPlayers, "", 60, true)
        assertTrue("Red card must lower effective strength ($redStr < $fullStr)", redStr < fullStr)
    }
}
