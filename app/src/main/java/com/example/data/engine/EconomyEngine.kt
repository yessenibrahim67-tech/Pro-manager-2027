package com.example.data.engine

import com.example.data.model.AgentRelationship
import com.example.data.model.ClubDebt
import com.example.data.model.DealReaction
import com.example.data.model.EconomySeasonTotals
import com.example.data.model.FfpStatus
import com.example.data.model.FinanceCategory
import com.example.data.model.FinanceLedgerEntry
import com.example.data.model.GameState
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import com.example.data.model.LeagueEconomyProfile
import com.example.data.model.Player
import com.example.data.model.PlayerCareerEntry
import com.example.data.model.PrizeScheduleItem
import com.example.data.model.RelegationClauseSummary
import com.example.data.model.Team
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

object EconomyEngine {

    private val BANK_LENDERS = listOf(
        "بنك الاستثمار الرياضي",
        "المؤسسة القارية للتمويل",
        "صندوق تطوير الأندية",
    )

    fun profileForLeague(leagueSlug: String, tier: Int = 1): LeagueEconomyProfile {
        val safeTier = tier.coerceIn(1, 3)
        val tierMult = when (safeTier) {
            1 -> 1.0f
            2 -> 0.52f
            else -> 0.28f
        }
        val base = when {
            leagueSlug.startsWith("eng.1") -> LeagueEconomyProfile(
                leagueSlug = leagueSlug, label = "الدوري الإنجليزي (بريميرليغ)", tier = safeTier,
                revenueScale = 3.2f, wageScale = 3.0f, budgetScale = 2.8f,
                tvRightsPerSeason = 98f, prizePoolBase = 85, ffpWageRatioLimit = 0.78f,
                ffpNetLossLimit = 35f, minSafeBudget = 5, maxHealthyBudget = 280,
            )
            leagueSlug.startsWith("esp.1") || leagueSlug.startsWith("ger.1") ||
                leagueSlug.startsWith("ita.1") || leagueSlug.startsWith("fra.1") -> LeagueEconomyProfile(
                leagueSlug = leagueSlug, label = "دوري أوروبي كبير", tier = safeTier,
                revenueScale = 2.5f, wageScale = 2.3f, budgetScale = 2.2f,
                tvRightsPerSeason = 68f, prizePoolBase = 62, ffpWageRatioLimit = 0.76f,
                ffpNetLossLimit = 28f, minSafeBudget = 4, maxHealthyBudget = 220,
            )
            leagueSlug.startsWith("ksa.1") -> LeagueEconomyProfile(
                leagueSlug = leagueSlug, label = "دوري روشن السعودي", tier = safeTier,
                revenueScale = 1.95f, wageScale = 1.9f, budgetScale = 2.0f,
                tvRightsPerSeason = 36f, prizePoolBase = 44, ffpWageRatioLimit = 0.82f,
                ffpNetLossLimit = 24f, minSafeBudget = 4, maxHealthyBudget = 175,
            )
            leagueSlug.startsWith("por.1") || leagueSlug.startsWith("ned.1") ||
                leagueSlug.startsWith("tur.1") || leagueSlug.startsWith("bra.1") ||
                leagueSlug.startsWith("arg.1") || leagueSlug.startsWith("usa.1") -> LeagueEconomyProfile(
                leagueSlug = leagueSlug, label = "دوري محترف من الدرجة الأولى", tier = safeTier,
                revenueScale = 1.45f, wageScale = 1.35f, budgetScale = 1.4f,
                tvRightsPerSeason = 24f, prizePoolBase = 32, ffpWageRatioLimit = 0.75f,
                ffpNetLossLimit = 16f, minSafeBudget = 2, maxHealthyBudget = 125,
            )
            leagueSlug.startsWith("egy") || leagueSlug.startsWith("mar") ||
                leagueSlug.startsWith("tun") || leagueSlug.startsWith("alg") ||
                leagueSlug.startsWith("rsa") || leagueSlug.isBlank() -> LeagueEconomyProfile(
                leagueSlug = leagueSlug.ifBlank { "egy.1" }, label = "دوري أفريقي ممتاز", tier = safeTier,
                revenueScale = 1.0f, wageScale = 1.0f, budgetScale = 1.0f,
                tvRightsPerSeason = 12f, prizePoolBase = 20, ffpWageRatioLimit = 0.75f,
                ffpNetLossLimit = 12f, minSafeBudget = 1, maxHealthyBudget = 72,
            )
            else -> LeagueEconomyProfile(
                leagueSlug = leagueSlug, label = "دوري تنافسي إقليمي", tier = safeTier,
                revenueScale = 0.85f, wageScale = 0.85f, budgetScale = 0.85f,
                tvRightsPerSeason = 9.5f, prizePoolBase = 16, ffpWageRatioLimit = 0.74f,
                ffpNetLossLimit = 10f, minSafeBudget = 1, maxHealthyBudget = 55,
            )
        }
        return base.copy(
            tier = safeTier,
            revenueScale = base.revenueScale * tierMult,
            wageScale = base.wageScale * (if (safeTier == 1) 1f else if (safeTier == 2) 0.66f else 0.44f),
            budgetScale = base.budgetScale * tierMult,
            tvRightsPerSeason = (base.tvRightsPerSeason * tierMult).coerceAtLeast(2.2f),
            prizePoolBase = (base.prizePoolBase * tierMult).roundToInt().coerceAtLeast(5),
            ffpNetLossLimit = (base.ffpNetLossLimit * tierMult).coerceAtLeast(4f),
            maxHealthyBudget = (base.maxHealthyBudget * tierMult).roundToInt().coerceAtLeast(18),
        )
    }

    fun effectivePlayerReputation(player: Player): Int {
        if (player.reputation > 0) return player.reputation.coerceIn(20, 99)
        val base = ((player.rating - 40) * 1.45f).roundToInt()
        val ageMod = when {
            player.age <= 21 -> -4
            player.age in 25..29 -> 4
            player.age >= 33 -> -2
            else -> 0
        }
        val goalMod = (player.goals / 4).coerceAtMost(8)
        return (base + ageMod + goalMod).coerceIn(22, 97)
    }

    fun initialClubReputation(team: Team, leagueSlug: String, tier: Int = 1): Int {
        val avgRating = if (team.players.isEmpty()) 64.0 else team.players.sortedByDescending { it.rating }.take(11).map { it.rating }.average()
        val profileBonus = when {
            leagueSlug.startsWith("eng.1") -> 12
            leagueSlug.startsWith("esp.1") || leagueSlug.startsWith("ger.1") || leagueSlug.startsWith("ita.1") -> 10
            leagueSlug.startsWith("fra.1") || leagueSlug.startsWith("ksa.1") -> 6
            else -> 0
        }
        val tierPenalty = (tier - 1) * 10
        return (avgRating - 8 + profileBonus - tierPenalty).roundToInt().coerceIn(32, 96)
    }

