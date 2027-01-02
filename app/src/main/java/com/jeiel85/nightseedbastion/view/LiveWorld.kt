package com.jeiel85.nightseedbastion.view

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceHolder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.edit
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.siege.Happening
import com.jeiel85.nightseedbastion.siege.Kind
import com.jeiel85.nightseedbastion.siege.Siege
import com.jeiel85.nightseedbastion.world.Battlefield
import com.jeiel85.nightseedbastion.world.Gl
import com.jeiel85.nightseedbastion.world.Hour
import com.jeiel85.nightseedbastion.world.Source
import com.jeiel85.nightseedbastion.world.Standing
import com.jeiel85.nightseedbastion.world.View
import android.graphics.BitmapFactory
import com.jeiel85.nightseedbastion.world.Picture
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10
import kotlin.math.min

/**
 * The wall itself. The night is counted and drawn on the drawing thread; the screen is handed one [Glance] a picture.
 * [broken] is called once, on the main thread, when it turns out that this device cannot draw it.
 */
class LiveWorld(private val app: Context, private val kept: SharedPreferences, private val broken: () -> Unit) : World, GLSurfaceView.Renderer, Choreographer.FrameCallback {
    override var ready by mutableStateOf(false); private set
    override var glance by mutableStateOf<Glance?>(null); private set
    override var places by mutableStateOf(FloatArray(Battlefield.PLACES)); private set
    override var tell: (Happening) -> Unit = {}
    @Volatile override var paused = false
    @Volatile override var calm = false
    @Volatile override var dim = 0f
    @Volatile override var lift = 0f

    private val main = Handler(Looper.getMainLooper())
    private val orders = ConcurrentLinkedQueue<(Battlefield) -> Unit>()
    private val told = ConcurrentLinkedQueue<Happening>(); @Volatile private var newest: Glance? = null; @Volatile private var spots = FloatArray(Battlefield.PLACES); private val posted = AtomicBoolean(false)
    private var view: GLSurfaceView? = null; private var visible = false; private var asked = 0L
    /** When the glass was last touched: left alone for a while, the picture is drawn less often to spare the battery. */
    @Volatile private var touched = System.nanoTime()

    // What was last asked for. A device may take the drawing surface away, and then all of it is asked for again.
    @Volatile private var seen = Triple(View.TITLE, Hour.NIGHT, 0f); @Volatile private var standing: List<Standing> = emptyList(); @Volatile private var tonight: Siege? = null
    @Volatile private var idling = false; @Volatile private var exhibited: Triple<Kind?, BuildingType?, Boolean>? = null; @Volatile private var heart = 1f

    // Only touched on the drawing thread.
    private var field: Battlefield? = null; private val pace = Pace(kept.getInt(KEY, Pace.NEW)); private var width = 0; private var height = 0; private var before = 0L; private var dead = false; private var darkness = 0f; private var raised = 0f

