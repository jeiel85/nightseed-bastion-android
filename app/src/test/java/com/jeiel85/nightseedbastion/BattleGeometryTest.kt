package com.jeiel85.nightseedbastion

import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.ui.battle.BattleGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The field painting, the engine's coordinates and taps must agree on where things are. */
class BattleGeometryTest {

    @Test
    fun `lanes sit on the painted roads`() {
        // Road centres measured on nb_field_night / nb_field_day.
        assertEquals(0.245f, BattleGeometry.laneX(PlayLane.LEFT), 0.015f)
        assertEquals(0.5f, BattleGeometry.laneX(PlayLane.CENTER), 0.005f)
        assertEquals(0.755f, BattleGeometry.laneX(PlayLane.RIGHT), 0.015f)
    }

    @Test
    fun `a tap maps back to the point it was drawn at`() {
        for (logical in listOf(0f, 240f, 560f, 800f)) {
            assertEquals(logical, BattleGeometry.logicalY(BattleGeometry.y(logical)), 0.5f)
        }
        for (logical in listOf(150f, 350f, 550f)) {
            assertEquals(logical, BattleGeometry.logicalX(BattleGeometry.x(logical)), 0.5f)
        }
    }

    @Test
    fun `progress runs down the road and ends at the rampart`() {
        assertTrue(BattleGeometry.yOfProgress(0f) < BattleGeometry.yOfProgress(50f))
        // The rampart starts at about 86 percent of the painting.
        assertTrue(BattleGeometry.yOfProgress(100f) in 0.80f..0.87f)
        assertEquals(BattleGeometry.yOfProgress(50f), BattleGeometry.y(400f), 0.001f)
    }
}
