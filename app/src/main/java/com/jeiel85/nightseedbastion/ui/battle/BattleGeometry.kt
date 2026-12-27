package com.jeiel85.nightseedbastion.ui.battle

import com.jeiel85.nightseedbastion.data.PlayLane

/**
 * One mapping between the simulation and the painted battlefield, as fractions of the arena.
 *
 * The simulation runs on a logical grid: x 170 / 350 / 530 are the lanes and y is `8 * progress`
 * (progress 0 = forest edge, 100 = core). Enemies, buildings, projectiles, the Warden, taps and
 * floating texts all go through here, so what touches in the rules also touches on screen.
 */
object BattleGeometry {
    /** Road centres in the painted field (`nb_field_*`). */
    private const val CENTER = 0.5f
    private const val LANE_STEP = 0.255f

    private const val LOGICAL_CENTER = 350f
    private const val LOGICAL_LANE_STEP = 180f
    private const val LOGICAL_PER_PROGRESS = 8f

    private const val TOP = 0.06f
    private const val BOTTOM = 0.85f

    fun laneX(lane: PlayLane): Float = when (lane) {
        PlayLane.LEFT -> CENTER - LANE_STEP
        PlayLane.CENTER -> CENTER
        PlayLane.RIGHT -> CENTER + LANE_STEP
    }

    fun x(logicalX: Float): Float = CENTER + (logicalX - LOGICAL_CENTER) * LANE_STEP / LOGICAL_LANE_STEP

    fun y(logicalY: Float): Float = yOfProgress(logicalY / LOGICAL_PER_PROGRESS)

    fun yOfProgress(progress: Float): Float = TOP + (BOTTOM - TOP) * progress / 100f

    fun logicalX(x: Float): Float = LOGICAL_CENTER + (x - CENTER) * LOGICAL_LANE_STEP / LANE_STEP

    fun logicalY(y: Float): Float = (y - TOP) / (BOTTOM - TOP) * 100f * LOGICAL_PER_PROGRESS
}