    fun initialClubBudget(team: Team, leagueSlug: String, tier: Int = 1): Float {
        val rep = if (team.reputation > 0) team.reputation else initialClubReputation(team, leagueSlug, tier)
        val fin = WorldTransferCatalog.leagueTierOf(leagueSlug).coerceIn(1, 5)
        return ValuationEngine.calculateClubTransferBudget(team.club, leagueSlug, rep, tier, fin).toFloat()
    }

    fun effectiveClubReputation(state: GameState): Int {
        return if (state.clubReputation > 0) state.clubReputation.coerceIn(25, 99)
        else initialClubReputation(state.myTeam, state.leagueSlug, state.competitions?.leagueTier ?: 1)
    }

    fun playerAdaptationPenalty(player: Player): Int {
        if (player.adaptationMatchesLeft <= 0 || player.adaptationTotal <= 0) return 0
        val ratio = player.adaptationMatchesLeft.toFloat() / player.adaptationTotal.toFloat()
        return when {
            ratio > 0.65f -> 3
            ratio > 0.3f -> 2
            else -> 1
        }
    }

    fun applyAdaptationProgressOnMatch(
        players: List<Player>,
        playedPlayerIds: Set<String>,
        assistantLevel: Int = 1,
    ): List<Player> {
        val speedBoost = if (assistantLevel >= 4) 2 else 1
        return players.map { p ->
            if (p.adaptationMatchesLeft > 0 && p.id in playedPlayerIds) {
                val left = (p.adaptationMatchesLeft - speedBoost).coerceAtLeast(0)
                p.copy(
                    adaptationMatchesLeft = left,
                    adaptationOrigin = if (left == 0) "" else p.adaptationOrigin,
                )
            } else {
                p
            }
        }
    }

    /**
     * Scales annual wage realistically by rating, age, league profile, and optional relegation clause.
     */
    fun realisticPlayerWagePerSeason(player: Player, profile: LeagueEconomyProfile, forceRecalc: Boolean = false): Float {
        if (!forceRecalc && player.annualWage > 0f) {
            return player.annualWage.coerceAtLeast(0.03f)
        }
        val fin = WorldTransferCatalog.leagueTierOf(profile.leagueSlug).coerceIn(1, 5)
        return ValuationEngine.calculatePlayerWageMillions(
            player = player,
            leagueSlug = profile.leagueSlug,
            clubFinPower = fin,
            clubRep = 70,
            tier = profile.tier,
        )
    }

    fun squadWagePerMatch(team: Team, state: GameState): Float {
        val profile = profileForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val rounds = state.totalRounds.coerceAtLeast(18)
        val annualTotal = team.players.sumOf { realisticPlayerWagePerSeason(it, profile).toDouble() }.toFloat()
        val raw = annualTotal / rounds
        val capPerMatch = (profile.tvRightsPerSeason / rounds) * 1.95f
        return raw.coerceIn(0.12f, max(0.45f, capPerMatch))
    }

    fun staffSalaryPerMatch(state: GameState): Float {
        val profile = profileForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val staff = state.clubMgmt?.staff.orEmpty()
        if (staff.isEmpty()) return 0.14f * profile.wageScale.coerceAtMost(2.2f)
        val baseSum = staff.sumOf { (it.level * 0.055).coerceAtLeast(0.04) }.toFloat()
        return baseSum * (0.75f + profile.wageScale * 0.25f)
    }

    fun facilityMaintenancePerMatch(state: GameState): Float {
        val cm = state.clubMgmt
        val profile = profileForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val levelsSum = state.stadiumLevel +
            (cm?.trainingLevel ?: 1) +
            (cm?.medicalLevel ?: 1) +
            state.academyLevel +
            state.scoutLevel
        return levelsSum * 0.042f * (0.7f + profile.revenueScale * 0.3f)
    }

    fun matchTicketIncome(state: GameState, isHome: Boolean): Float {
        val profile = profileForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val rep = effectiveClubReputation(state)
        val repFactor = (rep / 72f).coerceIn(0.55f, 1.55f)
        val ticketLvl = state.clubMgmt?.ticketLevel ?: 1
        val ticketPriceMult = ClubManagementEngine.ticketMultiplier(ticketLvl)
        val attendanceFactor = when (ticketLvl) {
            0 -> 1.12f
            2 -> 0.84f
            else -> 1.0f
        }
        val moraleFactor = (0.85f + (state.morale / 100f) * 0.25f)
        val venueFactor = if (isHome) 1.0f else 0.16f
        val base = (0.16f + state.stadiumLevel * 0.13f) * profile.revenueScale * repFactor * ticketPriceMult * attendanceFactor * moraleFactor * venueFactor
        return ((base * 100f).roundToInt() / 100f).coerceAtLeast(0.03f)
    }

    fun matchTvIncome(state: GameState): Float {
        val profile = profileForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val rep = effectiveClubReputation(state)
        val rounds = state.totalRounds.coerceAtLeast(18)
        val repMult = (0.68f + (rep / 100f) * 0.50f)
        val perMatch = (profile.tvRightsPerSeason / rounds) * 0.78f * repMult
        return ((perMatch * 100f).roundToInt() / 100f).coerceAtLeast(0.06f)
    }

    fun matchSponsorIncome(state: GameState, won: Boolean): Float {
        val profile = profileForLeague(state.leagueSlug, state.competitions?.leagueTier ?: 1)
        val cm = state.clubMgmt
        val rep = effectiveClubReputation(state)
        val repMult = (0.68f + (rep / 100f) * 0.45f)
        val base = if (cm == null || cm.sponsors.isEmpty()) {
            0.16f * profile.revenueScale
        } else {
            cm.sponsors.sumOf { it.perMatchIncome.toDouble() }.toFloat() * (0.28f + 0.20f * profile.revenueScale.coerceAtMost(2.5f))
        }
        val winBonus = if (won) {
            (cm?.sponsors?.sumOf { it.bonusOnWin } ?: 0) * 0.18f * profile.revenueScale.coerceAtMost(2.0f)
        } else 0f
        return ((base * repMult + winBonus) * 100f).roundToInt() / 100f
    }

    fun debtServicePerMatch(state: GameState): Float {
        if (state.debts.isEmpty()) return 0f
        val rounds = state.totalRounds.coerceAtLeast(18)
        val total = state.debts.sumOf { (it.paymentPerSeason / rounds).toDouble() }.toFloat()
        return ((total * 100f).roundToInt() / 100f).coerceAtLeast(0f)
    }

