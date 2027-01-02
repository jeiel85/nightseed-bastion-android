package com.jeiel85.nightseedbastion.game

import com.jeiel85.nightseedbastion.data.BuildingInstance
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.siege.Muster
import com.jeiel85.nightseedbastion.siege.Siege
import com.jeiel85.nightseedbastion.siege.Waves
import com.jeiel85.nightseedbastion.siege.Work
import kotlin.random.Random

/**
 * One run of seven nights outside of the battle itself: what stands on the wall, what it cost, what dusk and dawn
 * offered. Knows nothing of Android, of the database or of the screen, so the bots and the tests play it as it is.
 */
class Run(val seed: Long, val tier: Int = 0, upgrades: Set<String> = emptySet()) {
    var night = 1
    var coreMax = 100 + if ("core_mhp" in upgrades) 20 else 0
    var core = coreMax
    var shards = 60 + if ("starting_shards" in upgrades) 20 else 0
    var ember = 20
    var hope = 50
    var might = 1f + if ("hero_atk" in upgrades) 0.25f else 0f
    /** In the units saves have always used; see [REACH_TO_METRES]. */
    var towerRangeBonus = 0f
    val works = LinkedHashMap<String, BuildingInstance>()
    val pacts = ArrayList<String>()
    var blessings = Blessings()

    var duskNight = -1
    var duskOffer: List<String> = emptyList()
    var pactTaken = false
    var dawnPending = false
    var dawnOffer: List<String> = emptyList()
    var dawnRerolled = false
    var nightRetried = false

    private fun chance(salt: Int) = Random(seed * 131 + night * 1009L + salt)

    fun at(lane: PlayLane, slot: SlotPosition): BuildingInstance? = works[key(lane, slot)]

    fun build(lane: PlayLane, slot: SlotPosition, type: BuildingType): Boolean {
        val key = key(lane, slot)
        if (type.isCore || key in works || shards < type.cost) return false
        shards -= type.cost
        works[key] = BuildingInstance("$key-$night-${works.size}", type, lane, slot)
        return true
    }

    fun upgrade(lane: PlayLane, slot: SlotPosition): Boolean {
        val key = key(lane, slot)
        val old = works[key] ?: return false
        if (old.level >= old.type.maxLevel || shards < old.getUpgradeCost()) return false
        shards -= old.getUpgradeCost()
        val better = old.copy(level = old.level + 1)
        better.maxHp = better.getUpgradeHp(); better.currentHp = better.maxHp
        works[key] = better
        return true
    }

    fun demolish(lane: PlayLane, slot: SlotPosition): Boolean {
        val old = works.remove(key(lane, slot)) ?: return false
        shards += old.type.cost / 2
        return true
    }

    fun repairCore(): Boolean {
        if (core >= coreMax || shards < REPAIR_COST) return false
        shards -= REPAIR_COST; core = minOf(coreMax, core + REPAIR)
        return true
    }

    /** The pacts on offer are drawn once a night, so leaving dusk and coming back shows the same ones. */
    fun openDusk() {
        if (duskNight == night) return
        duskNight = night; pactTaken = false
        // A pact that lasts is not offered twice. The tithe is a single trade, so it can come back.
        duskOffer = PACTS.filter { it == TITHE || it !in pacts }.shuffled(chance(1)).take(2)
    }

    fun accept(pact: String): Boolean {
        if (pactTaken || pact !in duskOffer) return false
        pactTaken = true
        if (pact !in pacts) pacts += pact
        when (pact) {
            "blood_mortar" -> { coreMax = maxOf(20, coreMax - 15); core = minOf(core, coreMax) }
            TITHE -> { shards += 50; hope = maxOf(0, hope - 15) }
        }
        return true
    }

    fun omen() = Waves.wave(seed, night, "lantern_oath" in pacts)

    fun muster(): Siege = Siege(
        Muster(
            seed, night, tier,
            works.map { (key, b) -> Work(key, b.type, b.lane, b.position, b.level, b.maxHp.toFloat()) },
            Blessings(blessings.toIds()), pacts.toSet(), core, coreMax, ember, might, towerRangeBonus * REACH_TO_METRES,
        )
    )

    /** Takes over what the night left behind. What survived on the wall is whole again by dawn. */
    fun settle(siege: Siege) {
        core = siege.core; ember = siege.ember.toInt(); shards += siege.shards
        blessings = siege.blessings
        works.keys.retainAll(siege.works.map { it.key }.toSet())
        for (b in works.values) b.currentHp = b.maxHp
        if (!siege.coreTouched) hope = minOf(100, hope + 10)
        if (night < Waves.NIGHTS) expectDawn(emptyList(), false)
    }

    /** The night is won and its reward still to be chosen. Without [offer] three are drawn. */
    fun expectDawn(offer: List<String>, rerolled: Boolean) {
        dawnPending = true; dawnRerolled = rerolled; dawnOffer = offer.ifEmpty { REWARDS.shuffled(chance(2)).take(3) }
    }

    /** Draws dawn again. The one that was not on offer is always among them. */
    fun rerollDawn(): Boolean {
        if (!dawnPending || dawnRerolled) return false
        dawnRerolled = true
        dawnOffer = (REWARDS.filter { it !in dawnOffer } + dawnOffer.shuffled(chance(3))).take(3).shuffled(chance(4))
        return true
    }

    fun dawnIncome(): Int = 20 + works.values.filter { it.type == BuildingType.MOONWELL }.sumOf { 20 * it.level } + (hope - 50) / 2

    fun takeDawn(reward: String): Boolean {
        if (!dawnPending || reward !in dawnOffer) return false
        dawnPending = false
        when (reward) {
            "shards_payout" -> shards += 45
            "core_reinforce" -> { coreMax += 20; core = coreMax }
            "hero_training" -> might += 0.20f
            "tower_extension" -> towerRangeBonus += 15f
        }
        shards = maxOf(0, shards + dawnIncome())
        night++
        return true
    }

    companion object {
        const val REPAIR_COST = 25
        const val REPAIR = 40
        const val MAX_TIER = 10
        /** Saves hold tower reach in hundredths of the old 7-unit field. */
        const val REACH_TO_METRES = 0.045f
        private const val TITHE = "ashen_tithe"
        val PACTS = listOf("blood_mortar", "hungry_walls", TITHE, "lantern_oath")
        val REWARDS = listOf("shards_payout", "core_reinforce", "hero_training", "tower_extension")

        fun key(lane: PlayLane, slot: SlotPosition) = "${lane.name}_${slot.name}"

        fun ashFor(base: Int, tier: Int): Int = base + base * tier / 4
        const val WIN_ASH = 80
        const val WIN_EXP = 150
        fun lossAsh(night: Int) = night * 6
        fun lossExp(night: Int) = night * 20
    }
}
