package com.unexus.voidcore

import com.unexus.voidcore.game.CoreShiftAffinity
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyBullet
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.HeroClass
import com.unexus.voidcore.game.MysteryWeapon
import com.unexus.voidcore.game.ProtocolSystem
import com.unexus.voidcore.game.TacticalProtocol
import com.unexus.voidcore.game.UpgradeSystem
import com.unexus.voidcore.game.WeaponBranchCatalog
import com.unexus.voidcore.game.WeaponBranchChoice
import com.unexus.voidcore.game.WeaponFusion
import com.unexus.voidcore.game.WeaponFusionSystem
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
class BuildVarietyTest {

    @Test
    fun openWeaponPoolAllowsAnyWeaponRegardlessOfChassisSkinAndMigratesUnlocks() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("void_core_save_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()

        val up = UpgradeSystem(context)
        assertTrue(up.chassisMigratedV86)
        assertTrue(up.isChassisSkinUnlocked(HeroClass.CYBER_VANGUARD))

        // Select any starting weapon regardless of Chassis Skin
        val first = up.selectedStartWeapon
        val next = up.cycleStartWeapon()
        assertTrue(next != first || MysteryWeapon.entries.size == 1)

        val fusionSys = WeaponFusionSystem()
        val protoSys = ProtocolSystem()
        val draft = up.rollDraftOptions(
            activeWeaponLevels = mapOf(MysteryWeapon.PLASMA_BROADSWORD to 1),
            multishotCount = 1,
            playerClass = HeroClass.CYBER_VANGUARD,
            fusionSystem = fusionSys,
            protocolSystem = protoSys
        )
        assertEquals(3, draft.size)
        // Must NEVER offer generic numeric stat-stacking filler while real options exist
        for (card in draft) {
            assertFalse(card.id.startsWith("fallback_"))
            assertTrue(card.weapon != null || card.protocol != null || card.branchChoice != null || card.fusionMatch != null)
        }
    }

    @Test
    fun slotFreeingWeaponFusionMergesTwoWeaponsAndFreesOneSlot() {
        val fusionSys = WeaponFusionSystem()
        val active = mutableMapOf(
            MysteryWeapon.PLASMA_TORRENT to 3,
            MysteryWeapon.ARC_STORM to 3,
            MysteryWeapon.SWARM_MISSILES to 3,
            MysteryWeapon.FROST_SPIRE to 3,
            MysteryWeapon.AUTO_TURRET to 1
        )
        assertEquals(5, fusionSys.occupiedSlotCount(active))

        val matches = fusionSys.findEligibleFusions(active)
        assertTrue(matches.any { it.fusion == WeaponFusion.MAGNETAR_TEMPEST })
        assertTrue(matches.any { it.fusion == WeaponFusion.CRYO_CLUSTER_BARRAGE })

        val magMatch = matches.first { it.fusion == WeaponFusion.MAGNETAR_TEMPEST }
        assertTrue(fusionSys.executeFusion(magMatch, active))
        assertTrue(fusionSys.activeFusions.contains(WeaponFusion.MAGNETAR_TEMPEST))
        // 2 weapons merged into 1 fusion -> occupied slots dropped from 5 to 4!
        assertEquals(4, fusionSys.occupiedSlotCount(active))
        assertFalse(active.containsKey(MysteryWeapon.PLASMA_TORRENT))
        assertFalse(active.containsKey(MysteryWeapon.ARC_STORM))
    }

    @Test
    fun branchingMorphsAtLv4AreMutuallyExclusiveAndCoverAllWeapons() {
        val fusionSys = WeaponFusionSystem()
        for (w in MysteryWeapon.entries) {
            val spec = WeaponBranchCatalog.specFor(w)
            assertTrue(spec.branchANameAr.isNotEmpty())
            assertTrue(spec.branchBNameAr.isNotEmpty())
        }
        fusionSys.selectBranch(MysteryWeapon.ARC_STORM, WeaponBranchChoice.BRANCH_A)
        assertEquals(WeaponBranchChoice.BRANCH_A, fusionSys.branchSelections[MysteryWeapon.ARC_STORM])
    }

    @Test
    fun allEightProtocolsAndDynamicCoreShiftWorkCleanlyWithoutBreakingBosses() {
        val ps = ProtocolSystem()
        assertEquals(8, TacticalProtocol.entries.size)

        // Cap of 4 protocols
        assertTrue(ps.activate(TacticalProtocol.DEFLECT_DASH))
        assertTrue(ps.activate(TacticalProtocol.SLIPSTREAM_RIFT))
        assertTrue(ps.activate(TacticalProtocol.CORPSE_MINELAYER))
        assertTrue(ps.activate(TacticalProtocol.CHAIN_EXECUTION))
        assertFalse(ps.activate(TacticalProtocol.RICOCHET_MATRIX))

        // 1. Deflect Dash converts red bullet to cyan piercing bolt
        val enemy = Enemy(1, EnemyType.SWARMER, 200f, 0f, 100f, 100f, 80f, 16f)
        val redBullet = EnemyBullet(50f, 0f, -120f, 0f, 15f, 8f)
        val reflected = ps.buildReflectedBolt(redBullet, listOf(enemy), 20f)
        assertEquals(0xFF00E5FF.toInt(), reflected.color)
        assertTrue(reflected.vx > 0f)
        assertTrue(reflected.pierceLeft >= 2)

        // 2. Slipstream Rift pulls non-Bosses, NEVER pulls Bosses
        val boss = Enemy(2, EnemyType.MEGA_BOSS, 120f, 0f, 5000f, 5000f, 80f, 56f)
        ps.spawnRift(0f, 0f)
        val beforeEnemyX = enemy.x
        val beforeBossX = boss.x
        ps.updateTimers(0.1f, listOf(enemy, boss))
        assertTrue(enemy.x < beforeEnemyX)
        assertEquals(beforeBossX, boss.x, 0.001f)

        // 3. Corpse Minelayer spawns ONLY on non-Boss kill
        ps.spawnCorpseMine(enemy.x, enemy.y, 40f, isBoss = false)
        assertTrue(ps.corpseMines.any { it.active })
        for (m in ps.corpseMines) m.active = false
        ps.spawnCorpseMine(boss.x, boss.y, 40f, isBoss = true)
        assertFalse(ps.corpseMines.any { it.active })

        // 4. Chain Execution <15% non-Bosses only
        enemy.hp = 10f // 10% of 100f
        boss.hp = 200f // 4% of 5000f
        assertTrue(ps.canExecuteNonBoss(enemy))
        assertFalse(ps.canExecuteNonBoss(boss))

        // 5. Phase Mirror & Overclock Harvest
        val ps2 = ProtocolSystem()
        assertTrue(ps2.activate(TacticalProtocol.PHASE_MIRROR))
        assertTrue(ps2.tryConsumePhaseMirror())
        assertFalse(ps2.tryConsumePhaseMirror())
        assertTrue(ps2.activate(TacticalProtocol.OVERCLOCK_HARVEST))
        repeat(9) { assertFalse(ps2.onXpOrShardCollected()) }
        assertTrue(ps2.onXpOrShardCollected())
        assertTrue(ps2.hyperTempoTimer > 0f)

        // 6. Dynamic Core Shift transitions at >= 2 picks
        val fs = WeaponFusionSystem()
        assertNull(fs.recordAffinity(CoreShiftAffinity.STORM))
        val shifted = fs.recordAffinity(CoreShiftAffinity.STORM)
        assertNotNull(shifted)
        assertEquals(CoreShiftAffinity.STORM, fs.activeCoreShift)
    }
}