    fun ensureEconomyInitialized(state: GameState, applyStartingBudget: Boolean = false): GameState {
        val tier = state.competitions?.leagueTier ?: 1
        val profile = profileForLeague(state.leagueSlug, tier)

        val initializedTeams = state.teams.mapIndexed { idx, team ->
            val rep = if (!applyStartingBudget && team.reputation > 0) team.reputation else initialClubReputation(team, state.leagueSlug, tier)
            val bud = if (!applyStartingBudget && team.budgetMillions > 0f) team.budgetMillions else {
                if (idx == state.myClubIndex && !applyStartingBudget) state.money.toFloat()
                else initialClubBudget(team.copy(reputation = rep), state.leagueSlug, tier)
            }
            val updatedPlayers = team.players.map { p ->
                val pRep = if (!applyStartingBudget && p.reputation > 0) p.reputation else effectivePlayerReputation(p)
                val wage = if (!applyStartingBudget && p.annualWage > 0f) p.annualWage else realisticPlayerWagePerSeason(p, profile, forceRecalc = applyStartingBudget)
                val hist = p.careerHistory.ifEmpty {
                    listOf(
                        PlayerCareerEntry(
                            season = state.season,
                            clubName = team.club,
                            leagueName = state.leagueName,
                            appearances = 0,
                            goals = p.goals,
                            avgRating = p.form,
                            note = if (p.isRealPlayer) "بداية المسيرة المسجلة" else "ضمن قائمة النادي",
                        )
                    )
                }
                p.copy(reputation = pRep, annualWage = wage, careerHistory = hist)
            }
            team.copy(reputation = rep, budgetMillions = bud, players = updatedPlayers)
        }

        val myTeamUpdated = initializedTeams[state.myClubIndex.coerceIn(initializedTeams.indices)]
        val clubRep = if (state.clubReputation > 0) state.clubReputation else myTeamUpdated.reputation
        val newMoney = if (applyStartingBudget) myTeamUpdated.budgetMillions.roundToInt().coerceAtLeast(profile.minSafeBudget + 2) else state.money

        val initialSchedule = if (state.prizeSchedule.isEmpty()) {
            val midRound = (state.totalRounds / 2).coerceAtLeast(8)
            val endRound = state.totalRounds.coerceAtLeast(16)
            val tvBonus = (profile.tvRightsPerSeason * 0.14f).roundToInt().coerceAtLeast(1)
            listOf(
                PrizeScheduleItem(
                    id = "pz_tv_mid_s${state.season}",
                    competition = "حقوق البث",
                    description = "دفعة البث التلفزيوني لمنتصف الموسم",
                    amount = tvBonus,
                    dueRound = midRound,
                ),
                PrizeScheduleItem(
                    id = "pz_tv_end_s${state.season}",
                    competition = "حقوق البث",
                    description = "الدفعة الختامية لحقوق البث",
                    amount = (tvBonus * 0.85f).roundToInt().coerceAtLeast(1),
                    dueRound = endRound - 1,
                ),
            )
        } else state.prizeSchedule

        val initialDebts = if (applyStartingBudget && clubRep >= 70 && state.debts.isEmpty()) {
            val loanAmt = (profile.tvRightsPerSeason * 0.30f).roundToInt().coerceIn(3, 28)
            listOf(
                ClubDebt(
                    id = "debt_init_s${state.season}",
                    lenderName = BANK_LENDERS.first(),
                    principalRemaining = loanAmt.toFloat(),
                    annualInterestPct = 7,
                    paymentPerSeason = ((loanAmt * 1.21f) / 4f * 10f).roundToInt() / 10f,
                    remainingSeasons = 4,
                    purpose = "تمويل تطوير الملعب والمرافق",
                )
            )
        } else state.debts

        return state.copy(
            teams = initializedTeams.mapIndexed { i, t ->
                if (i == state.myClubIndex) t.copy(budgetMillions = newMoney.toFloat(), debtMillions = initialDebts.sumOf { it.principalRemaining.toDouble() }.toFloat())
                else t
            },
            money = newMoney,
            clubReputation = clubRep,
            debts = initialDebts,
            prizeSchedule = initialSchedule,
        )
    }

    fun takeBankLoan(state: GameState, amountMillions: Int, seasons: Int = 3): Pair<GameState, String> {
        val safeAmt = amountMillions.coerceIn(2, 40)
        val safeSeasons = seasons.coerceIn(2, 5)
        val tier = state.competitions?.leagueTier ?: 1
        val profile = profileForLeague(state.leagueSlug, tier)
        val maxDebt = (profile.tvRightsPerSeason * 1.2f).roundToInt().coerceAtLeast(12)
        val currentDebt = state.debts.sumOf { it.principalRemaining.toDouble() }.toFloat()
        if (currentDebt + safeAmt > maxDebt) {
            return state to "البنك رفض القرض — تجاوزت سقف المديونية الآمن (${maxDebt}م)"
        }
        val interestPct = if (state.ffpStatus == FfpStatus.COMPLIANT) 7 else 11
        val totalRepay = safeAmt * (1f + interestPct / 100f * (safeSeasons * 0.65f))
        val perSeason = ((totalRepay / safeSeasons) * 10f).roundToInt() / 10f
        val debt = ClubDebt(
            id = "debt_${UUID.randomUUID().toString().take(8)}",
            lenderName = BANK_LENDERS.random(),
            principalRemaining = safeAmt.toFloat(),
            annualInterestPct = interestPct,
            paymentPerSeason = perSeason,
            remainingSeasons = safeSeasons,
            purpose = "سيولة وتدعيم الفريق",
        )
        val updatedDebts = state.debts + debt
        val ledger = (listOf(
            FinanceLedgerEntry(state.season, state.round + 1, FinanceCategory.DEBT, "قرض بنكي (${debt.lenderName})", safeAmt.toFloat())
        ) + state.financeLedger).take(60)
        val msg = "🏦 تم الحصول على قرض بقيمة +${safeAmt}م يسدد على $safeSeasons مواسم (${perSeason}م/موسم)"
        return state.copy(
            money = state.money + safeAmt,
            debts = updatedDebts,
            financeLedger = ledger,
            news = (listOf(msg) + state.news).take(18),
            teams = syncMyTeamFinance(state.teams, state.myClubIndex, (state.money + safeAmt).toFloat(), updatedDebts.sumOf { it.principalRemaining.toDouble() }.toFloat()),
        ) to msg
    }

