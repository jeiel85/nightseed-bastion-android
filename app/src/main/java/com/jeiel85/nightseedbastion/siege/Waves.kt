package com.jeiel85.nightseedbastion.siege

import com.jeiel85.nightseedbastion.data.PlayLane
import kotlin.math.pow
import kotlin.random.Random

/** Who comes on which night. The same run seed and night always give the same wave. */
object Waves {
    const val NIGHTS = 7
    const val OATH_ELITES = 3

    fun size(night: Int): Int = 26 + night * 14

    /** Seconds from the first husk to the last. */
    fun length(night: Int): Float = 32f + night * 3f

    /** Every night is tougher than the last, and every moon tier adds a sixth on top. */
    fun healthScale(night: Int, tier: Int): Float = 1.34f * 1.5f.pow(night - 1) * (1f + 0.16f * tier)
    fun climbScale(night: Int, tier: Int): Float = 1f + 0.08f * (night - 1) + 0.02f * tier

    /** How much harder they hold on. Past the third night a cut in the dark no longer tears a fresh husk off. */
    fun holdScale(night: Int, tier: Int): Float = 1f + 0.38f * (night - 1) + 0.04f * tier

    private fun seedOf(seed: Long, night: Int) = Random(seed * 31 + night * 7919L)

    /** How tonight's husks are spread over the three ways up: one way is always heavy. */
    fun lanes(seed: Long, night: Int): FloatArray {
        val order = PlayLane.entries.indices.shuffled(seedOf(seed, night))
        val share = FloatArray(3)
        share[order[0]] = 0.5f; share[order[1]] = 0.32f; share[order[2]] = 0.18f
        return share
    }

    fun wave(seed: Long, night: Int, oath: Boolean): List<Arrival> {
        val random = seedOf(seed, night)
        val share = lanes(seed, night)
        repeat(8) { random.nextInt() }
        fun lane(): PlayLane { val r = random.nextFloat(); return PlayLane.entries[if (r < share[0]) 0 else if (r < share[0] + share[1]) 1 else 2] }
        fun offset() = (random.nextFloat() + random.nextFloat() - 1f) * Wall.BAY * 0.95f

        val out = ArrayList<Arrival>()
        val total = size(night); val length = length(night)
        // Three swells, each higher than the one before, with a breath between them.
        val swells = listOf(0.22f, 0.33f, 0.45f); val starts = listOf(0f, 0.30f, 0.62f); val lasts = listOf(0.22f, 0.24f, 0.32f)
        for (s in swells.indices) {
            val count = (total * swells[s]).toInt(); val from = starts[s] * length; val span = lasts[s] * length
            var n = 0
            while (n < count) {
                val pack = (2 + night / 2 + random.nextInt(2)).coerceAtMost(count - n); val at = from + span * n / count; val way = lane()
                repeat(pack) { i -> out += Arrival(at + i * 0.22f, pick(night, random), if (random.nextFloat() < 0.75f) way else lane(), offset()) }
                n += pack
            }
        }
        val last = length * 0.97f
        when (night) {
            1 -> out += Arrival(last, Kind.EATER, lane(), 0f)
            2 -> out += Arrival(last, Kind.BRUTE, lane(), 0f)
            3 -> out += Arrival(last * 0.9f, Kind.EATER, lane(), 0f, champion = true)
            5 -> out += Arrival(last * 0.9f, Kind.BRUTE, lane(), 0f, champion = true)
            6 -> { out += Arrival(last * 0.6f, Kind.EATER, lane(), 0f, champion = true); out += Arrival(last * 0.9f, Kind.BRUTE, lane(), 0f, champion = true) }
            7 -> out += Arrival(length * 0.34f, Kind.HERALD, PlayLane.CENTER, 0f)
        }
        if (oath) repeat(OATH_ELITES) { i -> out += Arrival(length * (0.45f + 0.18f * i), if (random.nextBoolean()) Kind.BRUTE else Kind.ARCHER, lane(), offset()) }
        return out.sortedBy { it.at }
    }

    private fun pick(night: Int, random: Random): Kind {
        val r = random.nextFloat()
        val odds = when (night) {
            1 -> floatArrayOf(1f, 0f, 0f, 0f, 0f)
            2 -> floatArrayOf(0.76f, 0.24f, 0f, 0f, 0f)
            3 -> floatArrayOf(0.60f, 0.26f, 0.06f, 0f, 0.08f)
            4 -> floatArrayOf(0.54f, 0.25f, 0.08f, 0.05f, 0.08f)
            5 -> floatArrayOf(0.48f, 0.26f, 0.09f, 0.07f, 0.10f)
            else -> floatArrayOf(0.44f, 0.26f, 0.10f, 0.09f, 0.11f)
        }
        var sum = 0f
        for (i in odds.indices) { sum += odds[i]; if (r < sum) return Kind.entries[i] }
        return Kind.HUSK
    }
}
