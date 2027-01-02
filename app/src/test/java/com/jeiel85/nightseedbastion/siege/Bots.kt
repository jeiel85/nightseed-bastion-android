package com.jeiel85.nightseedbastion.siege

import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.game.Run
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

/** How a stand-in player spends the night. */
enum class Hand { NONE, CARELESS, SOME, GOOD }

/** How it spends the day. */
enum class Plan { NONE, CARELESS, SOME, GOOD }

class Result(val won: Boolean, val night: Int, val core: Int, val bestCombo: Int, val bestFall: Int, val seconds: Float, val cuts: Int)

/** Plays a whole run the way a person of a given skill would: with a reaction time, a shaky finger and a habit. */
class Player(private val hand: Hand, private val plan: Plan, seed: Long, private val watch: (Siege) -> Unit = {}) {
    private val random = Random(seed)
    private var wait = 0f
    private var cuts = 0

    fun play(run: Run): Result {
        var combo = 0; var fall = 0; var seconds = 0f
        while (true) {
            day(run); run.openDusk(); dusk(run); if (plan == Plan.GOOD) day(run)
            val siege = run.muster(); wait = 1f
            while (siege.won == null) {
                if (siege.choices.isNotEmpty()) siege.choose(pick(siege))
                act(siege); siege.step(); watch(siege); siege.happenings.clear()
                check(siege.time < 400f) { "night ${run.night} does not end: ${siege.foes.map { "${it.kind} ${it.state} ${it.y}" }}" }
            }
            combo = maxOf(combo, siege.bestCombo); fall = maxOf(fall, siege.bestFall); seconds += siege.time
            if (siege.won == false) return Result(false, run.night, 0, combo, fall, seconds, cuts)
            run.settle(siege)
            if (run.night == Waves.NIGHTS) return Result(true, run.night, run.core, combo, fall, seconds, cuts)
            run.takeDawn(dawn(run))
        }
    }

    // ---- the night -----------------------------------------------------------------------------------------------

    private fun act(s: Siege) {
        wait -= Siege.STEP
        if (wait > 0f || hand == Hand.NONE) return
        val climbing = s.foes.filter { it.onWall && !it.dead }
        when (hand) {
            Hand.CARELESS -> {
                wait = 0.55f + random.nextFloat() * 0.7f
                if (s.charges < 1f || climbing.isEmpty()) return
                val x = (random.nextFloat() - 0.5f) * 8f; val y = 1f + random.nextFloat() * 14f
                stroke(s, x, y, (random.nextFloat() - 0.5f) * 2f, 2.4f + random.nextFloat() * 2f, 0f)
                if (random.nextFloat() < 0.03f) s.sweep()
            }
            Hand.SOME -> {
                wait = 0.9f + random.nextFloat() * 0.6f
                if (climbing.any { it.top > 14.5f } && s.charges < 1f) s.sweep()
                if (climbing.any { it.kind.elite } && s.ember >= s.markCost + s.sweepCost) s.mark()
                val top = climbing.filter { random.nextFloat() < 0.75f }.maxByOrNull { it.y } ?: return
                if (s.charges < 1f) return
                stroke(s, top.x, top.middle, 0f, 3.4f, 0.55f)
            }
            Hand.GOOD -> {
                wait = 0.42f + random.nextFloat() * 0.2f
                val danger = climbing.any { it.top > 13.6f }
                if (climbing.count { it.top > 13f } >= 2 && s.charges < 1f || climbing.size > 11 && s.ember > s.sweepCost + s.markCost) { if (s.sweep()) return }
                if (climbing.any { it.kind.elite && it.y > 3f } && s.ember >= s.markCost && s.mark <= 0f && s.works.any { it.type == BuildingType.WATCHTOWER }) s.mark()
                if (s.charges < 1f) return
                val hex = s.hexes.firstOrNull { !it.back && it.t > 0.35f }
                val best = line(s, climbing)
                if (hex != null && (best == null || best.third < 4f)) { stroke(s, hex.x, hex.y, 0f, 3f, 0.2f); return }
                if (best == null) return
                // Saves the blade for a line that pays, unless it is brimming or something is almost over.
                if (danger || s.charges > s.blessings.maxCharges - 0.6f || best.third > 3.2f) { cuts++; s.cut(shake(listOf(best.first, best.second), 0.18f)) }
            }
            Hand.NONE -> {}
        }
    }

    private fun stroke(s: Siege, x: Float, y: Float, lean: Float, length: Float, error: Float) {
        cuts++
        s.cut(shake(listOf(Spot(x - length / 2, y - lean / 2), Spot(x + length / 2, y + lean / 2)), error))
    }

    private fun shake(path: List<Spot>, error: Float): List<Spot> {
        val dx = (random.nextFloat() + random.nextFloat() - 1f) * error * 2; val dy = (random.nextFloat() + random.nextFloat() - 1f) * error * 2
        return path.map { Spot(it.x + dx, it.y + dy) }
    }

