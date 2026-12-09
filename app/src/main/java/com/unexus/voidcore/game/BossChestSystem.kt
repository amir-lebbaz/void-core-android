package com.unexus.voidcore.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Phase 2 Zero-GC Boss Chest System.
 * Fixes out-of-bounds spawns, duplicate spawns/opens, uncollected wave-transition losses,
 * Kill-Cam/modal overlaps, and Co-op sync, while delivering 5 varied tactical rewards.
 */
class BossChestSystem {

    companion object {
        const val MAX_CHESTS = 4
        const val ARENA_MIN_BOUND = -1200f
        const val ARENA_MAX_BOUND = 1200f
        const val SAFE_MARGIN = 90f
        const val MAGNET_RADIUS = 165f
        const val MAGNET_SPEED = 440f
        const val PICKUP_EXTRA_RADIUS = 36f
    }

    class ChestSlot(
        var active: Boolean = false,
        var x: Float = 0f,
        var y: Float = 0f,
        var pulsePhase: Float = 0f,
        var opened: Boolean = false,
        var magnetizing: Boolean = false,
        var bossId: Int = 0
    )

    enum class BossChestRewardKind(
        val id: String,
        val titleAr: String,
        val accentColor: Int,
        val iconKind: VectorIconKind
    ) {
        CATALYST_FUSION("catalyst_fusion", "محفز الدمج الفوري", 0xFF00E5FF.toInt(), VectorIconKind.CHEST_FUSION),
        PROTOTYPE_ARSENAL("prototype_arsenal", "سلاح تجريبي فائق", 0xFF38BDF8.toInt(), VectorIconKind.CHEST_ARSENAL),
        APEX_PROTOCOL_VAULT("apex_protocol_vault", "بروتوكول الزعيم الخارق", 0xFFC832FF.toInt(), VectorIconKind.CHEST_PROTOCOL),
        JACKPOT_CACHE("jackpot_cache", "صندوق الغنائم المزدوج", 0xFF00FF9C.toInt(), VectorIconKind.CHEST_JACKPOT),
        CORE_OVERDRIVE_SURGE("core_overdrive_surge", "توسيع النواة التكتيكية", 0xFFFACC15.toInt(), VectorIconKind.CHEST_OVERDRIVE)
    }

    data class BossChestRewardOption(
        val kind: BossChestRewardKind,
        val titleAr: String,
        val descAr: String,
        val badgeAr: String,
        val accentColor: Int,
        val iconKind: VectorIconKind,
        val weaponDef: WeaponDef? = null,
        val skillDef: SkillDef? = null,
        val evolutionDef: EvolutionDef? = null,
        val protocol: TacticalProtocol? = null,
        val fusionMatch: FusionRecipeMatch? = null,
        val bonusShards: Int = 0
    )

    val slots = Array(MAX_CHESTS) { ChestSlot() }
    var pendingDeferredOpen: Boolean = false
        private set

    fun reset() {
        for (i in slots.indices) {
            slots[i].active = false
            slots[i].opened = false
            slots[i].magnetizing = false
            slots[i].bossId = 0
        }
        pendingDeferredOpen = false
    }

    fun activeChestCount(): Int {
        var c = 0
        for (i in slots.indices) {
            if (slots[i].active && !slots[i].opened) c++
        }
        return c
    }

    /**
     * Spawns a Boss Chest strictly inside [ARENA_MIN_BOUND + 90f .. ARENA_MAX_BOUND - 90f]
     * with single-spawn anti-duplicate guard.
     */
    fun spawnChest(rawX: Float, rawY: Float, boss: Enemy): Boolean {
        if (boss.chestSpawned) return false
        boss.chestSpawned = true
        val safeX = rawX.coerceIn(ARENA_MIN_BOUND + SAFE_MARGIN, ARENA_MAX_BOUND - SAFE_MARGIN)
        val safeY = rawY.coerceIn(ARENA_MIN_BOUND + SAFE_MARGIN, ARENA_MAX_BOUND - SAFE_MARGIN)
        for (i in slots.indices) {
            if (!slots[i].active) {
                val s = slots[i]
                s.active = true
                s.x = safeX
                s.y = safeY
                s.pulsePhase = 0f
                s.opened = false
                s.magnetizing = false
                s.bossId = boss.id
                return true
            }
        }
        // Fallback overwrite oldest if all 4 slots somehow occupied
        val s = slots[0]
        s.active = true
        s.x = safeX
        s.y = safeY
        s.pulsePhase = 0f
        s.opened = false
        s.magnetizing = false
        s.bossId = boss.id
        return true
    }

