package com.jeiel85.nightseedbastion.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jeiel85.nightseedbastion.data.AccountStateEntity
import com.jeiel85.nightseedbastion.ui.LocalAudio

private enum class MenuPage { HOME, FORGE, CODEX }

@Composable
fun MainMenuScreen(viewModel: GameViewModel, modifier: Modifier = Modifier) {
    val account by viewModel.accountState.collectAsState()
    val hasSavedRun by viewModel.hasSavedRun.collectAsState()
    val savedNight by viewModel.currentNight.collectAsState()
    var page by remember { mutableStateOf(MenuPage.HOME) }
    var showHowToPlay by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    // The next moon opens with every cleared run; the newest one is preselected.
    var tier by remember(account.totalRunsCleared) { mutableStateOf(viewModel.highestTier) }
    var confirmNewRun by remember { mutableStateOf(false) }

    // Back closes an open page first; on the title it falls through and leaves the app.
    BackHandler(enabled = page != MenuPage.HOME) { page = MenuPage.HOME }

    if (showHowToPlay) {
        NightDialog(stringResource(R.string.how_to_play), { showHowToPlay = false }) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.how_to_play_body), color = Night.Text, style = MaterialTheme.typography.bodyLarge)
            }
            NightButton(stringResource(R.string.close), { showHowToPlay = false }, Modifier.fillMaxWidth(), ButtonTone.QUIET)
        }
    }
    if (showSettings) SettingsDialog { showSettings = false }
    // Starting over erases the stored run, so ask first when there is one.
    if (confirmNewRun) {
        ConfirmDialog(
            title = stringResource(R.string.new_run_confirm_title),
            body = stringResource(R.string.new_run_confirm_desc, savedNight),
            confirm = stringResource(R.string.new_run_confirm_yes),
            cancel = stringResource(R.string.cancel),
            onConfirm = { confirmNewRun = false; viewModel.startNewRun(tier) },
            onDismiss = { confirmNewRun = false },
            confirmModifier = Modifier.testTag("new_run_confirm_button"),
        )
    }

    Box(modifier) {
        when (page) {
            MenuPage.HOME -> TitlePage(
                account = account,
                savedNight = savedNight.takeIf { hasSavedRun },
                onContinue = { viewModel.continueRun() },
                onStart = { if (hasSavedRun) confirmNewRun = true else viewModel.startNewRun(tier) },
                tier = tier,
                highestTier = viewModel.highestTier,
                onTier = { tier = it },
                onForge = { page = MenuPage.FORGE },
                onCodex = { page = MenuPage.CODEX },
                onHowTo = { showHowToPlay = true },
                onSettings = { showSettings = true },
            )
            MenuPage.FORGE -> ForgePage(viewModel, account.seedAsh) { page = MenuPage.HOME }
            MenuPage.CODEX -> CodexPage(account) { page = MenuPage.HOME }
        }
    }
}

@Composable
private fun TitlePage(
    account: AccountStateEntity,
    savedNight: Int?,
    onContinue: () -> Unit,
    onStart: () -> Unit,
    tier: Int,
    highestTier: Int,
    onTier: (Int) -> Unit,
    onForge: () -> Unit,
    onCodex: () -> Unit,
    onHowTo: () -> Unit,
    onSettings: () -> Unit,
) {
    val context = LocalContext.current
    val version = remember(context) { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val logo = @Composable { m: Modifier ->
        Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
            LogoLine(stringResource(R.string.brand_nightseed), 46, listOf(Color(0xFFFFF4CF), Color(0xFFE0A84E)))
            LogoLine(stringResource(R.string.brand_bastion), 32, listOf(Color.White, Color(0xFF9FB6D8)))
        }
    }
    val menu = @Composable { m: Modifier ->
        Column(m.widthIn(max = 460.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (savedNight != null) {
                NightButton(stringResource(R.string.continue_run, savedNight), onContinue, Modifier.fillMaxWidth().testTag("continue_run_button"))
            }
            NightButton(
                stringResource(R.string.start_defense_run), onStart, Modifier.fillMaxWidth().testTag("start_run_button"),
                tone = if (savedNight != null) ButtonTone.QUIET else ButtonTone.PRIMARY,
            )
            if (highestTier > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    NightButton("−", { onTier(tier - 1) }, Modifier.width(56.dp), ButtonTone.QUIET, enabled = tier > 0)
                    Column(Modifier.weight(1f).nightPanel(edge = Night.Violet).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.moon_tier, tier), color = Night.Moon, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.moon_tier_effect, tier * 20, tier * 25), color = Night.Text, style = MaterialTheme.typography.labelMedium)
                    }
                    NightButton("+", { onTier(tier + 1) }, Modifier.width(56.dp).testTag("tier_up"), ButtonTone.QUIET, enabled = tier < highestTier)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MenuTile(R.drawable.nb_icon_ash, stringResource(R.string.seed_ash_forge), onForge, Modifier.weight(1f).testTag("forge_btn"))
                MenuTile(R.drawable.nb_icon_codex, stringResource(R.string.codex_archive), onCodex, Modifier.weight(1f).testTag("codex_btn"))
                MenuTile(R.drawable.nb_bargain_lantern_oath, stringResource(R.string.how_to_play), onHowTo, Modifier.weight(1f).testTag("how_to_play_btn"))
                MenuTile(R.drawable.nb_building_bell_shrine, stringResource(R.string.settings), onSettings, Modifier.weight(1f).testTag("settings_btn"))
            }
            Text(
                stringResource(R.string.title_status, 1 + account.accountExp / 100, account.seedAsh) + "  ·  " + stringResource(R.string.version_credit, version),
                color = Night.Mute, style = MaterialTheme.typography.labelMedium,
            )
        }
    }

    ArtBackdrop(R.drawable.nb_title, top = 0.25f, bottom = 0.85f, alignment = if (isLandscape) Alignment.Center else Alignment.TopCenter) {
        if (isLandscape) {
            Row(Modifier.fillMaxSize().systemBarsPadding().padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                logo(Modifier.weight(1f))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { menu(Modifier) }
            }
        } else {
            logo(Modifier.align(Alignment.TopCenter).systemBarsPadding().padding(top = 44.dp))
            menu(Modifier.align(Alignment.BottomCenter).systemBarsPadding().padding(20.dp))
        }
    }
}

