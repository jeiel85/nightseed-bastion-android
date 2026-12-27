package com.jeiel85.nightseedbastion.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.data.EnemyInstance
import com.jeiel85.nightseedbastion.data.EnemyType
import com.jeiel85.nightseedbastion.data.FloatingText
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.game.BattleEvent
import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.game.DangerZone
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.game.distanceToPath
import com.jeiel85.nightseedbastion.ui.LocalAudio
import com.jeiel85.nightseedbastion.ui.Sfx
import com.jeiel85.nightseedbastion.ui.art
import com.jeiel85.nightseedbastion.ui.description
import com.jeiel85.nightseedbastion.ui.label
import com.jeiel85.nightseedbastion.ui.battle.ArenaBox
import com.jeiel85.nightseedbastion.ui.battle.BattleGeometry
import com.jeiel85.nightseedbastion.ui.battle.FieldSprites
import com.jeiel85.nightseedbastion.ui.battle.drawFieldBackground
import com.jeiel85.nightseedbastion.ui.battle.drawFootShadow
import com.jeiel85.nightseedbastion.ui.battle.drawLight
import com.jeiel85.nightseedbastion.ui.battle.drawSmallBar
import com.jeiel85.nightseedbastion.ui.battle.drawStanding
import com.jeiel85.nightseedbastion.ui.battle.drawStructure
import com.jeiel85.nightseedbastion.ui.battle.rememberFieldSprites
import com.jeiel85.nightseedbastion.ui.components.Art
import com.jeiel85.nightseedbastion.ui.components.Bar
import com.jeiel85.nightseedbastion.ui.components.ConfirmDialog
import com.jeiel85.nightseedbastion.ui.components.NightTrack
import com.jeiel85.nightseedbastion.ui.components.nightPanel
import com.jeiel85.nightseedbastion.ui.theme.Night
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val TOTAL_NIGHTS = 7

/** A spark, in arena fractions, that lives for [life] seconds. */
private class Spark(
    var x: Float, var y: Float, val vx: Float, val vy: Float,
    val color: Color, val size: Float, val life: Float, var age: Float = 0f,
)

/** A slain enemy sinking into ash. */
private class Ghost(val type: EnemyType, val x: Float, val y: Float, var age: Float = 0f)

/** Purely visual state, advanced once per frame and read only while drawing. */
private class BattleFx {
    class Cut(val a: Offset, val b: Offset, val echo: Boolean, var age: Float = 0f)
    class Ring(val at: Offset, val radius: Float, val color: Color, val life: Float, var age: Float = 0f)
    class Arc(val a: Offset, val b: Offset, val seed: Int, var age: Float = 0f)

    val cuts = ArrayList<Cut>()
    val rings = ArrayList<Ring>()
    val arcs = ArrayList<Arc>()
    var comboAt = -10f
    var surgeAt = -10f
    /** The picture holds still until then: the weight of a heavy hit. */
    var frozenUntil = 0L
    val sparks = ArrayList<Spark>()
    val ghosts = ArrayList<Ghost>()
    val hitAt = HashMap<String, Float>()
    var known: Map<String, Seen> = emptyMap()
    var slashAt = -10f
    var shakeUntil = -10f
    var flashAt = -10f

    class Seen(val type: EnemyType, val hp: Int, val x: Float, val y: Float)

    fun burst(x: Float, y: Float, color: Color, count: Int, speed: Float) {
        if (sparks.size > 220) return
        repeat(count) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val v = speed * (0.35f + Random.nextFloat())
            sparks += Spark(x, y, cos(a) * v, sin(a) * v * 0.8f, color, 0.006f + Random.nextFloat() * 0.010f, 0.35f + Random.nextFloat() * 0.35f)
        }
    }

    fun observe(enemies: List<EnemyInstance>, now: Float) {
        val next = HashMap<String, Seen>(enemies.size)
        enemies.forEach { e ->
            val x = BattleGeometry.laneX(e.lane)
            val y = BattleGeometry.yOfProgress(e.progress)
            val before = known[e.id]
            if (before != null && e.currentHp < before.hp) {
                hitAt[e.id] = now
                burst(x, y - 0.03f, Color(0xFFFFD9A0), 6, 0.28f)
            }
            next[e.id] = Seen(e.type, e.currentHp, x, y)
        }
        known.forEach { (id, seen) ->
            if (id !in next) {
                hitAt.remove(id)
                // Whoever reached the core was not slain; the core hit has its own feedback.
                if (seen.y < BattleGeometry.yOfProgress(98f)) {
                    ghosts += Ghost(seen.type, seen.x, seen.y)
                    burst(seen.x, seen.y - 0.03f, Color(0xFFD0506A), if (seen.type.isBoss) 60 else 16, 0.34f)
                }
            }
        }
        known = next
    }

    fun advance(dt: Float) {
        sparks.forEach { it.age += dt; it.x += it.vx * dt; it.y += it.vy * dt }
        sparks.removeAll { it.age >= it.life }
        ghosts.forEach { it.age += dt }
        cuts.forEach { it.age += dt }
        cuts.removeAll { it.age >= CUT_LIFE }
        rings.forEach { it.age += dt }
        rings.removeAll { it.age >= it.life }
        arcs.forEach { it.age += dt }
        arcs.removeAll { it.age >= ARC_LIFE }
        ghosts.removeAll { it.age >= GHOST_LIFE }
        if (Random.nextFloat() < dt * 5f) {
            sparks += Spark(
                Random.nextFloat(), 0.95f, (Random.nextFloat() - 0.5f) * 0.03f, -0.05f - Random.nextFloat() * 0.07f,
                Color(0xFFFFB35C), 0.004f + Random.nextFloat() * 0.004f, 4f + Random.nextFloat() * 4f,
            )
        }
    }

    companion object {
        const val GHOST_LIFE = 0.55f
        const val CUT_LIFE = 0.32f
        const val ARC_LIFE = 0.18f
    }
}

