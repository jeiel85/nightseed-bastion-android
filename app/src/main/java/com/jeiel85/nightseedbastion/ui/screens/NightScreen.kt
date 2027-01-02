package com.jeiel85.nightseedbastion.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.siege.Happening
import com.jeiel85.nightseedbastion.siege.Kind
import com.jeiel85.nightseedbastion.ui.Sfx
import com.jeiel85.nightseedbastion.ui.components.Ask
import com.jeiel85.nightseedbastion.ui.components.BlessingMark
import com.jeiel85.nightseedbastion.ui.components.Choice
import com.jeiel85.nightseedbastion.ui.components.Foot
import com.jeiel85.nightseedbastion.ui.components.Head
import com.jeiel85.nightseedbastion.ui.components.Line
import com.jeiel85.nightseedbastion.ui.components.Note
import com.jeiel85.nightseedbastion.ui.components.Pips
import com.jeiel85.nightseedbastion.ui.components.PlainButton
import com.jeiel85.nightseedbastion.ui.components.SolidButton
import com.jeiel85.nightseedbastion.ui.components.Wide
import com.jeiel85.nightseedbastion.ui.components.eyeMark
import com.jeiel85.nightseedbastion.ui.components.moon
import com.jeiel85.nightseedbastion.ui.components.press
import com.jeiel85.nightseedbastion.ui.components.low
import com.jeiel85.nightseedbastion.ui.components.sweepMark
import com.jeiel85.nightseedbastion.ui.does
import com.jeiel85.nightseedbastion.ui.theme.Night
import com.jeiel85.nightseedbastion.ui.title
import com.jeiel85.nightseedbastion.view.Glance
import com.jeiel85.nightseedbastion.view.World
import kotlinx.coroutines.delay

private val Dark = Shadow(Color(0xCC05070C), Offset(0f, 2f), 10f)

/**
 * What the night has told so far. Many things happen in one picture, so each is taken in as it comes: the screen only ever
 * sees the last state of a moment, and would miss an eclipse for the blow that came with it.
 */
class Told {
    /** The last thing worth a word of its own. A new one even for the same text, so that it is said again. */
    var word by mutableStateOf<Word?>(null); private set
    var cuts by mutableIntStateOf(0); private set
    var knocks by mutableIntStateOf(0); private set
    var sweeps by mutableIntStateOf(0); private set

    fun hear(h: Happening) {
        when (h) { is Happening.Cut -> if (h.hits > 0) cuts++; is Happening.Knock -> knocks++; Happening.Sweep -> sweeps++; else -> Unit }
        when (h) {
            is Happening.Eclipse -> R.string.say_eclipse; Happening.LastLantern -> R.string.say_lantern; Happening.BellRings -> R.string.say_bell
            is Happening.Arrives -> if (h.kind == Kind.HERALD) R.string.say_herald else R.string.say_champion
            is Happening.ArmCut -> if (h.both) R.string.say_arms else null
            else -> null
        }?.let { word = Word(it) }
    }
    class Word(val text: Int)
}

