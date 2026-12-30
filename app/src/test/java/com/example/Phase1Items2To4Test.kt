package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.AssistantAndPlanEngine
import com.example.data.engine.GameEngine
import com.example.data.model.CalendarBlockType
import com.example.data.model.CalendarMatchEntry
import com.example.data.model.DelegationSettings
import com.example.data.model.MatchPlanRule
import com.example.data.model.MatchPlanTrigger
import com.example.data.model.OppositionInstruction
import com.example.data.model.Player
import com.example.data.model.SeasonCalendarState
import com.example.data.storage.SaveRepository
import com.example.ui.screens.DelegationPane
import com.example.ui.screens.MatchPlansPane
import com.example.ui.screens.OppositionInstructionsPane
import com.example.ui.theme.ProManagerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h360dp-land-hdpi")
class Phase1Items2To4Test {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun delegationAutoRenewsYouthContractsPlaysFriendliesAndSkipsPress() {
        val base = GameEngine.newGame(0, Random(12))
        val youngExpiring = Player(
            id = "y_exp_1",
            name = "موهبة شابة",
            group = "وسط",
            posCode = "CM",
            rating = 68,
            age = 19,
            contractYears = 1,
        )
        val friendly = CalendarMatchEntry(
            id = "fr_1",
            dayOfSeason = base.currentDay,
            dateLabel = "اليوم ${base.currentDay}",
            type = CalendarBlockType.FRIENDLY,
            title = "مباراة ودية",
            opponent = "فريق تجريبي",
            isHome = true,
            competitionName = "ودية",
            roundNumber = 0,
            played = false,
            postponed = false,
            restDaysSincePrevMatch = 4,
        )
        val team = base.myTeam.copy(players = base.myTeam.players + youngExpiring)
        val teams = base.teams.mapIndexed { i, t -> if (i == base.myClubIndex) team else t }
        val state = base.copy(
            teams = teams,
            seasonCalendar = SeasonCalendarState(base.season, base.currentDay, listOf(friendly)),
            delegation = DelegationSettings(
                friendliesToAssistant = true,
                youthContractsToAssistant = true,
                trainingToAssistant = true,
                pressToAssistant = true,
            ),
        )

        val (updated, report) = AssistantAndPlanEngine.applyDelegation(state, state.currentDay, Random(3), manualTrigger = true)
        assertTrue("Report should be non-empty", report.isNotBlank())
        assertEquals(3, updated.myTeam.players.first { it.id == "y_exp_1" }.contractYears)
        assertTrue("Friendly should be marked played", updated.seasonCalendar!!.matches.first().played)
        assertTrue("Assistant actions count should increase", updated.delegation.actionsHandledCount >= 2)

        // Pre-match press should auto-clear when pressToAssistant is enabled
        val prepared = GameEngine.prepareLiveMatch(updated, Random(9))!!
        assertTrue(prepared.second.preMatchPressQuestions.isEmpty())
    }

    @Test
    fun oppositionInstructionsReduceThreatAndRaiseFoulBonus() {
        val instr = listOf(
            OppositionInstruction(
                targetPlayerName = "مهاجم خطير",
                targetPosCode = "ST",
                tightMarking = true,
                hardPressing = true,
                showWeakFoot = true,
            )
        )
        val mult = AssistantAndPlanEngine.oppositionXgMultiplier(instr, "مهاجم خطير")
        assertTrue("Expected noticeable xG reduction, got $mult", mult < 0.82 && mult >= 0.76)
        assertEquals(1.0, AssistantAndPlanEngine.oppositionXgMultiplier(instr, "لاعب آخر"), 0.0001)
        assertEquals(0.04, AssistantAndPlanEngine.oppositionFoulBonus(instr, "مهاجم خطير"), 0.0001)
        assertEquals(0.0, AssistantAndPlanEngine.oppositionFoulBonus(instr, "لاعب آخر"), 0.0001)
    }

