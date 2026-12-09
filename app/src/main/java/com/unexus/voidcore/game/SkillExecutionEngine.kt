package com.unexus.voidcore.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Phase 3 Zero-GC 40-Skill Execution Engine.
 * Owns 6 active skill slots, flat FloatArray(40) cooldown/duration timers,
 * and pre-allocated pools for Proximity Mines (32), Hologram Decoys (8),
 * Gravity Tethers (16), Chrono Bubbles (4), and Absorb Arcs (4).
 */
class SkillExecutionEngine {

    companion object {
        const val MAX_EQUIPPED_SKILLS = 6
        const val TOTAL_CATALOG_SKILLS = 40
        const val MAX_MINES = 32
        const val MAX_DECOYS = 8
        const val MAX_TETHERS = 16
        const val MAX_BUBBLES = 4
        const val MAX_ABSORB_ARCS = 4
    }

    class ProximityMineSlot(
        var active: Boolean = false,
        var x: Float = 0f,
        var y: Float = 0f,
        var armTimer: Float = 0f,
        var radius: Float = 95f,
        var damage: Float = 0f
    )

    class HologramDecoySlot(
        var active: Boolean = false,
        var x: Float = 0f,
        var y: Float = 0f,
        var life: Float = 0f,
        var maxLife: Float = 2.0f,
        var radius: Float = 145f,
        var damage: Float = 0f
    )

    class GravityTetherSlot(
        var active: Boolean = false,
        var x1: Float = 0f,
        var y1: Float = 0f,
        var x2: Float = 0f,
        var y2: Float = 0f,
        var enemyAId: Int = -1,
        var enemyBId: Int = -1,
        var life: Float = 0f,
        var maxLife: Float = 1.2f
    )

    class ChronoBubbleSlot(
        var active: Boolean = false,
        var x: Float = 0f,
        var y: Float = 0f,
        var radius: Float = 190f,
        var life: Float = 0f,
        var maxLife: Float = 2.5f
    )

    class AbsorbArcSlot(
        var active: Boolean = false,
        var angle: Float = 0f,
        var radius: Float = 140f,
        var life: Float = 0f,
        var maxLife: Float = 1.5f
    )

    val equippedSkills = arrayOfNulls<SkillDef>(MAX_EQUIPPED_SKILLS)
    var equippedCount: Int = 0
        private set

    val skillCooldowns = FloatArray(TOTAL_CATALOG_SKILLS)
    val skillTimers = FloatArray(TOTAL_CATALOG_SKILLS)
    val skillCounters = IntArray(TOTAL_CATALOG_SKILLS)

    val mines = Array(MAX_MINES) { ProximityMineSlot() }
    val decoys = Array(MAX_DECOYS) { HologramDecoySlot() }
    val tethers = Array(MAX_TETHERS) { GravityTetherSlot() }
    val bubbles = Array(MAX_BUBBLES) { ChronoBubbleSlot() }
    val absorbArcs = Array(MAX_ABSORB_ARCS) { AbsorbArcSlot() }

    var phaseMirrorReady: Boolean = false
    var deflectFlashTimer: Float = 0f
    var harvestCharge: Float = 0f
    var overchargeArmorMeltTimer: Float = 0f
    var soulBarrierCharges: Int = 0

    private var lastHitEnemyId: Int = -1
    private var lastHitEnemyX: Float = 0f
    private var lastHitEnemyY: Float = 0f
    private var lastHitPairTimer: Float = 0f
    private var recentKillStreak: Int = 0
    private var recentKillWindow: Float = 0f
    private var recentDamageTaken: Float = 0f
    private var recentDamageTimer: Float = 0f
    private var periodicAccum: Float = 0f
    private val rectBuf = RectF()

    fun reset() {
        for (i in equippedSkills.indices) equippedSkills[i] = null
        equippedCount = 0
        for (i in 0 until TOTAL_CATALOG_SKILLS) {
            skillCooldowns[i] = 0f
            skillTimers[i] = 0f
            skillCounters[i] = 0
        }
        for (i in mines.indices) mines[i].active = false
        for (i in decoys.indices) decoys[i].active = false
        for (i in tethers.indices) tethers[i].active = false
        for (i in bubbles.indices) bubbles[i].active = false
        for (i in absorbArcs.indices) absorbArcs[i].active = false

        phaseMirrorReady = false
        deflectFlashTimer = 0f
        harvestCharge = 0f
        overchargeArmorMeltTimer = 0f
        soulBarrierCharges = 0
        lastHitEnemyId = -1
        lastHitPairTimer = 0f
        recentKillStreak = 0
        recentKillWindow = 0f
        recentDamageTaken = 0f
        recentDamageTimer = 0f
        periodicAccum = 0f
    }

    fun equipSkill(def: SkillDef): Boolean {
        for (i in 0 until equippedCount) {
            if (equippedSkills[i]?.id == def.id) return false
        }
        if (equippedCount >= MAX_EQUIPPED_SKILLS) return false
        equippedSkills[equippedCount++] = def
        if (def.id == "SK33_PHASE_MIRROR") phaseMirrorReady = true
        return true
    }

