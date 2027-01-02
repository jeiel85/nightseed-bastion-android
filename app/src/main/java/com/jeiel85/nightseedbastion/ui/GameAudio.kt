package com.jeiel85.nightseedbastion.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.jeiel85.nightseedbastion.R
import kotlin.random.Random

enum class Sfx(val res: Int) {
    SLASH1(R.raw.sfx_slash1), SLASH2(R.raw.sfx_slash2), SLASH3(R.raw.sfx_slash3), HIT(R.raw.sfx_hit),
    TEAR(R.raw.sfx_tear), KNOCK(R.raw.sfx_knock), FALL(R.raw.sfx_fall), FALL_HEAVY(R.raw.sfx_fall_heavy),
    ASH(R.raw.sfx_ash), GREAT_DEATH(R.raw.sfx_great_death), BURST(R.raw.sfx_burst), ECLIPSE(R.raw.sfx_eclipse),
    SWEEP(R.raw.sfx_sweep), MARK(R.raw.sfx_mark), BOLT(R.raw.sfx_bolt), ZAP(R.raw.sfx_zap),
    HEX(R.raw.sfx_hex), HEX_CUT(R.raw.sfx_hex_cut), WOOD(R.raw.sfx_wood), COLLAPSE(R.raw.sfx_collapse),
    SNARE(R.raw.sfx_snare), BELL(R.raw.sfx_bell), CORE(R.raw.sfx_core), LANTERN(R.raw.sfx_lantern),
    EMPTY(R.raw.sfx_empty), HERALD(R.raw.sfx_herald), CHAMPION(R.raw.sfx_champion), BLESSING(R.raw.sfx_blessing),
    CHOOSE(R.raw.sfx_choose), BUILD(R.raw.sfx_build), TAP(R.raw.sfx_tap), DUSK(R.raw.sfx_dusk),
    DAWN(R.raw.sfx_dawn), VICTORY(R.raw.sfx_victory), DEFEAT(R.raw.sfx_defeat),
}

/** The pieces that play under the screens. Each one is a loop. */
enum class Music(val res: Int) { WALL(R.raw.mus_wall), NIGHT(R.raw.mus_night), HERALD(R.raw.mus_herald) }

/** All sound, music and vibration, with the player's switches. Null in previews and tests. */
val LocalAudio = staticCompositionLocalOf<GameAudio?> { null }

class GameAudio(private val context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val pool = SoundPool.Builder().setMaxStreams(14).setAudioAttributes(attributes).build()
    private val ids = Sfx.entries.associateWith { pool.load(context, it.res, 1) }
    private val lastPlayed = HashMap<Sfx, Long>()

    private var player: MediaPlayer? = null
    private var track: Music? = null
    private var foreground = false

    private var soundState by mutableStateOf(prefs.getBoolean("sound", true))
    private var musicState by mutableStateOf(prefs.getBoolean("music", true))
    private var hapticState by mutableStateOf(prefs.getBoolean("haptics", true))
    private var shakeState by mutableStateOf(prefs.getBoolean("shake", true))

    var soundOn: Boolean
        get() = soundState
        set(value) { soundState = value; prefs.edit().putBoolean("sound", value).apply() }
    var musicOn: Boolean
        get() = musicState
        set(value) { musicState = value; prefs.edit().putBoolean("music", value).apply(); refreshMusic() }
    var hapticsOn: Boolean
        get() = hapticState
        set(value) { hapticState = value; prefs.edit().putBoolean("haptics", value).apply() }
    /** Whether the picture shakes and holds its breath. Since 2.0.0. */
    var shakeOn: Boolean
        get() = shakeState
        set(value) { shakeState = value; prefs.edit().putBoolean("shake", value).apply() }

    fun play(sfx: Sfx, volume: Float = 1f, rate: Float = 0.96f + Random.nextFloat() * 0.08f) {
        if (!soundOn || !foreground) return
        // The same sound twice within a few frames only gets louder and harsher.
        val now = System.currentTimeMillis()
        if (now - (lastPlayed[sfx] ?: 0L) < 45L) return
        lastPlayed[sfx] = now
        pool.play(ids.getValue(sfx), volume, volume, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    fun buzz(view: View, strong: Boolean = false) {
        if (hapticsOn) view.performHapticFeedback(if (strong) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun music(wanted: Music) {
        if (wanted == track) return
        track = wanted
        stopPlayer()
        refreshMusic()
    }

    fun setForeground(value: Boolean) {
        foreground = value
        if (!value) pool.autoPause() else pool.autoResume()
        refreshMusic()
    }

    private fun refreshMusic() {
        if (!musicOn || !foreground || track == null) {
            player?.takeIf { it.isPlaying }?.pause()
            return
        }
        val p = player ?: MediaPlayer.create(context, track!!.res, attributes, 0)?.apply {
            isLooping = true
            setVolume(0.55f, 0.55f)
        } ?: return
        player = p
        p.start()
    }

    private fun stopPlayer() {
        player?.release()
        player = null
    }

    fun release() {
        stopPlayer()
        pool.release()
    }
}
