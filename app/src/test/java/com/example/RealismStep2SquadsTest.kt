package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.GameEngine
import com.example.data.engine.SquadAuditEngine
import com.example.data.model.DataSourceTag
import com.example.data.model.InboundLoanContract
import com.example.data.model.LoanBuyOption
import com.example.data.model.Player
import com.example.data.model.WorldClub
import com.example.data.model.YouthPlayer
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
class RealismStep2SquadsTest {

    @Test
    fun ensureUniqueShirtNumbers_fixesDuplicatesAndZerosAndPrioritizesGk() {
        val base = GameEngine.newGame(0, Random(101))
        val dirtyPlayers = base.myTeam.players.take(14).mapIndexed { idx, p ->
            when (idx) {
                0 -> p.copy(posCode = "GK", group = "GK", shirtNumber = 0)
                1 -> p.copy(posCode = "GK", group = "GK", shirtNumber = 1)
                2 -> p.copy(shirtNumber = 9)
                3 -> p.copy(shirtNumber = 9)
                4 -> p.copy(shirtNumber = 105)
                5 -> p.copy(age = 18, shirtNumber = 9)
                else -> p.copy(shirtNumber = idx + 1)
            }
        }

        val conflictsBefore = SquadAuditEngine.countShirtConflicts(dirtyPlayers)
        assertTrue("Expected shirt conflicts before repair, got $conflictsBefore", conflictsBefore >= 3)

        val (repaired, fixedCount) = SquadAuditEngine.ensureUniqueShirtNumbers(dirtyPlayers)
        assertTrue("Expected fixedCount >= 3, got $fixedCount", fixedCount >= 3)
        assertEquals(0, SquadAuditEngine.countShirtConflicts(repaired))
        assertEquals(repaired.size, repaired.map { it.shirtNumber }.toSet().size)
        assertTrue(repaired.all { it.shirtNumber in 1..99 })
        assertTrue("GK should receive preferred keeper number", repaired[0].shirtNumber in listOf(1, 16, 23, 30, 33, 40, 50))
    }

    @Test
    fun enforceOneClubPerPlayer_deduplicatesAcrossActiveWorldAndYouth() {
        val base = GameEngine.newGame(0, Random(202))
        val star = base.myTeam.players.first()
        val rivalTeam = base.teams[1]
        val loanedCopy = star.copy(id = "dup_loan_${star.id}", isLoanedIn = true, rating = star.rating)

        val worldWithDup = WorldClub(
            id = "w:test:alpha",
            name = "اختبار ألفا",
            leagueSlug = "test.1",
            leagueName = "دوري اختبار",
            country = "اختبار",
            reputation = 70,
            financialPower = 3,
            players = listOf(star.copy(id = "dup_world_${star.id}")),
        )
        val youthWithDup = YouthPlayer(
            player = star.copy(id = "dup_youth_${star.id}"),
            trainingProgress = 25,
        )

        val dirtyState = base.copy(
            teams = base.teams.mapIndexed { idx, t ->
                if (idx == 1) t.copy(players = t.players + loanedCopy) else t
            },
            worldClubs = listOf(worldWithDup),
            youthSquad = base.youthSquad + youthWithDup,
        )

        val violationsBefore = SquadAuditEngine.countGlobalOneClubViolations(dirtyState)
        assertTrue("Expected global one-club violations > 0, got $violationsBefore", violationsBefore >= 3)

        val (repaired, report) = SquadAuditEngine.repairAndAuditActiveLeague(dirtyState, dateChecked = "2026-12-29")
        assertEquals(0, SquadAuditEngine.countGlobalOneClubViolations(repaired))
        assertTrue("Expected duplicatesResolvedCount >= 3, got ${report.duplicatesResolvedCount}", report.duplicatesResolvedCount >= 3)
        assertEquals("2026-12-29", report.dateChecked)
        assertFalse("Bundled state without live sync should remain unverified", report.isLiveVerified)
        assertTrue(report.unverifiedItems.isNotEmpty())
        assertTrue("Youth duplicate must be removed", repaired.youthSquad.none { it.player.name == star.name && it.player.posCode == star.posCode })
        assertTrue("World duplicate must be removed", repaired.worldClubs.flatMap { it.players }.none { it.name == star.name && it.posCode == star.posCode })
        // Active league players should still be present with clean squad sizes and unique shirts
        assertEquals(0, repaired.teams.sumOf { SquadAuditEngine.countShirtConflicts(it.players) })
        assertNotNull(rivalTeam)
    }

