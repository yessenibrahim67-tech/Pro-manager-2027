package com.example

import com.example.data.engine.CareerBoardEngine
import com.example.data.engine.ClubManagementEngine
import com.example.data.engine.GameEngine
import com.example.data.model.BoardObjective
import com.example.data.model.CoachingLicence
import com.example.data.model.InboxAction
import com.example.data.model.InboxCategory
import com.example.data.model.InboxMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Phase7EconomyCareerTest {

    private fun freshState(money: Int = 40): com.example.data.model.GameState {
        val base = GameEngine.newGame(0, Random(7))
        return CareerBoardEngine.ensureInitial(base.copy(money = money))
    }

    @Test
    fun timedFacilityUpgrade_deductsCost_countsDown_andCompletes() {
        val initial = freshState(money = 40)
        val startLvl = initial.stadiumLevel
        val expectedCost = startLvl * 8

        val (started, msg) = CareerBoardEngine.startTimedUpgrade(initial, CareerBoardEngine.FACILITY_STADIUM)
        assertTrue(msg.contains("يكتمل خلال 6 جولات"))
        assertEquals(40 - expectedCost, started.money)
        assertEquals(startLvl, started.stadiumLevel) // NOT instant!
        assertEquals(1, started.careerBoard!!.activeUpgrades.size)

        // Second click while building is rejected
        val (dup, dupMsg) = CareerBoardEngine.startTimedUpgrade(started, CareerBoardEngine.FACILITY_STADIUM)
        assertEquals(started.money, dup.money)
        assertTrue(dupMsg.contains("قيد الإنشاء"))

        // Tick 5 rounds — still in progress
        var cur = started
        for (r in 1..5) {
            cur = CareerBoardEngine.onMatchdayTick(cur, isHome = true, won = true, draw = false, roundCompleted = r).first
        }
        assertEquals(startLvl, cur.stadiumLevel)
        assertEquals(1, cur.careerBoard!!.activeUpgrades.first().roundsRemaining)

        // Tick 6th round — finishes construction and increments stadiumLevel!
        val (done, doneNews) = CareerBoardEngine.onMatchdayTick(cur, isHome = false, won = false, draw = true, roundCompleted = 6)
        assertEquals(startLvl + 1, done.stadiumLevel)
        assertTrue(done.careerBoard!!.activeUpgrades.isEmpty())
        assertTrue(doneNews.any { it.contains("اكتمل") })
    }

    @Test
    fun matchdayTick_tracksMerchYouthTravel_andCreatesMonthlyReports() {
        var state = freshState(money = 30)
        for (r in 1..4) {
            val isHome = r % 2 == 1
            state = CareerBoardEngine.onMatchdayTick(
                state = state,
                isHome = isHome,
                won = r % 2 == 0,
                draw = false,
                roundCompleted = r,
            ).first
        }
        val cb = state.careerBoard!!
        assertTrue("Merchandise income should accumulate", cb.merchandiseTotal > 0f)
        assertTrue("Youth academy cost should accumulate", cb.youthCostTotal > 0f)
        assertTrue("Away match travel cost should accumulate", cb.travelCostTotal > 0f)
        assertEquals("Monthly report should be emitted at round 4", 1, cb.monthlyReports.size)
        assertEquals(1, cb.monthlyReports.first().monthIndex)
    }

    @Test
    fun missedObjectiveDeadline_addsPenaltyAndBoardWarning() {
        val base = freshState(money = 25)
        val cm = base.clubMgmt ?: ClubManagementEngine.ensureInitial(base).clubMgmt!!
        val overdueObj = BoardObjective(
            id = "obj_overdue_test",
            title = "اختبار الهدف المتأخر",
            targetDesc = "تحقيق 20 انتصار",
            deadlineRound = 4,
            rewardMoney = 3,
            rewardTrust = 10,
            progress = 1,
            target = 20,
            completed = false,
            claimed = false,
        )
        val withObj = base.copy(clubMgmt = cm.copy(objectives = cm.objectives + overdueObj), trust = 60)
        val beforeRep = withObj.careerBoard!!.managerReputation

        val (after, news) = CareerBoardEngine.onMatchdayTick(withObj, isHome = true, won = false, draw = false, roundCompleted = 4)
        assertEquals(53, after.trust)
        assertEquals(1, after.careerBoard!!.boardWarnings)
        assertTrue(after.careerBoard!!.managerReputation < beforeRep)
        assertTrue(news.any { it.contains("تحذير إدارة") })

        // Re-running on same objective does NOT double penalize
        val (afterAgain, _) = CareerBoardEngine.onMatchdayTick(after, isHome = true, won = false, draw = false, roundCompleted = 5)
        assertEquals(1, afterAgain.careerBoard!!.boardWarnings)
    }

    @Test
    fun coachingLicence_andNationalTeamOffer_progression() {
        val base = freshState(money = 30)
        val qualified = base.copy(
            stats = base.stats.copy(wins = 10),
            careerBoard = base.careerBoard!!.copy(managerReputation = 50, licence = CoachingLicence.NATIONAL_C),
        )
        val (licB, msgB) = CareerBoardEngine.upgradeLicence(qualified)
        assertEquals(CoachingLicence.NATIONAL_B, licB.careerBoard!!.licence)
        assertTrue(msgB.contains("B"))
        assertEquals(27, licB.money)

        val (licA, _) = CareerBoardEngine.upgradeLicence(licB)
        assertEquals(CoachingLicence.CONTINENTAL_A, licA.careerBoard!!.licence)

        val natOffer = CareerBoardEngine.availableNationalJobOffer(licA)
        assertNotNull("National team offer should unlock at Continental A licence", natOffer)

        val (withNat, natMsg) = CareerBoardEngine.acceptNationalJob(licA, natOffer!!)
        assertEquals(natOffer.nationName, withNat.careerBoard!!.activeNationalJob)
        assertTrue(natMsg.contains("منتخب"))
        assertNull(CareerBoardEngine.availableNationalJobOffer(withNat))
    }

    @Test
    fun urgentInboxDecision_blocksUntilResolved_andLegacySaveMigratesSafely() {
        // Legacy save migration (careerBoard == null)
        val legacy = GameEngine.newGame(0, Random(9)).copy(careerBoard = null)
        val migrated = CareerBoardEngine.ensureInitial(legacy)
        assertNotNull(migrated.careerBoard)

        // Initial board pledge message is an urgent decision required before match kickoff
        assertNotNull(CareerBoardEngine.blockingInboxDecision(migrated))
        val clearedInitial = migrated.copy(
            inbox = migrated.inbox.map { if (it.requiresAction) it.copy(resolvedLabel = "تم الرد") else it }
        )
        assertNull(CareerBoardEngine.blockingInboxDecision(clearedInitial))

        val urgentMsg = InboxMessage(
            id = "urgent_test_1",
            sender = "مجلس الإدارة",
            title = "قرار عاجل حول المكافآت",
            body = "يجب الرد قبل المباراة القادمة",
            category = InboxCategory.BOARD,
            isUrgent = true,
            requiresAction = true,
            actions = listOf(InboxAction("approve", "موافقة", true)),
        )
        val withUrgent = clearedInitial.copy(inbox = listOf(urgentMsg) + clearedInitial.inbox)
        assertEquals("urgent_test_1", CareerBoardEngine.blockingInboxDecision(withUrgent)?.id)

        val resolved = withUrgent.copy(
            inbox = withUrgent.inbox.map { if (it.id == "urgent_test_1") it.copy(resolvedLabel = "موافقة") else it }
        )
        assertNull(CareerBoardEngine.blockingInboxDecision(resolved))
    }
}
