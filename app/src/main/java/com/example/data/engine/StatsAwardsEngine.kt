package com.example.data.engine

import com.example.data.model.GameState
import com.example.data.model.HallOfFameEntry
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.LiveMatchSession
import com.example.data.model.MonthlyAwardEntry
import com.example.data.model.PlayerCompStats
import com.example.data.model.SeasonAward
import com.example.data.model.StatsAwardsState
import com.example.data.model.StatsMetric
import com.example.data.model.TeamOfSeasonSlot
import com.example.data.model.WorldAwardCategory
import com.example.data.model.WorldAwardCeremonyResult
import com.example.data.model.WorldAwardNominee
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

object StatsAwardsEngine {

    const val COMP_LEAGUE = "الدوري"
    const val COMP_CUP = "الكأس"
    const val COMP_CONTINENTAL = "قاري"

    fun ensureInitial(state: GameState): GameState {
        if (state.statsAwards != null) return state
        return state.copy(statsAwards = StatsAwardsState())
    }

    fun recordMatchStats(
        state: GameState,
        session: LiveMatchSession,
        myScored: Int,
        myAgainst: Int,
        roundCompleted: Int,
        random: Random = Random.Default,
    ): Pair<GameState, List<String>> {
        val ensured = ensureInitial(state)
        val sa = ensured.statsAwards ?: return ensured to emptyList()
        val myClub = ensured.myTeam.club
        val compName = when {
            session.homeTeamId == -1 || session.awayTeamId == -1 -> COMP_CUP
            else -> COMP_LEAGUE
        }
        val cleanSheet = myAgainst == 0
        val mySaves = max(1, (session.oppLivePlayers.sumOf { it.shots } - myAgainst).coerceIn(0, 9))
        val statsMap = sa.playerStats.associateBy { "${it.playerId}|${it.competition}" }.toMutableMap()

        var matchGoalsAdded = 0
        var matchAssistsAdded = 0

        // 1) Record detailed stats for my team players who featured
        session.ratings.forEach { pmr ->
            val playerRef = ensured.myTeam.players.firstOrNull { it.id == pmr.playerId }
            val key = "${pmr.playerId}|$compName"
            val old = statsMap[key] ?: PlayerCompStats(
                playerId = pmr.playerId,
                playerName = pmr.name,
                clubName = myClub,
                posCode = pmr.posCode,
                isMine = true,
                competition = compName,
                age = playerRef?.age ?: 24,
            )
            val isGk = pmr.posCode == "GK"
            val isDef = pmr.posCode in listOf("CB", "RB", "LB", "RWB", "LWB")
            val isAttOrMid = !isGk && !isDef
            val chances = when {
                isGk -> 0
                isAttOrMid -> ((pmr.rating - 5.8f) * 1.4f).toInt().coerceIn(0, 5)
                else -> if (random.nextDouble() < 0.25) 1 else 0
            }
            val assistGain = if (!isGk && myScored > 0 && pmr.goalsScored == 0 && pmr.rating >= 6.8f && random.nextDouble() < 0.26) 1 else 0
            matchGoalsAdded += pmr.goalsScored
            matchAssistsAdded += assistGain

            statsMap[key] = old.copy(
                age = playerRef?.age ?: old.age,
                appearances = old.appearances + 1,
                minutes = old.minutes + pmr.minutesPlayed.coerceAtLeast(10),
                goals = old.goals + pmr.goalsScored,
                assists = old.assists + assistGain,
                chancesCreated = old.chancesCreated + chances,
                cleanSheets = old.cleanSheets + if (cleanSheet && (isGk || isDef)) 1 else 0,
                saves = old.saves + if (isGk) mySaves else 0,
                yellowCards = old.yellowCards + pmr.yellowCards,
                redCards = old.redCards + if (pmr.redCard) 1 else 0,
                ratingSum = old.ratingSum + pmr.rating,
                ratingCount = old.ratingCount + 1,
            )
        }

        // 2) Keep AI clubs' top performers updated so awards/shortlists feel alive
        ensured.teams.filter { it.id != ensured.myTeam.id }.forEach { aiTeam ->
            val topSt = aiTeam.players.filter { it.group == "هجوم" || it.group == "وسط" }
                .maxByOrNull { it.goals * 3 + it.rating } ?: return@forEach
            val gk = aiTeam.players.firstOrNull { it.posCode == "GK" }
            val key = "${topSt.id}|$COMP_LEAGUE"
            val old = statsMap[key] ?: PlayerCompStats(
                playerId = topSt.id,
                playerName = topSt.name,
                clubName = aiTeam.club,
                posCode = topSt.posCode,
                isMine = false,
                competition = COMP_LEAGUE,
                age = topSt.age,
            )
            val newGoals = max(old.goals, topSt.goals)
            val assistBump = if (random.nextDouble() < 0.30) 1 else 0
            val chanceBump = random.nextInt(1, 3)
            val matchRat = (6.3f + (topSt.rating - 68) * 0.03f + random.nextFloat() * 0.9f).coerceIn(5.8f, 8.8f)
            statsMap[key] = old.copy(
                appearances = max(old.appearances + 1, aiTeam.played),
                minutes = old.minutes + 82,
                goals = newGoals,
                assists = old.assists + assistBump,
                chancesCreated = old.chancesCreated + chanceBump,
                yellowCards = max(old.yellowCards, topSt.yellowCards),
                ratingSum = old.ratingSum + matchRat,
                ratingCount = old.ratingCount + 1,
            )
            if (gk != null) {
                val gkKey = "${gk.id}|$COMP_LEAGUE"
                val oldGk = statsMap[gkKey] ?: PlayerCompStats(
                    playerId = gk.id,
                    playerName = gk.name,
                    clubName = aiTeam.club,
                    posCode = "GK",
                    isMine = false,
                    competition = COMP_LEAGUE,
                    age = gk.age,
                )
                val gkClean = if (random.nextDouble() < 0.28) 1 else 0
                val gkRat = (6.2f + (gk.rating - 68) * 0.025f + if (gkClean > 0) 0.5f else 0f + random.nextFloat() * 0.6f).coerceIn(5.7f, 8.6f)
                statsMap[gkKey] = oldGk.copy(
                    appearances = max(oldGk.appearances + 1, aiTeam.played),
                    minutes = oldGk.minutes + 90,
                    cleanSheets = oldGk.cleanSheets + gkClean,
                    saves = oldGk.saves + random.nextInt(2, 6),
                    ratingSum = oldGk.ratingSum + gkRat,
                    ratingCount = oldGk.ratingCount + 1,
                )
            }
        }

        // Trim list to keep saves fast & compact (keep all mine + top 120 overall)
        val allStats = statsMap.values.toList()
        val compactStats = (
            allStats.filter { it.isMine } +
                allStats.filterNot { it.isMine }
                    .sortedByDescending { it.goals * 4 + it.assists * 3 + it.cleanSheets * 3 + it.saves + (it.avgRating * 2).toInt() }
                    .take(120)
            ).distinctBy { "${it.playerId}|${it.competition}" }

        // 3) Monthly Awards every 4 rounds
        val news = mutableListOf<String>()
        val newInbox = mutableListOf<InboxMessage>()
        val monthlyList = sa.monthlyAwards.toMutableList()
        var lastAwardRound = sa.lastMonthAwardRound

        if (roundCompleted > 0 && roundCompleted >= lastAwardRound + 4) {
            val monthIndex = ((roundCompleted - 1) / 4) + 1
            val generated = buildMonthlyAwards(ensured.copy(statsAwards = sa.copy(playerStats = compactStats)), monthIndex)
            monthlyList.addAll(0, generated)
            lastAwardRound = roundCompleted
            val potm = generated.firstOrNull()
            if (potm != null) {
                val msg = "جوائز الشهر $monthIndex: لاعب الشهر ${potm.winnerName} (${potm.clubName})"
                news.add(msg)
                newInbox.add(
                    InboxMessage(
                        id = "motm_${ensured.season}_$monthIndex",
                        sender = "رابطة الدوري",
                        title = "إعلان جوائز الشهر $monthIndex",
                        body = generated.joinToString("\n") { "• ${it.awardTitle}: ${it.winnerName} (${it.clubName}) — ${it.detail}" },
                        category = InboxCategory.NEWS,
                        day = ensured.currentDay,
                        season = ensured.season,
                        isRead = false,
                    )
                )
            }
        }

        val updatedSa = sa.copy(
            playerStats = compactStats,
            monthlyAwards = monthlyList.take(40),
            lastMonthAwardRound = lastAwardRound,
            allTimeCareerGoals = sa.allTimeCareerGoals + matchGoalsAdded,
            allTimeCareerAssists = sa.allTimeCareerAssists + matchAssistsAdded,
            allTimeCareerMatches = sa.allTimeCareerMatches + 1,
        )
        return ensured.copy(
            statsAwards = updatedSa,
            inbox = (newInbox + ensured.inbox).take(40),
        ) to news
    }

