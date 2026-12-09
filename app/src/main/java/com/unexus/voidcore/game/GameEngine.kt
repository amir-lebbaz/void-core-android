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
    val era: Int,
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
    // ERA I — THE SWARM (Bosses 1–3)
    SWARMER(
        1, 0xFFEF4444.toInt(), 30f, 185f, 19f, 1, 0.25f,
        "المهاجم السريع", "", "يتحرك في أسراب سريعة — استخدم الأسلحة المدارية لصدّه"
    ),
    SPITTER(
        1, 0xFF84CC16.toInt(), 42f, 125f, 22f, 2, 0.35f,
        "الباصق الحمضي", "", "يبقي مسافة متوسطة ويطلق مقذوفات بطيئة"
    ),
    BRUTE(
        1, 0xFFA855F7.toInt(), 165f, 86f, 34f, 3, 0.80f,
        "المدرّع الغاشم", "", "مدرّع ثقيل وبطيء يسقط كميات كبيرة من الذهب"
    ),
    VOLATILE_RUNNER(
        1, 0xFFF43F5E.toInt(), 52f, 175f, 22f, 2, 0.40f,
        "العدّاء المتفجر", "", "ينقض قربك وينفجر بعد تحذير أحمر قصير"
    ),

    // ERA II — TACTICAL PRECISION (Bosses 4–6)
    LASER_SNIPER(
        2, 0xFFFB923C.toInt(), 56f, 108f, 23f, 2, 0.45f,
        "قناص الليزر", "", "يتتبعك 0.8ث ثم يثبّت التصويب 0.25ث قبل إطلاق طلقة خارقة"
    ),
    SHIELD_LANCER(
        2, 0xFF38BDF8.toInt(), 98f, 114f, 27f, 3, 0.55f,
        "حامل الدرع", "", "درعه الأمامي يصد الطلقات — هاجمه من الجوانب أو الخلف"
    ),
    MINE_LAYER(
        2, 0xFFF59E0B.toInt(), 76f, 118f, 25f, 2, 0.50f,
        "زارع الألغام", "", "يسقط ألغاماً متوهجة تنفجر عند الاقتراب منها"
    ),
    FIELD_MEDIC(
        2, 0xFF10B981.toInt(), 72f, 112f, 24f, 3, 0.50f,
        "المسعف الميداني", "", "يبعث نبضات خضراء تشفي الأعداء المحيطين به"
    ),

    // ERA III — TECH & REPLICATION (Bosses 7–9)
    MITOSIS_SPLITTER(
        3, 0xFF06B6D4.toInt(), 92f, 128f, 28f, 2, 0.45f,
        "الخلية المنقسمة", "", "ينقسم لنسختين أضعف عند الموت (جيل واحد فقط)"
    ),
    STRIKER_DRONE(
        3, 0xFF60A5FA.toInt(), 68f, 160f, 22f, 2, 0.45f,
        "درون الضربة", "", "يدور حولك على مسافة متوسطة ويطلق رشقات طاقة"
    ),
    ARC_PYLON(
        3, 0xFF22D3EE.toInt(), 110f, 95f, 27f, 3, 0.55f,
        "برج الصعق", "", "يتوقف ويشحن منطقة صعق كهربائي محذّرة حوله"
    ),
    MICRO_MISSILE_MECH(
        3, 0xFFF97316.toInt(), 145f, 94f, 32f, 3, 0.65f,
        "آلي الصواريخ", "", "يطلق صواريخ موجهة بطيئة يمكن تفاديها بالحركة"
    ),

    // ERA IV — PHASE & ILLUSION (Bosses 10–12)
    BLINK_STALKER(
        4, 0xFFC084FC.toInt(), 88f, 148f, 24f, 3, 0.50f,
        "مطارد الوميض", "", "ينتقل آنياً بعد تحذير أرضي 0.8ث وبمسافة آمنة"
    ),
    CLOAK_PHANTOM(
        4, 0xFF818CF8.toInt(), 78f, 168f, 23f, 3, 0.50f,
        "الشبح المتخفي", "", "يتخفى أثناء الالتفاف ويظهر قبل الهجوم"
    ),
    GRAVITY_ANCHOR(
        4, 0xFFA855F7.toInt(), 155f, 88f, 32f, 3, 0.65f,
        "مرساة الجاذبية", "", "يولّد حقل سحب خفيف يجذبك نحوه"
    ),
    RING_CASTER(
        4, 0xFFE879F9.toInt(), 94f, 118f, 26f, 3, 0.55f,
        "قاصف الحلقات", "", "يطلق حلقات طاقة هندسية ذات فجوات واضحة للمراوغة"
    ),

    // ERA V — THE ABYSS (Bosses 13–15)
    ABYSSAL_VANGUARD(
        5, 0xFFDC2626.toInt(), 185f, 155f, 32f, 3, 0.70f,
        "طليعة الهاوية", "", "مدرّع سريع يندفع بعد تحذير أحمر خاطف"
    ),
    VOID_RAILGUNNER(
        5, 0xFFF59E0B.toInt(), 120f, 115f, 26f, 3, 0.65f,
        "قناص الفراغ المزدوج", "", "يصوّب بشعاعين (0.8ث تتبع + 0.25ث تثبيت) قبل الإطلاق"
    ),
    RIFT_SUMMONER(
        5, 0xFF9333EA.toInt(), 135f, 110f, 28f, 3, 0.65f,
        "مستدعي الصدع", "", "ينتقل لمسافة آمنة ويطلق شظايا فراغ شعاعية"
    ),
    OBLIVION_REAVER(
        5, 0xFFEF4444.toInt(), 165f, 185f, 29f, 3, 0.75f,
        "حاصد العدم", "", "نخبة فائقة السرعة تجمع بين الوميض والرشق الكثيف"
    ),

    MINI_BOSS(
        0, 0xFFA855F7.toInt(), 1450f, 94f, 64f, 18, 1.0f,
        "الزعيم الفرعي", "", "يطلق حلقات حلزونية من البلازما ويسقط نواة قمة مؤكدة"
    ),
    MEGA_BOSS(
        0, 0xFFF59E0B.toInt(), 3200f, 86f, 86f, 35, 1.0f,
        "الزعيم الأعظم", "", "يدخل مرحلة الغضب تحت 50% صحة مضاعفاً هجماته"
    ),
    TREASURE_DRONE(
        0, 0xFFFACC15.toInt(), 210f, 190f, 26f, 12, 1.0f,
        "درون الكنز", "", "يهرب عبر الساحة حاملاً ثروة ضخمة — طارده بالاندفاع فوراً"
    )
}

enum class BossArchetype(val nameAr: String, val color: Int) {
    JUGGERNAUT("المدمر الجبار", 0xFFEF4444.toInt()),
    VOID_WEAVER("ناسج الفراغ", 0xFFA855F7.toInt()),
    OVERLORD("السيد الأعلى", 0xFFF59E0B.toInt()),
    PHANTOM("الشبح المخادع", 0xFF22D3EE.toInt()),
    SOLAR_TITAN("عملاق الشمس", 0xFFFB923C.toInt()),
    CRYO_LEVIATHAN("لوياثان الجليد", 0xFF38BDF8.toInt()),
    GRAVITY_SINGULARITY("ثقب الجاذبية", 0xFFC084FC.toInt()),
    NECRO_SOVEREIGN("سيد الموتى", 0xFF10B981.toInt()),
    STORM_VALKYRIE("فالكيري العاصفة", 0xFF60A5FA.toInt()),
    MAGMA_COLOSSUS("عملاق الحمم", 0xFFF97316.toInt()),
    CHRONO_WARDEN("حارس الزمن", 0xFF818CF8.toInt()),
    PLAGUE_HYDRA("هيدرا الوباء", 0xFF84CC16.toInt()),
    IRON_BEHEMOTH("البهيموث الحديدي", 0xFF94A3B8.toInt()),
    ASTRAL_SERAPH("السراف النجمي", 0xFFE879F9.toInt()),
    ABYSSAL_GOD("إله الهاوية", 0xFFDC2626.toInt())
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
    var hitShakeTimer = 0f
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

    // v7.1 Era, Fairness & Mutation state
    var splitGeneration = 0
    var mutationAura = 0 // 0=none, 1=Green Splitter, 2=Blue Phase-Shifter, 3=Red Volatile
    var cloakAlpha = 1f
    var isTelegraphingTeleport = false
    var teleportCooldown = 2.6f + Random.nextFloat() * 1.4f
    var elemTag: Int = 0 // 0=none, 1=CRYO, 2=VOLT, 3=VOID
    var isMarked: Boolean = false

    // v8.1 Nemesis Rival state
    var isNemesis: Boolean = false
    var nemesisRank: Int = 0
    var nemesisStolenClass: HeroClass? = null
    var nemesisTraitTimer: Float = 0f

    // v8.2 Tactical Support & Weapon Status
    var isHijacked: Boolean = false
    var hijackTauntTimer: Float = 0f
    var hijackDurationTimer: Float = 0f
    var hijackAttackCooldown: Float = 0f
    var armorMeltTimer: Float = 0f
    var armorMeltDps: Float = 0f
    var chestSpawned: Boolean = false
}

class SoulWisp(
    var x: Float = 0f,
    var y: Float = 0f,
    var life: Float = 0f,
    var active: Boolean = false
)

class StrikerDecoy(
    var x: Float = 0f,
    var y: Float = 0f,
    var timer: Float = 0f,
    var active: Boolean = false
)

class ProximityMine(
    val x: Float,
    val y: Float,
    var life: Float = 10f,
    val radius: Float = 52f,
    var armTimer: Float = 0.45f,
    val damage: Float = 20f
)

class VolatileBlast(
    val x: Float,
    val y: Float,
    var timer: Float = 1.0f,
    val maxTimer: Float = 1.0f,
    val radius: Float = 115f,
    val damage: Float = 24f,
    val color: Int = 0xFFEF4444.toInt()
)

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
    var ownerId: Int = 1,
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
    var value: Int,
    var magnetized: Boolean = false
)

class BossChest(
    var x: Float,
    var y: Float,
    var pulsePhase: Float = 0f
)

class ShadowClone(
    var x: Float,
    var y: Float,
    var angle: Float = 0f,
    var fireCooldown: Float = 0.2f,
    var orbitOffset: Float = 0f
)

class PlasmaEmber(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var size: Float = 10f,
    var color: Int = 0xFF00E5FF.toInt(),
    var life: Float = 0f,
    var maxLife: Float = 0.4f,
    var active: Boolean = false
)

class SwarmMissile(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angle: Float = 0f,
    var stageTimer: Float = 0f,
    var targetId: Int = -1,
    var damage: Float = 0f,
    var isEvolved: Boolean = false,
    var color: Int = 0xFF00E5FF.toInt(),
    var life: Float = 0f,
    var active: Boolean = false
) {
    val contrailX = FloatArray(6)
    val contrailY = FloatArray(6)
}

class ArcPylon(
    var x: Float = 0f,
    var y: Float = 0f,
    var life: Float = 0f,
    var tickTimer: Float = 0f,
    var damage: Float = 0f,
    var color: Int = 0xFF00E5FF.toInt(),
    var active: Boolean = false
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
    var x: Float = 0f,
    var y: Float = 0f,
    var radius: Float = 0f,
    var color: Int = 0,
    var life: Float = 0f,
    var maxLife: Float = 4.0f,
    var active: Boolean = false
)

class TickerNotification(
    var text: String = "",
    var color: Int = 0xFF06B6D4.toInt(),
    var life: Float = 0f,
    var maxLife: Float = 2.2f,
    var active: Boolean = false
)

