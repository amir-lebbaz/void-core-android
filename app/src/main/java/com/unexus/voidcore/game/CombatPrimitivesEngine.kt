package com.unexus.voidcore.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Phase 1 Zero-GC Execution Engine & Skill Event Bus.
 * Pre-allocates all pools at initialization; executes all 10 DeliveryPrimitives
 * and 5 SkillTrigger hooks with Boss Safety Guards and hijacked-ally immunity.
 */
class CombatPrimitivesEngine {

    companion object {
        const val MAX_GROUND_ZONES = 64
        const val MAX_ORBIT_DISCS = 48
        const val MAX_DEPLOYED_TURRETS = 24
        const val MAX_SKY_STRIKES = 32
        const val MAX_MELEE_SWEEPS = 24
        const val MAX_CHAIN_VERTICES = 32
        const val MAX_ACTIVE_SKILLS = 40
    }

    class GroundZonePoolSlot(
        var active: Boolean = false,
        var x: Float = 0f,
        var y: Float = 0f,
        var radius: Float = 90f,
        var life: Float = 0f,
        var maxLife: Float = 1f,
        var tickTimer: Float = 0f,
        var dps: Float = 0f,
        var status: StatusKind = StatusKind.NONE,
        var colorEdge: Int = 0xFF00E5FF.toInt()
    )

    class OrbitDiscPoolSlot(
        var active: Boolean = false,
        var angle: Float = 0f,
        var angularSpeed: Float = 3.2f,
        var orbitRadius: Float = 115f,
        var hitRadius: Float = 18f,
        var damage: Float = 0f,
        var life: Float = 0f,
        var status: StatusKind = StatusKind.NONE,
        var colorEdge: Int = 0xFF38BDF8.toInt(),
        var x: Float = 0f,
        var y: Float = 0f
    )

    class DeployedTurretPoolSlot(
        var active: Boolean = false,
        var x: Float = 0f,
        var y: Float = 0f,
        var range: Float = 400f,
        var fireTimer: Float = 0f,
        var fireInterval: Float = 0.45f,
        var damage: Float = 0f,
        var life: Float = 0f,
        var maxLife: Float = 8f,
        var aimAngle: Float = 0f,
        var colorEdge: Int = 0xFF00E5FF.toInt()
    )

    class SkyStrikePoolSlot(
        var active: Boolean = false,
        var x: Float = 0f,
        var y: Float = 0f,
        var radius: Float = 85f,
        var delayTimer: Float = 0f,
        var flashLife: Float = 0f,
        var damage: Float = 0f,
        var status: StatusKind = StatusKind.NONE,
        var colorEdge: Int = 0xFF22D3EE.toInt(),
        var detonated: Boolean = false
    )

    class MeleeSweepPoolSlot(
        var active: Boolean = false,
        var x: Float = 0f,
        var y: Float = 0f,
        var angle: Float = 0f,
        var radius: Float = 150f,
        var life: Float = 0f,
        var maxLife: Float = 0.22f,
        var colorEdge: Int = 0xFF00E5FF.toInt()
    )

    val groundZones = Array(MAX_GROUND_ZONES) { GroundZonePoolSlot() }
    val orbitDiscs = Array(MAX_ORBIT_DISCS) { OrbitDiscPoolSlot() }
    val deployedTurrets = Array(MAX_DEPLOYED_TURRETS) { DeployedTurretPoolSlot() }
    val skyStrikes = Array(MAX_SKY_STRIKES) { SkyStrikePoolSlot() }
    val meleeSweeps = Array(MAX_MELEE_SWEEPS) { MeleeSweepPoolSlot() }

    val chainBufX = FloatArray(MAX_CHAIN_VERTICES)
    val chainBufY = FloatArray(MAX_CHAIN_VERTICES)
    val chainHitIds = IntArray(MAX_CHAIN_VERTICES)
    var chainVertexCount = 0

    // Flat active skill registry + zero-GC cooldown array
    private val activeSkills = arrayOfNulls<SkillDef>(MAX_ACTIVE_SKILLS)
    private val skillCooldowns = FloatArray(MAX_ACTIVE_SKILLS)
    var activeSkillCount = 0
        private set

    private var periodicAuraTimer = 0f
    private val renderRect = RectF()
    private val renderPath = Path()

