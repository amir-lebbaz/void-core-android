package com.unexus.voidcore.game

enum class CoreShiftAffinity(
    val id: String,
    val nameAr: String,
    val tickerAr: String,
    val skillDescAr: String,
    val color: Int
) {
    STORM("storm", "بروتوكول العاصفة", "تحول النواة: بروتوكول العاصفة", "صدمة برق متسلسلة تصعق القريبين", 0xFF00E5FF.toInt()),
    VOID("void", "بروتوكول الفراغ", "تحول النواة: بروتوكول الفراغ", "نبضة جاذبية تذيب الدروع وتجذب الأعداء", 0xFFC832FF.toInt()),
    BALLISTIC("ballistic", "بروتوكول الوابل", "تحول النواة: بروتوكول الوابل", "قفل صاروخي فوري على الأهداف الحرجة", 0xFFFACC15.toInt()),
    PHANTOM("phantom", "بروتوكول الطيف", "تحول النواة: بروتوكول الطيف", "وميض قاطع يمحو الطلقات الحمراء", 0xFF00FF9C.toInt())
}

enum class WeaponBranchChoice {
    BRANCH_A,
    BRANCH_B
}

data class WeaponBranchSpec(
    val weapon: MysteryWeapon,
    val branchANameAr: String,
    val branchADescAr: String,
    val branchBNameAr: String,
    val branchBDescAr: String
)

object WeaponBranchCatalog {
    fun specFor(w: MysteryWeapon): WeaponBranchSpec = when (w) {
        MysteryWeapon.ARC_STORM, MysteryWeapon.CHRONO_ARC_STORM -> WeaponBranchSpec(
            w,
            "سوط الفولت الدوار", "يحول البرق إلى سوط كهربائي كاسح قريب المدى",
            "سياج تسلا الأرضي", "يزرع أبراج صعق متصلة بشبكة كهربائية حية"
        )
        MysteryWeapon.SWARM_MISSILES, MysteryWeapon.STRIKER_SWARM_MISSILES -> WeaponBranchSpec(
            w,
            "المسح المداري العمودي", "يحول الصواريخ إلى أشعة ليزر سماوية عمودية",
            "عنقود الجاذبية", "يسحب الأعداء للداخل قبل تفجيرهم عنقودياً"
        )
        MysteryWeapon.PLASMA_TORRENT, MysteryWeapon.VOIDFIRE_TORRENT -> WeaponBranchSpec(
            w,
            "أثر نار الفراغ", "يترك مناطق لهب سماوي-بنفسجي تحرق العابرين",
            "رمح السوبرنوفا", "يضغط اللهب في رمح فائق السرعة يخترق الصفوف"
        )
        MysteryWeapon.AEGIS_ORBITALS -> WeaponBranchSpec(
            w,
            "حصن الصد العاكس", "يعكس الطلقات الحمراء نحو الأعداء بلون سماوي",
            "نوفا المدارات", "تتوسع الدروع دورياً لسحق المحيطين"
        )
        MysteryWeapon.SINGULARITY_ORB -> WeaponBranchSpec(
            w,
            "انهيار الثقب الأسود", "يسحق الأعداء في بؤرة واحدة بانفجار مضاعف",
            "أقمار الجاذبية", "تنشطر الكرة إلى 3 ثقوب دوارة تلاحق الأعداء"
        )
        MysteryWeapon.RAIL_SNIPER -> WeaponBranchSpec(
            w,
            "قناص الاختراق الفائق", "شعاع عريض بحرجة مضمونة يخترق كل خط النار",
            "علامة الإعدام", "يوسم الهدف الحرج ليتلقى +40% ضرر من كل الأسلحة"
        )
        MysteryWeapon.AUTO_TURRET -> WeaponBranchSpec(
            w,
            "شبكة الأبراج المترابطة", "تربط الأبراج بشعاع قاطع يحرق العابرين",
            "برج المدفع الثقيل", "طلقات متفجرة ثقيلة تدفع الأعداء للخلف"
        )
        MysteryWeapon.CHRONO_BLADE -> WeaponBranchSpec(
            w,
            "شق المفارقة", "موجة سيف مزدوجة تجمد الأعداء 50%",
            "أصداء النصل", "يستدعي 3 أنصال طيفية تقطع من الخلف"
        )
        MysteryWeapon.BLOOD_SCYTHE -> WeaponBranchSpec(
            w,
            "دوامة المناجل", "تدور المناجل في مدار متسع دون توقف",
            "حصاد الأرواح", "يولد شظايا أثيرية متفجرة مع كل إصابة"
        )
        else -> {
            val aff = WeaponFusionSystem.affinityForWeapon(w)
            when (aff) {
                CoreShiftAffinity.STORM -> WeaponBranchSpec(
                    w, "تفريغ متسلسل", "يقفز البرق إلى 3 أهداف إضافية مع صعق قصير",
                    "نواة الرنين", "ينفجر الهدف المصعوق بنبضة كهربائية واسعة"
                )
                CoreShiftAffinity.VOID -> WeaponBranchSpec(
                    w, "ذوبان الدروع", "يضيف حرق فراغ يرفع الضرر الوارد +25%",
                    "انفجار الصدع", "يفتح صدعاً مصغراً عند الإصابة الثالثة"
                )
                CoreShiftAffinity.BALLISTIC -> WeaponBranchSpec(
                    w, "ارتداد شظايا", "تنشطر الطلقات عند الاصطدام إلى 3 شظايا",
                    "قصف عنقودي", "موجة صدمة دافعة تخرق دروع المقدمة"
                )
                CoreShiftAffinity.PHANTOM -> WeaponBranchSpec(
                    w, "نسخة الصدى", "يكرر 45% من الضربة بظل طيفي متأخر",
                    "اختراق الأثير", "يخترق كل الأعداء بفرصة ضربة حرجة +25%"
                )
            }
        }
    }
}

