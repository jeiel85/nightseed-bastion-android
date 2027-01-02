package com.jeiel85.nightseedbastion.world

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

/** Opens what tools/world has baked: from the assets in the app, from the folder on a PC. */
interface Source {
    fun open(name: String): ByteBuffer
    /** A picture as RGBA, first row on top. */
    fun picture(name: String): Picture
}
class Picture(val width: Int, val height: Int, val pixels: ByteBuffer)

/** The mesh and the bones of one kind of body. Also used for things that do not move; those have a single bone. */
class Figure(val name: String, data: ByteBuffer) {
    val vertexCount: Int
    val indexCount: Int
    val bones: List<String>
    val parent: IntArray
    val head: Array<Vec>
    val vertices: ByteBuffer
    val indices: ByteBuffer

    init {
        data.order(ByteOrder.LITTLE_ENDIAN); data.position(0)
        require(data.int == 0x3146424E) { "$name is not a figure" }
        vertexCount = data.int; indexCount = data.int; val n = data.int
        val names = ArrayList<String>(); parent = IntArray(n)
        head = Array(n) { i -> val b = ByteArray(8); data.get(b); names += String(b, Charsets.US_ASCII).trimEnd('\u0000'); parent[i] = data.int; Vec(data.float, data.float, data.float) }
        bones = names; vertices = slice(data, vertexCount * STRIDE); indices = slice(data, indexCount * 2)
    }

    private fun slice(data: ByteBuffer, size: Int): ByteBuffer {
        val out = Gl.bytes(size); val end = data.limit(); data.limit(data.position() + size); out.put(data); data.limit(end); out.flip(); return out
    }
    fun bone(name: String): Int = bones.indexOf(name)

    companion object { const val STRIDE = 28 }
}

/** Where every bone is and how it is turned, in the world. Goes to the shader as 3x4 matrices. */
class Pose(val figure: Figure) {
    private val n = figure.bones.size
    val local = FloatArray(n * 4)
    val world = FloatArray(n * 4)
    val at = Array(n) { Vec() }
    /** Swells one bone's flesh without moving the next: the seed's pulse. */
    val puff = FloatArray(n) { 1f }
    val skin = FloatArray(n * 12)
    private val held = BooleanArray(n)
    private val t = FloatArray(4)
    private val v = Vec()
    val count get() = n

    init { for (i in 0 until n) Quat.identity(world, i * 4); reset() }

    fun reset() { for (i in 0 until n) { Quat.identity(local, i * 4); held[i] = false } }
    fun turn(bone: Int, pitch: Float, yaw: Float = 0f, roll: Float = 0f) { if (bone >= 0) Quat.euler(local, bone * 4, pitch, yaw, roll) }
    fun hold(bone: Int, q: FloatArray, p: Vec) { for (i in 0..3) world[bone * 4 + i] = q[i]; at[bone].set(p); held[bone] = true }

    /** Chains the bones together from the root on; a parent always stands before its children. */
    fun solve(scale: Float, from: Int = 1, until: Int = n) {
        for (i in from until until) {
            if (held[i]) continue
            val p = figure.parent[i]; if (p < 0) continue
            mul(t, 0, world, p * 4, local, i * 4); for (k in 0..3) world[i * 4 + k] = t[k]
            val h = figure.head[i]; val o = figure.head[p]
            rotate(world, p * 4, (h.x - o.x) * scale, (h.y - o.y) * scale, (h.z - o.z) * scale, v); at[i].set(at[p]).add(v)
        }
    }

    fun bake(scale: Float) {
        for (i in 0 until n) {
            val q = i * 4; val x = world[q]; val y = world[q + 1]; val z = world[q + 2]; val w = world[q + 3]; val s = scale * puff[i]; val m = i * 12
            skin[m] = (1 - 2 * (y * y + z * z)) * s; skin[m + 1] = 2 * (x * y - z * w) * s; skin[m + 2] = 2 * (x * z + y * w) * s
            skin[m + 4] = 2 * (x * y + z * w) * s; skin[m + 5] = (1 - 2 * (x * x + z * z)) * s; skin[m + 6] = 2 * (y * z - x * w) * s
            skin[m + 8] = 2 * (x * z - y * w) * s; skin[m + 9] = 2 * (y * z + x * w) * s; skin[m + 10] = (1 - 2 * (x * x + y * y)) * s
            val h = figure.head[i]
            skin[m + 3] = at[i].x - (skin[m] * h.x + skin[m + 1] * h.y + skin[m + 2] * h.z)
            skin[m + 7] = at[i].y - (skin[m + 4] * h.x + skin[m + 5] * h.y + skin[m + 6] * h.z)
            skin[m + 11] = at[i].z - (skin[m + 8] * h.x + skin[m + 9] * h.y + skin[m + 10] * h.z)
        }
    }

