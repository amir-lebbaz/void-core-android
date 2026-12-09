package com.unexus.voidcore.game

/**
 * Phase 2 Complete 40-Weapon Catalog (8 per CombatArchetype family).
 * Zero enemy red (#FF2A4B) or fiery orange (#FF7A00); zero emojis.
 */
object WeaponCatalog {

    val allWeapons: List<WeaponDef> = listOf(
        // ==================== 1. KINETIC FAMILY (8) ====================
        WeaponDef(
            id = "K01_PULSE_CARBINE",
            nameAr = "بندقية النبض الحركي",
            shortDescAr = "إطلاق مزدوج سريع بدقة عالية",
            archetype = CombatArchetype.KINETIC,
            delivery = DeliveryPrimitive.PROJECTILE_VOLLEY,
            baseCooldown = 0.48f, damageRatio = 0.72f, range = 520f, speed = 820f, radius = 6f,
            projectileCount = 2, pierce = 1, bounces = 0, status = StatusKind.NONE,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFFD8ECFF.toInt(), iconKey = "WEAPON_KINETIC"
        ),
        WeaponDef(
            id = "K02_SHATTER_SCATTER",
            nameAr = "مشتت الشظايا",
            shortDescAr = "6 مقذوفات متناثرة تدفع الأعداء للخلف",
            archetype = CombatArchetype.KINETIC,
            delivery = DeliveryPrimitive.PROJECTILE_VOLLEY,
            baseCooldown = 1.05f, damageRatio = 0.65f, range = 360f, speed = 740f, radius = 7f,
            projectileCount = 6, pierce = 0, bounces = 1, status = StatusKind.NONE,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF66E8FF.toInt(), iconKey = "WEAPON_KINETIC"
        ),
        WeaponDef(
            id = "K03_GAUSS_RAILGUN",
            nameAr = "مدفع غاوس الخارق",
            shortDescAr = "شعاع فائق السرعة يخترق الصفوف",
            archetype = CombatArchetype.KINETIC,
            delivery = DeliveryPrimitive.PIERCING_BEAM,
            baseCooldown = 1.65f, damageRatio = 2.35f, range = 680f, speed = 0f, radius = 14f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFFD8ECFF.toInt(), iconKey = "WEAPON_KINETIC"
        ),
        WeaponDef(
            id = "K04_RICOCHET_DISC",
            nameAr = "قرص الارتداد الفولاذي",
            shortDescAr = "شاكرام دوار يرتد بين الأهداف",
            archetype = CombatArchetype.KINETIC,
            delivery = DeliveryPrimitive.ORBIT_DISC,
            baseCooldown = 0.30f, damageRatio = 0.95f, range = 130f, speed = 4.2f, radius = 18f,
            projectileCount = 2, pierce = 99, bounces = 4, status = StatusKind.NONE,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF66E8FF.toInt(), iconKey = "WEAPON_AEGIS"
        ),
        WeaponDef(
            id = "K05_VULCAN_GATLING",
            nameAr = "رشاش فولكان الدوار",
            shortDescAr = "وابل ناري متسارع من 4 طلقات",
            archetype = CombatArchetype.KINETIC,
            delivery = DeliveryPrimitive.PROJECTILE_VOLLEY,
            baseCooldown = 0.36f, damageRatio = 0.52f, range = 500f, speed = 860f, radius = 5f,
            projectileCount = 4, pierce = 0, bounces = 0, status = StatusKind.NONE,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF93C5FD.toInt(), iconKey = "WEAPON_KINETIC"
        ),
        WeaponDef(
            id = "K06_SEISMIC_HAMMER",
            nameAr = "المطرقة الزلزالية",
            shortDescAr = "قوس صدمة ثقيل يسحق الحشود القريبة",
            archetype = CombatArchetype.KINETIC,
            delivery = DeliveryPrimitive.MELEE_SWEEP,
            baseCooldown = 1.35f, damageRatio = 1.95f, range = 185f, speed = 0f, radius = 170f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.MICRO_STUN,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFFD8ECFF.toInt(), iconKey = "WEAPON_KINETIC"
        ),
        WeaponDef(
            id = "K07_SENTRY_AUTOTURRET",
            nameAr = "برج الحراسة الآلي",
            shortDescAr = "منصة رشاش مستقلة تغطي المحيط",
            archetype = CombatArchetype.KINETIC,
            delivery = DeliveryPrimitive.DEPLOYABLE_TURRET,
            baseCooldown = 3.20f, damageRatio = 0.78f, range = 440f, speed = 720f, radius = 16f,
            projectileCount = 1, pierce = 0, bounces = 0, status = StatusKind.NONE,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF66E8FF.toInt(), iconKey = "TURRET"
        ),
        WeaponDef(
            id = "K08_ORBITAL_KINETIC_ROD",
            nameAr = "عمود التنغستن المداري",
            shortDescAr = "سقوط حركي مدمر من المدار على الأعداء",
            archetype = CombatArchetype.KINETIC,
            delivery = DeliveryPrimitive.SKY_STRIKE,
            baseCooldown = 2.50f, damageRatio = 2.80f, range = 540f, speed = 0f, radius = 95f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.MICRO_STUN,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFFD8ECFF.toInt(), iconKey = "SKILL_ORBITAL"
        ),

        // ==================== 2. PLASMA FAMILY (8) ====================
        WeaponDef(
            id = "P01_PLASMA_TORRENT",
            nameAr = "سيل البلازما المضغوط",
            shortDescAr = "طلقات بلازما تذيب دروع الأعداء",
            archetype = CombatArchetype.PLASMA,
            delivery = DeliveryPrimitive.PROJECTILE_VOLLEY,
            baseCooldown = 0.62f, damageRatio = 0.90f, range = 480f, speed = 740f, radius = 8f,
            projectileCount = 3, pierce = 1, bounces = 0, status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00E5FF.toInt(), iconKey = "WEAPON_PLASMA"
        ),
        WeaponDef(
            id = "P02_SOLAR_LANCE",
            nameAr = "رمح الطاقة الحراري",
            shortDescAr = "شعاع سماوي ذهبي يخترق كل هدف",
            archetype = CombatArchetype.PLASMA,
            delivery = DeliveryPrimitive.PIERCING_BEAM,
            baseCooldown = 1.45f, damageRatio = 2.15f, range = 620f, speed = 0f, radius = 16f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00FFB3.toInt(), iconKey = "WEAPON_PLASMA"
        ),
        WeaponDef(
            id = "P03_MAGMA_POOL_MORTAR",
            nameAr = "هاون برك البلازما",
            shortDescAr = "قذائف تترك برك بلازما حارقة مستمرة",
            archetype = CombatArchetype.PLASMA,
            delivery = DeliveryPrimitive.GROUND_ZONE,
            baseCooldown = 2.20f, damageRatio = 0.85f, range = 400f, speed = 0f, radius = 110f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00E5FF.toInt(), iconKey = "WEAPON_PLASMA"
        ),
        WeaponDef(
            id = "P04_NOVA_CANNON",
            nameAr = "مدفع النوفا الدائري",
            shortDescAr = "موجة انفجار بلازما متوسعة حول النواة",
            archetype = CombatArchetype.PLASMA,
            delivery = DeliveryPrimitive.NOVA_PULSE,
            baseCooldown = 1.90f, damageRatio = 1.75f, range = 210f, speed = 0f, radius = 210f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00FFB3.toInt(), iconKey = "WEAPON_PLASMA"
        ),
        WeaponDef(
            id = "P05_THERMAL_WHIP",
            nameAr = "سوط البلازما الفائق",
            shortDescAr = "جلدة حرارية كاسحة تقطع الدروع",
            archetype = CombatArchetype.PLASMA,
            delivery = DeliveryPrimitive.MELEE_SWEEP,
            baseCooldown = 1.05f, damageRatio = 1.55f, range = 190f, speed = 0f, radius = 175f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00E5FF.toInt(), iconKey = "WEAPON_PLASMA"
        ),
        WeaponDef(
            id = "P06_PRISM_BEAM_NODE",
            nameAr = "عقدة المنشور الدوار",
            shortDescAr = "برج منشوري يطلق أشعة بلازما سريعة",
            archetype = CombatArchetype.PLASMA,
            delivery = DeliveryPrimitive.DEPLOYABLE_TURRET,
            baseCooldown = 3.00f, damageRatio = 0.85f, range = 430f, speed = 780f, radius = 16f,
            projectileCount = 1, pierce = 1, bounces = 0, status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00FFB3.toInt(), iconKey = "TURRET"
        ),
        WeaponDef(
            id = "P07_ION_CLUSTER",
            nameAr = "عنقود الأيونات الموجه",
            shortDescAr = "صواريخ أيونية تتعقب وتذيب الدروع",
            archetype = CombatArchetype.PLASMA,
            delivery = DeliveryPrimitive.HOMING_SWARM,
            baseCooldown = 1.20f, damageRatio = 0.92f, range = 600f, speed = 640f, radius = 8f,
            projectileCount = 4, pierce = 0, bounces = 0, status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00E5FF.toInt(), iconKey = "WEAPON_SWARM"
        ),
        WeaponDef(
            id = "P08_STARFALL_BEAM",
            nameAr = "عمود سقوط النجوم",
            shortDescAr = "ضربة بلازما عمودية تسحق الأهداف الثقيلة",
            archetype = CombatArchetype.PLASMA,
            delivery = DeliveryPrimitive.SKY_STRIKE,
            baseCooldown = 2.35f, damageRatio = 2.65f, range = 520f, speed = 0f, radius = 92f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00FFB3.toInt(), iconKey = "SKILL_ORBITAL"
        ),

        // ==================== 3. STORM FAMILY (8) ====================
        WeaponDef(
            id = "S01_ARC_STORM",
            nameAr = "عاصفة القوس الكهربائي",
            shortDescAr = "برق متسلسل يقفز بين 4 إلى 7 أهداف",
            archetype = CombatArchetype.STORM,
            delivery = DeliveryPrimitive.CHAIN_ARC,
            baseCooldown = 1.15f, damageRatio = 1.30f, range = 540f, speed = 0f, radius = 265f,
            projectileCount = 5, pierce = 0, bounces = 5, status = StatusKind.MICRO_STUN,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF38BDF8.toInt(), iconKey = "WEAPON_ARC"
        ),
        WeaponDef(
            id = "S02_VOLT_WHIP",
            nameAr = "سوط الفولت المزدوج",
            shortDescAr = "ضربات قوسية سريعة تشل الحركة لحظياً",
            archetype = CombatArchetype.STORM,
            delivery = DeliveryPrimitive.MELEE_SWEEP,
            baseCooldown = 0.92f, damageRatio = 1.40f, range = 180f, speed = 0f, radius = 165f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.MICRO_STUN,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF22D3EE.toInt(), iconKey = "WEAPON_ARC"
        ),
        WeaponDef(
            id = "S03_TESLA_PYLON",
            nameAr = "برج تسلا الصاعق",
            shortDescAr = "ملف تسلا مستقل يصعق الأعداء القريبين",
            archetype = CombatArchetype.STORM,
            delivery = DeliveryPrimitive.DEPLOYABLE_TURRET,
            baseCooldown = 3.10f, damageRatio = 0.88f, range = 420f, speed = 760f, radius = 16f,
            projectileCount = 1, pierce = 0, bounces = 0, status = StatusKind.MICRO_STUN,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF38BDF8.toInt(), iconKey = "TURRET"
        ),
        WeaponDef(
            id = "S04_BALL_LIGHTNING",
            nameAr = "كرة البرق المدارية",
            shortDescAr = "كرات كهربائية تدور وتصعق كل من يقترب",
            archetype = CombatArchetype.STORM,
            delivery = DeliveryPrimitive.ORBIT_DISC,
            baseCooldown = 0.28f, damageRatio = 0.92f, range = 135f, speed = 3.6f, radius = 20f,
            projectileCount = 3, pierce = 99, bounces = 0, status = StatusKind.MICRO_STUN,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF22D3EE.toInt(), iconKey = "WEAPON_ARC"
        ),
        WeaponDef(
            id = "S05_THUNDER_STRIKE",
            nameAr = "صاعقة الرعد السماوية",
            shortDescAr = "صواعق عمودية تضرب أخطر الأهداف",
            archetype = CombatArchetype.STORM,
            delivery = DeliveryPrimitive.SKY_STRIKE,
            baseCooldown = 2.10f, damageRatio = 2.50f, range = 540f, speed = 0f, radius = 85f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.EMP_DISRUPT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF38BDF8.toInt(), iconKey = "SKILL_ORBITAL"
        ),
        WeaponDef(
            id = "S06_STATIC_FIELD",
            nameAr = "حقل الشحن الساكن",
            shortDescAr = "منطقة مؤينة تبطئ وتصعق الأعداء",
            archetype = CombatArchetype.STORM,
            delivery = DeliveryPrimitive.GROUND_ZONE,
            baseCooldown = 2.45f, damageRatio = 0.78f, range = 360f, speed = 0f, radius = 120f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.MICRO_STUN,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF22D3EE.toInt(), iconKey = "WEAPON_ARC"
        ),
        WeaponDef(
            id = "S07_EMP_SHOCKWAVE",
            nameAr = "موجة النبض الكهرومغناطيسي",
            shortDescAr = "نبضة تعطل هجمات القناصين والزعماء",
            archetype = CombatArchetype.STORM,
            delivery = DeliveryPrimitive.NOVA_PULSE,
            baseCooldown = 2.00f, damageRatio = 1.60f, range = 225f, speed = 0f, radius = 225f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.EMP_DISRUPT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF38BDF8.toInt(), iconKey = "WEAPON_ARC"
        ),
        WeaponDef(
            id = "S08_STORM_SEEKERS",
            nameAr = "سهام العاصفة المتعقبة",
            shortDescAr = "صواريخ كهربائية خفيفة تشل الأهداف",
            archetype = CombatArchetype.STORM,
            delivery = DeliveryPrimitive.HOMING_SWARM,
            baseCooldown = 1.05f, damageRatio = 0.85f, range = 620f, speed = 680f, radius = 7f,
            projectileCount = 4, pierce = 0, bounces = 0, status = StatusKind.MICRO_STUN,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF22D3EE.toInt(), iconKey = "WEAPON_SWARM"
        ),

        // ==================== 4. VOID FAMILY (8) ====================
        WeaponDef(
            id = "V01_VOID_RIFT_ORB",
            nameAr = "نواة صدع الفراغ",
            shortDescAr = "انفجار فراغي يجذب الحشود غير الزعماء",
            archetype = CombatArchetype.VOID,
            delivery = DeliveryPrimitive.NOVA_PULSE,
            baseCooldown = 2.05f, damageRatio = 1.70f, range = 220f, speed = 0f, radius = 220f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.VOID_PULL,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFFC832FF.toInt(), iconKey = "WEAPON_PLASMA"
        ),
        WeaponDef(
            id = "V02_ABYSSAL_SCYTHE",
            nameAr = "منجل الهاوية البنفسجي",
            shortDescAr = "قوس قاطع واسع يعلم الأهداف بالعلامة",
            archetype = CombatArchetype.VOID,
            delivery = DeliveryPrimitive.MELEE_SWEEP,
            baseCooldown = 1.12f, damageRatio = 1.75f, range = 195f, speed = 0f, radius = 180f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.PHASE_MARK,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF8B5CF6.toInt(), iconKey = "WEAPON_PLASMA"
        ),
        WeaponDef(
            id = "V03_SINGULARITY_WELL",
            nameAr = "بئر التفرد الجاذب",
            shortDescAr = "ثقب أسود مصغر يسحق الحشود في المركز",
            archetype = CombatArchetype.VOID,
            delivery = DeliveryPrimitive.GROUND_ZONE,
            baseCooldown = 2.65f, damageRatio = 0.90f, range = 380f, speed = 0f, radius = 125f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.VOID_PULL,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFFC832FF.toInt(), iconKey = "WEAPON_PLASMA"
        ),
        WeaponDef(
            id = "V04_NULL_BEAM",
            nameAr = "شعاع العدم المركز",
            shortDescAr = "شعاع بنفسجي يمحو الدروع بعمق",
            archetype = CombatArchetype.VOID,
            delivery = DeliveryPrimitive.PIERCING_BEAM,
            baseCooldown = 1.55f, damageRatio = 2.25f, range = 640f, speed = 0f, radius = 15f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF8B5CF6.toInt(), iconKey = "WEAPON_PLASMA"
        ),
        WeaponDef(
            id = "V05_VOID_SEEKERS",
            nameAr = "باحثات المادة المظلمة",
            shortDescAr = "صواريخ فراغية عالية الالتفاف",
            archetype = CombatArchetype.VOID,
            delivery = DeliveryPrimitive.HOMING_SWARM,
            baseCooldown = 1.15f, damageRatio = 0.96f, range = 640f, speed = 630f, radius = 8f,
            projectileCount = 4, pierce = 0, bounces = 0, status = StatusKind.PHASE_MARK,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFFC832FF.toInt(), iconKey = "WEAPON_SWARM"
        ),
        WeaponDef(
            id = "V06_GRAVITY_SATELLITES",
            nameAr = "أقمار الجاذبية الثلاثية",
            shortDescAr = "3 أقمار بلورية تدور وتجذب الأعداء",
            archetype = CombatArchetype.VOID,
            delivery = DeliveryPrimitive.ORBIT_DISC,
            baseCooldown = 0.28f, damageRatio = 0.94f, range = 130f, speed = 3.0f, radius = 19f,
            projectileCount = 3, pierce = 99, bounces = 0, status = StatusKind.VOID_PULL,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF8B5CF6.toInt(), iconKey = "WEAPON_AEGIS"
        ),
        WeaponDef(
            id = "V07_OBELISK_MONOLITH",
            nameAr = "مسلة الفراغ الأحادية",
            shortDescAr = "نقطة ارتكاز تطلق نبضات مظلمة",
            archetype = CombatArchetype.VOID,
            delivery = DeliveryPrimitive.DEPLOYABLE_TURRET,
            baseCooldown = 3.30f, damageRatio = 0.90f, range = 430f, speed = 690f, radius = 18f,
            projectileCount = 1, pierce = 1, bounces = 0, status = StatusKind.PHASE_MARK,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFFC832FF.toInt(), iconKey = "TURRET"
        ),
        WeaponDef(
            id = "V08_ECLIPSE_COLLAPSE",
            nameAr = "انهيار الكسوف المكاني",
            shortDescAr = "ضربة فراغية ساحقة من الأعلى",
            archetype = CombatArchetype.VOID,
            delivery = DeliveryPrimitive.SKY_STRIKE,
            baseCooldown = 2.40f, damageRatio = 2.70f, range = 520f, speed = 0f, radius = 95f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.VOID_PULL,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF8B5CF6.toInt(), iconKey = "SKILL_ORBITAL"
        ),

        // ==================== 5. PHANTOM FAMILY (8) ====================
        WeaponDef(
            id = "F01_SWARM_MISSILES",
            nameAr = "سرب الصواريخ الزمردية",
            shortDescAr = "وابل صواريخ ذكية تلاحق الأعداء",
            archetype = CombatArchetype.PHANTOM,
            delivery = DeliveryPrimitive.HOMING_SWARM,
            baseCooldown = 1.00f, damageRatio = 0.88f, range = 620f, speed = 690f, radius = 7f,
            projectileCount = 4, pierce = 0, bounces = 0, status = StatusKind.PHASE_MARK,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00FF9C.toInt(), iconKey = "WEAPON_SWARM"
        ),
        WeaponDef(
            id = "F02_PHANTOM_DAGGERS",
            nameAr = "خناجر الطيف الخارقة",
            shortDescAr = "مروحة نصال زمردية عالية الاختراق",
            archetype = CombatArchetype.PHANTOM,
            delivery = DeliveryPrimitive.PROJECTILE_VOLLEY,
            baseCooldown = 0.56f, damageRatio = 0.78f, range = 510f, speed = 840f, radius = 6f,
            projectileCount = 3, pierce = 3, bounces = 0, status = StatusKind.PHASE_MARK,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF6EE7B7.toInt(), iconKey = "WEAPON_SWARM"
        ),
        WeaponDef(
            id = "F03_MIRAGE_BLADES",
            nameAr = "نصال السراب المدارية",
            shortDescAr = "نصلان طيفيان سريعان يدوران حولك",
            archetype = CombatArchetype.PHANTOM,
            delivery = DeliveryPrimitive.ORBIT_DISC,
            baseCooldown = 0.24f, damageRatio = 0.90f, range = 122f, speed = 4.6f, radius = 17f,
            projectileCount = 2, pierce = 99, bounces = 0, status = StatusKind.PHASE_MARK,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00FF9C.toInt(), iconKey = "WEAPON_SWARM"
        ),
        WeaponDef(
            id = "F04_CRYO_SHARD_VOLLEY",
            nameAr = "إبر الصقيع السريعة",
            shortDescAr = "رشقة إبر باردة تجمد حركة الزحف",
            archetype = CombatArchetype.PHANTOM,
            delivery = DeliveryPrimitive.PROJECTILE_VOLLEY,
            baseCooldown = 0.72f, damageRatio = 0.80f, range = 490f, speed = 770f, radius = 7f,
            projectileCount = 4, pierce = 1, bounces = 0, status = StatusKind.CRYOSTASIS,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF6EE7B7.toInt(), iconKey = "WEAPON_SWARM"
        ),
        WeaponDef(
            id = "F05_NANITE_CLOUD",
            nameAr = "سحابة النانيت الزمردية",
            shortDescAr = "نطاق نانيت مستمر يفتت الأعداء",
            archetype = CombatArchetype.PHANTOM,
            delivery = DeliveryPrimitive.GROUND_ZONE,
            baseCooldown = 2.35f, damageRatio = 0.82f, range = 360f, speed = 0f, radius = 115f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.ARMOR_MELT,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00FF9C.toInt(), iconKey = "WEAPON_SWARM"
        ),
        WeaponDef(
            id = "F06_SPECTRAL_LASH",
            nameAr = "جلدة الشبح السريعة",
            shortDescAr = "قوس طيفي خاطف يعلم الأهداف",
            archetype = CombatArchetype.PHANTOM,
            delivery = DeliveryPrimitive.MELEE_SWEEP,
            baseCooldown = 0.85f, damageRatio = 1.45f, range = 175f, speed = 0f, radius = 160f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.PHASE_MARK,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF6EE7B7.toInt(), iconKey = "WEAPON_SWARM"
        ),
        WeaponDef(
            id = "F07_HOLO_DECOY_DRONE",
            nameAr = "درون الطعم الهولوغرافي",
            shortDescAr = "درون طيفي يطلق نيران دعم مستقلة",
            archetype = CombatArchetype.PHANTOM,
            delivery = DeliveryPrimitive.DEPLOYABLE_TURRET,
            baseCooldown = 3.05f, damageRatio = 0.82f, range = 430f, speed = 740f, radius = 16f,
            projectileCount = 1, pierce = 1, bounces = 0, status = StatusKind.PHASE_MARK,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF00FF9C.toInt(), iconKey = "SUPPORT_PHANTOM"
        ),
        WeaponDef(
            id = "F08_CHRONO_PULSE",
            nameAr = "نبضة التمدد الزمني",
            shortDescAr = "موجة زمردية تبطئ الأعداء وتوسع السيطرة",
            archetype = CombatArchetype.PHANTOM,
            delivery = DeliveryPrimitive.NOVA_PULSE,
            baseCooldown = 2.15f, damageRatio = 1.55f, range = 220f, speed = 0f, radius = 220f,
            projectileCount = 1, pierce = 99, bounces = 0, status = StatusKind.CRYOSTASIS,
            colorCore = 0xFFF4FAFF.toInt(), colorEdge = 0xFF6EE7B7.toInt(), iconKey = "WEAPON_SWARM"
        )
    )

