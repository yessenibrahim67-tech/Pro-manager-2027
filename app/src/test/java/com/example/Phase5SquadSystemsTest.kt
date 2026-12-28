package com.example

import com.example.data.engine.GameEngine
import com.example.data.engine.SquadDevelopmentEngine
import com.example.data.model.IndividualTrainingFocus
import com.example.data.model.TrainingSessionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Phase5SquadSystemsTest {

    @Test
    fun slotDuties_andThreePresets_affectTacticsAndPersistInState() {
        val base = GameEngine.newGame(0, Random(42))
        val attState = SquadDevelopmentEngine.setSlotDuty(base, 10, "هجوم")
        val defState = SquadDevelopmentEngine.setSlotDuty(base, 10, "دفاع")

        assertEquals("هجوم", attState.tactics.slotDuties[10])
        assertEquals("دفاع", defState.tactics.slotDuties[10])

        val attSummary = GameEngine.currentTactic(attState)
        val defSummary = GameEngine.currentTactic(defState)
        assertTrue(attSummary.scoredFactor > defSummary.scoredFactor)

        var withPresets = GameEngine.savePreset(attState, "1")
        withPresets = GameEngine.savePreset(withPresets, "2")
        withPresets = GameEngine.savePreset(withPresets, "3")
        assertTrue(withPresets.presets.containsKey("1"))
        assertTrue(withPresets.presets.containsKey("2"))
        assertTrue(withPresets.presets.containsKey("3"))
        assertEquals("هجوم", withPresets.presets["3"]?.tactics?.slotDuties?.get(10))
    }

    @Test
    fun weeklyTrainingPlan_loadScore_coachQuality_andFamiliarityGrowth() {
        val base = GameEngine.newGame(0, Random(11))
        val heavyPlan = List(7) { TrainingSessionType.PHYSICAL }
        val lightPlan = List(7) { TrainingSessionType.RECOVERY }
        assertTrue(SquadDevelopmentEngine.computeWeeklyLoadScore(heavyPlan) > SquadDevelopmentEngine.computeWeeklyLoadScore(lightPlan))

        var state = base
        repeat(7) { day ->
            state = SquadDevelopmentEngine.setWeeklySession(state, day, TrainingSessionType.TACTICAL).first
        }
        val famBefore = state.squadDev!!.tacticalFamiliarity
        val (afterTick, _) = SquadDevelopmentEngine.applyWeeklyTrainingTick(state, roundCompleted = 1, random = Random(7))
        assertTrue(afterTick.squadDev!!.tacticalFamiliarity > famBefore)

        val baseMult = SquadDevelopmentEngine.coachQualityMultiplier(base)
        val upgradedStaff = base.clubMgmt!!.staff.map { it.copy(level = 5) }
        val boostedState = base.copy(clubMgmt = base.clubMgmt!!.copy(trainingLevel = 5, staff = upgradedStaff))
        assertTrue(SquadDevelopmentEngine.coachQualityMultiplier(boostedState) > baseMult)
    }

    @Test
    fun individualFocus_andPositionTraining_unlocksSecondaryPosition() {
        val base = GameEngine.newGame(0, Random(19))
        val outfield = base.myTeam.players.first { it.group != "حارس" }
        val targetPos = SquadDevelopmentEngine.POSITION_CODES.first { it != outfield.posCode && it != "GK" }

        val (withFocus, _) = SquadDevelopmentEngine.setIndividualFocus(base, outfield.id, IndividualTrainingFocus.TECHNIQUE)
        assertEquals(IndividualTrainingFocus.TECHNIQUE, withFocus.squadDev?.individualFocuses?.get(outfield.id))

        var state = SquadDevelopmentEngine.startPositionTraining(withFocus, outfield.id, targetPos).first
        assertEquals(targetPos, state.squadDev?.positionTraining?.get(outfield.id)?.targetPosCode)

        // Simulate realistic multi-month retraining (~6-7 months = 28 weekly ticks)
        repeat(28) { i ->
            state = SquadDevelopmentEngine.applyWeeklyTrainingTick(state, roundCompleted = i + 1, random = Random(i + 100)).first
        }
        val updatedPlayer = state.myTeam.players.first { it.id == outfield.id }
        assertTrue("Expected $targetPos in secondaryPosCodes", targetPos in updatedPlayer.secondaryPosCodes)
        assertFalse(state.squadDev?.positionTraining?.containsKey(outfield.id) == true)
    }

    @Test
    fun youthPotentialRange_narrowsWithScouting_andYouthMatchSimulates() {
        val lowScout = GameEngine.newGame(0, Random(5)).copy(academyLevel = 1, scoutLevel = 1)
        val youth = lowScout.youthSquad.first()
        val (low1, high1) = SquadDevelopmentEngine.youthPotentialRange(youth, lowScout)
        val spreadLow = high1 - low1

        val highStaff = lowScout.clubMgmt!!.staff.map {
            if (it.role.contains("الكشاف")) it.copy(level = 5) else it
        }
        val highScout = lowScout.copy(
            academyLevel = 5,
            scoutLevel = 5,
            clubMgmt = lowScout.clubMgmt!!.copy(staff = highStaff),
        )
        val (low2, high2) = SquadDevelopmentEngine.youthPotentialRange(youth, highScout)
        val spreadHigh = high2 - low2

        assertTrue("Expected higher scouting/academy precision to narrow range ($spreadHigh < $spreadLow)", spreadHigh < spreadLow)
        assertTrue(low2 >= youth.player.rating && high2 <= 99)

        val matchResult = SquadDevelopmentEngine.simulateYouthMatch(lowScout, roundCompleted = 3, random = Random(9))
        assertEquals(3, matchResult.round)
        assertTrue(matchResult.myGoals in 0..5)
        assertTrue(matchResult.oppGoals in 0..4)
        assertTrue(matchResult.opponentName.isNotBlank())
    }

    @Test
    fun fullSevenStaffRoles_hire_fire_andAdviceQuality() {
        val base = GameEngine.newGame(0, Random(23)).copy(money = 40)
        val staff = base.clubMgmt!!.staff
        assertEquals(7, staff.size)
        val roleNames = staff.map { it.role }.toSet()
        assertTrue("محلل الأداء" in roleNames)
        assertTrue("الكشاف الرئيسي" in roleNames)
        assertTrue("المدير الرياضي" in roleNames)

        val analyst = staff.first { it.role == "محلل الأداء" }
        val (afterFire, _) = SquadDevelopmentEngine.fireStaffMember(base, analyst.id)
        assertTrue(afterFire.clubMgmt!!.staff.none { it.role == "محلل الأداء" })

        val vacantAdvice = SquadDevelopmentEngine.staffAdviceSummary(afterFire).first { it.first == "محلل الأداء" }.second
        assertTrue(vacantAdvice.contains("شاغر"))

        val candidates = SquadDevelopmentEngine.generateStaffCandidates(afterFire, "محلل الأداء", Random(31))
        assertEquals(3, candidates.size)
        val picked = candidates.last()
        val (afterHire, _) = SquadDevelopmentEngine.hireStaffCandidate(afterFire, picked)
        val hired = afterHire.clubMgmt!!.staff.firstOrNull { it.role == "محلل الأداء" }
        assertNotNull(hired)
        assertEquals(picked.name, hired!!.name)
        assertEquals(picked.level, hired.level)
    }

    @Test
    fun legacySaveWithoutSquadDev_migratesSafely() {
        val base = GameEngine.newGame(0, Random(17))
        val legacyStaff = base.clubMgmt!!.staff.take(4)
        val legacy = base.copy(
            squadDev = null,
            clubMgmt = base.clubMgmt!!.copy(staff = legacyStaff),
        )
        val migrated = SquadDevelopmentEngine.ensureInitial(legacy, Random(17))
        assertNotNull(migrated.squadDev)
        assertEquals(7, migrated.squadDev!!.weeklyPlan.size)
        assertEquals(7, migrated.clubMgmt!!.staff.size)
    }
}
