package com.jeiel85.nightseedbastion.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jeiel85.nightseedbastion.R
import com.jeiel85.nightseedbastion.data.BuildingInstance
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.game.Screen
import com.jeiel85.nightseedbastion.siege.Happening
import com.jeiel85.nightseedbastion.siege.Wall
import com.jeiel85.nightseedbastion.ui.screens.ArchiveScreen
import com.jeiel85.nightseedbastion.ui.screens.DawnScreen
import com.jeiel85.nightseedbastion.ui.screens.DayScreen
import com.jeiel85.nightseedbastion.ui.screens.DuskScreen
import com.jeiel85.nightseedbastion.ui.screens.EndScreen
import com.jeiel85.nightseedbastion.ui.screens.NightScreen
import com.jeiel85.nightseedbastion.ui.screens.TitlePage
import com.jeiel85.nightseedbastion.ui.screens.TitleScreen
import com.jeiel85.nightseedbastion.ui.theme.Night
import com.jeiel85.nightseedbastion.view.World
import com.jeiel85.nightseedbastion.world.Hour
import com.jeiel85.nightseedbastion.world.Standing
import com.jeiel85.nightseedbastion.world.View

private fun standing(works: Map<String, BuildingInstance>) = works.map { (key, b) -> Standing(key, b.type, Wall.laneX(b.lane), Wall.slotY(b.position), b.level) }

/** One wall, and over it whatever there is to say. Going from one screen to the next turns the hour, not the page. */
@Composable
fun GameRoot(vm: GameViewModel, world: World) {
    var page by rememberSaveable { mutableStateOf(TitlePage.MAIN) }; var archive by rememberSaveable { mutableStateOf(false) }
    var last by remember { mutableStateOf<Happening?>(null) }; var heard by remember { mutableIntStateOf(0) }
    val audio = LocalAudio.current; val view = LocalView.current; val screen = vm.screen; val look = vm.look

    DisposableEffect(world, audio) { world.tell = { h -> last = h; heard++; audio?.tell(h, view) }; onDispose { world.tell = {} } }
    SideEffect { world.calm = audio?.shakeOn == false }
    LaunchedEffect(look?.works, look?.core, look?.coreMax, vm.loaded) {
        if (!vm.loaded) return@LaunchedEffect
        world.build(standing(look?.works.orEmpty()), sudden = screen != Screen.DAY)
        world.core(look?.let { it.core / it.coreMax.toFloat() } ?: 1f)
    }
    LaunchedEffect(screen, vm.siege, vm.loaded, archive) {
        if (!vm.loaded) return@LaunchedEffect
        when (screen) {
            Screen.TITLE -> if (archive) { world.end(); world.look(View.EXHIBIT, Hour.NIGHT, 1f) } else { world.look(View.TITLE, Hour.NIGHT, 1.4f); world.core(1f); world.idle() }
            Screen.DAY -> { world.end(); world.look(View.FIELD, Hour.DAY, 1.8f) }
            Screen.DUSK -> world.look(View.FIELD, Hour.DUSK, 1.8f)
            Screen.NIGHT -> vm.siege?.let { world.look(View.FIELD, Hour.NIGHT, 1.6f); world.begin(it) }
            Screen.DAWN -> { world.end(); world.look(View.FIELD, Hour.DAWN, 2.4f) }
            Screen.WON -> { world.end(); world.look(View.TITLE, Hour.DAWN, 3f) }
            Screen.LOST -> { world.end(); world.core(0f); world.look(View.TITLE, Hour.NIGHT, 1f) }
        }
    }
    LaunchedEffect(screen) { if (screen != Screen.TITLE) { page = TitlePage.MAIN; archive = false }; if (screen == Screen.WON) audio?.play(Sfx.VICTORY) }
    val herald = world.glance?.herald != null
    LaunchedEffect(screen, herald) { audio?.music(if (screen != Screen.NIGHT) Music.WALL else if (herald) Music.HERALD else Music.NIGHT) }

    Box(Modifier.fillMaxSize().background(Night.Ink)) {
        world.Picture(Modifier.fillMaxSize())
        Crossfade(if (archive && screen == Screen.TITLE) null else screen, animationSpec = tween(420), label = "screen") { at ->
            Box(Modifier.fillMaxSize()) {
                when (at) {
                    null -> ArchiveScreen(vm, world) { archive = false }
                    Screen.TITLE -> TitleScreen(vm, page, { page = it }) { archive = true }
                    Screen.DAY -> DayScreen(vm, world)
                    Screen.DUSK -> DuskScreen(vm)
                    Screen.NIGHT -> NightScreen(vm, world, last, heard)
                    Screen.DAWN -> DawnScreen(vm)
                    Screen.WON, Screen.LOST -> EndScreen(vm)
                }
            }
        }
        // The first picture takes a moment; until then there is only ink.
        val cover by animateFloatAsState(if (world.ready && vm.loaded) 0f else 1f, tween(600), label = "cover")
        if (cover > 0.001f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = cover }.background(Night.Ink))
    }
}

/** For a device that cannot draw the wall. Nothing that was saved is touched. */
@Composable
fun CannotDraw() = Box(Modifier.fillMaxSize().background(Night.Ink).padding(32.dp), Alignment.Center) {
    Text(stringResource(R.string.cannot_draw), color = Night.Bone, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
}
