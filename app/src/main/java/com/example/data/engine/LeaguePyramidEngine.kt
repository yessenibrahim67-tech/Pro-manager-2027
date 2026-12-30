package com.example.data.engine

import com.example.data.model.GameState
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.PromotionImpactSummary
import com.example.data.model.PyramidClubRow
import com.example.data.model.PyramidDivisionHistory
import com.example.data.model.PyramidDivisionState
import com.example.data.model.Team
import com.example.data.model.TieBreakerRule
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

data class LeagueRuleSpec(
    val slug: String,
    val countryCode: String,
    val countryNameAr: String,
    val tier: Int,
    val nameAr: String,
    val expectedTeamCount: Int,
    val tieBreaker: TieBreakerRule,
    val autoPromoteCount: Int,
    val playoffStartPos: Int = 0, // 0 = no promotion playoff
    val playoffEndPos: Int = 0,
    val autoRelegateCount: Int,
    val relegationPlayoffPos: Int = 0, // 0 = no relegation playoff
    val squadLimit: Int,
    val foreignPlayerLimit: Int,
    val isVerifiedStandard: Boolean,
    val verificationNote: String,
) {
    val hasPromotionPlayoff: Boolean get() = playoffStartPos > 0 && playoffEndPos >= playoffStartPos
    val hasRelegationPlayoff: Boolean get() = relegationPlayoffPos > 0
}

data class SquadComplianceReport(
    val spec: LeagueRuleSpec,
    val currentSquadSize: Int,
    val currentForeignCount: Int,
    val localNationLabel: String,
    val squadOverLimit: Boolean,
    val foreignOverLimit: Boolean,
    val issues: List<String>,
)

data class TierOutcome(
    val nextTier: Int,
    val nextSlug: String,
    val promotedDirectly: Boolean,
    val relegatedDirectly: Boolean,
    val playoffPending: Boolean,
    val playoffOpponent: String,
    val eventLine: String,
    val tierBonusMoney: Int,
)

object LeaguePyramidEngine {

    const val CURRENT_PYRAMID_VERSION = 1

    private const val UNVERIFIED_2026_NOTE = "هيكل قياسي — يُرجى التحقق من تعديلات لائحة 2026/27 الرسمية"
    private const val STANDARD_NOTE = "لائحة قياسية (عدد فرق، حدود أجانب، صعود وهبوط وملحق)"

