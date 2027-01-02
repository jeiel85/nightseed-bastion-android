package com.jeiel85.nightseedbastion.siege

import com.jeiel85.nightseedbastion.data.BuildingType
import com.jeiel85.nightseedbastion.data.PlayLane
import com.jeiel85.nightseedbastion.data.SlotPosition
import com.jeiel85.nightseedbastion.game.Blessing
import com.jeiel85.nightseedbastion.game.Blessings
import com.jeiel85.nightseedbastion.game.comboMultiplier
import com.jeiel85.nightseedbastion.game.moonlightFor
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/** Something built on the wall, as it stands tonight. */
class Work(val key: String, val type: BuildingType, val lane: PlayLane, val slot: SlotPosition, val level: Int, val maxHp: Float) {
    val x = Wall.laneX(lane); val y = Wall.slotY(slot)
    var hp = maxHp
    var cooldown = 0f
    /** Seconds the Herald's roots still hold it. */
    var rooted = 0f
    /** A brazier a lantern eater has drunk dry, for as long as it stays near. */
    var dark = false
    var spent = false
    /** Seconds since it was last struck or fired, for the drawing. */
    var sinceHit = 9f; var sinceShot = 9f
    val standing get() = hp > 0f && !spent
}

enum class State { COMING, CLIMBING, HELD, SHOOTING, FALLING, DOWN, OVER, GONE }

class Foe(val id: Int, val kind: Kind, val champion: Boolean, var lane: PlayLane, var x: Float, val maxHp: Float, val climb: Float, hold: Float = 1f) {
    val size = if (champion) 1.35f else 1f
    val height = kind.height * size
    val halfWidth = kind.halfWidth * size
    val mass = kind.mass * if (champion) 2f else 1f
    val maxGrip = kind.grip * hold * if (champion) 2.4f else 1f
    var state = State.COMING
    /** Height of the feet. While it is still coming, [z] is its distance from the foot of the wall. */
    var y = 0f; var z = 0f
    var vx = 0f; var vy = 0f; var vz = 0f; var spin = 0f
    var hp = maxHp; var grip = maxGrip
    var homeX = x
    var frozen = 0f; var stunned = 0f
    /** Seconds in the present state. */
    var clock = 0f
    var work = 0f
    var fellFrom = 0f
    var sinceHit = 9f
    /** Falls knocked loose by the same cut share one number, so a chain can be counted. */
    var chain = 0
    var leap = 0f; var leapX = 0f
    var bashed = 0
    val struck = HashSet<Int>()
    /** The Herald's two arms. */
    var armLeft = 1f; var armRight = 1f; var open = 0f
    val dead get() = hp <= 0f
    val top get() = y + height
    val onWall get() = state == State.CLIMBING || state == State.HELD || state == State.SHOOTING || state == State.OVER
    val middle get() = y + height * 0.55f
}

/** A hex on its way up: it can be cut, and then it goes back to the one who drew it. */
class Hex(val from: Int, val x0: Float, val y0: Float, val x1: Float, val y1: Float, val target: String?, val seconds: Float, val rootsTower: Boolean = false) {
    var t = 0f; var back = false
    val x get() = x0 + (x1 - x0) * t
    val y get() = y0 + (y1 - y0) * t
}

private class Echo(val path: List<Spot>, var wait: Float)

/** What a night starts with. */
class Muster(
    val seed: Long,
    val night: Int,
    val tier: Int = 0,
    val works: List<Work> = emptyList(),
    val blessings: Blessings = Blessings(),
    val pacts: Set<String> = emptySet(),
    val core: Int = 100,
    val coreMax: Int = 100,
    val ember: Int = 20,
    /** The Warden's strength, 1 without training. */
    val might: Float = 1f,
    /** Extra reach of the watchtowers, in metres. */
    val towerReach: Float = 0f,
)

/**
 * One night on the wall. Everything that decides the night is here; nothing here knows how it looks.
 *
 * Husks come to the foot of the wall and climb. A cut tears them off, and a body that falls strikes those below it:
 * the higher they were let up, the more a cut is worth, and the closer they were to the core.
 */
class Siege(val muster: Muster) {
    val night = muster.night
    val blessings = muster.blessings
    val works = ArrayList(muster.works)
    private val wave = Waves.wave(muster.seed, night, "lantern_oath" in muster.pacts)
    private val random = Random(muster.seed * 17 + night)
    private var next = 0
    private var ids = 0
    private var chains = 0
    private val links = HashMap<Int, Int>()
    /** How many each chain has torn from the wall. */
    private val felled = HashMap<Int, Int>()
    /** Falls the Warden did not cut loose: they strike as hard, but they do not feed the streak. */
    private val unearned = HashSet<Int>()

