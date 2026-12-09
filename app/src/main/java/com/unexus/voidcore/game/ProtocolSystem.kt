package com.unexus.voidcore.game

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class TacticalProtocol(
    val id: String,
    val nameAr: String,
    val descAr: String,
    val affinity: CoreShiftAffinity,
    val color: Int
) {
    DEFLECT_DASH(
        "proto_deflect_dash", "اندفاع الصد العاكس",
        "الاندفاع عبر الطلقات الحمراء يعكسها كسهام سماوية خارقة للأعداء",
        CoreShiftAffinity.PHANTOM, 0xFF00E5FF.toInt()
    ),
    SLIPSTREAM_RIFT(
        "proto_slipstream_rift", "صدع الانزلاق الجاذب",
        "كل اندفاع يفتح بوابة جاذبية لمدة 2.5ث تسحب الأعداء وتصدمهم",
        CoreShiftAffinity.VOID, 0xFFC832FF.toInt()
    ),
    CORPSE_MINELAYER(
        "proto_corpse_mines", "ألغام الجثث المتسلسلة",
        "الأعداء العاديون يتحولون لألغام زمردية تنفجر متسلسلة بعد 1.5ث",
        CoreShiftAffinity.BALLISTIC, 0xFF00FF9C.toInt()
    ),
    OVERCLOCK_HARVEST(
        "proto_overclock_harvest", "حصاد فرط الإيقاع",
        "جمع الجواهر يملأ مقياس الإيقاع ليطلق وتيرة فائقة متزامنة 3.0ث",
        CoreShiftAffinity.STORM, 0xFFFACC15.toInt()
    ),
    RICOCHET_MATRIX(
        "proto_ricochet_matrix", "مصفوفة الارتداد",
        "ترتد مقذوفاتك عن حدود الساحة مرة واحدة نحو أقرب عدو",
        CoreShiftAffinity.BALLISTIC, 0xFF38BDF8.toInt()
    ),
    PHASE_MIRROR(
        "proto_phase_mirror", "مرآة الطور الواقية",
        "تولّد درعاً سداسياً كل 8ث يحوّل الطلقات القريبة لجواهر خبرة عند الصد",
        CoreShiftAffinity.PHANTOM, 0xFFA855F7.toInt()
    ),
    CHAIN_EXECUTION(
        "proto_chain_execution", "إعدام السلسلة",
        "ينفذ إعداماً فورياً للأعداء العاديين تحت 15% صحة ويقفز بصاعقة للثاني",
        CoreShiftAffinity.STORM, 0xFF00E5FF.toInt()
    ),
    SYNERGY_OVERDRIVE(
        "proto_synergy_overdrive", "اندفاع التآزر التكتيكي",
        "تفعيل الدعم التكتيكي يطلق وابلاً متزامناً من جميع أسلحتك فوراً",
        CoreShiftAffinity.VOID, 0xFF00FF9C.toInt()
    );

    fun toSkillId(): String = when (this) {
        DEFLECT_DASH -> "SK01_DEFLECT_DASH"
        SLIPSTREAM_RIFT -> "SK02_SLIPSTREAM_RIFT"
        CORPSE_MINELAYER -> "SK09_CORPSE_MINELAYER"
        OVERCLOCK_HARVEST -> "SK26_OVERCLOCK_HARVEST"
        RICOCHET_MATRIX -> "SK17_RICOCHET_MATRIX"
        PHASE_MIRROR -> "SK33_PHASE_MIRROR"
        CHAIN_EXECUTION -> "SK24_MERCY_THRESHOLD"
        SYNERGY_OVERDRIVE -> "SK31_SYNERGY_OVERDRIVE"
    }
}

class SlipstreamRift {
    var x = 0f
    var y = 0f
    var life = 0f
    var active = false
}

class CorpseMine {
    var x = 0f
    var y = 0f
    var armTimer = 0f
    var damage = 0f
    var active = false
}

class TeslaPylon {
    var x = 0f
    var y = 0f
    var life = 0f
    var damage = 0f
    var tickTimer = 0f
    var active = false
}

/**
 * Zero-GC Rule-Breaking Tactical Protocol System (cap: 4 active protocols per run).
 */
class ProtocolSystem {

    companion object {
        const val MAX_PROTOCOLS = 4
        const val MAX_RIFTS = 8
        const val MAX_CORPSE_MINES = 24
        const val MAX_TESLA_PYLONS = 8
        const val RIFT_DURATION = 2.5f
        const val CORPSE_ARM_DELAY = 1.5f
        const val PHASE_MIRROR_COOLDOWN = 8.0f
        const val HYPER_TEMPO_DURATION = 3.0f
        const val CHAIN_EXECUTION_HP_FRAC = 0.15f
    }

    val activeProtocols = mutableSetOf<TacticalProtocol>()

    // Pre-allocated Fixed-Size Zero-GC Pools
    val rifts = Array(MAX_RIFTS) { SlipstreamRift() }
    val corpseMines = Array(MAX_CORPSE_MINES) { CorpseMine() }
    val teslaPylons = Array(MAX_TESLA_PYLONS) { TeslaPylon() }

    // Primitive Protocol Timers & Counters
    var overclockMeter = 0f // 0..100
    var hyperTempoTimer = 0f
    var phaseMirrorReady = false
    var phaseMirrorTimer = 0f

    fun reset() {
        activeProtocols.clear()
        for (i in rifts.indices) rifts[i].active = false
        for (i in corpseMines.indices) corpseMines[i].active = false
        for (i in teslaPylons.indices) teslaPylons[i].active = false
        overclockMeter = 0f
        hyperTempoTimer = 0f
        phaseMirrorReady = false
        phaseMirrorTimer = 0f
    }

