package com.unexus.voidcore.game

data class BastionSpawnGroup(
    val type: EnemyType,
    val count: Int,
    val intervalSec: Float,
    val startDelaySec: Float,
    val lanes: IntArray,
    val bossArchetype: BossArchetype? = null
)

data class BastionWaveDef(
    val waveNumber: Int,
    val titleAr: String,
    val intelAr: String,
    val rewardShards: Int,
    val isBossWave: Boolean,
    val groups: List<BastionSpawnGroup>
)

/**
 * 20 strictly deterministic, handcrafted non-random Siege Waves for VOID BASTION.
 */
object BastionWaves {

    private val ALL_LANES = intArrayOf(0, 1, 2, 3)
    private val FLANK_LANES = intArrayOf(0, 3)
    private val MID_LANE = intArrayOf(1, 2)
    private val TOP_TWO = intArrayOf(0, 1)
    private val BOT_TWO = intArrayOf(2, 3)

    val waves: List<BastionWaveDef> = listOf(
        // Wave 1 (First Contact): 10x Swarmer staggered in tight pack, followed by 1x Brute trailing behind
        BastionWaveDef(
            1, "الموجة 1: الاتصال الأول",
            "10× مهاجم سريع متقارب + 1× مدرّع غاشم في المؤخرة",
            45, false,
            listOf(
                BastionSpawnGroup(EnemyType.SWARMER, 10, 0.55f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.BRUTE, 1, 1.0f, 6.2f, MID_LANE)
            )
        ),
        // Wave 2 (Shield Wall): 3x Shield Lancer frontline screening 6x Spitter marching directly behind
        BastionWaveDef(
            2, "الموجة 2: جدار الدروع",
            "3× حامل درع في المقدمة يحمي 6× باصق حمضي خلفه",
            55, false,
            listOf(
                BastionSpawnGroup(EnemyType.SHIELD_LANCER, 3, 0.45f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.SPITTER, 6, 0.70f, 1.8f, ALL_LANES)
            )
        ),
        // Wave 3 (Breach Rush): 4x Volatile Runner demolition squad + 8x Swarmer flankers
        BastionWaveDef(
            3, "الموجة 3: اندفاع الاختراق",
            "4× عدّاء متفجر لهدم الحاجز + 8× مهاجم سريع من الأطراف",
            65, false,
            listOf(
                BastionSpawnGroup(EnemyType.VOLATILE_RUNNER, 4, 0.85f, 0.3f, MID_LANE),
                BastionSpawnGroup(EnemyType.SWARMER, 8, 0.50f, 1.0f, FLANK_LANES)
            )
        ),
        // Wave 4 (Killbox Squad): 2x Field Medic healing 3x Brute + 4x Laser Sniper at long range
        BastionWaveDef(
            4, "الموجة 4: فرقة الإسناد",
            "2× مسعف ميداني يشفي 3× مدرّع + 4× قناص ليزر بعيد المدى",
            75, false,
            listOf(
                BastionSpawnGroup(EnemyType.BRUTE, 3, 1.1f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.FIELD_MEDIC, 2, 1.4f, 1.2f, TOP_TWO),
                BastionSpawnGroup(EnemyType.LASER_SNIPER, 4, 1.2f, 2.5f, ALL_LANES)
            )
        ),
        // Wave 5 (Boss Siege I): The Juggernaut + 6x Swarmer + 2x Spitter
        BastionWaveDef(
            5, "الموجة 5: حصار المدمر الجبار",
            "زعيم عملاق: المدمر الجبار + حراسة 6× مهاجم و2× باصق",
            140, true,
            listOf(
                BastionSpawnGroup(EnemyType.SWARMER, 6, 0.6f, 0.2f, FLANK_LANES),
                BastionSpawnGroup(EnemyType.MEGA_BOSS, 1, 1.0f, 2.0f, MID_LANE, BossArchetype.JUGGERNAUT),
                BastionSpawnGroup(EnemyType.SPITTER, 2, 1.2f, 4.0f, FLANK_LANES)
            )
        ),
        // Wave 6 (Mine & Drone)
        BastionWaveDef(
            6, "الموجة 6: حقول الألغام والدرون",
            "3× زارع ألغام + 7× درون الضربة السريع",
            85, false,
            listOf(
                BastionSpawnGroup(EnemyType.MINE_LAYER, 3, 1.2f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.STRIKER_DRONE, 7, 0.65f, 1.5f, ALL_LANES)
            )
        ),
        // Wave 7 (Mitosis Flood)
        BastionWaveDef(
            7, "الموجة 7: طوفان الانقسام",
            "6× خلية منقسمة + 2× مسعف ميداني (استعمل تسلا!)",
            95, false,
            listOf(
                BastionSpawnGroup(EnemyType.MITOSIS_SPLITTER, 6, 0.90f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.FIELD_MEDIC, 2, 1.5f, 2.2f, FLANK_LANES)
            )
        ),
        // Wave 8 (Arc & Missile)
        BastionWaveDef(
            8, "الموجة 8: صعق وصواريخ",
            "3× برج الصعق + 3× آلي الصواريخ + 6× مهاجم",
            105, false,
            listOf(
                BastionSpawnGroup(EnemyType.SWARMER, 6, 0.50f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.ARC_PYLON, 3, 1.3f, 1.5f, ALL_LANES),
                BastionSpawnGroup(EnemyType.MICRO_MISSILE_MECH, 3, 1.5f, 3.0f, ALL_LANES)
            )
        ),
        // Wave 9 (Phalanx & Snipers)
        BastionWaveDef(
            9, "الموجة 9: الكتيبة المدرعة",
            "4× حامل درع + 5× قناص ليزر + 3× عدّاء متفجر",
            115, false,
            listOf(
                BastionSpawnGroup(EnemyType.SHIELD_LANCER, 4, 0.65f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.LASER_SNIPER, 5, 0.95f, 1.6f, ALL_LANES),
                BastionSpawnGroup(EnemyType.VOLATILE_RUNNER, 3, 1.1f, 3.5f, BOT_TWO)
            )
        ),
        // Wave 10 (Boss Siege II): The Overlord
        BastionWaveDef(
            10, "الموجة 10: حصار السيد الأعلى",
            "زعيم عملاق: السيد الأعلى + 4× درون الضربة + 2× مسعف",
            220, true,
            listOf(
                BastionSpawnGroup(EnemyType.STRIKER_DRONE, 4, 0.70f, 0.2f, FLANK_LANES),
                BastionSpawnGroup(EnemyType.MEGA_BOSS, 1, 1.0f, 2.0f, MID_LANE, BossArchetype.OVERLORD),
                BastionSpawnGroup(EnemyType.FIELD_MEDIC, 2, 1.6f, 4.5f, FLANK_LANES)
            )
        ),
        // Wave 11 (Phase Stalkers)
        BastionWaveDef(
            11, "الموجة 11: مطاردو الوميض",
            "6× مطارد الوميض + 5× الشبح المتخفي",
            125, false,
            listOf(
                BastionSpawnGroup(EnemyType.BLINK_STALKER, 6, 0.80f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.CLOAK_PHANTOM, 5, 0.95f, 1.8f, FLANK_LANES)
            )
        ),
        // Wave 12 (Gravity & Rings)
        BastionWaveDef(
            12, "الموجة 12: مرساة الجاذبية",
            "3× مرساة الجاذبية + 5× قاصف الحلقات + 4× خلية منقسمة",
            135, false,
            listOf(
                BastionSpawnGroup(EnemyType.GRAVITY_ANCHOR, 3, 1.3f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.RING_CASTER, 5, 0.95f, 1.6f, ALL_LANES),
                BastionSpawnGroup(EnemyType.MITOSIS_SPLITTER, 4, 1.1f, 3.8f, MID_LANE)
            )
        ),
        // Wave 13 (Mech & Medic Wall)
        BastionWaveDef(
            13, "الموجة 13: حصن الآليين",
            "4× آلي الصواريخ + 3× مسعف ميداني + 4× حامل درع",
            145, false,
            listOf(
                BastionSpawnGroup(EnemyType.SHIELD_LANCER, 4, 0.75f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.FIELD_MEDIC, 3, 1.2f, 1.4f, ALL_LANES),
                BastionSpawnGroup(EnemyType.MICRO_MISSILE_MECH, 4, 1.3f, 2.8f, ALL_LANES)
            )
        ),
        // Wave 14 (Phantom Demolition)
        BastionWaveDef(
            14, "الموجة 14: غارة الأشباح المتفجرة",
            "6× عدّاء متفجر + 6× الشبح المتخفي + 4× مطارد الوميض",
            155, false,
            listOf(
                BastionSpawnGroup(EnemyType.VOLATILE_RUNNER, 6, 0.70f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.CLOAK_PHANTOM, 6, 0.75f, 1.5f, FLANK_LANES),
                BastionSpawnGroup(EnemyType.BLINK_STALKER, 4, 0.90f, 3.2f, MID_LANE)
            )
        ),
        // Wave 15 (Boss Siege III): Solar Titan
        BastionWaveDef(
            15, "الموجة 15: حصار عملاق الشمس",
            "زعيم عملاق: عملاق الشمس + 3× مرساة الجاذبية + 4× قاصف الحلقات",
            320, true,
            listOf(
                BastionSpawnGroup(EnemyType.GRAVITY_ANCHOR, 3, 1.1f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.MEGA_BOSS, 1, 1.0f, 2.2f, MID_LANE, BossArchetype.SOLAR_TITAN),
                BastionSpawnGroup(EnemyType.RING_CASTER, 4, 1.1f, 4.5f, FLANK_LANES)
            )
        ),
        // Wave 16 (Abyssal Vanguard)
        BastionWaveDef(
            16, "الموجة 16: طليعة الهاوية",
            "5× طليعة الهاوية + 4× قناص الفراغ المزدوج",
            170, false,
            listOf(
                BastionSpawnGroup(EnemyType.ABYSSAL_VANGUARD, 5, 1.0f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.VOID_RAILGUNNER, 4, 1.25f, 2.0f, ALL_LANES)
            )
        ),
        // Wave 17 (Rift Summoners)
        BastionWaveDef(
            17, "الموجة 17: مستدعو الصدع",
            "4× مستدعي الصدع + 6× مطارد الوميض + 3× مسعف ميداني",
            185, false,
            listOf(
                BastionSpawnGroup(EnemyType.RIFT_SUMMONER, 4, 1.2f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.BLINK_STALKER, 6, 0.80f, 1.6f, ALL_LANES),
                BastionSpawnGroup(EnemyType.FIELD_MEDIC, 3, 1.3f, 3.2f, TOP_TWO)
            )
        ),
        // Wave 18 (Oblivion Reavers)
        BastionWaveDef(
            18, "الموجة 18: حاصدو العدم",
            "6× حاصد العدم + 4× طليعة الهاوية + 5× عدّاء متفجر",
            200, false,
            listOf(
                BastionSpawnGroup(EnemyType.ABYSSAL_VANGUARD, 4, 0.90f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.OBLIVION_REAVER, 6, 0.80f, 1.5f, ALL_LANES),
                BastionSpawnGroup(EnemyType.VOLATILE_RUNNER, 5, 0.85f, 3.5f, FLANK_LANES)
            )
        ),
        // Wave 19 (Abyssal Gauntlet)
        BastionWaveDef(
            19, "الموجة 19: الاختبار الأخير للهاوية",
            "5× قناص الفراغ + 4× مستدعي الصدع + 6× حاصد العدم",
            230, false,
            listOf(
                BastionSpawnGroup(EnemyType.VOID_RAILGUNNER, 5, 1.0f, 0.2f, ALL_LANES),
                BastionSpawnGroup(EnemyType.RIFT_SUMMONER, 4, 1.15f, 1.8f, ALL_LANES),
                BastionSpawnGroup(EnemyType.OBLIVION_REAVER, 6, 0.75f, 3.2f, ALL_LANES)
            )
        ),
        // Wave 20 (Final Apex Siege): Abyssal God
        BastionWaveDef(
            20, "الموجة 20: الحصار الأعظم — إله الهاوية",
            "الزعيم الأخير: إله الهاوية + طليعة الهاوية وحاصدو العدم",
            600, true,
            listOf(
                BastionSpawnGroup(EnemyType.ABYSSAL_VANGUARD, 4, 0.95f, 0.2f, FLANK_LANES),
                BastionSpawnGroup(EnemyType.MEGA_BOSS, 1, 1.0f, 2.2f, MID_LANE, BossArchetype.ABYSSAL_GOD),
                BastionSpawnGroup(EnemyType.VOID_RAILGUNNER, 3, 1.4f, 4.5f, FLANK_LANES),
                BastionSpawnGroup(EnemyType.OBLIVION_REAVER, 4, 1.2f, 7.0f, ALL_LANES)
            )
        )
    )

    fun forWave(waveNumber: Int): BastionWaveDef {
        val idx = (waveNumber - 1).coerceIn(0, waves.size - 1)
        return waves[idx]
    }
}
