package com.jeiel85.nightseedbastion.world

import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.siege.Foe
import com.jeiel85.nightseedbastion.siege.Happening
import com.jeiel85.nightseedbastion.siege.Kind
import com.jeiel85.nightseedbastion.siege.Muster
import com.jeiel85.nightseedbastion.siege.Siege
import com.jeiel85.nightseedbastion.siege.Spot
import com.jeiel85.nightseedbastion.siege.State
import com.jeiel85.nightseedbastion.siege.Wall
import com.jeiel85.nightseedbastion.siege.Work
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The hours the wall can be seen at. */
enum class Hour(val mood: Mood) { DAY(Mood.DAY), DUSK(Mood.DUSK), NIGHT(Mood.NIGHT), DAWN(Mood.DAWN) }

/** From where the wall is looked at. */
enum class View { FIELD, TITLE, EXHIBIT }

/** Something built, as the day sees it: no health yet, only what stands where. */
class Standing(val key: String, val type: BuildingType, val x: Float, val y: Float, val level: Int)

/** Turns what the rules say into what is seen. It also keeps the clock, because a great blow makes time itself hold its breath. */
class Battlefield(gl: Gl, private val source: Source) {
    val stage = Stage(gl, source); val scene = Scene(); private val m = scene.motes
    private val figures = HashMap<String, Figure>()
    private fun figure(name: String) = figures.getOrPut(name) { Figure(name, source.open("$name.fig")) }

    var siege: Siege? = null; private set
    private val actors = HashMap<Int, Actor>(); private val works = HashMap<String, Cast>(); private val standing = HashMap<String, Standing>()
    private val core = Cast(figure("core")).also { it.stand(0f, 18.55f, -4.9f, 0.98f); it.seed.set(1.5f, 0.045f, 0.10f); it.shadow = false; it.grain = 0.6f }
    private val arch = Cast(figure("arch")).also { it.stand(0f, 16.2f, -4.3f, 1.0f); it.shadow = false; it.grain = 0.6f }
    private val warden = Warden(figure("warden"))
    /** Black briars close to the eye, which frame the foot of the picture. */
    private val briarL = Cast(figure("briar")).also { it.stand(-3.1f, -0.55f, 12f, 1.5f, 0.15f); it.shadow = false; it.tint.set(0.35f, 0.35f, 0.4f) }
    private val briarR = Cast(figure("briar")).also { it.stand(3.2f, -0.65f, 12.4f, 1.6f, PI.toFloat() + 0.3f); it.shadow = false; it.tint.set(0.35f, 0.35f, 0.4f) }

    private var from = Hour.NIGHT; private var hour = Hour.NIGHT; private var turning = 1f; private var turnFor = 1f
    var view = View.FIELD
    /** How far the picture is pushed up, in metres, to clear the lower part of the screen for a sheet. */
    var lift = 0f
    /** Stops the rules but not the fire and the mist. */
    var paused = false
    var calm = false
    var coreLeft = 1f
    private var slow = 0f; private var slowTo = 1f; private var owed = 0f
    private var trauma = 0f; private val nudge = Vec(); private var coreHurt = 0f
    private val cutLight = FloatArray(2); private var cutNext = 0
    private var wave = -1f; private var waveStrong = 0f
    private class Soul(var x: Float, var y: Float, var z: Float, val bend: Float, val speed: Float, val great: Boolean) { var t = 0f; val x0 = x; val y0 = y }
    private val souls = ArrayList<Soul>()
    /** Handed on to the sounds and to the numbers on the screen. */
    val told = ArrayDeque<Happening>()

    /** While nobody plays, the game plays itself behind the title. */
    private var demo: Siege? = null; private var demoWait = 0f; private var demoWorks: List<Standing> = emptyList()
    /** What the archive shows: one husk, or one thing that is built. */
    private var shown: Actor? = null; private var shownWork: BuildingType? = null; private var shownTall = 2f

    fun turnTo(h: Hour, seconds: Float) { if (h == hour) return; from = if (turning >= 1f) hour else from; hour = h; turning = if (seconds <= 0f) 1f else 0f; turnFor = max(seconds, 0.01f) }

    /** What stands on the wall by day. */
    fun build(all: List<Standing>, sudden: Boolean) {
        demoWorks = all; val keys = all.map { it.key }.toSet(); works.keys.retainAll(keys); standing.keys.retainAll(keys)
        for (w in all) { val old = standing[w.key]; if (old != null && old.type == w.type && old.level == w.level) continue
            place(w.key, w.type, w.x, w.y, w.level); standing[w.key] = w; if (!sudden) { dust(w.x, w.y, 0.6f, 14, 0.9f); trauma = max(trauma, 0.22f) } }
    }
    private fun place(key: String, type: BuildingType, x: Float, y: Float, level: Int) {
        val name = FIGURES[type] ?: return; val c = Cast(figure(name)); c.stand(x, y, 0.10f, 1f + 0.06f * (level - 1)); c.own = x * 0.13f + y * 0.07f
        when (type) { BuildingType.EMBER_BRAZIER -> c.seed.set(2.4f, 0.75f, 0.13f); BuildingType.WATCHTOWER, BuildingType.MOONWELL -> c.seed.set(0.85f, 1.35f, 1.9f); else -> c.seed.set(1.5f, 0.06f, 0.12f) }
        c.beat = 0.6f + 0.25f * level; works[key] = c
    }

