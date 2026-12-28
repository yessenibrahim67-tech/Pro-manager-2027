package com.example.data.model

enum class CoachingLicence(
    val label: String,
    val shortLabel: String,
    val costMillions: Int,
    val requiredWins: Int,
    val reputationBonus: Int,
) {
    NATIONAL_C("رخصة تدريب وطنية C", "C", costMillions = 0, requiredWins = 0, reputationBonus = 0),
    NATIONAL_B("رخصة تدريب وطنية B", "B", costMillions = 3, requiredWins = 3, reputationBonus = 6),
    CONTINENTAL_A("رخصة قارية A", "A", costMillions = 7, requiredWins = 8, reputationBonus = 10),
    PRO("رخصة Pro الاحترافية", "Pro", costMillions = 12, requiredWins = 15, reputationBonus = 15);

    fun next(): CoachingLicence? {
        val values = entries
        return if (ordinal + 1 < values.size) values[ordinal + 1] else null
    }
}

data class FacilityUpgradeProject(
    val facilityKey: String,   // "stadium", "training", "medical"
    val label: String,
    val targetLevel: Int,
    val roundsTotal: Int,
    val roundsRemaining: Int,
    val costPaid: Int,
) {
    val progress: Float
        get() {
            if (roundsTotal <= 0) return 1f
            return ((roundsTotal - roundsRemaining).toFloat() / roundsTotal.toFloat()).coerceIn(0f, 1f)
        }
}

data class MonthlyFinanceReport(
    val monthIndex: Int,
    val season: Int,
    val income: Float,
    val expenses: Float,
    val net: Float,
    val merchandiseIncome: Float = 0f,
    val youthCost: Float = 0f,
    val travelCost: Float = 0f,
    val ffpStatus: String = FfpStatus.COMPLIANT.label,
    val summary: String = "",
)

data class TrophyRecord(
    val title: String,
    val season: Int,
    val clubName: String,
    val detail: String = "",
)

data class InterviewOption(
    val id: String,
    val label: String,
    val bonusBudgetMillions: Int = 0,
    val bonusTrust: Int = 0,
    val bonusReputation: Int = 0,
    val feedback: String = "",
)

data class InterviewQuestion(
    val id: String,
    val prompt: String,
    val options: List<InterviewOption>,
)

data class NationalTeamJobOffer(
    val nationName: String,
    val fifaRank: Int,
    val targetDesc: String,
    val reputationRequired: Int,
    val reputationBonus: Int,
)

data class CareerBoardState(
    val managerReputation: Int = 45,          // 1..99
    val licence: CoachingLicence = CoachingLicence.NATIONAL_C,
    val boardWarnings: Int = 0,               // 0..3 before sacking
    val maxBoardWarnings: Int = 3,
    val fanExpectationLabel: String = "",
    val activeUpgrades: List<FacilityUpgradeProject> = emptyList(),
    val monthlyReports: List<MonthlyFinanceReport> = emptyList(),
    val trophies: List<TrophyRecord> = emptyList(),
    val merchandiseTotal: Float = 0f,
    val youthCostTotal: Float = 0f,
    val travelCostTotal: Float = 0f,
    val penalizedObjectiveIds: Set<String> = emptySet(),
    val activeNationalJob: String = "",
    val lastMonthReportRound: Int = 0,
    val careerClubsHistory: List<String> = emptyList(),
)
