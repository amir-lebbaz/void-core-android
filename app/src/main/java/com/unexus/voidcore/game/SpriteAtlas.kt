package com.unexus.voidcore.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pre-bakes high-resolution supersampled sci-fi multi-part sprites, additive bloom maps,
 * and nebula textures once at startup. Zero per-frame Bitmap or Shader allocations.
 */
class SpriteAtlas {

    val vanguardWings: Bitmap
    val phantomWings: Bitmap
    val valkyrieWings: Bitmap
    val titanWings: Bitmap
    val novaWings: Bitmap

    val vanguardChassis: Bitmap
    val phantomChassis: Bitmap
    val valkyrieChassis: Bitmap
    val titanChassis: Bitmap
    val novaChassis: Bitmap

    val dualTurretPod: Bitmap
    val thrusterPlume: Bitmap

    val swarmerCarapace: Bitmap
    val dasherHull: Bitmap
    val tankHull: Bitmap
    val sniperTurret: Bitmap
    val shieldbearerBody: Bitmap
    val bomberCore: Bitmap
    val bossOuterRing: Bitmap
    val bossInnerCore: Bitmap
    val treasureDroneSprite: Bitmap
    val plasmaBarrelSprite: Bitmap
    val bossChestSprite: Bitmap
    val nebulaCloud: Bitmap

    private val additiveGlowCache = HashMap<Int, Bitmap>(16)

    init {
        vanguardWings = bakeHeroWings(HeroClass.VANGUARD)
        phantomWings = bakeHeroWings(HeroClass.PHANTOM)
        valkyrieWings = bakeHeroWings(HeroClass.VALKYRIE)
        titanWings = bakeHeroWings(HeroClass.TITAN)
        novaWings = bakeHeroWings(HeroClass.NOVA)

        vanguardChassis = bakeHeroChassis(HeroClass.VANGUARD)
        phantomChassis = bakeHeroChassis(HeroClass.PHANTOM)
        valkyrieChassis = bakeHeroChassis(HeroClass.VALKYRIE)
        titanChassis = bakeHeroChassis(HeroClass.TITAN)
        novaChassis = bakeHeroChassis(HeroClass.NOVA)

        dualTurretPod = bakeDualTurret()
        thrusterPlume = bakeThrusterPlume()

        swarmerCarapace = bakeSwarmerCarapace()
        dasherHull = bakeDasherHull()
        tankHull = bakeTankHull()
        sniperTurret = bakeSniperTurret()
        shieldbearerBody = bakeShieldbearerBody()
        bomberCore = bakeBomberCore()
        bossOuterRing = bakeBossOuterRing()
        bossInnerCore = bakeBossInnerCore()
        treasureDroneSprite = bakeTreasureDrone()
        plasmaBarrelSprite = bakePlasmaBarrel()
        bossChestSprite = bakeBossChest()
        nebulaCloud = bakeNebulaCloud()
    }

    fun getAdditiveGlow(color: Int): Bitmap {
        val cleanRgb = color and 0x00FFFFFF
        val cached = additiveGlowCache[cleanRgb]
        if (cached != null) return cached

        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val grad = RadialGradient(
            size * 0.5f,
            size * 0.5f,
            size * 0.5f,
            intArrayOf(
                Color.argb(230, r, g, b),
                Color.argb(115, r, g, b),
                Color.argb(28, r, g, b),
                Color.argb(0, r, g, b)
            ),
            floatArrayOf(0f, 0.28f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad }
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.5f, p)
        additiveGlowCache[cleanRgb] = bmp
        return bmp
    }

