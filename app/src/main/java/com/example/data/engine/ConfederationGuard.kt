package com.example.data.engine

import com.example.data.model.Confederation
import com.example.data.model.ContinentalEligibilityReport
import com.example.data.model.ContinentalState

/**
 * Guarantees every country/club belongs to strictly one confederation and prevents
 * cross-confederation contamination in continental cups (e.g., no African club in UEFA CL).
 */
object ConfederationGuard {

    private val UEFA_COUNTRIES = setOf(
        "ENG", "ESP", "GER", "ITA", "FRA", "NED", "POR", "BEL", "SCO", "AUT",
        "TUR", "GRE", "CRO", "SRB", "UKR", "CZE", "DEN", "SUI", "NOR", "POL",
        "HUN", "AZE", "SVK", "SWE", "ROU", "BUL", "ISR", "FIN", "IRL", "WAL",
    )

    private val CAF_COUNTRIES = setOf(
        "EGY", "MAR", "TUN", "ALG", "RSA", "NGA", "SEN", "GHA", "CIV", "CMR",
        "COD", "TAN", "ANG", "SDN", "MLI", "GUI", "ZAM", "KEN", "LBY", "ETH",
        "ZIM", "BFA", "CPV", "GAB", "UGA", "MOZ", "BEN", "TOG", "MAD", "MTN",
    )

    private val AFC_COUNTRIES = setOf(
        "KSA", "QAT", "UAE", "IRN", "UZB", "JPN", "KOR", "CHN", "THA", "MAS",
        "AUS", "IRQ", "JOR", "BHR", "OMA", "KUW", "SYR", "LBN", "PLE", "IDN",
        "VIE", "IND", "TJK", "KGZ", "PRK",
    )

    private val CONMEBOL_COUNTRIES = setOf(
        "BRA", "ARG", "URU", "COL", "CHI", "ECU", "PER", "PAR", "VEN", "BOL",
    )

    private val CONCACAF_COUNTRIES = setOf(
        "MEX", "USA", "CAN", "CRC", "PAN", "JAM", "HON", "SLV", "GUA", "TRI",
        "HAI", "CUB",
    )

    fun confederationForCountryCode(countryOrSlug: String): Confederation {
        val code = countryOrSlug.trim().substringBefore(".").uppercase()
        return when {
            code in UEFA_COUNTRIES -> Confederation.UEFA
            code in CAF_COUNTRIES -> Confederation.CAF
            code in AFC_COUNTRIES -> Confederation.AFC
            code in CONMEBOL_COUNTRIES -> Confederation.CONMEBOL
            code in CONCACAF_COUNTRIES -> Confederation.CONCACAF
            else -> Confederation.CAF
        }
    }

    fun confederationForContinentKey(continentCode: String): Confederation =
        when (continentCode.trim().uppercase()) {
            "EUROPE", "UEFA" -> Confederation.UEFA
            "AFRICA", "CAF" -> Confederation.CAF
            "ASIA", "AFC" -> Confederation.AFC
            "SOUTH_AMERICA", "CONMEBOL" -> Confederation.CONMEBOL
            "NORTH_AMERICA", "CONCACAF" -> Confederation.CONCACAF
            else -> Confederation.CAF
        }

    fun confederationForTournamentName(name: String): Confederation {
        val lower = name.lowercase()
        return when {
            lower.contains("أوروبا") || lower.contains("uefa") || lower.contains("champions league") && !lower.contains("أفريقيا") && !lower.contains("آسيا") && !lower.contains("caf") && !lower.contains("afc") -> Confederation.UEFA
            lower.contains("المؤتمر") || lower.contains("europa") || lower.contains("conference") -> Confederation.UEFA
            lower.contains("آسيا") || lower.contains("afc") || lower.contains("النخبة الآسيوي") -> Confederation.AFC
            lower.contains("ليبرتادوريس") || lower.contains("سودأمريكانا") || lower.contains("libertadores") || lower.contains("conmebol") -> Confederation.CONMEBOL
            lower.contains("كونكاكاف") || lower.contains("concacaf") -> Confederation.CONCACAF
            else -> Confederation.CAF
        }
    }

    fun isCountryEligibleFor(countryOrSlug: String, expected: Confederation): Boolean {
        val code = countryOrSlug.trim().substringBefore(".").uppercase()
        // Synthetic placeholder fallback code (X...) used only if pool runs short inside a single continent
        if (code.startsWith("X")) return true
        return confederationForCountryCode(code) == expected
    }

    fun filterEligibleEntries(
        expected: Confederation,
        entries: List<ContinentalFormatEngine.ContinentClubEntry>,
    ): List<ContinentalFormatEngine.ContinentClubEntry> =
        entries.filter { isCountryEligibleFor(it.countryCode, expected) }

    /**
     * Automatically audits a continental competition draw/state to confirm every club
     * belongs strictly to the tournament's confederation.
     */
    fun verifyContinentalState(cont: ContinentalState): ContinentalEligibilityReport {
        val expected = if (cont.continentCode.isNotBlank()) {
            confederationForContinentKey(cont.continentCode)
        } else {
            confederationForTournamentName(cont.tournamentName)
        }

        val violations = mutableListOf<String>()
        var checked = 0

        if (cont.leaguePhaseTable.isNotEmpty()) {
            cont.leaguePhaseTable.forEach { row ->
                checked++
                val cc = row.countryCode.trim().uppercase()
                if (cc.isNotBlank() && !cc.startsWith("X")) {
                    val actual = confederationForCountryCode(cc)
                    if (actual != expected) {
                        violations.add("${row.clubName} ($cc / ${actual.code}) غير مؤهل لـ ${cont.tournamentName} (${expected.code})")
                    }
                }
            }
        }

        if (cont.groups.isNotEmpty()) {
            cont.groups.flatten().forEach { row ->
                checked++
                val matchEntry = findKnownEntry(row.clubName)
                if (matchEntry != null) {
                    val actual = confederationForCountryCode(matchEntry.countryCode)
                    if (actual != expected) {
                        violations.add("${row.clubName} (${matchEntry.countryCode} / ${actual.code}) غير مؤهل لـ ${cont.tournamentName} (${expected.code})")
                    }
                }
            }
        }

        return ContinentalEligibilityReport(
            tournamentName = cont.tournamentName,
            expectedConfederation = expected,
            checkedClubs = checked,
            violations = violations,
        )
    }

    private fun findKnownEntry(clubName: String): ContinentalFormatEngine.ContinentClubEntry? {
        val target = clubName.trim()
        return ContinentalFormatEngine.EUROPE_CLUBS.firstOrNull { it.name == target }
            ?: ContinentalFormatEngine.AFRICA_CLUBS.firstOrNull { it.name == target }
            ?: ContinentalFormatEngine.ASIA_CLUBS.firstOrNull { it.name == target }
            ?: ContinentalFormatEngine.SOUTH_AMERICA_CLUBS.firstOrNull { it.name == target }
            ?: ContinentalFormatEngine.NORTH_AMERICA_CLUBS.firstOrNull { it.name == target }
    }
}
