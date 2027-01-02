package com.jeiel85.nightseedbastion

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.shop.AdExtras
import com.jeiel85.nightseedbastion.shop.DailyCount
import com.jeiel85.nightseedbastion.shop.LocalStore
import com.jeiel85.nightseedbastion.shop.PlayShop
import com.jeiel85.nightseedbastion.shop.Store
import com.jeiel85.nightseedbastion.ui.CannotDraw
import com.jeiel85.nightseedbastion.ui.GameAudio
import com.jeiel85.nightseedbastion.ui.GameRoot
import com.jeiel85.nightseedbastion.ui.LocalAudio
import com.jeiel85.nightseedbastion.ui.theme.BastionTheme
import com.jeiel85.nightseedbastion.view.LiveWorld

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()
    private lateinit var audio: GameAudio
    private lateinit var shop: PlayShop
    private lateinit var extras: AdExtras
    private var world: LiveWorld? by mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The wall is higher than it is wide. A tablet has room enough either way.
        if (resources.configuration.smallestScreenWidthDp < 600) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        audio = GameAudio(applicationContext)
        val kept = AdExtras.kept(this)
        shop = PlayShop(this, kept)
        extras = AdExtras(this, shop, DailyCount(kept))
        val store = Store(shop, extras)
        if (LiveWorld.fits(this)) world = LiveWorld(applicationContext, getSharedPreferences("settings", MODE_PRIVATE)) { world?.pause(); world = null }
        setContent {
            BastionTheme {
                CompositionLocalProvider(LocalAudio provides audio, LocalStore provides store) { world?.let { GameRoot(viewModel, it) } ?: CannotDraw() }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        audio.setForeground(true)
        extras.resume()
    }

    override fun onResume() { super.onResume(); world?.resume() }

    /** Without pictures the night stands still too. */
    override fun onPause() { world?.pause(); super.onPause() }

    override fun onStop() {
        audio.setForeground(false)
        super.onStop()
    }

    override fun onDestroy() {
        audio.release()
        extras.close()
        shop.close()
        super.onDestroy()
    }
}
