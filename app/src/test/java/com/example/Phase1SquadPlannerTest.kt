package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.engine.GameEngine
import com.example.data.engine.SquadPlannerEngine
import com.example.data.model.DepthHealth
import com.example.data.model.LoanedPlayer
import com.example.data.model.PlannerEntrySource
import com.example.data.model.PlannerFit
import com.example.data.model.Player
import com.example.data.model.YouthPlayer
import com.example.ui.screens.SquadPlannerScreen
import com.example.ui.theme.ProManagerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class Phase1SquadPlannerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun depthChartTracksPrimarySecondaryAndExpiringContractsAcrossThreeSeasons() {
        val base = GameEngine.newGame(0, Random(42))
        val rbStarter = Player(
            id = "p_rb_1",
            name = "ظهير أساسي",
            group = "دفاع",
            posCode = "RB",
            secondaryPosCodes = listOf("RWB"),
            rating = 82,
            age = 27,
            contractYears = 1,
        )
        val rbLoanedIn = Player(
            id = "p_rb_2",
            name = "ظهير معار",
            group = "دفاع",
            posCode = "RB",
            rating = 77,
            age = 23,
            contractYears = 1,
            isLoanedIn = true,
            parentClubName = "ريال مدريد",
        )
        val cbSecondaryRb = Player(
            id = "p_cb_1",
            name = "قلب دفاع مرن",
            group = "دفاع",
            posCode = "CB",
            secondaryPosCodes = listOf("RB"),
            rating = 79,
            age = 25,
            contractYears = 3,
        )
        val team = base.myTeam.copy(players = listOf(rbStarter, rbLoanedIn, cbSecondaryRb))
        val teams = base.teams.mapIndexed { i, t -> if (i == base.myClubIndex) team else t }
        val state = base.copy(teams = teams, loanedOut = emptyList(), youthSquad = emptyList(), formationIndex = 0)

        // Season 0: 3 available (2 primary, 1 secondary) — rbStarter expiring -> CONTRACT_RISK
        val s0 = SquadPlannerEngine.buildSnapshot(state, 0)
        val rb0 = s0.positions.first { it.posCode == "RB" }
        assertEquals(3, rb0.activeCount)
        assertEquals(PlannerFit.PRIMARY, rb0.entries[0].fit)
        assertTrue(rb0.entries[0].isExpiringThisSeason)
        assertEquals(DepthHealth.CONTRACT_RISK, rb0.health)
        assertEquals(1, s0.expiringContractsCount) // rbLoanedIn excluded from expiring contracts

        // Season +1: rbStarter expired, rbLoanedIn departed -> only cbSecondaryRb left -> THIN
        val s1 = SquadPlannerEngine.buildSnapshot(state, 1)
        val rb1 = s1.positions.first { it.posCode == "RB" }
        assertEquals(1, rb1.activeCount)
        assertEquals(2, rb1.departingCount)
        assertEquals(1, s1.departingLoansInCount)
        assertTrue(rb1.entries.first { it.playerId == "p_rb_1" }.isDepartingByThen)
        assertTrue(rb1.entries.first { it.playerId == "p_rb_2" }.isDepartingByThen)
        assertFalse(rb1.entries.first { it.playerId == "p_cb_1" }.isDepartingByThen)

        // GK has 0 players and is in active formation -> CRITICAL gap
        val gk1 = s1.positions.first { it.posCode == "GK" }
        assertEquals(DepthHealth.CRITICAL, gk1.health)
        assertTrue(s1.gapCount >= 1)
    }

    @Test
    fun returningLoaneesAndYouthProspectsAppearInFutureSeasons() {
        val base = GameEngine.newGame(0, Random(101))
        val loanee = LoanedPlayer(
            player = Player(
                id = "loan_st_1",
                name = "مهاجم معار عائد",
                group = "هجوم",
                posCode = "ST",
                rating = 72,
                potential = 82,
                age = 20,
                contractYears = 4,
            ),
            destinationClub = "المصري",
            matchesRemaining = 10,
            totalMatches = 20,
        )
        val youth = YouthPlayer(
            player = Player(
                id = "youth_gk_1",
                name = "حارس شاب واعد",
                group = "حارس",
                posCode = "GK",
                rating = 60,
                potential = 78,
                age = 17,
                contractYears = 3,
            ),
            scoutGrade = "A",
        )
        val state = base.copy(loanedOut = listOf(loanee), youthSquad = listOf(youth))

        val s0 = SquadPlannerEngine.buildSnapshot(state, 0)
        assertEquals(0, s0.returningLoaneesCount)
        val st0 = s0.positions.first { it.posCode == "ST" }
        assertTrue(st0.entries.none { it.playerId == "loan_st_1" })

        val s1 = SquadPlannerEngine.buildSnapshot(state, 1)
        assertEquals(1, s1.returningLoaneesCount)
        val st1 = s1.positions.first { it.posCode == "ST" }
        val returningEntry = st1.entries.firstOrNull { it.playerId == "loan_st_1" }
        assertNotNull(returningEntry)
        assertEquals(PlannerEntrySource.LOAN_RETURN, returningEntry!!.source)
        assertTrue(returningEntry.projectedRating > returningEntry.currentRating)

        val gk1 = s1.positions.first { it.posCode == "GK" }
        val youthEntry = gk1.entries.firstOrNull { it.playerId == "youth_gk_1" }
        assertNotNull(youthEntry)
        assertEquals(PlannerEntrySource.YOUTH_PROSPECT, youthEntry!!.source)
        assertTrue(youthEntry.projectedRating > youthEntry.currentRating)
    }

    @Test
    fun squadPlannerDoesNotMutateSavedGameState() {
        val state = GameEngine.newGame(0, Random(5))
        val beforeCount = state.myTeam.players.size
        val beforeContracts = state.myTeam.players.map { it.contractYears }
        SquadPlannerEngine.buildSnapshot(state, 0)
        SquadPlannerEngine.buildSnapshot(state, 1)
        SquadPlannerEngine.buildSnapshot(state, 2)
        assertEquals(beforeCount, state.myTeam.players.size)
        assertEquals(beforeContracts, state.myTeam.players.map { it.contractYears })
    }

    @Test
    fun squadPlannerScreenRendersThreeSeasonsAndFiltersOnLandscapePhone() {
        val state = GameEngine.newGame(0, Random(7))
        var openedPlayer = -1
        var searchedGroup = ""
        var openedYouth = false

        composeRule.setContent {
            ProManagerTheme {
                SquadPlannerScreen(
                    game = state,
                    onOpenPlayerProfile = { openedPlayer = it },
                    onSearchMarketForGroup = { searchedGroup = it },
                    onOpenYouthAcademy = { openedYouth = true },
                )
            }
        }

        composeRule.onNodeWithTag("planner_header_card").assertExists()
        composeRule.onNodeWithTag("planner_season_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("planner_season_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("planner_filter_ثغرات فقط").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("planner_filter_عقود منتهية").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("planner_filter_الكل").performClick()
        composeRule.waitForIdle()
        assertEquals(-1, openedPlayer)
        assertEquals("", searchedGroup)
        assertFalse(openedYouth)
    }
}
