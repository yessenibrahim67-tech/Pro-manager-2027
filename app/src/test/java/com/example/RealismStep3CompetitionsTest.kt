package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.ContinentalFormatEngine
import com.example.data.engine.GameConstants
import com.example.data.engine.GameEngine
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
@Config(sdk = [36])
class RealismStep3CompetitionsTest {

    @Test
    fun formations_haveRealRightAndLeftFlankCoordinates() {
        val f433 = GameConstants.FORMATIONS[0]
        // In physical LTR pitch coordinates (x=0 left flank, x=1 right flank):
        // RB (index 1) and RW (index 8) must be on the right; LB (index 4) and LW (index 10) on the left.
        assertTrue("RB must be on right flank (>0.5)", f433.spots[1].x > 0.5f)
        assertTrue("LB must be on left flank (<0.5)", f433.spots[4].x < 0.5f)
        assertTrue("RW must be on right flank (>0.5)", f433.spots[8].x > 0.5f)
        assertTrue("LW must be on left flank (<0.5)", f433.spots[10].x < 0.5f)

        val f442 = GameConstants.FORMATIONS[1]
        assertTrue("4-4-2 RM on right flank", f442.spots[8].x > 0.5f)
        assertTrue("4-4-2 LM on left flank", f442.spots[7].x < 0.5f)

        val f352 = GameConstants.FORMATIONS[2]
        assertTrue("3-5-2 RWB on right flank", f352.spots[8].x > 0.5f)
        assertTrue("3-5-2 LWB on left flank", f352.spots[4].x < 0.5f)
    }

    @Test
    fun championsLeague_has36EuropeanClubs_4Pots_8DistinctOpponents_4Home4Away_andNoAwayGoals() {
        val state = GameEngine.newGame(0, Random(7)).copy(leagueSlug = "eng.1")
        val ucl = ContinentalFormatEngine.buildContinentalState(state, qualificationTier = 1, qualificationNote = "المركز 1 الموسم السابق", random = Random(7))

        assertEquals("SWISS_36", ucl.formatType)
        assertEquals("EUROPE", ucl.continentCode)
        assertEquals(36, ucl.totalClubs)
        assertEquals(4, ucl.potCount)
        assertEquals(4, ucl.pots.size)
        assertTrue(ucl.pots.all { it.clubs.size == 9 })
        assertFalse("Away goals rule must be disabled", ucl.awayGoalsRuleActive)
        assertFalse("UCL Final must be a single match", ucl.twoLegFinal)
        assertEquals(36, ucl.leaguePhaseTable.size)

        // Verify zero non-European clubs leaked into UCL
        val myClub = state.myTeam.club
        val allNames = ucl.leaguePhaseTable.map { it.clubName }
        assertEquals(36, allNames.toSet().size)
        assertTrue(allNames.filterNot { it == myClub }.all { ContinentalFormatEngine.isClubFromContinent(it, "EUROPE") })

        // Verify EVERY club has 8 distinct opponents, 4 home and 4 away
        allNames.forEach { club ->
            val myGames = ucl.leaguePhaseFixtures.filter { it.homeClub == club || it.awayClub == club }
            assertEquals("$club must play exactly 8 matches", 8, myGames.size)
            val home = myGames.count { it.homeClub == club }
            val away = myGames.count { it.awayClub == club }
            assertEquals("$club must play 4 home", 4, home)
            assertEquals("$club must play 4 away", 4, away)
            val opps = myGames.map { if (it.homeClub == club) it.awayClub else it.homeClub }.toSet()
            assertEquals("$club must face 8 distinct opponents", 8, opps.size)
        }
    }

    @Test
    fun conferenceLeague_has36EuropeanClubs_6Pots_6DistinctOpponents_3Home3Away() {
        val state = GameEngine.newGame(0, Random(9)).copy(leagueSlug = "eng.1")
        val uecl = ContinentalFormatEngine.buildContinentalState(state, qualificationTier = 3, qualificationNote = "المركز 7", random = Random(9))

        assertEquals("SWISS_36_CONF", uecl.formatType)
        assertEquals(36, uecl.totalClubs)
        assertEquals(6, uecl.potCount)
        assertEquals(6, uecl.pots.size)
        assertTrue(uecl.pots.all { it.clubs.size == 6 })
        assertFalse(uecl.awayGoalsRuleActive)

        uecl.leaguePhaseTable.map { it.clubName }.forEach { club ->
            val myGames = uecl.leaguePhaseFixtures.filter { it.homeClub == club || it.awayClub == club }
            assertEquals("$club must play 6 matches", 6, myGames.size)
            assertEquals("$club must play 3 home", 3, myGames.count { it.homeClub == club })
            assertEquals("$club must play 3 away", 3, myGames.count { it.awayClub == club })
            val opps = myGames.map { if (it.homeClub == club) it.awayClub else it.homeClub }.toSet()
            assertEquals("$club must face 6 distinct opponents", 6, opps.size)
        }
    }

