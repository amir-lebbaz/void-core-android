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
        val scaleX = w / 1080f

        // 1. Dark Charcoal-Navy (#0B0F1A) Siege Horizon
        canvas.drawColor(0xFF0B0F1A.toInt())

        // Subtle horizontal siege lanes & horizon grid
        strokePaint.color = 0x2238BDF8
        strokePaint.strokeWidth = 1.5f
        for (l in 0 until 3) {
            val ly = engine.laneY(l, h)
            canvas.drawLine(BastionEngine.BASTION_X * scaleX, ly, w, ly, strokePaint)
            strokePaint.color = 0x1106B6D4
            canvas.drawLine(BastionEngine.BASTION_X * scaleX, ly - 48f, w, ly - 48f, strokePaint)
            canvas.drawLine(BastionEngine.BASTION_X * scaleX, ly + 48f, w, ly + 48f, strokePaint)
            strokePaint.color = 0x2238BDF8
        }

        // 2. Frontline Stasis Strip (electrified ground zone)
        if (engine.stasisLevel > 0) {
            val sx1 = BastionEngine.STASIS_X1 * scaleX
            val sx2 = BastionEngine.STASIS_X2 * scaleX
            val syTop = h * 0.28f
            val syBot = h * 0.78f
            fillPaint.color = 0x2206B6D4
            canvas.drawRect(sx1, syTop, sx2, syBot, fillPaint)
            strokePaint.color = 0x8822D3EE.toInt()
            strokePaint.strokeWidth = 2.5f
            canvas.drawRect(sx1, syTop, sx2, syBot, strokePaint)
        }

        // 3. Auto-Minefield
        for (m in engine.mines) {
            if (!m.armed) continue
            val mx = m.x * scaleX
            val my = engine.laneY(m.lane, h)
            fillPaint.color = 0xFF14B8A6.toInt()
            canvas.drawCircle(mx, my, 10f, fillPaint)
            strokePaint.color = 0xFFF4FAFF.toInt()
            strokePaint.strokeWidth = 2f
            canvas.drawCircle(mx, my, 14f + sin(timeSec * 8f) * 2f, strokePaint)
        }

        // 4. Energy Barricade Shield Wall
        val barX = BastionEngine.BARRICADE_X * scaleX
        val barTop = h * 0.27f
        val barBot = h * 0.79f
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

        // 5. Multi-Deck Armored Bastion Tower (Left Zone)
        val bx = BastionEngine.BASTION_X * scaleX
        val bLeft = 24f * scaleX
        val bTop = h * 0.22f
        val bBot = h * 0.80f
        buildChamferedRect(panelPath, bLeft, bTop, bx + 28f * scaleX, bBot, 16f)
        fillPaint.color = 0xFF10192D.toInt()
        canvas.drawPath(panelPath, fillPaint)
        strokePaint.color = 0xFF06B6D4.toInt()
        strokePaint.strokeWidth = 3.2f
        canvas.drawPath(panelPath, strokePaint)

        // Commander Balcony + Garrisoned Game 1 Hero Silhouette
        val heroY = h * 0.20f
        fillPaint.color = 0xFF16223A.toInt()
        canvas.drawRect(bLeft + 8f, heroY - 10f, bx + 32f * scaleX, heroY + 26f, fillPaint)
        entityRenderer.drawHeroClass(
            canvas, engine.garrisonClass, bx + 6f, heroY + 4f,
            0f, 0.88f, 0.88f, 0f, 0.2f, false, timeSec, engine.upgrades.performanceMode
        )

        // 6 Visible Hardpoint Turrets (tracking & recoiling)
        for (i in engine.turretSlots.indices) {
            val slot = engine.turretSlots[i]
            val tx = engine.turretX(i) * scaleX
            val ty = engine.turretY(i, h)
            if (!slot.unlocked) {
                strokePaint.color = 0x4464748B
                strokePaint.strokeWidth = 2f
                canvas.drawCircle(tx, ty, 14f, strokePaint)
            } else {
                val tType = slot.type ?: BastionTurretType.GATLING_RAIL
                fillPaint.color = 0xFF0E1628.toInt()
                canvas.drawCircle(tx, ty, 16f, fillPaint)
                strokePaint.color = tType.color
                strokePaint.strokeWidth = 2.6f
                canvas.drawCircle(tx, ty, 16f, strokePaint)

                // Rotating recoiling barrel
                val rec = slot.recoil * 7f
                val bx2 = tx + cos(slot.aimAngle) * (24f - rec)
                val by2 = ty + sin(slot.aimAngle) * (24f - rec)
                strokePaint.color = 0xFFF4FAFF.toInt()
                strokePaint.strokeWidth = 4.5f
                canvas.drawLine(tx, ty, bx2, by2, strokePaint)
            }
        }

        // 6. Enemies & Bosses (from SpriteCache + ProceduralEntityRenderer)
        for (i in engine.enemies.indices) {
            val e = engine.enemies[i]
            if (!e.active) continue
            val ex = e.x * scaleX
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
            fillPaint.color = if (e.isBoss) 0xFFFF2A4B.toInt() else 0xFFFF7A00.toInt()
            canvas.drawRect(ex - 22f, ey - e.radius - 12f, ex - 22f + 44f * hpFrac, ey - e.radius - 6f, fillPaint)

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
            val px = p.x * scaleX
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
            canvas.drawLine(b.x1 * scaleX, b.y1, b.x2 * scaleX, b.y2, glowPaint)
            glowPaint.alpha = 255
            strokePaint.color = 0xFFF4FAFF.toInt()
            strokePaint.strokeWidth = b.width * 0.55f
            canvas.drawLine(b.x1 * scaleX, b.y1, b.x2 * scaleX, b.y2, strokePaint)
        }
        for (i in engine.particles.indices) {
            val pt = engine.particles[i]
            if (!pt.active) continue
            val frac = (pt.life / pt.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            if (pt.isRing) {
                strokePaint.color = Color.argb((frac * 220).toInt(), Color.red(pt.color), Color.green(pt.color), Color.blue(pt.color))
                strokePaint.strokeWidth = 4f * frac + 1.5f
                canvas.drawCircle(pt.x * scaleX, pt.y, pt.radius * (1f - frac * 0.7f), strokePaint)
            }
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
