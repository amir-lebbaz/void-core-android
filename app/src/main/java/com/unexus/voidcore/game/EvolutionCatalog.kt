package com.unexus.voidcore.game

/**
 * Phase 4 Complete 50-Evolution Matrix:
 * - 30 Slot-Freeing Fusions (FUSION_SLOT_FREEING, 3 per each of the 10 cross-family pairs)
 * - 20 Apex Morphs (APEX_MORPH, 4 per each of the 5 CombatArchetype families)
 * Zero enemy red (#FF2A4B) or fiery orange (#FF7A00); zero emojis.
 */
object EvolutionCatalog {

    val allEvolutions: List<EvolutionDef> = listOf(
        // ==================== PART A: 30 SLOT-FREEING FUSIONS (Weapon + Weapon) ====================
        // KINETIC + PLASMA (3)
        EvolutionDef("EV01_NOVA_BREACHER", "مخترق النوفا", "موجة بلازما خارقة تفجر أهداف إذابة الدروع", EvolutionKind.FUSION_SLOT_FREEING, "K02_SHATTER_SCATTER", "P01_PLASMA_TORRENT", "EVW_EV01_NOVA_BREACHER", CombatArchetype.PLASMA),
        EvolutionDef("EV02_HYPERION_RAIL_LANCE", "رمح هايبريون الحراري", "شعاع غاوس حراري مزدوج يحرق الصفوف", EvolutionKind.FUSION_SLOT_FREEING, "K03_GAUSS_RAILGUN", "P02_SOLAR_LANCE", "EVW_EV02_HYPERION_RAIL_LANCE", CombatArchetype.KINETIC),
        EvolutionDef("EV03_ORBITAL_SOLAR_HAMMER", "مطرقة الشمس المدارية", "عمود سماوي سياني ذهبي يحطم الدروع", EvolutionKind.FUSION_SLOT_FREEING, "K08_ORBITAL_KINETIC_ROD", "P08_STARFALL_BEAM", "EVW_EV03_ORBITAL_SOLAR_HAMMER", CombatArchetype.PLASMA),

        // KINETIC + STORM (3)
        EvolutionDef("EV04_TESLA_CHAKRAM", "شاكرام تسلا المداري", "أقراص مكهربة تدور وتربط الأعداء بالصواعق", EvolutionKind.FUSION_SLOT_FREEING, "K04_RICOCHET_DISC", "S01_ARC_STORM", "EVW_EV04_TESLA_CHAKRAM", CombatArchetype.STORM),
        EvolutionDef("EV05_THUNDER_GATLING", "رشاش الرعد الدوار", "وابل دوار يطلق قذائف برق متسلسلة", EvolutionKind.FUSION_SLOT_FREEING, "K05_VULCAN_GATLING", "S08_STORM_SEEKERS", "EVW_EV05_THUNDER_GATLING", CombatArchetype.KINETIC),
        EvolutionDef("EV06_VOLT_BUNKER_ARRAY", "مصفوفة الحصن الصاعق", "أبراج حراسة مترابطة بحواجز برق حية", EvolutionKind.FUSION_SLOT_FREEING, "K07_SENTRY_AUTOTURRET", "S03_TESLA_PYLON", "EVW_EV06_VOLT_BUNKER_ARRAY", CombatArchetype.STORM),

        // KINETIC + VOID (3)
        EvolutionDef("EV07_GRAVITY_BREAKER_MAUL", "مطرقة كاسر الجاذبية", "تسحب غير الزعماء ثم تسحقهم بقوس ثقيل", EvolutionKind.FUSION_SLOT_FREEING, "K06_SEISMIC_HAMMER", "V01_VOID_RIFT_ORB", "EVW_EV07_GRAVITY_BREAKER_MAUL", CombatArchetype.VOID),
        EvolutionDef("EV08_EVENT_HORIZON_RAIL", "سكة أفق الحدث", "شعاع فراغي يمزق الدروع عبر الساحة", EvolutionKind.FUSION_SLOT_FREEING, "K03_GAUSS_RAILGUN", "V04_NULL_BEAM", "EVW_EV08_EVENT_HORIZON_RAIL", CombatArchetype.VOID),
        EvolutionDef("EV09_SINGULARITY_CARBINE", "بندقية التفرد المزدوجة", "طلقات نبض تترك آبار جاذبية مصغرة", EvolutionKind.FUSION_SLOT_FREEING, "K01_PULSE_CARBINE", "V03_SINGULARITY_WELL", "EVW_EV09_SINGULARITY_CARBINE", CombatArchetype.KINETIC),

        // KINETIC + PHANTOM (3)
        EvolutionDef("EV10_CRYO_CLUSTER_BARRAGE", "وابل الصقيع العنقودي", "صواريخ عنقودية تجمد الحشود في حلقات صقيع", EvolutionKind.FUSION_SLOT_FREEING, "K02_SHATTER_SCATTER", "F01_SWARM_MISSILES", "EVW_EV10_CRYO_CLUSTER_BARRAGE", CombatArchetype.PHANTOM),
        EvolutionDef("EV11_GLACIAL_RICOCHET", "ارتداد الجليد القاطع", "أقراص صقيع مرتدة تنثر إبراً متجمدة", EvolutionKind.FUSION_SLOT_FREEING, "K04_RICOCHET_DISC", "F04_CRYO_SHARD_VOLLEY", "EVW_EV11_GLACIAL_RICOCHET", CombatArchetype.PHANTOM),
        EvolutionDef("EV12_PHANTOM_KILLBOX", "صندوق القتل الطيفي", "برج خداع زمردي يطلق نيران قمع سريعة", EvolutionKind.FUSION_SLOT_FREEING, "K07_SENTRY_AUTOTURRET", "F07_HOLO_DECOY_DRONE", "EVW_EV12_PHANTOM_KILLBOX", CombatArchetype.KINETIC),

        // PLASMA + STORM (3)
        EvolutionDef("EV13_MAGNETAR_TEMPEST", "عاصفة المغنطار", "أقواس بلازما وبرق تذيب الدروع وتشل الأعداء", EvolutionKind.FUSION_SLOT_FREEING, "P01_PLASMA_TORRENT", "S01_ARC_STORM", "EVW_EV13_MAGNETAR_TEMPEST", CombatArchetype.STORM),
        EvolutionDef("EV14_ION_STORM_WHIP", "سوط عاصفة الأيونات", "جلدة كهربائية حرارية مزدوجة المسح", EvolutionKind.FUSION_SLOT_FREEING, "P05_THERMAL_WHIP", "S02_VOLT_WHIP", "EVW_EV14_ION_STORM_WHIP", CombatArchetype.PLASMA),
        EvolutionDef("EV15_PLASMA_STATIC_MORTAR", "هاون الاحتواء الساكن", "مناطق بلازما مكهربة تحرق وتبطئ الحشود", EvolutionKind.FUSION_SLOT_FREEING, "P03_MAGMA_POOL_MORTAR", "S06_STATIC_FIELD", "EVW_EV15_PLASMA_STATIC_MORTAR", CombatArchetype.STORM),

        // PLASMA + VOID (3)
        EvolutionDef("EV16_PRISM_SATELLITE_ARRAY", "مصفوفة أقمار المنشور", "3 أقمار منشورية تشكل مثلث ليزر قاطع", EvolutionKind.FUSION_SLOT_FREEING, "P06_PRISM_BEAM_NODE", "V06_GRAVITY_SATELLITES", "EVW_EV16_PRISM_SATELLITE_ARRAY", CombatArchetype.PLASMA),
        EvolutionDef("EV17_ECLIPSE_NOVA_CANNON", "مدفع نوفا الكسوف", "حلقة انطواء تتبعها موجة مستعر فائقة", EvolutionKind.FUSION_SLOT_FREEING, "P04_NOVA_CANNON", "V08_ECLIPSE_COLLAPSE", "EVW_EV17_ECLIPSE_NOVA_CANNON", CombatArchetype.VOID),
        EvolutionDef("EV18_VOIDFIRE_SWARM", "سرب نار الفراغ", "صواريخ موجهة تذيب الدروع وتعلّم الأهداف", EvolutionKind.FUSION_SLOT_FREEING, "P07_ION_CLUSTER", "V05_VOID_SEEKERS", "EVW_EV18_VOIDFIRE_SWARM", CombatArchetype.VOID),

        // PLASMA + PHANTOM (3)
        EvolutionDef("EV19_ORBITAL_HYPER_STRIKE", "الضربة المدارية الفائقة", "منارات استهداف تستدعي أعمدة سماوية متزامنة", EvolutionKind.FUSION_SLOT_FREEING, "P08_STARFALL_BEAM", "F01_SWARM_MISSILES", "EVW_EV19_ORBITAL_HYPER_STRIKE", CombatArchetype.PLASMA),
        EvolutionDef("EV20_NANITE_MELTDOWN", "انصهار النانيت التآكلي", "برك نانيت وبلازما تذيب الدروع بسرعة", EvolutionKind.FUSION_SLOT_FREEING, "P03_MAGMA_POOL_MORTAR", "F05_NANITE_CLOUD", "EVW_EV20_NANITE_MELTDOWN", CombatArchetype.PHANTOM),
        EvolutionDef("EV21_SOLAR_MIRAGE_LANCE", "رمح السراب الحراري", "ثلاثة رماح طيفية حرارية متوازية", EvolutionKind.FUSION_SLOT_FREEING, "P02_SOLAR_LANCE", "F02_PHANTOM_DAGGERS", "EVW_EV21_SOLAR_MIRAGE_LANCE", CombatArchetype.PLASMA),

        // STORM + VOID (3)
        EvolutionDef("EV22_ABYSSAL_THUNDER_STRIKE", "صاعقة الهاوية المدارية", "صواعق فراغية تسحب غير الزعماء للمركز", EvolutionKind.FUSION_SLOT_FREEING, "S05_THUNDER_STRIKE", "V08_ECLIPSE_COLLAPSE", "EVW_EV22_ABYSSAL_THUNDER_STRIKE", CombatArchetype.STORM),
        EvolutionDef("EV23_EMP_SINGULARITY", "تفرد النبض المعطل", "قبة جاذبية كهرومغناطيسية تعطل الرماة", EvolutionKind.FUSION_SLOT_FREEING, "S07_EMP_SHOCKWAVE", "V03_SINGULARITY_WELL", "EVW_EV23_EMP_SINGULARITY", CombatArchetype.VOID),
        EvolutionDef("EV24_STORM_OBELISK", "مسلة العاصفة المدارية", "مسلة فراغ محاطة بكرات رعد حية", EvolutionKind.FUSION_SLOT_FREEING, "S04_BALL_LIGHTNING", "V07_OBELISK_MONOLITH", "EVW_EV24_STORM_OBELISK", CombatArchetype.STORM),

        // STORM + PHANTOM (3)
        EvolutionDef("EV25_CHRONO_TEMPEST", "عاصفة التباطؤ الزمني", "موجة EMP زمنية تبطئ المقذوفات والأعداء", EvolutionKind.FUSION_SLOT_FREEING, "S07_EMP_SHOCKWAVE", "F08_CHRONO_PULSE", "EVW_EV25_CHRONO_TEMPEST", CombatArchetype.PHANTOM),
        EvolutionDef("EV26_SPECTRAL_ARC_BLADES", "نصال القوس الطيفي", "نصال طيفية مكهربة تدور بسرعة فائقة", EvolutionKind.FUSION_SLOT_FREEING, "S02_VOLT_WHIP", "F03_MIRAGE_BLADES", "EVW_EV26_SPECTRAL_ARC_BLADES", CombatArchetype.STORM),
        EvolutionDef("EV27_CRYO_LIGHTNING_SEEKERS", "سهام البرق المتجمدة", "إبر متعقبة تجمع الصعق والتجميد", EvolutionKind.FUSION_SLOT_FREEING, "S08_STORM_SEEKERS", "F04_CRYO_SHARD_VOLLEY", "EVW_EV27_CRYO_LIGHTNING_SEEKERS", CombatArchetype.PHANTOM),

        // VOID + PHANTOM (3)
        EvolutionDef("EV28_REAPER_ECLIPSE_SCYTHE", "منجل كسوف الحاصد", "قطع دائري بنفسجي زمردي يعلّم ويمتص", EvolutionKind.FUSION_SLOT_FREEING, "V02_ABYSSAL_SCYTHE", "F06_SPECTRAL_LASH", "EVW_EV28_REAPER_ECLIPSE_SCYTHE", CombatArchetype.VOID),
        EvolutionDef("EV29_PHANTOM_VOID_SWARM", "سرب الفراغ الطيفي", "صواريخ فراغية تنثر سحب نانيت عند الإصابة", EvolutionKind.FUSION_SLOT_FREEING, "V05_VOID_SEEKERS", "F05_NANITE_CLOUD", "EVW_EV29_PHANTOM_VOID_SWARM", CombatArchetype.PHANTOM),
        EvolutionDef("EV30_CHRONO_GRAVITY_WELL", "بئر الجاذبية الزمني", "ثقب أسود زمني يبطئ ويجمع غير الزعماء", EvolutionKind.FUSION_SLOT_FREEING, "V01_VOID_RIFT_ORB", "F08_CHRONO_PULSE", "EVW_EV30_CHRONO_GRAVITY_WELL", CombatArchetype.VOID),

        // ==================== PART B: 20 APEX MORPHS (Weapon + Skill) ====================
        // KINETIC (4)
        EvolutionDef("AP01_AEGIS_PULSE_CANNON", "مدفع نبض إيجيس الأقصى", "رشاش فائق يطلق قذائف حواجز مرتدة", EvolutionKind.APEX_MORPH, "K01_PULSE_CARBINE", "SK01_DEFLECT_DASH", "EVW_AP01_AEGIS_PULSE_CANNON", CombatArchetype.KINETIC),
        EvolutionDef("AP02_SHRAPNEL_STORM_FLAK", "عاصفة شظايا الفولاذ", "وابل ثقيل يتشظى إلى نصال مرتدة", EvolutionKind.APEX_MORPH, "K02_SHATTER_SCATTER", "SK13_SHRAPNEL_BURST", "EVW_AP02_SHRAPNEL_STORM_FLAK", CombatArchetype.KINETIC),
        EvolutionDef("AP03_EXECUTIONER_RAILGUN", "مدفع غاوس الجلاد", "شعاع خارق يمزق الأهداف الضعيفة دون مساس بالزعماء", EvolutionKind.APEX_MORPH, "K03_GAUSS_RAILGUN", "SK24_MERCY_THRESHOLD", "EVW_AP03_EXECUTIONER_RAILGUN", CombatArchetype.KINETIC),
        EvolutionDef("AP04_TITAN_SHOCK_HAMMER", "مطرقة صدمة العملاق", "ضربة زلزالية شاملة تدفع غير الزعماء للخارج", EvolutionKind.APEX_MORPH, "K06_SEISMIC_HAMMER", "SK34_AEGIS_COUNTER_NOVA", "EVW_AP04_TITAN_SHOCK_HAMMER", CombatArchetype.KINETIC),

        // PLASMA (4)
        EvolutionDef("AP05_VOIDFIRE_INCINERATOR", "محرق نار البلازما", "تيار سياني بنفسجي مستمر يذيب الدروع", EvolutionKind.APEX_MORPH, "P01_PLASMA_TORRENT", "SK03_PLASMA_AFTERBURN", "EVW_AP05_VOIDFIRE_INCINERATOR", CombatArchetype.PLASMA),
        EvolutionDef("AP06_SUPERNOVA_BEAM_LANCE", "رمح شعاع السوبرنوفا", "رمح خارق يفجر الدروع على طول المسار", EvolutionKind.APEX_MORPH, "P02_SOLAR_LANCE", "SK18_ARMOR_SHATTER", "EVW_AP06_SUPERNOVA_BEAM_LANCE", CombatArchetype.PLASMA),
        EvolutionDef("AP07_HYPER_HARVEST_NOVA", "نوفا الحصاد المتسارعة", "حلقة بلازما مزدوجة تتسارع مع جمع الخبرة", EvolutionKind.APEX_MORPH, "P04_NOVA_CANNON", "SK26_OVERCLOCK_HARVEST", "EVW_AP07_HYPER_HARVEST_NOVA", CombatArchetype.PLASMA),
        EvolutionDef("AP08_PRISM_OVERLOAD_BEACON", "منارة المنشور الفائق", "أبراج منشورية متزامنة تمسح الساحة بالليزر", EvolutionKind.APEX_MORPH, "P06_PRISM_BEAM_NODE", "SK30_PRISM_DRONE_ESCORT", "EVW_AP08_PRISM_OVERLOAD_BEACON", CombatArchetype.PLASMA),

        // STORM (4)
        EvolutionDef("AP09_GOD_ARC_CATACLYSM", "كارثة القوس الإعصاري", "شبكة برق من 10 قفزات تنتقل تلقائياً", EvolutionKind.APEX_MORPH, "S01_ARC_STORM", "SK10_CHAIN_EXECUTION", "EVW_AP09_GOD_ARC_CATACLYSM", CombatArchetype.STORM),
        EvolutionDef("AP10_TESLA_FORTRESS_GRID", "شبكة حصن تسلا", "مصفوفة تسلا ثلاثية تصعق كل من بداخلها", EvolutionKind.APEX_MORPH, "S03_TESLA_PYLON", "SK27_TESLA_COIL_AURA", "EVW_AP10_TESLA_FORTRESS_GRID", CombatArchetype.STORM),
        EvolutionDef("AP11_EMP_JUDGMENT_STRIKE", "ضربة حكم EMP", "ثلاث صواعق عمودية تعطل أسلحة الأعداء", EvolutionKind.APEX_MORPH, "S05_THUNDER_STRIKE", "SK23_EMP_INTERRUPTER", "EVW_AP11_EMP_JUDGMENT_STRIKE", CombatArchetype.STORM),
        EvolutionDef("AP12_BALL_TEMPEST_ORBIT", "مدار عاصفة الرعد", "كرات رعدية دوارة تطلق شرارات شلل", EvolutionKind.APEX_MORPH, "S04_BALL_LIGHTNING", "SK19_STATIC_ARC_PROCS", "EVW_AP12_BALL_TEMPEST_ORBIT", CombatArchetype.STORM),

        // VOID (4)
        EvolutionDef("AP13_SLIPSTREAM_SINGULARITY", "تفرد الانزلاق الجاذب", "صدع فراغي يسحب غير الزعماء نحو المركز", EvolutionKind.APEX_MORPH, "V03_SINGULARITY_WELL", "SK02_SLIPSTREAM_RIFT", "EVW_AP13_SLIPSTREAM_SINGULARITY", CombatArchetype.VOID),
        EvolutionDef("AP14_MARK_REAPER_SCYTHE", "منجل حاصد العلامات", "منجل واسع يفجر علامات الطور تلقائياً", EvolutionKind.APEX_MORPH, "V02_ABYSSAL_SCYTHE", "SK20_PHASE_MARK_DETONATOR", "EVW_AP14_MARK_REAPER_SCYTHE", CombatArchetype.VOID),
        EvolutionDef("AP15_MIRROR_NULL_BEAM", "شعاع مرآة العدم", "شعاع تفكيك يمحو الدروع بعمق فائق", EvolutionKind.APEX_MORPH, "V04_NULL_BEAM", "SK33_PHASE_MIRROR", "EVW_AP15_MIRROR_NULL_BEAM", CombatArchetype.VOID),
        EvolutionDef("AP16_OBELISK_DOMINION", "هيمنة مسلة الفراغ", "مسلتان فراغيتان تنبضان بموجات سحب آمنة للزعماء", EvolutionKind.APEX_MORPH, "V07_OBELISK_MONOLITH", "SK29_VOID_GRAVITY_PULSE", "EVW_AP16_OBELISK_DOMINION", CombatArchetype.VOID),

        // PHANTOM (4)
        EvolutionDef("AP17_MINELAYER_SWARM", "سرب زارع الألغام", "صواريخ متعقبة تخترق وتعلّم بضراوة", EvolutionKind.APEX_MORPH, "F01_SWARM_MISSILES", "SK09_CORPSE_MINELAYER", "EVW_AP17_MINELAYER_SWARM", CombatArchetype.PHANTOM),
        EvolutionDef("AP18_GLACIAL_SHATTER_VOLLEY", "وابل التحطم الجليدي", "مروحة صقيع فائقة تجمد وتخترق الحشود", EvolutionKind.APEX_MORPH, "F04_CRYO_SHARD_VOLLEY", "SK21_CRYO_BRITTLE", "EVW_AP18_GLACIAL_SHATTER_VOLLEY", CombatArchetype.PHANTOM),
        EvolutionDef("AP19_MIRAGE_ASSASSIN_RING", "حلقة قاتل السراب", "6 نصال طيفية مدارية تحصد الأهداف الخلفية", EvolutionKind.APEX_MORPH, "F03_MIRAGE_BLADES", "SK05_PHANTOM_AFTERIMAGE", "EVW_AP19_MIRAGE_ASSASSIN_RING", CombatArchetype.PHANTOM),
        EvolutionDef("AP20_CHRONO_ZERO_FIELD", "حقل الصفر الزمني", "موجة سكون زمردية تجمد وتبطئ الأعداء", EvolutionKind.APEX_MORPH, "F08_CHRONO_PULSE", "SK28_CHRONO_BUBBLE", "EVW_AP20_CHRONO_ZERO_FIELD", CombatArchetype.PHANTOM)
    )

