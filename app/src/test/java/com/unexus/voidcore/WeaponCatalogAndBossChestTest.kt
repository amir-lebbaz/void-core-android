package com.unexus.voidcore

import com.unexus.voidcore.game.BossChestSystem
import com.unexus.voidcore.game.CombatArchetype
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.UpgradeSystem
import com.unexus.voidcore.game.WeaponCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class WeaponCatalogAndBossChestTest {

    @Test
    fun weaponCatalogHasFortyUniqueCoolPaletteZeroEmojiWeapons() {
        val all = WeaponCatalog.allWeapons
        assertEquals("WeaponCatalog must contain exactly 40 weapons", 40, all.size)

        val uniqueIds = HashSet<String>(40)
        for (arch in CombatArchetype.entries) {
            assertEquals("Each family must have 8 weapons", 8, WeaponCatalog.countByArchetype(arch))
        }

        for (w in all) {
            assertTrue("Duplicate weapon id ${w.id}", uniqueIds.add(w.id))
            assertTrue("Cooldown must be > 0 for ${w.id}", w.baseCooldown > 0f)
            assertTrue("Damage ratio must be > 0 for ${w.id}", w.damageRatio > 0f)
            assertTrue("Range must be > 0 for ${w.id}", w.range > 0f)
            assertTrue("Weapon ${w.id} must not use enemy red", w.colorEdge != 0xFFFF2A4B.toInt())
            assertTrue("Weapon ${w.id} must not use enemy fiery orange", w.colorEdge != 0xFFFF7A00.toInt())
            assertNotNull(WeaponCatalog.byId(w.id))
            assertFalse("No emojis allowed in ${w.id} nameAr", w.nameAr.any { Character.isSurrogate(it) })
            assertFalse("No emojis allowed in ${w.id} shortDescAr", w.shortDescAr.any { Character.isSurrogate(it) })
        }
    }

    @Test
    fun allFortyWeaponsFireCleanlyThroughCombatPrimitivesWithoutFriendlyFireOrBossDisplacement() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        val hijacked = Enemy(9301, EnemyType.SWARMER, engine.playerX + 55f, engine.playerY, 250f, 250f, 0f, 20f).apply {
            isHijacked = true
        }
        val boss = Enemy(9302, EnemyType.MEGA_BOSS, engine.playerX + 95f, engine.playerY, 8000f, 8000f, 0f, 56f)
        val hostile = Enemy(9303, EnemyType.SPITTER, engine.playerX + 115f, engine.playerY, 400f, 400f, 0f, 22f)
        engine.enemies.add(hijacked)
        engine.enemies.add(boss)
        engine.enemies.add(hostile)

        val bossStartX = boss.x
        val bossStartY = boss.y

        for (w in WeaponCatalog.allWeapons) {
            engine.primitivesEngine.fireWeapon(w, level = 2, engine = engine, baseDamage = 18f)
        }
        for (step in 0 until 12) {
            engine.primitivesEngine.update(0.05f, engine)
        }

        assertEquals("Hijacked ally must take 0 damage from all 40 weapons", 250f, hijacked.hp, 0.01f)
        assertEquals("Giant Boss X must never be displaced", bossStartX, boss.x, 0.01f)
        assertEquals("Giant Boss Y must never be displaced", bossStartY, boss.y, 0.01f)
        assertTrue("Hostile enemy must take damage", hostile.hp < 400f)
        audio.release()
    }

    @Test
    fun bossChestSystemClampsBoundsPreventsDuplicatesDefersAndRollsFiveRewards() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        val sys = engine.bossChestSystem
        val boss = Enemy(9401, EnemyType.MEGA_BOSS, 5000f, -5000f, 1000f, 1000f, 0f, 56f)

        // 1. Out-of-bounds clamp + single-spawn guard
        assertTrue(sys.spawnChest(boss.x, boss.y, boss))
        assertFalse("Same boss must never spawn a second chest", sys.spawnChest(boss.x, boss.y, boss))
        val slot = sys.slots[0]
        assertTrue(slot.active)
        assertEquals(BossChestSystem.ARENA_MAX_BOUND - BossChestSystem.SAFE_MARGIN, slot.x, 0.01f)
        assertEquals(BossChestSystem.ARENA_MIN_BOUND + BossChestSystem.SAFE_MARGIN, slot.y, 0.01f)

        // 2. Auto-collect failsafe on wave transition
        assertEquals(1, sys.autoCollectOnWaveTransition())
        assertEquals(0, sys.activeChestCount())

        // 3. Deferral during Kill-Cam Freeze + anti-double-open
        val boss2 = Enemy(9402, EnemyType.MEGA_BOSS, engine.playerX, engine.playerY, 1000f, 1000f, 0f, 56f)
        assertTrue(sys.spawnChest(boss2.x, boss2.y, boss2))
        val openedWhileFrozen = sys.update(
            dt = 0.016f,
            playerX = engine.playerX,
            playerY = engine.playerY,
            p2X = 0f,
            p2Y = 0f,
            p2Valid = false,
            playerRadius = engine.playerRadius,
            canOpenModal = false
        )
        assertFalse("Chest modal must defer when Kill-Cam or modal is active", openedWhileFrozen)
        assertTrue(sys.pendingDeferredOpen)

        val openedAfterResume = sys.update(
            dt = 0.016f,
            playerX = engine.playerX,
            playerY = engine.playerY,
            p2X = 0f,
            p2Y = 0f,
            p2Valid = false,
            playerRadius = engine.playerRadius,
            canOpenModal = true
        )
        assertTrue(openedAfterResume)
        assertFalse(sys.pendingDeferredOpen)

        // 4. 5 varied Boss Chest rewards
        val rewards = sys.rollFiveRewardOptions(engine, Random(12))
        assertEquals(5, rewards.size)
        for (r in rewards) {
            sys.applyReward(r, engine)
        }
        assertTrue(engine.hyperOverdriveTimer > 0f)
        audio.release()
    }
}
