package desk

import com.jeiel85.nightseedbastion.world.Gl
import com.jeiel85.nightseedbastion.world.Picture
import com.jeiel85.nightseedbastion.world.Source
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL43C.*
import java.awt.image.BufferedImage
import java.io.File
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import javax.imageio.ImageIO

/** PC에서 같은 그리기 코드를 돌리는 쪽. 창은 띄우지 않는다. */
class DeskGl : Gl {
    init {
        check(glfwInit()); glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE); glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 4); glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 5); glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE)
        val w = glfwCreateWindow(64, 64, "desk", 0, 0); check(w != 0L) { "창을 만들지 못했습니다" }; glfwMakeContextCurrent(w); GL.createCapabilities(); println(glGetString(GL_RENDERER))
    }
    override fun program(vertex: String, fragment: String, name: String): Int {
        // For strict.py, which lets a browser judge them by the rules a phone keeps.
        System.getenv("GLSL_DUMP")?.let { d -> java.io.File(d).mkdirs(); val n = name.replace(Regex("[^A-Za-z0-9+-]"), "_"); java.io.File(d, "$n.vert").writeText(vertex); java.io.File(d, "$n.frag").writeText(fragment) }
        System.getenv("GLSL_DUMP")?.let { d -> File(d).mkdirs(); val n = name.replace(Regex("[^A-Za-z0-9+-]"), "_"); File(d, "$n.vert").writeText(vertex); File(d, "$n.frag").writeText(fragment) }
        fun make(type: Int, src: String): Int { val s = glCreateShader(type); glShaderSource(s, src); glCompileShader(s); if (glGetShaderi(s, GL_COMPILE_STATUS) == 0) error("$name ${if (type == GL_VERTEX_SHADER) "vert" else "frag"}\n" + glGetShaderInfoLog(s) + src.lines().withIndex().joinToString("\n") { "${it.index + 1}: ${it.value}" }.take(0)); return s }
        val p = glCreateProgram(); glAttachShader(p, make(GL_VERTEX_SHADER, vertex)); glAttachShader(p, make(GL_FRAGMENT_SHADER, fragment)); glLinkProgram(p)
        check(glGetProgrami(p, GL_LINK_STATUS) != 0) { "$name\n" + glGetProgramInfoLog(p) }; return p
    }
    override fun use(program: Int) = glUseProgram(program)
    override fun uniform(program: Int, name: String) = glGetUniformLocation(program, name)
    override fun set1i(at: Int, v: Int) = glUniform1i(at, v)
    override fun set1f(at: Int, v: Float) = glUniform1f(at, v)
    override fun set2f(at: Int, x: Float, y: Float) = glUniform2f(at, x, y)
    override fun set3f(at: Int, x: Float, y: Float, z: Float) = glUniform3f(at, x, y, z)
    override fun set4f(at: Int, x: Float, y: Float, z: Float, w: Float) = glUniform4f(at, x, y, z, w)
    override fun set1fv(at: Int, v: FloatArray, count: Int) = glUniform1fv(at, v.copyOf(count))
    override fun set3fv(at: Int, v: FloatArray, count: Int) = glUniform3fv(at, v.copyOf(count * 3))
    override fun set4fv(at: Int, v: FloatArray, count: Int) = glUniform4fv(at, v.copyOf(count * 4))
    override fun setMat4(at: Int, v: FloatArray, count: Int) = glUniformMatrix4fv(at, false, v)
    override fun buffer(target: Int, data: ByteBuffer, usage: Int): Int { val b = glGenBuffers(); glBindBuffer(target, b); glBufferData(target, data, usage); return b }
    override fun refill(target: Int, buffer: Int, data: ByteBuffer) { glBindBuffer(target, buffer); glBufferData(target, data, GL_DYNAMIC_DRAW) }
    override fun bindBuffer(target: Int, buffer: Int) = glBindBuffer(target, buffer)
    override fun vertexArray() = glGenVertexArrays()
    override fun bindVertexArray(id: Int) = glBindVertexArray(id)
    override fun attribute(index: Int, size: Int, type: Int, normalized: Boolean, stride: Int, offset: Int, divisor: Int) { glEnableVertexAttribArray(index); glVertexAttribPointer(index, size, type, normalized, stride, offset.toLong()); glVertexAttribDivisor(index, divisor) }
    override fun attributeInt(index: Int, size: Int, type: Int, stride: Int, offset: Int) { glEnableVertexAttribArray(index); glVertexAttribIPointer(index, size, type, stride, offset.toLong()) }
    override fun drawElements(count: Int, offsetBytes: Int, type: Int) = glDrawElements(GL_TRIANGLES, count, type, offsetBytes.toLong())
    override fun drawElementsInstanced(count: Int, offsetBytes: Int, instances: Int, type: Int) = glDrawElementsInstanced(GL_TRIANGLES, count, type, offsetBytes.toLong(), instances)
    override fun drawArrays(mode: Int, first: Int, count: Int) = glDrawArrays(mode, first, count)
    override fun drawArraysInstanced(mode: Int, first: Int, count: Int, instances: Int) = glDrawArraysInstanced(mode, first, count, instances)
    override fun texture(width: Int, height: Int, internal: Int, format: Int, type: Int, data: ByteBuffer?, filter: Int, wrap: Int, mips: Boolean, compare: Boolean): Int {
        val t = glGenTextures(); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1); glTexImage2D(GL_TEXTURE_2D, 0, internal, width, height, 0, format, type, data)
        if (mips) glGenerateMipmap(GL_TEXTURE_2D)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, if (mips) GL_LINEAR_MIPMAP_LINEAR else filter); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap)
        if (compare) { glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL) }
        return t
    }
    override fun bindTexture(unit: Int, texture: Int) { glActiveTexture(GL_TEXTURE0 + unit); glBindTexture(GL_TEXTURE_2D, texture) }
    override fun frame(width: Int, height: Int, color: Int, depthTexture: Int, depthBuffer: Boolean, samples: Int, colorFormat: Int): Int {
        val f = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, f)
        if (samples > 1) { val c = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, c); glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, colorFormat, width, height); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, c) }
        else if (color != 0) glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, color, 0)
        if (depthTexture != 0) glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, depthTexture, 0)
        if (depthBuffer) { val d = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, d); if (samples > 1) glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_DEPTH_COMPONENT24, width, height) else glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, width, height); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, d) }
        if (color == 0 && samples <= 1) { glDrawBuffer(GL_NONE); glReadBuffer(GL_NONE) }
        check(glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE) { "그림틀이 완전하지 않습니다" }; return f
    }
    override fun bindFrame(frame: Int, width: Int, height: Int) { glBindFramebuffer(GL_FRAMEBUFFER, frame); glViewport(0, 0, width, height) }
    override fun resolve(from: Int, to: Int, width: Int, height: Int) { glBindFramebuffer(GL_READ_FRAMEBUFFER, from); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, to); glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GL_COLOR_BUFFER_BIT, GL_NEAREST) }
    override fun deleteFrame(frame: Int) = glDeleteFramebuffers(frame)
    override fun deleteTexture(texture: Int) = glDeleteTextures(texture)
    override fun discardDepth() {}
    override fun enable(what: Int) = glEnable(what)
    override fun disable(what: Int) = glDisable(what)
    override fun depthMask(on: Boolean) = glDepthMask(on)
    override fun depthFunc(f: Int) = glDepthFunc(f)
    override fun colorMask(on: Boolean) = glColorMask(on, on, on, on)
    override fun blend(src: Int, dst: Int) = glBlendFuncSeparate(src, dst, GL_ZERO, GL_ONE)
    override fun cull(face: Int) = glCullFace(face)
    override fun polygonOffset(factor: Float, units: Float) = glPolygonOffset(factor, units)
    override fun clear(r: Float, g: Float, b: Float, a: Float, color: Boolean, depth: Boolean) { glClearColor(r, g, b, a); glClear((if (color) GL_COLOR_BUFFER_BIT else 0) or (if (depth) GL_DEPTH_BUFFER_BIT else 0)) }
    override fun hasExtension(name: String) = name in setOf("GL_EXT_color_buffer_half_float", "GL_EXT_color_buffer_float")
    override fun error() = glGetError()
    override fun finish() = glFinish()

    fun save(frame: Int, width: Int, height: Int, to: File) {
        val b = Gl.bytes(width * height * 4); glBindFramebuffer(GL_FRAMEBUFFER, frame); glPixelStorei(GL_PACK_ALIGNMENT, 1); glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, b)
        val im = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until height) for (x in 0 until width) { val i = ((height - 1 - y) * width + x) * 4; im.setRGB(x, y, (b.get(i).toInt() and 255 shl 16) or (b.get(i + 1).toInt() and 255 shl 8) or (b.get(i + 2).toInt() and 255)) }
        to.parentFile?.mkdirs(); ImageIO.write(im, if (to.extension == "jpg") "jpg" else "png", to)
    }
}

class Folder(private val root: File) : Source {
    override fun open(name: String): ByteBuffer { val b = FileChannel.open(File(root, name).toPath(), StandardOpenOption.READ).use { c -> Gl.bytes(c.size().toInt()).also { while (it.hasRemaining() && c.read(it) >= 0) Unit } }; b.flip(); return b }
    override fun picture(name: String): Picture {
        val im = ImageIO.read(File(root, name)); val px = im.getRGB(0, 0, im.width, im.height, null, 0, im.width); val b = Gl.bytes(px.size * 4)
        for (p in px) b.put((p shr 16).toByte()).put((p shr 8).toByte()).put(p.toByte()).put((p shr 24).toByte()); b.flip(); return Picture(im.width, im.height, b)
    }
}