@Composable
private fun LogoLine(text: String, size: Int, colors: List<Color>) {
    Text(
        text,
        style = TextStyle(
            brush = Brush.verticalGradient(colors),
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Black, fontSize = size.sp, letterSpacing = 3.sp,
            shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 6f), 18f),
        ),
        maxLines = 1,
    )
}

@Composable
private fun MenuTile(@DrawableRes art: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.nightPanel(alpha = 0.86f).clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Art(art, 48.dp)
        Text(label, color = Night.Text, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun SettingsDialog(onDismiss: () -> Unit) {
    val audio = LocalAudio.current
    NightDialog(stringResource(R.string.settings), onDismiss) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SettingRow(stringResource(R.string.setting_sound), audio?.soundOn ?: true) { audio?.soundOn = it }
            SettingRow(stringResource(R.string.setting_music), audio?.musicOn ?: true) { audio?.musicOn = it }
            SettingRow(stringResource(R.string.setting_haptics), audio?.hapticsOn ?: true) { audio?.hapticsOn = it }
            StoreRows()
        }
        NightButton(stringResource(R.string.close), onDismiss, Modifier.fillMaxWidth(), ButtonTone.QUIET)
    }
}

@Composable
private fun SettingRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), color = Night.Text, style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(if (on) R.string.on else R.string.off),
            Modifier.nightPanel(edge = if (on) Night.Moon else Night.Edge).padding(horizontal = 18.dp, vertical = 8.dp),
            color = if (on) Night.Moon else Night.Mute, style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun ForgePage(viewModel: GameViewModel, seedAsh: Int, onBack: () -> Unit) {
    ArtBackdrop(R.drawable.nb_defeat, top = 0.7f, bottom = 0.92f) {
        Column(
            Modifier.align(Alignment.Center).fillMaxSize().systemBarsPadding().padding(16.dp).widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.seed_ash_forge), Modifier.weight(1f), color = Night.Moon, style = MaterialTheme.typography.titleLarge)
                StatChip(R.drawable.nb_icon_ash, "$seedAsh", stringResource(R.string.seed_ash_label), color = Night.Violet)
            }
            Text(stringResource(R.string.forge_intro), color = Night.Text, style = MaterialTheme.typography.bodyMedium)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ForgeItem(viewModel, seedAsh, "core_mhp", 15, R.drawable.nb_reward_core_reinforce, R.string.upgrade_reinforced_stem, R.string.upgrade_reinforced_stem_desc)
                ForgeItem(viewModel, seedAsh, "starting_shards", 20, R.drawable.nb_reward_shards_payout, R.string.upgrade_deep_roots, R.string.upgrade_deep_roots_desc)
                ForgeItem(viewModel, seedAsh, "hero_atk", 30, R.drawable.nb_reward_hero_training, R.string.upgrade_warden_edge, R.string.upgrade_warden_edge_desc)
            }
            NightButton(stringResource(R.string.back), onBack, Modifier.fillMaxWidth(), ButtonTone.QUIET)
        }
    }
}

