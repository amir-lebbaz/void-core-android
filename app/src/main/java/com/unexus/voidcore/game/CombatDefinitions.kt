package com.unexus.voidcore.game

/**
 * Phase 1 Data-Driven Combat Schemas (Zero-GC, Cool-Palette Locked).
 * Built to scale cleanly to 40 Weapons, 40 Rule-Breaking Skills, and 50 Evolutions.
 */

enum class CombatArchetype(
    val id: String,
    val nameAr: String,
    val colorCore: Int,
    val colorEdge: Int
) {
    KINETIC("kinetic", "حركي", 0xFFF4FAFF.toInt(), 0xFF38BDF8.toInt()),
    PLASMA("plasma", "بلازما", 0xFFF4FAFF.toInt(), 0xFF00E5FF.toInt()),
    STORM("storm", "عاصفة", 0xFFF4FAFF.toInt(), 0xFF22D3EE.toInt()),
    VOID("void", "فراغ", 0xFFF4FAFF.toInt(), 0xFFA855F7.toInt()),
    PHANTOM("phantom", "طيف", 0xFFF4FAFF.toInt(), 0xFF10B981.toInt())
}

enum class DeliveryPrimitive {
    PROJECTILE_VOLLEY,
    PIERCING_BEAM,
    CHAIN_ARC,
    ORBIT_DISC,
    GROUND_ZONE,
    HOMING_SWARM,
    MELEE_SWEEP,
    DEPLOYABLE_TURRET,
    NOVA_PULSE,
    SKY_STRIKE
}

enum class StatusKind {
    NONE,
    ARMOR_MELT,
    CRYOSTASIS,
    MICRO_STUN,
    VOID_PULL,
    PHASE_MARK,
    EMP_DISRUPT
}

data class WeaponDef(
    val id: String,
    val nameAr: String,
    val shortDescAr: String,
    val archetype: CombatArchetype,
    val delivery: DeliveryPrimitive,
    val baseCooldown: Float,
    val damageRatio: Float,
    val range: Float,
    val speed: Float,
    val radius: Float,
    val projectileCount: Int,
    val pierce: Int,
    val bounces: Int,
    val status: StatusKind,
    val colorCore: Int,
    val colorEdge: Int,
    val iconKey: String,
    val isEvolutionOnly: Boolean = false
)

enum class SkillTrigger {
    ON_DASH,
    ON_KILL,
    ON_HIT,
    PERIODIC_AURA,
    ON_DAMAGE_OR_SHIELD
}

data class SkillDef(
    val id: String,
    val nameAr: String,
    val shortDescAr: String,
    val archetype: CombatArchetype,
    val trigger: SkillTrigger,
    val internalCooldown: Float,
    val effectId: String,
    val paramA: Float,
    val paramB: Float,
    val iconKey: String
)

enum class EvolutionKind {
    FUSION_SLOT_FREEING,
    APEX_MORPH
}

data class EvolutionDef(
    val id: String,
    val nameAr: String,
    val shortDescAr: String,
    val kind: EvolutionKind,
    val partnerAId: String,
    val partnerBId: String,
    val resultWeaponId: String,
    val archetype: CombatArchetype
)

/**
 * Phase 1 Bridge Catalog mapping existing base weapons, fusions, and rule-breaking protocols
 * onto the unified data-driven schemas without duplicating logic.
 */
object CombatFoundationCatalog {

