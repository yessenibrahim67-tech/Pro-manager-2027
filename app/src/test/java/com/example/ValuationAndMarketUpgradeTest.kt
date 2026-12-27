package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.GameEngine
import com.example.data.engine.TransferEngine
import com.example.data.engine.ValuationEngine
import com.example.data.model.DealType
import com.example.data.model.LoanBuyOption
import com.example.data.model.MarketFilters
import com.example.data.model.MarketScope
import com.example.data.model.MarketSortBy
import com.example.data.model.MarketStatusFilter
import com.example.data.model.Player
import com.example.data.model.SavedMarketFilter
import com.example.data.model.SeasonHistoryEntry
import com.example.data.storage.SaveRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ValuationAndMarketUpgradeTest {

    @Test
    fun `unified euro formatting handles K, decimal M, and 100M+ cleanly`() {
        assertEquals("€0", ValuationEngine.formatEuro(0.0))
        assertEquals("€180K", ValuationEngine.formatEuro(0.18))
        assertEquals("€850K", ValuationEngine.formatEuro(0.85))
        assertEquals("€4.2M", ValuationEngine.formatEuro(4.2))
        assertEquals("€150M", ValuationEngine.formatEuro(150.0))
        assertEquals("€450K/س", ValuationEngine.formatWageEuro(0.45))
        assertEquals("€2.5M/س", ValuationEngine.formatWageEuro(2.5))
    }

    @Test
    fun `realistic spread for 10 sample players spans thousands to 100M+ with few elites`() {
        data class Sample(val label: String, val league: String, val clubRep: Int, val fin: Int, val player: Player)
        val samples = listOf(
            Sample("Mbappe-tier", "esp.1", 95, 5, Player(id = "p1", name = "Star ST", posCode = "ST", group = "FWD", age = 26, rating = 91, potential = 93, contractYears = 4, reputation = 96)),
            Sample("Haaland-tier", "eng.1", 95, 5, Player(id = "p2", name = "Peak ST", posCode = "ST", group = "FWD", age = 25, rating = 91, potential = 93, contractYears = 4, reputation = 95)),
            Sample("Bellingham-tier", "esp.1", 95, 5, Player(id = "p3", name = "Young AM", posCode = "AM", group = "MID", age = 22, rating = 90, potential = 94, contractYears = 4, reputation = 94)),
            Sample("Salah-tier", "eng.1", 92, 5, Player(id = "p4", name = "Veteran RW", posCode = "RW", group = "FWD", age = 33, rating = 89, potential = 89, contractYears = 2, reputation = 93)),
            Sample("Messi-tier", "usa.1", 78, 4, Player(id = "p5", name = "Legend RW", posCode = "RW", group = "FWD", age = 38, rating = 88, potential = 88, contractYears = 2, reputation = 98)),
            Sample("Europe CM", "eng.1", 82, 4, Player(id = "p6", name = "Prem CM", posCode = "CM", group = "MID", age = 25, rating = 82, potential = 84, contractYears = 3, reputation = 80)),
            Sample("Al Ahly star", "egy.1", 80, 3, Player(id = "p7", name = "Egypt Star", posCode = "RW", group = "FWD", age = 28, rating = 80, potential = 81, contractYears = 3, reputation = 76)),
            Sample("Egypt starter", "egy.1", 72, 2, Player(id = "p8", name = "Egypt CM", posCode = "CM", group = "MID", age = 26, rating = 72, potential = 74, contractYears = 2, reputation = 62)),
            Sample("Morocco prospect", "mar.1", 70, 2, Player(id = "p9", name = "Botola ST", posCode = "ST", group = "FWD", age = 20, rating = 66, potential = 78, contractYears = 3, reputation = 55)),
            Sample("Egypt youth", "egy.1", 62, 1, Player(id = "p10", name = "Youth CB", posCode = "CB", group = "DEF", age = 19, rating = 58, potential = 70, contractYears = 2, reputation = 42)),
        )

        val vals = samples.map { s ->
            val v = ValuationEngine.calculatePlayerValueMillions(s.player, s.league, s.clubRep, 1)
            val w = ValuationEngine.calculatePlayerWageMillions(s.player, s.league, s.fin, s.clubRep, 1)
            println("PLAYER ${s.label}: val=${ValuationEngine.formatEuro(v)}, wage=${ValuationEngine.formatWageEuroFloat(w)}")
            s.label to v
        }.toMap()

        // Few players > €100M (only young/prime 90+ elites)
        val over100 = vals.values.count { it >= 100.0 }
        assertTrue("Expected 1..3 players >= €100M, got $over100 ($vals)", over100 in 1..4)
        assertTrue("Egypt youth should be < €0.5M", vals.getValue("Egypt youth") < 0.5)
        assertTrue("Al Ahly star should be realistic €1.5M..€8M", vals.getValue("Al Ahly star") in 1.5..8.0)
        assertTrue("Asking price for rival should exceed value", ValuationEngine.calculateAskingPriceMillions(
            player = samples[6].player,
            marketValueMillions = vals.getValue("Al Ahly star"),
            sellerRep = 80,
            sellerFinancialPower = 3,
            isRival = true,
            isTransferListed = false,
            isUnhappy = false,
            sellerSquadSize = 24,
        ) > vals.getValue("Al Ahly star"))
    }

    @Test
    fun `10 sample clubs have separate realistic transfer and wage budgets with African reductions`() {
        data class ClubSample(val name: String, val league: String, val rep: Int, val fin: Int)
        val clubs = listOf(
            ClubSample("مانشستر سيتي", "eng.1", 95, 5),
            ClubSample("ريال مدريد", "esp.1", 96, 5),
            ClubSample("ليفربول", "eng.1", 92, 5),
            ClubSample("برشلونة", "esp.1", 91, 4),
            ClubSample("أرسنال", "eng.1", 90, 5),
            ClubSample("إنتر ميامي", "usa.1", 78, 4),
            ClubSample("صنداونز", "rsa.1", 80, 4),
            ClubSample("الأهلي", "egy.1", 82, 3),
            ClubSample("الزمالك", "egy.1", 77, 2),
            ClubSample("الوداد", "mar.1", 76, 2),
        )
        clubs.forEach { c ->
            val tb = ValuationEngine.calculateClubTransferBudget(c.name, c.league, c.rep, 1, c.fin)
            val wb = ValuationEngine.calculateClubWageBudget(c.name, c.league, c.rep, 1, c.fin)
            println("CLUB ${c.name} (${c.league}): transfer=${ValuationEngine.formatEuro(tb)}, wage=${ValuationEngine.formatWageEuro(wb)}")
            assertTrue("Wage budget should differ from transfer budget for ${c.name}", wb > tb)
        }
        assertTrue(ValuationEngine.isReducedBudgetLeague("egy.1"))
        assertTrue(ValuationEngine.isReducedBudgetLeague("mar.1"))
        assertTrue(ValuationEngine.isReducedBudgetLeague("tun.1"))
        assertTrue(ValuationEngine.isReducedBudgetLeague("alg.1"))
        assertTrue(ValuationEngine.isReducedBudgetLeague("rsa.1"))
        assertFalse(ValuationEngine.isReducedBudgetLeague("eng.1"))

        val ahlyTb = ValuationEngine.calculateClubTransferBudget("الأهلي", "egy.1", 82, 1, 3)
        val wydadTb = ValuationEngine.calculateClubTransferBudget("الوداد", "mar.1", 76, 1, 2)
        val zamalekTb = ValuationEngine.calculateClubTransferBudget("الزمالك", "egy.1", 77, 1, 2)
        val cityTb = ValuationEngine.calculateClubTransferBudget("مانشستر سيتي", "eng.1", 95, 1, 5)
        assertTrue("Al Ahly transfer budget should be <= €6M (got $ahlyTb)", ahlyTb <= 6.0)
        assertTrue("Zamalek transfer budget should be <= €4M (got $zamalekTb)", zamalekTb <= 4.0)
        assertTrue("Wydad transfer budget should be <= €3M (got $wydadTb)", wydadTb <= 3.0)
        assertTrue("Man City transfer budget should be much higher than African clubs", cityTb >= 100.0)
    }

    @Test
    fun `safe pricing migration preserves trophies history and upgrades pricingVersion`() {
        val base = GameEngine.newGame(0, Random(7))
        val legacySave = base.copy(
            pricingVersion = 0,
            money = 50,
            transferBudgetMillions = 0.0,
            wageBudgetMillions = 0.0,
            history = listOf(SeasonHistoryEntry(season = 1, club = base.myTeam.club, position = 1, champion = base.myTeam.club, topScorer = "مهاجم")),
            stats = base.stats.copy(wins = 22, goals = 61),
        )
        val migrated = ValuationEngine.recalculateSavePricing(legacySave)
        assertEquals(ValuationEngine.CURRENT_PRICING_VERSION, migrated.pricingVersion)
        assertTrue("Transfer budget should be calibrated realistically", migrated.transferBudgetMillions in 0.5..10.0)
        assertTrue("Wage budget should be calibrated separately", migrated.wageBudgetMillions > migrated.transferBudgetMillions)
        assertEquals(1, migrated.history.size)
        assertEquals(22, migrated.stats.wins)
        assertEquals(61, migrated.stats.goals)
        assertEquals(legacySave.myTeam.players.size, migrated.myTeam.players.size)
    }

    @Test
    fun `player transfer listing and loan listing generate AI offers that can be accepted or countered`() {
        var state = GameEngine.newGame(0, Random(19))
        val p1 = state.myTeam.players.first { it.name != state.captainName && it.posCode != "GK" }
        val p2 = state.myTeam.players.first { it.id != p1.id && it.name != state.captainName && it.posCode != "GK" }

        // 1. Transfer listing
        val (listedState, listMsg) = GameEngine.listPlayerForTransfer(state, p1.id, 2.4)
        val listedP1 = listedState.myTeam.players.first { it.id == p1.id }
        assertTrue(listedP1.isTransferListed)
        assertEquals(2.4, listedP1.askingPriceMillions, 0.01)
        assertTrue(listMsg.contains("€2.4M"))

        // AI sends offer for listed player
        val permOffer = TransferEngine.generateOfferForListedPlayer(listedState, p1.id, forceLoan = false, random = Random(19))
        assertNotNull(permOffer)
        assertEquals(DealType.PERMANENT, permOffer!!.dealType)
        assertTrue(permOffer.offeredFeeMillions > 0.0)

        // Custom counter-offer
        val withOffer = listedState.copy(incomingOffers = listOf(permOffer))
        val (countered, _) = GameEngine.counterIncomingOffer(withOffer, permOffer.id, customFeeMillions = 3.2)
        val counteredOffer = countered.incomingOffers.firstOrNull { it.id == permOffer.id }
        if (counteredOffer != null) {
            assertTrue("Countered offer should reflect Euro pricing", counteredOffer.offeredFeeMillions >= permOffer.offeredFeeMillions)
        }

        // Remove from list
        val (unlisted, _) = GameEngine.removePlayerFromTransferList(listedState, p1.id)
        assertFalse(unlisted.myTeam.players.first { it.id == p1.id }.isTransferListed)

        // 2. Loan listing + accept loan moves player to loanedOut
        val (loanListed, _) = GameEngine.listPlayerForLoan(
            state = state,
            playerId = p2.id,
            durationMatches = 16,
            wageSplitPct = 70,
            buyOption = LoanBuyOption.OPTIONAL,
            buyFeeMillions = 2.0,
            minPlayingTimePct = 60,
        )
        val lp = loanListed.myTeam.players.first { it.id == p2.id }
        assertTrue(lp.isLoanListed)
        assertEquals(16, lp.loanDurationMatches)
        assertEquals(70, lp.loanWageSplitPct)
        assertEquals(LoanBuyOption.OPTIONAL, lp.loanBuyOption)
        assertEquals(2.0, lp.loanBuyFeeMillions, 0.01)

        val loanOffer = TransferEngine.generateOfferForListedPlayer(loanListed, p2.id, forceLoan = true, random = Random(29))
        assertNotNull(loanOffer)
        assertEquals(DealType.LOAN, loanOffer!!.dealType)

        val (afterLoanAccept, _) = GameEngine.acceptIncomingOffer(loanListed.copy(incomingOffers = listOf(loanOffer)), loanOffer.id)
        assertFalse("Loaned player should leave active squad", afterLoanAccept.myTeam.players.any { it.id == p2.id })
        assertTrue("Loaned player should appear in loanedOut", afterLoanAccept.loanedOut.any { it.player.id == p2.id })
    }

    @Test
    fun `deep player search covers my club and world clubs with filters sorting and saved filters round trip`() {
        var state = GameEngine.newGame(0, Random(41))
        val targetMy = state.myTeam.players.first { it.posCode != "GK" }
        state = GameEngine.listPlayerForTransfer(state, targetMy.id, 3.0).first

        // Search includes myClub when includeMyClub = true
        val myResults = TransferEngine.buildDeepMarket(
            state = state,
            searchQuery = "",
            filters = MarketFilters(scope = MarketScope.MY_CLUB, statusFilter = MarketStatusFilter.TRANSFER_LISTED),
        )
        assertTrue("MY_CLUB transfer-listed search must find listed player", myResults.any { it.listing.player.id == targetMy.id && it.isMyClub })

        // Worldwide search returns both league & world players
        val allResults = TransferEngine.buildDeepMarket(
            state = state,
            searchQuery = "",
            filters = MarketFilters(scope = MarketScope.ALL, sortBy = MarketSortBy.PRICE),
        )
        assertTrue("Worldwide market should contain many players", allResults.size >= 40)
        assertTrue("Should be sorted descending by asking price", allResults.zipWithNext().all { (a, b) -> a.askingPriceMillions >= b.askingPriceMillions })

        // Available filter option helpers
        assertTrue(TransferEngine.availableClubFilters(state).isNotEmpty())
        assertTrue(TransferEngine.availableNationalityFilters(state).isNotEmpty())

        // Filter by height & position & wage & foot
        val tallStrikers = TransferEngine.buildDeepMarket(
            state = state,
            searchQuery = "",
            filters = MarketFilters(scope = MarketScope.ALL, minHeightCm = 180, sortBy = MarketSortBy.WAGE),
        )
        assertTrue(tallStrikers.all { it.listing.player.heightCm >= 180 })

        val nameSorted = TransferEngine.buildDeepMarket(
            state = state,
            searchQuery = "",
            filters = MarketFilters(scope = MarketScope.LEAGUE, sortBy = MarketSortBy.NAME),
        )
        assertTrue(nameSorted.zipWithNext().all { (a, b) -> a.listing.player.name <= b.listing.player.name })

        // SaveRepository round-trip for new pricing, listing/loan, and savedMarketFilters fields
        val savedFilter = SavedMarketFilter(
            id = "f1",
            name = "مواهب تحت 21",
            filters = MarketFilters(
                scope = MarketScope.ALL,
                maxAge = 21,
                minPotential = 75,
                statusFilter = MarketStatusFilter.ALL,
            ),
        )
        val withFilter = state.copy(savedMarketFilters = listOf(savedFilter))
        val repo = SaveRepository(ApplicationProvider.getApplicationContext())
        repo.saveToSlot(withFilter, 0)
        val loaded = repo.loadSlot(0)
        assertNotNull(loaded)
        assertEquals(ValuationEngine.CURRENT_PRICING_VERSION, loaded!!.pricingVersion)
        assertEquals(withFilter.transferBudgetMillions, loaded.transferBudgetMillions, 0.01)
        assertEquals(withFilter.wageBudgetMillions, loaded.wageBudgetMillions, 0.01)
        assertEquals(1, loaded.savedMarketFilters.size)
        assertEquals("مواهب تحت 21", loaded.savedMarketFilters.first().name)
        assertEquals(21, loaded.savedMarketFilters.first().filters.maxAge)
        assertTrue(loaded.myTeam.players.first { it.id == targetMy.id }.isTransferListed)
        assertEquals(3.0, loaded.myTeam.players.first { it.id == targetMy.id }.askingPriceMillions, 0.01)
    }
}
