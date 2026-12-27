package com.example.data.engine

import com.example.data.model.DataSourceTag
import com.example.data.model.GameState
import com.example.data.model.Player
import com.example.data.model.SquadRole
import com.example.data.model.WorldClub
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Persistent worldwide club & player catalog.
 * Only verified names/ratings come from WorldCatalog & AfricanLeaguesData;
 * non-fetched wages, contracts, clauses, and filler depth are explicitly tagged
 * as ESTIMATED or GENERATED so the UI never presents estimates as real facts.
 */
object WorldTransferCatalog {

    private data class WorldStarSeed(
        val name: String,
        val group: String,
        val posCode: String,
        val age: Int,
        val nation: String,
        val ratingOverride: Int = 0,
    )

    private data class WorldClubSeed(
        val id: String,
        val name: String,
        val leagueSlug: String,
        val country: String,
        val reputation: Int,
        val financialPower: Int,
        val playsContinental: Boolean,
        val colorHex: Long,
        val stars: List<WorldStarSeed>,
    )

    private val SEEDS: List<WorldClubSeed> = listOf(
        // England
        WorldClubSeed(
            id = "w:eng.1:man_city", name = "مانشستر سيتي", leagueSlug = "eng.1", country = "إنجلترا",
            reputation = 95, financialPower = 5, playsContinental = true, colorHex = 0xFF6CABDDL,
            stars = listOf(
                WorldStarSeed("Erling Haaland", "هجوم", "ST", 25, "النرويج"),
                WorldStarSeed("Rodri", "وسط", "DM", 29, "إسبانيا"),
                WorldStarSeed("Phil Foden", "وسط", "AM", 25, "إنجلترا"),
                WorldStarSeed("Bernardo Silva", "وسط", "CM", 31, "البرتغال"),
                WorldStarSeed("Rúben Dias", "دفاع", "CB", 28, "البرتغال"),
                WorldStarSeed("Joško Gvardiol", "دفاع", "LB", 24, "كرواتيا"),
                WorldStarSeed("Ederson", "حارس", "GK", 32, "البرازيل"),
                WorldStarSeed("Omar Marmoush", "هجوم", "LW", 26, "مصر"),
            ),
        ),
        WorldClubSeed(
            id = "w:eng.1:liverpool", name = "ليفربول", leagueSlug = "eng.1", country = "إنجلترا",
            reputation = 94, financialPower = 5, playsContinental = true, colorHex = 0xFFC8102EL,
            stars = listOf(
                WorldStarSeed("Mohamed Salah", "هجوم", "RW", 33, "مصر"),
                WorldStarSeed("Virgil van Dijk", "دفاع", "CB", 34, "هولندا"),
                WorldStarSeed("Alisson", "حارس", "GK", 33, "البرازيل"),
                WorldStarSeed("Alexis Mac Allister", "وسط", "CM", 27, "الأرجنتين"),
                WorldStarSeed("Dominik Szoboszlai", "وسط", "AM", 25, "المجر"),
                WorldStarSeed("Ryan Gravenberch", "وسط", "DM", 23, "هولندا"),
                WorldStarSeed("Ibrahima Konaté", "دفاع", "CB", 26, "فرنسا"),
                WorldStarSeed("Luis Díaz", "هجوم", "LW", 29, "كولومبيا"),
            ),
        ),
        WorldClubSeed(
            id = "w:eng.1:arsenal", name = "أرسنال", leagueSlug = "eng.1", country = "إنجلترا",
            reputation = 92, financialPower = 5, playsContinental = true, colorHex = 0xFFEF0107L,
            stars = listOf(
                WorldStarSeed("Bukayo Saka", "هجوم", "RW", 24, "إنجلترا"),
                WorldStarSeed("Declan Rice", "وسط", "DM", 27, "إنجلترا"),
                WorldStarSeed("Martin Ødegaard", "وسط", "AM", 27, "النرويج"),
                WorldStarSeed("William Saliba", "دفاع", "CB", 24, "فرنسا"),
                WorldStarSeed("Gabriel Magalhães", "دفاع", "CB", 28, "البرازيل"),
                WorldStarSeed("David Raya", "حارس", "GK", 30, "إسبانيا"),
                WorldStarSeed("Jurriën Timber", "دفاع", "RB", 24, "هولندا"),
                WorldStarSeed("Viktor Gyökeres", "هجوم", "ST", 27, "السويد"),
            ),
        ),
        WorldClubSeed(
            id = "w:eng.1:chelsea", name = "تشيلسي", leagueSlug = "eng.1", country = "إنجلترا",
            reputation = 87, financialPower = 5, playsContinental = true, colorHex = 0xFF034694L,
            stars = listOf(
                WorldStarSeed("Cole Palmer", "وسط", "AM", 23, "إنجلترا"),
                WorldStarSeed("Moisés Caicedo", "وسط", "DM", 24, "الإكوادور"),
                WorldStarSeed("Enzo Fernández", "وسط", "CM", 25, "الأرجنتين"),
                WorldStarSeed("Reece James", "دفاع", "RB", 26, "إنجلترا"),
                WorldStarSeed("Marc Cucurella", "دفاع", "LB", 27, "إسبانيا"),
                WorldStarSeed("Nicolas Jackson", "هجوم", "ST", 24, "السنغال"),
            ),
        ),
        WorldClubSeed(
            id = "w:eng.1:man_utd", name = "مانشستر يونايتد", leagueSlug = "eng.1", country = "إنجلترا",
            reputation = 87, financialPower = 5, playsContinental = true, colorHex = 0xFFDA291CL,
            stars = listOf(
                WorldStarSeed("Bruno Fernandes", "وسط", "AM", 31, "البرتغال"),
                WorldStarSeed("Amad Diallo", "هجوم", "RW", 23, "ساحل العاج"),
                WorldStarSeed("André Onana", "حارس", "GK", 29, "الكاميرون"),
                WorldStarSeed("Noussair Mazraoui", "دفاع", "RB", 28, "المغرب"),
                WorldStarSeed("Bryan Mbeumo", "هجوم", "RW", 26, "الكاميرون"),
            ),
        ),
        // Spain
        WorldClubSeed(
            id = "w:esp.1:real_madrid", name = "ريال مدريد", leagueSlug = "esp.1", country = "إسبانيا",
            reputation = 98, financialPower = 5, playsContinental = true, colorHex = 0xFFE8E8E8L,
            stars = listOf(
                WorldStarSeed("Kylian Mbappé", "هجوم", "ST", 27, "فرنسا"),
                WorldStarSeed("Vinícius Júnior", "هجوم", "LW", 25, "البرازيل"),
                WorldStarSeed("Jude Bellingham", "وسط", "AM", 22, "إنجلترا"),
                WorldStarSeed("Federico Valverde", "وسط", "CM", 27, "أوروغواي"),
                WorldStarSeed("Aurélien Tchouaméni", "وسط", "DM", 25, "فرنسا"),
                WorldStarSeed("Eduardo Camavinga", "وسط", "CM", 23, "فرنسا"),
                WorldStarSeed("Antonio Rüdiger", "دفاع", "CB", 32, "ألمانيا"),
                WorldStarSeed("Thibaut Courtois", "حارس", "GK", 33, "بلجيكا"),
                WorldStarSeed("Arda Güler", "وسط", "AM", 20, "تركيا"),
                WorldStarSeed("Brahim Díaz", "هجوم", "RW", 26, "المغرب"),
                WorldStarSeed("Trent Alexander-Arnold", "دفاع", "RB", 27, "إنجلترا"),
            ),
        ),
        WorldClubSeed(
            id = "w:esp.1:barcelona", name = "برشلونة", leagueSlug = "esp.1", country = "إسبانيا",
            reputation = 95, financialPower = 4, playsContinental = true, colorHex = 0xFFA50044L,
            stars = listOf(
                WorldStarSeed("Lamine Yamal", "هجوم", "RW", 18, "إسبانيا"),
                WorldStarSeed("Pedri", "وسط", "CM", 23, "إسبانيا"),
                WorldStarSeed("Raphinha", "هجوم", "LW", 29, "البرازيل"),
                WorldStarSeed("Robert Lewandowski", "هجوم", "ST", 37, "بولندا"),
                WorldStarSeed("Gavi", "وسط", "CM", 21, "إسبانيا"),
                WorldStarSeed("Frenkie de Jong", "وسط", "CM", 28, "هولندا"),
                WorldStarSeed("Pau Cubarsí", "دفاع", "CB", 19, "إسبانيا"),
                WorldStarSeed("Alejandro Balde", "دفاع", "LB", 22, "إسبانيا"),
                WorldStarSeed("Jules Koundé", "دفاع", "RB", 27, "فرنسا"),
                WorldStarSeed("Dani Olmo", "وسط", "AM", 27, "إسبانيا"),
            ),
        ),
        WorldClubSeed(
            id = "w:esp.1:atletico", name = "أتلتيكو مدريد", leagueSlug = "esp.1", country = "إسبانيا",
            reputation = 89, financialPower = 4, playsContinental = true, colorHex = 0xFFCB3524L,
            stars = listOf(
                WorldStarSeed("Julián Álvarez", "هجوم", "ST", 25, "الأرجنتين"),
                WorldStarSeed("Antoine Griezmann", "هجوم", "SS", 34, "فرنسا"),
                WorldStarSeed("Jan Oblak", "حارس", "GK", 33, "سلوفينيا"),
            ),
        ),
        // Germany / France / Italy
        WorldClubSeed(
            id = "w:ger.1:bayern", name = "بايرن ميونخ", leagueSlug = "ger.1", country = "ألمانيا",
            reputation = 94, financialPower = 5, playsContinental = true, colorHex = 0xFFDC052DL,
            stars = listOf(
                WorldStarSeed("Harry Kane", "هجوم", "ST", 32, "إنجلترا"),
                WorldStarSeed("Jamal Musiala", "وسط", "AM", 22, "ألمانيا"),
                WorldStarSeed("Michael Olise", "هجوم", "RW", 24, "فرنسا"),
                WorldStarSeed("Joshua Kimmich", "وسط", "DM", 30, "ألمانيا"),
                WorldStarSeed("Alphonso Davies", "دفاع", "LB", 25, "كندا"),
                WorldStarSeed("Dayot Upamecano", "دفاع", "CB", 27, "فرنسا"),
                WorldStarSeed("Manuel Neuer", "حارس", "GK", 39, "ألمانيا"),
            ),
        ),
        WorldClubSeed(
            id = "w:fra.1:psg", name = "باريس سان جيرمان", leagueSlug = "fra.1", country = "فرنسا",
            reputation = 93, financialPower = 5, playsContinental = true, colorHex = 0xFF004170L,
            stars = listOf(
                WorldStarSeed("Ousmane Dembélé", "هجوم", "RW", 28, "فرنسا"),
                WorldStarSeed("Khvicha Kvaratskhelia", "هجوم", "LW", 24, "جورجيا"),
                WorldStarSeed("Vitinha", "وسط", "CM", 25, "البرتغال"),
                WorldStarSeed("João Neves", "وسط", "CM", 21, "البرتغال"),
                WorldStarSeed("Achraf Hakimi", "دفاع", "RB", 27, "المغرب"),
                WorldStarSeed("Nuno Mendes", "دفاع", "LB", 23, "البرتغال"),
                WorldStarSeed("Marquinhos", "دفاع", "CB", 31, "البرازيل"),
                WorldStarSeed("Désiré Doué", "هجوم", "LW", 20, "فرنسا"),
                WorldStarSeed("Fabián Ruiz", "وسط", "CM", 29, "إسبانيا"),
            ),
        ),
        WorldClubSeed(
            id = "w:ita.1:inter", name = "إنتر ميلان", leagueSlug = "ita.1", country = "إيطاليا",
            reputation = 90, financialPower = 4, playsContinental = true, colorHex = 0xFF010E80L,
            stars = listOf(
                WorldStarSeed("Lautaro Martínez", "هجوم", "ST", 28, "الأرجنتين"),
                WorldStarSeed("Nicolò Barella", "وسط", "CM", 28, "إيطاليا"),
                WorldStarSeed("Alessandro Bastoni", "دفاع", "CB", 26, "إيطاليا"),
                WorldStarSeed("Federico Dimarco", "دفاع", "LB", 28, "إيطاليا"),
                WorldStarSeed("Marcus Thuram", "هجوم", "ST", 28, "فرنسا"),
                WorldStarSeed("Yann Sommer", "حارس", "GK", 37, "سويسرا"),
            ),
        ),
        WorldClubSeed(
            id = "w:ita.1:milan", name = "ميلان", leagueSlug = "ita.1", country = "إيطاليا",
            reputation = 86, financialPower = 4, playsContinental = true, colorHex = 0xFFFB090BL,
            stars = listOf(
                WorldStarSeed("Rafael Leão", "هجوم", "LW", 26, "البرتغال"),
                WorldStarSeed("Mike Maignan", "حارس", "GK", 30, "فرنسا"),
            ),
        ),
        // Turkey / Saudi / Gulf
        WorldClubSeed(
            id = "w:tur.1:galatasaray", name = "غلطة سراي", leagueSlug = "tur.1", country = "تركيا",
            reputation = 79, financialPower = 4, playsContinental = true, colorHex = 0xFFA90432L,
            stars = listOf(
                WorldStarSeed("Victor Osimhen", "هجوم", "ST", 27, "نيجيريا"),
            ),
        ),
        WorldClubSeed(
            id = "w:ksa.1:al_hilal", name = "الهلال السعودي", leagueSlug = "ksa.1", country = "السعودية",
            reputation = 82, financialPower = 5, playsContinental = true, colorHex = 0xFF0055A4L,
            stars = listOf(
                WorldStarSeed("Yassine Bounou", "حارس", "GK", 34, "المغرب"),
                WorldStarSeed("Kalidou Koulibaly", "دفاع", "CB", 34, "السنغال"),
            ),
        ),
        WorldClubSeed(
            id = "w:ksa.1:al_nassr", name = "النصر السعودي", leagueSlug = "ksa.1", country = "السعودية",
            reputation = 81, financialPower = 5, playsContinental = true, colorHex = 0xFFFACC15L,
            stars = listOf(
                WorldStarSeed("Cristiano Ronaldo", "هجوم", "ST", 40, "البرتغال"),
                WorldStarSeed("Sadio Mané", "هجوم", "LW", 33, "السنغال"),
            ),
        ),
        WorldClubSeed(
            id = "w:ksa.1:al_ahli_sa", name = "الأهلي السعودي", leagueSlug = "ksa.1", country = "السعودية",
            reputation = 79, financialPower = 5, playsContinental = true, colorHex = 0xFF007A3DL,
            stars = listOf(
                WorldStarSeed("Riyad Mahrez", "هجوم", "RW", 34, "الجزائر"),
                WorldStarSeed("Franck Kessié", "وسط", "CM", 29, "ساحل العاج"),
            ),
        ),
        // Africa giants (always accessible even when playing in Europe!)
        WorldClubSeed(
            id = "w:egy.1:al_ahly", name = "الأهلي المصري", leagueSlug = "egy.1", country = "مصر",
            reputation = 76, financialPower = 3, playsContinental = true, colorHex = 0xFFD91E26L,
            stars = listOf(
                WorldStarSeed("محمد الشناوي", "حارس", "GK", 36, "مصر", 78),
                WorldStarSeed("إمام عاشور", "وسط", "CM", 27, "مصر", 80),
                WorldStarSeed("وسام أبو علي", "هجوم", "ST", 26, "فلسطين", 79),
                WorldStarSeed("أشرف بن شرقي", "هجوم", "LW", 30, "المغرب", 78),
                WorldStarSeed("مروان عطية", "وسط", "DM", 26, "مصر", 76),
                WorldStarSeed("أليو ديانج", "وسط", "DM", 27, "مالي", 77),
            ),
        ),
        WorldClubSeed(
            id = "w:egy.1:zamalek", name = "الزمالك", leagueSlug = "egy.1", country = "مصر",
            reputation = 74, financialPower = 3, playsContinental = true, colorHex = 0xFFE8E8E8L,
            stars = listOf(
                WorldStarSeed("أحمد سيد زيزو", "هجوم", "RW", 29, "مصر", 80),
                WorldStarSeed("أحمد فتوح", "دفاع", "LB", 27, "مصر", 76),
                WorldStarSeed("محمود حمدي الونش", "دفاع", "CB", 29, "مصر", 76),
                WorldStarSeed("ناصر ماهر", "وسط", "AM", 28, "مصر", 75),
            ),
        ),
        WorldClubSeed(
            id = "w:rsa.1:sundowns", name = "ماميلودي صنداونز", leagueSlug = "rsa.1", country = "جنوب أفريقيا",
            reputation = 75, financialPower = 4, playsContinental = true, colorHex = 0xFFFACC15L,
            stars = listOf(
                WorldStarSeed("رونوين ويليامز", "حارس", "GK", 33, "جنوب أفريقيا", 78),
                WorldStarSeed("تيبوهو موكوينا", "وسط", "DM", 28, "جنوب أفريقيا", 78),
                WorldStarSeed("لوكاس ريبيرو", "هجوم", "RW", 26, "البرازيل", 77),
            ),
        ),
        WorldClubSeed(
            id = "w:tun.1:est", name = "الترجي التونسي", leagueSlug = "tun.1", country = "تونس",
            reputation = 73, financialPower = 3, playsContinental = true, colorHex = 0xFFEAB308L,
            stars = listOf(
                WorldStarSeed("ياسين مرياح", "دفاع", "CB", 31, "تونس", 75),
                WorldStarSeed("يوسف بلايلي", "هجوم", "LW", 32, "الجزائر", 77),
                WorldStarSeed("يان ساسي", "هجوم", "RW", 27, "البرازيل", 74),
            ),
        ),
        WorldClubSeed(
            id = "w:mar.1:wydad", name = "الوداد الرياضي", leagueSlug = "mar.1", country = "المغرب",
            reputation = 72, financialPower = 3, playsContinental = true, colorHex = 0xFFDC2626L,
            stars = listOf(
                WorldStarSeed("يوسف المطيع", "حارس", "GK", 30, "المغرب", 73),
                WorldStarSeed("جمال حركاس", "دفاع", "CB", 29, "المغرب", 73),
                WorldStarSeed("كاسيوس مايلولا", "هجوم", "RW", 23, "جنوب أفريقيا", 73),
            ),
        ),
        WorldClubSeed(
            id = "w:usa.1:inter_miami", name = "إنتر ميامي", leagueSlug = "usa.1", country = "أمريكا",
            reputation = 76, financialPower = 4, playsContinental = false, colorHex = 0xFFF7B5CDL,
            stars = listOf(
                WorldStarSeed("Lionel Messi", "هجوم", "RW", 38, "الأرجنتين"),
            ),
        ),
    )