enum class WeaponFusion(
    val id: String,
    val nameAr: String,
    val descAr: String,
    val affinity: CoreShiftAffinity,
    val color: Int
) {
    MAGNETAR_TEMPEST(
        "fus_magnetar", "عاصفة المغناطيس النجمي",
        "دمج البلازما والبرق: مخروط متأين يذيب الدروع ويصعق الأعداء",
        CoreShiftAffinity.VOID, 0xFF00E5FF.toInt()
    ),
    CRYO_CLUSTER_BARRAGE(
        "fus_cryo_cluster", "وابل العنقود الجليدي",
        "دمج الصواريخ والصقيع: صواريخ تجذب الأعداء ثم تنفجر بحلقات تجميد",
        CoreShiftAffinity.BALLISTIC, 0xFF38BDF8.toInt()
    ),
    TESLA_CHAKRAM(
        "fus_tesla_chakram", "شاكرام تسلا المترابط",
        "دمج البرق والشفرات: أقراص طاقة مترابطة بأشعة برق قاطعة",
        CoreShiftAffinity.STORM, 0xFF818CF8.toInt()
    ),
    NOVA_BREACHER(
        "fus_nova_breacher", "كاسر السوبرنوفا",
        "دمج البلازما والانفجار: موجة صدمة زرقاء تفجر الأهداف المشتعلة",
        CoreShiftAffinity.VOID, 0xFFC832FF.toInt()
    ),
    ORBITAL_HYPER_STRIKE(
        "fus_orbital_strike", "الضربة المدارية الفائقة",
        "دمج الصواريخ والقناص: وسم الأهداف وإطلاق أشعة ليزر عمودية متزامنة",
        CoreShiftAffinity.BALLISTIC, 0xFFFACC15.toInt()
    ),
    PRISM_SATELLITE_ARRAY(
        "fus_prism_array", "مصفوفة الأقمار المنشورية",
        "دمج الدرون والفراغ: 3 أقمار تشكل مثلث ليزر دوار يقطع الساحة",
        CoreShiftAffinity.PHANTOM, 0xFF00FF9C.toInt()
    );

    fun toEvolutionCatalogId(): String = when (this) {
        MAGNETAR_TEMPEST -> "EV13_MAGNETAR_TEMPEST"
        CRYO_CLUSTER_BARRAGE -> "EV10_CRYO_CLUSTER_BARRAGE"
        TESLA_CHAKRAM -> "EV04_TESLA_CHAKRAM"
        NOVA_BREACHER -> "EV01_NOVA_BREACHER"
        ORBITAL_HYPER_STRIKE -> "EV19_ORBITAL_HYPER_STRIKE"
        PRISM_SATELLITE_ARRAY -> "EV16_PRISM_SATELLITE_ARRAY"
    }
}

data class FusionRecipeMatch(
    val fusion: WeaponFusion,
    val sourceA: MysteryWeapon,
    val sourceB: MysteryWeapon
)

class WeaponFusionSystem {

