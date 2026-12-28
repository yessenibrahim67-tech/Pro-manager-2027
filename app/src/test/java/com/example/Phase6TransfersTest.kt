package com.example

import com.example.data.engine.GameEngine
import com.example.data.engine.TransferEngine
import com.example.data.model.ClubBidTerms
import com.example.data.model.DealType
import com.example.data.model.InboundLoanContract
import com.example.data.model.LoanBuyOption
import com.example.data.model.MarketFilters
import com.example.data.model.NegotiationStage
import com.example.data.model.PlayerContractTerms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Phase6TransfersTest {

    @Test
    fun chiefScoutStaff_boostsEffectiveScoutPower_andNarrowsUncertaintyRange() {
        val base = GameEngine.newGame(0, Random(41)).copy(scoutLevel = 1)
        val lowPower = TransferEngine.effectiveScoutPower(base)

        val boostedStaff = base.clubMgmt!!.staff.map {
            if (it.role.contains("الكشاف")) it.copy(level = 5) else it
        }
        val boosted = base.copy(clubMgmt = base.clubMgmt!!.copy(staff = boostedStaff))
        val highPower = TransferEngine.effectiveScoutPower(boosted)
        assertTrue("Expected Chief Scout level 5 to increase effectiveScoutPower ($highPower > $lowPower)", highPower > lowPower)

        val (loUnk, hiUnk) = TransferEngine.scoutingEstimateRange(75, knowledgePct = 20)
        val (loKnown, hiKnown) = TransferEngine.scoutingEstimateRange(75, knowledgePct = 100)
        assertTrue((hiUnk - loUnk) > (hiKnown - loKnown))
        assertEquals(75, loKnown)
        assertEquals(75, hiKnown)
    }

    @Test
    fun scoutingAssignment_canStartAndBeCancelledCleanly() {
        val base = GameEngine.newGame(0, Random(12)).copy(scoutLevel = 1, money = 20)
        val target = TransferEngine.buildDeepMarket(base, "", MarketFilters()).firstOrNull {
            !it.isMyClub && it.knowledgePct < 100
        } ?: return

        val (started, msg) = TransferEngine.startScoutingAssignment(base, target)
        assertTrue(msg.isNotBlank())
        assertTrue(started.scoutingAssignments.any { it.playerId == target.listing.player.id })

        val (cancelled, cancelMsg) = TransferEngine.cancelScoutingAssignment(started, target.listing.player.id)
        assertTrue(cancelMsg.contains("إلغاء"))
        assertFalse(cancelled.scoutingAssignments.any { it.playerId == target.listing.player.id })
    }

    @Test
    fun inboundLoan_optionalCanBeReturned_mandatoryBlockedEarly() {
        val base = GameEngine.newGame(0, Random(88))
        val rival = base.teams.first { it.id != base.myTeam.id }
        val loanedPlayer = rival.players.first().copy(
            isLoanedIn = true,
            parentClubId = rival.id.toString(),
            parentClubName = rival.club,
        )
        val optionalContract = InboundLoanContract(
            player = loanedPlayer,
            parentClubId = rival.id.toString(),
            parentClubName = rival.club,
            totalMatches = 14,
            matchesRemaining = 10,
            wageSplitPct = 50,
            minMinutesPct = 50,
            buyOption = LoanBuyOption.OPTIONAL,
            buyFee = 5,
            allowRecall = true,
        )
        val stateWithOptLoan = base.copy(
            teams = base.teams.map { t ->
                when (t.id) {
                    base.myTeam.id -> t.copy(players = t.players + loanedPlayer)
                    rival.id -> t.copy(players = t.players.filterNot { it.id == loanedPlayer.id })
                    else -> t
                }
            },
            inboundLoans = listOf(optionalContract),
        )

        val (afterReturn, returnMsg) = TransferEngine.returnInboundLoan(stateWithOptLoan, loanedPlayer.id)
        assertTrue(returnMsg.contains("إعادة"))
        assertFalse(afterReturn.myTeam.players.any { it.id == loanedPlayer.id })
        assertTrue(afterReturn.inboundLoans.isEmpty())
        assertTrue(afterReturn.teams.first { it.id == rival.id }.players.any { it.id == loanedPlayer.id })

        val mandatoryState = stateWithOptLoan.copy(
            inboundLoans = listOf(optionalContract.copy(buyOption = LoanBuyOption.MANDATORY))
        )
        val (stillLoaned, blockMsg) = TransferEngine.returnInboundLoan(mandatoryState, loanedPlayer.id)
        assertTrue(blockMsg.contains("إلزامي"))
        assertEquals(1, stillLoaned.inboundLoans.size)
    }

    @Test
    fun playerContract_overWageBudget_showsClearArabicRejectionReason() {
        val base = GameEngine.newGame(0, Random(77)).copy(money = 100, wageBudgetMillions = 1.0)
        val target = TransferEngine.buildDeepMarket(base, "", MarketFilters()).first {
            !it.isMyClub && !it.isFromWorldCatalog && it.listing.player.rating <= 75
        }
        val openSession = TransferEngine.openNegotiation(base, target, Random(77)).copy(
            stage = NegotiationStage.PLAYER_AGENT,
            clubTerms = ClubBidTerms(dealType = DealType.PERMANENT, upfrontFee = 1),
        )
        val hugeWageTerms = PlayerContractTerms(
            wage = 9.0f,
            years = 3,
            signingBonus = 0.5f,
            agentFee = 0.5f,
        )
        val (_, afterSubmit) = TransferEngine.submitPlayerContract(base, openSession, hugeWageTerms)
        assertTrue(
            "Expected wage-budget rejection reason, got: ${afterSubmit.rejectionReasons}",
            afterSubmit.rejectionReasons.any { it.contains("ميزانية الرواتب") }
        )
    }
}
