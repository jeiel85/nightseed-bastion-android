package com.jeiel85.nightseedbastion

import com.jeiel85.nightseedbastion.ui.title
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onAllNodesWithTag
import com.jeiel85.nightseedbastion.siege.Happening
import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.jeiel85.nightseedbastion.Phone.finish
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.game.Screen
import com.jeiel85.nightseedbastion.shop.DailyCount
import com.jeiel85.nightseedbastion.shop.Offer
import com.jeiel85.nightseedbastion.shop.Store
import com.jeiel85.nightseedbastion.siege.Kind
import com.jeiel85.nightseedbastion.siege.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The real screens over the real night, only without a graphics chip. Every screen is also written down as a picture in
 * app/build/outputs/roborazzi. When tools/desk has drawn the wall before (desk.sh run takes 1080x2400), it is in them.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ko-w411dp-h914dp-normal-long-notround-any-420dpi-keyshidden-nonav", sdk = [36])
class ScreensTest : Screens() {
    // ---- title ---------------------------------------------------------------------------------------------------

    @Test fun title() { store(Takes.run(3)); open("title"); rule.onNodeWithTag("continue").assertIsDisplayed(); shoot("01_title") }
    @Test fun titleNew() { Phone.forget(); open("title"); rule.onNodeWithTag("start").assertIsDisplayed(); rule.onNodeWithTag("continue").assertDoesNotExist(); shoot("01_title_new"); tap("start"); on(Screen.DAY); assertEquals(1, vm.look!!.night) }
    @Test fun newRunAsksFirst() { store(Takes.run(3)); open("title"); tap("new"); shoot("02_new_run"); assertEquals(Screen.TITLE, vm.screen); tap("start"); on(Screen.DAY); assertEquals(1, vm.look!!.night); assertEquals(2, vm.look!!.tier) }
    @Test fun forge() { open("title"); tap("forge"); shoot("03_forge"); tap("hero_atk"); assertEquals(34, vm.account.seedAsh); tap("hero_atk"); assertEquals(34, vm.account.seedAsh) }
    @Test fun archive() { open("book-husk"); tap("archive"); shoot("04_archive"); repeat(5) { tap("next") }; shoot("04_archive_next"); tap("before") }
    @Test fun archiveHidesWhatIsNotOpen() { Phone.forget(); open("book-husk"); tap("archive"); repeat(11) { tap("next") }; rule.onNodeWithText("???").assertIsDisplayed() }

    // ---- day and dusk --------------------------------------------------------------------------------------------

    @Test fun day() { onDay(); shoot("05_day") }
    @Test fun buildingInAPlace() {
        onDay(take = "build"); tap("RIGHT_OUTER"); shoot("06_build"); val before = vm.look!!.shards; reveal("ember_brazier"); tap("ember_brazier")
        assertEquals(BuildingType.EMBER_BRAZIER, vm.look!!.works.getValue("RIGHT_OUTER").type); assertEquals(before - 20, vm.look!!.shards); rule.onNodeWithTag("ember_brazier").assertDoesNotExist()
    }
    @Test fun upgradingAndTakingDown() { onDay(take = "manage"); tap("LEFT_INNER"); shoot("07_manage"); tap("upgrade"); assertEquals(3, vm.look!!.works.getValue("LEFT_INNER").level); rule.onNodeWithTag("upgrade").assertDoesNotExist(); tap("demolish"); assertFalse("LEFT_INNER" in vm.look!!.works) }
    @Test fun repairing() { onDay(); tap("CORE"); shoot("07_core"); tap("repair"); assertEquals(100, vm.look!!.core) }
    @Test fun dusk() { onDay(take = "dusk"); tap("dusk"); on(Screen.DUSK); shoot("08_dusk"); val pact = vm.look!!.duskOffer[0]; reveal(pact); tap(pact); assertEquals(listOf(pact), vm.look!!.pacts); shoot("08_dusk_taken"); reveal("day"); tap("day"); on(Screen.DAY) }

    // ---- night ---------------------------------------------------------------------------------------------------