    private val PYRAMID_SPECS: List<LeagueRuleSpec> = listOf(
        // England — 4 linked tiers
        LeagueRuleSpec("eng.1", "eng", "إنجلترا", 1, "الدوري الإنجليزي الممتاز", 20, TieBreakerRule.GOAL_DIFF, 0, 0, 0, 3, 0, 25, 17, true, STANDARD_NOTE),
        LeagueRuleSpec("eng.2", "eng", "إنجلترا", 2, "تشامبيونشيب الإنجليزية", 24, TieBreakerRule.GOAL_DIFF, 2, 3, 6, 3, 0, 25, 17, true, STANDARD_NOTE),
        LeagueRuleSpec("eng.3", "eng", "إنجلترا", 3, "الدوري الإنجليزي الدرجة الأولى", 24, TieBreakerRule.GOAL_DIFF, 2, 3, 6, 4, 0, 22, 17, true, STANDARD_NOTE),
        LeagueRuleSpec("eng.4", "eng", "إنجلترا", 4, "الدوري الإنجليزي الدرجة الثانية", 24, TieBreakerRule.GOAL_DIFF, 3, 4, 7, 2, 0, 22, 17, true, STANDARD_NOTE),

        // Spain — 2 linked tiers
        LeagueRuleSpec("esp.1", "esp", "إسبانيا", 1, "الدوري الإسباني (الليغا)", 20, TieBreakerRule.HEAD_TO_HEAD, 0, 0, 0, 3, 0, 25, 3, true, "حد 3 لاعبين من خارج الاتحاد الأوروبي — " + STANDARD_NOTE),
        LeagueRuleSpec("esp.2", "esp", "إسبانيا", 2, "الدرجة الثانية الإسبانية", 22, TieBreakerRule.HEAD_TO_HEAD, 2, 3, 6, 4, 0, 25, 2, true, "حد لاعبين من خارج الاتحاد الأوروبي — " + STANDARD_NOTE),

        // Germany — 2 linked tiers (with 16th relegation playoff)
        LeagueRuleSpec("ger.1", "ger", "ألمانيا", 1, "البوندسليغا", 18, TieBreakerRule.GOAL_DIFF, 0, 0, 0, 2, 16, 30, 15, true, "المركز 16 يخوض ملحق بقاء مع ثالث الدرجة الثانية"),
        LeagueRuleSpec("ger.2", "ger", "ألمانيا", 2, "بوندسليغا 2", 18, TieBreakerRule.GOAL_DIFF, 2, 3, 3, 2, 16, 30, 12, true, "المركز 3 يخوض ملحق صعود مع المركز 16 في الممتاز"),

        // Italy — 2 linked tiers
        LeagueRuleSpec("ita.1", "ita", "إيطاليا", 1, "الدوري الإيطالي (سيري آ)", 20, TieBreakerRule.HEAD_TO_HEAD, 0, 0, 0, 3, 0, 25, 12, true, STANDARD_NOTE),
        LeagueRuleSpec("ita.2", "ita", "إيطاليا", 2, "الدوري الإيطالي (سيري بي)", 20, TieBreakerRule.HEAD_TO_HEAD, 2, 3, 8, 3, 16, 26, 8, true, "ملحق صعود للمراكز 3-8 وملحق بقاء للمركز 16-17"),

        // France — 2 linked tiers
        LeagueRuleSpec("fra.1", "fra", "فرنسا", 1, "الدوري الفرنسي (ليغ 1)", 18, TieBreakerRule.GOAL_DIFF, 0, 0, 0, 2, 16, 25, 4, true, "المركز 16 ملحق بقاء — حد 4 لاعبين من خارج الاتحاد الأوروبي"),
        LeagueRuleSpec("fra.2", "fra", "فرنسا", 2, "الدوري الفرنسي (ليغ 2)", 18, TieBreakerRule.GOAL_DIFF, 2, 3, 5, 2, 16, 25, 2, true, "المراكز 3-5 تصفيات صعود والمركز 16 ملحق بقاء"),

        // Egypt — 2 linked tiers (flagged honestly as needing official 2026/27 verification)
        LeagueRuleSpec("egy.1", "egy", "مصر", 1, "الدوري المصري الممتاز", 18, TieBreakerRule.HEAD_TO_HEAD, 0, 0, 0, 3, 0, 30, 5, false, UNVERIFIED_2026_NOTE),
        LeagueRuleSpec("egy.2", "egy", "مصر", 2, "دوري المحترفين المصري", 20, TieBreakerRule.HEAD_TO_HEAD, 3, 0, 0, 4, 0, 30, 3, false, UNVERIFIED_2026_NOTE),

        // Morocco — 2 linked tiers
        LeagueRuleSpec("mar.1", "mar", "المغرب", 1, "البطولة الاحترافية 1", 16, TieBreakerRule.HEAD_TO_HEAD, 0, 0, 0, 2, 14, 28, 5, false, UNVERIFIED_2026_NOTE),
        LeagueRuleSpec("mar.2", "mar", "المغرب", 2, "البطولة الاحترافية 2", 16, TieBreakerRule.HEAD_TO_HEAD, 2, 3, 4, 2, 0, 28, 3, false, UNVERIFIED_2026_NOTE),

        // Saudi Arabia — 2 linked tiers (tier 2 marked estimated)
        LeagueRuleSpec("ksa.1", "ksa", "السعودية", 1, "دوري روشن السعودي", 18, TieBreakerRule.HEAD_TO_HEAD, 0, 0, 0, 3, 0, 25, 10, false, UNVERIFIED_2026_NOTE),
        LeagueRuleSpec("ksa.2", "ksa", "السعودية", 2, "دوري الدرجة الأولى (يلو)", 18, TieBreakerRule.HEAD_TO_HEAD, 2, 3, 6, 3, 0, 25, 7, false, "درجة ثانية تقديرية مضافة لربط الهرم — $UNVERIFIED_2026_NOTE"),

        // Tunisia — 2 linked tiers
        LeagueRuleSpec("tun.1", "tun", "تونس", 1, "الرابطة التونسية المحترفة الأولى", 16, TieBreakerRule.HEAD_TO_HEAD, 0, 0, 0, 2, 0, 28, 4, false, UNVERIFIED_2026_NOTE),
        LeagueRuleSpec("tun.2", "tun", "تونس", 2, "الرابطة التونسية المحترفة الثانية", 16, TieBreakerRule.HEAD_TO_HEAD, 2, 0, 0, 2, 0, 28, 2, false, UNVERIFIED_2026_NOTE),

        // Algeria — 2 linked tiers
        LeagueRuleSpec("alg.1", "alg", "الجزائر", 1, "الرابطة الجزائرية المحترفة الأولى", 16, TieBreakerRule.HEAD_TO_HEAD, 0, 0, 0, 2, 0, 28, 3, false, UNVERIFIED_2026_NOTE),
        LeagueRuleSpec("alg.2", "alg", "الجزائر", 2, "الرابطة الجزائرية المحترفة الثانية", 16, TieBreakerRule.HEAD_TO_HEAD, 2, 0, 0, 2, 0, 28, 2, false, UNVERIFIED_2026_NOTE),

        // South Africa — 2 linked tiers
        LeagueRuleSpec("rsa.1", "rsa", "جنوب أفريقيا", 1, "الدوري الجنوب أفريقي الممتاز", 16, TieBreakerRule.GOAL_DIFF, 0, 0, 0, 1, 15, 30, 5, false, UNVERIFIED_2026_NOTE),
        LeagueRuleSpec("rsa.2", "rsa", "جنوب أفريقيا", 2, "دوري الدرجة الأولى الجنوب أفريقي", 16, TieBreakerRule.GOAL_DIFF, 1, 2, 3, 2, 0, 30, 5, false, UNVERIFIED_2026_NOTE),

        // Netherlands — 2 linked tiers
        LeagueRuleSpec("ned.1", "ned", "هولندا", 1, "الدوري الهولندي الممتاز", 18, TieBreakerRule.GOAL_DIFF, 0, 0, 0, 2, 16, 26, 15, true, STANDARD_NOTE),
        LeagueRuleSpec("ned.2", "ned", "هولندا", 2, "الدرجة الثانية الهولندية", 20, TieBreakerRule.GOAL_DIFF, 2, 3, 8, 0, 0, 26, 15, true, "ملحق صعود بين المراكز 3-8 دون هبوط تلقائي"),

        // Mexico — 2 linked tiers
        LeagueRuleSpec("mex.1", "mex", "المكسيك", 1, "الدوري المكسيكي (Liga MX)", 18, TieBreakerRule.GOAL_DIFF, 0, 0, 0, 0, 0, 28, 9, false, UNVERIFIED_2026_NOTE),
        LeagueRuleSpec("mex.2", "mex", "المكسيك", 2, "الدوري المكسيكي الدرجة الثانية", 15, TieBreakerRule.GOAL_DIFF, 0, 0, 0, 0, 0, 28, 6, false, UNVERIFIED_2026_NOTE),
    )

