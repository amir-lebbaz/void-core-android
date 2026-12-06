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
import kotlin.math.sin

/**
 * Zero-Allocation Side-View Fortress Defense Renderer (VOID BASTION).
 * Reuses SpriteCache + ProceduralEntityRenderer for silhouettes and keeps
 * zero BlurMaskFilter / setShadowLayer / per-frame object allocations.
 */
class BastionRenderer {

    companion object {
        const val VIRTUAL_W = 1080f
        const val VIRTUAL_H = 1920f

        fun computeScale(w: Float, h: Float): Float {
            if (w <= 0f || h <= 0f) return 1f
            return kotlin.math.min(w / VIRTUAL_W, h / VIRTUAL_H).coerceAtLeast(0.25f)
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

    // Cached Boss adapters for ProceduralEntityRenderer (zero per-frame allocation)
    private val bossAdapters = java.util.EnumMap<BossArchetype, Enemy>(BossArchetype::class.java).apply {
        for (arch in BossArchetype.entries) {
            put(arch, Enemy(0, EnemyType.MEGA_BOSS, 0f, 0f, 1f, 1f, 0f, 58f).apply { bossArchetype = arch })
        }
    }

    fun release() {
        spriteCache.release()
    }

    fun render(canvas: Canvas, engine: BastionEngine, w: Float, h: Float, timeSec: Float) {
        spriteCache.ensureBaked()
        val scale = computeScale(w, h)
        val offX = computeOffsetX(w, scale)
        val offY = computeOffsetY(h, scale)
        val vh = VIRTUAL_H
        val vw = VIRTUAL_W

        // 1. Dark Charcoal-Navy (#0B0F1A) Siege Horizon (full screen)
        canvas.drawColor(0xFF0B0F1A.toInt())

        canvas.save()
        canvas.translate(offX, offY)
        canvas.scale(scale, scale)

        // 1b. 2-Layer Parallax Industrial Horizon (Distant + Midground Silhouettes)
        val horizonY = vh * 0.27f
        fillPaint.color = 0xFF0E1628.toInt()
        for (i in 0 until 6) {
            val tx = 180f + i * 165f
            val th = 95f + (i % 3) * 42f
            canvas.drawRect(tx, horizonY - th, tx + 64f, horizonY, fillPaint)
            fillPaint.color = 0x4406B6D4
            canvas.drawCircle(tx + 32f, horizonY - th + 12f, 4f, fillPaint)
            fillPaint.color = 0xFF0E1628.toInt()
        }
        fillPaint.color = 0xFF131E34.toInt()
        for (i in 0 until 5) {
            val mx = 220f + i * 195f
            val mh = 55f + (i % 2) * 28f
            canvas.drawRect(mx, horizonY - mh, mx + 92f, horizonY, fillPaint)
        }

        // Subtle horizontal siege lanes & horizon grid
        strokePaint.color = 0x2238BDF8
        strokePaint.strokeWidth = 1.5f
        for (l in 0 until 3) {
            val ly = engine.laneY(l, vh)
            canvas.drawLine(BastionEngine.BASTION_X, ly, vw, ly, strokePaint)
            strokePaint.color = 0x1106B6D4
            canvas.drawLine(BastionEngine.BASTION_X, ly - 48f, vw, ly - 48f, strokePaint)
            canvas.drawLine(BastionEngine.BASTION_X, ly + 48f, vw, ly + 48f, strokePaint)
            strokePaint.color = 0x2238BDF8
        }

        // 2. Frontline Stasis Strip (electrified ground zone)
        if (engine.stasisLevel > 0) {
            val sx1 = BastionEngine.STASIS_X1
            val sx2 = BastionEngine.STASIS_X2
            val syTop = vh * 0.28f
            val syBot = vh * 0.78f
            fillPaint.color = 0x2206B6D4
            canvas.drawRect(sx1, syTop, sx2, syBot, fillPaint)
            strokePaint.color = 0x8822D3EE.toInt()
            strokePaint.strokeWidth = 2.5f
            canvas.drawRect(sx1, syTop, sx2, syBot, strokePaint)
        }

        // 3. Auto-Minefield
        for (m in engine.mines) {
            if (!m.armed) continue
            val mx = m.x
            val my = engine.laneY(m.lane, vh)
            fillPaint.color = 0xFF14B8A6.toInt()
            canvas.drawCircle(mx, my, 10f, fillPaint)
            strokePaint.color = 0xFFF4FAFF.toInt()
            strokePaint.strokeWidth = 2f
            canvas.drawCircle(mx, my, 14f + sin(timeSec * 8f) * 2f, strokePaint)
        }

        // 4. Energy Barricade Shield Wall
        val barX = BastionEngine.BARRICADE_X
        val barTop = vh * 0.27f
        val barBot = vh * 0.79f
        if (engine.barricadeHp > 0f) {
            val barFrac = (engine.barricadeHp / engine.barricadeMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            glowPaint.color = 0xFF06B6D4.toInt()
            glowPaint.alpha = 140
            glowPaint.strokeWidth = 14f
            canvas.drawLine(barX, barTop, barX, barBot, glowPaint)
            glowPaint.alpha = 255
            strokePaint.color = 0xFF38BDF8.toInt()
            strokePaint.strokeWidth = 5f
            canvas.drawLine(barX, barBot - (barBot - barTop) * barFrac, barX, barBot, strokePaint)
        } else {
            strokePaint.color = 0x4464748B
            strokePaint.strokeWidth = 3f
            canvas.drawLine(barX, barTop, barX, barBot, strokePaint)
        }

        // 5. Multi-Deck Armored Bastion Tower (Left Zone) + Progressive Damage States
        val bx = BastionEngine.BASTION_X
        val bLeft = 24f
        val bTop = vh * 0.22f
        val bBot = vh * 0.80f
        val hullFrac = (engine.bastionHp / engine.bastionMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        buildChamferedRect(panelPath, bLeft, bTop, bx + 28f, bBot, 16f)
        fillPaint.color = 0xFF10192D.toInt()
        canvas.drawPath(panelPath, fillPaint)
        strokePaint.color = when {
            hullFrac < 0.30f -> 0xFFFF2A4B.toInt()
            hullFrac < 0.60f -> 0xFFF59E0B.toInt()
            else -> 0xFF06B6D4.toInt()
        }
        strokePaint.strokeWidth = 3.2f
        canvas.drawPath(panelPath, strokePaint)

        if (hullFrac < 0.60f) {
            val flicker = 0.55f + 0.45f * sin(timeSec * 14f)
            strokePaint.color = Color.argb((flicker * 200).toInt(), 245, 158, 11)
            strokePaint.strokeWidth = 2.6f
            canvas.drawLine(bLeft + 18f, bTop + 140f, bx + 12f, bTop + 210f, strokePaint)
            canvas.drawLine(bx - 10f, bTop + 340f, bLeft + 26f, bTop + 420f, strokePaint)
        }
        if (hullFrac < 0.30f) {
            val alarm = 0.5f + 0.5f * sin(timeSec * 22f)
            strokePaint.color = Color.argb((alarm * 235).toInt(), 255, 42, 75)
            strokePaint.strokeWidth = 3.5f
            canvas.drawLine(bLeft + 14f, bBot - 180f, bx + 16f, bBot - 95f, strokePaint)
            canvas.drawCircle(bx - 12f, (bTop + bBot) * 0.5f, 22f + alarm * 8f, strokePaint)
        }

        // Commander Balcony + Garrisoned Game 1 Hero Silhouette
        val heroY = vh * 0.20f
        fillPaint.color = 0xFF16223A.toInt()
        canvas.drawRect(bLeft + 8f, heroY - 10f, bx + 32f, heroY + 26f, fillPaint)
        entityRenderer.drawHeroClass(
            canvas, engine.garrisonClass, bx + 6f, heroY + 4f,
            0f, 0.88f, 0.88f, 0f, 0.2f, false, timeSec, engine.upgrades.performanceMode
        )

        // 6 Visible Hardpoint Turrets (4 distinct articulated models + Lv3+ Overclock aura)
        for (i in engine.turretSlots.indices) {
            val slot = engine.turretSlots[i]
            val tx = engine.turretX(i)
            val ty = engine.turretY(i, vh)
            if (!slot.unlocked) {
                strokePaint.color = 0x4464748B
                strokePaint.strokeWidth = 2f
                canvas.drawCircle(tx, ty, 14f, strokePaint)
            } else {
                val tType = slot.type ?: BastionTurretType.GATLING_RAIL
                if (slot.level >= 3) {
                    strokePaint.color = 0xCCFACC15.toInt()
                    strokePaint.strokeWidth = 2f
                    canvas.drawCircle(tx, ty, 22f + sin(timeSec * 7f) * 1.8f, strokePaint)
                }
                fillPaint.color = 0xFF0E1628.toInt()
                canvas.drawCircle(tx, ty, 16f, fillPaint)
                strokePaint.color = tType.color
                strokePaint.strokeWidth = 2.6f
                canvas.drawCircle(tx, ty, 16f, strokePaint)

                val rec = slot.recoil * 7f
                val ca = cos(slot.aimAngle)
                val sa = sin(slot.aimAngle)
                val px = -sa
                val py = ca
                when (tType) {
                    BastionTurretType.GATLING_RAIL -> {
                        strokePaint.color = 0xFFF4FAFF.toInt()
                        strokePaint.strokeWidth = 3f
                        val len = 25f - rec
                        canvas.drawLine(tx + px * 4f, ty + py * 4f, tx + ca * len + px * 4f, ty + sa * len + py * 4f, strokePaint)
                        canvas.drawLine(tx - px * 4f, ty - py * 4f, tx + ca * len - px * 4f, ty + sa * len - py * 4f, strokePaint)
                    }
                    BastionTurretType.CRYO_MORTAR -> {
                        strokePaint.color = tType.color
                        strokePaint.strokeWidth = 8f
                        val len = 20f - rec * 0.8f
                        canvas.drawLine(tx, ty, tx + ca * len, ty + sa * len, strokePaint)
                        fillPaint.color = 0xFFE0F2FE.toInt()
                        canvas.drawCircle(tx - ca * 6f, ty - sa * 6f, 6f, fillPaint)
                    }
                    BastionTurretType.TESLA_COIL -> {
                        strokePaint.color = 0xFFD8B4FE.toInt()
                        strokePaint.strokeWidth = 2.5f
                        canvas.drawCircle(tx, ty, 10f, strokePaint)
                        fillPaint.color = 0xFFF4FAFF.toInt()
                        canvas.drawCircle(tx + ca * 14f, ty + sa * 14f, 4.5f, fillPaint)
                    }
                    BastionTurretType.PIERCE_RAILGUN -> {
                        strokePaint.color = 0xFFFACC15.toInt()
                        strokePaint.strokeWidth = 2.8f
                        val len = 32f - rec
                        canvas.drawLine(tx + px * 3.5f, ty + py * 3.5f, tx + ca * len + px * 3.5f, ty + sa * len + py * 3.5f, strokePaint)
                        canvas.drawLine(tx - px * 3.5f, ty - py * 3.5f, tx + ca * len - px * 3.5f, ty + sa * len - py * 3.5f, strokePaint)
                        strokePaint.color = 0xFFF4FAFF.toInt()
                        strokePaint.strokeWidth = 2f
                        canvas.drawLine(tx, ty, tx + ca * (len - 4f), ty + sa * (len - 4f), strokePaint)
                    }
                }
            }
        }

        // 6. Enemies & Bosses (from SpriteCache + ProceduralEntityRenderer)
        for (i in engine.enemies.indices) {
            val e = engine.enemies[i]
            if (!e.active) continue
            val ex = e.x
            val ey = e.y
            if (e.isBoss && e.bossArchetype != null) {
                val adapter = bossAdapters[e.bossArchetype]!!
                adapter.x = ex
                adapter.y = ey
                adapter.radius = e.radius
                adapter.angle = Math.PI.toFloat()
                adapter.hitFlash = e.hitFlash
                adapter.enraged = e.hp < e.maxHp * 0.5f
                entityRenderer.drawBoss(canvas, adapter, timeSec)
            } else {
                val bmp = spriteCache.getEnemyBitmap(e.type)
                val r = e.radius * 1.45f
                canvas.save()
                canvas.translate(ex, ey)
                canvas.rotate(180f) // facing left toward Bastion
                tempRect.set(-r, -r, r, r)
                canvas.drawBitmap(bmp, null, tempRect, bitmapPaint)
                if (e.hitFlash > 0f) {
                    fillPaint.color = 0xAAFFFFFF.toInt()
                    canvas.drawCircle(0f, 0f, e.radius * 0.78f, fillPaint)
                }
                canvas.restore()
            }

            // Enemy HP Bar
            val hpFrac = (e.hp / e.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            fillPaint.color = 0xAA0F172A.toInt()
            canvas.drawRect(ex - 22f, ey - e.radius - 12f, ex + 22f, ey - e.radius - 6f, fillPaint)
            fillPaint.color = if (e.isBoss || e.isNemesis) 0xFFFF2A4B.toInt() else 0xFFFF7A00.toInt()
            canvas.drawRect(ex - 22f, ey - e.radius - 12f, ex - 22f + 44f * hpFrac, ey - e.radius - 6f, fillPaint)

            // Nemesis Crimson-Gold Spiked Crown (ON TOP)
            if (e.isNemesis) {
                val cy = ey - e.radius - 20f
                panelPath.reset()
                panelPath.moveTo(ex - 16f, cy)
                panelPath.lineTo(ex - 18f, cy - 14f)
                panelPath.lineTo(ex - 6f, cy - 6f)
                panelPath.lineTo(ex, cy - 18f)
                panelPath.lineTo(ex + 6f, cy - 6f)
                panelPath.lineTo(ex + 18f, cy - 14f)
                panelPath.lineTo(ex + 16f, cy)
                panelPath.close()
                fillPaint.color = 0xFFFF2A4B.toInt()
                canvas.drawPath(panelPath, fillPaint)
                strokePaint.color = 0xFFFACC15.toInt()
                strokePaint.strokeWidth = 2.2f
                canvas.drawPath(panelPath, strokePaint)
            }

            // Tap-to-Focus Cyan Crosshair Reticle
            if (e.id == engine.focusedEnemyId) {
                strokePaint.color = 0xFF22D3EE.toInt()
                strokePaint.strokeWidth = 3f
                val cr = e.radius + 12f + sin(timeSec * 10f) * 3f
                canvas.drawCircle(ex, ey, cr, strokePaint)
                canvas.drawLine(ex - cr - 6f, ey, ex + cr + 6f, ey, strokePaint)
                canvas.drawLine(ex, ey - cr - 6f, ex, ey + cr + 6f, strokePaint)
            }
        }

        // 7. Projectiles (Enemy bullets RED ON TOP, Ally bullets cool cyan/gold/blue)
        for (i in engine.projectiles.indices) {
            val p = engine.projectiles[i]
            if (!p.active) continue
            val px = p.x
            val py = p.y
            fillPaint.color = if (p.isEnemy) 0xFFFF2A4B.toInt() else p.color
            canvas.drawCircle(px, py, if (p.isMortar) 9f else 6f, fillPaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(px, py, 3f, fillPaint)
        }

        // 8. Beams & Particles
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
                strokePaint.strokeWidth = 4f * frac + 1.5f
                canvas.drawCircle(pt.x, pt.y, pt.radius * (1f - frac * 0.7f), strokePaint)
            }
        }
        canvas.restore()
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