    /** The best straight line through two climbers, by how many it meets, how high they hang and who is below them. */
    private fun line(s: Siege, foes: List<Foe>): Triple<Spot, Spot, Float>? {
        val length = s.blessings.cutLength; var best: Triple<Spot, Spot, Float>? = null
        for (i in foes.indices) for (j in i until foes.size) {
            val a = foes[i]; val b = foes[j]
            var dx = b.x - a.x; var dy = b.middle - a.middle; val d = hypot(dx, dy)
            if (d > length) continue
            if (i == j) { dx = 1f; dy = 0f } else { dx /= d; dy /= d }
            val cx = (a.x + b.x) / 2; val cy = (a.middle + b.middle) / 2
            val path = listOf(Spot(cx - dx * length / 2, cy - dy * length / 2), Spot(cx + dx * length / 2, cy + dy * length / 2))
            var score = 0f
            for (f in foes) {
                if (Siege.reach(path, f.x, f.y + 0.3f, f.y + f.height * 0.9f) > f.halfWidth) continue
                val below = foes.count { it !== f && it.y < f.y - 0.5f && abs(it.x - f.x) < 0.9f }
                score += (if (s.doomed(f)) 1.6f + below * 0.6f * f.mass.coerceAtMost(3f) else 0.35f) + (if (f.top > 13f) 3f else 0f) + if (f.kind == Kind.HERALD) 1.5f else 0f
            }
            if (best == null || score > best.third) best = Triple(path[0], path[1], score)
        }
        return best
    }

    private fun pick(s: Siege): Blessing = if (hand == Hand.GOOD) s.choices.minBy { FAVOURITES.indexOf(it).let { i -> if (i < 0) 99 else i } } else s.choices.random(random)

    // ---- the day -------------------------------------------------------------------------------------------------

    private val slots = PlayLane.entries.flatMap { l -> SlotPosition.entries.map { l to it } }

    private fun day(run: Run) {
        when (plan) {
            Plan.NONE -> if (run.core < run.coreMax * 0.6f) run.repairCore()
            Plan.CARELESS -> repeat(6) {
                val (l, p) = slots.random(random)
                if (run.at(l, p) == null) run.build(l, p, TYPES.random(random)) else if (random.nextBoolean()) run.upgrade(l, p)
            }
            Plan.SOME -> {
                if (run.core < run.coreMax * 0.5f) run.repairCore()
                if (run.night <= 3 && run.works.values.none { it.type == BuildingType.MOONWELL }) run.build(PlayLane.entries.random(random), SlotPosition.INNER, BuildingType.MOONWELL)
                for (l in PlayLane.entries.shuffled(random)) { run.build(l, SlotPosition.MID, BuildingType.WATCHTOWER); if (random.nextBoolean()) run.build(l, SlotPosition.OUTER, BuildingType.THORN_WALL) }
                for (l in PlayLane.entries) run.upgrade(l, SlotPosition.MID)
            }
            Plan.GOOD -> {
                val share = Waves.lanes(run.seed, run.night); val order = PlayLane.entries.sortedByDescending { share[it.ordinal] }
                if (run.core < run.coreMax * 0.45f) run.repairCore()
                // A well first, while it still pays for itself. The last night has no dawn, so it makes room then.
                if (run.night <= 3 && run.works.values.none { it.type == BuildingType.MOONWELL }) run.build(order[2], SlotPosition.INNER, BuildingType.MOONWELL)
                if (run.night == Waves.NIGHTS) run.works.values.filter { it.type == BuildingType.MOONWELL }.forEach { run.demolish(it.lane, it.position) }
                // Where the crowd will come: something to hold it, a tower to wear it down, a light to cut it by.
                for (l in order) { run.build(l, SlotPosition.OUTER, BuildingType.THORN_WALL); if (run.night > 1) run.build(l, SlotPosition.MID, BuildingType.WATCHTOWER) }
                if (run.night > 2) for (l in order) run.build(l, SlotPosition.INNER, BuildingType.EMBER_BRAZIER)
                if (run.night in 2..3) run.works.values.filter { it.type == BuildingType.MOONWELL && it.level < 2 }.forEach { run.upgrade(it.lane, it.position) }
                if (run.night > 2) for (w in run.works.values.toList().sortedBy { it.level }) if (w.type == BuildingType.WATCHTOWER || w.type == BuildingType.EMBER_BRAZIER) run.upgrade(w.lane, w.position)
                if (run.core < run.coreMax * 0.8f) run.repairCore()
            }
        }
    }

    private fun dusk(run: Run) {
        when (plan) {
            Plan.NONE, Plan.SOME -> {}
            Plan.CARELESS -> run.accept(run.duskOffer.random(random))
            Plan.GOOD -> run.duskOffer.firstOrNull { it == "ashen_tithe" && run.night <= 4 }?.let(run::accept)
        }
    }

    private fun dawn(run: Run): String = when (plan) {
        Plan.GOOD, Plan.NONE -> if (run.core < run.coreMax * 0.4f && "core_reinforce" in run.dawnOffer) "core_reinforce" else listOf("hero_training", "shards_payout", "core_reinforce", "tower_extension").first { it in run.dawnOffer }
        else -> run.dawnOffer.random(random)
    }

    companion object {
        private val TYPES = BuildingType.entries.filter { !it.isCore }
        private val FAVOURITES = listOf(Blessing.LANDSLIDE, Blessing.COMET, Blessing.ECLIPSE, Blessing.WEIGHT, Blessing.EDGE, Blessing.REACH, Blessing.BURST, Blessing.SWIFT, Blessing.LEECH, Blessing.TWIN, Blessing.CHARGE, Blessing.FROST, Blessing.CHAIN, Blessing.MENDING, Blessing.RAPID)

        fun runs(hand: Hand, plan: Plan, count: Int, tier: Int = 0, upgrades: Set<String> = emptySet()): List<Result> =
            (1..count).toList().parallelStream().map { i -> Player(hand, plan, i * 77L).play(Run(i * 1013L + 5, tier, upgrades)) }.toList()
    }
}
