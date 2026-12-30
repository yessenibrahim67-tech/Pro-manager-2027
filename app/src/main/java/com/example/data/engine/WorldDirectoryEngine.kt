package com.example.data.engine

import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.Team
import com.example.data.model.WorldClub
import kotlin.math.roundToInt

enum class GlobalSearchCategory(val label: String) {
    ALL("الكل"),
    PLAYERS("لاعبون"),
    CLUBS("أندية"),
    NATIONAL_TEAMS("منتخبات"),
    COMPETITIONS("بطولات"),
    MANAGERS("مدربون"),
    STADIUMS("ملاعب"),
}

data class GlobalSearchItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val category: GlobalSearchCategory,
    val colorHex: Long = 0xFF00D68FL,
    val logoUrl: String = "",
    // Navigation target payload
    val myPlayerIndex: Int = -1,
    val targetClubId: String = "",
    val targetCompetitionId: String = "",
    val targetNationName: String = "",
    val isEstimated: Boolean = false,
)

data class ClubProfileData(
    val id: String,
    val name: String,
    val leagueSlug: String,
    val leagueName: String,
    val divisionLabel: String,
    val country: String,
    val colorHex: Long,
    val logoUrl: String,
    val reputation: Int,
    val stadiumName: String,
    val stadiumCapacity: Int,
    val managerName: String,
    val foundedNote: String,
    val isMyClub: Boolean,
    val isFinancesEstimated: Boolean,
    val transferBudgetMillions: Double,
    val wageBudgetMillions: Double,
    val squadValueMillions: Double,
    val annualWageBillMillions: Double,
    val squad: List<Player>,
    val staffList: List<Pair<String, String>>,
    val rivals: List<Pair<String, String>>, // (clubId, clubName)
    val honours: List<String>,
    val fixtures: List<String>,
    val transfers: List<String>,
    val historyLines: List<String>,
)

data class CompetitionLeader(
    val label: String,
    val playerName: String,
    val clubId: String,
    val clubName: String,
    val myPlayerIndex: Int,
    val valueText: String,
)

data class CompetitionProfileData(
    val id: String,
    val name: String,
    val kind: String, // LEAGUE, CUP, SUPER, CONTINENTAL
    val subtitle: String,
    val rules: List<String>,
    val table: List<Team>,
    val bracketRounds: List<Pair<String, String>>,
    val fixtures: List<String>,
    val leaders: List<CompetitionLeader>,
    val pastWinners: List<String>,
    val records: List<String>,
    val isActiveLeague: Boolean,
)

data class NationalTeamProfileData(
    val name: String,
    val fifaRanking: Int,
    val coachName: String,
    val confederation: String,
    val squad: List<Pair<Player, String>>, // (player, clubName)
    val fixtures: List<String>,
    val history: List<String>,
    val isCurrentNation: Boolean,
    val isEstimated: Boolean,
)

data class GroupedAttributes(
    val technical: List<Pair<String, Int>>,
    val mental: List<Pair<String, Int>>,
    val physical: List<Pair<String, Int>>,
    val goalkeeping: List<Pair<String, Int>>,
)

object WorldDirectoryEngine {

    private fun clubStadium(clubName: String): Pair<String, Int> {
        val n = clubName.lowercase()
        return when {
            n.contains("الأهلي") && !n.contains("سعود") -> "استاد القاهرة الدولي" to 74100
            n.contains("الزمالك") -> "استاد القاهرة الدولي" to 74100
            n.contains("بيراميدز") -> "استاد الدفاع الجوي" to 30000
            n.contains("المصري") -> "استاد السويس الجديد" to 27000
            n.contains("الإسماعيلي") -> "استاد الإسماعيلية" to 18525
            n.contains("الاتحاد") && n.contains("سكند") -> "استاد الإسكندرية" to 20000
            n.contains("الوداد") -> "مركب محمد الخامس" to 45000
            n.contains("الرجاء") -> "مركب محمد الخامس" to 45000
            n.contains("الترجي") -> "الملعب الأولمبي برادس" to 60000
            n.contains("صنداونز") -> "ملعب لوفتوس فيرسفيلد" to 51762
            n.contains("ريال مدريد") -> "سانتياغو برنابيو" to 78297
            n.contains("برشلونة") -> "سبوتيفاي كامب نو" to 99354
            n.contains("مانشستر سيتي") -> "ملعب الاتحاد" to 53400
            n.contains("ليفربول") -> "أنفيلد" to 61276
            n.contains("أرسنال") -> "ملعب الإمارات" to 60704
            n.contains("تشيلسي") -> "ستامفورد بريدج" to 40343
            n.contains("مانشستر يونايتد") -> "أولد ترافورد" to 74310
            n.contains("إنتر ميامي") -> "ملعب تشيس" to 21550
            else -> "ملعب $clubName" to 22000
        }
    }

