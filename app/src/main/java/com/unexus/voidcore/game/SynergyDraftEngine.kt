package com.unexus.voidcore.game

import kotlin.random.Random

/**
 * Phase 1 Zero-GC Synergy-Weighted Draft Engine.
 * Designed for 40 Weapons / 40 Rule-Breaking Skills / 50 Evolutions:
 * - Caps active weapons at 5 (FUSION_SLOT_FREEING frees 1 slot immediately) and skills at 6.
 * - Weights ready Evolutions at 10x (guaranteed slot 0 when eligible).
 * - Weights evolution-partner items at 4x with "تآزر / SYNERGY" badge.
 * - Weights dominant CombatArchetype matches at 1.8x.
 * - Supports 1 clean Reroll charge per level-up using a pre-allocated 140-slot buffer.
 */
class SynergyDraftEngine {

    companion object {
        const val MAX_WEAPON_SLOTS = 5
        const val MAX_SKILL_SLOTS = 6
        const val CANDIDATE_BUFFER_SIZE = 140
        const val EVOLUTION_WEIGHT = 10.0f
        const val SYNERGY_PARTNER_WEIGHT = 4.0f
        const val ARCHETYPE_AFFINITY_WEIGHT = 1.8f
        const val SYNERGY_BADGE_AR = "تآزر / SYNERGY"
    }

    enum class DraftOptionKind {
        WEAPON,
        SKILL,
        EVOLUTION
    }

    data class DraftPick(
        val id: String,
        val kind: DraftOptionKind,
        val titleAr: String,
        val descAr: String,
        val archetype: CombatArchetype,
        val weaponDef: WeaponDef? = null,
        val skillDef: SkillDef? = null,
        val evolutionDef: EvolutionDef? = null,
        val weight: Float = 1.0f,
        val isSynergyPartner: Boolean = false,
        val badgeAr: String = ""
    )

    private class DraftCandidate(
        var active: Boolean = false,
        var id: String = "",
        var kind: DraftOptionKind = DraftOptionKind.WEAPON,
        var titleAr: String = "",
        var descAr: String = "",
        var archetype: CombatArchetype = CombatArchetype.KINETIC,
        var weaponDef: WeaponDef? = null,
        var skillDef: SkillDef? = null,
        var evolutionDef: EvolutionDef? = null,
        var weight: Float = 1.0f,
        var isSynergyPartner: Boolean = false,
        var badgeAr: String = ""
    )

    private val candidateBuffer = Array(CANDIDATE_BUFFER_SIZE) { DraftCandidate() }
    private var candidateCount = 0

    var rerollAvailable: Boolean = true
        private set

    fun resetForLevelUp() {
        rerollAvailable = true
    }

    fun computeDominantArchetype(
        ownedWeaponIds: Set<String>,
        ownedSkillIds: Set<String>,
        weaponsCatalog: List<WeaponDef> = WeaponCatalog.allWeapons,
        skillsCatalog: List<SkillDef> = SkillCatalog.allSkills
    ): CombatArchetype {
        var cKin = 0
        var cPla = 0
        var cSto = 0
        var cVoi = 0
        var cPha = 0
        for (i in weaponsCatalog.indices) {
            val w = weaponsCatalog[i]
            if (ownedWeaponIds.contains(w.id)) {
                when (w.archetype) {
                    CombatArchetype.KINETIC -> cKin++
                    CombatArchetype.PLASMA -> cPla++
                    CombatArchetype.STORM -> cSto++
                    CombatArchetype.VOID -> cVoi++
                    CombatArchetype.PHANTOM -> cPha++
                }
            }
        }
        for (i in skillsCatalog.indices) {
            val s = skillsCatalog[i]
            if (ownedSkillIds.contains(s.id)) {
                when (s.archetype) {
                    CombatArchetype.KINETIC -> cKin++
                    CombatArchetype.PLASMA -> cPla++
                    CombatArchetype.STORM -> cSto++
                    CombatArchetype.VOID -> cVoi++
                    CombatArchetype.PHANTOM -> cPha++
                }
            }
        }
        val evolved = EvolutionCatalog.evolvedWeapons
        for (i in evolved.indices) {
            val ew = evolved[i]
            if (ownedWeaponIds.contains(ew.id)) {
                when (ew.archetype) {
                    CombatArchetype.KINETIC -> cKin += 2
                    CombatArchetype.PLASMA -> cPla += 2
                    CombatArchetype.STORM -> cSto += 2
                    CombatArchetype.VOID -> cVoi += 2
                    CombatArchetype.PHANTOM -> cPha += 2
                }
            }
        }
        var best = CombatArchetype.KINETIC
        var bestCount = cKin
        if (cPla > bestCount) { best = CombatArchetype.PLASMA; bestCount = cPla }
        if (cSto > bestCount) { best = CombatArchetype.STORM; bestCount = cSto }
        if (cVoi > bestCount) { best = CombatArchetype.VOID; bestCount = cVoi }
        if (cPha > bestCount) { best = CombatArchetype.PHANTOM }
        return best
    }

