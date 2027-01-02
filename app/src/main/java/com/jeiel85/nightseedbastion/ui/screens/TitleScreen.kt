package com.jeiel85.nightseedbastion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.jeiel85.nightseedbastion.BuildConfig
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.game.Temper
import com.jeiel85.nightseedbastion.ui.LocalAudio
import com.jeiel85.nightseedbastion.ui.Sfx
import com.jeiel85.nightseedbastion.ui.components.Ask
import com.jeiel85.nightseedbastion.ui.components.low
import com.jeiel85.nightseedbastion.ui.components.side
import com.jeiel85.nightseedbastion.ui.components.Choice
import com.jeiel85.nightseedbastion.ui.components.Foot
import com.jeiel85.nightseedbastion.ui.components.Line
import com.jeiel85.nightseedbastion.ui.components.Note
import com.jeiel85.nightseedbastion.ui.components.PlainButton
import com.jeiel85.nightseedbastion.ui.components.SolidButton
import com.jeiel85.nightseedbastion.ui.components.press
import com.jeiel85.nightseedbastion.ui.temperWords
import com.jeiel85.nightseedbastion.ui.theme.Night

enum class TitlePage { MAIN, NEW, FORGE, SETTINGS }

@Composable
fun BoxScope.TitleScreen(vm: GameViewModel, page: TitlePage, go: (TitlePage) -> Unit, toArchive: () -> Unit) {
    when (page) {
        TitlePage.MAIN -> Foot(if (low) Modifier.width(side + 56.dp) else Modifier, most = 0.9f) {
            Text(stringResource(R.string.brand_first) + "\n" + stringResource(R.string.brand_second), Modifier.semantics { contentDescription = "" }, color = Night.Bone, style = if (low) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayLarge)
            Spacer(Modifier.height(10.dp))
            Note(stringResource(R.string.title_status, vm.rank, vm.account.seedAsh))
            Spacer(Modifier.height(22.dp))
            val saved = vm.savedNight
            if (saved != null) SolidButton(stringResource(R.string.go_on), Modifier.testTag("continue"), stringResource(R.string.nth_night, saved), vm.loaded) { vm.continueRun() }
            else SolidButton(stringResource(R.string.start), Modifier.testTag("start"), enabled = vm.loaded) { if (vm.highestTier > 0) go(TitlePage.NEW) else vm.newRun() }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween) {
                if (saved != null) PlainButton(stringResource(R.string.new_run), Modifier.testTag("new")) { go(TitlePage.NEW) }
                PlainButton(stringResource(R.string.forge), Modifier.testTag("forge")) { go(TitlePage.FORGE) }
                PlainButton(stringResource(R.string.archive), Modifier.testTag("archive"), onClick = toArchive)
                PlainButton(stringResource(R.string.settings), Modifier.testTag("settings")) { go(TitlePage.SETTINGS) }
            }
        }
        TitlePage.NEW -> NewRun(vm) { go(TitlePage.MAIN) }
        TitlePage.FORGE -> Forge(vm) { go(TitlePage.MAIN) }
        TitlePage.SETTINGS -> Settings { go(TitlePage.MAIN) }
    }
}

@Composable
private fun BoxScope.NewRun(vm: GameViewModel, back: () -> Unit) {
    val saved = vm.savedNight; val most = vm.highestTier; var tier by rememberSaveable { mutableIntStateOf(most) }
    if (most == 0) { Ask(stringResource(R.string.new_run_title), stringResource(R.string.new_run_loses, saved ?: 1), stringResource(R.string.new_run_yes), stringResource(R.string.close), { vm.newRun() }, back); return }
    Foot(onBack = back) {
        Text(stringResource(R.string.new_run), color = Night.Bone, style = MaterialTheme.typography.titleLarge)
        if (saved != null) Note(stringResource(R.string.new_run_loses, saved), Modifier.padding(top = 4.dp), Night.Garnet)
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            val less = stringResource(R.string.less); val more = stringResource(R.string.more)
            PlainButton("–", Modifier.padding(end = 12.dp).semantics { contentDescription = less }, enabled = tier > 0) { tier-- }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.moon_tier, tier), color = Night.Bone, style = MaterialTheme.typography.displaySmall)
                Note(if (tier == 0) stringResource(R.string.moon_tier_none) else stringResource(R.string.moon_tier_does, tier * 16, tier * 25))
            }
            PlainButton("+", Modifier.padding(start = 12.dp).semantics { contentDescription = more }, enabled = tier < most) { tier++ }
        }
        Spacer(Modifier.height(18.dp))
        SolidButton(stringResource(R.string.start), Modifier.testTag("start")) { vm.newRun(tier) }
        PlainButton(stringResource(R.string.close), Modifier.fillMaxWidth(), onClick = back)
    }
}