    private fun buildMonthlyAwards(state: GameState, monthIndex: Int): List<MonthlyAwardEntry> {
        val leagueStats = state.statsAwards?.playerStats.orEmpty().filter { it.competition == COMP_LEAGUE }
        val potm = leagueStats.maxByOrNull { it.avgRating * 10 + it.goalContributions * 2 }
        val gk = leagueStats.filter { it.posCode == "GK" }.maxByOrNull { it.cleanSheets * 3 + it.saves + it.avgRating * 4 }
        val young = leagueStats.filter { it.age <= 22 }.maxByOrNull { it.avgRating * 10 + it.goalContributions * 2 }
        val leaderClub = GameEngine.standings(state).firstOrNull()
        val mgrName = if (leaderClub?.id == state.myTeam.id) state.coachName else "مدرب ${leaderClub?.club ?: state.myTeam.club}"

        return listOfNotNull(
            potm?.let {
                MonthlyAwardEntry(monthIndex, state.season, state.leagueName, "لاعب الشهر", it.playerName, it.clubName, "تقييم ${String.format("%.1f", it.avgRating)} • ${it.goalContributions} مساهمة")
            },
            gk?.let {
                MonthlyAwardEntry(monthIndex, state.season, state.leagueName, "حارس الشهر", it.playerName, it.clubName, "${it.cleanSheets} شباك نظيفة • ${it.saves} تصدي")
            },
            young?.let {
                MonthlyAwardEntry(monthIndex, state.season, state.leagueName, "أفضل شاب بالشهر", it.playerName, it.clubName, "عمر ${it.age} • تقييم ${String.format("%.1f", it.avgRating)}")
            },
            MonthlyAwardEntry(monthIndex, state.season, state.leagueName, "مدرب الشهر", mgrName, leaderClub?.club ?: state.myTeam.club, "صدارة الترتيب (${leaderClub?.points ?: 0} نقطة)"),
        )
    }