    fun begin(s: Siege) {
        siege = s; demo = null; actors.clear(); souls.clear(); scene.blades.clear(); scene.scars.clear(); scene.wipeScars = true; works.clear(); standing.clear(); owed = 0f; slow = 0f; wave = -1f; told.clear()
        for (w in s.works) { place(w.key, w.type, w.x, w.y, w.level); standing[w.key] = Standing(w.key, w.type, w.x, w.y, w.level) }
    }
    fun end() { siege = null; actors.clear(); souls.clear() }

    /** Lets the night run by itself over what the player has built so far. */
    fun idle() {
        val built = demoWorks; val s = Siege(Muster(DEMO_SEED + (scene.time * 10).toLong(), 3, works = built.filter { it.type != BuildingType.BELL_SHRINE }.map { w -> Work(w.key, w.type, Wall.laneOf(w.x), SlotPosition.entries.first { Wall.slotY(it) == w.y }, w.level, 9999f) }, core = 9999, coreMax = 9999, might = 5f))
        begin(s); demo = s; demoWorks = built; demoWait = 1.2f; repeat(60 * 15) { s.step(); s.happenings.clear() }
    }
    private fun playItself(s: Siege, dt: Float) {
        demoWait -= dt; if (demoWait > 0f) return
        if (s.choices.isNotEmpty()) s.choose(s.choices.first())
        val f = s.foes.filter { it.onWall && !it.dead && it.y > 11f }.maxByOrNull { it.y }; if (s.won != null) { idle(); return }; if (f == null) return
        demoWait = 1.5f + m.rnd(0f, 1.6f); val q = if (m.rnd(0f, 1f) < 0.5f) 1f else -1f; s.cut(listOf(Spot(f.x - 2f * q, f.middle - 0.9f), Spot(f.x, f.middle), Spot(f.x + 2f * q, f.middle + 0.7f)))
    }

    /** Shows one thing from near by; null for both goes back to the wall. */
    fun exhibit(kind: Kind?, work: BuildingType?, known: Boolean) {
        shown = null; shownWork = null; works.remove(SHOWN); standing.remove(SHOWN)
        if (kind != null) shown = Actor(Foe(41, kind, false, PlayLane.CENTER, 0f, 30f, 1f).also { it.state = State.CLIMBING; it.y = 8f }, figure(Actor.FIGURES.getValue(kind))).also { a -> shownTall = a.foe.height * 1.9f + 0.6f; colour(a); if (!known) hide(a.cast) }
        if (work != null && work != BuildingType.BASTION_CORE) { shownWork = work; place(SHOWN, work, 0f, 8.1f, 1); standing[SHOWN] = Standing(SHOWN, work, 0f, 8.1f, 1); shownTall = 5.4f; if (!known) works[SHOWN]?.let(::hide) }
        if (work == BuildingType.BASTION_CORE) { shownWork = work; shownTall = 6.4f }
    }
    private fun hide(c: Cast) { c.tint.set(0f, 0f, 0f); c.seed.set(0f, 0f, 0f) }
    private fun colour(a: Actor) { if (a.foe.kind == Kind.EATER) a.cast.seed.set(2.3f, 0.66f, 0.11f) else a.cast.seed.set(1.55f, 0.045f, 0.075f) }

    // ---- the finger ----------------------------------------------------------------------------------------------

    private val touch = Vec(); private val drawn = ArrayList<Spot>(); private var thread = 0f
    fun finger(px: Float, py: Float, first: Boolean) {
        scene.eye.touch(px, py, 0.5f, touch); if (first) drawn.clear(); val l = drawn.lastOrNull(); if (l == null || hypot(l.x - touch.x, l.y - touch.y) > 0.10f) drawn += Spot(touch.x, touch.y); thread = 1f
    }
    /** The finger leaves the glass: now it is cut. A tap cuts a short line where it fell. */
    fun lift(): Boolean {
        val s = siege; val path = if (drawn.size >= 2) drawn.toList() else drawn.firstOrNull()?.let { listOf(Spot(it.x - 0.7f, it.y - 0.25f), Spot(it.x + 0.7f, it.y + 0.25f)) }; drawn.clear(); thread = 0f
        return if (s == null || path == null || paused) false else s.cut(path)
    }
    fun drop() { drawn.clear(); thread = 0f }

    // ---- one picture ---------------------------------------------------------------------------------------------

    fun update(dtReal: Float) {
        val dt = min(dtReal, 0.1f); slow -= dt; val speed = if (slow > 0f) slowTo else 1f; val s = siege
        if (s != null && !paused) {
            owed = min(owed + dt * speed, 0.15f)
            while (owed >= Siege.STEP) { owed -= Siege.STEP; s.step(); hear(s) }
            if (s === demo) playItself(s, dt)
        }
        if (s != null) hear(s)
        val live = if (paused) 0f else dt * speed; scene.time += dt
        turning = min(1f, turning + dt / turnFor); from.mood.onto(scene, hour.mood, smooth(0f, 1f, turning))
        light(s, dt); bodies(s, live); particles(s, dt, live); camera(dt)
    }