    fun hasSkill(id: String): Boolean {
        for (i in 0 until equippedCount) {
            if (equippedSkills[i]?.id == id) return true
        }
        return false
    }

    fun populateEquippedIds(out: MutableSet<String>) {
        out.clear()
        for (i in 0 until equippedCount) {
            equippedSkills[i]?.let { out.add(it.id) }
        }
    }

    fun update(dt: Float, engine: GameEngine) {
        for (i in 0 until TOTAL_CATALOG_SKILLS) {
            if (skillCooldowns[i] > 0f) skillCooldowns[i] = max(0f, skillCooldowns[i] - dt)
            if (skillTimers[i] > 0f) skillTimers[i] = max(0f, skillTimers[i] - dt)
        }
        if (deflectFlashTimer > 0f) deflectFlashTimer = max(0f, deflectFlashTimer - dt)
        if (overchargeArmorMeltTimer > 0f) overchargeArmorMeltTimer = max(0f, overchargeArmorMeltTimer - dt)
        if (lastHitPairTimer > 0f) lastHitPairTimer = max(0f, lastHitPairTimer - dt)
        if (recentKillWindow > 0f) {
            recentKillWindow = max(0f, recentKillWindow - dt)
            if (recentKillWindow <= 0f) recentKillStreak = 0
        }
        if (recentDamageTimer > 0f) {
            recentDamageTimer = max(0f, recentDamageTimer - dt)
            if (recentDamageTimer <= 0f) recentDamageTaken = 0f
        }

        // Phase Mirror recharge
        if (hasSkill("SK33_PHASE_MIRROR") && !phaseMirrorReady) {
            val idx = SkillCatalog.indexOf("SK33_PHASE_MIRROR")
            if (idx >= 0 && skillCooldowns[idx] <= 0f) {
                phaseMirrorReady = true
            }
        }

        // Periodic tick every 0.25s
        periodicAccum += dt
        if (periodicAccum >= 0.25f) {
            periodicAccum = 0f
            onPeriodicTick(engine)
        }

        // Update Proximity Mines (32)
        for (i in mines.indices) {
            val m = mines[i]
            if (!m.active) continue
            if (m.armTimer > 0f) {
                m.armTimer -= dt
                continue
            }
            var triggered = false
            for (ei in engine.enemies.indices) {
                val e = engine.enemies[ei]
                if (!e.isDead && !e.isHijacked && hypot(e.x - m.x, e.y - m.y) <= 44f + e.radius) {
                    triggered = true
                    break
                }
            }
            if (triggered) {
                m.active = false
                engine.addParticle(Particle(m.x, m.y, 0f, 0f, m.radius, 0xFF00FF9C.toInt(), 0.28f, 0.28f, isRing = true))
                for (ei in engine.enemies.indices) {
                    val e = engine.enemies[ei]
                    if (!e.isDead && !e.isHijacked && hypot(e.x - m.x, e.y - m.y) <= m.radius + e.radius) {
                        engine.damageEnemy(e, m.damage, false, 0f, 0f, "لغم الجثث")
                    }
                }
            }
        }

        // Update Hologram Decoys (8)
        for (i in decoys.indices) {
            val d = decoys[i]
            if (!d.active) continue
            d.life -= dt
            for (ei in engine.enemies.indices) {
                val e = engine.enemies[ei]
                if (e.isDead || e.isHijacked || e.isBoss) continue
                val dist = hypot(d.x - e.x, d.y - e.y)
                if (dist in 20f..220f) {
                    e.x += ((d.x - e.x) / dist) * 55f * dt
                    e.y += ((d.y - e.y) / dist) * 55f * dt
                }
            }
            if (d.life <= 0f) {
                d.active = false
                engine.addParticle(Particle(d.x, d.y, 0f, 0f, d.radius, 0xFF00FF9C.toInt(), 0.30f, 0.30f, isRing = true))
                for (ei in engine.enemies.indices) {
                    val e = engine.enemies[ei]
                    if (!e.isDead && !e.isHijacked && hypot(e.x - d.x, e.y - d.y) <= d.radius + e.radius) {
                        engine.damageEnemy(e, d.damage, true, 0f, 0f, "طيف الخداع")
                    }
                }
            }
        }

        // Update Gravity Tethers (16) - Boss-safe pull
        for (i in tethers.indices) {
            val t = tethers[i]
            if (!t.active) continue
            t.life -= dt
            if (t.life <= 0f) {
                t.active = false
                continue
            }
            var ea: Enemy? = null
            var eb: Enemy? = null
            for (ei in engine.enemies.indices) {
                val e = engine.enemies[ei]
                if (e.isDead || e.isHijacked || e.isBoss) continue
                if (e.id == t.enemyAId) ea = e else if (e.id == t.enemyBId) eb = e
            }
            if (ea != null && eb != null) {
                t.x1 = ea.x; t.y1 = ea.y
                t.x2 = eb.x; t.y2 = eb.y
                val dx = eb.x - ea.x
                val dy = eb.y - ea.y
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                val pull = 120f * dt
                ea.x += (dx / dist) * pull
                ea.y += (dy / dist) * pull
                eb.x -= (dx / dist) * pull
                eb.y -= (dy / dist) * pull
            } else {
                t.active = false
            }
        }

        // Update Chrono Bubbles (4) - slow enemy bullets inside by 45%
        for (i in bubbles.indices) {
            val b = bubbles[i]
            if (!b.active) continue
            b.life -= dt
            b.x = engine.playerX
            b.y = engine.playerY
            if (b.life <= 0f) {
                b.active = false
                continue
            }
            for (bi in engine.enemyBullets.indices) {
                val eb = engine.enemyBullets[bi]
                if (hypot(eb.x - b.x, eb.y - b.y) <= b.radius) {
                    eb.x -= eb.vx * 0.45f * dt
                    eb.y -= eb.vy * 0.45f * dt
                }
            }
        }

        // Update Absorb Arcs (4) - delete red bullets in front of player
        for (i in absorbArcs.indices) {
            val a = absorbArcs[i]
            if (!a.active) continue
            a.life -= dt
            if (a.life <= 0f) {
                a.active = false
                continue
            }
            for (bi in engine.enemyBullets.indices.reversed()) {
                val eb = engine.enemyBullets[bi]
                if (hypot(eb.x - engine.playerX, eb.y - engine.playerY) <= a.radius) {
                    engine.enemyBullets.removeAt(bi)
                }
            }
        }
    }