    @Test
    fun caf_afc_conmebol_useCorrectContinentsAndFormats_andFullUclRunCompletesAndPersists() {
        val base = GameEngine.newGame(0, Random(12))

        // CAF: 16 African clubs, 4 groups x 4, two-leg final
        val caf = ContinentalFormatEngine.buildContinentalState(base.copy(leagueSlug = "egy.1"), qualificationTier = 1, random = Random(12))
        assertEquals("GROUPS_16", caf.formatType)
        assertEquals("AFRICA", caf.continentCode)
        assertEquals(4, caf.groups.size)
        assertTrue(caf.twoLegFinal)
        assertTrue(caf.groups.flatten().filterNot { it.isMine }.all { ContinentalFormatEngine.isClubFromContinent(it.clubName, "AFRICA") })

        // AFC: 24 Asian clubs, Swiss league phase, 8 opponents (4H/4A)
        val afc = ContinentalFormatEngine.buildContinentalState(base.copy(leagueSlug = "ksa.1"), qualificationTier = 1, random = Random(12))
        assertEquals("SWISS_24", afc.formatType)
        assertEquals("ASIA", afc.continentCode)
        assertEquals(24, afc.totalClubs)
        assertTrue(afc.leaguePhaseTable.filterNot { it.isMine }.all { ContinentalFormatEngine.isClubFromContinent(it.clubName, "ASIA") })

        // CONMEBOL: 32 South American clubs, 8 groups x 4, single final
        val lib = ContinentalFormatEngine.buildContinentalState(base.copy(leagueSlug = "bra.1"), qualificationTier = 1, random = Random(12))
        assertEquals("GROUPS_32", lib.formatType)
        assertEquals("SOUTH_AMERICA", lib.continentCode)
        assertEquals(8, lib.groups.size)
        assertFalse(lib.twoLegFinal)
        assertTrue(lib.groups.flatten().filterNot { it.isMine }.all { ContinentalFormatEngine.isClubFromContinent(it.clubName, "SOUTH_AMERICA") })

        // Simulate full Champions League season (8 league-phase matchdays + playoff + R16 + QF + SF + Final)
        var euroState = base.copy(
            leagueSlug = "eng.1",
            competitions = base.competitions!!.copy(
                continental = ContinentalFormatEngine.buildContinentalState(base.copy(leagueSlug = "eng.1"), qualificationTier = 1, random = Random(20))
            ),
        )
        repeat(13) {
            euroState = ContinentalFormatEngine.advanceRound(euroState, Random(30 + it)).first
        }
        val finished = euroState.competitions!!.continental
        assertTrue("UCL champion must be crowned after full season", finished.championName.isNotBlank())
        assertTrue(finished.knockouts.any { it.roundName == "ملحق دور الـ16" })
        assertTrue(finished.knockouts.any { it.roundName == "دور الـ16" })
        assertTrue(finished.knockouts.any { it.roundName == "النهائي" && it.played })

        // Verify SaveRepository round-trip persistence
        val repo = SaveRepository(ApplicationProvider.getApplicationContext<Context>())
        val json = repo.exportStateJson(euroState)
        val imported = repo.importSaveJson(json, targetSlotIndex = 1)
        assertTrue(imported.isSuccess)
        val loaded = imported.getOrThrow().second.competitions?.continental
        assertNotNull(loaded)
        assertEquals("SWISS_36", loaded!!.formatType)
        assertEquals("EUROPE", loaded.continentCode)
        assertEquals(36, loaded.leaguePhaseTable.size)
        assertEquals(finished.championName, loaded.championName)
        assertEquals(4, loaded.pots.size)
    }
}
