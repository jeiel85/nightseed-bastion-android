package com.jeiel85.nightseedbastion.siege

import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.game.Blessings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** What a night on the wall is made of. */
class SiegeTest {
    private fun work(lane: PlayLane, slot: SlotPosition, type: BuildingType, level: Int = 1) = Work("${lane}_$slot", type, lane, slot, level, type.baseHp.toFloat())
    private fun siege(night: Int = 1, works: List<Work> = emptyList(), blessings: List<String> = emptyList(), pacts: Set<String> = emptySet(), ember: Int = 20, core: Int = 100, seed: Long = 7, tier: Int = 0) =
        Siege(Muster(seed, night, tier, works, Blessings(blessings), pacts, core, 100, ember))

    /** Puts a husk on the wall with its feet at [y]. */
    private fun Siege.hang(y: Float, kind: Kind = Kind.HUSK, lane: PlayLane = PlayLane.CENTER, hp: Float = 30f, x: Float = Wall.laneX(lane), climb: Float = 0f): Foe =
        Foe(9000 + foes.size, kind, false, lane, x, hp, climb).also { it.state = State.CLIMBING; it.y = y; foes += it }
    private fun Siege.go(seconds: Float) { repeat((seconds * 60).toInt()) { if (choices.isNotEmpty()) choose(choices.first()); step() } }
    private fun across(y: Float, x: Float = 0f, half: Float = 2f) = listOf(Spot(x - half, y), Spot(x + half, y))

    @Test fun `a cut tears a husk off, and what falls takes those below with it`() {
        val s = siege(); val high = s.hang(10f); val low = s.hang(7f); val aside = s.hang(7f, lane = PlayLane.RIGHT)
        assertTrue(s.cut(across(high.middle))); s.go(1.6f)
        assertTrue("the one that was cut is down", high.state != State.CLIMBING)
        assertTrue("the one below was struck", low.hp < 30f || low.state != State.CLIMBING)
        assertEquals("the one beside hangs on", State.CLIMBING, aside.state); assertEquals(30f, aside.hp, 0f)
    }

    @Test fun `what one cut brought down is counted once each, and what a tower shot is not`() {
        val s = siege(); val high = s.hang(10f); s.hang(7f, hp = 1f); s.cut(across(high.middle)); s.go(1.6f); assertEquals(2, s.bestFall)
        val t = siege(works = listOf(work(PlayLane.CENTER, SlotPosition.MID, BuildingType.WATCHTOWER))); repeat(3) { t.hang(6f + it, hp = 1f) }; t.go(4f); assertTrue(t.slain >= 3); assertEquals(0, t.bestFall)
    }

    /** From high up the direction of the cut decides where the body comes down, and so who is below it. */
    @Test fun `it falls the way the cut was drawn`() {
        fun struck(toRight: Boolean): Pair<Boolean, Boolean> {
            val s = siege(); val high = s.hang(11f); val left = s.hang(4f, x = -1.4f); val right = s.hang(4f, x = 1.4f)
            s.cut(across(high.middle).let { if (toRight) it else it.reversed() }); s.go(1.6f); return (left.hp < 30f) to (right.hp < 30f)
        }
        assertEquals(false to true, struck(toRight = true)); assertEquals(true to false, struck(toRight = false))
    }

    @Test fun `the higher it falls from, the more it is hurt`() {
        fun left(y: Float): Float { val s = siege(); val f = s.hang(y, hp = 300f); repeat(3) { s.cut(across(f.middle)) }; s.go(3f); return f.hp }
        assertTrue(left(12f) < left(5f))
    }

    @Test fun `the blade is only so long`() {
        val s = siege(); val near = s.hang(6f, x = -3f); val far = s.hang(6f, x = 3.6f)
        s.cut(listOf(Spot(-3.6f, near.middle), Spot(4.5f, near.middle)))
        assertTrue(near.grip < near.maxGrip || near.state == State.FALLING); assertEquals(far.maxGrip, far.grip, 0f)
    }

    @Test fun `without a moon there is no cut, and moons come back`() {
        val s = siege(); repeat(3) { assertTrue(s.cut(across(5f))) }
        assertFalse(s.cut(across(5f))); assertTrue(s.happenings.contains(Happening.NoCharge))
        s.go(3f); assertTrue(s.cut(across(5f)))
    }

