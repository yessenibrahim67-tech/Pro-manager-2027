package com.example.data.model

data class Player(
    val id: String,
    val name: String,
    val group: String,         // "حارس", "دفاع", "وسط", "هجوم"
    val posCode: String,       // Canonical 15: "GK", "RB", "LB", "CB", "RWB", "LWB", "DM", "CM", "AM", "RM", "LM", "RW", "LW", "SS", "ST"
    val rating: Int,           // 50..95
    val age: Int,              // 17..38
    val fitness: Int = 100,    // 40..100
    val outMatches: Int = 0,   // > 0 means injured or suspended
    val outReason: String = "", // "مصاب" or "موقوف"
    val goals: Int = 0,
    val yellowCards: Int = 0,
    val contractYears: Int = 2,
    val form: Float = 6.5f,
    val satOutCount: Int = 0,
    val shirtNumber: Int = 0,
    val preferredFoot: String = "يمين",
    val heightCm: Int = 178,
    val weightKg: Int = 72,
    val trait: String = "",
    // FM-style extended fields for real-world players & detailed profile
    val nationality: String = "مصر",
    val birthDate: String = "",
    val photoUrl: String = "",
    val marketValueMillions: Double = 0.0,
    val potential: Int = 0,
    val isFavorite: Boolean = false,
    val attributes: Map<String, Int> = emptyMap(),
    // Phase 3 FM Upgrade: tracking development by minutes & training
    val minutesPlayed: Int = 0,
    val trainingXp: Int = 0,
    // Deep Transfer System fields (backward-compatible defaults)
    val dataSource: DataSourceTag = DataSourceTag.ESTIMATED,
    val isRealPlayer: Boolean = false,
    val annualWage: Float = 0f,
    val releaseClause: Int = 0,
    val isTransferListed: Boolean = false,
    val isUnhappy: Boolean = false,
    val happiness: Int = 72, // 0..100
    val squadRole: SquadRole = SquadRole.ROTATION,
    val parentClubId: String = "",
    val parentClubName: String = "",
    val isLoanedIn: Boolean = false,
    val promisedLabel: String = "",
    // Realistic Economy, Reputation, Adaptation & Career History (backward-compatible defaults)
    val reputation: Int = 0, // 0 = derive from rating/age
    val adaptationMatchesLeft: Int = 0,
    val adaptationTotal: Int = 0,
    val adaptationOrigin: String = "",
    val relegationWageDropPct: Int = 0,
    val careerHistory: List<PlayerCareerEntry> = emptyList(),
    // Player-controlled transfer & loan listing terms (backward-compatible defaults)
    val askingPriceMillions: Double = 0.0,
    val isLoanListed: Boolean = false,
    val loanDurationMatches: Int = 14,
    val loanWageSplitPct: Int = 50,
    val loanBuyOption: LoanBuyOption = LoanBuyOption.NONE,
    val loanBuyFeeMillions: Double = 0.0,
    val loanMinPlayingTimePct: Int = 50,
    // Phase 2 League Pyramid: explicit transfer wish after relegation / broken expectations
    val wantsToLeave: Boolean = false,
    // Phase 5: secondary learned positions (backward-compatible default)
    val secondaryPosCodes: List<String> = emptyList(),
    // Realism Step 1: per-position familiarity overrides (0..100) + manual report/correction flags
    val positionFamiliarityMap: Map<String, Int> = emptyMap(),
    val positionVerifiedByUser: Boolean = false,
    val positionReportNote: String = "",
    // Realism Step 5: Separate condition (short term), accumulated fatigue (long term), sharpness & load controls
    val condition: Int = fitness, // 0..100 short-term readiness
    val accumulatedFatigue: Int = 0, // 0..100 long-term fatigue across congested matches
    val matchSharpness: Int = 78, // 0..100 match rhythm
    val trainingIntensity: Int = 2, // 0=راحة, 1=خفيف, 2=متوازن, 3=مكثف
    val personalRestDaysLeft: Int = 0,
)

data class Team(
    val id: Int,
    val club: String,
    val colorHex: Long,
    val players: List<Player>,
    val points: Int = 0,
    val played: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0,
    val logoUrl: String = "",
    // Persistent AI & Player club economy (backward-compatible defaults)
    val reputation: Int = 0,
    val budgetMillions: Float = 0f,
    val debtMillions: Float = 0f,
) {
    val goalDiff: Int get() = goalsFor - goalsAgainst
}

data class TacticsConfig(
    val mentality: Int = 2,    // 0..4 ("دفاعي جداً" .. "هجومي جداً")
    val defStyle: Int = 0,     // 0..4
    val buildUp: Int = 0,      // 0..3
    val chanceCreate: Int = 0, // 0..3
    val defWidth: Int = 5,     // 1..10
    val defDepth: Int = 5,     // 1..10
    val attWidth: Int = 5,     // 1..10
    val boxPlayers: Int = 5,   // 1..10
    val corners: Int = 2,      // 1..5
    val freeKicks: Int = 2,    // 1..5
    // Phase 2 FM Upgrade: Roles & Detailed Set Pieces (backward-compatible defaults)
    val slotRoles: Map<Int, String> = emptyMap(),
    val penaltyTakerName: String = "",
    val freeKickTakerName: String = "",
    val cornerTakerName: String = "",
    val cornerRoutine: Int = 0,   // 0..3
    val freeKickRoutine: Int = 0, // 0..2
    // Phase 5: Role duties per slot ("دفاع", "دعم", "هجوم")
    val slotDuties: Map<Int, String> = emptyMap(),
)

data class TacticPreset(
    val formationIndex: Int,
    val tactics: TacticsConfig,
)

data class SeasonHistoryEntry(
    val season: Int,
    val club: String,
    val position: Int,
    val champion: String,
    val topScorer: String,
)

data class CareerStats(
    val wins: Int = 0,
    val cleanSheets: Int = 0,
    val goals: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val xp: Int = 0,
    val log: List<String> = emptyList(),
)

enum class InboxCategory(val label: String) {
    BOARD("الإدارة"),
    MEDICAL("الطبي"),
    SQUAD("الفريق"),
    MATCH("المباريات"),
    NEWS("أخبار"),
}

data class InboxAction(
    val id: String,
    val label: String,
    val isPrimary: Boolean = false,
)

