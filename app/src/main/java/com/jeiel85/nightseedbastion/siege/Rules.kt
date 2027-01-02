package com.jeiel85.nightseedbastion.siege

import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.EnemyType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition

/**
 * The wall, in metres: x runs from the left edge of the play field to the right with 0 in the middle,
 * y from the foot of the wall up to the parapet. Saves still speak of lanes and slots; this is where those stand.
 */
object Wall {
    const val HEIGHT = 16f
    const val HALF_WIDTH = 4.75f
    const val LANE_STEP = 3.15f
    /** Half the width of a bay between two buttresses. */
    const val BAY = 1.3f

    fun laneX(lane: PlayLane): Float = (lane.ordinal - 1) * LANE_STEP
    fun laneOf(x: Float): PlayLane = PlayLane.entries[((x / LANE_STEP) + 1.5f).toInt().coerceIn(0, 2)]
    fun slotY(pos: SlotPosition): Float = when (pos) {
        SlotPosition.OUTER -> 4.6f
        SlotPosition.MID -> 7.9f
        SlotPosition.INNER -> 11.2f
    }
}

/** How each kind of husk climbs. Health and damage stay in [EnemyType], which the codex also reads. */
enum class Kind(
    val type: EnemyType,
    /** Metres climbed per second. */
    val climb: Float,
    /** What it takes to tear it off the wall. */
    val grip: Float,
    val mass: Float,
    val halfWidth: Float,
    val height: Float,
) {
    HUSK(EnemyType.HUSKLING, 1.25f, 1f, 1f, 0.50f, 2.1f),
    RUNNER(EnemyType.BONE_RUNNER, 2.1f, 0.8f, 0.7f, 0.46f, 1.75f),
    EATER(EnemyType.LANTERN_EATER, 1.05f, 2f, 1.8f, 0.64f, 2.25f),
    BRUTE(EnemyType.GRAVE_BRUTE, 0.72f, 4.2f, 4.5f, 1.0f, 3.1f),
    ARCHER(EnemyType.HEX_ARCHER, 1.0f, 1.2f, 1f, 0.50f, 2.35f),
    HERALD(EnemyType.NIGHTSEED_HERALD, 0.42f, 14f, 14f, 1.7f, 6.2f);

    val elite get() = type.isElite

    companion object { fun of(type: EnemyType): Kind = entries.first { it.type == type } }
}

/** A point on the wall. */
data class Spot(val x: Float, val y: Float)

/** One husk of tonight's wave, decided before the night starts. */
data class Arrival(val at: Float, val kind: Kind, val lane: PlayLane, val offset: Float, val champion: Boolean = false)

/** Something the screen and the speaker should react to. Never read back by the rules. */
sealed interface Happening {
    data class Cut(val path: List<Spot>, val hits: Int, val kills: Int, val echo: Boolean) : Happening
    data class Struck(val foe: Int, val x: Float, val y: Float, val torn: Boolean, val dead: Boolean) : Happening
    /** A falling body hit one below it. [links] counts the fall so far. */
    data class Knock(val x: Float, val y: Float, val links: Int, val mass: Float) : Happening
    data class Landed(val x: Float, val mass: Float, val speed: Float, val dead: Boolean) : Happening
    data class Slain(val x: Float, val y: Float, val kind: Kind, val champion: Boolean) : Happening
    data class Burst(val x: Float, val y: Float, val radius: Float) : Happening
    data class Eclipse(val combo: Int) : Happening
    data object Sweep : Happening
    data object Mark : Happening
    data class Bolt(val fromX: Float, val fromY: Float, val toX: Float, val toY: Float, val jump: Boolean) : Happening
    data class HexDrawn(val x: Float, val y: Float) : Happening
    data class HexCut(val x: Float, val y: Float) : Happening
    data class HexHit(val x: Float, val y: Float, val core: Boolean) : Happening
    data class WorkHit(val key: String, val left: Float) : Happening
    data class WorkLost(val key: String, val type: BuildingType) : Happening
    data class Snare(val x: Float, val y: Float, val held: Int) : Happening
    data object BellRings : Happening
    data class CoreHit(val x: Float, val damage: Int) : Happening
    data object LastLantern : Happening
    data object NoCharge : Happening
    data class ArmCut(val left: Boolean, val both: Boolean) : Happening
    data class Arrives(val kind: Kind, val champion: Boolean) : Happening
    data object BlessingReady : Happening
    data class Over(val won: Boolean) : Happening
}
