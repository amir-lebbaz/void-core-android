package com.unexus.voidcore.game

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class EnemyType(
    val color: Int,
    val baseHp: Float,
    val baseSpeed: Float,
    val radius: Float,
    val xpValue: Int,
    val goldChance: Float,
    val nameAr: String,
    val threatAr: String,
    val tipAr: String
) {
    SWARMER(
        0xFFEF4444.toInt(), 20f, 165f, 20f, 3, 0.25f,
        "المهاجم السريع", "★☆☆☆☆", "يتحرك في أسراب سريعة — استخدم الأسلحة المدارية لصدّه"
    ),
    DASHER(
        0xFFF59E0B.toInt(), 36f, 125f, 24f, 5, 0.35f,
        "دبور البلازما", "★★☆☆☆", "يرسم خط ليزر أحمر قبل الانقضاض — تحرك جانبياً فوراً"
    ),
    TANK(
        0xFFA855F7.toInt(), 115f, 75f, 34f, 10, 0.85f,
        "المدرّع الثقيل", "★★★☆☆", "درع سميك وبطيء يسقط كميات كبيرة من الذهب عند تدميره"
    ),
    SPLITTER(
        0xFF06B6D4.toInt(), 48f, 110f, 28f, 6, 0.45f,
        "الخلية المنقسمة", "★★☆☆☆", "ينشطر إلى 3 شظايا سريعة عند الموت — ابقَ على مسافة آمنة"
    ),
    MINI_SHARD(
        0xFF22D3EE.toInt(), 14f, 205f, 13f, 2, 0.15f,
        "شظية البلازما", "★☆☆☆☆", "شظايا سريعة جداً لكن صحتها منخفضة للغاية"
    ),
    SNIPER(
        0xFFFB923C.toInt(), 32f, 95f, 23f, 6, 0.40f,
        "قناص الليزر", "★★★☆☆", "يبقي مسافة بعيدة ويشحن شعاع تصويب قبل إطلاق كرات قاتلة"
    ),
    SHIELDBEARER(
        0xFF38BDF8.toInt(), 65f, 95f, 27f, 8, 0.55f,
        "حارس الدرع", "★★★☆☆", "يصد الطلقات الأمامية بدرعه السداسي — التف حوله أو استخدم الصواعق"
    ),
    BOMBER(
        0xFFF43F5E.toInt(), 42f, 135f, 24f, 7, 0.45f,
        "اللغم العنكبوتي", "★★★★☆", "ينفجر في دائرة واسعة عند الاقتراب — استخدم الاندفاع للخروج"
    ),
    MINI_BOSS(
        0xFFA855F7.toInt(), 680f, 82f, 54f, 45, 1.0f,
        "الزعيم الفرعي", "★★★★☆", "يطلق حلقات حلزونية من البلازما ويسقط صندوق غنائم مؤكد"
    ),
    MEGA_BOSS(
        0xFFF59E0B.toInt(), 1650f, 72f, 72f, 100, 1.0f,
        "الزعيم الأعظم", "★★★★★", "يدخل مرحلة الغضب تحت 50% صحة — راقب الفجوات بين مقذوفاته"
    ),
    TREASURE_DRONE(
        0xFFFACC15.toInt(), 160f, 175f, 26f, 25, 1.0f,
        "درون الكنز", "★★☆☆☆", "يهرب عبر الساحة حاملاً ثروة ضخمة — طارده بالاندفاع فوراً"
    )
}

enum class BossArchetype(val nameAr: String, val color: Int) {
    JUGGERNAUT("المدمر الجبار", 0xFFEF4444.toInt()),
    VOID_WEAVER("ناسج الفراغ", 0xFFA855F7.toInt()),
    OVERLORD("السيد الأعلى", 0xFFF59E0B.toInt()),
    PHANTOM("الشبح المخادع", 0xFF22D3EE.toInt()),
    SOLAR_TITAN("عملاق الشمس", 0xFFFB923C.toInt())
}

enum class PropType {
    PLASMA_BARREL,
    GIANT_MAGNET,
    EMP_BOMB
}

class ArenaProp(
    val id: Int,
    val type: PropType,
    var x: Float,
    var y: Float,
    var hp: Float = 24f,
    var pulsePhase: Float = Random.nextFloat() * 6.28f,
    var hasExploded: Boolean = false
)

class OverchargeZone(
    val x: Float,
    val y: Float,
    val radius: Float = 145f,
    var life: Float = 10.0f,
    val maxLife: Float = 10.0f
)

class HazardMeteor(
    val x: Float,
    val y: Float,
    val radius: Float = 96f,
    var timer: Float = 1.15f,
    val maxTimer: Float = 1.15f
)

class FireTrailPatch(
    val x: Float,
    val y: Float,
    val radius: Float = 46f,
    var life: Float = 2.4f,
    val maxLife: Float = 2.4f,
    var tickTimer: Float = 0.25f
)

class Enemy(
    val id: Int,
    val type: EnemyType,
    var x: Float,
    var y: Float,
    var hp: Float,
    var maxHp: Float,
    var speed: Float,
    var radius: Float
) {
    var vx = 0f
    var vy = 0f
    var angle = 0f
    var hitFlash = 0f
    var slowTimer = 0f
    var stunTimer = 0f
    var spawnAnim = 0f
    var animPhase = Random.nextFloat() * 6.28f

    var isDead = false
    var isElite = false
    var eliteMod = ""
    val isBoss: Boolean get() = type == EnemyType.MINI_BOSS || type == EnemyType.MEGA_BOSS

    var stateTimer = 0f
    var actionState = 0
    var targetX = 0f
    var targetY = 0f
    var shieldAngle = 0f
    var shootCooldown = 1.5f + Random.nextFloat() * 1.2f
    var spiralPhase = 0f
    var enraged = false
    var displayHp = hp
    var cannonRecoil = 0f
    var bossArchetype: BossArchetype? = null
    var bossAoeTimer = 0f
    var bossAoeX = 0f
    var bossAoeY = 0f
    var bossAoeRadius = 130f
}

class Projectile(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var damage: Float,
    var radius: Float,
    var pierceLeft: Int,
    var ricochetLeft: Int,
    var isCrit: Boolean,
    var isHoming: Boolean = false,
    var isSplash: Boolean = false,
    var life: Float = 2.4f,
    var color: Int = 0xFF06B6D4.toInt(),
    val weaponTag: String = "المدفع الأساسي",
    val hitIds: MutableSet<Int> = HashSet(),
    val trail: ArrayDeque<Pair<Float, Float>> = ArrayDeque(8)
)

class EnemyBullet(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var damage: Float,
    var radius: Float = 9f,
    var life: Float = 4.0f,
    var color: Int = 0xFFEF4444.toInt()
)

class Pickup(
    var x: Float,
    var y: Float,
    val isGold: Boolean,
    val value: Int,
    var magnetized: Boolean = false
)

class BossChest(
    var x: Float,
    var y: Float,
    var pulsePhase: Float = 0f
)

class SingularityZone(
    var x: Float,
    var y: Float,
    val radius: Float,
    var life: Float,
    val maxLife: Float,
    val isSupernova: Boolean,
    var tickTimer: Float = 0.2f
)

class MeteorStrike(
    val x: Float,
    val y: Float,
    var timer: Float,
    val maxTimer: Float,
    val radius: Float,
    val damage: Float,
    val isArmageddon: Boolean
)

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var color: Int,
    var life: Float,
    val maxLife: Float,
    val isRing: Boolean = false
)

class DebrisGib(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var angle: Float,
    var vAngle: Float,
    var size: Float,
    var color: Int,
    var life: Float,
    val maxLife: Float
)

class Afterimage(
    val x: Float,
    val y: Float,
    val angle: Float,
    var life: Float = 0.24f,
    val maxLife: Float = 0.24f
)

class GridRipple(
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    var life: Float = 0.42f,
    val maxLife: Float = 0.42f
)

class ScorchDecal(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Int,
    var life: Float = 4.2f,
    val maxLife: Float = 4.2f
)

class FloatingText(
    var x: Float,
    var y: Float,
    var vy: Float,
    val text: String,
    val color: Int,
    var life: Float,
    val maxLife: Float,
    val isBig: Boolean = false
)

class LightningArc(
    val points: List<Pair<Float, Float>>,
    var life: Float = 0.22f,
    val color: Int = 0xFF38BDF8.toInt()
)

class RailBeam(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    var life: Float = 0.28f,
    val color: Int = 0xFFF59E0B.toInt(),
    val isVoidLaser: Boolean = false
)

