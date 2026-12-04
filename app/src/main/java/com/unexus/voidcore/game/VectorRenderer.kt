package com.unexus.voidcore.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-contrast luminous vector renderer with cached offscreen glow bitmaps for 60 FPS performance.
 */
class VectorRenderer {

    private val glowCache = HashMap<Int, Bitmap>()
    private val tempRect = RectF()
    private val polyPath = Path()

    private val bgColor = 0xFF0B1120.toInt()
    private val gridPaintMinor = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF131E36.toInt()
        strokeWidth = 1.5f
        style = Paint.Style.STROKE
    }
    private val gridPaintMajor = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1B2B4B.toInt()
        strokeWidth = 2.5f
        style = Paint.Style.STROKE
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val telegraphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        pathEffect = DashPathEffect(floatArrayOf(18f, 14f), 0f)
    }
    private val glowBitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private fun getGlowBitmap(color: Int): Bitmap {
        val existing = glowCache[color]
        if (existing != null) return existing
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val grad = RadialGradient(
            size / 2f,
            size / 2f,
            size / 2f,
            intArrayOf(Color.argb(145, r, g, b), Color.argb(45, r, g, b), Color.argb(0, r, g, b)),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad }
        c.drawCircle(size / 2f, size / 2f, size / 2f, p)
        glowCache[color] = bmp
        return bmp
    }

    private fun drawGlow(canvas: Canvas, x: Float, y: Float, radius: Float, color: Int, alpha: Int = 255) {
        val bmp = getGlowBitmap(color)
        glowBitmapPaint.alpha = alpha
        tempRect.set(x - radius, y - radius, x + radius, y + radius)
        canvas.drawBitmap(bmp, null, tempRect, glowBitmapPaint)
    }

    fun renderWorld(canvas: Canvas, engine: GameEngine, w: Float, h: Float) {
        canvas.drawColor(bgColor)

        val shakeX = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.shakeIntensity else 0f
        val shakeY = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.shakeIntensity else 0f

        val offsetX = w * 0.5f - engine.camX + shakeX
        val offsetY = h * 0.5f - engine.camY + shakeY

        drawParallaxGrid(canvas, engine.camX - shakeX, engine.camY - shakeY, w, h)

        canvas.save()
        canvas.translate(offsetX, offsetY)

        // Plasma Aura
        val auraLvl = engine.activeWeapons[MysteryWeapon.PLASMA_AURA] ?: 0
        if (auraLvl > 0) {
            fillPaint.color = 0x2210B981
            canvas.drawCircle(engine.playerX, engine.playerY, engine.auraRadius, fillPaint)
            strokePaint.color = 0x9910B981.toInt()
            strokePaint.strokeWidth = 3f
            canvas.drawCircle(engine.playerX, engine.playerY, engine.auraRadius, strokePaint)
        }

        // Pickups
        for (pk in engine.pickups) {
            if (pk.isGold) {
                drawGlow(canvas, pk.x, pk.y, 20f, 0xFFF59E0B.toInt(), 170)
                fillPaint.color = 0xFFF59E0B.toInt()
                canvas.drawCircle(pk.x, pk.y, 8.5f, fillPaint)
                fillPaint.color = 0xFFFEF3C7.toInt()
                canvas.drawCircle(pk.x - 2f, pk.y - 2f, 3f, fillPaint)
            } else {
                drawGlow(canvas, pk.x, pk.y, 18f, 0xFF06B6D4.toInt(), 150)
                fillPaint.color = 0xFF06B6D4.toInt()
                drawPolygon(canvas, pk.x, pk.y, 7.5f, 4, 0f, fillPaint)
            }
        }

        // Thruster trail
        if (engine.thrusterTrail.size > 1) {
            var idx = 0
            val total = engine.thrusterTrail.size
            for ((tx, ty) in engine.thrusterTrail) {
                val frac = (idx + 1f) / total
                fillPaint.color = Color.argb((frac * 120).toInt(), 6, 182, 212)
                canvas.drawCircle(tx, ty, 12f * frac, fillPaint)
                idx++
            }
        }

        // Enemies
        for (e in engine.enemies) {
            drawEnemy(canvas, e)
        }

        // Player
        drawPlayer(canvas, engine)

        // Orbiting Blades
        val bladesLvl = engine.activeWeapons[MysteryWeapon.ORBITING_BLADES] ?: 0
        if (bladesLvl > 0) {
            val count = 1 + bladesLvl
            val orbitR = 108f
            for (i in 0 until count) {
                val a = engine.bladeAngle + (2f * PI.toFloat() / count) * i
                val bx = engine.playerX + cos(a) * orbitR
                val by = engine.playerY + sin(a) * orbitR
                drawGlow(canvas, bx, by, 26f, 0xFF06B6D4.toInt(), 190)
                fillPaint.color = 0xFFE0F2FE.toInt()
                drawPolygon(canvas, bx, by, 14f, 3, a + PI.toFloat() / 2f, fillPaint)
            }
        }

        // Projectiles
        for (p in engine.projectiles) {
            drawGlow(canvas, p.x, p.y, p.radius * 2.6f, p.color, 180)
            fillPaint.color = p.color
            canvas.drawCircle(p.x, p.y, p.radius, fillPaint)
            fillPaint.color = Color.WHITE
            canvas.drawCircle(p.x, p.y, p.radius * 0.45f, fillPaint)
        }

        // Enemy bullets
        for (b in engine.enemyBullets) {
            drawGlow(canvas, b.x, b.y, b.radius * 2.5f, b.color, 180)
            fillPaint.color = b.color
            canvas.drawCircle(b.x, b.y, b.radius, fillPaint)
            fillPaint.color = 0xFFFEE2E2.toInt()
            canvas.drawCircle(b.x, b.y, b.radius * 0.4f, fillPaint)
        }

        // Lightning arcs
        for (arc in engine.lightningArcs) {
            val alpha = ((arc.life / 0.22f).coerceIn(0f, 1f) * 255).toInt()
            strokePaint.color = Color.argb(alpha, 56, 189, 248)
            strokePaint.strokeWidth = 5f
            for (k in 0 until arc.points.size - 1) {
                val (x1, y1) = arc.points[k]
                val (x2, y2) = arc.points[k + 1]
                val midX = (x1 + x2) * 0.5f + (Random.nextFloat() * 24f - 12f)
                val midY = (y1 + y2) * 0.5f + (Random.nextFloat() * 24f - 12f)
                canvas.drawLine(x1, y1, midX, midY, strokePaint)
                canvas.drawLine(midX, midY, x2, y2, strokePaint)
            }
        }

        // Railgun beams
        for (beam in engine.railBeams) {
            val frac = (beam.life / 0.26f).coerceIn(0f, 1f)
            strokePaint.color = Color.argb((frac * 200).toInt(), 245, 158, 11)
            strokePaint.strokeWidth = 18f * frac
            canvas.drawLine(beam.x1, beam.y1, beam.x2, beam.y2, strokePaint)
            strokePaint.color = Color.argb((frac * 255).toInt(), 255, 255, 255)
            strokePaint.strokeWidth = 6f * frac
            canvas.drawLine(beam.x1, beam.y1, beam.x2, beam.y2, strokePaint)
        }

        // Particles
        for (pt in engine.particles) {
            val frac = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            val r = Color.red(pt.color)
            val g = Color.green(pt.color)
            val b = Color.blue(pt.color)
            if (pt.isRing) {
                val curR = pt.size * (1f - frac * 0.85f)
                strokePaint.color = Color.argb((frac * 220).toInt(), r, g, b)
                strokePaint.strokeWidth = 6f * frac + 2f
                canvas.drawCircle(pt.x, pt.y, curR, strokePaint)
            } else {
                fillPaint.color = Color.argb((frac * 235).toInt(), r, g, b)
                canvas.drawCircle(pt.x, pt.y, pt.size * frac, fillPaint)
            }
        }

        // Floating damage & gold texts
        for (ft in engine.floatingTexts) {
            val frac = (ft.life / ft.maxLife).coerceIn(0f, 1f)
            textPaint.color = ft.color
            textPaint.alpha = (frac * 255).toInt()
            textPaint.textSize = if (ft.isBig) 36f else 26f
            canvas.drawText(ft.text, ft.x, ft.y, textPaint)
        }
        textPaint.alpha = 255

        canvas.restore()
    }

    private fun drawParallaxGrid(canvas: Canvas, camX: Float, camY: Float, w: Float, h: Float) {
        val step = 90f
        val startX = -((camX % step + step) % step)
        val startY = -((camY % step + step) % step)

        var x = startX
        while (x < w) {
            canvas.drawLine(x, 0f, x, h, gridPaintMinor)
            x += step
        }
        var y = startY
        while (y < h) {
            canvas.drawLine(0f, y, w, y, gridPaintMinor)
            y += step
        }

        val majorStep = 360f
        val mStartX = -((camX * 0.5f % majorStep + majorStep) % majorStep)
        val mStartY = -((camY * 0.5f % majorStep + majorStep) % majorStep)
        x = mStartX
        while (x < w) {
            canvas.drawLine(x, 0f, x, h, gridPaintMajor)
            x += majorStep
        }
        y = mStartY
        while (y < h) {
            canvas.drawLine(0f, y, w, y, gridPaintMajor)
            y += majorStep
        }
    }

    private fun drawPlayer(canvas: Canvas, engine: GameEngine) {
        val x = engine.playerX
        val y = engine.playerY

        drawGlow(canvas, x, y, 52f, 0xFF06B6D4.toInt(), 200)

        if (engine.shieldActive) {
            strokePaint.color = 0xCC38BDF8.toInt()
            strokePaint.strokeWidth = 4f
            canvas.drawCircle(x, y, engine.playerRadius + 11f, strokePaint)
        }

        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(Math.toDegrees(engine.playerAngle.toDouble()).toFloat())
        canvas.scale(engine.squashX, engine.squashY)

        val coreColor = if (engine.playerHitFlash > 0f) Color.WHITE else 0xFF06B6D4.toInt()
        fillPaint.color = coreColor
        // Sleek diamond/arrow hero core
        polyPath.reset()
        polyPath.moveTo(engine.playerRadius * 1.15f, 0f)
        polyPath.lineTo(-engine.playerRadius * 0.7f, engine.playerRadius * 0.85f)
        polyPath.lineTo(-engine.playerRadius * 0.35f, 0f)
        polyPath.lineTo(-engine.playerRadius * 0.7f, -engine.playerRadius * 0.85f)
        polyPath.close()
        canvas.drawPath(polyPath, fillPaint)

        fillPaint.color = Color.WHITE
        canvas.drawCircle(2f, 0f, 6.5f, fillPaint)

        canvas.restore()
    }

    private fun drawEnemy(canvas: Canvas, e: Enemy) {
        val color = when {
            e.hitFlash > 0f -> Color.WHITE
            e.slowTimer > 0f -> 0xFF7DD3FC.toInt()
            else -> e.type.color
        }

        drawGlow(canvas, e.x, e.y, e.radius * 2.1f, e.type.color, 155)

        // Telegraphs
        if (e.type == EnemyType.DASHER && e.actionState == 1) {
            telegraphPaint.color = 0xCCF59E0B.toInt()
            canvas.drawLine(e.x, e.y, e.targetX, e.targetY, telegraphPaint)
        } else if (e.type == EnemyType.BOMBER && e.actionState == 1) {
            val pulse = 1f - (e.stateTimer / 0.85f).coerceIn(0f, 1f)
            fillPaint.color = Color.argb((45 + pulse * 60).toInt(), 244, 63, 94)
            canvas.drawCircle(e.x, e.y, 155f, fillPaint)
            strokePaint.color = 0xFFF43F5E.toInt()
            strokePaint.strokeWidth = 3f
            canvas.drawCircle(e.x, e.y, 155f * pulse, strokePaint)
        }

        fillPaint.color = color
        when (e.type) {
            EnemyType.SWARMER, EnemyType.MINI_SHARD ->
                drawPolygon(canvas, e.x, e.y, e.radius, 3, e.angle, fillPaint)
            EnemyType.DASHER ->
                drawPolygon(canvas, e.x, e.y, e.radius, 4, e.angle, fillPaint)
            EnemyType.TANK ->
                drawPolygon(canvas, e.x, e.y, e.radius, 6, e.angle, fillPaint)
            EnemyType.SPLITTER ->
                drawPolygon(canvas, e.x, e.y, e.radius, 5, e.angle, fillPaint)
            EnemyType.SNIPER ->
                drawPolygon(canvas, e.x, e.y, e.radius, 4, PI.toFloat() / 4f + e.angle * 0.2f, fillPaint)
            EnemyType.SHIELDBEARER -> {
                drawPolygon(canvas, e.x, e.y, e.radius, 6, e.angle, fillPaint)
                strokePaint.color = 0xFFE0F2FE.toInt()
                strokePaint.strokeWidth = 6f
                val deg = Math.toDegrees(e.shieldAngle.toDouble()).toFloat()
                tempRect.set(e.x - e.radius - 7f, e.y - e.radius - 7f, e.x + e.radius + 7f, e.y + e.radius + 7f)
                canvas.drawArc(tempRect, deg - 55f, 110f, false, strokePaint)
            }
            EnemyType.BOMBER -> {
                canvas.drawCircle(e.x, e.y, e.radius, fillPaint)
                fillPaint.color = 0xFFFEE2E2.toInt()
                canvas.drawCircle(e.x, e.y, e.radius * 0.42f, fillPaint)
            }
            EnemyType.MINI_BOSS, EnemyType.MEGA_BOSS -> {
                drawPolygon(canvas, e.x, e.y, e.radius, 8, e.angle, fillPaint)
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = 3f
                drawPolygon(canvas, e.x, e.y, e.radius * 0.58f, 4, -e.angle * 1.4f, strokePaint)
            }
        }
    }

    private fun drawPolygon(canvas: Canvas, cx: Float, cy: Float, radius: Float, sides: Int, angleRad: Float, paint: Paint) {
        polyPath.reset()
        for (i in 0 until sides) {
            val a = angleRad + (2f * PI.toFloat() / sides) * i
            val px = cx + cos(a) * radius
            val py = cy + sin(a) * radius
            if (i == 0) polyPath.moveTo(px, py) else polyPath.lineTo(px, py)
        }
        polyPath.close()
        canvas.drawPath(polyPath, paint)
    }

    fun renderJoystick(canvas: Canvas, active: Boolean, baseX: Float, baseY: Float, knobX: Float, knobY: Float) {
        if (!active) return
        fillPaint.color = 0x2206B6D4
        canvas.drawCircle(baseX, baseY, 92f, fillPaint)
        strokePaint.color = 0x6606B6D4
        strokePaint.strokeWidth = 3f
        canvas.drawCircle(baseX, baseY, 92f, strokePaint)

        fillPaint.color = 0xAA06B6D4.toInt()
        canvas.drawCircle(knobX, knobY, 36f, fillPaint)
        fillPaint.color = 0xCCFFFFFF.toInt()
        canvas.drawCircle(knobX, knobY, 16f, fillPaint)
    }

    fun renderHud(
        canvas: Canvas,
        engine: GameEngine,
        w: Float,
        safeTop: Float,
        audio: ProceduralAudio
    ) {
        // XP bar at very top
        val xpFrac = (engine.xp.toFloat() / engine.xpToNext.coerceAtLeast(1)).coerceIn(0f, 1f)
        fillPaint.color = 0xFF1E293B.toInt()
        canvas.drawRect(0f, 0f, w, safeTop + 10f, fillPaint)
        fillPaint.color = 0xFF06B6D4.toInt()
        canvas.drawRect(0f, 0f, w * xpFrac, safeTop + 10f, fillPaint)

        val topY = safeTop + 26f

        // HP Bar (top right in RTL)
        val hpBarW = min(320f, w * 0.36f)
        val hpBarH = 26f
        val hpLeft = w - hpBarW - 24f
        fillPaint.color = 0xCC1E293B.toInt()
        tempRect.set(hpLeft, topY, hpLeft + hpBarW, topY + hpBarH)
        canvas.drawRoundRect(tempRect, 13f, 13f, fillPaint)

        val hpFrac = (engine.hp / engine.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        fillPaint.color = if (hpFrac > 0.35f) 0xFF10B981.toInt() else 0xFFEF4444.toInt()
        tempRect.set(hpLeft, topY, hpLeft + hpBarW * hpFrac, topY + hpBarH)
        canvas.drawRoundRect(tempRect, 13f, 13f, fillPaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = 20f
        canvas.drawText("${engine.hp.toInt()} / ${engine.maxHp.toInt()}", hpLeft + hpBarW * 0.5f, topY + 20f, textPaint)

        // Wave & Level badge (center-right)
        textPaint.color = 0xFFE2E8F0.toInt()
        textPaint.textSize = 26f
        canvas.drawText("الموجة ${engine.wave}  •  مستوى ${engine.level}", w * 0.5f, topY + 22f, textPaint)

        // Gold & Kills below Wave
        textPaint.color = 0xFFF59E0B.toInt()
        textPaint.textSize = 23f
        canvas.drawText("🪙 ${engine.runGold}   💀 ${engine.kills}", w * 0.5f, topY + 54f, textPaint)

        // Control pills on top-left (Pause, Mute, Haptics)
        drawHudPill(canvas, 24f, topY, 62f, 48f, "⏸", 0xCC1E293B.toInt())
        drawHudPill(canvas, 96f, topY, 62f, 48f, if (audio.isMuted) "🔇" else "🔊", 0xCC1E293B.toInt())
        drawHudPill(canvas, 168f, topY, 62f, 48f, if (audio.isHapticsEnabled) "📳" else "📴", 0xCC1E293B.toInt())

        // Boss Health Bar if boss is present
        val boss = engine.enemies.firstOrNull { it.type == EnemyType.MEGA_BOSS || it.type == EnemyType.MINI_BOSS }
        if (boss != null) {
            val bw = w * 0.72f
            val bx = (w - bw) * 0.5f
            val by = topY + 76f
            fillPaint.color = 0xDD1E293B.toInt()
            tempRect.set(bx, by, bx + bw, by + 24f)
            canvas.drawRoundRect(tempRect, 12f, 12f, fillPaint)

            val bFrac = (boss.hp / boss.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            fillPaint.color = boss.type.color
            tempRect.set(bx, by, bx + bw * bFrac, by + 24f)
            canvas.drawRoundRect(tempRect, 12f, 12f, fillPaint)

            textPaint.color = Color.WHITE
            textPaint.textSize = 20f
            val bossLabel = if (boss.type == EnemyType.MEGA_BOSS) "الزعيم الأعظم" else "زعيم فرعي"
            canvas.drawText(bossLabel, w * 0.5f, by + 19f, textPaint)
        }

        // Banner toast
        if (engine.bannerTimer > 0f && engine.bannerText != null) {
            val alpha = (min(1f, engine.bannerTimer * 1.4f) * 235).toInt()
            val by = topY + 130f
            fillPaint.color = Color.argb((alpha * 0.85f).toInt(), 15, 23, 42)
            tempRect.set(w * 0.16f, by, w * 0.84f, by + 88f)
            canvas.drawRoundRect(tempRect, 20f, 20f, fillPaint)
            strokePaint.color = engine.bannerColor
            strokePaint.alpha = alpha
            strokePaint.strokeWidth = 3f
            canvas.drawRoundRect(tempRect, 20f, 20f, strokePaint)
            strokePaint.alpha = 255

            textPaint.color = engine.bannerColor
            textPaint.alpha = alpha
            textPaint.textSize = 32f
            canvas.drawText(engine.bannerText!!, w * 0.5f, by + 40f, textPaint)

            engine.bannerSubText?.let { sub ->
                textPaint.color = Color.WHITE
                textPaint.alpha = alpha
                textPaint.textSize = 22f
                canvas.drawText(sub, w * 0.5f, by + 72f, textPaint)
            }
            textPaint.alpha = 255
        }
    }

    private fun drawHudPill(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, label: String, bg: Int) {
        fillPaint.color = bg
        tempRect.set(x, y, x + w, y + h)
        canvas.drawRoundRect(tempRect, 14f, 14f, fillPaint)
        strokePaint.color = 0x4406B6D4
        strokePaint.strokeWidth = 2f
        canvas.drawRoundRect(tempRect, 14f, 14f, strokePaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = 24f
        canvas.drawText(label, x + w * 0.5f, y + h * 0.66f, textPaint)
    }
}