    private val BY_SLUG = PYRAMID_SPECS.associateBy { it.slug }
    private val BY_COUNTRY = PYRAMID_SPECS.groupBy { it.countryCode }

    fun countryCodeOf(slug: String): String {
        val clean = slug.trim().lowercase()
        val prefix = clean.substringBefore(".").ifBlank { "egy" }
        return if (BY_COUNTRY.containsKey(prefix)) prefix else prefix
    }

    fun allPyramids(): Map<String, List<LeagueRuleSpec>> = BY_COUNTRY

    fun pyramidForCountry(countryCode: String): List<LeagueRuleSpec> =
        BY_COUNTRY[countryCode.lowercase()].orEmpty().sortedBy { it.tier }

    fun ruleForLeague(slug: String, fallbackTier: Int = 1): LeagueRuleSpec {
        val clean = slug.trim().lowercase().ifBlank { "egy.1" }
        BY_SLUG[clean]?.let { return it }
        val cc = countryCodeOf(clean)
        val tier = fallbackTier.coerceIn(1, 4)
        return LeagueRuleSpec(
            slug = clean,
            countryCode = cc,
            countryNameAr = countryNameAr(cc),
            tier = tier,
            nameAr = WorldCatalog.leagueName(clean).ifBlank { "الدوري المحلي (درجة $tier)" },
            expectedTeamCount = if (tier == 1) 18 else 20,
            tieBreaker = TieBreakerRule.GOAL_DIFF,
            autoPromoteCount = if (tier > 1) 2 else 0,
            playoffStartPos = if (tier > 1) 3 else 0,
            playoffEndPos = if (tier > 1) 6 else 0,
            autoRelegateCount = if (tier < 3) 3 else 0,
            squadLimit = 28,
            foreignPlayerLimit = 5,
            isVerifiedStandard = false,
            verificationNote = UNVERIFIED_2026_NOTE,
        )
    }

    fun slugForTier(countryCode: String, tier: Int): String? =
        BY_COUNTRY[countryCode.lowercase()]?.firstOrNull { it.tier == tier }?.slug

    fun maxTierForCountry(countryCode: String): Int =
        BY_COUNTRY[countryCode.lowercase()]?.maxOfOrNull { it.tier } ?: 3

    fun countryNameAr(countryCode: String): String = when (countryCode.lowercase()) {
        "eng" -> "إنجلترا"
        "esp" -> "إسبانيا"
        "ger" -> "ألمانيا"
        "ita" -> "إيطاليا"
        "fra" -> "فرنسا"
        "egy" -> "مصر"
        "mar" -> "المغرب"
        "ksa" -> "السعودية"
        "tun" -> "تونس"
        "alg" -> "الجزائر"
        "rsa" -> "جنوب أفريقيا"
        "ned" -> "هولندا"
        "mex" -> "المكسيك"
        else -> "دولي"
    }

    fun localNationalityKeyword(countryCode: String): String = when (countryCode.lowercase()) {
        "eng" -> "إنجلترا"
        "esp" -> "إسبانيا"
        "ger" -> "ألمانيا"
        "ita" -> "إيطاليا"
        "fra" -> "فرنسا"
        "egy" -> "مصر"
        "mar" -> "المغرب"
        "ksa" -> "السعودية"
        "tun" -> "تونس"
        "alg" -> "الجزائر"
        "rsa" -> "جنوب"
        "ned" -> "هولندا"
        "mex" -> "المكسيك"
        else -> ""
    }

    fun standingsForLeague(state: GameState): List<Team> {
        val spec = ruleForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        return when (spec.tieBreaker) {
            TieBreakerRule.HEAD_TO_HEAD -> state.teams.sortedWith(
                compareByDescending<Team> { it.points }
                    // Deterministic head-to-head proxy using wins ratio & goal diff until full H2H match log is attached
                    .thenByDescending { it.wins }
                    .thenByDescending { it.goalDiff }
                    .thenByDescending { it.goalsFor }
                    .thenBy { it.club }
            )
            TieBreakerRule.GOAL_DIFF -> state.teams.sortedWith(
                compareByDescending<Team> { it.points }
                    .thenByDescending { it.goalDiff }
                    .thenByDescending { it.goalsFor }
                    .thenBy { it.club }
            )
        }
    }

    fun squadComplianceReport(state: GameState): SquadComplianceReport {
        val spec = ruleForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val localKey = localNationalityKeyword(spec.countryCode)
        val squad = state.myTeam.players
        val foreignCount = if (localKey.isBlank()) 0 else squad.count { p ->
            p.nationality.isNotBlank() && !p.nationality.contains(localKey, ignoreCase = true)
        }
        val squadOver = squad.size > spec.squadLimit
        val foreignOver = foreignCount > spec.foreignPlayerLimit
        val issues = buildList {
            if (squadOver) add("عدد اللاعبين (${squad.size}) يتجاوز حد القائمة (${spec.squadLimit})")
            if (foreignOver) add("عدد الأجانب ($foreignCount) يتجاوز الحد الأقصى (${spec.foreignPlayerLimit})")
        }
        return SquadComplianceReport(
            spec = spec,
            currentSquadSize = squad.size,
            currentForeignCount = foreignCount,
            localNationLabel = spec.countryNameAr,
            squadOverLimit = squadOver,
            foreignOverLimit = foreignOver,
            issues = issues,
        )
    }

