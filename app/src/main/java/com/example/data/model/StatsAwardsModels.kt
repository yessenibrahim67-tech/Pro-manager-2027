package com.example.data.model

enum class WorldAwardCategory(val label: String, val badge: String) {
    BALLON_DOR("الكرة الذهبية (Ballon d'Or)", "🏆"),
    KOPA("جائزة كوبا (أفضل شاب عالمياً)", "🌟"),
    YASHIN("جائزة ياشين (أفضل حارس)", "🧤"),
    FIFA_BEST("FIFA The Best", "👑"),
    PUSKAS("جائزة بوشكاش (أجمل هدف)", "⚽"),
    BEST_CLUB("أفضل نادي في العالم", "🏟️"),
    BEST_COACH("أفضل مدرب في العالم", "🎩"),
}

enum class StatsMetric(val label: String) {
    GOALS("الأهداف"),
    ASSISTS("الصناعة"),
    CONTRIBUTIONS("المساهمات"),
    CHANCES("الفرص"),
    CLEAN_SHEETS("شباك نظيفة"),
    SAVES("التصديات"),
    RATING("التقييم"),
    MINUTES("الدقائق"),
    APPEARANCES("المشاركات"),
    CARDS("البطاقات"),
}

data class PlayerCompStats(
    val playerId: String,
    val playerName: String,
    val clubName: String,
    val posCode: String,
    val isMine: Boolean,
    val competition: String = "الدوري",
    val age: Int = 24,
    val appearances: Int = 0,
    val minutes: Int = 0,
    val goals: Int = 0,
    val assists: Int = 0,
    val chancesCreated: Int = 0,
    val cleanSheets: Int = 0,
    val saves: Int = 0,
    val yellowCards: Int = 0,
    val redCards: Int = 0,
    val ratingSum: Float = 0f,
    val ratingCount: Int = 0,
) {
    val goalContributions: Int get() = goals + assists
    val avgRating: Float get() = if (ratingCount <= 0) 6.5f else ratingSum / ratingCount
}

data class MonthlyAwardEntry(
    val monthIndex: Int,
    val season: Int,
    val leagueName: String,
    val awardTitle: String,
    val winnerName: String,
    val clubName: String,
    val detail: String,
)

data class TeamOfSeasonSlot(
    val posCode: String,
    val playerName: String,
    val clubName: String,
    val avgRating: Float,
    val statLine: String,
)

data class WorldAwardNominee(
    val name: String,
    val clubName: String,
    val score: Float,
    val votesPct: Int,
    val reason: String,
)

data class WorldAwardCeremonyResult(
    val season: Int,
    val category: WorldAwardCategory,
    val winnerName: String,
    val clubName: String,
    val winnerScore: Float,
    val shortlist: List<WorldAwardNominee> = emptyList(),
    val note: String = "",
)

data class HallOfFameEntry(
    val id: String,
    val category: String,   // "لاعب", "نادي", "بطولة", "مسيرتي"
    val name: String,
    val clubName: String,
    val achievement: String,
    val score: Float,
    val season: Int,
)

data class StatsAwardsState(
    val playerStats: List<PlayerCompStats> = emptyList(),
    val monthlyAwards: List<MonthlyAwardEntry> = emptyList(),
    val lastMonthAwardRound: Int = 0,
    val seasonLeagueAwards: List<SeasonAward> = emptyList(),
    val teamOfTheSeason: List<TeamOfSeasonSlot> = emptyList(),
    val continentalAwards: List<SeasonAward> = emptyList(),
    val worldCeremonyResults: List<WorldAwardCeremonyResult> = emptyList(),
    val worldAwardsHistory: List<WorldAwardCeremonyResult> = emptyList(),
    val hallOfFame: List<HallOfFameEntry> = emptyList(),
    val allTimeCareerGoals: Int = 0,
    val allTimeCareerAssists: Int = 0,
    val allTimeCareerMatches: Int = 0,
)
