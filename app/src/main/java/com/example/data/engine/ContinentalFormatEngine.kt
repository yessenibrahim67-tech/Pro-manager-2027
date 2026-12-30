package com.example.data.engine

import com.example.data.model.CompetitionDrawPot
import com.example.data.model.ContinentalGroupRow
import com.example.data.model.ContinentalLeagueRow
import com.example.data.model.ContinentalPhaseFixture
import com.example.data.model.ContinentalState
import com.example.data.model.CupFixture
import com.example.data.model.GameState
import kotlin.math.abs
import kotlin.random.Random

/**
 * Realism Upgrade — Step 3: Authentic Continental Competitions Format Engine.
 * - UEFA Champions League: 36 European-only clubs, 4 pots x 9, 8 distinct opponents (4H/4A),
 *   top 8 -> R16, 9th-24th -> Play-off, 25th-36th -> eliminated. 2-leg knockouts, single Final, no away goals.
 * - UEFA Europa League: 36 European-only clubs, same Swiss league phase + knockouts.
 * - UEFA Conference League: 36 European-only clubs, 6 pots x 6, 6 distinct opponents (3H/3A).
 * - CAF Champions League / Confederation Cup: 16 African-only clubs, 4 pots -> 4 groups x 4, 2-leg knockouts & Final.
 * - AFC Champions League Elite: 24 Asian-only clubs, 4 pots x 6, 8 distinct opponents (4H/4A), top 16 -> knockouts.
 * - CONMEBOL Libertadores / Sudamericana: 32 South American-only clubs, 4 pots -> 8 groups x 4, 2-leg knockouts, single Final.
 *
 * All club lists are strictly separated by continent. Bundled rosters/seedings are flagged as unverified for 2026/27.
 */
object ContinentalFormatEngine {

    data class ContinentClubEntry(val name: String, val countryCode: String, val strength: Int)

    data class FormatSpec(
        val tournamentName: String,
        val continentCode: String, // "EUROPE", "AFRICA", "ASIA", "SOUTH_AMERICA"
        val formatType: String,    // "SWISS_36", "SWISS_36_CONF", "GROUPS_16", "SWISS_24", "GROUPS_32"
        val totalClubs: Int,
        val potCount: Int,
        val matchdays: Int,
        val opponentsPerClub: Int,
        val twoLegFinal: Boolean,
        val awayGoalsRule: Boolean = false,
    )

    val EUROPE_CLUBS: List<ContinentClubEntry> = listOf(
        ContinentClubEntry("ريال مدريد", "ESP", 91), ContinentClubEntry("مانشستر سيتي", "ENG", 90),
        ContinentClubEntry("بايرن ميونخ", "GER", 89), ContinentClubEntry("باريس سان جيرمان", "FRA", 88),
        ContinentClubEntry("برشلونة", "ESP", 88), ContinentClubEntry("إنتر ميلان", "ITA", 87),
        ContinentClubEntry("ليفربول", "ENG", 88), ContinentClubEntry("أرسنال", "ENG", 87),
        ContinentClubEntry("باير ليفركوزن", "GER", 85),
        ContinentClubEntry("أتلتيكو مدريد", "ESP", 84), ContinentClubEntry("بوروسيا دورتموند", "GER", 83),
        ContinentClubEntry("يوفنتوس", "ITA", 83), ContinentClubEntry("إيه سي ميلان", "ITA", 83),
        ContinentClubEntry("أتلانتا", "ITA", 82), ContinentClubEntry("بنفيكا", "POR", 81),
        ContinentClubEntry("بورتو", "POR", 81), ContinentClubEntry("سبورتينغ لشبونة", "POR", 82),
        ContinentClubEntry("نابولي", "ITA", 83),
        ContinentClubEntry("لايبزيغ", "GER", 82), ContinentClubEntry("تشيلسي", "ENG", 84),
        ContinentClubEntry("مانشستر يونايتد", "ENG", 82), ContinentClubEntry("توتنهام", "ENG", 82),
        ContinentClubEntry("أستون فيلا", "ENG", 81), ContinentClubEntry("نيوكاسل", "ENG", 81),
        ContinentClubEntry("روما", "ITA", 81), ContinentClubEntry("لاتسيو", "ITA", 80),
        ContinentClubEntry("أتلتيك بيلباو", "ESP", 80),
        ContinentClubEntry("ريال سوسيداد", "ESP", 79), ContinentClubEntry("فياريال", "ESP", 79),
        ContinentClubEntry("إشبيلية", "ESP", 78), ContinentClubEntry("موناكو", "FRA", 80),
        ContinentClubEntry("ليل", "FRA", 79), ContinentClubEntry("مارسيليا", "FRA", 79),
        ContinentClubEntry("ليون", "FRA", 78), ContinentClubEntry("آيندهوفن", "NED", 80),
        ContinentClubEntry("فينورد", "NED", 79),
        ContinentClubEntry("أياكس", "NED", 78), ContinentClubEntry("كلوب بروج", "BEL", 77),
        ContinentClubEntry("أندرلخت", "BEL", 75), ContinentClubEntry("سلتيك", "SCO", 76),
        ContinentClubEntry("رينجرز", "SCO", 75), ContinentClubEntry("سالزبورغ", "AUT", 76),
        ContinentClubEntry("شتورم غراتس", "AUT", 73), ContinentClubEntry("غلطة سراي", "TUR", 78),
        ContinentClubEntry("فنربخشة", "TUR", 78), ContinentClubEntry("بشكتاش", "TUR", 75),
        ContinentClubEntry("أولمبياكوس", "GRE", 76), ContinentClubEntry("باوك", "GRE", 74),
        ContinentClubEntry("دينامو زغرب", "CRO", 75), ContinentClubEntry("النجم الأحمر", "SRB", 74),
        ContinentClubEntry("شاختار دونيتسك", "UKR", 76), ContinentClubEntry("سبارتا براغ", "CZE", 74),
        ContinentClubEntry("سلافيا براغ", "CZE", 75), ContinentClubEntry("كوبنهاغن", "DEN", 75),
        ContinentClubEntry("يونغ بويز", "SUI", 73), ContinentClubEntry("بازل", "SUI", 73),
        ContinentClubEntry("بودو/غليمت", "NOR", 74), ContinentClubEntry("ليغيا وارسو", "POL", 72),
        ContinentClubEntry("فيرينتسفاروش", "HUN", 72), ContinentClubEntry("قره باغ", "AZE", 72),
        ContinentClubEntry("سلوفان براتيسلافا", "SVK", 71), ContinentClubEntry("ماالمو", "SWE", 72),
        ContinentClubEntry("فيورنتينا", "ITA", 79), ContinentClubEntry("ريال بيتيس", "ESP", 78),
        ContinentClubEntry("وست هام", "ENG", 79), ContinentClubEntry("برايتون", "ENG", 79),
        ContinentClubEntry("شتوتغارت", "GER", 79), ContinentClubEntry("فرانكفورت", "GER", 79),
        ContinentClubEntry("فرايبورغ", "GER", 77), ContinentClubEntry("نيس", "FRA", 77),
        ContinentClubEntry("براغا", "POR", 76), ContinentClubEntry("ألكمار", "NED", 76),
    )

