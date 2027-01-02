package com.jeiel85.nightseedbastion.world

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** Draws a [Scene]: the moon's shadows, the wall and all on it, and then the light that spills over. */
class Stage(private val gl: Gl, private val source: Source) {
    private val common = text("common.glsl"); private val light = text("light.glsl")
    private val wallP = lit("wall"); private val stoneP = lit("stone"); private val groundP = lit("ground"); private val figureP = lit("figure")
    private val depthP = Program(gl, HEAD + common + text("figure.vert"), HEAD + text("depth.frag"), "figure-depth")
    private val skyP = Program(gl, HEAD + "precision highp float;\n" + text("screen.vert"), HEAD + common + light + text("sky.frag"), "sky")
    private val blobP = Program(gl, HEAD + common + text("blob.vert"), HEAD + common + text("blob.frag"), "blob")
    private val moteP = Program(gl, HEAD + common + text("mote.vert"), HEAD + common + text("mote.frag"), "mote")
    private val bladeP = Program(gl, HEAD + common + text("blade.vert"), HEAD + common + text("blade.frag"), "blade")
    private val scarP = Program(gl, HEAD + "precision highp float;\n" + text("scar.vert"), HEAD + text("scar.frag"), "scar")
    private val shrink = plain("shrink"); private val blur = plain("blur"); private val develop = plain("develop")

    private val noise = gl.texture(256, 256, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, source.open("noise.bin"), Gl.LINEAR, Gl.REPEAT, mips = true)
    private val wallColor = picture("wall_color.jpg"); private val wallRelief = picture("wall_relief.jpg"); private val wallLight = picture("wall_light.jpg")
    private val stone = picture("stone_color.jpg"); private val stoneRelief = picture("stone_relief.jpg")
    private val empty = gl.vertexArray()
    private val wall = Mesh(); private val ground = Mesh(); private val masonry = Mesh()
    private val figures = HashMap<String, Mesh>()
    private val shadowMap = gl.texture(SHADOW, SHADOW, Gl.DEPTH24, Gl.DEPTH, Gl.UNSIGNED_INT, null, Gl.LINEAR, Gl.CLAMP, compare = true)
    private val shadowFrame = gl.frame(SHADOW, SHADOW, 0, shadowMap, false)
    private val scarMap = gl.texture(SCAR_W, SCAR_H, Gl.R8, Gl.RED, Gl.UNSIGNED_BYTE, null, Gl.LINEAR, Gl.CLAMP); private val scarFrame = gl.frame(SCAR_W, SCAR_H, scarMap, 0, false)
    private val blobs = Flow(5 * 4 + 4, Scene.BLOBS); private val motes = Flow(24, Motes.MANY + 40); private val ribbon = Flow(28, 1024); private val scar = Flow(16, 512)

    var width = 0; private set
    var height = 0; private set
    private var made = 0; private var main = 0; private var flat = 0; private var color = 0
    private var q1w = 0; private var q1h = 0; private var q2w = 0; private var q2h = 0
    private val soft = IntArray(4); private val softF = IntArray(4)
    private val shadow = FloatArray(16); private val shadowView = FloatArray(16); private val shadowProjection = FloatArray(16)
    /** What a slow phone does without: repeated edges, and motes. */
    var samples = 4; var lush = 1f
    /** Draws only the bodies, over this grey. For the small pictures in the lists, which tools/desk makes. */
    var bare = -1f

    private class Mesh { var vao = 0; var count = 0 }
    /** A buffer that is written anew for every picture. */
    private inner class Flow(val stride: Int, many: Int) { val data: ByteBuffer = Gl.bytes(stride * many); val buffer = gl.buffer(Gl.ARRAY, data, Gl.DYNAMIC); val vao = gl.vertexArray()
        fun start() { data.clear() }
        val left get() = data.remaining() / stride
        fun send(): Int { data.flip(); val n = data.limit() / stride; if (n > 0) gl.refill(Gl.ARRAY, buffer, data); return n } }