    @Test fun `the same night with the same cuts ends the same`() {
        fun play(): List<Any> { val s = siege(3, seed = 21); repeat(60 * 40) { i -> if (s.choices.isNotEmpty()) s.choose(s.choices.first()); if (i % 90 == 0) s.cut(across(3f + i % 7)); s.step() }; return listOf(s.core, s.slain, s.bestCombo, s.foes.size, s.foes.sumOf { (it.y * 100).toInt() }) }
        assertEquals(play(), play())
    }

    @Test fun `lantern oath makes the skills cheaper and brings three elites, tonight and every night after`() {
        assertEquals(40, siege().sweepCost); assertEquals(30, siege().markCost)
        val oath = siege(pacts = setOf("lantern_oath")); assertEquals(28, oath.sweepCost); assertEquals(21, oath.markCost)
        for (night in 2..5) {
            val plain = Waves.wave(3, night, false); val with = Waves.wave(3, night, true)
            assertEquals(plain.size + 3, with.size)
            fun elites(w: List<Arrival>) = w.count { it.kind == Kind.BRUTE || it.kind == Kind.ARCHER }
            assertEquals(elites(plain) + 3, elites(with))
        }
    }

    @Test fun `the sweep is paid at the price of the oath`() {
        val s = siege(pacts = setOf("lantern_oath"), ember = 30); assertTrue(s.sweep()); assertEquals(2f, s.ember, 0.01f); assertFalse(s.sweep())
    }

    @Test fun `the mark is not cast and costs nothing without an elite on the wall`() {
        val s = siege(ember = 50); s.hang(5f); assertFalse(s.mark()); assertEquals(50f, s.ember, 0f); assertEquals(0f, s.mark, 0f)
        s.hang(5f, Kind.EATER); assertTrue(s.mark()); assertEquals(20f, s.ember, 0f); assertEquals(8f, s.mark, 0.01f)
    }

    @Test fun `elites and the Herald can be marked, common husks cannot`() {
        assertEquals(setOf(Kind.EATER, Kind.BRUTE, Kind.ARCHER, Kind.HERALD), Kind.entries.filter { it.elite }.toSet())
    }

    @Test fun `a snare springs once, in any place, and only on its own way`() {
        for (slot in SlotPosition.entries) {
            val s = siege(4, listOf(work(PlayLane.LEFT, slot, BuildingType.GRAVE_SNARE))); val y = Wall.slotY(slot)
            val caught = s.hang(y - 1f, Kind.BRUTE, PlayLane.LEFT, 200f); val other = s.hang(y - 1f, Kind.BRUTE, PlayLane.RIGHT, 200f); s.step()
            assertTrue("$slot", s.works.isEmpty()); assertTrue(caught.stunned > 1f); assertEquals(170f, caught.hp, 0.01f); assertEquals(200f, other.hp, 0f)
        }
    }

    @Test fun `a snare waits while there is only one husk`() {
        val s = siege(4, listOf(work(PlayLane.LEFT, SlotPosition.INNER, BuildingType.GRAVE_SNARE))); s.hang(Wall.slotY(SlotPosition.INNER) - 1f, lane = PlayLane.LEFT); s.step(); assertEquals(1, s.works.size)
    }

    @Test fun `a cut goes deeper in the light of a brazier, more with every level, and not beside a lantern eater`() {
        fun cut(level: Int, eater: Boolean = false): Float {
            val y = Wall.slotY(SlotPosition.MID); val s = siege(works = if (level == 0) emptyList() else listOf(work(PlayLane.CENTER, SlotPosition.MID, BuildingType.EMBER_BRAZIER, level)))
            val f = s.hang(y - 1f, hp = 500f, x = 0.6f); if (eater) s.hang(y - 1f, Kind.EATER, hp = 500f, x = -1.2f); s.step(); s.cut(listOf(Spot(0.4f, f.middle), Spot(3f, f.middle))); return 500f - f.hp
        }
        assertTrue(cut(1) > cut(0)); assertTrue(cut(2) > cut(1)); assertTrue(cut(3) > cut(2)); assertEquals(cut(0), cut(1, eater = true), 0.01f)
    }

