package com.example.data.model

enum class DataSourceTag(val label: String) {
    REAL("بيانات رسمية"),
    ESTIMATED("تقدير"),
    GENERATED("لاعب محاكى"),
}

enum class DealType(val label: String, val shortLabel: String) {
    PERMANENT("انتقال نهائي", "شراء"),
    LOAN("إعارة", "إعارة"),
    EXCHANGE_CASH("تبادل لاعب + كاش", "تبادل"),
}

enum class LoanBuyOption(val label: String) {
    NONE("إعارة فقط"),
    OPTIONAL("خيار شراء"),
    MANDATORY("إلزامية شراء"),
}

enum class BidDeadline(val label: String, val clubPatienceBonus: Int, val rivalRiskMult: Float) {
    IMMEDIATE("رد فوري", -8, 0.7f),
    HOURS_24("24 ساعة", 0, 1.0f),
    WINDOW_END("قبل إغلاق القيد", 6, 1.45f),
}

enum class SquadRole(val label: String, val playingTimePct: Int, val wageMult: Float) {
    STAR("نجم الفريق", 90, 1.18f),
    STARTER("أساسي مهم", 75, 1.05f),
    ROTATION("تدوير", 50, 0.94f),
    BACKUP("بديل", 25, 0.85f),
    PROSPECT("موهبة للمستقبل", 20, 0.78f),
}

enum class TransferPromise(val label: String, val shortLabel: String) {
    STARTING_XI("ضمان اللعب أساسياً", "أساسي مضمون"),
    CONTRACT_IMPROVE("تحسين العقد بعد موسم", "تحسين العقد"),
    TROPHY_PUSH("المنافسة على البطولات", "بطولات"),
    CONTINENTAL("المشاركة القارية / الأوروبية", "لعب قاري"),
}

enum class NegotiationStage {
    CLUB,
    PLAYER_AGENT,
    COMPLETED,
    FAILED,
}

enum class AgentStyle(val label: String) {
    GREEDY("طماع"),
    BALANCED("متوازن"),
    AMBITIOUS("طموح"),
    PATIENT("متفهم"),
    TOUGH("صعب المراس"),
}

enum class MarketScope(val label: String) {
    ALL("العالم كله"),
    LEAGUE("دوريّي فقط"),
    ABROAD("خارج الدوري"),
    MY_CLUB("فريقي"),
    SHORTLIST("المختصرة"),
}

enum class MarketSortBy(val label: String) {
    RATING("القوة"),
    POTENTIAL("الإمكانية"),
    PRICE("القيمة"),
    WAGE("الراتب"),
    AGE("السن"),
    CONTRACT("العقد"),
    NAME("الاسم"),
}

enum class MarketStatusFilter(val label: String) {
    ALL("كل الحالات"),
    TRANSFER_LISTED("معروض للبيع"),
    LOAN_LISTED("معروض للإعارة"),
    UNHAPPY("غير سعيد"),
    EXPIRING("عقد ينتهي"),
}

enum class MarketAgeFilter(val label: String) {
    ALL("كل الأعمار"),
    U21("تحت 21"),
    PRIME("21–26"),
    PEAK("27–30"),
    VETERAN("+30"),
}

data class WorldClub(
    val id: String,              // e.g. "w:eng.1:real_madrid" or matches league team id when loaded
    val name: String,
    val leagueSlug: String,
    val leagueName: String,
    val country: String,
    val reputation: Int,         // 40..98
    val financialPower: Int,     // 1..5
    val playsContinental: Boolean = false,
    val colorHex: Long = 0xFF39C6E6L,
    val logoUrl: String = "",
    val players: List<Player> = emptyList(),
    val isRealFetched: Boolean = false,
)

