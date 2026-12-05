package com.unexus.voidcore

import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.LocalCoopManager
import com.unexus.voidcore.game.ProceduralAudio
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
}
