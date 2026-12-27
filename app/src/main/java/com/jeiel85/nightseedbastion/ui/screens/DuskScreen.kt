package com.jeiel85.nightseedbastion.ui.screens

import androidx.activity.compose.BackHandler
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
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.DuskBargain
import com.jeiel85.nightseedbastion.data.EnemyInstance
import com.jeiel85.nightseedbastion.data.EnemyType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.ui.art
import com.jeiel85.nightseedbastion.ui.bargainArt
import com.jeiel85.nightseedbastion.ui.localizedName

@Composable
fun DuskScreen(viewModel: GameViewModel, modifier: Modifier = Modifier) {
    val night by viewModel.currentNight.collectAsState()
    val placed by viewModel.placedBuildings.collectAsState()
    val options by viewModel.duskBargainOptions.collectAsState()
    val spent by viewModel.spentBargainThisDusk.collectAsState()
    val upcoming by viewModel.upcomingEnemies.collectAsState()
    val decoded = placed.values.any { it.type == BuildingType.BELL_SHRINE }

    // Back from the Dusk omen steps back to the Day build phase.
    BackHandler { viewModel.returnToDayBuild() }

    ArtBackdrop(R.drawable.nb_field_dusk, top = 0.55f, bottom = 0.92f) {
        Column(
            modifier.align(Alignment.TopCenter).fillMaxSize().systemBarsPadding().padding(16.dp).widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                Text(stringResource(R.string.dusk_title, night), color = Night.Moon, style = MaterialTheme.typography.titleLarge)
                NightTrack(night, 7, Modifier.padding(top = 4.dp))
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OmenPanel(upcoming, decoded)
                SectionTitle(stringResource(R.string.contract_bargain))
                if (spent) {
                    Text(
                        stringResource(R.string.bargain_spent), color = Night.Text, style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth().nightPanel().padding(14.dp),
                    )
                } else {
                    options.forEach { BargainCard(it) { viewModel.acceptBargain(it) } }
                }
            }
            NightButton(
                stringResource(R.string.engage_night_fight), { viewModel.launchNightBattle() },
                Modifier.fillMaxWidth().testTag("begin_night_button"), ButtonTone.DANGER,
            )
        }
    }
}

/** What is coming tonight: exact per road with a Bell Shrine, otherwise only shapes and a head count. */
@Composable
private fun OmenPanel(upcoming: List<EnemyInstance>, decoded: Boolean) {
    Column(Modifier.fillMaxWidth().nightPanel(edge = Night.Blood).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.lane_threat_preview))
        if (decoded) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PlayLane.entries.forEach { lane ->
                    val here = upcoming.filter { it.lane == lane }.groupingBy { it.type }.eachCount()
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(lane.localizedName(), color = Night.Mute, style = MaterialTheme.typography.labelMedium)
                        if (here.isEmpty()) Text(stringResource(R.string.quiet_no_signatures), color = Night.Leaf, style = MaterialTheme.typography.labelMedium)
                        EnemyType.entries.filter { it in here }.forEach { type ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Art(type.art, 46.dp, description = type.localizedName())
                                Text("×${here[type]}", color = Night.Text, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Art(EnemyType.HUSKLING.art, 54.dp, silhouette = true)
                Art(EnemyType.BONE_RUNNER.art, 54.dp, silhouette = true)
                Text(
                    stringResource(R.string.dusk_vague_forecast, upcoming.size), Modifier.weight(1f).padding(start = 6.dp),
                    color = Night.Text, style = MaterialTheme.typography.bodyLarge,
                )
            }
            Text(stringResource(R.string.bell_shrine_hint), color = Night.Mute, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun BargainCard(bargain: DuskBargain, onAccept: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().nightPanel(edge = Night.Violet).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Art(bargainArt(bargain.id), 84.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(bargain.title, color = Night.Moon, style = MaterialTheme.typography.titleMedium)
            Text("+ " + bargain.benefitText, color = Night.Leaf, style = MaterialTheme.typography.bodyLarge)
            Text("− " + bargain.costText, color = Night.Blood, style = MaterialTheme.typography.bodyLarge)
            Text(bargain.description, color = Night.Mute, style = MaterialTheme.typography.bodyMedium)
            NightButton(stringResource(R.string.accept_covenant), onAccept, Modifier.fillMaxWidth(), ButtonTone.QUIET)
        }
    }
}
