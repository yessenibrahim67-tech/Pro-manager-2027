package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.DressingRoomEngine
import com.example.data.engine.GameEngine
import com.example.data.engine.LivingWorldEngine
import com.example.data.engine.MedicalCentreEngine
import com.example.data.storage.SaveRepository
import com.example.ui.screens.ClubHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.ProManagerTheme
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h720dp-land-hdpi")
class PreviewCrashDiagnosticTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun clubHubAllTabsRenderWithoutCrash() {
        val game = GameEngine.newGame(0, Random(77))
        var tab by mutableIntStateOf(0)
        composeRule.setContent {
            ProManagerTheme {
                ClubHubScreen(
                    game = game,
                    subTab = tab,
                    onSelectSubTab = { tab = it },
                    onUpgradeStadium = {},
                    onUpgradeTraining = {},
                    onUpgradeMedical = {},
                    onSetTicketLevel = {},
                    onUpgradeStaff = {},
                    onClaimObjective = {},
                    onRefreshJobOffers = {},
                    onAcceptJobOffer = {},
                )
            }
        }
        for (next in 0..6) {
            composeRule.runOnIdle { tab = next }
            composeRule.waitForIdle()
        }
    }

    @Test
    fun homeScreenRendersWithoutCrash() {
        val game = GameEngine.newGame(0, Random(88))
        composeRule.setContent {
            ProManagerTheme {
                HomeScreen(
                    game = game,
                    onContinue = {},
                    onPlayMatch = {},
                    onOpenInbox = {},
                    onOpenSquad = {},
                    onOpenStandings = {},
                    onNextSeason = {},
                    onNewCareer = {},
                    slotsCount = 1,
                    onOpenLoadSlots = {},
                    onOpenClubHub = {},
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun legacySaveMissingNewObjectsMigratesCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(context)
        val fresh = GameEngine.newGame(0, Random(99))
        repo.saveToSlot(fresh, 0)
        val file = context.getFileStreamPath("save_slot_0.json")
        val json = org.json.JSONObject(file.readText(Charsets.UTF_8))
        json.remove("living_world")
        json.remove("dressing_room")
        json.remove("medical_centre")
        file.writeText(json.toString(), Charsets.UTF_8)

        val loaded = repo.loadSlot(0)
        assertNotNull("Legacy save should still decode!", loaded)
        val migrated = MedicalCentreEngine.ensureInitial(
            DressingRoomEngine.ensureInitial(
                LivingWorldEngine.ensureInitial(loaded!!)
            )
        )
        assertNotNull(migrated.livingWorld)
        assertNotNull(migrated.dressingRoom)
        assertNotNull(migrated.medicalCentre)
    }
}