    private fun text(name: String): String { val b = source.open("glsl/$name"); val a = ByteArray(b.remaining()); b.get(a); return String(a, Charsets.UTF_8).replace("\r", "") + "\n" }
    private fun lit(name: String) = Program(gl, HEAD + common + text("$name.vert"), HEAD + common + light + text("$name.frag"), name)
    private fun plain(name: String) = Program(gl, HEAD + "precision highp float;\n" + text("screen.vert"), HEAD + text("$name.frag"), name)
    private fun picture(name: String): Int { val p = source.picture(name); return gl.texture(p.width, p.height, Gl.RGBA8, Gl.RGBA, Gl.UNSIGNED_BYTE, p.pixels, Gl.LINEAR, Gl.REPEAT, mips = true) }

    init {
        buildWall(); buildGround(); buildMasonry()
        gl.bindVertexArray(blobs.vao); gl.bindBuffer(Gl.ARRAY, blobs.buffer); gl.attribute(0, 4, Gl.FLOAT, false, blobs.stride, 0, 1); gl.attribute(1, 2, Gl.FLOAT, false, blobs.stride, 16, 1)
        gl.bindVertexArray(motes.vao); gl.bindBuffer(Gl.ARRAY, motes.buffer); gl.attribute(0, 4, Gl.FLOAT, false, 24, 0, 1); gl.attribute(1, 4, Gl.UNSIGNED_BYTE, true, 24, 16, 1); gl.attribute(2, 4, Gl.BYTE, false, 24, 20, 1)
        gl.bindVertexArray(ribbon.vao); gl.bindBuffer(Gl.ARRAY, ribbon.buffer); gl.attribute(0, 3, Gl.FLOAT, false, 28, 0); gl.attribute(1, 4, Gl.FLOAT, false, 28, 12)
        gl.bindVertexArray(scar.vao); gl.bindBuffer(Gl.ARRAY, scar.buffer); gl.attribute(0, 4, Gl.FLOAT, false, 16, 0); gl.bindVertexArray(0)
    }

    private fun mesh(m: Mesh, v: ByteBuffer, i: ByteBuffer, attributes: () -> Unit) {
        m.vao = gl.vertexArray(); gl.bindVertexArray(m.vao); gl.buffer(Gl.ARRAY, v); gl.buffer(Gl.ELEMENTS, i); attributes(); gl.bindVertexArray(0); m.count = i.limit() / 2
    }
    private fun grid(columns: Int, rows: Int): ByteBuffer {
        val b = Gl.bytes(columns * rows * 12)
        for (r in 0 until rows) for (c in 0 until columns) { val a = r * (columns + 1) + c; for (k in intArrayOf(a, a + 1, a + columns + 1, a + 1, a + columns + 2, a + columns + 1)) b.putShort(k.toShort()) }
        b.flip(); return b
    }

    private fun buildWall() {
        val h = source.open("wall.bin"); h.order(ByteOrder.LITTLE_ENDIAN); val rows = 176; val v = Gl.bytes((WALL_X + 1) * (rows + 1) * 12)
        for (r in 0..rows) for (c in 0..WALL_X) { v.putFloat(-6.3f + c * 0.1f); v.putFloat(-1.6f + r * 0.1f); v.putFloat(((h.getShort((r * WALL_X + c % WALL_X) * 2).toInt() and 0xFFFF) - 8000) / 20000f) }
        v.flip(); mesh(wall, v, grid(WALL_X, rows)) { gl.attribute(0, 3, Gl.FLOAT, false, 12, 0) }
    }
    private fun buildGround() {
        val nx = 80; val nz = 44; val v = Gl.bytes((nx + 1) * (nz + 1) * 12); val bytes = source.open("noise.bin")
        for (r in 0..nz) for (c in 0..nx) { val x = (c - nx / 2) * 0.5f; val z = r * 0.55f - 0.2f; val n = (bytes.get((((r * 9) and 255) * 256 + ((c * 7) and 255)) * 4).toInt() and 255) / 255f - 0.5f
            v.putFloat(x); v.putFloat(n * 0.35f * smooth(0.3f, 2f, z) - z * 0.10f - 0.02f); v.putFloat(z) }
        v.flip(); mesh(ground, v, grid(nx, nz).also { flipWinding(it) }) { gl.attribute(0, 3, Gl.FLOAT, false, 12, 0) }
    }
    private fun flipWinding(b: ByteBuffer) { for (i in 0 until b.limit() / 6) { val a = b.getShort(i * 6 + 2); b.putShort(i * 6 + 2, b.getShort(i * 6 + 4)); b.putShort(i * 6 + 4, a) } }

