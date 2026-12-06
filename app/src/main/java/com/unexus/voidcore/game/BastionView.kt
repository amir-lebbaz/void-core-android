package com.unexus.voidcore.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Clean, Zero-Clutter Tactical UI & Input View for VOID BASTION (Game 2).
 * Features: 4-item Top Bar, Visual Icon Wave Intel Strip, On-Tower Radial Build Wheel,
 * Fortress Meta Upgrades Modal, and Touch-and-Hold Commander Main Cannon.
 */
class BastionView(
    context: Context,
    private val upgrades: UpgradeSystem,
    private val audio: ProceduralAudio,
    private val onExitToMenu: () -> Unit
) : View(context), Choreographer.FrameCallback {

    private class HitBox {
        val rect = RectF()
        var action = 0
        var arg = 0
    }

    companion object {
        private const val ACT_BACK_MENU = 1
        private const val ACT_LAUNCH_WAVE = 2
        private const val ACT_TOGGLE_SPEED = 3
        private const val ACT_ORBITAL_BEAM = 4
        private const val ACT_SHIELD_OVERCHARGE = 5
        private const val ACT_OPEN_FORTIFY = 6
        private const val ACT_CLOSE_FORTIFY = 7
        private const val ACT_REPAIR_SCRAP = 8
        private const val ACT_UPGRADE_HULL = 9
        private const val ACT_UPGRADE_BARRICADE = 10
        private const val ACT_UPGRADE_STASIS = 11
        private const val ACT_UPGRADE_MINES = 12
        private const val ACT_UPGRADE_SCRAP_START = 13
        private const val ACT_UPGRADE_COMMANDER = 14
        private const val ACT_CYCLE_GARRISON = 15
        private const val ACT_UNLOCK_PAD = 16
        private const val ACT_NEXT_WAVE = 17
        private const val ACT_RETRY_WAVE = 18
    }

    private var safeTop = 24f
    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun sp(v: Float): Float = v * resources.displayMetrics.scaledDensity

    val engine = BastionEngine(context, upgrades, audio)
    private val renderer = BastionRenderer()
    private val uiFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val uiStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val tempRect = RectF()
    private val panelPath = Path()
    private val hitBoxes = Array(32) { HitBox() }
    private var hitBoxCount = 0

    // On-Tower Radial Build / Upgrade Wheel state (virtual 1280x720)
    private var radialSlotIdx = -1
    private var radialCx = 0f
    private var radialCy = 0f

    // Fortress Upgrades modal
    private var fortifyModalOpen = false

    // Touch tracking for quick-tap Focus Target vs hold Commander Cannon
    private var downTimeMs = 0L
    private var downVx = 0f
    private var downVy = 0f
    private var consumedByUi = false

    private var running = false
    private var lastNanos = 0L
    private var timeSec = 0f

    fun startLoop() {
        if (running) return
        running = true
        lastNanos = System.nanoTime()
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stopLoop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    fun destroyView() {
        stopLoop()
        renderer.release()
    }

    override fun onApplyWindowInsets(insets: android.view.WindowInsets): android.view.WindowInsets {
        val minInset = dp(12f)
        safeTop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            insets.getInsets(android.view.WindowInsets.Type.systemBars()).top.toFloat().coerceAtLeast(minInset)
        } else {
            @Suppress("DEPRECATION")
            insets.systemWindowInsetTop.toFloat().coerceAtLeast(minInset)
        }
        return super.onApplyWindowInsets(insets)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = ((frameTimeNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastNanos = frameTimeNanos
        timeSec += dt
        engine.worldWidth = BastionRenderer.VIRTUAL_W
        engine.worldHeight = BastionRenderer.VIRTUAL_H
        engine.update(dt)
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        hitBoxCount = 0
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)

        renderer.render(canvas, engine, w, h, timeSec, radialSlotIdx, radialCx, radialCy)
        drawTopHud(canvas, w)

        if (engine.statusBannerTimer > 0f && engine.statusBannerText != null) {
            val by = safeTop + dp(56f)
            renderer.buildChamferedRect(panelPath, w * 0.5f - dp(155f), by, w * 0.5f + dp(155f), by + dp(28f), 10f)
            uiFill.color = 0xDD0B1222.toInt(); canvas.drawPath(panelPath, uiFill)
            uiStroke.color = 0xFF10B981.toInt(); uiStroke.strokeWidth = 2f; canvas.drawPath(panelPath, uiStroke)
            renderer.drawText(canvas, engine.statusBannerText!!, w * 0.5f, by + dp(19f), sp(11.5f), 0xFF6EE7B7.toInt())
        }

        if (fortifyModalOpen) {
            drawFortifyModal(canvas, w, h)
            return
        }

        when (engine.phase) {
            BastionPhase.PREP -> drawPrepHud(canvas, w, h)
            BastionPhase.SIEGE -> drawSiegeHud(canvas, w, h)
            BastionPhase.WAVE_CLEAR -> drawOutcomeModal(canvas, w, h, true)
            BastionPhase.DEFEAT -> drawOutcomeModal(canvas, w, h, false)
        }
    }

    private fun drawTopHud(canvas: Canvas, w: Float) {
        val barH = safeTop + dp(46f)
        uiFill.color = 0xCC0A0F1E.toInt()
        canvas.drawRect(0f, 0f, w, barH, uiFill)

        val btnY = safeTop + dp(6f)
        val btnH = dp(32f)
        // 1. Pause / Menu
        drawBtn(canvas, dp(10f), btnY, dp(64f), btnH, "القائمة", 0xFF152238.toInt(), 0xFF00E5FF.toInt(), ACT_BACK_MENU, 0, sp(11f))

        // 2. Wave Progress Bar (WAVE X / 20)
        val waveProgW = min(dp(145f), w * 0.28f)
        val waveLeft = dp(82f)
        val waveFrac = if (engine.waveTotalEnemies > 0) (engine.waveKills.toFloat() / engine.waveTotalEnemies).coerceIn(0f, 1f) else 0f
        uiFill.color = 0xFF1E293B.toInt()
        canvas.drawRect(waveLeft, btnY, waveLeft + waveProgW, btnY + btnH, uiFill)
        uiFill.color = 0xFF00E5FF.toInt()
        canvas.drawRect(waveLeft, btnY, waveLeft + waveProgW * waveFrac, btnY + btnH, uiFill)
        uiStroke.color = 0xFF38BDF8.toInt(); uiStroke.strokeWidth = 1.6f
        canvas.drawRect(waveLeft, btnY, waveLeft + waveProgW, btnY + btnH, uiStroke)
        renderer.drawText(canvas, "موجة ${engine.currentWave}/20", waveLeft + waveProgW * 0.5f, btnY + dp(21f), sp(11.5f), Color.WHITE)

        // 3. Battle Scrap + Void Shards
        val curX = waveLeft + waveProgW + dp(14f)
        renderer.drawText(canvas, "خردة ${engine.battleScrap}   شظايا ${upgrades.voidShards}", curX + dp(68f), btnY + dp(21f), sp(11.5f), 0xFFFACC15.toInt())

        // 4. 1x / 2x Speed Toggle
        drawBtn(
            canvas, w - dp(72f), btnY, dp(62f), btnH, "${engine.battleSpeed}x",
            if (engine.battleSpeed == 2) 0xFFFACC15.toInt() else 0xFF152238.toInt(),
            0xFFFACC15.toInt(), ACT_TOGGLE_SPEED, 0, sp(12f),
            if (engine.battleSpeed == 2) 0xFF050811.toInt() else Color.WHITE
        )
    }

    private fun drawPrepHud(canvas: Canvas, w: Float, h: Float) {
        // Compact Visual Wave Intel Strip (Mini Enemy Silhouette Icons + Counts)
        val waveDef = BastionWaves.forWave(engine.currentWave)
        val stripY = safeTop + dp(52f)
        val stripW = min(dp(340f), w - dp(24f))
        val stripL = (w - stripW) * 0.5f
        renderer.buildChamferedRect(panelPath, stripL, stripY, stripL + stripW, stripY + dp(40f), 12f)
        uiFill.color = 0xDC0F172A.toInt(); canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFF38BDF8.toInt(); uiStroke.strokeWidth = 1.8f; canvas.drawPath(panelPath, uiStroke)

        val gCount = waveDef.groups.size.coerceAtLeast(1)
        val segW = stripW / gCount
        for (i in waveDef.groups.indices) {
            val g = waveDef.groups[i]
            val cx = stripL + segW * (i + 0.35f)
            val cy = stripY + dp(20f)
            val bmp = renderer.spriteCache.getEnemyBitmap(g.type)
            val ir = dp(13f)
            tempRect.set(cx - ir, cy - ir, cx + ir, cy + ir)
            canvas.drawBitmap(bmp, null, tempRect, null)
            renderer.drawText(canvas, "x${g.count}", cx + dp(24f), cy + dp(5f), sp(12f), Color.WHITE)
        }

        // Bottom-Left: FORTIFY Button
        val botY = h - dp(62f)
        drawBtn(canvas, dp(16f), botY, dp(136f), dp(46f), "تحصين وترقية", 0xDD0F172A.toInt(), 0xFF38BDF8.toInt(), ACT_OPEN_FORTIFY, 0, sp(12f))

        // Bottom-Right: Pulsing LAUNCH WAVE Button
        val pulse = (0.85f + 0.15f * sin(timeSec * 6f))
        val lW = dp(176f)
        drawBtn(canvas, w - dp(16f) - lW, botY, lW, dp(46f), "إطلاق الموجة", Color.argb((pulse * 255).toInt(), 16, 185, 129), Color.WHITE, ACT_LAUNCH_WAVE, 0, sp(14f), 0xFF050811.toInt())
    }

    private fun drawSiegeHud(canvas: Canvas, w: Float, h: Float) {
        val barY = h - dp(58f)
        val bw = min(dp(156f), w * 0.40f)
        val bh = dp(44f)
        val beamLbl = if (engine.orbitalTargetingActive) "اضغط للقصف"
        else if (engine.orbitalBeamCooldown <= 0f) "شعاع مداري"
        else "مداري ${engine.orbitalBeamCooldown.toInt()}ث"
        drawBtn(
            canvas, dp(14f), barY, bw, bh, beamLbl,
            if (engine.orbitalTargetingActive) 0xFF00E5FF.toInt() else 0xCC0F172A.toInt(),
            0xFF38BDF8.toInt(), ACT_ORBITAL_BEAM, 0, sp(12f),
            if (engine.orbitalTargetingActive) 0xFF050811.toInt() else Color.WHITE
        )

        val shLbl = if (engine.shieldOverchargeCooldown <= 0f) "شحن الحاجز"
        else "حاجز ${engine.shieldOverchargeCooldown.toInt()}ث"
        drawBtn(
            canvas, w - dp(14f) - bw, barY, bw, bh, shLbl,
            if (engine.shieldOverchargeCooldown <= 0f) 0xCC0F172A.toInt() else 0x880B0F1A.toInt(),
            0xFF22D3EE.toInt(), ACT_SHIELD_OVERCHARGE, 0, sp(12f)
        )
    }

    private fun drawFortifyModal(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xCC050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)
        val cw = min(dp(360f), w - dp(24f))
        val ch = min(dp(390f), h - dp(40f))
        val cl = (w - cw) * 0.5f
        val top = (h - ch) * 0.5f
        renderer.buildChamferedRect(panelPath, cl, top, cl + cw, top + ch, 16f)
        uiFill.color = 0xF00B1222.toInt(); canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFF00E5FF.toInt(); uiStroke.strokeWidth = 2.5f; canvas.drawPath(panelPath, uiStroke)

        renderer.drawText(canvas, "التحصينات الدائمة (شظايا ${upgrades.voidShards})", w * 0.5f, top + dp(28f), sp(14f), 0xFF38BDF8.toInt())

        val bw = (cw - dp(36f)) * 0.5f
        val bh = dp(44f)
        val rowY = top + dp(46f)
        val stepY = dp(52f)

        drawBtn(canvas, cl + dp(12f), rowY, bw, bh, "إصلاح الحاجز (خردة 40)", 0xFF152238.toInt(), 0xFF10B981.toInt(), ACT_REPAIR_SCRAP, 0, sp(10.5f))
        drawBtn(canvas, cl + dp(24f) + bw, rowY, bw, bh, "البطل: ${engine.garrisonClass.nameAr}", 0xFF152238.toInt(), engine.garrisonClass.accentColor, ACT_CYCLE_GARRISON, 0, sp(10.5f))

        val hullCost = BastionPricing.costForLevel(130, engine.hullLevel - 1)
        val barCost = BastionPricing.costForLevel(110, engine.barricadeLevel - 1)
        drawBtn(canvas, cl + dp(12f), rowY + stepY, bw, bh, "هيكل م${engine.hullLevel} ($hullCost شظية)", 0xFF152238.toInt(), 0xFF06B6D4.toInt(), ACT_UPGRADE_HULL, 0, sp(10.5f))
        drawBtn(canvas, cl + dp(24f) + bw, rowY + stepY, bw, bh, "حاجز م${engine.barricadeLevel} ($barCost شظية)", 0xFF152238.toInt(), 0xFF38BDF8.toInt(), ACT_UPGRADE_BARRICADE, 0, sp(10.5f))

        val staCost = BastionPricing.costForLevel(140, engine.stasisLevel)
        val minCost = BastionPricing.costForLevel(130, engine.minefieldLevel)
        drawBtn(canvas, cl + dp(12f), rowY + stepY * 2, bw, bh, "ركود م${engine.stasisLevel} ($staCost شظية)", 0xFF152238.toInt(), 0xFF22D3EE.toInt(), ACT_UPGRADE_STASIS, 0, sp(10.5f))
        drawBtn(canvas, cl + dp(24f) + bw, rowY + stepY * 2, bw, bh, "ألغام م${engine.minefieldLevel} ($minCost شظية)", 0xFF152238.toInt(), 0xFF14B8A6.toInt(), ACT_UPGRADE_MINES, 0, sp(10.5f))

        val scrapCost = BastionPricing.costForLevel(120, engine.startingScrapLevel)
        val cmdCost = BastionPricing.costForLevel(130, engine.commanderLevel - 1)
        drawBtn(canvas, cl + dp(12f), rowY + stepY * 3, bw, bh, "خردة بداية م${engine.startingScrapLevel} ($scrapCost)", 0xFF152238.toInt(), 0xFFFACC15.toInt(), ACT_UPGRADE_SCRAP_START, 0, sp(10f))
        drawBtn(canvas, cl + dp(24f) + bw, rowY + stepY * 3, bw, bh, "مدفع القائد م${engine.commanderLevel} ($cmdCost)", 0xFF152238.toInt(), 0xFF00E5FF.toInt(), ACT_UPGRADE_COMMANDER, 0, sp(10f))

        val pad3Lbl = if (engine.turretSlots[2].unlocked) "منصة #3 مفتوحة" else "فتح منصة #3 (${BastionPricing.costForLevel(120, 1)})"
        val pad4Lbl = if (engine.turretSlots[3].unlocked) "منصة #4 مفتوحة" else "فتح منصة #4 (${BastionPricing.costForLevel(120, 2)})"
        drawBtn(canvas, cl + dp(12f), rowY + stepY * 4, bw, bh, pad3Lbl, 0xFF152238.toInt(), 0xFFA855F7.toInt(), ACT_UNLOCK_PAD, 2, sp(10f))
        drawBtn(canvas, cl + dp(24f) + bw, rowY + stepY * 4, bw, bh, pad4Lbl, 0xFF152238.toInt(), 0xFFA855F7.toInt(), ACT_UNLOCK_PAD, 3, sp(10f))

        drawBtn(canvas, cl + dp(24f), top + ch - dp(54f), cw - dp(48f), dp(42f), "إغلاق", 0xFF1E293B.toInt(), 0xFF64748B.toInt(), ACT_CLOSE_FORTIFY, 0, sp(13f))
    }

    private fun drawOutcomeModal(canvas: Canvas, w: Float, h: Float, victory: Boolean) {
        uiFill.color = 0xCC050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)
        val cw = min(dp(340f), w - dp(32f))
        val ch = dp(230f)
        val cl = (w - cw) * 0.5f
        val top = (h - ch) * 0.5f
        renderer.buildChamferedRect(panelPath, cl, top, cl + cw, top + ch, 18f)
        uiFill.color = 0xEE0B1222.toInt(); canvas.drawPath(panelPath, uiFill)
        uiStroke.color = if (victory) 0xFF10B981.toInt() else 0xFFFF2A4B.toInt()
        uiStroke.strokeWidth = 3f; canvas.drawPath(panelPath, uiStroke)

        val title = if (victory) "تم صد الموجة ${engine.currentWave}!" else "سقط الحصن في الموجة ${engine.currentWave}"
        renderer.drawText(canvas, title, w * 0.5f, top + dp(44f), sp(16f), uiStroke.color)
        if (victory && engine.currentWave < 20) {
            drawBtn(canvas, cl + dp(22f), top + dp(76f), cw - dp(44f), dp(48f), "الموجة التالية (${engine.currentWave + 1})", 0xFF10B981.toInt(), Color.WHITE, ACT_NEXT_WAVE, 0, sp(14f), 0xFF050811.toInt())
        } else {
            drawBtn(canvas, cl + dp(22f), top + dp(76f), cw - dp(44f), dp(48f), "إعادة المحاولة / التطوير", 0xFF06B6D4.toInt(), Color.WHITE, ACT_RETRY_WAVE, 0, sp(14f), 0xFF050811.toInt())
        }
        drawBtn(canvas, cl + dp(22f), top + dp(142f), cw - dp(44f), dp(44f), "العودة للقائمة الرئيسية", 0xFF152238.toInt(), 0xFF64748B.toInt(), ACT_BACK_MENU, 0, sp(13f))
    }

    private fun drawBtn(canvas: Canvas, l: Float, t: Float, bw: Float, bh: Float, text: String, bg: Int, border: Int, act: Int, arg: Int, ts: Float, tc: Int = Color.WHITE) {
        renderer.buildChamferedRect(panelPath, l, t, l + bw, t + bh, 10f)
        uiFill.color = bg; canvas.drawPath(panelPath, uiFill)
        uiStroke.color = border; uiStroke.strokeWidth = 2f; canvas.drawPath(panelPath, uiStroke)
        renderer.drawText(canvas, text, l + bw * 0.5f, t + bh * 0.62f, ts, tc)
        if (hitBoxCount < hitBoxes.size) {
            val hb = hitBoxes[hitBoxCount++]
            hb.rect.set(l, t, l + bw, t + bh); hb.action = act; hb.arg = arg
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        val vx = BastionRenderer.screenToVirtualX(x, w, h)
        val vy = BastionRenderer.screenToVirtualY(y, w, h)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                consumedByUi = false
                for (i in 0 until hitBoxCount) {
                    val hb = hitBoxes[i]
                    if (hb.rect.contains(x, y)) {
                        handleAction(hb.action, hb.arg)
                        consumedByUi = true
                        return true
                    }
                }
                if (fortifyModalOpen) return true

                // 1. Check On-Tower Radial Build Wheel
                if (radialSlotIdx in 0 until BastionEngine.MAX_TURRETS) {
                    val slot = engine.turretSlots[radialSlotIdx]
                    if (slot.type == null) {
                        val dirsX = floatArrayOf(0f, 92f, 0f, -92f)
                        val dirsY = floatArrayOf(-92f, 0f, 92f, 0f)
                        val types = BastionTurretType.entries
                        for (i in types.indices) {
                            if (hypot(vx - (radialCx + dirsX[i]), vy - (radialCy + dirsY[i])) <= 42f) {
                                engine.installOrUpgradeTurret(radialSlotIdx, types[i])
                                radialSlotIdx = -1
                                consumedByUi = true
                                return true
                            }
                        }
                    } else {
                        if (hypot(vx - radialCx, vy - (radialCy - 92f)) <= 42f) {
                            engine.installOrUpgradeTurret(radialSlotIdx, slot.type)
                            radialSlotIdx = -1
                            consumedByUi = true
                            return true
                        }
                        if (hypot(vx - (radialCx + 92f), vy - radialCy) <= 42f) {
                            engine.cycleTurretPriority(radialSlotIdx)
                            consumedByUi = true
                            return true
                        }
                        if (hypot(vx - radialCx, vy - (radialCy + 92f)) <= 42f) {
                            engine.sellTurret(radialSlotIdx)
                            radialSlotIdx = -1
                            consumedByUi = true
                            return true
                        }
                    }
                    radialSlotIdx = -1
                    consumedByUi = true
                    return true
                }

                // 2. Check Tap on any of the 4 Turret Pads
                for (i in 0 until BastionEngine.MAX_TURRETS) {
                    val tx = engine.turretX(i)
                    val ty = engine.turretY(i, BastionRenderer.VIRTUAL_H)
                    if (hypot(vx - tx, vy - ty) <= 42f) {
                        val slot = engine.turretSlots[i]
                        if (!slot.unlocked) {
                            if (!engine.unlockTurretSlot(i)) {
                                fortifyModalOpen = true
                            }
                        } else {
                            radialSlotIdx = i
                            radialCx = tx.coerceIn(130f, 1150f)
                            radialCy = ty.coerceIn(140f, 580f)
                            audio.hapticTick()
                        }
                        consumedByUi = true
                        return true
                    }
                }

                // 3. Siege Phase: Orbital Targeting OR Commander Cannon Hold + Quick-Tap Focus
                if (engine.phase == BastionPhase.SIEGE) {
                    if (engine.orbitalTargetingActive) {
                        engine.triggerOrbitalBeam(vx, vy)
                        consumedByUi = true
                    } else {
                        downTimeMs = System.currentTimeMillis()
                        downVx = vx
                        downVy = vy
                        engine.setCommanderAim(vx, vy, holding = true)
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (!consumedByUi && engine.phase == BastionPhase.SIEGE && engine.commanderHolding) {
                    engine.setCommanderAim(vx, vy, holding = true)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!consumedByUi && engine.phase == BastionPhase.SIEGE && engine.commanderHolding) {
                    val elapsed = System.currentTimeMillis() - downTimeMs
                    if (elapsed < 180L && hypot(vx - downVx, vy - downVy) < 28f) {
                        engine.focusTargetAt(vx, vy)
                    }
                    engine.setCommanderAim(vx, vy, holding = false)
                }
            }
        }
        return true
    }

    private fun handleAction(act: Int, arg: Int) {
        when (act) {
            ACT_BACK_MENU -> onExitToMenu()
            ACT_LAUNCH_WAVE -> { radialSlotIdx = -1; engine.launchWave() }
            ACT_TOGGLE_SPEED -> engine.toggleSpeed()
            ACT_ORBITAL_BEAM -> if (engine.orbitalBeamCooldown <= 0f) engine.orbitalTargetingActive = !engine.orbitalTargetingActive
            ACT_SHIELD_OVERCHARGE -> engine.triggerShieldOvercharge()
            ACT_OPEN_FORTIFY -> { radialSlotIdx = -1; fortifyModalOpen = true }
            ACT_CLOSE_FORTIFY -> fortifyModalOpen = false
            ACT_REPAIR_SCRAP -> engine.repairBarricadeWithScrap()
            ACT_UPGRADE_HULL -> engine.upgradeHull()
            ACT_UPGRADE_BARRICADE -> engine.upgradeBarricade()
            ACT_UPGRADE_STASIS -> engine.upgradeStasis()
            ACT_UPGRADE_MINES -> engine.upgradeMinefield()
            ACT_UPGRADE_SCRAP_START -> engine.upgradeStartingScrap()
            ACT_UPGRADE_COMMANDER -> engine.upgradeCommanderCannon()
            ACT_CYCLE_GARRISON -> engine.cycleGarrisonHero()
            ACT_UNLOCK_PAD -> engine.unlockTurretSlot(arg)
            ACT_NEXT_WAVE -> { radialSlotIdx = -1; engine.startPrepForWave(min(20, engine.currentWave + 1)) }
            ACT_RETRY_WAVE -> { radialSlotIdx = -1; engine.startPrepForWave(engine.currentWave) }
        }
    }
}
