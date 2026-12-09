package com.unexus.voidcore.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

enum class Rarity(val titleAr: String, val color: Int) {
    COMMON("عادي", 0xFF06B6D4.toInt()),
    RARE("نادر", 0xFFA855F7.toInt()),
    LEGENDARY("أسطوري", 0xFFF59E0B.toInt())
}

enum class GameChapter(
    val chapterNum: Int,
    val id: String,
    val nameAr: String,
    val gridColor: Int,
    val bossTriggers: IntArray,
    val firstClearShards: Int
) {
    SECTOR_BREACH(1, "ch1", "الفصل 1: اختراق القطاع", 0xFF06B6D4.toInt(), intArrayOf(80, 190, 340), 350),
    KILLZONE_GRID(2, "ch2", "الفصل 2: شبكة القتل", 0xFF10B981.toInt(), intArrayOf(90, 220, 390), 500),
    REPLICATION_FOUNDRY(3, "ch3", "الفصل 3: مصنع الاستنساخ", 0xFFA855F7.toInt(), intArrayOf(100, 250, 440), 700),
    PHANTOM_RIFT(4, "ch4", "الفصل 4: صدع الأطياف", 0xFF818CF8.toInt(), intArrayOf(110, 270, 480), 950),
    THRONE_OF_ABYSS(5, "ch5", "الفصل 5: عرش الهاوية", 0xFFEF4444.toInt(), intArrayOf(120, 300, 520), 1400),
    ENDLESS(6, "endless", "الوضع اللانهائي", 0xFFF59E0B.toInt(), intArrayOf(100, 260, 480), 0)
}

enum class DifficultyTier(
    val id: String,
    val nameAr: String,
    val enemyHpMult: Float,
    val enemyDmgMult: Float,
    val enemySpeedMult: Float,
    val attackCadenceMult: Float,
    val spawnRateMult: Float,
    val enemyCap: Int,
    val mutationChance: Float,
    val rewardMult: Float,
    val eliteChanceBonus: Float,
    val color: Int
) {
    STANDARD("standard", "قياسي (1.0x)", 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 45, 0.14f, 1.0f, 0f, 0xFF06B6D4.toInt()),
    VETERAN("veteran", "مخضرم (1.35x)", 1.4f, 1.35f, 1.15f, 1.15f, 1.35f, 52, 0.22f, 1.35f, 0.05f, 0xFF10B981.toInt()),
    NIGHTMARE("nightmare", "كابوس (1.8x)", 1.9f, 1.8f, 1.3f, 1.3f, 1.8f, 60, 0.30f, 1.8f, 0.10f, 0xFFF59E0B.toInt()),
    ABYSSAL("abyssal", "جحيمي (2.5x)", 2.4f, 2.4f, 1.55f, 1.55f, 2.3f, 68, 0.40f, 2.5f, 0.15f, 0xFFF97316.toInt()),
    UNMATCHED("unmatched", "منقطع النظير (4.0x)", 3.0f, 3.0f, 1.8f, 2.5f, 3.0f, 75, 0.50f, 4.0f, 0.22f, 0xFFEF4444.toInt())
}

enum class ShipSkin(
    val id: String,
    val nameAr: String,
    val primaryColor: Int,
    val trailColor: Int,
    val shardCost: Int,
    val requiredBoss: Int = 0,
    val isPrestigeOnly: Boolean = false
) {
    CORE_CLASSIC("core_classic", "النواة الكلاسيكية", 0xFF06B6D4.toInt(), 0xFF22D3EE.toInt(), 0, 0, false),
    NEON_PHANTOM("neon_phantom", "شبح النيون", 0xFF22D3EE.toInt(), 0xFF67E8F9.toInt(), 1400, 0, false),
    CRIMSON_GLITCH("crimson_glitch", "خلل بنفسجي", 0xFFA855F7.toInt(), 0xFFBAE6FD.toInt(), 1800, 0, false),
    CYBER_SAMURAI("cyber_samurai", "ساموراي سيبراني", 0xFF818CF8.toInt(), 0xFFE879F9.toInt(), 2400, 0, false),
    PLASMA_ANGEL("plasma_angel", "ملاك البلازما", 0xFF38BDF8.toInt(), 0xFFBAE6FD.toInt(), 3200, 0, false),
    GOLDEN_SOVEREIGN("golden_sovereign", "السيادة الذهبية", 0xFFFACC15.toInt(), 0xFFFEF08A.toInt(), 0, 10, true),
    VOID_MONARCH("void_monarch", "ملك الفراغ", 0xFFC084FC.toInt(), 0xFF38BDF8.toInt(), 0, 15, true),
    UNMATCHED_TITAN("unmatched_titan", "سيد منقطع النظير", 0xFFFACC15.toInt(), 0xFF38BDF8.toInt(), 0, 99, true),
    BASTION_SOVEREIGN("bastion_sovereign", "سيادة الحصن", 0xFF38BDF8.toInt(), 0xFFFACC15.toInt(), 0, 99, true)
}

enum class HeroClass(
    val id: String,
    val nameAr: String,
    val descAr: String,
    val unlockWave: Int,
    val unlockGold: Int,
    val accentColor: Int,
    val requiredBoss: Int = 0,
    val unlockShards: Int = 0
) {
    CYBER_VANGUARD(
        "vanguard",
        "الحارس السيبراني",
        "دبابة واشتباك • +40% صحة ودرع • أسلحة صدمة وصد",
        0, 0, 0xFF06B6D4.toInt(), 0, 0
    ),
    VOID_ARCANIST(
        "arcanist",
        "ساحر الفراغ",
        "ساحر عناصر • صواريخ أركين وصواعق وثقوب سوداء",
        0, 0, 0xFFA855F7.toInt(), 0, 0
    ),
    PHANTOM_STRIKER(
        "striker",
        "المهاجم الشبح",
        "سفاح سريع • +30% سرعة و+15% حرجة • خناجر وليزر",
        0, 0, 0xFF38BDF8.toInt(), 0, 0
    ),
    MECH_ARTIFICER(
        "artificer",
        "المهندس الآلي",
        "تقني وأبراج • درونات مزدوجة ومدافع وقنابل",
        0, 0, 0xFF10B981.toInt(), 0, 0
    ),
    CHRONO_WEAVER(
        "chrono",
        "ناسج الزمن",
        "تحكم زمني وصدى • يجمّد الأعداء والطلقات 85%",
        0, 0, 0xFF818CF8.toInt(), 5, 1200
    ),
    CRIMSON_REAPER(
        "reaper",
        "حاصد الأثير",
        "مخاطرة وسرقة حياة • ضرر طاقي وتجدد بالقتل",
        0, 0, 0xFFC084FC.toInt(), 8, 2200
    )
}

enum class HeroSkill(
    val id: String,
    val ownerClass: HeroClass,
    val nameAr: String,
    val descAr: String,
    val cooldownSec: Float,
    val isRareLocked: Boolean = false,
    val color: Int
) {
    AEGIS_OVERDRIVE("sk_aegis", HeroClass.CYBER_VANGUARD, "درع إيجيس الفائق", "صدمة حماية تدفع الأعداء وتمنح مناعة مؤقتة", 14f, false, 0xFF06B6D4.toInt()),
    VOID_COLLAPSE("sk_collapse", HeroClass.VOID_ARCANIST, "انهيار الفراغ", "تفجير سحري واسع يبطئ الأعداء المحيطين", 14f, false, 0xFFA855F7.toInt()),
    SHADOW_BLITZ("sk_blitz", HeroClass.PHANTOM_STRIKER, "وميض الظل", "سلسلة ضربات حرجة خاطفة حولك", 12f, false, 0xFF38BDF8.toInt()),
    ORBITAL_DROP("sk_orbital", HeroClass.MECH_ARTIFICER, "إنزال مداري", "وابل صواريخ وتجديد الدروع الآلية", 14f, false, 0xFF10B981.toInt()),
    CHRONO_FREEZE("sk_chrono_freeze", HeroClass.CHRONO_WEAVER, "تجميد الزمن", "يبطئ كل الأعداء وطلقاتهم 85% لمدة 4.0ث", 15f, false, 0xFF818CF8.toInt()),
    BLOOD_MOON("sk_blood_moon", HeroClass.CRIMSON_REAPER, "قمر الأثير", "عاصفة مناجل بنفسجية تشفيك مع كل إصابة", 14f, false, 0xFFC084FC.toInt())
}

object WeaponRegistry {
    fun forClass(hc: HeroClass): List<MysteryWeapon> = MysteryWeapon.entries.filter { it.ownerClass == hc }
    fun allOpen(): List<MysteryWeapon> = MysteryWeapon.entries
}

object SkillRegistry {
    fun forClass(hc: HeroClass): List<HeroSkill> = HeroSkill.entries.filter { it.ownerClass == hc }
}

object MetaUpgradeRegistry {
    fun all(): List<ArmoryUpgrade> = ArmoryUpgrade.entries
}

object SkinRegistry {
    fun all(): List<ShipSkin> = ShipSkin.entries
}

enum class SpaceRelic(
    val id: String,
    val nameAr: String,
    val descAr: String,
    val cost: Int,
    val color: Int
) {
    VAMPIRE_FANG("relic_vamp", "ناب مصاص الدماء", "فرصة سرقة حياة إضافية عند القتل (+3 صحة)", 400, 0xFF10B981.toInt()),
    CHRONO_DILATOR("relic_slowmo", "مُبطّئ الزمن", "يبطئ الأعداء القريبين عند انخفاض صحتك تحت 35%", 450, 0xFF38BDF8.toInt()),
    ECHO_CORE("relic_echo", "نواة الصدى", "فرصة 20% لإطلاق مقذوف مزدوج إضافي مجاناً", 550, 0xFFA855F7.toInt()),
    BERSERK_CHIP("relic_rage", "شريحة الغضب", "+40% ضرر عندما تقل صحتك عن 40%", 500, 0xFFFACC15.toInt()),
    QUANTUM_MAGNET("relic_qmag", "مغناطيس الكم", "يجذب كل عملات الذهب في الساحة كل 6 ثوانٍ", 480, 0xFF06B6D4.toInt()),
    CHAOS_SHIELD("relic_chaos", "درع الفوضى", "انفجار صاعق واسع عند انكسار الدرع الطاقي", 520, 0xFFC084FC.toInt()),
    COMBO_ENGINE("relic_combo", "محرك الكومبو", "مدة بقاء عداد الكومبو أطول بمرتين (2x)", 420, 0xFFFACC15.toInt()),
    FORTUNE_RING("relic_luck", "خاتم الحظ", "+25% احتمالية ظهور البطاقات الأسطورية", 600, 0xFF10B981.toInt())
}