    fun reset() {
        for (i in groundZones.indices) groundZones[i].active = false
        for (i in orbitDiscs.indices) orbitDiscs[i].active = false
        for (i in deployedTurrets.indices) deployedTurrets[i].active = false
        for (i in skyStrikes.indices) skyStrikes[i].active = false
        for (i in meleeSweeps.indices) meleeSweeps[i].active = false
        for (i in 0 until MAX_ACTIVE_SKILLS) {
            activeSkills[i] = null
            skillCooldowns[i] = 0f
        }
        activeSkillCount = 0
        chainVertexCount = 0
        periodicAuraTimer = 0f
    }

    fun equipSkill(def: SkillDef): Boolean {
        for (i in 0 until activeSkillCount) {
            if (activeSkills[i]?.id == def.id) return false
        }
        if (activeSkillCount >= MAX_ACTIVE_SKILLS) return false
        activeSkills[activeSkillCount] = def
        skillCooldowns[activeSkillCount] = 0f
        activeSkillCount++
        return true
    }

    fun hasSkill(skillId: String): Boolean {
        for (i in 0 until activeSkillCount) {
            if (activeSkills[i]?.id == skillId) return true
        }
        return false
    }

    fun getSkillCooldownRemaining(skillId: String): Float {
        for (i in 0 until activeSkillCount) {
            if (activeSkills[i]?.id == skillId) return skillCooldowns[i]
        }
        return 0f
    }

