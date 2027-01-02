package desk

import com.jeiel85.nightseedbastion.siege.Hand
import com.jeiel85.nightseedbastion.siege.Plan
import com.jeiel85.nightseedbastion.siege.Player

/** Prints how far stand-in players of different skill come: the answer to "does building matter, does cutting matter". */
fun main(args: Array<String>) {
    val count = args.getOrNull(0)?.toInt() ?: 60
    val tiers = args.getOrNull(1)?.split(",")?.map { it.toInt() } ?: listOf(0)
    val pairs = listOf(
        Hand.CARELESS to Plan.CARELESS, Hand.SOME to Plan.SOME, Hand.GOOD to Plan.GOOD,
        Hand.GOOD to Plan.NONE, Hand.NONE to Plan.GOOD, Hand.SOME to Plan.GOOD, Hand.GOOD to Plan.SOME, Hand.CARELESS to Plan.GOOD, Hand.GOOD to Plan.CARELESS,
    )
    println("%-9s %-9s %4s %6s %6s %-28s %6s %6s %6s".format("cut", "build", "tier", "wins", "night", "lost on night 1..7", "combo", "fall", "sec/n"))
    for (tier in tiers) for ((hand, plan) in pairs) {
        if (tier > 0 && hand != Hand.GOOD) continue
        val r = Player.runs(hand, plan, count, tier)
        val lost = (1..7).joinToString(" ") { n -> "%3d".format(r.count { !it.won && it.night == n }) }
        println("%-9s %-9s %4d %5d%% %6.2f %-28s %6.1f %6.1f %6.1f".format(hand, plan, tier, r.count { it.won } * 100 / r.size,
            r.map { if (it.won) 8 else it.night }.average(), lost, r.map { it.bestCombo }.average(), r.map { it.bestFall }.average(), r.map { it.seconds / it.night }.average()))
    }
}
