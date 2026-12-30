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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.MoreHoriz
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.screens.SquadPlannerScreen
import com.example.ui.screens.SquadScreen
import com.example.ui.screens.StandingsScreen
import com.example.ui.screens.TransfersScreen
import com.example.ui.screens.YouthAcademyScreen
import com.example.ui.screens.start.StartFlowScreen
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
        (uiState.currentScreen == AppScreen.START_MENU && uiState.wizard.step > 0) ||
        (uiState.currentScreen == AppScreen.CLUB_SELECT) ||
        (uiState.currentScreen != AppScreen.HOME && uiState.currentScreen != AppScreen.START_MENU)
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
        val lastCareerMeta = remember(uiState.saveSlots) {
            uiState.saveSlots.maxByOrNull { it.lastSavedAt }
        }
        if (uiState.currentScreen == AppScreen.START_MENU ||
            (uiState.currentScreen != AppScreen.CLUB_SELECT && activeGame == null)
        ) {
            StartFlowScreen(
                wizard = uiState.wizard,
                lastCareerMeta = lastCareerMeta,
                slotsCount = uiState.saveSlots.size,
                managerProfiles = uiState.managerProfiles,
                onContinueLastCareer = vm::continueLastCareer,
                onOpenLoadGame = vm::openSaveSlots,
                onOpenNewGameWizard = vm::openNewGameWizard,
                onOpenLiveApiPicker = vm::openLiveApiPicker,
                onWizardBack = vm::wizardBack,
                onWizardNext = vm::wizardNext,
                onToggleCountry = vm::toggleWizardCountry,
                onCountrySearchChange = vm::setWizardCountrySearch,
                onContinentFilterChange = vm::setWizardContinentFilter,
                onSelectActiveCountry = vm::selectWizardActiveCountry,
                onSelectDivision = vm::selectWizardDivision,
                onSelectClub = vm::selectWizardClub,
                onSelectManager = vm::selectWizardManager,
                onToggleCreateManagerForm = vm::toggleWizardCreateManagerForm,
                onDraftManagerChange = vm::updateDraftManager,
                onSaveDraftManager = vm::saveDraftManager,
                onDeleteManagerProfile = vm::deleteManagerProfile,
                onStartCareerFromWizard = vm::startCareerFromWizard,
            )
        } else if (uiState.currentScreen == AppScreen.CLUB_SELECT) {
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
        } else if (inActiveLiveMatch && liveMatch != null && activeGame != null) {
            MatchScreen(
                session = liveMatch,
                myPlayers = activeGame.myTeam.players,
                game = activeGame,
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
        } else if (activeGame != null) {
            // Persistent Manager Shell (Landscape RTL: Side Nav Rail on RIGHT + Top Status Bar + Main Content)
            Box(modifier = Modifier.fillMaxSize()) {
                AtmosphericBackdrop(
                    drawableRes = R.drawable.img_tactics_board_1798277260440,
                    contentDescription = "خلفية مكتب المدرب",
                    scrimAlpha = 0.86f,
                )

                var showMoreDialog by remember { mutableStateOf(false) }
                var showHolidayDialog by remember { mutableStateOf(false) }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isPhone = maxWidth < 600.dp

                    @Composable
                    fun MainContentArea(modifier: Modifier = Modifier) {
                        Column(modifier = modifier) {
                            ManagerTopBar(
                                game = activeGame,
                                currentScreen = uiState.currentScreen,
                                compact = isPhone,
                                onPrimaryAction = vm::continueGame,
                            )

                            // Phase 1: Compact sub-section switcher under the 6 main sections
                            when (uiState.currentScreen) {
                                AppScreen.SQUAD, AppScreen.PLAYERS, AppScreen.YOUTH, AppScreen.SQUAD_PLANNER -> SectionSubNavBar(
                                    items = listOf(
                                        Triple("التكتيك", AppScreen.SQUAD, "subtab_squad"),
                                        Triple("اللاعبون", AppScreen.PLAYERS, "subtab_players"),
                                        Triple("الناشئون (${activeGame.youthSquad.size})", AppScreen.YOUTH, "subtab_youth"),
                                        Triple("مخطط التشكيلة", AppScreen.SQUAD_PLANNER, "subtab_squad_planner"),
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
                                    AppScreen.START_MENU -> Unit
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
                                        onOpenHolidayMode = { showHolidayDialog = true },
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
                                        onSetPlayerTrainingIntensity = vm::setPlayerTrainingIntensity,
                                        onGivePlayerRestDays = vm::givePlayerRestDays,
                                        onToggleOppInstruction = vm::toggleOppositionInstruction,
                                        onAutoTargetTopThreeOpp = vm::autoTargetTopThreeOpponents,
                                        onClearOppInstructions = vm::clearOppositionInstructions,
                                        onUpdateMatchPlan = vm::updateMatchPlan,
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
                                    AppScreen.SQUAD_PLANNER -> SquadPlannerScreen(
                                        game = activeGame,
                                        onOpenPlayerProfile = vm::openPlayerProfile,
                                        onSearchMarketForGroup = vm::openTransfersForGroup,
                                        onOpenYouthAcademy = { vm.navigateTo(AppScreen.YOUTH) },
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
                                        onAutoFillRegistration = vm::autoFillCompRegistration,
                                        onApplyWorkPermit = vm::applyForWorkPermit,
                                        onPostponeCalendarMatch = vm::postponeCalendarMatch,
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
                                        onUpdateDelegation = vm::updateDelegation,
                                        onRunAssistantNow = vm::runAssistantDelegationNow,
                                        onRequestVisionSupport = vm::requestBoardVisionSupport,
                                        onConveneStaffMeeting = vm::conveneStaffMeeting,
                                        onResolveStaffRecommendation = vm::resolveStaffRecommendation,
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
                                                game = activeGame,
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
                                                onOpenHolidayMode = { showHolidayDialog = true },
                                            )
                                        }
                                    }
                                    AppScreen.CLUB_SELECT -> Unit
                                }
                            }
                        }
                    }

                    if (isPhone) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            MainContentArea(modifier = Modifier.weight(1f).fillMaxWidth())
                            PhoneBottomNavBar(
                                game = activeGame,
                                currentScreen = uiState.currentScreen,
                                onNavigate = vm::navigateTo,
                                onOpenMore = { showMoreDialog = true },
                            )
                        }
                    } else {
                        // Tablet / Landscape wide layout: untouched side Navigation Rail on RIGHT
                        Row(modifier = Modifier.fillMaxSize()) {
                            ManagerNavRail(
                                game = activeGame,
                                currentScreen = uiState.currentScreen,
                                slotsCount = uiState.saveSlots.size,
                                onNavigate = vm::navigateTo,
                                onOpenLoadSlots = vm::openSaveSlots,
                                onChangeClub = { vm.openNewClubPicker() },
                            )
                            MainContentArea(modifier = Modifier.weight(1f).fillMaxHeight())
                        }
                    }

                    if (showMoreDialog && isPhone) {
                        PhoneMoreMenuDialog(
                            game = activeGame,
                            slotsCount = uiState.saveSlots.size,
                            onNavigate = {
                                showMoreDialog = false
                                vm.navigateTo(it)
                            },
                            onOpenLoadSlots = {
                                showMoreDialog = false
                                vm.openSaveSlots()
                            },
                            onChangeClub = {
                                showMoreDialog = false
                                vm.openNewClubPicker()
                            },
                            onDismiss = { showMoreDialog = false },
                        )
                    }
                    if (showHolidayDialog) {
                        com.example.ui.screens.HolidayModeDialog(
                            game = activeGame,
                            onRunHoliday = { cfg -> vm.runHolidayMode(cfg) },
                            onDismiss = { showHolidayDialog = false },
                        )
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
                onSyncLiveLeague = vm::syncActiveLeagueFromLiveSource,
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
                selected = currentScreen in listOf(AppScreen.SQUAD, AppScreen.PLAYERS, AppScreen.PLAYER_PROFILE, AppScreen.YOUTH, AppScreen.SQUAD_PLANNER),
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
private fun PhoneBottomNavBar(
    game: GameState,
    currentScreen: AppScreen,
    onNavigate: (AppScreen) -> Unit,
    onOpenMore: () -> Unit,
) {
    val moreActive = currentScreen in listOf(
        AppScreen.MATCH, AppScreen.PLAYERS, AppScreen.PLAYER_PROFILE, AppScreen.YOUTH, AppScreen.SQUAD_PLANNER,
        AppScreen.CLUB_HUB, AppScreen.INBOX, AppScreen.GLOBAL_SEARCH, AppScreen.CLUB_PROFILE,
        AppScreen.COMPETITION_PROFILE, AppScreen.NATIONAL_TEAM_PROFILE,
    )
    Surface(
        color = MidnightPitch.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, CardStroke.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().testTag("phone_bottom_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            PhoneBottomItem("الرئيسية", Icons.Filled.Home, currentScreen == AppScreen.HOME, "bnav_home", Modifier.weight(1f)) {
                onNavigate(AppScreen.HOME)
            }
            PhoneBottomItem("الفريق", Icons.Filled.Groups, currentScreen == AppScreen.SQUAD, "bnav_squad", Modifier.weight(1f)) {
                onNavigate(AppScreen.SQUAD)
            }
            PhoneBottomItem("المسابقات", Icons.Filled.EmojiEvents, currentScreen == AppScreen.COMPETITIONS, "bnav_competitions", Modifier.weight(1f)) {
                onNavigate(AppScreen.COMPETITIONS)
            }
            PhoneBottomItem(
                label = "السوق",
                icon = Icons.Filled.Storefront,
                selected = currentScreen == AppScreen.TRANSFERS,
                tag = "bnav_transfers",
                modifier = Modifier.weight(1f),
                hasBadge = game.pendingOffersCount > 0,
            ) {
                onNavigate(AppScreen.TRANSFERS)
            }
            PhoneBottomItem("الترتيب", Icons.Filled.Leaderboard, currentScreen == AppScreen.STANDINGS, "bnav_standings", Modifier.weight(1f)) {
                onNavigate(AppScreen.STANDINGS)
            }
            PhoneBottomItem(
                label = "المزيد",
                icon = Icons.Filled.MoreHoriz,
                selected = moreActive,
                tag = "bnav_more",
                modifier = Modifier.weight(1f),
                hasBadge = game.unreadInboxCount > 0,
                onClick = onOpenMore,
            )
        }
    }
}