/** The night: the finger on the wall, and around it only what one has to know. */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
fun BoxScope.NightScreen(vm: GameViewModel, world: World, told: Told) {
    val siege = vm.siege ?: return
    val g = world.glance
    var menu by rememberSaveable { mutableStateOf("") }
    val choosing = g != null && g.choices.isNotEmpty(); val over = g?.won != null
    DisposableEffect(menu) { world.paused = menu.isNotEmpty(); if (menu.isNotEmpty()) world.drop(); onDispose { world.paused = false } }
    DisposableEffect(choosing, menu) { world.dim = if (menu.isNotEmpty()) 0.5f else if (choosing) 0.34f else 0f; onDispose { world.dim = 0f } }
    // Nobody should lose a night while the phone rings.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { if (menu.isEmpty() && !over) menu = PAUSE }
    BackHandler(menu.isEmpty() && !over) { menu = PAUSE }
    LaunchedEffect(over) { if (over) { delay(2600); vm.nightOver(siege) } }

    Box(Modifier.fillMaxSize().testTag("wall").pointerInput(siege) {
        awaitEachGesture {
            val down = awaitFirstDown(); world.finger(down.position.x / size.width, down.position.y / size.height, true); down.consume()
            while (true) {
                val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (c == null || c.isConsumed) { world.drop(); break }
                for (h in c.historical) world.finger(h.position.x / size.width, h.position.y / size.height, false)
                world.finger(c.position.x / size.width, c.position.y / size.height, false); c.consume()
                if (!c.pressed) { world.lift(); break }
            }
        }
    })
    if (g == null || over) return
    Top(vm, g) { menu = PAUSE }
    Streak(g.combo)
    Saying(told.word)
    val free = !choosing && menu.isEmpty()
    if (vm.isNew && siege.night == 1) FirstNight(g, told, free)
    if (free) Bottom(g, world)
    when {
        menu == PAUSE -> Foot(onBack = { menu = "" }) {
            Text(stringResource(R.string.paused), color = Night.Bone, style = MaterialTheme.typography.titleLarge)
            if (g.held.isNotEmpty()) { Note(stringResource(R.string.held), Modifier.padding(top = 8.dp)); for ((b, n) in g.held) Held(b, n) }
            Spacer(Modifier.height(16.dp))
            SolidButton(stringResource(R.string.go_on), Modifier.testTag("resume")) { menu = "" }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                PlainButton(stringResource(R.string.leave_night), Modifier.testTag("leave"), Night.Mute) { menu = LEAVE }
                PlainButton(stringResource(R.string.settings), color = Night.Mute) { menu = SETTINGS }
            }
        }
        menu == SETTINGS -> Settings { menu = PAUSE }
        menu == LEAVE -> Ask(stringResource(R.string.leave_night_title), stringResource(R.string.leave_night_body), stringResource(R.string.leave_night), stringResource(R.string.go_on), { vm.toTitle() }) { menu = "" }
        choosing -> Foot(Modifier.testTag("blessings"), most = 0.66f) {
            Text(stringResource(R.string.choose_blessing), Modifier.padding(bottom = 6.dp), color = Night.Bone, style = MaterialTheme.typography.titleLarge)
            for (b in g.choices) {
                val n = g.held.firstOrNull { it.first == b }?.second ?: 0; Line()
                Choice(stringResource(b.title), Modifier.testTag(b.id), sound = Sfx.CHOOSE, lead = { BlessingMark(b) }, end = { if (b.maxStack > 1) Pips(n, b.maxStack, label = stringResource(R.string.level_of, n, b.maxStack)) else Note(stringResource(R.string.fusion), color = Night.Ember) }, onClick = { world.choose(b) }) { Note(stringResource(b.does)) }
            }
        }
    }
}
private const val PAUSE = "pause"; private const val SETTINGS = "settings"; private const val LEAVE = "leave"

@Composable
private fun Held(b: Blessing, n: Int) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    BlessingMark(b, size = 30.dp); Text(stringResource(b.title), Modifier.weight(1f), color = Night.Bone, style = MaterialTheme.typography.bodyLarge)
    if (b.maxStack > 1) Pips(n, b.maxStack, label = stringResource(R.string.level_of, n, b.maxStack))
}