data class InboxMessage(
    val id: String,
    val sender: String,
    val title: String,
    val body: String,
    val category: InboxCategory = InboxCategory.NEWS,
    val day: Int = 1,
    val season: Int = 1,
    val isRead: Boolean = false,
    val isUrgent: Boolean = false,
    val requiresAction: Boolean = false,
    val resolvedLabel: String = "",
    val targetPlayerName: String = "",
    val actions: List<InboxAction> = emptyList(),
)

enum class YouthFocus(val label: String, val desc: String) {
    BALANCED("متوازن", "نمو ثابت لكل المراكز والمهارات"),
    ATTACK("هجومي", "أسرع للمهاجمين والأجنحة"),
    MIDFIELD("وسط وصناعة", "أسرع للاعبي خط الوسط"),
    DEFENSE("دفاعي", "أسرع للمدافعين وحراس المرمى"),
    PHYSICAL("بدني ولياقة", "يحسّن الجاهزية والنمو العام"),
}

data class YouthPlayer(
    val player: Player,
    val trainingProgress: Int = 0, // 0..100 toward next +1 rating
    val youthMatchesPlayed: Int = 0,
    val scoutGrade: String = "B", // "A+", "A", "B+", "B", "C"
    val intakeSeason: Int = 1,
)

data class LoanedPlayer(
    val player: Player,
    val destinationClub: String,
    val matchesRemaining: Int,
    val totalMatches: Int,
    val feeReceived: Int = 0,
    val fromYouth: Boolean = true,
    val startingRating: Int = player.rating,
    // Phase 1 Item #7: Loan Watch performance tracking (backward-compatible defaults)
    val appearances: Int = 0,
    val goals: Int = 0,
    val assists: Int = 0,
    val avgRating: Float = 6.5f,
    val lastReportText: String = "",
    val formLabel: String = "مستقر",
    val recommendation: LoanCoachRecommendation = LoanCoachRecommendation.KEEP_ON_LOAN,
)

enum class TransferWindowStatus(val label: String) {
    SUMMER("القيد الصيفي مفتوح"),
    WINTER("القيد الشتوي مفتوح"),
    CLOSED("سوق الانتقالات مغلق"),
}

data class MarketListing(
    val player: Player,
    val sellerClubId: Int,
    val sellerClubName: String,
    val sellerLogoUrl: String = "",
    val askingPrice: Int,
    val estimatedWage: Float,
    val isScouted: Boolean,
    val scoutReport: String,
)

data class IncomingOffer(
    val id: String,
    val playerId: String,
    val playerName: String,
    val posCode: String,
    val rating: Int,
    val buyerClubName: String,
    val offeredFee: Int,
    val expiresRound: Int,
    // Deep Transfer extensions (backward-compatible defaults)
    val buyerClubId: String = "",
    val buyerLeagueName: String = "",
    val dealType: DealType = DealType.PERMANENT,
    val installments: Int = 0,
    val sellOnPct: Int = 0,
    val loanWageSplitPct: Int = 0,
    val loanBuyOption: LoanBuyOption = LoanBuyOption.NONE,
    val loanBuyFee: Int = 0,
    val exchangePlayerName: String = "",
    val exchangePlayerRating: Int = 0,
    val roundCount: Int = 0,
    val offeredFeeMillions: Double = 0.0,
    val durationMatches: Int = 14,
    val minPlayingTimePct: Int = 50,
)

data class TransferRecord(
    val playerName: String,
    val fromClub: String,
    val toClub: String,
    val fee: Int,
    val wage: Float,
    val years: Int,
    val isIncoming: Boolean,
    val season: Int,
    val round: Int,
    // Deep Transfer extensions (backward-compatible defaults)
    val dealType: DealType = DealType.PERMANENT,
    val clausesSummary: String = "",
    val isAiTransfer: Boolean = false,
    val exchangeNote: String = "",
)

data class NegotiationResult(
    val success: Boolean,
    val title: String,
    val clubFeedback: String,
    val playerFeedback: String,
)

data class CupFixture(
    val id: String,
    val homeName: String,
    val awayName: String,
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val roundName: String = "دور الـ16",
    val played: Boolean = false,
    val winnerName: String = "",
    val isMyMatch: Boolean = false,
    val wentToExtraTime: Boolean = false,
    val penaltiesSummary: String = "",
    val legInfo: String = "",
)

data class ContinentalGroupRow(
    val clubName: String,
    val played: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val gf: Int = 0,
    val ga: Int = 0,
    val points: Int = 0,
    val isMine: Boolean = false,
) {
    val gd: Int get() = gf - ga
}

data class ContinentalLeagueRow(
    val clubName: String,
    val countryCode: String = "",
    val pot: Int = 1,
    val played: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val gf: Int = 0,
    val ga: Int = 0,
    val points: Int = 0,
    val isMine: Boolean = false,
) {
    val gd: Int get() = gf - ga
}

data class ContinentalPhaseFixture(
    val id: String,
    val matchday: Int,
    val homeClub: String,
    val awayClub: String,
    val isMyMatch: Boolean = false,
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val played: Boolean = false,
)

data class ContinentalState(
    val tournamentName: String = "دوري أبطال أفريقيا",
    val stage: String = "دور المجموعات",
    val matchday: Int = 0, // 0..6 for groups, 0..8 for Swiss league phase
    val groups: List<List<ContinentalGroupRow>> = emptyList(),
    val knockouts: List<CupFixture> = emptyList(),
    val myGroupIndex: Int = 0,
    val championName: String = "",
    val eliminated: Boolean = false,
    // Realism Step 3 fields (backward-compatible defaults for old saves)
    val formatType: String = "GROUPS_16", // "SWISS_36", "SWISS_36_CONF", "SWISS_24", "GROUPS_16", "GROUPS_32"
    val continentCode: String = "AFRICA",
    val tierCode: Int = 1,
    val totalClubs: Int = 16,
    val totalMatchdays: Int = 6,
    val potCount: Int = 4,
    val awayGoalsRuleActive: Boolean = false,
    val twoLegFinal: Boolean = false,
    val qualificationNote: String = "",
    val drawRestrictions: List<String> = emptyList(),
    val pots: List<CompetitionDrawPot> = emptyList(),
    val leaguePhaseTable: List<ContinentalLeagueRow> = emptyList(),
    val leaguePhaseFixtures: List<ContinentalPhaseFixture> = emptyList(),
    val myOpponents: List<String> = emptyList(),
    val isUnverifiedList: Boolean = true,
)

