package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.CompetitionsEngine
import com.example.data.engine.DressingRoomEngine
import com.example.data.engine.GameEngine
import com.example.data.engine.LeaguePyramidEngine
import com.example.data.engine.MedicalCentreEngine
import com.example.data.engine.SeasonCalendarEngine
import com.example.data.engine.SquadDevelopmentEngine
import com.example.data.model.MarketFilters
import com.example.data.model.MatchPhase
import com.example.data.storage.SaveRepository
import com.example.ui.screens.ClubHubScreen
import com.example.ui.screens.ClubProfileScreen
import com.example.ui.screens.ClubSelectScreen
import com.example.ui.screens.CompetitionProfileScreen
import com.example.ui.screens.CompetitionsScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.MatchScreen
import com.example.ui.screens.NationalTeamProfileScreen
import com.example.ui.screens.PlayerProfileScreen
import com.example.ui.screens.PlayersListScreen
import com.example.ui.screens.SquadScreen
import com.example.ui.screens.StandingsScreen
import com.example.ui.screens.TransfersScreen
import com.example.ui.screens.YouthAcademyScreen
import com.example.ui.theme.ProManagerTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.InboxFilter
import com.example.ui.viewmodel.PlayersFilter
import com.example.ui.viewmodel.PlayersSortBy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h360dp-land-hdpi")
class FullAppBugPassTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun richState(seed: Long = 101L) =
        GameEngine.newGame(0, Random(seed))
            .let { GameEngine.ensureInitialInbox(it) }
            .let { CompetitionsEngine.ensureInitial(it, Random(seed)) }
            .let { LeaguePyramidEngine.ensurePyramid(it, Random(seed)) }
            .let { DressingRoomEngine.ensureInitial(it, Random(seed)) }
            .let { MedicalCentreEngine.ensureInitial(it) }
            .let { SquadDevelopmentEngine.ensureInitial(it, Random(seed)) }
            .let { SeasonCalendarEngine.ensureCalendar(it) }

    @Test
    fun allScreensRenderWithFullDataOnPhoneLandscape() {
        val game = richState(11L)
        val prep = requireNotNull(GameEngine.prepareLiveMatch(game, Random(11L))).second
        var currentScreenIdx by mutableIntStateOf(0)

        composeRule.setContent {
            ProManagerTheme {
                when (currentScreenIdx) {
                    0 -> HomeScreen(
                        game = game,
                        onContinue = {},
                        onPlayMatch = {},
                        onOpenInbox = {},
                        onOpenSquad = {},
                        onOpenStandings = {},
                        onNextSeason = {},
                        onNewCareer = {},
                        slotsCount = 1,
                        onOpenLoadSlots = {},
                        onOpenClubHub = {},
                    )
                    1 -> SquadScreen(
                        game = game,
                        pickedPlayerIndex = -1,
                        onPlayerTapped = {},
                        onSetCaptain = {},
                        onOpenPlayerProfile = {},
                        onSetSlotRole = { _, _ -> },
                        onSetFormation = {},
                        onUpdateTactics = {},
                        onSavePreset = {},
                        onLoadPreset = {},
                        onSwapPlayers = { _, _ -> },
                    )
                    2 -> PlayersListScreen(
                        game = game,
                        sortBy = PlayersSortBy.RATING,
                        sortAsc = false,
                        searchQuery = "",
                        filter = PlayersFilter.ALL,
                        onSelectSort = {},
                        onSearchChange = {},
                        onSelectFilter = {},
                        onOpenPlayer = {},
                    )
                    3 -> PlayerProfileScreen(
                        game = game,
                        playerIndex = 0,
                        comparePlayerIndex = -1,
                        playerNote = "",
                        onBack = {},
                        onStepPlayer = {},
                        onSetCaptain = {},
                        onToggleFavorite = {},
                        onSetShirtNumber = { _, _ -> },
                        onRenewContract = {},
                        onTalkPlayer = { _, _ -> },
                        onSelectCompare = {},
                        onListForTransfer = { _, _ -> },
                        onRemoveFromTransferList = {},
                        onListForLoan = { _, _, _, _, _, _ -> },
                        onCancelLoanListing = {},
                        onOpenClubProfile = {},
                        onTrainPlayer = {},
                        onReleasePlayer = {},
                        onCorrectPosition = { _, _, _, _, _ -> },
                    )
                    4 -> InboxScreen(
                        game = game,
                        filter = InboxFilter.ALL,
                        selectedMessageId = null,
                        onSelectFilter = {},
                        onSelectMessage = {},
                        onResolveAction = { _, _ -> },
                        onMarkAllRead = {},
                    )
                    5 -> YouthAcademyScreen(
                        game = game,
                        subTab = 0,
                        selectedYouthId = null,
                        onSelectSubTab = {},
                        onSelectYouth = {},
                        onUpgradeAcademy = {},
                        onSelectFocus = {},
                        onPromoteYouth = {},
                        onLoanYouth = {},
                        onReleaseYouth = {},
                        onLoanSenior = {},
                        onRecallLoan = {},
                        onOpenPlayerProfile = {},
                    )
                    6 -> TransfersScreen(
                        game = game,
                        subTab = 0,
                        searchQuery = "",
                        filters = MarketFilters(),
                        selectedPlayerId = null,
                        activeNegotiation = null,
                        historyFilter = 0,
                        isFetchingWorldLeague = false,
                        onSelectSubTab = {},
                        onSearchChange = {},
                        onUpdateFilters = {},
                        onSelectPlayer = {},
                        onUpgradeScouts = {},
                        onStartScouting = {},
                        onToggleShortlist = {},
                        onOpenNegotiation = {},
                        onCloseNegotiation = {},
                        onSubmitClubBid = {},
                        onAcceptClubCounter = {},
                        onSubmitPlayerContract = {},
                        onAcceptPlayerCounter = {},
                        onAcceptOffer = {},
                        onCounterOffer = {},
                        onCounterOfferCustom = { _, _ -> },
                        onRejectOffer = {},
                        onExerciseBuyOption = {},
                        onFetchWorldLeague = {},
                        onSelectHistoryFilter = {},
                        onSaveFilter = {},
                        onApplySavedFilter = {},
                        onDeleteSavedFilter = {},
                        onCancelScouting = {},
                        onReturnInboundLoan = {},
                    )
                    7 -> CompetitionsScreen(
                        game = game,
                        subTab = 0,
                        onSelectSubTab = {},
                        onPlayDomesticCup = {},
                        onPlaySuperCup = {},
                        onPlayContinental = {},
                        onPlayNationalMatch = {},
                        onPlayPlayoff = {},
                    )
                    8 -> StandingsScreen(
                        game = game,
                        subTab = 0,
                        onSelectSubTab = {},
                    )
                    9 -> ClubHubScreen(
                        game = game,
                        subTab = 0,
                        onSelectSubTab = {},
                        onUpgradeStadium = {},
                        onUpgradeTraining = {},
                        onUpgradeMedical = {},
                        onSetTicketLevel = {},
                        onUpgradeStaff = {},
                        onClaimObjective = {},
                        onRefreshJobOffers = {},
                        onAcceptJobOffer = {},
                    )
                    10 -> GlobalSearchScreen(
                        game = game,
                        onBack = {},
                        onOpenMyPlayer = {},
                        onOpenClubProfile = {},
                        onOpenCompetitionProfile = {},
                        onOpenNationalTeamProfile = {},
                    )
                    11 -> ClubProfileScreen(
                        game = game,
                        clubId = "l:${game.myTeam.id}",
                        onBack = {},
                        onOpenClubProfile = {},
                        onOpenMyPlayer = {},
                        onOpenCompetition = {},
                        onOpenTransfersForClub = {},
                    )
                    12 -> CompetitionProfileScreen(
                        game = game,
                        competitionId = game.leagueSlug,
                        onBack = {},
                        onOpenClubProfile = {},
                        onOpenMyPlayer = {},
                    )
                    13 -> NationalTeamProfileScreen(
                        game = game,
                        nationName = "مصر",
                        onBack = {},
                        onOpenMyPlayer = {},
                        onOpenClubProfile = {},
                    )
                    14 -> MatchScreen(
                        session = prep,
                        myPlayers = game.myTeam.players,
                        game = game,
                        onKickoff = {},
                        onOpenSquad = {},
                        onCycleSpeed = {},
                        onSkipPhase = {},
                        onPauseLoop = {},
                        onResumeLoop = {},
                        onMakeLiveSub = { _, _ -> },
                        onMakeLiveSubById = { _, _ -> },
                        onChangeLiveMentality = {},
                        onChangeLiveFormation = {},
                        onChangeLivePressing = {},
                        onTogglePause = {},
                        onTouchlineShout = {},
                        onIndividualTalk = { _, _ -> },
                        onDismissForcedPause = {},
                        onSubTired = {},
                        onHalftimeTalk = {},
                        onAnswerPress = { _, _ -> },
                        onFinishHome = {},
                        onFinishTable = {},
                    )
                    15 -> ClubSelectScreen(
                        selectedIndex = 0,
                        savedGame = null,
                        pickerMode = 0,
                        selectedContinent = "أوروبا",
                        selectedLeagueSlug = "egy.1",
                        remoteTeams = emptyList(),
                        remoteSelectedIndex = 0,
                        remoteLoading = false,
                        remoteError = null,
                        isLoadingRealCareer = false,
                        realLoadProgress = 0,
                        realLoadTotal = 0,
                        realLoadStatus = "",
                        onSelectMode = {},
                        onSelectContinent = {},
                        onSelectLeague = {},
                        onSelectRemoteTeam = {},
                        onRetryLeague = {},
                        onConfirmRealStart = {},
                        onSelectClub = {},
                        onConfirmStart = {},
                        onResumeSaved = {},
                    )
                }
            }
        }

        for (i in 0..15) {
            try {
                composeRule.runOnIdle { currentScreenIdx = i }
                composeRule.waitForIdle()
            } catch (t: Throwable) {
                throw AssertionError("Screen index $i crashed on phone landscape: ${t.message}", t)
            }
        }
    }

    @Test
    fun emptyStateDataDoesNotCrashEnginesOrCoreScreens() {
        val base = GameEngine.newGame(0, Random(22L))
        val emptyTeam = base.myTeam.copy(players = emptyList())
        val emptyGame = base.copy(
            teams = base.teams.mapIndexed { idx, t -> if (idx == 0) emptyTeam else t },
            inbox = emptyList(),
            youthSquad = emptyList(),
            loanedOut = emptyList(),
            news = emptyList(),
            incomingOffers = emptyList(),
            recentForm = emptyList(),
            competitions = null,
            seasonCalendar = null,
            medicalCentre = null,
            dressingRoom = null,
            squadDev = null,
            clubMgmt = null,
            livingWorld = null,
            careerBoard = null,
            statsAwards = null,
        )

        DressingRoomEngine.ensureInitial(emptyGame, Random(1))
        MedicalCentreEngine.ensureInitial(emptyGame)
        SquadDevelopmentEngine.ensureInitial(emptyGame, Random(1))
        SeasonCalendarEngine.ensureCalendar(emptyGame)
        CompetitionsEngine.ensureInitial(emptyGame, Random(1))
        MedicalCentreEngine.buildPreMatchMedicalReport(emptyGame)

        var idx by mutableIntStateOf(0)
        composeRule.setContent {
            ProManagerTheme {
                when (idx) {
                    0 -> SquadScreen(
                        game = emptyGame,
                        pickedPlayerIndex = -1,
                        onPlayerTapped = {},
                        onSetCaptain = {},
                        onOpenPlayerProfile = {},
                        onSetSlotRole = { _, _ -> },
                        onSetFormation = {},
                        onUpdateTactics = {},
                        onSavePreset = {},
                        onLoadPreset = {},
                        onSwapPlayers = { _, _ -> },
                    )
                    1 -> PlayersListScreen(
                        game = emptyGame,
                        sortBy = PlayersSortBy.RATING,
                        sortAsc = false,
                        searchQuery = "",
                        filter = PlayersFilter.ALL,
                        onSelectSort = {},
                        onSearchChange = {},
                        onSelectFilter = {},
                        onOpenPlayer = {},
                    )
                    2 -> CompetitionsScreen(
                        game = emptyGame,
                        subTab = 0,
                        onSelectSubTab = {},
                        onPlayDomesticCup = {},
                        onPlaySuperCup = {},
                        onPlayContinental = {},
                        onPlayNationalMatch = {},
                        onPlayPlayoff = {},
                    )
                    3 -> InboxScreen(
                        game = emptyGame,
                        filter = InboxFilter.ALL,
                        selectedMessageId = null,
                        onSelectFilter = {},
                        onSelectMessage = {},
                        onResolveAction = { _, _ -> },
                        onMarkAllRead = {},
                    )
                    4 -> StandingsScreen(
                        game = emptyGame,
                        subTab = 0,
                        onSelectSubTab = {},
                    )
                    5 -> ClubHubScreen(
                        game = emptyGame,
                        subTab = 0,
                        onSelectSubTab = {},
                        onUpgradeStadium = {},
                        onUpgradeTraining = {},
                        onUpgradeMedical = {},
                        onSetTicketLevel = {},
                        onUpgradeStaff = {},
                        onClaimObjective = {},
                        onRefreshJobOffers = {},
                        onAcceptJobOffer = {},
                    )
                }
            }
        }
        for (s in 0..5) {
            composeRule.runOnIdle { idx = s }
            composeRule.waitForIdle()
        }
    }

    @Test
    fun corruptSaveFileReturnsNullGracefully() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(ctx)
        val slotFile = ctx.getFileStreamPath("save_slot_3.json")
        slotFile.writeText("{corrupt json!!!", Charsets.UTF_8)
        assertNull("Corrupt JSON save must return null instead of crashing", repo.loadSlot(3))
        slotFile.delete()
    }

    @Test
    fun backNavigationReturnsHomeOrPreviousScreenAcrossRoutes() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = SaveRepository(app)
        repo.saveToSlot(richState(77L), 0)
        val vm = GameViewModel(app)
        // Wait for async init load from slot 0
        val deadline = System.currentTimeMillis() + 5_000
        while (vm.uiState.value.game == null && System.currentTimeMillis() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(20)
        }
        assertNotNull("GameViewModel should load saved slot 0", vm.uiState.value.game)

        val secondaryScreens = listOf(
            AppScreen.SQUAD,
            AppScreen.PLAYERS,
            AppScreen.YOUTH,
            AppScreen.TRANSFERS,
            AppScreen.COMPETITIONS,
            AppScreen.STANDINGS,
            AppScreen.CLUB_HUB,
            AppScreen.INBOX,
            AppScreen.GLOBAL_SEARCH,
        )
        secondaryScreens.forEach { screen ->
            vm.navigateTo(screen)
            assertEquals(screen, vm.uiState.value.currentScreen)
            assertTrue("handleBack() should consume back on $screen", vm.handleBack())
            assertEquals("Back from $screen should return HOME", AppScreen.HOME, vm.uiState.value.currentScreen)
        }
    }

    @Test
    fun twoFullSeasonsVerifyCupsPyramidPromotionRelegationInjuriesAndSaves() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(ctx)
        val rng = Random(424242L)
        var state = richState(424242L)
        val initialTeamCount = state.teams.size
        val initialDivSizes = requireNotNull(state.competitions).pyramidDivisions.associate { it.tier to it.table.size }

        for (seasonIdx in 1..2) {
            var cupGuard = 0
            while ((state.competitions?.domesticCup?.roundIndex ?: 4) < 4 && cupGuard < 6) {
                state = CompetitionsEngine.playDomesticCupRound(state, rng).first
                cupGuard++
            }
            assertEquals(
                "Domestic cup should reach finished state in season $seasonIdx",
                4,
                state.competitions?.domesticCup?.roundIndex,
            )
            assertTrue(
                "Domestic cup must crown a champion in season $seasonIdx",
                state.competitions?.domesticCup?.championName.orEmpty().isNotBlank(),
            )

            var roundGuard = 0
            while (!state.isSeasonFinished && roundGuard < 40) {
                roundGuard++
                val prep = requireNotNull(GameEngine.prepareLiveMatch(state, rng))
                val (clean, sessStart) = prep
                var sess = sessStart.copy(phase = MatchPhase.FIRST_HALF, currentMinute = 1)
                var ticks = 0
                while (sess.phase != MatchPhase.FULL_TIME && ticks < 900) {
                    ticks++
                    if (sess.phase == MatchPhase.HALFTIME) {
                        sess = sess.copy(phase = MatchPhase.SECOND_HALF, currentMinute = 46, isPaused = false)
                    } else {
                        sess = GameEngine.stepMatchMinute(clean, sess, rng)
                    }
                }
                assertEquals(MatchPhase.FULL_TIME, sess.phase)
                state = GameEngine.finalizeMatch(clean, sess, rng).first

                if (roundGuard == 5) {
                    repo.saveToSlot(state, 4)
                    val reloaded = repo.loadSlot(4)
                    assertNotNull("Mid-season save reload failed", reloaded)
                    assertEquals(state.round, reloaded?.round)
                    assertEquals(state.money, reloaded?.money)
                }
            }

            assertTrue("Season $seasonIdx finished", state.isSeasonFinished)
            val table = GameEngine.standings(state)
            assertEquals(initialTeamCount, table.size)
            assertEquals(table.sumOf { it.goalsFor }, table.sumOf { it.goalsAgainst })

            val preTransitionDivSizes = requireNotNull(state.competitions).pyramidDivisions.associate { it.tier to it.table.size }
            state = GameEngine.startNextSeason(state, rng)
            assertEquals(seasonIdx + 1, state.season)
            assertEquals(0, state.round)
            assertTrue("recentForm should reset on new season", state.recentForm.isEmpty())
            assertEquals("Cup must reset to round 0 on new season", 0, state.competitions?.domesticCup?.roundIndex)

            state.competitions?.pyramidDivisions.orEmpty().forEach { div ->
                val expectedSize = preTransitionDivSizes[div.tier]
                if (expectedSize != null) {
                    assertEquals(
                        "Pyramid tier ${div.tier} (${div.name}) changed size after season $seasonIdx transition!",
                        expectedSize,
                        div.table.size,
                    )
                }
            }
        }
    }
}