    private fun nationRankingAndConfed(nation: String): Pair<Int, String> {
        val n = nation.lowercase()
        return when {
            n.contains("الأرجنتين") -> 1 to "CONMEBOL"
            n.contains("فرنسا") -> 2 to "UEFA"
            n.contains("إسبانيا") -> 3 to "UEFA"
            n.contains("إنجلترا") -> 4 to "UEFA"
            n.contains("البرازيل") -> 5 to "CONMEBOL"
            n.contains("البرتغال") -> 6 to "UEFA"
            n.contains("هولندا") -> 7 to "UEFA"
            n.contains("إيطاليا") -> 9 to "UEFA"
            n.contains("ألمانيا") -> 11 to "UEFA"
            n.contains("المغرب") -> 12 to "CAF"
            n.contains("السنغال") -> 17 to "CAF"
            n.contains("مصر") -> 33 to "CAF"
            n.contains("نيجيريا") -> 36 to "CAF"
            n.contains("الجزائر") -> 38 to "CAF"
            n.contains("كوت ديفوار") -> 40 to "CAF"
            n.contains("تونس") -> 41 to "CAF"
            n.contains("الكاميرون") -> 49 to "CAF"
            n.contains("السعودية") -> 53 to "AFC"
            n.contains("جنوب أفريقيا") -> 56 to "CAF"
            n.contains("غانا") -> 64 to "CAF"
            else -> 48 to "FIFA"
        }
    }

    private fun countryForLeague(slug: String): String {
        val s = slug.lowercase()
        return when {
            s.startsWith("egy") || s.isBlank() -> "مصر"
            s.startsWith("mar") -> "المغرب"
            s.startsWith("tun") -> "تونس"
            s.startsWith("alg") -> "الجزائر"
            s.startsWith("rsa") -> "جنوب أفريقيا"
            s.startsWith("eng") -> "إنجلترا"
            s.startsWith("esp") -> "إسبانيا"
            s.startsWith("ger") -> "ألمانيا"
            s.startsWith("ita") -> "إيطاليا"
            s.startsWith("fra") -> "فرنسا"
            s.startsWith("ksa") -> "السعودية"
            s.startsWith("por") -> "البرتغال"
            s.startsWith("ned") -> "هولندا"
            s.startsWith("tur") -> "تركيا"
            s.startsWith("bra") -> "البرازيل"
            s.startsWith("arg") -> "الأرجنتين"
            s.startsWith("usa") -> "أمريكا"
            else -> "دولي"
        }
    }

    fun groupPlayerAttributes(player: Player): GroupedAttributes {
        val attrs = if (player.attributes.isNotEmpty()) player.attributes
        else WorldCatalog.generateAttributes(player.posCode, player.rating, player.name)
        val r = player.rating
        fun pick(key: String, fallbackOffset: Int = 0): Int =
            (attrs[key] ?: (r + fallbackOffset)).coerceIn(25, 99)

        if (player.posCode.equals("GK", ignoreCase = true)) {
            return GroupedAttributes(
                technical = listOf(
                    "التمرير" to pick("التمرير", -8),
                    "التحكم" to pick("اللمسة الأولى", -6),
                    "الركلات" to pick("الركلات الحرة", -5),
                ),
                mental = listOf(
                    "التمركز" to pick("التمركز", 1),
                    "الهدوء" to pick("الهدوء", 0),
                    "الاتصال" to pick("القيادة", -1),
                    "التركيز" to pick("التركيز", 0),
                ),
                physical = listOf(
                    "الرشاقة" to pick("الرشاقة", 0),
                    "القفز" to pick("القفز", 1),
                    "القوة البدنية" to pick("القوة", -2),
                    "اللياقة" to player.fitness.coerceIn(30, 100),
                ),
                goalkeeping = listOf(
                    "رد الفعل" to pick("رد الفعل", 2),
                    "الإمساك" to pick("الإمساك", 1),
                    "الارتماء" to pick("الارتماء", 1),
                    "الخروج للكرات" to pick("الخروج", 0),
                    "حراسة المرمى" to r.coerceIn(25, 99),
                ),
            )
        }
        return GroupedAttributes(
            technical = listOf(
                "التمرير" to pick("التمرير"),
                "التسديد" to pick("التسديد", -2),
                "المراوغة" to pick("المراوغة", -1),
                "الإنهاء" to pick("الإنهاء", if (player.group == "FWD") 2 else -4),
                "العرضيات" to pick("العرضيات", -2),
            ),
            mental = listOf(
                "التمركز" to pick("التمركز"),
                "الرؤية" to pick("الرؤية", -1),
                "التركيز" to pick("التركيز"),
                "اتخاذ القرار" to pick("اتخاذ القرار", 0),
                "الشجاعة" to (player.form.coerceIn(5.0f, 8.8f) * 8.0f + r * 0.28f).roundToInt().coerceIn(30, 99),
            ),
            physical = listOf(
                "السرعة" to pick("السرعة", 1),
                "التحمل" to pick("التحمل", 0),
                "القوة البدنية" to pick("القوة", -1),
                "الرشاقة" to pick("الرشاقة", 0),
                "اللياقة الحالية" to player.fitness.coerceIn(30, 100),
            ),
            goalkeeping = listOf(
                "رد الفعل" to pick("رد الفعل", -35).coerceIn(10, 45),
                "الإمساك" to pick("الإمساك", -38).coerceIn(10, 40),
            ),
        )
    }

