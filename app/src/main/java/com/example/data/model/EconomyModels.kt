package com.example.data.model

enum class FfpStatus(val label: String) {
    COMPLIANT("مطابق للوائح"),
    WATCHLIST("تحت المراقبة"),
    WARNING("تحذير رسمي"),
    BREACH("مخالفة مالية"),
    EMBARGO("حظر قيد وتعاقدات"),
}

enum class FinanceCategory(val label: String, val isIncome: Boolean) {
    TICKETS("تذاكر المباريات", true),
    TV("حقوق البث التلفزيوني", true),
    SPONSORS("عقود الرعاية", true),
    PRIZE("جوائز البطولات", true),
    SALES("مبيعات اللاعبين", true),
    WAGES("رواتب اللاعبين", false),
    STAFF("رواتب الطاقم الفني", false),
    FACILITIES("صيانة المرافق والملعب", false),
    DEBT("خدمة الديون والفوائد", false),
    TRANSFERS("شراء اللاعبين والعمولات", false),
    FFP_FINE("غرامات اللعب المالي النظيف", false),
}

data class LeagueEconomyProfile(
    val leagueSlug: String,
    val label: String,
    val tier: Int,
    val revenueScale: Float,
    val wageScale: Float,
    val budgetScale: Float,
    val tvRightsPerSeason: Float,
    val prizePoolBase: Int,
    val ffpWageRatioLimit: Float,    // max wages / revenue before FFP flag (e.g. 0.78f)
    val ffpNetLossLimit: Float,      // max allowed season net loss in millions
    val minSafeBudget: Int,
    val maxHealthyBudget: Int,
)

data class ClubDebt(
    val id: String,
    val lenderName: String,
    val principalRemaining: Float,
    val annualInterestPct: Int,      // e.g. 6..12%
    val paymentPerSeason: Float,
    val remainingSeasons: Int,
    val purpose: String = "تطوير المرافق والاستثمار",
)

data class PrizeScheduleItem(
    val id: String,
    val competition: String,
    val description: String,
    val amount: Int,
    val dueRound: Int,               // round number in current season when paid
    val paid: Boolean = false,
)

data class FinanceLedgerEntry(
    val season: Int,
    val round: Int,
    val category: FinanceCategory,
    val label: String,
    val amount: Float,               // positive for income, negative for expense
)

data class EconomySeasonTotals(
    val ticketIncome: Float = 0f,
    val tvIncome: Float = 0f,
    val sponsorIncome: Float = 0f,
    val prizeIncome: Float = 0f,
    val transferSales: Float = 0f,
    val wageExpense: Float = 0f,
    val staffExpense: Float = 0f,
    val facilityExpense: Float = 0f,
    val debtExpense: Float = 0f,
    val transferSpend: Float = 0f,
    val ffpFines: Float = 0f,
) {
    val totalIncome: Float get() = ticketIncome + tvIncome + sponsorIncome + prizeIncome + transferSales
    val totalOperatingIncome: Float get() = ticketIncome + tvIncome + sponsorIncome + prizeIncome
    val totalExpense: Float get() = wageExpense + staffExpense + facilityExpense + debtExpense + transferSpend + ffpFines
    val operatingExpense: Float get() = wageExpense + staffExpense + facilityExpense + debtExpense
    val seasonNet: Float get() = totalIncome - totalExpense
    val wageToRevenueRatio: Float get() = if (totalOperatingIncome <= 0.1f) 1f else (wageExpense + staffExpense) / totalOperatingIncome
}

data class AgentRelationship(
    val agentName: String,
    val trustScore: Int = 50,        // 0..100
    val dealsDone: Int = 0,
    val walkAways: Int = 0,
    val lastOutcome: String = "علاقة مهنية جديدة",
)

data class DealReaction(
    val id: String,
    val season: Int,
    val round: Int,
    val playerName: String,
    val headline: String,
    val boardGrade: String,          // "A+", "A", "B", "C", "D", "F"
    val boardDelta: Int,
    val boardComment: String,
    val fanGrade: String,
    val fanDelta: Int,
    val fanComment: String,
)

data class PlayerCareerEntry(
    val season: Int,
    val clubName: String,
    val leagueName: String,
    val appearances: Int = 0,
    val goals: Int = 0,
    val avgRating: Float = 6.5f,
    val note: String = "",
)

data class RelegationClauseSummary(
    val playersAffected: Int = 0,
    val wageSavedPerMatch: Float = 0f,
    val revenueCutPct: Int = 0,
    val summary: String = "",
)
