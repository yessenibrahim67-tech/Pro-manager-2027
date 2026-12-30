package com.example.data.model

/**
 * Phase 1 — Item #2: Assistant Manager delegation preferences.
 * All toggles default to false so existing gameplay & saves stay untouched.
 */
data class DelegationSettings(
    val friendliesToAssistant: Boolean = false,
    val youthContractsToAssistant: Boolean = false,
    val trainingToAssistant: Boolean = false,
    val pressToAssistant: Boolean = false,
    val lastAssistantReport: String = "",
    val actionsHandledCount: Int = 0,
) {
    val activeCount: Int
        get() = listOf(
            friendliesToAssistant,
            youthContractsToAssistant,
            trainingToAssistant,
            pressToAssistant,
        ).count { it }
}

/**
 * Phase 1 — Item #3: Specific tactical instructions targeting an opponent player.
 */
data class OppositionInstruction(
    val targetPlayerName: String,
    val targetPosCode: String = "",
    val targetClubName: String = "",
    val tightMarking: Boolean = false,
    val hardPressing: Boolean = false,
    val showWeakFoot: Boolean = false,
) {
    val hasAnyActive: Boolean get() = tightMarking || hardPressing || showWeakFoot
}

/**
 * Phase 1 — Item #4: Match plan trigger condition.
 */
enum class MatchPlanTrigger(val labelAr: String) {
    WINNING("متقدم بالنتيجة"),
    LOSING("متأخر بالنتيجة"),
    DOWN_TO_TEN("نقص عددي (10 لاعبين)"),
}

/**
 * Phase 1 — Item #4: Automated tactical rule executed during live matches.
 */
data class MatchPlanRule(
    val id: String,
    val trigger: MatchPlanTrigger,
    val enabled: Boolean = false,
    val minMinute: Int = 60,
    val minGoalDiff: Int = 1,
    val targetMentality: Int = 2, // 0..4
    val targetPressing: Int = 1,  // 0..4
    val targetTempo: Int = 1,     // 0..3
    val enableTimeWasting: Boolean = false,
    val targetFormationIndex: Int = -1, // -1 keeps current formation
)
