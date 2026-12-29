package com.example.data.model

/**
 * Realism Upgrade — Step 4: Realistic Season Calendar models (backward-compatible).
 */
enum class CalendarBlockType(val labelAr: String) {
    PRE_SEASON("ما قبل الموسم"),
    TRANSFER_WINDOW("فترة الانتقالات"),
    LEAGUE("مباراة دوري"),
    DOMESTIC_CUP("كأس محلي"),
    CONTINENTAL("بطولة قارية"),
    INTL_BREAK("توقف دولي"),
    WINTER_BREAK("عطلة شتوية"),
    FRIENDLY("ودية"),
    POSTPONED("مؤجلة"),
}

data class CalendarMatchEntry(
    val id: String,
    val dayOfSeason: Int, // 0 = Aug 1, ~300 = May 28
    val dateLabel: String, // Arabic formatted e.g. "15 أغسطس"
    val type: CalendarBlockType,
    val title: String,
    val opponent: String = "",
    val isHome: Boolean = true,
    val competitionName: String = "",
    val roundNumber: Int = 0,
    val played: Boolean = false,
    val postponed: Boolean = false,
    val restDaysSincePrevMatch: Int = 7,
)

data class SeasonCalendarState(
    val season: Int = 1,
    val currentDayOfSeason: Int = 0, // 0..300
    val matches: List<CalendarMatchEntry> = emptyList(),
    val summerWindowRange: IntRange = 0..31,
    val winterWindowRange: IntRange = 153..183,
    val internationalBreaks: List<IntRange> = emptyList(),
    val winterBreakRange: IntRange = 144..152,
    val lastStopReason: String = "",
)