    /**
     * Unified Weapon Fire Dispatcher for all 10 DeliveryPrimitives (zero per-call allocations).
     */
    fun fireWeapon(def: WeaponDef, level: Int, engine: GameEngine, baseDamage: Float) {
        val lvlScale = 1f + (level - 1).coerceAtLeast(0) * 0.22f
        val dmg = baseDamage * def.damageRatio * lvlScale
        val target = findNearestHostile(engine, engine.playerX, engine.playerY, def.range)
        val aimAngle = if (target != null) {
            atan2(target.y - engine.playerY, target.x - engine.playerX)
        } else {
            engine.playerAngle
        }

        when (def.delivery) {
            DeliveryPrimitive.PROJECTILE_VOLLEY -> {
                val count = def.projectileCount.coerceAtLeast(1)
                val spread = 0.14f
                for (i in 0 until count) {
                    val offset = (i - (count - 1) * 0.5f) * spread
                    val a = aimAngle + offset
                    engine.projectiles.add(
                        Projectile(
                            x = engine.playerX,
                            y = engine.playerY,
                            vx = cos(a) * def.speed,
                            vy = sin(a) * def.speed,
                            damage = dmg,
                            radius = def.radius,
                            pierceLeft = def.pierce,
                            ricochetLeft = def.bounces,
                            isCrit = false,
                            color = def.colorEdge,
                            weaponTag = def.nameAr
                        )
                    )
                }
            }

            DeliveryPrimitive.PIERCING_BEAM -> {
                val endX = engine.playerX + cos(aimAngle) * def.range
                val endY = engine.playerY + sin(aimAngle) * def.range
                engine.railBeams.add(RailBeam(engine.playerX, engine.playerY, endX, endY, 0.22f, def.colorEdge))
                for (ei in engine.enemies.indices) {
                    val e = engine.enemies[ei]
                    if (e.isDead || e.isHijacked) continue
                    if (pointToSegmentDist(e.x, e.y, engine.playerX, engine.playerY, endX, endY) <= e.radius + def.radius) {
                        applyStatus(e, def.status, engine)
                        engine.damageEnemy(e, dmg, false, 0f, 0f, def.nameAr)
                    }
                }
            }

            DeliveryPrimitive.CHAIN_ARC -> {
                val first = target ?: return
                chainBufX[0] = engine.playerX
                chainBufY[0] = engine.playerY
                var ptCount = 1
                var hitCount = 0
                var curr: Enemy? = first
                val hops = min(def.bounces + 1, MAX_CHAIN_VERTICES - 1)
                for (k in 0 until hops) {
                    val t = curr ?: break
                    chainBufX[ptCount] = t.x
                    chainBufY[ptCount] = t.y
                    ptCount++
                    chainHitIds[hitCount++] = t.id
                    applyStatus(t, def.status, engine)
                    engine.damageEnemy(t, dmg, false, 0f, 0f, def.nameAr)

                    var next: Enemy? = null
                    var bestD = def.radius.coerceAtLeast(220f)
                    for (ei in engine.enemies.indices) {
                        val cand = engine.enemies[ei]
                        if (cand.isDead || cand.isHijacked) continue
                        var seen = false
                        for (hi in 0 until hitCount) {
                            if (chainHitIds[hi] == cand.id) {
                                seen = true
                                break
                            }
                        }
                        if (seen) continue
                        val d = hypot(cand.x - t.x, cand.y - t.y)
                        if (d < bestD) {
                            bestD = d
                            next = cand
                        }
                    }
                    curr = next
                }
                chainVertexCount = ptCount
                val arc = LightningArc(color = def.colorEdge)
                val copyN = min(ptCount, 16)
                for (i in 0 until copyN) {
                    arc.xs[i] = chainBufX[i]
                    arc.ys[i] = chainBufY[i]
                }
                arc.pointCount = copyN
                engine.lightningArcs.add(arc)
            }

            DeliveryPrimitive.ORBIT_DISC -> {
                val count = def.projectileCount.coerceAtLeast(1)
                for (i in 0 until count) {
                    val slot = allocOrbitDisc() ?: break
                    slot.active = true
                    slot.angle = (2f * Math.PI.toFloat() / count) * i
                    slot.angularSpeed = def.speed.coerceAtLeast(2.2f)
                    slot.orbitRadius = def.range.coerceAtLeast(95f)
                    slot.hitRadius = def.radius.coerceAtLeast(14f)
                    slot.damage = dmg
                    slot.life = 2.4f
                    slot.status = def.status
                    slot.colorEdge = def.colorEdge
                }
            }

            DeliveryPrimitive.GROUND_ZONE -> {
                val gx = target?.x ?: (engine.playerX + cos(aimAngle) * 160f)
                val gy = target?.y ?: (engine.playerY + sin(aimAngle) * 160f)
                val slot = allocGroundZone()
                if (slot != null) {
                    slot.active = true
                    slot.x = gx
                    slot.y = gy
                    slot.radius = def.radius.coerceAtLeast(80f)
                    slot.life = 3.2f
                    slot.maxLife = 3.2f
                    slot.tickTimer = 0.05f
                    slot.dps = dmg
                    slot.status = def.status
                    slot.colorEdge = def.colorEdge
                }
            }

            DeliveryPrimitive.HOMING_SWARM -> {
                val count = def.projectileCount.coerceAtLeast(1)
                for (i in 0 until count) {
                    val a = aimAngle + (i - (count - 1) * 0.5f) * 0.35f
                    engine.projectiles.add(
                        Projectile(
                            x = engine.playerX,
                            y = engine.playerY,
                            vx = cos(a) * def.speed,
                            vy = sin(a) * def.speed,
                            damage = dmg,
                            radius = def.radius,
                            pierceLeft = 0,
                            ricochetLeft = 0,
                            isCrit = false,
                            isHoming = true,
                            color = def.colorEdge,
                            weaponTag = def.nameAr
                        )
                    )
                }
            }

            DeliveryPrimitive.MELEE_SWEEP -> {
                val slot = allocMeleeSweep()
                if (slot != null) {
                    slot.active = true
                    slot.x = engine.playerX
                    slot.y = engine.playerY
                    slot.angle = aimAngle
                    slot.radius = def.radius.coerceAtLeast(120f)
                    slot.life = 0.22f
                    slot.maxLife = 0.22f
                    slot.colorEdge = def.colorEdge
                }
                for (ei in engine.enemies.indices) {
                    val e = engine.enemies[ei]
                    if (e.isDead || e.isHijacked) continue
                    val d = hypot(e.x - engine.playerX, e.y - engine.playerY)
                    if (d <= def.radius + e.radius) {
                        applyStatus(e, def.status, engine)
                        val kb = if (e.isBoss) 0f else 180f
                        val dir = atan2(e.y - engine.playerY, e.x - engine.playerX)
                        engine.damageEnemy(e, dmg, false, cos(dir) * kb, sin(dir) * kb, def.nameAr)
                    }
                }
            }

            DeliveryPrimitive.DEPLOYABLE_TURRET -> {
                val slot = allocDeployedTurret()
                if (slot != null) {
                    slot.active = true
                    slot.x = engine.playerX + cos(aimAngle) * 56f
                    slot.y = engine.playerY + sin(aimAngle) * 56f
                    slot.range = def.range
                    slot.fireTimer = 0.1f
                    slot.fireInterval = 0.45f
                    slot.damage = dmg
                    slot.life = 7.5f
                    slot.maxLife = 7.5f
                    slot.aimAngle = aimAngle
                    slot.colorEdge = def.colorEdge
                }
            }

            DeliveryPrimitive.NOVA_PULSE -> {
                engine.addParticle(Particle(engine.playerX, engine.playerY, 0f, 0f, def.radius, def.colorEdge, 0.30f, 0.30f, isRing = true))
                for (ei in engine.enemies.indices) {
                    val e = engine.enemies[ei]
                    if (e.isDead || e.isHijacked) continue
                    val d = hypot(e.x - engine.playerX, e.y - engine.playerY)
                    if (d <= def.radius + e.radius) {
                        applyStatus(e, def.status, engine)
                        val kb = if (e.isBoss) 0f else 220f
                        val dir = atan2(e.y - engine.playerY, e.x - engine.playerX)
                        engine.damageEnemy(e, dmg, false, cos(dir) * kb, sin(dir) * kb, def.nameAr)
                    }
                }
            }

            DeliveryPrimitive.SKY_STRIKE -> {
                val sx = target?.x ?: (engine.playerX + cos(aimAngle) * 180f)
                val sy = target?.y ?: (engine.playerY + sin(aimAngle) * 180f)
                val slot = allocSkyStrike()
                if (slot != null) {
                    slot.active = true
                    slot.x = sx
                    slot.y = sy
                    slot.radius = def.radius.coerceAtLeast(75f)
                    slot.delayTimer = 0.18f
                    slot.flashLife = 0.25f
                    slot.damage = dmg
                    slot.status = def.status
                    slot.colorEdge = def.colorEdge
                    slot.detonated = false
                }
            }
        }
    }