    val baseWeapons: List<WeaponDef> = listOf(
        WeaponDef(
            id = "plasma_broadsword",
            nameAr = "سيف البلازما",
            shortDescAr = "قوس طاقة يقطع الأعداء القريبين",
            archetype = CombatArchetype.PLASMA,
            delivery = DeliveryPrimitive.MELEE_SWEEP,
            baseCooldown = 1.15f,
            damageRatio = 1.65f,
            range = 175f,
            speed = 0f,
            radius = 155f,
            projectileCount = 1,
            pierce = 99,
            bounces = 0,
            status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(),
            colorEdge = 0xFF00E5FF.toInt(),
            iconKey = "WEAPON_PLASMA"
        ),
        WeaponDef(
            id = "kinetic_shotgun",
            nameAr = "بندقية حركية",
            shortDescAr = "وابل شظايا مرتدة عالي التأثير",
            archetype = CombatArchetype.KINETIC,
            delivery = DeliveryPrimitive.PROJECTILE_VOLLEY,
            baseCooldown = 0.95f,
            damageRatio = 0.85f,
            range = 480f,
            speed = 760f,
            radius = 8f,
            projectileCount = 5,
            pierce = 0,
            bounces = 2,
            status = StatusKind.NONE,
            colorCore = 0xFFF4FAFF.toInt(),
            colorEdge = 0xFF38BDF8.toInt(),
            iconKey = "WEAPON_KINETIC"
        ),
        WeaponDef(
            id = "chain_lightning",
            nameAr = "صاعقة متسلسلة",
            shortDescAr = "شرارة قافزة تشل الأعداء وتنتقل بينهم",
            archetype = CombatArchetype.STORM,
            delivery = DeliveryPrimitive.CHAIN_ARC,
            baseCooldown = 1.25f,
            damageRatio = 1.25f,
            range = 520f,
            speed = 0f,
            radius = 260f,
            projectileCount = 5,
            pierce = 0,
            bounces = 4,
            status = StatusKind.MICRO_STUN,
            colorCore = 0xFFF4FAFF.toInt(),
            colorEdge = 0xFF22D3EE.toInt(),
            iconKey = "WEAPON_STORM"
        ),
        WeaponDef(
            id = "aegis_orbitals",
            nameAr = "دروع إيجيس",
            shortDescAr = "أقراص مدارية تدمر المقذوفات والأعداء",
            archetype = CombatArchetype.KINETIC,
            delivery = DeliveryPrimitive.ORBIT_DISC,
            baseCooldown = 0.25f,
            damageRatio = 0.90f,
            range = 120f,
            speed = 3.2f,
            radius = 18f,
            projectileCount = 3,
            pierce = 99,
            bounces = 0,
            status = StatusKind.NONE,
            colorCore = 0xFFF4FAFF.toInt(),
            colorEdge = 0xFF38BDF8.toInt(),
            iconKey = "WEAPON_AEGIS"
        ),
        WeaponDef(
            id = "arcane_missiles",
            nameAr = "صواريخ الفراغ",
            shortDescAr = "أسراب صواريخ موجهة تتعقب الأهداف",
            archetype = CombatArchetype.VOID,
            delivery = DeliveryPrimitive.HOMING_SWARM,
            baseCooldown = 1.10f,
            damageRatio = 0.95f,
            range = 620f,
            speed = 640f,
            radius = 8f,
            projectileCount = 4,
            pierce = 0,
            bounces = 0,
            status = StatusKind.PHASE_MARK,
            colorCore = 0xFFF4FAFF.toInt(),
            colorEdge = 0xFFA855F7.toInt(),
            iconKey = "WEAPON_VOID"
        ),
        WeaponDef(
            id = "auto_turret",
            nameAr = "برج آلي",
            shortDescAr = "نقطة دفاعية مستقلة تطلق على الأقرب",
            archetype = CombatArchetype.PLASMA,
            delivery = DeliveryPrimitive.DEPLOYABLE_TURRET,
            baseCooldown = 3.50f,
            damageRatio = 0.70f,
            range = 420f,
            speed = 700f,
            radius = 16f,
            projectileCount = 1,
            pierce = 0,
            bounces = 0,
            status = StatusKind.NONE,
            colorCore = 0xFFF4FAFF.toInt(),
            colorEdge = 0xFF00E5FF.toInt(),
            iconKey = "TURRET"
        ),
        WeaponDef(
            id = "frost_spire",
            nameAr = "برج الصقيع",
            shortDescAr = "حقل تجميد يبطئ الزحف ويسحق الدروع",
            archetype = CombatArchetype.VOID,
            delivery = DeliveryPrimitive.GROUND_ZONE,
            baseCooldown = 2.60f,
            damageRatio = 0.65f,
            range = 340f,
            speed = 0f,
            radius = 115f,
            projectileCount = 1,
            pierce = 99,
            bounces = 0,
            status = StatusKind.CRYOSTASIS,
            colorCore = 0xFFF4FAFF.toInt(),
            colorEdge = 0xFF38BDF8.toInt(),
            iconKey = "WEAPON_FROST"
        ),
        WeaponDef(
            id = "orbital_laser",
            nameAr = "الليزر المداري",
            shortDescAr = "ضربة سماوية مركزة تسحق الأهداف الثقيلة",
            archetype = CombatArchetype.STORM,
            delivery = DeliveryPrimitive.SKY_STRIKE,
            baseCooldown = 2.40f,
            damageRatio = 2.60f,
            range = 520f,
            speed = 0f,
            radius = 85f,
            projectileCount = 1,
            pierce = 99,
            bounces = 0,
            status = StatusKind.EMP_DISRUPT,
            colorCore = 0xFFF4FAFF.toInt(),
            colorEdge = 0xFF22D3EE.toInt(),
            iconKey = "SKILL_ORBITAL"
        )
    )