    private fun hear(s: Siege) { while (true) { val h = s.happenings.removeFirstOrNull() ?: break; show(h, s); if (s !== demo) { told.addLast(h); if (told.size > 300) told.removeFirst() } } }

    private fun light(s: Siege?, dt: Float) {
        scene.clearLights(); scene.flames.clear(); val t = scene.time
        coreHurt = ease(coreHurt, 0f, 2.2f, dt); val full = if (s != null) s.core / s.coreMax.toFloat() else coreLeft
        val throb = 0.82f + 0.18f * sin(t * (1.6f + (1f - full) * 4f)); val lantern = if ((s?.lantern ?: 0f) > 0f) 1.6f else 0f; val glow = if (full <= 0f && coreHurt < 0.05f) 0.03f else (0.45f + 0.75f * full) * throb + lantern + coreHurt * 1.5f * abs(sin(t * 31f))
        core.beat = glow; scene.light(0f, 18.6f, -3.3f, 6.5f, 1.7f * glow, 0.07f * glow, 0.14f * glow)
        if (lantern > 0f) scene.light(0f, 16.8f, 1.6f, 11f, 1.3f, 0.12f, 0.2f)
        for ((key, w) in standing) if (w.type == BuildingType.EMBER_BRAZIER) {
            val live = s?.works?.firstOrNull { it.key == key }; val dark = live?.dark == true; val f = (0.86f + 0.14f * sin(t * 11f + w.x * 5f) * sin(t * 7.3f + w.y)) * (if (dark) 0.14f else 1f) * (0.9f + 0.14f * w.level)
            val k = 1f + 0.06f * (w.level - 1); scene.light(w.x, w.y + 0.95f * k, 1.25f, 5.2f + 0.5f * w.level, 2.35f * f, 0.84f * f, 0.19f * f); works[key]?.beat = 0.35f + 0.6f * f
            if (!dark) { scene.flames += floatArrayOf(w.x, w.y + 0.82f * k, 0.86f, 0.50f * k); scene.flames += floatArrayOf(w.x - 0.13f, w.y + 0.66f * k, 0.94f, 0.33f * k); scene.flames += floatArrayOf(w.x + 0.14f, w.y + 0.68f * k, 0.92f, 0.36f * k) }
            if (!dark && m.rnd(0f, 1f) < dt * 7f) m.add(Motes.GLOW, w.x + m.rnd(0.15f), w.y + 1f, 0.9f + m.rnd(0.1f), m.rnd(0.2f), m.rnd(0.7f, 1.6f), m.rnd(0.1f), m.rnd(0.035f, 0.06f), m.rnd(0.9f, 2.2f), 3f, 1.1f, 0.2f, 1f, drag = 0.5f, waver = 1.6f)
        }
        for (i in 0..1) { cutLight[i] = ease(cutLight[i], 0f, 8.5f, dt); scene.cutA[i * 4 + 3] = if (cutLight[i] < 0.01f) 0f else cutLight[i] }
        if (wave >= 0f) { // light that runs down the whole wall
            val y = Wall.HEIGHT + 1.5f - wave * 21f; wave += dt * 1.75f; val k = waveStrong * (1f - wave * 0.4f); val i = 1; scene.cutA[4] = -7f; scene.cutA[5] = y; scene.cutA[6] = 1.1f; scene.cutA[7] = k; scene.cutB[4] = 7f; scene.cutB[5] = y; scene.cutB[6] = 1.1f; cutLight[i] = k
            repeat(3) { m.add(Motes.SPARK, m.rnd(5f), y + m.rnd(0.2f), 0.8f, m.rnd(0.5f), m.rnd(-6f, -2f), 0.3f, 0.05f, 0.45f, 1.4f, 2.4f, 3.4f, 0.9f, drag = 1f, long = 0.5f) }
            if (wave > 1f) { wave = -1f; cutLight[1] = 0f } }
        val f = scene.feel; f[0] = ease(f[0], 0f, 11f, dt); f[1] = ease(f[1], 0f, if (slow > 0f) 1.2f else 3.0f, dt); f[2] = ease(f[2], 0f, 2.6f, dt)
        scene.shade = ease(scene.shade, if (f[1] > 0.25f) 1f else s?.shade ?: 0f, if (f[1] > 0.25f) 30f else 5f, dt)
    }