@Composable
private fun BoxScope.Forge(vm: GameViewModel, back: () -> Unit) = Foot(onBack = back) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
        Text(stringResource(R.string.forge), color = Night.Bone, style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.ash_amount, vm.account.seedAsh), color = Night.Ember, style = MaterialTheme.typography.labelLarge)
    }
    Note(stringResource(R.string.forge_note), Modifier.padding(top = 4.dp, bottom = 8.dp))
    for (t in Temper.entries) {
        val (name, does) = temperWords(t); val owned = vm.has(t); val can = !owned && vm.account.seedAsh >= t.cost
        Line()
        Choice(stringResource(name), Modifier.testTag(t.id), can || owned, if (can) Sfx.BUILD else null, end = {
            Text(if (owned) stringResource(R.string.owned) else stringResource(R.string.ash_amount, t.cost), color = if (owned) Night.Moon else if (can) Night.Ember else Night.Mute.copy(alpha = 0.7f), style = MaterialTheme.typography.labelLarge)
        }, onClick = { vm.buy(t) }) { Note(stringResource(does)) }
    }
    Line()
    PlainButton(stringResource(R.string.close), Modifier.fillMaxWidth().padding(top = 6.dp), onClick = back)
}

@Composable
private fun Toggle(text: String, on: Boolean, tag: String, change: (Boolean) -> Unit) {
    val state = stringResource(if (on) R.string.on else R.string.off)
    Row(Modifier.fillMaxWidth().testTag(tag).semantics { stateDescription = state }.press(Role.Switch) { change(!on) }.padding(vertical = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(text, color = Night.Bone, style = MaterialTheme.typography.bodyLarge)
        Text(state, color = if (on) Night.Moon else Night.Mute, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun BoxScope.Settings(back: () -> Unit) {
    var page by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    if (page.isNotEmpty()) {
        Foot(onBack = { page = "" }) {
            if (page == "how") {
                Text(stringResource(R.string.how), color = Night.Bone, style = MaterialTheme.typography.titleLarge)
                for (line in listOf(R.string.how_day, R.string.how_dusk, R.string.how_night, R.string.how_light, R.string.how_moon, R.string.how_dawn)) Text(stringResource(line), Modifier.padding(top = 12.dp), color = Night.Bone, style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(stringResource(R.string.credits), color = Night.Bone, style = MaterialTheme.typography.titleLarge)
                Note(stringResource(R.string.credits_body), Modifier.padding(vertical = 10.dp), Night.Bone)
                for (f in listOf("song-myung.txt", "pretendard.txt")) Note(context.assets.open("licenses/$f").bufferedReader().use { it.readText() }, Modifier.padding(top = 14.dp))
            }
            PlainButton(stringResource(R.string.close), Modifier.fillMaxWidth().padding(top = 10.dp)) { page = "" }
        }
        return
    }
    Foot(onBack = back, most = 0.84f) {
        Text(stringResource(R.string.settings), color = Night.Bone, style = MaterialTheme.typography.titleLarge)
        val audio = LocalAudio.current
        if (audio != null) {
            Toggle(stringResource(R.string.setting_sound), audio.soundOn, "sound") { audio.soundOn = it }; Line()
            Toggle(stringResource(R.string.setting_music), audio.musicOn, "music") { audio.musicOn = it }; Line()
            Toggle(stringResource(R.string.setting_haptics), audio.hapticsOn, "haptics") { audio.hapticsOn = it }; Line()
            Toggle(stringResource(R.string.setting_shake), audio.shakeOn, "shake") { audio.shakeOn = it }; Line()
        }
        StoreRows(); Line()
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
            PlainButton(stringResource(R.string.how), Modifier.testTag("how")) { page = "how" }
            PlainButton(stringResource(R.string.credits), Modifier.testTag("credits")) { page = "credits" }
            Spacer(Modifier.weight(1f)); Note(stringResource(R.string.version, BuildConfig.VERSION_NAME))
        }
        PlainButton(stringResource(R.string.close), Modifier.fillMaxWidth(), onClick = back)
    }
}