    val evolvedWeapons: List<WeaponDef> = listOf(
        WeaponDef("EVW_EV01_NOVA_BREACHER", "مخترق النوفا", "موجة بلازما خارقة", CombatArchetype.PLASMA, DeliveryPrimitive.NOVA_PULSE, 1.45f, 2.4f, 250f, 0f, 250f, 1, 99, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFF00E5FF.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV02_HYPERION_RAIL_LANCE", "رمح هايبريون الحراري", "شعاع حراري مزدوج", CombatArchetype.KINETIC, DeliveryPrimitive.PIERCING_BEAM, 1.25f, 3.0f, 720f, 0f, 20f, 1, 99, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFFEAAA00.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV03_ORBITAL_SOLAR_HAMMER", "مطرقة الشمس المدارية", "ضربة مدارية سيانية ذهبية", CombatArchetype.PLASMA, DeliveryPrimitive.SKY_STRIKE, 1.85f, 3.6f, 560f, 0f, 120f, 1, 99, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFFEAAA00.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV04_TESLA_CHAKRAM", "شاكرام تسلا المداري", "أقراص برق مدارية", CombatArchetype.STORM, DeliveryPrimitive.ORBIT_DISC, 0.22f, 1.45f, 145f, 4.8f, 22f, 4, 99, 3, StatusKind.MICRO_STUN, 0xFFF4FAFF.toInt(), 0xFF38BDF8.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV05_THUNDER_GATLING", "رشاش الرعد الدوار", "وابل رعدي سريع", CombatArchetype.KINETIC, DeliveryPrimitive.PROJECTILE_VOLLEY, 0.28f, 0.92f, 540f, 880f, 7f, 5, 1, 1, StatusKind.MICRO_STUN, 0xFFF4FAFF.toInt(), 0xFF38BDF8.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV06_VOLT_BUNKER_ARRAY", "مصفوفة الحصن الصاعق", "أبراج برق مترابطة", CombatArchetype.STORM, DeliveryPrimitive.DEPLOYABLE_TURRET, 2.50f, 1.35f, 460f, 780f, 18f, 1, 1, 0, StatusKind.MICRO_STUN, 0xFFF4FAFF.toInt(), 0xFF22D3EE.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV07_GRAVITY_BREAKER_MAUL", "مطرقة كاسر الجاذبية", "قوس سحق جاذب", CombatArchetype.VOID, DeliveryPrimitive.MELEE_SWEEP, 1.10f, 2.5f, 210f, 0f, 195f, 1, 99, 0, StatusKind.VOID_PULL, 0xFFF4FAFF.toInt(), 0xFFC832FF.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV08_EVENT_HORIZON_RAIL", "سكة أفق الحدث", "شعاع فراغي ماحق", CombatArchetype.VOID, DeliveryPrimitive.PIERCING_BEAM, 1.30f, 3.1f, 700f, 0f, 18f, 1, 99, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFFC832FF.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV09_SINGULARITY_CARBINE", "بندقية التفرد المزدوجة", "طلقات جاذبة سريعة", CombatArchetype.KINETIC, DeliveryPrimitive.PROJECTILE_VOLLEY, 0.44f, 1.15f, 540f, 820f, 8f, 3, 2, 0, StatusKind.VOID_PULL, 0xFFF4FAFF.toInt(), 0xFF8B5CF6.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV10_CRYO_CLUSTER_BARRAGE", "وابل الصقيع العنقودي", "صواريخ تجميد عنقودية", CombatArchetype.PHANTOM, DeliveryPrimitive.HOMING_SWARM, 0.90f, 1.35f, 640f, 700f, 9f, 5, 0, 0, StatusKind.CRYOSTASIS, 0xFFF4FAFF.toInt(), 0xFF00FF9C.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV11_GLACIAL_RICOCHET", "ارتداد الجليد القاطع", "شاكرام صقيع دوار", CombatArchetype.PHANTOM, DeliveryPrimitive.ORBIT_DISC, 0.24f, 1.30f, 140f, 4.4f, 20f, 3, 99, 4, StatusKind.CRYOSTASIS, 0xFFF4FAFF.toInt(), 0xFF6EE7B7.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV12_PHANTOM_KILLBOX", "صندوق القتل الطيفي", "برج قمع زمردي", CombatArchetype.KINETIC, DeliveryPrimitive.DEPLOYABLE_TURRET, 2.60f, 1.25f, 450f, 760f, 18f, 1, 1, 0, StatusKind.PHASE_MARK, 0xFFF4FAFF.toInt(), 0xFF00FF9C.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV13_MAGNETAR_TEMPEST", "عاصفة المغنطار", "سلسلة برق وبلازما", CombatArchetype.STORM, DeliveryPrimitive.CHAIN_ARC, 0.95f, 1.95f, 580f, 0f, 290f, 7, 0, 6, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFF00E5FF.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV14_ION_STORM_WHIP", "سوط عاصفة الأيونات", "جلدة كهربائية حرارية", CombatArchetype.PLASMA, DeliveryPrimitive.MELEE_SWEEP, 0.82f, 2.20f, 205f, 0f, 190f, 1, 99, 0, StatusKind.MICRO_STUN, 0xFFF4FAFF.toInt(), 0xFF22D3EE.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV15_PLASMA_STATIC_MORTAR", "هاون الاحتواء الساكن", "برك بلازما مشحونة", CombatArchetype.STORM, DeliveryPrimitive.GROUND_ZONE, 1.80f, 1.35f, 420f, 0f, 135f, 1, 99, 0, StatusKind.MICRO_STUN, 0xFFF4FAFF.toInt(), 0xFF00E5FF.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV16_PRISM_SATELLITE_ARRAY", "مصفوفة أقمار المنشور", "أقمار منشور ليزرية", CombatArchetype.PLASMA, DeliveryPrimitive.DEPLOYABLE_TURRET, 2.40f, 1.45f, 480f, 800f, 20f, 1, 2, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFF00FFB3.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV17_ECLIPSE_NOVA_CANNON", "مدفع نوفا الكسوف", "موجة كسوف جاذبة", CombatArchetype.VOID, DeliveryPrimitive.NOVA_PULSE, 1.60f, 2.55f, 255f, 0f, 255f, 1, 99, 0, StatusKind.VOID_PULL, 0xFFF4FAFF.toInt(), 0xFFC832FF.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV18_VOIDFIRE_SWARM", "سرب نار الفراغ", "صواريخ فراغية حارقة", CombatArchetype.VOID, DeliveryPrimitive.HOMING_SWARM, 0.92f, 1.40f, 650f, 690f, 9f, 5, 0, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFFC832FF.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV19_ORBITAL_HYPER_STRIKE", "الضربة المدارية الفائقة", "ضربة سماوية مركزة", CombatArchetype.PLASMA, DeliveryPrimitive.SKY_STRIKE, 1.75f, 3.55f, 560f, 0f, 115f, 1, 99, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFF00E5FF.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV20_NANITE_MELTDOWN", "انصهار النانيت التآكلي", "برك نانيت مذيبة", CombatArchetype.PHANTOM, DeliveryPrimitive.GROUND_ZONE, 1.85f, 1.40f, 400f, 0f, 130f, 1, 99, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFF00FF9C.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV21_SOLAR_MIRAGE_LANCE", "رمح السراب الحراري", "شعاع طيفي خارق", CombatArchetype.PLASMA, DeliveryPrimitive.PIERCING_BEAM, 1.20f, 2.85f, 680f, 0f, 18f, 1, 99, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFF00FFB3.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV22_ABYSSAL_THUNDER_STRIKE", "صاعقة الهاوية المدارية", "صاعقة فراغ جاذبة", CombatArchetype.STORM, DeliveryPrimitive.SKY_STRIKE, 1.80f, 3.45f, 560f, 0f, 110f, 1, 99, 0, StatusKind.VOID_PULL, 0xFFF4FAFF.toInt(), 0xFF38BDF8.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV23_EMP_SINGULARITY", "تفرد النبض المعطل", "قبة جاذبية معطلة", CombatArchetype.VOID, DeliveryPrimitive.NOVA_PULSE, 1.65f, 2.35f, 250f, 0f, 250f, 1, 99, 0, StatusKind.EMP_DISRUPT, 0xFFF4FAFF.toInt(), 0xFF8B5CF6.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV24_STORM_OBELISK", "مسلة العاصفة المدارية", "مسلة برق حية", CombatArchetype.STORM, DeliveryPrimitive.DEPLOYABLE_TURRET, 2.45f, 1.40f, 460f, 760f, 20f, 1, 1, 0, StatusKind.MICRO_STUN, 0xFFF4FAFF.toInt(), 0xFF38BDF8.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV25_CHRONO_TEMPEST", "عاصفة التباطؤ الزمني", "موجة تجميد وتعطيل", CombatArchetype.PHANTOM, DeliveryPrimitive.NOVA_PULSE, 1.70f, 2.25f, 245f, 0f, 245f, 1, 99, 0, StatusKind.CRYOSTASIS, 0xFFF4FAFF.toInt(), 0xFF00FF9C.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV26_SPECTRAL_ARC_BLADES", "نصال القوس الطيفي", "نصال مدارية مكهربة", CombatArchetype.STORM, DeliveryPrimitive.ORBIT_DISC, 0.20f, 1.38f, 138f, 5.0f, 20f, 4, 99, 0, StatusKind.MICRO_STUN, 0xFFF4FAFF.toInt(), 0xFF00FF9C.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV27_CRYO_LIGHTNING_SEEKERS", "سهام البرق المتجمدة", "صواريخ صعق وتجميد", CombatArchetype.PHANTOM, DeliveryPrimitive.HOMING_SWARM, 0.88f, 1.30f, 640f, 720f, 8f, 5, 0, 0, StatusKind.CRYOSTASIS, 0xFFF4FAFF.toInt(), 0xFF6EE7B7.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV28_REAPER_ECLIPSE_SCYTHE", "منجل كسوف الحاصد", "قطع كاسح شامل", CombatArchetype.VOID, DeliveryPrimitive.MELEE_SWEEP, 0.85f, 2.45f, 215f, 0f, 205f, 1, 99, 0, StatusKind.PHASE_MARK, 0xFFF4FAFF.toInt(), 0xFFC832FF.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV29_PHANTOM_VOID_SWARM", "سرب الفراغ الطيفي", "سرب فراغي متعقب", CombatArchetype.PHANTOM, DeliveryPrimitive.HOMING_SWARM, 0.92f, 1.38f, 650f, 700f, 9f, 5, 0, 0, StatusKind.PHASE_MARK, 0xFFF4FAFF.toInt(), 0xFF00FF9C.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),
        WeaponDef("EVW_EV30_CHRONO_GRAVITY_WELL", "بئر الجاذبية الزمني", "نطاق سحب وتجميد", CombatArchetype.VOID, DeliveryPrimitive.GROUND_ZONE, 1.95f, 1.45f, 400f, 0f, 140f, 1, 99, 0, StatusKind.VOID_PULL, 0xFFF4FAFF.toInt(), 0xFF8B5CF6.toInt(), "FUSION_HYBRID", isEvolutionOnly = true),

        // 20 APEX MORPHS
        WeaponDef("EVW_AP01_AEGIS_PULSE_CANNON", "مدفع نبض إيجيس الأقصى", "رشاش نبال حركي مرتد", CombatArchetype.KINETIC, DeliveryPrimitive.PROJECTILE_VOLLEY, 0.34f, 1.10f, 560f, 860f, 8f, 4, 2, 2, StatusKind.NONE, 0xFFF4FAFF.toInt(), 0xFFD8ECFF.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP02_SHRAPNEL_STORM_FLAK", "عاصفة شظايا الفولاذ", "رشقة شظايا مرتدة", CombatArchetype.KINETIC, DeliveryPrimitive.PROJECTILE_VOLLEY, 0.80f, 0.95f, 440f, 780f, 8f, 8, 1, 2, StatusKind.NONE, 0xFFF4FAFF.toInt(), 0xFF66E8FF.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP03_EXECUTIONER_RAILGUN", "مدفع غاوس الجلاد", "شعاع جلاد خارق", CombatArchetype.KINETIC, DeliveryPrimitive.PIERCING_BEAM, 1.35f, 3.20f, 720f, 0f, 18f, 1, 99, 0, StatusKind.PHASE_MARK, 0xFFF4FAFF.toInt(), 0xFFD8ECFF.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP04_TITAN_SHOCK_HAMMER", "مطرقة صدمة العملاق", "مطرقة زلزالية دافعة", CombatArchetype.KINETIC, DeliveryPrimitive.MELEE_SWEEP, 1.05f, 2.65f, 220f, 0f, 210f, 1, 99, 0, StatusKind.MICRO_STUN, 0xFFF4FAFF.toInt(), 0xFFEAAA00.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP05_VOIDFIRE_INCINERATOR", "محرق نار البلازما", "تيار بلازما مزدوج", CombatArchetype.PLASMA, DeliveryPrimitive.PROJECTILE_VOLLEY, 0.48f, 1.25f, 520f, 780f, 9f, 4, 2, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFF00E5FF.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP06_SUPERNOVA_BEAM_LANCE", "رمح شعاع السوبرنوفا", "شعاع حراري متفجر", CombatArchetype.PLASMA, DeliveryPrimitive.PIERCING_BEAM, 1.20f, 3.05f, 680f, 0f, 20f, 1, 99, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFF00FFB3.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP07_HYPER_HARVEST_NOVA", "نوفا الحصاد المتسارعة", "نوفا بلازما متسارعة", CombatArchetype.PLASMA, DeliveryPrimitive.NOVA_PULSE, 1.50f, 2.45f, 245f, 0f, 245f, 1, 99, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFF00E5FF.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP08_PRISM_OVERLOAD_BEACON", "منارة المنشور الفائق", "منارة ليزر مزدوجة", CombatArchetype.PLASMA, DeliveryPrimitive.DEPLOYABLE_TURRET, 2.35f, 1.45f, 480f, 820f, 20f, 1, 2, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFF00FFB3.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP09_GOD_ARC_CATACLYSM", "كارثة القوس الإعصاري", "10 قفزات صاعقة", CombatArchetype.STORM, DeliveryPrimitive.CHAIN_ARC, 0.90f, 2.05f, 600f, 0f, 310f, 10, 0, 9, StatusKind.MICRO_STUN, 0xFFF4FAFF.toInt(), 0xFF38BDF8.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP10_TESLA_FORTRESS_GRID", "شبكة حصن تسلا", "شبكة أبراج تسلا", CombatArchetype.STORM, DeliveryPrimitive.DEPLOYABLE_TURRET, 2.30f, 1.48f, 460f, 780f, 20f, 1, 1, 0, StatusKind.MICRO_STUN, 0xFFF4FAFF.toInt(), 0xFF22D3EE.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP11_EMP_JUDGMENT_STRIKE", "ضربة حكم EMP", "صاعقة عمودية معطلة", CombatArchetype.STORM, DeliveryPrimitive.SKY_STRIKE, 1.65f, 3.40f, 580f, 0f, 115f, 1, 99, 0, StatusKind.EMP_DISRUPT, 0xFFF4FAFF.toInt(), 0xFF38BDF8.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP12_BALL_TEMPEST_ORBIT", "مدار عاصفة الرعد", "كرات رعدية دوارة", CombatArchetype.STORM, DeliveryPrimitive.ORBIT_DISC, 0.22f, 1.45f, 145f, 4.4f, 22f, 4, 99, 0, StatusKind.MICRO_STUN, 0xFFF4FAFF.toInt(), 0xFF22D3EE.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP13_SLIPSTREAM_SINGULARITY", "تفرد الانزلاق الجاذب", "نطاق تفرد جاذب", CombatArchetype.VOID, DeliveryPrimitive.GROUND_ZONE, 1.90f, 1.48f, 410f, 0f, 145f, 1, 99, 0, StatusKind.VOID_PULL, 0xFFF4FAFF.toInt(), 0xFFC832FF.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP14_MARK_REAPER_SCYTHE", "منجل حاصد العلامات", "منجل مفجر للعلامات", CombatArchetype.VOID, DeliveryPrimitive.MELEE_SWEEP, 0.85f, 2.50f, 220f, 0f, 210f, 1, 99, 0, StatusKind.PHASE_MARK, 0xFFF4FAFF.toInt(), 0xFF8B5CF6.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP15_MIRROR_NULL_BEAM", "شعاع مرآة العدم", "شعاع تفكيك فائق", CombatArchetype.VOID, DeliveryPrimitive.PIERCING_BEAM, 1.25f, 3.10f, 680f, 0f, 20f, 1, 99, 0, StatusKind.ARMOR_MELT, 0xFFF4FAFF.toInt(), 0xFFC832FF.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP16_OBELISK_DOMINION", "هيمنة مسلة الفراغ", "مسلات فراغ مزدوجة", CombatArchetype.VOID, DeliveryPrimitive.DEPLOYABLE_TURRET, 2.40f, 1.50f, 460f, 740f, 20f, 1, 1, 0, StatusKind.VOID_PULL, 0xFFF4FAFF.toInt(), 0xFF8B5CF6.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP17_MINELAYER_SWARM", "سرب زارع الألغام", "صواريخ طيفية معلمة", CombatArchetype.PHANTOM, DeliveryPrimitive.HOMING_SWARM, 0.85f, 1.42f, 660f, 720f, 9f, 6, 0, 0, StatusKind.PHASE_MARK, 0xFFF4FAFF.toInt(), 0xFF00FF9C.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP18_GLACIAL_SHATTER_VOLLEY", "وابل التحطم الجليدي", "إبر صقيع خارقة", CombatArchetype.PHANTOM, DeliveryPrimitive.PROJECTILE_VOLLEY, 0.54f, 1.18f, 540f, 820f, 8f, 6, 2, 0, StatusKind.CRYOSTASIS, 0xFFF4FAFF.toInt(), 0xFF6EE7B7.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP19_MIRAGE_ASSASSIN_RING", "حلقة قاتل السراب", "6 نصال سراب دوارة", CombatArchetype.PHANTOM, DeliveryPrimitive.ORBIT_DISC, 0.20f, 1.40f, 140f, 5.2f, 19f, 6, 99, 0, StatusKind.PHASE_MARK, 0xFFF4FAFF.toInt(), 0xFF00FF9C.toInt(), "BRANCH_MORPH", isEvolutionOnly = true),
        WeaponDef("EVW_AP20_CHRONO_ZERO_FIELD", "حقل الصفر الزمني", "موجة سكون زمردية", CombatArchetype.PHANTOM, DeliveryPrimitive.NOVA_PULSE, 1.60f, 2.35f, 255f, 0f, 255f, 1, 99, 0, StatusKind.CRYOSTASIS, 0xFFF4FAFF.toInt(), 0xFF6EE7B7.toInt(), "BRANCH_MORPH", isEvolutionOnly = true)
    )

