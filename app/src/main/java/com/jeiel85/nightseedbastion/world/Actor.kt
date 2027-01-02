package com.jeiel85.nightseedbastion.world

import com.jeiel85.nightseedbastion.siege.Foe
import com.jeiel85.nightseedbastion.siege.Kind
import com.jeiel85.nightseedbastion.siege.State
import com.jeiel85.nightseedbastion.siege.Wall
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

/**
 * The body of one husk. The rules only know how high it hangs; here its hands find the stone.
 *
 * While it climbs, every hand and foot is a pure function of the height climbed, so a hand that holds on stays exactly
 * where it gripped while the body is pulled past it. Whatever it goes over to next, the limbs ease there from where they are.
 */
class Actor(val foe: Foe, figure: Figure) {
    val pose = Pose(figure); val cast = Cast(figure, pose).also { it.face = FACE.getValue(foe.kind) }
    private val own = ((foe.id * 2654435761L) and 0xFFFF) / 65535f
    val scale = foe.height / NATURAL.getValue(foe.kind) * (0.95f + 0.10f * ((own * 7.3f) % 1f))
    private val limbs = arrayOf(Limb(figure, "aL"), Limb(figure, "aR"), Limb(figure, "lL"), Limb(figure, "lR"))
    private val hips = figure.bone("hips"); private val spine = figure.bone("spine"); private val chest = figure.bone("chest"); private val neck = figure.bone("neck"); private val head = figure.bone("head"); private val seed = figure.bone("seed")
    private val shoulders = figure.bone("aL1")
    private val hipHigh = figure.head[hips].y; private val shoulderHigh = figure.head[figure.bone("aL1")].y; private val shoulderWide = figure.head[figure.bone("aL1")].x
    private val armLong = limbs[0].reach; private val legLong = limbs[2].reach
    private val root = Vec(); private val want = Vec(); private val turn = floatArrayOf(0f, 0f, 0f, 1f); private val wantTurn = FloatArray(4); private val q = FloatArray(4); private val q2 = FloatArray(4)
    private val goal = Array(4) { Vec() }; private val at = Array(4) { Vec() }; private val pole = Array(4) { Vec() }
    private var state = State.COMING; private var since = 9f; private var fresh = true
    /** The jolt of a blow: how far the body is thrown from its pose, and how fast that is still changing. */
    private var jolt = 0f; private var joltSpeed = 0f; private var tumble = 0f; private var roll = 0f; private var hitBefore = 9f
    var flash = 0f; var settled = false
    private val long = foe.kind == Kind.RUNNER

    fun struck(force: Float) { joltSpeed += force; flash = 1f }

    fun update(time: Float, dt: Float, doomed: Boolean) {
        val f = foe; val s = scale
        if (f.state != state) { if (!(state == State.CLIMBING && f.state == State.HELD || state == State.HELD && f.state == State.CLIMBING)) since = 0f; if (f.state == State.FALLING) { tumble = 0f; roll = 0f }; state = f.state }
        since += dt; flash = ease(flash, 0f, 9f, dt)
        joltSpeed += (-jolt * 190f - joltSpeed * 13f) * dt; jolt += joltSpeed * dt
        pose.reset()
        when (f.state) {
            State.COMING -> run(time, s)
            State.FALLING -> fall(time, s, dt)
            State.DOWN -> lie(time, s)
            else -> climb(time, s)
        }
        // Into a new state the body eases from where it is; within one it follows exactly, so that hands stay planted.
        val rate = if (f.state == State.FALLING) 26f else 9f + 60f * smooth(0.12f, 0.45f, since); val k = if (fresh) 1f else 1f - kotlin.math.exp(-rate * dt)
        root.lerp(want, k); Quat.slerp(turn, 0, wantTurn, 0, k); for (i in 0..3) at[i].lerp(goal[i], k); fresh = false
        for (i in 0..3) pose.world[hips * 4 + i] = turn[i]; pose.at[hips].set(root)
        pose.solve(s, 1, shoulders); // spine to head
        for (i in intArrayOf(0, 1)) shoulder(i, s); for (i in intArrayOf(2, 3)) shoulder(i, s)
        for (i in 0..3) limbs[i].place(pose, at[i], pole[i], s, if (i < 2) chest else hips, null)
        pose.solve(s, 1); val beat = 1f + 0.10f * sin(time * 3.1f + own * 6.3f) + (if (doomed) 0.25f + 0.15f * sin(time * 8f + own * 6.3f) else 0f); pose.puff[seed] = beat; pose.bake(s)
        cast.doom = ease(cast.doom, if (doomed) 1f else 0f, 5f, dt); cast.flash = flash; cast.own = own; cast.beat = (0.75f + cast.doom * 0.9f + flash * 0.8f) * (0.9f + 0.1f * sin(time * 3.1f + own * 6.3f))
        cast.crumbled = if (f.dead) (if (f.state == State.DOWN) clamp(0.35f + f.clock / 0.5f * 0.65f) else clamp(f.clock * 0.22f, 0f, 0.35f)) else 0f
        val frost = clamp(f.frozen * 2f); cast.tint.set(1f - 0.35f * frost, 1f + 0.25f * frost, 1f + 1.1f * frost)
    }

