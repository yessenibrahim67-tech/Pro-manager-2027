package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.ClubVisionAndStaffEngine
import com.example.data.engine.GameEngine
import com.example.data.engine.HolidayModeEngine
import com.example.data.engine.LoanAndRegistrationEngine
import com.example.data.model.HolidayConfig
import com.example.data.model.HolidayPreset
import com.example.data.model.LoanCoachRecommendation
import com.example.data.model.LoanedPlayer
import com.example.data.model.Player
import com.example.data.model.SquadEligibilityGroup
import com.example.data.model.StaffRecommendationAction
import com.example.data.model.WorkPermitStatus
import com.example.data.storage.SaveRepository
import com.example.ui.screens.HolidayModeDialog
import com.example.ui.screens.club.ClubVisionPane
import com.example.ui.screens.club.StaffMeetingsPane
import com.example.ui.theme.ProManagerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h360dp-land-hdpi")
class Phase1Items5To9Test {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun clubVisionEvaluatesPillarsAffectsTrustAndBlocksDuplicateSeasonReview() {
        val base = GameEngine.newGame(0, Random(7)).copy(trust = 60)
        val evaluated = ClubVisionAndStaffEngine.evaluateVision(base)
        val vision = evaluated.clubVision
        assertNotNull(vision)
        assertEquals(4, vision!!.pillars.size)
        assertTrue(vision.overallAlignmentPct in 0..100)

        // Periodic evaluation at round 5 shifts trust and adds inbox note
        val (ticked, notes) = ClubVisionAndStaffEngine.onMatchdayVisionTick(evaluated, roundCompleted = 5)
        assertTrue(notes.isNotEmpty())
        assertTrue(ticked.inbox.size > evaluated.inbox.size)

        // One-time board review per season
        val (afterReq, msg1) = ClubVisionAndStaffEngine.requestBoardVisionSupport(ticked)
        assertTrue(msg1.isNotBlank())
        val (afterReqAgain, msg2) = ClubVisionAndStaffEngine.requestBoardVisionSupport(afterReq)
        assertTrue(msg2.contains("بالفعل"))
        assertEquals(afterReq.trust, afterReqAgain.trust)
    }

    @Test
    fun staffMeetingsGenerateRecommendationsAndApplyAcceptOrReject() {
        val base = GameEngine.newGame(0, Random(11))
        val tiredPlayers = base.myTeam.players.toMutableList().apply {
            this[0] = this[0].copy(fitness = 62, outMatches = 0)
            this[1] = this[1].copy(contractYears = 1, rating = 78, isLoanedIn = false)
        }
        val teams = base.teams.toMutableList().apply {
            this[base.myClubIndex] = base.myTeam.copy(players = tiredPlayers)
        }
        val rigged = base.copy(teams = teams)

        val (withMeeting, _) = ClubVisionAndStaffEngine.conveneStaffMeeting(rigged, Random(3))
        val meeting = withMeeting.staffMeetings
        assertNotNull(meeting)
        assertTrue(meeting!!.recommendations.isNotEmpty())

        val restRec = meeting.recommendations.firstOrNull { it.action == StaffRecommendationAction.REST_PLAYER }
        assertNotNull(restRec)
        val (afterAccept, _) = ClubVisionAndStaffEngine.resolveRecommendation(withMeeting, restRec!!.id, accept = true)
        val restedPlayer = afterAccept.myTeam.players.first { it.id == restRec.targetPlayerId }
        assertTrue(restedPlayer.fitness > 62)

        val contractRec = afterAccept.staffMeetings!!.recommendations.firstOrNull {
            it.action == StaffRecommendationAction.RENEW_CONTRACT && !it.resolved
        }
        assertNotNull(contractRec)
        val (afterReject, _) = ClubVisionAndStaffEngine.resolveRecommendation(afterAccept, contractRec!!.id, accept = false)
        val rejectedPlayer = afterReject.myTeam.players.first { it.id == contractRec.targetPlayerId }
        assertEquals(1, rejectedPlayer.contractYears)
        assertEquals(2, afterReject.staffMeetings!!.history.size)
    }

