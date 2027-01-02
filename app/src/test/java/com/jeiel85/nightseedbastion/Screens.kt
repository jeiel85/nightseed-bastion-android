package com.jeiel85.nightseedbastion

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.github.takahirom.roborazzi.captureRoboImage
import com.jeiel85.nightseedbastion.Phone.reach
import com.jeiel85.nightseedbastion.data.AccountStateEntity
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.game.Run
import com.jeiel85.nightseedbastion.game.Saves
import com.jeiel85.nightseedbastion.game.Screen
import com.jeiel85.nightseedbastion.shop.Extras
import com.jeiel85.nightseedbastion.shop.LocalStore
import com.jeiel85.nightseedbastion.shop.Offer
import com.jeiel85.nightseedbastion.shop.Shop
import com.jeiel85.nightseedbastion.shop.Store
import com.jeiel85.nightseedbastion.ui.GameRoot
import com.jeiel85.nightseedbastion.ui.theme.BastionTheme
import com.jeiel85.nightseedbastion.view.DarkWorld
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import java.io.File

class FakeShop(override val offer: Offer) : Shop { override fun buy(activity: Activity) = Unit; override fun ask() = Unit }

/** The test, not an ad, decides when an extra was earned. */
class FakeExtras(override val free: Boolean = false) : Extras {
    override val ready = true; override val left = 7; override val consentCanChange = true; var give: (() -> Unit)? = null
    override fun earn(give: () -> Unit) { this.give = give }
    override fun changeConsent() = Unit
}

/** The app opened as the activity opens it, over the real night, only without a graphics chip ([DarkWorld]). */
abstract class Screens {
    @get:Rule(order = 1) val rule = createAndroidComposeRule<ComponentActivity>()
    protected lateinit var vm: GameViewModel; protected lateinit var world: DarkWorld

    @Before fun fresh() { Phone.forget(); Phone.put(AccountStateEntity(seedAsh = 64, accountExp = 340, totalRunsCleared = 2, totalLosses = 3, unlockedUpgradesJson = """["core_mhp"]""")) }

    protected fun store(run: Run) = Phone.put(Saves.write(run))
    protected fun tick(ms: Long) { rule.mainClock.advanceTimeBy(ms); Phone.idle() }
    /** Opens the game as the activity does. [take] says which picture of the wall lies behind. */
    protected fun open(take: String, store: Store? = null, before: (GameViewModel) -> Unit = {}) {
        val m = rule.activity.resources.displayMetrics; rule.mainClock.autoAdvance = false; vm = Phone.open(); before(vm)
        world = DarkWorld(picture(take)); world.size(m.widthPixels, m.heightPixels)
        rule.setContent { BastionTheme { CompositionLocalProvider(LocalStore provides store) { GameRoot(vm, world) } } }; repeat(8) { tick(150) }
    }
    /** What tools/desk drew for that moment, in the shape nearest to this window. */
    protected fun picture(take: String): File? {
        val m = rule.activity.resources.displayMetrics; val shape = m.widthPixels / m.heightPixels.toFloat()
        return File("../build/desk/takes").listFiles { f -> f.name.startsWith("$take-") }?.minByOrNull { f -> f.nameWithoutExtension.substringAfterLast('-').split('x').let { kotlin.math.abs(it[0].toFloat() / it[1].toFloat() - shape) } }
    }
    protected fun behind(take: String) { world.behind = picture(take); repeat(2) { tick(40) } }
    protected fun shoot(name: String) { if (vm.screen != Screen.NIGHT) world.go(2f); repeat(3) { tick(40) }; rule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png") }
    /** Scrolling goes by the clock, which otherwise stands still here. */
    protected fun reveal(tag: String): SemanticsNodeInteraction { rule.mainClock.autoAdvance = true; return try { rule.onNodeWithTag(tag).performScrollTo() } finally { rule.mainClock.autoAdvance = false } }
    protected fun tap(tag: String) { rule.onNode(hasTestTag(tag)).performClick(); repeat(6) { tick(120); Thread.sleep(4) } }
    protected fun shown(tag: String) = try { rule.onNodeWithTag(tag, useUnmergedTree = true).assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("$tag is not to be seen: ${rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().let { "${it.boundsInWindow} of ${it.size}" }}", e) }
    protected fun on(screen: Screen) { vm.reach(screen); repeat(6) { tick(120) } }
    protected fun onDay(night: Int = 4, take: String = "day", store: Store? = null) { store(Takes.run(night)); open(take, store); tap("continue"); on(Screen.DAY) }
    protected fun onNight(night: Int, take: String) { onDay(night, take); tap("dusk"); on(Screen.DUSK); reveal("night"); tap("night"); on(Screen.NIGHT); assertNotNull(vm.siege) }
    protected fun played(name: String) { Takes.play(world.field, vm.siege!!, Takes[name]); world.go(0f); repeat(3) { tick(40) } }
}
