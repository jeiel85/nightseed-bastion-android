package com.jeiel85.nightseedbastion

import com.jeiel85.nightseedbastion.Phone.goOn
import com.jeiel85.nightseedbastion.data.ActiveRunEntity
import com.jeiel85.nightseedbastion.game.GameViewModel
import com.jeiel85.nightseedbastion.game.Run
import com.jeiel85.nightseedbastion.game.Saves
import com.jeiel85.nightseedbastion.game.Screen
import com.jeiel85.nightseedbastion.game.Temper
import com.jeiel85.nightseedbastion.shop.AdExtras
import com.jeiel85.nightseedbastion.shop.Offer
import com.jeiel85.nightseedbastion.shop.PlayShop
import com.jeiel85.nightseedbastion.ui.GameAudio
import com.jeiel85.nightseedbastion.ui.screens.ARCHIVE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * What 1.1.1 left on a device goes on in 2.0. The files in resources/saves/1.1.1 were written by 1.1.1 itself
 * (tools/saves/MakeSaves111.kt), and facts.txt says what 1.1.1 showed on its screen at that moment.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SavesTest {
    @Before fun fresh() = Phone.forget()

    private fun file(name: String) = javaClass.getResourceAsStream("/saves/1.1.1/$name")!!.readBytes()
    private fun facts(name: String): Map<String, String> = file("facts.txt").decodeToString().replace("\r", "").substringAfter("[$name]\n").substringBefore("\n\n").lines().filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }
    private fun place(name: String) { val to = Phone.app().getDatabasePath(Phone.DB); to.parentFile!!.mkdirs(); to.writeBytes(file("$name.db")) }

    private fun same(f: Map<String, String>, vm: GameViewModel) {
        val a = vm.account; assertEquals(f["ash"], "${a.seedAsh}"); assertEquals(f["exp"], "${a.accountExp}"); assertEquals(f["cleared"], "${a.totalRunsCleared}"); assertEquals(f["losses"], "${a.totalLosses}"); assertEquals(f["upgrades"], a.unlockedUpgradesJson)
    }
    private fun sameRun(f: Map<String, String>, vm: GameViewModel) {
        val r = vm.look!!
        assertEquals(f["night"], "${r.night}"); assertEquals(f["tier"], "${r.tier}"); assertEquals(f["core"], "${r.core}/${r.coreMax}"); assertEquals(f["shards"], "${r.shards}"); assertEquals(f["ember"], "${r.ember}"); assertEquals(f["hope"], "${r.hope}")
        assertEquals(f["works"], r.works.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value.type.id}:${it.value.level}" }); assertEquals(f["pacts"], r.pacts.joinToString(","))
        assertEquals(f["blessings"], r.held.joinToString(",") { "${it.first.id}*${it.second}" })
    }

    @Test fun `the account goes on`() {
        place("account"); val f = facts("account"); val vm = Phone.open(); same(f, vm); assertTrue(vm.has(Temper.CORE)); assertTrue(vm.has(Temper.EDGE)); assertFalse(vm.has(Temper.SHARDS)); assertEquals(null, vm.savedNight); assertTrue(vm.highestTier >= 1)
        assertEquals("the archive is as open as it was", ARCHIVE.count { it.rank <= 1 + f.getValue("exp").toInt() / 100 }, ARCHIVE.count { vm.rank >= it.rank })
    }

    @Test fun `a day goes on`() {
        place("day"); val f = facts("day"); val vm = Phone.open(); same(f, vm); vm.goOn(); assertEquals(Screen.DAY, vm.screen); sameRun(f, vm)
        val s = vm.also { it.toDusk(); it.toNight() }.siege!!; assertEquals(f.getValue("might").toFloat(), s.muster.might, 0.001f); assertEquals(f.getValue("reach").toFloat() * Run.REACH_TO_METRES, s.muster.towerReach, 0.001f); repeat(1200) { s.step() }; assertTrue(s.came > 0f)
    }

    @Test fun `a dusk with its pact goes on`() {
        place("dusk"); val f = facts("dusk"); val vm = Phone.open().goOn(); assertEquals(Screen.DAY, vm.screen); sameRun(f, vm); vm.toDusk()
        assertEquals(f["dusk"], vm.look!!.duskOffer.joinToString(",")); assertEquals("true", f["taken"]); assertTrue(vm.look!!.pactTaken); assertFalse(vm.accept(vm.look!!.duskOffer.last()))
    }

    @Test fun `a dawn goes on`() { place("dawn"); val f = facts("dawn"); val vm = Phone.open().goOn(); assertEquals(Screen.DAWN, vm.screen); sameRun(f, vm); assertEquals(f["dawn"], vm.look!!.dawnOffer.joinToString(",")); vm.takeDawn(vm.look!!.dawnOffer[1]); assertEquals(Screen.DAY, vm.screen) }

    @Test fun `once read, the run keeps one seed`() { place("day"); val vm = Phone.open().goOn(); val omen = vm.omen().map { it.at to it.kind }; Phone.settle(); assertEquals(omen, Phone.open().goOn().omen().map { it.at to it.kind }) }

    @Test fun `switches, purchase and the count of the day go on`() {
        val dir = File(Phone.app().applicationInfo.dataDir, "shared_prefs").apply { mkdirs() }; for (n in listOf("settings.xml", "store.xml")) File(dir, n).writeBytes(file(n))
        val a = GameAudio(Phone.app()); assertTrue(a.soundOn); assertFalse(a.musicOn); assertFalse(a.hapticsOn); assertTrue("new since 2.0", a.shakeOn); a.release()
        val kept = AdExtras.kept(Phone.app()); assertTrue(kept.getBoolean("noads", false)); assertEquals(1, kept.getInt("extras_used", 0)); assertEquals(Offer.Owned, PlayShop(Phone.app(), kept).offer)
    }

    // ---- what cannot be read ------------------------------------------------------------------------------------

    private fun row(works: String = "{}", pacts: String = "[]", phase: String = "[]", night: Int = 3) = ActiveRunEntity(1, true, night, 100, 75, 120, 30, 45, 1.2f, 15f, works, pacts, phase)

    @Test fun `one bad entry does not take the rest of the wall with it`() {
        val r = Saves.read(row("""{"LEFT_OUTER":{"id":"b1","typeId":"watchtower","level":2,"maxHp":150,"currentHp":80},"BOGUS":{"id":"b2","typeId":"moonwell","level":1,"maxHp":80,"currentHp":80},"CENTER_MID":null,"RIGHT_INNER":{"id":"b3","typeId":"bell_shrine","level":1,"maxHp":70,"currentHp":70}}"""), 5)
        assertEquals(setOf("LEFT_OUTER", "RIGHT_INNER"), r.works.keys); assertEquals(2, r.works.getValue("LEFT_OUTER").level)
    }
    @Test fun `a save from before the phase was kept, or one that is broken, is a plain day`() {
        for (p in listOf("[]", "", "not json at all", "{\"dawnPendingNight\":2,\"dawnRewardIds\":[\"shards_payout\"]}")) { val r = Saves.read(row(phase = p), 5); assertFalse(p, r.dawnPending); assertFalse(r.pactTaken); assertEquals(3, r.night); assertEquals(5, r.seed) }
        assertTrue(Saves.read(row("broken", "broken"), 5).let { it.works.isEmpty() && it.pacts.isEmpty() })
    }
    @Test fun `what is written is what is read`() {
        val run = Run(77, 2, setOf("core_mhp")).apply { night = 4; shards = 300; build(com.jeiel85.nightseedbastion.data.PlayLane.LEFT, com.jeiel85.nightseedbastion.data.SlotPosition.MID, com.jeiel85.nightseedbastion.data.BuildingType.WATCHTOWER); openDusk(); accept(duskOffer[0]); blessings = com.jeiel85.nightseedbastion.game.Blessings(listOf("weight", "weight", "landslide")); nightRetried = true }
        val back = Saves.read(Saves.write(run), 1); assertEquals(Saves.write(run), Saves.write(back)); assertEquals(77, back.seed); assertTrue(back.nightRetried); assertEquals(run.duskOffer, back.duskOffer)
    }
    /** From a crash report of 1.0: dusk on the fourth night with this very save. */
    @Test fun `the fourth dusk of an old save opens`() {
        Phone.put(row("""{"LEFT_OUTER":{"id":"b1","typeId":"watchtower","level":2,"maxHp":150,"currentHp":80},"CENTER_MID":{"id":"b2","typeId":"moonwell","level":1,"maxHp":80,"currentHp":80},"RIGHT_INNER":{"id":"b3","typeId":"bell_shrine","level":1,"maxHp":70,"currentHp":70}}""", """["blood_mortar","lantern_oath"]""", night = 4))
        val vm = Phone.open().goOn(); assertEquals(3, vm.look!!.works.size); vm.toDusk(); assertEquals(Screen.DUSK, vm.screen)
    }
}
