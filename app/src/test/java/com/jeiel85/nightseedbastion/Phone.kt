package com.jeiel85.nightseedbastion

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.jeiel85.nightseedbastion.data.AccountStateEntity
import com.jeiel85.nightseedbastion.data.ActiveRunEntity
import com.jeiel85.nightseedbastion.data.GameDatabase
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.game.Screen
import com.jeiel85.nightseedbastion.siege.Kind
import com.jeiel85.nightseedbastion.siege.Siege
import com.jeiel85.nightseedbastion.siege.Spot
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.robolectric.Shadows.shadowOf

/** What the tests do with the device: its database, its main thread, and a night that is played to its end. */
object Phone {
    const val DB = "nightseed_bastion_db"
    fun app(): Application = ApplicationProvider.getApplicationContext()
    private fun dao() = GameDatabase.getDatabase(app()).gameDao()

    /** The database is a singleton of the process: dropped here, so that every test opens its own. */
    fun forget() {
        val field = GameDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        (field.get(null) as GameDatabase?)?.close(); field.set(null, null); app().deleteDatabase(DB)
    }
    fun row(): ActiveRunEntity? = runBlocking { dao().getActiveRun() }
    fun put(row: ActiveRunEntity) = runBlocking { dao().insertActiveRun(row) }
    fun put(a: AccountStateEntity) = runBlocking { dao().insertAccountState(a) }

    fun idle() = shadowOf(Looper.getMainLooper()).idle()
    fun until(what: String = "", ms: Long = 6000, done: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!done() && System.currentTimeMillis() < end) { idle(); Thread.sleep(5) }
        assertTrue("never came: $what", done())
    }
    fun settle() = repeat(12) { idle(); Thread.sleep(5) }

    fun open(): GameViewModel = GameViewModel(app()).also { vm -> until("the stored state") { vm.loaded } }
    fun GameViewModel.reach(s: Screen) { until("$s, still $screen") { screen == s }; settle(); assertEquals(s, screen) }
    fun GameViewModel.goOn(): GameViewModel { continueRun(); until("the stored run") { screen != Screen.TITLE }; settle(); return this }
    fun GameViewModel.night(): Siege { toDusk(); toNight(); assertEquals(Screen.NIGHT, screen); settle(); return siege!! }

    /** Plays the night to its end: to be won, nobody gets higher than a man can jump, and the Herald is cut down. */
    fun Siege.finish(win: Boolean) {
        var i = 0
        while (won == null && i++ < 60 * 400) {
            if (choices.isNotEmpty()) choose(choices.first())
            if (win) for (f in foes.toList()) if (f.onWall) { f.y = minOf(f.y, 3f); if (f.kind == Kind.HERALD) { f.hp = 0.01f; cut(listOf(Spot(f.x - 2f, f.middle), Spot(f.x + 2f, f.middle))) } }
            step()
        }
        assertEquals(win, won)
    }
}
