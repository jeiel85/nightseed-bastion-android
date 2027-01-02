package desk

import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.siege.*
import com.jeiel85.nightseedbastion.world.*
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

private val out = File(System.getenv("DESK_OUT") ?: "build/desk")
private class Board(val gl: DeskGl, val w: Int, val h: Int) { val to = gl.texture(w, h, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); val frame = gl.frame(w, h, to, 0, false); fun save(name: String) = gl.save(frame, w, h, File(out, name)) }

/** Several scenes can follow one another, parted by "and": the window opens only once. */
fun main(args: Array<String>) {
    val gl = DeskGl(); val files = Folder(File("app/src/main/assets/world")); val stage = Stage(gl, files)
    val jobs = ArrayList<ArrayList<String>>().apply { add(ArrayList()) }; for (x in args) if (x == "and") jobs.add(ArrayList()) else jobs.last().add(x)
    for (a in jobs) when (a[0]) { "body" -> body(gl, files, stage, a.drop(1)); "climb" -> climb(gl, files, stage, a.drop(1)); "night" -> night(gl, files, a.drop(1)); "close" -> close(gl, files, a.drop(1)); "show" -> show(gl, files, a.drop(1)); "portrait" -> portrait(gl, files, a.drop(1)); "takes" -> takes(gl, files, a.drop(1)); "key" -> key(gl, files, a.drop(1)); "icon" -> icon(gl, files, a.drop(1)); else -> error("no scene ${a[0]}") }
    check(gl.error() == 0) { "GL error" }
}

/** body <name,name> [angle,angle] [WxH]: a figure as it was made, turned. */
private fun body(gl: DeskGl, files: Source, stage: Stage, a: List<String>) {
    val b = Board(gl, 620, 820); stage.resize(b.w, b.h)
    for (n in a[0].split(',')) for ((i, yaw) in (a.getOrNull(1) ?: "0,2.5").split(',').map { it.toFloat() }.withIndex()) {
        val f = Figure(n, files.open("$n.fig")); val s = Scene(); s.time = 2f; val moves = f.bones.size > 1; val tall = if (moves) f.head.maxOf { it.y } * 1.25f else 2.4f; val mid = if (moves) tall * 0.44f else 0.5f
        val c = if (moves) Cast(f, Pose(f).also { p -> p.at[0].set(f.head[0]); p.solve(1f); p.bake(1f) }) else Cast(f); s.casts += c; if (!moves) c.stand(0f, 0f, 0f, 1f)
        s.eye.look.set(0f, mid, 0f); s.eye.at.set(sin(yaw) * 9f, mid + 1f, cos(yaw) * 9f); s.eye.tall = tall * 1.15f; s.eye.wide = 0.1f; s.mist[3] = 0f; s.moon.set(sin(yaw - 0.9f) * 0.7f, 0.6f, cos(yaw - 0.9f) * 0.7f).unit()
        s.light(sin(yaw + 1f) * 1.6f, mid * 0.7f, cos(yaw + 1f) * 1.6f, 4f, 1.9f, 0.85f, 0.28f); s.disc.set(0f, -1f, 0f)
        stage.render(s, b.frame, b.w, b.h); b.save("$n-$i.png")
    }
}