class LightningArc(
    val xs: FloatArray = FloatArray(16),
    val ys: FloatArray = FloatArray(16),
    var pointCount: Int = 0,
    var life: Float = 0.22f,
    val color: Int = 0xFF38BDF8.toInt()
) {
    constructor(points: List<Pair<Float, Float>>, life: Float = 0.22f, color: Int = 0xFF38BDF8.toInt()) : this(
        life = life,
        color = color
    ) {
        val n = min(points.size, 16)
        pointCount = n
        for (i in 0 until n) {
            xs[i] = points[i].first
            ys[i] = points[i].second
        }
    }

    companion object {
        fun twoPoint(x1: Float, y1: Float, x2: Float, y2: Float, color: Int = 0xFF38BDF8.toInt(), life: Float = 0.22f): LightningArc {
            return LightningArc(life = life, color = color).apply {
                xs[0] = x1
                ys[0] = y1
                xs[1] = x2
                ys[1] = y2
                pointCount = 2
            }
        }
    }
}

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
        const val MAX_PARTICLES = 180
        const val MAX_GIBS = 96
        const val MAX_PROJECTILES = 140
        const val MAX_PICKUPS = 160
        const val MAX_FLOATING_TEXTS = 48
        const val MAX_SCORCHES = 24
        const val MAX_TICKERS = 4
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
    var cameraZoom = 1.0f
    var targetCameraZoom = 1.0f
    var shakeIntensity = 0f
    var hitStopTimer = 0f
    var damageVignetteTimer = 0f

    // Player 1 state
    var playerClass: HeroClass = HeroClass.CYBER_VANGUARD
    var playerSkin: ShipSkin = ShipSkin.CORE_CLASSIC
    var isClassAwakened: Boolean = false
    var ultimateLevel: Int = 0
    var ultimateCooldown: Float = 0f
    var ultimateMaxCooldown: Float = 14f
    var ultimateActiveTimer: Float = 0f
    var chronoFreezeTimer: Float = 0f
    var bloodMoonTimer: Float = 0f
    var cloneDamageLevel: Int = 1
    val shadowClones = ArrayList<ShadowClone>(2)
    var aoeScaleMult: Float = 1f
    var thornsEnabled: Boolean = false
    var nanoRepairRate: Float = 0f
    var skillRechargeMult: Float = 1f

    // 6 Distinct Hero Class Mechanics (Zero per-frame allocations)
    var vanguardKineticMeter: Float = 0f
    var strikerDashResetGuard: Float = 0f
    var mechOverclockTimer: Float = 0f
    val chronoTrailX = FloatArray(30)
    val chronoTrailY = FloatArray(30)
    var chronoTrailCursor = 0
    var chronoEchoX = 0f
    var chronoEchoY = 0f
    var chronoEchoFireTimer = 0f
    val soulWisps = Array(24) { SoulWisp() }
    var soulWispCursor = 0
    var reaperFrenzyTimer = 0f
    val strikerDecoys = Array(6) { StrikerDecoy() }
    var strikerDecoyCursor = 0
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

    // Full Authoritative P2 Class, Skin, Build & Synced Modal State
    var p2Class: HeroClass = HeroClass.CYBER_VANGUARD
    var p2Skin: ShipSkin = ShipSkin.CORE_CLASSIC
    var p2DashCooldown = 0f
    var p2DashMaxCooldown = 4.0f
    var p2UltimateLevel = 0
    var p2UltCooldown = 0f
    var p2Damage = 20f
    var p2FireRate = 2.5f
    var p2MoveSpeed = 315f
    var p2CritChance = 0.08f
    var p2Armor = 0f
    var p2Multishot = 1
    var p2Pierce = 0
    val p2ActiveWeapons = mutableMapOf<MysteryWeapon, Int>()
    val p2OwnedPassives = mutableSetOf<String>()
    val p2OwnedPassiveLevels = mutableMapOf<String, Int>()
    val p2EvolvedWeapons = mutableSetOf<WeaponEvolution>()

    var coopModalType = 0 // 0=none, 1=LEVEL_UP, 2=APEX_RELIC
    var coopP1Picked = false
    var coopP2Picked = false
    var coopP2PendingCards: List<InRunUpgrade> = emptyList()
    val coopP2PendingChoiceIds = ArrayList<String>(4)
    private val lightningHitIds = IntArray(16)
    var clientXpRatio = 0f
    var clientP1DashRatio = 0f
    var clientP1UltRatio = -1f
    var clientP2DashRatio = 0f
    var clientP2UltRatio = -1f
    val clientP1BuildTags = mutableListOf<String>()
    val clientP2BuildTags = mutableListOf<String>()
    var onClientCoopModalNeeded: ((Int, List<String>) -> Unit)? = null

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

    // Modes: Daily Challenge, Boss Rush, PvP & Nemesis (v8.1)
    var isDailyChallengeRun = false
    var isBossRushRun = false
    var bossesSlainThisRun = 0
    private var dailyModIndex = -1
    private var dailyRewardClaimedThisRun = false

    val nemesisSystem = NemesisSystem(upgrades.appContext)
    val pvpBoss = PvpBossController()
    val bossRush = BossRushManager(upgrades.appContext)
    val supportManager = TacticalSupportManager()
    val fusionSystem = WeaponFusionSystem()
    val protocolSystem = ProtocolSystem()
    val primitivesEngine = CombatPrimitivesEngine()
    val skillExecutionEngine = SkillExecutionEngine()
    val synergyDraftEngine = SynergyDraftEngine()
    val bossChestSystem = BossChestSystem()
    var onBossChestRewardOpened: ((List<BossChestSystem.BossChestRewardOption>) -> Unit)? = null
    var hyperOverdriveTimer: Float = 0f
    private val catalogWeaponLevels = IntArray(40)
    private val catalogWeaponCooldowns = FloatArray(40)
    private val evolvedWeaponLevels = IntArray(50)
    private val evolvedWeaponCooldowns = FloatArray(50)

    // v8.7 Anti-Instant-Death Telemetry, Shield Gate & 0.90s Kill-Cam Freeze (Zero-GC)
    class DamageLogEntry(
        var sourceLabel: String = "",
        var damage: Int = 0,
        var sourceX: Float = 0f,
        var sourceY: Float = 0f,
        var timeSec: Float = 0f
    )
    class DamageArcSlot(var angle: Float = 0f, var life: Float = 0f)
    class PlayerDmgText(var x: Float = 0f, var y: Float = 0f, var amount: Int = 0, var life: Float = 0f)

    val damageLog = Array(3) { DamageLogEntry() }
    var damageLogCursor = 0
    var damageLogCount = 0
    val damageArcs = Array(6) { DamageArcSlot() }
    val playerDmgTexts = Array(6) { PlayerDmgText() }
    var shieldGateCooldown = 0f
    var killCamTimer = 0f
    var killCamX = 0f
    var killCamY = 0f
    var killCamSource = ""
    var killCamDamage = 0
    private var pendingGameOverUnlock: List<MysteryWeapon> = emptyList()
    val plasmaEmbers = Array(96) { PlasmaEmber() }
    val swarmMissiles = Array(32) { SwarmMissile() }
    val arcPylons = Array(4) { ArcPylon() }
    val arcLightningVerts = FloatArray(128)
    var arcLightningVertCount = 0
    var arcLightningTimer = 0f
    var arcLightningColor = 0xFF00E5FF.toInt()
    private var plasmaTickTimer = 0f
    private var arcStormCastCounter = 0
    private var arcStormCooldown = 0f
    private var swarmCooldown = 0f
    private var fusionCooldown = 0f
    var isPvpMode = false
    var localPvpRole = PvpRole.HUNTER
    var bulletTimeTimer = 0f
    var perfectDodgeWindowTimer = 0f
    private var lastAttackerType: EnemyType? = null
    private var nemesisInvasionSpawned = false
    var pendingClientPvpSkill = -1
    var onBossRushTrialComplete: ((boss: BossArchetype, elapsed: Float, isNewBest: Boolean, perfectDodges: Int) -> Unit)? = null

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
    val introducedEnemyTypes = HashSet<EnemyType>(24)

    // v7.1 Era, Escalation & Cinematic Boss Entrance
    var escalationCombatTime = 0f
    val combatMinutes: Int get() = (escalationCombatTime / 60f).toInt()
    var currentChapter: GameChapter = GameChapter.SECTOR_BREACH
    var currentDifficulty: DifficultyTier = DifficultyTier.STANDARD
    val currentEra: Int
        get() = if (currentChapter != GameChapter.ENDLESS) {
            currentChapter.chapterNum.coerceIn(1, 5)
        } else {
            ((bossesSlainThisRun / 3) % 5) + 1
        }
    var activeCursedDeal: CursedDealType? = null
    var dashDisabledByCurse = false
    var healthDropsDisabledByCurse = false
    var cursedGreedActive = false
    var bloodFuryActive = false
    private var playerCornerTimer = 0f
    private var lastAnchorX = 0f
    private var lastAnchorY = 0f
    var bossIntroTimer = 0f
    var bossIntroName = ""
    var bossIntroTitle = ""
    var bossIntroEraText = ""
    var bossIntroColor = 0xFFF59E0B.toInt()
    val mines = ArrayList<ProximityMine>(24)
    val volatileBlasts = ArrayList<VolatileBlast>(16)

    private val eraRosters = arrayOf(
        arrayOf(EnemyType.SWARMER, EnemyType.SPITTER, EnemyType.BRUTE, EnemyType.VOLATILE_RUNNER),
        arrayOf(EnemyType.LASER_SNIPER, EnemyType.SHIELD_LANCER, EnemyType.MINE_LAYER, EnemyType.FIELD_MEDIC),
        arrayOf(EnemyType.MITOSIS_SPLITTER, EnemyType.STRIKER_DRONE, EnemyType.ARC_PYLON, EnemyType.MICRO_MISSILE_MECH),
        arrayOf(EnemyType.BLINK_STALKER, EnemyType.CLOAK_PHANTOM, EnemyType.GRAVITY_ANCHOR, EnemyType.RING_CASTER),
        arrayOf(EnemyType.ABYSSAL_VANGUARD, EnemyType.VOID_RAILGUNNER, EnemyType.RIFT_SUMMONER, EnemyType.OBLIVION_REAVER)
    )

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
    val scorchDecals = Array(MAX_SCORCHES) { ScorchDecal() }
    private var scorchCursor = 0
    val tickerQueue = Array(MAX_TICKERS) { TickerNotification() }
    private var tickerCursor = 0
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
    var onApexCoreOpened: ((List<ApexRelicOption>) -> Unit)? = null
    var onChapterCleared: ((GameChapter, Int) -> Unit)? = null
    var onNewThreatDetected: ((EnemyType, Int) -> Unit)? = null
    var onGameOver: ((wave: Int, kills: Int, gold: Int, newlyUnlocked: List<MysteryWeapon>) -> Unit)? = null

    private var pendingStartLevels = 0

    fun startNewRun(
        dailyChallenge: Boolean = false,
        coopHost: Boolean = false,
        coopClient: Boolean = false,
        bossRush: Boolean = false,
        pvpMode: Boolean = false,
        pvpBossArch: BossArchetype = BossArchetype.JUGGERNAUT,
        bossRushBoss: BossArchetype? = null,
        bossRushGauntlet: Boolean = false
    ) {
        playerClass = upgrades.selectedClass
        playerSkin = upgrades.selectedSkin
        currentChapter = upgrades.selectedChapter
        currentDifficulty = upgrades.selectedDifficulty
        activeCursedDeal = null
        dashDisabledByCurse = false
        healthDropsDisabledByCurse = false
        cursedGreedActive = false
        bloodFuryActive = false
        skillRechargeMult = 1f
        vanguardKineticMeter = 0f
        strikerDashResetGuard = 0f
        mechOverclockTimer = 0f
        chronoTrailCursor = 0
        chronoEchoX = 0f
        chronoEchoY = 0f
        chronoEchoFireTimer = 0f
        for (i in chronoTrailX.indices) { chronoTrailX[i] = 0f; chronoTrailY[i] = 0f }
        for (i in soulWisps.indices) soulWisps[i].active = false
        soulWispCursor = 0
        reaperFrenzyTimer = 0f
        for (i in strikerDecoys.indices) strikerDecoys[i].active = false
        strikerDecoyCursor = 0
        playerCornerTimer = 0f
        lastAnchorX = 0f
        lastAnchorY = 0f
        isDailyChallengeRun = dailyChallenge
        isBossRushRun = bossRush
        bossesSlainThisRun = 0
        dailyRewardClaimedThisRun = false
        dailyModIndex = if (dailyChallenge) upgrades.getDailyChallenge().modifierIndex else -1

        isCoopActive = coopHost || coopClient
        isCoopHost = coopHost
        isPvpMode = pvpMode
        bulletTimeTimer = 0f
        perfectDodgeWindowTimer = 0f
        lastAttackerType = null
        nemesisInvasionSpawned = false
        pendingClientPvpSkill = -1
        if (pvpMode) {
            pvpBoss.reset(pvpBossArch)
            localPvpRole = if (coopHost) (coopManager?.hostPvpRole ?: PvpRole.HUNTER) else (coopManager?.clientPvpRole ?: PvpRole.BOSS)
            this.bossRush.stop()
        } else {
            pvpBoss.active = false
            if (bossRush) {
                this.bossRush.startTrial(bossRushBoss ?: BossArchetype.JUGGERNAUT, bossRushGauntlet)
            } else {
                this.bossRush.stop()
            }
        }

        activeRelics.clear()
        if (!isDemoMode) {
            activeRelics.addAll(upgrades.equippedRelics)
        }
        quantumMagnetTimer = 6.0f
        freeRerollsLeft = 1 + upgrades.bastionBonusRerolls()
        if (upgrades.hasBastionStartShield()) {
            hasRegenShield = true
            shieldActive = true
        }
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
        cameraZoom = 1.0f
        targetCameraZoom = 1.0f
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

        fusionSystem.reset()
        protocolSystem.reset()
        primitivesEngine.reset()
        skillExecutionEngine.reset()
        synergyDraftEngine.resetForLevelUp()
        bossChestSystem.reset()
        hyperOverdriveTimer = 0f
        for (i in catalogWeaponLevels.indices) {
            catalogWeaponLevels[i] = 0
            catalogWeaponCooldowns[i] = 0f
        }
        for (i in evolvedWeaponLevels.indices) {
            evolvedWeaponLevels[i] = 0
            evolvedWeaponCooldowns[i] = 0f
        }
        shieldGateCooldown = 0f
        killCamTimer = 0f
        damageLogCursor = 0
        damageLogCount = 0
        for (i in damageArcs.indices) damageArcs[i].life = 0f
        for (i in playerDmgTexts.indices) playerDmgTexts[i].life = 0f
        // Unified VOID CORE UNIT: any unlocked base weapon can be equipped regardless of Chassis Skin
        // Chassis Skin is cosmetic only; combat identity comes from Dynamic Core Shift & drafted build.
        val startWep = upgrades.selectedStartWeapon
        activeWeapons[startWep] = 1
        fusionSystem.recordAffinity(WeaponFusionSystem.affinityForWeapon(startWep))
        chronoFreezeTimer = 0f
        bloodMoonTimer = 0f
        isClassAwakened = false
        ultimateLevel = 0
        ultimateCooldown = 0f
        ultimateMaxCooldown = 14f
        ultimateActiveTimer = 0f
        cloneDamageLevel = 1
        shadowClones.clear()
        aoeScaleMult = 1f
        thornsEnabled = false
        nanoRepairRate = 0f
        hp = maxHp
        playerDisplayHp = maxHp
        coopModalType = 0
        coopP1Picked = false
        coopP2Picked = false
        coopP2PendingCards = emptyList()
        coopP2PendingChoiceIds.clear()
        clientP1BuildTags.clear()
        clientP2BuildTags.clear()
        initCoopP2FromHandshake(
            coopManager?.remoteClientClassId ?: HeroClass.CYBER_VANGUARD.id,
            coopManager?.remoteClientSkinId ?: ShipSkin.CORE_CLASSIC.id
        )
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
        supportManager.reset(upgrades.selectedSupport, playerX, playerY)
        for (i in plasmaEmbers.indices) plasmaEmbers[i].active = false
        for (i in swarmMissiles.indices) swarmMissiles[i].active = false
        for (i in arcPylons.indices) arcPylons[i].active = false
        arcLightningVertCount = 0
        arcLightningTimer = 0f
        plasmaTickTimer = 0f
        arcStormCastCounter = 0
        arcStormCooldown = 0f
        swarmCooldown = 0f
        if (bossRush && bossRushBoss != null) {
            ultimateLevel = 1
            dashMaxCooldown = min(dashMaxCooldown, 2.5f)
            for (k in activeWeapons.keys.toList()) {
                activeWeapons[k] = 4
            }
            isBossPhaseActive = true
            bossSpawnedThisWave = true
            spawnEnemy(EnemyType.MEGA_BOSS, allowElite = false, forcedArchetype = bossRushBoss)
            pushTicker("غريزة الفراغ: مواجهة ${bossRushBoss.nameAr}!", 0xFF22D3EE.toInt(), 2.4f)
        }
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
        if (playerClass == HeroClass.VOID_ARCANIST) damage *= 1.12f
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
        escalationCombatTime = 0f
        bossIntroTimer = 0f
        mines.clear()
        volatileBlasts.clear()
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
        for (i in scorchDecals.indices) scorchDecals[i].active = false
        scorchCursor = 0
        for (i in tickerQueue.indices) tickerQueue[i].active = false
        tickerCursor = 0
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
            else -> currentChapter.nameAr
        }
        val bannerSub = when {
            bossRush -> "اختر 5 ترقيات وواجه الزعماء متتالين!"
            isDailyChallengeRun -> upgrades.getDailyChallenge().titleAr
            else -> "${playerClass.nameAr} • ${currentDifficulty.nameAr}"
        }
        showBanner(title, bannerSub, currentChapter.gridColor, 2.0f)

        if (!coopClient && !isDemoMode) {
            pendingStartLevels = upgrades.startingBonusLevels() + (if (bossRush) 5 else 0)
            if (pendingStartLevels > 0) {
                pendingStartLevels--
                triggerLevelUpDraft()
            }
        }
    }

    fun canRerollDraft(): Boolean = freeRerollsLeft > 0 || upgrades.gold >= rerollGoldCost

    fun computeXpToNext(lvl: Int): Int = when {
        lvl <= 1 -> 14
        lvl == 2 -> 24
        lvl == 3 -> 36
        else -> (36.0 * Math.pow(1.48, (lvl - 3).toDouble())).toInt()
    }

    fun computeBossKillMilestone(index: Int): Int = when {
        index in 0..2 -> currentChapter.bossTriggers[index]
        else -> {
            val base = currentChapter.bossTriggers[2]
            val extraSteps = index - 2
            base + extraSteps * 380 + (extraSteps * (extraSteps - 1) / 2) * 120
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
        return upgrades.rollDraftOptions(activeWeapons, multishot, ownedPassives, evolvedWeapons, banishedUpgradeIds, ownedPassiveLevels, playerClass, fusionSystem, protocolSystem)
    }

    fun banishDraftCard(card: InRunUpgrade): List<InRunUpgrade>? {
        if (banishesLeft <= 0) return null
        banishesLeft--
        banishedUpgradeIds.add(card.id)
        audio.hapticTick()
        return upgrades.rollDraftOptions(activeWeapons, multishot, ownedPassives, evolvedWeapons, banishedUpgradeIds, ownedPassiveLevels, playerClass, fusionSystem, protocolSystem)
    }

    fun effectiveDpsEstimate(): Int {
        val berserk = if (activeRelics.contains(SpaceRelic.BERSERK_CHIP) && hp < maxHp * 0.4f) 1.4f else 1f
        val ocDmg = if (isPlayerOvercharged) 1.3f else 1f
        val ocRate = if (isPlayerOvercharged) 1.6f else 1f
        val avgCrit = 1f + critChance * (critMultiplier - 1f)
        return (damage * berserk * ocDmg * multishot * fireRate * ocRate * avgCrit).toInt()
    }

    fun triggerDash(): Boolean {
        if (isCoopActive && !isCoopHost && !isPvpMode) {
            coopManager?.sendClientInput(inputX, inputY, true)
            return true
        }
        if (isPvpMode && localPvpRole == PvpRole.BOSS) return false
        if (dashDisabledByCurse || dashCooldown > 0f || dashActiveTimer > 0f) return false
        dashCooldown = dashMaxCooldown
        dashActiveTimer = 0.18f
        perfectDodgeWindowTimer = BossRushManager.PERFECT_DODGE_WINDOW_SEC
        squashX = 1.28f
        squashY = 0.76f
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
        protocolSystem.spawnRift(playerX, playerY)
        primitivesEngine.onPlayerDash(this)
        skillExecutionEngine.onDash(this, playerX, playerY)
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
        var newShift: CoreShiftAffinity? = null
        if (up.fusionMatch != null) {
            if (fusionSystem.executeFusion(up.fusionMatch, activeWeapons)) {
                pushTicker("دمج أسطوري: ${up.fusionMatch.fusion.nameAr} (خانة محررة!)", up.fusionMatch.fusion.color, 2.8f)
                audio.playChest()
                newShift = fusionSystem.activeCoreShift
            }
        } else if (up.branchWeapon != null && up.branchChoice != null) {
            fusionSystem.selectBranch(up.branchWeapon, up.branchChoice)
            val cur = activeWeapons[up.branchWeapon] ?: 3
            activeWeapons[up.branchWeapon] = (cur + 1).coerceAtMost(5)
            newShift = fusionSystem.recordAffinity(WeaponFusionSystem.affinityForWeapon(up.branchWeapon))
            pushTicker(up.titleAr, 0xFF00E5FF.toInt(), 2.2f)
        } else if (up.protocol != null) {
            if (protocolSystem.activate(up.protocol)) {
                newShift = fusionSystem.recordAffinity(up.protocol.affinity)
                pushTicker("بروتوكول مفعّل: ${up.protocol.nameAr}", up.protocol.color, 2.4f)
            }
        } else if (up.evolution != null) {
            evolvedWeapons.add(up.evolution)
            pushTicker("تطور أسطوري: ${up.evolution.nameAr}", 0xFFFACC15.toInt(), 2.4f)
            if (!isDemoMode) {
                upgrades.markEvolutionDiscovered(up.evolution)
                upgrades.tryUnlockAchievement(Achievement.FIRST_EVO)?.let { showAchievementToast(it) }
            }
        } else if (up.weapon != null) {
            val cur = activeWeapons[up.weapon] ?: 0
            activeWeapons[up.weapon] = (cur + 1).coerceAtMost(5)
            newShift = fusionSystem.recordAffinity(WeaponFusionSystem.affinityForWeapon(up.weapon))
        } else if (up.id == "fallback_heal_nova" || up.id == "fallback_heal_dmg") {
            hp = min(maxHp, hp + maxHp * 0.35f)
            addParticle(Particle(playerX, playerY, 0f, 0f, 180f, 0xFF00FF9C.toInt(), 0.35f, 0.35f, isRing = true))
        } else if (up.id == "fallback_shard_surge" || up.id == "fallback_gold_rate") {
            runGold += 50
            ultimateCooldown = max(0f, ultimateCooldown - 3f)
        } else if (up.id == "fallback_shield_reset" || up.id == "fallback_crit_heal") {
            shieldActive = true
            shieldCooldown = 0f
        } else {
            ownedPassives.add(up.id)
            ownedPassiveLevels[up.id] = ((ownedPassiveLevels[up.id] ?: 0) + 1).coerceAtMost(UpgradeSystem.MAX_PASSIVE_LEVEL)
            when (up.id) {
                // Cyber Vanguard
                "titan_plating" -> {
                    armor += 3.0f
                    maxHp += 45f
                    hp = min(maxHp, hp + 45f)
                }
                "thorns_matrix" -> thornsEnabled = true
                "unstoppable_momentum" -> {
                    moveSpeed *= 1.12f
                    damage *= 1.20f
                }
                "vanguard_hp" -> {
                    maxHp += 50f
                    hp = min(maxHp, hp + 60f)
                }
                "vanguard_cleave" -> {
                    damage *= 1.25f
                    pierce += 1
                }
                // Void Arcanist
                "mana_surge" -> fireRate *= 1.22f
                "astral_resonance" -> aoeScaleMult *= 1.25f
                "void_burn" -> damage *= 1.28f
                "arcanist_frost" -> frostSlow = true
                "arcanist_magnet" -> magnetRange *= 1.40f
                // Phantom Striker
                "lethal_precision" -> {
                    critChance = (critChance + 0.12f).coerceAtMost(0.90f)
                    critMultiplier += 0.35f
                }
                "adrenaline_rush" -> {
                    moveSpeed *= 1.18f
                    fireRate *= 1.18f
                }
                "evasion_cloak" -> {
                    hasRegenShield = true
                    shieldActive = true
                    shieldCooldown = 0f
                }
                "striker_lifesteal" -> lifesteal = true
                "striker_ricochet" -> {
                    ricochet += 1
                    projSpeed *= 1.25f
                }
                // Mech Artificer
                "overclocked_circuits" -> fireRate *= 1.25f
                "scrap_salvage" -> multishot += 1
                "nano_repair" -> {
                    nanoRepairRate += 3f
                    maxHp += 25f
                    hp = min(maxHp, hp + 25f)
                }
                "artificer_boom" -> corpseExplosion = true
                "artificer_gold" -> {
                    goldMult *= 1.25f
                    spawnGoldRing(8)
                }
                // Chrono Weaver
                "time_dilation" -> fireRate *= 1.22f
                "echo_resonance" -> aoeScaleMult *= 1.25f
                "paradox_shield" -> {
                    hasRegenShield = true
                    shieldActive = true
                    shieldCooldown = 0f
                }
                "chrono_haste" -> {
                    moveSpeed *= 1.18f
                    damage *= 1.16f
                }
                "stasis_mastery" -> frostSlow = true
                // Crimson Reaper
                "blood_pact" -> {
                    damage *= 1.35f
                    maxHp = max(40f, maxHp * 0.90f)
                    hp = min(hp, maxHp)
                }
                "crimson_drain" -> lifesteal = true
                "berserk_threshold" -> fireRate *= 1.24f
                "sanguine_frenzy" -> {
                    critChance = (critChance + 0.12f).coerceAtMost(0.90f)
                    critMultiplier += 0.30f
                }
                "reaper_scythe_edge" -> {
                    damage *= 1.22f
                    pierce += 1
                }
            }
        }

        if (pendingStartLevels > 0) {
            pendingStartLevels--
            triggerLevelUpDraft()
        }
        newShift?.let { pushTicker(it.tickerAr, it.color, 2.5f) }
    }

    private fun showAchievementToast(ach: Achievement) {
        achToastTitle = " إنجاز: ${ach.titleAr} (+${ach.rewardGold})"
        achToastTimer = 3.2f
        audio.playUnlock()
    }

    fun update(dt: Float) {
        if (killCamTimer > 0f) {
            killCamTimer = max(0f, killCamTimer - dt)
            if (killCamTimer <= 0f) {
                audio.notifyMenuOrRestState(true)
                onGameOver?.invoke(wave, kills, runGold, pendingGameOverUnlock)
            }
            return
        }
        if (shieldGateCooldown > 0f) shieldGateCooldown = max(0f, shieldGateCooldown - dt)
        for (i in damageArcs.indices) if (damageArcs[i].life > 0f) damageArcs[i].life = max(0f, damageArcs[i].life - dt)
        for (i in playerDmgTexts.indices) {
            if (playerDmgTexts[i].life > 0f) {
                playerDmgTexts[i].life = max(0f, playerDmgTexts[i].life - dt)
                playerDmgTexts[i].y -= 36f * dt
            }
        }
        if (isCoopActive) {
            val cm = coopManager
            cm?.updateConnectionWatchdog()
            if (cm != null && (cm.isReconnecting || cm.reconnectTimedOut)) {
                return // 8-second Reconnect Freeze preserves full Host/Client state cleanly
            }
        }

        if (isPvpMode && pvpBoss.active) {
            updatePvpMatch(dt)
            return
        }

        if (isCoopActive && !isCoopHost) {
            coopManager?.sendClientInput(inputX, inputY, false)
            applyCoopClientSnapshot(dt)
            return
        }

        if (isCoopActive && isCoopHost) {
            val cm = coopManager
            if (cm != null && cm.clientMetaUpdated.compareAndSet(true, false)) {
                initCoopP2FromHandshake(cm.remoteClientClassId, cm.remoteClientSkinId)
            }
            if (coopModalType != 0) {
                if (cm != null && !coopP2Picked && cm.remotePickModalType == coopModalType && cm.remotePickId.isNotEmpty()) {
                    val pickedId = cm.remotePickId
                    cm.remotePickModalType = 0
                    cm.remotePickId = ""
                    if (coopModalType == 1) applyCoopP2UpgradeById(pickedId) else applyCoopP2ApexByType(pickedId)
                    coopP2Picked = true
                }
                if (coopP1Picked && coopP2Picked) {
                    coopModalType = 0
                    coopP1Picked = false
                    coopP2Picked = false
                } else {
                    cm?.sendHostState(this, isPaused = true)
                    return
                }
            }
        }

        if (hitStopTimer > 0f) {
            hitStopTimer -= dt
            return
        }

        barrelsDetonatedThisTick = 0
        val inBossIntro = bossIntroTimer > 0f
        var justFinishedBossIntro = false
        if (inBossIntro) {
            bossIntroTimer -= dt
            if (bossIntroTimer <= 0f) {
                bossIntroTimer = 0f
                invulnTimer = max(invulnTimer, 0.8f) // 0.8s post-intro protection
                justFinishedBossIntro = true
            }
        }
        if (bulletTimeTimer > 0f) bulletTimeTimer = max(0f, bulletTimeTimer - dt)
        if (perfectDodgeWindowTimer > 0f) perfectDodgeWindowTimer = max(0f, perfectDodgeWindowTimer - dt)
        val simDt = when {
            inBossIntro -> dt * 0.25f
            bulletTimeTimer > 0f -> dt * BossRushManager.BULLET_TIME_SCALE
            else -> dt
        }
        elapsedRunTime += simDt
        if (isBossRushRun && bossRush.active) {
            bossRush.recordSample(simDt, playerX, playerY, playerAngle, dashActiveTimer > 0f)
        }
        if (!isPvpMode && !isBossRushRun && !isDemoMode && !nemesisInvasionSpawned && nemesisSystem.activeNemesis != null && elapsedRunTime >= 18f) {
            spawnNemesisInvader()
        }
        if (!isBossPhaseActive && !inBossIntro) {
            escalationCombatTime += simDt
        }
        if (bannerTimer > 0f) bannerTimer -= dt
        if (achToastTimer > 0f) achToastTimer -= dt
        if (strikerDashResetGuard > 0f) strikerDashResetGuard = max(0f, strikerDashResetGuard - simDt)
        if (mechOverclockTimer > 0f) mechOverclockTimer = max(0f, mechOverclockTimer - simDt)
        if (reaperFrenzyTimer > 0f) reaperFrenzyTimer = max(0f, reaperFrenzyTimer - simDt)
        updateClassMechanics(simDt)
        primitivesEngine.update(simDt, this)
        skillExecutionEngine.update(simDt, this)
        if (hyperOverdriveTimer > 0f) hyperOverdriveTimer = max(0f, hyperOverdriveTimer - simDt)
        val overRate = if (hyperOverdriveTimer > 0f) 1.65f else 1.0f
        val catalogList = WeaponCatalog.allWeapons
        val catCount = min(catalogList.size, catalogWeaponLevels.size)
        for (ci in 0 until catCount) {
            val lvl = catalogWeaponLevels[ci]
            if (lvl <= 0) continue
            catalogWeaponCooldowns[ci] -= simDt * overRate
            if (catalogWeaponCooldowns[ci] <= 0f) {
                val wDef = catalogList[ci]
                catalogWeaponCooldowns[ci] = (wDef.baseCooldown / (1f + (lvl - 1) * 0.08f)).coerceAtLeast(0.16f)
                primitivesEngine.fireWeapon(wDef, lvl, this, damage)
            }
        }
        val evoList = EvolutionCatalog.evolvedWeapons
        val evoCount = min(evoList.size, evolvedWeaponLevels.size)
        for (ei in 0 until evoCount) {
            val lvl = evolvedWeaponLevels[ei]
            if (lvl <= 0) continue
            evolvedWeaponCooldowns[ei] -= simDt * overRate
            if (evolvedWeaponCooldowns[ei] <= 0f) {
                val eDef = evoList[ei]
                evolvedWeaponCooldowns[ei] = (eDef.baseCooldown / (1f + (lvl - 1) * 0.08f)).coerceAtLeast(0.14f)
                primitivesEngine.fireWeapon(eDef, lvl, this, damage)
            }
        }
        for (i in tickerQueue.indices) {
            val t = tickerQueue[i]
            if (t.active) {
                t.life -= dt
                if (t.life <= 0f) t.active = false
            }
        }
        val squashLerp = min(1f, 12f * dt)
        squashX += (1f - squashX) * squashLerp
        squashY += (1f - squashY) * squashLerp
        targetCameraZoom = if (isBossPhaseActive || bossIntroTimer > 0f) 0.90f else 1.0f
        val zoomLerp = 1f - kotlin.math.exp(-4.5f * dt)
        cameraZoom += (targetCameraZoom - cameraZoom) * zoomLerp
        if (!justFinishedBossIntro && invulnTimer > 0f) invulnTimer -= dt
        if (playerHitFlash > 0f) playerHitFlash -= dt
        if (cannonRecoil > 0f) cannonRecoil = max(0f, cannonRecoil - simDt * 6.5f)
        if (muzzleFlashTimer > 0f) muzzleFlashTimer = max(0f, muzzleFlashTimer - simDt)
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

        // Mech Artificer & Nano Repair HP regeneration
        val regenAmt = (if (playerClass == HeroClass.MECH_ARTIFICER) 2f else 0f) + nanoRepairRate
        if (regenAmt > 0f && hp > 0f && hp < maxHp) {
            valkyrieHealTimer -= dt
            if (valkyrieHealTimer <= 0f) {
                valkyrieHealTimer = 1.0f
                hp = min(maxHp, hp + regenAmt)
            }
        }
        if (ultimateCooldown > 0f) ultimateCooldown = max(0f, ultimateCooldown - dt)
        if (ultimateActiveTimer > 0f) ultimateActiveTimer = max(0f, ultimateActiveTimer - dt)
        if (chronoFreezeTimer > 0f) chronoFreezeTimer = max(0f, chronoFreezeTimer - dt)
        if (bloodMoonTimer > 0f) bloodMoonTimer = max(0f, bloodMoonTimer - dt)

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

        updateWaveDirector(simDt)
        updateWeatherAndZones(simDt)
        updateProps(simDt)
        updatePlayer(simDt)
        if (isCoopActive && isCoopHost) updateCoopP2(simDt)
        updateDrone(simDt)
        updateShadowClones(simDt)
        updateTacticalSupport(simDt)
        updateProtocolAndFusionCombat(simDt)
        updateWeapons(simDt)
        updateEnemies(simDt)
        updateProjectiles(simDt)
        updateEnemyBullets(simDt)
        updatePickups(simDt)
        flushPendingRemovals()
        updateEffects(simDt)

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
                    pushTicker("منطقة الشحن الفائق! قف داخل الدائرة الزرقاء", 0xFF06B6D4.toInt())
                }
                2 -> {
                    for (i in 0 until 5) {
                        val a = Random.nextFloat() * 2f * PI.toFloat()
                        val d = 90f + Random.nextFloat() * 280f
                        hazardMeteors.add(HazardMeteor(playerX + cos(a) * d, playerY + sin(a) * d))
                    }
                    pushTicker("عاصفة النيازك! احذر الدوائر الحمراء", 0xFFFF7A00.toInt())
                }
                else -> {
                    ionStormTimer = 8.0f
                    ionStrikeTick = 0.2f
                    dashCooldown = 0f
                    pushTicker("عاصفة أيونية! شحن اندفاع فوري", 0xFF38BDF8.toInt())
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
                    lightningArcs.add(LightningArc.twoPoint(target.x + 30f, target.y - 420f, target.x, target.y, color = 0xFF38BDF8.toInt()))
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
                    pushTicker("تم إنعاش الشريك! (50% صحة)", 0xFF10B981.toInt())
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
                    pushTicker("تم إنعاش المضيف! (50% صحة)", 0xFF06B6D4.toInt())
                }
            } else {
                p1ReviveProgress = max(0f, p1ReviveProgress - dt * 0.35f)
            }
        }

        if (cm.remoteDashRequested.compareAndSet(true, false) && p2DashCooldown <= 0f) {
            p2DashCooldown = p2DashMaxCooldown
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
        if (p2DashCooldown > 0f) p2DashCooldown = max(0f, p2DashCooldown - dt)
        if (p2UltCooldown > 0f) p2UltCooldown = max(0f, p2UltCooldown - dt)
        if (cm.remoteUltRequested.compareAndSet(true, false) && p2UltimateLevel > 0 && p2UltCooldown <= 0f) {
            p2UltCooldown = 14f
            val ultDmg = p2Damage * (5f + p2UltimateLevel * 1.5f)
            addParticle(Particle(p2X, p2Y, 0f, 0f, 420f, p2Class.accentColor, 0.45f, 0.45f, isRing = true))
            for (e in enemies) {
                if (!e.isDead && hypot(e.x - p2X, e.y - p2Y) <= 420f) {
                    damageEnemy(e, ultDmg, true, 0f, 0f, "ألتيمت الشريك")
                }
            }
            audio.playNova()
        }

        p2Vx = cm.remoteInputX * p2MoveSpeed
        p2Vy = cm.remoteInputY * p2MoveSpeed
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
                p2FireCooldown = 1f / p2FireRate
                val a = atan2(nearest.y - p2Y, nearest.x - p2X)
                p2Angle = a
                val shots = p2Multishot
                for (s in 0 until shots) {
                    val spread = (s - (shots - 1) * 0.5f) * 0.14f
                    val sa = a + spread
                    projectiles.add(
                        Projectile(
                            x = p2X + cos(sa) * 20f,
                            y = p2Y + sin(sa) * 20f,
                            vx = cos(sa) * projSpeed,
                            vy = sin(sa) * projSpeed,
                            damage = p2Damage,
                            radius = 7f,
                            pierceLeft = p2Pierce,
                            ricochetLeft = 0,
                            isCrit = Random.nextFloat() < p2CritChance,
                            color = p2Class.accentColor,
                            weaponTag = "الشريك",
                            ownerId = 2
                        )
                    )
                }
            }
        }
    }

    fun initCoopP2FromHandshake(classId: String, skinId: String) {
        p2Class = HeroClass.entries.firstOrNull { it.id == classId } ?: HeroClass.CYBER_VANGUARD
        p2Skin = ShipSkin.entries.firstOrNull { it.id == skinId } ?: ShipSkin.CORE_CLASSIC
        p2ActiveWeapons.clear()
        p2OwnedPassives.clear()
        p2OwnedPassiveLevels.clear()
        p2EvolvedWeapons.clear()
        p2MaxHp = 100f + upgrades.bonusMaxHp()
        p2Damage = 20f * upgrades.damageMultiplier()
        p2FireRate = 2.5f * upgrades.fireRateMultiplier()
        p2MoveSpeed = 315f * upgrades.moveSpeedMultiplier()
        p2CritChance = 0.08f + upgrades.bonusCritChance()
        p2Armor = upgrades.armorReduction()
        p2DashMaxCooldown = 4.0f
        p2DashCooldown = 0f
        p2UltimateLevel = 0
        p2UltCooldown = 0f
        p2Multishot = 1
        p2Pierce = 0
        // Unified VOID CORE UNIT: open starting weapon + cosmetic Chassis Skin only
        val startWep = upgrades.selectedStartWeapon
        p2ActiveWeapons[startWep] = 1
        p2Hp = p2MaxHp
    }

    fun applyCoopP2UpgradeById(upgradeId: String) {
        val card = coopP2PendingCards.firstOrNull { it.id == upgradeId } ?: return
        applyCoopP2Upgrade(card)
    }

    fun applyCoopP2Upgrade(card: InRunUpgrade) {
        if (card.evolution != null) {
            p2EvolvedWeapons.add(card.evolution)
            p2Damage *= 1.25f
        } else if (card.weapon != null) {
            val cur = p2ActiveWeapons[card.weapon] ?: 0
            p2ActiveWeapons[card.weapon] = cur + 1
            p2Damage *= 1.08f
            p2FireRate *= 1.06f
        } else {
            p2OwnedPassives.add(card.id)
            p2OwnedPassiveLevels[card.id] = (p2OwnedPassiveLevels[card.id] ?: 0) + 1
            p2Damage *= 1.12f
            p2FireRate *= 1.08f
            p2MaxHp += 20f
            p2Hp = min(p2MaxHp, p2Hp + 20f)
        }
    }

    fun applyCoopP2ApexByType(typeName: String) {
        when (typeName) {
            ApexRelicType.SUMMON_CLONE.name -> p2Damage *= 1.25f
            ApexRelicType.CLASS_ULTIMATE.name -> p2UltimateLevel++
            else -> {
                p2Damage *= 1.25f; p2FireRate *= 1.20f; p2MaxHp *= 1.25f; p2Hp = p2MaxHp
            }
        }
    }

    fun nearestAlivePlayerTo(ex: Float, ey: Float): Pair<Float, Float> {
        if (!isCoopActive || p2Downed) return playerX to playerY
        if (p1Downed) return p2X to p2Y
        val d1 = hypot(playerX - ex, playerY - ey)
        val d2 = hypot(p2X - ex, p2Y - ey)
        return if (d2 < d1) (p2X to p2Y) else (playerX to playerY)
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
                pushTicker("سقط الشريك! اقترب 3ث لإنعاشه", 0xFFFF2A4B.toInt())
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

                if (header.size >= 36) {
                    level = header[18].toIntOrNull() ?: level
                    clientXpRatio = (header[19].toFloatOrNull() ?: 0f).coerceIn(0f, 1f)
                    nextBossKillMilestone = header[20].toIntOrNull() ?: nextBossKillMilestone
                    clientP1DashRatio = header[21].toFloatOrNull() ?: 0f
                    clientP1UltRatio = header[22].toFloatOrNull() ?: -1f
                    clientP2DashRatio = header[23].toFloatOrNull() ?: 0f
                    clientP2UltRatio = header[24].toFloatOrNull() ?: -1f
                    playerClass = HeroClass.entries.getOrElse(header[25].toIntOrNull() ?: 0) { HeroClass.CYBER_VANGUARD }
                    playerSkin = ShipSkin.entries.getOrElse(header[26].toIntOrNull() ?: 0) { ShipSkin.CORE_CLASSIC }
                    p2Class = HeroClass.entries.getOrElse(header[27].toIntOrNull() ?: 0) { HeroClass.CYBER_VANGUARD }
                    p2Skin = ShipSkin.entries.getOrElse(header[28].toIntOrNull() ?: 0) { ShipSkin.CORE_CLASSIC }
                    bossIntroTimer = header[29].toFloatOrNull() ?: 0f
                    val newModal = header[30].toIntOrNull() ?: 0
                    coopP1Picked = header[31] == "1"
                    coopP2Picked = header[32] == "1"

                    clientP1BuildTags.clear()
                    if (header[33].isNotEmpty()) clientP1BuildTags.addAll(header[33].split("+"))
                    clientP2BuildTags.clear()
                    if (header[34].isNotEmpty()) clientP2BuildTags.addAll(header[34].split("+"))

                    val choiceIds = if (header[35].isNotEmpty()) header[35].split("+") else emptyList()
                    coopP2PendingChoiceIds.clear()
                    coopP2PendingChoiceIds.addAll(choiceIds)
                    if (header.size >= 38) {
                        currentChapter = GameChapter.entries.getOrElse(header[36].toIntOrNull() ?: 0) { GameChapter.SECTOR_BREACH }
                        currentDifficulty = DifficultyTier.entries.getOrElse(header[37].toIntOrNull() ?: 0) { DifficultyTier.STANDARD }
                    }
                    if (newModal != 0 && !coopP2Picked && (coopModalType != newModal)) {
                        coopModalType = newModal
                        onClientCoopModalNeeded?.invoke(newModal, choiceIds)
                    } else if (newModal == 0) {
                        coopModalType = 0
                    }
                }
            }
            enemies.clear()
            var anyBoss = false
            if (sections.size > 1 && sections[1].isNotEmpty()) {
                val eTokens = sections[1].split(";")
                var idx = 1
                for (tok in eTokens) {
                    val f = tok.split(",")
                    if (f.size >= 3) {
                        if (f.size >= 13) {
                            val eid = f[0].toIntOrNull() ?: idx++
                            val t = EnemyType.entries.getOrElse(f[1].toIntOrNull() ?: 0) { EnemyType.SWARMER }
                            val ex = f[2].toFloatOrNull() ?: continue
                            val ey = f[3].toFloatOrNull() ?: continue
                            val ehp = f[4].toFloatOrNull() ?: t.baseHp
                            val emax = (f[5].toFloatOrNull() ?: t.baseHp).coerceAtLeast(1f)
                            val enemyObj = Enemy(eid, t, ex, ey, ehp, emax, t.baseSpeed, if (t == EnemyType.MINI_BOSS || t == EnemyType.MEGA_BOSS) 92f else t.radius)
                            enemyObj.mutationAura = f[6].toIntOrNull() ?: 0
                            val archOrd = f[7].toIntOrNull() ?: -1
                            if (archOrd >= 0) enemyObj.bossArchetype = BossArchetype.entries.getOrNull(archOrd)
                            enemyObj.enraged = f[8] == "1"
                            enemyObj.actionState = f[9].toIntOrNull() ?: 0
                            enemyObj.stateTimer = f[10].toFloatOrNull() ?: 0f
                            enemyObj.targetX = f[11].toFloatOrNull() ?: 0f
                            enemyObj.targetY = f[12].toFloatOrNull() ?: 0f
                            if (enemyObj.isBoss) anyBoss = true
                            enemies.add(enemyObj)
                        } else {
                            val t = EnemyType.entries.getOrElse(f[0].toIntOrNull() ?: 0) { EnemyType.SWARMER }
                            val ex = f[1].toFloatOrNull() ?: continue
                            val ey = f[2].toFloatOrNull() ?: continue
                            enemies.add(Enemy(idx++, t, ex, ey, t.baseHp, t.baseHp, t.baseSpeed, t.radius))
                        }
                    }
                }
            }
            isBossPhaseActive = anyBoss
            projectiles.clear()
            if (sections.size > 2 && sections[2].isNotEmpty()) {
                val pTokens = sections[2].split(";")
                for (tok in pTokens) {
                    val f = tok.split(",")
                    if (f.size >= 4) {
                        val owner = f[0].toIntOrNull() ?: 1
                        val px = f[1].toFloatOrNull() ?: continue
                        val py = f[2].toFloatOrNull() ?: continue
                        val col = f[3].toIntOrNull() ?: 0xFF06B6D4.toInt()
                        projectiles.add(Projectile(px, py, 0f, 0f, 0f, 6f, 0, 0, false, color = col, ownerId = owner))
                    } else if (f.size >= 3) {
                        val px = f[0].toFloatOrNull() ?: continue
                        val py = f[1].toFloatOrNull() ?: continue
                        val col = f[2].toIntOrNull() ?: 0xFF06B6D4.toInt()
                        projectiles.add(Projectile(px, py, 0f, 0f, 0f, 6f, 0, 0, false, color = col))
                    }
                }
            }
            enemyBullets.clear()
            if (sections.size > 3 && sections[3].isNotEmpty()) {
                val bTokens = sections[3].split(";")
                for (tok in bTokens) {
                    val f = tok.split(",")
                    if (f.size >= 4) {
                        val bx = f[0].toFloatOrNull() ?: continue
                        val by = f[1].toFloatOrNull() ?: continue
                        val br = f[2].toFloatOrNull() ?: 8f
                        val col = f[3].toIntOrNull() ?: 0xFFEF4444.toInt()
                        enemyBullets.add(EnemyBullet(bx, by, 0f, 0f, 0f, br, color = col))
                    }
                }
            }
            pickups.clear()
            if (sections.size > 4 && sections[4].isNotEmpty()) {
                val pkTokens = sections[4].split(";")
                for (tok in pkTokens) {
                    val f = tok.split(",")
                    if (f.size >= 4) {
                        val isG = f[0] == "1"
                        val pkx = f[1].toFloatOrNull() ?: continue
                        val pky = f[2].toFloatOrNull() ?: continue
                        val pkv = f[3].toIntOrNull() ?: 1
                        pickups.add(Pickup(pkx, pky, isGold = isG, value = pkv))
                    }
                }
            }
            if (sections.size > 5 && sections[5].isNotEmpty()) {
                val sf = sections[5].split(",")
                if (sf.size >= 9) {
                    val sm = supportManager
                    sm.equippedSupport = TacticalSupportType.entries.getOrNull(sf[0].toIntOrNull() ?: 0) ?: sm.equippedSupport
                    sm.phantomActive = sf[1] == "1"
                    sm.phantomX = sf[2].toFloatOrNull() ?: sm.phantomX
                    sm.phantomY = sf[3].toFloatOrNull() ?: sm.phantomY
                    sm.summonActive = sf[4] == "1"
                    sm.summonClass = HeroClass.entries.getOrNull(sf[5].toIntOrNull() ?: 0) ?: sm.summonClass
                    sm.summonX = sf[6].toFloatOrNull() ?: sm.summonX
                    sm.summonY = sf[7].toFloatOrNull() ?: sm.summonY
                    val hIds = sf[8].split("+")
                    for (hi in 0 until min(3, hIds.size)) {
                        sm.hijackedEnemyIds[hi] = hIds[hi].toIntOrNull() ?: -1
                    }
                    for (e in enemies) {
                        e.isHijacked = (e.id == sm.hijackedEnemyIds[0] || e.id == sm.hijackedEnemyIds[1] || e.id == sm.hijackedEnemyIds[2]) && e.id != -1
                    }
                    if (sf.size >= 11) {
                        val shiftOrd = sf[9].toIntOrNull() ?: -1
                        fusionSystem.activeCoreShift = if (shiftOrd in CoreShiftAffinity.entries.indices) CoreShiftAffinity.entries[shiftOrd] else null
                        protocolSystem.phaseMirrorReady = sf[10] == "1"
                    }
                    if (sf.size >= 16) {
                        val sm2 = supportManager
                        sm2.phantomAngle = (sf[11].toIntOrNull() ?: 0) / 100f
                        if (sf[12] == "1" && sm2.phantomPeelFlash <= 0f) sm2.phantomPeelFlash = 0.28f
                        sm2.phantomHasSniperLock = sf[13] == "1"
                        sm2.phantomTargetX = sf[14].toFloatOrNull() ?: sm2.phantomTargetX
                        sm2.phantomTargetY = sf[15].toFloatOrNull() ?: sm2.phantomTargetY
                    }
                    if (sf.size >= 19) {
                        val hasChest = sf[16] == "1"
                        val cs = bossChestSystem.slots[0]
                        if (hasChest) {
                            cs.active = true
                            cs.opened = false
                            cs.x = sf[17].toFloatOrNull() ?: cs.x
                            cs.y = sf[18].toFloatOrNull() ?: cs.y
                        } else {
                            cs.active = false
                        }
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
                BossArchetype.CRYO_LEVIATHAN -> "لوياثان الجليد — حلقات صقيع مبطئة!"
                BossArchetype.GRAVITY_SINGULARITY -> "ثقب الجاذبية — يسحبك نحو المركز ثم ينفجر!"
                BossArchetype.NECRO_SOVEREIGN -> "ملك الموتى — يستدعي جيشاً ويمطر جماجم!"
                BossArchetype.STORM_VALKYRIE -> "فالكيري العاصفة — خطوط صواعق متقاطعة!"
                BossArchetype.MAGMA_COLOSSUS -> "عملاق الصهارة — وابل نيازك وحمم بركانية!"
                BossArchetype.CHRONO_WARDEN -> "حارس الزمن — إبطاء زمني وزخات إبرة!"
                BossArchetype.PLAGUE_HYDRA -> "هيدرا الطاعون — مخاريط سم وحقول سامة!"
                BossArchetype.IRON_BEHEMOTH -> "الوحش الحديدي — دروع دوارة وصواريخ موجهة!"
                BossArchetype.ASTRAL_SERAPH -> "ملاك النجوم — أشعة سماوية متقاطعة!"
                BossArchetype.ABYSSAL_GOD -> "إله الهاوية — دوامات فراغ وليزرات مميتة!"
            }
            showBanner("زعيم عملاق: ${archetype.nameAr}!", subText, archetype.color, 1.3f)
            if (!isDemoMode) {
                bossIntroTimer = 1.3f
                bossIntroName = archetype.nameAr
                bossIntroTitle = subText
                val eraNum = currentEra
                val roman = when (eraNum) {
                    1 -> "I"; 2 -> "II"; 3 -> "III"; 4 -> "IV"; else -> "V"
                }
                bossIntroEraText = "ERA $roman • BOSS ${bossesSlainThisRun + 1}"
                bossIntroColor = archetype.color
                audio.playBossEntrance()
            }
        }
        if (!isDemoMode) {
            audio.notifyBossPhaseStart()
        }
    }

    private fun resolveBossPhase() {
        if (!isBossPhaseActive) return
        magnetizeAllPickups()
        isBossPhaseActive = false
        bossVictoryRestTimer = 2.5f
        waveTimer = 0f
        val prevEra = currentEra
        bossesSlainThisRun++
        bossKillMilestoneIndex++
        nextBossKillMilestone = if (isBossRushRun) {
            kills + 20
        } else {
            max(kills + 80, computeBossKillMilestone(bossKillMilestoneIndex))
        }
        if (!isDemoMode) {
            upgrades.recordBossDefeated(bossesSlainThisRun)
            if (!tookDamageDuringBossPhase) {
                upgrades.tryUnlockAchievement(Achievement.FLAWLESS_BOSS)?.let { showAchievementToast(it) }
            }
            if (isBossRushRun && bossesSlainThisRun >= 3) {
                upgrades.tryUnlockAchievement(Achievement.BOSS_RUSH_3)?.let { showAchievementToast(it) }
            }
            audio.notifyBossPhaseEnd()
            audio.notifyMenuOrRestState(true)
            if (!isBossRushRun && currentChapter != GameChapter.ENDLESS && bossesSlainThisRun >= 3) {
                val clearBonus = upgrades.recordChapterCleared(currentChapter, currentDifficulty)
                onChapterCleared?.invoke(currentChapter, clearBonus)
                return
            }
        }
        val newEra = currentEra
        if (newEra > prevEra) {
            val eraBanner = when (newEra) {
                2 -> "ERA II — الدقة التكتيكية"
                3 -> "ERA III — التقنية والتكاثر"
                4 -> "ERA IV — الطيف والوهم"
                else -> "ERA V — الهاوية المطلقة"
            }
            showBanner(eraBanner, "تم تقاعد أعداء الحقبة السابقة نهائياً!", 0xFFF59E0B.toInt(), 2.0f)
        } else {
            pushTicker("تم القضاء على الزعيم • التالي: $nextBossKillMilestone قتلة", 0xFF10B981.toInt())
        }
    }

    private fun advanceToNextWave() {
        waveTimer = 0f
        val prevBiome = biomeIndex
        wave++
        bossSpawnedThisWave = false
        treasureSpawnedThisWave = false
        if (bossChestSystem.autoCollectOnWaveTransition() > 0 && !isDemoMode) {
            bossChests.clear()
            runGold += 100 + wave * 20
            onBossChestRewardOpened?.invoke(bossChestSystem.rollFiveRewardOptions(this))
        }
        magnetizeAllPickups()

        if (isDailyChallengeRun && wave >= 10 && !dailyRewardClaimedThisRun) {
            dailyRewardClaimedThisRun = true
            val bonus = upgrades.completeDailyChallenge()
            if (bonus > 0) {
                runGold += bonus
                audio.playChest()
                pushTicker("تحدي اليوم مكتمل! +$bonus ", 0xFFFACC15.toInt())
            }
        }

        val unlocked = if (isDemoMode) emptyList() else upgrades.checkWaveUnlock(wave)
        if (unlocked.isNotEmpty()) {
            audio.playUnlock()
            pushTicker("سلاح سري: ${unlocked.joinToString(" • ") { it.nameAr }}", 0xFFFACC15.toInt())
        }

        if (isBossRushRun) {
            enterBossPhase()
        } else if (unlocked.isEmpty()) {
            if (biomeIndex != prevBiome) {
                val bName = if (biomeIndex == 1) "أعماق السديم" else "أعماق الفراغ الكوني"
                pushTicker("بيئة جديدة: $bName", 0xFFA855F7.toInt())
            } else {
                pushTicker("الموجة $wave — تشتد المعركة!", 0xFF06B6D4.toInt())
            }
        }
    }

    private fun countActiveHostileNonBoss(): Int {
        var c = 0
        for (i in 0 until enemies.size) {
            val e = enemies[i]
            if (!e.isDead && !e.isBoss && !e.isHijacked) c++
        }
        return c
    }

    private fun releaseAllHijackedAllies() {
        for (i in 0 until enemies.size) {
            val e = enemies[i]
            if (e.isHijacked) {
                e.isHijacked = false
                e.hijackDurationTimer = 0f
                supportManager.releaseHijackSlot(e.id)
            }
        }
    }

    private fun updateWaveDirector(dt: Float) {
        var hasAliveBoss = false
        for (i in 0 until enemies.size) {
            val e = enemies[i]
            if (!e.isDead && e.isBoss && !e.isHijacked) { hasAliveBoss = true; break }
        }
        if (!hasAliveBoss) {
            for (i in 0 until pendingEnemyKills.size) {
                if (pendingEnemyKills[i].isBoss) { hasAliveBoss = true; break }
            }
        }

        if (hasAliveBoss && !isBossPhaseActive) {
            isBossPhaseActive = true
            bossSpawnedThisWave = true
            if (!isDemoMode) audio.notifyBossPhaseStart()
        } else if (isBossPhaseActive && !hasAliveBoss) {
            releaseAllHijackedAllies()
            resolveBossPhase()
        }

        // 1. Dedicated BOSS_PHASE: freeze wave timer & kill-milestone, block extra bosses, cap minions at 5
        if (isBossPhaseActive) {
            val activeMinions = countActiveHostileNonBoss()
            if (activeMinions < 5) {
                spawnTimer -= dt
                if (spawnTimer <= 0f) {
                    spawnTimer = 3.4f
                    spawnEnemy(pickEnemyTypeForWave(), allowElite = false)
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
            pushTicker("درون الكنز! دمّره قبل هروبه", 0xFFFACC15.toInt())
        }

        val rawInterval = when {
            elapsedRunTime < 10f -> 1.45f
            else -> max(0.20f, 1.15f - wave * 0.055f - combatMinutes * 0.08f)
        }
        val spawnInterval = max(0.14f, rawInterval / currentDifficulty.spawnRateMult)
        val cap = currentDifficulty.enemyCap

        spawnTimer -= dt
        val activeNonBossCount = countActiveHostileNonBoss()
        if (spawnTimer <= 0f && activeNonBossCount < cap) {
            spawnTimer = spawnInterval
            val packCount = if (elapsedRunTime < 10f) 1 else 1 + (wave / 4).coerceAtMost(3)
            for (i in 0 until packCount) {
                if (countActiveHostileNonBoss() >= cap) break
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
                    pushTicker("مغناطيس عملاق! جذب كل الجواهر", 0xFF06B6D4.toInt())
                } else if (prop.type == PropType.EMP_BOMB) {
                    addRipple(prop.x, prop.y, 480f)
                    addParticle(Particle(prop.x, prop.y, 0f, 0f, 380f, 0xFF38BDF8.toInt(), 0.45f, 0.45f, isRing = true))
                    for (e in enemies) {
                        e.stunTimer = 4.0f
                        e.slowTimer = 4.0f
                    }
                    audio.playNova()
                    pushTicker("قنبلة كهرومغناطيسية! تجميد الأعداء 4ث", 0xFF38BDF8.toInt())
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

    fun pickEnemyTypeForWave(): EnemyType {
        val roster = eraRosters[(currentEra - 1).coerceIn(0, 4)]
        return roster[Random.nextInt(roster.size)]
    }

    fun spawnEnemy(
        type: EnemyType,
        allowElite: Boolean = true,
        forcedArchetype: BossArchetype? = null
    ) {
        if ((type == EnemyType.MINI_BOSS || type == EnemyType.MEGA_BOSS) && enemies.any { !it.isDead && it.isBoss }) {
            return
        }
        val isBossSpawn = type == EnemyType.MINI_BOSS || type == EnemyType.MEGA_BOSS
        if (!isBossSpawn && enemies.count { !it.isDead && !it.isBoss } >= currentDifficulty.enemyCap) {
            return
        }
        val angle = Random.nextFloat() * (2f * PI.toFloat())
        val dist = max(viewWidth, viewHeight) * 0.62f + 80f
        val ex = playerX + cos(angle) * dist
        val ey = playerY + sin(angle) * dist

        // Sub-linear dynamic scaling + Minute-by-Minute Escalation (+12% per combat minute) + Difficulty Tier
        val timeFactor = Math.pow((elapsedRunTime / 60f).toDouble(), 0.75).toFloat()
        val playerFactor = (level - 1) * 0.08f + activeWeapons.values.sum() * 0.03f
        val rushMult = if (isBossRushRun) (1.35f + bossesSlainThisRun * 0.25f) else 1f
        val minuteMult = 1f + combatMinutes * 0.12f
        val hpScale = (1f + timeFactor * 0.45f + playerFactor * 0.35f) * currentDifficulty.enemyHpMult * rushMult * minuteMult
        val curseSpeedMult = if (cursedGreedActive) 1.30f else 1f
        val speedScale = (1f + min(0.45f, timeFactor * 0.12f + (level - 1) * 0.01f)) * currentDifficulty.enemySpeedMult * curseSpeedMult

        val isNormalMob = allowElite && !isBossSpawn && type != EnemyType.TREASURE_DRONE
        val eliteChance = 0.04f + currentDifficulty.eliteChanceBonus + min(0.14f, elapsedRunTime / 600f + level * 0.004f)
        val makeElite = isNormalMob && (elapsedRunTime >= 25f || kills >= 25) && Random.nextFloat() < eliteChance

        val bossExtra = if (forcedArchetype != null) 1.35f else 1f
        val hp = type.baseHp * hpScale * bossExtra * (if (makeElite) 2.6f else 1f)
        val spawnRadius = when {
            forcedArchetype == BossArchetype.ABYSSAL_GOD || forcedArchetype == BossArchetype.OVERLORD -> 104f
            forcedArchetype == BossArchetype.IRON_BEHEMOTH || forcedArchetype == BossArchetype.MAGMA_COLOSSUS -> 98f
            forcedArchetype != null -> 92f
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
        if (isNormalMob && (combatMinutes >= 3 || currentDifficulty == DifficultyTier.UNMATCHED)) {
            val mutChance = max(currentDifficulty.mutationChance, min(0.50f, 0.14f + (combatMinutes - 3).coerceAtLeast(0) * 0.06f))
            if (Random.nextFloat() < mutChance) {
                e.mutationAura = 1 + Random.nextInt(3)
            }
        }
        if (!isDemoMode && isNormalMob && introducedEnemyTypes.add(type)) {
            pushTicker("عدو جديد: ${type.nameAr} — ${type.tipAr}", type.color)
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
            if (playerClass == HeroClass.VOID_ARCANIST && isClassAwakened) {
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
        val isNovaSplash = playerClass == HeroClass.VOID_ARCANIST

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
            (if (isPlayerOvercharged) 1.30f else 1f) *
            (if (isClassAwakened) 1.25f else 1f)
        val effDmg = damage * dmgBoost
        updateCinematicWeapons(dt, effDmg)

        // A. Orbiting Shields / Blades (Vanguard: AEGIS_ORBITALS, Striker: RAZOR_WHIP)
        val isBastion = evolvedWeapons.contains(WeaponEvolution.AEGIS_BASTION)
        val aegisLvl = activeWeapons[MysteryWeapon.AEGIS_ORBITALS] ?: 0
        val whipLvl = activeWeapons[MysteryWeapon.RAZOR_WHIP] ?: 0
        val orbitalLvl = max(aegisLvl, whipLvl)
        if (orbitalLvl > 0 || isBastion) {
            val rotSpeed = if (isBastion) 5.2f else (2.8f + orbitalLvl * 0.35f)
            bladeAngle += rotSpeed * dt
            val count = if (isBastion) 8 else (2 + orbitalLvl)
            val orbitR = (if (isBastion) 132f else 112f) * aoeScaleMult
            val hitDmg = if (isBastion) effDmg * 2.6f else effDmg * (0.85f + orbitalLvl * 0.25f)
            for (i in 0 until count) {
                val a = bladeAngle + (2f * PI.toFloat() / count) * i
                val bx = playerX + cos(a) * orbitR
                val by = playerY + sin(a) * orbitR
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - bx, e.y - by) < e.radius + (if (isBastion) 22f else 18f) && e.hitFlash <= 0f) {
                        damageEnemy(e, hitDmg, isBastion, cos(a) * 210f, sin(a) * 210f, "المداريات")
                    }
                }
            }
            if (aegisLvl > 0 || isBastion) {
                val refRadius = if (isBastion) 105f else 72f + aegisLvl * 6f
                for (i in enemyBullets.indices.reversed()) {
                    val b = enemyBullets[i]
                    if (hypot(b.x - playerX, b.y - playerY) <= refRadius) {
                        enemyBullets.removeAt(i)
                    }
                }
            }
        }

        // B. Chain Lightning / Tesla Coil (Arcanist: CHAIN_LIGHTNING, Artificer: TESLA_COIL)
        val lightLvl = max(activeWeapons[MysteryWeapon.CHAIN_LIGHTNING] ?: 0, activeWeapons[MysteryWeapon.TESLA_COIL] ?: 0)
        if (lightLvl > 0) {
            lightningTimer -= dt
            if (lightningTimer <= 0f && enemies.isNotEmpty()) {
                val first = findBestTarget(560f * aoeScaleMult)
                if (first != null) {
                    lightningTimer = max(0.75f, 2.2f - lightLvl * 0.24f)
                    val arc = LightningArc(color = 0xFF38BDF8.toInt())
                    arc.xs[0] = playerX
                    arc.ys[0] = playerY
                    var ptCount = 1
                    var hitCount = 0
                    var curr: Enemy? = first
                    val jumps = min(2 + lightLvl, 15)
                    val maxJump = 270f * aoeScaleMult
                    val arcDmg = effDmg * (1.2f + lightLvl * 0.28f)
                    for (k in 0 until jumps) {
                        val target = curr ?: break
                        arc.xs[ptCount] = target.x
                        arc.ys[ptCount] = target.y
                        ptCount++
                        lightningHitIds[hitCount++] = target.id
                        target.stunTimer = max(target.stunTimer, 0.25f)
                        damageEnemy(target, arcDmg, false, 0f, 0f, "الصاعقة")
                        var next: Enemy? = null
                        var bestD = maxJump
                        for (ei in enemies.indices) {
                            val cand = enemies[ei]
                            if (cand.isDead || cand.isHijacked) continue
                            var alreadyHit = false
                            for (hi in 0 until hitCount) {
                                if (lightningHitIds[hi] == cand.id) {
                                    alreadyHit = true
                                    break
                                }
                            }
                            if (alreadyHit) continue
                            val d = hypot(cand.x - target.x, cand.y - target.y)
                            if (d < bestD) {
                                bestD = d
                                next = cand
                            }
                        }
                        curr = next
                    }
                    arc.pointCount = ptCount
                    lightningArcs.add(arc)
                    audio.playRailgun()
                }
            }
        }

        // C. AoE Cleave / Hammer / Nova Staff / Frost Spire
        val broadLvl = activeWeapons[MysteryWeapon.PLASMA_BROADSWORD] ?: 0
        val hammerLvl = activeWeapons[MysteryWeapon.SEISMIC_HAMMER] ?: 0
        val staffLvl = activeWeapons[MysteryWeapon.NOVA_STAFF] ?: 0
        val frostLvl = activeWeapons[MysteryWeapon.FROST_SPIRE] ?: 0
        val novaLvl = maxOf(broadLvl, hammerLvl, staffLvl, frostLvl)
        if (novaLvl > 0) {
            novaTimer -= dt
            if (novaTimer <= 0f) {
                novaTimer = max(1.1f, 2.8f - novaLvl * 0.28f)
                val novaR = (195f + novaLvl * 26f) * aoeScaleMult
                val col = when {
                    frostLvl > 0 -> 0xFF38BDF8.toInt()
                    staffLvl > 0 -> 0xFFC084FC.toInt()
                    else -> 0xFF06B6D4.toInt()
                }
                addParticle(Particle(playerX, playerY, 0f, 0f, novaR, col, 0.32f, 0.32f, isRing = true))
                addRipple(playerX, playerY, novaR * 1.25f)
                for (e in enemies) {
                    if (e.isDead) continue
                    val dx = e.x - playerX
                    val dy = e.y - playerY
                    val d = hypot(dx, dy)
                    if (d <= novaR + e.radius && d > 0.1f) {
                        if (frostLvl > 0 || hammerLvl > 0) e.slowTimer = max(e.slowTimer, 2.2f)
                        damageEnemy(e, effDmg * (1.35f + novaLvl * 0.32f), false, (dx / d) * 300f, (dy / d) * 300f, "الموجة")
                    }
                }
                audio.playNova()
            }
        }

        // D. Piercing Beam (Vanguard: ION_LANCE, Striker: RAIL_SNIPER, Artificer: LASER_DRONE)
        val isVoidLaser = evolvedWeapons.contains(WeaponEvolution.PHANTOM_RAIL)
        val railLvl = maxOf(
            activeWeapons[MysteryWeapon.ION_LANCE] ?: 0,
            activeWeapons[MysteryWeapon.RAIL_SNIPER] ?: 0,
            activeWeapons[MysteryWeapon.LASER_DRONE] ?: 0
        )
        if (railLvl > 0 || isVoidLaser) {
            railgunTimer -= dt
            if (railgunTimer <= 0f && enemies.isNotEmpty()) {
                val target = findBestTarget(900f)
                if (target != null) {
                    railgunTimer = if (isVoidLaser) 0.85f else max(1.0f, 2.5f - railLvl * 0.28f)
                    val a = atan2(target.y - playerY, target.x - playerX)
                    val dirX = cos(a)
                    val dirY = sin(a)
                    val len = if (isVoidLaser) 1050f else 900f
                    val halfWidth = if (isVoidLaser) 42f else 20f
                    val beamDmg = if (isVoidLaser) effDmg * 4.5f else effDmg * (2.2f + railLvl * 0.5f)
                    railBeams.add(RailBeam(playerX, playerY, playerX + dirX * len, playerY + dirY * len, isVoidLaser = isVoidLaser))
                    for (e in enemies) {
                        if (e.isDead) continue
                        val proj = (e.x - playerX) * dirX + (e.y - playerY) * dirY
                        if (proj in 0f..len) {
                            val perp = kotlin.math.abs((e.x - playerX) * dirY - (e.y - playerY) * dirX)
                            if (perp <= e.radius + halfWidth) {
                                damageEnemy(e, beamDmg, true, dirX * 160f, dirY * 160f, "الشعاع المخترق")
                            }
                        }
                    }
                    audio.playRailgun()
                }
            }
        }

        // E. Homing / Fan Projectiles
        val homLvl = maxOf(
            activeWeapons[MysteryWeapon.ARCANE_MISSILES] ?: 0,
            activeWeapons[MysteryWeapon.MICRO_MISSILES] ?: 0,
            activeWeapons[MysteryWeapon.SHADOW_KUNAI] ?: 0
        )
        val fanLvl = maxOf(
            activeWeapons[MysteryWeapon.KINETIC_SHOTGUN] ?: 0,
            activeWeapons[MysteryWeapon.SHURIKEN_FAN] ?: 0,
            activeWeapons[MysteryWeapon.TWIN_DAGGERS] ?: 0,
            activeWeapons[MysteryWeapon.AUTO_TURRET] ?: 0
        )
        if (homLvl > 0 || fanLvl > 0) {
            missileTimer -= dt
            if (missileTimer <= 0f && enemies.isNotEmpty()) {
                val lvl = max(homLvl, fanLvl)
                missileTimer = max(0.65f, 1.85f - lvl * 0.20f)
                val target = findBestTarget(800f)
                val baseA = if (target != null) atan2(target.y - playerY, target.x - playerX) else playerAngle
                val count = 2 + lvl
                val isHoming = homLvl >= fanLvl
                val ric = if ((activeWeapons[MysteryWeapon.SHADOW_KUNAI] ?: 0) > 0) 2 else 0
                for (i in 0 until count) {
                    val a = baseA + (i - count * 0.5f) * 0.18f
                    projectiles.add(
                        Projectile(
                            x = playerX,
                            y = playerY,
                            vx = cos(a) * 520f,
                            vy = sin(a) * 520f,
                            damage = effDmg * (1.15f + lvl * 0.25f),
                            radius = 9f,
                            pierceLeft = if (fanLvl > 0) 1 else 0,
                            ricochetLeft = ric,
                            isCrit = Random.nextFloat() < critChance,
                            isHoming = isHoming,
                            life = 2.6f,
                            color = playerClass.accentColor,
                            weaponTag = "أسلحة الفئة"
                        )
                    )
                }
                audio.playShoot()
            }
        }

        // F. Singularity Orb / Supernova
        val isSupernova = evolvedWeapons.contains(WeaponEvolution.VOID_SUPERNOVA)
        val singLvl = activeWeapons[MysteryWeapon.SINGULARITY_ORB] ?: 0
        if (singLvl > 0 || isSupernova) {
            singularityTimer -= dt
            if (singularityTimer <= 0f && enemies.isNotEmpty()) {
                val target = findBestTarget(540f)
                if (target != null) {
                    singularityTimer = if (isSupernova) 2.6f else max(2.1f, 4.2f - singLvl * 0.35f)
                    singularities.add(SingularityZone(target.x, target.y, (if (isSupernova) 245f else 175f) * aoeScaleMult, 3.0f, 3.0f, isSupernova))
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
                        e.x += (dx / d) * 145f * dt
                        e.y += (dy / d) * 145f * dt
                        if (s.tickTimer <= 0f) {
                            damageEnemy(e, effDmg * (0.65f + singLvl * 0.2f), false, 0f, 0f, "الثقب الأسود")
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
                                damageEnemy(e, effDmg * 3.8f, true, 0f, 0f, "المستعر الأعظم")
                            }
                        }
                        audio.playNova()
                    }
                    singularities.removeAt(i)
                }
            }
        }

        // G. Cluster Grenades / Armageddon
        val isArmageddon = evolvedWeapons.contains(WeaponEvolution.MECH_ARMAGEDDON)
        val meteorLvl = activeWeapons[MysteryWeapon.CLUSTER_GRENADES] ?: 0
        if (meteorLvl > 0 || isArmageddon) {
            meteorTimer -= dt
            if (meteorTimer <= 0f && enemies.isNotEmpty()) {
                meteorTimer = if (isArmageddon) 0.50f else max(0.85f, 2.1f - meteorLvl * 0.25f)
                val target = enemies[Random.nextInt(enemies.size)]
                meteors.add(MeteorStrike(target.x, target.y, 0.50f, 0.50f, (if (isArmageddon) 155f else 115f) * aoeScaleMult, effDmg * (2.3f + meteorLvl * 0.4f), isArmageddon))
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
                            damageEnemy(e, m.damage, true, 0f, 0f, "القنابل العنقودية")
                        }
                    }
                    audio.playNova()
                    meteors.removeAt(i)
                }
            }
        }

        // CHRONO_WEAVER & CRIMSON_REAPER Exclusive Weapons
        val chronoBladeLvl = activeWeapons[MysteryWeapon.CHRONO_BLADE] ?: 0
        val bloodScytheLvl = activeWeapons[MysteryWeapon.BLOOD_SCYTHE] ?: 0
        val stasisLvl = activeWeapons[MysteryWeapon.STASIS_ORB] ?: 0
        val echoLvl = activeWeapons[MysteryWeapon.ECHO_PULSE] ?: 0
        val pendulumLvl = activeWeapons[MysteryWeapon.RIFT_PENDULUM] ?: 0
        val temporalLvl = activeWeapons[MysteryWeapon.TEMPORAL_LANCE] ?: 0
        val chainsLvl = activeWeapons[MysteryWeapon.CRIMSON_CHAINS] ?: 0
        val soulSawLvl = activeWeapons[MysteryWeapon.SOUL_SAW] ?: 0
        val dartsLvl = activeWeapons[MysteryWeapon.SANGUINE_DARTS] ?: 0
        val hemoNovaLvl = activeWeapons[MysteryWeapon.HEMORRHAGE_NOVA] ?: 0

        if (chronoBladeLvl > 0 || bloodScytheLvl > 0 || soulSawLvl > 0) {
            val activeLvl = maxOf(chronoBladeLvl, bloodScytheLvl, soulSawLvl)
            val count = 2 + activeLvl
            val orbitR = 112f * aoeScaleMult
            val col = if (bloodScytheLvl > 0 || soulSawLvl > 0) 0xFFC084FC.toInt() else 0xFF818CF8.toInt()
            for (i in 0 until count) {
                val a = bladeAngle + (2f * PI.toFloat() / count) * i
                val bx = playerX + cos(a) * orbitR
                val by = playerY + sin(a) * orbitR
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - bx, e.y - by) <= e.radius + 26f) {
                        if (auraTickTimer <= 0f) {
                            damageEnemy(e, effDmg * (0.95f + activeLvl * 0.25f), false, 0f, 0f, if (bloodScytheLvl > 0) "منجل الدم" else "نصل الزمن")
                            if (chronoBladeLvl > 0) e.slowTimer = max(e.slowTimer, 1.5f)
                            if (bloodScytheLvl > 0) healPlayer(1.5f)
                        }
                    }
                }
                if (auraTickTimer <= 0f) addParticle(Particle(bx, by, 0f, 0f, 18f, col, 0.12f, 0.12f, isRing = true))
            }
        }

        if ((stasisLvl > 0 || hemoNovaLvl > 0) && auraTickTimer <= 0f) {
            val r = (165f + maxOf(stasisLvl, hemoNovaLvl) * 20f) * aoeScaleMult
            val col = if (hemoNovaLvl > 0) 0xFFA855F7.toInt() else 0xFF60A5FA.toInt()
            addParticle(Particle(playerX, playerY, 0f, 0f, r, col, 0.25f, 0.25f, isRing = true))
            for (e in enemies) {
                if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= r + e.radius) {
                    if (stasisLvl > 0) e.slowTimer = max(e.slowTimer, 1.8f)
                    damageEnemy(e, effDmg * (0.65f + maxOf(stasisLvl, hemoNovaLvl) * 0.2f), false, 0f, 0f, if (hemoNovaLvl > 0) "نوفا النزيف" else "كرة الركود")
                }
            }
        }

        val burstLvl = maxOf(echoLvl, pendulumLvl, temporalLvl, chainsLvl, dartsLvl)
        if (burstLvl > 0 && fireCooldown <= 0.05f && enemies.isNotEmpty()) {
            val target = findBestTarget(650f)
            if (target != null) {
                val baseA = atan2(target.y - playerY, target.x - playerX)
                val shots = 1 + (burstLvl / 2)
                val pCol = if (chainsLvl > 0 || dartsLvl > 0) 0xFF38BDF8.toInt() else 0xFF818CF8.toInt()
                for (s in 0 until shots) {
                    val a = baseA + (s - shots / 2f) * 0.18f
                    projectiles.add(
                        Projectile(
                            x = playerX, y = playerY,
                            vx = cos(a) * projSpeed * 1.15f, vy = sin(a) * projSpeed * 1.15f,
                            damage = effDmg * (1.1f + burstLvl * 0.2f),
                            radius = 8f, pierceLeft = if (temporalLvl > 0) 3 else 1, ricochetLeft = if (pendulumLvl > 0) 2 else 0,
                            isCrit = Random.nextFloat() < critChance, color = pCol,
                            weaponTag = if (chainsLvl > 0 || dartsLvl > 0) "سهام الدم" else "الرمح الزمني"
                        )
                    )
                }
            }
        }
    }

    private fun updateShadowClones(dt: Float) {
        if (shadowClones.isEmpty()) return
        for (i in shadowClones.indices) {
            val sc = shadowClones[i]
            val targetAngle = droneAngle + i * PI.toFloat() + sc.orbitOffset
            val desiredX = playerX + cos(targetAngle) * 115f
            val desiredY = playerY + sin(targetAngle) * 115f
            sc.x += (desiredX - sc.x) * min(1f, 8f * dt)
            sc.y += (desiredY - sc.y) * min(1f, 8f * dt)
            sc.fireCooldown -= dt
            if (sc.fireCooldown <= 0f && enemies.isNotEmpty()) {
                val target = findBestTarget(750f)
                if (target != null) {
                    sc.fireCooldown = max(0.22f, (1f / fireRate) * 1.15f)
                    val a = atan2(target.y - sc.y, target.x - sc.x)
                    sc.angle = a
                    projectiles.add(
                        Projectile(
                            x = sc.x + cos(a) * 18f,
                            y = sc.y + sin(a) * 18f,
                            vx = cos(a) * projSpeed,
                            vy = sin(a) * projSpeed,
                            damage = damage * (0.65f + cloneDamageLevel * 0.25f),
                            radius = 7f,
                            pierceLeft = pierce,
                            ricochetLeft = ricochet,
                            isCrit = Random.nextFloat() < critChance,
                            color = playerClass.accentColor,
                            weaponTag = "نسخة الظل"
                        )
                    )
                }
            }
        }
    }

    fun triggerUltimate(): Boolean {
        if (ultimateLevel <= 0 || ultimateCooldown > 0f) return false
        ultimateCooldown = max(6f, ultimateMaxCooldown - (ultimateLevel - 1) * 1.5f)
        ultimateActiveTimer = 2.5f
        hitStopTimer = 0.030f
        shakeIntensity = 14f
        audio.hapticBoss()
        val ultDmg = damage * (5.5f + ultimateLevel * 1.8f)

        // Dynamic Mid-Run Core Shift adaptation
        val shift = fusionSystem.activeCoreShift
        if (shift != null) {
            when (shift) {
                CoreShiftAffinity.STORM -> {
                    val r = 480f * aoeScaleMult
                    addParticle(Particle(playerX, playerY, 0f, 0f, r, shift.color, 0.4f, 0.4f, isRing = true))
                    for (e in enemies) {
                        if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= r) {
                            e.stunTimer = max(e.stunTimer, 1.4f)
                            lightningArcs.add(LightningArc.twoPoint(playerX, playerY, e.x, e.y, color = shift.color))
                            damageEnemy(e, ultDmg * 1.15f, true, 0f, 0f, shift.nameAr)
                        }
                    }
                    return true
                }
                CoreShiftAffinity.VOID -> {
                    val r = 490f * aoeScaleMult
                    singularities.add(SingularityZone(playerX, playerY, r, 3.0f, 3.0f, true))
                    for (e in enemies) {
                        if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= r) {
                            e.armorMeltTimer = 4.0f
                            e.armorMeltDps = damage * 0.65f
                            damageEnemy(e, ultDmg, true, 0f, 0f, shift.nameAr)
                        }
                    }
                    return true
                }
                CoreShiftAffinity.BALLISTIC -> {
                    for (k in 0 until 10) {
                        val a = (2f * PI.toFloat() / 10f) * k
                        val d = 130f + k * 24f
                        meteors.add(MeteorStrike(playerX + cos(a) * d, playerY + sin(a) * d, 0.30f, 0.30f, 165f, ultDmg * 0.90f, true))
                    }
                    return true
                }
                CoreShiftAffinity.PHANTOM -> {
                    invulnTimer = max(invulnTimer, 2.2f)
                    for (bi in enemyBullets.indices.reversed()) {
                        val b = enemyBullets[bi]
                        if (hypot(b.x - playerX, b.y - playerY) <= 420f) {
                            enemyBullets.removeAt(bi)
                        }
                    }
                    addParticle(Particle(playerX, playerY, 0f, 0f, 420f, shift.color, 0.40f, 0.40f, isRing = true))
                    for (e in enemies) {
                        if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= 440f) {
                            damageEnemy(e, ultDmg * 1.25f, true, 0f, 0f, shift.nameAr)
                        }
                    }
                    return true
                }
            }
        }

        when (playerClass) {
            HeroClass.CYBER_VANGUARD -> {
                invulnTimer = max(invulnTimer, 2.5f)
                val r = 450f * aoeScaleMult
                addParticle(Particle(playerX, playerY, 0f, 0f, r, 0xFF06B6D4.toInt(), 0.45f, 0.45f, isRing = true))
                addRipple(playerX, playerY, r * 1.2f)
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= r) {
                        e.stunTimer = max(e.stunTimer, 1.5f)
                        damageEnemy(e, ultDmg, true, 0f, 0f, "قلعة الحارس")
                    }
                }
            }
            HeroClass.VOID_ARCANIST -> {
                val r = 480f * aoeScaleMult
                singularities.add(SingularityZone(playerX, playerY, r, 3.2f, 3.2f, true))
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= r) {
                        damageEnemy(e, ultDmg, true, 0f, 0f, "سوبرنوفا الفراغ")
                    }
                }
            }
            HeroClass.PHANTOM_STRIKER -> {
                invulnTimer = max(invulnTimer, 1.6f)
                val r = 460f
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= r) {
                        lightningArcs.add(LightningArc.twoPoint(playerX, playerY, e.x, e.y, color = 0xFF38BDF8.toInt()))
                        damageEnemy(e, ultDmg * 1.25f, true, 0f, 0f, "وميض الزمن")
                    }
                }
            }
            HeroClass.MECH_ARTIFICER -> {
                for (k in 0 until 8) {
                    val a = (2f * PI.toFloat() / 8f) * k
                    val d = 140f + Random.nextFloat() * 220f
                    meteors.add(MeteorStrike(playerX + cos(a) * d, playerY + sin(a) * d, 0.35f, 0.35f, 165f, ultDmg * 0.85f, true))
                }
            }
            HeroClass.CHRONO_WEAVER -> {
                chronoFreezeTimer = 4.0f
                ultimateActiveTimer = 4.0f
                val r = 520f * aoeScaleMult
                addParticle(Particle(playerX, playerY, 0f, 0f, r, 0xFF818CF8.toInt(), 0.5f, 0.5f, isRing = true))
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= r) {
                        e.slowTimer = max(e.slowTimer, 4.0f)
                        damageEnemy(e, ultDmg * 0.9f, true, 0f, 0f, "تجميد الزمن")
                    }
                }
            }
            HeroClass.CRIMSON_REAPER -> {
                bloodMoonTimer = 3.0f
                val r = 460f * aoeScaleMult
                addParticle(Particle(playerX, playerY, 0f, 0f, r, 0xFFC084FC.toInt(), 0.45f, 0.45f, isRing = true))
                var hitCount = 0
                for (e in enemies) {
                    if (!e.isDead && hypot(e.x - playerX, e.y - playerY) <= r) {
                        hitCount++
                        damageEnemy(e, ultDmg * 1.15f, true, 0f, 0f, "قمر الدم")
                    }
                }
                if (hitCount > 0) healPlayer(min(maxHp * 0.45f, hitCount * 4f))
            }
        }
        audio.playNova()
        return true
    }

    fun buildApexRelicOptions(): List<ApexRelicOption> {
        // Pillar 1: Class Ascension (Ult Unlock -> Tier II / Tier III / Capstone)
        val ultName = when (playerClass) {
            HeroClass.CYBER_VANGUARD -> "مهارة القلعة المنيعة"
            HeroClass.VOID_ARCANIST -> "مهارة الثقب الأسود الأعظم"
            HeroClass.PHANTOM_STRIKER -> "مهارة وميض الزمن"
            HeroClass.MECH_ARTIFICER -> "مهارة القصف المداري"
            HeroClass.CHRONO_WEAVER -> "مهارة تجميد الزمن"
            HeroClass.CRIMSON_REAPER -> "مهارة قمر الأثير"
        }
        val tierTag = when (ultimateLevel) {
            0 -> "ULTIMATE"
            1 -> "TIER II"
            2 -> "TIER III"
            else -> "CAPSTONE"
        }
        val ultDesc = when (ultimateLevel) {
            0 -> "فتح المهارة القصوى الخاصة بفئتك"
            1 -> "ترقية للفئة الثانية: +35% ضرر وتقليص التبريد"
            2 -> "ترقية للفئة الثالثة: مدى مضاعف وتأثير أقوى"
            else -> "ذروة الفئة: تعزيز القوة القصوى (+25% ضرر كلي)"
        }
        val pillar1 = ApexRelicOption(ApexRelicType.CLASS_ULTIMATE, ultName, ultDesc, "", 0xFFA855F7.toInt(), badgeTag = tierTag)

        // Pillar 2: Instant Lv 5 Evolution (if Lv 4-5 weapon eligible) OR Class-Exclusive Core Augmentation / Clone
        var eligibleEvo: WeaponEvolution? = null
        for (evo in WeaponEvolution.entries) {
            if (evo.baseWeapon.ownerClass == playerClass && !evolvedWeapons.contains(evo)) {
                val lvl = activeWeapons[evo.baseWeapon] ?: 0
                if (lvl >= 4) {
                    eligibleEvo = evo
                    break
                }
            }
        }
        val pillar2 = if (eligibleEvo != null) {
            ApexRelicOption(
                ApexRelicType.INSTANT_EVOLUTION,
                eligibleEvo.nameAr,
                eligibleEvo.descAr,
                "",
                0xFFFACC15.toInt(),
                badgeTag = "EVOLVE",
                evolution = eligibleEvo
            )
        } else if (shadowClones.size < 2) {
            ApexRelicOption(
                ApexRelicType.SUMMON_CLONE,
                "نسخة مساعدة (AI)",
                "استدعاء نسخة AI تقاتل معك بأسلحة فئتك (${shadowClones.size + 1}/2)",
                "",
                0xFF38BDF8.toInt(),
                badgeTag = "ALLY"
            )
        } else {
            ApexRelicOption(
                ApexRelicType.CORE_AUGMENTATION,
                "تعزيز النواة التكتيكي",
                "+35% سرعة إطلاق و+25% ضرر للنسخ المساعدة",
                "",
                0xFF06B6D4.toInt(),
                badgeTag = "CORE MOD"
            )
        }

        // Pillar 3: Curated High-Synergy Cursed Relic
        val deals = CursedDealType.entries
        val deal = deals[Random.nextInt(deals.size)]
        val pillar3 = ApexRelicOption(
            ApexRelicType.CURSED_DEAL,
            " ${deal.titleAr}",
            deal.descAr,
            "",
            0xFFFF2A4B.toInt(),
            cursedDeal = deal,
            badgeTag = "CURSED"
        )
        return listOf(pillar1, pillar2, pillar3)
    }

    fun applyApexRelic(opt: ApexRelicOption) {
        when (opt.type) {
            ApexRelicType.INSTANT_EVOLUTION -> {
                val evo = opt.evolution
                if (evo != null) {
                    evolvedWeapons.add(evo)
                    activeWeapons[evo.baseWeapon] = 5
                    upgrades.markEvolutionDiscovered(evo)
                    pushTicker("تطور فوري: ${evo.nameAr}!", 0xFFFACC15.toInt())
                }
            }
            ApexRelicType.CORE_AUGMENTATION -> {
                fireRate *= 1.35f
                cloneDamageLevel++
                pushTicker("تعزيز النواة التكتيكي (+35% سرعة إطلاق)", 0xFF06B6D4.toInt())
            }
            ApexRelicType.SUMMON_CLONE -> {
                if (supportManager.upgradePhantomTier()) {
                    pushTicker("ترقية الطيف الذكي: المستوى ${supportManager.phantomTier}/3", 0xFF00E5FF.toInt())
                } else {
                    cloneDamageLevel++
                    pushTicker("تعزيز الطيف الذكي!", 0xFF00E5FF.toInt())
                }
            }
            ApexRelicType.CLASS_ULTIMATE -> {
                ultimateLevel++
                if (ultimateLevel >= 4) damage *= 1.25f
                ultimateCooldown = 0f
                pushTicker("${opt.titleAr} — جاهزة بالأسفل!", 0xFFA855F7.toInt())
            }
            ApexRelicType.CURSED_DEAL -> {
                val deal = opt.cursedDeal ?: CursedDealType.GLASS_CANNON
                activeCursedDeal = deal
                when (deal) {
                    CursedDealType.GLASS_CANNON -> {
                        damage *= 1.85f
                        maxHp = max(25f, maxHp * 0.50f)
                        hp = min(hp, maxHp)
                    }
                    CursedDealType.NO_RETREAT -> {
                        fireRate *= 1.45f
                        moveSpeed *= 1.45f
                        dashDisabledByCurse = true
                    }
                    CursedDealType.GREED_PACT -> {
                        cursedGreedActive = true
                        xpMult *= 2.0f
                    }
                    CursedDealType.BLOOD_FURY -> {
                        bloodFuryActive = true
                        healthDropsDisabledByCurse = true
                    }
                    CursedDealType.OVERCLOCK_CORE -> {
                        skillRechargeMult *= 1.60f
                        armor *= 0.70f
                    }
                }
                pushTicker("${deal.titleAr}: ${deal.descAr}", 0xFFFF2A4B.toInt(), 2.5f)
            }
        }
        audio.playLevelUp()
    }

    fun computeInterceptPoint(
        targetX: Float, targetY: Float,
        targetVx: Float, targetVy: Float,
        leadSec: Float = 0.45f
    ): Long {
        val px = targetX + targetVx * leadSec
        val py = targetY + targetVy * leadSec
        val ix = px.toInt()
        val iy = py.toInt()
        return (ix.toLong() shl 32) or (iy.toLong() and 0xFFFFFFFFL)
    }

    private fun updateEnemies(dt: Float) {
        // Boss Anti-Cheese corner/camping detection
        if (isBossPhaseActive) {
            if (hypot(playerX - lastAnchorX, playerY - lastAnchorY) < 130f) {
                playerCornerTimer += dt
            } else {
                playerCornerTimer = 0f
                lastAnchorX = playerX; lastAnchorY = playerY
            }
        } else {
            playerCornerTimer = 0f
            lastAnchorX = playerX; lastAnchorY = playerY
        }

        val cadenceMult = currentDifficulty.attackCadenceMult
        val dmgMult = currentDifficulty.enemyDmgMult
        val isNightmarePlus = currentDifficulty.ordinal >= DifficultyTier.NIGHTMARE.ordinal

        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.isDead) continue
            if (e.hitFlash > 0f) e.hitFlash -= dt
            if (e.hitShakeTimer > 0f) e.hitShakeTimer = max(0f, e.hitShakeTimer - dt)
            if (e.slowTimer > 0f) e.slowTimer -= dt
            if (e.spawnAnim > 0f) e.spawnAnim = max(0f, e.spawnAnim - dt)
            if (e.cannonRecoil > 0f) e.cannonRecoil = decayRecoil(e.cannonRecoil, dt, 5f)
            if (!isDemoMode && !e.isBoss && !upgrades.hasSeenEnemy(e.type)) {
                val halfW = (viewWidth * 0.46f).coerceAtLeast(220f)
                val halfH = (viewHeight * 0.46f).coerceAtLeast(320f)
                if (kotlin.math.abs(e.x - camX) <= halfW && kotlin.math.abs(e.y - camY) <= halfH) {
                    upgrades.markEnemySeen(e.type)
                    if (isCoopActive) {
                        pushTicker(" تهديد جديد: ${e.type.nameAr} — ${e.type.tipAr}", e.type.color, 3.5f)
                    } else {
                        onNewThreatDetected?.invoke(e.type, e.id)
                    }
                }
            }
            if (e.stunTimer > 0f) {
                e.stunTimer -= dt
                continue
            }
            e.animPhase += dt * (if (e.slowTimer > 0f) 5f else 9f)

            // True Hijacked Ally AI: hunts hostile enemies, fires cyan ally bolts, never harms player
            if (e.isHijacked) {
                e.hijackDurationTimer -= dt
                e.hijackAttackCooldown = max(0f, e.hijackAttackCooldown - dt)
                e.shootCooldown -= dt
                if (e.hijackDurationTimer <= 0f) {
                    e.isDead = true
                    pendingEnemyKills.add(e)
                    pendingKillCrit.add(false)
                    continue
                }
                var hostile: Enemy? = null
                var bestHostileDistSq = Float.POSITIVE_INFINITY
                for (hj in 0 until enemies.size) {
                    val cand = enemies[hj]
                    if (cand.isDead || cand.isHijacked) continue
                    val hdx = cand.x - e.x
                    val hdy = cand.y - e.y
                    val hdSq = hdx * hdx + hdy * hdy
                    if (hdSq < bestHostileDistSq) {
                        bestHostileDistSq = hdSq
                        hostile = cand
                    }
                }
                if (hostile != null) {
                    val hdx = hostile.x - e.x
                    val hdy = hostile.y - e.y
                    val hDist = max(0.01f, hypot(hdx, hdy))
                    val hDirX = hdx / hDist
                    val hDirY = hdy / hDist
                    e.angle = atan2(hdy, hdx)
                    val moveSpd = e.speed * 1.15f
                    if (hDist > e.radius + hostile.radius + 6f) {
                        e.x += hDirX * moveSpd * dt
                        e.y += hDirY * moveSpd * dt
                    }
                    if (hDist <= e.radius + hostile.radius + 14f && e.hijackAttackCooldown <= 0f) {
                        if (e.type == EnemyType.VOLATILE_RUNNER) {
                            addParticle(Particle(e.x, e.y, 0f, 0f, 150f, 0xFF00E5FF.toInt(), 0.30f, 0.30f, isRing = true))
                            for (kj in 0 until enemies.size) {
                                val ko = enemies[kj]
                                if (!ko.isDead && !ko.isHijacked && hypot(ko.x - e.x, ko.y - e.y) <= 150f + ko.radius) {
                                    damageEnemy(ko, damage * 2.5f, true, 0f, 0f, "حليف متفجر")
                                }
                            }
                            e.isDead = true
                            pendingEnemyKills.add(e)
                            pendingKillCrit.add(false)
                            continue
                        } else {
                            e.hijackAttackCooldown = 0.45f
                            damageEnemy(hostile, damage * 1.25f, false, hDirX * 90f, hDirY * 90f, "حليف مخترق")
                        }
                    }
                    val isRangedAlly = e.type == EnemyType.SPITTER || e.type == EnemyType.LASER_SNIPER ||
                        e.type == EnemyType.VOID_RAILGUNNER || e.type == EnemyType.STRIKER_DRONE
                    if (isRangedAlly && e.shootCooldown <= 0f) {
                        e.shootCooldown = 1.5f
                        projectiles.add(
                            Projectile(
                                x = e.x, y = e.y,
                                vx = hDirX * 560f, vy = hDirY * 560f,
                                damage = damage * 1.15f, radius = 7f,
                                pierceLeft = 1, ricochetLeft = 0,
                                isCrit = false, color = 0xFF00E5FF.toInt(),
                                weaponTag = "حليف مخترق"
                            )
                        )
                    }
                } else {
                    // Orbit loosely at ~130f around player when no hostiles exist
                    val pdx = playerX - e.x
                    val pdy = playerY - e.y
                    val pDist = max(0.01f, hypot(pdx, pdy))
                    if (pDist > 140f) {
                        e.x += (pdx / pDist) * e.speed * dt
                        e.y += (pdy / pDist) * e.speed * dt
                    } else if (pDist < 110f) {
                        e.x -= (pdx / pDist) * e.speed * dt
                        e.y -= (pdy / pDist) * e.speed * dt
                    }
                }
                continue
            }

            val (rawTx, rawTy) = if (e.isBoss && isCoopActive && !p2Downed && (p1Downed || ((e.actionState + (elapsedRunTime / 4f).toInt()) % 2 == 1))) {
                p2X to p2Y
            } else {
                nearestAlivePlayerTo(e.x, e.y)
            }
            // Predictive Interception (lead = 0.45f) for fast chasers & elites
            val isInterceptor = !e.isBoss && (e.isElite || e.type == EnemyType.SWARMER || e.type == EnemyType.VOLATILE_RUNNER || e.type == EnemyType.ABYSSAL_VANGUARD || e.type == EnemyType.OBLIVION_REAVER)
            val tx: Float
            val ty: Float
            if (isInterceptor) {
                val targetIsP2 = isCoopActive && rawTx == p2X && rawTy == p2Y
                val tvx = if (targetIsP2) p2Vx else playerVx
                val tvy = if (targetIsP2) p2Vy else playerVy
                tx = rawTx + tvx * 0.45f
                ty = rawTy + tvy * 0.45f
            } else {
                tx = rawTx
                ty = rawTy
            }

            val rawDx = tx - e.x
            val rawDy = ty - e.y
            val dist = max(0.01f, hypot(rawDx, rawDy))
            val baseDirX = rawDx / dist
            val baseDirY = rawDy / dist

            // Encirclement & Role-Based Steering (zero allocations)
            var steerAngle = 0f
            if (!e.isBoss && e.type != EnemyType.BRUTE && e.type != EnemyType.SHIELD_LANCER) {
                if (dist in 110f..440f) {
                    steerAngle = ((e.id % 8) - 3.5f) * 0.24f
                    if (isNightmarePlus && (e.type == EnemyType.LASER_SNIPER || e.type == EnemyType.SPITTER || e.type == EnemyType.STRIKER_DRONE)) {
                        steerAngle = if ((e.id % 2) == 0) 1.047f else -1.047f // ±60° pincer flank
                    }
                }
            }
            val cosS = cos(steerAngle)
            val sinS = sin(steerAngle)
            val dirX = baseDirX * cosS - baseDirY * sinS
            val dirY = baseDirX * sinS + baseDirY * cosS
            val dx = rawDx
            val dy = rawDy
            val freezeFactor = if (chronoFreezeTimer > 0f) 0.15f else 1f
            val effSpeed = e.speed * (if (e.slowTimer > 0f) 0.65f else 1f) * freezeFactor
            val dtCadence = dt * cadenceMult

            // Boss Anti-Cheese: punish corner camping / endless circling
            if (e.isBoss && playerCornerTimer >= 2.6f && e.bossAoeTimer <= 0f) {
                playerCornerTimer = 0f
                e.bossAoeX = playerX
                e.bossAoeY = playerY
                e.bossAoeRadius = 155f
                e.bossAoeTimer = 1.0f // 1.0s red telegraph
            }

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
                EnemyType.SPITTER -> {
                    e.angle = atan2(dy, dx)
                    if (dist > 340f) {
                        e.x += dirX * effSpeed * dt
                        e.y += dirY * effSpeed * dt
                    } else if (dist < 210f) {
                        e.x -= dirX * effSpeed * 0.6f * dt
                        e.y -= dirY * effSpeed * 0.6f * dt
                    }
                    e.shootCooldown -= dt
                    if (e.shootCooldown <= 0f) {
                        e.shootCooldown = 2.6f
                        e.cannonRecoil = 1f
                        enemyBullets.add(EnemyBullet(e.x, e.y, dirX * 235f, dirY * 235f, (10f + wave) * (1f + combatMinutes * 0.12f), 8f, color = e.type.color))
                    }
                }
                EnemyType.VOLATILE_RUNNER, EnemyType.ABYSSAL_VANGUARD -> {
                    val isVanguard = e.type == EnemyType.ABYSSAL_VANGUARD
                    if (e.actionState == 0) {
                        e.x += dirX * effSpeed * dt
                        e.y += dirY * effSpeed * dt
                        e.angle = atan2(dy, dx)
                        val triggerDist = if (isVanguard) 300f else 115f
                        if (dist < triggerDist) {
                            e.actionState = 1
                            e.stateTimer = if (isVanguard) 0.55f else 0.75f
                            e.targetX = playerX; e.targetY = playerY
                        }
                    } else if (isVanguard && e.actionState == 1) {
                        e.stateTimer -= dt
                        e.angle = atan2(e.targetY - e.y, e.targetX - e.x)
                        if (e.stateTimer <= 0f) {
                            e.actionState = 2
                            e.stateTimer = 0.35f
                            val ld = max(0.01f, hypot(e.targetX - e.x, e.targetY - e.y))
                            e.vx = ((e.targetX - e.x) / ld) * 740f
                            e.vy = ((e.targetY - e.y) / ld) * 740f
                        }
                    } else if (isVanguard && e.actionState == 2) {
                        e.x += e.vx * dt; e.y += e.vy * dt
                        e.stateTimer -= dt
                        if (e.stateTimer <= 0f) e.actionState = 0
                    } else {
                        e.stateTimer -= dt
                        if (e.stateTimer <= 0f) {
                            addParticle(Particle(e.x, e.y, 0f, 0f, 145f, 0xFFF43F5E.toInt(), 0.30f, 0.30f, isRing = true))
                            addRipple(e.x, e.y, 220f)
                            spawnParticles(e.x, e.y, 0xFFF43F5E.toInt(), 10, 220f)
                            if (hypot(playerX - e.x, playerY - e.y) <= 145f + playerRadius) {
                                damagePlayer((20f + wave * 1.4f) * (1f + combatMinutes * 0.12f))
                            }
                            audio.playShatter()
                            e.isDead = true
                            pendingEnemyKills.add(e)
                            pendingKillCrit.add(false)
                            continue
                        }
                    }
                }
                EnemyType.LASER_SNIPER, EnemyType.VOID_RAILGUNNER -> {
                    val isDual = e.type == EnemyType.VOID_RAILGUNNER
                    when (e.actionState) {
                        0 -> {
                            e.angle = atan2(dy, dx)
                            if (dist > 440f) {
                                e.x += dirX * effSpeed * dt; e.y += dirY * effSpeed * dt
                            } else if (dist < 280f) {
                                e.x -= dirX * effSpeed * 0.65f * dt; e.y -= dirY * effSpeed * 0.65f * dt
                            }
                            e.shootCooldown -= dt
                            if (e.shootCooldown <= 0f) {
                                e.actionState = 1
                                e.stateTimer = 0.80f // 0.8s tracking red laser
                                e.targetX = playerX; e.targetY = playerY
                            }
                        }
                        1 -> {
                            e.stateTimer -= dt
                            e.targetX = playerX; e.targetY = playerY
                            e.angle = atan2(e.targetY - e.y, e.targetX - e.x)
                            if (e.stateTimer <= 0f) {
                                e.actionState = 2
                                e.stateTimer = 0.25f // 0.25s locked stationary aim
                            }
                        }
                        else -> {
                            e.stateTimer -= dt
                            if (e.stateTimer <= 0f) {
                                e.actionState = 0
                                e.shootCooldown = if (isDual) 2.2f else 2.8f
                                e.cannonRecoil = 1f
                                val shotA = e.angle
                                val bDmg = (if (isDual) 20f else 16f + wave * 1.1f) * (1f + combatMinutes * 0.12f)
                                if (isDual) {
                                    for (off in -1..1 step 2) {
                                        val px = -sin(shotA) * 14f * off
                                        val py = cos(shotA) * 14f * off
                                        enemyBullets.add(EnemyBullet(e.x + px, e.y + py, cos(shotA) * 560f, sin(shotA) * 560f, bDmg, 8f, color = e.type.color))
                                    }
                                } else {
                                    enemyBullets.add(EnemyBullet(e.x, e.y, cos(shotA) * 520f, sin(shotA) * 520f, bDmg, 8f, color = e.type.color))
                                }
                            }
                        }
                    }
                }
                EnemyType.SHIELD_LANCER -> {
                    e.x += dirX * effSpeed * dt
                    e.y += dirY * effSpeed * dt
                    e.shieldAngle = atan2(dy, dx)
                    e.angle = e.shieldAngle
                }
                EnemyType.MINE_LAYER -> {
                    e.x += dirX * effSpeed * dt
                    e.y += dirY * effSpeed * dt
                    e.angle = atan2(dy, dx)
                    e.shootCooldown -= dt
                    if (e.shootCooldown <= 0f) {
                        e.shootCooldown = 3.2f
                        if (mines.size < 20) {
                            mines.add(ProximityMine(e.x, e.y, damage = (18f + wave) * (1f + combatMinutes * 0.12f)))
                        }
                    }
                }
                EnemyType.FIELD_MEDIC -> {
                    e.x += dirX * effSpeed * dt
                    e.y += dirY * effSpeed * dt
                    e.angle = atan2(dy, dx)
                    e.shootCooldown -= dt
                    if (e.shootCooldown <= 0f) {
                        e.shootCooldown = 3.0f
                        addParticle(Particle(e.x, e.y, 0f, 0f, 180f, 0xFF10B981.toInt(), 0.35f, 0.35f, isRing = true))
                        for (ally in enemies) {
                            if (!ally.isDead && !ally.isBoss && hypot(ally.x - e.x, ally.y - e.y) <= 185f) {
                                ally.hp = min(ally.maxHp, ally.hp + ally.maxHp * 0.16f)
                            }
                        }
                    }
                }
                EnemyType.STRIKER_DRONE -> {
                    val perpX = -dirY; val perpY = dirX
                    val radial = if (dist > 300f) 0.7f else if (dist < 220f) -0.5f else 0f
                    e.x += (dirX * radial + perpX * 0.85f) * effSpeed * dt
                    e.y += (dirY * radial + perpY * 0.85f) * effSpeed * dt
                    e.angle = atan2(dy, dx)
                    e.shootCooldown -= dt
                    if (e.shootCooldown <= 0f) {
                        e.shootCooldown = 2.0f
                        val bDmg = (12f + wave) * (1f + combatMinutes * 0.12f)
                        enemyBullets.add(EnemyBullet(e.x, e.y, dirX * 320f, dirY * 320f, bDmg, 7f, color = e.type.color))
                    }
                }
                EnemyType.ARC_PYLON -> {
                    if (e.actionState == 0) {
                        e.x += dirX * effSpeed * dt
                        e.y += dirY * effSpeed * dt
                        e.angle += 1.5f * dt
                        e.shootCooldown -= dt
                        if (e.shootCooldown <= 0f && dist < 340f) {
                            e.actionState = 1
                            e.stateTimer = 0.9f
                            if (volatileBlasts.size < 16) {
                                volatileBlasts.add(VolatileBlast(e.x, e.y, 0.9f, 0.9f, 125f, (20f + wave) * (1f + combatMinutes * 0.12f), 0xFF22D3EE.toInt()))
                            }
                        }
                    } else {
                        e.stateTimer -= dt
                        if (e.stateTimer <= 0f) {
                            e.actionState = 0
                            e.shootCooldown = 3.0f
                        }
                    }
                }
                EnemyType.MICRO_MISSILE_MECH -> {
                    e.x += dirX * effSpeed * dt
                    e.y += dirY * effSpeed * dt
                    e.angle = atan2(dy, dx)
                    e.shootCooldown -= dt
                    if (e.shootCooldown <= 0f) {
                        e.shootCooldown = 2.8f
                        val aim = atan2(dy, dx)
                        val bDmg = (15f + wave) * (1f + combatMinutes * 0.12f)
                        for (k in -1..1 step 2) {
                            val a = aim + k * 0.25f
                            enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * 215f, sin(a) * 215f, bDmg, 9f, color = e.type.color))
                        }
                    }
                }
                EnemyType.BLINK_STALKER, EnemyType.RIFT_SUMMONER, EnemyType.OBLIVION_REAVER -> {
                    val isRift = e.type == EnemyType.RIFT_SUMMONER
                    val isReaver = e.type == EnemyType.OBLIVION_REAVER
                    if (!e.isTelegraphingTeleport) {
                        e.x += dirX * effSpeed * dt
                        e.y += dirY * effSpeed * dt
                        e.angle = atan2(dy, dx)
                        e.teleportCooldown -= dt
                        if (e.teleportCooldown <= 0f && dist < 440f) {
                            val ta = Random.nextFloat() * 2f * PI.toFloat()
                            val tDist = 200f + Random.nextFloat() * 110f // >= 180f safe distance
                            e.targetX = playerX + cos(ta) * tDist
                            e.targetY = playerY + sin(ta) * tDist
                            e.isTelegraphingTeleport = true
                            e.stateTimer = 0.80f // 0.8s ground flash warning
                        }
                    } else {
                        e.stateTimer -= dt
                        if (e.stateTimer <= 0f) {
                            e.isTelegraphingTeleport = false
                            e.teleportCooldown = if (isReaver) 2.2f else 3.2f
                            // Enforce >= 180f safe distance from player
                            val tdx = e.targetX - playerX
                            val tdy = e.targetY - playerY
                            val td = hypot(tdx, tdy)
                            if (td < 180f && td > 0.01f) {
                                e.x = playerX + (tdx / td) * 195f
                                e.y = playerY + (tdy / td) * 195f
                            } else if (td <= 0.01f) {
                                e.x = playerX + 200f; e.y = playerY
                            } else {
                                e.x = e.targetX; e.y = e.targetY
                            }
                            addParticle(Particle(e.x, e.y, 0f, 0f, 48f, e.type.color, 0.25f, 0.25f, isRing = true))
                            val bDmg = (14f + wave) * (1f + combatMinutes * 0.12f)
                            if (isRift) {
                                for (k in 0 until 6) {
                                    val a = k * (2f * PI.toFloat() / 6f)
                                    enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * 270f, sin(a) * 270f, bDmg, 8f, color = e.type.color))
                                }
                            } else if (isReaver) {
                                val aim = atan2(playerY - e.y, playerX - e.x)
                                for (k in -1..1) {
                                    val a = aim + k * 0.20f
                                    enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * 350f, sin(a) * 350f, bDmg, 8f, color = e.type.color))
                                }
                            }
                        }
                    }
                }
                EnemyType.CLOAK_PHANTOM -> {
                    e.x += dirX * effSpeed * dt
                    e.y += dirY * effSpeed * dt
                    e.angle = atan2(dy, dx)
                    e.cloakAlpha = if (dist > 190f) 0.28f else 1.0f
                }
                EnemyType.GRAVITY_ANCHOR -> {
                    e.x += dirX * effSpeed * dt
                    e.y += dirY * effSpeed * dt
                    e.angle += 1.8f * dt
                    if (dist in 80f..340f) {
                        playerX -= dirX * 48f * dt
                        playerY -= dirY * 48f * dt
                    }
                }
                EnemyType.RING_CASTER -> {
                    e.x += dirX * effSpeed * dt
                    e.y += dirY * effSpeed * dt
                    e.angle += 1.4f * dt
                    e.shootCooldown -= dt
                    if (e.shootCooldown <= 0f) {
                        e.shootCooldown = 2.7f
                        val count = 8
                        val bDmg = (14f + wave) * (1f + combatMinutes * 0.12f)
                        for (k in 0 until count) {
                            if (k == 0 || k == 4) continue // clear gaps for dodging
                            val a = e.spiralPhase + k * (2f * PI.toFloat() / count)
                            enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * 240f, sin(a) * 240f, bDmg, 8f, color = e.type.color))
                        }
                        e.spiralPhase += 0.45f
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
                        hitStopTimer = 0.030f
                        audio.hapticBoss()
                        shakeIntensity = 16f
                        addRipple(e.x, e.y, 380f)
                        addParticle(Particle(e.x, e.y, 0f, 0f, 240f, 0xFFFF2A4B.toInt(), 0.40f, 0.40f, isRing = true))
                        pushTicker("غضب الزعيم! المرحلة الثانية!", 0xFFFF2A4B.toInt())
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
                                            val clone = Enemy(nextEnemyId++, EnemyType.SWARMER, cx, cy, 24f + wave * 4f, 24f + wave * 4f, 110f, 22f)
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
                        BossArchetype.CRYO_LEVIATHAN -> {
                            e.x += dirX * rageSpeed * 0.72f * dt
                            e.y += dirY * rageSpeed * 0.72f * dt
                            e.angle = atan2(dy, dx)
                            e.shootCooldown -= dt
                            if (e.shootCooldown <= 0f) {
                                e.shootCooldown = if (e.enraged) 1.15f else 2.2f
                                val count = if (e.enraged) 16 else 10
                                val bSpd = if (e.enraged) 330f else 260f
                                for (k in 0 until count) {
                                    val a = e.spiralPhase + k * (2f * PI.toFloat() / count)
                                    enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * bSpd, sin(a) * bSpd, 15f + wave, 9f, color = BossArchetype.CRYO_LEVIATHAN.color))
                                }
                                e.spiralPhase += 0.35f
                                if (dist < 260f) dashCooldown = max(dashCooldown, if (e.enraged) 1.2f else 0.6f)
                            }
                        }
                        BossArchetype.GRAVITY_SINGULARITY -> {
                            e.x += dirX * rageSpeed * 0.55f * dt
                            e.y += dirY * rageSpeed * 0.55f * dt
                            e.angle += 2.4f * dt
                            if (dist in 90f..540f) {
                                val pull = (if (e.enraged) 170f else 110f) * dt
                                playerX -= dirX * pull
                                playerY -= dirY * pull
                            }
                            if (e.bossAoeTimer > 0f) {
                                e.bossAoeTimer -= dt
                                if (e.bossAoeTimer <= 0f) {
                                    addParticle(Particle(e.bossAoeX, e.bossAoeY, 0f, 0f, e.bossAoeRadius, BossArchetype.GRAVITY_SINGULARITY.color, 0.35f, 0.35f, isRing = true))
                                    if (hypot(playerX - e.bossAoeX, playerY - e.bossAoeY) <= e.bossAoeRadius + playerRadius) {
                                        damagePlayer(28f + wave * 1.4f)
                                    }
                                    val ring = if (e.enraged) 18 else 10
                                    for (k in 0 until ring) {
                                        val a = k * (2f * PI.toFloat() / ring)
                                        enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * 290f, sin(a) * 290f, 16f + wave, 9f, color = BossArchetype.GRAVITY_SINGULARITY.color))
                                    }
                                }
                            }
                            e.shootCooldown -= dt
                            if (e.shootCooldown <= 0f && e.bossAoeTimer <= 0f) {
                                e.shootCooldown = if (e.enraged) 1.6f else 3.0f
                                e.bossAoeX = e.x; e.bossAoeY = e.y
                                e.bossAoeRadius = if (e.enraged) 270f else 210f
                                e.bossAoeTimer = 1.0f // 1.0s red telegraph
                            }
                        }
                        BossArchetype.NECRO_SOVEREIGN -> {
                            e.x += dirX * rageSpeed * 0.65f * dt
                            e.y += dirY * rageSpeed * 0.65f * dt
                            e.angle = atan2(dy, dx)
                            e.shootCooldown -= dt
                            if (e.shootCooldown <= 0f) {
                                e.shootCooldown = if (e.enraged) 1.4f else 2.7f
                                val minions = if (e.enraged) 4 else 2
                                if (enemies.count { !it.isDead && !it.isBoss } < 28) {
                                    for (m in 0 until minions) spawnEnemy(pickEnemyTypeForWave(), allowElite = false)
                                }
                                val aim = atan2(dy, dx)
                                val spread = if (e.enraged) 5 else 3
                                for (k in -(spread / 2)..(spread / 2)) {
                                    val a = aim + k * 0.22f
                                    enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * 320f, sin(a) * 320f, 18f + wave, 9f, color = BossArchetype.NECRO_SOVEREIGN.color))
                                }
                            }
                        }
                        BossArchetype.STORM_VALKYRIE -> {
                            when (e.actionState) {
                                0 -> {
                                    e.x += dirX * rageSpeed * 1.05f * dt
                                    e.y += dirY * rageSpeed * 1.05f * dt
                                    e.angle = atan2(dy, dx)
                                    e.shootCooldown -= dt
                                    if (e.shootCooldown <= 0f) {
                                        e.actionState = 1
                                        e.stateTimer = 1.0f // 1.0s telegraph
                                        e.targetX = playerX; e.targetY = playerY
                                    }
                                }
                                else -> {
                                    e.stateTimer -= dt
                                    if (e.stateTimer <= 0f) {
                                        e.actionState = 0
                                        e.shootCooldown = if (e.enraged) 1.2f else 2.3f
                                        val bolts = if (e.enraged) 10 else 6
                                        val baseA = atan2(e.targetY - e.y, e.targetX - e.x)
                                        for (k in 0 until bolts) {
                                            val a = baseA + (k - bolts / 2f) * 0.18f
                                            enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * 440f, sin(a) * 440f, 17f + wave, 8f, color = BossArchetype.STORM_VALKYRIE.color))
                                        }
                                    }
                                }
                            }
                        }
                        BossArchetype.MAGMA_COLOSSUS -> {
                            e.x += dirX * rageSpeed * 0.7f * dt
                            e.y += dirY * rageSpeed * 0.7f * dt
                            e.angle = atan2(dy, dx)
                            e.shootCooldown -= dt
                            if (e.shootCooldown <= 0f) {
                                e.shootCooldown = if (e.enraged) 1.25f else 2.4f
                                val zones = if (e.enraged) 4 else 2
                                for (z in 0 until zones) {
                                    val zx = playerX + (Random.nextFloat() - 0.5f) * 320f
                                    val zy = playerY + (Random.nextFloat() - 0.5f) * 320f
                                    meteors.add(MeteorStrike(zx, zy, 1.0f, 1.0f, 95f, 24f + wave, true))
                                }
                            }
                        }
                        BossArchetype.CHRONO_WARDEN -> {
                            e.x += dirX * rageSpeed * 0.85f * dt
                            e.y += dirY * rageSpeed * 0.85f * dt
                            e.angle += 1.6f * dt
                            e.shootCooldown -= dt
                            if (e.shootCooldown <= 0f) {
                                e.shootCooldown = if (e.enraged) 0.55f else 1.1f
                                val count = if (e.enraged) 8 else 4
                                for (k in 0 until count) {
                                    val a = e.spiralPhase + k * (2f * PI.toFloat() / count)
                                    enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * 350f, sin(a) * 350f, 15f + wave, 7f, color = BossArchetype.CHRONO_WARDEN.color))
                                }
                                e.spiralPhase += 0.42f
                            }
                        }
                        BossArchetype.PLAGUE_HYDRA -> {
                            e.x += dirX * rageSpeed * 0.82f * dt
                            e.y += dirY * rageSpeed * 0.82f * dt
                            e.angle = atan2(dy, dx)
                            e.shootCooldown -= dt
                            if (e.shootCooldown <= 0f) {
                                e.shootCooldown = if (e.enraged) 1.0f else 1.9f
                                val aim = atan2(dy, dx)
                                val count = if (e.enraged) 9 else 5
                                for (k in -(count / 2)..(count / 2)) {
                                    val a = aim + k * 0.16f
                                    enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * 300f, sin(a) * 300f, 16f + wave, 10f, color = BossArchetype.PLAGUE_HYDRA.color))
                                }
                            }
                        }
                        BossArchetype.IRON_BEHEMOTH -> {
                            e.shieldAngle += (if (e.enraged) 3.4f else 2.0f) * dt
                            e.x += dirX * rageSpeed * 0.68f * dt
                            e.y += dirY * rageSpeed * 0.68f * dt
                            e.angle = atan2(dy, dx)
                            e.shootCooldown -= dt
                            if (e.shootCooldown <= 0f) {
                                e.shootCooldown = if (e.enraged) 1.1f else 2.1f
                                val rockets = if (e.enraged) 6 else 3
                                val aim = atan2(dy, dx)
                                for (k in 0 until rockets) {
                                    val a = aim + (k - rockets / 2f) * 0.28f
                                    enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * 340f, sin(a) * 340f, 20f + wave, 11f, color = BossArchetype.IRON_BEHEMOTH.color))
                                }
                            }
                        }
                        BossArchetype.ASTRAL_SERAPH -> {
                            e.x += dirX * rageSpeed * 0.9f * dt
                            e.y += dirY * rageSpeed * 0.9f * dt
                            e.angle = atan2(dy, dx)
                            when (e.actionState) {
                                0 -> {
                                    e.shootCooldown -= dt
                                    if (e.shootCooldown <= 0f) {
                                        e.actionState = 1
                                        e.stateTimer = 1.0f // 1.0s telegraph
                                        e.spiralPhase = atan2(dy, dx)
                                    }
                                }
                                else -> {
                                    e.stateTimer -= dt
                                    if (e.stateTimer <= 0f) {
                                        e.actionState = 0
                                        e.shootCooldown = if (e.enraged) 1.3f else 2.5f
                                        val arms = if (e.enraged) 8 else 4
                                        for (arm in 0 until arms) {
                                            val a = e.spiralPhase + arm * (2f * PI.toFloat() / arms)
                                            for (s in 1..3) {
                                                enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * (240f + s * 75f), sin(a) * (240f + s * 75f), 17f + wave, 8f, color = BossArchetype.ASTRAL_SERAPH.color))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        BossArchetype.ABYSSAL_GOD -> {
                            e.shieldAngle -= 2.5f * dt
                            e.x += dirX * rageSpeed * 0.8f * dt
                            e.y += dirY * rageSpeed * 0.8f * dt
                            e.angle = atan2(dy, dx)
                            e.shootCooldown -= dt
                            if (e.shootCooldown <= 0f) {
                                e.shootCooldown = if (e.enraged) 0.48f else 0.95f
                                val arms = if (e.enraged) 10 else 6
                                for (k in 0 until arms) {
                                    val a = e.spiralPhase + k * (2f * PI.toFloat() / arms)
                                    enemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * 330f, sin(a) * 330f, 20f + wave * 1.2f, 9f, color = if (e.enraged) 0xFFEF4444.toInt() else BossArchetype.ABYSSAL_GOD.color))
                                }
                                e.spiralPhase += 0.36f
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

            // Blue Mutation (Phase-Shifter): periodic 0.8s telegraphed teleport >= 180f from player
            if (e.mutationAura == 2 && !e.isBoss && e.type != EnemyType.BLINK_STALKER && e.type != EnemyType.RIFT_SUMMONER && e.type != EnemyType.OBLIVION_REAVER) {
                if (!e.isTelegraphingTeleport) {
                    e.teleportCooldown -= dt
                    if (e.teleportCooldown <= 0f && dist < 460f) {
                        val ta = Random.nextFloat() * 2f * PI.toFloat()
                        val td = 200f + Random.nextFloat() * 90f
                        e.targetX = playerX + cos(ta) * td
                        e.targetY = playerY + sin(ta) * td
                        e.isTelegraphingTeleport = true
                        e.stateTimer = 0.80f
                    }
                } else {
                    e.stateTimer -= dt
                    if (e.stateTimer <= 0f) {
                        e.isTelegraphingTeleport = false
                        e.teleportCooldown = 3.4f
                        val tdx = e.targetX - playerX
                        val tdy = e.targetY - playerY
                        val td = hypot(tdx, tdy)
                        if (td < 180f && td > 0.01f) {
                            e.x = playerX + (tdx / td) * 195f
                            e.y = playerY + (tdy / td) * 195f
                        } else {
                            e.x = e.targetX; e.y = e.targetY
                        }
                    }
                }
            }

            if (!e.isHijacked && e.type != EnemyType.TREASURE_DRONE && !p1Downed && hypot(playerX - e.x, playerY - e.y) < playerRadius + e.radius * 0.85f) {
                val dmg = (if (e.isBoss) 32f else 18f) * (1f + combatMinutes * 0.12f) * dmgMult
                damagePlayer(dmg + wave * 1.1f, e.type, e.x, e.y)
            }
            if (!e.isHijacked && isCoopActive && isCoopHost && !p2Downed && e.type != EnemyType.TREASURE_DRONE && hypot(p2X - e.x, p2Y - e.y) < playerRadius + e.radius * 0.85f) {
                val dmg = (if (e.isBoss) 24f else 14f) * (1f + combatMinutes * 0.12f) * dmgMult
                damageCoopP2(dmg + wave * 0.9f)
            }
        }

        // Update Proximity Mines (Era 2 Mine Layer)
        for (i in mines.indices.reversed()) {
            val m = mines[i]
            m.life -= dt
            if (m.armTimer > 0f) m.armTimer -= dt
            if (m.life <= 0f) {
                mines.removeAt(i)
                continue
            }
            if (m.armTimer <= 0f && hypot(playerX - m.x, playerY - m.y) <= m.radius + playerRadius) {
                addParticle(Particle(m.x, m.y, 0f, 0f, 110f, 0xFFF59E0B.toInt(), 0.28f, 0.28f, isRing = true))
                damagePlayer(m.damage)
                audio.playShatter()
                mines.removeAt(i)
            }
        }

        // Update Volatile Post-Death / Arc Pylon Telegraphed Blasts (1.0s)
        for (i in volatileBlasts.indices.reversed()) {
            val vb = volatileBlasts[i]
            vb.timer -= dt
            if (vb.timer <= 0f) {
                addParticle(Particle(vb.x, vb.y, 0f, 0f, vb.radius, vb.color, 0.30f, 0.30f, isRing = true))
                if (hypot(playerX - vb.x, playerY - vb.y) <= vb.radius + playerRadius) {
                    damagePlayer(vb.damage)
                }
                audio.playShatter()
                volatileBlasts.removeAt(i)
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        while (projectiles.size > MAX_PROJECTILES) {
            projectiles.removeAt(0)
        }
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

            if (protocolSystem.has(TacticalProtocol.RICOCHET_MATRIX) && p.ricochetLeft == 0) {
                val edgeX = 920f
                val edgeY = 920f
                if (kotlin.math.abs(p.x - playerX) > edgeX || kotlin.math.abs(p.y - playerY) > edgeY) {
                    p.ricochetLeft = 1
                    val tgt = findNearestEnemyTo(p.x, p.y, p.hitIds)
                    val spd = hypot(p.vx, p.vy).coerceAtLeast(320f)
                    if (tgt != null) {
                        val a = atan2(tgt.y - p.y, tgt.x - p.x)
                        p.vx = cos(a) * spd
                        p.vy = sin(a) * spd
                    } else {
                        p.vx = -p.vx
                        p.vy = -p.vy
                    }
                    addParticle(Particle(p.x, p.y, 0f, 0f, 36f, 0xFF00E5FF.toInt(), 0.16f, 0.16f, isRing = true))
                }
            }

            var hitBarrel = false
            for (bIdx in arenaProps.indices) {
                val prop = arenaProps[bIdx]
                if (!prop.hasExploded && prop.type == PropType.PLASMA_BARREL) {
                    val bdx = p.x - prop.x
                    val bdy = p.y - prop.y
                    val br = 26f + p.radius
                    if (bdx * bdx + bdy * bdy <= br * br) {
                        prop.hp -= p.damage
                        if (prop.hp <= 0f) detonateBarrel(prop)
                        projectiles.removeAt(i)
                        hitBarrel = true
                        break
                    }
                }
            }
            if (hitBarrel) continue

            var removed = false
            for (j in enemies.indices) {
                val e = enemies[j]
                if (e.isDead || e.isHijacked || p.hitIds.contains(e.id)) continue
                val rSum = e.radius + p.radius
                val edx = p.x - e.x
                val edy = p.y - e.y
                if (kotlin.math.abs(edx) <= rSum && kotlin.math.abs(edy) <= rSum && edx * edx + edy * edy <= rSum * rSum) {
                    p.hitIds.add(e.id)

                    if (e.type == EnemyType.SHIELD_LANCER) {
                        val hitAngle = atan2(edy, edx)
                        var diff = hitAngle - e.shieldAngle
                        while (diff > PI) diff -= (2f * PI).toFloat()
                        while (diff < -PI) diff += (2f * PI).toFloat()
                        if (kotlin.math.abs(diff) < 0.95f) {
                            spawnParticles(p.x, p.y, 0xFF38BDF8.toInt(), 5, 140f)
                            audio.playHit()
                            projectiles.removeAt(i)
                            removed = true
                            break
                        }
                    }

                    val spd = max(1f, hypot(p.vx, p.vy))
                    damageEnemy(e, p.damage, p.isCrit, (p.vx / spd) * 110f, (p.vy / spd) * 110f, p.weaponTag)

                    if (p.isSplash) {
                        addParticle(Particle(p.x, p.y, 0f, 0f, 70f, 0xFF38BDF8.toInt(), 0.20f, 0.20f, isRing = true))
                        for (kIdx in enemies.indices) {
                            val other = enemies[kIdx]
                            if (!other.isDead && other.id != e.id) {
                                val sdx = other.x - p.x
                                val sdy = other.y - p.y
                                val sr = 70f + other.radius
                                if (sdx * sdx + sdy * sdy <= sr * sr) {
                                    damageEnemy(other, p.damage * 0.45f, false, 0f, 0f, "نوفا بلازما")
                                }
                            }
                        }
                    }

                    if (p.isHoming) {
                        addParticle(Particle(p.x, p.y, 0f, 0f, 75f, 0xFFFACC15.toInt(), 0.22f, 0.22f, isRing = true))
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

    @JvmName("damageEnemy")
    internal fun damageEnemy(
        e: Enemy,
        amount: Float,
        isCrit: Boolean,
        knockX: Float,
        knockY: Float,
        weaponTag: String = "المدفع الأساسي"
    ) {
        if (e.isDead) return
        val loreBonus = upgrades.getLoreDamageMultiplier(e.type, e.bossArchetype)
        val furyMult = if (bloodFuryActive && hp < maxHp * 0.40f) 2.0f else 1.0f
        val meltMult = if (e.armorMeltTimer > 0f) 1.25f else 1.0f
        val finalDmg = amount * loreBonus * furyMult * meltMult
        e.hp -= finalDmg
        if (protocolSystem.canExecuteNonBoss(e)) {
            e.hp = 0f
            val nextTarget = findNearestEnemyTo(e.x, e.y, setOf(e.id))
            if (nextTarget != null) {
                lightningArcs.add(LightningArc.twoPoint(e.x, e.y, nextTarget.x, nextTarget.y, color = 0xFF00E5FF.toInt()))
                nextTarget.hp -= finalDmg * 0.85f
            }
        }
        e.hitFlash = 0.05f // 50ms crisp hit-flash
        e.hitShakeTimer = 0.10f // 0.1s hit-shake vibration
        if (frostSlow) e.slowTimer = 2.0f
        if (playerClass == HeroClass.PHANTOM_STRIKER) {
            e.isMarked = true
        } else if (playerClass == HeroClass.VOID_ARCANIST) {
            val nextElem = when {
                weaponTag.contains("صقيع") || frostSlow -> 1
                weaponTag.contains("صاعق") || weaponTag.contains("برق") -> 2
                else -> 3
            }
            if (e.elemTag != 0 && e.elemTag != nextElem && weaponTag != "انفجار عنصري") {
                e.elemTag = 0
                addParticle(Particle(e.x, e.y, 0f, 0f, 115f, 0xFF38BDF8.toInt(), 0.25f, 0.25f, isRing = true))
                for (kIdx in enemies.indices) {
                    val other = enemies[kIdx]
                    if (!other.isDead && other.id != e.id) {
                        val edx = other.x - e.x; val edy = other.y - e.y
                        if (edx * edx + edy * edy <= 115f * 115f) {
                            other.hp -= finalDmg * 0.55f
                        }
                    }
                }
            } else {
                e.elemTag = nextElem
            }
        }
        val voidBonus = if (e.elemTag == 3) 1.30f else 1.0f
        weaponDamageMap[weaponTag] = (weaponDamageMap[weaponTag] ?: 0f) + finalDmg * voidBonus

        val knockScale = if (e.type == EnemyType.BRUTE || e.isBoss) 0.25f else 1f
        e.x += knockX * knockScale * 0.06f
        e.y += knockY * knockScale * 0.06f

        if (isCrit) audio.hapticCrit() else audio.playHit()
        primitivesEngine.onEnemyHit(this, e, isCrit)
        skillExecutionEngine.onHit(this, e)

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
        primitivesEngine.onEnemyKilled(this, e.x, e.y)
        skillExecutionEngine.onKill(this, e)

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
                pushTicker("وضع الحمّى الذهبي! سرعة 2x", 0xFFFACC15.toInt())
            }
        }

        if (e.isHijacked) {
            supportManager.releaseHijackSlot(e.id)
            val blastR = 155f * aoeScaleMult
            addParticle(Particle(e.x, e.y, 0f, 0f, blastR, 0xFF00FF9C.toInt(), 0.35f, 0.35f, isRing = true))
            for (k in enemies.indices) {
                val other = enemies[k]
                if (!other.isDead && !other.isHijacked && hypot(other.x - e.x, other.y - e.y) <= blastR + other.radius) {
                    damageEnemy(other, damage * 2.4f, true, 0f, 0f, "انفجار الاختراق")
                }
            }
        }
        if (e.armorMeltTimer > 0f && (evolvedWeapons.contains(WeaponEvolution.VANGUARD_SUPERNOVA_TORRENT) || evolvedWeapons.contains(WeaponEvolution.REAPER_SUPERNOVA_TORRENT))) {
            val chainCol = if (playerClass == HeroClass.CRIMSON_REAPER) 0xFFC832FF.toInt() else 0xFF00E5FF.toInt()
            addParticle(Particle(e.x, e.y, 0f, 0f, 130f, chainCol, 0.30f, 0.30f, isRing = true))
            addScorch(e.x, e.y, 65f, chainCol)
            for (k in enemies.indices) {
                val other = enemies[k]
                if (!other.isDead && hypot(other.x - e.x, other.y - e.y) <= 130f + other.radius) {
                    other.armorMeltTimer = 3.0f
                    other.armorMeltDps = damage * 0.55f
                    damageEnemy(other, damage * 1.4f, false, 0f, 0f, "سيل السوبرنوفا")
                }
            }
        }
        if (e.isBoss) {
            hitStopTimer = 0.032f
            audio.hapticBoss()
            if (isBossRushRun && bossRush.active) {
                val isNewBest = bossRush.onBossDefeated()
                if (bossRush.isGauntlet && bossRush.currentBossIndex + 1 < BossArchetype.entries.size) {
                    val nextArch = BossArchetype.entries[bossRush.currentBossIndex + 1]
                    bossRush.startTrial(nextArch, true)
                    spawnEnemy(EnemyType.MEGA_BOSS, allowElite = false, forcedArchetype = nextArch)
                    pushTicker("الزعيم التالي: ${nextArch.nameAr}", 0xFF22D3EE.toInt())
                } else {
                    bossRush.stop()
                    audio.notifyMenuOrRestState(true)
                    onBossRushTrialComplete?.invoke(bossRush.currentBoss, bossRush.trialElapsed, isNewBest, bossRush.perfectDodgeCount)
                }
            }
        } else if (e.isNemesis) {
            hitStopTimer = 0.055f
            val bounty = nemesisSystem.recordVengeanceKill()
            if (bounty > 0) {
                upgrades.addVoidShards(bounty)
                hp = min(maxHp, hp + maxHp * 0.35f)
                pushTicker("انتقام! هُزم النيميسيس +$bounty ", 0xFFFACC15.toInt(), 3.0f)
                audio.playChest()
            }
        } else if (wasCrit) {
            hitStopTimer = 0.025f
        }
        protocolSystem.spawnCorpseMine(e.x, e.y, damage * 2.2f, e.isBoss)

        if (playerClass == HeroClass.PHANTOM_STRIKER && (wasCrit || e.isMarked) && strikerDashResetGuard <= 0f) {
            dashCooldown = 0f
            strikerDashResetGuard = 0.40f
            val decoy = strikerDecoys[strikerDecoyCursor]
            strikerDecoyCursor = (strikerDecoyCursor + 1) % strikerDecoys.size
            decoy.x = e.x; decoy.y = e.y; decoy.timer = 0.60f; decoy.active = true
        }
        if (playerClass == HeroClass.CRIMSON_REAPER) {
            val wisp = soulWisps[soulWispCursor]
            soulWispCursor = (soulWispCursor + 1) % soulWisps.size
            wisp.x = e.x; wisp.y = e.y; wisp.life = 8.0f; wisp.active = true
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

        // Splitter Cap: ONLY splitGeneration == 0 may split into 2 weaker splitGeneration = 1 copies
        if ((e.type == EnemyType.MITOSIS_SPLITTER || e.mutationAura == 1 || (e.isElite && e.eliteMod == "منقسم")) && e.splitGeneration == 0) {
            for (k in 0 until 2) {
                val a = k * PI.toFloat() + Random.nextFloat() * 0.6f
                val childHp = e.maxHp * 0.38f
                enemies.add(
                    Enemy(
                        id = nextEnemyId++,
                        type = e.type,
                        x = e.x + cos(a) * 20f,
                        y = e.y + sin(a) * 20f,
                        hp = childHp,
                        maxHp = childHp,
                        speed = e.speed * 1.15f,
                        radius = e.radius * 0.72f
                    ).apply {
                        splitGeneration = 1
                        mutationAura = 0
                    }
                )
            }
        }

        // Red Mutation (Volatile): 1.0s telegraphed AoE explosion after death
        if (e.mutationAura == 3 && volatileBlasts.size < 16) {
            volatileBlasts.add(VolatileBlast(e.x, e.y, 1.0f, 1.0f, 115f, (22f + wave) * (1f + combatMinutes * 0.12f)))
        }

        addPickup(Pickup(e.x, e.y, isGold = false, value = e.type.xpValue))
        if (e.type == EnemyType.TREASURE_DRONE) {
            audio.playChest()
            for (c in 0 until 14) {
                val ca = Random.nextFloat() * 2f * PI.toFloat()
                val cr = 20f + Random.nextFloat() * 60f
                pickups.add(Pickup(e.x + cos(ca) * cr, e.y + sin(ca) * cr, isGold = true, value = 12, magnetized = true))
            }
        } else if (e.isElite) {
            if (!isDemoMode) upgrades.addVoidShards(4)
        } else if (e.isBoss) {
            if (!isDemoMode) upgrades.addVoidShards(15)
            shakeIntensity = 18f
            addRipple(e.x, e.y, 420f)
            if (bossChestSystem.spawnChest(e.x, e.y, e)) {
                val safeX = e.x.coerceIn(BossChestSystem.ARENA_MIN_BOUND + BossChestSystem.SAFE_MARGIN, BossChestSystem.ARENA_MAX_BOUND - BossChestSystem.SAFE_MARGIN)
                val safeY = e.y.coerceIn(BossChestSystem.ARENA_MIN_BOUND + BossChestSystem.SAFE_MARGIN, BossChestSystem.ARENA_MAX_BOUND - BossChestSystem.SAFE_MARGIN)
                bossChests.add(BossChest(safeX, safeY))
            }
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
            val gVal = if (e.type == EnemyType.BRUTE) 8 else 3
            pickups.add(Pickup(e.x + 10f, e.y + 8f, isGold = true, value = gVal))
        }
    }

    private fun updateEnemyBullets(dt: Float) {
        val bulletDt = if (chronoFreezeTimer > 0f) dt * 0.15f else dt
        for (i in enemyBullets.indices.reversed()) {
            val b = enemyBullets[i]
            b.life -= bulletDt
            b.x += b.vx * bulletDt
            b.y += b.vy * bulletDt
            if (b.life <= 0f) {
                enemyBullets.removeAt(i)
                continue
            }
            val rHit = playerRadius + b.radius
            val rHitSq = rHit * rHit
            val dx1 = b.x - playerX
            val dy1 = b.y - playerY
            val d1Sq = dx1 * dx1 + dy1 * dy1
            if (!p1Downed && dashActiveTimer > 0f && protocolSystem.has(TacticalProtocol.DEFLECT_DASH) && d1Sq <= (playerRadius + b.radius + 26f) * (playerRadius + b.radius + 26f)) {
                projectiles.add(protocolSystem.buildReflectedBolt(b, enemies, damage))
                audio.playParry()
                enemyBullets.removeAt(i)
            } else if (!p1Downed && d1Sq <= rHitSq) {
                damagePlayer(b.damage, null, b.x, b.y)
                enemyBullets.removeAt(i)
            } else if (isCoopActive && isCoopHost && !p2Downed) {
                val dx2 = b.x - p2X
                val dy2 = b.y - p2Y
                if (dx2 * dx2 + dy2 * dy2 <= rHitSq) {
                    damageCoopP2(b.damage)
                    enemyBullets.removeAt(i)
                }
            }
        }
    }

    private fun healPlayer(amount: Float) {
        if (healthDropsDisabledByCurse || amount <= 0f || hp >= maxHp) return
        hp = min(maxHp, hp + amount)
    }

    internal fun damagePlayer(rawAmount: Float, attackerType: EnemyType? = null, sourceX: Float = playerX, sourceY: Float = playerY) {
        if (perfectDodgeWindowTimer > 0f) {
            perfectDodgeWindowTimer = 0f
            bulletTimeTimer = BossRushManager.BULLET_TIME_DURATION_SEC
            invulnTimer = max(invulnTimer, 0.55f)
            if (isBossRushRun) bossRush.perfectDodgeCount++
            audio.playParry()
            pushTicker("تفادي مثالي! ضربة الغريزة ", 0xFF22D3EE.toInt())
            spawnParticles(playerX, playerY, 0xFF22D3EE.toInt(), 14, 260f)
            val counterTarget = findNearestEnemyTo(playerX, playerY, emptySet())
            if (counterTarget != null) {
                addParticle(Particle(counterTarget.x, counterTarget.y, 0f, 0f, 120f, 0xFF22D3EE.toInt(), 0.25f, 0.25f, isRing = true))
                damageEnemy(counterTarget, damage * 4.5f, true, 0f, 0f, "غريزة التفادي")
            }
            return
        }
        if (invulnTimer > 0f || p1Downed) return
        if (protocolSystem.tryConsumePhaseMirror()) {
            invulnTimer = max(invulnTimer, 0.45f)
            addParticle(Particle(playerX, playerY, 0f, 0f, 240f, 0xFFA855F7.toInt(), 0.35f, 0.35f, isRing = true))
            for (bi in enemyBullets.indices.reversed()) {
                val eb = enemyBullets[bi]
                if (hypot(eb.x - playerX, eb.y - playerY) <= 260f) {
                    addPickup(Pickup(eb.x, eb.y, isGold = false, value = 12))
                    enemyBullets.removeAt(bi)
                }
            }
            audio.playParry()
            return
        }
        if (attackerType != null) lastAttackerType = attackerType

        if (playerClass == HeroClass.CYBER_VANGUARD || thornsEnabled) {
            addParticle(Particle(playerX, playerY, 0f, 0f, 190f, 0xFF06B6D4.toInt(), 0.30f, 0.30f, isRing = true))
            addRipple(playerX, playerY, 220f)
            for (e in enemies) {
                if (e.isDead || e.isHijacked) continue
                val dx = e.x - playerX
                val dy = e.y - playerY
                val d = hypot(dx, dy)
                if (d in 0.1f..190f) {
                    val kb = if (e.isBoss) 0f else 320f
                    damageEnemy(e, damage * (if (thornsEnabled) 1.5f else 0.9f), false, (dx / d) * kb, (dy / d) * kb, "مصفوفة الأشواك")
                }
            }
        }

        if (shieldActive) {
            primitivesEngine.onPlayerDamageOrShield(this)
            shieldActive = false
            shieldCooldown = 12f
            invulnTimer = 0.55f
            spawnParticles(playerX, playerY, 0xFF38BDF8.toInt(), 12, 200f)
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
        val killerLabel = attackerType?.nameAr ?: lastAttackerType?.nameAr ?: "قذيفة معادية"

        // Record hit in Zero-GC 3-entry Damage Log Ring Buffer
        val logSlot = damageLog[damageLogCursor]
        logSlot.sourceLabel = killerLabel
        logSlot.damage = mitigated.toInt()
        logSlot.sourceX = sourceX
        logSlot.sourceY = sourceY
        logSlot.timeSec = elapsedRunTime
        damageLogCursor = (damageLogCursor + 1) % 3
        if (damageLogCount < 3) damageLogCount++

        // Spawn directional hit arc (0.55s fade) + floating crimson damage number
        val hitAngle = atan2(sourceY - playerY, sourceX - playerX)
        for (i in damageArcs.indices) {
            if (damageArcs[i].life <= 0f || i == damageArcs.lastIndex) {
                damageArcs[i].angle = hitAngle
                damageArcs[i].life = 0.55f
                break
            }
        }
        for (i in playerDmgTexts.indices) {
            if (playerDmgTexts[i].life <= 0f || i == playerDmgTexts.lastIndex) {
                playerDmgTexts[i].x = playerX
                playerDmgTexts[i].y = playerY - 34f
                playerDmgTexts[i].amount = mitigated.toInt()
                playerDmgTexts[i].life = 0.75f
                break
            }
        }

        // One-Shot Prevention (Shield Gate): >25% HP hit clamped to 1 HP + 0.80s i-Frames (Boss-safe)
        if (hp > maxHp * 0.25f && hp - mitigated <= 0f && shieldGateCooldown <= 0f) {
            hp = 1f
            invulnTimer = 0.80f
            shieldGateCooldown = 8.0f
            playerHitFlash = 0.14f
            damageVignetteTimer = 0.45f
            addParticle(Particle(playerX, playerY, 0f, 0f, 220f, 0xFF00E5FF.toInt(), 0.35f, 0.35f, isRing = true))
            for (ei in enemies.indices) {
                val e = enemies[ei]
                if (e.isDead || e.isBoss || e.isHijacked) continue // Boss Safety Guard
                val dx = e.x - playerX
                val dy = e.y - playerY
                val d = hypot(dx, dy)
                if (d in 0.1f..220f) {
                    e.x += (dx / d) * 110f
                    e.y += (dy / d) * 110f
                }
            }
            audio.playParry()
            pushTicker("بوابة الدرع! نجوت بأعجوبة", 0xFF00E5FF.toInt())
            return
        }

        hp -= mitigated
        primitivesEngine.onPlayerDamageOrShield(this)
        skillExecutionEngine.onDamageOrShield(this, mitigated)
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
                pushTicker("فرصة ثانية! تم إنعاش النواة", 0xFFFACC15.toInt())
                audio.playLevelUp()
            } else if (isCoopActive && isCoopHost && !p2Downed) {
                hp = 0f
                p1Downed = true
                p1ReviveProgress = 0f
                pushTicker("سقط المضيف! الشريك يستطيع إنعاشك", 0xFFFF2A4B.toInt())
            } else {
                hp = 0f
                isBossPhaseActive = false
                if (!isDemoMode && !isPvpMode && !isBossRushRun) {
                    (attackerType ?: lastAttackerType)?.let { killer ->
                        nemesisSystem.promoteKiller(killer, playerClass, NemesisSourceMode.GAME1_ARENA)
                    }
                }
                pendingGameOverUnlock = upgrades.recordRunEnd(runGold, wave, kills, isBossRushRun, bossesSlainThisRun)
                // Enter 0.90s KILL_CAM_FREEZE before Game Over overlay
                killCamTimer = 0.90f
                killCamX = sourceX
                killCamY = sourceY
                killCamSource = killerLabel
                killCamDamage = mitigated.toInt()
            }
        }
    }

    fun equipOrUpgradeCatalogWeapon(def: WeaponDef, levelsToAdd: Int = 1) {
        val all = WeaponCatalog.allWeapons
        for (i in all.indices) {
            if (all[i].id == def.id && i < catalogWeaponLevels.size) {
                catalogWeaponLevels[i] = (catalogWeaponLevels[i] + levelsToAdd).coerceAtMost(5)
                fusionSystem.recordAffinity(
                    when (def.archetype) {
                        CombatArchetype.STORM -> CoreShiftAffinity.STORM
                        CombatArchetype.VOID, CombatArchetype.PLASMA -> CoreShiftAffinity.VOID
                        CombatArchetype.KINETIC -> CoreShiftAffinity.BALLISTIC
                        CombatArchetype.PHANTOM -> CoreShiftAffinity.PHANTOM
                    }
                )
                return
            }
        }
    }

    fun triggerHyperOverdrive(duration: Float) {
        hyperOverdriveTimer = max(hyperOverdriveTimer, duration)
    }

    fun equipSkillFromCatalog(skill: SkillDef): Boolean {
        val equipped = skillExecutionEngine.equipSkill(skill)
        if (equipped) {
            fusionSystem.recordAffinity(
                when (skill.archetype) {
                    CombatArchetype.STORM -> CoreShiftAffinity.STORM
                    CombatArchetype.VOID, CombatArchetype.PLASMA -> CoreShiftAffinity.VOID
                    CombatArchetype.KINETIC -> CoreShiftAffinity.BALLISTIC
                    CombatArchetype.PHANTOM -> CoreShiftAffinity.PHANTOM
                }
            )
        }
        return equipped
    }

    fun findFirstReadyCatalogEvolution(): EvolutionDef? {
        val allW = WeaponCatalog.allWeapons
        val evos = EvolutionCatalog.allEvolutions
        for (i in evos.indices) {
            val evo = evos[i]
            val resIdx = EvolutionCatalog.evolvedWeaponIndex(evo.resultWeaponId)
            if (resIdx in evolvedWeaponLevels.indices && evolvedWeaponLevels[resIdx] > 0) continue
            var lvlA = 0
            var lvlB = 0
            for (wi in allW.indices) {
                if (wi >= catalogWeaponLevels.size) break
                if (allW[wi].id == evo.partnerAId) lvlA = catalogWeaponLevels[wi]
                if (allW[wi].id == evo.partnerBId) lvlB = catalogWeaponLevels[wi]
            }
            if (evo.kind == EvolutionKind.FUSION_SLOT_FREEING) {
                if (lvlA >= 2 && lvlB >= 2) return evo
            } else {
                if (lvlA >= 3 && skillExecutionEngine.hasSkill(evo.partnerBId)) return evo
            }
        }
        return null
    }

    fun applyCatalogEvolution(evo: EvolutionDef) {
        val allW = WeaponCatalog.allWeapons
        for (wi in allW.indices) {
            if (wi >= catalogWeaponLevels.size) break
            if (allW[wi].id == evo.partnerAId) catalogWeaponLevels[wi] = 0
            if (evo.kind == EvolutionKind.FUSION_SLOT_FREEING && allW[wi].id == evo.partnerBId) {
                catalogWeaponLevels[wi] = 0
            }
        }
        val resIdx = EvolutionCatalog.evolvedWeaponIndex(evo.resultWeaponId)
        if (resIdx in evolvedWeaponLevels.indices) {
            evolvedWeaponLevels[resIdx] = max(1, evolvedWeaponLevels[resIdx])
        }
        val aff = when (evo.archetype) {
            CombatArchetype.STORM -> CoreShiftAffinity.STORM
            CombatArchetype.VOID, CombatArchetype.PLASMA -> CoreShiftAffinity.VOID
            CombatArchetype.KINETIC -> CoreShiftAffinity.BALLISTIC
            CombatArchetype.PHANTOM -> CoreShiftAffinity.PHANTOM
        }
        // 2x Dynamic Core Shift resonance for evolved weapons
        fusionSystem.recordAffinity(aff)
        fusionSystem.recordAffinity(aff)
    }

    fun magnetizeAllPickups() {
        for (pi in pickups.indices) {
            pickups[pi].magnetized = true
        }
    }

    fun activeCatalogWeaponCount(): Int {
        var c = activeWeapons.size
        for (i in catalogWeaponLevels.indices) if (catalogWeaponLevels[i] > 0) c++
        return c
    }

    fun activeEvolvedWeaponCount(): Int {
        var c = 0
        for (i in evolvedWeaponLevels.indices) if (evolvedWeaponLevels[i] > 0) c++
        return c
    }

    private fun updatePickups(dt: Float) {
        val canOpenChestModal = killCamTimer <= 0f && coopModalType == 0
        val chestOpened = bossChestSystem.update(
            dt = dt,
            playerX = playerX,
            playerY = playerY,
            p2X = p2X,
            p2Y = p2Y,
            p2Valid = isCoopActive && isCoopHost && !p2Downed,
            playerRadius = playerRadius,
            canOpenModal = canOpenChestModal
        )
        if (chestOpened) {
            bossChests.clear()
            audio.playChest()
            val jackpot = 100 + wave * 20
            runGold += jackpot
            if (!isDemoMode) {
                upgrades.addMissionProgress(0, 0, jackpot)
                if (isCoopActive && isCoopHost) {
                    coopModalType = 2
                    coopP1Picked = false
                    coopP2Picked = false
                    coopP2PendingChoiceIds.clear()
                    coopP2PendingChoiceIds.add("SUMMON_CLONE")
                    coopP2PendingChoiceIds.add("CLASS_ULTIMATE")
                    coopP2PendingChoiceIds.add("CURSED_DEAL")
                }
                onBossChestRewardOpened?.invoke(bossChestSystem.rollFiveRewardOptions(this))
                onApexCoreOpened?.invoke(buildApexRelicOptions())
            }
        }
        for (i in bossChests.indices.reversed()) {
            val chest = bossChests[i]
            chest.pulsePhase += dt * 4f
            val d1 = hypot(playerX - chest.x, playerY - chest.y)
            val d2 = if (isCoopActive && isCoopHost && !p2Downed) hypot(p2X - chest.x, p2Y - chest.y) else Float.MAX_VALUE
            if (min(d1, d2) <= playerRadius + 34f) {
                bossChests.removeAt(i)
                audio.playChest()
                val jackpot = 100 + wave * 20
                runGold += jackpot
                if (!isDemoMode) {
                    upgrades.addMissionProgress(0, 0, jackpot)
                    if (isCoopActive && isCoopHost) {
                        coopModalType = 2
                        coopP1Picked = false
                        coopP2Picked = false
                        coopP2PendingChoiceIds.clear()
                        coopP2PendingChoiceIds.add("SUMMON_CLONE")
                        coopP2PendingChoiceIds.add("CLASS_ULTIMATE")
                        coopP2PendingChoiceIds.add("CURSED_DEAL")
                    }
                    onApexCoreOpened?.invoke(buildApexRelicOptions())
                }
                return
            }
        }

        for (i in pickups.indices.reversed()) {
            val pk = pickups[i]
            val d1 = hypot(playerX - pk.x, playerY - pk.y)
            val d2 = if (isCoopActive && isCoopHost && !p2Downed) hypot(p2X - pk.x, p2Y - pk.y) else Float.MAX_VALUE
            val targetP2 = d2 < d1
            val tx = if (targetP2) p2X else playerX
            val ty = if (targetP2) p2Y else playerY
            val dx = tx - pk.x
            val dy = ty - pk.y
            val dist = min(d1, d2)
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
                } else {
                    val gainedXp = max(1, (pk.value * xpMult).toInt())
                    xp += gainedXp
                    if (protocolSystem.onXpOrShardCollected()) {
                        pushTicker("حصاد فرط الإيقاع! وتيرة فائقة 3ث", 0xFFFACC15.toInt(), 2.2f)
                    }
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
        val cards = upgrades.rollDraftOptions(activeWeapons, multishot, ownedPassives, evolvedWeapons, banishedUpgradeIds, ownedPassiveLevels, playerClass, fusionSystem, protocolSystem)
        if (isDemoMode) {
            cards.firstOrNull()?.let { applyInRunUpgrade(it) }
            return
        }
        if (isCoopActive && isCoopHost) {
            coopModalType = 1
            coopP1Picked = false
            coopP2Picked = false
            coopP2PendingCards = upgrades.rollDraftOptions(
                p2ActiveWeapons, p2Multishot, p2OwnedPassives, p2EvolvedWeapons, emptySet(), p2OwnedPassiveLevels, p2Class
            )
            coopP2PendingChoiceIds.clear()
            for (i in coopP2PendingCards.indices) {
                coopP2PendingChoiceIds.add(coopP2PendingCards[i].id)
            }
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
        for (i in scorchDecals.indices) {
            val d = scorchDecals[i]
            if (d.active) {
                d.life -= dt
                if (d.life <= 0f) d.active = false
            }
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

    internal fun addParticle(pt: Particle) {
        if (particles.size >= MAX_PARTICLES) particles.removeAt(0)
        particles.add(pt)
    }

    private fun addRipple(x: Float, y: Float, maxR: Float) {
        if (gridRipples.size >= 10) gridRipples.removeAt(0)
        gridRipples.add(GridRipple(x, y, maxR))
    }

    fun addScorch(x: Float, y: Float, radius: Float, color: Int) {
        if (upgrades.performanceMode) return
        val slot = scorchDecals[scorchCursor]
        scorchCursor = (scorchCursor + 1) % MAX_SCORCHES
        slot.x = x
        slot.y = y
        slot.radius = radius
        slot.color = color
        slot.maxLife = 4.0f
        slot.life = 4.0f
        slot.active = true
    }

    internal fun addPickup(pk: Pickup) {
        if (!pk.isGold) {
            var xpCount = 0
            var firstXp: Pickup? = null
            var nearestXp: Pickup? = null
            var bestDistSq = 48400f // 220f * 220f
            for (i in pickups.indices) {
                val cur = pickups[i]
                if (!cur.isGold) {
                    xpCount++
                    if (firstXp == null) firstXp = cur
                    val dx = cur.x - pk.x
                    val dy = cur.y - pk.y
                    val dSq = dx * dx + dy * dy
                    if (dSq < bestDistSq) {
                        bestDistSq = dSq
                        nearestXp = cur
                    }
                }
            }
            if (xpCount >= 40) {
                val mergeTarget = nearestXp ?: firstXp
                if (mergeTarget != null) {
                    mergeTarget.value += pk.value
                    return
                }
            }
        }
        if (pickups.size >= MAX_PICKUPS) {
            pickups.removeAt(0)
        }
        pickups.add(pk)
    }

    private fun spawnParticles(x: Float, y: Float, color: Int, count: Int, maxSpeed: Float) {
        val effCount = if (upgrades.performanceMode) max(1, count / 2) else count
        for (i in 0 until effCount) {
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

    private fun updateClassMechanics(dt: Float) {
        // 1. Cyber Vanguard: Kinetic Parry & Ram (Dash reflects enemy bullets into cyan counter-shots)
        if (playerClass == HeroClass.CYBER_VANGUARD && dashActiveTimer > 0f) {
            for (i in enemyBullets.indices.reversed()) {
                val b = enemyBullets[i]
                val dx = b.x - playerX; val dy = b.y - playerY
                if (dx * dx + dy * dy <= 76f * 76f) {
                    enemyBullets.removeAt(i)
                    projectiles.add(
                        Projectile(
                            x = b.x, y = b.y, vx = -b.vx * 1.8f, vy = -b.vy * 1.8f,
                            damage = damage * 2.2f, radius = 9f, pierceLeft = 2, ricochetLeft = 1,
                            isCrit = true, color = 0xFF06B6D4.toInt(), weaponTag = "صد حركي"
                        )
                    )
                    vanguardKineticMeter = min(100f, vanguardKineticMeter + 25f)
                    if (vanguardKineticMeter >= 100f) {
                        vanguardKineticMeter = 0f
                        addParticle(Particle(playerX, playerY, 0f, 0f, 260f, 0xFF06B6D4.toInt(), 0.35f, 0.35f, isRing = true))
                        enemyBullets.clear()
                    }
                }
            }
        }
        // 2. Phantom Striker: Exploding Mint Afterimage Decoys (0.6s fuse)
        for (i in strikerDecoys.indices) {
            val d = strikerDecoys[i]
            if (d.active) {
                d.timer -= dt
                if (d.timer <= 0f) {
                    d.active = false
                    addParticle(Particle(d.x, d.y, 0f, 0f, 115f, 0xFF10B981.toInt(), 0.25f, 0.25f, isRing = true))
                    for (kIdx in enemies.indices) {
                        val e = enemies[kIdx]
                        if (!e.isDead) {
                            val edx = e.x - d.x; val edy = e.y - d.y
                            if (edx * edx + edy * edy <= 115f * 115f) {
                                damageEnemy(e, damage * 1.6f, true, 0f, 0f, "طيف الخداع")
                            }
                        }
                    }
                }
            }
        }
        // 3. Mech Artificer: Dash-through Overclock (+80% fire rate for 4.0s)
        if (playerClass == HeroClass.MECH_ARTIFICER && dashActiveTimer > 0f) {
            for (ti in 0 until 2) {
                val tx = mechTurretX(ti)
                val ty = mechTurretY(ti)
                val dx = tx - playerX; val dy = ty - playerY
                if (dx * dx + dy * dy <= 145f * 145f) {
                    mechOverclockTimer = 4.0f
                    break
                }
            }
        }
        // 4. Chrono Weaver: 1.5s ring-buffer Time Echo Ghost firing 45% delayed echoes
        if (playerClass == HeroClass.CHRONO_WEAVER) {
            chronoTrailX[chronoTrailCursor] = playerX
            chronoTrailY[chronoTrailCursor] = playerY
            val oldestIdx = (chronoTrailCursor + 1) % chronoTrailX.size
            chronoTrailCursor = oldestIdx
            chronoEchoX = chronoTrailX[oldestIdx]
            chronoEchoY = chronoTrailY[oldestIdx]
            chronoEchoFireTimer -= dt
            if (chronoEchoFireTimer <= 0f && enemies.isNotEmpty()) {
                chronoEchoFireTimer = 0.55f
                val target = findBestTarget(580f)
                if (target != null) {
                    val a = atan2(target.y - chronoEchoY, target.x - chronoEchoX)
                    projectiles.add(
                        Projectile(
                            x = chronoEchoX, y = chronoEchoY,
                            vx = cos(a) * projSpeed, vy = sin(a) * projSpeed,
                            damage = damage * 0.45f, radius = 6.5f, pierceLeft = 1, ricochetLeft = 0,
                            isCrit = false, color = 0xFFFEF08A.toInt(), weaponTag = "صدى الزمن"
                        )
                    )
                }
            }
        }
        // 5. Crimson Reaper: Soul Wisps pull & detonation on Dash
        for (i in soulWisps.indices) {
            val w = soulWisps[i]
            if (w.active) {
                w.life -= dt
                if (w.life <= 0f) { w.active = false; continue }
                if (playerClass == HeroClass.CRIMSON_REAPER && dashActiveTimer > 0f) {
                    val dx = playerX - w.x; val dy = playerY - w.y
                    if (dx * dx + dy * dy <= 280f * 280f) {
                        w.active = false
                        healPlayer(4f)
                        reaperFrenzyTimer = 3.5f
                        addParticle(Particle(w.x, w.y, 0f, 0f, 95f, 0xFFC084FC.toInt(), 0.25f, 0.25f, isRing = true))
                    }
                }
            }
        }
    }

    fun mechTurretX(idx: Int): Float = playerX + cos(droneAngle + idx * PI.toFloat()) * 115f
    fun mechTurretY(idx: Int): Float = playerY + sin(droneAngle + idx * PI.toFloat()) * 115f

    fun enrageSpeedMultiplier(e: Enemy): Float = if (e.enraged) 2.0f else 1.0f

    fun decayRecoil(recoil: Float, dt: Float, rate: Float = 6.5f): Float = max(0f, recoil - rate * dt)

    fun pushTicker(text: String, color: Int = 0xFF06B6D4.toInt(), duration: Float = 2.2f) {
        val slot = tickerQueue[tickerCursor]
        tickerCursor = (tickerCursor + 1) % MAX_TICKERS
        slot.text = text
        slot.color = color
        slot.maxLife = duration
        slot.life = duration
        slot.active = true
    }

    private fun showBanner(title: String, sub: String, color: Int, duration: Float) {
        bannerText = title
        bannerSubText = sub
        bannerColor = color
        bannerTimer = duration
    }

    private fun spawnNemesisInvader() {
        val nem = nemesisSystem.activeNemesis ?: return
        nemesisInvasionSpawned = true
        val ang = Random.nextFloat() * 2f * PI.toFloat()
        val dist = 620f
        val sx = playerX + cos(ang) * dist
        val sy = playerY + sin(ang) * dist
        val e = Enemy(
            id = nextEnemyId++,
            type = nem.enemyType,
            x = sx,
            y = sy,
            hp = nem.enemyType.baseHp * nemesisSystem.hpMultiplier(nem.rank) * (1f + wave * 0.15f),
            maxHp = nem.enemyType.baseHp * nemesisSystem.hpMultiplier(nem.rank) * (1f + wave * 0.15f),
            speed = nem.enemyType.baseSpeed * nemesisSystem.speedMultiplier(nem.rank),
            radius = nem.enemyType.radius * 1.35f
        )
        e.isNemesis = true
        e.nemesisRank = nem.rank
        e.nemesisStolenClass = nem.stolenClass
        enemies.add(e)
        pushTicker("غزو النيميسيس: ${nem.callsign} • رتبة ${nem.rank}", 0xFFFF2A4B.toInt(), 3.2f)
        audio.playNemesisInvasion()
    }

    private var pvpAutoFireTimer = 0f

    fun triggerPvpBossSkill(skillIdx: Int) {
        if (!isPvpMode || !pvpBoss.active || localPvpRole != PvpRole.BOSS) return
        if (!isCoopHost) {
            pendingClientPvpSkill = skillIdx
            coopManager?.sendPvpInput(inputX, inputY, skillIdx)
            return
        }
        executePvpBossSkill(skillIdx)
    }

    private fun executePvpBossSkill(skillIdx: Int) {
        val used = pvpBoss.triggerSkill(skillIdx, playerX, playerY) ?: return
        if (used == PvpBossSkillSlot.PATTERN_BURST) {
            val count = if (pvpBoss.enrageActiveTimer > 0f) 14 else 10
            for (k in 0 until count) {
                val a = (k.toFloat() / count) * 2f * PI.toFloat() + pvpBoss.bossAngle
                enemyBullets.add(
                    EnemyBullet(
                        pvpBoss.bossX, pvpBoss.bossY,
                        cos(a) * 340f, sin(a) * 340f,
                        16f, 10f, 3.2f, 0xFFFF2A4B.toInt()
                    )
                )
            }
            audio.playBossSiren()
        } else if (used == PvpBossSkillSlot.ENRAGE_SURGE) {
            pushTicker("ثورة غضب الزعيم!", 0xFFFF2A4B.toInt(), 2.0f)
            audio.playBossEntrance()
        }
    }

    private fun updatePvpMatch(dt: Float) {
        val cm = coopManager
        if (!isCoopHost) {
            if (localPvpRole == PvpRole.BOSS) {
                cm?.sendPvpInput(inputX, inputY, pendingClientPvpSkill)
                pendingClientPvpSkill = -1
            } else {
                cm?.sendClientInput(inputX, inputY, false)
            }
            applyPvpClientSnapshot(dt)
            return
        }

        // Check rematch request
        if (cm != null && cm.pvpRematchRequested.compareAndSet(true, false)) {
            if (cm.pvpRematchSwapRoles) {
                cm.hostPvpRole = if (cm.hostPvpRole == PvpRole.HUNTER) PvpRole.BOSS else PvpRole.HUNTER
            }
            startNewRun(
                coopHost = true,
                pvpMode = true,
                pvpBossArch = cm.selectedPvpBoss
            )
            return
        }

        if (pvpBoss.winnerRole != null) {
            cm?.sendHostPvpState(this)
            return
        }

        // 1. Hunter movement (Host if hostPvpRole==HUNTER, else Client)
        val hDx = if (localPvpRole == PvpRole.HUNTER) inputX else (cm?.remoteInputX ?: 0f)
        val hDy = if (localPvpRole == PvpRole.HUNTER) inputY else (cm?.remoteInputY ?: 0f)
        if (localPvpRole == PvpRole.BOSS && cm?.remoteDashRequested?.compareAndSet(true, false) == true && dashCooldown <= 0f) {
            dashCooldown = dashMaxCooldown
            dashActiveTimer = 0.18f
            invulnTimer = max(invulnTimer, 0.32f)
        }
        if (dashCooldown > 0f) dashCooldown = max(0f, dashCooldown - dt)
        if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)
        if (dashActiveTimer > 0f) {
            dashActiveTimer = max(0f, dashActiveTimer - dt)
            playerX += dashDirX * 820f * dt
            playerY += dashDirY * 820f * dt
        } else {
            val mag = hypot(hDx, hDy)
            if (mag > 0.05f) {
                val nx = hDx / mag; val ny = hDy / mag
                playerX += nx * moveSpeed * dt
                playerY += ny * moveSpeed * dt
                playerAngle = atan2(ny, nx)
            }
        }
        playerX = playerX.coerceIn(-1200f, 1200f)
        playerY = playerY.coerceIn(-1200f, 1200f)

        // Hunter auto-fire toward Boss
        pvpAutoFireTimer -= dt
        if (pvpAutoFireTimer <= 0f) {
            pvpAutoFireTimer = 0.26f
            val a = atan2(pvpBoss.bossY - playerY, pvpBoss.bossX - playerX)
            projectiles.add(Projectile(playerX, playerY, cos(a) * 760f, sin(a) * 760f, 42f, 9f, 1, 0, isCrit = false, isHoming = false, color = playerSkin.primaryColor))
            audio.playShoot()
        }

        // 2. Boss movement & skills
        val bDx = if (localPvpRole == PvpRole.BOSS) inputX else (cm?.remoteInputX ?: 0f)
        val bDy = if (localPvpRole == PvpRole.BOSS) inputY else (cm?.remoteInputY ?: 0f)
        if (localPvpRole == PvpRole.HUNTER && cm != null && cm.remotePvpSkillRequested >= 0) {
            val sk = cm.remotePvpSkillRequested
            cm.remotePvpSkillRequested = -1
            executePvpBossSkill(sk)
        }
        val laserFired = pvpBoss.update(dt, bDx, bDy)
        if (laserFired) {
            val lx = cos(pvpBoss.telegraphAngle)
            val ly = sin(pvpBoss.telegraphAngle)
            val rx = playerX - pvpBoss.bossX
            val ry = playerY - pvpBoss.bossY
            val proj = rx * lx + ry * ly
            val perp = kotlin.math.abs(rx * ly - ry * lx)
            if (proj > 0f && perp <= playerRadius + 24f) {
                damagePlayer(32f)
            }
            audio.playRailgun()
        }

        // Boss contact / charge damage
        if (hypot(playerX - pvpBoss.bossX, playerY - pvpBoss.bossY) <= playerRadius + pvpBoss.bossRadius * 0.85f) {
            damagePlayer(if (pvpBoss.chargeTimer > 0f) 34f else 22f)
        }

        // 3. Projectiles & EnemyBullets update
        for (i in projectiles.indices.reversed()) {
            val p = projectiles[i]
            p.x += p.vx * dt; p.y += p.vy * dt; p.life -= dt
            if (p.life <= 0f) { projectiles.removeAt(i); continue }
            if (hypot(p.x - pvpBoss.bossX, p.y - pvpBoss.bossY) <= pvpBoss.bossRadius + p.radius) {
                pvpBoss.bossHp = max(0f, pvpBoss.bossHp - p.damage)
                projectiles.removeAt(i)
                audio.playHit()
            }
        }
        for (i in enemyBullets.indices.reversed()) {
            val b = enemyBullets[i]
            b.x += b.vx * dt; b.y += b.vy * dt; b.life -= dt
            if (b.life <= 0f) { enemyBullets.removeAt(i); continue }
            if (hypot(b.x - playerX, b.y - playerY) <= playerRadius + b.radius) {
                damagePlayer(b.damage)
                enemyBullets.removeAt(i)
            }
        }

        if (pvpBoss.bossHp <= 0f) {
            pvpBoss.winnerRole = PvpRole.HUNTER
        } else if (hp <= 0f) {
            pvpBoss.winnerRole = PvpRole.BOSS
        }

        camX = if (localPvpRole == PvpRole.BOSS) pvpBoss.bossX else playerX
        camY = if (localPvpRole == PvpRole.BOSS) pvpBoss.bossY else playerY
        cm?.sendHostPvpState(this)
    }

    private fun applyPvpClientSnapshot(dt: Float) {
        val raw = coopManager?.latestPvpStatePacket ?: return
        val p = raw.removePrefix("PVP_ST|").split("|")
        if (p.size < 25) return
        val lerpT = (1f - kotlin.math.exp(-16f * dt)).coerceIn(0.15f, 1f)
        playerX += ((p[0].toFloatOrNull() ?: playerX) - playerX) * lerpT
        playerY += ((p[1].toFloatOrNull() ?: playerY) - playerY) * lerpT
        playerAngle = p[2].toFloatOrNull() ?: playerAngle
        hp = p[3].toFloatOrNull() ?: hp
        maxHp = p[4].toFloatOrNull() ?: maxHp
        playerClass = HeroClass.entries.getOrNull(p[6].toIntOrNull() ?: 0) ?: playerClass
        playerSkin = ShipSkin.entries.getOrNull(p[7].toIntOrNull() ?: 0) ?: playerSkin

        pvpBoss.bossX += ((p[8].toFloatOrNull() ?: pvpBoss.bossX) - pvpBoss.bossX) * lerpT
        pvpBoss.bossY += ((p[9].toFloatOrNull() ?: pvpBoss.bossY) - pvpBoss.bossY) * lerpT
        pvpBoss.bossAngle = p[10].toFloatOrNull() ?: pvpBoss.bossAngle
        pvpBoss.bossHp = p[11].toFloatOrNull() ?: pvpBoss.bossHp
        pvpBoss.bossMaxHp = p[12].toFloatOrNull() ?: pvpBoss.bossMaxHp
        pvpBoss.bossEnergy = p[13].toFloatOrNull() ?: pvpBoss.bossEnergy
        pvpBoss.bossArchetype = BossArchetype.entries.getOrNull(p[14].toIntOrNull() ?: 0) ?: pvpBoss.bossArchetype
        pvpBoss.telegraphTimer = p[15].toFloatOrNull() ?: 0f
        pvpBoss.telegraphAngle = p[16].toFloatOrNull() ?: 0f
        pvpBoss.chargeTimer = p[17].toFloatOrNull() ?: 0f
        pvpBoss.enrageActiveTimer = p[18].toFloatOrNull() ?: 0f
        pvpBoss.matchElapsed = p[19].toFloatOrNull() ?: 0f
        val winOrd = p[20].toIntOrNull() ?: -1
        pvpBoss.winnerRole = if (winOrd >= 0) PvpRole.entries.getOrNull(winOrd) else null
        for (i in 0 until 4) {
            pvpBoss.skillCooldowns[i] = p[21 + i].toFloatOrNull() ?: 0f
        }
        camX = if (localPvpRole == PvpRole.BOSS) pvpBoss.bossX else playerX
        camY = if (localPvpRole == PvpRole.BOSS) pvpBoss.bossY else playerY
    }

    fun triggerSupportSkill(): Boolean {
        val sm = supportManager
        val triggered = when (sm.equippedSupport) {
            TacticalSupportType.AI_PHANTOM -> {
                if (!sm.phantomActive && sm.phantomRebootTimer <= 0f) {
                    sm.phantomActive = true
                    sm.phantomHp = sm.phantomMaxHp
                    sm.phantomX = playerX + 85f
                    sm.phantomY = playerY
                    sm.phantomGlitchTimer = 0.45f
                    true
                } else if (sm.phantomActive) {
                    sm.phantomWarpFlash = 0.28f
                    sm.phantomX = playerX - cos(playerAngle) * 140f
                    sm.phantomY = playerY - sin(playerAngle) * 140f
                    audio.playDash()
                    true
                } else {
                    false
                }
            }
            TacticalSupportType.NEURAL_HIJACK -> {
                if (sm.hijackCooldown > 0f) false
                else {
                    var openSlots = TacticalSupportManager.HIJACK_MAX_SLOTS - sm.activeHijackCount()
                    if (openSlots <= 0) false
                    else {
                        var hijackedNow = 0
                        for (i in enemies.indices) {
                            if (openSlots <= 0) break
                            val e = enemies[i]
                            if (!sm.isHijackEligible(e)) continue
                            if (hypot(e.x - playerX, e.y - playerY) <= 460f) {
                                for (s in sm.hijackedEnemyIds.indices) {
                                    if (sm.hijackedEnemyIds[s] == -1) {
                                        sm.hijackedEnemyIds[s] = e.id
                                        e.isHijacked = true
                                        e.hijackTauntTimer = TacticalSupportManager.HIJACK_TAUNT_DURATION
                                        e.hijackDurationTimer = 10.0f
                                        e.hijackAttackCooldown = 0f
                                        openSlots--
                                        hijackedNow++
                                        break
                                    }
                                }
                            }
                        }
                        if (hijackedNow == 0) false
                        else {
                            sm.hijackCooldown = TacticalSupportManager.HIJACK_TAUNT_DURATION * 7f
                            sm.hijackRingTimer = 0.45f
                            sm.hijackRingX = playerX
                            sm.hijackRingY = playerY
                            audio.playHijackPulse()
                            pushTicker("اختراق عصبي: ${sm.activeHijackCount()}/3", 0xFF00FF9C.toInt())
                            true
                        }
                    }
                }
            }
            TacticalSupportType.HERO_SUMMON -> {
                if (sm.summonCooldown > 0f || sm.summonActive || sm.summonDropLockTimer > 0f) false
                else {
                    sm.summonCooldown = TacticalSupportManager.SUMMON_COOLDOWN
                    sm.summonDropLockTimer = TacticalSupportManager.SUMMON_DROP_LOCK_SEC
                    sm.summonDropX = playerX + 115f
                    sm.summonDropY = playerY
                    sm.summonClass = sm.pickAlternateHeroClass(playerClass, upgrades)
                    true
                }
            }
        }
        if (triggered && protocolSystem.has(TacticalProtocol.SYNERGY_OVERDRIVE)) {
            for (k in 0 until 12) {
                val a = (2f * PI.toFloat() / 12f) * k
                projectiles.add(
                    Projectile(
                        x = playerX, y = playerY,
                        vx = cos(a) * 760f, vy = sin(a) * 760f,
                        damage = damage * 1.6f, radius = 8f,
                        pierceLeft = 2, ricochetLeft = 0,
                        isCrit = true, color = 0xFF00FF9C.toInt(),
                        weaponTag = "تآزر تكتيكي"
                    )
                )
            }
            addParticle(Particle(playerX, playerY, 0f, 0f, 220f, 0xFF00FF9C.toInt(), 0.35f, 0.35f, isRing = true))
        }
        return triggered
    }

    private fun updateProtocolAndFusionCombat(dt: Float) {
        protocolSystem.updateTimers(dt, enemies)

        // Update & detonate Corpse Proximity Mines
        for (i in protocolSystem.corpseMines.indices) {
            val m = protocolSystem.corpseMines[i]
            if (!m.active) continue
            if (m.armTimer > 0f) {
                m.armTimer -= dt
                continue
            }
            var detonate = false
            for (ei in enemies.indices) {
                val e = enemies[ei]
                if (!e.isDead && !e.isHijacked && hypot(e.x - m.x, e.y - m.y) <= 72f + e.radius) {
                    detonate = true
                    break
                }
            }
            if (detonate) {
                m.active = false
                addParticle(Particle(m.x, m.y, 0f, 0f, 130f, 0xFF00FF9C.toInt(), 0.28f, 0.28f, isRing = true))
                for (ei in enemies.indices) {
                    val e = enemies[ei]
                    if (!e.isDead && !e.isHijacked && hypot(e.x - m.x, e.y - m.y) <= 130f + e.radius) {
                        damageEnemy(e, m.damage, false, 0f, 0f, "ألغام الجثث")
                    }
                }
            }
        }

        // Fire active Slot-Freeing Hybrid Fusions
        if (fusionSystem.activeFusions.isEmpty()) return
        val tempoMult = if (protocolSystem.hyperTempoTimer > 0f) 1.85f else 1f
        fusionCooldown -= dt * tempoMult
        if (fusionCooldown > 0f) return
        fusionCooldown = 0.65f

        val tgt = findNearestEnemyTo(playerX, playerY, emptySet()) ?: return
        val baseA = atan2(tgt.y - playerY, tgt.x - playerX)
        for (fus in fusionSystem.activeFusions) {
            when (fus) {
                WeaponFusion.MAGNETAR_TEMPEST -> {
                    tgt.armorMeltTimer = 3.0f
                    tgt.armorMeltDps = damage * 0.65f
                    tgt.stunTimer = max(tgt.stunTimer, 0.35f)
                    lightningArcs.add(LightningArc.twoPoint(playerX, playerY, tgt.x, tgt.y, color = fus.color))
                    damageEnemy(tgt, damage * 2.4f, true, 0f, 0f, fus.nameAr)
                }
                WeaponFusion.CRYO_CLUSTER_BARRAGE -> {
                    for (k in -1..1) {
                        val a = baseA + k * 0.25f
                        projectiles.add(Projectile(playerX, playerY, cos(a) * 680f, sin(a) * 680f, damage * 1.9f, 10f, 2, 0, true, isHoming = true, color = fus.color, weaponTag = fus.nameAr))
                    }
                    tgt.slowTimer = max(tgt.slowTimer, 2.5f)
                }
                WeaponFusion.TESLA_CHAKRAM -> {
                    for (k in 0 until 2) {
                        val a = baseA + k * 3.14159f
                        projectiles.add(Projectile(playerX, playerY, cos(a) * 620f, sin(a) * 620f, damage * 2.1f, 12f, 4, 1, true, color = fus.color, weaponTag = fus.nameAr))
                    }
                }
                WeaponFusion.NOVA_BREACHER -> {
                    addParticle(Particle(playerX, playerY, 0f, 0f, 240f, fus.color, 0.30f, 0.30f, isRing = true))
                    for (ei in enemies.indices) {
                        val e = enemies[ei]
                        if (!e.isDead && !e.isHijacked && hypot(e.x - playerX, e.y - playerY) <= 240f) {
                            damageEnemy(e, damage * 2.2f, true, 0f, 0f, fus.nameAr)
                        }
                    }
                }
                WeaponFusion.ORBITAL_HYPER_STRIKE -> {
                    addParticle(Particle(tgt.x, tgt.y, 0f, 0f, 135f, fus.color, 0.32f, 0.32f, isRing = true))
                    damageEnemy(tgt, damage * 3.2f, true, 0f, 0f, fus.nameAr)
                }
                WeaponFusion.PRISM_SATELLITE_ARRAY -> {
                    for (k in 0 until 3) {
                        val a = elapsedRunTime * 2.5f + k * 2.094f
                        val sx = playerX + cos(a) * 110f
                        val sy = playerY + sin(a) * 110f
                        val sa = atan2(tgt.y - sy, tgt.x - sx)
                        projectiles.add(Projectile(sx, sy, cos(sa) * 780f, sin(sa) * 780f, damage * 1.4f, 7f, 2, 0, false, life = 1.8f, color = fus.color, weaponTag = fus.nameAr))
                    }
                }
            }
        }
    }

    private fun updateTacticalSupport(dt: Float) {
        val sm = supportManager
        if (sm.hijackCooldown > 0f) sm.hijackCooldown = max(0f, sm.hijackCooldown - dt)
        if (sm.hijackRingTimer > 0f) sm.hijackRingTimer = max(0f, sm.hijackRingTimer - dt)
        if (sm.summonCooldown > 0f) sm.summonCooldown = max(0f, sm.summonCooldown - dt)
        if (sm.phantomWarpFlash > 0f) sm.phantomWarpFlash = max(0f, sm.phantomWarpFlash - dt)
        if (sm.phantomGlitchTimer > 0f) sm.phantomGlitchTimer = max(0f, sm.phantomGlitchTimer - dt)
        if (sm.summonWarpOutTimer > 0f) sm.summonWarpOutTimer = max(0f, sm.summonWarpOutTimer - dt)

        // 1. Tethered AI Phantom (5-state anti-jitter tactical AI)
        if (sm.equippedSupport == TacticalSupportType.AI_PHANTOM) {
            if (sm.phantomActive) {
                val playerHpRatio = if (maxHp > 0f) hp / maxHp else 1f
                val priorityTarget = sm.updatePhantomAi(
                    dt = dt,
                    playerX = playerX,
                    playerY = playerY,
                    playerAngle = playerAngle,
                    playerHpRatio = playerHpRatio,
                    enemies = enemies,
                    enemyBullets = enemyBullets
                )
                if (sm.phantomState == PhantomAiState.EMERGENCY_PEEL && sm.phantomPeelFlash >= 0.28f) {
                    spawnParticles(sm.phantomX, sm.phantomY, 0xFF00E5FF.toInt(), 12, 220f)
                }

                sm.phantomFireCooldown -= dt
                if (sm.phantomFireCooldown <= 0f && priorityTarget != null) {
                    val startWep = upgrades.selectedStartWeapon
                    val isBurstFan = startWep == MysteryWeapon.KINETIC_SHOTGUN || startWep == MysteryWeapon.SHURIKEN_FAN || startWep == MysteryWeapon.TWIN_DAGGERS
                    val isHoming = startWep == MysteryWeapon.ARCANE_MISSILES || startWep == MysteryWeapon.SWARM_MISSILES || startWep == MysteryWeapon.STRIKER_SWARM_MISSILES
                    val isHeavyPierce = startWep == MysteryWeapon.RAIL_SNIPER || startWep == MysteryWeapon.ION_LANCE || startWep == MysteryWeapon.PLASMA_BROADSWORD
                    sm.phantomFireCooldown = max(0.22f, (if (isHeavyPierce) 0.55f else 0.42f) - sm.phantomTier * 0.06f)
                    val a = atan2(priorityTarget.y - sm.phantomY, priorityTarget.x - sm.phantomX)
                    sm.phantomAngle = a
                    val cappedDmg = sm.phantomDamageCap(damage)
                    val count = if (isBurstFan) 3 else 1
                    for (k in 0 until count) {
                        val spread = if (count == 3) (k - 1) * 0.16f else 0f
                        val sa = a + spread
                        val perBoltDmg = if (count == 3) cappedDmg * 0.45f else cappedDmg
                        projectiles.add(
                            Projectile(
                                x = sm.phantomX, y = sm.phantomY,
                                vx = cos(sa) * (if (isHeavyPierce) 860f else 680f),
                                vy = sin(sa) * (if (isHeavyPierce) 860f else 680f),
                                damage = perBoltDmg, radius = if (isHeavyPierce) 8.5f else 6.5f,
                                pierceLeft = if (isHeavyPierce) 3 else 1, ricochetLeft = 0,
                                isCrit = false, color = 0xFF00E5FF.toInt(),
                                isHoming = isHoming,
                                weaponTag = "الطيف الذكي"
                            )
                        )
                    }
                }

                // Phantom bullet hit & melee enemy contact damage + 0.35s i-Frames
                for (i in enemyBullets.indices.reversed()) {
                    val b = enemyBullets[i]
                    if (hypot(b.x - sm.phantomX, b.y - sm.phantomY) <= 22f + b.radius) {
                        if (sm.phantomInvulnTimer <= 0f) {
                            sm.phantomHp -= b.damage
                            sm.phantomInvulnTimer = 0.35f
                        }
                        enemyBullets.removeAt(i)
                        if (sm.phantomHp <= 0f) {
                            sm.phantomHp = 0f
                            sm.phantomActive = false
                            sm.phantomRebootTimer = TacticalSupportManager.PHANTOM_REBOOT_CD
                            spawnParticles(sm.phantomX, sm.phantomY, 0xFF00E5FF.toInt(), 14, 210f)
                            break
                        }
                    }
                }
                if (sm.phantomActive && sm.phantomInvulnTimer <= 0f) {
                    for (ei in enemies.indices) {
                        val e = enemies[ei]
                        if (e.isDead || e.isHijacked) continue
                        val pdx = e.x - sm.phantomX
                        val pdy = e.y - sm.phantomY
                        val pr = 22f + e.radius * 0.85f
                        if (pdx * pdx + pdy * pdy <= pr * pr) {
                            sm.phantomHp -= if (e.isBoss) 26f else 14f
                            sm.phantomInvulnTimer = 0.35f
                            if (sm.phantomHp <= 0f) {
                                sm.phantomHp = 0f
                                sm.phantomActive = false
                                sm.phantomRebootTimer = TacticalSupportManager.PHANTOM_REBOOT_CD
                                spawnParticles(sm.phantomX, sm.phantomY, 0xFF00E5FF.toInt(), 14, 210f)
                            }
                            break
                        }
                    }
                }
            } else if (sm.phantomRebootTimer > 0f) {
                sm.phantomRebootTimer -= dt
                if (sm.phantomRebootTimer <= 0f) {
                    sm.phantomRebootTimer = 0f
                    sm.phantomActive = true
                    sm.phantomHp = sm.phantomMaxHp
                    sm.phantomX = playerX + 85f
                    sm.phantomY = playerY
                    sm.phantomGlitchTimer = 0.45f
                }
            }
        }

        // 2. Neural Hijack Taunt timer & cleanup
        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.isHijacked && e.hijackTauntTimer > 0f) {
                e.hijackTauntTimer = max(0f, e.hijackTauntTimer - dt)
            }
        }

        // 3. Vanguard Drop-In (3-Act Sequence)
        if (sm.summonDropLockTimer > 0f) {
            sm.summonDropLockTimer -= dt
            if (sm.summonDropLockTimer <= 0f) {
                sm.summonDropLockTimer = 0f
                sm.summonActive = true
                sm.summonTimer = TacticalSupportManager.SUMMON_COMBAT_DURATION
                sm.summonMidBurstDone = false
                sm.summonX = sm.summonDropX
                sm.summonY = sm.summonDropY
                sm.summonFireCooldown = 0.15f
                hitStopTimer = 0.030f
                shakeIntensity = max(shakeIntensity, 10f)
                addParticle(Particle(sm.summonX, sm.summonY, 0f, 0f, 240f, 0xFF00E5FF.toInt(), 0.35f, 0.35f, isRing = true))
                for (i in enemyBullets.indices.reversed()) {
                    val b = enemyBullets[i]
                    if (hypot(b.x - sm.summonX, b.y - sm.summonY) <= 240f) enemyBullets.removeAt(i)
                }
                for (i in enemies.indices) {
                    val e = enemies[i]
                    if (!e.isDead && !e.isHijacked) {
                        val dx = e.x - sm.summonX; val dy = e.y - sm.summonY
                        val d = hypot(dx, dy)
                        if (d in 0.1f..240f) {
                            damageEnemy(e, damage * 2.8f, true, (dx / d) * 320f, (dy / d) * 320f, "إنزال الطليعة")
                        }
                    }
                }
                audio.playDropPodSlam()
                pushTicker("تعزيزات: ${sm.summonClass.nameAr}", 0xFFFACC15.toInt(), 2.4f)
            }
        } else if (sm.summonActive) {
            sm.summonTimer -= dt
            val target = findNearestEnemyTo(sm.summonX, sm.summonY, emptySet())
            if (target != null) {
                val a = atan2(target.y - sm.summonY, target.x - sm.summonX)
                sm.summonAngle = a
                val d = hypot(target.x - sm.summonX, target.y - sm.summonY)
                if (d > 160f) {
                    sm.summonX += cos(a) * 260f * dt
                    sm.summonY += sin(a) * 260f * dt
                }
                sm.summonFireCooldown -= dt
                if (sm.summonFireCooldown <= 0f) {
                    sm.summonFireCooldown = 0.28f
                    projectiles.add(
                        Projectile(
                            x = sm.summonX, y = sm.summonY,
                            vx = cos(a) * 740f, vy = sin(a) * 740f,
                            damage = damage * 1.15f, radius = 8f,
                            pierceLeft = 2, ricochetLeft = 0,
                            isCrit = false, color = sm.summonClass.accentColor,
                            weaponTag = "إنزال الطليعة"
                        )
                    )
                }
            }
            if (!sm.summonMidBurstDone && sm.summonTimer <= TacticalSupportManager.SUMMON_MID_BURST_TIME) {
                sm.summonMidBurstDone = true
                addParticle(Particle(sm.summonX, sm.summonY, 0f, 0f, 260f, sm.summonClass.accentColor, 0.35f, 0.35f, isRing = true))
                for (i in enemies.indices) {
                    val e = enemies[i]
                    if (!e.isDead && !e.isHijacked && hypot(e.x - sm.summonX, e.y - sm.summonY) <= 260f) {
                        damageEnemy(e, damage * 3.2f, true, 0f, 0f, "إنزال الطليعة")
                    }
                }
                audio.playNova()
            }
            if (sm.summonTimer <= 0f) {
                sm.summonActive = false
                sm.summonWarpOutTimer = 0.35f
            }
        }
    }

    private fun updateCinematicWeapons(dt: Float, effDmg: Float) {
        // Decay Armor Melt DoT & timers
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.isDead && e.armorMeltTimer > 0f) {
                e.armorMeltTimer = max(0f, e.armorMeltTimer - dt)
                e.hp -= e.armorMeltDps * dt
                if (e.hp <= 0f) {
                    e.isDead = true
                    pendingEnemyKills.add(e)
                    pendingKillCrit.add(false)
                }
            }
        }

        // 1. Plasma / Voidfire Torrent (PLASMA_TORRENT / VOIDFIRE_TORRENT)
        val plasmaLvl = max(activeWeapons[MysteryWeapon.PLASMA_TORRENT] ?: 0, activeWeapons[MysteryWeapon.VOIDFIRE_TORRENT] ?: 0)
        val plasmaEvo = evolvedWeapons.contains(WeaponEvolution.VANGUARD_SUPERNOVA_TORRENT) || evolvedWeapons.contains(WeaponEvolution.REAPER_SUPERNOVA_TORRENT)
        if (plasmaLvl > 0 || plasmaEvo) {
            val pColor = if (playerClass == HeroClass.CRIMSON_REAPER) 0xFFC832FF.toInt() else 0xFF00E5FF.toInt()
            plasmaTickTimer -= dt
            if (plasmaTickTimer <= 0f) {
                plasmaTickTimer = if (plasmaEvo) 0.08f else 0.12f
                val emberCount = if (upgrades.performanceMode) 1 else if (plasmaEvo) 4 else 2
                for (k in 0 until emberCount) {
                    val spread = (Random.nextFloat() - 0.5f) * 0.72f
                    val a = playerAngle + spread
                    val spd = 420f + Random.nextFloat() * 140f
                    spawnPlasmaEmber(playerX + cos(a) * 20f, playerY + sin(a) * 20f, cos(a) * spd, sin(a) * spd, if (plasmaEvo) 14f else 10f, pColor)
                }
                val coneRange = if (plasmaEvo) 380f else 310f
                for (i in enemies.indices) {
                    val e = enemies[i]
                    if (e.isDead || e.isHijacked) continue
                    val dx = e.x - playerX; val dy = e.y - playerY
                    val d = hypot(dx, dy)
                    if (d <= coneRange + e.radius) {
                        var diff = atan2(dy, dx) - playerAngle
                        while (diff > PI) diff -= (2f * PI).toFloat()
                        while (diff < -PI) diff += (2f * PI).toFloat()
                        if (kotlin.math.abs(diff) <= 0.60f) {
                            e.armorMeltTimer = 3.0f
                            e.armorMeltDps = effDmg * (0.35f + plasmaLvl * 0.08f)
                            damageEnemy(e, effDmg * (0.45f + plasmaLvl * 0.12f), plasmaEvo, 0f, 0f, "سيل البلازما")
                        }
                    }
                }
                if (Random.nextFloat() < 0.35f) audio.playPlasmaRoar()
            }
        }
        for (i in plasmaEmbers.indices) {
            val pe = plasmaEmbers[i]
            if (!pe.active) continue
            pe.life -= dt
            if (pe.life <= 0f) { pe.active = false; continue }
            pe.x += pe.vx * dt
            pe.y += pe.vy * dt
        }

        // 2. Arc Storm (ARC_STORM / CHRONO_ARC_STORM) + Lv5 Tempest Matrix Pylons
        if (arcLightningTimer > 0f) arcLightningTimer = max(0f, arcLightningTimer - dt)
        val arcLvl = max(activeWeapons[MysteryWeapon.ARC_STORM] ?: 0, activeWeapons[MysteryWeapon.CHRONO_ARC_STORM] ?: 0)
        val arcEvo = evolvedWeapons.contains(WeaponEvolution.ARCANIST_TEMPEST_MATRIX) || evolvedWeapons.contains(WeaponEvolution.CHRONO_TEMPEST_MATRIX)
        if (arcLvl > 0 || arcEvo) {
            arcStormCooldown -= dt
            if (arcStormCooldown <= 0f && enemies.isNotEmpty()) {
                arcStormCooldown = max(0.55f, 1.35f - arcLvl * 0.12f)
                val first = findBestTarget(580f)
                if (first != null) {
                    val maxChains = if (arcEvo) 6 else min(6, 3 + arcLvl)
                    var vIdx = 0
                    var prevX = playerX
                    var prevY = playerY
                    var cur: Enemy? = first
                    var hits = 0
                    val arcCol = if (playerClass == HeroClass.CHRONO_WEAVER) 0xFF818CF8.toInt() else 0xFF00E5FF.toInt()
                    arcLightningColor = arcCol
                    while (cur != null && hits < maxChains && vIdx + 8 <= arcLightningVerts.size) {
                        val midX = (prevX + cur.x) * 0.5f + (Random.nextFloat() - 0.5f) * 38f
                        val midY = (prevY + cur.y) * 0.5f + (Random.nextFloat() - 0.5f) * 38f
                        arcLightningVerts[vIdx++] = prevX; arcLightningVerts[vIdx++] = prevY
                        arcLightningVerts[vIdx++] = midX; arcLightningVerts[vIdx++] = midY
                        arcLightningVerts[vIdx++] = midX; arcLightningVerts[vIdx++] = midY
                        arcLightningVerts[vIdx++] = cur.x; arcLightningVerts[vIdx++] = cur.y

                        cur.stunTimer = max(cur.stunTimer, 0.15f)
                        damageEnemy(cur, effDmg * (1.1f + arcLvl * 0.25f), arcEvo, 0f, 0f, "عاصفة القوس")
                        prevX = cur.x; prevY = cur.y
                        hits++
                        var nextEnemy: Enemy? = null
                        var bestD = 260f
                        for (ei in enemies.indices) {
                            val cand = enemies[ei]
                            if (!cand.isDead && !cand.isHijacked && cand.id != cur.id) {
                                val d = hypot(cand.x - prevX, cand.y - prevY)
                                if (d < bestD) { bestD = d; nextEnemy = cand }
                            }
                        }
                        cur = nextEnemy
                    }
                    arcLightningVertCount = vIdx
                    arcLightningTimer = 0.16f
                    audio.playArcCrack()
                    arcStormCastCounter++
                    if (arcEvo && arcStormCastCounter % 3 == 0) {
                        plantArcPylon(first.x, first.y, effDmg * 1.2f, arcCol)
                    }
                }
            }
        }
        for (i in arcPylons.indices) {
            val py = arcPylons[i]
            if (!py.active) continue
            py.life -= dt
            if (py.life <= 0f) { py.active = false; continue }
            py.tickTimer -= dt
            if (py.tickTimer <= 0f) {
                py.tickTimer = 0.35f
                for (ei in enemies.indices) {
                    val e = enemies[ei]
                    if (!e.isDead && !e.isHijacked && hypot(e.x - py.x, e.y - py.y) <= 210f) {
                        e.stunTimer = max(e.stunTimer, 0.15f)
                        damageEnemy(e, py.damage, false, 0f, 0f, "مصفوفة العاصفة")
                    }
                }
            }
        }

        // 3. Swarm Micro-Missiles (SWARM_MISSILES / STRIKER_SWARM_MISSILES) + Lv5 Macross Salvo
        val swarmLvl = max(activeWeapons[MysteryWeapon.SWARM_MISSILES] ?: 0, activeWeapons[MysteryWeapon.STRIKER_SWARM_MISSILES] ?: 0)
        val swarmEvo = evolvedWeapons.contains(WeaponEvolution.MECH_MACROSS_SALVO) || evolvedWeapons.contains(WeaponEvolution.STRIKER_MACROSS_SALVO)
        if (swarmLvl > 0 || swarmEvo) {
            swarmCooldown -= dt
            if (swarmCooldown <= 0f && enemies.isNotEmpty()) {
                swarmCooldown = if (swarmEvo) 1.35f else max(1.45f, 2.2f - swarmLvl * 0.14f)
                val count = if (swarmEvo) 12 else min(8, 5 + swarmLvl)
                var bossOnly: Enemy? = null
                var activeCount = 0
                for (ei in enemies.indices) {
                    val e = enemies[ei]
                    if (!e.isDead && !e.isHijacked) {
                        activeCount++
                        if (e.isBoss) bossOnly = e
                    }
                }
                val soloBoss = if (activeCount == 1 && bossOnly != null) bossOnly else null
                var searchStart = 0
                for (m in 0 until count) {
                    val fanA = playerAngle + PI.toFloat() + ((m.toFloat() / max(1, count - 1)) - 0.5f) * 2.1f
                    var tgtId = -1
                    if (soloBoss != null) {
                        tgtId = soloBoss.id
                    } else if (enemies.isNotEmpty()) {
                        for (step in enemies.indices) {
                            val cand = enemies[(searchStart + step) % enemies.size]
                            if (!cand.isDead && !cand.isHijacked) {
                                tgtId = cand.id
                                searchStart = (searchStart + step + 1) % enemies.size
                                break
                            }
                        }
                    }
                    spawnSwarmMissile(playerX, playerY, fanA, tgtId, effDmg * (0.75f + swarmLvl * 0.18f), swarmEvo)
                }
                audio.playMissileSalvo()
            }
        }
        for (i in swarmMissiles.indices) {
            val sm = swarmMissiles[i]
            if (!sm.active) continue
            sm.life -= dt
            if (sm.life <= 0f) { sm.active = false; continue }
            for (c in 5 downTo 1) {
                sm.contrailX[c] = sm.contrailX[c - 1]
                sm.contrailY[c] = sm.contrailY[c - 1]
            }
            sm.contrailX[0] = sm.x; sm.contrailY[0] = sm.y

            if (sm.stageTimer > 0f) {
                sm.stageTimer -= dt
                sm.x += cos(sm.angle) * 260f * dt
                sm.y += sin(sm.angle) * 260f * dt
            } else {
                var target: Enemy? = null
                for (ei in enemies.indices) {
                    val e = enemies[ei]
                    if (!e.isDead && e.id == sm.targetId) { target = e; break }
                }
                if (target == null) target = findNearestEnemyTo(sm.x, sm.y, emptySet())
                if (target != null) {
                    sm.angle = atan2(target.y - sm.y, target.x - sm.x)
                    val spd = if (sm.isEvolved) 820f else 680f
                    sm.x += cos(sm.angle) * spd * dt
                    sm.y += sin(sm.angle) * spd * dt
                    if (hypot(target.x - sm.x, target.y - sm.y) <= target.radius + 16f) {
                        sm.active = false
                        damageEnemy(target, sm.damage, sm.isEvolved, 0f, 0f, if (sm.isEvolved) "وابل ماكروس" else "صواريخ السرب")
                        addParticle(Particle(sm.x, sm.y, 0f, 0f, if (sm.isEvolved) 68f else 42f, sm.color, 0.22f, 0.22f, isRing = true))
                        if (sm.isEvolved && target.isBoss) shakeIntensity = max(shakeIntensity, 4.5f)
                    }
                } else {
                    sm.x += cos(sm.angle) * 620f * dt
                    sm.y += sin(sm.angle) * 620f * dt
                }
            }
        }
    }

    private fun spawnPlasmaEmber(x: Float, y: Float, vx: Float, vy: Float, size: Float, color: Int) {
        for (i in plasmaEmbers.indices) {
            val pe = plasmaEmbers[i]
            if (!pe.active) {
                pe.x = x; pe.y = y; pe.vx = vx; pe.vy = vy
                pe.size = size; pe.color = color; pe.life = 0.38f; pe.maxLife = 0.38f; pe.active = true
                return
            }
        }
    }

    private fun spawnSwarmMissile(x: Float, y: Float, angle: Float, targetId: Int, damage: Float, isEvolved: Boolean) {
        for (i in swarmMissiles.indices) {
            val sm = swarmMissiles[i]
            if (!sm.active) {
                sm.x = x; sm.y = y; sm.angle = angle; sm.stageTimer = 0.35f
                sm.targetId = targetId; sm.damage = damage; sm.isEvolved = isEvolved
                sm.color = if (isEvolved) 0xFFFACC15.toInt() else 0xFF00E5FF.toInt()
                sm.life = 2.6f; sm.active = true
                for (c in sm.contrailX.indices) { sm.contrailX[c] = x; sm.contrailY[c] = y }
                return
            }
        }
    }

    private fun plantArcPylon(x: Float, y: Float, damage: Float, color: Int) {
        for (i in arcPylons.indices) {
            val py = arcPylons[i]
            if (!py.active) {
                py.x = x; py.y = y; py.life = 3.0f; py.tickTimer = 0.1f; py.damage = damage; py.color = color; py.active = true
                return
            }
        }
    }
}