    val foes = ArrayList<Foe>()
    val hexes = ArrayList<Hex>()
    private val echoes = ArrayList<Echo>()
    val happenings = ArrayDeque<Happening>()

    var time = 0f; private set
    var core = muster.core; private set
    val coreMax = muster.coreMax
    var ember = muster.ember.toFloat(); private set
    var shards = 0; private set
    var charges = blessings.maxCharges.toFloat(); private set
    var combo = 0; private set
    var bestCombo = 0; private set
    /** The longest fall of this night. */
    var bestFall = 0; private set
    private var comboLeft = 0f
    private var eclipses = 0
    /** Every eclipse of a night asks a little more than the one before. */
    private val eclipseNeeds get() = blessings.eclipseEvery + eclipses * 10
    private var tillEclipse = blessings.eclipseEvery
    /** How much of the moon is already dark, 0 to 1. Full means the eclipse breaks. */
    val shade get() = 1f - tillEclipse / eclipseNeeds.toFloat()
    var moonlight = 0; private set
    private var taken = blessings.toIds().size
    val moonlightNeeded get() = moonlightFor(taken)
    /** Not empty while the night waits for a choice. */
    var choices: List<Blessing> = emptyList(); private set
    var mark = 0f; private set
    var lantern = 0f; private set
    private var lanternUsed = false
    private var bellUsed = false
    var coreTouched = false; private set
    var won: Boolean? = null; private set
    var slain = 0; private set

    /** When the sun comes over the hill. Husks do not outlast it; only the Herald does. */
    val dawnAt = Waves.length(night) + 45f
    val total get() = wave.size
    val left get() = wave.size - next + foes.count { !it.dead && it.state != State.GONE }
    val came get() = next / wave.size.toFloat()
    val sweepCost = skill(40)
    val markCost = skill(30)
    private fun skill(base: Int) = if ("lantern_oath" in muster.pacts) base * 7 / 10 else base

    private fun tell(h: Happening) { happenings.addLast(h); if (happenings.size > 400) happenings.removeFirst() }

    // ---- the Warden ----------------------------------------------------------------------------------------------

    /** Cuts along [drawn]. The blade is only so long: what goes beyond [Blessings.cutLength] is not cut. */
    fun cut(drawn: List<Spot>): Boolean {
        if (won != null || choices.isNotEmpty() || drawn.isEmpty()) return false
        if (charges < 1f) { tell(Happening.NoCharge); return false }
        charges -= 1f
        val path = trim(drawn, blessings.cutLength)
        slash(path, 1f, echo = false)
        if (blessings.echo > 0f) echoes += Echo(path, 0.28f)
        return true
    }

    private fun slash(path: List<Spot>, share: Float, echo: Boolean) {
        val chain = ++chains; links[chain] = 0
        val base = blessings.cutDamage * muster.might * share * if (lantern > 0f) 2f else 1f
        val lean = path.last().x - path.first().x
        var hits = 0; var kills = 0
        for (f in foes.toList()) {
            if (f.dead || f.state == State.GONE || f.state == State.COMING && f.z > 0.8f) continue
            if (f.kind == Kind.HERALD) { if (cutHerald(f, path, base)) hits++; continue }
            val r = CUT_REACH + f.halfWidth
            if (reach(path, f.x, f.y + min(0.35f, f.height * 0.2f), f.y + f.height * 0.92f) > r) continue
            hits++
            val lit = litBonus(f)
            val damage = base * comboMultiplier(combo) * lit
            f.grip -= cutGrip(lit) * share
            if (blessings.frostSeconds > 0f) f.frozen = max(f.frozen, blessings.frostSeconds)
            hurt(f, damage)
            val torn = f.dead || f.grip <= 0f
            if (f.dead) kills++
            tell(Happening.Struck(f.id, f.x, f.middle, torn, f.dead))
            link()
            if (torn) tear(f, chain, (if (lean >= 0) 1f else -1f) * 1.1f) else if (f.onWall && f.y > 2.5f) f.y -= 0.7f * share / sqrt(f.mass)
            if (f.dead && blessings.burstDamage > 0f) burst(f, chain)
        }
        for (h in hexes) if (!h.back && reach(path, h.x, h.y - 0.1f, h.y + 0.1f) < 0.75f) {
            h.back = true; hits++; link(); tell(Happening.HexCut(h.x, h.y))
        }
        // A good line pays part of itself back, so it leads into the next one.
        charges = min(blessings.maxCharges.toFloat(), charges + kills * blessings.chargePerKill)
        tell(Happening.Cut(path, hits, kills, echo))
    }

