package com.example.data.model

/**
 * Football confederation assigned uniquely to every country and club.
 * Continental competitions strictly admit clubs from a single confederation.
 */
enum class Confederation(
    val code: String,
    val labelAr: String,
    val continentAr: String,
) {
    UEFA("UEFA", "الاتحاد الأوروبي (UEFA)", "أوروبا"),
    CAF("CAF", "الاتحاد الأفريقي (CAF)", "أفريقيا"),
    AFC("AFC", "الاتحاد الآسيوي (AFC)", "آسيا"),
    CONMEBOL("CONMEBOL", "أمريكا الجنوبية (CONMEBOL)", "أمريكا الجنوبية"),
    CONCACAF("CONCACAF", "أمريكا الشمالية (CONCACAF)", "أمريكا الشمالية"),
}

data class ManagerProfile(
    val id: String,
    val name: String,
    val nationality: String,
    val age: Int,
    val avatarIndex: Int = 0,
    val licence: CoachingLicence = CoachingLicence.NATIONAL_C,
    val style: ManagerStyle = ManagerStyle.BALANCED,
    val createdAt: Long = System.currentTimeMillis(),
)

data class PlayableClubSeed(
    val name: String,
    val stadium: String,
    val budgetMillions: Int,
    val colorHex: Long,
    val difficultyLabel: String,
    val difficultyTier: Int, // 1=سهل, 2=متوازن, 3=صعب, 4=أسطوري
    val localClubIndex: Int = -1,
    val rating: Int = 72,
    val isStadiumEstimated: Boolean = false,
)

data class PlayableDivisionSeed(
    val slug: String,
    val nameAr: String,
    val tier: Int,
    val expectedTeams: Int,
    val promoSummary: String,
    val isVerified2026: Boolean,
    val clubs: List<PlayableClubSeed>,
)

data class PlayableCountrySeed(
    val code: String,
    val nameAr: String,
    val continentAr: String,
    val confederation: Confederation,
    val flagEmoji: String,
    val divisions: List<PlayableDivisionSeed>,
)

data class ContinentalEligibilityReport(
    val tournamentName: String,
    val expectedConfederation: Confederation,
    val checkedClubs: Int,
    val violations: List<String>,
) {
    val isValid: Boolean get() = violations.isEmpty()
}

data class NewGameWizardState(
    val step: Int = 0, // 0=Menu, 1=Countries, 2=Divisions/Clubs, 3=Manager, 4=Summary
    val selectedCountryCodes: List<String> = listOf("egy"),
    val countrySearch: String = "",
    val continentFilter: String = "الكل",
    val activeCountryCode: String = "egy",
    val activeDivisionSlug: String = "egy.1",
    val selectedClubName: String = "",
    val selectedManagerId: String = "",
    val showCreateManagerForm: Boolean = false,
    val draftManagerName: String = "",
    val draftManagerNationality: String = "مصر",
    val draftManagerAge: Int = 36,
    val draftManagerAvatar: Int = 0,
    val draftManagerLicence: CoachingLicence = CoachingLicence.NATIONAL_B,
    val draftManagerStyle: ManagerStyle = ManagerStyle.BALANCED,
    val warningMessage: String? = null,
)