    /** The battlements, and the keep that rises behind them. */
    private fun buildMasonry() {
        val b = Blocks()
        for (k in 0 until 8) { val x = -6.3f + 1.575f * (k + 0.5f); if (abs(x) < 1f) continue; b.box(x, 16.72f, -0.22f, 0.50f, 0.82f, 0.42f, 1f, k); b.box(x, 17.62f, -0.22f, 0.57f, 0.10f, 0.50f, 1f, k + 3) }
        for (k in -2..2) { b.box(k * 0.42f, 16.20f, -0.22f, 0.10f, 0.22f, 0.13f, 1f, k + 4) }; b.box(0f, 16.48f, -0.22f, 1.14f, 0.07f, 0.24f, 1f, 2)
        b.box(0f, 15.95f, -0.9f, 6.3f, 0.10f, 1.3f, 0.8f, 5)
        masonryBays = b.faces * 6
        // The keep: two shoulders, and the deep arch where the core burns.
        for (s in intArrayOf(-1, 1)) { b.box(s * 2.40f, 17.2f, -5.4f, 0.80f, 4.2f, 1.3f, 0.75f, 9); b.box(s * 2.40f, 21.5f, -5.4f, 0.94f, 0.16f, 1.44f, 0.75f, 4); for (k in -1..1) b.box(s * 2.40f + k * 0.68f, 21.95f, -4.7f, 0.22f, 0.32f, 0.7f, 0.75f, k + 6)
            b.box(s * 6.4f, 13.4f, -8.5f, 2.9f, 5.2f, 1.6f, 0.5f, 12); for (k in -2..2) b.box(s * 6.4f + k * 1.1f, 18.95f, -8.0f, 0.36f, 0.45f, 0.9f, 0.5f, k + 8) }
        b.box(0f, 17.0f, -7.6f, 1.7f, 4.4f, 0.3f, 0.30f, 2); b.box(0f, 20.42f, -5.75f, 1.66f, 0.72f, 0.55f, 0.62f, 3); for (k in -1..1) b.box(k * 0.95f, 21.42f, -5.5f, 0.27f, 0.30f, 0.45f, 0.62f, k + 2)
        val (v, i) = b.done(); mesh(masonry, v, i) { gl.attribute(0, 3, Gl.FLOAT, false, 28, 0); gl.attribute(1, 4, Gl.BYTE, true, 28, 12); gl.attribute(2, 2, Gl.FLOAT, false, 28, 16); gl.attribute(3, 4, Gl.BYTE, true, 28, 24) }
    }
    private var masonryBays = 0

    private fun figure(f: Figure) = figures.getOrPut(f.name) { Mesh().also { m -> mesh(m, f.vertices, f.indices) { val s = Figure.STRIDE; gl.attribute(0, 3, Gl.FLOAT, false, s, 0); gl.attribute(1, 4, Gl.BYTE, true, s, 12); gl.attribute(2, 4, Gl.UNSIGNED_BYTE, true, s, 16); gl.attributeInt(3, 4, Gl.UNSIGNED_BYTE, s, 20); gl.attribute(4, 4, Gl.UNSIGNED_BYTE, true, s, 24) } } }

    fun resize(w: Int, h: Int) {
        if (w == width && h == height && samples == made) return
        if (main != 0) { setOf(main, flat).forEach(gl::deleteFrame); gl.deleteTexture(color); softF.forEach(gl::deleteFrame); soft.forEach(gl::deleteTexture) }
        width = w; height = h; made = samples
        fun tex(a: Int, b: Int) = gl.texture(a, b, Gl.RGB10_A2, Gl.RGBA, Gl.INT_2_10_10_10_REV, null, Gl.LINEAR, Gl.CLAMP)
        color = tex(w, h); flat = gl.frame(w, h, color, 0, samples <= 1); main = if (samples > 1) gl.frame(w, h, 0, 0, true, samples, Gl.RGB10_A2) else flat
        q1w = max(1, w / 4); q1h = max(1, h / 4); q2w = max(1, w / 16); q2h = max(1, h / 16)
        for (k in 0..3) { soft[k] = if (k < 2) tex(q1w, q1h) else tex(q2w, q2h); softF[k] = if (k < 2) gl.frame(q1w, q1h, soft[k], 0, false) else gl.frame(q2w, q2h, soft[k], 0, false) }
    }

