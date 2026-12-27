package com.jeiel85.nightseedbastion.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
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
import androidx.compose.runtime.LaunchedEffect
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
import com.jeiel85.nightseedbastion.ui.LocalAudio
import com.jeiel85.nightseedbastion.ui.Sfx
import com.jeiel85.nightseedbastion.ui.art
import com.jeiel85.nightseedbastion.ui.components.*
import com.jeiel85.nightseedbastion.ui.theme.Night

@Composable
fun VictoryScreen(viewModel: GameViewModel, modifier: Modifier = Modifier) =
    ResultPage(viewModel, R.drawable.nb_victory, R.string.victory_decreed, Night.Moon, "victory_exit_button", modifier)

@Composable
fun LossScreen(viewModel: GameViewModel, modifier: Modifier = Modifier) =
    ResultPage(viewModel, R.drawable.nb_defeat, R.string.bastion_fallen, Night.Blood, "loss_exit_button", modifier)

@Composable
private fun ResultPage(viewModel: GameViewModel, @DrawableRes art: Int, @StringRes title: Int, color: Color, exitTag: String, modifier: Modifier) {
    val summary by viewModel.runStatsSummary.collectAsState()

    val bestCombo by viewModel.bestCombo.collectAsState()
    val held by viewModel.heldBlessings.collectAsState()
    val canRetry by viewModel.canRetryNight.collectAsState()
    val ash by viewModel.ashToDouble.collectAsState()
    val audio = LocalAudio.current
    LaunchedEffect(Unit) { audio?.play(if (title == R.string.victory_decreed) Sfx.VICTORY else Sfx.DEFEAT, 1f, 1f) }

    // The run is already resolved here; back returns to the main menu.
    BackHandler { viewModel.exitToMainMenu() }

    ArtBackdrop(art, top = 0.1f, bottom = 0.95f, alignment = Alignment.TopCenter) {
        Column(
            modifier.align(Alignment.BottomCenter).systemBarsPadding().padding(20.dp).widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(title), color = color, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
            Text(
                summary, color = Night.Text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().nightPanel(edge = color).padding(16.dp),
            )
            Text(stringResource(R.string.best_combo, bestCombo), color = Night.Moonlight, style = MaterialTheme.typography.titleLarge)
            if (held.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { held.take(9).forEach { (b, _) -> Art(b.art, 36.dp) } }
            }
            if (canRetry) ExtraButton(stringResource(R.string.extra_retry_night), "extra_retry", viewModel::retryNight)
            if (ash > 0) ExtraButton(stringResource(R.string.extra_double_ash, ash), "extra_ash", viewModel::doubleSeedAsh)
            NightButton(stringResource(R.string.back_to_menu), { viewModel.exitToMainMenu() }, Modifier.fillMaxWidth().testTag(exitTag))
        }
    }
}
