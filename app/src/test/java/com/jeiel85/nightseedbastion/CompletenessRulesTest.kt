package com.jeiel85.nightseedbastion

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.jeiel85.nightseedbastion.data.ActiveRunEntity
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.DuskBargain
import com.jeiel85.nightseedbastion.data.EnemyInstance
import com.jeiel85.nightseedbastion.data.EnemyType
import com.jeiel85.nightseedbastion.data.GameDatabase
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.game.GameScreen
import com.jeiel85.nightseedbastion.game.GameViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Rules fixed in v1.0.9: continue/new run, run-phase persistence, bargains, skills, traps, upgrades. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CompletenessRulesTest {

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    @Before
    fun resetDatabaseSingleton() {
        val field = GameDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        (field.get(null) as GameDatabase?)?.close()
        field.set(null, null)
        app().deleteDatabase("nightseed_bastion_db")
    }

    private fun pumpUntil(timeoutMs: Long = 3000, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    private fun savedRun(): ActiveRunEntity? = runBlocking {
        GameDatabase.getDatabase(app()).gameDao().getActiveRun()
    }

    private fun seedRun(
        night: Int = 3,
        placedBuildingsJson: String = "{}",
        activeBargainsJson: String = "[]",
        runLogJson: String = "[]",
        moonshards: Int = 60
    ) = runBlocking {
        GameDatabase.getDatabase(app()).gameDao().insertActiveRun(
            ActiveRunEntity(
                id = 1,
                isRunActive = true,
                currentNight = night,
                coreMhp = 100,
                coreHp = 100,
                moonshards = moonshards,
                ember = 20,
                hope = 50,
                heroAtkBonus = 1f,
                towerRangeBonus = 0f,
                placedBuildingsJson = placedBuildingsJson,
                activeBargainsJson = activeBargainsJson,
                runLogJson = runLogJson
            )
        )
    }

    private fun resumedViewModel(): GameViewModel {
        val vm = GameViewModel(app())
        pumpUntil { vm.currentScreen.value != GameScreen.MAIN_MENU }
        return vm
    }

    private fun bargain(id: String) = DuskBargain(id, id, "", "", "")

    private fun enemy(type: EnemyType, lane: PlayLane, progress: Float) =
        EnemyInstance(id = "e-${type.id}-$progress", type = type, lane = lane, progress = progress)

    /** Starts the night with the loop frozen, so only stepBattleForTest advances it. */
    private fun GameViewModel.enterPausedBattle() {
        triggerBeginDusk()
        setGameplayPaused(true)
        launchNightBattle()
        assertEquals(GameScreen.NIGHT_BATTLE, currentScreen.value)
    }

    // ---------------------------------------------------------------- continue / new run

    @Test
    fun `a fresh install has no run to continue`() {
        val vm = GameViewModel(app())
        pumpUntil(500) { vm.hasSavedRun.value }
        assertFalse(vm.hasSavedRun.value)
        assertEquals(GameScreen.MAIN_MENU, vm.currentScreen.value)
    }

    /** The save written by the new run used to be read back as "a run to resume", ending the night at Day. */
    @Test
    fun `a run started while the stored one is still being read keeps its night`() {
        repeat(5) {
            resetDatabaseSingleton()
            val vm = GameViewModel(app())
            vm.startNewRun()
            pumpUntil { vm.currentScreen.value == GameScreen.DAY_BUILD }
            vm.enterPausedBattle()
            pumpUntil(400) { vm.currentScreen.value != GameScreen.NIGHT_BATTLE }
            assertEquals(GameScreen.NIGHT_BATTLE, vm.currentScreen.value)
        }
    }

    @Test
    fun `continue returns to the saved run after leaving to the main menu`() {
        seedRun(night = 4, placedBuildingsJson = """{"LEFT_MID":{"id":"b1","typeId":"watchtower","level":2,"maxHp":125,"currentHp":125}}""")
        val vm = resumedViewModel()
        assertTrue(vm.hasSavedRun.value)

        vm.exitToMainMenu()
        assertEquals(GameScreen.MAIN_MENU, vm.currentScreen.value)
        assertTrue(vm.hasSavedRun.value)

        vm.continueRun()
        pumpUntil { vm.currentScreen.value == GameScreen.DAY_BUILD }
        assertEquals(GameScreen.DAY_BUILD, vm.currentScreen.value)
        assertEquals(4, vm.currentNight.value)
        assertEquals(setOf("LEFT_MID"), vm.placedBuildings.value.keys)
    }

    @Test
    fun `continue after abandoning a night restarts that night from its saved state`() {
        seedRun(night = 2, placedBuildingsJson = """{"CENTER_MID":{"id":"b1","typeId":"thorn_wall","level":1,"maxHp":150,"currentHp":150}}""")
        val vm = resumedViewModel()
        vm.enterPausedBattle()
        // The wall is nearly destroyed during the abandoned night.
        vm.placedBuildings.value.getValue("CENTER_MID").currentHp = 1

        vm.exitToMainMenu()
        vm.setGameplayPaused(false)
        vm.continueRun()
        pumpUntil { vm.currentScreen.value == GameScreen.DAY_BUILD }

        assertEquals(2, vm.currentNight.value)
        assertEquals(150, vm.placedBuildings.value.getValue("CENTER_MID").currentHp)
    }

    @Test
    fun `starting a new run replaces the saved one`() {
        seedRun(night = 5, activeBargainsJson = """["blood_mortar"]""")
        val vm = resumedViewModel()
        vm.exitToMainMenu()

        vm.startNewRun()
        pumpUntil { vm.currentScreen.value == GameScreen.DAY_BUILD && savedRun()?.currentNight == 1 }

        assertEquals(1, vm.currentNight.value)
        assertTrue(vm.activeBargains.value.isEmpty())
        assertTrue(vm.hasSavedRun.value)
        assertEquals(1, savedRun()?.currentNight)
        assertEquals("[]", savedRun()?.activeBargainsJson)
    }

    // ---------------------------------------------------------------- run phase (issue #5)

    @Test
    fun `a save from before v1_0_9 still resumes to the day screen`() {
        seedRun(night = 3, runLogJson = "[]")
        val vm = resumedViewModel()
        assertEquals(GameScreen.DAY_BUILD, vm.currentScreen.value)
        assertEquals(3, vm.currentNight.value)
        assertFalse(vm.spentBargainThisDusk.value)
    }

    @Test
    fun `an unreadable phase value is treated as no phase state`() {
        seedRun(night = 3, runLogJson = "not json at all")
        val vm = resumedViewModel()
        assertEquals(GameScreen.DAY_BUILD, vm.currentScreen.value)
    }

    @Test
    fun `a pending dawn reward survives a process death`() {
        seedRun(
            night = 2,
            runLogJson = """{"dawnPendingNight":2,"dawnRewardIds":["shards_payout","core_reinforce","hero_training"]}"""
        )
        val vm = resumedViewModel()

        assertEquals(GameScreen.DAWN_REWARDS, vm.currentScreen.value)
        assertEquals(
            listOf("shards_payout", "core_reinforce", "hero_training"),
            vm.dawnRewardOptions.value.map { it.id }
        )

        val shardsBefore = vm.moonshards.value
        vm.selectDawnReward(vm.dawnRewardOptions.value.first())
        // A second tap before the screen changes must not pay out twice.
        vm.selectDawnReward(vm.dawnRewardOptions.value.first())
        pumpUntil { vm.currentScreen.value == GameScreen.DAY_BUILD && savedRun()?.currentNight == 3 }

        assertEquals(3, vm.currentNight.value)
        // shards_payout +45, dawn base +20, no wells, hope 50 -> no hope bonus
        assertEquals(shardsBefore + 65, vm.moonshards.value)

        // The reward is consumed: the next process start is a normal day.
        val restarted = resumedViewModel()
        assertEquals(GameScreen.DAY_BUILD, restarted.currentScreen.value)
        assertEquals(3, restarted.currentNight.value)
    }

    @Test
    fun `a dawn reward saved for an earlier night is ignored`() {
        seedRun(night = 4, runLogJson = """{"dawnPendingNight":3,"dawnRewardIds":["shards_payout"]}""")
        val vm = resumedViewModel()
        assertEquals(GameScreen.DAY_BUILD, vm.currentScreen.value)
    }

    @Test
    fun `winning a night saves the pending reward before the reward screen`() {
        seedRun(night = 2, placedBuildingsJson = """{"CENTER_MID":{"id":"b1","typeId":"thorn_wall","level":1,"maxHp":150,"currentHp":150}}""")
        val vm = resumedViewModel()
        vm.enterPausedBattle()
        vm.placedBuildings.value.getValue("CENTER_MID").currentHp = 40

        vm.stepBattleForTest(emptyList(), ticks = 1, waveFullySpawned = true)
        pumpUntil { vm.currentScreen.value == GameScreen.DAWN_REWARDS }
        assertEquals(GameScreen.DAWN_REWARDS, vm.currentScreen.value)
        val offered = vm.dawnRewardOptions.value.map { it.id }
        assertEquals(3, offered.size)
        // Survivors are shown at the HP they start the next night with.
        assertEquals(150, vm.placedBuildings.value.getValue("CENTER_MID").currentHp)

        pumpUntil { savedRun()?.runLogJson?.contains("\"dawnPendingNight\":2") == true }
        val restarted = resumedViewModel()
        assertEquals(GameScreen.DAWN_REWARDS, restarted.currentScreen.value)
        assertEquals(offered, restarted.dawnRewardOptions.value.map { it.id })
        assertEquals(2, restarted.currentNight.value)
    }

    @Test
    fun `a taken bargain cannot be taken again after a process death`() {
        seedRun(night = 3)
        val vm = resumedViewModel()
        vm.triggerBeginDusk()
        val offered = vm.duskBargainOptions.value.map { it.id }
        assertEquals(2, offered.size)

        vm.acceptBargain(vm.duskBargainOptions.value.first())
        pumpUntil { savedRun()?.runLogJson?.contains("\"bargainTakenNight\":3") == true }

        val restarted = resumedViewModel()
        assertEquals(GameScreen.DAY_BUILD, restarted.currentScreen.value)
        restarted.triggerBeginDusk()

        assertTrue(restarted.spentBargainThisDusk.value)
        assertEquals(offered, restarted.duskBargainOptions.value.map { it.id })
        assertEquals(listOf(offered.first()), restarted.activeBargains.value.map { it.id })
        assertTrue(restarted.upcomingEnemies.value.isNotEmpty())

        val coreMaxBefore = restarted.coreMaxHp.value
        val shardsBefore = restarted.moonshards.value
        restarted.acceptBargain(bargain("blood_mortar"))
        restarted.acceptBargain(bargain("ashen_tithe"))
        assertEquals(coreMaxBefore, restarted.coreMaxHp.value)
        assertEquals(shardsBefore, restarted.moonshards.value)
    }

    @Test
    fun `the dusk roll is kept across a process death even without taking a bargain`() {
        seedRun(night = 3)
        val vm = resumedViewModel()
        vm.triggerBeginDusk()
        val offered = vm.duskBargainOptions.value.map { it.id }
        pumpUntil { savedRun()?.runLogJson?.contains("\"duskNight\":3") == true }

        val restarted = resumedViewModel()
        restarted.triggerBeginDusk()
        assertEquals(offered, restarted.duskBargainOptions.value.map { it.id })
        assertFalse(restarted.spentBargainThisDusk.value)
    }

    // ---------------------------------------------------------------- bargains

    @Test
    fun `run-long bargains already in force are not offered again`() {
        seedRun(night = 4, activeBargainsJson = """["blood_mortar","hungry_walls","lantern_oath"]""")
        val vm = resumedViewModel()
        vm.triggerBeginDusk()
        assertEquals(listOf("ashen_tithe"), vm.duskBargainOptions.value.map { it.id })
    }

    @Test
    fun `lantern oath lowers skill costs and adds three elites to tonight's wave`() {
        seedRun(night = 2)
        val vm = resumedViewModel()
        vm.triggerBeginDusk()
        assertEquals(15, vm.getMooncutCost())
        assertEquals(20, vm.getWardensMarkCost())
        val waveBefore = vm.upcomingEnemies.value.size
        assertEquals(GameViewModel.waveSize(2), waveBefore)

        vm.acceptBargain(bargain("lantern_oath"))

        assertEquals(10, vm.getMooncutCost())
        assertEquals(14, vm.getWardensMarkCost())
        val wave = vm.upcomingEnemies.value
        assertEquals(waveBefore + 3, wave.size)
        assertTrue(wave.takeLast(3).all { it.type == EnemyType.GRAVE_BRUTE || it.type == EnemyType.HEX_ARCHER })
    }

    @Test
    fun `lantern oath keeps adding three elites on later nights`() {
        seedRun(night = 3, activeBargainsJson = """["lantern_oath"]""")
        val vm = resumedViewModel()
        vm.triggerBeginDusk()
        val wave = vm.upcomingEnemies.value
        assertEquals(GameViewModel.waveSize(3) + 3, wave.size)
        assertTrue(wave.takeLast(3).all { it.type == EnemyType.GRAVE_BRUTE || it.type == EnemyType.HEX_ARCHER })
    }

    @Test
    fun `mooncut is paid at the lantern oath price`() {
        seedRun(night = 2, activeBargainsJson = """["lantern_oath"]""")
        val vm = resumedViewModel()
        vm.enterPausedBattle()
        assertEquals(20, vm.ember.value)
        vm.useSkillMooncut()
        assertEquals(10, vm.ember.value)
    }

    // ---------------------------------------------------------------- Warden's Mark

    @Test
    fun `elites and the boss are mark targets, common enemies are not`() {
        assertFalse(EnemyType.HUSKLING.isElite)
        assertFalse(EnemyType.BONE_RUNNER.isElite)
        assertTrue(EnemyType.LANTERN_EATER.isElite)
        assertTrue(EnemyType.GRAVE_BRUTE.isElite)
        assertTrue(EnemyType.HEX_ARCHER.isElite)
        assertTrue(EnemyType.NIGHTSEED_HERALD.isElite)
    }

    @Test
    fun `warden's mark is not cast and costs nothing without an elite on the field`() {
        seedRun(night = 1)
        val vm = resumedViewModel()
        vm.enterPausedBattle()
        vm.stepBattleForTest(listOf(enemy(EnemyType.HUSKLING, PlayLane.LEFT, 5f)), ticks = 0)

        vm.useSkillWardensMark()

        assertEquals(20, vm.ember.value)
        assertEquals(0, vm.wardensMarkTimeLeft.value)
    }

    @Test
    fun `warden's mark is cast against a non-boss elite`() {
        seedRun(night = 3)
        val vm = resumedViewModel()
        vm.enterPausedBattle()
        vm.stepBattleForTest(listOf(enemy(EnemyType.LANTERN_EATER, PlayLane.LEFT, 5f)), ticks = 0)

        vm.useSkillWardensMark()

        assertEquals(0, vm.ember.value)
        assertEquals(240, vm.wardensMarkTimeLeft.value)
    }

    // ---------------------------------------------------------------- Grave Snare

    private fun snareFiresIn(position: SlotPosition, enemyProgress: Float) {
        val key = "LEFT_${position.name}"
        seedRun(night = 4, placedBuildingsJson = """{"$key":{"id":"s1","typeId":"grave_snare","level":1,"maxHp":20,"currentHp":20}}""")
        val vm = resumedViewModel()
        assertEquals(BuildingType.GRAVE_SNARE, vm.placedBuildings.value.getValue(key).type)
        vm.enterPausedBattle()

        val brute = enemy(EnemyType.GRAVE_BRUTE, PlayLane.LEFT, enemyProgress)
        val otherLane = enemy(EnemyType.GRAVE_BRUTE, PlayLane.RIGHT, enemyProgress)
        vm.stepBattleForTest(listOf(brute, otherLane), ticks = 1)

        assertNull("snare is single use", vm.placedBuildings.value[key])
        assertEquals(EnemyType.GRAVE_BRUTE.maxHp - 40, brute.currentHp)
        assertTrue(brute.isSlowed)
        assertEquals(EnemyType.GRAVE_BRUTE.maxHp, otherLane.currentHp)
    }

    @Test
    fun `grave snare fires in the outer slot`() = snareFiresIn(SlotPosition.OUTER, 20.5f)

    @Test
    fun `grave snare fires in the mid slot`() = snareFiresIn(SlotPosition.MID, 40.5f)

    @Test
    fun `grave snare fires in the inner slot`() = snareFiresIn(SlotPosition.INNER, 60.5f)

    @Test
    fun `grave snare does not fire before an enemy reaches it`() {
        seedRun(night = 4, placedBuildingsJson = """{"LEFT_INNER":{"id":"s1","typeId":"grave_snare","level":1,"maxHp":20,"currentHp":20}}""")
        val vm = resumedViewModel()
        vm.enterPausedBattle()
        val brute = enemy(EnemyType.GRAVE_BRUTE, PlayLane.LEFT, 40.5f)
        vm.stepBattleForTest(listOf(brute), ticks = 1)

        assertNotNull(vm.placedBuildings.value["LEFT_INNER"])
        assertEquals(EnemyType.GRAVE_BRUTE.maxHp, brute.currentHp)
    }

    // ---------------------------------------------------------------- upgrades / repair

    @Test
    fun `ember brazier upgrades speed up ember gain and a lantern eater halves it`() {
        assertEquals(0.12f, GameViewModel.brazierEmberChance(1, false), 1e-6f)
        assertEquals(0.15f, GameViewModel.brazierEmberChance(2, false), 1e-6f)
        assertEquals(0.18f, GameViewModel.brazierEmberChance(3, false), 1e-6f)
        assertEquals(0.09f, GameViewModel.brazierEmberChance(3, true), 1e-6f)
    }

    @Test
    fun `no building offers an upgrade level that changes nothing`() {
        // Bell Shrine and Grave Snare have no per-level effect, so they stop at level 1.
        assertEquals(1, BuildingType.BELL_SHRINE.maxLevel)
        assertEquals(1, BuildingType.GRAVE_SNARE.maxLevel)
    }

    @Test
    fun `a bell shrine cannot be upgraded`() {
        seedRun(night = 2, moonshards = 500, placedBuildingsJson = """{"LEFT_MID":{"id":"b1","typeId":"bell_shrine","level":1,"maxHp":70,"currentHp":70}}""")
        val vm = resumedViewModel()
        assertFalse(vm.upgradeBuilding(PlayLane.LEFT, SlotPosition.MID))
        assertEquals(500, vm.moonshards.value)
        assertEquals(1, vm.placedBuildings.value.getValue("LEFT_MID").level)
    }

    @Test
    fun `upgrading publishes a new building instance so the slot card refreshes`() {
        seedRun(night = 2, moonshards = 500, placedBuildingsJson = """{"LEFT_MID":{"id":"b1","typeId":"watchtower","level":1,"maxHp":100,"currentHp":60}}""")
        val vm = resumedViewModel()
        val before = vm.placedBuildings.value.getValue("LEFT_MID")
        val mapBefore = vm.placedBuildings.value

        assertTrue(vm.upgradeBuilding(PlayLane.LEFT, SlotPosition.MID))

        val after = vm.placedBuildings.value.getValue("LEFT_MID")
        assertNotSame(before, after)
        assertFalse(mapBefore == vm.placedBuildings.value)
        assertEquals(1, before.level)
        assertEquals(2, after.level)
        assertEquals(after.maxHp, after.currentHp)
    }
}
