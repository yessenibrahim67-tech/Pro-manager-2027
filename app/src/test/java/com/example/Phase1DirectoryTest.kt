package com.example

import com.example.data.engine.GameEngine
import com.example.data.engine.GlobalSearchCategory
import com.example.data.engine.WorldDirectoryEngine
import com.example.data.model.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Phase1DirectoryTest {

    @Test
    fun `global search returns results across all six categories`() {
        val state = GameEngine.newGame(0, Random(11))

        val players = WorldDirectoryEngine.searchGlobal(state, "", GlobalSearchCategory.PLAYERS)
        assertTrue("Expected players in global search", players.isNotEmpty())
        assertTrue(players.all { it.category == GlobalSearchCategory.PLAYERS })

        val clubs = WorldDirectoryEngine.searchGlobal(state, "", GlobalSearchCategory.CLUBS)
        assertTrue("Expected clubs in global search", clubs.isNotEmpty())
        assertTrue(clubs.any { it.targetClubId == "l:${state.myTeam.id}" })

        val nations = WorldDirectoryEngine.searchGlobal(state, "", GlobalSearchCategory.NATIONAL_TEAMS)
        assertTrue("Expected national teams in global search", nations.isNotEmpty())
        assertTrue(nations.any { it.targetNationName == "مصر" })

        val comps = WorldDirectoryEngine.searchGlobal(state, "", GlobalSearchCategory.COMPETITIONS)
        assertTrue("Expected competitions in global search", comps.isNotEmpty())
        assertTrue(comps.any { it.targetCompetitionId == "comp:league" })

        val managers = WorldDirectoryEngine.searchGlobal(state, "", GlobalSearchCategory.MANAGERS)
        assertTrue("Expected managers in global search", managers.isNotEmpty())
        assertTrue(managers.any { it.id == "mgr:me" })

        val stadiums = WorldDirectoryEngine.searchGlobal(state, "", GlobalSearchCategory.STADIUMS)
        assertTrue("Expected stadiums in global search", stadiums.isNotEmpty())
        assertTrue(stadiums.all { it.category == GlobalSearchCategory.STADIUMS })

        // Filtered query for my club matches directly
        val clubQuery = WorldDirectoryEngine.searchGlobal(state, state.myTeam.club, GlobalSearchCategory.CLUBS)
        assertTrue(clubQuery.any { it.title == state.myTeam.club })
    }

    @Test
    fun `club profile distinguishes my club, league rival, and world club finances`() {
        val state = GameEngine.newGame(0, Random(17))

        val myProfile = WorldDirectoryEngine.buildClubProfile(state, "l:${state.myTeam.id}")
        assertTrue(myProfile.isMyClub)
        assertFalse(myProfile.isFinancesEstimated)
        assertEquals(state.myTeam.club, myProfile.name)
        assertTrue(myProfile.squad.isNotEmpty())
        assertTrue(myProfile.transferBudgetMillions > 0.0)
        assertTrue(myProfile.wageBudgetMillions > 0.0)

        val rival = state.teams.first { it.id != state.myTeam.id }
        val rivalProfile = WorldDirectoryEngine.buildClubProfile(state, "l:${rival.id}")
        assertFalse(rivalProfile.isMyClub)
        assertTrue(rivalProfile.isFinancesEstimated)
        assertEquals(rival.club, rivalProfile.name)
        assertTrue(rivalProfile.stadiumName.isNotBlank())

        if (state.worldClubs.isNotEmpty()) {
            val wc = state.worldClubs.first()
            val wcProfile = WorldDirectoryEngine.buildClubProfile(state, wc.id)
            assertFalse(wcProfile.isMyClub)
            assertTrue(wcProfile.isFinancesEstimated)
            assertEquals(wc.name, wcProfile.name)
            assertEquals(wc.country, wcProfile.country)
        }
    }

    @Test
    fun `competition profiles build cleanly for league, cup, super cup, and continental`() {
        val state = GameEngine.newGame(0, Random(23))

        val league = WorldDirectoryEngine.buildCompetitionProfile(state, "comp:league")
        assertEquals("LEAGUE", league.kind)
        assertTrue(league.isActiveLeague)
        assertEquals(state.teams.size, league.table.size)
        assertTrue(league.rules.isNotEmpty())

        val cup = WorldDirectoryEngine.buildCompetitionProfile(state, "comp:cup")
        assertEquals("CUP", cup.kind)
        assertFalse(cup.isActiveLeague)
        assertTrue(cup.rules.isNotEmpty())

        val superCup = WorldDirectoryEngine.buildCompetitionProfile(state, "comp:super")
        assertEquals("SUPER", superCup.kind)
        assertFalse(superCup.isActiveLeague)
        assertTrue(superCup.fixtures.isNotEmpty())

        val cont = WorldDirectoryEngine.buildCompetitionProfile(state, "comp:continental")
        assertEquals("CONTINENTAL", cont.kind)
        assertFalse(cont.isActiveLeague)
        assertTrue(cont.rules.isNotEmpty())
        assertTrue(cont.bracketRounds.isNotEmpty())
    }

    @Test
    fun `national team profile aggregates matching players from game squads`() {
        val state = GameEngine.newGame(0, Random(31))
        val targetNation = state.myTeam.players.firstOrNull { it.nationality.isNotBlank() }?.nationality ?: "مصر"
        val profile = WorldDirectoryEngine.buildNationalTeamProfile(state, targetNation)

        assertEquals(targetNation, profile.name)
        assertTrue(profile.fifaRanking > 0)
        assertTrue(profile.confederation.isNotBlank())
        assertTrue(profile.isEstimated)
        assertTrue("Expected at least one player matching $targetNation", profile.squad.isNotEmpty())
        assertTrue(profile.fixtures.isNotEmpty())
        assertTrue(profile.history.isNotEmpty())
    }

    @Test
    fun `groupPlayerAttributes separates technical, mental, physical, and goalkeeping for outfield and GK`() {
        val striker = Player(id = "st1", name = "Striker", posCode = "ST", group = "FWD", age = 24, rating = 82, fitness = 94)
        val outfield = WorldDirectoryEngine.groupPlayerAttributes(striker)
        assertTrue(outfield.technical.size >= 4)
        assertTrue(outfield.mental.size >= 4)
        assertTrue(outfield.physical.size >= 4)
        assertTrue(outfield.goalkeeping.isNotEmpty())
        assertTrue(outfield.goalkeeping.all { it.second <= 45 })

        val gk = Player(id = "gk1", name = "Keeper", posCode = "GK", group = "GK", age = 27, rating = 84, fitness = 98)
        val keeper = WorldDirectoryEngine.groupPlayerAttributes(gk)
        assertTrue(keeper.technical.isNotEmpty())
        assertTrue(keeper.mental.isNotEmpty())
        assertTrue(keeper.physical.isNotEmpty())
        assertTrue(keeper.goalkeeping.size >= 4)
        assertTrue(keeper.goalkeeping.any { it.second >= 80 })
    }
}
