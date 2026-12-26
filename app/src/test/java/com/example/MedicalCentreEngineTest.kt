package com.example

import com.example.data.engine.GameEngine
import com.example.data.engine.MedicalCentreEngine
import com.example.data.model.RehabPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MedicalCentreEngineTest {

    @Test
    fun legacyNullSaveMigratesMedicalCentre() {
        val start = GameEngine.newGame(0, Random(9))
        val target = start.myTeam.players.first()
        val withInj = start.copy(
            medicalCentre = null,
            teams = start.teams.mapIndexed { idx, t ->
                if (idx == start.myClubIndex) {
                    t.copy(players = t.players.map { if (it.id == target.id) it.copy(outMatches = 3, outReason = "مصاب") else it })
                } else t
            },
        )
        val migrated = MedicalCentreEngine.ensureInitial(withInj)
        val mc = migrated.medicalCentre
        assertNotNull(mc)
        assertEquals(start.myTeam.players.size, mc!!.healthProfiles.size)
        assertEquals(1, mc.activeInjuries.size)
        assertEquals(target.id, mc.activeInjuries.first().playerId)
    }

    @Test
    fun rehabPlansAdjustDurationCostAndRelapseRisk() {
        val base = GameEngine.newGame(0, Random(14)).copy(money = 30)
        val p = base.myTeam.players.first()
        val injured = base.copy(
            medicalCentre = null,
            teams = base.teams.mapIndexed { idx, t ->
                if (idx == base.myClubIndex) {
                    t.copy(players = t.players.map { if (it.id == p.id) it.copy(outMatches = 4, outReason = "مصاب") else it })
                } else t
            },
        ).let { MedicalCentreEngine.ensureInitial(it) }

        val (aggressive, _) = MedicalCentreEngine.setRehabPlan(injured, p.id, RehabPlan.AGGRESSIVE)
        val aggInj = aggressive.medicalCentre!!.activeInjuries.first()
        assertEquals(3, aggInj.matchesRemaining)
        assertTrue(aggInj.relapseRiskPct > injured.medicalCentre!!.activeInjuries.first().relapseRiskPct)

        val fee = MedicalCentreEngine.specialistCostMillions(aggressive, aggInj.severity)
        val (specialist, _) = MedicalCentreEngine.setRehabPlan(aggressive, p.id, RehabPlan.SPECIALIST)
        val specInj = specialist.medicalCentre!!.activeInjuries.first()
        assertEquals(aggressive.money - fee, specialist.money)
        assertTrue(specInj.relapseRiskPct < aggInj.relapseRiskPct)
    }

    @Test
    fun rushingPlayerBackCanBackfireWithRelapse() {
        val base = GameEngine.newGame(0, Random(21))
        val p = base.myTeam.players.first()
        val injured = base.copy(
            medicalCentre = null,
            teams = base.teams.mapIndexed { idx, t ->
                if (idx == base.myClubIndex) {
                    t.copy(players = t.players.map { if (it.id == p.id) it.copy(outMatches = 4, outReason = "مصاب") else it })
                } else t
            },
        ).let { MedicalCentreEngine.ensureInitial(it) }

        val (rushed, msg) = MedicalCentreEngine.rushPlayerBack(injured, p.id)
        assertTrue(msg.contains("الاستعجال"))
        assertTrue(rushed.medicalCentre!!.activeInjuries.isEmpty())
        val watch = rushed.medicalCentre!!.healthProfiles.first { it.playerId == p.id }
        assertEquals(3, watch.rushedWatchMatches)
        assertTrue(watch.rushedRelapsePct >= 32)

        var backfired = false
        for (seed in 1..40) {
            val (after, news) = MedicalCentreEngine.onMatchdayTick(rushed, setOf(p.id), 4, Random(seed))
            if (after.medicalCentre!!.relapsesCount > 0) {
                assertTrue(after.myTeam.players.first { it.id == p.id }.outMatches >= 4)
                assertTrue(news.any { it.contains("انتكاس") })
                backfired = true
                break
            }
        }
        assertTrue("Expected rushing back to backfire with a relapse on at least one roll", backfired)
    }

    @Test
    fun fatigueBuildsWithPlayingAndRestLowersRisk() {
        val base = GameEngine.newGame(0, Random(35))
        val p = base.myTeam.players.first()
        val (afterPlay, _) = MedicalCentreEngine.onMatchdayTick(base, setOf(p.id), 1, Random(2))
        val fatigued = afterPlay.medicalCentre!!.healthProfiles.first { it.playerId == p.id }
        val initial = base.medicalCentre!!.healthProfiles.first { it.playerId == p.id }
        assertTrue(fatigued.fatigueLoad > initial.fatigueLoad)

        val (afterRest, _) = MedicalCentreEngine.restPlayerForRecovery(afterPlay, p.id)
        val rested = afterRest.medicalCentre!!.healthProfiles.first { it.playerId == p.id }
        assertTrue(rested.fatigueLoad < fatigued.fatigueLoad)
        assertTrue(rested.injuryRiskPct <= fatigued.injuryRiskPct)
    }
}