    fun onDash(engine: GameEngine, startX: Float, startY: Float): Int {
        var count = 0
        for (i in 0 until equippedCount) {
            val sk = equippedSkills[i] ?: continue
            if (sk.trigger != SkillTrigger.ON_DASH) continue
            val idx = SkillCatalog.indexOf(sk.id)
            if (idx < 0 || skillCooldowns[idx] > 0f) continue
            skillCooldowns[idx] = sk.internalCooldown
            count++

            when (sk.id) {
                "SK01_DEFLECT_DASH" -> {
                    deflectFlashTimer = 0.25f
                    for (bi in engine.enemyBullets.indices.reversed()) {
                        val b = engine.enemyBullets[bi]
                        if (hypot(b.x - engine.playerX, b.y - engine.playerY) <= sk.paramA) {
                            val tgt = findNearestHostile(engine, b.x, b.y, 480f)
                            val ang = if (tgt != null) atan2(tgt.y - b.y, tgt.x - b.x) else atan2(-b.vy, -b.vx)
                            engine.projectiles.add(
                                Projectile(b.x, b.y, cos(ang) * 860f, sin(ang) * 860f, engine.damage * sk.paramB, 9f, 2, 0, true, color = 0xFF00E5FF.toInt(), weaponTag = sk.nameAr)
                            )
                            engine.enemyBullets.removeAt(bi)
                        }
                    }
                }
                "SK02_SLIPSTREAM_RIFT" -> {
                    for (ei in engine.enemies.indices) {
                        val e = engine.enemies[ei]
                        if (e.isDead || e.isHijacked || e.isBoss) continue
                        val d = hypot(e.x - startX, e.y - startY)
                        if (d in 1f..sk.paramA) {
                            e.x += ((startX - e.x) / d) * 65f
                            e.y += ((startY - e.y) / d) * 65f
                            engine.damageEnemy(e, engine.damage * sk.paramB, false, 0f, 0f, sk.nameAr)
                        }
                    }
                }
                "SK03_PLASMA_AFTERBURN" -> {
                    for (ei in engine.enemies.indices) {
                        val e = engine.enemies[ei]
                        if (e.isDead || e.isHijacked) continue
                        if (hypot(e.x - startX, e.y - startY) <= sk.paramA || hypot(e.x - engine.playerX, e.y - engine.playerY) <= sk.paramA) {
                            e.armorMeltTimer = max(e.armorMeltTimer, 2.5f)
                            e.armorMeltDps = max(e.armorMeltDps, engine.damage * 0.45f)
                            engine.damageEnemy(e, engine.damage * sk.paramB, false, 0f, 0f, sk.nameAr)
                        }
                    }
                }
                "SK04_ARC_BLINK_SURGE" -> {
                    engine.lightningArcs.add(LightningArc.twoPoint(startX, startY, engine.playerX, engine.playerY, color = 0xFF38BDF8.toInt()))
                    val tgt = findNearestHostile(engine, engine.playerX, engine.playerY, sk.paramA)
                    if (tgt != null) {
                        tgt.stunTimer = max(tgt.stunTimer, 0.35f)
                        engine.damageEnemy(tgt, engine.damage * sk.paramB, false, 0f, 0f, sk.nameAr)
                    }
                }
                "SK05_PHANTOM_AFTERIMAGE" -> {
                    val slot = allocDecoy()
                    if (slot != null) {
                        slot.active = true
                        slot.x = startX
                        slot.y = startY
                        slot.life = 2.0f
                        slot.maxLife = 2.0f
                        slot.radius = sk.paramA
                        slot.damage = engine.damage * sk.paramB
                    }
                }
                "SK06_CRYO_SLIDE" -> {
                    for (ei in engine.enemies.indices) {
                        val e = engine.enemies[ei]
                        if (e.isDead || e.isHijacked || e.isBoss) continue
                        if (hypot(e.x - engine.playerX, e.y - engine.playerY) <= sk.paramA) {
                            e.slowTimer = max(e.slowTimer, 2.8f)
                            engine.damageEnemy(e, engine.damage * sk.paramB, false, 0f, 0f, sk.nameAr)
                        }
                    }
                }
                "SK07_KINETIC_RAM" -> {
                    for (ei in engine.enemies.indices) {
                        val e = engine.enemies[ei]
                        if (e.isDead || e.isHijacked || e.isBoss) continue
                        val d = hypot(e.x - engine.playerX, e.y - engine.playerY)
                        if (d in 1f..sk.paramA) {
                            engine.damageEnemy(e, engine.damage * sk.paramB, false, ((e.x - engine.playerX) / d) * 280f, ((e.y - engine.playerY) / d) * 280f, sk.nameAr)
                        }
                    }
                }
                "SK08_PHASE_RELOAD" -> {
                    engine.fireCooldown = 0f
                }
            }
        }
        return count
    }