    fun repayDebtEarly(state: GameState, debtId: String): Pair<GameState, String> {
        val debt = state.debts.firstOrNull { it.id == debtId } ?: return state to "القرض غير موجود"
        val repayAmt = debt.principalRemaining.roundToInt().coerceAtLeast(1)
        if (state.money < repayAmt) return state to "السيولة غير كافية لسداد القرض مبكراً (${repayAmt}م)"
        val remaining = state.debts.filterNot { it.id == debtId }
        val ledger = (listOf(
            FinanceLedgerEntry(state.season, state.round + 1, FinanceCategory.DEBT, "سداد مبكر (${debt.lenderName})", -repayAmt.toFloat())
        ) + state.financeLedger).take(60)
        val newMoney = state.money - repayAmt
        val msg = "✅ تم سداد قرض ${debt.lenderName} مبكراً (-${repayAmt}م) وتوفير الفوائد!"
        return state.copy(
            money = newMoney,
            debts = remaining,
            trust = min(100, state.trust + 4),
            financeTotals = state.financeTotals.copy(debtExpense = state.financeTotals.debtExpense + repayAmt),
            financeLedger = ledger,
            news = (listOf(msg) + state.news).take(18),
            teams = syncMyTeamFinance(state.teams, state.myClubIndex, newMoney.toFloat(), remaining.sumOf { it.principalRemaining.toDouble() }.toFloat()),
        ) to msg
    }

