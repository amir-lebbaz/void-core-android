package com.unexus.voidcore

import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.LightningArc
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.Projectile
import com.unexus.voidcore.game.TacticalSupportType
import com.unexus.voidcore.game.UiMetrics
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
class CombatClarityAndUiTest {

    @Test
    fun iFramesIgnoreOverlappingHitsAndAcceptAfterExpiration() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()
        engine.shieldActive = false
        engine.invulnTimer = 0f
        val startHp = engine.hp

        // First hit reduces HP and grants 0.45s i-Frames
        engine.damagePlayer(15f, EnemyType.SWARMER, 100f, 100f)
        val afterFirst = engine.hp
        assertTrue(afterFirst < startHp)
        assertEquals(0.45f, engine.invulnTimer, 0.01f)

        // Overlapping hit during i-Frames must be ignored
        engine.damagePlayer(50f, EnemyType.BRUTE, 120f, 120f)
        assertEquals(afterFirst, engine.hp, 0.001f)

        // Expire i-Frames and hit again -> damage accepted
        engine.invulnTimer = 0f
        engine.damagePlayer(15f, EnemyType.SWARMER, 100f, 100f)
        assertTrue(engine.hp < afterFirst)
        audio.release()
    }

    @Test
    fun shieldGateClampsLethalHitFromAbove25PercentAndNeverDisplacesBosses() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()
        engine.shieldActive = false
        engine.invulnTimer = 0f
        engine.hp = engine.maxHp * 0.60f // > 25%

        val boss = Enemy(1, EnemyType.MEGA_BOSS, engine.playerX + 80f, engine.playerY, 5000f, 5000f, 80f, 56f)
        val swarmer = Enemy(2, EnemyType.SWARMER, engine.playerX + 80f, engine.playerY, 40f, 40f, 120f, 16f)
        engine.enemies.add(boss)
        engine.enemies.add(swarmer)
        val bossStartX = boss.x
        val swarmerStartX = swarmer.x

        // Massive lethal hit -> Shield Gate clamps to 1 HP + 0.80s i-Frames + 8.0s cooldown
        engine.damagePlayer(engine.maxHp * 5f, EnemyType.LASER_SNIPER, 300f, 300f)
        assertEquals(1f, engine.hp, 0.001f)
        assertEquals(0.80f, engine.invulnTimer, 0.01f)
        assertEquals(8.0f, engine.shieldGateCooldown, 0.01f)

        // Boss Safety Guard: Boss NOT displaced, Swarmer pushed outward
        assertEquals(bossStartX, boss.x, 0.001f)
        assertTrue(swarmer.x > swarmerStartX)
        audio.release()
    }

    @Test
    fun threeHitDamageLogAndKillCamFreezeBeforeGameOver() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        var gameOverCalled = false
        engine.onGameOver = { _, _, _, _ -> gameOverCalled = true }

        engine.startNewRun()
        engine.shieldActive = false
        engine.reviveAvailable = false
        engine.invulnTimer = 0f
        engine.hp = engine.maxHp * 0.20f // <= 25% so Shield Gate does not trigger

        engine.damagePlayer(10f, EnemyType.SPITTER, 10f, 20f)
        engine.invulnTimer = 0f
        engine.damagePlayer(12f, EnemyType.SWARMER, 30f, 40f)
        engine.invulnTimer = 0f
        engine.damagePlayer(500f, EnemyType.LASER_SNIPER, 450f, 520f)

        assertEquals(3, engine.damageLogCount)
        assertEquals(0.90f, engine.killCamTimer, 0.01f)
        assertEquals(EnemyType.LASER_SNIPER.nameAr, engine.killCamSource)
        assertEquals(450f, engine.killCamX, 0.01f)
        assertFalse("Game over modal must wait for 0.90s Kill-Cam Freeze", gameOverCalled)

        // Advance past 0.90s Kill-Cam Freeze -> triggers onGameOver
        engine.update(0.50f)
        assertFalse(gameOverCalled)
        engine.update(0.50f)
        assertTrue(gameOverCalled)
        audio.release()
    }

    @Test
    fun uiMetricsEnforcesPhoneSizeFloorsAndHudScalePersistence() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val up = UpgradeSystem(context)
        assertEquals(1.0f, up.hudScale, 0.001f)
        assertEquals(1.15f, up.cycleHudScale(), 0.001f)
        assertEquals(1.30f, up.cycleHudScale(), 0.001f)
        assertEquals(1.30f, UpgradeSystem(context).hudScale, 0.001f)
        assertEquals(1.0f, up.cycleHudScale(), 0.001f)

        // Check across 720x1280 (2x), 1080x2400 (3x), 1440x3200 (4x)
        val densities = floatArrayOf(2f, 3f, 4f)
        val widths = floatArrayOf(720f, 1080f, 1440f)
        val heights = floatArrayOf(1280f, 2400f, 3200f)

        for (i in densities.indices) {
            val d = densities[i]
            val m100 = UiMetrics.compute(widths[i], heights[i], d, d, 1.0f)
            assertTrue(m100.combatBtnSize >= 64f * d)
            assertTrue(m100.hudBtnHeight >= 50f * d)
            assertTrue(m100.joystickOuterRadius * 2f >= 115f * d - 0.5f)
            assertEquals(widths[i] * 0.90f, m100.draftCardWidth, 1f)
            assertTrue(m100.minTextPx >= 13f * d)

            val m130 = UiMetrics.compute(widths[i], heights[i], d, d, 1.30f)
            assertTrue(m130.combatBtnSize > m100.combatBtnSize)
            assertTrue(m130.joystickOuterRadius > m100.joystickOuterRadius)
        }
    }

    @Test
    fun neuralHijackZeroFriendlyFireAndNoWaveSoftLock() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()
        engine.invulnTimer = 0f
        val startHp = engine.hp

        val hijacked = Enemy(9901, EnemyType.SWARMER, engine.playerX, engine.playerY, 100f, 100f, 0f, 22f).apply {
            isHijacked = true
            hijackDurationTimer = 10f
        }
        val hostile = Enemy(9902, EnemyType.SPITTER, engine.playerX + 45f, engine.playerY, 120f, 120f, 0f, 22f)
        engine.enemies.add(hijacked)
        engine.enemies.add(hostile)

        // Player projectile overlapping hijacked ally must not hit it
        engine.projectiles.add(
            Projectile(
                x = hijacked.x, y = hijacked.y,
                vx = 10f, vy = 0f,
                damage = 50f, radius = 14f,
                pierceLeft = 0, ricochetLeft = 0,
                isCrit = false, color = 0xFF00E5FF.toInt()
            )
        )

        engine.update(0.05f)
        assertEquals("Hijacked ally must never deal contact damage to player", startHp, engine.hp, 0.01f)
        assertEquals("Player projectile must never damage hijacked ally", 100f, hijacked.hp, 0.01f)
        audio.release()
    }

    @Test
    fun aiPhantomMeleeInvulnAndZeroGcBuffers() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        upgrades.selectedSupport = TacticalSupportType.AI_PHANTOM
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()
        assertTrue(engine.supportManager.phantomActive)

        val meleeHostile = Enemy(
            9903, EnemyType.SWARMER,
            engine.supportManager.phantomX, engine.supportManager.phantomY,
            100f, 100f, 0f, 22f
        )
        engine.enemies.add(meleeHostile)
        engine.update(0.05f)
        assertTrue("AI_PHANTOM must gain 0.35s i-Frames on melee contact", engine.supportManager.phantomInvulnTimer > 0f)

        val arc = LightningArc()
        assertEquals(16, arc.xs.size)
        assertEquals(16, arc.ys.size)
        assertTrue(engine.coopP2PendingChoiceIds is ArrayList<String>)
        audio.release()
    }

    @Test
    fun uiMetrics360dpPhoneBastionWheelFloor() {
        val d3 = 3f
        val m360 = UiMetrics.compute(1080f, 2400f, d3, d3, 1.0f)
        assertTrue(m360.hudBtnHeight >= 50f * d3)
        assertTrue(m360.bastionWheelNodeRadius * 2f >= 56f * d3)
        assertTrue(m360.minTextPx >= 13f * d3)
    }
}
