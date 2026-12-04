package com.unexus.voidcore.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

enum class Rarity(val titleAr: String, val color: Int) {
    COMMON("عادي", 0xFF06B6D4.toInt()),
    RARE("نادر", 0xFFA855F7.toInt()),
    LEGENDARY("أسطوري", 0xFFF59E0B.toInt())
}

enum class MysteryWeapon(
    val id: String,
    val nameAr: String,
    val descAr: String,
    val unlockWave: Int,
    val unlockGold: Int,
    val color: Int
) {
    ORBITING_BLADES(
        "blades",
        "الشفرات المدارية",
        "شفرات طاقة تدور حول النواة وتقطع الأعداء",
        2,
        250,
        0xFF06B6D4.toInt()
    ),
    CHAIN_LIGHTNING(
        "lightning",
        "البرق المتسلسل",
        "صاعقة تقفز بين عدة أعداء متقاربين",
        4,
        600,
        0xFF38BDF8.toInt()
    ),
    NOVA_PULSE(
        "nova",
        "موجة الصدمة",
        "انفجار دوري يدفع الأعداء ويلحق ضرراً واسعاً",
        6,
        1100,
        0xFFA855F7.toInt()
    ),
    PIERCING_RAILGUN(
        "railgun",
        "المدفع المخترق",
        "شعاع فائق السرعة يخترق كل الأعداء في مساره",
        8,
        1800,
        0xFFF59E0B.toInt()
    ),
    HOMING_MISSILES(
        "missiles",
        "صواريخ التتبع",
        "صواريخ ذكية تلاحق أخطر الأهداف وتنفجر",
        10,
        2600,
        0xFFEF4444.toInt()
    ),
    PLASMA_AURA(
        "aura",
        "هالة البلازما",
        "حقل حراري مستمر يحرق كل من يقترب منك",
        12,
        3600,
        0xFF10B981.toInt()
    )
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
    BASE_DAMAGE("dmg", "الضرر الأساسي", "+10% ضرر لكل مستوى", 10, 40, 1.48, "+10%"),
    FIRE_RATE("rate", "سرعة الإطلاق", "+8% سرعة إطلاق لكل مستوى", 10, 45, 1.48, "+8%"),
    MAX_HP("hp", "الصحة القصوى", "+20 صحة قصوى لكل مستوى", 10, 35, 1.42, "+20"),
    ARMOR("armor", "الدرع الواقي", "+1.5 تقليل ضرر لكل ضربة", 8, 55, 1.52, "+1.5"),
    MOVE_SPEED("speed", "سرعة الحركة", "+6% سرعة حركة لكل مستوى", 8, 40, 1.45, "+6%"),
    MAGNET("magnet", "مدى المغناطيس", "+22% مدى جذب الجواهر", 8, 30, 1.40, "+22%"),
    CRIT_CHANCE("crit_c", "نسبة الحرجة", "+4% فرصة ضربة حرجة", 8, 60, 1.50, "+4%"),
    CRIT_MULT("crit_m", "مضاعف الحرجة", "+20% ضرر الضربة الحرجة", 8, 65, 1.50, "+20%"),
    GOLD_MULT("gold_m", "مضاعف الذهب", "+15% ذهب من كل جولة", 8, 70, 1.55, "+15%"),
    XP_MULT("xp_m", "مضاعف الخبرة", "+12% خبرة مكتسبة", 8, 50, 1.46, "+12%"),
    START_LEVEL("start_lvl", "مستوى البداية", "ابدأ الجولة ببطاقة ترقية إضافية", 3, 180, 2.20, "+1 مستوى"),
    SECOND_CHANCE("revive", "فرصة ثانية", "إنعاش تلقائي مرة واحدة في الجولة", 1, 600, 1.0, "إنعاش 1x");

    fun costForNext(currentLevel: Int): Int {
        if (currentLevel >= maxLevel) return Int.MAX_VALUE
        return (baseCost * growth.pow(currentLevel.toDouble())).roundToInt()
    }
}

data class InRunUpgrade(
    val id: String,
    val titleAr: String,
    val descAr: String,
    val rarity: Rarity,
    val iconTag: String,
    val weapon: MysteryWeapon? = null
)

class UpgradeSystem(context: Context) {

