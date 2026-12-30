package com.example.data.engine

import com.example.data.model.CompetitionRegistration
import com.example.data.model.GameState
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.LoanCoachRecommendation
import com.example.data.model.LoanedPlayer
import com.example.data.model.Player
import com.example.data.model.PlayerRegistrationInfo
import com.example.data.model.RegistrationComplianceReport
import com.example.data.model.RegistrationRuleSpec
import com.example.data.model.SquadEligibilityGroup
import com.example.data.model.WorkPermitStatus
import java.util.UUID
import kotlin.math.max
import kotlin.random.Random

/**
 * Real engine powering:
 * - Phase 1 Item #7: Loan Watch (reports, ratings, goals/assists, form, coach recommendations)
 * - Phase 1 Item #8: Registration lists, Homegrown / Club-Trained / U21 exemptions,
 *   foreign limits, and Work Permit applications.
 */
object LoanAndRegistrationEngine {

    // ========================================================================
    // #7 LOAN WATCH
    // ========================================================================

    /**
     * Updates matchday telemetry, cumulative stats, average rating, form label,
     * Arabic report text, and coach recommendation for a loaned-out player.
     */
    fun advanceLoanWatchReport(
        loan: LoanedPlayer,
        updatedPlayer: Player,
        minutesPlayedNow: Int,
        random: Random = Random.Default,
    ): LoanedPlayer {
        val played = minutesPlayedNow >= 25
        val newApps = loan.appearances + if (played) 1 else 0
        val ratingDelta = ((updatedPlayer.rating - 68) * 0.025f) + (random.nextFloat() * 1.4f - 0.6f)
        val matchRating = (6.3f + ratingDelta).coerceIn(5.2f, 9.2f)
        val newAvgRating = if (loan.appearances <= 0) {
            matchRating
        } else {
            ((loan.avgRating * loan.appearances) + matchRating) / newApps.coerceAtLeast(1)
        }

        val goalProb = when (updatedPlayer.group) {
            "هجوم" -> 0.42
            "وسط" -> 0.16
            "دفاع" -> 0.05
            else -> 0.0
        }
        val assistProb = when (updatedPlayer.group) {
            "وسط" -> 0.28
            "هجوم" -> 0.20
            "دفاع" -> 0.08
            else -> 0.01
        }
        val gNow = if (played && random.nextDouble() < goalProb) 1 else 0
        val aNow = if (played && random.nextDouble() < assistProb) 1 else 0
        val newGoals = loan.goals + gNow
        val newAssists = loan.assists + aNow
        val growth = updatedPlayer.rating - loan.startingRating

        val formLabel = when {
            newAvgRating >= 7.5f -> "ممتاز"
            newAvgRating >= 6.9f -> "جيد جداً"
            newAvgRating >= 6.3f -> "مستقر"
            else -> "متذبذب"
        }

        val recommendation = when {
            growth >= 2 || (newAvgRating >= 7.4f && updatedPlayer.rating >= 74) ->
                LoanCoachRecommendation.READY_FIRST_TEAM
            newApps >= 3 && newAvgRating < 6.0f ->
                LoanCoachRecommendation.RECALL_NOW
            !played && loan.matchesRemaining <= loan.totalMatches / 2 ->
                LoanCoachRecommendation.MONITOR
            else -> LoanCoachRecommendation.KEEP_ON_LOAN
        }

        val report = buildString {
            append("شارك ${newApps} مباراة في ${loan.destinationClub}")
            if (newGoals > 0 || newAssists > 0) {
                append(" ($newGoals هدف • $newAssists صناعة)")
            }
            append(" بتقييم ${String.format("%.1f", newAvgRating)}")
            when (recommendation) {
                LoanCoachRecommendation.READY_FIRST_TEAM -> append(" — تطور واضح ويستحق فرصة في الفريق الأول.")
                LoanCoachRecommendation.RECALL_NOW -> append(" — دقائقه وأداؤه دون المتوقع، يُنصح باسترجاعه.")
                LoanCoachRecommendation.MONITOR -> append(" — يحتاج متابعة أسبوعية لمعدل مشاركته.")
                LoanCoachRecommendation.KEEP_ON_LOAN -> append(" — يتطور بشكل طبيعي ومفيد.")
            }
        }

        return loan.copy(
            player = updatedPlayer,
            appearances = newApps,
            goals = newGoals,
            assists = newAssists,
            avgRating = newAvgRating,
            formLabel = formLabel,
            lastReportText = report,
            recommendation = recommendation,
        )
    }