    @Test
    fun compareAndApplyLeagueSync_addsMissingRemovesDepartedKeepsLoansAndUserVerified_andPersistsReport() {
        val base = GameEngine.newGame(0, Random(303))
        val myClub = base.myTeam
        val core = myClub.players.take(10)
        val departed = myClub.players[10]
        val loaned = myClub.players[11].copy(
            id = "loaned_keep_1",
            isLoanedIn = true,
            parentClubId = "w:ext:parent",
            parentClubName = "نادي مالك افتراضي",
        )
        val userVerified = myClub.players[12].copy(
            positionVerifiedByUser = true,
            positionReportNote = "تحقق يدوي في الاختبار",
        )

        val preparedState = base.copy(
            teams = base.teams.mapIndexed { idx, t ->
                if (idx == 0) t.copy(players = core + departed + loaned + userVerified) else t
            },
            inboundLoans = listOf(
                InboundLoanContract(
                    player = loaned,
                    parentClubId = "w:ext:parent",
                    parentClubName = "نادي مالك افتراضي",
                    matchesRemaining = 10,
                    totalMatches = 20,
                    wageSplitPct = 50,
                    buyOption = LoanBuyOption.OPTIONAL,
                    buyFee = 2,
                    minMinutesPct = 40,
                    allowRecall = false,
                )
            ),
        )

        val addedPlayer = Player(
            id = "sync_new_player_1",
            name = "لاعب اختبار مضاف",
            posCode = "CM",
            group = "MID",
            age = 22,
            rating = 72,
            shirtNumber = 88,
            nationality = "مصر",
            annualWage = 0.2f,
        )

        val fetchedByClub = mapOf(myClub.club to (core + addedPlayer))
        val (synced, report) = SquadAuditEngine.compareAndApplyLeagueSync(
            state = preparedState,
            leagueSlug = preparedState.leagueSlug.ifBlank { "egy.1" },
            fetchedByClubName = fetchedByClub,
            sourceLabel = "مصدر اختبار محلي",
            dateChecked = "2026-12-29",
        )

        val syncedMyPlayers = synced.myTeam.players
        assertTrue("Missing player must be added", syncedMyPlayers.any { it.name == addedPlayer.name })
        assertTrue("Departed player must be removed", syncedMyPlayers.none { it.name == departed.name })
        assertTrue("Active loaned-in player must be kept", syncedMyPlayers.any { it.id == loaned.id })
        assertTrue("User-verified player must be kept", syncedMyPlayers.any { it.id == userVerified.id })

        assertEquals(preparedState.teams.sumOf { it.players.size }, report.playersBefore)
        assertEquals(synced.teams.sumOf { it.players.size }, report.playersAfter)
        assertTrue(report.addedCount >= 1)
        assertTrue(report.removedCount >= 1)
        assertTrue(report.isLiveVerified)
        assertEquals("مصدر اختبار محلي", report.sourceLabel)
        assertEquals("2026-12-29", report.dateChecked)
        assertEquals(0, SquadAuditEngine.countShirtConflicts(syncedMyPlayers))

        // Verify persistence round-trip through SaveRepository
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(context)
        val rawJson = repo.exportStateJson(synced)
        val importedResult = repo.importSaveJson(rawJson, targetSlotIndex = 2)
        assertTrue("Import must succeed", importedResult.isSuccess)
        val loaded = importedResult.getOrThrow().second
        val loadedReport = loaded.squadAuditReports.firstOrNull { it.leagueSlug == report.leagueSlug }
        assertNotNull("Persisted audit report must be restored", loadedReport)
        assertEquals(report.playersBefore, loadedReport!!.playersBefore)
        assertEquals(report.playersAfter, loadedReport.playersAfter)
        assertEquals(report.addedCount, loadedReport.addedCount)
        assertEquals(report.removedCount, loadedReport.removedCount)
        assertEquals(report.sourceLabel, loadedReport.sourceLabel)
        assertEquals(report.dateChecked, loadedReport.dateChecked)
        assertTrue(loadedReport.isLiveVerified)
    }

    @Test
    fun processExpiredLoanReturns_returnsExpiredLoanSafelyWithoutDuplicates() {
        val base = GameEngine.newGame(0, Random(404))
        val parentClub = base.teams[1]
        val loanedPlayer = Player(
            id = "expired_loan_p1",
            name = "لاعب معار اختباري",
            posCode = "ST",
            group = "FWD",
            age = 21,
            rating = 71,
            shirtNumber = 77,
            nationality = "مصر",
            isLoanedIn = true,
            parentClubId = parentClub.id.toString(),
            parentClubName = parentClub.club,
        )

        val stateWithExpiredLoan = base.copy(
            teams = base.teams.mapIndexed { idx, t ->
                if (idx == 0) t.copy(players = t.players + loanedPlayer) else t
            },
            inboundLoans = listOf(
                InboundLoanContract(
                    player = loanedPlayer,
                    parentClubId = parentClub.id.toString(),
                    parentClubName = parentClub.club,
                    matchesRemaining = 0,
                    totalMatches = 15,
                    wageSplitPct = 50,
                    buyOption = LoanBuyOption.NONE,
                    buyFee = 0,
                    minMinutesPct = 30,
                    allowRecall = false,
                )
            ),
        )

        val (repaired, report) = SquadAuditEngine.repairAndAuditActiveLeague(stateWithExpiredLoan)
        assertEquals(1, report.loansReturnedCount)
        assertTrue("Expired loan contract must be cleared", repaired.inboundLoans.isEmpty())
        assertTrue("Loaned player must leave borrower club", repaired.myTeam.players.none { it.id == loanedPlayer.id })
        assertTrue("Loaned player must return to parent club", repaired.teams[1].players.any { it.id == loanedPlayer.id && !it.isLoanedIn })
        assertEquals("Zero global duplicates allowed after return", 0, SquadAuditEngine.countGlobalOneClubViolations(repaired))
    }
}
