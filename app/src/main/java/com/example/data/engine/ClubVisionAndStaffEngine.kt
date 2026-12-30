package com.example.data.engine

import com.example.data.model.ClubVisionPillar
import com.example.data.model.ClubVisionState
import com.example.data.model.GameState
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.StaffMeetingHistoryEntry
import com.example.data.model.StaffMeetingRecommendation
import com.example.data.model.StaffMeetingState
import com.example.data.model.StaffRecommendationAction
import com.example.data.model.VisionPillarType
import com.example.data.model.YouthFocus
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Real engine powering:
 * - Phase 1 Item #5: Club Vision (long-term board philosophy affecting trust & job security)
 * - Phase 1 Item #6: Staff Meetings (actionable accept/reject recommendations with real effects)
 */
object ClubVisionAndStaffEngine {

    // ========================================================================
    // #5 CLUB VISION
    // ========================================================================

    fun ensureVision(state: GameState): ClubVisionState {
        val current = state.clubVision
        if (current != null && current.pillars.isNotEmpty()) return current
        return evaluateVision(state).clubVision ?: ClubVisionState()
    }

    fun evaluateVision(state: GameState): GameState {
        val rep = EconomyEngine.effectiveClubReputation(state)
        val players = state.myTeam.players
        val avgAge = if (players.isEmpty()) 25.0 else players.map { it.age }.average()
        val u23Count = players.count { it.age <= 23 }
        val u23Ratio = if (players.isEmpty()) 0 else (u23Count * 100) / players.size

        val played = state.myTeam.played.coerceAtLeast(1)
        val goalsPerMatch = state.myTeam.goalsFor.toDouble() / played.toDouble()
        val attackingMentalityBonus = when (state.tactics.mentality) {
            3, 4 -> 20
            2 -> 8
            else -> -8
        }

        val ranked = runCatching { GameEngine.standings(state) }.getOrNull()
        val currentPos = ranked?.indexOfFirst { it.id == state.myTeam.id }?.plus(1)?.coerceAtLeast(1)
            ?: state.seasonObjective
        val targetPos = state.seasonObjective.coerceAtLeast(1)

        val philosophyName: String
        val philosophySummary: String
        val youthWeight: Int
        val attackWeight: Int
        val profitWeight: Int
        val compWeight: Int
        val fiveYearGoal: String

        when {
            rep >= 80 -> {
                philosophyName = "هيمنة هجومية وبطولات كبرى"
                philosophySummary = "الإدارة تطالب بأسلوب هجومي ممتع، منافسة دائمة على الألقاب، وتصعيد مواهب شابة ترفع قيمة النادي."
                youthWeight = 20; attackWeight = 30; profitWeight = 15; compWeight = 35
                fiveYearGoal = "الحفاظ على صدارة الدوري والمنافسة السنوية على اللقب القاري خلال 5 مواسم."
            }
            rep >= 62 -> {
                philosophyName = "مشروع تنافسي متوازن"
                philosophySummary = "بناء فريق شاب قادر على اقتحام المربع الذهبي مع توازن مالي وتطوير تدريجي للمواهب."
                youthWeight = 30; attackWeight = 25; profitWeight = 20; compWeight = 25
                fiveYearGoal = "التأهل المنتظم للبطولات القارية والوصول لمركز مستدام ضمن الكبار."
            }
            else -> {
                philosophyName = "استدامة مالية وتطوير الشباب"
                philosophySummary = "أولوية الإدارة هي الربح المالي، تطوير الناشئين، وبقاء النادي في الدرجة مع كرة منظمة."
                youthWeight = 35; attackWeight = 15; profitWeight = 35; compWeight = 15
                fiveYearGoal = "تحقيق فائض مالي مستقر وبناء جيل شاب ينافس على الصعود/المراكز الدافئة."
            }
        }

        // Compute real progress for each pillar
        val youthProg = ((u23Ratio * 2.2) + if (state.academyLevel >= 3) 18 else state.academyLevel * 5)
            .roundToInt().coerceIn(10, 100)
        val attackProg = if (state.myTeam.played == 0) {
            (55 + attackingMentalityBonus).coerceIn(15, 100)
        } else {
            ((goalsPerMatch / 2.0) * 80.0 + attackingMentalityBonus).roundToInt().coerceIn(10, 100)
        }

        val wagesBill = ClubManagementEngine.estimatedWageBill(state)
        val healthyBudget = state.money >= 5
        val profitProg = when {
            state.money >= 35 -> 95
            state.money >= 15 -> 78
            state.money >= 5 -> 62
            state.money >= 0 -> 45
            else -> 20
        }.let { base ->
            if (wagesBill > 0f && state.money > 0) (base + if (healthyBudget) 4 else -8).coerceIn(10, 100)
            else base
        }

        val compProg = when {
            currentPos <= targetPos -> 92
            currentPos <= targetPos + 2 -> 70
            currentPos <= targetPos + 4 -> 48
            else -> 25
        }

        val pillars = listOf(
            ClubVisionPillar(
                id = "pillar_youth",
                type = VisionPillarType.YOUTH_DEVELOPMENT,
                title = "الاعتماد على الشباب",
                description = "رفع نسبة اللاعبين تحت 23 عاماً واستثمار الأكاديمية",
                importancePct = youthWeight,
                targetLabel = "≥ 30% تحت 23 سنة",
                currentLabel = "$u23Ratio% (متوسط ${String.format("%.1f", avgAge)} سنة)",
                progressPct = youthProg,
                isOnTrack = youthProg >= 55,
            ),
            ClubVisionPillar(
                id = "pillar_attack",
                type = VisionPillarType.ATTACKING_FOOTBALL,
                title = "كرة هجومية ممتعة",
                description = "معدل تهديفي مرتفع ونهج تكتيكي مبادر",
                importancePct = attackWeight,
                targetLabel = "≥ 1.6 هدف/مباراة",
                currentLabel = if (state.myTeam.played == 0) {
                    GameConstants.MENTALITIES.getOrElse(state.tactics.mentality) { "متوازن" }
                } else {
                    String.format("%.2f هدف/م", goalsPerMatch)
                },
                progressPct = attackProg,
                isOnTrack = attackProg >= 55,
            ),
            ClubVisionPillar(
                id = "pillar_profit",
                type = VisionPillarType.FINANCIAL_PROFIT,
                title = "الربح والاستقرار المالي",
                description = "الحفاظ على خزينة موجبة وضبط فاتورة الرواتب",
                importancePct = profitWeight,
                targetLabel = "خزينة موجبة وتوازن رواتب",
                currentLabel = ValuationEngine.formatEuroInt(state.money),
                progressPct = profitProg,
                isOnTrack = profitProg >= 55,
            ),
            ClubVisionPillar(
                id = "pillar_comp",
                type = VisionPillarType.COMPETITIVE_SUCCESS,
                title = "تحقيق الهدف الرياضي",
                description = "الوجود ضمن أول $targetPos في جدول الدوري",
                importancePct = compWeight,
                targetLabel = "مركز ≤ $targetPos",
                currentLabel = "المركز $currentPos",
                progressPct = compProg,
                isOnTrack = compProg >= 60,
            ),
        )

        val totalWeight = pillars.sumOf { it.importancePct }.coerceAtLeast(1)
        val overall = (pillars.sumOf { it.progressPct * it.importancePct } / totalWeight).coerceIn(0, 100)
        val patienceBonus = ((overall - 55) / 3).coerceIn(-12, 12)
        val feedback = when {
            overall >= 78 -> "الإدارة سعيدة جداً بتوافق عملك مع رؤية النادي الطويلة (+ثقة وصبر إضافي)."
            overall >= 58 -> "المشروع يسير في اتجاه مقبول؛ ركّز على الركائز المتراجعة لتعزيز وضعك."
            else -> "تحذير: الإدارة غير راضية عن ابتعاد الفريق عن رؤية النادي — ثقة المجلس تتآكل."
        }

        val updatedVision = ClubVisionState(
            philosophyName = philosophyName,
            philosophySummary = philosophySummary,
            fiveYearGoal = fiveYearGoal,
            pillars = pillars,
            overallAlignmentPct = overall,
            boardPatienceBonus = patienceBonus,
            lastEvaluatedRound = state.round,
            boardFeedback = feedback,
            philosophyRequestSeason = state.clubVision?.philosophyRequestSeason ?: 0,
        )
        return state.copy(clubVision = updatedVision)
    }