    /** The Herald does not fall to one cut. Both its arms have to let go, one soon after the other. */
    private fun cutHerald(f: Foe, path: List<Spot>, base: Float): Boolean {
        if (f.state == State.FALLING || f.state == State.DOWN) {
            if (reach(path, f.x, f.y + 0.5f, f.y + 2.5f) > CUT_REACH + 1.6f) return false
            hurt(f, base * 1.5f * comboMultiplier(combo)); link(); tell(Happening.Struck(f.id, f.x, f.y + 2f, false, f.dead)); return true
        }
        val body = reach(path, f.x, f.y + 0.8f, f.y + f.height * 0.9f) < CUT_REACH + 1.2f
        val hand = f.y + f.height * 0.93f
        val left = reach(path, f.x - ARM, hand - 1.1f, hand + 0.3f) < CUT_REACH + 0.5f
        val right = reach(path, f.x + ARM, hand - 1.1f, hand + 0.3f) < CUT_REACH + 0.5f
        if (!body && !left && !right) return false
        hurt(f, base * comboMultiplier(combo) * litBonus(f)); link()
        tell(Happening.Struck(f.id, f.x, f.y + f.height * 0.7f, false, f.dead))
        if (f.dead) { tear(f, chains, 0f); return true }
        for (side in 0..1) {
            if (!(if (side == 0) left else right)) continue
            val arm = if (side == 0) f.armLeft else f.armRight; if (arm <= 0f) continue
            val now = arm - 0.34f * muster.might
            if (side == 0) f.armLeft = now else f.armRight = now
            if (now > 0f) continue
            val both = f.armLeft <= 0f && f.armRight <= 0f
            f.open = ARM_WINDOW; tell(Happening.ArmCut(side == 0, both))
            if (both) tear(f, chains, 0f)
        }
        return true
    }

    /** A wave of moonlight down the whole wall: it kills little, but few keep their hold. */
    fun sweep(): Boolean {
        if (ember < sweepCost || won != null || choices.isNotEmpty()) return false
        ember -= sweepCost; val chain = loose(); tell(Happening.Sweep)
        for (f in foes.toList()) if (f.onWall && !f.dead) {
            hurt(f, 18f * muster.might); f.grip -= 2.4f
            if (f.kind != Kind.HERALD && (f.dead || f.grip <= 0f)) tear(f, chain, 0f)
        }
        return true
    }

    /** For a while the watchtowers strike three times as hard at elites, and those hold on half as well. */
    fun mark(): Boolean {
        if (ember < markCost || won != null || choices.isNotEmpty() || foes.none { it.kind.elite && it.onWall }) return false
        ember -= markCost; mark = 8f; tell(Happening.Mark); return true
    }

    fun choose(b: Blessing) {
        if (b !in choices) return
        blessings.add(b); taken++; choices = emptyList(); charges = blessings.maxCharges.toFloat()
        tillEclipse = min(tillEclipse, eclipseNeeds)
    }

    // ---- what a hit does -----------------------------------------------------------------------------------------

    private fun hurt(f: Foe, damage: Float) { if (!f.dead) { f.hp -= damage; f.sinceHit = 0f } }

    private fun link() {
        combo++; comboLeft = COMBO_SECONDS; bestCombo = max(bestCombo, combo)
        if (--tillEclipse <= 0) { eclipses++; tillEclipse = eclipseNeeds; eclipse() }
    }

    /** The moon is fully dark: its light falls on the whole wall at once. */
    private fun eclipse() {
        tell(Happening.Eclipse(combo)); val chain = loose()
        core = min(coreMax, core + blessings.coreHealPerEclipse)
        for (f in foes.toList()) if (f.onWall && !f.dead) {
            hurt(f, 38f * muster.might); f.grip -= 1.6f
            if (f.dead || f.grip <= 0f && f.kind != Kind.HERALD) tear(f, chain, 0f)
        }
    }

    private fun loose(): Int { chains++; links[chains] = 0; unearned += chains; return chains }

    private fun tear(f: Foe, chain: Int, push: Float) {
        if (f.state == State.FALLING) return
        if (chain !in unearned) { val n = (felled[chain] ?: 0) + 1; felled[chain] = n; bestFall = max(bestFall, n) }
        f.state = State.FALLING; f.clock = 0f; f.fellFrom = f.y; f.chain = chain; f.struck.clear(); f.struck += f.id
        f.vx = push / sqrt(f.mass) + (random.nextFloat() - 0.5f) * 0.6f; f.vy = 1.1f; f.vz = 1.5f; f.spin = (random.nextFloat() - 0.5f) * 9f / sqrt(f.mass)
    }

    /** The Herald breaks a little with every fall, more from higher up, so it cannot be held at the foot for ever. */
    private fun fallDamage(f: Foe, from: Float) =
        if (f.kind == Kind.HERALD) f.maxHp * (0.12f + 0.014f * from) else max(0f, from - 1.2f) * 5.5f * sqrt(muster.might) * blessings.fallForce