    private fun share(p: Program, s: Scene, view: FloatArray = s.eye.both): Program {
        p.use(); p.m4("uView", view); p.v3("uEye", s.eye.at); p.f("uTime", s.time); p.v3("uMoon", s.moon); p.v3("uMoonColor", s.moonColor); p.v3("uSun", s.sun); p.v3("uSunColor", s.sunColor)
        p.v3("uAbove", s.above); p.v3("uBelow", s.below); p.v4("uMist", s.mist[0], s.mist[1], s.mist[2], s.mist[3]); p.v4v("uLight", s.lights, Scene.LIGHTS); p.v3v("uGlow", s.glows, Scene.LIGHTS); p.v4v("uCutA", s.cutA, 2); p.v4v("uCutB", s.cutB, 2)
        p.m4("uShadow", shadow); p.i("tNoise", 0); p.i("tShadow", 1); return p
    }

    fun render(s: Scene, to: Int, w: Int, h: Int) {
        s.eye.settle(width.toFloat() / height); aimShadow(s); carve(s)
        gl.bindTexture(0, noise)
        gl.enable(Gl.DEPTH_TEST); gl.enable(Gl.CULL_FACE); gl.cull(Gl.BACK); gl.depthFunc(Gl.LEQUAL); gl.depthMask(true); gl.disable(Gl.BLEND)
        gl.bindFrame(shadowFrame, SHADOW, SHADOW); gl.clear(0f, 0f, 0f, 0f, color = false); gl.enable(Gl.POLYGON_OFFSET); gl.polygonOffset(1.5f, 2.5f); bodies(s, depthP, shadow, true); gl.disable(Gl.POLYGON_OFFSET)
        gl.bindTexture(1, shadowMap); gl.bindFrame(main, width, height); (if (bare > 0f) bare else 0f).let { gl.clear(it, it, it, 1f) }
        val reach = s.eye.tall * width / height / 2; val sides = if (reach > 6.2f) 1 else 0
        gl.bindTexture(2, stone); gl.bindTexture(3, stoneRelief)
        bodies(s, figureP, s.eye.both, false)
        if (bare >= 0f) { gl.bindVertexArray(0); if (main != flat) gl.resolve(main, flat, width, height); finish(s, to, w, h); return }
        gl.bindTexture(4, wallColor); gl.bindTexture(5, wallRelief); gl.bindTexture(6, wallLight); gl.bindTexture(7, scarMap)
        share(wallP, s).run { i("tColor", 4); i("tRelief", 5); i("tLight", 6); i("tScar", 7); i("tStone", 2); gl.bindVertexArray(wall.vao); for (k in -sides..sides) { f("uShift", k * 12.6f); gl.drawElements(wall.count) } }
        share(stoneP, s).run { i("tStone", 2); i("tStoneRelief", 3); gl.bindVertexArray(masonry.vao); f("uShift", 0f); gl.drawElements(masonry.count); for (k in -sides..sides) if (k != 0) { f("uShift", k * 12.6f); gl.drawElements(masonryBays) } }
        share(groundP, s).run { gl.bindVertexArray(ground.vao); gl.drawElements(ground.count) }
        sky(s); shades(s); blades(s); motes(s); gl.bindVertexArray(0)
        if (main != flat) gl.resolve(main, flat, width, height)
        finish(s, to, w, h)
    }

    private fun bodies(s: Scene, p: Program, view: FloatArray, shadows: Boolean) {
        share(p, s, view); if (!shadows) { p.i("tStone", 2); p.i("tStoneRelief", 3) }
        for (c in s.casts) {
            if (!c.visible || shadows && !c.shadow) continue
            val pose = c.pose; if (pose != null) { p.i("uFixed", 0); p.v4v("uBone", pose.skin, pose.count * 3) } else { p.i("uFixed", 1); p.m4("uPlace", c.place) }
            if (!shadows) { p.v4("uState", c.crumbled, c.flash, c.doom, c.own); p.v3("uTint", c.tint); p.v4("uSeed", c.seed.x, c.seed.y, c.seed.z, c.beat); p.f("uGrain", c.grain); p.v4("uFace", c.face[0], c.face[1], c.face[2], c.face[3]) }
            val m = figure(c.figure); gl.bindVertexArray(m.vao); gl.drawElements(m.count)
        }
    }

