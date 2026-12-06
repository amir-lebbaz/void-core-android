package com.unexus.voidcore

import com.unexus.voidcore.game.BastionEngine
import com.unexus.voidcore.game.BastionPhase
import com.unexus.voidcore.game.BastionRenderer
import com.unexus.voidcore.game.BastionTargetPriority
import com.unexus.voidcore.game.BastionTurretType
import com.unexus.voidcore.game.BastionView
import com.unexus.voidcore.game.BastionWaves
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyBullet
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.PhantomAiState
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.TacticalSupportManager
import com.unexus.voidcore.game.TacticalSupportType
import com.unexus.voidcore.game.UpgradeSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.hypot

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class V85BastionAndPhantomTest {

    @Test
    fun portraitMappingNormalizedLaneTimingAndVerticalKnockback() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("void_bastion_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val vh169 = BastionRenderer.computeVirtualHeight(720f, 1280f)
        val vh209 = BastionRenderer.computeVirtualHeight(1080f, 2400f)
        assertEquals(1280f, vh169, 1f)
        assertEquals(1600f, vh209, 1f)

        val audio = ProceduralAudio(context)
        val upgrades = UpgradeSystem(context)

        // Run identical 2.0s simulation on 16:9 and 20:9 (without turret/hero interference)
        val eng169 = BastionEngine(context, upgrades, audio).apply {
            worldWidth = BastionRenderer.VIRTUAL_W
            worldHeight = vh169
            turretSlots[0].type = null
            heroCooldown = 999f
            startPrepForWave(1)
            launchWave()
        }
        val eng209 = BastionEngine(context, upgrades, audio).apply {
            worldWidth = BastionRenderer.VIRTUAL_W
            worldHeight = vh209
            turretSlots[0].type = null
            heroCooldown = 999f
            startPrepForWave(1)
            launchWave()
        }

        repeat(40) {
            eng169.update(0.05f)
            eng209.update(0.05f)
        }
        val e1 = eng169.enemies.first { it.active }
        val e2 = eng209.enemies.first { it.active }
        assertEquals(e1.progress, e2.progress, 0.001f)
        assertTrue(e1.y > eng169.breachY)

        // Shield Overcharge pushes enemies upward (-Y / lower progress)
        e1.progress = 0.85f
        e1.y = eng169.breachY + e1.progress * eng169.laneLength
        val beforeY = e1.y
        assertTrue(eng169.triggerShieldOvercharge())
        assertTrue(e1.y < beforeY)
        audio.release()
    }

    @Test
    fun touchPriorityArbiterAndResetWaveVsSessionState() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("void_bastion_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val audio = ProceduralAudio(context)
        val upgrades = UpgradeSystem(context)
        upgrades.addVoidShards(300)
        val view = BastionView(context, upgrades, audio) {}
        val eng = view.engine
        eng.startPrepForWave(1)

        // Priority 3: Pad tap opens Radial Wheel
        val padX = eng.turretX(1)
        val padY = eng.turretY(1)
        assertEquals(BastionView.TOUCH_PRIO_PAD, view.handleTouchDownVirtual(padX, padY, 0f, 0f))
        assertEquals(1, view.radialSlotIdx)

        // Priority 2: Tap outside wheel dismisses cleanly WITHOUT firing Commander Cannon
        eng.launchWave()
        view.radialSlotIdx = 1
        assertEquals(BastionView.TOUCH_PRIO_WHEEL, view.handleTouchDownVirtual(360f, 300f, 0f, 0f))
        assertEquals(-1, view.radialSlotIdx)
        assertFalse(eng.commanderHolding)

        // Priority 1: Orbital targeting overrides battlefield cannon
        eng.orbitalTargetingActive = true
        assertEquals(BastionView.TOUCH_PRIO_ORBITAL, view.handleTouchDownVirtual(360f, 400f, 0f, 0f))
        assertFalse(eng.orbitalTargetingActive)
        assertFalse(eng.commanderHolding)

        // Priority 4: Battlefield touch aims & fires Commander Cannon
        assertEquals(BastionView.TOUCH_PRIO_CANNON, view.handleTouchDownVirtual(360f, 400f, 0f, 0f))
        assertTrue(eng.commanderHolding)

        // Clean resetWaveState() restores Prep & scrap without corrupting Void Shards
        val shardsBefore = upgrades.voidShards
        eng.resetWaveState()
        assertEquals(BastionPhase.PREP, eng.phase)
        assertEquals(0, eng.enemies.count { it.active })
        assertEquals(shardsBefore, upgrades.voidShards)

        eng.resetSessionState()
        assertEquals(1, eng.currentWave)
        assertEquals(shardsBefore, upgrades.voidShards)
        audio.release()
    }

    @Test
    fun zeroEmojisInBastionModelsAndWaves() {
        val emojiRegex = Regex("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}]")
        for (t in BastionTurretType.entries) {
            assertFalse(emojiRegex.containsMatchIn(t.nameAr))
            assertFalse(emojiRegex.containsMatchIn(t.descAr))
        }
        for (p in BastionTargetPriority.entries) {
            assertFalse(emojiRegex.containsMatchIn(p.labelAr))
        }
        for (w in BastionWaves.waves) {
            assertFalse(emojiRegex.containsMatchIn(w.titleAr))
            assertFalse(emojiRegex.containsMatchIn(w.intelAr))
        }
    }

    @Test
    fun aiPhantomAntiJitterDualSideEvasionHuntClampAndBossSafePeel() {
        val sm = TacticalSupportManager()
        sm.reset(TacticalSupportType.AI_PHANTOM, 0f, 0f)

        // 1. Damage cap <= 40%
        assertTrue(sm.phantomDamageCap(100f) <= 40f + 0.01f)

        // 2. Dual-side bullet evasion + 0.25s commitment lock
        sm.phantomX = 100f
        sm.phantomY = 0f
        val bullets = listOf(
            EnemyBullet(100f, 40f, 0f, -100f, 10f, 6f),   // threat directly below -> +X or -X perpendicular
            EnemyBullet(145f, 0f, -100f, 0f, 10f, 6f)     // second threat on +X side -> must choose -X!
        )
        sm.updatePhantomAi(0.016f, 0f, 0f, 0f, 1f, emptyList(), bullets)
        assertEquals(PhantomAiState.EVADE_BULLET, sm.phantomState)
        assertTrue(sm.phantomCommitTimer > 0.20f)
        assertTrue("Expected safer -X evade dir, got ${sm.phantomEvadeDirX}", sm.phantomEvadeDirX < 0f)

        // 3. Hunt clamp <= 225f prevents yo-yo bouncing
        sm.phantomCommitTimer = 0f
        sm.phantomX = 150f
        sm.phantomY = 0f
        val farSniper = Enemy(1, EnemyType.LASER_SNIPER, 340f, 0f, 50f, 50f, 100f, 18f)
        sm.updatePhantomAi(0.05f, 0f, 0f, 0f, 1f, listOf(farSniper), emptyList())
        assertEquals(PhantomAiState.HUNT_STRAFE, sm.phantomState)
        assertTrue(hypot(sm.phantomX, sm.phantomY) <= TacticalSupportManager.PHANTOM_LEASH_RADIUS)

        // 4. Boss-safe Emergency Peel (<35% HP): pushes Swarmer, NEVER displaces Boss
        val boss = Enemy(2, EnemyType.MEGA_BOSS, 30f, 0f, 5000f, 5000f, 80f, 56f)
        val swarmer = Enemy(3, EnemyType.SWARMER, 40f, 10f, 30f, 30f, 120f, 14f)
        sm.phantomPeelCooldown = 0f
        sm.updatePhantomAi(0.016f, 0f, 0f, 0f, 0.25f, listOf(boss, swarmer), emptyList())
        assertEquals(PhantomAiState.EMERGENCY_PEEL, sm.phantomState)
        assertEquals(30f, boss.x, 0.01f)
        assertTrue(hypot(swarmer.x, swarmer.y) > 60f)

        // 5. Player-outrun LEASH_WARP (>275f)
        sm.phantomX = 0f
        sm.phantomY = 0f
        sm.updatePhantomAi(0.016f, 400f, 0f, 0f, 1f, emptyList(), emptyList())
        assertEquals(PhantomAiState.LEASH_WARP, sm.phantomState)
        assertTrue(hypot(sm.phantomX - 400f, sm.phantomY) <= TacticalSupportManager.PHANTOM_LEASH_RADIUS)
    }
}
