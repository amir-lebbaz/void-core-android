package com.unexus.voidcore.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Zero-Allocation 1280x720 Side-Siege Renderer for VOID BASTION (Game 2).
 * Grounded twilight cyber-horizon, armored siege deck, contact shadows, stepped Bastion,
 * Commander Main Cannon, Lv1-Lv3 physical turret evolutions, and On-Tower Radial Wheel.
 */
class BastionRenderer {

    companion object {
        const val VIRTUAL_W = 1280f
        const val VIRTUAL_H = 720f

        fun computeScale(w: Float, h: Float): Float {
            if (w <= 0f || h <= 0f) return 1f
            return min(w / VIRTUAL_W, h / VIRTUAL_H).coerceAtLeast(0.25f)
        }

        fun computeOffsetX(w: Float, scale: Float): Float = (w - VIRTUAL_W * scale) * 0.5f
        fun computeOffsetY(h: Float, scale: Float): Float = (h - VIRTUAL_H * scale) * 0.5f

        fun screenToVirtualX(sx: Float, w: Float, h: Float): Float {
            val s = computeScale(w, h)
            return (sx - computeOffsetX(w, s)) / s
        }

        fun screenToVirtualY(sy: Float, w: Float, h: Float): Float {
            val s = computeScale(w, h)
            return (sy - computeOffsetY(h, s)) / s
        }
    }