    fun onKill(engine: GameEngine, killed: Enemy): Int {
        var count = 0
        recentKillStreak++
        recentKillWindow = 4.0f
        for (i in 0 until equippedCount) {
            val sk = equippedSkills[i] ?: continue
            if (sk.trigger != SkillTrigger.ON_KILL) continue
            val idx = SkillCatalog.indexOf(sk.id)
            if (idx < 0 || skillCooldowns[idx] > 0f) continue
            skillCooldowns[idx] = sk.internalCooldown
            count++

            when (sk.id) {
                "SK09_CORPSE_MINELAYER" -> if (!killed.isBoss) {
                    val m = allocMine()
                    if (m != null) {
                        m.active = true
                        m.x = killed.x
                        m.y = killed.y
                        m.armTimer = 0.25f
                        m.radius = sk.paramA
                        m.damage = engine.damage * sk.paramB
                    }
                }
                "SK10_CHAIN_EXECUTION" -> {
                    val next = findLowestHpHostile(engine, killed.x, killed.y, sk.paramA, killed.id)
                    if (next != null) {
                        engine.lightningArcs.add(LightningArc.twoPoint(killed.x, killed.y, next.x, next.y, color = 0xFF38BDF8.toInt()))
                        engine.damageEnemy(next, engine.damage * sk.paramB, false, 0f, 0f, sk.nameAr)
                    }
                }
                "SK11_VOID_IMPLOSION" -> {
                    skillCounters[idx]++
                    if (skillCounters[idx] >= 3) {
                        skillCounters[idx] = 0
                        for (ei in engine.enemies.indices) {
                            val e = engine.enemies[ei]
                            if (e.isDead || e.isHijacked || e.isBoss) continue
                            val d = hypot(e.x - killed.x, e.y - killed.y)
                            if (d in 1f..sk.paramA) {
                                e.x += ((killed.x - e.x) / d) * 55f
                                e.y += ((killed.y - e.y) / d) * 55f
                                engine.damageEnemy(e, engine.damage * sk.paramB, false, 0f, 0f, sk.nameAr)
                            }
                        }
                    }
                }
                "SK12_PLASMA_BLOOM" -> if (killed.armorMeltTimer > 0f) {
                    for (k in 0 until 4) {
                        val a = k * (PI.toFloat() * 0.5f)
                        engine.projectiles.add(Projectile(killed.x, killed.y, cos(a) * 620f, sin(a) * 620f, engine.damage * sk.paramB, 7f, 0, 0, false, color = 0xFF00E5FF.toInt(), weaponTag = sk.nameAr))
                    }
                }
                "SK13_SHRAPNEL_BURST" -> {
                    for (k in 0 until 5) {
                        val a = k * (PI.toFloat() * 0.4f)
                        engine.projectiles.add(Projectile(killed.x, killed.y, cos(a) * 700f, sin(a) * 700f, engine.damage * sk.paramB, 6f, 0, 1, false, color = 0xFFD8ECFF.toInt(), weaponTag = sk.nameAr))
                    }
                }
                "SK14_MAGNETIC_SIPHON" -> {
                    for (pi in engine.pickups.indices) {
                        val pk = engine.pickups[pi]
                        if (hypot(pk.x - engine.playerX, pk.y - engine.playerY) <= sk.paramA) pk.magnetized = true
                    }
                }
                "SK15_OVERCLOCK_KILLSTREAM" -> if (recentKillStreak >= 5) {
                    recentKillStreak = 0
                    engine.triggerHyperOverdrive(sk.paramA)
                }
                "SK16_SOUL_SHIELD_SLIVER" -> {
                    skillCounters[idx]++
                    if (killed.isElite || skillCounters[idx] >= 8) {
                        skillCounters[idx] = 0
                        soulBarrierCharges = min(2, soulBarrierCharges + 1)
                    }
                }
            }
        }
        return count
    }

