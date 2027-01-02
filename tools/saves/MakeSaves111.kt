// 1.1.1이 실제로 남기는 저장 파일을 만든다. 2.0이 이어받는지 시험하는 자료(app/src/test/resources/saves/1.1.1)의 출처다.
// 다시 만들 때: git archive v1.1.1 을 빈 폴더에 풀고, 이 파일을 그 안의 app/src/test/java/com/jeiel85/nightseedbastion/ 에 넣어
// :app:testDebugUnitTest --tests '*MakeSaves111*' 를 돌리면 app/build/saves 에 나온다.
package com.jeiel85.nightseedbastion

import android.app.Application
import android.content.Context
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
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MakeSaves111 {
    private fun app(): Application = ApplicationProvider.getApplicationContext()
    private val out = File("build/saves").apply { mkdirs() }
    private val facts = StringBuilder()

    private fun settle() { repeat(40) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(5) } }
    private fun pump(vm: GameViewModel, vararg until: GameScreen) {
        val end = System.currentTimeMillis() + 8000
        while (vm.currentScreen.value !in until && System.currentTimeMillis() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(2) }
        assertTrue("stuck on ${vm.currentScreen.value}", vm.currentScreen.value in until)
    }

    /** Copies the database as the app leaves it, and writes down in plain text what 1.1.1 itself showed at that moment. */
    private fun dump(name: String, vm: GameViewModel) {
        settle()
        val field = GameDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        val file = app().getDatabasePath("nightseed_bastion_db")
        runBlocking { GameDatabase.getDatabase(app()).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() } }
        file.copyTo(File(out, "$name.db"), overwrite = true)
        assertTrue(field.get(null) != null)
        val a = vm.accountState.value
        facts.appendLine("[$name]").appendLine("screen=${vm.currentScreen.value}").appendLine("night=${vm.currentNight.value}").appendLine("tier=${vm.tier.value}")
            .appendLine("core=${vm.coreHp.value}/${vm.coreMaxHp.value}").appendLine("shards=${vm.moonshards.value}").appendLine("ember=${vm.ember.value}").appendLine("hope=${vm.hope.value}")
            .appendLine("might=${vm.heroAtkBonus.value}").appendLine("reach=${vm.towerRangeBonus.value}")
            .appendLine("works=" + vm.placedBuildings.value.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value.type.id}:${it.value.level}" })
            .appendLine("pacts=" + vm.activeBargains.value.joinToString(",") { it.id }).appendLine("blessings=" + vm.heldBlessings.value.joinToString(",") { "${it.first.id}*${it.second}" })
            .appendLine("dusk=" + vm.duskBargainOptions.value.joinToString(",") { it.id }).appendLine("taken=${vm.spentBargainThisDusk.value}").appendLine("dawn=" + vm.dawnRewardOptions.value.joinToString(",") { it.id })
            .appendLine("ash=${a.seedAsh}").appendLine("exp=${a.accountExp}").appendLine("upgrades=${a.unlockedUpgradesJson}").appendLine("cleared=${a.totalRunsCleared}").appendLine("losses=${a.totalLosses}").appendLine()
        File(out, "facts.txt").writeText(facts.toString())
    }

    private fun spend(vm: GameViewModel) {
        val plan = listOf(SlotPosition.MID to BuildingType.WATCHTOWER, SlotPosition.OUTER to BuildingType.THORN_WALL, SlotPosition.INNER to BuildingType.WATCHTOWER)
        if (vm.coreHp.value < 60) vm.repairCoreProgressive()
        for ((pos, type) in plan) for (lane in PlayLane.entries) vm.buildBuilding(lane, pos, type)
        for ((pos, _) in plan) for (lane in PlayLane.entries) vm.upgradeBuilding(lane, pos)
    }
    private fun act(vm: GameViewModel) {
        val foes = vm.battleEnemies.value.filter { it.currentHp > 0 && it.progress > 8f }; if (foes.isEmpty()) return
        fun x(e: EnemyInstance) = vm.getLaneX(e.lane)
        fun y(e: EnemyInstance) = 8f * e.progress
        val hx = vm.battleHeroX.value; val hy = vm.battleHeroY.value
        if (vm.slashCharges.value >= 1f) { val best = foes.maxByOrNull { t -> foes.count { distanceToPath(x(it), y(it), hx, hy, x(t), y(t)) < 72f } * 100 + t.progress }!!; vm.slashTo(x(best), (y(best) + 20f).coerceAtMost(800f)) }
        else if (vm.ember.value >= 45) vm.useSkillMooncut()
    }
    private fun night(vm: GameViewModel, slashing: Boolean) {
        vm.launchNightBattle(); var ticks = 0
        while (vm.currentScreen.value == GameScreen.NIGHT_BATTLE && ticks < 14_000) {
            if (vm.blessingOptions.value.isNotEmpty()) vm.chooseBlessing(vm.blessingOptions.value.first())
            if (slashing && ticks % 14 == 0) act(vm)
            vm.stepBattleForTest(vm.battleEnemies.value); ticks++
            if (vm.battleEnemies.value.isEmpty() || vm.coreHp.value <= 0) shadowOf(Looper.getMainLooper()).idle()
            if (vm.coreHp.value <= 0) pump(vm, GameScreen.LOSS_SCREEN)
            else if (vm.waveSpawnProgressPercent.value >= 1f && vm.battleEnemies.value.isEmpty() && vm.blessingOptions.value.isEmpty()) pump(vm, GameScreen.DAWN_REWARDS, GameScreen.VICTORY_SCREEN)
        }
    }
    private fun play(vm: GameViewModel, tier: Int): Boolean {
        vm.startNewRun(tier); pump(vm, GameScreen.DAY_BUILD)
        while (true) {
            spend(vm); vm.triggerBeginDusk(); night(vm, true)
            when (vm.currentScreen.value) { GameScreen.VICTORY_SCREEN -> return true; GameScreen.LOSS_SCREEN -> return false; else -> { vm.selectDawnReward(vm.dawnRewardOptions.value.first()); pump(vm, GameScreen.DAY_BUILD) } }
        }
    }

    @Test
    fun `plays until every kind of save has been left behind`() {
        val vm = GameViewModel(app()); vm.setGameplayPaused(true); while (!vm.startup.isCompleted) settle()
        var runs = 0; while (!play(vm, 0)) { check(++runs < 12) { "never won" } }
        assertTrue(vm.buyMetaUpgrade("core_mhp", 15)); assertTrue(vm.buyMetaUpgrade("hero_atk", 30)); vm.exitToMainMenu(); dump("account", vm)

        vm.startNewRun(1); pump(vm, GameScreen.DAY_BUILD); spend(vm); vm.triggerBeginDusk(); vm.acceptBargain(vm.duskBargainOptions.value.first()); dump("dusk", vm)
        night(vm, true); pump(vm, GameScreen.DAWN_REWARDS); dump("dawn", vm)
        vm.selectDawnReward(vm.dawnRewardOptions.value.first()); pump(vm, GameScreen.DAY_BUILD); spend(vm); vm.triggerBeginDusk(); night(vm, true); pump(vm, GameScreen.DAWN_REWARDS)
        vm.selectDawnReward(vm.dawnRewardOptions.value.last()); pump(vm, GameScreen.DAY_BUILD); vm.buildBuilding(PlayLane.LEFT, SlotPosition.INNER, BuildingType.EMBER_BRAZIER); spend(vm); dump("day", vm)
        // What the switches and the shop write, through the code that writes it.
        com.jeiel85.nightseedbastion.ui.GameAudio(app()).run { musicOn = false; hapticsOn = false }
        val kept = com.jeiel85.nightseedbastion.shop.AdExtras.kept(app())
        Class.forName("com.jeiel85.nightseedbastion.shop.PlayShop").getDeclaredMethod("remember", Boolean::class.java).apply { isAccessible = true }
            .invoke(com.jeiel85.nightseedbastion.shop.PlayShop(app(), kept), true)
        com.jeiel85.nightseedbastion.shop.DailyCount(kept).take(); settle(); Thread.sleep(600)
        File(app().applicationInfo.dataDir, "shared_prefs").listFiles()!!.filter { it.name in setOf("settings.xml", "store.xml") }.forEach { it.copyTo(File(out, it.name), overwrite = true) }
        assertTrue(File(out, "store.xml").exists())
    }
}
