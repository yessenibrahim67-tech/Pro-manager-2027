package com.example.data.engine

import com.example.data.model.CalendarBlockType
import com.example.data.model.CalendarMatchEntry
import com.example.data.model.GameState
import com.example.data.model.SeasonCalendarState
import kotlin.math.max
import kotlin.random.Random

/**
 * Realism Upgrade — Step 4: Season Calendar Engine.
 * - Real season rhythm starting Aug 1: pre-season, summer & winter transfer windows,
 *   international breaks (Sep/Oct/Nov/Mar), winter break (late Dec), cup & continental rounds, postponements.
 * - League spacing: usually 6-7 days, 3-4 days in congested weeks, strictly >= 2 full rest days between any two club matches.
 * - "Continue" advances day by day, applying daily fitness recovery & fatigue decay, and stops at matches, injuries, offers & decisions.
 */
object SeasonCalendarEngine {

    private val MONTH_NAMES = listOf(
        "أغسطس" to 31, "سبتمبر" to 30, "أكتوبر" to 31, "نوفمبر" to 30, "ديسمبر" to 31,
        "يناير" to 31, "فبراير" to 28, "مارس" to 31, "أبريل" to 30, "مايو" to 31,
    )

    const val MIN_REST_DAYS_BETWEEN_MATCHES = 2 // strictly at least 2 full rest days -> day delta >= 3

    fun formatDate(dayOfSeason: Int): String {
        var d = dayOfSeason.coerceAtLeast(0)
        for ((name, len) in MONTH_NAMES) {
            if (d < len) return "${d + 1} $name"
            d -= len
        }
        return "${d + 1} يونيو"
    }

    fun ensureCalendar(state: GameState): GameState {
        val existing = state.seasonCalendar
        if (existing != null && existing.season == state.season && existing.matches.isNotEmpty()) {
            return state
        }
        return state.copy(seasonCalendar = buildSeasonCalendar(state))
    }