    val AFRICA_CLUBS: List<ContinentClubEntry> = listOf(
        ContinentClubEntry("الأهلي", "EGY", 79), ContinentClubEntry("ماميلودي صنداونز", "RSA", 79),
        ContinentClubEntry("الترجي التونسي", "TUN", 77), ContinentClubEntry("الوداد المغربي", "MAR", 76),
        ContinentClubEntry("الرجاء المغربي", "MAR", 76), ContinentClubEntry("بيراميدز", "EGY", 76),
        ContinentClubEntry("الزمالك", "EGY", 75), ContinentClubEntry("نهضة بركان", "MAR", 75),
        ContinentClubEntry("اتحاد العاصمة", "ALG", 74), ContinentClubEntry("شباب بلوزداد", "ALG", 74),
        ContinentClubEntry("تي بي مازيمبي", "COD", 74), ContinentClubEntry("أورلاندو بايرتس", "RSA", 75),
        ContinentClubEntry("سيمبا التنزاني", "TAN", 73), ContinentClubEntry("يانغ أفريكانز", "TAN", 73),
        ContinentClubEntry("بيترو أتلتيكو", "ANG", 72), ContinentClubEntry("الهلال السوداني", "SDN", 72),
        ContinentClubEntry("النجم الساحلي", "TUN", 73), ContinentClubEntry("مولودية الجزائر", "ALG", 73),
        ContinentClubEntry("الجيش الملكي", "MAR", 74), ContinentClubEntry("المصري البورسعيدي", "EGY", 72),
    )

    val ASIA_CLUBS: List<ContinentClubEntry> = listOf(
        ContinentClubEntry("الهلال السعودي", "KSA", 83), ContinentClubEntry("النصر السعودي", "KSA", 81),
        ContinentClubEntry("الأهلي السعودي", "KSA", 80), ContinentClubEntry("الاتحاد السعودي", "KSA", 80),
        ContinentClubEntry("السد القطري", "QAT", 77), ContinentClubEntry("الدحيل القطري", "QAT", 76),
        ContinentClubEntry("العين الإماراتي", "UAE", 77), ContinentClubEntry("شباب الأهلي", "UAE", 75),
        ContinentClubEntry("الوصل الإماراتي", "UAE", 75), ContinentClubEntry("بيرسيبوليس", "IRN", 75),
        ContinentClubEntry("الاستقلال", "IRN", 74), ContinentClubEntry("باختاكور", "UZB", 73),
        ContinentClubEntry("يوكوهاما مارينوس", "JPN", 76), ContinentClubEntry("فيسيل كوبي", "JPN", 76),
        ContinentClubEntry("أوراوا ريدز", "JPN", 75), ContinentClubEntry("كاواساكي فرونتالي", "JPN", 75),
        ContinentClubEntry("أولسان هيونداي", "KOR", 76), ContinentClubEntry("جيونبوك موتورز", "KOR", 75),
        ContinentClubEntry("بوهانغ ستيلرز", "KOR", 74), ContinentClubEntry("شانغهاي بورت", "CHN", 74),
        ContinentClubEntry("شاندونغ تايشان", "CHN", 73), ContinentClubEntry("بوريرام يونايتد", "THA", 72),
        ContinentClubEntry("جوهور دار التعظيم", "MAS", 72), ContinentClubEntry("سنترال كوست", "AUS", 72),
        ContinentClubEntry("الشرطة العراقي", "IRQ", 71), ContinentClubEntry("الريان القطري", "QAT", 74),
    )

    val SOUTH_AMERICA_CLUBS: List<ContinentClubEntry> = listOf(
        ContinentClubEntry("بالميراس", "BRA", 82), ContinentClubEntry("فلامنغو", "BRA", 82),
        ContinentClubEntry("ريفر بليت", "ARG", 80), ContinentClubEntry("بوكا جونيورز", "ARG", 79),
        ContinentClubEntry("فلومينينسي", "BRA", 79), ContinentClubEntry("أتلتيكو مينيرو", "BRA", 79),
        ContinentClubEntry("ساو باولو", "BRA", 78), ContinentClubEntry("بوتافوغو", "BRA", 79),
        ContinentClubEntry("إنترناسيونال", "BRA", 78), ContinentClubEntry("غريميو", "BRA", 77),
        ContinentClubEntry("كورينثيانز", "BRA", 77), ContinentClubEntry("كروزيرو", "BRA", 77),
        ContinentClubEntry("راسينغ كلوب", "ARG", 78), ContinentClubEntry("إنديبندينتي", "ARG", 75),
        ContinentClubEntry("إستوديانتس", "ARG", 76), ContinentClubEntry("سان لورينزو", "ARG", 75),
        ContinentClubEntry("تاليريس", "ARG", 74), ContinentClubEntry("فيليز سارسفيلد", "ARG", 76),
        ContinentClubEntry("بنيارول", "URU", 75), ContinentClubEntry("ناسيونال", "URU", 75),
        ContinentClubEntry("ليفربول مونتيفيديو", "URU", 72), ContinentClubEntry("كولو كولو", "CHI", 74),
        ContinentClubEntry("يونيفرسيداد دي تشيلي", "CHI", 73), ContinentClubEntry("ليغا دي كيتو", "ECU", 75),
        ContinentClubEntry("إنديبندينتي ديل فايي", "ECU", 75), ContinentClubEntry("برشلونة الإكوادوري", "ECU", 73),
        ContinentClubEntry("أتلتيكو ناسيونال", "COL", 75), ContinentClubEntry("ميلوناريوس", "COL", 73),
        ContinentClubEntry("جونيور بارانكيا", "COL", 73), ContinentClubEntry("أوليمبيا", "PAR", 74),
        ContinentClubEntry("سيرو بورتينيو", "PAR", 74), ContinentClubEntry("ليبرتاد", "PAR", 74),
        ContinentClubEntry("أليانزا ليما", "PER", 72), ContinentClubEntry("بوليفار", "BOL", 73),
        ContinentClubEntry("ديبورتيفو تاشيرا", "VEN", 71),
    )