    /**
     * Runs once after each league match:
     * - Calculates real Tickets, TV, Sponsors, Due Prize Tranches vs Wages, Staff, Facilities, Debt
     * - Evaluates Financial Fair Play
     * - Simulates realistic AI club finances across the league (bounded so no club gets absurdly rich or broke)
     */
    fun matchEconomyTick(
        state: GameState,
        isHome: Boolean,
        won: Boolean,
        draw: Boolean,
        roundCompleted: Int,
        random: Random = Random.Default,
    ): Pair<GameState, List<String>> {
        val ensured = ensureEconomyInitialized(state)
        val profile = profileForLeague(ensured.leagueSlug, ensured.competitions?.leagueTier ?: 1)
        val notes = mutableListOf<String>()
        val newLedger = ensured.financeLedger.toMutableList()

        val ticketInc = matchTicketIncome(ensured, isHome)
        val tvInc = matchTvIncome(ensured)
        val sponsorInc = matchSponsorIncome(ensured, won)
        val winDrawPrize = if (won) 0.28f * profile.revenueScale.coerceAtMost(2.0f) else if (draw) 0.10f * profile.revenueScale.coerceAtMost(2.0f) else 0f

        val wagesOut = squadWagePerMatch(ensured.myTeam, ensured)
        val staffOut = staffSalaryPerMatch(ensured)
        val facilityOut = facilityMaintenancePerMatch(ensured)
        val debtOut = debtServicePerMatch(ensured)

        // Check scheduled prize tranches due on or before this round
        var prizeTranchePaid = 0
        val updatedSchedule = ensured.prizeSchedule.map { item ->
            if (!item.paid && roundCompleted >= item.dueRound) {
                prizeTranchePaid += item.amount
                notes.add("💰 دفعة جائزة مستحقة: ${item.description} (+${item.amount}م)")
                newLedger.add(0, FinanceLedgerEntry(ensured.season, roundCompleted, FinanceCategory.PRIZE, item.description, item.amount.toFloat()))
                item.copy(paid = true)
            } else item
        }

        val totalCashIn = ticketInc + tvInc + sponsorInc + winDrawPrize + prizeTranchePaid
        val totalCashOut = wagesOut + staffOut + facilityOut + debtOut

        val combinedBalance = ensured.balanceFraction + totalCashIn - totalCashOut
        val wholeDelta = combinedBalance.toInt()
        val newBalanceFraction = combinedBalance - wholeDelta
        var newMoney = max(0, ensured.money + wholeDelta)
        var newDebts = ensured.debts
        var newTrust = ensured.trust
        var newFfpStatus = ensured.ffpStatus
        var newFfpWarnings = ensured.ffpWarnings
        var newEmbargo = (ensured.ffpEmbargoRoundsLeft - 1).coerceAtLeast(0)
        var newPointsDeducted = ensured.ffpPointsDeducted
        var newFfpNote = ensured.ffpLastNote
        var newFfpFines = ensured.financeTotals.ffpFines
        var newTeams = ensured.teams
        val newInbox = ensured.inbox.toMutableList()

        // Emergency credit line if cash hits zero while expenses exceeded cash
        if (ensured.money + wholeDelta < 0) {
            val shortfall = abs(ensured.money + wholeDelta).coerceAtLeast(1)
            newMoney = 0
            val existingEmergency = newDebts.firstOrNull { it.id.startsWith("debt_overdraft_") }
            newDebts = if (existingEmergency != null) {
                newDebts.map {
                    if (it.id == existingEmergency.id) it.copy(
                        principalRemaining = (it.principalRemaining + shortfall).coerceAtMost(profile.tvRightsPerSeason),
                        paymentPerSeason = (((it.principalRemaining + shortfall) * 1.15f) / 3f * 10f).roundToInt() / 10f,
                    ) else it
                }
            } else {
                newDebts + ClubDebt(
                    id = "debt_overdraft_${ensured.season}",
                    lenderName = "تسهيل بنكي طارئ",
                    principalRemaining = shortfall.toFloat(),
                    annualInterestPct = 12,
                    paymentPerSeason = ((shortfall * 1.25f) / 3f * 10f).roundToInt() / 10f,
                    remainingSeasons = 3,
                    purpose = "تغطية عجز السيولة",
                )
            }
            notes.add("⚠️ عجز سيولة! تم تفعيل تسهيل بنكي طارئ بقيمة ${shortfall}م")
        }

        val updatedTotals = ensured.financeTotals.copy(
            ticketIncome = ensured.financeTotals.ticketIncome + ticketInc,
            tvIncome = ensured.financeTotals.tvIncome + tvInc,
            sponsorIncome = ensured.financeTotals.sponsorIncome + sponsorInc,
            prizeIncome = ensured.financeTotals.prizeIncome + winDrawPrize + prizeTranchePaid,
            wageExpense = ensured.financeTotals.wageExpense + wagesOut,
            staffExpense = ensured.financeTotals.staffExpense + staffOut,
            facilityExpense = ensured.financeTotals.facilityExpense + facilityOut,
            debtExpense = ensured.financeTotals.debtExpense + debtOut,
        )

        newLedger.add(0, FinanceLedgerEntry(ensured.season, roundCompleted, FinanceCategory.TICKETS, if (isHome) "تذاكر مباراة الأرض" else "حصة التذاكر خارج الأرض", ticketInc))
        newLedger.add(0, FinanceLedgerEntry(ensured.season, roundCompleted, FinanceCategory.TV, "حقوق البث (جولة $roundCompleted)", tvInc))
        if (sponsorInc > 0f) {
            newLedger.add(0, FinanceLedgerEntry(ensured.season, roundCompleted, FinanceCategory.SPONSORS, "رعاية${if (won) " + مكافأة فوز" else ""}", sponsorInc))
        }
        newLedger.add(0, FinanceLedgerEntry(ensured.season, roundCompleted, FinanceCategory.WAGES, "رواتب اللاعبين", -wagesOut))
        newLedger.add(0, FinanceLedgerEntry(ensured.season, roundCompleted, FinanceCategory.STAFF, "الطاقم الفني", -staffOut))
        newLedger.add(0, FinanceLedgerEntry(ensured.season, roundCompleted, FinanceCategory.FACILITIES, "صيانة المرافق", -facilityOut))
        if (debtOut > 0f) {
            newLedger.add(0, FinanceLedgerEntry(ensured.season, roundCompleted, FinanceCategory.DEBT, "خدمة الديون", -debtOut))
        }

        // Financial Fair Play periodic review (every 6 rounds and end of season)
        val shouldReviewFfp = roundCompleted % 6 == 0 || roundCompleted >= ensured.totalRounds
        if (shouldReviewFfp && roundCompleted >= 6) {
            val wageRatio = updatedTotals.wageToRevenueRatio
            val netLoss = -updatedTotals.seasonNet
            val overWage = wageRatio > profile.ffpWageRatioLimit
            val overLoss = netLoss > profile.ffpNetLossLimit
            when {
                overLoss && netLoss > profile.ffpNetLossLimit * 1.45f -> {
                    newFfpWarnings += 1
                    val fine = (profile.ffpNetLossLimit * 0.25f).roundToInt().coerceAtLeast(1)
                    newMoney = max(0, newMoney - fine)
                    newFfpFines += fine
                    newTrust = max(5, newTrust - 6)
                    if (newFfpWarnings >= 2) {
                        newFfpStatus = FfpStatus.EMBARGO
                        newEmbargo = max(newEmbargo, 4)
                        newPointsDeducted += 3
                        newFfpNote = "مخالفة جسيمة للعب المالي النظيف! غرامة ${fine}م + حظر قيد 4 جولات + خصم 3 نقاط."
                        newTeams = newTeams.map { t ->
                            if (t.id == ensured.myTeam.id) t.copy(points = (t.points - 3).coerceAtLeast(0)) else t
                        }
                    } else {
                        newFfpStatus = FfpStatus.BREACH
                        newEmbargo = max(newEmbargo, 2)
                        newFfpNote = "تجاوزت حد الخسائر (${String.format("%.1f", netLoss)}م)! غرامة ${fine}م وحظر قيد جولتين."
                    }
                    notes.add("⚖️ FFP: $newFfpNote")
                    newLedger.add(0, FinanceLedgerEntry(ensured.season, roundCompleted, FinanceCategory.FFP_FINE, "غرامة اللعب المالي النظيف", -fine.toFloat()))
                    newInbox.add(0, InboxMessage(
                        id = UUID.randomUUID().toString(),
                        sender = "لجنة اللعب المالي النظيف",
                        title = "قرار انضباطي مالي!",
                        body = newFfpNote,
                        category = InboxCategory.BOARD,
                        day = ensured.currentDay,
                        season = ensured.season,
                        isUrgent = true,
                    ))
                }
                overWage || overLoss -> {
                    newFfpStatus = FfpStatus.WARNING
                    newFfpWarnings += 1
                    newFfpNote = "تحذير FFP: نسبة الرواتب ${(wageRatio * 100).roundToInt()}% (الحد ${(profile.ffpWageRatioLimit * 100).roundToInt()}%) — قلل المصروفات أو حقق مبيعات."
                    notes.add("⚠️ $newFfpNote")
                }
                wageRatio > profile.ffpWageRatioLimit * 0.88f || netLoss > profile.ffpNetLossLimit * 0.65f -> {
                    newFfpStatus = FfpStatus.WATCHLIST
                    newFfpNote = "النادي تحت المراقبة المالية الوقائية — حافظ على توازن الرواتب."
                }
                else -> {
                    newFfpStatus = if (newEmbargo > 0) FfpStatus.EMBARGO else FfpStatus.COMPLIANT
                    newFfpNote = "وضع النادي ممتاز ومتوافق مع لوائح اللعب المالي النظيف."
                }
            }
        } else if (newEmbargo == 0 && newFfpStatus == FfpStatus.EMBARGO) {
            newFfpStatus = FfpStatus.WARNING
            newFfpNote = "انتهت فترة حظر القيد — استمر في ضبط الميزانية."
        }

        // Apply realistic reserve/tax ceiling on player club cash matching AI clubs so no club gets absurdly rich
        val effectiveBalanceFraction = if (newMoney > profile.maxHealthyBudget) {
            newMoney = profile.maxHealthyBudget
            0f
        } else {
            newBalanceFraction
        }
        val syncedTransferBudget = (((newMoney + effectiveBalanceFraction.coerceIn(-0.99f, 0.99f)).toDouble().coerceAtLeast(0.0)) * 100.0).roundToInt() / 100.0

        // Update AI league club finances realistically so NO club gets absurdly rich or bankrupt
        val totalRounds = ensured.totalRounds.coerceAtLeast(18)
        newTeams = newTeams.mapIndexed { idx, team ->
            if (idx == ensured.myClubIndex) {
                team.copy(
                    budgetMillions = syncedTransferBudget.toFloat(),
                    debtMillions = newDebts.sumOf { it.principalRemaining.toDouble() }.toFloat(),
                )
            } else {
                val rep = if (team.reputation > 0) team.reputation else initialClubReputation(team, ensured.leagueSlug, profile.tier)
                val repMult = (rep / 72f).coerceIn(0.55f, 1.55f)
                val aiRev = ((profile.tvRightsPerSeason / totalRounds) * repMult * 1.15f) + (0.28f * profile.revenueScale * repMult)
                val aiWage = squadWagePerMatch(team, ensured) * 0.94f + (0.14f * profile.revenueScale)
                val aiSwing = (random.nextFloat() - 0.5f) * 0.4f * profile.revenueScale
                val rawBudget = team.budgetMillions + (aiRev - aiWage + aiSwing)
                // Soft progressive tax / owner injection keeps clubs realistic over 3+ seasons
                val softCapped = when {
                    rawBudget > profile.maxHealthyBudget * 0.85f -> profile.maxHealthyBudget * 0.85f + (rawBudget - profile.maxHealthyBudget * 0.85f) * 0.25f
                    rawBudget < profile.minSafeBudget -> profile.minSafeBudget + 0.5f
                    else -> rawBudget
                }.coerceIn(profile.minSafeBudget.toFloat(), profile.maxHealthyBudget.toFloat())
                team.copy(
                    reputation = rep,
                    budgetMillions = (softCapped * 10f).roundToInt() / 10f,
                )
            }
        }

        return ensured.copy(
            teams = newTeams,
            money = newMoney,
            transferBudgetMillions = syncedTransferBudget,
            balanceFraction = effectiveBalanceFraction,
            trust = newTrust,
            debts = newDebts,
            prizeSchedule = updatedSchedule,
            financeTotals = updatedTotals.copy(ffpFines = newFfpFines),
            financeLedger = newLedger.take(60),
            ffpStatus = newFfpStatus,
            ffpWarnings = newFfpWarnings,
            ffpEmbargoRoundsLeft = newEmbargo,
            ffpPointsDeducted = newPointsDeducted,
            ffpLastNote = newFfpNote,
            inbox = newInbox.take(45),
        ) to notes
    }

