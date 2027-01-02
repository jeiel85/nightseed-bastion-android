package com.jeiel85.nightseedbastion

import com.jeiel85.nightseedbastion.Phone.finish
import com.jeiel85.nightseedbastion.Phone.goOn
import com.jeiel85.nightseedbastion.Phone.night
import com.jeiel85.nightseedbastion.Phone.reach
import com.jeiel85.nightseedbastion.data.AccountStateEntity
import com.jeiel85.nightseedbastion.data.ActiveRunEntity
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.game.Screen
import com.jeiel85.nightseedbastion.game.Temper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** From the title through the days and nights and back, with the process dying where it hurts. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameFlowTest {
    @Before fun fresh() = Phone.forget()

    private fun stored(night: Int = 3, works: String = "{}", pacts: String = "[]", phase: String = "[]", shards: Int = 60, core: Int = 100) = Phone.put(
        ActiveRunEntity(1, true, night, 100, core, shards, 20, 50, 1f, 0f, works, pacts, phase)
    )
    private val wall = """{"CENTER_MID":{"id":"b1","typeId":"thorn_wall","level":1,"maxHp":150,"currentHp":150}}"""

    @Test fun `a fresh install has nothing to continue`() { val vm = Phone.open(); assertNull(vm.savedNight); assertTrue(vm.isNew); vm.continueRun(); Phone.settle(); assertEquals(Screen.TITLE, vm.screen) }

    /** The save of a new run once was read back as "a run to resume", which threw the player out of the night. */
    @Test fun `a run started while the stored one is still being read keeps its night`() {
        repeat(4) {
            Phone.forget(); val vm = com.jeiel85.nightseedbastion.game.GameViewModel(Phone.app()); vm.newRun(); vm.reach(Screen.DAY); vm.night(); Phone.settle(); assertEquals(Screen.NIGHT, vm.screen)
        }
    }

    @Test fun `continue comes back to the stored day`() {
        stored(4, """{"LEFT_MID":{"id":"b1","typeId":"watchtower","level":2,"maxHp":125,"currentHp":125}}"""); val vm = Phone.open(); assertEquals(4, vm.savedNight); vm.goOn(); assertEquals(Screen.DAY, vm.screen)
        vm.toTitle(); Phone.settle(); assertEquals(4, vm.savedNight); vm.goOn(); assertEquals(4, vm.look!!.night); assertEquals(setOf("LEFT_MID"), vm.look!!.works.keys)
    }

    @Test fun `a night that was left starts again from its day, as it was`() {
        stored(2, wall); val vm = Phone.open().goOn(); val s = vm.night(); s.works.first().hp = 1f; repeat(900) { s.step() }
        vm.toTitle(); vm.goOn(); assertEquals(Screen.DAY, vm.screen); assertEquals(2, vm.look!!.night); assertEquals(150, vm.look!!.works.getValue("CENTER_MID").currentHp); assertEquals(150f, vm.night().works.first().hp, 0f)
    }

    @Test fun `a new run takes the place of the stored one`() {
        stored(5, pacts = """["blood_mortar"]"""); val vm = Phone.open(); vm.newRun(); vm.reach(Screen.DAY); Phone.until("the new save") { Phone.row()?.currentNight == 1 }
        assertEquals(1, vm.look!!.night); assertTrue(vm.look!!.pacts.isEmpty()); assertEquals("[]", Phone.row()!!.activeBargainsJson)
    }

    @Test fun `what is built by day is stored at once`() {
        val vm = Phone.open(); vm.newRun(); vm.reach(Screen.DAY); assertTrue(vm.build(PlayLane.LEFT, SlotPosition.MID, BuildingType.WATCHTOWER)); Phone.settle()
        assertEquals(setOf("LEFT_MID"), Phone.open().goOn().look!!.works.keys); assertEquals(35, vm.look!!.shards); assertFalse(vm.also { it.toDusk() }.build(PlayLane.LEFT, SlotPosition.OUTER, BuildingType.THORN_WALL))
    }

    @Test fun `a won night leads to dawn, and dawn survives the process`() {
        stored(2, wall); val vm = Phone.open().goOn(); val s = vm.night(); s.finish(true); vm.nightOver(s); vm.reach(Screen.DAWN)
        val offer = vm.look!!.dawnOffer; assertEquals(3, offer.size)
        val again = Phone.open().goOn(); assertEquals(Screen.DAWN, again.screen); assertEquals(offer, again.look!!.dawnOffer); assertEquals(2, again.look!!.night)
        val before = again.look!!; again.takeDawn(offer[0]); again.takeDawn(offer[0]); again.reach(Screen.DAY); assertEquals(3, again.look!!.night)
        assertEquals(before.shards + before.income + if (offer[0] == "shards_payout") 45 else 0, again.look!!.shards)
        val third = Phone.open().goOn(); assertEquals(Screen.DAY, third.screen); assertEquals(3, third.look!!.night)
    }

    @Test fun `a pact is not taken twice, not even after the process died`() {
        stored(3); val vm = Phone.open().goOn(); vm.toDusk(); val offer = vm.look!!.duskOffer; assertEquals(2, offer.size); assertTrue(vm.accept(offer[0])); Phone.settle()
        val again = Phone.open().goOn(); assertEquals(Screen.DAY, again.screen); again.toDusk(); assertTrue(again.look!!.pactTaken); assertEquals(offer, again.look!!.duskOffer); assertFalse(again.accept(offer[1])); assertEquals(listOf(offer[0]), again.look!!.pacts)
    }

    @Test fun `the same pacts are on offer after the process died`() { stored(3); val vm = Phone.open().goOn(); vm.toDusk(); val offer = vm.look!!.duskOffer; Phone.settle(); val again = Phone.open().goOn(); again.toDusk(); assertEquals(offer, again.look!!.duskOffer); assertFalse(again.look!!.pactTaken) }

    /** Otherwise one could look at a night, leave, and be given another. */
    @Test fun `the same wave comes after the process died`() {
        val vm = Phone.open(); vm.newRun(); vm.reach(Screen.DAY); val first = vm.omen().map { Triple(it.at, it.kind, it.lane) }; Phone.settle(); assertEquals(first, Phone.open().goOn().omen().map { Triple(it.at, it.kind, it.lane) })
    }

    @Test fun `the seventh night wins the run and pays for it`() {
        stored(7, wall, phase = """{"tier":1}"""); val vm = Phone.open().goOn(); val before = vm.account; val s = vm.night(); s.finish(true); vm.nightOver(s); vm.reach(Screen.WON)
        assertEquals(before.copy(seedAsh = before.seedAsh + 100, accountExp = 150, totalRunsCleared = 1), vm.account); assertTrue(vm.ending!!.won); assertEquals(1, vm.highestTier)
        assertFalse(Phone.row()?.isRunActive ?: false); assertNull(Phone.open().savedNight)
    }

    private fun lose(night: Int = 5) = run { stored(night, wall, core = 30); Phone.open().goOn() }.also { vm -> val s = vm.night(); s.finish(false); vm.nightOver(s); vm.reach(Screen.LOST) }

    @Test fun `a lost night can be fought again once, as if it had not been lost`() {
        val vm = lose(); assertEquals(30, vm.account.seedAsh); assertEquals(100, vm.account.accountExp); assertEquals(1, vm.account.totalLosses); assertTrue(vm.canRetryNight)
        vm.retryNight(); vm.reach(Screen.DAY); assertEquals(AccountStateEntity(), vm.account.copy(id = 1)); assertEquals(5, vm.look!!.night); assertEquals("half the core at least", 50, vm.look!!.core); assertEquals(1, vm.look!!.works.size)
        val s = vm.night(); s.finish(false); vm.nightOver(s); vm.reach(Screen.LOST); assertFalse(vm.canRetryNight)
    }

    @Test fun `ash is doubled once, and then the night is over for good`() { val vm = lose(); vm.doubleAsh(); vm.doubleAsh(); vm.retryNight(); Phone.settle(); assertEquals(60, vm.account.seedAsh); assertEquals(Screen.LOST, vm.screen); assertEquals(60, Phone.open().account.seedAsh) }

    @Test fun `dawn is drawn again once, also across the process`() {
        stored(2, phase = """{"dawnPendingNight":2,"dawnRewardIds":["shards_payout","core_reinforce","hero_training"]}"""); val vm = Phone.open().goOn(); assertEquals(Screen.DAWN, vm.screen); assertTrue(vm.look!!.canRerollDawn); vm.rerollDawn()
        val second = vm.look!!.dawnOffer; assertTrue("tower_extension" in second); vm.rerollDawn(); assertEquals(second, vm.look!!.dawnOffer); Phone.settle(); val again = Phone.open().goOn(); assertFalse(again.look!!.canRerollDawn); assertEquals(second, again.look!!.dawnOffer)
    }

    @Test fun `the night is only over when its own end says so`() { stored(2, wall); val vm = Phone.open().goOn(); val s = vm.night(); vm.nightOver(s); Phone.settle(); assertEquals(Screen.NIGHT, vm.screen); assertNotNull(vm.siege) }

    @Test fun `the forge sells once and only for what one has`() {
        Phone.put(AccountStateEntity(seedAsh = 40)); val vm = Phone.open(); assertTrue(vm.buy(Temper.EDGE)); assertFalse(vm.buy(Temper.EDGE)); assertFalse(vm.buy(Temper.CORE)); assertEquals(10, vm.account.seedAsh); Phone.settle()
        val again = Phone.open(); assertTrue(again.has(Temper.EDGE)); again.newRun(); again.reach(Screen.DAY); assertEquals(1.25f, again.night().muster.might, 0f)
    }

    @Test fun `a moon is open once the one below was won`() { Phone.put(AccountStateEntity(totalRunsCleared = 2)); val vm = Phone.open(); assertEquals(2, vm.highestTier); vm.newRun(9); vm.reach(Screen.DAY); assertEquals(2, vm.look!!.tier) }
}