@Composable
fun NightBattleScreen(viewModel: GameViewModel, modifier: Modifier = Modifier) {
    val currentNight by viewModel.currentNight.collectAsState()
    val coreHp by viewModel.coreHp.collectAsState()
    val coreMaxHp by viewModel.coreMaxHp.collectAsState()

    // Back during a live battle asks before abandoning the night (returning to
    // the menu replays this night from the last saved Day build state).
    var showAbandonConfirm by remember { mutableStateOf(false) }
    BackHandler { showAbandonConfirm = true }
    if (showAbandonConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.abandon_night_title),
            body = stringResource(R.string.abandon_night_desc),
            confirm = stringResource(R.string.abandon_night_confirm),
            cancel = stringResource(R.string.cancel),
            onConfirm = { showAbandonConfirm = false; viewModel.exitToMainMenu() },
            onDismiss = { showAbandonConfirm = false },
        )
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Box(modifier.fillMaxSize().background(Night.Ink).systemBarsPadding()) {
        if (isLandscape) {
            Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    BattleHud(viewModel, currentNight, coreHp, coreMaxHp)
                    SkillDeck(viewModel)
                }
                BattleArena(viewModel, currentNight, coreHp, coreMaxHp, Modifier.weight(1.4f).fillMaxHeight())
            }
        } else {
            // The arena runs under the HUD: only the forest edge is covered, never a road's slots.
            BattleArena(viewModel, currentNight, coreHp, coreMaxHp, Modifier.fillMaxSize().padding(top = 58.dp, bottom = 112.dp))
            BattleHud(viewModel, currentNight, coreHp, coreMaxHp, Modifier.align(Alignment.TopCenter).padding(8.dp))
            SkillDeck(viewModel, Modifier.align(Alignment.BottomCenter).padding(8.dp))
        }
        BlessingChoice(viewModel)
    }
}

@Composable
private fun BattleHud(viewModel: GameViewModel, night: Int, coreHp: Int, coreMaxHp: Int, modifier: Modifier = Modifier) {
    val waveProgress by viewModel.waveSpawnProgressPercent.collectAsState()
    val enemies = viewModel.battleEnemies.collectAsState()
    val enemyCount by remember { derivedStateOf { enemies.value.size } }
    Row(
        modifier.fillMaxWidth().nightPanel(alpha = 0.86f).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Art(R.drawable.nb_icon_core, 34.dp)
        Column(Modifier.weight(1.4f)) {
            Text(stringResource(R.string.core_health, coreHp, coreMaxHp), color = Night.Text, style = MaterialTheme.typography.labelMedium)
            Bar(coreHp.toFloat() / coreMaxHp, if (coreHp < coreMaxHp * 0.3f) Night.Blood else Night.Moon, Modifier.fillMaxWidth().padding(top = 3.dp))
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text(stringResource(R.string.hostiles_left, enemyCount), color = Night.Text, style = MaterialTheme.typography.labelMedium)
            Bar(waveProgress, Night.Violet, Modifier.fillMaxWidth().padding(top = 3.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.night_number, night), color = Night.Moon, style = MaterialTheme.typography.labelMedium)
            NightTrack(night, TOTAL_NIGHTS, Modifier.padding(top = 3.dp))
        }
    }
}