    /**
     * End-of-season debt service (principal reduction) and realistic prize schedule for next season.
     */
    fun settleSeasonTransitionEconomy(
        state: GameState,
        myPos: Int,
        totalClubs: Int,
        relegated: Boolean,
        promoted: Boolean,
        trophyWon: Boolean,
        random: Random = Random.Default,
    ): Pair<GameState, List<String>> {
        val notes = mutableListOf<String>()
        val nextTier = state.competitions?.leagueTier ?: 1
        val prevTier = if (relegated) (nextTier - 1).coerceAtLeast(1) else if (promoted) (nextTier + 1).coerceAtMost(3) else nextTier
        val prevProfile = profileForLeague(state.leagueSlug, prevTier)
        val nextProfile = profileForLeague(state.leagueSlug, nextTier)

        var money = state.money
        val newLedger = mutableListOf<FinanceLedgerEntry>()

        // 1. Scale prize money realistically by league, division, and final position
        val posFraction = (1f - ((myPos - 1).toFloat() / (totalClubs - 1).coerceAtLeast(1))).coerceIn(0.12f, 1f)
        val totalPrize = (prevProfile.prizePoolBase * (0.28f + posFraction * 0.72f)).roundToInt().coerceAtLeast(3)
        // Pay 40% immediately, schedule 60% in 2 realistic tranches across the new season
        val immediatePrize = (totalPrize * 0.40f).roundToInt().coerceAtLeast(2)
        val tranche1 = (totalPrize * 0.32f).roundToInt().coerceAtLeast(1)
        val tranche2 = (totalPrize - immediatePrize - tranche1).coerceAtLeast(1)
        money += immediatePrize
        notes.add("🏆 جائزة المركز $myPos (${prevProfile.label}): +${immediatePrize}م الآن (و${tranche1 + tranche2}م مجدولة خلال الموسم القادم)")
        newLedger.add(FinanceLedgerEntry(state.season + 1, 0, FinanceCategory.PRIZE, "دفعة فورية: جائزة المركز $myPos", immediatePrize.toFloat()))

        val tvBonus = (nextProfile.tvRightsPerSeason * 0.14f).roundToInt().coerceAtLeast(1)
        val midRound = (state.totalRounds / 2).coerceAtLeast(8)
        val endRound = state.totalRounds.coerceAtLeast(16)
        val nextSchedule = listOf(
            PrizeScheduleItem("pz_pos1_s${state.season + 1}", "جائزة الدوري", "الدفعة الثانية لجائزة المركز $myPos", tranche1, (midRound / 2).coerceAtLeast(4)),
            PrizeScheduleItem("pz_tv_mid_s${state.season + 1}", "حقوق البث", "دفعة البث التلفزيوني لمنتصف الموسم", tvBonus, midRound),
            PrizeScheduleItem("pz_pos2_s${state.season + 1}", "جائزة الدوري", "الدفعة الختامية لجائزة المركز $myPos", tranche2, endRound - 2),
        )

        // 2. Service bank debts
        val remainingDebts = mutableListOf<ClubDebt>()
        var debtPaidThisSeason = 0f
        for (debt in state.debts) {
            val due = debt.paymentPerSeason.roundToInt().coerceAtLeast(1)
            money = max(0, money - due)
            debtPaidThisSeason += due
            val leftSeasons = debt.remainingSeasons - 1
            val interestAdded = debt.principalRemaining * (debt.annualInterestPct / 100f)
            val newPrincipal = (debt.principalRemaining + interestAdded - due).coerceAtLeast(0f)
            if (leftSeasons > 0 && newPrincipal > 0.5f) {
                remainingDebts.add(debt.copy(principalRemaining = (newPrincipal * 10f).roundToInt() / 10f, remainingSeasons = leftSeasons))
            } else {
                notes.add("🏦 انتهى سداد قرض ${debt.lenderName} بالكامل!")
            }
        }
        if (debtPaidThisSeason > 0f) {
            newLedger.add(FinanceLedgerEntry(state.season + 1, 0, FinanceCategory.DEBT, "سداد الأقساط السنوية للديون", -debtPaidThisSeason))
            notes.add("🏦 سداد قسط الديون السنوي: -${debtPaidThisSeason.roundToInt()}م")
        }

        // 3. Dynamic player & club reputations
        val repDeltaClub = when {
            trophyWon -> 6
            promoted -> 5
            myPos <= 3 -> 3
            relegated -> -8
            myPos >= totalClubs - 2 -> -3
            else -> 0
        }
        val nextClubRep = (effectiveClubReputation(state) + repDeltaClub).coerceIn(28, 98)

        val updatedTeams = state.teams.mapIndexed { idx, team ->
            val teamRepDelta = if (idx == state.myClubIndex) repDeltaClub else random.nextInt(-2, 3)
            val nextTeamRep = ((if (team.reputation > 0) team.reputation else initialClubReputation(team, state.leagueSlug, nextTier)) + teamRepDelta).coerceIn(28, 98)
            val playersWithCareer = team.players.map { p ->
                val pRep = effectivePlayerReputation(p)
                val perfDelta = when {
                    p.goals >= 14 || p.form >= 7.6f -> 3
                    p.goals >= 8 || p.form >= 7.1f -> 1
                    p.form < 6.1f -> -2
                    p.age >= 32 -> -2
                    else -> 0
                }
                val newPRep = (pRep + perfDelta).coerceIn(22, 99)
                val entryNote = buildString {
                    append("موسم ${state.season}")
                    if (idx == state.myClubIndex && trophyWon) append(" • بطل!")
                    else if (idx == state.myClubIndex && relegated) append(" • هبوط")
                    else if (idx == state.myClubIndex && promoted) append(" • صعود")
                }
                val seasonEntry = PlayerCareerEntry(
                    season = state.season,
                    clubName = team.club,
                    leagueName = state.leagueName,
                    appearances = (p.minutesPlayed / 75).coerceAtLeast(if (p.goals > 0) p.goals else 0),
                    goals = p.goals,
                    avgRating = ((p.form * 10f).roundToInt() / 10f).coerceIn(5.0f, 9.5f),
                    note = entryNote,
                )
                val existingHistory = p.careerHistory.filterNot { it.season == state.season && it.clubName == team.club && it.note.startsWith("موسم ") }
                p.copy(
                    reputation = newPRep,
                    careerHistory = (listOf(seasonEntry) + existingHistory).take(12),
                )
            }
            team.copy(
                reputation = nextTeamRep,
                players = playersWithCareer,
                budgetMillions = if (idx == state.myClubIndex) money.toFloat() else team.budgetMillions.coerceIn(nextProfile.minSafeBudget.toFloat(), nextProfile.maxHealthyBudget.toFloat()),
            )
        }

        val cappedMoney = money.coerceIn(0, nextProfile.maxHealthyBudget)
        var nextState = state.copy(
            teams = updatedTeams.mapIndexed { idx, t ->
                if (idx == state.myClubIndex) t.copy(budgetMillions = cappedMoney.toFloat()) else t
            },
            money = cappedMoney,
            transferBudgetMillions = cappedMoney.toDouble(),
            clubReputation = nextClubRep,
            debts = remainingDebts,
            prizeSchedule = nextSchedule,
            financeTotals = EconomySeasonTotals(),
            financeLedger = (newLedger + state.financeLedger).take(60),
            ffpWarnings = if (state.ffpStatus == FfpStatus.COMPLIANT) 0 else state.ffpWarnings.coerceAtMost(1),
            ffpStatus = if (state.ffpEmbargoRoundsLeft > 0) FfpStatus.EMBARGO else FfpStatus.COMPLIANT,
        )

        // 4. Relegation shock: cut revenue & trigger player relegation wage drop clauses
        if (relegated) {
            nextState = applyRelegationEconomyShock(nextState)
            nextState.lastRelegationSummary?.summary?.let { notes.add(0, it) }
        } else if (nextState.lastRelegationSummary != null) {
            nextState = nextState.copy(lastRelegationSummary = null)
        }

        // 5. Ensure all squads remain valid (18..34 players, >= 2 GKs)
        nextState = nextState.copy(teams = validateAndRepairSquads(nextState.teams, nextState.leagueSlug, random))

        return nextState to notes
    }