    private val evoLookup = HashMap<String, EvolutionDef>(64).apply {
        for (i in allEvolutions.indices) put(allEvolutions[i].id, allEvolutions[i])
    }

    private val weaponLookup = HashMap<String, WeaponDef>(64).apply {
        for (i in evolvedWeapons.indices) put(evolvedWeapons[i].id, evolvedWeapons[i])
    }

    private val weaponIndexLookup = HashMap<String, Int>(64).apply {
        for (i in evolvedWeapons.indices) put(evolvedWeapons[i].id, i)
    }

    fun byId(id: String): EvolutionDef? = evoLookup[id]

    fun evolvedWeaponById(id: String): WeaponDef? = weaponLookup[id]

    fun evolvedWeaponIndex(id: String): Int = weaponIndexLookup[id] ?: -1

    fun countByKind(kind: EvolutionKind): Int {
        var c = 0
        for (i in allEvolutions.indices) if (allEvolutions[i].kind == kind) c++
        return c
    }

    fun findPartnerSynergyLabel(
        candidateId: String,
        ownedWeaponIds: Set<String>,
        ownedSkillIds: Set<String>,
        completedEvolutionIds: Set<String> = emptySet()
    ): String {
        for (i in allEvolutions.indices) {
            val evo = allEvolutions[i]
            if (completedEvolutionIds.contains(evo.id)) continue
            val ownsA = ownedWeaponIds.contains(evo.partnerAId) || ownedSkillIds.contains(evo.partnerAId)
            val ownsB = ownedWeaponIds.contains(evo.partnerBId) || ownedSkillIds.contains(evo.partnerBId)
            if ((candidateId == evo.partnerAId && ownsB && !ownsA) ||
                (candidateId == evo.partnerBId && ownsA && !ownsB)
            ) {
                return "تآزر: ${evo.nameAr}"
            }
        }
        return ""
    }
}
