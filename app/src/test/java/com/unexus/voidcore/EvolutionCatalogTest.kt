package com.unexus.voidcore

import com.unexus.voidcore.game.CombatArchetype
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.EvolutionCatalog
import com.unexus.voidcore.game.EvolutionKind
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.SkillCatalog
import com.unexus.voidcore.game.SynergyDraftEngine
import com.unexus.voidcore.game.UpgradeSystem
import com.unexus.voidcore.game.WeaponCatalog
import com.unexus.voidcore.game.WeaponFusion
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
class EvolutionCatalogTest {

    @Test
    fun evolutionCatalogHasFiftyUniqueRecipesValidIdsAndCoolPalettes() {
        val all = EvolutionCatalog.allEvolutions
        assertEquals("EvolutionCatalog must contain exactly 50 evolutions", 50, all.size)
        assertEquals(30, EvolutionCatalog.countByKind(EvolutionKind.FUSION_SLOT_FREEING))
        assertEquals(20, EvolutionCatalog.countByKind(EvolutionKind.APEX_MORPH))

        val uniqueIds = HashSet<String>(50)
        val unorderedPairs = HashSet<String>(30)
        val morphCounts = HashMap<CombatArchetype, Int>()

        for (ev in all) {
            assertTrue("Duplicate evolution id ${ev.id}", uniqueIds.add(ev.id))
            assertNotNull("Partner A ${ev.partnerAId} must exist in WeaponCatalog", WeaponCatalog.byId(ev.partnerAId))
            if (ev.kind == EvolutionKind.FUSION_SLOT_FREEING) {
                assertNotNull("Partner B ${ev.partnerBId} must exist in WeaponCatalog", WeaponCatalog.byId(ev.partnerBId))
                val pairKey = if (ev.partnerAId < ev.partnerBId) "${ev.partnerAId}|${ev.partnerBId}" else "${ev.partnerBId}|${ev.partnerAId}"
                assertTrue("Duplicate unordered fusion pair $pairKey", unorderedPairs.add(pairKey))
            } else {
                assertNotNull("Partner B ${ev.partnerBId} must exist in SkillCatalog", SkillCatalog.byId(ev.partnerBId))
                morphCounts[ev.archetype] = (morphCounts[ev.archetype] ?: 0) + 1
            }

            val resWep = EvolutionCatalog.evolvedWeaponById(ev.resultWeaponId)
            assertNotNull("Result weapon ${ev.resultWeaponId} must exist", resWep)
            assertTrue("Result weapon must have isEvolutionOnly = true", resWep!!.isEvolutionOnly)
            assertTrue("Result weapon must not use enemy red", resWep.colorEdge != 0xFFFF2A4B.toInt())
            assertTrue("Result weapon must not use enemy fiery orange", resWep.colorEdge != 0xFFFF7A00.toInt())
            assertFalse("No emojis in ${ev.id} nameAr", ev.nameAr.any { Character.isSurrogate(it) })
            assertFalse("No emojis in ${ev.id} shortDescAr", ev.shortDescAr.any { Character.isSurrogate(it) })
        }

        assertEquals(30, unorderedPairs.size)
        for (arch in CombatArchetype.entries) {
            assertEquals("Each archetype must have 4 Apex Morphs", 4, morphCounts[arch] ?: 0)
        }
        for (legacy in WeaponFusion.entries) {
            assertNotNull("Legacy fusion ${legacy.name} must map to EvolutionCatalog", EvolutionCatalog.byId(legacy.toEvolutionCatalogId()))
        }
    }

    @Test
    fun slotFreeingReducesSlotsApexMorphPreservesSkillAndSynergyLabelsWork() {
        val draftEngine = SynergyDraftEngine()

        // 1. Slot-freeing fusion reduces weapon count from 2 -> 1
        val ownedWeapons = mutableSetOf("K02_SHATTER_SCATTER", "P01_PLASMA_TORRENT")
        val ownedSkills = mutableSetOf("SK01_DEFLECT_DASH")
        val completed = mutableSetOf<String>()
        val draft = draftEngine.rollDraft(ownedWeapons, ownedSkills, completed, rng = Random(10))
        assertEquals(SynergyDraftEngine.DraftOptionKind.EVOLUTION, draft[0].kind)
        assertEquals("EV01_NOVA_BREACHER", draft[0].id)

        draftEngine.applyEvolutionSlotChange(draft[0].evolutionDef!!, ownedWeapons, completed)
        assertEquals(1, ownedWeapons.size)
        assertTrue(ownedWeapons.contains("EVW_EV01_NOVA_BREACHER"))

        // 2. Apex Morph preserves weapon slot count (1 -> 1) and retains partner Skill
        ownedWeapons.add("K01_PULSE_CARBINE")
        val morphEvo = EvolutionCatalog.byId("AP01_AEGIS_PULSE_CANNON")!!
        draftEngine.applyEvolutionSlotChange(morphEvo, ownedWeapons, completed)
        assertEquals(2, ownedWeapons.size)
        assertTrue(ownedWeapons.contains("EVW_AP01_AEGIS_PULSE_CANNON"))
        assertTrue(ownedSkills.contains("SK01_DEFLECT_DASH"))

        // 3. Missing partner gets non-empty "تآزر" recipe label
        val label = EvolutionCatalog.findPartnerSynergyLabel("S01_ARC_STORM", setOf("P01_PLASMA_TORRENT"), emptySet())
        assertTrue("Partner synergy label must start with تآزر", label.startsWith("تآزر:"))
    }

    @Test
    fun allFiftyEvolvedWeaponsExecuteSafelyWithBossAndHijackedGuards() {
        val context = RuntimeEnvironment.getApplication()
        val upgrades = UpgradeSystem(context)
        val audio = ProceduralAudio(context)
        val engine = GameEngine(upgrades, audio)
        engine.startNewRun()

        val hijacked = Enemy(9601, EnemyType.SWARMER, engine.playerX + 55f, engine.playerY, 300f, 300f, 0f, 20f).apply {
            isHijacked = true
        }
        val boss = Enemy(9602, EnemyType.MEGA_BOSS, engine.playerX + 95f, engine.playerY, 9000f, 9000f, 0f, 56f)
        val hostile = Enemy(9603, EnemyType.SPITTER, engine.playerX + 115f, engine.playerY, 500f, 500f, 0f, 22f)
        engine.enemies.add(hijacked)
        engine.enemies.add(boss)
        engine.enemies.add(hostile)

        val bossStartX = boss.x
        val bossStartY = boss.y

        for (ew in EvolutionCatalog.evolvedWeapons) {
            engine.primitivesEngine.fireWeapon(ew, level = 1, engine = engine, baseDamage = 18f)
        }
        for (step in 0 until 12) {
            engine.primitivesEngine.update(0.05f, engine)
        }

        assertEquals("Hijacked ally must take 0 damage from all 50 evolutions", 300f, hijacked.hp, 0.01f)
        assertEquals("Giant Boss X must never be displaced", bossStartX, boss.x, 0.01f)
        assertEquals("Giant Boss Y must never be displaced", bossStartY, boss.y, 0.01f)
        assertTrue("Hostile enemy must take damage", hostile.hp < 500f)
        audio.release()
    }
}