    fun onHit(engine: GameEngine, target: Enemy): Int {
        if (target.isDead || target.isHijacked) return 0
        var count = 0
        if (overchargeArmorMeltTimer > 0f) {
            target.armorMeltTimer = max(target.armorMeltTimer, 2.0f)
            target.armorMeltDps = max(target.armorMeltDps, engine.damage * 0.35f)
        }
        for (i in 0 until equippedCount) {
            val sk = equippedSkills[i] ?: continue
            if (sk.trigger != SkillTrigger.ON_HIT) continue
            val idx = SkillCatalog.indexOf(sk.id)
            if (idx < 0 || skillCooldowns[idx] > 0f) continue
            skillCooldowns[idx] = sk.internalCooldown
            count++

            when (sk.id) {
                "SK18_ARMOR_SHATTER" -> {
                    skillCounters[idx]++
                    if (skillCounters[idx] >= 5) {
                        skillCounters[idx] = 0
                        target.armorMeltTimer = max(target.armorMeltTimer, 3.0f)
                        engine.addParticle(Particle(target.x, target.y, 0f, 0f, 105f, 0xFF00E5FF.toInt(), 0.25f, 0.25f, isRing = true))
                    }
                }
                "SK19_STATIC_ARC_PROCS" -> {
                    skillCounters[idx]++
                    if (skillCounters[idx] >= 4) {
                        skillCounters[idx] = 0
                        val next = findLowestHpHostile(engine, target.x, target.y, 240f, target.id)
                        if (next != null) {
                            next.stunTimer = max(next.stunTimer, 0.2f)
                            engine.lightningArcs.add(LightningArc.twoPoint(target.x, target.y, next.x, next.y, color = 0xFF38BDF8.toInt()))
                        }
                    }
                }
                "SK20_PHASE_MARK_DETONATOR" -> {
                    if (target.isMarked) {
                        target.isMarked = false
                        engine.addParticle(Particle(target.x, target.y, 0f, 0f, sk.paramA, 0xFFC832FF.toInt(), 0.26f, 0.26f, isRing = true))
                    } else {
                        target.isMarked = true
                    }
                }
                "SK21_CRYO_BRITTLE" -> if (target.slowTimer > 0f) {
                    for (k in -1..1) {
                        val a = atan2(target.y - engine.playerY, target.x - engine.playerX) + k * 0.3f
                        engine.projectiles.add(Projectile(target.x, target.y, cos(a) * 680f, sin(a) * 680f, engine.damage * sk.paramB, 6f, 2, 0, false, color = 0xFF6EE7B7.toInt(), weaponTag = sk.nameAr))
                    }
                }
                "SK22_GRAVITY_TETHER" -> if (!target.isBoss) {
                    if (lastHitEnemyId != -1 && lastHitEnemyId != target.id && lastHitPairTimer > 0f) {
                        val t = allocTether()
                        if (t != null) {
                            t.active = true
                            t.enemyAId = lastHitEnemyId
                            t.enemyBId = target.id
                            t.x1 = lastHitEnemyX; t.y1 = lastHitEnemyY
                            t.x2 = target.x; t.y2 = target.y
                            t.life = 1.2f; t.maxLife = 1.2f
                        }
                        lastHitEnemyId = -1
                    } else {
                        lastHitEnemyId = target.id
                        lastHitEnemyX = target.x
                        lastHitEnemyY = target.y
                        lastHitPairTimer = 0.60f
                    }
                }
                "SK23_EMP_INTERRUPTER" -> if (!target.isBoss) {
                    target.shootCooldown = max(target.shootCooldown, sk.paramA)
                }
                "SK24_MERCY_THRESHOLD" -> {
                    // Boss Safety Guard: NEVER instant-execute Giant Bosses!
                    if (!target.isBoss && target.hp > 0f && target.hp <= target.maxHp * sk.paramA) {
                        target.hp = 0f
                    }
                }
            }
        }
        return count
    }