    private fun sky(s: Scene) {
        val p = share(skyP, s); p.m4("uUnview", s.eye.inverse); p.v3("uHigh", s.high); p.v3("uLow", s.low); p.v4("uDisc", s.disc.x, s.disc.y, s.disc.z, s.discSize); p.v2("uNight", s.stars, s.shade)
        gl.depthMask(false); gl.bindVertexArray(empty); gl.drawArrays(Gl.TRIANGLES, 0, 3)
    }

    private fun shades(s: Scene) {
        blobs.start(); for (i in 0 until s.blobCount) { val k = i * 5; val b = s.blobs; blobs.data.putFloat(b[k]).putFloat(b[k + 1]).putFloat(0.30f).putFloat(b[k + 2]).putFloat(b[k + 3]).putFloat(b[k + 4]) }
        val n = blobs.send(); gl.enable(Gl.BLEND); gl.disable(Gl.CULL_FACE); if (n == 0) return
        share(blobP, s); gl.blend(Gl.ZERO, Gl.SRC_COLOR); gl.bindVertexArray(blobs.vao); gl.drawArraysInstanced(Gl.TRIANGLE_STRIP, 0, 4, n)
    }

    private fun blades(s: Scene) {
        if (s.blades.isEmpty()) return
        ribbon.start(); var first = true
        for (b in s.blades) { val n = b.xs.size; if (ribbon.left < n * 2 + 2) break; val t = b.age / b.life; val w = 0.62f * (1f - 0.55f * t)
            for (i in 0 until n) { val j = max(0, i - 1); val k = minOf(n - 1, i + 1); var dx = b.xs[k] - b.xs[j]; var dy = b.ys[k] - b.ys[j]; val l = max(hypot(dx, dy), 1e-4f); dx /= l; dy /= l; val u = i / (n - 1f); val lens = w * sin(Math.PI.toFloat() * clamp(u * 0.94f + 0.03f)).let { sqrt(it) }
                for (q in intArrayOf(-1, 1)) { fun put() { ribbon.data.putFloat(b.xs[i] - dy * lens * q).putFloat(b.ys[i] + dx * lens * q).putFloat(1.05f).putFloat(q.toFloat()).putFloat(u).putFloat(t).putFloat(b.strength) }; if (i == 0 && q == -1 && !first) put(); put(); if (i == n - 1 && q == 1) put() } }
            first = false }
        val n = ribbon.send(); share(bladeP, s); gl.blend(Gl.ONE, Gl.ONE); gl.disable(Gl.DEPTH_TEST); gl.bindVertexArray(ribbon.vao); gl.drawArrays(Gl.TRIANGLE_STRIP, 0, n); gl.enable(Gl.DEPTH_TEST)
    }

    private fun packed(v: Float): Byte = (sqrt(clamp(v * 0.25f)) * 255).toInt().toByte()

    private fun motes(s: Scene) {
        val m = s.motes; for (pass in 0..1) {
            motes.start(); val d = motes.data
            for (i in 0 until m.count) { val kind = m.kind[i].toInt(); val covers = kind == Motes.SMOKE || kind == Motes.FLAKE; if (covers != (pass == 0)) continue; if (lush < 1f && (i * 37 % 100) / 100f > lush && kind != Motes.FLAME) continue
                val t = m.age[i] / m.life[i]; val fade = (if (kind == Motes.FLAME) smooth(0f, 0.15f, t) else 1f) * (1f - smooth(0.55f, 1f, t)) * (if (kind == Motes.SMOKE) smooth(0f, 0.12f, t) else 1f)
                d.putFloat(m.x[i]).putFloat(m.y[i]).putFloat(m.z[i]).putFloat(m.size[i]); d.put(packed(m.r[i])).put(packed(m.g[i])).put(packed(m.b[i])).put((clamp(m.a[i] * fade) * 255).toInt().toByte())
                var a = m.turn[i]; var l = m.long[i]; if (kind == Motes.SPARK) { a = atan2(m.vy[i], m.vx[i]); l = clamp(hypot(m.vx[i], m.vy[i]) * m.long[i], 1.4f, 12f) }
                d.put((kotlin.math.cos(a) * 127).toInt().toByte()); d.put((sin(a) * 127).toInt().toByte()); d.put((l * 10).toInt().coerceIn(1, 127).toByte()); d.put(kind.toByte()) }
            if (pass == 1) for ((k, f) in s.flames.withIndex()) { if (motes.left == 0) break; d.putFloat(f[0]).putFloat(f[1]).putFloat(f[2]).putFloat(f[3]).put(FULL).put(FULL).put(FULL).put(FULL).put(127).put(0).put((7 + k % 2).toByte()).put(Motes.FLAME.toByte()) }
            val n = motes.send(); if (n == 0) continue
            val p = share(moteP, s); p.f("uOver", pass.toFloat()); if (pass == 0) gl.blend(Gl.SRC_ALPHA, Gl.ONE_MINUS_SRC_ALPHA) else gl.blend(Gl.ONE, Gl.ONE); gl.bindVertexArray(motes.vao); gl.drawArraysInstanced(Gl.TRIANGLE_STRIP, 0, 4, n)
        }
        gl.disable(Gl.BLEND); gl.enable(Gl.CULL_FACE); gl.depthMask(true)
    }

