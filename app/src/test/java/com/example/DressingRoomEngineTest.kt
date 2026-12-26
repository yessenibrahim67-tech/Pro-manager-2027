package com.example

import com.example.data.engine.DressingRoomEngine
import com.example.data.engine.GameEngine
import com.example.data.model.LeadershipTier
import com.example.data.model.PlayerPromise
import com.example.data.model.PromiseKind
import com.example.data.model.PromiseStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DressingRoomEngineTest {

    @Test
    fun legacyNullSaveMigratesDressingRoom() {
        val base = GameEngine.newGame(0, Random(7)).copy(dressingRoom = null)
        val migrated = DressingRoomEngine.ensureInitial(base, Random(13))
        val dr = migrated.dressingRoom
        assertNotNull(dr)
        assertTrue(migrated.captainName.isNotBlank())
        assertTrue(dr!!.viceCaptainName.isNotBlank())
        assertNotEquals(migrated.captainName, dr.viceCaptainName)
        assertTrue(dr.leaders.any { it.tier == LeadershipTier.CAPTAIN })
        assertTrue(dr.leaders.any { it.tier == LeadershipTier.VICE_CAPTAIN })
        assertTrue(dr.friendships.isNotEmpty())
        assertTrue(dr.cliques.isNotEmpty())
        assertTrue(dr.atmosphere in 15..99)
        assertTrue(dr.cohesion in 20..99)
    }

    @Test
    fun captainChangeUpdatesHierarchyAndCanCreateUnrest() {
        val start = GameEngine.newGame(0, Random(17))
        val dr = start.dressingRoom!!
        val oldCap = start.captainName
        val candidate = start.myTeam.players.first { it.name != oldCap && it.name != dr.viceCaptainName }

        val updated = DressingRoomEngine.onCaptainChanged(start, candidate.name)
        assertEquals(candidate.name, updated.captainName)
        assertEquals(
            candidate.name,
            updated.dressingRoom!!.leaders.first { it.tier == LeadershipTier.CAPTAIN }.playerName,
        )
        val newCapHappy = updated.myTeam.players.first { it.name == candidate.name }.happiness
        val oldCapHappy = updated.myTeam.players.first { it.name == oldCap }.happiness
        assertTrue(newCapHappy >= candidate.happiness)
        assertTrue(oldCapHappy <= start.myTeam.players.first { it.name == oldCap }.happiness)
    }

    @Test
    fun mentoringGroupCreatesFriendshipAndCompletesSessions() {
        val start = GameEngine.newGame(0, Random(31))
        val players = start.myTeam.players
        val mentor = players.first { it.age >= 26 || it.rating >= 74 }
        val mentee = players.first { it.id != mentor.id && it.age <= 24 }

        val (withGroup, msg) = DressingRoomEngine.createMentoringGroup(
            state = start,
            mentorId = mentor.id,
            menteeIds = listOf(mentee.id),
            focus = DressingRoomEngine.MENTORING_FOCUSES[1],
        )
        assertTrue(msg.contains("مجموعة توجيه"))
        val grp = withGroup.dressingRoom!!.mentoringGroups.first { it.mentorId == mentor.id }
        assertTrue(grp.menteeIds.contains(mentee.id))

        var cur = withGroup
        repeat(6) { idx ->
            cur = DressingRoomEngine.onMatchdayTick(cur, won = true, draw = false, roundCompleted = idx + 1, random = Random(idx)).first
        }
        val afterGrp = cur.dressingRoom!!.mentoringGroups.first { it.mentorId == mentor.id }
        assertTrue("Expected mentoring group to complete at least one session", afterGrp.sessionsCompleted >= 1)
    }

    @Test
    fun brokenPromiseTriggersUnrestAndSpreadsToFriends() {
        val start = GameEngine.newGame(0, Random(55))
        val dr = start.dressingRoom!!
        val fr = dr.friendships.first()
        val pId = fr.playerAId
        val friendId = fr.playerBId
        val pBefore = start.myTeam.players.first { it.id == pId }
        val fBefore = start.myTeam.players.first { it.id == friendId }

        val promisedState = start.copy(
            teams = start.teams.mapIndexed { idx, t ->
                if (idx == start.myClubIndex) {
                    t.copy(players = t.players.map { if (it.id == pId) it.copy(satOutCount = 4) else it })
                } else t
            },
            dressingRoom = dr.copy(
                promises = listOf(
                    PlayerPromise(
                        id = "prm_test_break",
                        playerId = pId,
                        playerName = pBefore.name,
                        kind = PromiseKind.PLAYING_TIME,
                        title = "وعد مشاركة أساسية",
                        targetRound = 5,
                        status = PromiseStatus.ACTIVE,
                        severity = 3,
                        progressPct = 20,
                    )
                )
            ),
        )

        val (after, news) = DressingRoomEngine.onMatchdayTick(promisedState, won = false, draw = false, roundCompleted = 5, random = Random(3))
        val afterDr = after.dressingRoom!!
        assertEquals(PromiseStatus.BROKEN, afterDr.promises.first { it.id == "prm_test_break" }.status)
        assertTrue(afterDr.activeUnrestCount >= 1)
        assertTrue(news.any { it.contains("أزمة في غرفة الملابس") })
        val pAfter = after.myTeam.players.first { it.id == pId }
        val fAfter = after.myTeam.players.first { it.id == friendId }
        assertTrue(pAfter.happiness < pBefore.happiness)
        assertTrue(fAfter.happiness < fBefore.happiness)
    }

    @Test
    fun teamMeetingAndAddressingUnrestStabilizeRoom() {
        val start = GameEngine.newGame(0, Random(77))
        val dr = start.dressingRoom!!
        val player = start.myTeam.players.first()
        val withUnrest = start.copy(
            round = 4,
            dressingRoom = dr.copy(
                lastMeetingRound = 0,
                unrestIssues = listOf(
                    com.example.data.model.UnrestIssue(
                        id = "iss_1",
                        leaderPlayerId = player.id,
                        leaderPlayerName = player.name,
                        title = "توتر بسبب دقائق اللعب",
                        reason = "لم يشارك في آخر مباريات",
                        severity = 2,
                        supporterIds = listOf(start.myTeam.players[1].id),
                        roundsActive = 1,
                    )
                ),
            ),
        )

        val (afterMeet, _) = DressingRoomEngine.holdTeamMeeting(withUnrest, "ENCOURAGE")
        assertTrue(afterMeet.morale >= withUnrest.morale)
        assertEquals(4, afterMeet.dressingRoom!!.lastMeetingRound)

        val (afterResolve, _) = DressingRoomEngine.addressUnrest(afterMeet, "iss_1", "PROMISE")
        assertEquals(0, afterResolve.dressingRoom!!.activeUnrestCount)
        assertTrue(afterResolve.dressingRoom!!.promises.any { it.playerId == player.id })
    }
}