data class DomesticCupState(
    val name: String = "الكأس المحلي",
    val roundIndex: Int = 0, // 0=دور الـ16, 1=ربع النهائي, 2=نصف النهائي, 3=النهائي, 4=انتهت
    val fixtures: List<CupFixture> = emptyList(),
    val championName: String = "",
    val eliminated: Boolean = false,
)

data class SuperCupState(
    val name: String = "كأس السوبر",
    val homeName: String = "",
    val awayName: String = "",
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val played: Boolean = false,
    val winnerName: String = "",
)

data class NationalTeamState(
    val nationName: String = "مصر",
    val fifaRank: Int = 33,
    val stage: String = "التصفيات القارية",
    val points: Int = 0,
    val played: Int = 0,
    val calledUpNames: List<String> = emptyList(),
    val recentResults: List<String> = emptyList(),
)

enum class TieBreakerRule(val label: String) {
    GOAL_DIFF("فارق الأهداف ثم الأهداف المسجلة"),
    HEAD_TO_HEAD("المواجهات المباشرة ثم فارق الأهداف"),
}

data class PyramidClubRow(
    val clubName: String,
    val rating: Int = 65,
    val played: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val gf: Int = 0,
    val ga: Int = 0,
    val points: Int = 0,
    val colorHex: Long = 0xFF39C6E6L,
    val isRealSource: Boolean = false,
) {
    val gd: Int get() = gf - ga
}

data class PyramidDivisionHistory(
    val season: Int,
    val champion: String,
    val promoted: List<String> = emptyList(),
    val relegated: List<String> = emptyList(),
    val playoffWinner: String = "",
    val topScorer: String = "",
    val topScorerGoals: Int = 0,
)

data class PyramidDivisionState(
    val slug: String,
    val name: String,
    val tier: Int,
    val expectedTeamCount: Int,
    val playedRounds: Int = 0,
    val totalRounds: Int = 34,
    val table: List<PyramidClubRow> = emptyList(),
    val lastResults: List<String> = emptyList(),
    val topScorerName: String = "",
    val topScorerClub: String = "",
    val topScorerGoals: Int = 0,
    val history: List<PyramidDivisionHistory> = emptyList(),
    val isVerifiedStructure: Boolean = true,
    val ruleNote: String = "",
)

data class PromotionImpactSummary(
    val isPromotion: Boolean,
    val oldTier: Int,
    val newTier: Int,
    val oldLeagueName: String,
    val newLeagueName: String,
    val tvChangePct: Int,
    val sponsorChangePct: Int,
    val transferBudgetDeltaMillions: Double,
    val wageBudgetDeltaMillions: Double,
    val reputationDelta: Int,
    val moraleDelta: Int,
    val playersWantingLeave: List<String> = emptyList(),
    val summary: String = "",
)

data class LeagueCupState(
    val name: String = "كأس الرابطة",
    val enabled: Boolean = false,
    val roundIndex: Int = 0, // 0..4
    val fixtures: List<CupFixture> = emptyList(),
    val championName: String = "",
    val eliminated: Boolean = false,
)

data class ClubWorldCupState(
    val nextYear: Int = 2029,
    val activeThisSeason: Boolean = false,
    val stage: String = "النسخة القادمة في 2029",
    val qualifiedClubs: List<String> = emptyList(),
    val fixtures: List<CupFixture> = emptyList(),
    val winnerName: String = "",
)

data class CompetitionDrawPot(
    val potNumber: Int,
    val clubs: List<String>,
)

data class CompetitionDrawState(
    val competitionName: String,
    val formatLabel: String,
    val pots: List<CompetitionDrawPot> = emptyList(),
    val countryRestrictionNote: String = "حظر مواجهة ناديين من نفس البلد في الدور الأول",
    val revealedPairs: List<Pair<String, String>> = emptyList(),
    val pendingPairs: List<Pair<String, String>> = emptyList(),
    val bracketLines: List<String> = emptyList(),
    val completed: Boolean = false,
    val isVerifiedFormat: Boolean = true,
)

data class CompetitionRegistration(
    val competitionKey: String,
    val competitionName: String,
    val maxPlayers: Int,
    val maxForeign: Int,
    val registeredPlayerIds: List<String> = emptyList(),
    val deadlineRound: Int = 6,
    val isLocked: Boolean = false,
)

data class RichCalendarEvent(
    val id: String,
    val day: Int,
    val monthIndex: Int, // 0=أغسطس .. 9=مايو
    val dayOfMonth: Int, // 1..28
    val competition: String,
    val title: String,
    val venue: String,
    val isHome: Boolean? = null,
    val type: String, // LEAGUE, CUP, LEAGUE_CUP, SUPER, CONTINENTAL, NATIONAL, FRIENDLY, PRESEASON, WINTER_BREAK, WINDOW
    val resultText: String = "",
    val canPostpone: Boolean = false,
    val postponed: Boolean = false,
)

data class KnockoutRuleNote(
    val competition: String,
    val extraTime: Boolean,
    val penalties: Boolean,
    val awayGoalsApplied: Boolean,
    val yellowSuspensionThreshold: Int,
    val summary: String,
)

data class CompetitionsState(
    val domesticCup: DomesticCupState = DomesticCupState(),
    val superCup: SuperCupState = SuperCupState(),
    val continental: ContinentalState = ContinentalState(),
    val nationalTeam: NationalTeamState = NationalTeamState(),
    val leagueTier: Int = 1, // 1=الممتاز, 2=الأولى, 3=الثانية, 4=الثالثة (إنجلترا)
    val lastTierEvent: String = "",
    val playoffPending: Boolean = false,
    val playoffOpponent: String = "",
    val trophies: List<String> = emptyList(),
    // Phase 2 League Pyramid fields (backward-compatible defaults)
    val pyramidVersion: Int = 0,
    val pyramidCountryCode: String = "",
    val pyramidDivisions: List<PyramidDivisionState> = emptyList(),
    val lastPromotionSummary: PromotionImpactSummary? = null,
    val lastPlayoffBracket: List<String> = emptyList(),
    // Phase 3 Competitions, Draws, Registration & Calendar (backward-compatible defaults)
    val leagueCup: LeagueCupState = LeagueCupState(),
    val continentalTier: Int = 1, // 1=CL/CAF CL, 2=EL/Confed, 3=Conference
    val continentalFormat: String = "GROUPS", // LEAGUE_PHASE (UEFA) or GROUPS (CAF/others)
    val continentalSuperCupPlayed: Boolean = false,
    val continentalSuperCupWinner: String = "",
    val clubWorldCup: ClubWorldCupState = ClubWorldCupState(),
    val qualifiedNextContinental: String = "",
    val drawState: CompetitionDrawState? = null,
    val registrations: List<CompetitionRegistration> = emptyList(),
    val postponedEventIds: List<String> = emptyList(),
    val scheduledFriendlies: List<Int> = emptyList(),
)