    /** What the blade did to the stone stays there for the rest of the night. */
    private fun carve(s: Scene) {
        if (!s.wipeScars && s.scars.isEmpty()) return
        gl.bindFrame(scarFrame, SCAR_W, SCAR_H); if (s.wipeScars) { gl.clear(0f, 0f, 0f, 0f, depth = false); s.wipeScars = false }
        gl.disable(Gl.DEPTH_TEST); gl.disable(Gl.CULL_FACE); gl.enable(Gl.BLEND); gl.blend(Gl.ONE, Gl.ONE); scarP.use()
        while (true) { val b = s.scars.removeFirstOrNull() ?: break; scar.start(); val n = b.xs.size
            for (i in 0 until n) { val j = max(0, i - 1); val k = minOf(n - 1, i + 1); var dx = b.xs[k] - b.xs[j]; var dy = b.ys[k] - b.ys[j]; val l = max(hypot(dx, dy), 1e-4f); dx /= l; dy /= l; val u = i / (n - 1f); val w = 0.085f * sqrt(sin(Math.PI.toFloat() * clamp(u * 0.96f + 0.02f))) * (0.8f + 0.35f * sin(i * 2.7f))
                for (q in intArrayOf(-1, 1)) scar.data.putFloat(b.xs[i] - dy * w * q).putFloat(b.ys[i] + dx * w * q).putFloat(q.toFloat()).putFloat(b.strength * (0.75f + 0.25f * sin(i * 5.1f))) }
            val c = scar.send(); gl.bindVertexArray(scar.vao); gl.drawArrays(Gl.TRIANGLE_STRIP, 0, c) }
        gl.disable(Gl.BLEND)
    }

    private fun aimShadow(s: Scene) {
        val l = if (s.sunColor.x > s.moonColor.x) s.sun else s.moon; val c = Vec(0f, 8f, 0f); Mat.lookAt(shadowView, Vec(c.x + l.x * 40, c.y + l.y * 40, c.z + l.z * 40), c, Vec(0f, 1f, 0f))
        Mat.ortho(shadowProjection, -9.5f, 9.5f, -10.5f, 10.5f, 15f, 65f); Mat.multiply(shadow, shadowProjection, shadowView)
    }