enum class Achievement(
    val id: String,
    val titleAr: String,
    val descAr: String,
    val rewardGold: Int
) {
    FIRST_BLOOD("ach_50k", "أول شرارة", "اهزم 50 عدواً إجمالاً", 80),
    SLAYER_500("ach_500k", "صائد الفويد", "اهزم 500 عدو إجمالاً", 200),
    FIRST_BOSS("ach_boss1", "قاهر الزعيم", "اهزم أول زعيم في الساحة", 150),
    WAVE_10("ach_w10", "صمود الموجة 10", "ابقَ حياً حتى الموجة 10", 180),
    WAVE_15("ach_w15", "سيد البقاء", "ابقَ حياً حتى الموجة 15", 300),
    COMBO_25("ach_c25", "سلسلة نارية", "حقق كومبو x25 في جولة", 140),
    COMBO_50("ach_c50", "إعصار الدمار", "حقق كومبو x50 في جولة", 280),
    FIRST_EVO("ach_evo", "التطور الأسطوري", "طوّر سلاحاً أسطورياً لأول مرة", 220),
    FLAWLESS_BOSS("ach_flawless", "مواجهة مثالية", "اهزم زعيماً دون تلقي أي ضرر", 320),
    RELIC_HUNTER("ach_relic3", "جامع الآثار", "افتح 3 آثار فضائية", 200),
    GOLD_HOARDER("ach_gold1k", "خزينة الذهب", "اجمع 1000 ذهب في جولة واحدة", 250),
    BOSS_RUSH_3("ach_rush3", "بطل الزعماء", "اهزم 3 زعماء في تحدي الزعماء", 350),
    NIGHTMARE_8("ach_nm8", "عابر الكابوس", "ابلغ الموجة 8 في صعوبة كابوس", 300),
    BARREL_10("ach_bar10", "خبير المتفجرات", "فجّر 10 براميل بلازما", 120),
    ARSENAL_4("ach_wep4", "ترسانة متكاملة", "افتح 4 أسلحة سرية", 240)
}

enum class MysteryWeapon(
    val id: String,
    val ownerClass: HeroClass,
    val nameAr: String,
    val descAr: String,
    val unlockWave: Int,
    val unlockGold: Int,
    val color: Int
) {
    // 1. CYBER_VANGUARD (5 Exclusive Weapons)
    PLASMA_BROADSWORD("v_broadsword", HeroClass.CYBER_VANGUARD, "سيف البلازما العريض", "ضربة قوسية عريضة تقطع الأعداء أمامك", 0, 0, 0xFF06B6D4.toInt()),
    AEGIS_ORBITALS("v_aegis", HeroClass.CYBER_VANGUARD, "دروع إيجيس المدارية", "دروع دوارة تصد الطلقات وتسحق المقتربين", 0, 0, 0xFF38BDF8.toInt()),
    KINETIC_SHOTGUN("v_shotgun", HeroClass.CYBER_VANGUARD, "البندقية الحركية", "مروحة طلقات ثقيلة تدفع الأعداء للخلف", 0, 0, 0xFF22D3EE.toInt()),
    SEISMIC_HAMMER("v_hammer", HeroClass.CYBER_VANGUARD, "المطرقة الزلزالية", "موجة صدمة أرضية تبطئ وتسحق المحيطين", 0, 0, 0xFF60A5FA.toInt()),
    ION_LANCE("v_lance", HeroClass.CYBER_VANGUARD, "رمح الأيون المخترق", "طعنة طاقة بعيدة المدى تخترق صفوف الأعداء", 0, 0, 0xFF0EA5E9.toInt()),

    // 2. VOID_ARCANIST (5 Exclusive Weapons)
    ARCANE_MISSILES("a_missiles", HeroClass.VOID_ARCANIST, "صواريخ الأركين", "مقذوفات سحرية ذكية تلاحق الأعداء تلقائياً", 0, 0, 0xFFA855F7.toInt()),
    NOVA_STAFF("a_novastaff", HeroClass.VOID_ARCANIST, "عصا السوبرنوفا", "انفجار كوني متوسع يحرق الساحة حولك", 0, 0, 0xFFC084FC.toInt()),
    CHAIN_LIGHTNING("a_lightning", HeroClass.VOID_ARCANIST, "البرق المتسلسل", "صواعق تقفز بين الأعداء وتصعقهم", 0, 0, 0xFF818CF8.toInt()),
    SINGULARITY_ORB("a_singularity", HeroClass.VOID_ARCANIST, "كرة الثقب الأسود", "دوامة جاذبية تسحب الأعداء وتسحقهم", 0, 0, 0xFFE879F9.toInt()),
    FROST_SPIRE("a_frostspire", HeroClass.VOID_ARCANIST, "مسلّة الصقيع", "شظايا جليدية تبطئ الأعداء 45% وتجمدهم", 0, 0, 0xFF38BDF8.toInt()),

    // 3. PHANTOM_STRIKER (5 Exclusive Weapons)
    TWIN_DAGGERS("s_daggers", HeroClass.PHANTOM_STRIKER, "الخناجر المزدوجة", "رشقات سريعة جداً بفرصة ضربة حرجة مضاعفة", 0, 0, 0xFF38BDF8.toInt()),
    SHURIKEN_FAN("s_shuriken", HeroClass.PHANTOM_STRIKER, "مروحة الشوريكن", "نجوم نينجا حادة تنطلق في 5 اتجاهات", 0, 0, 0xFF22D3EE.toInt()),
    SHADOW_KUNAI("s_kunai", HeroClass.PHANTOM_STRIKER, "كوناي الظل المرتد", "خناجر ترتد بين الأعداء بدقة قاتلة", 0, 0, 0xFF818CF8.toInt()),
    RAIL_SNIPER("s_railsniper", HeroClass.PHANTOM_STRIKER, "قناص الليزر الفائق", "شعاع فوري عالي الحرجة يخترق الجميع", 0, 0, 0xFFF59E0B.toInt()),
    RAZOR_WHIP("s_whip", HeroClass.PHANTOM_STRIKER, "سوط الشفرات", "ضربات قاطعة يميناً ويساراً بمدى واسع", 0, 0, 0xFF38BDF8.toInt()),

    // 4. MECH_ARTIFICER (5 Exclusive Weapons)
    AUTO_TURRET("m_turret", HeroClass.MECH_ARTIFICER, "منصة المدفع الآلي", "تطلق وابلاً مستمراً من طلقات البلازما", 0, 0, 0xFF10B981.toInt()),
    MICRO_MISSILES("m_micromissile", HeroClass.MECH_ARTIFICER, "سرب الصواريخ الدقيقة", "صواريخ متفجرة صغيرة تلاحق التجمعات", 0, 0, 0xFFFACC15.toInt()),
    LASER_DRONE("m_drone", HeroClass.MECH_ARTIFICER, "درون الليزر القتالي", "درون متطور يطلق أشعة ليزر مساندة", 0, 0, 0xFF34D399.toInt()),
    TESLA_COIL("m_tesla", HeroClass.MECH_ARTIFICER, "برج تسلا الأرضي", "نبضات كهربائية تصعق كل من يقترب", 0, 0, 0xFF22D3EE.toInt()),
    CLUSTER_GRENADES("m_grenade", HeroClass.MECH_ARTIFICER, "قنابل عنقودية", "قذائف تنفجر في دوائر طاقة متتالية", 0, 0, 0xFF06B6D4.toInt()),

    // 5. CHRONO_WEAVER (5 Exclusive Base Weapons)
    CHRONO_BLADE("c_blade", HeroClass.CHRONO_WEAVER, "نصل الزمن", "ضربة زمنية قاطعة تبطئ الأعداء", 0, 0, 0xFF818CF8.toInt()),
    STASIS_ORB("c_stasis", HeroClass.CHRONO_WEAVER, "كرة الركود", "حقل تباطؤ مستمر يدمر المقتربين", 0, 0, 0xFF60A5FA.toInt()),
    ECHO_PULSE("c_echo", HeroClass.CHRONO_WEAVER, "نبض الصدى", "يكرر 40% من الضرر بعد 1.5ث", 0, 0, 0xFFC084FC.toInt()),
    RIFT_PENDULUM("c_pendulum", HeroClass.CHRONO_WEAVER, "بندول الصدع", "قوس طاقة يقطع ويعود إليك", 0, 0, 0xFF38BDF8.toInt()),
    TEMPORAL_LANCE("c_lance", HeroClass.CHRONO_WEAVER, "الرمح الزمني", "شعاع فائق السرعة يخترق الصفوف", 0, 0, 0xFFA5B4FC.toInt()),

    // 6. CRIMSON_REAPER (5 Exclusive Base Weapons)
    BLOOD_SCYTHE("r_scythe", HeroClass.CRIMSON_REAPER, "منجل الأثير", "بوميرانغ بنفسجي واسع يعود إليك", 0, 0, 0xFFC084FC.toInt()),
    CRIMSON_CHAINS("r_chains", HeroClass.CRIMSON_REAPER, "سلاسل الأثير", "تقيّد الأعداء وتمتص طاقتهم", 0, 0, 0xFFA855F7.toInt()),
    SOUL_SAW("r_soulsaw", HeroClass.CRIMSON_REAPER, "منشار الأرواح", "شفرات طاقية تدور حولك بسرعة", 0, 0, 0xFF818CF8.toInt()),
    SANGUINE_DARTS("r_darts", HeroClass.CRIMSON_REAPER, "سهام الفراغ", "رشقة سريعة من السهام الجليدية", 0, 0, 0xFF38BDF8.toInt()),
    HEMORRHAGE_NOVA("r_nova", HeroClass.CRIMSON_REAPER, "نوفا الأثير", "انفجار طاقي واسع يسحق المحيطين", 0, 0, 0xFF60A5FA.toInt()),

    // v8.2 Cinematic Weapons (2 classes per weapon family, strict class exclusivity)
    PLASMA_TORRENT("v_plasmatorrent", HeroClass.CYBER_VANGUARD, "سيل البلازما الزرقاء", "لهب بلازما سماوي يذيب الدروع (+25% ضرر وارد)", 0, 0, 0xFF00E5FF.toInt()),
    VOIDFIRE_TORRENT("r_voidfire", HeroClass.CRIMSON_REAPER, "سيل نار الفراغ", "لهب أثيري بنفسجي يذيب الدروع (+25% ضرر وارد)", 0, 0, 0xFFC832FF.toInt()),
    ARC_STORM("a_arcstorm", HeroClass.VOID_ARCANIST, "عاصفة القوس", "برق فوري متشعب يصعق 4-6 أعداء لـ 0.15ث", 0, 0, 0xFF00E5FF.toInt()),
    CHRONO_ARC_STORM("c_arcstorm", HeroClass.CHRONO_WEAVER, "عاصفة القوس الزمني", "برق فوري متشعب يصعق 4-6 أعداء لـ 0.15ث", 0, 0, 0xFF818CF8.toInt()),
    SWARM_MISSILES("m_swarm", HeroClass.MECH_ARTIFICER, "صواريخ السرب الدقيقة", "إطلاق ثنائي المراحل يقفل على أهداف متعددة أو الزعيم", 0, 0, 0xFF00E5FF.toInt()),
    STRIKER_SWARM_MISSILES("s_swarm", HeroClass.PHANTOM_STRIKER, "سرب الصواريخ الخاطفة", "إطلاق ثنائي المراحل يقفل على أهداف متعددة أو الزعيم", 0, 0, 0xFF38BDF8.toInt());

    val isPlasmaTorrent: Boolean get() = this == PLASMA_TORRENT || this == VOIDFIRE_TORRENT
    val isArcStorm: Boolean get() = this == ARC_STORM || this == CHRONO_ARC_STORM
    val isSwarmMissiles: Boolean get() = this == SWARM_MISSILES || this == STRIKER_SWARM_MISSILES
}

