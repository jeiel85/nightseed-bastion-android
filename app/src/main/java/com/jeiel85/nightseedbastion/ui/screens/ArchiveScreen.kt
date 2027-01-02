package com.jeiel85.nightseedbastion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.siege.Kind
import com.jeiel85.nightseedbastion.ui.components.Foot
import com.jeiel85.nightseedbastion.ui.components.Head
import com.jeiel85.nightseedbastion.ui.components.Note
import com.jeiel85.nightseedbastion.ui.components.PlainButton
import com.jeiel85.nightseedbastion.ui.story
import com.jeiel85.nightseedbastion.ui.theme.Night
import com.jeiel85.nightseedbastion.ui.title
import com.jeiel85.nightseedbastion.view.World

/** One page of the archive, and the rank it opens at. The ranks are those of 1.x, so nothing that was open closes. */
class Page(val kind: Kind?, val work: BuildingType?, val rank: Int)
val ARCHIVE = listOf(
    Page(null, BuildingType.BASTION_CORE, 1), Page(Kind.HUSK, null, 1), Page(null, BuildingType.MOONWELL, 1), Page(null, BuildingType.WATCHTOWER, 1), Page(null, BuildingType.THORN_WALL, 2), Page(Kind.RUNNER, null, 2), Page(null, BuildingType.EMBER_BRAZIER, 3),
    Page(Kind.EATER, null, 3), Page(null, BuildingType.GRAVE_SNARE, 4), Page(Kind.BRUTE, null, 4), Page(null, BuildingType.BELL_SHRINE, 5), Page(Kind.ARCHER, null, 5), Page(Kind.HERALD, null, 6),
)

/** The archive shows each thing itself, hanging on the wall. */
@Composable
fun BoxScope.ArchiveScreen(vm: GameViewModel, world: World, back: () -> Unit) {
    var at by rememberSaveable { mutableIntStateOf(1) }
    val p = ARCHIVE[at]; val known = vm.rank >= p.rank
    LaunchedEffect(at, known) { world.exhibit(p.kind, p.work, known) }
    DisposableEffect(Unit) { onDispose { world.exhibit(null, null, true) } }
    Head { Note(stringResource(R.string.archive_record, vm.rank, vm.account.totalRunsCleared, vm.account.totalLosses)) }
    Foot(Modifier.testTag("archive page"), onBack = back) {
        val name = p.kind?.title ?: p.work!!.title; val story = p.kind?.story ?: p.work!!.story
        Text(if (known) stringResource(name) else stringResource(R.string.unknown), color = Night.Bone, style = MaterialTheme.typography.displaySmall)
        Text(if (known) stringResource(story) else stringResource(R.string.opens_at_rank, p.rank), Modifier.padding(top = 6.dp).heightIn(min = 96.dp), color = Night.Bone.copy(alpha = 0.86f), style = MaterialTheme.typography.bodyLarge)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            PlainButton(stringResource(R.string.before), Modifier.testTag("before")) { at = (at + ARCHIVE.size - 1) % ARCHIVE.size }
            Note("${at + 1} / ${ARCHIVE.size}")
            PlainButton(stringResource(R.string.next), Modifier.testTag("next")) { at = (at + 1) % ARCHIVE.size }
        }
        PlainButton(stringResource(R.string.close), Modifier.fillMaxWidth(), onClick = back)
    }
}