/** climb: husks on the wall, for the eye. */
private fun climb(gl: DeskGl, files: Source, stage: Stage, a: List<String>) {
    val (w, h) = (a.getOrNull(0) ?: "540x1200").split('x').map { it.toInt() }; val b = Board(gl, w, h); stage.resize(w, h); val s = Scene(); s.time = 3f; val figures = HashMap<String, Figure>(); val actors = ArrayList<Actor>(); val r = kotlin.random.Random(4)
    val kinds = listOf(Kind.HUSK, Kind.HUSK, Kind.RUNNER, Kind.HUSK, Kind.EATER, Kind.HUSK, Kind.BRUTE, Kind.ARCHER, Kind.HUSK, Kind.RUNNER)
    for (i in 0 until 22) { val k = kinds[i % kinds.size]; val f = Foe(i, k, false, PlayLane.CENTER, (i % 3 - 1) * 3.15f + (r.nextFloat() - .5f) * 2f, 30f, 1f); f.y = r.nextFloat() * 12f; f.state = State.CLIMBING; if (i % 7 == 3) { f.state = State.FALLING; f.z = .8f; f.spin = 2f; f.clock = .5f }; if (i == 5) { f.state = State.COMING; f.y = 0f; f.z = 2.5f }
        actors += Actor(f, figures.getOrPut(Actor.FIGURES[k]!!) { Figure(Actor.FIGURES[k]!!, files.open("${Actor.FIGURES[k]}.fig")) }) }
    for (t in 0..90) for (c in actors) { if (c.foe.state == State.CLIMBING) c.foe.y += c.foe.climb / 60f; c.update(s.time + t / 60f, 1 / 60f, c.foe.y > 8f) }
    for (c in actors) { s.casts += c.cast; c.shade(s) }; s.light(-3.15f, 8.6f, 1.1f, 5f, 3.4f, 1.5f, 0.42f); s.light(3.15f, 5.4f, 1.1f, 5f, 3.4f, 1.5f, 0.42f); s.light(0f, 19f, -3f, 7f, 2.4f, 0.16f, 0.35f)
    val t = System.nanoTime(); repeat(5) { stage.render(s, b.frame, w, h) }; gl.finish(); println("${(System.nanoTime() - t) / 5_000_000f} ms"); b.save("climb.png")
}

/** night <out> <night> <seconds> [WxH] [cuts] [hour]: a real night, played by nobody or by a steady hand, seen at one moment. */
private fun night(gl: DeskGl, files: Source, a: List<String>) {
    val (w, h) = (a.getOrNull(3) ?: "720x1600").split('x').map { it.toInt() }; val b = Board(gl, w, h); val f = Battlefield(gl, files); f.stage.resize(w, h); val n = a[1].toInt()
    val works = listOf(Triple("LEFT", "OUTER", "thorn_wall"), Triple("LEFT", "MID", "ember_brazier"), Triple("LEFT", "INNER", "watchtower"), Triple("CENTER", "OUTER", "ember_brazier"), Triple("CENTER", "MID", "thorn_wall"), Triple("RIGHT", "MID", "watchtower"), Triple("RIGHT", "OUTER", "ember_brazier"), Triple("RIGHT", "INNER", "bell_shrine"))
        .map { (l, p, t) -> Work("${l}_$p", com.jeiel85.nightseedbastion.data.BuildingType.fromId(t), PlayLane.valueOf(l), com.jeiel85.nightseedbastion.data.SlotPosition.valueOf(p), 1, 200f) }
    val s = Siege(Muster(5, n, works = works, coreMax = 100, core = 84)); f.begin(s); a.getOrNull(5)?.let { f.turnTo(Hour.valueOf(it), 0f) }; val until = a[2].toFloat(); val every = a.getOrNull(4)?.toFloat() ?: 0f; var next = until - 0.10f - every * kotlin.math.floor((until - 5f) / kotlin.math.max(every, 0.01f)); var t = 0f
    while (t < until) { t += 1 / 60f
        if (every > 0f && t >= next) { next += every; s.foes.filter { it.onWall && !it.dead }.let { all -> all.maxByOrNull { a -> all.count { kotlin.math.abs(it.middle - a.middle) < .7f && kotlin.math.abs(it.x - a.x) < 2f } * 2 + a.y * .2f } }?.let { x -> s.cut(listOf(Spot(x.x - 2.3f, x.middle - .7f), Spot(x.x, x.middle + .1f), Spot(x.x + 2.1f, x.middle + .55f))) } }
        if (s.choices.isNotEmpty()) s.choose(s.choices.first()); f.update(1 / 60f) }
    a.getOrNull(6)?.let { x -> if (x == "TITLE") { f.build(s.works.map { Standing(it.key, it.type, it.x, it.y, it.level) }, true); f.idle() }; f.cutTo(View.valueOf(x)); repeat(150) { f.update(1 / 60f) } }
    val k = System.nanoTime(); repeat(4) { f.stage.render(f.scene, b.frame, w, h) }; gl.finish(); println("${a[0]}: ${s.foes.size} foes, ${(System.nanoTime() - k) / 4_000_000f} ms"); b.save("${a[0]}.png")
}

