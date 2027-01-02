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
    ECLIPSE("eclipse", 1, listOf("twin", "edge")),

    /** Since 2.0.0. New ones go to the end. */
    WEIGHT("weight", 3),
    REACH("reach", 2),
    LANDSLIDE("landslide", 1, listOf("weight", "reach"));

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
    /** Cuts regained per second. */
    val chargeRate: Float get() = 0.36f * (1f + 0.25f * get(Blessing.SWIFT))
    val chargePerKill: Float get() = 0.1f + 0.06f * get(Blessing.LEECH)
    val cutDamage: Float get() = 12f * (1f + 0.25f * get(Blessing.EDGE))
    val cutLength: Float get() = 4.4f * (1f + 0.2f * get(Blessing.REACH) + 0.2f * get(Blessing.LANDSLIDE))
    val frostSeconds: Float get() = 0.9f * get(Blessing.FROST)
    /** Share of the cut repeated by the afterimage; 0 without it. */
    val echo: Float get() = 0.4f * get(Blessing.TWIN)
    val burstDamage: Float get() = if (get(Blessing.BURST) == 0) 0f else 10f + 12f * get(Blessing.BURST) + 20f * get(Blessing.COMET)
    val burstRadius: Float get() = 1.25f + 0.8f * get(Blessing.COMET)
    val boltJumps: Int get() = get(Blessing.CHAIN)
    fun towerReload(base: Float): Float = base * (1f - 0.15f * get(Blessing.RAPID))
    val wallThorns: Float get() = 10f * get(Blessing.THORNS)
    val extraShardChance: Float get() = 0.15f * get(Blessing.HARVEST)
    val coreHealPerEclipse: Int get() = 3 * get(Blessing.MENDING)
    /** Links from one eclipse to the next. */
    val eclipseEvery: Int get() = if (get(Blessing.ECLIPSE) > 0) 38 else 60
    /** How hard a falling body strikes those below it. */
    val fallForce: Float get() = 1f + 0.3f * get(Blessing.WEIGHT) + 0.6f * get(Blessing.LANDSLIDE)

    /** Three different choices. A fusion that has just become possible always shows up. */
    fun roll(random: Random, count: Int = 3): List<Blessing> {
        val open = Blessing.entries.filter { b ->
            get(b) < b.maxStack && b.needs.all { need -> get(Blessing.fromId(need)!!) > 0 }
        }
        val (fusions, plain) = open.partition { it.isFusion }
        return (fusions.shuffled(random).take(1) + plain.shuffled(random)).take(count)
    }
}

/** Damage grows with the streak and tops out at half again. */
fun comboMultiplier(combo: Int): Float = 1f + (combo * 0.01f).coerceAtMost(0.5f)

/** Moonlight needed for the next blessing after [taken] of them this run. */
fun moonlightFor(taken: Int): Int = 34 + taken * 16