@Composable
private fun BoxScope.Top(vm: GameViewModel, g: Glance, pause: () -> Unit) {
    val core by animateFloatAsState(g.core / g.coreMax.toFloat(), tween(260), label = "core")
    val hurt = remember { Animatable(0f) }; var before by remember { mutableIntStateOf(g.core) }
    LaunchedEffect(g.core) { if (g.core < before) { hurt.snapTo(1f); before = g.core; hurt.animateTo(0f, tween(700)) } else before = g.core }
    Head(shade = 0.5f) {
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(stringResource(R.string.nth_night, vm.look?.night ?: g.of.night), color = Night.Bone, style = MaterialTheme.typography.titleMedium.copy(shadow = Dark))
                Text(stringResource(R.string.foes_left, g.left), Modifier.testTag("left"), color = Night.Bone, style = MaterialTheme.typography.labelLarge.copy(shadow = Dark))
                val word = stringResource(R.string.pause)
                Canvas(Modifier.size(48.dp).testTag("pause").semantics { contentDescription = word }.press(onClick = pause)) { for (x in listOf(-4f, 4f)) drawLine(Night.Bone, center + Offset(x.dp.toPx(), -7.dp.toPx()), center + Offset(x.dp.toPx(), 7.dp.toPx()), 3.dp.toPx(), StrokeCap.Round) }
            }
            val health = stringResource(R.string.core_health, g.core, g.coreMax)
            Row(Modifier.fillMaxWidth().semantics(true) { contentDescription = health }, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Canvas(Modifier.weight(1f).height(5.dp)) { bar(core, lerpTo(Night.Garnet, Color.White, hurt.value * 0.8f)) }
                Text("${g.core}", Modifier.testTag("core"), color = lerpTo(Night.Bone, Night.Garnet, hurt.value), style = MaterialTheme.typography.labelLarge.copy(shadow = Dark))
            }
            g.herald?.let { left ->
                Text(stringResource(R.string.foe_herald), Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), color = Night.Bone, style = MaterialTheme.typography.titleMedium.copy(shadow = Dark), textAlign = TextAlign.Center)
                Canvas(Modifier.fillMaxWidth().height(4.dp)) { bar(left, Night.Bone) }
            }
        }
    }
}
private fun lerpTo(a: Color, b: Color, k: Float) = androidx.compose.ui.graphics.lerp(a, b, k.coerceIn(0f, 1f))
private fun DrawScope.bar(share: Float, k: Color) { drawRect(Color(0x99070A11)); drawRect(Night.Bone.copy(alpha = 0.20f)); drawRect(k, size = Size(size.width * share.coerceIn(0f, 1f), size.height)) }

/** The streak, large while it lasts. */
@Composable
private fun BoxScope.Streak(combo: Int) {
    val jump = remember { Animatable(1f) }; val seen by animateFloatAsState(if (combo >= 3) 1f else 0f, tween(if (combo >= 3) 80 else 420), label = "streak"); var shown by remember { mutableIntStateOf(0) }
    LaunchedEffect(combo) { if (combo >= 3) { shown = combo; jump.snapTo(1.28f); jump.animateTo(1f, tween(190)) } }
    if (seen <= 0.01f) return
    Column(Modifier.align(Alignment.CenterEnd).padding(end = 22.dp, bottom = if (low) 0.dp else 250.dp).graphicsLayer { alpha = seen; scaleX = jump.value; scaleY = jump.value }, horizontalAlignment = Alignment.End) {
        Text("$shown", Modifier.testTag("streak"), color = if (shown >= 40) Night.Ember else Night.Bone, style = MaterialTheme.typography.displayLarge.copy(shadow = Dark))
        Text(stringResource(R.string.streak), color = Night.Bone, style = MaterialTheme.typography.labelMedium.copy(shadow = Dark))
    }
}

/** The few things worth a word of their own. */
@Composable
private fun BoxScope.Saying(word: Told.Word?) {
    val fade = remember { Animatable(0f) }
    LaunchedEffect(word) { if (word != null) { fade.snapTo(0f); fade.animateTo(1f, tween(140)); delay(1100); fade.animateTo(0f, tween(480)) } }
    if (word == null || fade.value <= 0.01f) return
    // On the cornice, under what stands at the top and above where the fight is.
    val at = if (low) 76.dp else (LocalConfiguration.current.screenHeightDp * 0.205f).dp.coerceAtLeast(126.dp)
    Text(stringResource(word.text), Modifier.align(Alignment.TopCenter).testTag("word").padding(top = at, start = 24.dp, end = 24.dp).graphicsLayer { alpha = fade.value; val s = 1.06f - 0.06f * fade.value; scaleX = s; scaleY = s }, color = Night.Bone, style = MaterialTheme.typography.displaySmall.copy(shadow = Dark), textAlign = TextAlign.Center)
}