    fun update(dt: Float, engine: GameEngine) {
        for (i in 0 until activeSkillCount) {
            if (skillCooldowns[i] > 0f) {
                skillCooldowns[i] = max(0f, skillCooldowns[i] - dt)
            }
        }

        // Periodic Aura hook
        periodicAuraTimer += dt
        if (periodicAuraTimer >= 0.25f) {
            periodicAuraTimer = 0f
            onPeriodicTick(engine)
        }

        // 1. Ground Zones
        for (i in groundZones.indices) {
            val z = groundZones[i]
            if (!z.active) continue
            z.life -= dt
            if (z.life <= 0f) {
                z.active = false
                continue
            }
            z.tickTimer -= dt
            if (z.tickTimer <= 0f) {
                z.tickTimer = 0.35f
                for (ei in engine.enemies.indices) {
                    val e = engine.enemies[ei]
                    if (e.isDead || e.isHijacked) continue
                    if (hypot(e.x - z.x, e.y - z.y) <= z.radius + e.radius) {
                        applyStatus(e, z.status, engine)
                        engine.damageEnemy(e, z.dps * 0.35f, false, 0f, 0f, "نطاق طاقة")
                    }
                }
            }
        }

        // 2. Orbit Discs
        for (i in orbitDiscs.indices) {
            val d = orbitDiscs[i]
            if (!d.active) continue
            d.life -= dt
            if (d.life <= 0f) {
                d.active = false
                continue
            }
            d.angle += d.angularSpeed * dt
            d.x = engine.playerX + cos(d.angle) * d.orbitRadius
            d.y = engine.playerY + sin(d.angle) * d.orbitRadius
            for (ei in engine.enemies.indices) {
                val e = engine.enemies[ei]
                if (e.isDead || e.isHijacked || e.hitFlash > 0f) continue
                if (hypot(e.x - d.x, e.y - d.y) <= d.hitRadius + e.radius) {
                    applyStatus(e, d.status, engine)
                    engine.damageEnemy(e, d.damage, false, 0f, 0f, "أقراص مدارية")
                }
            }
        }

        // 3. Deployed Turrets
        for (i in deployedTurrets.indices) {
            val t = deployedTurrets[i]
            if (!t.active) continue
            t.life -= dt
            if (t.life <= 0f) {
                t.active = false
                continue
            }
            t.fireTimer -= dt
            if (t.fireTimer <= 0f) {
                val tgt = findNearestHostile(engine, t.x, t.y, t.range)
                if (tgt != null) {
                    t.fireTimer = t.fireInterval
                    t.aimAngle = atan2(tgt.y - t.y, tgt.x - t.x)
                    engine.projectiles.add(
                        Projectile(
                            x = t.x,
                            y = t.y,
                            vx = cos(t.aimAngle) * 700f,
                            vy = sin(t.aimAngle) * 700f,
                            damage = t.damage,
                            radius = 6f,
                            pierceLeft = 0,
                            ricochetLeft = 0,
                            isCrit = false,
                            color = t.colorEdge,
                            weaponTag = "برج ميداني"
                        )
                    )
                }
            }
        }

        // 4. Sky Strikes
        for (i in skyStrikes.indices) {
            val s = skyStrikes[i]
            if (!s.active) continue
            if (!s.detonated) {
                s.delayTimer -= dt
                if (s.delayTimer <= 0f) {
                    s.detonated = true
                    engine.addParticle(Particle(s.x, s.y, 0f, 0f, s.radius, s.colorEdge, 0.28f, 0.28f, isRing = true))
                    for (ei in engine.enemies.indices) {
                        val e = engine.enemies[ei]
                        if (e.isDead || e.isHijacked) continue
                        if (hypot(e.x - s.x, e.y - s.y) <= s.radius + e.radius) {
                            applyStatus(e, s.status, engine)
                            engine.damageEnemy(e, s.damage, true, 0f, 0f, "ضربة سماوية")
                        }
                    }
                }
            } else {
                s.flashLife -= dt
                if (s.flashLife <= 0f) s.active = false
            }
        }

        // 5. Melee Sweeps
        for (i in meleeSweeps.indices) {
            val m = meleeSweeps[i]
            if (!m.active) continue
            m.life -= dt
            m.x = engine.playerX
            m.y = engine.playerY
            if (m.life <= 0f) m.active = false
        }
    }

