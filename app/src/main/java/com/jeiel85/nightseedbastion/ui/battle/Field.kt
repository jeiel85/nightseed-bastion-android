package com.jeiel85.nightseedbastion.ui.battle

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.min
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.data.BuildingInstance
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.EnemyType
import com.jeiel85.nightseedbastion.ui.art
import kotlin.math.roundToInt
import kotlin.math.sin

/** Every bitmap the battlefield draws, decoded once per screen. */
class FieldSprites(
    val buildings: Map<BuildingType, ImageBitmap>,
    val enemies: Map<EnemyType, ImageBitmap>,
    val heroIdle: ImageBitmap,
    val heroSlash: ImageBitmap,
    val heroDash: ImageBitmap,
    val heroDown: ImageBitmap,
    val glow: ImageBitmap,
)

@Composable
fun rememberBuildingSprites(): Map<BuildingType, ImageBitmap> =
    BuildingType.entries.filter { !it.isCore }.associateWith { ImageBitmap.imageResource(it.art) }

@Composable
fun rememberFieldSprites(): FieldSprites {
    val buildings = rememberBuildingSprites()
    val enemies = EnemyType.entries.associateWith { ImageBitmap.imageResource(it.art) }
    val idle = ImageBitmap.imageResource(R.drawable.nb_hero_idle)
    val slash = ImageBitmap.imageResource(R.drawable.nb_hero_slash)
    val dash = ImageBitmap.imageResource(R.drawable.nb_hero_dash)
    val down = ImageBitmap.imageResource(R.drawable.nb_hero_down)
    val glow = rememberGlow()
    return remember { FieldSprites(buildings, enemies, idle, slash, dash, down, glow) }
}

/** A white soft disc. Tinted and added on top, it is every light in the battle. */
@Composable
fun rememberGlow(): ImageBitmap = remember {
    val size = 128
    val center = Offset(size / 2f, size / 2f)
    ImageBitmap(size, size).also { bitmap ->
        Canvas(bitmap).drawRect(
            0f, 0f, size.toFloat(), size.toFloat(),
            Paint().apply {
                shader = RadialGradientShader(
                    center, size / 2f,
                    listOf(Color.White, Color.White.copy(alpha = 0.35f), Color.Transparent),
                    listOf(0f, 0.35f, 1f),
                )
            },
        )
    }
}

/**
 * Fits the arena to the painting. The roads are tied to the width, so the height may only stretch a
 * little: tall phones get a slightly longer field, wide screens a centred column.
 */
@Composable
fun ArenaBox(modifier: Modifier = Modifier, content: @Composable (width: Dp, height: Dp) -> Unit) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val width = min(maxWidth, maxHeight / 1.2f)
        val height = min(maxHeight, width * 1.8f)
        Box(Modifier.size(width, height)) { content(width, height) }
    }
}

fun DrawScope.drawFieldBackground(image: ImageBitmap) {
    drawImage(image, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))
}

/** Draws [image] standing on [foot], [height] px tall, keeping its proportions. */
fun DrawScope.drawStanding(
    image: ImageBitmap,
    foot: Offset,
    height: Float,
    tilt: Float = 0f,
    squash: Float = 1f,
    flip: Boolean = false,
    alpha: Float = 1f,
    tint: ColorFilter? = null,
) {
    val width = height * image.width / image.height
    withTransform({
        rotate(tilt, foot)
        scale(if (flip) -1f / squash else 1f / squash, squash, foot)
    }) {
        drawImage(
            image,
            dstOffset = IntOffset((foot.x - width / 2f).roundToInt(), (foot.y - height).roundToInt()),
            dstSize = IntSize(width.roundToInt(), height.roundToInt()),
            alpha = alpha,
            colorFilter = tint,
        )
    }
}

fun DrawScope.drawLight(glow: ImageBitmap, center: Offset, radius: Float, color: Color, strength: Float) {
    drawImage(
        glow,
        dstOffset = IntOffset((center.x - radius).roundToInt(), (center.y - radius).roundToInt()),
        dstSize = IntSize((radius * 2).roundToInt(), (radius * 2).roundToInt()),
        alpha = strength.coerceIn(0f, 1f),
        colorFilter = ColorFilter.tint(color),
        blendMode = BlendMode.Plus,
    )
}

fun DrawScope.drawFootShadow(foot: Offset, width: Float, alpha: Float = 0.5f) {
    val h = width * 0.32f
    drawOval(Color.Black.copy(alpha = alpha), Offset(foot.x - width / 2f, foot.y - h * 0.6f), Size(width, h))
}

fun DrawScope.drawSmallBar(center: Offset, width: Float, fraction: Float, color: Color) {
    val h = width * 0.13f
    val left = Offset(center.x - width / 2f, center.y)
    drawRect(Color.Black.copy(alpha = 0.7f), left - Offset(1.5f, 1.5f), Size(width + 3f, h + 3f))
    drawRect(color, left, Size(width * fraction.coerceIn(0f, 1f), h))
}

val BuildingType.lightColor: Color
    get() = when (this) {
        BuildingType.MOONWELL -> Color(0xFFF6D98A)
        BuildingType.WATCHTOWER -> Color(0xFF57D7FF)
        BuildingType.EMBER_BRAZIER -> Color(0xFFFF8A2E)
        BuildingType.GRAVE_SNARE -> Color(0xFFE0304A)
        BuildingType.BELL_SHRINE -> Color(0xFF9A6BFF)
        else -> Color.Transparent
    }

/** Height of a structure as a share of the arena width. */
val BuildingType.fieldHeight: Float
    get() = when (this) {
        BuildingType.WATCHTOWER -> 0.27f
        BuildingType.BELL_SHRINE -> 0.23f
        BuildingType.EMBER_BRAZIER -> 0.21f
        BuildingType.MOONWELL -> 0.18f
        BuildingType.THORN_WALL -> 0.15f
        else -> 0.11f
    }

fun DrawScope.drawStructure(
    b: BuildingInstance,
    image: ImageBitmap,
    glow: ImageBitmap,
    foot: Offset,
    time: Float,
    rooted: Boolean = false,
) {
    val h = size.width * b.type.fieldHeight * (1f + 0.07f * (b.level - 1))
    drawFootShadow(foot, h * image.width / image.height * 0.9f)
    drawStanding(image, foot + Offset(0f, h * 0.08f), h, tint = if (rooted) ROOTED else null)
    if (b.type.lightColor != Color.Transparent && !rooted) {
        val flicker = if (b.type == BuildingType.EMBER_BRAZIER) {
            0.42f + 0.10f * sin(time * 11f) + 0.06f * sin(time * 17f + 1f)
        } else {
            0.34f + 0.10f * sin(time * 2.2f)
        }
        drawLight(glow, foot - Offset(0f, h * 0.62f), h * 0.8f, b.type.lightColor, flicker)
    }
}

/** Grey-violet wash over a structure bound by the Herald's roots. */
private val ROOTED = ColorFilter.tint(Color(0xFF6A4A86), BlendMode.Modulate)