    private val idLookup = HashMap<String, WeaponDef>(64).apply {
        for (i in allWeapons.indices) {
            val w = allWeapons[i]
            put(w.id, w)
        }
    }

    fun byId(id: String): WeaponDef? = idLookup[id]

    fun countByArchetype(archetype: CombatArchetype): Int {
        var c = 0
        for (i in allWeapons.indices) {
            if (allWeapons[i].archetype == archetype) c++
        }
        return c
    }

    fun iconForWeapon(def: WeaponDef): VectorIconKind = when (def.delivery) {
        DeliveryPrimitive.CHAIN_ARC -> VectorIconKind.WEAPON_ARC
        DeliveryPrimitive.HOMING_SWARM -> VectorIconKind.WEAPON_SWARM
        DeliveryPrimitive.DEPLOYABLE_TURRET -> VectorIconKind.TURRET
        else -> when (def.archetype) {
            CombatArchetype.KINETIC -> VectorIconKind.WEAPON_KINETIC
            CombatArchetype.PLASMA -> VectorIconKind.WEAPON_PLASMA
            CombatArchetype.STORM -> VectorIconKind.WEAPON_ARC
            CombatArchetype.VOID -> VectorIconKind.WEAPON_VOID
            CombatArchetype.PHANTOM -> VectorIconKind.WEAPON_SWARM
        }
    }
}
