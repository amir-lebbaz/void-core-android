package com.unexus.voidcore.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * AAA Studio v5.0 Arena, VFX, Additive Bloom, and Chamfered Sci-Fi HUD Renderer.
 * Zero per-frame allocations and zero BlurMaskFilter in the render loop.
 */
class VectorRenderer(val models: SpriteModels = SpriteModels()) {

    companion object {
        const val REFERENCE_SHORT_EDGE = 720f

        fun computeViewportScale(w: Float, h: Float): Float {
            val shortEdge = min(w, h)
            if (shortEdge <= 0f) return 1f
            return (shortEdge / REFERENCE_SHORT_EDGE).coerceIn(0.65f, 2.5f)
        }

        fun screenToWorldX(sx: Float, viewW: Float, camX: Float, viewportScale: Float, cameraZoom: Float): Float {
            val totalScale = (viewportScale * cameraZoom).coerceAtLeast(0.5f)
            return camX + (sx - viewW * 0.5f) / totalScale
        }

        fun screenToWorldY(sy: Float, viewH: Float, camY: Float, viewportScale: Float, cameraZoom: Float): Float {
            val totalScale = (viewportScale * cameraZoom).coerceAtLeast(0.5f)
            return camY + (sy - viewH * 0.5f) / totalScale
        }
    }

    val spriteCache = SpriteCache()
    val entityRenderer = ProceduralEntityRenderer()
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val tempRect = RectF()
    private val polyPath = Path()
    private val hudPath = Path()
    private val pvpBossAdapter = Enemy(9999, EnemyType.MEGA_BOSS, 0f, 0f, 1f, 1f, 0f, 70f)

    // Cached HUD strings (zero per-frame string allocations when values are unchanged)
    private var cachedHpVal = -1
    private var cachedMaxHpVal = -1
    private var cachedHpStr = "100 / 100"
    private var cachedComboVal = -1
    private var cachedComboStr = ""
    private var cachedWaveVal = -1
    private var cachedLvlVal = -1
    private var cachedBossState = -1
    private var cachedWaveStr = ""
    private var cachedGoldVal = -1
    private var cachedKillsVal = -1
    private var cachedMileVal = -1
    private var cachedMilestoneStr = ""

    fun release() {
        spriteCache.release()
    }