    fun leaderboard(
        state: GameState,
        metric: StatsMetric,
        competitionFilter: String? = null,
        onlyMine: Boolean = false,
        limit: Int = 25,
    ): List<PlayerCompStats> {
        val raw = state.statsAwards?.playerStats.orEmpty()
            .filter { (!onlyMine || it.isMine) && (competitionFilter == null || it.competition == competitionFilter) }
        val sorted = when (metric) {
            StatsMetric.GOALS -> raw.sortedByDescending { it.goals }
            StatsMetric.ASSISTS -> raw.sortedByDescending { it.assists }
            StatsMetric.CONTRIBUTIONS -> raw.sortedByDescending { it.goalContributions }
            StatsMetric.CHANCES -> raw.sortedByDescending { it.chancesCreated }
            StatsMetric.CLEAN_SHEETS -> raw.sortedByDescending { it.cleanSheets }
            StatsMetric.SAVES -> raw.sortedByDescending { it.saves }
            StatsMetric.RATING -> raw.sortedByDescending { it.avgRating }
            StatsMetric.MINUTES -> raw.sortedByDescending { it.minutes }
            StatsMetric.APPEARANCES -> raw.sortedByDescending { it.appearances }
            StatsMetric.CARDS -> raw.sortedByDescending { it.yellowCards + it.redCards * 3 }
        }
        return sorted.take(limit)
    }