/** The first night explains itself, one thing after the other and only once each is done. */
@Composable
private fun BoxScope.FirstNight(g: Glance, told: Told, show: Boolean) {
    var step by rememberSaveable { mutableIntStateOf(0) }; var seen by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(step, told.cuts, told.knocks, told.sweeps, g.ember >= g.sweepCost) {
        // A lesson counts only what was done since it was given.
        fun next() { step++; seen = if (step == 1) told.knocks else told.sweeps }
        when (step) { 0 -> if (told.cuts > 0) next(); 1 -> if (told.knocks > seen) next(); 3 -> if (g.ember >= g.sweepCost) next(); 4 -> if (told.sweeps > seen) next() }
    }
    LaunchedEffect(step) { if (step == 2) { delay(6500); step = 3 }; if (step == 4) { delay(9000); step = 5 } }
    val words = when (step) { 0 -> R.string.hint_cut; 1 -> R.string.hint_fall; 2 -> R.string.hint_moons; 4 -> R.string.hint_sweep; else -> return }; if (!show) return
    Text(stringResource(words), Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(start = 28.dp, end = 28.dp, bottom = 146.dp).testTag("hint"), color = Night.Bone, style = MaterialTheme.typography.labelLarge.copy(shadow = Dark), textAlign = TextAlign.Center)
}

@Composable
private fun BoxScope.Bottom(g: Glance, world: World) = Box(
    Modifier.align(Alignment.BottomCenter).fillMaxWidth().drawBehind { drawRect(Brush.verticalGradient(listOf(Color.Transparent, Night.Ink.copy(alpha = 0.78f)))) }.windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 14.dp).padding(top = 34.dp, bottom = 12.dp), Alignment.BottomCenter,
) {
    Row(Modifier.widthIn(max = Wide).fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
        Skill(stringResource(R.string.skill_sweep), g.sweepCost, g.ember >= g.sweepCost, 0f, "sweep", { sweepMark(it) }, world::sweep)
        Column(Modifier.padding(bottom = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val left = stringResource(R.string.cuts_left, g.charges.toInt())
            Canvas(Modifier.size((g.maxCharges * 30).dp, 28.dp).semantics { contentDescription = left }) {
                repeat(g.maxCharges) { i -> val f = (g.charges - i).coerceIn(0f, 1f); moon(Offset((15 + i * 30).dp.toPx(), center.y), 11.dp.toPx(), f, if (f >= 1f) Color(0xFFF1F3F0) else Night.Moon.copy(alpha = 0.72f), Color(0xB3141A26)) }
            }
            val blessing = stringResource(R.string.moonlight)
            Canvas(Modifier.padding(top = 9.dp).size(112.dp, 3.dp).semantics { contentDescription = blessing }) { bar(g.moonlight / g.moonlightNeeded.toFloat(), Night.Moon) }
            Text(stringResource(R.string.ember_amount, g.ember.toInt()), Modifier.padding(top = 7.dp), color = Night.Ember, style = MaterialTheme.typography.labelLarge.copy(shadow = Dark))
        }
        Skill(stringResource(R.string.skill_mark), g.markCost, g.canMark && g.ember >= g.markCost && g.mark <= 0f, g.mark / 8f, "mark", { eyeMark(it) }, world::mark)
    }
}

@Composable
private fun Skill(name: String, cost: Int, can: Boolean, running: Float, tag: String, draw: DrawScope.(Color) -> Unit, use: () -> Unit) {
    val k = if (running > 0f) Night.Ember else if (can) Night.Bone else Night.Bone.copy(alpha = 0.36f); val words = stringResource(R.string.skill_cost, name, cost)
    Column(Modifier.width(84.dp).testTag(tag).semantics(true) { contentDescription = words }.press(enabled = can, sound = null, onClick = use), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(58.dp)) {
            drawCircle(Color(0xA6070A11)); drawCircle(k.copy(alpha = k.alpha * if (can) 0.95f else 0.5f), size.minDimension / 2 - 1.dp.toPx(), style = Stroke(1.6.dp.toPx()))
            if (running > 0f) drawArc(Night.Ember, -90f, 360f * running, false, Offset(2.dp.toPx(), 2.dp.toPx()), Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()), style = Stroke(3.dp.toPx()))
            draw(k)
        }
        Text(name, Modifier.padding(top = 4.dp), color = k, style = MaterialTheme.typography.labelMedium.copy(shadow = Dark), textAlign = TextAlign.Center, maxLines = 2)
        Text("$cost", color = Night.Ember.copy(alpha = if (can) 1f else 0.5f), style = MaterialTheme.typography.labelMedium.copy(shadow = Dark))
    }
}