enum class WeaponEvolution(
    val id: String,
    val baseWeapon: MysteryWeapon,
    val requiredPassiveId: String,
    val nameAr: String,
    val descAr: String
) {
    AEGIS_BASTION("evo_bastion", MysteryWeapon.AEGIS_ORBITALS, "titan_plating", "حصن إيجيس المطلق", "تطور الحارس: 8 دروع عاكسة عملاقة"),
    VOID_SUPERNOVA("evo_supernova", MysteryWeapon.SINGULARITY_ORB, "astral_resonance", "المستعر الأعظم", "تطور الساحر: ثقب أسود عملاق يفجر الساحة"),
    PHANTOM_RAIL("evo_voidlaser", MysteryWeapon.RAIL_SNIPER, "lethal_precision", "شعاع الفويد القاتل", "تطور الشبح: شعاع ليزر عريض بحرجة 100%"),
    MECH_ARMAGEDDON("evo_armageddon", MysteryWeapon.CLUSTER_GRENADES, "overclocked_circuits", "قصف نهاية العالم", "تطور المهندس: عاصفة قذائف مدارية متواصلة"),
    CHRONO_PARADOX("evo_chronoparadox", MysteryWeapon.CHRONO_BLADE, "time_dilation", "مفارقة الزمن", "تطور ناسج الزمن: تجميد وضربات صدى مضاعفة"),
    CRIMSON_ECLIPSE("evo_crimsoneclipse", MysteryWeapon.BLOOD_SCYTHE, "blood_pact", "كسوف الأثير", "تطور الحاصد: مناجل أثيرية لا تتوقف"),
    VANGUARD_SUPERNOVA_TORRENT("evo_v_supernova", MysteryWeapon.PLASMA_TORRENT, "titan_plating", "سيل السوبرنوفا", "بلازما حلزونية مزدوجة تنفجر بالعدوى عند القتل"),
    REAPER_SUPERNOVA_TORRENT("evo_r_supernova", MysteryWeapon.VOIDFIRE_TORRENT, "blood_pact", "سيل فراغ السوبرنوفا", "نار فراغ حلزونية تنفجر بالعدوى عند القتل"),
    ARCANIST_TEMPEST_MATRIX("evo_a_tempest", MysteryWeapon.ARC_STORM, "astral_resonance", "مصفوفة العاصفة", "تزرع برج تسلا كل 3 ضربات يشكل شبكة صعق"),
    CHRONO_TEMPEST_MATRIX("evo_c_tempest", MysteryWeapon.CHRONO_ARC_STORM, "time_dilation", "مصفوفة العاصفة الزمنية", "تزرع برج تسلا كل 3 ضربات يشكل شبكة صعق"),
    MECH_MACROSS_SALVO("evo_m_macross", MysteryWeapon.SWARM_MISSILES, "overclocked_circuits", "وابل ماكروس", "12 صاروخاً بمسارات مزدوجة وموجات صدمة"),
    STRIKER_MACROSS_SALVO("evo_s_macross", MysteryWeapon.STRIKER_SWARM_MISSILES, "lethal_precision", "وابل ماكروس الخاطف", "12 صاروخاً بمسارات مزدوجة وموجات صدمة")
}

enum class ArmoryUpgrade(
    val id: String,
    val nameAr: String,
    val descAr: String,
    val maxLevel: Int,
    val baseCost: Int,
    val growth: Double,
    val perLevelText: String
) {
    BASE_DAMAGE("dmg", "الضرر الأساسي", "+12% ضرر لكل مستوى", 7, 160, 1.75, "+12%"),
    FIRE_RATE("rate", "سرعة الإطلاق", "+10% سرعة إطلاق لكل مستوى", 7, 160, 1.75, "+10%"),
    MAX_HP("hp", "الصحة القصوى", "+15% صحة قصوى لكل مستوى", 7, 140, 1.75, "+15%"),
    ARMOR("armor", "الدرع الواقي", "+2.0 تقليل ضرر لكل ضربة", 7, 170, 1.75, "+2.0"),
    MOVE_SPEED("speed", "سرعة الحركة", "+6% سرعة حركة لكل مستوى", 7, 150, 1.75, "+6%"),
    MAGNET("magnet", "مدى المغناطيس", "+22% مدى جذب الجواهر", 7, 130, 1.75, "+22%"),
    CRIT_CHANCE("crit_c", "نسبة الحرجة", "+4% فرصة ضربة حرجة", 7, 175, 1.75, "+4%"),
    CRIT_MULT("crit_m", "مضاعف الحرجة", "+20% ضرر الضربة الحرجة", 7, 180, 1.75, "+20%"),
    GOLD_MULT("gold_m", "مضاعف الذهب", "+15% ذهب من كل جولة", 7, 150, 1.75, "+15%"),
    XP_MULT("xp_m", "مضاعف الخبرة", "+12% خبرة مكتسبة", 7, 145, 1.75, "+12%"),
    COMPANION_DRONE("drone", "الدرون المساعد", "درون يجمع الجواهر ويطلق طلقات مساندة", 3, 450, 1.75, "+1 مستوى"),
    START_LEVEL("start_lvl", "مستوى البداية", "ابدأ الجولة ببطاقة ترقية إضافية", 3, 380, 1.75, "+1 مستوى"),
    SECOND_CHANCE("revive", "فرصة ثانية", "إنعاش تلقائي مرة واحدة في الجولة", 1, 900, 1.75, "إنعاش 1x"),
    SHARD_MULT("shard_m", "مضاعف الشظايا", "+20% شظايا الفراغ من كل مصدر", 7, 200, 1.75, "+20%");

    fun requiredChapterForLevel(nextLevel: Int): Int = when {
        nextLevel >= 6 -> 4
        nextLevel >= 4 -> 2
        else -> 0
    }

    fun costForNext(currentLevel: Int): Int {
        if (currentLevel >= maxLevel) return Int.MAX_VALUE
        // nextLevel = currentLevel + 1 -> round(baseCost * (1.75 ^ (nextLevel - 1)))
        return (baseCost * 1.75.pow(currentLevel.toDouble())).roundToInt()
    }
}

enum class CursedDealType(
    val titleAr: String,
    val descAr: String
) {
    GLASS_CANNON("صفقة المدفع الزجاجي", "+85% ضرر الأسلحة، مقابل -50% صحة قصوى"),
    NO_RETREAT("لا تراجع", "+45% سرعة إطلاق وحركة، مقابل تعطيل الاندفاع"),
    GREED_PACT("ميثاق الطمع", "+100% شظايا وخبرة، مقابل +30% سرعة الأعداء والزعماء"),
    BLOOD_FURY("غضب الدم", "ضرر مضاعف 2.0x تحت 40% صحة، مقابل تعطيل سقوط الصحة"),
    OVERCLOCK_CORE("نواة كسر السرعة", "+60% شحن المهارات والألتيمت، مقابل -30% درع وحماية")
}

enum class ApexRelicType {
    SUMMON_CLONE,
    CLASS_ULTIMATE,
    CURSED_DEAL,
    INSTANT_EVOLUTION,
    CORE_AUGMENTATION
}

data class ApexRelicOption(
    val type: ApexRelicType,
    val titleAr: String,
    val descAr: String,
    val icon: String,
    val accentColor: Int,
    val cursedDeal: CursedDealType? = null,
    val badgeTag: String? = null,
    val evolution: WeaponEvolution? = null
)

enum class CombatBounty(
    val id: String,
    val titleAr: String,
    val target: Int,
    val rewardShards: Int,
    val unlockLoreKey: String? = null
) {
    SNIPER_HUNTER("b_snipers", "اهزم 25 قناص ليزر", 25, 400, "LASER_SNIPER"),
    BRUTE_BREAKER("b_brutes", "اهزم 30 مدرّعاً غاشماً", 30, 350, "BRUTE"),
    BOSS_VANQUISHER("b_bosses", "اهزم 5 زعماء عمالقة", 5, 600, null),
    CH2_UNTOUCHED("b_ch2", "أكمل الفصل 2", 1, 800, null),
    UNMATCHED_SURVIVOR("b_unmatched", "أكمل أي فصل في صعوبة منقطع النظير", 1, 1500, null)
}

data class InRunUpgrade(
    val id: String,
    val titleAr: String,
    val descAr: String,
    val rarity: Rarity,
    val iconTag: String,
    val ownerClass: HeroClass? = null,
    val weapon: MysteryWeapon? = null,
    val evolution: WeaponEvolution? = null,
    val fusionMatch: FusionRecipeMatch? = null,
    val branchWeapon: MysteryWeapon? = null,
    val branchChoice: WeaponBranchChoice? = null,
    val protocol: TacticalProtocol? = null
)

data class QuickMission(
    val type: Int,
    var progress: Int,
    var target: Int,
    var rewardGold: Int,
    var tier: Int
) {
    val isComplete: Boolean get() = progress >= target
    fun titleAr(): String = when (type) {
        0 -> "اقتُل $target عدو"
        1 -> "استخدم الاندفاع $target مرات"
        else -> "اجمع $target ذهب"
    }
}

data class DailyChallenge(
    val dayKey: String,
    val modifierIndex: Int,
    val titleAr: String,
    val rewardGold: Int
)

class UpgradeSystem(context: Context) {

    val appContext: Context = context.applicationContext

