package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.GameState
import com.example.data.model.MatchPhase
import com.example.data.storage.SaveRepository
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.ClubCrestOrLogo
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
import com.example.ui.screens.SaveSlotsOverlay
import com.example.ui.screens.SquadScreen
import com.example.ui.screens.StandingsScreen
import com.example.ui.screens.TransfersScreen
import com.example.ui.screens.YouthAcademyScreen
import androidx.compose.material.icons.filled.Search
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.MidnightPitch
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDark
import com.example.ui.theme.PitchEmeraldDeep
import com.example.ui.theme.ProManagerTheme
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ProManagerTheme {
                ProManagerApp()
            }
        }
    }
}

@Composable
fun ProManagerApp(vm: GameViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val canInterceptBack = uiState.showSaveSlotsOverlay ||
        (uiState.currentScreen != AppScreen.HOME &&
            !(uiState.currentScreen == AppScreen.CLUB_SELECT && uiState.game == null))
    BackHandler(enabled = canInterceptBack) {
        vm.handleBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val activeGame = uiState.game
        val inActiveLiveMatch = uiState.currentScreen == AppScreen.MATCH &&
            uiState.liveMatch?.phase in listOf(MatchPhase.FIRST_HALF, MatchPhase.SECOND_HALF, MatchPhase.HALFTIME)

        val liveMatch = uiState.liveMatch
        if (uiState.currentScreen == AppScreen.CLUB_SELECT || activeGame == null) {
            ClubSelectScreen(
                selectedIndex = uiState.selectedClubIndex,
                savedGame = activeGame,
                pickerMode = uiState.pickerMode,
                selectedContinent = uiState.selectedContinent,
                selectedLeagueSlug = uiState.selectedLeagueSlug,
                remoteTeams = uiState.remoteTeams,
                remoteSelectedIndex = uiState.remoteSelectedIndex,
                remoteLoading = uiState.remoteLoading,
                remoteError = uiState.remoteError,
                isLoadingRealCareer = uiState.isLoadingRealCareer,
                realLoadProgress = uiState.realLoadProgress,
                realLoadTotal = uiState.realLoadTotal,
                realLoadStatus = uiState.realLoadStatus,
                onSelectMode = vm::setPickerMode,
                onSelectContinent = vm::setContinent,
                onSelectLeague = vm::loadLeagueTeams,
                onSelectRemoteTeam = vm::selectRemoteTeam,
                onRetryLeague = { vm.loadLeagueTeams(uiState.selectedLeagueSlug) },
                onConfirmRealStart = vm::startRealCareer,
                onSelectClub = vm::selectClubPreview,
                onConfirmStart = vm::startNewCareer,
                onResumeSaved = vm::resumeSavedCareer,
                savedSlotsCount = uiState.saveSlots.size,
                maxSlots = SaveRepository.MAX_SLOTS,
                pendingSlotIndex = uiState.pendingTargetSlot,
                onOpenLoadSlots = vm::openSaveSlots,
                onStartNewClubClick = { vm.openNewClubPicker() },
            )
        } else if (inActiveLiveMatch && liveMatch != null) {
            MatchScreen(
                session = liveMatch,
                myPlayers = activeGame.myTeam.players,
                onKickoff = vm::startKickoff,
                onOpenSquad = { vm.navigateTo(AppScreen.SQUAD) },
                onCycleSpeed = vm::cycleMatchSpeed,
                onSkipPhase = vm::skipToHalfOrFullTime,
                onPauseLoop = vm::pauseMatchLoop,
                onResumeLoop = vm::resumeMatchLoop,
                onMakeLiveSub = vm::makeLiveSub,
                onMakeLiveSubById = vm::makeLiveSubById,
                onChangeLiveMentality = vm::changeLiveMentality,
                onChangeLiveFormation = vm::changeLiveFormation,
                onChangeLivePressing = vm::changeLivePressing,
                onTogglePause = vm::toggleMatchPause,
                onTouchlineShout = vm::applyTouchlineShout,
                onIndividualTalk = vm::applyIndividualTalk,
                onDismissForcedPause = vm::resumeMatchLoop,
                onSubTired = vm::subTiredAtHalftime,
                onHalftimeTalk = vm::applyHalftimeTalk,
                onAnswerPress = vm::answerPressQuestion,
                onFinishHome = vm::finishMatchAndReturnHome,
                onFinishTable = vm::finishMatchAndViewTable,
                onSetHighlightMode = vm::setHighlightMode,
                onReplayLastHighlight = vm::replayLastHighlight,
                onChangeLiveTempo = vm::changeLiveTempo,
                onChangeLiveWidth = vm::changeLiveWidth,
                onToggleLiveTimeWasting = vm::toggleLiveTimeWasting,
                onPreMatchTalk = vm::applyPreMatchTeamTalk,
                onAnswerPrePress = vm::answerPreMatchPressQuestion,
            )
        } else {
            // Persistent Manager Shell (Landscape RTL: Side Nav Rail on RIGHT + Top Status Bar + Main Content)
            Box(modifier = Modifier.fillMaxSize()) {
                AtmosphericBackdrop(
                    drawableRes = R.drawable.img_tactics_board_1798277260440,
                    contentDescription = "خلفية مكتب المدرب",
                    scrimAlpha = 0.86f,
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    // Right Side Navigation Rail (RTL places first Row child on the RIGHT!)
                    ManagerNavRail(
                        game = activeGame,
                        currentScreen = uiState.currentScreen,
                        slotsCount = uiState.saveSlots.size,
                        onNavigate = vm::navigateTo,
                        onOpenLoadSlots = vm::openSaveSlots,
                        onChangeClub = { vm.openNewClubPicker() },
                    )

                    // Left Area: Top Status Bar + Active Screen
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        ManagerTopBar(
                            game = activeGame,
                            currentScreen = uiState.currentScreen,
                            onPrimaryAction = vm::continueGame,
                        )

                        // Phase 1: Compact sub-section switcher under the 6 main sections
                        when (uiState.currentScreen) {
                            AppScreen.SQUAD, AppScreen.PLAYERS, AppScreen.YOUTH -> SectionSubNavBar(
                                items = listOf(
                                    Triple("التكتيك", AppScreen.SQUAD, "subtab_squad"),
                                    Triple("اللاعبون", AppScreen.PLAYERS, "subtab_players"),
                                    Triple("الناشئون (${activeGame.youthSquad.size})", AppScreen.YOUTH, "subtab_youth"),
                                ),
                                current = uiState.currentScreen,
                                onSelect = vm::navigateTo,
                            )
                            AppScreen.COMPETITIONS, AppScreen.STANDINGS -> SectionSubNavBar(
                                items = listOf(
                                    Triple("البطولات", AppScreen.COMPETITIONS, "subtab_competitions"),
                                    Triple("الترتيب والهدافون", AppScreen.STANDINGS, "subtab_standings"),
                                ),
                                current = uiState.currentScreen,
                                onSelect = vm::navigateTo,
                            )
                            AppScreen.CLUB_HUB, AppScreen.INBOX -> SectionSubNavBar(
                                items = listOf(
                                    Triple("إدارة النادي", AppScreen.CLUB_HUB, "subtab_club_hub"),
                                    Triple(
                                        if (activeGame.unreadInboxCount > 0) "البريد (${activeGame.unreadInboxCount})" else "البريد",
                                        AppScreen.INBOX,
                                        "subtab_inbox",
                                    ),
                                ),
                                current = uiState.currentScreen,
                                onSelect = vm::navigateTo,
                            )
                            else -> Unit
                        }

                        AnimatedContent(
                            targetState = uiState.currentScreen,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "screenTransition",
                            modifier = Modifier.weight(1f),
                        ) { screen ->
                            when (screen) {
                                AppScreen.HOME -> HomeScreen(
                                    game = activeGame,
                                    onContinue = vm::continueGame,
                                    onPlayMatch = vm::openMatchPreview,
                                    onOpenInbox = { vm.navigateTo(AppScreen.INBOX) },
                                    onOpenSquad = { vm.navigateTo(AppScreen.SQUAD) },
                                    onOpenStandings = { vm.navigateTo(AppScreen.STANDINGS) },
                                    onNextSeason = vm::startNextSeason,
                                    onNewCareer = { vm.openNewClubPicker() },
                                    slotsCount = uiState.saveSlots.size,
                                    onOpenLoadSlots = vm::openSaveSlots,
                                    onOpenClubHub = { vm.navigateTo(AppScreen.CLUB_HUB) },
                                    onOpenGlobalSearch = vm::openGlobalSearch,
                                    onOpenClubProfile = vm::openClubProfile,
                                    onOpenCompetitionProfile = vm::openCompetitionProfile,
                                    onOpenMyPlayer = vm::openPlayerProfile,
                                )
                                AppScreen.INBOX -> InboxScreen(
                                    game = activeGame,
                                    filter = uiState.inboxFilter,
                                    selectedMessageId = uiState.selectedInboxId,
                                    onSelectFilter = vm::setInboxFilter,
                                    onSelectMessage = vm::selectInboxMessage,
                                    onResolveAction = vm::resolveInboxAction,
                                    onMarkAllRead = vm::markAllInboxRead,
                                )
                                AppScreen.SQUAD -> SquadScreen(
                                    game = activeGame,
                                    pickedPlayerIndex = uiState.pickedPlayerIndex,
                                    onPlayerTapped = vm::onPlayerTapped,
                                    onSetCaptain = vm::setCaptain,
                                    onOpenPlayerProfile = vm::openPlayerProfile,
                                    onSetSlotRole = vm::setSlotRole,
                                    onSetFormation = vm::setFormation,
                                    onUpdateTactics = vm::updateTactics,
                                    onSavePreset = vm::saveTacticPreset,
                                    onLoadPreset = vm::loadTacticPreset,
                                    onSwapPlayers = vm::swapPlayers,
                                    onSetSlotDuty = vm::setSlotDuty,
                                    onSetWeeklySession = vm::setWeeklyTrainingSession,
                                    onSetIndividualFocus = vm::setIndividualTrainingFocus,
                                    onStartPositionTraining = vm::startPlayerPositionTraining,
                                    onAutoPickBalanced = vm::autoPickBalancedLineup,
                                )
                                AppScreen.PLAYERS -> PlayersListScreen(
                                    game = activeGame,
                                    sortBy = uiState.playersSortBy,
                                    sortAsc = uiState.playersSortAsc,
                                    searchQuery = uiState.playersSearch,
                                    filter = uiState.playersFilter,
                                    onSelectSort = vm::setPlayersSort,
                                    onSearchChange = vm::setPlayersSearch,
                                    onSelectFilter = vm::setPlayersFilter,
                                    onOpenPlayer = vm::openPlayerProfile,
                                )
                                AppScreen.PLAYER_PROFILE -> PlayerProfileScreen(
                                    game = activeGame,
                                    playerIndex = uiState.selectedPlayerIndex,
                                    comparePlayerIndex = uiState.comparePlayerIndex,
                                    playerNote = uiState.playerNote,
                                    onBack = { vm.handleBack() },
                                    onStepPlayer = vm::stepPlayerProfile,
                                    onSetCaptain = vm::setCaptain,
                                    onToggleFavorite = vm::toggleFavorite,
                                    onSetShirtNumber = vm::setShirtNumber,
                                    onRenewContract = vm::renewContract,
                                    onTalkPlayer = vm::talkToPlayer,
                                    onSelectCompare = vm::setComparePlayer,
                                    onListForTransfer = vm::listPlayerForTransfer,
                                    onRemoveFromTransferList = vm::removePlayerFromTransferList,
                                    onListForLoan = vm::listPlayerForLoan,
                                    onCancelLoanListing = vm::cancelPlayerLoanListing,
                                    onOpenClubProfile = vm::openClubProfile,
                                    onTrainPlayer = vm::trainPlayerIndividually,
                                    onReleasePlayer = vm::releaseMyPlayer,
                                    onCorrectPosition = vm::correctPlayerPosition,
                                )
                                AppScreen.YOUTH -> YouthAcademyScreen(
                                    game = activeGame,
                                    subTab = uiState.youthSubTab,
                                    selectedYouthId = uiState.selectedYouthId,
                                    onSelectSubTab = vm::setYouthSubTab,
                                    onSelectYouth = vm::selectYouthPlayer,
                                    onUpgradeAcademy = vm::upgradeAcademy,
                                    onSelectFocus = vm::setYouthFocus,
                                    onPromoteYouth = vm::promoteYouthPlayer,
                                    onLoanYouth = vm::loanOutYouthPlayer,
                                    onReleaseYouth = vm::releaseYouthPlayer,
                                    onLoanSenior = vm::loanOutSeniorPlayer,
                                    onRecallLoan = vm::recallLoanedPlayer,
                                    onOpenPlayerProfile = vm::openPlayerProfile,
                                    onPlayYouthMatch = vm::runYouthReserveMatchNow,
                                )
                                AppScreen.TRANSFERS -> TransfersScreen(
                                    game = activeGame,
                                    subTab = uiState.transfersSubTab,
                                    searchQuery = uiState.marketSearch,
                                    filters = uiState.marketFilters,
                                    selectedPlayerId = uiState.selectedMarketPlayerId,
                                    activeNegotiation = uiState.activeNegotiation,
                                    historyFilter = uiState.transferHistoryFilter,
                                    isFetchingWorldLeague = uiState.isFetchingWorldLeague,
                                    onSelectSubTab = vm::setTransfersSubTab,
                                    onSearchChange = vm::setMarketSearch,
                                    onUpdateFilters = vm::updateMarketFilters,
                                    onSelectPlayer = vm::selectMarketPlayer,
                                    onUpgradeScouts = vm::upgradeScouts,
                                    onStartScouting = vm::startScoutingAssignment,
                                    onToggleShortlist = vm::toggleShortlist,
                                    onOpenNegotiation = vm::openDeepNegotiation,
                                    onCloseNegotiation = vm::closeNegotiation,
                                    onSubmitClubBid = vm::submitClubBid,
                                    onAcceptClubCounter = vm::acceptClubCounter,
                                    onSubmitPlayerContract = vm::submitPlayerContract,
                                    onAcceptPlayerCounter = vm::acceptPlayerCounter,
                                    onAcceptOffer = vm::acceptIncomingOffer,
                                    onCounterOffer = vm::counterIncomingOffer,
                                    onCounterOfferCustom = vm::counterIncomingOfferCustom,
                                    onRejectOffer = vm::rejectIncomingOffer,
                                    onExerciseBuyOption = vm::exerciseInboundLoanBuy,
                                    onFetchWorldLeague = vm::fetchWorldLeagueIntoMarket,
                                    onSelectHistoryFilter = vm::setTransferHistoryFilter,
                                    onSaveFilter = vm::saveCurrentMarketFilter,
                                    onApplySavedFilter = vm::applySavedMarketFilter,
                                    onDeleteSavedFilter = vm::deleteSavedMarketFilter,
                                    onCancelScouting = vm::cancelScoutingAssignment,
                                    onReturnInboundLoan = vm::returnInboundLoan,
                                )
                                AppScreen.COMPETITIONS -> CompetitionsScreen(
                                    game = activeGame,
                                    subTab = uiState.competitionsSubTab,
                                    onSelectSubTab = vm::setCompetitionsSubTab,
                                    onPlayDomesticCup = vm::playDomesticCupRound,
                                    onPlaySuperCup = vm::playSuperCup,
                                    onPlayContinental = vm::playContinentalRound,
                                    onPlayNationalMatch = vm::playNationalMatch,
                                    onPlayPlayoff = vm::playPromotionPlayoff,
                                    onPlayLeagueCup = vm::playLeagueCupRound,
                                    onPlayContinentalSuperCup = vm::playContinentalSuperCup,
                                    onOpenDraw = vm::openAnimatedDraw,
                                    onRevealNextDraw = { vm.revealNextDrawPair(false) },
                                    onRevealAllDraw = { vm.revealNextDrawPair(true) },
                                    onCloseDraw = vm::closeAnimatedDraw,
                                    onToggleRegistration = vm::toggleCompRegistration,
                                )
                                AppScreen.CLUB_HUB -> ClubHubScreen(
                                    game = activeGame,
                                    subTab = uiState.clubSubTab,
                                    onSelectSubTab = vm::setClubSubTab,
                                    onUpgradeStadium = vm::upgradeStadium,
                                    onUpgradeTraining = vm::upgradeTraining,
                                    onUpgradeMedical = vm::upgradeMedical,
                                    onSetTicketLevel = vm::setTicketLevel,
                                    onUpgradeStaff = vm::upgradeStaff,
                                    onClaimObjective = vm::claimObjective,
                                    onRefreshJobOffers = vm::refreshJobOffers,
                                    onAcceptJobOffer = vm::acceptJobOffer,
                                    onTakeBankLoan = vm::takeBankLoan,
                                    onRepayDebtEarly = vm::repayDebtEarly,
                                    onSetCaptain = vm::setCaptain,
                                    onSetViceCaptain = vm::setViceCaptain,
                                    onCreateMentoringGroup = vm::createMentoringGroup,
                                    onRemoveMentoringGroup = vm::removeMentoringGroup,
                                    onHoldDressingRoomMeeting = vm::holdDressingRoomMeeting,
                                    onAddressDressingRoomUnrest = vm::addressDressingRoomUnrest,
                                    onSetMedicalRehabPlan = vm::setMedicalRehabPlan,
                                    onRushPlayerBack = vm::rushPlayerBack,
                                    onRestPlayerInMedical = vm::restPlayerInMedical,
                                    onPostponeCalendarEvent = vm::postponeCalendarEvent,
                                    onScheduleFriendly = vm::scheduleFriendlyMatch,
                                    onHireStaffCandidate = vm::hireStaffCandidate,
                                    onFireStaffMember = vm::fireStaffMember,
                                    onAcceptJobWithInterview = vm::acceptJobWithInterview,
                                    onUpgradeManagerLicence = vm::upgradeManagerLicence,
                                    onAcceptNationalJob = vm::acceptNationalJob,
                                )
                                AppScreen.STANDINGS -> StandingsScreen(
                                    game = activeGame,
                                    subTab = uiState.standingsSubTab,
                                    onSelectSubTab = vm::setStandingsSubTab,
                                    onOpenClubProfile = vm::openClubProfile,
                                    onOpenCompetitionProfile = vm::openCompetitionProfile,
                                    onOpenMyPlayer = vm::openPlayerProfile,
                                )
                                AppScreen.GLOBAL_SEARCH -> GlobalSearchScreen(
                                    game = activeGame,
                                    onBack = { vm.handleBack() },
                                    onOpenMyPlayer = vm::openPlayerProfile,
                                    onOpenClubProfile = vm::openClubProfile,
                                    onOpenCompetitionProfile = vm::openCompetitionProfile,
                                    onOpenNationalTeamProfile = vm::openNationalTeamProfile,
                                )
                                AppScreen.CLUB_PROFILE -> ClubProfileScreen(
                                    game = activeGame,
                                    clubId = uiState.selectedClubProfileId.ifBlank { "l:${activeGame.myTeam.id}" },
                                    onBack = { vm.handleBack() },
                                    onOpenClubProfile = vm::openClubProfile,
                                    onOpenMyPlayer = vm::openPlayerProfile,
                                    onOpenCompetition = vm::openCompetitionProfile,
                                    onOpenTransfersForClub = vm::openTransfersForClub,
                                )
                                AppScreen.COMPETITION_PROFILE -> CompetitionProfileScreen(
                                    game = activeGame,
                                    competitionId = uiState.selectedCompetitionId,
                                    onBack = { vm.handleBack() },
                                    onOpenClubProfile = vm::openClubProfile,
                                    onOpenMyPlayer = vm::openPlayerProfile,
                                )
                                AppScreen.NATIONAL_TEAM_PROFILE -> NationalTeamProfileScreen(
                                    game = activeGame,
                                    nationName = uiState.selectedNationName.ifBlank { activeGame.competitions?.nationalTeam?.nationName ?: "مصر" },
                                    onBack = { vm.handleBack() },
                                    onOpenMyPlayer = vm::openPlayerProfile,
                                    onOpenClubProfile = vm::openClubProfile,
                                )
                                AppScreen.MATCH -> {
                                    val session = uiState.liveMatch
                                    if (session != null) {
                                        MatchScreen(
                                            session = session,
                                            myPlayers = activeGame.myTeam.players,
                                            onKickoff = vm::startKickoff,
                                            onOpenSquad = { vm.navigateTo(AppScreen.SQUAD) },
                                            onCycleSpeed = vm::cycleMatchSpeed,
                                            onSkipPhase = vm::skipToHalfOrFullTime,
                                            onPauseLoop = vm::pauseMatchLoop,
                                            onResumeLoop = vm::resumeMatchLoop,
                                            onMakeLiveSub = vm::makeLiveSub,
                                            onMakeLiveSubById = vm::makeLiveSubById,
                                            onChangeLiveMentality = vm::changeLiveMentality,
                                            onChangeLiveFormation = vm::changeLiveFormation,
                                            onChangeLivePressing = vm::changeLivePressing,
                                            onTogglePause = vm::toggleMatchPause,
                                            onTouchlineShout = vm::applyTouchlineShout,
                                            onIndividualTalk = vm::applyIndividualTalk,
                                            onDismissForcedPause = vm::resumeMatchLoop,
                                            onSubTired = vm::subTiredAtHalftime,
                                            onHalftimeTalk = vm::applyHalftimeTalk,
                                            onAnswerPress = vm::answerPressQuestion,
                                            onFinishHome = vm::finishMatchAndReturnHome,
                                            onFinishTable = vm::finishMatchAndViewTable,
                                            onSetHighlightMode = vm::setHighlightMode,
                                            onReplayLastHighlight = vm::replayLastHighlight,
                                            onChangeLiveTempo = vm::changeLiveTempo,
                                            onChangeLiveWidth = vm::changeLiveWidth,
                                            onToggleLiveTimeWasting = vm::toggleLiveTimeWasting,
                                            onPreMatchTalk = vm::applyPreMatchTeamTalk,
                                            onAnswerPrePress = vm::answerPreMatchPressQuestion,
                                        )
                                    } else {
                                        HomeScreen(
                                            game = activeGame,
                                            onContinue = vm::continueGame,
                                            onPlayMatch = vm::openMatchPreview,
                                            onOpenInbox = { vm.navigateTo(AppScreen.INBOX) },
                                            onOpenSquad = { vm.navigateTo(AppScreen.SQUAD) },
                                            onOpenStandings = { vm.navigateTo(AppScreen.STANDINGS) },
                                            onNextSeason = vm::startNextSeason,
                                            onNewCareer = { vm.openNewClubPicker() },
                                            slotsCount = uiState.saveSlots.size,
                                            onOpenLoadSlots = vm::openSaveSlots,
                                            onOpenClubHub = { vm.navigateTo(AppScreen.CLUB_HUB) },
                                        )
                                    }
                                }
                                AppScreen.CLUB_SELECT -> Unit
                            }
                        }
                    }
                }
            }
        }

        if (uiState.showSaveSlotsOverlay) {
            SaveSlotsOverlay(
                slots = uiState.saveSlots,
                activeSlotIndex = uiState.activeSlotIndex,
                activeGame = uiState.game,
                onLoadSlot = vm::loadCareerSlot,
                onStartNewInSlot = { slotIdx -> vm.openNewClubPicker(targetSlot = slotIdx) },
                onDeleteSlot = vm::deleteCareerSlot,
                onExportJson = vm::exportActiveSaveJson,
                onImportJson = vm::importSaveFromJson,
                onRepairDataQuality = vm::repairDataQuality,
                onDismiss = vm::closeSaveSlots,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        ) { data ->
            Snackbar(
                containerColor = CardSurface,
                contentColor = PitchEmerald,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(1.dp, PitchEmerald.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
            ) {
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun ManagerNavRail(
    game: GameState,
    currentScreen: AppScreen,
    slotsCount: Int,
    onNavigate: (AppScreen) -> Unit,
    onOpenLoadSlots: () -> Unit,
    onChangeClub: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(148.dp)
            .fillMaxHeight()
            .background(MidnightPitch.copy(alpha = 0.97f))
            .border(width = 1.dp, color = CardStroke.copy(alpha = 0.5f))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Club Crest & Brand
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ClubCrestOrLogo(
                clubIndex = game.myTeam.id,
                clubColorHex = game.myTeam.colorHex,
                clubName = game.myTeam.club,
                logoUrl = game.myTeam.logoUrl,
                size = 44.dp,
            )
            Text(
                text = "مدرب 26",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = PitchEmerald,
            )
        }

        // Grouped FM Navigation Sections (Scrollable for compact landscape heights)
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
        ) {
            // Phase 1 Master Spec: 6 Main Sections ONLY
            NavSectionLabel("الأقسام الرئيسية")
            NavRailItem(
                label = "الرئيسية",
                selected = currentScreen == AppScreen.HOME,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                onClick = { onNavigate(AppScreen.HOME) },
                testTag = "nav_home",
            )
            NavRailItem(
                label = "الفريق",
                selected = currentScreen in listOf(AppScreen.SQUAD, AppScreen.PLAYERS, AppScreen.PLAYER_PROFILE, AppScreen.YOUTH),
                selectedIcon = Icons.Filled.Groups,
                unselectedIcon = Icons.Outlined.Groups,
                badgeCount = game.readyToPromoteCount,
                badgeUrgent = false,
                onClick = { onNavigate(AppScreen.SQUAD) },
                testTag = "nav_squad",
            )
            NavRailItem(
                label = "المباريات",
                selected = currentScreen == AppScreen.MATCH,
                selectedIcon = Icons.Filled.SportsSoccer,
                unselectedIcon = Icons.Outlined.SportsSoccer,
                onClick = { onNavigate(AppScreen.MATCH) },
                testTag = "nav_match",
            )
            NavRailItem(
                label = "الانتقالات",
                selected = currentScreen == AppScreen.TRANSFERS,
                selectedIcon = Icons.Filled.Storefront,
                unselectedIcon = Icons.Outlined.Storefront,
                badgeCount = game.pendingOffersCount,
                badgeUrgent = game.pendingOffersCount > 0,
                onClick = { onNavigate(AppScreen.TRANSFERS) },
                testTag = "nav_transfers",
            )
            NavRailItem(
                label = "البطولات",
                selected = currentScreen in listOf(AppScreen.COMPETITIONS, AppScreen.STANDINGS, AppScreen.COMPETITION_PROFILE, AppScreen.NATIONAL_TEAM_PROFILE),
                selectedIcon = Icons.Filled.EmojiEvents,
                unselectedIcon = Icons.Outlined.EmojiEvents,
                badgeCount = if (game.competitions?.playoffPending == true) 1 else 0,
                badgeUrgent = true,
                onClick = { onNavigate(AppScreen.COMPETITIONS) },
                testTag = "nav_competitions",
            )
            NavRailItem(
                label = "النادي",
                selected = currentScreen in listOf(AppScreen.CLUB_HUB, AppScreen.INBOX, AppScreen.CLUB_PROFILE),
                selectedIcon = Icons.Filled.AccountBalance,
                unselectedIcon = Icons.Outlined.AccountBalance,
                badgeCount = game.unreadInboxCount + (game.clubMgmt?.objectives?.count { it.completed && !it.claimed } ?: 0),
                badgeUrgent = game.pendingActionInboxCount > 0,
                onClick = { onNavigate(AppScreen.CLUB_HUB) },
                testTag = "nav_club_hub",
            )
            NavRailItem(
                label = "بحث شامل",
                selected = currentScreen == AppScreen.GLOBAL_SEARCH,
                selectedIcon = Icons.Default.Search,
                unselectedIcon = Icons.Default.Search,
                onClick = { onNavigate(AppScreen.GLOBAL_SEARCH) },
                testTag = "nav_global_search",
            )
        }

        // Load / Switch Club (9 slots) + New Club
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VoidNavy.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenLoadSlots)
                    .testTag("nav_load_club"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = "تحميل النادي",
                        tint = ChampionGold,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "تحميل ($slotsCount/9)",
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampionGold,
                        maxLines = 1,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VoidNavy.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, CardStroke),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onChangeClub)
                    .testTag("nav_change_club"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "درب نادي جديد",
                        tint = TextSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "نادي جديد",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun NavSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = TextSecondary.copy(alpha = 0.72f),
        modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 1.dp),
    )
}

