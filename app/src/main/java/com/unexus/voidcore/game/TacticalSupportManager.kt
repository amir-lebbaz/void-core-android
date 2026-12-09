package com.unexus.voidcore.game

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class TacticalSupportType(
    val id: String,
    val nameAr: String,
    val descAr: String,
    val cooldownSec: Float,
    val accentColor: Int
) {
    AI_PHANTOM(
        "ai_phantom",
        "الطيف الذكي",
        "نسخة هولوغرامية تطارد القناصين ضمن نطاق 240",
        12.0f,
        0xFF00E5FF.toInt()
    ),
    NEURAL_HIJACK(
        "neural_hijack",
        "اختراق عصبي",
        "السيطرة على حتى 3 أعداء ضعفاء لتفجيرهم بالزمردي",
        14.0f,
        0xFF00FF9C.toInt()
    ),
    HERO_SUMMON(
        "hero_summon",
        "إنزال الطليعة",
        "استدعاء بطل حليف لـ 9 ثوانٍ بضربة مدارية",
        28.0f,
        0xFFFACC15.toInt()
    )
}

enum class PhantomAiState {
    IDLE_FLANK,
    HUNT_STRAFE,
    EVADE_BULLET,
    EMERGENCY_PEEL,
    LEASH_WARP
}

/**
 * Zero-GC Tactical Support Manager (per-player caps: 1 AI Phantom + 3 Hijacked Enemies + 1 Summoned Hero).
 */
class TacticalSupportManager {

    companion object {
        const val PHANTOM_LEASH_RADIUS = 240f
        const val PHANTOM_HUNT_CLAMP = 225f
        const val PHANTOM_WARP_RADIUS = 275f
        const val PHANTOM_EVADE_RADIUS = 115f
        const val PHANTOM_COMMIT_SEC = 0.25f
        const val PHANTOM_PEEL_COOLDOWN = 6.0f
        const val PHANTOM_BASE_SPEED = 330f
        const val PHANTOM_MAX_TIER = 3
        const val PHANTOM_MAX_DAMAGE_RATIO = 0.40f
        const val PHANTOM_REBOOT_CD = 12.0f

        const val HIJACK_MAX_SLOTS = 3
        const val HIJACK_TAUNT_DURATION = 2.0f

        const val SUMMON_COOLDOWN = 28.0f
        const val SUMMON_DROP_LOCK_SEC = 0.35f
        const val SUMMON_COMBAT_DURATION = 9.0f
        const val SUMMON_MID_BURST_TIME = 4.5f
    }

    var equippedSupport: TacticalSupportType = TacticalSupportType.AI_PHANTOM

    // 1. Tethered AI Phantom State
    var phantomActive = false
    var phantomX = 0f
    var phantomY = 0f
    var phantomVx = 0f
    var phantomVy = 0f
    var phantomAngle = 0f
    var phantomHp = 120f
    var phantomMaxHp = 120f
    var phantomTier = 1
    var phantomRebootTimer = 0f
    var phantomFireCooldown = 0f
    var phantomWarpFlash = 0f
    var phantomGlitchTimer = 0f
    var phantomState: PhantomAiState = PhantomAiState.IDLE_FLANK
    var phantomCommitTimer = 0f
    var phantomEvadeDirX = 0f
    var phantomEvadeDirY = 0f
    var phantomStrafeSign = 1f
    var phantomPeelCooldown = 0f
    var phantomPeelFlash = 0f
    var phantomInvulnTimer = 0f
    var phantomTargetX = 0f
    var phantomTargetY = 0f
    var phantomHasSniperLock = false

    // Zero-GC scratch buffers for 6 nearest threats during bullet evasion
    private val threatX = FloatArray(6)
    private val threatY = FloatArray(6)
    private val threatDistSq = FloatArray(6)