    fun applyRelegationEconomyShock(state: GameState): GameState {
        val revenueCutPct = 38
        val wageCutPct = 25
        var playersAffected = 0
        var savedPerSeason = 0f

        val updatedTeams = state.teams.mapIndexed { idx, team ->
            if (idx != state.myClubIndex) team
            else {
                val updatedPlayers = team.players.map { p ->
                    if (p.rating >= 66 || p.annualWage >= 0.45f) {
                        val oldWage = if (p.annualWage > 0f) p.annualWage else realisticPlayerWagePerSeason(p, profileForLeague(state.leagueSlug, 1))
                        val newWage = ((oldWage * (1f - wageCutPct / 100f)) * 100f).roundToInt() / 100f
                        savedPerSeason += (oldWage - newWage).coerceAtLeast(0f)
                        playersAffected++
                        p.copy(
                            annualWage = newWage.coerceAtLeast(0.08f),
                            relegationWageDropPct = wageCutPct,
                            happiness = (p.happiness - 10).coerceAtLeast(25),
                            isUnhappy = p.rating >= 74,
                        )
                    } else p
                }
                team.copy(players = updatedPlayers)
            }
        }
        val cm = state.clubMgmt?.let {
            val cutSponsors = it.sponsors.map { sp ->
                sp.copy(perMatchIncome = ((sp.perMatchIncome * (1f - revenueCutPct / 100f)) * 100f).roundToInt() / 100f)
            }
            it.copy(sponsors = cutSponsors)
        }
        val savedPerMatch = ((savedPerSeason / state.totalRounds.coerceAtLeast(18)) * 100f).roundToInt() / 100f
        val summaryText = "📉 صدمة الهبوط: انخفض دخل البث والرعاية -$revenueCutPct% وتم تفعيل بند تخفيض الرواتب (-$wageCutPct%) على $playersAffected لاعب (توفير ${String.format("%.2f", savedPerMatch)}م/مباراة)."
        val summary = RelegationClauseSummary(playersAffected, savedPerMatch, revenueCutPct, summaryText)
        val inbox = listOf(
            InboxMessage(
                id = UUID.randomUUID().toString(),
                sender = "المدير المالي",
                title = "تفعيل بنود الهبوط وتقليص الميزانية",
                body = summaryText,
                category = InboxCategory.BOARD,
                day = state.currentDay,
                season = state.season,
                isUrgent = true,
            )
        ) + state.inbox
        return state.copy(
            teams = updatedTeams,
            clubMgmt = cm,
            lastRelegationSummary = summary,
            inbox = inbox.take(45),
        )
    }

