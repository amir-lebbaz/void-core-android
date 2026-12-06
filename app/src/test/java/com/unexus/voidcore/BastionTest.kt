package com.unexus.voidcore

import com.unexus.voidcore.game.BastionEngine
import com.unexus.voidcore.game.BastionPhase
import com.unexus.voidcore.game.BastionPricing
import com.unexus.voidcore.game.BastionRenderer
import com.unexus.voidcore.game.BastionTargetPriority
import com.unexus.voidcore.game.BastionTurretType
import com.unexus.voidcore.game.BastionWaves
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.ShipSkin
import com.unexus.voidcore.game.UpgradeSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BastionTest {

    @Test
    fun verifyTwentyDeterministicWavesExactWave1And2AndBossWaves() {
        assertEquals(20, BastionWaves.waves.size)
        assertEquals(20, BastionWaves.waves.map { it.titleAr }.toSet().size)

        val w1 = BastionWaves.forWave(1)
        assertEquals(2, w1.groups.size)
        assertEquals(EnemyType.SWARMER, w1.groups[0].type)
        assertEquals(10, w1.groups[0].count)
        assertEquals(EnemyType.BRUTE, w1.groups[1].type)
        assertEquals(1, w1.groups[1].count)

        val w2 = BastionWaves.forWave(2)
        assertEquals(2, w2.groups.size)
        assertEquals(EnemyType.SHIELD_LANCER, w2.groups[0].type)
        assertEquals(3, w2.groups[0].count)
        assertEquals(EnemyType.SPITTER, w2.groups[1].type)
        assertEquals(6, w2.groups[1].count)

        assertTrue(BastionWaves.forWave(5).isBossWave)
        assertTrue(BastionWaves.forWave(10).isBossWave)
        assertTrue(BastionWaves.forWave(15).isBossWave)
        assertTrue(BastionWaves.forWave(20).isBossWave)
    }

    @Test
    fun verifyBattleScrapTurretBuildUpgradeSellAndCrossGamePerks() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("bastion_state_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = BastionEngine(context, upgrades, audio)

        // 1. Live Battle Scrap deduction for building & Lv1 -> Lv2 -> Lv3 turret evolution
        val scrapBefore = engine.battleScrap
        assertTrue(engine.installOrUpgradeTurret(1, BastionTurretType.CRYO_MORTAR))
        assertEquals(scrapBefore - BastionTurretType.CRYO_MORTAR.baseCost, engine.battleScrap)
        assertEquals(1, engine.turretSlots[1].level)

        // Give scrap to upgrade Lv1 -> Lv2 -> Lv3 (capped at Lv3)
        val scrapField = BastionEngine::class.java.getDeclaredField("battleScrap")
        scrapField.isAccessible = true
        scrapField.setInt(engine, 2000)
        assertTrue(engine.installOrUpgradeTurret(1, BastionTurretType.CRYO_MORTAR)) // Lv2
        assertEquals(2, engine.turretSlots[1].level)
        assertTrue(engine.installOrUpgradeTurret(1, BastionTurretType.CRYO_MORTAR)) // Lv3
        assertEquals(3, engine.turretSlots[1].level)
        assertFalse(engine.installOrUpgradeTurret(1, BastionTurretType.CRYO_MORTAR)) // Cap at Lv3

        // 2. 80% Sell refund returns Battle Scrap
        val scrapPreSell = engine.battleScrap
        val refunded = engine.sellTurret(0)
        assertEquals(72, refunded)
        assertEquals(scrapPreSell + 72, engine.battleScrap)

        // 3. Permanent Void Shards unlock Pads 3 & 4
        upgrades.addVoidShards(1000)
        val shardsBefore = upgrades.voidShards
        assertTrue(engine.unlockTurretSlot(2))
        assertTrue(engine.turretSlots[2].unlocked)
        assertTrue(upgrades.voidShards < shardsBefore)

        // 4. Cross-game Wave 5/10/15/20 milestone perks
        val baseShardMult = upgrades.shardMultiplier()
        val baseDmgMult = upgrades.damageMultiplier()
        assertEquals(0, upgrades.bastionBonusRerolls())
        assertFalse(upgrades.hasBastionStartShield())

        upgrades.recordBastionWaveCleared(5)
        assertEquals(baseShardMult + 0.10f, upgrades.shardMultiplier(), 0.001f)

        upgrades.recordBastionWaveCleared(10)
        assertEquals(1, upgrades.bastionBonusRerolls())
        assertTrue(upgrades.hasBastionStartShield())

        upgrades.recordBastionWaveCleared(15)
        assertEquals(baseDmgMult * 1.08f, upgrades.damageMultiplier(), 0.01f)

        upgrades.recordBastionWaveCleared(20)
        assertTrue(upgrades.selectOrBuySkin(ShipSkin.BASTION_SOVEREIGN))
        assertEquals(20, UpgradeSystem(context).bastionHighestWave)

        audio.release()
    }

    @Test
    fun verifyCommanderCannonAimFocusTargetScrapOrbsAnd1280x720Viewport() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("bastion_state_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = BastionEngine(context, upgrades, audio)

        // 1. Portrait 720f full-bleed virtual viewport scaling & inverse touch across 720p, 1080p, 1440p
        assertEquals(1.0f, BastionRenderer.computeScale(720f, 1280f), 0.001f)
        assertEquals(1.5f, BastionRenderer.computeScale(1080f, 2400f), 0.001f)
        assertEquals(2.0f, BastionRenderer.computeScale(1440f, 3200f), 0.001f)
        assertEquals(360f, BastionRenderer.screenToVirtualX(540f, 1080f, 2400f), 0.01f)
        assertEquals(800f, BastionRenderer.screenToVirtualY(1200f, 1080f, 2400f), 0.01f)

        // 2. Commander Main Cannon aiming & firing + quick-tap Focus Target
        engine.startPrepForWave(1)
        engine.launchWave()
        assertEquals(BastionPhase.SIEGE, engine.phase)
        engine.setCommanderAim(360f, 400f, holding = true)
        assertTrue(engine.commanderAimAngle in -2.80f..-0.34f)
        for (i in 0 until 6) engine.update(0.05f)
        val activeProj = engine.projectiles.any { it.active && !it.isEnemy }
        assertTrue("Holding Commander Cannon must fire piercing cyan bolts", activeProj)

        val activeEnemy = engine.enemies.firstOrNull { it.active }
        assertTrue(activeEnemy != null)
        assertTrue(engine.focusTargetAt(activeEnemy!!.x, activeEnemy.y))
        assertEquals(activeEnemy.id, engine.focusedEnemyId)

        // 3. Target Priority cycling & Perfect Defense +25% Bonus
        assertEquals(BastionTargetPriority.FIRST, engine.turretSlots[0].priority)
        assertTrue(engine.cycleTurretPriority(0))
        assertEquals(BastionTargetPriority.STRONGEST, engine.turretSlots[0].priority)

        for (step in 0 until 260) {
            for (e in engine.enemies) {
                if (e.active) e.active = false
            }
            engine.update(0.05f)
            if (engine.phase == BastionPhase.WAVE_CLEAR) break
        }
        assertEquals(BastionPhase.WAVE_CLEAR, engine.phase)
        assertFalse(engine.tookHullDamageThisWave)
        assertTrue(engine.lastWavePerfectBonus > 0)

        audio.release()
    }
}