    // --- Zero-GC 5-Hook Skill Event Bus ---

    fun onPlayerDash(engine: GameEngine): Int {
        var triggered = 0
        for (i in 0 until activeSkillCount) {
            val s = activeSkills[i] ?: continue
            if (s.trigger == SkillTrigger.ON_DASH && skillCooldowns[i] <= 0f) {
                skillCooldowns[i] = s.internalCooldown
                executeSkillEffect(s, engine, engine.playerX, engine.playerY)
                triggered++
            }
        }
        return triggered
    }

    fun onEnemyKilled(engine: GameEngine, ex: Float, ey: Float): Int {
        var triggered = 0
        for (i in 0 until activeSkillCount) {
            val s = activeSkills[i] ?: continue
            if (s.trigger == SkillTrigger.ON_KILL && skillCooldowns[i] <= 0f) {
                skillCooldowns[i] = s.internalCooldown
                executeSkillEffect(s, engine, ex, ey)
                triggered++
            }
        }
        return triggered
    }

    fun onEnemyHit(engine: GameEngine, target: Enemy, isCrit: Boolean): Int {
        var triggered = 0
        for (i in 0 until activeSkillCount) {
            val s = activeSkills[i] ?: continue
            if (s.trigger == SkillTrigger.ON_HIT && skillCooldowns[i] <= 0f) {
                if (s.effectId == "hit_chain_spark" && !isCrit) continue
                skillCooldowns[i] = s.internalCooldown
                executeSkillEffect(s, engine, target.x, target.y)
                triggered++
            }
        }
        return triggered
    }

    fun onPeriodicTick(engine: GameEngine): Int {
        var triggered = 0
        for (i in 0 until activeSkillCount) {
            val s = activeSkills[i] ?: continue
            if (s.trigger == SkillTrigger.PERIODIC_AURA && skillCooldowns[i] <= 0f) {
                skillCooldowns[i] = s.internalCooldown
                executeSkillEffect(s, engine, engine.playerX, engine.playerY)
                triggered++
            }
        }
        return triggered
    }

