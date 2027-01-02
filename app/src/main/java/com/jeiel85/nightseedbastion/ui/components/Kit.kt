package com.jeiel85.nightseedbastion.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jeiel85.nightseedbastion.ui.LocalAudio
import com.jeiel85.nightseedbastion.ui.Sfx
import com.jeiel85.nightseedbastion.ui.theme.Night

/** Nothing written on the wall runs wider than this, on a tablet either. */
val Wide = 520.dp

/** A press with the sound of stone and a light tick in the hand. */
@Composable
fun Modifier.press(role: Role = Role.Button, enabled: Boolean = true, sound: Sfx? = Sfx.TAP, source: MutableInteractionSource? = null, onClick: () -> Unit): Modifier {
    val audio = LocalAudio.current; val view = LocalView.current; val from = source ?: remember { MutableInteractionSource() }
    return clickable(from, null, enabled, role = role) { sound?.let { audio?.play(it) }; audio?.buzz(view); onClick() }
}

/** The one thing to do on a screen: bone, with ink on it. */
@Composable
fun SolidButton(text: String, modifier: Modifier = Modifier, note: String? = null, enabled: Boolean = true, sound: Sfx? = Sfx.TAP, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }; val down by source.collectIsPressedAsState()
    Row(
        modifier.fillMaxWidth().heightIn(min = 58.dp).clip(RoundedCornerShape(3.dp)).background(if (!enabled) Night.Bone.copy(alpha = 0.22f) else if (down) Color(0xFFCFC6B0) else Night.Bone).press(enabled = enabled, sound = sound, source = source, onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        Arrangement.Center, Alignment.CenterVertically,
    ) {
        Text(text, color = if (enabled) Night.Ink else Night.Bone.copy(alpha = 0.6f), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        if (note != null) Text(note, Modifier.padding(start = 10.dp), color = if (enabled) Night.Ink.copy(alpha = 0.72f) else Night.Bone.copy(alpha = 0.5f), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Everything else one can do: only the word. */
@Composable
fun PlainButton(text: String, modifier: Modifier = Modifier, color: Color = Night.Bone, enabled: Boolean = true, onClick: () -> Unit) =
    Box(modifier.heightIn(min = 48.dp).sizeIn(minWidth = 48.dp).press(enabled = enabled, onClick = onClick).padding(vertical = 10.dp), Alignment.Center) {
        Text(text, color = if (enabled) color else color.copy(alpha = 0.4f), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }

@Composable
fun Line(modifier: Modifier = Modifier) = Spacer(modifier.fillMaxWidth().height(1.dp).background(Night.Line))

@Composable
fun Heading(text: String, modifier: Modifier = Modifier, color: Color = Night.Bone) = Text(text, modifier.semantics { heading() }, color = color, style = MaterialTheme.typography.displaySmall)

/** One thing to choose out of a list: a name, what it does, and at the end what it costs. */
@Composable
fun Choice(name: String, modifier: Modifier = Modifier, enabled: Boolean = true, sound: Sfx? = Sfx.TAP, lead: (@Composable () -> Unit)? = null, end: (@Composable () -> Unit)? = null, onClick: () -> Unit, body: @Composable ColumnScope.() -> Unit) =
    Row(modifier.fillMaxWidth().heightIn(min = 64.dp).press(enabled = enabled, sound = sound, onClick = onClick).padding(vertical = 11.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        lead?.invoke()
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { Text(name, color = Night.Bone.copy(alpha = if (enabled) 1f else 0.5f), style = MaterialTheme.typography.titleMedium); body() }
        end?.invoke()
    }

@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = Night.Mute) = Text(text, modifier, color = color, style = MaterialTheme.typography.bodyMedium)

/** Small moons that say how far something has come, out of how many. */
@Composable
fun Pips(filled: Int, of: Int, modifier: Modifier = Modifier, size: Dp = 7.dp, label: String) = Row(modifier.semantics { contentDescription = label }, Arrangement.spacedBy(5.dp)) {
    repeat(of) { i -> Canvas(Modifier.size(size)) { if (i < filled) drawCircle(Night.Moon) else drawCircle(Night.Mute.copy(alpha = 0.5f), style = Stroke(1.dp.toPx())) } }
}

/** A window that is wide but hardly high, as in a split screen: what otherwise lies at the foot then stands at the right. */
val low: Boolean @Composable get() = LocalConfiguration.current.let { it.screenHeightDp < 480 && it.screenWidthDp > it.screenHeightDp }
val side: Dp @Composable get() = (LocalConfiguration.current.screenWidthDp.dp / 2 - 76.dp).coerceIn(230.dp, Wide + 48.dp)

/** What lies at the foot of the picture. The wall goes dark under it, so there is no card and no frame. */
@Composable
fun BoxScope.Foot(modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, most: Float = 0.74f, content: @Composable ColumnScope.() -> Unit) {
    if (onBack != null) BackHandler(onBack = onBack)
    val high = LocalConfiguration.current.screenHeightDp.dp; val deaf = Modifier.pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
    if (low) Box(
        Modifier.align(Alignment.CenterEnd).fillMaxHeight()
            .drawBehind { val rise = 56.dp.toPx(); drawRect(Brush.horizontalGradient(0f to Color.Transparent, rise / (size.width + rise) to Night.Ink.copy(alpha = 0.84f), 1f to Night.Ink.copy(alpha = 0.97f), startX = -rise, endX = size.width), Offset(-rise, 0f), Size(size.width + rise, size.height)) }
            .then(deaf).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)),
        Alignment.BottomCenter,
    ) { Column(modifier.width(side).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp), content = content) }
    else Box(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .drawBehind { val rise = 72.dp.toPx(); drawRect(Brush.verticalGradient(0f to Color.Transparent, rise / (size.height + rise) to Night.Ink.copy(alpha = 0.80f), 1f to Night.Ink.copy(alpha = 0.97f), startY = -rise, endY = size.height), Offset(0f, -rise), Size(size.width, size.height + rise)) }
            .then(deaf),
        Alignment.TopCenter,
    ) { Column(modifier.windowInsetsPadding(WindowInsets.navigationBars).widthIn(max = Wide + 48.dp).fillMaxWidth().heightIn(max = high * most).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 6.dp, bottom = 18.dp), content = content) }
}

/** A line across the top, clear of the cut-outs. [shade] is how dark it gets behind it: at night the moon hangs there, and it has something to say. */
@Composable
fun BoxScope.Head(modifier: Modifier = Modifier, shade: Float = 1f, content: @Composable RowScope.() -> Unit) = Row(
    Modifier.align(Alignment.TopCenter).fillMaxWidth().drawBehind { val fall = 36.dp.toPx(); drawRect(Brush.verticalGradient(0f to Night.Ink.copy(alpha = 0.86f * shade), 0.55f to Night.Ink.copy(alpha = 0.58f * shade), 1f to Color.Transparent, endY = size.height + fall), size = Size(size.width, size.height + fall)) }.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).then(modifier).padding(horizontal = 20.dp, vertical = 8.dp),
    Arrangement.SpaceBetween, Alignment.Top, content,
)

/** Asks before something that cannot be taken back. */
@Composable
fun BoxScope.Ask(title: String, body: String, yes: String, no: String, onYes: () -> Unit, onNo: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Night.Ink.copy(alpha = 0.55f)).pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } })
    Foot(onBack = onNo) {
        Text(title, color = Night.Bone, style = MaterialTheme.typography.titleLarge)
        Note(body, Modifier.padding(top = 6.dp, bottom = 16.dp))
        SolidButton(yes, onClick = onYes)
        PlainButton(no, Modifier.fillMaxWidth(), onClick = onNo)
    }
}