    @Test
    fun loanWatchUpdatesStatsReportsRecommendationAndSummary() {
        val p = Player(
            id = "lw_1",
            name = "مهاجم معار",
            group = "هجوم",
            posCode = "ST",
            rating = 75,
            age = 20,
            potential = 84,
        )
        var loan = LoanedPlayer(
            player = p,
            destinationClub = "نادي التطور",
            matchesRemaining = 10,
            totalMatches = 12,
            feeReceived = 1,
            fromYouth = false,
            startingRating = 72,
        )
        repeat(3) {
            loan = LoanAndRegistrationEngine.advanceLoanWatchReport(
                loan = loan,
                updatedPlayer = p.copy(rating = 75),
                minutesPlayedNow = 85,
                random = Random(it + 5),
            )
        }
        assertEquals(3, loan.appearances)
        assertTrue(loan.lastReportText.contains("نادي التطور"))
        assertEquals(LoanCoachRecommendation.READY_FIRST_TEAM, loan.recommendation)

        val (count, avg, growth) = LoanAndRegistrationEngine.loanSummaryStats(listOf(loan))
        assertEquals(1, count)
        assertTrue(avg >= 5.2f)
        assertEquals(3, growth)
    }

    @Test
    fun registrationClassifiesEligibilityAppliesWorkPermitAndAutoFills() {
        val base = GameEngine.newGame(0, Random(9)).copy(leagueSlug = "eng.1")
        val youngLocal = Player(id = "u21_l", name = "ناشئ إنجليزي", group = "وسط", posCode = "CM", rating = 67, age = 19, nationality = "إنجلترا")
        val foreignYoung = Player(id = "for_p", name = "لاعب أجنبي شاب", group = "هجوم", posCode = "ST", rating = 65, age = 20, nationality = "البرازيل", adaptationMatchesLeft = 4)
        val foreignStar = Player(id = "for_s", name = "نجم أجنبي", group = "هجوم", posCode = "LW", rating = 84, age = 26, nationality = "فرنسا")

        val tweaked = base.copy(
            teams = base.teams.toMutableList().apply {
                this[base.myClubIndex] = base.myTeam.copy(players = base.myTeam.players + listOf(youngLocal, foreignYoung, foreignStar))
            }
        )
        assertEquals(SquadEligibilityGroup.U21_EXEMPT, LoanAndRegistrationEngine.classifyEligibility(tweaked, youngLocal))
        assertEquals(SquadEligibilityGroup.FOREIGN, LoanAndRegistrationEngine.classifyEligibility(tweaked, foreignStar))
        assertEquals(WorkPermitStatus.PENDING, LoanAndRegistrationEngine.workPermitFor(tweaked, foreignYoung, requireWorkPermit = true))

        // Apply permit for star -> granted; auto-fill builds compliant list
        val (withPermit, _) = LoanAndRegistrationEngine.applyForWorkPermit(tweaked, foreignStar.id)
        assertEquals(WorkPermitStatus.GRANTED, withPermit.workPermits[foreignStar.id])

        val (autoFilled, msg) = LoanAndRegistrationEngine.autoFillRegistration(withPermit, "league")
        assertTrue(msg.contains("تنظيم قائمة"))
        val reg = autoFilled.competitions!!.registrations.first { it.competitionKey == "league" }
        assertTrue(reg.registeredPlayerIds.isNotEmpty())
        assertTrue(foreignYoung.id !in reg.registeredPlayerIds) // still pending permit
    }

    @Test
    fun holidayModeRespectsStopOnMatchDayAndCanSimThroughMatches() {
        val base = GameEngine.newGame(0, Random(15)).copy(currentDay = 1, nextMatchDay = 4)
        val stopCfg = HolidayConfig(preset = HolidayPreset.DAYS_14, durationDays = 14, stopOnMatchDay = true, stopOnUrgentInbox = false)
        val (stoppedState, stopReport) = HolidayModeEngine.runHoliday(base, stopCfg, Random(21))
        assertTrue(stopReport.daysSkipped <= 4)
        assertTrue(stoppedState.isMatchDay || stopReport.stopReason.contains("المباراة"))

        val simCfg = HolidayConfig(
            preset = HolidayPreset.DAYS_7,
            durationDays = 7,
            stopOnMatchDay = false,
            stopOnTransferOffer = false,
            stopOnUrgentInbox = false,
            stopOnKeyInjury = false,
        )
        val (simState, simReport) = HolidayModeEngine.runHoliday(base, simCfg, Random(22))
        assertEquals(7, simReport.daysSkipped)
        assertTrue(simReport.matchesPlayed >= 1)
        assertNotNull(simState.lastHolidayReport)
    }

