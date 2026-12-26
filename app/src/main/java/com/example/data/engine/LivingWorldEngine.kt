package com.example.data.engine

import com.example.data.model.AiManagerProfile
import com.example.data.model.ClubLifecycleStatus
import com.example.data.model.ClubMomentum
import com.example.data.model.GameState
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.LivingWorldState
import com.example.data.model.ManagerStyle
import com.example.data.model.WorldRecordEntry
import com.example.data.model.WorldTimelineEvent
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

object LivingWorldEngine {

    private val OWNER_TYPES = listOf("تاريخي", "محلي", "استثماري", "شعبي")

    fun ensureInitial(state: GameState, random: Random = Random.Default): GameState {
        if (state.livingWorld != null && state.livingWorld.managers.isNotEmpty() && state.livingWorld.records.isNotEmpty()) {
            return state
        }
        val usedNames = mutableSetOf(state.coachName)
        val managers = state.teams.filter { it.id != state.myTeam.id }.map { team ->
            val (mName, nat) = RealisticNames.generateNameAndNation(state.leagueSlug, usedNames, random)
            usedNames.add(mName)
            val rep = (team.reputation.takeIf { it > 0 } ?: 65).coerceIn(45, 92)
            AiManagerProfile(
                clubId = team.id,
                clubName = team.club,
                name = mName,
                nationality = nat,
                style = ManagerStyle.entries.random(random),
                reputation = (rep + random.nextInt(-8, 7)).coerceIn(42, 95),
                pressure = random.nextInt(12, 34),
                appointedSeason = state.season,
            )
        }
        val statuses = state.teams.mapIndexed { idx, team ->
            val rep = team.reputation.takeIf { it > 0 } ?: 65
            ClubLifecycleStatus(
                clubId = team.id,
                clubName = team.club,
                momentum = when {
                    rep >= 78 -> ClubMomentum.RISING
                    rep <= 56 -> ClubMomentum.DECLINING
                    else -> ClubMomentum.STABLE
                },
                trendScore = (rep - 65).coerceIn(-40, 40),
                ownerType = OWNER_TYPES[idx % OWNER_TYPES.size],
                lastEvent = if (idx == state.myClubIndex) "تعيينك مديراً فنياً للنادي" else "انطلاق الموسم ${state.season}",
            )
        }
        val profile = EconomyEngine.profileForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val baseRecordFee = (18f * profile.budgetScale).roundToInt().coerceAtLeast(10)
        val records = listOf(
            WorldRecordEntry("rec_pts", "أعلى نقاط موسم", "الرقم القياسي للنقاط", "البطل التاريخي", state.teams.firstOrNull()?.club ?: state.myTeam.club, "${(state.totalRounds * 2.4f).roundToInt()} نقطة", (state.totalRounds * 2.4f), 0),
            WorldRecordEntry("rec_goals", "هداف الموسم", "أعلى حصيلة أهداف بموسم", "الهداف الأسطوري", state.teams.firstOrNull()?.club ?: state.myTeam.club, "24 هدف", 24f, 0),
            WorldRecordEntry("rec_fee", "أكبر صفقة", "أغلى انتقال في الدوري", "صفقة قياسية", state.myTeam.club, "${baseRecordFee} مليون", baseRecordFee.toFloat(), 0),
            WorldRecordEntry("rec_streak", "أطول سلسلة", "انتصارات متتالية", "مدرب تاريخي", state.teams.firstOrNull()?.club ?: state.myTeam.club, "8 مباريات", 8f, 0),
            WorldRecordEntry("rec_budget", "أعلى ميزانية", "أقوى خزينة نادي", "مستثمر كبير", state.teams.firstOrNull()?.club ?: state.myTeam.club, "${(profile.maxHealthyBudget * 0.72f).roundToInt()} مليون", profile.maxHealthyBudget * 0.72f, 0),
        )
        val initialEvent = WorldTimelineEvent(
            id = "lw_init_${state.season}",
            season = state.season,
            round = state.round,
            kind = "HIRING",
            headline = "انطلاق عالم ${state.leagueName} — موسم ${state.season}",
            detail = "${managers.size} مدربين يتنافسون معك على الألقاب وسط توقعات باستثمارات وتحركات إدارية جديدة.",
        )
        return state.copy(
            livingWorld = LivingWorldState(
                managers = managers,
                clubStatuses = statuses,
                records = records,
                events = listOf(initialEvent),
            )
        )
    }

