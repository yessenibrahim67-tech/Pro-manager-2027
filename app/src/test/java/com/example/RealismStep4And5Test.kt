package com.example

import com.example.data.engine.FitnessFatigueEngine
import com.example.data.engine.GameEngine
import com.example.data.engine.SeasonCalendarEngine
import com.example.data.model.CalendarBlockType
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
class RealismStep4And5Test {

    @Test
    fun seasonCalendar_enforcesMinTwoFullRestDaysAndContainsAllSeasonBlocks() {
        val state = SeasonCalendarEngine.ensureCalendar(GameEngine.newGame(0))
        val cal = state.seasonCalendar
        assertNotNull(cal)
        val sorted = cal!!.matches.sortedBy { it.dayOfSeason }
        assertTrue("Expected pre-season friendlies", sorted.any { it.type == CalendarBlockType.FRIENDLY })
        assertTrue("Expected league fixtures", sorted.any { it.type == CalendarBlockType.LEAGUE })
        assertTrue("Expected domestic cup fixtures", sorted.any { it.type == CalendarBlockType.DOMESTIC_CUP })
        assertTrue("Expected continental fixtures", sorted.any { it.type == CalendarBlockType.CONTINENTAL })
        assertEquals("Expected 4 international breaks", 4, cal.internationalBreaks.size)
        assertTrue("Expected winter break", !cal.winterBreakRange.isEmpty())

        for (i in 1 until sorted.size) {
            val restGap = sorted[i].dayOfSeason - sorted[i - 1].dayOfSeason - 1
            assertTrue(
                "Match ${sorted[i].id} (day ${sorted[i].dayOfSeason}) vs ${sorted[i - 1].id} (day ${sorted[i - 1].dayOfSeason}) had only $restGap rest days",
                restGap >= SeasonCalendarEngine.MIN_REST_DAYS_BETWEEN_MATCHES,
            )
            assertEquals(restGap, sorted[i].restDaysSincePrevMatch)
        }
    }

    @Test
    fun seasonCalendar_postponePreservesMinimumRestDays() {
        val state = SeasonCalendarEngine.ensureCalendar(GameEngine.newGame(0))
        val target = state.seasonCalendar!!.matches.first { it.type == CalendarBlockType.LEAGUE && !it.played }
        val (updated, _) = SeasonCalendarEngine.postponeMatch(state, target.id)
        val moved = updated.seasonCalendar!!.matches.first { it.id == target.id }
        assertTrue("Expected postponed flag", moved.postponed)
        assertTrue("Expected moved later", moved.dayOfSeason > target.dayOfSeason)

        val sorted = updated.seasonCalendar!!.matches.sortedBy { it.dayOfSeason }
        for (i in 1 until sorted.size) {
            val restGap = sorted[i].dayOfSeason - sorted[i - 1].dayOfSeason - 1
            assertTrue(restGap >= SeasonCalendarEngine.MIN_REST_DAYS_BETWEEN_MATCHES)
        }
    }

    @Test
    fun seasonCalendar_advanceDayRecoversAndStopsOnMatchDay() {
        val base = SeasonCalendarEngine.ensureCalendar(GameEngine.newGame(0))
        val cal = base.seasonCalendar!!
        val nextMatch = cal.matches.first { !it.played && it.dayOfSeason > cal.currentDayOfSeason }
        // Set starter condition lower so recovery can be observed
        val tiredTeams = base.teams.mapIndexed { idx, team ->
            if (idx != base.myClubIndex) team
            else team.copy(players = team.players.map { it.copy(condition = 72, fitness = 72, accumulatedFatigue = 30) })
        }
        var current = base.copy(
            teams = tiredTeams,
            seasonCalendar = cal.copy(currentDayOfSeason = nextMatch.dayOfSeason - 1),
        )
        val res = SeasonCalendarEngine.advanceDay(current, Random(42))
        assertTrue("Expected stop on match day", res.stoppedForMatch)
        assertEquals(nextMatch.id, res.matchEntry?.id)
        assertTrue(res.state.myTeam.players.first().condition > 72)
        assertTrue(res.state.myTeam.players.first().accumulatedFatigue < 30)
    }