    private val hexGridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 1.5f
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
    private val additiveLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val nebulaPaintCyan = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = LightingColorFilter(0x0891B2, 0x000000)
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val nebulaPaintCrimson = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = LightingColorFilter(0xBE123C, 0x000000)
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val nebulaPaintViolet = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = LightingColorFilter(0x7E22CE, 0x000000)
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val textShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        color = 0xBB000000.toInt()
    }

    fun renderWorld(canvas: Canvas, engine: GameEngine, w: Float, h: Float, timeSec: Float) {
        spriteCache.ensureBaked()
        val chapterBg = when (engine.currentChapter) {
            GameChapter.SECTOR_BREACH -> 0xFF0B0F1A.toInt()
            GameChapter.KILLZONE_GRID -> 0xFF0A1412.toInt()
            GameChapter.REPLICATION_FOUNDRY -> 0xFF130D1B.toInt()
            GameChapter.PHANTOM_RIFT -> 0xFF0C1022.toInt()
            GameChapter.THRONE_OF_ABYSS -> 0xFF160B10.toInt()
            GameChapter.ENDLESS -> 0xFF0B0F1A.toInt()
        }
        canvas.drawColor(chapterBg)

        val shakeX = (if (engine.shakeIntensity > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.shakeIntensity else 0f) + engine.camKickX
        val shakeY = (if (engine.shakeIntensity > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.shakeIntensity else 0f) + engine.camKickY

        val effCamX = engine.camX - shakeX
        val effCamY = engine.camY - shakeY
        val offsetX = w * 0.5f - effCamX
        val offsetY = h * 0.5f - effCamY

        // 0. Tiled 100% Procedural Chapter / Mode Environment from SpriteCache
        val envBmp = spriteCache.getEnvironmentBitmap(BgEnvironment.forChapter(engine.currentChapter, engine.isBossRushRun))
        val tileS = SpriteCache.BG_SIZE.toFloat()
        val scrollX = ((-effCamX * 0.35f) % tileS + tileS) % tileS - tileS
        val scrollY = ((-effCamY * 0.35f) % tileS + tileS) % tileS - tileS
        var tx = scrollX
        while (tx < w) {
            var ty = scrollY
            while (ty < h) {
                tempRect.set(tx, ty, tx + tileS, ty + tileS)
                canvas.drawBitmap(envBmp, null, tempRect, bitmapPaint)
                ty += tileS
            }
            tx += tileS
        }

        // 1. Drifting Biome Nebula Clouds & Parallax Space Dust Motes
        drawNebulaAndDust(canvas, engine.biomeIndex, effCamX, effCamY, w, h, timeSec)

        // 2. 2-Layer Parallax Depth Grid
        drawIlluminatedHexGrid(canvas, engine, effCamX, effCamY, w, h)

        val viewportScale = computeViewportScale(w, h)
        val totalScale = viewportScale * engine.cameraZoom

        canvas.save()
        if (totalScale != 1.0f) {
            canvas.scale(totalScale, totalScale, w * 0.5f, h * 0.5f)
        }
        canvas.translate(offsetX, offsetY)

        // Glowing Arena Boundary Walls + Playable Perimeter Laser Rails (-1200..1200)
        val boundR = 2400f
        additiveLinePaint.color = engine.currentChapter.gridColor
        additiveLinePaint.alpha = 95
        additiveLinePaint.strokeWidth = 14f
        canvas.drawCircle(0f, 0f, boundR, additiveLinePaint)
        additiveLinePaint.alpha = 255
        strokePaint.color = 0xFFF4FAFF.toInt()
        strokePaint.strokeWidth = 3f
        canvas.drawCircle(0f, 0f, boundR, strokePaint)

        strokePaint.color = 0x6600E5FF
        strokePaint.strokeWidth = 5f
        canvas.drawRect(-1200f, -1200f, 1200f, 1200f, strokePaint)
        strokePaint.color = 0xAAF4FAFF.toInt()
        strokePaint.strokeWidth = 1.6f
        canvas.drawRect(-1200f, -1200f, 1200f, 1200f, strokePaint)

        // 3. Fading Scorch-Mark Floor Decals (24-slot ring buffer, disabled in Performance Mode)
        if (!engine.upgrades.performanceMode) {
            for (sc in engine.scorchDecals) {
                if (!sc.active || sc.life <= 0f) continue
                val frac = (sc.life / sc.maxLife).coerceIn(0f, 1f)
                fillPaint.color = Color.argb((frac * 135).toInt(), 4, 6, 12)
                canvas.drawCircle(sc.x, sc.y, sc.radius, fillPaint)
                if (frac > 0.45f) {
                    val emberFrac = ((frac - 0.45f) / 0.55f).coerceIn(0f, 1f)
                    val r = Color.red(sc.color)
                    val g = Color.green(sc.color)
                    val b = Color.blue(sc.color)
                    strokePaint.color = Color.argb((emberFrac * 120).toInt(), r, g, b)
                    strokePaint.strokeWidth = 2.5f
                    canvas.drawCircle(sc.x, sc.y, sc.radius * 0.72f, strokePaint)
                }
            }
        }

        // 4. Nova Staff aura
        val auraLvl = engine.activeWeapons[MysteryWeapon.NOVA_STAFF] ?: 0
        if (auraLvl > 0) {
            models.drawAdditiveBloom(canvas, engine.playerX, engine.playerY, engine.auraRadius * 1.05f, 0xFFA855F7.toInt(), 65)
            strokePaint.color = 0x99A855F7.toInt()
            strokePaint.strokeWidth = 3f
            canvas.drawCircle(engine.playerX, engine.playerY, engine.auraRadius, strokePaint)
        }

        // Aegis Bastion / Laser Drone ring
        val isBastion = engine.evolvedWeapons.contains(WeaponEvolution.AEGIS_BASTION)
        val refLvl = engine.activeWeapons[MysteryWeapon.LASER_DRONE] ?: 0
        if (refLvl > 0 || isBastion) {
            val rr = if (isBastion) 98f else 68f + refLvl * 5f
            val rCol = if (isBastion) 0xFFF59E0B.toInt() else 0xFF38BDF8.toInt()
            models.drawAdditiveBloom(canvas, engine.playerX, engine.playerY, rr * 1.15f, rCol, 80)
            strokePaint.color = if (isBastion) 0xCCF59E0B.toInt() else 0xAA38BDF8.toInt()
            strokePaint.strokeWidth = if (isBastion) 5f else 3.5f
            canvas.drawCircle(engine.playerX, engine.playerY, rr, strokePaint)
        }

        // Overcharge Tactical Zone
        engine.overchargeZone?.let { oz ->
            val pulse = 1f + sin(timeSec * 8f) * 0.04f
            models.drawAdditiveBloom(canvas, oz.x, oz.y, oz.radius * 1.15f, 0xFF06B6D4.toInt(), if (engine.isPlayerOvercharged) 170 else 95)
            fillPaint.color = if (engine.isPlayerOvercharged) 0x3306B6D4 else 0x1E06B6D4
            canvas.drawCircle(oz.x, oz.y, oz.radius * pulse, fillPaint)
            strokePaint.color = if (engine.isPlayerOvercharged) 0xFF22D3EE.toInt() else 0xAA06B6D4.toInt()
            strokePaint.strokeWidth = if (engine.isPlayerOvercharged) 4.5f else 3f
            canvas.drawCircle(oz.x, oz.y, oz.radius * pulse, strokePaint)
        }

        // Dash Energy Trail Patches (Cool Ice-Blue, zero orange/red on player)
        for (fp in engine.fireTrailPatches) {
            val frac = (fp.life / fp.maxLife).coerceIn(0f, 1f)
            models.drawAdditiveBloom(canvas, fp.x, fp.y, fp.radius * 1.2f, 0xFF38BDF8.toInt(), (frac * 155).toInt())
            fillPaint.color = Color.argb((frac * 105).toInt(), 56, 189, 248)
            canvas.drawCircle(fp.x, fp.y, fp.radius * (0.6f + frac * 0.4f), fillPaint)
        }

        // Arena Weather: Hazard Meteor Shower warning circles
        for (hm in engine.hazardMeteors) {
            val prog = (1f - (hm.timer / hm.maxTimer)).coerceIn(0f, 1f)
            fillPaint.color = Color.argb((40 + prog * 95).toInt(), 239, 68, 68)
            canvas.drawCircle(hm.x, hm.y, hm.radius * prog, fillPaint)
            strokePaint.color = 0xFFEF4444.toInt()
            strokePaint.strokeWidth = 3f
            canvas.drawCircle(hm.x, hm.y, hm.radius, strokePaint)

            val dropDist = (1f - prog) * 320f
            val mx = hm.x + dropDist * 0.35f
            val my = hm.y - dropDist
            models.drawAdditiveBloom(canvas, mx, my, 40f, 0xFFEF4444.toInt(), 220)
            fillPaint.color = 0xFFFEF08A.toInt()
            canvas.drawCircle(mx, my, 13f, fillPaint)
        }

        // Gravity Singularity / Supernova zones
        for (s in engine.singularities) {
            val sCol = if (s.isSupernova) 0xFFF59E0B.toInt() else 0xFFC084FC.toInt()
            models.drawAdditiveBloom(canvas, s.x, s.y, s.radius, 0xFFA855F7.toInt(), 135)
            fillPaint.color = 0xFF03050A.toInt()
            canvas.drawCircle(s.x, s.y, 26f, fillPaint)
            strokePaint.color = sCol
            strokePaint.strokeWidth = 3.5f
            canvas.drawCircle(s.x, s.y, 28f + sin(timeSec * 15f) * 4f, strokePaint)
        }

        // Meteor Barrage / Armageddon telegraphs & falling fireballs
        for (m in engine.meteors) {
            val prog = (1f - (m.timer / m.maxTimer)).coerceIn(0f, 1f)
            fillPaint.color = Color.argb((35 + prog * 85).toInt(), 251, 146, 60)
            canvas.drawCircle(m.x, m.y, m.radius * prog, fillPaint)
            strokePaint.color = 0xFFFB923C.toInt()
            strokePaint.strokeWidth = 2.5f
            canvas.drawCircle(m.x, m.y, m.radius, strokePaint)

            // Falling meteor shadow/streak
            val dropDist = (1f - prog) * 280f
            val mx = m.x + dropDist * 0.45f
            val my = m.y - dropDist
            models.drawAdditiveBloom(canvas, mx, my, 36f, 0xFFFB923C.toInt(), 220)
            fillPaint.color = 0xFFFEF08A.toInt()
            canvas.drawCircle(mx, my, 12f, fillPaint)
        }

        // Arena Props & Boss Chests
        for (prop in engine.arenaProps) {
            models.drawArenaProp(canvas, prop, timeSec)
        }
        for (chest in engine.bossChests) {
            models.drawBossChest(canvas, chest)
        }
        engine.bossChestSystem.renderWorldChests(canvas, fillPaint, strokePaint, hudPath)

        val invZoom = 1f / (computeViewportScale(w, h) * engine.cameraZoom).coerceAtLeast(0.5f)
        val cullL = engine.camX - w * 0.5f * invZoom - 140f
        val cullR = engine.camX + w * 0.5f * invZoom + 140f
        val cullT = engine.camY - h * 0.5f * invZoom - 140f
        val cullB = engine.camY + h * 0.5f * invZoom + 140f

        // Pickups (Pre-baked Neon XP Orbs & Gold Coins, culled off-screen)
        for (pk in engine.pickups) {
            if (pk.x < cullL || pk.x > cullR || pk.y < cullT || pk.y > cullB) continue
            if (pk.isGold) {
                models.drawAdditiveBloom(canvas, pk.x, pk.y, 22f, 0xFFFACC15.toInt(), 185)
                fillPaint.color = 0xFFFACC15.toInt()
                canvas.drawCircle(pk.x, pk.y, 8.5f, fillPaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(pk.x - 2f, pk.y - 2f, 3.2f, fillPaint)
            } else {
                val tier = if (pk.value >= 10) 2 else if (pk.value >= 3) 1 else 0
                val bmp = spriteCache.getXpOrbBitmap(tier)
                tempRect.set(pk.x - 16f, pk.y - 16f, pk.x + 16f, pk.y + 16f)
                canvas.drawBitmap(bmp, null, tempRect, bitmapPaint)
            }
        }

        // Hero Thruster Ribbon Trail
        if (engine.thrusterTrail.size > 1) {
            var idx = 0
            val total = engine.thrusterTrail.size
            val tCol = if (engine.isOverdriveActive) 0xFFF59E0B.toInt() else engine.playerSkin.trailColor
            val r = Color.red(tCol)
            val g = Color.green(tCol)
            val b = Color.blue(tCol)
            for ((tx, ty) in engine.thrusterTrail) {
                val frac = (idx + 1f) / total
                fillPaint.color = Color.argb((frac * 125).toInt(), r, g, b)
                canvas.drawCircle(tx, ty, 11f * frac, fillPaint)
                idx++
            }
        }

        // Holographic Dash Afterimage Ghosts (Skin-Reactive, Zero Allocations)
        val skinPrimary = engine.playerSkin.primaryColor
        val skinTrail = engine.playerSkin.trailColor
        val skinSides = when (engine.playerSkin) {
            ShipSkin.CYBER_SAMURAI, ShipSkin.GOLDEN_SOVEREIGN -> 4
            ShipSkin.VOID_MONARCH -> 6
            ShipSkin.UNMATCHED_TITAN -> 8
            else -> 3
        }
        for (ghost in engine.afterimages) {
            val frac = (ghost.life / ghost.maxLife).coerceIn(0f, 1f)
            models.drawAdditiveBloom(canvas, ghost.x, ghost.y, 34f, skinPrimary, (frac * 185).toInt())
            fillPaint.color = Color.argb((frac * 155).toInt(), Color.red(skinTrail), Color.green(skinTrail), Color.blue(skinTrail))
            drawPolygon(canvas, ghost.x, ghost.y, 23f, skinSides, ghost.angle, fillPaint)
        }

        // Spinning Metallic Debris Gibs
        for (g in engine.debrisGibs) {
            val frac = (g.life / g.maxLife).coerceIn(0f, 1f)
            val r = Color.red(g.color)
            val gr = Color.green(g.color)
            val b = Color.blue(g.color)
            fillPaint.color = Color.argb((frac * 240).toInt(), r, gr, b)
            drawPolygon(canvas, g.x, g.y, g.size, 3, g.angle, fillPaint)
            strokePaint.color = Color.argb((frac * 180).toInt(), 255, 255, 255)
            strokePaint.strokeWidth = 1.2f
            canvas.drawPath(polyPath, strokePaint)
        }

        // Proximity Mines (Era 2 Mine Layer)
        for (m in engine.mines) {
            if (m.x < cullL - 60f || m.x > cullR + 60f || m.y < cullT - 60f || m.y > cullB + 60f) continue
            val pulse = 1f + sin(timeSec * 10f) * 0.14f
            models.drawAdditiveBloom(canvas, m.x, m.y, 26f * pulse, 0xFFF59E0B.toInt(), 165)
            fillPaint.color = 0xFFF59E0B.toInt()
            canvas.drawCircle(m.x, m.y, 10f * pulse, fillPaint)
            strokePaint.color = 0x66EF4444
            strokePaint.strokeWidth = 2f
            canvas.drawCircle(m.x, m.y, m.radius, strokePaint)
        }

        // Volatile Post-Death / Arc Pylon Telegraphed Blasts
        for (vb in engine.volatileBlasts) {
            if (vb.x < cullL - vb.radius || vb.x > cullR + vb.radius || vb.y < cullT - vb.radius || vb.y > cullB + vb.radius) continue
            val prog = (1f - (vb.timer / vb.maxTimer)).coerceIn(0f, 1f)
            fillPaint.color = Color.argb((35 + prog * 95).toInt(), Color.red(vb.color), Color.green(vb.color), Color.blue(vb.color))
            canvas.drawCircle(vb.x, vb.y, vb.radius * prog, fillPaint)
            strokePaint.color = vb.color
            strokePaint.strokeWidth = 2.8f
            canvas.drawCircle(vb.x, vb.y, vb.radius, strokePaint)
        }

        engine.primitivesEngine.renderWorld(canvas, fillPaint, strokePaint)
        engine.skillExecutionEngine.renderWorld(canvas, engine, fillPaint, strokePaint, hudPath)

        // Enemies & 15 Distinct Multi-Part Procedural Bosses (culled off-screen)
        for (e in engine.enemies) {
            val pad = e.radius + 160f
            if (e.x < cullL - pad || e.x > cullR + pad || e.y < cullT - pad || e.y > cullB + pad) continue
            if (e.isBoss) {
                entityRenderer.drawBoss(canvas, e, timeSec)
            } else if (e.type == EnemyType.TREASURE_DRONE) {
                models.drawEnemy(canvas, e, timeSec)
            } else {
                // Draw pre-baked 20-Enemy distinct silhouette from SpriteCache (zero per-frame alloc)
                val bmp = spriteCache.getEnemyBitmap(e.type)
                val r = e.radius * 1.45f
                val shakeX = if (e.hitShakeTimer > 0f) sin(timeSec * 120f) * 3.5f else 0f
                val shakeY = if (e.hitShakeTimer > 0f) cos(timeSec * 140f) * 3.5f else 0f
                canvas.save()
                canvas.translate(e.x + shakeX, e.y + shakeY)
                canvas.rotate(Math.toDegrees(e.angle.toDouble()).toFloat())
                tempRect.set(-r, -r, r, r)
                bitmapPaint.alpha = (e.cloakAlpha * 255).toInt().coerceIn(25, 255)
                canvas.drawBitmap(bmp, null, tempRect, bitmapPaint)
                bitmapPaint.alpha = 255
                if (e.hitFlash > 0f) {
                    fillPaint.color = 0xAAFFFFFF.toInt()
                    canvas.drawCircle(0f, 0f, e.radius * 0.78f, fillPaint)
                }
                if (e.isMarked) {
                    strokePaint.color = 0xFF10B981.toInt()
                    strokePaint.strokeWidth = 2f
                    canvas.drawCircle(0f, 0f, e.radius * 1.15f, strokePaint)
                } else if (e.elemTag != 0) {
                    strokePaint.color = if (e.elemTag == 1) 0xFF38BDF8.toInt() else if (e.elemTag == 2) 0xFFFACC15.toInt() else 0xFFA855F7.toInt()
                    strokePaint.strokeWidth = 2f
                    canvas.drawCircle(0f, 0f, e.radius * 1.12f, strokePaint)
                }
                canvas.restore()
                if (e.isHijacked) {
                    // Hijacked ally: pulsing cyan #00E5FF control halo + overhead hijack duration bar
                    val hPulse = 0.75f + 0.25f * sin(timeSec * 8f)
                    strokePaint.color = Color.argb((hPulse * 235).toInt(), 0, 229, 255)
                    strokePaint.strokeWidth = 3.2f
                    canvas.drawCircle(e.x, e.y, e.radius * 1.25f, strokePaint)
                    canvas.drawCircle(e.x, e.y - e.radius - 16f, 8f, strokePaint)
                    val durFrac = (e.hijackDurationTimer / 10f).coerceIn(0f, 1f)
                    fillPaint.color = 0xAA0F172A.toInt()
                    canvas.drawRect(e.x - 18f, e.y - e.radius - 28f, e.x + 18f, e.y - e.radius - 24f, fillPaint)
                    fillPaint.color = 0xFF00E5FF.toInt()
                    canvas.drawRect(e.x - 18f, e.y - e.radius - 28f, e.x - 18f + 36f * durFrac, e.y - e.radius - 24f, fillPaint)
                    strokePaint.color = 0x4400E5FF
                    strokePaint.strokeWidth = 1.6f
                    canvas.drawLine(engine.playerX, engine.playerY, e.x, e.y, strokePaint)
                }
                if (e.isNemesis) {
                    // Nemesis stolen-trait aura + crimson-gold spiked crown ON TOP
                    strokePaint.color = e.nemesisStolenClass?.accentColor ?: 0xFFFF2A4B.toInt()
                    strokePaint.strokeWidth = 3f
                    canvas.drawCircle(e.x, e.y, e.radius * 1.28f + sin(timeSec * 8f) * 4f, strokePaint)

                    val cy = e.y - e.radius - 18f
                    hudPath.reset()
                    hudPath.moveTo(e.x - 16f, cy)
                    hudPath.lineTo(e.x - 18f, cy - 15f)
                    hudPath.lineTo(e.x - 6f, cy - 6f)
                    hudPath.lineTo(e.x, cy - 19f)
                    hudPath.lineTo(e.x + 6f, cy - 6f)
                    hudPath.lineTo(e.x + 18f, cy - 15f)
                    hudPath.lineTo(e.x + 16f, cy)
                    hudPath.close()
                    fillPaint.color = 0xFFFF2A4B.toInt()
                    canvas.drawPath(hudPath, fillPaint)
                    strokePaint.color = 0xFFFACC15.toInt()
                    strokePaint.strokeWidth = 2.2f
                    canvas.drawPath(hudPath, strokePaint)
                }
            }
        }

        // PvP Playable Boss & Red Telegraph Warning Line
        if (engine.isPvpMode && engine.pvpBoss.active) {
            val pvc = engine.pvpBoss
            if (pvc.telegraphTimer > 0f) {
                val tx2 = pvc.bossX + cos(pvc.telegraphAngle) * 1400f
                val ty2 = pvc.bossY + sin(pvc.telegraphAngle) * 1400f
                strokePaint.color = 0xCCFF2A4B.toInt()
                strokePaint.strokeWidth = 5f + sin(timeSec * 28f) * 2f
                canvas.drawLine(pvc.bossX, pvc.bossY, tx2, ty2, strokePaint)
            }
            pvpBossAdapter.x = pvc.bossX
            pvpBossAdapter.y = pvc.bossY
            pvpBossAdapter.angle = pvc.bossAngle
            pvpBossAdapter.radius = pvc.bossRadius
            pvpBossAdapter.bossArchetype = pvc.bossArchetype
            pvpBossAdapter.hp = pvc.bossHp
            pvpBossAdapter.maxHp = pvc.bossMaxHp
            pvpBossAdapter.enraged = pvc.enrageActiveTimer > 0f || pvc.bossHp < pvc.bossMaxHp * 0.5f
            entityRenderer.drawBoss(canvas, pvpBossAdapter, timeSec)
        }

        // Boss Rush Personal-Best Ghost Replay (Translucent Cyan-White)
        if (engine.isBossRushRun && engine.bossRush.hasGhostData) {
            val br = engine.bossRush
            entityRenderer.drawHeroClass(
                canvas, engine.playerClass, br.ghostX, br.ghostY,
                br.ghostAngle, 0.95f, 0.95f, 0f, 0.4f, br.ghostDashing, timeSec,
                engine.upgrades.performanceMode, alpha = 95
            )
        }

        // Class Mechanics Visuals (Chrono Time Echo, Reaper Soul Wisps, Striker Decoys, Mech Laser Fence)
        if (engine.playerClass == HeroClass.CHRONO_WEAVER && (engine.chronoEchoX != 0f || engine.chronoEchoY != 0f)) {
            entityRenderer.drawHeroClass(
                canvas, HeroClass.CHRONO_WEAVER, engine.chronoEchoX, engine.chronoEchoY,
                engine.playerAngle, 0.9f, 0.9f, 0f, 0.4f, false, timeSec, engine.upgrades.performanceMode, alpha = 115
            )
        }
        for (i in engine.soulWisps.indices) {
            val wisp = engine.soulWisps[i]
            if (!wisp.active) continue
            models.drawAdditiveBloom(canvas, wisp.x, wisp.y, 18f, 0xFFE879F9.toInt(), 185)
            fillPaint.color = 0xFFC084FC.toInt()
            canvas.drawCircle(wisp.x, wisp.y, 6.5f, fillPaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(wisp.x, wisp.y, 3f, fillPaint)
        }
        for (i in engine.strikerDecoys.indices) {
            val dec = engine.strikerDecoys[i]
            if (!dec.active) continue
            models.drawAdditiveBloom(canvas, dec.x, dec.y, 34f, 0xFF10B981.toInt(), 165)
            strokePaint.color = 0xFF10B981.toInt()
            strokePaint.strokeWidth = 2.5f
            canvas.drawCircle(dec.x, dec.y, 24f * (dec.timer / 0.6f), strokePaint)
        }
        if (engine.playerClass == HeroClass.MECH_ARTIFICER) {
            val t1x = engine.mechTurretX(0); val t1y = engine.mechTurretY(0)
            val t2x = engine.mechTurretX(1); val t2y = engine.mechTurretY(1)
            additiveLinePaint.color = 0xFF14B8A6.toInt()
            additiveLinePaint.strokeWidth = 7f
            canvas.drawLine(t1x, t1y, t2x, t2y, additiveLinePaint)
            strokePaint.color = 0xFFF4FAFF.toInt()
            strokePaint.strokeWidth = 2f
            canvas.drawLine(t1x, t1y, t2x, t2y, strokePaint)
            fillPaint.color = 0xFFFACC15.toInt()
            canvas.drawCircle(t1x, t1y, 9f, fillPaint)
            canvas.drawCircle(t2x, t2y, 9f, fillPaint)
        }

        // v8.6 ProtocolSystem Pooled Visuals (Slipstream Rifts & Corpse Proximity Mines)
        val ps = engine.protocolSystem
        for (i in ps.rifts.indices) {
            val r = ps.rifts[i]
            if (!r.active) continue
            val pulse = 0.7f + 0.3f * sin(timeSec * 8f)
            strokePaint.color = Color.argb((pulse * 210).toInt(), 0, 229, 255)
            strokePaint.strokeWidth = 3f
            canvas.drawCircle(r.x, r.y, 44f + sin(timeSec * 6f) * 6f, strokePaint)
            fillPaint.color = 0x3300E5FF
            canvas.drawCircle(r.x, r.y, 26f, fillPaint)
        }
        for (i in ps.corpseMines.indices) {
            val m = ps.corpseMines[i]
            if (!m.active) continue
            val armed = m.armTimer <= 0f
            fillPaint.color = if (armed) 0xFF00FF9C.toInt() else 0x8800E5FF.toInt()
            canvas.drawCircle(m.x, m.y, if (armed) 10f + sin(timeSec * 12f) * 2f else 7f, fillPaint)
            strokePaint.color = 0xFFF4FAFF.toInt()
            strokePaint.strokeWidth = 1.8f
            canvas.drawCircle(m.x, m.y, 13f, strokePaint)
        }
        if (ps.has(TacticalProtocol.CHAIN_EXECUTION)) {
            strokePaint.color = 0xFF00E5FF.toInt()
            strokePaint.strokeWidth = 2f
            for (ei in engine.enemies.indices) {
                val e = engine.enemies[ei]
                if (!ps.canExecuteNonBoss(e)) continue
                val ey = e.y - e.radius - 14f
                canvas.drawLine(e.x, ey - 7f, e.x + 7f, ey, strokePaint)
                canvas.drawLine(e.x + 7f, ey, e.x, ey + 7f, strokePaint)
                canvas.drawLine(e.x, ey + 7f, e.x - 7f, ey, strokePaint)
                canvas.drawLine(e.x - 7f, ey, e.x, ey - 7f, strokePaint)
            }
        }

        // v8.2 Tactical Support Visuals (AI Phantom, Neural Hijack, Vanguard Drop-In)
        val sm = engine.supportManager
        if (sm.phantomActive) {
            val distToPlayer = hypot(sm.phantomX - engine.playerX, sm.phantomY - engine.playerY)
            if (distToPlayer > TacticalSupportManager.PHANTOM_LEASH_RADIUS * 0.65f) {
                val tetherAlpha = (((distToPlayer / TacticalSupportManager.PHANTOM_LEASH_RADIUS) - 0.65f) * 2.8f).coerceIn(0.1f, 1f)
                strokePaint.color = Color.argb((tetherAlpha * 210).toInt(), 0, 229, 255)
                strokePaint.strokeWidth = 2.4f
                canvas.drawLine(engine.playerX, engine.playerY, sm.phantomX, sm.phantomY, strokePaint)
            }
            if (sm.phantomWarpFlash > 0f) {
                strokePaint.color = 0xAA00E5FF.toInt()
                strokePaint.strokeWidth = 4f
                canvas.drawLine(sm.phantomX - 18f, sm.phantomY - 8f, engine.playerX, engine.playerY, strokePaint)
                canvas.drawLine(sm.phantomX + 18f, sm.phantomY + 8f, engine.playerX, engine.playerY, strokePaint)
            }
            if (sm.phantomPeelFlash > 0f) {
                val pAlpha = ((sm.phantomPeelFlash / 0.30f).coerceIn(0f, 1f) * 210f).toInt()
                strokePaint.color = Color.argb(pAlpha, 0, 229, 255)
                strokePaint.strokeWidth = 3.5f
                canvas.drawCircle(sm.phantomX, sm.phantomY, (1f - sm.phantomPeelFlash / 0.30f) * 115f + 22f, strokePaint)
            }
            if (sm.phantomHasSniperLock) {
                strokePaint.color = 0x7700E5FF
                strokePaint.strokeWidth = 1.6f
                canvas.drawLine(sm.phantomX, sm.phantomY, sm.phantomTargetX, sm.phantomTargetY, strokePaint)
            }
            entityRenderer.drawHeroClass(
                canvas, engine.playerClass, sm.phantomX, sm.phantomY,
                sm.phantomAngle, 0.90f, 0.90f, 0f, 0.5f, sm.phantomGlitchTimer > 0f,
                timeSec, engine.upgrades.performanceMode, alpha = 166
            )
            // Subtle horizontal hologram scanlines for Co-op clarity (65% alpha hologram)
            strokePaint.color = 0x5566E8FF
            strokePaint.strokeWidth = 1.4f
            for (sl in -16..16 step 8) {
                val sy = sm.phantomY + sl + ((timeSec * 24f) % 8f) - 4f
                canvas.drawLine(sm.phantomX - 18f, sy, sm.phantomX + 18f, sy, strokePaint)
            }
            // Compact Phantom HP bar
            val pFrac = (sm.phantomHp / sm.phantomMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            fillPaint.color = 0xAA0F172A.toInt()
            canvas.drawRect(sm.phantomX - 20f, sm.phantomY - 34f, sm.phantomX + 20f, sm.phantomY - 29f, fillPaint)
            fillPaint.color = 0xFF00E5FF.toInt()
            canvas.drawRect(sm.phantomX - 20f, sm.phantomY - 34f, sm.phantomX - 20f + 40f * pFrac, sm.phantomY - 29f, fillPaint)
        }
        if (sm.hijackRingTimer > 0f) {
            val frac = 1f - (sm.hijackRingTimer / 0.45f)
            strokePaint.color = 0xFF00FF9C.toInt()
            strokePaint.strokeWidth = 4f * (1f - frac) + 1.5f
            canvas.drawCircle(sm.hijackRingX, sm.hijackRingY, 460f * frac, strokePaint)
        }
        if (sm.summonDropLockTimer > 0f) {
            val f = sm.summonDropLockTimer / TacticalSupportManager.SUMMON_DROP_LOCK_SEC
            additiveLinePaint.color = 0xFF00E5FF.toInt()
            additiveLinePaint.strokeWidth = 14f * f + 4f
            canvas.drawLine(sm.summonDropX, sm.summonDropY - 900f, sm.summonDropX, sm.summonDropY, additiveLinePaint)
            strokePaint.color = 0xFFFACC15.toInt()
            strokePaint.strokeWidth = 3f
            canvas.drawCircle(sm.summonDropX, sm.summonDropY, 95f * f, strokePaint)
        } else if (sm.summonActive) {
            entityRenderer.drawHeroClass(
                canvas, sm.summonClass, sm.summonX, sm.summonY,
                sm.summonAngle, 1.0f, 1.0f, 0f, 0.5f, false,
                timeSec, engine.upgrades.performanceMode, alpha = 235
            )
        } else if (sm.summonWarpOutTimer > 0f) {
            val f = sm.summonWarpOutTimer / 0.35f
            additiveLinePaint.color = 0xFF00E5FF.toInt()
            additiveLinePaint.strokeWidth = 18f * f
            canvas.drawLine(sm.summonX, sm.summonY - 900f, sm.summonX, sm.summonY, additiveLinePaint)
        }

        // v8.2 Cinematic Weapons (Plasma Embers, Arc Storm & Pylons, Swarm Missiles)
        for (i in engine.plasmaEmbers.indices) {
            val pe = engine.plasmaEmbers[i]
            if (!pe.active) continue
            val f = (pe.life / pe.maxLife).coerceIn(0f, 1f)
            val sz = pe.size * f
            fillPaint.color = pe.color
            canvas.drawCircle(pe.x, pe.y, sz, fillPaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(pe.x, pe.y, sz * 0.45f, fillPaint)
        }
        for (i in engine.arcPylons.indices) {
            val py = engine.arcPylons[i]
            if (!py.active) continue
            strokePaint.color = py.color
            strokePaint.strokeWidth = 2.6f
            canvas.drawCircle(py.x, py.y, 210f, strokePaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(py.x, py.y, 11f, fillPaint)
        }
        if (engine.arcLightningTimer > 0f && engine.arcLightningVertCount >= 4) {
            additiveLinePaint.color = engine.arcLightningColor
            additiveLinePaint.strokeWidth = 7f
            canvas.drawLines(engine.arcLightningVerts, 0, engine.arcLightningVertCount, additiveLinePaint)
            strokePaint.color = 0xFFF4FAFF.toInt()
            strokePaint.strokeWidth = 2.5f
            canvas.drawLines(engine.arcLightningVerts, 0, engine.arcLightningVertCount, strokePaint)
        }
        for (i in engine.swarmMissiles.indices) {
            val m = engine.swarmMissiles[i]
            if (!m.active) continue
            strokePaint.color = if (m.isEvolved) 0x88FACC15.toInt() else 0x8800E5FF.toInt()
            strokePaint.strokeWidth = 2.5f
            val trailLimit = if (engine.upgrades.performanceMode) 3 else 5
            for (c in 0 until trailLimit) {
                canvas.drawLine(m.contrailX[c], m.contrailY[c], m.contrailX[c + 1], m.contrailY[c + 1], strokePaint)
            }
            fillPaint.color = m.color
            canvas.drawCircle(m.x, m.y, if (m.isEvolved) 7f else 5.5f, fillPaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(m.x, m.y, 2.5f, fillPaint)
        }

        // Hero, Co-op Teammate & Companion Drone (6 Distinct Class Silhouettes + Dash Squash/Stretch)
        val moveRatio = (hypot(engine.playerVx, engine.playerVy) / engine.moveSpeed.coerceAtLeast(1f)).coerceIn(0f, 1f)
        entityRenderer.drawHeroClass(
            canvas,
            engine.playerClass,
            engine.playerX,
            engine.playerY,
            engine.playerAngle,
            engine.squashX,
            engine.squashY,
            engine.cannonRecoil,
            moveRatio,
            engine.playerHitFlash > 0f,
            timeSec,
            engine.upgrades.performanceMode
        )

        // Dynamic Core Shift Aura Ring + Phase Mirror Hex Barrier
        engine.fusionSystem.activeCoreShift?.let { shift ->
            strokePaint.color = Color.argb(150, Color.red(shift.color), Color.green(shift.color), Color.blue(shift.color))
            strokePaint.strokeWidth = 2.6f
            canvas.drawCircle(engine.playerX, engine.playerY, 40f + sin(timeSec * 5f) * 3f, strokePaint)
        }
        if (engine.protocolSystem.phaseMirrorReady) {
            strokePaint.color = 0xFFA855F7.toInt()
            strokePaint.strokeWidth = 2.4f
            canvas.drawCircle(engine.playerX, engine.playerY, 46f, strokePaint)
        }

        // Diegetic Circular Dash Cooldown Arc around player
        val dashFrac = if (engine.dashMaxCooldown > 0f) (1f - engine.dashCooldown / engine.dashMaxCooldown).coerceIn(0f, 1f) else 1f
        if (dashFrac < 0.99f && !engine.dashDisabledByCurse) {
            tempRect.set(engine.playerX - 34f, engine.playerY - 34f, engine.playerX + 34f, engine.playerY + 34f)
            strokePaint.color = 0x4438BDF8
            strokePaint.strokeWidth = 2.5f
            canvas.drawArc(tempRect, -90f, 360f, false, strokePaint)
            strokePaint.color = 0xCC22D3EE.toInt()
            canvas.drawArc(tempRect, -90f, 360f * dashFrac, false, strokePaint)
        }
        if (engine.isCoopActive) {
            if (engine.p2Downed) {
                models.drawTeammateHero(canvas, engine, timeSec)
            } else {
                entityRenderer.drawHeroClass(
                    canvas,
                    engine.p2Class,
                    engine.p2X,
                    engine.p2Y,
                    engine.p2Angle,
                    1f, 1f, 0f, 0.5f, false, timeSec,
                    engine.upgrades.performanceMode,
                    alpha = 215
                )
            }
        }
        if (engine.droneLevel > 0) {
            models.drawCompanionDrone(canvas, engine, timeSec)
        }
        // Shadow Clones (Apex Relic AI Allies)
        for (clone in engine.shadowClones) {
            models.drawAdditiveBloom(canvas, clone.x, clone.y, 44f, 0xFFC084FC.toInt(), 165)
            fillPaint.color = 0xCC7C3AED.toInt()
            drawPolygon(canvas, clone.x, clone.y, 20f, 3, clone.angle, fillPaint)
            strokePaint.color = 0xFFE9D5FF.toInt()
            strokePaint.strokeWidth = 2.2f
            canvas.drawPath(polyPath, strokePaint)
        }

        // Aegis Orbitals / Aegis Bastion Evolution
        val isBastionOrbs = engine.evolvedWeapons.contains(WeaponEvolution.AEGIS_BASTION)
        val bladesLvl = engine.activeWeapons[MysteryWeapon.AEGIS_ORBITALS] ?: 0
        if (bladesLvl > 0 || isBastionOrbs) {
            val count = if (isBastionOrbs) 8 else (2 + bladesLvl)
            val orbitR = if (isBastionOrbs) 132f else 112f
            val bladeCol = if (isBastionOrbs) 0xFFF59E0B.toInt() else 0xFF06B6D4.toInt()
            val bladeFill = if (isBastionOrbs) 0xFFFEF08A.toInt() else 0xFFE0F2FE.toInt()
            for (i in 0 until count) {
                val a = engine.bladeAngle + (2f * PI.toFloat() / count) * i
                val bx = engine.playerX + cos(a) * orbitR
                val by = engine.playerY + sin(a) * orbitR
                models.drawAdditiveBloom(canvas, bx, by, if (isBastionOrbs) 36f else 26f, bladeCol, 215)
                fillPaint.color = bladeFill
                drawPolygon(canvas, bx, by, if (isBastionOrbs) 18f else 14f, if (isBastionOrbs) 4 else 3, a + timeSec * 12f, fillPaint)
            }
        }

        // Friendly Projectiles + Additive Bloom + Ribbon Trails (culled off-screen, 40% alpha for P2/Clones)
        val localOwnerId = if (!engine.isCoopActive || engine.isCoopHost) 1 else 2
        for (p in engine.projectiles) {
            if (p.x < cullL || p.x > cullR || p.y < cullT || p.y > cullB) continue
            val isCloneShot = p.weaponTag == "نسخة الظل"
            val isTeammateShot = (engine.isCoopActive && p.ownerId != localOwnerId) || isCloneShot
            val drawCol = if (isTeammateShot) Color.argb(102, Color.red(p.color), Color.green(p.color), Color.blue(p.color)) else p.color
            val bloomAlpha = if (isTeammateShot) 85 else 215
            if (p.trail.size > 1) {
                var tidx = 0
                val tTotal = p.trail.size
                val r = Color.red(drawCol)
                val g = Color.green(drawCol)
                val b = Color.blue(drawCol)
                val maxA = if (isTeammateShot) 58f else 145f
                for ((tx, ty) in p.trail) {
                    val f = (tidx + 1f) / tTotal
                    fillPaint.color = Color.argb((f * maxA).toInt(), r, g, b)
                    canvas.drawCircle(tx, ty, p.radius * f * 0.85f, fillPaint)
                    tidx++
                }
            }
            models.drawAdditiveBloom(canvas, p.x, p.y, p.radius * 3.1f, drawCol, bloomAlpha)
            fillPaint.color = drawCol
            canvas.drawCircle(p.x, p.y, p.radius, fillPaint)
            if (!isTeammateShot) {
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(p.x, p.y, p.radius * 0.52f, fillPaint)
            }
        }

        // Enemy Bullets ON TOP (Exclusive Bright Red #FF2A4B / Fiery Orange #FF7A00)
        for (b in engine.enemyBullets) {
            if (b.x < cullL || b.x > cullR || b.y < cullT || b.y > cullB) continue
            val eCol = 0xFFFF2A4B.toInt()
            models.drawAdditiveBloom(canvas, b.x, b.y, b.radius * 3.0f, eCol, 225)
            fillPaint.color = eCol
            canvas.drawCircle(b.x, b.y, b.radius, fillPaint)
            fillPaint.color = 0xFFFFF1F2.toInt()
            canvas.drawCircle(b.x, b.y, b.radius * 0.45f, fillPaint)
        }

        // Additive Lightning Arcs
        for (arc in engine.lightningArcs) {
            val alpha = ((arc.life / 0.22f).coerceIn(0f, 1f) * 255).toInt()
            val r = Color.red(arc.color)
            val g = Color.green(arc.color)
            val b = Color.blue(arc.color)
            for (k in 0 until arc.pointCount - 1) {
                val x1 = arc.xs[k]
                val y1 = arc.ys[k]
                val x2 = arc.xs[k + 1]
                val y2 = arc.ys[k + 1]
                val midX = (x1 + x2) * 0.5f + (Random.nextFloat() * 24f - 12f)
                val midY = (y1 + y2) * 0.5f + (Random.nextFloat() * 24f - 12f)
                additiveLinePaint.color = Color.argb((alpha * 0.65f).toInt(), r, g, b)
                additiveLinePaint.strokeWidth = 12f
                canvas.drawLine(x1, y1, midX, midY, additiveLinePaint)
                canvas.drawLine(midX, midY, x2, y2, additiveLinePaint)

                strokePaint.color = Color.argb(alpha, 255, 255, 255)
                strokePaint.strokeWidth = 3.5f
                canvas.drawLine(x1, y1, midX, midY, strokePaint)
                canvas.drawLine(midX, midY, x2, y2, strokePaint)
            }
        }

        // Additive Railgun / Void Laser Beams
        for (beam in engine.railBeams) {
            val frac = (beam.life / 0.28f).coerceIn(0f, 1f)
            if (beam.isVoidLaser) {
                additiveLinePaint.color = Color.argb((frac * 153).toInt(), 168, 85, 247)
                additiveLinePaint.strokeWidth = 56f * frac
                canvas.drawLine(beam.x1, beam.y1, beam.x2, beam.y2, additiveLinePaint)
                strokePaint.color = Color.argb((frac * 153).toInt(), 255, 255, 255)
                strokePaint.strokeWidth = 18f * frac
                canvas.drawLine(beam.x1, beam.y1, beam.x2, beam.y2, strokePaint)
            } else {
                additiveLinePaint.color = Color.argb((frac * 153).toInt(), 6, 182, 212)
                additiveLinePaint.strokeWidth = 26f * frac
                canvas.drawLine(beam.x1, beam.y1, beam.x2, beam.y2, additiveLinePaint)
                strokePaint.color = Color.argb((frac * 153).toInt(), 255, 255, 255)
                strokePaint.strokeWidth = 6.5f * frac
                canvas.drawLine(beam.x1, beam.y1, beam.x2, beam.y2, strokePaint)
            }
        }

        // Additive Particles & Expanding Shockwave Rings (capped at 60% alpha = 153)
        for (pt in engine.particles) {
            if (!pt.isRing && (pt.x < cullL || pt.x > cullR || pt.y < cullT || pt.y > cullB)) continue
            val frac = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            val r = Color.red(pt.color)
            val g = Color.green(pt.color)
            val b = Color.blue(pt.color)
            if (pt.isRing) {
                val curR = pt.size * (1f - frac * 0.85f)
                additiveLinePaint.color = Color.argb((frac * 153).toInt(), r, g, b)
                additiveLinePaint.strokeWidth = 9f * frac + 2f
                canvas.drawCircle(pt.x, pt.y, curR, additiveLinePaint)
            } else {
                models.drawAdditiveBloom(canvas, pt.x, pt.y, pt.size * frac * 2.4f, pt.color, (frac * 145).toInt())
                fillPaint.color = Color.argb((frac * 153).toInt(), 255, 255, 255)
                canvas.drawCircle(pt.x, pt.y, pt.size * frac * 0.65f, fillPaint)
            }
        }

        // TOP Z-ORDER PASS: Enemy Bullets ALWAYS render ON TOP of player weapon VFX
        for (bi in engine.enemyBullets.indices) {
            val eb = engine.enemyBullets[bi]
            if (eb.x < cullL || eb.x > cullR || eb.y < cullT || eb.y > cullB) continue
            fillPaint.color = 0xFFFF2A4B.toInt()
            canvas.drawCircle(eb.x, eb.y, eb.radius + 2.5f, fillPaint)
            fillPaint.color = 0xFFF4FAFF.toInt()
            canvas.drawCircle(eb.x, eb.y, (eb.radius * 0.52f).coerceAtLeast(3f), fillPaint)
        }

        // Directional Hit Arcs around player (0.55s fade)
        for (ai in engine.damageArcs.indices) {
            val arc = engine.damageArcs[ai]
            if (arc.life <= 0f) continue
            val aFrac = (arc.life / 0.55f).coerceIn(0f, 1f)
            val deg = Math.toDegrees(arc.angle.toDouble()).toFloat()
            tempRect.set(engine.playerX - 54f, engine.playerY - 54f, engine.playerX + 54f, engine.playerY + 54f)
            strokePaint.color = Color.argb((aFrac * 245).toInt(), 255, 42, 75)
            strokePaint.strokeWidth = 7f
            canvas.drawArc(tempRect, deg - 24f, 48f, false, strokePaint)
        }

        // Floating Crimson Damage Numbers above player
        for (di in engine.playerDmgTexts.indices) {
            val dt = engine.playerDmgTexts[di]
            if (dt.life <= 0f) continue
            val dFrac = (dt.life / 0.75f).coerceIn(0f, 1f)
            drawShadowedText(canvas, "-${dt.amount}", dt.x, dt.y, 24f, 0xFFFF2A4B.toInt(), (dFrac * 255).toInt())
        }

        // 0.90s KILL_CAM_FREEZE Spotlight & Target Brackets
        if (engine.killCamTimer > 0f) {
            fillPaint.color = 0x73050811
            canvas.drawRect(engine.camX - 1800f, engine.camY - 1800f, engine.camX + 1800f, engine.camY + 1800f, fillPaint)
            val kPulse = 1f + sin(timeSec * 16f) * 0.14f
            val kr = 58f * kPulse
            strokePaint.color = 0xFFFF2A4B.toInt()
            strokePaint.strokeWidth = 4.5f
            canvas.drawCircle(engine.killCamX, engine.killCamY, kr, strokePaint)
            // Target Brackets
            val bOff = kr + 12f
            canvas.drawLine(engine.killCamX - bOff, engine.killCamY - bOff, engine.killCamX - bOff + 18f, engine.killCamY - bOff, strokePaint)
            canvas.drawLine(engine.killCamX - bOff, engine.killCamY - bOff, engine.killCamX - bOff, engine.killCamY - bOff + 18f, strokePaint)
            canvas.drawLine(engine.killCamX + bOff, engine.killCamY + bOff, engine.killCamX + bOff - 18f, engine.killCamY + bOff, strokePaint)
            canvas.drawLine(engine.killCamX + bOff, engine.killCamY + bOff, engine.killCamX + bOff, engine.killCamY + bOff - 18f, strokePaint)
        }

        canvas.restore()

        // Off-Screen Threat Warning Chevrons (>= 0.55s before Sniper/Charger/Boss fires)
        val totalZoom = computeViewportScale(w, h) * engine.cameraZoom
        engine.bossChestSystem.renderOffscreenPointers(canvas, engine.camX, engine.camY, w, h, totalZoom, fillPaint, strokePaint, hudPath)
        val edgeMargin = 44f
        for (ei in engine.enemies.indices) {
            val e = engine.enemies[ei]
            if (e.isDead) continue
            val isThreatTelegraph = ((e.type == EnemyType.LASER_SNIPER || e.type == EnemyType.VOID_RAILGUNNER || e.type == EnemyType.ABYSSAL_VANGUARD) && e.shootCooldown < 0.65f) ||
                e.actionState == 1 ||
                (e.isBoss && e.bossAoeTimer > 0f)
            if (!isThreatTelegraph) continue
            val sx = w * 0.5f + (e.x - engine.camX) * totalZoom
            val sy = h * 0.5f + (e.y - engine.camY) * totalZoom
            if (sx < 0f || sx > w || sy < 0f || sy > h) {
                val ax = sx.coerceIn(edgeMargin, w - edgeMargin)
                val ay = sy.coerceIn(edgeMargin + 70f, h - edgeMargin - 60f)
                val ang = kotlin.math.atan2(e.y - engine.camY, e.x - engine.camX)
                fillPaint.color = 0xFFFF2A4B.toInt()
                drawPolygon(canvas, ax, ay, 17f, 3, ang, fillPaint)
                strokePaint.color = 0xFFF4FAFF.toInt()
                strokePaint.strokeWidth = 2f
                canvas.drawCircle(ax, ay, 21f, strokePaint)
            }
        }

        // 5. Screen-Edge Vignette: Damage Flash, Low-HP (<25%) Pulse, & Overdrive Frame
        val lowHpFrac = if (engine.maxHp > 0f) engine.hp / engine.maxHp else 1f
        if (engine.damageVignetteTimer > 0f) {
            val vFrac = (engine.damageVignetteTimer / 0.38f).coerceIn(0f, 1f)
            strokePaint.color = Color.argb((vFrac * 205).toInt(), 255, 42, 75)
            strokePaint.strokeWidth = 28f * vFrac
            canvas.drawRect(0f, 0f, w, h, strokePaint)

            strokePaint.color = Color.argb((vFrac * 115).toInt(), 6, 182, 212)
            strokePaint.strokeWidth = 10f * vFrac
            canvas.drawRect(8f, 8f, w - 8f, h - 8f, strokePaint)
        } else if (lowHpFrac in 0.001f..0.25f) {
            val pulse = (0.35f + 0.35f * sin(timeSec * 8f)).coerceIn(0.15f, 0.75f)
            strokePaint.color = Color.argb((pulse * 185).toInt(), 255, 42, 75)
            strokePaint.strokeWidth = 22f
            canvas.drawRect(0f, 0f, w, h, strokePaint)
        } else if (engine.isOverdriveActive) {
            val pulse = (115 + sin(timeSec * 14f) * 50).toInt().coerceIn(60, 195)
            additiveLinePaint.color = Color.argb(pulse, 245, 158, 11)
            additiveLinePaint.strokeWidth = 18f
            canvas.drawRect(0f, 0f, w, h, additiveLinePaint)
        }
    }

    private fun drawNebulaAndDust(
        canvas: Canvas,
        biomeIndex: Int,
        camX: Float,
        camY: Float,
        w: Float,
        h: Float,
        timeSec: Float
    ) {
        val nebPaint = when (biomeIndex) {
            1 -> nebulaPaintCrimson
            2 -> nebulaPaintViolet
            else -> nebulaPaintCyan
        }
        nebPaint.alpha = 85
        val spanX = w + 520f
        val spanY = h + 520f
        for (i in 0 until 4) {
            val seedX = (i * 431f) + timeSec * (6f + i * 2f)
            val seedY = (i * 677f) - timeSec * (4f + i)
            val nx = (((seedX - camX * 0.16f) % spanX) + spanX) % spanX - 260f
            val ny = (((seedY - camY * 0.16f) % spanY) + spanY) % spanY - 260f
            val rad = 240f + (i % 2) * 90f
            tempRect.set(nx - rad, ny - rad, nx + rad, ny + rad)
            canvas.drawBitmap(models.atlas.nebulaCloud, null, tempRect, nebPaint)
        }

        // Drifting parallax dust motes (2 depth layers, zero allocations)
        for (i in 0 until 42) {
            val depth = if ((i and 1) == 0) 0.28f else 0.52f
            val driftX = timeSec * (8f + (i % 5) * 3f)
            val driftY = timeSec * (5f + (i % 4) * 2f)
            val sx = ((((i * 293f + driftX - camX * depth) % w) + w) % w)
            val sy = ((((i * 521f + driftY - camY * depth) % h) + h) % h)
            val twinkle = 65 + ((sin(timeSec * 3.5f + i) * 0.5f + 0.5f) * 110f).toInt()
            fillPaint.color = Color.argb(twinkle, 186, 230, 253)
            canvas.drawCircle(sx, sy, if ((i % 5) == 0) 2.3f else 1.4f, fillPaint)
        }
    }

    private fun drawIlluminatedHexGrid(
        canvas: Canvas,
        engine: GameEngine,
        camX: Float,
        camY: Float,
        w: Float,
        h: Float
    ) {
        val chCol = engine.currentChapter.gridColor
        val litR = Color.red(chCol)
        val litG = Color.green(chCol)
        val litB = Color.blue(chCol)
        val baseR = (litR * 0.22f).toInt()
        val baseG = (litG * 0.22f).toInt()
        val baseB = (litB * 0.22f).toInt()

        // Parallax Background Layer 1 (0.40x camera scroll for depth feel)
        val pStep = 140f
        val pOffX = ((-camX * 0.40f) % pStep + pStep) % pStep
        val pOffY = ((-camY * 0.40f) % pStep + pStep) % pStep
        hexGridPaint.color = Color.argb(24, litR, litG, litB)
        hexGridPaint.strokeWidth = 1.2f
        var px = pOffX - pStep
        while (px <= w + pStep) {
            canvas.drawLine(px, 0f, px, h, hexGridPaint)
            px += pStep
        }
        var py = pOffY - pStep
        while (py <= h + pStep) {
            canvas.drawLine(0f, py, w, py, hexGridPaint)
            py += pStep
        }
        hexGridPaint.strokeWidth = 1.5f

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
                var glowBoost = 0f

                // Subtle illumination around Hero
                val pDist = hypot(wx - engine.playerX, wy - engine.playerY)
                if (pDist < 240f) {
                    glowBoost = max(glowBoost, (1f - pDist / 240f) * 0.42f)
                }

                // Shockwave warp & dynamic illumination near explosions / slams
                for (rip in engine.gridRipples) {
                    val rdx = wx - rip.x
                    val rdy = wy - rip.y
                    val dist = hypot(rdx, rdy)
                    val prog = 1f - (rip.life / rip.maxLife).coerceIn(0f, 1f)
                    val waveR = rip.maxRadius * prog
                    val diff = abs(dist - waveR)
                    if (diff < 75f && dist > 1f) {
                        val intensity = (1f - diff / 75f) * (1f - prog)
                        val push = intensity * 16f
                        wx += (rdx / dist) * push
                        wy += (rdy / dist) * push
                        glowBoost = max(glowBoost, intensity * 0.95f)
                    }
                }

                // Illumination along active Railgun / Void Laser beams
                for (beam in engine.railBeams) {
                    val bdx = beam.x2 - beam.x1
                    val bdy = beam.y2 - beam.y1
                    val bLen = max(1f, hypot(bdx, bdy))
                    val ux = bdx / bLen
                    val uy = bdy / bLen
                    val proj = (wx - beam.x1) * ux + (wy - beam.y1) * uy
                    if (proj in 0f..bLen) {
                        val perp = abs((wx - beam.x1) * uy - (wy - beam.y1) * ux)
                        if (perp < 130f) {
                            glowBoost = max(glowBoost, (1f - perp / 130f) * (beam.life / 0.28f) * 0.85f)
                        }
                    }
                }

                val cr = (baseR + (litR - baseR) * glowBoost).toInt().coerceIn(0, 255)
                val cg = (baseG + (litG - baseG) * glowBoost).toInt().coerceIn(0, 255)
                val cb = (baseB + (litB - baseB) * glowBoost).toInt().coerceIn(0, 255)
                hexGridPaint.color = Color.argb((185 + glowBoost * 70f).toInt().coerceIn(0, 255), cr, cg, cb)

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

    fun buildChamferedRect(path: Path, left: Float, top: Float, right: Float, bottom: Float, cut: Float) {
        val c = min(cut, min(right - left, bottom - top) * 0.45f)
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

    fun drawShadowedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        alpha: Int = 255,
        align: Paint.Align = Paint.Align.CENTER
    ) {
        textShadowPaint.textSize = size
        textShadowPaint.textAlign = align
        textShadowPaint.alpha = (alpha * 0.75f).toInt()
        canvas.drawText(text, x + 2f, y + 2.5f, textShadowPaint)

        textPaint.textSize = size
        textPaint.textAlign = align
        textPaint.color = color
        textPaint.alpha = alpha
        canvas.drawText(text, x, y, textPaint)

        textPaint.alpha = 255
        textPaint.textAlign = Paint.Align.CENTER
        textShadowPaint.textAlign = Paint.Align.CENTER
    }

    fun renderJoystick(canvas: Canvas, active: Boolean, baseX: Float, baseY: Float, knobX: Float, knobY: Float, metrics: UiMetrics? = null) {
        if (!active) return
        val outerR = metrics?.joystickOuterRadius ?: 115f
        val knobR = metrics?.joystickKnobRadius ?: 46f
        fillPaint.color = 0x2206B6D4
        canvas.drawCircle(baseX, baseY, outerR, fillPaint)
        strokePaint.color = 0x8806B6D4.toInt()
        strokePaint.strokeWidth = 3.2f
        canvas.drawCircle(baseX, baseY, outerR, strokePaint)

        models.drawAdditiveBloom(canvas, knobX, knobY, knobR * 1.35f, 0xFF06B6D4.toInt(), 150)
        fillPaint.color = 0xCC06B6D4.toInt()
        canvas.drawCircle(knobX, knobY, knobR, fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawCircle(knobX, knobY, knobR * 0.42f, fillPaint)
    }

    fun renderDashButton(canvas: Canvas, engine: GameEngine, w: Float, h: Float, metrics: UiMetrics? = null) {
        val btnSize = metrics?.combatBtnSize ?: 136f
        val gap = metrics?.combatBtnGap ?: 24f
        val r = btnSize * 0.5f
        val cx = w - r - gap
        val cy = h - r - gap - 28f
        val isClient = engine.isCoopActive && !engine.isCoopHost
        val cdRatio = if (isClient) engine.clientP2DashRatio else (engine.dashCooldown / engine.dashMaxCooldown.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
        val ready = cdRatio <= 0.01f
        val skinCol = if (isClient) engine.p2Skin.primaryColor else engine.playerSkin.primaryColor

        if (ready) {
            models.drawAdditiveBloom(canvas, cx, cy, r * 1.35f, skinCol, 150)
        }
        fillPaint.color = if (ready) 0xDD0891B2.toInt() else 0xBB0F172A.toInt()
        canvas.drawCircle(cx, cy, r, fillPaint)

        strokePaint.color = if (ready) 0xFFE0F2FE.toInt() else 0xFF475569.toInt()
        strokePaint.strokeWidth = 3.2f
        canvas.drawCircle(cx, cy, r, strokePaint)

        if (!ready) {
            val prog = 1f - cdRatio
            tempRect.set(cx - r, cy - r, cx + r, cy + r)
            strokePaint.color = 0xFF06B6D4.toInt()
            strokePaint.strokeWidth = 5.5f
            canvas.drawArc(tempRect, -90f, 360f * prog, false, strokePaint)
        }

        drawShadowedText(
            canvas,
            if (ready) "اندفاع" else "${(cdRatio * 100f).toInt()}%",
            cx,
            cy + 8f,
            metrics?.primaryBtnTextPx ?: 26f,
            Color.WHITE
        )
    }

    fun renderUltimateButton(canvas: Canvas, engine: GameEngine, w: Float, h: Float, metrics: UiMetrics? = null) {
        val isClient = engine.isCoopActive && !engine.isCoopHost
        if (isClient) {
            if (engine.clientP2UltRatio < 0f) return
        } else if (engine.ultimateLevel <= 0) return
        val btnSize = metrics?.combatBtnSize ?: 136f
        val gap = metrics?.combatBtnGap ?: 24f
        val r = btnSize * 0.46f
        val cx = w - btnSize * 1.5f - gap * 2f
        val cy = h - r - gap - 22f
        val cdRatio = if (isClient) engine.clientP2UltRatio else (engine.ultimateCooldown / engine.ultimateMaxCooldown.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val ready = cdRatio <= 0.01f

        if (ready) {
            models.drawAdditiveBloom(canvas, cx, cy, r * 1.35f, 0xFFF59E0B.toInt(), 150)
        }
        fillPaint.color = if (ready) 0xDDD97706.toInt() else 0xBB0F172A.toInt()
        canvas.drawCircle(cx, cy, r, fillPaint)

        strokePaint.color = if (ready) 0xFFFEF08A.toInt() else 0xFF475569.toInt()
        strokePaint.strokeWidth = 3.2f
        canvas.drawCircle(cx, cy, r, strokePaint)

        if (!ready) {
            val prog = 1f - cdRatio
            tempRect.set(cx - r, cy - r, cx + r, cy + r)
            strokePaint.color = 0xFFF59E0B.toInt()
            strokePaint.strokeWidth = 5f
            canvas.drawArc(tempRect, -90f, 360f * prog, false, strokePaint)
        }

        drawShadowedText(
            canvas,
            if (ready) "ألتيمت" else "${(cdRatio * 100f).toInt()}%",
            cx,
            cy + 7f,
            metrics?.minTextPx ?: 24f,
            Color.WHITE
        )
    }

    fun renderSupportButton(canvas: Canvas, engine: GameEngine, w: Float, h: Float, density: Float = 2f, metrics: UiMetrics? = null) {
        val sm = engine.supportManager
        val sup = sm.equippedSupport
        val btnSize = metrics?.combatBtnSize ?: 136f
        val gap = metrics?.combatBtnGap ?: 24f
        val r = btnSize * 0.46f
        val cx = w - btnSize * 0.5f - gap
        val cy = h - btnSize * 1.5f - gap * 2f - 28f
        val cd = sm.currentCooldownRemaining()
        val maxCd = sm.currentCooldownMax().coerceAtLeast(1f)
        val cdRatio = (cd / maxCd).coerceIn(0f, 1f)
        val ready = cdRatio <= 0.01f

        if (ready) {
            models.drawAdditiveBloom(canvas, cx, cy, r * 1.35f, sup.accentColor, 150)
        }
        fillPaint.color = if (ready) 0xDD0F172A.toInt() else 0xAA0B0F1A.toInt()
        canvas.drawCircle(cx, cy, r, fillPaint)
        strokePaint.color = if (ready) sup.accentColor else 0xFF475569.toInt()
        strokePaint.strokeWidth = 3f
        canvas.drawCircle(cx, cy, r, strokePaint)

        if (!ready) {
            tempRect.set(cx - r, cy - r, cx + r, cy + r)
            strokePaint.color = sup.accentColor
            strokePaint.strokeWidth = 4.5f
            canvas.drawArc(tempRect, -90f, 360f * (1f - cdRatio), false, strokePaint)
        }
        val label = if (ready) sup.nameAr.take(6) else "${cd.toInt()}ث"
        val txtSz = max(metrics?.minTextPx ?: 26f, 26f)
        drawShadowedText(canvas, label, cx, cy + txtSz * 0.32f, txtSz, if (ready) sup.accentColor else 0xFF94A3B8.toInt())
    }

    fun renderHud(
        canvas: Canvas,
        engine: GameEngine,
        w: Float,
        safeTop: Float,
        audio: ProceduralAudio,
        metrics: UiMetrics? = null
    ) {
        val minTxt = max(metrics?.minTextPx ?: 26f, 26f)
        // Luminous XP bar across top edge
        val isClient = engine.isCoopActive && !engine.isCoopHost
        val xpFrac = if (isClient) engine.clientXpRatio else (engine.xp.toFloat() / engine.xpToNext.coerceAtLeast(1)).coerceIn(0f, 1f)
        fillPaint.color = 0xDD0F172A.toInt()
        canvas.drawRect(0f, 0f, w, safeTop + 10f, fillPaint)
        fillPaint.color = 0xFF10B981.toInt()
        canvas.drawRect(0f, 0f, w * xpFrac, safeTop + 10f, fillPaint)
        fillPaint.color = 0xAA6EE7B7.toInt()
        canvas.drawRect(0f, safeTop + 7f, w * xpFrac, safeTop + 10f, fillPaint)

        val topY = safeTop + 26f

        if (engine.isPvpMode && engine.pvpBoss.active) {
            val pvc = engine.pvpBoss
            val barW = min(280f, w * 0.34f)
            // Hunter HP (Right)
            val hFrac = (engine.hp / engine.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            fillPaint.color = 0xDD0F172A.toInt()
            canvas.drawRect(w - barW - 22f, topY, w - 22f, topY + 22f, fillPaint)
            fillPaint.color = 0xFF10B981.toInt()
            canvas.drawRect(w - barW - 22f, topY, w - barW - 22f + barW * hFrac, topY + 22f, fillPaint)
            drawShadowedText(canvas, "الصياد: ${engine.hp.toInt()}", w - barW * 0.5f - 22f, topY + 20f, minTxt, Color.WHITE)

            // Boss HP + Energy (Left)
            val bFrac = (pvc.bossHp / pvc.bossMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            fillPaint.color = 0xDD0F172A.toInt()
            canvas.drawRect(22f, topY, 22f + barW, topY + 26f, fillPaint)
            fillPaint.color = 0xFFFF2A4B.toInt()
            canvas.drawRect(22f, topY, 22f + barW * bFrac, topY + 26f, fillPaint)
            drawShadowedText(canvas, "${pvc.bossArchetype.nameAr}: ${pvc.bossHp.toInt()}", 22f + barW * 0.5f, topY + 20f, minTxt, Color.WHITE)

            val eFrac = (pvc.bossEnergy / pvc.bossMaxEnergy).coerceIn(0f, 1f)
            fillPaint.color = 0xDD0F172A.toInt()
            canvas.drawRect(22f, topY + 32f, 22f + barW, topY + 42f, fillPaint)
            fillPaint.color = 0xFFFACC15.toInt()
            canvas.drawRect(22f, topY + 32f, 22f + barW * eFrac, topY + 42f, fillPaint)
            drawShadowedText(canvas, "%.1fث".format(java.util.Locale.US, pvc.matchElapsed), w * 0.5f, topY + 22f, max(minTxt, 26f), 0xFFE2E8F0.toInt())
        }

        if (engine.isBossRushRun && engine.bossRush.active) {
            val br = engine.bossRush
            val split = br.liveSplitDelta()
            val timeStr = "%.2fث".format(java.util.Locale.US, br.trialElapsed)
            drawShadowedText(canvas, timeStr, w * 0.5f, topY + 22f, 22f, Color.WHITE)
            if (split != null) {
                val sign = if (split <= 0f) "" else "+"
                val col = if (split <= 0f) 0xFF10B981.toInt() else 0xFFF59E0B.toInt()
                drawShadowedText(canvas, "$sign%.2fث".format(java.util.Locale.US, split), w * 0.5f, topY + 46f, 17f, col)
            }
        }

        // Chamfered Sci-Fi Hero HP Bar with Delayed White Catch-Up Indicator
        val myHp = if (isClient) engine.p2Hp else engine.hp
        val myMaxHp = if (isClient) engine.p2MaxHp else engine.maxHp
        val hpBarW = min(314f, w * 0.35f)
        val hpBarH = 28f
        val hpLeft = w - hpBarW - 22f
        buildChamferedRect(hudPath, hpLeft, topY, hpLeft + hpBarW, topY + hpBarH, 8f)
        fillPaint.color = 0xDD0F172A.toInt()
        canvas.drawPath(hudPath, fillPaint)

        val catchupFrac = if (isClient) (myHp / myMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f) else (engine.playerDisplayHp / myMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        if (catchupFrac > 0.01f) {
            buildChamferedRect(hudPath, hpLeft, topY, hpLeft + hpBarW * catchupFrac, topY + hpBarH, 8f)
            fillPaint.color = Color.WHITE
            canvas.drawPath(hudPath, fillPaint)
        }

        val hpFrac = (myHp / myMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        if (hpFrac > 0.01f) {
            buildChamferedRect(hudPath, hpLeft, topY, hpLeft + hpBarW * hpFrac, topY + hpBarH, 8f)
            fillPaint.color = if (hpFrac > 0.35f) 0xFF10B981.toInt() else 0xFFEF4444.toInt()
            canvas.drawPath(hudPath, fillPaint)
        }

        buildChamferedRect(hudPath, hpLeft, topY, hpLeft + hpBarW, topY + hpBarH, 8f)
        strokePaint.color = 0x8838BDF8.toInt()
        strokePaint.strokeWidth = 2f
        canvas.drawPath(hudPath, strokePaint)

        val hpInt = myHp.toInt()
        val maxHpInt = myMaxHp.toInt()
        if (hpInt != cachedHpVal || maxHpInt != cachedMaxHpVal) {
            cachedHpVal = hpInt
            cachedMaxHpVal = maxHpInt
            cachedHpStr = "$hpInt / $maxHpInt"
        }
        drawShadowedText(canvas, cachedHpStr, hpLeft + hpBarW * 0.5f, topY + 22f, minTxt, Color.WHITE)

        if (engine.comboCount >= 2) {
            if (engine.comboCount != cachedComboVal) {
                cachedComboVal = engine.comboCount
                cachedComboStr = "كومبو x${engine.comboCount}"
            }
            drawShadowedText(canvas, cachedComboStr, hpLeft + hpBarW * 0.5f, topY + 56f, max(minTxt, 26f), 0xFFFACC15.toInt())
        }

        // Wave & Level badge (center) with Boss Phase lock indicator
        val bState = if (engine.isBossPhaseActive) 1 else if (engine.bossVictoryRestTimer > 0f) 2 else 0
        if (engine.wave != cachedWaveVal || engine.level != cachedLvlVal || bState != cachedBossState) {
            cachedWaveVal = engine.wave
            cachedLvlVal = engine.level
            cachedBossState = bState
            cachedWaveStr = when (bState) {
                1 -> "مرحلة الزعيم • الموجة ${engine.wave}"
                2 -> "استراحة النصر • م${engine.level}"
                else -> "الموجة ${engine.wave} • م${engine.level}"
            }
        }
        val waveTitleCol = when (bState) {
            1 -> 0xFFFCA5A5.toInt()
            2 -> 0xFF6EE7B7.toInt()
            else -> 0xFFE2E8F0.toInt()
        }
        drawShadowedText(canvas, cachedWaveStr, w * 0.5f, topY + 24f, max(minTxt, 26f), waveTitleCol)
        if (engine.runGold != cachedGoldVal || engine.kills != cachedKillsVal || engine.nextBossKillMilestone != cachedMileVal || bState != 0) {
            cachedGoldVal = engine.runGold
            cachedKillsVal = engine.kills
            cachedMileVal = engine.nextBossKillMilestone
            cachedMilestoneStr = if (engine.isBossPhaseActive) {
                "ذهب ${engine.runGold}  •  قتلى ${engine.kills}"
            } else {
                "ذهب ${engine.runGold}  •  ${engine.kills} / ${engine.nextBossKillMilestone}"
            }
        }
        drawShadowedText(canvas, cachedMilestoneStr, w * 0.5f, topY + 56f, minTxt, 0xFFF59E0B.toInt())
        val wepCnt = engine.activeCatalogWeaponCount().coerceAtMost(5)
        val sklCnt = engine.skillExecutionEngine.equippedCount
        val shift = engine.fusionSystem.dominantAffinity
        drawShadowedText(canvas, "أسلحة $wepCnt/5 • مهارات $sklCnt/6 • ${shift.nameAr}", w * 0.5f, topY + 86f, minTxt * 0.88f, shift.color)

        // Chamfered Control Pills on top-left (<= 3 buttons, >= 50dp via UiMetrics, Zero-Emoji Vector Icons)
        val btnSize = max(100f, metrics?.hudBtnHeight ?: 100f)
        val btnGap = 10f
        val startX = 16f
        val iconSz = btnSize * 0.44f
        drawHudPill(canvas, startX, topY, btnSize, btnSize, "||", 0xDD0F172A.toInt())
        val muteX = startX + btnSize + btnGap
        drawHudPill(canvas, muteX, topY, btnSize, btnSize, "", 0xDD0F172A.toInt())
        VectorIconRenderer.drawIcon(canvas, if (audio.isMuted) VectorIconKind.AUDIO_OFF else VectorIconKind.AUDIO_ON, muteX + btnSize * 0.5f, topY + btnSize * 0.5f, iconSz, 0xFF00E5FF.toInt(), fillPaint, strokePaint, hudPath)
        val musicX = startX + (btnSize + btnGap) * 2f
        drawHudPill(canvas, musicX, topY, btnSize, btnSize, "", 0xDD0F172A.toInt())
        VectorIconRenderer.drawIcon(canvas, if (audio.isMusicEnabled) VectorIconKind.MUSIC_ON else VectorIconKind.MUSIC_OFF, musicX + btnSize * 0.5f, topY + btnSize * 0.5f, iconSz, 0xFF00E5FF.toInt(), fillPaint, strokePaint, hudPath)

        // Player Procedural Hero PFP Frame (top-right next to HP bar)
        val myCls = if (isClient) engine.p2Class else engine.playerClass
        val pfpBmp = spriteCache.getHeroPortrait(myCls)
        val pfpSize = 48f
        val pfpCx = w - 22f - pfpSize * 0.5f
        val pfpCy = topY + 56f
        tempRect.set(pfpCx - pfpSize * 0.5f, pfpCy - pfpSize * 0.5f, pfpCx + pfpSize * 0.5f, pfpCy + pfpSize * 0.5f)
        canvas.drawBitmap(pfpBmp, null, tempRect, bitmapPaint)

        // Interactive Mini-Radar
        renderMiniRadar(canvas, engine, 64f, topY + 106f, 42f)

        // Boss Health Bar + Procedural Boss PFP (shown ONLY during BOSS_PHASE)
        val boss = if (engine.isBossPhaseActive) engine.enemies.firstOrNull { it.isBoss } else null
        if (boss != null) {
            val bw = w * 0.66f
            val bx = (w - bw) * 0.5f
            val by = topY + 86f
            boss.bossArchetype?.let { arch ->
                val bPfp = spriteCache.getBossPortrait(arch)
                tempRect.set(bx - 42f, by - 6f, bx - 2f, by + 34f)
                canvas.drawBitmap(bPfp, null, tempRect, bitmapPaint)
            }
            buildChamferedRect(hudPath, bx, by, bx + bw, by + 28f, 9f)
            fillPaint.color = 0xEE0F172A.toInt()
            canvas.drawPath(hudPath, fillPaint)

            val catchFrac = (boss.displayHp / boss.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            if (catchFrac > 0.01f) {
                buildChamferedRect(hudPath, bx, by, bx + bw * catchFrac, by + 28f, 9f)
                fillPaint.color = Color.WHITE
                canvas.drawPath(hudPath, fillPaint)
            }

            val bFrac = (boss.hp / boss.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            if (bFrac > 0.01f) {
                buildChamferedRect(hudPath, bx, by, bx + bw * bFrac, by + 28f, 9f)
                fillPaint.color = if (boss.enraged) 0xFFEF4444.toInt() else boss.type.color
                canvas.drawPath(hudPath, fillPaint)
            }

            buildChamferedRect(hudPath, bx, by, bx + bw, by + 28f, 9f)
            strokePaint.color = if (boss.enraged) 0xFFFCA5A5.toInt() else 0xFFC084FC.toInt()
            strokePaint.strokeWidth = 2.5f
            canvas.drawPath(hudPath, strokePaint)

            val bossLabel = boss.bossArchetype?.nameAr
                ?: if (boss.type == EnemyType.MEGA_BOSS) "الزعيم الأعظم" else "زعيم فرعي"
            val phaseLabel = if (boss.enraged) "$bossLabel • المرحلة 2 (غضب!)" else "$bossLabel • المرحلة 1"
            drawShadowedText(canvas, phaseLabel, w * 0.5f, by + 21f, 20f, Color.WHITE)
        }

        // Co-op Connection Badge, Off-Screen Teammate Arrow & Host Pause Notice
        if (engine.isCoopActive) {
            val healthy = engine.coopManager?.isConnectionHealthy == true
            val connText = if (healthy) "متصل" else "إعادة الاتصال..."
            val connCol = if (healthy) 0xFF10B981.toInt() else 0xFFEF4444.toInt()
            drawHudPill(canvas, w * 0.5f - 85f, topY + 66f, 170f, 30f, connText, 0xDD0F172A.toInt())
            strokePaint.color = connCol
            strokePaint.strokeWidth = 2f
            tempRect.set(w * 0.5f - 85f, topY + 66f, w * 0.5f + 85f, topY + 96f)
            canvas.drawRoundRect(tempRect, 8f, 8f, strokePaint)

            // Off-screen teammate arrow indicator
            val h = engine.viewHeight.coerceAtLeast(1f)
            val mateX = if (engine.isCoopHost) engine.p2X else engine.playerX
            val mateY = if (engine.isCoopHost) engine.p2Y else engine.playerY
            val mateDowned = if (engine.isCoopHost) engine.p2Downed else engine.p1Downed
            val mateLabel = if (engine.isCoopHost) "م2" else "م1"
            val sx = w * 0.5f + (mateX - engine.camX)
            val sy = h * 0.5f + (mateY - engine.camY)
            val margin = 52f
            if (sx < margin || sx > w - margin || sy < margin || sy > h - margin) {
                val ax = sx.coerceIn(margin, w - margin)
                val ay = sy.coerceIn(topY + 110f, h - margin)
                val angle = kotlin.math.atan2(mateY - engine.camY, mateX - engine.camX)
                val arrowCol = if (mateDowned) 0xFFEF4444.toInt() else if (engine.isCoopHost) 0xFF10B981.toInt() else 0xFF06B6D4.toInt()
                fillPaint.color = arrowCol
                drawPolygon(canvas, ax, ay, 18f, 3, angle, fillPaint)
                drawShadowedText(canvas, if (mateDowned) "! $mateLabel" else mateLabel, ax, ay + 30f, 17f, arrowCol)
            }

            if (!engine.isCoopHost && engine.coopPausedByHost && engine.coopModalType == 0) {
                drawShadowedText(canvas, "المضيف يختار ترقية...", w * 0.5f, h * 0.24f, 26f, 0xFFFACC15.toInt())
            } else if (engine.coopModalType != 0 && ((engine.isCoopHost && engine.coopP1Picked && !engine.coopP2Picked) || (!engine.isCoopHost && engine.coopP2Picked && !engine.coopP1Picked))) {
                drawShadowedText(canvas, "في انتظار اختيار الشريك...", w * 0.5f, h * 0.12f, 24f, 0xFFFACC15.toInt())
            }

            // Live Teammate Status Card with Teammate Procedural PFP
            val mateCls = if (engine.isCoopHost) engine.p2Class else engine.playerClass
            val mateHp = if (engine.isCoopHost) engine.p2Hp else engine.hp
            val mateMaxHp = if (engine.isCoopHost) engine.p2MaxHp else engine.maxHp
            val mateFrac = (mateHp / mateMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val cardW = min(250f, w * 0.29f)
            val cardL = w - cardW - 22f
            val cardT = topY + 86f
            buildChamferedRect(hudPath, cardL, cardT, cardL + cardW, cardT + 56f, 8f)
            fillPaint.color = 0xCC0B1222.toInt()
            canvas.drawPath(hudPath, fillPaint)
            strokePaint.color = if (mateDowned) 0xFFEF4444.toInt() else mateCls.accentColor
            strokePaint.strokeWidth = 2f
            canvas.drawPath(hudPath, strokePaint)

            val matePfp = spriteCache.getHeroPortrait(mateCls)
            tempRect.set(cardL - 44f, cardT + 6f, cardL - 2f, cardT + 48f)
            canvas.drawBitmap(matePfp, null, tempRect, bitmapPaint)

            val mateTitle = if (mateDowned) "ساقط • ${mateCls.nameAr}" else "${mateCls.nameAr} • م${engine.level}"
            drawShadowedText(canvas, mateTitle, cardL + cardW * 0.5f, cardT + 20f, 15f, if (mateDowned) 0xFFEF4444.toInt() else mateCls.accentColor)
            fillPaint.color = 0xFF1E293B.toInt()
            canvas.drawRect(cardL + 10f, cardT + 28f, cardL + cardW - 10f, cardT + 36f, fillPaint)
            fillPaint.color = if (mateDowned) 0xFFEF4444.toInt() else 0xFF10B981.toInt()
            canvas.drawRect(cardL + 10f, cardT + 28f, cardL + 10f + (cardW - 20f) * mateFrac, cardT + 36f, fillPaint)

            val buildCount = if (engine.isCoopHost) engine.p2ActiveWeapons.size else engine.clientP1BuildTags.size
            drawShadowedText(canvas, "أسلحة الشريك: $buildCount", cardL + cardW * 0.5f, cardT + 51f, 13f, 0xFFCBD5E1.toInt())
        }

        // Top-Bar Notification Ticker (sleek, compact, never blocks center sightlines)
        var tickerY = topY + 102f
        for (tk in engine.tickerQueue) {
            if (!tk.active || tk.life <= 0f) continue
            val tAlpha = (min(1f, tk.life * 2.0f) * 235).toInt()
            buildChamferedRect(hudPath, w * 0.16f, tickerY, w * 0.84f, tickerY + 34f, 10f)
            fillPaint.color = Color.argb((tAlpha * 0.82f).toInt(), 11, 15, 26)
            canvas.drawPath(hudPath, fillPaint)
            strokePaint.color = tk.color
            strokePaint.alpha = tAlpha
            strokePaint.strokeWidth = 1.8f
            canvas.drawPath(hudPath, strokePaint)
            strokePaint.alpha = 255
            drawShadowedText(canvas, tk.text, w * 0.5f, tickerY + 23f, 16f, tk.color, tAlpha)
            tickerY += 38f
        }

        // Center Screen: ONLY Chapter/Era Transition (2.0s) & Boss Entrance (1.3s)
        if (engine.bannerTimer > 0f && engine.bannerText != null && engine.bossIntroTimer <= 0f) {
            val alpha = (min(1f, engine.bannerTimer * 1.4f) * 240).toInt()
            val by = topY + 136f
            buildChamferedRect(hudPath, w * 0.14f, by, w * 0.86f, by + 90f, 16f)
            fillPaint.color = Color.argb((alpha * 0.88f).toInt(), 9, 13, 24)
            canvas.drawPath(hudPath, fillPaint)

            strokePaint.color = engine.bannerColor
            strokePaint.alpha = alpha
            strokePaint.strokeWidth = 3f
            canvas.drawPath(hudPath, strokePaint)
            strokePaint.alpha = 255

            drawShadowedText(canvas, engine.bannerText!!, w * 0.5f, by + 40f, 32f, engine.bannerColor, alpha)
            engine.bannerSubText?.let { sub ->
                drawShadowedText(canvas, sub, w * 0.5f, by + 73f, 22f, Color.WHITE, alpha)
            }
        }

        // Achievement Trophy Toast Popup
        if (engine.achToastTimer > 0f && engine.achToastTitle != null) {
            val aAlpha = (min(1f, engine.achToastTimer * 1.5f) * 245).toInt()
            val ty = topY + 236f
            buildChamferedRect(hudPath, w * 0.16f, ty, w * 0.84f, ty + 62f, 14f)
            fillPaint.color = Color.argb((aAlpha * 0.92f).toInt(), 15, 23, 42)
            canvas.drawPath(hudPath, fillPaint)
            strokePaint.color = 0xFFFACC15.toInt()
            strokePaint.alpha = aAlpha
            strokePaint.strokeWidth = 3f
            canvas.drawPath(hudPath, strokePaint)
            strokePaint.alpha = 255
            drawShadowedText(canvas, engine.achToastTitle!!, w * 0.5f, ty + 40f, 22f, 0xFFFEF08A.toInt(), aAlpha)
        }

        // 1.3s Cinematic Boss Entrance Vignette & Centered Banner
        if (engine.bossIntroTimer > 0f) {
            val screenH = canvas.height.toFloat()
            val fade = min(1f, engine.bossIntroTimer * 2.5f)
            val vigAlpha = (fade * 140).toInt()
            fillPaint.color = Color.argb(vigAlpha, 3, 5, 12)
            canvas.drawRect(0f, 0f, w, screenH * 0.22f, fillPaint)
            canvas.drawRect(0f, screenH * 0.78f, w, screenH, fillPaint)

            val cy = screenH * 0.42f
            buildChamferedRect(hudPath, w * 0.08f, cy - 86f, w * 0.92f, cy + 86f, 22f)
            fillPaint.color = Color.argb((fade * 235).toInt(), 9, 13, 24)
            canvas.drawPath(hudPath, fillPaint)
            strokePaint.color = engine.bossIntroColor
            strokePaint.alpha = (fade * 255).toInt()
            strokePaint.strokeWidth = 4f
            canvas.drawPath(hudPath, strokePaint)
            strokePaint.alpha = 255

            val txtAlpha = (fade * 255).toInt()
            drawShadowedText(canvas, engine.bossIntroEraText, w * 0.5f, cy - 42f, 22f, 0xFFFACC15.toInt(), txtAlpha)
            drawShadowedText(canvas, engine.bossIntroName, w * 0.5f, cy + 6f, 40f, engine.bossIntroColor, txtAlpha)
            drawShadowedText(canvas, engine.bossIntroTitle, w * 0.5f, cy + 52f, 22f, Color.WHITE, txtAlpha)
        }
    }

    private fun drawHudPill(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, label: String, bg: Int) {
        buildChamferedRect(hudPath, x, y, x + w, y + h, 10f)
        fillPaint.color = bg
        canvas.drawPath(hudPath, fillPaint)
        strokePaint.color = 0x6638BDF8
        strokePaint.strokeWidth = 2f
        canvas.drawPath(hudPath, strokePaint)

        drawShadowedText(canvas, label, x + w * 0.5f, y + h * 0.66f, 22f, Color.WHITE)
    }

    private fun renderMiniRadar(canvas: Canvas, engine: GameEngine, cx: Float, cy: Float, r: Float) {
        fillPaint.color = 0xBB090D16.toInt()
        canvas.drawCircle(cx, cy, r, fillPaint)
        strokePaint.color = 0x7706B6D4
        strokePaint.strokeWidth = 2f
        canvas.drawCircle(cx, cy, r, strokePaint)
        strokePaint.color = 0x2806B6D4
        canvas.drawCircle(cx, cy, r * 0.5f, strokePaint)

        fillPaint.color = 0xFF06B6D4.toInt()
        canvas.drawCircle(cx, cy, 3.5f, fillPaint)

        val scale = r / 1200f
        for (e in engine.enemies) {
            if (e.type != EnemyType.MINI_BOSS && e.type != EnemyType.MEGA_BOSS && e.type != EnemyType.TREASURE_DRONE && !e.isElite) continue
            val dx = (e.x - engine.playerX) * scale
            val dy = (e.y - engine.playerY) * scale
            val d = hypot(dx, dy)
            val px = if (d > r - 5f) cx + (dx / d) * (r - 5f) else cx + dx
            val py = if (d > r - 5f) cy + (dy / d) * (r - 5f) else cy + dy
            fillPaint.color = if (e.type == EnemyType.TREASURE_DRONE || e.isElite) 0xFFFACC15.toInt() else 0xFFEF4444.toInt()
            canvas.drawCircle(px, py, 4f, fillPaint)
        }

        for (prop in engine.arenaProps) {
            val dx = (prop.x - engine.playerX) * scale
            val dy = (prop.y - engine.playerY) * scale
            val d = hypot(dx, dy)
            val px = if (d > r - 5f) cx + (dx / d) * (r - 5f) else cx + dx
            val py = if (d > r - 5f) cy + (dy / d) * (r - 5f) else cy + dy
            fillPaint.color = 0xFF38BDF8.toInt()
            canvas.drawCircle(px, py, 3f, fillPaint)
        }
    }
}
