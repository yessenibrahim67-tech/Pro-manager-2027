package com.example.data.engine

import com.example.data.model.DataSourceTag
import com.example.data.model.GameState

data class LeagueDataQualityReport(
    val leagueSlug: String,
    val leagueName: String,
    val region: String,             // "مصر", "أفريقيا", "العالم"
    val clubCount: Int,
    val playerCount: Int,
    val duplicatePlayersCount: Int,
    val sourceLabel: String,
    val checkedDate: String,
    val unverifiedItems: List<String>,
    val isFullyVerified: Boolean,
)

data class FullDataAuditSummary(
    val totalClubs: Int,
    val totalPlayers: Int,
    val totalDuplicatesFound: Int,
    val reports: List<LeagueDataQualityReport>,
    val checkedDate: String,
    val summaryNote: String,
)

object DataQualityEngine {

    private const val CHECKED_DATE = "2026-12-28"

    fun buildAuditSummary(state: GameState): FullDataAuditSummary {
        val reports = mutableListOf<LeagueDataQualityReport>()

        // 1) Active league (Egypt first or whichever active career league is loaded)
        val activeDupes = countDuplicatePlayersInTeams(state)
        val activeVerified = state.isRealCareer && state.teams.flatMap { it.players }.any { it.dataSource == DataSourceTag.REAL }
        val activeRegion = when {
            state.leagueSlug.startsWith("egy") -> "مصر"
            WorldCatalog.CLUB_LEAGUES["أفريقيا"]?.contains(state.leagueSlug) == true -> "أفريقيا"
            else -> "العالم"
        }
        val activeUnverified = buildList {
            if (!activeVerified) add("قوائم وانتقالات موسم 2026/27 مدمجة وتقديرية (تحتاج تحديثاً حياً عند الاتصال)")
            if (activeDupes > 0) add("تم رصد $activeDupes لاعب مكرر — استخدم زر التنظيف والإصلاح")
            val smallSquads = state.teams.count { it.players.size < 16 }
            if (smallSquads > 0) add("$smallSquads نادٍ لديه أقل من 16 لاعباً")
            val missingWages = state.teams.flatMap { it.players }.count { it.annualWage <= 0f }
            if (missingWages > 0) add("$missingWages لاعب برواتب تقديرية غير مُحدثة")
        }
        reports.add(
            LeagueDataQualityReport(
                leagueSlug = state.leagueSlug.ifBlank { "egy.1" },
                leagueName = state.leagueName,
                region = activeRegion,
                clubCount = state.teams.size,
                playerCount = state.teams.sumOf { it.players.size },
                duplicatePlayersCount = activeDupes,
                sourceLabel = if (activeVerified) "مصدر حي مُحدّث جزئياً" else "قاعدة مدمجة تقديرية (غير مُتحقّق لموسم 2026/27)",
                checkedDate = CHECKED_DATE,
                unverifiedItems = activeUnverified,
                isFullyVerified = activeVerified && activeDupes == 0,
            )
        )

        // 2) World catalog leagues grouped honestly: Egypt -> Africa -> Rest of World
        val grouped = state.worldClubs.groupBy { it.leagueSlug }
        val orderedEntries = grouped.entries.sortedWith(
            compareBy<Map.Entry<String, List<com.example.data.model.WorldClub>>> {
                when {
                    it.key.startsWith("egy") -> 0
                    it.key.startsWith("mar") || it.key.startsWith("tun") || it.key.startsWith("alg") || it.key.startsWith("rsa") || it.value.any { wc -> wc.country in listOf("مصر", "المغرب", "تونس", "الجزائر", "جنوب أفريقيا", "نيجيريا", "السنغال") } -> 1
                    else -> 2
                }
            }.thenBy { it.key }
        )

        orderedEntries.forEach { (slug, clubs) ->
            if (slug == state.leagueSlug && slug.isNotBlank()) return@forEach
            val players = clubs.flatMap { it.players }
            val seen = mutableSetOf<String>()
            var dupes = 0
            players.forEach { p ->
                val key = "${p.name.trim().lowercase()}|${p.posCode}"
                if (!seen.add(key)) dupes++
            }
            val anyLive = clubs.any { it.isRealFetched }
            val region = when {
                slug.startsWith("egy") -> "مصر"
                slug in listOf("mar.1", "tun.1", "alg.1", "rsa.1", "nga.1", "sen.1", "gha.1", "ken.1", "tan.1", "cod.1") -> "أفريقيا"
                else -> "العالم"
            }
            reports.add(
                LeagueDataQualityReport(
                    leagueSlug = slug.ifBlank { "world" },
                    leagueName = clubs.firstOrNull()?.leagueName?.ifBlank { slug } ?: slug,
                    region = region,
                    clubCount = clubs.size,
                    playerCount = players.size,
                    duplicatePlayersCount = dupes,
                    sourceLabel = if (anyLive) "مصدر حي جزئي" else "تقديري مدمج (غير مُتحقّق لموسم 2026/27)",
                    checkedDate = CHECKED_DATE,
                    unverifiedItems = buildList {
                        if (!anyLive) add("تشكيلات وانتقالات 2026/27 غير مُتحقّق منها خارجياً")
                        if (dupes > 0) add("تشابه أسماء/تكرار ($dupes)")
                    },
                    isFullyVerified = anyLive && dupes == 0,
                )
            )
        }

        val contReport = state.competitions?.continental?.let { ConfederationGuard.verifyContinentalState(it) }
        val confedNote = when {
            contReport == null -> ""
            contReport.isValid -> " • الاتحاد القاري سليم (${contReport.expectedConfederation.code})"
            else -> " • ⚠️ مخالفات قارية: ${contReport.violations.size}"
        }
        val totalClubs = reports.sumOf { it.clubCount }
        val totalPlayers = reports.sumOf { it.playerCount }
        val totalDupes = reports.sumOf { it.duplicatePlayersCount }
        return FullDataAuditSummary(
            totalClubs = totalClubs,
            totalPlayers = totalPlayers,
            totalDuplicatesFound = totalDupes,
            reports = reports,
            checkedDate = CHECKED_DATE,
            summaryNote = "تم فحص ${reports.size} دوري • $totalClubs نادٍ • $totalPlayers لاعب • تكرارات: $totalDupes$confedNote",
        )
    }

