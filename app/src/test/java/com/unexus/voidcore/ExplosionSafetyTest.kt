package com.unexus.voidcore

import com.unexus.voidcore.game.ApexRelicOption
import com.unexus.voidcore.game.ApexRelicType
import com.unexus.voidcore.game.ArenaProp
import com.unexus.voidcore.game.BossArchetype
import com.unexus.voidcore.game.CursedDealType
import com.unexus.voidcore.game.DifficultyTier
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.GameChapter
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.HeroClass
import com.unexus.voidcore.game.LocalCoopManager
import com.unexus.voidcore.game.MysteryWeapon
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.ProceduralEntityRenderer
import com.unexus.voidcore.game.PropType
import com.unexus.voidcore.game.ShipSkin
import com.unexus.voidcore.game.SkillRegistry
import com.unexus.voidcore.game.SpriteCache
import com.unexus.voidcore.game.UpgradeSystem
import com.unexus.voidcore.game.WeaponEvolution
import com.unexus.voidcore.game.WeaponRegistry
import com.unexus.voidcore.game.ArmoryUpgrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExplosionSafetyTest {

    @Test
    fun stressTestBarrelsEmpAndCoopCleanup() {
        val context = RuntimeEnvironment.getApplication()
        val audio = ProceduralAudio(context)
        val upgrades = UpgradeSystem(context)
        val coop = LocalCoopManager(context)
        val engine = GameEngine(upgrades, audio).apply { coopManager = coop }

        engine.startNewRun()
        engine.corpseExplosion = true

        // Spawn 45 enemies + 10 adjacent explosive barrels + EMP bomb at player position
        for (i in 1..45) {
            engine.enemies.add(Enemy(i, EnemyType.SWARMER, (i % 7) * 35f, (i / 7) * 35f, 15f, 15f, 165f, 20f))
        }
        val barrels = (1..10).map { idx ->
            ArenaProp(idx, PropType.PLASMA_BARREL, idx * 18f, 0f, hp = 10f)
        }
        engine.arenaProps.addAll(barrels)
        engine.arenaProps.add(ArenaProp(99, PropType.EMP_BOMB, 0f, 0f))

        // Trigger all barrels in a single tick (should be capped & never throw ConcurrentModificationException)
        for (b in barrels) {
            engine.detonateBarrel(b)
        }

        for (step in 0 until 120) {
            engine.update(0.016f)
            assertTrue(engine.particles.size <= GameEngine.MAX_PARTICLES)
        }

        coop.stop()
        audio.release()
    }

    @Test
    fun verifyFiveMinuteBossStallPreventsDuplicateBossesAndWaveAdvance() {
        val context = RuntimeEnvironment.getApplication()
        val audio = ProceduralAudio(context)
        var bossPhaseStartedCount = 0
        var bossPhaseEndedCount = 0
        audio.onBossPhaseStart = { bossPhaseStartedCount++ }
        audio.onBossPhaseEnd = { bossPhaseEndedCount++ }

        val upgrades = UpgradeSystem(context)
        val engine = GameEngine(upgrades, audio)

        engine.startNewRun()
        engine.maxHp = 999_999f
        engine.hp = 999_999f
        engine.damage = 0f // Zero damage so Boss stays alive for 5+ minutes

        // Trigger Boss 1 at Chapter 1's 80 kills milestone
        assertEquals(80, engine.nextBossKillMilestone)
        engine.kills = 80
        engine.update(0.05f)
        val lockedWave = engine.wave

        assertTrue(engine.isBossPhaseActive)
        assertEquals(1, engine.enemies.count { it.isBoss })
        assertEquals(1, bossPhaseStartedCount)

        // Stall Boss fight for 310 seconds (> 5 minutes = 6200 frames at 0.05s)
        for (tick in 0 until 6200) {
            engine.update(0.05f)
            engine.hp = engine.maxHp
            assertEquals("Wave must stay locked during Boss Phase", lockedWave, engine.wave)
            assertEquals("Kill milestone must stay frozen at 80 during Boss 1", 80, engine.nextBossKillMilestone)
            assertTrue("Boss Phase must stay active", engine.isBossPhaseActive)
            assertEquals("Strictly ONE Boss may exist", 1, engine.enemies.count { it.isBoss })
            assertTrue("Support minions must be capped <= 6", engine.enemies.count { !it.isBoss } <= 6)
        }

        // Now defeat Boss 1 and verify 2.5s victory breather -> milestone advances to 300
        val boss = engine.enemies.first { it.isBoss }
        engine.enemies.removeAll { !it.isBoss }
        boss.hp = 1f
        boss.actionState = 0
        engine.damage = 500f
        engine.pierce = 10
        engine.playerX = boss.x - 160f
        engine.playerY = boss.y
        engine.fireCooldown = 0f

        var steps = 0
        while (engine.isBossPhaseActive && steps < 60) {
            engine.update(0.05f)
            steps++
        }

        assertFalse(engine.isBossPhaseActive)
        assertEquals(1, bossPhaseEndedCount)
        assertEquals(190, engine.nextBossKillMilestone)
        assertTrue(engine.bossChests.isNotEmpty())
        assertTrue(engine.bossVictoryRestTimer > 0f)
        assertEquals("Wave stays locked during 2.5s victory breather", lockedWave, engine.wave)

        // Advance past the 2.5s victory breather (keep player away from BossChest so it stays on floor)
        engine.playerX = boss.x + 500f
        for (tick in 0 until 60) {
            engine.update(0.05f)
        }
        assertEquals("Wave advances after victory breather", lockedWave + 1, engine.wave)

        // Trigger Boss 2 at 300 kills milestone
        engine.kills = 300
        engine.update(0.05f)
        assertTrue("Boss 2 must trigger at 300 kills", engine.isBossPhaseActive)
        assertEquals("Strictly ONE Boss 2 may exist", 1, engine.enemies.count { it.isBoss })

        audio.release()
    }

    @Test
    fun verifyBuildCapAndMaxedFallback() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        upgrades.recordRunEnd(50_000, 10, 100)
        for (w in MysteryWeapon.entries) upgrades.buyWeaponUnlock(w)

        // 3 Active Weapons (all Lv 5) + 3 Passives (all Lv 5) for CYBER_VANGUARD
        val fullWeapons = mapOf(
            MysteryWeapon.PLASMA_BROADSWORD to 5,
            MysteryWeapon.AEGIS_ORBITALS to 5,
            MysteryWeapon.KINETIC_SHOTGUN to 5
        )
        val fullPassives = mapOf(
            "titan_plating" to 5,
            "thorns_matrix" to 5,
            "unstoppable_momentum" to 5
        )

        val maxedDraft = upgrades.rollDraftOptions(
            activeWeaponLevels = fullWeapons,
            multishotCount = 1,
            ownedPassives = fullPassives.keys,
            evolvedWeapons = WeaponEvolution.entries.toSet(),
            banishedIds = emptySet(),
            ownedPassiveLevels = fullPassives,
            playerClass = HeroClass.CYBER_VANGUARD
        )
        assertEquals("Maxed-out build must still return 3 fallback cards", 3, maxedDraft.size)
        assertTrue(
            "All returned cards must be fallbacks when 3+3 slots are maxed",
            maxedDraft.all { it.id.startsWith("fallback_") }
        )

        // 3 Weapons (Lv 1) + 3 Passives (Lv 1) -> must never offer a 4th weapon or 4th passive
        val partialFullWeapons = mapOf(
            MysteryWeapon.PLASMA_BROADSWORD to 1,
            MysteryWeapon.AEGIS_ORBITALS to 1,
            MysteryWeapon.KINETIC_SHOTGUN to 1
        )
        val partialFullPassives = mapOf(
            "titan_plating" to 1,
            "thorns_matrix" to 1,
            "unstoppable_momentum" to 1
        )
        for (trial in 0 until 25) {
            val cards = upgrades.rollDraftOptions(
                activeWeaponLevels = partialFullWeapons,
                multishotCount = 1,
                ownedPassives = partialFullPassives.keys,
                evolvedWeapons = WeaponEvolution.entries.toSet(),
                banishedIds = emptySet(),
                ownedPassiveLevels = partialFullPassives,
                playerClass = HeroClass.CYBER_VANGUARD
            )
            assertEquals(3, cards.size)
            for (c in cards) {
                if (c.weapon != null) {
                    assertTrue("Must not offer a 4th weapon", partialFullWeapons.containsKey(c.weapon))
                } else if (c.evolution == null && !c.id.startsWith("fallback_")) {
                    assertTrue("Must not offer a 4th passive", partialFullPassives.containsKey(c.id))
                }
            }
        }
    }

    @Test
    fun verifyStrictClassExclusivityAndApexRelics() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        upgrades.recordRunEnd(50_000, 10, 100)
        for (w in MysteryWeapon.entries) upgrades.buyWeaponUnlock(w)

        for (cls in HeroClass.entries) {
            for (trial in 0 until 20) {
                val cards = upgrades.rollDraftOptions(
                    activeWeaponLevels = emptyMap(),
                    multishotCount = 1,
                    ownedPassives = emptySet(),
                    evolvedWeapons = emptySet(),
                    banishedIds = emptySet(),
                    ownedPassiveLevels = emptyMap(),
                    playerClass = cls
                )
                for (c in cards) {
                    c.weapon?.let { assertEquals("Weapon ${it.name} leaked into ${cls.name}", cls, it.ownerClass) }
                    c.evolution?.let { assertEquals("Evolution ${it.name} leaked into ${cls.name}", cls, it.baseWeapon.ownerClass) }
                    if (c.ownerClass != null) {
                        assertEquals("Passive ${c.id} leaked into ${cls.name}", cls, c.ownerClass)
                    }
                }
            }
        }

        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()
        assertEquals(15, BossArchetype.entries.size)

        // Test Apex Relics: AI Phantom Tier Upgrade, Ultimate, Awakening
        engine.applyApexRelic(ApexRelicOption(ApexRelicType.SUMMON_CLONE, "Clone", "Desc", "[CLONE]", 0xFF8B5CF6.toInt()))
        assertEquals(2, engine.supportManager.phantomTier)
        engine.applyApexRelic(ApexRelicOption(ApexRelicType.SUMMON_CLONE, "Clone 2", "Desc", "[CLONE]", 0xFF8B5CF6.toInt()))
        assertEquals(3, engine.supportManager.phantomTier)

        engine.applyApexRelic(ApexRelicOption(ApexRelicType.CLASS_ULTIMATE, "Ult", "Desc", "[ULT]", 0xFFF59E0B.toInt()))
        assertEquals(1, engine.ultimateLevel)
        assertTrue(engine.triggerUltimate())

        engine.applyApexRelic(
            ApexRelicOption(
                ApexRelicType.CURSED_DEAL,
                "Glass Cannon",
                "Desc",
                "[CURSE]",
                0xFFEF4444.toInt(),
                cursedDeal = CursedDealType.GLASS_CANNON
            )
        )
        assertEquals(CursedDealType.GLASS_CANNON, engine.activeCursedDeal)
        audio.release()
    }

    @Test
    fun verifyFiveErasSplitterCapEnemyCapAndBossIntro() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        // 1. Era Retirement: 20 Era enemies (4 per Era), strictly filtered by currentEra in Endless rotation
        assertEquals(20, EnemyType.entries.count { it.era in 1..5 })
        engine.currentChapter = GameChapter.ENDLESS
        for (era in 1..5) {
            engine.bossesSlainThisRun = (era - 1) * 3
            assertEquals(era, engine.currentEra)
            for (trial in 0 until 20) {
                val picked = engine.pickEnemyTypeForWave()
                assertEquals("Era $era must only spawn Era $era enemies", era, picked.era)
            }
        }
        engine.currentChapter = GameChapter.SECTOR_BREACH

        // 2. 45-Enemy Cap
        engine.bossesSlainThisRun = 0
        for (i in 0 until 60) {
            engine.spawnEnemy(EnemyType.SWARMER, allowElite = false)
        }
        assertTrue("Active non-boss enemies must never exceed 45", engine.enemies.count { !it.isDead && !it.isBoss } <= 45)

        // 3. 1-Generation Splitter Cap
        engine.enemies.clear()
        val parent = Enemy(9001, EnemyType.MITOSIS_SPLITTER, 200f, 0f, 10f, 50f, 120f, 28f)
        engine.enemies.add(parent)
        // Kill parent via huge damage -> should spawn 2 splitGeneration = 1 copies
        val method = GameEngine::class.java.getDeclaredMethod(
            "damageEnemy",
            Enemy::class.java, Float::class.javaPrimitiveType, Boolean::class.javaPrimitiveType,
            Float::class.javaPrimitiveType, Float::class.javaPrimitiveType, String::class.java
        )
        method.isAccessible = true
        method.invoke(engine, parent, 999f, false, 0f, 0f, "test")
        engine.update(0.016f)
        val gen1Children = engine.enemies.filter { !it.isDead && it.type == EnemyType.MITOSIS_SPLITTER && it.splitGeneration == 1 }
        assertEquals("Gen-0 splitter must spawn 2 Gen-1 copies", 2, gen1Children.size)

        // Kill Gen-1 child -> must NEVER split again
        val child = gen1Children.first()
        method.invoke(engine, child, 999f, false, 0f, 0f, "test")
        engine.update(0.016f)
        assertEquals("Gen-1 splitter must never split again", 1, engine.enemies.count { !it.isDead && it.type == EnemyType.MITOSIS_SPLITTER })

        // 4. Minute-timer freeze during Boss Phase & 1.3s Boss Intro + 0.8s Post-Intro Invulnerability
        val beforeFreeze = engine.escalationCombatTime
        engine.isBossPhaseActive = true
        engine.update(0.5f)
        assertEquals("Minute timer must freeze during Boss Phase", beforeFreeze, engine.escalationCombatTime, 0.001f)

        engine.isBossPhaseActive = false
        engine.bossIntroTimer = 1.3f
        engine.invulnTimer = 0f
        engine.update(0.5f)
        assertEquals("Minute timer must freeze during Boss Intro", beforeFreeze, engine.escalationCombatTime, 0.001f)
        assertTrue(engine.bossIntroTimer > 0f)
        engine.update(0.9f)
        assertEquals(0f, engine.bossIntroTimer, 0.001f)
        assertTrue("Post-intro 0.8s invulnerability must be granted", engine.invulnTimer >= 0.79f)

        audio.release()
    }

    @Test
    fun verifyPhase1EconomyBossLocksSixClassesAndSkins() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)

        // 1. Exponential cost formula: baseCost * 1.75^(level - 1)
        assertEquals(150, ArmoryUpgrade.MOVE_SPEED.costForNext(0))
        assertEquals(263, ArmoryUpgrade.MOVE_SPEED.costForNext(1))
        assertEquals(459, ArmoryUpgrade.MOVE_SPEED.costForNext(2))

        // Early earnings (~700 Shards) afford Lv1+Lv2 (413) but not Lv3 (459)
        upgrades.addVoidShards(700)
        assertTrue(upgrades.buyArmoryUpgrade(ArmoryUpgrade.MOVE_SPEED)) // -150
        assertTrue(upgrades.buyArmoryUpgrade(ArmoryUpgrade.MOVE_SPEED)) // -263
        assertFalse("700 Shards must not afford Lv3 (459)", upgrades.buyArmoryUpgrade(ArmoryUpgrade.MOVE_SPEED))

        // 2. Chapter-gated tier locks (Lv 4 requires Chapter 2 cleared, Lv 6 requires Chapter 4 cleared)
        upgrades.addVoidShards(100_000)
        assertTrue(upgrades.buyArmoryUpgrade(ArmoryUpgrade.MOVE_SPEED)) // Lv3
        assertFalse("Lv4 must be locked until Chapter 2 cleared", upgrades.buyArmoryUpgrade(ArmoryUpgrade.MOVE_SPEED))
        upgrades.recordChapterCleared(GameChapter.KILLZONE_GRID, DifficultyTier.STANDARD)
        assertTrue(upgrades.buyArmoryUpgrade(ArmoryUpgrade.MOVE_SPEED)) // Lv4
        assertTrue(upgrades.buyArmoryUpgrade(ArmoryUpgrade.MOVE_SPEED)) // Lv5
        assertFalse("Lv6 must be locked until Chapter 4 cleared", upgrades.buyArmoryUpgrade(ArmoryUpgrade.MOVE_SPEED))
        upgrades.recordChapterCleared(GameChapter.PHANTOM_RIFT, DifficultyTier.STANDARD)
        assertTrue(upgrades.buyArmoryUpgrade(ArmoryUpgrade.MOVE_SPEED)) // Lv6
        assertTrue(upgrades.buyArmoryUpgrade(ArmoryUpgrade.MOVE_SPEED)) // Lv7

        // 3. 6-Class strict Weapon & Skill exclusivity
        assertEquals(6, HeroClass.entries.size)
        for (cls in HeroClass.entries) {
            assertEquals(6, WeaponRegistry.forClass(cls).size)
            assertTrue(SkillRegistry.forClass(cls).all { it.ownerClass == cls })
        }

        // 4. Vector Skins: Prestige-only cannot be bought without Boss milestone, unlocked at Boss 10 & 15, persisted
        upgrades.recordBossDefeated(15)
        assertTrue(upgrades.selectOrBuySkin(ShipSkin.GOLDEN_SOVEREIGN))
        assertTrue(upgrades.selectOrBuySkin(ShipSkin.VOID_MONARCH))
        val reloaded = UpgradeSystem(context)
        assertEquals(ShipSkin.VOID_MONARCH, reloaded.selectedSkin)
        assertEquals(15, reloaded.highestBossDefeated)
        // Fresh save without Boss 10 cannot buy GOLDEN_SOVEREIGN even with 100k Shards
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val fresh = UpgradeSystem(context)
        fresh.addVoidShards(100_000)
        assertFalse("Prestige skin must not be purchasable without Boss 10", fresh.selectOrBuySkin(ShipSkin.GOLDEN_SOVEREIGN))
    }

    @Test
    fun verifyV74ChaptersUnmatchedAiAndCursedDeals() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)

        // 1. 5 Chapters + Endless Mode & UNMATCHED difficulty scaling
        assertEquals(6, GameChapter.entries.size)
        assertFalse(upgrades.endlessUnlocked)
        assertEquals(3.0f, DifficultyTier.UNMATCHED.enemyHpMult, 0.01f)
        assertEquals(75, DifficultyTier.UNMATCHED.enemyCap)
        assertEquals(4.0f, DifficultyTier.UNMATCHED.rewardMult, 0.01f)

        upgrades.recordChapterCleared(GameChapter.THRONE_OF_ABYSS, DifficultyTier.UNMATCHED)
        assertTrue(upgrades.endlessUnlocked)
        assertTrue(upgrades.unmatchedCleared)
        assertTrue(upgrades.selectOrBuySkin(ShipSkin.UNMATCHED_TITAN))

        // 2. Predictive interception math (zero allocation packed Long)
        val packed = engine.computeInterceptPoint(100f, 200f, 200f, 0f, 0.45f)
        val ix = (packed shr 32).toInt()
        val iy = packed.toInt()
        assertEquals(190, ix)
        assertEquals(200, iy)

        // 3. Cursed Deals stat modifiers
        engine.startNewRun()
        engine.applyApexRelic(
            ApexRelicOption(ApexRelicType.CURSED_DEAL, "No Retreat", "", "[LOCK]", 0xFFEF4444.toInt(), cursedDeal = CursedDealType.NO_RETREAT)
        )
        assertTrue(engine.dashDisabledByCurse)
        assertFalse(engine.triggerDash())

        engine.applyApexRelic(
            ApexRelicOption(ApexRelicType.CURSED_DEAL, "Blood Fury", "", "[FURY]", 0xFFEF4444.toInt(), cursedDeal = CursedDealType.BLOOD_FURY)
        )
        assertTrue(engine.bloodFuryActive)
        audio.release()
    }

    @Test
    fun verifyV75SpriteCacheDecalsHitStopZoomAndTicker() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        // 1. SpriteCache pre-bakes all skins, enemies, bosses, and XP orbs cleanly
        val cache = SpriteCache()
        cache.ensureBaked()
        assertTrue(cache.memoryBudgetBytes() > 0L)
        assertEquals(SpriteCache.SKIN_SIZE, cache.getSkinBitmap(ShipSkin.CORE_CLASSIC).width)
        assertEquals(SpriteCache.BOSS_SIZE, cache.getBossBitmap(BossArchetype.JUGGERNAUT).width)
        cache.release()
        assertEquals(0L, cache.memoryBudgetBytes())

        // 2. Pooled 24-slot floor decal ring buffer never exceeds capacity 24 & fades over 4.0s
        assertEquals(24, engine.scorchDecals.size)
        for (i in 0 until 40) {
            engine.addScorch(i * 10f, i * 10f, 30f, 0xFF06B6D4.toInt())
        }
        assertEquals(24, engine.scorchDecals.size)
        assertTrue(engine.scorchDecals.all { it.active })
        val savedDmg = engine.damage
        engine.damage = 0f
        for (t in 0 until 90) { // 4.5s at 0.05s
            engine.update(0.05f)
        }
        engine.damage = savedDmg
        assertTrue("Decals must expire after 4.0s", engine.scorchDecals.none { it.active })

        // 3. Hit-stop timer decays cleanly without freezing simulation permanently
        engine.hitStopTimer = 0.032f
        val timeBefore = engine.elapsedRunTime
        engine.update(0.05f) // consumes hitStop
        assertTrue(engine.hitStopTimer <= 0f)
        engine.update(0.05f) // simulation resumes
        assertTrue(engine.elapsedRunTime > timeBefore)

        // 4. Boss camera zoom target transitions cleanly (0.90f during Boss Phase, 1.0f otherwise)
        assertEquals(1.0f, engine.targetCameraZoom, 0.001f)
        engine.isBossPhaseActive = true
        engine.update(0.05f)
        assertEquals(0.90f, engine.targetCameraZoom, 0.001f)
        assertTrue(engine.cameraZoom < 1.0f)
        engine.isBossPhaseActive = false
        engine.update(0.05f)
        assertEquals(1.0f, engine.targetCameraZoom, 0.001f)

        // 5. Notification ticker queue caps at 4 and expires after 2.2s
        for (i in 0 until 8) {
            engine.pushTicker("Alert $i", 0xFF06B6D4.toInt(), 2.2f)
        }
        assertEquals(4, engine.tickerQueue.size)
        assertTrue(engine.tickerQueue.all { it.active })
        for (t in 0 until 50) { // 2.5s at 0.05s
            engine.update(0.05f)
        }
        assertTrue("Alert tickers must expire after 2.2s", engine.tickerQueue.none { it.active && it.text.startsWith("Alert ") })
        audio.release()
    }

    @Test
    fun verifyV76UniqueHeroAndBossSilhouettesRecoilAndEnrage() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        val renderer = ProceduralEntityRenderer()

        // 1. All 6 Hero Classes map to 6 distinct non-default silhouette IDs
        val heroIds = HeroClass.entries.map { ProceduralEntityRenderer.silhouetteIdForClass(it) }.toSet()
        assertEquals(6, HeroClass.entries.size)
        assertEquals(6, heroIds.size)

        // 2. All 15 Giant Bosses map to 15 distinct non-default silhouette IDs
        val bossIds = BossArchetype.entries.map { ProceduralEntityRenderer.silhouetteIdForBoss(it) }.toSet()
        assertEquals(15, BossArchetype.entries.size)
        assertEquals(15, bossIds.size)

        // 3. Recoil decay and 2.0x Enrage speed multiplier bounds
        assertEquals(0.35f, engine.decayRecoil(1.0f, 0.1f, 6.5f), 0.001f)
        assertEquals(0.0f, engine.decayRecoil(0.2f, 0.1f, 6.5f), 0.001f)

        val boss = Enemy(777, EnemyType.MEGA_BOSS, 0f, 0f, 1000f, 1000f, 90f, 80f)
        assertEquals(1.0f, engine.enrageSpeedMultiplier(boss), 0.001f)
        boss.enraged = true
        assertEquals(2.0f, engine.enrageSpeedMultiplier(boss), 0.001f)

        // 4. Smoke render all 6 Hero Classes & all 15 Bosses on an off-screen Bitmap Canvas
        val bmp = android.graphics.Bitmap.createBitmap(400, 400, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        for (hc in HeroClass.entries) {
            renderer.drawHeroClass(canvas, hc, 200f, 200f, 0.5f, 1.2f, 0.85f, 0.5f, 0.8f, false, 1.25f, false)
        }
        for (arch in BossArchetype.entries) {
            boss.bossArchetype = arch
            boss.enraged = false
            renderer.drawBoss(canvas, boss, 1.25f)
            boss.enraged = true
            renderer.drawBoss(canvas, boss, 2.50f)
        }
        bmp.recycle()
        audio.release()
    }

    @Test
    fun verifyV78BossOnlyApex3PillarClassMechanics20EnemiesAndSpotlight() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)

        // 1. All 20 Era Enemies map to 20 distinct silhouette IDs
        val eraEnemies = EnemyType.entries.filter { it.era in 1..5 }
        assertEquals(20, eraEnemies.size)
        assertEquals(20, eraEnemies.map { SpriteCache.enemySilhouetteId(it) }.toSet().size)

        // 2. Boss-only Apex Core drop rule (Elites NEVER drop BossChest)
        engine.startNewRun()
        val elite = Enemy(9101, EnemyType.BRUTE, 50f, 0f, 1f, 50f, 80f, 34f).apply { isElite = true }
        engine.enemies.add(elite)
        val dmgMethod = GameEngine::class.java.getDeclaredMethod(
            "damageEnemy", Enemy::class.java, Float::class.java, Boolean::class.java,
            Float::class.java, Float::class.java, String::class.java
        )
        dmgMethod.isAccessible = true
        dmgMethod.invoke(engine, elite, 500f, false, 0f, 0f, "test")
        engine.update(0.05f)
        assertEquals("Elite must NEVER drop Apex Core", 0, engine.bossChests.size)

        val boss = Enemy(9102, EnemyType.MEGA_BOSS, 50f, 0f, 1f, 1000f, 80f, 80f).apply {
            bossArchetype = BossArchetype.JUGGERNAUT
        }
        engine.enemies.add(boss)
        dmgMethod.invoke(engine, boss, 5000f, true, 0f, 0f, "test")
        engine.update(0.05f)
        assertEquals("Boss MUST drop Apex Core exclusively", 1, engine.bossChests.size)

        // 3. 3-Pillar Strategic Menu + Instant Evolution + Overclock Core
        engine.activeWeapons[MysteryWeapon.AEGIS_ORBITALS] = 4
        val pillars = engine.buildApexRelicOptions()
        assertEquals(3, pillars.size)
        assertEquals(ApexRelicType.CLASS_ULTIMATE, pillars[0].type)
        assertEquals(ApexRelicType.INSTANT_EVOLUTION, pillars[1].type)
        assertEquals(ApexRelicType.CURSED_DEAL, pillars[2].type)
        engine.applyApexRelic(pillars[1])
        assertTrue(engine.evolvedWeapons.contains(WeaponEvolution.AEGIS_BASTION))

        engine.applyApexRelic(
            ApexRelicOption(ApexRelicType.CURSED_DEAL, "OC", "", "[ULT]", 0xFFFF2A4B.toInt(), cursedDeal = CursedDealType.OVERCLOCK_CORE)
        )
        assertEquals(1.60f, engine.skillRechargeMult, 0.01f)

        // 4. First-encounter viewport trigger + once-per-account persistence
        var spottedCount = 0
        engine.onNewThreatDetected = { _, _ -> spottedCount++ }
        upgrades.resetSeenEnemies()
        val offscreen = Enemy(9201, EnemyType.SPITTER, 5000f, 5000f, 100f, 100f, 0f, 22f)
        engine.enemies.add(offscreen)
        engine.update(0.05f)
        assertEquals("Off-screen enemy must not trigger spotlight", 0, spottedCount)
        assertFalse(upgrades.hasSeenEnemy(EnemyType.SPITTER))

        offscreen.x = engine.camX + 40f
        offscreen.y = engine.camY + 40f
        engine.update(0.05f)
        assertEquals("Viewport entry must trigger spotlight once", 1, spottedCount)
        assertTrue(upgrades.hasSeenEnemy(EnemyType.SPITTER))
        assertTrue(UpgradeSystem(context).hasSeenEnemy(EnemyType.SPITTER))
        upgrades.resetSeenEnemies()
        assertFalse(upgrades.hasSeenEnemy(EnemyType.SPITTER))

        audio.release()
    }

    @Test
    fun verifyUniversalViewportScalingAndCodex35Lore() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val upgrades = UpgradeSystem(context)

        // 1. Universal viewport scaling across 720p, 1080p, 1440p phones
        assertEquals(1.0f, com.unexus.voidcore.game.VectorRenderer.computeViewportScale(720f, 1280f), 0.001f)
        assertEquals(1.5f, com.unexus.voidcore.game.VectorRenderer.computeViewportScale(1080f, 1920f), 0.001f)
        assertEquals(2.0f, com.unexus.voidcore.game.VectorRenderer.computeViewportScale(1440f, 3120f), 0.001f)

        val wx = 420f
        val wy = -180f
        val camX = 300f
        val camY = -100f
        val camZoom = 0.85f
        val scale1440 = com.unexus.voidcore.game.VectorRenderer.computeViewportScale(1440f, 3120f)
        val totalZoom = scale1440 * camZoom
        val sx = 1440f * 0.5f + (wx - camX) * totalZoom
        val sy = 3120f * 0.5f + (wy - camY) * totalZoom
        assertEquals(wx, com.unexus.voidcore.game.VectorRenderer.screenToWorldX(sx, 1440f, camX, scale1440, camZoom), 0.01f)
        assertEquals(wy, com.unexus.voidcore.game.VectorRenderer.screenToWorldY(sy, 3120f, camY, scale1440, camZoom), 0.01f)

        // 2. Complete 35-Entry Codex + Zero-P2W Lore Persistence
        assertEquals(35, upgrades.codexLoreTotalCount())
        val eraEnemies = EnemyType.entries.filter { it.era in 1..5 }
        assertEquals(20, eraEnemies.size)
        for (t in eraEnemies) {
            assertTrue(upgrades.codexEnemyLore(t).isNotBlank())
        }
        assertEquals(15, BossArchetype.entries.size)
        for (b in BossArchetype.entries) {
            assertTrue(upgrades.codexBossLore(b).isNotBlank())
        }

        upgrades.addVoidShards(1000)
        assertTrue(upgrades.unlockLore(EnemyType.SWARMER.name, isBoss = false))
        assertTrue(upgrades.unlockLore("BOSS_${BossArchetype.JUGGERNAUT.name}", isBoss = true))
        assertEquals(2, upgrades.codexLoreUnlockedCount())
        assertEquals(1.0f, upgrades.getLoreDamageMultiplier(EnemyType.SWARMER, null), 0.001f)
        assertEquals(1.0f, upgrades.getLoreDamageMultiplier(EnemyType.MEGA_BOSS, BossArchetype.JUGGERNAUT), 0.001f)

        val reloaded = UpgradeSystem(context)
        assertTrue(reloaded.isLoreUnlocked(EnemyType.SWARMER.name))
        assertTrue(reloaded.isLoreUnlocked("BOSS_${BossArchetype.JUGGERNAUT.name}"))
        assertEquals(2, reloaded.codexLoreUnlockedCount())
    }
}
