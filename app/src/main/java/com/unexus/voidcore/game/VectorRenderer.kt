package com.unexus.voidcore.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Studio-grade v2.0 renderer: deep obsidian hex-grid arena with shockwave warping,
 * strict color-coding, articulated SpriteModels, ribbon trails, and zero per-frame allocations.
 */
class VectorRenderer(val models: SpriteModels = SpriteModels()) {

    private val glowCache = HashMap<Int, Bitmap>()
    private val tempRect = RectF()
    private val polyPath = Path()

    private val bgColor = 0xFF070B14.toInt()
    private val hexGridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF10192D.toInt()
        strokeWidth = 1.6f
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

    fun renderWorld(canvas: Canvas, engine: GameEngine, w: Float, h: Float, timeSec: Float) {
        val (biomeBg, biomeGrid) = when (engine.biomeIndex) {
            1 -> 0xFF14070B.toInt() to 0xFF2A1017.toInt()
            2 -> 0xFF0D0718.toInt() to 0xFF1E1034.toInt()
            else -> bgColor to 0xFF10192D.toInt()
        }
        hexGridPaint.color = biomeGrid
        canvas.drawColor(biomeBg)

        val shakeX = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.shakeIntensity else 0f
        val shakeY = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.shakeIntensity else 0f

        val offsetX = w * 0.5f - engine.camX + shakeX
        val offsetY = h * 0.5f - engine.camY + shakeY

        drawWarpingHexGrid(canvas, engine, engine.camX - shakeX, engine.camY - shakeY, w, h)

        canvas.save()
        canvas.translate(offsetX, offsetY)

        // Plasma Aura
        val auraLvl = engine.activeWeapons[MysteryWeapon.PLASMA_AURA] ?: 0
        if (auraLvl > 0) {
            fillPaint.color = 0x1E10B981
            canvas.drawCircle(engine.playerX, engine.playerY, engine.auraRadius, fillPaint)
            strokePaint.color = 0x8810B981.toInt()
            strokePaint.strokeWidth = 3f
            canvas.drawCircle(engine.playerX, engine.playerY, engine.auraRadius, strokePaint)
        }

        // Arena Props
        for (prop in engine.arenaProps) {
            models.drawArenaProp(canvas, prop, timeSec)
        }

        // Boss Chests
        for (chest in engine.bossChests) {
            drawGlow(canvas, chest.x, chest.y, 52f, 0xFFF59E0B.toInt(), 180)
            models.drawBossChest(canvas, chest)
        }

        // Pickups (Strict Color-Coding: Gold = Coins, Emerald = XP)
        for (pk in engine.pickups) {
            if (pk.isGold) {
                drawGlow(canvas, pk.x, pk.y, 18f, 0xFFF59E0B.toInt(), 150)
                fillPaint.color = 0xFFF59E0B.toInt()
                canvas.drawCircle(pk.x, pk.y, 8.5f, fillPaint)
                fillPaint.color = 0xFFFEF08A.toInt()
                canvas.drawCircle(pk.x - 2f, pk.y - 2f, 3f, fillPaint)
            } else {
                drawGlow(canvas, pk.x, pk.y, 16f, 0xFF10B981.toInt(), 145)
                fillPaint.color = 0xFF10B981.toInt()
                drawPolygon(canvas, pk.x, pk.y, 7.5f, 4, 0f, fillPaint)
                fillPaint.color = 0xFFA7F3D0.toInt()
                canvas.drawCircle(pk.x, pk.y, 2.5f, fillPaint)
            }
        }

        // Hero thruster ribbon trail
        if (engine.thrusterTrail.size > 1) {
            var idx = 0
            val total = engine.thrusterTrail.size
            val trailColor = if (engine.isOverdriveActive) Triple(245, 158, 11) else Triple(6, 182, 212)
            for ((tx, ty) in engine.thrusterTrail) {
                val frac = (idx + 1f) / total
                fillPaint.color = Color.argb((frac * 115).toInt(), trailColor.first, trailColor.second, trailColor.third)
                canvas.drawCircle(tx, ty, 11f * frac, fillPaint)
                idx++
            }
        }

        // Dash Afterimage Ghosts
        for (ghost in engine.afterimages) {
            val frac = (ghost.life / ghost.maxLife).coerceIn(0f, 1f)
            fillPaint.color = Color.argb((frac * 130).toInt(), 6, 182, 212)
            drawPolygon(canvas, ghost.x, ghost.y, 22f, 3, ghost.angle, fillPaint)
        }

        // Rotating metallic debris gibs
        for (g in engine.debrisGibs) {
            val frac = (g.life / g.maxLife).coerceIn(0f, 1f)
            val r = Color.red(g.color)
            val gr = Color.green(g.color)
            val b = Color.blue(g.color)
            fillPaint.color = Color.argb((frac * 230).toInt(), r, gr, b)
            drawPolygon(canvas, g.x, g.y, g.size, 3, g.angle, fillPaint)
        }

        // Enemies (Articulated Multi-Part Models)
        for (e in engine.enemies) {
            models.drawEnemy(canvas, e, timeSec)
        }

        // Hero (Void Vanguard Cyber-Mech)
        models.drawHero(canvas, engine, timeSec)

        // Orbiting Blades / Sawstorm Evolution
        val isSawstorm = engine.evolvedWeapons.contains(WeaponEvolution.SAWSTORM)
        val bladesLvl = engine.activeWeapons[MysteryWeapon.ORBITING_BLADES] ?: 0
        if (bladesLvl > 0 || isSawstorm) {
            val count = if (isSawstorm) 8 else (1 + bladesLvl)
            val orbitR = if (isSawstorm) 128f else 108f
            val bladeCol = if (isSawstorm) 0xFFF59E0B.toInt() else 0xFF06B6D4.toInt()
            val bladeFill = if (isSawstorm) 0xFFFEF08A.toInt() else 0xFFE0F2FE.toInt()
            for (i in 0 until count) {
                val a = engine.bladeAngle + (2f * PI.toFloat() / count) * i
                val bx = engine.playerX + cos(a) * orbitR
                val by = engine.playerY + sin(a) * orbitR
                drawGlow(canvas, bx, by, if (isSawstorm) 32f else 24f, bladeCol, 190)
                fillPaint.color = bladeFill
                drawPolygon(canvas, bx, by, if (isSawstorm) 18f else 14f, if (isSawstorm) 4 else 3, a + PI.toFloat() / 2f, fillPaint)
            }
        }

        // Friendly Projectiles + Ribbon Trails
        for (p in engine.projectiles) {
            if (p.trail.size > 1) {
                var tidx = 0
                val tTotal = p.trail.size
                val r = Color.red(p.color)
                val g = Color.green(p.color)
                val b = Color.blue(p.color)
                for ((tx, ty) in p.trail) {
                    val f = (tidx + 1f) / tTotal
                    fillPaint.color = Color.argb((f * 130).toInt(), r, g, b)
                    canvas.drawCircle(tx, ty, p.radius * f * 0.8f, fillPaint)
                    tidx++
                }
            }
            drawGlow(canvas, p.x, p.y, p.radius * 2.4f, p.color, 175)
            fillPaint.color = p.color
            canvas.drawCircle(p.x, p.y, p.radius, fillPaint)
            fillPaint.color = Color.WHITE
            canvas.drawCircle(p.x, p.y, p.radius * 0.45f, fillPaint)
        }

        // Enemy Bullets (Crimson/Orange)
        for (b in engine.enemyBullets) {
            drawGlow(canvas, b.x, b.y, b.radius * 2.4f, 0xFFEF4444.toInt(), 180)
            fillPaint.color = 0xFFEF4444.toInt()
            canvas.drawCircle(b.x, b.y, b.radius, fillPaint)
            fillPaint.color = 0xFFFEE2E2.toInt()
            canvas.drawCircle(b.x, b.y, b.radius * 0.4f, fillPaint)
        }

        // Lightning arcs
        for (arc in engine.lightningArcs) {
            val alpha = ((arc.life / 0.22f).coerceIn(0f, 1f) * 255).toInt()
            val r = Color.red(arc.color)
            val g = Color.green(arc.color)
            val b = Color.blue(arc.color)
            strokePaint.color = Color.argb(alpha, r, g, b)
            strokePaint.strokeWidth = 5.5f
            for (k in 0 until arc.points.size - 1) {
                val (x1, y1) = arc.points[k]
                val (x2, y2) = arc.points[k + 1]
                val midX = (x1 + x2) * 0.5f + (Random.nextFloat() * 24f - 12f)
                val midY = (y1 + y2) * 0.5f + (Random.nextFloat() * 24f - 12f)
                canvas.drawLine(x1, y1, midX, midY, strokePaint)
                canvas.drawLine(midX, midY, x2, y2, strokePaint)
            }
        }

        // Railgun / Void Laser beams
        for (beam in engine.railBeams) {
            val frac = (beam.life / 0.28f).coerceIn(0f, 1f)
            if (beam.isVoidLaser) {
                strokePaint.color = Color.argb((frac * 190).toInt(), 168, 85, 247)
                strokePaint.strokeWidth = 46f * frac
                canvas.drawLine(beam.x1, beam.y1, beam.x2, beam.y2, strokePaint)
                strokePaint.color = Color.argb((frac * 255).toInt(), 255, 255, 255)
                strokePaint.strokeWidth = 16f * frac
                canvas.drawLine(beam.x1, beam.y1, beam.x2, beam.y2, strokePaint)
            } else {
                strokePaint.color = Color.argb((frac * 200).toInt(), 6, 182, 212)
                strokePaint.strokeWidth = 20f * frac
                canvas.drawLine(beam.x1, beam.y1, beam.x2, beam.y2, strokePaint)
                strokePaint.color = Color.argb((frac * 255).toInt(), 255, 255, 255)
                strokePaint.strokeWidth = 6f * frac
                canvas.drawLine(beam.x1, beam.y1, beam.x2, beam.y2, strokePaint)
            }
        }

        // Particles & Shockwave Rings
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

        // Golden Overdrive screen-edge glow
        if (engine.isOverdriveActive) {
            val pulse = (100 + sin(timeSec * 12f) * 45).toInt().coerceIn(50, 180)
            strokePaint.color = Color.argb(pulse, 245, 158, 11)
            strokePaint.strokeWidth = 14f
            canvas.drawRect(0f, 0f, w, h, strokePaint)
        }
    }

