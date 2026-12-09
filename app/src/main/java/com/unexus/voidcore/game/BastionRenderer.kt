package com.unexus.voidcore.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Zero-Allocation Full-Screen Portrait Vertical Siege Renderer for VOID BASTION (Game 2).
 * 720f virtual width, full-bleed aspect-adaptive height (zero black bars),
 * Top Void Breach Rift, 4 vertical lanes, 1.8x-2.2x SpriteCache threats, pseudo-3D Mortar loft,
 * full-width Grand Citadel, Lv1-Lv3 articulated turrets, and zero-emoji vector icons.
 */
class BastionRenderer {

    companion object {
        const val VIRTUAL_W = 720f

        fun computeVirtualHeight(w: Float, h: Float): Float {
            if (w <= 0f || h <= 0f) return 1280f
            return (VIRTUAL_W * (h / w)).coerceIn(960f, 1728f)
        }

        fun computeScale(w: Float, h: Float): Float {
            if (w <= 0f || h <= 0f) return 1f
            return (w / VIRTUAL_W).coerceAtLeast(0.25f)
        }

        fun screenToVirtualX(sx: Float, w: Float, h: Float): Float = sx / computeScale(w, h)
        fun screenToVirtualY(sy: Float, w: Float, h: Float): Float = sy / computeScale(w, h)
    }