    fun buildSeasonCalendar(state: GameState): SeasonCalendarState {
        val intlBreaks = listOf(
            34..42,   // Sep international break
            66..74,   // Oct international break
            99..107,  // Nov international break
            231..239, // Mar international break
        )
        val winterBreak = 144..152 // Dec 23 - Dec 31
        val summerWindow = 0..31 // Aug 1 - Sep 1
        val winterWindow = 153..183 // Jan 1 - Jan 31

        fun isBreakDay(day: Int): Boolean =
            day in winterBreak || intlBreaks.any { day in it }

        val entries = mutableListOf<CalendarMatchEntry>()
        val myClub = state.myTeam.club
        val leagueTotal = state.totalRounds.coerceAtLeast(2)

        // Pre-season friendlies (days 6 and 12)
        entries.add(
            CalendarMatchEntry(
                id = "pre_1", dayOfSeason = 6, dateLabel = formatDate(6),
                type = CalendarBlockType.FRIENDLY, title = "ودية تحضيرية 1",
                opponent = state.teams.getOrNull(1)?.club ?: "منافس ودي", isHome = true,
                competitionName = "ما قبل الموسم", restDaysSincePrevMatch = 7,
            )
        )
        entries.add(
            CalendarMatchEntry(
                id = "pre_2", dayOfSeason = 12, dateLabel = formatDate(12),
                type = CalendarBlockType.FRIENDLY, title = "ودية تحضيرية 2",
                opponent = state.teams.getOrNull(2)?.club ?: "منافس ودي", isHome = false,
                competitionName = "ما قبل الموسم", restDaysSincePrevMatch = 5,
            )
        )

        // League rounds starting day 18 (Aug 19), spacing 6-7 days normally, 3-4 days in congested months,
        // NEVER fewer than 2 full rest days (delta >= 3).
        var cursor = 18
        var lastMatchDay = 12
        val opps = state.teams.filter { it.club != myClub }.map { it.club }
        for (r in 1..leagueTotal) {
            while (isBreakDay(cursor) || cursor - lastMatchDay < MIN_REST_DAYS_BETWEEN_MATCHES + 1) {
                cursor++
            }
            val opp = if (opps.isNotEmpty()) opps[(r - 1) % opps.size] else "منافس"
            val isHome = r % 2 == 1
            val restGap = (cursor - lastMatchDay - 1).coerceAtLeast(MIN_REST_DAYS_BETWEEN_MATCHES)
            entries.add(
                CalendarMatchEntry(
                    id = "lg_$r",
                    dayOfSeason = cursor,
                    dateLabel = formatDate(cursor),
                    type = CalendarBlockType.LEAGUE,
                    title = "الجولة $r",
                    opponent = opp,
                    isHome = isHome,
                    competitionName = state.leagueName,
                    roundNumber = r,
                    played = r <= state.round,
                    restDaysSincePrevMatch = restGap,
                )
            )
            lastMatchDay = cursor

            // Interleave continental / domestic cup midweek slots in congested weeks (preserving >= 2 full rest days!)
            val contMatchdays = state.competitions?.continental?.totalMatchdays ?: 6
            if (r in listOf(3, 6, 9, 12, 15, 18, 21, 24) && (r / 3) <= contMatchdays) {
                val midDay = cursor + 3 // 2 full rest days after league
                if (!isBreakDay(midDay) && midDay - lastMatchDay >= MIN_REST_DAYS_BETWEEN_MATCHES + 1) {
                    val md = r / 3
                    entries.add(
                        CalendarMatchEntry(
                            id = "cont_$md",
                            dayOfSeason = midDay,
                            dateLabel = formatDate(midDay),
                            type = CalendarBlockType.CONTINENTAL,
                            title = "القارية ج$md",
                            opponent = state.competitions?.continental?.myOpponents?.getOrNull(md - 1) ?: "منافس قاري",
                            isHome = md % 2 == 1,
                            competitionName = state.competitions?.continental?.tournamentName ?: "بطولة قارية",
                            roundNumber = md,
                            played = md <= (state.competitions?.continental?.matchday ?: 0),
                            restDaysSincePrevMatch = (midDay - lastMatchDay - 1).coerceAtLeast(MIN_REST_DAYS_BETWEEN_MATCHES),
                        )
                    )
                    lastMatchDay = midDay
                }
            }
            if (r in listOf(5, 14, 22, 29)) {
                val cupDay = max(cursor + 3, lastMatchDay + MIN_REST_DAYS_BETWEEN_MATCHES + 1)
                if (!isBreakDay(cupDay)) {
                    val cIdx = listOf(5, 14, 22, 29).indexOf(r)
                    entries.add(
                        CalendarMatchEntry(
                            id = "cup_$cIdx",
                            dayOfSeason = cupDay,
                            dateLabel = formatDate(cupDay),
                            type = CalendarBlockType.DOMESTIC_CUP,
                            title = "الكأس المحلي",
                            opponent = opps.getOrNull(cIdx + 2) ?: "منافس",
                            isHome = cIdx % 2 == 0,
                            competitionName = state.competitions?.domesticCup?.name ?: "الكأس المحلي",
                            roundNumber = cIdx + 1,
                            played = cIdx < (state.competitions?.domesticCup?.roundIndex ?: 0),
                            restDaysSincePrevMatch = (cupDay - lastMatchDay - 1).coerceAtLeast(MIN_REST_DAYS_BETWEEN_MATCHES),
                        )
                    )
                    lastMatchDay = cupDay
                }
            }

            val nextStep = if (r % 5 == 0) 4 else if (r % 2 == 0) 6 else 7
            cursor = max(cursor + nextStep, lastMatchDay + MIN_REST_DAYS_BETWEEN_MATCHES + 1)
        }

        // Recompute exact restDaysSincePrevMatch sorted chronologically
        val sorted = entries.sortedBy { it.dayOfSeason }
        val normalized = sorted.mapIndexed { idx, e ->
            val rest = if (idx == 0) 7 else (e.dayOfSeason - sorted[idx - 1].dayOfSeason - 1).coerceAtLeast(0)
            e.copy(restDaysSincePrevMatch = rest)
        }

        return SeasonCalendarState(
            season = state.season,
            currentDayOfSeason = normalized.firstOrNull { !it.played && it.type == CalendarBlockType.LEAGUE }?.dayOfSeason?.minus(3)?.coerceAtLeast(0) ?: 0,
            matches = normalized,
            summerWindowRange = summerWindow,
            winterWindowRange = winterWindow,
            internationalBreaks = intlBreaks,
            winterBreakRange = winterBreak,
        )
    }

