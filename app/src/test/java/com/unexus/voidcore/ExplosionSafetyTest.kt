package com.unexus.voidcore

import com.unexus.voidcore.game.ArenaProp
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.LocalCoopManager
import com.unexus.voidcore.game.MysteryWeapon
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.PropType
import com.unexus.voidcore.game.UpgradeSystem
import com.unexus.voidcore.game.WeaponEvolution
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

        // Trigger Boss 1 at 100 kills milestone
        assertEquals(100, engine.nextBossKillMilestone)
        engine.kills = 100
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
            assertEquals("Kill milestone must stay frozen at 100 during Boss 1", 100, engine.nextBossKillMilestone)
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
        assertEquals(300, engine.nextBossKillMilestone)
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

        // 3 Active Weapons (all Lv 5) + 3 Passives (all Lv 5)
        val fullWeapons = mapOf(
            MysteryWeapon.ORBITING_BLADES to 5,
            MysteryWeapon.CHAIN_LIGHTNING to 5,
            MysteryWeapon.PIERCING_RAILGUN to 5
        )
        val fullPassives = mapOf(
            "dmg_up" to 5,
            "rate_up" to 5,
            "speed_up" to 5
        )

        val maxedDraft = upgrades.rollDraftOptions(
            activeWeaponLevels = fullWeapons,
            multishotCount = 1,
            ownedPassives = fullPassives.keys,
            evolvedWeapons = WeaponEvolution.entries.toSet(),
            banishedIds = emptySet(),
            ownedPassiveLevels = fullPassives
        )
        assertEquals("Maxed-out build must still return 3 fallback cards", 3, maxedDraft.size)
        assertTrue(
            "All returned cards must be fallbacks when 3+3 slots are maxed",
            maxedDraft.all { it.id.startsWith("fallback_") }
        )

        // 3 Weapons (Lv 1) + 3 Passives (Lv 1) -> must never offer a 4th weapon or 4th passive
        val partialFullWeapons = mapOf(
            MysteryWeapon.ORBITING_BLADES to 1,
            MysteryWeapon.CHAIN_LIGHTNING to 1,
            MysteryWeapon.PIERCING_RAILGUN to 1
        )
        val partialFullPassives = mapOf(
            "dmg_up" to 1,
            "rate_up" to 1,
            "speed_up" to 1
        )
        for (trial in 0 until 25) {
            val cards = upgrades.rollDraftOptions(
                activeWeaponLevels = partialFullWeapons,
                multishotCount = 1,
                ownedPassives = partialFullPassives.keys,
                evolvedWeapons = WeaponEvolution.entries.toSet(),
                banishedIds = emptySet(),
                ownedPassiveLevels = partialFullPassives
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
}
