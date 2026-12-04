package com.unexus.voidcore.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Multi-part articulated character, enemy, boss, chest, and custom UI icon renderer.
 * Pre-allocates all Paint, Path, and RectF instances to guarantee zero per-frame GC allocations.
 */
class SpriteModels {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x66000000
    }
    private val telegraphFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val telegraphStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
    }

    private val hullGrad = LinearGradient(
        -24f, -24f, 24f, 24f,
        intArrayOf(0xFF475569.toInt(), 0xFF1E293B.toInt(), 0xFF0F172A.toInt()),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP
    )
    private val dreadGrad = LinearGradient(
        -36f, -36f, 36f, 36f,
        intArrayOf(0xFF7E22CE.toInt(), 0xFF4C1D95.toInt(), 0xFF1E1B4B.toInt()),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP
    )
    private val goldGrad = LinearGradient(
        -24f, -24f, 24f, 24f,
        intArrayOf(0xFFFEF08A.toInt(), 0xFFF59E0B.toInt(), 0xFFB45309.toInt()),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP
    )

    private val pathA = Path()
    private val pathB = Path()
    private val rectA = RectF()

    fun drawHero(canvas: Canvas, engine: GameEngine, timeSec: Float) {
        val x = engine.playerX
        val y = engine.playerY
        val speedMag = hypot(engine.playerVx, engine.playerVy)
        val moveRatio = (speedMag / engine.moveSpeed.coerceAtLeast(1f)).coerceIn(0f, 1.4f)
        val isGold = engine.isOverdriveActive
        val accent = if (isGold) 0xFFF59E0B.toInt() else engine.playerClass.accentColor

        // Ground contact shadow
        canvas.drawOval(x - 24f, y - 10f, x + 24f, y + 26f, shadowPaint)

        // Overdrive or Shield aura
        if (isGold) {
            stroke.color = 0xAAFEF08A.toInt()
            stroke.strokeWidth = 4f
            canvas.drawCircle(x, y, 42f + sin(timeSec * 14f) * 3f, stroke)
        }
        if (engine.shieldActive) {
            stroke.color = 0xCC38BDF8.toInt()
            stroke.strokeWidth = 3.5f
            canvas.drawCircle(x, y, engine.playerRadius + 12f, stroke)
        }

        // Body chassis
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(Math.toDegrees(engine.playerAngle.toDouble()).toFloat())
        canvas.scale(engine.squashX, engine.squashY)

        // Animated thruster flames
        val flameLen = 14f + moveRatio * 22f + sin(timeSec * 45f) * 4f
        fill.shader = null
        fill.color = if (isGold) 0xCCFB923C.toInt() else 0xCC06B6D4.toInt()
        pathA.reset()
        pathA.moveTo(-14f, -9f)
        pathA.lineTo(-14f - flameLen, -5f)
        pathA.lineTo(-14f, -1f)
        pathA.close()
        canvas.drawPath(pathA, fill)

        pathA.reset()
        pathA.moveTo(-14f, 1f)
        pathA.lineTo(-14f - flameLen, 5f)
        pathA.lineTo(-14f, 9f)
        pathA.close()
        canvas.drawPath(pathA, fill)

        fill.color = Color.WHITE
        canvas.drawCircle(-15f, -5f, 3.5f, fill)
        canvas.drawCircle(-15f, 5f, 3.5f, fill)

        // Swept stabilizer wings (distinct per HeroClass)
        val bank = engine.bankAmount * 5f
        fill.color = if (engine.playerHitFlash > 0f) Color.WHITE else 0xFF1E293B.toInt()
        when (engine.playerClass) {
            HeroClass.PHANTOM -> {
                // Sleek sharp delta-wing stealth chassis
                pathA.reset()
                pathA.moveTo(16f, -6f)
                pathA.lineTo(-22f, -32f - bank)
                pathA.lineTo(-14f, -8f)
                pathA.close()
                canvas.drawPath(pathA, fill)

                pathB.reset()
                pathB.moveTo(16f, 6f)
                pathB.lineTo(-22f, 32f - bank)
                pathB.lineTo(-14f, 8f)
                pathB.close()
                canvas.drawPath(pathB, fill)
            }
            HeroClass.TITAN -> {
                // Heavy armored dreadnought shoulder pauldrons
                rectA.set(-18f, -30f - bank * 0.4f, 12f, -12f - bank * 0.4f)
                canvas.drawRoundRect(rectA, 5f, 5f, fill)
                stroke.color = accent
                stroke.strokeWidth = 2.2f
                canvas.drawRoundRect(rectA, 5f, 5f, stroke)

                rectA.set(-18f, 12f - bank * 0.4f, 12f, 30f - bank * 0.4f)
                canvas.drawRoundRect(rectA, 5f, 5f, fill)
                canvas.drawRoundRect(rectA, 5f, 5f, stroke)
            }
            HeroClass.VANGUARD -> {
                pathA.reset()
                pathA.moveTo(6f, -10f)
                pathA.lineTo(-16f, -26f - bank)
                pathA.lineTo(-20f, -16f - bank * 0.5f)
                pathA.lineTo(-10f, -6f)
                pathA.close()
                canvas.drawPath(pathA, fill)

                pathB.reset()
                pathB.moveTo(6f, 10f)
                pathB.lineTo(-16f, 26f - bank)
                pathB.lineTo(-20f, 16f - bank * 0.5f)
                pathB.lineTo(-10f, 6f)
                pathB.close()
                canvas.drawPath(pathB, fill)
            }
        }

        if (engine.playerClass != HeroClass.TITAN) {
            stroke.color = accent
            stroke.strokeWidth = 2f
            canvas.drawPath(pathA, stroke)
            canvas.drawPath(pathB, stroke)
        }

        // Titanium armored hull
        if (engine.playerHitFlash > 0f) {
            fill.shader = null
            fill.color = Color.WHITE
        } else {
            fill.shader = hullGrad
        }
        pathA.reset()
        pathA.moveTo(26f, 0f)
        pathA.lineTo(8f, 14f)
        pathA.lineTo(-15f, 12f)
        pathA.lineTo(-18f, 0f)
        pathA.lineTo(-15f, -12f)
        pathA.lineTo(8f, -14f)
        pathA.close()
        canvas.drawPath(pathA, fill)
        fill.shader = null

        // Specular rim & panel seams
        stroke.color = 0xFF94A3B8.toInt()
        stroke.strokeWidth = 1.6f
        canvas.drawPath(pathA, stroke)
        canvas.drawLine(-10f, -7f, 6f, -7f, stroke)
        canvas.drawLine(-10f, 7f, 6f, 7f, stroke)

        // Glowing cockpit visor
        fill.color = accent
        pathA.reset()
        pathA.moveTo(18f, 0f)
        pathA.lineTo(5f, 6f)
        pathA.lineTo(-2f, 0f)
        pathA.lineTo(5f, -6f)
        pathA.close()
        canvas.drawPath(pathA, fill)
        fill.color = Color.WHITE
        canvas.drawCircle(7f, 0f, 2.8f, fill)

        canvas.restore()

        // Twin articulated energy cannons (independently rotated toward target, with recoil + muzzle flash)
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(Math.toDegrees(engine.cannonAngle.toDouble()).toFloat())
        val recoil = engine.cannonRecoil * 8f

        for (side in -1..1 step 2) {
            val cy = side * 14f
            fill.color = 0xFF334155.toInt()
            rectA.set(4f - recoil, cy - 3.5f, 24f - recoil, cy + 3.5f)
            canvas.drawRoundRect(rectA, 2f, 2f, fill)
            stroke.color = accent
            stroke.strokeWidth = 1.5f
            canvas.drawRoundRect(rectA, 2f, 2f, stroke)

            if (engine.muzzleFlashTimer > 0f) {
                fill.color = Color.WHITE
                canvas.drawCircle(26f - recoil, cy, 5.5f, fill)
                fill.color = accent
                canvas.drawCircle(28f - recoil, cy, 3.5f, fill)
            }
        }
        canvas.restore()
    }

    fun drawEnemy(canvas: Canvas, e: Enemy, timeSec: Float) {
        val flash = e.hitFlash > 0f
        val slow = e.slowTimer > 0f

        // Ground telegraphs first (underneath units)
        if (e.type == EnemyType.DASHER && e.actionState == 1) {
            val prog = (1f - (e.stateTimer / 0.70f)).coerceIn(0f, 1f)
            telegraphFill.color = Color.argb((40 + prog * 90).toInt(), 239, 68, 68)
            val dx = e.targetX - e.x
            val dy = e.targetY - e.y
            val len = max(1f, hypot(dx, dy))
            val nx = -dy / len * 14f
            val ny = dx / len * 14f
            pathA.reset()
            pathA.moveTo(e.x + nx, e.y + ny)
            pathA.lineTo(e.x + dx * prog + nx, e.y + dy * prog + ny)
            pathA.lineTo(e.x + dx * prog - nx, e.y + dy * prog - ny)
            pathA.lineTo(e.x - nx, e.y - ny)
            pathA.close()
            canvas.drawPath(pathA, telegraphFill)
            telegraphStroke.color = 0xFFEF4444.toInt()
            canvas.drawLine(e.x, e.y, e.targetX, e.targetY, telegraphStroke)
        } else if (e.type == EnemyType.BOMBER && e.actionState == 1) {
            val prog = (1f - (e.stateTimer / 0.85f)).coerceIn(0f, 1f)
            telegraphFill.color = Color.argb((35 + prog * 85).toInt(), 239, 68, 68)
            canvas.drawCircle(e.x, e.y, 155f * prog, telegraphFill)
            telegraphStroke.color = 0xFFEF4444.toInt()
            canvas.drawCircle(e.x, e.y, 155f, telegraphStroke)
        }

        // Ground shadow
        val r = e.radius
        canvas.drawOval(e.x - r * 0.9f, e.y - r * 0.45f, e.x + r * 0.9f, e.y + r * 1.05f, shadowPaint)

        when (e.type) {
            EnemyType.SWARMER, EnemyType.MINI_SHARD -> drawSwarmer(canvas, e, flash, slow)
            EnemyType.DASHER -> drawDasher(canvas, e, flash, slow)
            EnemyType.TANK -> drawTank(canvas, e, flash, slow)
            EnemyType.SPLITTER -> drawSplitter(canvas, e, flash, slow)
            EnemyType.SNIPER -> drawSniper(canvas, e, flash, slow)
            EnemyType.SHIELDBEARER -> drawShieldbearer(canvas, e, flash, slow, timeSec)
            EnemyType.BOMBER -> drawBomber(canvas, e, flash, slow, timeSec)
            EnemyType.MINI_BOSS, EnemyType.MEGA_BOSS -> drawBoss(canvas, e, flash, slow, timeSec)
        }

        if (e.stunTimer > 0f) {
            stroke.color = 0xCC38BDF8.toInt()
            stroke.strokeWidth = 2.5f
            canvas.drawCircle(e.x, e.y, e.radius + 7f + sin(timeSec * 24f) * 2f, stroke)
        }
    }

    fun drawArenaProp(canvas: Canvas, prop: ArenaProp, timeSec: Float) {
        val x = prop.x
        val y = prop.y
        val pulse = 1f + sin(prop.pulsePhase + timeSec * 2f) * 0.08f
        canvas.drawOval(x - 22f, y - 8f, x + 22f, y + 22f, shadowPaint)

        when (prop.type) {
            PropType.PLASMA_BARREL -> {
                fill.color = 0xFF7C2D12.toInt()
                rectA.set(x - 16f, y - 20f, x + 16f, y + 20f)
                canvas.drawRoundRect(rectA, 6f, 6f, fill)
                stroke.color = 0xFFFB923C.toInt()
                stroke.strokeWidth = 2.5f
                canvas.drawRoundRect(rectA, 6f, 6f, stroke)
                fill.color = 0xFFEF4444.toInt()
                canvas.drawCircle(x, y, 8f * pulse, fill)
            }
            PropType.GIANT_MAGNET -> {
                stroke.color = 0x8806B6D4.toInt()
                stroke.strokeWidth = 3f
                canvas.drawCircle(x, y, 28f * pulse, stroke)
                fill.color = 0xFF0E7490.toInt()
                canvas.drawCircle(x, y, 18f, fill)
                stroke.color = Color.WHITE
                stroke.strokeWidth = 3.5f
                rectA.set(x - 9f, y - 9f, x + 9f, y + 9f)
                canvas.drawArc(rectA, 180f, 180f, false, stroke)
            }
            PropType.EMP_BOMB -> {
                stroke.color = 0x8838BDF8.toInt()
                stroke.strokeWidth = 3f
                canvas.drawCircle(x, y, 28f * pulse, stroke)
                fill.color = 0xFF0284C7.toInt()
                canvas.drawCircle(x, y, 17f, fill)
                fill.color = 0xFFE0F2FE.toInt()
                canvas.drawCircle(x, y, 7f * pulse, fill)
            }
        }
    }

    private fun drawSwarmer(canvas: Canvas, e: Enemy, flash: Boolean, slow: Boolean) {
        val r = e.radius
        val bodyCol = if (flash) Color.WHITE else if (slow) 0xFF38BDF8.toInt() else 0xFF991B1B.toInt()
        val accent = if (flash) Color.WHITE else 0xFFEF4444.toInt()

        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(Math.toDegrees(e.angle.toDouble()).toFloat())

        // 4 skittering mechanical legs
        stroke.color = if (flash) Color.WHITE else 0xFFDC2626.toInt()
        stroke.strokeWidth = 2.6f
        for (i in 0 until 2) {
            val lx = -r * 0.25f + i * r * 0.5f
            val wig = sin(e.animPhase + i * 2.2f) * 5f
            canvas.drawLine(lx, -r * 0.5f, lx - 5f + wig, -r * 1.05f, stroke)
            canvas.drawLine(lx, r * 0.5f, lx - 5f - wig, r * 1.05f, stroke)
        }

        // Snapping crimson mandibles
        val snap = (sin(e.animPhase * 1.6f) * 0.25f + 0.25f) * 6f
        fill.color = accent
        pathA.reset()
        pathA.moveTo(r * 0.6f, -4f)
        pathA.lineTo(r * 1.25f, -7f + snap)
        pathA.lineTo(r * 0.9f, -1f)
        pathA.close()
        canvas.drawPath(pathA, fill)

        pathA.reset()
        pathA.moveTo(r * 0.6f, 4f)
        pathA.lineTo(r * 1.25f, 7f - snap)
        pathA.lineTo(r * 0.9f, 1f)
        pathA.close()
        canvas.drawPath(pathA, fill)

        // Segmented carapace
        fill.color = bodyCol
        rectA.set(-r * 0.85f, -r * 0.6f, r * 0.8f, r * 0.6f)
        canvas.drawOval(rectA, fill)
        stroke.color = accent
        stroke.strokeWidth = 2f
        canvas.drawOval(rectA, stroke)
        canvas.drawLine(-r * 0.2f, -r * 0.55f, -r * 0.2f, r * 0.55f, stroke)

        // Eye sensors
        fill.color = 0xFFFCA5A5.toInt()
        canvas.drawCircle(r * 0.45f, -3.5f, 2.4f, fill)
        canvas.drawCircle(r * 0.45f, 3.5f, 2.4f, fill)

        canvas.restore()
    }

    private fun drawDasher(canvas: Canvas, e: Enemy, flash: Boolean, slow: Boolean) {
        val r = e.radius
        val accent = if (flash) Color.WHITE else if (slow) 0xFF38BDF8.toInt() else 0xFFF59E0B.toInt()
        val crouch = if (e.actionState == 1) 0.78f else 1f

        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(Math.toDegrees(e.angle.toDouble()).toFloat())
        canvas.scale(crouch, 2f - crouch)

        // Vibrating translucent energy wings
        val vib = sin(e.animPhase * 4.5f) * 6f
        fill.color = if (flash) Color.WHITE else 0x55FBBF24
        pathA.reset()
        pathA.moveTo(2f, -6f)
        pathA.lineTo(-r * 0.9f, -r * 1.25f + vib)
        pathA.lineTo(-r * 0.5f, -4f)
        pathA.close()
        canvas.drawPath(pathA, fill)

        pathA.reset()
        pathA.moveTo(2f, 6f)
        pathA.lineTo(-r * 0.9f, r * 1.25f - vib)
        pathA.lineTo(-r * 0.5f, 4f)
        pathA.close()
        canvas.drawPath(pathA, fill)

        // Sleek wasp hull
        fill.color = if (flash) Color.WHITE else 0xFF78350F.toInt()
        pathA.reset()
        pathA.moveTo(r * 1.15f, 0f)
        pathA.lineTo(-r * 0.3f, r * 0.55f)
        pathA.lineTo(-r * 1.1f, 0f)
        pathA.lineTo(-r * 0.3f, -r * 0.55f)
        pathA.close()
        canvas.drawPath(pathA, fill)
        stroke.color = accent
        stroke.strokeWidth = 2.2f
        canvas.drawPath(pathA, stroke)

        // Blade stinger
        fill.color = accent
        canvas.drawCircle(r * 0.55f, 0f, 4f, fill)

        canvas.restore()
    }

    private fun drawTank(canvas: Canvas, e: Enemy, flash: Boolean, slow: Boolean) {
        val r = e.radius
        val hpFrac = (e.hp / e.maxHp).coerceIn(0f, 1f)

        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(Math.toDegrees(e.angle.toDouble()).toFloat())

        // Heavy alternating treads
        val stomp = sin(e.animPhase * 0.8f) * 4f
        fill.color = if (flash) Color.WHITE else 0xFF1E1B4B.toInt()
        rectA.set(-r * 0.8f + stomp, -r * 1.05f, r * 0.7f + stomp, -r * 0.68f)
        canvas.drawRoundRect(rectA, 5f, 5f, fill)
        rectA.set(-r * 0.8f - stomp, r * 0.68f, r * 0.7f - stomp, r * 1.05f)
        canvas.drawRoundRect(rectA, 5f, 5f, fill)

        // Bevelled violet armor hull
        if (flash) {
            fill.shader = null
            fill.color = Color.WHITE
        } else {
            fill.shader = dreadGrad
        }
        rectA.set(-r * 0.85f, -r * 0.82f, r * 0.85f, r * 0.82f)
        canvas.drawRoundRect(rectA, 10f, 10f, fill)
        fill.shader = null

        stroke.color = if (slow) 0xFF38BDF8.toInt() else 0xFFC084FC.toInt()
        stroke.strokeWidth = 2.6f
        canvas.drawRoundRect(rectA, 10f, 10f, stroke)

        // Rear reactor vent
        fill.color = 0xFFA855F7.toInt()
        canvas.drawCircle(-r * 0.45f, 0f, 7f + sin(e.animPhase) * 1.5f, fill)

        // Visible armor cracks as HP drops
        if (hpFrac < 0.7f && !flash) {
            stroke.color = 0xFFF59E0B.toInt()
            stroke.strokeWidth = 2f
            canvas.drawLine(-8f, -14f, 6f, 2f, stroke)
            canvas.drawLine(6f, 2f, 16f, -6f, stroke)
        }
        if (hpFrac < 0.35f && !flash) {
            stroke.color = 0xFFEF4444.toInt()
            canvas.drawLine(-14f, 12f, 4f, 4f, stroke)
            canvas.drawLine(4f, 4f, 18f, 14f, stroke)
        }

        canvas.restore()
    }

    private fun drawSplitter(canvas: Canvas, e: Enemy, flash: Boolean, slow: Boolean) {
        val r = e.radius
        val pts = 14
        pathA.reset()
        for (i in 0 until pts) {
            val a = (2f * PI.toFloat() / pts) * i
            val wobble = 1f + sin(e.animPhase * 1.4f + i * 1.5f) * 0.14f
            val px = e.x + cos(a) * r * wobble
            val py = e.y + sin(a) * r * wobble
            if (i == 0) pathA.moveTo(px, py) else pathA.lineTo(px, py)
        }
        pathA.close()

        fill.color = if (flash) Color.WHITE else if (slow) 0x5538BDF8 else 0x5506B6D4
        canvas.drawPath(pathA, fill)
        stroke.color = if (flash) Color.WHITE else 0xFF22D3EE.toInt()
        stroke.strokeWidth = 2.5f
        canvas.drawPath(pathA, stroke)

        // 3 orbiting cyan inner nuclei
        fill.color = if (flash) Color.WHITE else 0xFF67E8F9.toInt()
        for (k in 0 until 3) {
            val na = e.animPhase * 0.9f + (2f * PI.toFloat() / 3f) * k
            canvas.drawCircle(e.x + cos(na) * r * 0.42f, e.y + sin(na) * r * 0.42f, 5.5f, fill)
        }
    }

    private fun drawSniper(canvas: Canvas, e: Enemy, flash: Boolean, slow: Boolean) {
        val r = e.radius
        val accent = if (flash) Color.WHITE else if (slow) 0xFF38BDF8.toInt() else 0xFFFB923C.toInt()

        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(Math.toDegrees(e.angle.toDouble()).toFloat())

        // 3 articulated tripod legs
        stroke.color = 0xFF9A3412.toInt()
        stroke.strokeWidth = 3.2f
        for (k in 0 until 3) {
            val la = (2f * PI.toFloat() / 3f) * k + PI.toFloat() / 3f
            canvas.drawLine(0f, 0f, cos(la) * r * 1.15f, sin(la) * r * 1.15f, stroke)
            fill.color = accent
            canvas.drawCircle(cos(la) * r * 1.15f, sin(la) * r * 1.15f, 3.5f, fill)
        }

        // Long railgun barrel with recoil
        val rec = e.cannonRecoil * 7f
        fill.color = if (flash) Color.WHITE else 0xFF431407.toInt()
        rectA.set(2f - rec, -4f, r * 1.55f - rec, 4f)
        canvas.drawRoundRect(rectA, 2f, 2f, fill)
        stroke.color = accent
        stroke.strokeWidth = 1.8f
        canvas.drawRoundRect(rectA, 2f, 2f, stroke)

        // Turret head
        fill.color = if (flash) Color.WHITE else 0xFF7C2D12.toInt()
        canvas.drawCircle(0f, 0f, r * 0.58f, fill)
        canvas.drawCircle(0f, 0f, r * 0.58f, stroke)

        // Charge-flare before firing
        if (e.shootCooldown < 0.65f && !flash) {
            val flare = (1f - e.shootCooldown / 0.65f).coerceIn(0f, 1f)
            fill.color = Color.argb((120 + flare * 135).toInt(), 239, 68, 68)
            canvas.drawCircle(r * 1.55f - rec, 0f, 4f + flare * 7f, fill)
        }

        canvas.restore()
    }

    private fun drawShieldbearer(canvas: Canvas, e: Enemy, flash: Boolean, slow: Boolean, timeSec: Float) {
        val r = e.radius

        // Armored knight core
        fill.color = if (flash) Color.WHITE else 0xFF0F172A.toInt()
        canvas.drawCircle(e.x, e.y, r * 0.78f, fill)
        stroke.color = if (flash) Color.WHITE else if (slow) 0xFF7DD3FC.toInt() else 0xFF38BDF8.toInt()
        stroke.strokeWidth = 2.6f
        canvas.drawCircle(e.x, e.y, r * 0.78f, stroke)

        // Helmet visor
        fill.color = 0xFF38BDF8.toInt()
        val vx = e.x + cos(e.shieldAngle) * r * 0.35f
        val vy = e.y + sin(e.shieldAngle) * r * 0.35f
        canvas.drawCircle(vx, vy, 5f, fill)

        // Curved hexagonal plasma riot shield in front
        val deg = Math.toDegrees(e.shieldAngle.toDouble()).toFloat()
        rectA.set(e.x - r - 9f, e.y - r - 9f, e.x + r + 9f, e.y + r + 9f)
        stroke.color = 0x6638BDF8
        stroke.strokeWidth = 11f
        canvas.drawArc(rectA, deg - 55f, 110f, false, stroke)

        val shimmer = (180 + sin(timeSec * 12f) * 60).toInt().coerceIn(100, 255)
        stroke.color = Color.argb(shimmer, 224, 242, 254)
        stroke.strokeWidth = 4.5f
        canvas.drawArc(rectA, deg - 55f, 110f, false, stroke)
    }

    private fun drawBomber(canvas: Canvas, e: Enemy, flash: Boolean, slow: Boolean, timeSec: Float) {
        val r = e.radius
        val pulse = if (e.actionState == 1) 1f + sin(timeSec * 36f) * 0.16f else 1f + sin(timeSec * 10f) * 0.06f

        // 4 ticking spider legs
        stroke.color = if (flash) Color.WHITE else 0xFF9F1239.toInt()
        stroke.strokeWidth = 3f
        for (k in 0 until 4) {
            val la = e.angle + (PI.toFloat() / 2f) * k
            canvas.drawLine(e.x, e.y, e.x + cos(la) * r * 1.25f, e.y + sin(la) * r * 1.25f, stroke)
        }

        // Spiked spherical plasma core
        fill.color = if (flash) Color.WHITE else if (slow) 0xFF38BDF8.toInt() else 0xFFE11D48.toInt()
        canvas.drawCircle(e.x, e.y, r * 0.85f * pulse, fill)
        fill.color = if (e.actionState == 1) Color.WHITE else 0xFFFDA4AF.toInt()
        canvas.drawCircle(e.x, e.y, r * 0.42f * pulse, fill)
    }

    private fun drawBoss(canvas: Canvas, e: Enemy, flash: Boolean, slow: Boolean, timeSec: Float) {
        val r = e.radius
        val isMega = e.type == EnemyType.MEGA_BOSS
        val baseCol = when {
            flash -> Color.WHITE
            e.enraged -> 0xFFEF4444.toInt()
            slow -> 0xFF38BDF8.toInt()
            else -> e.type.color
        }

        // Enraged Phase-2 aura
        if (e.enraged) {
            stroke.color = 0x88EF4444.toInt()
            stroke.strokeWidth = 6f
            canvas.drawCircle(e.x, e.y, r + 14f + sin(timeSec * 16f) * 4f, stroke)
        }

        // Outer counter-rotating armored ring segments
        stroke.color = baseCol
        stroke.strokeWidth = 8f
        rectA.set(e.x - r, e.y - r, e.x + r, e.y + r)
        val deg = Math.toDegrees(e.angle.toDouble()).toFloat()
        for (seg in 0 until 4) {
            canvas.drawArc(rectA, deg + seg * 90f + 10f, 68f, false, stroke)
        }

        // Inner counter-rotating armored ring
        stroke.color = if (flash) Color.WHITE else 0xFFE2E8F0.toInt()
        stroke.strokeWidth = 4f
        rectA.set(e.x - r * 0.68f, e.y - r * 0.68f, e.x + r * 0.68f, e.y + r * 0.68f)
        for (seg in 0 until 3) {
            canvas.drawArc(rectA, -deg * 1.4f + seg * 120f + 12f, 92f, false, stroke)
        }

        // Twin cannon arms
        val rec = e.cannonRecoil * 10f
        fill.color = if (flash) Color.WHITE else 0xFF334155.toInt()
        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(deg)
        for (side in -1..1 step 2) {
            val cy = side * r * 0.72f
            rectA.set(-10f - rec, cy - 8f, r * 0.9f - rec, cy + 8f)
            canvas.drawRoundRect(rectA, 4f, 4f, fill)
            stroke.color = baseCol
            stroke.strokeWidth = 2f
            canvas.drawRoundRect(rectA, 4f, 4f, stroke)
        }
        canvas.restore()

        // Exposed pulsing reactor core
        val corePulse = 1f + sin(timeSec * if (e.enraged) 18f else 8f) * 0.12f
        fill.color = if (flash) Color.WHITE else if (isMega) 0xFFFEF08A.toInt() else 0xFFE9D5FF.toInt()
        canvas.drawCircle(e.x, e.y, r * 0.34f * corePulse, fill)
    }

    fun drawBossChest(canvas: Canvas, chest: BossChest) {
        val x = chest.x
        val y = chest.y
        val pulse = 1f + sin(chest.pulsePhase) * 0.08f

        canvas.drawOval(x - 28f, y - 10f, x + 28f, y + 26f, shadowPaint)
        stroke.color = 0x88F59E0B.toInt()
        stroke.strokeWidth = 4f
        canvas.drawCircle(x, y, 36f * pulse, stroke)

        fill.shader = goldGrad
        rectA.set(x - 22f, y - 16f, x + 22f, y + 16f)
        canvas.drawRoundRect(rectA, 6f, 6f, fill)
        fill.shader = null

        stroke.color = 0xFFFEF08A.toInt()
        stroke.strokeWidth = 2.5f
        canvas.drawRoundRect(rectA, 6f, 6f, stroke)
        canvas.drawLine(x - 22f, y - 2f, x + 22f, y - 2f, stroke)

        fill.color = 0xFF06B6D4.toInt()
        canvas.drawCircle(x, y + 1f, 5.5f, fill)
    }

    // --- Custom Vector UI Icons for Armory & Mystery Weapons ---
    fun drawArmoryIcon(canvas: Canvas, up: ArmoryUpgrade, cx: Float, cy: Float, r: Float) {
        stroke.color = 0xFF06B6D4.toInt()
        stroke.strokeWidth = 2.5f
        fill.color = 0xFF06B6D4.toInt()

        when (up) {
            ArmoryUpgrade.BASE_DAMAGE -> {
                canvas.drawLine(cx - r * 0.6f, cy + r * 0.6f, cx + r * 0.6f, cy - r * 0.6f, stroke)
                canvas.drawLine(cx - r * 0.2f, cy + r * 0.4f, cx + r * 0.1f, cy + r * 0.1f, stroke)
            }
            ArmoryUpgrade.FIRE_RATE -> {
                pathA.reset()
                pathA.moveTo(cx + r * 0.2f, cy - r * 0.7f)
                pathA.lineTo(cx - r * 0.35f, cy + r * 0.05f)
                pathA.lineTo(cx + r * 0.05f, cy + r * 0.05f)
                pathA.lineTo(cx - r * 0.2f, cy + r * 0.7f)
                pathA.lineTo(cx + r * 0.35f, cy - r * 0.05f)
                pathA.lineTo(cx - r * 0.05f, cy - r * 0.05f)
                pathA.close()
                canvas.drawPath(pathA, fill)
            }
            ArmoryUpgrade.MAX_HP -> {
                fill.color = 0xFFEF4444.toInt()
                rectA.set(cx - r * 0.2f, cy - r * 0.6f, cx + r * 0.2f, cy + r * 0.6f)
                canvas.drawRoundRect(rectA, 3f, 3f, fill)
                rectA.set(cx - r * 0.6f, cy - r * 0.2f, cx + r * 0.6f, cy + r * 0.2f)
                canvas.drawRoundRect(rectA, 3f, 3f, fill)
            }
            ArmoryUpgrade.ARMOR -> {
                pathA.reset()
                pathA.moveTo(cx, cy - r * 0.65f)
                pathA.lineTo(cx + r * 0.55f, cy - r * 0.35f)
                pathA.lineTo(cx + r * 0.45f, cy + r * 0.25f)
                pathA.lineTo(cx, cy + r * 0.7f)
                pathA.lineTo(cx - r * 0.45f, cy + r * 0.25f)
                pathA.lineTo(cx - r * 0.55f, cy - r * 0.35f)
                pathA.close()
                canvas.drawPath(pathA, stroke)
            }
            ArmoryUpgrade.MOVE_SPEED -> {
                canvas.drawLine(cx - r * 0.5f, cy - r * 0.3f, cx + r * 0.5f, cy, stroke)
                canvas.drawLine(cx - r * 0.5f, cy + r * 0.3f, cx + r * 0.5f, cy, stroke)
            }
            ArmoryUpgrade.MAGNET -> {
                rectA.set(cx - r * 0.45f, cy - r * 0.45f, cx + r * 0.45f, cy + r * 0.45f)
                canvas.drawArc(rectA, 180f, 180f, false, stroke)
                canvas.drawLine(cx - r * 0.45f, cy, cx - r * 0.45f, cy + r * 0.45f, stroke)
                canvas.drawLine(cx + r * 0.45f, cy, cx + r * 0.45f, cy + r * 0.45f, stroke)
            }
            ArmoryUpgrade.CRIT_CHANCE, ArmoryUpgrade.CRIT_MULT -> {
                stroke.color = 0xFFF59E0B.toInt()
                canvas.drawCircle(cx, cy, r * 0.5f, stroke)
                canvas.drawLine(cx - r * 0.7f, cy, cx + r * 0.7f, cy, stroke)
                canvas.drawLine(cx, cy - r * 0.7f, cx, cy + r * 0.7f, stroke)
            }
            ArmoryUpgrade.GOLD_MULT -> {
                fill.color = 0xFFF59E0B.toInt()
                canvas.drawCircle(cx, cy, r * 0.52f, fill)
                fill.color = 0xFFFEF08A.toInt()
                canvas.drawCircle(cx - r * 0.15f, cy - r * 0.15f, r * 0.18f, fill)
            }
            ArmoryUpgrade.XP_MULT -> {
                fill.color = 0xFF10B981.toInt()
                pathA.reset()
                pathA.moveTo(cx, cy - r * 0.65f)
                pathA.lineTo(cx + r * 0.5f, cy)
                pathA.lineTo(cx, cy + r * 0.65f)
                pathA.lineTo(cx - r * 0.5f, cy)
                pathA.close()
                canvas.drawPath(pathA, fill)
            }
            ArmoryUpgrade.START_LEVEL -> {
                stroke.color = 0xFFA855F7.toInt()
                canvas.drawLine(cx, cy + r * 0.55f, cx, cy - r * 0.55f, stroke)
                canvas.drawLine(cx - r * 0.4f, cy - r * 0.15f, cx, cy - r * 0.55f, stroke)
                canvas.drawLine(cx + r * 0.4f, cy - r * 0.15f, cx, cy - r * 0.55f, stroke)
            }
            ArmoryUpgrade.SECOND_CHANCE -> {
                stroke.color = 0xFFF59E0B.toInt()
                canvas.drawCircle(cx, cy, r * 0.55f, stroke)
                fill.color = 0xFFF59E0B.toInt()
                canvas.drawCircle(cx, cy, r * 0.22f, fill)
            }
        }
    }

    fun drawWeaponIcon(canvas: Canvas, mw: MysteryWeapon, cx: Float, cy: Float, r: Float, unlocked: Boolean) {
        val col = if (unlocked) mw.color else 0xFF64748B.toInt()
        stroke.color = col
        stroke.strokeWidth = 2.5f
        fill.color = col

        when (mw) {
            MysteryWeapon.ORBITING_BLADES -> {
                canvas.drawCircle(cx, cy, r * 0.52f, stroke)
                canvas.drawCircle(cx + r * 0.52f, cy, 4f, fill)
                canvas.drawCircle(cx - r * 0.52f, cy, 4f, fill)
            }
            MysteryWeapon.CHAIN_LIGHTNING -> {
                canvas.drawLine(cx - r * 0.4f, cy - r * 0.5f, cx + r * 0.2f, cy, stroke)
                canvas.drawLine(cx + r * 0.2f, cy, cx - r * 0.2f, cy + r * 0.1f, stroke)
                canvas.drawLine(cx - r * 0.2f, cy + r * 0.1f, cx + r * 0.4f, cy + r * 0.55f, stroke)
            }
            MysteryWeapon.NOVA_PULSE -> {
                canvas.drawCircle(cx, cy, r * 0.65f, stroke)
                canvas.drawCircle(cx, cy, r * 0.30f, fill)
            }
            MysteryWeapon.PIERCING_RAILGUN -> {
                canvas.drawLine(cx - r * 0.6f, cy + r * 0.4f, cx + r * 0.6f, cy - r * 0.4f, stroke)
                canvas.drawCircle(cx + r * 0.6f, cy - r * 0.4f, 4f, fill)
            }
            MysteryWeapon.HOMING_MISSILES -> {
                pathA.reset()
                pathA.moveTo(cx + r * 0.55f, cy - r * 0.55f)
                pathA.lineTo(cx, cy + r * 0.4f)
                pathA.lineTo(cx - r * 0.4f, cy)
                pathA.close()
                canvas.drawPath(pathA, fill)
            }
            MysteryWeapon.PLASMA_AURA -> {
                canvas.drawCircle(cx, cy, r * 0.55f, stroke)
                canvas.drawCircle(cx, cy, r * 0.25f, stroke)
            }
        }
    }
}
