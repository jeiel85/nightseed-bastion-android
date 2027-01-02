package com.jeiel85.nightseedbastion.view

import kotlin.math.max

/** How finely the wall is drawn. [lines] is the height of the picture inside, before it is stretched to the screen. */
data class Detail(val lines: Int, val samples: Int, val lush: Float)

/**
 * Finds the [Detail] a device can keep up with: it starts in the middle, tries one step more when the pictures come on time,
 * and steps back when they do not. The time a single picture takes is not measured: the graphics chip of a phone runs slowly
 * while it has little to do, so that even a fast one looks busy right after the start.
 * Where there is no graphics chip at all only [CRAWL] pictures a second are drawn, so that buttons and text still answer.
 */
class Pace(memo: Int = NEW) {
    var tier = START; private set
    var crawling = false; private set
    val detail get() = TIERS[tier]
    /** What to remember for the next start. Stepping back because the device ran hot is not part of it. */
    val memo get() = if (known < 0) NEW else known + 10 * ceiling

    private var known = -1; private var ceiling = TIERS.lastIndex
    /** Just stepped up, and not yet sure that it holds. */
    private var trying = false; private var top = TIERS.lastIndex; private var late = 0
    private var warm = true; private var n = 0; private var spent = 0f; private var wanted = 0f; private val times = FloatArray(WINDOW)

    init { if (memo != NEW) { ceiling = (memo / 10).coerceIn(0, TIERS.lastIndex); known = (memo % 10).coerceIn(0, ceiling); tier = known; top = ceiling } }

    /** This picture came [ms] after the one before; [asked] is what was hoped for. True when the detail has changed. */
    fun passed(ms: Float, asked: Float): Boolean {
        if (crawling || ms > PAUSE) return false
        if (asked > wanted * 1.2f || asked < wanted * 0.8f) { wanted = asked; n = 0; spent = 0f }
        // The first pictures after a change are spent on new buffers and a chip that is waking up.
        if (warm) { n++; spent += ms; if (n >= WARM || n >= 2 && spent > 900f) { warm = false; n = 0; spent = 0f }; return false }
        times[n++] = ms; spent += ms
        if (n < WINDOW && (n < 2 || spent < 1_600f)) return false
        times.sort(0, n); val middle = times[n / 2]; var slow = 0; for (i in 0 until n) if (times[i] > asked * 1.5f) slow++
        val fine = middle <= asked * 1.12f && slow <= n * 0.1f; val bad = middle >= asked * 1.35f || slow >= n * 0.4f; val fast = asked < 24f; n = 0; spent = 0f
        if (fast && !fine && (trying || known < 0 && bad)) {
            ceiling = max(0, tier - 1); top = ceiling; trying = false
            if (middle > HOPELESS * 4 || tier == 0 && middle > HOPELESS) { crawling = true; tier = 0; return true }
            return move(if (middle > asked * 4) 0 else if (middle > asked * 2) tier - 2 else tier - 1)
        }
        if (fast && fine) { late = max(0, late - 1); trying = false; known = max(known, tier); return tier < top && move(tier + 1).also { trying = it } }
        // A few late pictures in every second are seen in the middle of a cut. When it goes on, one step back.
        late = if (bad) late + 3 else if (!fine) late + 2 else max(0, late - 1)
        if (late < 8 || tier == 0) return false
        late = 0; top = tier - 1; return move(tier - 1)
    }

    private fun move(to: Int): Boolean { val t = to.coerceIn(0, TIERS.lastIndex); if (t == tier) return false; tier = t; warm = true; n = 0; spent = 0f; late = 0; return true }

    companion object {
        val TIERS = listOf(Detail(560, 1, 0.35f), Detail(800, 1, 0.55f), Detail(1080, 2, 0.75f), Detail(1400, 4, 0.9f), Detail(1800, 4, 1f))
        const val NEW = -1; const val START = 2; const val CRAWL = 3
        private const val WARM = 24; private const val WINDOW = 40; private const val HOPELESS = 70f; private const val PAUSE = 6_000f
    }
}