class GameEngine(
    val upgrades: UpgradeSystem,
    private val audio: ProceduralAudio
) {
    companion object {
        const val MAX_PARTICLES = 220
        const val MAX_GIBS = 96
        const val MAX_FLOATING_TEXTS = 48
        const val MAX_SCORCHES = 36
        const val MAX_BARRELS_PER_TICK = 3
    }

    var viewWidth = 1080f
    var viewHeight = 1920f
    var isDemoMode = false

    // Camera & Juice
    var camX = 0f
    var camY = 0f
    var camKickX = 0f
    var camKickY = 0f
    var shakeIntensity = 0f
    var hitStopTimer = 0f
    var damageVignetteTimer = 0f

    // Player 1 state
    var playerClass: HeroClass = HeroClass.VANGUARD
    var playerSkin: ShipSkin = ShipSkin.CYAN_PLASMA
    var playerX = 0f
    var playerY = 0f
    var playerVx = 0f
    var playerVy = 0f
    var playerAngle = -PI.toFloat() / 2f
    var cannonAngle = -PI.toFloat() / 2f
    var cannonRecoil = 0f
    var muzzleFlashTimer = 0f
    var bankAmount = 0f
    var squashX = 1f
    var squashY = 1f
    val playerRadius = 24f

    var hp = 100f
    var maxHp = 100f
    var playerDisplayHp = 100f
    var armor = 0f
    var invulnTimer = 0f
    var playerHitFlash = 0f

    var hasRegenShield = false
    var shieldActive = false
    var shieldCooldown = 0f
    var reviveAvailable = false

    // Co-op P2 state
    var coopManager: LocalCoopManager? = null
    var isCoopActive = false
    var isCoopHost = false
    var p2X = 90f
    var p2Y = 0f
    var p2Vx = 0f
    var p2Vy = 0f
    var p2Angle = -PI.toFloat() / 2f
    var p2Hp = 100f
    var p2MaxHp = 100f
    var p1Downed = false
    var p1ReviveProgress = 0f
    var p2Downed = false
    var p2ReviveProgress = 0f
    var p2InvulnTimer = 0f
    var coopPausedByHost = false
    private var p2FireCooldown = 0f

    // Companion Drones (up to 2 when Valkyrie or upgraded)
    var droneLevel = 0
    var droneX = 0f
    var droneY = 0f
    var drone2X = 0f
    var drone2Y = 0f
    var hasSecondDrone = false
    var droneAngle = 0f
    private var droneFireTimer = 0f
    private var valkyrieHealTimer = 1.0f

    // Active Tactical Dash
    var dashMaxCooldown = 4.0f
    var dashCooldown = 0f
    var dashActiveTimer = 0f
    private var dashDirX = 0f
    private var dashDirY = -1f
    private var afterimageSpawnTimer = 0f
    private var fireTrailSpawnTimer = 0f

    // Combo & Golden Overdrive
    var comboCount = 0
    var maxCombo = 0
    var comboTimer = 0f
    var overdriveMeter = 0f
    var overdriveTimer = 0f
    val isOverdriveActive: Boolean get() = overdriveTimer > 0f

    // Combat stats
    var damage = 18f
    var fireRate = 2.6f
    var fireCooldown = 0f
    var projSpeed = 760f
    var multishot = 1
    var pierce = 0
    var ricochet = 0
    var critChance = 0.08f
    var critMultiplier = 1.75f
    var moveSpeed = 310f
    var magnetRange = 145f
    var xpMult = 1f
    var goldMult = 1f
    var frostSlow = false
    var lifesteal = false
    var corpseExplosion = false

    // Modes: Daily Challenge & Boss Rush
    var isDailyChallengeRun = false
    var isBossRushRun = false
    var bossesSlainThisRun = 0
    private var dailyModIndex = -1
    private var dailyRewardClaimedThisRun = false

    // Equipped Space Relics & Draft Reroll/Banish
    val activeRelics = LinkedHashSet<SpaceRelic>(4)
    private var quantumMagnetTimer = 6.0f
    var freeRerollsLeft = 1
    var rerollGoldCost = 30
    var banishesLeft = 1
    val banishedUpgradeIds = HashSet<String>()

    // Arena Weather & Tactical Zones
    var overchargeZone: OverchargeZone? = null
    var isPlayerOvercharged = false
    var ionStormTimer = 0f
    private var ionStrikeTick = 0f
    val hazardMeteors = ArrayList<HazardMeteor>(8)
    val fireTrailPatches = ArrayList<FireTrailPatch>(24)
    private var lastWeatherWave = 1

    // Progression in run
    var level = 1
    var xp = 0
    var xpToNext = 18
    var runGold = 0
    var kills = 0
    var wave = 1
    var waveTimer = 0f
    val waveDuration = 22f
    var elapsedRunTime = 0f
    var spawnTimer = 0.8f
    private var propSpawnTimer = 7.0f
    private var nextEnemyId = 1
    private var nextPropId = 1
    private var bossSpawnedThisWave = false
    private var treasureSpawnedThisWave = false
    var isBossPhaseActive = false
    var bossVictoryRestTimer = 0f
    private var tookDamageDuringBossPhase = false
    var nextBossKillMilestone = 100
    var bossKillMilestoneIndex = 0
    val introducedEnemyTypes = HashSet<EnemyType>(12)

    val biomeIndex: Int get() = ((wave - 1) / 5).coerceIn(0, 2)

    // Joypad input (-1..1)
    var inputX = 0f
    var inputY = 0f

    // Active Mystery Weapons & Evolutions
    val activeWeapons = mutableMapOf<MysteryWeapon, Int>()
    val ownedPassives = mutableSetOf<String>()
    val ownedPassiveLevels = mutableMapOf<String, Int>()
    val evolvedWeapons = mutableSetOf<WeaponEvolution>()
    var bladeAngle = 0f
    private var lightningTimer = 1.2f
    private var novaTimer = 2.8f
    private var railgunTimer = 2.5f
    private var missileTimer = 2.2f
    private var auraTickTimer = 0.35f
    private var singularityTimer = 3.5f
    private var meteorTimer = 2.4f
    private var bastionHealTimer = 2.0f
    var auraRadius = 155f

    // DPS stats per weapon
    val weaponDamageMap = LinkedHashMap<String, Float>()

    // World entities
    val enemies = ArrayList<Enemy>(128)
    val arenaProps = ArrayList<ArenaProp>(8)
    val projectiles = ArrayList<Projectile>(128)
    val enemyBullets = ArrayList<EnemyBullet>(64)
    val pickups = ArrayList<Pickup>(128)
    val bossChests = ArrayList<BossChest>(4)
    val singularities = ArrayList<SingularityZone>(4)
    val meteors = ArrayList<MeteorStrike>(12)
    val particles = ArrayList<Particle>(MAX_PARTICLES + 8)
    val debrisGibs = ArrayList<DebrisGib>(MAX_GIBS + 4)
    val afterimages = ArrayList<Afterimage>(16)
    val gridRipples = ArrayList<GridRipple>(12)
    val scorchDecals = ArrayList<ScorchDecal>(MAX_SCORCHES + 4)
    val floatingTexts = ArrayList<FloatingText>(MAX_FLOATING_TEXTS + 4)
    val thrusterTrail = ArrayDeque<Pair<Float, Float>>(24)
    val lightningArcs = ArrayList<LightningArc>(16)
    val railBeams = ArrayList<RailBeam>(8)

    // Deferred removal queues
    private val pendingEnemyKills = ArrayList<Enemy>(32)
    private val pendingKillCrit = ArrayList<Boolean>(32)
    private val pendingPropRemovals = ArrayList<ArenaProp>(8)
    private var barrelsDetonatedThisTick = 0

    // Banner & Achievement Toast notifications
    var bannerText: String? = null
    var bannerSubText: String? = null
    var bannerColor: Int = 0xFF06B6D4.toInt()
    var bannerTimer: Float = 0f

    var achToastTitle: String? = null
    var achToastTimer: Float = 0f

    // Callbacks to GameView
    var onLevelUpNeeded: ((List<InRunUpgrade>) -> Unit)? = null
    var onBossChestOpened: ((List<InRunUpgrade>, Int, SpaceRelic?) -> Unit)? = null
    var onGameOver: ((wave: Int, kills: Int, gold: Int, newlyUnlocked: List<MysteryWeapon>) -> Unit)? = null

    private var pendingStartLevels = 0

    fun startNewRun(
        dailyChallenge: Boolean = false,
        coopHost: Boolean = false,
        coopClient: Boolean = false,
        bossRush: Boolean = false
    ) {
        playerClass = upgrades.selectedClass
        playerSkin = upgrades.selectedSkin
        isDailyChallengeRun = dailyChallenge
        isBossRushRun = bossRush
        bossesSlainThisRun = 0
        dailyRewardClaimedThisRun = false
        dailyModIndex = if (dailyChallenge) upgrades.getDailyChallenge().modifierIndex else -1

        isCoopActive = coopHost || coopClient
        isCoopHost = coopHost

        activeRelics.clear()
        if (!isDemoMode) {
            activeRelics.addAll(upgrades.equippedRelics)
        }
        quantumMagnetTimer = 6.0f
        freeRerollsLeft = 1
        rerollGoldCost = 30
        banishesLeft = 1
        banishedUpgradeIds.clear()

        overchargeZone = null
        isPlayerOvercharged = false
        ionStormTimer = 0f
        hazardMeteors.clear()
        fireTrailPatches.clear()
        lastWeatherWave = 1

        playerX = 0f
        playerY = 0f
        playerVx = 0f
        playerVy = 0f
        camX = 0f
        camY = 0f
        camKickX = 0f
        camKickY = 0f
        shakeIntensity = 0f
        hitStopTimer = 0f
        damageVignetteTimer = 0f
        squashX = 1f
        squashY = 1f
        cannonRecoil = 0f
        muzzleFlashTimer = 0f
        bankAmount = 0f

        p2X = 85f
        p2Y = 0f
        p2Vx = 0f
        p2Vy = 0f
        p2Downed = false
        p2ReviveProgress = 0f

        maxHp = (100f + upgrades.bonusMaxHp()) * upgrades.globalAchievementBonus()
        armor = upgrades.armorReduction()
        moveSpeed = 315f * upgrades.moveSpeedMultiplier()
        critChance = 0.08f + upgrades.bonusCritChance()
        dashMaxCooldown = 4.0f
        droneLevel = upgrades.droneLevel()
        hasSecondDrone = false

        when (playerClass) {
            HeroClass.VANGUARD -> {}
            HeroClass.PHANTOM -> {
                moveSpeed *= 1.30f
                critChance += 0.15f
                dashMaxCooldown = 2.0f
                maxHp *= 0.75f
            }
            HeroClass.VALKYRIE -> {
                droneLevel = max(droneLevel, 2)
                hasSecondDrone = true
                moveSpeed *= 1.08f
            }
            HeroClass.TITAN -> {
                maxHp *= 1.60f
                armor += 3.5f
            }
            HeroClass.NOVA -> {
                critChance += 0.06f
            }
        }
        hp = maxHp
        playerDisplayHp = maxHp
        p2MaxHp = maxHp
        p2Hp = maxHp
        p1Downed = false
        p1ReviveProgress = 0f
        p2Downed = false
        p2ReviveProgress = 0f
        p2InvulnTimer = 0.5f
        coopPausedByHost = false

        droneX = playerX + 68f
        droneY = playerY
        drone2X = playerX - 68f
        drone2Y = playerY

        invulnTimer = 0.5f
        playerHitFlash = 0f
        achToastTimer = 0f

        hasRegenShield = false
        shieldActive = false
        shieldCooldown = 0f
        reviveAvailable = upgrades.hasSecondChance()

        dashCooldown = 0f
        dashActiveTimer = 0f
        comboCount = 0
        maxCombo = 0
        comboTimer = 0f
        overdriveMeter = 0f
        overdriveTimer = 0f

        damage = 20f * upgrades.damageMultiplier()
        if (playerClass == HeroClass.NOVA) damage *= 1.12f
        fireRate = 2.5f * upgrades.fireRateMultiplier()
        fireCooldown = 0.25f
        projSpeed = 760f
        multishot = 1
        pierce = 0
        ricochet = 0
        critMultiplier = 1.75f + upgrades.bonusCritMultiplier()
        magnetRange = 150f * upgrades.magnetMultiplier()
        xpMult = upgrades.xpMultiplier()
        goldMult = upgrades.goldMultiplier() * (if (bossRush) 1.8f else 1.0f)
        frostSlow = false
        lifesteal = false
        corpseExplosion = false

        if (isDailyChallengeRun) {
            when (dailyModIndex) {
                0 -> fireRate *= 2.0f
                1 -> goldMult *= 2.0f
                2 -> critChance = (critChance + 0.25f).coerceAtMost(0.90f)
            }
        }

        level = if (bossRush) 10 else 1
        xp = 0
        xpToNext = computeXpToNext(level)
        runGold = 0
        kills = 0
        wave = 1
        waveTimer = 0f
        elapsedRunTime = 0f
        spawnTimer = 1.2f
        propSpawnTimer = 6.0f
        bossSpawnedThisWave = false
        treasureSpawnedThisWave = false
        isBossPhaseActive = false
        bossVictoryRestTimer = 0f
        tookDamageDuringBossPhase = false
        bossKillMilestoneIndex = 0
        nextBossKillMilestone = if (bossRush) 15 else computeBossKillMilestone(0)
        introducedEnemyTypes.clear()
        introducedEnemyTypes.add(EnemyType.SWARMER)

        activeWeapons.clear()
        ownedPassives.clear()
        ownedPassiveLevels.clear()
        evolvedWeapons.clear()
        weaponDamageMap.clear()
        enemies.clear()
        arenaProps.clear()
        projectiles.clear()
        enemyBullets.clear()
        pickups.clear()
        bossChests.clear()
        singularities.clear()
        meteors.clear()
        particles.clear()
        debrisGibs.clear()
        afterimages.clear()
        gridRipples.clear()
        scorchDecals.clear()
        floatingTexts.clear()
        thrusterTrail.clear()
        lightningArcs.clear()
        railBeams.clear()
        pendingEnemyKills.clear()
        pendingKillCrit.clear()
        pendingPropRemovals.clear()

        if (!isDemoMode) {
            audio.notifyMenuOrRestState(false)
        }
        val title = when {
            bossRush -> "وضع تحدي الزعماء!"
            isDailyChallengeRun -> "تحدي اليوم!"
            else -> "الموجة 1"
        }
        val bannerSub = when {
            bossRush -> "اختر 5 ترقيات وواجه الزعماء متتالين!"
            isDailyChallengeRun -> upgrades.getDailyChallenge().titleAr
            else -> "${playerClass.nameAr} • ${upgrades.selectedDifficulty.nameAr}"
        }
        showBanner(title, bannerSub, playerSkin.primaryColor, 2.4f)

        if (!coopClient && !isDemoMode) {
            pendingStartLevels = upgrades.startingBonusLevels() + (if (bossRush) 5 else 0)
            if (pendingStartLevels > 0) {
                pendingStartLevels--
                triggerLevelUpDraft()
            }
        }
    }

    fun canRerollDraft(): Boolean = freeRerollsLeft > 0 || upgrades.gold >= rerollGoldCost

    fun computeXpToNext(lvl: Int): Int {
        return (22.0 * Math.pow(1.28, (lvl - 1).coerceAtLeast(0).toDouble()) + lvl * 12.0).toInt()
    }

    fun computeBossKillMilestone(index: Int): Int = when (index) {
        0 -> 100
        1 -> 300
        2 -> 650
        else -> {
            val extraSteps = index - 2
            650 + extraSteps * 450 + (extraSteps * (extraSteps - 1) / 2) * 150
        }
    }

    fun rerollDraftCards(): List<InRunUpgrade>? {
        if (freeRerollsLeft > 0) {
            freeRerollsLeft--
        } else if (upgrades.spendGold(rerollGoldCost)) {
            rerollGoldCost += 15
        } else {
            return null
        }
        audio.playCoin()
        return upgrades.rollDraftOptions(activeWeapons, multishot, ownedPassives, evolvedWeapons, banishedUpgradeIds, ownedPassiveLevels)
    }

    fun banishDraftCard(card: InRunUpgrade): List<InRunUpgrade>? {
        if (banishesLeft <= 0) return null
        banishesLeft--
        banishedUpgradeIds.add(card.id)
        audio.hapticTick()
        return upgrades.rollDraftOptions(activeWeapons, multishot, ownedPassives, evolvedWeapons, banishedUpgradeIds, ownedPassiveLevels)
    }

    fun effectiveDpsEstimate(): Int {
        val berserk = if (activeRelics.contains(SpaceRelic.BERSERK_CHIP) && hp < maxHp * 0.4f) 1.4f else 1f
        val ocDmg = if (isPlayerOvercharged) 1.3f else 1f
        val ocRate = if (isPlayerOvercharged) 1.6f else 1f
        val avgCrit = 1f + critChance * (critMultiplier - 1f)
        return (damage * berserk * ocDmg * multishot * fireRate * ocRate * avgCrit).toInt()
    }

    fun triggerDash(): Boolean {
        if (isCoopActive && !isCoopHost) {
            coopManager?.sendClientInput(inputX, inputY, true)
            return true
        }
        if (dashCooldown > 0f || dashActiveTimer > 0f) return false
        dashCooldown = dashMaxCooldown
        dashActiveTimer = 0.18f
        invulnTimer = max(invulnTimer, 0.32f)
        afterimageSpawnTimer = 0f
        fireTrailSpawnTimer = 0f
        if (!isDemoMode) upgrades.addMissionProgress(0, 1, 0)

        val mag = hypot(inputX, inputY)
        if (mag > 0.1f) {
            dashDirX = inputX / mag
            dashDirY = inputY / mag
        } else {
            dashDirX = cos(playerAngle)
            dashDirY = sin(playerAngle)
        }

        addRipple(playerX, playerY, 220f)
        addParticle(Particle(playerX, playerY, 0f, 0f, 130f, playerSkin.primaryColor, 0.25f, 0.25f, isRing = true))
        for (e in enemies) {
            val dx = e.x - playerX
            val dy = e.y - playerY
            val d = hypot(dx, dy)
            if (d in 0.1f..170f) {
                e.x += (dx / d) * 65f
                e.y += (dy / d) * 65f
            }
        }
        audio.playDash()
        return true
    }

    fun applyInRunUpgrade(up: InRunUpgrade) {
        if (up.evolution != null) {
            evolvedWeapons.add(up.evolution)
            showBanner("تطور أسطوري!", up.evolution.nameAr, 0xFFF59E0B.toInt(), 2.6f)
            if (!isDemoMode) {
                upgrades.markEvolutionDiscovered(up.evolution)
                upgrades.tryUnlockAchievement(Achievement.FIRST_EVO)?.let { showAchievementToast(it) }
            }
        } else if (up.weapon != null) {
            val cur = activeWeapons[up.weapon] ?: 0
            activeWeapons[up.weapon] = (cur + 1).coerceAtMost(5)
        } else if (up.id == "fallback_heal_dmg") {
            hp = min(maxHp, hp + maxHp * 0.25f)
            damage *= 1.05f
        } else if (up.id == "fallback_gold_rate") {
            runGold += 35
            fireRate *= 1.05f
        } else if (up.id == "fallback_crit_heal") {
            critChance = (critChance + 0.03f).coerceAtMost(0.90f)
            hp = min(maxHp, hp + maxHp * 0.15f)
        } else {
            ownedPassives.add(up.id)
            ownedPassiveLevels[up.id] = ((ownedPassiveLevels[up.id] ?: 0) + 1).coerceAtMost(UpgradeSystem.MAX_PASSIVE_LEVEL)
            when (up.id) {
                "dmg_up" -> damage *= 1.25f
                "rate_up" -> fireRate *= 1.20f
                "crit_up" -> {
                    critChance = (critChance + 0.12f).coerceAtMost(0.85f)
                    critMultiplier += 0.25f
                }
                "magnet_up" -> magnetRange *= 1.35f
                "speed_up" -> moveSpeed *= 1.15f
                "hp_up" -> {
                    maxHp += 35f
                    hp = min(maxHp, hp + 45f)
                }
                "proj_speed" -> projSpeed *= 1.30f
                "pierce_up" -> pierce += 1
                "ricochet_up" -> ricochet += 1
                "shield_regen" -> {
                    hasRegenShield = true
                    shieldActive = true
                    shieldCooldown = 0f
                }
                "frost_shot" -> frostSlow = true
                "gold_rush" -> {
                    goldMult *= 1.25f
                    spawnGoldRing(8)
                }
                "lifesteal" -> lifesteal = true
                "corpse_boom" -> corpseExplosion = true
                "overclock" -> {
                    fireRate *= 1.35f
                    damage *= 1.20f
                }
                "multishot" -> multishot += 1
            }
        }

        if (pendingStartLevels > 0) {
            pendingStartLevels--
            triggerLevelUpDraft()
        }
    }

    private fun showAchievementToast(ach: Achievement) {
        achToastTitle = "🏆 إنجاز: ${ach.titleAr} (+${ach.rewardGold}🪙)"
        achToastTimer = 3.2f
        audio.playUnlock()
    }

    fun update(dt: Float) {
        if (isCoopActive && !isCoopHost) {
            coopManager?.sendClientInput(inputX, inputY, false)
            applyCoopClientSnapshot(dt)
            return
        }

        if (hitStopTimer > 0f) {
            hitStopTimer -= dt
            return
        }

        barrelsDetonatedThisTick = 0
        elapsedRunTime += dt
        if (bannerTimer > 0f) bannerTimer -= dt
        if (achToastTimer > 0f) achToastTimer -= dt
        if (invulnTimer > 0f) invulnTimer -= dt
        if (playerHitFlash > 0f) playerHitFlash -= dt
        if (cannonRecoil > 0f) cannonRecoil = max(0f, cannonRecoil - dt * 6.5f)
        if (muzzleFlashTimer > 0f) muzzleFlashTimer = max(0f, muzzleFlashTimer - dt)
        if (shakeIntensity > 0f) shakeIntensity = max(0f, shakeIntensity - dt * 36f)
        if (damageVignetteTimer > 0f) damageVignetteTimer = max(0f, damageVignetteTimer - dt)

        val dashRecoveryMult = if (ionStormTimer > 0f) 2.5f else 1.0f
        if (dashCooldown > 0f) dashCooldown = max(0f, dashCooldown - dt * dashRecoveryMult)

        if (playerDisplayHp > hp) {
            playerDisplayHp = max(hp, playerDisplayHp - maxHp * 0.65f * dt)
        } else {
            playerDisplayHp = hp
        }

        val kickDecay = 1f - min(1f, 14f * dt)
        camKickX *= kickDecay
        camKickY *= kickDecay

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) comboCount = 0
        }
        if (overdriveTimer > 0f) {
            overdriveTimer -= dt
            overdriveMeter = (overdriveTimer / 5.0f) * 100f
            if (overdriveTimer <= 0f) overdriveMeter = 0f
        }

        if (hasRegenShield && !shieldActive) {
            shieldCooldown -= dt
            if (shieldCooldown <= 0f) {
                shieldActive = true
                spawnParticles(playerX, playerY, 0xFF38BDF8.toInt(), 10, 120f)
            }
        }

        // Valkyrie passive HP regeneration (+3 HP/sec)
        if (playerClass == HeroClass.VALKYRIE && hp > 0f && hp < maxHp) {
            valkyrieHealTimer -= dt
            if (valkyrieHealTimer <= 0f) {
                valkyrieHealTimer = 1.0f
                hp = min(maxHp, hp + 3f)
            }
        }

        // Relic: Quantum Magnet (global gold pull every 6s)
        if (activeRelics.contains(SpaceRelic.QUANTUM_MAGNET)) {
            quantumMagnetTimer -= dt
            if (quantumMagnetTimer <= 0f) {
                quantumMagnetTimer = 6.0f
                for (pk in pickups) {
                    if (pk.isGold) pk.magnetized = true
                }
            }
        }

        // Relic: Chrono Dilator (slow nearby enemies when HP < 35%)
        if (activeRelics.contains(SpaceRelic.CHRONO_DILATOR) && hp < maxHp * 0.35f) {
            for (e in enemies) {
                if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= 340f) {
                    e.slowTimer = max(e.slowTimer, 0.4f)
                }
            }
        }

        updateWaveDirector(dt)
        updateWeatherAndZones(dt)
        updateProps(dt)
        updatePlayer(dt)
        if (isCoopActive && isCoopHost) updateCoopP2(dt)
        updateDrone(dt)
        updateWeapons(dt)
        updateEnemies(dt)
        updateProjectiles(dt)
        updateEnemyBullets(dt)
        updatePickups(dt)
        flushPendingRemovals()
        updateEffects(dt)

        val camLerp = 1f - kotlin.math.exp(-10f * dt)
        camX += (playerX - camX) * camLerp
        camY += (playerY - camY) * camLerp

        if (isCoopActive && isCoopHost) {
            coopManager?.sendHostState(this)
        }
    }

    private fun updateWeatherAndZones(dt: Float) {
        // Trigger Arena Weather every 2 waves starting at Wave 2
        if (wave >= 2 && wave != lastWeatherWave && wave % 2 == 0) {
            lastWeatherWave = wave
            when ((wave / 2) % 3) {
                1 -> {
                    val a = Random.nextFloat() * 2f * PI.toFloat()
                    overchargeZone = OverchargeZone(playerX + cos(a) * 180f, playerY + sin(a) * 180f)
                    showBanner("منطقة الشحن الفائق!", "قف داخل الدائرة الزرقاء لمضاعفة قوتك!", 0xFF06B6D4.toInt(), 2.4f)
                }
                2 -> {
                    for (i in 0 until 5) {
                        val a = Random.nextFloat() * 2f * PI.toFloat()
                        val d = 90f + Random.nextFloat() * 280f
                        hazardMeteors.add(HazardMeteor(playerX + cos(a) * d, playerY + sin(a) * d))
                    }
                    showBanner("عاصفة النيازك!", "احذر الدوائر الحمراء على الأرض!", 0xFFFB923C.toInt(), 2.4f)
                }
                else -> {
                    ionStormTimer = 8.0f
                    ionStrikeTick = 0.2f
                    dashCooldown = 0f
                    showBanner("عاصفة أيونية!", "صواعق مساندة وشحن اندفاع فوري!", 0xFF38BDF8.toInt(), 2.4f)
                }
            }
        }

        // Overcharge Zone check
        val oz = overchargeZone
        if (oz != null) {
            oz.life -= dt
            isPlayerOvercharged = hypot(playerX - oz.x, playerY - oz.y) <= oz.radius
            if (oz.life <= 0f) {
                overchargeZone = null
                isPlayerOvercharged = false
            }
        } else {
            isPlayerOvercharged = false
        }

        // Ion Storm strikes
        if (ionStormTimer > 0f) {
            ionStormTimer -= dt
            ionStrikeTick -= dt
            if (ionStrikeTick <= 0f && enemies.isNotEmpty()) {
                ionStrikeTick = 1.05f
                val target = enemies[Random.nextInt(enemies.size)]
                if (!target.isDead) {
                    lightningArcs.add(LightningArc(listOf((target.x + 30f) to (target.y - 420f), target.x to target.y), color = 0xFF38BDF8.toInt()))
                    target.stunTimer = max(target.stunTimer, 0.8f)
                    damageEnemy(target, damage * 2.2f, true, 0f, 0f, "العاصفة الأيونية")
                    audio.playRailgun()
                }
            }
        }

        // Hazard Meteors
        for (i in hazardMeteors.indices.reversed()) {
            val hm = hazardMeteors[i]
            hm.timer -= dt
            if (hm.timer <= 0f) {
                addScorch(hm.x, hm.y, hm.radius * 0.85f, 0xFFFB923C.toInt())
                addParticle(Particle(hm.x, hm.y, 0f, 0f, hm.radius, 0xFFFB923C.toInt(), 0.34f, 0.34f, isRing = true))
                addRipple(hm.x, hm.y, hm.radius * 1.35f)
                spawnParticles(hm.x, hm.y, 0xFFEF4444.toInt(), 12, 240f)
                audio.playNova()
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - hm.x, e.y - hm.y) <= hm.radius + e.radius) {
                        damageEnemy(e, damage * 3.5f, true, 0f, 0f, "عاصفة النيازك")
                    }
                }
                if (hypot(playerX - hm.x, playerY - hm.y) <= hm.radius + playerRadius * 0.6f) {
                    damagePlayer(18f)
                }
                hazardMeteors.removeAt(i)
            }
        }

        // Nova Ship Fire Trail Patches
        for (i in fireTrailPatches.indices.reversed()) {
            val fp = fireTrailPatches[i]
            fp.life -= dt
            fp.tickTimer -= dt
            if (fp.tickTimer <= 0f) {
                fp.tickTimer = 0.30f
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - fp.x, e.y - fp.y) <= fp.radius + e.radius) {
                        damageEnemy(e, damage * 0.65f, false, 0f, 0f, "مسار نوفا")
                    }
                }
            }
            if (fp.life <= 0f) fireTrailPatches.removeAt(i)
        }
    }

    private fun updateCoopP2(dt: Float) {
        val cm = coopManager ?: return
        if (p2InvulnTimer > 0f) p2InvulnTimer -= dt

        // Mutual Revive: P1 revives downed P2 (3.0s)
        if (p2Downed) {
            if (!p1Downed && hypot(playerX - p2X, playerY - p2Y) <= 90f) {
                p2ReviveProgress += dt
                if (p2ReviveProgress >= 3.0f) {
                    p2Downed = false
                    p2Hp = p2MaxHp * 0.5f
                    p2ReviveProgress = 0f
                    p2InvulnTimer = 1.8f
                    audio.playLevelUp()
                    showBanner("تم إنعاش الشريك!", "عودة للقتال بـ 50% صحة!", 0xFF10B981.toInt(), 1.8f)
                }
            } else {
                p2ReviveProgress = max(0f, p2ReviveProgress - dt * 0.35f)
            }
            return
        }

        // Mutual Revive: P2 revives downed P1 (3.0s)
        if (p1Downed) {
            if (hypot(p2X - playerX, p2Y - playerY) <= 90f) {
                p1ReviveProgress += dt
                if (p1ReviveProgress >= 3.0f) {
                    p1Downed = false
                    hp = maxHp * 0.5f
                    p1ReviveProgress = 0f
                    invulnTimer = 1.8f
                    audio.playLevelUp()
                    showBanner("تم إنعاش المضيف!", "عودة للقتال بـ 50% صحة!", 0xFF06B6D4.toInt(), 1.8f)
                }
            } else {
                p1ReviveProgress = max(0f, p1ReviveProgress - dt * 0.35f)
            }
        }

        if (cm.remoteDashRequested.compareAndSet(true, false)) {
            val ix = cm.remoteInputX
            val iy = cm.remoteInputY
            val mag = hypot(ix, iy)
            val dx = if (mag > 0.05f) ix / mag else cos(p2Angle)
            val dy = if (mag > 0.05f) iy / mag else sin(p2Angle)
            p2X += dx * 165f
            p2Y += dy * 165f
            p2InvulnTimer = max(p2InvulnTimer, 0.30f)
            afterimages.add(Afterimage(p2X, p2Y, p2Angle))
        }

        p2Vx = cm.remoteInputX * moveSpeed
        p2Vy = cm.remoteInputY * moveSpeed
        p2X += p2Vx * dt
        p2Y += p2Vy * dt
        if (hypot(p2Vx, p2Vy) > 15f) {
            p2Angle = atan2(p2Vy, p2Vx)
        }

        p2FireCooldown -= dt
        if (p2FireCooldown <= 0f && enemies.isNotEmpty()) {
            var nearest: Enemy? = null
            var bestD = 750f
            for (e in enemies) {
                if (e.isDead) continue
                val d = hypot(e.x - p2X, e.y - p2Y)
                if (d < bestD) {
                    bestD = d
                    nearest = e
                }
            }
            if (nearest != null) {
                p2FireCooldown = 1f / fireRate
                val a = atan2(nearest.y - p2Y, nearest.x - p2X)
                p2Angle = a
                projectiles.add(
                    Projectile(
                        x = p2X + cos(a) * 20f,
                        y = p2Y + sin(a) * 20f,
                        vx = cos(a) * projSpeed,
                        vy = sin(a) * projSpeed,
                        damage = damage * 0.85f,
                        radius = 7f,
                        pierceLeft = pierce,
                        ricochetLeft = 0,
                        isCrit = false,
                        color = 0xFF10B981.toInt(),
                        weaponTag = "الشريك"
                    )
                )
            }
        }
    }

    fun damageCoopP2(rawAmount: Float) {
        if (!isCoopActive || !isCoopHost || p2Downed || p2InvulnTimer > 0f) return
        val mitigated = max(2f, rawAmount - armor)
        p2Hp -= mitigated
        p2InvulnTimer = 0.50f
        if (p2Hp <= 0f) {
            p2Hp = 0f
            p2Downed = true
            p2ReviveProgress = 0f
            if (p1Downed) {
                triggerCoopGameOver()
            } else {
                showBanner("سقط الشريك!", "اقترب منه 3 ثوانٍ لإنعاشه!", 0xFFEF4444.toInt(), 2.2f)
            }
        }
    }

    private fun triggerCoopGameOver() {
        hp = 0f
        p2Hp = 0f
        isBossPhaseActive = false
        audio.notifyMenuOrRestState(true)
        val unlocked = if (isDemoMode) emptyList() else upgrades.recordRunEnd(runGold, wave, kills, isBossRushRun, bossesSlainThisRun)
        if (!isDemoMode) {
            onGameOver?.invoke(wave, kills, runGold, unlocked)
        }
    }

    private fun applyCoopClientSnapshot(dt: Float) {
        val raw = coopManager?.latestStatePacket ?: return
        try {
            val sections = raw.removePrefix("ST:").split("|")
            val header = sections[0].split(",")
            if (header.size >= 18) {
                val lerpT = (1f - kotlin.math.exp(-16f * dt)).coerceIn(0.15f, 1f)
                val targetP1X = header[0].toFloat()
                val targetP1Y = header[1].toFloat()
                playerX += (targetP1X - playerX) * lerpT
                playerY += (targetP1Y - playerY) * lerpT
                hp = header[2].toFloat()
                maxHp = header[3].toFloat().coerceAtLeast(1f)
                p1Downed = header[4] == "1"
                p1ReviveProgress = header[5].toFloat()

                val targetP2X = header[6].toFloat()
                val targetP2Y = header[7].toFloat()
                p2X += (targetP2X - p2X) * lerpT
                p2Y += (targetP2Y - p2Y) * lerpT
                p2Hp = header[8].toFloat()
                p2MaxHp = header[9].toFloat().coerceAtLeast(1f)
                p2Downed = header[10] == "1"
                p2ReviveProgress = header[11].toFloat()

                wave = header[12].toInt()
                kills = header[13].toInt()
                runGold = header[14].toInt()
                coopPausedByHost = header[15] == "1"
                playerAngle = header[16].toFloat()
                p2Angle = header[17].toFloat()
            }
            enemies.clear()
            if (sections.size > 1 && sections[1].isNotEmpty()) {
                val eTokens = sections[1].split(";")
                var idx = 1
                for (tok in eTokens) {
                    val f = tok.split(",")
                    if (f.size >= 3) {
                        val t = EnemyType.entries.getOrElse(f[0].toIntOrNull() ?: 0) { EnemyType.SWARMER }
                        val ex = f[1].toFloatOrNull() ?: continue
                        val ey = f[2].toFloatOrNull() ?: continue
                        enemies.add(Enemy(idx++, t, ex, ey, t.baseHp, t.baseHp, t.baseSpeed, t.radius))
                    }
                }
            }
            projectiles.clear()
            if (sections.size > 2 && sections[2].isNotEmpty()) {
                val pTokens = sections[2].split(";")
                for (tok in pTokens) {
                    val f = tok.split(",")
                    if (f.size >= 3) {
                        val px = f[0].toFloatOrNull() ?: continue
                        val py = f[1].toFloatOrNull() ?: continue
                        val col = f[2].toIntOrNull() ?: 0xFF06B6D4.toInt()
                        projectiles.add(Projectile(px, py, 0f, 0f, 0f, 6f, 0, 0, false, color = col))
                    }
                }
            }
            // Client camera follows P2!
            val camLerp = 1f - kotlin.math.exp(-12f * dt)
            camX += (p2X - camX) * camLerp
            camY += (p2Y - camY) * camLerp
        } catch (_: Exception) {
        }
    }

    private fun updateDrone(dt: Float) {
        if (droneLevel <= 0) return
        droneAngle += (2.4f + droneLevel * 0.4f) * dt
        droneX = playerX + cos(droneAngle) * 72f
        droneY = playerY + sin(droneAngle) * 72f
        drone2X = playerX + cos(droneAngle + PI.toFloat()) * 72f
        drone2Y = playerY + sin(droneAngle + PI.toFloat()) * 72f

        val pullR = 175f + droneLevel * 45f
        for (pk in pickups) {
            if (!pk.magnetized) {
                val d1 = hypot(pk.x - droneX, pk.y - droneY)
                val d2 = if (hasSecondDrone) hypot(pk.x - drone2X, pk.y - drone2Y) else Float.MAX_VALUE
                if (min(d1, d2) <= pullR) pk.magnetized = true
            }
        }

        droneFireTimer -= dt
        if (droneFireTimer <= 0f && enemies.isNotEmpty()) {
            val target = findBestTarget(600f)
            if (target != null) {
                droneFireTimer = max(0.32f, 1.05f - droneLevel * 0.20f)
                val a1 = atan2(target.y - droneY, target.x - droneX)
                projectiles.add(
                    Projectile(
                        x = droneX,
                        y = droneY,
                        vx = cos(a1) * 680f,
                        vy = sin(a1) * 680f,
                        damage = damage * (0.55f + droneLevel * 0.20f),
                        radius = 5.5f,
                        pierceLeft = 0,
                        ricochetLeft = 0,
                        isCrit = false,
                        color = 0xFF38BDF8.toInt(),
                        weaponTag = "الدرون"
                    )
                )
                if (hasSecondDrone) {
                    val a2 = atan2(target.y - drone2Y, target.x - drone2X)
                    projectiles.add(
                        Projectile(
                            x = drone2X,
                            y = drone2Y,
                            vx = cos(a2) * 680f,
                            vy = sin(a2) * 680f,
                            damage = damage * 0.65f,
                            radius = 5.5f,
                            pierceLeft = 0,
                            ricochetLeft = 0,
                            isCrit = false,
                            color = 0xFF10B981.toInt(),
                            weaponTag = "الدرون"
                        )
                    )
                }
            }
        }
    }

    private fun enterBossPhase() {
        val anyBossAlive = enemies.any { !it.isDead && it.isBoss }
        bossSpawnedThisWave = true
        isBossPhaseActive = true
        tookDamageDuringBossPhase = false
        waveTimer = 0f
        spawnTimer = 2.6f
        if (!anyBossAlive) {
            val archetype = BossArchetype.entries[bossesSlainThisRun % BossArchetype.entries.size]
            val isMega = archetype == BossArchetype.OVERLORD || (bossesSlainThisRun % 2 == 1)
            val bossType = if (isMega) EnemyType.MEGA_BOSS else EnemyType.MINI_BOSS
            spawnEnemy(bossType, allowElite = false, forcedArchetype = archetype)
            audio.playBossSiren()
            shakeIntensity = 18f
            val subText = when (archetype) {
                BossArchetype.JUGGERNAUT -> "المندفع العملاق — راقب خط الليزر الأحمر!"
                BossArchetype.VOID_WEAVER -> "ناسج الفراغ — تفادَ الحلقات الحلزونية!"
                BossArchetype.OVERLORD -> "السيد الأعلى — احذر مناطق الانفجار!"
                BossArchetype.PHANTOM -> "الشبح المخادع — ينتقل خلفك مع نسخ مرايا!"
                BossArchetype.SOLAR_TITAN -> "عملاق الشمس — شعاع ليزر كاسح ودرع مداري!"
            }
            showBanner("زعيم عملاق: ${archetype.nameAr}!", subText, archetype.color, 3.2f)
        }
        if (!isDemoMode) {
            audio.notifyBossPhaseStart()
        }
    }

    private fun resolveBossPhase() {
        if (!isBossPhaseActive) return
        isBossPhaseActive = false
        bossVictoryRestTimer = 2.5f
        waveTimer = 0f
        bossesSlainThisRun++
        bossKillMilestoneIndex++
        nextBossKillMilestone = if (isBossRushRun) {
            kills + 20
        } else {
            max(kills + 80, computeBossKillMilestone(bossKillMilestoneIndex))
        }
        if (!isDemoMode) {
            if (!tookDamageDuringBossPhase) {
                upgrades.tryUnlockAchievement(Achievement.FLAWLESS_BOSS)?.let { showAchievementToast(it) }
            }
            if (isBossRushRun && bossesSlainThisRun >= 3) {
                upgrades.tryUnlockAchievement(Achievement.BOSS_RUSH_3)?.let { showAchievementToast(it) }
            }
            audio.notifyBossPhaseEnd()
            audio.notifyMenuOrRestState(true)
        }
        showBanner("تم القضاء على الزعيم!", "الهدف التالي: $nextBossKillMilestone قتلة", 0xFF10B981.toInt(), 2.5f)
    }

    private fun advanceToNextWave() {
        waveTimer = 0f
        val prevBiome = biomeIndex
        wave++
        bossSpawnedThisWave = false
        treasureSpawnedThisWave = false

        if (isDailyChallengeRun && wave >= 10 && !dailyRewardClaimedThisRun) {
            dailyRewardClaimedThisRun = true
            val bonus = upgrades.completeDailyChallenge()
            if (bonus > 0) {
                runGold += bonus
                audio.playChest()
                showBanner("تم إنجاز تحدي اليوم!", "+$bonus 🪙 مكافأة يومية!", 0xFFF59E0B.toInt(), 3.2f)
            }
        }

        val unlocked = if (isDemoMode) emptyList() else upgrades.checkWaveUnlock(wave)
        if (unlocked.isNotEmpty()) {
            audio.playUnlock()
            showBanner(
                "سلاح سري جديد!",
                unlocked.joinToString(" • ") { it.nameAr },
                0xFFF59E0B.toInt(),
                3.2f
            )
        }

        if (isBossRushRun) {
            enterBossPhase()
        } else if (unlocked.isEmpty()) {
            if (biomeIndex != prevBiome) {
                val bName = if (biomeIndex == 1) "منطقة الحمم القرمزية" else "أعماق الفراغ الكوني"
                showBanner("بيئة جديدة!", bName, 0xFFA855F7.toInt(), 2.8f)
            } else {
                showBanner("الموجة $wave", "تشتد المعركة!", 0xFF06B6D4.toInt(), 2.0f)
            }
        }
    }

    private fun updateWaveDirector(dt: Float) {
        val hasAliveBoss = enemies.any { !it.isDead && it.isBoss } || pendingEnemyKills.any { it.isBoss }

        if (hasAliveBoss && !isBossPhaseActive) {
            isBossPhaseActive = true
            bossSpawnedThisWave = true
            if (!isDemoMode) audio.notifyBossPhaseStart()
        } else if (isBossPhaseActive && !hasAliveBoss) {
            resolveBossPhase()
        }

        // 1. Dedicated BOSS_PHASE: freeze wave timer & kill-milestone, block extra bosses, cap minions at 5
        if (isBossPhaseActive) {
            val activeMinions = enemies.count { !it.isDead && !it.isBoss }
            if (activeMinions < 5) {
                spawnTimer -= dt
                if (spawnTimer <= 0f) {
                    spawnTimer = 3.4f
                    spawnEnemy(EnemyType.SWARMER, allowElite = false)
                }
            }
            return
        }

        // 2. Post-Boss 2.5s victory breather before advancing to next wave
        if (bossVictoryRestTimer > 0f) {
            bossVictoryRestTimer -= dt
            if (bossVictoryRestTimer <= 0f) {
                bossVictoryRestTimer = 0f
                if (!isDemoMode) audio.notifyMenuOrRestState(false)
                advanceToNextWave()
            }
            return
        }

        // 3. Escalating Kill-Milestone Boss Trigger (100, 300, 650, +450, +600...) or Boss Rush
        if ((!isBossRushRun && kills >= nextBossKillMilestone) || (isBossRushRun && !bossSpawnedThisWave)) {
            enterBossPhase()
            return
        }

        waveTimer += dt
        if (waveTimer >= waveDuration) {
            advanceToNextWave()
            if (isBossPhaseActive) return
        }

        if (!treasureSpawnedThisWave && wave % 4 == 0) {
            treasureSpawnedThisWave = true
            spawnEnemy(EnemyType.TREASURE_DRONE)
            showBanner("درون الكنز!", "دمّره قبل هروبه!", 0xFFFACC15.toInt(), 2.5f)
        }

        val spawnInterval = when {
            elapsedRunTime < 10f -> 1.45f
            else -> max(0.24f, 1.15f - wave * 0.065f)
        }

        spawnTimer -= dt
        if (spawnTimer <= 0f && enemies.size < 95) {
            spawnTimer = spawnInterval
            val packCount = if (elapsedRunTime < 10f) 1 else 1 + (wave / 4).coerceAtMost(3)
            for (i in 0 until packCount) {
                spawnEnemy(pickEnemyTypeForWave())
            }
        }
    }

    private fun updateProps(dt: Float) {
        propSpawnTimer -= dt
        if (propSpawnTimer <= 0f && arenaProps.size < 5) {
            propSpawnTimer = 10.5f
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val dist = 260f + Random.nextFloat() * 220f
            val type = when (Random.nextInt(10)) {
                in 0..4 -> PropType.PLASMA_BARREL
                in 5..7 -> PropType.GIANT_MAGNET
                else -> PropType.EMP_BOMB
            }
            arenaProps.add(ArenaProp(nextPropId++, type, playerX + cos(a) * dist, playerY + sin(a) * dist))
        }

        for (i in arenaProps.indices) {
            val prop = arenaProps[i]
            if (prop.hasExploded) continue
            prop.pulsePhase += dt * 4f
            if (prop.type != PropType.PLASMA_BARREL && hypot(playerX - prop.x, playerY - prop.y) <= playerRadius + 28f) {
                prop.hasExploded = true
                pendingPropRemovals.add(prop)
                if (prop.type == PropType.GIANT_MAGNET) {
                    for (pk in pickups) pk.magnetized = true
                    audio.playUnlock()
                    showBanner("مغناطيس عملاق!", "جذب جميع الجواهر والذهب!", 0xFF06B6D4.toInt(), 1.6f)
                } else if (prop.type == PropType.EMP_BOMB) {
                    addRipple(prop.x, prop.y, 480f)
                    addParticle(Particle(prop.x, prop.y, 0f, 0f, 380f, 0xFF38BDF8.toInt(), 0.45f, 0.45f, isRing = true))
                    for (e in enemies) {
                        e.stunTimer = 4.0f
                        e.slowTimer = 4.0f
                    }
                    audio.playNova()
                    showBanner("قنبلة كهرومغناطيسية!", "تجميد جميع الأعداء 4 ثوانٍ!", 0xFF38BDF8.toInt(), 1.8f)
                }
            }
        }
    }

    fun detonateBarrel(prop: ArenaProp) {
        if (prop.hasExploded || barrelsDetonatedThisTick >= MAX_BARRELS_PER_TICK) return
        prop.hasExploded = true
        barrelsDetonatedThisTick++
        pendingPropRemovals.add(prop)

        if (!isDemoMode) {
            upgrades.recordBarrelExplosion()?.let { showAchievementToast(it) }
        }

        val blastR = 230f
        addScorch(prop.x, prop.y, 78f, 0xFFFB923C.toInt())
        addParticle(Particle(prop.x, prop.y, 0f, 0f, blastR, 0xFFFB923C.toInt(), 0.36f, 0.36f, isRing = true))
        addRipple(prop.x, prop.y, blastR * 1.4f)
        spawnParticles(prop.x, prop.y, 0xFFF59E0B.toInt(), 16, 280f)
        shakeIntensity = max(shakeIntensity, 12f)
        audio.playNova()

        for (e in enemies) {
            if (e.isDead) continue
            val dx = e.x - prop.x
            val dy = e.y - prop.y
            val d = hypot(dx, dy)
            if (d <= blastR + e.radius && d > 0.1f) {
                damageEnemy(e, damage * 4.5f, true, (dx / d) * 340f, (dy / d) * 340f, "برميل بلازما")
            }
        }
    }

    private fun pickEnemyTypeForWave(): EnemyType {
        if (isDailyChallengeRun && dailyModIndex == 0 && (elapsedRunTime >= 35f || kills >= 35) && Random.nextFloat() < 0.40f) {
            return EnemyType.BOMBER
        }
        if (isDailyChallengeRun && dailyModIndex == 2 && (elapsedRunTime >= 15f || kills >= 15) && Random.nextFloat() < 0.45f) {
            return EnemyType.DASHER
        }
        // Staged Enemy Introduction based on elapsed time & kills
        val roster = mutableListOf(EnemyType.SWARMER, EnemyType.SWARMER, EnemyType.SWARMER)
        if (elapsedRunTime >= 15f || kills >= 15) {
            roster.add(EnemyType.DASHER); roster.add(EnemyType.DASHER)
        }
        if (elapsedRunTime >= 40f || kills >= 45) {
            roster.add(EnemyType.SNIPER); roster.add(EnemyType.SNIPER)
        }
        if (elapsedRunTime >= 65f || kills >= 80) {
            roster.add(EnemyType.TANK)
        }
        if (elapsedRunTime >= 90f || kills >= 130) {
            roster.add(EnemyType.SPLITTER)
        }
        if (elapsedRunTime >= 115f || kills >= 180) {
            roster.add(EnemyType.SHIELDBEARER)
        }
        if (elapsedRunTime >= 140f || kills >= 240) {
            roster.add(EnemyType.BOMBER)
        }
        return roster[Random.nextInt(roster.size)]
    }

    private fun spawnEnemy(
        type: EnemyType,
        allowElite: Boolean = true,
        forcedArchetype: BossArchetype? = null
    ) {
        if ((type == EnemyType.MINI_BOSS || type == EnemyType.MEGA_BOSS) && enemies.any { !it.isDead && it.isBoss }) {
            return
        }
        val angle = Random.nextFloat() * (2f * PI.toFloat())
        val dist = max(viewWidth, viewHeight) * 0.62f + 80f
        val ex = playerX + cos(angle) * dist
        val ey = playerY + sin(angle) * dist

        // Sub-linear dynamic scaling based on BOTH elapsed time AND player level/upgrades
        val timeFactor = Math.pow((elapsedRunTime / 60f).toDouble(), 0.75).toFloat()
        val playerFactor = (level - 1) * 0.08f + activeWeapons.values.sum() * 0.03f
        val rushMult = if (isBossRushRun) (1.35f + bossesSlainThisRun * 0.25f) else 1f
        val hpScale = (1f + timeFactor * 0.45f + playerFactor * 0.35f) * upgrades.selectedDifficulty.enemyHpMult * rushMult
        val speedScale = 1f + min(0.45f, timeFactor * 0.12f + (level - 1) * 0.01f)

        val isNormalMob = allowElite && type != EnemyType.MINI_BOSS && type != EnemyType.MEGA_BOSS && type != EnemyType.TREASURE_DRONE
        val eliteChance = 0.04f + upgrades.selectedDifficulty.eliteChanceBonus + min(0.14f, elapsedRunTime / 600f + level * 0.004f)
        val makeElite = isNormalMob && (elapsedRunTime >= 25f || kills >= 25) && Random.nextFloat() < eliteChance

        val hp = type.baseHp * hpScale * (if (makeElite) 2.6f else 1f)
        val spawnRadius = when {
            forcedArchetype == BossArchetype.OVERLORD -> 96f
            forcedArchetype != null -> 84f
            makeElite -> type.radius * 1.25f
            else -> type.radius
        }
        val e = Enemy(
            id = nextEnemyId++,
            type = type,
            x = ex,
            y = ey,
            hp = hp,
            maxHp = hp,
            speed = type.baseSpeed * speedScale,
            radius = spawnRadius
        )
        e.bossArchetype = forcedArchetype
        e.spawnAnim = 0.35f
        if (makeElite) {
            e.isElite = true
            val mods = arrayOf("سريع", "مغناطيسي", "منقسم")
            e.eliteMod = mods[Random.nextInt(mods.size)]
            if (e.eliteMod == "سريع") e.speed *= 1.32f
        }
        if (!isDemoMode && isNormalMob && introducedEnemyTypes.add(type)) {
            showBanner("عدو جديد: ${type.nameAr}", type.tipAr, type.color, 2.5f)
        }
        enemies.add(e)
    }

    private fun updatePlayer(dt: Float) {
        if (p1Downed) {
            playerVx = 0f
            playerVy = 0f
            return
        }
        if (dashActiveTimer > 0f) {
            dashActiveTimer -= dt
            playerVx = dashDirX * 1120f
            playerVy = dashDirY * 1120f
            playerX += playerVx * dt
            playerY += playerVy * dt
            playerAngle = atan2(playerVy, playerVx)
            afterimageSpawnTimer -= dt
            if (afterimageSpawnTimer <= 0f) {
                afterimageSpawnTimer = 0.032f
                afterimages.add(Afterimage(playerX, playerY, playerAngle))
            }
            if (playerClass == HeroClass.NOVA) {
                fireTrailSpawnTimer -= dt
                if (fireTrailSpawnTimer <= 0f) {
                    fireTrailSpawnTimer = 0.045f
                    if (fireTrailPatches.size >= 20) fireTrailPatches.removeAt(0)
                    fireTrailPatches.add(FireTrailPatch(playerX, playerY))
                }
            }
            squashX = 1.24f
            squashY = 0.78f
        } else {
            val targetVx = inputX * moveSpeed
            val targetVy = inputY * moveSpeed
            val accel = 14f * dt
            playerVx += (targetVx - playerVx) * min(1f, accel)
            playerVy += (targetVy - playerVy) * min(1f, accel)

            playerX += playerVx * dt
            playerY += playerVy * dt

            val speedMag = hypot(playerVx, playerVy)
            if (speedMag > 15f) {
                val targetA = atan2(playerVy, playerVx)
                var diff = targetA - playerAngle
                while (diff > PI) diff -= (2f * PI).toFloat()
                while (diff < -PI) diff += (2f * PI).toFloat()
                bankAmount += (diff.coerceIn(-1f, 1f) - bankAmount) * min(1f, 12f * dt)
                playerAngle = targetA
                val stretch = (speedMag / moveSpeed).coerceIn(0f, 1f) * 0.14f
                squashX = 1f + stretch
                squashY = 1f - stretch * 0.65f
                if (thrusterTrail.size >= 18) thrusterTrail.removeFirst()
                thrusterTrail.addLast(playerX to playerY)
            } else {
                bankAmount += (0f - bankAmount) * min(1f, 10f * dt)
                squashX += (1f - squashX) * min(1f, 12f * dt)
                squashY += (1f - squashY) * min(1f, 12f * dt)
                if (thrusterTrail.isNotEmpty() && Random.nextFloat() < 0.35f) {
                    thrusterTrail.removeFirst()
                }
            }
        }

        val target = findBestTarget(900f)
        cannonAngle = if (target != null) atan2(target.y - playerY, target.x - playerX) else playerAngle

        var effRate = fireRate
        if (isOverdriveActive) effRate *= 2.0f
        if (isPlayerOvercharged) effRate *= 1.6f
        fireCooldown -= dt
        if (fireCooldown <= 0f && target != null) {
            firePrimaryWeapon(target)
            fireCooldown = 1f / effRate
        }
    }

    private fun findBestTarget(maxRange: Float): Enemy? {
        var best: Enemy? = null
        var bestScore = Float.MAX_VALUE
        for (e in enemies) {
            if (e.isDead) continue
            val d = hypot(e.x - playerX, e.y - playerY)
            if (d > maxRange) continue
            val threatBonus = if (e.isBoss) 0.85f else 1f
            val score = d * threatBonus
            if (score < bestScore) {
                bestScore = score
                best = e
            }
        }
        return best
    }

    private fun firePrimaryWeapon(target: Enemy) {
        val baseAngle = atan2(target.y - playerY, target.x - playerX)
        cannonAngle = baseAngle
        cannonRecoil = 1.0f
        muzzleFlashTimer = 0.055f
        camKickX -= cos(baseAngle) * 3.5f
        camKickY -= sin(baseAngle) * 3.5f

        var outDmg = damage
        if (activeRelics.contains(SpaceRelic.BERSERK_CHIP) && hp < maxHp * 0.40f) outDmg *= 1.40f
        if (isPlayerOvercharged) outDmg *= 1.30f

        val isEcho = activeRelics.contains(SpaceRelic.ECHO_CORE) && Random.nextFloat() < 0.20f
        val volleyPasses = if (isEcho) 2 else 1
        val isNovaSplash = playerClass == HeroClass.NOVA

        val spread = 0.14f
        val startOffset = -(multishot - 1) * spread * 0.5f

        for (v in 0 until volleyPasses) {
            val jitter = if (v == 1) 0.06f else 0f
            for (i in 0 until multishot) {
                val a = baseAngle + startOffset + i * spread + jitter
                val isCrit = Random.nextFloat() < critChance
                val dmg = if (isCrit) outDmg * critMultiplier else outDmg
                val color = when {
                    isOverdriveActive -> 0xFFF59E0B.toInt()
                    isNovaSplash -> 0xFFFB923C.toInt()
                    isCrit -> 0xFFF59E0B.toInt()
                    else -> playerSkin.primaryColor
                }
                projectiles.add(
                    Projectile(
                        x = playerX + cos(a) * 24f,
                        y = playerY + sin(a) * 24f,
                        vx = cos(a) * projSpeed,
                        vy = sin(a) * projSpeed,
                        damage = dmg,
                        radius = if (isNovaSplash) 9.5f else if (isCrit) 9f else 7f,
                        pierceLeft = pierce,
                        ricochetLeft = ricochet,
                        isCrit = isCrit,
                        isSplash = isNovaSplash,
                        color = color,
                        weaponTag = "المدفع الأساسي"
                    )
                )
            }
        }
        audio.playShoot()
    }

    private fun updateWeapons(dt: Float) {
        val dmgBoost = (if (activeRelics.contains(SpaceRelic.BERSERK_CHIP) && hp < maxHp * 0.40f) 1.40f else 1f) *
            (if (isPlayerOvercharged) 1.30f else 1f)
        val effDmg = damage * dmgBoost

        // 1. Orbiting Blades / Sawstorm
        val isSawstorm = evolvedWeapons.contains(WeaponEvolution.SAWSTORM)
        val bladesLvl = activeWeapons[MysteryWeapon.ORBITING_BLADES] ?: 0
        if (bladesLvl > 0 || isSawstorm) {
            val rotSpeed = if (isSawstorm) 5.2f else (2.8f + bladesLvl * 0.35f)
            bladeAngle += rotSpeed * dt
            val count = if (isSawstorm) 8 else (1 + bladesLvl)
            val orbitR = if (isSawstorm) 128f else 108f
            val hitDmg = if (isSawstorm) effDmg * 2.6f else effDmg * (0.75f + bladesLvl * 0.25f)
            for (i in 0 until count) {
                val a = bladeAngle + (2f * PI.toFloat() / count) * i
                val bx = playerX + cos(a) * orbitR
                val by = playerY + sin(a) * orbitR
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - bx, e.y - by) < e.radius + (if (isSawstorm) 20f else 16f) && e.hitFlash <= 0f) {
                        damageEnemy(e, hitDmg, isSawstorm, cos(a) * 200f, sin(a) * 200f, "الشفرات")
                    }
                }
            }
        }

        // 2. Chain Lightning / Tesla Storm
        val isTesla = evolvedWeapons.contains(WeaponEvolution.TESLA_STORM)
        val lightLvl = activeWeapons[MysteryWeapon.CHAIN_LIGHTNING] ?: 0
        if (lightLvl > 0 || isTesla) {
            lightningTimer -= dt
            if (lightningTimer <= 0f && enemies.isNotEmpty()) {
                val first = findBestTarget(if (isTesla) 750f else 520f)
                if (first != null) {
                    lightningTimer = if (isTesla) 0.65f else max(0.9f, 2.3f - lightLvl * 0.24f)
                    val pts = mutableListOf(playerX to playerY)
                    val hitSet = HashSet<Int>()
                    var curr: Enemy? = first
                    val jumps = if (isTesla) 10 else (2 + lightLvl)
                    val maxJump = if (isTesla) 460f else 260f
                    val arcDmg = if (isTesla) effDmg * 2.6f else effDmg * (1.1f + lightLvl * 0.25f)
                    for (k in 0 until jumps) {
                        val target = curr ?: break
                        pts.add(target.x to target.y)
                        hitSet.add(target.id)
                        if (isTesla) target.stunTimer = max(target.stunTimer, 0.65f)
                        damageEnemy(target, arcDmg, isTesla, 0f, 0f, "البرق")
                        var next: Enemy? = null
                        var bestD = maxJump
                        for (cand in enemies) {
                            if (cand.isDead || hitSet.contains(cand.id)) continue
                            val d = hypot(cand.x - target.x, cand.y - target.y)
                            if (d < bestD) {
                                bestD = d
                                next = cand
                            }
                        }
                        curr = next
                    }
                    lightningArcs.add(LightningArc(pts, color = if (isTesla) 0xFFF59E0B.toInt() else 0xFF38BDF8.toInt()))
                    audio.playRailgun()
                }
            }
        }

        // 3. Nova Pulse
        val novaLvl = activeWeapons[MysteryWeapon.NOVA_PULSE] ?: 0
        if (novaLvl > 0) {
            novaTimer -= dt
            if (novaTimer <= 0f) {
                novaTimer = max(1.8f, 3.8f - novaLvl * 0.35f)
                val novaR = 210f + novaLvl * 28f
                addParticle(Particle(playerX, playerY, 0f, 0f, novaR, 0xFFA855F7.toInt(), 0.35f, 0.35f, isRing = true))
                addRipple(playerX, playerY, novaR * 1.25f)
                for (e in enemies) {
                    if (e.isDead) continue
                    val dx = e.x - playerX
                    val dy = e.y - playerY
                    val d = hypot(dx, dy)
                    if (d <= novaR + e.radius && d > 0.1f) {
                        damageEnemy(e, effDmg * (1.4f + novaLvl * 0.35f), false, (dx / d) * 320f, (dy / d) * 320f, "الموجة")
                    }
                }
                audio.playNova()
            }
        }

        // 4. Piercing Railgun / Void Laser
        val isVoidLaser = evolvedWeapons.contains(WeaponEvolution.VOID_LASER)
        val railLvl = activeWeapons[MysteryWeapon.PIERCING_RAILGUN] ?: 0
        if (railLvl > 0 || isVoidLaser) {
            railgunTimer -= dt
            if (railgunTimer <= 0f && enemies.isNotEmpty()) {
                val target = findBestTarget(900f)
                if (target != null) {
                    railgunTimer = if (isVoidLaser) 0.90f else max(1.1f, 2.8f - railLvl * 0.30f)
                    val a = atan2(target.y - playerY, target.x - playerX)
                    val dirX = cos(a)
                    val dirY = sin(a)
                    val len = if (isVoidLaser) 1050f else 900f
                    val halfWidth = if (isVoidLaser) 40f else 18f
                    val beamDmg = if (isVoidLaser) effDmg * 4.2f else effDmg * (2.2f + railLvl * 0.5f)
                    railBeams.add(RailBeam(playerX, playerY, playerX + dirX * len, playerY + dirY * len, isVoidLaser = isVoidLaser))
                    for (e in enemies) {
                        if (e.isDead) continue
                        val proj = (e.x - playerX) * dirX + (e.y - playerY) * dirY
                        if (proj in 0f..len) {
                            val perp = kotlin.math.abs((e.x - playerX) * dirY - (e.y - playerY) * dirX)
                            if (perp <= e.radius + halfWidth) {
                                damageEnemy(e, beamDmg, true, dirX * 160f, dirY * 160f, "المدفع المخترق")
                            }
                        }
                    }
                    audio.playRailgun()
                    shakeIntensity = max(shakeIntensity, if (isVoidLaser) 8f else 5f)
                }
            }
        }

        // 5. Homing Missiles
        val missileLvl = activeWeapons[MysteryWeapon.HOMING_MISSILES] ?: 0
        if (missileLvl > 0) {
            missileTimer -= dt
            if (missileTimer <= 0f && enemies.isNotEmpty()) {
                missileTimer = max(1.0f, 2.5f - missileLvl * 0.25f)
                val count = 1 + (missileLvl / 2)
                for (i in 0 until count) {
                    val a = (2f * PI.toFloat() / count) * i + Random.nextFloat() * 0.5f
                    projectiles.add(
                        Projectile(
                            x = playerX,
                            y = playerY,
                            vx = cos(a) * 440f,
                            vy = sin(a) * 440f,
                            damage = effDmg * (1.6f + missileLvl * 0.35f),
                            radius = 11f,
                            pierceLeft = 0,
                            ricochetLeft = 0,
                            isCrit = false,
                            isHoming = true,
                            life = 3.2f,
                            color = 0xFFEF4444.toInt(),
                            weaponTag = "الصواريخ"
                        )
                    )
                }
                audio.playShoot()
            }
        }

        // 6. Plasma Aura
        val auraLvl = activeWeapons[MysteryWeapon.PLASMA_AURA] ?: 0
        if (auraLvl > 0) {
            auraRadius = 140f + auraLvl * 24f
            auraTickTimer -= dt
            if (auraTickTimer <= 0f) {
                auraTickTimer = 0.35f
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= auraRadius + e.radius) {
                        damageEnemy(e, effDmg * (0.45f + auraLvl * 0.18f), false, 0f, 0f, "البلازما")
                    }
                }
            }
        }

        // 7. Gravity Singularity / Supernova
        val isSupernova = evolvedWeapons.contains(WeaponEvolution.SUPERNOVA)
        val singLvl = activeWeapons[MysteryWeapon.GRAVITY_SINGULARITY] ?: 0
        if (singLvl > 0 || isSupernova) {
            singularityTimer -= dt
            if (singularityTimer <= 0f && enemies.isNotEmpty()) {
                val target = findBestTarget(540f)
                if (target != null) {
                    singularityTimer = if (isSupernova) 2.8f else max(2.2f, 4.4f - singLvl * 0.35f)
                    singularities.add(SingularityZone(target.x, target.y, if (isSupernova) 240f else 170f, 3.0f, 3.0f, isSupernova))
                }
            }
            for (i in singularities.indices.reversed()) {
                val s = singularities[i]
                s.life -= dt
                s.tickTimer -= dt
                for (e in enemies) {
                    if (e.isDead) continue
                    val dx = s.x - e.x
                    val dy = s.y - e.y
                    val d = hypot(dx, dy)
                    if (d in 1f..s.radius) {
                        e.x += (dx / d) * 140f * dt
                        e.y += (dy / d) * 140f * dt
                        if (s.tickTimer <= 0f) {
                            damageEnemy(e, effDmg * (0.6f + singLvl * 0.2f), false, 0f, 0f, "الثقب الأسود")
                        }
                    }
                }
                if (s.tickTimer <= 0f) s.tickTimer = 0.35f
                if (s.life <= 0f) {
                    if (s.isSupernova) {
                        addParticle(Particle(s.x, s.y, 0f, 0f, s.radius * 1.2f, 0xFFC084FC.toInt(), 0.4f, 0.4f, isRing = true))
                        addRipple(s.x, s.y, s.radius * 1.4f)
                        for (e in enemies) {
                            if (!e.isDead && hypot(e.x - s.x, e.y - s.y) <= s.radius * 1.2f) {
                                damageEnemy(e, effDmg * 3.5f, true, 0f, 0f, "الثقب الأسود")
                            }
                        }
                        audio.playNova()
                    }
                    singularities.removeAt(i)
                }
            }
        }

        // 8. Meteor Barrage / Armageddon
        val isArmageddon = evolvedWeapons.contains(WeaponEvolution.ARMAGEDDON)
        val meteorLvl = activeWeapons[MysteryWeapon.METEOR_BARRAGE] ?: 0
        if (meteorLvl > 0 || isArmageddon) {
            meteorTimer -= dt
            if (meteorTimer <= 0f && enemies.isNotEmpty()) {
                meteorTimer = if (isArmageddon) 0.55f else max(0.9f, 2.2f - meteorLvl * 0.25f)
                val target = enemies[Random.nextInt(enemies.size)]
                meteors.add(MeteorStrike(target.x, target.y, 0.55f, 0.55f, if (isArmageddon) 150f else 110f, effDmg * (2.2f + meteorLvl * 0.4f), isArmageddon))
            }
            for (i in meteors.indices.reversed()) {
                val m = meteors[i]
                m.timer -= dt
                if (m.timer <= 0f) {
                    addParticle(Particle(m.x, m.y, 0f, 0f, m.radius, 0xFFFB923C.toInt(), 0.32f, 0.32f, isRing = true))
                    addRipple(m.x, m.y, m.radius * 1.3f)
                    spawnParticles(m.x, m.y, 0xFFFB923C.toInt(), 10, 220f)
                    for (e in enemies) {
                        if (!e.isDead && hypot(e.x - m.x, e.y - m.y) <= m.radius + e.radius) {
                            damageEnemy(e, m.damage, true, 0f, 0f, "النيازك")
                        }
                    }
                    audio.playNova()
                    meteors.removeAt(i)
                }
            }
        }

        // 9. Reflector Aegis / Immortal Bastion
        val isBastion = evolvedWeapons.contains(WeaponEvolution.IMMORTAL_BASTION)
        val refLvl = activeWeapons[MysteryWeapon.REFLECTOR_AEGIS] ?: 0
        if (refLvl > 0 || isBastion) {
            val refRadius = if (isBastion) 98f else 68f + refLvl * 5f
            for (i in enemyBullets.indices.reversed()) {
                val b = enemyBullets[i]
                if (hypot(b.x - playerX, b.y - playerY) <= refRadius) {
                    enemyBullets.removeAt(i)
                    projectiles.add(
                        Projectile(
                            x = b.x,
                            y = b.y,
                            vx = -b.vx * 1.8f,
                            vy = -b.vy * 1.8f,
                            damage = effDmg * 3.0f,
                            radius = 10f,
                            pierceLeft = 1,
                            ricochetLeft = 0,
                            isCrit = true,
                            color = 0xFF38BDF8.toInt(),
                            weaponTag = "الدرع العاكس"
                        )
                    )
                    audio.playHit()
                }
            }
            if (isBastion) {
                bastionHealTimer -= dt
                if (bastionHealTimer <= 0f) {
                    bastionHealTimer = 1.5f
                    hp = min(maxHp, hp + 4f)
                }
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.isDead) continue
            if (e.hitFlash > 0f) e.hitFlash -= dt
            if (e.slowTimer > 0f) e.slowTimer -= dt
            if (e.spawnAnim > 0f) e.spawnAnim = max(0f, e.spawnAnim - dt)
            if (e.cannonRecoil > 0f) e.cannonRecoil = max(0f, e.cannonRecoil - dt * 5f)
            if (e.stunTimer > 0f) {
                e.stunTimer -= dt
                continue
            }
            e.animPhase += dt * (if (e.slowTimer > 0f) 5f else 9f)

            val dx = playerX - e.x
            val dy = playerY - e.y
            val dist = max(0.01f, hypot(dx, dy))
            val dirX = dx / dist
            val dirY = dy / dist
            val effSpeed = e.speed * (if (e.slowTimer > 0f) 0.65f else 1f)

            when (e.type) {
                EnemyType.TREASURE_DRONE -> {
                    e.x -= dirX * effSpeed * dt
                    e.y -= dirY * effSpeed * dt
                    e.angle = atan2(-dy, -dx)
                    if (dist > 1400f) {
                        e.isDead = true
                        pendingEnemyKills.add(e)
                        pendingKillCrit.add(false)
                    }
                }
                EnemyType.DASHER -> {
                    when (e.actionState) {
                        0 -> {
                            e.x += dirX * effSpeed * dt
                            e.y += dirY * effSpeed * dt
                            e.angle = atan2(dy, dx)
                            if (dist < 330f) {
                                e.actionState = 1
                                e.stateTimer = 0.70f
                                e.targetX = playerX
                                e.targetY = playerY
                            }
                        }
                        1 -> {
                            e.stateTimer -= dt
                            e.angle = atan2(e.targetY - e.y, e.targetX - e.x)
                            if (e.stateTimer <= 0f) {
                                e.actionState = 2
                                e.stateTimer = 0.38f
                                val ld = max(0.01f, hypot(e.targetX - e.x, e.targetY - e.y))
                                e.vx = ((e.targetX - e.x) / ld) * 680f
                                e.vy = ((e.targetY - e.y) / ld) * 680f
                            }
                        }
                        2 -> {
                            e.x += e.vx * dt
                            e.y += e.vy * dt
                            e.stateTimer -= dt
                            if (e.stateTimer <= 0f) e.actionState = 0
                        }
                    }
                }
                EnemyType.SNIPER -> {
                    e.angle = atan2(dy, dx)
                    if (dist > 390f) {
                        e.x += dirX * effSpeed * dt
                        e.y += dirY * effSpeed * dt
                    } else if (dist < 260f) {
                        e.x -= dirX * effSpeed * 0.7f * dt
                        e.y -= dirY * effSpeed * 0.7f * dt
                    }
                    e.shootCooldown -= dt
                    if (e.shootCooldown <= 0f) {
                        e.shootCooldown = 2.4f
                        e.cannonRecoil = 1f
                        enemyBullets.add(EnemyBullet(e.x, e.y, dirX * 330f, dirY * 330f, 12f + wave * 1.2f))
                    }
                }
                EnemyType.SHIELDBEARER -> {
                    e.x += dirX * effSpeed * dt
                    e.y += dirY * effSpeed * dt
                    e.shieldAngle += 1.4f * dt
                    e.angle = e.shieldAngle
                }
                EnemyType.BOMBER -> {
                    if (e.actionState == 0) {
                        e.x += dirX * effSpeed * dt
                        e.y += dirY * effSpeed * dt
                        e.angle += 3f * dt
                        if (dist < 115f) {
                            e.actionState = 1
                            e.stateTimer = 0.85f
                        }
                    } else {
                        e.stateTimer -= dt
                        if (e.stateTimer <= 0f) {
                            addParticle(Particle(e.x, e.y, 0f, 0f, 155f, 0xFFF43F5E.toInt(), 0.30f, 0.30f, isRing = true))
                            addRipple(e.x, e.y, 240f)
                            spawnParticles(e.x, e.y, 0xFFF43F5E.toInt(), 12, 240f)
                            if (hypot(playerX - e.x, playerY - e.y) <= 155f + playerRadius) {
                                damagePlayer(22f + wave * 1.5f)
                            }
                            audio.playShatter()
                            e.isDead = true
                            pendingEnemyKills.add(e)
                            pendingKillCrit.add(false)
                            continue
                        }
                    }
                }
                EnemyType.MINI_BOSS, EnemyType.MEGA_BOSS -> {
                    if (e.displayHp > e.hp) {
                        e.displayHp = max(e.hp, e.displayHp - e.maxHp * 0.38f * dt)
                    } else {
                        e.displayHp = e.hp
                    }
                    if (!e.enraged && e.hp <= e.maxHp * 0.5f) {
                        e.enraged = true
                        hitStopTimer = 0.025f
                        shakeIntensity = 14f
                        addRipple(e.x, e.y, 380f)
                        addParticle(Particle(e.x, e.y, 0f, 0f, 240f, 0xFFEF4444.toInt(), 0.40f, 0.40f, isRing = true))
                        showBanner("غضب الزعيم!", "المرحلة الثانية!", 0xFFEF4444.toInt(), 1.8f)
                    }
                    val rageSpeed = if (e.enraged) effSpeed * 1.28f else effSpeed
                    val archetype = e.bossArchetype ?: BossArchetype.VOID_WEAVER

                    when (archetype) {
                        BossArchetype.JUGGERNAUT -> {
                            when (e.actionState) {
                                0 -> {
                                    e.x += dirX * rageSpeed * dt
                                    e.y += dirY * rageSpeed * dt
                                    e.angle = atan2(dy, dx)
                                    e.shootCooldown -= dt
                                    if (e.shootCooldown <= 0f) {
                                        e.actionState = 1
                                        e.stateTimer = 1.0f // 1.0s red telegraph line
                                        val dashDist = min(560f, max(320f, dist + 140f))
                                        e.targetX = e.x + dirX * dashDist
                                        e.targetY = e.y + dirY * dashDist
                                    }
                                }
                                1 -> {
                                    e.stateTimer -= dt
                                    e.angle = atan2(e.targetY - e.y, e.targetX - e.x)
                                    if (e.stateTimer <= 0f) {
                                        e.actionState = 2
                                        e.stateTimer = 0.52f
                                        val ld = max(0.01f, hypot(e.targetX - e.x, e.targetY - e.y))
                                        val dashSpeed = if (e.enraged) 900f else 760f
                                        e.vx = ((e.targetX - e.x) / ld) * dashSpeed
                                        e.vy = ((e.targetY - e.y) / ld) * dashSpeed
                                        shakeIntensity = 8f
                                    }
                                }
                                else -> {
                                    e.x += e.vx * dt
                                    e.y += e.vy * dt
                                    e.stateTimer -= dt
                                    if (e.stateTimer <= 0f) {
                                        e.actionState = 0
                                        e.shootCooldown = if (e.enraged) 1.6f else 2.4f
                                        addRipple(e.x, e.y, 260f)
                                    }
                                }
                            }
                        }
                        BossArchetype.VOID_WEAVER -> {
                            // Keep mid-range and fire rotating geometric rings & spirals with navigable gaps
                            if (dist > 360f) {
                                e.x += dirX * rageSpeed * dt
                                e.y += dirY * rageSpeed * dt
                            } else if (dist < 220f) {
                                e.x -= dirX * rageSpeed * 0.65f * dt
                                e.y -= dirY * rageSpeed * 0.65f * dt
                            }
                            e.angle += (if (e.enraged) 2.0f else 1.2f) * dt
                            e.shootCooldown -= dt
                            if (e.shootCooldown <= 0f) {
                                e.shootCooldown = if (e.enraged) 1.15f else 1.75f
                                e.cannonRecoil = 1f
                                e.spiralPhase += 0.42f
                                val count = if (e.enraged) 10 else 8
                                for (b in 0 until count) {
                                    // Leave a 2-bullet gap for navigable dodging
                                    if (b % count == 0) continue
                                    val ba = e.spiralPhase + (2f * PI.toFloat() / count) * b
                                    enemyBullets.add(
                                        EnemyBullet(
                                            x = e.x,
                                            y = e.y,
                                            vx = cos(ba) * 255f,
                                            vy = sin(ba) * 255f,
                                            damage = 14f + wave * 1.1f,
                                            radius = 10f,
                                            color = if (e.enraged) 0xFFEF4444.toInt() else BossArchetype.VOID_WEAVER.color
                                        )
                                    )
                                }
                            }
                        }
                        BossArchetype.OVERLORD -> {
                            e.x += dirX * rageSpeed * 0.85f * dt
                            e.y += dirY * rageSpeed * 0.85f * dt
                            e.angle += (if (e.enraged) 2.2f else 1.1f) * dt

                            // Telegraphed AoE blast zones (1.0s warning circle before detonating)
                            if (e.bossAoeTimer > 0f) {
                                e.bossAoeTimer -= dt
                                if (e.bossAoeTimer <= 0f) {
                                    addParticle(Particle(e.bossAoeX, e.bossAoeY, 0f, 0f, e.bossAoeRadius, 0xFFEF4444.toInt(), 0.35f, 0.35f, isRing = true))
                                    addRipple(e.bossAoeX, e.bossAoeY, e.bossAoeRadius * 1.4f)
                                    spawnParticles(e.bossAoeX, e.bossAoeY, 0xFFF59E0B.toInt(), 14, 240f)
                                    shakeIntensity = 9f
                                    if (hypot(playerX - e.bossAoeX, playerY - e.bossAoeY) <= e.bossAoeRadius + playerRadius) {
                                        damagePlayer(24f + wave * 1.3f)
                                    }
                                    audio.playShatter()
                                }
                            }

                            e.shootCooldown -= dt
                            if (e.shootCooldown <= 0f) {
                                e.shootCooldown = if (e.enraged) 1.35f else 2.15f
                                e.cannonRecoil = 1f
                                // Summon 1.0s telegraphed AoE blast zone near player
                                if (e.bossAoeTimer <= 0f) {
                                    e.bossAoeX = playerX + (Random.nextFloat() - 0.5f) * 70f
                                    e.bossAoeY = playerY + (Random.nextFloat() - 0.5f) * 70f
                                    e.bossAoeRadius = if (e.enraged) 145f else 125f
                                    e.bossAoeTimer = 1.0f
                                }
                                e.spiralPhase += 0.55f
                                val count = if (e.enraged) 9 else 6
                                for (b in 0 until count) {
                                    val ba = e.spiralPhase + (2f * PI.toFloat() / count) * b
                                    enemyBullets.add(
                                        EnemyBullet(
                                            x = e.x,
                                            y = e.y,
                                            vx = cos(ba) * 245f,
                                            vy = sin(ba) * 245f,
                                            damage = 14f + wave * 1.2f,
                                            radius = 10f,
                                            color = if (e.enraged) 0xFFEF4444.toInt() else BossArchetype.OVERLORD.color
                                        )
                                    )
                                }
                            }
                        }
                        BossArchetype.PHANTOM -> {
                            when (e.actionState) {
                                0 -> {
                                    e.x += dirX * rageSpeed * dt
                                    e.y += dirY * rageSpeed * dt
                                    e.angle = atan2(dy, dx)
                                    e.shootCooldown -= dt
                                    if (e.shootCooldown <= 0f) {
                                        e.actionState = 1
                                        e.stateTimer = 1.0f // 1.0s warning flash before teleporting behind player
                                        val behindAngle = playerAngle + PI.toFloat()
                                        e.targetX = playerX + cos(behindAngle) * 185f
                                        e.targetY = playerY + sin(behindAngle) * 185f
                                    }
                                }
                                else -> {
                                    e.stateTimer -= dt
                                    if (e.stateTimer <= 0f) {
                                        e.actionState = 0
                                        e.shootCooldown = if (e.enraged) 2.2f else 3.1f
                                        addRipple(e.x, e.y, 240f)
                                        e.x = e.targetX
                                        e.y = e.targetY
                                        addParticle(Particle(e.x, e.y, 0f, 0f, 130f, 0xFF22D3EE.toInt(), 0.35f, 0.35f, isRing = true))
                                        // Spawn up to 2 fragile mirror clones that fire cross-beams
                                        val cloneCount = if (enemies.count { !it.isDead && !it.isBoss } < 4) 2 else 0
                                        for (c in 0 until cloneCount) {
                                            val ca = (if (c == 0) 1f else -1f) * 1.1f + playerAngle
                                            val cx = playerX + cos(ca) * 240f
                                            val cy = playerY + sin(ca) * 240f
                                            val clone = Enemy(nextEnemyId++, EnemyType.SNIPER, cx, cy, 24f + wave * 4f, 24f + wave * 4f, 110f, 22f)
                                            clone.shootCooldown = 0.35f
                                            enemies.add(clone)
                                        }
                                        // Cross-beam burst from Phantom
                                        for (b in 0 until 4) {
                                            val ba = atan2(playerY - e.y, playerX - e.x) + b * (PI.toFloat() * 0.5f)
                                            enemyBullets.add(EnemyBullet(e.x, e.y, cos(ba) * 320f, sin(ba) * 320f, 15f + wave, 11f, color = 0xFF22D3EE.toInt()))
                                        }
                                    }
                                }
                            }
                        }
                        BossArchetype.SOLAR_TITAN -> {
                            e.shieldAngle += 2.2f * dt
                            when (e.actionState) {
                                0 -> {
                                    e.x += dirX * rageSpeed * 0.75f * dt
                                    e.y += dirY * rageSpeed * 0.75f * dt
                                    e.angle = atan2(dy, dx)
                                    e.shootCooldown -= dt
                                    if (e.shootCooldown <= 0f) {
                                        e.actionState = 1
                                        e.stateTimer = 1.0f // 1.0s thin red telegraph line
                                        e.spiralPhase = atan2(dy, dx) - 0.55f
                                    }
                                }
                                1 -> {
                                    e.stateTimer -= dt
                                    e.angle = e.spiralPhase
                                    if (e.stateTimer <= 0f) {
                                        e.actionState = 2
                                        e.stateTimer = 1.4f // 1.4s slow sweeping giant laser beam
                                        shakeIntensity = 8f
                                    }
                                }
                                else -> {
                                    e.stateTimer -= dt
                                    val sweepSpeed = if (e.enraged) 1.15f else 0.85f
                                    e.spiralPhase += sweepSpeed * dt
                                    e.angle = e.spiralPhase
                                    // Check beam hit against player along 750px ray
                                    val bx = cos(e.spiralPhase)
                                    val by = sin(e.spiralPhase)
                                    val relX = playerX - e.x
                                    val relY = playerY - e.y
                                    val proj = relX * bx + relY * by
                                    if (proj in 0f..760f) {
                                        val perp = kotlin.math.abs(relX * -by + relY * bx)
                                        if (perp <= playerRadius + 16f) {
                                            damagePlayer(20f + wave * 1.1f)
                                        }
                                    }
                                    if (e.stateTimer <= 0f) {
                                        e.actionState = 0
                                        e.shootCooldown = if (e.enraged) 1.9f else 2.8f
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    e.x += dirX * effSpeed * dt
                    e.y += dirY * effSpeed * dt
                    e.angle = atan2(dy, dx)
                }
            }

            if (i > 0) {
                val prev = enemies[i - 1]
                val sdx = e.x - prev.x
                val sdy = e.y - prev.y
                val sd = hypot(sdx, sdy)
                val minD = (e.radius + prev.radius) * 0.75f
                if (sd in 0.1f..minD) {
                    val push = (minD - sd) * 0.5f
                    e.x += (sdx / sd) * push
                    e.y += (sdy / sd) * push
                }
            }

            if (e.type != EnemyType.TREASURE_DRONE && !p1Downed && hypot(playerX - e.x, playerY - e.y) < playerRadius + e.radius * 0.85f) {
                val dmg = if (e.isBoss) 24f else 14f
                damagePlayer(dmg + wave * 0.9f)
            }
            if (isCoopActive && isCoopHost && !p2Downed && e.type != EnemyType.TREASURE_DRONE && hypot(p2X - e.x, p2Y - e.y) < playerRadius + e.radius * 0.85f) {
                val dmg = if (e.isBoss) 24f else 14f
                damageCoopP2(dmg + wave * 0.9f)
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        for (i in projectiles.indices.reversed()) {
            val p = projectiles[i]
            p.life -= dt
            if (p.life <= 0f) {
                projectiles.removeAt(i)
                continue
            }

            if (p.trail.size >= 6) p.trail.removeFirst()
            p.trail.addLast(p.x to p.y)

            if (p.isHoming && enemies.isNotEmpty()) {
                val target = findNearestEnemyTo(p.x, p.y, p.hitIds)
                if (target != null) {
                    val desired = atan2(target.y - p.y, target.x - p.x)
                    val speed = hypot(p.vx, p.vy)
                    val cur = atan2(p.vy, p.vx)
                    var diff = desired - cur
                    while (diff > PI) diff -= (2f * PI).toFloat()
                    while (diff < -PI) diff += (2f * PI).toFloat()
                    val nextA = cur + diff.coerceIn(-6f * dt, 6f * dt)
                    p.vx = cos(nextA) * speed
                    p.vy = sin(nextA) * speed
                }
            }

            p.x += p.vx * dt
            p.y += p.vy * dt

            var hitBarrel = false
            for (bIdx in arenaProps.indices) {
                val prop = arenaProps[bIdx]
                if (!prop.hasExploded && prop.type == PropType.PLASMA_BARREL && hypot(p.x - prop.x, p.y - prop.y) <= 26f + p.radius) {
                    prop.hp -= p.damage
                    if (prop.hp <= 0f) detonateBarrel(prop)
                    projectiles.removeAt(i)
                    hitBarrel = true
                    break
                }
            }
            if (hitBarrel) continue

            var removed = false
            for (j in enemies.indices) {
                val e = enemies[j]
                if (e.isDead || p.hitIds.contains(e.id)) continue
                if (hypot(p.x - e.x, p.y - e.y) <= e.radius + p.radius) {
                    p.hitIds.add(e.id)

                    if (e.type == EnemyType.SHIELDBEARER) {
                        val hitAngle = atan2(p.y - e.y, p.x - e.x)
                        var diff = hitAngle - e.shieldAngle
                        while (diff > PI) diff -= (2f * PI).toFloat()
                        while (diff < -PI) diff += (2f * PI).toFloat()
                        if (kotlin.math.abs(diff) < 0.95f) {
                            spawnParticles(p.x, p.y, 0xFF38BDF8.toInt(), 5, 140f)
                            addFloatingText(FloatingText(e.x, e.y - 25f, -45f, "صد!", 0xFF38BDF8.toInt(), 0.45f, 0.45f))
                            audio.playHit()
                            projectiles.removeAt(i)
                            removed = true
                            break
                        }
                    }

                    val spd = max(1f, hypot(p.vx, p.vy))
                    damageEnemy(e, p.damage, p.isCrit, (p.vx / spd) * 110f, (p.vy / spd) * 110f, p.weaponTag)

                    if (p.isSplash) {
                        addParticle(Particle(p.x, p.y, 0f, 0f, 70f, 0xFFFB923C.toInt(), 0.20f, 0.20f, isRing = true))
                        for (other in enemies) {
                            if (!other.isDead && other.id != e.id && hypot(other.x - p.x, other.y - p.y) <= 70f + other.radius) {
                                damageEnemy(other, p.damage * 0.45f, false, 0f, 0f, "نوفا بلازما")
                            }
                        }
                    }

                    if (p.isHoming) {
                        addParticle(Particle(p.x, p.y, 0f, 0f, 75f, 0xFFEF4444.toInt(), 0.22f, 0.22f, isRing = true))
                        addRipple(p.x, p.y, 130f)
                    }

                    if (p.ricochetLeft > 0) {
                        p.ricochetLeft--
                        val next = findNearestEnemyTo(p.x, p.y, p.hitIds)
                        if (next != null) {
                            val a = atan2(next.y - p.y, next.x - p.x)
                            val mag = hypot(p.vx, p.vy)
                            p.vx = cos(a) * mag
                            p.vy = sin(a) * mag
                        } else {
                            projectiles.removeAt(i)
                            removed = true
                        }
                    } else if (p.pierceLeft > 0) {
                        p.pierceLeft--
                    } else {
                        projectiles.removeAt(i)
                        removed = true
                    }
                    if (removed) break
                }
            }
        }
    }

    private fun findNearestEnemyTo(x: Float, y: Float, exclude: Set<Int>): Enemy? {
        var best: Enemy? = null
        var bestD = 420f
        for (e in enemies) {
            if (e.isDead || exclude.contains(e.id)) continue
            val d = hypot(e.x - x, e.y - y)
            if (d < bestD) {
                bestD = d
                best = e
            }
        }
        return best
    }

    private fun damageEnemy(
        e: Enemy,
        amount: Float,
        isCrit: Boolean,
        knockX: Float,
        knockY: Float,
        weaponTag: String = "المدفع الأساسي"
    ) {
        if (e.isDead) return
        val loreBonus = upgrades.getLoreDamageMultiplier(e.type, e.bossArchetype)
        val finalDmg = amount * loreBonus
        e.hp -= finalDmg
        e.hitFlash = 0.06f
        if (frostSlow) e.slowTimer = 2.0f
        weaponDamageMap[weaponTag] = (weaponDamageMap[weaponTag] ?: 0f) + finalDmg

        val knockScale = if (e.type == EnemyType.TANK || e.isBoss) 0.25f else 1f
        e.x += knockX * knockScale * 0.06f
        e.y += knockY * knockScale * 0.06f

        val txtColor = if (isCrit) 0xFFF59E0B.toInt() else 0xFFFFFFFF.toInt()
        addFloatingText(
            FloatingText(
                e.x + Random.nextFloat() * 16f - 8f,
                e.y - e.radius,
                -60f,
                amount.toInt().toString() + if (isCrit) "!" else "",
                txtColor,
                0.55f,
                0.55f,
                isBig = isCrit
            )
        )

        if (isCrit) audio.hapticCrit() else audio.playHit()

        if (e.hp <= 0f) {
            e.isDead = true
            pendingEnemyKills.add(e)
            pendingKillCrit.add(isCrit)
        }
    }

    private fun flushPendingRemovals() {
        if (pendingPropRemovals.isNotEmpty()) {
            arenaProps.removeAll(pendingPropRemovals.toSet())
            pendingPropRemovals.clear()
        }

        var idx = 0
        while (idx < pendingEnemyKills.size) {
            val e = pendingEnemyKills[idx]
            val wasCrit = pendingKillCrit[idx]
            idx++
            processEnemyDeath(e, wasCrit)
        }
        pendingEnemyKills.clear()
        pendingKillCrit.clear()
    }

    private fun processEnemyDeath(e: Enemy, wasCrit: Boolean) {
        if (!enemies.remove(e)) return
        if (e.type == EnemyType.TREASURE_DRONE && e.hp > 0f) return

        kills++
        if (!isDemoMode) {
            upgrades.addMissionProgress(1, 0, 0)
            for (ach in upgrades.recordEnemyKill(e.type)) {
                showAchievementToast(ach)
            }
        }
        addScorch(e.x, e.y, e.radius * 1.15f, e.type.color)

        comboCount++
        if (comboCount > maxCombo) maxCombo = comboCount
        if (!isDemoMode) {
            if (comboCount >= 25) upgrades.tryUnlockAchievement(Achievement.COMBO_25)?.let { showAchievementToast(it) }
            if (comboCount >= 50) upgrades.tryUnlockAchievement(Achievement.COMBO_50)?.let { showAchievementToast(it) }
        }
        comboTimer = if (activeRelics.contains(SpaceRelic.COMBO_ENGINE)) 5.2f else 2.6f

        if (!isOverdriveActive) {
            overdriveMeter = (overdriveMeter + 4.5f).coerceAtMost(100f)
            if (overdriveMeter >= 100f) {
                overdriveTimer = 5.0f
                audio.playLevelUp()
                addRipple(playerX, playerY, 320f)
                showBanner("وضع الحمّى الذهبي!", "سرعة إطلاق 2x وذهب مضاعف!", 0xFFF59E0B.toInt(), 2.2f)
            }
        }

        if (wasCrit || e.isBoss) {
            hitStopTimer = 0.025f
        }

        audio.playShatter()
        spawnParticles(e.x, e.y, e.type.color, if (e.type == EnemyType.MEGA_BOSS) 28 else 10, 220f)
        spawnGibs(e.x, e.y, e.type.color, if (e.type == EnemyType.MEGA_BOSS) 10 else 3)

        if (lifesteal && Random.nextFloat() < 0.25f) {
            healPlayer(4f)
        }
        if (activeRelics.contains(SpaceRelic.VAMPIRE_FANG) && Random.nextFloat() < 0.30f) {
            healPlayer(3f)
        }

        // Rare Arena Drops: XP Magnet or EMP Nova (1.2% on regular enemies)
        if (!e.isBoss && arenaProps.size < 6 && Random.nextFloat() < 0.012f) {
            val dropType = if (Random.nextBoolean()) PropType.GIANT_MAGNET else PropType.EMP_BOMB
            arenaProps.add(ArenaProp(nextPropId++, dropType, e.x, e.y))
        }

        if (corpseExplosion) {
            addParticle(Particle(e.x, e.y, 0f, 0f, 110f, 0xFFF59E0B.toInt(), 0.25f, 0.25f, isRing = true))
            addRipple(e.x, e.y, 160f)
            for (other in enemies) {
                if (!other.isDead && hypot(other.x - e.x, other.y - e.y) <= 110f + other.radius) {
                    other.hp -= damage * 0.85f
                    other.hitFlash = 0.06f
                    if (other.hp <= 0f) {
                        other.isDead = true
                        pendingEnemyKills.add(other)
                        pendingKillCrit.add(false)
                    }
                }
            }
        }

        if (e.type == EnemyType.SPLITTER || (e.isElite && e.eliteMod == "منقسم")) {
            for (k in 0 until 3) {
                val a = (2f * PI.toFloat() / 3f) * k + Random.nextFloat() * 0.5f
                val shardHp = EnemyType.MINI_SHARD.baseHp * (1f + (wave - 1) * 0.18f)
                enemies.add(
                    Enemy(
                        id = nextEnemyId++,
                        type = EnemyType.MINI_SHARD,
                        x = e.x + cos(a) * 18f,
                        y = e.y + sin(a) * 18f,
                        hp = shardHp,
                        maxHp = shardHp,
                        speed = EnemyType.MINI_SHARD.baseSpeed,
                        radius = EnemyType.MINI_SHARD.radius
                    )
                )
            }
        }

        pickups.add(Pickup(e.x, e.y, isGold = false, value = e.type.xpValue))
        if (e.type == EnemyType.TREASURE_DRONE) {
            audio.playChest()
            for (c in 0 until 14) {
                val ca = Random.nextFloat() * 2f * PI.toFloat()
                val cr = 20f + Random.nextFloat() * 60f
                pickups.add(Pickup(e.x + cos(ca) * cr, e.y + sin(ca) * cr, isGold = true, value = 12, magnetized = true))
            }
        } else if (e.isElite) {
            bossChests.add(BossChest(e.x, e.y))
            if (!isDemoMode) upgrades.addVoidShards(3)
        } else if (e.isBoss) {
            if (!isDemoMode) upgrades.addVoidShards(15)
            shakeIntensity = 18f
            addRipple(e.x, e.y, 420f)
            bossChests.add(BossChest(e.x, e.y))
            val coinBurst = if (e.type == EnemyType.MEGA_BOSS) 16 else 9
            for (c in 0 until coinBurst) {
                val ca = Random.nextFloat() * 2f * PI.toFloat()
                val cr = 26f + Random.nextFloat() * 52f
                pickups.add(Pickup(e.x + cos(ca) * cr, e.y + sin(ca) * cr, isGold = true, value = 10))
            }
            hp = min(maxHp, hp + maxHp * 0.25f)
            if (enemies.none { !it.isDead && it.isBoss } && pendingEnemyKills.none { it.isBoss }) {
                resolveBossPhase()
            }
        } else if (Random.nextFloat() < e.type.goldChance) {
            val gVal = if (e.type == EnemyType.TANK) 8 else 3
            pickups.add(Pickup(e.x + 10f, e.y + 8f, isGold = true, value = gVal))
        }
    }

    private fun updateEnemyBullets(dt: Float) {
        for (i in enemyBullets.indices.reversed()) {
            val b = enemyBullets[i]
            b.life -= dt
            b.x += b.vx * dt
            b.y += b.vy * dt
            if (b.life <= 0f) {
                enemyBullets.removeAt(i)
                continue
            }
            if (!p1Downed && hypot(b.x - playerX, b.y - playerY) <= playerRadius + b.radius) {
                damagePlayer(b.damage)
                enemyBullets.removeAt(i)
            } else if (isCoopActive && isCoopHost && !p2Downed && hypot(b.x - p2X, b.y - p2Y) <= playerRadius + b.radius) {
                damageCoopP2(b.damage)
                enemyBullets.removeAt(i)
            }
        }
    }

    private fun healPlayer(amount: Float) {
        if (amount <= 0f || hp >= maxHp) return
        val before = hp
        hp = min(maxHp, hp + amount)
        val gained = (hp - before).toInt()
        if (gained > 0) {
            addFloatingText(FloatingText(playerX, playerY - 34f, -55f, "+$gained 💚", 0xFF10B981.toInt(), 0.55f, 0.55f))
        }
    }

    private fun damagePlayer(rawAmount: Float) {
        if (invulnTimer > 0f || p1Downed) return

        if (playerClass == HeroClass.TITAN) {
            addParticle(Particle(playerX, playerY, 0f, 0f, 190f, 0xFFA855F7.toInt(), 0.30f, 0.30f, isRing = true))
            addRipple(playerX, playerY, 220f)
            for (e in enemies) {
                if (e.isDead) continue
                val dx = e.x - playerX
                val dy = e.y - playerY
                val d = hypot(dx, dy)
                if (d in 0.1f..190f) {
                    damageEnemy(e, damage * 0.9f, false, (dx / d) * 320f, (dy / d) * 320f, "صدمة العملاق")
                }
            }
        }

        if (shieldActive) {
            shieldActive = false
            shieldCooldown = 12f
            invulnTimer = 0.55f
            spawnParticles(playerX, playerY, 0xFF38BDF8.toInt(), 12, 200f)
            addFloatingText(FloatingText(playerX, playerY - 36f, -55f, "درع!", 0xFF38BDF8.toInt(), 0.7f, 0.7f, true))
            audio.playHit()

            // Relic: Chaos Shield (explodes when shield breaks)
            if (activeRelics.contains(SpaceRelic.CHAOS_SHIELD)) {
                addParticle(Particle(playerX, playerY, 0f, 0f, 240f, 0xFFC084FC.toInt(), 0.35f, 0.35f, isRing = true))
                addRipple(playerX, playerY, 260f)
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= 240f) {
                        e.stunTimer = max(e.stunTimer, 1.2f)
                        damageEnemy(e, damage * 2.5f, true, 0f, 0f, "درع الفوضى")
                    }
                }
            }
            return
        }

        if (isBossPhaseActive) tookDamageDuringBossPhase = true
        val mitigated = max(2f, rawAmount - armor)
        hp -= mitigated
        invulnTimer = 0.45f
        playerHitFlash = 0.10f
        damageVignetteTimer = 0.38f
        shakeIntensity = max(shakeIntensity, 9f)
        audio.playHurt()

        if (hp <= 0f) {
            if (isDemoMode) {
                hp = maxHp
                playerDisplayHp = maxHp
                invulnTimer = 1.0f
                return
            }
            if (reviveAvailable) {
                reviveAvailable = false
                hp = maxHp * 0.65f
                invulnTimer = 2.0f
                addParticle(Particle(playerX, playerY, 0f, 0f, 260f, 0xFFF59E0B.toInt(), 0.45f, 0.45f, isRing = true))
                addRipple(playerX, playerY, 340f)
                showBanner("فرصة ثانية!", "تم إنعاش النواة!", 0xFFF59E0B.toInt(), 2.2f)
                audio.playLevelUp()
            } else if (isCoopActive && isCoopHost && !p2Downed) {
                hp = 0f
                p1Downed = true
                p1ReviveProgress = 0f
                showBanner("سقط المضيف!", "الشريك يستطيع إنعاشك خلال 3ث!", 0xFFEF4444.toInt(), 2.2f)
            } else {
                hp = 0f
                isBossPhaseActive = false
                audio.notifyMenuOrRestState(true)
                val unlocked = upgrades.recordRunEnd(runGold, wave, kills, isBossRushRun, bossesSlainThisRun)
                onGameOver?.invoke(wave, kills, runGold, unlocked)
            }
        }
    }

    private fun updatePickups(dt: Float) {
        for (i in bossChests.indices.reversed()) {
            val chest = bossChests[i]
            chest.pulsePhase += dt * 4f
            if (hypot(playerX - chest.x, playerY - chest.y) <= playerRadius + 34f) {
                bossChests.removeAt(i)
                audio.playChest()
                val jackpot = 75 + wave * 15
                runGold += jackpot
                if (!isDemoMode) upgrades.addMissionProgress(0, 0, jackpot)
                val droppedRelic = if (!isDemoMode && Random.nextFloat() < 0.35f) {
                    val rel = upgrades.tryDropRandomRelic()
                    if (rel != null) activeRelics.add(rel)
                    rel
                } else null
                val rewards = upgrades.rollBossChestRewards(activeWeapons, multishot, ownedPassiveLevels, evolvedWeapons)
                for (r in rewards) applyInRunUpgrade(r)
                if (!isDemoMode) onBossChestOpened?.invoke(rewards, jackpot, droppedRelic)
                return
            }
        }

        for (i in pickups.indices.reversed()) {
            val pk = pickups[i]
            val dx = playerX - pk.x
            val dy = playerY - pk.y
            val dist = hypot(dx, dy)
            if (dist <= magnetRange) pk.magnetized = true
            if (pk.magnetized && dist > 1f) {
                val pullSpeed = 560f
                pk.x += (dx / dist) * pullSpeed * dt
                pk.y += (dy / dist) * pullSpeed * dt
            }
            if (dist <= playerRadius + 16f) {
                if (pk.isGold) {
                    val odBonus = if (isOverdriveActive) 2f else 1f
                    val gained = max(1, (pk.value * goldMult * odBonus).toInt())
                    runGold += gained
                    if (!isDemoMode) upgrades.addMissionProgress(0, 0, gained)
                    audio.playCoin()
                    addFloatingText(FloatingText(playerX, playerY - 30f, -50f, "+$gained 🪙", 0xFFF59E0B.toInt(), 0.55f, 0.55f))
                } else {
                    val gainedXp = max(1, (pk.value * xpMult).toInt())
                    xp += gainedXp
                    audio.playXp()
                    if (xp >= xpToNext) {
                        xp -= xpToNext
                        level++
                        xpToNext = computeXpToNext(level)
                        triggerLevelUpDraft()
                    }
                }
                pickups.removeAt(i)
            }
        }
    }

    private fun triggerLevelUpDraft() {
        val cards = upgrades.rollDraftOptions(activeWeapons, multishot, ownedPassives, evolvedWeapons, banishedUpgradeIds, ownedPassiveLevels)
        if (isDemoMode) {
            cards.firstOrNull()?.let { applyInRunUpgrade(it) }
            return
        }
        audio.playLevelUp()
        onLevelUpNeeded?.invoke(cards)
    }

    private fun updateEffects(dt: Float) {
        for (i in particles.indices.reversed()) {
            val pt = particles[i]
            pt.life -= dt
            if (pt.life <= 0f) {
                particles.removeAt(i)
            } else if (!pt.isRing) {
                pt.x += pt.vx * dt
                pt.y += pt.vy * dt
                pt.vx *= (1f - 3.5f * dt)
                pt.vy *= (1f - 3.5f * dt)
            }
        }
        for (i in debrisGibs.indices.reversed()) {
            val g = debrisGibs[i]
            g.life -= dt
            if (g.life <= 0f) {
                debrisGibs.removeAt(i)
            } else {
                g.x += g.vx * dt
                g.y += g.vy * dt
                g.vx *= (1f - 4.2f * dt)
                g.vy *= (1f - 4.2f * dt)
                g.angle += g.vAngle * dt
            }
        }
        for (i in afterimages.indices.reversed()) {
            afterimages[i].life -= dt
            if (afterimages[i].life <= 0f) afterimages.removeAt(i)
        }
        for (i in gridRipples.indices.reversed()) {
            gridRipples[i].life -= dt
            if (gridRipples[i].life <= 0f) gridRipples.removeAt(i)
        }
        for (i in scorchDecals.indices.reversed()) {
            scorchDecals[i].life -= dt
            if (scorchDecals[i].life <= 0f) scorchDecals.removeAt(i)
        }
        for (i in floatingTexts.indices.reversed()) {
            val ft = floatingTexts[i]
            ft.life -= dt
            ft.y += ft.vy * dt
            if (ft.life <= 0f) floatingTexts.removeAt(i)
        }
        for (i in lightningArcs.indices.reversed()) {
            lightningArcs[i].life -= dt
            if (lightningArcs[i].life <= 0f) lightningArcs.removeAt(i)
        }
        for (i in railBeams.indices.reversed()) {
            railBeams[i].life -= dt
            if (railBeams[i].life <= 0f) railBeams.removeAt(i)
        }
    }

    private fun addParticle(pt: Particle) {
        if (particles.size >= MAX_PARTICLES) particles.removeAt(0)
        particles.add(pt)
    }

    private fun addRipple(x: Float, y: Float, maxR: Float) {
        if (gridRipples.size >= 10) gridRipples.removeAt(0)
        gridRipples.add(GridRipple(x, y, maxR))
    }

    private fun addScorch(x: Float, y: Float, radius: Float, color: Int) {
        if (scorchDecals.size >= MAX_SCORCHES) scorchDecals.removeAt(0)
        scorchDecals.add(ScorchDecal(x, y, radius, color))
    }

    private fun addFloatingText(ft: FloatingText) {
        if (floatingTexts.size >= MAX_FLOATING_TEXTS) floatingTexts.removeAt(0)
        floatingTexts.add(ft)
    }

    private fun spawnParticles(x: Float, y: Float, color: Int, count: Int, maxSpeed: Float) {
        for (i in 0 until count) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 40f + Random.nextFloat() * maxSpeed
            val life = 0.25f + Random.nextFloat() * 0.30f
            addParticle(Particle(x, y, cos(a) * spd, sin(a) * spd, 4f + Random.nextFloat() * 5f, color, life, life))
        }
    }

    private fun spawnGibs(x: Float, y: Float, color: Int, count: Int) {
        for (i in 0 until count) {
            if (debrisGibs.size >= MAX_GIBS) debrisGibs.removeAt(0)
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 70f + Random.nextFloat() * 190f
            val life = 0.40f + Random.nextFloat() * 0.35f
            debrisGibs.add(
                DebrisGib(
                    x = x,
                    y = y,
                    vx = cos(a) * spd,
                    vy = sin(a) * spd,
                    angle = Random.nextFloat() * 6.28f,
                    vAngle = (Random.nextFloat() * 2f - 1f) * 14f,
                    size = 6f + Random.nextFloat() * 5f,
                    color = color,
                    life = life,
                    maxLife = life
                )
            )
        }
    }

    private fun spawnGoldRing(count: Int) {
        for (i in 0 until count) {
            val a = (2f * PI.toFloat() / count) * i
            pickups.add(Pickup(playerX + cos(a) * 95f, playerY + sin(a) * 95f, isGold = true, value = 5))
        }
    }

    private fun showBanner(title: String, sub: String, color: Int, duration: Float) {
        bannerText = title
        bannerSubText = sub
        bannerColor = color
        bannerTimer = duration
    }
}