    /**
     * Evaluates vision periodically on matchdays and applies real trust impact.
     */
    fun onMatchdayVisionTick(state: GameState, roundCompleted: Int): Pair<GameState, List<String>> {
        val evaluated = evaluateVision(state)
        val v = evaluated.clubVision ?: return evaluated to emptyList()
        val notes = mutableListOf<String>()
        if (roundCompleted > 0 && roundCompleted % 5 == 0) {
            val trustShift = when {
                v.overallAlignmentPct >= 80 -> 4
                v.overallAlignmentPct >= 62 -> 1
                v.overallAlignmentPct < 45 -> -5
                else -> -2
            }
            val msg = "تقييم رؤية النادي (${v.overallAlignmentPct}%): ثقة الإدارة ${if (trustShift >= 0) "+$trustShift" else "$trustShift"}"
            notes.add("🏛️ $msg")
            val inboxMsg = InboxMessage(
                id = UUID.randomUUID().toString(),
                sender = "مجلس الإدارة",
                title = "تقرير توافق رؤية النادي",
                body = "${v.boardFeedback} ($msg)",
                category = InboxCategory.BOARD,
                day = evaluated.currentDay,
                season = evaluated.season,
                isRead = false,
                isUrgent = trustShift <= -4,
            )
            return evaluated.copy(
                trust = (evaluated.trust + trustShift).coerceIn(0, 100),
                inbox = (listOf(inboxMsg) + evaluated.inbox).take(40),
            ) to notes
        }
        return evaluated to notes
    }

