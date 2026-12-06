package com.unexus.voidcore

import com.unexus.voidcore.game.BossArchetype
import com.unexus.voidcore.game.BossRushManager
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.HeroClass
import com.unexus.voidcore.game.LocalCoopManager
import com.unexus.voidcore.game.NemesisSourceMode
import com.unexus.voidcore.game.NemesisSystem
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.PvpBossController
import com.unexus.voidcore.game.PvpBossSkillSlot
import com.unexus.voidcore.game.UpgradeSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class V81FeaturesTest {

    @Test
    fun verifyCoop8sReconnectWatchdogAndStatePreservation() {
        val context = RuntimeEnvironment.getApplication()
        val coop = LocalCoopManager(context)

        // Simulate active connected state using reflection on private-set @Volatile fields
        val isConnField = LocalCoopManager::class.java.getDeclaredField("isConnected")
        isConnField.isAccessible = true
        isConnField.setBoolean(coop, true)

        val lastPktField = LocalCoopManager::class.java.getDeclaredField("lastPacketReceivedMs")
        lastPktField.isAccessible = true
        val t0 = 100_000L
        lastPktField.setLong(coop, t0)

        // 1. At +1.0s (< 1.5s), connection is healthy
        coop.updateConnectionWatchdog(t0 + 1000L)
        assertFalse(coop.isReconnecting)
        assertFalse(coop.reconnectTimedOut)

        // 2. At +1.6s (>= 1.5s), enters 8.0s Reconnect Freeze
        coop.updateConnectionWatchdog(t0 + 1600L)
        assertTrue(coop.isReconnecting)
        assertFalse(coop.reconnectTimedOut)

        // 3. Recovery packet arrives at +4.0s -> resumes seamlessly
        lastPktField.setLong(coop, t0 + 4000L)
        coop.updateConnectionWatchdog(t0 + 4100L)
        assertFalse(coop.isReconnecting)
        assertFalse(coop.reconnectTimedOut)

        // 4. Silence > 1.5s then > 8.0s expires -> reconnectTimedOut & safe solo fallback
        lastPktField.setLong(coop, t0)
        coop.updateConnectionWatchdog(t0 + 1600L)
        assertTrue(coop.isReconnecting)
        coop.updateConnectionWatchdog(t0 + 1600L + 8100L)
        assertFalse(coop.isReconnecting)
        assertTrue(coop.reconnectTimedOut)

        coop.continueSoloAfterTimeout()
        assertFalse(coop.isConnected)
        assertFalse(coop.reconnectTimedOut)
    }

    @Test
    fun verifyPvpBossEnergyGateCooldownsAndTelegraph() {
        val pvc = PvpBossController()
        pvc.reset(BossArchetype.ABYSSAL_GOD)
        assertEquals(60f, pvc.bossEnergy, 0.01f)

        // Enrage Surge is locked above 50% HP
        assertFalse(pvc.canUseSkill(PvpBossSkillSlot.ENRAGE_SURGE))
        assertTrue(pvc.canUseSkill(PvpBossSkillSlot.TELEGRAPH_LASER))

        // Trigger Telegraph Laser (costs 25 energy, 0.55s telegraph)
        val fired = pvc.triggerSkill(PvpBossSkillSlot.TELEGRAPH_LASER.index, 200f, 0f)
        assertNotNull(fired)
        assertEquals(35f, pvc.bossEnergy, 0.01f)
        assertFalse(pvc.canUseSkill(PvpBossSkillSlot.TELEGRAPH_LASER)) // on cooldown

        // Advance 0.60s -> telegraph fires
        var didFireLaser = false
        for (i in 0 until 6) {
            if (pvc.update(0.10f, 0f, 0f)) didFireLaser = true
        }
        assertTrue("Telegraph laser must fire after 0.55s", didFireLaser)

        // Below 50% HP + >= 50 energy -> Enrage Surge unlocks
        pvc.bossHp = pvc.bossMaxHp * 0.40f
        pvc.bossEnergy = 80f
        assertTrue(pvc.canUseSkill(PvpBossSkillSlot.ENRAGE_SURGE))
        assertNotNull(pvc.triggerSkill(PvpBossSkillSlot.ENRAGE_SURGE.index, 0f, 0f))
        assertTrue(pvc.enrageActiveTimer > 0f)
    }

    @Test
    fun verifyNemesisPromotionRankEscalationAndPersistence() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_nemesis_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val nemSys = NemesisSystem(context)

        // Bosses are never promoted to Nemesis
        assertNull(nemSys.promoteKiller(EnemyType.MEGA_BOSS, HeroClass.CYBER_VANGUARD, NemesisSourceMode.GAME1_ARENA))

        // Non-boss killer promotes to Rank 1 with stolen class trait
        val n1 = nemSys.promoteKiller(EnemyType.BRUTE, HeroClass.CHRONO_WEAVER, NemesisSourceMode.GAME1_ARENA)
        assertNotNull(n1)
        assertEquals(1, n1!!.rank)
        assertEquals(HeroClass.CHRONO_WEAVER, n1.stolenClass)
        assertTrue(nemSys.stolenTraitLabelAr(n1.stolenClass).isNotBlank())

        // Same enemy defeating player again escalates Rank up to cap 5
        for (r in 2..6) {
            val esc = nemSys.promoteKiller(EnemyType.BRUTE, HeroClass.PHANTOM_STRIKER, NemesisSourceMode.GAME2_BASTION)
            assertEquals(minOf(5, r), esc!!.rank)
        }

        // Persistence across reload
        val reloaded = NemesisSystem(context)
        assertNotNull(reloaded.activeNemesis)
        assertEquals(5, reloaded.activeNemesis!!.rank)

        // Vengeance kill awards bounty and moves to history
        val bounty = reloaded.recordVengeanceKill()
        assertEquals(180 + 5 * 90, bounty)
        assertNull(reloaded.activeNemesis)
        assertEquals(1, reloaded.recentHistory.size)
    }

    @Test
    fun verifyBossRushPerfectDodgeAndFloatArrayGhostReplay() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_boss_rush_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)

        engine.startNewRun(bossRush = true, bossRushBoss = BossArchetype.JUGGERNAUT, bossRushGauntlet = false)
        assertTrue(engine.isBossRushRun)
        assertTrue(engine.bossRush.active)

        // Trigger Dash -> 120ms Perfect Dodge window opens
        val hpBefore = engine.hp
        assertTrue(engine.triggerDash())
        assertTrue(engine.perfectDodgeWindowTimer > 0f)
        // Clear invulnTimer to test the 120ms Perfect Dodge counter directly
        engine.invulnTimer = 0f

        val dmgMethod = GameEngine::class.java.getDeclaredMethod(
            "damagePlayer", Float::class.java, EnemyType::class.java
        )
        dmgMethod.isAccessible = true
        dmgMethod.invoke(engine, 40f, EnemyType.BRUTE)

        assertEquals("Perfect Dodge must negate all damage", hpBefore, engine.hp, 0.01f)
        assertTrue("Perfect Dodge must trigger 0.35s Bullet-Time", engine.bulletTimeTimer > 0.25f)
        assertEquals(1, engine.bossRush.perfectDodgeCount)

        // Record Ghost samples @ 10 Hz and verify binary persistence + interpolation
        engine.bossRush.recordSample(0.10f, 100f, 200f, 0.5f, false)
        engine.bossRush.recordSample(0.10f, 200f, 300f, 1.0f, true)
        assertTrue(engine.bossRush.onBossDefeated())

        val br2 = BossRushManager(context)
        br2.startTrial(BossArchetype.JUGGERNAUT, gauntlet = false)
        assertTrue("Ghost binary must load on next attempt", br2.hasGhostData)
        br2.recordSample(0.05f, 0f, 0f, 0f, false)
        assertTrue(br2.ghostX in 100f..200f)

        audio.release()
    }
}
