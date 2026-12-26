package com.example.data.model

enum class ManagerStyle(val label: String) {
    ATTACKING("هجومي"),
    BALANCED("متوازن"),
    DEFENSIVE("دفاعي"),
    POSSESSION("استحواذ"),
    COUNTER("مرتدات"),
}

enum class ClubMomentum(val label: String) {
    RISING("صاعد بقوة"),
    STABLE("مستقر"),
    DECLINING("في تراجع"),
    CRISIS("أزمة فنية"),
}

data class AiManagerProfile(
    val clubId: Int,
    val clubName: String,
    val name: String,
    val nationality: String,
    val style: ManagerStyle = ManagerStyle.BALANCED,
    val reputation: Int = 60,          // 40..96
    val pressure: Int = 20,            // 0..100 (sacked near 85+)
    val appointedSeason: Int = 1,
    val trophies: Int = 0,
    val sackedBefore: Int = 0,
) {
    val isUnderPressure: Boolean get() = pressure >= 65
    val securityLabel: String get() = when {
        pressure >= 80 -> "مهدد بالإقالة"
        pressure >= 65 -> "تحت الضغط"
        pressure >= 40 -> "متوسط"
        else -> "آمن"
    }
}

data class ClubLifecycleStatus(
    val clubId: Int,
    val clubName: String,
    val momentum: ClubMomentum = ClubMomentum.STABLE,
    val trendScore: Int = 0,           // -100..100
    val ownerType: String = "محلي",     // "استثماري", "تاريخي", "محلي", "شعبي"
    val takeoverCount: Int = 0,
    val lastEvent: String = "",
)

data class WorldRecordEntry(
    val id: String,
    val category: String,
    val title: String,
    val holderName: String,
    val clubName: String,
    val valueText: String,
    val numericValue: Float,
    val season: Int,
    val isBrokenInSave: Boolean = false,
)

data class WorldTimelineEvent(
    val id: String,
    val season: Int,
    val round: Int,
    val kind: String,                  // "SACKING", "HIRING", "TAKEOVER", "RECORD", "RISE", "DECLINE"
    val headline: String,
    val detail: String = "",
)

data class LivingWorldState(
    val managers: List<AiManagerProfile> = emptyList(),
    val clubStatuses: List<ClubLifecycleStatus> = emptyList(),
    val records: List<WorldRecordEntry> = emptyList(),
    val events: List<WorldTimelineEvent> = emptyList(),
)
