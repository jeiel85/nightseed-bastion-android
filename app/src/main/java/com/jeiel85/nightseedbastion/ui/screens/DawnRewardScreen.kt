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
import com.jeiel85.nightseedbastion.ui.rewardArt

@Composable
fun DawnRewardScreen(viewModel: GameViewModel, modifier: Modifier = Modifier) {
    val night by viewModel.currentNight.collectAsState()
    val options by viewModel.dawnRewardOptions.collectAsState()
    val shards by viewModel.moonshards.collectAsState()
    val canReroll by viewModel.canRerollDawn.collectAsState()

    // A Dawn reward must be chosen to advance; swallow back so it neither skips
    // the choice nor falls through to exit the app.
    BackHandler {}

    ArtBackdrop(R.drawable.nb_field_day, top = 0.6f, bottom = 0.85f) {
        Column(
            modifier.align(Alignment.Center).fillMaxSize().systemBarsPadding().padding(16.dp).widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.dawn_survived_desc, night), color = Night.Moon, style = MaterialTheme.typography.titleLarge)
                    NightTrack(night + 1, 7, Modifier.padding(top = 4.dp))
                }
                StatChip(R.drawable.nb_icon_shard, "$shards", stringResource(R.string.moonshards), color = Night.Moon)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                SectionTitle(stringResource(R.string.choose_dawn_reward))
                options.forEachIndexed { i, option ->
                    Row(
                        Modifier.fillMaxWidth().nightPanel()
                            .clickable(role = Role.Button) { viewModel.selectDawnReward(option) }
                            .testTag("dawn_reward_item_$i").padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Art(rewardArt(option.id), 92.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(option.title, color = Night.Moon, style = MaterialTheme.typography.titleLarge)
                            Text(option.description, color = Night.Text, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                if (canReroll) ExtraButton(stringResource(R.string.extra_reroll_dawn), "extra_reroll", viewModel::rerollDawnRewards)
            }
        }
    }
}
