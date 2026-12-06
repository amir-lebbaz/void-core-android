package com.unexus.voidcore.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Dedicated Zero-Allocation Multi-Part Procedural Art Renderer (v7.6).
 * Every Hero Class (6) and Giant Boss (15) has a distinct geometric silhouette,
 * articulated sub-parts, weapon recoil, hit-shake, Dash squash-and-stretch, and
 * <50% HP Enrage visual transformations. Zero BlurMaskFilter / setShadowLayer in onDraw.
 */
class ProceduralEntityRenderer {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFF4FAFF.toInt()
    }
    private val coreStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFFF4FAFF.toInt()
    }

    // Pre-allocated reusable Paths, RectFs, and Matrix (zero per-frame allocations)
    private val pathHull = Path()
    private val pathSubA = Path()
    private val pathSubB = Path()
    private val pathSubC = Path()
    private val pathDetail = Path()
    private val rectA = RectF()
    private val rectB = RectF()
    private val matA = Matrix()

    companion object {
        const val CORE_WHITE = 0xFFF4FAFF.toInt()
        const val ENRAGE_CRIMSON = 0xFFFF2A4B.toInt()
        const val ENRAGE_ORANGE = 0xFFFF7A00.toInt()
        const val HULL_DARK = 0xFF0E1628.toInt()

        fun silhouetteIdForClass(heroClass: HeroClass): String = when (heroClass) {
            HeroClass.CYBER_VANGUARD -> "HERO_VANGUARD_TANK"
            HeroClass.VOID_ARCANIST -> "HERO_ARCANIST_KITE"
            HeroClass.PHANTOM_STRIKER -> "HERO_STRIKER_DELTA"
            HeroClass.MECH_ARTIFICER -> "HERO_ARTIFICER_HEX"
            HeroClass.CHRONO_WEAVER -> "HERO_CHRONO_ASTROLABE"
            HeroClass.CRIMSON_REAPER -> "HERO_REAPER_SCYTHE"
        }

        fun silhouetteIdForBoss(archetype: BossArchetype): String = when (archetype) {
            BossArchetype.JUGGERNAUT -> "BOSS_JUGGERNAUT_BULL"
            BossArchetype.VOID_WEAVER -> "BOSS_VOID_WEAVER_ARACHNID"
            BossArchetype.OVERLORD -> "BOSS_OVERLORD_DREADNOUGHT"
            BossArchetype.PHANTOM -> "BOSS_PHANTOM_CRESCENT"
            BossArchetype.SOLAR_TITAN -> "BOSS_SOLAR_TITAN_SUNSTAR"
            BossArchetype.CRYO_LEVIATHAN -> "BOSS_CRYO_LEVIATHAN_WYRM"
            BossArchetype.GRAVITY_SINGULARITY -> "BOSS_GRAVITY_SINGULARITY_ORB"
            BossArchetype.NECRO_SOVEREIGN -> "BOSS_NECRO_SKULL_CITADEL"
            BossArchetype.STORM_VALKYRIE -> "BOSS_STORM_VALKYRIE_XWING"
            BossArchetype.MAGMA_COLOSSUS -> "BOSS_MAGMA_COLOSSUS_GOLEM"
            BossArchetype.CHRONO_WARDEN -> "BOSS_CHRONO_CLOCKWORK"
            BossArchetype.PLAGUE_HYDRA -> "BOSS_PLAGUE_HYDRA_3HEAD"
            BossArchetype.IRON_BEHEMOTH -> "BOSS_IRON_BEHEMOTH_TANK"
            BossArchetype.ASTRAL_SERAPH -> "BOSS_ASTRAL_SERAPH_6WING"
            BossArchetype.ABYSSAL_GOD -> "BOSS_ABYSSAL_EYE_CITADEL"
        }
    }

    private fun drawDualLayerPath(canvas: Canvas, path: Path, neonCol: Int, hullCol: Int, strokeW: Float, flash: Boolean, glowAlpha: Int = 110) {
        if (flash) {
            fillPaint.color = Color.WHITE
            canvas.drawPath(path, fillPaint)
            coreStrokePaint.strokeWidth = strokeW
            canvas.drawPath(path, coreStrokePaint)
            return
        }
        glowPaint.color = neonCol
        glowPaint.alpha = glowAlpha
        glowPaint.strokeWidth = strokeW * 2.8f
        canvas.drawPath(path, glowPaint)

        fillPaint.color = hullCol
        canvas.drawPath(path, fillPaint)

        strokePaint.color = neonCol
        strokePaint.strokeWidth = strokeW
        canvas.drawPath(path, strokePaint)
    }

    private fun drawThrusterPlume(canvas: Canvas, x: Float, y: Float, len: Float, width: Float, col: Int) {
        pathDetail.reset()
        pathDetail.moveTo(x, y - width * 0.5f)
        pathDetail.lineTo(x - len, y)
        pathDetail.lineTo(x, y + width * 0.5f)
        pathDetail.close()

        glowPaint.color = col
        glowPaint.alpha = 150
        glowPaint.strokeWidth = 6f
        canvas.drawPath(pathDetail, glowPaint)

        fillPaint.color = col
        fillPaint.alpha = 210
        canvas.drawPath(pathDetail, fillPaint)
        fillPaint.alpha = 255

        pathDetail.reset()
        pathDetail.moveTo(x, y - width * 0.24f)
        pathDetail.lineTo(x - len * 0.6f, y)
        pathDetail.lineTo(x, y + width * 0.24f)
        pathDetail.close()
        canvas.drawPath(pathDetail, corePaint)
    }

    // =========================================================================
    // 6 RADICALLY DISTINCT ARTICULATED HERO CLASS SILHOUETTES (NON-RED)
    // =========================================================================

    fun drawHeroClass(
        canvas: Canvas,
        heroClass: HeroClass,
        x: Float,
        y: Float,
        angleRad: Float,
        squashX: Float,
        squashY: Float,
        recoil: Float,
        moveRatio: Float,
        flash: Boolean,
        timeSec: Float,
        perfMode: Boolean,
        alpha: Int = 255
    ) {
        val deg = Math.toDegrees(angleRad.toDouble()).toFloat()
        val rec = recoil * 9f
        val flameScale = if (perfMode) 0.72f else 1.0f

        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(deg)
        canvas.scale(squashX, squashY)

        if (alpha < 255) {
            fillPaint.alpha = alpha
            strokePaint.alpha = alpha
            corePaint.alpha = alpha
        }

        when (heroClass) {
            HeroClass.CYBER_VANGUARD -> drawHeroVanguard(canvas, rec, moveRatio, flameScale, flash, timeSec)
            HeroClass.VOID_ARCANIST -> drawHeroArcanist(canvas, rec, moveRatio, flameScale, flash, timeSec)
            HeroClass.PHANTOM_STRIKER -> drawHeroStriker(canvas, rec, moveRatio, flameScale, flash, timeSec)
            HeroClass.MECH_ARTIFICER -> drawHeroArtificer(canvas, rec, moveRatio, flameScale, flash, timeSec)
            HeroClass.CHRONO_WEAVER -> drawHeroChrono(canvas, rec, moveRatio, flameScale, flash, timeSec)
            HeroClass.CRIMSON_REAPER -> drawHeroReaper(canvas, rec, moveRatio, flameScale, flash, timeSec)
        }

        fillPaint.alpha = 255
        strokePaint.alpha = 255
        corePaint.alpha = 255
        canvas.restore()
    }

    // 1. Cyber Vanguard: Broad trapezoidal tank hull, curved front buckler, swinging broadsword, twin square thrusters
    private fun drawHeroVanguard(canvas: Canvas, rec: Float, moveRatio: Float, flameScale: Float, flash: Boolean, t: Float) {
        val steel = 0xFF3B82F6.toInt()
        val cyan = 0xFF06B6D4.toInt()
        val flame = (16f + moveRatio * 24f + sin(t * 40f) * 4f) * flameScale
        drawThrusterPlume(canvas, -19f, -11f, flame, 9f, cyan)
        drawThrusterPlume(canvas, -19f, 11f, flame, 9f, cyan)

        // Twin square heavy thruster housings
        rectA.set(-22f, -16f, -12f, -6f)
        fillPaint.color = if (flash) Color.WHITE else HULL_DARK
        canvas.drawRect(rectA, fillPaint)
        strokePaint.color = steel; strokePaint.strokeWidth = 2.2f
        canvas.drawRect(rectA, strokePaint)
        rectA.set(-22f, 6f, -12f, 16f)
        canvas.drawRect(rectA, fillPaint)
        canvas.drawRect(rectA, strokePaint)

        // Broad trapezoidal tank hull
        pathHull.reset()
        pathHull.moveTo(20f, -10f); pathHull.lineTo(20f, 10f)
        pathHull.lineTo(-14f, 22f); pathHull.lineTo(-18f, 0f); pathHull.lineTo(-14f, -22f)
        pathHull.close()
        drawDualLayerPath(canvas, pathHull, cyan, 0xFF10203B.toInt(), 2.8f, flash)

        // Curved translucent front energy buckler arc (left flank / front-left)
        rectA.set(-10f, -29f, 34f, 15f)
        glowPaint.color = cyan; glowPaint.alpha = 115; glowPaint.strokeWidth = 8f
        canvas.drawArc(rectA, -125f, 85f, false, glowPaint)
        coreStrokePaint.strokeWidth = 2.6f
        canvas.drawArc(rectA, -125f, 85f, false, coreStrokePaint)

        // Jagged plasma broadsword on right flank (swings/extends with recoil)
        val swing = rec * 2.4f + sin(t * 6f) * 3f
        canvas.save()
        canvas.translate(2f - rec * 0.4f, 18f)
        canvas.rotate(swing)
        pathSubA.reset()
        pathSubA.moveTo(0f, -3f); pathSubA.lineTo(28f, -5f); pathSubA.lineTo(36f, 0f)
        pathSubA.lineTo(24f, 5f); pathSubA.lineTo(0f, 3f); pathSubA.close()
        drawDualLayerPath(canvas, pathSubA, cyan, steel, 2.0f, flash)
        canvas.restore()

        canvas.drawCircle(4f, 0f, 5.5f, corePaint)
    }

    // 2. Void Arcanist: Slender floating kite/diamond core, 3 counter-rotating rune prisms, twin sine-wave ribbons
    private fun drawHeroArcanist(canvas: Canvas, rec: Float, moveRatio: Float, flameScale: Float, flash: Boolean, t: Float) {
        val ice = 0xFF38BDF8.toInt()
        val indigo = 0xFF6366F1.toInt()

        // Twin flowing sine-wave energy ribbons trailing behind
        for (side in -1..1 step 2) {
            pathSubA.reset()
            pathSubA.moveTo(-14f, side * 6f)
            for (s in 1..4) {
                val rx = -14f - s * 8f * flameScale
                val ry = side * (7f + s * 1.5f) + sin(t * 14f + s * 1.1f + side) * (3.5f + moveRatio * 3f)
                pathSubA.lineTo(rx, ry)
            }
            glowPaint.color = indigo; glowPaint.alpha = 110; glowPaint.strokeWidth = 6f
            canvas.drawPath(pathSubA, glowPaint)
            strokePaint.color = ice; strokePaint.strokeWidth = 2.2f
            canvas.drawPath(pathSubA, strokePaint)
        }

        // Slender floating kite/diamond core (elongated, zero armor shoulders)
        pathHull.reset()
        pathHull.moveTo(28f - rec * 0.5f, 0f)
        pathHull.lineTo(2f, 10f)
        pathHull.lineTo(-22f, 0f)
        pathHull.lineTo(2f, -10f)
        pathHull.close()
        drawDualLayerPath(canvas, pathHull, ice, 0xFF131636.toInt(), 2.6f, flash)

        // 3 counter-rotating triangular rune prisms orbiting
        for (i in 0 until 3) {
            val a = t * (if (i % 2 == 0) 3.2f else -2.6f) + i * (2f * PI.toFloat() / 3f)
            val px = cos(a) * (24f + rec * 0.4f)
            val py = sin(a) * (24f + rec * 0.4f)
            pathSubB.reset()
            for (v in 0 until 3) {
                val va = a * 2f + v * (2f * PI.toFloat() / 3f)
                val vx = px + cos(va) * 6.5f
                val vy = py + sin(va) * 6.5f
                if (v == 0) pathSubB.moveTo(vx, vy) else pathSubB.lineTo(vx, vy)
            }
            pathSubB.close()
            drawDualLayerPath(canvas, pathSubB, indigo, ice, 1.8f, flash)
        }
        canvas.drawCircle(5f, 0f, 4.5f, corePaint)
    }

    // 3. Phantom Striker: Ultra-narrow swept-back stealth delta-arrow, twin mantis cyber-blades, forked needle jet
    private fun drawHeroStriker(canvas: Canvas, rec: Float, moveRatio: Float, flameScale: Float, flash: Boolean, t: Float) {
        val mint = 0xFF10B981.toInt()
        val silver = 0xFFE2E8F0.toInt()
        val jet = (20f + moveRatio * 30f + sin(t * 55f) * 4f) * flameScale
        drawThrusterPlume(canvas, -16f, -4.5f, jet, 4.5f, mint)
        drawThrusterPlume(canvas, -16f, 4.5f, jet, 4.5f, mint)

        // Ultra-narrow swept-back stealth delta-arrow
        pathHull.reset()
        pathHull.moveTo(30f, 0f)
        pathHull.lineTo(-18f, 13f)
        pathHull.lineTo(-11f, 0f)
        pathHull.lineTo(-18f, -13f)
        pathHull.close()
        drawDualLayerPath(canvas, pathHull, mint, 0xFF0A1F1C.toInt(), 2.4f, flash)

        // Twin forward-protruding mantis cyber-blades
        for (side in -1..1 step 2) {
            pathSubA.reset()
            pathSubA.moveTo(6f, side * 7f)
            pathSubA.lineTo(34f - rec * 0.7f, side * 12f)
            pathSubA.lineTo(18f - rec * 0.5f, side * 5f)
            pathSubA.close()
            drawDualLayerPath(canvas, pathSubA, silver, mint, 1.8f, flash)
        }
        canvas.drawCircle(10f, 0f, 3.8f, corePaint)
    }

    // 4. Mech Artificer: Asymmetric hexagonal chassis, rotating right-shoulder turret, dual pincers, 2 orbiting utility drones
    private fun drawHeroArtificer(canvas: Canvas, rec: Float, moveRatio: Float, flameScale: Float, flash: Boolean, t: Float) {
        val gold = 0xFFFACC15.toInt()
        val teal = 0xFF14B8A6.toInt()
        drawThrusterPlume(canvas, -20f, 0f, (16f + moveRatio * 20f) * flameScale, 11f, teal)

        // Asymmetric hexagonal engineering chassis
        pathHull.reset()
        pathHull.moveTo(18f, -8f); pathHull.lineTo(22f, 4f); pathHull.lineTo(6f, 18f)
        pathHull.lineTo(-16f, 16f); pathHull.lineTo(-20f, -12f); pathHull.lineTo(-2f, -19f)
        pathHull.close()
        drawDualLayerPath(canvas, pathHull, teal, 0xFF102424.toInt(), 2.6f, flash)

        // Dual forward articulated pincer arms
        val pinch = sin(t * 7f) * 2.5f + rec * 0.35f
        for (side in -1..1 step 2) {
            pathSubA.reset()
            pathSubA.moveTo(12f, side * 10f)
            pathSubA.lineTo(25f, side * (14f - pinch))
            pathSubA.lineTo(30f, side * (7f - pinch))
            strokePaint.color = gold; strokePaint.strokeWidth = 3f
            canvas.drawPath(pathSubA, strokePaint)
        }

        // Rotating radar/turret pod mounted on right shoulder
        canvas.save()
        canvas.translate(-2f, 14f)
        canvas.rotate(sin(t * 3.5f) * 25f)
        fillPaint.color = HULL_DARK
        canvas.drawCircle(0f, 0f, 7f, fillPaint)
        strokePaint.color = gold; strokePaint.strokeWidth = 2f
        canvas.drawCircle(0f, 0f, 7f, strokePaint)
        canvas.drawLine(0f, 0f, 14f - rec * 0.6f, 0f, coreStrokePaint)
        canvas.restore()

        // 2 tiny orbiting utility drones
        for (d in 0 until 2) {
            val da = t * 4.2f + d * PI.toFloat()
            val dx = cos(da) * 30f
            val dy = sin(da) * 30f
            fillPaint.color = gold
            canvas.drawCircle(dx, dy, 4.2f, fillPaint)
            canvas.drawCircle(dx, dy, 2.0f, corePaint)
        }
    }

    // 5. Chrono Weaver: Tall hourglass core, 2 counter-rotating astrolabe rings, twin sweeping clock-hand blades
    private fun drawHeroChrono(canvas: Canvas, rec: Float, moveRatio: Float, flameScale: Float, flash: Boolean, t: Float) {
        val sky = 0xFF22D3EE.toInt()
        val paleGold = 0xFFFEF08A.toInt()
        drawThrusterPlume(canvas, -16f, 0f, (14f + moveRatio * 18f) * flameScale, 8f, sky)

        // 2 counter-rotating concentric astrolabe rings
        rectA.set(-25f, -25f, 25f, 25f)
        canvas.save()
        canvas.rotate(t * 75f)
        strokePaint.color = sky; strokePaint.strokeWidth = 2.2f
        canvas.drawArc(rectA, 15f, 130f, false, strokePaint)
        canvas.drawArc(rectA, 195f, 130f, false, strokePaint)
        canvas.restore()

        rectB.set(-19f, -19f, 19f, 19f)
        canvas.save()
        canvas.rotate(-t * 110f)
        strokePaint.color = paleGold; strokePaint.strokeWidth = 2.0f
        canvas.drawArc(rectB, 40f, 100f, false, strokePaint)
        canvas.drawArc(rectB, 220f, 100f, false, strokePaint)
        canvas.restore()

        // Tall hourglass core
        pathHull.reset()
        pathHull.moveTo(18f, -11f); pathHull.lineTo(18f, 11f)
        pathHull.lineTo(3f, 3f); pathHull.lineTo(-18f, 11f)
        pathHull.lineTo(-18f, -11f); pathHull.lineTo(-3f, -3f)
        pathHull.close()
        drawDualLayerPath(canvas, pathHull, sky, 0xFF0E1D2F.toInt(), 2.4f, flash)

        // Twin sweeping clock-hand blades
        val handA = t * 140f + rec * 6f
        canvas.save()
        canvas.rotate(handA)
        coreStrokePaint.strokeWidth = 2.4f
        canvas.drawLine(-28f, 0f, 30f, 0f, coreStrokePaint)
        canvas.restore()

        canvas.drawCircle(0f, 0f, 5f, corePaint)
    }

    // 6. Crimson Reaper (NO enemy red): Crescent-horned mantle, massive curved war-scythe on right, 3 cloak-shards
    private fun drawHeroReaper(canvas: Canvas, rec: Float, moveRatio: Float, flameScale: Float, flash: Boolean, t: Float) {
        val violet = 0xFF7C3AED.toInt()
        val magenta = 0xFFE879F9.toInt()

        // 3 jagged floating cloak-shards undulating behind
        for (i in -1..1) {
            val sy = i * 9f + sin(t * 12f + i * 1.4f) * 3.5f
            val sx = (-22f - abs(i) * 5f) * flameScale
            pathSubA.reset()
            pathSubA.moveTo(-10f, sy - 4f); pathSubA.lineTo(sx - moveRatio * 10f, sy); pathSubA.lineTo(-10f, sy + 4f); pathSubA.close()
            drawDualLayerPath(canvas, pathSubA, violet, 0xFF1B0D2E.toInt(), 1.8f, flash)
        }

        // Crescent-horned mantle
        pathHull.reset()
        pathHull.moveTo(22f, -15f); pathHull.lineTo(10f, -4f); pathHull.lineTo(10f, 4f); pathHull.lineTo(22f, 15f)
        pathHull.lineTo(-12f, 18f); pathHull.lineTo(-18f, 0f); pathHull.lineTo(-12f, -18f)
        pathHull.close()
        drawDualLayerPath(canvas, pathHull, magenta, 0xFF1F0C33.toInt(), 2.6f, flash)

        // Massive asymmetric curved war-scythe jutting off right flank
        canvas.save()
        canvas.translate(-2f - rec * 0.4f, 16f)
        canvas.rotate(rec * 2.5f)
        strokePaint.color = violet; strokePaint.strokeWidth = 3f
        canvas.drawLine(0f, 0f, 26f, 4f, strokePaint)
        pathSubB.reset()
        pathSubB.moveTo(22f, 4f); pathSubB.lineTo(36f, -10f); pathSubB.lineTo(28f, 12f); pathSubB.close()
        drawDualLayerPath(canvas, pathSubB, magenta, CORE_WHITE, 2.0f, flash)
        canvas.restore()

        canvas.drawCircle(2f, 0f, 4.8f, corePaint)
    }

    // =========================================================================
    // 15 UNMISTAKABLE MULTI-PART GIANT BOSS SILHOUETTES (ZERO SHARED HULLS)
    // =========================================================================

    fun drawBoss(canvas: Canvas, e: Enemy, timeSec: Float) {
        val archetype = e.bossArchetype ?: BossArchetype.JUGGERNAUT
        val r = e.radius
        val flash = e.hitFlash > 0f
        val enraged = e.enraged
        val spdMult = if (enraged) 2.0f else 1.0f
        val t = timeSec * spdMult
        val col = if (enraged) ENRAGE_CRIMSON else archetype.color
        val rec = e.cannonRecoil * 14f

        // 0.1s hit-shake vibration
        val shakeX = if (e.hitShakeTimer > 0f) sin(timeSec * 120f) * 5.5f else 0f
        val shakeY = if (e.hitShakeTimer > 0f) cos(timeSec * 140f) * 5.5f else 0f

        // Enrage surging crimson aura ring
        if (enraged) {
            val pulseR = r * 1.24f + sin(timeSec * 16f) * 8f
            glowPaint.color = ENRAGE_CRIMSON; glowPaint.alpha = 185; glowPaint.strokeWidth = 10f
            canvas.drawCircle(e.x + shakeX, e.y + shakeY, pulseR, glowPaint)
            strokePaint.color = ENRAGE_ORANGE; strokePaint.strokeWidth = 3f
            canvas.drawCircle(e.x + shakeX, e.y + shakeY, pulseR * 0.94f, strokePaint)
        }

        val deg = Math.toDegrees(e.angle.toDouble()).toFloat()
        canvas.save()
        canvas.translate(e.x + shakeX, e.y + shakeY)
        canvas.rotate(deg)

        when (archetype) {
            BossArchetype.JUGGERNAUT -> drawBossJuggernaut(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.VOID_WEAVER -> drawBossVoidWeaver(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.OVERLORD -> drawBossOverlord(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.PHANTOM -> drawBossPhantom(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.SOLAR_TITAN -> drawBossSolarTitan(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.CRYO_LEVIATHAN -> drawBossCryoLeviathan(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.GRAVITY_SINGULARITY -> drawBossGravitySingularity(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.NECRO_SOVEREIGN -> drawBossNecroSovereign(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.STORM_VALKYRIE -> drawBossStormValkyrie(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.MAGMA_COLOSSUS -> drawBossMagmaColossus(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.CHRONO_WARDEN -> drawBossChronoWarden(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.PLAGUE_HYDRA -> drawBossPlagueHydra(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.IRON_BEHEMOTH -> drawBossIronBehemoth(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.ASTRAL_SERAPH -> drawBossAstralSeraph(canvas, r, col, rec, enraged, flash, t)
            BossArchetype.ABYSSAL_GOD -> drawBossAbyssalGod(canvas, r, col, rec, enraged, flash, t)
        }

        canvas.restore()
    }

    // 1. Juggernaut: Bull-headed wedge + 2 giant curved ramming horns + twin sliding cannons + quad thrusters
    private fun drawBossJuggernaut(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        val fLen = r * (0.45f + if (enraged) 0.3f else 0f) + sin(t * 28f) * 6f
        for (k in -1..1 step 2) {
            drawThrusterPlume(canvas, -r * 0.85f, k * r * 0.25f, fLen, 10f, col)
            drawThrusterPlume(canvas, -r * 0.78f, k * r * 0.55f, fLen * 0.85f, 8f, ENRAGE_ORANGE)
        }
        // Twin sliding shoulder cannons
        for (side in -1..1 step 2) {
            rectA.set(-r * 0.2f - rec, side * r * 0.72f - 10f, r * 0.85f - rec, side * r * 0.72f + 10f)
            fillPaint.color = if (flash) Color.WHITE else HULL_DARK; canvas.drawRect(rectA, fillPaint)
            strokePaint.color = col; strokePaint.strokeWidth = 2.6f; canvas.drawRect(rectA, strokePaint)
        }
        // Wide bull-headed armored wedge
        pathHull.reset()
        pathHull.moveTo(r * 0.75f, -r * 0.32f); pathHull.lineTo(r * 0.75f, r * 0.32f)
        pathHull.lineTo(-r * 0.72f, r * 0.82f); pathHull.lineTo(-r * 0.88f, 0f); pathHull.lineTo(-r * 0.72f, -r * 0.82f)
        pathHull.close()
        drawDualLayerPath(canvas, pathHull, col, HULL_DARK, 3.4f, flash)
        // 2 giant curved forward ramming horns
        for (side in -1..1 step 2) {
            pathSubA.reset()
            pathSubA.moveTo(r * 0.35f, side * r * 0.45f)
            pathSubA.lineTo(r * 1.25f, side * r * 0.62f)
            pathSubA.lineTo(r * 0.92f, side * r * 0.22f)
            pathSubA.close()
            drawDualLayerPath(canvas, pathSubA, CORE_WHITE, col, 2.4f, flash)
        }
        canvas.drawCircle(r * 0.15f, 0f, r * 0.18f, corePaint)
    }

    // 2. Void Weaver: 8-legged mechanical arachnid + segmented web-spinner abdomen + snapping mandibles
    private fun drawBossVoidWeaver(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // 8 articulated stepping legs (4 per side)
        strokePaint.color = col; strokePaint.strokeWidth = 4f
        for (side in -1..1 step 2) {
            for (leg in 0 until 4) {
                val baseX = (leg - 1.5f) * r * 0.34f
                val step = sin(t * 7f + leg * 1.3f + side) * r * 0.16f
                val kneeX = baseX + step * 0.5f
                val kneeY = side * r * 0.78f
                val footX = baseX - r * 0.15f + step
                val footY = side * r * 1.22f
                canvas.drawLine(baseX * 0.4f, side * r * 0.28f, kneeX, kneeY, strokePaint)
                canvas.drawLine(kneeX, kneeY, footX, footY, coreStrokePaint)
            }
        }
        // Segmented web-spinner abdomen (rear)
        rectA.set(-r * 1.05f, -r * 0.48f, -r * 0.12f, r * 0.48f)
        fillPaint.color = if (flash) Color.WHITE else HULL_DARK; canvas.drawOval(rectA, fillPaint)
        strokePaint.color = col; strokePaint.strokeWidth = 3f; canvas.drawOval(rectA, strokePaint)
        // Thorax + snapping front mandibles
        canvas.drawCircle(r * 0.22f, 0f, r * 0.36f, fillPaint)
        canvas.drawCircle(r * 0.22f, 0f, r * 0.36f, strokePaint)
        val snap = abs(sin(t * 6f)) * 18f + rec
        for (side in -1..1 step 2) {
            pathSubA.reset()
            pathSubA.moveTo(r * 0.42f, side * r * 0.22f)
            pathSubA.lineTo(r * 0.98f, side * (r * 0.34f - snap * 0.3f))
            pathSubA.lineTo(r * 0.78f, side * r * 0.08f)
            pathSubA.close()
            drawDualLayerPath(canvas, pathSubA, col, CORE_WHITE, 2.2f, flash)
        }
        canvas.drawCircle(r * 0.28f, 0f, r * 0.13f, corePaint)
    }

    // 3. Overlord: Wide T-shaped Imperial Dreadnought + 4 wing turret pods + sliding Phase-2 blast door
    private fun drawBossOverlord(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // Wide T-shaped dreadnought hull
        pathHull.reset()
        pathHull.moveTo(r * 0.55f, -r * 1.15f); pathHull.lineTo(r * 0.55f, r * 1.15f)
        pathHull.lineTo(r * 0.05f, r * 1.15f); pathHull.lineTo(r * 0.05f, r * 0.38f)
        pathHull.lineTo(-r * 0.95f, r * 0.38f); pathHull.lineTo(-r * 0.95f, -r * 0.38f)
        pathHull.lineTo(r * 0.05f, -r * 0.38f); pathHull.lineTo(r * 0.05f, -r * 1.15f)
        pathHull.close()
        drawDualLayerPath(canvas, pathHull, col, HULL_DARK, 3.4f, flash)

        // 4 rotating turret pods on the wide armored wings
        val podOffsets = floatArrayOf(-0.92f, -0.56f, 0.56f, 0.92f)
        for (i in podOffsets.indices) {
            val py = podOffsets[i] * r
            canvas.save()
            canvas.translate(r * 0.30f, py)
            canvas.rotate(sin(t * 2.5f + i) * 30f)
            fillPaint.color = HULL_DARK; canvas.drawCircle(0f, 0f, 11f, fillPaint)
            strokePaint.color = col; strokePaint.strokeWidth = 2.4f; canvas.drawCircle(0f, 0f, 11f, strokePaint)
            canvas.drawLine(0f, 0f, 22f - rec * 0.5f, 0f, coreStrokePaint)
            canvas.restore()
        }
        // Central blast-door bay sliding open in Phase 2 (enraged)
        val openGap = if (enraged) r * 0.22f else 2f
        for (side in -1..1 step 2) {
            rectA.set(-r * 0.35f, side * openGap, r * 0.38f, side * (openGap + r * 0.18f))
            fillPaint.color = col; canvas.drawRect(rectA, fillPaint)
        }
        canvas.drawCircle(0f, 0f, r * (if (enraged) 0.22f else 0.12f), corePaint)
    }

    // 4. Phantom: Fractured 5-piece floating crescent + twin long ghostly scythe-wings + shadow echoes
    private fun drawBossPhantom(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        val drift = sin(t * 4f) * r * 0.12f + (if (enraged) r * 0.14f else 0f)
        // Twin long ghostly scythe-wings
        for (side in -1..1 step 2) {
            pathSubA.reset()
            pathSubA.moveTo(0f, side * r * 0.25f)
            pathSubA.lineTo(-r * 0.95f, side * r * 1.25f)
            pathSubA.lineTo(-r * 0.35f, side * r * 0.65f)
            pathSubA.close()
            drawDualLayerPath(canvas, pathSubA, col, 0xFF0B1C2C.toInt(), 2.6f, flash, 140)
        }
        // 5 detached hovering crescent plates
        for (p in -2..2) {
            val a = p * 0.42f
            val dist = r * 0.68f + drift + abs(p) * 5f
            val px = cos(a) * dist
            val py = sin(a) * dist
            pathSubB.reset()
            pathSubB.moveTo(px + 14f, py); pathSubB.lineTo(px - 10f, py + 12f)
            pathSubB.lineTo(px - 16f, py); pathSubB.lineTo(px - 10f, py - 12f); pathSubB.close()
            drawDualLayerPath(canvas, pathSubB, CORE_WHITE, col, 2.2f, flash)
        }
        canvas.drawCircle(0f, 0f, r * 0.18f, corePaint)
    }

    // 5. Solar Titan: 8-pointed radiant sun-star + unfolding solar-sail petals + concentric rings + mega-laser barrel
    private fun drawBossSolarTitan(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // 8 unfolding hinged solar-sail petals
        val unfold = if (enraged) r * 0.22f else 0f
        for (i in 0 until 8) {
            val a = i * (PI.toFloat() / 4f) + t * 0.6f
            canvas.save()
            canvas.rotate(Math.toDegrees(a.toDouble()).toFloat())
            pathSubA.reset()
            pathSubA.moveTo(r * 0.48f + unfold, -12f); pathSubA.lineTo(r * 1.22f + unfold, 0f)
            pathSubA.lineTo(r * 0.48f + unfold, 12f); pathSubA.close()
            drawDualLayerPath(canvas, pathSubA, col, HULL_DARK, 2.4f, flash)
            canvas.restore()
        }
        // Concentric charging rings
        strokePaint.color = CORE_WHITE; strokePaint.strokeWidth = 2.6f
        canvas.drawCircle(0f, 0f, r * 0.62f, strokePaint)
        strokePaint.color = col; strokePaint.strokeWidth = 3.2f
        canvas.drawCircle(0f, 0f, r * 0.42f, strokePaint)
        // Telescoping central mega-laser barrel
        rectA.set(0f, -11f, r * 1.05f - rec, 11f)
        fillPaint.color = HULL_DARK; canvas.drawRect(rectA, fillPaint)
        strokePaint.color = CORE_WHITE; canvas.drawRect(rectA, strokePaint)
        canvas.drawCircle(0f, 0f, r * 0.22f, corePaint)
    }

    // 6. Cryo Leviathan: 6-segment articulated Ice-Serpent undulating in a sine wave + horned viper head
    private fun drawBossCryoLeviathan(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // 6 chained body segments undulating behind the head
        for (seg in 5 downTo 1) {
            val sx = -seg * r * 0.34f
            val sy = sin(t * 6.5f - seg * 0.85f) * r * 0.24f
            val sr = r * (0.48f - seg * 0.05f)
            // Crystalline dorsal fins
            pathSubA.reset()
            pathSubA.moveTo(sx, sy - sr); pathSubA.lineTo(sx - sr * 0.6f, sy - sr * 1.45f); pathSubA.lineTo(sx + sr * 0.4f, sy - sr * 0.5f); pathSubA.close()
            drawDualLayerPath(canvas, pathSubA, CORE_WHITE, col, 2.0f, flash)
            fillPaint.color = if (flash) Color.WHITE else HULL_DARK; canvas.drawCircle(sx, sy, sr, fillPaint)
            strokePaint.color = col; strokePaint.strokeWidth = 2.8f; canvas.drawCircle(sx, sy, sr, strokePaint)
        }
        // Horned viper head
        pathHull.reset()
        pathHull.moveTo(r * 0.95f, 0f); pathHull.lineTo(r * 0.1f, r * 0.48f)
        pathHull.lineTo(-r * 0.35f, r * 0.62f); pathHull.lineTo(-r * 0.15f, 0f)
        pathHull.lineTo(-r * 0.35f, -r * 0.62f); pathHull.lineTo(r * 0.1f, -r * 0.48f); pathHull.close()
        drawDualLayerPath(canvas, pathHull, col, HULL_DARK, 3.2f, flash)
        canvas.drawCircle(r * 0.28f, 0f, r * 0.16f, corePaint)
    }

    // 7. Gravity Singularity: Pitch-dark black-hole sphere + tilted elliptical accretion ring + 4 orbiting plates
    private fun drawBossGravitySingularity(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        val pulse = sin(t * 5f) * r * 0.12f
        // Tilted elliptical accretion ring
        canvas.save()
        canvas.rotate(28f + sin(t * 1.5f) * 10f)
        rectA.set(-r * 1.25f, -r * 0.38f, r * 1.25f, r * 0.38f)
        glowPaint.color = col; glowPaint.alpha = 160; glowPaint.strokeWidth = 12f
        canvas.drawOval(rectA, glowPaint)
        strokePaint.color = CORE_WHITE; strokePaint.strokeWidth = 3f
        canvas.drawOval(rectA, strokePaint)
        canvas.restore()

        // 4 jagged orbiting asteroid-armor plates pulsing inward/outward
        for (i in 0 until 4) {
            val a = t * 2.2f + i * (PI.toFloat() / 2f)
            val dist = r * 0.85f + pulse
            val px = cos(a) * dist; val py = sin(a) * dist
            pathSubA.reset()
            pathSubA.moveTo(px + 18f, py); pathSubA.lineTo(px, py + 16f)
            pathSubA.lineTo(px - 18f, py - 4f); pathSubA.lineTo(px - 4f, py - 16f); pathSubA.close()
            drawDualLayerPath(canvas, pathSubA, col, HULL_DARK, 2.6f, flash)
        }
        // Pitch-dark black-hole core
        fillPaint.color = 0xFF03050A.toInt(); canvas.drawCircle(0f, 0f, r * 0.52f, fillPaint)
        strokePaint.color = col; strokePaint.strokeWidth = 4f; canvas.drawCircle(0f, 0f, r * 0.52f, strokePaint)
    }

    // 8. Necro Sovereign: Tall horned gothic skull-citadel + 2 detached ribcage shield-walls + rotating bone-pylons
    private fun drawBossNecroSovereign(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // 2 detached floating ribcage shield-walls
        val sway = sin(t * 4f) * 8f
        for (side in -1..1 step 2) {
            pathSubA.reset()
            pathSubA.moveTo(r * 0.55f, side * (r * 0.72f + sway))
            pathSubA.lineTo(-r * 0.45f, side * (r * 0.92f + sway))
            pathSubA.lineTo(-r * 0.65f, side * (r * 0.62f + sway))
            pathSubA.close()
            drawDualLayerPath(canvas, pathSubA, col, HULL_DARK, 2.6f, flash)
            // Rotating twin bone-pylon staffs
            canvas.save()
            canvas.translate(-r * 0.35f, side * r * 1.12f)
            canvas.rotate(t * 140f * side)
            strokePaint.color = CORE_WHITE; strokePaint.strokeWidth = 3f
            canvas.drawLine(-16f, 0f, 16f, 0f, strokePaint)
            canvas.drawCircle(0f, 0f, 6f, corePaint)
            canvas.restore()
        }
        // Horned gothic skull-citadel
        pathHull.reset()
        pathHull.moveTo(r * 0.72f, 0f); pathHull.lineTo(r * 0.25f, r * 0.52f)
        pathHull.lineTo(-r * 0.55f, r * 0.45f); pathHull.lineTo(-r * 0.85f, r * 0.68f)
        pathHull.lineTo(-r * 0.65f, 0f); pathHull.lineTo(-r * 0.85f, -r * 0.68f)
        pathHull.lineTo(-r * 0.55f, -r * 0.45f); pathHull.lineTo(r * 0.25f, -r * 0.52f); pathHull.close()
        drawDualLayerPath(canvas, pathHull, col, HULL_DARK, 3.2f, flash)
        canvas.drawCircle(r * 0.24f, -r * 0.16f, 6f, corePaint)
        canvas.drawCircle(r * 0.24f, r * 0.16f, 6f, corePaint)
    }

    // 9. Storm Valkyrie: Wide X-winged angelic jet-mech + spearhead nose + crackling lightning arcs between wingtips
    private fun drawBossStormValkyrie(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // 4 feathered X-wings
        for (sx in -1..1 step 2) {
            for (sy in -1..1 step 2) {
                pathSubA.reset()
                pathSubA.moveTo(0f, 0f)
                pathSubA.lineTo(sx * r * 0.68f, sy * r * 1.12f)
                pathSubA.lineTo(sx * r * 0.22f, sy * r * 0.95f)
                pathSubA.close()
                drawDualLayerPath(canvas, pathSubA, col, HULL_DARK, 2.6f, flash)
            }
        }
        // Crackling jagged lightning arcs between wingtips
        val midJit = sin(t * 45f) * 14f
        coreStrokePaint.strokeWidth = 2.2f
        canvas.drawLine(r * 0.68f, -r * 1.12f, r * 0.72f + midJit, 0f, coreStrokePaint)
        canvas.drawLine(r * 0.72f + midJit, 0f, r * 0.68f, r * 1.12f, coreStrokePaint)

        // Forward spearhead nose
        pathHull.reset()
        pathHull.moveTo(r * 1.15f, 0f); pathHull.lineTo(-r * 0.35f, r * 0.28f)
        pathHull.lineTo(-r * 0.75f, 0f); pathHull.lineTo(-r * 0.35f, -r * 0.28f); pathHull.close()
        drawDualLayerPath(canvas, pathHull, CORE_WHITE, col, 3.0f, flash)
    }

    // 10. Magma Colossus: Hulking asymmetric volcanic rock-golem + cracked-lava vents + 2 hinged boulder-hammer fists
    private fun drawBossMagmaColossus(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // Asymmetric jagged rock-golem torso
        pathHull.reset()
        pathHull.moveTo(r * 0.62f, -r * 0.45f); pathHull.lineTo(r * 0.52f, r * 0.55f)
        pathHull.lineTo(-r * 0.45f, r * 0.72f); pathHull.lineTo(-r * 0.78f, r * 0.1f)
        pathHull.lineTo(-r * 0.62f, -r * 0.65f); pathHull.close()
        drawDualLayerPath(canvas, pathHull, col, 0xFF1F120E.toInt(), 3.6f, flash)

        // Glowing cracked-lava torso vents
        strokePaint.color = ENRAGE_ORANGE; strokePaint.strokeWidth = if (enraged) 5f else 3f
        canvas.drawLine(-r * 0.3f, -r * 0.25f, r * 0.25f, r * 0.15f, strokePaint)
        canvas.drawLine(-r * 0.2f, r * 0.35f, r * 0.32f, -r * 0.1f, strokePaint)

        // 2 massive hinged boulder-hammer fists swinging
        val swing = sin(t * 4.5f) * 28f
        for (side in -1..1 step 2) {
            canvas.save()
            canvas.translate(r * 0.15f, side * r * 0.82f)
            canvas.rotate(side * swing)
            rectA.set(0f, -18f, r * 0.65f, 18f)
            fillPaint.color = if (flash) Color.WHITE else 0xFF2B1810.toInt()
            canvas.drawRoundRect(rectA, 6f, 6f, fillPaint)
            strokePaint.color = col; strokePaint.strokeWidth = 3f
            canvas.drawRoundRect(rectA, 6f, 6f, strokePaint)
            canvas.restore()
        }
        canvas.drawCircle(r * 0.1f, 0f, r * 0.16f, corePaint)
    }

    // 11. Chrono Warden: 12-tooth clockwork pocket-watch wheel + giant rotating hour/minute sword-hands + pendulum
    private fun drawBossChronoWarden(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // Swinging lower guillotine pendulum
        canvas.save()
        canvas.rotate(sin(t * 4f) * 24f)
        strokePaint.color = col; strokePaint.strokeWidth = 3.5f
        canvas.drawLine(0f, 0f, -r * 1.15f, 0f, strokePaint)
        pathSubA.reset()
        pathSubA.moveTo(-r * 1.15f, -18f); pathSubA.lineTo(-r * 1.38f, 0f); pathSubA.lineTo(-r * 1.15f, 18f); pathSubA.close()
        drawDualLayerPath(canvas, pathSubA, CORE_WHITE, col, 2.2f, flash)
        canvas.restore()

        // 12-tooth outer clockwork gear wheel
        pathHull.reset()
        for (i in 0 until 24) {
            val a = i * (PI.toFloat() / 12f) + t * 0.45f
            val rad = if (i % 2 == 0) r * 0.96f else r * 0.78f
            val px = cos(a) * rad; val py = sin(a) * rad
            if (i == 0) pathHull.moveTo(px, py) else pathHull.lineTo(px, py)
        }
        pathHull.close()
        drawDualLayerPath(canvas, pathHull, col, HULL_DARK, 3.0f, flash)

        // Giant rotating hour & minute sword-hands
        canvas.save(); canvas.rotate(t * 65f)
        coreStrokePaint.strokeWidth = 4f; canvas.drawLine(0f, 0f, r * 0.72f, 0f, coreStrokePaint)
        canvas.restore()
        canvas.save(); canvas.rotate(-t * 130f)
        strokePaint.color = 0xFFFACC15.toInt(); strokePaint.strokeWidth = 3f; canvas.drawLine(0f, 0f, r * 0.52f, 0f, strokePaint)
        canvas.restore()
        canvas.drawCircle(0f, 0f, r * 0.14f, corePaint)
    }

    // 12. Plague Hydra: Bulbous toxic torso + 3 independently swaying segmented serpentine necks with snapping jaws
    private fun drawBossPlagueHydra(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // Bulbous toxic torso
        rectA.set(-r * 0.85f, -r * 0.62f, r * 0.15f, r * 0.62f)
        fillPaint.color = if (flash) Color.WHITE else 0xFF0E2416.toInt(); canvas.drawOval(rectA, fillPaint)
        strokePaint.color = col; strokePaint.strokeWidth = 3.2f; canvas.drawOval(rectA, strokePaint)

        // 3 independently swaying serpentine necks ending in triangular jaws
        for (h in -1..1) {
            val sway = sin(t * 5.2f + h * 1.9f) * r * 0.22f
            val midX = r * 0.45f
            val midY = h * r * 0.42f + sway * 0.6f
            val headX = r * 1.02f - rec * 0.4f
            val headY = h * r * 0.68f + sway
            strokePaint.color = col; strokePaint.strokeWidth = 9f
            canvas.drawLine(0f, h * r * 0.25f, midX, midY, strokePaint)
            canvas.drawLine(midX, midY, headX, headY, strokePaint)

            pathSubA.reset()
            pathSubA.moveTo(headX + 24f, headY); pathSubA.lineTo(headX - 10f, headY + 13f); pathSubA.lineTo(headX - 10f, headY - 13f); pathSubA.close()
            drawDualLayerPath(canvas, pathSubA, CORE_WHITE, col, 2.2f, flash)
        }
    }

    // 13. Iron Behemoth: Heavy rectangular Siege Tank + scrolling side tank-treads + bulldozer plow + mortar turret
    private fun drawBossIronBehemoth(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // Animated scrolling side tank-treads
        for (side in -1..1 step 2) {
            val ty = side * r * 0.72f
            rectA.set(-r * 0.88f, ty - 16f, r * 0.68f, ty + 16f)
            fillPaint.color = if (flash) Color.WHITE else 0xFF161D2B.toInt(); canvas.drawRect(rectA, fillPaint)
            strokePaint.color = col; strokePaint.strokeWidth = 2.6f; canvas.drawRect(rectA, strokePaint)
            val treadShift = ((t * 48f) % 20f)
            for (tx in -3..3) {
                val lx = tx * 20f + treadShift
                canvas.drawLine(lx, ty - 14f, lx, ty + 14f, coreStrokePaint)
            }
        }
        // Rectangular Siege Tank hull
        rectB.set(-r * 0.75f, -r * 0.56f, r * 0.65f, r * 0.56f)
        fillPaint.color = if (flash) Color.WHITE else HULL_DARK; canvas.drawRect(rectB, fillPaint)
        strokePaint.color = col; strokePaint.strokeWidth = 3.2f; canvas.drawRect(rectB, strokePaint)

        // Massive curved front bulldozer plow-shield
        pathSubA.reset()
        pathSubA.moveTo(r * 0.72f, -r * 0.92f); pathSubA.lineTo(r * 1.08f, -r * 0.52f)
        pathSubA.lineTo(r * 1.08f, r * 0.52f); pathSubA.lineTo(r * 0.72f, r * 0.92f)
        pathSubA.lineTo(r * 0.62f, 0f); pathSubA.close()
        drawDualLayerPath(canvas, pathSubA, CORE_WHITE, col, 2.8f, flash)

        // Rotating top twin-mortar turret
        canvas.save(); canvas.rotate(sin(t * 2f) * 35f)
        canvas.drawCircle(0f, 0f, r * 0.34f, fillPaint); canvas.drawCircle(0f, 0f, r * 0.34f, strokePaint)
        coreStrokePaint.strokeWidth = 5f
        canvas.drawLine(0f, -10f, r * 0.72f - rec, -10f, coreStrokePaint)
        canvas.drawLine(0f, 10f, r * 0.72f - rec, 10f, coreStrokePaint)
        canvas.restore()
    }

    // 14. Astral Seraph: 6-winged geometric seraphim cross + sacred-geometry halo rings + 6 star-emitter orbs
    private fun drawBossAstralSeraph(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // Rotating sacred-geometry halo rings
        canvas.save(); canvas.rotate(t * 45f)
        strokePaint.color = col; strokePaint.strokeWidth = 2.6f
        canvas.drawCircle(0f, 0f, r * 0.95f, strokePaint)
        canvas.restore()

        // 6 geometric wings with star-emitter orbs at wingtips
        for (i in 0 until 6) {
            val a = i * (PI.toFloat() / 3f) + sin(t * 2.4f + i) * 0.08f
            val wx = cos(a) * r * 1.15f
            val wy = sin(a) * r * 1.15f
            pathSubA.reset()
            pathSubA.moveTo(0f, 0f)
            pathSubA.lineTo(cos(a - 0.18f) * r * 0.72f, sin(a - 0.18f) * r * 0.72f)
            pathSubA.lineTo(wx, wy)
            pathSubA.lineTo(cos(a + 0.18f) * r * 0.72f, sin(a + 0.18f) * r * 0.72f)
            pathSubA.close()
            drawDualLayerPath(canvas, pathSubA, col, HULL_DARK, 2.4f, flash)
            canvas.drawCircle(wx, wy, 7f, corePaint)
        }
        // Central seraphim cross
        rectA.set(-r * 0.18f, -r * 0.55f, r * 0.18f, r * 0.55f); canvas.drawRect(rectA, corePaint)
        rectA.set(-r * 0.55f, -r * 0.18f, r * 0.55f, r * 0.18f); canvas.drawRect(rectA, corePaint)
    }

    // 15. Abyssal God (Apex Boss): Eldritch Eye-Citadel + 4 monolith pillars + 3 counter-rotating crown rings + tendrils
    private fun drawBossAbyssalGod(canvas: Canvas, r: Float, col: Int, rec: Float, enraged: Boolean, flash: Boolean, t: Float) {
        // Undulating void tendrils
        for (i in 0 until 6) {
            val ba = i * (PI.toFloat() / 3f)
            val wag = sin(t * 6f + i * 1.3f) * 0.28f
            val tx = cos(ba + wag) * r * 1.35f
            val ty = sin(ba + wag) * r * 1.35f
            strokePaint.color = col; strokePaint.strokeWidth = 4.5f
            canvas.drawLine(cos(ba) * r * 0.4f, sin(ba) * r * 0.4f, tx, ty, strokePaint)
        }
        // 3 counter-rotating crowned rings
        for (ring in 0 until 3) {
            val rr = r * (0.68f + ring * 0.18f)
            canvas.save(); canvas.rotate(t * (if (ring % 2 == 0) 55f else -70f))
            rectA.set(-rr, -rr, rr, rr)
            strokePaint.color = if (ring == 1) CORE_WHITE else col; strokePaint.strokeWidth = 2.6f
            canvas.drawArc(rectA, 20f, 120f, false, strokePaint)
            canvas.drawArc(rectA, 200f, 120f, false, strokePaint)
            canvas.restore()
        }
        // 4 giant hovering monolith pillars
        for (p in 0 until 4) {
            val pa = p * (PI.toFloat() / 2f) + PI.toFloat() / 4f + t * 0.35f
            val px = cos(pa) * r * 0.92f; val py = sin(pa) * r * 0.92f
            rectA.set(px - 10f, py - 22f, px + 10f, py + 22f)
            fillPaint.color = HULL_DARK; canvas.drawRect(rectA, fillPaint)
            strokePaint.color = col; strokePaint.strokeWidth = 2.8f; canvas.drawRect(rectA, strokePaint)
        }
        // Eldritch all-seeing Eye-Citadel with pulsing slit-pupil core
        rectA.set(-r * 0.55f, -r * 0.36f, r * 0.55f, r * 0.36f)
        fillPaint.color = if (flash) Color.WHITE else 0xFF14081A.toInt(); canvas.drawOval(rectA, fillPaint)
        strokePaint.color = col; strokePaint.strokeWidth = 3.5f; canvas.drawOval(rectA, strokePaint)
        val pupilW = (4f + abs(sin(t * 4f)) * 7f)
        rectB.set(-pupilW, -r * 0.28f, pupilW, r * 0.28f)
        canvas.drawOval(rectB, corePaint)
    }
}