    // 2. Neural Hijack State (strict 0/3 IntArray IDs)
    val hijackedEnemyIds = IntArray(HIJACK_MAX_SLOTS) { -1 }
    var hijackCooldown = 0f
    var hijackRingTimer = 0f
    var hijackRingX = 0f
    var hijackRingY = 0f

    // 3. Vanguard Drop-In (Summoned Hero) State
    var summonCooldown = 0f
    var summonDropLockTimer = 0f
    var summonDropX = 0f
    var summonDropY = 0f
    var summonActive = false
    var summonClass: HeroClass = HeroClass.VOID_ARCANIST
    var summonX = 0f
    var summonY = 0f
    var summonAngle = 0f
    var summonTimer = 0f
    var summonMidBurstDone = false
    var summonFireCooldown = 0f
    var summonWarpOutTimer = 0f

    fun reset(support: TacticalSupportType, playerX: Float, playerY: Float) {
        equippedSupport = support
        phantomActive = (support == TacticalSupportType.AI_PHANTOM)
        phantomX = playerX + 90f
        phantomY = playerY
        phantomVx = 0f
        phantomVy = 0f
        phantomAngle = 0f
        phantomMaxHp = 140f
        phantomHp = phantomMaxHp
        phantomTier = 1
        phantomRebootTimer = 0f
        phantomFireCooldown = 0.35f
        phantomWarpFlash = 0f
        phantomGlitchTimer = 0.45f
        phantomState = PhantomAiState.IDLE_FLANK
        phantomCommitTimer = 0f
        phantomEvadeDirX = 0f
        phantomEvadeDirY = 0f
        phantomStrafeSign = 1f
        phantomPeelCooldown = 0f
        phantomPeelFlash = 0f
        phantomInvulnTimer = 0f
        phantomHasSniperLock = false

        for (i in hijackedEnemyIds.indices) hijackedEnemyIds[i] = -1
        hijackCooldown = 0f
        hijackRingTimer = 0f

        summonCooldown = 0f
        summonDropLockTimer = 0f
        summonActive = false
        summonTimer = 0f
        summonMidBurstDone = false
        summonWarpOutTimer = 0f
    }

    fun resetCooldownsOnly() {
        phantomRebootTimer = 0f
        phantomPeelCooldown = 0f
        hijackCooldown = 0f
        summonCooldown = 0f
    }

    fun upgradePhantomTier(): Boolean {
        if (phantomTier >= PHANTOM_MAX_TIER) return false
        phantomTier++
        phantomMaxHp += 40f
        phantomHp = phantomMaxHp
        return true
    }

    fun phantomDamageCap(playerBaseDamage: Float): Float {
        val tierRatio = (0.28f + (phantomTier - 1) * 0.06f).coerceAtMost(PHANTOM_MAX_DAMAGE_RATIO)
        return playerBaseDamage * tierRatio
    }

    fun isHijackEligible(e: Enemy): Boolean {
        if (e.isDead || e.isBoss || e.isNemesis || e.isHijacked) return false
        if (e.type == EnemyType.BRUTE || e.type == EnemyType.ABYSSAL_VANGUARD || e.type == EnemyType.TREASURE_DRONE) {
            return false
        }
        return true
    }

    fun activeHijackCount(): Int {
        var c = 0
        for (id in hijackedEnemyIds) if (id != -1) c++
        return c
    }

    fun releaseHijackSlot(enemyId: Int) {
        for (i in hijackedEnemyIds.indices) {
            if (hijackedEnemyIds[i] == enemyId) {
                hijackedEnemyIds[i] = -1
            }
        }
    }

    fun pickAlternateHeroClass(activeClass: HeroClass, upgrades: UpgradeSystem): HeroClass {
        for (hc in HeroClass.entries) {
            if (hc != activeClass && upgrades.isClassUnlocked(hc)) {
                return hc
            }
        }
        // Fallback to alternate starter hero if only 1 class is unlocked
        return if (activeClass == HeroClass.CYBER_VANGUARD) HeroClass.PHANTOM_STRIKER else HeroClass.CYBER_VANGUARD
    }

