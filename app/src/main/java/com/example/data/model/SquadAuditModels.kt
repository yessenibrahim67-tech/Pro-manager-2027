package com.example.data.model

data class LeagueSquadComparisonReport(
    val leagueSlug: String,
    val leagueName: String,
    val region: String, // "مصر", "أفريقيا", "العالم"
    val clubCount: Int,
    val playersBefore: Int,
    val playersAfter: Int,
    val addedCount: Int = 0,
    val removedCount: Int = 0,
    val loansActiveCount: Int = 0,
    val loansReturnedCount: Int = 0,
    val duplicatesResolvedCount: Int = 0,
    val shirtConflictsFixed: Int = 0,
    val reserveYouthCount: Int = 0,
    val foreignLimitIssues: Int = 0,
    val squadLimitIssues: Int = 0,
    val sourceLabel: String = "قاعدة مدمجة تقديرية (غير مُتحقّق لموسم 2026/27)",
    val dateChecked: String = "2026-12-29",
    val isLiveVerified: Boolean = false,
    val unverifiedItems: List<String> = emptyList(),
)