    val starterSkills: List<SkillDef> = listOf(
        SkillDef(
            id = "skill_dash_blink_bomb",
            nameAr = "قنبلة الوميض",
            shortDescAr = "الاندفاع يترك نواة طاقة تنفجر بعد 0.4ث",
            archetype = CombatArchetype.PHANTOM,
            trigger = SkillTrigger.ON_DASH,
            internalCooldown = 0.60f,
            effectId = "dash_shock_zone",
            paramA = 120f,
            paramB = 1.6f,
            iconKey = "SKILL_DASH"
        ),
        SkillDef(
            id = "skill_kill_corpse_mine",
            nameAr = "ألغام الحصاد",
            shortDescAr = "كل قتيل يزرع لغماً ينفجر عند الاقتراب",
            archetype = CombatArchetype.PHANTOM,
            trigger = SkillTrigger.ON_KILL,
            internalCooldown = 0.35f,
            effectId = "kill_mine_drop",
            paramA = 95f,
            paramB = 1.4f,
            iconKey = "SKILL_MINE"
        ),
        SkillDef(
            id = "skill_hit_arc_capacitor",
            nameAr = "مكثف الشرارة",
            shortDescAr = "الإصابات الحرجة تطلق قوس برق إضافي",
            archetype = CombatArchetype.STORM,
            trigger = SkillTrigger.ON_HIT,
            internalCooldown = 0.45f,
            effectId = "hit_chain_spark",
            paramA = 240f,
            paramB = 0.85f,
            iconKey = "WEAPON_STORM"
        ),
        SkillDef(
            id = "skill_aura_gravity_well",
            nameAr = "هالة الجاذبية",
            shortDescAr = "نبضة دورية تجذب الأعداء غير الزعماء",
            archetype = CombatArchetype.VOID,
            trigger = SkillTrigger.PERIODIC_AURA,
            internalCooldown = 3.20f,
            effectId = "periodic_void_pulse",
            paramA = 230f,
            paramB = 1.1f,
            iconKey = "WEAPON_VOID"
        ),
        SkillDef(
            id = "skill_shield_kinetic_parry",
            nameAr = "صد حركي",
            shortDescAr = "الضرر أو الدرع يطلق موجة صدمة تدمر المقذوفات",
            archetype = CombatArchetype.KINETIC,
            trigger = SkillTrigger.ON_DAMAGE_OR_SHIELD,
            internalCooldown = 1.50f,
            effectId = "shield_bullet_clear",
            paramA = 210f,
            paramB = 1.2f,
            iconKey = "SKILL_SHIELD"
        )
    )

    val starterEvolutions: List<EvolutionDef> = listOf(
        EvolutionDef(
            id = "evo_magnetar_tempest",
            nameAr = "عاصفة المغنطار",
            shortDescAr = "دمج سيف البلازما + صاعقة متسلسلة • يحرر خانة سلاح!",
            kind = EvolutionKind.FUSION_SLOT_FREEING,
            partnerAId = "plasma_broadsword",
            partnerBId = "chain_lightning",
            resultWeaponId = "magnetar_tempest",
            archetype = CombatArchetype.STORM
        ),
        EvolutionDef(
            id = "evo_cryo_barrage",
            nameAr = "وابل الصقيع الموجه",
            shortDescAr = "دمج صواريخ الفراغ + برج الصقيع • يحرر خانة سلاح!",
            kind = EvolutionKind.FUSION_SLOT_FREEING,
            partnerAId = "arcane_missiles",
            partnerBId = "frost_spire",
            resultWeaponId = "cryo_cluster_barrage",
            archetype = CombatArchetype.VOID
        ),
        EvolutionDef(
            id = "evo_apex_kinetic_overdrive",
            nameAr = "اندفاع الحركية الأقصى",
            shortDescAr = "تطوير بندقية حركية + صد حركي إلى نبال خارقة مرتدة",
            kind = EvolutionKind.APEX_MORPH,
            partnerAId = "kinetic_shotgun",
            partnerBId = "skill_shield_kinetic_parry",
            resultWeaponId = "apex_kinetic_barrage",
            archetype = CombatArchetype.KINETIC
        )
    )

    fun archetypeForMysteryWeapon(w: MysteryWeapon): CombatArchetype = when (w) {
        MysteryWeapon.PLASMA_BROADSWORD, MysteryWeapon.AUTO_TURRET,
        MysteryWeapon.SOLAR_FLAME_THROWER -> CombatArchetype.PLASMA
        MysteryWeapon.CHAIN_LIGHTNING, MysteryWeapon.TESLA_COIL,
        MysteryWeapon.ORBITAL_LASER, MysteryWeapon.SWARM_MISSILE_POD -> CombatArchetype.STORM
        MysteryWeapon.ARCANE_MISSILES, MysteryWeapon.VOID_SPEAR,
        MysteryWeapon.FROST_SPIRE, MysteryWeapon.CHRONO_BLADE,
        MysteryWeapon.NOVA_STAFF -> CombatArchetype.VOID
        MysteryWeapon.TWIN_DAGGERS, MysteryWeapon.RAZOR_WHIP,
        MysteryWeapon.BLOOD_SCYTHE, MysteryWeapon.PHANTOM_BLADE_BURST -> CombatArchetype.PHANTOM
        else -> CombatArchetype.KINETIC
    }
}