    fun currentCooldownRemaining(): Float = when (equippedSupport) {
        TacticalSupportType.AI_PHANTOM -> phantomRebootTimer
        TacticalSupportType.NEURAL_HIJACK -> hijackCooldown
        TacticalSupportType.HERO_SUMMON -> summonCooldown
    }

    fun currentCooldownMax(): Float = equippedSupport.cooldownSec

    fun clampPhantomToLeash(playerX: Float, playerY: Float): Boolean {
        val dx = phantomX - playerX
        val dy = phantomY - playerY
        val dist = hypot(dx, dy)
        if (dist > PHANTOM_WARP_RADIUS && dist > 0.01f) {
            // High-speed glitch-warp back inside leash ONLY when player moves >275f away
            phantomX = playerX + (dx / dist) * (PHANTOM_LEASH_RADIUS * 0.72f)
            phantomY = playerY + (dy / dist) * (PHANTOM_LEASH_RADIUS * 0.72f)
            phantomVx = 0f
            phantomVy = 0f
            phantomWarpFlash = 0.25f
            phantomState = PhantomAiState.LEASH_WARP
            return true
        }
        return false
    }

    /**
     * Zero-GC 5-State Anti-Jitter Tactical AI for AI_PHANTOM.
     * Returns the highest-priority target enemy inside 360f of player (or null).
     */
    fun updatePhantomAi(
        dt: Float,
        playerX: Float,
        playerY: Float,
        playerAngle: Float,
        playerHpRatio: Float,
        enemies: List<Enemy>,
        enemyBullets: List<EnemyBullet>
    ): Enemy? {
        if (!phantomActive) return null
        if (phantomInvulnTimer > 0f) phantomInvulnTimer = max(0f, phantomInvulnTimer - dt)
        if (phantomPeelCooldown > 0f) phantomPeelCooldown = max(0f, phantomPeelCooldown - dt)
        if (phantomPeelFlash > 0f) phantomPeelFlash = max(0f, phantomPeelFlash - dt)
        if (phantomCommitTimer > 0f) phantomCommitTimer = max(0f, phantomCommitTimer - dt)

        // 1. Check LEASH_WARP (>275f player-outrun)
        if (clampPhantomToLeash(playerX, playerY)) {
            return null
        }

        // 2. Score priority targets within 360f of player & detect close melee threat (<60f)
        var priorityTarget: Enemy? = null
        var bestScore = Float.NEGATIVE_INFINITY
        var closestPeelThreat: Enemy? = null
        var closestPeelDistSq = 60f * 60f

        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.isDead || e.isHijacked) continue
            val pDx = e.x - playerX
            val pDy = e.y - playerY
            val pDistSq = pDx * pDx + pDy * pDy
            if (!e.isBoss && pDistSq < closestPeelDistSq) {
                closestPeelDistSq = pDistSq
                closestPeelThreat = e
            }
            if (pDistSq > 360f * 360f) continue

