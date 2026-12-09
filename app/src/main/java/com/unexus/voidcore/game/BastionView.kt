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
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Full-Screen Portrait Tactical UI & 4-Level Touch Priority Arbiter for VOID BASTION (Game 2).
 * Zero emojis, zero per-frame allocations, WindowInsets safe padding, Wave 1 onboarding,
 * and clean resetWaveState() / resetSessionState() boundaries.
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

        const val TOUCH_PRIO_UI = 0
        const val TOUCH_PRIO_ORBITAL = 1
        const val TOUCH_PRIO_WHEEL = 2
        const val TOUCH_PRIO_PAD = 3
        const val TOUCH_PRIO_CANNON = 4
    }

    private var safeTop = 24f
    private var safeBottom = 16f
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
    val uiMetrics = UiMetrics()

    // On-Wall Radial Build / Upgrade Wheel state (virtual 720xVH)
    internal var radialSlotIdx = -1
    internal var radialCx = 0f
    internal var radialCy = 0f

    // Fortress Upgrades modal
    private var fortifyModalOpen = false

    // Touch tracking for quick-tap Focus Target (<150ms & <18dp) vs hold Commander Cannon
    private var downTimeMs = 0L
    private var downScreenX = 0f
    private var downScreenY = 0f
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
        val minTop = dp(12f)
        val minBot = dp(8f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val sys = insets.getInsets(android.view.WindowInsets.Type.systemBars())
            safeTop = sys.top.toFloat().coerceAtLeast(minTop)
            safeBottom = sys.bottom.toFloat().coerceAtLeast(minBot)
        } else {
            @Suppress("DEPRECATION")
            safeTop = insets.systemWindowInsetTop.toFloat().coerceAtLeast(minTop)
            @Suppress("DEPRECATION")
            safeBottom = insets.systemWindowInsetBottom.toFloat().coerceAtLeast(minBot)
        }
        return super.onApplyWindowInsets(insets)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = ((frameTimeNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastNanos = frameTimeNanos
        timeSec += dt

        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        uiMetrics.update(w, h, resources.displayMetrics.density, resources.displayMetrics.scaledDensity, upgrades.hudScale)
        val scale = BastionRenderer.computeScale(w, h)
        engine.worldWidth = BastionRenderer.VIRTUAL_W
        engine.worldHeight = BastionRenderer.computeVirtualHeight(w, h)
        engine.safeTopVirtual = safeTop / scale
        engine.safeBottomVirtual = safeBottom / scale

        engine.update(dt)
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        hitBoxCount = 0
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        uiMetrics.update(w, h, resources.displayMetrics.density, resources.displayMetrics.scaledDensity, upgrades.hudScale)

        renderer.render(canvas, engine, w, h, timeSec, radialSlotIdx, radialCx, radialCy, uiMetrics)
        drawTopHud(canvas, w)

        val headerBottom = safeTop + max(dp(50f), uiMetrics.hudBtnHeight) + max(dp(34f), uiMetrics.minTextPx + dp(14f)) + dp(14f)
        if (engine.statusBannerTimer > 0f && engine.statusBannerText != null) {
            val by = headerBottom
            val minTxt = max(uiMetrics.minTextPx, sp(13f))
            renderer.buildChamferedRect(panelPath, w * 0.5f - dp(165f), by, w * 0.5f + dp(165f), by + dp(34f), 10f)
            uiFill.color = 0xDD0B1222.toInt(); canvas.drawPath(panelPath, uiFill)
            uiStroke.color = 0xFF10B981.toInt(); uiStroke.strokeWidth = 2f; canvas.drawPath(panelPath, uiStroke)
            renderer.drawText(canvas, engine.statusBannerText!!, w * 0.5f, by + dp(23f), minTxt, 0xFF6EE7B7.toInt())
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
        val row1H = max(dp(50f), uiMetrics.hudBtnHeight)
        val row2H = max(dp(34f), uiMetrics.minTextPx + dp(14f))
        val minTxt = max(uiMetrics.minTextPx, sp(13f))
        val barH = safeTop + row1H + row2H + dp(10f)
        uiFill.color = 0xCC0A0F1E.toInt()
        canvas.drawRect(0f, 0f, w, barH, uiFill)

        // Row 1 (<= 3 items, >= 50dp height): Menu | Wave Progress | 1x/2x Speed
        val btnY = safeTop + dp(4f)
        val menuW = dp(86f)
        val speedW = dp(76f)
        drawBtn(canvas, dp(8f), btnY, menuW, row1H, "القائمة", 0xFF152238.toInt(), 0xFF00E5FF.toInt(), ACT_BACK_MENU, 0, minTxt)

        val waveLeft = dp(102f)
        val waveRight = w - speedW - dp(16f)
        val waveProgW = max(dp(110f), waveRight - waveLeft)
        val waveFrac = if (engine.waveTotalEnemies > 0) (engine.waveKills.toFloat() / engine.waveTotalEnemies).coerceIn(0f, 1f) else 0f
        uiFill.color = 0xFF1E293B.toInt()
        canvas.drawRect(waveLeft, btnY, waveLeft + waveProgW, btnY + row1H, uiFill)
        uiFill.color = 0xFF00E5FF.toInt()
        canvas.drawRect(waveLeft, btnY, waveLeft + waveProgW * waveFrac, btnY + row1H, uiFill)
        uiStroke.color = 0xFF38BDF8.toInt(); uiStroke.strokeWidth = 1.6f
        canvas.drawRect(waveLeft, btnY, waveLeft + waveProgW, btnY + row1H, uiStroke)
        renderer.drawText(canvas, "موجة ${engine.currentWave}/20", waveLeft + waveProgW * 0.5f, btnY + row1H * 0.62f, minTxt, Color.WHITE)

        drawBtn(
            canvas, w - speedW - dp(8f), btnY, speedW, row1H, "${engine.battleSpeed}x",
            if (engine.battleSpeed == 2) 0xFFFACC15.toInt() else 0xFF152238.toInt(),
            0xFFFACC15.toInt(), ACT_TOGGLE_SPEED, 0, minTxt,
            if (engine.battleSpeed == 2) 0xFF050811.toInt() else Color.WHITE
        )

        // Row 2: Battle Scrap + Void Shards
        val row2Cy = btnY + row1H + row2H * 0.54f
        val scrapX = w * 0.30f
        VectorIconRenderer.drawIcon(canvas, VectorIconKind.SCRAP, scrapX, row2Cy, dp(16f), 0xFFFACC15.toInt(), uiFill, uiStroke, panelPath)
        renderer.drawText(canvas, "${engine.battleScrap}", scrapX + dp(30f), row2Cy + minTxt * 0.34f, minTxt, 0xFFFACC15.toInt())

        val shardX = w * 0.64f
        VectorIconRenderer.drawIcon(canvas, VectorIconKind.SHARDS, shardX, row2Cy, dp(16f), 0xFFA855F7.toInt(), uiFill, uiStroke, panelPath)
        renderer.drawText(canvas, "${upgrades.voidShards}", shardX + dp(30f), row2Cy + minTxt * 0.34f, minTxt, 0xFFE9D5FF.toInt())
    }

    private fun drawPrepHud(canvas: Canvas, w: Float, h: Float) {
        // Compact Visual Wave Intel Strip (Mini Enemy Silhouette Icons + Counts)
        val waveDef = BastionWaves.forWave(engine.currentWave)
        val row1H = max(dp(50f), uiMetrics.hudBtnHeight)
        val row2H = max(dp(34f), uiMetrics.minTextPx + dp(14f))
        val stripY = safeTop + row1H + row2H + dp(14f)
        val stripW = min(dp(340f), w - dp(20f))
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

        // Wave 1 Non-Blocking Onboarding: gentle pulsing arrow pointing at Pad 1 (+)
        if (engine.currentWave == 1 && !engine.onboardingPadBuilt && radialSlotIdx < 0) {
            val scale = BastionRenderer.computeScale(w, h)
            val padX = engine.turretX(0) * scale
            val padY = engine.turretY(0) * scale
            val bob = sin(timeSec * 5f) * dp(6f)
            val tipY = padY - dp(28f) + bob
            uiStroke.color = 0xFF00E5FF.toInt()
            uiStroke.strokeWidth = dp(2.8f)
            canvas.drawLine(padX, tipY - dp(24f), padX, tipY, uiStroke)
            canvas.drawLine(padX - dp(8f), tipY - dp(10f), padX, tipY, uiStroke)
            canvas.drawLine(padX + dp(8f), tipY - dp(10f), padX, tipY, uiStroke)
            renderer.drawText(canvas, "اضغط هنا للبناء", padX + dp(34f), tipY - dp(30f), sp(11f), 0xFF66E8FF.toInt())
        }

        val botH = maxOf(dp(50f), uiMetrics.hudBtnHeight)
        val botY = h - safeBottom - botH - dp(8f)
        drawBtn(canvas, dp(12f), botY, dp(148f), botH, "تحصين وترقية", 0xDD0F172A.toInt(), 0xFF38BDF8.toInt(), ACT_OPEN_FORTIFY, 0, maxOf(uiMetrics.minTextPx, sp(13.5f)))

        val pulse = (0.85f + 0.15f * sin(timeSec * 6f))
        val lW = dp(184f)
        drawBtn(canvas, w - dp(12f) - lW, botY, lW, botH, "إطلاق الموجة", Color.argb((pulse * 255).toInt(), 16, 185, 129), Color.WHITE, ACT_LAUNCH_WAVE, 0, maxOf(uiMetrics.primaryBtnTextPx, sp(15f)), 0xFF050811.toInt())
    }

    private fun drawSiegeHud(canvas: Canvas, w: Float, h: Float) {
        val bh = maxOf(dp(50f), uiMetrics.hudBtnHeight)
        val barY = h - safeBottom - bh - dp(8f)
        val bw = min(dp(164f), w * 0.43f)
        val beamLbl = if (engine.orbitalTargetingActive) "اضغط للقصف"
        else if (engine.orbitalBeamCooldown <= 0f) "شعاع مداري"
        else "مداري ${engine.orbitalBeamCooldown.toInt()}ث"
        drawBtn(
            canvas, dp(12f), barY, bw, bh, beamLbl,
            if (engine.orbitalTargetingActive) 0xFF00E5FF.toInt() else 0xCC0F172A.toInt(),
            0xFF38BDF8.toInt(), ACT_ORBITAL_BEAM, 0, maxOf(uiMetrics.minTextPx, sp(13.5f)),
            if (engine.orbitalTargetingActive) 0xFF050811.toInt() else Color.WHITE
        )

        val shLbl = if (engine.shieldOverchargeCooldown <= 0f) "شحن الحاجز"
        else "حاجز ${engine.shieldOverchargeCooldown.toInt()}ث"
        drawBtn(
            canvas, w - dp(12f) - bw, barY, bw, bh, shLbl,
            if (engine.shieldOverchargeCooldown <= 0f) 0xCC0F172A.toInt() else 0x880B0F1A.toInt(),
            0xFF22D3EE.toInt(), ACT_SHIELD_OVERCHARGE, 0, maxOf(uiMetrics.minTextPx, sp(13.5f))
        )

        // Wave 1 Non-Blocking Onboarding (Siege): fades once player drags/fires for 0.5s
        if (engine.currentWave == 1 && engine.onboardingCannonHoldSec < 0.5f) {
            val alpha = ((1f - engine.onboardingCannonHoldSec / 0.5f).coerceIn(0f, 1f) * 220f).toInt()
            renderer.drawText(
                canvas,
                "اسحب على الساحة لإطلاق مدفع القائد",
                w * 0.5f, barY - dp(14f), sp(11.5f),
                Color.argb(alpha, 102, 232, 255)
            )
        }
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

    /**
     * 4-Level Touch Priority Arbiter:
     * 1. ORBITAL_TARGETING Active -> fires Orbital Beam & exits targeting mode
     * 2. Radial Wheel Open -> executes button or dismisses cleanly WITHOUT firing Commander Cannon
     * 3. Turret Pad Tap -> opens On-Wall Radial Wheel upward into open bridge
     * 4. Battlefield Combat Touch -> quick tap focuses enemy; hold/drag fires Commander Cannon
     */
    internal fun handleTouchDownVirtual(vx: Float, vy: Float, screenX: Float, screenY: Float): Int {
        for (i in 0 until hitBoxCount) {
            val hb = hitBoxes[i]
            if (hb.rect.contains(screenX, screenY)) {
                handleAction(hb.action, hb.arg)
                return TOUCH_PRIO_UI
            }
        }
        if (fortifyModalOpen) return TOUCH_PRIO_UI

        // Priority 1: ORBITAL_TARGETING Active
        if (engine.phase == BastionPhase.SIEGE && engine.orbitalTargetingActive) {
            engine.triggerOrbitalBeam(vx, vy)
            return TOUCH_PRIO_ORBITAL
        }

        // Priority 2: Radial Build/Upgrade Wheel Open
        val scale = BastionRenderer.computeScale(width.toFloat().coerceAtLeast(1f), height.toFloat().coerceAtLeast(1f)).coerceAtLeast(0.5f)
        val nodeR = max(34f, uiMetrics.bastionWheelNodeRadius / scale)
        val wheelR = max(96f, nodeR * 2.75f)
        if (radialSlotIdx in 0 until BastionEngine.MAX_TURRETS) {
            val slot = engine.turretSlots[radialSlotIdx]
            val minCx = wheelR + nodeR + 12f
            val maxCx = max(minCx, BastionRenderer.VIRTUAL_W - wheelR - nodeR - 12f)
            val clampedX = radialCx.coerceIn(minCx, maxCx)
            val minCy = engine.breachY + wheelR + nodeR + 12f
            val maxCy = max(minCy, engine.barricadeY - 8f)
            val clampedY = radialCy.coerceIn(minCy, maxCy)
            if (slot.type == null) {
                val angles = floatArrayOf(-150f, -110f, -70f, -30f)
                val types = BastionTurretType.entries
                for (i in types.indices) {
                    val a = Math.toRadians(angles[i].toDouble()).toFloat()
                    val bx = clampedX + cos(a) * wheelR
                    val by = clampedY + sin(a) * wheelR
                    if (hypot(vx - bx, vy - by) <= nodeR + 6f) {
                        engine.installOrUpgradeTurret(radialSlotIdx, types[i])
                        radialSlotIdx = -1
                        return TOUCH_PRIO_WHEEL
                    }
                }
            } else {
                val angles = floatArrayOf(-145f, -90f, -35f)
                for (i in 0 until 3) {
                    val a = Math.toRadians(angles[i].toDouble()).toFloat()
                    val bx = clampedX + cos(a) * wheelR
                    val by = clampedY + sin(a) * wheelR
                    if (hypot(vx - bx, vy - by) <= nodeR + 6f) {
                        when (i) {
                            0 -> {
                                engine.installOrUpgradeTurret(radialSlotIdx, slot.type)
                                radialSlotIdx = -1
                            }
                            1 -> engine.cycleTurretPriority(radialSlotIdx)
                            2 -> {
                                engine.sellTurret(radialSlotIdx)
                                radialSlotIdx = -1
                            }
                        }
                        return TOUCH_PRIO_WHEEL
                    }
                }
            }
            // Tap outside dismisses wheel cleanly WITHOUT firing Commander Cannon
            radialSlotIdx = -1
            return TOUCH_PRIO_WHEEL
        }

        // Priority 3: Turret Pad / Existing Turret Tap
        for (i in 0 until BastionEngine.MAX_TURRETS) {
            val tx = engine.turretX(i)
            val ty = engine.turretY(i)
            if (hypot(vx - tx, vy - ty) <= 44f) {
                val slot = engine.turretSlots[i]
                if (!slot.unlocked) {
                    if (!engine.unlockTurretSlot(i)) {
                        fortifyModalOpen = true
                    }
                } else {
                    radialSlotIdx = i
                    val minCx = wheelR + nodeR + 12f
                    val maxCx = max(minCx, BastionRenderer.VIRTUAL_W - wheelR - nodeR - 12f)
                    radialCx = tx.coerceIn(minCx, maxCx)
                    val minCy = engine.breachY + wheelR + nodeR + 12f
                    val maxCy = max(minCy, engine.barricadeY - 8f)
                    radialCy = (ty - 24f).coerceIn(minCy, maxCy)
                    audio.hapticTick()
                }
                return TOUCH_PRIO_PAD
            }
        }

        // Priority 4: Battlefield Combat Touch (Siege)
        if (engine.phase == BastionPhase.SIEGE) {
            downTimeMs = System.currentTimeMillis()
            downScreenX = screenX
            downScreenY = screenY
            downVx = vx
            downVy = vy
            engine.setCommanderAim(vx, vy, holding = true)
            return TOUCH_PRIO_CANNON
        }

        return TOUCH_PRIO_UI
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        uiMetrics.update(w, h, resources.displayMetrics.density, resources.displayMetrics.scaledDensity, upgrades.hudScale)
        val vx = BastionRenderer.screenToVirtualX(x, w, h)
        val vy = BastionRenderer.screenToVirtualY(y, w, h)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val prio = handleTouchDownVirtual(vx, vy, x, y)
                consumedByUi = (prio != TOUCH_PRIO_CANNON)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!consumedByUi && engine.phase == BastionPhase.SIEGE && engine.commanderHolding) {
                    engine.setCommanderAim(vx, vy, holding = true)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!consumedByUi && engine.phase == BastionPhase.SIEGE && engine.commanderHolding) {
                    val elapsed = System.currentTimeMillis() - downTimeMs
                    val moveDp = hypot(x - downScreenX, y - downScreenY) / resources.displayMetrics.density.coerceAtLeast(1f)
                    if (elapsed < 150L && moveDp < 18f) {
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
            ACT_BACK_MENU -> {
                radialSlotIdx = -1
                fortifyModalOpen = false
                engine.resetSessionState()
                onExitToMenu()
            }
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
            ACT_RETRY_WAVE -> {
                radialSlotIdx = -1
                fortifyModalOpen = false
                engine.resetWaveState()
            }
        }
    }
}
