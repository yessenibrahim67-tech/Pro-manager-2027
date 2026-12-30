package com.example.data.engine

import com.example.data.model.Confederation
import com.example.data.model.PlayableClubSeed
import com.example.data.model.PlayableCountrySeed
import com.example.data.model.PlayableDivisionSeed

/**
 * Single source of truth for the Phase 0 New Game wizard.
 * Exposes ONLY countries whose leagues are fully playable & linked via LeaguePyramidEngine.
 */
object PlayableWorldRegistry {

    const val MIN_SELECTED_COUNTRIES = 1
    const val MAX_SELECTED_COUNTRIES = 7

    private val KNOWN_STADIUMS: Map<String, String> = mapOf(
        // England
        "مانشستر سيتي" to "ملعب الاتحاد",
        "ليفربول" to "أنفيلد",
        "أرسنال" to "ملعب الإمارات",
        "تشيلسي" to "ستامفورد بريدج",
        "مانشستر يونايتد" to "أولد ترافورد",
        "توتنهام" to "ملعب توتنهام هوتسبير",
        "نيوكاسل" to "سانت جيمس بارك",
        "أستون فيلا" to "فيلا بارك",
        "وست هام" to "استاد لندن",
        "برايتون" to "ملعب أميكس",
        // Spain
        "ريال مدريد" to "سانتياغو برنابيو",
        "برشلونة" to "سبوتيفاي كامب نو",
        "أتلتيكو مدريد" to "ميتروبوليتانو",
        "إشبيلية" to "رامون سانشيز بيزخوان",
        "فياريال" to "لا سيراميكا",
        "ريال بيتيس" to "بينيتو فيامارين",
        "أتلتيك بيلباو" to "سان ماميس",
        "ريال سوسيداد" to "أنويتا",
        // Germany
        "بايرن ميونخ" to "أليانز أرينا",
        "بوروسيا دورتموند" to "سيغنال إيدونا بارك",
        "باير ليفركوزن" to "باي أرينا",
        "لايبزيغ" to "ريد بول أرينا",
        "فرانكفورت" to "دويتشه بنك بارك",
        "شتوتغارت" to "مرسيدس بنز أرينا",
        // Italy
        "إنتر ميلان" to "جوزيبي مياتزا",
        "إيه سي ميلان" to "سان سيرو",
        "يوفنتوس" to "أليانز ستاديوم",
        "نابولي" to "دييغو أرماندو مارادونا",
        "روما" to "الأولمبيكو",
        "لاتسيو" to "الأولمبيكو",
        "أتلانتا" to "جيويس ستاديوم",
        "فيورنتينا" to "أرتيميو فرانكي",
        // France
        "باريس سان جيرمان" to "حديقة الأمراء",
        "مارسيليا" to "فيلودروم",
        "ليون" to "غروباما ستاديوم",
        "موناكو" to "لويس الثاني",
        "ليل" to "بيير موروا",
        "نيس" to "أليانز ريفييرا",
        // Netherlands
        "أياكس" to "يوهان كرويف أرينا",
        "آيندهوفن" to "فيليبس ستاديوم",
        "فينورد" to "دي كويب",
        "ألكمار" to "أفاس ستاديوم",
        // Egypt
        "الأهلي" to "ستاد القاهرة الدولي",
        "الزمالك" to "ستاد القاهرة الدولي",
        "بيراميدز" to "ستاد الدفاع الجوي",
        "المصري البورسعيدي" to "ستاد بورسعيد",
        // Morocco
        "الوداد المغربي" to "مركب محمد الخامس",
        "الرجاء المغربي" to "مركب محمد الخامس",
        "الجيش الملكي" to "ملعب مولاي عبد الله",
        "نهضة بركان" to "الملعب البلدي لبركان",
        // Tunisia / Algeria / RSA
        "الترجي التونسي" to "ملعب حمادي العقربي",
        "النجم الساحلي" to "الملعب الأولمبي بسوسة",
        "اتحاد العاصمة" to "ملعب عمر حمادي",
        "شباب بلوزداد" to "ملعب 20 أوت",
        "مولودية الجزائر" to "ملعب 5 جويلية",
        "ماميلودي صنداونز" to "لوفتوس فيرسفيلد",
        "أورلاندو بايرتس" to "ملعب أورلاندو",
        // Saudi Arabia
        "الهلال السعودي" to "المملكة أرينا",
        "النصر السعودي" to "الأول بارك",
        "الأهلي السعودي" to "مدينة الملك عبد الله",
        "الاتحاد السعودي" to "مدينة الملك عبد الله",
    )