    fun loanSummaryStats(loans: List<LoanedPlayer>): Triple<Int, Float, Int> {
        if (loans.isEmpty()) return Triple(0, 0f, 0)
        val avg = loans.map { it.avgRating }.average().toFloat()
        val totalGrowth = loans.sumOf { (it.player.rating - it.startingRating).coerceAtLeast(0) }
        return Triple(loans.size, avg, totalGrowth)
    }

    // ========================================================================
    // #8 REGISTRATION LISTS, HOMEGROWN, FOREIGN & WORK PERMITS
    // ========================================================================

    fun ruleSpecFor(state: GameState, competitionKey: String): RegistrationRuleSpec {
        val code = LeaguePyramidEngine.countryCodeOf(state.leagueSlug).lowercase()
        val spec = LeaguePyramidEngine.ruleForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val compName = when (competitionKey) {
            "cup" -> state.competitions?.domesticCup?.name ?: "الكأس المحلي"
            "continental" -> state.competitions?.continental?.tournamentName ?: "البطولة القارية"
            else -> spec.nameAr
        }
        val minHomegrown = when {
            competitionKey == "continental" -> 8
            code == "eng" -> 8
            code == "esp" || code == "ita" || code == "ger" || code == "fra" -> 6
            else -> 4
        }
        val maxForeign = when {
            competitionKey == "cup" -> spec.foreignPlayerLimit
            code == "eng" -> 17
            code == "esp" -> 3
            code == "ksa" -> 8
            else -> spec.foreignPlayerLimit
        }
        val maxPlayers = when (competitionKey) {
            "cup" -> max(25, spec.squadLimit)
            "continental" -> 25
            else -> spec.squadLimit
        }
        val requireWorkPermit = code == "eng" || code == "ksa" || code == "egy"
        return RegistrationRuleSpec(
            competitionKey = competitionKey,
            competitionName = compName,
            maxPlayers = maxPlayers,
            maxForeign = maxForeign,
            minHomegrown = minHomegrown,
            requireWorkPermit = requireWorkPermit,
            u21Exempt = true,
        )
    }

    fun isForeignPlayer(state: GameState, player: Player): Boolean {
        val localKey = LeaguePyramidEngine.localNationalityKeyword(
            LeaguePyramidEngine.countryCodeOf(state.leagueSlug)
        )
        if (localKey.isBlank() || player.nationality.isBlank()) return false
        return !player.nationality.contains(localKey, ignoreCase = true)
    }

    fun classifyEligibility(state: GameState, player: Player): SquadEligibilityGroup {
        if (player.age <= 21) return SquadEligibilityGroup.U21_EXEMPT
        val isForeign = isForeignPlayer(state, player)
        if (isForeign) return SquadEligibilityGroup.FOREIGN
        // Local player: club-trained if promoted/young long tenure proxy (age <= 24 or high loyalty)
        return if (player.age <= 24 || player.contractYears >= 4) {
            SquadEligibilityGroup.CLUB_TRAINED
        } else {
            SquadEligibilityGroup.HOMEGROWN
        }
    }

    fun workPermitFor(state: GameState, player: Player, requireWorkPermit: Boolean): WorkPermitStatus {
        if (!requireWorkPermit || !isForeignPlayer(state, player)) {
            return WorkPermitStatus.NOT_REQUIRED
        }
        state.workPermits[player.id]?.let { return it }
        // Default save-safe rule: existing strong squad foreigners already hold granted permits;
        // newly-signed very low-rating/young unestablished foreigners may need approval.
        val code = LeaguePyramidEngine.countryCodeOf(state.leagueSlug).lowercase()
        return if (code == "eng" && player.rating < 68 && player.age < 23 && player.adaptationMatchesLeft > 0) {
            WorkPermitStatus.PENDING
        } else {
            WorkPermitStatus.GRANTED
        }
    }