    private fun bodies(s: Siege?, live: Float) {
        scene.casts.clear(); if (view == View.FIELD) { scene.casts += briarL; scene.casts += briarR }; scene.casts += core; scene.casts += arch; warden.update(scene.time, live); scene.casts += warden.cast; scene.blobCount = 0
        for ((key, c) in works) { val w = s?.works?.firstOrNull { it.key == key }; if (s != null && w == null) continue
            if (w != null) { c.flash = exp(-w.sinceHit * 9f) * 0.5f; val k = 0.55f + 0.45f * w.hp / w.maxHp; c.tint.set(k, k, k); if (w.type == BuildingType.WATCHTOWER) { c.beat = (0.5f + 0.2f * w.level) * (if (w.rooted > 0f) 0.05f else 1f) + exp(-w.sinceShot * 7f) * 2f; if (w.rooted > 0f) c.tint.set(0.9f, 0.30f, 0.30f) } }
            scene.casts += c; val p = c.place; scene.blob(p[12], p[13] + 0.1f, 0.95f, 0.55f) }
        shown?.let { it.update(scene.time, 1 / 60f, false); it.shade(scene); scene.casts += it.cast }
        if (s == null) { if (actors.isNotEmpty()) actors.clear(); return }
        val seen = HashSet<Int>()
        for (f in s.foes) { seen += f.id; val a = actors.getOrPut(f.id) { Actor(f, figure(Actor.FIGURES.getValue(f.kind))).also(::colour) }
            if (live > 0f || !a.settled) { a.update(scene.time, live, s !== demo && s.doomed(f)); a.settled = true }
            if (s.mark > 0f && f.kind.elite) a.cast.flash = max(a.cast.flash, 0.30f + 0.15f * sin(scene.time * 9f))
            a.shade(scene); scene.casts += a.cast
            if (f.dead && f.state == State.FALLING && m.rnd(0f, 1f) < live * 34f) ash(f.x, f.middle, a.pose.at[1].z, 1, 0.5f) }
        actors.keys.retainAll(seen)
        for (h in s.hexes) { val z = 1.0f + sin(h.t * PI.toFloat()) * 1.6f; val (r, g, b) = if (h.back) Triple(1.3f, 2.2f, 3.4f) else Triple(2.6f, 0.10f, 0.24f); m.add(Motes.GLOW, h.x, h.y, z, 0f, 0f, 0f, 0.42f, 0.05f, r, g, b, 0.9f); m.add(Motes.GLOW, h.x, h.y, z, 0f, 0f, 0f, 0.16f, 0.05f, 3.6f, 2.2f, 2.4f, 1f)
            if (live > 0f) { m.add(Motes.GLOW, h.x + m.rnd(0.1f), h.y + m.rnd(0.1f), z, m.rnd(0.4f), m.rnd(0.4f), 0f, 0.09f, 0.5f, r * 0.7f, g, b * 0.7f, 0.7f, drag = 2f); if (!h.back) m.add(Motes.SMOKE, h.x, h.y, z - 0.05f, m.rnd(0.2f), m.rnd(0.2f), 0f, 0.20f, 0.6f, 0.02f, 0.004f, 0.01f, 0.55f, swell = 0.3f) } }
    }

    private fun particles(s: Siege?, dt: Float, live: Float) {
        m.update(if (paused) 0f else dt * (if (slow > 0f) max(slowTo, 0.35f) else 1f), scene.time)
        val b = scene.blades.iterator(); while (b.hasNext()) { val x = b.next(); x.age += dt; if (x.age >= x.life) b.remove() }
        if (drawn.size >= 2 && thread > 0f) { val n = drawn.size; var left = s?.blessings?.cutLength ?: 4.4f; for (i in 1 until n) { val a = drawn[i - 1]; val c = drawn[i]; val d = hypot(c.x - a.x, c.y - a.y); val bright = if (left > 0f && (s == null || s.charges >= 1f)) 1f else 0.25f; left -= d; m.add(Motes.GLOW, c.x, c.y, 1f, 0f, 0f, 0f, 0.13f * bright + 0.05f, 0.12f, 1.0f * bright, 1.7f * bright, 2.4f * bright, 0.55f) } }
        val it = souls.iterator(); while (it.hasNext()) { val o = it.next(); o.t += dt * o.speed; if (o.t >= 1f) { it.remove(); continue }
            val e = o.t * o.t * (1.6f - 0.6f * o.t); val mx = MOON_X; val my = MOON_Y; o.x = mix(o.x0, mx, e) + sin(o.t * PI.toFloat()) * o.bend; o.y = mix(o.y0, my, e) + sin(o.t * PI.toFloat() * 2f) * 0.3f; val k = 1f - smooth(0.9f, 1f, o.t); val c = smooth(0f, 0.5f, o.t); val q = if (o.great) 2f else 1f
            m.add(Motes.GLOW, o.x, o.y, 1.4f, 0f, 0f, 0f, 0.15f * q, 0.34f, mix(2.6f, 1.1f, c) * k, mix(0.18f, 1.8f, c) * k, mix(0.35f, 2.7f, c) * k, 0.8f, swell = -0.28f * q); m.add(Motes.GLOW, o.x, o.y, 1.4f, 0f, 0f, 0f, 0.07f * q, 0.05f, 3f * k, 3f * k, 3.4f * k, 1f) }
        // Ash and damp in the air, always drifting.
        if (m.rnd(0f, 1f) < dt * 7f * stage.lush) m.add(Motes.GLOW, m.rnd(6f), m.rnd(-1f, 17f), m.rnd(1f, 8f), m.rnd(0.15f) + 0.12f, m.rnd(0.12f), 0f, m.rnd(0.018f, 0.04f), m.rnd(4f, 8f), 0.35f, 0.45f, 0.62f, 0.5f, waver = 0.15f)
    }

