package com.jeiel85.nightseedbastion.game

import android.app.Application
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jeiel85.nightseedbastion.data.AccountStateEntity
import com.jeiel85.nightseedbastion.data.ActiveRunEntity
import com.jeiel85.nightseedbastion.data.BuildingInstance
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.GameDatabase
import com.jeiel85.nightseedbastion.data.GameRepository
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.siege.Siege
import com.jeiel85.nightseedbastion.siege.Waves
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

enum class Screen { TITLE, DAY, DUSK, NIGHT, DAWN, WON, LOST }

/** The run as the screens see it: a picture of one moment, taken anew after every change. */
class RunLook(run: Run) {
    val night = run.night; val tier = run.tier; val core = run.core; val coreMax = run.coreMax
    val shards = run.shards; val ember = run.ember; val hope = run.hope
    val works: Map<String, BuildingInstance> = LinkedHashMap(run.works)
    val pacts: List<String> = run.pacts.toList()
    val duskOffer = run.duskOffer; val pactTaken = run.pactTaken
    val dawnOffer = run.dawnOffer; val canRerollDawn = run.dawnPending && !run.dawnRerolled; val income = run.dawnIncome()
    val held = run.blessings.held()
}

/** How a run ended. */
data class Ending(val won: Boolean, val night: Int, val tier: Int, val ash: Int, val exp: Int, val slain: Int, val bestCombo: Int, val bestFall: Int, val doubled: Boolean = false)

/** Something the forge sells for good. The ids are the save format. */
enum class Temper(val id: String, val cost: Int) { CORE("core_mhp", 15), SHARDS("starting_shards", 20), EDGE("hero_atk", 30) }

