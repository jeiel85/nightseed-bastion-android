package com.jeiel85.nightseedbastion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.game.Ending
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.game.Run
import com.jeiel85.nightseedbastion.ui.Sfx
import com.jeiel85.nightseedbastion.ui.components.Choice
import com.jeiel85.nightseedbastion.ui.components.Foot
import com.jeiel85.nightseedbastion.ui.components.Line
import com.jeiel85.nightseedbastion.ui.components.Note
import com.jeiel85.nightseedbastion.ui.components.PlainButton
import com.jeiel85.nightseedbastion.ui.components.SolidButton
import com.jeiel85.nightseedbastion.ui.rewardWords
import com.jeiel85.nightseedbastion.ui.theme.Night

/** One of three, and the day after begins. */
@Composable
fun BoxScope.DawnScreen(vm: GameViewModel) {
    val run = vm.look ?: return
    Foot(most = 0.8f) {
        Text(stringResource(R.string.dawn_after, run.night), color = Night.Bone, style = MaterialTheme.typography.titleLarge)
        Note(stringResource(R.string.dawn_income, run.income), Modifier.padding(top = 4.dp, bottom = 8.dp), Night.Moon)
        for (r in run.dawnOffer) {
            val (name, does) = rewardWords(r); Line()
            Choice(stringResource(name), Modifier.testTag(r), sound = Sfx.CHOOSE, onClick = { vm.takeDawn(r) }) { Note(stringResource(does)) }
        }
        Line(Modifier.padding(bottom = 6.dp))
        if (run.canRerollDawn) Extra(stringResource(R.string.extra_reroll_dawn), "reroll") { vm.rerollDawn() }
    }
}

/** How the run ended, in the few numbers one compares. */
@Composable
fun BoxScope.EndScreen(vm: GameViewModel) {
    val e = vm.ending ?: return
    Foot(onBack = vm::toTitle, most = 0.86f) {
        Text(stringResource(if (e.won) R.string.won_title else R.string.lost_title), color = Night.Bone, style = MaterialTheme.typography.displaySmall)
        if (!e.won) Note(stringResource(R.string.nth_night, e.night), Modifier.padding(top = 4.dp))
        else if (vm.account.totalRunsCleared <= Run.MAX_TIER) Note(stringResource(R.string.tier_open, vm.highestTier), Modifier.padding(top = 4.dp), Night.Moon)
        Spacer(Modifier.height(14.dp)); Numbers(e); Spacer(Modifier.height(14.dp))
        if (vm.canRetryNight) Extra(stringResource(R.string.extra_retry_night), "retry") { vm.retryNight() }
        if (!e.doubled) Extra(stringResource(R.string.extra_double_ash, e.ash), "double") { vm.doubleAsh() }
        SolidButton(stringResource(if (e.won) R.string.to_title else R.string.start_again), Modifier.testTag("again")) { if (e.won) vm.toTitle() else vm.newRun(e.tier) }
        if (!e.won) PlainButton(stringResource(R.string.to_title), Modifier.fillMaxWidth().testTag("title"), Night.Mute, onClick = vm::toTitle)
    }
}

@Composable
private fun Numbers(e: Ending) {
    val rows = listOf(R.string.end_ash to "+${if (e.doubled) e.ash * 2 else e.ash}", R.string.end_rank to "+${e.exp}", R.string.end_slain to "${e.slain}", R.string.end_streak to "${e.bestCombo}", R.string.end_fall to "${e.bestFall}")
    for ((name, value) in rows) {
        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Note(stringResource(name), color = Night.Bone); Text(value, color = if (name == R.string.end_ash) Night.Ember else Night.Bone, style = MaterialTheme.typography.titleMedium)
        }
        Line()
    }
}