    // ---- what happened -------------------------------------------------------------------------------------------

    private fun shake(k: Float) { trauma = min(1f, trauma + if (calm) k * 0.3f else k) }
    private fun hold(seconds: Float, speed: Float) { if (!calm && (slow <= 0f || speed < slowTo)) { slow = seconds; slowTo = speed } }

    private fun show(h: Happening, s: Siege) {
        if (s === demo && h is Happening.CoreHit) return
        when (h) {
            is Happening.Cut -> cut(h)
            is Happening.Struck -> { actors[h.foe]?.struck(if (h.torn) 9f else 5f); splinters(h.x, h.y, if (h.torn) 9 else 5); if (h.torn) spark(h.x, h.y, 0.7f, 7, 5f, 2.8f, 0.3f, 0.5f) }
            is Happening.Knock -> { dust(h.x, h.y - 0.5f, 0.5f, 3, 0.5f); splinters(h.x, h.y - 0.4f, 5); shake(0.05f + 0.03f * h.mass); if (h.links >= 4) spark(h.x, h.y, 0.7f, 5, 6f, 1.6f, 2.2f, 3f) }
            is Happening.Landed -> { val k = min(1f, h.mass * h.speed / 40f); dust(h.x, 0.1f, 0.9f, 5 + (k * 10).toInt(), 0.7f + k); shake(0.06f + 0.5f * k); repeat(3 + (k * 8).toInt()) { chip(h.x + m.rnd(0.4f), 0.1f, 1f, 3f + 3f * k) } }
            is Happening.Slain -> { ash(h.x, h.y + 0.3f, 1.1f, if (h.champion) 40 else 16, 1.2f); if (souls.size < 26) souls += Soul(h.x, h.y + 0.5f, 1f, m.rnd(1.6f), m.rnd(0.62f, 0.95f), h.champion || h.kind.elite); if (h.champion || h.kind == Kind.HERALD) { hold(0.35f, 0.25f); shake(0.5f) } }
            is Happening.Burst -> { glow(h.x, h.y, h.radius * 1.3f, 0.30f, 3f, 0.7f, 0.3f); spark(h.x, h.y, 0.8f, 16, 8f, 3f, 0.8f, 0.3f); shake(0.12f) }
            is Happening.Eclipse -> { scene.feel[1] = 1f; hold(0.55f, 0.12f); wave = 0f; waveStrong = 2.0f; shake(0.55f); warden.raise() }
            Happening.Sweep -> { wave = 0f; waveStrong = 2.2f; shake(0.35f); hold(0.10f, 0.3f); warden.raise() }
            Happening.Mark -> { wave = 0.35f; waveStrong = 1.2f }
            is Happening.Bolt -> bolt(h)
            is Happening.HexDrawn -> glow(h.x, h.y, 0.9f, 0.4f, 2.4f, 0.1f, 0.25f)
            is Happening.HexCut -> { glow(h.x, h.y, 1.3f, 0.25f, 1.6f, 2.4f, 3.4f); spark(h.x, h.y, 1f, 12, 7f, 1.6f, 2.4f, 3.4f) }
            is Happening.HexHit -> { glow(h.x, h.y, 1.1f, 0.3f, 2.6f, 0.15f, 0.3f); spark(h.x, h.y, 1f, 9, 5f, 2.6f, 0.2f, 0.35f) }
            is Happening.WorkHit -> standing[h.key]?.let { splinters(it.x, it.y + 0.4f, 4) }
            is Happening.WorkLost -> standing.remove(h.key)?.let { works.remove(h.key); dust(it.x, it.y, 0.6f, 16, 1.2f); repeat(18) { _ -> chip(it.x + m.rnd(0.7f), it.y + m.rnd(0.6f), 0.6f, 3.5f) }; shake(0.35f) }
            is Happening.Snare -> { standing.entries.firstOrNull { it.value.type == BuildingType.GRAVE_SNARE && hypot(it.value.x - h.x, it.value.y - h.y) < 0.1f }?.let { standing.remove(it.key); works.remove(it.key) }; glow(h.x, h.y, 2.1f, 0.5f, 1.6f, 1.5f, 1.2f); spark(h.x, h.y, 0.8f, 22, 6f, 1.9f, 1.8f, 1.4f); shake(0.22f) }
            Happening.BellRings -> { standing.values.firstOrNull { it.type == BuildingType.BELL_SHRINE }?.let { glow(it.x, it.y + 0.7f, 1.5f, 0.6f, 0.35f, 0.5f, 0.7f) }; wave = 0f; waveStrong = 0.9f; shake(0.3f) }
            is Happening.CoreHit -> { scene.feel[2] = min(1f, 0.45f + h.damage * 0.03f); coreHurt = 1f; shake(0.30f + min(0.4f, h.damage * 0.025f)); dust(h.x, Wall.HEIGHT + 0.6f, 0.2f, 8, 0.9f); spark(0f, 18.6f, -3f, 16, 5f, 2.8f, 0.2f, 0.4f) }
            Happening.LastLantern -> { scene.feel[1] = 0.7f; hold(0.5f, 0.15f); wave = 0f; waveStrong = 1.8f; shake(0.6f) }
            is Happening.ArmCut -> { hold(if (h.both) 0.4f else 0.12f, 0.2f); shake(if (h.both) 0.6f else 0.3f) }
            is Happening.Arrives -> shake(if (h.kind == Kind.HERALD) 0.8f else 0.25f)
            else -> {}
        }
    }

