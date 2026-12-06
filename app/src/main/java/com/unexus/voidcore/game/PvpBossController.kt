package com.unexus.voidcore.game

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class CoopMatchMode {
    COOP_SURVIVAL,
    PVP_HUNTER_VS_BOSS
}

enum class PvpRole {
    HUNTER,
    BOSS
}

enum class PvpBossSkillSlot(
    val index: Int,
    val labelAr: String,
    val energyCost: Float,
    val cooldownSec: Float
) {
    TELEGRAPH_LASER(0, "شعاع مصوّب", 25f, 3.2f),
    CHARGE_SLAM(1, "اندفاع ساحق", 30f, 4.5f),
    PATTERN_BURST(2, "وابل / استدعاء", 35f, 5.5f),
    ENRAGE_SURGE(3, "ثورة الغضب", 50f, 9.0f)
}

/**
 * Isolated Asymmetric 1v1 PvP ("Be The Boss") controller.
 * Manages Boss Energy, per-skill cooldowns, telegraph timing, and Hunter-vs-Boss state.
 */
class PvpBossController {

    var active = false
    var bossArchetype: BossArchetype = BossArchetype.JUGGERNAUT
    var bossX = 0f
    var bossY = 0f
    var bossAngle = 0f
    var bossHp = 2400f
    var bossMaxHp = 2400f
    var bossRadius = 72f

    var bossEnergy = 100f
    val bossMaxEnergy = 100f
    var energyRegenPerSec = 14f

    val skillCooldowns = FloatArray(4)
    var telegraphTimer = 0f
    var telegraphAngle = 0f
    var telegraphPendingSkill = -1
    var chargeTimer = 0f
    var chargeVx = 0f
    var chargeVy = 0f
    var enrageActiveTimer = 0f
    var matchElapsed = 0f
    var winnerRole: PvpRole? = null

    fun reset(archetype: BossArchetype) {
        active = true
        bossArchetype = archetype
        bossX = 0f
        bossY = -420f
        bossAngle = (Math.PI / 2.0).toFloat()
        bossMaxHp = 2200f + (archetype.ordinal % 5) * 280f
        bossHp = bossMaxHp
        bossRadius = 70f
        bossEnergy = 60f
        for (i in skillCooldowns.indices) skillCooldowns[i] = 0f
        telegraphTimer = 0f
        telegraphAngle = bossAngle
        telegraphPendingSkill = -1
        chargeTimer = 0f
        chargeVx = 0f
        chargeVy = 0f
        enrageActiveTimer = 0f
        matchElapsed = 0f
        winnerRole = null
    }

    fun canUseSkill(slot: PvpBossSkillSlot): Boolean {
        if (!active || winnerRole != null) return false
        if (slot == PvpBossSkillSlot.ENRAGE_SURGE && bossHp > bossMaxHp * 0.5f) return false
        return skillCooldowns[slot.index] <= 0f && bossEnergy >= slot.energyCost
    }

    fun triggerSkill(slotIdx: Int, targetX: Float, targetY: Float): PvpBossSkillSlot? {
        val slot = PvpBossSkillSlot.entries.getOrNull(slotIdx) ?: return null
        if (!canUseSkill(slot)) return null
        bossEnergy = max(0f, bossEnergy - slot.energyCost)
        skillCooldowns[slot.index] = slot.cooldownSec
        val aim = atan2(targetY - bossY, targetX - bossX)
        bossAngle = aim

        when (slot) {
            PvpBossSkillSlot.TELEGRAPH_LASER -> {
                telegraphPendingSkill = slot.index
                telegraphTimer = 0.55f
                telegraphAngle = aim
            }
            PvpBossSkillSlot.CHARGE_SLAM -> {
                chargeTimer = 0.42f
                val spd = if (enrageActiveTimer > 0f) 760f else 620f
                chargeVx = cos(aim) * spd
                chargeVy = sin(aim) * spd
            }
            PvpBossSkillSlot.PATTERN_BURST -> {
                // Handled immediately by GameEngine on return
            }
            PvpBossSkillSlot.ENRAGE_SURGE -> {
                enrageActiveTimer = 5.0f
            }
        }
        return slot
    }

    /**
     * Updates timers, energy regeneration, and returns true if a telegraphed laser just fired.
     */
    fun update(dt: Float, moveDx: Float, moveDy: Float): Boolean {
        if (!active || winnerRole != null) return false
        matchElapsed += dt
        val regenMult = if (enrageActiveTimer > 0f) 1.5f else 1.0f
        bossEnergy = min(bossMaxEnergy, bossEnergy + energyRegenPerSec * regenMult * dt)
        for (i in skillCooldowns.indices) {
            if (skillCooldowns[i] > 0f) skillCooldowns[i] = max(0f, skillCooldowns[i] - dt)
        }
        if (enrageActiveTimer > 0f) enrageActiveTimer = max(0f, enrageActiveTimer - dt)

        if (chargeTimer > 0f) {
            chargeTimer = max(0f, chargeTimer - dt)
            bossX += chargeVx * dt
            bossY += chargeVy * dt
        } else {
            val baseSpd = if (enrageActiveTimer > 0f) 255f else 205f
            val magSq = moveDx * moveDx + moveDy * moveDy
            if (magSq > 0.01f) {
                val invMag = 1f / kotlin.math.sqrt(magSq).coerceAtLeast(1f)
                val nx = moveDx * invMag
                val ny = moveDy * invMag
                bossX += nx * baseSpd * dt
                bossY += ny * baseSpd * dt
                if (telegraphTimer <= 0f) {
                    bossAngle = atan2(ny, nx)
                }
            }
        }
        bossX = bossX.coerceIn(-1200f, 1200f)
        bossY = bossY.coerceIn(-1200f, 1200f)

        if (telegraphTimer > 0f) {
            telegraphTimer -= dt
            if (telegraphTimer <= 0f) {
                telegraphTimer = 0f
                telegraphPendingSkill = -1
                return true
            }
        }
        return false
    }
}
