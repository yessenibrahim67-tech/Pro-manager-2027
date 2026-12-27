package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.CompetitionsEngine
import com.example.data.engine.EconomyEngine
import com.example.data.engine.GameEngine
import com.example.data.engine.LeaguePyramidEngine
import com.example.data.model.Player
import com.example.data.model.TieBreakerRule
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
class Phase2PyramidTest {

    @Test
    fun `country pyramids link England 1-4 and major countries with truthful rule flags`() {
        val eng = LeaguePyramidEngine.pyramidForCountry("eng")
        assertEquals(4, eng.size)
        assertEquals(listOf("eng.1", "eng.2", "eng.3", "eng.4"), eng.map { it.slug })
        assertEquals(listOf(20, 24, 24, 24), eng.map { it.expectedTeamCount })

        listOf("esp", "ger", "ita", "fra", "egy", "mar", "ksa", "tun", "alg", "rsa", "ned").forEach { cc ->
            val divs = LeaguePyramidEngine.pyramidForCountry(cc)
            assertTrue("Expected >= 2 linked divisions for $cc", divs.size >= 2)
        }

        // Unverified 2026/27 regional rules must be truthfully flagged
        assertFalse(LeaguePyramidEngine.ruleForLeague("egy.1").isVerifiedStandard)
        assertFalse(LeaguePyramidEngine.ruleForLeague("mar.1").isVerifiedStandard)
        assertFalse(LeaguePyramidEngine.ruleForLeague("ksa.1").isVerifiedStandard)
        assertEquals(TieBreakerRule.HEAD_TO_HEAD, LeaguePyramidEngine.ruleForLeague("esp.1").tieBreaker)
        assertEquals(TieBreakerRule.GOAL_DIFF, LeaguePyramidEngine.ruleForLeague("eng.1").tieBreaker)
    }

    @Test
    fun `evaluateMyOutcome follows country-specific auto-promote playoff and relegation rules`() {
        val base = GameEngine.newGame(0, Random(7))

        // Germany tier 1 position 16 -> relegation playoff
        val ger1 = base.copy(
            leagueSlug = "ger.1",
            competitions = CompetitionsEngine.ensureInitial(base).competitions!!.copy(leagueTier = 1),
        )
        val gerOutcome = LeaguePyramidEngine.evaluateMyOutcome(ger1, myPos = 16, teamCount = 18, random = Random(7))
        assertTrue(gerOutcome.playoffPending)
        assertTrue(gerOutcome.eventLine.contains("بقاء"))

        // England tier 4 (League Two): pos 3 -> direct promotion to eng.3, pos 5 -> playoff
        val eng4 = base.copy(
            leagueSlug = "eng.4",
            competitions = CompetitionsEngine.ensureInitial(base).competitions!!.copy(leagueTier = 4),
        )
        val eng4Promo = LeaguePyramidEngine.evaluateMyOutcome(eng4, myPos = 3, teamCount = 24, random = Random(7))
        assertTrue(eng4Promo.promotedDirectly)
        assertEquals("eng.3", eng4Promo.nextSlug)
        assertEquals(3, eng4Promo.nextTier)

        val eng4Playoff = LeaguePyramidEngine.evaluateMyOutcome(eng4, myPos = 5, teamCount = 24, random = Random(7))
        assertTrue(eng4Playoff.playoffPending)
        assertFalse(eng4Playoff.promotedDirectly)
    }

    @Test
    fun `squad compliance flags excess foreign players and tie-breaker sorts standings`() {
        val base = GameEngine.newGame(0, Random(13)).copy(leagueSlug = "esp.1")
        val foreignPlayers = base.myTeam.players.mapIndexed { idx, p ->
            if (idx < 6) p.copy(nationality = "البرازيل") else p.copy(nationality = "إسبانيا")
        }
        val withForeigners = base.copy(
            teams = base.teams.mapIndexed { idx, t -> if (idx == base.myClubIndex) t.copy(players = foreignPlayers) else t }
        )
        val report = LeaguePyramidEngine.squadComplianceReport(withForeigners)
        assertTrue("Spain tier 1 allows 3 non-EU; 6 foreigners must flag", report.foreignOverLimit)
        assertTrue(report.issues.isNotEmpty())

        // Tie-breaker test: HEAD_TO_HEAD proxy prefers higher wins at equal points
        val t0 = withForeigners.teams[0].copy(points = 30, wins = 9, goalsFor = 20, goalsAgainst = 12)
        val t1 = withForeigners.teams[1].copy(points = 30, wins = 8, goalsFor = 24, goalsAgainst = 12)
        val tied = withForeigners.copy(teams = listOf(t1, t0) + withForeigners.teams.drop(2))
        val ranked = LeaguePyramidEngine.standingsForLeague(tied)
        assertEquals(t0.id, ranked.first().id)
    }