    private fun cut(h: Happening.Cut) {
        val n = 26; val xs = FloatArray(n); val ys = FloatArray(n); resample(h.path, xs, ys); val power = (if (h.echo) 0.45f else 1f)
        scene.blades += Blade(xs, ys, power * (0.8f + 0.06f * min(h.hits, 6)), 0.42f + 0.03f * min(h.hits, 6)); if (!h.echo || h.hits > 0) scene.scars.addLast(Blade(xs, ys, 0.75f * power, 1f))
        val i = if (wave >= 0f) 0 else cutNext.also { cutNext = 1 - cutNext }; val k = i * 4; scene.cutA[k] = xs[0]; scene.cutA[k + 1] = ys[0]; scene.cutA[k + 2] = 0.85f; scene.cutB[k] = xs[n - 1]; scene.cutB[k + 1] = ys[n - 1]; scene.cutB[k + 2] = 0.85f; cutLight[i] = (0.75f + 0.20f * min(h.hits, 6)) * power
        val dx = xs[n - 1] - xs[0]; val dy = ys[n - 1] - ys[0]; val l = max(hypot(dx, dy), 0.1f)
        for (j in 0 until n step 2) { m.add(Motes.SPARK, xs[j], ys[j], 0.75f, dx / l * m.rnd(1f, 6f) + m.rnd(1.5f), dy / l * m.rnd(1f, 6f) + m.rnd(1.5f), m.rnd(0.2f, 1.4f), 0.045f, m.rnd(0.18f, 0.45f), 1.8f, 2.7f, 3.7f, 1f, drag = 2.5f, fall = 5f, long = 0.45f); if (j % 4 == 0) chip(xs[j], ys[j], 0.5f, 1.8f) }
        if (h.hits > 0) { scene.feel[0] = max(scene.feel[0], min(1f, 0.30f + 0.15f * h.hits) * power); val p = scene.screenCut; val o = FloatArray(2); scene.eye.project(xs[0], ys[0], 0.6f, o); p[0] = o[0]; p[1] = o[1]; scene.eye.project(xs[n - 1], ys[n - 1], 0.6f, o); p[2] = o[0]; p[3] = o[1]; nudge.add(dx / l * 0.05f * min(h.hits, 5), dy / l * 0.05f * min(h.hits, 5), 0f); hold(0.03f + 0.014f * min(h.hits, 6), 0.06f); shake(0.03f * min(h.hits, 6)) }
        if (!h.echo) warden.swing(if (dx >= 0) 1f else -1f)
    }

    private fun resample(path: List<Spot>, xs: FloatArray, ys: FloatArray) {
        var total = 0f; for (i in 1 until path.size) total += hypot(path[i].x - path[i - 1].x, path[i].y - path[i - 1].y); var seg = 1; var gone = 0f; val n = xs.size
        for (k in 0 until n) { val want = total * k / (n - 1)
            while (seg < path.size - 1) { val d = hypot(path[seg].x - path[seg - 1].x, path[seg].y - path[seg - 1].y); if (gone + d >= want) break; gone += d; seg++ }
            if (path.size < 2) { xs[k] = path[0].x; ys[k] = path[0].y; continue }
            val a = path[seg - 1]; val b = path[seg]; val d = max(hypot(b.x - a.x, b.y - a.y), 1e-4f); val t = clamp((want - gone) / d); xs[k] = mix(a.x, b.x, t); ys[k] = mix(a.y, b.y, t) }
        // The hand trembles; the blade does not.
        repeat(3) { for (k in 1 until n - 1) { xs[k] = (xs[k - 1] + xs[k] * 2 + xs[k + 1]) / 4; ys[k] = (ys[k - 1] + ys[k] * 2 + ys[k + 1]) / 4 } }
    }

    private fun bolt(h: Happening.Bolt) { val n = if (h.jump) 7 else 5; var px = h.fromX; var py = h.fromY; val dx = h.toX - h.fromX; val dy = h.toY - h.fromY; val l = max(hypot(dx, dy), 0.1f)
        for (i in 1..n) { val t = i / n.toFloat(); val j = if (h.jump && i < n) m.rnd(0.35f) else 0f; val x = h.fromX + dx * t - dy / l * j; val y = h.fromY + dy * t + dx / l * j; val s = hypot(x - px, y - py); m.add(Motes.SPARK, (x + px) / 2, (y + py) / 2, 1.05f, (x - px) / s * 0.01f, (y - py) / s * 0.01f, 0f, 0.055f, 0.13f, 1.7f, 2.6f, 3.6f, 1f, long = s / 2 / 0.055f / 0.01f); px = x; py = y }
        glow(h.toX, h.toY, 0.55f, 0.16f, 1.5f, 2.3f, 3.2f); spark(h.toX, h.toY, 0.8f, 4, 4f, 1.6f, 2.4f, 3.4f) }

