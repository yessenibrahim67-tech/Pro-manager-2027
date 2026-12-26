package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.GameEngine
import com.example.data.storage.SaveRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StartupSmokeRobolectricTest {

    @Test
    fun mainActivityStartsWithoutCrash() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(controller.get())
        controller.pause().stop().destroy()
    }

    @Test
    fun saveAndReloadRoundTripIncludesAllNewSystems() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(context)
        val initial = GameEngine.newGame(0, Random(123))
        repo.saveToSlot(initial, 0)
        val reloaded = repo.loadSlot(0)
        assertNotNull("Expected reloaded GameState to be non-null", reloaded)
        assertNotNull("livingWorld should survive round-trip", reloaded!!.livingWorld)
        assertNotNull("dressingRoom should survive round-trip", reloaded.dressingRoom)
        assertNotNull("medicalCentre should survive round-trip", reloaded.medicalCentre)
        assertEquals(initial.livingWorld!!.managers.size, reloaded.livingWorld!!.managers.size)
        assertEquals(initial.dressingRoom!!.leaders.size, reloaded.dressingRoom!!.leaders.size)
        assertEquals(initial.medicalCentre!!.healthProfiles.size, reloaded.medicalCentre!!.healthProfiles.size)
    }

    @Test
    fun mainActivityStartsWithExistingSave() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SaveRepository(context)
        val initial = GameEngine.newGame(0, Random(456))
        repo.saveToSlot(initial, 0)

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(controller.get())
        controller.pause().stop().destroy()
    }
}