data class ClubBidTerms(
    val dealType: DealType = DealType.PERMANENT,
    val upfrontFee: Int = 1,
    val installmentsTotal: Int = 0,     // paid over installmentYears
    val installmentSeasons: Int = 2,    // 2..3
    val addOnAmount: Int = 0,           // conditional bonus (apps/goals/trophy)
    val sellOnPct: Int = 0,             // 0..40%
    val buyBackClause: Int = 0,         // 0 = none
    val deadline: BidDeadline = BidDeadline.HOURS_24,
    // Loan fields
    val loanFee: Int = 0,
    val loanWageSplitPct: Int = 50,     // % paid by buying club (us)
    val loanBuyOption: LoanBuyOption = LoanBuyOption.NONE,
    val loanBuyFee: Int = 0,
    val loanMinMinutesPct: Int = 50,
    val loanAllowRecall: Boolean = true,
    val loanMatches: Int = 14,
    // Exchange + Cash fields
    val exchangePlayerIds: List<String> = emptyList(),
) {
    val totalCashCommitment: Int
        get() = when (dealType) {
            DealType.LOAN -> loanFee
            else -> upfrontFee + installmentsTotal + addOnAmount
        }
}

data class PlayerContractTerms(
    val wage: Float = 0.5f,
    val years: Int = 3,
    val signingBonus: Float = 0.5f,
    val agentFee: Float = 0.3f,
    val squadRole: SquadRole = SquadRole.STARTER,
    val releaseClause: Int = 0,         // 0 = none
    val promises: List<TransferPromise> = emptyList(),
)

data class AgentPersona(
    val name: String,
    val style: AgentStyle,
    val greedFactor: Float,             // 0.85..1.30
    val patienceStart: Int,             // 50..90
)

data class NegotiationMessage(
    val sender: String,                 // "النادي", "الوكيل", "أنت", "منافس"
    val text: String,
    val isRejection: Boolean = false,
    val isAccepted: Boolean = false,
)

data class RivalBidInfo(
    val clubName: String,
    val leagueName: String,
    val bidAmount: Int,
    val isUrgent: Boolean = false,
)

data class NegotiationSession(
    val playerId: String,
    val playerName: String,
    val playerPosCode: String,
    val playerGroup: String,
    val playerAge: Int,
    val playerRating: Int,
    val playerPotential: Int,
    val playerPhotoUrl: String = "",
    val playerDataSource: DataSourceTag = DataSourceTag.ESTIMATED,
    val sellerClubId: String,           // "l:<int>" for league teams or "w:..." for world clubs
    val sellerClubNumericId: Int = -1,
    val sellerClubName: String,
    val sellerLeagueSlug: String = "",
    val sellerLeagueName: String = "",
    val sellerLogoUrl: String = "",
    val sellerReputation: Int = 65,
    val buyerReputation: Int = 65,
    val isRivalClub: Boolean = false,
    val isEstimatedValue: Boolean = false,
    val stage: NegotiationStage = NegotiationStage.CLUB,
    val roundCount: Int = 0,
    val clubPatience: Int = 85,
    val agentPatience: Int = 80,
    val askingPrice: Int = 5,
    val estimatedWage: Float = 0.5f,
    val clubTerms: ClubBidTerms = ClubBidTerms(),
    val clubCounterTerms: ClubBidTerms? = null,
    val agentPersona: AgentPersona = AgentPersona("وكيل معتمد", AgentStyle.BALANCED, 1.0f, 75),
    val playerTerms: PlayerContractTerms = PlayerContractTerms(),
    val playerCounterTerms: PlayerContractTerms? = null,
    val rivalBids: List<RivalBidInfo> = emptyList(),
    val rejectionReasons: List<String> = emptyList(),
    val history: List<NegotiationMessage> = emptyList(),
    val isPendingPreAgreement: Boolean = false,
    val lockedOutUntilDay: Int = 0,
    val dealSummaryNote: String = "",
)

data class ScoutingAssignment(
    val playerId: String,
    val playerName: String,
    val clubName: String,
    val leagueName: String,
    val progressPct: Int,               // 0..100
    val daysRemaining: Int,
    val estimatedAccuracy: Int,         // 40..100 based on scout level
    val costPaid: Int = 1,
)

