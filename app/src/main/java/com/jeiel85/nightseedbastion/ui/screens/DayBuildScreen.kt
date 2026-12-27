package com.jeiel85.nightseedbastion.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.ui.components.*
import com.jeiel85.nightseedbastion.ui.theme.Night
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.jeiel85.nightseedbastion.data.BuildingInstance
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.ui.LocalAudio
import com.jeiel85.nightseedbastion.ui.Sfx
import com.jeiel85.nightseedbastion.ui.art
import com.jeiel85.nightseedbastion.ui.battle.ArenaBox
import com.jeiel85.nightseedbastion.ui.battle.BattleGeometry
import com.jeiel85.nightseedbastion.ui.battle.drawFieldBackground
import com.jeiel85.nightseedbastion.ui.battle.drawStructure
import com.jeiel85.nightseedbastion.ui.battle.rememberBuildingSprites
import com.jeiel85.nightseedbastion.ui.battle.rememberGlow
import com.jeiel85.nightseedbastion.ui.localizedDescription
import com.jeiel85.nightseedbastion.ui.localizedName
import kotlin.math.PI
import kotlin.math.sin

private typealias Slot = Pair<PlayLane, SlotPosition>

private const val REPAIR_COST = 25

/** Day: the same field as the night battle, in daylight, with nine places to build on. */
@Composable
fun DayBuildScreen(viewModel: GameViewModel, modifier: Modifier = Modifier) {
    val night by viewModel.currentNight.collectAsState()
    val coreHp by viewModel.coreHp.collectAsState()
    val coreMaxHp by viewModel.coreMaxHp.collectAsState()
    val shards by viewModel.moonshards.collectAsState()
    val hope by viewModel.hope.collectAsState()
    val placed by viewModel.placedBuildings.collectAsState()

    var selected by remember { mutableStateOf<Slot?>(null) }
    val audio = LocalAudio.current
    var askRepair by remember { mutableStateOf(false) }

    // Back closes the build panel first, then leaves for the menu (the run stays saved).
    BackHandler { if (selected != null) selected = null else viewModel.exitToMainMenu() }

    if (askRepair) {
        ConfirmDialog(
            title = stringResource(R.string.core_retrofit_title),
            body = stringResource(R.string.core_retrofit_desc),
            confirm = stringResource(R.string.repair_25_shards),
            cancel = stringResource(R.string.cancel),
            onConfirm = { viewModel.repairCoreProgressive(); askRepair = false },
            onDismiss = { askRepair = false },
            enabled = shards >= REPAIR_COST && coreHp < coreMaxHp,
            tone = ButtonTone.PRIMARY,
        )
    }

    val hud = @Composable { m: Modifier ->
        Column(m.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f).nightPanel(alpha = 0.82f).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(stringResource(R.string.day_before_night, night), color = Night.Moon, style = MaterialTheme.typography.titleMedium)
                    NightTrack(night, 7, Modifier.padding(top = 3.dp))
                }
                NightButton(stringResource(R.string.exit), { viewModel.exitToMainMenu() }, tone = ButtonTone.QUIET)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatChip(
                    R.drawable.nb_icon_core, "$coreHp/$coreMaxHp", stringResource(R.string.core_life),
                    Modifier.weight(1.15f).clickable(role = Role.Button) { askRepair = true },
                    if (coreHp < coreMaxHp * 0.3f) Night.Blood else Night.Text,
                )
                StatChip(R.drawable.nb_icon_shard, "$shards", stringResource(R.string.moonshards), Modifier.weight(1f), Night.Moon)
                StatChip(R.drawable.nb_icon_hope, "$hope", stringResource(R.string.hope_label), Modifier.weight(0.9f), Night.Moonlight)
            }
        }
    }
    val controls = @Composable { m: Modifier ->
        val slot = selected
        if (slot == null) {
            NightButton(
                stringResource(R.string.initiate_dusk), { viewModel.triggerBeginDusk() },
                m.fillMaxWidth().testTag("begin_dusk_button"),
            )
        } else {
            val (lane, position) = slot
            val building = placed["${lane.name}_${position.name}"]
            Column(m.fillMaxWidth().nightPanel(alpha = 0.96f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.slot_location, lane.localizedName(), position.localizedName()),
                    color = Night.Mute, style = MaterialTheme.typography.labelMedium,
                )
                if (building == null) {
                    BuildPanel(shards, onClose = { selected = null }) { type ->
                        if (viewModel.buildBuilding(lane, position, type)) audio?.play(Sfx.BUILD)
                        selected = null
                    }
                } else {
                    ManagePanel(
                        building, shards,
                        onUpgrade = { if (viewModel.upgradeBuilding(lane, position)) audio?.play(Sfx.BUILD); selected = null },
                        onDemolish = { viewModel.demolishBuilding(lane, position); selected = null },
                        onClose = { selected = null },
                    )
                }
            }
        }
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Box(modifier.fillMaxSize().background(Night.Ink).systemBarsPadding()) {
        if (isLandscape) {
            Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    hud(Modifier)
                    controls(Modifier)
                }
                DayField(placed, selected, viewModel::getPosProgress, { selected = it }, Modifier.weight(1.3f).fillMaxHeight())
            }
        } else {
            DayField(placed, selected, viewModel::getPosProgress, { selected = it }, Modifier.fillMaxSize().padding(top = 122.dp, bottom = 68.dp))
            hud(Modifier.align(Alignment.TopCenter).padding(8.dp))
            controls(Modifier.align(Alignment.BottomCenter).padding(8.dp))
        }
    }
}

