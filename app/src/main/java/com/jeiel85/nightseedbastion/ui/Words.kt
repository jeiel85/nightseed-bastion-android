package com.jeiel85.nightseedbastion.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.game.Temper
import com.jeiel85.nightseedbastion.siege.Arrival
import com.jeiel85.nightseedbastion.siege.Kind

/** The words for everything the rules only know by id. */
@get:StringRes val BuildingType.title get() = when (this) {
    BuildingType.BASTION_CORE -> R.string.work_core; BuildingType.MOONWELL -> R.string.work_well; BuildingType.WATCHTOWER -> R.string.work_tower; BuildingType.EMBER_BRAZIER -> R.string.work_brazier
    BuildingType.THORN_WALL -> R.string.work_thorn; BuildingType.GRAVE_SNARE -> R.string.work_snare; BuildingType.BELL_SHRINE -> R.string.work_bell
}
/** What it does, in one line. */
@get:StringRes val BuildingType.does get() = when (this) {
    BuildingType.BASTION_CORE -> R.string.work_core_does; BuildingType.MOONWELL -> R.string.work_well_does; BuildingType.WATCHTOWER -> R.string.work_tower_does; BuildingType.EMBER_BRAZIER -> R.string.work_brazier_does
    BuildingType.THORN_WALL -> R.string.work_thorn_does; BuildingType.GRAVE_SNARE -> R.string.work_snare_does; BuildingType.BELL_SHRINE -> R.string.work_bell_does
}
@get:StringRes val BuildingType.story get() = when (this) {
    BuildingType.BASTION_CORE -> R.string.work_core_story; BuildingType.MOONWELL -> R.string.work_well_story; BuildingType.WATCHTOWER -> R.string.work_tower_story; BuildingType.EMBER_BRAZIER -> R.string.work_brazier_story
    BuildingType.THORN_WALL -> R.string.work_thorn_story; BuildingType.GRAVE_SNARE -> R.string.work_snare_story; BuildingType.BELL_SHRINE -> R.string.work_bell_story
}
@get:DrawableRes val BuildingType.image get() = when (this) {
    BuildingType.BASTION_CORE -> R.drawable.work_core; BuildingType.MOONWELL -> R.drawable.work_well; BuildingType.WATCHTOWER -> R.drawable.work_tower; BuildingType.EMBER_BRAZIER -> R.drawable.work_brazier
    BuildingType.THORN_WALL -> R.drawable.work_thorn; BuildingType.GRAVE_SNARE -> R.drawable.work_snare; BuildingType.BELL_SHRINE -> R.drawable.work_bell
}

@get:StringRes val Kind.title get() = when (this) {
    Kind.HUSK -> R.string.foe_husk; Kind.RUNNER -> R.string.foe_runner; Kind.EATER -> R.string.foe_eater; Kind.BRUTE -> R.string.foe_brute; Kind.ARCHER -> R.string.foe_archer; Kind.HERALD -> R.string.foe_herald
}
@get:StringRes val Kind.story get() = when (this) {
    Kind.HUSK -> R.string.foe_husk_story; Kind.RUNNER -> R.string.foe_runner_story; Kind.EATER -> R.string.foe_eater_story; Kind.BRUTE -> R.string.foe_brute_story; Kind.ARCHER -> R.string.foe_archer_story; Kind.HERALD -> R.string.foe_herald_story
}
@get:DrawableRes val Kind.image get() = when (this) {
    Kind.HUSK -> R.drawable.foe_husk; Kind.RUNNER -> R.drawable.foe_runner; Kind.EATER -> R.drawable.foe_eater; Kind.BRUTE -> R.drawable.foe_brute; Kind.ARCHER -> R.drawable.foe_archer; Kind.HERALD -> R.drawable.foe_herald
}

