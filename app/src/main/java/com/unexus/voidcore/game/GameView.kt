package com.unexus.voidcore.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class GameState {
    MENU,
    ARMORY,
    PLAYING,
    LEVEL_UP,
    CHEST_ROULETTE,
    PAUSED,
    GAME_OVER
}

private data class HitBox(
    val rect: RectF,
    val onClick: () -> Unit
)

class GameView(context: Context) : View(context), Choreographer.FrameCallback {

    private val audio = ProceduralAudio(context)
    private val upgrades = UpgradeSystem(context)
    private val engine = GameEngine(upgrades, audio)
    private val renderer = VectorRenderer()

    private var state = GameState.MENU
    private var running = false
    private var lastFrameNanos = 0L
    private var totalTimeSec = 0f

    // Safe area top inset
    private var safeTop = 36f

    // Virtual joystick
    private var joyActive = false
    private var joyPointerId = -1
    private var joyBaseX = 0f
    private var joyBaseY = 0f
    private var joyKnobX = 0f
    private var joyKnobY = 0f
    private val joyMaxRadius = 110f

    // Level-up draft cards
    private var draftCards: List<InRunUpgrade> = emptyList()

    // Boss chest roulette state
    private var chestRewards: List<InRunUpgrade> = emptyList()
    private var chestGold = 0
    private var chestAnimTimer = 0f

    // Game over stats
    private var lastWave = 1
    private var lastKills = 0
    private var lastGold = 0
    private var lastUnlocked: List<MysteryWeapon> = emptyList()

    // Armory UI state
    private var armoryTab = 0 // 0 = Permanent Upgrades, 1 = Mystery Weapons
    private var armoryScrollY = 0f
    private var armoryMaxScroll = 0f
    private var dragStartY = 0f
    private var dragLastY = 0f
    private var isDraggingScroll = false

    // UI Hitboxes
    private val hitBoxes = ArrayList<HitBox>(32)