    private fun glow(x: Float, y: Float, size: Float, seconds: Float, r: Float, g: Float, b: Float) = m.add(Motes.GLOW, x, y, 1f, 0f, 0f, 0f, size, seconds, r, g, b, 0.85f, swell = size * 0.6f)
    private fun spark(x: Float, y: Float, z: Float, n: Int, speed: Float, r: Float, g: Float, b: Float) = repeat((n * stage.lush).toInt().coerceAtLeast(2)) { val a = m.rnd(PI.toFloat()); val v = speed * m.rnd(0.3f, 1f); m.add(Motes.SPARK, x, y, z, kotlin.math.cos(a) * v, sin(a) * v + 1f, m.rnd(1f), m.rnd(0.03f, 0.055f), m.rnd(0.2f, 0.55f), r, g, b, 1f, drag = 2.2f, fall = 7f, long = 0.5f) }
    private fun splinters(x: Float, y: Float, n: Int) = repeat(n) { m.add(Motes.FLAKE, x + m.rnd(0.25f), y + m.rnd(0.4f), 0.7f, m.rnd(2.6f), m.rnd(-0.5f, 3.4f), m.rnd(0.2f, 1.6f), m.rnd(0.03f, 0.075f), m.rnd(0.7f, 1.4f), 0.035f, 0.027f, 0.022f, 1f, drag = 0.4f, fall = 9f, turn = m.rnd(3f), long = m.rnd(1f, 2.2f)) }
    private fun chip(x: Float, y: Float, z: Float, v: Float) = m.add(Motes.FLAKE, x, y, z, m.rnd(v * 0.5f), m.rnd(0f, v), m.rnd(0.3f, 1.4f), m.rnd(0.025f, 0.06f), m.rnd(0.8f, 1.6f), 0.05f, 0.056f, 0.068f, 1f, fall = 9.8f, turn = m.rnd(3f), long = m.rnd(1f, 1.7f))
    private fun dust(x: Float, y: Float, z: Float, n: Int, k: Float) = repeat((n * stage.lush).toInt().coerceAtLeast(1)) { m.add(Motes.SMOKE, x + m.rnd(0.45f * k), y + m.rnd(0.2f), z + m.rnd(0.3f), m.rnd(1.1f * k), m.rnd(0.1f, 0.8f) * k, m.rnd(0.3f), m.rnd(0.25f, 0.5f) * k, m.rnd(0.7f, 1.5f), 0.060f, 0.070f, 0.092f, 0.34f, drag = 2f, swell = 0.55f * k) }
    private fun ash(x: Float, y: Float, z: Float, n: Int, k: Float) = repeat((n * max(stage.lush, 0.5f)).toInt().coerceAtLeast(1)) { val hot = m.rnd(0f, 1f) < 0.35f; if (hot) m.add(Motes.GLOW, x + m.rnd(0.35f * k), y + m.rnd(0.5f * k), z, m.rnd(0.8f), m.rnd(0.3f, 1.8f), 0f, m.rnd(0.03f, 0.06f), m.rnd(0.6f, 1.6f), 2.6f, 0.45f, 0.25f, 1f, drag = 0.8f, waver = 2f) else m.add(Motes.FLAKE, x + m.rnd(0.35f * k), y + m.rnd(0.5f * k), z, m.rnd(0.9f), m.rnd(0.1f, 1.3f), m.rnd(0.3f), m.rnd(0.02f, 0.055f), m.rnd(1f, 2.4f), 0.020f, 0.017f, 0.018f, 0.95f, drag = 1.4f, fall = 0.5f, turn = m.rnd(3f), waver = 1.6f) }

    // ---- the eye -------------------------------------------------------------------------------------------------