@Composable
private fun DayField(
    placed: Map<String, BuildingInstance>,
    selected: Slot?,
    progressOf: (SlotPosition) -> Float,
    onSelect: (Slot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = ImageBitmap.imageResource(R.drawable.nb_field_day)
    val sprites = rememberBuildingSprites()
    val glow = rememberGlow()
    val time = rememberInfiniteTransition(label = "day").animateFloat(
        0f, 20f * PI.toFloat(), infiniteRepeatable(tween(62_800, easing = LinearEasing)), label = "time",
    )
    ArenaBox(modifier) { width, height ->
        Canvas(Modifier.fillMaxSize()) {
            drawFieldBackground(background)
            fun footOf(lane: PlayLane, position: SlotPosition) =
                Offset(BattleGeometry.laneX(lane) * size.width, BattleGeometry.yOfProgress(progressOf(position)) * size.height)

            // Building sites lie on the ground, so they go first and structures may cover them.
            for (position in SlotPosition.entries) for (lane in PlayLane.entries) {
                val empty = "${lane.name}_${position.name}" !in placed
                val chosen = selected == Slot(lane, position)
                if (!empty && !chosen) continue
                val foot = footOf(lane, position)
                val r = size.width * 0.075f
                val color = if (chosen) Night.Moon else Night.Text.copy(alpha = 0.6f + 0.25f * sin(time.value * 2f))
                drawOval(Night.Ink.copy(alpha = 0.45f), foot - Offset(r, r * 0.6f), Size(r * 2f, r * 1.2f))
                drawOval(color, foot - Offset(r, r * 0.6f), Size(r * 2f, r * 1.2f), style = Stroke(size.width * 0.006f))
                if (empty) {
                    val arm = r * 0.34f
                    val stroke = size.width * 0.009f
                    drawLine(color, foot - Offset(arm, 0f), foot + Offset(arm, 0f), stroke, StrokeCap.Round)
                    drawLine(color, foot - Offset(0f, arm * 0.7f), foot + Offset(0f, arm * 0.7f), stroke, StrokeCap.Round)
                }
            }
            for (position in SlotPosition.entries) for (lane in PlayLane.entries) {
                val building = placed["${lane.name}_${position.name}"] ?: continue
                val foot = footOf(lane, position)
                drawStructure(building, sprites.getValue(building.type), glow, foot, time.value)
                // One lit stone per level.
                repeat(building.type.maxLevel) { i ->
                    val c = foot + Offset((i - (building.type.maxLevel - 1) / 2f) * size.width * 0.034f, size.height * 0.026f)
                    drawCircle(Night.Ink, size.width * 0.014f, c)
                    drawCircle(if (i < building.level) Night.Moon else Color(0xFF4A4A55), size.width * 0.010f, c)
                }
            }
        }
        for (position in SlotPosition.entries) for (lane in PlayLane.entries) {
            val building = placed["${lane.name}_${position.name}"]
            val place = stringResource(R.string.slot_location, lane.localizedName(), position.localizedName())
            val what = building?.let { stringResource(R.string.building_level, it.type.localizedName(), it.level) } ?: stringResource(R.string.deploy_defense)
            val touchW = width * 0.25f
            val touchH = height * 0.15f
            Box(
                Modifier
                    .offset(width * BattleGeometry.laneX(lane) - touchW / 2, height * BattleGeometry.yOfProgress(progressOf(position)) - touchH * 0.72f)
                    .size(touchW, touchH)
                    .clickable(interactionSource = null, indication = null, role = Role.Button) { onSelect(Slot(lane, position)) }
                    .semantics { contentDescription = "$place, $what" }
                    .testTag("slot_${lane.name}_${position.name}")
            )
        }
    }
}

@Composable
private fun BuildPanel(shards: Int, onClose: () -> Unit, onBuild: (BuildingType) -> Unit) {
    var choice by remember { mutableStateOf(BuildingType.WATCHTOWER) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BuildingType.entries.filter { !it.isCore }.forEach { type ->
            val affordable = shards >= type.cost
            Column(
                Modifier.width(92.dp)
                    .nightPanel(edge = if (type == choice) Night.Moon else Color(0xFF454A5E))
                    .clickable(role = Role.RadioButton) { choice = type }
                    .testTag("build_${type.id}")
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Art(type.art, 64.dp, Modifier.alpha(if (affordable) 1f else 0.45f))
                Text(type.localizedName(), color = Night.Text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Art(R.drawable.nb_icon_shard, 18.dp)
                    Text("${type.cost}", color = if (affordable) Night.Moon else Night.Blood, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
    Text(choice.localizedDescription(), color = Night.Text, style = MaterialTheme.typography.bodyMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NightButton(stringResource(R.string.close), onClose, Modifier.weight(1f), ButtonTone.QUIET)
        NightButton(
            stringResource(R.string.build_cost, choice.cost), { onBuild(choice) },
            Modifier.weight(1.6f).testTag("build_confirm"), enabled = shards >= choice.cost,
        )
    }
}

@Composable
private fun ManagePanel(b: BuildingInstance, shards: Int, onUpgrade: () -> Unit, onDemolish: () -> Unit, onClose: () -> Unit) {
    val maxed = b.level >= b.type.maxLevel
    val cost = b.getUpgradeCost()
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Art(b.type.art, 84.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.building_level_full, b.type.localizedName(), b.level), color = Night.Moon, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.vitality_durability, b.currentHp, b.maxHp), color = Night.Text, style = MaterialTheme.typography.labelMedium)
            Bar(b.currentHp.toFloat() / b.maxHp, Night.Moonlight, Modifier.fillMaxWidth())
            Text(b.type.localizedDescription(), color = Night.Text, style = MaterialTheme.typography.bodyMedium)
        }
    }
    // There is no paid repair: surviving buildings are restored for free at dawn.
    NightButton(
        if (maxed) stringResource(R.string.max_level) else stringResource(R.string.upgrade_cost, cost),
        onUpgrade, Modifier.fillMaxWidth(), enabled = !maxed && shards >= cost,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NightButton(stringResource(R.string.close), onClose, Modifier.weight(1f), ButtonTone.QUIET)
        NightButton(stringResource(R.string.demolish_refund, b.type.cost / 2), onDemolish, Modifier.weight(1.6f), ButtonTone.DANGER)
    }
}
