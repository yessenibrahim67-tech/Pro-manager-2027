package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.engine.ClubManagementEngine
import com.example.data.engine.CompetitionsEngine
import com.example.data.engine.DressingRoomEngine
import com.example.data.engine.EconomyEngine
import com.example.data.engine.GameConstants
import com.example.data.engine.GameEngine
import com.example.data.engine.LivingWorldEngine
import com.example.data.engine.MatchSimulationEngine
import com.example.data.engine.MedicalCentreEngine
import com.example.data.engine.RemoteTeamEntry
import com.example.data.engine.CareerBoardEngine
import com.example.data.engine.SquadDevelopmentEngine
import com.example.data.engine.StatsAwardsEngine
import com.example.data.model.NationalTeamJobOffer
import com.example.data.engine.TransferEngine
import com.example.data.engine.ValuationEngine
import com.example.data.engine.WorldCatalog
import com.example.data.engine.WorldTransferCatalog
import com.example.data.model.IndividualTrainingFocus
import com.example.data.model.StaffCandidate
import com.example.data.model.TrainingSessionType
import com.example.data.model.CareerSlotMeta
import com.example.data.model.ClubBidTerms
import com.example.data.model.DeepMarketListing
import com.example.data.model.GameState
import com.example.data.model.IndividualTalkType
import com.example.data.model.JobOffer
import com.example.data.model.LiveMatchSession
import com.example.data.model.LoanBuyOption
import com.example.data.model.MarketFilters
import com.example.data.model.MatchPhase
import com.example.data.model.NegotiationResult
import com.example.data.model.NegotiationSession
import com.example.data.model.NegotiationStage
import com.example.data.model.PlayerContractTerms
import com.example.data.model.RehabPlan
import com.example.data.model.SavedMarketFilter
import com.example.data.model.TacticsConfig
import com.example.data.model.TouchlineShoutType
import com.example.data.model.YouthFocus
import com.example.data.engine.AssistantAndPlanEngine
import com.example.data.engine.CalendarAndDrawsEngine
import com.example.data.engine.ClubVisionAndStaffEngine
import com.example.data.engine.ConfederationGuard
import com.example.data.engine.HolidayModeEngine
import com.example.data.engine.LeaguePyramidEngine
import com.example.data.engine.LoanAndRegistrationEngine
import com.example.data.engine.PlayableWorldRegistry
import com.example.data.engine.PositionSystemEngine
import com.example.data.engine.SeasonCalendarEngine
import com.example.data.model.CoachingLicence
import com.example.data.model.DelegationSettings
import com.example.data.model.HolidayConfig
import com.example.data.model.ManagerProfile
import com.example.data.model.ManagerStyle
import com.example.data.model.MatchPlanRule
import com.example.data.model.NewGameWizardState
import com.example.data.model.OppositionInstruction
import com.example.data.network.RealFootballApi
import com.example.data.storage.ManagerProfileRepository
import com.example.data.storage.SaveRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
    START_MENU,
    CLUB_SELECT,
    HOME,
    INBOX,
    SQUAD,
    PLAYERS,
    PLAYER_PROFILE,
    YOUTH,
    SQUAD_PLANNER,
    TRANSFERS,
    COMPETITIONS,
    CLUB_HUB,
    MATCH,
    STANDINGS,
    GLOBAL_SEARCH,
    CLUB_PROFILE,
    COMPETITION_PROFILE,
    NATIONAL_TEAM_PROFILE
}

enum class InboxFilter(val label: String) {
    ALL("الكل"),
    URGENT("مهمة"),
    BOARD("الإدارة"),
    SQUAD("الفريق والطبي"),
    MATCH("المباريات"),
}

enum class PlayersSortBy(val label: String) {
    NAME("اللاعب"),
    POS("المركز"),
    AGE("السن"),
    RATING("القوة"),
    FITNESS("اللياقة"),
    FORM("الفورمة"),
    GOALS("الأهداف"),
    VALUE("القيمة"),
}

enum class PlayersFilter(val label: String) {
    ALL("الكل"),
    U21("تحت 21"),
    INJURED("مصابين"),
    FAVORITES("المفضلين"),
    EXPIRING("عقد بيخلص"),
}