    private fun shoulder(i: Int, s: Float) { // the first bone of each limb hangs from its parent
        val names = FIRST[i]; val b = pose.figure.bone(names); pose.solve(s, b, b + 1)
    }

    /** Where a hand or foot is within its step: +1 just gripped, -1 about to let go. The second number is how far it is off the wall. */
    private fun step(phase: Float, out: FloatArray) {
        val p = phase - floor(phase)
        if (p < HOLD) { out[0] = 1f - 2f * p / HOLD; out[1] = 0f } else { val k = (p - HOLD) / (1f - HOLD); val e = smooth(0f, 1f, k); out[0] = -1f + 2f * e; out[1] = sin(k * PI.toFloat()) }
    }
    private val st = FloatArray(2)

    private fun climb(time: Float, s: Float) {
        val f = foe; val herald = f.kind == Kind.HERALD; val a = (if (long) 0.42f else if (herald) 0.20f else if (f.kind == Kind.BRUTE) 0.24f else 0.30f) * s * (pose.figure.head[head].y / 1.55f); val cycle = 2f * a / HOLD
        val over = f.state == State.OVER; val k = if (over) clamp(f.clock / 0.7f) else 0f
        val base = f.y + ((own * 5.7f) % 1f - 0.5f) * 0.6f * smooth(0f, 1f, f.y) * (1f - k)
        val phase = base / cycle + own; val sway = sin(phase * TAU); val stone = 0.10f + smooth(0.85f, 1.45f, abs(f.x - Wall.laneX(f.lane))) * 0.42f; val y = base + k * 0.9f * s
        val near = (if (herald) 0.15f else 0.27f + 0.16f * ((own * 3.1f) % 1f)) * (pose.figure.head[head].y / 1.55f)
        want.set(f.x + sway * 0.055f * s + jolt * 0.02f * s, y + hipHigh * s * 0.84f + abs(sin(phase * TAU)) * 0.05f * s, stone + near * s + 0.05f * s - k * 0.9f * s)
        Quat.euler(wantTurn, 0, 0.10f + k * 0.9f - jolt * 0.35f, PI.toFloat() + sway * 0.16f, -sway * 0.10f)
        val hang = f.state == State.SHOOTING
        pose.turn(spine, 0.10f - jolt * 0.3f, -sway * 0.10f + (if (hang) 0.5f else 0f), sway * 0.05f); pose.turn(chest, -0.05f - jolt * 0.4f, -sway * 0.14f + (if (hang) 0.6f else 0f), sway * 0.06f)
        // The mask looks along the wall, and now and then right over the shoulder at whoever holds the glass.
        val side = if ((own * 11f) % 1f > 0.5f) 1f else -1f; val look = side * ((if (herald) 0.35f else 0.72f) + 0.18f * sin(time * 0.7f + own * 20f) + (if (herald) 0.25f else 0.50f) * smooth(0.80f, 0.94f, sin(time * 0.43f + own * 40f)))
        pose.turn(neck, -0.16f + jolt * 0.5f, look * 0.9f + (if (hang) 0.3f else 0f)); pose.turn(head, -0.22f + jolt * 0.6f, look, look * 0.15f)
        val wide = (if (herald) 1.45f / s else shoulderWide * 1.32f + 0.05f); val handY = if (herald) f.height * 0.86f / s else shoulderHigh * 0.84f + armLong * 0.42f
        for (i in 0..1) { val q = if (i == 0) -1f else 1f; step(phase + i * 0.5f, st); goal[i].set(f.x + q * wide * s * (1f + 0.10f * st[1]), y + handY * s + st[0] * a, stone - 0.02f + st[1] * 0.20f * s - k * 0.5f * s); pole[i].set(q * 0.9f, -0.45f, 0.75f) }
        for (i in 2..3) { val q = if (i == 2) -1f else 1f; step(phase + (i - 1) * 0.5f, st); goal[i].set(f.x + q * (0.14f * hipHigh / 0.8f) * s * 1.25f, y + 0.13f * s + st[0] * a * 0.9f, stone + st[1] * 0.14f * s - k * 0.6f * s); pole[i].set(q * 1.1f, 0.35f, 0.55f) }
        if (f.state == State.HELD) { val t = f.work / 1.2f; val hit = if (t < 0.7f) -smooth(0f, 0.7f, t) else -1f + 2f * smooth(0.7f, 0.85f, t); goal[1].set(f.x + 0.10f * s, y + (shoulderHigh + armLong * (0.55f - hit * 0.22f)) * s, stone + (0.45f - 0.30f * hit) * s) }
        if (hang) { val t = clamp(f.work / 2.6f); goal[0].set(f.x - armLong * 0.72f * s, y + (shoulderHigh + 0.20f) * s, 0.75f * s); goal[1].set(f.x + (-0.2f + 0.45f * t) * s, y + (shoulderHigh + 0.16f) * s, (0.72f + 0.1f * t) * s); pole[1].set(0.8f, -0.3f, 0.8f) }
        if (herald) { if (f.armLeft <= 0f) dangle(0, time, s, y); if (f.armRight <= 0f) dangle(1, time, s, y); if (f.open > 0f) want.y -= 0.45f }
        if (f.frozen > 0f) want.x += 0f else if (f.stunned > 0f) want.x += sin(time * 38f) * 0.03f
    }
    private fun dangle(i: Int, time: Float, s: Float, y: Float) { val q = if (i == 0) -1f else 1f; goal[i].set(foe.x + q * (shoulderWide + 0.12f) * s + sin(time * 3f) * 0.25f, y + (shoulderHigh - armLong * 0.95f) * s, 0.5f * s) }

