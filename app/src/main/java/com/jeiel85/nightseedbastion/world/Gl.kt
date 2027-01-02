package com.jeiel85.nightseedbastion.world

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The part of OpenGL ES 3.0 this game uses. On a phone `GLES30` stands behind it, on a PC (tools/desk) LWJGL does.
 * There is one body of drawing code, so what is seen on the PC is what the phone shows.
 */
interface Gl {
    fun program(vertex: String, fragment: String, name: String): Int
    fun use(program: Int)
    fun uniform(program: Int, name: String): Int
    fun set1i(at: Int, v: Int)
    fun set1f(at: Int, v: Float)
    fun set2f(at: Int, x: Float, y: Float)
    fun set3f(at: Int, x: Float, y: Float, z: Float)
    fun set4f(at: Int, x: Float, y: Float, z: Float, w: Float)
    fun set1fv(at: Int, v: FloatArray, count: Int)
    fun set3fv(at: Int, v: FloatArray, count: Int)
    fun set4fv(at: Int, v: FloatArray, count: Int)
    fun setMat4(at: Int, v: FloatArray, count: Int = 1)

    fun buffer(target: Int, data: ByteBuffer, usage: Int = STATIC): Int
    fun refill(target: Int, buffer: Int, data: ByteBuffer)
    fun bindBuffer(target: Int, buffer: Int)
    fun vertexArray(): Int
    fun bindVertexArray(id: Int)
    fun attribute(index: Int, size: Int, type: Int, normalized: Boolean, stride: Int, offset: Int, divisor: Int = 0)
    fun attributeInt(index: Int, size: Int, type: Int, stride: Int, offset: Int)
    fun drawElements(count: Int, offsetBytes: Int = 0, type: Int = UNSIGNED_SHORT)
    fun drawElementsInstanced(count: Int, offsetBytes: Int, instances: Int, type: Int = UNSIGNED_SHORT)
    fun drawArrays(mode: Int, first: Int, count: Int)
    fun drawArraysInstanced(mode: Int, first: Int, count: Int, instances: Int)

    fun texture(width: Int, height: Int, internal: Int, format: Int, type: Int, data: ByteBuffer?, filter: Int, wrap: Int, mips: Boolean = false, compare: Boolean = false): Int
    fun bindTexture(unit: Int, texture: Int)
    /** With [color] 0 only depth is drawn. With more than one of [samples] it has to be [resolve]d before it can be read. */
    fun frame(width: Int, height: Int, color: Int, depthTexture: Int, depthBuffer: Boolean, samples: Int = 1, colorFormat: Int = RGBA8): Int
    fun bindFrame(frame: Int, width: Int, height: Int)
    fun resolve(from: Int, to: Int, width: Int, height: Int)
    fun deleteFrame(frame: Int)
    fun deleteTexture(texture: Int)
    fun discardDepth()

    fun enable(what: Int)
    fun disable(what: Int)
    fun depthMask(on: Boolean)
    fun depthFunc(f: Int)
    fun colorMask(on: Boolean)
    fun blend(src: Int, dst: Int)
    fun cull(face: Int)
    fun polygonOffset(factor: Float, units: Float)
    fun clear(r: Float, g: Float, b: Float, a: Float, color: Boolean = true, depth: Boolean = true)
    fun hasExtension(name: String): Boolean
    fun error(): Int
    fun finish()

    companion object {
        const val ARRAY = 0x8892; const val ELEMENTS = 0x8893; const val STATIC = 0x88E4; const val DYNAMIC = 0x88E8
        const val BYTE = 0x1400; const val UNSIGNED_BYTE = 0x1401; const val SHORT = 0x1402; const val UNSIGNED_SHORT = 0x1403
        const val UNSIGNED_INT = 0x1405; const val FLOAT = 0x1406; const val HALF_FLOAT = 0x140B
        const val TRIANGLES = 4; const val TRIANGLE_STRIP = 5; const val POINTS = 0
        const val RGBA = 0x1908; const val RGB = 0x1907; const val RGBA8 = 0x8058; const val RGB8 = 0x8051; const val RED = 0x1903; const val R8 = 0x8229
        const val RGB10_A2 = 0x8059; const val INT_2_10_10_10_REV = 0x8368
        const val DEPTH = 0x1902; const val DEPTH24 = 0x81A6; const val DEPTH16 = 0x81A5
        const val LINEAR = 0x2601; const val NEAREST = 0x2600; const val CLAMP = 0x812F; const val REPEAT = 0x2901
        const val DEPTH_TEST = 0x0B71; const val CULL_FACE = 0x0B44; const val BLEND = 0x0BE2; const val POLYGON_OFFSET = 0x8037; const val ALPHA_TO_COVERAGE = 0x809E
        const val BACK = 0x0405; const val FRONT = 0x0404; const val LEQUAL = 0x0203; const val LESS = 0x0201; const val EQUAL = 0x0202
        const val ONE = 1; const val ZERO = 0; const val SRC_COLOR = 0x0300; const val SRC_ALPHA = 0x0302; const val ONE_MINUS_SRC_ALPHA = 0x0303

        fun bytes(size: Int): ByteBuffer = ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder())
    }
}

/** A shader program whose uniforms go by name; each is looked up once. */
class Program(val gl: Gl, vertex: String, fragment: String, name: String) {
    val id = gl.program(vertex, fragment, name)
    private val at = HashMap<String, Int>()
    fun at(name: String): Int = at.getOrPut(name) { gl.uniform(id, name) }
    fun use(): Program { gl.use(id); return this }
    fun f(name: String, v: Float) = gl.set1f(at(name), v)
    fun i(name: String, v: Int) = gl.set1i(at(name), v)
    fun v2(name: String, x: Float, y: Float) = gl.set2f(at(name), x, y)
    fun v3(name: String, v: Vec) = gl.set3f(at(name), v.x, v.y, v.z)
    fun v4(name: String, x: Float, y: Float, z: Float, w: Float) = gl.set4f(at(name), x, y, z, w)
    fun fv(name: String, v: FloatArray, count: Int = v.size) = gl.set1fv(at(name), v, count)
    fun v3v(name: String, v: FloatArray, count: Int = v.size / 3) = gl.set3fv(at(name), v, count)
    fun v4v(name: String, v: FloatArray, count: Int = v.size / 4) = gl.set4fv(at(name), v, count)
    fun m4(name: String, v: FloatArray, count: Int = 1) = gl.setMat4(at(name), v, count)
}
