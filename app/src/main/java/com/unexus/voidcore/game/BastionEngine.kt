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
        const val MAX_TURRETS = 6
        const val MAX_ENEMIES = 96
        const val MAX_PROJECTILES = 140
        const val MAX_BEAMS = 24
        const val MAX_PARTICLES = 120
        const val BASTION_X = 135f
        const val BARRICADE_X = 275f
        const val STASIS_X1 = 300f
        const val STASIS_X2 = 460f
        const val SPAWN_X = 1120f
    }

    var worldWidth = 1080f
    var worldHeight = 1920f

    var phase = BastionPhase.PREP
        private set
    var currentWave = 1
        private set
    var battleSpeed = 1 // 1x or 2x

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
    val mines = Array(3) { BastionMine(x = 345f, y = 0f, lane = it, armed = false) }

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

    fun laneY(lane: Int, h: Float = worldHeight): Float {
        val top = h * 0.34f
        val span = h * 0.38f
        return top + (lane.coerceIn(0, 2) / 2f) * span
    }

    fun turretX(slotIdx: Int): Float = BASTION_X + (slotIdx % 2) * 38f - 18f
    fun turretY(slotIdx: Int, h: Float = worldHeight): Float {
        val baseTop = h * 0.28f
        return baseTop + (slotIdx / 2) * (h * 0.14f)
    }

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

    fun startPrepForWave(waveNum: Int) {
        currentWave = waveNum.coerceIn(1, 20)
        phase = BastionPhase.PREP
        orbitalTargetingActive = false
        focusedEnemyId = -1
        for (i in enemies.indices) enemies[i].active = false
        for (i in projectiles.indices) projectiles[i].active = false
        for (i in beams.indices) beams[i].active = false
        for (i in particles.indices) particles[i].active = false
        recomputeFortressStats(resetHp = true)
        rearmMines()
    }

    private fun rearmMines() {
        for (i in mines.indices) {
            mines[i].lane = i
            mines[i].x = 345f
            mines[i].y = laneY(i)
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

    fun unlockTurretSlot(slotIdx: Int, initialType: BastionTurretType = BastionTurretType.GATLING_RAIL): Boolean {
        val slot = turretSlots.getOrNull(slotIdx) ?: return false
        if (slot.unlocked) return false
        val cost = BastionPricing.costForLevel(120, slotIdx - 1)
        if (!upgrades.spendVoidShards(cost)) return false
        slot.unlocked = true
        slot.type = initialType
        slot.level = 1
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
            if (!upgrades.spendVoidShards(cost)) return false
            slot.type = targetType
            slot.level = 1
            saveState()
            audio.playUnlock()
            true
        } else {
            if (slot.level >= 7) return false
            val cost = BastionPricing.costForLevel(targetType.baseCost, slot.level)
            if (!upgrades.spendVoidShards(cost)) return false
            slot.level++
            saveState()
            audio.playUnlock()
            true
        }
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
        upgrades.addVoidShards(refund)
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
        spawnBeam(tx, 0f, tx, worldHeight, 0xFF38BDF8.toInt(), 32f, 0.45f)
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
        return true
    }

    fun triggerShieldOvercharge(): Boolean {
        if (phase != BastionPhase.SIEGE || shieldOverchargeCooldown > 0f) return false
        shieldOverchargeCooldown = shieldOverchargeMaxCd
        barricadeHp = min(barricadeMaxHp, barricadeHp + barricadeMaxHp * 0.40f)
        spawnParticle(BARRICADE_X, worldHeight * 0.52f, 0f, 0f, 220f, 0xFF22D3EE.toInt(), 0.35f, isRing = true)
        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.active && e.x < BARRICADE_X + 260f) {
                e.x += if (e.isBoss) 45f else 125f
                damageBastionEnemy(e, 35f + barricadeLevel * 12f, ignoreShield = true)
            }
        }
        audio.playNova()
        audio.hapticLevelUp()
        return true
    }

    fun update(rawDt: Float) {
        val dt = min(rawDt, 0.05f) * battleSpeed
        if (statusBannerTimer > 0f) statusBannerTimer = max(0f, statusBannerTimer - rawDt)
        if (phase != BastionPhase.SIEGE) return

        waveElapsed += dt
        if (orbitalBeamCooldown > 0f) orbitalBeamCooldown = max(0f, orbitalBeamCooldown - dt)
        if (shieldOverchargeCooldown > 0f) shieldOverchargeCooldown = max(0f, shieldOverchargeCooldown - dt)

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
                    "تم صد الموجة $currentWave! +$lastWaveClearBonus 🔮 (دفاع مثالي +$lastWavePerfectBonus!)"
                } else {
                    "تم صد الموجة $currentWave! +$lastWaveClearBonus 🔮"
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
                slot.lane = lane
                slot.x = SPAWN_X + (lane * 18f)
                slot.y = laneY(lane)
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
                if (e.active && e.id == focusedEnemyId && e.x - BASTION_X <= maxRange) return e
            }
        }
        var best: BastionEnemy? = null
        var bestScore = Float.NEGATIVE_INFINITY
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.active || e.x - BASTION_X > maxRange) continue
            val score = when (priority) {
                BastionTargetPriority.FIRST -> -e.x
                BastionTargetPriority.STRONGEST -> e.hp
                BastionTargetPriority.SUPPORT -> {
                    val isSupport = e.type == EnemyType.FIELD_MEDIC ||
                        e.type == EnemyType.SHIELD_LANCER ||
                        e.type == EnemyType.LASER_SNIPER ||
                        e.type == EnemyType.SPITTER ||
                        e.type == EnemyType.VOID_RAILGUNNER
                    (if (isSupport) 1_000_000f else 0f) - e.x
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
                    spawnProjectile(tx + 18f, ty, cos(slot.aimAngle) * 860f, sin(slot.aimAngle) * 860f, dmg, tType.color, isMortar = false, overclocked = isOverclock)
                    audio.playShoot()
                }
                BastionTurretType.CRYO_MORTAR -> {
                    spawnProjectile(tx + 16f, ty, 0f, 0f, dmg, tType.color, isMortar = true, targetX = target.x, targetY = target.y, overclocked = isOverclock)
                    audio.playMortar()
                }
                BastionTurretType.TESLA_COIL -> {
                    var prevX = tx + 16f
                    var prevY = ty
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
        val target = pickTargetEnemy(1150f) ?: return
        val hx = BASTION_X
        val hy = worldHeight * 0.20f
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
        spawnProjectile(hx + 16f, hy, cos(a) * 820f, sin(a) * 820f, hDmg, garrisonClass.accentColor, isMortar = false)
    }

    private fun updateEnemies(dt: Float) {
        val stopX = if (barricadeHp > 0f) BARRICADE_X + 26f else BASTION_X + 34f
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
            val inStasis = stasisLevel > 0 && e.x in STASIS_X1..STASIS_X2
            val slowMult = if (e.slowTimer > 0f || inStasis) 0.55f else 1.0f

            // Auto-Minefield detonation
            for (m in mines) {
                if (m.armed && m.lane == e.lane && kotlin.math.abs(e.x - m.x) <= e.radius + 24f) {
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
                        if (ally.active && kotlin.math.abs(ally.x - e.x) <= 160f) {
                            ally.hp = min(ally.maxHp, ally.hp + ally.maxHp * 0.12f)
                        }
                    }
                }
            }

            val rangedStop = if (e.type == EnemyType.LASER_SNIPER || e.type == EnemyType.SPITTER || e.type == EnemyType.VOID_RAILGUNNER) {
                stopX + 360f
            } else {
                stopX
            }

            if (e.x > rangedStop) {
                e.x -= e.speed * slowMult * dt
            } else {
                e.attackCooldown -= dt
                if (e.attackCooldown <= 0f) {
                    e.attackCooldown = 1.15f
                    if (e.x > stopX + 40f) {
                        // Ranged enemy shot
                        spawnProjectile(e.x - 16f, e.y, -480f, 0f, e.damage, 0xFFFF2A4B.toInt(), isMortar = false, isEnemy = true)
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
            if (focusedEnemyId == e.id) focusedEnemyId = -1
            spawnParticle(e.x, e.y, 0f, 0f, e.radius * 1.4f, e.type.color, 0.25f, isRing = true)
            audio.playShatter()
            if (e.isNemesis) {
                val bounty = nemesisSystem.recordVengeanceKill()
                if (bounty > 0) {
                    upgrades.addVoidShards(bounty)
                    statusBannerText = "انتقام! هُزم النيميسيس +$bounty 🔮"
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
                val arcLift = sin(p.arcProgress * kotlin.math.PI.toFloat()) * 130f
                p.y = p.startY + (p.targetY - p.startY) * p.arcProgress - arcLift
                if (p.arcProgress >= 1f) {
                    p.active = false
                    spawnParticle(p.targetX, p.targetY, 0f, 0f, 115f, p.color, 0.32f, isRing = true)
                    for (eIdx in enemies.indices) {
                        val e = enemies[eIdx]
                        if (!e.active) continue
                        val dx = e.x - p.targetX; val dy = e.y - p.targetY
                        if (dx * dx + dy * dy <= 115f * 115f) {
                            e.slowTimer = max(e.slowTimer, if (p.overclocked) 3.5f else 2.0f)
                            damageBastionEnemy(e, p.damage, ignoreShield = true) // lands behind frontal shields!
                        }
                    }
                }
                continue
            }

            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.x > SPAWN_X + 100f || p.x < 0f) { p.active = false; continue }

            if (p.isEnemy) {
                val wallX = if (barricadeHp > 0f) BARRICADE_X else BASTION_X
                if (p.x <= wallX + 12f) {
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
}