    /** Whether one cut now would be the end of it: torn loose at this height, it does not get up again. */
    fun doomed(f: Foe): Boolean {
        if (f.dead || !f.onWall || f.kind == Kind.HERALD) return false
        val lit = litBonus(f)
        return f.grip <= cutGrip(lit) && f.hp <= blessings.cutDamage * muster.might * comboMultiplier(combo) * lit + fallDamage(f, f.y)
    }

    private fun cutGrip(lit: Float) = sqrt(muster.might) * if (lit > 1f) 1.7f else 1f

    private fun burst(f: Foe, chain: Int) {
        tell(Happening.Burst(f.x, f.middle, blessings.burstRadius))
        for (o in foes.toList()) if (!o.dead && o.onWall && o.kind != Kind.HERALD && hypot(o.x - f.x, o.middle - f.middle) < blessings.burstRadius + o.halfWidth) {
            hurt(o, blessings.burstDamage); o.grip -= 0.8f
            if (o.dead || o.grip <= 0f) { link(); tear(o, chain, o.x - f.x) }
            if (o.dead) burst(o, chain)
        }
    }

    private fun litBonus(f: Foe): Float {
        var best = 1f
        for (w in works) if (w.type == BuildingType.EMBER_BRAZIER && w.standing && !w.dark && hypot(w.x - f.x, w.y - f.middle) < lightRadius(w)) best = max(best, 1.3f + 0.12f * w.level)
        return best
    }

    private fun bury(f: Foe) {
        f.state = State.GONE; slain++
        val worth = f.kind.type.emberReward
        ember = min(100f, ember + worth * 0.7f + if (litBonus(f) > 1f) 0.8f else 0f)
        if (f.champion) shards += 18 else if (random.nextFloat() < 0.22f + blessings.extraShardChance) shards++
        moonlight += if (f.champion) moonlightNeeded else worth
        tell(Happening.Slain(f.x, max(0f, f.y), f.kind, f.champion))
    }

    // ---- time ----------------------------------------------------------------------------------------------------

    fun step(dt: Float = STEP) {
        if (won != null || choices.isNotEmpty()) return
        time += dt
        while (next < wave.size && wave[next].at <= time) arrive(wave[next++])
        charges = min(blessings.maxCharges.toFloat(), charges + blessings.chargeRate * dt)
        if (comboLeft > 0f) { comboLeft -= dt; if (comboLeft <= 0f) combo = 0 }
        mark = max(0f, mark - dt); lantern = max(0f, lantern - dt)
        for (e in echoes) { e.wait -= dt; if (e.wait <= 0f) slash(e.path, blessings.echo, echo = true) }
        echoes.removeAll { it.wait <= 0f }

        for (w in works) { w.rooted = max(0f, w.rooted - dt); w.sinceHit += dt; w.sinceShot += dt; w.dark = false }
        for (f in foes.toList()) if (f.state != State.GONE) move(f, dt)
        falls(dt); towers(dt); snares(); fly(dt); bell()
        works.removeAll { it.spent || it.hp <= 0f }
        foes.removeAll { it.state == State.GONE }

        if (time > dawnAt) for (f in foes) if (f.kind != Kind.HERALD && !f.dead && f.onWall) { f.hp = 0f; tear(f, loose(), 0f) } else if (f.kind != Kind.HERALD && f.state == State.COMING) { f.hp = 0f; f.state = State.DOWN; f.clock = 0f }
        if (core <= 0) { won = false; tell(Happening.Over(false)); return }
        if (moonlight >= moonlightNeeded) offer()
        if (next >= wave.size && foes.none { !it.dead } && foes.isEmpty() && choices.isEmpty()) { won = true; tell(Happening.Over(true)) }
    }

    private fun offer() {
        val options = blessings.roll(random); moonlight -= moonlightNeeded
        if (options.isEmpty()) { taken++; return }
        choices = options; tell(Happening.BlessingReady)
    }

    private fun arrive(a: Arrival) {
        val role = (if (a.champion) 4.5f else 1f) * if (a.kind == Kind.HERALD) 2.6f else 1f
        val hp = a.kind.type.maxHp * Waves.healthScale(night, muster.tier) * role
        val climb = a.kind.climb * Waves.climbScale(night, muster.tier) * (if (a.champion) 0.85f else 1f) * if ("hungry_walls" in muster.pacts) 1.15f else 1f
        val f = Foe(++ids, a.kind, a.champion, a.lane, Wall.laneX(a.lane) + a.offset, hp, climb, Waves.holdScale(night, muster.tier))
        f.z = if (a.kind == Kind.HERALD) 9f else 5.5f + random.nextFloat() * 1.5f
        f.work = random.nextFloat()
        foes += f
        if (a.champion || a.kind == Kind.HERALD) tell(Happening.Arrives(a.kind, a.champion))
    }

