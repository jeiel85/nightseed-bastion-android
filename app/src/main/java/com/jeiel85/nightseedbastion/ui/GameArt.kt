package com.jeiel85.nightseedbastion.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.EnemyType
import com.jeiel85.nightseedbastion.game.Blessing

@get:DrawableRes
val BuildingType.art: Int
    get() = when (this) {
        BuildingType.BASTION_CORE -> R.drawable.nb_icon_core
        BuildingType.MOONWELL -> R.drawable.nb_building_moonwell
        BuildingType.WATCHTOWER -> R.drawable.nb_building_watchtower
        BuildingType.EMBER_BRAZIER -> R.drawable.nb_building_ember_brazier
        BuildingType.THORN_WALL -> R.drawable.nb_building_thorn_wall
        BuildingType.GRAVE_SNARE -> R.drawable.nb_building_grave_snare
        BuildingType.BELL_SHRINE -> R.drawable.nb_building_bell_shrine
    }

@get:DrawableRes
val EnemyType.art: Int
    get() = when (this) {
        EnemyType.HUSKLING -> R.drawable.nb_enemy_huskling
        EnemyType.BONE_RUNNER -> R.drawable.nb_enemy_bone_runner
        EnemyType.LANTERN_EATER -> R.drawable.nb_enemy_lantern_eater
        EnemyType.GRAVE_BRUTE -> R.drawable.nb_enemy_grave_brute
        EnemyType.HEX_ARCHER -> R.drawable.nb_enemy_hex_archer
        EnemyType.NIGHTSEED_HERALD -> R.drawable.nb_enemy_nightseed_herald
    }

@DrawableRes
fun bargainArt(id: String): Int = when (id) {
    "blood_mortar" -> R.drawable.nb_bargain_blood_mortar
    "hungry_walls" -> R.drawable.nb_bargain_hungry_walls
    "ashen_tithe" -> R.drawable.nb_bargain_ashen_tithe
    else -> R.drawable.nb_bargain_lantern_oath
}

@DrawableRes
fun rewardArt(id: String): Int = when (id) {
    "shards_payout" -> R.drawable.nb_reward_shards_payout
    "core_reinforce" -> R.drawable.nb_reward_core_reinforce
    "hero_training" -> R.drawable.nb_reward_hero_training
    else -> R.drawable.nb_reward_tower_extension
}

@get:DrawableRes
val Blessing.art: Int
    get() = when (this) {
        Blessing.EDGE -> R.drawable.nb_blessing_edge
        Blessing.CHARGE -> R.drawable.nb_blessing_charge
        Blessing.SWIFT -> R.drawable.nb_blessing_swift
        Blessing.BURST -> R.drawable.nb_blessing_burst
        Blessing.FROST -> R.drawable.nb_blessing_frost
        Blessing.TWIN -> R.drawable.nb_blessing_twin
        Blessing.LEECH -> R.drawable.nb_blessing_leech
        Blessing.CHAIN -> R.drawable.nb_blessing_chain
        Blessing.RAPID -> R.drawable.nb_blessing_rapid
        Blessing.THORNS -> R.drawable.nb_blessing_thorns
        Blessing.HARVEST -> R.drawable.nb_blessing_harvest
        Blessing.MENDING -> R.drawable.nb_blessing_mending
        Blessing.COMET -> R.drawable.nb_blessing_comet
        Blessing.ECLIPSE -> R.drawable.nb_blessing_eclipse
    }

@get:StringRes
val Blessing.label: Int
    get() = when (this) {
        Blessing.EDGE -> R.string.blessing_edge
        Blessing.CHARGE -> R.string.blessing_charge
        Blessing.SWIFT -> R.string.blessing_swift
        Blessing.BURST -> R.string.blessing_burst
        Blessing.FROST -> R.string.blessing_frost
        Blessing.TWIN -> R.string.blessing_twin
        Blessing.LEECH -> R.string.blessing_leech
        Blessing.CHAIN -> R.string.blessing_chain
        Blessing.RAPID -> R.string.blessing_rapid
        Blessing.THORNS -> R.string.blessing_thorns
        Blessing.HARVEST -> R.string.blessing_harvest
        Blessing.MENDING -> R.string.blessing_mending
        Blessing.COMET -> R.string.blessing_comet
        Blessing.ECLIPSE -> R.string.blessing_eclipse
    }

@get:StringRes
val Blessing.description: Int
    get() = when (this) {
        Blessing.EDGE -> R.string.blessing_edge_desc
        Blessing.CHARGE -> R.string.blessing_charge_desc
        Blessing.SWIFT -> R.string.blessing_swift_desc
        Blessing.BURST -> R.string.blessing_burst_desc
        Blessing.FROST -> R.string.blessing_frost_desc
        Blessing.TWIN -> R.string.blessing_twin_desc
        Blessing.LEECH -> R.string.blessing_leech_desc
        Blessing.CHAIN -> R.string.blessing_chain_desc
        Blessing.RAPID -> R.string.blessing_rapid_desc
        Blessing.THORNS -> R.string.blessing_thorns_desc
        Blessing.HARVEST -> R.string.blessing_harvest_desc
        Blessing.MENDING -> R.string.blessing_mending_desc
        Blessing.COMET -> R.string.blessing_comet_desc
        Blessing.ECLIPSE -> R.string.blessing_eclipse_desc
    }