    fun computeLeagueSeasonAwards(state: GameState, myPos: Int): Pair<List<SeasonAward>, List<TeamOfSeasonSlot>> {
        val pool = state.statsAwards?.playerStats.orEmpty().ifEmpty {
            state.teams.flatMap { t ->
                t.players.map { p ->
                    PlayerCompStats(
                        playerId = p.id,
                        playerName = p.name,
                        clubName = t.club,
                        posCode = p.posCode,
                        isMine = t.id == state.myTeam.id,
                        competition = COMP_LEAGUE,
                        age = p.age,
                        appearances = t.played,
                        minutes = p.minutesPlayed,
                        goals = p.goals,
                        yellowCards = p.yellowCards,
                        ratingSum = p.form,
                        ratingCount = 1,
                    )
                }
            }
        }
        val ranked = GameEngine.standings(state)
        val champ = ranked.firstOrNull()?.club ?: state.myTeam.club
        val bestPlayer = pool.maxByOrNull { it.avgRating * 10 + it.goalContributions * 2.5f }
        val bestGk = pool.filter { it.posCode == "GK" }.maxByOrNull { it.cleanSheets * 3 + it.saves + it.avgRating * 4 }
        val bestYoung = pool.filter { it.age <= 22 }.maxByOrNull { it.avgRating * 10 + it.goalContributions * 2f }
        val topScorer = pool.maxByOrNull { it.goals }
        val playmaker = pool.maxByOrNull { it.assists * 10 + it.chancesCreated }
        val mostContrib = pool.maxByOrNull { it.goalContributions }

        val awards = listOf(
            SeasonAward("أفضل لاعب بالدوري", bestPlayer?.playerName ?: "-", "${bestPlayer?.clubName ?: ""} • تقييم ${String.format("%.1f", bestPlayer?.avgRating ?: 6.5f)}"),
            SeasonAward("أفضل حارس بالدوري", bestGk?.playerName ?: "-", "${bestGk?.cleanSheets ?: 0} شباك نظيفة • ${bestGk?.saves ?: 0} تصدي"),
            SeasonAward("أفضل لاعب شاب", bestYoung?.playerName ?: "-", "عمر ${bestYoung?.age ?: 21} • موسم ${state.season}"),
            SeasonAward("مدرب الموسم", if (myPos <= 2) state.coachName else "مدرب $champ", "المركز $myPos • موسم ${state.season}"),
            SeasonAward("هدّاف الدوري", topScorer?.playerName ?: "-", "${topScorer?.goals ?: 0} هدف"),
            SeasonAward("أفضل صانع ألعاب", playmaker?.playerName ?: "-", "${playmaker?.assists ?: 0} صناعة • ${playmaker?.chancesCreated ?: 0} فرصة"),
            SeasonAward("الأكثر مساهمة بالأهداف", mostContrib?.playerName ?: "-", "${mostContrib?.goalContributions ?: 0} مساهمة"),
        )

        // Team of the Season (1 GK, 4 DEF, 3 MID, 3 FWD)
        val gkSlot = pool.filter { it.posCode == "GK" }.sortedByDescending { it.avgRating * 10 + it.cleanSheets * 3 }.take(1)
        val defSlots = pool.filter { it.posCode in listOf("CB", "RB", "LB", "RWB", "LWB") }
            .sortedByDescending { it.avgRating * 10 + it.cleanSheets * 2 }.take(4)
        val midSlots = pool.filter { it.posCode in listOf("DM", "CM", "AM", "RM", "LM") }
            .sortedByDescending { it.avgRating * 10 + it.assists * 3 + it.chancesCreated }.take(3)
        val fwdSlots = pool.filter { it.posCode in listOf("ST", "CF", "SS", "RW", "LW") }
            .sortedByDescending { it.goals * 4 + it.assists * 2 + it.avgRating * 5 }.take(3)

        val tots = (gkSlot + defSlots + midSlots + fwdSlots).map { p ->
            TeamOfSeasonSlot(
                posCode = p.posCode,
                playerName = p.playerName,
                clubName = p.clubName,
                avgRating = p.avgRating,
                statLine = if (p.posCode == "GK") "${p.cleanSheets} نظيفة / ${p.saves} تصدي" else "${p.goals} هدف / ${p.assists} صناعة",
            )
        }
        return awards to tots
    }

    fun computeContinentalAwards(state: GameState): List<SeasonAward> {
        val contName = state.competitions?.continental?.tournamentName ?: "البطولة القارية"
        val contChamp = state.competitions?.continental?.championName?.ifBlank { state.myTeam.club } ?: state.myTeam.club
        val topPool = state.statsAwards?.playerStats.orEmpty().sortedByDescending { it.goals * 3 + it.assists * 2 + it.avgRating * 4 }
        val mvp = topPool.firstOrNull()
        val scorer = topPool.maxByOrNull { it.goals }
        return listOf(
            SeasonAward("أفضل لاعب في $contName", mvp?.playerName ?: "-", "البطل: $contChamp"),
            SeasonAward("هدّاف $contName", scorer?.playerName ?: "-", "${scorer?.goals ?: 0} هدف • موسم ${state.season}"),
            SeasonAward("جائزة اللعب الدولي", state.competitions?.nationalTeam?.calledUpNames?.firstOrNull() ?: (mvp?.playerName ?: "-"), "منتخب ${state.competitions?.nationalTeam?.nationName ?: "وطني"}"),
        )
    }