    /**
     * Current calendar phase label (e.g. Pre-season, Transfer Window, International Break, Winter Break).
     */
    fun currentPhaseLabel(cal: SeasonCalendarState): String {
        val d = cal.currentDayOfSeason
        return when {
            d < 18 -> CalendarBlockType.PRE_SEASON.labelAr
            d in cal.winterBreakRange -> CalendarBlockType.WINTER_BREAK.labelAr
            cal.internationalBreaks.any { d in it } -> CalendarBlockType.INTL_BREAK.labelAr
            d in cal.summerWindowRange -> "فترة الانتقالات الصيفية"
            d in cal.winterWindowRange -> "فترة الانتقالات الشتوية"
            else -> "منافسات الموسم"
        }
    }

    /**
     * Postpones a scheduled match safely to the next open slot keeping >= 2 full rest days between any two matches.
     */
    fun postponeMatch(state: GameState, matchId: String): Pair<GameState, String> {
        val ensured = ensureCalendar(state)
        val cal = ensured.seasonCalendar!!
        val target = cal.matches.firstOrNull { it.id == matchId && !it.played }
            ?: return ensured to "لا يمكن تأجيل هذه المباراة"
        val occupiedDays = cal.matches.filter { it.id != matchId }.map { it.dayOfSeason }.toSet()
        var candidate = target.dayOfSeason + 7
        while (
            candidate in cal.winterBreakRange ||
            cal.internationalBreaks.any { candidate in it } ||
            occupiedDays.any { kotlin.math.abs(it - candidate) < MIN_REST_DAYS_BETWEEN_MATCHES + 1 }
        ) {
            candidate++
        }
        val moved = cal.matches
            .map {
                if (it.id == matchId) it.copy(dayOfSeason = candidate, dateLabel = formatDate(candidate), postponed = true)
                else it
            }
            .sortedBy { it.dayOfSeason }
        val recomputed = moved.mapIndexed { idx, e ->
            val rest = if (idx == 0) 7 else (e.dayOfSeason - moved[idx - 1].dayOfSeason - 1).coerceAtLeast(0)
            e.copy(restDaysSincePrevMatch = rest)
        }
        val msg = "تم تأجيل ${target.title} إلى ${formatDate(candidate)} (مع الحفاظ على راحة ≥ يومين)"
        return ensured.copy(
            seasonCalendar = cal.copy(matches = recomputed, lastStopReason = msg),
            news = (listOf("📅 $msg") + ensured.news).take(15),
        ) to msg
    }

    data class DayAdvanceResult(
        val state: GameState,
        val stopReason: String,
        val stoppedForMatch: Boolean = false,
        val stoppedForEvent: Boolean = false,
        val matchEntry: CalendarMatchEntry? = null,
    )