    private fun run(time: Float, s: Float) {
        val f = foe; val c = legLong * s * 1.5f; val phase = -f.z / c + own; val sway = sin(phase * TAU); val rise = smooth(1.2f, 0f, f.z)
        val low = -0.10f * f.z; want.set(f.x + sway * 0.04f * s, low + hipHigh * s * 0.90f + abs(sway) * 0.05f * s, f.z + 0.30f * s)
        Quat.euler(wantTurn, 0, 0.42f - rise * 0.3f - jolt * 0.4f, PI.toFloat() + sway * 0.14f, 0f); pose.turn(chest, 0.18f - jolt * 0.3f, -sway * 0.30f); pose.turn(neck, -0.35f); pose.turn(head, -0.40f, sin(time * 0.9f + own * 9f) * 0.3f)
        for (i in 0..1) { val q = if (i == 0) -1f else 1f; val w = if (i == 0) sway else -sway; goal[i].set(f.x + q * (shoulderWide + 0.14f) * s, low + (shoulderHigh - armLong * (0.50f - 0.16f * w) + rise * armLong * 1.1f) * s, f.z + (-0.25f - w * 0.35f) * s * (1f - rise * 0.5f)); pole[i].set(q * 0.8f, -0.1f, 0.8f) }
        for (i in 2..3) { val q = if (i == 2) -1f else 1f; val p = phase + (i - 2) * 0.5f; val g = p - floor(p); val swing = if (g < 0.5f) 1f - 4f * g else -1f + 4f * (g - 0.5f); val lift = if (g < 0.5f) 0f else sin((g - 0.5f) * TAU); goal[i].set(f.x + q * 0.12f * s, low + 0.06f * s + lift * 0.22f * s, f.z + 0.10f * s - swing * legLong * 0.42f * s); pole[i].set(q * 0.15f, 0.2f, -1f) }
    }

    private fun fall(time: Float, s: Float, dt: Float) {
        val f = foe; tumble = ease(tumble, 2.55f + 0.45f * sin(own * 9f) + abs(f.spin) * 0.10f, 2.9f, dt); roll += f.spin * 0.45f * dt
        want.set(f.x, f.y + hipHigh * s * 0.75f, 0.30f * s + f.z * 0.75f)
        Quat.axis(q, 0, 1f, 0f, 0f, tumble); Quat.axis(q2, 0, 0f, 1f, 0f, PI.toFloat()); Pose.mul(wantTurn, 0, q, 0, q2, 0); Quat.axis(q, 0, 0f, 0f, 1f, roll); Pose.mul(q2, 0, q, 0, wantTurn, 0); for (i in 0..3) wantTurn[i] = q2[i]
        pose.turn(spine, -0.25f); pose.turn(chest, -0.30f); pose.turn(neck, 0.1f, sin(time * 7f + own * 5f) * 0.3f); pose.turn(head, 0.15f, sin(time * 9f + own * 9f) * 0.3f)
        for (i in 0..3) { val arm = i < 2; val side = if (i % 2 == 0) 1f else -1f; val l = (if (arm) armLong else legLong) * s * 0.88f; val n = sin(time * (10f + i) + own * 20f + i * 2f); val m = sin(time * (8.3f + i) + own * 11f + i)
            if (arm) v.set(side * (0.75f + 0.2f * n), 0.62f + 0.3f * m, 0.45f + 0.35f * n) else v.set(side * (0.35f + 0.1f * m), -0.72f + 0.2f * n, 0.55f + 0.35f * m); v.unit().scale(l)
            val b = pose.figure.head[pose.figure.bone(FIRST[i])]; val h = pose.figure.head[hips]; Pose.rotate(wantTurn, 0, (b.x - h.x) * s + v.x, (b.y - h.y) * s + v.y, (b.z - h.z) * s + v.z, w); goal[i].set(want).add(w); Pose.rotate(wantTurn, 0, side * 0.6f, 0f, if (arm) -1f else 1f, w); pole[i].set(w) }
    }