data class InstallmentObligation(
    val id: String,
    val playerName: String,
    val counterpartyClub: String,
    val amountPerSeason: Int,
    val remainingSeasons: Int,
    val isPayable: Boolean = true,      // true = we pay, false = we receive
)

data class ActiveTransferClause(
    val id: String,
    val playerId: String,
    val playerName: String,
    val counterpartyClub: String,
    val sellOnPct: Int = 0,
    val buyBackFee: Int = 0,
    val addOnAmount: Int = 0,
    val addOnPaid: Boolean = false,
    val isSellingClubClause: Boolean = false, // true = WE owe seller if we sell / hit bonus
)

data class PendingTransfer(
    val id: String,
    val player: Player,
    val fromClubId: String,
    val fromClubName: String,
    val toClubName: String,
    val terms: ClubBidTerms,
    val contract: PlayerContractTerms,
    val arrivesOnWindow: String,
)

data class SavedMarketFilter(
    val id: String,
    val name: String,
    val filters: MarketFilters,
)

data class MarketFilters(
    val scope: MarketScope = MarketScope.ALL,
    val leagueFilter: String = "الكل",
    val clubFilter: String = "الكل",
    val groupFilter: String = "الكل",
    val positionFilter: String = "الكل",
    val nationalityFilter: String = "الكل",
    val ageFilter: MarketAgeFilter = MarketAgeFilter.ALL,
    val minAge: Int = 16,
    val maxAge: Int = 45,
    val maxPriceMillions: Int = 250,
    val minValueMillions: Double = 0.0,
    val maxValueMillions: Double = 250.0,
    val maxWageMillions: Double = 50.0,
    val minRating: Int = 45,
    val minPotential: Int = 45,
    val contractExpiryMaxYears: Int = 5,
    val preferredFootFilter: String = "الكل",
    val minHeightCm: Int = 155,
    val maxHeightCm: Int = 210,
    val statusFilter: MarketStatusFilter = MarketStatusFilter.ALL,
    val attrKey: String = "الكل",
    val minAttrValue: Int = 0,
    val onlyExpiringContract: Boolean = false,
    val onlyListedOrUnhappy: Boolean = false,
    val includeMyClub: Boolean = true,
    val sortBy: MarketSortBy = MarketSortBy.RATING,
    val sortAsc: Boolean = false,
)

data class DeepMarketListing(
    val listing: MarketListing,
    val worldClubId: String,            // "l:<id>" or "w:..."
    val leagueSlug: String,
    val leagueName: String,
    val country: String,
    val clubReputation: Int,
    val playsContinental: Boolean,
    val isRival: Boolean,
    val isTransferListed: Boolean,
    val isUnhappy: Boolean,
    val isFromWorldCatalog: Boolean,
    val knowledgePct: Int,              // 0..100
    val ratingDisplay: String,          // e.g. "82" or "78–86"
    val ratingLow: Int,
    val ratingHigh: Int,
    val potentialDisplay: String,       // e.g. "89" or "83–93"
    val wageDisplay: String,
    val dataSourceTag: DataSourceTag,
    val isDataEstimated: Boolean,
    val pros: List<String> = emptyList(),
    val cons: List<String> = emptyList(),
    val interestLevel: String = "متوسط", // "مرتفع", "متوسط", "منخفض", "صعب جداً"
    val activeRivalBids: Int = 0,
    val isBeingScouted: Boolean = false,
    val marketValueMillions: Double = 0.0,
    val askingPriceMillions: Double = 0.0,
    val isLoanListed: Boolean = false,
    val isMyClub: Boolean = false,
)

data class InboundLoanContract(
    val player: Player,
    val parentClubId: String,
    val parentClubName: String,
    val matchesRemaining: Int,
    val totalMatches: Int,
    val wageSplitPct: Int,
    val buyOption: LoanBuyOption,
    val buyFee: Int,
    val minMinutesPct: Int,
    val allowRecall: Boolean,
    val minutesPlayedOnLoan: Int = 0,
)
