package com.example.data.engine

import com.example.data.model.CompetitionsState
import com.example.data.model.ContinentalGroupRow
import com.example.data.model.ContinentalState
import com.example.data.model.CupFixture
import com.example.data.model.DomesticCupState
import com.example.data.model.GameState
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.NationalTeamState
import com.example.data.model.SuperCupState
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object CompetitionsEngine {

    private val ROUND_NAMES = listOf("دور الـ16", "ربع النهائي", "نصف النهائي", "النهائي")

    fun tierName(tier: Int): String = when (tier) {
        1 -> "الدرجة الممتازة"
        2 -> "الدرجة الأولى"
        3 -> "الدرجة الثانية"
        else -> "الدرجة الثالثة"
    }

    fun tierBasePrize(tier: Int): Int = when (tier) {
        1 -> 30
        2 -> 18
        3 -> 10
        else -> 6
    }

    fun tierGoalBonus(tier: Int): Int = when (tier) {
        1 -> 8
        2 -> 5
        3 -> 3
        else -> 2
    }

    private fun inferRegion(slug: String): String = when {
        slug in WorldCatalog.CLUB_LEAGUES["أوروبا"].orEmpty() || slug.startsWith("uefa.") ||
            slug.startsWith("eng") || slug.startsWith("esp") || slug.startsWith("ger") ||
            slug.startsWith("ita") || slug.startsWith("fra") || slug.startsWith("ned") ||
            slug.startsWith("por") -> "europe"
        slug in WorldCatalog.CLUB_LEAGUES["آسيا"].orEmpty() || slug.startsWith("afc.") ||
            slug.startsWith("ksa") -> "asia"
        slug in WorldCatalog.CLUB_LEAGUES["أمريكا الجنوبية"].orEmpty() || slug.startsWith("conmebol.") -> "sa"
        slug in WorldCatalog.CLUB_LEAGUES["أمريكا الشمالية"].orEmpty() || slug.startsWith("concacaf.") ||
            slug.startsWith("mex") || slug.startsWith("usa") -> "na"
        else -> "africa"
    }

    private fun continentalName(slug: String): String = when (inferRegion(slug)) {
        "europe" -> "دوري أبطال أوروبا"
        "asia" -> "دوري أبطال آسيا للنخبة"
        "sa" -> "كوبا ليبرتادوريس"
        "na" -> "كأس أبطال الكونكاكاف"
        else -> "دوري أبطال أفريقيا"
    }

    private fun domesticCupName(slug: String): String = when {
        slug.startsWith("egy") || slug.isBlank() -> "كأس مصر"
        slug.startsWith("mar") -> "كأس العرش المغربي"
        slug.startsWith("tun") -> "كأس تونس"
        slug.startsWith("alg") -> "كأس الجزائر"
        slug.startsWith("rsa") -> "كأس جنوب أفريقيا"
        slug.startsWith("eng") -> "كأس الاتحاد الإنجليزي"
        slug.startsWith("esp") -> "كأس ملك إسبانيا"
        slug.startsWith("ita") -> "كأس إيطاليا"
        slug.startsWith("ger") -> "كأس ألمانيا"
        slug.startsWith("fra") -> "كأس فرنسا"
        slug.startsWith("ksa") -> "كأس خادم الحرمين"
        slug.startsWith("ned") -> "كأس هولندا"
        slug.startsWith("mex") -> "كأس المكسيك"
        else -> "الكأس المحلي"
    }

    private fun inferredNation(slug: String): Pair<String, Int> = when {
        slug.startsWith("egy") || slug.isBlank() -> "مصر" to 33
        slug.startsWith("mar") -> "المغرب" to 12
        slug.startsWith("tun") -> "تونس" to 41
        slug.startsWith("alg") -> "الجزائر" to 38
        slug.startsWith("rsa") -> "جنوب أفريقيا" to 56
        slug.startsWith("nga") -> "نيجيريا" to 36
        slug.startsWith("sen") -> "السنغال" to 17
        slug.startsWith("civ") -> "كوت ديفوار" to 40
        slug.startsWith("gha") -> "غانا" to 64
        slug.startsWith("cmr") -> "الكاميرون" to 49
        slug.startsWith("eng") -> "إنجلترا" to 4
        slug.startsWith("esp") -> "إسبانيا" to 3
        slug.startsWith("fra") -> "فرنسا" to 2
        slug.startsWith("ger") -> "ألمانيا" to 11
        slug.startsWith("ita") -> "إيطاليا" to 9
        slug.startsWith("ned") -> "هولندا" to 7
        slug.startsWith("ksa") -> "السعودية" to 53
        slug.startsWith("mex") -> "المكسيك" to 19
        else -> "المنتخب الوطني" to 45
    }

    private fun continentalPartners(slug: String): List<String> = when (inferRegion(slug)) {
        "europe" -> listOf("ريال مدريد", "بايرن ميونخ", "باريس سان جيرمان", "إنتر ميلان", "مانشستر سيتي", "برشلونة", "أرسنال", "ليفربول", "يوفنتوس", "دورتموند", "بنفيكا", "بورتو")
        "asia" -> listOf("الهلال السعودي", "النصر السعودي", "السد القطري", "العين الإماراتي", "أوراوا ريدز", "أولسان هيونداي", "الأهلي السعودي", "الدحيل", "شباب الأهلي", "يوكوهاما")
        "sa" -> listOf("بالميراس", "فلامنغو", "ريفر بليت", "بوكا جونيورز", "فلومينينسي", "بنيارول", "ناسيونال", "ساو باولو", "كولو كولو", "ليغا دي كيتو")
        "na" -> listOf("كلوب أمريكا", "مونتيري", "تيغريس أونال", "كروز أزول", "تولوكا", "باتشوكا", "إنتر ميامي", "لوس أنجلوس إف سي", "كولومبوس كرو", "سياتل ساوندرز")
        else -> listOf("الأهلي", "الترجي التونسي", "ماميلودي صنداونز", "الوداد المغربي", "الرجاء المغربي", "تي بي مازيمبي", "نهضة بركان", "اتحاد العاصمة", "سيمبا التنزاني", "يانغ أفريكانز", "الهلال السوداني", "بيترو أتلتيكو", "الزمالك", "بيراميدز", "شباب بلوزداد")
    }

    private fun inferInitialTier(slug: String): Int = when {
        slug.endsWith(".4") -> 4
        slug.endsWith(".3") -> 3
        slug.endsWith(".2") -> 2
        else -> 1
    }

    fun ensureInitial(state: GameState, random: Random = Random.Default): GameState {
        if (state.competitions != null) return state
        return state.copy(competitions = buildFreshSeasonCompetitions(state, existingTier = inferInitialTier(state.leagueSlug), trophies = emptyList(), random = random))
    }

    fun buildFreshSeasonCompetitions(
        state: GameState,
        existingTier: Int,
        trophies: List<String>,
        lastTierEvent: String = "",
        playoffPending: Boolean = false,
        playoffOpponent: String = "",
        random: Random = Random.Default,
    ): CompetitionsState {
        val myClub = state.myTeam.club
        val allNames = state.teams.map { it.club }.shuffled(random).toMutableList()
        // Ensure myClub is included in cup draw
        if (myClub !in allNames) allNames.add(0, myClub)
        while (allNames.size < 16) allNames.add("فريق منافس ${allNames.size + 1}")
        val cupClubs = (listOf(myClub) + allNames.filter { it != myClub }.take(15)).shuffled(random)
        val round0Fixtures = (0 until 16 step 2).map { idx ->
            val h = cupClubs[idx]
            val a = cupClubs[idx + 1]
            CupFixture(
                id = "cup_r0_$idx",
                homeName = h,
                awayName = a,
                roundName = ROUND_NAMES[0],
                isMyMatch = h == myClub || a == myClub,
            )
        }

        val superOpp = state.teams.filter { it.club != myClub }
            .maxByOrNull { GameEngine.strength(it, state) }?.club ?: "البطل السابق"

        // Continental tournament with authentic continent-specific format & qualification note
        val prevSeason = state.season - 1
        val prevPos = state.history.lastOrNull()?.position ?: 1
        val wonPrevCup = trophies.any { it.contains("كأس") && it.contains("م$prevSeason") }
        val (qualTierRaw, qualLabel) = if (state.season <= 1) {
            1 to "تأهل مبدئي (موسم افتتاحي)"
        } else {
            CalendarAndDrawsEngine.resolveQualificationFromFinish(
                state.leagueSlug, if (prevPos > 0) prevPos else 1, wonPrevCup, existingTier
            )
        }
        val qualTier = if (qualTierRaw in 1..3) qualTierRaw else 1
        val continentalState = ContinentalFormatEngine.buildContinentalState(
            state = state,
            qualificationTier = qualTier,
            qualificationNote = qualLabel,
            random = random,
        )

        val (nationName, fifaRank) = inferredNation(state.leagueSlug)
        val calledUp = state.myTeam.players.sortedByDescending { it.rating }.take(4).map { it.name }

        return CompetitionsState(
            domesticCup = DomesticCupState(
                name = domesticCupName(state.leagueSlug),
                roundIndex = 0,
                fixtures = round0Fixtures,
            ),
            superCup = SuperCupState(
                name = "كأس السوبر",
                homeName = myClub,
                awayName = superOpp,
            ),
            continental = continentalState,
            nationalTeam = NationalTeamState(
                nationName = nationName,
                fifaRank = fifaRank,
                stage = "التصفيات القارية",
                calledUpNames = calledUp,
            ),
            leagueTier = existingTier.coerceIn(1, 4),
            lastTierEvent = lastTierEvent,
            playoffPending = playoffPending,
            playoffOpponent = playoffOpponent,
            trophies = trophies,
            leagueCup = CalendarAndDrawsEngine.buildLeagueCup(state, random),
            continentalFormat = continentalState.tournamentName,
            clubWorldCup = CalendarAndDrawsEngine.buildClubWorldCup(state),
        )
    }

    private fun simScore(isMyHome: Boolean, isMyAway: Boolean, state: GameState, random: Random): Pair<Int, Int> {
        val myBoost = ((GameEngine.strength(state.myTeam, state) - 65.0) * 0.04).coerceIn(-0.4, 0.7)
        val hBase = 1.45 + if (isMyHome) myBoost else 0.0
        val aBase = 1.15 + if (isMyAway) myBoost else 0.0
        return GameEngine.simulateGoals(hBase.coerceAtLeast(0.5), random) to
            GameEngine.simulateGoals(aBase.coerceAtLeast(0.4), random)
    }

    fun playSuperCup(state: GameState, random: Random = Random.Default): Pair<GameState, String> {
        val ensured = ensureInitial(state, random)
        val comps = ensured.competitions!!
        val sup = comps.superCup
        if (sup.played) return ensured to "مباراة السوبر اتلعبت بالفعل هذا الموسم"

        val (hg, ag) = simScore(isMyHome = true, isMyAway = false, state = ensured, random = random)
        val winner = when {
            hg > ag -> sup.homeName
            ag > hg -> sup.awayName
            else -> if (random.nextDouble() < 0.56) sup.homeName else sup.awayName
        }
        val won = winner == ensured.myTeam.club
        val econProfile = EconomyEngine.profileForLeague(ensured.leagueSlug, comps.leagueTier)
        val winPrize = (4f * econProfile.revenueScale.coerceIn(0.6f, 2.5f)).toInt().coerceAtLeast(2)
        val partPrize = (1f * econProfile.revenueScale.coerceIn(0.6f, 2.0f)).toInt().coerceAtLeast(1)
        val superPrize = if (won) winPrize else partPrize
        val newMoney = ensured.money + superPrize
        val newTrophies = if (won) listOf("كأس السوبر (م${ensured.season})") + comps.trophies else comps.trophies
        val note = if (won) "🏆 تتويج بكأس السوبر! فزت على ${sup.awayName} ($hg-$ag) +${superPrize}م" else "خسارة السوبر أمام ${sup.awayName} ($hg-$ag) +${superPrize}م مشاركة"
        val inboxMsg = InboxMessage(
            id = UUID.randomUUID().toString(),
            sender = "الاتحاد الكروي",
            title = if (won) "ألف مبروك التتويج بكأس السوبر!" else "نتيجة كأس السوبر",
            body = "$note.",
            category = InboxCategory.MATCH,
            day = ensured.currentDay,
            season = ensured.season,
            isRead = false,
            isUrgent = won,
        )
        val updated = ensured.copy(
            money = newMoney,
            morale = (ensured.morale + if (won) 10 else -4).coerceIn(0, 100),
            trust = (ensured.trust + if (won) 8 else -3).coerceIn(0, 100),
            news = (listOf(note) + ensured.news).take(15),
            inbox = (listOf(inboxMsg) + ensured.inbox).take(40),
            competitions = comps.copy(
                superCup = sup.copy(homeGoals = hg, awayGoals = ag, played = true, winnerName = winner),
                trophies = newTrophies,
            ),
        )
        return updated to note
    }

    fun playDomesticCupRound(state: GameState, random: Random = Random.Default): Pair<GameState, String> {
        val ensured = ensureInitial(state, random)
        val comps = ensured.competitions!!
        val cup = comps.domesticCup
        if (cup.roundIndex >= 4) return ensured to "انتهت بطولة ${cup.name} هذا الموسم!"

        val myClub = ensured.myTeam.club
        val roundName = ROUND_NAMES[cup.roundIndex]
        val currentUnplayed = cup.fixtures.filter { it.roundName == roundName && !it.played }
        if (currentUnplayed.isEmpty()) return ensured to "انتهت جولات ${cup.name}"

        val playedNow = currentUnplayed.map { fx ->
            val (hg, ag) = simScore(fx.homeName == myClub, fx.awayName == myClub, ensured, random)
            val winner = when {
                hg > ag -> fx.homeName
                ag > hg -> fx.awayName
                else -> if (fx.homeName == myClub && random.nextDouble() < 0.56) fx.homeName else if (fx.awayName == myClub && random.nextDouble() < 0.56) fx.awayName else if (random.nextBoolean()) fx.homeName else fx.awayName
            }
            fx.copy(homeGoals = hg, awayGoals = ag, played = true, winnerName = winner)
        }

        val otherHistory = cup.fixtures.filterNot { it.roundName == roundName }
        val myFx = playedNow.firstOrNull { it.isMyMatch }
        val myWon = myFx?.winnerName == myClub
        val myLost = myFx != null && !myWon
        var moneyDelta = 0
        var trustDelta = 0
        var moraleDelta = 0
        var trophies = comps.trophies
        var champion = cup.championName
        val nextFixtures = (otherHistory + playedNow).toMutableList()
        var nextRoundIdx = cup.roundIndex + 1

        val message: String
        if (cup.roundIndex < 3) {
            val winners = playedNow.map { it.winnerName }
            val nextName = ROUND_NAMES[nextRoundIdx]
            for (i in 0 until winners.size step 2) {
                if (i + 1 < winners.size) {
                    val h = winners[i]
                    val a = winners[i + 1]
                    nextFixtures.add(
                        CupFixture(
                            id = "cup_r${nextRoundIdx}_$i",
                            homeName = h,
                            awayName = a,
                            roundName = nextName,
                            isMyMatch = h == myClub || a == myClub,
                        )
                    )
                }
            }
            val econScale = EconomyEngine.profileForLeague(ensured.leagueSlug, comps.leagueTier).revenueScale.coerceIn(0.55f, 2.5f)
            if (myWon && myFx != null) {
                moneyDelta = ((nextRoundIdx + 1) * econScale).toInt().coerceAtLeast(1)
                moraleDelta = 5
                trustDelta = 3
                message = "🏆 تأهلت إلى $nextName في ${cup.name}! (${myFx.homeName} ${myFx.homeGoals}-${myFx.awayGoals} ${myFx.awayName}) +${moneyDelta}م"
            } else if (myLost && myFx != null) {
                moraleDelta = -5
                trustDelta = -4
                message = "خرجت من $roundName في ${cup.name} أمام ${if (myFx.homeName == myClub) myFx.awayName else myFx.homeName}"
            } else {
                message = "انتهى $roundName من ${cup.name}"
            }
        } else {
            val econScale = EconomyEngine.profileForLeague(ensured.leagueSlug, comps.leagueTier).revenueScale.coerceIn(0.55f, 2.5f)
            val finalFx = playedNow.first()
            champion = finalFx.winnerName
            if (champion == myClub) {
                moneyDelta = (6f * econScale).toInt().coerceAtLeast(3)
                moraleDelta = 12
                trustDelta = 12
                trophies = listOf("${cup.name} (م${ensured.season})") + trophies
                message = "🏆🏆 بطل ${cup.name}! فزت في النهائي (${finalFx.homeGoals}-${finalFx.awayGoals}) +${moneyDelta}م!"
            } else {
                if (myLost) {
                    moneyDelta = (2f * econScale).toInt().coerceAtLeast(1)
                    message = "وصيف ${cup.name} — خسرنا النهائي أمام $champion (+${moneyDelta}م)"
                } else {
                    message = "انتهى نهائي ${cup.name}: $champion هو البطل!"
                }
            }
        }

        val updated = ensured.copy(
            money = ensured.money + moneyDelta,
            morale = (ensured.morale + moraleDelta).coerceIn(0, 100),
            trust = (ensured.trust + trustDelta).coerceIn(0, 100),
            news = (listOf(message) + ensured.news).take(15),
            competitions = comps.copy(
                domesticCup = cup.copy(
                    roundIndex = nextRoundIdx,
                    fixtures = nextFixtures,
                    championName = champion,
                    eliminated = cup.eliminated || myLost,
                ),
                trophies = trophies,
            ),
        )
        return updated to message
    }

    fun playContinentalRound(state: GameState, random: Random = Random.Default): Pair<GameState, String> {
        return ContinentalFormatEngine.advanceRound(state, random)
    }

    internal fun playContinentalGroupRoundInternal(state: GameState, random: Random = Random.Default): Pair<GameState, String> {
        val ensured = ensureInitial(state, random)
        val comps = ensured.competitions!!
        val cont = comps.continental
        if (cont.championName.isNotEmpty()) return ensured to "انتهت بطولة ${cont.tournamentName} هذا الموسم!"

        val myClub = ensured.myTeam.club
        if (cont.stage == "دور المجموعات") {
            val md = cont.matchday + 1
            var myMsg = "الجولة القارية $md انتهت"
            val updatedGroups = cont.groups.map { group ->
                val rows = group.toMutableList()
                val pairIndices = when (md % 3) {
                    1 -> listOf(0 to 1, 2 to 3)
                    2 -> listOf(0 to 2, 1 to 3)
                    else -> listOf(0 to 3, 1 to 2)
                }
                for ((i, j) in pairIndices) {
                    if (i < rows.size && j < rows.size) {
                        val h = rows[i]
                        val a = rows[j]
                        val (hg, ag) = simScore(h.isMine, a.isMine, ensured, random)
                        rows[i] = updateRow(h, hg, ag)
                        rows[j] = updateRow(a, ag, hg)
                        if (h.isMine || a.isMine) {
                            myMsg = "🌍 ${cont.tournamentName} ج$md: ${h.clubName} $hg-$ag ${a.clubName}"
                        }
                    }
                }
                rows.sortedWith(compareByDescending<ContinentalGroupRow> { it.points }.thenByDescending { it.gd }.thenByDescending { it.gf })
            }

            return if (md >= 6) {
                val qualifiers = updatedGroups.map { listOf(it[0].clubName, it[1].clubName) }
                val isR16 = updatedGroups.size >= 8
                val nextStage = if (isR16) "دور الـ16" else "ربع النهائي"
                val knockoutFixtures = buildList {
                    for (g in 0 until updatedGroups.size step 2) {
                        if (g + 1 < updatedGroups.size) {
                            add(CupFixture("co_ko_${g}_a", qualifiers[g][0], qualifiers[g + 1][1], roundName = nextStage, isMyMatch = qualifiers[g][0] == myClub || qualifiers[g + 1][1] == myClub, legInfo = "ذهاب وإياب (دون هدف خارج الأرض)"))
                            add(CupFixture("co_ko_${g}_b", qualifiers[g + 1][0], qualifiers[g][1], roundName = nextStage, isMyMatch = qualifiers[g + 1][0] == myClub || qualifiers[g][1] == myClub, legInfo = "ذهاب وإياب (دون هدف خارج الأرض)"))
                        }
                    }
                }
                val myQualified = qualifiers.flatten().contains(myClub)
                val cScale = EconomyEngine.profileForLeague(ensured.leagueSlug, comps.leagueTier).revenueScale.coerceIn(0.6f, 2.5f)
                val qPrize = ((if (myQualified) 3f else 1f) * cScale).toInt().coerceAtLeast(1)
                val msg = if (myQualified) "🎉 تأهلت إلى $nextStage من ${cont.tournamentName}! (+${qPrize}م)" else "انتهى دور المجموعات — لم يتأهل ${myClub}"
                ensured.copy(
                    money = ensured.money + qPrize,
                    news = (listOf(msg) + ensured.news).take(15),
                    competitions = comps.copy(
                        continental = cont.copy(
                            stage = nextStage,
                            matchday = 6,
                            groups = updatedGroups,
                            knockouts = knockoutFixtures,
                            eliminated = !myQualified,
                        )
                    ),
                ) to msg
            } else {
                val cScale = EconomyEngine.profileForLeague(ensured.leagueSlug, comps.leagueTier).revenueScale.coerceIn(0.6f, 2.5f)
                val mdPrize = (1f * cScale).toInt().coerceAtLeast(1)
                ensured.copy(
                    money = ensured.money + mdPrize,
                    news = (listOf(myMsg) + ensured.news).take(15),
                    competitions = comps.copy(
                        continental = cont.copy(matchday = md, groups = updatedGroups)
                    ),
                ) to "$myMsg (+${mdPrize}م)"
            }
        }

        // Knockouts: QF -> SF -> Final
        val roundName = cont.stage
        val pending = cont.knockouts.filter { it.roundName == roundName && !it.played }
        if (pending.isEmpty()) return ensured to "انتهت الأدوار الإقصائية"
        val played = pending.map { fx ->
            val (hg, ag) = simScore(fx.homeName == myClub, fx.awayName == myClub, ensured, random)
            val winner = when {
                hg > ag -> fx.homeName
                ag > hg -> fx.awayName
                else -> if (fx.isMyMatch && random.nextDouble() < 0.56) myClub else if (random.nextBoolean()) fx.homeName else fx.awayName
            }
            fx.copy(homeGoals = hg, awayGoals = ag, played = true, winnerName = winner)
        }
        val kept = cont.knockouts.filterNot { it.roundName == roundName } + played
        val myFx = played.firstOrNull { it.isMyMatch }
        val myWon = myFx?.winnerName == myClub
        val myLost = myFx != null && !myWon
        val nextList = kept.toMutableList()
        val cScale = EconomyEngine.profileForLeague(ensured.leagueSlug, comps.leagueTier).revenueScale.coerceIn(0.6f, 2.5f)

        return when (roundName) {
            "ربع النهائي" -> {
                val w = played.map { it.winnerName }
                val qfPrize = if (myWon) (4f * cScale).toInt().coerceAtLeast(2) else 0
                nextList.add(CupFixture("co_sf_0", w[0], w[2], roundName = "نصف النهائي", isMyMatch = w[0] == myClub || w[2] == myClub))
                nextList.add(CupFixture("co_sf_1", w[1], w[3], roundName = "نصف النهائي", isMyMatch = w[1] == myClub || w[3] == myClub))
                val msg = if (myWon) "🌍 تأهلت لنصف نهائي ${cont.tournamentName}! (+${qfPrize}م)" else "انتهى ربع نهائي ${cont.tournamentName}"
                ensured.copy(
                    money = ensured.money + qfPrize,
                    news = (listOf(msg) + ensured.news).take(15),
                    competitions = comps.copy(continental = cont.copy(stage = "نصف النهائي", knockouts = nextList, eliminated = cont.eliminated || myLost)),
                ) to msg
            }
            "نصف النهائي" -> {
                val w = played.map { it.winnerName }
                val sfPrize = if (myWon) (5f * cScale).toInt().coerceAtLeast(3) else 0
                nextList.add(CupFixture("co_f_0", w[0], w[1], roundName = "النهائي", isMyMatch = w[0] == myClub || w[1] == myClub))
                val msg = if (myWon) "🔥🔥 مبروك التأهل لنهائي ${cont.tournamentName}! (+${sfPrize}م)" else "انتهى نصف نهائي ${cont.tournamentName}"
                ensured.copy(
                    money = ensured.money + sfPrize,
                    news = (listOf(msg) + ensured.news).take(15),
                    competitions = comps.copy(continental = cont.copy(stage = "النهائي", knockouts = nextList, eliminated = cont.eliminated || myLost)),
                ) to msg
            }
            else -> {
                val finalFx = played.first()
                val champ = finalFx.winnerName
                val isMyChamp = champ == myClub
                val finalPrize = if (isMyChamp) (12f * cScale).toInt().coerceAtLeast(6) else if (myLost) (4f * cScale).toInt().coerceAtLeast(2) else 0
                val trophies = if (isMyChamp) listOf("${cont.tournamentName} (م${ensured.season})") + comps.trophies else comps.trophies
                val msg = if (isMyChamp) "👑👑 بطل ${cont.tournamentName}!! مكافأة +${finalPrize} مليون!" else "بطل ${cont.tournamentName} هذا الموسم: $champ"
                ensured.copy(
                    money = ensured.money + finalPrize,
                    morale = (ensured.morale + if (isMyChamp) 15 else 0).coerceIn(0, 100),
                    trust = (ensured.trust + if (isMyChamp) 15 else 0).coerceIn(0, 100),
                    news = (listOf(msg) + ensured.news).take(15),
                    competitions = comps.copy(
                        continental = cont.copy(stage = "البطل: $champ", knockouts = nextList, championName = champ, eliminated = cont.eliminated || myLost),
                        trophies = trophies,
                    ),
                ) to msg
            }
        }
    }

    private fun updateRow(row: ContinentalGroupRow, gf: Int, ga: Int): ContinentalGroupRow {
        val w = if (gf > ga) 1 else 0
        val d = if (gf == ga) 1 else 0
        val l = if (gf < ga) 1 else 0
        return row.copy(
            played = row.played + 1,
            wins = row.wins + w,
            draws = row.draws + d,
            losses = row.losses + l,
            gf = row.gf + gf,
            ga = row.ga + ga,
            points = row.points + (w * 3 + d),
        )
    }

    fun playNationalMatch(state: GameState, random: Random = Random.Default): Pair<GameState, String> {
        val ensured = ensureInitial(state, random)
        val comps = ensured.competitions!!
        val nat = comps.nationalTeam
        val rivals = listOf("نيجيريا", "السنغال", "الجزائر", "المغرب", "غانا", "تونس", "الكاميرون", "إسبانيا", "فرنسا", "إيطاليا")
            .filter { it != nat.nationName }
        val opp = rivals.random(random)
        val (hg, ag) = GameEngine.simulateGoals(1.55, random) to GameEngine.simulateGoals(1.05, random)
        val pts = if (hg > ag) 3 else if (hg == ag) 1 else 0
        val resWord = if (hg > ag) "فوز" else if (hg == ag) "تعادل" else "خسارة"
        val resLine = "$resWord $hg-$ag أمام $opp"
        val newRank = (nat.fifaRank + if (hg > ag) -1 else if (hg < ag) 1 else 0).coerceIn(1, 100)
        val calledUp = ensured.myTeam.players.sortedByDescending { it.rating }.take(4).map { it.name }

        // Called-up players get a small form & morale boost
        val boostedPlayers = ensured.myTeam.players.map { p ->
            if (p.name in calledUp) p.copy(form = (p.form + if (hg > ag) 0.3f else 0.1f).coerceAtMost(9.5f)) else p
        }
        val updatedTeams = ensured.teams.toMutableList().apply {
            this[ensured.myClubIndex] = ensured.myTeam.copy(players = boostedPlayers)
        }
        val msg = "🌍 ${nat.nationName}: $resLine (تصنيف فيفا #$newRank)"
        return ensured.copy(
            teams = updatedTeams,
            news = (listOf(msg) + ensured.news).take(15),
            competitions = comps.copy(
                nationalTeam = nat.copy(
                    fifaRank = newRank,
                    points = nat.points + pts,
                    played = nat.played + 1,
                    calledUpNames = calledUp,
                    recentResults = (listOf(resLine) + nat.recentResults).take(8),
                )
            ),
        ) to msg
    }

    fun playPromotionPlayoff(state: GameState, random: Random = Random.Default): Pair<GameState, String> {
        val ensured = LeaguePyramidEngine.ensurePyramid(ensureInitial(state, random), random)
        val comps = ensured.competitions!!
        if (!comps.playoffPending) return ensured to "مفيش ملحق صعود متاح حالياً"

        val oldTier = comps.leagueTier
        val oldSlug = ensured.leagueSlug
        val oldLeagueName = ensured.leagueName
        val cc = LeaguePyramidEngine.countryCodeOf(oldSlug)
        val isRelegationPlayoff = comps.lastTierEvent.contains("بقاء")

        val (hg, ag) = simScore(isMyHome = true, isMyAway = false, state = ensured, random = random)
        val won = hg > ag || (hg == ag && random.nextDouble() < 0.58)
        val bracketNote = "${ensured.myTeam.club} $hg - $ag ${comps.playoffOpponent}"

        return if (isRelegationPlayoff) {
            if (won) {
                val msg = "✅ فزت في ملحق البقاء ($bracketNote) — استمرار في ${LeaguePyramidEngine.ruleForLeague(oldSlug, oldTier).nameAr}"
                ensured.copy(
                    trust = min(100, ensured.trust + 8),
                    morale = min(100, ensured.morale + 8),
                    news = (listOf(msg) + ensured.news).take(15),
                    competitions = comps.copy(
                        playoffPending = false,
                        playoffOpponent = "",
                        lastTierEvent = "النجاة من الهبوط عبر الملحق",
                        lastPlayoffBracket = (listOf(bracketNote) + comps.lastPlayoffBracket).take(6),
                    ),
                ) to msg
            } else {
                val maxTier = LeaguePyramidEngine.maxTierForCountry(cc)
                val newTier = (oldTier + 1).coerceAtMost(maxTier)
                val newSlug = LeaguePyramidEngine.slugForTier(cc, newTier) ?: oldSlug
                val newName = LeaguePyramidEngine.ruleForLeague(newSlug, newTier).nameAr
                val msg = "⬇️ خسرت ملحق البقاء ($bracketNote) — هبوط إلى $newName"
                val base = ensured.copy(
                    leagueSlug = newSlug,
                    leagueName = newName,
                    morale = max(20, ensured.morale - 10),
                    news = (listOf(msg) + ensured.news).take(15),
                    competitions = comps.copy(
                        leagueTier = newTier,
                        playoffPending = false,
                        playoffOpponent = "",
                        lastTierEvent = "هبوط عبر الملحق إلى $newName",
                        lastPlayoffBracket = (listOf(bracketNote) + comps.lastPlayoffBracket).take(6),
                    ),
                )
                val shocked = EconomyEngine.applyRelegationEconomyShock(base)
                LeaguePyramidEngine.applyRelegationWishes(shocked, oldTier, newTier, oldLeagueName, newName) to msg
            }
        } else if (won) {
            val newTier = (oldTier - 1).coerceAtLeast(1)
            val newSlug = LeaguePyramidEngine.slugForTier(cc, newTier) ?: oldSlug
            val newName = LeaguePyramidEngine.ruleForLeague(newSlug, newTier).nameAr
            val bonus = when (newTier) { 1 -> 6; 2 -> 4; else -> 2 }
            val msg = "🚀 فزت في ملحق الصعود ($bracketNote)! صعدت إلى $newName (+${bonus}م)"
            val base = ensured.copy(
                leagueSlug = newSlug,
                leagueName = newName,
                money = ensured.money + bonus,
                trust = min(100, ensured.trust + 10),
                morale = min(100, ensured.morale + 10),
                news = (listOf(msg) + ensured.news).take(15),
                competitions = comps.copy(
                    leagueTier = newTier,
                    playoffPending = false,
                    playoffOpponent = "",
                    lastTierEvent = "صعود عبر الملحق إلى $newName",
                    lastPlayoffBracket = (listOf(bracketNote) + comps.lastPlayoffBracket).take(6),
                ),
            )
            LeaguePyramidEngine.applyPromotionImpact(base, oldTier, newTier, oldLeagueName, newName) to msg
        } else {
            val msg = "خسرت ملحق الصعود ($bracketNote) — استمرار في ${LeaguePyramidEngine.ruleForLeague(oldSlug, oldTier).nameAr}"
            ensured.copy(
                morale = max(20, ensured.morale - 6),
                news = (listOf(msg) + ensured.news).take(15),
                competitions = comps.copy(
                    playoffPending = false,
                    playoffOpponent = "",
                    lastTierEvent = "خسارة ملحق الصعود",
                    lastPlayoffBracket = (listOf(bracketNote) + comps.lastPlayoffBracket).take(6),
                ),
            ) to msg
        }
    }

    data class SeasonTransitionResult(
        val nextCompetitions: CompetitionsState,
        val tierBonusMoney: Int,
        val tierNewsLine: String,
        val updatedTrophies: List<String>,
        val nextLeagueSlug: String = "",
        val nextLeagueName: String = "",
        val promotedDirectly: Boolean = false,
        val relegatedDirectly: Boolean = false,
    )

    fun transitionSeason(
        state: GameState,
        myPos: Int,
        teamCount: Int,
        random: Random = Random.Default,
    ): SeasonTransitionResult {
        val current = LeaguePyramidEngine.ensurePyramid(ensureInitial(state, random), random).competitions!!
        val trophies = current.trophies.toMutableList()
        if (myPos == 1) {
            trophies.add(0, "بطل ${LeaguePyramidEngine.ruleForLeague(state.leagueSlug, current.leagueTier).nameAr} (م${state.season})")
        }
        val outcome = LeaguePyramidEngine.evaluateMyOutcome(state.copy(competitions = current), myPos, teamCount, random)
        val nextName = LeaguePyramidEngine.ruleForLeague(outcome.nextSlug, outcome.nextTier).nameAr

        val wonCup = current.domesticCup.championName == state.myTeam.club
        val (nextContTier, qualLabel) = CalendarAndDrawsEngine.resolveQualificationFromFinish(
            slug = outcome.nextSlug,
            prevPosition = myPos,
            wonDomesticCup = wonCup,
            leagueTier = outcome.nextTier,
        )
        val (contName, contFmt) = CalendarAndDrawsEngine.continentalCompetitionName(outcome.nextSlug, nextContTier.coerceAtLeast(1))

        val fresh = buildFreshSeasonCompetitions(
            state = state.copy(season = state.season + 1, leagueSlug = outcome.nextSlug, leagueName = nextName),
            existingTier = outcome.nextTier,
            trophies = trophies,
            lastTierEvent = outcome.eventLine,
            playoffPending = outcome.playoffPending,
            playoffOpponent = outcome.playoffOpponent,
            random = random,
        ).let { base ->
            base.copy(
                pyramidVersion = current.pyramidVersion,
                pyramidCountryCode = current.pyramidCountryCode,
                pyramidDivisions = current.pyramidDivisions,
                lastPromotionSummary = current.lastPromotionSummary,
                lastPlayoffBracket = current.lastPlayoffBracket,
                continentalTier = nextContTier.coerceAtLeast(1),
                continentalFormat = contFmt,
                continental = base.continental.copy(tournamentName = contName),
                qualifiedNextContinental = qualLabel,
                continentalSuperCupPlayed = false,
                continentalSuperCupWinner = "",
                postponedEventIds = emptyList(),
                scheduledFriendlies = emptyList(),
            )
        }
        return SeasonTransitionResult(
            nextCompetitions = fresh,
            tierBonusMoney = outcome.tierBonusMoney,
            tierNewsLine = outcome.eventLine,
            updatedTrophies = trophies,
            nextLeagueSlug = outcome.nextSlug,
            nextLeagueName = nextName,
            promotedDirectly = outcome.promotedDirectly,
            relegatedDirectly = outcome.relegatedDirectly,
        )
    }
}