    fun runWorldAwardsCeremony(
        state: GameState,
        myPos: Int,
        random: Random = Random.Default,
    ): List<WorldAwardCeremonyResult> {
        val pool = state.statsAwards?.playerStats.orEmpty()
        val myTrophies = state.careerBoard?.trophies?.count { it.season == state.season } ?: 0
        val trophyBonus = myTrophies * 12f

        // Blend active league/career candidates with world-class catalog stars so Ballon d'Or feels realistic
        val worldStars = state.worldClubs.flatMap { wc ->
            wc.players.sortedByDescending { it.rating }.take(2).map { p ->
                PlayerCompStats(
                    playerId = p.id,
                    playerName = p.name,
                    clubName = wc.name,
                    posCode = p.posCode,
                    isMine = false,
                    age = p.age,
                    goals = ((p.rating - 68).coerceAtLeast(1) * 1.4).toInt(),
                    assists = ((p.rating - 70).coerceAtLeast(1) * 0.7).toInt(),
                    cleanSheets = if (p.posCode == "GK") 14 else 0,
                    saves = if (p.posCode == "GK") 78 else 0,
                    ratingSum = (6.8f + (p.rating - 72) * 0.08f).coerceIn(6.5f, 8.9f),
                    ratingCount = 1,
                )
            }
        }
        val combined = (pool + worldStars).distinctBy { "${it.playerName}|${it.clubName}" }

        fun makeResult(
            cat: WorldAwardCategory,
            candidates: List<Triple<String, String, Float>>,
            reasonBuilder: (String, Float) -> String,
        ): WorldAwardCeremonyResult {
            val ranked = candidates.sortedByDescending { it.third }.take(5)
            val totalScore = ranked.sumOf { it.third.toDouble().coerceAtLeast(1.0) }.toFloat().coerceAtLeast(1f)
            val nominees = ranked.map { (name, club, sc) ->
                WorldAwardNominee(
                    name = name,
                    clubName = club,
                    score = sc,
                    votesPct = ((sc / totalScore) * 100f).roundToInt().coerceIn(5, 78),
                    reason = reasonBuilder(club, sc),
                )
            }
            val winner = nominees.firstOrNull()
            return WorldAwardCeremonyResult(
                season = state.season,
                category = cat,
                winnerName = winner?.name ?: "-",
                clubName = winner?.clubName ?: "-",
                winnerScore = winner?.score ?: 0f,
                shortlist = nominees,
                note = "تصويت النقاد والمدربين لموسم ${state.season} (تقييم الأداء + البطولات)",
            )
        }

        val ballon = makeResult(
            WorldAwardCategory.BALLON_DOR,
            combined.map {
                val tBonus = if (it.isMine) trophyBonus else random.nextFloat() * 14f
                Triple(it.playerName, it.clubName, it.avgRating * 10f + it.goals * 2.1f + it.assists * 1.6f + tBonus)
            },
        ) { club, sc -> "$club • نقاط تصويت ${sc.roundToInt()}" }

        val kopa = makeResult(
            WorldAwardCategory.KOPA,
            combined.filter { it.age <= 21 }.ifEmpty { combined.sortedBy { it.age }.take(5) }.map {
                Triple(it.playerName, it.clubName, it.avgRating * 10f + it.goalContributions * 2.4f + if (it.isMine) trophyBonus * 0.5f else 0f)
            },
        ) { club, sc -> "موهبة صاعدة في $club • ${sc.roundToInt()} نقطة" }

        val yashin = makeResult(
            WorldAwardCategory.YASHIN,
            combined.filter { it.posCode == "GK" }.ifEmpty { combined.take(5) }.map {
                Triple(it.playerName, it.clubName, it.cleanSheets * 3.2f + it.saves * 0.45f + it.avgRating * 8f)
            },
        ) { club, sc -> "حراسة $club • ${sc.roundToInt()} نقطة" }

        val fifaBest = makeResult(
            WorldAwardCategory.FIFA_BEST,
            combined.map {
                Triple(it.playerName, it.clubName, it.avgRating * 11f + it.goalContributions * 2f + if (it.isMine) trophyBonus * 1.1f else random.nextFloat() * 12f)
            },
        ) { club, sc -> "أفضل أداء عالمي مع $club (${sc.roundToInt()})" }

        val puskas = makeResult(
            WorldAwardCategory.PUSKAS,
            combined.filter { it.goals > 0 }.ifEmpty { combined.take(5) }.shuffled(random).take(5).map {
                val styleScore = 60f + it.goals * 1.5f + random.nextFloat() * 25f
                Triple(it.playerName, it.clubName, styleScore)
            },
        ) { club, _ -> "هدف استعراضي مذهل بقميص $club" }

        val clubCandidates = (
            state.teams.map { Triple(it.club, state.leagueName, it.points * 1.4f + (if (it.id == state.myTeam.id) trophyBonus else 0f)) } +
                state.worldClubs.take(6).map { Triple(it.name, it.leagueName, it.reputation.toFloat() * 1.25f) }
            )
        val bestClub = makeResult(WorldAwardCategory.BEST_CLUB, clubCandidates) { lg, sc -> "$lg • ${sc.roundToInt()} نقطة" }

        val coachScore = (state.careerBoard?.managerReputation ?: 50) * 1.1f + (if (myPos == 1) 28f else if (myPos <= 3) 14f else 0f) + trophyBonus
        val coachCandidates = listOf(
            Triple(state.coachName, state.myTeam.club, coachScore),
            Triple("مدرب ${state.teams.firstOrNull { it.id != state.myTeam.id }?.club ?: "المنافس"}", state.leagueName, 76f + random.nextFloat() * 20f),
            Triple("المدرب القاري الأبرز", "قارياً", 82f + random.nextFloat() * 18f),
        )
        val bestCoach = makeResult(WorldAwardCategory.BEST_COACH, coachCandidates) { club, sc -> "$club • ${sc.roundToInt()} نقطة" }

        return listOf(ballon, kopa, yashin, fifaBest, puskas, bestClub, bestCoach)
    }