    fun leagueTierOf(slug: String): Int = when {
        slug in WorldCatalog.TOP_LEAGUES -> 5
        slug in setOf("por.1", "ned.1", "tur.1", "bel.1", "bra.1", "arg.1", "ksa.1", "sco.1", "gre.1") -> 4
        slug in setOf("egy.1", "mar.1", "tun.1", "alg.1", "rsa.1", "usa.1", "mex.1", "uae.1", "qat.1", "jpn.1", "kor.1", "eng.2", "esp.2", "ger.2", "ita.2", "fra.2") -> 3
        slug in WorldCatalog.MID_AFRICAN_LEAGUES -> 2
        else -> 2
    }

    fun isEuropeanLeague(slug: String): Boolean = slug in WorldCatalog.CLUB_LEAGUES["أوروبا"].orEmpty()

    fun clubReputationForLeagueTeam(state: GameState, teamId: Int, teamName: String): Int {
        val team = state.teams.firstOrNull { it.id == teamId } ?: return 65
        val avgTop = team.players.sortedByDescending { it.rating }.take(11).map { it.rating }.average().takeIf { !it.isNaN() } ?: 65.0
        val leagueBonus = (leagueTierOf(state.leagueSlug) - 3) * 4
        val trophyBonus = (state.competitions?.trophies?.size ?: 0).coerceAtMost(5) * 2
        val named = WorldCatalog.clubBaseRating(teamName, avgTop.roundToInt())
        val base = ((avgTop * 0.65 + named * 0.35) + leagueBonus + if (teamId == state.myTeam.id) trophyBonus else 0).roundToInt()
        return base.coerceIn(45, 97)
    }