    @Test
    fun fitnessFatigue_postMatchLoadSeparatesConditionFatigueAndSharpness() {
        val starter = GameEngine.newGame(0).myTeam.players.first().copy(
            age = 33, condition = 95, fitness = 95, accumulatedFatigue = 10, matchSharpness = 70,
        )
        val light = FitnessFatigueEngine.applyPostMatchLoad(starter, minutesPlayed = 90, pressingLevel = 1, isAwayTravel = false, harshWeather = false)
        val hard = FitnessFatigueEngine.applyPostMatchLoad(starter, minutesPlayed = 90, pressingLevel = 4, isAwayTravel = true, harshWeather = true)

        assertTrue(light.condition < starter.condition)
        assertTrue(hard.condition < light.condition)
        assertTrue(hard.accumulatedFatigue > light.accumulatedFatigue)
        assertTrue(hard.matchSharpness > starter.matchSharpness)

        // Late-match penalty intensifies after minute 65
        val earlyPen = FitnessFatigueEngine.lateMatchPenalty(hard, minute = 25)
        val latePen = FitnessFatigueEngine.lateMatchPenalty(hard, minute = 82)
        assertTrue(latePen.paceMultiplier < earlyPen.paceMultiplier)
        assertTrue(latePen.concentrationMultiplier < earlyPen.concentrationMultiplier)

        // Daily recovery caps condition under high accumulated fatigue
        val exhausted = starter.copy(condition = 70, fitness = 70, accumulatedFatigue = 80, personalRestDaysLeft = 2, trainingIntensity = 0)
        val afterDay = FitnessFatigueEngine.applyDailyRecovery(exhausted, isMatchDay = false, coachBonus = 1f)
        assertTrue(afterDay.condition <= 82)
        assertTrue(afterDay.accumulatedFatigue < exhausted.accumulatedFatigue)
        assertEquals(1, afterDay.personalRestDaysLeft)
    }

    @Test
    fun fitnessFatigue_adviceAndAutoRotateProtectFatiguedPlayers() {
        val base = GameEngine.newGame(0)
        val mutatedPlayers = base.myTeam.players.mapIndexed { idx, p ->
            when {
                idx == 5 -> p.copy(condition = 55, fitness = 55, accumulatedFatigue = 74)
                idx >= 11 -> p.copy(condition = 96, fitness = 96, accumulatedFatigue = 5)
                else -> p
            }
        }
        val state = base.copy(
            teams = base.teams.mapIndexed { i, t -> if (i == base.myClubIndex) t.copy(players = mutatedPlayers) else t }
        )
        val advice = FitnessFatigueEngine.sportsScienceAdvice(state)
        assertTrue(advice.any { it.playerId == mutatedPlayers[5].id && it.severity == "high" })

        val rotated = FitnessFatigueEngine.autoRotateForFatigue(state.myTeam, state.formationIndex)
        assertFalse(
            "Expected fatigued starter ${mutatedPlayers[5].name} to be rotated out or kept safe only if no positional replacement",
            rotated.players.take(11).any { it.id == mutatedPlayers[5].id && it.accumulatedFatigue >= 74 && rotated.players.drop(11).any { b -> b.posCode == it.posCode && b.condition >= 85 } },
        )
    }

    @Test
    fun saveRepository_roundTripsCalendarAndFitnessFields() {
        val base = SeasonCalendarEngine.ensureCalendar(GameEngine.newGame(0))
        val targetId = base.myTeam.players.first().id
        val (withIntensity, _) = FitnessFatigueEngine.setPlayerTrainingIntensity(base, targetId, 3)
        val (withRest, _) = FitnessFatigueEngine.givePlayerRestDays(withIntensity, targetId, 2)
        val patchedTeams = withRest.teams.mapIndexed { idx, team ->
            if (idx != withRest.myClubIndex) team
            else team.copy(players = team.players.mapIndexed { pIdx, p ->
                if (pIdx == 0) p.copy(condition = 81, accumulatedFatigue = 44, matchSharpness = 91) else p
            })
        }
        val state = withRest.copy(teams = patchedTeams)
        val repo = SaveRepository(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        repo.saveToSlot(state, 0)
        val decoded = repo.loadSlot(0)
        assertNotNull(decoded)
        assertNotNull(decoded!!.seasonCalendar)
        assertEquals(state.seasonCalendar!!.matches.size, decoded.seasonCalendar!!.matches.size)
        val p0 = decoded.myTeam.players.first()
        assertEquals(81, p0.condition)
        assertEquals(44, p0.accumulatedFatigue)
        assertEquals(91, p0.matchSharpness)
        assertEquals(0, p0.trainingIntensity) // givePlayerRestDays sets intensity=0
        assertEquals(2, p0.personalRestDaysLeft)
    }
}
