package com.jeiel85.nightseedbastion.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.ui.Sfx
import com.jeiel85.nightseedbastion.ui.components.Choice
import com.jeiel85.nightseedbastion.ui.components.Foot
import com.jeiel85.nightseedbastion.ui.components.Line
import com.jeiel85.nightseedbastion.ui.components.Note
import com.jeiel85.nightseedbastion.ui.components.PlainButton
import com.jeiel85.nightseedbastion.ui.components.SolidButton
import com.jeiel85.nightseedbastion.ui.heavy
import com.jeiel85.nightseedbastion.ui.image
import com.jeiel85.nightseedbastion.ui.pactWords
import com.jeiel85.nightseedbastion.ui.theme.Night
import com.jeiel85.nightseedbastion.ui.title

/** What comes tonight, and the one bargain that can still be struck before it does. */
@Composable
fun BoxScope.DuskScreen(vm: GameViewModel) {
    val run = vm.look ?: return
    val omen = remember(run.night, run.pacts) { vm.omen() }
    val bell = run.works.values.any { it.type == BuildingType.BELL_SHRINE }
    Foot(onBack = vm::backToDay, most = 0.82f) {
        Text(stringResource(R.string.dusk_before, run.night), color = Night.Bone, style = MaterialTheme.typography.titleLarge)
        Note(stringResource(R.string.foes_left, omen.size) + "  ·  " + stringResource(heavy(omen)), Modifier.padding(top = 4.dp, bottom = 12.dp), Night.Bone)
        // On the last night there are six kinds: they share the width, so that the Herald at the end is not pushed out.
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            for ((kind, all) in omen.groupBy { it.kind }.toSortedMap()) Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally) {
                val name = stringResource(kind.title)
                Image(painterResource(kind.image), name, Modifier.widthIn(max = 58.dp).fillMaxWidth().aspectRatio(1f))
                if (bell) Text("${all.size}", color = Night.Bone, style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false)
            }
        }
        if (bell) Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.spacedBy(20.dp)) { for (l in PlayLane.entries) Note(stringResource(R.string.lane_count, stringResource(l.title), omen.count { it.lane == l })) }
        else Note(stringResource(R.string.omen_hint), Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(14.dp))
        Note(stringResource(if (run.pactTaken) R.string.pact_taken else R.string.pact_choose), color = Night.Ember)
        for (id in run.duskOffer) {
            val (name, gives, takes) = pactWords(id); val mine = run.pactTaken && id in run.pacts
            if (run.pactTaken && !mine) continue
            Choice(stringResource(name), Modifier.testTag(id), !run.pactTaken, Sfx.CHOOSE, onClick = { vm.accept(id) }) { Note(stringResource(gives), color = Night.Moon); Note(stringResource(takes), color = Night.Garnet) }
            Line()
        }
        Spacer(Modifier.height(16.dp))
        SolidButton(stringResource(R.string.to_night), Modifier.testTag("night"), sound = Sfx.DUSK) { vm.toNight() }
        PlainButton(stringResource(R.string.back_to_day), Modifier.fillMaxWidth().testTag("day"), Night.Mute, onClick = vm::backToDay)
    }
}