    @Test
    fun matchPlansTriggerOnceForWinningLosingAndRedCard() {
        val base = GameEngine.newGame(0, Random(55)).copy(
            matchPlans = listOf(
                MatchPlanRule("p_win", MatchPlanTrigger.WINNING, enabled = true, minMinute = 65, minGoalDiff = 1, targetMentality = 0, targetPressing = 1, targetTempo = 0, enableTimeWasting = true),
                MatchPlanRule("p_lose", MatchPlanTrigger.LOSING, enabled = true, minMinute = 60, minGoalDiff = 1, targetMentality = 4, targetPressing = 3, targetTempo = 2, enableTimeWasting = false),
                MatchPlanRule("p_ten", MatchPlanTrigger.DOWN_TO_TEN, enabled = true, minMinute = 1, minGoalDiff = 0, targetMentality = 1, targetPressing = 1, targetTempo = 0, enableTimeWasting = true, targetFormationIndex = 1),
            )
        )
        val session = GameEngine.prepareLiveMatch(base, Random(55))!!.second

        // Winning at 70' -> fires once
        val winningSession = if (session.mySideIndex == 0) session.copy(homeGoals = 2, awayGoals = 0) else session.copy(homeGoals = 0, awayGoals = 2)
        val (afterWin, winEvents) = AssistantAndPlanEngine.applyMatchPlans(winningSession, 70, 0)
        assertEquals(1, winEvents.size)
        assertEquals(0, afterWin.liveMentalityIndex)
        assertTrue(afterWin.liveTimeWasting)
        assertTrue("p_win" in afterWin.triggeredPlanIds)

        // Calling again must NOT double-fire the same rule
        val (_, winEventsAgain) = AssistantAndPlanEngine.applyMatchPlans(afterWin, 72, 0)
        assertTrue(winEventsAgain.isEmpty())

        // Losing at 62' -> fires losing plan
        val losingSession = if (session.mySideIndex == 0) session.copy(homeGoals = 0, awayGoals = 1) else session.copy(homeGoals = 1, awayGoals = 0)
        val (afterLose, loseEvents) = AssistantAndPlanEngine.applyMatchPlans(losingSession, 62, 0)
        assertEquals(1, loseEvents.size)
        assertEquals(4, afterLose.liveMentalityIndex)
        assertEquals(3, afterLose.livePressingIndex)

        // Down to 10 men -> fires red card plan and switches formation
        val myPlayers = session.myLivePlayers.mapIndexed { idx, p -> if (idx == 1) p.copy(redCard = true) else p }
        val tenMenSession = if (session.mySideIndex == 0) session.copy(liveHomePlayers = myPlayers) else session.copy(liveAwayPlayers = myPlayers)
        val (afterTen, tenEvents) = AssistantAndPlanEngine.applyMatchPlans(tenMenSession, 25, 0)
        assertEquals(1, tenEvents.size)
        assertEquals(1, afterTen.liveFormationIndex)
        assertTrue(afterTen.liveTimeWasting)
    }

    @Test
    fun delegationOppositionAndMatchPlansSurviveSaveReload() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(ctx)
        val base = GameEngine.newGame(0, Random(77)).copy(
            delegation = DelegationSettings(
                friendliesToAssistant = true,
                youthContractsToAssistant = true,
                trainingToAssistant = false,
                pressToAssistant = true,
                lastAssistantReport = "تم التجديد",
                actionsHandledCount = 5,
            ),
            oppositionInstructions = listOf(
                OppositionInstruction("خصم 1", "RW", "الزمالك", tightMarking = true, hardPressing = false, showWeakFoot = true)
            ),
            matchPlans = listOf(
                MatchPlanRule("p_win", MatchPlanTrigger.WINNING, enabled = true, minMinute = 70, minGoalDiff = 1, targetMentality = 1, targetPressing = 2, targetTempo = 0, enableTimeWasting = true, targetFormationIndex = 1)
            ),
        )
        repo.saveToSlot(base, 2)
        val reloaded = repo.loadSlot(2)!!
        assertTrue(reloaded.delegation.friendliesToAssistant)
        assertTrue(reloaded.delegation.youthContractsToAssistant)
        assertFalse(reloaded.delegation.trainingToAssistant)
        assertTrue(reloaded.delegation.pressToAssistant)
        assertEquals(5, reloaded.delegation.actionsHandledCount)
        assertEquals(1, reloaded.oppositionInstructions.size)
        assertTrue(reloaded.oppositionInstructions.first().tightMarking)
        assertTrue(reloaded.oppositionInstructions.first().showWeakFoot)
        assertEquals(1, reloaded.matchPlans.size)
        assertTrue(reloaded.matchPlans.first().enabled)
        assertEquals(70, reloaded.matchPlans.first().minMinute)
    }

    @Test
    fun uiPanelsRenderAndToggleCleanlyOnLandscapePhone() {
        val state = GameEngine.newGame(0, Random(19))
        var panelMode = androidx.compose.runtime.mutableIntStateOf(0)

        composeRule.setContent {
            ProManagerTheme {
                when (panelMode.intValue) {
                    0 -> DelegationPane(state, onUpdateDelegation = {}, onRunAssistantNow = {})
                    1 -> OppositionInstructionsPane(state, onToggleInstruction = { _, _, _, _ -> }, onAutoTargetTopThree = {}, onClearAll = {})
                    else -> MatchPlansPane(state, onUpdatePlan = { _, _ -> })
                }
            }
        }

        composeRule.onNodeWithTag("delegation_header_card").assertExists()
        composeRule.onNodeWithTag("delegation_friendlies_switch").performClick()

        composeRule.runOnIdle { panelMode.intValue = 1 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("opposition_header_card").assertExists()
        composeRule.onNodeWithTag("opp_auto_top3_btn").performClick()

        composeRule.runOnIdle { panelMode.intValue = 2 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("match_plans_header_card").assertExists()
        composeRule.onNodeWithTag("match_plan_toggle_plan_winning").performClick()
    }
}