/** close: a few bodies near the eye: one that looks back while it climbs, one that hangs on, one that falls. */
private fun close(gl: DeskGl, files: Source, a: List<String>) {
    val b = Board(gl, 1500, 1100); val f = Battlefield(gl, files); f.stage.resize(b.w, b.h)
    val s = Siege(Muster(5, 2, works = listOf(Work("CENTER_MID", com.jeiel85.nightseedbastion.data.BuildingType.EMBER_BRAZIER, PlayLane.CENTER, com.jeiel85.nightseedbastion.data.SlotPosition.MID, 1, 200f)), coreMax = 100, core = 100)); f.begin(s); f.update(1 / 60f)
    val kinds = listOf(Kind.HUSK to State.CLIMBING, Kind.RUNNER to State.CLIMBING, Kind.HUSK to State.FALLING, Kind.EATER to State.CLIMBING, Kind.ARCHER to State.SHOOTING)
    val t0 = a.getOrNull(0)?.toFloat() ?: 3f
    val actors = kinds.mapIndexed { i, (k, st) -> val n = Foe(i * 3 + (a.getOrNull(1)?.toInt() ?: 1), k, false, PlayLane.CENTER, -3.1f + i * 1.55f, 30f, 1f); n.y = 7.2f + (i % 2) * 0.5f; n.state = State.CLIMBING; if (st == State.FALLING) { n.state = st; n.y = 7.6f; n.z = 0.9f; n.spin = 0.4f }; if (st == State.SHOOTING) n.state = st; Actor(n, Figure(Actor.FIGURES[k]!!, files.open("${Actor.FIGURES[k]}.fig"))) }
    for (t in 0..70) for (c in actors) { if (c.foe.state == State.CLIMBING) c.foe.y += c.foe.climb / 90f; c.foe.clock = t / 60f; c.foe.work = 1.6f; c.update(t0 + t / 60f, 1 / 60f, c.foe.id % 2 == 0) }
    f.scene.blobCount = 0; for (c in actors) { f.scene.casts += c.cast; c.cast.seed.set(1.55f, 0.045f, 0.075f); c.shade(f.scene) }
    f.scene.eye.at.set(0.8f, 8.6f, 9f); f.scene.eye.look.set(0f, 8.7f, 0f); f.scene.eye.tall = (a.getOrNull(2) ?: "5.2").toFloat(); f.scene.eye.wide = 1f; f.stage.render(f.scene, b.frame, b.w, b.h); b.save("close.png")
    f.scene.eye.at.set(-0.9f, 17.6f, 5.5f); f.scene.eye.look.set(-1.0f, 17.75f, -1f); f.scene.eye.tall = 3.9f; f.stage.render(f.scene, b.frame, b.w, b.h); b.save("warden.png")
}

/** takes <WxH> [name,…]: the moments of Takes.kt, which the screen tests lay their texts over. */
private fun takes(gl: DeskGl, files: Source, a: List<String>) {
    val (w, h) = a[0].split('x').map { it.toInt() }; val b = Board(gl, w, h); File(out, "takes").mkdirs()
    for (t in com.jeiel85.nightseedbastion.Takes.ALL) if (a.size < 2 || t.name in a[1].split(',')) { val f = Battlefield(gl, files); f.stage.resize(w, h); com.jeiel85.nightseedbastion.Takes.set(f, t); f.stage.render(f.scene, b.frame, w, h); b.save("takes/${t.name}-${(w + 8) / 16 * 16}x${(h + 8) / 16 * 16}.png") }
}

/** key <WxH> <look x,y,z> <tall> [frames after the cut]: the picture of Takes["key"], framed anew. */
private fun key(gl: DeskGl, files: Source, a: List<String>) {
    val (w, h) = a[0].split('x').map { it.toInt() }; val b = Board(gl, w, h); val f = Battlefield(gl, files); f.stage.resize(w, h); com.jeiel85.nightseedbastion.Takes.set(f, com.jeiel85.nightseedbastion.Takes["key"])
    repeat(a.getOrNull(3)?.toInt() ?: 0) { f.update(1 / 60f) }; val l = a[1].split(',').map { it.toFloat() }; val e = f.scene.eye; val dx = l[0] - e.look.x; val dy = l[1] - e.look.y
    // The eye is moved along with what it looks at, so that the moon keeps its place behind the Warden.
    e.at.set(e.at.x + dx, e.at.y + dy, e.at.z); e.look.set(l[0], l[1], l[2]); e.tall = a[2].toFloat(); e.wide = 0.1f; f.stage.render(f.scene, b.frame, w, h); b.save("key-${w}x$h.png")
}

