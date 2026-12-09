package com.unexus.voidcore

import com.unexus.voidcore.game.CombatArchetype
import com.unexus.voidcore.game.CombatFoundationCatalog
import com.unexus.voidcore.game.CombatFoundationCatalog
import com.unexus.voidcore.game.CombatPrimitivesEngine
import com.unexus.voidcore.game.DeliveryPrimitive
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.EvolutionKind
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.HeroClass
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.SkillTrigger
import com.unexus.voidcore.game.StatusKind
import com.unexus.voidcore.game.SynergyDraftEngine
import com.unexus.voidcore.game.UpgradeSystem
import com.unexus.voidcore.game.WeaponDef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CombatArchitectureFoundationTest {

    @Test
    fun allTenDeliveryPrimitivesExecuteSafelyWithBossAndHijackedGuards() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        val hijacked = Enemy(8101, EnemyType.SWARMER, engine.playerX + 60f, engine.playerY, 200f, 200f, 0f, 20f).apply {
            isHijacked = true
        }
        val boss = Enemy(8102, EnemyType.MEGA_BOSS, engine.playerX + 90f, engine.playerY, 5000f, 5000f, 0f, 56f)
        val hostile = Enemy(8103, EnemyType.SPITTER, engine.playerX + 110f, engine.playerY, 300f, 300f, 0f, 22f)
        engine.enemies.add(hijacked)
        engine.enemies.add(boss)
        engine.enemies.add(hostile)

        val bossStartX = boss.x
        val bossStartY = boss.y

        for (primitive in DeliveryPrimitive.entries) {
            val def = WeaponDef(
                id = "test_${primitive.name.lowercase()}",
                nameAr = primitive.name,
                shortDescAr = "test",
                archetype = CombatArchetype.PLASMA,
                delivery = primitive,
                baseCooldown = 1.0f,
                damageRatio = 1.0f,
                range = 240f,
                speed = 600f,
                radius = 120f,
                projectileCount = 2,
                pierce = 1,
                bounces = 1,
                status = StatusKind.VOID_PULL,
                colorCore = 0xFFF4FAFF.toInt(),
                colorEdge = 0xFF00E5FF.toInt(),
                iconKey = "WEAPON_PLASMA"
            )
            engine.primitivesEngine.fireWeapon(def, level = 2, engine = engine, baseDamage = 20f)
        }

        // Advance simulation so SkyStrikes, GroundZones, OrbitDiscs, and Turrets tick
        for (step in 0 until 15) {
            engine.primitivesEngine.update(0.05f, engine)
        }

        assertEquals("Hijacked ally must take 0 damage from all 10 primitives", 200f, hijacked.hp, 0.01f)
        assertEquals("Giant Boss X must never be displaced by VOID_PULL/NOVA_PULSE", bossStartX, boss.x, 0.01f)
        assertEquals("Giant Boss Y must never be displaced by VOID_PULL/NOVA_PULSE", bossStartY, boss.y, 0.01f)
        assertTrue("Hostile enemy must take damage", hostile.hp < 300f)
        audio.release()
    }

    @Test
    fun allFiveSkillTriggerHooksFireAndRespectInternalCooldowns() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        for (skill in CombatFoundationCatalog.starterSkills) {
            assertTrue(engine.primitivesEngine.equipSkill(skill))
        }
        assertEquals(SkillTrigger.entries.size, engine.primitivesEngine.activeSkillCount)

        val target = Enemy(8201, EnemyType.SPITTER, engine.playerX + 80f, engine.playerY, 200f, 200f, 0f, 22f)
        engine.enemies.add(target)

        // 1. ON_DASH
        assertEquals(1, engine.primitivesEngine.onPlayerDash(engine))
        assertEquals("Cooldown must block immediate re-trigger", 0, engine.primitivesEngine.onPlayerDash(engine))

        // 2. ON_KILL
        assertEquals(1, engine.primitivesEngine.onEnemyKilled(engine, target.x, target.y))
        assertEquals(0, engine.primitivesEngine.onEnemyKilled(engine, target.x, target.y))

        // 3. ON_HIT (critical hit)
        assertEquals(1, engine.primitivesEngine.onEnemyHit(engine, target, isCrit = true))
        assertEquals(0, engine.primitivesEngine.onEnemyHit(engine, target, isCrit = true))

        // 4. PERIODIC_AURA
        assertEquals(1, engine.primitivesEngine.onPeriodicTick(engine))
        assertEquals(0, engine.primitivesEngine.onPeriodicTick(engine))

        // 5. ON_DAMAGE_OR_SHIELD
        assertEquals(1, engine.primitivesEngine.onPlayerDamageOrShield(engine))
        assertEquals(0, engine.primitivesEngine.onPlayerDamageOrShield(engine))

        audio.release()
    }

    @Test
    fun synergyDraftEngineCapsWeightsSlotFreeingAndReroll() {
        val draftEngine = SynergyDraftEngine()

        // Owned: plasma_broadsword + chain_lightning -> evo_magnetar_tempest is ready!
        val ownedWeapons = mutableSetOf("plasma_broadsword", "chain_lightning")
        val ownedSkills = mutableSetOf<String>()
        val completedEvos = mutableSetOf<String>()

        val firstDraft = draftEngine.rollDraft(
            ownedWeaponIds = ownedWeapons,
            ownedSkillIds = ownedSkills,
            completedEvolutionIds = completedEvos,
            evolutionsCatalog = CombatFoundationCatalog.starterEvolutions,
            rng = Random(42)
        )
        assertEquals(3, firstDraft.size)
        assertEquals(SynergyDraftEngine.DraftOptionKind.EVOLUTION, firstDraft[0].kind)
        assertEquals("evo_magnetar_tempest", firstDraft[0].id)

        // FUSION_SLOT_FREEING consumes 2 weapons and emits 1 -> frees 1 weapon slot
        val evo = firstDraft[0].evolutionDef!!
        assertEquals(EvolutionKind.FUSION_SLOT_FREEING, evo.kind)
        draftEngine.applyEvolutionSlotChange(evo, ownedWeapons, completedEvos)
        assertEquals(1, ownedWeapons.size)
        assertTrue(ownedWeapons.contains("magnetar_tempest"))

        // Synergy partner weighting (4x) + SYNERGY badge when partner is owned
        ownedWeapons.add("arcane_missiles")
        assertTrue(draftEngine.isSynergyPartnerForOwned("frost_spire", ownedWeapons, ownedSkills))

        // Reroll consumes the 1 charge per level-up
        draftEngine.resetForLevelUp()
        assertTrue(draftEngine.rerollAvailable)
        val rerolled = draftEngine.reroll(firstDraft, ownedWeapons, ownedSkills, completedEvos, rng = Random(99))
        assertFalse(draftEngine.rerollAvailable)
        assertEquals(3, rerolled.size)

        // Cap enforcement: 5 weapons + 6 skills -> no new non-owned weapons or skills offered
        val cappedWeapons = setOf("w1", "w2", "w3", "w4", "w5")
        val cappedSkills = setOf("s1", "s2", "s3", "s4", "s5", "s6")
        val cappedDraft = draftEngine.rollDraft(cappedWeapons, cappedSkills, rng = Random(7))
        assertTrue(cappedDraft.none { it.kind == SynergyDraftEngine.DraftOptionKind.SKILL })
        assertTrue(cappedDraft.none { it.kind == SynergyDraftEngine.DraftOptionKind.WEAPON && !cappedWeapons.contains(it.id) })
    }

    @Test
    fun unifiedVoidCoreUnitHasZeroStaleHeroClassCombatLocks() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)

        // Two different cosmetic Chassis Skins must produce identical base combat stats for the same starting weapon
        engine.playerClass = HeroClass.CYBER_VANGUARD
        engine.startNewRun()
        val vanguardHp = engine.maxHp
        val vanguardSpeed = engine.moveSpeed
        val vanguardDmg = engine.damage

        engine.playerClass = HeroClass.PHANTOM_STRIKER
        engine.startNewRun()
        assertEquals(vanguardHp, engine.maxHp, 0.01f)
        assertEquals(vanguardSpeed, engine.moveSpeed, 0.01f)
        assertEquals(vanguardDmg, engine.damage, 0.01f)

        // Co-op P2 uses selectedStartWeapon regardless of p2Class
        engine.initCoopP2FromHandshake(HeroClass.CRIMSON_REAPER.id, upgrades.selectedSkin.id)
        assertTrue(engine.p2ActiveWeapons.containsKey(upgrades.selectedStartWeapon))
        assertEquals(1, engine.p2ActiveWeapons.size)
        audio.release()
    }
}