    /**
     * Simulates live AI manager pressure, sackings & hirings, rare club takeovers, and broken records.
     */
    fun onMatchdayTick(
        state: GameState,
        roundCompleted: Int,
        random: Random = Random.Default,
    ): Pair<GameState, List<String>> {
        val ensured = ensureInitial(state, random)
        val lw = ensured.livingWorld ?: return ensured to emptyList()
        val profile = EconomyEngine.profileForLeague(ensured.leagueSlug, ensured.competitions?.leagueTier ?: 1)

        val ranked = GameEngine.standings(ensured)
        val posById = ranked.mapIndexed { idx, team -> team.id to (idx + 1) }.toMap()
        val totalTeams = ranked.size.coerceAtLeast(1)

        val news = mutableListOf<String>()
        val newEvents = mutableListOf<WorldTimelineEvent>()
        val newInbox = ensured.inbox.toMutableList()
        var teams = ensured.teams
        val usedNames = lw.managers.map { it.name }.toMutableSet().apply { add(ensured.coachName) }

        // 1. Update AI manager pressure, process sackings & hirings
        val updatedManagers = lw.managers.map { mgr ->
            val team = teams.firstOrNull { it.id == mgr.clubId } ?: return@map mgr
            val pos = posById[mgr.clubId] ?: (totalTeams / 2)
            val expectedPos = ((100 - (team.reputation.takeIf { it > 0 } ?: 65)) / 5).coerceIn(2, totalTeams - 1)
            val gap = pos - expectedPos
            val pressureDelta = when {
                gap >= 5 -> random.nextInt(9, 15)
                gap >= 2 -> random.nextInt(4, 9)
                gap <= -2 -> -random.nextInt(5, 11)
                else -> random.nextInt(-2, 4)
            }
            val nextPressure = (mgr.pressure + pressureDelta).coerceIn(5, 100)

            // Sack & hire if pressure crosses threshold after round 5
            if (roundCompleted >= 6 && nextPressure >= 86 && random.nextDouble() < 0.55) {
                val (newName, newNat) = RealisticNames.generateNameAndNation(ensured.leagueSlug, usedNames, random)
                usedNames.add(newName)
                val newStyle = ManagerStyle.entries.random(random)
                val sackHeadline = "إقالة ${mgr.name} من ${mgr.clubName} وتعيين $newName"
                val detail = "تراجع ${mgr.clubName} للمركز #$pos دفع الإدارة للتغيير الفني بأسلوب (${newStyle.label})."
                news.add("👔 $sackHeadline")
                newEvents.add(WorldTimelineEvent(UUID.randomUUID().toString(), ensured.season, roundCompleted, "SACKING", sackHeadline, detail))
                if (pos <= 8 || (team.reputation >= 74)) {
                    newInbox.add(0, InboxMessage(
                        id = UUID.randomUUID().toString(),
                        sender = "أخبار الدوري",
                        title = sackHeadline,
                        body = detail,
                        category = InboxCategory.NEWS,
                        day = ensured.currentDay,
                        season = ensured.season,
                    ))
                }
                mgr.copy(
                    name = newName,
                    nationality = newNat,
                    style = newStyle,
                    reputation = ((team.reputation.takeIf { it > 0 } ?: 65) + random.nextInt(-5, 6)).coerceIn(42, 94),
                    pressure = 18,
                    appointedSeason = ensured.season,
                    sackedBefore = mgr.sackedBefore + 1,
                )
            } else {
                mgr.copy(pressure = nextPressure)
            }
        }

        // 2. Rare club takeovers (boost or tighten AI budgets realistically, bounded by league cap)
        val updatedStatuses = lw.clubStatuses.toMutableList()
        if (roundCompleted >= 4 && random.nextDouble() < 0.08) {
            val candidate = teams.filter { it.id != ensured.myTeam.id }.randomOrNull(random)
            if (candidate != null) {
                val isRichTakeover = random.nextDouble() < 0.72
                val cashShift = if (isRichTakeover) {
                    (8f * profile.budgetScale * (0.7f + random.nextFloat() * 0.8f)).roundToInt().coerceAtLeast(4)
                } else {
                    -(4f * profile.budgetScale).roundToInt().coerceAtLeast(2)
                }
                val newOwner = if (isRichTakeover) "استثماري" else "محلي"
                val headline = if (isRichTakeover) {
                    "استحواذ استثماري ضخم على نادي ${candidate.club} (+${cashShift}م)"
                } else {
                    "تغيير ملكية نادي ${candidate.club} وتقليص ميزانية الصفقات"
                }
                val detail = if (isRichTakeover) {
                    "الملاك الجدد ضخّوا سيولة إضافية لدعم المنافسة والصفقات القادمة."
                } else {
                    "إعادة هيكلة مالية جديدة داخل النادي لضبط النفقات."
                }
                teams = teams.map { t ->
                    if (t.id == candidate.id) {
                        val nextBud = (t.budgetMillions + cashShift).coerceIn(profile.minSafeBudget.toFloat(), profile.maxHealthyBudget.toFloat())
                        val nextRep = (t.reputation + if (isRichTakeover) 3 else -2).coerceIn(30, 96)
                        t.copy(budgetMillions = nextBud, reputation = nextRep)
                    } else t
                }
                val stIdx = updatedStatuses.indexOfFirst { it.clubId == candidate.id }
                if (stIdx >= 0) {
                    val old = updatedStatuses[stIdx]
                    updatedStatuses[stIdx] = old.copy(
                        ownerType = newOwner,
                        takeoverCount = old.takeoverCount + 1,
                        momentum = if (isRichTakeover) ClubMomentum.RISING else ClubMomentum.DECLINING,
                        trendScore = (old.trendScore + if (isRichTakeover) 18 else -12).coerceIn(-100, 100),
                        lastEvent = headline,
                    )
                }
                news.add("🏦 $headline")
                newEvents.add(WorldTimelineEvent(UUID.randomUUID().toString(), ensured.season, roundCompleted, "TAKEOVER", headline, detail))
                newInbox.add(0, InboxMessage(
                    id = UUID.randomUUID().toString(),
                    sender = "الاقتصاد الرياضي",
                    title = headline,
                    body = detail,
                    category = InboxCategory.NEWS,
                    day = ensured.currentDay,
                    season = ensured.season,
                    isUrgent = isRichTakeover,
                ))
            }
        }

        // 3. Check broken records (streak, top scorer, points, richest budget)
        var records = lw.records
        val topScorer = teams.flatMap { t -> t.players.map { it to t.club } }.maxByOrNull { it.first.goals }
        if (topScorer != null && topScorer.first.goals > (records.firstOrNull { it.id == "rec_goals" }?.numericValue ?: 24f)) {
            val g = topScorer.first.goals
            records = updateRecord(records, "rec_goals", topScorer.first.name, topScorer.second, "$g هدف", g.toFloat(), ensured.season)
            val recMsg = "رقم قياسي جديد! ${topScorer.first.name} (${topScorer.second}) يسجل $g هدفاً في موسم واحد!"
            news.add("🏅 $recMsg")
            newEvents.add(WorldTimelineEvent(UUID.randomUUID().toString(), ensured.season, roundCompleted, "RECORD", recMsg, "هداف تاريخي جديد للمسابقة"))
        }
        if (ensured.stats.bestStreak > (records.firstOrNull { it.id == "rec_streak" }?.numericValue ?: 8f)) {
            val st = ensured.stats.bestStreak
            records = updateRecord(records, "rec_streak", ensured.coachName, ensured.myTeam.club, "$st مباريات", st.toFloat(), ensured.season)
            val recMsg = "رقم قياسي لك! أطول سلسلة انتصارات ($st مباريات متتالية) مع ${ensured.myTeam.club}!"
            news.add("🏅 $recMsg")
            newEvents.add(WorldTimelineEvent(UUID.randomUUID().toString(), ensured.season, roundCompleted, "RECORD", recMsg, "إنجاز تدريبي مسجل باسمك"))
        }
        val leader = ranked.firstOrNull()
        if (leader != null && leader.points > (records.firstOrNull { it.id == "rec_pts" }?.numericValue ?: 60f)) {
            records = updateRecord(records, "rec_pts", leader.club, leader.club, "${leader.points} نقطة", leader.points.toFloat(), ensured.season)
            val recMsg = "رقم قياسي للنقاط! ${leader.club} يصل إلى ${leader.points} نقطة!"
            news.add("🏅 $recMsg")
            newEvents.add(WorldTimelineEvent(UUID.randomUUID().toString(), ensured.season, roundCompleted, "RECORD", recMsg, "أعلى رصيد نقاط في تاريخ الحفظ"))
        }

        val combinedEvents = (newEvents + lw.events).take(40)
        return ensured.copy(
            teams = teams,
            inbox = newInbox.take(45),
            livingWorld = lw.copy(
                managers = updatedManagers,
                clubStatuses = updatedStatuses,
                records = records,
                events = combinedEvents,
            ),
        ) to news
    }

