package com.unexus.voidcore.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Isolated Tactical Horizontal Fortress Defense Engine (VOID BASTION — Game 2).
 * Zero per-frame allocations: uses pre-allocated fixed-size object pools.
 * Shares Void Shards, unlocked HeroClasses, and Wave 5/10/15/20 perks with Game 1.
 */
class BastionEngine(
    private val context: Context,
    val upgrades: UpgradeSystem,
    private val audio: ProceduralAudio
) {
    companion object {
        const val MAX_TURRETS = 4
        const val MAX_ENEMIES = 96
        const val MAX_PROJECTILES = 140
        const val MAX_BEAMS = 32
        const val MAX_PARTICLES = 140
        const val MAX_SCRAP_ORBS = 48
        const val MAX_SCORCHES = 24
        const val MAX_FROST_ZONES = 8
        const val VIRTUAL_W = 720f
        const val REFERENCE_LANE_LEN = 720f
    }

    var worldWidth = VIRTUAL_W
    var worldHeight = 1280f
    var safeTopVirtual = 48f
    var safeBottomVirtual = 24f

    val breachY: Float
        get() = safeTopVirtual + 96f
    val barricadeY: Float
        get() = (worldHeight * 0.72f).coerceIn(breachY + 520f, worldHeight - safeBottomVirtual - 260f)
    val laneLength: Float
        get() = (barricadeY - breachY).coerceAtLeast(360f)
    val bastionY: Float
        get() = barricadeY + 92f
    val stasisY1: Float
        get() = breachY + laneLength * 0.72f
    val stasisY2: Float
        get() = breachY + laneLength * 0.94f

    var phase = BastionPhase.PREP
        private set
    var currentWave = 1
        private set
    var battleSpeed = 1 // 1x or 2x

    // Live Battle Scrap & Permanent Void Shards Meta
    var battleScrap = 180
        private set
    var scrapEarnedThisWave = 0
        private set
    var startingScrapLevel = 0
        private set
    var commanderLevel = 1
        private set
    var waveKills = 0
        private set
    var waveTotalEnemies = 0
        private set

    // Prep Snapshot for clean Retry isolation
    private var waveStartScrap = 180
    private val waveStartSlotUnlocked = BooleanArray(MAX_TURRETS) { it < 2 }
    private val waveStartSlotTypes = Array<BastionTurretType?>(MAX_TURRETS) { if (it == 0) BastionTurretType.GATLING_RAIL else null }
    private val waveStartSlotLevels = IntArray(MAX_TURRETS) { if (it == 0) 1 else 0 }

    // Wave 1 Non-Blocking Onboarding state
    var onboardingPadBuilt = false
    var onboardingCannonHoldSec = 0f

    // Player-Aimed Commander Main Cannon (centered on Grand Citadel)
    val commanderX: Float get() = 360f
    val commanderY: Float get() = barricadeY + 122f
    var commanderAimX = 360f
    var commanderAimY = 380f
    var commanderAimAngle = (-Math.PI / 2.0).toFloat()
    var commanderHolding = false
    var commanderCooldown = 0f
    var commanderRecoil = 0f

    // Siege Juice
    var hitStopTimer = 0f
    var microShake = 0f
    private var scrapChimeCombo = 0

    // Fortress & Fortification Levels
    var hullLevel = 1
        private set
    var barricadeLevel = 1
        private set
    var stasisLevel = 0
        private set
    var minefieldLevel = 0
        private set

    var bastionHp = 350f
        private set
    var bastionMaxHp = 350f
        private set
    var barricadeHp = 220f
        private set
    var barricadeMaxHp = 220f
        private set

    // Garrisoned Game 1 Hero on Commander Balcony
    var garrisonClass: HeroClass = HeroClass.CYBER_VANGUARD
        private set
    var heroCooldown = 0f

    // 6 Bastion Hardpoints
    val turretSlots = Array(MAX_TURRETS) { TurretSlot(it) }

    // 2 Active Bastion Skills
    var orbitalBeamCooldown = 0f
    val orbitalBeamMaxCd = 16f
    var shieldOverchargeCooldown = 0f
    val shieldOverchargeMaxCd = 14f
    var orbitalTargetingActive = false

    // Tap-to-Focus Reticle
    var focusedEnemyId: Int = -1

    // Fixed-size Zero-GC Pools
    val enemies = Array(MAX_ENEMIES) { BastionEnemy() }
    val projectiles = Array(MAX_PROJECTILES) { BastionProjectile() }
    val beams = Array(MAX_BEAMS) { BastionBeam() }
    val particles = Array(MAX_PARTICLES) { BastionParticle() }
    val scrapOrbs = Array(MAX_SCRAP_ORBS) { BastionScrapOrb() }
    val scorchMarks = Array(MAX_SCORCHES) { BastionScorch() }
    val frostZones = Array(MAX_FROST_ZONES) { BastionFrostZone() }
    val mines = Array(4) { BastionMine(x = 120f + it * 160f, y = 0f, lane = it, armed = false) }

    private var nextEnemyId = 1
    private var waveElapsed = 0f
    private val groupSpawned = IntArray(8)
    private var lastWaveClearBonus = 0
    var lastWavePerfectBonus = 0
    var tookHullDamageThisWave = false
    val nemesisSystem = NemesisSystem(upgrades.appContext)
    private var lastFortressAttackerType: EnemyType? = null
    private var nemesisSpawnedThisWave = false
    var statusBannerText: String? = null
    var statusBannerTimer = 0f

    init {
        loadState()
        recomputeFortressStats(resetHp = true)
    }

    fun laneX(lane: Int): Float = 120f + lane.coerceIn(0, 3) * 160f

    fun turretX(slotIdx: Int): Float = 120f + slotIdx.coerceIn(0, 3) * 160f
    fun turretY(slotIdx: Int): Float = barricadeY + if (slotIdx == 1 || slotIdx == 2) 58f else 74f

    fun recomputeFortressStats(resetHp: Boolean = false) {
        bastionMaxHp = 300f + (hullLevel - 1) * 140f
        barricadeMaxHp = 180f + (barricadeLevel - 1) * 120f
        if (resetHp) {
            bastionHp = bastionMaxHp
            barricadeHp = barricadeMaxHp
        } else {
            bastionHp = min(bastionHp, bastionMaxHp)
            barricadeHp = min(barricadeHp, barricadeMaxHp)
        }
    }

    private fun clearTransientPools() {
        orbitalTargetingActive = false
        focusedEnemyId = -1
        commanderHolding = false
        hitStopTimer = 0f
        microShake = 0f
        for (i in enemies.indices) enemies[i].active = false
        for (i in projectiles.indices) projectiles[i].active = false
        for (i in beams.indices) beams[i].active = false
        for (i in particles.indices) particles[i].active = false
        for (i in scrapOrbs.indices) scrapOrbs[i].active = false
        for (i in scorchMarks.indices) scorchMarks[i].active = false
        for (i in frostZones.indices) frostZones[i].active = false
        for (i in groupSpawned.indices) groupSpawned[i] = 0
    }

    private fun snapshotPrepState() {
        waveStartScrap = battleScrap
        for (i in turretSlots.indices) {
            waveStartSlotUnlocked[i] = turretSlots[i].unlocked
            waveStartSlotTypes[i] = turretSlots[i].type
            waveStartSlotLevels[i] = turretSlots[i].level
        }
    }

    /**
     * Clean Retry Wave: purges all active projectiles, enemies, beams, decals, hit-stop,
     * and restores Battle Scrap + turret pad layout to the Prep snapshot.
     */
    fun resetWaveState() {
        clearTransientPools()
        phase = BastionPhase.PREP
        battleScrap = waveStartScrap
        for (i in turretSlots.indices) {
            turretSlots[i].unlocked = waveStartSlotUnlocked[i]
            turretSlots[i].type = waveStartSlotTypes[i]
            turretSlots[i].level = waveStartSlotLevels[i]
            turretSlots[i].cooldown = 0f
            turretSlots[i].recoil = 0f
            turretSlots[i].aimAngle = (-Math.PI / 2.0).toFloat()
        }
        val waveDef = BastionWaves.forWave(currentWave)
        waveKills = 0
        waveTotalEnemies = waveDef.groups.sumOf { it.count }
        scrapEarnedThisWave = 0
        orbitalBeamCooldown = 0f
        shieldOverchargeCooldown = 0f
        recomputeFortressStats(resetHp = true)
        rearmMines()
    }

    /**
     * Clean Exit / New Run: resets transient run state without corrupting persistent Void Shards
     * or permanent Fortress meta unlocks.
     */
    fun resetSessionState() {
        clearTransientPools()
        currentWave = 1
        battleSpeed = 1
        loadState()
        battleScrap = 160 + startingScrapLevel * 50
        onboardingPadBuilt = false
        onboardingCannonHoldSec = 0f
        startPrepForWave(1)
    }

    fun startPrepForWave(waveNum: Int) {
        currentWave = waveNum.coerceIn(1, 20)
        phase = BastionPhase.PREP
        clearTransientPools()
        val waveDef = BastionWaves.forWave(currentWave)
        waveKills = 0
        waveTotalEnemies = waveDef.groups.sumOf { it.count }
        scrapEarnedThisWave = 0
        if (currentWave <= 1) {
            battleScrap = max(battleScrap, 160 + startingScrapLevel * 50)
        }
        recomputeFortressStats(resetHp = true)
        rearmMines()
        snapshotPrepState()
    }

    private fun rearmMines() {
        val mineY = breachY + laneLength * 0.88f
        for (i in mines.indices) {
            mines[i].lane = i
            mines[i].x = laneX(i)
            mines[i].y = mineY
            mines[i].armed = minefieldLevel > 0
        }
    }

    fun launchWave() {
        if (phase != BastionPhase.PREP) return
        phase = BastionPhase.SIEGE
        waveElapsed = 0f
        orbitalTargetingActive = false
        focusedEnemyId = -1
        tookHullDamageThisWave = false
        lastWavePerfectBonus = 0
        lastFortressAttackerType = null
        nemesisSpawnedThisWave = false
        scrapChimeCombo = 0
        val waveDef = BastionWaves.forWave(currentWave)
        waveKills = 0
        waveTotalEnemies = waveDef.groups.sumOf { it.count }
        scrapEarnedThisWave = 0
        for (i in groupSpawned.indices) groupSpawned[i] = 0
        rearmMines()
        if (!upgrades.isDemoModeSafe) {
            audio.notifyMenuOrRestState(false)
        }
    }

    private val UpgradeSystem.isDemoModeSafe: Boolean get() = false

    fun toggleSpeed() {
        battleSpeed = if (battleSpeed == 1) 2 else 1
        audio.hapticTick()
    }

    fun cycleGarrisonHero() {
        val list = HeroClass.entries
        val cur = garrisonClass.ordinal
        for (offset in 1..list.size) {
            val cand = list[(cur + offset) % list.size]
            if (upgrades.isClassUnlocked(cand)) {
                garrisonClass = cand
                saveState()
                audio.hapticTick()
                return
            }
        }
    }

    fun unlockTurretSlot(slotIdx: Int, initialType: BastionTurretType? = null): Boolean {
        val slot = turretSlots.getOrNull(slotIdx) ?: return false
        if (slot.unlocked) return false
        val cost = BastionPricing.costForLevel(120, slotIdx - 1)
        if (!upgrades.spendVoidShards(cost)) return false
        slot.unlocked = true
        slot.type = initialType
        slot.level = if (initialType != null) 1 else 0
        saveState()
        audio.playUnlock()
        return true
    }

    fun installOrUpgradeTurret(slotIdx: Int, newType: BastionTurretType? = null): Boolean {
        val slot = turretSlots.getOrNull(slotIdx) ?: return false
        if (!slot.unlocked) return unlockTurretSlot(slotIdx, newType ?: BastionTurretType.GATLING_RAIL)
        val targetType = newType ?: slot.type ?: BastionTurretType.GATLING_RAIL
        return if (slot.type != targetType) {
            val cost = targetType.baseCost
            if (battleScrap < cost) return false
            battleScrap -= cost
            slot.type = targetType
            slot.level = 1
            onboardingPadBuilt = true
            saveState()
            audio.playUnlock()
            true
        } else {
            if (slot.level >= 3) return false
            val cost = BastionPricing.costForLevel(targetType.baseCost, slot.level)
            if (battleScrap < cost) return false
            battleScrap -= cost
            slot.level++
            onboardingPadBuilt = true
            saveState()
            audio.playUnlock()
            true
        }
    }

    fun repairBarricadeWithScrap(): Boolean {
        if (barricadeHp >= barricadeMaxHp) return false
        val cost = 40
        if (battleScrap < cost) return false
        battleScrap -= cost
        barricadeHp = min(barricadeMaxHp, barricadeHp + barricadeMaxHp * 0.45f)
        audio.playNova()
        return true
    }

    fun upgradeStartingScrap(): Boolean {
        if (startingScrapLevel >= 5) return false
        val cost = BastionPricing.costForLevel(120, startingScrapLevel)
        if (!upgrades.spendVoidShards(cost)) return false
        startingScrapLevel++
        battleScrap += 50
        saveState()
        audio.playUnlock()
        return true
    }

    fun upgradeCommanderCannon(): Boolean {
        if (commanderLevel >= 5) return false
        val cost = BastionPricing.costForLevel(130, commanderLevel - 1)
        if (!upgrades.spendVoidShards(cost)) return false
        commanderLevel++
        saveState()
        audio.playUnlock()
        return true
    }

    fun setCommanderAim(vx: Float, vy: Float, holding: Boolean) {
        commanderAimX = vx.coerceIn(24f, VIRTUAL_W - 24f)
        commanderAimY = vy.coerceIn(breachY - 40f, barricadeY + 20f)
        val rawAngle = atan2(commanderAimY - commanderY, commanderAimX - commanderX)
        // Clamp upward firing cone (-160° to -20°)
        commanderAimAngle = rawAngle.coerceIn(-2.80f, -0.34f)
        commanderHolding = holding
    }

    fun cycleTurretPriority(slotIdx: Int): Boolean {
        val slot = turretSlots.getOrNull(slotIdx) ?: return false
        if (!slot.unlocked || slot.type == null) return false
        val vals = BastionTargetPriority.entries
        slot.priority = vals[(slot.priority.ordinal + 1) % vals.size]
        saveState()
        audio.hapticTick()
        return true
    }

    fun sellTurret(slotIdx: Int): Int {
        if (phase == BastionPhase.SIEGE) return 0
        val slot = turretSlots.getOrNull(slotIdx) ?: return 0
        val tType = slot.type ?: return 0
        if (!slot.unlocked || slot.level <= 0) return 0
        var invested = tType.baseCost
        for (lvl in 1 until slot.level) {
            invested += BastionPricing.costForLevel(tType.baseCost, lvl)
        }
        val refund = kotlin.math.round(invested * 0.8f).toInt().coerceAtLeast(1)
        battleScrap += refund
        slot.type = null
        slot.level = 0
        saveState()
        audio.playUnlock()
        return refund
    }

    fun upgradeHull(): Boolean {
        if (hullLevel >= 7) return false
        val cost = BastionPricing.costForLevel(130, hullLevel - 1)
        if (!upgrades.spendVoidShards(cost)) return false
        hullLevel++
        recomputeFortressStats(resetHp = true)
        saveState()
        audio.playUnlock()
        return true
    }

    fun upgradeBarricade(): Boolean {
        if (barricadeLevel >= 7) return false
        val cost = BastionPricing.costForLevel(110, barricadeLevel - 1)
        if (!upgrades.spendVoidShards(cost)) return false
        barricadeLevel++
        recomputeFortressStats(resetHp = true)
        saveState()
        audio.playUnlock()
        return true
    }

    fun upgradeStasis(): Boolean {
        if (stasisLevel >= 5) return false
        val cost = BastionPricing.costForLevel(140, stasisLevel)
        if (!upgrades.spendVoidShards(cost)) return false
        stasisLevel++
        saveState()
        audio.playUnlock()
        return true
    }

    fun upgradeMinefield(): Boolean {
        if (minefieldLevel >= 5) return false
        val cost = BastionPricing.costForLevel(130, minefieldLevel)
        if (!upgrades.spendVoidShards(cost)) return false
        minefieldLevel++
        rearmMines()
        saveState()
        audio.playUnlock()
        return true
    }

    fun focusTargetAt(tx: Float, ty: Float): Boolean {
        if (phase != BastionPhase.SIEGE) return false
        var bestId = -1
        var bestDistSq = 85f * 85f
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.active) continue
            val dx = e.x - tx
            val dy = e.y - ty
            val dSq = dx * dx + dy * dy
            if (dSq < bestDistSq) {
                bestDistSq = dSq
                bestId = e.id
            }
        }
        if (bestId != -1) {
            focusedEnemyId = bestId
            audio.hapticTick()
            return true
        }
        return false
    }

    fun triggerOrbitalBeam(tx: Float, ty: Float): Boolean {
        if (phase != BastionPhase.SIEGE || orbitalBeamCooldown > 0f) return false
        orbitalBeamCooldown = orbitalBeamMaxCd
        orbitalTargetingActive = false
        val beamDmg = 180f + hullLevel * 55f
        spawnBeam(tx, breachY - 60f, tx, barricadeY + 20f, 0xFF38BDF8.toInt(), 32f, 0.45f)
        spawnParticle(tx, ty, 0f, 0f, 150f, 0xFF06B6D4.toInt(), 0.35f, isRing = true)
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.active) continue
            if (kotlin.math.abs(e.x - tx) <= 135f + e.radius) {
                damageBastionEnemy(e, beamDmg, ignoreShield = true)
            }
        }
        audio.playRailgun()
        audio.hapticBoss()
        hitStopTimer = 0.025f
        microShake = 8f
        return true
    }

    fun triggerShieldOvercharge(): Boolean {
        if (phase != BastionPhase.SIEGE || shieldOverchargeCooldown > 0f) return false
        shieldOverchargeCooldown = shieldOverchargeMaxCd
        barricadeHp = min(barricadeMaxHp, barricadeHp + barricadeMaxHp * 0.40f)
        spawnParticle(VIRTUAL_W * 0.5f, barricadeY, 0f, 0f, 220f, 0xFF22D3EE.toInt(), 0.35f, isRing = true)
        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.active && e.progress > 0.62f) {
                val pushPx = if (e.isBoss) 45f else 125f
                e.progress = max(0f, e.progress - pushPx / REFERENCE_LANE_LEN)
                e.y = breachY + e.progress * laneLength
                damageBastionEnemy(e, 35f + barricadeLevel * 12f, ignoreShield = true)
            }
        }
        audio.playNova()
        audio.hapticLevelUp()
        return true
    }

    fun update(rawDt: Float) {
        if (microShake > 0f) microShake = max(0f, microShake - rawDt * 24f)
        if (hitStopTimer > 0f) {
            hitStopTimer = max(0f, hitStopTimer - rawDt)
            return
        }
        val dt = min(rawDt, 0.05f) * battleSpeed
        if (statusBannerTimer > 0f) statusBannerTimer = max(0f, statusBannerTimer - rawDt)
        if (phase != BastionPhase.SIEGE) return

        waveElapsed += dt
        if (orbitalBeamCooldown > 0f) orbitalBeamCooldown = max(0f, orbitalBeamCooldown - dt)
        if (shieldOverchargeCooldown > 0f) shieldOverchargeCooldown = max(0f, shieldOverchargeCooldown - dt)
        updateCommanderCannon(dt)
        updateScrapOrbsAndZones(dt)

        // 1. Deterministic Wave Spawning
        val waveDef = BastionWaves.forWave(currentWave)
        var allGroupsDone = true
        for (gIdx in waveDef.groups.indices) {
            val g = waveDef.groups[gIdx]
            if (groupSpawned[gIdx] < g.count) {
                allGroupsDone = false
                val nextTime = g.startDelaySec + groupSpawned[gIdx] * g.intervalSec
                if (waveElapsed >= nextTime) {
                    val lane = g.lanes[groupSpawned[gIdx] % g.lanes.size]
                    spawnBastionEnemy(g.type, lane, g.bossArchetype)
                    groupSpawned[gIdx]++
                }
            }
        }

        // 2. Update Turrets + Garrisoned Hero
        updateTurrets(dt)
        updateGarrisonHero(dt)

        // 3. Update Enemies, Fortifications, Mines, Projectiles, Beams, Particles
        updateEnemies(dt)
        updateProjectiles(dt)
        updateBeamsAndParticles(dt)

        // 4. Victory / Defeat Check
        if (bastionHp <= 0f) {
            bastionHp = 0f
            phase = BastionPhase.DEFEAT
            lastFortressAttackerType?.let {
                nemesisSystem.promoteKiller(it, garrisonClass, NemesisSourceMode.GAME2_BASTION)
            }
            audio.notifyMenuOrRestState(true)
            return
        }
        val activeNem = nemesisSystem.activeNemesis
        if (activeNem != null && !nemesisSpawnedThisWave && waveElapsed >= 2.5f) {
            nemesisSpawnedThisWave = true
            spawnBastionEnemy(activeNem.enemyType, 1, null, nemesisProfile = activeNem)
            statusBannerText = "غزو النيميسيس: ${activeNem.callsign} • رتبة ${activeNem.rank}"
            statusBannerTimer = 3.0f
            audio.playNemesisInvasion()
        }
        if (allGroupsDone) {
            var anyAlive = false
            for (i in enemies.indices) {
                if (enemies[i].active) { anyAlive = true; break }
            }
            if (!anyAlive) {
                phase = BastionPhase.WAVE_CLEAR
                lastWaveClearBonus = upgrades.addVoidShards(waveDef.rewardShards)
                lastWavePerfectBonus = if (!tookHullDamageThisWave) {
                    val bonus = kotlin.math.round(waveDef.rewardShards * 0.25f).toInt().coerceAtLeast(1)
                    upgrades.addVoidShards(bonus)
                } else 0
                upgrades.recordBastionWaveCleared(currentWave)
                statusBannerText = if (lastWavePerfectBonus > 0) {
                    "تم صد الموجة $currentWave! +$lastWaveClearBonus شظية (دفاع مثالي +$lastWavePerfectBonus!)"
                } else {
                    "تم صد الموجة $currentWave! +$lastWaveClearBonus شظية"
                }
                statusBannerTimer = 2.6f
                audio.playChest()
                audio.notifyMenuOrRestState(true)
            }
        }
    }

    private fun spawnBastionEnemy(type: EnemyType, lane: Int, bossArch: BossArchetype?, nemesisProfile: NemesisProfile? = null) {
        for (i in enemies.indices) {
            val slot = enemies[i]
            if (!slot.active) {
                val scale = 1f + (currentWave - 1) * 0.14f
                slot.id = nextEnemyId++
                slot.type = type
                slot.bossArchetype = bossArch
                slot.lane = lane.coerceIn(0, 3)
                slot.progress = 0f
                slot.x = laneX(slot.lane)
                slot.y = breachY - (slot.lane * 10f)
                val nemHpMult = if (nemesisProfile != null) nemesisSystem.hpMultiplier(nemesisProfile.rank) else 1f
                val nemSpdMult = if (nemesisProfile != null) nemesisSystem.speedMultiplier(nemesisProfile.rank) else 1f
                slot.maxHp = type.baseHp * scale * (if (type == EnemyType.MEGA_BOSS) 1.35f else 1f) * nemHpMult
                slot.hp = slot.maxHp
                slot.speed = type.baseSpeed * 0.42f * nemSpdMult
                slot.radius = (if (type == EnemyType.MEGA_BOSS) 58f else type.radius * 1.1f) * (if (nemesisProfile != null) 1.35f else 1f)
                slot.damage = (if (type == EnemyType.MEGA_BOSS) 36f else 12f) + currentWave * 1.6f
                slot.slowTimer = 0f
                slot.hitFlash = 0f
                slot.attackCooldown = 0.8f
                slot.stunTimer = 0f
                slot.isNemesis = nemesisProfile != null
                slot.nemesisRank = nemesisProfile?.rank ?: 0
                slot.shieldActive = type == EnemyType.SHIELD_LANCER || type == EnemyType.ABYSSAL_VANGUARD
                slot.active = true
                return
            }
        }
    }

    private fun pickTargetEnemy(maxRange: Float, priority: BastionTargetPriority = BastionTargetPriority.FIRST): BastionEnemy? {
        if (focusedEnemyId != -1) {
            for (i in enemies.indices) {
                val e = enemies[i]
                if (e.active && e.id == focusedEnemyId && (bastionY - e.y) <= maxRange) return e
            }
        }
        var best: BastionEnemy? = null
        var bestScore = Float.NEGATIVE_INFINITY
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.active || (bastionY - e.y) > maxRange) continue
            val score = when (priority) {
                BastionTargetPriority.FIRST -> e.progress
                BastionTargetPriority.STRONGEST -> e.hp
                BastionTargetPriority.SUPPORT -> {
                    val isSupport = e.type == EnemyType.FIELD_MEDIC ||
                        e.type == EnemyType.SHIELD_LANCER ||
                        e.type == EnemyType.LASER_SNIPER ||
                        e.type == EnemyType.SPITTER ||
                        e.type == EnemyType.VOID_RAILGUNNER
                    (if (isSupport) 1_000_000f else 0f) + e.progress
                }
            }
            if (score > bestScore) {
                bestScore = score
                best = e
            }
        }
        return best
    }

    private fun updateTurrets(dt: Float) {
        for (i in turretSlots.indices) {
            val slot = turretSlots[i]
            val tType = slot.type
            if (!slot.unlocked || tType == null) continue
            if (slot.recoil > 0f) slot.recoil = max(0f, slot.recoil - dt * 6f)
            if (slot.cooldown > 0f) {
                slot.cooldown -= dt
                continue
            }
            val target = pickTargetEnemy(tType.range, slot.priority) ?: continue
            val tx = turretX(i)
            val ty = turretY(i)
            slot.aimAngle = atan2(target.y - ty, target.x - tx)
            slot.recoil = 1f
            slot.cooldown = max(0.08f, tType.fireInterval * (1f - (slot.level - 1) * 0.08f))
            val dmg = tType.baseDamage * (1f + (slot.level - 1) * 0.35f)
            val isOverclock = slot.level >= 3

            when (tType) {
                BastionTurretType.GATLING_RAIL -> {
                    spawnProjectile(tx + cos(slot.aimAngle) * 18f, ty + sin(slot.aimAngle) * 18f, cos(slot.aimAngle) * 860f, sin(slot.aimAngle) * 860f, dmg, tType.color, isMortar = false, overclocked = isOverclock)
                    audio.playShoot()
                }
                BastionTurretType.CRYO_MORTAR -> {
                    spawnProjectile(tx + cos(slot.aimAngle) * 16f, ty + sin(slot.aimAngle) * 16f, 0f, 0f, dmg, tType.color, isMortar = true, targetX = target.x, targetY = target.y, overclocked = isOverclock)
                    audio.playMortar()
                }
                BastionTurretType.TESLA_COIL -> {
                    var prevX = tx
                    var prevY = ty - 16f
                    var chained = 0
                    for (eIdx in enemies.indices) {
                        val e = enemies[eIdx]
                        if (!e.active) continue
                        val dx = e.x - target.x; val dy = e.y - target.y
                        if (dx * dx + dy * dy <= 210f * 210f) {
                            spawnBeam(prevX, prevY, e.x, e.y, tType.color, 5f, 0.18f)
                            if (isOverclock) {
                                e.stunTimer = max(e.stunTimer, 0.25f)
                            }
                            damageBastionEnemy(e, dmg, ignoreShield = false)
                            prevX = e.x; prevY = e.y
                            chained++
                            if (chained >= 4) break
                        }
                    }
                    audio.playTesla()
                }
                BastionTurretType.PIERCE_RAILGUN -> {
                    val dirX = cos(slot.aimAngle)
                    val dirY = sin(slot.aimAngle)
                    val beamLen = 1400f
                    val endX = tx + dirX * beamLen
                    val endY = ty + dirY * beamLen
                    spawnBeam(tx + dirX * 20f, ty + dirY * 20f, endX, endY, tType.color, 9f, 0.24f)
                    for (eIdx in enemies.indices) {
                        val e = enemies[eIdx]
                        if (!e.active) continue
                        val relX = e.x - tx
                        val relY = e.y - ty
                        val proj = relX * dirX + relY * dirY
                        if (proj < 0f) continue
                        val perpDist = kotlin.math.abs(relX * dirY - relY * dirX)
                        if (perpDist <= e.radius + 24f) {
                            if (isOverclock && e.shieldActive) {
                                e.shieldActive = false
                            }
                            damageBastionEnemy(e, dmg, ignoreShield = true)
                        }
                    }
                    audio.playRailgun()
                }
            }
        }
    }

    private fun updateGarrisonHero(dt: Float) {
        if (heroCooldown > 0f) {
            heroCooldown -= dt
            return
        }
        val target = pickTargetEnemy(1100f) ?: return
        val hx = VIRTUAL_W * 0.5f
        val hy = barricadeY + 185f
        heroCooldown = when (garrisonClass) {
            HeroClass.PHANTOM_STRIKER -> 0.55f
            HeroClass.CHRONO_WEAVER -> 1.45f
            else -> 0.95f
        }
        val hDmg = (28f + currentWave * 5f) * upgrades.damageMultiplier()
        val a = atan2(target.y - hy, target.x - hx)
        if (garrisonClass == HeroClass.CHRONO_WEAVER) {
            target.slowTimer = max(target.slowTimer, 2.2f)
        } else if (garrisonClass == HeroClass.MECH_ARTIFICER) {
            barricadeHp = min(barricadeMaxHp, barricadeHp + 8f)
        }
        spawnProjectile(hx + cos(a) * 16f, hy + sin(a) * 16f, cos(a) * 820f, sin(a) * 820f, hDmg, garrisonClass.accentColor, isMortar = false)
    }

    private fun updateEnemies(dt: Float) {
        val stopProgress = if (barricadeHp > 0f) 0.96f else 1.04f
        val rangedStopProgress = 0.48f
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.active) continue
            if (e.hitFlash > 0f) e.hitFlash = max(0f, e.hitFlash - dt)
            if (e.slowTimer > 0f) e.slowTimer = max(0f, e.slowTimer - dt)
            if (e.stunTimer > 0f) {
                e.stunTimer = max(0f, e.stunTimer - dt)
                continue
            }

            // Stasis Strip slowing
            val inStasis = stasisLevel > 0 && e.y in stasisY1..stasisY2
            val slowMult = if (e.slowTimer > 0f || inStasis) 0.55f else 1.0f

            // Auto-Minefield detonation
            for (m in mines) {
                if (m.armed && m.lane == e.lane && kotlin.math.abs(e.y - m.y) <= e.radius + 24f) {
                    m.armed = false
                    spawnParticle(m.x, m.y, 0f, 0f, 95f, 0xFF22D3EE.toInt(), 0.3f, isRing = true)
                    damageBastionEnemy(e, 75f + minefieldLevel * 45f, ignoreShield = true)
                }
            }

            // Field Medic periodic heal
            if (e.type == EnemyType.FIELD_MEDIC) {
                e.attackCooldown -= dt
                if (e.attackCooldown <= 0f) {
                    e.attackCooldown = 1.8f
                    for (j in enemies.indices) {
                        val ally = enemies[j]
                        if (ally.active && kotlin.math.hypot(ally.x - e.x, ally.y - e.y) <= 160f) {
                            ally.hp = min(ally.maxHp, ally.hp + ally.maxHp * 0.12f)
                        }
                    }
                }
            }

            val targetStop = if (e.type == EnemyType.LASER_SNIPER || e.type == EnemyType.SPITTER || e.type == EnemyType.VOID_RAILGUNNER) {
                rangedStopProgress
            } else {
                stopProgress
            }

            if (e.progress < targetStop) {
                e.progress = min(targetStop, e.progress + (e.speed * slowMult / REFERENCE_LANE_LEN) * dt)
                e.y = breachY + e.progress * laneLength
            } else {
                e.attackCooldown -= dt
                if (e.attackCooldown <= 0f) {
                    e.attackCooldown = 1.15f
                    if (e.progress < stopProgress - 0.05f) {
                        // Ranged enemy shot downward (+Y)
                        spawnProjectile(e.x, e.y + 18f, 0f, 480f, e.damage, 0xFFFF2A4B.toInt(), isMortar = false, isEnemy = true)
                    } else {
                        // Melee / Volatile breach hit
                        applyFortressDamage(e.damage, e.type)
                        if (e.type == EnemyType.VOLATILE_RUNNER) {
                            spawnParticle(e.x, e.y, 0f, 0f, 80f, 0xFFFF7A00.toInt(), 0.3f, isRing = true)
                            e.active = false
                        }
                    }
                }
            }
        }
    }

    private fun applyFortressDamage(amount: Float, attackerType: EnemyType? = null) {
        if (attackerType != null) lastFortressAttackerType = attackerType
        if (barricadeHp > 0f) {
            barricadeHp = max(0f, barricadeHp - amount)
            audio.playBarricadeHit()
        } else {
            tookHullDamageThisWave = true
            bastionHp = max(0f, bastionHp - amount)
            audio.playHurt()
        }
    }

    private fun damageBastionEnemy(e: BastionEnemy, amount: Float, ignoreShield: Boolean) {
        if (!e.active) return
        val dmg = if (e.shieldActive && !ignoreShield) amount * 0.45f else amount
        e.hp -= dmg
        e.hitFlash = 0.05f
        if (e.hp <= 0f) {
            e.active = false
            waveKills++
            if (focusedEnemyId == e.id) focusedEnemyId = -1
            spawnParticle(e.x, e.y, 0f, 0f, e.radius * 1.4f, e.type.color, 0.25f, isRing = true)
            // 3-shard death shatter + deck scorch mark
            for (s in 0 until 3) {
                val sa = s * 2.1f + 0.4f
                spawnParticle(e.x, e.y, cos(sa) * 140f, sin(sa) * 140f, 6f, e.type.color, 0.28f, isRing = false)
            }
            spawnScorch(e.x, e.y, e.radius * 1.1f)
            // Burst 1-3 Gold Scrap Orbs
            val orbCount = if (e.isBoss) 3 else if (e.type == EnemyType.BRUTE || e.type == EnemyType.SHIELD_LANCER) 2 else 1
            val orbVal = if (e.isBoss) 45 else 14 + currentWave
            for (o in 0 until orbCount) {
                spawnScrapOrb(e.x + (o - 1) * 14f, e.y, orbVal)
            }
            if (e.isBoss) {
                hitStopTimer = 0.025f
                microShake = 8f
            }
            audio.playShatter()
            if (e.isNemesis) {
                val bounty = nemesisSystem.recordVengeanceKill()
                if (bounty > 0) {
                    upgrades.addVoidShards(bounty)
                    statusBannerText = "انتقام! هُزم النيميسيس +$bounty شظية"
                    statusBannerTimer = 2.8f
                }
            }
            if (e.type == EnemyType.MITOSIS_SPLITTER) {
                // Spawn 1 mini Swarmer split
                spawnBastionEnemy(EnemyType.SWARMER, e.lane, null)
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        for (i in projectiles.indices) {
            val p = projectiles[i]
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) { p.active = false; continue }

            if (p.isMortar) {
                p.arcProgress = min(1f, p.arcProgress + dt * 1.25f)
                p.x = p.startX + (p.targetX - p.startX) * p.arcProgress
                p.y = p.startY + (p.targetY - p.startY) * p.arcProgress
                if (p.arcProgress >= 1f) {
                    p.active = false
                    spawnParticle(p.targetX, p.targetY, 0f, 0f, 115f, p.color, 0.32f, isRing = true)
                    for (eIdx in enemies.indices) {
                        val e = enemies[eIdx]
                        if (!e.active) continue
                        val dx = e.x - p.targetX; val dy = e.y - p.targetY
                        if (dx * dx + dy * dy <= 115f * 115f) {
                            e.slowTimer = max(e.slowTimer, if (p.overclocked) 3.5f else 2.0f)
                            val pushPx = if (e.isBoss) 6f else 22f
                            e.progress = max(0f, e.progress - pushPx / REFERENCE_LANE_LEN)
                            e.y = breachY + e.progress * laneLength
                            damageBastionEnemy(e, p.damage, ignoreShield = true) // lands behind frontal shields!
                        }
                    }
                    if (p.overclocked) {
                        spawnFrostZone(p.targetX, p.targetY)
                    }
                }
                continue
            }

            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.x < -60f || p.x > VIRTUAL_W + 60f || p.y < breachY - 120f || p.y > worldHeight + 60f) {
                p.active = false
                continue
            }

            if (p.isEnemy) {
                val wallY = if (barricadeHp > 0f) barricadeY else bastionY
                if (p.y >= wallY - 12f) {
                    applyFortressDamage(p.damage)
                    p.active = false
                }
            } else {
                for (eIdx in enemies.indices) {
                    val e = enemies[eIdx]
                    if (!e.active) continue
                    val dx = p.x - e.x; val dy = p.y - e.y
                    val rSum = e.radius + 10f
                    if (dx * dx + dy * dy <= rSum * rSum) {
                        damageBastionEnemy(e, p.damage, ignoreShield = p.overclocked)
                        p.active = false
                        break
                    }
                }
            }
        }
    }

    private fun updateBeamsAndParticles(dt: Float) {
        for (i in beams.indices) {
            val b = beams[i]
            if (b.active) {
                b.life -= dt
                if (b.life <= 0f) b.active = false
            }
        }
        for (i in particles.indices) {
            val pt = particles[i]
            if (pt.active) {
                pt.life -= dt
                if (pt.life <= 0f) pt.active = false
            }
        }
    }

    private fun spawnProjectile(
        x: Float, y: Float, vx: Float, vy: Float, damage: Float, color: Int,
        isMortar: Boolean, targetX: Float = 0f, targetY: Float = 0f, isEnemy: Boolean = false,
        overclocked: Boolean = false
    ) {
        for (i in projectiles.indices) {
            val p = projectiles[i]
            if (!p.active) {
                p.x = x; p.y = y; p.startX = x; p.startY = y
                p.vx = vx; p.vy = vy
                p.targetX = targetX; p.targetY = targetY
                p.damage = damage; p.color = color
                p.isMortar = isMortar; p.isEnemy = isEnemy; p.overclocked = overclocked
                p.arcProgress = 0f; p.life = 2.4f; p.active = true
                return
            }
        }
    }

    private fun spawnBeam(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float, duration: Float) {
        for (i in beams.indices) {
            val b = beams[i]
            if (!b.active) {
                b.x1 = x1; b.y1 = y1; b.x2 = x2; b.y2 = y2
                b.color = color; b.width = width; b.life = duration; b.maxLife = duration; b.active = true
                return
            }
        }
    }

    private fun spawnParticle(x: Float, y: Float, vx: Float, vy: Float, radius: Float, color: Int, duration: Float, isRing: Boolean) {
        for (i in particles.indices) {
            val pt = particles[i]
            if (!pt.active) {
                pt.x = x; pt.y = y; pt.vx = vx; pt.vy = vy
                pt.radius = radius; pt.color = color; pt.life = duration; pt.maxLife = duration
                pt.isRing = isRing; pt.active = true
                return
            }
        }
    }

    fun saveState() {
        val root = JSONObject()
        root.put("currentWave", currentWave)
        root.put("hullLevel", hullLevel)
        root.put("barricadeLevel", barricadeLevel)
        root.put("stasisLevel", stasisLevel)
        root.put("minefieldLevel", minefieldLevel)
        root.put("startingScrapLevel", startingScrapLevel)
        root.put("commanderLevel", commanderLevel)
        root.put("garrisonClass", garrisonClass.id)
        val arr = JSONArray()
        for (s in turretSlots) {
            val o = JSONObject()
            o.put("u", s.unlocked)
            o.put("t", s.type?.id ?: "")
            o.put("l", s.level)
            o.put("p", s.priority.ordinal)
            arr.put(o)
        }
        root.put("turrets", arr)
        context.getSharedPreferences("bastion_state_v1", Context.MODE_PRIVATE)
            .edit().putString("state", root.toString()).apply()
    }

    private fun loadState() {
        val raw = context.getSharedPreferences("bastion_state_v1", Context.MODE_PRIVATE)
            .getString("state", null) ?: return
        try {
            val root = JSONObject(raw)
            currentWave = root.optInt("currentWave", 1).coerceIn(1, 20)
            hullLevel = root.optInt("hullLevel", 1).coerceIn(1, 7)
            barricadeLevel = root.optInt("barricadeLevel", 1).coerceIn(1, 7)
            stasisLevel = root.optInt("stasisLevel", 0).coerceIn(0, 5)
            minefieldLevel = root.optInt("minefieldLevel", 0).coerceIn(0, 5)
            startingScrapLevel = root.optInt("startingScrapLevel", 0).coerceIn(0, 5)
            commanderLevel = root.optInt("commanderLevel", 1).coerceIn(1, 5)
            val gId = root.optString("garrisonClass", HeroClass.CYBER_VANGUARD.id)
            garrisonClass = HeroClass.entries.firstOrNull { it.id == gId } ?: HeroClass.CYBER_VANGUARD
            val arr = root.optJSONArray("turrets")
            if (arr != null) {
                for (i in 0 until min(arr.length(), turretSlots.size)) {
                    val o = arr.optJSONObject(i) ?: continue
                    turretSlots[i].unlocked = o.optBoolean("u", i < 2)
                    val tId = o.optString("t", "")
                    turretSlots[i].type = BastionTurretType.entries.firstOrNull { it.id == tId }
                    turretSlots[i].level = o.optInt("l", 0)
                    val pIdx = o.optInt("p", 0).coerceIn(0, BastionTargetPriority.entries.size - 1)
                    turretSlots[i].priority = BastionTargetPriority.entries[pIdx]
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun updateCommanderCannon(dt: Float) {
        if (commanderRecoil > 0f) commanderRecoil = max(0f, commanderRecoil - dt * 6.5f)
        if (commanderCooldown > 0f) commanderCooldown = max(0f, commanderCooldown - dt)
        if (commanderHolding) {
            if (currentWave == 1) onboardingCannonHoldSec += dt
            if (commanderCooldown <= 0f) {
                commanderCooldown = 0.22f
                commanderRecoil = 1f
                val dmg = 22f + (commanderLevel - 1) * 10f
                val ca = cos(commanderAimAngle)
                val sa = sin(commanderAimAngle)
                spawnProjectile(
                    commanderX + ca * 26f, commanderY + sa * 26f,
                    ca * 1120f, sa * 1120f,
                    dmg, 0xFF00E5FF.toInt(), isMortar = false, overclocked = true
                )
                audio.playShoot()
            }
        }
    }

    private fun updateScrapOrbsAndZones(dt: Float) {
        for (i in scrapOrbs.indices) {
            val orb = scrapOrbs[i]
            if (!orb.active) continue
            if (orb.bounceTimer > 0f) {
                orb.bounceTimer -= dt
                orb.x += orb.vx * dt
                orb.y += orb.vy * dt
                orb.vy += 420f * dt
            } else {
                val tx = VIRTUAL_W * 0.65f
                val ty = safeTopVirtual + 28f
                val dx = tx - orb.x
                val dy = ty - orb.y
                val d = kotlin.math.hypot(dx, dy)
                if (d <= 28f) {
                    orb.active = false
                    battleScrap += orb.value
                    scrapEarnedThisWave += orb.value
                    audio.playScrapChime(scrapChimeCombo++)
                } else {
                    orb.x += (dx / d) * 980f * dt
                    orb.y += (dy / d) * 980f * dt
                }
            }
        }
        for (i in scorchMarks.indices) {
            val sc = scorchMarks[i]
            if (sc.active) {
                sc.life -= dt
                if (sc.life <= 0f) sc.active = false
            }
        }
        for (i in frostZones.indices) {
            val fz = frostZones[i]
            if (!fz.active) continue
            fz.life -= dt
            if (fz.life <= 0f) { fz.active = false; continue }
            for (ei in enemies.indices) {
                val e = enemies[ei]
                if (!e.active) continue
                val dx = e.x - fz.x; val dy = e.y - fz.y
                if (dx * dx + dy * dy <= fz.radius * fz.radius) {
                    e.slowTimer = max(e.slowTimer, 0.6f)
                }
            }
        }
    }

    private fun spawnScrapOrb(x: Float, y: Float, value: Int) {
        for (i in scrapOrbs.indices) {
            val orb = scrapOrbs[i]
            if (!orb.active) {
                orb.x = x; orb.y = y
                orb.vx = (Random.nextFloat() - 0.5f) * 140f
                orb.vy = -160f - Random.nextFloat() * 80f
                orb.value = value; orb.bounceTimer = 0.35f; orb.active = true
                return
            }
        }
    }

    private fun spawnScorch(x: Float, y: Float, radius: Float) {
        for (i in scorchMarks.indices) {
            val sc = scorchMarks[i]
            if (!sc.active) {
                sc.x = x; sc.y = y; sc.radius = radius
                sc.life = 4.0f; sc.maxLife = 4.0f; sc.active = true
                return
            }
        }
    }

    private fun spawnFrostZone(x: Float, y: Float) {
        for (i in frostZones.indices) {
            val fz = frostZones[i]
            if (!fz.active) {
                fz.x = x; fz.y = y; fz.radius = 95f; fz.life = 3.5f; fz.active = true
                return
            }
        }
    }
}