    private val FLAGS: Map<String, String> = mapOf(
        "eng" to "🏴󠁧󠁢󠁥󠁮󠁧󠁿",
        "esp" to "🇪🇸",
        "ger" to "🇩🇪",
        "ita" to "🇮🇹",
        "fra" to "🇫🇷",
        "ned" to "🇳🇱",
        "egy" to "🇪🇬",
        "mar" to "🇲🇦",
        "tun" to "🇹🇳",
        "alg" to "🇩🇿",
        "rsa" to "🇿🇦",
        "ksa" to "🇸🇦",
        "mex" to "🇲🇽",
    )

    private val EXTRA_DIVISION_CLUBS: Map<String, List<Pair<String, Int>>> = mapOf(
        "eng.2" to listOf(
            "ليدز يونايتد" to 74, "بيرنلي" to 74, "شيفيلد يونايتد" to 73, "سندرلاند" to 72,
            "ميدلزبره" to 71, "نوريتش سيتي" to 71, "واتفورد" to 70, "ويست بروميتش" to 71,
        ),
        "eng.3" to listOf(
            "برمنغهام سيتي" to 68, "ريكسهام" to 66, "بولتون واندررز" to 67, "تشارلتون" to 65,
            "هدرسفيلد" to 66, "ريدينغ" to 65, "بلاكبول" to 65, "روتردام يونايتد" to 64,
        ),
        "eng.4" to listOf(
            "نوتس كاونتي" to 61, "ميلتون كينز دونز" to 61, "برادفورد سيتي" to 62, "بورت فايل" to 60,
            "دونكاستر روفرز" to 60, "والسول" to 59, "كرو ألكساندرا" to 59, "تشيسترفيلد" to 60,
        ),
        "esp.2" to listOf(
            "ليفانتي" to 71, "ألميريا" to 72, "غرناطة" to 71, "قادش" to 70,
            "إيبار" to 69, "سبورتينغ خيخون" to 69, "ريال سرقسطة" to 69, "ملقا" to 68,
        ),
        "ger.2" to listOf(
            "هامبورغ" to 73, "كولن" to 73, "شالكه 04" to 71, "هيرتا برلين" to 71,
            "فورتونا دوسلدورف" to 70, "هانوفر 96" to 69, "نورنبرغ" to 69, "كايزرسلاوترن" to 68,
        ),
        "ita.2" to listOf(
            "ساسولو" to 73, "سامبدوريا" to 70, "باليرمو" to 70, "كريمونيزي" to 70,
            "بيزا" to 69, "سبيزيا" to 69, "بريشيا" to 68, "باري" to 68,
        ),
        "fra.2" to listOf(
            "ميتز" to 70, "لوريان" to 71, "كليرمونت" to 69, "باريس إف سي" to 69,
            "كاين" to 68, "غانغان" to 67, "أميان" to 67, "غرونوبل" to 66,
        ),
        "ned.2" to listOf(
            "فيتيسه" to 66, "إكسلسيور" to 67, "فولندام" to 66, "دي غرافشاب" to 65,
            "إيمن" to 65, "كامبور" to 65, "تيلستار" to 63, "دن بوش" to 63,
        ),
        "mex.1" to listOf(
            "كلوب أمريكا" to 78, "مونتيري" to 77, "تيغريس" to 77, "كروز أزول" to 76,
            "تشيفاس غوادالاخارا" to 74, "بوماس" to 74, "تولوكا" to 75, "باتشوكا" to 74,
        ),
        "mex.2" to listOf(
            "أتلانتي" to 66, "ليونيس نيجروس" to 65, "سيلايا" to 64, "موريليا" to 64,
            "تمبيكو ماديرو" to 62, "فينادوس" to 62, "دوراندو" to 61, "أواكساكا" to 61,
        ),
    )

    private val cachedCountries: List<PlayableCountrySeed> by lazy {
        LeaguePyramidEngine.allPyramids()
            .entries
            .sortedBy { (cc, _) -> countrySortOrder(cc) }
            .map { (cc, specs) ->
                val confed = ConfederationGuard.confederationForCountryCode(cc)
                val countryName = specs.firstOrNull()?.countryNameAr ?: LeaguePyramidEngine.countryNameAr(cc)
                val divs = specs.sortedBy { it.tier }.map { spec ->
                    PlayableDivisionSeed(
                        slug = spec.slug,
                        nameAr = spec.nameAr,
                        tier = spec.tier,
                        expectedTeams = spec.expectedTeamCount,
                        promoSummary = promoSummaryText(spec),
                        isVerified2026 = spec.isVerifiedStandard,
                        clubs = buildClubsForDivision(spec),
                    )
                }
                PlayableCountrySeed(
                    code = cc,
                    nameAr = countryName,
                    continentAr = confed.continentAr,
                    confederation = confed,
                    flagEmoji = FLAGS[cc] ?: "🌍",
                    divisions = divs,
                )
            }
    }

    fun playableCountries(): List<PlayableCountrySeed> = cachedCountries

    fun countryByCode(code: String): PlayableCountrySeed? =
        cachedCountries.firstOrNull { it.code.equals(code, ignoreCase = true) }