    private val REGIONAL_FALLBACK_CLUBS = mapOf(
        "eng" to listOf("ليفربول", "مانشستر سيتي", "أرسنال", "تشيلسي", "مانشستر يونايتد", "توتنهام", "نيوكاسل", "أستون فيلا", "وست هام", "برايتون", "ليستر سيتي", "ليدز يونايتد", "سندرلاند", "شيفيلد يونايتد", "بيرنلي", "ميدلسبره", "واتفورد", "نورويتش سيتي", "وست بروميتش", "كوفنتري", "بورتسموث", "هال سيتي", "كارديف", "بلاكبيرن"),
        "esp" to listOf("ريال مدريد", "برشلونة", "أتلتيكو مدريد", "إشبيلية", "فالنسيا", "فياريال", "ريال سوسيداد", "أتلتيك بيلباو", "ريال بيتيس", "سيلتا فيغو", "أوساسونا", "جيرونا", "إسبانيول", "راسينغ سانتاندير", "ألميريا", "غرناطة", "قادش", "سبورتينغ خيخون", "ريال أوفييدو", "ليفانتي", "إلتشي", "تيرينفي"),
        "ger" to listOf("بايرن ميونخ", "دورتموند", "ليفركوزن", "لايبزيغ", "آينتراخت فرانكفورت", "شتوتغارت", "فرايبورغ", "فولفسبورغ", "غلادباخ", "فيردر بريمن", "هامبورغ", "كولن", "شالكه 04", "هرتا برلين", "فورتونا دوسلدورف", "هانوفر", "نورنبرغ", "كارلسروه"),
        "ita" to listOf("إنتر ميلان", "ميلان", "يوفنتوس", "نابولي", "روما", "لاتسيو", "أتالانتا", "فيورنتينا", "بولونيا", "تورينو", "ساسولو", "سامبدوريا", "باليرمو", "كريمونيزي", "بيزا", "سبيزيا", "بريشيا", "باري", "مودينا", "كاتانزارو"),
        "fra" to listOf("باريس سان جيرمان", "مرسيليا", "ليون", "موناكو", "ليل", "رين", "نيس", "لانس", "ستراسبورغ", "نانت", "لوريان", "ميتز", "بوردو", "باريس أف سي", "كان", "جانجون", "أميان", "باستيا"),
        "egy" to listOf("الأهلي", "الزمالك", "بيراميدز", "المصري", "فيوتشر", "سيراميكا", "الاتحاد السكندري", "الإسماعيلي", "سموحة", "إنبي", "البنك الأهلي", "طلائع الجيش", "المقاولون", "غزل المحلة", "وادي دجلة", "بتروجيت", "حرس الحدود", "الجونة", "أسوان", "المنصورة", "القناة", "السكة الحديد", "الترسانة", "طنطا"),
        "mar" to listOf("الوداد", "الرجاء", "الجيش الملكي", "نهضة بركان", "الفتح الرباطي", "المغرب الفاسي", "حسنية أكادير", "الوداد الفاسي", "الكوكب المراكشي", "شباب المحمدية", "اتحاد طنجة", "أولمبيك خريبكة", "المغرب التطواني", "الدفاع الجديدي", "سريع وادي زم", "مولودية وجدة"),
        "ksa" to listOf("الهلال", "النصر", "الاتحاد", "الأهلي", "الشباب", "الاتفاق", "التعاون", "الفتح", "القادسية", "الفيحاء", "ضمك", "الطائي", "أبها", "الحزم", "الوحدة", "العدالة", "العروبة", "الجبلين", "نجران", "الباطن"),
        "tun" to listOf("الترجي", "النجم الساحلي", "الإفريقي", "الصفاقسي", "الاتحاد المنستيري", "الملعب التونسي", "البنزرتي", "المستقبل الرياضي", "نجم المتلوي", "اتحاد بن قردان", "الأولمبي الباجي", "قوافل قفصة", "شبيبة القيروان", "أمل حمام سوسة", "النادي القربي", "جندوبة"),
        "alg" to listOf("مولودية الجزائر", "شباب بلوزداد", "اتحاد العاصمة", "شبيبة القبائل", "وفاق سطيف", "النادي الرياضي القسنطيني", "مولودية وهران", "شبيبة الساورة", "بارادو", "أمل الأربعاء", "اتحاد خنشلة", "نجم مقرة", "نصر حسين داي", "جمعية وهران", "وداد تلمسان", "اتحاد البليدة"),
        "rsa" to listOf("صنداونز", "أورلاندو بايرتس", "كايزر تشيفز", "سوبرسبورت يونايتد", "ستيلينبوش", "أمامازولو", "سيخوكوني", "غولدن أروز", "كيب تاون سيتي", "مارومو غالانتس", "تشيبا يونايتد", "ريتشادرز باي", "جامعة بريتوريا", "أوربييت كوليدج", "بولوكواني", "بلاك ليوباردز"),
    )

    private fun buildPlaceholderClubsForDivision(
        spec: LeagueRuleSpec,
        excludeNames: Set<String>,
        worldClubs: List<com.example.data.model.WorldClub>,
    ): List<PyramidClubRow> {
        val out = mutableListOf<PyramidClubRow>()
        val used = excludeNames.map { it.lowercase() }.toMutableSet()

        // Prefer real clubs already present in worldClubs for this slug
        worldClubs.filter { it.leagueSlug.equals(spec.slug, ignoreCase = true) }.forEach { wc ->
            if (used.add(wc.name.lowercase())) {
                out += PyramidClubRow(
                    clubName = wc.name,
                    rating = wc.reputation.coerceIn(45, 92),
                    colorHex = wc.colorHex,
                    isRealSource = wc.isRealFetched,
                )
            }
        }

        // Then regional catalog fallback (clearly marked isRealSource = false)
        val palette = listOf(0xFF00D68FL, 0xFF39C6E6L, 0xFFFFB703L, 0xFFE53935L, 0xFF7C4DFFL, 0xFF26A69AL)
        val pool = REGIONAL_FALLBACK_CLUBS[spec.countryCode].orEmpty()
        val baseRating = when (spec.tier) {
            1 -> 74
            2 -> 66
            3 -> 59
            else -> 54
        }
        for ((idx, name) in pool.withIndex()) {
            if (out.size >= spec.expectedTeamCount.coerceAtMost(20)) break
            if (used.add(name.lowercase())) {
                out += PyramidClubRow(
                    clubName = name,
                    rating = (baseRating - idx / 2).coerceIn(45, 88),
                    colorHex = palette[idx % palette.size],
                    isRealSource = false,
                )
            }
        }
        var counter = 1
        val cap = spec.expectedTeamCount.coerceAtMost(18)
        while (out.size < cap) {
            val synth = "${spec.countryNameAr} د${spec.tier} — فريق $counter"
            counter++
            if (used.add(synth.lowercase())) {
                out += PyramidClubRow(
                    clubName = synth,
                    rating = (baseRating - counter / 2).coerceIn(45, 80),
                    colorHex = palette[counter % palette.size],
                    isRealSource = false,
                )
            }
        }
        return out
    }