    @Test fun night() { onNight(5, "night"); played("night"); shoot("09_night"); for (t in listOf("pause", "core", "sweep", "mark")) shown(t) }
    @Test fun herald() { onNight(7, "herald"); played("herald"); shoot("10_herald") }
    @Test fun blessing() {
        onNight(5, "bless"); played("bless"); val offer = vm.siege!!.choices; assertEquals(3, offer.size); shoot("11_blessing"); val had = vm.siege!!.blessings[offer[1]]
        tap(offer[1].id); assertEquals(had + 1, vm.siege!!.blessings[offer[1]]); assertTrue(vm.siege!!.choices.isEmpty()); rule.onNodeWithTag("blessings").assertDoesNotExist()
    }
    @Test fun theFirstNightExplainsItself() {
        Phone.forget(); open("first"); tap("start"); on(Screen.DAY); shoot("12_first_day"); tap("dusk"); on(Screen.DUSK); reveal("night"); tap("night"); on(Screen.NIGHT); world.go(9f); tick(200)
        rule.onNodeWithTag("hint").assertIsDisplayed(); shoot("12_first_night")
    }
    /** Much happens in the same moment as the one thing that is worth a word. */
    @Test fun aWordIsSaidInTheThickOfTheFightAndFadesAgain() {
        onNight(2, "night"); val blow = Happening.Struck(1, 0f, 5f, torn = false, dead = false); fun words() = rule.onAllNodesWithTag("word").fetchSemanticsNodes().size
        world.tell(Happening.Eclipse(30)); world.tell(blow); repeat(6) { tick(50) }; assertEquals("the eclipse is named", 1, words())
        repeat(40) { world.tell(blow); tick(60) }; assertEquals("the word is gone", 0, words())
    }
    @Test fun theFirstNightGoesOnWhenTheLessonIsDone() {
        Phone.forget(); open("first"); tap("start"); on(Screen.DAY); tap("dusk"); on(Screen.DUSK); reveal("night"); tap("night"); on(Screen.NIGHT); tick(200)
        fun hint(text: Int) = rule.onNodeWithTag("hint").assertTextEquals(rule.activity.getString(text))
        val blow = Happening.Struck(1, 0f, 5f, torn = true, dead = false)
        hint(R.string.hint_cut); world.tell(Happening.Cut(emptyList(), 1, 0, false)); world.tell(blow); repeat(6) { tick(50) }
        hint(R.string.hint_fall); world.tell(Happening.Knock(0f, 3f, 1, 1f)); world.tell(blow); repeat(6) { tick(50) }; hint(R.string.hint_moons)
    }
    /** The finger goes across a husk; the husk comes down. */
    @Test fun aFingerAcrossTheWallCuts() {
        onNight(5, "night"); val s = vm.siege!!; while (s.foes.none { it.kind == Kind.HUSK && it.state == State.CLIMBING && it.y in 4f..9f }) world.go(0.1f); tick(50)
        val f = s.foes.first { it.kind == Kind.HUSK && it.state == State.CLIMBING && it.y in 4f..9f }; val at = FloatArray(2); world.field.scene.eye.project(f.x, f.middle, 0.5f, at); val grip = f.grip; val hp = f.hp; val moons = s.charges
        rule.onNodeWithTag("wall").performTouchInput { val x = at[0] * width; val y = at[1] * height; down(Offset(x - 120f, y)); for (i in 1..6) moveTo(Offset(x - 120f + i * 40f, y)); up() }; tick(20)
        assertTrue("it was hit", f.grip < grip && f.hp < hp); assertEquals(moons - 1f, s.charges, 0.01f)
    }
    @Test fun theNightWaitsWhileItIsPaused() {
        onNight(2, "night"); world.go(2f); tap("pause"); shoot("13_pause"); val at = vm.siege!!.time; world.go(5f); assertEquals(at, vm.siege!!.time, 0f)
        tap("resume"); world.go(1f); assertTrue(vm.siege!!.time > at); tap("pause"); tap("leave"); shoot("13_leave"); assertEquals(Screen.NIGHT, vm.screen)
    }
    @Test fun theNightWaitsWhileTheAppIsAway() {
        onNight(2, "night"); rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED); tick(100); rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED); repeat(3) { tick(100) }
        rule.onNodeWithTag("resume").assertIsDisplayed(); val at = vm.siege!!.time; world.go(3f); assertEquals(at, vm.siege!!.time, 0f)
    }

    // ---- what follows --------------------------------------------------------------------------------------------

    private fun over(win: Boolean) { vm.siege!!.finish(win); world.go(0.1f); repeat(30) { tick(100) } }
    private val open = Offer.Open("₩3,900")

    @Test fun dawn() {
        val extras = FakeExtras(); store(Takes.run(4)); open("dawn", Store(FakeShop(open), extras)); tap("continue"); on(Screen.DAY); tap("dusk"); on(Screen.DUSK); reveal("night"); tap("night"); on(Screen.NIGHT); over(true); on(Screen.DAWN); shoot("14_dawn")
        val first = vm.look!!.dawnOffer; tap("reroll"); assertEquals("nothing is given before the ad was watched", first, vm.look!!.dawnOffer); extras.give!!(); repeat(3) { tick(100) }; assertTrue(first != vm.look!!.dawnOffer); tap(vm.look!!.dawnOffer[0]); on(Screen.DAY); assertEquals(5, vm.look!!.night)
    }
    @Test fun lost() {
        val extras = FakeExtras(); store(Takes.run(5).apply { core = 20 }); open("lost", Store(FakeShop(open), extras)); tap("continue"); on(Screen.DAY); tap("dusk"); on(Screen.DUSK); reveal("night"); tap("night"); on(Screen.NIGHT); over(false); on(Screen.LOST); shoot("15_lost")
        tap("retry"); assertEquals(Screen.LOST, vm.screen); extras.give!!(); on(Screen.DAY); assertEquals(5, vm.look!!.night); assertEquals(64, vm.account.seedAsh)
    }
    @Test fun won() { store(Takes.run(7)); open("won", Store(FakeShop(Offer.Owned), FakeExtras(free = true))); tap("continue"); on(Screen.DAY); tap("dusk"); on(Screen.DUSK); reveal("night"); tap("night"); on(Screen.NIGHT); over(true); on(Screen.WON); shoot("16_won"); tap("again"); on(Screen.TITLE) }

    @Test fun settings() { open("title", Store(FakeShop(open), FakeExtras())); tap("settings"); reveal("buy").assertIsDisplayed(); shoot("17_settings"); reveal("how"); tap("how"); shoot("17_how") }
    @Test fun credits() { open("title"); tap("settings"); reveal("credits"); tap("credits"); shoot("17_credits") }

    @Test fun extrasAreCountedByDay() {
        val kept = Phone.app().getSharedPreferences("count", Context.MODE_PRIVATE); var day = 100L; val count = DailyCount(kept) { day }; repeat(DailyCount.PER_DAY) { count.take() }
        assertEquals(0, count.left); assertEquals(0, DailyCount(kept) { day }.left); day++; count.refresh(); assertEquals(DailyCount.PER_DAY, count.left)
    }

    // ---- other devices -------------------------------------------------------------------------------------------

    private fun walk(suffix: String) {
        store(Takes.run(5)); open("title", Store(FakeShop(open), FakeExtras())); reveal("continue").assertIsDisplayed(); shoot("20_title_$suffix"); tap("continue"); on(Screen.DAY); behind("day"); shoot("21_day_$suffix")
        for (key in listOf("LEFT_MID", "RIGHT_OUTER", "CENTER_INNER")) rule.onNodeWithTag(key).assertIsDisplayed()
        tap("RIGHT_OUTER"); behind(if (suffix == "low") "day" else "build"); reveal("watchtower").assertIsDisplayed(); shoot("22_build_$suffix"); rule.onNodeWithTag("watchtower").performClick(); repeat(4) { tick(100) }
        reveal("dusk"); tap("dusk"); on(Screen.DUSK); reveal("night").assertIsDisplayed(); behind("dusk"); shoot("23_dusk_$suffix"); tap("night"); on(Screen.NIGHT); behind("night"); world.go(12f); tick(100)
        shoot("24_night_$suffix"); for (t in listOf("pause", "core", "sweep", "mark")) shown(t)
    }
    @Test @Config(qualifiers = "en-w360dp-h640dp-xhdpi") fun theHeraldIsSeenAtDuskOnASmallPhone() {
        onDay(7); tap("dusk"); on(Screen.DUSK); val kinds = vm.omen().map { it.kind }.distinct(); assertTrue("$kinds", Kind.HERALD in kinds && kinds.size >= 5); shoot("25_dusk_last_small")
        for (k in kinds) rule.onNodeWithContentDescription(rule.activity.getString(k.title)).assertIsDisplayed().assertWidthIsAtLeast(36.dp)
    }
    @Test @Config(qualifiers = "en-w360dp-h640dp-xhdpi") fun smallEnglish() = walk("small_en")
    @Test @Config(qualifiers = "ko-w411dp-h914dp-420dpi", fontScale = 2f) fun largeText() = walk("large_text")
    @Test @Config(qualifiers = "ko-w800dp-h1280dp-xhdpi") fun tablet() = walk("tablet")
    @Test @Config(qualifiers = "en-w1280dp-h800dp-land-xhdpi") fun tabletLandscape() = walk("tablet_land")
    @Test @Config(qualifiers = "ko-w640dp-h320dp-land-xhdpi") fun lowWindow() = walk("low")
}