    fun countDuplicatePlayersInTeams(state: GameState): Int {
        val seenIds = mutableSetOf<String>()
        var dupes = 0
        state.teams.forEach { t ->
            val seenNamesInClub = mutableSetOf<String>()
            t.players.forEach { p ->
                val idDup = !seenIds.add(p.id)
                val nameDup = !seenNamesInClub.add(p.name.trim().lowercase())
                if (idDup || nameDup) dupes++
            }
        }
        return dupes
    }

    /**
     * Enforces one club per player globally across active league, world clubs & youth academy,
     * ensures unique shirt numbers (1..99), returns expired loans safely, and saves a before/after report.
     */
    fun deduplicateAndRepair(state: GameState): Pair<GameState, String> {
        val (repaired, report) = SquadAuditEngine.repairAndAuditActiveLeague(state)
        val msg = if (report.duplicatesResolvedCount == 0 && report.shirtConflictsFixed == 0 && report.loansReturnedCount == 0) {
            "الفحص مكتمل (${report.playersBefore} ← ${report.playersAfter}): نادٍ واحد لكل لاعب وأرقام القمصان سليمة."
        } else {
            "تم إصلاح القوائم (${report.playersBefore} ← ${report.playersAfter}): إزالة ${report.duplicatesResolvedCount} مكرر، تصحيح ${report.shirtConflictsFixed} رقم قميص، وإرجاع ${report.loansReturnedCount} معار."
        }
        return repaired to msg
    }
}