    fun ensurePyramid(state: GameState, random: Random = Random.Default): GameState {
        val comps = state.competitions ?: return state
        val cc = countryCodeOf(state.leagueSlug)
        if (comps.pyramidVersion >= CURRENT_PYRAMID_VERSION &&
            comps.pyramidCountryCode == cc &&
            comps.pyramidDivisions.isNotEmpty()
        ) {
            return state
        }
        val activeSpec = ruleForLeague(state.leagueSlug, comps.leagueTier)
        val specs = pyramidForCountry(cc).ifEmpty {
            listOf(activeSpec)
        }
        val excludeNames = state.teams.map { it.club }.toSet()
        val divs = specs.map { spec ->
            val existing = comps.pyramidDivisions.firstOrNull { it.slug == spec.slug }
            if (existing != null && existing.table.isNotEmpty()) {
                existing
            } else {
                val rows = buildPlaceholderClubsForDivision(spec, excludeNames, state.worldClubs)
                PyramidDivisionState(
                    slug = spec.slug,
                    name = spec.nameAr,
                    tier = spec.tier,
                    expectedTeamCount = spec.expectedTeamCount,
                    playedRounds = 0,
                    totalRounds = ((rows.size.coerceAtLeast(10) - 1) * 2),
                    table = rows,
                    lastResults = emptyList(),
                    topScorerName = RealisticNames.generateNameAndNation(spec.slug, emptySet(), random).first,
                    topScorerClub = rows.firstOrNull()?.clubName.orEmpty(),
                    topScorerGoals = 0,
                    history = existing?.history.orEmpty(),
                    isVerifiedStructure = spec.isVerifiedStandard,
                    ruleNote = spec.verificationNote,
                )
            }
        }
        return state.copy(
            competitions = comps.copy(
                pyramidVersion = CURRENT_PYRAMID_VERSION,
                pyramidCountryCode = cc,
                pyramidDivisions = divs,
            )
        )
    }

    private fun sortRows(rows: List<PyramidClubRow>, spec: LeagueRuleSpec): List<PyramidClubRow> =
        when (spec.tieBreaker) {
            TieBreakerRule.HEAD_TO_HEAD -> rows.sortedWith(
                compareByDescending<PyramidClubRow> { it.points }
                    .thenByDescending { it.wins }
                    .thenByDescending { it.gd }
                    .thenByDescending { it.gf }
                    .thenBy { it.clubName }
            )
            TieBreakerRule.GOAL_DIFF -> rows.sortedWith(
                compareByDescending<PyramidClubRow> { it.points }
                    .thenByDescending { it.gd }
                    .thenByDescending { it.gf }
                    .thenBy { it.clubName }
            )
        }

    private fun simulateDivisionRound(
        div: PyramidDivisionState,
        spec: LeagueRuleSpec,
        random: Random,
    ): PyramidDivisionState {
        if (div.table.size < 2 || div.playedRounds >= div.totalRounds) return div
        val shuffled = div.table.shuffled(random).toMutableList()
        val results = mutableListOf<String>()
        var scorerClub = div.topScorerClub
        var scorerGoals = div.topScorerGoals
        var i = 0
        while (i + 1 < shuffled.size) {
            val h = shuffled[i]
            val a = shuffled[i + 1]
            val diff = (h.rating - a.rating + 3) / 14.0
            val hExp = (1.35 + diff * 0.55).coerceIn(0.45, 3.1)
            val aExp = (1.05 - diff * 0.45).coerceIn(0.35, 2.7)
            val hg = (hExp + (random.nextDouble() - 0.35) * 1.9).roundToInt().coerceIn(0, 5)
            val ag = (aExp + (random.nextDouble() - 0.35) * 1.9).roundToInt().coerceIn(0, 5)

            shuffled[i] = h.copy(
                played = h.played + 1,
                wins = h.wins + if (hg > ag) 1 else 0,
                draws = h.draws + if (hg == ag) 1 else 0,
                losses = h.losses + if (hg < ag) 1 else 0,
                gf = h.gf + hg,
                ga = h.ga + ag,
                points = h.points + if (hg > ag) 3 else if (hg == ag) 1 else 0,
            )
            shuffled[i + 1] = a.copy(
                played = a.played + 1,
                wins = a.wins + if (ag > hg) 1 else 0,
                draws = a.draws + if (ag == hg) 1 else 0,
                losses = a.losses + if (ag < hg) 1 else 0,
                gf = a.gf + ag,
                ga = a.ga + hg,
                points = a.points + if (ag > hg) 3 else if (ag == hg) 1 else 0,
            )
            if (results.size < 4) results += "${h.clubName} $hg - $ag ${a.clubName}"
            if (hg >= 2 && random.nextDouble() < 0.35) {
                scorerGoals++
                if (scorerClub.isBlank() || random.nextDouble() < 0.25) scorerClub = h.clubName
            }
            if (ag >= 2 && random.nextDouble() < 0.25) {
                scorerGoals++
            }
            i += 2
        }
        val sorted = sortRows(shuffled, spec)
        val topClub = if (scorerClub.isBlank()) sorted.firstOrNull()?.clubName.orEmpty() else scorerClub
        return div.copy(
            playedRounds = div.playedRounds + 1,
            table = sorted,
            lastResults = results,
            topScorerClub = topClub,
            topScorerGoals = scorerGoals,
        )
    }

