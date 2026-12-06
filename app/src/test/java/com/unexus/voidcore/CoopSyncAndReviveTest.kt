package com.unexus.voidcore

import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyBullet
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.HeroClass
import com.unexus.voidcore.game.LocalCoopManager
import com.unexus.voidcore.game.Pickup
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.Projectile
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
class CoopSyncAndReviveTest {

    @Test
    fun verifyRemoteClientInputMovesP2AndReviveWorks() {
        val context = RuntimeEnvironment.getApplication()
        val audio = ProceduralAudio(context)
        val upgrades = UpgradeSystem(context)
        val coop = LocalCoopManager(context)
        val hostEngine = GameEngine(upgrades, audio).apply { coopManager = coop }

        var gameOverCount = 0
        hostEngine.onGameOver = { _, _, _, _ -> gameOverCount++ }

        hostEngine.startNewRun(coopHost = true)
        val initialP2X = hostEngine.p2X
        val initialP2Y = hostEngine.p2Y

        // 1. Remote client sends normalized (dx, dy) = (1.0, -0.5)
        coop.remoteInputX = 1.0f
        coop.remoteInputY = -0.5f
        for (tick in 0 until 20) {
            hostEngine.update(0.05f) // 1.0 second
        }

        assertTrue("P2 X must move right on Host", hostEngine.p2X > initialP2X + 100f)
        assertTrue("P2 Y must move up on Host", hostEngine.p2Y < initialP2Y - 50f)

        // 2. P2 reaches 0 HP -> enters DOWNED state (NOT instant Game Over while P1 is alive)
        hostEngine.p2InvulnTimer = 0f
        hostEngine.damageCoopP2(hostEngine.p2MaxHp + 100f)
        assertTrue("P2 must be DOWNED", hostEngine.p2Downed)
        assertEquals("P2 HP must clamp to 0", 0f, hostEngine.p2Hp, 0.01f)
        assertEquals("Game Over must NOT trigger while P1 is alive", 0, gameOverCount)

        // 3. P1 stands within revive radius for 3.0s -> P2 revives with 50% HP
        hostEngine.playerX = hostEngine.p2X + 20f
        hostEngine.playerY = hostEngine.p2Y
        for (tick in 0 until 62) { // 3.1s
            hostEngine.update(0.05f)
            hostEngine.hp = hostEngine.maxHp
        }

        assertFalse("P2 must be revived after 3.0s", hostEngine.p2Downed)
        assertEquals("P2 must revive with 50% HP", hostEngine.p2MaxHp * 0.5f, hostEngine.p2Hp, 1.0f)

        // 4. Client snapshot binds Client camera to P2 without fighting input
        val clientEngine = GameEngine(upgrades, audio).apply { coopManager = coop }
        clientEngine.startNewRun(coopClient = true)
        coop.latestStatePacket = "ST:100,200,100,100,0,0.00,450,-320,80,100,0,0.00,2,12,40,0,0.00,0.50||"
        for (tick in 0 until 25) {
            clientEngine.update(0.05f)
        }
        assertTrue("Client P2 X interpolated toward 450", clientEngine.p2X > 430f)
        assertTrue("Client P2 Y interpolated toward -320", clientEngine.p2Y < -300f)
        assertTrue("Client camera follows P2 X", clientEngine.camX > 400f)
        assertTrue("Client camera follows P2 Y", clientEngine.camY < -280f)

        coop.stop()
        audio.release()
    }

    @Test
    fun verifyDualTargetAggroSharedXpLevelUpAndFullSnapshotSync() {
        val context = RuntimeEnvironment.getApplication()
        val audio = ProceduralAudio(context)
        val upgrades = UpgradeSystem(context)
        val coop = LocalCoopManager(context)
        coop.remoteClientClassId = HeroClass.CRIMSON_REAPER.id
        coop.remoteClientSkinId = ShipSkin.CYBER_SAMURAI.id

        val hostEngine = GameEngine(upgrades, audio).apply { coopManager = coop }
        hostEngine.startNewRun(coopHost = true)
        assertEquals(HeroClass.CRIMSON_REAPER, hostEngine.p2Class)
        assertEquals(ShipSkin.CYBER_SAMURAI, hostEngine.p2Skin)

        // 1. Dual-target aggro selects P2 when P2 is closer
        hostEngine.playerX = 0f; hostEngine.playerY = 0f
        hostEngine.p2X = 500f; hostEngine.p2Y = 0f
        val (tx, ty) = hostEngine.nearestAlivePlayerTo(460f, 10f)
        assertEquals(500f, tx, 0.01f)
        assertEquals(0f, ty, 0.01f)

        val chaser = Enemy(7001, EnemyType.SWARMER, 420f, 0f, 50f, 50f, 150f, 20f)
        hostEngine.enemies.add(chaser)
        hostEngine.update(0.1f)
        assertTrue("Enemy closer to P2 must chase P2 (+X)", chaser.x > 420f)

        // 2. Shared XP picked up by P2 triggers synchronized level-up & applies P2's chosen upgrade
        hostEngine.xp = hostEngine.xpToNext - 1
        hostEngine.pickups.add(Pickup(hostEngine.p2X, hostEngine.p2Y, isGold = false, value = 5))
        hostEngine.update(0.05f)
        assertEquals("Synchronized level-up modal must open", 1, hostEngine.coopModalType)
        assertTrue(hostEngine.coopP2PendingCards.isNotEmpty())

        val chosenCard = hostEngine.coopP2PendingCards.first()
        hostEngine.coopP1Picked = true
        coop.remotePickModalType = 1
        coop.remotePickId = chosenCard.id
        val prevWeapons = hostEngine.p2ActiveWeapons.toMap()
        val prevPassives = hostEngine.p2OwnedPassiveLevels.toMap()
        hostEngine.update(0.05f)
        assertEquals("Modal must close once both P1 and P2 picked", 0, hostEngine.coopModalType)
        assertTrue(
            "P2 build must update after Client pick",
            hostEngine.p2ActiveWeapons != prevWeapons || hostEngine.p2OwnedPassiveLevels != prevPassives
        )

        // 3. Full snapshot serialization/deserialization preserves enemies, bullets, pickups & builds
        hostEngine.projectiles.add(Projectile(120f, 40f, 0f, 0f, 10f, 6f, 0, 0, false, ownerId = 2))
        hostEngine.enemyBullets.add(EnemyBullet(200f, 50f, 0f, 0f, 12f, 8f))
        hostEngine.pickups.add(Pickup(300f, 60f, isGold = true, value = 10))
        val snapshot = coop.buildHostStatePacket(hostEngine)

        val clientEngine = GameEngine(upgrades, audio).apply { coopManager = coop }
        clientEngine.startNewRun(coopClient = true)
        coop.latestStatePacket = snapshot
        clientEngine.update(0.05f)

        assertEquals(hostEngine.enemies.size, clientEngine.enemies.size)
        assertEquals(HeroClass.CRIMSON_REAPER, clientEngine.p2Class)
        assertEquals(ShipSkin.CYBER_SAMURAI, clientEngine.p2Skin)
        assertTrue(clientEngine.projectiles.any { it.ownerId == 2 })
        assertTrue(clientEngine.enemyBullets.isNotEmpty())
        assertTrue(clientEngine.pickups.isNotEmpty())

        coop.stop()
        audio.release()
    }
}