    @Test
    fun `full pyramid round ticks and season transition record history and swap clubs`() {
        var state = LeaguePyramidEngine.ensurePyramid(GameEngine.newGame(0, Random(21)).copy(leagueSlug = "eng.1"), Random(21))
        val initDivs = state.competitions!!.pyramidDivisions
        assertEquals(4, initDivs.size)

        // Simulate 5 rounds
        for (r in 1..5) {
            state = LeaguePyramidEngine.simulateRoundTick(state, r, Random(21 + r)).first
        }
        val tier2Mid = state.competitions!!.pyramidDivisions.first { it.slug == "eng.2" }
        assertTrue("Sibling division should progress rounds", tier2Mid.playedRounds >= 5)
        assertTrue("Sibling division should generate results", tier2Mid.lastResults.isNotEmpty())

        // Finish season
        val (transitioned, notes) = LeaguePyramidEngine.onSeasonTransition(state, completedSeason = 1, random = Random(99))
        assertTrue("Expected season transition notes for sibling divisions", notes.isNotEmpty())
        val tier2After = transitioned.competitions!!.pyramidDivisions.first { it.slug == "eng.2" }
        assertEquals(0, tier2After.playedRounds)
        assertEquals(1, tier2After.history.size)
        assertTrue(tier2After.history.first().champion.isNotBlank())
        assertTrue(tier2After.history.first().promoted.isNotEmpty())
    }

    @Test
    fun `promotion boosts finances and morale while relegation triggers wage drops and wantsToLeave`() {
        val base = LeaguePyramidEngine.ensurePyramid(GameEngine.newGame(0, Random(33)).copy(leagueSlug = "egy.2"), Random(33))
        val promoted = LeaguePyramidEngine.applyPromotionImpact(
            state = base,
            oldTier = 2,
            newTier = 1,
            oldLeagueName = "دوري المحترفين المصري",
            newLeagueName = "الدوري المصري الممتاز",
        )
        assertTrue(promoted.transferBudgetMillions > base.transferBudgetMillions)
        assertTrue(promoted.wageBudgetMillions > base.wageBudgetMillions)
        assertTrue(promoted.clubReputation >= EconomyEngine.effectiveClubReputation(base) + 6)
        assertNotNull(promoted.competitions?.lastPromotionSummary)
        assertTrue(promoted.competitions!!.lastPromotionSummary!!.isPromotion)

        // Boost a star player rating so relegation marks wantsToLeave deterministically
        val withStar = promoted.copy(
            teams = promoted.teams.mapIndexed { idx, t ->
                if (idx == promoted.myClubIndex) t.copy(
                    players = t.players.mapIndexed { pIdx, p: Player -> if (pIdx == 0) p.copy(rating = 78) else p }
                ) else t
            }
        )
        val shocked = EconomyEngine.applyRelegationEconomyShock(withStar)
        val relegated = LeaguePyramidEngine.applyRelegationWishes(
            state = shocked,
            oldTier = 1,
            newTier = 2,
            oldLeagueName = "الدوري المصري الممتاز",
            newLeagueName = "دوري المحترفين المصري",
        )
        assertTrue(relegated.myTeam.players.any { it.wantsToLeave })
        assertTrue(relegated.myTeam.players.any { it.relegationWageDropPct > 0 })
        assertFalse(relegated.competitions!!.lastPromotionSummary!!.isPromotion)

        // SaveRepository round-trip
        val repo = SaveRepository(ApplicationProvider.getApplicationContext())
        repo.saveToSlot(relegated, 0)
        val loaded = repo.loadSlot(0)
        assertNotNull(loaded)
        assertEquals(LeaguePyramidEngine.CURRENT_PYRAMID_VERSION, loaded!!.competitions!!.pyramidVersion)
        assertTrue(loaded.competitions!!.pyramidDivisions.isNotEmpty())
        assertTrue(loaded.myTeam.players.any { it.wantsToLeave })
        assertNotNull(loaded.competitions!!.lastPromotionSummary)
        assertFalse(loaded.competitions!!.lastPromotionSummary!!.isPromotion)
    }
}
