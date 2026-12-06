package com.unexus.voidcore

import com.unexus.voidcore.game.BastionEngine
import com.unexus.voidcore.game.BastionPhase
import com.unexus.voidcore.game.BastionPricing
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
    fun verifySharedEconomyPricingFocusTargetAndCrossGamePerks() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("bastion_state_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = BastionEngine(context, upgrades, audio)

        // 1. Exponential pricing & shared Void Shards deduction
        assertEquals(90, BastionPricing.costForLevel(90, 0))
        assertEquals(158, BastionPricing.costForLevel(90, 1))
        upgrades.addVoidShards(500)
        val beforeShards = upgrades.voidShards
        assertTrue(engine.installOrUpgradeTurret(1, BastionTurretType.CRYO_MORTAR))
        assertEquals(beforeShards - BastionTurretType.CRYO_MORTAR.baseCost, upgrades.voidShards)

        // 2. Tap-to-Focus target override during Siege
        engine.startPrepForWave(1)
        engine.launchWave()
        assertEquals(BastionPhase.SIEGE, engine.phase)
        for (i in 0 until 6) engine.update(0.05f) // 0.30s spawns first Swarmer
        val activeEnemy = engine.enemies.firstOrNull { it.active }
        assertTrue(activeEnemy != null)
        assertTrue(engine.focusTargetAt(activeEnemy!!.x, activeEnemy.y))
        assertEquals(activeEnemy.id, engine.focusedEnemyId)

        // 3. Cross-game Wave 5/10/15/20 milestone perks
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
}
