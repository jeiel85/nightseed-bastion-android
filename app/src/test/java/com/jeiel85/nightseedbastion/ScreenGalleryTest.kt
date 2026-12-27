package com.jeiel85.nightseedbastion

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.jeiel85.nightseedbastion.shop.DailyCount
import com.jeiel85.nightseedbastion.shop.Extras
import com.jeiel85.nightseedbastion.shop.LocalStore
import com.jeiel85.nightseedbastion.shop.Offer
import com.jeiel85.nightseedbastion.shop.Shop
import com.jeiel85.nightseedbastion.shop.Store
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

private class FakeShop(override val offer: Offer) : Shop {
    override fun buy(activity: Activity) = Unit
    override fun ask() = Unit
}

/** The test, not an ad, decides when an extra was earned. */
private class FakeExtras(override val free: Boolean = false) : Extras {
    override val ready = true
    override val left = 7
    override val consentCanChange = true
    var give: (() -> Unit)? = null
    override fun earn(give: () -> Unit) { this.give = give }
    override fun changeConsent() = Unit
}

/**
 * Opens every screen on a real saved run and renders it. The pictures go to
 * app/build/outputs/roborazzi and are uploaded by CI for a look at the layout.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-w411dp-h732dp-normal-notlong-notround-any-420dpi-keyshidden-nonav", sdk = [36])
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

    private fun until(vm: GameViewModel, screen: GameScreen) {
        val deadline = System.currentTimeMillis() + 5000
        while (vm.currentScreen.value != screen && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        assertEquals(screen, vm.currentScreen.value)
    }

    private fun settle() = repeat(20) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10) }

    private fun lose(vm: GameViewModel) {
        vm.triggerBeginDusk()
        settle()
        vm.setGameplayPaused(true)
        vm.launchNightBattle()
        repeat(200) {
            if (vm.currentScreen.value == GameScreen.NIGHT_BATTLE && vm.coreHp.value > 0) {
                vm.stepBattleForTest(List(6) { EnemyInstance("c$it", EnemyType.GRAVE_BRUTE, PlayLane.CENTER, 99.9f) })
            }
        }
        until(vm, GameScreen.LOSS_SCREEN)
    }

    @Test
    fun lostNightCanBeFoughtAgainOnce() {
        val vm = viewModelOnDay()
        val before = vm.accountState.value
        lose(vm)
        assertTrue(vm.canRetryNight.value)
        val paid = vm.accountState.value.seedAsh
        assertTrue(paid > before.seedAsh)

        val extras = FakeExtras()
        show { CompositionLocalProvider(LocalStore provides Store(FakeShop(Offer.Open("₩3,900")), extras)) { LossScreen(vm) } }
        shoot("12_loss_extras")
        tap("extra_retry")
        assertEquals("nothing is given before the ad was watched", GameScreen.LOSS_SCREEN, vm.currentScreen.value)
        extras.give!!()
        until(vm, GameScreen.DAY_BUILD)
        assertEquals(5, vm.currentNight.value)
        assertEquals(6, vm.placedBuildings.value.size)
        assertEquals("the loss is undone, with what it paid", before, vm.accountState.value)

        lose(vm)
        assertFalse(vm.canRetryNight.value)
        vm.exitToMainMenu()
    }

    @Test
    fun seedAshIsDoubledOnce() {
        val vm = viewModelOnDay()
        val before = vm.accountState.value.seedAsh
        lose(vm)
        val paid = vm.accountState.value.seedAsh - before
        vm.doubleSeedAsh()
        vm.doubleSeedAsh()
        vm.retryNight()
        settle()
        assertEquals(before + paid * 2, vm.accountState.value.seedAsh)
        assertEquals(GameScreen.LOSS_SCREEN, vm.currentScreen.value)
        vm.exitToMainMenu()
    }

    @Test
    fun dawnRewardsAreDrawnAgainOnce() {
        val vm = viewModelOnDay()
        vm.triggerBeginDusk()
        vm.setGameplayPaused(true)
        vm.launchNightBattle()
        vm.stepBattleForTest(emptyList(), waveFullySpawned = true)
        until(vm, GameScreen.DAWN_REWARDS)
        val first = vm.dawnRewardOptions.value.map { it.id }.toSet()
        show { CompositionLocalProvider(LocalStore provides Store(FakeShop(Offer.Owned), FakeExtras(free = true))) { DawnRewardScreen(vm) } }
        shoot("13_dawn_extra")
        vm.rerollDawnRewards()
        val second = vm.dawnRewardOptions.value.map { it.id }.toSet()
        assertEquals(3, second.size)
        assertEquals("the one not seen yet is on offer", 1, (second - first).size)
        vm.rerollDawnRewards()
        assertEquals(second, vm.dawnRewardOptions.value.map { it.id }.toSet())

        // A process death does not give the draw back.
        settle()
        val again = GameViewModel(app())
        until(again, GameScreen.DAWN_REWARDS)
        assertFalse(again.canRerollDawn.value)
        assertEquals(second, again.dawnRewardOptions.value.map { it.id }.toSet())
    }

    private fun settings(name: String, offer: Offer) {
        val vm = viewModelOnDay()
        show { CompositionLocalProvider(LocalStore provides Store(FakeShop(offer), FakeExtras(free = offer == Offer.Owned))) { MainMenuScreen(vm) } }
        tap("settings_btn")
        rule.onNodeWithTag("store").captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test fun settingsStore() = settings("14_store_open", Offer.Open("₩3,900"))
    @Test @Config(qualifiers = "en-w914dp-h411dp-land")
    fun settingsStoreOwnedEnglish() = settings("14_store_owned_land_en", Offer.Owned)

    @Test
    fun extrasAreCountedByDay() {
        val kept = app().getSharedPreferences("count", Context.MODE_PRIVATE)
        var day = 100L
        val count = DailyCount(kept) { day }
        repeat(DailyCount.PER_DAY) { count.take() }
        assertEquals(0, count.left)
        assertEquals(0, DailyCount(kept) { day }.left)
        day++
        count.refresh()
        assertEquals(DailyCount.PER_DAY, count.left)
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
