package com.jeiel85.nightseedbastion.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.data.BuildingInstance
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.game.Run
import com.jeiel85.nightseedbastion.game.RunLook
import com.jeiel85.nightseedbastion.ui.Sfx
import com.jeiel85.nightseedbastion.ui.components.Choice
import com.jeiel85.nightseedbastion.ui.components.Foot
import com.jeiel85.nightseedbastion.ui.components.Head
import com.jeiel85.nightseedbastion.ui.components.Line
import com.jeiel85.nightseedbastion.ui.components.Note
import com.jeiel85.nightseedbastion.ui.components.Pips
import com.jeiel85.nightseedbastion.ui.components.PlainButton
import com.jeiel85.nightseedbastion.ui.components.SolidButton
import com.jeiel85.nightseedbastion.ui.components.low
import com.jeiel85.nightseedbastion.ui.components.press
import com.jeiel85.nightseedbastion.ui.components.side
import com.jeiel85.nightseedbastion.ui.does
import com.jeiel85.nightseedbastion.ui.heavy
import com.jeiel85.nightseedbastion.ui.image
import com.jeiel85.nightseedbastion.ui.theme.Night
import com.jeiel85.nightseedbastion.ui.title
import com.jeiel85.nightseedbastion.view.World

private const val CORE = "CORE"
private val TO_BUILD = BuildingType.entries.filter { !it.isCore }.sortedBy { listOf(BuildingType.WATCHTOWER, BuildingType.EMBER_BRAZIER, BuildingType.THORN_WALL, BuildingType.GRAVE_SNARE, BuildingType.MOONWELL, BuildingType.BELL_SHRINE).indexOf(it) }

/** By day the wall itself is the board: its nine places are touched where they are. */
@Composable
fun BoxScope.DayScreen(vm: GameViewModel, world: World) {
    val run = vm.look ?: return
    var chosen by rememberSaveable { mutableStateOf("") }
    var settings by rememberSaveable { mutableStateOf(false) }
    val at = chosen.split("_").takeIf { it.size == 2 }?.let { PlayLane.valueOf(it[0]) to SlotPosition.valueOf(it[1]) }
    // The lower a place is, the more the wall has to come up to keep it above the list.
    val beside = low
    SideEffect { world.lift = if (beside) 0f else when (at?.second) { SlotPosition.OUTER -> 9f; SlotPosition.MID -> 5.6f; SlotPosition.INNER -> 2.2f; null -> 0f } }
    DisposableEffect(Unit) { onDispose { world.lift = 0f } }

    if (!settings) Places(run, world, chosen) { chosen = if (chosen == it) "" else it }
    Head(Modifier.padding(top = 6.dp, end = if (beside) side else 0.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(R.string.day_before, run.night), color = Night.Bone, style = MaterialTheme.typography.titleMedium)
            Note(stringResource(R.string.core_and_hope, run.core, run.coreMax, run.hope), color = Night.Bone)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("${run.shards}", Modifier.testTag("shards"), color = Night.Moon, style = MaterialTheme.typography.displaySmall)
            Note(stringResource(R.string.shards), color = Night.Bone)
        }
    }
    when {
        settings -> Settings { settings = false }
        chosen == CORE -> CoreSheet(run, { vm.repairCore() }) { chosen = "" }
        at != null -> {
            val b = run.works[Run.key(at.first, at.second)]
            if (b == null) BuildSheet(run, at.first, at.second, { chosen = "" }) { if (vm.build(at.first, at.second, it)) chosen = "" }
            else WorkSheet(run, b, { vm.upgrade(at.first, at.second) }, { if (vm.demolish(at.first, at.second)) chosen = "" }) { chosen = "" }
        }
        else -> Foot {
            val heavy = remember(run.night, run.pacts) { heavy(vm.omen()) }
            Note(stringResource(heavy), Modifier.padding(bottom = if (vm.isNew && run.night == 1) 2.dp else 12.dp), Night.Bone)
            if (vm.isNew && run.night == 1) Note(stringResource(R.string.hint_day), Modifier.padding(bottom = 12.dp), Night.Bone)
            SolidButton(stringResource(R.string.to_dusk), Modifier.testTag("dusk"), sound = Sfx.DUSK) { vm.toDusk() }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                PlainButton(stringResource(R.string.to_title), Modifier.testTag("title"), Night.Mute) { vm.toTitle() }
                PlainButton(stringResource(R.string.settings), color = Night.Mute) { settings = true }
            }
        }
    }
}