    companion object {
        private const val PREFS_NAME = "void_core_save_v1"
        private const val KEY_JSON = "save_json"
        const val MAX_EQUIPPED_RELICS = 3
        const val MAX_ACTIVE_WEAPONS = 5
        const val MAX_PASSIVE_SLOTS = 3
        const val MAX_PASSIVE_LEVEL = 5
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var gold: Int = 0
        private set
    var voidShards: Int = 0
        private set
    var decryptHighScore: Int = 0
        private set
    var decryptWidthLevel: Int = 0
        private set
    var decryptSpeedLevel: Int = 0
        private set
    var decryptMagnetLevel: Int = 0
        private set
    var bestWave: Int = 0
        private set
    var bestKills: Int = 0
        private set
    var bestBossRushKills: Int = 0
        private set
    var totalRuns: Int = 0
        private set
    var totalLifetimeKills: Int = 0
        private set
    var totalBarrelsExploded: Int = 0
        private set
    var highestBossDefeated: Int = 0
        private set
    var highestChapterCleared: Int = 0
        private set
    var endlessUnlocked: Boolean = false
        private set
    var unmatchedCleared: Boolean = false
        private set
    var bastionHighestWave: Int = 0
        private set
    var performanceMode: Boolean = false
        private set
    var hudScale: Float = 1.0f
        private set

    fun togglePerformanceMode(): Boolean {
        performanceMode = !performanceMode
        save()
        return performanceMode
    }

    fun cycleHudScale(): Float {
        hudScale = when {
            hudScale < 1.08f -> 1.15f
            hudScale < 1.22f -> 1.30f
            else -> 1.0f
        }
        save()
        return hudScale
    }

    var selectedClass: HeroClass = HeroClass.CYBER_VANGUARD
        private set
    var selectedChapter: GameChapter = GameChapter.SECTOR_BREACH
        private set
    var selectedDifficulty: DifficultyTier = DifficultyTier.STANDARD
        private set
    var selectedSkin: ShipSkin = ShipSkin.CORE_CLASSIC
        private set
    var selectedSupport: TacticalSupportType = TacticalSupportType.AI_PHANTOM
    var selectedStartWeapon: MysteryWeapon = MysteryWeapon.PLASMA_BROADSWORD
        private set
    var chassisMigratedV86: Boolean = true
        private set
    val synergyDraftEngine = SynergyDraftEngine()

    fun isChassisSkinUnlocked(hc: HeroClass): Boolean = isClassUnlocked(hc)

    fun cycleStartWeapon(): MysteryWeapon {
        val all = MysteryWeapon.entries
        val cur = selectedStartWeapon.ordinal
        for (off in 1..all.size) {
            val cand = all[(cur + off) % all.size]
            if (isWeaponUnlocked(cand)) {
                selectedStartWeapon = cand
                save()
                return cand
            }
        }
        return selectedStartWeapon
    }

    private val armoryLevels = mutableMapOf<String, Int>()
    private val unlockedWeapons = MysteryWeapon.entries.map { it.id }.toMutableSet()
    private val unlockedClasses = HeroClass.entries.filter { it.requiredBoss == 0 && it.unlockShards == 0 }.map { it.id }.toMutableSet()
    private val unlockedSkins = mutableSetOf(ShipSkin.CORE_CLASSIC.id)
    private val unlockedRelics = mutableSetOf<String>()
    val equippedRelics = mutableListOf<SpaceRelic>()
    private val unlockedAchievements = mutableSetOf<String>()
    private val discoveredEvolutions = mutableSetOf<String>()
    private val unlockedLore = mutableSetOf<String>()
    private val bestiaryKills = mutableMapOf<String, Int>()
    private val bountyProgress = mutableMapOf<String, Int>()
    private val claimedBounties = mutableSetOf<String>()
    private val seenEnemyTypes = mutableSetOf<String>()

    fun hasSeenEnemy(type: EnemyType): Boolean = seenEnemyTypes.contains(type.name)

    fun markEnemySeen(type: EnemyType) {
        if (seenEnemyTypes.add(type.name)) {
            save()
        }
    }

    fun resetSeenEnemies() {
        seenEnemyTypes.clear()
        save()
    }

    private var completedDailyKey: String = ""
    val missions = mutableListOf<QuickMission>()

    init {
        load()
        if (missions.isEmpty()) {
            missions.add(QuickMission(0, 0, 100, 90, 0))
            missions.add(QuickMission(1, 0, 10, 75, 0))
            missions.add(QuickMission(2, 0, 500, 110, 0))
        }
    }

    fun getDailyChallenge(): DailyChallenge {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val day = cal.get(Calendar.DAY_OF_YEAR)
        val key = "$year-$day"
        val mod = (year * 31 + day) % 3
        val title = when (mod) {
            0 -> "سرعة إطلاق 2x + أعداء متفجرون"
            1 -> "موجات مكثفة + ذهب مضاعف 2x"
            else -> "فوضى المندفعين + حرجة +25%"
        }
        return DailyChallenge(key, mod, title, 500)
    }

    fun isDailyCompleted(): Boolean = completedDailyKey == getDailyChallenge().dayKey

    fun completeDailyChallenge(): Int {
        val dc = getDailyChallenge()
        if (completedDailyKey == dc.dayKey) return 0
        completedDailyKey = dc.dayKey
        gold += dc.rewardGold
        save()
        return dc.rewardGold
    }

    fun spendGold(amount: Int): Boolean {
        if (gold < amount) return false
        gold -= amount
        save()
        return true
    }

    fun shardMultiplier(): Float = 1f + getArmoryLevel(ArmoryUpgrade.SHARD_MULT) * 0.20f + (if (bastionHighestWave >= 5) 0.10f else 0f)

    fun bastionBonusRerolls(): Int = if (bastionHighestWave >= 10) 1 else 0

    fun hasBastionStartShield(): Boolean = bastionHighestWave >= 10

    fun recordBastionWaveCleared(waveNum: Int) {
        if (waveNum > bastionHighestWave) {
            bastionHighestWave = waveNum
        }
        if (bastionHighestWave >= 20) {
            unlockedSkins.add(ShipSkin.BASTION_SOVEREIGN.id)
        }
        save()
    }

    fun addVoidShards(rawAmount: Int): Int {
        if (rawAmount <= 0) return 0
        val gained = (rawAmount * shardMultiplier()).roundToInt().coerceAtLeast(1)
        voidShards += gained
        save()
        return gained
    }

    fun spendVoidShards(amount: Int): Boolean {
        if (voidShards < amount) return false
        voidShards -= amount
        save()
        return true
    }

    fun recordDecryptScore(score: Int, shardsEarned: Int): Int {
        if (score > decryptHighScore) decryptHighScore = score
        val actual = addVoidShards(shardsEarned)
        if (shardsEarned <= 0) save()
        return actual
    }

    fun decryptUpgradeCost(level: Int): Int = 40 * (level + 1)

    fun upgradeDecryptStat(statIdx: Int): Boolean {
        val cur = when (statIdx) {
            0 -> decryptWidthLevel
            1 -> decryptSpeedLevel
            else -> decryptMagnetLevel
        }
        if (cur >= 5) return false
        val cost = decryptUpgradeCost(cur)
        if (!spendVoidShards(cost)) return false
        when (statIdx) {
            0 -> decryptWidthLevel++
            1 -> decryptSpeedLevel++
            else -> decryptMagnetLevel++
        }
        save()
        return true
    }

    fun isLoreUnlocked(key: String): Boolean = unlockedLore.contains(key)
    fun loreUnlockCost(isBoss: Boolean): Int = if (isBoss) 400 else 150
    fun codexLoreTotalCount(): Int = 35
    fun codexLoreUnlockedCount(): Int {
        var c = 0
        for (t in EnemyType.entries) {
            if (t.era in 1..5 && unlockedLore.contains(t.name)) c++
        }
        for (b in BossArchetype.entries) {
            if (unlockedLore.contains("BOSS_${b.name}")) c++
        }
        return c
    }

    fun unlockLore(key: String, isBoss: Boolean): Boolean {
        if (unlockedLore.contains(key)) return true
        val cost = loreUnlockCost(isBoss)
        if (!spendVoidShards(cost)) return false
        unlockedLore.add(key)
        save()
        return true
    }

    // Pure Extra — Optional story lore grants NO combat stats (Zero Pay-to-Win)
    fun getLoreDamageMultiplier(enemyType: EnemyType, bossArchetype: BossArchetype?): Float = 1.0f

    fun codexEnemyLore(type: EnemyType): String = when (type) {
        EnemyType.SWARMER -> "وحدات صيد خفيفة صُممت في مصانع الفراغ الأولى للانقضاض بأسراب منسّقة. تفتقر إلى الدروع الثقيلة لكنها تعوّض ذلك بالسرعة والمناورة الجماعية."
        EnemyType.SPITTER -> "طائرات كيميائية معدّلة تحمل خزانات بلازما حمضية في مؤخرتها. تفضّل البقاء في الصف الخلفي وإمطار الأهداف بمقذوفات مذيبة."
        EnemyType.BRUTE -> "مدرّعات اقتحام ثقيلة مغلّفة بسبائك التيتانيوم الداكن. تتقدّم ببطء ثابت لامتصاص النيران وحماية الأسراب الأضعف خلفها."
        EnemyType.VOLATILE_RUNNER -> "نواة طاقة غير مستقرة مزروعة داخل هيكل مسنّن سريع الحركة. عند الاقتراب من هدفها تفجّر نفسها لإحداث ثغرة فورية."
        EnemyType.LASER_SNIPER -> "وحدات استطلاع بعيدة المدى مزوّدة بسبطانة قناص فائقة الطول. تثبّت شعاع الليزر لثوانٍ قصيرة قبل إطلاق طلقة خارقة للدرع."
        EnemyType.SHIELD_LANCER -> "حراس الكتائب الأمامية يحملون مولد درع قوسي عالي الكثافة. الدرع يصدّ الطلقات المباشرة لكنه يترك الأجنحة والظهر مكشوفين."
        EnemyType.MINE_LAYER -> "ناقلات هندسية تزرع ألغاماً متوهجة على طول خطوط التقدّم. صُممت لتقييد حركة السفن السريعة وإغلاق ممرات الهروب."
        EnemyType.FIELD_MEDIC -> "وحدات دعم تقني تبث نبضات ترميم نانوية خضراء في محيطها. القضاء عليها مبكراً يمنع الأعداء المدرّعين من التعافي المستمر."
        EnemyType.MITOSIS_SPLITTER -> "خلايا سيبرانية متضاعفة تتكوّن من نواتين ملتحمتين. عند تحطيم الغلاف الخارجي تنفصل النواتان إلى وحدتين أصغر."
        EnemyType.STRIKER_DRONE -> "مقاتلات رباعية المراوح تتحرك في مدارات سريعة حول الهدف. تعتمد على المناورة المستمرة لإرباك أنظمة التصويب الآلي."
        EnemyType.ARC_PYLON -> "أبراج صعق متنقلة تتوقف في الميدان لشحن مجال كهربائي عالي الجهد. تطلق موجات صعق متكررة لإبطاء كل من يقترب منها."
        EnemyType.MICRO_MISSILE_MECH -> "آليات ثقيلة تحمل منصات صواريخ مزدوجة على كتفيها. تطلق رشقات موجهة تلاحق الهدف وتجبره على تغيير مساره."
        EnemyType.BLINK_STALKER -> "صيادو الطيف المجهزون بمحركات قفز آني قصير المدى. يتركون أصداءً شبحية خلفهم قبل الظهور المفاجئ قرب الهدف."
        EnemyType.CLOAK_PHANTOM -> "سفن تسلل مغطاة بعباءة تمويه بصري تكاد تختفي أثناء الالتفاف. تكشف موقعها فقط للحظة وجيزة قبيل شن الهجوم."
        EnemyType.GRAVITY_ANCHOR -> "أجهزة تثبيت مدارية تولّد حقول سحب جاذبية مركّزة. تسحب السفن القريبة نحو مركزها لتسهيل حصارها."
        EnemyType.RING_CASTER -> "حلقات طاقة هندسية مجوفة تدور حول نواة فراغية صامتة. تبث موجات دائرية متتابعة تتطلب تموضعاً دقيقاً للمراوغة."
        EnemyType.ABYSSAL_VANGUARD -> "طليعة جيش الهاوية المدرّعة بقرون صدم أمامية حادة. تندفع بسرعة خاطفة بعد تحذير أحمر لتمزيق الخطوط الدفاعية."
        EnemyType.VOID_RAILGUNNER -> "منصات قنص مزدوجة السبطانة من أعماق الهاوية. تطلق شعاعين متوازيين بقدرة اختراق عالية وسرعة فائقة."
        EnemyType.RIFT_SUMMONER -> "حراس الصدوع الكونية القادرون على فتح بوابات صغيرة في الفضاء. ينتقلون لمسافات آمنة بينما يمطرون الساحة بشظايا شعاعية."
        EnemyType.OBLIVION_REAVER -> "نخبة القتلة في الهاوية بأجنحة منجلية مزدوجة. تجمع بين سرعة الوميض والرشق الكثيف في آنٍ واحد."
        else -> "وحدة قتالية مسجلة في أرشيف الفراغ."
    }

    fun codexBossLore(arch: BossArchetype): String = when (arch) {
        BossArchetype.JUGGERNAUT -> "آلة حصار مدرّعة بقرني صدم عملاقين صُممت لاختراق الأسوار الفضائية. تزداد شراسةً عند تضرر هيكلها وتطلق وابلاً متواصلاً من القذائف."
        BossArchetype.VOID_WEAVER -> "عنكبوت ميكانيكي بثماني أرجل مفصلية ينسج شباكاً من المقذوفات الحلزونية. يطارد الفريسة بلا توقف ويلتقطها بفكّيه الأماميين."
        BossArchetype.OVERLORD -> "مدرعة قيادة إمبراطورية على شكل حرف T مزوّدة بأربع منصات مدفعية. في المرحلة الثانية يفتح عنبرها المركزي لإطلاق أقصى طاقة تدميرية."
        BossArchetype.PHANTOM -> "هلال طيفي مكسّر تطفو صفائحه الخمس بتناغم مخيف دون روابط مادية. يناور بأجنحته المنجلية ويظهر خلف الأهداف في لحظات."
        BossArchetype.SOLAR_TITAN -> "نجم شمس صناعي ثماني الأذرع يفتح أشرعته الحرارية لامتصاص الطاقة. يركّز حرارته في مدفع ليزر عملاق كاسح يمسح الساحة."
        BossArchetype.CRYO_LEVIATHAN -> "تنين جليدي مفصلي من ست حلقات مترابطة ينساب بحركة تموجية سريعة. يجمّد محيطه بعواصف الصقيع ليبطئ كل حركة."
        BossArchetype.GRAVITY_SINGULARITY -> "ثقب أسود مصغّر تحيط به حلقة تراكم مائلة وأربع صفائح كويكبية. يسحب كل شيء نحو مركزه المظلم ثم ينفجر بموجة عاتية."
        BossArchetype.NECRO_SOVEREIGN -> "قلعة جمجمة قوطية تحميها جدران أضلاع طافية وعصي عظمية دوارة. يستدعي أتباع العدم ويمطر الساحة بقذائف متلاحقة."
        BossArchetype.STORM_VALKYRIE -> "مقاتلة مجنّحة على شكل X تشتعل بين أطرافها شرارات البرق العنيف. تنقض برأسها المدبب كالرمح وتطلق شبكات صعق كهربائية."
        BossArchetype.MAGMA_COLOSSUS -> "عملاق صخري بركاني تتوهج الشقوق المنصهرة عبر صدره غير المتماثل. يلوّح بقبضتيه الصخريتين قبل سحق الأرض بعاصفة حمم."
        BossArchetype.CHRONO_WARDEN -> "ساعة جيب ميكانيكية عملاقة باثني عشر سناً وبندول مقصلة متأرجح. تتلاعب عقارب سيوفها بتدفق الزمن لإرباك إيقاع القتال."
        BossArchetype.PLAGUE_HYDRA -> "وحش بيوميكانيكي بثلاثة أعناق أفعوانية مستقلة وفكوك سامة. كل رأس يهاجم بزاوية مختلفة ليغلق مسارات الهروب."
        BossArchetype.IRON_BEHEMOTH -> "دبابة حصار مستطيلة ثقيلة بجنازير متحركة ومحراث أمامي هائل. برجها العلوي المزدوج يمطر الساحة بقذائف هاون متتالية."
        BossArchetype.ASTRAL_SERAPH -> "صليب نجمي بستة أجنحة هندسية وهالة مقدسة دوارة. تطلق أطراف أجنحته الستة أشعة نجمية متقاطعة بدقة قاتلة."
        BossArchetype.ABYSSAL_GOD -> "الكائن الأسمى في الهاوية: عين عملاقة تحرسها أربع مسلّات وثلاث حلقات متوجة. تمزّق الواقع بمجساتها وتختبر أقصى حدود الصمود."
    }

    fun recordBossDefeated(bossNumber: Int) {
        if (bossNumber > highestBossDefeated) {
            highestBossDefeated = bossNumber
        }
        for (skin in ShipSkin.entries) {
            if (skin.isPrestigeOnly && highestBossDefeated >= skin.requiredBoss) {
                unlockedSkins.add(skin.id)
            }
        }
        save()
    }

    fun buyClassWithShards(hc: HeroClass): Boolean {
        if (unlockedClasses.contains(hc.id)) {
            selectedClass = hc
            save()
            return true
        }
        if (highestBossDefeated < hc.requiredBoss) return false
        if (!spendVoidShards(hc.unlockShards)) return false
        unlockedClasses.add(hc.id)
        selectedClass = hc
        save()
        return true
    }

    fun getArmoryLevel(upgrade: ArmoryUpgrade): Int = armoryLevels[upgrade.id] ?: 0
    fun isWeaponUnlocked(weapon: MysteryWeapon): Boolean = unlockedWeapons.contains(weapon.id)
    fun isClassUnlocked(hc: HeroClass): Boolean = unlockedClasses.contains(hc.id)
    fun isSkinUnlocked(skin: ShipSkin): Boolean = unlockedSkins.contains(skin.id)
    fun isRelicUnlocked(relic: SpaceRelic): Boolean = unlockedRelics.contains(relic.id)
    fun isRelicEquipped(relic: SpaceRelic): Boolean = equippedRelics.contains(relic)
    fun isAchievementUnlocked(ach: Achievement): Boolean = unlockedAchievements.contains(ach.id)
    fun isEvolutionDiscovered(evo: WeaponEvolution): Boolean = discoveredEvolutions.contains(evo.id)
    fun markEvolutionDiscovered(evo: WeaponEvolution) {
        if (discoveredEvolutions.add(evo.id)) {
            save()
        }
    }
    fun unlockedAchievementCount(): Int = unlockedAchievements.size
    fun globalAchievementBonus(): Float = 1f + unlockedAchievements.size * 0.02f
    fun getBestiaryKills(type: EnemyType): Int = bestiaryKills[type.name] ?: 0

    fun recordEnemyKill(type: EnemyType): List<Achievement> {
        totalLifetimeKills++
        bestiaryKills[type.name] = (bestiaryKills[type.name] ?: 0) + 1
        val newly = mutableListOf<Achievement>()
        if (totalLifetimeKills >= 50) tryUnlockAchievement(Achievement.FIRST_BLOOD)?.let { newly.add(it) }
        if (totalLifetimeKills >= 500) tryUnlockAchievement(Achievement.SLAYER_500)?.let { newly.add(it) }
        if (type == EnemyType.MINI_BOSS || type == EnemyType.MEGA_BOSS) {
            tryUnlockAchievement(Achievement.FIRST_BOSS)?.let { newly.add(it) }
            addBountyProgress(CombatBounty.BOSS_VANQUISHER, 1)
        } else if (type == EnemyType.LASER_SNIPER) {
            addBountyProgress(CombatBounty.SNIPER_HUNTER, 1)
        } else if (type == EnemyType.BRUTE) {
            addBountyProgress(CombatBounty.BRUTE_BREAKER, 1)
        }
        return newly
    }

    fun recordBarrelExplosion(): Achievement? {
        totalBarrelsExploded++
        if (totalBarrelsExploded >= 10) {
            return tryUnlockAchievement(Achievement.BARREL_10)
        }
        return null
    }

    fun tryUnlockAchievement(ach: Achievement): Achievement? {
        if (unlockedAchievements.contains(ach.id)) return null
        unlockedAchievements.add(ach.id)
        gold += ach.rewardGold
        save()
        return ach
    }

    fun tryDropRandomRelic(): SpaceRelic? {
        val locked = SpaceRelic.entries.filter { !unlockedRelics.contains(it.id) }
        if (locked.isEmpty()) return null
        val picked = locked[Random.nextInt(locked.size)]
        unlockedRelics.add(picked.id)
        if (equippedRelics.size < MAX_EQUIPPED_RELICS && !equippedRelics.contains(picked)) {
            equippedRelics.add(picked)
        }
        if (unlockedRelics.size >= 3) {
            tryUnlockAchievement(Achievement.RELIC_HUNTER)
        }
        save()
        return picked
    }

    fun toggleOrBuyRelic(relic: SpaceRelic): Boolean {
        if (!isRelicUnlocked(relic)) {
            if (gold < relic.cost) return false
            gold -= relic.cost
            unlockedRelics.add(relic.id)
            if (equippedRelics.size < MAX_EQUIPPED_RELICS) {
                equippedRelics.add(relic)
            }
            if (unlockedRelics.size >= 3) {
                tryUnlockAchievement(Achievement.RELIC_HUNTER)
            }
            save()
            return true
        }
        if (equippedRelics.contains(relic)) {
            equippedRelics.remove(relic)
        } else {
            if (equippedRelics.size >= MAX_EQUIPPED_RELICS) {
                equippedRelics.removeAt(0)
            }
            equippedRelics.add(relic)
        }
        save()
        return true
    }

    fun cycleDifficulty(): DifficultyTier {
        val vals = DifficultyTier.entries
        selectedDifficulty = vals[(selectedDifficulty.ordinal + 1) % vals.size]
        save()
        return selectedDifficulty
    }

    fun cycleSupport(): TacticalSupportType {
        val vals = TacticalSupportType.entries
        selectedSupport = vals[(selectedSupport.ordinal + 1) % vals.size]
        save()
        return selectedSupport
    }

    fun cycleClass(): HeroClass {
        val vals = HeroClass.entries
        selectedClass = vals[(selectedClass.ordinal + 1) % vals.size]
        return selectedClass
    }

    fun selectOrBuyClass(hc: HeroClass): Boolean {
        if (isClassUnlocked(hc)) {
            selectedClass = hc
            save()
            return true
        }
        if (gold >= hc.unlockGold) {
            gold -= hc.unlockGold
            unlockedClasses.add(hc.id)
            selectedClass = hc
            save()
            return true
        }
        return false
    }

    fun selectOrBuySkin(skin: ShipSkin): Boolean {
        if (skin.isPrestigeOnly && highestBossDefeated >= skin.requiredBoss) {
            unlockedSkins.add(skin.id)
        }
        if (isSkinUnlocked(skin)) {
            selectedSkin = skin
            save()
            return true
        }
        if (skin.isPrestigeOnly) return false
        if (!spendVoidShards(skin.shardCost)) return false
        unlockedSkins.add(skin.id)
        selectedSkin = skin
        save()
        return true
    }

    fun buyArmoryUpgrade(upgrade: ArmoryUpgrade): Boolean {
        val cur = getArmoryLevel(upgrade)
        if (cur >= upgrade.maxLevel) return false
        val nextLevel = cur + 1
        if (highestChapterCleared < upgrade.requiredChapterForLevel(nextLevel)) return false
        val cost = upgrade.costForNext(cur)
        if (!spendVoidShards(cost)) return false
        armoryLevels[upgrade.id] = nextLevel
        save()
        return true
    }

    fun isChapterUnlocked(ch: GameChapter): Boolean = when {
        ch == GameChapter.ENDLESS -> endlessUnlocked
        else -> ch.chapterNum <= highestChapterCleared + 1
    }

    fun selectChapter(ch: GameChapter): Boolean {
        if (!isChapterUnlocked(ch)) return false
        selectedChapter = ch
        save()
        return true
    }

    fun cycleChapter(): GameChapter {
        val unlocked = GameChapter.entries.filter { isChapterUnlocked(it) }
        val idx = unlocked.indexOf(selectedChapter)
        selectedChapter = unlocked[(idx + 1) % unlocked.size]
        save()
        return selectedChapter
    }

    fun recordChapterCleared(ch: GameChapter, diff: DifficultyTier): Int {
        var bonus = 0
        if (ch != GameChapter.ENDLESS && ch.chapterNum > highestChapterCleared) {
            highestChapterCleared = ch.chapterNum
            bonus = ch.firstClearShards
            if (bonus > 0) addVoidShards(bonus)
            if (ch == GameChapter.THRONE_OF_ABYSS) {
                endlessUnlocked = true
            }
        }
        if (ch == GameChapter.KILLZONE_GRID) addBountyProgress(CombatBounty.CH2_UNTOUCHED, 1)
        if (diff == DifficultyTier.UNMATCHED) {
            unmatchedCleared = true
            unlockedSkins.add(ShipSkin.UNMATCHED_TITAN.id)
            addBountyProgress(CombatBounty.UNMATCHED_SURVIVOR, 1)
        }
        save()
        return bonus
    }

    fun getBountyProgress(b: CombatBounty): Int = bountyProgress[b.id] ?: 0
    fun isBountyClaimed(b: CombatBounty): Boolean = claimedBounties.contains(b.id)
    fun addBountyProgress(b: CombatBounty, delta: Int) {
        if (delta <= 0 || isBountyClaimed(b)) return
        val cur = getBountyProgress(b)
        bountyProgress[b.id] = (cur + delta).coerceAtMost(b.target)
    }

    fun claimBounty(b: CombatBounty): Boolean {
        if (isBountyClaimed(b) || getBountyProgress(b) < b.target) return false
        claimedBounties.add(b.id)
        addVoidShards(b.rewardShards)
        b.unlockLoreKey?.let { unlockedLore.add(it) }
        save()
        return true
    }

    fun buyWeaponUnlock(weapon: MysteryWeapon): Boolean {
        if (isWeaponUnlocked(weapon)) return false
        if (gold < weapon.unlockGold) return false
        gold -= weapon.unlockGold
        unlockedWeapons.add(weapon.id)
        if (unlockedWeapons.size >= 4) {
            tryUnlockAchievement(Achievement.ARSENAL_4)
        }
        save()
        return true
    }

    fun addMissionProgress(killsDelta: Int, dashDelta: Int, goldDelta: Int) {
        var changed = false
        for (m in missions) {
            val delta = when (m.type) {
                0 -> killsDelta
                1 -> dashDelta
                else -> goldDelta
            }
            if (delta > 0 && m.progress < m.target) {
                m.progress = (m.progress + delta).coerceAtMost(m.target)
                changed = true
            }
        }
        if (changed) save()
    }

    fun claimMission(index: Int): Int {
        val m = missions.getOrNull(index) ?: return 0
        if (!m.isComplete) return 0
        val reward = m.rewardGold
        gold += reward
        m.tier++
        m.progress = 0
        when (m.type) {
            0 -> {
                m.target = 100 + m.tier * 50
                m.rewardGold = 90 + m.tier * 30
            }
            1 -> {
                m.target = 10 + m.tier * 5
                m.rewardGold = 75 + m.tier * 25
            }
            else -> {
                m.target = 500 + m.tier * 250
                m.rewardGold = 110 + m.tier * 40
            }
        }
        save()
        return reward
    }

    fun recordRunEnd(earnedGold: Int, waveReached: Int, kills: Int, isBossRush: Boolean = false, bossesSlain: Int = 0): List<MysteryWeapon> {
        gold += earnedGold
        val shardReward = (kills / 5) + waveReached * 4 + bossesSlain * 18
        if (shardReward > 0) {
            voidShards += (shardReward * shardMultiplier()).roundToInt().coerceAtLeast(1)
        }
        if (!isBossRush && waveReached > bestWave) bestWave = waveReached
        if (kills > bestKills) bestKills = kills
        if (isBossRush && bossesSlain > bestBossRushKills) bestBossRushKills = bossesSlain
        totalRuns++

        if (earnedGold >= 1000) tryUnlockAchievement(Achievement.GOLD_HOARDER)
        if (isBossRush && bossesSlain >= 3) tryUnlockAchievement(Achievement.BOSS_RUSH_3)

        for (hc in HeroClass.entries) {
            if (hc.requiredBoss == 0 && hc.unlockShards == 0 && waveReached >= hc.unlockWave) {
                unlockedClasses.add(hc.id)
            }
        }

        val newlyUnlocked = mutableListOf<MysteryWeapon>()
        for (w in MysteryWeapon.entries) {
            if (!unlockedWeapons.contains(w.id) && waveReached >= w.unlockWave) {
                unlockedWeapons.add(w.id)
                newlyUnlocked.add(w)
            }
        }
        if (unlockedWeapons.size >= 4) tryUnlockAchievement(Achievement.ARSENAL_4)
        save()
        return newlyUnlocked
    }

    fun checkWaveUnlock(waveReached: Int): List<MysteryWeapon> {
        if (waveReached >= 10) tryUnlockAchievement(Achievement.WAVE_10)
        if (waveReached >= 15) tryUnlockAchievement(Achievement.WAVE_15)
        if (selectedDifficulty == DifficultyTier.NIGHTMARE && waveReached >= 8) {
            tryUnlockAchievement(Achievement.NIGHTMARE_8)
        }

        for (hc in HeroClass.entries) {
            if (hc.requiredBoss == 0 && hc.unlockShards == 0 && waveReached >= hc.unlockWave) {
                unlockedClasses.add(hc.id)
            }
        }
        val newlyUnlocked = mutableListOf<MysteryWeapon>()
        for (w in MysteryWeapon.entries) {
            if (!unlockedWeapons.contains(w.id) && waveReached >= w.unlockWave) {
                unlockedWeapons.add(w.id)
                newlyUnlocked.add(w)
            }
        }
        if (unlockedWeapons.size >= 4) tryUnlockAchievement(Achievement.ARSENAL_4)
        if (newlyUnlocked.isNotEmpty()) save()
        return newlyUnlocked
    }

    fun damageMultiplier(): Float = (1f + getArmoryLevel(ArmoryUpgrade.BASE_DAMAGE) * 0.12f) * globalAchievementBonus() * (if (bastionHighestWave >= 15) 1.08f else 1f)
    fun fireRateMultiplier(): Float = 1f + getArmoryLevel(ArmoryUpgrade.FIRE_RATE) * 0.10f
    fun bonusMaxHp(): Float = getArmoryLevel(ArmoryUpgrade.MAX_HP) * 15f
    fun maxHpMultiplier(): Float = 1f + getArmoryLevel(ArmoryUpgrade.MAX_HP) * 0.15f
    fun armorReduction(): Float = getArmoryLevel(ArmoryUpgrade.ARMOR) * 2.0f
    fun moveSpeedMultiplier(): Float = 1f + getArmoryLevel(ArmoryUpgrade.MOVE_SPEED) * 0.06f
    fun magnetMultiplier(): Float = 1f + getArmoryLevel(ArmoryUpgrade.MAGNET) * 0.22f
    fun bonusCritChance(): Float = getArmoryLevel(ArmoryUpgrade.CRIT_CHANCE) * 0.04f
    fun bonusCritMultiplier(): Float = getArmoryLevel(ArmoryUpgrade.CRIT_MULT) * 0.20f
    fun goldMultiplier(): Float = (1f + getArmoryLevel(ArmoryUpgrade.GOLD_MULT) * 0.15f) * selectedDifficulty.rewardMult
    fun xpMultiplier(): Float = (1f + getArmoryLevel(ArmoryUpgrade.XP_MULT) * 0.12f) * selectedDifficulty.rewardMult
    fun droneLevel(): Int = getArmoryLevel(ArmoryUpgrade.COMPANION_DRONE)
    fun startingBonusLevels(): Int = getArmoryLevel(ArmoryUpgrade.START_LEVEL)
    fun hasSecondChance(): Boolean = getArmoryLevel(ArmoryUpgrade.SECOND_CHANCE) > 0

    fun rollDraftOptions(
        activeWeaponLevels: Map<MysteryWeapon, Int>,
        multishotCount: Int,
        ownedPassives: Set<String> = emptySet(),
        evolvedWeapons: Set<WeaponEvolution> = emptySet(),
        banishedIds: Set<String> = emptySet(),
        ownedPassiveLevels: Map<String, Int> = emptyMap(),
        playerClass: HeroClass = selectedClass,
        fusionSystem: WeaponFusionSystem? = null,
        protocolSystem: ProtocolSystem? = null
    ): List<InRunUpgrade> {
        val occupiedSlots = fusionSystem?.occupiedSlotCount(activeWeaponLevels) ?: activeWeaponLevels.size
        synergyDraftEngine.resetForLevelUp()
        val weaponsFull = occupiedSlots >= MAX_ACTIVE_WEAPONS
        val pool = mutableListOf<InRunUpgrade>()

        // 1. Slot-Freeing True Weapon Fusions (Gold-Cyan FUSION Cards)
        if (fusionSystem != null) {
            val matches = fusionSystem.findEligibleFusions(activeWeaponLevels)
            for (m in matches) {
                pool.add(
                    InRunUpgrade(
                        id = m.fusion.id,
                        titleAr = "دمج سلاح: ${m.fusion.nameAr}",
                        descAr = "${m.fusion.descAr} • يحرر خانة سلاح!",
                        rarity = Rarity.LEGENDARY,
                        iconTag = "FUS",
                        fusionMatch = m
                    )
                )
            }
        }

        // 2. 2-Way Branching Morphs at Lv 3->4 / Lv 4
        for ((w, lvl) in activeWeaponLevels) {
            val alreadyBranched = fusionSystem?.branchSelections?.containsKey(w) == true
            if (lvl in 3..4 && !alreadyBranched) {
                val spec = WeaponBranchCatalog.specFor(w)
                pool.add(
                    InRunUpgrade(
                        id = "branch_a_${w.id}",
                        titleAr = "تفرع أ (${w.nameAr}): ${spec.branchANameAr}",
                        descAr = spec.branchADescAr,
                        rarity = Rarity.LEGENDARY,
                        iconTag = "BRN",
                        branchWeapon = w,
                        branchChoice = WeaponBranchChoice.BRANCH_A
                    )
                )
                pool.add(
                    InRunUpgrade(
                        id = "branch_b_${w.id}",
                        titleAr = "تفرع ب (${w.nameAr}): ${spec.branchBNameAr}",
                        descAr = spec.branchBDescAr,
                        rarity = Rarity.LEGENDARY,
                        iconTag = "BRN",
                        branchWeapon = w,
                        branchChoice = WeaponBranchChoice.BRANCH_B
                    )
                )
            }
        }

        // 3. Awakened Lv 5 Weapon Evolutions (Open Pool)
        for (evo in WeaponEvolution.entries) {
            if (!evolvedWeapons.contains(evo)) {
                val baseLvl = activeWeaponLevels[evo.baseWeapon] ?: 0
                if (baseLvl >= 5) {
                    pool.add(
                        InRunUpgrade(
                            id = evo.id,
                            titleAr = "تطور فائق: ${evo.nameAr}",
                            descAr = evo.descAr,
                            rarity = Rarity.LEGENDARY,
                            iconTag = "EVO",
                            evolution = evo
                        )
                    )
                }
            }
        }

        // 4. Open Weapon Pool (ALL MysteryWeapon entries, ZERO class restrictions, ZERO numeric filler)
        for (w in MysteryWeapon.entries) {
            if (!isWeaponUnlocked(w)) continue
            val lvl = activeWeaponLevels[w] ?: 0
            if (lvl >= 5) continue
            if (weaponsFull && lvl == 0) continue
            if (lvl == 3 && fusionSystem != null && !fusionSystem.branchSelections.containsKey(w)) continue

            val rarity = if (lvl == 0) Rarity.LEGENDARY else Rarity.RARE
            val title = if (lvl == 0) "تفعيل: ${w.nameAr}" else "${w.nameAr} (م${lvl + 1})"
            val behaviorDesc = when (lvl) {
                0 -> w.descAr
                1 -> "${w.descAr} • يضيف اختراق وارتداد تكتيكي"
                2 -> "${w.descAr} • يفتح جاهزية الدمج (Lv 3)"
                else -> "${w.descAr} • يعزز التآزر قبل التطور الأقصى"
            }
            pool.add(InRunUpgrade("weapon_${w.id}", title, behaviorDesc, rarity, "WEP", weapon = w))
        }

        // 5. Eight Rule-Breaking Tactical Protocols (cap 4 per run)
        if (protocolSystem != null && protocolSystem.activeProtocols.size < ProtocolSystem.MAX_PROTOCOLS) {
            for (p in TacticalProtocol.entries) {
                if (!protocolSystem.has(p)) {
                    pool.add(
                        InRunUpgrade(
                            id = p.id,
                            titleAr = "بروتوكول: ${p.nameAr}",
                            descAr = p.descAr,
                            rarity = Rarity.LEGENDARY,
                            iconTag = "PRO",
                            protocol = p
                        )
                    )
                }
            }
        }

        val hasFortune = isRelicEquipped(SpaceRelic.FORTUNE_RING)
        val legWeight = if (hasFortune) 26.0 else 18.0

        val selected = mutableListOf<InRunUpgrade>()
        val candidates = pool.filter { !banishedIds.contains(it.id) }.toMutableList()
        if (candidates.isEmpty() && pool.isNotEmpty()) {
            candidates.addAll(pool)
        }
        while (selected.size < 3 && candidates.isNotEmpty()) {
            val weights = candidates.map {
                when {
                    it.fusionMatch != null -> 190.0
                    it.branchChoice != null -> 150.0
                    it.evolution != null -> 145.0
                    it.protocol != null -> 115.0
                    it.rarity == Rarity.RARE -> 48.0
                    else -> legWeight
                }
            }
            val totalWeight = weights.sum()
            var r = Random.nextDouble() * totalWeight
            var pickedIdx = 0
            for (i in candidates.indices) {
                r -= weights[i]
                if (r <= 0.0) {
                    pickedIdx = i
                    break
                }
            }
            val picked = candidates.removeAt(pickedIdx)
            selected.add(picked)
            if (picked.branchChoice != null && picked.branchWeapon != null && selected.size < 3) {
                val partnerIdx = candidates.indexOfFirst { it.branchWeapon == picked.branchWeapon && it.branchChoice != picked.branchChoice }
                if (partnerIdx >= 0) {
                    selected.add(candidates.removeAt(partnerIdx))
                }
            }
        }

        if (selected.size < 3) {
            val fallbacks = listOf(
                InRunUpgrade("fallback_heal_nova", "نبضة تعافي كاملة", "شفاء +35% صحة فورية ونبضة صد", Rarity.RARE, "HP"),
                InRunUpgrade("fallback_shard_surge", "فائض الشظايا", "+50 ذهب وتقليص تبريد المهارة", Rarity.COMMON, "GLD"),
                InRunUpgrade("fallback_shield_reset", "إعادة شحن الدرع", "استعادة كاملة لدرع الطاقة الواقي", Rarity.RARE, "SHD")
            )
            var fbIdx = 0
            while (selected.size < 3) {
                selected.add(fallbacks[fbIdx % fallbacks.size])
                fbIdx++
            }
        }
        return selected
    }

    fun rollBossChestRewards(
        activeWeaponLevels: Map<MysteryWeapon, Int>,
        multishotCount: Int,
        ownedPassiveLevels: Map<String, Int>,
        evolvedWeapons: Set<WeaponEvolution>
    ): List<InRunUpgrade> {
        val rewards = mutableListOf<InRunUpgrade>()

        // 1. Grant Weapon Evolution if eligible
        for (evo in WeaponEvolution.entries) {
            if (!evolvedWeapons.contains(evo)) {
                val baseLvl = activeWeaponLevels[evo.baseWeapon] ?: 0
                if (baseLvl >= 5 && ownedPassiveLevels.containsKey(evo.requiredPassiveId)) {
                    rewards.add(
                        InRunUpgrade(
                            id = evo.id,
                            titleAr = "تطور: ${evo.nameAr}",
                            descAr = evo.descAr,
                            rarity = Rarity.LEGENDARY,
                            iconTag = "EVO",
                            evolution = evo
                        )
                    )
                    break
                }
            }
        }

        // 2. Otherwise grant +2 levels to an owned weapon (or unlock a new one), plus a guaranteed Legendary upgrade
        if (rewards.isEmpty()) {
            val upgradableOwned = activeWeaponLevels.entries.filter { it.value < 5 }.map { it.key }
            if (upgradableOwned.isNotEmpty()) {
                val w = upgradableOwned.random()
                val cur = activeWeaponLevels[w] ?: 1
                val addLevels = minOf(2, 5 - cur)
                repeat(addLevels) {
                    rewards.add(
                        InRunUpgrade(
                            id = "weapon_${w.id}",
                            titleAr = "${w.nameAr} (+1 م)",
                            descAr = w.descAr,
                            rarity = Rarity.LEGENDARY,
                            iconTag = "WEP",
                            weapon = w
                        )
                    )
                }
            } else if (activeWeaponLevels.size < MAX_ACTIVE_WEAPONS) {
                val lockedOwned = MysteryWeapon.entries.filter { isWeaponUnlocked(it) && !activeWeaponLevels.containsKey(it) }
                if (lockedOwned.isNotEmpty()) {
                    val w = lockedOwned.random()
                    rewards.add(InRunUpgrade("weapon_${w.id}", "تفعيل: ${w.nameAr}", w.descAr, Rarity.LEGENDARY, "WEP", weapon = w))
                }
            }
        }

        if (rewards.size < 2) {
            val draft = rollDraftOptions(activeWeaponLevels, multishotCount, ownedPassiveLevels.keys, evolvedWeapons, emptySet(), ownedPassiveLevels)
            val legOrBest = draft.firstOrNull { it.rarity == Rarity.LEGENDARY } ?: draft.firstOrNull()
            if (legOrBest != null) rewards.add(legOrBest)
        }
        return rewards
    }

    private fun save() {
        val root = JSONObject()
        root.put("gold", gold)
        root.put("voidShards", voidShards)
        root.put("decryptHighScore", decryptHighScore)
        root.put("decW", decryptWidthLevel)
        root.put("decS", decryptSpeedLevel)
        root.put("decM", decryptMagnetLevel)
        root.put("bestWave", bestWave)
        root.put("bestKills", bestKills)
        root.put("bestBossRush", bestBossRushKills)
        root.put("totalRuns", totalRuns)
        root.put("lifetimeKills", totalLifetimeKills)
        root.put("barrelsExploded", totalBarrelsExploded)
        root.put("highestBossDefeated", highestBossDefeated)
        root.put("highestChapterCleared", highestChapterCleared)
        root.put("endlessUnlocked", endlessUnlocked)
        root.put("unmatchedCleared", unmatchedCleared)
        root.put("bastion_highest_wave", bastionHighestWave)
        root.put("performanceMode", performanceMode)
        root.put("hudScale", hudScale.toDouble())
        root.put("selectedChapter", selectedChapter.id)
        root.put("selectedClass", selectedClass.id)
        root.put("selectedDiff", selectedDifficulty.id)
        root.put("selectedSupport", selectedSupport.id)
        root.put("selectedStartWeapon", selectedStartWeapon.id)
        root.put("chassisMigratedV86", chassisMigratedV86)
        root.put("selectedSkin", selectedSkin.id)
        root.put("completedDaily", completedDailyKey)

        val armoryObj = JSONObject()
        for ((k, v) in armoryLevels) armoryObj.put(k, v)
        root.put("armory", armoryObj)

        val weaponsArr = JSONArray()
        for (w in unlockedWeapons) weaponsArr.put(w)
        root.put("weapons", weaponsArr)

        val classArr = JSONArray()
        for (c in unlockedClasses) classArr.put(c)
        root.put("classes", classArr)

        val skinArr = JSONArray()
        for (s in unlockedSkins) skinArr.put(s)
        root.put("skins", skinArr)

        val relicArr = JSONArray()
        for (r in unlockedRelics) relicArr.put(r)
        root.put("relics", relicArr)

        val eqRelicArr = JSONArray()
        for (r in equippedRelics) eqRelicArr.put(r.id)
        root.put("eqRelics", eqRelicArr)

        val achArr = JSONArray()
        for (a in unlockedAchievements) achArr.put(a)
        root.put("achievements", achArr)

        val evoArr = JSONArray()
        for (e in discoveredEvolutions) evoArr.put(e)
        root.put("evos", evoArr)

        val seenArr = JSONArray()
        for (s in seenEnemyTypes) seenArr.put(s)
        root.put("seen_enemy_types", seenArr)
        for (ev in discoveredEvolutions) evoArr.put(ev)
        root.put("discoveredEvos", evoArr)

        val loreArr = JSONArray()
        for (l in unlockedLore) loreArr.put(l)
        root.put("codex_unlocked_lore", loreArr)

        val bestiaryObj = JSONObject()
        for ((k, v) in bestiaryKills) bestiaryObj.put(k, v)
        root.put("bestiary", bestiaryObj)

        val bpObj = JSONObject()
        for ((k, v) in bountyProgress) bpObj.put(k, v)
        root.put("bountyProg", bpObj)

        val bcArr = JSONArray()
        for (b in claimedBounties) bcArr.put(b)
        root.put("claimedBounties", bcArr)

        val mArr = JSONArray()
        for (m in missions) {
            val mo = JSONObject()
            mo.put("type", m.type)
            mo.put("progress", m.progress)
            mo.put("target", m.target)
            mo.put("reward", m.rewardGold)
            mo.put("tier", m.tier)
            mArr.put(mo)
        }
        root.put("missions", mArr)

        prefs.edit().putString(KEY_JSON, root.toString()).apply()
    }

    private fun load() {
        val raw = prefs.getString(KEY_JSON, null) ?: return
        try {
            val root = JSONObject(raw)
            gold = root.optInt("gold", 0)
            voidShards = root.optInt("voidShards", 0)
            decryptHighScore = root.optInt("decryptHighScore", 0)
            decryptWidthLevel = root.optInt("decW", 0)
            decryptSpeedLevel = root.optInt("decS", 0)
            decryptMagnetLevel = root.optInt("decM", 0)
            bestWave = root.optInt("bestWave", 0)
            bestKills = root.optInt("bestKills", 0)
            bestBossRushKills = root.optInt("bestBossRush", 0)
            totalRuns = root.optInt("totalRuns", 0)
            totalLifetimeKills = root.optInt("lifetimeKills", 0)
            totalBarrelsExploded = root.optInt("barrelsExploded", 0)
            highestBossDefeated = root.optInt("highestBossDefeated", 0)
            highestChapterCleared = root.optInt("highestChapterCleared", 0)
            endlessUnlocked = root.optBoolean("endlessUnlocked", false)
            unmatchedCleared = root.optBoolean("unmatchedCleared", false)
            bastionHighestWave = root.optInt("bastion_highest_wave", 0)
            performanceMode = root.optBoolean("performanceMode", false)
            hudScale = root.optDouble("hudScale", 1.0).toFloat().coerceIn(1.0f, 1.30f)
            val chId = root.optString("selectedChapter", GameChapter.SECTOR_BREACH.id)
            selectedChapter = GameChapter.entries.firstOrNull { it.id == chId } ?: GameChapter.SECTOR_BREACH
            completedDailyKey = root.optString("completedDaily", "")

            val selId = root.optString("selectedClass", HeroClass.CYBER_VANGUARD.id)
            selectedClass = HeroClass.entries.firstOrNull { it.id == selId }
                ?: when (selId) {
                    "phantom" -> HeroClass.PHANTOM_STRIKER
                    "valkyrie", "nova" -> HeroClass.MECH_ARTIFICER
                    else -> HeroClass.CYBER_VANGUARD
                }
            val startWepId = root.optString("selectedStartWeapon", "")
            selectedStartWeapon = MysteryWeapon.entries.firstOrNull { it.id == startWepId }
                ?: WeaponRegistry.forClass(selectedClass).firstOrNull()
                ?: MysteryWeapon.PLASMA_BROADSWORD
            chassisMigratedV86 = root.optBoolean("chassisMigratedV86", true)

            val diffId = root.optString("selectedDiff", DifficultyTier.STANDARD.id)
            selectedDifficulty = DifficultyTier.entries.firstOrNull { it.id == diffId }
                ?: when (diffId) {
                    "hard" -> DifficultyTier.VETERAN
                    else -> DifficultyTier.STANDARD
                }

            val skinId = root.optString("selectedSkin", ShipSkin.CORE_CLASSIC.id)
            selectedSkin = ShipSkin.entries.firstOrNull { it.id == skinId } ?: ShipSkin.CORE_CLASSIC
            val supId = root.optString("selectedSupport", TacticalSupportType.AI_PHANTOM.id)
            selectedSupport = TacticalSupportType.entries.firstOrNull { it.id == supId } ?: TacticalSupportType.AI_PHANTOM

            val armoryObj = root.optJSONObject("armory")
            if (armoryObj != null) {
                val keys = armoryObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    armoryLevels[key] = armoryObj.optInt(key, 0)
                }
            }

            val weaponsArr = root.optJSONArray("weapons")
            if (weaponsArr != null) {
                for (i in 0 until weaponsArr.length()) unlockedWeapons.add(weaponsArr.optString(i))
            }

            val classArr = root.optJSONArray("classes")
            if (classArr != null) {
                for (i in 0 until classArr.length()) unlockedClasses.add(classArr.optString(i))
            }

            val skinArr = root.optJSONArray("skins")
            if (skinArr != null) {
                for (i in 0 until skinArr.length()) unlockedSkins.add(skinArr.optString(i))
            }

            val relicArr = root.optJSONArray("relics")
            if (relicArr != null) {
                for (i in 0 until relicArr.length()) unlockedRelics.add(relicArr.optString(i))
            }

            val seenArr = root.optJSONArray("seen_enemy_types")
            if (seenArr != null) {
                for (i in 0 until seenArr.length()) seenEnemyTypes.add(seenArr.optString(i))
            }

            val eqRelicArr = root.optJSONArray("eqRelics")
            if (eqRelicArr != null) {
                equippedRelics.clear()
                for (i in 0 until eqRelicArr.length()) {
                    val rid = eqRelicArr.optString(i)
                    SpaceRelic.entries.firstOrNull { it.id == rid }?.let { equippedRelics.add(it) }
                }
            }

            val achArr = root.optJSONArray("achievements")
            if (achArr != null) {
                for (i in 0 until achArr.length()) unlockedAchievements.add(achArr.optString(i))
            }

            val evoArr = root.optJSONArray("discoveredEvos")
            if (evoArr != null) {
                for (i in 0 until evoArr.length()) discoveredEvolutions.add(evoArr.optString(i))
            }

            val loreArr = root.optJSONArray("codex_unlocked_lore") ?: root.optJSONArray("unlockedLore")
            if (loreArr != null) {
                for (i in 0 until loreArr.length()) unlockedLore.add(loreArr.optString(i))
            }

            val bestiaryObj = root.optJSONObject("bestiary")
            if (bestiaryObj != null) {
                val keys = bestiaryObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    bestiaryKills[key] = bestiaryObj.optInt(key, 0)
                }
            }

            val bpObj = root.optJSONObject("bountyProg")
            if (bpObj != null) {
                val keys = bpObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    bountyProgress[key] = bpObj.optInt(key, 0)
                }
            }

