package com.jeiel85.nightseedbastion.world

import kotlin.math.atan
import kotlin.math.max
import kotlin.math.min

/** Where the picture is taken from. */
class Eye {
    val at = Vec(0f, 5.0f, 30f); val look = Vec(0f, 8.2f, 0f); var roll = 0f
    /** Metres of the wall that have to fit in the picture, up and across. */
    var tall = 24.2f; var wide = 10.6f
    /** How far the picture is pushed up, in metres of the wall. The eye itself stays where it is. */
    var raised = 0f
    val view = FloatArray(16); val projection = FloatArray(16); val both = FloatArray(16); val inverse = FloatArray(16)
    private val up = Vec(); private val t = FloatArray(4)

    fun settle(aspect: Float) {
        val d = at.distance(look); val h = max(tall, wide / aspect); up.set(kotlin.math.sin(roll), kotlin.math.cos(roll), 0f)
        Mat.lookAt(view, at, look, up); Mat.perspective(projection, 2 * atan(h / 2 / d), aspect, max(0.3f, d - 24f), d + 60f); projection[9] = -2f * raised / h; Mat.multiply(both, projection, view); Mat.invert(inverse, both)
    }
    /** Where a point shows up: 0 to 1 from the top left. */
    fun project(x: Float, y: Float, z: Float, out: FloatArray): Boolean {
        Mat.transform(both, x, y, z, t); if (t[3] <= 0.01f) return false
        out[0] = t[0] / t[3] * 0.5f + 0.5f; out[1] = 0.5f - t[1] / t[3] * 0.5f; return true
    }
    /** The point at depth [z] that lies under a point of the picture. */
    fun touch(px: Float, py: Float, z: Float, out: Vec): Vec {
        Mat.transform(inverse, px * 2 - 1, 1 - py * 2, 1f, t); val dx = t[0] / t[3] - at.x; val dy = t[1] / t[3] - at.y; val dz = t[2] / t[3] - at.z
        val k = (z - at.z) / min(dz, -1e-4f); return out.set(at.x + dx * k, at.y + dy * k, z)
    }
}

private val NO_FACE = floatArrayOf(0f, 0f, 0f, 1f)

/** One body to draw: with a pose when it moves, with a place when it only stands there. */
class Cast(val figure: Figure, val pose: Pose? = null) {
    val place = Mat.identity(FloatArray(16))
    var crumbled = 0f; var flash = 0f; var doom = 0f; var beat = 1f; var own = 0f
    val tint = Vec(1f, 1f, 1f); val seed = Vec(1.5f, 0.10f, 0.22f); var grain = 1f
    var shadow = true; var visible = true
    /** Where the mask sits on the resting body: height, depth, half its width and half its height. The face is painted there. */
    var face = NO_FACE
    fun stand(x: Float, y: Float, z: Float, scale: Float, yaw: Float = 0f) {
        val c = kotlin.math.cos(yaw) * scale; val s = kotlin.math.sin(yaw) * scale
        place[0] = c; place[1] = 0f; place[2] = -s; place[4] = 0f; place[5] = scale; place[6] = 0f; place[8] = s; place[9] = 0f; place[10] = c; place[12] = x; place[13] = y; place[14] = z
    }
}

/** The blade's path while it still shines. */
class Blade(val xs: FloatArray, val ys: FloatArray, val strength: Float, val life: Float) { var age = 0f }

/** Everything one picture needs. */
class Scene {
    val eye = Eye(); var time = 0f
    val moon = Vec(-0.56f, 0.64f, 0.50f).unit(); val moonColor = Vec(1.45f, 1.85f, 2.5f)
    val sun = Vec(0.80f, 0.30f, 0.34f).unit(); val sunColor = Vec(0f, 0f, 0f)
    val above = Vec(0.055f, 0.078f, 0.135f); val below = Vec(0.022f, 0.022f, 0.032f)
    val mist = floatArrayOf(0.040f, 0.056f, 0.088f, 1f)
    val high = Vec(0.006f, 0.010f, 0.024f); val low = Vec(0.040f, 0.060f, 0.105f)
    val disc = Vec(-0.1290f, 0.412f, -1f); var discSize = 0.033f; var stars = 1f
    /** How much of the moon is dark. */
    var shade = 0f
    val lights = FloatArray(LIGHTS * 4); val glows = FloatArray(LIGHTS * 3); private var lit = 0
    val cutA = FloatArray(8); val cutB = FloatArray(8)
    val casts = ArrayList<Cast>()
    val blades = ArrayList<Blade>()
    /** Paths to be carved into the stone with the next picture. */
    val scars = ArrayDeque<Blade>(); var wipeScars = true
    val motes = Motes()
    /** Fires that burn in one place: x, y, z, size. */
    val flames = ArrayList<FloatArray>()
    /** Soft dark where bodies come close to the stone: x, y, size, strength, tallness. */
    val blobs = FloatArray(BLOBS * 5); var blobCount = 0
    /** The cut across the screen, in the picture's own measure, and what the whole picture feels: cut, eclipse, hurt, dim. */
    val screenCut = FloatArray(4); val feel = FloatArray(4); var exposure = 1f

