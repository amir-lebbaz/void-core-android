package com.unexus.voidcore.game

import kotlin.math.pow
import kotlin.math.roundToInt

enum class BastionPhase {
    PREP,
    SIEGE,
    WAVE_CLEAR,
    DEFEAT
}

enum class BastionTargetPriority(val labelAr: String) {
    FIRST("الأقرب"),
    STRONGEST("الأقوى"),
    SUPPORT("الخط الخلفي")
}

enum class BastionTurretType(
    val id: String,
    val nameAr: String,
    val descAr: String,
    val baseCost: Int,
    val baseDamage: Float,
    val fireInterval: Float,
    val range: Float,
    val color: Int
) {
    GATLING_RAIL(
        "gatling", "رشاش السكة", "إطلاق سريع يمزق أسراب المهاجمين",
        90, 14f, 0.16f, 580f, 0xFF06B6D4.toInt()
    ),
    CRYO_MORTAR(
        "mortar", "هاون الصقيع", "قذيفة قوسية تتجاوز الدروع وتبطئ الأعداء",
        140, 48f, 1.55f, 720f, 0xFF38BDF8.toInt()
    ),
    TESLA_COIL(
        "tesla", "ملف تسلا", "برق فوري يقفز عبر 4 أهداف متقاربة",
        160, 34f, 0.95f, 520f, 0xFFA855F7.toInt()
    ),
    PIERCE_RAILGUN(
        "railgun", "مدفع الاختراق", "شعاع خارق للدروع يصطاد القناصين والمسعفين",
        210, 115f, 2.15f, 900f, 0xFFFACC15.toInt()
    )
}

object BastionPricing {
    fun costForLevel(baseCost: Int, currentLevel: Int): Int {
        if (currentLevel <= 0) return baseCost
        return (baseCost * 1.75.pow(currentLevel.toDouble())).roundToInt()
    }
}

class TurretSlot(
    val index: Int,
    var unlocked: Boolean = index < 2,
    var type: BastionTurretType? = if (index == 0) BastionTurretType.GATLING_RAIL else null,
    var level: Int = if (index == 0) 1 else 0,
    var priority: BastionTargetPriority = BastionTargetPriority.FIRST,
    var aimAngle: Float = (-Math.PI / 2.0).toFloat(),
    var recoil: Float = 0f,
    var cooldown: Float = 0f
)

class BastionEnemy(
    var id: Int = 0,
    var type: EnemyType = EnemyType.SWARMER,
    var bossArchetype: BossArchetype? = null,
    var lane: Int = 1,
    var x: Float = 0f,
    var y: Float = 0f,
    var progress: Float = 0f,
    var hp: Float = 0f,
    var maxHp: Float = 0f,
    var speed: Float = 0f,
    var radius: Float = 22f,
    var damage: Float = 10f,
    var slowTimer: Float = 0f,
    var stunTimer: Float = 0f,
    var hitFlash: Float = 0f,
    var attackCooldown: Float = 0f,
    var shieldActive: Boolean = false,
    var isNemesis: Boolean = false,
    var nemesisRank: Int = 0,
    var active: Boolean = false
) {
    val isBoss: Boolean get() = type == EnemyType.MINI_BOSS || type == EnemyType.MEGA_BOSS
}

class BastionProjectile(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var targetX: Float = 0f,
    var targetY: Float = 0f,
    var damage: Float = 0f,
    var color: Int = 0xFF06B6D4.toInt(),
    var isMortar: Boolean = false,
    var isEnemy: Boolean = false,
    var overclocked: Boolean = false,
    var arcProgress: Float = 0f,
    var startX: Float = 0f,
    var startY: Float = 0f,
    var life: Float = 2.0f,
    var active: Boolean = false
)

class BastionMine(
    var x: Float = 0f,
    var y: Float = 0f,
    var lane: Int = 0,
    var armed: Boolean = false
)

class BastionBeam(
    var x1: Float = 0f,
    var y1: Float = 0f,
    var x2: Float = 0f,
    var y2: Float = 0f,
    var color: Int = 0xFF06B6D4.toInt(),
    var width: Float = 6f,
    var life: Float = 0f,
    var maxLife: Float = 0.25f,
    var active: Boolean = false
)

class BastionParticle(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var radius: Float = 4f,
    var color: Int = 0xFF06B6D4.toInt(),
    var life: Float = 0f,
    var maxLife: Float = 0.35f,
    var isRing: Boolean = false,
    var active: Boolean = false
)

class BastionScrapOrb(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var value: Int = 12,
    var bounceTimer: Float = 0.35f,
    var active: Boolean = false
)

class BastionScorch(
    var x: Float = 0f,
    var y: Float = 0f,
    var radius: Float = 36f,
    var life: Float = 0f,
    var maxLife: Float = 4.0f,
    var active: Boolean = false
)

class BastionFrostZone(
    var x: Float = 0f,
    var y: Float = 0f,
    var radius: Float = 95f,
    var life: Float = 0f,
    var active: Boolean = false
)