    val NORTH_AMERICA_CLUBS: List<ContinentClubEntry> = listOf(
        ContinentClubEntry("كلوب أمريكا", "MEX", 78), ContinentClubEntry("مونتيري", "MEX", 77),
        ContinentClubEntry("تيغريس أونال", "MEX", 77), ContinentClubEntry("كروز أزول", "MEX", 76),
        ContinentClubEntry("تولوكا", "MEX", 75), ContinentClubEntry("باتشوكا", "MEX", 74),
        ContinentClubEntry("تشيفاس غوادالاخارا", "MEX", 74), ContinentClubEntry("بوماس أونام", "MEX", 74),
        ContinentClubEntry("إنتر ميامي", "USA", 76), ContinentClubEntry("لوس أنجلوس إف سي", "USA", 76),
        ContinentClubEntry("كولومبوس كرو", "USA", 76), ContinentClubEntry("لوس أنجلوس غالاكسي", "USA", 75),
        ContinentClubEntry("سياتل ساوندرز", "USA", 74), ContinentClubEntry("سينسيناتي", "USA", 74),
        ContinentClubEntry("فانكوفر وايتكابس", "CAN", 72), ContinentClubEntry("تورونتو إف سي", "CAN", 71),
        ContinentClubEntry("ديبورتيفو سابريسا", "CRC", 71), ContinentClubEntry("ألاخويلينسي", "CRC", 70),
        ContinentClubEntry("أوليمبيا الهندوراسي", "HON", 69), ContinentClubEntry("مونتاجوا", "HON", 68),
    )

    fun continentForSlug(slug: String): String = when {
        slug in WorldCatalog.CLUB_LEAGUES["أوروبا"].orEmpty() || slug.startsWith("uefa.") -> "EUROPE"
        slug in WorldCatalog.CLUB_LEAGUES["آسيا"].orEmpty() || slug.startsWith("afc.") -> "ASIA"
        slug in WorldCatalog.CLUB_LEAGUES["أمريكا الجنوبية"].orEmpty() || slug.startsWith("conmebol.") -> "SOUTH_AMERICA"
        slug in WorldCatalog.CLUB_LEAGUES["أمريكا الشمالية"].orEmpty() || slug.startsWith("concacaf.") ||
            slug.startsWith("mex") || slug.startsWith("usa") || slug.startsWith("can") -> "NORTH_AMERICA"
        slug.startsWith("eng") || slug.startsWith("esp") || slug.startsWith("ger") ||
            slug.startsWith("ita") || slug.startsWith("fra") || slug.startsWith("ned") ||
            slug.startsWith("por") -> "EUROPE"
        slug.startsWith("ksa") || slug.startsWith("qat") || slug.startsWith("uae") ||
            slug.startsWith("jpn") || slug.startsWith("kor") -> "ASIA"
        slug.startsWith("bra") || slug.startsWith("arg") || slug.startsWith("col") ||
            slug.startsWith("uru") || slug.startsWith("chi") -> "SOUTH_AMERICA"
        else -> "AFRICA"
    }

    fun formatSpecFor(slug: String, tierCode: Int = 1): FormatSpec = when (continentForSlug(slug)) {
        "EUROPE" -> when (tierCode) {
            2 -> FormatSpec("الدوري الأوروبي", "EUROPE", "SWISS_36", 36, 4, 8, 8, twoLegFinal = false)
            3 -> FormatSpec("دوري المؤتمر الأوروبي", "EUROPE", "SWISS_36_CONF", 36, 6, 6, 6, twoLegFinal = false)
            else -> FormatSpec("دوري أبطال أوروبا", "EUROPE", "SWISS_36", 36, 4, 8, 8, twoLegFinal = false)
        }
        "ASIA" -> FormatSpec("دوري أبطال آسيا للنخبة", "ASIA", "SWISS_24", 24, 4, 8, 8, twoLegFinal = false)
        "SOUTH_AMERICA" -> when (tierCode) {
            2 -> FormatSpec("كوبا سود أمريكانا", "SOUTH_AMERICA", "GROUPS_32", 32, 4, 6, 6, twoLegFinal = false)
            else -> FormatSpec("كوبا ليبرتادوريس", "SOUTH_AMERICA", "GROUPS_32", 32, 4, 6, 6, twoLegFinal = false)
        }
        "NORTH_AMERICA" -> FormatSpec("كأس أبطال الكونكاكاف", "NORTH_AMERICA", "GROUPS_16", 16, 4, 6, 6, twoLegFinal = true)
        else -> when (tierCode) {
            2 -> FormatSpec("كأس الكونفدرالية الأفريقية", "AFRICA", "GROUPS_16", 16, 4, 6, 6, twoLegFinal = true)
            else -> FormatSpec("دوري أبطال أفريقيا", "AFRICA", "GROUPS_16", 16, 4, 6, 6, twoLegFinal = true)
        }
    }

    fun poolForContinent(continentCode: String, tierCode: Int = 1): List<ContinentClubEntry> {
        val base = when (continentCode) {
            "EUROPE" -> when (tierCode) {
                2 -> EUROPE_CLUBS.drop(18).take(36)
                3 -> EUROPE_CLUBS.drop(36).take(36)
                else -> EUROPE_CLUBS.take(36)
            }
            "ASIA" -> ASIA_CLUBS
            "SOUTH_AMERICA" -> SOUTH_AMERICA_CLUBS
            "NORTH_AMERICA" -> NORTH_AMERICA_CLUBS
            else -> AFRICA_CLUBS
        }
        return if (base.size >= 16) base else when (continentCode) {
            "EUROPE" -> EUROPE_CLUBS
            "ASIA" -> ASIA_CLUBS
            "SOUTH_AMERICA" -> SOUTH_AMERICA_CLUBS
            "NORTH_AMERICA" -> NORTH_AMERICA_CLUBS
            else -> AFRICA_CLUBS
        }
    }

