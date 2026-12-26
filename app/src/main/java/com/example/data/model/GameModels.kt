package com.example.data.model

data class Player(
    val id: String,
    val name: String,
    val group: String,         // "حارس", "دفاع", "وسط", "هجوم"
    val posCode: String,       // "GK", "CB", "RB", "LB", "DM", "CM", "AM", "RM", "LM", "RW", "LW", "ST", "CF", "SS"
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

data class ContinentalState(
    val tournamentName: String = "دوري أبطال أفريقيا",
    val stage: String = "دور المجموعات",
    val matchday: Int = 0, // 0..6 for groups
    val groups: List<List<ContinentalGroupRow>> = emptyList(),
    val knockouts: List<CupFixture> = emptyList(),
    val myGroupIndex: Int = 0,
    val championName: String = "",
    val eliminated: Boolean = false,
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

data class CompetitionsState(
    val domesticCup: DomesticCupState = DomesticCupState(),
    val superCup: SuperCupState = SuperCupState(),
    val continental: ContinentalState = ContinentalState(),
    val nationalTeam: NationalTeamState = NationalTeamState(),
    val leagueTier: Int = 1, // 1=الممتاز, 2=الدرجة الأولى, 3=الدرجة الثانية
    val lastTierEvent: String = "",
    val playoffPending: Boolean = false,
    val playoffOpponent: String = "",
    val trophies: List<String> = emptyList(),
)

data class StaffMember(
    val id: String,
    val role: String,
    val name: String,
    val level: Int = 1, // 1..5
    val salary: Float = 0.2f,
    val bonusDesc: String = "",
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
    RED_CARD, INJURY, SUB, TACTIC, SHOUT, TALK, CORNER, FOUL, HALFTIME, FULL_TIME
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
    CROSS,
    DRIBBLE,
    SHOT,
    SAVE,
    WOODWORK,
    MISS,
    GOAL_NET,
    FOUL_CARD,
    INJURY_STOP,
}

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
