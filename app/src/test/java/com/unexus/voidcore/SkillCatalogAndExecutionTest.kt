package com.unexus.voidcore

import com.unexus.voidcore.game.BossChestSystem
import com.unexus.voidcore.game.CombatArchetype
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.SkillCatalog
import com.unexus.voidcore.game.SkillTrigger
import com.unexus.voidcore.game.SynergyDraftEngine
import com.unexus.voidcore.game.TacticalProtocol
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
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SkillCatalogAndExecutionTest {

    @Test
    fun skillCatalogIsSymmetricEightByFiveAcrossTriggersAndArchetypes() {
        val all = SkillCatalog.allSkills
        assertEquals("SkillCatalog must contain exactly 40 skills", 40, all.size)

        val uniqueIds = HashSet<String>(40)
        for (trig in SkillTrigger.entries) {
            assertEquals("Each trigger must have 8 skills", 8, SkillCatalog.countByTrigger(trig))
        }
        for (arch in CombatArchetype.entries) {
            assertEquals("Each archetype must have 8 skills", 8, SkillCatalog.countByArchetype(arch))
        }

        for (sk in all) {
            assertTrue("Duplicate skill id ${sk.id}", uniqueIds.add(sk.id))
            assertTrue("Cooldown must be > 0 for ${sk.id}", sk.internalCooldown > 0f)
            assertNotNull(SkillCatalog.byId(sk.id))
            assertFalse("No emojis in ${sk.id} nameAr", sk.nameAr.any { Character.isSurrogate(it) })
            assertFalse("No emojis in ${sk.id} shortDescAr", sk.shortDescAr.any { Character.isSurrogate(it) })
        }

        // Legacy TacticalProtocol bridge maps cleanly to SkillCatalog IDs
        for (p in TacticalProtocol.entries) {
            assertNotNull("Protocol ${p.name} must map to SkillCatalog", SkillCatalog.byId(p.toSkillId()))
        }
    }

    @Test
    fun allFiveHooksRunHonorCooldownsAndRespectBossAndHijackedGuards() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        // Equip Boss-safe + execution + displacement skills across all 5 triggers
        val testSkillIds = listOf(
            "SK02_SLIPSTREAM_RIFT",
            "SK09_CORPSE_MINELAYER",
            "SK24_MERCY_THRESHOLD",
            "SK29_VOID_GRAVITY_PULSE",
            "SK34_AEGIS_COUNTER_NOVA",
            "SK22_GRAVITY_TETHER"
        )
        for (id in testSkillIds) {
            assertTrue(engine.equipSkillFromCatalog(SkillCatalog.byId(id)!!))
        }
        assertEquals(6, engine.skillExecutionEngine.equippedCount)

        val hijacked = Enemy(9501, EnemyType.SWARMER, engine.playerX + 50f, engine.playerY, 200f, 200f, 0f, 20f).apply {
            isHijacked = true
        }
        val lowBoss = Enemy(9502, EnemyType.MEGA_BOSS, engine.playerX + 80f, engine.playerY, 5000f, 500f, 0f, 56f) // 10% HP!
        val lowStandard = Enemy(9503, EnemyType.SWARMER, engine.playerX + 200f, engine.playerY, 10f, 100f, 0f, 18f) // 10% HP!
        engine.enemies.add(hijacked)
        engine.enemies.add(lowBoss)
        engine.enemies.add(lowStandard)

        val bossStartX = lowBoss.x
        val bossStartY = lowBoss.y

        // Fire all 5 hooks
        assertTrue(engine.skillExecutionEngine.onDash(engine, engine.playerX, engine.playerY) >= 1)
        assertEquals(0, engine.skillExecutionEngine.onDash(engine, engine.playerX, engine.playerY)) // CD active

        assertTrue(engine.skillExecutionEngine.onHit(engine, lowBoss) >= 1)
        assertTrue("SK24_MERCY_THRESHOLD must NEVER instant-execute Giant Bosses", lowBoss.hp > 0f)

        engine.skillExecutionEngine.update(0.10f, engine)
        engine.skillExecutionEngine.onHit(engine, lowStandard)
        assertEquals("SK24_MERCY_THRESHOLD must execute non-Boss <15% HP", 0f, lowStandard.hp, 0.01f)

        assertTrue(engine.skillExecutionEngine.onKill(engine, lowStandard) >= 1)
        assertTrue(engine.skillExecutionEngine.onDamageOrShield(engine, 10f) >= 1)
        engine.skillExecutionEngine.update(0.30f, engine)

        assertEquals("Hijacked ally must never be harmed", 200f, hijacked.hp, 0.01f)
        assertEquals("Giant Boss X must never be displaced", bossStartX, lowBoss.x, 0.01f)
        assertEquals("Giant Boss Y must never be displaced", bossStartY, lowBoss.y, 0.01f)
        audio.release()
    }

    @Test
    fun synergyDraftBossChestAndCoreShiftIntegrateFortySkills() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        // Equip 6 skills -> SynergyDraftEngine must enforce 6-skill cap
        val sixSkills = setOf(
            "SK01_DEFLECT_DASH", "SK02_SLIPSTREAM_RIFT", "SK09_CORPSE_MINELAYER",
            "SK17_RICOCHET_MATRIX", "SK24_MERCY_THRESHOLD", "SK28_CHRONO_BUBBLE"
        )
        val draft = engine.synergyDraftEngine.rollDraft(
            ownedWeaponIds = setOf("K01_PULSE_CARBINE"),
            ownedSkillIds = sixSkills,
            rng = Random(21)
        )
        assertTrue("6-skill cap must block offering additional skills", draft.none { it.kind == SynergyDraftEngine.DraftOptionKind.SKILL })

        // BossChestSystem APEX_PROTOCOL_VAULT rolls from 40-Skill Catalog and drives Core Shift
        val rewards = engine.bossChestSystem.rollFiveRewardOptions(engine, Random(5))
        val skillReward = rewards.first { it.kind == BossChestSystem.BossChestRewardKind.APEX_PROTOCOL_VAULT }
        assertNotNull(skillReward.skillDef)
        engine.bossChestSystem.applyReward(skillReward, engine)
        assertTrue(engine.skillExecutionEngine.hasSkill(skillReward.skillDef!!.id))
        audio.release()
    }
}