    fun searchGlobal(
        state: GameState,
        query: String,
        category: GlobalSearchCategory = GlobalSearchCategory.ALL,
        limit: Int = 80,
    ): List<GlobalSearchItem> {
        val q = query.trim().lowercase()
        val out = mutableListOf<GlobalSearchItem>()
        fun matches(text: String): Boolean = q.isBlank() || text.lowercase().contains(q)

        // 1. Clubs (league + world)
        if (category == GlobalSearchCategory.ALL || category == GlobalSearchCategory.CLUBS) {
            state.teams.forEach { t ->
                if (matches(t.club) || matches(state.leagueName)) {
                    out += GlobalSearchItem(
                        id = "club:l:${t.id}",
                        title = t.club,
                        subtitle = "${state.leagueName} • السمعة ${t.reputation.takeIf { it > 0 } ?: 70}",
                        badgeText = if (t.id == state.myTeam.id) "فريقي" else "نادٍ",
                        category = GlobalSearchCategory.CLUBS,
                        colorHex = t.colorHex,
                        logoUrl = t.logoUrl,
                        targetClubId = "l:${t.id}",
                    )
                }
            }
            state.worldClubs.take(60).forEach { wc ->
                if (matches(wc.name) || matches(wc.leagueName) || matches(wc.country)) {
                    out += GlobalSearchItem(
                        id = "club:${wc.id}",
                        title = wc.name,
                        subtitle = "${wc.leagueName} • ${wc.country}",
                        badgeText = "عالمي",
                        category = GlobalSearchCategory.CLUBS,
                        colorHex = wc.colorHex,
                        logoUrl = wc.logoUrl,
                        targetClubId = wc.id,
                        isEstimated = !wc.isRealFetched,
                    )
                }
            }
        }

        // 2. Players (my team first, then league, then world)
        if (category == GlobalSearchCategory.ALL || category == GlobalSearchCategory.PLAYERS) {
            state.myTeam.players.forEachIndexed { idx, p ->
                if (matches(p.name) || matches(p.posCode) || matches(p.nationality) || matches(state.myTeam.club)) {
                    out += GlobalSearchItem(
                        id = "pl:my:${p.id}",
                        title = p.name,
                        subtitle = "${p.posCode} • ${p.age}س • ${state.myTeam.club} • ${ValuationEngine.formatEuro(GameEngine.playerPriceDouble(p, state.leagueSlug, EconomyEngine.effectiveClubReputation(state)))}",
                        badgeText = "${p.rating}",
                        category = GlobalSearchCategory.PLAYERS,
                        colorHex = state.myTeam.colorHex,
                        logoUrl = p.photoUrl,
                        myPlayerIndex = idx,
                        targetClubId = "l:${state.myTeam.id}",
                    )
                }
            }
            state.teams.filter { it.id != state.myTeam.id }.forEach { t ->
                t.players.take(25).forEach { p ->
                    if (q.isNotBlank() && (matches(p.name) || matches(p.nationality) || matches(t.club))) {
                        out += GlobalSearchItem(
                            id = "pl:l:${t.id}:${p.id}",
                            title = p.name,
                            subtitle = "${p.posCode} • ${p.age}س • ${t.club} • ${p.nationality}",
                            badgeText = "${p.rating}",
                            category = GlobalSearchCategory.PLAYERS,
                            colorHex = t.colorHex,
                            logoUrl = p.photoUrl,
                            targetClubId = "l:${t.id}",
                        )
                    }
                }
            }
            state.worldClubs.forEach { wc ->
                wc.players.forEach { p ->
                    if (q.isNotBlank() && (matches(p.name) || matches(p.nationality) || matches(wc.name))) {
                        out += GlobalSearchItem(
                            id = "pl:${wc.id}:${p.id}",
                            title = p.name,
                            subtitle = "${p.posCode} • ${p.age}س • ${wc.name} • ${wc.leagueName}",
                            badgeText = "${p.rating}",
                            category = GlobalSearchCategory.PLAYERS,
                            colorHex = wc.colorHex,
                            logoUrl = p.photoUrl,
                            targetClubId = wc.id,
                            isEstimated = !p.isRealPlayer,
                        )
                    }
                }
            }
        }

        // 3. National Teams
        if (category == GlobalSearchCategory.ALL || category == GlobalSearchCategory.NATIONAL_TEAMS) {
            val nations = linkedSetOf<String>()
            state.competitions?.nationalTeam?.nationName?.takeIf { it.isNotBlank() }?.let { nations += it }
            listOf("مصر", "المغرب", "تونس", "الجزائر", "جنوب أفريقيا", "السنغال", "نيجيريا", "السعودية", "إنجلترا", "إسبانيا", "فرنسا", "ألمانيا", "إيطاليا", "الأرجنتين", "البرازيل")
                .forEach { nations += it }
            nations.forEach { n ->
                if (matches(n)) {
                    val (rank, confed) = nationRankingAndConfed(n)
                    out += GlobalSearchItem(
                        id = "nat:$n",
                        title = "منتخب $n",
                        subtitle = "$confed • تصنيف تقديري #$rank",
                        badgeText = "منتخب",
                        category = GlobalSearchCategory.NATIONAL_TEAMS,
                        colorHex = 0xFF39C6E6L,
                        targetNationName = n,
                        isEstimated = true,
                    )
                }
            }
        }

        // 4. Competitions
        if (category == GlobalSearchCategory.ALL || category == GlobalSearchCategory.COMPETITIONS) {
            val comps = mutableListOf<Triple<String, String, String>>()
            comps += Triple("comp:league", state.leagueName, "الدوري المحلي • الجولة ${state.round}/${state.totalRounds}")
            state.competitions?.let { c ->
                val cupStage = listOf("دور الـ16", "ربع النهائي", "نصف النهائي", "النهائي", "انتهت").getOrElse(c.domesticCup.roundIndex) { "الأدوار" }
                comps += Triple("comp:cup", c.domesticCup.name, "الكأس المحلي • $cupStage")
                comps += Triple("comp:super", c.superCup.name, "كأس السوبر")
                comps += Triple("comp:continental", c.continental.tournamentName, "بطولة قارية • ${c.continental.stage}")
            }
            WorldCatalog.LEAGUE_NAMES.entries.take(18).forEach { (slug, name) ->
                if (name != state.leagueName) comps += Triple("comp:w:$slug", name, "دوري عالمي")
            }
            comps.forEach { (cid, cname, sub) ->
                if (matches(cname) || matches(sub)) {
                    out += GlobalSearchItem(
                        id = cid,
                        title = cname,
                        subtitle = sub,
                        badgeText = "بطولة",
                        category = GlobalSearchCategory.COMPETITIONS,
                        colorHex = 0xFFFFB703L,
                        targetCompetitionId = cid,
                    )
                }
            }
        }

        // 5. Managers
        if (category == GlobalSearchCategory.ALL || category == GlobalSearchCategory.MANAGERS) {
            if (matches(state.coachName) || matches(state.myTeam.club)) {
                out += GlobalSearchItem(
                    id = "mgr:me",
                    title = state.coachName,
                    subtitle = "مدرب ${state.myTeam.club} (أنت)",
                    badgeText = "مدرب",
                    category = GlobalSearchCategory.MANAGERS,
                    colorHex = 0xFF00D68FL,
                    targetClubId = "l:${state.myTeam.id}",
                )
            }
            state.livingWorld?.managers.orEmpty().forEach { m ->
                if (matches(m.name) || matches(m.clubName)) {
                    val clubTeam = state.teams.firstOrNull { it.club == m.clubName }
                    val wc = state.worldClubs.firstOrNull { it.name == m.clubName }
                    val cid = when {
                        clubTeam != null -> "l:${clubTeam.id}"
                        wc != null -> wc.id
                        else -> ""
                    }
                    out += GlobalSearchItem(
                        id = "mgr:${m.clubId}:${m.name}",
                        title = m.name,
                        subtitle = "مدرب ${m.clubName} • السمعة ${m.reputation} • ${m.style.label}",
                        badgeText = "${m.reputation}",
                        category = GlobalSearchCategory.MANAGERS,
                        colorHex = 0xFFFFB703L,
                        targetClubId = cid,
                    )
                }
            }
        }

        // 6. Stadiums
        if (category == GlobalSearchCategory.ALL || category == GlobalSearchCategory.STADIUMS) {
            val seen = mutableSetOf<String>()
            state.teams.forEach { t ->
                val (stad, cap) = clubStadium(t.club)
                val key = "$stad:${t.club}"
                if (seen.add(key) && (matches(stad) || matches(t.club))) {
                    out += GlobalSearchItem(
                        id = "stad:l:${t.id}",
                        title = stad,
                        subtitle = "ملعب ${t.club} • السعة ~${cap / 1000} ألف",
                        badgeText = "ملعب",
                        category = GlobalSearchCategory.STADIUMS,
                        colorHex = t.colorHex,
                        targetClubId = "l:${t.id}",
                    )
                }
            }
        }

        return out.take(limit)
    }