    private fun move(f: Foe, dt: Float) {
        f.clock += dt; f.sinceHit += dt; f.frozen = max(0f, f.frozen - dt); f.stunned = max(0f, f.stunned - dt)
        if (f.state == State.FALLING) return
        if (f.state == State.DOWN) {
            if (f.dead) { if (f.clock > 0.5f) bury(f); return }
            if (f.clock > if (f.kind == Kind.HERALD) 4.5f else 1.3f) { f.state = State.COMING; f.z = 0.9f; f.clock = 0f; f.grip = f.maxGrip; f.armLeft = 1f; f.armRight = 1f; f.open = 0f }
            return
        }
        if (f.dead) { tear(f, loose(), 0f); return }
        f.grip = min(f.maxGrip * if (mark > 0f && f.kind.elite) 0.5f else 1f, f.grip + dt * 0.35f)
        if (f.frozen > 0f || f.stunned > 0f) return
        when (f.state) {
            State.COMING -> { f.z -= f.climb * 1.5f * dt; if (f.z <= 0f) { f.z = 0f; f.state = State.CLIMBING; f.clock = 0f } }
            State.OVER -> if (f.clock > 0.7f) strikeCore(f)
            else -> climb(f, dt)
        }
    }

    private fun climb(f: Foe, dt: Float) {
        if (f.kind == Kind.HERALD && herald(f, dt)) return
        if (f.kind == Kind.EATER) for (w in works) if (w.type == BuildingType.EMBER_BRAZIER && hypot(w.x - f.x, w.y - f.middle) < 2.6f) { w.dark = true; ember = max(0f, ember - dt * 0.8f) }
        if (f.kind == Kind.ARCHER && f.top > 7.5f && f.top < Wall.HEIGHT - 2f) { shoot(f, dt); return }
        if (f.leap > 0f) {
            f.leap -= dt; f.x += f.leapX * dt; f.y += f.climb * 1.7f * dt
            if (f.leap <= 0f) { f.lane = Wall.laneOf(f.x); f.homeX = f.x }
        } else {
            val thorn = thornAbove(f)
            if (thorn != null) {
                if (f.kind == Kind.RUNNER && sidestep(f)) return
                f.state = State.HELD; f.work += dt
                if (f.work >= 1.2f) {
                    f.work = 0f; val damage = f.kind.type.baseDamage * if (f.kind == Kind.BRUTE) 2.5f else 1f
                    strike(thorn, damage)
                    if (blessings.wallThorns > 0f) { hurt(f, blessings.wallThorns); if (f.dead) tear(f, loose(), 0f) }
                }
                return
            }
            if (f.state == State.HELD) { f.state = State.CLIMBING }
            if (f.kind == Kind.RUNNER && f.clock > 1.1f && random.nextFloat() < dt * 0.55f) jump(f)
            f.y += f.climb * crowd(f) * dt
            bash(f)
        }
        if (f.top >= Wall.HEIGHT + 0.5f) { f.state = State.OVER; f.clock = 0f }
    }

    /** Those right under another are slowed by it and edge sideways, so a crowd spreads instead of stacking up. */
    private fun crowd(f: Foe): Float {
        var slow = 1f; var push = 0f
        for (o in foes) {
            if (o === f || !o.onWall || o.dead) continue
            val dx = f.x - o.x; val dy = o.y - f.y; val wide = (f.halfWidth + o.halfWidth) * 0.92f
            if (abs(dx) >= wide || dy < -0.3f || dy > f.height * 0.8f) continue
            if (dy >= 0f) slow = min(slow, 0.35f + 0.65f * dy / (f.height * 0.8f))
            push += (if (dx == 0f) if (f.id % 2 == 0) 1f else -1f else if (dx > 0) 1f else -1f) * (1f - abs(dx) / wide)
        }
        val center = Wall.laneX(f.lane)
        f.x = (f.x + push.coerceIn(-1f, 1f) * 0.9f * STEP).coerceIn(center - Wall.BAY, center + Wall.BAY)
        return slow
    }

    private fun thornAbove(f: Foe): Work? = works.firstOrNull {
        it.type == BuildingType.THORN_WALL && it.standing && it.lane == f.lane && f.top > it.y - 0.55f && f.y < it.y - 0.3f && f.kind != Kind.HERALD
    }