@Composable
private fun SkillDeck(viewModel: GameViewModel, modifier: Modifier = Modifier) {
    val ember by viewModel.ember.collectAsState()
    val markTicks by viewModel.wardensMarkTimeLeft.collectAsState()
    val heroDowned by viewModel.heroDowned.collectAsState()
    val bargains by viewModel.activeBargains.collectAsState()
    val mooncutCost = remember(bargains) { viewModel.getMooncutCost() }
    val markCost = remember(bargains) { viewModel.getWardensMarkCost() }
    val enemies = viewModel.battleEnemies.collectAsState()
    // Warden's Mark only affects elites and the boss; the button is off without one.
    val markTargetPresent by remember { derivedStateOf { enemies.value.any { it.type.isElite && it.currentHp > 0 } } }
    val heroHp = viewModel.battleHeroHp.collectAsState()
    val heroMaxHp = viewModel.battleHeroMaxHp.collectAsState()
    val hp by remember { derivedStateOf { heroHp.value.toInt() } }
    val maxHp by remember { derivedStateOf { heroMaxHp.value.toInt() } }

    val moonlight by viewModel.moonlight.collectAsState()
    val held by viewModel.heldBlessings.collectAsState()
    val needed = remember(moonlight, held) { viewModel.moonlightNeeded }

    Row(
        modifier.fillMaxWidth().nightPanel(alpha = 0.9f).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.hero_health, hp, maxHp),
                color = if (heroDowned) Night.Blood else Night.Text,
                style = MaterialTheme.typography.labelMedium,
            )
            Bar(hp.toFloat() / maxHp.coerceAtLeast(1), if (hp < maxHp * 0.3f) Night.Blood else Night.Moonlight, Modifier.fillMaxWidth())
            Text(stringResource(R.string.ember_essence, ember), color = Night.Ember, style = MaterialTheme.typography.labelMedium)
            Bar(ember / 100f, Night.Ember, Modifier.fillMaxWidth())
            Text(stringResource(R.string.moonlight_amount, moonlight.coerceAtMost(needed), needed), color = Night.Moon, style = MaterialTheme.typography.labelMedium)
            Bar(moonlight.toFloat() / needed, Night.Moon, Modifier.fillMaxWidth())
        }
        SkillButton(
            R.drawable.nb_icon_mooncut, stringResource(R.string.skill_mooncut), stringResource(R.string.costs_ember, mooncutCost),
            enabled = ember >= mooncutCost && !heroDowned, charge = ember.toFloat() / mooncutCost, color = Night.Moonlight,
            onClick = { viewModel.useSkillMooncut() }, modifier = Modifier.testTag("skill_mooncut"),
        )
        SkillButton(
            R.drawable.nb_icon_mark, stringResource(R.string.skill_wardens_mark),
            when {
                markTicks > 0 -> stringResource(R.string.active_seconds, markTicks / 30)
                !markTargetPresent -> stringResource(R.string.mark_no_target)
                else -> stringResource(R.string.costs_ember, markCost)
            },
            enabled = ember >= markCost && markTargetPresent, charge = ember.toFloat() / markCost, color = Night.Violet,
            onClick = { viewModel.useSkillWardensMark() }, modifier = Modifier.testTag("skill_mark"),
        )
    }
}

