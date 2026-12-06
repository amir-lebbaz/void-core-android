package com.unexus.voidcore

import com.unexus.voidcore.game.BossArchetype
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.HeroClass
import com.unexus.voidcore.game.MysteryWeapon
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.TacticalSupportManager
import com.unexus.voidcore.game.TacticalSupportType
import com.unexus.voidcore.game.UpgradeSystem
import com.unexus.voidcore.game.WeaponEvolution
import com.unexus.voidcore.game.WeaponRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class V82FeaturesTest {

    @Test
    fun verifySupportPersistenceAndAiPhantomLeashTierAndDamageCap() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val upgrades = UpgradeSystem(context)

        upgrades.cycleSupport()
        assertEquals(TacticalSupportType.NEURAL_HIJACK, upgrades.selectedSupport)
        assertEquals(TacticalSupportType.NEURAL_HIJACK, UpgradeSystem(context).selectedSupport)

        val sm = TacticalSupportManager()
        sm.reset(TacticalSupportType.AI_PHANTOM, 0f, 0f)
        assertTrue(sm.phantomActive)

        // Leash enforcement (240 units)
        sm.phantomX = 500f
        sm.phantomY = 0f
        assertTrue(sm.clampPhantomToLeash(0f, 0f))
        assertTrue(sm.phantomX <= TacticalSupportManager.PHANTOM_LEASH_RADIUS)

        // Max Tier 3 cap & <= 40% base damage cap
        assertTrue(sm.upgradePhantomTier())
        assertTrue(sm.upgradePhantomTier())
        assertFalse(sm.upgradePhantomTier())
        assertEquals(3, sm.phantomTier)
        assertTrue(sm.phantomDamageCap(100f) <= 40.01f)
        assertEquals(12.0f, TacticalSupportManager.PHANTOM_REBOOT_CD, 0.01f)
    }

    @Test
    fun verifyNeuralHijackSlotCapRejectionsAndDeathDetonation() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val upgrades = UpgradeSystem(context)
        upgrades.selectedSupport = TacticalSupportType.NEURAL_HIJACK
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        // Ineligible targets: Boss, Nemesis, Brute, Abyssal Vanguard
        val boss = Enemy(1, EnemyType.MEGA_BOSS, 100f, 0f, 1f, 1000f, 0f, 60f)
        val brute = Enemy(2, EnemyType.BRUTE, 120f, 0f, 1f, 200f, 0f, 30f)
        val nemesis = Enemy(3, EnemyType.SWARMER, 140f, 0f, 1f, 200f, 0f, 24f).apply { isNemesis = true }
        val vanguard = Enemy(4, EnemyType.ABYSSAL_VANGUARD, 160f, 0f, 1f, 200f, 0f, 28f)
        engine.enemies.addAll(listOf(boss, brute, nemesis, vanguard))

        // Add 4 eligible weak Swarmers
        val s1 = Enemy(10, EnemyType.SWARMER, 80f, 0f, 1f, 40f, 0f, 20f)
        val s2 = Enemy(11, EnemyType.SWARMER, 90f, 0f, 1f, 40f, 0f, 20f)
        val s3 = Enemy(12, EnemyType.SWARMER, 100f, 0f, 1f, 40f, 0f, 20f)
        val s4 = Enemy(13, EnemyType.SWARMER, 110f, 0f, 1f, 40f, 0f, 20f)
        engine.enemies.addAll(listOf(s1, s2, s3, s4))

        assertTrue(engine.triggerSupportSkill())
        assertEquals(3, engine.supportManager.activeHijackCount())
        assertFalse(boss.isHijacked)
        assertFalse(brute.isHijacked)
        assertFalse(nemesis.isHijacked)
        assertFalse(vanguard.isHijacked)
        assertTrue(s1.isHijacked && s2.isHijacked && s3.isHijacked)
        assertFalse(s4.isHijacked)

        // Killing hijacked enemy frees its slot and triggers emerald AoE blast
        val bruteHpBefore = brute.hp
        val dmgMethod = GameEngine::class.java.getDeclaredMethod(
            "damageEnemy", Enemy::class.java, Float::class.java, Boolean::class.java,
            Float::class.java, Float::class.java, String::class.java
        )
        dmgMethod.isAccessible = true
        dmgMethod.invoke(engine, s1, 500f, false, 0f, 0f, "test")
        engine.update(0.05f)
        assertEquals(2, engine.supportManager.activeHijackCount())
        assertTrue("Hijack death must detonate AoE damage on nearby enemies", brute.hp < bruteHpBefore)

        audio.release()
    }

    @Test
    fun verifyHeroSummonAlternateClassAndDurationAndMidBurst() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val upgrades = UpgradeSystem(context)
        upgrades.selectedSupport = TacticalSupportType.HERO_SUMMON
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        assertTrue(engine.triggerSupportSkill())
        assertNotEquals(engine.playerClass, engine.supportManager.summonClass)

        // Advance 0.40s -> Drop Lock finishes -> 9.0s combat begins
        for (i in 0 until 8) engine.update(0.05f)
        assertTrue(engine.supportManager.summonActive)
        assertFalse(engine.supportManager.summonMidBurstDone)

        // Advance past 4.5s mid-duration signature burst
        for (i in 0 until 95) engine.update(0.05f)
        assertTrue(engine.supportManager.summonMidBurstDone)

        // Advance past 9.0s -> warps out
        for (i in 0 until 100) engine.update(0.05f)
        assertFalse(engine.supportManager.summonActive)

        audio.release()
    }

    @Test
    fun verifyThreeNewWeaponsMechanicsEvolutionsAndClassExclusivity() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)

        // Strict class exclusivity (each new weapon belongs to its designated class)
        assertTrue(WeaponRegistry.forClass(HeroClass.CYBER_VANGUARD).contains(MysteryWeapon.PLASMA_TORRENT))
        assertTrue(WeaponRegistry.forClass(HeroClass.CRIMSON_REAPER).contains(MysteryWeapon.VOIDFIRE_TORRENT))
        assertTrue(WeaponRegistry.forClass(HeroClass.VOID_ARCANIST).contains(MysteryWeapon.ARC_STORM))
        assertTrue(WeaponRegistry.forClass(HeroClass.CHRONO_WEAVER).contains(MysteryWeapon.CHRONO_ARC_STORM))
        assertTrue(WeaponRegistry.forClass(HeroClass.MECH_ARTIFICER).contains(MysteryWeapon.SWARM_MISSILES))
        assertTrue(WeaponRegistry.forClass(HeroClass.PHANTOM_STRIKER).contains(MysteryWeapon.STRIKER_SWARM_MISSILES))

        // 1. Plasma Torrent +25% Armor Melt vulnerability
        engine.startNewRun()
        val e1 = Enemy(201, EnemyType.BRUTE, 120f, 0f, 500f, 500f, 0f, 30f)
        engine.enemies.add(e1)
        val dmgMethod = GameEngine::class.java.getDeclaredMethod(
            "damageEnemy", Enemy::class.java, Float::class.java, Boolean::class.java,
            Float::class.java, Float::class.java, String::class.java
        )
        dmgMethod.isAccessible = true
        dmgMethod.invoke(engine, e1, 100f, false, 0f, 0f, "base")
        val dmgNormal = 500f - e1.hp
        e1.armorMeltTimer = 3.0f
        val hpBeforeMelt = e1.hp
        dmgMethod.invoke(engine, e1, 100f, false, 0f, 0f, "base")
        val dmgMelted = hpBeforeMelt - e1.hp
        assertEquals(dmgNormal * 1.25f, dmgMelted, 0.5f)

        // 2. Arc Storm 0.15s micro-stun
        engine.activeWeapons[MysteryWeapon.ARC_STORM] = 1
        engine.update(0.05f)
        assertTrue("Arc Storm must apply >= 0.10s micro-stun", e1.stunTimer >= 0.10f)

        // 3. Swarm Missiles: Solo Boss saturation lock (ALL missiles lock onto solo Boss)
        engine.enemies.clear()
        val boss = Enemy(301, EnemyType.MEGA_BOSS, 250f, 0f, 1f, 5000f, 0f, 65f).apply {
            bossArchetype = BossArchetype.JUGGERNAUT
        }
        engine.enemies.add(boss)
        engine.activeWeapons[MysteryWeapon.SWARM_MISSILES] = 1
        engine.evolvedWeapons.add(WeaponEvolution.MECH_MACROSS_SALVO)
        engine.update(0.05f)
        var lockedOnBoss = 0
        for (m in engine.swarmMissiles) {
            if (m.active && m.targetId == boss.id) lockedOnBoss++
        }
        assertEquals("Macross Salvo on solo Boss must lock all 12 missiles onto Boss", 12, lockedOnBoss)

        audio.release()
    }
}