    private fun sidestep(f: Foe): Boolean {
        val ways = listOf(f.lane.ordinal - 1, f.lane.ordinal + 1).filter { it in 0..2 }.map { PlayLane.entries[it] }
            .filter { l -> works.none { it.type == BuildingType.THORN_WALL && it.standing && it.lane == l && abs(it.y - f.top) < 2f } }
        if (ways.isEmpty()) return false
        hop(f, ways[random.nextInt(ways.size)]); return true
    }

    private fun jump(f: Foe) { val to = (f.lane.ordinal + if (random.nextBoolean()) 1 else -1); hop(f, if (to in 0..2) PlayLane.entries[to] else f.lane) }
    private fun hop(f: Foe, to: PlayLane) {
        f.leap = 0.55f; f.clock = 0f; val goal = Wall.laneX(to) + (random.nextFloat() - 0.5f) * Wall.BAY
        f.leapX = (goal - f.x) / 0.55f; f.state = State.CLIMBING
    }

    /** A husk strikes what it climbs past, once for each thing. */
    private fun bash(f: Foe) {
        for (i in works.indices) {
            val w = works[i]
            if (w.type == BuildingType.THORN_WALL || w.type == BuildingType.GRAVE_SNARE || !w.standing || w.lane != f.lane) continue
            val bit = 1 shl (w.lane.ordinal * 3 + w.slot.ordinal)
            if (f.bashed and bit == 0 && f.top > w.y && f.y < w.y) { f.bashed = f.bashed or bit; strike(w, f.kind.type.baseDamage * 1.5f) }
        }
    }

    private fun strike(w: Work, damage: Float) {
        if (!w.standing) return
        w.hp -= damage; w.sinceHit = 0f
        if (w.hp <= 0f) tell(Happening.WorkLost(w.key, w.type)) else tell(Happening.WorkHit(w.key, w.hp / w.maxHp))
    }

    private fun shoot(f: Foe, dt: Float) {
        f.state = State.SHOOTING; f.work += dt
        if (f.work < 2.6f) return
        f.work = 0f
        val goal = works.filter { it.standing && it.type != BuildingType.GRAVE_SNARE && it.lane == f.lane }.minByOrNull { abs(it.y - f.top) }
        val x1 = goal?.x ?: 0f; val y1 = goal?.y ?: (Wall.HEIGHT + 1.2f)
        hexes += Hex(f.id, f.x, f.top, x1, y1, goal?.key, 1.1f + hypot(x1 - f.x, y1 - f.top) * 0.14f); tell(Happening.HexDrawn(f.x, f.top))
    }

    /** True while the Herald hangs by one arm and does not climb. */
    private fun herald(f: Foe, dt: Float): Boolean {
        if (f.open > 0f) { f.open -= dt; if (f.open <= 0f) { f.armLeft = 1f; f.armRight = 1f }; return true }
        f.work += dt
        val wounded = f.hp < f.maxHp * 0.5f
        if (f.work > if (wounded) 4.2f else 5.8f) {
            f.work = 0f
            val towers = works.filter { it.standing && it.rooted <= 0f && (it.type == BuildingType.WATCHTOWER || it.type == BuildingType.MOONWELL) }
            val goal = towers.randomOrNull(random)
            hexes += Hex(f.id, f.x, f.y + f.height * 0.75f, goal?.x ?: 0f, goal?.y ?: (Wall.HEIGHT + 1.2f), goal?.key, 1.9f, rootsTower = goal != null); tell(Happening.HexDrawn(f.x, f.y + f.height * 0.75f))
            if (wounded) repeat(2) { i ->
                val r = Foe(++ids, Kind.RUNNER, false, f.lane, f.x + if (i == 0) -0.8f else 0.8f, Kind.RUNNER.type.maxHp * Waves.healthScale(night, muster.tier), Kind.RUNNER.climb, Waves.holdScale(night, muster.tier))
                r.state = State.CLIMBING; r.y = f.y + f.height * 0.5f; foes += r
            }
        }
        f.y += f.climb * (if (wounded) 1.25f else 1f) * dt
        if (f.top >= Wall.HEIGHT + 1f) { f.state = State.OVER; f.clock = 0f }
        return true
    }

    private fun strikeCore(f: Foe) {
        val damage = (f.kind.type.baseDamage + muster.tier / 3) * if (f.champion) 2 else 1
        hitCore(damage, f.x)
        if (f.kind == Kind.HERALD) { tear(f, loose(), 0f); f.grip = f.maxGrip } else { f.state = State.GONE }
    }

    private fun hitCore(damage: Int, x: Float) {
        core = max(0, core - damage); coreTouched = true; tell(Happening.CoreHit(x, damage))
        if (core in 1 until (coreMax * 0.3f).toInt() && !lanternUsed) {
            lanternUsed = true; lantern = 10f; tell(Happening.LastLantern); val chain = loose()
            for (o in foes.toList()) if (o.onWall) { hurt(o, 50f); o.grip -= 1.5f; if (o.kind != Kind.HERALD && (o.dead || o.grip <= 0f)) tear(o, chain, 0f) }
        }
    }