    fun buildClubProfile(state: GameState, targetClubId: String): ClubProfileData {
        // Resolve active league club first
        val leagueTeam: Team? = if (targetClubId.startsWith("l:")) {
            val tid = targetClubId.removePrefix("l:").toIntOrNull()
            state.teams.firstOrNull { it.id == tid }
        } else {
            state.teams.firstOrNull { it.club.equals(targetClubId, ignoreCase = true) || "l:${it.id}" == targetClubId }
        }

        if (leagueTeam != null) {
            val isMine = leagueTeam.id == state.myTeam.id
            val rep = if (isMine) EconomyEngine.effectiveClubReputation(state)
            else leagueTeam.reputation.takeIf { it > 0 } ?: EconomyEngine.initialClubReputation(leagueTeam, state.leagueSlug, state.competitions?.leagueTier ?: 1)
            val tier = state.competitions?.leagueTier ?: 1
            val finPower = WorldTransferCatalog.leagueTierOf(state.leagueSlug).coerceIn(1, 5)
            val (stad, cap) = clubStadium(leagueTeam.club)
            val mgr = if (isMine) state.coachName
            else state.livingWorld?.managers?.firstOrNull { it.clubName == leagueTeam.club }?.name ?: "مدرب الفريق"
            val transferBud = if (isMine) ValuationEngine.effectiveTransferBudget(state)
            else leagueTeam.budgetMillions.toDouble().takeIf { it > 0.0 }
                ?: ValuationEngine.calculateClubTransferBudget(leagueTeam.club, state.leagueSlug, rep, tier, finPower)
            val wageBill = ValuationEngine.squadAnnualWageBill(leagueTeam.players)
            val wageBud = if (isMine) ValuationEngine.effectiveWageBudget(state)
            else maxOf(wageBill * 1.15, ValuationEngine.calculateClubWageBudget(leagueTeam.club, state.leagueSlug, rep, tier, finPower))
            val sqVal = leagueTeam.players.sumOf { p ->
                if (p.marketValueMillions > 0.0) p.marketValueMillions
                else ValuationEngine.calculatePlayerValueMillions(p, state.leagueSlug, rep, tier)
            }
            val rivals = state.teams
                .filter { it.id != leagueTeam.id }
                .sortedByDescending { kotlin.math.abs((it.reputation.takeIf { r -> r > 0 } ?: 70) - rep) * -1 }
                .take(4)
                .map { "l:${it.id}" to it.club }
            val staff = if (isMine) {
                state.clubMgmt?.staff.orEmpty().map { "${it.role}: ${it.name}" to "المستوى ${it.level}/5" }
            } else {
                listOf("مساعد المدرب" to "تقدير: ${((rep / 22).coerceIn(2, 5))}/5", "رئيس الكشافة" to "تقدير: ${((rep / 24).coerceIn(1, 5))}/5")
            }
            val honours = if (isMine) {
                state.history.filter { it.position == 1 }.map { "بطل ${state.leagueName} — موسم ${it.season}" }
                    .ifEmpty { listOf("لم تُسجل ألقاب بعد في هذه المسيرة") }
            } else {
                listOf("ينافس في ${state.leagueName}")
            }
            val cupRoundLabel = state.competitions?.domesticCup?.let { cup ->
                listOf("دور الـ16", "ربع النهائي", "نصف النهائي", "النهائي", "انتهت").getOrElse(cup.roundIndex) { "الأدوار" }
            }
            val fixtures = listOfNotNull(
                "الجولة ${state.round + 1}: ضد ${state.teams.firstOrNull { it.id != leagueTeam.id }?.club ?: "-"}",
                state.competitions?.domesticCup?.let { "${it.name}: ${cupRoundLabel.orEmpty()}" },
                state.competitions?.continental?.let { "${it.tournamentName}: ${it.stage}" },
            )
            val transfers = state.transferHistory
                .filter { it.fromClub == leagueTeam.club || it.toClub == leagueTeam.club }
                .take(8)
                .map { "${it.playerName}: ${it.fromClub} ← ${it.toClub} (${if (it.fee > 0) ValuationEngine.formatEuroInt(it.fee) else "إعارة/حر"})" }
                .ifEmpty { listOf("لا توجد انتقالات مسجلة مؤخراً") }
            val histLines = if (isMine && state.history.isNotEmpty()) {
                state.history.take(8).map { "موسم ${it.season}: المركز ${it.position} • البطل: ${it.champion}" }
            } else {
                listOf("الترتيب الحالي: لعب ${leagueTeam.played} • نقاط ${leagueTeam.points} • أهداف ${leagueTeam.goalsFor}:${leagueTeam.goalsAgainst}")
            }
            return ClubProfileData(
                id = "l:${leagueTeam.id}",
                name = leagueTeam.club,
                leagueSlug = state.leagueSlug,
                leagueName = state.leagueName,
                divisionLabel = CompetitionsEngine.tierName(tier),
                country = countryForLeague(state.leagueSlug),
                colorHex = leagueTeam.colorHex,
                logoUrl = leagueTeam.logoUrl,
                reputation = rep,
                stadiumName = stad,
                stadiumCapacity = cap,
                managerName = mgr,
                foundedNote = if (isMine) "نادي المسيرة الحالي" else "منافس في ${state.leagueName}",
                isMyClub = isMine,
                isFinancesEstimated = !isMine,
                transferBudgetMillions = transferBud,
                wageBudgetMillions = wageBud,
                squadValueMillions = sqVal,
                annualWageBillMillions = wageBill,
                squad = leagueTeam.players.sortedByDescending { it.rating },
                staffList = staff,
                rivals = rivals,
                honours = honours,
                fixtures = fixtures,
                transfers = transfers,
                historyLines = histLines,
            )
        }

        // Otherwise check worldClubs
        val wc: WorldClub = state.worldClubs.firstOrNull { it.id == targetClubId }
            ?: return buildClubProfile(state, "l:${state.myTeam.id}")
        val (stad, cap) = clubStadium(wc.name)
        val tb = ValuationEngine.calculateClubTransferBudget(wc.name, wc.leagueSlug, wc.reputation, 1, wc.financialPower)
        val wb = ValuationEngine.calculateClubWageBudget(wc.name, wc.leagueSlug, wc.reputation, 1, wc.financialPower)
        val sqVal = wc.players.sumOf { p ->
            if (p.marketValueMillions > 0.0) p.marketValueMillions
            else ValuationEngine.calculatePlayerValueMillions(p, wc.leagueSlug, wc.reputation, 1)
        }
        val wageBill = ValuationEngine.squadAnnualWageBill(wc.players)
        val mgr = state.livingWorld?.managers?.firstOrNull { it.clubName == wc.name }?.name ?: "مدرب عالمي"
        val rivals = state.worldClubs
            .filter { it.id != wc.id && it.leagueSlug == wc.leagueSlug }
            .take(4)
            .map { it.id to it.name }
        val transfers = state.transferHistory
            .filter { it.fromClub == wc.name || it.toClub == wc.name }
            .take(8)
            .map { "${it.playerName}: ${it.fromClub} ← ${it.toClub}" }
            .ifEmpty { listOf("لا توجد تحركات مسجلة في ملف الحفظ") }
        return ClubProfileData(
            id = wc.id,
            name = wc.name,
            leagueSlug = wc.leagueSlug,
            leagueName = wc.leagueName,
            divisionLabel = "الدرجة الممتازة",
            country = wc.country,
            colorHex = wc.colorHex,
            logoUrl = wc.logoUrl,
            reputation = wc.reputation,
            stadiumName = stad,
            stadiumCapacity = cap,
            managerName = mgr,
            foundedNote = if (wc.isRealFetched) "بيانات حقيقية محفوظة" else "ملف عالمي تقديري",
            isMyClub = false,
            isFinancesEstimated = true,
            transferBudgetMillions = tb,
            wageBudgetMillions = wb,
            squadValueMillions = sqVal,
            annualWageBillMillions = wageBill,
            squad = wc.players.sortedByDescending { it.rating },
            staffList = listOf("الجهاز الفني" to "تقدير: ${wc.financialPower}/5"),
            rivals = rivals,
            honours = listOf(if (wc.playsContinental) "مشارك في البطولات القارية" else "ينافس محلياً في ${wc.leagueName}"),
            fixtures = listOf("الموسم ${state.season}: ${wc.leagueName}"),
            transfers = transfers,
            historyLines = listOf("السمعة العالمية: ${wc.reputation}/99 • القوة المالية: ${wc.financialPower}/5"),
        )
    }