    fun evaluatePlayerRegistration(
        state: GameState,
        player: Player,
        spec: RegistrationRuleSpec,
        registeredIds: Set<String>,
    ): PlayerRegistrationInfo {
        val elig = classifyEligibility(state, player)
        val permit = workPermitFor(state, player, spec.requireWorkPermit)
        val isReg = player.id in registeredIds
        val warning = when {
            permit == WorkPermitStatus.PENDING -> "بانتظار تصريح العمل"
            permit == WorkPermitStatus.REJECTED -> "مرفوض — قدّم استئنافاً"
            else -> ""
        }
        val canReg = permit != WorkPermitStatus.PENDING && permit != WorkPermitStatus.REJECTED
        return PlayerRegistrationInfo(
            playerId = player.id,
            eligibility = elig,
            workPermit = permit,
            isRegistered = isReg,
            canRegister = canReg,
            warning = warning,
        )
    }

    fun complianceReport(
        state: GameState,
        registration: CompetitionRegistration,
    ): RegistrationComplianceReport {
        val spec = ruleSpecFor(state, registration.competitionKey)
        val regIds = registration.registeredPlayerIds.toSet()
        val players = state.myTeam.players
        val infos = players.map { evaluatePlayerRegistration(state, it, spec, regIds) }
        val regInfos = infos.filter { it.isRegistered }

        val hgCount = regInfos.count {
            it.eligibility == SquadEligibilityGroup.HOMEGROWN ||
                it.eligibility == SquadEligibilityGroup.CLUB_TRAINED
        }
        val ctCount = regInfos.count { it.eligibility == SquadEligibilityGroup.CLUB_TRAINED }
        val u21Count = infos.count { it.eligibility == SquadEligibilityGroup.U21_EXEMPT }
        val foreignCount = regInfos.count { it.eligibility == SquadEligibilityGroup.FOREIGN }
        val pendingPermits = infos.count {
            it.workPermit == WorkPermitStatus.PENDING || it.workPermit == WorkPermitStatus.REJECTED
        }

        val issues = mutableListOf<String>()
        if (regIds.size > spec.maxPlayers) {
            issues.add("تجاوز الحد الأقصى للقائمة (${regIds.size}/${spec.maxPlayers})")
        }
        if (foreignCount > spec.maxForeign) {
            issues.add("تجاوز حد الأجانب ($foreignCount/${spec.maxForeign})")
        }
        val seniorCount = regInfos.count { it.eligibility != SquadEligibilityGroup.U21_EXEMPT }
        if (seniorCount >= 18 && hgCount < spec.minHomegrown) {
            issues.add("اللاعبون المحليون أقل من المطلوب ($hgCount/${spec.minHomegrown})")
        }
        val regWithoutPermit = regInfos.count {
            it.workPermit == WorkPermitStatus.PENDING || it.workPermit == WorkPermitStatus.REJECTED
        }
        if (regWithoutPermit > 0) {
            issues.add("$regWithoutPermit لاعب مسجل بدون تصريح عمل سارٍ")
        }

        return RegistrationComplianceReport(
            spec = spec,
            registeredCount = regIds.size,
            homegrownCount = hgCount,
            clubTrainedCount = ctCount,
            u21ExemptCount = u21Count,
            foreignCount = foreignCount,
            pendingPermitsCount = pendingPermits,
            issues = issues,
        )
    }