data class StaffMember(
    val id: String,
    val role: String,
    val name: String,
    val level: Int = 1, // 1..5
    val salary: Float = 0.2f,
    val bonusDesc: String = "",
    val specialty: String = "",
)

enum class TrainingSessionType(val label: String, val emoji: String, val xpGain: Int, val fatigueDelta: Int, val famGain: Float) {
    PHYSICAL("بدني ولياقة", "🏃", 10, 6, 0.5f),
    ATTACK("هجومي وإنهاء", "⚽", 13, 3, 1.0f),
    DEFENSE("دفاعي وتمركز", "🛡️", 12, 3, 1.0f),
    TACTICAL("تكتيكي وانسجام", "🧠", 11, 2, 2.4f),
    SET_PIECES("ركلات ثابتة", "🎯", 10, 1, 1.4f),
    RECOVERY("استشفاء وراحة", "🧊", 3, -9, 0.2f),
}

enum class IndividualTrainingFocus(val label: String, val statHint: String) {
    BALANCED("تطوير متوازن", "تحسّن شامل تدريجي"),
    TECHNIQUE("مهارة وتمرير", "التمريرات والمراوغة والتحكم"),
    FINISHING("إنهاء وتمركز", "التسديد والتمركز الهجومي"),
    DEFENDING("دفاع وافتكاك", "الرقابة والاعتراضات"),
    STAMINA("لياقة وتحمل", "تقليل الإجهاد ورفع الجاهزية"),
    COMPOSURE("هدوء وثبات ذهني", "القرارات والضغط الكبير"),
}

data class PlayerPositionTraining(
    val playerId: String,
    val targetPosCode: String,
    val progress: Int = 0, // 0..100
)

data class YouthMatchResult(
    val round: Int,
    val opponentName: String,
    val myGoals: Int,
    val oppGoals: Int,
    val topScorer: String,
    val summary: String,
)

data class StaffCandidate(
    val id: String,
    val role: String,
    val name: String,
    val level: Int,
    val signingFee: Int,
    val salary: Float,
    val bonusDesc: String,
    val specialty: String,
)

data class SquadDevelopmentState(
    val weeklyPlan: List<TrainingSessionType> = listOf(
        TrainingSessionType.PHYSICAL,
        TrainingSessionType.TACTICAL,
        TrainingSessionType.ATTACK,
        TrainingSessionType.RECOVERY,
        TrainingSessionType.DEFENSE,
        TrainingSessionType.SET_PIECES,
        TrainingSessionType.RECOVERY,
    ),
    val individualFocuses: Map<String, IndividualTrainingFocus> = emptyMap(),
    val positionTraining: Map<String, PlayerPositionTraining> = emptyMap(),
    val tacticalFamiliarity: Float = 68f, // 0..100
    val youthMatches: List<YouthMatchResult> = emptyList(),
    val lastTrainingNote: String = "",
    val lastWeeklyLoadScore: Int = 55, // 0..100 (high load increases injury risk)
)

data class SponsorDeal(
    val name: String,
    val perMatchIncome: Float,
    val bonusOnWin: Int,
    val remainingMatches: Int,
)

data class BoardObjective(
    val id: String,
    val title: String,
    val targetDesc: String,
    val deadlineRound: Int,
    val rewardMoney: Int,
    val rewardTrust: Int,
    val progress: Int = 0,
    val target: Int = 1,
    val completed: Boolean = false,
    val claimed: Boolean = false,
)

data class JobOffer(
    val id: String,
    val clubName: String,
    val leagueName: String,
    val colorHex: Long,
    val logoUrl: String = "",
    val budget: Int,
    val targetDesc: String,
    val salaryPerWeek: Float,
)

data class CalendarItem(
    val day: Int,
    val roundLabel: String,
    val title: String,
    val type: String, // "LEAGUE", "CUP", "SUPER", "CONTINENTAL", "NATIONAL"
)

data class SeasonAward(
    val title: String,
    val winnerName: String,
    val detail: String,
)

data class ClubManagementState(
    val trainingLevel: Int = 1, // 1..5
    val medicalLevel: Int = 1,  // 1..5
    val ticketLevel: Int = 1,   // 0=منخفض, 1=متوازن, 2=مرتفع
    val sponsors: List<SponsorDeal> = emptyList(),
    val staff: List<StaffMember> = emptyList(),
    val objectives: List<BoardObjective> = emptyList(),
    val jobOffers: List<JobOffer> = emptyList(),
    val seasonAwards: List<SeasonAward> = emptyList(),
)

data class CareerSlotMeta(
    val slotIndex: Int,
    val clubName: String,
    val colorHex: Long,
    val logoUrl: String = "",
    val leagueName: String = "",
    val leagueTier: Int = 1,
    val season: Int = 1,
    val round: Int = 0,
    val totalRounds: Int = 30,
    val money: Int = 25,
    val trust: Int = 60,
    val trophiesCount: Int = 0,
    val lastSavedAt: Long = 0L,
    val managerName: String = "",
    val leaguePosition: Int = 0,
    val dateLabel: String = "",
    val activeCountryCodes: List<String> = emptyList(),
)