@get:StringRes val PlayLane.title get() = when (this) { PlayLane.LEFT -> R.string.lane_left; PlayLane.CENTER -> R.string.lane_center; PlayLane.RIGHT -> R.string.lane_right }
/** Which way most of them come tonight. */
@StringRes fun heavy(omen: List<Arrival>): Int = when (PlayLane.entries.maxBy { l -> omen.count { it.lane == l } }) { PlayLane.LEFT -> R.string.heavy_left; PlayLane.CENTER -> R.string.heavy_center; PlayLane.RIGHT -> R.string.heavy_right }
@get:StringRes val SlotPosition.title get() = when (this) { SlotPosition.OUTER -> R.string.slot_low; SlotPosition.MID -> R.string.slot_mid; SlotPosition.INNER -> R.string.slot_high }

@get:StringRes val Blessing.title get() = when (this) {
    Blessing.EDGE -> R.string.bless_edge; Blessing.CHARGE -> R.string.bless_charge; Blessing.SWIFT -> R.string.bless_swift; Blessing.BURST -> R.string.bless_burst; Blessing.FROST -> R.string.bless_frost; Blessing.TWIN -> R.string.bless_twin
    Blessing.LEECH -> R.string.bless_leech; Blessing.CHAIN -> R.string.bless_chain; Blessing.RAPID -> R.string.bless_rapid; Blessing.THORNS -> R.string.bless_thorns; Blessing.HARVEST -> R.string.bless_harvest; Blessing.MENDING -> R.string.bless_mending
    Blessing.COMET -> R.string.bless_comet; Blessing.ECLIPSE -> R.string.bless_eclipse; Blessing.WEIGHT -> R.string.bless_weight; Blessing.REACH -> R.string.bless_reach; Blessing.LANDSLIDE -> R.string.bless_landslide
}
@get:StringRes val Blessing.does get() = when (this) {
    Blessing.EDGE -> R.string.bless_edge_does; Blessing.CHARGE -> R.string.bless_charge_does; Blessing.SWIFT -> R.string.bless_swift_does; Blessing.BURST -> R.string.bless_burst_does; Blessing.FROST -> R.string.bless_frost_does; Blessing.TWIN -> R.string.bless_twin_does
    Blessing.LEECH -> R.string.bless_leech_does; Blessing.CHAIN -> R.string.bless_chain_does; Blessing.RAPID -> R.string.bless_rapid_does; Blessing.THORNS -> R.string.bless_thorns_does; Blessing.HARVEST -> R.string.bless_harvest_does; Blessing.MENDING -> R.string.bless_mending_does
    Blessing.COMET -> R.string.bless_comet_does; Blessing.ECLIPSE -> R.string.bless_eclipse_does; Blessing.WEIGHT -> R.string.bless_weight_does; Blessing.REACH -> R.string.bless_reach_does; Blessing.LANDSLIDE -> R.string.bless_landslide_does
}

/** Name, what it gives, what it takes. */
fun pactWords(id: String): Triple<Int, Int, Int> = when (id) {
    "blood_mortar" -> Triple(R.string.pact_mortar, R.string.pact_mortar_gives, R.string.pact_mortar_takes)
    "hungry_walls" -> Triple(R.string.pact_walls, R.string.pact_walls_gives, R.string.pact_walls_takes)
    "lantern_oath" -> Triple(R.string.pact_oath, R.string.pact_oath_gives, R.string.pact_oath_takes)
    else -> Triple(R.string.pact_tithe, R.string.pact_tithe_gives, R.string.pact_tithe_takes)
}
fun rewardWords(id: String): Pair<Int, Int> = when (id) {
    "core_reinforce" -> R.string.reward_core to R.string.reward_core_does
    "hero_training" -> R.string.reward_edge to R.string.reward_edge_does
    "tower_extension" -> R.string.reward_reach to R.string.reward_reach_does
    else -> R.string.reward_shards to R.string.reward_shards_does
}
fun temperWords(t: Temper): Pair<Int, Int> = when (t) { Temper.CORE -> R.string.temper_core to R.string.temper_core_does; Temper.SHARDS -> R.string.temper_shards to R.string.temper_shards_does; Temper.EDGE -> R.string.temper_edge to R.string.temper_edge_does }