    // Reusable UI Paints (zero per-frame allocation)
    private val uiFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val uiStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val uiText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val uiSubText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    private val tempRect = RectF()

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)

        engine.onLevelUpNeeded = { cards ->
            draftCards = cards
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
            state = GameState.LEVEL_UP
        }

        engine.onBossChestOpened = { rewards, jackpot ->
            chestRewards = rewards
            chestGold = jackpot
            chestAnimTimer = 0f
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
            state = GameState.CHEST_ROULETTE
        }

        engine.onGameOver = { wave, kills, gold, unlocked ->
            lastWave = wave
            lastKills = kills
            lastGold = gold
            lastUnlocked = unlocked
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
            state = GameState.GAME_OVER
        }
    }

    override fun onApplyWindowInsets(insets: android.view.WindowInsets): android.view.WindowInsets {
        safeTop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            insets.getInsets(android.view.WindowInsets.Type.systemBars()).top.toFloat().coerceAtLeast(28f)
        } else {
            @Suppress("DEPRECATION")
            insets.systemWindowInsetTop.toFloat().coerceAtLeast(28f)
        }
        return super.onApplyWindowInsets(insets)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        engine.viewWidth = w.toFloat()
        engine.viewHeight = h.toFloat()
    }

    fun onHostResume() {
        if (!running) {
            running = true
            lastFrameNanos = System.nanoTime()
            Choreographer.getInstance().postFrameCallback(this)
        }
        audio.startMusic()
    }

    fun onHostPause() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
        audio.pauseMusic()
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
        }
    }

    fun onHostDestroy() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
        audio.release()
    }

    fun handleBackPress(): Boolean {
        return when (state) {
            GameState.PLAYING -> {
                state = GameState.PAUSED
                joyActive = false
                engine.inputX = 0f
                engine.inputY = 0f
                true
            }
            GameState.PAUSED -> {
                state = GameState.PLAYING
                true
            }
            GameState.ARMORY, GameState.GAME_OVER -> {
                state = GameState.MENU
                true
            }
            GameState.LEVEL_UP, GameState.CHEST_ROULETTE -> true
            GameState.MENU -> false
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = frameTimeNanos
        totalTimeSec += dt

        when (state) {
            GameState.PLAYING -> engine.update(dt)
            GameState.CHEST_ROULETTE -> chestAnimTimer += dt
            GameState.MENU -> {
                engine.camX += 24f * dt
                engine.camY += 16f * dt
            }
            else -> {}
        }

        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        hitBoxes.clear()

        renderer.renderWorld(canvas, engine, w, h, totalTimeSec)

        when (state) {
            GameState.MENU -> drawMenu(canvas, w, h)
            GameState.ARMORY -> drawArmory(canvas, w, h)
            GameState.PLAYING -> {
                renderer.renderJoystick(canvas, joyActive, joyBaseX, joyBaseY, joyKnobX, joyKnobY)
                renderer.renderDashButton(canvas, engine, w, h)
                renderer.renderHud(canvas, engine, w, safeTop, audio)
                registerHudHitBoxes()
            }
            GameState.LEVEL_UP -> {
                renderer.renderHud(canvas, engine, w, safeTop, audio)
                drawLevelUpModal(canvas, w, h)
            }
            GameState.CHEST_ROULETTE -> {
                renderer.renderHud(canvas, engine, w, safeTop, audio)
                drawChestRouletteModal(canvas, w, h)
            }
            GameState.PAUSED -> {
                renderer.renderHud(canvas, engine, w, safeTop, audio)
                drawPauseModal(canvas, w, h)
            }
            GameState.GAME_OVER -> drawGameOverModal(canvas, w, h)
        }
    }

    private fun registerHudHitBoxes() {
        val topY = safeTop + 26f
        hitBoxes.add(HitBox(RectF(20f, topY, 74f, topY + 46f)) {
            state = GameState.PAUSED
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
        })
        hitBoxes.add(HitBox(RectF(80f, topY, 134f, topY + 46f)) {
            audio.toggleMute()
        })
        hitBoxes.add(HitBox(RectF(140f, topY, 194f, topY + 46f)) {
            audio.toggleMusic()
        })
        hitBoxes.add(HitBox(RectF(200f, topY, 254f, topY + 46f)) {
            audio.toggleHaptics()
        })
    }

    private fun drawMenu(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xAA070B14.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val topY = safeTop + 26f
        drawPill(canvas, w - 210f, topY, 186f, 52f, "🪙 ${upgrades.gold}", 0xFF1E293B.toInt(), 0xFFF59E0B.toInt())
        drawButton(canvas, 20f, topY, 58f, 52f, if (audio.isMuted) "🔇" else "🔊", 0xFF1E293B.toInt(), 0xFF06B6D4.toInt()) {
            audio.toggleMute()
        }
        drawButton(canvas, 84f, topY, 58f, 52f, if (audio.isMusicEnabled) "🎵" else "🔕", 0xFF1E293B.toInt(), 0xFF06B6D4.toInt()) {
            audio.toggleMusic()
        }
        drawButton(canvas, 148f, topY, 58f, 52f, if (audio.isHapticsEnabled) "📳" else "📴", 0xFF1E293B.toInt(), 0xFF06B6D4.toInt()) {
            audio.toggleHaptics()
        }

        val cy = h * 0.27f
        uiStroke.color = 0x5506B6D4
        uiStroke.strokeWidth = 4f
        canvas.drawCircle(w * 0.5f, cy, 118f, uiStroke)
        uiStroke.color = 0x88F59E0B.toInt()
        uiStroke.strokeWidth = 3f
        canvas.drawCircle(w * 0.5f, cy, 88f, uiStroke)

        uiText.color = 0xFF06B6D4.toInt()
        uiText.textSize = 66f
        canvas.drawText("VOID CORE", w * 0.5f, cy + 12f, uiText)

        uiSubText.color = 0xFFE2E8F0.toInt()
        uiSubText.textSize = 28f
        canvas.drawText("نواة الفراغ • الإصدار 2.0", w * 0.5f, cy + 60f, uiSubText)

        val statY = h * 0.44f
        val cardW = min(680f, w - 64f)
        val cardLeft = (w - cardW) * 0.5f
        uiFill.color = 0xCC0F172A.toInt()
        tempRect.set(cardLeft, statY, cardLeft + cardW, statY + 110f)
        canvas.drawRoundRect(tempRect, 24f, 24f, uiFill)
        uiStroke.color = 0x4406B6D4
        uiStroke.strokeWidth = 2f
        canvas.drawRoundRect(tempRect, 24f, 24f, uiStroke)

        uiText.color = Color.WHITE
        uiText.textSize = 26f
        canvas.drawText("أعلى موجة: ${upgrades.bestWave}   •   أعلى قتل: ${upgrades.bestKills}", w * 0.5f, statY + 46f, uiText)
        uiSubText.color = 0xFF94A3B8.toInt()
        uiSubText.textSize = 22f
        canvas.drawText("إجمالي الجولات: ${upgrades.totalRuns}", w * 0.5f, statY + 86f, uiSubText)

        val btnW = min(560f, w - 80f)
        val btnLeft = (w - btnW) * 0.5f
        drawButton(canvas, btnLeft, h * 0.61f, btnW, 96f, "ابدأ القتال", 0xFF06B6D4.toInt(), 0xFFFFFFFF.toInt(), textSize = 34f, textColor = 0xFF070B14.toInt()) {
            audio.hapticTick()
            engine.startNewRun()
            state = GameState.PLAYING
        }

        drawButton(canvas, btnLeft, h * 0.73f, btnW, 88f, "المتجر والتطويرات", 0xFF1E293B.toInt(), 0xFFF59E0B.toInt(), textSize = 30f, textColor = 0xFFF59E0B.toInt()) {
            audio.hapticTick()
            armoryScrollY = 0f
            state = GameState.ARMORY
        }

        uiSubText.color = 0xFF64748B.toInt()
        uiSubText.textSize = 21f
        canvas.drawText("اسحب للتحرك • زر الاندفاع بالأسفل • التصويب تلقائي", w * 0.5f, h - 52f, uiSubText)
    }

    private fun drawArmory(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xEE070B14.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val topY = safeTop + 20f
        drawButton(canvas, 24f, topY, 130f, 54f, "رجوع", 0xFF1E293B.toInt(), 0xFF06B6D4.toInt(), textSize = 24f) {
            audio.hapticTick()
            state = GameState.MENU
        }
        drawPill(canvas, w - 210f, topY, 186f, 54f, "🪙 ${upgrades.gold}", 0xFF1E293B.toInt(), 0xFFF59E0B.toInt())

        uiText.color = Color.WHITE
        uiText.textSize = 32f
        canvas.drawText("المتجر والتطويرات", w * 0.5f, topY + 38f, uiText)

        val tabY = topY + 76f
        val tabW = (w - 64f) * 0.48f
        drawButton(
            canvas, w - 24f - tabW, tabY, tabW, 60f, "التطويرات الدائمة",
            if (armoryTab == 0) 0xFF06B6D4.toInt() else 0xFF1E293B.toInt(),
            0xFF06B6D4.toInt(),
            textSize = 23f,
            textColor = if (armoryTab == 0) 0xFF070B14.toInt() else Color.WHITE
        ) {
            armoryTab = 0
            armoryScrollY = 0f
        }
        drawButton(
            canvas, 24f, tabY, tabW, 60f, "الأسلحة السرية ???",
            if (armoryTab == 1) 0xFFA855F7.toInt() else 0xFF1E293B.toInt(),
            0xFFA855F7.toInt(),
            textSize = 23f,
            textColor = Color.WHITE
        ) {
            armoryTab = 1
            armoryScrollY = 0f
        }

        val listTop = tabY + 80f
        val listBottom = h - 24f
        canvas.save()
        canvas.clipRect(0f, listTop, w, listBottom)

        val cardW = min(720f, w - 48f)
        val cardLeft = (w - cardW) * 0.5f
        val itemH = 132f
        val gap = 16f

        if (armoryTab == 0) {
            val items = ArmoryUpgrade.entries
            armoryMaxScroll = max(0f, items.size * (itemH + gap) - (listBottom - listTop) + 20f)
            armoryScrollY = armoryScrollY.coerceIn(0f, armoryMaxScroll)

            for (i in items.indices) {
                val up = items[i]
                val cy = listTop + i * (itemH + gap) - armoryScrollY
                if (cy + itemH < listTop || cy > listBottom) continue

                val lvl = upgrades.getArmoryLevel(up)
                val isMax = lvl >= up.maxLevel
                val cost = up.costForNext(lvl)
                val canAfford = !isMax && upgrades.gold >= cost

                // Glassmorphism card
                uiFill.color = 0xCC0F172A.toInt()
                tempRect.set(cardLeft, cy, cardLeft + cardW, cy + itemH)
                canvas.drawRoundRect(tempRect, 20f, 20f, uiFill)
                uiStroke.color = if (canAfford) 0xFF38BDF8.toInt() else 0xFF334155.toInt()
                uiStroke.strokeWidth = 2f
                canvas.drawRoundRect(tempRect, 20f, 20f, uiStroke)

                // Custom Vector Icon badge on right
                val iconCx = cardLeft + cardW - 44f
                val iconCy = cy + itemH * 0.5f
                uiFill.color = 0xFF1E293B.toInt()
                canvas.drawCircle(iconCx, iconCy, 28f, uiFill)
                renderer.models.drawArmoryIcon(canvas, up, iconCx, iconCy, 24f)

                uiText.color = Color.WHITE
                uiText.textSize = 25f
                uiText.textAlign = Paint.Align.RIGHT
                canvas.drawText("${up.nameAr}  (${lvl}/${up.maxLevel})", cardLeft + cardW - 84f, cy + 42f, uiText)

                uiSubText.color = 0xFF94A3B8.toInt()
                uiSubText.textSize = 20f
                uiSubText.textAlign = Paint.Align.RIGHT
                canvas.drawText(up.descAr, cardLeft + cardW - 84f, cy + 78f, uiSubText)

                uiSubText.color = 0xFF06B6D4.toInt()
                uiSubText.textSize = 19f
                canvas.drawText("لكل مستوى: ${up.perLevelText}", cardLeft + cardW - 84f, cy + 108f, uiSubText)

                uiText.textAlign = Paint.Align.CENTER
                uiSubText.textAlign = Paint.Align.CENTER

                val btnLabel = if (isMax) "مكتمل" else "🪙 $cost"
                val btnBg = when {
                    isMax -> 0xFF10B981.toInt()
                    canAfford -> 0xFFF59E0B.toInt()
                    else -> 0xFF1E293B.toInt()
                }
                val btnTxtColor = if (canAfford || isMax) 0xFF070B14.toInt() else 0xFF64748B.toInt()
                drawButton(canvas, cardLeft + 16f, cy + 30f, 145f, 72f, btnLabel, btnBg, btnBg, textSize = 22f, textColor = btnTxtColor) {
                    if (upgrades.buyArmoryUpgrade(up)) {
                        audio.playCoin()
                        audio.hapticTick()
                    }
                }
            }
        } else {
            val weapons = MysteryWeapon.entries
            armoryMaxScroll = max(0f, weapons.size * (itemH + gap) - (listBottom - listTop) + 20f)
            armoryScrollY = armoryScrollY.coerceIn(0f, armoryMaxScroll)

            for (i in weapons.indices) {
                val mw = weapons[i]
                val cy = listTop + i * (itemH + gap) - armoryScrollY
                if (cy + itemH < listTop || cy > listBottom) continue

                val unlocked = upgrades.isWeaponUnlocked(mw)
                uiFill.color = if (unlocked) 0xCC172542.toInt() else 0xCC0F172A.toInt()
                tempRect.set(cardLeft, cy, cardLeft + cardW, cy + itemH)
                canvas.drawRoundRect(tempRect, 20f, 20f, uiFill)
                uiStroke.color = if (unlocked) mw.color else 0xFF475569.toInt()
                uiStroke.strokeWidth = 2.5f
                canvas.drawRoundRect(tempRect, 20f, 20f, uiStroke)

                val iconCx = cardLeft + cardW - 44f
                val iconCy = cy + itemH * 0.5f
                uiFill.color = 0xFF1E293B.toInt()
                canvas.drawCircle(iconCx, iconCy, 28f, uiFill)
                renderer.models.drawWeaponIcon(canvas, mw, iconCx, iconCy, 24f, unlocked)

                uiText.textAlign = Paint.Align.RIGHT
                uiSubText.textAlign = Paint.Align.RIGHT
                if (unlocked) {
                    uiText.color = mw.color
                    uiText.textSize = 26f
                    canvas.drawText("✓ ${mw.nameAr}", cardLeft + cardW - 84f, cy + 46f, uiText)

                    uiSubText.color = 0xFFE2E8F0.toInt()
                    uiSubText.textSize = 20f
                    canvas.drawText(mw.descAr, cardLeft + cardW - 84f, cy + 86f, uiSubText)
                } else {
                    uiText.color = 0xFF94A3B8.toInt()
                    uiText.textSize = 26f
                    canvas.drawText("??? سلاح سري مغلق", cardLeft + cardW - 84f, cy + 46f, uiText)

                    uiSubText.color = 0xFFF59E0B.toInt()
                    uiSubText.textSize = 20f
                    canvas.drawText("يفتح تلقائياً في الموجة ${mw.unlockWave}", cardLeft + cardW - 84f, cy + 86f, uiSubText)

                    val canBuy = upgrades.gold >= mw.unlockGold
                    drawButton(
                        canvas, cardLeft + 16f, cy + 30f, 155f, 72f,
                        "فتح 🪙${mw.unlockGold}",
                        if (canBuy) 0xFFA855F7.toInt() else 0xFF1E293B.toInt(),
                        0xFFA855F7.toInt(),
                        textSize = 20f,
                        textColor = if (canBuy) Color.WHITE else 0xFF64748B.toInt()
                    ) {
                        if (upgrades.buyWeaponUnlock(mw)) {
                            audio.playUnlock()
                        }
                    }
                }
                uiText.textAlign = Paint.Align.CENTER
                uiSubText.textAlign = Paint.Align.CENTER
            }
        }

        canvas.restore()
    }

    private fun drawLevelUpModal(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xCC070B14.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        uiText.color = 0xFFF59E0B.toInt()
        uiText.textSize = 42f
        canvas.drawText("ارتقاء المستوى! (${engine.level})", w * 0.5f, h * 0.16f, uiText)

        uiSubText.color = 0xFFCBD5E1.toInt()
        uiSubText.textSize = 24f
        canvas.drawText("اختر ترقية تكتيكية", w * 0.5f, h * 0.21f, uiSubText)

        val cardW = min(680f, w - 56f)
        val cardLeft = (w - cardW) * 0.5f
        val cardH = 165f
        val startY = h * 0.27f

        for (i in draftCards.indices) {
            val card = draftCards[i]
            val cy = startY + i * (cardH + 24f)

            // Rarity-bordered glassmorphism card (Common=Slate, Rare=Glowing Blue, Legendary=Radiant Gold)
            val borderCol = when (card.rarity) {
                Rarity.COMMON -> 0xFF64748B.toInt()
                Rarity.RARE -> 0xFF38BDF8.toInt()
                Rarity.LEGENDARY -> 0xFFF59E0B.toInt()
            }
            uiFill.color = 0xDD0F172A.toInt()
            tempRect.set(cardLeft, cy, cardLeft + cardW, cy + cardH)
            canvas.drawRoundRect(tempRect, 24f, 24f, uiFill)
            uiStroke.color = borderCol
            uiStroke.strokeWidth = if (card.rarity == Rarity.LEGENDARY) 4f else 3f
            canvas.drawRoundRect(tempRect, 24f, 24f, uiStroke)

            drawPill(canvas, cardLeft + 20f, cy + 20f, 120f, 38f, card.rarity.titleAr, 0xFF1E293B.toInt(), borderCol, 20f)

            uiText.color = Color.WHITE
            uiText.textSize = 29f
            uiText.textAlign = Paint.Align.RIGHT
            canvas.drawText("${card.iconTag}  ${card.titleAr}", cardLeft + cardW - 26f, cy + 62f, uiText)

            uiSubText.color = 0xFFCBD5E1.toInt()
            uiSubText.textSize = 21f
            uiSubText.textAlign = Paint.Align.RIGHT
            canvas.drawText(card.descAr, cardLeft + cardW - 26f, cy + 116f, uiSubText)

            uiText.textAlign = Paint.Align.CENTER
            uiSubText.textAlign = Paint.Align.CENTER

            hitBoxes.add(HitBox(RectF(tempRect)) {
                audio.hapticTick()
                state = GameState.PLAYING
                engine.applyInRunUpgrade(card)
            })
        }
    }

    private fun drawChestRouletteModal(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xDD070B14.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val cardW = min(640f, w - 56f)
        val cardLeft = (w - cardW) * 0.5f
        val top = h * 0.20f

        uiFill.color = 0xEE0F172A.toInt()
        tempRect.set(cardLeft, top, cardLeft + cardW, top + 560f)
        canvas.drawRoundRect(tempRect, 28f, 28f, uiFill)
        uiStroke.color = 0xFFF59E0B.toInt()
        uiStroke.strokeWidth = 3.5f
        canvas.drawRoundRect(tempRect, 28f, 28f, uiStroke)

        uiText.color = 0xFFF59E0B.toInt()
        uiText.textSize = 40f
        canvas.drawText("صندوق الزعيم!", w * 0.5f, top + 70f, uiText)

        val spinning = chestAnimTimer < 1.6f
        if (spinning) {
            val spinNames = arrayOf("⚡ سرعة فائقة", "💥 ضرر حرج", "🛡️ درع طاقة", "🪙 ذهب مضاعف", "✨ طلقات متعددة")
            val idx = ((chestAnimTimer * 12f).toInt()) % spinNames.size
            uiText.color = Color.WHITE
            uiText.textSize = 32f
            canvas.drawText("جاري فتح الصندوق...", w * 0.5f, top + 160f, uiText)
            uiText.color = 0xFF06B6D4.toInt()
            uiText.textSize = 36f
            canvas.drawText(spinNames[idx], w * 0.5f, top + 250f, uiText)
        } else {
            uiText.color = 0xFF10B981.toInt()
            uiText.textSize = 32f
            canvas.drawText("جائزة كبرى: +$chestGold 🪙", w * 0.5f, top + 150f, uiText)

            for (i in chestRewards.indices) {
                val r = chestRewards[i]
                uiText.color = Color.WHITE
                uiText.textSize = 27f
                canvas.drawText("${r.iconTag}  ${r.titleAr}", w * 0.5f, top + 225f + i * 65f, uiText)
            }

            drawButton(canvas, cardLeft + 48f, top + 430f, cardW - 96f, 84f, "استمرار القتال", 0xFFF59E0B.toInt(), 0xFFFFFFFF.toInt(), 28f, 0xFF070B14.toInt()) {
                audio.hapticTick()
                state = GameState.PLAYING
            }
        }
    }

    private fun drawPauseModal(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xCC070B14.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val cardW = min(560f, w - 64f)
        val cardLeft = (w - cardW) * 0.5f
        val top = h * 0.22f

        uiFill.color = 0xFF0F172A.toInt()
        tempRect.set(cardLeft, top, cardLeft + cardW, top + 560f)
        canvas.drawRoundRect(tempRect, 28f, 28f, uiFill)
        uiStroke.color = 0xFF06B6D4.toInt()
        uiStroke.strokeWidth = 3f
        canvas.drawRoundRect(tempRect, 28f, 28f, uiStroke)

        uiText.color = Color.WHITE
        uiText.textSize = 38f
        canvas.drawText("إيقاف مؤقت", w * 0.5f, top + 68f, uiText)

        val btnW = cardW - 64f
        val btnL = cardLeft + 32f
        drawButton(canvas, btnL, top + 110f, btnW, 80f, "متابعة القتال", 0xFF06B6D4.toInt(), 0xFFFFFFFF.toInt(), 28f, 0xFF070B14.toInt()) {
            state = GameState.PLAYING
        }
        drawButton(canvas, btnL, top + 208f, btnW, 68f, if (audio.isMuted) "الصوت: مكتوم 🔇" else "الصوت: مفعل 🔊", 0xFF1E293B.toInt(), 0xFF38BDF8.toInt(), 24f) {
            audio.toggleMute()
        }
        drawButton(canvas, btnL, top + 292f, btnW, 68f, if (audio.isMusicEnabled) "الموسيقى: مفعلة 🎵" else "الموسيقى: معطلة 🔕", 0xFF1E293B.toInt(), 0xFF38BDF8.toInt(), 24f) {
            audio.toggleMusic()
        }
        drawButton(canvas, btnL, top + 376f, btnW, 68f, if (audio.isHapticsEnabled) "الاهتزاز: مفعل 📳" else "الاهتزاز: معطل 📴", 0xFF1E293B.toInt(), 0xFF38BDF8.toInt(), 24f) {
            audio.toggleHaptics()
        }
        drawButton(canvas, btnL, top + 462f, btnW, 66f, "إنهاء الجولة", 0xFF7F1D1D.toInt(), 0xFFEF4444.toInt(), 24f) {
            audio.setBossMusicMode(false)
            val unlocked = upgrades.recordRunEnd(engine.runGold, engine.wave, engine.kills)
            lastWave = engine.wave
            lastKills = engine.kills
            lastGold = engine.runGold
            lastUnlocked = unlocked
            state = GameState.GAME_OVER
        }
    }

    private fun drawGameOverModal(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xDD070B14.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val cardW = min(640f, w - 56f)
        val cardLeft = (w - cardW) * 0.5f
        val top = h * 0.19f

        uiFill.color = 0xFF0F172A.toInt()
        tempRect.set(cardLeft, top, cardLeft + cardW, top + 620f)
        canvas.drawRoundRect(tempRect, 28f, 28f, uiFill)
        uiStroke.color = 0xFFEF4444.toInt()
        uiStroke.strokeWidth = 3f
        canvas.drawRoundRect(tempRect, 28f, 28f, uiStroke)

        uiText.color = 0xFFEF4444.toInt()
        uiText.textSize = 44f
        canvas.drawText("انتهت الجولة", w * 0.5f, top + 76f, uiText)

        uiText.color = Color.WHITE
        uiText.textSize = 28f
        canvas.drawText("الموجة: $lastWave", w * 0.5f, top + 148f, uiText)
        canvas.drawText("الأعداء المدمرون: $lastKills", w * 0.5f, top + 196f, uiText)

        uiText.color = 0xFFF59E0B.toInt()
        uiText.textSize = 32f
        canvas.drawText("الذهب المكتسب: +$lastGold 🪙", w * 0.5f, top + 254f, uiText)

        if (lastUnlocked.isNotEmpty()) {
            uiSubText.color = 0xFFA855F7.toInt()
            uiSubText.textSize = 24f
            canvas.drawText("تم فتح أسلحة سرية: ${lastUnlocked.joinToString(" • ") { it.nameAr }}", w * 0.5f, top + 308f, uiSubText)
        }

        val btnW = cardW - 64f
        val btnL = cardLeft + 32f
        drawButton(canvas, btnL, top + 356f, btnW, 86f, "العب مجدداً", 0xFF06B6D4.toInt(), 0xFFFFFFFF.toInt(), 30f, 0xFF070B14.toInt()) {
            audio.hapticTick()
            engine.startNewRun()
            state = GameState.PLAYING
        }
        drawButton(canvas, btnL, top + 462f, btnW, 82f, "المتجر والتطويرات", 0xFF1E293B.toInt(), 0xFFF59E0B.toInt(), 28f, 0xFFF59E0B.toInt()) {
            audio.hapticTick()
            armoryScrollY = 0f
            state = GameState.ARMORY
        }
    }

    private fun drawButton(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        label: String,
        bgColor: Int,
        strokeColor: Int,
        textSize: Float = 26f,
        textColor: Int = Color.WHITE,
        onClick: () -> Unit
    ) {
        uiFill.color = bgColor
        tempRect.set(x, y, x + w, y + h)
        canvas.drawRoundRect(tempRect, 18f, 18f, uiFill)
        uiStroke.color = strokeColor
        uiStroke.strokeWidth = 2.5f
        canvas.drawRoundRect(tempRect, 18f, 18f, uiStroke)

        uiText.color = textColor
        uiText.textSize = textSize
        canvas.drawText(label, x + w * 0.5f, y + h * 0.61f, uiText)

        hitBoxes.add(HitBox(RectF(tempRect), onClick))
    }

    private fun drawPill(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        label: String,
        bgColor: Int,
        strokeColor: Int,
        textSize: Float = 24f
    ) {
        uiFill.color = bgColor
        tempRect.set(x, y, x + w, y + h)
        canvas.drawRoundRect(tempRect, h * 0.5f, h * 0.5f, uiFill)
        uiStroke.color = strokeColor
        uiStroke.strokeWidth = 2f
        canvas.drawRoundRect(tempRect, h * 0.5f, h * 0.5f, uiStroke)

        uiText.color = strokeColor
        uiText.textSize = textSize
        canvas.drawText(label, x + w * 0.5f, y + h * 0.65f, uiText)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked

        if (state == GameState.ARMORY) {
            when (action) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartY = event.y
                    dragLastY = event.y
                    isDraggingScroll = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = event.y - dragLastY
                    dragLastY = event.y
                    if (kotlin.math.abs(event.y - dragStartY) > 16f) isDraggingScroll = true
                    if (isDraggingScroll) armoryScrollY = (armoryScrollY - dy).coerceIn(0f, armoryMaxScroll)
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDraggingScroll) triggerHitBox(event.x, event.y)
                    isDraggingScroll = false
                    return true
                }
            }
            return true
        }

        if (state != GameState.PLAYING) {
            if (action == MotionEvent.ACTION_UP) triggerHitBox(event.x, event.y)
            return true
        }

        val dashCx = width - 96f
        val dashCy = height - 116f

        when (action) {
            MotionEvent.ACTION_DOWN -> {
                if (triggerHitBox(event.x, event.y)) return true
                if (hypot(event.x - dashCx, event.y - dashCy) <= 68f) {
                    engine.triggerDash()
                    return true
                }
                joyActive = true
                joyPointerId = event.getPointerId(0)
                joyBaseX = event.x
                joyBaseY = event.y
                joyKnobX = event.x
                joyKnobY = event.y
                engine.inputX = 0f
                engine.inputY = 0f
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                val pIdx = event.actionIndex
                val px = event.getX(pIdx)
                val py = event.getY(pIdx)
                if (hypot(px - dashCx, py - dashCy) <= 68f) {
                    engine.triggerDash()
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (joyActive) {
                    val idx = event.findPointerIndex(joyPointerId)
                    if (idx >= 0) {
                        val px = event.getX(idx)
                        val py = event.getY(idx)
                        val dx = px - joyBaseX
                        val dy = py - joyBaseY
                        val dist = hypot(dx, dy)
                        if (dist > joyMaxRadius) {
                            joyKnobX = joyBaseX + (dx / dist) * joyMaxRadius
                            joyKnobY = joyBaseY + (dy / dist) * joyMaxRadius
                            engine.inputX = dx / dist
                            engine.inputY = dy / dist
                        } else {
                            joyKnobX = px
                            joyKnobY = py
                            engine.inputX = dx / joyMaxRadius
                            engine.inputY = dy / joyMaxRadius
                        }
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                joyActive = false
                joyPointerId = -1
                engine.inputX = 0f
                engine.inputY = 0f
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val upIdx = event.actionIndex
                if (event.getPointerId(upIdx) == joyPointerId) {
                    joyActive = false
                    joyPointerId = -1
                    engine.inputX = 0f
                    engine.inputY = 0f
                }
            }
        }
        return true
    }

    private fun triggerHitBox(x: Float, y: Float): Boolean {
        for (i in hitBoxes.indices.reversed()) {
            val hb = hitBoxes[i]
            if (hb.rect.contains(x, y)) {
                hb.onClick()
                return true
            }
        }
        return false
    }
}
