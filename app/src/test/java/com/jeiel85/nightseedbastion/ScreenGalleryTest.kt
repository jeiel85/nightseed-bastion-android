package com.jeiel85.nightseedbastion

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.jeiel85.nightseedbastion.data.ActiveRunEntity
import com.jeiel85.nightseedbastion.data.EnemyInstance
import com.jeiel85.nightseedbastion.data.EnemyType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.GameDatabase
import com.jeiel85.nightseedbastion.game.GameScreen
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.ui.screens.DawnRewardScreen
import com.jeiel85.nightseedbastion.ui.screens.DayBuildScreen
import com.jeiel85.nightseedbastion.ui.screens.DuskScreen
import com.jeiel85.nightseedbastion.ui.screens.LossScreen
import com.jeiel85.nightseedbastion.ui.screens.MainMenuScreen
import com.jeiel85.nightseedbastion.ui.screens.NightBattleScreen
import com.jeiel85.nightseedbastion.ui.screens.VictoryScreen
import com.jeiel85.nightseedbastion.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

/**
 * Opens every screen on a real saved run and renders it. The pictures go to
 * app/build/outputs/roborazzi and are uploaded by CI for a look at the layout.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ko-w411dp-h914dp-normal-long-notround-any-420dpi-keyshidden-nonav", sdk = [36])
class ScreenGalleryTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    @Before
    fun seedRun() {
        val field = GameDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        (field.get(null) as GameDatabase?)?.close()
        field.set(null, null)
        app().deleteDatabase("nightseed_bastion_db")
        runBlocking {
            GameDatabase.getDatabase(app()).gameDao().insertActiveRun(
                ActiveRunEntity(
                    id = 1, isRunActive = true, currentNight = 5, coreMhp = 100, coreHp = 82,
                    moonshards = 95, ember = 60, hope = 55, heroAtkBonus = 1f, towerRangeBonus = 0f,
                    placedBuildingsJson = """
                        {
                          "LEFT_OUTER": {"id":"b1","typeId":"thorn_wall","level":2,"maxHp":220,"currentHp":160},
                          "LEFT_INNER": {"id":"b2","typeId":"watchtower","level":2,"maxHp":150,"currentHp":150},
                          "CENTER_OUTER": {"id":"b3","typeId":"grave_snare","level":1,"maxHp":60,"currentHp":60},
                          "CENTER_MID": {"id":"b4","typeId":"ember_brazier","level":1,"maxHp":100,"currentHp":100},
                          "RIGHT_MID": {"id":"b5","typeId":"bell_shrine","level":1,"maxHp":70,"currentHp":70},
                          "RIGHT_INNER": {"id":"b6","typeId":"moonwell","level":3,"maxHp":80,"currentHp":80}
                        }
                    """.trimIndent(),
                    activeBargainsJson = "[]", runLogJson = "[]",
                )
            )
        }
    }

    private fun viewModelOnDay(): GameViewModel {
        val vm = GameViewModel(app())
        val deadline = System.currentTimeMillis() + 5000
        while (vm.currentScreen.value != GameScreen.DAY_BUILD && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        assertEquals(GameScreen.DAY_BUILD, vm.currentScreen.value)
        return vm
    }

    private fun show(content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { MyApplicationTheme { content() } }
        rule.mainClock.advanceTimeBy(500)
    }

    private fun shoot(name: String) {
        rule.mainClock.advanceTimeBy(200)
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun tap(tag: String) {
        rule.onNodeWithTag(tag).performClick()
        rule.mainClock.advanceTimeBy(400)
    }

    private fun menu(suffix: String) {
        val vm = viewModelOnDay()
        vm.exitToMainMenu()
        show { MainMenuScreen(vm) }
        shoot("01_menu$suffix")
    }

    @Test fun menu() = menu("")

    @Test
    fun forge() {
        val vm = viewModelOnDay()
        show { MainMenuScreen(vm) }
        tap("forge_btn")
        shoot("02_forge")
    }

    @Test
    fun codex() {
        val vm = viewModelOnDay()
        show { MainMenuScreen(vm) }
        tap("codex_btn")
        shoot("03_codex")
    }

    private fun day(suffix: String) {
        val vm = viewModelOnDay()
        show { DayBuildScreen(vm) }
        shoot("04_day$suffix")
        tap("slot_RIGHT_OUTER")
        shoot("05_day_build$suffix")
    }

    @Test fun day() = day("")

    @Test
    fun dayManage() {
        val vm = viewModelOnDay()
        show { DayBuildScreen(vm) }
        tap("slot_LEFT_INNER")
        shoot("06_day_manage")
    }

    @Test
    fun dusk() {
        val vm = viewModelOnDay()
        vm.triggerBeginDusk()
        show { DuskScreen(vm) }
        shoot("07_dusk")
    }

    private fun battle(suffix: String) {
        val vm = viewModelOnDay()
        vm.triggerBeginDusk()
        vm.launchNightBattle()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(11))
        show { NightBattleScreen(vm) }
        // Three quick cuts across the roads: combo, sparks and the blade trail are on screen.
        vm.slashTo(530f, 330f)
        vm.slashTo(170f, 300f)
        vm.slashTo(530f, 420f)
        rule.mainClock.advanceTimeBy(64)
        shoot("08_battle$suffix")
        vm.exitToMainMenu()
    }

    @Test fun battle() = battle("")

    @Test
    fun blessing() {
        val vm = viewModelOnDay()
        vm.triggerBeginDusk()
        vm.setGameplayPaused(true)
        vm.launchNightBattle()
        val fallen = List(6) { EnemyInstance("f$it", EnemyType.HUSKLING, PlayLane.CENTER, 40f, currentHp = 0) }
        vm.stepBattleForTest(fallen + List(3) { EnemyInstance("l$it", EnemyType.GRAVE_BRUTE, PlayLane.LEFT, 20f + it * 9f) })
        vm.stepBattleForTest(List(8) { EnemyInstance("g$it", EnemyType.LANTERN_EATER, PlayLane.CENTER, 40f, currentHp = 0) })
        assertEquals(3, vm.blessingOptions.value.size)
        show { NightBattleScreen(vm) }
        shoot("08_blessing")
        tap("blessing_0")
        assertEquals(0, vm.blessingOptions.value.size)
        assertEquals(1, vm.heldBlessings.value.size)
        vm.exitToMainMenu()
    }

    @Test
    fun dawn() {
        val vm = viewModelOnDay()
        vm.triggerBeginDusk()
        vm.setGameplayPaused(true)
        vm.launchNightBattle()
        vm.stepBattleForTest(emptyList(), waveFullySpawned = true)
        val deadline = System.currentTimeMillis() + 5000
        while (vm.currentScreen.value != GameScreen.DAWN_REWARDS && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        show { DawnRewardScreen(vm) }
        shoot("09_dawn")
    }

    @Test
    fun victory() {
        val vm = viewModelOnDay()
        show { VictoryScreen(vm) }
        shoot("10_victory")
    }

    @Test
    fun loss() {
        val vm = viewModelOnDay()
        show { LossScreen(vm) }
        shoot("11_loss")
    }

    @Test @Config(qualifiers = "en-w914dp-h411dp-land")
    fun menuLandscapeEnglish() = menu("_land_en")

    @Test @Config(qualifiers = "en-w914dp-h411dp-land")
    fun dayLandscapeEnglish() = day("_land_en")

    @Test @Config(qualifiers = "en-w914dp-h411dp-land")
    fun battleLandscapeEnglish() = battle("_land_en")

    @Test @Config(qualifiers = "en-w360dp-h640dp-xhdpi")
    fun daySmallEnglish() = day("_small_en")
}