    companion object {
        const val MAX_ACTIVE_SLOTS = 5
        const val FUSION_MIN_WEAPON_LEVEL = 3
        const val CORE_SHIFT_THRESHOLD = 2

        fun affinityForWeapon(w: MysteryWeapon): CoreShiftAffinity = when (w) {
            MysteryWeapon.ARC_STORM, MysteryWeapon.CHRONO_ARC_STORM,
            MysteryWeapon.CHAIN_LIGHTNING, MysteryWeapon.TESLA_COIL,
            MysteryWeapon.AEGIS_ORBITALS -> CoreShiftAffinity.STORM

            MysteryWeapon.PLASMA_TORRENT, MysteryWeapon.VOIDFIRE_TORRENT,
            MysteryWeapon.NOVA_STAFF, MysteryWeapon.SINGULARITY_ORB,
            MysteryWeapon.HEMORRHAGE_NOVA, MysteryWeapon.CRIMSON_CHAINS -> CoreShiftAffinity.VOID

            MysteryWeapon.SWARM_MISSILES, MysteryWeapon.STRIKER_SWARM_MISSILES,
            MysteryWeapon.MICRO_MISSILES, MysteryWeapon.ARCANE_MISSILES,
            MysteryWeapon.KINETIC_SHOTGUN, MysteryWeapon.CLUSTER_GRENADES,
            MysteryWeapon.SEISMIC_HAMMER, MysteryWeapon.RAIL_SNIPER,
            MysteryWeapon.ION_LANCE, MysteryWeapon.AUTO_TURRET -> CoreShiftAffinity.BALLISTIC

            else -> CoreShiftAffinity.PHANTOM
        }

        private fun matchesPlasma(w: MysteryWeapon): Boolean =
            w == MysteryWeapon.PLASMA_TORRENT || w == MysteryWeapon.VOIDFIRE_TORRENT || w == MysteryWeapon.NOVA_STAFF

        private fun matchesArc(w: MysteryWeapon): Boolean =
            w == MysteryWeapon.ARC_STORM || w == MysteryWeapon.CHRONO_ARC_STORM || w == MysteryWeapon.CHAIN_LIGHTNING || w == MysteryWeapon.TESLA_COIL

        private fun matchesSwarm(w: MysteryWeapon): Boolean =
            w == MysteryWeapon.SWARM_MISSILES || w == MysteryWeapon.STRIKER_SWARM_MISSILES || w == MysteryWeapon.MICRO_MISSILES || w == MysteryWeapon.ARCANE_MISSILES

        private fun matchesCryoPartner(w: MysteryWeapon): Boolean =
            w == MysteryWeapon.FROST_SPIRE || w == MysteryWeapon.STASIS_ORB || w == MysteryWeapon.KINETIC_SHOTGUN || w == MysteryWeapon.SEISMIC_HAMMER

        private fun matchesBladePartner(w: MysteryWeapon): Boolean =
            w == MysteryWeapon.AEGIS_ORBITALS || w == MysteryWeapon.SOUL_SAW || w == MysteryWeapon.BLOOD_SCYTHE || w == MysteryWeapon.RIFT_PENDULUM || w == MysteryWeapon.CHRONO_BLADE

        private fun matchesBurstPartner(w: MysteryWeapon): Boolean =
            w == MysteryWeapon.KINETIC_SHOTGUN || w == MysteryWeapon.CLUSTER_GRENADES || w == MysteryWeapon.HEMORRHAGE_NOVA || w == MysteryWeapon.ECHO_PULSE

        private fun matchesSniperPartner(w: MysteryWeapon): Boolean =
            w == MysteryWeapon.RAIL_SNIPER || w == MysteryWeapon.ION_LANCE || w == MysteryWeapon.TEMPORAL_LANCE || w == MysteryWeapon.SANGUINE_DARTS

        private fun matchesDrone(w: MysteryWeapon): Boolean =
            w == MysteryWeapon.AUTO_TURRET || w == MysteryWeapon.LASER_DRONE

        private fun matchesVoidBladePartner(w: MysteryWeapon): Boolean =
            w == MysteryWeapon.SINGULARITY_ORB || w == MysteryWeapon.PLASMA_BROADSWORD || w == MysteryWeapon.CRIMSON_CHAINS ||
                w == MysteryWeapon.TWIN_DAGGERS || w == MysteryWeapon.SHURIKEN_FAN || w == MysteryWeapon.SHADOW_KUNAI || w == MysteryWeapon.RAZOR_WHIP
    }

    val activeFusions = mutableSetOf<WeaponFusion>()
    val branchSelections = mutableMapOf<MysteryWeapon, WeaponBranchChoice>()
    val affinityScores = IntArray(CoreShiftAffinity.entries.size)
    var activeCoreShift: CoreShiftAffinity? = null
        internal set