    val spriteCache = SpriteCache()
    val entityRenderer = ProceduralEntityRenderer()

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val threatTintPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val textShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        color = 0xCC000000.toInt()
    }
    private val tempRect = RectF()
    private val panelPath = Path()

    private val bossAdapters = java.util.EnumMap<BossArchetype, Enemy>(BossArchetype::class.java).apply {
        for (arch in BossArchetype.entries) {
            put(arch, Enemy(0, EnemyType.MEGA_BOSS, 0f, 0f, 1f, 1f, 0f, 56f).apply { bossArchetype = arch })
        }
    }

    fun release() {
        spriteCache.release()
    }

    fun render(
        canvas: Canvas,
        engine: BastionEngine,
        w: Float,
        h: Float,
        timeSec: Float,
        radialSlotIdx: Int = -1,
        radialCx: Float = 0f,
        radialCy: Float = 0f,
        metrics: UiMetrics? = null
    ) {
        spriteCache.ensureBaked()
        val scale = computeScale(w, h)
        val vw = VIRTUAL_W
        val vh = computeVirtualHeight(w, h)

        canvas.drawColor(0xFF070B16.toInt())

        canvas.save()
        canvas.scale(scale, scale)

        if (engine.microShake > 0.1f) {
            val sx = sin(timeSec * 57f) * engine.microShake
            val sy = cos(timeSec * 49f) * engine.microShake
            canvas.translate(sx, sy)
        }

        drawEnvironmentAndBridge(canvas, engine, vw, vh, timeSec)
        drawScorchMarksAndFrostZones(canvas, engine)
        drawMinesAndStasis(canvas, engine, timeSec)
        drawGrandCitadel(canvas, engine, vw, vh, timeSec)
        drawTurretsAndRangePreview(canvas, engine, timeSec, radialSlotIdx)
        drawEnemies(canvas, engine, timeSec)
        drawProjectilesAndBeams(canvas, engine, timeSec)
        drawParticlesAndScrap(canvas, engine, timeSec)

        if (radialSlotIdx >= 0) {
            drawOnWallRadialWheel(canvas, engine, radialSlotIdx, radialCx, radialCy, scale, metrics)
        }

        if (engine.orbitalTargetingActive) {
            fillPaint.color = 0x1E00E5FF
            canvas.drawRect(0f, engine.breachY, vw, engine.barricadeY, fillPaint)
            strokePaint.color = 0xFF00E5FF.toInt()
            strokePaint.strokeWidth = 3f
            canvas.drawRect(12f, engine.breachY + 6f, vw - 12f, engine.barricadeY - 6f, strokePaint)
        }

        canvas.restore()
    }

    private fun drawEnvironmentAndBridge(canvas: Canvas, engine: BastionEngine, vw: Float, vh: Float, timeSec: Float) {
        // Pre-baked SpriteCache VOID_BASTION background tiled seamlessly
        val bgBmp = spriteCache.getEnvironmentBitmap(BgEnvironment.VOID_BASTION)
        val tile = SpriteCache.BG_SIZE.toFloat()
        var ty = 0f
        while (ty < vh) {
            var tx = 0f
            while (tx < vw) {
                tempRect.set(tx, ty, tx + tile, ty + tile)
                canvas.drawBitmap(bgBmp, null, tempRect, bitmapPaint)
                tx += tile
            }
            ty += tile
        }

        val breachY = engine.breachY
        val barY = engine.barricadeY

        // Top Void Breach Sky Zone
        fillPaint.color = 0xBB050812.toInt()
        canvas.drawRect(0f, 0f, vw, breachY, fillPaint)

        // Pulsing Top Void Breach Rift
        val pulse = 0.5f + 0.5f * sin(timeSec * 3.8f)
        fillPaint.color = Color.argb((120 + pulse * 80).toInt(), 168, 85, 247)
        tempRect.set(28f, breachY - 22f, vw - 28f, breachY + 18f)
        canvas.drawOval(tempRect, fillPaint)
        strokePaint.color = 0xFFF4FAFF.toInt()
        strokePaint.strokeWidth = 2.6f
        canvas.drawLine(48f, breachY - 2f, vw - 48f, breachY - 2f, strokePaint)

        // Armored Siege Bridge Deck
        fillPaint.color = 0xAA0C1324.toInt()
        canvas.drawRect(24f, breachY, vw - 24f, barY, fillPaint)

        // Bridge Side Parapet Rails
        fillPaint.color = 0xFF1E293B.toInt()
        canvas.drawRect(0f, breachY, 24f, barY, fillPaint)
        canvas.drawRect(vw - 24f, breachY, vw, barY, fillPaint)
        strokePaint.color = 0xFF334155.toInt()
        strokePaint.strokeWidth = 2f
        canvas.drawLine(24f, breachY, 24f, barY, strokePaint)
        canvas.drawLine(vw - 24f, breachY, vw - 24f, barY, strokePaint)

        // 4 Clear Vertical Lanes (120, 280, 440, 600)
        for (lane in 0 until 4) {
            val lx = engine.laneX(lane)
            fillPaint.color = 0x220F172A
            canvas.drawRect(lx - 52f, breachY, lx + 52f, barY, fillPaint)
            strokePaint.color = 0x3338BDF8
            strokePaint.strokeWidth = 1.6f
            canvas.drawLine(lx, breachY + 8f, lx, barY - 12f, strokePaint)
        }
    }

    private fun drawScorchMarksAndFrostZones(canvas: Canvas, engine: BastionEngine) {
        for (i in engine.scorchMarks.indices) {
            val sc = engine.scorchMarks[i]
            if (!sc.active) continue
            val alpha = ((sc.life / sc.maxLife).coerceIn(0f, 1f) * 140f).toInt()
            fillPaint.color = Color.argb(alpha, 10, 12, 20)
            tempRect.set(sc.x - sc.radius, sc.y - sc.radius * 0.65f, sc.x + sc.radius, sc.y + sc.radius * 0.65f)
            canvas.drawOval(tempRect, fillPaint)
        }
        for (i in engine.frostZones.indices) {
            val fz = engine.frostZones[i]
            if (!fz.active) continue
            val a = ((fz.life / 3.5f).coerceIn(0f, 1f) * 85f).toInt()
            fillPaint.color = Color.argb(a, 56, 189, 248)
            canvas.drawCircle(fz.x, fz.y, fz.radius, fillPaint)
            strokePaint.color = 0xFF66E8FF.toInt()
            strokePaint.strokeWidth = 2f
            canvas.drawCircle(fz.x, fz.y, fz.radius, strokePaint)
        }
    }

    private fun drawMinesAndStasis(canvas: Canvas, engine: BastionEngine, timeSec: Float) {
        if (engine.stasisLevel > 0) {
            val pulse = 45 + (sin(timeSec * 4f) * 20f).toInt()
            fillPaint.color = Color.argb(pulse, 0, 229, 255)
            canvas.drawRect(24f, engine.stasisY1, VIRTUAL_W - 24f, engine.stasisY2, fillPaint)
            strokePaint.color = 0x6600E5FF
            strokePaint.strokeWidth = 2f
            canvas.drawLine(24f, engine.stasisY1, VIRTUAL_W - 24f, engine.stasisY1, strokePaint)
        }

        if (engine.minefieldLevel > 0) {
            for (m in engine.mines) {
                if (!m.armed) continue
                fillPaint.color = 0xFF0E7490.toInt()
                canvas.drawCircle(m.x, m.y, 12f, fillPaint)
                fillPaint.color = 0xFF66E8FF.toInt()
                canvas.drawCircle(m.x, m.y, 5f + sin(timeSec * 8f) * 1.5f, fillPaint)
            }
        }
    }

    private fun drawGrandCitadel(canvas: Canvas, engine: BastionEngine, vw: Float, vh: Float, timeSec: Float) {
        val barY = engine.barricadeY
        val hullFrac = (engine.bastionHp / engine.bastionMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val barFrac = (engine.barricadeHp / engine.barricadeMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)

        // Full-Width Energy Barricade
        if (engine.barricadeHp > 0f) {
            fillPaint.color = Color.argb((70 + barFrac * 90).toInt(), 0, 229, 255)
            canvas.drawRect(24f, barY - 12f, vw - 24f, barY + 6f, fillPaint)
            strokePaint.color = 0xFF00E5FF.toInt()
            strokePaint.strokeWidth = 3.5f
            canvas.drawLine(24f, barY - 6f, vw - 24f, barY - 6f, strokePaint)
        }

        // Grand Citadel Beveled Battlements (y = barY + 12 .. vh)
        fillPaint.color = 0xFF0F172A.toInt()
        canvas.drawRect(0f, barY + 10f, vw, vh, fillPaint)
        fillPaint.color = 0xFF1E293B.toInt()
        canvas.drawRect(14f, barY + 18f, vw - 14f, barY + 170f, fillPaint)

        // Pulsing Cyan Reactor Conduits
        val conduitAlpha = (110 + (sin(timeSec * 4.5f) * 0.5f + 0.5f) * 110).toInt()
        strokePaint.color = Color.argb(conduitAlpha, 0, 229, 255)
        strokePaint.strokeWidth = 3f
        canvas.drawLine(24f, barY + 26f, vw - 24f, barY + 26f, strokePaint)
        canvas.drawLine(24f, barY + 158f, vw - 24f, barY + 158f, strokePaint)

        // Progressive Hull Damage Sparks (<60% and <30% HP)
        if (hullFrac < 0.60f) {
            val sparkCount = if (hullFrac < 0.30f) 6 else 3
            fillPaint.color = 0xFFFACC15.toInt()
            for (s in 0 until sparkCount) {
                val sx = 90f + ((s * 137 + (timeSec * 30f).toInt()) % 540)
                val sy = barY + 34f + (s * 19 % 90)
                canvas.drawCircle(sx, sy, 3.5f, fillPaint)
            }
        }

        // Miniature Animated Rampart Defenders
        fillPaint.color = 0xFF66E8FF.toInt()
        for (d in 0 until 4) {
            val dx = 68f + d * 192f + sin(timeSec * 3f + d) * 6f
            val dy = barY + 38f
            canvas.drawCircle(dx, dy, 5f, fillPaint)
        }

        // Garrisoned VOID CORE UNIT Balcony (Chassis Skin PFP + Unified Core Halo)
        val heroX = vw * 0.5f
        val heroY = barY + 188f
        tempRect.set(heroX - 26f, heroY - 26f, heroX + 26f, heroY + 26f)
        canvas.drawBitmap(spriteCache.getHeroPortrait(engine.garrisonClass), null, tempRect, bitmapPaint)
        PortraitRenderer.drawLivePortraitOverlay(canvas, strokePaint, heroX, heroY, 26f, 0xFF00E5FF.toInt(), timeSec)

        // Central Commander Pulse Cannon (oriented upward)
        val cx = engine.commanderX
        val cy = engine.commanderY
        fillPaint.color = 0xFF0F172A.toInt()
        canvas.drawCircle(cx, cy, 30f, fillPaint)
        strokePaint.color = 0xFF00E5FF.toInt()
        strokePaint.strokeWidth = 3f
        canvas.drawCircle(cx, cy, 30f, strokePaint)

        val recoilShift = engine.commanderRecoil * 7f
        val ca = cos(engine.commanderAimAngle)
        val sa = sin(engine.commanderAimAngle)
        val bx = cx + ca * (34f - recoilShift)
        val by = cy + sa * (34f - recoilShift)
        strokePaint.color = 0xFF66E8FF.toInt()
        strokePaint.strokeWidth = 10f
        canvas.drawLine(cx, cy, bx, by, strokePaint)
        strokePaint.color = 0xFFF4FAFF.toInt()
        strokePaint.strokeWidth = 4f
        canvas.drawLine(cx, cy, bx, by, strokePaint)

        // Fortress & Barricade HP Bars
        val barW = 280f
        drawCitadelBar(canvas, vw * 0.5f - barW - 14f, barY + 150f, barW, 12f, barFrac, 0xFF00E5FF.toInt())
        drawCitadelBar(canvas, vw * 0.5f + 14f, barY + 150f, barW, 12f, hullFrac, 0xFF10B981.toInt())
    }

    private fun drawCitadelBar(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, frac: Float, color: Int) {
        fillPaint.color = 0xFF090D16.toInt()
        tempRect.set(x, y, x + w, y + h)
        canvas.drawRoundRect(tempRect, 4f, 4f, fillPaint)
        if (frac > 0f) {
            fillPaint.color = color
            tempRect.set(x, y, x + w * frac, y + h)
            canvas.drawRoundRect(tempRect, 4f, 4f, fillPaint)
        }
    }

    private fun drawTurretsAndRangePreview(canvas: Canvas, engine: BastionEngine, timeSec: Float, radialSlotIdx: Int) {
        for (i in engine.turretSlots.indices) {
            val slot = engine.turretSlots[i]
            val tx = engine.turretX(i)
            val ty = engine.turretY(i)

            // Translucent Range Ring Preview when placing or selecting a turret
            if (i == radialSlotIdx) {
                val previewRange = slot.type?.range ?: 580f
                val ringCol = slot.type?.color ?: 0xFF00E5FF.toInt()
                fillPaint.color = Color.argb(26, Color.red(ringCol), Color.green(ringCol), Color.blue(ringCol))
                canvas.drawCircle(tx, ty, previewRange, fillPaint)
                strokePaint.color = Color.argb(165, Color.red(ringCol), Color.green(ringCol), Color.blue(ringCol))
                strokePaint.strokeWidth = 2.2f
                canvas.drawCircle(tx, ty, previewRange, strokePaint)
            }

            // Large Turret Pad Base
            fillPaint.color = if (slot.unlocked) 0xFF0F172A.toInt() else 0xFF1E293B.toInt()
            canvas.drawCircle(tx, ty, 30f, fillPaint)
            strokePaint.color = if (!slot.unlocked) 0xFF64748B.toInt() else if (slot.type == null) 0xFF00E5FF.toInt() else slot.type!!.color
            strokePaint.strokeWidth = if (i == radialSlotIdx) 3.4f else 2.2f
            canvas.drawCircle(tx, ty, 30f, strokePaint)

            if (!slot.unlocked) {
                VectorIconRenderer.drawIcon(canvas, VectorIconKind.LOCK, tx, ty, 22f, 0xFF94A3B8.toInt(), fillPaint, strokePaint, panelPath)
                continue
            }

            val tType = slot.type
            if (tType == null) {
                // Crisp '+' Build Icon
                val pulse = 0.7f + 0.3f * sin(timeSec * 4f)
                strokePaint.color = Color.argb((pulse * 255).toInt(), 0, 229, 255)
                strokePaint.strokeWidth = 3.2f
                canvas.drawLine(tx - 11f, ty, tx + 11f, ty, strokePaint)
                canvas.drawLine(tx, ty - 11f, tx, ty + 11f, strokePaint)
                continue
            }

            // Lv1 -> Lv2 -> Lv3 Articulated Turret Evolution (oriented vertically)
            val ca = cos(slot.aimAngle)
            val sa = sin(slot.aimAngle)
            val rec = slot.recoil * 6f
            val barrelLen = 24f + slot.level * 5f
            val bx = tx + ca * (barrelLen - rec)
            val by = ty + sa * (barrelLen - rec)

            if (slot.level >= 2) {
                val px = -sa * 7f
                val py = ca * 7f
                strokePaint.color = tType.color
                strokePaint.strokeWidth = 4.5f
                canvas.drawLine(tx + px, ty + py, bx + px, by + py, strokePaint)
                canvas.drawLine(tx - px, ty - py, bx - px, by - py, strokePaint)
            } else {
                strokePaint.color = tType.color
                strokePaint.strokeWidth = 6f
                canvas.drawLine(tx, ty, bx, by, strokePaint)
            }
            if (slot.level >= 3) {
                strokePaint.color = 0xFFF4FAFF.toInt()
                strokePaint.strokeWidth = 2.5f
                canvas.drawCircle(tx, ty, 22f, strokePaint)
            }
            fillPaint.color = tType.color
            canvas.drawCircle(tx, ty, 13f, fillPaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(tx, ty, 5f, fillPaint)
        }
    }

    private fun drawEnemies(canvas: Canvas, engine: BastionEngine, timeSec: Float) {
        for (i in engine.enemies.indices) {
            val e = engine.enemies[i]
            if (!e.active) continue

            // 1.8x-2.2x larger readable silhouettes using real SpriteCache sprites
            val visualScale = if (e.isBoss) 2.1f else 1.85f
            val drawR = e.radius * visualScale

            // Dark Oval Ground Contact Shadow beneath every unit
            fillPaint.color = 0x99000000.toInt()
            tempRect.set(e.x - drawR * 0.72f, e.y + drawR * 0.42f, e.x + drawR * 0.72f, e.y + drawR * 0.85f)
            canvas.drawOval(tempRect, fillPaint)

            // Focus-Fire Reticle
            if (e.id == engine.focusedEnemyId) {
                strokePaint.color = 0xFF00E5FF.toInt()
                strokePaint.strokeWidth = 2.8f
                canvas.drawCircle(e.x, e.y, drawR + 8f + sin(timeSec * 9f) * 3f, strokePaint)
            }

            val bmp = if (e.bossArchetype != null) {
                spriteCache.getBossBitmap(e.bossArchetype!!)
            } else {
                spriteCache.getEnemyBitmap(e.type)
            }

            // Face downward (+90 degrees) toward the Grand Citadel
            canvas.save()
            canvas.translate(e.x, e.y)
            canvas.rotate(90f)
            tempRect.set(-drawR, -drawR, drawR, drawR)
            canvas.drawBitmap(bmp, null, tempRect, bitmapPaint)
            canvas.restore()

            // Red/Orange threat ring + white hitFlash
            if (e.hitFlash > 0f) {
                strokePaint.color = 0xFFF4FAFF.toInt()
                strokePaint.strokeWidth = 3f
                canvas.drawCircle(e.x, e.y, drawR * 0.9f, strokePaint)
            } else if (e.shieldActive) {
                strokePaint.color = 0xFFFF7A00.toInt()
                strokePaint.strokeWidth = 2.6f
                canvas.drawArc(e.x - drawR, e.y - drawR, e.x + drawR, e.y + drawR, 20f, 140f, false, strokePaint)
            }

            // Damaged-only HP bar
            if (e.hp < e.maxHp) {
                val bw = max(34f, drawR * 1.4f)
                val bx = e.x - bw * 0.5f
                val by = e.y - drawR - 12f
                fillPaint.color = 0xCC090D16.toInt()
                canvas.drawRect(bx, by, bx + bw, by + 6f, fillPaint)
                val frac = (e.hp / e.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
                fillPaint.color = 0xFFFF2A4B.toInt()
                canvas.drawRect(bx, by, bx + bw * frac, by + 6f, fillPaint)
            }
        }
    }

    private fun drawProjectilesAndBeams(canvas: Canvas, engine: BastionEngine, timeSec: Float) {
        for (i in engine.beams.indices) {
            val b = engine.beams[i]
            if (!b.active) continue
            val frac = (b.life / b.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            strokePaint.color = Color.argb((frac * 240).toInt(), Color.red(b.color), Color.green(b.color), Color.blue(b.color))
            strokePaint.strokeWidth = b.width * frac
            canvas.drawLine(b.x1, b.y1, b.x2, b.y2, strokePaint)
            strokePaint.color = Color.argb((frac * 255).toInt(), 244, 250, 255)
            strokePaint.strokeWidth = max(2f, b.width * 0.35f * frac)
            canvas.drawLine(b.x1, b.y1, b.x2, b.y2, strokePaint)
        }

        for (i in engine.projectiles.indices) {
            val p = engine.projectiles[i]
            if (!p.active) continue
            if (p.isMortar) {
                // Pseudo-3D Vertical Mortar Lob: separated dark ground shadow + sine-loft scale
                val loft = sin(p.arcProgress * PI.toFloat())
                val groundShadowScale = 1.0f - loft * 0.35f
                fillPaint.color = 0x88000000.toInt()
                tempRect.set(p.x - 10f * groundShadowScale, p.y - 6f * groundShadowScale, p.x + 10f * groundShadowScale, p.y + 6f * groundShadowScale)
                canvas.drawOval(tempRect, fillPaint)

                val shellY = p.y - loft * 84f
                val shellScale = 1.0f + loft * 0.75f
                fillPaint.color = 0xFF38BDF8.toInt()
                canvas.drawCircle(p.x, shellY, 8f * shellScale, fillPaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(p.x, shellY, 3.8f * shellScale, fillPaint)
            } else {
                fillPaint.color = if (p.isEnemy) 0xFFFF2A4B.toInt() else p.color
                canvas.drawCircle(p.x, p.y, if (p.isEnemy) 6.5f else 5.5f, fillPaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(p.x, p.y, 2.5f, fillPaint)
            }
        }
    }

    private fun drawParticlesAndScrap(canvas: Canvas, engine: BastionEngine, timeSec: Float) {
        for (i in engine.particles.indices) {
            val pt = engine.particles[i]
            if (!pt.active) continue
            val frac = (pt.life / pt.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            if (pt.isRing) {
                strokePaint.color = Color.argb((frac * 200).toInt(), Color.red(pt.color), Color.green(pt.color), Color.blue(pt.color))
                strokePaint.strokeWidth = 3f
                canvas.drawCircle(pt.x, pt.y, pt.radius * (1.15f - frac * 0.6f), strokePaint)
            } else {
                fillPaint.color = Color.argb((frac * 230).toInt(), Color.red(pt.color), Color.green(pt.color), Color.blue(pt.color))
                canvas.drawCircle(pt.x, pt.y, pt.radius * frac, fillPaint)
            }
        }
        for (i in engine.scrapOrbs.indices) {
            val orb = engine.scrapOrbs[i]
            if (!orb.active) continue
            fillPaint.color = 0xFFFACC15.toInt()
            canvas.drawCircle(orb.x, orb.y, 6.5f + sin(timeSec * 10f) * 1f, fillPaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(orb.x, orb.y, 2.5f, fillPaint)
        }
    }

    private fun drawOnWallRadialWheel(
        canvas: Canvas,
        engine: BastionEngine,
        slotIdx: Int,
        rcx: Float,
        rcy: Float,
        scale: Float,
        metrics: UiMetrics?
    ) {
        val slot = engine.turretSlots.getOrNull(slotIdx) ?: return
        val safeScale = scale.coerceAtLeast(0.5f)
        val nodeR = max(34f, (metrics?.bastionWheelNodeRadius ?: 56f) / safeScale)
        val wheelR = max(96f, nodeR * 2.75f)
        val minCx = wheelR + nodeR + 12f
        val maxCx = max(minCx, VIRTUAL_W - wheelR - nodeR - 12f)
        val clampedX = rcx.coerceIn(minCx, maxCx)
        val minCy = engine.breachY + wheelR + nodeR + 12f
        val maxCy = max(minCy, engine.barricadeY - 8f)
        val clampedY = rcy.coerceIn(minCy, maxCy)
        val txtSz = max((metrics?.minTextPx ?: 26f) / safeScale, 16f)

        strokePaint.color = 0xCC00E5FF.toInt()
        strokePaint.strokeWidth = 2.4f
        canvas.drawCircle(clampedX, clampedY, wheelR, strokePaint)

        if (slot.type == null) {
            val types = BastionTurretType.entries
            val angles = floatArrayOf(-150f, -110f, -70f, -30f)
            for (i in types.indices) {
                val a = Math.toRadians(angles[i].toDouble()).toFloat()
                val bx = clampedX + cos(a) * wheelR
                val by = clampedY + sin(a) * wheelR
                val t = types[i]
                val canAfford = engine.battleScrap >= t.baseCost
                fillPaint.color = if (canAfford) 0xEE0F172A.toInt() else 0xCC1E293B.toInt()
                canvas.drawCircle(bx, by, nodeR, fillPaint)
                strokePaint.color = if (canAfford) t.color else 0xFF475569.toInt()
                strokePaint.strokeWidth = 2.6f
                canvas.drawCircle(bx, by, nodeR, strokePaint)
                VectorIconRenderer.drawIcon(canvas, VectorIconKind.TURRET, bx, by - nodeR * 0.18f, max(nodeR * 0.56f, 20f), t.color, fillPaint, strokePaint, panelPath)
                drawText(canvas, "${t.baseCost}", bx, by + nodeR * 0.62f, txtSz, if (canAfford) 0xFFFACC15.toInt() else 0xFF64748B.toInt())
            }
        } else {
            val tType = slot.type!!
            val upCost = if (slot.level < 3) BastionPricing.costForLevel(tType.baseCost, slot.level) else 0
            val angles = floatArrayOf(-145f, -90f, -35f)
            val labels = arrayOf(
                if (slot.level < 3) "ترقية $upCost" else "MAX",
                slot.priority.labelAr,
                "بيع"
            )
            val colors = intArrayOf(0xFF10B981.toInt(), 0xFF38BDF8.toInt(), 0xFFFACC15.toInt())
            for (i in 0 until 3) {
                val a = Math.toRadians(angles[i].toDouble()).toFloat()
                val bx = clampedX + cos(a) * wheelR
                val by = clampedY + sin(a) * wheelR
                fillPaint.color = 0xEE0F172A.toInt()
                canvas.drawCircle(bx, by, nodeR, fillPaint)
                strokePaint.color = colors[i]
                strokePaint.strokeWidth = 2.6f
                canvas.drawCircle(bx, by, nodeR, strokePaint)
                drawText(canvas, labels[i], bx, by + txtSz * 0.32f, txtSz, colors[i])
            }
        }
    }

    fun buildChamferedRect(path: Path, left: Float, top: Float, right: Float, bottom: Float, chamfer: Float) {
        val c = chamfer.coerceAtMost((right - left) * 0.25f).coerceAtMost((bottom - top) * 0.25f)
        path.reset()
        path.moveTo(left + c, top)
        path.lineTo(right - c, top)
        path.lineTo(right, top + c)
        path.lineTo(right, bottom - c)
        path.lineTo(right - c, bottom)
        path.lineTo(left + c, bottom)
        path.lineTo(left, bottom - c)
        path.lineTo(left, top + c)
        path.close()
    }

    fun drawText(canvas: Canvas, text: String, x: Float, y: Float, size: Float, color: Int, align: Paint.Align = Paint.Align.CENTER) {
        textShadowPaint.textSize = size
        textShadowPaint.textAlign = align
        canvas.drawText(text, x + 1.5f, y + 1.5f, textShadowPaint)
        textPaint.textSize = size
        textPaint.textAlign = align
        textPaint.color = color
        canvas.drawText(text, x, y, textPaint)
    }
}