    /**
     * Updates chest pulse, 165f magnetic pull, and safe pickup.
     * Returns true when a chest is ready to open its reward modal now.
     */
    fun update(
        dt: Float,
        playerX: Float,
        playerY: Float,
        p2X: Float,
        p2Y: Float,
        p2Valid: Boolean,
        playerRadius: Float,
        canOpenModal: Boolean
    ): Boolean {
        var openedNow = false
        if (pendingDeferredOpen && canOpenModal) {
            pendingDeferredOpen = false
            openedNow = true
        }

        for (i in slots.indices) {
            val s = slots[i]
            if (!s.active || s.opened) continue
            s.pulsePhase += dt * 4.2f
            val d1 = hypot(playerX - s.x, playerY - s.y)
            val d2 = if (p2Valid) hypot(p2X - s.x, p2Y - s.y) else Float.MAX_VALUE
            val useP2 = d2 < d1
            val tx = if (useP2) p2X else playerX
            val ty = if (useP2) p2Y else playerY
            val dist = min(d1, d2)

            if (dist <= MAGNET_RADIUS) s.magnetizing = true
            if (s.magnetizing && dist > 1f) {
                val step = MAGNET_SPEED * dt
                s.x += ((tx - s.x) / dist) * step
                s.y += ((ty - s.y) / dist) * step
            }

            if (dist <= playerRadius + PICKUP_EXTRA_RADIUS) {
                s.opened = true
                s.active = false
                if (canOpenModal) {
                    openedNow = true
                } else {
                    pendingDeferredOpen = true
                }
            }
        }
        return openedNow
    }

    /**
     * Auto-collect failsafe: collects any uncollected chests before wave/stage transition
     * so Boss rewards are never lost.
     */
    fun autoCollectOnWaveTransition(): Int {
        var collected = 0
        for (i in slots.indices) {
            val s = slots[i]
            if (s.active && !s.opened) {
                s.opened = true
                s.active = false
                s.magnetizing = true
                collected++
            }
        }
        return collected
    }