    /**
     * Records financial ledger entry, board & fan reaction, signing adaptation, and player career history.
     */
    fun recordTransferImpact(
        state: GameState,
        player: Player,
        feeMillions: Int,
        fairValue: Int,
        isIncoming: Boolean,
        counterpartyClub: String,
        counterpartyLeague: String,
        isRivalDeal: Boolean,
        isDeadlineDay: Boolean,
        agentName: String = "",
        dealTypeLabel: String = "انتقال نهائي",
    ): Pair<GameState, DealReaction> {
        val ratio = feeMillions.toFloat() / fairValue.coerceAtLeast(1).toFloat()
        val (boardGrade, boardDelta, boardComment) = when {
            isIncoming && ratio <= 0.85f -> Triple("A+", 6, "صفقة ممتازة بسعر أقل من القيمة السوقية — الإدارة سعيدة جداً.")
            isIncoming && ratio <= 1.15f -> Triple("B+", 2, "سعر عادل ومنطقي يتماشى مع سياسة النادي.")
            isIncoming && ratio <= 1.40f -> Triple("C", -2, "دفعنا أكثر من اللازم قليلاً، يجب أن يثبت اللاعب نفسه.")
            isIncoming -> Triple("D", -5, "الإدارة قلقة من المبالغة في السعر وتأثيره على اللعب المالي النظيف.")
            !isIncoming && isRivalDeal && ratio < 1.25f -> Triple("F", -7, "بيع نجم لمنافس مباشر بسعر غير مقنع أثار غضب المجلس.")
            !isIncoming && ratio >= 1.25f -> Triple("A", 5, "ربح مالي كبير يعزز ميزانية النادي واللعب المالي النظيف.")
            !isIncoming && ratio >= 0.90f -> Triple("B", 2, "عملية بيع متوازنة ومفيدة للخزينة.")
            else -> Triple("D", -4, "كان يمكن الحصول على مقابل أعلى مقابل هذا اللاعب.")
        }

        val (fanGrade, fanDelta, fanComment) = when {
            isIncoming && player.rating >= 78 -> Triple("A+", 8, "الجماهير تحتفل بالتعاقد مع نجم كبير!")
            isIncoming && player.age <= 22 && player.potential >= 80 -> Triple("A", 5, "الجمهور متحمس لمشروع الشباب والموهبة القادمة.")
            isIncoming && isDeadlineDay -> Triple("A", 4, "صفقة اللحظات الأخيرة تشعل حماس المدرجات!")
            isIncoming -> Triple("B", 2, "الجمهور يرحب بالوافد الجديد وينتظر منه الإضافة.")
            !isIncoming && isRivalDeal -> Triple("F", -9, "غضب جماهيري شديد بسبب البيع لغريم مباشر!")
            !isIncoming && player.rating >= 78 -> Triple("D", -5, "حزن في المدرجات لرحيل أحد أبرز نجوم الفريق.")
            else -> Triple("B", 1, "الجماهير تتفهم قرار البيع وتثق بخطة المدرب.")
        }

        val headline = if (isIncoming) {
            "التعاقد مع ${player.name} ($dealTypeLabel • ${feeMillions}م)"
        } else {
            "رحيل ${player.name} إلى $counterpartyClub (+${feeMillions}م)"
        }

        val reaction = DealReaction(
            id = "rx_${UUID.randomUUID().toString().take(8)}",
            season = state.season,
            round = state.round + 1,
            playerName = player.name,
            headline = headline,
            boardGrade = boardGrade,
            boardDelta = boardDelta,
            boardComment = boardComment,
            fanGrade = fanGrade,
            fanDelta = fanDelta,
            fanComment = fanComment,
        )

        val updatedTotals = if (isIncoming) {
            state.financeTotals.copy(transferSpend = state.financeTotals.transferSpend + feeMillions)
        } else {
            state.financeTotals.copy(transferSales = state.financeTotals.transferSales + feeMillions)
        }
        val ledgerEntry = FinanceLedgerEntry(
            season = state.season,
            round = state.round + 1,
            category = if (isIncoming) FinanceCategory.TRANSFERS else FinanceCategory.SALES,
            label = headline,
            amount = if (isIncoming) -feeMillions.toFloat() else feeMillions.toFloat(),
        )

        var nextState = state.copy(
            trust = (state.trust + boardDelta).coerceIn(5, 100),
            morale = (state.morale + fanDelta).coerceIn(15, 100),
            financeTotals = updatedTotals,
            financeLedger = (listOf(ledgerEntry) + state.financeLedger).take(60),
            dealReactions = (listOf(reaction) + state.dealReactions).take(24),
        )
        if (agentName.isNotBlank()) {
            nextState = updateAgentRelationship(
                nextState,
                agentName = agentName,
                trustDelta = if (isIncoming) 7 else 3,
                dealDone = true,
                walkAway = false,
                outcome = "إتمام صفقة ${player.name}",
            )
        }
        if (isIncoming) {
            val isSameLeague = counterpartyLeague == state.leagueName || counterpartyLeague.isBlank()
            val adaptMatches = if (isSameLeague) 3 else 7
            val updatedTeams = nextState.teams.mapIndexed { idx, t ->
                if (idx != nextState.myClubIndex) t
                else t.copy(
                    players = t.players.map { p ->
                        if (p.id == player.id) {
                            val joinEntry = PlayerCareerEntry(
                                season = state.season,
                                clubName = t.club,
                                leagueName = state.leagueName,
                                note = "$dealTypeLabel من $counterpartyClub (${feeMillions}م)",
                            )
                            p.copy(
                                adaptationMatchesLeft = adaptMatches,
                                adaptationTotal = adaptMatches,
                                adaptationOrigin = counterpartyLeague.ifBlank { counterpartyClub },
                                careerHistory = (listOf(joinEntry) + p.careerHistory).take(12),
                            )
                        } else p
                    }
                )
            }
            nextState = nextState.copy(teams = updatedTeams)
        }
        return nextState to reaction
    }

    fun updateAgentRelationship(
        state: GameState,
        agentName: String,
        trustDelta: Int,
        dealDone: Boolean,
        walkAway: Boolean,
        outcome: String,
    ): GameState {
        if (agentName.isBlank()) return state
        val existing = state.agentRelationships[agentName] ?: AgentRelationship(agentName = agentName)
        val updated = existing.copy(
            trustScore = (existing.trustScore + trustDelta).coerceIn(5, 100),
            dealsDone = existing.dealsDone + if (dealDone) 1 else 0,
            walkAways = existing.walkAways + if (walkAway) 1 else 0,
            lastOutcome = outcome,
        )
        return state.copy(agentRelationships = state.agentRelationships + (agentName to updated))
    }

    /**
     * Ensures every club squad remains valid (18..34 players, at least 2 GKs) after transfers/retirements.
     */
    fun validateAndRepairSquads(
        teams: List<Team>,
        leagueSlug: String,
        random: Random = Random.Default,
    ): List<Team> {
        return teams.map { team ->
            var players = team.players.toMutableList()
            val used = players.map { it.name }.toMutableSet()

            // Guarantee minimum 2 GKs
            while (players.count { it.group == "حارس" } < 2) {
                val gk = GameEngine.makePlayer("حارس", 56, 68, shirtNumber = players.size + 1, random = random, leagueSlug = leagueSlug, usedNames = used)
                used.add(gk.name)
                players.add(gk)
            }

            // Guarantee minimum 18 players
            val fillGroups = listOf("دفاع", "وسط", "هجوم", "دفاع", "وسط")
            var fIdx = 0
            while (players.size < 18) {
                val grp = fillGroups[fIdx++ % fillGroups.size]
                val np = GameEngine.makePlayer(grp, 55, 67, shirtNumber = players.size + 1, random = random, leagueSlug = leagueSlug, usedNames = used)
                used.add(np.name)
                players.add(np)
            }

            // Clamp absurdly bloated squads (> 38) by releasing lowest-rated surplus reserve
            if (players.size > 38) {
                val gks = players.filter { it.group == "حارس" }.sortedByDescending { it.rating }
                val outfield = players.filter { it.group != "حارس" }.sortedByDescending { it.rating }
                val keptGks = gks.take(4)
                val keptOut = outfield.take((38 - keptGks.size).coerceAtLeast(14))
                players = (keptGks + keptOut).toMutableList()
            }

            team.copy(players = players)
        }
    }

    private fun syncMyTeamFinance(teams: List<Team>, myIdx: Int, money: Float, debt: Float): List<Team> =
        teams.mapIndexed { idx, team ->
            if (idx == myIdx) team.copy(budgetMillions = money, debtMillions = debt) else team
        }
}
