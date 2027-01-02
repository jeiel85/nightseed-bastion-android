package com.jeiel85.nightseedbastion.game

import android.util.Log
import com.jeiel85.nightseedbastion.data.ActiveRunEntity
import com.jeiel85.nightseedbastion.data.BuildingInstance
import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

private const val TAG = "Saves"

/** One building as it is written down. The names of the fields are the save format. */
data class BuildingSaveModel(val id: String, val typeId: String, val level: Int, val maxHp: Int, val currentHp: Int)

/**
 * Where in the day/dusk/night/dawn cycle a saved run stands. Stored as JSON in ActiveRunEntity.runLogJson; every field
 * has a default, so older saves still load, and a version that does not know a field leaves it out.
 */
data class RunPhaseSaveModel(
    val duskNight: Int = -1,
    val duskBargainIds: List<String> = emptyList(),
    val bargainTakenNight: Int = -1,
    val dawnPendingNight: Int = -1,
    val dawnRewardIds: List<String> = emptyList(),
    val blessings: List<String> = emptyList(),
    val tier: Int = 0,
    val nightRetried: Boolean = false,
    val dawnRerolledNight: Int = -1,
    /** Since 2.0.0: what the waves and the offers of this run are drawn from. 0 in older saves. */
    val seed: Long = 0,
)

/** Turns a [Run] into the row the database keeps, and back. The row has looked the same since 1.0. */
object Saves {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val buildings = moshi.adapter<Map<String, BuildingSaveModel?>>(Types.newParameterizedType(Map::class.java, String::class.java, BuildingSaveModel::class.java))
    private val strings = moshi.adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))
    private val phases = moshi.adapter(RunPhaseSaveModel::class.java)

    fun write(run: Run): ActiveRunEntity {
        val night = run.night; val dusk = run.duskNight == night
        return ActiveRunEntity(
            isRunActive = true, currentNight = night, coreMhp = run.coreMax, coreHp = run.core, moonshards = run.shards, ember = run.ember, hope = run.hope,
            heroAtkBonus = run.might, towerRangeBonus = run.towerRangeBonus,
            placedBuildingsJson = buildings.toJson(run.works.mapValues { (_, b) -> BuildingSaveModel(b.id, b.type.id, b.level, b.maxHp, b.currentHp) }),
            activeBargainsJson = strings.toJson(run.pacts),
            runLogJson = phases.toJson(RunPhaseSaveModel(
                duskNight = if (dusk) night else -1,
                duskBargainIds = if (dusk) run.duskOffer else emptyList(),
                bargainTakenNight = if (dusk && run.pactTaken) night else -1,
                dawnPendingNight = if (run.dawnPending) night else -1,
                dawnRewardIds = if (run.dawnPending) run.dawnOffer else emptyList(),
                blessings = run.blessings.toIds(), tier = run.tier, nightRetried = run.nightRetried,
                dawnRerolledNight = if (run.dawnPending && run.dawnRerolled) night else -1,
                seed = run.seed,
            )),
        )
    }

    /** [fresh] is the seed for a run that was saved before runs had one. */
    fun read(row: ActiveRunEntity, fresh: Long): Run {
        val phase = phase(row.runLogJson)
        val run = Run(if (phase.seed != 0L) phase.seed else fresh, phase.tier)
        run.night = row.currentNight; run.coreMax = row.coreMhp; run.core = row.coreHp; run.shards = row.moonshards; run.ember = row.ember; run.hope = row.hope
        run.might = row.heroAtkBonus; run.towerRangeBonus = row.towerRangeBonus
        run.works += works(row.placedBuildingsJson)
        run.pacts += pacts(row.activeBargainsJson)
        run.blessings = Blessings(phase.blessings); run.nightRetried = phase.nightRetried
        if (phase.duskNight == run.night) {
            run.duskNight = run.night; run.duskOffer = phase.duskBargainIds.filter { it in Run.PACTS }; run.pactTaken = phase.bargainTakenNight == run.night
        }
        if (phase.dawnPendingNight == run.night) run.expectDawn(phase.dawnRewardIds.filter { it in Run.REWARDS }, phase.dawnRerolledNight == run.night)
        return run
    }

    /** Before v1.0.9 the column held "[]". That, or anything that cannot be read, means that no phase was written down. */
    fun phase(json: String): RunPhaseSaveModel = try { phases.fromJson(json) ?: RunPhaseSaveModel() } catch (_: Exception) { RunPhaseSaveModel() }
    fun phase(p: RunPhaseSaveModel): String = phases.toJson(p)

    /** Slot by slot, so that one bad entry does not take the rest of the wall with it. */
    private fun works(json: String): Map<String, BuildingInstance> {
        val saved = try { if (json.isEmpty()) null else buildings.fromJson(json) } catch (e: Exception) { Log.w(TAG, "saved buildings cannot be read", e); null } ?: return emptyMap()
        val out = LinkedHashMap<String, BuildingInstance>()
        for ((key, b) in saved) {
            val parts = key.split("_"); val lane = PlayLane.entries.find { it.name == parts.getOrNull(0) }; val slot = SlotPosition.entries.find { it.name == parts.getOrNull(1) }
            if (b == null || lane == null || slot == null || parts.size != 2) { Log.w(TAG, "skipping the saved building '$key'"); continue }
            out[key] = BuildingInstance(b.id, BuildingType.fromId(b.typeId), lane, slot, b.level, b.maxHp, b.currentHp)
        }
        return out
    }

    private fun pacts(json: String): List<String> = strings(json).filter { it in Run.PACTS }
    fun strings(json: String): List<String> = try { if (json.isEmpty()) emptyList() else strings.fromJson(json) ?: emptyList() } catch (e: Exception) { Log.w(TAG, "a saved list cannot be read", e); emptyList() }
    fun strings(list: List<String>): String = strings.toJson(list)
}