    /** On the ground: on its back where it fell, and up again if there is life in it. */
    private fun lie(time: Float, s: Float) {
        val f = foe; val rise = if (f.dead) 0f else smooth(0.75f, 1f, f.clock / if (f.kind == Kind.HERALD) 4.5f else 1.3f); val z = 0.9f + f.z * 0.5f
        want.set(f.x, mix(0.17f, hipHigh * 0.7f, rise) * s - 0.10f, z * mix(1f, 0.9f, rise)); Quat.axis(q, 0, 1f, 0f, 0f, mix(1.50f, -0.3f, rise)); Quat.axis(q2, 0, 0f, 1f, 0f, PI.toFloat() + roll % 0.9f); Pose.mul(wantTurn, 0, q, 0, q2, 0)
        pose.turn(head, 0.2f, own - 0.5f)
        for (i in 0..3) { val arm = i < 2; val side = if (i % 2 == 0) -1f else 1f; val sh = if (arm) shoulderHigh - hipHigh else 0f; goal[i].set(f.x + side * (if (arm) 0.52f else 0.22f) * s * (1f + 0.3f * own), mix(0.05f, if (arm) 0.5f else 0.05f, rise) * s, z + (if (arm) sh + 0.25f * (own - 0.3f) else -legLong * 0.72f) * s * mix(1f, 0.25f, rise)); pole[i].set(side * 0.5f, 1f, 0f) }
    }
    private val v = Vec(); private val w = Vec()

    /** The soft dark it throws onto the stone behind it. */
    fun shade(s: Scene) {
        if (foe.state == State.COMING || foe.state == State.DOWN || cast.crumbled > 0.6f) return
        val off = clamp((pose.at[hips].z - 0.3f) * 0.8f); val k = (0.62f - 0.40f * off) * (1f - cast.crumbled); val c = pose.at[chest]; val h = pose.at[hips]; val r = scale * (pose.figure.head[head].y / 1.55f)
        s.blob(c.x + 0.03f, c.y - 0.02f, 0.46f * r * (1f + off), k); s.blob(h.x + 0.03f, h.y - 0.05f, 0.40f * r * (1f + off), k * 0.9f, 1.2f)
        for (i in 0..3) s.blob(at[i].x, at[i].y, 0.14f * r, k * 0.7f)
    }

    companion object { private const val HOLD = 0.62f; private val FIRST = arrayOf("aL1", "aR1", "lL1", "lR1")
        /** Where each one's mask is, as tools/world/figures.py placed it. */
        private val FACE = mapOf(Kind.HUSK to floatArrayOf(1.525f, 0.338f, 0.108f, 0.165f), Kind.RUNNER to floatArrayOf(1.303f, 0.413f, 0.076f, 0.153f), Kind.ARCHER to floatArrayOf(1.816f, 0.240f, 0.105f, 0.217f), Kind.EATER to floatArrayOf(1.517f, 0.436f, 0.122f, 0.168f), Kind.BRUTE to floatArrayOf(2.032f, 0.620f, 0.127f, 0.182f), Kind.HERALD to floatArrayOf(5.006f, 1.141f, 0.337f, 0.726f))
        /** How tall each was modelled. */
        private val NATURAL = mapOf(Kind.HUSK to 1.75f, Kind.RUNNER to 1.45f, Kind.EATER to 1.9f, Kind.BRUTE to 2.7f, Kind.ARCHER to 2.0f, Kind.HERALD to 6.2f)
        val FIGURES = mapOf(Kind.HUSK to "husk", Kind.RUNNER to "runner", Kind.EATER to "eater", Kind.BRUTE to "brute", Kind.ARCHER to "archer", Kind.HERALD to "herald") }
}