    // ---- falling -------------------------------------------------------------------------------------------------

    private fun falls(dt: Float) {
        for (f in foes.toList()) {
            if (f.state != State.FALLING) continue
            f.vy -= GRAVITY * dt; f.y += f.vy * dt; f.x = (f.x + f.vx * dt).coerceIn(-Wall.HALF_WIDTH, Wall.HALF_WIDTH); f.z = min(1.6f, f.z + f.vz * dt)
            if (f.vy < -1.5f) for (o in foes) {
                if (o.dead || !o.onWall || o.id in f.struck) continue
                if (abs(o.x - f.x) > (o.halfWidth + f.halfWidth) * 0.95f || f.y > o.top || f.y + f.height * 0.5f < o.y) continue
                f.struck += o.id; val speed = -f.vy; val force = f.mass * speed * blessings.fallForce
                hurt(o, force * 3.4f); o.grip -= force * 0.2f
                val n = (links[f.chain] ?: 0) + 1; links[f.chain] = n
                tell(Happening.Knock(o.x, o.top, n, f.mass)); if (f.chain !in unearned) link()
                f.vy *= f.mass / (f.mass + o.mass * 0.45f)
                if (o.kind != Kind.HERALD && (o.dead || o.grip <= 0f)) { tear(o, f.chain, (o.x - f.x) * 0.8f); o.vy = min(o.vy, f.vy * 0.5f); o.struck += f.id }
            }
            if (f.y <= 0f) land(f)
        }
    }

    private fun land(f: Foe) {
        val speed = -f.vy; val alive = !f.dead
        f.y = 0f; f.state = State.DOWN; f.clock = 0f; f.vx = 0f; f.vy = 0f; f.bashed = 0
        if (alive) hurt(f, fallDamage(f, f.fellFrom))
        tell(Happening.Landed(f.x, f.mass, speed, f.dead))
        val force = f.mass * speed * blessings.fallForce
        for (o in foes) if (o !== f && !o.dead && (o.state == State.COMING && o.z < 1.6f || o.onWall && o.y < 0.8f) && abs(o.x - f.x) < o.halfWidth + f.halfWidth + 0.15f) {
            hurt(o, force * 2.2f); if (o.state != State.COMING) tear(o, f.chain, 0f) else if (o.dead) { o.state = State.DOWN; o.clock = 0f }
            if (f.chain !in unearned) link()
        }
        // The Herald's fall shakes the whole wall.
        if (f.kind == Kind.HERALD) { val chain = loose(); for (o in foes.toList()) if (o.onWall) { o.grip -= 2f; if (o.grip <= 0f) { tear(o, chain, 0f) } } }
    }

    // ---- what was built ------------------------------------------------------------------------------------------

    private fun towers(dt: Float) {
        for (w in works) {
            if (w.type == BuildingType.THORN_WALL && "hungry_walls" in muster.pacts) w.hp = min(w.maxHp, w.hp + 5f * dt)
            if (w.type != BuildingType.WATCHTOWER || !w.standing || w.rooted > 0f) continue
            w.cooldown -= dt; if (w.cooldown > 0f) continue
            val range = TOWER_RANGE + muster.towerReach
            val target = foes.filter { it.onWall && !it.dead && hypot(it.x - w.x, it.middle - w.y) < range }
                .maxByOrNull { (if (mark > 0f && it.kind.elite) 100f else 0f) + it.top - abs(it.x - w.x) * 0.5f } ?: continue
            w.cooldown = blessings.towerReload(1.15f - 0.15f * w.level); w.sinceShot = 0f
            var damage = (8f + 8f * w.level) * (if ("blood_mortar" in muster.pacts) 1.35f else 1f) * if (mark > 0f && target.kind.elite) 3f else 1f
            bolt(target, damage); tell(Happening.Bolt(w.x, w.y + 1.1f, target.x, target.middle, false))
            var from = target; val hit = mutableSetOf(target.id)
            repeat(blessings.boltJumps) {
                val o = foes.filter { it.id !in hit && it.onWall && !it.dead && hypot(it.x - from.x, it.middle - from.middle) < 3.2f }.minByOrNull { hypot(it.x - from.x, it.middle - from.middle) } ?: return@repeat
                damage *= 0.6f; bolt(o, damage); tell(Happening.Bolt(from.x, from.middle, o.x, o.middle, true)); hit += o.id; from = o
            }
        }
    }

