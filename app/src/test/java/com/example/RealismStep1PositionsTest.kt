package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.GameEngine
import com.example.data.engine.PositionFamiliarity
import com.example.data.engine.PositionSystemEngine
import com.example.data.engine.SquadDevelopmentEngine
import com.example.data.model.Player
import com.example.data.storage.SaveRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RealismStep1PositionsTest {

    @Test
    fun canonicalPositions_areAll15_andLegacyAliasesNormalize() {
        val expected = setOf(
            "GK", "RB", "LB", "CB", "RWB", "LWB",
            "DM", "CM", "AM", "RM", "LM", "RW", "LW", "SS", "ST",
        )
        assertEquals(expected, PositionSystemEngine.CANONICAL_POSITIONS.toSet())
        assertEquals("DM", PositionSystemEngine.normalizePosCode("CDM"))
        assertEquals("AM", PositionSystemEngine.normalizePosCode("CAM"))
        assertEquals("ST", PositionSystemEngine.normalizePosCode("CF"))
    }

    @Test
    fun newGameSquad_isBalancedByRealPositions_withZeroStarterWarningsIn433() {
        val state = GameEngine.newGame(0, Random(2026))
        val warnings = PositionSystemEngine.analyzeLineupWarnings(state.myTeam, formationIndex = 0)
        assertTrue(
            "Starting XI in 4-3-3 should have zero wrong-position warnings, found: $warnings",
            warnings.isEmpty(),
        )
        assertEquals("GK", state.myTeam.players[0].posCode)
        assertEquals("RB", state.myTeam.players[1].posCode)
        assertEquals("LB", state.myTeam.players[4].posCode)
        assertEquals("DM", state.myTeam.players[6].posCode)
        assertEquals("ST", state.myTeam.players[9].posCode)
        // Wingers configured as inverted inside forwards naturally
        assertEquals("شمال", state.myTeam.players[8].preferredFoot)
        assertEquals("يمين", state.myTeam.players[10].preferredFoot)
    }

    @Test
    fun outOfPositionPenalty_lowersStrength_flagsWarning_andAutoPickRepairs() {
        val clean = GameEngine.newGame(0, Random(42))
        val cleanStrength = GameEngine.strength(clean.myTeam, clean)

        // Swap GK (0) with ST (9) -> catastrophic out-of-position lineup
        val scrambled = GameEngine.swapPlayers(clean, 0, 9)
        val scrambledStrength = GameEngine.strength(scrambled.myTeam, scrambled)
        val warnings = PositionSystemEngine.analyzeLineupWarnings(scrambled.myTeam, scrambled.formationIndex)

        assertTrue(
            "Swapping GK and ST must severely drop team strength ($cleanStrength -> $scrambledStrength)",
            scrambledStrength < cleanStrength - 5.0,
        )
        assertTrue("Must flag at least 2 severe warnings", warnings.size >= 2)
        assertTrue(warnings.all { it.familiarity == PositionFamiliarity.UNFAMILIAR })

        val (repaired, _) = GameEngine.autoPickBalancedLineup(scrambled)
        val repairedWarnings = PositionSystemEngine.analyzeLineupWarnings(repaired.myTeam, repaired.formationIndex)
        assertEquals("GK", repaired.myTeam.players[0].posCode)
        assertTrue("Auto-picked balanced XI should clear all severe warnings", repairedWarnings.isEmpty())
    }

    @Test
    fun retraining_takesMonths_andProgressesFamiliarityOrganically() {
        var state = GameEngine.newGame(0, Random(15))
        // Pick CB (slot 2) and retrain to distant position ST
        val targetPlayer = state.myTeam.players[2]
        val (started, _) = SquadDevelopmentEngine.startPositionTraining(state, targetPlayer.id, "ST")
        state = started

        val afterOneWeek = SquadDevelopmentEngine.applyWeeklyTrainingTick(state, 1, Random(15)).first
        val jobAfter1 = afterOneWeek.squadDev!!.positionTraining[targetPlayer.id]
        assertTrue("Distant retraining must NOT complete in 1 week", jobAfter1 != null && jobAfter1.progress < 40)

        var cur = afterOneWeek
        for (w in 2..12) {
            cur = SquadDevelopmentEngine.applyWeeklyTrainingTick(cur, w, Random(15 + w)).first
        }
        val stillTrainingOrGraduallyImproving = cur.myTeam.players.first { it.id == targetPlayer.id }
        val jobAfter12 = cur.squadDev!!.positionTraining[targetPlayer.id]
        assertTrue(
            "After 12 weeks (~3 months) distant position retraining should still be in progress or below instant unlock",
            jobAfter12 != null && jobAfter12.progress in 30..99,
        )
        assertTrue(
            "Familiarity map should reflect ongoing retraining progress",
            (stillTrainingOrGraduallyImproving.positionFamiliarityMap["ST"] ?: 0) >= 35,
        )
    }

    @Test
    fun preferredFootAndRoles_matchRealFootballArchetypes() {
        val invertedRw = Player(
            id = "p1", name = "جناح عكسي", group = "هجوم", posCode = "RW",
            rating = 82, age = 24, preferredFoot = "شمال",
        )
        assertEquals("مهاجم داخلي", PositionSystemEngine.defaultRoleForPlayer(invertedRw, "RW"))

        val targetMan = Player(
            id = "p2", name = "مهاجم طويل", group = "هجوم", posCode = "ST",
            rating = 80, age = 26, heightCm = 191,
        )
        assertEquals("مهاجم محطة", PositionSystemEngine.defaultRoleForPlayer(targetMan, "ST"))

        val bpd = Player(
            id = "p3", name = "مدافع بنّاء", group = "دفاع", posCode = "CB",
            rating = 81, age = 25, attributes = mapOf("تمرير" to 78, "دفاع" to 79),
        )
        assertEquals("مدافع بنّاء", PositionSystemEngine.defaultRoleForPlayer(bpd, "CB"))
    }

    @Test
    fun manualCorrectionAndLegacySaveMigration_persistAcrossJsonRoundTrip() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(context)
        repo.clearSave()

        val legacyPlayer = Player(
            id = "legacy_1",
            name = "لاعب قديم",
            group = "وسط",
            posCode = "CDM",
            rating = 77,
            age = 25,
            secondaryPosCodes = listOf("CAM", "CF"),
        )
        val migrated = PositionSystemEngine.migratePlayerPositions(legacyPlayer)
        assertEquals("DM", migrated.posCode)
        assertEquals(listOf("AM", "ST"), migrated.secondaryPosCodes)

        var state = GameEngine.newGame(0, Random(88))
        val targetId = state.myTeam.players[5].id
        val (corrected, msg) = PositionSystemEngine.correctPlayerPosition(
            state = state,
            playerId = targetId,
            newPrimaryPos = "DM",
            newSecondaryPositions = listOf("CM", "CB"),
            newPreferredFoot = "شمال",
            reportNote = "مركز رسمي متحقق منه",
        )
        assertTrue(msg.contains("تم تصحيح"))
        state = corrected

        val exported = repo.exportStateJson(state)
        val imported = repo.importSaveJson(exported, targetSlotIndex = 4)
        assertTrue(imported.isSuccess)
        val loadedPlayer = imported.getOrThrow().second.myTeam.players.first { it.id == targetId }
        assertEquals("DM", loadedPlayer.posCode)
        assertEquals(listOf("CM", "CB"), loadedPlayer.secondaryPosCodes)
        assertEquals("شمال", loadedPlayer.preferredFoot)
        assertTrue(loadedPlayer.positionVerifiedByUser)
        assertEquals("مركز رسمي متحقق منه", loadedPlayer.positionReportNote)
        assertEquals(100, loadedPlayer.positionFamiliarityMap["DM"])
        assertFalse(PositionSystemEngine.evaluatePosition(loadedPlayer, "DM").familiarity.isWarning)
    }
}
