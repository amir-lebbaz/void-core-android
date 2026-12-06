package com.unexus.voidcore.game

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
import java.util.EnumMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pre-baked neon bitmap sprite cache (v7.5).
 * Renders rigid vector silhouettes ONCE into compact ARGB_8888 Bitmaps with a real
 * soft outer neon bloom (BlurMaskFilter) and a crisp off-white inner core (#F4FAFF).
 * Zero BlurMaskFilter or Bitmap allocations ever occur inside onDraw().
 */
class SpriteCache {

    companion object {
        const val SKIN_SIZE = 96
        const val ENEMY_SIZE = 96
        const val BOSS_SIZE = 192
        const val XP_ORB_SIZE = 36
        const val INNER_CORE_COLOR = 0xFFF4FAFF.toInt()
    }

    private val skinBitmaps = EnumMap<ShipSkin, Bitmap>(ShipSkin::class.java)
    private val enemyBitmaps = EnumMap<EnemyType, Bitmap>(EnemyType::class.java)
    private val bossBitmaps = EnumMap<BossArchetype, Bitmap>(BossArchetype::class.java)
    private val xpBitmaps = Array<Bitmap?>(3) { null }

    private var baked = false

    fun ensureBaked() {
        if (baked) return
        baked = true

        val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = INNER_CORE_COLOR
        }
        val path = Path()
        val rect = RectF()
        val canvas = Canvas()

        for (skin in ShipSkin.entries) {
            skinBitmaps[skin] = bakeSkin(skin, canvas, bloomPaint, fillPaint, strokePaint, corePaint, path, rect)
        }
        for (enemy in EnemyType.entries) {
            enemyBitmaps[enemy] = bakeEnemy(enemy, canvas, bloomPaint, fillPaint, strokePaint, corePaint, path, rect)
        }
        for (boss in BossArchetype.entries) {
            bossBitmaps[boss] = bakeBoss(boss, canvas, bloomPaint, fillPaint, strokePaint, corePaint, path)
        }
        val xpColors = intArrayOf(0xFF06B6D4.toInt(), 0xFF10B981.toInt(), 0xFFFACC15.toInt())
        for (tier in 0 until 3) {
            xpBitmaps[tier] = bakeXpOrb(xpColors[tier], canvas, bloomPaint, fillPaint, corePaint)
        }
    }

    fun getSkinBitmap(skin: ShipSkin): Bitmap {
        ensureBaked()
        return skinBitmaps[skin] ?: skinBitmaps.values.first()
    }

    fun getEnemyBitmap(type: EnemyType): Bitmap {
        ensureBaked()
        return enemyBitmaps[type] ?: enemyBitmaps.values.first()
    }

    fun getBossBitmap(archetype: BossArchetype): Bitmap {
        ensureBaked()
        return bossBitmaps[archetype] ?: bossBitmaps.values.first()
    }

    fun getXpOrbBitmap(tier: Int): Bitmap {
        ensureBaked()
        val idx = tier.coerceIn(0, 2)
        return xpBitmaps[idx] ?: xpBitmaps[0]!!
    }

    fun memoryBudgetBytes(): Long {
        var total = 0L
        for (b in skinBitmaps.values) total += b.allocationByteCount.toLong()
        for (b in enemyBitmaps.values) total += b.allocationByteCount.toLong()
        for (b in bossBitmaps.values) total += b.allocationByteCount.toLong()
        for (b in xpBitmaps) if (b != null) total += b.allocationByteCount.toLong()
        return total
    }

    fun release() {
        for (b in skinBitmaps.values) if (!b.isRecycled) b.recycle()
        for (b in enemyBitmaps.values) if (!b.isRecycled) b.recycle()
        for (b in bossBitmaps.values) if (!b.isRecycled) b.recycle()
        for (i in xpBitmaps.indices) {
            val b = xpBitmaps[i]
            if (b != null && !b.isRecycled) b.recycle()
            xpBitmaps[i] = null
        }
        skinBitmaps.clear()
        enemyBitmaps.clear()
        bossBitmaps.clear()
        baked = false
    }

    private fun bakeSkin(
        skin: ShipSkin,
        canvas: Canvas,
        bloomPaint: Paint,
        fillPaint: Paint,
        strokePaint: Paint,
        corePaint: Paint,
        path: Path,
        rect: RectF
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SKIN_SIZE, SKIN_SIZE, Bitmap.Config.ARGB_8888)
        canvas.setBitmap(bmp)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val cx = SKIN_SIZE * 0.5f
        val cy = SKIN_SIZE * 0.5f
        canvas.save()
        canvas.translate(cx, cy)

        // Rigid hull pointing right (+X)
        path.reset()
        path.moveTo(26f, 0f)
        path.lineTo(-14f, 18f)
        path.lineTo(-8f, 5f)
        path.lineTo(-20f, 0f)
        path.lineTo(-8f, -5f)
        path.lineTo(-14f, -18f)
        path.close()

        // Outer neon bloom (baked once)
        bloomPaint.color = skin.primaryColor
        bloomPaint.maskFilter = BlurMaskFilter(11f, BlurMaskFilter.Blur.OUTER)
        canvas.drawPath(path, bloomPaint)
        bloomPaint.maskFilter = null

        // Main hull fill & crisp rim
        fillPaint.color = 0xFF10192D.toInt()
        canvas.drawPath(path, fillPaint)
        strokePaint.color = skin.primaryColor
        strokePaint.strokeWidth = 2.8f
        canvas.drawPath(path, strokePaint)

        // Skin accent wings
        strokePaint.color = skin.trailColor
        strokePaint.strokeWidth = 2.0f
        when (skin) {
            ShipSkin.CYBER_SAMURAI -> {
                canvas.drawLine(-10f, -20f, 12f, -10f, strokePaint)
                canvas.drawLine(-10f, 20f, 12f, 10f, strokePaint)
            }
            ShipSkin.PLASMA_ANGEL -> {
                rect.set(-24f, -24f, 24f, 24f)
                canvas.drawArc(rect, -135f, 90f, false, strokePaint)
                canvas.drawArc(rect, 45f, 90f, false, strokePaint)
            }
            ShipSkin.GOLDEN_SOVEREIGN, ShipSkin.UNMATCHED_TITAN -> {
                canvas.drawCircle(0f, 0f, 24f, strokePaint)
            }
            else -> Unit
        }

        // Bright off-white inner core (#F4FAFF)
        path.reset()
        path.moveTo(16f, 0f)
        path.lineTo(1f, 6f)
        path.lineTo(-5f, 0f)
        path.lineTo(1f, -6f)
        path.close()
        canvas.drawPath(path, corePaint)

        canvas.restore()
        return bmp
    }

    private fun bakeEnemy(
        type: EnemyType,
        canvas: Canvas,
        bloomPaint: Paint,
        fillPaint: Paint,
        strokePaint: Paint,
        corePaint: Paint,
        path: Path,
        rect: RectF
    ): Bitmap {
        val bmp = Bitmap.createBitmap(ENEMY_SIZE, ENEMY_SIZE, Bitmap.Config.ARGB_8888)
        canvas.setBitmap(bmp)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val cx = ENEMY_SIZE * 0.5f
        val cy = ENEMY_SIZE * 0.5f
        val r = 24f
        canvas.save()
        canvas.translate(cx, cy)

        val sides = when {
            type.era == 1 -> 3
            type.era == 2 -> 4
            type.era == 3 -> 5
            type.era == 4 -> 6
            else -> 8
        }
        buildStarOrPoly(path, sides, r, if (type == EnemyType.VOLATILE_RUNNER || type == EnemyType.OBLIVION_REAVER) r * 0.52f else r)

        bloomPaint.color = type.color
        bloomPaint.maskFilter = BlurMaskFilter(10f, BlurMaskFilter.Blur.OUTER)
        canvas.drawPath(path, bloomPaint)
        bloomPaint.maskFilter = null

        fillPaint.color = 0xFF141B2D.toInt()
        canvas.drawPath(path, fillPaint)
        strokePaint.color = type.color
        strokePaint.strokeWidth = 2.8f
        canvas.drawPath(path, strokePaint)

        if (type == EnemyType.BRUTE || type == EnemyType.ABYSSAL_VANGUARD || type == EnemyType.GRAVITY_ANCHOR) {
            rect.set(-r * 0.6f, -r * 0.6f, r * 0.6f, r * 0.6f)
            canvas.drawOval(rect, strokePaint)
        }

        // Bright off-white inner core
        canvas.drawCircle(0f, 0f, 6.5f, corePaint)

        canvas.restore()
        return bmp
    }

    private fun bakeBoss(
        archetype: BossArchetype,
        canvas: Canvas,
        bloomPaint: Paint,
        fillPaint: Paint,
        strokePaint: Paint,
        corePaint: Paint,
        path: Path
    ): Bitmap {
        val bmp = Bitmap.createBitmap(BOSS_SIZE, BOSS_SIZE, Bitmap.Config.ARGB_8888)
        canvas.setBitmap(bmp)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val cx = BOSS_SIZE * 0.5f
        val cy = BOSS_SIZE * 0.5f
        canvas.save()
        canvas.translate(cx, cy)

        val points = 6 + (archetype.ordinal % 5)
        buildStarOrPoly(path, points * 2, 58f, 38f)

        bloomPaint.color = archetype.color
        bloomPaint.maskFilter = BlurMaskFilter(18f, BlurMaskFilter.Blur.OUTER)
        canvas.drawPath(path, bloomPaint)
        bloomPaint.maskFilter = null

        fillPaint.color = 0xFF12182B.toInt()
        canvas.drawPath(path, fillPaint)
        strokePaint.color = archetype.color
        strokePaint.strokeWidth = 4.0f
        canvas.drawPath(path, strokePaint)

        // Inner armor ring + #F4FAFF core
        canvas.drawCircle(0f, 0f, 24f, strokePaint)
        canvas.drawCircle(0f, 0f, 11f, corePaint)

        canvas.restore()
        return bmp
    }

    private fun bakeXpOrb(
        color: Int,
        canvas: Canvas,
        bloomPaint: Paint,
        fillPaint: Paint,
        corePaint: Paint
    ): Bitmap {
        val bmp = Bitmap.createBitmap(XP_ORB_SIZE, XP_ORB_SIZE, Bitmap.Config.ARGB_8888)
        canvas.setBitmap(bmp)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val c = XP_ORB_SIZE * 0.5f
        bloomPaint.color = color
        bloomPaint.maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.OUTER)
        canvas.drawCircle(c, c, 8f, bloomPaint)
        bloomPaint.maskFilter = null

        fillPaint.color = color
        canvas.drawCircle(c, c, 7f, fillPaint)
        canvas.drawCircle(c, c, 3.2f, corePaint)
        return bmp
    }

    private fun buildStarOrPoly(path: Path, count: Int, outerR: Float, innerR: Float) {
        path.reset()
        for (i in 0 until count) {
            val a = i * (2f * PI.toFloat() / count)
            val rad = if (i % 2 == 0) outerR else innerR
            val px = cos(a) * rad
            val py = sin(a) * rad
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
    }
}