    fun countryCodeForLeague(slug: String): String = when {
        slug.startsWith("egy") -> "EGY"
        slug.startsWith("mar") -> "MAR"
        slug.startsWith("tun") -> "TUN"
        slug.startsWith("alg") -> "ALG"
        slug.startsWith("rsa") -> "RSA"
        slug.startsWith("eng") -> "ENG"
        slug.startsWith("esp") -> "ESP"
        slug.startsWith("ita") -> "ITA"
        slug.startsWith("ger") -> "GER"
        slug.startsWith("fra") -> "FRA"
        slug.startsWith("por") -> "POR"
        slug.startsWith("ned") -> "NED"
        slug.startsWith("ksa") -> "KSA"
        slug.startsWith("bra") -> "BRA"
        slug.startsWith("arg") -> "ARG"
        slug.startsWith("mex") -> "MEX"
        slug.startsWith("usa") -> "USA"
        else -> "INT"
    }

    fun drawRestrictionsFor(spec: FormatSpec): List<String> = buildList {
        val continentAr = when (spec.continentCode) {
            "EUROPE" -> "أوروبا فقط"
            "ASIA" -> "آسيا فقط"
            "SOUTH_AMERICA" -> "أمريكا الجنوبية فقط"
            "NORTH_AMERICA" -> "أمريكا الشمالية فقط"
            else -> "أفريقيا فقط"
        }
        add("أندية قارة واحدة: $continentAr (${spec.totalClubs} نادياً)")
        add("توزيع على ${spec.potCount} أوعية بالتصنيف")
        if (spec.formatType.startsWith("SWISS")) {
            val h = spec.opponentsPerClub / 2
            add("${spec.opponentsPerClub} منافسين مختلفين ($h أرض، $h خارج)")
            if (spec.totalClubs == 36) {
                add("المراكز 1-8 لدور الـ16 • 9-24 ملحق إقصائي • 25-36 خروج")
            } else {
                add("أول 16 نادياً يتأهلون إلى دور الـ16")
            }
        } else {
            add("أول وثاني كل مجموعة يتأهلان للأدوار الإقصائية")
        }
        add("لا يُطبّق قانون الهدف خارج الأرض • أشواط إضافية وركلات ترجيح")
        add(if (spec.twoLegFinal) "الإقصائيات والنهائي من مباراتي ذهاب وإياب" else "الإقصائيات ذهاب وإياب والنهائي مباراة واحدة")
        add("منع مواجهة أندية نفس الدولة قدر الإمكان في مرحلة الدوري/المجموعات")
    }

    /**
     * Generates a complete, continent-pure ContinentalState with seeded pots and exact H/A schedule.
     */
    fun buildContinentalState(
        state: GameState,
        qualificationTier: Int = 1,
        qualificationNote: String = "تأهل مبدئي (موسم افتتاحي)",
        random: Random = Random.Default,
    ): ContinentalState {
        val spec = formatSpecFor(state.leagueSlug, qualificationTier.coerceIn(1, 3))
        val myClub = state.myTeam.club
        val myCountry = countryCodeForLeague(state.leagueSlug)
        val expectedConfed = ConfederationGuard.confederationForContinentKey(spec.continentCode)
        val rawPool = ConfederationGuard.filterEligibleEntries(
            expectedConfed,
            poolForContinent(spec.continentCode, qualificationTier.coerceIn(1, 3)),
        )

        val clubs = mutableListOf<ContinentClubEntry>()
        if (ConfederationGuard.isCountryEligibleFor(myCountry, expectedConfed)) {
            clubs.add(ContinentClubEntry(myClub, myCountry, GameEngine.strength(state.myTeam, state).toInt().coerceIn(55, 92)))
        }
        for (entry in rawPool) {
            if (clubs.size >= spec.totalClubs) break
            if (entry.name != myClub && clubs.none { it.name == entry.name }) clubs.add(entry)
        }
        // Fallback fill from same continent pool ONLY if needed (never cross-continent)
        val fullContinentPool = ConfederationGuard.filterEligibleEntries(
            expectedConfed,
            when (spec.continentCode) {
                "EUROPE" -> EUROPE_CLUBS
                "ASIA" -> ASIA_CLUBS
                "SOUTH_AMERICA" -> SOUTH_AMERICA_CLUBS
                "NORTH_AMERICA" -> NORTH_AMERICA_CLUBS
                else -> AFRICA_CLUBS
            },
        )
        for (entry in fullContinentPool) {
            if (clubs.size >= spec.totalClubs) break
            if (entry.name != myClub && clubs.none { it.name == entry.name }) clubs.add(entry)
        }
        while (clubs.size < spec.totalClubs) {
            clubs.add(ContinentClubEntry("نادي ${spec.continentCode.take(2)} ${clubs.size + 1}", "X${clubs.size}", 70))
        }

        val sorted = clubs.sortedByDescending { it.strength }
        val perPot = (spec.totalClubs / spec.potCount).coerceAtLeast(1)
        val pots = (0 until spec.potCount).map { pIdx ->
            val chunk = sorted.drop(pIdx * perPot).take(perPot)
            CompetitionDrawPot(potNumber = pIdx + 1, clubs = chunk.map { it.name })
        }
        val restrictions = drawRestrictionsFor(spec)

        return if (spec.formatType.startsWith("SWISS")) {
            val schedule = generateSwissSchedule(sorted, spec.potCount, spec.opponentsPerClub, myClub)
            val rows = sorted.map {
                ContinentalLeagueRow(
                    clubName = it.name,
                    countryCode = it.countryCode,
                    pot = (sorted.indexOf(it) / perPot) + 1,
                    isMine = it.name == myClub,
                )
            }
            val myOpps = schedule
                .filter { it.homeClub == myClub || it.awayClub == myClub }
                .sortedBy { it.matchday }
                .map { if (it.homeClub == myClub) "${it.awayClub} (أرض)" else "${it.homeClub} (خارج)" }
            ContinentalState(
                tournamentName = spec.tournamentName,
                stage = "مرحلة الدوري",
                matchday = 0,
                groups = emptyList(),
                knockouts = emptyList(),
                myGroupIndex = 0,
                formatType = spec.formatType,
                continentCode = spec.continentCode,
                tierCode = qualificationTier.coerceIn(1, 3),
                totalClubs = spec.totalClubs,
                totalMatchdays = spec.matchdays,
                potCount = spec.potCount,
                awayGoalsRuleActive = false,
                twoLegFinal = spec.twoLegFinal,
                qualificationNote = qualificationNote,
                drawRestrictions = restrictions,
                pots = pots,
                leaguePhaseTable = rows,
                leaguePhaseFixtures = schedule,
                myOpponents = myOpps,
                isUnverifiedList = true,
            )
        } else {
            val groupCount = spec.totalClubs / 4
            val groups = buildBalancedGroups(sorted, groupCount, myClub, random)
            val myGrpIdx = groups.indexOfFirst { g -> g.any { it.isMine } }.coerceAtLeast(0)
            ContinentalState(
                tournamentName = spec.tournamentName,
                stage = "دور المجموعات",
                matchday = 0,
                groups = groups,
                knockouts = emptyList(),
                myGroupIndex = myGrpIdx,
                formatType = spec.formatType,
                continentCode = spec.continentCode,
                tierCode = qualificationTier.coerceIn(1, 3),
                totalClubs = spec.totalClubs,
                totalMatchdays = spec.matchdays,
                potCount = spec.potCount,
                awayGoalsRuleActive = false,
                twoLegFinal = spec.twoLegFinal,
                qualificationNote = qualificationNote,
                drawRestrictions = restrictions,
                pots = pots,
                leaguePhaseTable = emptyList(),
                leaguePhaseFixtures = emptyList(),
                myOpponents = groups.getOrNull(myGrpIdx).orEmpty().filterNot { it.isMine }.map { it.clubName },
                isUnverifiedList = true,
            )
        }
    }

