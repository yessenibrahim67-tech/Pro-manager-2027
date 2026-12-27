package com.example.data.engine

import com.example.data.model.ClubWorldCupState
import com.example.data.model.CompetitionDrawPot
import com.example.data.model.CompetitionDrawState
import com.example.data.model.CompetitionRegistration
import com.example.data.model.CompetitionsState
import com.example.data.model.CupFixture
import com.example.data.model.GameState
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.KnockoutRuleNote
import com.example.data.model.LeagueCupState
import com.example.data.model.RichCalendarEvent
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object CalendarAndDrawsEngine {

    private val ROUND_NAMES = listOf("دور الـ16", "ربع النهائي", "نصف النهائي", "النهائي")
    val SEASON_MONTHS = listOf(
        "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
        "يناير", "فبراير", "مارس", "أبريل", "مايو",
    )

    fun regionOf(slug: String): String = when {
        slug in WorldCatalog.CLUB_LEAGUES["أوروبا"].orEmpty() || slug.startsWith("uefa.") -> "europe"
        slug in WorldCatalog.CLUB_LEAGUES["آسيا"].orEmpty() || slug.startsWith("afc.") -> "asia"
        slug in WorldCatalog.CLUB_LEAGUES["أمريكا الجنوبية"].orEmpty() || slug.startsWith("conmebol.") -> "sa"
        slug in WorldCatalog.CLUB_LEAGUES["أمريكا الشمالية"].orEmpty() || slug.startsWith("concacaf.") -> "na"
        else -> "africa"
    }

    fun leagueCupInfo(slug: String): Pair<Boolean, String> {
        val cc = LeaguePyramidEngine.countryCodeOf(slug)
        return when (cc) {
            "eng" -> true to "كأس الرابطة الإنجليزية (كاراباو)"
            "egy" -> true to "كأس رابطة الأندية المصرية"
            "por" -> true to "كأس الرابطة البرتغالية"
            "sco" -> true to "كأس الرابطة الاسكتلندية"
            "mar" -> true to "كأس التميز المغربي"
            else -> false to "لا يوجد كأس رابطة نشط"
        }
    }

    fun continentalCompetitionName(slug: String, tier: Int): Pair<String, String> {
        return when (regionOf(slug)) {
            "europe" -> when (tier) {
                1 -> "دوري أبطال أوروبا" to "LEAGUE_PHASE"
                2 -> "الدوري الأوروبي" to "LEAGUE_PHASE"
                else -> "دوري المؤتمر الأوروبي" to "LEAGUE_PHASE"
            }
            "asia" -> when (tier) {
                1 -> "دوري أبطال آسيا للنخبة" to "LEAGUE_PHASE"
                else -> "دوري أبطال آسيا 2" to "GROUPS"
            }
            "sa" -> when (tier) {
                1 -> "كوبا ليبرتادوريس" to "GROUPS"
                else -> "كوبا سودأمريكانا" to "GROUPS"
            }
            "na" -> "كأس أبطال الكونكاكاف" to "GROUPS"
            else -> when (tier) {
                1 -> "دوري أبطال أفريقيا" to "GROUPS"
                else -> "كأس الكونفيدرالية الأفريقية" to "GROUPS"
            }
        }
    }

    fun continentalSuperCupName(slug: String): String = when (regionOf(slug)) {
        "europe" -> "كأس السوبر الأوروبي"
        "africa" -> "كأس السوبر الأفريقي"
        "asia" -> "كأس السوبر الآسيوي"
        "sa" -> "ريكوبا سودأمريكانا"
        else -> "كأس السوبر القاري"
    }

    fun realCalendarYearForSeason(season: Int): Int = 2025 + season // Season 1 = 2026/27

    fun nextClubWorldCupYear(currentYear: Int): Int {
        // Real FIFA Club World Cup 4-year cycle: 2025, 2029, 2033, ...
        if (currentYear <= 2029) return 2029
        val rem = (currentYear - 2025) % 4
        return if (rem == 0) currentYear else currentYear + (4 - rem)
    }

    fun isClubWorldCupYear(year: Int): Boolean = year >= 2025 && (year - 2025) % 4 == 0

    fun resolveQualificationFromFinish(
        slug: String,
        prevPosition: Int,
        wonDomesticCup: Boolean,
        leagueTier: Int,
    ): Pair<Int, String> {
        if (leagueTier > 1 && !wonDomesticCup) {
            return 0 to "لا يوجد تأهل قاري (درجة $leagueTier — يُفتح بالفوز بالكأس أو الصعود)"
        }
        val region = regionOf(slug)
        return when (region) {
            "europe" -> when {
                prevPosition in 1..4 -> 1 to "تأهلت إلى دوري أبطال أوروبا (مركز $prevPosition)"
                prevPosition in 5..6 || wonDomesticCup -> 2 to "تأهلت إلى الدوري الأوروبي"
                prevPosition == 7 -> 3 to "تأهلت إلى دوري المؤتمر الأوروبي"
                else -> 0 to "لم تتأهل للبطولات الأوروبية (مركز $prevPosition)"
            }
            "africa" -> when {
                prevPosition in 1..2 -> 1 to "تأهلت إلى دوري أبطال أفريقيا (مركز $prevPosition)"
                prevPosition in 3..4 || wonDomesticCup -> 2 to "تأهلت إلى كأس الكونفيدرالية"
                else -> 0 to "لم تتأهل للبطولات الأفريقية (مركز $prevPosition)"
            }
            else -> when {
                prevPosition in 1..2 || wonDomesticCup -> 1 to "تأهلت إلى البطولة القارية الأولى"
                prevPosition in 3..4 -> 2 to "تأهلت إلى البطولة القارية الثانية"
                else -> 0 to "لم تتأهل قارياً هذا الموسم"
            }
        }
    }

    fun buildLeagueCup(state: GameState, random: Random = Random.Default): LeagueCupState {
        val (enabled, name) = leagueCupInfo(state.leagueSlug)
        if (!enabled) return LeagueCupState(name = name, enabled = false)
        val myClub = state.myTeam.club
        val pool = state.teams.map { it.club }.filter { it != myClub }.shuffled(random).toMutableList()
        while (pool.size < 15) pool.add("منافس الرابطة ${pool.size + 1}")
        val participants = (listOf(myClub) + pool.take(15)).shuffled(random)
        val fx = (0 until 16 step 2).map { i ->
            val h = participants[i]
            val a = participants[i + 1]
            CupFixture(
                id = "lgcup_r0_$i",
                homeName = h,
                awayName = a,
                roundName = ROUND_NAMES[0],
                isMyMatch = h == myClub || a == myClub,
            )
        }
        return LeagueCupState(name = name, enabled = true, roundIndex = 0, fixtures = fx)
    }

    fun buildClubWorldCup(state: GameState): ClubWorldCupState {
        val year = realCalendarYearForSeason(state.season)
        val active = isClubWorldCupYear(year)
        val nextY = nextClubWorldCupYear(year)
        val qualified = listOf(
            "ريال مدريد", "مانشستر سيتي", "بايرن ميونخ", "باريس سان جيرمان",
            "الأهلي", "ماميلودي صنداونز", "الوداد", "الهلال السعودي",
            "بالميراس", "فلامنغو", "ريفر بليت", "إنتر ميامي",
        )
        val fixtures = if (active) {
            listOf(
                CupFixture("cwc_qf_0", qualified[0], qualified[4], roundName = "ربع النهائي", isMyMatch = state.myTeam.club in listOf(qualified[0], qualified[4])),
                CupFixture("cwc_qf_1", qualified[1], qualified[7], roundName = "ربع النهائي", isMyMatch = state.myTeam.club in listOf(qualified[1], qualified[7])),
                CupFixture("cwc_qf_2", qualified[2], qualified[8], roundName = "ربع النهائي", isMyMatch = state.myTeam.club in listOf(qualified[2], qualified[8])),
                CupFixture("cwc_qf_3", qualified[3], qualified[9], roundName = "ربع النهائي", isMyMatch = state.myTeam.club in listOf(qualified[3], qualified[9])),
            )
        } else emptyList()
        return ClubWorldCupState(
            nextYear = nextY,
            activeThisSeason = active,
            stage = if (active) "البطولة نشطة — نسخة $year" else "النسخة القادمة في صيف $nextY (كل 4 سنوات)",
            qualifiedClubs = qualified,
            fixtures = fixtures,
        )
    }

    fun ensureRegistrations(state: GameState): List<CompetitionRegistration> {
        val existing = state.competitions?.registrations.orEmpty()
        val myIds = state.myTeam.players.map { it.id }
        val spec = LeaguePyramidEngine.ruleForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val needed = listOf(
            Triple("league", spec.nameAr, spec.squadLimit to spec.foreignPlayerLimit),
            Triple("cup", state.competitions?.domesticCup?.name ?: "الكأس المحلي", 26 to spec.foreignPlayerLimit),
            Triple("continental", state.competitions?.continental?.tournamentName ?: "البطولة القارية", 25 to spec.foreignPlayerLimit),
        )
        return needed.map { (key, name, limits) ->
            val old = existing.firstOrNull { it.competitionKey == key }
            if (old != null && old.registeredPlayerIds.isNotEmpty()) {
                old.copy(
                    competitionName = name,
                    registeredPlayerIds = old.registeredPlayerIds.filter { it in myIds }.ifEmpty { myIds.take(limits.first) },
                )
            } else {
                CompetitionRegistration(
                    competitionKey = key,
                    competitionName = name,
                    maxPlayers = limits.first,
                    maxForeign = limits.second,
                    registeredPlayerIds = state.myTeam.players.sortedByDescending { it.rating }.take(limits.first).map { it.id },
                    deadlineRound = if (key == "continental") 4 else 6,
                    isLocked = state.round > 6,
                )
            }
        }
    }

    fun ensurePhase3State(state: GameState, random: Random = Random.Default): GameState {
        val comps = state.competitions ?: return state
        val (lcEnabled, lcName) = leagueCupInfo(state.leagueSlug)
        val needsLc = comps.leagueCup.fixtures.isEmpty() && lcEnabled && !comps.leagueCup.enabled
        val updatedLc = if (needsLc) buildLeagueCup(state, random) else comps.leagueCup.copy(name = lcName, enabled = lcEnabled)
        val updatedCwc = if (comps.clubWorldCup.qualifiedClubs.isEmpty()) buildClubWorldCup(state) else comps.clubWorldCup
        val (_, fmt) = continentalCompetitionName(state.leagueSlug, comps.continentalTier.coerceIn(1, 3))
        val regs = if (comps.registrations.isEmpty()) ensureRegistrations(state) else comps.registrations
        val changed = needsLc || comps.clubWorldCup.qualifiedClubs.isEmpty() || comps.registrations.isEmpty() || comps.continentalFormat != fmt
        if (!changed) return state
        return state.copy(
            competitions = comps.copy(
                leagueCup = updatedLc,
                clubWorldCup = updatedCwc,
                continentalFormat = fmt,
                registrations = regs,
            )
        )
    }

    /**
     * Generates a 4-pot seeded draw with country-protection restrictions so two clubs
     * from the same country are never paired together in the opening draw when alternatives exist.
     */
    fun buildSeededDraw(
        state: GameState,
        competitionKey: String,
        random: Random = Random.Default,
    ): CompetitionDrawState {
        val comps = state.competitions
        val myClub = state.myTeam.club
        val compName = when (competitionKey) {
            "cup" -> comps?.domesticCup?.name ?: "الكأس المحلي"
            "league_cup" -> comps?.leagueCup?.name ?: "كأس الرابطة"
            else -> comps?.continental?.tournamentName ?: "البطولة القارية"
        }
        val formatLabel = if (competitionKey == "continental" && comps?.continentalFormat == "LEAGUE_PHASE") {
            "مرحلة الدوري (قرعة 4 أوعية مصنّفة)"
        } else {
            "أوعية مصنّفة ثم أدوار إقصائية"
        }

        // Build seeded club pool with country tags for protection
        val clubCountries = mutableMapOf<String, String>()
        val myCountry = LeaguePyramidEngine.countryCodeOf(state.leagueSlug)
        clubCountries[myClub] = myCountry
        val pool: MutableList<Pair<String, Int>> = mutableListOf(myClub to EconomyEngine.effectiveClubReputation(state))

        if (competitionKey == "continental") {
            state.worldClubs.take(24).forEach { wc ->
                if (pool.none { it.first == wc.name }) {
                    pool += wc.name to wc.reputation
                    clubCountries[wc.name] = LeaguePyramidEngine.countryCodeOf(wc.leagueSlug)
                }
            }
            val partners = listOf(
                "ريال مدريد" to "esp", "مانشستر سيتي" to "eng", "بايرن ميونخ" to "ger", "باريس سان جيرمان" to "fra",
                "إنتر ميلان" to "ita", "برشلونة" to "esp", "ليفربول" to "eng", "الأهلي" to "egy",
                "الترجي التونسي" to "tun", "صنداونز" to "rsa", "الوداد" to "mar", "الهلال السعودي" to "ksa",
                "اتحاد العاصمة" to "alg", "النصر السعودي" to "ksa", "بالميراس" to "bra", "فلامنغو" to "bra",
            )
            partners.forEach { (nm, cc) ->
                if (pool.size < 16 && pool.none { it.first == nm }) {
                    pool += nm to (72 + random.nextInt(18))
                    clubCountries[nm] = cc
                }
            }
        } else {
            state.teams.filter { it.club != myClub }.forEach { t ->
                pool += t.club to (t.reputation.takeIf { it > 0 } ?: 68)
                clubCountries[t.club] = myCountry
            }
        }
        while (pool.size < 16) {
            val filler = "نادي مصنّف ${pool.size + 1}"
            pool += filler to (60 + random.nextInt(15))
            clubCountries[filler] = "x${pool.size}"
        }
        val sorted = pool.distinctBy { it.first }.sortedByDescending { it.second }.take(16)
        val pots = (0 until 4).map { p ->
            CompetitionDrawPot(
                potNumber = p + 1,
                clubs = sorted.subList(p * 4, (p + 1) * 4).map { it.first },
            )
        }

        // Pair Pot 1 vs Pot 4, Pot 2 vs Pot 3 respecting country protection in continental draws
        val pairs = mutableListOf<Pair<String, String>>()
        val enforceCountry = competitionKey == "continental"
        fun pairPots(a: List<String>, b: List<String>) {
            val remaining = b.shuffled(random).toMutableList()
            for (clubA in a.shuffled(random)) {
                val cA = clubCountries[clubA] ?: "a"
                val pickIdx = if (enforceCountry) {
                    remaining.indexOfFirst { (clubCountries[it] ?: "b") != cA }.takeIf { it >= 0 } ?: 0
                } else 0
                val clubB = remaining.removeAt(pickIdx)
                pairs += clubA to clubB
            }
        }
        pairPots(pots[0].clubs, pots[3].clubs)
        pairPots(pots[1].clubs, pots[2].clubs)

        val brackets = pairs.chunked(2).mapIndexed { idx, chunk ->
            val left = chunk.getOrNull(0)?.let { "${it.first} × ${it.second}" }.orEmpty()
            val right = chunk.getOrNull(1)?.let { "${it.first} × ${it.second}" }.orEmpty()
            "مسار ${idx + 1}: $left   ←   $right"
        }

        return CompetitionDrawState(
            competitionName = compName,
            formatLabel = formatLabel,
            pots = pots,
            countryRestrictionNote = if (enforceCountry) {
                "حماية البلد مفعّلة: لا يتواجه ناديان من نفس الدولة في الدور الأول"
            } else {
                "قرعة مفتوحة محلياً مع تصنيف الأندية داخل 4 أوعية"
            },
            revealedPairs = emptyList(),
            pendingPairs = pairs,
            bracketLines = brackets,
            completed = false,
            isVerifiedFormat = true,
        )
    }

    fun revealNextDrawPair(draw: CompetitionDrawState, revealAll: Boolean = false): CompetitionDrawState {
        if (draw.pendingPairs.isEmpty()) return draw.copy(completed = true)
        return if (revealAll) {
            draw.copy(
                revealedPairs = draw.revealedPairs + draw.pendingPairs,
                pendingPairs = emptyList(),
                completed = true,
            )
        } else {
            val next = draw.pendingPairs.first()
            val rest = draw.pendingPairs.drop(1)
            draw.copy(
                revealedPairs = draw.revealedPairs + next,
                pendingPairs = rest,
                completed = rest.isEmpty(),
            )
        }
    }

    fun simulateKnockoutScore(
        isMyMatch: Boolean,
        state: GameState,
        homeName: String,
        awayName: String,
        random: Random = Random.Default,
    ): CupFixture {
        val myBoost = if (isMyMatch) ((GameEngine.strength(state.myTeam, state) - 65.0) * 0.04).coerceIn(-0.4, 0.7) else 0.0
        var hg = GameEngine.simulateGoals((1.4 + if (homeName == state.myTeam.club) myBoost else 0.0).coerceAtLeast(0.5), random)
        var ag = GameEngine.simulateGoals((1.1 + if (awayName == state.myTeam.club) myBoost else 0.0).coerceAtLeast(0.4), random)
        var wentEt = false
        var penText = ""
        val winner = if (hg > ag) {
            homeName
        } else if (ag > hg) {
            awayName
        } else {
            wentEt = true
            val etH = if (random.nextDouble() < 0.32) 1 else 0
            val etA = if (random.nextDouble() < 0.28) 1 else 0
            hg += etH
            ag += etA
            if (hg > ag) homeName
            else if (ag > hg) awayName
            else {
                val pH = 4 + random.nextInt(3)
                val pA = if (pH > 4) pH - 1 else 3
                val homeWinsPen = random.nextDouble() < (if (homeName == state.myTeam.club) 0.56 else 0.50)
                if (homeWinsPen) {
                    penText = "ترجيح $pH-$pA"
                    homeName
                } else {
                    penText = "ترجيح $pA-$pH"
                    awayName
                }
            }
        }
        return CupFixture(
            id = UUID.randomUUID().toString(),
            homeName = homeName,
            awayName = awayName,
            homeGoals = hg,
            awayGoals = ag,
            played = true,
            winnerName = winner,
            isMyMatch = isMyMatch,
            wentToExtraTime = wentEt,
            penaltiesSummary = penText,
        )
    }

    fun playLeagueCupRound(state: GameState, random: Random = Random.Default): Pair<GameState, String> {
        val ensured = ensurePhase3State(CompetitionsEngine.ensureInitial(state, random), random)
        val comps = ensured.competitions!!
        val lc = comps.leagueCup
        if (!lc.enabled) return ensured to "لا يوجد كأس رابطة نشط في هذا البلد"
        if (lc.roundIndex >= 4) return ensured to "انتهت بطولة ${lc.name} هذا الموسم!"

        val myClub = ensured.myTeam.club
        val roundName = ROUND_NAMES[lc.roundIndex]
        val unplayed = lc.fixtures.filter { it.roundName == roundName && !it.played }
        if (unplayed.isEmpty()) return ensured to "لا توجد مباريات متبقية في هذا الدور"

        val playedThisRound = unplayed.map { fx ->
            val sim = simulateKnockoutScore(fx.isMyMatch, ensured, fx.homeName, fx.awayName, random)
            fx.copy(
                homeGoals = sim.homeGoals,
                awayGoals = sim.awayGoals,
                played = true,
                winnerName = sim.winnerName,
                wentToExtraTime = sim.wentToExtraTime,
                penaltiesSummary = sim.penaltiesSummary,
            )
        }
        val winners = playedThisRound.map { it.winnerName }
        val updatedFx = lc.fixtures.map { fx -> playedThisRound.firstOrNull { it.id == fx.id } ?: fx }.toMutableList()

        val nextIdx = lc.roundIndex + 1
        var champion = lc.championName
        val myMatch = playedThisRound.firstOrNull { it.isMyMatch }
        val myWon = myMatch?.winnerName == myClub
        val eliminatedNow = myMatch != null && !myWon
        var moneyDelta = 0
        var newTrophies = comps.trophies
        if (nextIdx >= 4) {
            champion = winners.firstOrNull().orEmpty()
            if (champion == myClub) {
                moneyDelta = 3
                newTrophies = listOf("${lc.name} (م${ensured.season})") + comps.trophies
            }
        } else {
            val nextRoundName = ROUND_NAMES[nextIdx]
            var i = 0
            while (i + 1 < winners.size) {
                val h = winners[i]
                val a = winners[i + 1]
                updatedFx += CupFixture(
                    id = "lgcup_r${nextIdx}_$i",
                    homeName = h,
                    awayName = a,
                    roundName = nextRoundName,
                    isMyMatch = h == myClub || a == myClub,
                )
                i += 2
            }
        }
        val extraTag = when {
            myMatch?.penaltiesSummary?.isNotBlank() == true -> " (${myMatch.penaltiesSummary})"
            myMatch?.wentToExtraTime == true -> " (بعد وقت إضافي)"
            else -> ""
        }
        val msg = when {
            myMatch == null -> "أُجريت مباريات $roundName من ${lc.name}"
            champion == myClub -> "🏆 تتويج بـ ${lc.name}! (${myMatch.homeGoals}-${myMatch.awayGoals}$extraTag) +${moneyDelta}م"
            myWon -> "✅ فوز وتأهل في $roundName من ${lc.name}: ${myMatch.homeName} ${myMatch.homeGoals}-${myMatch.awayGoals} ${myMatch.awayName}$extraTag"
            else -> "❌ خروج من ${lc.name}: ${myMatch.homeName} ${myMatch.homeGoals}-${myMatch.awayGoals} ${myMatch.awayName}$extraTag"
        }
        val updated = ensured.copy(
            money = ensured.money + moneyDelta,
            morale = (ensured.morale + if (myWon) 4 else if (eliminatedNow) -4 else 0).coerceIn(0, 100),
            news = (listOf(msg) + ensured.news).take(15),
            competitions = comps.copy(
                leagueCup = lc.copy(
                    roundIndex = nextIdx,
                    fixtures = updatedFx,
                    championName = champion,
                    eliminated = lc.eliminated || eliminatedNow,
                ),
                trophies = newTrophies,
            ),
        )
        return updated to msg
    }

    fun playContinentalSuperCup(state: GameState, random: Random = Random.Default): Pair<GameState, String> {
        val ensured = ensurePhase3State(CompetitionsEngine.ensureInitial(state, random), random)
        val comps = ensured.competitions!!
        if (comps.continentalSuperCupPlayed) return ensured to "تم لعب السوبر القاري هذا الموسم بالفعل"
        val cupName = continentalSuperCupName(ensured.leagueSlug)
        val opp = comps.continental.groups.flatten().firstOrNull { !it.isMine }?.clubName ?: "بطل الكونفيدرالية"
        val sim = simulateKnockoutScore(true, ensured, ensured.myTeam.club, opp, random)
        val won = sim.winnerName == ensured.myTeam.club
        val prize = if (won) 4 else 1
        val trophies = if (won) listOf("$cupName (م${ensured.season})") + comps.trophies else comps.trophies
        val extra = if (sim.penaltiesSummary.isNotBlank()) " (${sim.penaltiesSummary})" else if (sim.wentToExtraTime) " (و.إ)" else ""
        val msg = if (won) "🏆 تتويج بـ $cupName أمام $opp (${sim.homeGoals}-${sim.awayGoals}$extra) +${prize}م"
        else "خسارة $cupName أمام $opp (${sim.homeGoals}-${sim.awayGoals}$extra) +${prize}م"
        return ensured.copy(
            money = ensured.money + prize,
            news = (listOf(msg) + ensured.news).take(15),
            competitions = comps.copy(
                continentalSuperCupPlayed = true,
                continentalSuperCupWinner = sim.winnerName,
                trophies = trophies,
            ),
        ) to msg
    }

    fun knockoutRulesFor(state: GameState): List<KnockoutRuleNote> {
        val comps = state.competitions
        val cupName = comps?.domesticCup?.name ?: "الكأس المحلي"
        val contName = comps?.continental?.tournamentName ?: "البطولة القارية"
        val spec = LeaguePyramidEngine.ruleForLeague(state.leagueSlug, comps?.leagueTier ?: 1)
        return listOf(
            KnockoutRuleNote(spec.nameAr, false, false, false, 5, "إيقاف مباراة عند 5 بطاقات صفراء أو بطاقة حمراء • ${spec.tieBreaker.label}"),
            KnockoutRuleNote(cupName, true, true, false, 3, "وقت إضافي ثم ركلات ترجيح عند التعادل • لا تُطبق قاعدة الهدف خارج الأرض"),
            KnockoutRuleNote(contName, true, true, false, 3, "وقت إضافي وترجيح في الأدوار الإقصائية • إلغاء أفضلية الهدف خارج الأرض وفق اللوائح الحديثة"),
        )
    }

    fun togglePlayerRegistration(state: GameState, competitionKey: String, playerId: String): Pair<GameState, String> {
        val comps = state.competitions ?: return state to "بيانات البطولات غير متاحة"
        val regs = ensureRegistrations(state).toMutableList()
        val idx = regs.indexOfFirst { it.competitionKey == competitionKey }
        if (idx < 0) return state to "المسابقة غير موجودة"
        val cur = regs[idx]
        if (cur.isLocked) return state to "انتهى موعد قيد القائمة لهذه المسابقة"

        val currentIds = cur.registeredPlayerIds.toMutableList()
        if (playerId in currentIds) {
            if (currentIds.size <= 16) return state to "يجب الإبقاء على 16 لاعباً مسجلاً على الأقل"
            currentIds.remove(playerId)
            regs[idx] = cur.copy(registeredPlayerIds = currentIds)
            return state.copy(competitions = comps.copy(registrations = regs)) to "تمت إزالة اللاعب من قائمة ${cur.competitionName}"
        }
        if (currentIds.size >= cur.maxPlayers) return state to "القائمة ممتلئة (${cur.maxPlayers}/${cur.maxPlayers})"
        val player = state.myTeam.players.firstOrNull { it.id == playerId } ?: return state to "اللاعب غير موجود"
        val localKey = LeaguePyramidEngine.localNationalityKeyword(LeaguePyramidEngine.countryCodeOf(state.leagueSlug))
        val isForeign = localKey.isNotBlank() && player.nationality.isNotBlank() && !player.nationality.contains(localKey, ignoreCase = true)
        if (isForeign) {
            val foreignNow = state.myTeam.players.count { p ->
                p.id in currentIds && p.nationality.isNotBlank() && !p.nationality.contains(localKey, ignoreCase = true)
            }
            if (foreignNow >= cur.maxForeign) return state to "وصلت للحد الأقصى من الأجانب (${cur.maxForeign}) في ${cur.competitionName}"
        }
        currentIds.add(playerId)
        regs[idx] = cur.copy(registeredPlayerIds = currentIds)
        return state.copy(competitions = comps.copy(registrations = regs)) to "تم تسجيل ${player.name} في ${cur.competitionName}"
    }

    /**
     * Generates a clash-free rich season calendar with Month + Day indexing (10 months x 28 days = 280),
     * including League, Domestic Cup, League Cup, Super Cup, Continental, National Breaks,
     * Pre-season camp & friendlies, Winter Break, and Transfer Windows.
     */
    fun buildRichCalendar(state: GameState): List<RichCalendarEvent> {
        val comps = state.competitions
        val postponedIds = comps?.postponedEventIds.orEmpty().toSet()
        val myHomeVenue = "ملعب ${state.myTeam.club}"
        val raw = mutableListOf<RichCalendarEvent>()
        val occupiedDays = mutableSetOf<Int>()

        fun freeDay(preferred: Int): Int {
            var d = preferred.coerceIn(1, 278)
            while (d in occupiedDays && d < 280) d += 2
            occupiedDays += d
            return d
        }
        fun toMonthDay(day: Int): Pair<Int, Int> {
            val m = ((day - 1) / 28).coerceIn(0, 9)
            val dom = ((day - 1) % 28) + 1
            return m to dom
        }
        fun addEvt(id: String, prefDay: Int, comp: String, title: String, venue: String, isHome: Boolean?, type: String, result: String = "", canPostpone: Boolean = false) {
            val baseDay = if (id in postponedIds) prefDay + 6 else prefDay
            val d = freeDay(baseDay)
            val (m, dom) = toMonthDay(d)
            raw += RichCalendarEvent(
                id = id,
                day = d,
                monthIndex = m,
                dayOfMonth = dom,
                competition = comp,
                title = title,
                venue = venue,
                isHome = isHome,
                type = type,
                resultText = result,
                canPostpone = canPostpone && result.isEmpty(),
                postponed = id in postponedIds,
            )
        }

        // Pre-season camp & Transfer Window openings
        addEvt("win_sum", 1, "سوق الانتقالات", "فتح نافذة الانتقالات الصيفية", "المقر الإداري", null, "WINDOW")
        addEvt("pre_camp", 3, "معسكر الإعداد", "معسكر الإعداد للموسم الجديد", "معسكر خارجي", null, "PRESEASON")
        addEvt("pre_fr1", 7, "ودية", "مباراة ودية تحضيرية 1", myHomeVenue, true, "FRIENDLY")
        addEvt("pre_fr2", 11, "ودية", "مباراة ودية تحضيرية 2", "ملعب محايد", false, "FRIENDLY")

        // User-scheduled friendlies
        comps?.scheduledFriendlies.orEmpty().forEachIndexed { i, day ->
            addEvt("usr_fr_$i", day, "ودية", "مباراة ودية مجدولة", myHomeVenue, true, "FRIENDLY", canPostpone = true)
        }

        // Super Cup
        if (comps != null) {
            val sc = comps.superCup
            addEvt(
                id = "super_cup",
                prefDay = 15,
                comp = sc.name,
                title = "${sc.name}: ضد ${sc.awayName}",
                venue = "استاد محايد",
                isHome = null,
                type = "SUPER",
                result = if (sc.played) "${sc.homeGoals}-${sc.awayGoals}" else "",
            )
        }

        // Winter break & window
        val winterDay = 136
        addEvt("winter_break", winterDay, "استراحة شتوية", "فترة التوقف الشتوي", "إجازة وتدريب خفيف", null, "WINTER_BREAK")
        addEvt("win_win", winterDay + 2, "سوق الانتقالات", "فتح نافذة الانتقالات الشتوية", "المقر الإداري", null, "WINDOW")

        // League rounds + Cups + Continental + International breaks
        val totalRounds = state.totalRounds.coerceAtMost(34)
        var cursor = 20
        for (r in 1..totalRounds) {
            if (cursor in (winterDay - 2)..(winterDay + 5)) cursor = winterDay + 8
            val isHome = r % 2 == 1
            val opp = GameEngine.rival(state.copy(round = (r - 1).coerceAtLeast(0))).club
            val done = r <= state.round
            addEvt(
                id = "lg_r$r",
                prefDay = cursor,
                comp = state.leagueName,
                title = "الجولة $r: أمام $opp",
                venue = if (isHome) myHomeVenue else "ملعب $opp",
                isHome = isHome,
                type = "LEAGUE",
                result = if (done) "لُعبت" else "",
                canPostpone = !done,
            )
            cursor += 6

            if (r % 5 == 0 && comps != null && comps.domesticCup.roundIndex < 4) {
                addEvt("cup_r$r", cursor - 2, comps.domesticCup.name, "دور إقصائي — ${comps.domesticCup.name}", myHomeVenue, true, "CUP", canPostpone = true)
            }
            if (r % 7 == 0 && comps != null && comps.leagueCup.enabled && comps.leagueCup.roundIndex < 4) {
                addEvt("lgcup_r$r", cursor - 1, comps.leagueCup.name, "دور إقصائي — ${comps.leagueCup.name}", "ملعب منافس", false, "LEAGUE_CUP", canPostpone = true)
            }
            if (r % 4 == 0 && comps != null && comps.continental.championName.isEmpty()) {
                addEvt("cont_r$r", cursor - 3, comps.continental.tournamentName, "${comps.continental.tournamentName} (${comps.continental.stage})", if (r % 8 == 0) "ملعب منافس" else myHomeVenue, r % 8 != 0, "CONTINENTAL")
            }
            if (r % 8 == 0 && comps != null) {
                addEvt("nat_r$r", cursor + 1, "توقف دولي", "فترة توقف دولي — ${comps.nationalTeam.nationName}", "دولي", null, "NATIONAL")
                cursor += 4
            }
        }
        return raw.sortedBy { it.day }
    }

    fun detectClashes(events: List<RichCalendarEvent>): Int =
        events.groupBy { it.day }.count { it.value.size > 1 }

    fun postponeCalendarEvent(state: GameState, eventId: String): Pair<GameState, String> {
        val comps = state.competitions ?: return state to "بيانات التقويم غير متاحة"
        if (eventId in comps.postponedEventIds) return state to "المباراة مؤجلة ومُعاد جدولتها بالفعل"
        val updated = state.copy(
            competitions = comps.copy(postponedEventIds = (comps.postponedEventIds + eventId).take(20))
        )
        return updated to "تم تأجيل المباراة وإعادة جدولتها تلقائياً بدون تعارض"
    }

    fun scheduleFriendlyMatch(state: GameState): Pair<GameState, String> {
        val comps = state.competitions ?: return state to "بيانات التقويم غير متاحة"
        val existing = comps.scheduledFriendlies
        val nextDay = (state.currentDay + 5).coerceAtMost(260)
        if (existing.size >= 5) return state to "الحد الأقصى 5 وديات إضافية في الموسم"
        val msg = "🤝 تم جدولة مباراة ودية إضافية يوم $nextDay لتجهيز اللاعبين"
        return state.copy(
            news = (listOf(msg) + state.news).take(15),
            inbox = (listOf(
                InboxMessage(
                    id = UUID.randomUUID().toString(),
                    sender = "المنسق الإداري",
                    title = "تأكيد مباراة ودية",
                    body = msg,
                    category = InboxCategory.MATCH,
                    day = state.currentDay,
                    season = state.season,
                )
            ) + state.inbox).take(45),
            competitions = comps.copy(scheduledFriendlies = existing + nextDay),
        ) to msg
    }
}