    /**
     * Checks whether a completed transfer breaks the league transfer fee record.
     */
    fun checkTransferRecord(state: GameState, playerName: String, toClub: String, fee: Int): GameState {
        val lw = state.livingWorld ?: return state
        val current = lw.records.firstOrNull { it.id == "rec_fee" } ?: return state
        if (fee.toFloat() <= current.numericValue) return state
        val updatedRecords = updateRecord(lw.records, "rec_fee", playerName, toClub, "$fee مليون", fee.toFloat(), state.season)
        val ev = WorldTimelineEvent(
            id = UUID.randomUUID().toString(),
            season = state.season,
            round = state.round + 1,
            kind = "RECORD",
            headline = "أغلى صفقة في الدوري: $playerName ($fee مليون)",
            detail = "تحطيم الرقم القياسي السابق (${current.valueText}) بانتقاله إلى $toClub.",
        )
        return state.copy(
            livingWorld = lw.copy(
                records = updatedRecords,
                events = (listOf(ev) + lw.events).take(40),
            ),
            news = (listOf("🏅 ${ev.headline}") + state.news).take(18),
        )
    }

    /**
     * Updates club rise/decline momentum, champion manager accolades, and end-of-season managerial carousel.
     */
    fun onSeasonTransition(state: GameState, rankedIds: List<Int>, random: Random = Random.Default): Pair<GameState, List<String>> {
        val ensured = ensureInitial(state, random)
        val lw = ensured.livingWorld ?: return ensured to emptyList()
        val news = mutableListOf<String>()
        val newEvents = mutableListOf<WorldTimelineEvent>()
        val total = rankedIds.size.coerceAtLeast(1)
        val champId = rankedIds.firstOrNull()
        val usedNames = lw.managers.map { it.name }.toMutableSet().apply { add(ensured.coachName) }

        val updatedStatuses = lw.clubStatuses.map { st ->
            val pos = (rankedIds.indexOf(st.clubId) + 1).takeIf { it > 0 } ?: (total / 2)
            val delta = when {
                pos == 1 -> 22
                pos <= 4 -> 10
                pos >= total - 2 -> -18
                pos >= total - 5 -> -8
                else -> 1
            }
            val nextScore = (st.trendScore + delta).coerceIn(-100, 100)
            val nextMom = when {
                nextScore >= 25 -> ClubMomentum.RISING
                nextScore <= -35 -> ClubMomentum.CRISIS
                nextScore <= -14 -> ClubMomentum.DECLINING
                else -> ClubMomentum.STABLE
            }
            val note = when {
                pos == 1 -> "بطل موسم ${ensured.season} — صعود تاريخي!"
                pos >= total - 2 -> "موسم صعب في القاع (#$pos)"
                else -> "أنهى موسم ${ensured.season} في المركز #$pos"
            }
            if (st.momentum != nextMom && (nextMom == ClubMomentum.RISING || nextMom == ClubMomentum.CRISIS)) {
                val evKind = if (nextMom == ClubMomentum.RISING) "RISE" else "DECLINE"
                val hl = if (nextMom == ClubMomentum.RISING) "📈 ${st.clubName} يصعد بقوة بين الكبار" else "📉 أزمة فنية تهدد مكانة ${st.clubName}"
                newEvents.add(WorldTimelineEvent(UUID.randomUUID().toString(), ensured.season, ensured.totalRounds, evKind, hl, note))
            }
            st.copy(momentum = nextMom, trendScore = nextScore, lastEvent = note)
        }

        val updatedManagers = lw.managers.map { mgr ->
            val pos = (rankedIds.indexOf(mgr.clubId) + 1).takeIf { it > 0 } ?: (total / 2)
            when {
                mgr.clubId == champId -> {
                    news.add("👑 المدرب ${mgr.name} يقود ${mgr.clubName} للتتويج ويرفع سمعته!")
                    mgr.copy(reputation = (mgr.reputation + 5).coerceAtMost(98), trophies = mgr.trophies + 1, pressure = 8)
                }
                pos >= total - 2 && random.nextDouble() < 0.7 -> {
                    val (newName, newNat) = RealisticNames.generateNameAndNation(ensured.leagueSlug, usedNames, random)
                    usedNames.add(newName)
                    val hl = "تغيير فني نهاية الموسم: ${mgr.clubName} يتعاقد مع $newName"
                    newEvents.add(WorldTimelineEvent(UUID.randomUUID().toString(), ensured.season, ensured.totalRounds, "HIRING", hl, "بدلاً من ${mgr.name} بعد المركز #$pos"))
                    mgr.copy(name = newName, nationality = newNat, style = ManagerStyle.entries.random(random), pressure = 20, appointedSeason = ensured.season + 1, sackedBefore = mgr.sackedBefore + 1)
                }
                else -> mgr.copy(pressure = (mgr.pressure - 12).coerceAtLeast(10))
            }
        }

        var records = lw.records
        val richest = ensured.teams.maxByOrNull { it.budgetMillions }
        if (richest != null && richest.budgetMillions > (records.firstOrNull { it.id == "rec_budget" }?.numericValue ?: 0f)) {
            records = updateRecord(records, "rec_budget", richest.club, richest.club, "${richest.budgetMillions.roundToInt()} مليون", richest.budgetMillions, ensured.season)
        }

        return ensured.copy(
            livingWorld = lw.copy(
                managers = updatedManagers,
                clubStatuses = updatedStatuses,
                records = records,
                events = (newEvents + lw.events).take(40),
            )
        ) to news
    }

    private fun updateRecord(
        records: List<WorldRecordEntry>,
        id: String,
        holder: String,
        club: String,
        valText: String,
        numVal: Float,
        season: Int,
    ): List<WorldRecordEntry> = records.map {
        if (it.id == id) it.copy(holderName = holder, clubName = club, valueText = valText, numericValue = numVal, season = season, isBrokenInSave = true)
        else it
    }
}
