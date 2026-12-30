package com.example.data.engine

import com.example.data.model.CalendarBlockType
import com.example.data.model.DelegationSettings
import com.example.data.model.GameState
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.LiveMatchSession
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventKind
import com.example.data.model.MatchPlanRule
import com.example.data.model.MatchPlanTrigger
import com.example.data.model.OppositionInstruction
import com.example.data.model.Team
import java.util.UUID
import kotlin.random.Random

/**
 * Real engine logic powering Phase 1 items:
 * - #2 Delegation (friendlies, youth contracts, training, press)
 * - #3 Opposition Instructions (tight marking, hard pressing, show onto weak foot)
 * - #4 Match Plans (auto tactical changes when winning, losing, or down to 10 men)
 */
object AssistantAndPlanEngine {

    fun defaultMatchPlans(): List<MatchPlanRule> = listOf(
        MatchPlanRule(
            id = "plan_winning",
            trigger = MatchPlanTrigger.WINNING,
            enabled = false,
            minMinute = 65,
            minGoalDiff = 1,
            targetMentality = 1, // متحفظ
            targetPressing = 1,  // دفاع متماسك
            targetTempo = 0,     // بطيء
            enableTimeWasting = true,
            targetFormationIndex = -1,
        ),
        MatchPlanRule(
            id = "plan_losing",
            trigger = MatchPlanTrigger.LOSING,
            enabled = false,
            minMinute = 60,
            minGoalDiff = 1,
            targetMentality = 4, // هجومي جداً
            targetPressing = 3,  // ضغط مستمر
            targetTempo = 2,     // سريع
            enableTimeWasting = false,
            targetFormationIndex = -1,
        ),
        MatchPlanRule(
            id = "plan_red_card",
            trigger = MatchPlanTrigger.DOWN_TO_TEN,
            enabled = false,
            minMinute = 1,
            minGoalDiff = 0,
            targetMentality = 0, // دفاعي جداً
            targetPressing = 1,
            targetTempo = 0,
            enableTimeWasting = true,
            targetFormationIndex = 1, // 4-4-2 compact fallback
        ),
    )

    fun effectivePlans(state: GameState): List<MatchPlanRule> =
        state.matchPlans.ifEmpty { defaultMatchPlans() }

    /**
     * Looks up the real next scheduled opponent Team so Opposition Instructions
     * display authentic names, positions, ratings, and preferred feet.
     */
    fun nextScheduledOpponent(state: GameState): Team? {
        val fixture = GameEngine.myFixtureForRound(state) ?: return null
        return if (fixture.first.id == state.myTeam.id) fixture.second else fixture.first
    }

    /**
     * Computes attack-threat multiplier (0.76..1.0) against a specific opponent player
     * based on active Opposition Instructions.
     */
    fun oppositionXgMultiplier(
        instructions: List<OppositionInstruction>,
        attackerName: String,
    ): Double {
        if (instructions.isEmpty()) return 1.0
        val rule = instructions.firstOrNull {
            it.hasAnyActive && it.targetPlayerName.equals(attackerName, ignoreCase = true)
        } ?: return 1.0
        var mult = 1.0
        if (rule.tightMarking) mult *= 0.91
        if (rule.hardPressing) mult *= 0.93
        if (rule.showWeakFoot) mult *= 0.92
        return mult.coerceIn(0.76, 1.0)
    }

    /**
     * Extra foul chance when aggressively pressing a targeted opponent.
     */
    fun oppositionFoulBonus(
        instructions: List<OppositionInstruction>,
        attackerName: String,
    ): Double {
        val rule = instructions.firstOrNull {
            it.hardPressing && it.targetPlayerName.equals(attackerName, ignoreCase = true)
        } ?: return 0.0
        return 0.04
    }