    fun clearLights() { lights.fill(0f); glows.fill(0f); lit = 0 }
    fun light(x: Float, y: Float, z: Float, reach: Float, r: Float, g: Float, b: Float) {
        if (lit >= LIGHTS) return
        val i = lit++; lights[i * 4] = x; lights[i * 4 + 1] = y; lights[i * 4 + 2] = z; lights[i * 4 + 3] = reach; glows[i * 3] = r; glows[i * 3 + 1] = g; glows[i * 3 + 2] = b
    }
    fun blob(x: Float, y: Float, size: Float, strength: Float, tallness: Float = 1f) {
        if (blobCount >= BLOBS) return
        val i = blobCount++ * 5; blobs[i] = x; blobs[i + 1] = y; blobs[i + 2] = size; blobs[i + 3] = strength; blobs[i + 4] = tallness
    }
    companion object { const val LIGHTS = 8; const val BLOBS = 160 }
}

/** Sparks, ash, dust, chips and flames. */
class Motes {
    val x = FloatArray(MANY); val y = FloatArray(MANY); val z = FloatArray(MANY); val vx = FloatArray(MANY); val vy = FloatArray(MANY); val vz = FloatArray(MANY)
    val size = FloatArray(MANY); val swell = FloatArray(MANY); val age = FloatArray(MANY); val life = FloatArray(MANY); val drag = FloatArray(MANY); val fall = FloatArray(MANY)
    val r = FloatArray(MANY); val g = FloatArray(MANY); val b = FloatArray(MANY); val a = FloatArray(MANY); val kind = ByteArray(MANY); val turn = FloatArray(MANY); val long = FloatArray(MANY); val waver = FloatArray(MANY)
    var count = 0; private set
    private val random = kotlin.random.Random(11)
    fun rnd(k: Float) = (random.nextFloat() - 0.5f) * 2f * k
    fun rnd(from: Float, to: Float) = from + random.nextFloat() * (to - from)

    fun add(kind: Int, px: Float, py: Float, pz: Float, ux: Float, uy: Float, uz: Float, s: Float, seconds: Float, cr: Float, cg: Float, cb: Float, ca: Float, drag: Float = 0f, fall: Float = 0f, swell: Float = 0f, turn: Float = 0f, long: Float = 1f, waver: Float = 0f) {
        val i = if (count < MANY) count++ else random.nextInt(MANY)
        x[i] = px; y[i] = py; z[i] = pz; vx[i] = ux; vy[i] = uy; vz[i] = uz; size[i] = s; life[i] = seconds; age[i] = 0f; r[i] = cr; g[i] = cg; b[i] = cb; a[i] = ca; this.drag[i] = drag; this.fall[i] = fall; this.swell[i] = swell; this.kind[i] = kind.toByte(); this.turn[i] = turn; this.long[i] = long; this.waver[i] = waver
    }

    fun update(dt: Float, time: Float) {
        var i = 0
        while (i < count) {
            age[i] += dt
            if (age[i] >= life[i]) { copy(--count, i); continue }
            val k = kotlin.math.exp(-drag[i] * dt); vx[i] *= k; vy[i] = vy[i] * k - fall[i] * dt; vz[i] *= k
            if (waver[i] > 0f) { vx[i] += kotlin.math.sin(time * 2.1f + i) * waver[i] * dt; vy[i] += kotlin.math.cos(time * 1.7f + i * 1.3f) * waver[i] * dt * 0.5f }
            x[i] += vx[i] * dt; y[i] += vy[i] * dt; z[i] += vz[i] * dt; size[i] += swell[i] * dt
            if (fall[i] > 3f && y[i] < 0.05f && vy[i] < 0f) { y[i] = 0.05f; vy[i] *= -0.28f; vx[i] *= 0.6f }
            i++
        }
    }
    private fun copy(from: Int, to: Int) { if (from == to) return; for (f in all) f[to] = f[from]; kind[to] = kind[from] }
    private val all = arrayOf(x, y, z, vx, vy, vz, size, swell, age, life, drag, fall, r, g, b, a, turn, long, waver)
    fun clear() { count = 0 }

    companion object { const val MANY = 900; const val GLOW = 0; const val SPARK = 1; const val SMOKE = 2; const val FLAKE = 3; const val FLAME = 4 }
}