    fun simulateRoundTick(
        state: GameState,
        roundCompleted: Int,
        random: Random = Random.Default,
    ): Pair<GameState, List<String>> {
        val ensured = ensurePyramid(state, random)
        val comps = ensured.competitions ?: return state to emptyList()
        val activeSlug = ensured.leagueSlug
        val updatedDivs = comps.pyramidDivisions.map { div ->
            if (div.slug == activeSlug) {
                // Keep active division mirror synchronized with real league standings
                val ranked = standingsForLeague(ensured)
                val leader = GameEngine.topScorers(ensured, onlyMine = false, limit = 1).firstOrNull()
                div.copy(
                    playedRounds = roundCompleted,
                    totalRounds = ensured.totalRounds,
                    table = ranked.map { t ->
                        PyramidClubRow(
                            clubName = t.club,
                            rating = t.reputation.takeIf { it > 0 } ?: 70,
                            played = t.played,
                            wins = t.wins,
                            draws = t.draws,
                            losses = t.losses,
                            gf = t.goalsFor,
                            ga = t.goalsAgainst,
                            points = t.points,
                            colorHex = t.colorHex,
                            isRealSource = true,
                        )
                    },
                    topScorerName = leader?.playerName ?: div.topScorerName,
                    topScorerClub = leader?.clubName ?: div.topScorerClub,
                    topScorerGoals = leader?.goals ?: div.topScorerGoals,
                )
            } else {
                simulateDivisionRound(div, ruleForLeague(div.slug, div.tier), random)
            }
        }
        return ensured.copy(competitions = comps.copy(pyramidDivisions = updatedDivs)) to emptyList()
    }

    fun evaluateMyOutcome(
        state: GameState,
        myPos: Int,
        teamCount: Int,
        random: Random = Random.Default,
    ): TierOutcome {
        val currentTier = state.competitions?.leagueTier ?: 1
        val spec = ruleForLeague(state.leagueSlug, currentTier)
        val maxTier = maxTierForCountry(spec.countryCode)
        val upperSlug = slugForTier(spec.countryCode, currentTier - 1) ?: state.leagueSlug
        val lowerSlug = slugForTier(spec.countryCode, currentTier + 1) ?: state.leagueSlug
        val siblingOpps = state.competitions?.pyramidDivisions
            ?.firstOrNull { it.slug == state.leagueSlug }
            ?.table?.map { it.clubName }?.filter { it != state.myTeam.club }.orEmpty()
        val pickOpp = {
            (state.teams.filter { it.id != state.myTeam.id }.map { it.club } + siblingOpps)
                .distinct().randomOrNull(random) ?: "نادي الملحق"
        }

        // Direct promotion (tiers > 1)
        if (currentTier > 1 && spec.autoPromoteCount > 0 && myPos <= spec.autoPromoteCount) {
            val nt = (currentTier - 1).coerceAtLeast(1)
            val bonus = when (nt) { 1 -> 6; 2 -> 4; else -> 2 }
            val nextName = ruleForLeague(upperSlug, nt).nameAr
            return TierOutcome(nt, upperSlug, true, false, false, "", "⬆️ صعود مباشر إلى $nextName (+${bonus}م)", bonus)
        }
        // Promotion playoff (tiers > 1)
        if (currentTier > 1 && spec.hasPromotionPlayoff && myPos in spec.playoffStartPos..spec.playoffEndPos) {
            val opp = pickOpp()
            return TierOutcome(currentTier, state.leagueSlug, false, false, true, opp, "⚔️ تأهلت لملحق الصعود أمام $opp!", 0)
        }
        // Automatic relegation (if a lower tier exists)
        if (currentTier < maxTier && spec.autoRelegateCount > 0 && teamCount >= 8) {
            val relegStart = (teamCount - spec.autoRelegateCount + 1).coerceAtLeast(2)
            if (myPos >= relegStart) {
                val nt = (currentTier + 1).coerceAtMost(maxTier)
                val nextName = ruleForLeague(lowerSlug, nt).nameAr
                return TierOutcome(nt, lowerSlug, false, true, false, "", "⬇️ هبوط إلى $nextName", 0)
            }
        }
        // Relegation playoff (e.g. Germany 16th, Italy 16th, France 16th, Morocco 14th, RSA 15th)
        if (currentTier < maxTier && spec.hasRelegationPlayoff && myPos == spec.relegationPlayoffPos && teamCount >= 8) {
            val opp = pickOpp()
            return TierOutcome(currentTier, state.leagueSlug, false, false, true, opp, "⚠️ ملحق البقاء الحاسم أمام $opp!", 0)
        }
        if (myPos == 1 && currentTier == 1) {
            return TierOutcome(currentTier, state.leagueSlug, false, false, false, "", "👑 بطل ${spec.nameAr} (+6م)", 6)
        }
        return TierOutcome(currentTier, state.leagueSlug, false, false, false, "", "البقاء في ${spec.nameAr}", 0)
    }

