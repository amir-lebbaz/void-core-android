package com.unexus.voidcore.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 100% Procedural Hexagonal Portrait (PFP) Renderer for all 6 Hero Classes & 15 Giant Bosses.
 * Pre-baked into 128x128 ARGB_8888 Bitmaps inside SpriteCache at startup, plus a lightweight
 * zero-allocation live visor/ring pulse overlay in onDraw().
 */
object PortraitRenderer {

    const val PFP_SIZE = 128

    fun bakeHeroPortrait(hc: HeroClass): Bitmap {
        val bmp = Bitmap.createBitmap(PFP_SIZE, PFP_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path()
        val cx = PFP_SIZE * 0.5f
        val cy = PFP_SIZE * 0.5f
        val r = PFP_SIZE * 0.45f

        drawHexFrame(c, path, fill, stroke, cx, cy, r, 0xFF0A1224.toInt(), hc.accentColor)

        c.save()
        buildHexPath(path, cx, cy, r * 0.90f)
        c.clipPath(path)

        // Shoulders bust
        fill.color = 0xFF16223A.toInt()
        c.drawCircle(cx, cy + 46f, 40f, fill)
        stroke.color = hc.accentColor
        stroke.strokeWidth = 2.4f
        c.drawCircle(cx, cy + 46f, 40f, stroke)

        when (hc) {
            HeroClass.CYBER_VANGUARD -> {
                // Heavy angular cyan-slatted paladin helm + shoulder shield plates
                fill.color = 0xFF0F2942.toInt()
                c.drawRect(cx - 42f, cy + 16f, cx - 22f, cy + 48f, fill)
                c.drawRect(cx + 22f, cy + 16f, cx + 42f, cy + 48f, fill)
                path.reset()
                path.moveTo(cx, cy - 34f); path.lineTo(cx + 26f, cy - 14f)
                path.lineTo(cx + 20f, cy + 20f); path.lineTo(cx, cy + 28f)
                path.lineTo(cx - 20f, cy + 20f); path.lineTo(cx - 26f, cy - 14f); path.close()
                fill.color = 0xFF143554.toInt(); c.drawPath(path, fill)
                stroke.color = 0xFF00E5FF.toInt(); stroke.strokeWidth = 2.6f; c.drawPath(path, stroke)
                // Ice-cyan visor
                fill.color = 0xFF00E5FF.toInt()
                c.drawRect(cx - 17f, cy - 7f, cx + 17f, cy + 1f, fill)
                fill.color = 0xFFF4FAFF.toInt()
                c.drawRect(cx - 12f, cy - 5f, cx + 12f, cy - 1f, fill)
            }
            HeroClass.VOID_ARCANIST -> {
                // Deep violet-indigo mystic cowl + geometric rune halo + prism faceplate
                stroke.color = 0xFFA855F7.toInt(); stroke.strokeWidth = 2.2f
                c.drawCircle(cx, cy - 4f, 34f, stroke)
                path.reset()
                path.moveTo(cx, cy - 38f); path.lineTo(cx + 28f, cy + 14f)
                path.lineTo(cx, cy + 28f); path.lineTo(cx - 28f, cy + 14f); path.close()
                fill.color = 0xFF1E133A.toInt(); c.drawPath(path, fill)
                stroke.color = 0xFFC084FC.toInt(); c.drawPath(path, stroke)
                // Glowing prism faceplate
                path.reset()
                path.moveTo(cx, cy - 14f); path.lineTo(cx + 12f, cy + 2f)
                path.lineTo(cx, cy + 16f); path.lineTo(cx - 12f, cy + 2f); path.close()
                fill.color = 0xFFA855F7.toInt(); c.drawPath(path, fill)
                fill.color = 0xFFF4FAFF.toInt(); c.drawCircle(cx, cy + 1f, 5f, fill)
            }
            HeroClass.PHANTOM_STRIKER -> {
                // Twin crossed energy daggers behind shoulders
                stroke.color = 0xFF00FF9C.toInt(); stroke.strokeWidth = 3.5f
                c.drawLine(cx - 34f, cy - 28f, cx + 28f, cy + 34f, stroke)
                c.drawLine(cx + 34f, cy - 28f, cx - 28f, cy + 34f, stroke)
                // Sleek mint-emerald & silver ninja crest
                path.reset()
                path.moveTo(cx, cy - 30f); path.lineTo(cx + 22f, cy - 6f)
                path.lineTo(cx + 14f, cy + 22f); path.lineTo(cx, cy + 26f)
                path.lineTo(cx - 14f, cy + 22f); path.lineTo(cx - 22f, cy - 6f); path.close()
                fill.color = 0xFF0F2A2A.toInt(); c.drawPath(path, fill)
                stroke.color = 0xFF38BDF8.toInt(); stroke.strokeWidth = 2.4f; c.drawPath(path, stroke)
                stroke.color = 0xFF00FF9C.toInt(); stroke.strokeWidth = 3f
                c.drawLine(cx - 13f, cy - 5f, cx - 3f, cy - 2f, stroke)
                c.drawLine(cx + 13f, cy - 5f, cx + 3f, cy - 2f, stroke)
            }
            HeroClass.MECH_ARTIFICER -> {
                // Mini hovering drone silhouettes
                fill.color = 0xFF10B981.toInt()
                c.drawCircle(cx - 34f, cy - 22f, 7f, fill)
                c.drawCircle(cx + 34f, cy - 22f, 7f, fill)
                // Gold & teal engineer helm with multi-lens optics
                fill.color = 0xFF11292A.toInt()
                c.drawCircle(cx, cy - 2f, 24f, fill)
                stroke.color = 0xFF10B981.toInt(); stroke.strokeWidth = 2.6f
                c.drawCircle(cx, cy - 2f, 24f, stroke)
                fill.color = 0xFFFACC15.toInt()
                c.drawCircle(cx - 9f, cy - 4f, 6f, fill)
                c.drawCircle(cx + 9f, cy - 4f, 5f, fill)
                fill.color = 0xFFF4FAFF.toInt()
                c.drawCircle(cx - 9f, cy - 4f, 2.5f, fill)
                c.drawCircle(cx + 9f, cy - 4f, 2f, fill)
            }
            HeroClass.CHRONO_WEAVER -> {
                // Segmented golden clockwork halo ring
                stroke.color = 0xFFFACC15.toInt(); stroke.strokeWidth = 2.4f
                for (k in 0 until 8) {
                    val a = k * (PI.toFloat() / 4f)
                    c.drawLine(cx + cos(a) * 30f, cy - 2f + sin(a) * 30f, cx + cos(a) * 37f, cy - 2f + sin(a) * 37f, stroke)
                }
                fill.color = 0xFF171E3E.toInt()
                c.drawCircle(cx, cy - 2f, 23f, fill)
                stroke.color = 0xFF818CF8.toInt(); c.drawCircle(cx, cy - 2f, 23f, stroke)
                // Chronomancer hourglass visor
                fill.color = 0xFF00E5FF.toInt()
                c.drawRect(cx - 14f, cy - 7f, cx + 14f, cy + 2f, fill)
                fill.color = 0xFFF4FAFF.toInt()
                c.drawCircle(cx, cy - 2f, 4f, fill)
            }
            HeroClass.CRIMSON_REAPER -> {
                // Deep violet/magenta (#C832FF) cyber-wraith helm + curved horns + scythe edge (NO red!)
                stroke.color = 0xFFC832FF.toInt(); stroke.strokeWidth = 3.2f
                c.drawArc(RectF(cx - 38f, cy - 42f, cx + 38f, cy + 34f), 195f, 150f, false, stroke)
                path.reset()
                path.moveTo(cx, cy - 32f); path.lineTo(cx + 24f, cy - 4f)
                path.lineTo(cx + 12f, cy + 26f); path.lineTo(cx - 12f, cy + 26f)
                path.lineTo(cx - 24f, cy - 4f); path.close()
                fill.color = 0xFF230E36.toInt(); c.drawPath(path, fill)
                stroke.color = 0xFFC832FF.toInt(); stroke.strokeWidth = 2.4f; c.drawPath(path, stroke)
                fill.color = 0xFFF4FAFF.toInt()
                c.drawCircle(cx - 8f, cy - 2f, 3.5f, fill)
                c.drawCircle(cx + 8f, cy - 2f, 3.5f, fill)
            }
        }
        c.restore()
        return bmp
    }

    fun bakeBossPortrait(arch: BossArchetype): Bitmap {
        val bmp = Bitmap.createBitmap(PFP_SIZE, PFP_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path()
        val cx = PFP_SIZE * 0.5f
        val cy = PFP_SIZE * 0.5f
        val r = PFP_SIZE * 0.45f
        val threatRed = 0xFFFF2A4B.toInt()
        val threatOrange = 0xFFFF7A00.toInt()

        drawHexFrame(c, path, fill, stroke, cx, cy, r, 0xFF140910.toInt(), threatRed)

        c.save()
        buildHexPath(path, cx, cy, r * 0.90f)
        c.clipPath(path)

        // Obsidian armor bust
        fill.color = 0xFF1F1420.toInt()
        c.drawCircle(cx, cy + 48f, 40f, fill)

        when (arch) {
            BossArchetype.JUGGERNAUT -> {
                // Horned bull-mech helm + furnace vents
                stroke.color = threatOrange; stroke.strokeWidth = 4.5f
                c.drawLine(cx - 20f, cy - 12f, cx - 38f, cy - 34f, stroke)
                c.drawLine(cx + 20f, cy - 12f, cx + 38f, cy - 34f, stroke)
                fill.color = 0xFF28191E.toInt(); c.drawRect(cx - 24f, cy - 20f, cx + 24f, cy + 24f, fill)
                stroke.color = threatRed; stroke.strokeWidth = 2.5f; c.drawRect(cx - 24f, cy - 20f, cx + 24f, cy + 24f, stroke)
                fill.color = threatRed; c.drawRect(cx - 15f, cy - 6f, cx + 15f, cy + 2f, fill)
            }
            BossArchetype.VOID_WEAVER -> {
                // 8-eyed cyber-arachnid head + steel mandibles
                fill.color = 0xFF1E1328.toInt(); c.drawCircle(cx, cy - 2f, 24f, fill)
                stroke.color = threatRed; stroke.strokeWidth = 2.4f; c.drawCircle(cx, cy - 2f, 24f, stroke)
                fill.color = threatRed
                for (row in 0..1) {
                    for (col in -2..1) {
                        c.drawCircle(cx + col * 8f + 4f, cy - 10f + row * 9f, 2.8f, fill)
                    }
                }
                stroke.color = 0xFF94A3B8.toInt(); stroke.strokeWidth = 3.2f
                c.drawLine(cx - 14f, cy + 16f, cx - 6f, cy + 30f, stroke)
                c.drawLine(cx + 14f, cy + 16f, cx + 6f, cy + 30f, stroke)
            }
            BossArchetype.OVERLORD -> {
                // Dreadnought warlord crown + narrow red visor
                path.reset()
                path.moveTo(cx - 28f, cy + 18f); path.lineTo(cx - 32f, cy - 26f)
                path.lineTo(cx - 14f, cy - 14f); path.lineTo(cx, cy - 36f)
                path.lineTo(cx + 14f, cy - 14f); path.lineTo(cx + 32f, cy - 26f)
                path.lineTo(cx + 28f, cy + 18f); path.close()
                fill.color = 0xFF23111B.toInt(); c.drawPath(path, fill)
                stroke.color = threatOrange; stroke.strokeWidth = 2.4f; c.drawPath(path, stroke)
                fill.color = threatRed; c.drawRect(cx - 18f, cy - 4f, cx + 18f, cy + 2f, fill)
            }
            BossArchetype.PHANTOM -> {
                // Fractured floating faceplate shards + glitching red eyes
                fill.color = 0xFF1E1A2B.toInt()
                c.drawRect(cx - 24f, cy - 24f, cx - 4f, cy + 16f, fill)
                c.drawRect(cx + 4f, cy - 18f, cx + 24f, cy + 22f, fill)
                fill.color = threatRed
                c.drawCircle(cx - 12f, cy - 4f, 4f, fill)
                c.drawCircle(cx + 12f, cy + 2f, 4f, fill)
            }
            BossArchetype.SOLAR_TITAN -> {
                // Sun-ray crown fins + blazing orange focal core
                stroke.color = threatOrange; stroke.strokeWidth = 3f
                for (k in 0 until 8) {
                    val a = k * (PI.toFloat() / 4f)
                    c.drawLine(cx + cos(a) * 20f, cy - 2f + sin(a) * 20f, cx + cos(a) * 38f, cy - 2f + sin(a) * 38f, stroke)
                }
                fill.color = 0xFF281610.toInt(); c.drawCircle(cx, cy - 2f, 20f, fill)
                fill.color = threatOrange; c.drawCircle(cx, cy - 2f, 10f, fill)
                fill.color = 0xFFF4FAFF.toInt(); c.drawCircle(cx, cy - 2f, 4.5f, fill)
            }
            BossArchetype.CRYO_LEVIATHAN -> {
                // Horned armored cyber-wyrm head + glowing crimson maw
                path.reset()
                path.moveTo(cx, cy - 34f); path.lineTo(cx + 28f, cy); path.lineTo(cx + 16f, cy + 26f)
                path.lineTo(cx - 16f, cy + 26f); path.lineTo(cx - 28f, cy); path.close()
                fill.color = 0xFF162033.toInt(); c.drawPath(path, fill)
                stroke.color = 0xFF38BDF8.toInt(); stroke.strokeWidth = 2.4f; c.drawPath(path, stroke)
                fill.color = threatRed; c.drawRect(cx - 12f, cy + 6f, cx + 12f, cy + 15f, fill)
                c.drawCircle(cx - 10f, cy - 8f, 3.5f, fill); c.drawCircle(cx + 10f, cy - 8f, 3.5f, fill)
            }
            BossArchetype.GRAVITY_SINGULARITY -> {
                // Pitch-black event horizon + warped orange accretion ring
                stroke.color = threatOrange; stroke.strokeWidth = 4f
                c.drawOval(RectF(cx - 38f, cy - 14f, cx + 38f, cy + 14f), stroke)
                fill.color = Color.BLACK; c.drawCircle(cx, cy, 18f, fill)
                stroke.color = threatRed; stroke.strokeWidth = 2.4f; c.drawCircle(cx, cy, 19f, stroke)
            }
            BossArchetype.NECRO_SOVEREIGN -> {
                // Spiked iron crown + horned cyber-skull with blazing eye flames
                fill.color = 0xFF221622.toInt(); c.drawCircle(cx, cy - 4f, 22f, fill)
                stroke.color = threatRed; stroke.strokeWidth = 2.2f; c.drawCircle(cx, cy - 4f, 22f, stroke)
                fill.color = threatOrange
                c.drawCircle(cx - 8f, cy - 4f, 4.5f, fill); c.drawCircle(cx + 8f, cy - 4f, 4.5f, fill)
                fill.color = 0xFF94A3B8.toInt(); c.drawRect(cx - 10f, cy + 14f, cx + 10f, cy + 24f, fill)
            }
            BossArchetype.STORM_VALKYRIE -> {
                // Winged spearhead helm + jagged orange storm arcs
                stroke.color = threatOrange; stroke.strokeWidth = 3f
                c.drawLine(cx - 18f, cy - 8f, cx - 40f, cy - 28f, stroke)
                c.drawLine(cx + 18f, cy - 8f, cx + 40f, cy - 28f, stroke)
                path.reset()
                path.moveTo(cx, cy - 34f); path.lineTo(cx + 18f, cy + 12f); path.lineTo(cx, cy + 26f); path.lineTo(cx - 18f, cy + 12f); path.close()
                fill.color = 0xFF20182B.toInt(); c.drawPath(path, fill)
                stroke.color = threatRed; stroke.strokeWidth = 2.2f; c.drawPath(path, stroke)
                fill.color = threatRed; c.drawRect(cx - 10f, cy - 4f, cx + 10f, cy + 2f, fill)
            }
            BossArchetype.MAGMA_COLOSSUS -> {
                // Cracked volcanic basalt golem head + molten vents
                fill.color = 0xFF261714.toInt(); c.drawCircle(cx, cy, 26f, fill)
                stroke.color = threatOrange; stroke.strokeWidth = 3f
                c.drawLine(cx - 18f, cy - 16f, cx - 4f, cy + 4f, stroke)
                c.drawLine(cx + 18f, cy - 12f, cx + 4f, cy + 10f, stroke)
                fill.color = threatRed; c.drawCircle(cx - 9f, cy - 4f, 4f, fill); c.drawCircle(cx + 9f, cy - 4f, 4f, fill)
            }
            BossArchetype.CHRONO_WARDEN -> {
                // Toothed bronze-steel gear halo + clock-hand optic blades
                stroke.color = threatOrange; stroke.strokeWidth = 3.2f
                c.drawCircle(cx, cy, 32f, stroke)
                fill.color = 0xFF1E1A26.toInt(); c.drawCircle(cx, cy, 20f, fill)
                stroke.color = threatRed; stroke.strokeWidth = 2.6f
                c.drawLine(cx, cy, cx + 14f, cy - 14f, stroke)
                c.drawLine(cx, cy, cx - 12f, cy + 8f, stroke)
            }
            BossArchetype.PLAGUE_HYDRA -> {
                // Three lunging serpentine cyber-dragon heads
                fill.color = 0xFF1A241E.toInt()
                c.drawCircle(cx - 22f, cy + 4f, 12f, fill)
                c.drawCircle(cx + 22f, cy + 4f, 12f, fill)
                c.drawCircle(cx, cy - 12f, 16f, fill)
                fill.color = threatRed
                c.drawCircle(cx - 22f, cy + 2f, 3f, fill)
                c.drawCircle(cx + 22f, cy + 2f, 3f, fill)
                c.drawCircle(cx, cy - 14f, 4f, fill)
            }
            BossArchetype.IRON_BEHEMOTH -> {
                // Riveted bunker helm + twin shoulder mortar cannons
                fill.color = 0xFF334155.toInt()
                c.drawRect(cx - 42f, cy + 4f, cx - 26f, cy + 26f, fill)
                c.drawRect(cx + 26f, cy + 4f, cx + 42f, cy + 26f, fill)
                fill.color = 0xFF1E293B.toInt(); c.drawRect(cx - 24f, cy - 22f, cx + 24f, cy + 22f, fill)
                stroke.color = threatOrange; stroke.strokeWidth = 2.5f; c.drawRect(cx - 24f, cy - 22f, cx + 24f, cy + 22f, stroke)
                fill.color = threatRed; c.drawRect(cx - 16f, cy - 6f, cx + 16f, cy, fill)
            }
            BossArchetype.ASTRAL_SERAPH -> {
                // Six-winged geometric war-angel mask + sacred ring halo
                stroke.color = threatOrange; stroke.strokeWidth = 2.4f
                c.drawCircle(cx, cy - 18f, 22f, stroke)
                for (w in -1..1) {
                    c.drawLine(cx - 14f, cy + w * 10f, cx - 38f, cy + w * 14f - 10f, stroke)
                    c.drawLine(cx + 14f, cy + w * 10f, cx + 38f, cy + w * 14f - 10f, stroke)
                }
                fill.color = 0xFF231426.toInt()
                path.reset(); path.moveTo(cx, cy - 24f); path.lineTo(cx + 16f, cy + 16f); path.lineTo(cx - 16f, cy + 16f); path.close()
                c.drawPath(path, fill)
                fill.color = threatRed; c.drawCircle(cx, cy, 5f, fill)
            }
            BossArchetype.ABYSSAL_GOD -> {
                // Towering monolith crown + giant slit-pupil crimson eye + 3 spiked rings
                stroke.color = threatRed; stroke.strokeWidth = 2.2f
                c.drawCircle(cx, cy, 36f, stroke)
                c.drawCircle(cx, cy, 28f, stroke)
                fill.color = 0xFF140814.toInt(); c.drawCircle(cx, cy, 22f, fill)
                fill.color = threatRed; c.drawCircle(cx, cy, 12f, fill)
                fill.color = Color.BLACK; c.drawRect(cx - 2.5f, cy - 10f, cx + 2.5f, cy + 10f, fill)
                fill.color = 0xFFF4FAFF.toInt(); c.drawCircle(cx, cy, 2f, fill)
            }
        }
        c.restore()
        return bmp
    }

    private fun buildHexPath(path: Path, cx: Float, cy: Float, r: Float) {
        path.reset()
        for (i in 0 until 6) {
            val a = (PI.toFloat() / 3f) * i - PI.toFloat() / 2f
            val x = cx + cos(a) * r
            val y = cy + sin(a) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    private fun drawHexFrame(c: Canvas, path: Path, fill: Paint, stroke: Paint, cx: Float, cy: Float, r: Float, bgCol: Int, borderCol: Int) {
        buildHexPath(path, cx, cy, r)
        fill.color = bgCol
        c.drawPath(path, fill)
        stroke.color = borderCol
        stroke.strokeWidth = 4f
        c.drawPath(path, stroke)
    }

    /**
     * Lightweight zero-GC live visor/ring pulse drawn over a pre-baked PFP in onDraw().
     */
    fun drawLivePortraitOverlay(
        canvas: Canvas,
        strokePaint: Paint,
        cx: Float,
        cy: Float,
        radius: Float,
        accentColor: Int,
        timeSec: Float
    ) {
        val alpha = (110 + (sin(timeSec * 5f) * 0.5f + 0.5f) * 115f).toInt()
        strokePaint.color = Color.argb(alpha, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        strokePaint.strokeWidth = 2.4f
        canvas.drawCircle(cx, cy, radius * 1.04f, strokePaint)
    }
}