@Composable
private fun ForgeItem(viewModel: GameViewModel, seedAsh: Int, id: String, cost: Int, @DrawableRes art: Int, title: Int, description: Int) {
    // Read on every account change: seedAsh moves with each purchase, which recomposes this row.
    val owned = viewModel.hasUpgrade(id)
    Row(
        Modifier.fillMaxWidth().nightPanel(edge = if (owned) Night.Moon else Night.Edge).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Art(art, 72.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(title), color = Night.Moon, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(description), color = Night.Text, style = MaterialTheme.typography.bodyMedium)
            if (owned) {
                Text(stringResource(R.string.active), color = Night.Leaf, style = MaterialTheme.typography.labelLarge)
            } else {
                NightButton(stringResource(R.string.seed_ash_amount, cost), { viewModel.buyMetaUpgrade(id, cost) }, enabled = seedAsh >= cost, art = R.drawable.nb_icon_ash)
            }
        }
    }
}

private class CodexEntry(@DrawableRes val art: Int, val name: Int, val kind: Int, val unlockLevel: Int, val details: Int)

private val CODEX = listOf(
    CodexEntry(R.drawable.nb_icon_core, R.string.building_bastion_core, R.string.defense_structure, 1, R.string.codex_bastion_core_desc),
    CodexEntry(R.drawable.nb_enemy_huskling, R.string.enemy_huskling, R.string.hostile_fiend, 1, R.string.codex_huskling_desc),
    CodexEntry(R.drawable.nb_building_moonwell, R.string.building_moonwell, R.string.defense_structure, 1, R.string.codex_moonwell_desc),
    CodexEntry(R.drawable.nb_building_watchtower, R.string.building_watchtower, R.string.defense_structure, 1, R.string.codex_watchtower_desc),
    CodexEntry(R.drawable.nb_building_thorn_wall, R.string.building_thorn_wall, R.string.defense_structure, 2, R.string.codex_thorn_wall_desc),
    CodexEntry(R.drawable.nb_enemy_bone_runner, R.string.enemy_bone_runner, R.string.hostile_fiend, 2, R.string.codex_bone_runner_desc),
    CodexEntry(R.drawable.nb_building_ember_brazier, R.string.building_ember_brazier, R.string.defense_structure, 3, R.string.codex_ember_brazier_desc),
    CodexEntry(R.drawable.nb_enemy_lantern_eater, R.string.enemy_lantern_eater, R.string.hostile_fiend, 3, R.string.codex_lantern_eater_desc),
    CodexEntry(R.drawable.nb_building_grave_snare, R.string.building_grave_snare, R.string.defense_structure, 4, R.string.codex_grave_snare_desc),
    CodexEntry(R.drawable.nb_enemy_grave_brute, R.string.enemy_grave_brute, R.string.hostile_fiend, 4, R.string.codex_grave_brute_desc),
    CodexEntry(R.drawable.nb_building_bell_shrine, R.string.building_bell_shrine, R.string.defense_structure, 5, R.string.codex_bell_shrine_desc),
    CodexEntry(R.drawable.nb_enemy_hex_archer, R.string.enemy_hex_archer, R.string.hostile_fiend, 5, R.string.codex_hex_archer_desc),
    CodexEntry(R.drawable.nb_enemy_nightseed_herald, R.string.enemy_nightseed_herald, R.string.hostile_fiend, 6, R.string.codex_nightseed_herald_desc),
)

@Composable
private fun CodexPage(account: AccountStateEntity, onBack: () -> Unit) {
    val level = 1 + account.accountExp / 100
    ArtBackdrop(R.drawable.nb_field_dusk, top = 0.8f, bottom = 0.9f) {
        Column(
            Modifier.align(Alignment.Center).fillMaxSize().systemBarsPadding().padding(16.dp).widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.codex_archive), color = Night.Moon, style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.codex_record, level, account.totalRunsCleared, account.totalLosses),
                color = Night.Text, style = MaterialTheme.typography.bodyMedium,
            )
            Bar((account.accountExp % 100) / 100f, Night.Moon, Modifier.fillMaxWidth())
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CODEX) { entry ->
                    val unlocked = level >= entry.unlockLevel
                    Row(
                        Modifier.fillMaxWidth().nightPanel(edge = if (unlocked) Night.Edge else Color(0xFF3A3E50)).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Art(entry.art, 84.dp, silhouette = !unlocked)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(stringResource(entry.kind), color = Night.Mute, style = MaterialTheme.typography.labelMedium)
                            Text(
                                stringResource(if (unlocked) entry.name else R.string.codex_locked_entry),
                                color = if (unlocked) Night.Moon else Night.Mute, style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                if (unlocked) stringResource(entry.details) else stringResource(R.string.codex_unlocks_at, entry.unlockLevel),
                                color = Night.Text, style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            NightButton(stringResource(R.string.back), onBack, Modifier.fillMaxWidth(), ButtonTone.QUIET)
        }
    }
}