@Composable
private fun SkillButton(
    @DrawableRes art: Int,
    name: String,
    note: String,
    enabled: Boolean,
    charge: Float,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier.size(58.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(color.copy(alpha = if (enabled) 0.45f else 0.08f), Night.Ink)))
                .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClickLabel = name, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize().padding(2.dp)) {
                drawArc(color.copy(alpha = if (enabled) 1f else 0.55f), -90f, 360f * charge.coerceIn(0f, 1f), false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }
            Art(art, 44.dp, Modifier.alpha(if (enabled) 1f else 0.4f))
        }
        Text(name, color = if (enabled) Night.Text else Night.Mute, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        Text(note, color = if (enabled) color else Night.Mute, fontSize = 11.sp, lineHeight = 13.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun BattleArena(viewModel: GameViewModel, night: Int, coreHp: Int, coreMaxHp: Int, modifier: Modifier = Modifier) {
    val background = ImageBitmap.imageResource(R.drawable.nb_field_night)
    val sprites = rememberFieldSprites()

    // High-frequency state stays a State object and is read only inside the draw lambda,
    // so a battle tick redraws the canvas without recomposing the screen.
    val enemies = viewModel.battleEnemies.collectAsState()
    val projectiles = viewModel.battleProjectiles.collectAsState()
    val buildings = viewModel.placedBuildings.collectAsState()
    val rooted = viewModel.rootedBuildings.collectAsState()
    val heroX = viewModel.battleHeroX.collectAsState()
    val heroY = viewModel.battleHeroY.collectAsState()
    val heroTargetX = viewModel.battleHeroTargetX.collectAsState()
    val heroTargetY = viewModel.battleHeroTargetY.collectAsState()
    val heroDashing = viewModel.heroDashing.collectAsState()
    val lantern = viewModel.lastLanternActive.collectAsState()
    val mark = viewModel.wardensMarkTimeLeft.collectAsState()
    val texts = viewModel.floatingTexts.collectAsState()
    val downed by viewModel.heroDowned.collectAsState()
    val downedSeconds by viewModel.heroDownedSecondsLeft.collectAsState()
    val swings by viewModel.heroSwings.collectAsState()
    val combatFlash by viewModel.combatFlash.collectAsState()

    val zones = viewModel.dangerZones.collectAsState()
    val charges = viewModel.slashCharges.collectAsState()
    val combo by viewModel.combo.collectAsState()
    val audio = LocalAudio.current
    val view = LocalView.current
    // Where the finger is while a slash is being drawn, in arena fractions.
    val aim = remember { mutableStateOf<Offset?>(null) }

    val fx = remember { BattleFx() }
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = if (now < fx.frozenUntil) 0f else ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
                fx.observe(enemies.value, clock.floatValue)
                fx.advance(dt)
                clock.floatValue += dt
            }
        }
    }
    LaunchedEffect(viewModel) {
        fun point(x: Float, y: Float) = Offset(BattleGeometry.x(x), BattleGeometry.y(y))
        viewModel.battleEvents.collect { e ->
            when (e) {
                is BattleEvent.Slash -> {
                    fx.cuts += BattleFx.Cut(point(e.fromX, e.fromY), point(e.toX, e.toY), e.echo)
                    audio?.play(listOf(Sfx.SLASH1, Sfx.SLASH2, Sfx.SLASH3).random(), if (e.echo) 0.45f else 0.8f)
                    if (e.hits > 0) {
                        fx.comboAt = clock.floatValue
                        fx.shakeUntil = clock.floatValue + 0.05f * e.hits.coerceAtMost(5)
                        if (e.hits >= 3) fx.frozenUntil = System.nanoTime() + 45_000_000L
                        // Every hit of a streak rings a little higher than the last.
                        audio?.play(Sfx.HIT, 0.9f, 0.85f + 0.02f * viewModel.combo.value.coerceAtMost(35))
                        audio?.buzz(view)
                    }
                }
                is BattleEvent.Burst -> {
                    val at = point(e.x, e.y)
                    fx.rings += BattleFx.Ring(at, e.radius / 700f, Color(0xFFFFB14A), 0.35f)
                    fx.burst(at.x, at.y - 0.03f, Color(0xFFFFC46B), 22, 0.55f)
                    audio?.play(Sfx.BURST, 0.75f)
                }
                is BattleEvent.Surge -> {
                    fx.surgeAt = clock.floatValue
                    fx.rings += BattleFx.Ring(Offset(0.5f, 0.5f), 0.95f, Color(0xFFFFE7A6), 0.6f)
                    fx.shakeUntil = clock.floatValue + 0.35f
                    fx.frozenUntil = System.nanoTime() + 90_000_000L
                    audio?.play(Sfx.SURGE, 1f, 1f)
                    audio?.buzz(view, strong = true)
                }
                is BattleEvent.Slain -> {
                    audio?.play(Sfx.KILL, if (e.big) 1f else 0.6f)
                    if (e.big) {
                        fx.shakeUntil = clock.floatValue + 0.5f
                        fx.frozenUntil = System.nanoTime() + 160_000_000L
                        audio?.play(Sfx.BURST)
                        audio?.buzz(view, strong = true)
                    }
                }
                is BattleEvent.Strike -> {
                    val at = point(e.x, e.y)
                    fx.rings += BattleFx.Ring(at, e.radius / 700f, Color(0xFFFF4A5E), 0.3f)
                    fx.burst(at.x, at.y, Color(0xFFFF7A6B), 26, 0.45f)
                    fx.shakeUntil = clock.floatValue + 0.25f
                    audio?.play(Sfx.STRIKE)
                    if (e.hitHero) audio?.buzz(view, strong = true)
                }
                is BattleEvent.Zap -> {
                    fx.arcs += BattleFx.Arc(point(e.fromX, e.fromY), point(e.toX, e.toY), Random.nextInt())
                    audio?.play(Sfx.ZAP, 0.5f)
                }
                BattleEvent.Bolt -> audio?.play(Sfx.BOLT, 0.3f)
                BattleEvent.NoCharge -> audio?.play(Sfx.EMPTY, 0.6f)
                BattleEvent.CoreHit -> { audio?.play(Sfx.CORE); audio?.buzz(view, strong = true) }
                BattleEvent.HeroHit -> { audio?.play(Sfx.HURT, 0.8f); audio?.buzz(view) }
                BattleEvent.WallBroken -> audio?.play(Sfx.WALL)
                BattleEvent.BlessingReady -> audio?.play(Sfx.BLESSING, 1f, 1f)
                BattleEvent.ChampionArrives -> { audio?.play(Sfx.CHAMPION, 1f, 1f); fx.shakeUntil = clock.floatValue + 0.3f }
            }
        }
    }
    // Each counter also fires on first composition; its starting value is not an event.
    var seenSwings by remember { mutableStateOf(swings) }
    LaunchedEffect(swings) {
        if (swings != seenSwings) fx.slashAt = clock.floatValue
        seenSwings = swings
    }
    var seenFlash by remember { mutableStateOf(combatFlash) }
    LaunchedEffect(combatFlash) {
        if (combatFlash != seenFlash) {
            fx.flashAt = clock.floatValue
            fx.shakeUntil = clock.floatValue + 0.18f
        }
        seenFlash = combatFlash
    }
    var seenCore by remember { mutableStateOf(coreHp) }
    LaunchedEffect(coreHp) {
        if (coreHp < seenCore) {
            fx.shakeUntil = clock.floatValue + 0.35f
            fx.burst(0.5f, 0.9f, Color(0xFFFF5A5A), 24, 0.4f)
        }
        seenCore = coreHp
    }

    ArenaBox(modifier) { _, _ ->
        Box(
            Modifier.fillMaxSize().clipToBounds()
                .graphicsLayer {
                    val left = fx.shakeUntil - clock.floatValue
                    if (left > 0f) {
                        translationX = (Random.nextFloat() - 0.5f) * 40f * left / 0.35f
                        translationY = (Random.nextFloat() - 0.5f) * 40f * left / 0.35f
                    }
                }
                .pointerInput(Unit) {
                    // Drag and let go: the Warden cuts to that point. A tap only walks there.
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var at = down.position
                        var drawing = false
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            at = change.position
                            if (!drawing && (at - down.position).getDistance() > viewConfiguration.touchSlop) drawing = true
                            if (drawing) {
                                aim.value = Offset(at.x / size.width, at.y / size.height)
                                change.consume()
                            }
                            if (!change.pressed) break
                        }
                        aim.value = null
                        val x = BattleGeometry.logicalX(at.x / size.width)
                        val y = BattleGeometry.logicalY(at.y / size.height)
                        if (drawing) viewModel.slashTo(x, y) else viewModel.handleHeroTap(x, y)
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val t = clock.floatValue
                val w = size.width
                val h = size.height
                fun at(x: Float, y: Float) = Offset(x * w, y * h)

                drawFieldBackground(background)
                val coreColor = if (coreHp < coreMaxHp * 0.3f) Night.Blood else Color(0xFFFFB65C)
                drawLight(sprites.glow, at(0.5f, 0.93f), w * 0.34f, coreColor, 0.45f + 0.12f * sin(t * 2.4f))

                // Where the Warden is heading.
                val heroPos = at(BattleGeometry.x(heroX.value), BattleGeometry.y(heroY.value))
                val target = at(BattleGeometry.x(heroTargetX.value), BattleGeometry.y(heroTargetY.value))
                if (!downed && (target - heroPos).getDistance() > w * 0.04f) {
                    val r = w * (0.035f + 0.008f * sin(t * 8f))
                    drawOval(Night.Moonlight.copy(alpha = 0.8f), target - Offset(r, r * 0.45f), Size(r * 2f, r * 0.9f), style = Stroke(w * 0.005f))
                }

                zones.value.forEach { drawDanger(it, t) }

                // The line about to be cut, and whom it will catch.
                val aimed = aim.value
                if (aimed != null && !downed) {
                    val ready = charges.value >= 1f
                    val end = at(aimed.x, aimed.y)
                    val color = if (ready) Night.Moonlight else Night.Mute
                    drawLine(color.copy(alpha = 0.18f), heroPos, end, w * 0.16f, StrokeCap.Round)
                    drawLine(color.copy(alpha = 0.85f), heroPos, end, w * 0.008f, StrokeCap.Round)
                    if (ready) enemies.value.forEach { e ->
                        val ex = viewModel.getLaneX(e.lane)
                        val ey = 8f * e.progress
                        if (distanceToPath(ex, ey, heroX.value, heroY.value, BattleGeometry.logicalX(aimed.x), BattleGeometry.logicalY(aimed.y)) < 72f) {
                            val c = at(BattleGeometry.x(ex) + e.sway(), BattleGeometry.y(ey))
                            drawOval(Night.Moonlight, c - Offset(w * 0.07f, w * 0.032f), Size(w * 0.14f, w * 0.064f), style = Stroke(w * 0.007f))
                        }
                    }
                }

                // Everything that stands on the ground, far to near.
                val draws = ArrayList<Pair<Float, () -> Unit>>()
                buildings.value.forEach { (key, b) ->
                    val foot = at(BattleGeometry.laneX(b.lane), BattleGeometry.yOfProgress(viewModel.getPosProgress(b.position)))
                    // An enemy held by a wall stands behind it.
                    draws += foot.y + h * 0.03f to {
                        drawStructure(b, sprites.buildings.getValue(b.type), sprites.glow, foot, t, rooted = key in rooted.value)
                        drawSmallBar(foot + Offset(0f, h * 0.018f), w * 0.11f, b.currentHp.toFloat() / b.maxHp, Night.Moonlight)
                    }
                }
                enemies.value.forEach { e ->
                    val foot = at(BattleGeometry.laneX(e.lane) + e.sway(), BattleGeometry.yOfProgress(e.progress))
                    draws += foot.y to { drawEnemy(e, sprites, foot, t, fx.hitAt[e.id], marked = mark.value > 0 && e.type.isElite) }
                }
                fx.ghosts.forEach { g ->
                    val k = g.age / BattleFx.GHOST_LIFE
                    val foot = at(g.x, g.y)
                    draws += foot.y to {
                        drawStanding(sprites.enemies.getValue(g.type), foot, w * g.type.fieldHeight, squash = 1f - 0.55f * k, alpha = 1f - k, tint = ASH)
                    }
                }
                draws += heroPos.y to {
                    drawHero(sprites, heroPos, heroTargetX.value < heroX.value - 4f, heroDashing.value, downed, lantern.value, t, t - fx.slashAt)
                }
                draws.sortBy { it.first }
                draws.forEach { it.second() }
                if (!downed) drawCharges(heroPos, charges.value, viewModel.maxSlashCharges)
                fx.cuts.forEach { drawCut(at(it.a.x, it.a.y), at(it.b.x, it.b.y), it.age / BattleFx.CUT_LIFE, it.echo) }
                fx.rings.forEach { ring ->
                    val k = ring.age / ring.life
                    val c = at(ring.at.x, ring.at.y)
                    val r = ring.radius * w * (0.35f + 0.65f * (1f - (1f - k) * (1f - k)))
                    drawLight(sprites.glow, c, r * 1.3f, ring.color, (1f - k) * 0.8f)
                    drawOval(ring.color.copy(alpha = 1f - k), c - Offset(r, r * 0.7f), Size(r * 2f, r * 1.4f), style = Stroke(w * 0.018f * (1f - k)), blendMode = BlendMode.Plus)
                }
                fx.arcs.forEach { arc -> drawArcBolt(at(arc.a.x, arc.a.y), at(arc.b.x, arc.b.y), arc.seed, 1f - arc.age / BattleFx.ARC_LIFE) }

                projectiles.value.forEach { p ->
                    // Bolts leave the tower's crystal, so lift them off the ground line.
                    val c = at(BattleGeometry.x(p.currentX), BattleGeometry.y(p.currentY)) - Offset(0f, w * 0.10f)
                    drawLight(sprites.glow, c, w * 0.06f, Color(0xFF57D7FF), 0.8f)
                    drawCircle(Color.White, w * 0.011f, c)
                }
                fx.sparks.forEach { s ->
                    val k = 1f - s.age / s.life
                    drawCircle(s.color.copy(alpha = k), s.size * w * k, at(s.x, s.y), blendMode = BlendMode.Plus)
                }

                drawRect(
                    Brush.radialGradient(
                        0.55f to Color.Transparent, 1f to Night.Ink.copy(alpha = 0.55f),
                        center = Offset(w / 2f, h * 0.55f), radius = h * 0.72f,
                    )
                )
                val surge = 1f - (t - fx.surgeAt) / 0.5f
                if (surge > 0f) drawRect(Color(0xFFFFE7A6).copy(alpha = surge * 0.14f), blendMode = BlendMode.Plus)
                val flash = 0.10f - (t - fx.flashAt)
                if (flash > 0f) drawRect(Color(0xFFCFF3FF).copy(alpha = flash))
            }

            texts.value.forEach { key(System.identityHashCode(it)) { BattleText(it) { clock.floatValue } } }

            if (combo >= 3) ComboCounter(combo, { clock.floatValue - fx.comboAt }, Modifier.align(Alignment.TopEnd).padding(top = 44.dp, end = 14.dp))

            // First-night hint: nothing else on screen says how to slash.
            if (night == 1 && !downed) {
                Text(
                    stringResource(R.string.battle_move_hint),
                    color = Night.Text, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp).nightPanel(alpha = 0.7f).padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            if (downed) {
                Text(
                    stringResource(R.string.hero_downed_label, downedSeconds),
                    color = Night.Text, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.Center).nightPanel(Night.Blood).padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun ComboCounter(combo: Int, sinceHit: () -> Float, modifier: Modifier = Modifier) {
    val color = when {
        combo >= 50 -> Color(0xFFFF7AC8)
        combo >= 25 -> Color(0xFFFFD76B)
        else -> Night.Moonlight
    }
    Column(
        modifier.graphicsLayer {
            val pop = 1f + 0.45f * (1f - sinceHit() / 0.18f).coerceIn(0f, 1f)
            scaleX = pop
            scaleY = pop
            // Grows inward, so the number never leaves the field.
            transformOrigin = TransformOrigin(1f, 0f)
        },
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            "$combo",
            style = TextStyle(color = color, fontSize = 44.sp, lineHeight = 44.sp, fontWeight = FontWeight.Black, shadow = Shadow(Color.Black, Offset(0f, 4f), 14f)),
        )
        Text(
            stringResource(R.string.combo_label),
            style = TextStyle(color = Night.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold, shadow = Shadow(Color.Black, Offset(0f, 2f), 6f)),
        )
    }
}

/** The night stands still until one of three blessings is taken. */
@Composable
private fun BlessingChoice(viewModel: GameViewModel) {
    val options by viewModel.blessingOptions.collectAsState()
    val held by viewModel.heldBlessings.collectAsState()
    val audio = LocalAudio.current
    if (options.isEmpty()) return
    Box(
        Modifier.fillMaxSize().background(Night.Ink.copy(alpha = 0.8f))
            // Swallows taps meant for the field behind.
            .clickable(interactionSource = null, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 520.dp).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.blessing_title), color = Night.Moon, style = MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp))
            options.forEachIndexed { i, blessing ->
                BlessingCard(blessing, held.firstOrNull { it.first == blessing }?.second ?: 0, Modifier.testTag("blessing_$i")) {
                    audio?.play(Sfx.CHOOSE, 1f, 1f)
                    viewModel.chooseBlessing(blessing)
                }
            }
            if (held.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { held.take(10).forEach { (b, _) -> Art(b.art, 32.dp) } }
            }
        }
    }
}

