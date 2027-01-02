package com.jeiel85.nightseedbastion.siege

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Whole runs played by stand-ins (Bots.kt). Both halves of the game have to matter: cutting without building and building
 * without cutting must each fall short of doing both. tools/desk/desk.sh bots prints the full table (docs/BALANCE.md).
 */
class BalanceTest {
    private fun wins(hand: Hand, plan: Plan, count: Int = 16, tier: Int = 0) = Player.runs(hand, plan, count, tier).count { it.won } * 100 / count
    private fun nights(hand: Hand, plan: Plan, count: Int = 16, tier: Int = 0) = Player.runs(hand, plan, count, tier).map { if (it.won) 8 else it.night }.average()

    @Test fun `who cuts and builds well wins most runs`() { val w = wins(Hand.GOOD, Plan.GOOD); assertTrue("$w%", w >= 75) }
    @Test fun `who does both without care loses, but not at once`() { val n = nights(Hand.CARELESS, Plan.CARELESS); assertTrue("$n", n in 2.0..4.5) }
    @Test fun `building alone does not hold the wall`() { val w = wins(Hand.NONE, Plan.GOOD); assertTrue("$w%", w == 0) }
    @Test fun `cutting alone does not either`() { val w = wins(Hand.GOOD, Plan.NONE); assertTrue("$w%", w <= 35) }
    @Test fun `skill decides in between`() { val n = nights(Hand.SOME, Plan.SOME); assertTrue("$n", n in 4.5..7.6) }
    @Test fun `a higher moon is a harder one, and still a fight`() {
        val low = nights(Hand.GOOD, Plan.GOOD, 12, 3); val high = nights(Hand.GOOD, Plan.GOOD, 12, 10)
        assertTrue("$low $high", high < low && high >= 4.0)
    }
}