    companion object {
        private const val PREFS_NAME = "void_core_save_v1"
        private const val KEY_JSON = "save_json"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var gold: Int = 0
        private set
    var bestWave: Int = 0
        private set
    var bestKills: Int = 0
        private set
    var totalRuns: Int = 0
        private set

    private val armoryLevels = mutableMapOf<String, Int>()
    private val unlockedWeapons = mutableSetOf<String>()

    init {
        load()
    }

    fun getArmoryLevel(upgrade: ArmoryUpgrade): Int = armoryLevels[upgrade.id] ?: 0

    fun isWeaponUnlocked(weapon: MysteryWeapon): Boolean = unlockedWeapons.contains(weapon.id)

    fun buyArmoryUpgrade(upgrade: ArmoryUpgrade): Boolean {
        val cur = getArmoryLevel(upgrade)
        if (cur >= upgrade.maxLevel) return false
        val cost = upgrade.costForNext(cur)
        if (gold < cost) return false
        gold -= cost
        armoryLevels[upgrade.id] = cur + 1
        save()
        return true
    }

    fun buyWeaponUnlock(weapon: MysteryWeapon): Boolean {
        if (isWeaponUnlocked(weapon)) return false
        if (gold < weapon.unlockGold) return false
        gold -= weapon.unlockGold
        unlockedWeapons.add(weapon.id)
        save()
        return true
    }

    fun recordRunEnd(earnedGold: Int, waveReached: Int, kills: Int): List<MysteryWeapon> {
        gold += earnedGold
        if (waveReached > bestWave) bestWave = waveReached
        if (kills > bestKills) bestKills = kills
        totalRuns++

        val newlyUnlocked = mutableListOf<MysteryWeapon>()
        for (w in MysteryWeapon.entries) {
            if (!unlockedWeapons.contains(w.id) && waveReached >= w.unlockWave) {
                unlockedWeapons.add(w.id)
                newlyUnlocked.add(w)
            }
        }
        save()
        return newlyUnlocked
    }

    fun checkWaveUnlock(waveReached: Int): List<MysteryWeapon> {
        val newlyUnlocked = mutableListOf<MysteryWeapon>()
        for (w in MysteryWeapon.entries) {
            if (!unlockedWeapons.contains(w.id) && waveReached >= w.unlockWave) {
                unlockedWeapons.add(w.id)
                newlyUnlocked.add(w)
            }
        }
        if (newlyUnlocked.isNotEmpty()) save()
        return newlyUnlocked
    }

    // --- Stat Helpers for Run Start ---
    fun damageMultiplier(): Float = 1f + getArmoryLevel(ArmoryUpgrade.BASE_DAMAGE) * 0.10f
    fun fireRateMultiplier(): Float = 1f + getArmoryLevel(ArmoryUpgrade.FIRE_RATE) * 0.08f
    fun bonusMaxHp(): Float = getArmoryLevel(ArmoryUpgrade.MAX_HP) * 20f
    fun armorReduction(): Float = getArmoryLevel(ArmoryUpgrade.ARMOR) * 1.5f
    fun moveSpeedMultiplier(): Float = 1f + getArmoryLevel(ArmoryUpgrade.MOVE_SPEED) * 0.06f
    fun magnetMultiplier(): Float = 1f + getArmoryLevel(ArmoryUpgrade.MAGNET) * 0.22f
    fun bonusCritChance(): Float = getArmoryLevel(ArmoryUpgrade.CRIT_CHANCE) * 0.04f
    fun bonusCritMultiplier(): Float = getArmoryLevel(ArmoryUpgrade.CRIT_MULT) * 0.20f
    fun goldMultiplier(): Float = 1f + getArmoryLevel(ArmoryUpgrade.GOLD_MULT) * 0.15f
    fun xpMultiplier(): Float = 1f + getArmoryLevel(ArmoryUpgrade.XP_MULT) * 0.12f
    fun startingBonusLevels(): Int = getArmoryLevel(ArmoryUpgrade.START_LEVEL)
    fun hasSecondChance(): Boolean = getArmoryLevel(ArmoryUpgrade.SECOND_CHANCE) > 0

    // --- 16+ In-Run Tactical Upgrades + Unlocked Mystery Weapons ---
    fun rollDraftOptions(activeWeaponLevels: Map<MysteryWeapon, Int>, multishotCount: Int): List<InRunUpgrade> {
        val pool = mutableListOf(
            InRunUpgrade("dmg_up", "+25% ضرر", "يزيد ضرر جميع طلقاتك بنسبة 25%", Rarity.COMMON, "⚔️"),
            InRunUpgrade("rate_up", "+20% سرعة إطلاق", "إطلاق نار أسرع ضد موجات الأعداء", Rarity.COMMON, "⚡"),
            InRunUpgrade("crit_up", "ضربة حرجة +12%", "يرفع فرصة الضربة الحرجة ومضاعفها", Rarity.COMMON, "💥"),
            InRunUpgrade("magnet_up", "مغناطيس أوسع", "يجذب جواهر الخبرة والذهب من مسافة أبعد", Rarity.COMMON, "🧲"),
            InRunUpgrade("speed_up", "سرعة حركة +15%", "مناورة أسرع لتفادي القناصين والمندفعين", Rarity.COMMON, "💨"),
            InRunUpgrade("hp_up", "صحة قصوى +35", "يزيد الحد الأقصى للصحة ويشفيك فوراً", Rarity.COMMON, "❤️"),
            InRunUpgrade("proj_speed", "سرعة مقذوفات +30%", "طلقات أسرع تصيب الأهداف الهاربة", Rarity.COMMON, "🏹"),

            InRunUpgrade("pierce_up", "اختراق +1", "الطلقات تخترق عدواً إضافياً", Rarity.RARE, "🔱"),
            InRunUpgrade("ricochet_up", "ارتداد الرصاص", "ترتد الطلقات نحو عدو قريب عند الإصابة", Rarity.RARE, "🔁"),
            InRunUpgrade("shield_regen", "درع طاقة متجدد", "درع يمتص ضربة كاملة ويتجدد كل 12 ثانية", Rarity.RARE, "🛡️"),
            InRunUpgrade("frost_shot", "تجميد الأعداء", "الطلقات تبطئ الأعداء بنسبة 35% لثانيتين", Rarity.RARE, "❄️"),
            InRunUpgrade("gold_rush", "حمى الذهب +25%", "يزيد الذهب المتساقط ويستدعي موجة عملات", Rarity.RARE, "🪙"),

            InRunUpgrade("lifesteal", "سرقة حياة", "فرصة شفاء 4 نقاط صحة عند قتل الأعداء", Rarity.LEGENDARY, "🩸"),
            InRunUpgrade("corpse_boom", "انفجار القتل", "الأعداء ينفجرون ويلحقون ضرراً حولهم عند الموت", Rarity.LEGENDARY, "💣"),
            InRunUpgrade("overclock", "تجاوز الحد الأقصى", "+35% سرعة إطلاق و+20% ضرر دفعة واحدة", Rarity.LEGENDARY, "🔥")
        )

        if (multishotCount == 1) {
            pool.add(InRunUpgrade("multishot", "طلقة مزدوجة", "أطلق مقذوفين في كل مرة", Rarity.RARE, "✨"))
        } else if (multishotCount == 2) {
            pool.add(InRunUpgrade("multishot", "طلقة ثلاثية", "أطلق 3 مقذوفات بمروحة قاتلة", Rarity.LEGENDARY, "🌟"))
        } else if (multishotCount < 5) {
            pool.add(InRunUpgrade("multishot", "وابل متعدد +1", "إضافة مقذوف جديد لكل طلقة", Rarity.LEGENDARY, "🌟"))
        }

        for (w in MysteryWeapon.entries) {
            if (isWeaponUnlocked(w)) {
                val lvl = activeWeaponLevels[w] ?: 0
                if (lvl < 5) {
                    val rarity = if (lvl == 0) Rarity.LEGENDARY else Rarity.RARE
                    val title = if (lvl == 0) "تفعيل: ${w.nameAr}" else "${w.nameAr} (مستوى ${lvl + 1})"
                    pool.add(InRunUpgrade("weapon_${w.id}", title, w.descAr, rarity, "🛸", w))
                }
            }
        }

        // Weighted selection favoring variety
        val selected = mutableListOf<InRunUpgrade>()
        val candidates = pool.toMutableList()
        while (selected.size < 3 && candidates.isNotEmpty()) {
            val weights = candidates.map {
                when (it.rarity) {
                    Rarity.COMMON -> 60.0
                    Rarity.RARE -> 30.0
                    Rarity.LEGENDARY -> 14.0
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
            selected.add(candidates.removeAt(pickedIdx))
        }
        return selected
    }

    private fun save() {
        val root = JSONObject()
        root.put("gold", gold)
        root.put("bestWave", bestWave)
        root.put("bestKills", bestKills)
        root.put("totalRuns", totalRuns)

        val armoryObj = JSONObject()
        for ((k, v) in armoryLevels) {
            armoryObj.put(k, v)
        }
        root.put("armory", armoryObj)

        val weaponsArr = JSONArray()
        for (w in unlockedWeapons) {
            weaponsArr.put(w)
        }
        root.put("weapons", weaponsArr)

        prefs.edit().putString(KEY_JSON, root.toString()).apply()
    }

    private fun load() {
        val raw = prefs.getString(KEY_JSON, null) ?: return
        try {
            val root = JSONObject(raw)
            gold = root.optInt("gold", 0)
            bestWave = root.optInt("bestWave", 0)
            bestKills = root.optInt("bestKills", 0)
            totalRuns = root.optInt("totalRuns", 0)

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
                for (i in 0 until weaponsArr.length()) {
                    unlockedWeapons.add(weaponsArr.optString(i))
                }
            }
        } catch (_: Exception) {
            // Fallback to clean defaults if corrupted
        }
    }
}