    fun onPeriodicTick(engine: GameEngine): Int {
        var count = 0
        for (i in 0 until equippedCount) {
            val sk = equippedSkills[i] ?: continue
            if (sk.trigger != SkillTrigger.PERIODIC_AURA) continue
            val idx = SkillCatalog.indexOf(sk.id)
            if (idx < 0 || skillCooldowns[idx] > 0f) continue
            skillCooldowns[idx] = sk.internalCooldown
            count++

            when (sk.id) {
                "SK25_ORBITAL_INTERCEPTOR" -> {
                    var bestIdx = -1
                    var bestD = sk.paramA
                    for (bi in engine.enemyBullets.indices) {
                        val b = engine.enemyBullets[bi]
                        val d = hypot(b.x - engine.playerX, b.y - engine.playerY)
                        if (d < bestD) {
                            bestD = d
                            bestIdx = bi
                        }
                    }
                    if (bestIdx >= 0) {
                        val b = engine.enemyBullets.removeAt(bestIdx)
                        engine.railBeams.add(RailBeam(engine.playerX, engine.playerY, b.x, b.y, 0.14f, 0xFFD8ECFF.toInt()))
                    }
                }
                "SK27_TESLA_COIL_AURA" -> {
                    var zapped = 0
                    for (ei in engine.enemies.indices) {
                        val e = engine.enemies[ei]
                        if (e.isDead || e.isHijacked) continue
                        if (hypot(e.x - engine.playerX, e.y - engine.playerY) <= sk.paramA) {
                            engine.lightningArcs.add(LightningArc.twoPoint(engine.playerX, engine.playerY, e.x, e.y, color = 0xFF38BDF8.toInt()))
                            engine.damageEnemy(e, engine.damage * sk.paramB, false, 0f, 0f, sk.nameAr)
                            zapped++
                            if (zapped >= 3) break
                        }
                    }
                }
                "SK28_CHRONO_BUBBLE" -> {
                    val b = allocBubble()
                    if (b != null) {
                        b.active = true
                        b.x = engine.playerX
                        b.y = engine.playerY
                        b.radius = sk.paramA
                        b.life = sk.paramB
                        b.maxLife = sk.paramB
                    }
                }
                "SK29_VOID_GRAVITY_PULSE" -> {
                    engine.addParticle(Particle(engine.playerX, engine.playerY, 0f, 0f, sk.paramA, 0xFFC832FF.toInt(), 0.28f, 0.28f, isRing = true))
                    for (ei in engine.enemies.indices) {
                        val e = engine.enemies[ei]
                        if (e.isDead || e.isHijacked || e.isBoss) continue // Boss Safety Guard
                        val d = hypot(e.x - engine.playerX, e.y - engine.playerY)
                        if (d in 1f..sk.paramA) {
                            e.x += ((engine.playerX - e.x) / d) * 44f
                            e.y += ((engine.playerY - e.y) / d) * 44f
                            engine.damageEnemy(e, engine.damage * sk.paramB, false, 0f, 0f, sk.nameAr)
                        }
                    }
                }
                "SK30_PRISM_DRONE_ESCORT" -> {
                    val ex = engine.playerX + cos(engine.playerAngle) * sk.paramA
                    val ey = engine.playerY + sin(engine.playerAngle) * sk.paramA
                    engine.railBeams.add(RailBeam(engine.playerX, engine.playerY, ex, ey, 0.18f, 0xFF00E5FF.toInt()))
                }
                "SK32_RAIL_BEACON_DROP" -> {
                    val tgt = findHighestHpHostile(engine, engine.playerX, engine.playerY, 540f)
                    if (tgt != null) {
                        engine.addParticle(Particle(tgt.x, tgt.y, 0f, 0f, sk.paramA, 0xFFD8ECFF.toInt(), 0.28f, 0.28f, isRing = true))
                        engine.damageEnemy(tgt, engine.damage * sk.paramB, true, 0f, 0f, sk.nameAr)
                    }
                }
            }
        }
        return count
    }