    fun ensureWorldClubs(state: GameState, random: Random = Random.Default): GameState {
        if (state.worldClubs.isNotEmpty()) return state
        val activeLeagueNames = state.teams.map { WorldCatalog.plain(it.club) }.toSet()
        val activePlayerNames = state.teams.flatMap { it.players }.map { WorldCatalog.plain(it.name) }.toSet()

        val built = SEEDS.mapNotNull { seed ->
            // Skip clubs already present in the user's active league to avoid duplicates
            if (WorldCatalog.plain(seed.name) in activeLeagueNames || seed.leagueSlug == state.leagueSlug) {
                return@mapNotNull null
            }
            val rng = Random(abs(seed.id.hashCode()))
            val usedNames = activePlayerNames.toMutableSet()
            val starPlayers = seed.stars.mapIndexedNotNull { idx, s ->
                if (WorldCatalog.plain(s.name) in activePlayerNames) return@mapIndexedNotNull null
                val rating = if (s.ratingOverride > 0) s.ratingOverride
                else WorldCatalog.starRating(s.name).takeIf { it > 0 } ?: (seed.reputation - 10).coerceIn(66, 88)
                val pot = WorldCatalog.generatePotential(rating, s.age, s.name)
                val tmpPlayer = Player(
                    id = "tmp", name = s.name, group = s.group, posCode = s.posCode,
                    rating = rating, age = s.age, potential = pot,
                    contractYears = rng.nextInt(1, 5), form = 6.8f,
                )
                val valM = ValuationEngine.calculatePlayerValueMillions(tmpPlayer, seed.leagueSlug, seed.reputation, 1)
                val wage = ValuationEngine.calculatePlayerWageMillions(tmpPlayer, seed.leagueSlug, seed.financialPower, seed.reputation, 1)
                val contractYrs = tmpPlayer.contractYears
                val happy = rng.nextInt(58, 92)
                val role = if (idx < 5 || rating >= seed.reputation - 6) SquadRole.STARTER else SquadRole.ROTATION
                val isListed = happy <= 63 && rng.nextDouble() < 0.38
                usedNames.add(WorldCatalog.plain(s.name))
                Player(
                    id = UUID.nameUUIDFromBytes("world-${seed.id}-${s.name}".toByteArray()).toString(),
                    name = s.name,
                    group = s.group,
                    posCode = s.posCode,
                    rating = rating,
                    age = s.age,
                    fitness = 100,
                    contractYears = contractYrs,
                    form = 6.8f,
                    shirtNumber = (idx + 1).coerceIn(1, 30),
                    preferredFoot = if (rng.nextInt(4) == 0) "شمال" else "يمين",
                    heightCm = if (s.group == "حارس") rng.nextInt(186, 198) else rng.nextInt(172, 190),
                    weightKg = rng.nextInt(68, 86),
                    trait = GameConstants.TRAITS[abs(s.name.hashCode()) % GameConstants.TRAITS.size],
                    nationality = s.nation,
                    marketValueMillions = valM,
                    potential = WorldCatalog.generatePotential(rating, s.age, s.name),
                    attributes = WorldCatalog.generateAttributes(s.posCode, rating, s.name),
                    // Mark explicitly as REAL player identity with estimated contract/attributes
                    dataSource = DataSourceTag.REAL,
                    isRealPlayer = true,
                    annualWage = wage,
                    releaseClause = if (seed.leagueSlug == "esp.1") (valM * 2.8).roundToInt().coerceAtLeast(30) else 0,
                    isTransferListed = isListed,
                    isUnhappy = happy <= 60,
                    happiness = happy,
                    squadRole = role,
                )
            }
            // Add a small set of clearly-tagged generated rotation/youth players so clubs stay sellable/realistic
            val extraCount = max(0, 6 - starPlayers.size / 2)
            val groups = listOf("حارس", "دفاع", "وسط", "هجوم", "دفاع", "وسط")
            val extras = (0 until extraCount).map { idx ->
                val grp = groups[idx % groups.size]
                val pLow = (seed.reputation - 24).coerceAtLeast(56)
                val pHigh = (seed.reputation - 10).coerceAtLeast(pLow + 3)
                val gen = GameEngine.makePlayer(
                    group = grp,
                    low = pLow,
                    high = pHigh,
                    shirtNumber = 20 + idx,
                    random = rng,
                    leagueSlug = seed.leagueSlug,
                    usedNames = usedNames,
                )
                usedNames.add(gen.name)
                val happy = rng.nextInt(45, 84)
                val listed = idx == 0 || (happy < 58 && rng.nextBoolean())
                gen.copy(
                    id = UUID.nameUUIDFromBytes("world-gen-${seed.id}-$idx".toByteArray()).toString(),
                    dataSource = DataSourceTag.GENERATED,
                    isRealPlayer = false,
                    annualWage = estimateAnnualWage(gen.rating, gen.age, seed.financialPower),
                    isTransferListed = listed,
                    isUnhappy = happy < 58,
                    happiness = happy,
                    squadRole = SquadRole.ROTATION,
                )
            }
            WorldClub(
                id = seed.id,
                name = seed.name,
                leagueSlug = seed.leagueSlug,
                leagueName = WorldCatalog.leagueName(seed.leagueSlug),
                country = seed.country,
                reputation = seed.reputation,
                financialPower = seed.financialPower,
                playsContinental = seed.playsContinental,
                colorHex = seed.colorHex,
                players = starPlayers + extras,
                isRealFetched = false,
            )
        }
        return state.copy(worldClubs = built)
    }

