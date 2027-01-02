package com.jeiel85.nightseedbastion.world

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Three numbers that are changed in place, so that a frame makes no garbage. */
class Vec(@JvmField var x: Float = 0f, @JvmField var y: Float = 0f, @JvmField var z: Float = 0f) {
    fun set(a: Float, b: Float, c: Float): Vec { x = a; y = b; z = c; return this }
    fun set(o: Vec): Vec = set(o.x, o.y, o.z)
    fun add(a: Float, b: Float, c: Float): Vec { x += a; y += b; z += c; return this }
    fun add(o: Vec, k: Float = 1f): Vec { x += o.x * k; y += o.y * k; z += o.z * k; return this }
    fun scale(k: Float): Vec { x *= k; y *= k; z *= k; return this }
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun unit(): Vec { val l = length(); return if (l > 1e-6f) scale(1f / l) else this }
    fun lerp(o: Vec, k: Float): Vec { x += (o.x - x) * k; y += (o.y - y) * k; z += (o.z - z) * k; return this }
    fun cross(a: Vec, b: Vec): Vec = set(a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x)
    fun dot(o: Vec): Float = x * o.x + y * o.y + z * o.z
    fun copy() = Vec(x, y, z)
    fun distance(o: Vec): Float { val a = x - o.x; val b = y - o.y; val c = z - o.z; return sqrt(a * a + b * b + c * c) }
    override fun toString() = "(%.2f, %.2f, %.2f)".format(x, y, z)
}

const val TAU = (2 * PI).toFloat()
fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k
fun clamp(v: Float, a: Float = 0f, b: Float = 1f) = if (v < a) a else if (v > b) b else v
fun smooth(a: Float, b: Float, v: Float): Float { val t = clamp((v - a) / (b - a)); return t * t * (3 - 2 * t) }
/** Closes in on [to] at [rate] per second, whatever the frame time. */
fun ease(from: Float, to: Float, rate: Float, dt: Float): Float = to + (from - to) * kotlin.math.exp(-rate * dt)
fun wrapAngle(a: Float): Float { var v = a % TAU; if (v > PI) v -= TAU; if (v < -PI) v += TAU; return v }
fun easeAngle(from: Float, to: Float, rate: Float, dt: Float): Float = from + wrapAngle(to - from) * (1 - kotlin.math.exp(-rate * dt))

/** Column-major 4x4 matrices, written into the array that is passed in. */
object Mat {
    fun identity(m: FloatArray, at: Int = 0): FloatArray { for (i in 0 until 16) m[at + i] = if (i % 5 == 0) 1f else 0f; return m }

    fun multiply(out: FloatArray, a: FloatArray, b: FloatArray, oa: Int = 0, ob: Int = 0, oo: Int = 0) {
        for (c in 0..3) {
            val b0 = b[ob + c * 4]; val b1 = b[ob + c * 4 + 1]; val b2 = b[ob + c * 4 + 2]; val b3 = b[ob + c * 4 + 3]
            for (r in 0..3) out[oo + c * 4 + r] = a[oa + r] * b0 + a[oa + 4 + r] * b1 + a[oa + 8 + r] * b2 + a[oa + 12 + r] * b3
        }
    }

    fun perspective(out: FloatArray, fovY: Float, aspect: Float, near: Float, far: Float) {
        out.fill(0f); val f = 1f / tan(fovY / 2)
        out[0] = f / aspect; out[5] = f; out[10] = (far + near) / (near - far); out[11] = -1f; out[14] = 2 * far * near / (near - far)
    }

    fun ortho(out: FloatArray, l: Float, r: Float, b: Float, t: Float, n: Float, f: Float) {
        out.fill(0f); out[0] = 2 / (r - l); out[5] = 2 / (t - b); out[10] = -2 / (f - n)
        out[12] = -(r + l) / (r - l); out[13] = -(t + b) / (t - b); out[14] = -(f + n) / (f - n); out[15] = 1f
    }

    fun lookAt(out: FloatArray, eye: Vec, at: Vec, up: Vec) {
        val f = Vec(at.x - eye.x, at.y - eye.y, at.z - eye.z).unit(); val s = Vec().cross(f, up).unit(); val u = Vec().cross(s, f)
        out[0] = s.x; out[4] = s.y; out[8] = s.z; out[12] = -s.dot(eye)
        out[1] = u.x; out[5] = u.y; out[9] = u.z; out[13] = -u.dot(eye)
        out[2] = -f.x; out[6] = -f.y; out[10] = -f.z; out[14] = f.dot(eye)
        out[3] = 0f; out[7] = 0f; out[11] = 0f; out[15] = 1f
    }

    fun invert(out: FloatArray, m: FloatArray): Boolean {
        val a = Array(4) { r -> FloatArray(8) { c -> if (c < 4) m[c * 4 + r] else if (c - 4 == r) 1f else 0f } }
        for (i in 0..3) {
            val p = (i..3).maxBy { abs(a[it][i]) }; if (abs(a[p][i]) < 1e-9f) return false
            val t = a[i]; a[i] = a[p]; a[p] = t
            val d = a[i][i]; for (c in 0..7) a[i][c] /= d
            for (r in 0..3) if (r != i) { val k = a[r][i]; for (c in 0..7) a[r][c] -= k * a[i][c] }
        }
        for (r in 0..3) for (c in 0..3) out[c * 4 + r] = a[r][c + 4]
        return true
    }

    /** The four numbers before the division by w. */
    fun transform(m: FloatArray, x: Float, y: Float, z: Float, out: FloatArray, w: Float = 1f) {
        for (r in 0..3) out[r] = m[r] * x + m[4 + r] * y + m[8 + r] * z + m[12 + r] * w
    }
}

/** Rotations as quaternions: four places of an array, x y z w. */
object Quat {
    fun identity(q: FloatArray, at: Int) { q[at] = 0f; q[at + 1] = 0f; q[at + 2] = 0f; q[at + 3] = 1f }
    fun axis(q: FloatArray, at: Int, x: Float, y: Float, z: Float, angle: Float) {
        val s = sin(angle / 2); q[at] = x * s; q[at + 1] = y * s; q[at + 2] = z * s; q[at + 3] = cos(angle / 2)
    }
    /** Yaw (y), then pitch (x), then roll (z). */
    fun euler(q: FloatArray, at: Int, pitch: Float, yaw: Float, roll: Float) {
        val cx = cos(pitch / 2); val sx = sin(pitch / 2); val cy = cos(yaw / 2); val sy = sin(yaw / 2); val cz = cos(roll / 2); val sz = sin(roll / 2)
        q[at] = cy * sx * cz + sy * cx * sz; q[at + 1] = sy * cx * cz - cy * sx * sz; q[at + 2] = cy * cx * sz - sy * sx * cz; q[at + 3] = cy * cx * cz + sy * sx * sz
    }
    fun slerp(q: FloatArray, at: Int, o: FloatArray, from: Int, k: Float) {
        var d = 0f; for (i in 0..3) d += q[at + i] * o[from + i]
        val s = if (d < 0) -1f else 1f; var l = 0f
        for (i in 0..3) { q[at + i] += (o[from + i] * s - q[at + i]) * k; l += q[at + i] * q[at + i] }
        l = 1f / sqrt(l); for (i in 0..3) q[at + i] *= l
    }
}
