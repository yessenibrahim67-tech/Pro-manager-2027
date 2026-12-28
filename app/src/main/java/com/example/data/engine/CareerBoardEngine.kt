package com.example.data.engine

import com.example.data.model.CareerBoardState
import com.example.data.model.CoachingLicence
import com.example.data.model.FacilityUpgradeProject
import com.example.data.model.GameState
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.InterviewOption
import com.example.data.model.InterviewQuestion
import com.example.data.model.JobOffer
import com.example.data.model.MonthlyFinanceReport
import com.example.data.model.NationalTeamJobOffer
import com.example.data.model.TrophyRecord
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

object CareerBoardEngine {

    const val FACILITY_STADIUM = "stadium"
    const val FACILITY_TRAINING = "training"
    const val FACILITY_MEDICAL = "medical"

    fun ensureInitial(state: GameState): GameState {
        val current = state.careerBoard
        val fanLabel = deriveFanExpectation(state)
        if (current != null) {
            val clubs = if (state.myTeam.club in current.careerClubsHistory) {
                current.careerClubsHistory
            } else {
                current.careerClubsHistory + state.myTeam.club
            }
            val syncedTrophies = syncExistingTrophies(state, current.trophies)
            val updated = if (
                current.fanExpectationLabel != fanLabel ||
                clubs !== current.careerClubsHistory ||
                syncedTrophies.size != current.trophies.size
            ) {
                current.copy(
                    fanExpectationLabel = fanLabel,
                    careerClubsHistory = clubs,
                    trophies = syncedTrophies,
                )
            } else {
                current
            }
            return if (updated === current) state else state.copy(careerBoard = updated)
        }

        val baseRep = ((EconomyEngine.effectiveClubReputation(state) * 0.52) + 12 + (state.stats.wins * 1.5))
            .toInt()
            .coerceIn(25, 80)

        val fresh = CareerBoardState(
            managerReputation = baseRep,
            licence = CoachingLicence.NATIONAL_C,
            boardWarnings = 0,
            maxBoardWarnings = 3,
            fanExpectationLabel = fanLabel,
            activeUpgrades = emptyList(),
            monthlyReports = emptyList(),
            trophies = syncExistingTrophies(state, emptyList()),
            merchandiseTotal = 0f,
            youthCostTotal = 0f,
            travelCostTotal = 0f,
            penalizedObjectiveIds = emptySet(),
            activeNationalJob = "",
            lastMonthReportRound = state.round,
            careerClubsHistory = listOf(state.myTeam.club),
        )
        return state.copy(careerBoard = fresh)
    }

    private fun syncExistingTrophies(state: GameState, existing: List<TrophyRecord>): List<TrophyRecord> {
        val compTrophies = state.competitions?.trophies.orEmpty()
        if (compTrophies.isEmpty()) return existing
        val existingTitles = existing.map { "${it.title}_${it.season}" }.toMutableSet()
        val extra = mutableListOf<TrophyRecord>()
        compTrophies.forEach { t ->
            val key = "${t}_${state.season}"
            if (key !in existingTitles && existing.none { it.title == t }) {
                extra.add(
                    TrophyRecord(
                        title = t,
                        season = state.season,
                        clubName = state.myTeam.club,
                        detail = "موسم ${state.season}",
                    )
                )
                existingTitles.add(key)
            }
        }
        return if (extra.isEmpty()) existing else existing + extra
    }

    fun deriveFanExpectation(state: GameState): String {
        val obj = state.seasonObjective
        val ranked = runCatching { GameEngine.standings(state) }.getOrNull()
        val pos = ranked?.indexOfFirst { it.id == state.myTeam.id }?.plus(1)?.coerceAtLeast(1) ?: obj
        return when {
            state.round == 0 && obj == 1 -> "الجماهير تنتظر المنافسة على اللقب"
            state.round == 0 && obj <= 3 -> "الجماهير تتطلع لمقعد قاري وأداء ممتع"
            pos <= obj -> "الجماهير راضية عن المسار الحالي (المركز $pos)"
            pos <= obj + 3 -> "الجماهير تطالب بتحسن النتائج للوصول للمركز $obj"
            else -> "غضب جماهيري متصاعد بسبب تراجع الترتيب (المركز $pos)"
        }
    }

    fun startTimedUpgrade(state: GameState, facilityKey: String): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val cb = ensured.careerBoard ?: return ensured to "تعذر بدء التطوير"
        val cm = ensured.clubMgmt ?: ClubManagementEngine.ensureInitial(ensured).clubMgmt!!