    val spriteCache = SpriteCache()
    val entityRenderer = ProceduralEntityRenderer()

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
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
        radialCy: Float = 0f
    ) {
        spriteCache.ensureBaked()
        val scale = computeScale(w, h)
        val offX = computeOffsetX(w, scale)
        val offY = computeOffsetY(h, scale)
        val vw = VIRTUAL_W
        val vh = VIRTUAL_H

        // Full-screen letterbox backdrop
        canvas.drawColor(0xFF0A0F1E.toInt())

        canvas.save()
        canvas.translate(offX, offY)
        canvas.scale(scale, scale)
        if (engine.microShake > 0.1f) {
            canvas.translate(sin(timeSec * 90f) * engine.microShake, cos(timeSec * 75f) * engine.microShake * 0.6f)
        }

        // 1. Top 35% Sky/Horizon (y = 0..252) + 2 Parallax Megastructure Layers + Embers
        val horizonY = vh * 0.35f
        fillPaint.color = 0xFF0A0F1E.toInt()
        canvas.drawRect(0f, 0f, vw, horizonY * 0.55f, fillPaint)
        fillPaint.color = 0xFF141E36.toInt()
        canvas.drawRect(0f, horizonY * 0.55f, vw, horizonY, fillPaint)

        // Parallax Layer 1 (distant spires)
        fillPaint.color = 0xFF0D1529.toInt()
        for (i in 0 until 8) {
            val sx = 120f + i * 155f
            val sh = 85f + (i % 3) * 38f
            canvas.drawRect(sx, horizonY - sh, sx + 56f, horizonY, fillPaint)
        }
        // Parallax Layer 2 (mid-ground industrial gantry)
        fillPaint.color = 0xFF121B31.toInt()
        for (i in 0 until 6) {
            val mx = 220f + i * 190f
            val mh = 48f + (i % 2) * 26f
            canvas.drawRect(mx, horizonY - mh, mx + 88f, horizonY, fillPaint)
            fillPaint.color = 0x5500E5FF
            canvas.drawCircle(mx + 44f, horizonY - mh + 10f, 3f, fillPaint)
            fillPaint.color = 0xFF121B31.toInt()
        }
        // Pooled atmospheric embers
        fillPaint.color = 0x4438BDF8
        for (i in 0 until 16) {
            val ex = ((i * 97f + timeSec * (14f + (i % 3) * 6f)) % vw)
            val ey = 35f + (i * 43f) % (horizonY - 45f)
            canvas.drawCircle(ex, ey, 2.2f, fillPaint)
        }

        // 2. Bottom 65% Armored Siege Deck (y = 252..720)
        fillPaint.color = 0xFF151D2E.toInt()
        canvas.drawRect(0f, horizonY, vw, vh, fillPaint)
        fillPaint.color = 0xFF1D283E.toInt()
        canvas.drawRect(0f, horizonY, vw, horizonY + 8f, fillPaint)

        // Perspective lane lines, steel plate joints, and distance tick markers
        strokePaint.color = 0x2438BDF8
        strokePaint.strokeWidth = 1.6f
        for (l in 0 until 3) {
            val ly = engine.laneY(l, vh)
            canvas.drawLine(BastionEngine.BASTION_X, ly, vw, ly, strokePaint)
        }
        strokePaint.color = 0x1A64748B
        strokePaint.strokeWidth = 1.2f
        for (tick in 0 until 10) {
            val tx = 340f + tick * 95f
            canvas.drawLine(tx, horizonY + 8f, tx - 30f, vh, strokePaint)
        }

        // Glowing Cyan Defense Perimeter Line in front of Barricade
        strokePaint.color = 0x8800E5FF.toInt()
        strokePaint.strokeWidth = 3f
        canvas.drawLine(315f, horizonY + 12f, 315f, vh - 24f, strokePaint)

        // Scorch Marks & Frost Zones on Deck
        for (i in engine.scorchMarks.indices) {
            val sc = engine.scorchMarks[i]
            if (!sc.active) continue
            val a = ((sc.life / sc.maxLife) * 110).toInt().coerceIn(0, 110)
            fillPaint.color = Color.argb(a, 5, 8, 17)
            tempRect.set(sc.x - sc.radius, sc.y - sc.radius * 0.4f, sc.x + sc.radius, sc.y + sc.radius * 0.4f)
            canvas.drawOval(tempRect, fillPaint)
        }
        for (i in engine.frostZones.indices) {
            val fz = engine.frostZones[i]
            if (!fz.active) continue
            fillPaint.color = 0x3338BDF8
            tempRect.set(fz.x - fz.radius, fz.y - fz.radius * 0.48f, fz.x + fz.radius, fz.y + fz.radius * 0.48f)
            canvas.drawOval(tempRect, fillPaint)
            strokePaint.color = 0x9938BDF8.toInt()
            strokePaint.strokeWidth = 2f
            canvas.drawOval(tempRect, strokePaint)
        }

        // Frontline Stasis Strip
        if (engine.stasisLevel > 0) {
            fillPaint.color = 0x2200E5FF
            canvas.drawRect(BastionEngine.STASIS_X1, horizonY + 24f, BastionEngine.STASIS_X2, vh - 36f, fillPaint)
            strokePaint.color = 0x8822D3EE.toInt()
            strokePaint.strokeWidth = 2f
            canvas.drawRect(BastionEngine.STASIS_X1, horizonY + 24f, BastionEngine.STASIS_X2, vh - 36f, strokePaint)
        }

        // 3. Auto-Minefield with Contact Shadows
        for (m in engine.mines) {
            if (!m.armed) continue
            val mx = m.x
            val my = engine.laneY(m.lane, vh)
            drawContactShadow(canvas, mx, my + 8f, 14f)
            fillPaint.color = 0xFF14B8A6.toInt()
            canvas.drawCircle(mx, my, 9f, fillPaint)
            strokePaint.color = 0xFFF4FAFF.toInt()
            strokePaint.strokeWidth = 2f
            canvas.drawCircle(mx, my, 13f + sin(timeSec * 8f) * 2f, strokePaint)
        }

        // 4. Energy Barricade (Hexagonal Cyan Wall + Integrated Floating Shield Bar)
        val barX = BastionEngine.BARRICADE_X
        val barTop = horizonY + 22f
        val barBot = vh - 34f
        drawContactShadow(canvas, barX, barBot + 4f, 22f)
        if (engine.barricadeHp > 0f) {
            val barFrac = (engine.barricadeHp / engine.barricadeMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            glowPaint.color = 0xFF00E5FF.toInt()
            glowPaint.alpha = 140
            glowPaint.strokeWidth = 14f
            canvas.drawLine(barX, barTop, barX, barBot, glowPaint)
            glowPaint.alpha = 255
            strokePaint.color = 0xFF38BDF8.toInt()
            strokePaint.strokeWidth = 5f
            canvas.drawLine(barX, barBot - (barBot - barTop) * barFrac, barX, barBot, strokePaint)
            // Integrated slim shield bar floating above barricade
            fillPaint.color = 0xAA0F172A.toInt()
            canvas.drawRect(barX - 28f, barTop - 16f, barX + 28f, barTop - 9f, fillPaint)
            fillPaint.color = 0xFF00E5FF.toInt()
            canvas.drawRect(barX - 28f, barTop - 16f, barX - 28f + 56f * barFrac, barTop - 9f, fillPaint)
        } else {
            strokePaint.color = 0x4464748B
            strokePaint.strokeWidth = 3f
            canvas.drawLine(barX, barTop, barX, barBot, strokePaint)
        }

        // 5. Stepped Multi-Deck Armored Bastion Tower (Left 22% of 1280f)
        val bTop = 225f
        val bBot = vh - 32f
        val hullFrac = (engine.bastionHp / engine.bastionMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        // Concrete base
        fillPaint.color = 0xFF1E293B.toInt()
        canvas.drawRect(12f, bBot - 24f, 275f, bBot + 6f, fillPaint)
        // Lower & Upper stepped steel fortress
        buildChamferedRect(panelPath, 18f, bTop + 70f, 255f, bBot - 16f, 14f)
        fillPaint.color = 0xFF10192D.toInt()
        canvas.drawPath(panelPath, fillPaint)
        strokePaint.color = when {
            hullFrac < 0.30f -> 0xFFFF2A4B.toInt()
            hullFrac < 0.60f -> 0xFFF59E0B.toInt()
            else -> 0xFF00E5FF.toInt()
        }
        strokePaint.strokeWidth = 3f
        canvas.drawPath(panelPath, strokePaint)

        // Pulsing cyan reactor windows
        fillPaint.color = if (hullFrac < 0.30f) 0x88FF2A4B.toInt() else 0x8800E5FF.toInt()
        canvas.drawRect(36f, bTop + 120f, 58f, bTop + 165f, fillPaint)
        canvas.drawRect(36f, bTop + 210f, 58f, bTop + 255f, fillPaint)

        // Progressive damage sparks
        if (hullFrac < 0.60f) {
            val fl = 0.55f + 0.45f * sin(timeSec * 16f)
            strokePaint.color = Color.argb((fl * 210).toInt(), 245, 158, 11)
            strokePaint.strokeWidth = 2.5f
            canvas.drawLine(45f, bTop + 150f, 95f, bTop + 195f, strokePaint)
        }
        if (hullFrac < 0.30f) {
            val al = 0.5f + 0.5f * sin(timeSec * 24f)
            strokePaint.color = Color.argb((al * 235).toInt(), 255, 42, 75)
            strokePaint.strokeWidth = 3.2f
            canvas.drawLine(145f, bBot - 130f, 210f, bBot - 80f, strokePaint)
        }

        // Upper Commander Balcony + Garrisoned Hero PFP + Player-Aimed Commander Main Cannon
        fillPaint.color = 0xFF16223A.toInt()
        canvas.drawRect(36f, bTop - 12f, 218f, bTop + 72f, fillPaint)
        val heroPfp = spriteCache.getHeroPortrait(engine.garrisonClass)
        tempRect.set(42f, bTop + 4f, 94f, bTop + 56f)
        canvas.drawBitmap(heroPfp, null, tempRect, bitmapPaint)
        entityRenderer.drawHeroClass(
            canvas, engine.garrisonClass, 122f, bTop + 28f,
            0f, 0.85f, 0.85f, 0f, 0.2f, false, timeSec, engine.upgrades.performanceMode
        )
        drawCommanderCannon(canvas, engine)

        // 6. 4 Large Unmistakable Turret Pads + Lv 1 -> Lv 2 -> Lv 3 Evolutions
        for (i in engine.turretSlots.indices) {
            val slot = engine.turretSlots[i]
            val tx = engine.turretX(i)
            val ty = engine.turretY(i, vh)

            if (i == radialSlotIdx && slot.unlocked && slot.type != null) {
                fillPaint.color = 0x1600E5FF
                canvas.drawCircle(tx, ty, slot.type!!.range * 0.45f, fillPaint)
                strokePaint.color = 0x5500E5FF
                strokePaint.strokeWidth = 2f
                canvas.drawCircle(tx, ty, slot.type!!.range * 0.45f, strokePaint)
            }

            if (!slot.unlocked) {
                fillPaint.color = 0xAA0B1222.toInt()
                canvas.drawCircle(tx, ty, 24f, fillPaint)
                strokePaint.color = 0x6664748B
                strokePaint.strokeWidth = 2.2f
                canvas.drawCircle(tx, ty, 24f, strokePaint)
                VectorIconRenderer.drawIcon(canvas, VectorIconKind.LOCK, tx, ty, 22f, 0xFF94A3B8.toInt(), fillPaint, strokePaint, panelPath)
            } else if (slot.type == null) {
                val pulse = 0.7f + 0.3f * sin(timeSec * 5f + i)
                fillPaint.color = 0xDD0F172A.toInt()
                canvas.drawCircle(tx, ty, 25f, fillPaint)
                strokePaint.color = Color.argb((pulse * 255).toInt(), 0, 229, 255)
                strokePaint.strokeWidth = 2.8f
                canvas.drawCircle(tx, ty, 25f, strokePaint)
                drawText(canvas, "+", tx, ty + 9f, 26f, 0xFF00E5FF.toInt())
            } else {
                drawTurretArticulated(canvas, slot, tx, ty, timeSec)
            }
        }

        // 7. Enemies & Bosses (with Ground Contact Shadows & Damaged-Only HP Bars)
        for (i in engine.enemies.indices) {
            val e = engine.enemies[i]
            if (!e.active) continue
            val ex = e.x
            val ey = e.y
            drawContactShadow(canvas, ex, ey + e.radius * 0.65f, e.radius * 0.85f)

            if (e.isBoss && e.bossArchetype != null) {
                val adapter = bossAdapters[e.bossArchetype]!!
                adapter.x = ex; adapter.y = ey; adapter.radius = e.radius
                adapter.angle = Math.PI.toFloat(); adapter.hitFlash = e.hitFlash
                adapter.enraged = e.hp < e.maxHp * 0.5f
                entityRenderer.drawBoss(canvas, adapter, timeSec)
            } else {
                val bmp = spriteCache.getEnemyBitmap(e.type)
                val r = e.radius * 1.45f
                canvas.save()
                canvas.translate(ex, ey)
                canvas.rotate(180f)
                tempRect.set(-r, -r, r, r)
                canvas.drawBitmap(bmp, null, tempRect, bitmapPaint)
                if (e.hitFlash > 0f) {
                    fillPaint.color = 0xCCFFFFFF.toInt()
                    canvas.drawCircle(0f, 0f, e.radius * 0.82f, fillPaint)
                }
                canvas.restore()
            }

            // Damaged-only enemy HP bar
            if (e.hp < e.maxHp) {
                val hpFrac = (e.hp / e.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
                fillPaint.color = 0xAA0F172A.toInt()
                canvas.drawRect(ex - 20f, ey - e.radius - 12f, ex + 20f, ey - e.radius - 7f, fillPaint)
                fillPaint.color = if (e.isBoss || e.isNemesis) 0xFFFF2A4B.toInt() else 0xFFFF7A00.toInt()
                canvas.drawRect(ex - 20f, ey - e.radius - 12f, ex - 20f + 40f * hpFrac, ey - e.radius - 7f, fillPaint)
            }

            if (e.isNemesis) {
                val cy = ey - e.radius - 20f
                panelPath.reset()
                panelPath.moveTo(ex - 14f, cy); panelPath.lineTo(ex - 16f, cy - 12f)
                panelPath.lineTo(ex - 5f, cy - 5f); panelPath.lineTo(ex, cy - 16f)
                panelPath.lineTo(ex + 5f, cy - 5f); panelPath.lineTo(ex + 16f, cy - 12f)
                panelPath.lineTo(ex + 14f, cy); panelPath.close()
                fillPaint.color = 0xFFFF2A4B.toInt()
                canvas.drawPath(panelPath, fillPaint)
                strokePaint.color = 0xFFFACC15.toInt()
                strokePaint.strokeWidth = 2f
                canvas.drawPath(panelPath, strokePaint)
            }

            if (e.id == engine.focusedEnemyId) {
                strokePaint.color = 0xFF00E5FF.toInt()
                strokePaint.strokeWidth = 2.8f
                val cr = e.radius + 10f + sin(timeSec * 10f) * 3f
                canvas.drawCircle(ex, ey, cr, strokePaint)
                canvas.drawLine(ex - cr - 6f, ey, ex + cr + 6f, ey, strokePaint)
                canvas.drawLine(ex, ey - cr - 6f, ex, ey + cr + 6f, strokePaint)
            }
        }

        // 8. Gold Scrap Orbs, Projectiles, Beams & Particles
        for (i in engine.scrapOrbs.indices) {
            val orb = engine.scrapOrbs[i]
            if (!orb.active) continue
            fillPaint.color = 0xFFFACC15.toInt()
            canvas.drawCircle(orb.x, orb.y, 7f, fillPaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(orb.x, orb.y, 3f, fillPaint)
        }
        for (i in engine.projectiles.indices) {
            val p = engine.projectiles[i]
            if (!p.active) continue
            fillPaint.color = if (p.isEnemy) 0xFFFF2A4B.toInt() else p.color
            canvas.drawCircle(p.x, p.y, if (p.isMortar) 8.5f else 5.5f, fillPaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(p.x, p.y, 2.8f, fillPaint)
        }
        for (i in engine.beams.indices) {
            val b = engine.beams[i]
            if (!b.active) continue
            val frac = (b.life / b.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            glowPaint.color = b.color
            glowPaint.alpha = (frac * 210).toInt()
            glowPaint.strokeWidth = b.width * 2.5f
            canvas.drawLine(b.x1, b.y1, b.x2, b.y2, glowPaint)
            glowPaint.alpha = 255
            strokePaint.color = 0xFFF4FAFF.toInt()
            strokePaint.strokeWidth = b.width * 0.55f
            canvas.drawLine(b.x1, b.y1, b.x2, b.y2, strokePaint)
        }
        for (i in engine.particles.indices) {
            val pt = engine.particles[i]
            if (!pt.active) continue
            val frac = (pt.life / pt.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            if (pt.isRing) {
                strokePaint.color = Color.argb((frac * 220).toInt(), Color.red(pt.color), Color.green(pt.color), Color.blue(pt.color))
                strokePaint.strokeWidth = 3.5f * frac + 1.5f
                canvas.drawCircle(pt.x, pt.y, pt.radius * (1f - frac * 0.7f), strokePaint)
            } else {
                fillPaint.color = pt.color
                canvas.drawCircle(pt.x, pt.y, pt.radius * frac, fillPaint)
            }
        }

        // Commander Aim Reticle when holding on battlefield
        if (engine.commanderHolding && engine.phase == BastionPhase.SIEGE) {
            strokePaint.color = 0xAA00E5FF.toInt()
            strokePaint.strokeWidth = 2.2f
            canvas.drawCircle(engine.commanderAimX, engine.commanderAimY, 20f, strokePaint)
            canvas.drawLine(engine.commanderAimX - 26f, engine.commanderAimY, engine.commanderAimX + 26f, engine.commanderAimY, strokePaint)
            canvas.drawLine(engine.commanderAimX, engine.commanderAimY - 26f, engine.commanderAimX, engine.commanderAimY + 26f, strokePaint)
        }

        // 9. On-Tower Radial Build / Upgrade Wheel (in virtual 1280x720 space)
        if (radialSlotIdx in 0 until BastionEngine.MAX_TURRETS) {
            renderRadialWheel(canvas, engine, radialSlotIdx, radialCx, radialCy)
        }

        canvas.restore()
    }

    private fun drawContactShadow(canvas: Canvas, cx: Float, cy: Float, rx: Float) {
        fillPaint.color = 0x66000000
        tempRect.set(cx - rx, cy - rx * 0.32f, cx + rx, cy + rx * 0.32f)
        canvas.drawOval(tempRect, fillPaint)
    }

    private fun drawCommanderCannon(canvas: Canvas, engine: BastionEngine) {
        val cx = engine.commanderX
        val cy = engine.commanderY
        fillPaint.color = 0xFF0E1628.toInt()
        canvas.drawCircle(cx, cy, 18f, fillPaint)
        strokePaint.color = 0xFF00E5FF.toInt()
        strokePaint.strokeWidth = 2.5f
        canvas.drawCircle(cx, cy, 18f, strokePaint)
        val rec = engine.commanderRecoil * 7f
        val ca = cos(engine.commanderAimAngle)
        val sa = sin(engine.commanderAimAngle)
        strokePaint.color = 0xFFF4FAFF.toInt()
        strokePaint.strokeWidth = 6f
        canvas.drawLine(cx, cy, cx + ca * (32f - rec), cy + sa * (32f - rec), strokePaint)
    }

    private fun drawTurretArticulated(canvas: Canvas, slot: TurretSlot, tx: Float, ty: Float, timeSec: Float) {
        val tType = slot.type ?: return
        if (slot.level >= 3) {
            strokePaint.color = 0xCCFACC15.toInt()
            strokePaint.strokeWidth = 2.2f
            canvas.drawCircle(tx, ty, 27f + sin(timeSec * 7f) * 1.5f, strokePaint)
        }
        fillPaint.color = 0xFF0E1628.toInt()
        canvas.drawCircle(tx, ty, 21f, fillPaint)
        strokePaint.color = tType.color
        strokePaint.strokeWidth = 2.8f
        canvas.drawCircle(tx, ty, 21f, strokePaint)

        val rec = slot.recoil * 7f
        val ca = cos(slot.aimAngle)
        val sa = sin(slot.aimAngle)
        val px = -sa
        val py = ca

        when (tType) {
            BastionTurretType.GATLING_RAIL -> {
                strokePaint.color = 0xFFF4FAFF.toInt()
                strokePaint.strokeWidth = 3f
                val len = 26f + slot.level * 2f - rec
                if (slot.level == 1) {
                    canvas.drawLine(tx, ty, tx + ca * len, ty + sa * len, strokePaint)
                } else if (slot.level == 2) {
                    canvas.drawLine(tx + px * 4f, ty + py * 4f, tx + ca * len + px * 4f, ty + sa * len + py * 4f, strokePaint)
                    canvas.drawLine(tx - px * 4f, ty - py * 4f, tx + ca * len - px * 4f, ty + sa * len - py * 4f, strokePaint)
                } else {
                    canvas.drawLine(tx + px * 5f, ty + py * 5f, tx + ca * len + px * 5f, ty + sa * len + py * 5f, strokePaint)
                    canvas.drawLine(tx, ty, tx + ca * (len + 3f), ty + sa * (len + 3f), strokePaint)
                    canvas.drawLine(tx - px * 5f, ty - py * 5f, tx + ca * len - px * 5f, ty + sa * len - py * 5f, strokePaint)
                }
            }
            BastionTurretType.CRYO_MORTAR -> {
                strokePaint.color = tType.color
                strokePaint.strokeWidth = 7f + slot.level * 1.5f
                val len = 22f - rec * 0.7f
                canvas.drawLine(tx, ty, tx + ca * len, ty + sa * len, strokePaint)
                if (slot.level >= 2) {
                    fillPaint.color = 0xFFE0F2FE.toInt()
                    canvas.drawCircle(tx - ca * 7f, ty - sa * 7f, 6f + slot.level, fillPaint)
                }
            }
            BastionTurretType.TESLA_COIL -> {
                strokePaint.color = 0xFFD8B4FE.toInt()
                strokePaint.strokeWidth = 2.4f
                for (ring in 1..slot.level) {
                    canvas.drawCircle(tx, ty, 6f + ring * 4f, strokePaint)
                }
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(tx + ca * 14f, ty + sa * 14f, 4.5f, fillPaint)
            }
            BastionTurretType.PIERCE_RAILGUN -> {
                strokePaint.color = 0xFFFACC15.toInt()
                strokePaint.strokeWidth = 2.6f
                val len = 30f + slot.level * 4f - rec
                canvas.drawLine(tx + px * 4f, ty + py * 4f, tx + ca * len + px * 4f, ty + sa * len + py * 4f, strokePaint)
                canvas.drawLine(tx - px * 4f, ty - py * 4f, tx + ca * len - px * 4f, ty + sa * len - py * 4f, strokePaint)
                if (slot.level >= 2) {
                    strokePaint.color = 0xFFF4FAFF.toInt()
                    strokePaint.strokeWidth = 2.2f
                    canvas.drawLine(tx, ty, tx + ca * (len - 3f), ty + sa * (len - 3f), strokePaint)
                }
            }
        }
    }

    private fun renderRadialWheel(canvas: Canvas, engine: BastionEngine, slotIdx: Int, cx: Float, cy: Float) {
        val slot = engine.turretSlots[slotIdx]
        strokePaint.color = 0x6600E5FF
        strokePaint.strokeWidth = 2f
        canvas.drawCircle(cx, cy, 92f, strokePaint)

        if (slot.type == null) {
            val types = BastionTurretType.entries
            val dirsX = floatArrayOf(0f, 92f, 0f, -92f)
            val dirsY = floatArrayOf(-92f, 0f, 92f, 0f)
            for (i in types.indices) {
                val tt = types[i]
                val bx = cx + dirsX[i]
                val by = cy + dirsY[i]
                val canAfford = engine.battleScrap >= tt.baseCost
                fillPaint.color = if (canAfford) 0xEE0F172A.toInt() else 0xCC090D16.toInt()
                canvas.drawCircle(bx, by, 36f, fillPaint)
                strokePaint.color = if (canAfford) tt.color else 0xFF475569.toInt()
                strokePaint.strokeWidth = 2.8f
                canvas.drawCircle(bx, by, 36f, strokePaint)
                drawText(canvas, tt.nameAr.take(6), bx, by - 2f, 12f, Color.WHITE)
                drawText(canvas, "${tt.baseCost}", bx, by + 16f, 13f, if (canAfford) 0xFFFACC15.toInt() else 0xFF64748B.toInt())
            }
        } else {
            val tt = slot.type!!
            val upCost = BastionPricing.costForLevel(tt.baseCost, slot.level)
            val canUp = slot.level < 3 && engine.battleScrap >= upCost
            // Top: Upgrade
            fillPaint.color = 0xEE0F172A.toInt()
            canvas.drawCircle(cx, cy - 92f, 36f, fillPaint)
            strokePaint.color = if (canUp) 0xFF10B981.toInt() else 0xFF475569.toInt()
            strokePaint.strokeWidth = 2.8f
            canvas.drawCircle(cx, cy - 92f, 36f, strokePaint)
            drawText(canvas, if (slot.level >= 3) "MAX" else "ترقية", cx, cy - 94f, 12f, Color.WHITE)
            if (slot.level < 3) drawText(canvas, "$upCost", cx, cy - 76f, 13f, 0xFFFACC15.toInt())

            // Right: Target Priority
            canvas.drawCircle(cx + 92f, cy, 36f, fillPaint)
            strokePaint.color = 0xFF38BDF8.toInt()
            canvas.drawCircle(cx + 92f, cy, 36f, strokePaint)
            drawText(canvas, "هدف:", cx + 92f, cy - 4f, 11f, 0xFF94A3B8.toInt())
            drawText(canvas, slot.priority.labelAr.take(6), cx + 92f, cy + 14f, 12f, Color.WHITE)

            // Bottom: Sell 80%
            canvas.drawCircle(cx, cy + 92f, 36f, fillPaint)
            strokePaint.color = 0xFFFF7A00.toInt()
            canvas.drawCircle(cx, cy + 92f, 36f, strokePaint)
            drawText(canvas, "بيع", cx, cy + 88f, 13f, Color.WHITE)
            drawText(canvas, "80%", cx, cy + 106f, 12f, 0xFFFACC15.toInt())
        }
    }

    fun drawText(canvas: Canvas, text: String, x: Float, y: Float, size: Float, color: Int, align: Paint.Align = Paint.Align.CENTER) {
        textShadowPaint.textSize = size
        textShadowPaint.textAlign = align
        canvas.drawText(text, x + 1.5f, y + 2f, textShadowPaint)
        textPaint.textSize = size
        textPaint.textAlign = align
        textPaint.color = color
        canvas.drawText(text, x, y, textPaint)
    }

    fun buildChamferedRect(path: Path, l: Float, t: Float, r: Float, b: Float, cut: Float) {
        path.reset()
        path.moveTo(l + cut, t); path.lineTo(r - cut, t); path.lineTo(r, t + cut)
        path.lineTo(r, b - cut); path.lineTo(r - cut, b); path.lineTo(l + cut, b)
        path.lineTo(l, b - cut); path.lineTo(l, t + cut); path.close()
    }
}
