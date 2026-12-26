package com.example.data.model

enum class LeadershipTier(val label: String) {
    CAPTAIN("قائد الفريق"),
    VICE_CAPTAIN("نائب القائد"),
    LEADER("قائد غرفة الملابس"),
    INFLUENTIAL("لاعب مؤثر"),
    SQUAD("عضو بالفريق"),
}

data class TeamLeaderProfile(
    val playerId: String,
    val playerName: String,
    val posCode: String,
    val rating: Int,
    val age: Int,
    val tier: LeadershipTier = LeadershipTier.SQUAD,
    val influence: Int = 40, // 0..100
    val trait: String = "",
    val loyalty: Int = 65,   // 0..100
    val happiness: Int = 72, // 0..100
)

data class PlayerFriendship(
    val playerAId: String,
    val playerAName: String,
    val playerBId: String,
    val playerBName: String,
    val strength: Int = 55, // 1..100
    val reason: String = "زمالة في الفريق",
)

data class SocialClique(
    val id: String,
    val name: String,
    val description: String,
    val memberIds: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val mood: Int = 68,       // 0..100
    val influence: Int = 50,  // 0..100
) {
    val isPositive: Boolean get() = mood >= 60
    val moodLabel: String get() = when {
        mood >= 78 -> "روح عالية"
        mood >= 60 -> "متماسكة"
        mood >= 42 -> "قلقة"
        else -> "متمردة"
    }
}

data class MentoringGroup(
    val id: String,
    val mentorId: String,
    val mentorName: String,
    val menteeIds: List<String> = emptyList(),
    val menteeNames: List<String> = emptyList(),
    val focus: String = "الشخصية والعقلية",
    val progress: Int = 0, // 0..100
    val sessionsCompleted: Int = 0,
    val lastBenefit: String = "",
)

enum class PromiseKind(val label: String) {
    PLAYING_TIME("مشاركة أساسية"),
    CONTRACT("تحسين عقد"),
    TROPHY("المنافسة على اللقب"),
    CAPTAINCY("دور قيادي"),
    NO_SALE("عدم البيع"),
}

enum class PromiseStatus(val label: String) {
    ACTIVE("قيد التنفيذ"),
    KEPT("تم الوفاء"),
    BROKEN("مكسور"),
}

data class PlayerPromise(
    val id: String,
    val playerId: String,
    val playerName: String,
    val kind: PromiseKind,
    val title: String,
    val targetRound: Int,
    val status: PromiseStatus = PromiseStatus.ACTIVE,
    val severity: Int = 2,      // 1..3
    val progressPct: Int = 0,   // 0..100
    val note: String = "",
)

data class UnrestIssue(
    val id: String,
    val leaderPlayerId: String,
    val leaderPlayerName: String,
    val title: String,
    val reason: String,
    val severity: Int = 2,      // 1..3
    val supporterIds: List<String> = emptyList(),
    val roundsActive: Int = 0,
    val resolved: Boolean = false,
)

data class DressingRoomState(
    val viceCaptainName: String = "",
    val atmosphere: Int = 68,      // 0..100
    val cohesion: Int = 64,        // 0..100
    val managerSupport: Int = 70,  // 0..100
    val leaders: List<TeamLeaderProfile> = emptyList(),
    val friendships: List<PlayerFriendship> = emptyList(),
    val cliques: List<SocialClique> = emptyList(),
    val mentoringGroups: List<MentoringGroup> = emptyList(),
    val promises: List<PlayerPromise> = emptyList(),
    val unrestIssues: List<UnrestIssue> = emptyList(),
    val recentEvents: List<String> = emptyList(),
    val lastMeetingRound: Int = -5,
) {
    val activeUnrestCount: Int get() = unrestIssues.count { !it.resolved }
    val brokenPromisesCount: Int get() = promises.count { it.status == PromiseStatus.BROKEN }
    val activePromisesCount: Int get() = promises.count { it.status == PromiseStatus.ACTIVE }
    val atmosphereLabel: String get() = when {
        atmosphere >= 80 -> "ممتازة"
        atmosphere >= 65 -> "إيجابية"
        atmosphere >= 48 -> "متوترة"
        else -> "أزمة داخلية"
    }
}