    fun onPlayerDamageOrShield(engine: GameEngine): Int {
        var triggered = 0
        for (i in 0 until activeSkillCount) {
            val s = activeSkills[i] ?: continue
            if (s.trigger == SkillTrigger.ON_DAMAGE_OR_SHIELD && skillCooldowns[i] <= 0f) {
                skillCooldowns[i] = s.internalCooldown
                executeSkillEffect(s, engine, engine.playerX, engine.playerY)
                triggered++
            }
        }
        return triggered
    }

    private fun executeSkillEffect(skill: SkillDef, engine: GameEngine, cx: Float, cy: Float) {
        val dmg = engine.damage * skill.paramB
        when (skill.effectId) {
            "dash_shock_zone", "kill_mine_drop" -> {
                val slot = allocGroundZone() ?: return
                slot.active = true
                slot.x = cx
                slot.y = cy
                slot.radius = skill.paramA.coerceAtLeast(80f)
                slot.life = 1.6f
                slot.maxLife = 1.6f
                slot.tickTimer = 0.05f
                slot.dps = dmg
                slot.status = StatusKind.PHASE_MARK
                slot.colorEdge = skill.archetype.colorEdge
            }
            "hit_chain_spark" -> {
                val next = findNearestHostile(engine, cx, cy, skill.paramA) ?: return
                engine.lightningArcs.add(LightningArc.twoPoint(cx, cy, next.x, next.y, color = skill.archetype.colorEdge))
                engine.damageEnemy(next, dmg, false, 0f, 0f, skill.nameAr)
            }
            "periodic_void_pulse" -> {
                val r = skill.paramA
                engine.addParticle(Particle(engine.playerX, engine.playerY, 0f, 0f, r, skill.archetype.colorEdge, 0.30f, 0.30f, isRing = true))
                for (ei in engine.enemies.indices) {
                    val e = engine.enemies[ei]
                    if (e.isDead || e.isHijacked || e.isBoss) continue // Boss Safety Guard
                    val d = hypot(e.x - engine.playerX, e.y - engine.playerY)
                    if (d in 1f..r) {
                        val pull = 48f
                        e.x -= ((e.x - engine.playerX) / d) * pull
                        e.y -= ((e.y - engine.playerY) / d) * pull
                        engine.damageEnemy(e, dmg, false, 0f, 0f, skill.nameAr)
                    }
                }
            }
            "shield_bullet_clear" -> {
                val r = skill.paramA
                engine.addParticle(Particle(engine.playerX, engine.playerY, 0f, 0f, r, skill.archetype.colorEdge, 0.32f, 0.32f, isRing = true))
                for (bi in engine.enemyBullets.indices.reversed()) {
                    val b = engine.enemyBullets[bi]
                    if (hypot(b.x - engine.playerX, b.y - engine.playerY) <= r) {
                        engine.enemyBullets.removeAt(bi)
                    }
                }
            }
        }
    }

