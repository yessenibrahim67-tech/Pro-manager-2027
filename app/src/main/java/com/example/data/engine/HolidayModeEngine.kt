package com.example.data.engine

import com.example.data.model.GameState
import com.example.data.model.HolidayConfig
import com.example.data.model.HolidayPreset
import com.example.data.model.HolidayReport
import kotlin.random.Random

/**
 * Phase 1 Item #9: Holiday Mode (وضع الإجازة).
 * Advances day-by-day using real GameEngine rules, respecting every configured stop condition,
 * and returns a transparent Arabic summary report of everything that happened.
 */
object HolidayModeEngine {

    private const val MAX_DAYS_PER_RUN = 60

    fun presetDuration(state: GameState, preset: HolidayPreset): Int = when (preset) {
        HolidayPreset.DAYS_3 -> 3
        HolidayPreset.DAYS_7 -> 7
        HolidayPreset.DAYS_14 -> 14
        HolidayPreset.DAYS_30 -> 30
        HolidayPreset.NEXT_MATCH -> (state.nextMatchDay - state.currentDay).coerceAtLeast(1)
        HolidayPreset.WINDOW_END -> if (state.isTransferWindowOpen) 21 else 14
    }

    fun runHoliday(
        state: GameState,
        config: HolidayConfig,
        random: Random = Random.Default,
    ): Pair<GameState, HolidayReport> {
        val targetDays = config.durationDays.coerceIn(1, MAX_DAYS_PER_RUN)
        val startDay = state.currentDay
        val startMoney = state.money
        val startMorale = state.morale
        val initialOffers = state.incomingOffers.size
        val initialInjuredIds = state.myTeam.players.take(11).filter { it.outMatches > 0 }.map { it.id }.toSet()
        val initialUrgentIds = state.inbox.filter { it.requiresAction && it.resolvedLabel.isEmpty() }.map { it.id }.toSet()

        var working = state.copy(holidayConfig = config)
        var daysSkipped = 0
        var matchesPlayed = 0
        var wins = 0
        var draws = 0
        var losses = 0
        var stopReason = "انتهت مدة الإجازة المحددة ($targetDays يوم)."
        val events = mutableListOf<String>()

        for (step in 1..targetDays) {
            if (working.isFired) {
                stopReason = "توقفت الإجازة بسبب قرار إداري (إقالة)."
                events.add(stopReason)
                break
            }
            if (working.isSeasonFinished) {
                stopReason = "انتهى الموسم — حان وقت المراجعة وبدء الموسم الجديد."
                events.add(stopReason)
                break
            }

            // Stop condition: Registration compliance issue
            if (config.stopOnRegistrationIssue && step == 1) {
                val reg = working.competitions?.registrations?.firstOrNull { it.competitionKey == "league" }
                if (reg != null) {
                    val rep = LoanAndRegistrationEngine.complianceReport(working, reg)
                    if (!rep.isCompliant) {
                        stopReason = "مخالفة في قائمة القيد: ${rep.issues.first()}"
                        events.add(stopReason)
                        break
                    }
                }
            }

            // Stop condition: Expiring key contract
            if (config.stopOnExpiringContract && step == 1) {
                val exp = working.myTeam.players.firstOrNull { !it.isLoanedIn && it.contractYears <= 1 && it.rating >= 74 }
                if (exp != null) {
                    stopReason = "عقد لاعب مهم يقترب من الانتهاء: ${GameEngine.shortName(exp.name)}"
                    events.add(stopReason)
                    break
                }
            }

            // Stop condition: Pending staff meeting recommendations
            if (config.stopOnStaffMeeting && (working.staffMeetings?.pendingCount ?: 0) > 0 && step > 1) {
                stopReason = "اجتماع طاقم بانتظار قرارك (${working.staffMeetings?.pendingCount} توصيات)."
                events.add(stopReason)
                break
            }

            // Check urgent inbox BEFORE advancing (GameEngine.advanceDay blocks on pending urgent inbox)
            val currentUrgent = working.inbox.filter { it.requiresAction && it.resolvedLabel.isEmpty() }
            if (currentUrgent.isNotEmpty()) {
                val newUrgent = currentUrgent.firstOrNull { it.id !in initialUrgentIds } ?: currentUrgent.first()
                if (config.stopOnUrgentInbox) {
                    stopReason = "رسالة مهمة تحتاج قرارك: ${newUrgent.title}"
                    events.add(stopReason)
                    break
                } else {
                    // Auto-resolve with primary/safe option so holiday continues smoothly
                    val firstAction = newUrgent.actions.firstOrNull()?.id ?: "ack_board"
                    val (resolvedState, note) = GameEngine.resolveInboxAction(working, newUrgent.id, firstAction)
                    working = resolvedState
                    if (note.isNotBlank()) events.add("تم التصرف تلقائياً: $note")
                }
            }

            // Match day handling
            if (working.isMatchDay) {
                if (config.stopOnMatchDay) {
                    stopReason = "وصلت إلى يوم المباراة (الجولة ${working.round + 1})."
                    events.add(stopReason)
                    break
                }
                // Simulate match cleanly via GameEngine pipeline
                val prepared = GameEngine.prepareLiveMatch(working) ?: run {
                    stopReason = "تعذر تجهيز مباراة الجولة ${working.round + 1}."
                    events.add(stopReason)
                    break
                }
                val (prepState, session) = prepared
                val myStr = if (session.mySideIndex == 0) session.homeStrength.toDouble() else session.awayStrength.toDouble()
                val oppStr = if (session.mySideIndex == 0) session.awayStrength.toDouble() else session.homeStrength.toDouble()
                val oppName = if (session.mySideIndex == 0) session.awayTeamName else session.homeTeamName
                val diff = ((myStr - oppStr) * 0.045).coerceIn(-0.85, 0.85)
                val myGoals = GameEngine.simulateGoals((1.35 + diff).coerceAtLeast(0.4), random)
                val oppGoals = GameEngine.simulateGoals((1.15 - diff).coerceAtLeast(0.35), random)
                val hg = if (session.mySideIndex == 0) myGoals else oppGoals
                val ag = if (session.mySideIndex == 0) oppGoals else myGoals
                val finishedSession = session.copy(homeGoals = hg, awayGoals = ag)
                val (afterMatch, _) = GameEngine.finalizeMatch(prepState, finishedSession, random)
                working = afterMatch
                matchesPlayed++
                daysSkipped++
                when {
                    myGoals > oppGoals -> wins++
                    myGoals == oppGoals -> draws++
                    else -> losses++
                }
                events.add("⚽ الجولة ${working.round}: ضد $oppName ($myGoals-$oppGoals)")
                continue
            }

            // Normal non-match day advance
            val (nextState, dayNote) = GameEngine.advanceDay(working, random)
            working = nextState
            daysSkipped++

            if (dayNote.isNotBlank() && !dayNote.startsWith("اليوم ")) {
                events.add("اليوم ${working.currentDay}: $dayNote")
            }

            // Check newly arrived transfer offer
            if (config.stopOnTransferOffer && working.incomingOffers.size > initialOffers) {
                val latest = working.incomingOffers.firstOrNull()
                stopReason = "وصل عرض انتقال رسمي: ${latest?.playerName ?: "لاعب"} (${latest?.offeredFee ?: 0}م)"
                events.add(stopReason)
                break
            }

            // Check new key player injury
            if (config.stopOnKeyInjury) {
                val newInjured = working.myTeam.players.take(11).firstOrNull {
                    it.outMatches > 0 && it.id !in initialInjuredIds
                }
                if (newInjured != null) {
                    stopReason = "إصابة لاعب أساسي: ${GameEngine.shortName(newInjured.name)}"
                    events.add(stopReason)
                    break
                }
            }

            // Stop on new urgent inbox if user enabled it
            if (config.stopOnUrgentInbox) {
                val urgentNow = working.inbox.firstOrNull {
                    it.requiresAction && it.resolvedLabel.isEmpty() && it.id !in initialUrgentIds
                }
                if (urgentNow != null) {
                    stopReason = "رسالة عاجلة جديدة: ${urgentNow.title}"
                    events.add(stopReason)
                    break
                }
            }

            // Check preset stop condition: end of transfer window
            if (config.preset == HolidayPreset.WINDOW_END && !working.isTransferWindowOpen) {
                stopReason = "أُغلقت نافذة الانتقالات الحالية."
                events.add(stopReason)
                break
            }

            // Stop immediately if day advance landed on match day and stopOnMatchDay is enabled
            if (config.stopOnMatchDay && working.isMatchDay) {
                stopReason = "وصلت إلى يوم المباراة (الجولة ${working.round + 1})."
                events.add(stopReason)
                break
            }
        }

        val report = HolidayReport(
            startDay = startDay,
            endDay = working.currentDay,
            daysSkipped = daysSkipped,
            matchesPlayed = matchesPlayed,
            wins = wins,
            draws = draws,
            losses = losses,
            moneyDelta = working.money - startMoney,
            moraleDelta = working.morale - startMorale,
            stopReason = stopReason,
            events = events.take(20),
        )
        val finalState = working.copy(
            holidayConfig = config,
            lastHolidayReport = report,
            news = (listOf("🏖️ إجازة ($daysSkipped يوم): $stopReason") + working.news).take(18),
        )
        return finalState to report
    }
}