    fun isSynergyPartnerForOwned(
        candidateId: String,
        ownedWeaponIds: Set<String>,
        ownedSkillIds: Set<String>,
        evolutionsCatalog: List<EvolutionDef> = EvolutionCatalog.allEvolutions,
        completedEvolutionIds: Set<String> = emptySet()
    ): Boolean {
        for (i in evolutionsCatalog.indices) {
            val evo = evolutionsCatalog[i]
            if (completedEvolutionIds.contains(evo.id)) continue
            val ownsA = ownedWeaponIds.contains(evo.partnerAId) || ownedSkillIds.contains(evo.partnerAId)
            val ownsB = ownedWeaponIds.contains(evo.partnerBId) || ownedSkillIds.contains(evo.partnerBId)
            if (candidateId == evo.partnerAId && ownsB && !ownsA) return true
            if (candidateId == evo.partnerBId && ownsA && !ownsB) return true
        }
        return false
    }

    fun rollDraft(
        ownedWeaponIds: Set<String>,
        ownedSkillIds: Set<String>,
        completedEvolutionIds: Set<String> = emptySet(),
        excludedIds: Set<String> = emptySet(),
        weaponsCatalog: List<WeaponDef> = WeaponCatalog.allWeapons,
        skillsCatalog: List<SkillDef> = SkillCatalog.allSkills,
        evolutionsCatalog: List<EvolutionDef> = EvolutionCatalog.allEvolutions,
        rng: Random = Random.Default,
        weaponLevels: Map<String, Int>? = null
    ): List<DraftPick> {
        candidateCount = 0
        val weaponsFull = ownedWeaponIds.size >= MAX_WEAPON_SLOTS
        val skillsFull = ownedSkillIds.size >= MAX_SKILL_SLOTS
        val dominant = computeDominantArchetype(ownedWeaponIds, ownedSkillIds, weaponsCatalog, skillsCatalog)

        // 1. Eligible Evolutions (10x weight; Lv 2+ for Slot-Freeing Fusions, Lv 3+ for Apex Morphs)
        for (i in evolutionsCatalog.indices) {
            if (candidateCount >= CANDIDATE_BUFFER_SIZE) break
            val evo = evolutionsCatalog[i]
            if (completedEvolutionIds.contains(evo.id) || excludedIds.contains(evo.id)) continue
            val hasA = ownedWeaponIds.contains(evo.partnerAId) || ownedSkillIds.contains(evo.partnerAId)
            val hasB = ownedWeaponIds.contains(evo.partnerBId) || ownedSkillIds.contains(evo.partnerBId)
            val meetsLevel = if (weaponLevels == null) {
                true
            } else if (evo.kind == EvolutionKind.FUSION_SLOT_FREEING) {
                (weaponLevels[evo.partnerAId] ?: 0) >= 2 && (weaponLevels[evo.partnerBId] ?: 0) >= 2
            } else {
                (weaponLevels[evo.partnerAId] ?: 0) >= 3
            }
            if (hasA && hasB && meetsLevel) {
                val c = candidateBuffer[candidateCount++]
                c.active = true
                c.id = evo.id
                c.kind = DraftOptionKind.EVOLUTION
                c.titleAr = evo.nameAr
                c.descAr = evo.shortDescAr
                c.archetype = evo.archetype
                c.weaponDef = null
                c.skillDef = null
                c.evolutionDef = evo
                c.weight = EVOLUTION_WEIGHT
                c.isSynergyPartner = false
                c.badgeAr = if (evo.kind == EvolutionKind.FUSION_SLOT_FREEING) "دمج يفرّغ خانة" else "تطور أقصى"
            }
        }

        // 2. Weapons (capped at MAX_WEAPON_SLOTS = 5)
        for (i in weaponsCatalog.indices) {
            if (candidateCount >= CANDIDATE_BUFFER_SIZE) break
            val w = weaponsCatalog[i]
            if (w.isEvolutionOnly || excludedIds.contains(w.id)) continue
            val owned = ownedWeaponIds.contains(w.id)
            if (!owned && weaponsFull) continue
            val isPartner = !owned && isSynergyPartnerForOwned(w.id, ownedWeaponIds, ownedSkillIds, evolutionsCatalog, completedEvolutionIds)
            var weight = 1.0f
            if (isPartner) weight *= SYNERGY_PARTNER_WEIGHT
            if (w.archetype == dominant) weight *= ARCHETYPE_AFFINITY_WEIGHT

            val c = candidateBuffer[candidateCount++]
            c.active = true
            c.id = w.id
            c.kind = DraftOptionKind.WEAPON
            c.titleAr = w.nameAr
            c.descAr = w.shortDescAr
            c.archetype = w.archetype
            c.weaponDef = w
            c.skillDef = null
            c.evolutionDef = null
            c.weight = weight
            c.isSynergyPartner = isPartner
            c.badgeAr = if (isPartner) {
                EvolutionCatalog.findPartnerSynergyLabel(w.id, ownedWeaponIds, ownedSkillIds, completedEvolutionIds).ifEmpty { SYNERGY_BADGE_AR }
            } else {
                ""
            }
        }

        // 3. Rule-Breaking Skills (capped at MAX_SKILL_SLOTS = 6)
        if (!skillsFull) {
            for (i in skillsCatalog.indices) {
                if (candidateCount >= CANDIDATE_BUFFER_SIZE) break
                val s = skillsCatalog[i]
                if (ownedSkillIds.contains(s.id) || excludedIds.contains(s.id)) continue
                val isPartner = isSynergyPartnerForOwned(s.id, ownedWeaponIds, ownedSkillIds, evolutionsCatalog, completedEvolutionIds)
                var weight = 1.0f
                if (isPartner) weight *= SYNERGY_PARTNER_WEIGHT
                if (s.archetype == dominant) weight *= ARCHETYPE_AFFINITY_WEIGHT

                val c = candidateBuffer[candidateCount++]
                c.active = true
                c.id = s.id
                c.kind = DraftOptionKind.SKILL
                c.titleAr = s.nameAr
                c.descAr = s.shortDescAr
                c.archetype = s.archetype
                c.weaponDef = null
                c.skillDef = s
                c.evolutionDef = null
                c.weight = weight
                c.isSynergyPartner = isPartner
                c.badgeAr = if (isPartner) {
                    EvolutionCatalog.findPartnerSynergyLabel(s.id, ownedWeaponIds, ownedSkillIds, completedEvolutionIds).ifEmpty { SYNERGY_BADGE_AR }
                } else {
                    ""
                }
            }
        }

        val result = ArrayList<DraftPick>(3)
        if (candidateCount == 0) return result

        // Guarantee at least 1 Evolution in slot 0 when ready
        var bestEvoIdx = -1
        for (i in 0 until candidateCount) {
            if (candidateBuffer[i].kind == DraftOptionKind.EVOLUTION) {
                bestEvoIdx = i
                break
            }
        }
        if (bestEvoIdx >= 0) {
            val evoCand = candidateBuffer[bestEvoIdx]
            result.add(toPick(evoCand))
            evoCand.active = false
        }

        while (result.size < 3) {
            var totalW = 0f
            for (i in 0 until candidateCount) {
                if (candidateBuffer[i].active) totalW += candidateBuffer[i].weight
            }
            if (totalW <= 0f) break
            var roll = rng.nextFloat() * totalW
            var pickedIdx = -1
            for (i in 0 until candidateCount) {
                val c = candidateBuffer[i]
                if (!c.active) continue
                roll -= c.weight
                if (roll <= 0f) {
                    pickedIdx = i
                    break
                }
            }
            if (pickedIdx < 0) {
                for (i in 0 until candidateCount) {
                    if (candidateBuffer[i].active) {
                        pickedIdx = i
                        break
                    }
                }
            }
            if (pickedIdx < 0) break
            val picked = candidateBuffer[pickedIdx]
            result.add(toPick(picked))
            picked.active = false
        }

        return result
    }

