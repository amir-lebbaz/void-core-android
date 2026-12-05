package com.unexus.voidcore

import com.unexus.voidcore.game.ArenaProp
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.LocalCoopManager
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.PropType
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

        // Advance cleanly through Wave 1 & Wave 2 into Wave 3 (Mini-Boss)
        while (engine.wave < 3) {
            engine.update(0.05f)
            engine.hp = engine.maxHp
        }

        assertEquals(3, engine.wave)
        assertTrue(engine.isBossPhaseActive)
        assertEquals(1, engine.enemies.count { it.isBoss })
        assertEquals(1, bossPhaseStartedCount)

        // Stall Boss fight for 310 seconds (> 5 minutes = 6200 frames at 0.05s)
        for (tick in 0 until 6200) {
            engine.update(0.05f)
            engine.hp = engine.maxHp
            assertEquals("Wave must stay locked at 3 during Boss Phase", 3, engine.wave)
            assertTrue("Boss Phase must stay active", engine.isBossPhaseActive)
            assertEquals("Strictly ONE Boss may exist", 1, engine.enemies.count { it.isBoss })
        }

        // Now defeat the Boss and verify 2.5s victory breather -> Wave 4 transition
        val boss = engine.enemies.first { it.isBoss }
        boss.hp = 1f
        engine.damage = 500f
        engine.pierce = 10
        engine.playerX = boss.x - 220f
        engine.playerY = boss.y
        engine.fireCooldown = 0f

        var steps = 0
        while (engine.isBossPhaseActive && steps < 60) {
            engine.update(0.05f)
            steps++
        }

        assertFalse(engine.isBossPhaseActive)
        assertEquals(1, bossPhaseEndedCount)
        assertTrue(engine.bossChests.isNotEmpty())
        assertTrue(engine.bossVictoryRestTimer > 0f)
        assertEquals("Wave stays 3 during 2.5s victory breather", 3, engine.wave)

        // Advance past the 2.5s victory breather (keep player away from BossChest so it stays on floor)
        engine.playerX = boss.x + 500f
        for (tick in 0 until 60) {
            engine.update(0.05f)
        }
        assertEquals("Wave advances to 4 after victory breather", 4, engine.wave)

        audio.release()
    }
}
