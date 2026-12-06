package com.unexus.voidcore

import com.unexus.voidcore.game.BgEnvironment
import com.unexus.voidcore.game.BossArchetype
import com.unexus.voidcore.game.GameChapter
import com.unexus.voidcore.game.HeroClass
import com.unexus.voidcore.game.PortraitRenderer
import com.unexus.voidcore.game.SpriteCache
import com.unexus.voidcore.game.TacticalSupportType
import com.unexus.voidcore.game.UpgradeSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class V84ProceduralUiTest {

    @Test
    fun allProceduralEnvironmentsAndPortraitsBakeCleanly() {
        val cache = SpriteCache()

        // 7 Procedural Environments (512x512 RGB_565)
        assertEquals(7, BgEnvironment.entries.size)
        for (env in BgEnvironment.entries) {
            val bmp = cache.getEnvironmentBitmap(env)
            assertNotNull(bmp)
            assertEquals(SpriteCache.BG_SIZE, bmp.width)
            assertEquals(SpriteCache.BG_SIZE, bmp.height)
        }

        // Chapter -> Environment mapping
        for (ch in GameChapter.entries) {
            val env = BgEnvironment.forChapter(ch, isBossRush = false)
            assertNotNull(cache.getEnvironmentBitmap(env))
        }
        assertEquals(BgEnvironment.BOSS_RUSH_ARENA, BgEnvironment.forChapter(GameChapter.SECTOR_BREACH, isBossRush = true))

        // 6 Hero PFPs (128x128)
        assertEquals(6, HeroClass.entries.size)
        for (hc in HeroClass.entries) {
            val pfp = cache.getHeroPortrait(hc)
            assertNotNull(pfp)
            assertEquals(PortraitRenderer.PFP_SIZE, pfp.width)
            assertEquals(PortraitRenderer.PFP_SIZE, pfp.height)
        }

        // 15 Boss PFPs (128x128)
        assertEquals(15, BossArchetype.entries.size)
        for (arch in BossArchetype.entries) {
            val pfp = cache.getBossPortrait(arch)
            assertNotNull(pfp)
            assertEquals(PortraitRenderer.PFP_SIZE, pfp.width)
            assertEquals(PortraitRenderer.PFP_SIZE, pfp.height)
        }
    }

    @Test
    fun saveCodeExportImportRoundTripAndChecksumRejection() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val up = UpgradeSystem(context)
        up.recordRunEnd(earnedGold = 2500, waveReached = 42, kills = 100)
        up.addVoidShards(120)

        val code = up.exportSaveCode()
        assertTrue(code.startsWith("VC1."))

        // Corrupted checksum or payload must be rejected cleanly
        assertFalse(up.importSaveCode("VC1.00000000.invalid"))
        assertFalse(up.importSaveCode(code + "X"))
        assertFalse(up.importSaveCode(""))

        // Wipe and restore
        prefs.edit().clear().commit()
        val fresh = UpgradeSystem(context)
        assertEquals(0, fresh.gold)
        assertEquals(0, fresh.voidShards)

        assertTrue(fresh.importSaveCode(code))
        assertTrue(fresh.gold >= 2500)
        assertTrue(fresh.voidShards >= 120)
        assertEquals(42, fresh.bestWave)
    }

    @Test
    fun codexLoreCountAndZeroEmojiStrings() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val up = UpgradeSystem(context)
        assertEquals(35, up.codexLoreTotalCount())
        up.addVoidShards(100)
        assertTrue(up.unlockLore("BOSS_${BossArchetype.JUGGERNAUT.name}", isBoss = true))
        assertTrue(UpgradeSystem(context).isLoreUnlocked("BOSS_${BossArchetype.JUGGERNAUT.name}"))

        val emojiRegex = Regex("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}]")
        for (hc in HeroClass.entries) {
            assertFalse("Emoji found in ${hc.nameAr}", emojiRegex.containsMatchIn(hc.nameAr))
            assertFalse("Emoji found in ${hc.descAr}", emojiRegex.containsMatchIn(hc.descAr))
        }
        for (sup in TacticalSupportType.entries) {
            assertFalse("Emoji found in ${sup.nameAr}", emojiRegex.containsMatchIn(sup.nameAr))
            assertFalse("Emoji found in ${sup.descAr}", emojiRegex.containsMatchIn(sup.descAr))
        }
    }
}
