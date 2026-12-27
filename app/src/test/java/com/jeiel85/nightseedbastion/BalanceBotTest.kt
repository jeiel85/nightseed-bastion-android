package com.jeiel85.nightseedbastion

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.EnemyInstance
import com.jeiel85.nightseedbastion.data.GameDatabase
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.game.GameScreen
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.game.distanceToPath
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.hypot

/**
 * Plays whole runs by script. A player who slashes must be able to win, one who only builds must not,
 * and the numbers (length of a night, combos, blessings) go to the CI artifact for tuning.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BalanceBotTest {

    private fun app(): Application = ApplicationProvider.getApplicationContext()
    private val report = StringBuilder()

    @Before
    fun freshDatabase() {
        val field = GameDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        (field.get(null) as GameDatabase?)?.close()
        field.set(null, null)
        app().deleteDatabase("nightseed_bastion_db")
    }

    private fun pump(vm: GameViewModel, vararg until: GameScreen) {
        val deadline = System.currentTimeMillis() + 5000
        while (vm.currentScreen.value !in until && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(2)
        }
        assertTrue("stuck on ${vm.currentScreen.value}", vm.currentScreen.value in until)
    }

    private fun spend(vm: GameViewModel) {
        val plan = listOf(SlotPosition.MID to BuildingType.WATCHTOWER, SlotPosition.OUTER to BuildingType.THORN_WALL, SlotPosition.INNER to BuildingType.WATCHTOWER)
        if (vm.coreHp.value < 60) vm.repairCoreProgressive()
        for ((pos, type) in plan) for (lane in PlayLane.entries) vm.buildBuilding(lane, pos, type)
        for ((pos, _) in plan) for (lane in PlayLane.entries) vm.upgradeBuilding(lane, pos)
    }

    /** One decision, about as often and as well as a practised thumb. */
    private fun act(vm: GameViewModel) {
        vm.blessingOptions.value.firstOrNull()?.let { vm.chooseBlessing(it); return }
        val hx = vm.battleHeroX.value
        val hy = vm.battleHeroY.value
        val foes = vm.battleEnemies.value.filter { it.currentHp > 0 && it.progress > 8f }
        fun x(e: EnemyInstance) = vm.getLaneX(e.lane)
        fun y(e: EnemyInstance) = 8f * e.progress
        if (vm.dangerZones.value.any { hypot(hx - it.x, hy - it.y) < it.radius }) {
            val lane = PlayLane.entries.maxByOrNull { l -> vm.dangerZones.value.minOf { hypot(vm.getLaneX(l) - it.x, hy - it.y) } }!!
            if (vm.slashCharges.value >= 1f) vm.slashTo(vm.getLaneX(lane), hy) else vm.handleHeroTap(vm.getLaneX(lane), hy)
            return
        }
        if (foes.isEmpty()) return
        if (vm.slashCharges.value >= 1f) {
            val best = foes.maxByOrNull { t -> foes.count { distanceToPath(x(it), y(it), hx, hy, x(t), y(t)) < 72f } * 100 + t.progress }!!
            vm.slashTo(x(best), (y(best) + 20f).coerceAtMost(800f))
        } else if (vm.ember.value >= 45) {
            vm.useSkillMooncut()
        }
    }

    private var nightsSurvived = 0

    private fun play(slashing: Boolean, tier: Int = 0): Boolean {
        val vm = GameViewModel(app())
        vm.setGameplayPaused(true)
        // Reading the account sets the cleared-run count, so it has to come before the one set below.
        val deadline = System.currentTimeMillis() + 10_000
        while (!vm.startup.isCompleted && System.currentTimeMillis() < deadline) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(2) }
        assertTrue("the stored run was never read", vm.startup.isCompleted)
        vm.exitToMainMenu()
        if (tier > 0) {
            // As if that many runs had been cleared, but with none of the upgrades their ash would have bought.
            @Suppress("UNCHECKED_CAST")
            val cleared = GameViewModel::class.java.getDeclaredField("_runsCleared").apply { isAccessible = true }.get(vm) as MutableStateFlow<Int>
            cleared.value = tier
        }
        vm.startNewRun(tier)
        pump(vm, GameScreen.DAY_BUILD)
        while (true) {
            spend(vm)
            vm.triggerBeginDusk()
            vm.launchNightBattle()
            var ticks = 0
            while (vm.currentScreen.value == GameScreen.NIGHT_BATTLE && ticks < 12_000) {
                if (vm.blessingOptions.value.isNotEmpty()) vm.chooseBlessing(vm.blessingOptions.value.first())
                if (slashing && ticks % 14 == 0) act(vm)
                vm.stepBattleForTest(vm.battleEnemies.value)
                ticks++
                // Winning and losing finish in a coroutine.
                if (vm.battleEnemies.value.isEmpty() || vm.coreHp.value <= 0) shadowOf(Looper.getMainLooper()).idle()
                if (vm.coreHp.value <= 0) pump(vm, GameScreen.LOSS_SCREEN)
                else if (vm.waveSpawnProgressPercent.value >= 1f && vm.battleEnemies.value.isEmpty() && vm.blessingOptions.value.isEmpty()) {
                    pump(vm, GameScreen.DAWN_REWARDS, GameScreen.VICTORY_SCREEN)
                }
            }
            report.appendLine(
                "  night ${vm.currentNight.value}: ${ticks / 33}s core ${vm.coreHp.value}/${vm.coreMaxHp.value} shards ${vm.moonshards.value} best combo ${vm.bestCombo.value} " +
                    "blessings ${vm.heldBlessings.value.sumOf { it.second }} -> ${vm.currentScreen.value}"
            )
            println(report.lines().dropLast(1).last())
            nightsSurvived = vm.currentNight.value - if (vm.currentScreen.value == GameScreen.LOSS_SCREEN) 1 else 0
            when (vm.currentScreen.value) {
                GameScreen.VICTORY_SCREEN -> return true
                GameScreen.LOSS_SCREEN -> return false
                GameScreen.DAWN_REWARDS -> { vm.selectDawnReward(vm.dawnRewardOptions.value.first()); pump(vm, GameScreen.DAY_BUILD) }
                else -> {
                    val state = "night never ended: ${vm.currentScreen.value} after $ticks ticks, spawn ${vm.waveSpawnProgressPercent.value} options ${vm.blessingOptions.value} enemies " +
                        vm.battleEnemies.value.joinToString { "${it.type} ${it.lane} p${it.progress} hp${it.currentHp} stun${it.stunnedTimer}" }
                    report.appendLine(state)
                    error(state)
                }
            }
        }
    }

    @Test
    fun `slashing wins runs and standing still loses them`() {
        File("build/outputs/roborazzi").mkdirs()
        try {
            playAll()
        } finally {
            File("build/outputs/roborazzi/balance.txt").writeText(report.toString())
        }
    }

    /** The higher moons are for players with upgrades; without any they must still be a fight, not a wall. */
    @Test
    fun `higher moons can be fought without upgrades`() {
        File("build/outputs/roborazzi").mkdirs()
        val survived = try {
            listOf(1, 3, 6, 10).associateWith { tier ->
                (1..2).map { report.appendLine("moon $tier, run $it"); play(slashing = true, tier = tier); nightsSurvived }
            }.also { report.appendLine("nights survived by moon: $it") }
        } finally {
            File("build/outputs/roborazzi/balance_moons.txt").writeText(report.toString())
        }
        assertTrue(report.toString(), survived.getValue(1).max() >= 5)
        assertTrue(report.toString(), survived.getValue(10).max() >= 2)
    }

    private fun playAll() {
        val active = (1..5).count { report.appendLine("slashing $it"); play(slashing = true) }
        val idle = (1..2).count { report.appendLine("idle $it"); play(slashing = false) }
        report.appendLine("slashing won $active/5, idle won $idle/2")
        assertTrue(report.toString(), active >= 2)
        assertTrue(report.toString(), idle == 0)
    }
}