data class GameState(
    val myClubIndex: Int,
    val teams: List<Team>,
    val money: Int = 25,
    val balanceFraction: Float = 0f,
    val season: Int = 1,
    val round: Int = 0,
    val morale: Int = 60,
    val trust: Int = 60,
    val stadiumLevel: Int = 1,
    val formationIndex: Int = 0,
    val tactics: TacticsConfig = TacticsConfig(),
    val presets: Map<String, TacticPreset> = emptyMap(),
    val captainName: String = "",
    val recentForm: List<String> = emptyList(),
    val news: List<String> = emptyList(),
    val seasonObjective: Int = 4,
    val objectiveSeason: Int = 0,
    val objectiveClub: String = "",
    val history: List<SeasonHistoryEntry> = emptyList(),
    val stats: CareerStats = CareerStats(),
    val coachName: String = "المدرب",
    val isRealCareer: Boolean = false,
    val leagueSlug: String = "",
    val leagueName: String = "الدوري المصري الممتاز",
    val customDataSourceUrl: String = "",
    // Phase 1 FM Upgrade (backward compatible defaults)
    val inbox: List<InboxMessage> = emptyList(),
    val currentDay: Int = 1,
    val nextMatchDay: Int = 4,
    // Phase 3 FM Upgrade: Youth Academy & Loans (backward compatible defaults)
    val academyLevel: Int = 1,
    val youthFocus: YouthFocus = YouthFocus.BALANCED,
    val youthSquad: List<YouthPlayer> = emptyList(),
    val loanedOut: List<LoanedPlayer> = emptyList(),
    val lastYouthIntakeSeason: Int = 0,
    // Phase 4 FM Upgrade: Transfers, Scouts & Windows (backward compatible defaults)
    val scoutLevel: Int = 1,
    val scoutedPlayerIds: Set<String> = emptySet(),
    val shortlistIds: Set<String> = emptySet(),
    val incomingOffers: List<IncomingOffer> = emptyList(),
    val transferHistory: List<TransferRecord> = emptyList(),
    // Phase 5 FM Upgrade: Cups, Continental, National Team & Multi-Tier
    val competitions: CompetitionsState? = null,
    // Phase 6 FM Upgrade: Club Facilities, Staff, Sponsors, Objectives, Job Offers & Awards
    val clubMgmt: ClubManagementState? = null,
    // Deep Worldwide Transfer System (backward-compatible defaults)
    val worldClubs: List<WorldClub> = emptyList(),
    val scoutKnowledge: Map<String, Int> = emptyMap(), // playerId -> 0..100%
    val scoutingAssignments: List<ScoutingAssignment> = emptyList(),
    val activeInstallments: List<InstallmentObligation> = emptyList(),
    val activeClauses: List<ActiveTransferClause> = emptyList(),
    val inboundLoans: List<InboundLoanContract> = emptyList(),
    val pendingTransfers: List<PendingTransfer> = emptyList(),
    val lockedOutPlayerDays: Map<String, Int> = emptyMap(), // playerId -> day until talks can resume
    // Realistic Economy, FFP, Debts, Prizes, Reputations, Agents & Reactions (backward-compatible defaults)
    val clubReputation: Int = 0,
    val debts: List<ClubDebt> = emptyList(),
    val prizeSchedule: List<PrizeScheduleItem> = emptyList(),
    val financeTotals: EconomySeasonTotals = EconomySeasonTotals(),
    val financeLedger: List<FinanceLedgerEntry> = emptyList(),
    val ffpStatus: FfpStatus = FfpStatus.COMPLIANT,
    val ffpWarnings: Int = 0,
    val ffpEmbargoRoundsLeft: Int = 0,
    val ffpPointsDeducted: Int = 0,
    val ffpLastNote: String = "",
    val agentRelationships: Map<String, AgentRelationship> = emptyMap(),
    val dealReactions: List<DealReaction> = emptyList(),
    val lastRelegationSummary: RelegationClauseSummary? = null,
    val lastDeadlineDayAlertRound: Int = -1,
    // Living World: AI managers, club rise/decline, takeovers & records
    val livingWorld: LivingWorldState? = null,
    // Dressing Room: captains, leaders, friendships, cliques, mentoring, promises & unrest
    val dressingRoom: DressingRoomState? = null,
    // Medical Centre: fatigue injury risk, rehab choices & rushed-back relapses
    val medicalCentre: MedicalCentreState? = null,
    // Realistic Euro pricing migration & separate transfer/wage budgets + saved filters
    val transferBudgetMillions: Double = 0.0,
    val wageBudgetMillions: Double = 0.0,
    val pricingVersion: Int = 0,
    val savedMarketFilters: List<SavedMarketFilter> = emptyList(),
    // Phase 5: Weekly training, individual focus, position training, familiarity & youth matches
    val squadDev: SquadDevelopmentState? = null,
    // Phase 7: Economy reports, timed facility upgrades, board warnings, licences & career history
    val careerBoard: CareerBoardState? = null,
    // Phase 8: Per-player/competition stats, monthly/season/world awards, TOTS & hall of fame
    val statsAwards: StatsAwardsState? = null,
    // Realism Step 2: Persisted per-league squad comparison/audit reports (before/after, source, date, unverified)
    val squadAuditReports: List<LeagueSquadComparisonReport> = emptyList(),
    // Realism Step 4: Realistic day-by-day season calendar with breaks, windows & >= 2 rest days
    val seasonCalendar: SeasonCalendarState? = null,
    // Phase 1 Items #2, #3, #4: Assistant delegation, Opposition instructions & Match plans
    val delegation: DelegationSettings = DelegationSettings(),
    val oppositionInstructions: List<OppositionInstruction> = emptyList(),
    val matchPlans: List<MatchPlanRule> = emptyList(),
    // Phase 1 Items #5, #6, #8, #9: Club Vision, Staff Meetings, Work Permits & Holiday Mode
    val clubVision: ClubVisionState? = null,
    val staffMeetings: StaffMeetingState? = null,
    val workPermits: Map<String, WorkPermitStatus> = emptyMap(),
    val holidayConfig: HolidayConfig = HolidayConfig(),
    val lastHolidayReport: HolidayReport? = null,
) {
    val myTeam: Team get() = teams[myClubIndex.coerceIn(teams.indices)]
    val totalRounds: Int get() = (teams.size - 1) * 2
    val isSeasonFinished: Boolean get() = round >= totalRounds
    val isFired: Boolean get() = trust <= 0
    val isMatchDay: Boolean get() = !isSeasonFinished && currentDay >= nextMatchDay
    val unreadInboxCount: Int get() = inbox.count { !it.isRead }
    val pendingActionInboxCount: Int get() = inbox.count { it.requiresAction && it.resolvedLabel.isEmpty() }
    val readyToPromoteCount: Int get() = youthSquad.count { it.player.rating >= 66 || it.scoutGrade == "A+" }
    val transferWindowStatus: TransferWindowStatus get() {
        val mid = totalRounds / 2
        return when {
            round in 0..5 -> TransferWindowStatus.SUMMER
            round in (mid - 2).coerceAtLeast(6)..(mid + 2) -> TransferWindowStatus.WINTER
            else -> TransferWindowStatus.CLOSED
        }
    }
    val transferWindowRoundsLeft: Int get() {
        val mid = totalRounds / 2
        val winterStart = (mid - 2).coerceAtLeast(6)
        val winterEnd = mid + 2
        return when (transferWindowStatus) {
            TransferWindowStatus.SUMMER -> (6 - round).coerceAtLeast(0)
            TransferWindowStatus.WINTER -> (winterEnd + 1 - round).coerceAtLeast(0)
            TransferWindowStatus.CLOSED -> {
                if (round < winterStart) winterStart - round
                else (totalRounds - round).coerceAtLeast(0)
            }
        }
    }
    val isTransferWindowOpen: Boolean get() = transferWindowStatus != TransferWindowStatus.CLOSED
    val isDeadlineDay: Boolean get() = isTransferWindowOpen && transferWindowRoundsLeft == 1
    val isTransferEmbargoed: Boolean get() = ffpEmbargoRoundsLeft > 0
    val pendingOffersCount: Int get() = incomingOffers.size
}