    @Test fun `a hex that is cut flies back to the one who drew it`() {
        val s = siege(5); val archer = s.hang(8f, Kind.ARCHER, hp = 300f); s.go(3f); val hex = s.hexes.first()
        s.cut(across(hex.y, hex.x, 1f)); assertTrue(hex.back); s.go(2f); assertTrue(archer.hp < 300f)
    }

    @Test fun `the last lantern burns once a night`() {
        val s = siege(core = 24); repeat(2) { s.hang(Wall.HEIGHT + 0.2f) }
        var lit = 0; repeat(60 * 30) { if (s.won == null) { if (it % 200 == 0) s.hang(Wall.HEIGHT + 0.2f); s.step(); lit += s.happenings.count { h -> h == Happening.LastLantern }; s.happenings.clear() } }
        assertEquals(1, lit)
    }

    @Test fun `the bell rings once, when one reaches the top`() {
        val s = siege(works = listOf(work(PlayLane.RIGHT, SlotPosition.INNER, BuildingType.BELL_SHRINE))); val f = s.hang(Wall.HEIGHT - 2f); val below = s.hang(4f, lane = PlayLane.LEFT); s.step()
        assertTrue(s.happenings.contains(Happening.BellRings)); assertEquals(State.FALLING, f.state); assertEquals(State.FALLING, below.state)
        s.happenings.clear(); s.hang(Wall.HEIGHT - 2f); s.go(0.5f); assertFalse(s.happenings.contains(Happening.BellRings))
    }

    @Test fun `the Herald hangs on until both arms are cut in turn`() {
        val s = siege(7); val h = s.hang(5f, Kind.HERALD, hp = 5000f, climb = 0f)
        val shoulder = h.y + h.height * 0.75f
        s.cut(listOf(Spot(h.x - 2.6f, shoulder), Spot(h.x - 0.5f, shoulder))); assertEquals("one arm is not enough", State.CLIMBING, h.state)
        repeat(6) { s.go(0.4f); if (h.state == State.CLIMBING) { s.go(2.5f); s.cut(across(shoulder, h.x, 2.1f)) } }
        assertTrue("with both gone it falls", h.state == State.FALLING || h.fellFrom > 0f)
    }

    @Test fun `a night always ends, even when nobody lifts a finger`() {
        for (night in 1..7) { val s = siege(night, core = 100000); var steps = 0; while (s.won == null && steps++ < 60 * 400) { if (s.choices.isNotEmpty()) s.choose(s.choices.first()); s.step() }; assertNotNull("night $night", s.won) }
    }

    @Test fun `nothing moves while a blessing is being chosen`() {
        val s = siege(2); var guard = 0
        while (s.choices.isEmpty() && guard++ < 60 * 120) { s.foes.filter { it.onWall }.maxByOrNull { it.y }?.let { s.cut(across(it.middle, it.x)) }; s.step() }
        assertEquals(3, s.choices.size); val at = s.time; repeat(120) { s.step() }; assertEquals(at, s.time, 0f); assertFalse(s.cut(across(5f))); assertFalse(s.sweep())
        val b = s.choices.first(); s.choose(Blessing.entries.first { it !in s.choices }); assertTrue("only what is offered can be taken", s.choices.isNotEmpty()); s.choose(b); assertEquals(1, s.blessings[b]); s.step(); assertTrue(s.time > at)
    }

    @Test fun `one way is always the heavy one, and it is the one that is announced`() {
        for (seed in 1L..40L) { val w = Waves.wave(seed, 3, false); val share = Waves.lanes(seed, 3); val most = PlayLane.entries.maxBy { l -> w.count { it.lane == l } }; assertTrue("seed $seed", share[most.ordinal] >= 0.3f) }
    }

    @Test fun `later nights are longer, harder and never empty`() {
        for (n in 1 until Waves.NIGHTS) { assertTrue(Waves.size(n + 1) > Waves.size(n)); assertTrue(Waves.healthScale(n + 1, 0) > Waves.healthScale(n, 0)); assertTrue(Waves.healthScale(n, 3) > Waves.healthScale(n, 2)) }
        assertEquals(1, Waves.wave(9, 7, false).count { it.kind == Kind.HERALD }); assertNull(Waves.wave(9, 6, false).find { it.kind == Kind.HERALD })
        assertTrue(Waves.wave(9, 1, false).filter { abs(it.at) < 20f }.all { it.kind == Kind.HUSK })
    }
}
