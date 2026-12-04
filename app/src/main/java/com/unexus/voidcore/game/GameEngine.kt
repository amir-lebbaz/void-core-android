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
    val goldChance: Float
) {
    SWARMER(0xFFEF4444.toInt(), 20f, 165f, 20f, 3, 0.25f),
    DASHER(0xFFF59E0B.toInt(), 36f, 125f, 24f, 5, 0.35f),
    TANK(0xFFA855F7.toInt(), 115f, 75f, 34f, 10, 0.85f),
    SPLITTER(0xFF06B6D4.toInt(), 48f, 110f, 28f, 6, 0.45f),
    MINI_SHARD(0xFF22D3EE.toInt(), 14f, 205f, 13f, 2, 0.15f),
    SNIPER(0xFFFB923C.toInt(), 32f, 95f, 23f, 6, 0.40f),
    SHIELDBEARER(0xFF38BDF8.toInt(), 65f, 95f, 27f, 8, 0.55f),
    BOMBER(0xFFF43F5E.toInt(), 42f, 135f, 24f, 7, 0.45f),
    MINI_BOSS(0xFFA855F7.toInt(), 680f, 82f, 54f, 45, 1.0f),
    MEGA_BOSS(0xFFF59E0B.toInt(), 1650f, 72f, 72f, 100, 1.0f)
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
    var pulsePhase: Float = Random.nextFloat() * 6.28f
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
    var animPhase = Random.nextFloat() * 6.28f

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
    var life: Float = 2.4f,
    var color: Int = 0xFF06B6D4.toInt(),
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
    var viewWidth = 1080f
    var viewHeight = 1920f

    // Camera & Juice
    var camX = 0f
    var camY = 0f
    var shakeIntensity = 0f
    var hitStopTimer = 0f

    // Player state
    var playerClass: HeroClass = HeroClass.VANGUARD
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
    var armor = 0f
    var invulnTimer = 0f
    var playerHitFlash = 0f

    var hasRegenShield = false
    var shieldActive = false
    var shieldCooldown = 0f
    var reviveAvailable = false

    // Active Tactical Dash
    var dashMaxCooldown = 4.0f
    var dashCooldown = 0f
    var dashActiveTimer = 0f
    private var dashDirX = 0f
    private var dashDirY = -1f
    private var afterimageSpawnTimer = 0f

    // Combo & Golden Overdrive
    var comboCount = 0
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

    val biomeIndex: Int get() = ((wave - 1) / 5).coerceIn(0, 2)

    // Joypad input (-1..1)
    var inputX = 0f
    var inputY = 0f

    // Active Mystery Weapons & Evolutions
    val activeWeapons = mutableMapOf<MysteryWeapon, Int>()
    val ownedPassives = mutableSetOf<String>()
    val evolvedWeapons = mutableSetOf<WeaponEvolution>()
    var bladeAngle = 0f
    private var lightningTimer = 1.2f
    private var novaTimer = 2.8f
    private var railgunTimer = 2.5f
    private var missileTimer = 2.2f
    private var auraTickTimer = 0.35f
    var auraRadius = 155f

    // World entities
    val enemies = ArrayList<Enemy>(128)
    val arenaProps = ArrayList<ArenaProp>(8)
    val projectiles = ArrayList<Projectile>(128)
    val enemyBullets = ArrayList<EnemyBullet>(64)
    val pickups = ArrayList<Pickup>(128)
    val bossChests = ArrayList<BossChest>(4)
    val particles = ArrayList<Particle>(256)
    val debrisGibs = ArrayList<DebrisGib>(128)
    val afterimages = ArrayList<Afterimage>(16)
    val gridRipples = ArrayList<GridRipple>(12)
    val floatingTexts = ArrayList<FloatingText>(64)
    val thrusterTrail = ArrayDeque<Pair<Float, Float>>(24)
    val lightningArcs = ArrayList<LightningArc>(16)
    val railBeams = ArrayList<RailBeam>(8)

    // Banner notifications
    var bannerText: String? = null
    var bannerSubText: String? = null
    var bannerColor: Int = 0xFF06B6D4.toInt()
    var bannerTimer: Float = 0f

    // Callbacks to GameView
    var onLevelUpNeeded: ((List<InRunUpgrade>) -> Unit)? = null
    var onBossChestOpened: ((List<InRunUpgrade>, Int) -> Unit)? = null
    var onGameOver: ((wave: Int, kills: Int, gold: Int, newlyUnlocked: List<MysteryWeapon>) -> Unit)? = null

    private var pendingStartLevels = 0

    fun startNewRun() {
        playerClass = upgrades.selectedClass
        playerX = 0f
        playerY = 0f
        playerVx = 0f
        playerVy = 0f
        camX = 0f
        camY = 0f
        shakeIntensity = 0f
        hitStopTimer = 0f
        squashX = 1f
        squashY = 1f
        cannonRecoil = 0f
        muzzleFlashTimer = 0f
        bankAmount = 0f

        maxHp = 100f + upgrades.bonusMaxHp()
        armor = upgrades.armorReduction()
        moveSpeed = 315f * upgrades.moveSpeedMultiplier()
        critChance = 0.08f + upgrades.bonusCritChance()
        dashMaxCooldown = 4.0f

        when (playerClass) {
            HeroClass.VANGUARD -> {}
            HeroClass.PHANTOM -> {
                moveSpeed *= 1.30f
                critChance += 0.15f
                dashMaxCooldown = 2.0f
                maxHp *= 0.75f
            }
            HeroClass.TITAN -> {
                maxHp *= 1.60f
                armor += 3.5f
            }
        }
        hp = maxHp

        invulnTimer = 0.5f
        playerHitFlash = 0f

        hasRegenShield = false
        shieldActive = false
        shieldCooldown = 0f
        reviveAvailable = upgrades.hasSecondChance()

        dashCooldown = 0f
        dashActiveTimer = 0f
        comboCount = 0
        comboTimer = 0f
        overdriveMeter = 0f
        overdriveTimer = 0f

        damage = 20f * upgrades.damageMultiplier()
        fireRate = 2.5f * upgrades.fireRateMultiplier()
        fireCooldown = 0.25f
        projSpeed = 760f
        multishot = 1
        pierce = 0
        ricochet = 0
        critMultiplier = 1.75f + upgrades.bonusCritMultiplier()
        magnetRange = 150f * upgrades.magnetMultiplier()
        xpMult = upgrades.xpMultiplier()
        goldMult = upgrades.goldMultiplier()
        frostSlow = false
        lifesteal = false
        corpseExplosion = false

        level = 1
        xp = 0
        xpToNext = 18
        runGold = 0
        kills = 0
        wave = 1
        waveTimer = 0f
        elapsedRunTime = 0f
        spawnTimer = 1.2f
        propSpawnTimer = 6.0f
        bossSpawnedThisWave = false

        activeWeapons.clear()
        ownedPassives.clear()
        evolvedWeapons.clear()
        enemies.clear()
        arenaProps.clear()
        projectiles.clear()
        enemyBullets.clear()
        pickups.clear()
        bossChests.clear()
        particles.clear()
        debrisGibs.clear()
        afterimages.clear()
        gridRipples.clear()
        floatingTexts.clear()
        thrusterTrail.clear()
        lightningArcs.clear()
        railBeams.clear()

        audio.setBossMusicMode(false)
        showBanner("الموجة 1", "${playerClass.nameAr} • استعد للمعركة!", playerClass.accentColor, 2.2f)

        pendingStartLevels = upgrades.startingBonusLevels()
        if (pendingStartLevels > 0) {
            pendingStartLevels--
            triggerLevelUpDraft()
        }
    }

    fun triggerDash(): Boolean {
        if (dashCooldown > 0f || dashActiveTimer > 0f) return false
        dashCooldown = dashMaxCooldown
        dashActiveTimer = 0.18f
        invulnTimer = max(invulnTimer, 0.32f)
        afterimageSpawnTimer = 0f
        upgrades.addMissionProgress(0, 1, 0)

        val mag = hypot(inputX, inputY)
        if (mag > 0.1f) {
            dashDirX = inputX / mag
            dashDirY = inputY / mag
        } else {
            dashDirX = cos(playerAngle)
            dashDirY = sin(playerAngle)
        }

        gridRipples.add(GridRipple(playerX, playerY, 220f))
        particles.add(Particle(playerX, playerY, 0f, 0f, 130f, playerClass.accentColor, 0.25f, 0.25f, isRing = true))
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
        } else if (up.weapon != null) {
            val cur = activeWeapons[up.weapon] ?: 0
            activeWeapons[up.weapon] = (cur + 1).coerceAtMost(5)
        } else {
            ownedPassives.add(up.id)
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

    fun update(dt: Float) {
        if (hitStopTimer > 0f) {
            hitStopTimer -= dt
            return
        }

        elapsedRunTime += dt
        waveTimer += dt
        if (bannerTimer > 0f) bannerTimer -= dt
        if (invulnTimer > 0f) invulnTimer -= dt
        if (playerHitFlash > 0f) playerHitFlash -= dt
        if (cannonRecoil > 0f) cannonRecoil = max(0f, cannonRecoil - dt * 6.5f)
        if (muzzleFlashTimer > 0f) muzzleFlashTimer = max(0f, muzzleFlashTimer - dt)
        if (shakeIntensity > 0f) shakeIntensity = max(0f, shakeIntensity - dt * 36f)
        if (dashCooldown > 0f) dashCooldown = max(0f, dashCooldown - dt)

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

        updateWaveDirector(dt)
        updateProps(dt)
        updatePlayer(dt)
        updateWeapons(dt)
        updateEnemies(dt)
        updateProjectiles(dt)
        updateEnemyBullets(dt)
        updatePickups(dt)
        updateEffects(dt)

        val hasBoss = enemies.any { it.type == EnemyType.MINI_BOSS || it.type == EnemyType.MEGA_BOSS }
        audio.setBossMusicMode(hasBoss)

        val camLerp = 1f - kotlin.math.exp(-10f * dt)
        camX += (playerX - camX) * camLerp
        camY += (playerY - camY) * camLerp
    }

    private fun updateWaveDirector(dt: Float) {
        if (waveTimer >= waveDuration) {
            waveTimer -= waveDuration
            val prevBiome = biomeIndex
            wave++
            bossSpawnedThisWave = false

            val unlocked = upgrades.checkWaveUnlock(wave)
            if (unlocked.isNotEmpty()) {
                audio.playUnlock()
                showBanner(
                    "سلاح سري جديد!",
                    unlocked.joinToString(" • ") { it.nameAr },
                    0xFFF59E0B.toInt(),
                    3.2f
                )
            } else if (biomeIndex != prevBiome) {
                val bName = if (biomeIndex == 1) "منطقة الحمم القرمزية" else "أعماق الفراغ الكوني"
                showBanner("بيئة جديدة!", bName, 0xFFA855F7.toInt(), 2.8f)
            } else {
                showBanner("الموجة $wave", "تشتد المعركة!", 0xFF06B6D4.toInt(), 2.0f)
            }
        }

        if (!bossSpawnedThisWave && wave % 5 == 0) {
            bossSpawnedThisWave = true
            spawnEnemy(EnemyType.MEGA_BOSS)
            audio.playBossSiren()
            shakeIntensity = 14f
            showBanner("الزعيم الأعظم!", "الموجة $wave — احذر الهجمات!", 0xFFF59E0B.toInt(), 3.0f)
        } else if (!bossSpawnedThisWave && wave % 3 == 0) {
            bossSpawnedThisWave = true
            spawnEnemy(EnemyType.MINI_BOSS)
            audio.playBossSiren()
            shakeIntensity = 10f
            showBanner("زعيم فرعي!", "الموجة $wave", 0xFFA855F7.toInt(), 2.6f)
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

        for (i in arenaProps.indices.reversed()) {
            val prop = arenaProps[i]
            prop.pulsePhase += dt * 4f
            if (prop.type != PropType.PLASMA_BARREL && hypot(playerX - prop.x, playerY - prop.y) <= playerRadius + 28f) {
                arenaProps.removeAt(i)
                if (prop.type == PropType.GIANT_MAGNET) {
                    for (pk in pickups) pk.magnetized = true
                    audio.playUnlock()
                    showBanner("مغناطيس عملاق!", "جذب جميع الجواهر والذهب!", 0xFF06B6D4.toInt(), 1.6f)
                } else if (prop.type == PropType.EMP_BOMB) {
                    gridRipples.add(GridRipple(prop.x, prop.y, 480f))
                    particles.add(Particle(prop.x, prop.y, 0f, 0f, 380f, 0xFF38BDF8.toInt(), 0.45f, 0.45f, isRing = true))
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

    private fun detonateBarrel(prop: ArenaProp) {
        if (!arenaProps.remove(prop)) return
        val blastR = 230f
        particles.add(Particle(prop.x, prop.y, 0f, 0f, blastR, 0xFFFB923C.toInt(), 0.36f, 0.36f, isRing = true))
        gridRipples.add(GridRipple(prop.x, prop.y, blastR * 1.4f))
        spawnParticles(prop.x, prop.y, 0xFFF59E0B.toInt(), 20, 300f)
        shakeIntensity = max(shakeIntensity, 12f)
        audio.playNova()
        for (j in enemies.indices.reversed()) {
            val e = enemies[j]
            val dx = e.x - prop.x
            val dy = e.y - prop.y
            val d = hypot(dx, dy)
            if (d <= blastR + e.radius && d > 0.1f) {
                damageEnemy(e, damage * 4.5f, true, (dx / d) * 340f, (dy / d) * 340f)
            }
        }
    }

    private fun pickEnemyTypeForWave(): EnemyType {
        val r = Random.nextFloat()
        return when {
            wave == 1 -> EnemyType.SWARMER
            wave == 2 -> if (r < 0.72f) EnemyType.SWARMER else EnemyType.DASHER
            wave == 3 -> when {
                r < 0.55f -> EnemyType.SWARMER
                r < 0.80f -> EnemyType.DASHER
                else -> EnemyType.TANK
            }
            wave == 4 -> when {
                r < 0.40f -> EnemyType.SWARMER
                r < 0.62f -> EnemyType.DASHER
                r < 0.82f -> EnemyType.TANK
                else -> EnemyType.SPLITTER
            }
            wave == 5 -> when {
                r < 0.30f -> EnemyType.SWARMER
                r < 0.50f -> EnemyType.DASHER
                r < 0.68f -> EnemyType.TANK
                r < 0.84f -> EnemyType.SPLITTER
                else -> EnemyType.SNIPER
            }
            wave == 6 -> when {
                r < 0.25f -> EnemyType.SWARMER
                r < 0.42f -> EnemyType.DASHER
                r < 0.58f -> EnemyType.TANK
                r < 0.73f -> EnemyType.SPLITTER
                r < 0.87f -> EnemyType.SNIPER
                else -> EnemyType.SHIELDBEARER
            }
            else -> when {
                r < 0.20f -> EnemyType.SWARMER
                r < 0.35f -> EnemyType.DASHER
                r < 0.49f -> EnemyType.TANK
                r < 0.62f -> EnemyType.SPLITTER
                r < 0.75f -> EnemyType.SNIPER
                r < 0.88f -> EnemyType.SHIELDBEARER
                else -> EnemyType.BOMBER
            }
        }
    }

    private fun spawnEnemy(type: EnemyType) {
        val angle = Random.nextFloat() * (2f * PI.toFloat())
        val dist = max(viewWidth, viewHeight) * 0.62f + 80f
        val ex = playerX + cos(angle) * dist
        val ey = playerY + sin(angle) * dist
        val hpScale = 1f + (wave - 1) * 0.22f
        val hp = type.baseHp * hpScale
        enemies.add(
            Enemy(
                id = nextEnemyId++,
                type = type,
                x = ex,
                y = ey,
                hp = hp,
                maxHp = hp,
                speed = type.baseSpeed * (1f + min(0.45f, (wave - 1) * 0.025f)),
                radius = type.radius
            )
        )
    }

    private fun updatePlayer(dt: Float) {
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

        val effRate = if (isOverdriveActive) fireRate * 2.0f else fireRate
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
            val d = hypot(e.x - playerX, e.y - playerY)
            if (d > maxRange) continue
            val threatBonus = if (e.type == EnemyType.MINI_BOSS || e.type == EnemyType.MEGA_BOSS) 0.85f else 1f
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

        val spread = 0.14f
        val startOffset = -(multishot - 1) * spread * 0.5f

        for (i in 0 until multishot) {
            val a = baseAngle + startOffset + i * spread
            val isCrit = Random.nextFloat() < critChance
            val dmg = if (isCrit) damage * critMultiplier else damage
            val color = when {
                isOverdriveActive -> 0xFFF59E0B.toInt()
                isCrit -> 0xFFF59E0B.toInt()
                else -> playerClass.accentColor
            }
            projectiles.add(
                Projectile(
                    x = playerX + cos(a) * 24f,
                    y = playerY + sin(a) * 24f,
                    vx = cos(a) * projSpeed,
                    vy = sin(a) * projSpeed,
                    damage = dmg,
                    radius = if (isCrit) 9f else 7f,
                    pierceLeft = pierce,
                    ricochetLeft = ricochet,
                    isCrit = isCrit,
                    color = color
                )
            )
        }
        audio.playShoot()
    }

    private fun updateWeapons(dt: Float) {
        // 1. Orbiting Blades / Sawstorm Evolution
        val isSawstorm = evolvedWeapons.contains(WeaponEvolution.SAWSTORM)
        val bladesLvl = activeWeapons[MysteryWeapon.ORBITING_BLADES] ?: 0
        if (bladesLvl > 0 || isSawstorm) {
            val rotSpeed = if (isSawstorm) 5.2f else (2.8f + bladesLvl * 0.35f)
            bladeAngle += rotSpeed * dt
            val count = if (isSawstorm) 8 else (1 + bladesLvl)
            val orbitR = if (isSawstorm) 128f else 108f
            val hitDmg = if (isSawstorm) damage * 2.6f else damage * (0.75f + bladesLvl * 0.25f)
            for (i in 0 until count) {
                val a = bladeAngle + (2f * PI.toFloat() / count) * i
                val bx = playerX + cos(a) * orbitR
                val by = playerY + sin(a) * orbitR
                for (j in enemies.indices.reversed()) {
                    val e = enemies[j]
                    if (hypot(e.x - bx, e.y - by) < e.radius + (if (isSawstorm) 20f else 16f) && e.hitFlash <= 0f) {
                        damageEnemy(e, hitDmg, isSawstorm, cos(a) * 200f, sin(a) * 200f)
                    }
                }
            }
        }

        // 2. Chain Lightning / Tesla Storm Evolution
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
                    val arcDmg = if (isTesla) damage * 2.6f else damage * (1.1f + lightLvl * 0.25f)
                    for (k in 0 until jumps) {
                        val target = curr ?: break
                        pts.add(target.x to target.y)
                        hitSet.add(target.id)
                        if (isTesla) target.stunTimer = max(target.stunTimer, 0.65f)
                        damageEnemy(target, arcDmg, isTesla, 0f, 0f)
                        var next: Enemy? = null
                        var bestD = maxJump
                        for (cand in enemies) {
                            if (hitSet.contains(cand.id)) continue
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
                particles.add(Particle(playerX, playerY, 0f, 0f, novaR, 0xFFA855F7.toInt(), 0.35f, 0.35f, isRing = true))
                gridRipples.add(GridRipple(playerX, playerY, novaR * 1.25f))
                for (j in enemies.indices.reversed()) {
                    val e = enemies[j]
                    val dx = e.x - playerX
                    val dy = e.y - playerY
                    val d = hypot(dx, dy)
                    if (d <= novaR + e.radius && d > 0.1f) {
                        damageEnemy(e, damage * (1.4f + novaLvl * 0.35f), false, (dx / d) * 320f, (dy / d) * 320f)
                    }
                }
                audio.playNova()
            }
        }

        // 4. Piercing Railgun / Void Laser Evolution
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
                    val beamDmg = if (isVoidLaser) damage * 4.2f else damage * (2.2f + railLvl * 0.5f)
                    railBeams.add(RailBeam(playerX, playerY, playerX + dirX * len, playerY + dirY * len, isVoidLaser = isVoidLaser))
                    for (j in enemies.indices.reversed()) {
                        val e = enemies[j]
                        val proj = (e.x - playerX) * dirX + (e.y - playerY) * dirY
                        if (proj in 0f..len) {
                            val perp = kotlin.math.abs((e.x - playerX) * dirY - (e.y - playerY) * dirX)
                            if (perp <= e.radius + halfWidth) {
                                damageEnemy(e, beamDmg, true, dirX * 160f, dirY * 160f)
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
                            damage = damage * (1.6f + missileLvl * 0.35f),
                            radius = 11f,
                            pierceLeft = 0,
                            ricochetLeft = 0,
                            isCrit = false,
                            isHoming = true,
                            life = 3.2f,
                            color = 0xFFEF4444.toInt()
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
                for (j in enemies.indices.reversed()) {
                    val e = enemies[j]
                    if (hypot(e.x - playerX, e.y - playerY) <= auraRadius + e.radius) {
                        damageEnemy(e, damage * (0.45f + auraLvl * 0.18f), false, 0f, 0f)
                    }
                }
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        for (i in enemies.indices.reversed()) {
            val e = enemies[i]
            if (e.hitFlash > 0f) e.hitFlash -= dt
            if (e.slowTimer > 0f) e.slowTimer -= dt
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
                            particles.add(Particle(e.x, e.y, 0f, 0f, 155f, 0xFFF43F5E.toInt(), 0.30f, 0.30f, isRing = true))
                            gridRipples.add(GridRipple(e.x, e.y, 240f))
                            spawnParticles(e.x, e.y, 0xFFF43F5E.toInt(), 16, 260f)
                            if (hypot(playerX - e.x, playerY - e.y) <= 155f + playerRadius) {
                                damagePlayer(22f + wave * 1.5f)
                            }
                            audio.playShatter()
                            enemies.removeAt(i)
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
                        shakeIntensity = 12f
                        gridRipples.add(GridRipple(e.x, e.y, 380f))
                        particles.add(Particle(e.x, e.y, 0f, 0f, 220f, 0xFFEF4444.toInt(), 0.40f, 0.40f, isRing = true))
                        showBanner("غضب الزعيم!", "المرحلة الثانية!", 0xFFEF4444.toInt(), 1.8f)
                    }

                    val rageSpeed = if (e.enraged) effSpeed * 1.25f else effSpeed
                    e.x += dirX * rageSpeed * dt
                    e.y += dirY * rageSpeed * dt
                    e.angle += (if (e.enraged) 1.8f else 1.1f) * dt
                    e.shootCooldown -= dt
                    if (e.shootCooldown <= 0f) {
                        val isMega = e.type == EnemyType.MEGA_BOSS
                        val baseCd = if (isMega) 1.5f else 2.1f
                        e.shootCooldown = if (e.enraged) baseCd * 0.72f else baseCd
                        e.cannonRecoil = 1f
                        e.spiralPhase += 0.45f
                        val count = if (isMega) 10 else 6
                        for (b in 0 until count) {
                            val ba = e.spiralPhase + (2f * PI.toFloat() / count) * b
                            enemyBullets.add(
                                EnemyBullet(
                                    x = e.x,
                                    y = e.y,
                                    vx = cos(ba) * 265f,
                                    vy = sin(ba) * 265f,
                                    damage = 14f + wave * 1.3f,
                                    radius = 10f,
                                    color = if (e.enraged) 0xFFEF4444.toInt() else e.type.color
                                )
                            )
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

            if (hypot(playerX - e.x, playerY - e.y) < playerRadius + e.radius * 0.85f) {
                val dmg = if (e.type == EnemyType.MEGA_BOSS || e.type == EnemyType.MINI_BOSS) 24f else 14f
                damagePlayer(dmg + wave * 0.9f)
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

            // Check Plasma Barrel hits
            var hitBarrel = false
            for (bIdx in arenaProps.indices.reversed()) {
                val prop = arenaProps[bIdx]
                if (prop.type == PropType.PLASMA_BARREL && hypot(p.x - prop.x, p.y - prop.y) <= 26f + p.radius) {
                    prop.hp -= p.damage
                    if (prop.hp <= 0f) detonateBarrel(prop)
                    projectiles.removeAt(i)
                    hitBarrel = true
                    break
                }
            }
            if (hitBarrel) continue

            var removed = false
            for (j in enemies.indices.reversed()) {
                val e = enemies[j]
                if (p.hitIds.contains(e.id)) continue
                if (hypot(p.x - e.x, p.y - e.y) <= e.radius + p.radius) {
                    p.hitIds.add(e.id)

                    if (e.type == EnemyType.SHIELDBEARER) {
                        val hitAngle = atan2(p.y - e.y, p.x - e.x)
                        var diff = hitAngle - e.shieldAngle
                        while (diff > PI) diff -= (2f * PI).toFloat()
                        while (diff < -PI) diff += (2f * PI).toFloat()
                        if (kotlin.math.abs(diff) < 0.95f) {
                            spawnParticles(p.x, p.y, 0xFF38BDF8.toInt(), 5, 140f)
                            floatingTexts.add(FloatingText(e.x, e.y - 25f, -45f, "صد!", 0xFF38BDF8.toInt(), 0.45f, 0.45f))
                            audio.playHit()
                            projectiles.removeAt(i)
                            removed = true
                            break
                        }
                    }

                    val spd = max(1f, hypot(p.vx, p.vy))
                    damageEnemy(e, p.damage, p.isCrit, (p.vx / spd) * 110f, (p.vy / spd) * 110f)

                    if (p.isHoming) {
                        particles.add(Particle(p.x, p.y, 0f, 0f, 75f, 0xFFEF4444.toInt(), 0.22f, 0.22f, isRing = true))
                        gridRipples.add(GridRipple(p.x, p.y, 130f))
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
            if (exclude.contains(e.id)) continue
            val d = hypot(e.x - x, e.y - y)
            if (d < bestD) {
                bestD = d
                best = e
            }
        }
        return best
    }

    private fun damageEnemy(e: Enemy, amount: Float, isCrit: Boolean, knockX: Float, knockY: Float) {
        e.hp -= amount
        e.hitFlash = 0.06f
        if (frostSlow) e.slowTimer = 2.0f

        val knockScale = if (e.type == EnemyType.TANK || e.type == EnemyType.MINI_BOSS || e.type == EnemyType.MEGA_BOSS) 0.25f else 1f
        e.x += knockX * knockScale * 0.06f
        e.y += knockY * knockScale * 0.06f

        val txtColor = if (isCrit) 0xFFF59E0B.toInt() else 0xFFFFFFFF.toInt()
        floatingTexts.add(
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
            killEnemy(e, isCrit)
        }
    }

    private fun killEnemy(e: Enemy, wasCrit: Boolean = false) {
        if (!enemies.remove(e)) return
        kills++
        upgrades.addMissionProgress(1, 0, 0)

        comboCount++
        comboTimer = 2.6f
        if (!isOverdriveActive) {
            overdriveMeter = (overdriveMeter + 4.5f).coerceAtMost(100f)
            if (overdriveMeter >= 100f) {
                overdriveTimer = 5.0f
                audio.playLevelUp()
                gridRipples.add(GridRipple(playerX, playerY, 320f))
                showBanner("وضع الحمّى الذهبي!", "سرعة إطلاق 2x وذهب مضاعف!", 0xFFF59E0B.toInt(), 2.2f)
            }
        }

        if (wasCrit || e.type == EnemyType.MINI_BOSS || e.type == EnemyType.MEGA_BOSS) {
            hitStopTimer = 0.025f
        }

        audio.playShatter()
        spawnParticles(e.x, e.y, e.type.color, if (e.type == EnemyType.MEGA_BOSS) 36 else 12, 240f)
        spawnGibs(e.x, e.y, e.type.color, if (e.type == EnemyType.MEGA_BOSS) 14 else 4)

        if (lifesteal && Random.nextFloat() < 0.25f) {
            hp = min(maxHp, hp + 4f)
        }

        if (corpseExplosion) {
            particles.add(Particle(e.x, e.y, 0f, 0f, 110f, 0xFFF59E0B.toInt(), 0.25f, 0.25f, isRing = true))
            gridRipples.add(GridRipple(e.x, e.y, 160f))
            for (j in enemies.indices.reversed()) {
                val other = enemies[j]
                if (hypot(other.x - e.x, other.y - e.y) <= 110f + other.radius) {
                    other.hp -= damage * 0.85f
                    other.hitFlash = 0.06f
                    if (other.hp <= 0f) killEnemy(other, false)
                }
            }
        }

        if (e.type == EnemyType.SPLITTER) {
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
        if (e.type == EnemyType.MINI_BOSS || e.type == EnemyType.MEGA_BOSS) {
            shakeIntensity = 18f
            gridRipples.add(GridRipple(e.x, e.y, 420f))
            bossChests.add(BossChest(e.x, e.y))
            val coinBurst = if (e.type == EnemyType.MEGA_BOSS) 16 else 9
            for (c in 0 until coinBurst) {
                val ca = Random.nextFloat() * 2f * PI.toFloat()
                val cr = 26f + Random.nextFloat() * 52f
                pickups.add(Pickup(e.x + cos(ca) * cr, e.y + sin(ca) * cr, isGold = true, value = 10))
            }
            hp = min(maxHp, hp + maxHp * 0.25f)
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
            if (hypot(b.x - playerX, b.y - playerY) <= playerRadius + b.radius) {
                damagePlayer(b.damage)
                enemyBullets.removeAt(i)
            }
        }
    }

    private fun damagePlayer(rawAmount: Float) {
        if (invulnTimer > 0f) return

        // Titan automatic shockwave when hit
        if (playerClass == HeroClass.TITAN) {
            particles.add(Particle(playerX, playerY, 0f, 0f, 190f, 0xFFA855F7.toInt(), 0.30f, 0.30f, isRing = true))
            gridRipples.add(GridRipple(playerX, playerY, 220f))
            for (j in enemies.indices.reversed()) {
                val e = enemies[j]
                val dx = e.x - playerX
                val dy = e.y - playerY
                val d = hypot(dx, dy)
                if (d in 0.1f..190f) {
                    damageEnemy(e, damage * 0.9f, false, (dx / d) * 320f, (dy / d) * 320f)
                }
            }
        }

        if (shieldActive) {
            shieldActive = false
            shieldCooldown = 12f
            invulnTimer = 0.55f
            spawnParticles(playerX, playerY, 0xFF38BDF8.toInt(), 16, 220f)
            floatingTexts.add(FloatingText(playerX, playerY - 36f, -55f, "درع!", 0xFF38BDF8.toInt(), 0.7f, 0.7f, true))
            audio.playHit()
            return
        }

        val mitigated = max(2f, rawAmount - armor)
        hp -= mitigated
        invulnTimer = 0.45f
        playerHitFlash = 0.10f
        shakeIntensity = max(shakeIntensity, 9f)
        audio.playHurt()

        if (hp <= 0f) {
            if (reviveAvailable) {
                reviveAvailable = false
                hp = maxHp * 0.65f
                invulnTimer = 2.0f
                particles.add(Particle(playerX, playerY, 0f, 0f, 260f, 0xFFF59E0B.toInt(), 0.45f, 0.45f, isRing = true))
                gridRipples.add(GridRipple(playerX, playerY, 340f))
                showBanner("فرصة ثانية!", "تم إنعاش النواة!", 0xFFF59E0B.toInt(), 2.2f)
                audio.playLevelUp()
            } else {
                hp = 0f
                audio.setBossMusicMode(false)
                val unlocked = upgrades.recordRunEnd(runGold, wave, kills)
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
                upgrades.addMissionProgress(0, 0, jackpot)
                val rolled1 = upgrades.rollDraftOptions(activeWeapons, multishot, ownedPassives, evolvedWeapons).firstOrNull()
                if (rolled1 != null) applyInRunUpgrade(rolled1)
                val rolled2 = upgrades.rollDraftOptions(activeWeapons, multishot, ownedPassives, evolvedWeapons).firstOrNull()
                if (rolled2 != null) applyInRunUpgrade(rolled2)
                onBossChestOpened?.invoke(listOfNotNull(rolled1, rolled2), jackpot)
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
                    upgrades.addMissionProgress(0, 0, gained)
                    audio.playCoin()
                    floatingTexts.add(
                        FloatingText(playerX, playerY - 30f, -50f, "+$gained 🪙", 0xFFF59E0B.toInt(), 0.55f, 0.55f)
                    )
                } else {
                    val gainedXp = max(1, (pk.value * xpMult).toInt())
                    xp += gainedXp
                    audio.playXp()
                    if (xp >= xpToNext) {
                        xp -= xpToNext
                        level++
                        xpToNext = 18 + level * 11 + level * level * 2
                        triggerLevelUpDraft()
                    }
                }
                pickups.removeAt(i)
            }
        }
    }

    private fun triggerLevelUpDraft() {
        audio.playLevelUp()
        val cards = upgrades.rollDraftOptions(activeWeapons, multishot, ownedPassives, evolvedWeapons)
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

    private fun spawnParticles(x: Float, y: Float, color: Int, count: Int, maxSpeed: Float) {
        for (i in 0 until count) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 40f + Random.nextFloat() * maxSpeed
            val life = 0.25f + Random.nextFloat() * 0.30f
            particles.add(Particle(x, y, cos(a) * spd, sin(a) * spd, 4f + Random.nextFloat() * 5f, color, life, life))
        }
    }

    private fun spawnGibs(x: Float, y: Float, color: Int, count: Int) {
        for (i in 0 until count) {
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
