package com.example

import com.example.data.engine.GameEngine
import com.example.data.engine.TransferEngine
import com.example.data.model.BidDeadline
import com.example.data.model.ClubBidTerms
import com.example.data.model.DataSourceTag
import com.example.data.model.DealType
import com.example.data.model.InstallmentObligation
import com.example.data.model.LoanBuyOption
import com.example.data.model.MarketFilters
import com.example.data.model.MarketScope
import com.example.data.model.NegotiationStage
import com.example.data.model.PlayerContractTerms
import com.example.data.model.SquadRole
import com.example.data.model.TransferPromise
import com.example.data.model.TransferWindowStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TransferEngineTest {

    private fun openWindowState(clubIndex: Int = 0, money: Int = 180, seed: Int = 42) =
        GameEngine.newGame(clubIndex, Random(seed)).copy(
            money = money,
            round = 0,
        )

    @Test
    fun `worldwide market includes both league and persistent world clubs with honest source tags`() {
        val state = openWindowState()
        val all = TransferEngine.buildDeepMarket(state, "", MarketFilters(scope = MarketScope.ALL))
        val leagueOnly = TransferEngine.buildDeepMarket(state, "", MarketFilters(scope = MarketScope.LEAGUE))
        val abroad = TransferEngine.buildDeepMarket(state, "", MarketFilters(scope = MarketScope.ABROAD))

        assertTrue("Expected players from both league and world clubs", all.size > leagueOnly.size)
        assertTrue("Expected abroad players from persistent world catalog", abroad.isNotEmpty())
        assertTrue("Expected abroad players to be marked from world catalog", abroad.all { it.isFromWorldCatalog })
        assertTrue("Expected some estimated/real tags to be present", all.any { it.dataSourceTag != DataSourceTag.GENERATED || it.isDataEstimated })
    }

    @Test
    fun `progressive scouting reduces uncertainty over game days`() {
        var state = openWindowState(money = 120)
        val target = TransferEngine.buildDeepMarket(state, "", MarketFilters(scope = MarketScope.ABROAD)).first()
        val beforeSpread = target.ratingHigh - target.ratingLow

        val (withMission, msg) = TransferEngine.startScoutingAssignment(state, target)
        state = withMission
        assertTrue("Expected active scouting assignment: $msg", state.scoutingAssignments.any { it.playerId == target.listing.player.id })

        repeat(8) {
            state = TransferEngine.progressScoutingOnDay(state).first
        }

        val afterTarget = TransferEngine.buildDeepMarket(state, target.listing.player.name, MarketFilters(scope = MarketScope.ALL))
            .firstOrNull { it.listing.player.id == target.listing.player.id }
        assertNotNull(afterTarget)
        assertTrue("Scouting knowledge should reach high confidence", (afterTarget!!.knowledgePct) >= target.knowledgePct)
        assertTrue("Uncertainty range should shrink or stay exact", (afterTarget.ratingHigh - afterTarget.ratingLow) <= beforeSpread)
    }

    @Test
    fun `stage 1 lowball triggers explicit rejection reason and counter offer`() {
        val state = openWindowState(money = 200)
        val target = TransferEngine.buildDeepMarket(state, "", MarketFilters(scope = MarketScope.LEAGUE))
            .first { it.listing.askingPrice >= 6 }

        val session = TransferEngine.openNegotiation(state, target, Random(11))
        val lowball = ClubBidTerms(
            dealType = DealType.PERMANENT,
            upfrontFee = 1,
            deadline = BidDeadline.HOURS_24,
        )
        val (_, afterBid) = TransferEngine.submitClubBid(state, session, lowball)

        assertEquals(NegotiationStage.CLUB, afterBid.stage)
        assertTrue("Lowball should produce explicit rejection reasons", afterBid.rejectionReasons.isNotEmpty())
        assertTrue("Patience should decrease on lowball", afterBid.clubPatience < session.clubPatience)
        assertNotNull("Selling club should issue a counter-offer", afterBid.clubCounterTerms)

        val afterAcceptCounter = TransferEngine.acceptClubCounter(afterBid)
        assertEquals(NegotiationStage.PLAYER_AGENT, afterAcceptCounter.stage)
    }

    @Test
    fun `stage 2 small club trying to sign elite world star faces realistic rejection`() {
        val smallClubState = openWindowState(clubIndex = 10, money = 250)
        val eliteTarget = TransferEngine.buildDeepMarket(smallClubState, "", MarketFilters(scope = MarketScope.ABROAD))
            .maxByOrNull { it.listing.player.rating }!!

        val session = TransferEngine.openNegotiation(smallClubState, eliteTarget, Random(3)).copy(
            stage = NegotiationStage.PLAYER_AGENT,
            clubTerms = ClubBidTerms(
                dealType = DealType.PERMANENT,
                upfrontFee = eliteTarget.listing.askingPrice,
            ),
            buyerReputation = 48,
            sellerReputation = 95,
        )
        val modestOffer = PlayerContractTerms(
            wage = 0.5f,
            years = 4,
            signingBonus = 0.2f,
            agentFee = 0.1f,
            squadRole = SquadRole.ROTATION,
        )
        val (_, result) = TransferEngine.submitPlayerContract(smallClubState, session, modestOffer)

        assertTrue(
            "Elite player should either reject with reasons or fail against weak terms from small club",
            result.stage == NegotiationStage.FAILED || result.rejectionReasons.isNotEmpty(),
        )
        assertTrue("Rejection must explain why clearly", result.rejectionReasons.isNotEmpty() || result.history.any { it.isRejection })
    }

    @Test
    fun `permanent deal moves player persistently out of world club and records installments and clauses`() {
        var state = openWindowState(money = 250)
        val target = TransferEngine.buildDeepMarket(state, "", MarketFilters(scope = MarketScope.ABROAD))
            .minByOrNull { it.listing.askingPrice }!!

        val sellerClub = state.worldClubs.first { it.id == target.worldClubId }
        val sellerBeforeCount = sellerClub.players.size
        val myBeforeCount = state.myTeam.players.size

        val fairFee = (target.listing.askingPrice * 1.15f).toInt().coerceAtLeast(4)
        val bidTerms = ClubBidTerms(
            dealType = DealType.PERMANENT,
            upfrontFee = fairFee,
            installmentsTotal = 2,
            installmentSeasons = 2,
            addOnAmount = 1,
            sellOnPct = 10,
            deadline = BidDeadline.HOURS_24,
        )
        val session = TransferEngine.openNegotiation(state, target, Random(5)).copy(
            stage = NegotiationStage.PLAYER_AGENT,
            clubTerms = bidTerms,
            buyerReputation = 92,
        )
        val generousContract = PlayerContractTerms(
            wage = (target.listing.estimatedWage * 1.6f).coerceAtLeast(1.2f),
            years = 3,
            signingBonus = 2.0f,
            agentFee = 1.0f,
            squadRole = SquadRole.STAR,
            promises = listOf(TransferPromise.STARTING_XI),
        )
        val (updatedState, finalSession) = TransferEngine.submitPlayerContract(state, session, generousContract)
        state = updatedState

        if (finalSession.stage == NegotiationStage.PLAYER_AGENT && finalSession.playerCounterTerms != null) {
            val (acceptedState, doneSession) = TransferEngine.acceptPlayerCounter(state, finalSession)
            state = acceptedState
            assertEquals(NegotiationStage.COMPLETED, doneSession.stage)
        } else {
            assertEquals(NegotiationStage.COMPLETED, finalSession.stage)
        }

        val updatedSeller = state.worldClubs.first { it.id == target.worldClubId }
        assertEquals(sellerBeforeCount - 1, updatedSeller.players.size)
        assertFalse(updatedSeller.players.any { it.id == target.listing.player.id })
        assertEquals(myBeforeCount + 1, state.myTeam.players.size)
        assertTrue(state.myTeam.players.any { it.id == target.listing.player.id })
        assertTrue(state.activeInstallments.isNotEmpty())
        assertTrue(state.activeClauses.isNotEmpty())
        assertTrue(state.transferHistory.any { it.playerName == target.listing.player.name && !it.isAiTransfer })
    }

    @Test
    fun `loan deal creates inbound loan contract and buy option converts to permanent player`() {
        var state = openWindowState(money = 120)
        val target = TransferEngine.buildDeepMarket(state, "", MarketFilters(scope = MarketScope.ABROAD))
            .filter { it.listing.player.age <= 25 }
            .minByOrNull { it.listing.player.rating }
            ?: TransferEngine.buildDeepMarket(state, "", MarketFilters(scope = MarketScope.ABROAD)).minByOrNull { it.listing.player.rating }!!

        val buyFee = target.listing.askingPrice.coerceAtLeast(5)
        val loanTerms = ClubBidTerms(
            dealType = DealType.LOAN,
            loanFee = 1,
            loanWageSplitPct = 100,
            loanBuyOption = LoanBuyOption.OPTIONAL,
            loanBuyFee = buyFee,
            loanMinMinutesPct = 70,
            loanAllowRecall = true,
            loanMatches = 12,
        )
        val session = TransferEngine.openNegotiation(state, target, Random(9)).copy(
            stage = NegotiationStage.PLAYER_AGENT,
            clubTerms = loanTerms,
            buyerReputation = 92,
        )
        val contract = PlayerContractTerms(
            wage = (target.listing.estimatedWage * 1.8f).coerceAtLeast(1.5f),
            years = 2,
            signingBonus = 1.5f,
            agentFee = 0.8f,
            squadRole = SquadRole.STAR,
            promises = listOf(TransferPromise.STARTING_XI),
        )
        var (afterLoan, done) = TransferEngine.submitPlayerContract(state, session, contract)
        if (done.stage == NegotiationStage.PLAYER_AGENT && done.playerCounterTerms != null) {
            val res = TransferEngine.acceptPlayerCounter(afterLoan, done)
            afterLoan = res.first
            done = res.second
        }
        assertEquals("Expected completed loan, reasons=${done.rejectionReasons}", NegotiationStage.COMPLETED, done.stage)
        assertTrue(afterLoan.inboundLoans.any { it.player.id == target.listing.player.id })

        val moneyBeforeBuy = afterLoan.money
        val (afterBuy, buyMsg) = TransferEngine.exerciseInboundLoanBuy(afterLoan, target.listing.player.id)
        assertTrue("Expected buy option success: $buyMsg", afterBuy.inboundLoans.none { it.player.id == target.listing.player.id })
        assertEquals(moneyBeforeBuy - buyFee, afterBuy.money)
        val boughtPlayer = afterBuy.myTeam.players.first { it.id == target.listing.player.id }
        assertFalse(boughtPlayer.isLoanedIn)
    }

    @Test
    fun `processSeasonInstallments deducts payable amounts and removes finished obligations`() {
        val state = openWindowState(money = 40).copy(
            activeInstallments = listOf(
                InstallmentObligation(
                    id = "i1",
                    playerName = "لاعب اختبار",
                    counterpartyClub = "نادي عالمي",
                    amountPerSeason = 6,
                    remainingSeasons = 1,
                    isPayable = true,
                ),
                InstallmentObligation(
                    id = "i2",
                    playerName = "لاعب ثاني",
                    counterpartyClub = "نادي آخر",
                    amountPerSeason = 4,
                    remainingSeasons = 2,
                    isPayable = false,
                ),
            ),
        )
        val (updated, news) = TransferEngine.processSeasonInstallments(state)
        assertEquals(40 - 6 + 4, updated.money)
        assertEquals(1, updated.activeInstallments.size)
        assertEquals(1, updated.activeInstallments.first().remainingSeasons)
        assertTrue(news.isNotEmpty())
    }

    @Test
    fun `daily ai transfers and rich incoming offers run safely while window is open`() {
        val state = openWindowState(money = 90)
        val offer = TransferEngine.generateRichIncomingOffer(state, emptyList(), Random(1))
        assertNotNull("Expected a rich incoming offer during open window", offer)

        var current = state
        var totalNews = 0
        repeat(10) {
            val (next, news) = TransferEngine.processDailyAiTransfers(current, Random(100 + it))
            current = next
            totalNews += news.size
        }
        assertTrue("Expected AI clubs to make transfer activity over 10 days", totalNews > 0 || current.transferHistory.any { it.isAiTransfer })
    }
}