        val (currentLevel, cost, rounds, label) = when (facilityKey) {
            FACILITY_STADIUM -> Quad(ensured.stadiumLevel, ensured.stadiumLevel * 8, 6, "تطوير الملعب الرئيسي")
            FACILITY_TRAINING -> Quad(cm.trainingLevel, cm.trainingLevel * 6, 4, "تطوير مرافق التدريب")
            FACILITY_MEDICAL -> Quad(cm.medicalLevel, cm.medicalLevel * 5, 3, "تطوير المركز الطبي")
            else -> return ensured to "منشأة غير معروفة"
        }

        if (currentLevel >= 5) {
            return ensured to "$label وصل بالفعل لأقصى مستوى (5/5)"
        }
        if (cb.activeUpgrades.any { it.facilityKey == facilityKey }) {
            val active = cb.activeUpgrades.first { it.facilityKey == facilityKey }
            return ensured to "$label قيد الإنشاء حالياً (متبقي ${active.roundsRemaining} جولات)"
        }
        if (ensured.money < cost) {
            return ensured to "الميزانية غير كافية لـ$label (المطلوب ${ValuationEngine.formatEuroInt(cost)})"
        }

        val targetLevel = currentLevel + 1
        val project = FacilityUpgradeProject(
            facilityKey = facilityKey,
            label = label,
            targetLevel = targetLevel,
            roundsTotal = rounds,
            roundsRemaining = rounds,
            costPaid = cost,
        )
        val msg = "بدأ $label إلى المستوى $targetLevel/5 (${ValuationEngine.formatEuroInt(cost)}) — يكتمل خلال $rounds جولات"
        return ensured.copy(
            money = ensured.money - cost,
            news = (listOf(msg) + ensured.news).take(18),
            careerBoard = cb.copy(activeUpgrades = cb.activeUpgrades + project),
        ) to msg
    }

    fun onMatchdayTick(
        state: GameState,
        isHome: Boolean,
        won: Boolean,
        draw: Boolean,
        roundCompleted: Int,
    ): Pair<GameState, List<String>> {
        val ensured = ensureInitial(state)
        val cb = ensured.careerBoard ?: return ensured to emptyList()
        val cm = ensured.clubMgmt
        val tier = ensured.competitions?.leagueTier ?: 1
        val profile = EconomyEngine.profileForLeague(ensured.leagueSlug, tier)
        val rep = EconomyEngine.effectiveClubReputation(ensured)
        val newsList = mutableListOf<String>()
        val newInbox = mutableListOf<InboxMessage>()

        // 1) Merchandise income, Youth academy upkeep, Away travel cost
        val merchIncome = ((0.06f + (rep / 220f) + (ensured.stadiumLevel * 0.03f) + if (won) 0.04f else 0f) * profile.revenueScale)
            .coerceIn(0.03f, 2.5f)
        val youthCost = ((0.02f + ensured.academyLevel * 0.02f + ensured.youthSquad.size * 0.005f) * profile.revenueScale)
            .coerceIn(0.01f, 0.9f)
        val travelCost = if (isHome) {
            0f
        } else {
            ((0.03f + (4 - tier.coerceIn(1, 3)) * 0.025f) * profile.revenueScale).coerceIn(0.02f, 0.6f)
        }

        val netFloat = merchIncome - youthCost - travelCost
        val totalFraction = ensured.balanceFraction + netFloat
        val wholeDelta = totalFraction.toInt()
        val nextFraction = totalFraction - wholeDelta

        // 2) Advance active facility construction projects
        var stadiumLvl = ensured.stadiumLevel
        var trainingLvl = cm?.trainingLevel ?: 1
        var medicalLvl = cm?.medicalLevel ?: 1
        val remainingUpgrades = mutableListOf<FacilityUpgradeProject>()

        cb.activeUpgrades.forEach { proj ->
            val rem = proj.roundsRemaining - 1
            if (rem <= 0) {
                when (proj.facilityKey) {
                    FACILITY_STADIUM -> stadiumLvl = max(stadiumLvl, proj.targetLevel).coerceAtMost(5)
                    FACILITY_TRAINING -> trainingLvl = max(trainingLvl, proj.targetLevel).coerceAtMost(5)
                    FACILITY_MEDICAL -> medicalLvl = max(medicalLvl, proj.targetLevel).coerceAtMost(5)
                }
                val doneMsg = "اكتمل ${proj.label} بنجاح! المستوى الجديد: ${proj.targetLevel}/5"
                newsList.add(doneMsg)
                newInbox.add(
                    InboxMessage(
                        id = "fac_done_${proj.facilityKey}_${roundCompleted}_${ensured.season}",
                        sender = "إدارة المنشآت",
                        title = "اكتمل ${proj.label}",
                        body = "انتهت أعمال الإنشاء ووصلت المنشأة إلى المستوى ${proj.targetLevel}/5، وأصبح تأثيرها فعّالاً فوراً.",
                        category = InboxCategory.BOARD,
                        day = ensured.currentDay,
                        season = ensured.season,
                        isRead = false,
                        isUrgent = false,
                    )
                )
            } else {
                remainingUpgrades.add(proj.copy(roundsRemaining = rem))
            }
        }

        // 3) Objective deadline penalties & board warnings
        var trustAfter = ensured.trust
        var repAfter = cb.managerReputation + when {
            won -> 1
            draw -> 0
            else -> -1
        }
        var warningsAfter = cb.boardWarnings
        val penalizedIds = cb.penalizedObjectiveIds.toMutableSet()

        cm?.objectives?.forEach { obj ->
            if (!obj.completed && !obj.claimed && roundCompleted >= obj.deadlineRound && obj.id !in penalizedIds) {
                penalizedIds.add(obj.id)
                warningsAfter = (warningsAfter + 1).coerceAtMost(cb.maxBoardWarnings)
                trustAfter = (trustAfter - 7).coerceAtLeast(0)
                repAfter = (repAfter - 3).coerceAtLeast(10)
                val warnTitle = "تحذير رسمي من الإدارة ($warningsAfter/${cb.maxBoardWarnings})"
                val warnBody = "لم يتحقق هدف \"${obj.title}\" قبل الجولة ${obj.deadlineRound}. تم خصم 7% من الثقة وتوجيه إنذار رسمي." +
                    if (warningsAfter >= cb.maxBoardWarnings) " أي تعثر إضافي قد يؤدي للإقالة!" else ""
                newsList.add("تحذير إدارة: فشل هدف \"${obj.title}\" ($warningsAfter/${cb.maxBoardWarnings})")
                newInbox.add(
                    InboxMessage(
                        id = "warn_${obj.id}_$roundCompleted",
                        sender = "مجلس الإدارة",
                        title = warnTitle,
                        body = warnBody,
                        category = InboxCategory.BOARD,
                        day = ensured.currentDay,
                        season = ensured.season,
                        isRead = false,
                        isUrgent = true,
                    )
                )
                if (warningsAfter >= cb.maxBoardWarnings) {
                    trustAfter = min(trustAfter, 15)
                }
            }
        }

        // 4) Monthly financial snapshot every 4 rounds
        val updatedMerch = cb.merchandiseTotal + merchIncome
        val updatedYouth = cb.youthCostTotal + youthCost
        val updatedTravel = cb.travelCostTotal + travelCost
        var lastMonthRound = cb.lastMonthReportRound
        val monthlyReports = cb.monthlyReports.toMutableList()

        if (roundCompleted > 0 && roundCompleted >= lastMonthRound + 4) {
            val totals = ensured.financeTotals
            val mIncome = totals.totalIncome + updatedMerch
            val mExpense = totals.totalExpense + updatedYouth + updatedTravel
            val mNet = mIncome - mExpense
            val monthIndex = ((roundCompleted - 1) / 4) + 1
            val summary = if (mNet >= 0f) {
                "فائض مالي قدره ${ValuationEngine.formatEuroFloat(mNet)} — التوازن مستقر"
            } else {
                "عجز مالي قدره ${ValuationEngine.formatEuroFloat(-mNet)} — يُنصح بضبط الرواتب"
            }
            monthlyReports.add(
                0,
                MonthlyFinanceReport(
                    monthIndex = monthIndex,
                    season = ensured.season,
                    income = mIncome,
                    expenses = mExpense,
                    net = mNet,
                    merchandiseIncome = updatedMerch,
                    youthCost = updatedYouth,
                    travelCost = updatedTravel,
                    ffpStatus = ensured.ffpStatus.label,
                    summary = summary,
                )
            )
            lastMonthRound = roundCompleted
            newsList.add("صدر التقرير المالي الشهري رقم $monthIndex: $summary")
        }

        val updatedCm = cm?.copy(trainingLevel = trainingLvl, medicalLevel = medicalLvl)
        val updatedCb = cb.copy(
            managerReputation = repAfter.coerceIn(10, 99),
            boardWarnings = warningsAfter,
            fanExpectationLabel = deriveFanExpectation(ensured.copy(trust = trustAfter)),
            activeUpgrades = remainingUpgrades,
            monthlyReports = monthlyReports.take(12),
            trophies = syncExistingTrophies(ensured, cb.trophies),
            merchandiseTotal = updatedMerch,
            youthCostTotal = updatedYouth,
            travelCostTotal = updatedTravel,
            penalizedObjectiveIds = penalizedIds,
            lastMonthReportRound = lastMonthRound,
        )

        val nextState = ensured.copy(
            money = (ensured.money + wholeDelta).coerceAtLeast(0),
            balanceFraction = nextFraction,
            stadiumLevel = stadiumLvl,
            trust = trustAfter,
            clubMgmt = updatedCm,
            careerBoard = updatedCb,
            inbox = (newInbox + ensured.inbox).take(40),
        )
        return nextState to newsList
    }

    fun upgradeLicence(state: GameState): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val cb = ensured.careerBoard ?: return ensured to "تعذر تحديث الرخصة"
        val next = cb.licence.next() ?: return ensured to "أنت تمتلك أعلى رخصة تدريبية (Pro) بالفعل!"
        val wins = ensured.stats.wins
        if (wins < next.requiredWins) {
            return ensured to "مطلوب ${next.requiredWins} انتصار لفتح ${next.label} (حالياً $wins)"
        }
        if (ensured.money < next.costMillions) {
            return ensured to "الميزانية غير كافية لدورة ${next.label} (${ValuationEngine.formatEuroInt(next.costMillions)})"
        }

        val updatedCb = cb.copy(
            licence = next,
            managerReputation = (cb.managerReputation + next.reputationBonus).coerceAtMost(99),
        )
        val msg = "مبروك! حصلت على ${next.label} (+${next.reputationBonus} سمعة تدريبية)"
        val inboxMsg = InboxMessage(
            id = "lic_${next.name}_${UUID.randomUUID().toString().take(6)}",
            sender = "اتحاد المدربين",
            title = "اعتماد ${next.label}",
            body = "تم اجتياز الدورة بنجاح ومنحك ${next.label}. سترفع هذه الرخصة سمعتك وجودة العروض التدريبية المتاحة لك.",
            category = InboxCategory.NEWS,
            day = ensured.currentDay,
            season = ensured.season,
            isRead = false,
        )
        return ensured.copy(
            money = ensured.money - next.costMillions,
            careerBoard = updatedCb,
            inbox = listOf(inboxMsg) + ensured.inbox,
            news = (listOf(msg) + ensured.news).take(18),
        ) to msg
    }

    fun recordTrophy(state: GameState, title: String, season: Int = state.season, detail: String = ""): GameState {
        val ensured = ensureInitial(state)
        val cb = ensured.careerBoard ?: return ensured
        if (cb.trophies.any { it.title == title && it.season == season }) return ensured
        val record = TrophyRecord(
            title = title,
            season = season,
            clubName = ensured.myTeam.club,
            detail = detail.ifBlank { "موسم $season مع ${ensured.myTeam.club}" },
        )
        return ensured.copy(
            careerBoard = cb.copy(
                trophies = listOf(record) + cb.trophies,
                managerReputation = (cb.managerReputation + 5).coerceAtMost(99),
            )
        )
    }

    fun buildInterviewQuestions(offer: JobOffer): List<InterviewQuestion> = listOf(
        InterviewQuestion(
            id = "int_style",
            prompt = "ما الفلسفة التي ستقود بها ${offer.clubName} في الموسم الأول؟",
            options = listOf(
                InterviewOption("att", "كرة هجومية وإمتاع الجماهير", bonusBudgetMillions = 2, bonusTrust = 3, bonusReputation = 2, feedback = "الإدارة والجماهير تحمست لرؤيتك الهجومية (+2م ميزانية)."),
                InterviewOption("bal", "توازن تكتيكي وتحقيق النتائج", bonusBudgetMillions = 1, bonusTrust = 6, bonusReputation = 1, feedback = "رؤية عملية نالت ثقة مجلس الإدارة (+6% ثقة)."),
                InterviewOption("youth", "الاعتماد على الشباب وبناء المشروع", bonusBudgetMillions = 3, bonusTrust = 2, bonusReputation = 1, feedback = "الإدارة دعمت مشروعك بميزانية إضافية (+3م)."),
            ),
        ),
        InterviewQuestion(
            id = "int_goal",
            prompt = "ما تعهدك الأول تجاه هدف النادي: \"${offer.targetDesc}\"؟",
            options = listOf(
                InterviewOption("commit", "أعد بتحقيق الهدف وتجاوزه", bonusTrust = 6, bonusReputation = 2, feedback = "ثقة عالية من رئيس النادي في التزامك."),
                InterviewOption("steady", "سأعمل خطوة بخطوة مع تطوير الفريق", bonusTrust = 4, bonusBudgetMillions = 1, feedback = "هدوءك وخبرتك أقنعت أعضاء المجلس."),
            ),
        ),
    )

    fun acceptJobWithInterview(
        state: GameState,
        offer: JobOffer,
        bonusBudgetMillions: Int,
        bonusTrust: Int,
        bonusReputation: Int,
    ): GameState {
        val baseAccepted = ClubManagementEngine.acceptJobOffer(state, offer)
        val ensured = ensureInitial(baseAccepted)
        val cb = ensured.careerBoard ?: return baseAccepted
        val updatedClubs = if (baseAccepted.myTeam.club in cb.careerClubsHistory) {
            cb.careerClubsHistory
        } else {
            cb.careerClubsHistory + baseAccepted.myTeam.club
        }
        return ensured.copy(
            money = (ensured.money + bonusBudgetMillions).coerceAtLeast(1),
            trust = (ensured.trust + bonusTrust).coerceIn(20, 100),
            careerBoard = cb.copy(
                managerReputation = (cb.managerReputation + bonusReputation).coerceIn(10, 99),
                boardWarnings = 0,
                penalizedObjectiveIds = emptySet(),
                careerClubsHistory = updatedClubs,
            ),
        )
    }

    fun availableNationalJobOffer(state: GameState): NationalTeamJobOffer? {
        val cb = state.careerBoard ?: return null
        val nation = state.competitions?.nationalTeam?.nationName?.ifBlank { "المنتخب الوطني" } ?: "المنتخب الوطني"
        if (cb.activeNationalJob == nation) return null
        val rank = state.competitions?.nationalTeam?.fifaRank ?: 35
        val unlocked = cb.managerReputation >= 60 || cb.licence.ordinal >= CoachingLicence.CONTINENTAL_A.ordinal
        return if (unlocked) {
            NationalTeamJobOffer(
                nationName = nation,
                fifaRank = rank,
                targetDesc = "قيادة منتخب $nation في التصفيات القارية",
                reputationRequired = 60,
                reputationBonus = 6,
            )
        } else {
            null
        }
    }

    fun acceptNationalJob(state: GameState, offer: NationalTeamJobOffer): Pair<GameState, String> {
        val ensured = ensureInitial(state)
        val cb = ensured.careerBoard ?: return ensured to "تعذر قبول المهمة الوطنية"
        val msg = "تم تعيينك مدرباً لمنتخب ${offer.nationName} بجانب عملك مع ${ensured.myTeam.club}"
        val inboxMsg = InboxMessage(
            id = "nat_job_${ensured.season}_${UUID.randomUUID().toString().take(5)}",
            sender = "اتحاد كرة القدم",
            title = "تكليف رسمي بتدريب منتخب ${offer.nationName}",
            body = "اختارك الاتحاد بناءً على سمعتك (${cb.managerReputation}/99) ورخصتك (${cb.licence.shortLabel}). الهدف: ${offer.targetDesc}.",
            category = InboxCategory.BOARD,
            day = ensured.currentDay,
            season = ensured.season,
            isRead = false,
            isUrgent = false,
        )
        return ensured.copy(
            careerBoard = cb.copy(
                activeNationalJob = offer.nationName,
                managerReputation = (cb.managerReputation + offer.reputationBonus).coerceAtMost(99),
            ),
            inbox = listOf(inboxMsg) + ensured.inbox,
            news = (listOf(msg) + ensured.news).take(18),
        ) to msg
    }

    /**
     * Returns the first urgent inbox message that explicitly requires a player decision
     * before continuing to the next match.
     */
    fun blockingInboxDecision(state: GameState): InboxMessage? =
        state.inbox.firstOrNull { it.isUrgent && it.requiresAction && it.resolvedLabel.isEmpty() && it.actions.isNotEmpty() }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