    val dominantAffinity: CoreShiftAffinity
        get() = activeCoreShift ?: CoreShiftAffinity.STORM

    fun applyFusion(m: FusionRecipeMatch, activeWeaponLevels: MutableMap<MysteryWeapon, Int>) {
        activeWeaponLevels.remove(m.sourceA)
        activeWeaponLevels.remove(m.sourceB)
        activeFusions.add(m.fusion)
        recordAffinity(m.fusion.affinity)
    }

    fun reset() {
        activeFusions.clear()
        branchSelections.clear()
        for (i in affinityScores.indices) affinityScores[i] = 0
        activeCoreShift = null
    }

    fun occupiedSlotCount(activeWeaponLevels: Map<MysteryWeapon, Int>): Int {
        return activeWeaponLevels.size + activeFusions.size
    }

    fun recordAffinity(aff: CoreShiftAffinity): CoreShiftAffinity? {
        affinityScores[aff.ordinal]++
        var bestIdx = 0
        for (i in 1 until affinityScores.size) {
            if (affinityScores[i] > affinityScores[bestIdx]) bestIdx = i
        }
        val bestAff = CoreShiftAffinity.entries[bestIdx]
        if (affinityScores[bestIdx] >= CORE_SHIFT_THRESHOLD && activeCoreShift != bestAff) {
            activeCoreShift = bestAff
            return bestAff
        }
        return null
    }

    fun selectBranch(weapon: MysteryWeapon, choice: WeaponBranchChoice) {
        branchSelections[weapon] = choice
    }

    fun findEligibleFusions(activeWeaponLevels: Map<MysteryWeapon, Int>): List<FusionRecipeMatch> {
        val ready = mutableListOf<MysteryWeapon>()
        for ((w, lvl) in activeWeaponLevels) {
            if (lvl >= FUSION_MIN_WEAPON_LEVEL) ready.add(w)
        }
        if (ready.size < 2) return emptyList()

        val matches = mutableListOf<FusionRecipeMatch>()
        for (f in WeaponFusion.entries) {
            if (activeFusions.contains(f)) continue
            val pair = findPairFor(f, ready)
            if (pair != null) matches.add(pair)
        }
        return matches
    }

    private fun findPairFor(fusion: WeaponFusion, ready: List<MysteryWeapon>): FusionRecipeMatch? {
        for (i in ready.indices) {
            val a = ready[i]
            for (j in i + 1 until ready.size) {
                val b = ready[j]
                val ok = when (fusion) {
                    WeaponFusion.MAGNETAR_TEMPEST -> (matchesPlasma(a) && matchesArc(b)) || (matchesPlasma(b) && matchesArc(a))
                    WeaponFusion.CRYO_CLUSTER_BARRAGE -> (matchesSwarm(a) && matchesCryoPartner(b)) || (matchesSwarm(b) && matchesCryoPartner(a))
                    WeaponFusion.TESLA_CHAKRAM -> (matchesArc(a) && matchesBladePartner(b)) || (matchesArc(b) && matchesBladePartner(a))
                    WeaponFusion.NOVA_BREACHER -> (matchesPlasma(a) && matchesBurstPartner(b)) || (matchesPlasma(b) && matchesBurstPartner(a))
                    WeaponFusion.ORBITAL_HYPER_STRIKE -> (matchesSwarm(a) && matchesSniperPartner(b)) || (matchesSwarm(b) && matchesSniperPartner(a))
                    WeaponFusion.PRISM_SATELLITE_ARRAY -> (matchesDrone(a) && matchesVoidBladePartner(b)) || (matchesDrone(b) && matchesVoidBladePartner(a))
                }
                if (ok) return FusionRecipeMatch(fusion, a, b)
            }
        }
        return null
    }

    /**
     * Merges 2 compatible weapons into 1 Hybrid Fusion and immediately frees 1 active slot.
     */
    fun executeFusion(
        match: FusionRecipeMatch,
        activeWeaponLevels: MutableMap<MysteryWeapon, Int>
    ): Boolean {
        if (activeFusions.contains(match.fusion)) return false
        if (!activeWeaponLevels.containsKey(match.sourceA) || !activeWeaponLevels.containsKey(match.sourceB)) return false
        activeWeaponLevels.remove(match.sourceA)
        activeWeaponLevels.remove(match.sourceB)
        activeFusions.add(match.fusion)
        recordAffinity(match.fusion.affinity)
        return true
    }
}