    fun buildCompetitionProfile(state: GameState, competitionId: String): CompetitionProfileData {
        val comps = state.competitions
        return when {
            competitionId == "comp:cup" && comps != null -> {
                val cup = comps.domesticCup
                val stageText = listOf("دور الـ16", "ربع النهائي", "نصف النهائي", "النهائي", "انتهت").getOrElse(cup.roundIndex) { "الأدوار" }
                CompetitionProfileData(
                    id = competitionId,
                    name = cup.name,
                    kind = "CUP",
                    subtitle = "دور: $stageText",
                    rules = listOf("خروج المغلوب من مباراة واحدة", "وقت إضافي وركلات ترجيح عند التعادل", "جوائز مالية تصاعدية لكل دور"),
                    table = emptyList(),
                    bracketRounds = cup.fixtures.map { fx ->
                        val label = if (fx.played) "${fx.homeName} ${fx.homeGoals} - ${fx.awayGoals} ${fx.awayName}" else "${fx.homeName} - ${fx.awayName}"
                        label to fx.roundName
                    },
                    fixtures = cup.fixtures.map { "${it.roundName}: ${it.homeName} ضد ${it.awayName}" },
                    leaders = emptyList(),
                    pastWinners = state.history.map { "موسم ${it.season}: بطل الدوري ${it.champion}" }.ifEmpty { listOf("تُسجّل الألقاب بنهاية كل موسم") },
                    records = listOf("نظام الكأس المحلي الحالي"),
                    isActiveLeague = false,
                )
            }
            competitionId == "comp:super" && comps != null -> {
                val sc = comps.superCup
                CompetitionProfileData(
                    id = competitionId,
                    name = sc.name,
                    kind = "SUPER",
                    subtitle = if (sc.played) "انتهت" else "قادمة",
                    rules = listOf("مباراة فاصلة بين البطل ووصيف/بطل الكأس", "جائزة مالية فورية ورفع سمعة النادي"),
                    table = emptyList(),
                    bracketRounds = listOf((if (sc.played) "${sc.homeName} ${sc.homeGoals} - ${sc.awayGoals} ${sc.awayName}" else "${sc.homeName} - ${sc.awayName}") to "النهائي"),
                    fixtures = listOf("${sc.homeName} ضد ${sc.awayName}"),
                    leaders = emptyList(),
                    pastWinners = listOf("سجل الأبطال يُحدّث مع كل موسم"),
                    records = listOf("بطولة مباراة واحدة"),
                    isActiveLeague = false,
                )
            }
            competitionId == "comp:continental" && comps != null -> {
                val cont = comps.continental
                CompetitionProfileData(
                    id = competitionId,
                    name = cont.tournamentName,
                    kind = "CONTINENTAL",
                    subtitle = "المرحلة: ${cont.stage}",
                    rules = listOf("مجموعات ثم أدوار إقصائية", "مكافآت قارية عالية وزيادة سمعة اللاعبين والنادي"),
                    table = emptyList(),
                    bracketRounds = cont.groups.getOrNull(cont.myGroupIndex).orEmpty().sortedByDescending { it.points }.map { "${it.clubName} (${it.points} ن | لعب ${it.played})" to "المجموعة" },
                    fixtures = cont.knockouts.map { "${it.roundName}: ${it.homeName} ضد ${it.awayName}" },
                    leaders = emptyList(),
                    pastWinners = listOf("يُحفظ بطل البطولة بنهاية الموسم"),
                    records = listOf("الجوائز المالية تتبع سمعة البطولة"),
                    isActiveLeague = false,
                )
            }
            else -> {
                val slug = competitionId.removePrefix("comp:w:").takeIf { competitionId.startsWith("comp:w:") }
                val isActive = slug == null || slug == state.leagueSlug
                val leagueName = if (isActive) state.leagueName else WorldCatalog.leagueName(slug)
                val ranked = if (isActive) GameEngine.standings(state) else emptyList()
                val scorers = if (isActive) GameEngine.topScorers(state, onlyMine = false, limit = 8) else emptyList()
                val leaders = scorers.map { sc ->
                    val clubTeam = state.teams.firstOrNull { it.club == sc.clubName }
                    val myIdx = if (clubTeam?.id == state.myTeam.id) state.myTeam.players.indexOfFirst { it.name == sc.playerName } else -1
                    CompetitionLeader("هدّاف", sc.playerName, clubTeam?.let { "l:${it.id}" }.orEmpty(), sc.clubName, myIdx, "${sc.goals} هدف")
                }
                val recs = state.livingWorld?.records.orEmpty().take(5).map { "${it.title}: ${it.holderName} (${it.valueText})" }
                    .ifEmpty { listOf("لم تُكسر أرقام قياسية بعد") }
                CompetitionProfileData(
                    id = if (isActive) "comp:league" else competitionId,
                    name = leagueName,
                    kind = "LEAGUE",
                    subtitle = if (isActive) "الموسم ${state.season} • الجولة ${state.round}/${state.totalRounds}" else "مسابقة عالمية مسجلة",
                    rules = listOf(
                        "فوز = 3 نقاط • تعادل = 1 نقطة • خسارة = 0",
                        "كسر التعادل: فارق الأهداف ثم الأهداف المسجلة",
                        "عدد الفرق الحالي: ${if (isActive) state.teams.size else 20}",
                    ),
                    table = ranked,
                    bracketRounds = emptyList(),
                    fixtures = if (isActive) listOf("الجولة القادمة: ${state.round + 1} من ${state.totalRounds}") else listOf("يمكن بدء مسيرة جديدة في هذا الدوري"),
                    leaders = leaders,
                    pastWinners = state.history.map { "موسم ${it.season}: ${it.champion} (الهداف: ${it.topScorer})" }.ifEmpty { listOf("سجل الأبطال يبدأ مع نهاية الموسم الأول") },
                    records = recs,
                    isActiveLeague = isActive,
                )
            }
        }
    }

