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

/**
 * Zero-GC Tactical Support Manager (per-player caps: 1 AI Phantom + 3 Hijacked Enemies + 1 Summoned Hero).
 */
class TacticalSupportManager {

    companion object {
        const val PHANTOM_LEASH_RADIUS = 240f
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
    var phantomAngle = 0f
    var phantomHp = 120f
    var phantomMaxHp = 120f
    var phantomTier = 1
    var phantomRebootTimer = 0f
    var phantomFireCooldown = 0f
    var phantomWarpFlash = 0f
    var phantomGlitchTimer = 0f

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
        phantomAngle = 0f
        phantomMaxHp = 140f
        phantomHp = phantomMaxHp
        phantomTier = 1
        phantomRebootTimer = 0f
        phantomFireCooldown = 0.35f
        phantomWarpFlash = 0f
        phantomGlitchTimer = 0.45f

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
        if (dist > PHANTOM_LEASH_RADIUS && dist > 0.01f) {
            // High-speed warp-dash back inside leash
            phantomX = playerX + (dx / dist) * (PHANTOM_LEASH_RADIUS * 0.72f)
            phantomY = playerY + (dy / dist) * (PHANTOM_LEASH_RADIUS * 0.72f)
            phantomWarpFlash = 0.25f
            return true
        }
        return false
    }
}
