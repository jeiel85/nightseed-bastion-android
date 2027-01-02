package com.jeiel85.nightseedbastion

import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.game.Run
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** What happens between the nights. */
class RunTest {
    private fun run(night: Int = 3, shards: Int = 500) = Run(11).also { it.night = night; it.shards = shards }

    @Test fun `building costs what it says and a place holds one thing`() {
        val r = run(shards = 40); assertTrue(r.build(PlayLane.LEFT, SlotPosition.MID, BuildingType.WATCHTOWER)); assertEquals(15, r.shards)
        assertFalse(r.build(PlayLane.LEFT, SlotPosition.MID, BuildingType.THORN_WALL)); assertFalse("too dear", r.build(PlayLane.LEFT, SlotPosition.OUTER, BuildingType.MOONWELL)); assertEquals(15, r.shards)
        assertTrue(r.demolish(PlayLane.LEFT, SlotPosition.MID)); assertEquals(27, r.shards); assertTrue(r.works.isEmpty())
    }
    @Test fun `an upgrade makes a new thing with full health`() {
        val r = run(); r.build(PlayLane.LEFT, SlotPosition.MID, BuildingType.WATCHTOWER); val before = r.works.getValue("LEFT_MID"); before.currentHp = 60
        assertTrue(r.upgrade(PlayLane.LEFT, SlotPosition.MID)); val after = r.works.getValue("LEFT_MID"); assertNotSame(before, after); assertEquals(1, before.level); assertEquals(2, after.level); assertEquals(after.maxHp, after.currentHp)
    }
    @Test fun `nothing offers a level that changes nothing`() {
        assertEquals(1, BuildingType.BELL_SHRINE.maxLevel); assertEquals(1, BuildingType.GRAVE_SNARE.maxLevel)
        val r = run(); r.build(PlayLane.LEFT, SlotPosition.MID, BuildingType.BELL_SHRINE); val left = r.shards; assertFalse(r.upgrade(PlayLane.LEFT, SlotPosition.MID)); assertEquals(left, r.shards)
    }
    @Test fun `repairs stop at the full core`() { val r = run(); r.core = 80; assertTrue(r.repairCore()); assertEquals(100, r.core); assertEquals(475, r.shards); assertFalse(r.repairCore()) }
    @Test fun `dusk offers two pacts, the same ones when one comes back, and one may be taken`() {
        val r = run(); r.openDusk(); val offer = r.duskOffer; assertEquals(2, offer.size); r.openDusk(); assertEquals(offer, r.duskOffer)
        assertFalse("only what is offered", r.accept(Run.PACTS.first { it !in offer })); assertTrue(r.accept(offer[0])); assertFalse(r.accept(offer[1])); assertEquals(listOf(offer[0]), r.pacts)
    }
    @Test fun `a pact that lasts is not offered twice`() { val r = run(); r.pacts += listOf("blood_mortar", "hungry_walls", "lantern_oath"); r.openDusk(); assertEquals(listOf("ashen_tithe"), r.duskOffer) }
    @Test fun `dawn pays wells and hope, and the reward once`() {
        val r = run(shards = 60); r.build(PlayLane.LEFT, SlotPosition.MID, BuildingType.MOONWELL); r.hope = 70; r.expectDawn(listOf("shards_payout"), false); val before = r.shards
        assertEquals(50, r.dawnIncome()); assertTrue(r.takeDawn("shards_payout")); assertFalse(r.takeDawn("shards_payout")); assertEquals(before + 95, r.shards); assertEquals(4, r.night)
    }
    @Test fun `dawn is drawn again once, and then shows the one not seen yet`() {
        val r = run(); r.expectDawn(emptyList(), false); val first = r.dawnOffer.toSet(); assertEquals(3, first.size); assertTrue(r.rerollDawn()); assertEquals(1, (r.dawnOffer.toSet() - first).size); assertFalse(r.rerollDawn())
    }
    @Test fun `what stood the night is whole again, and what fell is gone`() {
        val r = run(1); r.build(PlayLane.LEFT, SlotPosition.INNER, BuildingType.WATCHTOWER); r.build(PlayLane.RIGHT, SlotPosition.MID, BuildingType.GRAVE_SNARE); r.works.getValue("LEFT_INNER").currentHp = 5
        val s = r.muster(); s.works.removeAll { it.type == BuildingType.GRAVE_SNARE }; r.settle(s); assertEquals(setOf("LEFT_INNER"), r.works.keys); assertEquals(100, r.works.getValue("LEFT_INNER").currentHp); assertTrue(r.dawnPending); assertEquals(60, r.hope)
    }
    @Test fun `the forge counts from the first day`() { val r = Run(1, 0, setOf("core_mhp", "starting_shards", "hero_atk")); assertEquals(120, r.core); assertEquals(80, r.shards); assertEquals(1.25f, r.might, 0f) }
    @Test fun `a higher moon pays more ash`() { assertEquals(80, Run.ashFor(80, 0)); assertEquals(100, Run.ashFor(80, 1)); assertEquals(280, Run.ashFor(80, 10)) }
}