    private fun bolt(f: Foe, damage: Float) { hurt(f, damage); f.grip -= 0.2f; if (f.kind != Kind.HERALD && (f.dead || f.grip <= 0f) || f.dead) tear(f, loose(), 0f) }

    private fun snares() {
        for (w in works) {
            if (w.type != BuildingType.GRAVE_SNARE || !w.standing) continue
            val near = foes.filter { it.onWall && !it.dead && it.kind != Kind.HERALD && hypot(it.x - w.x, it.middle - w.y) < 1.5f }
            if (near.size < 3 && near.none { it.kind.elite || it.champion }) continue
            w.spent = true; tell(Happening.Snare(w.x, w.y, near.size))
            for (f in near) { hurt(f, 30f); f.stunned = max(f.stunned, 2.6f); f.x += (w.x - f.x) * 0.5f; if (f.dead) tear(f, loose(), 0f) }
        }
    }

    private fun bell() {
        if (bellUsed || works.none { it.type == BuildingType.BELL_SHRINE && it.standing }) return
        if (foes.none { it.onWall && !it.dead && it.top > Wall.HEIGHT - 0.9f }) return
        bellUsed = true; tell(Happening.BellRings); val chain = loose()
        for (f in foes.toList()) if (f.onWall && !f.dead && f.kind != Kind.HERALD) { f.grip -= 2.1f; f.stunned = max(f.stunned, 1.2f); if (f.grip <= 0f) tear(f, chain, 0f) }
    }

    private fun fly(dt: Float) {
        for (h in hexes) {
            h.t += (if (h.back) -2.6f else 1f) * dt / h.seconds
            if (h.back && h.t <= 0f) {
                val f = foes.firstOrNull { it.id == h.from && !it.dead && it.onWall } ?: continue
                hurt(f, 45f * muster.might); f.grip -= 2f; tell(Happening.HexHit(f.x, f.middle, false))
                if (f.dead || f.grip <= 0f && f.kind != Kind.HERALD) { link(); tear(f, loose(), 0f) }
            } else if (!h.back && h.t >= 1f) {
                val w = works.firstOrNull { it.key == h.target && it.standing }
                if (w != null && h.rootsTower) w.rooted = 7f else if (w != null) strike(w, 12f) else if (h.target == null) hitCore(if (foes.any { it.id == h.from && it.kind == Kind.HERALD }) 8 else 4, 0f)
                tell(Happening.HexHit(h.x1, h.y1, h.target == null))
            }
        }
        hexes.removeAll { it.t >= 1f || it.back && it.t <= 0f }
    }

    companion object {
        const val STEP = 1f / 60f
        const val CUT_REACH = 0.16f
        const val GRAVITY = 13f
        const val TOWER_RANGE = 4.2f
        const val COMBO_SECONDS = 1.9f
        const val ARM = 1.45f
        const val ARM_WINDOW = 3.2f
        fun lightRadius(w: Work) = 2.9f + 0.3f * w.level

        /** Shortest distance from the drawn [path] to the upright line at [x] between [y0] and [y1]. */
        fun reach(path: List<Spot>, x: Float, y0: Float, y1: Float): Float {
            if (path.size == 1) return hypot(path[0].x - x, max(0f, max(y0 - path[0].y, path[0].y - y1)))
            var best = Float.MAX_VALUE
            for (i in 1 until path.size) best = min(best, apart(path[i - 1], path[i], x, y0, y1))
            return best
        }

        private fun apart(a: Spot, b: Spot, x: Float, y0: Float, y1: Float): Float {
            // The two cross: no distance at all.
            if ((a.x - x) * (b.x - x) < 0f) { val y = a.y + (b.y - a.y) * (x - a.x) / (b.x - a.x); if (y in y0..y1) return 0f }
            fun toUpright(p: Spot) = hypot(p.x - x, max(0f, max(y0 - p.y, p.y - y1)))
            fun toLine(px: Float, py: Float): Float {
                val dx = b.x - a.x; val dy = b.y - a.y; val l = dx * dx + dy * dy
                val t = if (l == 0f) 0f else (((px - a.x) * dx + (py - a.y) * dy) / l).coerceIn(0f, 1f)
                return hypot(px - a.x - dx * t, py - a.y - dy * t)
            }
            return min(min(toUpright(a), toUpright(b)), min(toLine(x, y0), toLine(x, y1)))
        }

        fun trim(path: List<Spot>, length: Float): List<Spot> {
            val out = ArrayList<Spot>(); out += path[0]; var left = length
            for (i in 1 until path.size) {
                val a = path[i - 1]; val b = path[i]; val d = hypot(b.x - a.x, b.y - a.y)
                if (d <= left) { out += b; left -= d } else { val k = left / d; out += Spot(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k); break }
            }
            return out
        }
    }
}