    fun reroll(
        previousDraft: List<DraftPick>,
        ownedWeaponIds: Set<String>,
        ownedSkillIds: Set<String>,
        completedEvolutionIds: Set<String> = emptySet(),
        weaponsCatalog: List<WeaponDef> = WeaponCatalog.allWeapons,
        skillsCatalog: List<SkillDef> = SkillCatalog.allSkills,
        evolutionsCatalog: List<EvolutionDef> = EvolutionCatalog.allEvolutions,
        rng: Random = Random.Default
    ): List<DraftPick> {
        if (!rerollAvailable) return previousDraft
        rerollAvailable = false
        val excluded = HashSet<String>(previousDraft.size)
        for (i in previousDraft.indices) {
            excluded.add(previousDraft[i].id)
        }
        val fresh = rollDraft(
            ownedWeaponIds = ownedWeaponIds,
            ownedSkillIds = ownedSkillIds,
            completedEvolutionIds = completedEvolutionIds,
            excludedIds = excluded,
            weaponsCatalog = weaponsCatalog,
            skillsCatalog = skillsCatalog,
            evolutionsCatalog = evolutionsCatalog,
            rng = rng
        )
        return if (fresh.isNotEmpty()) fresh else previousDraft
    }

    /**
     * Applies slot changes for an Evolution:
     * - FUSION_SLOT_FREEING consumes Partner A + Partner B and emits 1 Hybrid Weapon (-1 occupied slot).
     * - APEX_MORPH upgrades Partner A in-place to Result Weapon.
     */
    fun applyEvolutionSlotChange(
        evo: EvolutionDef,
        ownedWeaponIds: MutableSet<String>,
        completedEvolutionIds: MutableSet<String>
    ) {
        completedEvolutionIds.add(evo.id)
        when (evo.kind) {
            EvolutionKind.FUSION_SLOT_FREEING -> {
                ownedWeaponIds.remove(evo.partnerAId)
                ownedWeaponIds.remove(evo.partnerBId)
                ownedWeaponIds.add(evo.resultWeaponId)
            }
            EvolutionKind.APEX_MORPH -> {
                ownedWeaponIds.remove(evo.partnerAId)
                ownedWeaponIds.add(evo.resultWeaponId)
            }
        }
    }

    private fun toPick(c: DraftCandidate): DraftPick = DraftPick(
        id = c.id,
        kind = c.kind,
        titleAr = c.titleAr,
        descAr = c.descAr,
        archetype = c.archetype,
        weaponDef = c.weaponDef,
        skillDef = c.skillDef,
        evolutionDef = c.evolutionDef,
        weight = c.weight,
        isSynergyPartner = c.isSynergyPartner,
        badgeAr = c.badgeAr
    )
}