    private fun bakeHeroWings(cls: HeroClass): Bitmap {
        val s = 256
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path()
        val rect = RectF()

        val metalGrad = LinearGradient(
            cx - 70f, cy - 90f, cx + 60f, cy + 90f,
            intArrayOf(0xFF64748B.toInt(), 0xFF1E293B.toInt(), 0xFF0F172A.toInt(), 0xFF334155.toInt()),
            floatArrayOf(0f, 0.45f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        fill.shader = metalGrad

        when (cls) {
            HeroClass.VANGUARD -> {
                for (dir in -1..1 step 2) {
                    path.reset()
                    path.moveTo(cx + 22f, cy + dir * 24f)
                    path.lineTo(cx - 52f, cy + dir * 96f)
                    path.lineTo(cx - 78f, cy + dir * 72f)
                    path.lineTo(cx - 42f, cy + dir * 20f)
                    path.close()
                    c.drawPath(path, fill)

                    stroke.color = 0xFFCBD5E1.toInt()
                    stroke.strokeWidth = 3.5f
                    c.drawPath(path, stroke)

                    // Wing panel seam & neon tip strip
                    stroke.color = 0xFF090D16.toInt()
                    stroke.strokeWidth = 2.5f
                    c.drawLine(cx - 12f, cy + dir * 32f, cx - 58f, cy + dir * 76f, stroke)

                    stroke.color = cls.accentColor
                    stroke.strokeWidth = 5f
                    c.drawLine(cx - 48f, cy + dir * 90f, cx - 72f, cy + dir * 68f, stroke)
                }
            }
            HeroClass.PHANTOM -> {
                for (dir in -1..1 step 2) {
                    path.reset()
                    path.moveTo(cx + 54f, cy + dir * 16f)
                    path.lineTo(cx - 76f, cy + dir * 112f)
                    path.lineTo(cx - 88f, cy + dir * 82f)
                    path.lineTo(cx - 46f, cy + dir * 22f)
                    path.close()
                    c.drawPath(path, fill)

                    stroke.color = 0xFFE2E8F0.toInt()
                    stroke.strokeWidth = 3f
                    c.drawPath(path, stroke)

                    stroke.color = cls.accentColor
                    stroke.strokeWidth = 4.5f
                    c.drawLine(cx + 24f, cy + dir * 28f, cx - 72f, cy + dir * 102f, stroke)
                }
            }
            HeroClass.TITAN -> {
                for (dir in -1..1 step 2) {
                    val top = if (dir < 0) cy - 106f else cy + 36f
                    val bot = if (dir < 0) cy - 36f else cy + 106f
                    rect.set(cx - 64f, top, cx + 44f, bot)
                    c.drawRoundRect(rect, 18f, 18f, fill)

                    stroke.color = 0xFFCBD5E1.toInt()
                    stroke.strokeWidth = 4f
                    c.drawRoundRect(rect, 18f, 18f, stroke)

                    // Heavy armor bolts & glowing pauldron core
                    fill.shader = null
                    fill.color = cls.accentColor
                    rect.inset(18f, 18f)
                    c.drawRoundRect(rect, 8f, 8f, fill)
                    fill.shader = metalGrad
                }
            }
            HeroClass.VALKYRIE -> {
                // Seraphim dual-feathered emerald carrier wings
                for (dir in -1..1 step 2) {
                    path.reset()
                    path.moveTo(cx + 34f, cy + dir * 20f)
                    path.lineTo(cx - 28f, cy + dir * 108f)
                    path.lineTo(cx - 56f, cy + dir * 92f)
                    path.lineTo(cx - 26f, cy + dir * 48f)
                    path.lineTo(cx - 76f, cy + dir * 74f)
                    path.lineTo(cx - 86f, cy + dir * 50f)
                    path.lineTo(cx - 42f, cy + dir * 18f)
                    path.close()
                    c.drawPath(path, fill)

                    stroke.color = 0xFFD1FAE5.toInt()
                    stroke.strokeWidth = 3f
                    c.drawPath(path, stroke)

                    stroke.color = cls.accentColor
                    stroke.strokeWidth = 4.5f
                    c.drawLine(cx + 12f, cy + dir * 32f, cx - 42f, cy + dir * 94f, stroke)
                }
            }
            HeroClass.NOVA -> {
                // Aggressive forward-swept solar X-strike wings
                for (dir in -1..1 step 2) {
                    path.reset()
                    path.moveTo(cx + 12f, cy + dir * 22f)
                    path.lineTo(cx + 68f, cy + dir * 98f)
                    path.lineTo(cx + 34f, cy + dir * 106f)
                    path.lineTo(cx - 44f, cy + dir * 56f)
                    path.lineTo(cx - 74f, cy + dir * 72f)
                    path.lineTo(cx - 52f, cy + dir * 20f)
                    path.close()
                    c.drawPath(path, fill)

                    stroke.color = 0xFFFFEDD5.toInt()
                    stroke.strokeWidth = 3.2f
                    c.drawPath(path, stroke)

                    stroke.color = cls.accentColor
                    stroke.strokeWidth = 5f
                    c.drawLine(cx + 58f, cy + dir * 94f, cx - 34f, cy + dir * 52f, stroke)
                }
            }
        }
        return bmp
    }

    private fun bakeHeroChassis(cls: HeroClass): Bitmap {
        val s = 256
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path()

        // Exhaust nozzles at rear
        fill.color = 0xFF0F172A.toInt()
        c.drawRoundRect(RectF(cx - 76f, cy - 34f, cx - 46f, cy - 10f), 6f, 6f, fill)
        c.drawRoundRect(RectF(cx - 76f, cy + 10f, cx - 46f, cy + 34f), 6f, 6f, fill)

        // Main bevelled titanium hull
        fill.shader = LinearGradient(
            cx - 65f, cy - 55f, cx + 85f, cy + 55f,
            intArrayOf(0xFF94A3B8.toInt(), 0xFF334155.toInt(), 0xFF1E293B.toInt(), 0xFF090D16.toInt()),
            floatArrayOf(0f, 0.35f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        path.reset()
        when (cls) {
            HeroClass.PHANTOM -> {
                path.moveTo(cx + 98f, cy)
                path.lineTo(cx + 22f, cy + 38f)
                path.lineTo(cx - 62f, cy + 32f)
                path.lineTo(cx - 72f, cy)
                path.lineTo(cx - 62f, cy - 32f)
                path.lineTo(cx + 22f, cy - 38f)
            }
            HeroClass.TITAN -> {
                path.moveTo(cx + 86f, cy - 18f)
                path.lineTo(cx + 86f, cy + 18f)
                path.lineTo(cx + 34f, cy + 54f)
                path.lineTo(cx - 64f, cy + 48f)
                path.lineTo(cx - 74f, cy)
                path.lineTo(cx - 64f, cy - 48f)
                path.lineTo(cx + 34f, cy - 54f)
            }
            HeroClass.VANGUARD -> {
                path.moveTo(cx + 92f, cy)
                path.lineTo(cx + 28f, cy + 46f)
                path.lineTo(cx - 56f, cy + 40f)
                path.lineTo(cx - 68f, cy)
                path.lineTo(cx - 56f, cy - 40f)
                path.lineTo(cx + 28f, cy - 46f)
            }
            HeroClass.VALKYRIE -> {
                path.moveTo(cx + 96f, cy)
                path.lineTo(cx + 42f, cy + 34f)
                path.lineTo(cx - 52f, cy + 38f)
                path.lineTo(cx - 70f, cy)
                path.lineTo(cx - 52f, cy - 38f)
                path.lineTo(cx + 42f, cy - 34f)
            }
            HeroClass.NOVA -> {
                path.moveTo(cx + 90f, cy - 12f)
                path.lineTo(cx + 102f, cy)
                path.lineTo(cx + 90f, cy + 12f)
                path.lineTo(cx + 24f, cy + 50f)
                path.lineTo(cx - 60f, cy + 42f)
                path.lineTo(cx - 72f, cy)
                path.lineTo(cx - 60f, cy - 42f)
                path.lineTo(cx + 24f, cy - 50f)
            }
        }
        path.close()
        c.drawPath(path, fill)
        fill.shader = null

        // Inner armor plate bevel
        stroke.color = 0xFF090D16.toInt()
        stroke.strokeWidth = 3.5f
        c.drawLine(cx - 42f, cy - 22f, cx + 32f, cy - 22f, stroke)
        c.drawLine(cx - 42f, cy + 22f, cx + 32f, cy + 22f, stroke)
        c.drawLine(cx - 20f, cy - 40f, cx - 34f, cy - 22f, stroke)
        c.drawLine(cx - 20f, cy + 40f, cx - 34f, cy + 22f, stroke)

        // Specular rim light on upper-front edge
        stroke.color = 0xFFE2E8F0.toInt()
        stroke.strokeWidth = 3.2f
        c.drawPath(path, stroke)

        // Dark recessed canopy housing
        fill.color = 0xFF090D16.toInt()
        path.reset()
        path.moveTo(cx + 62f, cy)
        path.lineTo(cx + 14f, cy + 22f)
        path.lineTo(cx - 18f, cy)
        path.lineTo(cx + 14f, cy - 22f)
        path.close()
        c.drawPath(path, fill)

        return bmp
    }

    private fun bakeDualTurret(): Bitmap {
        val s = 128
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f }

        fill.shader = LinearGradient(
            0f, cy - 40f, s.toFloat(), cy + 40f,
            intArrayOf(0xFF94A3B8.toInt(), 0xFF334155.toInt(), 0xFF0F172A.toInt()),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        for (side in -1..1 step 2) {
            val by = cy + side * 34f
            val r = RectF(cx - 6f, by - 9f, cx + 52f, by + 9f)
            c.drawRoundRect(r, 5f, 5f, fill)
            stroke.color = 0xFFE2E8F0.toInt()
            c.drawRoundRect(r, 5f, 5f, stroke)

            // Glowing muzzle rail
            fill.shader = null
            fill.color = Color.WHITE
            c.drawRoundRect(RectF(cx + 16f, by - 3f, cx + 48f, by + 3f), 2f, 2f, fill)
            fill.shader = LinearGradient(
                0f, cy - 40f, s.toFloat(), cy + 40f,
                intArrayOf(0xFF94A3B8.toInt(), 0xFF334155.toInt(), 0xFF0F172A.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        return bmp
    }

    private fun bakeThrusterPlume(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val path = Path()

        p.shader = LinearGradient(
            s * 0.9f, s * 0.5f, s * 0.05f, s * 0.5f,
            intArrayOf(0xFFFFFFFF.toInt(), 0xCC38BDF8.toInt(), 0x440284C7, 0x000284C7),
            floatArrayOf(0f, 0.35f, 0.75f, 1f),
            Shader.TileMode.CLAMP
        )
        path.moveTo(s * 0.92f, s * 0.32f)
        path.lineTo(s * 0.04f, s * 0.5f)
        path.lineTo(s * 0.92f, s * 0.68f)
        path.close()
        c.drawPath(path, p)
        return bmp
    }

    private fun bakeSwarmerCarapace(): Bitmap {
        val s = 192
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        fill.shader = RadialGradient(
            cx + 14f, cy - 14f, 68f,
            intArrayOf(0xFFEF4444.toInt(), 0xFF991B1B.toInt(), 0xFF450A0A.toInt()),
            floatArrayOf(0f, 0.6f, 1f),
            Shader.TileMode.CLAMP
        )
        val body = RectF(cx - 58f, cy - 44f, cx + 56f, cy + 44f)
        c.drawOval(body, fill)
        fill.shader = null

        // Segmented armor plates
        stroke.color = 0xFF280505.toInt()
        stroke.strokeWidth = 4f
        c.drawArc(RectF(cx - 32f, cy - 42f, cx + 10f, cy + 42f), 90f, 180f, false, stroke)
        c.drawArc(RectF(cx - 8f, cy - 42f, cx + 34f, cy + 42f), 90f, 180f, false, stroke)

        // Rim highlight
        stroke.color = 0xFFFCA5A5.toInt()
        stroke.strokeWidth = 3f
        c.drawOval(body, stroke)

        // Glowing crimson compound eyes
        fill.color = 0xFFFEF2F2.toInt()
        c.drawCircle(cx + 34f, cy - 15f, 7.5f, fill)
        c.drawCircle(cx + 34f, cy + 15f, 7.5f, fill)
        fill.color = 0xFFEF4444.toInt()
        c.drawCircle(cx + 36f, cy - 15f, 4f, fill)
        c.drawCircle(cx + 36f, cy + 15f, 4f, fill)
        return bmp
    }

    private fun bakeDasherHull(): Bitmap {
        val s = 192
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
        val path = Path()

        fill.shader = LinearGradient(
            cx - 70f, cy - 40f, cx + 75f, cy + 40f,
            intArrayOf(0xFFFDE68A.toInt(), 0xFFD97706.toInt(), 0xFF78350F.toInt(), 0xFF451A03.toInt()),
            floatArrayOf(0f, 0.4f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        path.moveTo(cx + 78f, cy)
        path.lineTo(cx - 12f, cy + 38f)
        path.lineTo(cx - 72f, cy)
        path.lineTo(cx - 12f, cy - 38f)
        path.close()
        c.drawPath(path, fill)
        fill.shader = null

        stroke.color = 0xFFFEF3C7.toInt()
        stroke.strokeWidth = 3f
        c.drawPath(path, stroke)

        // Glowing plasma core & stinger tip
        fill.color = 0xFFFEF08A.toInt()
        c.drawCircle(cx + 28f, cy, 10f, fill)
        fill.color = Color.WHITE
        c.drawCircle(cx + 30f, cy, 5f, fill)
        return bmp
    }

    private fun bakeTankHull(): Bitmap {
        val s = 256
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        fill.shader = LinearGradient(
            cx - 80f, cy - 80f, cx + 80f, cy + 80f,
            intArrayOf(0xFFC084FC.toInt(), 0xFF6B21A8.toInt(), 0xFF3B0764.toInt(), 0xFF1E1B4B.toInt()),
            floatArrayOf(0f, 0.38f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        val hull = RectF(cx - 74f, cy - 70f, cx + 74f, cy + 70f)
        c.drawRoundRect(hull, 24f, 24f, fill)
        fill.shader = null

        // Bevelled inner heavy armor frame
        stroke.color = 0xFFE9D5FF.toInt()
        stroke.strokeWidth = 4f
        c.drawRoundRect(hull, 24f, 24f, stroke)

        val inner = RectF(cx - 52f, cy - 48f, cx + 52f, cy + 48f)
        fill.color = 0xFF1E1B4B.toInt()
        c.drawRoundRect(inner, 14f, 14f, fill)
        stroke.color = 0xFFA855F7.toInt()
        stroke.strokeWidth = 3f
        c.drawRoundRect(inner, 14f, 14f, stroke)

        // Corner rivets
        fill.color = 0xFFCBD5E1.toInt()
        for (dx in -1..1 step 2) {
            for (dy in -1..1 step 2) {
                c.drawCircle(cx + dx * 60f, cy + dy * 56f, 4.5f, fill)
            }
        }
        return bmp
    }

    private fun bakeSniperTurret(): Bitmap {
        val s = 192
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        // Extended twin railgun barrel
        fill.color = 0xFF1E293B.toInt()
        val barrel = RectF(cx, cy - 12f, cx + 88f, cy + 12f)
        c.drawRoundRect(barrel, 5f, 5f, fill)
        stroke.color = 0xFFFB923C.toInt()
        stroke.strokeWidth = 3f
        c.drawRoundRect(barrel, 5f, 5f, stroke)
        fill.color = 0xFFFED7AA.toInt()
        c.drawRect(cx + 18f, cy - 3f, cx + 84f, cy + 3f, fill)

        // Turret head
        fill.shader = RadialGradient(
            cx - 8f, cy - 8f, 42f,
            intArrayOf(0xFFFB923C.toInt(), 0xFF9A3412.toInt(), 0xFF431407.toInt()),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, 38f, fill)
        fill.shader = null
        stroke.color = 0xFFFFEDD5.toInt()
        c.drawCircle(cx, cy, 38f, stroke)

        fill.color = 0xFFEF4444.toInt()
        c.drawCircle(cx + 12f, cy, 9f, fill)
        fill.color = Color.WHITE
        c.drawCircle(cx + 14f, cy - 2f, 3.5f, fill)
        return bmp
    }

    private fun bakeShieldbearerBody(): Bitmap {
        val s = 192
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        fill.shader = RadialGradient(
            cx - 10f, cy - 10f, 56f,
            intArrayOf(0xFF475569.toInt(), 0xFF1E293B.toInt(), 0xFF090D16.toInt()),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, 52f, fill)
        fill.shader = null

        stroke.color = 0xFF38BDF8.toInt()
        stroke.strokeWidth = 4f
        c.drawCircle(cx, cy, 52f, stroke)

        // Glowing knight visor
        fill.color = 0xFF38BDF8.toInt()
        c.drawRoundRect(RectF(cx + 10f, cy - 18f, cx + 34f, cy + 18f), 8f, 8f, fill)
        fill.color = 0xFFE0F2FE.toInt()
        c.drawRoundRect(RectF(cx + 16f, cy - 12f, cx + 30f, cy + 12f), 5f, 5f, fill)
        return bmp
    }

    private fun bakeBomberCore(): Bitmap {
        val s = 192
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f }
        val path = Path()

        // 8 metallic hazard spikes
        fill.color = 0xFF881337.toInt()
        stroke.color = 0xFFFDA4AF.toInt()
        for (i in 0 until 8) {
            val a = (2.0 * PI / 8.0) * i
            val a1 = a - 0.16
            val a2 = a + 0.16
            path.reset()
            path.moveTo(cx + cos(a1).toFloat() * 44f, cy + sin(a1).toFloat() * 44f)
            path.lineTo(cx + cos(a).toFloat() * 72f, cy + sin(a).toFloat() * 72f)
            path.lineTo(cx + cos(a2).toFloat() * 44f, cy + sin(a2).toFloat() * 44f)
            path.close()
            c.drawPath(path, fill)
            c.drawPath(path, stroke)
        }

        fill.shader = RadialGradient(
            cx, cy, 50f,
            intArrayOf(0xFFFFE4E6.toInt(), 0xFFF43F5E.toInt(), 0xFF881337.toInt(), 0xFF1F050B.toInt()),
            floatArrayOf(0f, 0.38f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, 48f, fill)
        fill.shader = null
        stroke.color = 0xFFFECDD3.toInt()
        c.drawCircle(cx, cy, 48f, stroke)
        return bmp
    }

    private fun bakeBossOuterRing(): Bitmap {
        val s = 320
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.BUTT }
        val path = Path()

        // Octagonal armored dreadnought hull plates
        fill.shader = RadialGradient(
            cx, cy, 145f,
            intArrayOf(0xFF090D16.toInt(), 0xFF334155.toInt(), 0xFF64748B.toInt(), 0xFF0F172A.toInt()),
            floatArrayOf(0.45f, 0.65f, 0.85f, 1f),
            Shader.TileMode.CLAMP
        )
        for (i in 0 until 8) {
            val a = (2.0 * PI / 8.0) * i
            val px = cx + cos(a).toFloat() * 142f
            val py = cy + sin(a).toFloat() * 142f
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        c.drawPath(path, fill)
        fill.shader = null

        // Cut out hollow center so inner core rotates independently
        val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        }
        c.drawCircle(cx, cy, 92f, clearPaint)

        stroke.color = 0xFFE2E8F0.toInt()
        stroke.strokeWidth = 4f
        c.drawPath(path, stroke)
        c.drawCircle(cx, cy, 92f, stroke)

        // 8 glowing reactor vents around armor ring
        fill.color = 0xFFF59E0B.toInt()
        for (i in 0 until 8) {
            val a = (2.0 * PI / 8.0) * i + PI / 8.0
            val vx = cx + cos(a).toFloat() * 116f
            val vy = cy + sin(a).toFloat() * 116f
            c.drawCircle(vx, vy, 8f, fill)
        }
        return bmp
    }

    private fun bakeBossInnerCore(): Bitmap {
        val s = 256
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 6f }

        val r = RectF(cx - 88f, cy - 88f, cx + 88f, cy + 88f)
        stroke.color = 0xFFA855F7.toInt()
        for (k in 0 until 4) {
            c.drawArc(r, k * 90f + 12f, 66f, false, stroke)
        }

        fill.shader = RadialGradient(
            cx, cy, 56f,
            intArrayOf(Color.WHITE, 0xFFFEF08A.toInt(), 0xFFF59E0B.toInt(), 0x00F59E0B),
            floatArrayOf(0f, 0.35f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, 56f, fill)
        return bmp
    }

    private fun bakeTreasureDrone(): Bitmap {
        val s = 192
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f }
        val path = Path()

        fill.shader = LinearGradient(
            cx - 64f, cy - 64f, cx + 64f, cy + 64f,
            intArrayOf(0xFFFEF9C3.toInt(), 0xFFFACC15.toInt(), 0xFFB45309.toInt()),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        for (i in 0 until 8) {
            val a = (2.0 * PI / 8.0) * i
            val px = cx + cos(a).toFloat() * 64f
            val py = cy + sin(a).toFloat() * 64f
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        c.drawPath(path, fill)
        fill.shader = null

        stroke.color = Color.WHITE
        c.drawPath(path, stroke)

        fill.color = 0xFF06B6D4.toInt()
        c.drawCircle(cx, cy, 20f, fill)
        fill.color = Color.WHITE
        c.drawCircle(cx - 5f, cy - 5f, 7f, fill)
        return bmp
    }

    private fun bakePlasmaBarrel(): Bitmap {
        val s = 160
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3.5f }

        fill.shader = LinearGradient(
            cx - 42f, cy, cx + 42f, cy,
            intArrayOf(0xFF475569.toInt(), 0xFF9A3412.toInt(), 0xFF431407.toInt()),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        val body = RectF(cx - 40f, cy - 50f, cx + 40f, cy + 50f)
        c.drawRoundRect(body, 14f, 14f, fill)
        fill.shader = null

        stroke.color = 0xFFFB923C.toInt()
        c.drawRoundRect(body, 14f, 14f, stroke)
        c.drawLine(cx - 40f, cy - 22f, cx + 40f, cy - 22f, stroke)
        c.drawLine(cx - 40f, cy + 22f, cx + 40f, cy + 22f, stroke)

        fill.color = 0xFFFEF08A.toInt()
        c.drawCircle(cx, cy, 16f, fill)
        fill.color = 0xFFEF4444.toInt()
        c.drawCircle(cx, cy, 10f, fill)
        return bmp
    }

    private fun bakeBossChest(): Bitmap {
        val s = 192
        val cx = s * 0.5f
        val cy = s * 0.5f
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f }

        fill.shader = LinearGradient(
            cx - 60f, cy - 46f, cx + 60f, cy + 46f,
            intArrayOf(0xFFFEF08A.toInt(), 0xFFF59E0B.toInt(), 0xFF92400E.toInt()),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        val box = RectF(cx - 58f, cy - 42f, cx + 58f, cy + 42f)
        c.drawRoundRect(box, 14f, 14f, fill)
        fill.shader = null

        stroke.color = 0xFFFEF9C3.toInt()
        c.drawRoundRect(box, 14f, 14f, stroke)
        c.drawLine(cx - 58f, cy - 4f, cx + 58f, cy - 4f, stroke)

        fill.color = 0xFF0F172A.toInt()
        c.drawRoundRect(RectF(cx - 16f, cy - 16f, cx + 16f, cy + 16f), 6f, 6f, fill)
        fill.color = 0xFF06B6D4.toInt()
        c.drawCircle(cx, cy, 9f, fill)
        fill.color = Color.WHITE
        c.drawCircle(cx - 2f, cy - 2f, 3.5f, fill)
        return bmp
    }

    private fun bakeNebulaCloud(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        p.shader = RadialGradient(
            s * 0.5f, s * 0.5f, s * 0.5f,
            intArrayOf(0x38FFFFFF, 0x16FFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(s * 0.5f, s * 0.5f, s * 0.5f, p)
        return bmp
    }
}
