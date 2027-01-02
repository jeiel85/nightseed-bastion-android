package com.jeiel85.nightseedbastion

import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.game.Blessings
import com.jeiel85.nightseedbastion.game.Run
import com.jeiel85.nightseedbastion.siege.Kind
import com.jeiel85.nightseedbastion.siege.Siege
import com.jeiel85.nightseedbastion.siege.Spot
import com.jeiel85.nightseedbastion.siege.Wall
import com.jeiel85.nightseedbastion.world.Battlefield
import com.jeiel85.nightseedbastion.world.Hour
import com.jeiel85.nightseedbastion.world.Standing
import com.jeiel85.nightseedbastion.world.View
import kotlin.math.abs

/**
 * Moments of the game that are looked at: by the screen tests, which lay the texts over them, and by tools/desk, which draws
 * the wall behind. The night is the same in both, because it only follows from its seed and from the cuts made here.
 */
object Takes {
    /** One moment: what the wall looks like, and what the night before it waits for. Without [ready] no night is on. */
    class Take(val name: String, val night: Int, val view: View, val hour: Hour, val ready: ((Siege) -> Boolean)? = null, val every: Int = 66, val lift: Float = 0f, val heart: Float = 1f, val kind: Kind? = null, val work: BuildingType? = null)
    val ALL = listOf(
        Take("title", 3, View.TITLE, Hour.NIGHT), Take("day", 4, View.FIELD, Hour.DAY), Take("build", 4, View.FIELD, Hour.DAY, lift = 9f), Take("manage", 4, View.FIELD, Hour.DAY, lift = 2.2f), Take("dusk", 4, View.FIELD, Hour.DUSK),
        Take("night", 5, View.FIELD, Hour.NIGHT, { it.time >= 23.5f && it.charges >= 1f }), Take("bless", 5, View.FIELD, Hour.NIGHT, { it.choices.isNotEmpty() }), Take("herald", 7, View.FIELD, Hour.NIGHT, { s -> s.foes.any { it.kind == Kind.HERALD && it.y > 6.6f } }, every = 48), Take("first", 1, View.FIELD, Hour.NIGHT, { it.time >= 8.9f && it.charges >= 1f }),
        Take("dawn", 4, View.FIELD, Hour.DAWN), Take("won", 7, View.TITLE, Hour.DAWN), Take("lost", 5, View.TITLE, Hour.NIGHT, heart = 0f),
        // For the store page and the introduction: the Herald close under the battlements, seen from the side.
        Take("key", 7, View.TITLE, Hour.NIGHT, { s -> s.foes.any { it.kind == Kind.HERALD && it.y > 8.4f } }, every = 48),
        Take("book-husk", 4, View.EXHIBIT, Hour.NIGHT, kind = Kind.HUSK), Take("book-herald", 4, View.EXHIBIT, Hour.NIGHT, kind = Kind.HERALD), Take("book-tower", 4, View.EXHIBIT, Hour.NIGHT, work = BuildingType.WATCHTOWER),
    )
    operator fun get(name: String) = ALL.first { it.name == name }

    /** Brings the wall to that moment. */
    fun set(field: Battlefield, t: Take) {
        val run = if (t.night == 1) Run(5).apply { build(PlayLane.LEFT, SlotPosition.MID, BuildingType.WATCHTOWER); build(PlayLane.CENTER, SlotPosition.OUTER, BuildingType.THORN_WALL) } else run(t.night)
        field.coreLeft = if (t.view == View.FIELD) run.core / run.coreMax.toFloat() else t.heart; field.build(standing(run), true); field.turnTo(t.hour, 0f); field.lift = t.lift; field.cutTo(t.view)
        if (t.view == View.EXHIBIT) field.exhibit(t.kind, t.work, true)
        if (t.ready != null) run.muster().let { field.begin(it); play(field, it, t) } else if (t.name == "title") { field.idle(); repeat(100) { field.update(1 / 60f) } } else repeat(90) { field.update(1 / 60f) }
    }

    fun run(night: Int, tier: Int = 0, seed: Long = 5): Run = Run(seed, tier).apply {
        this.night = night; shards = 500; hope = 60
        build(PlayLane.LEFT, SlotPosition.OUTER, BuildingType.THORN_WALL); build(PlayLane.LEFT, SlotPosition.MID, BuildingType.EMBER_BRAZIER); build(PlayLane.LEFT, SlotPosition.INNER, BuildingType.WATCHTOWER)
        build(PlayLane.CENTER, SlotPosition.OUTER, BuildingType.EMBER_BRAZIER); build(PlayLane.CENTER, SlotPosition.MID, BuildingType.THORN_WALL)
        build(PlayLane.RIGHT, SlotPosition.MID, BuildingType.WATCHTOWER); build(PlayLane.RIGHT, SlotPosition.INNER, BuildingType.BELL_SHRINE)
        upgrade(PlayLane.LEFT, SlotPosition.INNER)
        blessings = Blessings(listOf("edge", "burst", "weight", "swift"))
        if (night > 5) { shards = 900; for (w in works.values.toList()) repeat(2) { upgrade(w.lane, w.position) }; blessings = Blessings(listOf("edge", "edge", "edge", "burst", "burst", "weight", "weight", "swift", "swift", "charge", "twin")) }
        shards = 95; core = 86; ember = 48
    }
    fun standing(run: Run) = run.works.map { (key, b) -> Standing(key, b.type, Wall.laneX(b.lane), Wall.slotY(b.position), b.level) }

    /** Plays [siege] with a steady hand until the moment of [t] has come, and then cuts once more, so that the blade still shines. */
    fun play(field: Battlefield, siege: Siege, t: Take) {
        var i = 0; val ready = t.ready!!
        while (siege.won == null && !ready(siege) && i < 60 * 120) {
            if (siege.choices.isNotEmpty()) siege.choose(siege.choices.first())
            if (i > 300 && i % t.every == t.every * 30 / 66) swing(siege)
            field.update(1 / 60f); i++
        }
        check(siege.won == null && ready(siege)) { "${t.name} never came" }
        if (siege.choices.isEmpty()) swing(siege)
        repeat(if (siege.choices.isEmpty()) 6 else 60) { field.update(1 / 60f) }
    }

    /** Cuts where the most hang, and rather high up. */
    fun swing(s: Siege) {
        val all = s.foes.filter { it.onWall && !it.dead }
        val x = all.maxByOrNull { a -> all.count { abs(it.middle - a.middle) < .7f && abs(it.x - a.x) < 2f } * 2 + a.y * .2f } ?: return
        s.cut(listOf(Spot(x.x - 2.3f, x.middle - .7f), Spot(x.x, x.middle + .1f), Spot(x.x + 2.1f, x.middle + .55f)))
    }
}