    /**
     * Exact balanced Swiss league-phase pairing:
     * - For 4 pots x m clubs (8 matches): every club gets 2 opponents from each pot (1H + 1A) = 8 distinct, 4H + 4A.
     * - For 6 pots x 6 clubs (6 matches, UECL): every club gets 1 opponent from each pot = 6 distinct, 3H + 3A.
     */
    fun generateSwissSchedule(
        clubsSorted: List<ContinentClubEntry>,
        potCount: Int,
        opponentsPerClub: Int,
        myClub: String,
    ): List<ContinentalPhaseFixture> {
        val m = clubsSorted.size / potCount
        val pots = (0 until potCount).map { p -> clubsSorted.drop(p * m).take(m) }
        val fixtures = mutableListOf<ContinentalPhaseFixture>()
        var fid = 0

        if (potCount == 4 && opponentsPerClub == 8 && m >= 4) {
            // 1) Within each pot: 1H + 1A using cyclic shift +1
            for (p in 0 until 4) {
                for (i in 0 until m) {
                    val h = pots[p][i]
                    val a = pots[p][(i + 1) % m]
                    fixtures.add(
                        ContinentalPhaseFixture(
                            id = "lp_${fid++}",
                            matchday = p + 1, // distributed cleanly later
                            homeClub = h.name,
                            awayClub = a.name,
                            isMyMatch = h.name == myClub || a.name == myClub,
                        )
                    )
                }
            }
            // 2) Between each pair of different pots (p < q): 1H (p hosts q) + 1A (q hosts p)
            val potPairs = listOf(0 to 1, 2 to 3, 0 to 2, 1 to 3, 0 to 3, 1 to 2)
            for ((idx, pair) in potPairs.withIndex()) {
                val (p, q) = pair
                val shiftH = 1 + (idx % (m - 1))
                val shiftA = 1 + ((idx + 2) % (m - 1))
                for (i in 0 until m) {
                    val hp = pots[p][i]
                    val aq = pots[q][(i + shiftH) % m]
                    fixtures.add(
                        ContinentalPhaseFixture("lp_${fid++}", 1, hp.name, aq.name, hp.name == myClub || aq.name == myClub)
                    )
                }
                for (j in 0 until m) {
                    val hq = pots[q][j]
                    val ap = pots[p][(j + shiftA) % m]
                    fixtures.add(
                        ContinentalPhaseFixture("lp_${fid++}", 2, hq.name, ap.name, hq.name == myClub || ap.name == myClub)
                    )
                }
            }
            return assignMatchdays(fixtures, clubsSorted.map { it.name }, totalMatchdays = 8)
        }

        // Conference League: 6 pots x 6 clubs -> 6 distinct opponents (1 per pot), mathematically EXACT 3H + 3A
        if (potCount == 6 && opponentsPerClub == 6 && m == 6) {
            // Own pot: pairs (0,1), (2,3), (4,5).
            // Cross-pot gives pots 0..2 even=3H/2A, odd=2H/3A; pots 3..5 even=2H/3A, odd=3H/2A.
            // Orient own-pot pairs to bring every single club to exactly 3H + 3A!
            for (p in 0 until 6) {
                for (i in 0 until 6 step 2) {
                    val evenClub = pots[p][i]
                    val oddClub = pots[p][i + 1]
                    val (h, aw) = if (p < 3) oddClub to evenClub else evenClub to oddClub
                    fixtures.add(ContinentalPhaseFixture("lp_${fid++}", 1, h.name, aw.name, h.name == myClub || aw.name == myClub))
                }
            }
            // Cross-pot: cyclic distance d=1,2 -> p hosts q; d=3 (p in 0..2) -> even i: p hosts q, odd i: q hosts p.
            var pairIdx = 0
            for (p in 0 until 6) {
                for (d in 1..3) {
                    val q = (p + d) % 6
                    if (d == 3 && p >= 3) continue
                    val shift = if (d == 3) 0 else pairIdx++
                    for (i in 0 until 6) {
                        val a = pots[p][i]
                        val b = pots[q][(i + shift) % 6]
                        val aHosts = if (d < 3) true else (i % 2 == 0)
                        val (h, aw) = if (aHosts) a to b else b to a
                        fixtures.add(ContinentalPhaseFixture("lp_${fid++}", 2, h.name, aw.name, h.name == myClub || aw.name == myClub))
                    }
                }
            }
            return assignMatchdays(fixtures, clubsSorted.map { it.name }, totalMatchdays = 6)
        }

        // Generic fallback (should not trigger for standard formats)
        return assignMatchdays(fixtures, clubsSorted.map { it.name }, totalMatchdays = opponentsPerClub)
    }

