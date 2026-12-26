package com.example

import com.example.data.engine.EconomyEngine
import com.example.data.engine.GameEngine
import com.example.data.engine.TransferEngine
import com.example.data.model.ClubBidTerms
import com.example.data.model.DealType
import com.example.data.model.EconomySeasonTotals
import com.example.data.model.FfpStatus
import com.example.data.model.MarketFilters
import com.example.data.model.MarketScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EconomySimulationTest {

    @Test
    fun `simulate 3 full seasons in african league - no club absurdly rich or broke and all squads valid`() {
        val rng = Random(2027)
        var state = GameEngine.newGame(0, rng)
        val profile = EconomyEngine.profileForLeague(state.leagueSlug, 1)
        val totalClubs = state.teams.size
        val roundsPerSeason = state.totalRounds

        val reportLines = mutableListOf<String>()
        var totalAiMoves = 0

        for (season in 1..3) {
            for (r in 1..roundsPerSeason) {
                val isHome = r % 2 == 1
                val won = rng.nextDouble() < 0.44
                val draw = !won && rng.nextDouble() < 0.28
                state = state.copy(round = r - 1)
                state = EconomyEngine.matchEconomyTick(state, isHome, won, draw, r, rng).first
                if (state.isTransferWindowOpen) {
                    val (afterAi, aiNews) = TransferEngine.processDailyAiTransfers(state, rng)
                    state = afterAi
                    totalAiMoves += aiNews.size
                }
                state = state.copy(round = r)
            }

            // Record metrics before season transition
            val budgets = state.teams.map { it.budgetMillions }
            val squads = state.teams.map { it.players.size }
            val minGks = state.teams.minOf { t -> t.players.count { it.group == "حارس" } }
            reportLines.add(
                "S$season [egy.1]: myCash=${state.money}M, debt=${state.debts.sumOf { it.principalRemaining.toDouble() }.toInt()}M, " +
                    "rev=${"%.1f".format(state.financeTotals.totalOperatingIncome)}M, exp=${"%.1f".format(state.financeTotals.operatingExpense)}M, " +
                    "ffp=${state.ffpStatus.name}, rep=${state.clubReputation}, " +
                    "clubBudgets=[min=${"%.1f".format(budgets.min())}, avg=${"%.1f".format(budgets.average())}, max=${"%.1f".format(budgets.max())}], " +
                    "squads=[${squads.min()}..${squads.max()}], minGKs=$minGks"
            )

            // Assertions after each season
            assertTrue("No club budget should be negative: $reportLines", state.teams.all { it.budgetMillions >= 0f })
            assertTrue("No club should exceed healthy budget cap ${profile.maxHealthyBudget}: ${reportLines.last()}", state.teams.all { it.budgetMillions <= profile.maxHealthyBudget + 1f })
            assertTrue("Player cash should not explode: ${reportLines.last()}", state.money <= profile.maxHealthyBudget * 2)
            assertTrue("All squads must have valid size: ${reportLines.last()}", state.teams.all { it.players.size in 14..40 })
            assertTrue("All squads must have at least 1 GK: ${reportLines.last()}", minGks >= 1)

            // Advance to next season
            val myPos = rng.nextInt(1, totalClubs + 1)
            val (nextState, _) = EconomyEngine.settleSeasonTransitionEconomy(
                state = state,
                myPos = myPos,
                totalClubs = totalClubs,
                relegated = false,
                promoted = false,
                trophyWon = myPos == 1,
                random = rng,
            )
            state = nextState.copy(season = season + 1, round = 0)
            // Confirm career history entries recorded
            assertTrue("Every player should have career history recorded", state.myTeam.players.all { it.careerHistory.isNotEmpty() })
        }

        // Verify prize payout schedule exists for next season and includes delayed tranches
        assertTrue("Prize schedule must contain upcoming tranches", state.prizeSchedule.any { !it.paid })
        println("=== 3-SEASON EGY.1 SIMULATION (AI moves=$totalAiMoves) ===")
        reportLines.forEach { println(it) }
    }

    @Test
    fun `simulate 3 full seasons in premier league profile - scaled budgets stay bounded`() {
        val rng = Random(77)
        val base = GameEngine.newGame(0, rng).copy(leagueSlug = "eng.1", leagueName = "الدوري الإنجليزي", clubReputation = 0)
        var state = EconomyEngine.ensureEconomyInitialized(base, applyStartingBudget = true)
        val profile = EconomyEngine.profileForLeague("eng.1", 1)

        assertTrue("Premier League starting budget should be meaningfully larger than Tier 1 Africa", state.money >= 25)
        for (season in 1..3) {
            for (r in 1..state.totalRounds) {
                state = EconomyEngine.matchEconomyTick(state.copy(round = r - 1), r % 2 == 1, rng.nextDouble() < 0.45, rng.nextDouble() < 0.25, r, rng).first
                state = state.copy(round = r)
            }
            val budgets = state.teams.map { it.budgetMillions }
            println(
                "S$season [eng.1]: myCash=${state.money}M, rev=${"%.1f".format(state.financeTotals.totalOperatingIncome)}M, " +
                    "exp=${"%.1f".format(state.financeTotals.operatingExpense)}M, ffp=${state.ffpStatus.name}, " +
                    "clubBudgets=[min=${"%.1f".format(budgets.min())}, avg=${"%.1f".format(budgets.average())}, max=${"%.1f".format(budgets.max())}]"
            )
            assertTrue(state.teams.all { it.budgetMillions >= 0f && it.budgetMillions <= profile.maxHealthyBudget + 1f })
            state = EconomyEngine.settleSeasonTransitionEconomy(state, myPos = 5, totalClubs = state.teams.size, relegated = false, promoted = false, trophyWon = false, random = rng).first
                .copy(season = season + 1, round = 0)
        }
    }

    @Test
    fun `ffp triggers breach and embargo on excessive net loss and blocks permanent signing`() {
        var state = GameEngine.newGame(0, Random(3)).copy(
            money = 120,
            round = 5,
            financeTotals = EconomySeasonTotals(
                tvIncome = 5f,
                ticketIncome = 2f,
                wageExpense = 12f,
                transferSpend = 45f,
            ),
        )
        state = EconomyEngine.matchEconomyTick(state, isHome = true, won = false, draw = false, roundCompleted = 6, random = Random(3)).first
        assertTrue(
            "Expected FFP breach or embargo on massive net loss, got ${state.ffpStatus}",
            state.ffpStatus == FfpStatus.BREACH || state.ffpStatus == FfpStatus.EMBARGO,
        )
        assertTrue("Expected embargo rounds > 0", state.isTransferEmbargoed)

        val target = TransferEngine.buildDeepMarket(state, "", MarketFilters(scope = MarketScope.LEAGUE)).first()
        val session = TransferEngine.openNegotiation(state, target, Random(3))
        val (_, blocked) = TransferEngine.submitClubBid(state, session, ClubBidTerms(dealType = DealType.PERMANENT, upfrontFee = target.listing.askingPrice))
        assertTrue("Permanent bid must be rejected under FFP embargo", blocked.rejectionReasons.any { it.contains("حظر") || it.contains("اللعب المالي") })
    }

    @Test
    fun `relegation cuts sponsor revenue lowers club reputation and triggers wage drop clauses`() {
        val state = GameEngine.newGame(0, Random(12))
        val beforeRep = EconomyEngine.effectiveClubReputation(state)
        val beforeSponsor = state.clubMgmt!!.sponsors.sumOf { it.perMatchIncome.toDouble() }.toFloat()

        val (afterRel, _) = EconomyEngine.settleSeasonTransitionEconomy(
            state = state,
            myPos = state.teams.size,
            totalClubs = state.teams.size,
            relegated = true,
            promoted = false,
            trophyWon = false,
            random = Random(12),
        )

        val afterSponsor = afterRel.clubMgmt!!.sponsors.sumOf { it.perMatchIncome.toDouble() }.toFloat()
        assertTrue("Relegation must cut sponsor income", afterSponsor < beforeSponsor)
        assertTrue("Relegation must lower club reputation", afterRel.clubReputation < beforeRep)
        assertTrue("Relegation must trigger wage drop clauses on eligible players", afterRel.myTeam.players.any { it.relegationWageDropPct == 25 })
        assertTrue("Relegation summary must be recorded", afterRel.lastRelegationSummary != null && afterRel.lastRelegationSummary!!.playersAffected > 0)
    }

    @Test
    fun `deal reactions adaptation decay agent relationships and deadline day work together`() {
        var state = GameEngine.newGame(0, Random(5)).copy(money = 200, round = 5)
        assertTrue("Round 5 (last round of summer window) must be Deadline Day", state.isDeadlineDay)

        val target = TransferEngine.buildDeepMarket(state, "", MarketFilters(scope = MarketScope.ABROAD)).first()
        val (withRx, rx) = EconomyEngine.recordTransferImpact(
            state = state,
            player = target.listing.player,
            feeMillions = 5,
            fairValue = 10,
            isIncoming = true,
            counterpartyClub = target.listing.sellerClubName,
            counterpartyLeague = target.leagueName,
            isRivalDeal = false,
            isDeadlineDay = true,
            agentName = "طارق الوكيل",
            dealTypeLabel = "انتقال نهائي",
        )
        state = withRx
        assertEquals("A+", rx.boardGrade)
        assertTrue("Agent relationship should improve on completed deal", (state.agentRelationships["طارق الوكيل"]?.trustScore ?: 0) > 50)

        // Verify adaptation ticks down cleanly across matches
        val adaptingPlayer = state.myTeam.players.first().copy(adaptationMatchesLeft = 4, adaptationTotal = 4, adaptationOrigin = "إسبانيا")
        assertTrue("Adapting player should have rating penalty > 0", EconomyEngine.playerAdaptationPenalty(adaptingPlayer) > 0)
        val afterOneMatch = EconomyEngine.applyAdaptationProgressOnMatch(listOf(adaptingPlayer), setOf(adaptingPlayer.id), assistantLevel = 1).first()
        assertEquals(3, afterOneMatch.adaptationMatchesLeft)
        val afterCoachBoost = EconomyEngine.applyAdaptationProgressOnMatch(listOf(afterOneMatch), setOf(afterOneMatch.id), assistantLevel = 5).first()
        assertEquals(1, afterCoachBoost.adaptationMatchesLeft)
    }
}
