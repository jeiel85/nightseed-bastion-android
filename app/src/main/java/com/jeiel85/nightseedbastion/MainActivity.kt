package com.jeiel85.nightseedbastion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.jeiel85.nightseedbastion.game.GameScreen
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.ui.GameAudio
import com.jeiel85.nightseedbastion.ui.LocalAudio
import com.jeiel85.nightseedbastion.ui.screens.*
import com.jeiel85.nightseedbastion.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()
    private lateinit var audio: GameAudio

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        audio = GameAudio(applicationContext)
        setContent {
            MyApplicationTheme {
                val currentScreen by viewModel.currentScreen.collectAsState()
                LaunchedEffect(currentScreen) { audio.music(battle = currentScreen == GameScreen.NIGHT_BATTLE) }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CompositionLocalProvider(LocalAudio provides audio) {
                        Crossfade(currentScreen, animationSpec = tween(350), label = "screen") { screen ->
                            when (screen) {
                                GameScreen.MAIN_MENU -> MainMenuScreen(viewModel)
                                GameScreen.DAY_BUILD -> DayBuildScreen(viewModel)
                                GameScreen.DUSK_OMEN -> DuskScreen(viewModel)
                                GameScreen.NIGHT_BATTLE -> NightBattleScreen(viewModel)
                                GameScreen.DAWN_REWARDS -> DawnRewardScreen(viewModel)
                                GameScreen.VICTORY_SCREEN -> VictoryScreen(viewModel)
                                GameScreen.LOSS_SCREEN -> LossScreen(viewModel)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.setGameplayPaused(false)
        audio.setForeground(true)
    }

    override fun onStop() {
        // Freeze the night battle while the game is not visible.
        viewModel.setGameplayPaused(true)
        audio.setForeground(false)
        super.onStop()
    }

    override fun onDestroy() {
        audio.release()
        super.onDestroy()
    }
}