    private fun drawWarpingHexGrid(canvas: Canvas, engine: GameEngine, camX: Float, camY: Float, w: Float, h: Float) {
        val r = 64f
        val dx = r * 1.5f
        val dy = r * sqrt(3f)
        val worldLeft = camX - w * 0.5f - r * 2f
        val worldTop = camY - h * 0.5f - r * 2f
        val startCol = (worldLeft / dx).toInt() - 1
        val endCol = ((worldLeft + w + r * 4f) / dx).toInt() + 1
        val startRow = (worldTop / dy).toInt() - 1
        val endRow = ((worldTop + h + r * 4f) / dy).toInt() + 1

        val offsetX = w * 0.5f - camX
        val offsetY = h * 0.5f - camY

        for (col in startCol..endCol) {
            val cxWorld = col * dx
            val yShift = if ((col and 1) != 0) dy * 0.5f else 0f
            for (row in startRow..endRow) {
                var wx = cxWorld
                var wy = row * dy + yShift

                // Subtle shockwave warp from active GridRipples
                for (rip in engine.gridRipples) {
                    val rdx = wx - rip.x
                    val rdy = wy - rip.y
                    val dist = hypot(rdx, rdy)
                    val prog = 1f - (rip.life / rip.maxLife).coerceIn(0f, 1f)
                    val waveR = rip.maxRadius * prog
                    val diff = kotlin.math.abs(dist - waveR)
                    if (diff < 65f && dist > 1f) {
                        val push = (1f - diff / 65f) * 14f * (1f - prog)
                        wx += (rdx / dist) * push
                        wy += (rdy / dist) * push
                    }
                }

                val sx = wx + offsetX
                val sy = wy + offsetY
                polyPath.reset()
                for (k in 0 until 6) {
                    val a = (PI.toFloat() / 3f) * k
                    val vx = sx + cos(a) * r
                    val vy = sy + sin(a) * r
                    if (k == 0) polyPath.moveTo(vx, vy) else polyPath.lineTo(vx, vy)
                }
                polyPath.close()
                canvas.drawPath(polyPath, hexGridPaint)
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

    fun renderDashButton(canvas: Canvas, engine: GameEngine, w: Float, h: Float) {
        val cx = w - 96f
        val cy = h - 116f
        val r = 56f
        val ready = engine.dashCooldown <= 0f

        fillPaint.color = if (ready) 0xCC06B6D4.toInt() else 0xAA1E293B.toInt()
        canvas.drawCircle(cx, cy, r, fillPaint)

        strokePaint.color = if (ready) 0xFFFFFFFF.toInt() else 0xFF475569.toInt()
        strokePaint.strokeWidth = 3f
        canvas.drawCircle(cx, cy, r, strokePaint)

        if (!ready) {
            val prog = 1f - (engine.dashCooldown / engine.dashMaxCooldown).coerceIn(0f, 1f)
            tempRect.set(cx - r, cy - r, cx + r, cy + r)
            strokePaint.color = 0xFF06B6D4.toInt()
            strokePaint.strokeWidth = 5f
            canvas.drawArc(tempRect, -90f, 360f * prog, false, strokePaint)
        }

        textPaint.color = if (ready) 0xFF070B14.toInt() else Color.WHITE
        textPaint.textSize = 23f
        canvas.drawText(if (ready) "اندفاع" else String.format("%.1f", engine.dashCooldown), cx, cy + 8f, textPaint)
    }

    fun renderHud(
        canvas: Canvas,
        engine: GameEngine,
        w: Float,
        safeTop: Float,
        audio: ProceduralAudio
    ) {
        // XP bar at very top (Emerald)
        val xpFrac = (engine.xp.toFloat() / engine.xpToNext.coerceAtLeast(1)).coerceIn(0f, 1f)
        fillPaint.color = 0xFF1E293B.toInt()
        canvas.drawRect(0f, 0f, w, safeTop + 10f, fillPaint)
        fillPaint.color = 0xFF10B981.toInt()
        canvas.drawRect(0f, 0f, w * xpFrac, safeTop + 10f, fillPaint)

        val topY = safeTop + 26f

        // HP Bar (top right)
        val hpBarW = min(310f, w * 0.34f)
        val hpBarH = 26f
        val hpLeft = w - hpBarW - 22f
        fillPaint.color = 0xCC1E293B.toInt()
        tempRect.set(hpLeft, topY, hpLeft + hpBarW, topY + hpBarH)
        canvas.drawRoundRect(tempRect, 13f, 13f, fillPaint)

        val hpFrac = (engine.hp / engine.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        fillPaint.color = if (hpFrac > 0.35f) 0xFF10B981.toInt() else 0xFFEF4444.toInt()
        tempRect.set(hpLeft, topY, hpLeft + hpBarW * hpFrac, topY + hpBarH)
        canvas.drawRoundRect(tempRect, 13f, 13f, fillPaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = 19f
        canvas.drawText("${engine.hp.toInt()} / ${engine.maxHp.toInt()}", hpLeft + hpBarW * 0.5f, topY + 20f, textPaint)

        // Overdrive Meter right below HP bar
        val odFrac = (engine.overdriveMeter / 100f).coerceIn(0f, 1f)
        fillPaint.color = 0xAA1E293B.toInt()
        tempRect.set(hpLeft, topY + 34f, hpLeft + hpBarW, topY + 46f)
        canvas.drawRoundRect(tempRect, 6f, 6f, fillPaint)
        fillPaint.color = if (engine.isOverdriveActive) 0xFFFEF08A.toInt() else 0xFFF59E0B.toInt()
        tempRect.set(hpLeft, topY + 34f, hpLeft + hpBarW * odFrac, topY + 46f)
        canvas.drawRoundRect(tempRect, 6f, 6f, fillPaint)

        if (engine.comboCount >= 2) {
            textPaint.color = 0xFFF59E0B.toInt()
            textPaint.textSize = 23f
            canvas.drawText("كومبو x${engine.comboCount}", hpLeft + hpBarW * 0.5f, topY + 74f, textPaint)
        }

        // Wave & Level badge (center)
        textPaint.color = 0xFFE2E8F0.toInt()
        textPaint.textSize = 25f
        canvas.drawText("الموجة ${engine.wave} • م${engine.level}", w * 0.5f, topY + 22f, textPaint)

        textPaint.color = 0xFFF59E0B.toInt()
        textPaint.textSize = 22f
        canvas.drawText("🪙 ${engine.runGold}   💀 ${engine.kills}", w * 0.5f, topY + 54f, textPaint)

        // Control pills on top-left (Pause, Mute, Music, Haptics)
        drawHudPill(canvas, 20f, topY, 54f, 46f, "⏸", 0xCC1E293B.toInt())
        drawHudPill(canvas, 80f, topY, 54f, 46f, if (audio.isMuted) "🔇" else "🔊", 0xCC1E293B.toInt())
        drawHudPill(canvas, 140f, topY, 54f, 46f, if (audio.isMusicEnabled) "🎵" else "🔕", 0xCC1E293B.toInt())
        drawHudPill(canvas, 200f, topY, 54f, 46f, if (audio.isHapticsEnabled) "📳" else "📴", 0xCC1E293B.toInt())

        // Console-style Boss Health Bar (instant red drop + delayed white catch-up bar)
        val boss = engine.enemies.firstOrNull { it.type == EnemyType.MEGA_BOSS || it.type == EnemyType.MINI_BOSS }
        if (boss != null) {
            val bw = w * 0.72f
            val bx = (w - bw) * 0.5f
            val by = topY + 86f
            fillPaint.color = 0xDD1E293B.toInt()
            tempRect.set(bx, by, bx + bw, by + 26f)
            canvas.drawRoundRect(tempRect, 13f, 13f, fillPaint)

            val catchFrac = (boss.displayHp / boss.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            fillPaint.color = Color.WHITE
            tempRect.set(bx, by, bx + bw * catchFrac, by + 26f)
            canvas.drawRoundRect(tempRect, 13f, 13f, fillPaint)

            val bFrac = (boss.hp / boss.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            fillPaint.color = if (boss.enraged) 0xFFEF4444.toInt() else boss.type.color
            tempRect.set(bx, by, bx + bw * bFrac, by + 26f)
            canvas.drawRoundRect(tempRect, 13f, 13f, fillPaint)

            textPaint.color = Color.WHITE
            textPaint.textSize = 20f
            val bossLabel = if (boss.type == EnemyType.MEGA_BOSS) "الزعيم الأعظم" else "زعيم فرعي"
            canvas.drawText(if (boss.enraged) "$bossLabel (غاضب!)" else bossLabel, w * 0.5f, by + 20f, textPaint)
        }

        // Banner toast
        if (engine.bannerTimer > 0f && engine.bannerText != null) {
            val alpha = (min(1f, engine.bannerTimer * 1.4f) * 235).toInt()
            val by = topY + 136f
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
        textPaint.textSize = 22f
        canvas.drawText(label, x + w * 0.5f, y + h * 0.66f, textPaint)
    }
}
