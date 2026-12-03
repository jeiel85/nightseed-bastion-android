package com.jeiel85.nightseedbastion

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.jeiel85.nightseedbastion.data.ActiveRunEntity
import com.jeiel85.nightseedbastion.data.GameDatabase
import com.jeiel85.nightseedbastion.game.GameScreen
import com.jeiel85.nightseedbastion.game.GameViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameViewModelRegressionTest {

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    // GameDatabase is a process-wide singleton; drop it so each test opens a fresh
    // database bound to this test's Application instead of a previous test's.
    @Before
    fun resetDatabaseSingleton() {
        val field = GameDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        (field.get(null) as GameDatabase?)?.close()
        field.set(null, null)
        app().deleteDatabase("nightseed_bastion_db")
    }

    private fun pumpUntil(timeoutMs: Long = 3000, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    private fun seedRun(night: Int, placedBuildingsJson: String) = runBlocking {
        GameDatabase.getDatabase(app()).gameDao().insertActiveRun(
            ActiveRunEntity(
                id = 1,
                isRunActive = true,
                currentNight = night,
                coreMhp = 100,
                coreHp = 100,
                moonshards = 60,
                ember = 20,
                hope = 50,
                heroAtkBonus = 1f,
                towerRangeBonus = 0f,
                placedBuildingsJson = placedBuildingsJson,
                activeBargainsJson = "[]",
                runLogJson = "[]"
            )
        )
    }

    @Test
    fun `resume keeps valid buildings when saved entries are malformed or null`() {
        seedRun(
            night = 3,
            placedBuildingsJson = """
                {
                  "LEFT_OUTER": {"id":"b1","typeId":"watchtower","level":2,"maxHp":150,"currentHp":80},
                  "BOGUS": {"id":"b2","typeId":"moonwell","level":1,"maxHp":80,"currentHp":80},
                  "CENTER_MID": null,
                  "RIGHT_INNER": {"id":"b3","typeId":"bell_shrine","level":1,"maxHp":70,"currentHp":70}
                }
            """.trimIndent()
        )

        val vm = GameViewModel(app())
        pumpUntil { vm.currentScreen.value == GameScreen.DAY_BUILD }

        assertEquals(GameScreen.DAY_BUILD, vm.currentScreen.value)
        assertEquals(setOf("LEFT_OUTER", "RIGHT_INNER"), vm.placedBuildings.value.keys)
    }

    @Test
    fun `night battle does not advance while gameplay is paused`() {
        seedRun(night = 1, placedBuildingsJson = "{}")
        val vm = GameViewModel(app())
        pumpUntil { vm.currentScreen.value == GameScreen.DAY_BUILD }

        vm.triggerBeginDusk()
        vm.launchNightBattle()
        assertEquals(GameScreen.NIGHT_BATTLE, vm.currentScreen.value)

        // Backgrounded: well past the first spawn delay (~3.2s on night 1), nothing may happen.
        vm.setGameplayPaused(true)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))
        assertEquals(0f, vm.waveSpawnProgressPercent.value)
        assertTrue(vm.battleEnemies.value.isEmpty())
        assertEquals(GameScreen.NIGHT_BATTLE, vm.currentScreen.value)

        // Back in the foreground the same night continues.
        vm.setGameplayPaused(false)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))
        assertTrue(vm.waveSpawnProgressPercent.value > 0f)

        vm.exitToMainMenu()
    }
}
