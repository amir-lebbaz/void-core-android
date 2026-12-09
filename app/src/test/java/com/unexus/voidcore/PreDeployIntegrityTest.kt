package com.unexus.voidcore

import com.unexus.voidcore.game.BossChestSystem
import com.unexus.voidcore.game.CombatArchetype
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.EvolutionCatalog
import com.unexus.voidcore.game.EvolutionKind
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.Pickup
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.SkillCatalog
import com.unexus.voidcore.game.SkillTrigger
import com.unexus.voidcore.game.UiMetrics
import com.unexus.voidcore.game.UpgradeSystem
import com.unexus.voidcore.game.WeaponCatalog
import org.junit.Assert.assertEquals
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
class PreDeployIntegrityTest {

    @Test
    fun complete130ItemMatrixIntegrityZeroBrokenIdsZeroEnemyRed() {
        assertEquals(40, WeaponCatalog.allWeapons.size)
        assertEquals(40, SkillCatalog.allSkills.size)
        assertEquals(50, EvolutionCatalog.allEvolutions.size)
        assertEquals(130, WeaponCatalog.allWeapons.size + SkillCatalog.allSkills.size + EvolutionCatalog.allEvolutions.size)

        val allIds = HashSet<String>(140)
        for (w in WeaponCatalog.allWeapons) {
            assertTrue(allIds.add(w.id))
            assertTrue(w.colorEdge != 0xFFFF2A4B.toInt())
        }
        for (s in SkillCatalog.allSkills) {
            assertTrue(allIds.add(s.id))
        }
        for (e in EvolutionCatalog.allEvolutions) {
            assertTrue(allIds.add(e.id))
            assertNotNull(WeaponCatalog.byId(e.partnerAId))
            if (e.kind == EvolutionKind.FUSION_SLOT_FREEING) {
                assertNotNull(WeaponCatalog.byId(e.partnerBId))
            } else {
                assertNotNull(SkillCatalog.byId(e.partnerBId))
            }
            val res = EvolutionCatalog.evolvedWeaponById(e.resultWeaponId)
            assertNotNull(res)
            assertTrue(res!!.isEvolutionOnly)
            assertTrue(res.colorEdge != 0xFFFF2A4B.toInt())
        }
        for (arch in CombatArchetype.entries) {
            assertEquals(8, WeaponCatalog.countByArchetype(arch))
            assertEquals(8, SkillCatalog.countByArchetype(arch))
        }
        for (trig in SkillTrigger.entries) {
            assertEquals(8, SkillCatalog.countByTrigger(trig))
        }
    }

    @Test
    fun uiMetricsEnforcesPhoneFloorsAcross360dp412dp480dp() {
        val widthsDp = floatArrayOf(360f, 412f, 480f)
        val density = 3f
        for (wdp in widthsDp) {
            val wPx = wdp * density
            val hPx = wPx * 2.15f
            val m100 = UiMetrics.compute(wPx, hPx, density, density, 1.0f)
            assertTrue(m100.hudBtnHeight >= 50f * density)
            assertTrue(m100.bastionWheelNodeRadius * 2f >= 56f * density)
            assertTrue(m100.minTextPx >= 13f * density)
            assertTrue(m100.combatBtnSize >= 64f * density)
            assertEquals(wPx * 0.90f, m100.draftCardWidth, 1f)

            val m115 = UiMetrics.compute(wPx, hPx, density, density, 1.15f)
            val m130 = UiMetrics.compute(wPx, hPx, density, density, 1.30f)
            assertTrue(m115.combatBtnSize > m100.combatBtnSize)
            assertTrue(m130.combatBtnSize > m115.combatBtnSize)
        }
    }

    @Test
    fun coopDownedSkipsKillCamWaveMagnetPullsPickupsAndBossChestCatalystWorks() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        // 1. Wave-clear XP/Shard auto-magnet
        val orb = Pickup(600f, 600f, isGold = false, value = 10, magnetized = false)
        engine.addPickup(orb)
        engine.magnetizeAllPickups()
        assertTrue(orb.magnetized)

        // 2. BossChestSystem CATALYST_FUSION detects ready EvolutionCatalog fusion
        val k02 = WeaponCatalog.byId("K02_SHATTER_SCATTER")!!
        val p01 = WeaponCatalog.byId("P01_PLASMA_TORRENT")!!
        engine.equipOrUpgradeCatalogWeapon(k02, 2)
        engine.equipOrUpgradeCatalogWeapon(p01, 2)
        val ready = engine.findFirstReadyCatalogEvolution()
        assertNotNull(ready)
        assertEquals("EV01_NOVA_BREACHER", ready!!.id)

        val rewards = engine.bossChestSystem.rollFiveRewardOptions(engine, Random(1))
        val cat = rewards.first { it.kind == BossChestSystem.BossChestRewardKind.CATALYST_FUSION }
        assertNotNull(cat.evolutionDef)
        engine.bossChestSystem.applyReward(cat, engine)
        assertEquals(1, engine.activeEvolvedWeaponCount())

        // 3. Co-op downed guard: Host dropping to 0 HP with living P2 enters p1Downed without Kill-Cam Freeze
        engine.isCoopActive = true
        engine.isCoopHost = true
        engine.p2Downed = false
        engine.shieldActive = false
        engine.reviveAvailable = false
        engine.invulnTimer = 0f
        engine.hp = engine.maxHp * 0.15f // <= 25% so Shield Gate does not trigger
        engine.damagePlayer(500f, EnemyType.BRUTE, 100f, 100f)
        assertTrue(engine.p1Downed)
        assertEquals(0f, engine.killCamTimer, 0.001f)
        audio.release()
    }
}