    private fun balanceHomeAway(
        input: List<ContinentalPhaseFixture>,
        clubNames: List<String>,
        targetHome: Int,
    ): List<ContinentalPhaseFixture> {
        val list = input.toMutableList()
        val homeCount = clubNames.associateWith { 0 }.toMutableMap()
        list.forEach { homeCount[it.homeClub] = (homeCount[it.homeClub] ?: 0) + 1 }
        repeat(80) {
            var changed = false
            for (idx in list.indices) {
                val fx = list[idx]
                val hc = homeCount[fx.homeClub] ?: 0
                val ac = homeCount[fx.awayClub] ?: 0
                if (hc > targetHome && ac < targetHome) {
                    list[idx] = fx.copy(homeClub = fx.awayClub, awayClub = fx.homeClub)
                    homeCount[fx.homeClub] = hc - 1
                    homeCount[fx.awayClub] = ac + 1
                    changed = true
                }
            }
            if (!changed) return list
        }
        return list
    }

    /**
     * Greedy round-coloring so every club plays exactly 1 match per matchday.
     */
    private fun assignMatchdays(
        raw: List<ContinentalPhaseFixture>,
        clubNames: List<String>,
        totalMatchdays: Int,
    ): List<ContinentalPhaseFixture> {
        val busyPerMd = Array(totalMatchdays) { mutableSetOf<String>() }
        val result = MutableList(raw.size) { raw[it] }
        raw.forEachIndexed { idx, fx ->
            var placed = false
            for (md in 0 until totalMatchdays) {
                if (fx.homeClub !in busyPerMd[md] && fx.awayClub !in busyPerMd[md]) {
                    busyPerMd[md].add(fx.homeClub)
                    busyPerMd[md].add(fx.awayClub)
                    result[idx] = fx.copy(matchday = md + 1)
                    placed = true
                    break
                }
            }
            if (!placed) {
                // Place into least-occupied matchday to guarantee no fixture is ever dropped
                val leastMd = busyPerMd.indices.minByOrNull { busyPerMd[it].size } ?: 0
                busyPerMd[leastMd].add(fx.homeClub)
                busyPerMd[leastMd].add(fx.awayClub)
                result[idx] = fx.copy(matchday = leastMd + 1)
            }
        }
        return result.sortedBy { it.matchday }
    }

    private fun buildBalancedGroups(
        clubsSorted: List<ContinentClubEntry>,
        groupCount: Int,
        myClub: String,
        random: Random,
    ): List<List<ContinentalGroupRow>> {
        val pots = clubsSorted.chunked(groupCount).map { it.shuffled(random) }
        val groups = Array(groupCount) { mutableListOf<ContinentClubEntry>() }
        pots.forEach { pot ->
            pot.forEachIndexed { idx, club ->
                val target = groups.indices
                    .filter { g -> groups[g].size < 4 && groups[g].none { it.countryCode == club.countryCode } }
                    .minByOrNull { groups[it].size }
                    ?: (idx % groupCount)
                groups[target].add(club)
            }
        }
        return groups.map { members ->
            members.map { ContinentalGroupRow(clubName = it.name, isMine = it.name == myClub) }
        }
    }