    private val eyeAt = Vec(); private val eyeLook = Vec(); private var eyeTall = 24.2f; private var eyeFresh = true
    private fun camera(dt: Float) {
        val e = scene.eye; trauma = max(0f, trauma - dt * 1.5f); nudge.scale(exp(-9f * dt)); val t = scene.time; val q = trauma * trauma; val sway = if (calm) 0f else 1f
        // From the side the sky turns with the eye, and the moon has to come along.
        if (view == View.TITLE) scene.disc.set(-0.392f, 0.625f, -1f) else scene.disc.set(-0.1290f, 0.412f, -1f)
        val at = Vec(); val look = Vec(); var tall = 24.2f; e.wide = 10.4f
        when (view) {
            View.FIELD -> { at.set(0f, 5.2f, 31f); look.set(0f, 8.75f, 0f) }
            View.TITLE -> { at.set(3.3f + 0.35f * sin(t * 0.09f), 8.8f, 15.5f); look.set(-0.75f, 14.2f, -1.4f); tall = 15.8f; e.wide = 6.6f }
            View.EXHIBIT -> if (shownWork == BuildingType.BASTION_CORE) { at.set(1.2f, 17.4f, 7f); look.set(0f, 17.3f, -4.9f); tall = shownTall; e.wide = 3.4f } else { val y = 8f + (if (shownWork != null) 0.55f else shownTall * 0.22f) - shownTall * 0.20f; at.set(2.0f + 0.6f * sin(t * 0.3f), y + 1.1f, 11f); look.set(0f, y, 0f); tall = shownTall; e.wide = shownTall * 0.5f }
        }
        val k = if (eyeFresh) 1f else 1f - exp(-2.1f * dt); eyeFresh = false; eyeAt.lerp(at, k); eyeLook.lerp(look, k); eyeTall += (tall - eyeTall) * k; e.tall = eyeTall; e.raised = if (view == View.FIELD) lift else 0f
        val sx = sin(t * 47f) * 0.5f + sin(t * 31f + 2f) * 0.5f; val sy = sin(t * 53f + 1f) * 0.5f + sin(t * 37f) * 0.5f
        e.at.set(eyeAt.x + sin(t * 0.23f) * 0.28f * sway, eyeAt.y + sin(t * 0.31f) * 0.12f * sway, eyeAt.z); e.look.set(eyeLook.x + sx * q * 0.42f + nudge.x, eyeLook.y + sy * q * 0.42f + nudge.y, eyeLook.z); e.at.x += sx * q * 0.2f; e.at.y += sy * q * 0.2f; e.roll = sin(t * 41f) * q * 0.012f
    }
    fun cutTo(v: View) { view = v; eyeFresh = true }

    private val spot = FloatArray(2)
    /** Where the nine places and the core are on the screen: x and y from the top left, 0 to 1, in the order of the lanes and then the slots. */
    fun places(out: FloatArray) {
        var i = 0
        for (lane in PlayLane.entries) for (slot in SlotPosition.entries) { scene.eye.project(Wall.laneX(lane), Wall.slotY(slot) + 0.35f, 0.5f, spot); out[i++] = spot[0]; out[i++] = spot[1] }
        scene.eye.project(0f, 18.5f, -4.9f, spot); out[i++] = spot[0]; out[i] = spot[1]
    }

    companion object {
        const val PLACES = 20; private const val SHOWN = "SHOWN"; private const val DEMO_SEED = 4000L
        const val MOON_X = -4.55f; const val MOON_Y = 20.6f
        val FIGURES = mapOf(BuildingType.WATCHTOWER to "tower", BuildingType.THORN_WALL to "thorn", BuildingType.EMBER_BRAZIER to "brazier", BuildingType.GRAVE_SNARE to "snare", BuildingType.BELL_SHRINE to "bell", BuildingType.MOONWELL to "well")
    }
}

/** The Warden on the battlements: still, until the finger leaves the glass. */
class Warden(figure: Figure) {
    private val pose = Pose(figure); val cast = Cast(figure, pose).also { it.seed.set(0.75f, 1.15f, 1.6f); it.shadow = false; it.grain = 0.8f }
    private val left = Limb(figure, "aL"); private val right = Limb(figure, "aR"); private val chest = figure.bone("chest"); private val head = figure.bone("head"); private val hips = figure.bone("hips"); private val spine = figure.bone("spine")
    private var swung = 1f; private var way = 1f; private var raised = 0f; private val q = FloatArray(4); private val hand = Vec(); private val pole = Vec()
    fun swing(w: Float) { swung = 0f; way = w }
    fun raise() { raised = 1f }

    fun update(time: Float, dt: Float) {
        swung = min(1f, swung + dt * 3.4f); raised = max(0f, raised - dt * 0.9f); val s = 1.34f; val b = sin(time * 1.3f) * 0.02f
        val w = sin(smooth(0f, 1f, swung) * PI.toFloat()); val a = (1f - smooth(0f, 0.55f, swung)) * -1.1f + w * 0.9f; val up = smooth(0f, 0.3f, raised)
        pose.reset(); pose.at[hips].set(-1.72f, 16.02f + 0.95f * s, -1.05f); Quat.euler(pose.world, hips * 4, 0.05f, 0.16f + way * w * 0.5f, 0f)
        pose.turn(spine, 0.03f + b, way * w * 0.25f); pose.turn(chest, 0.05f + b + w * 0.12f, way * w * 0.3f); pose.turn(head, 0.22f - up * 0.5f, 0.10f - way * w * 0.3f); pose.solve(s)
        hand.set(-1.72f - 0.52f + way * a * 0.35f, 16.02f + (1.02f + w * 0.35f + up * 0.55f) * s, -0.80f + w * 0.35f); Quat.euler(q, 0, 0.06f + w * 0.9f, way * w * 0.8f, 0.10f - way * a * 0.9f); right.place(pose, hand, pole.set(-1f, -0.3f, -0.2f), s, chest, null); pose.hold(pose.figure.bone("aR3"), q, pose.at[pose.figure.bone("aR3")])
        hand.set(-1.72f + 0.46f, 16.02f + (1.06f + up * 0.3f) * s, -0.66f); left.place(pose, hand, pole.set(1f, -0.3f, -0.2f), s, chest, null); pose.solve(s); pose.bake(s); cast.beat = 0.55f + w * 1.8f + up * 2f
    }
}