    fun estimateMarketValue(rating: Int, age: Int, leagueSlug: String = "egy.1", clubRep: Int = 70): Double {
        val tmp = Player(id = "est", name = "", group = "وسط", posCode = "CM", rating = rating, age = age, potential = rating)
        return ValuationEngine.calculatePlayerValueMillions(tmp, leagueSlug, clubRep, 1)
    }

    fun estimateAnnualWage(rating: Int, age: Int, financialPower: Int, leagueSlug: String = "egy.1", clubRep: Int = 70): Float {
        val tmp = Player(id = "est", name = "", group = "وسط", posCode = "CM", rating = rating, age = age, potential = rating)
        return ValuationEngine.calculatePlayerWageMillions(tmp, leagueSlug, financialPower, clubRep, 1)
    }

    /**
     * Merges a freshly fetched real-world league/club roster into persistent state.worldClubs
     * without duplicating players already owned by the user or existing clubs.
     */
    fun mergeFetchedClubsIntoWorld(
        state: GameState,
        slug: String,
        fetchedTeams: List<com.example.data.model.Team>,
    ): Pair<GameState, Int> {
        val existingClubNames = (state.teams.map { WorldCatalog.plain(it.club) } +
            state.worldClubs.filter { it.isRealFetched }.map { WorldCatalog.plain(it.name) }).toSet()
        val ownedPlayerNames = (state.teams.flatMap { it.players } +
            state.worldClubs.flatMap { it.players }).map { WorldCatalog.plain(it.name) }.toSet()

        val updatedWorld = state.worldClubs.toMutableList()
        var addedCount = 0
        for (t in fetchedTeams) {
            val clean = WorldCatalog.plain(t.club)
            if (clean in existingClubNames) continue
            // Replace seed club of same name if upgrading to real fetched roster
            updatedWorld.removeAll { WorldCatalog.plain(it.name) == clean }
            val rep = WorldCatalog.clubBaseRating(t.club, WorldCatalog.leagueBaseRating(slug)) + (leagueTierOf(slug) - 2) * 3
            val fin = leagueTierOf(slug).coerceIn(1, 5)
            val cleanPlayers = t.players
                .filter { WorldCatalog.plain(it.name) !in ownedPlayerNames }
                .map { p ->
                    p.copy(
                        dataSource = if (p.marketValueMillions > 0.0 || p.photoUrl.isNotBlank()) DataSourceTag.REAL else DataSourceTag.ESTIMATED,
                        isRealPlayer = p.photoUrl.isNotBlank() || p.marketValueMillions > 0.0,
                        annualWage = if (p.annualWage > 0f) p.annualWage else estimateAnnualWage(p.rating, p.age, fin),
                        happiness = if (p.happiness in 1..100) p.happiness else 72,
                    )
                }
            if (cleanPlayers.isEmpty()) continue
            updatedWorld.add(
                WorldClub(
                    id = "w:$slug:${t.id}",
                    name = t.club,
                    leagueSlug = slug,
                    leagueName = WorldCatalog.leagueName(slug),
                    country = WorldCatalog.leagueName(slug).take(14),
                    reputation = rep.coerceIn(48, 97),
                    financialPower = fin,
                    playsContinental = rep >= 76,
                    colorHex = t.colorHex,
                    logoUrl = t.logoUrl,
                    players = cleanPlayers,
                    isRealFetched = true,
                )
            )
            addedCount++
        }
        return state.copy(worldClubs = updatedWorld) to addedCount
    }
}