@Composable
private fun NavRailItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    badgeCount: Int = 0,
    badgeUrgent: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) PitchEmeraldDark else Color.Transparent,
        border = BorderStroke(
            width = if (selected) 1.dp else 0.dp,
            color = if (selected) PitchEmerald.copy(alpha = 0.7f) else Color.Transparent,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (selected) selectedIcon else unselectedIcon,
                    contentDescription = label,
                    tint = if (selected) PitchEmerald else TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) Color.White else TextSecondary,
                    maxLines = 1,
                )
            }
            if (badgeCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(19.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (badgeUrgent) com.example.ui.theme.AlertCrimson else PitchEmerald),
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (badgeUrgent) Color.White else VoidNavy,
                    )
                }
            }
        }
    }
}

@Composable
private fun ManagerTopBar(
    game: GameState,
    currentScreen: AppScreen,
    onPrimaryAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .background(MidnightPitch.copy(alpha = 0.90f))
            .border(width = 1.dp, color = CardStroke.copy(alpha = 0.45f))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = game.myTeam.club,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text("•", color = TextSecondary)
            Text(
                text = "م${game.season} ي${game.currentDay} — ج${minOf(game.round + 1, game.totalRounds)}/${game.totalRounds}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
            )
            Text("•", color = TextSecondary)
            Text(
                text = "${game.money} مليون",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = ChampionGold,
            )
        }

        if (currentScreen != AppScreen.MATCH && !game.isFired) {
            val hasPending = game.pendingActionInboxCount > 0
            val buttonLabel = when {
                game.isSeasonFinished -> "موسم جديد"
                hasPending -> "قرار مطلوب (${game.pendingActionInboxCount})"
                game.isMatchDay -> "العب الماتش"
                else -> "استمرار"
            }
            val buttonColor = when {
                game.isSeasonFinished -> ChampionGold
                hasPending -> com.example.ui.theme.AlertCrimson
                game.isMatchDay -> PitchEmeraldDeep
                else -> com.example.ui.theme.BroadcastCyan
            }
            val textColor = if (game.isSeasonFinished || (!hasPending && !game.isMatchDay)) VoidNavy else Color.White
            Button(
                onClick = onPrimaryAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = buttonColor,
                    contentColor = textColor,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("topbar_action_button"),
            ) {
                Icon(
                    imageVector = when {
                        hasPending -> Icons.Default.PriorityHigh
                        game.isMatchDay || game.isSeasonFinished -> Icons.Default.SportsSoccer
                        else -> Icons.Default.FastForward
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SectionSubNavBar(
    items: List<Triple<String, AppScreen, String>>,
    current: AppScreen,
    onSelect: (AppScreen) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MidnightPitch.copy(alpha = 0.88f))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (label, screen, tag) ->
            val active = screen == current
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (active) PitchEmeraldDark else CardSurface,
                border = BorderStroke(1.dp, if (active) PitchEmerald else CardStroke),
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(screen) }
                    .testTag(tag),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) PitchEmerald else TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