@Composable
private fun PhoneBottomItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    hasBadge: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 4.dp, horizontal = 1.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) PitchEmeraldDark else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) PitchEmerald else TextSecondary,
                modifier = Modifier.size(20.dp),
            )
            if (hasBadge) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(4.dp))
                        .background(com.example.ui.theme.AlertCrimson),
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontFamily = ReadexProFontFamily,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PhoneMoreMenuDialog(
    game: GameState,
    slotsCount: Int,
    onNavigate: (AppScreen) -> Unit,
    onOpenLoadSlots: () -> Unit,
    onChangeClub: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("المزيد من الأقسام", style = MaterialTheme.typography.titleMedium, color = PitchEmerald) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MoreMenuRow("المباريات", Icons.Filled.SportsSoccer, "more_match") { onNavigate(AppScreen.MATCH) }
                MoreMenuRow("اللاعبون", Icons.Filled.Groups, "more_players") { onNavigate(AppScreen.PLAYERS) }
                MoreMenuRow("الناشئون (${game.youthSquad.size})", Icons.Filled.School, "more_youth") { onNavigate(AppScreen.YOUTH) }
                MoreMenuRow("مخطط التشكيلة", Icons.Filled.Groups, "more_squad_planner") { onNavigate(AppScreen.SQUAD_PLANNER) }
                MoreMenuRow("إدارة النادي", Icons.Filled.AccountBalance, "more_club_hub") { onNavigate(AppScreen.CLUB_HUB) }
                MoreMenuRow(
                    if (game.unreadInboxCount > 0) "البريد (${game.unreadInboxCount})" else "البريد",
                    Icons.Filled.Email,
                    "more_inbox",
                ) { onNavigate(AppScreen.INBOX) }
                MoreMenuRow("بحث شامل", Icons.Default.Search, "more_search") { onNavigate(AppScreen.GLOBAL_SEARCH) }
                MoreMenuRow("تحميل النادي ($slotsCount/9)", Icons.Default.FolderOpen, "more_load_slots", accent = ChampionGold, onClick = onOpenLoadSlots)
                MoreMenuRow("تغيير النادي / نادي جديد", Icons.Default.SwapHoriz, "more_change_club", onClick = onChangeClub)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("إغلاق", color = TextSecondary)
            }
        },
    )
}

