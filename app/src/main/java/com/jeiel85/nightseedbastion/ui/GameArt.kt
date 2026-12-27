package com.jeiel85.nightseedbastion.ui

import androidx.annotation.DrawableRes
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.EnemyType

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