enum class MatchEventKind {
    BUILD_UP, GOAL, SAVE, WOODWORK, MISS, YELLOW_CARD,
    RED_CARD, INJURY, SUB, TACTIC, SHOUT, TALK, CORNER, FOUL,
    FREE_KICK, PENALTY, THROW_IN, OFFSIDE, VAR, DEFLECTION,
    HALFTIME, FULL_TIME
}

data class MatchEvent(
    val minute: Int,
    val sideIndex: Int,
    val playerName: String,
    val kind: MatchEventKind,
    val commentary: String,
    val stoppageMinute: Int = 0,
    val xg: Double = 0.0,
    val badgeNote: String = "",
)

enum class PlayerMood(val label: String, val emoji: String) {
    INSPIRED("متحفّز جداً", "🔥"),
    HAPPY("مبسوط", "😊"),
    FOCUSED("مركز", "🎯"),
    NEUTRAL("هادئ", "😐"),
    NERVOUS("متوتر", "😰"),
    FRUSTRATED("مضغوط", "😤"),
}

enum class TouchlineShoutType(val label: String, val emoji: String) {
    ENCOURAGE("شجّعوا!", "👏"),
    DEMAND_MORE("اطلبوا المزيد!", "🔥"),
    PRAISE("أحسنتم!", "⭐"),
    FOCUS("ركّزوا!", "🎯"),
    FIRE_UP("اضغطوا أكتر!", "⚡"),
    CALM_DOWN("اهدوا!", "🧊"),
}

enum class IndividualTalkType(val label: String, val emoji: String) {
    PRAISE("مدح", "⭐"),
    ENCOURAGE("تشجيع", "👏"),
    DEMAND_MORE("اطلب المزيد", "🔥"),
}

data class LivePlayerState(
    val playerId: String,
    val name: String,
    val posCode: String,
    val group: String,
    val baseRating: Int,
    val age: Int,
    val trait: String,
    val shirtNumber: Int,
    val slotIndex: Int, // 0..10 for current pitch slot, >=11 for bench
    val isStarter: Boolean,
    val isOnPitch: Boolean,
    val secondaryPosCodes: List<String> = emptyList(),
    val positionFamiliarityMap: Map<String, Int> = emptyMap(),
    val subbedInAt: Int = -1,
    val subbedOutAt: Int = -1,
    val stamina: Float = 100f,
    val rating: Float = 6.5f,
    val goals: Int = 0,
    val shots: Int = 0,
    val yellowCards: Int = 0,
    val redCard: Boolean = false,
    val injured: Boolean = false,
    val injuryName: String = "",
    val injuryMatchesOut: Int = 0,
    val mood: PlayerMood = PlayerMood.NEUTRAL,
    val talkModifier: Float = 0f, // live performance delta from talks/shouts (-0.08..+0.10)
    val talkCooldownUntil: Int = 0,
    val lastReactionText: String = "",
    val minutesPlayed: Int = 0,
)

enum class HighlightStepKind {
    BUILD_UP,
    PASS,
    THROUGH_BALL,
    CROSS,
    DRIBBLE,
    TACKLE,
    SHOT,
    DEFLECTION,
    SAVE,
    WOODWORK,
    MISS,
    GOAL_NET,
    CORNER,
    FREE_KICK,
    PENALTY,
    THROW_IN,
    OFFSIDE,
    VAR_CHECK,
    FOUL_CARD,
    INJURY_STOP,
}

enum class MatchWeather(val label: String, val emoji: String, val xgMult: Double, val foulMult: Double, val staminaMult: Float) {
    CLEAR("صافي ومعتدل", "☀️", 1.0, 1.0, 1.0f),
    RAIN("أمطار خفيفة", "🌧️", 0.94, 1.18, 1.10f),
    WIND("رياح قوية", "💨", 0.92, 1.05, 1.06f),
    HEAT("طقس حار", "🌡️", 0.96, 0.95, 1.18f),
}

enum class PitchCondition(val label: String, val emoji: String, val xgMult: Double, val injuryMult: Double) {
    EXCELLENT("أرضية ممتازة", "🌿", 1.02, 0.92),
    WET("عشب مبلل وسريع", "💧", 0.97, 1.12),
    WORN("أرضية متآكلة", "🟫", 0.91, 1.24),
}

enum class RefereeStrictness(val label: String, val foulMult: Double, val cardMult: Double) {
    LENIENT("متساهل", 0.85, 0.78),
    BALANCED("متوازن", 1.0, 1.0),
    STRICT("صارم", 1.18, 1.32),
}

enum class HighlightMode(val label: String, val spawnBonus: Double, val delayMult: Float) {
    KEY("أبرز اللقطات", -0.05, 0.82f),
    EXTENDED("ممتدة", 0.04, 1.0f),
    FULL_2D("كامل 2D", 0.14, 1.12f),
    COMMENTARY("نصي فقط", -0.10, 0.52f),
}

data class MatchAtmosphereInfo(
    val weather: MatchWeather = MatchWeather.CLEAR,
    val pitch: PitchCondition = PitchCondition.EXCELLENT,
    val refereeName: String = "حكم المباراة",
    val refereeStrictness: RefereeStrictness = RefereeStrictness.BALANCED,
    val stadiumName: String = "استاد النادي",
    val attendance: Int = 24000,
    val capacity: Int = 35000,
    val isDerby: Boolean = false,
    val homeCrowdBoost: Double = 1.05,
    val tacticalFamiliarity: Float = 0.82f,
    val homePredictedLineup: List<String> = emptyList(),
    val awayPredictedLineup: List<String> = emptyList(),
    val opponentReport: String = "",
)

