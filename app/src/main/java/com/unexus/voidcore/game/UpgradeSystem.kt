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

enum class HeroClass(
    val id: String,
    val nameAr: String,
    val descAr: String,
    val unlockWave: Int,
    val unlockGold: Int,
    val accentColor: Int
) {
    VANGUARD(
        "vanguard",
        "المتوازنة",
        "نواة متوازنة لجميع أساليب القتال",
        0,
        0,
        0xFF06B6D4.toInt()
    ),
    PHANTOM(
        "phantom",
        "الشبح",
        "+30% سرعة • +15% حرجة • اندفاع أسرع 50% • -25% صحة",
        5,
        450,
        0xFF38BDF8.toInt()
    ),
    TITAN(
        "titan",
        "العملاق",
        "+60% صحة • درع إضافي • موجة صدمة عند تلقي الضرر",
        10,
        900,
        0xFFA855F7.toInt()
    )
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

enum class WeaponEvolution(
    val id: String,
    val baseWeapon: MysteryWeapon,
    val requiredPassiveId: String,
    val nameAr: String,
    val descAr: String
) {
    SAWSTORM(
        "evo_sawstorm",
        MysteryWeapon.ORBITING_BLADES,
        "rate_up",
        "عاصفة المنشار",
        "تطور أسطوري: حلقة مستمرة من المناشير الدوارة فائقة السرعة"
    ),
    TESLA_STORM(
        "evo_tesla",
        MysteryWeapon.CHAIN_LIGHTNING,
        "crit_up",
        "عاصفة تسلا",
        "تطور أسطوري: صواعق تشمل الساحة وتصعق الأعداء لحظياً"
    ),
    VOID_LASER(
        "evo_voidlaser",
        MysteryWeapon.PIERCING_RAILGUN,
        "pierce_up",
        "شعاع الفويد",
        "تطور أسطوري: شعاع بلازما عريض يبيد صفوف الأعداء"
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
    val weapon: MysteryWeapon? = null,
    val evolution: WeaponEvolution? = null
)

data class QuickMission(
    val type: Int, // 0=kills, 1=dashes, 2=gold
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

    var selectedClass: HeroClass = HeroClass.VANGUARD
        private set

    private val armoryLevels = mutableMapOf<String, Int>()
    private val unlockedWeapons = mutableSetOf<String>()
    private val unlockedClasses = mutableSetOf(HeroClass.VANGUARD.id)
    val missions = mutableListOf<QuickMission>()

    init {
        load()
        if (missions.isEmpty()) {
            missions.add(QuickMission(0, 0, 100, 90, 0))
            missions.add(QuickMission(1, 0, 10, 75, 0))
            missions.add(QuickMission(2, 0, 500, 110, 0))
        }
    }

    fun getArmoryLevel(upgrade: ArmoryUpgrade): Int = armoryLevels[upgrade.id] ?: 0
    fun isWeaponUnlocked(weapon: MysteryWeapon): Boolean = unlockedWeapons.contains(weapon.id)
    fun isClassUnlocked(hc: HeroClass): Boolean = unlockedClasses.contains(hc.id)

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

    fun recordRunEnd(earnedGold: Int, waveReached: Int, kills: Int): List<MysteryWeapon> {
        gold += earnedGold
        if (waveReached > bestWave) bestWave = waveReached
        if (kills > bestKills) bestKills = kills
        totalRuns++

        for (hc in HeroClass.entries) {
            if (waveReached >= hc.unlockWave) unlockedClasses.add(hc.id)
        }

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
        for (hc in HeroClass.entries) {
            if (waveReached >= hc.unlockWave) unlockedClasses.add(hc.id)
        }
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

    // --- 16+ In-Run Tactical Upgrades + Evolutions + Unlocked Mystery Weapons ---
    fun rollDraftOptions(
        activeWeaponLevels: Map<MysteryWeapon, Int>,
        multishotCount: Int,
        ownedPassives: Set<String> = emptySet(),
        evolvedWeapons: Set<WeaponEvolution> = emptySet()
    ): List<InRunUpgrade> {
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

        // Check Legendary Weapon Evolutions
        for (evo in WeaponEvolution.entries) {
            if (!evolvedWeapons.contains(evo)) {
                val baseLvl = activeWeaponLevels[evo.baseWeapon] ?: 0
                if (baseLvl >= 5 && ownedPassives.contains(evo.requiredPassiveId)) {
                    pool.add(
                        InRunUpgrade(
                            id = evo.id,
                            titleAr = "تطور: ${evo.nameAr}",
                            descAr = evo.descAr,
                            rarity = Rarity.LEGENDARY,
                            iconTag = "👑",
                            evolution = evo
                        )
                    )
                }
            }
        }

        for (w in MysteryWeapon.entries) {
            if (isWeaponUnlocked(w)) {
                val lvl = activeWeaponLevels[w] ?: 0
                if (lvl < 5) {
                    val rarity = if (lvl == 0) Rarity.LEGENDARY else Rarity.RARE
                    val title = if (lvl == 0) "تفعيل: ${w.nameAr}" else "${w.nameAr} (مستوى ${lvl + 1})"
                    pool.add(InRunUpgrade("weapon_${w.id}", title, w.descAr, rarity, "🛸", weapon = w))
                }
            }
        }

        val selected = mutableListOf<InRunUpgrade>()
        val candidates = pool.toMutableList()
        while (selected.size < 3 && candidates.isNotEmpty()) {
            val weights = candidates.map {
                when {
                    it.evolution != null -> 120.0 // Prioritize showing earned evolution
                    it.rarity == Rarity.COMMON -> 60.0
                    it.rarity == Rarity.RARE -> 30.0
                    else -> 14.0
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
        root.put("selectedClass", selectedClass.id)

        val armoryObj = JSONObject()
        for ((k, v) in armoryLevels) armoryObj.put(k, v)
        root.put("armory", armoryObj)

        val weaponsArr = JSONArray()
        for (w in unlockedWeapons) weaponsArr.put(w)
        root.put("weapons", weaponsArr)

        val classArr = JSONArray()
        for (c in unlockedClasses) classArr.put(c)
        root.put("classes", classArr)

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
            bestWave = root.optInt("bestWave", 0)
            bestKills = root.optInt("bestKills", 0)
            totalRuns = root.optInt("totalRuns", 0)

            val selId = root.optString("selectedClass", HeroClass.VANGUARD.id)
            selectedClass = HeroClass.entries.firstOrNull { it.id == selId } ?: HeroClass.VANGUARD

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
}