    fun onDamageOrShield(engine: GameEngine, damageAmount: Float): Int {
        var count = 0
        recentDamageTaken += damageAmount
        recentDamageTimer = 1.5f
        for (i in 0 until equippedCount) {
            val sk = equippedSkills[i] ?: continue
            if (sk.trigger != SkillTrigger.ON_DAMAGE_OR_SHIELD) continue
            val idx = SkillCatalog.indexOf(sk.id)
            if (idx < 0 || skillCooldowns[idx] > 0f) continue
            skillCooldowns[idx] = sk.internalCooldown
            count++

            when (sk.id) {
                "SK33_PHASE_MIRROR" -> if (phaseMirrorReady) {
                    phaseMirrorReady = false
                    for (bi in engine.enemyBullets.indices.reversed()) {
                        val b = engine.enemyBullets[bi]
                        if (hypot(b.x - engine.playerX, b.y - engine.playerY) <= sk.paramA) {
                            engine.addPickup(Pickup(b.x, b.y, isGold = false, value = 10))
                            engine.enemyBullets.removeAt(bi)
                        }
                    }
                }
                "SK34_AEGIS_COUNTER_NOVA" -> {
                    engine.addParticle(Particle(engine.playerX, engine.playerY, 0f, 0f, sk.paramA, 0xFFD8ECFF.toInt(), 0.30f, 0.30f, isRing = true))
                    for (ei in engine.enemies.indices) {
                        val e = engine.enemies[ei]
                        if (e.isDead || e.isHijacked || e.isBoss) continue
                        val d = hypot(e.x - engine.playerX, e.y - engine.playerY)
                        if (d in 1f..sk.paramA) {
                            e.x += ((e.x - engine.playerX) / d) * 110f
                            e.y += ((e.y - engine.playerY) / d) * 110f
                        }
                    }
                }
                "SK35_TEMPEST_RETALIATION" -> {
                    var hits = 0
                    for (ei in engine.enemies.indices) {
                        val e = engine.enemies[ei]
                        if (e.isDead || e.isHijacked) continue
                        if (hypot(e.x - engine.playerX, e.y - engine.playerY) <= sk.paramA) {
                            e.stunTimer = max(e.stunTimer, 0.35f)
                            engine.lightningArcs.add(LightningArc.twoPoint(engine.playerX, engine.playerY, e.x, e.y, color = 0xFF38BDF8.toInt()))
                            engine.damageEnemy(e, engine.damage * sk.paramB, false, 0f, 0f, sk.nameAr)
                            hits++
                            if (hits >= 3) break
                        }
                    }
                }
                "SK36_EMERGENCY_PHASE_SHIFT" -> if (engine.hp < engine.maxHp * sk.paramB) {
                    val away = engine.playerAngle + PI.toFloat()
                    engine.playerX = (engine.playerX + cos(away) * sk.paramA).coerceIn(-1140f, 1140f)
                    engine.playerY = (engine.playerY + sin(away) * sk.paramA).coerceIn(-1140f, 1140f)
                }
                "SK37_PLASMA_BARRIER_VENT" -> {
                    for (ei in engine.enemies.indices) {
                        val e = engine.enemies[ei]
                        if (!e.isDead && !e.isHijacked && hypot(e.x - engine.playerX, e.y - engine.playerY) <= sk.paramA) {
                            e.armorMeltTimer = max(e.armorMeltTimer, 2.5f)
                            engine.damageEnemy(e, engine.damage * sk.paramB, false, 0f, 0f, sk.nameAr)
                        }
                    }
                }
                "SK38_CHRONO_REWIND_GUARD" -> if (recentDamageTaken > 0f) {
                    engine.hp = min(engine.maxHp, engine.hp + recentDamageTaken * sk.paramA)
                    recentDamageTaken = 0f
                }
                "SK39_VOID_ABSORB_VORTEX" -> {
                    val a = allocAbsorbArc()
                    if (a != null) {
                        a.active = true
                        a.angle = engine.playerAngle
                        a.radius = sk.paramB
                        a.life = sk.paramA
                        a.maxLife = sk.paramA
                    }
                }
                "SK40_PLASMA_OVERLOAD" -> {
                    overchargeArmorMeltTimer = max(overchargeArmorMeltTimer, sk.paramA)
                }
            }
        }
        return count
    }

    fun onXpCollected(engine: GameEngine, amount: Int) {
        if (!hasSkill("SK26_OVERCLOCK_HARVEST")) return
        harvestCharge += amount * 4f
        if (harvestCharge >= 100f) {
            harvestCharge = 0f
            engine.triggerHyperOverdrive(3.0f)
        }
    }

    fun onSupportActivated(engine: GameEngine) {
        if (!hasSkill("SK31_SYNERGY_OVERDRIVE")) return
        engine.triggerHyperOverdrive(2.0f)
        engine.addParticle(Particle(engine.playerX, engine.playerY, 0f, 0f, 220f, 0xFF22D3EE.toInt(), 0.28f, 0.28f, isRing = true))
    }