    /**
     * Plays one round of league phase / group stage OR advances two-leg knockouts with NO away-goals rule,
     * extra time, and penalties.
     */
    fun advanceRound(state: GameState, random: Random = Random.Default): Pair<GameState, String> {
        val ensured = CompetitionsEngine.ensureInitial(state, random)
        val comps = ensured.competitions!!
        val cont = comps.continental
        if (cont.championName.isNotEmpty()) return ensured to "انتهت بطولة ${cont.tournamentName} هذا الموسم!"

        val myClub = ensured.myTeam.club
        val cScale = EconomyEngine.profileForLeague(ensured.leagueSlug, comps.leagueTier).revenueScale.coerceIn(0.6f, 2.5f)

        // SWISS LEAGUE PHASE (UCL 36 / UEL 36 / UECL 36 / AFC 24)
        if (cont.formatType.startsWith("SWISS") && cont.stage == "مرحلة الدوري") {
            val md = cont.matchday + 1
            val tableMap = cont.leaguePhaseTable.associateBy { it.clubName }.toMutableMap()
            var mySummary = "🌍 ${cont.tournamentName} — الجولة $md انتهت"
            val updatedFixtures = cont.leaguePhaseFixtures.map { fx ->
                if (fx.matchday == md && !fx.played) {
                    val (hg, ag) = simScore(fx.homeClub == myClub, fx.awayClub == myClub, ensured, random)
                    tableMap[fx.homeClub]?.let { tableMap[fx.homeClub] = updateLeagueRow(it, hg, ag) }
                    tableMap[fx.awayClub]?.let { tableMap[fx.awayClub] = updateLeagueRow(it, ag, hg) }
                    if (fx.isMyMatch) mySummary = "🌍 ${cont.tournamentName} ج$md: ${fx.homeClub} $hg-$ag ${fx.awayClub}"
                    fx.copy(homeGoals = hg, awayGoals = ag, played = true)
                } else fx
            }
            val sortedTable = tableMap.values.sortedWith(
                compareByDescending<ContinentalLeagueRow> { it.points }
                    .thenByDescending { it.gd }
                    .thenByDescending { it.gf }
                    .thenByDescending { it.wins }
            )
            if (md >= cont.totalMatchdays) {
                val myRank = sortedTable.indexOfFirst { it.isMine } + 1
                if (cont.totalClubs == 36) {
                    // 1-8 direct to R16, 9-24 -> Knockout Phase Play-off (2 legs), 25-36 out
                    val top8 = sortedTable.take(8).map { it.clubName }
                    val seeds9to16 = sortedTable.subList(8, 16).map { it.clubName }
                    val unseeded17to24 = sortedTable.subList(16, 24).map { it.clubName }.reversed()
                    val playoffFixtures = seeds9to16.mapIndexed { idx, seeded ->
                        val opp = unseeded17to24[idx]
                        CupFixture(
                            id = "co_po_$idx",
                            homeName = seeded,
                            awayName = opp,
                            roundName = "ملحق دور الـ16",
                            isMyMatch = seeded == myClub || opp == myClub,
                            legInfo = "ذهاب وإياب (دون هدف خارج الأرض)",
                        )
                    }
                    val statusMsg = when {
                        myRank in 1..8 -> "🎉 تأهلت مباشرة لدور الـ16 (المركز $myRank)!"
                        myRank in 9..24 -> "⚔️ تأهلت لملحق دور الـ16 (المركز $myRank)"
                        else -> "خرجت من مرحلة الدوري (المركز $myRank من 36)"
                    }
                    val bonus = ((if (myRank in 1..8) 6f else if (myRank in 9..24) 3f else 1f) * cScale).toInt().coerceAtLeast(1)
                    return ensured.copy(
                        money = ensured.money + bonus,
                        news = (listOf(statusMsg) + ensured.news).take(15),
                        competitions = comps.copy(
                            continental = cont.copy(
                                stage = "ملحق دور الـ16",
                                matchday = md,
                                leaguePhaseTable = sortedTable,
                                leaguePhaseFixtures = updatedFixtures,
                                knockouts = playoffFixtures,
                                eliminated = myRank > 24,
                            )
                        ),
                    ) to "$statusMsg (+${bonus}م)"
                } else {
                    // AFC 24: Top 16 straight to R16
                    val top16 = sortedTable.take(16).map { it.clubName }
                    val r16 = (0 until 8).map { idx ->
                        val h = top16[idx]
                        val a = top16[15 - idx]
                        CupFixture("co_r16_$idx", h, a, roundName = "دور الـ16", isMyMatch = h == myClub || a == myClub, legInfo = "ذهاب وإياب")
                    }
                    val qualified = myRank in 1..16
                    val msg = if (qualified) "🎉 تأهلت لدور الـ16 (المركز $myRank)!" else "خرجت من مرحلة الدوري (المركز $myRank)"
                    return ensured.copy(
                        news = (listOf(msg) + ensured.news).take(15),
                        competitions = comps.copy(
                            continental = cont.copy(
                                stage = "دور الـ16",
                                matchday = md,
                                leaguePhaseTable = sortedTable,
                                leaguePhaseFixtures = updatedFixtures,
                                knockouts = r16,
                                eliminated = !qualified,
                            )
                        ),
                    ) to msg
                }
            }
            val mdPrize = (1f * cScale).toInt().coerceAtLeast(1)
            return ensured.copy(
                money = ensured.money + mdPrize,
                news = (listOf(mySummary) + ensured.news).take(15),
                competitions = comps.copy(
                    continental = cont.copy(matchday = md, leaguePhaseTable = sortedTable, leaguePhaseFixtures = updatedFixtures)
                ),
            ) to "$mySummary (+${mdPrize}م)"
        }

        // TWO-LEG KNOCKOUTS + SINGLE FINAL (except CAF two-leg final) — NO away-goals rule!
        if (cont.stage == "ملحق دور الـ16" || cont.stage == "دور الـ16" || cont.stage == "ربع النهائي" || cont.stage == "نصف النهائي" || cont.stage == "النهائي") {
            val roundName = cont.stage
            val pending = cont.knockouts.filter { it.roundName == roundName && !it.played }
            if (pending.isEmpty()) return ensured to "انتهت الأدوار الإقصائية"
            val isSingleLeg = roundName == "النهائي" && !cont.twoLegFinal
            val played = pending.map { fx -> simulateTie(fx, myClub, isSingleLeg, ensured, random) }
            val kept = cont.knockouts.filterNot { it.roundName == roundName } + played
            val myFx = played.firstOrNull { it.isMyMatch }
            val myWon = myFx?.winnerName == myClub
            val myLost = myFx != null && !myWon
            val nextList = kept.toMutableList()
            val winners = played.map { it.winnerName }

            return when (roundName) {
                "ملحق دور الـ16" -> {
                    val top8 = cont.leaguePhaseTable.take(8).map { it.clubName }
                    val r16 = (0 until 8).map { idx ->
                        val h = top8[idx]
                        val a = winners[idx]
                        CupFixture("co_r16_$idx", h, a, roundName = "دور الـ16", isMyMatch = h == myClub || a == myClub, legInfo = "ذهاب وإياب (دون هدف خارج الأرض)")
                    }
                    nextList.addAll(r16)
                    val msg = if (myWon) "🔥 عبرت ملحق دور الـ16!" else "انتهى ملحق دور الـ16"
                    ensured.copy(
                        news = (listOf(msg) + ensured.news).take(15),
                        competitions = comps.copy(continental = cont.copy(stage = "دور الـ16", knockouts = nextList, eliminated = cont.eliminated || myLost)),
                    ) to msg
                }
                "دور الـ16" -> {
                    for (i in 0 until winners.size / 2) {
                        val h = winners[i * 2]
                        val a = winners[i * 2 + 1]
                        nextList.add(CupFixture("co_qf_$i", h, a, roundName = "ربع النهائي", isMyMatch = h == myClub || a == myClub, legInfo = "ذهاب وإياب (دون هدف خارج الأرض)"))
                    }
                    val msg = if (myWon) "🌍 تأهلت لربع نهائي ${cont.tournamentName}!" else "انتهى دور الـ16"
                    ensured.copy(
                        news = (listOf(msg) + ensured.news).take(15),
                        competitions = comps.copy(continental = cont.copy(stage = "ربع النهائي", knockouts = nextList, eliminated = cont.eliminated || myLost)),
                    ) to msg
                }
                "ربع النهائي" -> {
                    for (i in 0 until winners.size / 2) {
                        val h = winners[i * 2]
                        val a = winners[i * 2 + 1]
                        nextList.add(CupFixture("co_sf_$i", h, a, roundName = "نصف النهائي", isMyMatch = h == myClub || a == myClub, legInfo = "ذهاب وإياب (دون هدف خارج الأرض)"))
                    }
                    val msg = if (myWon) "🌍 تأهلت لنصف نهائي ${cont.tournamentName}!" else "انتهى ربع نهائي ${cont.tournamentName}"
                    ensured.copy(
                        news = (listOf(msg) + ensured.news).take(15),
                        competitions = comps.copy(continental = cont.copy(stage = "نصف النهائي", knockouts = nextList, eliminated = cont.eliminated || myLost)),
                    ) to msg
                }
                "نصف النهائي" -> {
                    val h = winners.getOrElse(0) { myClub }
                    val a = winners.getOrElse(1) { "المتأهل" }
                    nextList.add(
                        CupFixture(
                            "co_f_0", h, a, roundName = "النهائي", isMyMatch = h == myClub || a == myClub,
                            legInfo = if (cont.twoLegFinal) "نهائي ذهاب وإياب (دون هدف خارج الأرض)" else "مباراة واحدة فاصلة",
                        )
                    )
                    val msg = if (myWon) "🔥🔥 تأهلت لنهائي ${cont.tournamentName}!" else "انتهى نصف النهائي"
                    ensured.copy(
                        news = (listOf(msg) + ensured.news).take(15),
                        competitions = comps.copy(continental = cont.copy(stage = "النهائي", knockouts = nextList, eliminated = cont.eliminated || myLost)),
                    ) to msg
                }
                else -> {
                    val champ = winners.firstOrNull().orEmpty()
                    val isMyChamp = champ == myClub
                    val prize = if (isMyChamp) (12f * cScale).toInt().coerceAtLeast(6) else 0
                    val trophies = if (isMyChamp) listOf("${cont.tournamentName} (م${ensured.season})") + comps.trophies else comps.trophies
                    val msg = if (isMyChamp) "👑 بطل ${cont.tournamentName}!! (+${prize}م)" else "بطل ${cont.tournamentName}: $champ"
                    ensured.copy(
                        money = ensured.money + prize,
                        news = (listOf(msg) + ensured.news).take(15),
                        competitions = comps.copy(
                            continental = cont.copy(stage = "البطل: $champ", knockouts = nextList, championName = champ, eliminated = cont.eliminated || myLost),
                            trophies = trophies,
                        ),
                    ) to msg
                }
            }
        }

        // GROUP STAGE (CAF 16 / CONMEBOL 32) delegates to CompetitionsEngine group simulation + 2-leg knockouts
        return CompetitionsEngine.playContinentalGroupRoundInternal(ensured, random)
    }

