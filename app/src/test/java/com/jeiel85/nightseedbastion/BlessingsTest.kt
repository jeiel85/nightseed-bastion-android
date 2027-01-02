package com.jeiel85.nightseedbastion

import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.game.Blessings
import com.jeiel85.nightseedbastion.game.comboMultiplier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BlessingsTest {

    @Test
    fun `a saved list comes back the same and unknown ids are dropped`() {
        val held = Blessings(listOf("burst", "burst", "gone_in_a_later_version", "edge"))
        assertEquals(listOf("edge", "burst", "burst"), held.toIds())
        assertEquals(held.toIds(), Blessings(held.toIds()).toIds())
    }

    @Test
    fun `choices are distinct, never maxed out, and fusions wait for both parts`() {
        val held = Blessings(List(3) { "edge" })
        repeat(200) { seed ->
            val options = held.roll(Random(seed))
            assertEquals(3, options.toSet().size)
            assertFalse(Blessing.EDGE in options)
            assertFalse(options.any { it.isFusion })
        }
    }

    @Test
    fun `a fusion shows up as soon as it is possible`() {
        val held = Blessings(listOf("burst", "frost"))
        repeat(50) { assertTrue(Blessing.COMET in held.roll(Random(it))) }
    }

    @Test
    fun `holding everything leaves nothing to choose`() {
        val all = Blessings(Blessing.entries.flatMap { b -> List(b.maxStack) { b.id } })
        assertTrue(all.roll(Random(1)).isEmpty())
    }

    @Test
    fun `what 1_1_1 could hold keeps its id and its place`() {
        val old = listOf("edge", "charge", "swift", "burst", "frost", "twin", "leech", "chain", "rapid", "thorns", "harvest", "mending", "comet", "eclipse")
        assertEquals(old, Blessing.entries.take(old.size).map { it.id })
    }

    @Test
    fun `combo damage tops out at half again`() {
        assertEquals(1f, comboMultiplier(0), 0f)
        assertEquals(1.5f, comboMultiplier(500), 0f)
    }
}
