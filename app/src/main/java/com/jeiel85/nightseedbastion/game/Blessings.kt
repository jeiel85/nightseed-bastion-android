package com.jeiel85.nightseedbastion.game

import kotlin.random.Random

/** A power picked during the night and kept for the rest of the run. Its id is stored in saves. */
enum class Blessing(val id: String, val maxStack: Int, val needs: List<String> = emptyList()) {
    EDGE("edge", 3),
    CHARGE("charge", 2),
    SWIFT("swift", 3),
    BURST("burst", 3),
    FROST("frost", 2),
    TWIN("twin", 2),
    LEECH("leech", 2),
    CHAIN("chain", 2),
    RAPID("rapid", 3),
    THORNS("thorns", 2),
    HARVEST("harvest", 2),
    MENDING("mending", 2),

    /** Fusions: offered once both parts are held. */
    COMET("comet", 1, listOf("burst", "frost")),
    ECLIPSE("eclipse", 1, listOf("twin", "edge"));

    val isFusion: Boolean get() = needs.isNotEmpty()

    companion object {
        fun fromId(id: String): Blessing? = entries.find { it.id == id }
    }
}

/** What the Warden holds, and every number that follows from it. */
class Blessings(ids: List<String> = emptyList()) {
    private val stacks = HashMap<Blessing, Int>()

    init { ids.mapNotNull(Blessing::fromId).forEach(::add) }

    operator fun get(b: Blessing): Int = stacks[b] ?: 0

    fun add(b: Blessing) { stacks[b] = (get(b) + 1).coerceAtMost(b.maxStack) }

    fun toIds(): List<String> = Blessing.entries.flatMap { b -> List(get(b)) { b.id } }

    fun held(): List<Pair<Blessing, Int>> = Blessing.entries.filter { get(it) > 0 }.map { it to get(it) }

    val maxCharges: Int get() = 3 + get(Blessing.CHARGE)
    val chargePerTick: Float get() = (1f + 0.25f * get(Blessing.SWIFT)) / 50f
    val slashDamage: Float get() = 23f * (1f + 0.25f * get(Blessing.EDGE))
    val slashStunTicks: Int get() = 18 * get(Blessing.FROST)
    /** Share of the slash repeated by the afterimage; 0 without it. */
    val echo: Float get() = 0.4f * get(Blessing.TWIN)
    val burstDamage: Int get() = if (get(Blessing.BURST) == 0) 0 else 12 + 12 * get(Blessing.BURST) + 20 * get(Blessing.COMET)
    val burstRadius: Float get() = 95f + 65f * get(Blessing.COMET)
    val healPerKill: Float get() = 1.5f * get(Blessing.LEECH)
    val boltJumps: Int get() = get(Blessing.CHAIN)
    fun towerReload(base: Int): Int = maxOf(5, (base * (1f - 0.15f * get(Blessing.RAPID))).toInt())
    val wallThorns: Int get() = 10 * get(Blessing.THORNS)
    val extraShardChance: Float get() = 0.25f * get(Blessing.HARVEST)
    val coreHealPerSurge: Int get() = 2 * get(Blessing.MENDING)
    /** Hits in a row between two surges. */
    val surgeEvery: Int get() = if (get(Blessing.ECLIPSE) > 0) 15 else 25

    /** Three different choices. A fusion that has just become possible always shows up. */
    fun roll(random: Random, count: Int = 3): List<Blessing> {
        val open = Blessing.entries.filter { b ->
            get(b) < b.maxStack && b.needs.all { need -> get(Blessing.fromId(need)!!) > 0 }
        }
        val (fusions, plain) = open.partition { it.isFusion }
        return (fusions.shuffled(random).take(1) + plain.shuffled(random)).take(count)
    }
}

/** Damage grows with the streak and tops out at double. */
fun comboMultiplier(combo: Int): Float = 1f + (combo * 0.02f).coerceAtMost(1f)

/** Moonlight needed for the next blessing after [taken] of them this run. */
fun moonlightFor(taken: Int): Int = 18 + taken * 14

/** Distance from point p to the segment a-b, all in the battle's logical units. */
fun distanceToPath(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val dx = bx - ax
    val dy = by - ay
    val len2 = dx * dx + dy * dy
    val t = if (len2 == 0f) 0f else (((px - ax) * dx + (py - ay) * dy) / len2).coerceIn(0f, 1f)
    return kotlin.math.hypot(px - (ax + dx * t), py - (ay + dy * t))
}

/** Something the screen and the speaker should react to. Never read back by the rules. */
sealed interface BattleEvent {
    data class Slash(val fromX: Float, val fromY: Float, val toX: Float, val toY: Float, val hits: Int, val echo: Boolean) : BattleEvent
    data class Burst(val x: Float, val y: Float, val radius: Float) : BattleEvent
    data class Surge(val combo: Int) : BattleEvent
    data class Slain(val count: Int, val big: Boolean) : BattleEvent
    data class Strike(val x: Float, val y: Float, val radius: Float, val hitHero: Boolean) : BattleEvent
    data class Zap(val fromX: Float, val fromY: Float, val toX: Float, val toY: Float) : BattleEvent
    data object Bolt : BattleEvent
    data object NoCharge : BattleEvent
    data object CoreHit : BattleEvent
    data object HeroHit : BattleEvent
    data object WallBroken : BattleEvent
    data object BlessingReady : BattleEvent
    data object ChampionArrives : BattleEvent
}

/** Ground that is about to be struck: leave it before [ticksLeft] runs out. */
data class DangerZone(val x: Float, val y: Float, val radius: Float, val ticksLeft: Int, val totalTicks: Int, val damage: Int)