/** Rings on the wall where something can stand, and over what stands there. */
@Composable
private fun Places(run: RunLook, world: World, chosen: String, choose: (String) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val p = world.places; val w = maxWidth; val h = maxHeight
    var i = 0
    for (lane in PlayLane.entries) for (slot in SlotPosition.entries) {
        val key = Run.key(lane, slot); val b = run.works[key]; val x = w * p[i++]; val y = h * p[i++]
        val where = stringResource(R.string.place, stringResource(lane.title), stringResource(slot.title)); val what = b?.let { stringResource(R.string.name_level, stringResource(it.type.title), it.level) } ?: stringResource(R.string.empty_place)
        Box(Modifier.offset(x - 40.dp, y - 40.dp).size(80.dp).testTag(key).semantics { contentDescription = "$where, $what" }.press { choose(key) }, Alignment.Center) {
            val on = chosen == key
            if (chosen.isNotEmpty() && !on) return@Box
            if (b == null) Canvas(Modifier.size(38.dp)) {
                val c = if (on) Night.Bone else Night.Bone.copy(alpha = 0.92f); drawCircle(Color(0x66070A11), size.minDimension / 2); drawCircle(c, size.minDimension / 2 - 1.dp.toPx(), style = Stroke(if (on) 2.6.dp.toPx() else 1.6.dp.toPx()))
                val r = 7.dp.toPx(); drawLine(c, center - Offset(r, 0f), center + Offset(r, 0f), 1.8.dp.toPx(), StrokeCap.Round); drawLine(c, center - Offset(0f, r), center + Offset(0f, r), 1.8.dp.toPx(), StrokeCap.Round)
            } else if (on) Canvas(Modifier.size(76.dp)) { drawCircle(Night.Bone, size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx())) }
            else if (b.level > 1) Pips(b.level, b.level, Modifier.align(Alignment.BottomCenter), label = "")
        }
    }
    val core = stringResource(R.string.work_core)
    Box(Modifier.offset(w * p[i] - 44.dp, h * p[i + 1] - 44.dp).size(88.dp).testTag(CORE).semantics { contentDescription = core }.press { choose(CORE) }, Alignment.Center) { if (chosen == CORE) Canvas(Modifier.size(84.dp)) { drawCircle(Night.Bone, size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx())) } }
}

@Composable
private fun Price(shards: Int, can: Boolean) = Text("$shards", color = if (can) Night.Moon else Night.Mute.copy(alpha = 0.65f), style = MaterialTheme.typography.titleLarge)

@Composable
private fun BoxScope.BuildSheet(run: RunLook, lane: PlayLane, slot: SlotPosition, close: () -> Unit, build: (BuildingType) -> Unit) = Foot(onBack = close, most = 0.54f) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Note(stringResource(R.string.place, stringResource(lane.title), stringResource(slot.title)), color = Night.Bone); PlainButton(stringResource(R.string.close), color = Night.Mute, onClick = close) }
    for (t in TO_BUILD) {
        val can = run.shards >= t.cost; Line()
        Choice(stringResource(t.title), Modifier.testTag(t.id), can, if (can) Sfx.BUILD else null, { Image(painterResource(t.image), null, Modifier.size(60.dp), alpha = if (can) 1f else 0.45f) }, { Price(t.cost, can) }, { build(t) }) { Note(stringResource(t.does)) }
    }
}

@Composable
private fun BoxScope.WorkSheet(run: RunLook, b: BuildingInstance, upgrade: () -> Unit, demolish: () -> Unit, close: () -> Unit) = Foot(onBack = close) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(stringResource(b.type.title), color = Night.Bone, style = MaterialTheme.typography.titleLarge)
        if (b.type.maxLevel > 1) Pips(b.level, b.type.maxLevel, size = 10.dp, label = stringResource(R.string.level_of, b.level, b.type.maxLevel))
    }
    Note(stringResource(b.type.does), Modifier.padding(top = 4.dp))
    Text(strength(b.type, b.level), Modifier.padding(top = 10.dp), color = Night.Bone, style = MaterialTheme.typography.bodyLarge)
    if (b.level < b.type.maxLevel) {
        Text(stringResource(R.string.after_upgrade, strength(b.type, b.level + 1)), color = Night.Moon, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(14.dp)); SolidButton(stringResource(R.string.upgrade), Modifier.testTag("upgrade"), stringResource(R.string.shards_amount, b.getUpgradeCost()), run.shards >= b.getUpgradeCost(), Sfx.BUILD, upgrade)
    } else Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { PlainButton(stringResource(R.string.demolish, b.type.cost / 2), Modifier.testTag("demolish"), Night.Mute, onClick = demolish); PlainButton(stringResource(R.string.close), onClick = close) }
}

/** What it is worth at a level, in numbers; the same ones the night counts with. */
@Composable
private fun strength(t: BuildingType, level: Int): String = when (t) {
    BuildingType.WATCHTOWER -> stringResource(R.string.strength_tower, 8 + 8 * level, "%.2f".format(1.15f - 0.15f * level))
    BuildingType.EMBER_BRAZIER -> stringResource(R.string.strength_brazier, 30 + 12 * level, "%.1f".format(2.9f + 0.3f * level))
    BuildingType.MOONWELL -> stringResource(R.string.strength_well, 20 * level)
    BuildingType.THORN_WALL -> stringResource(R.string.strength_thorn, if (level == 1) t.baseHp else t.baseHp + (level - 1) * 25)
    BuildingType.GRAVE_SNARE -> stringResource(R.string.strength_snare)
    BuildingType.BELL_SHRINE -> stringResource(R.string.strength_bell)
    BuildingType.BASTION_CORE -> ""
}

@Composable
private fun BoxScope.CoreSheet(run: RunLook, repair: () -> Unit, close: () -> Unit) = Foot(onBack = close) {
    Text(stringResource(R.string.work_core), color = Night.Bone, style = MaterialTheme.typography.titleLarge)
    Text(stringResource(R.string.core_health, run.core, run.coreMax), Modifier.padding(top = 4.dp, bottom = 14.dp), color = Night.Bone, style = MaterialTheme.typography.bodyLarge)
    SolidButton(stringResource(R.string.repair, minOf(Run.REPAIR, run.coreMax - run.core)), Modifier.testTag("repair"), stringResource(R.string.shards_amount, Run.REPAIR_COST), run.core < run.coreMax && run.shards >= Run.REPAIR_COST, Sfx.BUILD, repair)
    PlainButton(stringResource(R.string.close), Modifier.fillMaxWidth(), onClick = close)
}