    /**
     * Allows the manager to negotiate more patience/alignment focus with the board once per season.
     */
    fun requestBoardVisionSupport(state: GameState): Pair<GameState, String> {
        val ensured = evaluateVision(state)
        val v = ensured.clubVision ?: return ensured to "تعذر فتح ملف رؤية النادي"
        if (v.philosophyRequestSeason == ensured.season) {
            return ensured to "طلبت مراجعة رؤية الإدارة بالفعل هذا الموسم."
        }
        val approved = v.overallAlignmentPct >= 55 || ensured.trust >= 50
        val trustDelta = if (approved) 5 else -3
        val msg = if (approved) {
            "وافقت الإدارة على دعم مشروعك ومنحتك ثقة إضافية (+5)."
        } else {
            "رفضت الإدارة تعديل الرؤية بسبب تراجع المؤشرات الحالية (-3 ثقة)."
        }
        return ensured.copy(
            trust = (ensured.trust + trustDelta).coerceIn(0, 100),
            clubVision = v.copy(
                philosophyRequestSeason = ensured.season,
                boardFeedback = msg,
            ),
            news = (listOf("🏛️ $msg") + ensured.news).take(18),
        ) to msg
    }

    // ========================================================================
    // #6 STAFF MEETINGS
    // ========================================================================

    fun ensureMeeting(state: GameState): StaffMeetingState {
        val current = state.staffMeetings
        if (current != null && current.recommendations.isNotEmpty()) return current
        return conveneStaffMeeting(state).first.staffMeetings ?: StaffMeetingState()
    }