    fun onSeasonTransition(state: GameState, myPos: Int, random: Random = Random.Default): GameState {
        val ensured = ensureInitial(state)
        val sa = ensured.statsAwards ?: return ensured
        val (leagueAwards, tots) = computeLeagueSeasonAwards(ensured, myPos)
        val contAwards = computeContinentalAwards(ensured)
        val ceremony = runWorldAwardsCeremony(ensured, myPos, random)

        val newHof = buildList {
            leagueAwards.firstOrNull()?.let {
                add(HallOfFameEntry("hof_mvp_s${ensured.season}", "لاعب", it.winnerName, state.myTeam.club, it.title, 95f, ensured.season))
            }
            if (myPos == 1) {
                add(HallOfFameEntry("hof_me_s${ensured.season}", "مسيرتي", state.coachName, state.myTeam.club, "التتويج بالدوري (موسم ${ensured.season})", 98f, ensured.season))
            }
            ceremony.firstOrNull { it.category == WorldAwardCategory.BALLON_DOR }?.let {
                add(HallOfFameEntry("hof_bd_s${ensured.season}", "لاعب", it.winnerName, it.clubName, "الكرة الذهبية (موسم ${ensured.season})", it.winnerScore, ensured.season))
            }
        }

        val ceremonyInbox = InboxMessage(
            id = "world_awards_s${ensured.season}",
            sender = "اللجنة العالمية للجوائز",
            title = "حفل الجوائز العالمية — موسم ${ensured.season}",
            body = ceremony.joinToString("\n") { "${it.category.badge} ${it.category.label}: ${it.winnerName} (${it.clubName})" },
            category = InboxCategory.NEWS,
            day = 1,
            season = ensured.season + 1,
            isRead = false,
            isUrgent = false,
        )

        val updatedSa = sa.copy(
            playerStats = emptyList(), // reset per-season stats; history & awards are preserved!
            lastMonthAwardRound = 0,
            seasonLeagueAwards = leagueAwards,
            teamOfTheSeason = tots,
            continentalAwards = contAwards,
            worldCeremonyResults = ceremony,
            worldAwardsHistory = (ceremony + sa.worldAwardsHistory).take(56),
            hallOfFame = (newHof + sa.hallOfFame).distinctBy { it.id }.take(30),
        )
        return ensured.copy(
            statsAwards = updatedSa,
            inbox = (listOf(ceremonyInbox) + ensured.inbox).take(40),
        )
    }
}