            val bcArr = root.optJSONArray("claimedBounties")
            if (bcArr != null) {
                for (i in 0 until bcArr.length()) claimedBounties.add(bcArr.optString(i))
            }

            val mArr = root.optJSONArray("missions")
            if (mArr != null) {
                missions.clear()
                for (i in 0 until mArr.length()) {
                    val mo = mArr.optJSONObject(i) ?: continue
                    missions.add(
                        QuickMission(
                            mo.optInt("type", i),
                            mo.optInt("progress", 0),
                            mo.optInt("target", 100),
                            mo.optInt("reward", 90),
                            mo.optInt("tier", 0)
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }
    }

    /**
     * Exports current save JSON as a Base64 + CRC32 checksum string ("VC1.<crcHex>.<b64>").
     */
    fun exportSaveCode(): String {
        save()
        val raw = prefs.getString(KEY_JSON, "{}") ?: "{}"
        val bytes = raw.toByteArray(Charsets.UTF_8)
        val crc = java.util.zip.CRC32()
        crc.update(bytes)
        val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        return "VC1.${crc.value.toString(16)}.$b64"
    }

    /**
     * Validates CRC32 checksum and restores save data from a Save Code.
     */
    fun importSaveCode(code: String): Boolean {
        val parts = code.trim().split(".")
        if (parts.size != 3 || parts[0] != "VC1") return false
        return try {
            val expectedCrc = parts[1].toLong(16)
            val bytes = android.util.Base64.decode(parts[2], android.util.Base64.DEFAULT)
            val crc = java.util.zip.CRC32()
            crc.update(bytes)
            if (crc.value != expectedCrc) return false
            val json = String(bytes, Charsets.UTF_8)
            JSONObject(json) // validate JSON structure
            prefs.edit().putString(KEY_JSON, json).commit()
            load()
            true
        } catch (_: Exception) {
            false
        }
    }
}
