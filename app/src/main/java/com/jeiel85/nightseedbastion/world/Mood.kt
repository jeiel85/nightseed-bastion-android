package com.jeiel85.nightseedbastion.world

/** The light of one hour. Between two hours everything is mixed, so night falls instead of being switched on. */
class Mood(
    private val moon: FloatArray, private val sun: FloatArray, private val above: FloatArray, private val below: FloatArray,
    private val mist: FloatArray, private val high: FloatArray, private val low: FloatArray, private val stars: Float, private val exposure: Float,
) {
    fun onto(s: Scene, next: Mood, k: Float) {
        fun m(o: Vec, a: FloatArray, b: FloatArray) { o.set(mix(a[0], b[0], k), mix(a[1], b[1], k), mix(a[2], b[2], k)) }
        m(s.moonColor, moon, next.moon); m(s.sunColor, sun, next.sun); m(s.above, above, next.above); m(s.below, below, next.below); m(s.high, high, next.high); m(s.low, low, next.low)
        for (i in 0..3) s.mist[i] = mix(mist[i], next.mist[i], k); s.stars = mix(stars, next.stars, k); s.exposure = mix(exposure, next.exposure, k)
    }

    companion object {
        private fun c(vararg v: Float) = v
        val DAY = Mood(c(0f, 0f, 0f), c(3.1f, 2.15f, 1.25f), c(0.34f, 0.42f, 0.56f), c(0.16f, 0.13f, 0.10f), c(0.46f, 0.44f, 0.42f, 0.55f), c(0.20f, 0.30f, 0.46f), c(0.82f, 0.66f, 0.48f), 0f, 0.82f)
        val DUSK = Mood(c(0.16f, 0.22f, 0.34f), c(2.3f, 0.86f, 0.30f), c(0.17f, 0.15f, 0.26f), c(0.07f, 0.045f, 0.05f), c(0.34f, 0.17f, 0.15f, 1.0f), c(0.055f, 0.055f, 0.14f), c(0.90f, 0.32f, 0.14f), 0.25f, 0.92f)
        val NIGHT = Mood(c(0.76f, 1.02f, 1.44f), c(0f, 0f, 0f), c(0.028f, 0.042f, 0.078f), c(0.012f, 0.013f, 0.021f), c(0.026f, 0.039f, 0.066f, 1.25f), c(0.004f, 0.008f, 0.020f), c(0.034f, 0.056f, 0.100f), 1f, 1.0f)
        val DAWN = Mood(c(0.10f, 0.13f, 0.18f), c(1.8f, 1.20f, 0.92f), c(0.24f, 0.25f, 0.36f), c(0.10f, 0.08f, 0.09f), c(0.46f, 0.36f, 0.36f, 1.3f), c(0.12f, 0.17f, 0.32f), c(0.96f, 0.62f, 0.48f), 0.1f, 0.88f)
    }
}
