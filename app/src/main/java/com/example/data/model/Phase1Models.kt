package com.example.data.model

// ============================================================================
// Phase 1 — Item #5: Club Vision (رؤية النادي وفلسفة الإدارة)
// ============================================================================

enum class VisionPillarType(val labelAr: String, val shortAr: String) {
    YOUTH_DEVELOPMENT("تطوير الشباب والناشئين", "الشباب"),
    ATTACKING_FOOTBALL("تقديم كرة قدم هجومية ممتعة", "الهجوم"),
    FINANCIAL_PROFIT("الاستقرار والربح المالي", "المالية"),
    COMPETITIVE_SUCCESS("المنافسة على البطولات والأهداف", "المنافسة"),
}

data class ClubVisionPillar(
    val id: String,
    val type: VisionPillarType,
    val title: String,
    val description: String,
    val importancePct: Int,      // 1..100 weight in overall board vision
    val targetLabel: String,
    val currentLabel: String,
    val progressPct: Int,        // 0..100
    val isOnTrack: Boolean,
)

data class ClubVisionState(
    val philosophyName: String = "مشروع التطوير المتوازن",
    val philosophySummary: String = "",
    val fiveYearGoal: String = "",
    val pillars: List<ClubVisionPillar> = emptyList(),
    val overallAlignmentPct: Int = 65,     // 0..100
    val boardPatienceBonus: Int = 0,       // -15..+15 affects trust pressure
    val lastEvaluatedRound: Int = 0,
    val boardFeedback: String = "",
    val philosophyRequestSeason: Int = 0,
)

// ============================================================================
// Phase 1 — Item #6: Staff Meetings (اجتماعات الطاقم الفني)
// ============================================================================

enum class StaffRecommendationAction(val labelAr: String) {
    REST_PLAYER("إراحة لاعب مرهق"),
    PROMOTE_YOUTH("تصعيد موهبة شابة"),
    RENEW_CONTRACT("تجديد عقد لاعب"),
    ADJUST_TRAINING("تعديل برنامج التدريب"),
    RECALL_LOAN("استعادة لاعب معار"),
    APPLY_WORK_PERMIT("طلب تصريح عمل"),
    ENABLE_PRESSING("رفع الضغط التكتيكي"),
    ROTATE_MORALE("حديث تحفيزي للفريق"),
    AUTO_REGISTER("تنظيم قائمة القيد"),
}

data class StaffMeetingRecommendation(
    val id: String,
    val staffRole: String,
    val staffName: String,
    val title: String,
    val reason: String,
    val impactLabel: String,
    val action: StaffRecommendationAction,
    val targetPlayerId: String = "",
    val targetPlayerName: String = "",
    val resolved: Boolean = false,
    val accepted: Boolean = false,
    val resolutionNote: String = "",
)

data class StaffMeetingHistoryEntry(
    val round: Int,
    val season: Int,
    val title: String,
    val staffRole: String,
    val accepted: Boolean,
    val outcomeNote: String,
)

data class StaffMeetingState(
    val meetingNumber: Int = 0,
    val lastMeetingRound: Int = -1,
    val lastMeetingDay: Int = -1,
    val summaryNote: String = "",
    val recommendations: List<StaffMeetingRecommendation> = emptyList(),
    val history: List<StaffMeetingHistoryEntry> = emptyList(),
) {
    val pendingCount: Int get() = recommendations.count { !it.resolved }
}

// ============================================================================
// Phase 1 — Item #7: Loan Watch (متابعة المعارين)
// ============================================================================

enum class LoanCoachRecommendation(val labelAr: String) {
    KEEP_ON_LOAN("استمرار الإعارة"),
    RECALL_NOW("يُنصح باسترجاعه"),
    READY_FIRST_TEAM("جاهز للفريق الأول"),
    MONITOR("تحت المراقبة"),
}

// ============================================================================
// Phase 1 — Item #8: Squad Registration, Homegrown, Foreign & Work Permits
// ============================================================================

enum class SquadEligibilityGroup(val labelAr: String, val shortAr: String) {
    CLUB_TRAINED("ناشئ النادي", "محلي+"),
    HOMEGROWN("لاعب محلي", "محلي"),
    U21_EXEMPT("تحت 21 (معفى)", "U21"),
    FOREIGN("أجنبي", "أجنبي"),
}

enum class WorkPermitStatus(val labelAr: String) {
    NOT_REQUIRED("غير مطلوب"),
    GRANTED("تصريح سارٍ"),
    PENDING("بانتظار التصريح"),
    REJECTED("مرفوض — استئناف"),
}

data class PlayerRegistrationInfo(
    val playerId: String,
    val eligibility: SquadEligibilityGroup,
    val workPermit: WorkPermitStatus,
    val isRegistered: Boolean,
    val canRegister: Boolean,
    val warning: String = "",
)

data class RegistrationRuleSpec(
    val competitionKey: String,
    val competitionName: String,
    val maxPlayers: Int,
    val maxForeign: Int,
    val minHomegrown: Int,
    val requireWorkPermit: Boolean,
    val u21Exempt: Boolean,
)

data class RegistrationComplianceReport(
    val spec: RegistrationRuleSpec,
    val registeredCount: Int,
    val homegrownCount: Int,
    val clubTrainedCount: Int,
    val u21ExemptCount: Int,
    val foreignCount: Int,
    val pendingPermitsCount: Int,
    val issues: List<String>,
) {
    val isCompliant: Boolean get() = issues.isEmpty()
}

// ============================================================================
// Phase 1 — Item #9: Holiday Mode (وضع الإجازة)
// ============================================================================

enum class HolidayPreset(val labelAr: String, val defaultDays: Int) {
    DAYS_3("3 أيام", 3),
    DAYS_7("أسبوع", 7),
    DAYS_14("أسبوعان", 14),
    DAYS_30("شهر", 30),
    NEXT_MATCH("للمباراة القادمة", 14),
    WINDOW_END("لنهاية السوق", 35),
}

data class HolidayConfig(
    val preset: HolidayPreset = HolidayPreset.DAYS_7,
    val durationDays: Int = 7,
    val stopOnMatchDay: Boolean = true,
    val stopOnTransferOffer: Boolean = true,
    val stopOnUrgentInbox: Boolean = true,
    val stopOnKeyInjury: Boolean = true,
    val stopOnExpiringContract: Boolean = false,
    val stopOnRegistrationIssue: Boolean = false,
    val stopOnStaffMeeting: Boolean = false,
)

data class HolidayReport(
    val startDay: Int = 0,
    val endDay: Int = 0,
    val daysSkipped: Int = 0,
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val moneyDelta: Int = 0,
    val moraleDelta: Int = 0,
    val stopReason: String = "",
    val events: List<String> = emptyList(),
)