    private val source = object : Source {
        override fun open(name: String): ByteBuffer = app.assets.open("world/$name").use { s -> val a = s.readBytes(); Gl.bytes(a.size).put(a).also { it.flip() } }
        override fun picture(name: String): Picture {
            val b = app.assets.open("world/$name").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inPremultiplied = false }) } ?: error("$name cannot be read")
            val pixels = Gl.bytes(b.width * b.height * 4); b.copyPixelsToBuffer(pixels); pixels.flip(); return Picture(b.width, b.height, pixels).also { b.recycle() }
        }
    }

    private fun order(o: (Battlefield) -> Unit) { orders += o }
    private fun touch(o: (Battlefield) -> Unit) { touched = System.nanoTime(); orders += o }
    override fun look(view: View, hour: Hour, seconds: Float) { seen = Triple(view, hour, 0f); touch { it.view = view; it.turnTo(hour, seconds) } }
    override fun build(all: List<Standing>, sudden: Boolean) { standing = all; touch { it.build(all, sudden) } }
    override fun core(share: Float) { heart = share; order { it.coreLeft = share } }
    override fun begin(siege: Siege) { tonight = siege; idling = false; touch { it.begin(siege) } }
    override fun end() { tonight = null; idling = false; newest = null; glance = null; order { it.end(); newest = null; it.build(standing, true) } }
    override fun idle() { tonight = null; idling = true; newest = null; glance = null; order { it.build(standing, true); it.idle(); newest = null } }
    override fun exhibit(kind: Kind?, work: BuildingType?, known: Boolean) { exhibited = if (kind == null && work == null) null else Triple(kind, work, known); touch { it.exhibit(kind, work, known) } }
    override fun finger(x: Float, y: Float, first: Boolean) = touch { it.finger(x, y, first) }
    override fun lift() = touch { it.lift() }
    override fun drop() = touch { it.drop() }
    override fun sweep() = touch { it.siege?.sweep() }
    override fun mark() = touch { it.siege?.mark() }
    override fun choose(b: Blessing) = touch { it.siege?.choose(b) }

    override fun resume() { visible = true; view?.onResume(); Choreographer.getInstance().run { removeFrameCallback(this@LiveWorld); postFrameCallback(this@LiveWorld) } }
    override fun pause() { visible = false; Choreographer.getInstance().removeFrameCallback(this); view?.onPause() }

    /** How far apart the screen really changes, and whether the device runs hot. */
    @Volatile private var beat = 16_666_667L; private var last = 0L
    private val power = app.getSystemService(PowerManager::class.java); @Volatile private var hot = false; private var felt = 0L

    private fun interval(): Long {
        val quiet = hot || tonight == null && System.nanoTime() - touched > QUIET_AFTER
        return if (pace.crawling) 1_000_000_000L / Pace.CRAWL else if (quiet) 1_000_000_000L / 30 else 1_000_000_000L / 60
    }
    override fun doFrame(now: Long) {
        if (!visible) return
        val d = now - last; last = now; if (d in 4_000_000L..40_000_000L) beat = min(d, beat + beat / 200)
        if (Build.VERSION.SDK_INT >= 29 && now - felt > 5_000_000_000L) { felt = now; hot = power.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE }
        if (now - asked > interval() - EARLY) { asked = now; view?.requestRender() }
        Choreographer.getInstance().postFrameCallback(this)
    }

    @Composable override fun Picture(modifier: Modifier) {
        AndroidView({ c ->
            GLSurfaceView(c).also { v ->
                v.setEGLContextClientVersion(3); v.setEGLConfigChooser(::plain); v.preserveEGLContextOnPause = true
                v.setRenderer(this); v.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY; view = v; if (!visible) v.onPause()
                // On a 90 Hz screen sixty pictures do not fall evenly. Saying what is wanted lets the device choose.
                if (Build.VERSION.SDK_INT >= 30) v.holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(h: SurfaceHolder) { h.surface.setFrameRate(60f, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT) }
                    override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, t: Int) = Unit
                    override fun surfaceDestroyed(h: SurfaceHolder) = Unit
                })
            }
        }, modifier, onRelease = { if (view === it) view = null })
    }

    /**
     * Colour only: the wall brings its own depth. Android's own chooser throws on the drawing thread, and with that ends the app,
     * where no format has exactly the bits asked for; a format with alpha does as well, as the window is opaque anyway.
     */
    private fun plain(egl: EGL10, display: EGLDisplay): EGLConfig {
        val wanted = intArrayOf(EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT, EGL10.EGL_SURFACE_TYPE, EGL10.EGL_WINDOW_BIT, EGL10.EGL_NONE)
        val n = IntArray(1); egl.eglChooseConfig(display, wanted, null, 0, n); val all = arrayOfNulls<EGLConfig>(n[0]); egl.eglChooseConfig(display, wanted, all, all.size, n)
        fun bits(c: EGLConfig, what: Int) = IntArray(1).also { egl.eglGetConfigAttrib(display, c, what, it) }[0]
        return all.filterNotNull().minByOrNull { c -> bits(c, EGL10.EGL_RED_SIZE) * 1000 + bits(c, EGL10.EGL_SAMPLES) * 100 + bits(c, EGL10.EGL_ALPHA_SIZE) * 10 + bits(c, EGL10.EGL_DEPTH_SIZE) / 8 + bits(c, EGL10.EGL_STENCIL_SIZE) / 8 } ?: error("no format for the picture")
    }

    override fun onSurfaceCreated(unused: GL10?, config: EGLConfig?) = safely {
        before = 0L; val f = Battlefield(DeviceGl(), source); field = f; width = 0; orders.clear()
        f.coreLeft = heart; f.turnTo(seen.second, 0f); f.build(standing, true); f.cutTo(seen.first)
        val s = tonight; if (s != null) f.begin(s) else if (idling) f.idle(); exhibited?.let { (k, w, known) -> f.exhibit(k, w, known) }
    }
    override fun onSurfaceChanged(unused: GL10?, w: Int, h: Int) = safely { width = w; height = h; fit() }

    private fun fit() {
        val f = field ?: return; val d = pace.detail; val k = min(1f, d.lines / maxOf(width, height).toFloat())
        f.stage.samples = d.samples; f.stage.lush = d.lush; f.stage.resize((width * k).toInt().coerceAtLeast(2), (height * k).toInt().coerceAtLeast(2))
    }

    override fun onDrawFrame(unused: GL10?) = safely {
        val f = field ?: return@safely; if (width == 0) return@safely
        val now = System.nanoTime(); val dt = if (before == 0L) 1 / 60f else (now - before) / 1e9f; before = now
        while (true) (orders.poll() ?: break)(f)
        val k = 1f - kotlin.math.exp(-9f * min(dt, 0.1f)); darkness += (dim - darkness) * k; raised += (lift - raised) * k
        f.paused = paused; f.calm = calm; f.lift = raised; f.scene.feel[3] = darkness; f.update(dt)
        f.stage.render(f.scene, 0, width, height)
        // Pictures go out with the beat of the screen, so what is asked for comes out as a whole number of beats.
        val one = beat; val due = ((interval() - EARLY + one - 1) / one).coerceAtLeast(1) * one; val memo = pace.memo
        if (pace.passed(dt * 1000, due / 1e6f)) { fit(); Log.i(TAG, "detail ${pace.tier}${if (pace.crawling) ", slow" else ""}") }
        if (pace.memo != memo) kept.edit { putInt(KEY, pace.memo) }
        while (true) told += f.told.removeFirstOrNull() ?: break
        val p = FloatArray(Battlefield.PLACES); f.places(p); spots = p; val s = f.siege; newest = if (s != null && s === tonight) Glance(s, p) else null
        if (posted.compareAndSet(false, true)) main.post(::hand)
    }

    /** Taken over on the main thread. */
    private fun hand() {
        posted.set(false); val g = newest; glance = if (g != null && g.of === tonight) g else null; if (!spots.contentEquals(places)) places = spots; ready = true
        while (true) tell(told.poll() ?: break)
    }

    /** What cannot be drawn must not take the game with it: what was saved stays saved. */
    private inline fun safely(body: () -> Unit) {
        if (dead) return
        try { body() } catch (e: RuntimeException) { dead = true; Log.e(TAG, "cannot draw the wall", e); main.post(broken) } catch (e: OutOfMemoryError) { dead = true; Log.e(TAG, "no memory for the wall", e); main.post(broken) }
    }

    companion object {
        private const val TAG = "Bastion"; private const val KEY = "wall_detail"; private const val EARLY = 4_000_000L; private const val QUIET_AFTER = 20_000_000_000L; private const val EGL_OPENGL_ES3_BIT = 0x40
        /** Whether this device can draw it at all (OpenGL ES 3.0). */
        fun fits(context: Context) = context.getSystemService(ActivityManager::class.java).deviceConfigurationInfo.reqGlEsVersion >= 0x30000
    }
}