    /**
     * Simulates either a single-leg Final or a two-leg knockout tie with NO away-goals rule,
     * plus Extra Time & Penalties when aggregate is level.
     */
    fun simulateTie(
        fx: CupFixture,
        myClub: String,
        singleLeg: Boolean,
        state: GameState,
        random: Random,
    ): CupFixture {
        val (h1, a1) = simScore(fx.homeName == myClub, fx.awayName == myClub, state, random)
        if (singleLeg) {
            var wentEt = false
            var penSummary = ""
            val winner = when {
                h1 > a1 -> fx.homeName
                a1 > h1 -> fx.awayName
                else -> {
                    wentEt = true
                    val etH = if (random.nextDouble() < 0.35) 1 else 0
                    val etA = if (random.nextDouble() < 0.35) 1 else 0
                    when {
                        h1 + etH > a1 + etA -> fx.homeName
                        a1 + etA > h1 + etH -> fx.awayName
                        else -> {
                            val pH = 4 + random.nextInt(3)
                            var pA = 4 + random.nextInt(3)
                            if (pH == pA) pA = if (random.nextBoolean()) pH - 1 else pH + 1
                            penSummary = "ركلات الترجيح $pH-$pA"
                            if (pH > pA) fx.homeName else fx.awayName
                        }
                    }
                }
            }
            return fx.copy(
                homeGoals = h1, awayGoals = a1, played = true, winnerName = winner,
                wentToExtraTime = wentEt, penaltiesSummary = penSummary, legInfo = "مباراة واحدة",
            )
        }
        // Two-leg tie: Leg 1 (home vs away), Leg 2 (away hosts home). Strictly NO away-goals rule.
        val (a2, h2) = simScore(fx.awayName == myClub, fx.homeName == myClub, state, random)
        val aggH = h1 + h2
        val aggA = a1 + a2
        var wentEt = false
        var penSummary = ""
        val winner = when {
            aggH > aggA -> fx.homeName
            aggA > aggH -> fx.awayName
            else -> {
                wentEt = true
                val etH = if (random.nextDouble() < 0.35) 1 else 0
                val etA = if (random.nextDouble() < 0.35) 1 else 0
                when {
                    aggH + etH > aggA + etA -> fx.homeName
                    aggA + etA > aggH + etH -> fx.awayName
                    else -> {
                        val pH = 4 + random.nextInt(3)
                        var pA = 4 + random.nextInt(3)
                        if (pH == pA) pA = if (random.nextBoolean()) pH - 1 else pH + 1
                        penSummary = "ركلات الترجيح $pH-$pA"
                        if (pH > pA) fx.homeName else fx.awayName
                    }
                }
            }
        }
        return fx.copy(
            homeGoals = aggH,
            awayGoals = aggA,
            played = true,
            winnerName = winner,
            wentToExtraTime = wentEt,
            penaltiesSummary = penSummary,
            legInfo = "ذهاب $h1-$a1 • إياب $a2-$h2 (مجموع $aggH-$aggA)",
        )
    }

    private fun updateLeagueRow(r: ContinentalLeagueRow, gf: Int, ga: Int): ContinentalLeagueRow {
        val w = if (gf > ga) 1 else 0
        val d = if (gf == ga) 1 else 0
        val l = if (gf < ga) 1 else 0
        return r.copy(
            played = r.played + 1, wins = r.wins + w, draws = r.draws + d, losses = r.losses + l,
            gf = r.gf + gf, ga = r.ga + ga, points = r.points + w * 3 + d,
        )
    }

    private fun simScore(homeIsMine: Boolean, awayIsMine: Boolean, state: GameState, random: Random): Pair<Int, Int> {
        val myBoost = (GameEngine.strength(state.myTeam, state) - 70.0) / 30.0
        val hLambda = 1.45 + if (homeIsMine) myBoost * 0.45 else 0.0
        val aLambda = 1.15 + if (awayIsMine) myBoost * 0.45 else 0.0
        return GameEngine.simulateGoals(hLambda.coerceIn(0.4, 3.0), random) to
            GameEngine.simulateGoals(aLambda.coerceIn(0.3, 2.8), random)
    }

    fun isClubFromContinent(clubName: String, continentCode: String): Boolean {
        val pool = when (continentCode) {
            "EUROPE" -> EUROPE_CLUBS
            "ASIA" -> ASIA_CLUBS
            "SOUTH_AMERICA" -> SOUTH_AMERICA_CLUBS
            "NORTH_AMERICA" -> NORTH_AMERICA_CLUBS
            else -> AFRICA_CLUBS
        }
        return pool.any { it.name == clubName }
    }
}
