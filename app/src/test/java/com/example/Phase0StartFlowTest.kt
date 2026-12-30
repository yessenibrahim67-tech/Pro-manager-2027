package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.CompetitionsEngine
import com.example.data.engine.ConfederationGuard
import com.example.data.engine.ContinentalFormatEngine
import com.example.data.engine.DataQualityEngine
import com.example.data.engine.GameEngine
import com.example.data.engine.PlayableWorldRegistry
import com.example.data.model.CareerSlotMeta
import com.example.data.model.CoachingLicence
import com.example.data.model.Confederation
import com.example.data.model.ContinentalLeagueRow
import com.example.data.model.ManagerProfile
import com.example.data.model.ManagerStyle
import com.example.data.model.NewGameWizardState
import com.example.data.storage.ManagerProfileRepository
import com.example.data.storage.SaveRepository
import com.example.ui.screens.start.StartFlowScreen
import com.example.ui.theme.ProManagerTheme
import com.example.ui.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h360dp-land-hdpi")
class Phase0StartFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun playableWorldRegistryHasLinkedDivisionsAndUniqueConfederations() {
        val countries = PlayableWorldRegistry.playableCountries()
        assertTrue("Expected at least 10 playable countries", countries.size >= 10)
        assertEquals(7, PlayableWorldRegistry.MAX_SELECTED_COUNTRIES)
        assertEquals(1, PlayableWorldRegistry.MIN_SELECTED_COUNTRIES)

        // England must have 4 linked tiers (Premier League, Championship, League One, League Two)
        val england = PlayableWorldRegistry.countryByCode("eng")
        assertNotNull(england)
        assertEquals(Confederation.UEFA, england!!.confederation)
        assertEquals(listOf("eng.1", "eng.2", "eng.3", "eng.4"), england.divisions.map { it.slug })

