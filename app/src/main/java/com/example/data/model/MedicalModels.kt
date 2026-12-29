package com.example.data.model

enum class RehabPlan(val label: String, val summary: String) {
    CONSERVATIVE("تأهيل تحفظي", "تعافٍ أبطأ (+1 مباراة) بأقل خطر للانتكاس"),
    BALANCED("برنامج متوازن", "المدة الطبيعية مع متابعة منتظمة"),
    AGGRESSIVE("تأهيل مكثف", "عودة أسرع (-1 مباراة) مع مخاطرة متوسطة"),
    SPECIALIST("أخصائي عالمي", "علاج متقدم يقلص المدة ويحمي من الانتكاس"),
}

data class InjuryRecord(
    val playerId: String,
    val playerName: String,
    val posCode: String,
    val injuryName: String,
    val severity: Int = 1,          // 1=خفيف, 2=متوسط, 3=خطير
    val matchesTotal: Int = 2,
    val matchesRemaining: Int = 2,
    val rehabPlan: RehabPlan = RehabPlan.BALANCED,
    val relapseRiskPct: Int = 12,   // 0..90
    val rushedBack: Boolean = false,
    val startedRound: Int = 0,
    val costPaid: Int = 0,
    val estimatedMinMatches: Int = matchesTotal,
    val estimatedMaxMatches: Int = matchesTotal,
    val uncertaintyNote: String = "",
    val causeLabel: String = "",
) {
    val estimatedRangeLabel: String
        get() = if (estimatedMinMatches >= estimatedMaxMatches) {
            "$matchesRemaining مباريات متبقية"
        } else {
            "$matchesRemaining متبقية (المدى: $estimatedMinMatches–$estimatedMaxMatches)"
        }
}

data class PreMatchMedicalItem(
    val playerId: String,
    val playerName: String,
    val posCode: String,
    val statusLabel: String, // "غائب" / "مشكوك فيه" / "مُرهق"
    val riskPct: Int,
    val sharpness: Int,
    val advice: String,
    val isUnavailable: Boolean,
)

data class PlayerHealthProfile(
    val playerId: String,
    val playerName: String,
    val posCode: String,
    val fitness: Int = 100,
    val fatigueLoad: Int = 18,      // 0..100
    val injuryRiskPct: Int = 8,     // 0..95
    val chronicCount: Int = 0,
    val isInjured: Boolean = false,
    val matchesOut: Int = 0,
    val rushedWatchMatches: Int = 0, // >0 means recently rushed back -> relapse hazard!
    val rushedRelapsePct: Int = 0,
) {
    val riskLabel: String get() = when {
        isInjured -> "مصاب"
        rushedWatchMatches > 0 -> "خطر انتكاس"
        injuryRiskPct >= 62 -> "خطر مرتفع"
        injuryRiskPct >= 38 -> "خطر متوسط"
        else -> "جاهز"
    }
}

data class MedicalCentreState(
    val activeInjuries: List<InjuryRecord> = emptyList(),
    val healthProfiles: List<PlayerHealthProfile> = emptyList(),
    val medicalHistory: List<String> = emptyList(),
    val relapsesCount: Int = 0,
    val rushedCount: Int = 0,
    val injuriesPrevented: Int = 0,
) {
    val highRiskCount: Int get() = healthProfiles.count { !it.isInjured && (it.injuryRiskPct >= 55 || it.rushedWatchMatches > 0) }
}
