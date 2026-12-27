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
    SLASH1(R.raw.nb_slash1), SLASH2(R.raw.nb_slash2), SLASH3(R.raw.nb_slash3),
    HIT(R.raw.nb_hit), KILL(R.raw.nb_kill), BURST(R.raw.nb_burst), SURGE(R.raw.nb_surge),
    BOLT(R.raw.nb_bolt), ZAP(R.raw.nb_zap), EMPTY(R.raw.nb_empty), CORE(R.raw.nb_core),
    HURT(R.raw.nb_hurt), WALL(R.raw.nb_wall), STRIKE(R.raw.nb_strike), BLESSING(R.raw.nb_blessing),
    CHOOSE(R.raw.nb_choose), CHAMPION(R.raw.nb_champion), BUILD(R.raw.nb_build), TAP(R.raw.nb_tap),
    VICTORY(R.raw.nb_victory), DEFEAT(R.raw.nb_defeat),
}

/** All sound, music and vibration, with the player's three switches. Null in previews and tests. */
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
    private var track = 0
    private var foreground = false

    private var soundState by mutableStateOf(prefs.getBoolean("sound", true))
    private var musicState by mutableStateOf(prefs.getBoolean("music", true))
    private var hapticState by mutableStateOf(prefs.getBoolean("haptics", true))

    var soundOn: Boolean
        get() = soundState
        set(value) { soundState = value; prefs.edit().putBoolean("sound", value).apply() }
    var musicOn: Boolean
        get() = musicState
        set(value) { musicState = value; prefs.edit().putBoolean("music", value).apply(); refreshMusic() }
    var hapticsOn: Boolean
        get() = hapticState
        set(value) { hapticState = value; prefs.edit().putBoolean("haptics", value).apply() }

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

    fun music(battle: Boolean) {
        val wanted = if (battle) R.raw.nb_night else R.raw.nb_day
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
        if (!musicOn || !foreground || track == 0) {
            player?.takeIf { it.isPlaying }?.pause()
            return
        }
        val p = player ?: MediaPlayer.create(context, track, attributes, 0)?.apply {
            isLooping = true
            setVolume(0.45f, 0.45f)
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