    companion object {
        fun mul(o: FloatArray, oo: Int, a: FloatArray, ia: Int, b: FloatArray, ib: Int) {
            val ax = a[ia]; val ay = a[ia + 1]; val az = a[ia + 2]; val aw = a[ia + 3]; val bx = b[ib]; val by = b[ib + 1]; val bz = b[ib + 2]; val bw = b[ib + 3]
            o[oo] = aw * bx + ax * bw + ay * bz - az * by; o[oo + 1] = aw * by - ax * bz + ay * bw + az * bx
            o[oo + 2] = aw * bz + ax * by - ay * bx + az * bw; o[oo + 3] = aw * bw - ax * bx - ay * by - az * bz
        }
        fun rotate(q: FloatArray, i: Int, x: Float, y: Float, z: Float, out: Vec): Vec {
            val a = q[i]; val b = q[i + 1]; val c = q[i + 2]; val w = q[i + 3]
            val tx = 2 * (b * z - c * y); val ty = 2 * (c * x - a * z); val tz = 2 * (a * y - b * x)
            return out.set(x + w * tx + b * tz - c * ty, y + w * ty + c * tx - a * tz, z + w * tz + a * ty - b * tx)
        }
        /** The shortest turn from one unit direction to another. */
        fun between(o: FloatArray, from: Vec, to: Vec) {
            val d = from.dot(to)
            if (d < -0.9999f) { Quat.axis(o, 0, 0f, 0f, 1f, Math.PI.toFloat()); return }
            val s = sqrt((1 + d) * 2); o[0] = (from.y * to.z - from.z * to.y) / s; o[1] = (from.z * to.x - from.x * to.z) / s; o[2] = (from.x * to.y - from.y * to.x) / s; o[3] = s / 2
        }
    }
}

/** An arm or a leg: two bones folded so that the third, hand or foot, is exactly where it should be. */
class Limb(private val figure: Figure, name: String) {
    private val b = IntArray(3) { figure.bone("$name${it + 1}") }
    private val rest = Array(2) { Vec().set(figure.head[b[it + 1]]).add(figure.head[b[it]], -1f) }
    private val len = FloatArray(2) { rest[it].length() }
    val reach = len[0] + len[1]
    private val a = Vec(); private val side = Vec(); private val knee = Vec(); private val end = Vec(); private val w = Vec(); private val d = Vec(); private val q = FloatArray(4); private val r = FloatArray(4)

    /** [pole] says where the elbow or knee points. [hand] turns what is at the end; null keeps it in line with the forearm. */
    fun place(pose: Pose, target: Vec, pole: Vec, scale: Float, body: Int, hand: FloatArray?) {
        val from = pose.at[b[0]]; val l1 = len[0] * scale; val l2 = len[1] * scale
        a.set(target).add(from, -1f); var l = a.length(); val most = (l1 + l2) * 0.995f; val least = abs(l1 - l2) * 1.05f + 1e-3f
        if (l < 1e-4f) { a.set(0f, -1f, 0f); l = 1f }
        a.scale(1f / l); l = clamp(l, least, most); end.set(from).add(a, l)
        side.set(pole); side.add(a, -side.dot(a)); if (side.length() < 1e-3f) side.set(0f, 0f, 1f); side.unit()
        val c = clamp((l1 * l1 + l * l - l2 * l2) / (2 * l1 * l), -1f, 1f); knee.set(from).add(a, c * l1).add(side, sqrt(1 - c * c) * l1)
        aim(pose, 0, from, knee, body); aim(pose, 1, knee, end, body)
        if (hand != null) { Pose.mul(r, 0, hand, 0, pose.world, body * 4); pose.hold(b[2], r, end) } else pose.hold(b[2], r, end)
    }
    private fun aim(pose: Pose, i: Int, from: Vec, to: Vec, body: Int) {
        Pose.rotate(pose.world, body * 4, rest[i].x, rest[i].y, rest[i].z, w).unit(); d.set(to).add(from, -1f).unit()
        Pose.between(q, w, d); Pose.mul(r, 0, q, 0, pose.world, body * 4); pose.hold(b[i], r, from)
    }
}