data class PassLink(
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val side: Int,
    val count: Int = 1,
)

data class MatchAnalyticsSnapshot(
    // 6 columns x 4 rows heat grid for home & away touches (24 cells)
    val homeHeatGrid: List<Int> = List(24) { 0 },
    val awayHeatGrid: List<Int> = List(24) { 0 },
    val passLinks: List<PassLink> = emptyList(),
    val varChecks: Int = 0,
    val varOverturned: Int = 0,
    val offsidesHome: Int = 0,
    val offsidesAway: Int = 0,
    val penaltiesHome: Int = 0,
    val penaltiesAway: Int = 0,
    val freeKicksHome: Int = 0,
    val freeKicksAway: Int = 0,
    val throwInsHome: Int = 0,
    val throwInsAway: Int = 0,
    val tacklesHome: Int = 0,
    val tacklesAway: Int = 0,
)

data class HighlightFrame(
    val stepKind: HighlightStepKind,
    val ballX: Float, // 0..1 left-to-right (home attacks right -> x=1.0, away attacks left -> x=0.0)
    val ballY: Float, // 0..1 top-to-bottom
    val actorX: Float,
    val actorY: Float,
    val targetX: Float = ballX,
    val targetY: Float = ballY,
    val attackingSide: Int,
    val lineText: String,
    val showPassLine: Boolean = false,
    val showShotArc: Boolean = false,
    val triggerNetRipple: Boolean = false,
    val actorName: String = "",
    val secondaryName: String = "",
    val keeperDiveY: Float = 0.5f,
    val offsideLineX: Float? = null,
    val isOverlap: Boolean = false,
    val isVarReview: Boolean = false,
)

data class ActiveHighlight(
    val id: String,
    val minute: Int,
    val stoppageMinute: Int = 0,
    val attackingSide: Int,
    val primaryPlayerId: String,
    val primaryPlayerName: String,
    val secondaryPlayerName: String = "",
    val keeperName: String = "",
    val frames: List<HighlightFrame>,
    val currentFrameIndex: Int = 0,
    val xg: Double = 0.0,
    // Deferred outcome committed ONLY when highlight reaches its final frame (no spoilers!)
    val outcomeKind: MatchEventKind,
    val outcomeCommentary: String,
    val outcomeBadge: String = "",
    val causesGoal: Boolean = false,
    val causesShot: Boolean = false,
    val causesShotOnTarget: Boolean = false,
    val causesBigChance: Boolean = false,
    val causesCorner: Boolean = false,
    val causesFoul: Boolean = false,
    val causesYellowCard: Boolean = false,
    val causesRedCard: Boolean = false,
    val causesInjury: Boolean = false,
    val injuryName: String = "",
    val injuryMatchesOut: Int = 0,
    val targetPlayerIdForCardOrInjury: String = "",
    val targetSideForCardOrInjury: Int = 0,
    val committed: Boolean = false,
    val causesOffside: Boolean = false,
    val causesVarCheck: Boolean = false,
    val varDisallowedGoal: Boolean = false,
    val causesPenalty: Boolean = false,
    val causesFreeKick: Boolean = false,
    val causesThrowIn: Boolean = false,
    val causesTackle: Boolean = false,
    val fromX: Float = 0.5f,
    val fromY: Float = 0.5f,
    val toX: Float = 0.5f,
    val toY: Float = 0.5f,
)

data class LiveMatchStats(
    val homePossessionTicks: Int = 1,
    val awayPossessionTicks: Int = 1,
    val homeShots: Int = 0,
    val awayShots: Int = 0,
    val homeOnTarget: Int = 0,
    val awayOnTarget: Int = 0,
    val homeXg: Double = 0.0,
    val awayXg: Double = 0.0,
    val homeBigChances: Int = 0,
    val awayBigChances: Int = 0,
    val homeCorners: Int = 0,
    val awayCorners: Int = 0,
    val homeFouls: Int = 0,
    val awayFouls: Int = 0,
    val homeYellows: Int = 0,
    val awayYellows: Int = 0,
    val homeReds: Int = 0,
    val awayReds: Int = 0,
) {
    val homePossessionPct: Int
        get() {
            val total = (homePossessionTicks + awayPossessionTicks).coerceAtLeast(1)
            return ((homePossessionTicks * 100.0) / total).toInt().coerceIn(22, 78)
        }
}

data class ShoutReactionSummary(
    val shoutLabel: String,
    val positiveCount: Int,
    val neutralCount: Int,
    val negativeCount: Int,
    val message: String,
    val minute: Int,
)

data class PlayerMatchRating(
    val playerId: String,
    val name: String,
    val posCode: String,
    val rating: Float,
    val goalsScored: Int,
    val yellowCards: Int = 0,
    val redCard: Boolean = false,
    val injured: Boolean = false,
    val isSub: Boolean = false,
    val finalStamina: Int = 100,
    val minutesPlayed: Int = 90,
)

data class RoundFixtureResult(
    val homeName: String,
    val awayName: String,
    val homeGoals: Int,
    val awayGoals: Int,
    val isMyMatch: Boolean,
)

enum class MatchPhase {
    PREVIEW,
    FIRST_HALF,
    HALFTIME,
    SECOND_HALF,
    FULL_TIME
}

data class PressAnswer(
    val id: String,
    val label: String,
    val reaction: String,
    val moraleDelta: Int = 0,
    val trustDelta: Int = 0,
)

data class PressQuestion(
    val id: String,
    val journalist: String,
    val question: String,
    val answers: List<PressAnswer>,
    val chosenAnswerId: String = "",
)