    fun divisionBySlug(slug: String): PlayableDivisionSeed? =
        cachedCountries.asSequence().flatMap { it.divisions.asSequence() }.firstOrNull { it.slug == slug }

    fun continentFilters(): List<String> = listOf("الكل", "أوروبا", "أفريقيا", "آسيا", "أمريكا الشمالية")

    private fun countrySortOrder(cc: String): Int = when (cc) {
        "egy" -> 0
        "eng" -> 1
        "esp" -> 2
        "ger" -> 3
        "ita" -> 4
        "fra" -> 5
        "ned" -> 6
        "ksa" -> 7
        "mar" -> 8
        "tun" -> 9
        "alg" -> 10
        "rsa" -> 11
        "mex" -> 12
        else -> 99
    }

    private fun promoSummaryText(spec: LeagueRuleSpec): String = buildList {
        if (spec.autoPromoteCount > 0) add("صعود مباشر: ${spec.autoPromoteCount}")
        if (spec.hasPromotionPlayoff) add("ملحق صعود: ${spec.playoffStartPos}-${spec.playoffEndPos}")
        if (spec.autoRelegateCount > 0) add("هبوط مباشر: ${spec.autoRelegateCount}")
        if (spec.hasRelegationPlayoff) add("ملحق بقاء: ${spec.relegationPlayoffPos}")
        if (isEmpty()) add("${spec.expectedTeamCount} فريق")
    }.joinToString(" • ")

    private fun buildClubsForDivision(spec: LeagueRuleSpec): List<PlayableClubSeed> {
        val ccUpper = spec.countryCode.uppercase()
        // For top divisions, pull real curated clubs from ContinentalFormatEngine pools
        val continentPool = when (ConfederationGuard.confederationForCountryCode(spec.countryCode)) {
            Confederation.UEFA -> ContinentalFormatEngine.EUROPE_CLUBS
            Confederation.CAF -> ContinentalFormatEngine.AFRICA_CLUBS
            Confederation.AFC -> ContinentalFormatEngine.ASIA_CLUBS
            Confederation.CONMEBOL -> ContinentalFormatEngine.SOUTH_AMERICA_CLUBS
            Confederation.CONCACAF -> emptyList()
        }.filter { it.countryCode.equals(ccUpper, ignoreCase = true) }

        val seedPairs: List<Triple<String, Int, Int>> = when {
            spec.slug == "egy.1" -> {
                val real = continentPool.mapIndexed { i, e -> Triple(e.name, e.strength, -1) }
                val local = GameConstants.CLUBS.mapIndexed { idx, name ->
                    Triple(name, 75 - (idx % 4) * 3, idx)
                }
                (real + local).distinctBy { it.first }
            }
            spec.tier == 1 && continentPool.isNotEmpty() -> {
                continentPool.map { Triple(it.name, it.strength, -1) }
            }
            EXTRA_DIVISION_CLUBS.containsKey(spec.slug) -> {
                EXTRA_DIVISION_CLUBS.getValue(spec.slug).map { Triple(it.first, it.second, -1) }
            }
            else -> {
                val baseRating = (72 - (spec.tier - 1) * 7).coerceAtLeast(58)
                (1..8).map { i ->
                    val name = "نادي ${spec.countryNameAr} ${spec.tier}-$i"
                    Triple(name, (baseRating - (i - 1) * 1).coerceAtLeast(54), -1)
                }
            }
        }

        val scale = when {
            spec.tier == 1 && ccUpper in setOf("ENG", "ESP", "GER", "ITA", "FRA") -> 1.8
            spec.tier == 1 && ccUpper == "KSA" -> 1.5
            spec.tier == 1 -> 0.55
            else -> 0.25
        }

        return seedPairs.mapIndexed { idx, (name, rating, localIdx) ->
            val knownStadium = KNOWN_STADIUMS[name]
            val budget = ((rating - 50).coerceAtLeast(8) * scale * (if (rating >= 85) 2.1 else 1.0))
                .toInt()
                .coerceIn(3, 180)
            val (diffLabel, diffTier) = difficultyFor(rating, spec.tier)
            PlayableClubSeed(
                name = name,
                stadium = knownStadium ?: "ملعب $name (تقديري)",
                budgetMillions = budget,
                colorHex = GameConstants.CLUB_COLORS[idx % GameConstants.CLUB_COLORS.size],
                difficultyLabel = diffLabel,
                difficultyTier = diffTier,
                localClubIndex = localIdx,
                rating = rating,
                isStadiumEstimated = knownStadium == null,
            )
        }
    }

    private fun difficultyFor(rating: Int, tier: Int): Pair<String, Int> = when {
        rating >= 85 -> "سهل" to 1
        rating >= 78 && tier == 1 -> "متوازن" to 2
        tier >= 3 || rating < 66 -> "أسطوري" to 4
        else -> "صعب" to 3
    }
}