    fun rollFiveRewardOptions(
        engine: GameEngine,
        rng: Random = Random.Default
    ): List<BossChestRewardOption> {
        val out = ArrayList<BossChestRewardOption>(5)

        // 1. CATALYST_FUSION (scans 50 EvolutionCatalog recipes first, then legacy fusionSystem)
        val readyCatalogEvo = engine.findFirstReadyCatalogEvolution()
        val fusions = engine.fusionSystem.findEligibleFusions(engine.activeWeapons)
        if (readyCatalogEvo != null) {
            out.add(
                BossChestRewardOption(
                    kind = BossChestRewardKind.CATALYST_FUSION,
                    titleAr = "محفز التطور: ${readyCatalogEvo.nameAr}",
                    descAr = readyCatalogEvo.shortDescAr,
                    badgeAr = if (readyCatalogEvo.kind == EvolutionKind.FUSION_SLOT_FREEING) "دمج يفرّغ خانة" else "تطور أقصى",
                    accentColor = readyCatalogEvo.archetype.colorEdge,
                    iconKind = VectorIconKind.CHEST_FUSION,
                    evolutionDef = readyCatalogEvo
                )
            )
        } else if (fusions.isNotEmpty()) {
            val f = fusions[0]
            out.add(
                BossChestRewardOption(
                    kind = BossChestRewardKind.CATALYST_FUSION,
                    titleAr = "محفز الدمج: ${f.fusion.nameAr}",
                    descAr = "${f.fusion.descAr} • يحرر خانة سلاح!",
                    badgeAr = "دمج فوري",
                    accentColor = BossChestRewardKind.CATALYST_FUSION.accentColor,
                    iconKind = VectorIconKind.CHEST_FUSION,
                    fusionMatch = f
                )
            )
        } else {
            // Fallback fusion catalyst option when no pair is ready yet: grants prototype + synergy
            val w = WeaponCatalog.allWeapons[rng.nextInt(WeaponCatalog.allWeapons.size)]
            out.add(
                BossChestRewardOption(
                    kind = BossChestRewardKind.PROTOTYPE_ARSENAL,
                    titleAr = "ترسانة الزعيم: ${w.nameAr} (م2)",
                    descAr = "${w.shortDescAr} • يبدأ بمستوى 2 فوراً",
                    badgeAr = "سلاح فائق",
                    accentColor = w.colorEdge,
                    iconKind = WeaponCatalog.iconForWeapon(w),
                    weaponDef = w
                )
            )
        }

        // 2. PROTOTYPE_ARSENAL (Lv 2-3 weapon from 40-Weapon Catalog)
        val protoWep = WeaponCatalog.allWeapons[rng.nextInt(WeaponCatalog.allWeapons.size)]
        out.add(
            BossChestRewardOption(
                kind = BossChestRewardKind.PROTOTYPE_ARSENAL,
                titleAr = "نموذج متقدم: ${protoWep.nameAr}",
                descAr = "${protoWep.shortDescAr} • ترقية فورية +2 مستوى",
                badgeAr = protoWep.archetype.nameAr,
                accentColor = protoWep.colorEdge,
                iconKind = VectorIconKind.CHEST_ARSENAL,
                weaponDef = protoWep
            )
        )

        // 3. APEX_PROTOCOL_VAULT (Rule-Breaking Skill from 40-Skill Catalog)
        val skillCandidates = ArrayList<SkillDef>(SkillCatalog.allSkills.size)
        for (i in SkillCatalog.allSkills.indices) {
            val sk = SkillCatalog.allSkills[i]
            if (!engine.skillExecutionEngine.hasSkill(sk.id)) skillCandidates.add(sk)
        }
        val pickedSkill = if (skillCandidates.isNotEmpty()) {
            skillCandidates[rng.nextInt(skillCandidates.size)]
        } else {
            SkillCatalog.allSkills[rng.nextInt(SkillCatalog.allSkills.size)]
        }
        out.add(
            BossChestRewardOption(
                kind = BossChestRewardKind.APEX_PROTOCOL_VAULT,
                titleAr = "مهارة خرق القواعد: ${pickedSkill.nameAr}",
                descAr = pickedSkill.shortDescAr,
                badgeAr = pickedSkill.archetype.nameAr,
                accentColor = pickedSkill.archetype.colorEdge,
                iconKind = SkillCatalog.iconForSkill(pickedSkill),
                skillDef = pickedSkill
            )
        )

        // 4. JACKPOT_CACHE (Bonus Shards + Shield Restore + Tactical Support Reset)
        out.add(
            BossChestRewardOption(
                kind = BossChestRewardKind.JACKPOT_CACHE,
                titleAr = "غنائم النواة المضاعفة",
                descAr = "+25 شظية فراغ + استعادة الدرع بالكامل + شحن الدعم التكتيكي فوراً",
                badgeAr = "مكافأة ثلاثية",
                accentColor = BossChestRewardKind.JACKPOT_CACHE.accentColor,
                iconKind = VectorIconKind.CHEST_JACKPOT,
                bonusShards = 25
            )
        )

        // 5. CORE_OVERDRIVE_SURGE (+1 Dynamic Core Shift resonance + 8.0s Hyper-Overdrive)
        out.add(
            BossChestRewardOption(
                kind = BossChestRewardKind.CORE_OVERDRIVE_SURGE,
                titleAr = "توسيع النواة التكتيكية",
                descAr = "رفع رنين Core Shift + موجة تسارع فائق لمدة 8 ثوانٍ",
                badgeAr = "تسارع 8ث",
                accentColor = BossChestRewardKind.CORE_OVERDRIVE_SURGE.accentColor,
                iconKind = VectorIconKind.CHEST_OVERDRIVE
            )
        )

        return out
    }