/** Carries one run from day to dawn and keeps it. What the numbers mean is decided in [Run] and [Siege]. */
class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(GameDatabase.getDatabase(application).gameDao())
    /** One write after the other, so that an older state never lands on a newer one and "continue" reads the last. */
    private val writing = Mutex()

    var screen by mutableStateOf(Screen.TITLE); private set
    var account by mutableStateOf(AccountStateEntity()); private set
    /** The night the stored run stands at, or null without one. */
    var savedNight by mutableStateOf<Int?>(null); private set
    var look by mutableStateOf<RunLook?>(null); private set
    /** What stands on the wall of the stored run, for the picture behind the title. */
    var siege by mutableStateOf<Siege?>(null); private set
    var ending by mutableStateOf<Ending?>(null); private set
    /** Whether the night just lost can be fought again (once a run). */
    var canRetryNight by mutableStateOf(false); private set
    var loaded by mutableStateOf(false); private set

    private var run: Run? = null
    private class Lost(val row: ActiveRunEntity, val before: AccountStateEntity)
    private var lost: Lost? = null

    val rank: Int get() = 1 + account.accountExp / 100
    val highestTier: Int get() = account.totalRunsCleared.coerceAtMost(Run.MAX_TIER)
    /** Nobody has played here yet, so the first night explains itself. */
    val isNew: Boolean get() = account.totalRunsCleared == 0 && account.totalLosses == 0

    /** Reads the account and the stored run once, when the app opens. */
    @VisibleForTesting
    internal val startup: Job = viewModelScope.launch {
        account = repository.getAccountState()
        repository.getActiveRun()?.takeIf { it.isRunActive }?.let { row -> savedNight = row.currentNight; look = RunLook(Saves.read(row, freshSeed())) }
        loaded = true
    }

    private fun freshSeed(): Long = Random.nextLong(1, Long.MAX_VALUE / 4096)

    // ---- starting and coming back --------------------------------------------------------------------------------

    fun newRun(tier: Int = 0) {
        viewModelScope.launch {
            startup.join()
            val r = Run(freshSeed(), tier.coerceIn(0, highestTier), tempers())
            run = r; lost = null; canRetryNight = false; ending = null
            keep(r); savedNight = r.night; show(r); screen = Screen.DAY
        }
    }

    /** Always from what is stored: a night that was left half-way starts again from its day. */
    fun continueRun() {
        viewModelScope.launch {
            startup.join()
            val row = writing.withLock { repository.getActiveRun() }
            if (row == null || !row.isRunActive) { savedNight = null; return@launch }
            resume(Saves.read(row, freshSeed()))
        }
    }

    private suspend fun resume(r: Run) {
        run = r; siege = null; ending = null; savedNight = r.night
        keep(r); show(r); screen = if (r.dawnPending) Screen.DAWN else Screen.DAY
    }

    fun toTitle() {
        siege = null; lost = null; canRetryNight = false; ending = null; screen = Screen.TITLE
        // The title shows the wall as it is stored, not as an abandoned night left it.
        viewModelScope.launch {
            val row = writing.withLock { repository.getActiveRun() }?.takeIf { it.isRunActive }
            savedNight = row?.currentNight; look = row?.let { RunLook(Saves.read(it, 1)) }; run = null
        }
    }

    private fun show(r: Run) { look = RunLook(r) }
    private suspend fun keep(r: Run) { val row = Saves.write(r); writing.withLock { repository.saveActiveRun(row) } }
    private fun changed(r: Run) { show(r); val row = Saves.write(r); viewModelScope.launch { writing.withLock { repository.saveActiveRun(row) } } }

    // ---- day -----------------------------------------------------------------------------------------------------

    private inline fun day(act: (Run) -> Boolean): Boolean {
        val r = run ?: return false
        if (screen != Screen.DAY || !act(r)) return false
        changed(r); return true
    }
    fun build(lane: PlayLane, slot: SlotPosition, type: BuildingType) = day { it.build(lane, slot, type) }
    fun upgrade(lane: PlayLane, slot: SlotPosition) = day { it.upgrade(lane, slot) }
    fun demolish(lane: PlayLane, slot: SlotPosition) = day { it.demolish(lane, slot) }
    fun repairCore() = day { it.repairCore() }

    // ---- dusk and night ------------------------------------------------------------------------------------------

    fun toDusk() { val r = run ?: return; if (screen != Screen.DAY) return; r.openDusk(); changed(r); screen = Screen.DUSK }
    fun backToDay() { if (screen == Screen.DUSK) screen = Screen.DAY }
    fun accept(pact: String): Boolean { val r = run ?: return false; if (screen != Screen.DUSK || !r.accept(pact)) return false; changed(r); return true }
    fun omen() = run?.omen().orEmpty()

    fun toNight() { val r = run ?: return; if (screen != Screen.DUSK) return; siege = r.muster(); screen = Screen.NIGHT }

    /** Called once [Siege.won] is decided, when the screen has shown it. */
    fun nightOver(s: Siege) {
        if (screen != Screen.NIGHT || s !== siege) return
        val won = s.won ?: return; val r = run ?: return
        viewModelScope.launch { if (won) survived(r, s) else fell(r, s) }
        siege = null
    }

    private suspend fun survived(r: Run, s: Siege) {
        r.settle(s)
        if (r.night < Waves.NIGHTS) { keep(r); savedNight = r.night; show(r); screen = Screen.DAWN; return }
        val ash = Run.ashFor(Run.WIN_ASH, r.tier)
        pay(account.copy(seedAsh = account.seedAsh + ash, accountExp = account.accountExp + Run.WIN_EXP, totalRunsCleared = account.totalRunsCleared + 1))
        ending = Ending(true, r.night, r.tier, ash, Run.WIN_EXP, s.slain, s.bestCombo, s.bestFall)
        forget(); show(r); screen = Screen.WON
    }

    private suspend fun fell(r: Run, s: Siege) {
        // What is stored is the day this night began with.
        val row = writing.withLock { repository.getActiveRun() }
        lost = if (row != null && !r.nightRetried) Lost(row, account) else null; canRetryNight = lost != null
        val ash = Run.ashFor(Run.lossAsh(r.night), r.tier); val exp = Run.lossExp(r.night)
        pay(account.copy(seedAsh = account.seedAsh + ash, accountExp = account.accountExp + exp, totalLosses = account.totalLosses + 1))
        ending = Ending(false, r.night, r.tier, ash, exp, s.slain, s.bestCombo, s.bestFall)
        forget(); screen = Screen.LOST
    }

    private suspend fun pay(to: AccountStateEntity) { account = to; repository.saveAccountState(to) }
    private suspend fun forget() { writing.withLock { repository.clearActiveRun() }; savedNight = null }

    // ---- what the player may ask for (docs/MONETIZATION.md) ------------------------------------------------------

    /** Back to the day before the lost night, as if it had not been lost: what the loss paid is taken back too. */
    fun retryNight() {
        val l = lost ?: return
        lost = null; canRetryNight = false
        viewModelScope.launch {
            pay(l.before)
            val r = Saves.read(l.row, freshSeed()); r.nightRetried = true
            // A night begun with an almost broken core would only be lost again.
            r.core = maxOf(r.core, r.coreMax / 2)
            resume(r)
        }
    }

    fun doubleAsh() {
        val e = ending ?: return; if (e.doubled || e.ash <= 0) return
        ending = e.copy(doubled = true)
        // Going back to the lost night would take this away again.
        lost = null; canRetryNight = false
        viewModelScope.launch { pay(account.copy(seedAsh = account.seedAsh + e.ash)) }
    }

    fun rerollDawn() { val r = run ?: return; if (screen == Screen.DAWN && r.rerollDawn()) changed(r) }

    // ---- dawn and the forge --------------------------------------------------------------------------------------

    fun takeDawn(reward: String) {
        val r = run ?: return
        if (screen != Screen.DAWN || !r.takeDawn(reward)) return
        changed(r); savedNight = r.night; screen = Screen.DAY
    }

    private fun tempers(): Set<String> = Saves.strings(account.unlockedUpgradesJson).toSet()
    fun has(t: Temper) = t.id in tempers()
    fun buy(t: Temper): Boolean {
        val owned = Saves.strings(account.unlockedUpgradesJson)
        if (!loaded || t.id in owned || account.seedAsh < t.cost) return false
        val to = account.copy(seedAsh = account.seedAsh - t.cost, unlockedUpgradesJson = Saves.strings(owned + t.id))
        account = to; viewModelScope.launch { repository.saveAccountState(to) }
        return true
    }
}