    /**
     * Evaluates active Match Plans against current minute, scoreline, and red cards.
     * Fires each enabled rule at most once per match via session.triggeredPlanIds.
     */
    fun applyMatchPlans(
        session: LiveMatchSession,
        currentMinute: Int,
        stoppageMinute: Int,
    ): Pair<LiveMatchSession, List<MatchEvent>> {
        if (session.activeMatchPlans.isEmpty()) return session to emptyList()
        val myGoals = session.myGoalsNow
        val oppGoals = session.oppGoalsNow
        val goalDiff = myGoals - oppGoals
        val myActiveMen = session.myLivePlayers.count { it.isOnPitch && !it.redCard }

        var next = session
        val events = mutableListOf<MatchEvent>()
        val triggered = session.triggeredPlanIds.toMutableSet()

        for (plan in session.activeMatchPlans) {
            if (!plan.enabled || plan.id in triggered) continue
            val matches = when (plan.trigger) {
                MatchPlanTrigger.WINNING ->
                    currentMinute >= plan.minMinute && goalDiff >= plan.minGoalDiff.coerceAtLeast(1)
                MatchPlanTrigger.LOSING ->
                    currentMinute >= plan.minMinute && (-goalDiff) >= plan.minGoalDiff.coerceAtLeast(1)
                MatchPlanTrigger.DOWN_TO_TEN ->
                    myActiveMen <= 10 && currentMinute >= plan.minMinute.coerceAtLeast(1)
            }
            if (!matches) continue

            triggered.add(plan.id)
            val newMent = plan.targetMentality.coerceIn(0, GameConstants.MENTALITIES.lastIndex)
            val newPress = plan.targetPressing.coerceIn(0, GameConstants.DEF_STYLES.lastIndex)
            val newTempo = plan.targetTempo.coerceIn(0, 3)
            val newForm = if (plan.targetFormationIndex in GameConstants.FORMATIONS.indices) {
                plan.targetFormationIndex
            } else {
                next.liveFormationIndex
            }
            next = next.copy(
                liveMentalityIndex = newMent,
                livePressingIndex = newPress,
                liveTempoIndex = newTempo,
                liveTimeWasting = plan.enableTimeWasting,
                liveFormationIndex = newForm,
                triggeredPlanIds = triggered.toSet(),
            )
            val mentName = GameConstants.MENTALITIES[newMent]
            val pressName = GameConstants.DEF_STYLES[newPress]
            events.add(
                MatchEvent(
                    minute = currentMinute,
                    stoppageMinute = stoppageMinute,
                    sideIndex = next.mySideIndex,
                    playerName = "خطة المباراة التلقائية",
                    kind = MatchEventKind.TACTIC,
                    commentary = "⚡ تم تفعيل خطة (${plan.trigger.labelAr}): عقلية $mentName • ضغط $pressName" +
                        if (plan.enableTimeWasting) " • إضاعة وقت" else "",
                )
            )
        }
        return next to events
    }