    private fun finish(s: Scene, to: Int, w: Int, h: Int) {
        gl.disable(Gl.DEPTH_TEST); gl.disable(Gl.CULL_FACE); gl.disable(Gl.BLEND); gl.bindVertexArray(empty)
        fun pass(p: Program, frame: Int, pw: Int, ph: Int, texture: Int) { gl.bindFrame(frame, pw, ph); gl.bindTexture(0, texture); p.use(); p.i("tColor", 0) }
        fun draw() = gl.drawArrays(Gl.TRIANGLES, 0, 3)
        pass(shrink, softF[0], q1w, q1h, color); shrink.v2("uStep", 1f / width, 1f / height); shrink.f("uFirst", 1f); draw()
        pass(shrink, softF[2], q2w, q2h, soft[0]); shrink.v2("uStep", 1f / q1w, 1f / q1h); shrink.f("uFirst", 0f); draw()
        pass(blur, softF[1], q1w, q1h, soft[0]); blur.v2("uStep", 1f / q1w, 0f); draw(); pass(blur, softF[0], q1w, q1h, soft[1]); blur.v2("uStep", 0f, 1f / q1h); draw()
        repeat(2) { k -> val r = 1f + k; pass(blur, softF[3], q2w, q2h, soft[2]); blur.v2("uStep", r / q2w, 0f); draw(); pass(blur, softF[2], q2w, q2h, soft[3]); blur.v2("uStep", 0f, r / q2h); draw() }
        gl.bindFrame(to, w, h); develop.use(); gl.bindTexture(0, color); gl.bindTexture(2, soft[0]); gl.bindTexture(3, soft[2]); develop.i("tColor", 0); develop.i("tSoft", 2); develop.i("tWide", 3)
        val c = s.screenCut; develop.v4("uCut", c[0], 1 - c[1], c[2], 1 - c[3]); develop.v4("uFeel", s.feel[0], s.feel[1], s.feel[2], s.feel[3]); develop.v3("uFrame", tmp.set(width.toFloat() / height, s.time % 7f, s.exposure)); draw()
        gl.bindTexture(0, 0); gl.bindTexture(2, 0); gl.bindTexture(3, 0)
    }
    private val tmp = Vec()

    companion object { private const val FULL: Byte = -1; const val HEAD = "#version 300 es\n"; const val SHADOW = 1536; const val SCAR_W = 512; const val SCAR_H = 820; private const val WALL_X = 126 }
}

/** Boxes of stone with their faces mapped onto the tiling stone picture. */
private class Blocks {
    private val v = Gl.bytes(28 * 4 * 6 * 90); private val i = Gl.bytes(12 * 6 * 90); var faces = 0; private set
    private val n = Vec(); private val t = Vec()

    fun box(x: Float, y: Float, z: Float, hx: Float, hy: Float, hz: Float, bright: Float, seed: Int, roll: Float = 0f) {
        val c = kotlin.math.cos(roll); val s = sin(roll); val ou = seed * 0.37f; val ov = seed * 0.61f
        for (f in 0 until 5) { // the back is never seen
            when (f) { 0 -> { n.set(0f, 0f, 1f); t.set(1f, 0f, 0f) } 1 -> { n.set(1f, 0f, 0f); t.set(0f, 0f, -1f) } 2 -> { n.set(-1f, 0f, 0f); t.set(0f, 0f, 1f) } 3 -> { n.set(0f, 1f, 0f); t.set(1f, 0f, 0f) } else -> { n.set(0f, -1f, 0f); t.set(1f, 0f, 0f) } }
            val bx = n.y * t.z - n.z * t.y; val by = n.z * t.x - n.x * t.z; val bz = n.x * t.y - n.y * t.x; val first = faces * 4
            for (k in 0..3) { val a = if (k == 0 || k == 3) -1f else 1f; val b = if (k < 2) -1f else 1f
                val px = (n.x + t.x * a + bx * b) * hx; val py = (n.y + t.y * a + by * b) * hy; val pz = (n.z + t.z * a + bz * b) * hz; val lu = (t.x * hx + t.y * hy + t.z * hz).let { kotlin.math.abs(it) } * a; val lv = (bx * hx + by * hy + bz * hz).let { kotlin.math.abs(it) } * b
                v.putFloat(x + px * c - py * s).putFloat(y + px * s + py * c).putFloat(z + pz); byte(n.x * c - n.y * s, n.x * s + n.y * c, n.z, bright); v.putFloat(ou + lu / 3.2f).putFloat(ov - lv / 3.2f); byte(t.x * c - t.y * s, t.x * s + t.y * c, t.z, 0f) }
            for (k in intArrayOf(0, 1, 2, 0, 2, 3)) i.putShort((first + k).toShort()); faces++
        }
    }
    private fun byte(a: Float, b: Float, c: Float, d: Float) { v.put((a * 127).toInt().toByte()).put((b * 127).toInt().toByte()).put((c * 127).toInt().toByte()).put((d * 127).toInt().toByte()) }
    fun done(): Pair<ByteBuffer, ByteBuffer> { v.flip(); i.flip(); return v to i }
}
