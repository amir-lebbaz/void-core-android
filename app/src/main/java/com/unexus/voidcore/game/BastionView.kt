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
import kotlin.math.max
import kotlin.math.min

/**
 * Isolated Tactical UI & Input View for VOID BASTION (Game 2).
 * Zero joystick: Prep Phase Wave Intel & Turret Customization -> Siege Phase Tap-to-Focus & Active Skills.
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
        private const val ACT_SELECT_SLOT = 6
        private const val ACT_INSTALL_TURRET = 7
        private const val ACT_UPGRADE_HULL = 8
        private const val ACT_UPGRADE_BARRICADE = 9
        private const val ACT_UPGRADE_STASIS = 10
        private const val ACT_UPGRADE_MINES = 11
        private const val ACT_CYCLE_GARRISON = 12
        private const val ACT_NEXT_WAVE = 13
        private const val ACT_RETRY_WAVE = 14
        private const val ACT_CYCLE_PRIORITY = 15
        private const val ACT_SELL_TURRET = 16
    }

    private var safeTop = 36f
    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun sp(v: Float): Float = v * resources.displayMetrics.scaledDensity

    val engine = BastionEngine(context, upgrades, audio)
    private val renderer = BastionRenderer()
    private val uiFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val uiStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val panelPath = Path()
    private val hitBoxes = Array(32) { HitBox() }
    private var hitBoxCount = 0

    private var selectedSlotIdx = 0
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
        val minInset = dp(16f)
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
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        hitBoxCount = 0

        renderer.render(canvas, engine, w, h, timeSec)
        drawTopHud(canvas, w)

        when (engine.phase) {
            BastionPhase.PREP -> drawPrepPanel(canvas, w, h)
            BastionPhase.SIEGE -> drawSiegeControls(canvas, w, h)
            BastionPhase.WAVE_CLEAR -> drawOutcomeModal(canvas, w, h, true)
            BastionPhase.DEFEAT -> drawOutcomeModal(canvas, w, h, false)
        }
    }

    private fun drawTopHud(canvas: Canvas, w: Float) {
        val hudBottom = safeTop + dp(52f)
        uiFill.color = 0xDD0B0F1A.toInt()
        canvas.drawRect(0f, 0f, w, hudBottom, uiFill)

        val btnY = safeTop + dp(4f)
        val btnH = dp(26f)
        drawBtn(canvas, 20f, btnY, dp(64f), btnH, "القائمة", 0xFF152238.toInt(), 0xFF06B6D4.toInt(), ACT_BACK_MENU, 0, sp(11f))
        val waveDef = BastionWaves.forWave(engine.currentWave)
        renderer.drawText(canvas, waveDef.titleAr, w * 0.5f, safeTop + dp(20f), sp(13f), if (waveDef.isBossWave) 0xFFFF2A4B.toInt() else 0xFFFACC15.toInt())
        renderer.drawText(
            canvas,
            "الحصن: ${engine.bastionHp.toInt()}/${engine.bastionMaxHp.toInt()}  •  الحاجز: ${engine.barricadeHp.toInt()}  •  🔮 ${upgrades.voidShards}",
            w * 0.5f, safeTop + dp(41f), sp(10.5f), Color.WHITE
        )
        drawBtn(
            canvas, w - 20f - dp(62f), btnY, dp(62f), btnH, "${engine.battleSpeed}x سرعة",
            if (engine.battleSpeed == 2) 0xFFFACC15.toInt() else 0xFF152238.toInt(),
            0xFFFACC15.toInt(), ACT_TOGGLE_SPEED, 0, sp(10.5f),
            if (engine.battleSpeed == 2) 0xFF050811.toInt() else Color.WHITE
        )
    }

    private fun drawPrepPanel(canvas: Canvas, w: Float, h: Float) {
        val waveDef = BastionWaves.forWave(engine.currentWave)
        val intelTop = safeTop + dp(58f)
        // Wave Intel Banner
        renderer.buildChamferedRect(panelPath, 24f, intelTop, w - 24f, intelTop + dp(34f), 14f)
        uiFill.color = 0xE60F172A.toInt(); canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFF38BDF8.toInt(); uiStroke.strokeWidth = 2f; canvas.drawPath(panelPath, uiStroke)
        renderer.drawText(canvas, "استخبارات الموجة: ${waveDef.intelAr}", w * 0.5f, intelTop + dp(22f), sp(10.5f), 0xFFBAE6FD.toInt())

        // Bottom Tactical Customization Deck
        val top = h - 456f
        renderer.buildChamferedRect(panelPath, 18f, top, w - 18f, h - 18f, 18f)
        uiFill.color = 0xEE0B1222.toInt(); canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFF06B6D4.toInt(); uiStroke.strokeWidth = 2.5f; canvas.drawPath(panelPath, uiStroke)

        // Row 1: 6 Turret Hardpoint Selectors
        val slotW = (w - 84f) / 6f
        for (i in 0 until 6) {
            val sx = 28f + i * (slotW + 5.5f)
            val slot = engine.turretSlots[i]
            val ocTag = if (slot.level >= 3) "⚡" else ""
            val lbl = if (!slot.unlocked) "🔒#${i + 1}" else "${slot.type?.nameAr?.take(4) ?: "فارغ"} م${slot.level}$ocTag"
            val border = if (selectedSlotIdx == i) 0xFFFACC15.toInt() else 0xFF38BDF8.toInt()
            drawBtn(canvas, sx, top + 14f, slotW, 48f, lbl, if (selectedSlotIdx == i) 0xFF1E293B.toInt() else 0xFF0F172A.toInt(), border, ACT_SELECT_SLOT, i, 12.5f)
        }

        // Row 1b: Priority & Sell Controls for Selected Turret
        val selSlot = engine.turretSlots[selectedSlotIdx]
        if (selSlot.unlocked && selSlot.type != null) {
            val halfW = (w - 68f) * 0.5f
            drawBtn(
                canvas, 28f, top + 70f, halfW, 40f,
                "🎯 الأولوية: ${selSlot.priority.labelAr}",
                0xFF152238.toInt(), 0xFF38BDF8.toInt(), ACT_CYCLE_PRIORITY, selectedSlotIdx, 14f
            )
            drawBtn(
                canvas, 40f + halfW, top + 70f, halfW, 40f,
                "♻️ بيع البرج (استرداد 80%)",
                0xFF2A1215.toInt(), 0xFFFF7A00.toInt(), ACT_SELL_TURRET, selectedSlotIdx, 14f
            )
        } else {
            val statusTxt = if (!selSlot.unlocked) "منصة مقفلة — اختر برجاً لفتحها وتركيبه فوراً" else "منصة فارغة — اختر برجاً للتركيب"
            renderer.drawText(canvas, statusTxt, w * 0.5f, top + 96f, 15f, 0xFF94A3B8.toInt())
        }

        // Row 2: 4 Turret Types (Install / Upgrade on selected slot)
        val tTypes = BastionTurretType.entries
        val tW = (w - 80f) / 4f
        for (i in tTypes.indices) {
            val tt = tTypes[i]
            val tx = 28f + i * (tW + 8f)
            val cost = if (!selSlot.unlocked) BastionPricing.costForLevel(120, selectedSlotIdx - 1)
            else if (selSlot.type == tt) BastionPricing.costForLevel(tt.baseCost, selSlot.level)
            else tt.baseCost
            val lbl = if (!selSlot.unlocked) "فتح ${tt.nameAr.take(5)} 🔮$cost" else if (selSlot.type == tt) "ترقية ${tt.nameAr} 🔮$cost" else "${tt.nameAr} 🔮$cost"
            drawBtn(canvas, tx, top + 120f, tW, 62f, lbl, 0xFF152238.toInt(), tt.color, ACT_INSTALL_TURRET, i, 12.5f)
        }

        // Row 3: Fortifications + Garrison Hero
        val fW = (w - 92f) / 5f
        val hullCost = BastionPricing.costForLevel(130, engine.hullLevel - 1)
        val barCost = BastionPricing.costForLevel(110, engine.barricadeLevel - 1)
        val staCost = BastionPricing.costForLevel(140, engine.stasisLevel)
        val minCost = BastionPricing.costForLevel(130, engine.minefieldLevel)
        drawBtn(canvas, 28f, top + 194f, fW, 62f, "هيكل م${engine.hullLevel}\n🔮$hullCost", 0xFF152238.toInt(), 0xFF06B6D4.toInt(), ACT_UPGRADE_HULL, 0, 12.5f)
        drawBtn(canvas, 28f + (fW + 9f), top + 194f, fW, 62f, "حاجز م${engine.barricadeLevel}\n🔮$barCost", 0xFF152238.toInt(), 0xFF38BDF8.toInt(), ACT_UPGRADE_BARRICADE, 0, 12.5f)
        drawBtn(canvas, 28f + (fW + 9f) * 2f, top + 194f, fW, 62f, "ركود م${engine.stasisLevel}\n🔮$staCost", 0xFF152238.toInt(), 0xFF22D3EE.toInt(), ACT_UPGRADE_STASIS, 0, 12.5f)
        drawBtn(canvas, 28f + (fW + 9f) * 3f, top + 194f, fW, 62f, "ألغام م${engine.minefieldLevel}\n🔮$minCost", 0xFF152238.toInt(), 0xFF14B8A6.toInt(), ACT_UPGRADE_MINES, 0, 12.5f)
        drawBtn(canvas, 28f + (fW + 9f) * 4f, top + 194f, fW, 62f, "البطل:\n${engine.garrisonClass.nameAr}", 0xFF152238.toInt(), engine.garrisonClass.accentColor, ACT_CYCLE_GARRISON, 0, 12.5f)

        // Row 4: LAUNCH WAVE
        drawBtn(canvas, 36f, top + 272f, w - 72f, 82f, "🚀 إطلاق الموجة ${engine.currentWave} (LAUNCH WAVE)", 0xFF10B981.toInt(), Color.WHITE, ACT_LAUNCH_WAVE, 0, 24f, 0xFF050811.toInt())
    }

    private fun drawSiegeControls(canvas: Canvas, w: Float, h: Float) {
        val barY = h - 118f
        val beamLbl = if (engine.orbitalTargetingActive) "🎯 اضغط على العدو للقصف"
        else if (engine.orbitalBeamCooldown <= 0f) "☄️ شعاع مداري (جاهز)"
        else "☄️ شعاع مداري (${engine.orbitalBeamCooldown.toInt()}ث)"
        drawBtn(
            canvas, 28f, barY, w * 0.46f, 82f, beamLbl,
            if (engine.orbitalTargetingActive) 0xFF06B6D4.toInt() else 0xDD0F172A.toInt(),
            0xFF38BDF8.toInt(), ACT_ORBITAL_BEAM, 0, 18f,
            if (engine.orbitalTargetingActive) 0xFF050811.toInt() else Color.WHITE
        )

        val shLbl = if (engine.shieldOverchargeCooldown <= 0f) "🛡️ شحن الحاجز (+40%)"
        else "🛡️ شحن الحاجز (${engine.shieldOverchargeCooldown.toInt()}ث)"
        drawBtn(
            canvas, w - 28f - w * 0.46f, barY, w * 0.46f, 82f, shLbl,
            if (engine.shieldOverchargeCooldown <= 0f) 0xDD0F172A.toInt() else 0xAA0B0F1A.toInt(),
            0xFF22D3EE.toInt(), ACT_SHIELD_OVERCHARGE, 0, 18f
        )
    }

    private fun drawOutcomeModal(canvas: Canvas, w: Float, h: Float, victory: Boolean) {
        uiFill.color = 0xCC050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)
        val cw = min(600f, w - 56f)
        val cl = (w - cw) * 0.5f
        val top = h * 0.25f
        renderer.buildChamferedRect(panelPath, cl, top, cl + cw, top + 360f, 22f)
        uiFill.color = 0xEE0B1222.toInt(); canvas.drawPath(panelPath, uiFill)
        uiStroke.color = if (victory) 0xFF10B981.toInt() else 0xFFFF2A4B.toInt()
        uiStroke.strokeWidth = 3.5f; canvas.drawPath(panelPath, uiStroke)

        val title = if (victory) "تم صد الموجة ${engine.currentWave}! 🏆" else "سقط الحصن في الموجة ${engine.currentWave}"
        renderer.drawText(canvas, title, w * 0.5f, top + 74f, 32f, if (victory) 0xFF10B981.toInt() else 0xFFFF2A4B.toInt())
        if (victory && engine.currentWave < 20) {
            drawBtn(canvas, cl + 32f, top + 132f, cw - 64f, 78f, "الموجة التالية (${engine.currentWave + 1})", 0xFF10B981.toInt(), Color.WHITE, ACT_NEXT_WAVE, 0, 24f, 0xFF050811.toInt())
        } else {
            drawBtn(canvas, cl + 32f, top + 132f, cw - 64f, 78f, "إعادة المحاولة / التطوير", 0xFF06B6D4.toInt(), Color.WHITE, ACT_RETRY_WAVE, 0, 24f, 0xFF050811.toInt())
        }
        drawBtn(canvas, cl + 32f, top + 234f, cw - 64f, 68f, "العودة للقائمة الرئيسية", 0xFF152238.toInt(), 0xFF64748B.toInt(), ACT_BACK_MENU, 0, 21f)
    }

    private fun drawBtn(canvas: Canvas, l: Float, t: Float, bw: Float, bh: Float, text: String, bg: Int, border: Int, act: Int, arg: Int, ts: Float, tc: Int = Color.WHITE) {
        renderer.buildChamferedRect(panelPath, l, t, l + bw, t + bh, 12f)
        uiFill.color = bg; canvas.drawPath(panelPath, uiFill)
        uiStroke.color = border; uiStroke.strokeWidth = 2.2f; canvas.drawPath(panelPath, uiStroke)
        val lines = text.split("\n")
        if (lines.size == 2) {
            renderer.drawText(canvas, lines[0], l + bw * 0.5f, t + bh * 0.42f, ts, tc)
            renderer.drawText(canvas, lines[1], l + bw * 0.5f, t + bh * 0.78f, ts, tc)
        } else {
            renderer.drawText(canvas, text, l + bw * 0.5f, t + bh * 0.62f, ts, tc)
        }
        if (hitBoxCount < hitBoxes.size) {
            val hb = hitBoxes[hitBoxCount++]
            hb.rect.set(l, t, l + bw, t + bh); hb.action = act; hb.arg = arg
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_UP) return true
        val x = event.x
        val y = event.y
        for (i in 0 until hitBoxCount) {
            val hb = hitBoxes[i]
            if (hb.rect.contains(x, y)) {
                handleAction(hb.action, hb.arg)
                return true
            }
        }
        if (engine.phase == BastionPhase.SIEGE && width > 0 && height > 0) {
            val worldX = BastionRenderer.screenToVirtualX(x, width.toFloat(), height.toFloat())
            val worldY = BastionRenderer.screenToVirtualY(y, width.toFloat(), height.toFloat())
            if (engine.orbitalTargetingActive) {
                engine.triggerOrbitalBeam(worldX, worldY)
            } else {
                engine.focusTargetAt(worldX, worldY)
            }
        }
        return true
    }

    private fun handleAction(act: Int, arg: Int) {
        when (act) {
            ACT_BACK_MENU -> onExitToMenu()
            ACT_LAUNCH_WAVE -> engine.launchWave()
            ACT_TOGGLE_SPEED -> engine.toggleSpeed()
            ACT_ORBITAL_BEAM -> if (engine.orbitalBeamCooldown <= 0f) engine.orbitalTargetingActive = !engine.orbitalTargetingActive
            ACT_SHIELD_OVERCHARGE -> engine.triggerShieldOvercharge()
            ACT_SELECT_SLOT -> { selectedSlotIdx = arg; audio.hapticTick() }
            ACT_INSTALL_TURRET -> BastionTurretType.entries.getOrNull(arg)?.let { engine.installOrUpgradeTurret(selectedSlotIdx, it) }
            ACT_UPGRADE_HULL -> engine.upgradeHull()
            ACT_UPGRADE_BARRICADE -> engine.upgradeBarricade()
            ACT_UPGRADE_STASIS -> engine.upgradeStasis()
            ACT_UPGRADE_MINES -> engine.upgradeMinefield()
            ACT_CYCLE_GARRISON -> engine.cycleGarrisonHero()
            ACT_NEXT_WAVE -> engine.startPrepForWave(min(20, engine.currentWave + 1))
            ACT_RETRY_WAVE -> engine.startPrepForWave(engine.currentWave)
            ACT_CYCLE_PRIORITY -> engine.cycleTurretPriority(arg)
            ACT_SELL_TURRET -> engine.sellTurret(arg)
        }
    }
}