    /**
     * Finalizes every sibling division in the country pyramid for the completed season,
     * records season history (champion, promoted, relegated, playoff winner, top scorer),
     * swaps promoted & relegated clubs between adjacent divisions, and resets tables for next season.
     */
    fun onSeasonTransition(
        state: GameState,
        completedSeason: Int,
        random: Random = Random.Default,
    ): Pair<GameState, List<String>> {
        val ensured = ensurePyramid(state, random)
        val comps = ensured.competitions ?: return state to emptyList()
        val notes = mutableListOf<String>()

        // 1. Finish simulating all sibling divisions to full season length
        val finished = comps.pyramidDivisions.map { div ->
            var cur = div
            val spec = ruleForLeague(div.slug, div.tier)
            var guard = 0
            while (cur.playedRounds < cur.totalRounds && guard < 46) {
                cur = simulateDivisionRound(cur, spec, random)
                guard++
            }
            cur.copy(table = sortRows(cur.table, spec))
        }.sortedBy { it.tier }

        if (finished.isEmpty()) return ensured to emptyList()

        // 2. Compute promoted & relegated clubs per division
        val promotedOut = mutableMapOf<Int, List<PyramidClubRow>>()
        val relegatedOut = mutableMapOf<Int, List<PyramidClubRow>>()
        val playoffWinners = mutableMapOf<Int, String>()

        val specsByTier = finished.associate { it.tier to ruleForLeague(it.slug, it.tier) }
        val maxTier = finished.maxOf { it.tier }

        finished.forEach { div ->
            val spec = specsByTier.getValue(div.tier)
            val rows = div.table
            val promoList = mutableListOf<PyramidClubRow>()
            if (div.tier > 1 && spec.autoPromoteCount > 0) {
                promoList += rows.take(spec.autoPromoteCount)
                if (spec.hasPromotionPlayoff && rows.size >= spec.playoffEndPos) {
                    val contenders = rows.subList((spec.playoffStartPos - 1).coerceAtLeast(0), spec.playoffEndPos.coerceAtMost(rows.size))
                    val winner = contenders.randomOrNull(random)
                    if (winner != null) {
                        promoList += winner
                        playoffWinners[div.tier] = winner.clubName
                    }
                }
            }
            promotedOut[div.tier] = promoList

            val relegList = if (div.tier < maxTier && spec.autoRelegateCount > 0 && rows.size > spec.autoRelegateCount + 2) {
                rows.takeLast(spec.autoRelegateCount)
            } else emptyList()
            relegatedOut[div.tier] = relegList
        }

        // 3. Swap clubs across adjacent tiers & record history
        val nextDivs = finished.map { div ->
            val promo = promotedOut[div.tier].orEmpty()
            val releg = relegatedOut[div.tier].orEmpty()
            val champion = div.table.firstOrNull()?.clubName.orEmpty()
            val histEntry = PyramidDivisionHistory(
                season = completedSeason,
                champion = champion,
                promoted = promo.map { it.clubName },
                relegated = releg.map { it.clubName },
                playoffWinner = playoffWinners[div.tier].orEmpty(),
                topScorer = div.topScorerName.ifBlank { "هدّاف الدوري" },
                topScorerGoals = div.topScorerGoals.coerceAtLeast(10),
            )
            val existingNames = div.table.map { it.clubName }.toSet()
            val uniqueIncomingBelow = promotedOut[div.tier + 1].orEmpty().distinctBy { it.clubName }.filterNot { it.clubName in existingNames }
            val uniqueIncomingAbove = relegatedOut[div.tier - 1].orEmpty().distinctBy { it.clubName }.filterNot { it.clubName in existingNames }
            val belowSwap = min(releg.size, uniqueIncomingBelow.size)
            val aboveSwap = min(promo.size, uniqueIncomingAbove.size)
            val promoSet = promo.take(aboveSwap).map { it.clubName }.toSet()
            val relegSet = releg.take(belowSwap).map { it.clubName }.toSet()
            val stay = div.table.filter { row ->
                row.clubName !in promoSet && row.clubName !in relegSet
            }.toMutableList()
            uniqueIncomingBelow.take(belowSwap).forEach { stay.add(it) }
            uniqueIncomingAbove.take(aboveSwap).forEach { stay.add(it) }

            val resetTable = stay.distinctBy { it.clubName }.toMutableList()
            // Safety net: ensure no club count loss across multi-season transitions
            if (resetTable.size < div.table.size) {
                val present = resetTable.map { it.clubName }.toSet()
                div.table.filterNot { it.clubName in present }.take(div.table.size - resetTable.size).forEach { resetTable.add(it) }
            }
            val finalResetTable = resetTable.map { r ->
                r.copy(played = 0, wins = 0, draws = 0, losses = 0, gf = 0, ga = 0, points = 0)
            }
            if (champion.isNotBlank() && div.slug != state.leagueSlug) {
                notes += "🏛️ ${div.name}: البطل $champion" +
                    (if (promo.isNotEmpty()) " • صعود: ${promo.joinToString("، ") { it.clubName }}" else "")
            }
            div.copy(
                playedRounds = 0,
                table = finalResetTable,
                lastResults = emptyList(),
                topScorerGoals = 0,
                history = (listOf(histEntry) + div.history).take(10),
            )
        }

        return ensured.copy(competitions = comps.copy(pyramidDivisions = nextDivs)) to notes
    }

