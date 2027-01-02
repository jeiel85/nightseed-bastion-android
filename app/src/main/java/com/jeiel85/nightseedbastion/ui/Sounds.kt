package com.jeiel85.nightseedbastion.ui

import android.view.View
import com.jeiel85.nightseedbastion.siege.Happening
import com.jeiel85.nightseedbastion.siege.Kind
import kotlin.math.min

/** What the night sounds like and how it feels in the hand. Loud things are rare, so that they stay loud. */
fun GameAudio.tell(h: Happening, view: View) {
    when (h) {
        is Happening.Cut -> if (!h.echo) { play(if (h.hits == 0) Sfx.SLASH1 else if (h.hits < 4) Sfx.SLASH2 else Sfx.SLASH3, 0.75f); if (h.hits > 0) buzz(view, h.hits >= 4) } else if (h.hits > 0) play(Sfx.SLASH1, 0.35f, 1.3f)
        is Happening.Struck -> if (h.torn) play(Sfx.TEAR, 0.6f) else play(Sfx.HIT, 0.4f)
        is Happening.Knock -> play(Sfx.KNOCK, min(1f, 0.45f + 0.07f * h.links), 0.85f + 0.055f * min(h.links, 12))
        is Happening.Landed -> if (h.mass > 3f) { play(Sfx.FALL_HEAVY, 1f); buzz(view, true) } else play(Sfx.FALL, min(0.7f, 0.2f + h.speed * 0.03f))
        is Happening.Slain -> play(if (h.champion || h.kind == Kind.HERALD) Sfx.GREAT_DEATH else Sfx.ASH, if (h.champion) 1f else 0.35f)
        is Happening.Burst -> play(Sfx.BURST, 0.6f)
        is Happening.Eclipse -> { play(Sfx.ECLIPSE, 1f, 1f); buzz(view, true) }
        Happening.Sweep -> { play(Sfx.SWEEP, 0.95f, 1f); buzz(view, true) }
        Happening.Mark -> play(Sfx.MARK, 0.8f, 1f)
        is Happening.Bolt -> play(if (h.jump) Sfx.ZAP else Sfx.BOLT, if (h.jump) 0.3f else 0.38f)
        is Happening.HexDrawn -> play(Sfx.HEX, 0.5f)
        is Happening.HexCut -> { play(Sfx.HEX_CUT, 0.85f); buzz(view) }
        is Happening.HexHit -> play(Sfx.BURST, 0.45f, 0.8f)
        is Happening.WorkHit -> play(Sfx.WOOD, 0.4f)
        is Happening.WorkLost -> { play(Sfx.COLLAPSE, 0.9f); buzz(view, true) }
        is Happening.Snare -> play(Sfx.SNARE, 0.9f)
        Happening.BellRings -> { play(Sfx.BELL, 1f, 1f); buzz(view, true) }
        is Happening.CoreHit -> { play(Sfx.CORE, 0.95f); buzz(view, true) }
        Happening.LastLantern -> { play(Sfx.LANTERN, 1f, 1f); buzz(view, true) }
        Happening.NoCharge -> play(Sfx.EMPTY, 0.5f)
        is Happening.ArmCut -> { play(Sfx.TEAR, 1f, 0.7f); buzz(view, true) }
        is Happening.Arrives -> play(if (h.kind == Kind.HERALD) Sfx.HERALD else Sfx.CHAMPION, 0.95f, 1f)
        Happening.BlessingReady -> play(Sfx.BLESSING, 0.85f, 1f)
        is Happening.Over -> play(if (h.won) Sfx.DAWN else Sfx.DEFEAT, 0.9f, 1f)
    }
}