data class LiveMatchSession(
    val roundNumber: Int,
    val homeTeamId: Int,
    val awayTeamId: Int,
    val homeTeamName: String,
    val awayTeamName: String,
    val homeColorHex: Long,
    val awayColorHex: Long,
    val homeLogoUrl: String = "",
    val awayLogoUrl: String = "",
    val homeStrength: Int,
    val awayStrength: Int,
    val mySideIndex: Int,
    val startTacticScored: Double,
    val startTacticConceded: Double,
    val expectedHome: Double,
    val expectedAway: Double,
    val possessionHome: Int,
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val homeShots: Int = 0,
    val awayShots: Int = 0,
    val currentMinute: Int = 0,
    val phase: MatchPhase = MatchPhase.PREVIEW,
    val halfMinutes: List<Int> = emptyList(),
    val eventIndex: Int = 0,
    val feed: List<MatchEvent> = emptyList(),
    val goalScorersByPlayerId: Map<String, Int> = emptyMap(),
    val ratings: List<PlayerMatchRating> = emptyList(),
    val manOfMatch: PlayerMatchRating? = null,
    val halftimeSubUsed: Boolean = false,
    val halftimeSubNote: String = "",
    val halftimeTalkApplied: String = "",
    val otherResults: List<RoundFixtureResult> = emptyList(),
    val matchRewardMoney: Int = 0,
    val gateIncome: Float = 0f,
    val wagesPaid: Float = 0f,
    val trustDelta: Int = 0,
    val moraleDelta: Int = 0,
    val boardReviewNote: String = "",
    val speedMultiplier: Int = 1,
    val dangerousOpponents: List<Player> = emptyList(),
    val assistantAdvice: String = "",
    val lastGoalBanner: String? = null,
    // Phase 2 FM Upgrade: Live subs, live mentality & post-match press conference
    val subsUsed: Int = 0,
    val maxSubs: Int = 5,
    val liveMentalityIndex: Int = 2,
    val pressQuestions: List<PressQuestion> = emptyList(),
    // Deep Live Match Engine fields
    val liveFormationIndex: Int = 0,
    val livePressingIndex: Int = 0, // 0..4 maps to GameConstants.DEF_STYLES
    val subWindowsUsed: Int = 0,
    val maxSubWindows: Int = 3,
    val windowOpenThisPause: Boolean = false,
    val isPaused: Boolean = false,
    val forcedPauseReason: String? = null,
    val injuryAlertPlayerId: String? = null,
    val stoppageMinutes: Int = 0,
    val stoppageElapsed: Int = 0,
    val liveHomePlayers: List<LivePlayerState> = emptyList(),
    val liveAwayPlayers: List<LivePlayerState> = emptyList(),
    val activeHighlight: ActiveHighlight? = null,
    val stats: LiveMatchStats = LiveMatchStats(),
    val momentumTimeline: List<Float> = emptyList(), // -1f (away) .. +1f (home)
    val shoutCooldownUntil: Int = 0,
    val lastShoutSummary: ShoutReactionSummary? = null,
    val lastHalftimeSummary: String = "",
    val halftimeTalkAttackMult: Double = 1.0,
    val halftimeTalkDefenseMult: Double = 1.0,
    val ambientBallX: Float = 0.5f,
    val ambientBallY: Float = 0.5f,
    val goalBannerTicksLeft: Int = 0,
    val lastNetRippleSide: Int = -1, // 0=left goal (away scored), 1=right goal (home scored)
    val cardBanner: String? = null,
    val cardBannerIsRed: Boolean = false,
    val cardBannerTicksLeft: Int = 0,
    val quietMinutesSinceHighlight: Int = 0,
    val myTeamMoraleLive: Int = 60,
    val homeBaseCaptainName: String = "",
    val awayBaseCaptainName: String = "",
    // Phase 4 Match Day Upgrade (backward-compatible defaults)
    val atmosphere: MatchAtmosphereInfo = MatchAtmosphereInfo(),
    val preMatchPressQuestions: List<PressQuestion> = emptyList(),
    val preMatchTalkApplied: String = "",
    val preMatchTalkAttackMult: Double = 1.0,
    val preMatchTalkDefenseMult: Double = 1.0,
    val highlightMode: HighlightMode = HighlightMode.EXTENDED,
    val lastReplayHighlight: ActiveHighlight? = null,
    val isReplaying: Boolean = false,
    val liveTempoIndex: Int = 1, // 0=بطيء، 1=متوازن، 2=سريع، 3=خاطف
    val liveWidthIndex: Int = 1, // 0=ضيق، 1=متوازن، 2=واسع
    val liveTimeWasting: Boolean = false,
    val extraTimeSubAllowed: Boolean = false,
    val varBannerText: String? = null,
    val varBannerTicksLeft: Int = 0,
    val analytics: MatchAnalyticsSnapshot = MatchAnalyticsSnapshot(),
    val postMatchAnalysis: List<String> = emptyList(),
    val fanReactionText: String = "",
    val otherRoundHighlights: List<String> = emptyList(),
    // Phase 1 Items #3 & #4 active tactical modifiers inside live match
    val activeOppositionInstructions: List<OppositionInstruction> = emptyList(),
    val activeMatchPlans: List<MatchPlanRule> = emptyList(),
    val triggeredPlanIds: Set<String> = emptySet(),
) {
    val myLivePlayers: List<LivePlayerState>
        get() = if (mySideIndex == 0) liveHomePlayers else liveAwayPlayers
    val oppLivePlayers: List<LivePlayerState>
        get() = if (mySideIndex == 0) liveAwayPlayers else liveHomePlayers
    val clockLabel: String
        get() = when {
            phase == MatchPhase.PREVIEW -> "0'"
            phase == MatchPhase.HALFTIME -> "استراحة"
            phase == MatchPhase.FULL_TIME -> "نهاية"
            stoppageElapsed > 0 -> "${currentMinute}+$stoppageElapsed'"
            else -> "$currentMinute'"
        }
    val canOpenSubWindow: Boolean
        get() = subsUsed < maxSubs && (
            phase == MatchPhase.HALFTIME ||
                windowOpenThisPause ||
                subWindowsUsed < maxSubWindows
            )
    val subWindowsRemaining: Int
        get() = (maxSubWindows - subWindowsUsed).coerceAtLeast(0)
    val subsRemaining: Int
        get() = (maxSubs - subsUsed).coerceAtLeast(0)
    val myGoalsNow: Int get() = if (mySideIndex == 0) homeGoals else awayGoals
    val oppGoalsNow: Int get() = if (mySideIndex == 0) awayGoals else homeGoals
}

data class ScorerEntry(
    val playerName: String,
    val clubName: String,
    val clubColorHex: Long,
    val posCode: String,
    val goals: Int,
    val isMine: Boolean,
)

data class TacticEffectSummary(
    val mentalityName: String,
    val scoredFactor: Double,
    val concededFactor: Double,
)