    /**
     * Cool-palette translucent rendering (<= 60% alpha) drawn strictly UNDER red enemy bullets.
     */
    fun renderWorld(canvas: Canvas, engine: GameEngine, fillPaint: Paint, strokePaint: Paint, path: Path) {
        // Chrono Bubbles
        for (i in bubbles.indices) {
            val b = bubbles[i]
            if (!b.active) continue
            val frac = (b.life / b.maxLife).coerceIn(0f, 1f)
            fillPaint.color = Color.argb((75f * frac).toInt().coerceIn(0, 140), 0, 255, 156)
            canvas.drawCircle(b.x, b.y, b.radius, fillPaint)
            strokePaint.color = Color.argb((140f * frac).toInt(), 110, 231, 183)
            strokePaint.strokeWidth = 2.4f
            canvas.drawCircle(b.x, b.y, b.radius, strokePaint)
        }

        // Phase Mirror Hex Barrier
        if (phaseMirrorReady) {
            path.reset()
            for (k in 0 until 6) {
                val a = (PI.toFloat() / 3f) * k
                val px = engine.playerX + cos(a) * 42f
                val py = engine.playerY + sin(a) * 42f
                if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            strokePaint.color = Color.argb(145, 200, 50, 255)
            strokePaint.strokeWidth = 2.6f
            canvas.drawPath(path, strokePaint)
        }

        // Hologram Decoys
        for (i in decoys.indices) {
            val d = decoys[i]
            if (!d.active) continue
            val frac = (d.life / d.maxLife).coerceIn(0f, 1f)
            fillPaint.color = Color.argb((110f * frac).toInt(), 0, 255, 156)
            canvas.drawCircle(d.x, d.y, 18f, fillPaint)
            strokePaint.color = 0xFFF4FAFF.toInt()
            strokePaint.strokeWidth = 2f
            canvas.drawCircle(d.x, d.y, 22f, strokePaint)
        }

        // Gravity Tethers
        for (i in tethers.indices) {
            val t = tethers[i]
            if (!t.active) continue
            strokePaint.color = Color.argb(150, 200, 50, 255)
            strokePaint.strokeWidth = 3f
            canvas.drawLine(t.x1, t.y1, t.x2, t.y2, strokePaint)
        }

        // Proximity Mines
        for (i in mines.indices) {
            val m = mines[i]
            if (!m.active) continue
            fillPaint.color = if (m.armTimer > 0f) 0x8838BDF8.toInt() else 0xAA00FF9C.toInt()
            canvas.drawCircle(m.x, m.y, 10f, fillPaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(m.x, m.y, 4f, fillPaint)
        }

        // Absorb Arcs
        for (i in absorbArcs.indices) {
            val a = absorbArcs[i]
            if (!a.active) continue
            rectBuf.set(engine.playerX - a.radius, engine.playerY - a.radius, engine.playerX + a.radius, engine.playerY + a.radius)
            strokePaint.color = Color.argb(145, 200, 50, 255)
            strokePaint.strokeWidth = 6f
            val deg = Math.toDegrees(a.angle.toDouble()).toFloat()
            canvas.drawArc(rectBuf, deg - 65f, 130f, false, strokePaint)
        }

        // Execution Diamonds (SK24_MERCY_THRESHOLD) on non-Boss <15% HP
        if (hasSkill("SK24_MERCY_THRESHOLD")) {
            for (ei in engine.enemies.indices) {
                val e = engine.enemies[ei]
                if (e.isDead || e.isHijacked || e.isBoss) continue
                if (e.hp > 0f && e.hp <= e.maxHp * 0.15f) {
                    val topY = e.y - e.radius - 14f
                    path.reset()
                    path.moveTo(e.x, topY - 7f)
                    path.lineTo(e.x + 7f, topY)
                    path.lineTo(e.x, topY + 7f)
                    path.lineTo(e.x - 7f, topY)
                    path.close()
                    fillPaint.color = 0xFF00E5FF.toInt()
                    canvas.drawPath(path, fillPaint)
                }
            }
        }
    }

    private fun findNearestHostile(engine: GameEngine, x: Float, y: Float, maxRange: Float): Enemy? {
        var best: Enemy? = null
        var bestD = maxRange
        for (ei in engine.enemies.indices) {
            val e = engine.enemies[ei]
            if (e.isDead || e.isHijacked) continue
            val d = hypot(e.x - x, e.y - y)
            if (d < bestD) {
                bestD = d
                best = e
            }
        }
        return best
    }

    private fun findLowestHpHostile(engine: GameEngine, x: Float, y: Float, maxRange: Float, excludeId: Int): Enemy? {
        var best: Enemy? = null
        var bestHp = Float.MAX_VALUE
        for (ei in engine.enemies.indices) {
            val e = engine.enemies[ei]
            if (e.isDead || e.isHijacked || e.id == excludeId) continue
            if (hypot(e.x - x, e.y - y) <= maxRange && e.hp < bestHp) {
                bestHp = e.hp
                best = e
            }
        }
        return best
    }

    private fun findHighestHpHostile(engine: GameEngine, x: Float, y: Float, maxRange: Float): Enemy? {
        var best: Enemy? = null
        var bestHp = -1f
        for (ei in engine.enemies.indices) {
            val e = engine.enemies[ei]
            if (e.isDead || e.isHijacked) continue
            if (hypot(e.x - x, e.y - y) <= maxRange && e.hp > bestHp) {
                bestHp = e.hp
                best = e
            }
        }
        return best
    }

    private fun allocMine(): ProximityMineSlot? {
        for (i in mines.indices) if (!mines[i].active) return mines[i]
        return mines[0]
    }

    private fun allocDecoy(): HologramDecoySlot? {
        for (i in decoys.indices) if (!decoys[i].active) return decoys[i]
        return decoys[0]
    }

    private fun allocTether(): GravityTetherSlot? {
        for (i in tethers.indices) if (!tethers[i].active) return tethers[i]
        return tethers[0]
    }

    private fun allocBubble(): ChronoBubbleSlot? {
        for (i in bubbles.indices) if (!bubbles[i].active) return bubbles[i]
        return bubbles[0]
    }

    private fun allocAbsorbArc(): AbsorbArcSlot? {
        for (i in absorbArcs.indices) if (!absorbArcs[i].active) return absorbArcs[i]
        return absorbArcs[0]
    }
}
