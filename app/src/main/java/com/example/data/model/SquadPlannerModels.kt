package com.example.data.model

/**
 * Coverage health status for a single position in a given projected season.
 */
enum class DepthHealth(val labelAr: String) {
    CRITICAL("ثغرة حرجة"),
    THIN("نقص عمق"),
    CONTRACT_RISK("خطر عقد"),
    COVERED("مغطّى"),
}

/**
 * Where a depth-chart entry comes from in the projected season.
 */
enum class PlannerEntrySource(val labelAr: String) {
    FIRST_TEAM("الفريق الأول"),
    LOAN_RETURN("عائد من إعارة"),
    YOUTH_PROSPECT("ناشئ صاعد"),
}

/**
 * How the player fits the target position.
 */
enum class PlannerFit(val labelAr: String) {
    PRIMARY("أساسي"),
    SECONDARY("ثانوي"),
}

/**
 * A single player row inside a position's depth chart for a projected season.
 */
data class SquadPlannerEntry(
    val playerId: String,
    val playerIndex: Int, // >= 0 if in myTeam.players, else -1
    val name: String,
    val source: PlannerEntrySource,
    val fit: PlannerFit,
    val primaryPosCode: String,
    val projectedAge: Int,
    val projectedRating: Int,
    val currentRating: Int,
    val potential: Int,
    val contractYearsLeft: Int, // remaining years at start of projected season
    val isExpiringThisSeason: Boolean,
    val isDepartingByThen: Boolean, // contract expired or loaned-in player left
    val isLoanedIn: Boolean,
    val isAgeRisk: Boolean, // projected age >= 34 (GK >= 36)
    val originClubNote: String = "",
)

/**
 * Full depth chart column/card for a single position across the selected season offset.
 */
data class SquadPlannerPositionRow(
    val posCode: String,
    val labelAr: String,
    val groupAr: String, // "حراسة", "دفاع", "وسط", "هجوم"
    val isInActiveFormation: Boolean,
    val slotsInFormation: Int,
    val health: DepthHealth,
    val entries: List<SquadPlannerEntry>,
    val activeCount: Int,
    val departingCount: Int,
    val returningLoaneesCount: Int,
    val youthProspectsCount: Int,
)

/**
 * Complete snapshot of the club's 3-season Squad Planner for a given offset (0, 1, 2).
 */
data class SquadPlannerSnapshot(
    val seasonOffset: Int, // 0 = current, 1 = next, 2 = +2 seasons
    val seasonNumber: Int,
    val seasonLabelAr: String,
    val formationName: String,
    val positions: List<SquadPlannerPositionRow>,
    val coveredCount: Int,
    val gapCount: Int, // CRITICAL + THIN
    val expiringContractsCount: Int,
    val departingLoansInCount: Int,
    val returningLoaneesCount: Int,
    val youthProspectsCount: Int,
)