/** icon [eye] [look] [tall] [raised 0..1]: the Warden alone, in its colours over black and as a shadow over grey. tools/desk/icon.py puts it before the moon. */
private fun icon(gl: DeskGl, files: Source, a: List<String>) {
    fun v(i: Int, or: String) = (a.getOrNull(i) ?: or).split(',').map { it.toFloat() }
    val b = Board(gl, 1024, 1024); val stage = Stage(gl, files); stage.resize(b.w * 2, b.h * 2); val w = Warden(Figure("warden", files.open("warden.fig"))); val e = v(0, "-0.6,17.0,7"); val l = v(1, "-1.9,18.1,-1")
    w.update(2f, 1 / 60f); if (v(3, "0")[0] > 0f) { w.raise(); w.update(2f, 0.02f) }
    for (known in listOf(true, false)) { val s = Scene(); s.time = 2f; s.casts += w.cast; s.stars = 0f; s.mist[3] = 0f; s.eye.at.set(e[0], e[1], e[2]); s.eye.look.set(l[0], l[1], l[2]); s.eye.tall = v(2, "4.2")[0]; s.eye.wide = 0.1f
        s.moon.set(-0.55f, 0.50f, -0.62f).unit(); s.moonColor.set(3.4f, 4.1f, 5.2f); s.light(0.9f, 16.6f, 1.6f, 6f, 3.0f, 0.22f, 0.45f); stage.bare = if (known) 0f else 0.25f
        if (!known) { w.cast.tint.set(0f, 0f, 0f); w.cast.seed.set(0f, 0f, 0f); s.moonColor.set(0f, 0f, 0f); s.clearLights(); s.above.set(0f, 0f, 0f); s.below.set(0f, 0f, 0f) }
        stage.render(s, b.frame, b.w, b.h); b.save("icon-${if (known) "a" else "b"}.png") }
}

/** portrait <kind or work,…>: each alone, once in its colours over black and once as a shadow over grey. portraits.py cuts them out. */
private fun portrait(gl: DeskGl, files: Source, a: List<String>) {
    val b = Board(gl, 900, 900); val f = Battlefield(gl, files); f.stage.resize(b.w * 2, b.h * 2)
    for (n in a[0].split(',')) { val k = Kind.entries.find { it.name == n }; val w = com.jeiel85.nightseedbastion.data.BuildingType.entries.find { it.name == n }
        for (known in listOf(true, false)) { f.exhibit(k, w, known); f.cutTo(View.EXHIBIT); repeat(60) { f.update(1 / 60f) }; f.scene.light(2.2f, 9.4f, 3.4f, 7f, 1.5f, 0.95f, 0.5f); f.scene.stars = 0f; f.stage.bare = if (known) 0f else 0.05f
            if (w == com.jeiel85.nightseedbastion.data.BuildingType.BASTION_CORE) f.scene.casts.forEach { c -> c.visible = c.figure.name == "core"; if (!known) { c.tint.set(0f, 0f, 0f); c.seed.set(0f, 0f, 0f) } } else f.scene.casts.forEach { it.visible = it.figure.name !in setOf("arch", "core", "warden", "briar") }
            f.stage.render(f.scene, b.frame, b.w, b.h); b.save("portrait-$n-${if (known) "a" else "b"}.png") } }
}

/** show <kind or work,…> [unknown]: what the archive shows. */
private fun show(gl: DeskGl, files: Source, a: List<String>) {
    val b = Board(gl, 540, 1200); val f = Battlefield(gl, files); f.stage.resize(b.w, b.h)
    for (n in a[0].split(',')) { val k = Kind.entries.find { it.name == n }; val w = com.jeiel85.nightseedbastion.data.BuildingType.entries.find { it.name == n }; f.exhibit(k, w, a.size < 2); f.cutTo(View.EXHIBIT); repeat(60) { f.update(1 / 60f) }; f.stage.render(f.scene, b.frame, b.w, b.h); b.save("show-$n.png") }
}