data class MainUiState(
    val currentScreen: AppScreen = AppScreen.START_MENU,
    val game: GameState? = null,
    val selectedClubIndex: Int = 0,
    val pickedPlayerIndex: Int = -1,
    val liveMatch: LiveMatchSession? = null,
    val standingsSubTab: Int = 0, // 0 = table, 1 = top scorers
    val toastMessage: String? = null,
    val showResetConfirm: Boolean = false,
    // FM-style Real-World Browser state
    val pickerMode: Int = 0, // 0=الأندية, 1=المنتخبات, 2=البطولات, 3=دوري سريع
    val selectedContinent: String = "أوروبا",
    val selectedLeagueSlug: String = "eng.1",
    val remoteTeams: List<RemoteTeamEntry> = emptyList(),
    val remoteSelectedIndex: Int = 0,
    val remoteLoading: Boolean = false,
    val remoteError: String? = null,
    val isLoadingRealCareer: Boolean = false,
    val realLoadProgress: Int = 0,
    val realLoadTotal: Int = 0,
    val realLoadStatus: String = "",
    // FM-style Players List & Profile state
    val playersSortBy: PlayersSortBy = PlayersSortBy.RATING,
    val playersSortAsc: Boolean = false,
    val playersSearch: String = "",
    val playersFilter: PlayersFilter = PlayersFilter.ALL,
    val selectedPlayerIndex: Int = 0,
    val comparePlayerIndex: Int = -1,
    val playerNote: String = "",
    // Phase 1 FM Inbox & Continue state
    val inboxFilter: InboxFilter = InboxFilter.ALL,
    val selectedInboxId: String? = null,
    // Phase 3 FM Youth Academy state
    val youthSubTab: Int = 0, // 0=فريق الشباب, 1=المعارون, 2=شباب الفريق الأول
    val selectedYouthId: String? = null,
    // Phase 4 FM Transfers & Scouts state
    val transfersSubTab: Int = 0, // 0=السوق, 1=الكشافة, 2=عروض البيع, 3=العقود والإعارات, 4=سجل العالم
    val marketSearch: String = "",
    val marketGroupFilter: String = "الكل",
    val marketFilters: MarketFilters = MarketFilters(),
    val selectedMarketPlayerId: String? = null,
    val lastNegotiationResult: NegotiationResult? = null,
    val activeNegotiation: NegotiationSession? = null,
    val transferHistoryFilter: Int = 0, // 0=الكل, 1=فريقي, 2=صفقات الذكاء الاصطناعي
    val isFetchingWorldLeague: Boolean = false,
    // Phase 5 FM Competitions & Multi-Tier state
    val competitionsSubTab: Int = 0, // 0=الكأس المحلي, 1=السوبر, 2=القارية, 3=الصعود والهبوط, 4=المنتخب
    // Phase 6 FM Club Hub & 9-slot Career Manager
    val clubSubTab: Int = 0, // 0=المالية والمنشآت, 1=الطاقم, 2=المهام والعروض, 3=التقويم والأرشيف
    val saveSlots: List<CareerSlotMeta> = emptyList(),
    val activeSlotIndex: Int = 0,
    val pendingTargetSlot: Int? = null,
    val showSaveSlotsOverlay: Boolean = false,
    // Phase 1 Clickable World & Global Search
    val selectedClubProfileId: String = "",
    val selectedCompetitionId: String = "comp:league",
    val selectedNationName: String = "",
    val navBackStack: List<AppScreen> = emptyList(),
    // Phase 0 Start Flow & Manager Profiles
    val wizard: NewGameWizardState = NewGameWizardState(),
    val managerProfiles: List<ManagerProfile> = emptyList(),
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val saveRepo = SaveRepository(application.applicationContext)
    private val profileRepo = ManagerProfileRepository(application.applicationContext)
    private val realApi = RealFootballApi()
    private var matchLoopJob: Job? = null
    private var leagueFetchJob: Job? = null
    private var careerLoadJob: Job? = null

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loadedBundle = withContext(Dispatchers.IO) {
                val s = saveRepo.listSlots()
                val idx = saveRepo.getActiveSlotIndex()
                val g = saveRepo.loadGame()
                val profiles = profileRepo.listProfiles()
                Triple(s to profiles, idx, g)
            }
            val slots = loadedBundle.first.first
            val profiles = loadedBundle.first.second
            val activeIdx = loadedBundle.second
            val loaded = loadedBundle.third
            if (loaded != null && _uiState.value.game == null) {
                val withInbox = GameEngine.ensureInitialInbox(loaded)
                val withAcademy = GameEngine.ensureInitialAcademy(withInbox)
                val withWorld = WorldTransferCatalog.ensureWorldClubs(withAcademy)
                val withOffers = GameEngine.ensureSampleOfferIfWindowOpen(withWorld)
                val withComps = CompetitionsEngine.ensureInitial(withOffers)
                val withClubMgmt = ClubManagementEngine.ensureInitial(withComps)
                val withEconomy = EconomyEngine.ensureEconomyInitialized(withClubMgmt, applyStartingBudget = false)
                val withLiving = LivingWorldEngine.ensureInitial(withEconomy)
                val withDressing = DressingRoomEngine.ensureInitial(withLiving)
                val withMedical = MedicalCentreEngine.ensureInitial(withDressing)
                val withSquadDev = SquadDevelopmentEngine.ensureInitial(withMedical)
                val withCareer = CareerBoardEngine.ensureInitial(withSquadDev)
                val withStats = StatsAwardsEngine.ensureInitial(withCareer)
                val withPyramid = com.example.data.engine.LeaguePyramidEngine.ensurePyramid(withStats)
                val withPhase3 = com.example.data.engine.CalendarAndDrawsEngine.ensurePhase3State(withPyramid)
                val withSeasonCal = com.example.data.engine.SeasonCalendarEngine.ensureCalendar(withPhase3)
                val withPositions = com.example.data.engine.PositionSystemEngine.migrateSavePositions(withSeasonCal)
                val migrated = ValuationEngine.recalculateSavePricing(withPositions)
                if (migrated.teams !== loaded.teams ||
                    migrated.inbox !== loaded.inbox ||
                    migrated.youthSquad !== loaded.youthSquad ||
                    migrated.worldClubs !== loaded.worldClubs ||
                    migrated.incomingOffers !== loaded.incomingOffers ||
                    migrated.competitions !== loaded.competitions ||
                    migrated.clubMgmt !== loaded.clubMgmt ||
                    migrated.prizeSchedule !== loaded.prizeSchedule ||
                    migrated.clubReputation != loaded.clubReputation ||
                    migrated.livingWorld !== loaded.livingWorld ||
                    migrated.dressingRoom !== loaded.dressingRoom ||
                    migrated.medicalCentre !== loaded.medicalCentre ||
                    migrated.squadDev !== loaded.squadDev ||
                    migrated.careerBoard !== loaded.careerBoard ||
                    migrated.statsAwards !== loaded.statsAwards ||
                    migrated.seasonCalendar !== loaded.seasonCalendar ||
                    migrated.pricingVersion != loaded.pricingVersion
                ) {
                    saveAsync(migrated, activeIdx)
                }
                val refreshedSlots = withContext(Dispatchers.IO) { saveRepo.listSlots() }
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.START_MENU,
                        game = migrated,
                        selectedClubIndex = migrated.myClubIndex,
                        selectedInboxId = migrated.inbox.firstOrNull()?.id,
                        selectedYouthId = migrated.youthSquad.firstOrNull()?.player?.id,
                        saveSlots = refreshedSlots,
                        activeSlotIndex = activeIdx,
                        managerProfiles = profiles,
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.START_MENU,
                        saveSlots = slots,
                        activeSlotIndex = activeIdx,
                        managerProfiles = profiles,
                    )
                }
            }
        }
    }

    private fun saveAsync(state: GameState, slotIndex: Int = _uiState.value.activeSlotIndex) {
        viewModelScope.launch(Dispatchers.IO) {
            saveRepo.saveToSlot(state, slotIndex)
            val refreshed = saveRepo.listSlots()
            _uiState.update { it.copy(saveSlots = refreshed, activeSlotIndex = slotIndex) }
        }
    }

    // ---- Real-World FM Browser ----

    fun setPickerMode(mode: Int) {
        _uiState.update { it.copy(pickerMode = mode, remoteError = null) }
        if (mode == 3) return
        val continents = when (mode) {
            1 -> WorldCatalog.NATION_LISTS.keys.toList()
            2 -> WorldCatalog.CUPS.keys.toList()
            else -> WorldCatalog.CLUB_LEAGUES.keys.toList()
        }
        val currentCont = _uiState.value.selectedContinent
        val targetCont = if (currentCont in continents) currentCont else continents.firstOrNull().orEmpty()
        setContinent(targetCont, modeOverride = mode)
    }

    fun setContinent(continent: String, modeOverride: Int? = null) {
        val mode = modeOverride ?: _uiState.value.pickerMode
        val defaultSlug = when (mode) {
            1 -> WorldCatalog.NATION_LISTS[continent].orEmpty()
            2 -> WorldCatalog.CUPS[continent]?.firstOrNull().orEmpty()
            else -> WorldCatalog.CLUB_LEAGUES[continent]?.firstOrNull().orEmpty()
        }
        _uiState.update { it.copy(selectedContinent = continent) }
        if (defaultSlug.isNotBlank()) {
            loadLeagueTeams(defaultSlug)
        }
    }

    fun loadLeagueTeams(slug: String) {
        leagueFetchJob?.cancel()
        _uiState.update {
            it.copy(
                selectedLeagueSlug = slug,
                remoteLoading = true,
                remoteError = null,
                remoteTeams = emptyList(),
                remoteSelectedIndex = 0,
            )
        }
        leagueFetchJob = viewModelScope.launch {
            val fetched = realApi.fetchLeagueTeams(slug)
            if (fetched.isEmpty()) {
                val fallback = buildOfflineClubsForSlug(slug)
                _uiState.update {
                    it.copy(
                        remoteLoading = false,
                        remoteTeams = fallback,
                        remoteSelectedIndex = 0,
                        remoteError = if (fallback.isNotEmpty()) {
                            "تعذر الاتصال الحي — تم عرض قائمة مدمجة محلية (غير مُتحقّق لموسم 2026/27)"
                        } else {
                            "تعذر تحميل فرق ${WorldCatalog.leagueName(slug)} دلوقتي. تأكد من الإنترنت أو جرّب دوري تاني أو دوري سريع."
                        },
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        remoteLoading = false,
                        remoteTeams = fetched,
                        remoteSelectedIndex = 0,
                        remoteError = null,
                    )
                }
            }
        }
    }

    private fun buildOfflineClubsForSlug(slug: String): List<RemoteTeamEntry> {
        val norm = slug.lowercase()
        return if (norm.startsWith("egy")) {
            GameConstants.CLUBS.mapIndexed { idx, name ->
                RemoteTeamEntry(id = "egy_offline_$idx", club = name, logoUrl = "")
            }
        } else {
            val continent = com.example.data.engine.ContinentalFormatEngine.continentForSlug(norm)
            com.example.data.engine.ContinentalFormatEngine.poolForContinent(continent)
                .mapIndexed { idx, entry ->
                    RemoteTeamEntry(id = "off_${continent}_$idx", club = entry.name, logoUrl = "")
                }
        }
    }

    fun selectRemoteTeam(index: Int) {
        _uiState.update {
            val safe = index.coerceIn(0, (it.remoteTeams.size - 1).coerceAtLeast(0))
            it.copy(remoteSelectedIndex = safe)
        }
    }

    fun startRealCareer(clubIndex: Int) {
        val state = _uiState.value
        if (state.isLoadingRealCareer) return
        val slug = state.selectedLeagueSlug
        val entries = state.remoteTeams
        if (clubIndex !in entries.indices) return

        matchLoopJob?.cancel()
        careerLoadJob?.cancel()
        _uiState.update {
            it.copy(
                isLoadingRealCareer = true,
                realLoadProgress = 0,
                realLoadTotal = entries.size.coerceAtMost(WorldCatalog.FORMATS[slug]?.first ?: 20),
                realLoadStatus = "جاري تجهيز فرق ${WorldCatalog.leagueName(slug)}...",
            )
        }
        careerLoadJob = viewModelScope.launch {
            val builtState = realApi.startRealCareer(slug, entries, clubIndex) { loaded, total, status ->
                _uiState.update {
                    it.copy(
                        realLoadProgress = loaded,
                        realLoadTotal = total,
                        realLoadStatus = status,
                    )
                }
            }
            if (builtState != null) {
                val targetSlot = state.pendingTargetSlot ?: withContext(Dispatchers.IO) { saveRepo.findFirstEmptySlot() }
                if (targetSlot == null) {
                    _uiState.update {
                        it.copy(
                            isLoadingRealCareer = false,
                            showSaveSlotsOverlay = true,
                            toastMessage = "وصلت للحد الأقصى (9 نوادي)! احذف مساحة عشان تدرب نادي جديد.",
                        )
                    }
                    return@launch
                }
                val readyState = ValuationEngine.recalculateSavePricing(
                    StatsAwardsEngine.ensureInitial(
                        CareerBoardEngine.ensureInitial(
                        SquadDevelopmentEngine.ensureInitial(
                        MedicalCentreEngine.ensureInitial(
                            DressingRoomEngine.ensureInitial(
                                LivingWorldEngine.ensureInitial(
                                    EconomyEngine.ensureEconomyInitialized(
                                        ClubManagementEngine.ensureInitial(
                                            CompetitionsEngine.ensureInitial(
                                                GameEngine.ensureSampleOfferIfWindowOpen(
                                                    WorldTransferCatalog.ensureWorldClubs(
                                                        GameEngine.ensureInitialAcademy(GameEngine.ensureInitialInbox(builtState))
                                                    )
                                                )
                                            )
                                        ),
                                        applyStartingBudget = true,
                                    )
                                )
                            )
                        )
                        )
                        )
                    ),
                    force = true,
                )
                saveAsync(readyState, targetSlot)
                _uiState.update {
                    it.copy(
                        isLoadingRealCareer = false,
                        game = readyState,
                        selectedClubIndex = readyState.myClubIndex,
                        activeSlotIndex = targetSlot,
                        pendingTargetSlot = null,
                        currentScreen = AppScreen.HOME,
                        selectedInboxId = readyState.inbox.firstOrNull()?.id,
                        selectedYouthId = readyState.youthSquad.firstOrNull()?.player?.id,
                        toastMessage = "تم بدء مسيرتك مع ${readyState.myTeam.club} في مساحة ${targetSlot + 1} — بالتوفيق يا كوتش!",
                    )
                }
            } else if (entries.firstOrNull()?.id?.startsWith("egy_offline_") == true || entries.firstOrNull()?.id?.startsWith("off_") == true) {
                val targetSlot = state.pendingTargetSlot ?: withContext(Dispatchers.IO) { saveRepo.findFirstEmptySlot() }
                if (targetSlot == null) {
                    _uiState.update {
                        it.copy(
                            isLoadingRealCareer = false,
                            showSaveSlotsOverlay = true,
                            toastMessage = "وصلت للحد الأقصى (9 نوادي)! احذف مساحة عشان تدرب نادي جديد.",
                        )
                    }
                    return@launch
                }
                val chosen = entries[clubIndex]
                val baseIdx = clubIndex % GameConstants.CLUBS.size
                val baseGame = GameEngine.newGame(baseIdx)
                val patchedTeams = baseGame.teams.mapIndexed { idx, team ->
                    val entry = entries.getOrNull(idx)
                    if (idx == baseIdx) team.copy(club = chosen.club)
                    else if (entry != null) team.copy(club = entry.club)
                    else team
                }
                val offlineReady = com.example.data.engine.SeasonCalendarEngine.ensureCalendar(
                    baseGame.copy(
                        teams = patchedTeams,
                        leagueSlug = slug,
                        leagueName = WorldCatalog.leagueName(slug),
                    )
                )
                saveAsync(offlineReady, targetSlot)
                _uiState.update {
                    it.copy(
                        isLoadingRealCareer = false,
                        game = offlineReady,
                        selectedClubIndex = offlineReady.myClubIndex,
                        activeSlotIndex = targetSlot,
                        pendingTargetSlot = null,
                        currentScreen = AppScreen.HOME,
                        selectedInboxId = offlineReady.inbox.firstOrNull()?.id,
                        selectedYouthId = offlineReady.youthSquad.firstOrNull()?.player?.id,
                        toastMessage = "تم بدء مسيرة محلية مع ${chosen.club} (بدون اتصال حي)",
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingRealCareer = false,
                        toastMessage = "مقدرناش نكمّل تحميل الدوري ده. جرّب تاني أو اختار دوري سريع.",
                    )
                }
            }
        }
    }

    // ---- Quick League Selection ----

    fun selectClubPreview(index: Int) {
        _uiState.update { it.copy(selectedClubIndex = index.coerceIn(GameConstants.CLUBS.indices)) }
    }

    fun startNewCareer(clubIndex: Int) {
        matchLoopJob?.cancel()
        viewModelScope.launch {
            val targetSlot = _uiState.value.pendingTargetSlot ?: withContext(Dispatchers.IO) { saveRepo.findFirstEmptySlot() }
            if (targetSlot == null) {
                _uiState.update {
                    it.copy(
                        showSaveSlotsOverlay = true,
                        toastMessage = "وصلت للحد الأقصى (9 نوادي)! احذف مساحة عشان تدرب نادي جديد.",
                    )
                }
                return@launch
            }
            val freshGame = GameEngine.newGame(clubIndex)
            saveAsync(freshGame, targetSlot)
            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.HOME,
                    game = freshGame,
                    selectedClubIndex = clubIndex,
                    activeSlotIndex = targetSlot,
                    pendingTargetSlot = null,
                    isLoadingRealCareer = false,
                    toastMessage = "تم اختيار ${freshGame.myTeam.club} في مساحة ${targetSlot + 1} — بالتوفيق يا كوتش!",
                )
            }
        }
    }

    fun openClubSelect() {
        matchLoopJob?.cancel()
        _uiState.update { it.copy(currentScreen = AppScreen.CLUB_SELECT, pickedPlayerIndex = -1) }
        val state = _uiState.value
        if (state.pickerMode != 3 && state.remoteTeams.isEmpty() && !state.remoteLoading) {
            loadLeagueTeams(state.selectedLeagueSlug)
        }
    }

    fun resumeSavedCareer() {
        if (_uiState.value.game == null) return
        _uiState.update { it.copy(currentScreen = AppScreen.HOME) }
    }

    fun navigateTo(screen: AppScreen) {
        if (screen == AppScreen.MATCH) {
            openMatchPreview()
            return
        }
        val activeMatch = _uiState.value.liveMatch
        if (activeMatch != null && (activeMatch.phase == MatchPhase.FIRST_HALF || activeMatch.phase == MatchPhase.SECOND_HALF || activeMatch.phase == MatchPhase.HALFTIME)) {
            return
        }
        if (screen == AppScreen.INBOX) {
            val game = _uiState.value.game
            val newestUnread = game?.inbox?.firstOrNull { !it.isRead } ?: game?.inbox?.firstOrNull()
            _uiState.update {
                it.copy(
                    currentScreen = screen,
                    pickedPlayerIndex = -1,
                    playerNote = "",
                    inboxFilter = if (game?.pendingActionInboxCount ?: 0 > 0) InboxFilter.URGENT else InboxFilter.ALL,
                    selectedInboxId = newestUnread?.id ?: it.selectedInboxId,
                )
            }
            return
        }
        _uiState.update { it.copy(currentScreen = screen, pickedPlayerIndex = -1, playerNote = "") }
    }

    fun handleBack(): Boolean {
        val state = _uiState.value
        if (state.showSaveSlotsOverlay) {
            _uiState.update { it.copy(showSaveSlotsOverlay = false) }
            return true
        }
        val activeMatch = state.liveMatch
        if (state.currentScreen == AppScreen.MATCH) {
            if (activeMatch?.phase == MatchPhase.PREVIEW || activeMatch?.phase == MatchPhase.FULL_TIME) {
                matchLoopJob?.cancel()
                _uiState.update { it.copy(currentScreen = AppScreen.HOME, liveMatch = null) }
                return true
            }
            return true
        }
        if (state.currentScreen == AppScreen.GLOBAL_SEARCH ||
            state.currentScreen == AppScreen.CLUB_PROFILE ||
            state.currentScreen == AppScreen.COMPETITION_PROFILE ||
            state.currentScreen == AppScreen.NATIONAL_TEAM_PROFILE
        ) {
            val prev = state.navBackStack.lastOrNull() ?: AppScreen.HOME
            _uiState.update {
                it.copy(
                    currentScreen = prev,
                    navBackStack = it.navBackStack.dropLast(1),
                )
            }
            return true
        }
        if (state.currentScreen == AppScreen.PLAYER_PROFILE) {
            val prev = state.navBackStack.lastOrNull() ?: AppScreen.PLAYERS
            _uiState.update {
                it.copy(
                    currentScreen = prev,
                    navBackStack = it.navBackStack.dropLast(1),
                    comparePlayerIndex = -1,
                    playerNote = "",
                )
            }
            return true
        }
        if (state.currentScreen == AppScreen.START_MENU) {
            if (state.wizard.step > 0) {
                wizardBack()
                return true
            }
            return false
        }
        if (state.currentScreen == AppScreen.CLUB_SELECT) {
            _uiState.update { it.copy(currentScreen = AppScreen.START_MENU) }
            return true
        }
        if (state.currentScreen != AppScreen.HOME && state.game != null) {
            _uiState.update { it.copy(currentScreen = AppScreen.HOME, pickedPlayerIndex = -1) }
            return true
        }
        return false
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun setStandingsSubTab(tab: Int) {
        _uiState.update { it.copy(standingsSubTab = tab) }
    }

    // ---- Phase 1 FM: Smart Continue & Interactive Inbox ----

    fun continueGame() {
        val game = _uiState.value.game ?: return
        if (game.isFired) return
        if (game.isSeasonFinished) {
            startNextSeason()
            return
        }
        if (game.pendingActionInboxCount > 0) {
            val urgentMsg = game.inbox.firstOrNull { it.requiresAction && it.resolvedLabel.isEmpty() }
            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.INBOX,
                    inboxFilter = InboxFilter.URGENT,
                    selectedInboxId = urgentMsg?.id,
                    toastMessage = "عندك قرار مهم في البريد قبل ما تكمل",
                )
            }
            return
        }
        if (game.isMatchDay) {
            openMatchPreview()
            return
        }
        val (updated, reason) = GameEngine.advanceDay(game)
        saveAsync(updated)
        val newUrgent = if (updated.pendingActionInboxCount > 0) {
            updated.inbox.firstOrNull { it.requiresAction && it.resolvedLabel.isEmpty() }
        } else null
        _uiState.update {
            it.copy(
                game = updated,
                selectedInboxId = newUrgent?.id ?: it.selectedInboxId,
                toastMessage = reason,
            )
        }
    }

    fun setInboxFilter(filter: InboxFilter) {
        _uiState.update { it.copy(inboxFilter = filter) }
    }

    fun selectInboxMessage(messageId: String) {
        val game = _uiState.value.game ?: return
        val updatedInbox = game.inbox.map { if (it.id == messageId) it.copy(isRead = true) else it }
        val updated = game.copy(inbox = updatedInbox)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, selectedInboxId = messageId) }
    }

    fun resolveInboxAction(messageId: String, actionId: String) {
        val game = _uiState.value.game ?: return
        val (updated, feedback) = GameEngine.resolveInboxAction(game, messageId, actionId)
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                toastMessage = feedback.ifBlank { null },
            )
        }
    }

    fun markAllInboxRead() {
        val game = _uiState.value.game ?: return
        val updated = game.copy(inbox = game.inbox.map { it.copy(isRead = true) })
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = "تم تعليم كل الرسايل كمقروءة") }
    }

    // ---- Players List & Full FM Player Profile ----

    fun setPlayersSort(sort: PlayersSortBy) {
        _uiState.update {
            if (it.playersSortBy == sort) {
                it.copy(playersSortAsc = !it.playersSortAsc)
            } else {
                val defaultAsc = sort == PlayersSortBy.NAME || sort == PlayersSortBy.POS || sort == PlayersSortBy.AGE
                it.copy(playersSortBy = sort, playersSortAsc = defaultAsc)
            }
        }
    }

    fun setPlayersSearch(query: String) {
        _uiState.update { it.copy(playersSearch = query) }
    }

    fun setPlayersFilter(filter: PlayersFilter) {
        _uiState.update { it.copy(playersFilter = filter) }
    }

    fun openPlayerProfile(playerIndex: Int) {
        val game = _uiState.value.game ?: return
        val safe = playerIndex.coerceIn(0, (game.myTeam.players.size - 1).coerceAtLeast(0))
        _uiState.update {
            it.copy(
                navBackStack = if (it.currentScreen != AppScreen.PLAYER_PROFILE) (it.navBackStack + it.currentScreen).takeLast(12) else it.navBackStack,
                selectedPlayerIndex = safe,
                currentScreen = AppScreen.PLAYER_PROFILE,
                comparePlayerIndex = -1,
                playerNote = "",
            )
        }
    }

    fun stepPlayerProfile(delta: Int) {
        val game = _uiState.value.game ?: return
        val count = game.myTeam.players.size
        if (count == 0) return
        val next = (_uiState.value.selectedPlayerIndex + delta + count) % count
        _uiState.update { it.copy(selectedPlayerIndex = next, comparePlayerIndex = -1, playerNote = "") }
    }

    fun toggleFavorite(playerIndex: Int) {
        updatePlayerAt(playerIndex) { p -> p.copy(isFavorite = !p.isFavorite) }?.let { updated ->
            val nowFav = updated.myTeam.players.getOrNull(playerIndex)?.isFavorite == true
            _uiState.update {
                it.copy(
                    game = updated,
                    playerNote = if (nowFav) "تمت إضافة اللاعب للمفضلين ⭐" else "تمت إزالة اللاعب من المفضلين",
                )
            }
        }
    }

    fun setShirtNumber(playerIndex: Int, number: Int) {
        val clamped = number.coerceIn(1, 99)
        updatePlayerAt(playerIndex) { p -> p.copy(shirtNumber = clamped) }?.let { updated ->
            _uiState.update {
                it.copy(
                    game = updated,
                    playerNote = "رقم القميص اتغير لـ #$clamped",
                )
            }
        }
    }

    fun renewContract(playerIndex: Int) {
        val game = _uiState.value.game ?: return
        val player = game.myTeam.players.getOrNull(playerIndex) ?: return
        if (player.contractYears >= 5) {
            _uiState.update { it.copy(playerNote = "العقد طويل بالفعل (${player.contractYears} سنين)") }
            return
        }
        val cost = (GameEngine.playerPrice(player) * 0.2).toInt().coerceAtLeast(1)
        if (game.money < cost) {
            _uiState.update { it.copy(playerNote = "الميزانية مش كفاية لتجديد العقد (محتاج $cost م)") }
            return
        }
        val newYears = (player.contractYears + 2).coerceAtMost(5)
        val updatedPlayers = game.myTeam.players.toMutableList().apply {
            this[playerIndex] = player.copy(contractYears = newYears)
        }
        val updatedTeams = game.teams.toMutableList().apply {
            this[game.myClubIndex] = game.myTeam.copy(players = updatedPlayers)
        }
        val updated = game.copy(teams = updatedTeams, money = game.money - cost)
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                playerNote = "تم تجديد عقد ${GameEngine.shortName(player.name)} لـ $newYears سنين (-$cost م)",
            )
        }
    }

    fun talkToPlayer(playerIndex: Int, delta: Float) {
        val game = _uiState.value.game ?: return
        val player = game.myTeam.players.getOrNull(playerIndex) ?: return
        val newForm = (player.form + delta).coerceIn(4.0f, 9.5f)
        val note = if (delta > 0) {
            "مدحت ${GameEngine.shortName(player.name)} — الروح المعنوية زادت!"
        } else {
            "انتقدت ${GameEngine.shortName(player.name)} — نتمنى رد فعل أقوى في الماتش الجاي."
        }
        updatePlayerAt(playerIndex) { p -> p.copy(form = newForm) }?.let { updated ->
            _uiState.update { it.copy(game = updated, playerNote = note) }
        }
    }

    fun setComparePlayer(index: Int) {
        _uiState.update { it.copy(comparePlayerIndex = index) }
    }

    private fun updatePlayerAt(index: Int, transform: (com.example.data.model.Player) -> com.example.data.model.Player): GameState? {
        val game = _uiState.value.game ?: return null
        val players = game.myTeam.players
        if (index !in players.indices) return null
        val updatedPlayers = players.toMutableList().apply { this[index] = transform(this[index]) }
        val updatedTeams = game.teams.toMutableList().apply { this[game.myClubIndex] = game.myTeam.copy(players = updatedPlayers) }
        val updated = game.copy(teams = updatedTeams)
        saveAsync(updated)
        return updated
    }

    // ---- Squad & Tactics ----

    fun onPlayerTapped(index: Int) {
        val state = _uiState.value
        val game = state.game ?: return
        val picked = state.pickedPlayerIndex
        if (picked < 0) {
            _uiState.update { it.copy(pickedPlayerIndex = index) }
        } else if (picked == index) {
            _uiState.update { it.copy(pickedPlayerIndex = -1) }
        } else {
            val swapped = GameEngine.swapPlayers(game, picked, index)
            saveAsync(swapped)
            val pA = game.myTeam.players[picked].name
            val pB = game.myTeam.players[index].name
            _uiState.update {
                it.copy(
                    game = swapped,
                    pickedPlayerIndex = -1,
                    toastMessage = "تبديل: ${GameEngine.shortName(pA)} ⇄ ${GameEngine.shortName(pB)}",
                )
            }
        }
    }

    fun setCaptain(playerName: String) {
        val game = _uiState.value.game ?: return
        val updated = DressingRoomEngine.onCaptainChanged(game, playerName)
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                toastMessage = "$playerName بقى قائد الفريق 🅒",
                playerNote = "$playerName بقى قائد الفريق 🅒",
            )
        }
    }

    fun setViceCaptain(playerName: String) {
        val game = _uiState.value.game ?: return
        val updated = DressingRoomEngine.setViceCaptain(game, playerName)
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                toastMessage = "تم تعيين $playerName نائباً للقائد 🥈",
            )
        }
    }

    fun createMentoringGroup(mentorId: String, menteeIds: List<String>, focus: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = DressingRoomEngine.createMentoringGroup(game, mentorId, menteeIds, focus)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun removeMentoringGroup(groupId: String) {
        val game = _uiState.value.game ?: return
        val updated = DressingRoomEngine.removeMentoringGroup(game, groupId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = "تم إنهاء مجموعة التوجيه") }
    }

    fun holdDressingRoomMeeting(tone: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = DressingRoomEngine.holdTeamMeeting(game, tone)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun addressDressingRoomUnrest(issueId: String, action: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = DressingRoomEngine.addressUnrest(game, issueId, action)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun setMedicalRehabPlan(playerId: String, plan: RehabPlan) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = MedicalCentreEngine.setRehabPlan(game, playerId, plan)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun rushPlayerBack(playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = MedicalCentreEngine.rushPlayerBack(game, playerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun restPlayerInMedical(playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = MedicalCentreEngine.restPlayerForRecovery(game, playerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun setFormation(index: Int) {
        val game = _uiState.value.game ?: return
        val safeIdx = index.coerceIn(GameConstants.FORMATIONS.indices)
        val changed = safeIdx != game.formationIndex
        val baseUpdated = game.copy(formationIndex = safeIdx)
        val updated = if (changed) {
            val ensured = SquadDevelopmentEngine.ensureInitial(baseUpdated)
            val dev = ensured.squadDev
            if (dev != null) {
                val droppedFam = (dev.tacticalFamiliarity - 7.5f).coerceAtLeast(38f)
                ensured.copy(
                    squadDev = dev.copy(
                        tacticalFamiliarity = droppedFam,
                        lastTrainingNote = "تغيير التشكيل إلى ${GameConstants.FORMATIONS[safeIdx].name} خفّض التأقلم التكتيكي مؤقتاً إلى ${droppedFam.toInt()}% — سيعود للنمو بالمباريات والتدريب.",
                    )
                )
            } else baseUpdated
        } else baseUpdated
        saveAsync(updated)
        val toast = if (changed) "تغيير التشكيل إلى ${GameConstants.FORMATIONS[safeIdx].name} (التأقلم التكتيكي تأثر مؤقتاً)" else null
        _uiState.update { it.copy(game = updated, toastMessage = toast) }
    }

    fun updateTactics(transform: (TacticsConfig) -> TacticsConfig) {
        val game = _uiState.value.game ?: return
        val updated = game.copy(tactics = transform(game.tactics))
        saveAsync(updated)
        _uiState.update { it.copy(game = updated) }
    }

    fun swapPlayers(idxA: Int, idxB: Int) {
        val game = _uiState.value.game ?: return
        if (idxA == idxB || idxA !in game.myTeam.players.indices || idxB !in game.myTeam.players.indices) return
        val updated = GameEngine.swapPlayers(game, idxA, idxB)
        saveAsync(updated)
        val nameA = GameEngine.shortName(updated.myTeam.players[idxA].name)
        val nameB = GameEngine.shortName(updated.myTeam.players[idxB].name)
        _uiState.update { it.copy(game = updated, pickedPlayerIndex = -1, toastMessage = "تم تبديل $nameA مكان $nameB") }
    }

    fun setSlotRole(slotIndex: Int, roleName: String) {
        val game = _uiState.value.game ?: return
        val newRoles = game.tactics.slotRoles.toMutableMap()
        newRoles[slotIndex] = roleName
        val updated = game.copy(tactics = game.tactics.copy(slotRoles = newRoles))
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = "دور اللاعب اتحدد: $roleName") }
    }

    fun setSlotDuty(slotIndex: Int, duty: String) {
        val game = _uiState.value.game ?: return
        val updated = SquadDevelopmentEngine.setSlotDuty(game, slotIndex, duty)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = "واجب المركز اتحدد: $duty") }
    }

    fun setWeeklyTrainingSession(dayIndex: Int, sessionType: TrainingSessionType) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = SquadDevelopmentEngine.setWeeklySession(game, dayIndex, sessionType)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun setIndividualTrainingFocus(playerId: String, focus: IndividualTrainingFocus) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = SquadDevelopmentEngine.setIndividualFocus(game, playerId, focus)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun startPlayerPositionTraining(playerId: String, targetPosCode: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = SquadDevelopmentEngine.startPositionTraining(game, playerId, targetPosCode)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun autoPickBalancedLineup() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.autoPickBalancedLineup(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, pickedPlayerIndex = -1, toastMessage = msg) }
    }

    fun correctPlayerPosition(
        playerId: String,
        newPrimaryPos: String,
        newSecondaryPositions: List<String>,
        newPreferredFoot: String,
        reportNote: String,
    ) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = com.example.data.engine.PositionSystemEngine.correctPlayerPosition(
            state = game,
            playerId = playerId,
            newPrimaryPos = newPrimaryPos,
            newSecondaryPositions = newSecondaryPositions,
            newPreferredFoot = newPreferredFoot,
            reportNote = reportNote,
        )
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, playerNote = msg, toastMessage = msg) }
    }

    fun runYouthReserveMatchNow() {
        val game = _uiState.value.game ?: return
        val ensured = SquadDevelopmentEngine.ensureInitial(game)
        val dev = ensured.squadDev ?: return
        val res = SquadDevelopmentEngine.simulateYouthMatch(ensured, ensured.round + 1)
        val updated = ensured.copy(squadDev = dev.copy(youthMatches = (listOf(res) + dev.youthMatches).take(16)))
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = "مباراة الرديف: ${res.myGoals}-${res.oppGoals} أمام ${res.opponentName}") }
    }

    fun saveTacticPreset(slot: String) {
        val game = _uiState.value.game ?: return
        val updated = GameEngine.savePreset(game, slot)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = "اتحفظت خطة $slot") }
    }

    fun loadTacticPreset(slot: String) {
        val game = _uiState.value.game ?: return
        val updated = GameEngine.loadPreset(game, slot)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = "اتحملت خطة $slot") }
    }

    // ---- Match Engine ----

    fun openMatchPreview() {
        val game = _uiState.value.game ?: return
        if (game.isSeasonFinished || game.isFired) {
            _uiState.update { it.copy(currentScreen = AppScreen.HOME) }
            return
        }
        val blockingMsg = CareerBoardEngine.blockingInboxDecision(game)
        if (blockingMsg != null) {
            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.INBOX,
                    selectedInboxId = blockingMsg.id,
                    inboxFilter = InboxFilter.URGENT,
                    toastMessage = "قرار عاجل مطلوب قبل خوض المباراة: ${blockingMsg.title}",
                )
            }
            return
        }
        val prepared = GameEngine.prepareLiveMatch(game) ?: return
        saveAsync(prepared.first)
        _uiState.update {
            it.copy(
                game = prepared.first,
                liveMatch = prepared.second,
                currentScreen = AppScreen.MATCH,
                pickedPlayerIndex = -1,
            )
        }
    }

    fun startKickoff() {
        val session = _uiState.value.liveMatch ?: return
        if (session.phase != MatchPhase.PREVIEW) return
        val started = session.copy(
            phase = MatchPhase.FIRST_HALF,
            eventIndex = 0,
            currentMinute = 1,
            stoppageMinutes = 0,
            stoppageElapsed = 0,
            isPaused = false,
            forcedPauseReason = null,
            lastGoalBanner = null,
            goalBannerTicksLeft = 0,
        )
        _uiState.update { it.copy(liveMatch = started) }
        runHalfLoop()
    }

    fun cycleMatchSpeed() {
        val session = _uiState.value.liveMatch ?: return
        val nextSpeed = when (session.speedMultiplier) {
            1 -> 2
            2 -> 4
            else -> 1
        }
        _uiState.update { it.copy(liveMatch = session.copy(speedMultiplier = nextSpeed)) }
    }

    fun toggleMatchPause() {
        val session = _uiState.value.liveMatch ?: return
        if (session.phase != MatchPhase.FIRST_HALF && session.phase != MatchPhase.SECOND_HALF) return
        if (session.isPaused) {
            resumeMatchLoop()
        } else {
            pauseMatchLoop()
        }
    }

    fun skipToHalfOrFullTime() {
        matchLoopJob?.cancel()
        var game = _uiState.value.game ?: return
        var session = _uiState.value.liveMatch ?: return
        val startPhase = session.phase
        if (startPhase != MatchPhase.FIRST_HALF && startPhase != MatchPhase.SECOND_HALF) return
        // Ensure skip resolves pending highlights & runs all remaining minutes cleanly
        session = session.copy(isPaused = false, forcedPauseReason = null)
        var safety = 0
        while ((session.phase == MatchPhase.FIRST_HALF || session.phase == MatchPhase.SECOND_HALF) && safety < 400) {
            safety++
            session = if (session.activeHighlight != null) {
                MatchSimulationEngine.commitHighlightOutcome(session, keepHighlightOpen = false)
                    .copy(isPaused = false, forcedPauseReason = null)
            } else {
                GameEngine.stepMatchMinute(game, session).copy(isPaused = false, forcedPauseReason = null)
            }
            if (session.phase == MatchPhase.HALFTIME && startPhase == MatchPhase.FIRST_HALF) break
            if (session.phase == MatchPhase.FULL_TIME) break
        }
        if (session.phase == MatchPhase.FULL_TIME) {
            val finalized = GameEngine.finalizeMatch(game, session)
            game = finalized.first
            session = finalized.second
            saveAsync(game)
        }
        _uiState.update { it.copy(game = game, liveMatch = session) }
    }

    private fun runHalfLoop() {
        matchLoopJob?.cancel()
        matchLoopJob = viewModelScope.launch {
            while (true) {
                val state = _uiState.value
                val session = state.liveMatch ?: break
                if (session.isPaused || (session.phase != MatchPhase.FIRST_HALF && session.phase != MatchPhase.SECOND_HALF)) {
                    break
                }
                val isHighlight = session.activeHighlight != null
                val baseDelay = when (session.speedMultiplier) {
                    4 -> if (isHighlight) 240L else 135L
                    2 -> if (isHighlight) 430L else 285L
                    else -> if (isHighlight) 720L else 560L
                }
                val delayMs = (baseDelay * session.highlightMode.delayMult).toLong().coerceAtLeast(95L)
                delay(delayMs)

                val currentState = _uiState.value
                val currentGame = currentState.game ?: break
                val currentSession = currentState.liveMatch ?: break
                if (currentSession.isPaused || (currentSession.phase != MatchPhase.FIRST_HALF && currentSession.phase != MatchPhase.SECOND_HALF)) {
                    break
                }

                val stepped = GameEngine.stepMatchMinute(currentGame, currentSession)
                if (stepped.phase == MatchPhase.FULL_TIME) {
                    val (updatedGame, finishedSession) = GameEngine.finalizeMatch(currentGame, stepped)
                    saveAsync(updatedGame)
                    _uiState.update { it.copy(game = updatedGame, liveMatch = finishedSession) }
                    break
                } else {
                    _uiState.update { it.copy(liveMatch = stepped) }
                    if (stepped.phase == MatchPhase.HALFTIME || stepped.isPaused) {
                        break
                    }
                }
            }
        }
    }

    fun subTiredAtHalftime() {
        val state = _uiState.value
        val game = state.game ?: return
        val session = state.liveMatch ?: return
        if (session.halftimeSubUsed || session.phase != MatchPhase.HALFTIME) return
        val tired = session.myLivePlayers
            .filter { it.isOnPitch && !it.redCard && it.group != "حارس" }
            .minByOrNull { it.stamina }
        val replacement = tired?.let { outP ->
            session.myLivePlayers.firstOrNull { !it.isOnPitch && !it.redCard && it.subbedOutAt < 0 && it.group == outP.group }
                ?: session.myLivePlayers.firstOrNull { !it.isOnPitch && !it.redCard && it.subbedOutAt < 0 }
        }
        if (tired != null && replacement != null) {
            val (updatedGame, updatedSession) = MatchSimulationEngine.executeLiveSubstitution(
                game, session, tired.playerId, replacement.playerId
            )
            saveAsync(updatedGame)
            _uiState.update { it.copy(game = updatedGame, liveMatch = updatedSession) }
        }
    }

    fun applyHalftimeTalk(talkIndex: Int) {
        val state = _uiState.value
        val game = state.game ?: return
        val session = state.liveMatch ?: return
        if (session.phase != MatchPhase.HALFTIME) return
        val updatedSession = GameEngine.applyHalftimeTalk(game, session, talkIndex)
        _uiState.update { it.copy(liveMatch = updatedSession) }
        runHalfLoop()
    }

    fun pauseMatchLoop() {
        matchLoopJob?.cancel()
        val session = _uiState.value.liveMatch ?: return
        if (session.phase == MatchPhase.FIRST_HALF || session.phase == MatchPhase.SECOND_HALF) {
            _uiState.update { it.copy(liveMatch = session.copy(isPaused = true)) }
        }
    }

    fun resumeMatchLoop() {
        val session = _uiState.value.liveMatch ?: return
        if (session.phase == MatchPhase.FIRST_HALF || session.phase == MatchPhase.SECOND_HALF) {
            _uiState.update {
                it.copy(
                    liveMatch = session.copy(
                        isPaused = false,
                        windowOpenThisPause = false,
                        forcedPauseReason = null,
                    )
                )
            }
            runHalfLoop()
        }
    }

    fun makeLiveSub(outStarterIdx: Int, inBenchIdx: Int) {
        val state = _uiState.value
        val game = state.game ?: return
        val session = state.liveMatch ?: return
        val (updatedGame, updatedSession) = GameEngine.makeLiveSub(game, session, outStarterIdx, inBenchIdx)
        saveAsync(updatedGame)
        _uiState.update { it.copy(game = updatedGame, liveMatch = updatedSession) }
    }

    fun makeLiveSubById(outPlayerId: String, inPlayerId: String) {
        val state = _uiState.value
        val game = state.game ?: return
        val session = state.liveMatch ?: return
        val (updatedGame, updatedSession) = MatchSimulationEngine.executeLiveSubstitution(
            game, session, outPlayerId, inPlayerId
        )
        saveAsync(updatedGame)
        _uiState.update { it.copy(game = updatedGame, liveMatch = updatedSession) }
    }

    fun changeLiveMentality(mentalityIndex: Int) {
        val state = _uiState.value
        val game = state.game ?: return
        val session = state.liveMatch ?: return
        val (updatedGame, updatedSession) = MatchSimulationEngine.applyLiveTacticChange(
            state = game, session = session, mentalityIndex = mentalityIndex
        )
        saveAsync(updatedGame)
        _uiState.update { it.copy(game = updatedGame, liveMatch = updatedSession) }
    }

    fun changeLiveFormation(formationIndex: Int) {
        val state = _uiState.value
        val game = state.game ?: return
        val session = state.liveMatch ?: return
        val (updatedGame, updatedSession) = MatchSimulationEngine.applyLiveTacticChange(
            state = game, session = session, formationIndex = formationIndex
        )
        saveAsync(updatedGame)
        _uiState.update { it.copy(game = updatedGame, liveMatch = updatedSession) }
    }

    fun changeLivePressing(pressingIndex: Int) {
        val state = _uiState.value
        val game = state.game ?: return
        val session = state.liveMatch ?: return
        val (updatedGame, updatedSession) = MatchSimulationEngine.applyLiveTacticChange(
            state = game, session = session, pressingIndex = pressingIndex
        )
        saveAsync(updatedGame)
        _uiState.update { it.copy(game = updatedGame, liveMatch = updatedSession) }
    }

    fun applyTouchlineShout(shout: TouchlineShoutType) {
        val session = _uiState.value.liveMatch ?: return
        val updated = MatchSimulationEngine.applyTouchlineShout(session, shout)
        _uiState.update { it.copy(liveMatch = updated) }
    }

    fun applyIndividualTalk(playerId: String, talkType: IndividualTalkType) {
        val session = _uiState.value.liveMatch ?: return
        val updated = MatchSimulationEngine.applyIndividualTalk(session, playerId, talkType)
        _uiState.update { it.copy(liveMatch = updated) }
    }

    fun answerPressQuestion(questionId: String, answerId: String) {
        val state = _uiState.value
        val game = state.game ?: return
        val session = state.liveMatch ?: return
        val (updatedGame, updatedSession) = GameEngine.answerPressQuestion(game, session, questionId, answerId)
        saveAsync(updatedGame)
        _uiState.update { it.copy(game = updatedGame, liveMatch = updatedSession) }
    }

    fun setHighlightMode(mode: com.example.data.model.HighlightMode) {
        val session = _uiState.value.liveMatch ?: return
        _uiState.update { it.copy(liveMatch = session.copy(highlightMode = mode)) }
    }

    fun replayLastHighlight() {
        val session = _uiState.value.liveMatch ?: return
        val replay = session.lastReplayHighlight ?: return
        if (session.phase != MatchPhase.FIRST_HALF && session.phase != MatchPhase.SECOND_HALF) return
        val updated = session.copy(
            activeHighlight = replay.copy(currentFrameIndex = 0, committed = true),
            isReplaying = true,
            isPaused = false,
            forcedPauseReason = null,
        )
        _uiState.update { it.copy(liveMatch = updated) }
        runHalfLoop()
    }

    fun changeLiveTempo(tempoIndex: Int) {
        val session = _uiState.value.liveMatch ?: return
        val safe = tempoIndex.coerceIn(0, 3)
        if (safe == session.liveTempoIndex) return
        val event = com.example.data.model.MatchEvent(
            minute = maxOf(1, session.currentMinute),
            stoppageMinute = session.stoppageElapsed,
            sideIndex = session.mySideIndex,
            playerName = "المدرب",
            kind = com.example.data.model.MatchEventKind.TACTIC,
            commentary = "⚡ تغيير الإيقاع: ${com.example.data.engine.MatchAtmosphereEngine.TEMPO_LABELS[safe]}",
        )
        _uiState.update { it.copy(liveMatch = session.copy(liveTempoIndex = safe, feed = listOf(event) + session.feed)) }
    }

    fun changeLiveWidth(widthIndex: Int) {
        val session = _uiState.value.liveMatch ?: return
        val safe = widthIndex.coerceIn(0, 2)
        if (safe == session.liveWidthIndex) return
        val event = com.example.data.model.MatchEvent(
            minute = maxOf(1, session.currentMinute),
            stoppageMinute = session.stoppageElapsed,
            sideIndex = session.mySideIndex,
            playerName = "المدرب",
            kind = com.example.data.model.MatchEventKind.TACTIC,
            commentary = "↔️ تغيير عرض الملعب: ${com.example.data.engine.MatchAtmosphereEngine.WIDTH_LABELS[safe]}",
        )
        _uiState.update { it.copy(liveMatch = session.copy(liveWidthIndex = safe, feed = listOf(event) + session.feed)) }
    }

    fun toggleLiveTimeWasting() {
        val session = _uiState.value.liveMatch ?: return
        val next = !session.liveTimeWasting
        val event = com.example.data.model.MatchEvent(
            minute = maxOf(1, session.currentMinute),
            stoppageMinute = session.stoppageElapsed,
            sideIndex = session.mySideIndex,
            playerName = "المدرب",
            kind = com.example.data.model.MatchEventKind.TACTIC,
            commentary = if (next) "⏱️ تفعيل إضاعة الوقت التكتيكية للحفاظ على النتيجة" else "⏱️ إلغاء إضاعة الوقت والعودة للعب السريع",
        )
        _uiState.update { it.copy(liveMatch = session.copy(liveTimeWasting = next, feed = listOf(event) + session.feed)) }
    }

    fun applyPreMatchTeamTalk(talkIndex: Int) {
        val session = _uiState.value.liveMatch ?: return
        if (session.phase != MatchPhase.PREVIEW) return
        val updated = com.example.data.engine.MatchAtmosphereEngine.applyPreMatchTeamTalk(session, talkIndex)
        _uiState.update { it.copy(liveMatch = updated) }
    }

    fun answerPreMatchPressQuestion(questionId: String, answerId: String) {
        val state = _uiState.value
        val game = state.game ?: return
        val session = state.liveMatch ?: return
        val qIdx = session.preMatchPressQuestions.indexOfFirst { it.id == questionId }
        if (qIdx < 0) return
        val q = session.preMatchPressQuestions[qIdx]
        if (q.chosenAnswerId.isNotEmpty()) return
        val ans = q.answers.firstOrNull { it.id == answerId } ?: return
        val updatedQs = session.preMatchPressQuestions.toMutableList().also {
            it[qIdx] = q.copy(chosenAnswerId = answerId)
        }
        val updatedGame = game.copy(
            morale = (game.morale + ans.moraleDelta).coerceIn(10, 100),
            trust = (game.trust + ans.trustDelta).coerceIn(10, 100),
        )
        val updatedSession = session.copy(
            preMatchPressQuestions = updatedQs,
            myTeamMoraleLive = (session.myTeamMoraleLive + ans.moraleDelta).coerceIn(15, 100),
        )
        saveAsync(updatedGame)
        _uiState.update { it.copy(game = updatedGame, liveMatch = updatedSession) }
    }

    fun finishMatchAndReturnHome() {
        matchLoopJob?.cancel()
        _uiState.update { it.copy(currentScreen = AppScreen.HOME, liveMatch = null) }
    }

    fun finishMatchAndViewTable() {
        matchLoopJob?.cancel()
        _uiState.update { it.copy(currentScreen = AppScreen.STANDINGS, liveMatch = null, standingsSubTab = 0) }
    }

    fun startNextSeason() {
        val game = _uiState.value.game ?: return
        val next = GameEngine.startNextSeason(game)
        saveAsync(next)
        _uiState.update {
            it.copy(
                game = next,
                currentScreen = AppScreen.HOME,
                selectedYouthId = next.youthSquad.firstOrNull()?.player?.id,
                toastMessage = "بدأ الموسم ${next.season}! وصلت دفعة ناشئين جديدة",
            )
        }
    }

    // ---- Phase 3 FM: Youth Academy Actions ----

    fun setYouthSubTab(tab: Int) {
        _uiState.update { it.copy(youthSubTab = tab) }
    }

    fun selectYouthPlayer(youthId: String) {
        _uiState.update { it.copy(selectedYouthId = youthId) }
    }

    fun upgradeAcademy() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.upgradeAcademy(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun setYouthFocus(focus: YouthFocus) {
        val game = _uiState.value.game ?: return
        val updated = GameEngine.setYouthFocus(game, focus)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = "تركيز الأكاديمية: ${focus.label}") }
    }

    fun promoteYouthPlayer(youthPlayerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.promoteYouthPlayer(game, youthPlayerId)
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                selectedYouthId = updated.youthSquad.firstOrNull()?.player?.id,
                toastMessage = msg,
            )
        }
    }

    fun loanOutYouthPlayer(youthPlayerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.loanOutYouthPlayer(game, youthPlayerId)
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                selectedYouthId = updated.youthSquad.firstOrNull()?.player?.id,
                toastMessage = msg,
            )
        }
    }

    fun releaseYouthPlayer(youthPlayerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.releaseYouthPlayer(game, youthPlayerId)
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                selectedYouthId = updated.youthSquad.firstOrNull()?.player?.id,
                toastMessage = msg,
            )
        }
    }

    fun loanOutSeniorPlayer(playerIndex: Int) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.loanOutSeniorPlayer(game, playerIndex)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun recallLoanedPlayer(playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.recallLoanedPlayer(game, playerId)
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                selectedYouthId = updated.youthSquad.firstOrNull()?.player?.id ?: it.selectedYouthId,
                toastMessage = msg,
            )
        }
    }

    // ---- Phase 4 FM: Transfers, Scouts & Deep Two-Stage Negotiations ----

    fun setTransfersSubTab(tab: Int) {
        _uiState.update { it.copy(transfersSubTab = tab) }
    }

    fun setMarketSearch(query: String) {
        _uiState.update { it.copy(marketSearch = query) }
    }

    fun setMarketGroupFilter(group: String) {
        _uiState.update {
            it.copy(
                marketGroupFilter = group,
                marketFilters = it.marketFilters.copy(groupFilter = group),
            )
        }
    }

    fun updateMarketFilters(transform: (MarketFilters) -> MarketFilters) {
        _uiState.update {
            val next = transform(it.marketFilters)
            it.copy(marketFilters = next, marketGroupFilter = next.groupFilter)
        }
    }

    fun setTransferHistoryFilter(filter: Int) {
        _uiState.update { it.copy(transferHistoryFilter = filter) }
    }

    fun selectMarketPlayer(playerId: String) {
        _uiState.update { it.copy(selectedMarketPlayerId = playerId) }
    }

    fun upgradeScouts() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.upgradeScouts(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun scoutMarketPlayer(playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.scoutPlayer(game, playerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun startScoutingAssignment(listing: DeepMarketListing) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = TransferEngine.startScoutingAssignment(game, listing)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun cancelScoutingAssignment(playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = TransferEngine.cancelScoutingAssignment(game, playerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun toggleShortlist(playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.toggleShortlist(game, playerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun openDeepNegotiation(listing: DeepMarketListing) {
        val game = _uiState.value.game ?: return
        val session = TransferEngine.openNegotiation(game, listing)
        _uiState.update { it.copy(activeNegotiation = session, lastNegotiationResult = null) }
    }

    fun closeNegotiation() {
        _uiState.update { it.copy(activeNegotiation = null, lastNegotiationResult = null) }
    }

    fun submitClubBid(terms: ClubBidTerms) {
        val game = _uiState.value.game ?: return
        val session = _uiState.value.activeNegotiation ?: return
        val (updatedGame, updatedSession) = TransferEngine.submitClubBid(game, session, terms)
        if (updatedGame !== game) saveAsync(updatedGame)
        _uiState.update { it.copy(game = updatedGame, activeNegotiation = updatedSession) }
    }

    fun acceptClubCounter() {
        val session = _uiState.value.activeNegotiation ?: return
        val updated = TransferEngine.acceptClubCounter(session)
        _uiState.update { it.copy(activeNegotiation = updated) }
    }

    fun submitPlayerContract(terms: PlayerContractTerms) {
        val game = _uiState.value.game ?: return
        val session = _uiState.value.activeNegotiation ?: return
        val (updatedGame, updatedSession) = TransferEngine.submitPlayerContract(game, session, terms)
        if (updatedGame !== game) saveAsync(updatedGame)
        _uiState.update {
            it.copy(
                game = updatedGame,
                activeNegotiation = updatedSession,
                toastMessage = if (updatedSession.stage == NegotiationStage.COMPLETED) updatedSession.dealSummaryNote else null,
            )
        }
    }

    fun acceptPlayerCounter() {
        val game = _uiState.value.game ?: return
        val session = _uiState.value.activeNegotiation ?: return
        val (updatedGame, updatedSession) = TransferEngine.acceptPlayerCounter(game, session)
        if (updatedGame !== game) saveAsync(updatedGame)
        _uiState.update {
            it.copy(
                game = updatedGame,
                activeNegotiation = updatedSession,
                toastMessage = if (updatedSession.stage == NegotiationStage.COMPLETED) updatedSession.dealSummaryNote else null,
            )
        }
    }

    fun exerciseInboundLoanBuy(playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = TransferEngine.exerciseInboundLoanBuy(game, playerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun returnInboundLoan(playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = TransferEngine.returnInboundLoan(game, playerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun fetchWorldLeagueIntoMarket(slug: String) {
        val game = _uiState.value.game ?: return
        if (_uiState.value.isFetchingWorldLeague) return
        _uiState.update { it.copy(isFetchingWorldLeague = true, toastMessage = "جاري جلب أندية ${WorldCatalog.leagueName(slug)}...") }
        viewModelScope.launch {
            val entries = realApi.fetchLeagueTeams(slug).take(12)
            if (entries.size < 2) {
                _uiState.update { it.copy(isFetchingWorldLeague = false, toastMessage = "تعذر تحميل ${WorldCatalog.leagueName(slug)} حالياً (تحقق من الإنترنت).") }
                return@launch
            }
            val built = realApi.startRealCareer(slug, entries, 0) { _, _, _ -> }
            if (built == null) {
                _uiState.update { it.copy(isFetchingWorldLeague = false, toastMessage = "تعذر تحميل قوائم الدوري.") }
                return@launch
            }
            val current = _uiState.value.game ?: game
            val (merged, added) = WorldTransferCatalog.mergeFetchedClubsIntoWorld(current, slug, built.teams)
            saveAsync(merged)
            _uiState.update {
                it.copy(
                    game = merged,
                    isFetchingWorldLeague = false,
                    toastMessage = if (added > 0) "تمت إضافة $added نادي حقيقي من ${WorldCatalog.leagueName(slug)} للسوق الدائم!" else "الأندية محمّلة مسبقاً في السوق.",
                )
            }
        }
    }

    fun submitTransferOffer(sellerClubId: Int, playerId: String, fee: Int, wage: Float, years: Int) {
        val game = _uiState.value.game ?: return
        val (updated, res) = GameEngine.negotiateTransfer(game, sellerClubId, playerId, fee, wage, years)
        if (res.success) saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                lastNegotiationResult = res,
                toastMessage = if (res.success) res.title else null,
            )
        }
    }

    fun clearNegotiationResult() {
        _uiState.update { it.copy(lastNegotiationResult = null) }
    }

    fun acceptIncomingOffer(offerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.acceptIncomingOffer(game, offerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun counterIncomingOffer(offerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.counterIncomingOffer(game, offerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun counterIncomingOfferCustom(offerId: String, customFeeMillions: Double) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.counterIncomingOffer(game, offerId, customFeeMillions = customFeeMillions)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun rejectIncomingOffer(offerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.rejectIncomingOffer(game, offerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg.ifBlank { null }) }
    }

    // ---- Player Transfer Listing, Loan Out & Saved Market Filters ----

    fun listPlayerForTransfer(playerId: String, askingPriceMillions: Double) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.listPlayerForTransfer(game, playerId, askingPriceMillions)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, playerNote = msg, toastMessage = msg) }
    }

    fun removePlayerFromTransferList(playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.removePlayerFromTransferList(game, playerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, playerNote = msg, toastMessage = msg) }
    }

    fun listPlayerForLoan(
        playerId: String,
        durationMatches: Int,
        wageSplitPct: Int,
        buyOption: LoanBuyOption,
        buyFeeMillions: Double,
        minPlayingTimePct: Int,
    ) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.listPlayerForLoan(
            game, playerId, durationMatches, wageSplitPct, buyOption, buyFeeMillions, minPlayingTimePct
        )
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, playerNote = msg, toastMessage = msg) }
    }

    fun cancelPlayerLoanListing(playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = GameEngine.cancelPlayerLoanListing(game, playerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, playerNote = msg, toastMessage = msg) }
    }

    fun saveCurrentMarketFilter(name: String) {
        val game = _uiState.value.game ?: return
        val clean = name.trim().ifBlank { "فلتر ${game.savedMarketFilters.size + 1}" }
        val sf = SavedMarketFilter(
            id = java.util.UUID.randomUUID().toString(),
            name = clean,
            filters = _uiState.value.marketFilters,
        )
        val updated = game.copy(savedMarketFilters = (listOf(sf) + game.savedMarketFilters).take(12))
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = "تم حفظ الفلتر: $clean") }
    }

    fun applySavedMarketFilter(filterId: String) {
        val game = _uiState.value.game ?: return
        val found = game.savedMarketFilters.firstOrNull { it.id == filterId } ?: return
        _uiState.update { it.copy(marketFilters = found.filters, toastMessage = "تم تطبيق فلتر: ${found.name}") }
    }

    fun deleteSavedMarketFilter(filterId: String) {
        val game = _uiState.value.game ?: return
        val updated = game.copy(savedMarketFilters = game.savedMarketFilters.filterNot { it.id == filterId })
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = "تم حذف الفلتر المحفوظ") }
    }

    // ---- Phase 5 FM: Competitions & Multi-Tier Actions ----

    fun setCompetitionsSubTab(tab: Int) {
        _uiState.update { it.copy(competitionsSubTab = tab) }
    }

    fun playDomesticCupRound() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = CompetitionsEngine.playDomesticCupRound(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun playSuperCup() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = CompetitionsEngine.playSuperCup(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun playContinentalRound() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = CompetitionsEngine.playContinentalRound(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun playNationalMatch() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = CompetitionsEngine.playNationalMatch(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun playPromotionPlayoff() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = CompetitionsEngine.playPromotionPlayoff(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    // ---- Phase 3: League Cup, Continental Super Cup, Draws, Registration & Calendar ----

    fun playLeagueCupRound() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = com.example.data.engine.CalendarAndDrawsEngine.playLeagueCupRound(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun playContinentalSuperCup() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = com.example.data.engine.CalendarAndDrawsEngine.playContinentalSuperCup(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun openAnimatedDraw(competitionKey: String) {
        val game = _uiState.value.game ?: return
        val ensured = com.example.data.engine.CalendarAndDrawsEngine.ensurePhase3State(game)
        val comps = ensured.competitions ?: return
        val draw = com.example.data.engine.CalendarAndDrawsEngine.buildSeededDraw(ensured, competitionKey)
        val updated = ensured.copy(competitions = comps.copy(drawState = draw))
        _uiState.update { it.copy(game = updated) }
    }

    fun revealNextDrawPair(revealAll: Boolean = false) {
        val game = _uiState.value.game ?: return
        val comps = game.competitions ?: return
        val draw = comps.drawState ?: return
        val nextDraw = com.example.data.engine.CalendarAndDrawsEngine.revealNextDrawPair(draw, revealAll)
        val updated = game.copy(competitions = comps.copy(drawState = nextDraw))
        _uiState.update { it.copy(game = updated) }
    }

    fun closeAnimatedDraw() {
        val game = _uiState.value.game ?: return
        val comps = game.competitions ?: return
        _uiState.update { it.copy(game = game.copy(competitions = comps.copy(drawState = null))) }
    }

    fun toggleCompRegistration(competitionKey: String, playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = com.example.data.engine.CalendarAndDrawsEngine.togglePlayerRegistration(game, competitionKey, playerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun postponeCalendarEvent(eventId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = com.example.data.engine.CalendarAndDrawsEngine.postponeCalendarEvent(game, eventId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun scheduleFriendlyMatch() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = com.example.data.engine.CalendarAndDrawsEngine.scheduleFriendlyMatch(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    // ---- 9-Slot Career Manager ----

    fun openSaveSlots() {
        viewModelScope.launch {
            val slots = withContext(Dispatchers.IO) { saveRepo.listSlots() }
            _uiState.update { it.copy(saveSlots = slots, showSaveSlotsOverlay = true) }
        }
    }

    fun closeSaveSlots() {
        _uiState.update { it.copy(showSaveSlotsOverlay = false) }
    }

    fun openNewClubPicker(targetSlot: Int? = null) {
        viewModelScope.launch {
            val emptySlot = targetSlot ?: withContext(Dispatchers.IO) { saveRepo.findFirstEmptySlot() }
            if (emptySlot == null) {
                val slots = withContext(Dispatchers.IO) { saveRepo.listSlots() }
                _uiState.update {
                    it.copy(
                        saveSlots = slots,
                        showSaveSlotsOverlay = true,
                        toastMessage = "مساحة التدريب كاملة (9/9)! احذف نادي عشان تدرب نادي جديد.",
                    )
                }
                return@launch
            }
            val profiles = withContext(Dispatchers.IO) { profileRepo.listProfiles() }
            matchLoopJob?.cancel()
            val defaultCountry = "egy"
            val defaultDiv = PlayableWorldRegistry.countryByCode(defaultCountry)?.divisions?.firstOrNull()?.slug ?: "egy.1"
            _uiState.update {
                it.copy(
                    showSaveSlotsOverlay = false,
                    pendingTargetSlot = emptySlot,
                    currentScreen = AppScreen.START_MENU,
                    pickedPlayerIndex = -1,
                    managerProfiles = profiles,
                    wizard = NewGameWizardState(
                        step = 1,
                        selectedCountryCodes = listOf(defaultCountry),
                        activeCountryCode = defaultCountry,
                        activeDivisionSlug = defaultDiv,
                        selectedManagerId = profiles.firstOrNull()?.id.orEmpty(),
                        showCreateManagerForm = profiles.isEmpty(),
                    ),
                )
            }
        }
    }

    fun openMainMenu() {
        matchLoopJob?.cancel()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.START_MENU,
                wizard = it.wizard.copy(step = 0, warningMessage = null),
            )
        }
    }

    fun openNewGameWizard() {
        openNewClubPicker(targetSlot = null)
    }

    fun openLiveApiPicker() {
        openClubSelect()
    }

    fun continueLastCareer() {
        val state = _uiState.value
        val latestSlot = state.saveSlots.maxByOrNull { it.lastSavedAt }
        if (latestSlot != null) {
            if (state.game != null && state.activeSlotIndex == latestSlot.slotIndex) {
                _uiState.update { it.copy(currentScreen = AppScreen.HOME) }
            } else {
                loadCareerSlot(latestSlot.slotIndex)
            }
        } else if (state.game != null) {
            _uiState.update { it.copy(currentScreen = AppScreen.HOME) }
        }
    }

    fun wizardBack() {
        _uiState.update { s ->
            val prevStep = (s.wizard.step - 1).coerceAtLeast(0)
            s.copy(wizard = s.wizard.copy(step = prevStep, warningMessage = null))
        }
    }

    fun wizardNext() {
        val s = _uiState.value
        val w = s.wizard
        when (w.step) {
            1 -> {
                if (w.selectedCountryCodes.isEmpty()) {
                    _uiState.update { it.copy(wizard = w.copy(warningMessage = "اختر دولة واحدة على الأقل للمتابعة.")) }
                    return
                }
                val activeCc = if (w.activeCountryCode in w.selectedCountryCodes) w.activeCountryCode else w.selectedCountryCodes.first()
                val country = PlayableWorldRegistry.countryByCode(activeCc)
                val activeDiv = country?.divisions?.firstOrNull { it.slug == w.activeDivisionSlug }?.slug
                    ?: country?.divisions?.firstOrNull()?.slug.orEmpty()
                val divClubs = PlayableWorldRegistry.divisionBySlug(activeDiv)?.clubs.orEmpty()
                val keepClub = if (divClubs.any { it.name == w.selectedClubName }) w.selectedClubName else divClubs.firstOrNull()?.name.orEmpty()
                _uiState.update {
                    it.copy(
                        wizard = w.copy(
                            step = 2,
                            activeCountryCode = activeCc,
                            activeDivisionSlug = activeDiv,
                            selectedClubName = keepClub,
                            warningMessage = null,
                        )
                    )
                }
            }
            2 -> {
                if (w.selectedClubName.isBlank()) {
                    _uiState.update { it.copy(wizard = w.copy(warningMessage = "اختر نادياً واحداً للمتابعة.")) }
                    return
                }
                _uiState.update {
                    it.copy(
                        wizard = w.copy(
                            step = 3,
                            showCreateManagerForm = w.showCreateManagerForm || s.managerProfiles.isEmpty(),
                            selectedManagerId = if (w.selectedManagerId.isNotBlank()) w.selectedManagerId else s.managerProfiles.firstOrNull()?.id.orEmpty(),
                            warningMessage = null,
                        )
                    )
                }
            }
            3 -> {
                if (w.showCreateManagerForm || s.managerProfiles.isEmpty()) {
                    val trimmed = w.draftManagerName.trim()
                    if (trimmed.length < 2) {
                        _uiState.update { it.copy(wizard = w.copy(warningMessage = "أدخل اسم المدرب (حرفين على الأقل).")) }
                        return
                    }
                    val profile = ManagerProfile(
                        id = "mgr_${System.currentTimeMillis()}",
                        name = trimmed,
                        nationality = w.draftManagerNationality.trim().ifBlank { "مصر" },
                        age = w.draftManagerAge.coerceIn(24, 80),
                        avatarIndex = w.draftManagerAvatar.coerceIn(0, 7),
                        licence = w.draftManagerLicence,
                        style = w.draftManagerStyle,
                    )
                    viewModelScope.launch(Dispatchers.IO) {
                        profileRepo.saveProfile(profile)
                        val refreshed = profileRepo.listProfiles()
                        _uiState.update {
                            it.copy(
                                managerProfiles = refreshed,
                                wizard = it.wizard.copy(
                                    step = 4,
                                    selectedManagerId = profile.id,
                                    showCreateManagerForm = false,
                                    warningMessage = null,
                                ),
                            )
                        }
                    }
                } else {
                    if (w.selectedManagerId.isBlank()) {
                        _uiState.update { it.copy(wizard = w.copy(warningMessage = "اختر مدرباً أو أنشئ مدرباً جديداً.")) }
                        return
                    }
                    _uiState.update { it.copy(wizard = w.copy(step = 4, warningMessage = null)) }
                }
            }
        }
    }

    fun toggleWizardCountry(code: String) {
        _uiState.update { s ->
            val w = s.wizard
            val current = w.selectedCountryCodes
            if (code in current) {
                val updated = current - code
                val nextActive = if (w.activeCountryCode == code) updated.firstOrNull().orEmpty() else w.activeCountryCode
                val nextDiv = PlayableWorldRegistry.countryByCode(nextActive)?.divisions?.firstOrNull()?.slug.orEmpty()
                s.copy(
                    wizard = w.copy(
                        selectedCountryCodes = updated,
                        activeCountryCode = nextActive,
                        activeDivisionSlug = if (w.activeCountryCode == code) nextDiv else w.activeDivisionSlug,
                        warningMessage = null,
                    )
                )
            } else {
                if (current.size >= PlayableWorldRegistry.MAX_SELECTED_COUNTRIES) {
                    s.copy(
                        wizard = w.copy(
                            warningMessage = "الحد الأقصى ${PlayableWorldRegistry.MAX_SELECTED_COUNTRIES} دول فقط — أزل دولة أولاً لاختيار أخرى."
                        )
                    )
                } else {
                    val updated = current + code
                    s.copy(
                        wizard = w.copy(
                            selectedCountryCodes = updated,
                            activeCountryCode = if (w.activeCountryCode.isBlank()) code else w.activeCountryCode,
                            activeDivisionSlug = if (w.activeDivisionSlug.isBlank()) {
                                PlayableWorldRegistry.countryByCode(code)?.divisions?.firstOrNull()?.slug.orEmpty()
                            } else w.activeDivisionSlug,
                            warningMessage = null,
                        )
                    )
                }
            }
        }
    }

    fun setWizardCountrySearch(query: String) {
        _uiState.update { it.copy(wizard = it.wizard.copy(countrySearch = query)) }
    }

    fun setWizardContinentFilter(continent: String) {
        _uiState.update { it.copy(wizard = it.wizard.copy(continentFilter = continent)) }
    }

    fun selectWizardActiveCountry(code: String) {
        val country = PlayableWorldRegistry.countryByCode(code) ?: return
        val firstDiv = country.divisions.firstOrNull()
        val firstClub = firstDiv?.clubs?.firstOrNull()?.name.orEmpty()
        _uiState.update {
            it.copy(
                wizard = it.wizard.copy(
                    activeCountryCode = code,
                    activeDivisionSlug = firstDiv?.slug.orEmpty(),
                    selectedClubName = firstClub,
                    warningMessage = null,
                )
            )
        }
    }

    fun selectWizardDivision(slug: String) {
        val div = PlayableWorldRegistry.divisionBySlug(slug) ?: return
        val firstClub = div.clubs.firstOrNull()?.name.orEmpty()
        _uiState.update {
            it.copy(
                wizard = it.wizard.copy(
                    activeDivisionSlug = slug,
                    selectedClubName = if (div.clubs.any { c -> c.name == it.wizard.selectedClubName }) it.wizard.selectedClubName else firstClub,
                    warningMessage = null,
                )
            )
        }
    }

    fun selectWizardClub(clubName: String) {
        _uiState.update { it.copy(wizard = it.wizard.copy(selectedClubName = clubName, warningMessage = null)) }
    }

    fun selectWizardManager(id: String) {
        _uiState.update {
            it.copy(
                wizard = it.wizard.copy(
                    selectedManagerId = id,
                    showCreateManagerForm = false,
                    warningMessage = null,
                )
            )
        }
    }

    fun toggleWizardCreateManagerForm(show: Boolean) {
        _uiState.update { it.copy(wizard = it.wizard.copy(showCreateManagerForm = show, warningMessage = null)) }
    }

    fun updateDraftManager(
        name: String? = null,
        nat: String? = null,
        age: Int? = null,
        avatar: Int? = null,
        licence: CoachingLicence? = null,
        style: ManagerStyle? = null,
    ) {
        _uiState.update { s ->
            val w = s.wizard
            s.copy(
                wizard = w.copy(
                    draftManagerName = name ?: w.draftManagerName,
                    draftManagerNationality = nat ?: w.draftManagerNationality,
                    draftManagerAge = age?.coerceIn(24, 80) ?: w.draftManagerAge,
                    draftManagerAvatar = avatar?.coerceIn(0, 7) ?: w.draftManagerAvatar,
                    draftManagerLicence = licence ?: w.draftManagerLicence,
                    draftManagerStyle = style ?: w.draftManagerStyle,
                    warningMessage = null,
                )
            )
        }
    }

    fun saveDraftManager() {
        val w = _uiState.value.wizard
        val trimmed = w.draftManagerName.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(wizard = w.copy(warningMessage = "أدخل اسم المدرب (حرفين على الأقل).")) }
            return
        }
        val profile = ManagerProfile(
            id = "mgr_${System.currentTimeMillis()}",
            name = trimmed,
            nationality = w.draftManagerNationality.trim().ifBlank { "مصر" },
            age = w.draftManagerAge.coerceIn(24, 80),
            avatarIndex = w.draftManagerAvatar.coerceIn(0, 7),
            licence = w.draftManagerLicence,
            style = w.draftManagerStyle,
        )
        viewModelScope.launch(Dispatchers.IO) {
            profileRepo.saveProfile(profile)
            val refreshed = profileRepo.listProfiles()
            _uiState.update {
                it.copy(
                    managerProfiles = refreshed,
                    wizard = it.wizard.copy(
                        selectedManagerId = profile.id,
                        showCreateManagerForm = false,
                        draftManagerName = "",
                        warningMessage = null,
                    ),
                    toastMessage = "تم حفظ ملف المدرب ${profile.name}",
                )
            }
        }
    }

    fun deleteManagerProfile(profileId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            profileRepo.deleteProfile(profileId)
            val refreshed = profileRepo.listProfiles()
            _uiState.update { s ->
                val nextSelected = if (s.wizard.selectedManagerId == profileId) {
                    refreshed.firstOrNull()?.id.orEmpty()
                } else s.wizard.selectedManagerId
                s.copy(
                    managerProfiles = refreshed,
                    wizard = s.wizard.copy(
                        selectedManagerId = nextSelected,
                        showCreateManagerForm = refreshed.isEmpty() || s.wizard.showCreateManagerForm,
                    ),
                    toastMessage = "تم حذف ملف المدرب",
                )
            }
        }
    }

    fun startCareerFromWizard() {
        val s = _uiState.value
        val w = s.wizard
        val country = PlayableWorldRegistry.countryByCode(w.activeCountryCode)
            ?: PlayableWorldRegistry.playableCountries().first()
        val division = country.divisions.firstOrNull { it.slug == w.activeDivisionSlug }
            ?: country.divisions.first()
        val club = division.clubs.firstOrNull { it.name == w.selectedClubName }
            ?: division.clubs.first()
        val manager = s.managerProfiles.firstOrNull { it.id == w.selectedManagerId }
            ?: ManagerProfile(
                id = "mgr_${System.currentTimeMillis()}",
                name = w.draftManagerName.trim().ifBlank { "المدرب" },
                nationality = w.draftManagerNationality.trim().ifBlank { "مصر" },
                age = w.draftManagerAge.coerceIn(24, 80),
                avatarIndex = w.draftManagerAvatar.coerceIn(0, 7),
                licence = w.draftManagerLicence,
                style = w.draftManagerStyle,
            )

        matchLoopJob?.cancel()
        viewModelScope.launch {
            val targetSlot = _uiState.value.pendingTargetSlot ?: withContext(Dispatchers.IO) { saveRepo.findFirstEmptySlot() }
            if (targetSlot == null) {
                _uiState.update {
                    it.copy(
                        showSaveSlotsOverlay = true,
                        toastMessage = "وصلت للحد الأقصى (9 نوادي)! احذف مساحة أولاً.",
                    )
                }
                return@launch
            }
            val builtGame = withContext(Dispatchers.Default) {
                val base = if (club.localClubIndex >= 0 && division.slug == "egy.1") {
                    GameEngine.newGame(club.localClubIndex).copy(
                        leagueSlug = division.slug,
                        leagueName = "${country.nameAr} • ${division.nameAr}",
                        money = club.budgetMillions,
                        coachName = manager.name,
                    )
                } else {
                    val starter = GameEngine.newGame(0)
                    val divClubs = division.clubs
                    val orderedClubs = listOf(club) + divClubs.filter { it.name != club.name }
                    val adaptedTeams = starter.teams.mapIndexed { idx, team ->
                        val seed = orderedClubs.getOrNull(idx)
                        if (seed != null) {
                            team.copy(
                                club = seed.name,
                                colorHex = seed.colorHex,
                            )
                        } else {
                            team
                        }
                    }
                    starter.copy(
                        myClubIndex = 0,
                        teams = adaptedTeams,
                        leagueSlug = division.slug,
                        leagueName = "${country.nameAr} • ${division.nameAr}",
                        money = club.budgetMillions,
                        coachName = manager.name,
                        competitions = null,
                    )
                }
                val withComps = CompetitionsEngine.ensureInitial(base)
                val withPyramid = LeaguePyramidEngine.ensurePyramid(withComps)
                val withClubMgmt = ClubManagementEngine.ensureInitial(withPyramid)
                val withEcon = EconomyEngine.ensureEconomyInitialized(withClubMgmt, applyStartingBudget = false)
                val withLiving = LivingWorldEngine.ensureInitial(withEcon)
                val withDressing = DressingRoomEngine.ensureInitial(withLiving)
                val withMedical = MedicalCentreEngine.ensureInitial(withDressing)
                val withSquadDev = SquadDevelopmentEngine.ensureInitial(withMedical)
                val withCareerBase = CareerBoardEngine.ensureInitial(withSquadDev)
                val withCareer = withCareerBase.copy(
                    careerBoard = withCareerBase.careerBoard?.copy(licence = manager.licence),
                )
                val withStats = StatsAwardsEngine.ensureInitial(withCareer)
                val withPhase3 = CalendarAndDrawsEngine.ensurePhase3State(withStats)
                val withCal = SeasonCalendarEngine.ensureCalendar(withPhase3)
                val withPos = PositionSystemEngine.migrateSavePositions(withCal)
                val priced = ValuationEngine.recalculateSavePricing(withPos)
                priced.competitions?.continental?.let { ConfederationGuard.verifyContinentalState(it) }
                priced
            }

            withContext(Dispatchers.IO) {
                profileRepo.saveProfile(manager)
                saveRepo.saveToSlot(builtGame, targetSlot)
            }
            val refreshedSlots = withContext(Dispatchers.IO) { saveRepo.listSlots() }
            val refreshedProfiles = withContext(Dispatchers.IO) { profileRepo.listProfiles() }
            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.HOME,
                    game = builtGame,
                    selectedClubIndex = builtGame.myClubIndex,
                    selectedInboxId = builtGame.inbox.firstOrNull()?.id,
                    selectedYouthId = builtGame.youthSquad.firstOrNull()?.player?.id,
                    saveSlots = refreshedSlots,
                    managerProfiles = refreshedProfiles,
                    activeSlotIndex = targetSlot,
                    pendingTargetSlot = null,
                    wizard = it.wizard.copy(step = 0, warningMessage = null),
                    toastMessage = "أهلاً كوتش ${manager.name} في ${builtGame.myTeam.club} (مساحة ${targetSlot + 1})!",
                )
            }
        }
    }

    fun loadCareerSlot(slotIndex: Int) {
        matchLoopJob?.cancel()
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { saveRepo.loadSlot(slotIndex) }
            if (loaded == null) {
                _uiState.update { it.copy(toastMessage = "تعذر تحميل النادي من المساحة رقم ${slotIndex + 1}") }
                return@launch
            }
            saveRepo.setActiveSlotIndex(slotIndex)
            val withInbox = GameEngine.ensureInitialInbox(loaded)
            val withAcademy = GameEngine.ensureInitialAcademy(withInbox)
            val withWorld = WorldTransferCatalog.ensureWorldClubs(withAcademy)
            val withOffers = GameEngine.ensureSampleOfferIfWindowOpen(withWorld)
            val withComps = CompetitionsEngine.ensureInitial(withOffers)
            val withClubMgmt = ClubManagementEngine.ensureInitial(withComps)
            val withEconomy = EconomyEngine.ensureEconomyInitialized(withClubMgmt, applyStartingBudget = false)
            val withLiving = LivingWorldEngine.ensureInitial(withEconomy)
            val withDressing = DressingRoomEngine.ensureInitial(withLiving)
            val withMedical = MedicalCentreEngine.ensureInitial(withDressing)
            val withSquadDev = SquadDevelopmentEngine.ensureInitial(withMedical)
            val withCareer = CareerBoardEngine.ensureInitial(withSquadDev)
            val withStats = StatsAwardsEngine.ensureInitial(withCareer)
            val withPyramid = LeaguePyramidEngine.ensurePyramid(withStats)
            val withPhase3 = CalendarAndDrawsEngine.ensurePhase3State(withPyramid)
            val withSeasonCal = SeasonCalendarEngine.ensureCalendar(withPhase3)
            val withPositions = PositionSystemEngine.migrateSavePositions(withSeasonCal)
            val migrated = ValuationEngine.recalculateSavePricing(withPositions)
            saveAsync(migrated, slotIndex)
            _uiState.update {
                it.copy(
                    game = migrated,
                    activeSlotIndex = slotIndex,
                    pendingTargetSlot = null,
                    showSaveSlotsOverlay = false,
                    currentScreen = AppScreen.HOME,
                    selectedClubIndex = migrated.myClubIndex,
                    selectedInboxId = migrated.inbox.firstOrNull()?.id,
                    selectedYouthId = migrated.youthSquad.firstOrNull()?.player?.id,
                    toastMessage = "تم تحميل نادي ${migrated.myTeam.club} (مساحة ${slotIndex + 1})",
                )
            }
        }
    }

    fun deleteCareerSlot(slotIndex: Int) {
        viewModelScope.launch {
            val (slots, nextActive, nextGame) = withContext(Dispatchers.IO) {
                saveRepo.deleteSlot(slotIndex)
                val list = saveRepo.listSlots()
                val active = saveRepo.getActiveSlotIndex()
                val g = if (slotIndex == _uiState.value.activeSlotIndex) saveRepo.loadGame() else _uiState.value.game
                Triple(list, active, g)
            }
            _uiState.update {
                it.copy(
                    saveSlots = slots,
                    activeSlotIndex = nextActive,
                    game = nextGame,
                    currentScreen = if (nextGame == null) AppScreen.CLUB_SELECT else it.currentScreen,
                    toastMessage = "تم حذف المساحة رقم ${slotIndex + 1}",
                )
            }
        }
    }

    fun exportActiveSaveJson(): String? {
        val game = _uiState.value.game ?: return null
        return saveRepo.exportSlotJson(_uiState.value.activeSlotIndex) ?: saveRepo.exportStateJson(game)
    }

    fun importSaveFromJson(rawJson: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                saveRepo.importSaveJson(rawJson)
            }
            result.onSuccess { (slotIdx, decoded) ->
                val ensured = com.example.data.engine.StatsAwardsEngine.ensureInitial(
                    com.example.data.engine.CareerBoardEngine.ensureInitial(
                        com.example.data.engine.SquadDevelopmentEngine.ensureInitial(decoded)
                    )
                )
                val refreshedSlots = withContext(Dispatchers.IO) { saveRepo.listSlots() }
                _uiState.update {
                    it.copy(
                        game = ensured,
                        saveSlots = refreshedSlots,
                        activeSlotIndex = slotIdx,
                        showSaveSlotsOverlay = false,
                        currentScreen = AppScreen.HOME,
                        selectedClubIndex = ensured.myClubIndex,
                        toastMessage = "تم استيراد حفظ نادي ${ensured.myTeam.club} إلى المساحة ${slotIdx + 1}",
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(toastMessage = "تعذر استيراد الحفظ: ${err.message ?: "ملف غير صالح"}")
                }
            }
        }
    }

    fun repairDataQuality() {
        val game = _uiState.value.game ?: return
        val (repaired, msg) = com.example.data.engine.DataQualityEngine.deduplicateAndRepair(game)
        saveAsync(repaired)
        _uiState.update { it.copy(game = repaired, toastMessage = msg) }
    }

    fun syncActiveLeagueFromLiveSource() {
        val game = _uiState.value.game ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(toastMessage = "جاري مقارنة قوائم ${game.leagueName} مع المصدر الحي...") }
            val result = realApi.syncActiveLeagueRosters(
                state = game,
                onProgress = { msg -> _uiState.update { it.copy(toastMessage = msg) } },
            )
            result.onSuccess { (updated, report) ->
                saveAsync(updated)
                val summary = "تمت المقارنة الحية (${report.playersBefore} ← ${report.playersAfter}): أضيف ${report.addedCount}، غادر ${report.removedCount}، مكررات مُعالَجة ${report.duplicatesResolvedCount}."
                _uiState.update { it.copy(game = updated, toastMessage = summary) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(toastMessage = err.message ?: "تعذر الاتصال بالمصدر الحي — بقيت القوائم المدمجة غير مُتحقّق منها.")
                }
            }
        }
    }

    // ---- Phase 6 FM: Club Hub, Facilities, Staff, Objectives, Job Offers ----

    fun setClubSubTab(tab: Int) {
        _uiState.update { it.copy(clubSubTab = tab) }
    }

    fun upgradeStadium() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = ClubManagementEngine.upgradeStadium(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun upgradeTraining() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = ClubManagementEngine.upgradeTraining(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun upgradeMedical() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = ClubManagementEngine.upgradeMedical(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun setTicketLevel(level: Int) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = ClubManagementEngine.setTicketLevel(game, level)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun upgradeStaff(staffId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = ClubManagementEngine.upgradeStaff(game, staffId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun hireStaffCandidate(candidate: StaffCandidate) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = SquadDevelopmentEngine.hireStaffCandidate(game, candidate)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun fireStaffMember(staffId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = SquadDevelopmentEngine.fireStaffMember(game, staffId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun takeBankLoan(amountMillions: Int, seasons: Int = 3) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = EconomyEngine.takeBankLoan(game, amountMillions, seasons)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun repayDebtEarly(debtId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = EconomyEngine.repayDebtEarly(game, debtId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun claimObjective(objectiveId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = ClubManagementEngine.claimObjective(game, objectiveId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun refreshJobOffers() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = ClubManagementEngine.refreshJobOffers(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun acceptJobOffer(offer: JobOffer) {
        acceptJobWithInterview(offer, bonusBudgetMillions = 0, bonusTrust = 0, bonusReputation = 0)
    }

    fun acceptJobWithInterview(
        offer: JobOffer,
        bonusBudgetMillions: Int,
        bonusTrust: Int,
        bonusReputation: Int,
    ) {
        val game = _uiState.value.game ?: return
        val updated = CareerBoardEngine.acceptJobWithInterview(
            state = game,
            offer = offer,
            bonusBudgetMillions = bonusBudgetMillions,
            bonusTrust = bonusTrust,
            bonusReputation = bonusReputation,
        )
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                currentScreen = AppScreen.HOME,
                selectedClubIndex = updated.myClubIndex,
                toastMessage = "مبروك! أصبحت مدرب نادي ${updated.myTeam.club}",
            )
        }
    }

    fun upgradeManagerLicence() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = CareerBoardEngine.upgradeLicence(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun acceptNationalJob(offer: NationalTeamJobOffer) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = CareerBoardEngine.acceptNationalJob(game, offer)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    // ---- Phase 1: Global Search & Clickable Profiles ----

    fun openGlobalSearch() {
        _uiState.update {
            if (it.currentScreen == AppScreen.GLOBAL_SEARCH) it
            else it.copy(
                navBackStack = (it.navBackStack + it.currentScreen).takeLast(12),
                currentScreen = AppScreen.GLOBAL_SEARCH,
            )
        }
    }

    fun openClubProfile(clubId: String) {
        if (clubId.isBlank()) return
        _uiState.update {
            it.copy(
                navBackStack = (it.navBackStack + it.currentScreen).takeLast(12),
                selectedClubProfileId = clubId,
                currentScreen = AppScreen.CLUB_PROFILE,
            )
        }
    }

    fun openCompetitionProfile(competitionId: String) {
        if (competitionId.isBlank()) return
        _uiState.update {
            it.copy(
                navBackStack = (it.navBackStack + it.currentScreen).takeLast(12),
                selectedCompetitionId = competitionId,
                currentScreen = AppScreen.COMPETITION_PROFILE,
            )
        }
    }

    fun openNationalTeamProfile(nationName: String) {
        if (nationName.isBlank()) return
        _uiState.update {
            it.copy(
                navBackStack = (it.navBackStack + it.currentScreen).takeLast(12),
                selectedNationName = nationName,
                currentScreen = AppScreen.NATIONAL_TEAM_PROFILE,
            )
        }
    }

    fun openTransfersForClub(clubName: String) {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.TRANSFERS,
                transfersSubTab = 0,
                marketSearch = clubName,
                marketFilters = it.marketFilters.copy(clubFilter = clubName),
            )
        }
    }

    fun openTransfersForGroup(groupAr: String) {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.TRANSFERS,
                transfersSubTab = 0,
                marketSearch = "",
                marketGroupFilter = groupAr,
                marketFilters = it.marketFilters.copy(groupFilter = groupAr),
            )
        }
    }

    fun trainPlayerIndividually(playerIndex: Int) {
        val game = _uiState.value.game ?: return
        val player = game.myTeam.players.getOrNull(playerIndex) ?: return
        if (player.fitness < 45) {
            _uiState.update { it.copy(playerNote = "${player.name} مرهق جداً — أرحه قبل التدريب الفردي.") }
            return
        }
        val boostedPot = maxOf(player.potential, player.rating)
        val newRating = if (player.rating < boostedPot) (player.rating + 1).coerceAtMost(99) else player.rating
        val updated = updatePlayerAt(playerIndex) { p ->
            p.copy(
                rating = newRating,
                fitness = (p.fitness - 6).coerceAtLeast(35),
                form = (p.form + 0.15f).coerceAtMost(9.2f),
            )
        } ?: return
        val msg = if (newRating > player.rating) "تطوّر ${player.name} بالتدريب الفردي (+1 قوة ← $newRating)!" else "تحسّنت فورمة ${player.name} من التدريب الفردي."
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, playerNote = msg, toastMessage = msg) }
    }

    fun releaseMyPlayer(playerIndex: Int) {
        val game = _uiState.value.game ?: return
        val team = game.myTeam
        val player = team.players.getOrNull(playerIndex) ?: return
        if (team.players.size <= 14) {
            _uiState.update { it.copy(toastMessage = "لا يمكن الاستغناء عن اللاعب — يجب إبقاء 14 لاعباً على الأقل.") }
            return
        }
        val updatedTeams = game.teams.map { t ->
            if (t.id == team.id) t.copy(players = t.players.filterNot { it.id == player.id }) else t
        }
        val updated = game.copy(
            teams = updatedTeams,
            captainName = if (game.captainName == player.name) updatedTeams[game.myClubIndex].players.firstOrNull()?.name.orEmpty() else game.captainName,
            news = listOf("📤 الاستغناء عن ${player.name} وإنهاء عقده مع ${team.club}.") + game.news.take(15),
        )
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                currentScreen = AppScreen.PLAYERS,
                selectedPlayerIndex = 0,
                toastMessage = "تم الاستغناء عن ${player.name}",
            )
        }
    }

    // ---- Realism Steps 4 & 5: Season Calendar & Fitness/Fatigue/Sharpness ----

    fun advanceCalendarDay() {
        val game = _uiState.value.game ?: return
        val res = com.example.data.engine.SeasonCalendarEngine.advanceDay(game)
        saveAsync(res.state)
        _uiState.update {
            it.copy(
                game = res.state,
                toastMessage = res.stopReason,
            )
        }
    }

    fun postponeCalendarMatch(matchId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = com.example.data.engine.SeasonCalendarEngine.postponeMatch(game, matchId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun setPlayerTrainingIntensity(playerId: String, intensity: Int) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = com.example.data.engine.FitnessFatigueEngine.setPlayerTrainingIntensity(game, playerId, intensity)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun givePlayerRestDays(playerId: String, days: Int = 3) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = com.example.data.engine.FitnessFatigueEngine.givePlayerRestDays(game, playerId, days)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    // ---- Phase 1 Items #2, #3, #4: Delegation, Opposition Instructions & Match Plans ----

    fun updateDelegation(transform: (DelegationSettings) -> DelegationSettings) {
        val game = _uiState.value.game ?: return
        val updated = game.copy(delegation = transform(game.delegation))
        saveAsync(updated)
        _uiState.update { it.copy(game = updated) }
    }

    fun runAssistantDelegationNow() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = AssistantAndPlanEngine.applyDelegation(game, game.currentDay, manualTrigger = true)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg.ifBlank { null }) }
    }

    fun toggleOppositionInstruction(
        targetName: String,
        posCode: String,
        clubName: String,
        field: String,
    ) {
        val game = _uiState.value.game ?: return
        val list = game.oppositionInstructions.toMutableList()
        val idx = list.indexOfFirst { it.targetPlayerName == targetName }
        val base = if (idx >= 0) list[idx] else OppositionInstruction(targetName, posCode, clubName)
        val toggled = when (field) {
            "tightMarking" -> base.copy(tightMarking = !base.tightMarking)
            "hardPressing" -> base.copy(hardPressing = !base.hardPressing)
            else -> base.copy(showWeakFoot = !base.showWeakFoot)
        }
        if (idx >= 0) {
            if (toggled.hasAnyActive) list[idx] = toggled else list.removeAt(idx)
        } else if (toggled.hasAnyActive) {
            list.add(toggled)
        }
        val updated = game.copy(oppositionInstructions = list)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated) }
    }

    fun autoTargetTopThreeOpponents(clubName: String) {
        val game = _uiState.value.game ?: return
        val opp = AssistantAndPlanEngine.nextScheduledOpponent(game) ?: return
        val top3 = opp.players
            .filter { it.group != "حارس" }
            .sortedByDescending { it.rating }
            .take(3)
            .map {
                OppositionInstruction(
                    targetPlayerName = it.name,
                    targetPosCode = it.posCode,
                    targetClubName = clubName,
                    tightMarking = true,
                    hardPressing = it.group == "وسط" || it.group == "هجوم",
                    showWeakFoot = true,
                )
            }
        val updated = game.copy(oppositionInstructions = top3)
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                toastMessage = "تم تحديد تعليمات تلقائية لأخطر 3 لاعبين من ${opp.club}",
            )
        }
    }

    fun clearOppositionInstructions() {
        val game = _uiState.value.game ?: return
        val updated = game.copy(oppositionInstructions = emptyList())
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = "تم مسح تعليمات الخصم") }
    }

    fun updateMatchPlan(planId: String, transform: (MatchPlanRule) -> MatchPlanRule) {
        val game = _uiState.value.game ?: return
        val current = AssistantAndPlanEngine.effectivePlans(game)
        val updatedPlans = current.map { if (it.id == planId) transform(it) else it }
        val updated = game.copy(matchPlans = updatedPlans)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated) }
    }

    // ---- Phase 1 Items #5, #6, #8, #9: Vision, Meetings, Permits, Auto-Register, Holiday ----

    fun requestBoardVisionSupport() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = ClubVisionAndStaffEngine.requestBoardVisionSupport(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun conveneStaffMeeting() {
        val game = _uiState.value.game ?: return
        val (updated, msg) = ClubVisionAndStaffEngine.conveneStaffMeeting(game)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun resolveStaffRecommendation(recId: String, accept: Boolean) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = ClubVisionAndStaffEngine.resolveRecommendation(game, recId, accept)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun autoFillCompRegistration(competitionKey: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = LoanAndRegistrationEngine.autoFillRegistration(game, competitionKey)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun applyForWorkPermit(playerId: String) {
        val game = _uiState.value.game ?: return
        val (updated, msg) = LoanAndRegistrationEngine.applyForWorkPermit(game, playerId)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated, toastMessage = msg) }
    }

    fun runHolidayMode(config: HolidayConfig) {
        val game = _uiState.value.game ?: return
        val (updated, report) = HolidayModeEngine.runHoliday(game, config)
        saveAsync(updated)
        _uiState.update {
            it.copy(
                game = updated,
                toastMessage = "انتهت الإجازة (${report.daysSkipped} يوم): ${report.stopReason}",
            )
        }
    }

    fun updateHolidayConfig(config: HolidayConfig) {
        val game = _uiState.value.game ?: return
        val updated = game.copy(holidayConfig = config)
        saveAsync(updated)
        _uiState.update { it.copy(game = updated) }
    }
}
