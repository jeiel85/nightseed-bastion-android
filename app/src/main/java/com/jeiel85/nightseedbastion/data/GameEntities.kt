package com.jeiel85.nightseedbastion.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "account_state")
data class AccountStateEntity(
    @PrimaryKey val id: Int = 1,
    val seedAsh: Int = 0,
    val accountExp: Int = 0,
    val unlockedUpgradesJson: String = "[]", // Stores comma-separated upgrades bought
    val totalRunsCleared: Int = 0,
    val totalLosses: Int = 0
)

@Entity(tableName = "active_run")
data class ActiveRunEntity(
    @PrimaryKey val id: Int = 1,
    val isRunActive: Boolean = false,
    val currentNight: Int = 1,
    val coreMhp: Int = 100,
    val coreHp: Int = 100,
    val moonshards: Int = 60,
    val ember: Int = 20,
    val hope: Int = 50,
    val heroAtkBonus: Float = 1.0f,
    val towerRangeBonus: Float = 0f,
    val placedBuildingsJson: String = "", // Map of Lane+SlotPosition -> BuildingInstance data
    val activeBargainsJson: String = "[]", // List of IDs of bargains accepted
    // Holds the run's phase state as a JSON object (RunPhaseSaveModel: dusk rolled /
    // bargain taken / dawn reward pending). Saves written before v1.0.9 contain "[]",
    // which reads back as "no phase state". Reusing this column keeps the Room schema
    // at version 1, so no migration is involved.
    val runLogJson: String = "[]"
)
