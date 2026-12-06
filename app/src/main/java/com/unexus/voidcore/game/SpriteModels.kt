package com.unexus.voidcore.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * AAA Studio Multi-Part Articulated Sprite & Animation Renderer (v5.0).
 * Combines 4x supersampled SpriteAtlas bitmaps with procedural limb/wing/turret motion,
 * warp-in portals, additive bloom, and damage-state overlays. Zero per-frame allocations.
 */
class SpriteModels(val atlas: SpriteAtlas = SpriteAtlas()) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x72000000
    }
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val whiteFlashPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = LightingColorFilter(0x000000, 0xFFFFFF)
    }
    private val frostTintPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = LightingColorFilter(0x7DD3FC, 0x0A2540)
    }
    private val enragedTintPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = LightingColorFilter(0xFCA5A5, 0x550808)
    }
    private val additivePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val telegraphFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val telegraphStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
    }

    private val pathA = Path()
    private val pathB = Path()
    private val rectA = RectF()

    fun drawAdditiveBloom(canvas: Canvas, x: Float, y: Float, radius: Float, color: Int, alpha: Int = 220) {
        val glow = atlas.getAdditiveGlow(color)
        additivePaint.alpha = alpha.coerceIn(0, 255)
        rectA.set(x - radius, y - radius, x + radius, y + radius)
        canvas.drawBitmap(glow, null, rectA, additivePaint)
        additivePaint.alpha = 255
    }

    fun drawHero(canvas: Canvas, engine: GameEngine, timeSec: Float) {
        val x = engine.playerX
        val y = engine.playerY
        val speedMag = hypot(engine.playerVx, engine.playerVy)
        val moveRatio = (speedMag / engine.moveSpeed.coerceAtLeast(1f)).coerceIn(0f, 1.5f)
        val isGold = engine.isOverdriveActive
        val accent = if (isGold) 0xFFF59E0B.toInt() else engine.playerSkin.primaryColor
        val flash = engine.playerHitFlash > 0f

        // Ground contact AO drop-shadow
        rectA.set(x - 28f, y - 10f, x + 28f, y + 30f)
        canvas.drawOval(rectA, shadowPaint)

        // Additive reactor under-glow
        drawAdditiveBloom(canvas, x, y, if (isGold) 74f else 56f, accent, if (isGold) 235 else 175)

        if (isGold) {
            stroke.color = 0xCCFEF08A.toInt()
            stroke.strokeWidth = 3.5f
            canvas.drawCircle(x, y, 44f + sin(timeSec * 15f) * 3.5f, stroke)
        }
        if (engine.shieldActive) {
            drawAdditiveBloom(canvas, x, y, 52f, 0xFF38BDF8.toInt(), 130)
            stroke.color = 0xDD7DD3FC.toInt()
            stroke.strokeWidth = 3.5f
            canvas.drawCircle(x, y, engine.playerRadius + 13f + sin(timeSec * 10f) * 1.5f, stroke)
        }
        if (engine.isCoopActive) {
            stroke.color = 0xAA06B6D4.toInt()
            stroke.strokeWidth = 2.8f
            canvas.drawCircle(x, y, 36f, stroke)
            if (engine.p1Downed) {
                stroke.color = 0xAAEF4444.toInt()
                stroke.strokeWidth = 4f
                canvas.drawCircle(x, y, 82f, stroke)
                if (engine.p1ReviveProgress > 0f) {
                    rectA.set(x - 82f, y - 82f, x + 82f, y + 82f)
                    stroke.color = 0xFF06B6D4.toInt()
                    stroke.strokeWidth = 6f
                    canvas.drawArc(rectA, -90f, 360f * (engine.p1ReviveProgress / 3.0f).coerceIn(0f, 1f), false, stroke)
                }
            }
        }

        val activePaint = if (flash) whiteFlashPaint else bmpPaint

        // Layer 1 & 2 & 3: Thruster Flames + Banking Wings + Shaded Hull
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(Math.toDegrees(engine.playerAngle.toDouble()).toFloat())
        canvas.scale(engine.squashX, engine.squashY)

        // Animated twin thruster plumes (additive)
        val flameLen = 22f + moveRatio * 34f + sin(timeSec * 52f) * 5f
        for (nozzle in -1..1 step 2) {
            val ny = nozzle * 7.5f
            rectA.set(-14f - flameLen, ny - 9f, -10f, ny + 9f)
            additivePaint.alpha = 235
            canvas.drawBitmap(atlas.thrusterPlume, null, rectA, additivePaint)
        }
        additivePaint.alpha = 255

        // Independent Banking Wings Layer (rolls laterally & compresses slightly on turns)
        val bank = engine.bankAmount
        val wingBmp = when (engine.playerClass) {
            HeroClass.PHANTOM_STRIKER -> atlas.phantomWings
            HeroClass.VOID_ARCANIST, HeroClass.CHRONO_WEAVER -> atlas.valkyrieWings
            HeroClass.MECH_ARTIFICER -> atlas.titanWings
            HeroClass.CYBER_VANGUARD, HeroClass.CRIMSON_REAPER -> atlas.vanguardWings
        }
        if (engine.isClassAwakened) {
            drawAdditiveBloom(canvas, 0f, 0f, 66f, 0xFFFBBF24.toInt(), 95)
        }
        canvas.save()
        canvas.translate(0f, -bank * 4.5f)
        canvas.scale(1f, 1f - abs(bank) * 0.14f)
        rectA.set(-38f, -38f, 38f, 38f)
        canvas.drawBitmap(wingBmp, null, rectA, activePaint)
        canvas.restore()

        // Shaded Multi-Faceted Chassis Layer
        val chassisBmp = when (engine.playerClass) {
            HeroClass.PHANTOM_STRIKER -> atlas.phantomChassis
            HeroClass.VOID_ARCANIST, HeroClass.CHRONO_WEAVER -> atlas.valkyrieChassis
            HeroClass.MECH_ARTIFICER -> atlas.titanChassis
            HeroClass.CYBER_VANGUARD, HeroClass.CRIMSON_REAPER -> atlas.vanguardChassis
        }
        rectA.set(-34f, -34f, 34f, 34f)
        canvas.drawBitmap(chassisBmp, null, rectA, activePaint)

        // Vector Skin Custom Geometry Overlay (Zero Allocations)
        if (!flash) {
            stroke.color = engine.playerSkin.primaryColor
            stroke.strokeWidth = 2.4f
            when (engine.playerSkin) {
                ShipSkin.CORE_CLASSIC -> Unit
                ShipSkin.NEON_PHANTOM -> {
                    canvas.drawCircle(0f, 0f, 24f + sin(timeSec * 8f) * 2f, stroke)
                }
                ShipSkin.CRIMSON_GLITCH -> {
                    val j = if (((timeSec * 18f).toInt() % 3) == 0) 3.5f else 0f
                    pathA.reset()
                    pathA.moveTo(24f + j, 0f); pathA.lineTo(-14f, 18f - j); pathA.lineTo(-20f, 0f); pathA.lineTo(-14f, -18f + j); pathA.close()
                    canvas.drawPath(pathA, stroke)
                }
                ShipSkin.CYBER_SAMURAI -> {
                    pathA.reset()
                    pathA.moveTo(30f, 0f); pathA.lineTo(0f, 16f); pathA.lineTo(-22f, 0f); pathA.lineTo(0f, -16f); pathA.close()
                    canvas.drawPath(pathA, stroke)
                }
                ShipSkin.PLASMA_ANGEL -> {
                    rectA.set(-28f, -28f, 28f, 28f)
                    canvas.drawArc(rectA, -135f, 90f, false, stroke)
                    canvas.drawArc(rectA, 45f, 90f, false, stroke)
                }
                ShipSkin.GOLDEN_SOVEREIGN -> {
                    drawAdditiveBloom(canvas, 0f, 0f, 52f, 0xFFF59E0B.toInt(), 110)
                    pathA.reset()
                    for (k in 0 until 6) {
                        val a = k * (PI.toFloat() / 3f) + timeSec * 1.4f
                        val px = cos(a) * 26f; val py = sin(a) * 26f
                        if (k == 0) pathA.moveTo(px, py) else pathA.lineTo(px, py)
                    }
                    pathA.close()
                    canvas.drawPath(pathA, stroke)
                }
                ShipSkin.VOID_MONARCH -> {
                    drawAdditiveBloom(canvas, 0f, 0f, 56f, 0xFFC084FC.toInt(), 120)
                    canvas.drawCircle(0f, 0f, 26f, stroke)
                    stroke.color = 0xFF38BDF8.toInt()
                    canvas.drawCircle(0f, 0f, 19f, stroke)
                }
                ShipSkin.UNMATCHED_TITAN, ShipSkin.BASTION_SOVEREIGN -> {
                    drawAdditiveBloom(canvas, 0f, 0f, 64f, 0xFFFACC15.toInt(), 145)
                    pathA.reset()
                    for (k in 0 until 8) {
                        val a = k * (PI.toFloat() / 4f) - timeSec * 1.8f
                        val rad = if (k % 2 == 0) 30f else 20f
                        val px = cos(a) * rad; val py = sin(a) * rad
                        if (k == 0) pathA.moveTo(px, py) else pathA.lineTo(px, py)
                    }
                    pathA.close()
                    canvas.drawPath(pathA, stroke)
                    stroke.color = 0xFF22D3EE.toInt()
                    canvas.drawCircle(0f, 0f, 22f, stroke)
                }
            }
        }

        // Emissive Skin-Tinted Cockpit Visor & Energy Core
        if (!flash) {
            fill.color = accent
            pathA.reset()
            pathA.moveTo(16f, 0f)
            pathA.lineTo(4f, 5.5f)
            pathA.lineTo(-4f, 0f)
            pathA.lineTo(4f, -5.5f)
            pathA.close()
            canvas.drawPath(pathA, fill)

            fill.color = Color.WHITE
            canvas.drawCircle(5.5f, 0f, 2.6f, fill)
        }
        canvas.restore()

        // Layer 4: Independent Rotating Dual Turret Pod + Recoil + Muzzle Flash
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(Math.toDegrees(engine.cannonAngle.toDouble()).toFloat())
        val recoil = engine.cannonRecoil * 9f
        rectA.set(-26f - recoil, -28f, 30f - recoil, 28f)
        canvas.drawBitmap(atlas.dualTurretPod, null, rectA, activePaint)

        if (engine.muzzleFlashTimer > 0f) {
            for (side in -1..1 step 2) {
                val my = side * 15f
                val mx = 26f - recoil
                drawAdditiveBloom(canvas, mx, my, 18f, accent, 245)
                fill.color = Color.WHITE
                pathA.reset()
                pathA.moveTo(mx + 12f, my)
                pathA.lineTo(mx + 2f, my + 4.5f)
                pathA.lineTo(mx - 2f, my)
                pathA.lineTo(mx + 2f, my - 4.5f)
                pathA.close()
                canvas.drawPath(pathA, fill)
            }
        }
        canvas.restore()
    }

    fun drawEnemy(canvas: Canvas, e: Enemy, timeSec: Float) {
        val flash = e.hitFlash > 0f
        val slow = e.slowTimer > 0f

        // Ground Telegraphs (0% -> 100% smooth fill)
        if (e.type == EnemyType.ABYSSAL_VANGUARD && e.actionState == 1) {
            val prog = (1f - (e.stateTimer / 0.55f)).coerceIn(0f, 1f)
            telegraphFill.color = Color.argb((45 + prog * 105).toInt(), 239, 68, 68)
            val dx = e.targetX - e.x
            val dy = e.targetY - e.y
            val len = max(1f, hypot(dx, dy))
            val nx = -dy / len * 15f
            val ny = dx / len * 15f
            pathA.reset()
            pathA.moveTo(e.x + nx, e.y + ny)
            pathA.lineTo(e.x + dx * prog + nx, e.y + dy * prog + ny)
            pathA.lineTo(e.x + dx * prog - nx, e.y + dy * prog - ny)
            pathA.lineTo(e.x - nx, e.y - ny)
            pathA.close()
            canvas.drawPath(pathA, telegraphFill)
            telegraphStroke.color = 0xFFEF4444.toInt()
            canvas.drawLine(e.x, e.y, e.targetX, e.targetY, telegraphStroke)
        } else if (e.type == EnemyType.VOLATILE_RUNNER && e.actionState == 1) {
            val prog = (1f - (e.stateTimer / 0.75f)).coerceIn(0f, 1f)
            telegraphFill.color = Color.argb((35 + prog * 95).toInt(), 239, 68, 68)
            canvas.drawCircle(e.x, e.y, 145f * prog, telegraphFill)
            telegraphStroke.color = 0xFFEF4444.toInt()
            canvas.drawCircle(e.x, e.y, 145f, telegraphStroke)
        } else if ((e.type == EnemyType.LASER_SNIPER || e.type == EnemyType.VOID_RAILGUNNER) && (e.actionState == 1 || e.actionState == 2)) {
            // 0.8s tracking thin red laser -> 0.25s locked stationary bright red laser
            val locked = e.actionState == 2
            telegraphStroke.color = if (locked) 0xFFFF2A2A.toInt() else 0xAAEF4444.toInt()
            telegraphStroke.strokeWidth = if (locked) 4.5f else 2.0f
            val rx = e.x + cos(e.angle) * 780f
            val ry = e.y + sin(e.angle) * 780f
            if (e.type == EnemyType.VOID_RAILGUNNER) {
                val px = -sin(e.angle) * 14f
                val py = cos(e.angle) * 14f
                canvas.drawLine(e.x + px, e.y + py, rx + px, ry + py, telegraphStroke)
                canvas.drawLine(e.x - px, e.y - py, rx - px, ry - py, telegraphStroke)
            } else {
                canvas.drawLine(e.x, e.y, rx, ry, telegraphStroke)
            }
        } else if (e.isTelegraphingTeleport) {
            // 0.8s glowing destination ring on ground
            val prog = (1f - (e.stateTimer / 0.80f)).coerceIn(0f, 1f)
            drawAdditiveBloom(canvas, e.targetX, e.targetY, e.radius * (1.2f + prog * 0.5f), e.type.color, 175)
            telegraphStroke.color = e.type.color
            telegraphStroke.strokeWidth = 3f
            canvas.drawCircle(e.targetX, e.targetY, e.radius * (1.3f - prog * 0.4f), telegraphStroke)
        } else if (e.isBoss && e.bossArchetype == BossArchetype.JUGGERNAUT && e.actionState == 1) {
            val prog = (1f - (e.stateTimer / 1.0f)).coerceIn(0f, 1f)
            telegraphFill.color = Color.argb((45 + prog * 115).toInt(), 239, 68, 68)
            val dx = e.targetX - e.x
            val dy = e.targetY - e.y
            val len = max(1f, hypot(dx, dy))
            val halfW = e.radius * 0.65f
            val nx = -dy / len * halfW
            val ny = dx / len * halfW
            pathA.reset()
            pathA.moveTo(e.x + nx, e.y + ny)
            pathA.lineTo(e.x + dx * prog + nx, e.y + dy * prog + ny)
            pathA.lineTo(e.x + dx * prog - nx, e.y + dy * prog - ny)
            pathA.lineTo(e.x - nx, e.y - ny)
            pathA.close()
            canvas.drawPath(pathA, telegraphFill)
            telegraphStroke.color = 0xFFEF4444.toInt()
            canvas.drawLine(e.x, e.y, e.targetX, e.targetY, telegraphStroke)
        } else if (e.isBoss && e.bossArchetype == BossArchetype.OVERLORD && e.bossAoeTimer > 0f) {
            val prog = (1f - (e.bossAoeTimer / 1.0f)).coerceIn(0f, 1f)
            telegraphFill.color = Color.argb((40 + prog * 110).toInt(), 239, 68, 68)
            canvas.drawCircle(e.bossAoeX, e.bossAoeY, e.bossAoeRadius * prog, telegraphFill)
            telegraphStroke.color = 0xFFEF4444.toInt()
            canvas.drawCircle(e.bossAoeX, e.bossAoeY, e.bossAoeRadius, telegraphStroke)
        } else if (e.isBoss && e.bossArchetype == BossArchetype.PHANTOM && e.actionState == 1) {
            val prog = (1f - (e.stateTimer / 1.0f)).coerceIn(0f, 1f)
            telegraphFill.color = Color.argb((35 + prog * 115).toInt(), 239, 68, 68)
            canvas.drawCircle(e.targetX, e.targetY, e.radius * prog, telegraphFill)
            telegraphStroke.color = 0xFFEF4444.toInt()
            canvas.drawCircle(e.targetX, e.targetY, e.radius, telegraphStroke)
        } else if (e.isBoss && e.bossArchetype == BossArchetype.SOLAR_TITAN && (e.actionState == 1 || e.actionState == 2)) {
            val bx = e.x + cos(e.spiralPhase) * 760f
            val by = e.y + sin(e.spiralPhase) * 760f
            if (e.actionState == 1) {
                telegraphStroke.color = 0xFFEF4444.toInt()
                telegraphStroke.strokeWidth = 3f
                canvas.drawLine(e.x, e.y, bx, by, telegraphStroke)
            } else {
                telegraphStroke.color = 0xFFFACC15.toInt()
                telegraphStroke.strokeWidth = 28f
                canvas.drawLine(e.x, e.y, bx, by, telegraphStroke)
                telegraphStroke.color = Color.WHITE
                telegraphStroke.strokeWidth = 10f
                canvas.drawLine(e.x, e.y, bx, by, telegraphStroke)
                telegraphStroke.strokeWidth = 3f
            }
        }

        // Warp-In Spawn Portal Ring & Scale-In Choreography
        var spawnScale = 1f
        if (e.spawnAnim > 0f) {
            val frac = (e.spawnAnim / 0.35f).coerceIn(0f, 1f)
            spawnScale = (1f - frac * frac * 0.82f).coerceIn(0.18f, 1f)
            val portalR = e.radius * (1.0f + frac * 1.35f)
            drawAdditiveBloom(canvas, e.x, e.y, portalR * 1.3f, e.type.color, (frac * 210).toInt())
            stroke.color = e.type.color
            stroke.alpha = (frac * 240).toInt()
            stroke.strokeWidth = 4f * frac + 1.5f
            canvas.drawCircle(e.x, e.y, portalR, stroke)
            stroke.alpha = 255
        }

        val r = e.radius * spawnScale
        rectA.set(e.x - r * 0.92f, e.y - r * 0.42f, e.x + r * 0.92f, e.y + r * 1.08f)
        canvas.drawOval(rectA, shadowPaint)

        canvas.save()
        if (spawnScale < 0.999f) {
            canvas.scale(spawnScale, spawnScale, e.x, e.y)
        }

        val spritePaint = when {
            flash -> whiteFlashPaint
            slow -> frostTintPaint
            else -> bmpPaint
        }

        // Mutation Aura (Minute 3+: 1=Green Splitter, 2=Blue Phase-Shifter, 3=Red Volatile)
        if (e.mutationAura > 0) {
            val mutCol = when (e.mutationAura) {
                1 -> 0xFF10B981.toInt()
                2 -> 0xFF38BDF8.toInt()
                else -> 0xFFEF4444.toInt()
            }
            drawAdditiveBloom(canvas, e.x, e.y, e.radius * 1.45f, mutCol, 150)
            stroke.color = mutCol
            stroke.strokeWidth = 2.6f
            canvas.drawCircle(e.x, e.y, e.radius * 1.18f, stroke)
        }

        val prevAlpha = spritePaint.alpha
        if (e.type == EnemyType.CLOAK_PHANTOM) {
            spritePaint.alpha = (e.cloakAlpha * 255f).toInt().coerceIn(45, 255)
        }

        when (e.type) {
            EnemyType.SWARMER -> drawSwarmer(canvas, e, spritePaint, flash)
            EnemyType.SPITTER, EnemyType.STRIKER_DRONE, EnemyType.RING_CASTER -> drawDasher(canvas, e, spritePaint, flash)
            EnemyType.BRUTE, EnemyType.MICRO_MISSILE_MECH, EnemyType.GRAVITY_ANCHOR -> drawTank(canvas, e, spritePaint, flash)
            EnemyType.MITOSIS_SPLITTER, EnemyType.FIELD_MEDIC, EnemyType.RIFT_SUMMONER -> drawSplitter(canvas, e, flash, slow)
            EnemyType.LASER_SNIPER, EnemyType.VOID_RAILGUNNER -> drawSniper(canvas, e, spritePaint, flash)
            EnemyType.SHIELD_LANCER, EnemyType.ABYSSAL_VANGUARD -> drawShieldbearer(canvas, e, spritePaint, flash, timeSec)
            EnemyType.VOLATILE_RUNNER, EnemyType.MINE_LAYER, EnemyType.ARC_PYLON,
            EnemyType.BLINK_STALKER, EnemyType.CLOAK_PHANTOM, EnemyType.OBLIVION_REAVER -> drawBomber(canvas, e, spritePaint, flash, timeSec)
            EnemyType.MINI_BOSS, EnemyType.MEGA_BOSS -> drawBoss(canvas, e, spritePaint, flash, timeSec)
            EnemyType.TREASURE_DRONE -> drawTreasureDrone(canvas, e, spritePaint, timeSec)
        }

        spritePaint.alpha = prevAlpha

        canvas.restore()

        // Elite Golden Halo Ring + Floating Crown
        if (e.isElite) {
            drawAdditiveBloom(canvas, e.x, e.y - e.radius - 12f, 22f, 0xFFFACC15.toInt(), 180)
            stroke.color = 0xAAFEF08A.toInt()
            stroke.strokeWidth = 2.2f
            rectA.set(e.x - 16f, e.y - e.radius - 18f, e.x + 16f, e.y - e.radius - 8f)
            canvas.drawOval(rectA, stroke)

            fill.color = 0xFFFACC15.toInt()
            val cy = e.y - e.radius - 12f + sin(timeSec * 6f) * 2f
            pathA.reset()
            pathA.moveTo(e.x - 10f, cy + 5f)
            pathA.lineTo(e.x - 12f, cy - 5f)
            pathA.lineTo(e.x - 4f, cy)
            pathA.lineTo(e.x, cy - 8f)
            pathA.lineTo(e.x + 4f, cy)
            pathA.lineTo(e.x + 12f, cy - 5f)
            pathA.lineTo(e.x + 10f, cy + 5f)
            pathA.close()
            canvas.drawPath(pathA, fill)
        }

        if (e.stunTimer > 0f) {
            stroke.color = 0xDD38BDF8.toInt()
            stroke.strokeWidth = 2.8f
            canvas.drawCircle(e.x, e.y, e.radius + 7f + sin(timeSec * 26f) * 2.5f, stroke)
        }
    }

    private fun drawSwarmer(canvas: Canvas, e: Enemy, spritePaint: Paint, flash: Boolean) {
        val r = e.radius
        drawAdditiveBloom(canvas, e.x, e.y, r * 1.7f, 0xFFEF4444.toInt(), 110)

        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(Math.toDegrees(e.angle.toDouble()).toFloat())

        // 4 articulated 2-jointed skittering mechanical legs
        stroke.color = if (flash) Color.WHITE else 0xFFDC2626.toInt()
        stroke.strokeWidth = 2.8f
        for (i in 0 until 2) {
            val lx = -r * 0.25f + i * r * 0.52f
            val wig = sin(e.animPhase * 1.5f + i * 2.4f) * 6.5f
            for (side in -1..1 step 2) {
                val dir = side.toFloat()
                val kneeX = lx + wig * 0.5f
                val kneeY = dir * r * 0.78f
                val footX = lx - 6f + wig * dir
                val footY = dir * r * 1.22f
                canvas.drawLine(lx, dir * r * 0.35f, kneeX, kneeY, stroke)
                canvas.drawLine(kneeX, kneeY, footX, footY, stroke)
            }
        }

        // Snapping crimson mandibles
        val snap = (sin(e.animPhase * 1.8f) * 0.25f + 0.25f) * 6f
        fill.color = if (flash) Color.WHITE else 0xFFFCA5A5.toInt()
        for (side in -1..1 step 2) {
            val s = side.toFloat()
            pathA.reset()
            pathA.moveTo(r * 0.55f, s * 4f)
            pathA.lineTo(r * 1.28f, s * (8f - snap))
            pathA.lineTo(r * 0.85f, s * 1.5f)
            pathA.close()
            canvas.drawPath(pathA, fill)
        }

        rectA.set(-r * 1.15f, -r * 1.15f, r * 1.15f, r * 1.15f)
        canvas.drawBitmap(atlas.swarmerCarapace, null, rectA, spritePaint)
        canvas.restore()
    }

    private fun drawDasher(canvas: Canvas, e: Enemy, spritePaint: Paint, flash: Boolean) {
        val r = e.radius
        val crouch = if (e.actionState == 1) 0.76f else if (e.actionState == 2) 1.26f else 1f
        drawAdditiveBloom(canvas, e.x, e.y, r * 1.9f, 0xFFF59E0B.toInt(), 135)

        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(Math.toDegrees(e.angle.toDouble()).toFloat())
        canvas.scale(crouch, 2f - crouch)

        // Rapid multi-blade translucent wing-blur fans
        val vib1 = sin(e.animPhase * 5.8f) * 8f
        val vib2 = cos(e.animPhase * 5.8f) * 6f
        for (side in -1..1 step 2) {
            val s = side.toFloat()
            fill.color = if (flash) Color.WHITE else 0x55FDE68A
            pathA.reset()
            pathA.moveTo(4f, s * 5f)
            pathA.lineTo(-r * 0.85f, s * (r * 1.38f + vib1))
            pathA.lineTo(-r * 0.42f, s * 4f)
            pathA.close()
            canvas.drawPath(pathA, fill)

            fill.color = if (flash) Color.WHITE else 0x38F59E0B
            pathB.reset()
            pathB.moveTo(0f, s * 6f)
            pathB.lineTo(-r * 1.05f, s * (r * 1.12f + vib2))
            pathB.lineTo(-r * 0.55f, s * 4f)
            pathB.close()
            canvas.drawPath(pathB, fill)
        }

        rectA.set(-r * 1.25f, -r * 1.25f, r * 1.25f, r * 1.25f)
        canvas.drawBitmap(atlas.dasherHull, null, rectA, spritePaint)
        canvas.restore()
    }

    private fun drawTank(canvas: Canvas, e: Enemy, spritePaint: Paint, flash: Boolean) {
        val r = e.radius
        val hpFrac = (e.hp / e.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val bob = 1f + abs(sin(e.animPhase * 0.8f)) * 0.06f
        drawAdditiveBloom(canvas, e.x, e.y, r * 1.8f, 0xFFA855F7.toInt(), 130)

        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(Math.toDegrees(e.angle.toDouble()).toFloat())
        canvas.scale(bob, 2f - bob)

        // Alternating heavy armored treads
        val stomp = sin(e.animPhase * 0.85f) * 5f
        fill.color = if (flash) Color.WHITE else 0xFF0F172A.toInt()
        stroke.color = 0xFF94A3B8.toInt()
        stroke.strokeWidth = 2f
        rectA.set(-r * 0.82f + stomp, -r * 1.08f, r * 0.74f + stomp, -r * 0.70f)
        canvas.drawRoundRect(rectA, 6f, 6f, fill)
        canvas.drawRoundRect(rectA, 6f, 6f, stroke)

        rectA.set(-r * 0.82f - stomp, r * 0.70f, r * 0.74f - stomp, r * 1.08f)
        canvas.drawRoundRect(rectA, 6f, 6f, fill)
        canvas.drawRoundRect(rectA, 6f, 6f, stroke)

        // Supersampled Tank Hull
        rectA.set(-r * 1.15f, -r * 1.15f, r * 1.15f, r * 1.15f)
        canvas.drawBitmap(atlas.tankHull, null, rectA, spritePaint)

        // Pulsing reactor core
        if (!flash) {
            fill.color = 0xFFD8B4FE.toInt()
            canvas.drawCircle(-r * 0.22f, 0f, 7f + sin(e.animPhase * 1.5f) * 2f, fill)
        }

        // Damage-state overlays (< 50% HP glowing magma fissures & sparks)
        if (hpFrac < 0.5f && !flash) {
            stroke.color = 0xFFF59E0B.toInt()
            stroke.strokeWidth = 2.8f
            canvas.drawLine(-r * 0.45f, -r * 0.48f, r * 0.15f, -r * 0.05f, stroke)
            canvas.drawLine(r * 0.15f, -r * 0.05f, r * 0.52f, -r * 0.32f, stroke)
            stroke.color = 0xFFEF4444.toInt()
            canvas.drawLine(-r * 0.38f, r * 0.45f, r * 0.25f, r * 0.12f, stroke)
            if (sin(e.animPhase * 6f) > 0.5f) {
                fill.color = 0xFFFEF08A.toInt()
                canvas.drawCircle(r * 0.15f, -r * 0.05f, 3.8f, fill)
            }
        }
        canvas.restore()
    }

    private fun drawSplitter(canvas: Canvas, e: Enemy, flash: Boolean, slow: Boolean) {
        val r = e.radius
        drawAdditiveBloom(canvas, e.x, e.y, r * 2.0f, 0xFF06B6D4.toInt(), 145)

        val pts = 16
        pathA.reset()
        for (i in 0 until pts) {
            val a = (2f * PI.toFloat() / pts) * i
            val wobble = 1f + sin(e.animPhase * 1.5f + i * 1.4f) * 0.15f
            val px = e.x + cos(a) * r * wobble
            val py = e.y + sin(a) * r * wobble
            if (i == 0) pathA.moveTo(px, py) else pathA.lineTo(px, py)
        }
        pathA.close()

        fill.color = if (flash) Color.WHITE else if (slow) 0x6638BDF8 else 0x550891B2
        canvas.drawPath(pathA, fill)
        stroke.color = if (flash) Color.WHITE else 0xFF67E8F9.toInt()
        stroke.strokeWidth = 3f
        canvas.drawPath(pathA, stroke)

        // 3 luminous orbiting nuclei
        for (k in 0 until 3) {
            val na = e.animPhase * 1.1f + (2f * PI.toFloat() / 3f) * k
            val nx = e.x + cos(na) * r * 0.44f
            val ny = e.y + sin(na) * r * 0.44f
            fill.color = if (flash) Color.WHITE else 0xFF22D3EE.toInt()
            canvas.drawCircle(nx, ny, 6.5f, fill)
            fill.color = Color.WHITE
            canvas.drawCircle(nx - 1.5f, ny - 1.5f, 2.5f, fill)
        }
    }

    private fun drawSniper(canvas: Canvas, e: Enemy, spritePaint: Paint, flash: Boolean) {
        val r = e.radius
        drawAdditiveBloom(canvas, e.x, e.y, r * 1.7f, 0xFFFB923C.toInt(), 120)

        // Glowing crimson laser-sight charge-up beam before firing
        if (e.shootCooldown < 0.85f && !flash) {
            val charge = (1f - e.shootCooldown / 0.85f).coerceIn(0f, 1f)
            stroke.color = Color.argb((45 + charge * 185).toInt(), 239, 68, 68)
            stroke.strokeWidth = 1.5f + charge * 3.0f
            val lx = e.x + cos(e.angle) * 480f
            val ly = e.y + sin(e.angle) * 480f
            canvas.drawLine(e.x, e.y, lx, ly, stroke)
        }

        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(Math.toDegrees(e.angle.toDouble()).toFloat())

        // 3 articulated recoil tripod legs
        val rec = e.cannonRecoil * 7.5f
        stroke.color = if (flash) Color.WHITE else 0xFF9A3412.toInt()
        stroke.strokeWidth = 3.5f
        fill.color = 0xFFFB923C.toInt()
        for (k in 0 until 3) {
            val la = (2f * PI.toFloat() / 3f) * k + PI.toFloat() / 3f
            val fx = cos(la) * r * 1.22f
            val fy = sin(la) * r * 1.22f
            canvas.drawLine(-rec * 0.4f, 0f, fx, fy, stroke)
            canvas.drawCircle(fx, fy, 4f, fill)
        }

        rectA.set(-r * 1.2f - rec, -r * 1.2f, r * 1.35f - rec, r * 1.2f)
        canvas.drawBitmap(atlas.sniperTurret, null, rectA, spritePaint)

        if (e.shootCooldown < 0.65f && !flash) {
            val flare = (1f - e.shootCooldown / 0.65f).coerceIn(0f, 1f)
            drawAdditiveBloom(canvas, r * 1.25f - rec, 0f, 10f + flare * 16f, 0xFFEF4444.toInt(), (140 + flare * 115).toInt())
        }
        canvas.restore()
    }

    private fun drawShieldbearer(canvas: Canvas, e: Enemy, spritePaint: Paint, flash: Boolean, timeSec: Float) {
        val r = e.radius
        drawAdditiveBloom(canvas, e.x, e.y, r * 1.8f, 0xFF38BDF8.toInt(), 125)

        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(Math.toDegrees(e.shieldAngle.toDouble()).toFloat())
        rectA.set(-r * 1.1f, -r * 1.1f, r * 1.1f, r * 1.1f)
        canvas.drawBitmap(atlas.shieldbearerBody, null, rectA, spritePaint)
        canvas.restore()

        // Shimmering multi-layered hexagonal plasma riot barrier
        val deg = Math.toDegrees(e.shieldAngle.toDouble()).toFloat()
        rectA.set(e.x - r - 10f, e.y - r - 10f, e.x + r + 10f, e.y + r + 10f)
        stroke.color = 0x550284C7
        stroke.strokeWidth = 13f
        canvas.drawArc(rectA, deg - 56f, 112f, false, stroke)

        val shimmer = (185 + sin(timeSec * 14f) * 65).toInt().coerceIn(110, 255)
        stroke.color = Color.argb(shimmer, 125, 211, 252)
        stroke.strokeWidth = 5.5f
        for (seg in 0 until 3) {
            canvas.drawArc(rectA, deg - 54f + seg * 38f, 32f, false, stroke)
        }
    }

    private fun drawBomber(canvas: Canvas, e: Enemy, spritePaint: Paint, flash: Boolean, timeSec: Float) {
        val r = e.radius
        val pulse = if (e.actionState == 1) 1f + sin(timeSec * 38f) * 0.18f else 1f + sin(timeSec * 11f) * 0.07f
        drawAdditiveBloom(canvas, e.x, e.y, r * 2.1f * pulse, 0xFFF43F5E.toInt(), if (e.actionState == 1) 230 else 140)

        // 4 ticking mechanical spider-legs
        stroke.color = if (flash) Color.WHITE else 0xFF9F1239.toInt()
        stroke.strokeWidth = 3.2f
        for (k in 0 until 4) {
            val la = e.angle + (PI.toFloat() / 2f) * k + sin(e.animPhase * 2f + k) * 0.15f
            canvas.drawLine(e.x, e.y, e.x + cos(la) * r * 1.32f, e.y + sin(la) * r * 1.32f, stroke)
        }

        val sr = r * 1.2f * pulse
        rectA.set(e.x - sr, e.y - sr, e.x + sr, e.y + sr)
        canvas.drawBitmap(atlas.bomberCore, null, rectA, spritePaint)
    }

    private fun drawBoss(canvas: Canvas, e: Enemy, spritePaint: Paint, flash: Boolean, timeSec: Float) {
        val r = e.radius
        val hpFrac = (e.hp / e.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val bloomCol = if (e.enraged) 0xFFEF4444.toInt() else e.type.color
        drawAdditiveBloom(canvas, e.x, e.y, r * 1.95f, bloomCol, if (e.enraged) 235 else 175)

        val deg = Math.toDegrees(e.angle.toDouble()).toFloat()
        val ringPaint = when {
            flash -> whiteFlashPaint
            e.enraged -> enragedTintPaint
            else -> spritePaint
        }

        // Enraged Phase-2 corona
        if (e.enraged) {
            stroke.color = 0xAAEF4444.toInt()
            stroke.strokeWidth = 5f
            canvas.drawCircle(e.x, e.y, r + 15f + sin(timeSec * 18f) * 5f, stroke)
        }

        // Twin recoiling dreadnought cannon arms
        val rec = e.cannonRecoil * 12f
        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(deg)
        fill.color = if (flash) Color.WHITE else 0xFF1E293B.toInt()
        stroke.color = bloomCol
        stroke.strokeWidth = 2.5f
        for (side in -1..1 step 2) {
            val cy = side * r * 0.74f
            rectA.set(-12f - rec, cy - 9f, r * 1.05f - rec, cy + 9f)
            canvas.drawRoundRect(rectA, 5f, 5f, fill)
            canvas.drawRoundRect(rectA, 5f, 5f, stroke)
        }

        // Outer armored dreadnought ring
        rectA.set(-r * 1.12f, -r * 1.12f, r * 1.12f, r * 1.12f)
        canvas.drawBitmap(atlas.bossOuterRing, null, rectA, ringPaint)

        // Damage-state hull cracks & electric sparks below 50% HP
        if (hpFrac < 0.5f && !flash) {
            stroke.color = 0xFFFEF08A.toInt()
            stroke.strokeWidth = 3f
            for (cIdx in 0 until 4) {
                val ca = (PI.toFloat() / 2f) * cIdx + 0.4f
                canvas.drawLine(cos(ca) * r * 0.58f, sin(ca) * r * 0.58f, cos(ca + 0.18f) * r * 0.96f, sin(ca + 0.18f) * r * 0.96f, stroke)
            }
        }
        canvas.restore()

        // Counter-rotating inner fusion core
        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(-deg * 1.6f)
        val coreScale = 1f + sin(timeSec * (if (e.enraged) 20f else 9f)) * 0.08f
        val cr = r * 0.78f * coreScale
        rectA.set(-cr, -cr, cr, cr)
        canvas.drawBitmap(atlas.bossInnerCore, null, rectA, ringPaint)
        canvas.restore()
    }

    private fun drawTreasureDrone(canvas: Canvas, e: Enemy, spritePaint: Paint, timeSec: Float) {
        val r = e.radius * (1f + sin(timeSec * 12f) * 0.08f)
        drawAdditiveBloom(canvas, e.x, e.y, r * 2.2f, 0xFFFACC15.toInt(), 210)
        canvas.save()
        canvas.translate(e.x, e.y)
        canvas.rotate(Math.toDegrees(e.angle.toDouble()).toFloat() + timeSec * 90f)
        rectA.set(-r * 1.25f, -r * 1.25f, r * 1.25f, r * 1.25f)
        canvas.drawBitmap(atlas.treasureDroneSprite, null, rectA, spritePaint)
        canvas.restore()
    }

    fun drawTeammateHero(canvas: Canvas, engine: GameEngine, timeSec: Float) {
        val x = engine.p2X
        val y = engine.p2Y
        rectA.set(x - 22f, y - 8f, x + 22f, y + 24f)
        canvas.drawOval(rectA, shadowPaint)

        if (engine.p2Downed) {
            stroke.color = 0xAAEF4444.toInt()
            stroke.strokeWidth = 4f
            canvas.drawCircle(x, y, 82f, stroke)
            if (engine.p2ReviveProgress > 0f) {
                rectA.set(x - 82f, y - 82f, x + 82f, y + 82f)
                stroke.color = 0xFF10B981.toInt()
                stroke.strokeWidth = 6f
                canvas.drawArc(rectA, -90f, 360f * (engine.p2ReviveProgress / 3.0f).coerceIn(0f, 1f), false, stroke)
            }
        } else {
            drawAdditiveBloom(canvas, x, y, 48f, 0xFF10B981.toInt(), 175)
            stroke.color = 0xBB10B981.toInt()
            stroke.strokeWidth = 2.8f
            canvas.drawCircle(x, y, 36f, stroke)
        }

        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(Math.toDegrees(engine.p2Angle.toDouble()).toFloat())
        val p2Paint = if (engine.p2Downed) frostTintPaint else bmpPaint
        rectA.set(-34f, -34f, 34f, 34f)
        canvas.drawBitmap(atlas.phantomWings, null, rectA, p2Paint)
        rectA.set(-30f, -30f, 30f, 30f)
        canvas.drawBitmap(atlas.phantomChassis, null, rectA, p2Paint)
        canvas.restore()
    }

    private val bestiaryDummies = Array(EnemyType.entries.size) { idx ->
        val t = EnemyType.entries[idx]
        Enemy(99900 + idx, t, 0f, 0f, t.baseHp, t.baseHp, t.baseSpeed, t.radius.coerceAtMost(42f))
    }

    fun drawBestiaryPreview(canvas: Canvas, type: EnemyType, cx: Float, cy: Float, timeSec: Float) {
        val dummy = bestiaryDummies[type.ordinal]
        dummy.x = cx
        dummy.y = cy
        dummy.animPhase = timeSec * 5f
        dummy.angle = -PI.toFloat() * 0.25f + sin(timeSec * 1.4f) * 0.35f
        dummy.shieldAngle = dummy.angle
        dummy.shootCooldown = 1.2f
        drawEnemy(canvas, dummy, timeSec)
    }

    fun drawCompanionDrone(canvas: Canvas, engine: GameEngine, timeSec: Float) {
        drawSingleDrone(canvas, engine.droneX, engine.droneY + sin(timeSec * 8f) * 3.5f, 0xFF38BDF8.toInt())
        if (engine.hasSecondDrone) {
            drawSingleDrone(canvas, engine.drone2X, engine.drone2Y - sin(timeSec * 8f) * 3.5f, 0xFF10B981.toInt())
        }
    }

    private fun drawSingleDrone(canvas: Canvas, x: Float, y: Float, col: Int) {
        drawAdditiveBloom(canvas, x, y, 24f, col, 170)
        fill.color = 0xFF0F172A.toInt()
        canvas.drawCircle(x, y, 12f, fill)
        stroke.color = col
        stroke.strokeWidth = 2.5f
        canvas.drawCircle(x, y, 12f, stroke)
        fill.color = Color.WHITE
        canvas.drawCircle(x, y, 4.5f, fill)
    }

    fun drawArenaProp(canvas: Canvas, prop: ArenaProp, timeSec: Float) {
        val x = prop.x
        val y = prop.y
        val pulse = 1f + sin(prop.pulsePhase + timeSec * 3f) * 0.08f
        rectA.set(x - 24f, y - 8f, x + 24f, y + 24f)
        canvas.drawOval(rectA, shadowPaint)

        when (prop.type) {
            PropType.PLASMA_BARREL -> {
                drawAdditiveBloom(canvas, x, y, 42f * pulse, 0xFFFB923C.toInt(), 175)
                rectA.set(x - 24f, y - 28f, x + 24f, y + 28f)
                canvas.drawBitmap(atlas.plasmaBarrelSprite, null, rectA, bmpPaint)
            }
            PropType.GIANT_MAGNET -> {
                drawAdditiveBloom(canvas, x, y, 44f * pulse, 0xFF06B6D4.toInt(), 185)
                stroke.color = 0xAA06B6D4.toInt()
                stroke.strokeWidth = 3f
                canvas.drawCircle(x, y, 28f * pulse, stroke)
                fill.color = 0xFF0E7490.toInt()
                canvas.drawCircle(x, y, 18f, fill)
                stroke.color = Color.WHITE
                stroke.strokeWidth = 3.5f
                rectA.set(x - 9f, y - 9f, x + 9f, y + 9f)
                canvas.drawArc(rectA, 180f, 180f, false, stroke)
            }
            PropType.EMP_BOMB -> {
                drawAdditiveBloom(canvas, x, y, 46f * pulse, 0xFF38BDF8.toInt(), 195)
                stroke.color = 0xAA38BDF8.toInt()
                stroke.strokeWidth = 3f
                canvas.drawCircle(x, y, 28f * pulse, stroke)
                fill.color = 0xFF0284C7.toInt()
                canvas.drawCircle(x, y, 17f, fill)
                fill.color = Color.WHITE
                canvas.drawCircle(x, y, 7.5f * pulse, fill)
            }
        }
    }

    fun drawBossChest(canvas: Canvas, chest: BossChest) {
        val x = chest.x
        val y = chest.y
        val pulse = 1f + sin(chest.pulsePhase) * 0.08f
        rectA.set(x - 30f, y - 10f, x + 30f, y + 28f)
        canvas.drawOval(rectA, shadowPaint)
        drawAdditiveBloom(canvas, x, y, 56f * pulse, 0xFFF59E0B.toInt(), 210)
        val w = 30f * pulse
        val h = 24f * pulse
        rectA.set(x - w, y - h, x + w, y + h)
        canvas.drawBitmap(atlas.bossChestSprite, null, rectA, bmpPaint)
    }

    // --- Custom Vector UI Icons for Armory & Mystery Weapons ---
    fun drawArmoryIcon(canvas: Canvas, up: ArmoryUpgrade, cx: Float, cy: Float, r: Float) {
        stroke.color = 0xFF06B6D4.toInt()
        stroke.strokeWidth = 2.5f
        fill.color = 0xFF06B6D4.toInt()

        when (up) {
            ArmoryUpgrade.BASE_DAMAGE -> {
                canvas.drawLine(cx - r * 0.6f, cy + r * 0.6f, cx + r * 0.6f, cy - r * 0.6f, stroke)
                canvas.drawLine(cx - r * 0.2f, cy + r * 0.4f, cx + r * 0.1f, cy + r * 0.1f, stroke)
            }
            ArmoryUpgrade.FIRE_RATE -> {
                pathA.reset()
                pathA.moveTo(cx + r * 0.2f, cy - r * 0.7f)
                pathA.lineTo(cx - r * 0.35f, cy + r * 0.05f)
                pathA.lineTo(cx + r * 0.05f, cy + r * 0.05f)
                pathA.lineTo(cx - r * 0.2f, cy + r * 0.7f)
                pathA.lineTo(cx + r * 0.35f, cy - r * 0.05f)
                pathA.lineTo(cx - r * 0.05f, cy - r * 0.05f)
                pathA.close()
                canvas.drawPath(pathA, fill)
            }
            ArmoryUpgrade.MAX_HP -> {
                fill.color = 0xFFEF4444.toInt()
                rectA.set(cx - r * 0.2f, cy - r * 0.6f, cx + r * 0.2f, cy + r * 0.6f)
                canvas.drawRoundRect(rectA, 3f, 3f, fill)
                rectA.set(cx - r * 0.6f, cy - r * 0.2f, cx + r * 0.6f, cy + r * 0.2f)
                canvas.drawRoundRect(rectA, 3f, 3f, fill)
            }
            ArmoryUpgrade.ARMOR -> {
                pathA.reset()
                pathA.moveTo(cx, cy - r * 0.65f)
                pathA.lineTo(cx + r * 0.55f, cy - r * 0.35f)
                pathA.lineTo(cx + r * 0.45f, cy + r * 0.25f)
                pathA.lineTo(cx, cy + r * 0.7f)
                pathA.lineTo(cx - r * 0.45f, cy + r * 0.25f)
                pathA.lineTo(cx - r * 0.55f, cy - r * 0.35f)
                pathA.close()
                canvas.drawPath(pathA, stroke)
            }
            ArmoryUpgrade.MOVE_SPEED -> {
                canvas.drawLine(cx - r * 0.5f, cy - r * 0.3f, cx + r * 0.5f, cy, stroke)
                canvas.drawLine(cx - r * 0.5f, cy + r * 0.3f, cx + r * 0.5f, cy, stroke)
            }
            ArmoryUpgrade.MAGNET -> {
                rectA.set(cx - r * 0.45f, cy - r * 0.45f, cx + r * 0.45f, cy + r * 0.45f)
                canvas.drawArc(rectA, 180f, 180f, false, stroke)
                canvas.drawLine(cx - r * 0.45f, cy, cx - r * 0.45f, cy + r * 0.45f, stroke)
                canvas.drawLine(cx + r * 0.45f, cy, cx + r * 0.45f, cy + r * 0.45f, stroke)
            }
            ArmoryUpgrade.CRIT_CHANCE, ArmoryUpgrade.CRIT_MULT -> {
                stroke.color = 0xFFF59E0B.toInt()
                canvas.drawCircle(cx, cy, r * 0.5f, stroke)
                canvas.drawLine(cx - r * 0.7f, cy, cx + r * 0.7f, cy, stroke)
                canvas.drawLine(cx, cy - r * 0.7f, cx, cy + r * 0.7f, stroke)
            }
            ArmoryUpgrade.GOLD_MULT -> {
                fill.color = 0xFFF59E0B.toInt()
                canvas.drawCircle(cx, cy, r * 0.52f, fill)
                fill.color = 0xFFFEF08A.toInt()
                canvas.drawCircle(cx - r * 0.15f, cy - r * 0.15f, r * 0.18f, fill)
            }
            ArmoryUpgrade.XP_MULT -> {
                fill.color = 0xFF10B981.toInt()
                pathA.reset()
                pathA.moveTo(cx, cy - r * 0.65f)
                pathA.lineTo(cx + r * 0.5f, cy)
                pathA.lineTo(cx, cy + r * 0.65f)
                pathA.lineTo(cx - r * 0.5f, cy)
                pathA.close()
                canvas.drawPath(pathA, fill)
            }
            ArmoryUpgrade.START_LEVEL -> {
                stroke.color = 0xFFA855F7.toInt()
                canvas.drawLine(cx, cy + r * 0.55f, cx, cy - r * 0.55f, stroke)
                canvas.drawLine(cx - r * 0.4f, cy - r * 0.15f, cx, cy - r * 0.55f, stroke)
                canvas.drawLine(cx + r * 0.4f, cy - r * 0.15f, cx, cy - r * 0.55f, stroke)
            }
            ArmoryUpgrade.COMPANION_DRONE -> {
                stroke.color = 0xFF38BDF8.toInt()
                canvas.drawCircle(cx, cy, r * 0.48f, stroke)
                fill.color = Color.WHITE
                canvas.drawCircle(cx, cy, r * 0.18f, fill)
            }
            ArmoryUpgrade.SECOND_CHANCE -> {
                stroke.color = 0xFFF59E0B.toInt()
                canvas.drawCircle(cx, cy, r * 0.55f, stroke)
                fill.color = 0xFFF59E0B.toInt()
                canvas.drawCircle(cx, cy, r * 0.22f, fill)
            }
            ArmoryUpgrade.SHARD_MULT -> {
                fill.color = 0xFFA855F7.toInt()
                pathA.reset()
                pathA.moveTo(cx, cy - r * 0.65f)
                pathA.lineTo(cx + r * 0.45f, cy)
                pathA.lineTo(cx, cy + r * 0.65f)
                pathA.lineTo(cx - r * 0.45f, cy)
                pathA.close()
                canvas.drawPath(pathA, fill)
            }
        }
    }

    fun drawWeaponIcon(canvas: Canvas, mw: MysteryWeapon, cx: Float, cy: Float, r: Float, unlocked: Boolean) {
        val col = if (unlocked) mw.color else 0xFF64748B.toInt()
        stroke.color = col
        stroke.strokeWidth = 2.5f
        fill.color = col

        when (mw) {
            MysteryWeapon.AEGIS_ORBITALS -> {
                canvas.drawCircle(cx, cy, r * 0.52f, stroke)
                canvas.drawCircle(cx + r * 0.52f, cy, 4f, fill)
                canvas.drawCircle(cx - r * 0.52f, cy, 4f, fill)
            }
            MysteryWeapon.CHAIN_LIGHTNING, MysteryWeapon.TESLA_COIL -> {
                canvas.drawLine(cx - r * 0.4f, cy - r * 0.5f, cx + r * 0.2f, cy, stroke)
                canvas.drawLine(cx + r * 0.2f, cy, cx - r * 0.2f, cy + r * 0.1f, stroke)
                canvas.drawLine(cx - r * 0.2f, cy + r * 0.1f, cx + r * 0.4f, cy + r * 0.55f, stroke)
            }
            MysteryWeapon.NOVA_STAFF, MysteryWeapon.SEISMIC_HAMMER -> {
                canvas.drawCircle(cx, cy, r * 0.65f, stroke)
                canvas.drawCircle(cx, cy, r * 0.30f, fill)
            }
            MysteryWeapon.RAIL_SNIPER, MysteryWeapon.ION_LANCE -> {
                canvas.drawLine(cx - r * 0.6f, cy + r * 0.4f, cx + r * 0.6f, cy - r * 0.4f, stroke)
                canvas.drawCircle(cx + r * 0.6f, cy - r * 0.4f, 4f, fill)
            }
            MysteryWeapon.ARCANE_MISSILES, MysteryWeapon.MICRO_MISSILES -> {
                pathA.reset()
                pathA.moveTo(cx + r * 0.55f, cy - r * 0.55f)
                pathA.lineTo(cx, cy + r * 0.4f)
                pathA.lineTo(cx - r * 0.4f, cy)
                pathA.close()
                canvas.drawPath(pathA, fill)
            }
            MysteryWeapon.SINGULARITY_ORB -> {
                fill.color = col
                canvas.drawCircle(cx, cy, r * 0.38f, fill)
                canvas.drawCircle(cx, cy, r * 0.65f, stroke)
            }
            MysteryWeapon.CLUSTER_GRENADES -> {
                canvas.drawCircle(cx, cy, r * 0.48f, fill)
                canvas.drawLine(cx - r * 0.55f, cy - r * 0.55f, cx, cy, stroke)
            }
            MysteryWeapon.PLASMA_BROADSWORD, MysteryWeapon.RAZOR_WHIP -> {
                rectA.set(cx - r * 0.55f, cy - r * 0.55f, cx + r * 0.55f, cy + r * 0.55f)
                canvas.drawArc(rectA, -60f, 120f, false, stroke)
                canvas.drawArc(rectA, 120f, 120f, false, stroke)
            }
            else -> {
                canvas.drawCircle(cx, cy, r * 0.52f, stroke)
                canvas.drawCircle(cx, cy, r * 0.22f, fill)
            }
        }
    }
}