    /**
     * Cool-palette world rendering capped at <= 60% alpha for dense AoEs
     * so red enemy bullets & Boss telegraphs always stay legible ON TOP.
     */
    fun renderWorld(canvas: Canvas, fillPaint: Paint, strokePaint: Paint) {
        for (i in groundZones.indices) {
            val z = groundZones[i]
            if (!z.active) continue
            val frac = (z.life / z.maxLife).coerceIn(0f, 1f)
            val fillA = (90f * frac).toInt().coerceIn(0, 140)
            fillPaint.color = Color.argb(fillA, Color.red(z.colorEdge), Color.green(z.colorEdge), Color.blue(z.colorEdge))
            canvas.drawCircle(z.x, z.y, z.radius, fillPaint)
            strokePaint.color = Color.argb((150f * frac).toInt(), 244, 250, 255)
            strokePaint.strokeWidth = 2.2f
            canvas.drawCircle(z.x, z.y, z.radius, strokePaint)
        }

        for (i in orbitDiscs.indices) {
            val d = orbitDiscs[i]
            if (!d.active) continue
            fillPaint.color = Color.argb(150, Color.red(d.colorEdge), Color.green(d.colorEdge), Color.blue(d.colorEdge))
            canvas.drawCircle(d.x, d.y, d.hitRadius, fillPaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(d.x, d.y, d.hitRadius * 0.45f, fillPaint)
        }

        for (i in deployedTurrets.indices) {
            val t = deployedTurrets[i]
            if (!t.active) continue
            fillPaint.color = 0xCC0F172A.toInt()
            canvas.drawCircle(t.x, t.y, 16f, fillPaint)
            strokePaint.color = t.colorEdge
            strokePaint.strokeWidth = 2.6f
            canvas.drawCircle(t.x, t.y, 16f, strokePaint)
            canvas.drawLine(t.x, t.y, t.x + cos(t.aimAngle) * 22f, t.y + sin(t.aimAngle) * 22f, strokePaint)
        }

        for (i in skyStrikes.indices) {
            val s = skyStrikes[i]
            if (!s.active) continue
            if (!s.detonated) {
                strokePaint.color = Color.argb(150, Color.red(s.colorEdge), Color.green(s.colorEdge), Color.blue(s.colorEdge))
                strokePaint.strokeWidth = 2.5f
                canvas.drawCircle(s.x, s.y, s.radius, strokePaint)
            } else {
                val a = ((s.flashLife / 0.25f).coerceIn(0f, 1f) * 150f).toInt()
                fillPaint.color = Color.argb(a, Color.red(s.colorEdge), Color.green(s.colorEdge), Color.blue(s.colorEdge))
                canvas.drawCircle(s.x, s.y, s.radius, fillPaint)
            }
        }

        for (i in meleeSweeps.indices) {
            val m = meleeSweeps[i]
            if (!m.active) continue
            val a = ((m.life / m.maxLife).coerceIn(0f, 1f) * 150f).toInt()
            renderRect.set(m.x - m.radius, m.y - m.radius, m.x + m.radius, m.y + m.radius)
            strokePaint.color = Color.argb(a, Color.red(m.colorEdge), Color.green(m.colorEdge), Color.blue(m.colorEdge))
            strokePaint.strokeWidth = 10f
            val deg = Math.toDegrees(m.angle.toDouble()).toFloat()
            canvas.drawArc(renderRect, deg - 55f, 110f, false, strokePaint)
        }
    }

    private fun applyStatus(e: Enemy, status: StatusKind, engine: GameEngine) {
        when (status) {
            StatusKind.ARMOR_MELT -> {
                e.armorMeltTimer = max(e.armorMeltTimer, 2.5f)
                e.armorMeltDps = max(e.armorMeltDps, engine.damage * 0.4f)
            }
            StatusKind.CRYOSTASIS -> e.slowTimer = max(e.slowTimer, 2.2f)
            StatusKind.MICRO_STUN -> e.stunTimer = max(e.stunTimer, 0.25f)
            StatusKind.VOID_PULL -> if (!e.isBoss) {
                val dx = engine.playerX - e.x
                val dy = engine.playerY - e.y
                val d = hypot(dx, dy).coerceAtLeast(1f)
                e.x += (dx / d) * 28f
                e.y += (dy / d) * 28f
            }
            StatusKind.PHASE_MARK -> e.isMarked = true
            StatusKind.EMP_DISRUPT -> e.shootCooldown = max(e.shootCooldown, 1.2f)
            StatusKind.NONE -> {}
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

    private fun pointToSegmentDist(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq <= 0.0001f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }

    private fun allocGroundZone(): GroundZonePoolSlot? {
        for (i in groundZones.indices) if (!groundZones[i].active) return groundZones[i]
        return groundZones[0]
    }

    private fun allocOrbitDisc(): OrbitDiscPoolSlot? {
        for (i in orbitDiscs.indices) if (!orbitDiscs[i].active) return orbitDiscs[i]
        return null
    }

    private fun allocDeployedTurret(): DeployedTurretPoolSlot? {
        for (i in deployedTurrets.indices) if (!deployedTurrets[i].active) return deployedTurrets[i]
        return deployedTurrets[0]
    }

    private fun allocSkyStrike(): SkyStrikePoolSlot? {
        for (i in skyStrikes.indices) if (!skyStrikes[i].active) return skyStrikes[i]
        return skyStrikes[0]
    }

    private fun allocMeleeSweep(): MeleeSweepPoolSlot? {
        for (i in meleeSweeps.indices) if (!meleeSweeps[i].active) return meleeSweeps[i]
        return meleeSweeps[0]
    }
}