            val dangerTier = when (e.type) {
                EnemyType.FIELD_MEDIC, EnemyType.LASER_SNIPER, EnemyType.VOLATILE_RUNNER -> 900f
                EnemyType.SPITTER, EnemyType.RING_CASTER -> 450f
                else -> 0f
            }
            val dToPhantom = hypot(e.x - phantomX, e.y - phantomY)
            val sc = dangerTier - dToPhantom
            if (sc > bestScore) {
                bestScore = sc
                priorityTarget = e
            }
        }

        if (priorityTarget != null) {
            phantomTargetX = priorityTarget.x
            phantomTargetY = priorityTarget.y
            phantomHasSniperLock = priorityTarget.type == EnemyType.LASER_SNIPER || priorityTarget.type == EnemyType.FIELD_MEDIC
        } else {
            phantomHasSniperLock = false
        }

        // 3. Boss-Safe EMERGENCY_PEEL (6.0s cooldown): player HP < 35% OR non-Boss enemy < 60f
        if (phantomPeelCooldown <= 0f && closestPeelThreat != null && (playerHpRatio < 0.35f || closestPeelDistSq < 60f * 60f)) {
            phantomPeelCooldown = PHANTOM_PEEL_COOLDOWN
            phantomPeelFlash = 0.30f
            phantomState = PhantomAiState.EMERGENCY_PEEL
            phantomX = (playerX + closestPeelThreat.x) * 0.5f
            phantomY = (playerY + closestPeelThreat.y) * 0.5f
            phantomVx = 0f
            phantomVy = 0f
            phantomWarpFlash = 0.25f

            // Knockback ONLY non-Boss enemies
            for (i in enemies.indices) {
                val e = enemies[i]
                if (e.isDead || e.isBoss || e.isHijacked) continue
                val kdx = e.x - phantomX
                val kdy = e.y - phantomY
                val kd = hypot(kdx, kdy)
                if (kd in 0.1f..130f) {
                    e.x += (kdx / kd) * 110f
                    e.y += (kdy / kd) * 110f
                }
            }
            return priorityTarget
        }

        // 4. Safe Dual-Side Bullet Evasion (EVADE_BULLET): scan up to 6 nearest threats within 115f
        var threatCount = 0
        val evadeRadiusSq = PHANTOM_EVADE_RADIUS * PHANTOM_EVADE_RADIUS
        for (i in enemyBullets.indices) {
            val b = enemyBullets[i]
            val dx = b.x - phantomX
            val dy = b.y - phantomY
            val dSq = dx * dx + dy * dy
            if (dSq > evadeRadiusSq) continue
            if (threatCount < 6) {
                threatX[threatCount] = b.x
                threatY[threatCount] = b.y
                threatDistSq[threatCount] = dSq
                threatCount++
            } else {
                var worstIdx = 0
                for (k in 1 until 6) {
                    if (threatDistSq[k] > threatDistSq[worstIdx]) worstIdx = k
                }
                if (dSq < threatDistSq[worstIdx]) {
                    threatX[worstIdx] = b.x
                    threatY[worstIdx] = b.y
                    threatDistSq[worstIdx] = dSq
                }
            }
        }
        // Also include Boss hitboxes in threat scan
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.activeBossOrBossLike()) continue
            val dx = e.x - phantomX
            val dy = e.y - phantomY
            val dSq = dx * dx + dy * dy
            if (dSq <= (PHANTOM_EVADE_RADIUS + e.radius) * (PHANTOM_EVADE_RADIUS + e.radius) && threatCount < 6) {
                threatX[threatCount] = e.x
                threatY[threatCount] = e.y
                threatDistSq[threatCount] = dSq
                threatCount++
            }
        }

        var desiredVx = 0f
        var desiredVy = 0f

        if (threatCount > 0) {
            phantomState = PhantomAiState.EVADE_BULLET
            if (phantomCommitTimer <= 0f) {
                var nearestIdx = 0
                for (k in 1 until threatCount) {
                    if (threatDistSq[k] < threatDistSq[nearestIdx]) nearestIdx = k
                }
                val tdx = threatX[nearestIdx] - phantomX
                val tdy = threatY[nearestIdx] - phantomY
                val tLen = max(1f, hypot(tdx, tdy))
                val nx = tdx / tLen
                val ny = tdy / tLen
                // Two perpendicular escape vectors: +90 deg (-ny, nx) and -90 deg (ny, -nx)
                val p1x = -ny
                val p1y = nx
                val p2x = ny
                val p2y = -nx

                val probe1X = phantomX + p1x * 48f
                val probe1Y = phantomY + p1y * 48f
                val probe2X = phantomX + p2x * 48f
                val probe2Y = phantomY + p2y * 48f

                var minClear1 = Float.POSITIVE_INFINITY
                var minClear2 = Float.POSITIVE_INFINITY
                for (k in 0 until threatCount) {
                    if (k == nearestIdx) continue
                    val d1 = hypot(probe1X - threatX[k], probe1Y - threatY[k])
                    val d2 = hypot(probe2X - threatX[k], probe2Y - threatY[k])
                    if (d1 < minClear1) minClear1 = d1
                    if (d2 < minClear2) minClear2 = d2
                }
                if (minClear1 >= minClear2) {
                    phantomEvadeDirX = p1x
                    phantomEvadeDirY = p1y
                } else {
                    phantomEvadeDirX = p2x
                    phantomEvadeDirY = p2y
                }
                phantomCommitTimer = PHANTOM_COMMIT_SEC
            }
            val burstSpeed = PHANTOM_BASE_SPEED * 1.65f
            desiredVx = phantomEvadeDirX * burstSpeed
            desiredVy = phantomEvadeDirY * burstSpeed
        } else if (priorityTarget != null) {
            // 5. HUNT_STRAFE: circle-strafe at 145..185f (165f) with anchor clamped <= 225f from player
            phantomState = PhantomAiState.HUNT_STRAFE
            val tx = priorityTarget.x
            val ty = priorityTarget.y
            val rx = phantomX - tx
            val ry = phantomY - ty
            val rDist = max(1f, hypot(rx, ry))
            val optimalR = 165f
            val tangentX = (-ry / rDist) * phantomStrafeSign
            val tangentY = (rx / rDist) * phantomStrafeSign
            val radialPush = ((optimalR - rDist) / 60f).coerceIn(-1f, 1f)
            var anchorX = phantomX + (tangentX * 0.85f + (rx / rDist) * radialPush * 0.55f) * 90f
            var anchorY = phantomY + (tangentY * 0.85f + (ry / rDist) * radialPush * 0.55f) * 90f

            // Clamp desired anchor strictly inside PHANTOM_HUNT_CLAMP (225f) around player -> zero yo-yo
            val aDx = anchorX - playerX
            val aDy = anchorY - playerY
            val aDist = hypot(aDx, aDy)
            if (aDist > PHANTOM_HUNT_CLAMP && aDist > 0.01f) {
                anchorX = playerX + (aDx / aDist) * PHANTOM_HUNT_CLAMP
                anchorY = playerY + (aDy / aDist) * PHANTOM_HUNT_CLAMP
            }

            val mDx = anchorX - phantomX
            val mDy = anchorY - phantomY
            val mLen = hypot(mDx, mDy)
            if (mLen > 4f) {
                desiredVx = (mDx / mLen) * PHANTOM_BASE_SPEED
                desiredVy = (mDy / mLen) * PHANTOM_BASE_SPEED
            }
        } else {
            // 6. IDLE_FLANK: opposite flank / rear blind spot >= 75f from player
            phantomState = PhantomAiState.IDLE_FLANK
            val flankX = playerX - cos(playerAngle) * 105f
            val flankY = playerY - sin(playerAngle) * 105f
            val mDx = flankX - phantomX
            val mDy = flankY - phantomY
            val mLen = hypot(mDx, mDy)
            if (mLen > 6f) {
                desiredVx = (mDx / mLen) * PHANTOM_BASE_SPEED
                desiredVy = (mDy / mLen) * PHANTOM_BASE_SPEED
            }
        }

        // Enforce >= 75f separation from player
        val sepDx = phantomX - playerX
        val sepDy = phantomY - playerY
        val sepDist = hypot(sepDx, sepDy)
        if (sepDist in 0.1f..75f) {
            desiredVx += (sepDx / sepDist) * 180f
            desiredVy += (sepDy / sepDist) * 180f
        }

        // Anti-jitter velocity lerp
        val lerp = min(1f, dt * 11f)
        phantomVx += (desiredVx - phantomVx) * lerp
        phantomVy += (desiredVy - phantomVy) * lerp
        phantomX += phantomVx * dt
        phantomY += phantomVy * dt

        return priorityTarget
    }

    private fun Enemy.activeBossOrBossLike(): Boolean = !isDead && isBoss
}