        // Every country maps strictly to a single valid confederation and matches ConfederationGuard
        countries.forEach { country ->
            assertTrue("Country ${country.code} must have at least 1 division", country.divisions.isNotEmpty())
            assertEquals(
                "Confederation mismatch for ${country.code}",
                country.confederation,
                ConfederationGuard.confederationForCountryCode(country.code),
            )
            country.divisions.forEach { div ->
                assertTrue("Division ${div.slug} must have clubs", div.clubs.isNotEmpty())
            }
        }
    }

    @Test
    fun continentalCupsAreConfederationPureAcrossAllRegions() {
        val slugsToVerify = listOf(
            "eng.1" to Confederation.UEFA,
            "esp.1" to Confederation.UEFA,
            "egy.1" to Confederation.CAF,
            "mar.1" to Confederation.CAF,
            "ksa.1" to Confederation.AFC,
            "mex.1" to Confederation.CONCACAF,
        )

        slugsToVerify.forEach { (slug, expected) ->
            val base = GameEngine.newGame(0, Random(77)).copy(leagueSlug = slug, competitions = null)
            val withComps = CompetitionsEngine.ensureInitial(base, Random(77))
            val cont = withComps.competitions!!.continental
            val report = ConfederationGuard.verifyContinentalState(cont)
            assertEquals("Wrong confederation for $slug", expected, report.expectedConfederation)
            assertTrue(
                "Expected 0 violations for $slug (${cont.tournamentName}), got: ${report.violations}",
                report.isValid,
            )
            val audit = DataQualityEngine.buildAuditSummary(withComps)
            assertTrue("Audit note should mention confederation check", audit.summaryNote.contains("الاتحاد القاري"))
        }
    }

    @Test
    fun confederationGuardDetectsAfricanClubInjectedIntoUefaChampionsLeague() {
        val uefaState = GameEngine.newGame(0, Random(11)).copy(leagueSlug = "eng.1", competitions = null)
        val built = ContinentalFormatEngine.buildContinentalState(uefaState, qualificationTier = 1, random = Random(11))
        val poisonedRow = ContinentalLeagueRow(
            clubName = "الأهلي",
            countryCode = "EGY",
            pot = 1,
        )
        val poisoned = built.copy(leaguePhaseTable = listOf(poisonedRow) + built.leaguePhaseTable.drop(1))
        val report = ConfederationGuard.verifyContinentalState(poisoned)
        assertFalse("Injected African club in UEFA CL must be flagged!", report.isValid)
        assertEquals(1, report.violations.size)
        assertTrue(report.violations.first().contains("EGY"))
    }

    @Test
    fun managerProfileRepositoryCrudPersistsSeparatelyFromSaves() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        File(ctx.filesDir, "manager_profiles.json").delete()
        val repo = ManagerProfileRepository(ctx)
        assertTrue(repo.listProfiles().isEmpty())

        val p1 = ManagerProfile(
            id = "mgr_1",
            name = "كريم حسن",
            nationality = "مصر",
            age = 38,
            avatarIndex = 2,
            licence = CoachingLicence.PRO,
            style = ManagerStyle.POSSESSION,
        )
        val p2 = ManagerProfile(
            id = "mgr_2",
            name = "طارق علي",
            nationality = "السعودية",
            age = 42,
            avatarIndex = 4,
            licence = CoachingLicence.CONTINENTAL_A,
            style = ManagerStyle.ATTACKING,
        )
        repo.saveProfile(p1)
        repo.saveProfile(p2)
        val list = repo.listProfiles()
        assertEquals(2, list.size)
        assertTrue(list.any { it.name == "كريم حسن" && it.licence == CoachingLicence.PRO })
        assertTrue(list.any { it.name == "طارق علي" && it.style == ManagerStyle.ATTACKING })

        repo.deleteProfile("mgr_1")
        val afterDelete = repo.listProfiles()
        assertEquals(1, afterDelete.size)
        assertEquals("mgr_2", afterDelete.first().id)
    }

    @Test
    fun wizardLimitsCountriesToSevenAndPreservesChoicesOnBack() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        File(app.filesDir, "manager_profiles.json").delete()
        val vm = GameViewModel(app)

        vm.openNewGameWizard()
        // Wait deterministically for IO coroutine + Main looper delivery
        val deadline = System.currentTimeMillis() + 3000L
        while (vm.uiState.value.wizard.step != 1 && System.currentTimeMillis() < deadline) {
            Thread.sleep(25)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
        assertEquals("Wizard should enter step 1 after openNewGameWizard()", 1, vm.uiState.value.wizard.step)

        val allCodes = PlayableWorldRegistry.playableCountries().map { it.code }
        assertTrue(allCodes.size >= 8)

        // Start has 1 country ("egy"); add 6 more to reach 7
        val extras = allCodes.filter { it != "egy" }
        extras.take(6).forEach { vm.toggleWizardCountry(it) }
        assertEquals(7, vm.uiState.value.wizard.selectedCountryCodes.size)

        // Attempting to select the 8th country must be blocked with a warning
        val eighth = extras[6]
        vm.toggleWizardCountry(eighth)
        assertEquals(7, vm.uiState.value.wizard.selectedCountryCodes.size)
        assertFalse(eighth in vm.uiState.value.wizard.selectedCountryCodes)
        assertNotNull(vm.uiState.value.wizard.warningMessage)

        // Move to Step 2, pick eng / eng.2 / club, move to Step 3, then back to 2 and 1 preserving everything
        if ("eng" !in vm.uiState.value.wizard.selectedCountryCodes) {
            val dropCode = vm.uiState.value.wizard.selectedCountryCodes.first { it != "egy" }
            vm.toggleWizardCountry(dropCode)
            vm.toggleWizardCountry("eng")
        }
        vm.wizardNext()
        assertEquals(2, vm.uiState.value.wizard.step)
        vm.selectWizardActiveCountry("eng")
        vm.selectWizardDivision("eng.2")
        val targetClub = PlayableWorldRegistry.divisionBySlug("eng.2")!!.clubs.first().name
        vm.selectWizardClub(targetClub)

        val chosenCountries = vm.uiState.value.wizard.selectedCountryCodes
        vm.wizardNext()
        assertEquals(3, vm.uiState.value.wizard.step)
        assertTrue("No saved profiles -> must open creation form", vm.uiState.value.wizard.showCreateManagerForm)
        vm.updateDraftManager(name = "أحمد حسام", nat = "مصر", age = 37)

        // Go back to Step 2 then Step 1 — all selections MUST remain preserved
        vm.wizardBack()
        assertEquals(2, vm.uiState.value.wizard.step)
        assertEquals("eng", vm.uiState.value.wizard.activeCountryCode)
        assertEquals("eng.2", vm.uiState.value.wizard.activeDivisionSlug)
        assertEquals(targetClub, vm.uiState.value.wizard.selectedClubName)
        assertEquals("أحمد حسام", vm.uiState.value.wizard.draftManagerName)

        vm.wizardBack()
        assertEquals(1, vm.uiState.value.wizard.step)
        assertEquals(chosenCountries, vm.uiState.value.wizard.selectedCountryCodes)
        assertEquals(targetClub, vm.uiState.value.wizard.selectedClubName)
    }

    @Test
    fun legacySlotsIndexMissingPhase0FieldsLoadsCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(ctx)
        val initial = GameEngine.newGame(0, Random(99))
        repo.saveToSlot(initial, 0)

        // Strip Phase 0 optional fields from save_slots_index.json to simulate a legacy save
        val idxFile = File(ctx.filesDir, "save_slots_index.json")
        if (idxFile.exists()) {
            val arr = org.json.JSONArray(idxFile.readText(Charsets.UTF_8))
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                obj.remove("mn")
                obj.remove("lp")
                obj.remove("dl")
                obj.remove("acc")
            }
            idxFile.writeText(arr.toString(), Charsets.UTF_8)
        }

        val slots = repo.listSlots()
        assertTrue(slots.isNotEmpty())
        assertEquals(initial.myTeam.club, slots.first().clubName)
    }

    @Test
    fun startFlowScreenRendersMenuAndAllFourWizardStepsOnLandscapePhone() {
        val stepState = androidx.compose.runtime.mutableStateOf(NewGameWizardState(step = 0))
        val metaState = androidx.compose.runtime.mutableStateOf<CareerSlotMeta?>(null)
        val profiles = listOf(
            ManagerProfile("m1", "محمد علي", "مصر", 39, 1, CoachingLicence.PRO, ManagerStyle.ATTACKING),
        )
        val sampleMeta = CareerSlotMeta(
            slotIndex = 0,
            clubName = "الأهلي",
            leagueName = "مصر • الدوري الممتاز",
            colorHex = 0xFFC62828,
            season = 1,
            round = 8,
            totalRounds = 34,
            money = 45,
            trust = 78,
            trophiesCount = 1,
            lastSavedAt = 1000L,
            managerName = "محمد علي",
            leaguePosition = 2,
            dateLabel = "15 أكتوبر 2026",
        )

        composeRule.setContent {
            ProManagerTheme {
                StartFlowScreen(
                    wizard = stepState.value,
                    lastCareerMeta = metaState.value,
                    slotsCount = if (metaState.value != null) 1 else 0,
                    managerProfiles = profiles,
                    onContinueLastCareer = {},
                    onOpenLoadGame = {},
                    onOpenNewGameWizard = {},
                    onOpenLiveApiPicker = {},
                    onWizardBack = {},
                    onWizardNext = {},
                    onToggleCountry = {},
                    onCountrySearchChange = {},
                    onContinentFilterChange = {},
                    onSelectActiveCountry = {},
                    onSelectDivision = {},
                    onSelectClub = {},
                    onSelectManager = {},
                    onToggleCreateManagerForm = {},
                    onDraftManagerChange = { _, _, _, _, _, _ -> },
                    onSaveDraftManager = {},
                    onDeleteManagerProfile = {},
                    onStartCareerFromWizard = {},
                )
            }
        }

        // Empty Main Menu
        composeRule.onNodeWithTag("main_menu_new_game_btn").assertExists()
        composeRule.onNodeWithTag("main_menu_load_game_btn").assertExists()
        composeRule.onNodeWithTag("main_menu_continue_card").assertExists()

        // Populated Main Menu with Continue card
        composeRule.runOnIdle { metaState.value = sampleMeta }
        composeRule.onNodeWithTag("main_menu_continue_btn").assertExists()

        // Step 1: Countries
        composeRule.runOnIdle { stepState.value = NewGameWizardState(step = 1, selectedCountryCodes = listOf("egy", "eng")) }
        composeRule.waitForIdle()

        // Step 2: Divisions & Clubs
        composeRule.runOnIdle {
            stepState.value = NewGameWizardState(
                step = 2,
                selectedCountryCodes = listOf("egy", "eng"),
                activeCountryCode = "eng",
                activeDivisionSlug = "eng.1",
                selectedClubName = "ليفربول",
            )
        }
        composeRule.waitForIdle()

        // Step 3: Manager Selection
        composeRule.runOnIdle {
            stepState.value = NewGameWizardState(
                step = 3,
                selectedCountryCodes = listOf("egy", "eng"),
                activeCountryCode = "eng",
                activeDivisionSlug = "eng.1",
                selectedClubName = "ليفربول",
                selectedManagerId = "m1",
            )
        }
        composeRule.waitForIdle()

        // Step 4: Summary
        composeRule.runOnIdle {
            stepState.value = NewGameWizardState(
                step = 4,
                selectedCountryCodes = listOf("egy", "eng"),
                activeCountryCode = "eng",
                activeDivisionSlug = "eng.1",
                selectedClubName = "ليفربول",
                selectedManagerId = "m1",
            )
        }
        composeRule.waitForIdle()
    }
}