    fun applyReward(opt: BossChestRewardOption, engine: GameEngine) {
        when (opt.kind) {
            BossChestRewardKind.CATALYST_FUSION -> {
                val ev = opt.evolutionDef
                if (ev != null) {
                    engine.applyCatalogEvolution(ev)
                    engine.pushTicker("تطور فوري: ${ev.nameAr}", opt.accentColor)
                    return
                }
                val m = opt.fusionMatch ?: return
                engine.fusionSystem.applyFusion(m, engine.activeWeapons)
                engine.pushTicker("دمج فوري: ${m.fusion.nameAr}", opt.accentColor)
            }
            BossChestRewardKind.PROTOTYPE_ARSENAL -> {
                val w = opt.weaponDef ?: return
                engine.equipOrUpgradeCatalogWeapon(w, levelsToAdd = 2)
                engine.pushTicker("تجهيز: ${w.nameAr}", w.colorEdge)
            }
            BossChestRewardKind.APEX_PROTOCOL_VAULT -> {
                val sk = opt.skillDef
                if (sk != null) {
                    engine.equipSkillFromCatalog(sk)
                    engine.pushTicker("مهارة نشطة: ${sk.nameAr}", sk.archetype.colorEdge)
                    return
                }
                val p = opt.protocol ?: return
                engine.protocolSystem.activate(p)
                engine.pushTicker("بروتوكول نشط: ${p.nameAr}", p.color)
            }
            BossChestRewardKind.JACKPOT_CACHE -> {
                if (!engine.isDemoMode) engine.upgrades.addVoidShards(opt.bonusShards.coerceAtLeast(25))
                engine.shieldActive = true
                engine.shieldCooldown = 0f
                engine.hp = min(engine.maxHp, engine.hp + engine.maxHp * 0.35f)
                engine.supportManager.resetCooldownsOnly()
                engine.pushTicker("غنائم النواة: +${opt.bonusShards} شظية + درع كامل!", opt.accentColor)
            }
            BossChestRewardKind.CORE_OVERDRIVE_SURGE -> {
                val dom = engine.fusionSystem.dominantAffinity
                engine.fusionSystem.recordAffinity(dom)
                engine.triggerHyperOverdrive(8.0f)
                engine.pushTicker("تسارع النواة الفائق 8ث!", opt.accentColor)
            }
        }
    }

    /**
     * Renders pulsing Gold-Cyan Hexagonal Apex Vaults in world space (zero allocations).
     */
    fun renderWorldChests(canvas: Canvas, fillPaint: Paint, strokePaint: Paint, path: Path) {
        for (i in slots.indices) {
            val s = slots[i]
            if (!s.active || s.opened) continue
            val pulse = 0.5f + 0.5f * sin(s.pulsePhase)
            val r = 24f + pulse * 4f

            // Vertical light beacon
            fillPaint.color = Color.argb((45 + pulse * 40).toInt(), 0, 229, 255)
            canvas.drawRect(s.x - 10f, s.y - 160f, s.x + 10f, s.y, fillPaint)

            // Hexagonal Apex Vault
            path.reset()
            for (k in 0 until 6) {
                val a = (PI.toFloat() / 3f) * k
                val px = s.x + cos(a) * r
                val py = s.y + sin(a) * r
                if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            fillPaint.color = 0xDD0F172A.toInt()
            canvas.drawPath(path, fillPaint)
            strokePaint.color = if (pulse > 0.5f) 0xFF00E5FF.toInt() else 0xFFFACC15.toInt()
            strokePaint.strokeWidth = 3.2f
            canvas.drawPath(path, strokePaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(s.x, s.y, 7f + pulse * 2f, fillPaint)
        }
    }

    /**
     * Renders off-screen directional pointer chevrons when a Boss Chest is outside the viewport.
     */
    fun renderOffscreenPointers(
        canvas: Canvas,
        camX: Float,
        camY: Float,
        w: Float,
        h: Float,
        totalZoom: Float,
        fillPaint: Paint,
        strokePaint: Paint,
        path: Path
    ) {
        val margin = 46f
        for (i in slots.indices) {
            val s = slots[i]
            if (!s.active || s.opened) continue
            val sx = w * 0.5f + (s.x - camX) * totalZoom
            val sy = h * 0.5f + (s.y - camY) * totalZoom
            if (sx < 0f || sx > w || sy < 0f || sy > h) {
                val cx = sx.coerceIn(margin, w - margin)
                val cy = sy.coerceIn(margin + 72f, h - margin - 60f)
                val ang = atan2(s.y - camY, s.x - camX)
                path.reset()
                path.moveTo(cx + cos(ang) * 18f, cy + sin(ang) * 18f)
                path.lineTo(cx + cos(ang + 2.35f) * 14f, cy + sin(ang + 2.35f) * 14f)
                path.lineTo(cx + cos(ang - 2.35f) * 14f, cy + sin(ang - 2.35f) * 14f)
                path.close()
                fillPaint.color = 0xFFFACC15.toInt()
                canvas.drawPath(path, fillPaint)
                strokePaint.color = 0xFF00E5FF.toInt()
                strokePaint.strokeWidth = 2.2f
                canvas.drawCircle(cx, cy, 22f, strokePaint)
            }
        }
    }
}
