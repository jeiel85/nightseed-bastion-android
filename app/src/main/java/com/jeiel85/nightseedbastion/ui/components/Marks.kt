package com.jeiel85.nightseedbastion.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.ui.theme.Night
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A moon as far as it is lit, [lit] from 0 to 1, waxing from the right. */
fun DrawScope.moon(at: Offset, r: Float, lit: Float, light: Color, dark: Color) {
    drawCircle(dark, r, at)
    if (lit <= 0.02f) return
    if (lit >= 0.98f) { drawCircle(light, r, at); return }
    val box = Rect(at, r); val w = r * kotlin.math.abs(1f - 2f * lit)
    drawPath(Path().apply {
        moveTo(at.x, at.y - r); arcTo(box, -90f, 180f, false)
        arcTo(Rect(at.x - w, at.y - r, at.x + w, at.y + r), 90f, if (lit < 0.5f) -180f else 180f, false); close()
    }, light)
}

/** Every blessing has a mark of its own, all drawn with the same moon and the same line. */
@Composable
fun BlessingMark(b: Blessing, modifier: Modifier = Modifier, size: Dp = 52.dp) = Canvas(modifier.size(size)) { mark(b) }

private fun DrawScope.mark(b: Blessing) {
    val u = size.minDimension / 52f; val c = center; val line = Stroke(2.1f * u, cap = StrokeCap.Round, join = StrokeJoin.Round); val light = Night.Moon; val faint = Night.Moon.copy(alpha = 0.38f)
    fun p(x: Float, y: Float) = Offset(c.x + x * u, c.y + y * u)
    fun seg(x0: Float, y0: Float, x1: Float, y1: Float, k: Color = light) = drawLine(k, p(x0, y0), p(x1, y1), 2.1f * u, StrokeCap.Round)
    fun crescent(x: Float, y: Float, r: Float, k: Color = light, turn: Float = 0.42f) {
        val a = Path().apply { addOval(Rect(p(x, y), r * u)) }; val cut = Path().apply { addOval(Rect(p(x - r * turn, y - r * 0.16f), r * 0.90f * u)) }
        drawPath(Path.combine(PathOperation.Difference, a, cut), k)
    }
    fun rays(n: Int, r0: Float, r1: Float, from: Float = 0f, k: Color = light) = repeat(n) { i -> val a = from + i * 2f * PI.toFloat() / n; seg(cos(a) * r0, sin(a) * r0, cos(a) * r1, sin(a) * r1, k) }
    fun disc(x: Float, y: Float, r: Float, k: Color = light) = drawCircle(k, r * u, p(x, y))
    fun ring(x: Float, y: Float, r: Float, k: Color = light) = drawCircle(k, r * u, p(x, y), style = line)
    fun tip(x: Float, y: Float, s: Float, k: Color = light) { seg(x - s, y - s, x, y, k); seg(x + s, y - s, x, y, k) }
    when (b) {
        Blessing.EDGE -> { crescent(2f, 0f, 19f); seg(-16f, 15f, 14f, -17f, faint) }
        Blessing.CHARGE -> { crescent(-5f, 0f, 15f, faint); crescent(7f, 0f, 15f) }
        Blessing.SWIFT -> { crescent(9f, 0f, 13f); seg(-20f, -7f, -4f, -7f); seg(-16f, 0f, -2f, 0f, faint); seg(-20f, 7f, -4f, 7f) }
        Blessing.BURST -> { disc(0f, 0f, 5.5f); rays(8, 11f, 19f) }
        Blessing.FROST -> repeat(6) { i -> val a = i * PI.toFloat() / 3; seg(0f, 0f, cos(a) * 19f, sin(a) * 19f); val q = 12f; for (s in listOf(-0.42f, 0.42f)) seg(cos(a) * q, sin(a) * q, cos(a) * q + cos(a + s * 2f) * 6f, sin(a) * q + sin(a + s * 2f) * 6f, faint) }
        Blessing.TWIN -> { crescent(4f, -3f, 16f); crescent(-3f, 5f, 16f, faint) }
        Blessing.LEECH -> { crescent(0f, -5f, 15f); disc(-2f, 15f, 3.2f, Night.Garnet); seg(-2f, 6f, -2f, 11f, Night.Garnet) }
        Blessing.CHAIN -> { disc(-15f, 9f, 4f); disc(0f, -12f, 4f); disc(15f, 9f, 4f); seg(-12.5f, 4.5f, -2.5f, -7.5f, faint); seg(2.5f, -7.5f, 12.5f, 4.5f, faint) }
        Blessing.RAPID -> { for (i in 0..2) { val y = -13f + i * 11f; seg(-10f, y + 7f, 0f, y, if (i == 0) light else faint); seg(10f, y + 7f, 0f, y, if (i == 0) light else faint) } }
        Blessing.THORNS -> { seg(-19f, 0f, 19f, 0f); for (x in listOf(-12f, 0f, 12f)) { seg(x - 3f, 0f, x + 2f, -11f); seg(x + 3f, 0f, x - 2f, 11f, faint) } }
        Blessing.HARVEST -> { for (x in listOf(-11f, 0f, 11f)) { val h = if (x == 0f) 15f else 10f; drawPath(Path().apply { val q = p(x, 2f); moveTo(q.x, q.y - h * u); lineTo(q.x + 4.6f * u, q.y); lineTo(q.x, q.y + h * 0.7f * u); lineTo(q.x - 4.6f * u, q.y); close() }, if (x == 0f) light else faint) } }
        Blessing.MENDING -> { ring(0f, 0f, 17f, faint); disc(0f, 4f, 4.4f, Night.Garnet); seg(0f, 0f, 0f, -11f); seg(0f, -5f, 6f, -10f); seg(0f, -3f, -6f, -8f) }
        Blessing.COMET -> { disc(9f, 9f, 7f); seg(3f, 1f, -14f, -18f); seg(0f, 7f, -17f, -8f, faint); seg(8f, -1f, -4f, -18f, faint) }
        Blessing.ECLIPSE -> { rays(12, 16f, 21f, k = faint); disc(0f, 0f, 13f); disc(-1.4f, -1f, 11.2f, Color(0xFF0A0D14)) }
        Blessing.WEIGHT -> { disc(0f, -10f, 7f); seg(0f, 1f, 0f, 17f); tip(0f, 18f, 6f); seg(-10f, -2f, -10f, 7f, faint); seg(10f, -2f, 10f, 7f, faint) }
        Blessing.REACH -> { drawArc(light, 200f, 140f, false, p(-20f, -12f), Size(40f * u, 40f * u), style = line); disc(-18.7f, 1.2f, 2.6f); disc(18.7f, 1.2f, 2.6f); seg(0f, 12f, 0f, -4f, faint) }
        Blessing.LANDSLIDE -> { for ((x, y) in listOf(-9f to -13f, 3f to -6f, -4f to 4f, 9f to 9f)) disc(x, y, 5f, if (y < 0) faint else light); seg(-18f, 18f, 18f, 18f) }
    }
}

/** The two things the Warden does with ember. */
fun DrawScope.sweepMark(k: Color) { val u = size.minDimension / 40f; for (i in 0..2) drawArc(k.copy(alpha = k.alpha * (1f - 0.3f * i)), 20f, 140f, false, Offset(center.x - 14f * u, center.y - (20f - 7f * (2 - i)) * u), Size(28f * u, 18f * u), style = Stroke(2.2f * u, cap = StrokeCap.Round)) }
fun DrawScope.eyeMark(k: Color) {
    val u = size.minDimension / 40f; val c = center
    drawPath(Path().apply { moveTo(c.x - 14f * u, c.y); quadraticTo(c.x, c.y - 15f * u, c.x + 14f * u, c.y); quadraticTo(c.x, c.y + 15f * u, c.x - 14f * u, c.y); close() }, k, style = Stroke(2.2f * u, join = StrokeJoin.Round))
    drawCircle(k, 3.6f * u, c)
}