    /**
     * Executes delegated assistant-manager duties during daily advancement or manual trigger.
     */
    fun applyDelegation(
        state: GameState,
        day: Int,
        random: Random = Random.Default,
        manualTrigger: Boolean = false,
    ): Pair<GameState, String> {
        val del = state.delegation
        if (del.activeCount == 0) {
            return state to if (manualTrigger) "فعّل مهمة واحدة على الأقل للمساعد أولاً." else ""
        }

        var working = state
        val notes = mutableListOf<String>()
        var handled = 0

        // 1) Training delegation: gentle sharpness & fatigue polish
        if (del.trainingToAssistant) {
            val updatedPlayers = working.myTeam.players.map { p ->
                if (p.outMatches == 0) {
                    p.copy(
                        matchSharpness = (p.matchSharpness + 1).coerceAtMost(98),
                        fitness = (p.fitness + 1).coerceAtMost(100),
                    )
                } else p
            }
            val teams = working.teams.toMutableList().apply {
                this[working.myClubIndex] = working.myTeam.copy(players = updatedPlayers)
            }
            working = working.copy(teams = teams)
            notes.add("ضبط المساعد الأحمال التدريبية واللياقة")
            handled++
        }

        // 2) Youth contracts delegation: auto-renew U21 expiring contracts (<= 1 year left)
        if (del.youthContractsToAssistant) {
            var renewedNames = mutableListOf<String>()
            val updatedPlayers = working.myTeam.players.map { p ->
                if (!p.isLoanedIn && p.age <= 21 && p.contractYears <= 1) {
                    renewedNames.add(p.name)
                    p.copy(contractYears = 3)
                } else p
            }
            if (renewedNames.isNotEmpty()) {
                val teams = working.teams.toMutableList().apply {
                    this[working.myClubIndex] = working.myTeam.copy(players = updatedPlayers)
                }
                working = working.copy(teams = teams)
                val summary = "جدد المساعد عقود الشباب (3 مواسم): ${renewedNames.take(3).joinToString("، ")}" +
                    if (renewedNames.size > 3) " +${renewedNames.size - 3}" else ""
                notes.add(summary)
                handled += renewedNames.size
                working = working.copy(
                    inbox = listOf(
                        InboxMessage(
                            id = UUID.randomUUID().toString(),
                            sender = "المساعد الفني",
                            title = "تجديد عقود الشباب تلقائياً",
                            body = summary,
                            category = InboxCategory.SQUAD,
                            day = day,
                            season = working.season,
                            isRead = false,
                        )
                    ) + working.inbox.take(39)
                )
            }
        }

        // 3) Friendlies delegation: auto-resolve unplayed FRIENDLY matches in season calendar
        if (del.friendliesToAssistant) {
            val cal = working.seasonCalendar
            if (cal != null) {
                val pendingFriendly = cal.matches.firstOrNull {
                    !it.played && !it.postponed && it.type == CalendarBlockType.FRIENDLY &&
                        (manualTrigger || it.dayOfSeason <= day)
                }
                if (pendingFriendly != null) {
                    val myGoals = GameEngine.simulateGoals(1.7, random)
                    val oppGoals = GameEngine.simulateGoals(1.1, random)
                    val updatedMatches = cal.matches.map {
                        if (it.id == pendingFriendly.id) it.copy(played = true) else it
                    }
                    val note = "أدار المساعد الودية ضد ${pendingFriendly.opponent}: ($myGoals - $oppGoals)"
                    notes.add(note)
                    handled++
                    working = working.copy(
                        seasonCalendar = cal.copy(matches = updatedMatches),
                        morale = (working.morale + if (myGoals >= oppGoals) 2 else -1).coerceIn(20, 100),
                        inbox = listOf(
                            InboxMessage(
                                id = UUID.randomUUID().toString(),
                                sender = "المساعد الفني",
                                title = "نتيجة ودية (${pendingFriendly.opponent})",
                                body = "$note — تم إشراك البدلاء ورفع جاهزية الفريق.",
                                category = InboxCategory.MATCH,
                                day = day,
                                season = working.season,
                                isRead = false,
                            )
                        ) + working.inbox.take(39),
                    )
                }
            }
        }

        if (notes.isEmpty()) {
            val msg = if (manualTrigger) "كل مهام المساعد المفعّلة مكتملة حالياً." else ""
            return working to msg
        }

        val combined = notes.joinToString(" • ")
        working = working.copy(
            delegation = working.delegation.copy(
                lastAssistantReport = combined,
                actionsHandledCount = working.delegation.actionsHandledCount + handled,
            )
        )
        return working to combined
    }

    /**
     * Automatically clears pre-match press questions when pressToAssistant is enabled.
     */
    fun autoHandlePreMatchPress(session: LiveMatchSession, enabled: Boolean): LiveMatchSession {
        if (!enabled || session.preMatchPressQuestions.isEmpty()) return session
        return session.copy(
            preMatchPressQuestions = emptyList(),
            preMatchTalkApplied = session.preMatchTalkApplied.ifBlank { "تولى المساعد المؤتمر الصحفي بتصريح متوازن." },
        )
    }

    fun autoHandlePostMatchPress(session: LiveMatchSession, enabled: Boolean): LiveMatchSession {
        if (!enabled || session.pressQuestions.isEmpty()) return session
        return session.copy(pressQuestions = emptyList())
    }
}