    fun conveneStaffMeeting(
        state: GameState,
        random: Random = Random.Default,
    ): Pair<GameState, String> {
        val staff = state.clubMgmt?.staff.orEmpty()
        fun staffNameFor(keyword: String, fallback: String): String =
            staff.firstOrNull { it.role.contains(keyword) }?.name ?: fallback

        val recs = mutableListOf<StaffMeetingRecommendation>()
        val players = state.myTeam.players

        // 1) Fitness / Fatigue recommendation
        val tired = players.take(11).filter { it.outMatches == 0 && it.fitness < 78 }.minByOrNull { it.fitness }
        if (tired != null) {
            recs.add(
                StaffMeetingRecommendation(
                    id = "rec_rest_${tired.id}_${state.round}",
                    staffRole = "مدرب اللياقة",
                    staffName = staffNameFor("لياقة", "رئيس الإعداد البدني"),
                    title = "إراحة ${GameEngine.shortName(tired.name)} لتفادي الإصابة",
                    reason = "انخفضت لياقته إلى ${tired.fitness}%؛ استمرار مشاركته يرفع خطر الإجهاد العضلي والإصابة.",
                    impactLabel = "+14 لياقة فورية • راحة يومين",
                    action = StaffRecommendationAction.REST_PLAYER,
                    targetPlayerId = tired.id,
                    targetPlayerName = tired.name,
                )
            )
        }

        // 2) Expiring contract recommendation
        val expiring = players.filter { !it.isLoanedIn && it.contractYears <= 1 && it.rating >= 66 }
            .maxByOrNull { it.rating }
        if (expiring != null) {
            recs.add(
                StaffMeetingRecommendation(
                    id = "rec_contract_${expiring.id}_${state.round}",
                    staffRole = "المدير الرياضي",
                    staffName = staffNameFor("رياضي", "المساعد الفني"),
                    title = "تجديد عقد ${GameEngine.shortName(expiring.name)}",
                    reason = "يتبقى موسم واحد فقط في عقده؛ التجديد الآن يحمي قيمته السوقية ويمنع رحيله مجاناً.",
                    impactLabel = "تمديد العقد إلى 3 مواسم",
                    action = StaffRecommendationAction.RENEW_CONTRACT,
                    targetPlayerId = expiring.id,
                    targetPlayerName = expiring.name,
                )
            )
        }

        // 3) Ready youth promotion
        val readyYouth = state.youthSquad.filter { it.player.rating >= 65 || it.scoutGrade == "A+" }
            .maxByOrNull { it.player.rating }
        if (readyYouth != null) {
            recs.add(
                StaffMeetingRecommendation(
                    id = "rec_youth_${readyYouth.player.id}_${state.round}",
                    staffRole = "رئيس الأكاديمية",
                    staffName = staffNameFor("شباب", "مدير قطاع الناشئين"),
                    title = "تصعيد الموهبة ${GameEngine.shortName(readyYouth.player.name)}",
                    reason = "تقييمه ${readyYouth.player.rating} (موهبة ${readyYouth.scoutGrade}) ويدعم رؤية النادي في الاعتماد على الشباب.",
                    impactLabel = "إضافة للفريق الأول + دعم الرؤية",
                    action = StaffRecommendationAction.PROMOTE_YOUTH,
                    targetPlayerId = readyYouth.player.id,
                    targetPlayerName = readyYouth.player.name,
                )
            )
        }

        // 4) Loan Watch recall recommendation
        val recallLoan = state.loanedOut.firstOrNull {
            it.recommendation == com.example.data.model.LoanCoachRecommendation.RECALL_NOW ||
                it.recommendation == com.example.data.model.LoanCoachRecommendation.READY_FIRST_TEAM
        }
        if (recallLoan != null) {
            recs.add(
                StaffMeetingRecommendation(
                    id = "rec_recall_${recallLoan.player.id}_${state.round}",
                    staffRole = "مدير الإعارات",
                    staffName = staffNameFor("كشاف", "منسق الإعارات"),
                    title = "استعادة ${GameEngine.shortName(recallLoan.player.name)} من ${recallLoan.destinationClub}",
                    reason = recallLoan.lastReportText.ifBlank { "أظهر مؤشرات تستدعي إعادته للنادي الآن." },
                    impactLabel = "عودة فورية للقائمة",
                    action = StaffRecommendationAction.RECALL_LOAN,
                    targetPlayerId = recallLoan.player.id,
                    targetPlayerName = recallLoan.player.name,
                )
            )
        }

        // 5) Work Permit alert
        val pendingPermitPlayer = players.firstOrNull {
            val st = LoanAndRegistrationEngine.workPermitFor(state, it, requireWorkPermit = true)
            st == com.example.data.model.WorkPermitStatus.PENDING ||
                st == com.example.data.model.WorkPermitStatus.REJECTED
        }
        if (pendingPermitPlayer != null) {
            recs.add(
                StaffMeetingRecommendation(
                    id = "rec_permit_${pendingPermitPlayer.id}_${state.round}",
                    staffRole = "المستشار القانوني",
                    staffName = "إدارة شؤون اللاعبين",
                    title = "تقديم طلب تصريح عمل لـ ${GameEngine.shortName(pendingPermitPlayer.name)}",
                    reason = "لا يمكن قيده في القائمة الرسمية دون تصريح عمل سارٍ.",
                    impactLabel = "معالجة فورية لتصريح العمل",
                    action = StaffRecommendationAction.APPLY_WORK_PERMIT,
                    targetPlayerId = pendingPermitPlayer.id,
                    targetPlayerName = pendingPermitPlayer.name,
                )
            )
        }

        // 6) Registration compliance recommendation
        val reg = state.competitions?.registrations?.firstOrNull { it.competitionKey == "league" }
        if (reg != null) {
            val report = LoanAndRegistrationEngine.complianceReport(state, reg)
            if (!report.isCompliant) {
                recs.add(
                    StaffMeetingRecommendation(
                        id = "rec_reg_${state.round}",
                        staffRole = "المساعد الفني",
                        staffName = staffNameFor("مساعد", "المساعد الأول"),
                        title = "إعادة تنظيم قائمة قيد الدوري",
                        reason = report.issues.firstOrNull() ?: "توجد مخالفات في قائمة التسجيل الحالية.",
                        impactLabel = "تعبئة قانونية ذكية للقائمة",
                        action = StaffRecommendationAction.AUTO_REGISTER,
                    )
                )
            }
        }

        // 7) Tactical / Morale / Training baseline advice so meetings always deliver real value
        if (recs.size < 3) {
            if (state.morale < 68) {
                recs.add(
                    StaffMeetingRecommendation(
                        id = "rec_morale_${state.round}_${random.nextInt(100)}",
                        staffRole = "المساعد الفني",
                        staffName = staffNameFor("مساعد", "المساعد الأول"),
                        title = "عقد جلسة تحفيز سريعة مع اللاعبين",
                        reason = "المعنويات عند ${state.morale}%؛ حديث إيجابي يرفع الانسجام قبل الجولة المقبلة.",
                        impactLabel = "+6 معنويات للفريق",
                        action = StaffRecommendationAction.ROTATE_MORALE,
                    )
                )
            } else {
                recs.add(
                    StaffMeetingRecommendation(
                        id = "rec_press_${state.round}_${random.nextInt(100)}",
                        staffRole = "المحلل التكتيكي",
                        staffName = staffNameFor("تكتيك", "محلل الأداء"),
                        title = "تعزيز الضغط العالي في التكتيك",
                        reason = "اللياقة البدنية تسمح بزيادة الضغط لاستعادة الكرة مبكراً وصناعة فرص أكثر.",
                        impactLabel = "تحويل الدفاع إلى ضغط متقدم",
                        action = StaffRecommendationAction.ENABLE_PRESSING,
                    )
                )
            }
        }
        if (recs.size < 3) {
            recs.add(
                StaffMeetingRecommendation(
                    id = "rec_train_${state.round}_${random.nextInt(100)}",
                    staffRole = "مدرب المهارات",
                    staffName = staffNameFor("لياقة", "رئيس التدريب"),
                    title = "تحويل تركيز التدريب للجاهزية البدنية",
                    reason = "توازن الأحمال التدريبية يحمي القوام الأساسي مع ازدحام جدول الموسم.",
                    impactLabel = "تركيز بدني ولياقة",
                    action = StaffRecommendationAction.ADJUST_TRAINING,
                )
            )
        }

        val prev = state.staffMeetings
        val meetingNum = (prev?.meetingNumber ?: 0) + 1
        val nextMeeting = StaffMeetingState(
            meetingNumber = meetingNum,
            lastMeetingRound = state.round,
            lastMeetingDay = state.currentDay,
            summaryNote = "اجتماع رقم $meetingNum: قدم الطاقم ${recs.size} توصيات بناءً على أحدث بيانات الفريق.",
            recommendations = recs.take(5),
            history = prev?.history.orEmpty().take(25),
        )
        val msg = "عُقد اجتماع الطاقم رقم $meetingNum (${recs.size} توصيات جديدة)."
        return state.copy(
            staffMeetings = nextMeeting,
            news = (listOf("🧑‍🤝‍🧑 $msg") + state.news).take(18),
        ) to msg
    }

