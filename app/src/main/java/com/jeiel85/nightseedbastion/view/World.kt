package com.jeiel85.nightseedbastion.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.siege.Happening
import com.jeiel85.nightseedbastion.siege.Kind
import com.jeiel85.nightseedbastion.siege.Siege
import com.jeiel85.nightseedbastion.siege.State
import com.jeiel85.nightseedbastion.world.Hour
import com.jeiel85.nightseedbastion.world.Standing
import com.jeiel85.nightseedbastion.world.View

/** What the screen needs to know of the night at one moment. Taken where the night is counted, read where it is written out. */
class Glance(s: Siege, val places: FloatArray) {
    val of = s
    val charges = s.charges; val maxCharges = s.blessings.maxCharges
    val combo = s.combo; val left = s.left; val shade = s.shade
    val core = s.core; val coreMax = s.coreMax; val ember = s.ember
    val moonlight = s.moonlight; val moonlightNeeded = s.moonlightNeeded
    val sweepCost = s.sweepCost; val markCost = s.markCost; val mark = s.mark; val lantern = s.lantern
    val canMark = s.foes.any { it.kind.elite && it.onWall }
    val choices: List<Blessing> = s.choices; val held = s.blessings.held()
    val won = s.won
    /** What is left of the Herald, or null while it is not here. */
    val herald = s.foes.firstOrNull { it.kind == Kind.HERALD && it.state != State.COMING }?.let { (it.hp / it.maxHp).coerceIn(0f, 1f) }
}

/** The wall behind every screen. One picture that is never closed: day turns into night on it. */
interface World {
    /** Whether the first picture is there. */
    val ready: Boolean
    /** Tonight, while a night is on. */
    val glance: Glance?
    /** Where the nine places and the core are: see Battlefield.places. */
    val places: FloatArray
    var tell: (Happening) -> Unit
    /** Stops the night, but not the fire and the mist. */
    var paused: Boolean
    /** No shaking and no held breath. */
    var calm: Boolean
    /** How far the picture is dark behind a menu, 0 to 1. */
    var dim: Float
    /** How far the picture is pushed up to clear the lower part of the screen, in metres. */
    var lift: Float

    fun look(view: View, hour: Hour, seconds: Float)
    fun build(all: List<Standing>, sudden: Boolean)
    fun core(share: Float)
    fun begin(siege: Siege)
    fun end()
    /** Lets the game play itself behind the title. */
    fun idle()
    fun exhibit(kind: Kind?, work: BuildingType?, known: Boolean)
    /** A finger on the glass, 0 to 1 from the top left. */
    fun finger(x: Float, y: Float, first: Boolean)
    fun lift()
    fun drop()
    fun sweep()
    fun mark()
    fun choose(b: Blessing)
    fun resume()
    fun pause()
    @Composable fun Picture(modifier: Modifier)
}