    fun buildNationalTeamProfile(state: GameState, nationName: String): NationalTeamProfileData {
        val currentNt = state.competitions?.nationalTeam
        val isCurrent = currentNt != null && currentNt.nationName.equals(nationName, ignoreCase = true)
        val (rank, confed) = nationRankingAndConfed(nationName)
        val matched = mutableListOf<Pair<Player, String>>()
        state.teams.forEach { t ->
            t.players.filter { it.nationality.contains(nationName, ignoreCase = true) || nationName.contains(it.nationality, ignoreCase = true) && it.nationality.isNotBlank() }
                .forEach { matched += it to t.club }
        }
        state.worldClubs.forEach { wc ->
            wc.players.filter { it.nationality.contains(nationName, ignoreCase = true) }
                .forEach { matched += it to wc.name }
        }
        val squad = matched.distinctBy { it.first.name }.sortedByDescending { it.first.rating }.take(26)
        val fixtures = if (isCurrent && currentNt.played > 0) {
            listOf("المباريات الدولية الملعوبة: ${currentNt.played} • النقاط: ${currentNt.points} • المرحلة: ${currentNt.stage}")
        } else {
            listOf("التوقف الدولي القادم: مباريات ودية ورسمية (تقديري)")
        }
        val history = listOf("الاتحاد القاري: $confed", "التصنيف العالمي الحالي (تقديري): #${if (isCurrent) currentNt.fifaRank else rank}")
        return NationalTeamProfileData(
            name = nationName,
            fifaRanking = if (isCurrent) currentNt.fifaRank else rank,
            coachName = if (isCurrent) "المدرب الوطني (${currentNt.nationName})" else "مدرب منتخب $nationName (تقدير)",
            confederation = confed,
            squad = squad,
            fixtures = fixtures,
            history = history,
            isCurrentNation = isCurrent,
            isEstimated = true,
        )
    }
}
