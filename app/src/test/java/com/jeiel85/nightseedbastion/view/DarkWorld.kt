package com.jeiel85.nightseedbastion.view

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.siege.Happening
import com.jeiel85.nightseedbastion.siege.Kind
import com.jeiel85.nightseedbastion.siege.Siege
import com.jeiel85.nightseedbastion.world.Battlefield
import com.jeiel85.nightseedbastion.world.Gl
import com.jeiel85.nightseedbastion.world.Hour
import com.jeiel85.nightseedbastion.world.Picture
import com.jeiel85.nightseedbastion.world.Source
import com.jeiel85.nightseedbastion.world.Standing
import com.jeiel85.nightseedbastion.world.View
import java.io.File
import java.lang.reflect.Proxy
import java.nio.ByteBuffer

/** A graphics chip that says yes to everything and draws nothing. */
fun noGl(): Gl = Proxy.newProxyInstance(Gl::class.java.classLoader, arrayOf(Gl::class.java)) { _, m, _ ->
    when (m.returnType) { Int::class.javaPrimitiveType -> 1; Boolean::class.javaPrimitiveType -> true; Float::class.javaPrimitiveType -> 0f; String::class.java -> ""; else -> null }
} as Gl

/** The assets as they lie in the project; pictures are not needed where nothing is drawn. */
object Loose : Source {
    private val folder = listOf(File("src/main/assets/world"), File("app/src/main/assets/world")).first { it.isDirectory }
    override fun open(name: String): ByteBuffer = File(folder, name).readBytes().let { Gl.bytes(it.size).put(it).also { b -> b.flip() } }
    override fun picture(name: String) = Picture(1, 1, Gl.bytes(4))
}

/** The real night behind the real screens, only that nobody sees it. [go] lets time pass; [behind] is a picture from tools/desk to put there instead. */
class DarkWorld(behind: File? = null) : World {
    var behind by mutableStateOf(behind)
    val field = Battlefield(noGl(), Loose).also { it.stage.resize(1080, 2400) }
    override var ready by mutableStateOf(true); private set
    override var glance by mutableStateOf<Glance?>(null); private set
    override var places by mutableStateOf(FloatArray(Battlefield.PLACES)); private set
    override var tell: (Happening) -> Unit = {}
    override var paused = false; override var calm = false; override var dim = 0f; override var lift = 0f
    private var tonight: Siege? = null

    fun size(w: Int, h: Int) { field.stage.resize(w, h); look() }
    private fun look() { field.scene.eye.settle(field.stage.width / field.stage.height.toFloat()); places = FloatArray(Battlefield.PLACES).also(field::places); glance = tonight?.let { Glance(it, places) } }
    fun go(seconds: Float) { repeat((seconds * 60).toInt()) { field.paused = paused; field.lift = lift; field.update(1 / 60f) }; look(); while (true) tell(field.told.removeFirstOrNull() ?: break) }

    override fun look(view: View, hour: Hour, seconds: Float) { field.cutTo(view); field.turnTo(hour, 0f); field.update(1 / 60f); look() }
    override fun build(all: List<Standing>, sudden: Boolean) = field.build(all, sudden)
    override fun core(share: Float) { field.coreLeft = share }
    override fun begin(siege: Siege) { tonight = siege; field.begin(siege); look() }
    override fun end() { tonight = null; field.end(); glance = null }
    override fun idle() { tonight = null; field.idle(); glance = null }
    override fun exhibit(kind: Kind?, work: BuildingType?, known: Boolean) = field.exhibit(kind, work, known)
    override fun finger(x: Float, y: Float, first: Boolean) = field.finger(x, y, first)
    override fun lift() { field.lift() }
    override fun drop() = field.drop()
    override fun sweep() { tonight?.sweep() }
    override fun mark() { tonight?.mark() }
    override fun choose(b: Blessing) { tonight?.choose(b); look() }
    override fun resume() = Unit
    override fun pause() = Unit
    @Composable override fun Picture(modifier: Modifier) {
        if (behind?.exists() == true) Image(remember(behind) { BitmapFactory.decodeFile(behind!!.path).asImageBitmap() }, null, modifier, contentScale = ContentScale.FillBounds)
        else Box(modifier.background(Brush.verticalGradient(listOf(Color(0xFF1B2433), Color(0xFF0B0F18)))))
    }
}