    @Test
    fun allPhase1Items5To9PersistAcrossSaveReload() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(ctx)
        val base = GameEngine.newGame(0, Random(33)).copy(currentDay = 1, nextMatchDay = 4)

        val (withVisionMeeting, _) = ClubVisionAndStaffEngine.conveneStaffMeeting(
            ClubVisionAndStaffEngine.evaluateVision(base),
            Random(4),
        )
        val loan = LoanedPlayer(
            player = base.myTeam.players.first().copy(id = "loan_sv_1"),
            destinationClub = "نادي الاختبار",
            matchesRemaining = 5,
            totalMatches = 8,
            feeReceived = 2,
            fromYouth = true,
            startingRating = 70,
            appearances = 3,
            goals = 1,
            assists = 2,
            avgRating = 7.4f,
            lastReportText = "تقرير محفوظ",
            formLabel = "جيد جداً",
            recommendation = LoanCoachRecommendation.READY_FIRST_TEAM,
        )
        val (afterHoliday, _) = HolidayModeEngine.runHoliday(
            withVisionMeeting.copy(
                loanedOut = listOf(loan),
                workPermits = mapOf("p_test" to WorkPermitStatus.GRANTED),
            ),
            HolidayConfig(preset = HolidayPreset.DAYS_3, durationDays = 3, stopOnUrgentInbox = false),
            Random(8),
        )

        repo.saveGame(afterHoliday)
        val reloaded = repo.loadGame()
        assertNotNull(reloaded)
        assertEquals(afterHoliday.clubVision?.overallAlignmentPct, reloaded!!.clubVision?.overallAlignmentPct)
        assertEquals(afterHoliday.staffMeetings?.meetingNumber, reloaded.staffMeetings?.meetingNumber)
        assertEquals(1, reloaded.loanedOut.size)
        assertEquals(3, reloaded.loanedOut.first().appearances)
        assertEquals(LoanCoachRecommendation.READY_FIRST_TEAM, reloaded.loanedOut.first().recommendation)
        assertEquals(WorkPermitStatus.GRANTED, reloaded.workPermits["p_test"])
        assertNotNull(reloaded.lastHolidayReport)
        assertEquals(afterHoliday.lastHolidayReport?.daysSkipped, reloaded.lastHolidayReport?.daysSkipped)
    }

    @Test
    fun phase1PanelsRenderCleanlyOnLandscapePhone() {
        val base = ClubVisionAndStaffEngine.conveneStaffMeeting(
            ClubVisionAndStaffEngine.evaluateVision(GameEngine.newGame(0, Random(44))),
            Random(5),
        ).first
        val mode = androidx.compose.runtime.mutableIntStateOf(0)
        var clickedSupport = false
        var clickedConvene = false
        var clickedHoliday = false

        composeRule.setContent {
            ProManagerTheme {
                when (mode.intValue) {
                    0 -> ClubVisionPane(game = base, onRequestVisionSupport = { clickedSupport = true })
                    1 -> StaffMeetingsPane(game = base, onConveneMeeting = { clickedConvene = true }, onResolveRecommendation = { _, _ -> })
                    else -> HolidayModeDialog(game = base, onRunHoliday = { clickedHoliday = true }, onDismiss = {})
                }
            }
        }
        composeRule.onNodeWithTag("vision_request_support_btn").performClick()
        assertTrue(clickedSupport)

        composeRule.runOnIdle { mode.intValue = 1 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("convene_meeting_btn").performClick()
        assertTrue(clickedConvene)

        composeRule.runOnIdle { mode.intValue = 2 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_holiday_btn").performClick()
        assertTrue(clickedHoliday)
    }
}
