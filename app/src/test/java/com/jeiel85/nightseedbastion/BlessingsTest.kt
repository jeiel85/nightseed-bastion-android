package com.jeiel85.nightseedbastion

import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.game.Blessings
import com.jeiel85.nightseedbastion.game.comboMultiplier
import com.jeiel85.nightseedbastion.game.distanceToPath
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
    fun `a path hits what lies on it and stops at its ends`() {
        assertEquals(0f, distanceToPath(50f, 0f, 0f, 0f, 100f, 0f), 0.01f)
        assertEquals(30f, distanceToPath(50f, 30f, 0f, 0f, 100f, 0f), 0.01f)
        assertEquals(40f, distanceToPath(140f, 0f, 0f, 0f, 100f, 0f), 0.01f)
        assertEquals(5f, distanceToPath(3f, 4f, 0f, 0f, 0f, 0f), 0.01f)
    }

    @Test
    fun `combo damage tops out at double`() {
        assertEquals(1f, comboMultiplier(0), 0f)
        assertEquals(2f, comboMultiplier(500), 0f)
    }
}