@Composable
private fun MoreMenuRow(
    label: String,
    icon: ImageVector,
    tag: String,
    accent: Color = TextPrimary,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VoidNavy.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, CardStroke),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ManagerTopBar(
    game: GameState,
    currentScreen: AppScreen,
    compact: Boolean = false,
    onPrimaryAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .background(MidnightPitch.copy(alpha = 0.92f))
            .border(width = 1.dp, color = CardStroke.copy(alpha = 0.45f))
            .padding(horizontal = if (compact) 10.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (compact) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = game.myTeam.club,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "م${game.season} ي${game.currentDay} • ج${minOf(game.round + 1, game.totalRounds)}/${game.totalRounds} • ${game.money}م",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampionGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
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
        }

        if (currentScreen != AppScreen.MATCH && !game.isFired) {
            val hasPending = game.pendingActionInboxCount > 0
            val buttonLabel = when {
                game.isSeasonFinished -> "موسم جديد"
                hasPending -> if (compact) "قرار (${game.pendingActionInboxCount})" else "قرار مطلوب (${game.pendingActionInboxCount})"
                game.isMatchDay -> "العب الماتش"
                else -> "متابعة"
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
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = if (compact) 12.dp else 16.dp, vertical = 0.dp),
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
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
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
                    modifier = Modifier.padding(horizontal = 14.dp),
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

