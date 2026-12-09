package com.unexus.voidcore.game

/**
 * Phase 3 Symmetric 40 Rule-Breaking Skills Catalog.
 * Exactly 8 skills per SkillTrigger (x5) AND 8 skills per CombatArchetype (x5).
 * Zero generic stat-stacking filler; zero emojis; cool-palette locked.
 */
object SkillCatalog {

    val allSkills: List<SkillDef> = listOf(
        // ==================== TRIGGER 1: ON_DASH (8) ====================
        SkillDef("SK01_DEFLECT_DASH", "اندفاع الصد العاكس", "الاندفاع عبر الطلقات الحمراء يعكسها كسهام سماوية", CombatArchetype.KINETIC, SkillTrigger.ON_DASH, 0.25f, "deflect_dash", 90f, 1.8f, "SKILL_KINETIC"),
        SkillDef("SK02_SLIPSTREAM_RIFT", "صدع الانزلاق الجاذب", "يفتح بوابة جاذبية 2.5ث تسحب الأعداء غير الزعماء", CombatArchetype.VOID, SkillTrigger.ON_DASH, 0.80f, "slipstream_rift", 170f, 1.2f, "SKILL_VOID"),
        SkillDef("SK03_PLASMA_AFTERBURN", "أثر البلازما الحارق", "يترك مسار بلازما يذيب دروع الأعداء", CombatArchetype.PLASMA, SkillTrigger.ON_DASH, 0.35f, "plasma_afterburn", 110f, 1.3f, "SKILL_PLASMA"),
        SkillDef("SK04_ARC_BLINK_SURGE", "وميض القوس الصاعق", "يطلق صاعقة تربط نقطة الانطلاق والوصول وتشل الأعداء", CombatArchetype.STORM, SkillTrigger.ON_DASH, 0.45f, "arc_blink_surge", 240f, 1.5f, "SKILL_STORM"),
        SkillDef("SK05_PHANTOM_AFTERIMAGE", "طيف الخداع الهولوغرافي", "يترك نسخة وهمية تجذب الأعداء ثم تنفجر بعد 2ث", CombatArchetype.PHANTOM, SkillTrigger.ON_DASH, 1.20f, "phantom_afterimage", 145f, 1.9f, "SKILL_PHANTOM"),
        SkillDef("SK06_CRYO_SLIDE", "انزلاق الصقيع التجميدي", "يجمد ويبطئ الأعداء غير الزعماء الملامسين للاندفاع", CombatArchetype.PHANTOM, SkillTrigger.ON_DASH, 0.30f, "cryo_slide", 125f, 0.9f, "SKILL_PHANTOM"),
        SkillDef("SK07_KINETIC_RAM", "صدمة الدرع الحركي", "نهاية الاندفاع تطلق موجة أمامية تدفع غير الزعماء", CombatArchetype.KINETIC, SkillTrigger.ON_DASH, 0.40f, "kinetic_ram", 160f, 1.4f, "SKILL_KINETIC"),
        SkillDef("SK08_PHASE_RELOAD", "إعادة شحن الطور", "الاندفاع يصفر فوراً عداد أبطأ سلاح مجهز", CombatArchetype.STORM, SkillTrigger.ON_DASH, 3.00f, "phase_reload", 1f, 0f, "SKILL_STORM"),

        // ==================== TRIGGER 2: ON_KILL (8) ====================
        SkillDef("SK09_CORPSE_MINELAYER", "ألغام الجثث المتسلسلة", "الأعداء العاديون يتحولون لألغام زمردية تنفجر بعد 1.5ث", CombatArchetype.PHANTOM, SkillTrigger.ON_KILL, 0.20f, "corpse_mine", 95f, 1.6f, "SKILL_PHANTOM"),
        SkillDef("SK10_CHAIN_EXECUTION", "صاعقة القتل المتسلسل", "كل قتل يطلق برقاً سماوياً نحو أضعف عدو قريب", CombatArchetype.STORM, SkillTrigger.ON_KILL, 0.25f, "chain_execution", 280f, 1.2f, "SKILL_STORM"),
        SkillDef("SK11_VOID_IMPLOSION", "انطواء الفراغ الثلاثي", "كل ثالث قتيل يطلق موجة سحب للداخل غير مؤثرة على الزعماء", CombatArchetype.VOID, SkillTrigger.ON_KILL, 0.40f, "void_implosion", 190f, 1.4f, "SKILL_VOID"),
        SkillDef("SK12_PLASMA_BLOOM", "تفتح شظايا البلازما", "قتل عدو مذاب الدرع ينثر 4 شظايا بلازما سماوية", CombatArchetype.PLASMA, SkillTrigger.ON_KILL, 0.30f, "plasma_bloom", 4f, 1.1f, "SKILL_PLASMA"),
        SkillDef("SK13_SHRAPNEL_BURST", "انفجار الشظايا الفولاذية", "المقتولون ينثرون 5 شظايا حركية مرتدة", CombatArchetype.KINETIC, SkillTrigger.ON_KILL, 0.35f, "shrapnel_burst", 5f, 0.9f, "SKILL_KINETIC"),
        SkillDef("SK14_MAGNETIC_SIPHON", "شفط الجواهر المغناطيسي", "القتل يطلق موجة جذب سريعة لجواهر الخبرة والشظايا", CombatArchetype.VOID, SkillTrigger.ON_KILL, 4.00f, "magnetic_siphon", 420f, 1.8f, "SKILL_VOID"),
        SkillDef("SK15_OVERCLOCK_KILLSTREAM", "تدفق التسارع بالقتل", "5 قتلات خلال 4ث تطلق وابلاً متزامناً لكل الأسلحة", CombatArchetype.PLASMA, SkillTrigger.ON_KILL, 8.00f, "overclock_killstream", 2.5f, 5f, "SKILL_PLASMA"),
        SkillDef("SK16_SOUL_SHIELD_SLIVER", "شظايا درع الأرواح", "قتل النخبة أو كل 8 أعداء يمنح شحنة درع مصغر", CombatArchetype.PHANTOM, SkillTrigger.ON_KILL, 0.50f, "soul_shield_sliver", 2f, 0f, "SKILL_PHANTOM"),

        // ==================== TRIGGER 3: ON_HIT (8) ====================
        SkillDef("SK17_RICOCHET_MATRIX", "مصفوفة الارتداد", "ترتد المقذوفات مرة واحدة نحو أقرب عدو معادٍ", CombatArchetype.KINETIC, SkillTrigger.ON_HIT, 0.15f, "ricochet_matrix", 1f, 0f, "SKILL_KINETIC"),
        SkillDef("SK18_ARMOR_SHATTER", "تحطيم الدروع التراكمي", "5 إصابات على نفس الهدف تفجر دروعه بموجة سماوية", CombatArchetype.PLASMA, SkillTrigger.ON_HIT, 1.20f, "armor_shatter", 5f, 1.7f, "SKILL_PLASMA"),
        SkillDef("SK19_STATIC_ARC_PROCS", "شرارة الإصابة الرابعة", "كل رابع ضربة تقفز بقوس برق نحو عدوين قريبين", CombatArchetype.STORM, SkillTrigger.ON_HIT, 0.25f, "static_arc_procs", 4f, 1.0f, "SKILL_STORM"),
        SkillDef("SK20_PHASE_MARK_DETONATOR", "مفجر علامة الطور", "ضرب هدف معلّم بسلاح مختلف يفجر موجة فراغية", CombatArchetype.VOID, SkillTrigger.ON_HIT, 0.45f, "phase_mark_detonator", 130f, 1.6f, "SKILL_VOID"),
        SkillDef("SK21_CRYO_BRITTLE", "تفتت الصقيع الحاد", "ضرب عدو متجمد يطلق 3 إبر جليد خارقة خلفه", CombatArchetype.PHANTOM, SkillTrigger.ON_HIT, 0.80f, "cryo_brittle", 3f, 1.1f, "SKILL_PHANTOM"),
        SkillDef("SK22_GRAVITY_TETHER", "ربط الجاذبية الثنائي", "إصابة عدوين خلال 0.6ث تربطهما بخيط بنفسجي يجذبهما", CombatArchetype.VOID, SkillTrigger.ON_HIT, 2.50f, "gravity_tether", 220f, 1.2f, "SKILL_VOID"),
        SkillDef("SK23_EMP_INTERRUPTER", "معطل القناصة الكهرومغناطيسي", "الإصابات تعطل تصويب القناصين وتؤخر طلقاتهم", CombatArchetype.STORM, SkillTrigger.ON_HIT, 2.00f, "emp_interrupter", 1.4f, 0f, "SKILL_STORM"),
        SkillDef("SK24_MERCY_THRESHOLD", "حد الإعدام الفوري", "الأعداء غير الزعماء تحت 15% صحة يُعدمون بالضربة التالية", CombatArchetype.KINETIC, SkillTrigger.ON_HIT, 0.05f, "mercy_threshold", 0.15f, 0f, "SKILL_KINETIC"),

        // ==================== TRIGGER 4: PERIODIC_AURA (8) ====================
        SkillDef("SK25_ORBITAL_INTERCEPTOR", "المعترض المداري الآلي", "كل 3.5ث يدمر ليزر دفاعي أقرب طلقة حمراء قريبة", CombatArchetype.KINETIC, SkillTrigger.PERIODIC_AURA, 3.50f, "orbital_interceptor", 260f, 0f, "SKILL_KINETIC"),
        SkillDef("SK26_OVERCLOCK_HARVEST", "حصاد فرط الإيقاع", "جمع الجواهر يشحن مقياساً يطلق تسارع 3ث عند 100%", CombatArchetype.PLASMA, SkillTrigger.PERIODIC_AURA, 0.25f, "overclock_harvest", 3.0f, 0f, "SKILL_PLASMA"),
        SkillDef("SK27_TESLA_COIL_AURA", "هالة ملف تسلا", "كل 2.2ث يصعق أقرب 3 أعداء ضمن نطاق 200 وحدة", CombatArchetype.STORM, SkillTrigger.PERIODIC_AURA, 2.20f, "tesla_coil_aura", 200f, 1.3f, "SKILL_STORM"),
        SkillDef("SK28_CHRONO_BUBBLE", "قبة التباطؤ الزمني", "كل 6ث تفتح قبة زمردية 2.5ث تبطئ الطلقات المعادية 45%", CombatArchetype.PHANTOM, SkillTrigger.PERIODIC_AURA, 6.00f, "chrono_bubble", 190f, 2.5f, "SKILL_PHANTOM"),
        SkillDef("SK29_VOID_GRAVITY_PULSE", "نبضة الجاذبية الدورية", "كل 4.5ث تجمع الأعداء غير الزعماء نحو مركز التجمع", CombatArchetype.VOID, SkillTrigger.PERIODIC_AURA, 4.50f, "void_gravity_pulse", 250f, 1.1f, "SKILL_VOID"),
        SkillDef("SK30_PRISM_DRONE_ESCORT", "درون المنشور المرافق", "كل 3ث يطلق شعاعاً سماوياً باتجاه تصويب اللاعب", CombatArchetype.PLASMA, SkillTrigger.PERIODIC_AURA, 3.00f, "prism_drone_escort", 480f, 1.6f, "SKILL_PLASMA"),
        SkillDef("SK31_SYNERGY_OVERDRIVE", "اندفاع التآزر التكتيكي", "تفعيل الدعم التكتيكي يطلق موجة فائقة من كل الأسلحة", CombatArchetype.STORM, SkillTrigger.PERIODIC_AURA, 0.50f, "synergy_overdrive", 1f, 0f, "SKILL_STORM"),
        SkillDef("SK32_RAIL_BEACON_DROP", "منارة الضربة المدارية", "كل 7ث يستهدف أقوى عدو معادٍ بضربة سقوط عمودية", CombatArchetype.KINETIC, SkillTrigger.PERIODIC_AURA, 7.00f, "rail_beacon_drop", 100f, 2.8f, "SKILL_KINETIC"),

        // ==================== TRIGGER 5: ON_DAMAGE_OR_SHIELD (8) ====================
        SkillDef("SK33_PHASE_MIRROR", "مرآة الطور الواقية", "كل 8ث تولّد مرآة صد تحوّل الطلقات القريبة إلى خبرة", CombatArchetype.VOID, SkillTrigger.ON_DAMAGE_OR_SHIELD, 8.00f, "phase_mirror", 240f, 0f, "SKILL_VOID"),
        SkillDef("SK34_AEGIS_COUNTER_NOVA", "موجة إيجيس المرتدة", "تلقي الضرر أو بوابة الدرع يدفع غير الزعماء 360 درجة", CombatArchetype.KINETIC, SkillTrigger.ON_DAMAGE_OR_SHIELD, 1.50f, "aegis_counter_nova", 230f, 1.4f, "SKILL_KINETIC"),
        SkillDef("SK35_TEMPEST_RETALIATION", "انتقام العاصفة الفوري", "عند تلقي الضرر يصعق المهاجم و3 أعداء قريبين", CombatArchetype.STORM, SkillTrigger.ON_DAMAGE_OR_SHIELD, 1.20f, "tempest_retaliation", 260f, 1.6f, "SKILL_STORM"),
        SkillDef("SK36_EMERGENCY_PHASE_SHIFT", "الانتقال الطارئ الآمن", "عند انخفاض الصحة تحت 40% ينقلك 140 وحدة بأمان", CombatArchetype.PHANTOM, SkillTrigger.ON_DAMAGE_OR_SHIELD, 12.00f, "emergency_phase_shift", 140f, 0.40f, "SKILL_PHANTOM"),
        SkillDef("SK37_PLASMA_BARRIER_VENT", "تنفيس حاجز البلازما", "عند كسر أو شحن الدرع يطلق حلقة إذابة دروع", CombatArchetype.PLASMA, SkillTrigger.ON_DAMAGE_OR_SHIELD, 2.00f, "plasma_barrier_vent", 210f, 1.5f, "SKILL_PLASMA"),
        SkillDef("SK38_CHRONO_REWIND_GUARD", "درع الارتداد الزمني", "كل 18ث يعيد 35% من ضرر آخر 1.5ث عند تفعيل بوابة الدرع", CombatArchetype.PHANTOM, SkillTrigger.ON_DAMAGE_OR_SHIELD, 18.00f, "chrono_rewind_guard", 0.35f, 0f, "SKILL_PHANTOM"),
        SkillDef("SK39_VOID_ABSORB_VORTEX", "دوامة امتصاص الفراغ", "بعد الضرر يفتح قوس امتصاص 1.5ث يمحو الطلقات الحمراء", CombatArchetype.VOID, SkillTrigger.ON_DAMAGE_OR_SHIELD, 6.00f, "void_absorb_vortex", 1.5f, 140f, "SKILL_VOID"),
        SkillDef("SK40_PLASMA_OVERLOAD", "فرط شحن البلازما الدفاعي", "تلقي الضرر يشحن الأسلحة بإذابة دروع مضمونة 3ث", CombatArchetype.PLASMA, SkillTrigger.ON_DAMAGE_OR_SHIELD, 7.00f, "plasma_overload", 3.0f, 0f, "SKILL_PLASMA")
    )