@Composable
private fun BlessingCard(blessing: Blessing, stack: Int, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().nightPanel(edge = if (blessing.isFusion) Night.Ember else Night.Moonlight, alpha = 0.98f)
            .clickable(role = Role.Button, onClick = onClick).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Art(blessing.art, 88.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (blessing.isFusion) Text(stringResource(R.string.blessing_fusion), color = Night.Ember, style = MaterialTheme.typography.labelMedium)
            Text(stringResource(blessing.label), color = Night.Moon, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(blessing.description), color = Night.Text, style = MaterialTheme.typography.bodyLarge)
            if (blessing.maxStack > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(blessing.maxStack) { i ->
                        Box(Modifier.size(width = 22.dp, height = 5.dp).background(if (i <= stack) Night.Moon.copy(alpha = if (i == stack) 0.55f else 1f) else Color.White.copy(alpha = 0.15f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleText(text: FloatingText, frame: () -> Float) {
    val number = remember(text) { text.text.all { it.isDigit() } }
    // Popups born on the same spot fan out instead of piling up.
    val drift = remember(text) { Random.nextFloat() - 0.5f }
    Text(
        text.text,
        color = Color(text.colorHex),
        style = TextStyle(fontSize = if (number) 17.sp else 12.sp, fontWeight = FontWeight.ExtraBold, shadow = Shadow(Color.Black, Offset(0f, 2f), 6f)),
        maxLines = 1,
        softWrap = false,
        // Centred on its point, drifting up, and kept inside the arena.
        modifier = Modifier.graphicsLayer {
            // The engine counts the text down in place, so its age is read again on every frame.
            frame()
            val life = (text.ticksRemaining / 30f).coerceIn(0f, 1f)
            alpha = (life * 2f).coerceAtMost(1f)
            translationY = -size.width * 0.09f * (1f - life)
            val pop = if (number) 1f + 0.5f * ((life - 0.85f) / 0.15f).coerceIn(0f, 1f) else 1f
            scaleX = pop
            scaleY = pop
        }.layout { measurable, constraints ->
            val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            val w = constraints.maxWidth
            val h = constraints.maxHeight
            val x = BattleGeometry.x(text.x) * w - p.width / 2f + drift * w * 0.13f
            val y = BattleGeometry.y(text.y) * h - p.height / 2f - w * (0.08f + 0.05f * drift)
            layout(w, h) {
                p.place(x.toInt().coerceIn(0, maxOf(0, w - p.width)), y.toInt().coerceIn(0, maxOf(0, h - p.height)))
            }
        },
    )
}

private fun DrawScope.drawDanger(z: DangerZone, t: Float) {
    val c = Offset(BattleGeometry.x(z.x) * size.width, BattleGeometry.y(z.y) * size.height)
    val rx = z.radius / 180f * 0.255f * size.width
    val ry = rx * 0.75f
    val k = 1f - z.ticksLeft.toFloat() / z.totalTicks
    drawOval(Color(0xFFFF2F4A).copy(alpha = 0.20f + 0.08f * sin(t * 24f)), c - Offset(rx, ry), Size(rx * 2f, ry * 2f))
    drawOval(Color(0xFFFF2F4A).copy(alpha = 0.42f), c - Offset(rx * k, ry * k), Size(rx * 2f * k, ry * 2f * k))
    drawOval(Color(0xFFFF8A8A), c - Offset(rx, ry), Size(rx * 2f, ry * 2f), style = Stroke(size.width * 0.008f))
}

/** Slash charges as small moons under the Warden's feet, where the eye already is. */
private fun DrawScope.drawCharges(foot: Offset, charges: Float, max: Int) {
    val gap = size.width * 0.036f
    repeat(max) { i ->
        val c = foot + Offset((i - (max - 1) / 2f) * gap, size.width * 0.045f)
        val fill = (charges - i).coerceIn(0f, 1f)
        drawCircle(Night.Ink.copy(alpha = 0.85f), gap * 0.42f, c)
        drawCircle(if (fill >= 1f) Night.Moonlight else Night.Moonlight.copy(alpha = 0.45f), gap * 0.32f * fill, c)
    }
}

private fun DrawScope.drawCut(a: Offset, b: Offset, k: Float, echo: Boolean) {
    val d = b - a
    val len = d.getDistance()
    if (len < 1f) return
    val normal = Offset(-d.y / len, d.x / len)
    val fade = 1f - k
    // The tail closes up behind the blade.
    val start = a + d * (k * k * 0.85f)
    val mid = (start + b) / 2f
    val color = if (echo) Night.Violet else Night.Moonlight
    fun blade(half: Float, tint: Color) {
        val path = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(mid.x + normal.x * half, mid.y + normal.y * half, b.x, b.y)
            quadraticTo(mid.x - normal.x * half * 0.6f, mid.y - normal.y * half * 0.6f, start.x, start.y)
            close()
        }
        drawPath(path, tint, blendMode = BlendMode.Plus)
    }
    blade(size.width * 0.075f * fade, color.copy(alpha = 0.28f * fade))
    blade(size.width * 0.034f * fade, color.copy(alpha = 0.75f * fade))
    blade(size.width * 0.012f * fade, Color.White.copy(alpha = fade))
}

private fun DrawScope.drawArcBolt(a: Offset, b: Offset, seed: Int, alpha: Float) {
    val random = Random(seed)
    val path = Path().apply {
        moveTo(a.x, a.y - size.width * 0.08f)
        for (i in 1..6) {
            val p = a + (b - a) * (i / 7f)
            lineTo(p.x + (random.nextFloat() - 0.5f) * size.width * 0.07f, p.y - size.width * 0.08f + (random.nextFloat() - 0.5f) * size.width * 0.07f)
        }
        lineTo(b.x, b.y - size.width * 0.08f)
    }
    drawPath(path, Night.Moonlight.copy(alpha = alpha * 0.5f), style = Stroke(size.width * 0.02f), blendMode = BlendMode.Plus)
    drawPath(path, Color.White.copy(alpha = alpha), style = Stroke(size.width * 0.006f))
}

/** Height of a monster as a share of the arena width. */
private val EnemyType.fieldHeight: Float
    get() = when (this) {
        EnemyType.HUSKLING -> 0.17f
        EnemyType.BONE_RUNNER -> 0.16f
        EnemyType.LANTERN_EATER -> 0.21f
        EnemyType.GRAVE_BRUTE -> 0.26f
        EnemyType.HEX_ARCHER -> 0.20f
        EnemyType.NIGHTSEED_HERALD -> 0.40f
    }

private val ASH = ColorFilter.tint(Color(0xFF2A1830), BlendMode.SrcAtop)
private val HIT = ColorFilter.tint(Color(0x4DFFFFFF), BlendMode.SrcAtop)
private val STUNNED = ColorFilter.tint(Color(0x8057D7FF), BlendMode.SrcAtop)
private val SLOWED = ColorFilter.tint(Color(0x555A6BFF), BlendMode.SrcAtop)

/** Keeps a crowd from stacking into one figure: a stable sideways step per enemy. */
private fun EnemyInstance.sway(): Float = if (type.isBoss) 0f else ((id.hashCode() and 0xFF) / 255f - 0.5f) * 0.07f

private fun DrawScope.drawEnemy(e: EnemyInstance, sprites: FieldSprites, foot: Offset, t: Float, hitAt: Float?, marked: Boolean) {
    val height = size.width * e.type.fieldHeight * if (e.isChampion) 1.45f else 1f
    val pace = when (e.type) {
        EnemyType.BONE_RUNNER -> 15f
        EnemyType.GRAVE_BRUTE -> 5f
        EnemyType.NIGHTSEED_HERALD -> 2.2f
        else -> 8f
    }
    val phase = (e.id.hashCode() and 0xFF) / 40f
    val step = if (e.isStunned) 0f else sin(t * pace + phase)
    val lift = abs(step) * height * 0.05f
    val sinceHit = if (hitAt == null) 1f else t - hitAt

    drawFootShadow(foot, height * 0.62f)
    if (e.type == EnemyType.LANTERN_EATER || e.type.isBoss) {
        drawLight(sprites.glow, foot - Offset(0f, height * 0.5f), height * 0.6f, Color(0xFFFFB040), 0.30f + 0.10f * sin(t * 3f))
    }
    if (e.isChampion) drawLight(sprites.glow, foot - Offset(0f, height * 0.45f), height * 0.8f, Night.Blood, 0.45f + 0.12f * sin(t * 4f))
    if (marked) drawLight(sprites.glow, foot - Offset(0f, height * 0.5f), height * 0.75f, Night.Violet, 0.55f)
    drawStanding(
        sprites.enemies.getValue(e.type),
        foot - Offset(0f, lift - if (sinceHit < 0.12f) -size.width * 0.012f else 0f),
        height,
        tilt = step * 3.5f,
        squash = 1f - abs(step) * 0.03f,
        tint = when {
            sinceHit < 0.09f -> HIT
            e.isStunned -> STUNNED
            e.isSlowed -> SLOWED
            else -> null
        },
    )
    if (e.currentHp < e.maxHp || e.type.isElite || e.isChampion) {
        drawSmallBar(foot - Offset(0f, height * 1.06f + lift), height * 0.55f, e.currentHp.toFloat() / e.maxHp, Night.Blood)
    }
}

private fun DrawScope.drawHero(
    sprites: FieldSprites,
    foot: Offset,
    facingLeft: Boolean,
    dashing: Boolean,
    downed: Boolean,
    lantern: Boolean,
    t: Float,
    sinceSlash: Float,
) {
    val height = size.width * 0.21f
    drawFootShadow(foot, height * 0.6f)
    if (downed) {
        drawStanding(sprites.heroDown, foot, height * 0.8f, alpha = 0.85f)
        return
    }
    val slashing = sinceSlash in 0f..0.2f
    drawLight(sprites.glow, foot - Offset(0f, height * 0.4f), height * if (lantern) 1.9f else 1.2f, Color(0xFFFFC56B), if (lantern) 0.6f else 0.38f)
    val image = when {
        dashing -> sprites.heroDash
        slashing -> sprites.heroSlash
        else -> sprites.heroIdle
    }
    if (dashing) {
        for (i in 3 downTo 1) drawStanding(image, foot + Offset(0f, height * 0.28f * i), height, flip = facingLeft, alpha = 0.16f)
    }
    drawStanding(
        image, foot, height * if (slashing) 1.12f else 1f,
        squash = if (dashing || slashing) 1f else 1f + 0.015f * sin(t * 3f),
        flip = facingLeft,
    )
}