    /**
     * Resolves a single staff recommendation (accept executes real logic; reject records decision).
     */
    fun resolveRecommendation(
        state: GameState,
        recId: String,
        accept: Boolean,
    ): Pair<GameState, String> {
        val ms = state.staffMeetings ?: return state to "لا يوجد اجتماع نشط"
        val rec = ms.recommendations.firstOrNull { it.id == recId } ?: return state to "التوصية غير موجودة"
        if (rec.resolved) return state to "تم البت في هذه التوصية مسبقاً"

        var working = state
        var outcomeNote: String

        if (!accept) {
            outcomeNote = "تم رفض توصية (${rec.staffRole})."
        } else {
            when (rec.action) {
                StaffRecommendationAction.REST_PLAYER -> {
                    val players = working.myTeam.players.map { p ->
                        if (p.id == rec.targetPlayerId) {
                            p.copy(
                                fitness = (p.fitness + 14).coerceAtMost(100),
                                condition = (p.condition + 10).coerceAtMost(100),
                                personalRestDaysLeft = 2,
                            )
                        } else p
                    }
                    val teams = working.teams.toMutableList().apply {
                        this[working.myClubIndex] = working.myTeam.copy(players = players)
                    }
                    working = working.copy(teams = teams)
                    outcomeNote = "تمت إراحة ${GameEngine.shortName(rec.targetPlayerName)} (+14 لياقة)."
                }
                StaffRecommendationAction.RENEW_CONTRACT -> {
                    val players = working.myTeam.players.map { p ->
                        if (p.id == rec.targetPlayerId) p.copy(contractYears = 3) else p
                    }
                    val teams = working.teams.toMutableList().apply {
                        this[working.myClubIndex] = working.myTeam.copy(players = players)
                    }
                    working = working.copy(teams = teams)
                    outcomeNote = "تم تجديد عقد ${GameEngine.shortName(rec.targetPlayerName)} لـ 3 مواسم."
                }
                StaffRecommendationAction.PROMOTE_YOUTH -> {
                    val res = GameEngine.promoteYouthPlayer(working, rec.targetPlayerId)
                    working = res.first
                    outcomeNote = res.second
                }
                StaffRecommendationAction.RECALL_LOAN -> {
                    val res = GameEngine.recallLoanedPlayer(working, rec.targetPlayerId)
                    working = res.first
                    outcomeNote = res.second
                }
                StaffRecommendationAction.APPLY_WORK_PERMIT -> {
                    val res = LoanAndRegistrationEngine.applyForWorkPermit(working, rec.targetPlayerId)
                    working = res.first
                    outcomeNote = res.second
                }
                StaffRecommendationAction.AUTO_REGISTER -> {
                    val res = LoanAndRegistrationEngine.autoFillRegistration(working, "league")
                    working = res.first
                    outcomeNote = res.second
                }
                StaffRecommendationAction.ROTATE_MORALE -> {
                    working = working.copy(morale = (working.morale + 6).coerceIn(0, 100))
                    outcomeNote = "تم عقد الجلسة التحفيزية (+6 معنويات)."
                }
                StaffRecommendationAction.ENABLE_PRESSING -> {
                    working = working.copy(
                        tactics = working.tactics.copy(defStyle = 3) // ضغط مستمر
                    )
                    outcomeNote = "تم رفع الأسلوب الدفاعي إلى ضغط مستمر."
                }
                StaffRecommendationAction.ADJUST_TRAINING -> {
                    working = working.copy(youthFocus = YouthFocus.PHYSICAL)
                    outcomeNote = "تم تحويل تركيز التطوير إلى الجانب البدني واللياقة."
                }
            }
        }

        val updatedRecs = ms.recommendations.map {
            if (it.id == recId) it.copy(resolved = true, accepted = accept, resolutionNote = outcomeNote)
            else it
        }
        val historyEntry = StaffMeetingHistoryEntry(
            round = working.round,
            season = working.season,
            title = rec.title,
            staffRole = rec.staffRole,
            accepted = accept,
            outcomeNote = outcomeNote,
        )
        val updatedState = working.copy(
            staffMeetings = ms.copy(
                recommendations = updatedRecs,
                history = (listOf(historyEntry) + ms.history).take(25),
            )
        )
        return updatedState to outcomeNote
    }
}