    private val idLookup = HashMap<String, SkillDef>(64).apply {
        for (i in allSkills.indices) {
            put(allSkills[i].id, allSkills[i])
        }
    }

    private val indexLookup = HashMap<String, Int>(64).apply {
        for (i in allSkills.indices) {
            put(allSkills[i].id, i)
        }
    }

    fun byId(id: String): SkillDef? = idLookup[id]

    fun indexOf(id: String): Int = indexLookup[id] ?: -1

    fun countByTrigger(trigger: SkillTrigger): Int {
        var c = 0
        for (i in allSkills.indices) if (allSkills[i].trigger == trigger) c++
        return c
    }

    fun countByArchetype(archetype: CombatArchetype): Int {
        var c = 0
        for (i in allSkills.indices) if (allSkills[i].archetype == archetype) c++
        return c
    }

    fun iconForSkill(def: SkillDef): VectorIconKind = when (def.archetype) {
        CombatArchetype.KINETIC -> VectorIconKind.WEAPON_KINETIC
        CombatArchetype.PLASMA -> VectorIconKind.WEAPON_PLASMA
        CombatArchetype.STORM -> VectorIconKind.WEAPON_ARC
        CombatArchetype.VOID -> VectorIconKind.WEAPON_VOID
        CombatArchetype.PHANTOM -> VectorIconKind.WEAPON_SWARM
    }
}
