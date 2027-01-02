package com.jeiel85.nightseedbastion.view

import android.opengl.GLES30
import com.jeiel85.nightseedbastion.world.Gl
import java.nio.Buffer
import java.nio.ByteBuffer

/** 기기의 OpenGL ES 3.0. PC 미리 보기(tools/desk/DeskGl.kt)와 같은 일을 한다. */
class DeviceGl : Gl {
    private val depths = HashMap<Int, IntArray>()
    private val maxSamples = IntArray(1).also { GLES30.glGetIntegerv(GLES30.GL_MAX_SAMPLES, it, 0) }[0]
    private val one = IntArray(1)
    private inline fun fresh(make: (IntArray) -> Unit): Int { make(one); return one[0] }

    override fun program(vertex: String, fragment: String, name: String): Int {
        fun shader(type: Int, text: String): Int {
            val s = GLES30.glCreateShader(type); GLES30.glShaderSource(s, text); GLES30.glCompileShader(s)
            GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, one, 0); check(one[0] != 0) { "$name: ${GLES30.glGetShaderInfoLog(s)}" }; return s
        }
        val v = shader(GLES30.GL_VERTEX_SHADER, vertex); val f = shader(GLES30.GL_FRAGMENT_SHADER, fragment); val p = GLES30.glCreateProgram()
        GLES30.glAttachShader(p, v); GLES30.glAttachShader(p, f); GLES30.glLinkProgram(p); GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, one, 0)
        check(one[0] != 0) { "$name: ${GLES30.glGetProgramInfoLog(p)}" }
        GLES30.glDeleteShader(v); GLES30.glDeleteShader(f); return p
    }
    override fun use(program: Int) = GLES30.glUseProgram(program)
    override fun uniform(program: Int, name: String) = GLES30.glGetUniformLocation(program, name)
    override fun set1i(at: Int, v: Int) = GLES30.glUniform1i(at, v)
    override fun set1f(at: Int, v: Float) = GLES30.glUniform1f(at, v)
    override fun set2f(at: Int, x: Float, y: Float) = GLES30.glUniform2f(at, x, y)
    override fun set3f(at: Int, x: Float, y: Float, z: Float) = GLES30.glUniform3f(at, x, y, z)
    override fun set4f(at: Int, x: Float, y: Float, z: Float, w: Float) = GLES30.glUniform4f(at, x, y, z, w)
    override fun set1fv(at: Int, v: FloatArray, count: Int) = GLES30.glUniform1fv(at, count, v, 0)
    override fun set3fv(at: Int, v: FloatArray, count: Int) = GLES30.glUniform3fv(at, count, v, 0)
    override fun set4fv(at: Int, v: FloatArray, count: Int) = GLES30.glUniform4fv(at, count, v, 0)
    override fun setMat4(at: Int, v: FloatArray, count: Int) = GLES30.glUniformMatrix4fv(at, count, false, v, 0)

    override fun buffer(target: Int, data: ByteBuffer, usage: Int): Int {
        val b = fresh { GLES30.glGenBuffers(1, it, 0) }; GLES30.glBindBuffer(target, b); GLES30.glBufferData(target, data.remaining(), data, usage); return b
    }
    override fun refill(target: Int, buffer: Int, data: ByteBuffer) { GLES30.glBindBuffer(target, buffer); GLES30.glBufferData(target, data.remaining(), data, GLES30.GL_DYNAMIC_DRAW) }
    override fun bindBuffer(target: Int, buffer: Int) = GLES30.glBindBuffer(target, buffer)
    override fun vertexArray() = fresh { GLES30.glGenVertexArrays(1, it, 0) }
    override fun bindVertexArray(id: Int) = GLES30.glBindVertexArray(id)
    override fun attribute(index: Int, size: Int, type: Int, normalized: Boolean, stride: Int, offset: Int, divisor: Int) {
        GLES30.glEnableVertexAttribArray(index); GLES30.glVertexAttribPointer(index, size, type, normalized, stride, offset); GLES30.glVertexAttribDivisor(index, divisor)
    }
    override fun attributeInt(index: Int, size: Int, type: Int, stride: Int, offset: Int) { GLES30.glEnableVertexAttribArray(index); GLES30.glVertexAttribIPointer(index, size, type, stride, offset) }
    override fun drawElements(count: Int, offsetBytes: Int, type: Int) = GLES30.glDrawElements(GLES30.GL_TRIANGLES, count, type, offsetBytes)
    override fun drawElementsInstanced(count: Int, offsetBytes: Int, instances: Int, type: Int) = GLES30.glDrawElementsInstanced(GLES30.GL_TRIANGLES, count, type, offsetBytes, instances)
    override fun drawArrays(mode: Int, first: Int, count: Int) = GLES30.glDrawArrays(mode, first, count)
    override fun drawArraysInstanced(mode: Int, first: Int, count: Int, instances: Int) = GLES30.glDrawArraysInstanced(mode, first, count, instances)

    override fun texture(width: Int, height: Int, internal: Int, format: Int, type: Int, data: ByteBuffer?, filter: Int, wrap: Int, mips: Boolean, compare: Boolean): Int {
        val t = fresh { GLES30.glGenTextures(1, it, 0) }; val target = GLES30.GL_TEXTURE_2D; GLES30.glBindTexture(target, t); GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 1)
        GLES30.glTexImage2D(target, 0, internal, width, height, 0, format, type, data as Buffer?); if (mips) GLES30.glGenerateMipmap(target)
        GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_MIN_FILTER, if (mips) GLES30.GL_LINEAR_MIPMAP_LINEAR else filter); GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_MAG_FILTER, filter)
        GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_WRAP_S, wrap); GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_WRAP_T, wrap)
        if (compare) { GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_COMPARE_MODE, GLES30.GL_COMPARE_REF_TO_TEXTURE); GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_COMPARE_FUNC, GLES30.GL_LEQUAL) }
        return t
    }
    override fun bindTexture(unit: Int, texture: Int) { GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture) }

    override fun frame(width: Int, height: Int, color: Int, depthTexture: Int, depthBuffer: Boolean, samples: Int, colorFormat: Int): Int {
        val fb = GLES30.GL_FRAMEBUFFER; val f = fresh { GLES30.glGenFramebuffers(1, it, 0) }; GLES30.glBindFramebuffer(fb, f); val many = minOf(samples, maxSamples); val kept = ArrayList<Int>()
        fun store(format: Int, attachment: Int) {
            val r = fresh { GLES30.glGenRenderbuffers(1, it, 0) }; kept += r; GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, r)
            if (many > 1) GLES30.glRenderbufferStorageMultisample(GLES30.GL_RENDERBUFFER, many, format, width, height) else GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, format, width, height)
            GLES30.glFramebufferRenderbuffer(fb, attachment, GLES30.GL_RENDERBUFFER, r)
        }
        if (samples > 1) store(colorFormat, GLES30.GL_COLOR_ATTACHMENT0) else if (color != 0) GLES30.glFramebufferTexture2D(fb, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, color, 0)
        if (depthTexture != 0) GLES30.glFramebufferTexture2D(fb, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, depthTexture, 0)
        if (depthBuffer) store(GLES30.GL_DEPTH_COMPONENT24, GLES30.GL_DEPTH_ATTACHMENT)
        if (color == 0 && samples <= 1) { GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0); GLES30.glReadBuffer(GLES30.GL_NONE) }
        val state = GLES30.glCheckFramebufferStatus(fb); check(state == GLES30.GL_FRAMEBUFFER_COMPLETE) { "frame $width×$height: $state" }
        if (kept.isNotEmpty()) depths[f] = kept.toIntArray()
        return f
    }
    override fun bindFrame(frame: Int, width: Int, height: Int) { GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, frame); GLES30.glViewport(0, 0, width, height) }
    override fun resolve(from: Int, to: Int, width: Int, height: Int) {
        GLES30.glBindFramebuffer(GLES30.GL_READ_FRAMEBUFFER, from); GLES30.glBindFramebuffer(GLES30.GL_DRAW_FRAMEBUFFER, to)
        GLES30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GLES30.GL_COLOR_BUFFER_BIT, GLES30.GL_NEAREST)
        // 타일 방식 그래픽 칩이 다 쓴 것을 메모리로 옮기지 않게 한다.
        GLES30.glInvalidateFramebuffer(GLES30.GL_READ_FRAMEBUFFER, 2, SPENT, 0)
    }
    override fun deleteFrame(frame: Int) { one[0] = frame; GLES30.glDeleteFramebuffers(1, one, 0); depths.remove(frame)?.let { GLES30.glDeleteRenderbuffers(it.size, it, 0) } }
    override fun deleteTexture(texture: Int) { one[0] = texture; GLES30.glDeleteTextures(1, one, 0) }
    override fun discardDepth() = GLES30.glInvalidateFramebuffer(GLES30.GL_FRAMEBUFFER, 1, DEPTH_ONLY, 0)

    override fun enable(what: Int) = GLES30.glEnable(what)
    override fun disable(what: Int) = GLES30.glDisable(what)
    override fun depthMask(on: Boolean) = GLES30.glDepthMask(on)
    override fun depthFunc(f: Int) = GLES30.glDepthFunc(f)
    override fun colorMask(on: Boolean) = GLES30.glColorMask(on, on, on, on)
    override fun blend(src: Int, dst: Int) = GLES30.glBlendFuncSeparate(src, dst, GLES30.GL_ZERO, GLES30.GL_ONE)
    override fun cull(face: Int) = GLES30.glCullFace(face)
    override fun polygonOffset(factor: Float, units: Float) = GLES30.glPolygonOffset(factor, units)
    override fun clear(r: Float, g: Float, b: Float, a: Float, color: Boolean, depth: Boolean) { GLES30.glClearColor(r, g, b, a); GLES30.glClear((if (color) GLES30.GL_COLOR_BUFFER_BIT else 0) or (if (depth) GLES30.GL_DEPTH_BUFFER_BIT else 0)) }
    override fun hasExtension(name: String) = GLES30.glGetString(GLES30.GL_EXTENSIONS)?.contains(name) == true
    override fun error() = GLES30.glGetError()
    override fun finish() = GLES30.glFinish()

    /** 그림틀에 그린 것을 읽어 온다(아래 줄부터, RGBA). */
    fun read(frame: Int, width: Int, height: Int): ByteBuffer {
        val b = Gl.bytes(width * height * 4); GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, frame); GLES30.glPixelStorei(GLES30.GL_PACK_ALIGNMENT, 1)
        GLES30.glReadPixels(0, 0, width, height, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, b); return b
    }

    private companion object { val SPENT = intArrayOf(GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_DEPTH_ATTACHMENT); val DEPTH_ONLY = intArrayOf(GLES30.GL_DEPTH_ATTACHMENT) }
}