    /**
     * Automatically fills the competition squad list prioritizing homegrown minimum,
     * foreign cap, valid work permits, and highest player ratings.
     */
    fun autoFillRegistration(
        state: GameState,
        competitionKey: String,
    ): Pair<GameState, String> {
        val comps = state.competitions ?: return state to "بيانات البطولات غير متاحة"
        val regs = CalendarAndDrawsEngine.ensureRegistrations(state).toMutableList()
        val idx = regs.indexOfFirst { it.competitionKey == competitionKey }
        if (idx < 0) return state to "المسابقة غير موجودة"
        val cur = regs[idx]
        if (cur.isLocked) return state to "انتهى موعد قيد القائمة لهذه المسابقة"

        val spec = ruleSpecFor(state, competitionKey)
        val sorted = state.myTeam.players.sortedByDescending { it.rating }
        val chosen = mutableListOf<String>()
        var foreignUsed = 0
        var hgUsed = 0

        fun canPick(p: Player): Boolean {
            if (p.id in chosen || chosen.size >= spec.maxPlayers) return false
            val permit = workPermitFor(state, p, spec.requireWorkPermit)
            if (permit == WorkPermitStatus.PENDING || permit == WorkPermitStatus.REJECTED) return false
            val elig = classifyEligibility(state, p)
            if (elig == SquadEligibilityGroup.FOREIGN && foreignUsed >= spec.maxForeign) return false
            return true
        }

        // Pass 1: secure minimum homegrown quota
        sorted.filter {
            val e = classifyEligibility(state, it)
            e == SquadEligibilityGroup.HOMEGROWN || e == SquadEligibilityGroup.CLUB_TRAINED
        }.forEach { p ->
            if (hgUsed < spec.minHomegrown && canPick(p)) {
                chosen.add(p.id)
                hgUsed++
            }
        }
        // Pass 2: always include goalkeepers (up to 2) for safety
        sorted.filter { it.group == "حارس" }.take(2).forEach { p ->
            if (canPick(p)) {
                chosen.add(p.id)
                if (classifyEligibility(state, p) == SquadEligibilityGroup.FOREIGN) foreignUsed++
            }
        }
        // Pass 3: fill remaining slots by highest rating
        sorted.forEach { p ->
            if (canPick(p)) {
                chosen.add(p.id)
                val e = classifyEligibility(state, p)
                if (e == SquadEligibilityGroup.FOREIGN) foreignUsed++
                if (e == SquadEligibilityGroup.HOMEGROWN || e == SquadEligibilityGroup.CLUB_TRAINED) hgUsed++
            }
        }

        regs[idx] = cur.copy(
            maxPlayers = spec.maxPlayers,
            maxForeign = spec.maxForeign,
            registeredPlayerIds = chosen,
        )
        val msg = "تم تنظيم قائمة ${spec.competitionName}: ${chosen.size}/${spec.maxPlayers} لاعب (محليون: $hgUsed • أجانب: $foreignUsed/${spec.maxForeign})"
        return state.copy(
            competitions = comps.copy(registrations = regs),
            news = (listOf("📋 $msg") + state.news).take(18),
        ) to msg
    }

    /**
     * Submits/appeals a work permit for a foreign player.
     * Evaluation is transparent and based on rating, age, and club reputation.
     */
    fun applyForWorkPermit(
        state: GameState,
        playerId: String,
    ): Pair<GameState, String> {
        val player = state.myTeam.players.firstOrNull { it.id == playerId }
            ?: return state to "اللاعب غير موجود"
        val clubRep = EconomyEngine.effectiveClubReputation(state)
        val score = player.rating + (if (player.age >= 23) 6 else 0) + (clubRep / 12)
        val currentStatus = state.workPermits[playerId]
        val approved = score >= 74 || currentStatus == WorkPermitStatus.REJECTED

        val nextStatus = if (approved) WorkPermitStatus.GRANTED else WorkPermitStatus.REJECTED
        val updatedPermits = state.workPermits.toMutableMap().apply { put(playerId, nextStatus) }
        val msg = if (approved) {
            "تم اعتماد تصريح العمل للاعب ${GameEngine.shortName(player.name)} وأصبح متاحاً للقيد."
        } else {
            "رُفض تصريح العمل لـ ${GameEngine.shortName(player.name)} (التقييم $score/74). يمكنك تقديم استئناف جديد."
        }
        val inboxMsg = InboxMessage(
            id = UUID.randomUUID().toString(),
            sender = "الشؤون القانونية",
            title = if (approved) "موافقة على تصريح عمل" else "رفض مبدئي لتصريح عمل",
            body = msg,
            category = InboxCategory.SQUAD,
            day = state.currentDay,
            season = state.season,
            isRead = false,
            isUrgent = !approved,
        )
        return state.copy(
            workPermits = updatedPermits,
            inbox = (listOf(inboxMsg) + state.inbox).take(40),
            news = (listOf("🪪 $msg") + state.news).take(18),
        ) to msg
    }
}