    fun has(p: TacticalProtocol): Boolean = activeProtocols.contains(p)

    fun activate(p: TacticalProtocol): Boolean {
        if (activeProtocols.contains(p) || activeProtocols.size >= MAX_PROTOCOLS) return false
        activeProtocols.add(p)
        if (p == TacticalProtocol.PHASE_MIRROR) {
            phaseMirrorReady = true
            phaseMirrorTimer = 0f
        }
        return true
    }

    fun spawnRift(x: Float, y: Float) {
        if (!has(TacticalProtocol.SLIPSTREAM_RIFT)) return
        for (i in rifts.indices) {
            val r = rifts[i]
            if (!r.active) {
                r.x = x; r.y = y; r.life = RIFT_DURATION; r.active = true
                return
            }
        }
        rifts[0].x = x; rifts[0].y = y; rifts[0].life = RIFT_DURATION; rifts[0].active = true
    }

    fun spawnCorpseMine(x: Float, y: Float, damage: Float, isBoss: Boolean) {
        if (!has(TacticalProtocol.CORPSE_MINELAYER) || isBoss) return
        for (i in corpseMines.indices) {
            val m = corpseMines[i]
            if (!m.active) {
                m.x = x; m.y = y; m.armTimer = CORPSE_ARM_DELAY; m.damage = damage; m.active = true
                return
            }
        }
    }

    fun spawnTeslaPylon(x: Float, y: Float, damage: Float) {
        for (i in teslaPylons.indices) {
            val p = teslaPylons[i]
            if (!p.active) {
                p.x = x; p.y = y; p.life = 3.5f; p.damage = damage; p.tickTimer = 0f; p.active = true
                return
            }
        }
        teslaPylons[0].x = x; teslaPylons[0].y = y; teslaPylons[0].life = 3.5f; teslaPylons[0].damage = damage; teslaPylons[0].tickTimer = 0f; teslaPylons[0].active = true
    }

    fun onXpOrShardCollected(): Boolean {
        if (!has(TacticalProtocol.OVERCLOCK_HARVEST) || hyperTempoTimer > 0f) return false
        overclockMeter = min(100f, overclockMeter + 10f)
        if (overclockMeter >= 100f) {
            overclockMeter = 0f
            hyperTempoTimer = HYPER_TEMPO_DURATION
            return true
        }
        return false
    }

    fun canExecuteNonBoss(e: Enemy): Boolean {
        if (!has(TacticalProtocol.CHAIN_EXECUTION)) return false
        if (e.isDead || e.isBoss || e.isHijacked) return false
        return e.hp > 0f && (e.hp / e.maxHp.coerceAtLeast(1f)) <= CHAIN_EXECUTION_HP_FRAC
    }

    fun tryConsumePhaseMirror(): Boolean {
        if (!has(TacticalProtocol.PHASE_MIRROR) || !phaseMirrorReady) return false
        phaseMirrorReady = false
        phaseMirrorTimer = PHASE_MIRROR_COOLDOWN
        return true
    }

    fun updateTimers(dt: Float, enemies: List<Enemy>) {
        if (hyperTempoTimer > 0f) hyperTempoTimer = max(0f, hyperTempoTimer - dt)
        if (has(TacticalProtocol.PHASE_MIRROR) && !phaseMirrorReady) {
            phaseMirrorTimer -= dt
            if (phaseMirrorTimer <= 0f) {
                phaseMirrorReady = true
                phaseMirrorTimer = 0f
            }
        }

        // Slipstream Rifts: pull non-Boss enemies inward
        for (i in rifts.indices) {
            val r = rifts[i]
            if (!r.active) continue
            r.life -= dt
            if (r.life <= 0f) { r.active = false; continue }
            for (ei in enemies.indices) {
                val e = enemies[ei]
                if (e.isDead || e.isBoss || e.isHijacked) continue
                val dx = r.x - e.x
                val dy = r.y - e.y
                val dSq = dx * dx + dy * dy
                if (dSq in 16f..(210f * 210f)) {
                    val d = hypot(dx, dy)
                    e.x += (dx / d) * 145f * dt
                    e.y += (dy / d) * 145f * dt
                }
            }
        }

        for (i in teslaPylons.indices) {
            val p = teslaPylons[i]
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) p.active = false
        }
    }

    /**
     * Reflects a red enemy bullet into a bright cyan piercing counter-bolt aimed at nearest enemy.
     */
    fun buildReflectedBolt(b: EnemyBullet, enemies: List<Enemy>, baseDmg: Float): Projectile {
        var bestAngle = atan2(-b.vy, -b.vx)
        var bestDistSq = Float.POSITIVE_INFINITY
        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.isDead || e.isHijacked) continue
            val dx = e.x - b.x
            val dy = e.y - b.y
            val dSq = dx * dx + dy * dy
            if (dSq < bestDistSq) {
                bestDistSq = dSq
                bestAngle = atan2(dy, dx)
            }
        }
        return Projectile(
            x = b.x, y = b.y,
            vx = cos(bestAngle) * 840f,
            vy = sin(bestAngle) * 840f,
            damage = max(baseDmg * 1.4f, b.damage * 2.2f),
            radius = 8f,
            pierceLeft = 2,
            ricochetLeft = 0,
            isCrit = true,
            color = 0xFF00E5FF.toInt(),
            weaponTag = "صد عاكس"
        )
    }
}