    fun applyPromotionImpact(
        state: GameState,
        oldTier: Int,
        newTier: Int,
        oldLeagueName: String,
        newLeagueName: String,
    ): GameState {
        val tbBoostPct = if (newTier == 1) 0.45 else 0.30
        val wbBoostPct = if (newTier == 1) 0.35 else 0.25
        val tvPct = if (newTier == 1) 45 else 28
        val sponsorPct = if (newTier == 1) 35 else 22
        val repDelta = if (newTier == 1) 9 else 6
        val moraleDelta = 12

        val oldTb = ValuationEngine.effectiveTransferBudget(state)
        val oldWb = ValuationEngine.effectiveWageBudget(state)
        val deltaTb = ((oldTb * tbBoostPct) * 10.0).roundToInt() / 10.0
        val deltaWb = ((oldWb * wbBoostPct) * 10.0).roundToInt() / 10.0
        val newTb = oldTb + max(1.0, deltaTb)
        val newWb = oldWb + max(1.2, deltaWb)

        val updatedCm = state.clubMgmt?.let { cm ->
            cm.copy(
                sponsors = cm.sponsors.map { sp ->
                    sp.copy(perMatchIncome = ((sp.perMatchIncome * (1f + sponsorPct / 100f)) * 100f).roundToInt() / 100f)
                }
            )
        }
        val updatedTeams = state.teams.mapIndexed { idx, team ->
            if (idx != state.myClubIndex) team
            else team.copy(
                reputation = (team.reputation + repDelta).coerceIn(28, 98),
                budgetMillions = newTb.toFloat(),
                players = team.players.map { p ->
                    p.copy(
                        happiness = (p.happiness + 10).coerceIn(0, 100),
                        isUnhappy = false,
                        wantsToLeave = false,
                    )
                }
            )
        }
        val summaryText = "🚀 صعود إلى $newLeagueName! ارتفع دخل البث +$tvPct% والرعاة +$sponsorPct%، وميزانية الانتقالات +${ValuationEngine.formatEuro(max(1.0, deltaTb))} وميزانية الرواتب +${ValuationEngine.formatWageEuro(max(1.2, deltaWb))}، والسمعة +$repDelta."
        val summary = PromotionImpactSummary(
            isPromotion = true,
            oldTier = oldTier,
            newTier = newTier,
            oldLeagueName = oldLeagueName,
            newLeagueName = newLeagueName,
            tvChangePct = tvPct,
            sponsorChangePct = sponsorPct,
            transferBudgetDeltaMillions = max(1.0, deltaTb),
            wageBudgetDeltaMillions = max(1.2, deltaWb),
            reputationDelta = repDelta,
            moraleDelta = moraleDelta,
            playersWantingLeave = emptyList(),
            summary = summaryText,
        )
        val inbox = listOf(
            InboxMessage(
                id = UUID.randomUUID().toString(),
                sender = "مجلس الإدارة",
                title = "🎉 مكافآت الصعود إلى $newLeagueName",
                body = summaryText,
                category = InboxCategory.BOARD,
                day = state.currentDay,
                season = state.season,
                isUrgent = true,
            )
        ) + state.inbox
        return state.copy(
            teams = updatedTeams,
            money = max(state.money, newTb.roundToInt()),
            transferBudgetMillions = newTb,
            wageBudgetMillions = newWb,
            clubReputation = (EconomyEngine.effectiveClubReputation(state) + repDelta).coerceIn(28, 98),
            morale = min(100, state.morale + moraleDelta),
            trust = min(100, state.trust + 12),
            clubMgmt = updatedCm,
            inbox = inbox.take(45),
            competitions = state.competitions?.copy(lastPromotionSummary = summary),
        )
    }

    fun applyRelegationWishes(
        state: GameState,
        oldTier: Int,
        newTier: Int,
        oldLeagueName: String,
        newLeagueName: String,
    ): GameState {
        val wantingLeave = mutableListOf<String>()
        val updatedTeams = state.teams.mapIndexed { idx, team ->
            if (idx != state.myClubIndex) team
            else {
                team.copy(
                    players = team.players.map { p ->
                        val wants = p.rating >= 72 || EconomyEngine.effectivePlayerReputation(p) >= 74
                        if (wants) {
                            wantingLeave += p.name
                            p.copy(
                                wantsToLeave = true,
                                isUnhappy = true,
                                happiness = (p.happiness - 18).coerceAtLeast(18),
                            )
                        } else p
                    }
                )
            }
        }
        val summaryText = "⬇️ هبوط إلى $newLeagueName: انخفضت عائدات البث والرعاة -38%، وفُعّل بند خصم الرواتب -25%" +
            (if (wantingLeave.isNotEmpty()) "، وطلب ${wantingLeave.size} لاعب الرحيل." else ".")
        val summary = PromotionImpactSummary(
            isPromotion = false,
            oldTier = oldTier,
            newTier = newTier,
            oldLeagueName = oldLeagueName,
            newLeagueName = newLeagueName,
            tvChangePct = -38,
            sponsorChangePct = -38,
            transferBudgetDeltaMillions = 0.0,
            wageBudgetDeltaMillions = 0.0,
            reputationDelta = -8,
            moraleDelta = -12,
            playersWantingLeave = wantingLeave.take(8),
            summary = summaryText,
        )
        val inbox = if (wantingLeave.isNotEmpty()) {
            listOf(
                InboxMessage(
                    id = UUID.randomUUID().toString(),
                    sender = "وكلاء اللاعبين",
                    title = "🚪 طلبات رحيل بعد الهبوط (${wantingLeave.size} لاعب)",
                    body = "بعد الهبوط إلى $newLeagueName، طلب اللاعبون التاليون الانتقال إلى أندية درجة أعلى:\n" +
                        wantingLeave.take(6).joinToString("\n") { "• $it" },
                    category = InboxCategory.SQUAD,
                    day = state.currentDay,
                    season = state.season,
                    isUrgent = true,
                )
            ) + state.inbox
        } else state.inbox
        return state.copy(
            teams = updatedTeams,
            morale = max(20, state.morale - 12),
            inbox = inbox.take(45),
            competitions = state.competitions?.copy(lastPromotionSummary = summary),
        )
    }
}