    /**
     * "Continue" advances day by day, applying daily fitness/fatigue recovery, and stops cleanly
     * at matches, injuries, transfer offers, or important inbox decisions.
     */
    fun advanceDay(state: GameState, random: Random = Random.Default): DayAdvanceResult {
        val ensured = ensureCalendar(state)
        val cal = ensured.seasonCalendar!!
        val nextDay = cal.currentDayOfSeason + 1
        val dateLabel = formatDate(nextDay)

        // Apply daily recovery / accumulated fatigue decay / sharpness adjustment for my squad
        val coachBonus = 1f + ((ensured.clubMgmt?.staff?.size ?: 1).coerceAtMost(6) * 0.03f)
        val updatedTeams = ensured.teams.mapIndexed { idx, team ->
            if (idx == ensured.myClubIndex) {
                team.copy(players = team.players.map { FitnessFatigueEngine.applyDailyRecovery(it, isMatchDay = false, coachBonus = coachBonus) })
            } else {
                team.copy(players = team.players.map { FitnessFatigueEngine.applyDailyRecovery(it, isMatchDay = false, coachBonus = 1f) })
            }
        }

        // Check if today is a match day
        val matchToday = cal.matches.firstOrNull { !it.played && it.dayOfSeason == nextDay }
        if (matchToday != null) {
            val stop = "يوم المباراة ($dateLabel): ${matchToday.title} أمام ${matchToday.opponent}"
            return DayAdvanceResult(
                state = ensured.copy(
                    teams = updatedTeams,
                    currentDay = nextDay,
                    seasonCalendar = cal.copy(currentDayOfSeason = nextDay, lastStopReason = stop),
                ),
                stopReason = stop,
                stoppedForMatch = true,
                matchEntry = matchToday,
            )
        }

        // Check pending offer or urgent inbox decision
        if (ensured.incomingOffers.isNotEmpty() || ensured.pendingActionInboxCount > 0) {
            val stop = if (ensured.incomingOffers.isNotEmpty()) {
                "توقف القرار ($dateLabel): لديك ${ensured.incomingOffers.size} عرض انتقال ينتظر ردك"
            } else {
                "توقف القرار ($dateLabel): رسالة عاجلة في البريد تحتاج قرارك"
            }
            return DayAdvanceResult(
                state = ensured.copy(
                    teams = updatedTeams,
                    currentDay = nextDay,
                    seasonCalendar = cal.copy(currentDayOfSeason = nextDay, lastStopReason = stop),
                ),
                stopReason = stop,
                stoppedForEvent = true,
            )
        }

        // Check training injury risk on heavy training intensity
        val myHighRisk = updatedTeams[ensured.myClubIndex].players.firstOrNull {
            it.outMatches == 0 && it.trainingIntensity >= 3 && (it.accumulatedFatigue >= 70 || it.condition < 60) && random.nextDouble() < 0.08
        }
        if (myHighRisk != null) {
            val injuredTeams = updatedTeams.mapIndexed { idx, team ->
                if (idx != ensured.myClubIndex) team
                else team.copy(players = team.players.map { p ->
                    if (p.id == myHighRisk.id) p.copy(outMatches = 2, outReason = "إجهاد عضلي في التدريب") else p
                })
            }
            val stop = "توقف طبي ($dateLabel): إصابة ${GameEngine.shortName(myHighRisk.name)} بسبب الإرهاق"
            return DayAdvanceResult(
                state = ensured.copy(
                    teams = injuredTeams,
                    currentDay = nextDay,
                    news = (listOf("🚑 $stop") + ensured.news).take(15),
                    seasonCalendar = cal.copy(currentDayOfSeason = nextDay, lastStopReason = stop),
                ),
                stopReason = stop,
                stoppedForEvent = true,
            )
        }

        val phase = currentPhaseLabel(cal.copy(currentDayOfSeason = nextDay))
        return DayAdvanceResult(
            state = ensured.copy(
                teams = updatedTeams,
                currentDay = nextDay,
                seasonCalendar = cal.copy(currentDayOfSeason = nextDay, lastStopReason = "$dateLabel • $phase"),
            ),
            stopReason = "$dateLabel • $phase",
        )
    }

    /**
     * Convenience helper returning every match of the user's club in chronological order.
     */
    fun myClubMatches(state: GameState): List<CalendarMatchEntry> =
        ensureCalendar(state).seasonCalendar?.matches.orEmpty().sortedBy { it.dayOfSeason }
}
