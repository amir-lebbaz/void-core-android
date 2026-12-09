package com.unexus.voidcore.game

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class GameState {
    MENU,
    ARMORY,
    BESTIARY,
    ACHIEVEMENTS,
    COOP_LOBBY,
    PLAYING,
    LEVEL_UP,
    CHEST_ROULETTE,
    APEX_RELIC,
    PAUSED,
    THREAT_SPOTLIGHT,
    VICTORY,
    GAME_OVER
}

private class HitBoxSlot {
    val rect = RectF()
    var actionId = 0
    var argIndex = 0
}

class GameView(context: Context) : View(context), Choreographer.FrameCallback {

    companion object {
        private const val ACT_HUD_PAUSE = 1
        private const val ACT_TOGGLE_MUTE = 2
        private const val ACT_TOGGLE_MUSIC = 3
        private const val ACT_TOGGLE_HAPTICS = 4
        private const val ACT_PREV_CLASS = 5
        private const val ACT_NEXT_CLASS = 6
        private const val ACT_UNLOCK_CLASS = 7
        private const val ACT_CLAIM_MISSION = 8
        private const val ACT_START_RUN = 9
        private const val ACT_START_BOSS_RUSH = 10
        private const val ACT_CYCLE_DIFF = 11
        private const val ACT_START_DAILY = 12
        private const val ACT_OPEN_ARMORY = 13
        private const val ACT_OPEN_BESTIARY = 14
        private const val ACT_OPEN_ACHIEVEMENTS = 15
        private const val ACT_OPEN_COOP = 16
        private const val ACT_BACK_TO_MENU = 17
        private const val ACT_SET_ARMORY_TAB = 18
        private const val ACT_BUY_ARMORY = 19
        private const val ACT_BUY_WEAPON = 20
        private const val ACT_TOGGLE_RELIC = 21
        private const val ACT_SELECT_SKIN = 22
        private const val ACT_HOST_COOP = 23
        private const val ACT_JOIN_COOP = 24
        private const val ACT_PICK_DRAFT = 25
        private const val ACT_REROLL_DRAFT = 26
        private const val ACT_BANISH_DRAFT = 27
        private const val ACT_CLOSE_CHEST = 28
        private const val ACT_RESUME_GAME = 29
        private const val ACT_END_RUN = 30
        private const val ACT_REPLAY_RUN = 31
        private const val ACT_SET_CODEX_TAB = 32
        private const val ACT_UNLOCK_LORE = 33
        private const val ACT_COOP_CYCLE_CLASS = 39
        private const val ACT_COOP_CYCLE_SKIN = 40
        private const val ACT_CYCLE_CHAPTER = 41
        private const val ACT_CLAIM_BOUNTY = 42
        private const val ACT_BUY_HERO_SHARDS = 43
        private const val ACT_JOIN_DISCOVERED_ROOM = 44
        private const val ACT_PICK_APEX_RELIC = 45
        private const val ACT_TOGGLE_PERF_MODE = 46
        private const val ACT_RESET_SEEN_ENEMIES = 47
        private const val ACT_DISMISS_SPOTLIGHT = 48
        private const val ACT_OPEN_BASTION = 49
        private const val ACT_TOGGLE_COOP_MODE = 50
        private const val ACT_TOGGLE_PVP_ROLE = 51
        private const val ACT_CYCLE_PVP_BOSS = 52
        private const val ACT_PVP_SKILL = 53
        private const val ACT_PVP_SWAP_REMATCH = 54
        private const val ACT_COOP_CONTINUE_SOLO = 55
        private const val ACT_COOP_EXIT_TIMEOUT = 56
        private const val ACT_TOGGLE_GHOST_REPLAY = 57
        private const val ACT_CYCLE_RUSH_BOSS = 58
        private const val ACT_CYCLE_SUPPORT = 59
        private const val ACT_TRIGGER_SUPPORT = 60
        private const val ACT_OPEN_SETTINGS = 61
        private const val ACT_CLOSE_SETTINGS = 62
        private const val ACT_EXPORT_SAVE = 63
        private const val ACT_IMPORT_SAVE = 64
        private const val ACT_OPEN_MODE_MODAL = 65
        private const val ACT_CLOSE_MODE_MODAL = 66
        private const val ACT_SELECT_MODE = 67
        private const val ACT_DEPLOY_SELECTED_MODE = 68
        private const val ACT_CYCLE_START_WEAPON = 69
        private const val ACT_CYCLE_HUD_SCALE = 70
    }

    private val audio = ProceduralAudio(context)
    private val upgrades = UpgradeSystem(context)
    val sharedAudio: ProceduralAudio get() = audio
    val sharedUpgrades: UpgradeSystem get() = upgrades
    var onLaunchBastion: (() -> Unit)? = null
    private val coop = LocalCoopManager(context)
    private val engine = GameEngine(upgrades, audio).apply { coopManager = coop }
    private val demoEngine = GameEngine(upgrades, audio).apply { isDemoMode = true }
    private val renderer = VectorRenderer()

    private var state = GameState.MENU
    private var running = false
    private var lastFrameNanos = 0L
    private var totalTimeSec = 0f

    // Safe area top inset & density helpers
    private var safeTop = 36f
    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun sp(v: Float): Float = v * resources.displayMetrics.scaledDensity

    // Pre-filtered 20 Era Enemies for Codex (zero per-frame allocation)
    private val codexEraEnemies = EnemyType.entries.filter { it.era in 1..5 }

    // Previewed ship class index on Main Menu (5 ships)
    private var previewClassIdx = upgrades.selectedClass.ordinal

    // Virtual joystick
    private var joyActive = false
    private var joyPointerId = -1
    private var joyBaseX = 0f
    private var joyBaseY = 0f
    private var joyKnobX = 0f
    private var joyKnobY = 0f
    private val joyMaxRadius: Float get() = dp(48f)

    // Level-up draft cards
    private var draftCards: List<InRunUpgrade> = emptyList()

    // Boss chest roulette state
    private var chestRewards: List<InRunUpgrade> = emptyList()
    private var chestDroppedRelic: SpaceRelic? = null
    private var chestGold = 0
    private var chestAnimTimer = 0f
    private var apexRelicOptions: List<ApexRelicOption> = emptyList()
    private var bossChestRewardOptions: List<BossChestSystem.BossChestRewardOption> = emptyList()
    private var coopClientClassIdx = 0
    private var coopClientSkinIdx = 0
    private var selectedRushBossIdx = -1 // -1 = 15-Boss Gauntlet, 0..14 = Single Boss Trial
    private var victoryChapter: GameChapter = GameChapter.SECTOR_BREACH
    private var victoryBonusShards = 0
    private var spotlightEnemyType: EnemyType? = null
    private var spotlightEnemyId: Int = -1
    private var spotlightGuardTimer: Float = 0f
    private val rouletteSpinLabels = arrayOf(
        " سرعة فائقة",
        " ضرر حرج",
        " درع طاقة",
        " ذهب مضاعف",
        " أثر فضائي نادر"
    )

    // Game over stats
    private var lastWave = 1
    private var lastKills = 0
    private var lastGold = 0
    private var lastUnlocked: List<MysteryWeapon> = emptyList()

    // Scrollable modal state (Armory, Bestiary, Achievements)
    private var codexTab = 0
    private var armoryTab = 0 // 0=Upgrades, 1=Weapons, 2=Relics, 3=Skins
    private var showSettingsModal = false
    private var showModeModal = false
    private var selectedMenuMode = 0 // 0=Survival, 1=BossRush, 2=Bastion, 3=Daily
    private var saveStatusMsg = ""
    private var saveStatusColor = 0xFF22D3EE.toInt()
    private var saveStatusTimer = 0f
    private var modalScrollY = 0f
    private var modalMaxScroll = 0f
    private var dragStartY = 0f
    private var dragLastY = 0f
    private var isDraggingScroll = false
    private var cachedSuggestedIp = "192.168.43.1"

    // Pre-allocated HitBox pool (zero per-frame allocations)
    private val hitBoxPool = Array(48) { HitBoxSlot() }
    private var activeHitBoxCount = 0
    val uiMetrics = UiMetrics()

    // Reusable UI Paints & Paths
    private val uiFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val uiStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val uiSubText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    private val tempRect = RectF()
    private val panelPath = Path()

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        initDemoShowcaseBattle()

        engine.onLevelUpNeeded = { cards ->
            draftCards = cards
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
            state = GameState.LEVEL_UP
        }

        engine.onBossChestOpened = { rewards, jackpot, relic ->
            chestRewards = rewards
            chestGold = jackpot
            chestDroppedRelic = relic
            chestAnimTimer = 0f
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
            state = GameState.CHEST_ROULETTE
        }

        engine.onBossChestRewardOpened = { opts ->
            bossChestRewardOptions = opts
        }
        engine.onApexCoreOpened = { opts ->
            apexRelicOptions = opts
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
            state = GameState.APEX_RELIC
        }

        engine.onClientCoopModalNeeded = { modalType, choiceIds ->
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
            if (modalType == 1) {
                val p2Cards = upgrades.rollDraftOptions(
                    emptyMap(), 1, emptySet(), emptySet(), emptySet(), emptyMap(), engine.p2Class
                )
                draftCards = choiceIds.mapIndexed { idx, cid ->
                    p2Cards.firstOrNull { it.id == cid }
                        ?: MysteryWeapon.entries.firstOrNull { it.id == cid }?.let { w ->
                            InRunUpgrade(w.id, w.nameAr, w.descAr, Rarity.RARE, "", w.ownerClass, weapon = w)
                        }
                        ?: p2Cards.getOrElse(idx) { p2Cards.first() }
                }
                state = GameState.LEVEL_UP
            } else if (modalType == 2) {
                apexRelicOptions = listOf(
                    ApexRelicOption(ApexRelicType.SUMMON_CLONE, "تعزيز القوة (+25%)", "رفع ضرر الشريك +25%", "", 0xFF38BDF8.toInt()),
                    ApexRelicOption(ApexRelicType.CLASS_ULTIMATE, "مهارة الألتيمت", "فتح/ترقية زر المهارة القصوى", "", 0xFFA855F7.toInt()),
                    ApexRelicOption(ApexRelicType.CURSED_DEAL, " صفقة ملعونة", "قوة هائلة مقابل ثمن خطير", "", 0xFFEF4444.toInt(), cursedDeal = CursedDealType.GLASS_CANNON)
                )
                state = GameState.APEX_RELIC
            }
        }

        engine.onChapterCleared = { ch, bonus ->
            victoryChapter = ch
            victoryBonusShards = bonus
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
            state = GameState.VICTORY
        }

        engine.onNewThreatDetected = { type, eid ->
            spotlightEnemyType = type
            spotlightEnemyId = eid
            spotlightGuardTimer = 0.40f
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
            state = GameState.THREAT_SPOTLIGHT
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

    private fun initDemoShowcaseBattle() {
        audio.suppressSfx = true
        demoEngine.startNewRun()
        demoEngine.wave = 4
        demoEngine.elapsedRunTime = 14f
        demoEngine.multishot = 3
        demoEngine.droneLevel = 2
        demoEngine.hasSecondDrone = true
        demoEngine.activeWeapons[MysteryWeapon.AEGIS_ORBITALS] = 3
        demoEngine.activeWeapons[MysteryWeapon.PLASMA_BROADSWORD] = 2
        demoEngine.bannerTimer = 0f
        for (i in 0 until 8) {
            val a = (i * 0.78f)
            demoEngine.enemies.add(
                Enemy(
                    id = 500 + i,
                    type = if (i % 3 == 0) EnemyType.SPITTER else if (i % 4 == 0) EnemyType.VOLATILE_RUNNER else EnemyType.SWARMER,
                    x = cos(a) * 340f,
                    y = sin(a) * 340f,
                    hp = 45f,
                    maxHp = 45f,
                    speed = 135f,
                    radius = 22f
                )
            )
        }
        audio.suppressSfx = false
    }

    private fun updateDemoAi(dt: Float) {
        val previewCls = HeroClass.entries.getOrElse(previewClassIdx) { upgrades.selectedClass }
        demoEngine.playerClass = previewCls
        demoEngine.playerSkin = upgrades.selectedSkin
        demoEngine.bannerTimer = 0f

        var threatX = 0f
        var threatY = 0f
        var closeCount = 0
        for (e in demoEngine.enemies) {
            val dx = demoEngine.playerX - e.x
            val dy = demoEngine.playerY - e.y
            val d = hypot(dx, dy)
            if (d in 1f..260f) {
                threatX += (dx / d) * (260f - d)
                threatY += (dy / d) * (260f - d)
                closeCount++
            }
        }

        if (closeCount > 0) {
            val mag = max(1f, hypot(threatX, threatY))
            demoEngine.inputX = (threatX / mag) * 0.85f + cos(totalTimeSec * 1.4f) * 0.35f
            demoEngine.inputY = (threatY / mag) * 0.85f + sin(totalTimeSec * 1.4f) * 0.35f
            if (closeCount >= 3 && demoEngine.dashCooldown <= 0f) {
                demoEngine.triggerDash()
            }
        } else {
            demoEngine.inputX = cos(totalTimeSec * 0.9f) * 0.75f
            demoEngine.inputY = sin(totalTimeSec * 1.15f) * 0.75f
        }

        audio.suppressSfx = true
        demoEngine.update(dt)
        audio.suppressSfx = false
    }

    private fun registerHitBox(left: Float, top: Float, right: Float, bottom: Float, actionId: Int, argIndex: Int = 0) {
        if (activeHitBoxCount >= hitBoxPool.size) return
        val slot = hitBoxPool[activeHitBoxCount++]
        slot.rect.set(left, top, right, bottom)
        slot.actionId = actionId
        slot.argIndex = argIndex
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

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        engine.viewWidth = w.toFloat()
        engine.viewHeight = h.toFloat()
        demoEngine.viewWidth = w.toFloat()
        demoEngine.viewHeight = h.toFloat()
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
        coop.stop()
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
        coop.stop()
        audio.release()
        renderer.release()
    }

    private fun isScrollableModalState(): Boolean {
        return state == GameState.ARMORY || state == GameState.BESTIARY || state == GameState.ACHIEVEMENTS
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
            GameState.THREAT_SPOTLIGHT -> {
                if (spotlightGuardTimer <= 0f) state = GameState.PLAYING
                true
            }
            GameState.ARMORY, GameState.BESTIARY, GameState.ACHIEVEMENTS, GameState.GAME_OVER, GameState.VICTORY, GameState.COOP_LOBBY -> {
                coop.stop()
                audio.notifyMenuOrRestState(true)
                state = GameState.MENU
                true
            }
            GameState.LEVEL_UP, GameState.CHEST_ROULETTE, GameState.APEX_RELIC -> true
            GameState.MENU -> when {
                showSettingsModal -> {
                    showSettingsModal = false
                    true
                }
                showModeModal -> {
                    showModeModal = false
                    true
                }
                else -> false
            }
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = frameTimeNanos
        totalTimeSec += dt
        if (saveStatusTimer > 0f) {
            saveStatusTimer = (saveStatusTimer - dt).coerceAtLeast(0f)
        }

        // Authoritative BGM state & 40% ducking + 600ms smooth crossfade
        val desiredBgm = when (state) {
            GameState.PLAYING, GameState.LEVEL_UP, GameState.CHEST_ROULETTE, GameState.PAUSED ->
                if (engine.isBossPhaseActive) ProceduralAudio.BgmState.BOSS else ProceduralAudio.BgmState.COMBAT
            else -> ProceduralAudio.BgmState.REST_OR_MENU
        }
        audio.syncBgmState(desiredBgm)
        audio.setMusicDucked(state == GameState.LEVEL_UP || state == GameState.CHEST_ROULETTE || state == GameState.PAUSED)
        audio.updateMusic(dt)

        when (state) {
            GameState.PLAYING -> engine.update(dt)
            GameState.LEVEL_UP, GameState.PAUSED, GameState.CHEST_ROULETTE -> {
                if (state == GameState.CHEST_ROULETTE) chestAnimTimer += dt
                if (engine.isCoopActive && engine.isCoopHost) {
                    coop.sendHostState(engine, isPaused = true)
                }
            }
            GameState.THREAT_SPOTLIGHT -> {
                if (spotlightGuardTimer > 0f) spotlightGuardTimer = max(0f, spotlightGuardTimer - dt)
            }
            GameState.MENU, GameState.ARMORY, GameState.BESTIARY, GameState.ACHIEVEMENTS, GameState.COOP_LOBBY -> {
                updateDemoAi(dt)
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

        activeHitBoxCount = 0
        uiMetrics.update(w, h, resources.displayMetrics.density, resources.displayMetrics.scaledDensity, upgrades.hudScale)

        val useDemo = state == GameState.MENU || state == GameState.ARMORY ||
            state == GameState.BESTIARY || state == GameState.ACHIEVEMENTS || state == GameState.COOP_LOBBY
        renderer.renderWorld(canvas, if (useDemo) demoEngine else engine, w, h, totalTimeSec)

        when (state) {
            GameState.MENU -> drawMenu(canvas, w, h)
            GameState.ARMORY -> drawArmory(canvas, w, h)
            GameState.BESTIARY -> drawBestiary(canvas, w, h)
            GameState.ACHIEVEMENTS -> drawAchievements(canvas, w, h)
            GameState.COOP_LOBBY -> drawCoopLobby(canvas, w, h)
            GameState.PLAYING -> {
                if (engine.killCamTimer <= 0f) {
                    renderer.renderJoystick(canvas, joyActive, joyBaseX, joyBaseY, joyKnobX, joyKnobY, uiMetrics)
                    if (engine.isPvpMode && engine.localPvpRole == PvpRole.BOSS) {
                        drawPvpBossSkillButtons(canvas, w, h)
                    } else {
                        renderer.renderDashButton(canvas, engine, w, h, uiMetrics)
                        renderer.renderUltimateButton(canvas, engine, w, h, uiMetrics)
                        renderer.renderSupportButton(canvas, engine, w, h, resources.displayMetrics.density, uiMetrics)
                        registerHudHitBoxes()
                    }
                    renderer.renderHud(canvas, engine, w, safeTop, audio, uiMetrics)
                }
                if (engine.isPvpMode && engine.pvpBoss.winnerRole != null) {
                    drawPvpOutcomeOverlay(canvas, w, h)
                }
                if (engine.isCoopActive && (coop.isReconnecting || coop.reconnectTimedOut)) {
                    drawReconnectOverlay(canvas, w, h)
                }
            }
            GameState.LEVEL_UP -> {
                renderer.renderHud(canvas, engine, w, safeTop, audio, uiMetrics)
                drawLevelUpModal(canvas, w, h)
            }
            GameState.CHEST_ROULETTE -> {
                renderer.renderHud(canvas, engine, w, safeTop, audio, uiMetrics)
                drawChestRouletteModal(canvas, w, h)
            }
            GameState.APEX_RELIC -> {
                renderer.renderHud(canvas, engine, w, safeTop, audio, uiMetrics)
                drawApexRelicModal(canvas, w, h)
            }
            GameState.PAUSED -> {
                renderer.renderHud(canvas, engine, w, safeTop, audio, uiMetrics)
                drawPauseModal(canvas, w, h)
            }
            GameState.THREAT_SPOTLIGHT -> {
                renderer.renderHud(canvas, engine, w, safeTop, audio, uiMetrics)
                drawThreatSpotlightModal(canvas, w, h)
            }
            GameState.VICTORY -> drawVictoryModal(canvas, w, h)
            GameState.GAME_OVER -> drawGameOverModal(canvas, w, h)
        }
    }

    private fun registerHudHitBoxes() {
        val topY = safeTop + 26f
        val btnSize = max(100f, uiMetrics.hudBtnHeight)
        val btnGap = 10f
        val startX = 16f
        registerHitBox(startX, topY, startX + btnSize, topY + btnSize, ACT_HUD_PAUSE)
        val muteX = startX + btnSize + btnGap
        registerHitBox(muteX, topY, muteX + btnSize, topY + btnSize, ACT_TOGGLE_MUTE)
        val musicX = startX + (btnSize + btnGap) * 2f
        registerHitBox(musicX, topY, musicX + btnSize, topY + btnSize, ACT_TOGGLE_MUSIC)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w > 0f && h > 0f) {
            val supR = uiMetrics.combatBtnSize * 0.46f + uiMetrics.combatHitSlop
            val supCx = w - uiMetrics.combatBtnSize * 0.5f - uiMetrics.combatBtnGap
            val supCy = h - uiMetrics.combatBtnSize * 1.5f - uiMetrics.combatBtnGap * 2f - 28f
            registerHitBox(supCx - supR, supCy - supR, supCx + supR, supCy + supR, ACT_TRIGGER_SUPPORT)
        }
    }

    private fun drawMenu(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0x7A050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val topY = safeTop + 16f
        val hc = HeroClass.entries.getOrElse(previewClassIdx) { HeroClass.CYBER_VANGUARD }

        // ZONE 1: TOP SLIM BAR (Hero PFP + Gold + Void Shards + Settings)
        val pfpSize = 54f
        val pfpCx = 20f + pfpSize * 0.5f
        val pfpCy = topY + pfpSize * 0.5f
        tempRect.set(20f, topY, 20f + pfpSize, topY + pfpSize)
        canvas.drawBitmap(renderer.spriteCache.getHeroPortrait(hc), null, tempRect, null)
        PortraitRenderer.drawLivePortraitOverlay(canvas, uiStroke, pfpCx, pfpCy, pfpSize * 0.5f, hc.accentColor, totalTimeSec)
        registerHitBox(16f, topY - 4f, 24f + pfpSize, topY + pfpSize + 4f, ACT_OPEN_ARMORY)

        // Settings Gear Button (Top Right)
        val gearX = w - 76f
        renderer.buildChamferedRect(panelPath, gearX, topY, gearX + 56f, topY + 50f, 11f)
        uiFill.color = 0xDD0F172A.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFF38BDF8.toInt()
        uiStroke.strokeWidth = 2f
        canvas.drawPath(panelPath, uiStroke)
        VectorIconRenderer.drawIcon(canvas, VectorIconKind.SETTINGS, gearX + 28f, topY + 25f, 24f, 0xFF38BDF8.toInt(), uiFill, uiStroke, panelPath)
        registerHitBox(gearX, topY, gearX + 56f, topY + 50f, ACT_OPEN_SETTINGS)

        // Void Shards Pill
        val shardPillW = 128f
        val shardPillX = gearX - shardPillW - 10f
        renderer.buildChamferedRect(panelPath, shardPillX, topY, shardPillX + shardPillW, topY + 50f, 11f)
        uiFill.color = 0xDD0F172A.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFFA855F7.toInt()
        uiStroke.strokeWidth = 2f
        canvas.drawPath(panelPath, uiStroke)
        VectorIconRenderer.drawIcon(canvas, VectorIconKind.SHARDS, shardPillX + 22f, topY + 25f, 18f, 0xFFA855F7.toInt(), uiFill, uiStroke, panelPath)
        renderer.drawShadowedText(canvas, "${upgrades.voidShards}", shardPillX + shardPillW * 0.62f, topY + 33f, 20f, 0xFFE9D5FF.toInt())

        // Gold Pill
        val goldPillW = 148f
        val goldPillX = shardPillX - goldPillW - 10f
        renderer.buildChamferedRect(panelPath, goldPillX, topY, goldPillX + goldPillW, topY + 50f, 11f)
        uiFill.color = 0xDD0F172A.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFFF59E0B.toInt()
        uiStroke.strokeWidth = 2f
        canvas.drawPath(panelPath, uiStroke)
        VectorIconRenderer.drawIcon(canvas, VectorIconKind.GOLD, goldPillX + 22f, topY + 25f, 18f, 0xFFF59E0B.toInt(), uiFill, uiStroke, panelPath)
        renderer.drawShadowedText(canvas, "${upgrades.gold}", goldPillX + goldPillW * 0.62f, topY + 33f, 20f, 0xFFFEF08A.toInt())

        // Conditional Nemesis Alert Chip (only if activeNemesis != null)
        engine.nemesisSystem.activeNemesis?.let { nem ->
            val nemW = min(580f, w - 48f)
            val nemX = (w - nemW) * 0.5f
            val nemY = topY + 60f
            renderer.buildChamferedRect(panelPath, nemX, nemY, nemX + nemW, nemY + 32f, 9f)
            uiFill.color = 0xCC2A0A12.toInt()
            canvas.drawPath(panelPath, uiFill)
            uiStroke.color = 0xFFFF2A4B.toInt()
            uiStroke.strokeWidth = 2f
            canvas.drawPath(panelPath, uiStroke)
            VectorIconRenderer.drawIcon(canvas, VectorIconKind.NEMESIS_CROWN, nemX + 22f, nemY + 16f, 16f, 0xFFFF2A4B.toInt(), uiFill, uiStroke, panelPath)
            renderer.drawShadowedText(
                canvas,
                "نيميسيس: ${nem.callsign} • رتبة ${nem.rank} (${engine.nemesisSystem.stolenTraitLabelAr(nem.stolenClass)})",
                nemX + nemW * 0.54f, nemY + 22f, 14f, 0xFFFCA5A5.toInt()
            )
        }

        // ZONE 2: CENTER LIVE HANGAR (Title + Class Selector + Support Badge, leaving arena visible)
        val cy = h * 0.165f
        renderer.models.drawAdditiveBloom(canvas, w * 0.5f, cy, 115f, upgrades.selectedSkin.primaryColor, 110)
        uiStroke.color = 0x6606B6D4
        uiStroke.strokeWidth = 2.6f
        canvas.drawCircle(w * 0.5f, cy, 68f + sin(totalTimeSec * 3f) * 3f, uiStroke)
        renderer.drawShadowedText(canvas, "VOID CORE", w * 0.5f, cy + 6f, 48f, 0xFF22D3EE.toInt())
        renderer.drawShadowedText(
            canvas,
            "نواة الفراغ v8.4 • أعلى موجة: ${upgrades.bestWave} • الإنجازات: ${upgrades.unlockedAchievementCount()}/15",
            w * 0.5f, cy + 38f, 17f, 0xFFE2E8F0.toInt()
        )

        // Hero Class Selector Strip
        val clsW = min(640f, w - 48f)
        val clsLeft = (w - clsW) * 0.5f
        val clsTop = h * 0.245f
        val unlocked = upgrades.isClassUnlocked(hc)
        val selected = upgrades.selectedClass == hc

        drawChamferedButton(canvas, clsLeft, clsTop, 64f, 54f, "<", 0xDD0F172A.toInt(), hc.accentColor, ACT_NEXT_CLASS, textSize = 24f)
        drawChamferedButton(canvas, clsLeft + clsW - 64f, clsTop, 64f, 54f, ">", 0xDD0F172A.toInt(), hc.accentColor, ACT_PREV_CLASS, textSize = 24f)

        val midW = clsW - 144f
        val shipLabel = when {
            selected -> "${hc.nameAr} (${previewClassIdx + 1}/${HeroClass.entries.size})"
            unlocked -> "اختيار: ${hc.nameAr} (${previewClassIdx + 1}/${HeroClass.entries.size})"
            else -> "فتح ${hc.nameAr} — ${hc.unlockGold} (أو م${hc.unlockWave})"
        }
        drawChamferedButton(
            canvas, clsLeft + 72f, clsTop, midW, 54f, shipLabel,
            if (selected) hc.accentColor else 0xDD0F172A.toInt(),
            hc.accentColor, ACT_UNLOCK_CLASS, previewClassIdx, 19f,
            if (selected) 0xFF050811.toInt() else Color.WHITE
        )
        renderer.drawShadowedText(canvas, hc.descAr, w * 0.5f, clsTop + 76f, 16f, hc.accentColor)

        // Tactical Support Chip
        val sup = upgrades.selectedSupport
        val supTop = clsTop + 92f
        renderer.buildChamferedRect(panelPath, clsLeft, supTop, clsLeft + clsW, supTop + 40f, 10f)
        uiFill.color = 0xDD0F172A.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = sup.accentColor
        uiStroke.strokeWidth = 2f
        canvas.drawPath(panelPath, uiStroke)
        val supIcon = when (sup) {
            TacticalSupportType.AI_PHANTOM -> VectorIconKind.SUPPORT_PHANTOM
            TacticalSupportType.NEURAL_HIJACK -> VectorIconKind.SUPPORT_HIJACK
            TacticalSupportType.HERO_SUMMON -> VectorIconKind.SUPPORT_SUMMON
        }
        VectorIconRenderer.drawIcon(canvas, supIcon, clsLeft + 26f, supTop + 20f, 18f, sup.accentColor, uiFill, uiStroke, panelPath)
        renderer.drawShadowedText(canvas, "الدعم التكتيكي: ${sup.nameAr} • ${sup.descAr}", clsLeft + clsW * 0.54f, supTop + 26f, 14f, sup.accentColor)
        registerHitBox(clsLeft, supTop, clsLeft + clsW, supTop + 40f, ACT_CYCLE_SUPPORT)

        // Starting Weapon Selector Chip (Open Pool Loadout)
        val sw = upgrades.selectedStartWeapon
        val swTop = supTop + 46f
        renderer.buildChamferedRect(panelPath, clsLeft, swTop, clsLeft + clsW, swTop + 36f, 9f)
        uiFill.color = 0xDD0F172A.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = sw.color
        uiStroke.strokeWidth = 1.8f
        canvas.drawPath(panelPath, uiStroke)
        val minTxt = max(uiMetrics.minTextPx, 26f)
        val priTxt = max(uiMetrics.primaryBtnTextPx, minTxt)
        VectorIconRenderer.drawIcon(canvas, VectorIconKind.WEAPON_PLASMA, clsLeft + 24f, swTop + 20f, 18f, sw.color, uiFill, uiStroke, panelPath)
        renderer.drawShadowedText(canvas, "السلاح الابتدائي: ${sw.nameAr} • مفتوح للجميع", clsLeft + clsW * 0.54f, swTop + 26f, minTxt, sw.color)
        registerHitBox(clsLeft, swTop, clsLeft + clsW, swTop + 42f, ACT_CYCLE_START_WEAPON)

        // Compact Mission Banner (single active un-claimed or first mission)
        var missionIdx = 0
        for (i in upgrades.missions.indices) {
            if (upgrades.missions[i].isComplete) {
                missionIdx = i
                break
            }
        }
        val m = upgrades.missions.getOrNull(missionIdx)
        if (m != null) {
            val my = swTop + 48f
            val mH = max(52f, uiMetrics.hudBtnHeight * 0.52f)
            renderer.buildChamferedRect(panelPath, clsLeft, my, clsLeft + clsW, my + mH, 10f)
            uiFill.color = 0xD00B1222.toInt()
            canvas.drawPath(panelPath, uiFill)
            uiStroke.color = if (m.isComplete) 0xFF10B981.toInt() else 0xFF334155.toInt()
            uiStroke.strokeWidth = 1.8f
            canvas.drawPath(panelPath, uiStroke)
            renderer.drawShadowedText(
                canvas, "${m.titleAr()} (${m.progress}/${m.target})",
                clsLeft + clsW - 16f, my + mH * 0.65f, minTxt, Color.WHITE, align = Paint.Align.RIGHT
            )
            if (m.isComplete) {
                drawChamferedButton(
                    canvas, clsLeft + 10f, my + 4f, 152f, mH - 8f,
                    "استلم +${m.rewardGold}", 0xFF10B981.toInt(), Color.WHITE,
                    ACT_CLAIM_MISSION, missionIdx, minTxt, 0xFF050811.toInt()
                )
            } else {
                renderer.drawShadowedText(canvas, "+${m.rewardGold}", clsLeft + 16f, my + mH * 0.65f, minTxt, 0xFFF59E0B.toInt(), align = Paint.Align.LEFT)
            }
        }

        // ZONE 3: BOTTOM 2-TAP ACTION DOCK (<= 3 buttons per row, >= 50dp height via UiMetrics)
        val dockW = min(680f, w - 32f)
        val dockLeft = (w - dockW) * 0.5f
        val btnH = max(100f, uiMetrics.hudBtnHeight)
        val rowGap = max(8f, 4f * resources.displayMetrics.density)
        val deployH = max(btnH * 1.12f, 74f)
        val deployY = h - dp(12f) - deployH - max(30f, minTxt + 8f)
        val row3Y = deployY - btnH - rowGap
        val row2Y = row3Y - btnH - rowGap
        val navY = row2Y - btnH - rowGap
        val navGap = 10f
        val navW = (dockW - navGap * 2f) / 3f

        // Row 1: 3 Primary Tabs (Loadout / Archive / Wi-Fi)
        drawChamferedButton(canvas, dockLeft + (navW + navGap) * 2f, navY, navW, btnH, "العتاد", 0xDD0F172A.toInt(), 0xFFF59E0B.toInt(), ACT_OPEN_ARMORY, textSize = minTxt, textColor = 0xFFF59E0B.toInt())
        drawChamferedButton(canvas, dockLeft + (navW + navGap) * 1f, navY, navW, btnH, "الأرشيف", 0xDD0F172A.toInt(), 0xFFA855F7.toInt(), ACT_OPEN_BESTIARY, textSize = minTxt, textColor = 0xFFE9D5FF.toInt())
        drawChamferedButton(canvas, dockLeft, navY, navW, btnH, "Wi-Fi", 0xDD0F172A.toInt(), 0xFF38BDF8.toInt(), ACT_OPEN_COOP, textSize = minTxt, textColor = 0xFF38BDF8.toInt())

        // Row 2: Achievements + Chapter + Difficulty (3 items)
        val ch = upgrades.selectedChapter
        val diff = upgrades.selectedDifficulty
        val modeLabel = when (selectedMenuMode) {
            1 -> "الطور: الزعماء"
            2 -> "الطور: الحصن"
            3 -> "الطور: اليومي"
            else -> "الطور: البقاء"
        }
        val modeColor = when (selectedMenuMode) {
            1 -> 0xFFF59E0B.toInt()
            2 -> 0xFF38BDF8.toInt()
            3 -> 0xFFA855F7.toInt()
            else -> 0xFF22D3EE.toInt()
        }
        drawChamferedButton(canvas, dockLeft + (navW + navGap) * 2f, row2Y, navW, btnH, "الإنجازات", 0xDD0F172A.toInt(), 0xFF10B981.toInt(), ACT_OPEN_ACHIEVEMENTS, textSize = minTxt, textColor = 0xFF6EE7B7.toInt())
        drawChamferedButton(canvas, dockLeft + (navW + navGap) * 1f, row2Y, navW, btnH, ch.nameAr, 0xDD0F172A.toInt(), ch.gridColor, ACT_CYCLE_CHAPTER, textSize = minTxt, textColor = ch.gridColor)
        drawChamferedButton(canvas, dockLeft, row2Y, navW, btnH, diff.nameAr, 0xDD0F172A.toInt(), diff.color, ACT_CYCLE_DIFF, textSize = minTxt, textColor = diff.color)

        // Row 3: Mode Selector (+ Boss Rush sub-controls when Boss Rush is active, max 3 items)
        if (selectedMenuMode == 1) {
            val rushTargetLbl = if (selectedRushBossIdx < 0) "غريزة الفراغ (15)" else BossArchetype.entries[selectedRushBossIdx].nameAr
            val ghostLbl = if (engine.bossRush.ghostEnabled) "الشبح: مفعل" else "الشبح: معطل"
            drawChamferedButton(canvas, dockLeft + (navW + navGap) * 2f, row3Y, navW, btnH, rushTargetLbl, 0xDD1E1B4B.toInt(), 0xFFF59E0B.toInt(), ACT_CYCLE_RUSH_BOSS, textSize = minTxt, textColor = 0xFFFEF08A.toInt())
            drawChamferedButton(canvas, dockLeft + (navW + navGap) * 1f, row3Y, navW, btnH, ghostLbl, 0xDD0F172A.toInt(), 0xFF22D3EE.toInt(), ACT_TOGGLE_GHOST_REPLAY, textSize = minTxt, textColor = 0xFF22D3EE.toInt())
            drawChamferedButton(canvas, dockLeft, row3Y, navW, btnH, modeLabel, 0xDD152238.toInt(), modeColor, ACT_OPEN_MODE_MODAL, textSize = minTxt, textColor = modeColor)
        } else {
            drawChamferedButton(canvas, dockLeft, row3Y, dockW, btnH, modeLabel, 0xDD152238.toInt(), modeColor, ACT_OPEN_MODE_MODAL, textSize = priTxt, textColor = modeColor)
        }

        // Row 4: Primary DEPLOY / انطلاق CTA
        renderer.models.drawAdditiveBloom(canvas, w * 0.5f, deployY + deployH * 0.5f, 150f, modeColor, 115)
        val deployText = when (selectedMenuMode) {
            1 -> "انطلاق — تحدي الزعماء"
            2 -> "انطلاق — VOID BASTION"
            3 -> "انطلاق — التحدي اليومي"
            else -> "انطلاق — ابدأ القتال"
        }
        drawChamferedButton(canvas, dockLeft, deployY, dockW, deployH, deployText, modeColor, Color.WHITE, ACT_DEPLOY_SELECTED_MODE, textSize = max(priTxt, 28f), textColor = 0xFF050811.toInt())

        renderer.drawShadowedText(canvas, "اسحب للتحرك • زر الاندفاع بالأسفل • التصويب تلقائي", w * 0.5f, h - 14f, minTxt, 0xFF94A3B8.toInt())

        if (showSettingsModal) {
            drawSettingsModal(canvas, w, h)
        } else if (showModeModal) {
            drawModeSelectorModal(canvas, w, h)
        }
    }

    private fun drawModeSelectorModal(canvas: Canvas, w: Float, h: Float) {
        activeHitBoxCount = 0
        uiMetrics.update(w, h, resources.displayMetrics.density, resources.displayMetrics.scaledDensity, upgrades.hudScale)
        uiFill.color = 0xD8050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val cardW = min(640f, w - 44f)
        val cardLeft = (w - cardW) * 0.5f
        val top = h * 0.16f
        val modalH = 600f

        renderer.buildChamferedRect(panelPath, cardLeft, top, cardLeft + cardW, top + modalH, 22f)
        uiFill.color = 0xF20B1222.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFF22D3EE.toInt()
        uiStroke.strokeWidth = 3f
        canvas.drawPath(panelPath, uiStroke)

        renderer.drawShadowedText(canvas, "اختر طور اللعب", w * 0.5f, top + 46f, 28f, Color.WHITE)

        val titles = arrayOf(
            "البقاء — SURVIVAL",
            "تحدي الزعماء — BOSS RUSH",
            "دفاع الحصن — VOID BASTION",
            "التحدي اليومي — DAILY"
        )
        val descs = arrayOf(
            "${upgrades.selectedChapter.nameAr} • ${upgrades.selectedDifficulty.nameAr}",
            if (selectedRushBossIdx < 0) "مواجهة 15 زعيم متتالي" else "مواجهة ${BossArchetype.entries[selectedRushBossIdx].nameAr}",
            "أعلى موجة: ${upgrades.bastionHighestWave}/20 • دفاع تكتيكي",
            "قواعد متجددة يومياً ومكافآت مضاعفة"
        )
        val colors = intArrayOf(0xFF22D3EE.toInt(), 0xFFF59E0B.toInt(), 0xFF38BDF8.toInt(), 0xFFA855F7.toInt())

        for (i in 0 until 4) {
            val cy = top + 76f + i * 106f
            val isSel = selectedMenuMode == i
            renderer.buildChamferedRect(panelPath, cardLeft + 24f, cy, cardLeft + cardW - 24f, cy + 92f, 14f)
            uiFill.color = if (isSel) 0xFF152238.toInt() else 0xCC0F172A.toInt()
            canvas.drawPath(panelPath, uiFill)
            uiStroke.color = colors[i]
            uiStroke.strokeWidth = if (isSel) 3.2f else 1.8f
            canvas.drawPath(panelPath, uiStroke)

            if (i == 1 && selectedRushBossIdx >= 0) {
                val bossArch = BossArchetype.entries[selectedRushBossIdx]
                tempRect.set(cardLeft + 36f, cy + 14f, cardLeft + 100f, cy + 78f)
                canvas.drawBitmap(renderer.spriteCache.getBossPortrait(bossArch), null, tempRect, null)
            } else {
                val iconKind = when (i) {
                    1 -> VectorIconKind.BOSS_RUSH
                    2 -> VectorIconKind.TURRET
                    3 -> VectorIconKind.SHARDS
                    else -> VectorIconKind.WEAPON_PLASMA
                }
                VectorIconRenderer.drawIcon(canvas, iconKind, cardLeft + 64f, cy + 46f, 34f, colors[i], uiFill, uiStroke, panelPath)
            }

            renderer.drawShadowedText(canvas, titles[i], cardLeft + cardW - 40f, cy + 38f, 20f, colors[i], align = Paint.Align.RIGHT)
            renderer.drawShadowedText(canvas, descs[i], cardLeft + cardW - 40f, cy + 68f, 14f, 0xFFCBD5E1.toInt(), align = Paint.Align.RIGHT)
            registerHitBox(cardLeft + 24f, cy, cardLeft + cardW - 24f, cy + 92f, ACT_SELECT_MODE, i)
        }

        drawChamferedButton(canvas, cardLeft + 24f, top + modalH - 76f, cardW - 48f, 54f, "إغلاق", 0xFF152238.toInt(), 0xFF64748B.toInt(), ACT_CLOSE_MODE_MODAL, textSize = 20f)
    }

    private fun drawSettingsModal(canvas: Canvas, w: Float, h: Float) {
        activeHitBoxCount = 0
        uiMetrics.update(w, h, resources.displayMetrics.density, resources.displayMetrics.scaledDensity, upgrades.hudScale)
        uiFill.color = 0xD8050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val cardW = min(640f, w - 44f)
        val cardLeft = (w - cardW) * 0.5f
        val top = h * 0.14f
        val modalH = 640f

        renderer.buildChamferedRect(panelPath, cardLeft, top, cardLeft + cardW, top + modalH, 22f)
        uiFill.color = 0xF20B1222.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFF38BDF8.toInt()
        uiStroke.strokeWidth = 3f
        canvas.drawPath(panelPath, uiStroke)

        renderer.drawShadowedText(canvas, "الإعدادات والنسخ الاحتياطي", w * 0.5f, top + 46f, 26f, Color.WHITE)

        val btnL = cardLeft + 24f
        val btnW = cardW - 48f
        val halfW = (btnW - 12f) * 0.5f

        drawChamferedButton(canvas, btnL, top + 76f, halfW, 56f, if (audio.isMuted) "المؤثرات: صامت" else "المؤثرات: مفعل", 0xFF152238.toInt(), 0xFF38BDF8.toInt(), ACT_TOGGLE_MUTE, textSize = 18f)
        drawChamferedButton(canvas, btnL + halfW + 12f, top + 76f, halfW, 56f, if (audio.isMusicEnabled) "الموسيقى: مفعل" else "الموسيقى: معطل", 0xFF152238.toInt(), 0xFF38BDF8.toInt(), ACT_TOGGLE_MUSIC, textSize = 18f)

        drawChamferedButton(canvas, btnL, top + 148f, halfW, 56f, if (audio.isHapticsEnabled) "الاهتزاز: مفعل" else "الاهتزاز: معطل", 0xFF152238.toInt(), 0xFF38BDF8.toInt(), ACT_TOGGLE_HAPTICS, textSize = 18f)
        drawChamferedButton(canvas, btnL + halfW + 12f, top + 148f, halfW, 56f, if (upgrades.performanceMode) "الأداء: سريع" else "الأداء: فائق", 0xFF152238.toInt(), if (upgrades.performanceMode) 0xFF10B981.toInt() else 0xFFA855F7.toInt(), ACT_TOGGLE_PERF_MODE, textSize = 18f)

        drawChamferedButton(canvas, btnL, top + 220f, halfW, max(dp(50f), 56f), "إعادة تعريف الأعداء", 0xFF152238.toInt(), 0xFFFACC15.toInt(), ACT_RESET_SEEN_ENEMIES, textSize = max(uiMetrics.minTextPx, 17f), textColor = 0xFFFEF08A.toInt())
        val hudPct = (upgrades.hudScale * 100f).toInt()
        drawChamferedButton(canvas, btnL + halfW + 12f, top + 220f, halfW, max(dp(50f), 56f), "حجم الواجهة: $hudPct%", 0xFF152238.toInt(), 0xFF00E5FF.toInt(), ACT_CYCLE_HUD_SCALE, textSize = max(uiMetrics.minTextPx, 17f), textColor = 0xFF66E8FF.toInt())

        renderer.drawShadowedText(canvas, "نقل التقدم عبر كود الحفظ (Save Code)", w * 0.5f, top + 312f, 19f, 0xFF22D3EE.toInt())
        drawChamferedButton(canvas, btnL, top + 332f, halfW, 60f, "نسخ كود الحفظ", 0xFF0F2942.toInt(), 0xFF10B981.toInt(), ACT_EXPORT_SAVE, textSize = 18f, textColor = 0xFF6EE7B7.toInt())
        drawChamferedButton(canvas, btnL + halfW + 12f, top + 332f, halfW, 60f, "استيراد من الحافظة", 0xFF2E1065.toInt(), 0xFFA855F7.toInt(), ACT_IMPORT_SAVE, textSize = 18f, textColor = 0xFFE9D5FF.toInt())

        if (saveStatusTimer > 0f && saveStatusMsg.isNotEmpty()) {
            renderer.drawShadowedText(canvas, saveStatusMsg, w * 0.5f, top + 432f, 17f, saveStatusColor)
        } else {
            renderer.drawShadowedText(canvas, "تأكد من نسخ الكود قبل مسح التطبيق أو تغييره", w * 0.5f, top + 432f, 15f, 0xFF94A3B8.toInt())
        }

        drawChamferedButton(canvas, btnL, top + modalH - 76f, btnW, 56f, "إغلاق", 0xFF152238.toInt(), 0xFF64748B.toInt(), ACT_CLOSE_SETTINGS, textSize = 20f)
    }

    private fun drawArmory(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xE2050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val topY = safeTop + 20f
        drawChamferedButton(canvas, 24f, topY, 130f, 54f, "رجوع", 0xDD0F172A.toInt(), 0xFF06B6D4.toInt(), ACT_BACK_TO_MENU, textSize = 24f)
        drawChamferedPill(canvas, w - 180f, topY, 156f, 54f, " ${upgrades.gold}", 0xDD0F172A.toInt(), 0xFFF59E0B.toInt(), 20f)
        drawChamferedPill(canvas, w - 344f, topY, 154f, 54f, " ${upgrades.voidShards}", 0xDD0F172A.toInt(), 0xFFA855F7.toInt(), 20f)

        renderer.drawShadowedText(canvas, "المتجر والترقيات", w * 0.5f - 70f, topY + 38f, 26f, Color.WHITE)

        val tabY = topY + 74f
        val tabW = (w - 72f) / 5f
        val tabH = max(56f, uiMetrics.hudBtnHeight * 0.65f)
        val tabTxt = max(uiMetrics.minTextPx * 0.85f, 20f)
        val labels = arrayOf("الهيكل", "الأسلحة", "المهارات", "الترقيات", "المظاهر")
        val cols = intArrayOf(0xFF38BDF8.toInt(), 0xFFA855F7.toInt(), 0xFF10B981.toInt(), 0xFF06B6D4.toInt(), 0xFFF59E0B.toInt())
        for (t in 0 until 5) {
            val tx = w - 24f - (t + 1) * tabW - t * 6f
            val active = armoryTab == t
            drawChamferedButton(
                canvas, tx, tabY, tabW, tabH, labels[t],
                if (active) cols[t] else 0xDD0F172A.toInt(),
                cols[t], ACT_SET_ARMORY_TAB, t, tabTxt,
                if (active) 0xFF050811.toInt() else Color.WHITE
            )
        }

        val listTop = tabY + 74f
        val listBottom = h - 24f
        canvas.save()
        canvas.clipRect(0f, listTop, w, listBottom)

        val cardW = min(720f, w - 48f)
        val cardLeft = (w - cardW) * 0.5f
        val itemH = 132f
        val gap = 16f

        when (armoryTab) {
            0 -> {
                val heroes = HeroClass.entries
                modalMaxScroll = max(0f, heroes.size * (itemH + gap) - (listBottom - listTop) + 20f)
                modalScrollY = modalScrollY.coerceIn(0f, modalMaxScroll)
                for (i in heroes.indices) {
                    val hc = heroes[i]
                    val cy = listTop + i * (itemH + gap) - modalScrollY
                    if (cy + itemH < listTop || cy > listBottom) continue
                    val unlocked = upgrades.isClassUnlocked(hc)
                    val selected = upgrades.selectedClass == hc
                    val bossOk = upgrades.highestBossDefeated >= hc.requiredBoss
                    val canBuy = unlocked || (bossOk && upgrades.voidShards >= hc.unlockShards)

                    renderer.buildChamferedRect(panelPath, cardLeft, cy, cardLeft + cardW, cy + itemH, 16f)
                    uiFill.color = if (selected) 0xDD10263A.toInt() else 0xDC0B1222.toInt()
                    canvas.drawPath(panelPath, uiFill)
                    uiStroke.color = if (unlocked) hc.accentColor else 0xFF475569.toInt()
                    uiStroke.strokeWidth = if (selected) 3.6f else 2.2f
                    canvas.drawPath(panelPath, uiStroke)

                    renderer.drawShadowedText(canvas, if (unlocked) hc.nameAr else " ${hc.nameAr}", cardLeft + cardW - 28f, cy + 46f, 25f, hc.accentColor, align = Paint.Align.RIGHT)
                    uiSubText.color = 0xFFCBD5E1.toInt()
                    uiSubText.textSize = 18f
                    uiSubText.textAlign = Paint.Align.RIGHT
                    canvas.drawText(hc.descAr, cardLeft + cardW - 28f, cy + 88f, uiSubText)
                    uiSubText.textAlign = Paint.Align.CENTER

                    val lbl = when {
                        selected -> " مختار"
                        unlocked -> "اختيار"
                        !bossOk -> " زعيم ${hc.requiredBoss}"
                        else -> "فتح ${hc.unlockShards}"
                    }
                    drawChamferedButton(
                        canvas, cardLeft + 16f, cy + 30f, 162f, 72f, lbl,
                        if (selected) 0xFF10B981.toInt() else if (canBuy) hc.accentColor else 0xFF1E293B.toInt(),
                        hc.accentColor, ACT_BUY_HERO_SHARDS, i, 20f,
                        if (canBuy) 0xFF050811.toInt() else 0xFF64748B.toInt()
                    )
                }
            }
            1 -> {
                val weapons = WeaponRegistry.forClass(upgrades.selectedClass)
                modalMaxScroll = max(0f, weapons.size * (itemH + gap) - (listBottom - listTop) + 20f)
                modalScrollY = modalScrollY.coerceIn(0f, modalMaxScroll)

                for (i in weapons.indices) {
                    val mw = weapons[i]
                    val cy = listTop + i * (itemH + gap) - modalScrollY
                    if (cy + itemH < listTop || cy > listBottom) continue

                    renderer.buildChamferedRect(panelPath, cardLeft, cy, cardLeft + cardW, cy + itemH, 16f)
                    uiFill.color = 0xDD13203B.toInt()
                    canvas.drawPath(panelPath, uiFill)
                    uiStroke.color = mw.color
                    uiStroke.strokeWidth = 2.5f
                    canvas.drawPath(panelPath, uiStroke)

                    val iconCx = cardLeft + cardW - 44f
                    val iconCy = cy + itemH * 0.5f
                    renderer.models.drawWeaponIcon(canvas, mw, iconCx, iconCy, 24f, true)

                    renderer.drawShadowedText(canvas, "${mw.nameAr} (${mw.ownerClass.nameAr})", cardLeft + cardW - 84f, cy + 44f, 22f, mw.color, align = Paint.Align.RIGHT)
                    uiSubText.color = 0xFFCBD5E1.toInt()
                    uiSubText.textSize = 18f
                    uiSubText.textAlign = Paint.Align.RIGHT
                    canvas.drawText(mw.descAr, cardLeft + cardW - 84f, cy + 84f, uiSubText)
                    uiSubText.textAlign = Paint.Align.CENTER
                    drawChamferedPill(canvas, cardLeft + 18f, cy + 38f, 138f, 54f, "حصري ", 0xFF0F2922.toInt(), 0xFF10B981.toInt(), 18f)
                }
            }
            2 -> {
                val skills = SkillRegistry.forClass(upgrades.selectedClass)
                modalMaxScroll = max(0f, skills.size * (itemH + gap) - (listBottom - listTop) + 20f)
                modalScrollY = modalScrollY.coerceIn(0f, modalMaxScroll)
                for (i in skills.indices) {
                    val sk = skills[i]
                    val cy = listTop + i * (itemH + gap) - modalScrollY
                    if (cy + itemH < listTop || cy > listBottom) continue
                    renderer.buildChamferedRect(panelPath, cardLeft, cy, cardLeft + cardW, cy + itemH, 16f)
                    uiFill.color = 0xDC0B1222.toInt()
                    canvas.drawPath(panelPath, uiFill)
                    uiStroke.color = sk.color
                    uiStroke.strokeWidth = 2.4f
                    canvas.drawPath(panelPath, uiStroke)

                    renderer.drawShadowedText(canvas, "${sk.nameAr} • تبريد ${sk.cooldownSec.toInt()}ث", cardLeft + cardW - 28f, cy + 46f, 24f, sk.color, align = Paint.Align.RIGHT)
                    uiSubText.color = 0xFFCBD5E1.toInt()
                    uiSubText.textSize = 18f
                    uiSubText.textAlign = Paint.Align.RIGHT
                    canvas.drawText(sk.descAr, cardLeft + cardW - 28f, cy + 88f, uiSubText)
                    uiSubText.textAlign = Paint.Align.CENTER
                    drawChamferedPill(canvas, cardLeft + 18f, cy + 38f, 138f, 54f, if (sk.isRareLocked) " نادر" else "ألتيمت ", 0xFF0F2922.toInt(), sk.color, 18f)
                }
            }
            3 -> {
                val items = MetaUpgradeRegistry.all()
                modalMaxScroll = max(0f, items.size * (itemH + gap) - (listBottom - listTop) + 20f)
                modalScrollY = modalScrollY.coerceIn(0f, modalMaxScroll)

                for (i in items.indices) {
                    val up = items[i]
                    val cy = listTop + i * (itemH + gap) - modalScrollY
                    if (cy + itemH < listTop || cy > listBottom) continue

                    val lvl = upgrades.getArmoryLevel(up)
                    val isMax = lvl >= up.maxLevel
                    val reqChapter = up.requiredChapterForLevel(lvl + 1)
                    val bossLocked = !isMax && upgrades.highestChapterCleared < reqChapter
                    val cost = up.costForNext(lvl)
                    val canAfford = !isMax && !bossLocked && upgrades.voidShards >= cost

                    renderer.buildChamferedRect(panelPath, cardLeft, cy, cardLeft + cardW, cy + itemH, 16f)
                    uiFill.color = 0xDC0B1222.toInt()
                    canvas.drawPath(panelPath, uiFill)
                    uiStroke.color = if (canAfford) 0xFF38BDF8.toInt() else 0xFF334155.toInt()
                    uiStroke.strokeWidth = 2.2f
                    canvas.drawPath(panelPath, uiStroke)

                    val iconCx = cardLeft + cardW - 44f
                    val iconCy = cy + itemH * 0.5f
                    uiFill.color = 0xFF152238.toInt()
                    canvas.drawCircle(iconCx, iconCy, 28f, uiFill)
                    renderer.models.drawArmoryIcon(canvas, up, iconCx, iconCy, 24f)

                    renderer.drawShadowedText(canvas, "${up.nameAr}  (${lvl}/${up.maxLevel})", cardLeft + cardW - 84f, cy + 42f, 24f, Color.WHITE, align = Paint.Align.RIGHT)
                    uiSubText.color = 0xFF94A3B8.toInt()
                    uiSubText.textSize = 19f
                    uiSubText.textAlign = Paint.Align.RIGHT
                    canvas.drawText(up.descAr, cardLeft + cardW - 84f, cy + 78f, uiSubText)
                    uiSubText.color = 0xFF22D3EE.toInt()
                    canvas.drawText("لكل مستوى: ${up.perLevelText}", cardLeft + cardW - 84f, cy + 108f, uiSubText)
                    uiSubText.textAlign = Paint.Align.CENTER

                    val btnLabel = when {
                        isMax -> "مكتمل"
                        bossLocked -> " فصل $reqChapter"
                        else -> " $cost"
                    }
                    val btnBg = when {
                        isMax -> 0xFF10B981.toInt()
                        canAfford -> 0xFFA855F7.toInt()
                        else -> 0xFF1E293B.toInt()
                    }
                    val btnTxtColor = if (canAfford || isMax) 0xFF050811.toInt() else 0xFF64748B.toInt()
                    drawChamferedButton(canvas, cardLeft + 16f, cy + 30f, 158f, 72f, btnLabel, btnBg, btnBg, ACT_BUY_ARMORY, i, 20f, btnTxtColor)
                }
            }
            else -> {
                val skins = SkinRegistry.all()
                modalMaxScroll = max(0f, skins.size * (itemH + gap) - (listBottom - listTop) + 20f)
                modalScrollY = modalScrollY.coerceIn(0f, modalMaxScroll)
                for (i in skins.indices) {
                    val skin = skins[i]
                    val cy = listTop + i * (itemH + gap) - modalScrollY
                    if (cy + itemH < listTop || cy > listBottom) continue
                    val unlocked = upgrades.isSkinUnlocked(skin) || (skin.isPrestigeOnly && upgrades.highestBossDefeated >= skin.requiredBoss)
                    val selected = upgrades.selectedSkin == skin

                    renderer.buildChamferedRect(panelPath, cardLeft, cy, cardLeft + cardW, cy + itemH, 16f)
                    uiFill.color = 0xDC0B1222.toInt()
                    canvas.drawPath(panelPath, uiFill)
                    uiStroke.color = skin.primaryColor
                    uiStroke.strokeWidth = if (selected) 3.8f else 2.2f
                    canvas.drawPath(panelPath, uiStroke)

                    renderer.models.drawAdditiveBloom(canvas, cardLeft + cardW - 48f, cy + itemH * 0.5f, 38f, skin.primaryColor, 185)
                    uiFill.color = skin.primaryColor
                    canvas.drawCircle(cardLeft + cardW - 48f, cy + itemH * 0.5f, 20f, uiFill)

                    renderer.drawShadowedText(canvas, skin.nameAr, cardLeft + cardW - 88f, cy + 52f, 25f, Color.WHITE, align = Paint.Align.RIGHT)
                    val subLbl = if (skin.isPrestigeOnly) "إنجاز برستيج: اهزم الزعيم ${skin.requiredBoss}" else if (skin.shardCost == 0) "مظهر مجاني" else "شراء بشظايا الفراغ"
                    uiSubText.color = 0xFF94A3B8.toInt()
                    uiSubText.textSize = 18f
                    uiSubText.textAlign = Paint.Align.RIGHT
                    canvas.drawText(subLbl, cardLeft + cardW - 88f, cy + 88f, uiSubText)
                    uiSubText.textAlign = Paint.Align.CENTER

                    val lbl = when {
                        selected -> " مفعل"
                        unlocked -> "تفعيل"
                        skin.isPrestigeOnly -> " زعيم ${skin.requiredBoss}"
                        else -> " ${skin.shardCost}"
                    }
                    val canAct = selected || unlocked || (!skin.isPrestigeOnly && upgrades.voidShards >= skin.shardCost)
                    drawChamferedButton(
                        canvas, cardLeft + 16f, cy + 30f, 162f, 72f, lbl,
                        if (selected) 0xFF10B981.toInt() else if (canAct) skin.primaryColor else 0xFF1E293B.toInt(),
                        skin.primaryColor, ACT_SELECT_SKIN, i, 20f,
                        if (canAct) 0xFF050811.toInt() else 0xFF64748B.toInt()
                    )
                }
            }
        }

        canvas.restore()
    }

    private fun drawBestiary(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xE6050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val topY = safeTop + dp(10f)
        drawChamferedButton(canvas, 24f, topY, 130f, 54f, "رجوع", 0xDD0F172A.toInt(), 0xFF06B6D4.toInt(), ACT_BACK_TO_MENU, textSize = 24f)

        val shardPillW = 152f
        val shardPillX = w - 24f - shardPillW
        renderer.buildChamferedRect(panelPath, shardPillX, topY, shardPillX + shardPillW, topY + 54f, 11f)
        uiFill.color = 0xDD0F172A.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFFA855F7.toInt()
        uiStroke.strokeWidth = 2f
        canvas.drawPath(panelPath, uiStroke)
        VectorIconRenderer.drawIcon(canvas, VectorIconKind.SHARDS, shardPillX + 24f, topY + 27f, 18f, 0xFFA855F7.toInt(), uiFill, uiStroke, panelPath)
        renderer.drawShadowedText(canvas, "${upgrades.voidShards}", shardPillX + shardPillW * 0.62f, topY + 35f, 20f, 0xFFE9D5FF.toInt())

        renderer.drawShadowedText(canvas, "الأرشيف (${upgrades.codexLoreUnlockedCount()}/${upgrades.codexLoreTotalCount()})", w * 0.5f - 10f, topY + 38f, 24f, 0xFFE9D5FF.toInt())

        val tabY = topY + 68f
        val tabGap = 8f
        val tabW = (w - 48f - tabGap * 3f) / 4f
        val tabH = max(54f, uiMetrics.hudBtnHeight * 0.65f)
        val tabTxt = max(uiMetrics.minTextPx * 0.85f, 20f)
        drawChamferedButton(
            canvas, 24f + (tabW + tabGap) * 3f, tabY, tabW, tabH, "النواة والمظاهر",
            if (codexTab == 0) 0xFF22D3EE.toInt() else 0xDD0F172A.toInt(),
            0xFF22D3EE.toInt(), ACT_SET_CODEX_TAB, 0, tabTxt,
            if (codexTab == 0) 0xFF050811.toInt() else Color.WHITE
        )
        drawChamferedButton(
            canvas, 24f + (tabW + tabGap) * 2f, tabY, tabW, tabH, "الزعماء 15",
            if (codexTab == 2) 0xFFF59E0B.toInt() else 0xDD0F172A.toInt(),
            0xFFF59E0B.toInt(), ACT_SET_CODEX_TAB, 2, tabTxt,
            if (codexTab == 2) 0xFF050811.toInt() else Color.WHITE
        )
        drawChamferedButton(
            canvas, 24f + (tabW + tabGap) * 1f, tabY, tabW, tabH, "الأعداء 20",
            if (codexTab == 3) 0xFFA855F7.toInt() else 0xDD0F172A.toInt(),
            0xFFA855F7.toInt(), ACT_SET_CODEX_TAB, 3, tabTxt,
            if (codexTab == 3) 0xFF050811.toInt() else Color.WHITE
        )
        drawChamferedButton(
            canvas, 24f, tabY, tabW, tabH, "الترسانة 130",
            if (codexTab == 1) 0xFF10B981.toInt() else 0xDD0F172A.toInt(),
            0xFF10B981.toInt(), ACT_SET_CODEX_TAB, 1, tabTxt,
            if (codexTab == 1) 0xFF050811.toInt() else Color.WHITE
        )

        if (codexTab == 1) {
            drawCombatBounties(canvas, w, h, tabY + 66f)
            return
        }

        val listTop = tabY + 66f
        val listBottom = h - 24f
        canvas.save()
        canvas.clipRect(0f, listTop, w, listBottom)

        val cardW = min(740f, w - 44f)
        val cardLeft = (w - cardW) * 0.5f
        val itemH = 166f
        val gap = 16f

        if (codexTab == 0) {
            val heroes = HeroClass.entries
            modalMaxScroll = max(0f, heroes.size * (itemH + gap) - (listBottom - listTop) + 20f)
            modalScrollY = modalScrollY.coerceIn(0f, modalMaxScroll)

            for (i in heroes.indices) {
                val cy = listTop + i * (itemH + gap) - modalScrollY
                if (cy + itemH < listTop || cy > listBottom) continue
                val hc = heroes[i]
                val isUnlocked = upgrades.isClassUnlocked(hc)
                val isSelected = upgrades.selectedClass == hc

                renderer.buildChamferedRect(panelPath, cardLeft, cy, cardLeft + cardW, cy + itemH, 16f)
                uiFill.color = if (isSelected) 0xEE112438.toInt() else 0xDE0B1222.toInt()
                canvas.drawPath(panelPath, uiFill)
                uiStroke.color = if (isUnlocked) hc.accentColor else 0xFF475569.toInt()
                uiStroke.strokeWidth = if (isSelected) 3f else 2f
                canvas.drawPath(panelPath, uiStroke)

                val pfpCx = cardLeft + 68f
                val pfpCy = cy + itemH * 0.5f
                tempRect.set(pfpCx - 48f, pfpCy - 48f, pfpCx + 48f, pfpCy + 48f)
                canvas.drawBitmap(renderer.spriteCache.getHeroPortrait(hc), null, tempRect, null)
                PortraitRenderer.drawLivePortraitOverlay(canvas, uiStroke, pfpCx, pfpCy, 48f, hc.accentColor, totalTimeSec)

                VectorIconRenderer.drawIcon(
                    canvas,
                    if (isUnlocked) VectorIconKind.CHECK else VectorIconKind.LOCK,
                    cardLeft + 132f, cy + 36f, 20f,
                    if (isUnlocked) 0xFF10B981.toInt() else 0xFF94A3B8.toInt(),
                    uiFill, uiStroke, panelPath
                )

                val statusSuffix = when {
                    isSelected -> " • مُجهّز"
                    isUnlocked -> " • مفتوح"
                    else -> " • فتح ${hc.unlockGold} (أو م${hc.unlockWave})"
                }
                renderer.drawShadowedText(canvas, "${hc.nameAr}$statusSuffix", cardLeft + cardW - 24f, cy + 40f, 21f, hc.accentColor, align = Paint.Align.RIGHT)
                renderer.drawShadowedText(canvas, hc.descAr, cardLeft + cardW - 24f, cy + 78f, 16f, Color.WHITE, align = Paint.Align.RIGHT)
                renderer.drawShadowedText(
                    canvas,
                    "الرمز: ${hc.id.uppercase()} • موجة الفتح: ${hc.unlockWave} • تكلفة: ${hc.unlockGold}",
                    cardLeft + cardW - 24f, cy + 114f, 15f, 0xFF94A3B8.toInt(), align = Paint.Align.RIGHT
                )
            }
            canvas.restore()
            return
        }

        val bosses = BossArchetype.entries
        val isBossTab = (codexTab == 2)
        val totalItems = if (isBossTab) bosses.size else codexEraEnemies.size
        modalMaxScroll = max(0f, totalItems * (itemH + gap) - (listBottom - listTop) + 20f)
        modalScrollY = modalScrollY.coerceIn(0f, modalMaxScroll)

        for (i in 0 until totalItems) {
            val cy = listTop + i * (itemH + gap) - modalScrollY
            if (cy + itemH < listTop || cy > listBottom) continue

            val loreKey = if (isBossTab) "BOSS_${bosses[i].name}" else codexEraEnemies[i].name
            val unlocked = upgrades.isLoreUnlocked(loreKey)
            val cost = upgrades.loreUnlockCost(isBossTab)
            val accentCol = if (isBossTab) bosses[i].color else codexEraEnemies[i].color
            val loreArg = if (isBossTab) codexEraEnemies.size + i else i

            renderer.buildChamferedRect(panelPath, cardLeft, cy, cardLeft + cardW, cy + itemH, 16f)
            uiFill.color = if (unlocked) 0xDE0E1D2F.toInt() else 0xDE0B1222.toInt()
            canvas.drawPath(panelPath, uiFill)
            uiStroke.color = if (unlocked) accentCol else 0xFF475569.toInt()
            uiStroke.strokeWidth = 2.4f
            canvas.drawPath(panelPath, uiStroke)

            val iconCx = cardLeft + 68f
            val iconCy = cy + itemH * 0.5f
            tempRect.set(iconCx - 46f, iconCy - 46f, iconCx + 46f, iconCy + 46f)
            if (isBossTab) {
                canvas.drawBitmap(renderer.spriteCache.getBossPortrait(bosses[i]), null, tempRect, null)
                PortraitRenderer.drawLivePortraitOverlay(canvas, uiStroke, iconCx, iconCy, 46f, bosses[i].color, totalTimeSec)
            } else {
                canvas.drawBitmap(renderer.spriteCache.getEnemyBitmap(codexEraEnemies[i]), null, tempRect, null)
            }

            val title = if (isBossTab) {
                "${bosses[i].nameAr} • زعيم حقبة"
            } else {
                val t = codexEraEnemies[i]
                "${t.nameAr} • الحقبة ${t.era} • ${t.threatAr}"
            }
            renderer.drawShadowedText(canvas, if (unlocked) title else "ملف مشفر ($title)", cardLeft + cardW - 24f, cy + 36f, 20f, accentCol, align = Paint.Align.RIGHT)

            val statsLine = if (isBossTab) {
                val bestSec = engine.bossRush.getBestTime(bosses[i])
                val bestStr = if (bestSec > 0f) {
                    val m = (bestSec / 60f).toInt()
                    val s = bestSec % 60f
                    "%02d:%04.1f".format(m, s)
                } else {
                    "--:--"
                }
                "أفضل وقت Boss Rush: $bestStr • يسقط نواة الأبيكس عند هزيمته"
            } else {
                val t = codexEraEnemies[i]
                "صحة: ${t.baseHp.toInt()} • سرعة: ${t.baseSpeed.toInt()} • قتل: ${upgrades.getBestiaryKills(t)} • ${t.tipAr}"
            }
            renderer.drawShadowedText(canvas, statsLine, cardLeft + cardW - 24f, cy + 70f, 15f, 0xFF38BDF8.toInt(), align = Paint.Align.RIGHT)

            if (unlocked) {
                val story = if (isBossTab) upgrades.codexBossLore(bosses[i]) else upgrades.codexEnemyLore(codexEraEnemies[i])
                uiSubText.color = 0xFFE2E8F0.toInt()
                uiSubText.textSize = 16f
                uiSubText.textAlign = Paint.Align.RIGHT
                canvas.drawText(story, cardLeft + cardW - 24f, cy + 112f, uiSubText)
                uiSubText.textAlign = Paint.Align.CENTER
            } else {
                uiSubText.color = 0xFF94A3B8.toInt()
                uiSubText.textSize = 16f
                uiSubText.textAlign = Paint.Align.RIGHT
                canvas.drawText("ملف قصة اختياري (لا يمنح قوة قتالية)", cardLeft + cardW - 24f, cy + 104f, uiSubText)
                uiSubText.textAlign = Paint.Align.CENTER

                val canBuy = upgrades.voidShards >= cost
                drawChamferedButton(
                    canvas, cardLeft + 148f, cy + 112f, 190f, 42f,
                    "فك القصة $cost",
                    if (canBuy) 0xFFA855F7.toInt() else 0xFF1E293B.toInt(),
                    0xFFA855F7.toInt(), ACT_UNLOCK_LORE, loreArg, 16f,
                    if (canBuy) Color.WHITE else 0xFF64748B.toInt()
                )
            }
        }

        canvas.restore()
    }

    private fun drawCombatBounties(canvas: Canvas, w: Float, h: Float, topY: Float) {
        val listBottom = h - 24f
        canvas.save()
        canvas.clipRect(0f, topY, w, listBottom)

        val supports = TacticalSupportType.entries
        val weapons = MysteryWeapon.entries
        val bounties = CombatBounty.entries
        val supH = 96f
        val wepH = 96f
        val bountyH = 136f
        val gap = 14f
        val fusions = WeaponFusion.entries
        val protocols = TacticalProtocol.entries
        val catalogWeapons = WeaponCatalog.allWeapons
        val catalogSkills = SkillCatalog.allSkills
        val catalogEvos = EvolutionCatalog.allEvolutions
        val catArchCount = CombatArchetype.entries.size
        val trigCount = SkillTrigger.entries.size
        val totalH = supports.size * (supH + gap) + fusions.size * (wepH + gap) + protocols.size * (wepH + gap) +
            catalogWeapons.size * (wepH + gap) + catArchCount * 42f +
            catalogSkills.size * (wepH + gap) + trigCount * 42f +
            catalogEvos.size * (wepH + gap) + 90f +
            weapons.size * (wepH + gap) + bounties.size * (bountyH + gap) + 380f
        val viewH = (listBottom - topY).coerceAtLeast(100f)
        modalMaxScroll = max(0f, totalH - viewH)
        modalScrollY = modalScrollY.coerceIn(0f, modalMaxScroll)

        var cursorY = topY + 8f - modalScrollY

        renderer.drawShadowedText(canvas, "دمج الأسلحة الهجين (6 Fusions — تحرر خانة)", w - 36f, cursorY + 22f, 18f, 0xFF00E5FF.toInt(), align = Paint.Align.RIGHT)
        cursorY += 34f
        for (i in fusions.indices) {
            val f = fusions[i]
            if (cursorY + wepH >= topY && cursorY <= listBottom) {
                renderer.buildChamferedRect(panelPath, 24f, cursorY, w - 24f, cursorY + wepH, 14f)
                uiFill.color = 0xEE0F172A.toInt(); canvas.drawPath(panelPath, uiFill)
                uiStroke.color = f.color; uiStroke.strokeWidth = 2.2f; canvas.drawPath(panelPath, uiStroke)
                VectorIconRenderer.drawIcon(canvas, VectorIconKind.FUSION_HYBRID, 68f, cursorY + wepH * 0.5f, 28f, f.color, uiFill, uiStroke, panelPath)
                renderer.drawShadowedText(canvas, f.nameAr, w - 44f, cursorY + 38f, 20f, f.color, align = Paint.Align.RIGHT)
                renderer.drawShadowedText(canvas, f.descAr, w - 44f, cursorY + 70f, 14.5f, 0xFFCBD5E1.toInt(), align = Paint.Align.RIGHT)
            }
            cursorY += wepH + gap
        }

        renderer.drawShadowedText(canvas, "البروتوكولات الكاسرة للقواعد (8 Protocols)", w - 36f, cursorY + 22f, 18f, 0xFF00FF9C.toInt(), align = Paint.Align.RIGHT)
        cursorY += 34f
        for (i in protocols.indices) {
            val p = protocols[i]
            if (cursorY + wepH >= topY && cursorY <= listBottom) {
                renderer.buildChamferedRect(panelPath, 24f, cursorY, w - 24f, cursorY + wepH, 14f)
                uiFill.color = 0xEE0F172A.toInt(); canvas.drawPath(panelPath, uiFill)
                uiStroke.color = p.color; uiStroke.strokeWidth = 2f; canvas.drawPath(panelPath, uiStroke)
                VectorIconRenderer.drawIcon(canvas, VectorIconKind.PROTOCOL_NODE, 68f, cursorY + wepH * 0.5f, 28f, p.color, uiFill, uiStroke, panelPath)
                renderer.drawShadowedText(canvas, p.nameAr, w - 44f, cursorY + 38f, 20f, p.color, align = Paint.Align.RIGHT)
                renderer.drawShadowedText(canvas, p.descAr, w - 44f, cursorY + 70f, 14.5f, 0xFFCBD5E1.toInt(), align = Paint.Align.RIGHT)
            }
            cursorY += wepH + gap
        }

        renderer.drawShadowedText(canvas, "الدعم التكتيكي (Tactical Support)", w - 36f, cursorY + 22f, 18f, 0xFF22D3EE.toInt(), align = Paint.Align.RIGHT)
        cursorY += 34f
        for (i in supports.indices) {
            val s = supports[i]
            if (cursorY + supH >= topY && cursorY <= listBottom) {
                renderer.buildChamferedRect(panelPath, 24f, cursorY, w - 24f, cursorY + supH, 14f)
                uiFill.color = 0xEE0F172A.toInt()
                canvas.drawPath(panelPath, uiFill)
                uiStroke.color = s.accentColor
                uiStroke.strokeWidth = 2f
                canvas.drawPath(panelPath, uiStroke)

                val iconKind = when (s) {
                    TacticalSupportType.AI_PHANTOM -> VectorIconKind.SUPPORT_PHANTOM
                    TacticalSupportType.NEURAL_HIJACK -> VectorIconKind.SUPPORT_HIJACK
                    TacticalSupportType.HERO_SUMMON -> VectorIconKind.SUPPORT_SUMMON
                }
                VectorIconRenderer.drawIcon(canvas, iconKind, 68f, cursorY + supH * 0.5f, 30f, s.accentColor, uiFill, uiStroke, panelPath)
                renderer.drawShadowedText(canvas, s.nameAr, w - 44f, cursorY + 38f, 20f, s.accentColor, align = Paint.Align.RIGHT)
                renderer.drawShadowedText(canvas, s.descAr, w - 44f, cursorY + 70f, 15f, 0xFFCBD5E1.toInt(), align = Paint.Align.RIGHT)
            }
            cursorY += supH + gap
        }

        val minTxt = max(uiMetrics.minTextPx, 26f)
        renderer.drawShadowedText(canvas, "الترسانة الموحدة — 40 سلاحاً (5 عائلات)", w - 36f, cursorY + 24f, minTxt, 0xFF00E5FF.toInt(), align = Paint.Align.RIGHT)
        cursorY += 40f
        for (arch in CombatArchetype.entries) {
            if (cursorY + 34f >= topY && cursorY <= listBottom) {
                renderer.drawShadowedText(canvas, "عائلة ${arch.nameAr} (${WeaponCatalog.countByArchetype(arch)})", w - 36f, cursorY + 22f, minTxt, arch.colorEdge, align = Paint.Align.RIGHT)
            }
            cursorY += 36f
            for (ci in catalogWeapons.indices) {
                val cw = catalogWeapons[ci]
                if (cw.archetype != arch) continue
                if (cursorY + wepH >= topY && cursorY <= listBottom) {
                    renderer.buildChamferedRect(panelPath, 24f, cursorY, w - 24f, cursorY + wepH, 14f)
                    uiFill.color = 0xEE0F172A.toInt(); canvas.drawPath(panelPath, uiFill)
                    uiStroke.color = cw.colorEdge; uiStroke.strokeWidth = 2f; canvas.drawPath(panelPath, uiStroke)
                    VectorIconRenderer.drawIcon(canvas, WeaponCatalog.iconForWeapon(cw), 68f, cursorY + wepH * 0.5f, max(28f, uiMetrics.iconBadgeSize * 0.52f), cw.colorEdge, uiFill, uiStroke, panelPath)
                    renderer.drawShadowedText(canvas, "${cw.nameAr} • ${cw.delivery.name}", w - 44f, cursorY + 38f, minTxt, Color.WHITE, align = Paint.Align.RIGHT)
                    renderer.drawShadowedText(canvas, cw.shortDescAr, w - 44f, cursorY + 72f, minTxt * 0.92f, 0xFFCBD5E1.toInt(), align = Paint.Align.RIGHT)
                }
                cursorY += wepH + gap
            }
        }

        renderer.drawShadowedText(canvas, "المهارات الكاسرة للقواعد — 40 مهارة (5 خطافات)", w - 36f, cursorY + 24f, minTxt, 0xFF00FF9C.toInt(), align = Paint.Align.RIGHT)
        cursorY += 40f
        for (trig in SkillTrigger.entries) {
            if (cursorY + 34f >= topY && cursorY <= listBottom) {
                renderer.drawShadowedText(canvas, "خطاف ${trig.name} (${SkillCatalog.countByTrigger(trig)})", w - 36f, cursorY + 22f, minTxt, 0xFF38BDF8.toInt(), align = Paint.Align.RIGHT)
            }
            cursorY += 36f
            for (si in catalogSkills.indices) {
                val sk = catalogSkills[si]
                if (sk.trigger != trig) continue
                if (cursorY + wepH >= topY && cursorY <= listBottom) {
                    renderer.buildChamferedRect(panelPath, 24f, cursorY, w - 24f, cursorY + wepH, 14f)
                    uiFill.color = 0xEE0F172A.toInt(); canvas.drawPath(panelPath, uiFill)
                    uiStroke.color = sk.archetype.colorEdge; uiStroke.strokeWidth = 2f; canvas.drawPath(panelPath, uiStroke)
                    VectorIconRenderer.drawIcon(canvas, SkillCatalog.iconForSkill(sk), 68f, cursorY + wepH * 0.5f, max(28f, uiMetrics.iconBadgeSize * 0.52f), sk.archetype.colorEdge, uiFill, uiStroke, panelPath)
                    renderer.drawShadowedText(canvas, "${sk.nameAr} • ${sk.archetype.nameAr}", w - 44f, cursorY + 38f, minTxt, Color.WHITE, align = Paint.Align.RIGHT)
                    renderer.drawShadowedText(canvas, sk.shortDescAr, w - 44f, cursorY + 72f, minTxt * 0.92f, 0xFFCBD5E1.toInt(), align = Paint.Align.RIGHT)
                }
                cursorY += wepH + gap
            }
        }

        renderer.drawShadowedText(canvas, "التطورات الـ 50 (30 دمجاً + 20 تحول أقصى)", w - 36f, cursorY + 24f, minTxt, 0xFFFACC15.toInt(), align = Paint.Align.RIGHT)
        cursorY += 40f
        for (ei in catalogEvos.indices) {
            val ev = catalogEvos[ei]
            if (cursorY + wepH >= topY && cursorY <= listBottom) {
                val pA = WeaponCatalog.byId(ev.partnerAId)?.nameAr ?: ev.partnerAId
                val pB = WeaponCatalog.byId(ev.partnerBId)?.nameAr ?: SkillCatalog.byId(ev.partnerBId)?.nameAr ?: ev.partnerBId
                val iconKind = if (ev.kind == EvolutionKind.FUSION_SLOT_FREEING) VectorIconKind.FUSION_HYBRID else VectorIconKind.BRANCH_MORPH
                renderer.buildChamferedRect(panelPath, 24f, cursorY, w - 24f, cursorY + wepH, 14f)
                uiFill.color = 0xEE0F172A.toInt(); canvas.drawPath(panelPath, uiFill)
                uiStroke.color = ev.archetype.colorEdge; uiStroke.strokeWidth = 2f; canvas.drawPath(panelPath, uiStroke)
                VectorIconRenderer.drawIcon(canvas, iconKind, 68f, cursorY + wepH * 0.5f, max(28f, uiMetrics.iconBadgeSize * 0.52f), ev.archetype.colorEdge, uiFill, uiStroke, panelPath)
                renderer.drawShadowedText(canvas, "${ev.nameAr} • ${pA} + ${pB}", w - 44f, cursorY + 38f, minTxt, Color.WHITE, align = Paint.Align.RIGHT)
                renderer.drawShadowedText(canvas, ev.shortDescAr, w - 44f, cursorY + 72f, minTxt * 0.92f, 0xFFCBD5E1.toInt(), align = Paint.Align.RIGHT)
            }
            cursorY += wepH + gap
        }

        renderer.drawShadowedText(canvas, "الأسلحة الخاصة (Mystery Weapons)", w - 36f, cursorY + 22f, 18f, 0xFFA855F7.toInt(), align = Paint.Align.RIGHT)
        cursorY += 34f
        for (i in weapons.indices) {
            val mw = weapons[i]
            if (cursorY + wepH >= topY && cursorY <= listBottom) {
                val owned = upgrades.isWeaponUnlocked(mw)
                renderer.buildChamferedRect(panelPath, 24f, cursorY, w - 24f, cursorY + wepH, 14f)
                uiFill.color = if (owned) 0xEE112438.toInt() else 0xEE0F172A.toInt()
                canvas.drawPath(panelPath, uiFill)
                uiStroke.color = if (owned) 0xFFA855F7.toInt() else 0xFF475569.toInt()
                uiStroke.strokeWidth = 2f
                canvas.drawPath(panelPath, uiStroke)

                val wIcon = when (i % 3) {
                    0 -> VectorIconKind.WEAPON_PLASMA
                    1 -> VectorIconKind.WEAPON_ARC
                    else -> VectorIconKind.WEAPON_SWARM
                }
                VectorIconRenderer.drawIcon(canvas, wIcon, 68f, cursorY + wepH * 0.5f, 28f, if (owned) 0xFFA855F7.toInt() else 0xFF64748B.toInt(), uiFill, uiStroke, panelPath)
                renderer.drawShadowedText(canvas, "${mw.nameAr} ${if (owned) "• مفتوح" else "• مغلق"}", w - 44f, cursorY + 38f, 20f, Color.WHITE, align = Paint.Align.RIGHT)
                renderer.drawShadowedText(canvas, mw.descAr, w - 44f, cursorY + 70f, 15f, 0xFF94A3B8.toInt(), align = Paint.Align.RIGHT)
            }
            cursorY += wepH + gap
        }

        renderer.drawShadowedText(canvas, "مهام الصيد (Combat Bounties)", w - 36f, cursorY + 22f, 18f, 0xFF10B981.toInt(), align = Paint.Align.RIGHT)
        cursorY += 34f
        for (i in bounties.indices) {
            val b = bounties[i]
            val cy = cursorY
            if (cy + bountyH >= topY && cy <= listBottom) {
                val prog = upgrades.getBountyProgress(b).coerceAtMost(b.target)
                val claimed = upgrades.isBountyClaimed(b)
                val ready = !claimed && prog >= b.target
                val borderCol = if (claimed) 0xFF10B981.toInt() else if (ready) 0xFFFACC15.toInt() else 0xFF06B6D4.toInt()

                renderer.buildChamferedRect(panelPath, 24f, cy, w - 24f, cy + bountyH, 16f)
                uiFill.color = 0xEE0F172A.toInt()
                canvas.drawPath(panelPath, uiFill)
                uiStroke.color = borderCol
                uiStroke.strokeWidth = if (ready) 3f else 2f
                canvas.drawPath(panelPath, uiStroke)

                renderer.drawShadowedText(canvas, b.titleAr, w - 44f, cy + 38f, 22f, Color.WHITE, align = Paint.Align.RIGHT)
                val rewardTxt = if (b.unlockLoreKey != null) "+${b.rewardShards} شظايا + فتح ملف الأرشيف" else "+${b.rewardShards} شظايا"
                renderer.drawShadowedText(canvas, rewardTxt, w - 44f, cy + 72f, 17f, 0xFFA855F7.toInt(), align = Paint.Align.RIGHT)

                val barL = 190f
                val barR = w - 44f
                val barY = cy + 94f
                val frac = (prog.toFloat() / b.target.toFloat()).coerceIn(0f, 1f)
                uiFill.color = 0xFF1E293B.toInt()
                tempRect.set(barL, barY, barR, barY + 22f)
                canvas.drawRoundRect(tempRect, 8f, 8f, uiFill)
                if (frac > 0f) {
                    uiFill.color = borderCol
                    tempRect.set(barL, barY, barL + (barR - barL) * frac, barY + 22f)
                    canvas.drawRoundRect(tempRect, 8f, 8f, uiFill)
                }
                renderer.drawShadowedText(canvas, "$prog / ${b.target}", (barL + barR) * 0.5f, barY + 17f, 15f, Color.WHITE)

                val btnLbl = if (claimed) "تم الاستلام" else if (ready) "استلم +${b.rewardShards}" else "قيد التنفيذ"
                val btnBg = if (claimed) 0xFF064E3B.toInt() else if (ready) 0xFFFACC15.toInt() else 0xFF1E293B.toInt()
                val btnTxt = if (ready) 0xFF050811.toInt() else if (claimed) 0xFF10B981.toInt() else 0xFF64748B.toInt()
                drawChamferedButton(canvas, 38f, cy + 32f, 136f, 72f, btnLbl, btnBg, borderCol, if (ready) ACT_CLAIM_BOUNTY else -1, i, 17f, btnTxt)
            }
            cursorY += bountyH + gap
        }

        canvas.restore()
    }

    private fun drawVictoryModal(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xDD050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val cardW = min(w - 64f, 620f)
        val cardLeft = (w - cardW) * 0.5f
        val top = h * 0.16f

        renderer.buildChamferedRect(panelPath, cardLeft, top, cardLeft + cardW, top + 580f, 24f)
        uiFill.color = 0xEE0B1222.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = victoryChapter.gridColor
        uiStroke.strokeWidth = 3.5f
        canvas.drawPath(panelPath, uiStroke)

        renderer.drawShadowedText(canvas, "CHAPTER CLEARED! ", w * 0.5f, top + 72f, 40f, 0xFFFACC15.toInt())
        renderer.drawShadowedText(canvas, victoryChapter.nameAr, w * 0.5f, top + 124f, 28f, victoryChapter.gridColor)
        renderer.drawShadowedText(canvas, "الصعوبة: ${engine.currentDifficulty.nameAr}", w * 0.5f, top + 168f, 21f, engine.currentDifficulty.color)

        val mins = (engine.elapsedRunTime / 60f).toInt()
        val secs = (engine.elapsedRunTime % 60f).toInt()
        renderer.drawShadowedText(canvas, "القتلى: ${engine.kills}  •  الزعماء: ${engine.bossesSlainThisRun}  •  %02d:%02d".format(mins, secs), w * 0.5f, top + 224f, 20f, Color.WHITE)
        renderer.drawShadowedText(canvas, "مكافأة النصر: +$victoryBonusShards  شظايا", w * 0.5f, top + 278f, 25f, 0xFFA855F7.toInt())

        if (victoryChapter == GameChapter.THRONE_OF_ABYSS) {
            renderer.drawShadowedText(canvas, " تم فتح الوضع اللانهائي (Endless Mode)!", w * 0.5f, top + 332f, 21f, 0xFFEC4899.toInt())
        } else {
            val nextCh = GameChapter.entries.getOrNull(victoryChapter.ordinal + 1)
            if (nextCh != null) {
                renderer.drawShadowedText(canvas, "تم فتح الفصل التالي: ${nextCh.nameAr}", w * 0.5f, top + 332f, 21f, 0xFF10B981.toInt())
            }
        }

        val btnW = cardW - 64f
        val btnL = cardLeft + 32f
        drawChamferedButton(canvas, btnL, top + 404f, btnW, 84f, "عودة للقائمة", 0xFF06B6D4.toInt(), Color.WHITE, ACT_BACK_TO_MENU, textSize = 28f, textColor = 0xFF050811.toInt())
        drawChamferedButton(canvas, btnL, top + 502f, btnW, 58f, "المتجر والآثار", 0xFF152238.toInt(), 0xFFF59E0B.toInt(), ACT_OPEN_ARMORY, textSize = 22f, textColor = 0xFFF59E0B.toInt())
    }

    private fun drawAchievements(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xE6050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val topY = safeTop + 20f
        drawChamferedButton(canvas, 24f, topY, 130f, 54f, "رجوع", 0xDD0F172A.toInt(), 0xFF06B6D4.toInt(), ACT_BACK_TO_MENU, textSize = 24f)
        val count = upgrades.unlockedAchievementCount()
        renderer.drawShadowedText(canvas, " قاعة الإنجازات ($count/15)", w * 0.5f, topY + 34f, 29f, 0xFFFEF08A.toInt())
        renderer.drawShadowedText(canvas, "مكافأة القوة الدائمة الحالية: +${count * 2}% ضرر وصحة", w * 0.5f, topY + 66f, 19f, 0xFF10B981.toInt())

        val listTop = topY + 86f
        val listBottom = h - 24f
        canvas.save()
        canvas.clipRect(0f, listTop, w, listBottom)

        val achs = Achievement.entries
        val cardW = min(720f, w - 48f)
        val cardLeft = (w - cardW) * 0.5f
        val itemH = 112f
        val gap = 14f
        modalMaxScroll = max(0f, achs.size * (itemH + gap) - (listBottom - listTop) + 20f)
        modalScrollY = modalScrollY.coerceIn(0f, modalMaxScroll)

        for (i in achs.indices) {
            val ach = achs[i]
            val cy = listTop + i * (itemH + gap) - modalScrollY
            if (cy + itemH < listTop || cy > listBottom) continue

            val done = upgrades.isAchievementUnlocked(ach)
            renderer.buildChamferedRect(panelPath, cardLeft, cy, cardLeft + cardW, cy + itemH, 14f)
            uiFill.color = if (done) 0xDD0E2923.toInt() else 0xDC0B1222.toInt()
            canvas.drawPath(panelPath, uiFill)
            uiStroke.color = if (done) 0xFF10B981.toInt() else 0xFF334155.toInt()
            uiStroke.strokeWidth = if (done) 3f else 2f
            canvas.drawPath(panelPath, uiStroke)

            val badge = if (done) " مكتمل" else "+${ach.rewardGold}"
            drawChamferedPill(canvas, cardLeft + 18f, cy + 32f, 128f, 46f, badge, 0xFF152238.toInt(), if (done) 0xFF10B981.toInt() else 0xFFF59E0B.toInt(), 19f)

            renderer.drawShadowedText(canvas, ach.titleAr, cardLeft + cardW - 24f, cy + 44f, 24f, if (done) 0xFF6EE7B7.toInt() else Color.WHITE, align = Paint.Align.RIGHT)
            uiSubText.color = 0xFF94A3B8.toInt()
            uiSubText.textSize = 19f
            uiSubText.textAlign = Paint.Align.RIGHT
            canvas.drawText(ach.descAr, cardLeft + cardW - 24f, cy + 82f, uiSubText)
            uiSubText.textAlign = Paint.Align.CENTER
        }

        canvas.restore()
    }

    private fun drawCoopLobby(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xE0050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val topY = safeTop + 20f
        drawChamferedButton(canvas, 24f, topY, 130f, 54f, "رجوع", 0xDD0F172A.toInt(), 0xFF06B6D4.toInt(), ACT_BACK_TO_MENU, textSize = 24f)

        renderer.drawShadowedText(canvas, "اللعب المشترك (Wi-Fi / Hotspot)", w * 0.5f, h * 0.22f, 36f, 0xFF38BDF8.toInt())
        renderer.drawShadowedText(canvas, coop.statusText, w * 0.5f, h * 0.29f, 22f, 0xFFCBD5E1.toInt())

        val btnW = min(580f, w - 64f)
        val btnL = (w - btnW) * 0.5f
        val selCls = HeroClass.entries.getOrElse(coopClientClassIdx) { HeroClass.CYBER_VANGUARD }
        val selSkin = ShipSkin.entries.getOrElse(coopClientSkinIdx) { ShipSkin.CORE_CLASSIC }
        coop.localClientClassId = selCls.id
        coop.localClientSkinId = selSkin.id

        val halfW = (btnW - 14f) * 0.5f
        val modeLbl = if (coop.matchMode == CoopMatchMode.PVP_HUNTER_VS_BOSS) "النمط: صياد ضد زعيم (PvP)" else "النمط: بقاء تعاوني (Co-op)"
        val modeCol = if (coop.matchMode == CoopMatchMode.PVP_HUNTER_VS_BOSS) 0xFFFF2A4B.toInt() else 0xFF10B981.toInt()
        drawChamferedButton(canvas, btnL, h * 0.24f, btnW, 48f, modeLbl, 0xDD0F172A.toInt(), modeCol, ACT_TOGGLE_COOP_MODE, textSize = 18f, textColor = modeCol)

        if (coop.matchMode == CoopMatchMode.PVP_HUNTER_VS_BOSS) {
            val roleLbl = if (coop.hostPvpRole == PvpRole.HUNTER) "دور المضيف: الصياد" else "دور المضيف: الزعيم"
            drawChamferedButton(canvas, btnL, h * 0.31f, halfW, 56f, roleLbl, 0xDD0F172A.toInt(), 0xFF22D3EE.toInt(), ACT_TOGGLE_PVP_ROLE, textSize = 16f)
            drawChamferedButton(canvas, btnL + halfW + 14f, h * 0.31f, halfW, 56f, "الزعيم: ${coop.selectedPvpBoss.nameAr}", 0xDD0F172A.toInt(), coop.selectedPvpBoss.color, ACT_CYCLE_PVP_BOSS, textSize = 16f)
        } else {
            drawChamferedButton(canvas, btnL, h * 0.31f, halfW, 56f, "فئتك: ${selCls.nameAr}", 0xDD0F172A.toInt(), selCls.accentColor, ACT_COOP_CYCLE_CLASS, textSize = 17f)
            drawChamferedButton(canvas, btnL + halfW + 14f, h * 0.31f, halfW, 56f, "مظهرك: ${selSkin.nameAr}", 0xDD0F172A.toInt(), selSkin.primaryColor, ACT_COOP_CYCLE_SKIN, textSize = 17f)
        }

        drawChamferedButton(canvas, btnL, h * 0.39f, btnW, 78f, "استضافة غرفة محلية (Host)", 0xFF06B6D4.toInt(), Color.WHITE, ACT_HOST_COOP, textSize = 24f, textColor = 0xFF050811.toInt())

        val rooms = coop.discoveredRooms
        if (rooms.isNotEmpty()) {
            renderer.drawShadowedText(canvas, " غرف مكتشفة على الشبكة (اضغط للانضمام):", w * 0.5f, h * 0.465f, 20f, 0xFF10B981.toInt())
            for (rIdx in rooms.indices.take(3)) {
                val rm = rooms[rIdx]
                val ry = h * 0.495f + rIdx * 76f
                drawChamferedButton(
                    canvas, btnL, ry, btnW, 64f,
                    "انضمام: ${rm.hostName} (${rm.ip})",
                    0xDD0E2923.toInt(), 0xFF10B981.toInt(), ACT_JOIN_DISCOVERED_ROOM, rIdx, 21f, 0xFF6EE7B7.toInt()
                )
            }
        } else {
            renderer.drawShadowedText(canvas, " جاري البحث تلقائياً عن غرف Wi-Fi قريبة...", w * 0.5f, h * 0.485f, 20f, 0xFF94A3B8.toInt())
        }

        drawChamferedButton(canvas, btnL, h * 0.75f, btnW, 76f, "انضمام يدوي ($cachedSuggestedIp)", 0xDD0F172A.toInt(), 0xFFA855F7.toInt(), ACT_JOIN_COOP, textSize = 22f)

        renderer.drawShadowedText(canvas, "قم بتوصيل الجهازين على نفس شبكة Wi-Fi أو نقطة اتصال الهاتف", w * 0.5f, h * 0.88f, 19f, 0xFF94A3B8.toInt())
    }

    private fun drawLevelUpModal(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xD4050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        renderer.drawShadowedText(canvas, "ارتقاء المستوى! (${engine.level})", w * 0.5f, h * 0.14f, 42f, 0xFFF59E0B.toInt())
        renderer.drawShadowedText(canvas, "اختر ترقية تكتيكية • رصيد الذهب: ${upgrades.gold}", w * 0.5f, h * 0.185f, 22f, 0xFFCBD5E1.toInt())

        val cardW = uiMetrics.draftCardWidth
        val cardLeft = (w - cardW) * 0.5f
        val cardH = max(164f, uiMetrics.hudBtnHeight * 1.65f)
        val startY = h * 0.22f

        for (i in draftCards.indices) {
            val card = draftCards[i]
            val cy = startY + i * (cardH + 20f)

            val borderCol = when {
                card.fusionMatch != null -> 0xFF00E5FF.toInt()
                card.branchChoice != null -> 0xFFC832FF.toInt()
                card.protocol != null -> 0xFF00FF9C.toInt()
                card.rarity == Rarity.COMMON -> 0xFF64748B.toInt()
                card.rarity == Rarity.RARE -> 0xFF38BDF8.toInt()
                else -> 0xFFF59E0B.toInt()
            }

            if (card.rarity != Rarity.COMMON) {
                val pulseAlpha = (85 + (sin(totalTimeSec * 5f + i) * 0.5f + 0.5f) * 90f).toInt()
                renderer.models.drawAdditiveBloom(canvas, cardLeft + 75f, cy + 40f, 95f, borderCol, pulseAlpha)
                renderer.models.drawAdditiveBloom(canvas, cardLeft + cardW - 75f, cy + cardH - 40f, 95f, borderCol, pulseAlpha)
            }

            renderer.buildChamferedRect(panelPath, cardLeft, cy, cardLeft + cardW, cy + cardH, 20f)
            uiFill.color = 0xE80B1222.toInt()
            canvas.drawPath(panelPath, uiFill)

            val shimmerBoost = if (card.rarity == Rarity.LEGENDARY) (sin(totalTimeSec * 7f + i) * 1.2f) else 0f
            uiStroke.color = borderCol
            uiStroke.strokeWidth = (if (card.rarity == Rarity.LEGENDARY) 4.2f else 3f) + shimmerBoost
            canvas.drawPath(panelPath, uiStroke)

            val shimX = cardLeft + 30f + (((totalTimeSec * 220f + i * 180f) % (cardW - 120f)))
            uiStroke.color = Color.WHITE
            uiStroke.alpha = if (card.rarity == Rarity.COMMON) 90 else 210
            uiStroke.strokeWidth = 3f
            canvas.drawLine(shimX, cy, min(cardLeft + cardW - 24f, shimX + 64f), cy, uiStroke)
            uiStroke.alpha = 255

            val badgeText = when {
                card.fusionMatch != null -> "FUSION"
                card.branchChoice != null -> "BRANCH"
                card.protocol != null -> "PROTOCOL"
                else -> card.rarity.titleAr
            }
            drawChamferedPill(canvas, cardLeft + 18f, cy + 16f, 118f, 36f, badgeText, 0xFF152238.toInt(), borderCol, 18f)

            val cardIcon = when {
                card.fusionMatch != null -> VectorIconKind.FUSION_HYBRID
                card.branchChoice != null -> VectorIconKind.BRANCH_MORPH
                card.protocol != null -> VectorIconKind.PROTOCOL_NODE
                else -> VectorIconKind.WEAPON_PLASMA
            }
            val badgeSize = uiMetrics.iconBadgeSize
            VectorIconRenderer.drawIcon(canvas, cardIcon, cardLeft + cardW - badgeSize * 0.65f, cy + 48f, badgeSize * 0.55f, borderCol, uiFill, uiStroke, panelPath)
            renderer.drawShadowedText(canvas, card.titleAr, cardLeft + cardW - badgeSize - 16f, cy + 56f, max(uiMetrics.titleTextPx, 24f), Color.WHITE, align = Paint.Align.RIGHT)
            uiSubText.color = 0xFFCBD5E1.toInt()
            uiSubText.textSize = max(uiMetrics.minTextPx, 20f)
            uiSubText.textAlign = Paint.Align.RIGHT
            canvas.drawText(card.descAr, cardLeft + cardW - 24f, cy + 112f, uiSubText)
            uiSubText.textAlign = Paint.Align.CENTER

            // Register main card pick hitbox (leaving small banish corner if banishesLeft > 0)
            if (engine.banishesLeft > 0) {
                registerHitBox(cardLeft + 145f, cy, cardLeft + cardW, cy + cardH, ACT_PICK_DRAFT, i)
                drawChamferedButton(canvas, cardLeft + 18f, cy + 96f, 118f, 44f, " استبعاد", 0xFF450A0A.toInt(), 0xFFEF4444.toInt(), ACT_BANISH_DRAFT, i, 17f, 0xFFFCA5A5.toInt())
            } else {
                registerHitBox(cardLeft, cy, cardLeft + cardW, cy + cardH, ACT_PICK_DRAFT, i)
            }
        }

        // Lucky Reroll Button below the 3 cards
        val rerollY = startY + 3 * (cardH + 20f) + 12f
        val rerollLabel = if (engine.freeRerollsLeft > 0) {
            " إعادة السحب (مجاناً x${engine.freeRerollsLeft})"
        } else {
            " إعادة السحب (${engine.rerollGoldCost})"
        }
        val canReroll = engine.canRerollDraft()
            drawChamferedButton(
                canvas,
                cardLeft + 40f,
                rerollY,
                cardW - 80f,
                max(72f, uiMetrics.hudBtnHeight),
                rerollLabel,
                if (canReroll) 0xFF0E7490.toInt() else 0xFF1E293B.toInt(),
            if (canReroll) 0xFF22D3EE.toInt() else 0xFF475569.toInt(),
            ACT_REROLL_DRAFT,
            textSize = 23f,
            textColor = if (canReroll) Color.WHITE else 0xFF64748B.toInt()
        )
    }

    private fun drawChestRouletteModal(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xE0050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val cardW = min(640f, w - 56f)
        val cardLeft = (w - cardW) * 0.5f
        val top = h * 0.18f

        renderer.models.drawAdditiveBloom(canvas, w * 0.5f, top + 70f, 160f, 0xFFF59E0B.toInt(), 140)
        renderer.buildChamferedRect(panelPath, cardLeft, top, cardLeft + cardW, top + 600f, 24f)
        uiFill.color = 0xEE0B1222.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFFF59E0B.toInt()
        uiStroke.strokeWidth = 3.8f
        canvas.drawPath(panelPath, uiStroke)

        renderer.drawShadowedText(canvas, "صندوق الزعيم!", w * 0.5f, top + 70f, 40f, 0xFFF59E0B.toInt())

        val spinning = chestAnimTimer < 1.6f
        if (spinning) {
            val idx = ((chestAnimTimer * 12f).toInt()) % rouletteSpinLabels.size
            renderer.drawShadowedText(canvas, "جاري فتح الصندوق...", w * 0.5f, top + 160f, 32f, Color.WHITE)
            renderer.drawShadowedText(canvas, rouletteSpinLabels[idx], w * 0.5f, top + 250f, 36f, 0xFF22D3EE.toInt())
        } else {
            renderer.drawShadowedText(canvas, "جائزة كبرى: +$chestGold ", w * 0.5f, top + 145f, 32f, 0xFF10B981.toInt())
            for (i in chestRewards.indices) {
                val r = chestRewards[i]
                renderer.drawShadowedText(canvas, "${r.iconTag}  ${r.titleAr}", w * 0.5f, top + 215f + i * 60f, 26f, Color.WHITE)
            }
            chestDroppedRelic?.let { rel ->
                renderer.drawShadowedText(canvas, " أثر جديد: ${rel.nameAr}!", w * 0.5f, top + 360f, 26f, 0xFFFACC15.toInt())
            }
            drawChamferedButton(canvas, cardLeft + 48f, top + 465f, cardW - 96f, 84f, "استمرار القتال", 0xFFF59E0B.toInt(), Color.WHITE, ACT_CLOSE_CHEST, textSize = 28f, textColor = 0xFF050811.toInt())
        }
    }

    private fun drawApexRelicModal(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xE6050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val cardW = max(uiMetrics.draftCardWidth, w * 0.90f).coerceAtMost(w - 24f)
        val cardLeft = (w - cardW) * 0.5f
        val minTxt = max(uiMetrics.minTextPx, 26f)
        val titleTxt = max(uiMetrics.titleTextPx, 34f)
        val top = safeTop + dp(18f)

        renderer.models.drawAdditiveBloom(canvas, w * 0.5f, top + 50f, 180f, 0xFF00E5FF.toInt(), 145)
        renderer.drawShadowedText(canvas, "صندوق الزعيم الأسطوري!", w * 0.5f, top + 46f, titleTxt, 0xFFFACC15.toInt())
        renderer.drawShadowedText(canvas, "اختر مكافأة تكتيكية واحدة — بدون حشو رقمي", w * 0.5f, top + 86f, minTxt, 0xFFCBD5E1.toInt())

        if (bossChestRewardOptions.isNotEmpty()) {
            val count = bossChestRewardOptions.size.coerceAtMost(5)
            val availH = (h - (top + 116f) - dp(20f)).coerceAtLeast(300f)
            val rowH = max(uiMetrics.hudBtnHeight, min(132f, (availH - (count - 1) * 12f) / count))
            val iconSz = max(uiMetrics.iconBadgeSize * 0.6f, 34f)
            for (i in 0 until count) {
                val opt = bossChestRewardOptions[i]
                val cTop = top + 114f + i * (rowH + 12f)
                val cBot = cTop + rowH
                renderer.buildChamferedRect(panelPath, cardLeft, cTop, cardLeft + cardW, cBot, 16f)
                uiFill.color = 0xEE0F172A.toInt()
                canvas.drawPath(panelPath, uiFill)
                uiStroke.color = opt.accentColor
                uiStroke.strokeWidth = 3f
                canvas.drawPath(panelPath, uiStroke)

                VectorIconRenderer.drawIcon(canvas, opt.iconKind, cardLeft + 44f, cTop + rowH * 0.5f, iconSz, opt.accentColor, uiFill, uiStroke, panelPath)
                renderer.drawShadowedText(canvas, opt.titleAr, cardLeft + cardW - 20f, cTop + rowH * 0.40f, minTxt, opt.accentColor, align = Paint.Align.RIGHT)
                renderer.drawShadowedText(canvas, opt.descAr, cardLeft + cardW - 20f, cTop + rowH * 0.76f, minTxt * 0.90f, Color.WHITE, align = Paint.Align.RIGHT)
                registerHitBox(cardLeft, cTop, cardLeft + cardW, cBot, ACT_PICK_APEX_RELIC, i)
            }
            return
        }

        for (i in apexRelicOptions.indices) {
            val opt = apexRelicOptions[i]
            val cTop = top + 126f + i * 164f
            val cBot = cTop + 144f
            renderer.buildChamferedRect(panelPath, cardLeft, cTop, cardLeft + cardW, cBot, 18f)
            uiFill.color = 0xEE0F172A.toInt()
            canvas.drawPath(panelPath, uiFill)
            uiStroke.color = opt.accentColor
            uiStroke.strokeWidth = 3.2f
            canvas.drawPath(panelPath, uiStroke)

            renderer.drawShadowedText(canvas, opt.titleAr, w * 0.5f, cTop + 56f, max(minTxt, 26f), opt.accentColor)
            opt.badgeTag?.let { tag ->
                drawChamferedPill(canvas, cardLeft + 16f, cTop + 14f, 128f, 38f, tag, 0xFF0B0F1A.toInt(), opt.accentColor, minTxt * 0.85f)
            }
            renderer.drawShadowedText(canvas, opt.descAr, w * 0.5f, cTop + 104f, minTxt, Color.WHITE)
            registerHitBox(cardLeft, cTop, cardLeft + cardW, cBot, ACT_PICK_APEX_RELIC, i)
        }
    }

    private fun drawPauseModal(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xDC050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val cardW = min(650f, w - 48f)
        val cardLeft = (w - cardW) * 0.5f
        val top = h * 0.11f

        renderer.buildChamferedRect(panelPath, cardLeft, top, cardLeft + cardW, top + 790f, 24f)
        uiFill.color = 0xF00B1222.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFF06B6D4.toInt()
        uiStroke.strokeWidth = 3f
        canvas.drawPath(panelPath, uiStroke)

        renderer.drawShadowedText(canvas, "إيقاف مؤقت — تفاصيل العتاد", w * 0.5f, top + 58f, 32f, Color.WHITE)

        // In-Run Build Inspector (Live Computed Stats + Active Weapons/Evolutions/Relics)
        renderer.buildChamferedRect(panelPath, cardLeft + 24f, top + 82f, cardLeft + cardW - 24f, top + 278f, 14f)
        uiFill.color = 0xFF111C33.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFF334155.toInt()
        uiStroke.strokeWidth = 2f
        canvas.drawPath(panelPath, uiStroke)

        renderer.drawShadowedText(
            canvas,
            "الضرر/ث: ${engine.effectiveDpsEstimate()}  •  الحرجة: ${(engine.critChance * 100).toInt()}%  •  الدرع: ${engine.armor}",
            w * 0.5f,
            top + 122f,
            20f,
            0xFF22D3EE.toInt()
        )
        renderer.drawShadowedText(
            canvas,
            "السرعة: ${engine.moveSpeed.toInt()}  •  طلقات: x${engine.multishot}  •  اختراق: ${engine.pierce}",
            w * 0.5f,
            top + 156f,
            19f,
            0xFFE2E8F0.toInt()
        )

        val wepSummary = if (engine.activeWeapons.isEmpty() && engine.evolvedWeapons.isEmpty()) {
            "الأسلحة (0/3) • القدرات (${engine.ownedPassiveLevels.size}/3)"
        } else {
            val evos = engine.evolvedWeapons.joinToString("، ") { "${it.nameAr}" }
            val weps = engine.activeWeapons.entries.joinToString("، ") { "${it.key.nameAr}(م${it.value})" }
            val combined = if (evos.isNotEmpty() && weps.isNotEmpty()) "$evos • $weps" else "$evos$weps"
            "أسلحة ${engine.activeWeapons.size}/3 • قدرات ${engine.ownedPassiveLevels.size}/3: $combined"
        }
        renderer.drawShadowedText(canvas, wepSummary, w * 0.5f, top + 198f, 17f, 0xFFFACC15.toInt())

        val evoCatalog = WeaponEvolution.entries.joinToString(" • ") { evo ->
            if (upgrades.isEvolutionDiscovered(evo)) "${evo.nameAr}" else "???"
        }
        renderer.drawShadowedText(canvas, "التطورات: $evoCatalog", w * 0.5f, top + 230f, 15f, 0xFFC084FC.toInt())

        val relicSummary = if (engine.activeRelics.isEmpty()) {
            "الآثار الفضائية: لا يوجد"
        } else {
            "الآثار: " + engine.activeRelics.joinToString(" • ") { it.nameAr }
        }
        renderer.drawShadowedText(canvas, relicSummary, w * 0.5f, top + 262f, 17f, 0xFF6EE7B7.toInt())

        val btnW = cardW - 64f
        val btnL = cardLeft + 32f
        drawChamferedButton(canvas, btnL, top + 306f, btnW, 78f, "متابعة القتال", 0xFF06B6D4.toInt(), Color.WHITE, ACT_RESUME_GAME, textSize = 27f, textColor = 0xFF050811.toInt())
        drawChamferedButton(canvas, btnL, top + 402f, btnW, 66f, if (audio.isMuted) "الصوت: مكتوم " else "الصوت: مفعل ", 0xFF152238.toInt(), 0xFF38BDF8.toInt(), ACT_TOGGLE_MUTE, textSize = 23f)
        drawChamferedButton(canvas, btnL, top + 482f, btnW, 66f, if (audio.isMusicEnabled) "الموسيقى: مفعلة " else "الموسيقى: معطلة ", 0xFF152238.toInt(), 0xFF38BDF8.toInt(), ACT_TOGGLE_MUSIC, textSize = 23f)
        val halfBtnW = (btnW - 12f) * 0.5f
        drawChamferedButton(canvas, btnL, top + 562f, halfBtnW, 66f, if (audio.isHapticsEnabled) "الاهتزاز: مفعل " else "الاهتزاز: معطل ", 0xFF152238.toInt(), 0xFF38BDF8.toInt(), ACT_TOGGLE_HAPTICS, textSize = 19f)
        drawChamferedButton(canvas, btnL + halfBtnW + 12f, top + 562f, halfBtnW, 66f, if (upgrades.performanceMode) "الأداء: سريع " else "الأداء: فائق ", 0xFF152238.toInt(), if (upgrades.performanceMode) 0xFF10B981.toInt() else 0xFFA855F7.toInt(), ACT_TOGGLE_PERF_MODE, textSize = 19f)
        drawChamferedButton(canvas, btnL, top + 642f, halfBtnW, 60f, "إعادة تعريف الأعداء", 0xFF152238.toInt(), 0xFFFACC15.toInt(), ACT_RESET_SEEN_ENEMIES, textSize = 16f, textColor = 0xFFFEF08A.toInt())
        drawChamferedButton(canvas, btnL + halfBtnW + 12f, top + 642f, halfBtnW, 60f, "إنهاء الجولة", 0xFF7F1D1D.toInt(), 0xFFEF4444.toInt(), ACT_END_RUN, textSize = 20f)
    }

    private fun drawThreatSpotlightModal(canvas: Canvas, w: Float, h: Float) {
        val type = spotlightEnemyType ?: return
        uiFill.color = 0xB8050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        // Highlight exact spotted enemy on screen with glowing Spotlight Ring
        var targetEnemy: Enemy? = null
        for (i in engine.enemies.indices) {
            val cand = engine.enemies[i]
            if (cand.id == spotlightEnemyId) { targetEnemy = cand; break }
        }
        if (targetEnemy != null) {
            val totalZoom = VectorRenderer.computeViewportScale(w, h) * engine.cameraZoom
            val sx = w * 0.5f + (targetEnemy.x - engine.camX) * totalZoom
            val sy = h * 0.5f + (targetEnemy.y - engine.camY) * totalZoom
            uiStroke.color = type.color
            uiStroke.strokeWidth = 4.5f
            canvas.drawCircle(sx, sy, targetEnemy.radius * 1.9f * totalZoom + sin(totalTimeSec * 8f) * 6f, uiStroke)
        }

        val cardW = min(620f, w - 56f)
        val cardLeft = (w - cardW) * 0.5f
        val top = h * 0.24f
        renderer.buildChamferedRect(panelPath, cardLeft, top, cardLeft + cardW, top + 390f, 22f)
        uiFill.color = 0xF20B1222.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = type.color
        uiStroke.strokeWidth = 3.5f
        canvas.drawPath(panelPath, uiStroke)

        renderer.drawShadowedText(canvas, " تهديد جديد مرصود! • الفصل ${type.era}", w * 0.5f, top + 46f, 21f, 0xFFFACC15.toInt())
        val bmp = renderer.spriteCache.getEnemyBitmap(type)
        tempRect.set(w * 0.5f - 52f, top + 66f, w * 0.5f + 52f, top + 170f)
        canvas.drawBitmap(bmp, null, tempRect, null)

        renderer.drawShadowedText(canvas, type.nameAr, w * 0.5f, top + 212f, 30f, type.color)
        renderer.drawShadowedText(canvas, "التهديد: ${type.threatAr}", w * 0.5f, top + 252f, 19f, 0xFFCBD5E1.toInt())
        renderer.drawShadowedText(canvas, type.tipAr, w * 0.5f, top + 294f, 19f, Color.WHITE)

        val readyTxt = if (spotlightGuardTimer > 0f) "استعد..." else "اضغط في أي مكان للمتابعة"
        renderer.drawShadowedText(canvas, readyTxt, w * 0.5f, top + 354f, 18f, if (spotlightGuardTimer > 0f) 0xFF64748B.toInt() else 0xFF22D3EE.toInt())
        registerHitBox(0f, 0f, w, h, ACT_DISMISS_SPOTLIGHT)
    }

    private fun drawGameOverModal(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xE2050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)

        val cardW = min(660f, w - 48f)
        val cardLeft = (w - cardW) * 0.5f
        val top = h * 0.11f

        renderer.buildChamferedRect(panelPath, cardLeft, top, cardLeft + cardW, top + 780f, 24f)
        uiFill.color = 0xEE0B1222.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = 0xFFEF4444.toInt()
        uiStroke.strokeWidth = 3f
        canvas.drawPath(panelPath, uiStroke)

        renderer.drawShadowedText(canvas, "انتهت الجولة — تقرير القتال", w * 0.5f, top + 56f, 36f, 0xFFEF4444.toInt())
        val killerHdr = if (engine.killCamSource.isNotEmpty()) {
            "سبب الخسارة: ${engine.killCamSource} (-${engine.killCamDamage} ضرر)"
        } else {
            "سبب الخسارة: سقوط النواة"
        }
        renderer.drawShadowedText(canvas, killerHdr, w * 0.5f, top + 96f, max(uiMetrics.titleTextPx, 22f), 0xFFFF2A4B.toInt())

        // 3-line summary of the last 3 hits taken
        var logLineY = top + 124f
        val cnt = engine.damageLogCount.coerceAtMost(3)
        for (li in 0 until cnt) {
            val idx = (engine.damageLogCursor - 1 - li + 3) % 3
            val entry = engine.damageLog[idx]
            renderer.drawShadowedText(canvas, "• ${entry.sourceLabel}: -${entry.damage} ضرر", w * 0.5f, logLineY, max(uiMetrics.minTextPx, 17f), 0xFFFCA5A5.toInt())
            logLineY += 22f
        }

        val mins = (engine.elapsedRunTime / 60f).toInt()
        val secs = (engine.elapsedRunTime % 60f).toInt()
        val estShards = (lastKills / 5) + lastWave * 4 + engine.bossesSlainThisRun * 18
        val topWep = engine.weaponDamageMap.maxByOrNull { it.value }?.key ?: "المدفع الأساسي"
        renderer.drawShadowedText(canvas, "الموجة: $lastWave  •  القتلى: $lastKills  •  الزعماء: ${engine.bossesSlainThisRun}  •  %02d:%02d".format(mins, secs), w * 0.5f, top + 204f, 19f, Color.WHITE)
        renderer.drawShadowedText(canvas, "الذهب: +$lastGold   •  الشظايا: +$estShards   •  الأقوى: $topWep", w * 0.5f, top + 234f, 18f, 0xFFF59E0B.toInt())

        if (engine.isCoopActive) {
            val p2Dmg = (engine.weaponDamageMap["الشريك"] ?: 0f).toInt()
            val p1Dmg = engine.weaponDamageMap.filterKeys { it != "الشريك" }.values.sum().toInt()
            renderer.drawShadowedText(canvas, "مقارنة Co-op: المضيف (م1) ${p1Dmg} ضرر  |  الشريك (م2) ${p2Dmg} ضرر", w * 0.5f, top + 418f, 18f, 0xFF10B981.toInt())
        }

        var maxDmg = 1f
        for ((_, d) in engine.weaponDamageMap) {
            if (d > maxDmg) maxDmg = d
        }
        val barAreaW = cardW - 80f
        val barLeft = cardLeft + 40f
        var shown = 0
        for ((wName, wDmg) in engine.weaponDamageMap) {
            if (shown >= 4) break
            val by = top + 195f + shown * 54f
            val frac = (wDmg / maxDmg).coerceIn(0.05f, 1f)
            uiFill.color = 0xFF152238.toInt()
            tempRect.set(barLeft, by, barLeft + barAreaW, by + 34f)
            canvas.drawRoundRect(tempRect, 10f, 10f, uiFill)
            uiFill.color = 0xFF06B6D4.toInt()
            tempRect.set(barLeft, by, barLeft + barAreaW * frac, by + 34f)
            canvas.drawRoundRect(tempRect, 10f, 10f, uiFill)
            renderer.drawShadowedText(canvas, "$wName: ${wDmg.toInt()} ضرر", w * 0.5f, by + 24f, 18f, Color.WHITE)
            shown++
        }

        if (lastUnlocked.isNotEmpty()) {
            renderer.drawShadowedText(canvas, "تم فتح أسلحة سرية: ${lastUnlocked.joinToString(" • ") { it.nameAr }}", w * 0.5f, top + 448f, 22f, 0xFFA855F7.toInt())
        }

        val btnW = cardW - 64f
        val btnL = cardLeft + 32f
        drawChamferedButton(canvas, btnL, top + 510f, btnW, 84f, "العب مجدداً", 0xFF06B6D4.toInt(), Color.WHITE, ACT_REPLAY_RUN, textSize = 28f, textColor = 0xFF050811.toInt())
        drawChamferedButton(canvas, btnL, top + 612f, btnW, 78f, "المتجر والآثار", 0xFF152238.toInt(), 0xFFF59E0B.toInt(), ACT_OPEN_ARMORY, textSize = 26f, textColor = 0xFFF59E0B.toInt())
        drawChamferedButton(canvas, btnL, top + 706f, btnW, 54f, "القائمة الرئيسية", 0xFF152238.toInt(), 0xFF64748B.toInt(), ACT_BACK_TO_MENU, textSize = 22f)
    }

    private fun drawChamferedButton(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        label: String,
        bgColor: Int,
        strokeColor: Int,
        actionId: Int,
        argIndex: Int = 0,
        textSize: Float = 26f,
        textColor: Int = Color.WHITE
    ) {
        renderer.buildChamferedRect(panelPath, x, y, x + w, y + h, 13f)
        uiFill.color = bgColor
        canvas.drawPath(panelPath, uiFill)

        uiStroke.color = 0x33FFFFFF
        uiStroke.strokeWidth = 1.5f
        canvas.drawLine(x + 14f, y + 2f, x + w - 14f, y + 2f, uiStroke)

        uiStroke.color = strokeColor
        uiStroke.strokeWidth = 2.4f
        canvas.drawPath(panelPath, uiStroke)

        renderer.drawShadowedText(canvas, label, x + w * 0.5f, y + h * 0.62f, textSize, textColor)
        registerHitBox(x, y, x + w, y + h, actionId, argIndex)
    }

    private fun drawChamferedPill(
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
        renderer.buildChamferedRect(panelPath, x, y, x + w, y + h, 11f)
        uiFill.color = bgColor
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = strokeColor
        uiStroke.strokeWidth = 2f
        canvas.drawPath(panelPath, uiStroke)

        renderer.drawShadowedText(canvas, label, x + w * 0.5f, y + h * 0.65f, textSize, strokeColor)
    }

    private fun dispatchAction(actionId: Int, argIndex: Int) {
        when (actionId) {
            ACT_HUD_PAUSE -> {
                if (engine.killCamTimer > 0f) return
                state = GameState.PAUSED
                joyActive = false
                engine.inputX = 0f
                engine.inputY = 0f
            }
            ACT_TOGGLE_MUTE -> audio.toggleMute()
            ACT_TOGGLE_MUSIC -> audio.toggleMusic()
            ACT_TOGGLE_HAPTICS -> audio.toggleHaptics()
            ACT_TOGGLE_PERF_MODE -> {
                audio.hapticTick()
                upgrades.togglePerformanceMode()
            }
            ACT_RESET_SEEN_ENEMIES -> {
                audio.hapticTick()
                upgrades.resetSeenEnemies()
                engine.pushTicker("تمت إعادة تعيين شاشات تعريف الأعداء", 0xFFFACC15.toInt())
            }
            ACT_DISMISS_SPOTLIGHT -> {
                if (spotlightGuardTimer <= 0f) {
                    audio.hapticTick()
                    state = GameState.PLAYING
                }
            }
            ACT_OPEN_BASTION -> {
                audio.hapticTick()
                onLaunchBastion?.invoke()
            }
            ACT_OPEN_SETTINGS -> {
                audio.hapticTick()
                showModeModal = false
                showSettingsModal = true
            }
            ACT_CLOSE_SETTINGS -> {
                audio.hapticTick()
                showSettingsModal = false
            }
            ACT_EXPORT_SAVE -> {
                audio.hapticTick()
                val code = upgrades.exportSaveCode()
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("VOID_CORE_SAVE", code))
                saveStatusMsg = "تم نسخ كود الحفظ إلى الحافظة!"
                saveStatusColor = 0xFF10B981.toInt()
                saveStatusTimer = 3.5f
                audio.playUnlock()
            }
            ACT_IMPORT_SAVE -> {
                audio.hapticTick()
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clipText = cm?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                if (clipText.isNotEmpty() && upgrades.importSaveCode(clipText)) {
                    previewClassIdx = upgrades.selectedClass.ordinal
                    saveStatusMsg = "تم استيراد التقدم بنجاح!"
                    saveStatusColor = 0xFF22D3EE.toInt()
                    saveStatusTimer = 3.5f
                    audio.playUnlock()
                } else {
                    saveStatusMsg = "كود الحفظ في الحافظة غير صالح أو تالف"
                    saveStatusColor = 0xFFEF4444.toInt()
                    saveStatusTimer = 3.5f
                }
            }
            ACT_OPEN_MODE_MODAL -> {
                audio.hapticTick()
                showSettingsModal = false
                showModeModal = true
            }
            ACT_CLOSE_MODE_MODAL -> {
                audio.hapticTick()
                showModeModal = false
            }
            ACT_SELECT_MODE -> {
                audio.hapticTick()
                selectedMenuMode = argIndex.coerceIn(0, 3)
                showModeModal = false
            }
            ACT_DEPLOY_SELECTED_MODE -> {
                audio.hapticTick()
                when (selectedMenuMode) {
                    1 -> {
                        val rushBoss = if (selectedRushBossIdx >= 0) BossArchetype.entries[selectedRushBossIdx] else BossArchetype.entries[0]
                        engine.startNewRun(
                            dailyChallenge = false,
                            bossRush = true,
                            bossRushBoss = rushBoss,
                            bossRushGauntlet = selectedRushBossIdx < 0
                        )
                        if (state != GameState.LEVEL_UP) state = GameState.PLAYING
                    }
                    2 -> onLaunchBastion?.invoke()
                    3 -> {
                        engine.startNewRun(dailyChallenge = true, bossRush = false)
                        if (state != GameState.LEVEL_UP) state = GameState.PLAYING
                    }
                    else -> {
                        engine.startNewRun(dailyChallenge = false, bossRush = false)
                        if (state != GameState.LEVEL_UP) state = GameState.PLAYING
                    }
                }
            }
            ACT_PREV_CLASS -> {
                val size = HeroClass.entries.size
                previewClassIdx = (previewClassIdx - 1 + size) % size
                val hc = HeroClass.entries[previewClassIdx]
                if (upgrades.isClassUnlocked(hc)) upgrades.selectOrBuyClass(hc)
                audio.hapticTick()
            }
            ACT_NEXT_CLASS -> {
                val size = HeroClass.entries.size
                previewClassIdx = (previewClassIdx + 1) % size
                val hc = HeroClass.entries[previewClassIdx]
                if (upgrades.isClassUnlocked(hc)) upgrades.selectOrBuyClass(hc)
                audio.hapticTick()
            }
            ACT_UNLOCK_CLASS -> {
                val hc = HeroClass.entries.getOrNull(argIndex) ?: return
                if (upgrades.selectOrBuyClass(hc)) {
                    previewClassIdx = hc.ordinal
                    audio.playUnlock()
                }
            }
            ACT_CLAIM_MISSION -> {
                if (upgrades.claimMission(argIndex) > 0) audio.playCoin()
            }
            ACT_START_RUN -> {
                audio.hapticTick()
                engine.startNewRun(dailyChallenge = false, bossRush = false)
                if (state != GameState.LEVEL_UP) state = GameState.PLAYING
            }
            ACT_START_BOSS_RUSH -> {
                audio.hapticTick()
                val rushBoss = if (selectedRushBossIdx >= 0) BossArchetype.entries[selectedRushBossIdx] else BossArchetype.entries[0]
                engine.startNewRun(
                    dailyChallenge = false,
                    bossRush = true,
                    bossRushBoss = rushBoss,
                    bossRushGauntlet = selectedRushBossIdx < 0
                )
                if (state != GameState.LEVEL_UP) state = GameState.PLAYING
            }
            ACT_CYCLE_RUSH_BOSS -> {
                audio.hapticTick()
                selectedRushBossIdx = if (selectedRushBossIdx + 1 >= BossArchetype.entries.size) -1 else selectedRushBossIdx + 1
            }
            ACT_TOGGLE_GHOST_REPLAY -> {
                audio.hapticTick()
                engine.bossRush.toggleGhost()
            }
            ACT_CYCLE_SUPPORT -> {
                audio.hapticTick()
                upgrades.cycleSupport()
            }
            ACT_CYCLE_START_WEAPON -> {
                audio.hapticTick()
                upgrades.cycleStartWeapon()
            }
            ACT_CYCLE_HUD_SCALE -> {
                audio.hapticTick()
                upgrades.cycleHudScale()
            }
            ACT_TRIGGER_SUPPORT -> {
                if (engine.triggerSupportSkill()) {
                    audio.hapticTick()
                }
            }
            ACT_CYCLE_DIFF -> {
                audio.hapticTick()
                upgrades.cycleDifficulty()
            }
            ACT_START_DAILY -> {
                audio.hapticTick()
                engine.startNewRun(dailyChallenge = true, bossRush = false)
                if (state != GameState.LEVEL_UP) state = GameState.PLAYING
            }
            ACT_OPEN_ARMORY -> {
                audio.hapticTick()
                modalScrollY = 0f
                state = GameState.ARMORY
            }
            ACT_OPEN_BESTIARY -> {
                audio.hapticTick()
                modalScrollY = 0f
                state = GameState.BESTIARY
            }
            ACT_OPEN_ACHIEVEMENTS -> {
                audio.hapticTick()
                modalScrollY = 0f
                state = GameState.ACHIEVEMENTS
            }
            ACT_OPEN_COOP -> {
                audio.hapticTick()
                cachedSuggestedIp = coop.getSuggestedHostIp()
                coop.startDiscoveryListener()
                state = GameState.COOP_LOBBY
            }
            ACT_BACK_TO_MENU -> {
                audio.hapticTick()
                coop.stop()
                audio.notifyMenuOrRestState(true)
                state = GameState.MENU
            }
            ACT_SET_ARMORY_TAB -> {
                armoryTab = argIndex
                modalScrollY = 0f
            }
            ACT_BUY_ARMORY -> {
                val up = ArmoryUpgrade.entries.getOrNull(argIndex) ?: return
                if (upgrades.buyArmoryUpgrade(up)) {
                    audio.playCoin()
                    audio.hapticTick()
                }
            }
            ACT_BUY_WEAPON -> {
                val mw = MysteryWeapon.entries.getOrNull(argIndex) ?: return
                if (upgrades.buyWeaponUnlock(mw)) audio.playUnlock()
            }
            ACT_TOGGLE_RELIC -> {
                val rel = SpaceRelic.entries.getOrNull(argIndex) ?: return
                if (upgrades.toggleOrBuyRelic(rel)) audio.playUnlock()
            }
            ACT_SELECT_SKIN -> {
                val skin = ShipSkin.entries.getOrNull(argIndex) ?: return
                if (upgrades.selectOrBuySkin(skin)) audio.playUnlock()
            }
            ACT_BUY_HERO_SHARDS -> {
                val hc = HeroClass.entries.getOrNull(argIndex) ?: return
                if (upgrades.buyClassWithShards(hc)) {
                    previewClassIdx = hc.ordinal
                    audio.playUnlock()
                }
            }
            ACT_SET_CODEX_TAB -> {
                audio.hapticTick()
                codexTab = argIndex
                modalScrollY = 0f
            }
            ACT_UNLOCK_LORE -> {
                val bosses = BossArchetype.entries
                val isBossEntry = argIndex >= codexEraEnemies.size
                val key = if (isBossEntry) {
                    val b = bosses.getOrNull(argIndex - codexEraEnemies.size) ?: return
                    "BOSS_${b.name}"
                } else {
                    val t = codexEraEnemies.getOrNull(argIndex) ?: return
                    t.name
                }
                if (upgrades.unlockLore(key, isBossEntry)) {
                    audio.playUnlock()
                }
            }
            ACT_CYCLE_CHAPTER -> {
                audio.hapticTick()
                upgrades.cycleChapter()
            }
            ACT_CLAIM_BOUNTY -> {
                val bounty = CombatBounty.entries.getOrNull(argIndex) ?: return
                if (upgrades.claimBounty(bounty)) {
                    audio.playUnlock()
                }
            }
            ACT_JOIN_DISCOVERED_ROOM -> {
                val rm = coop.discoveredRooms.getOrNull(argIndex) ?: return
                coop.stopDiscovery()
                coop.joinHost(rm.ip) {
                    post {
                        engine.startNewRun(
                            coopClient = true,
                            pvpMode = coop.matchMode == CoopMatchMode.PVP_HUNTER_VS_BOSS,
                            pvpBossArch = coop.selectedPvpBoss
                        )
                        state = GameState.PLAYING
                    }
                }
            }
            ACT_COOP_CYCLE_CLASS -> {
                coopClientClassIdx = (coopClientClassIdx + 1) % HeroClass.entries.size
                audio.hapticTick()
            }
            ACT_COOP_CYCLE_SKIN -> {
                coopClientSkinIdx = (coopClientSkinIdx + 1) % ShipSkin.entries.size
                audio.hapticTick()
            }
            ACT_HOST_COOP -> {
                coop.startHost {
                    post {
                        engine.startNewRun(
                            coopHost = true,
                            pvpMode = coop.matchMode == CoopMatchMode.PVP_HUNTER_VS_BOSS,
                            pvpBossArch = coop.selectedPvpBoss
                        )
                        if (state != GameState.LEVEL_UP) state = GameState.PLAYING
                    }
                }
            }
            ACT_JOIN_COOP -> {
                coop.joinHost(cachedSuggestedIp) {
                    post {
                        engine.startNewRun(
                            coopClient = true,
                            pvpMode = coop.matchMode == CoopMatchMode.PVP_HUNTER_VS_BOSS,
                            pvpBossArch = coop.selectedPvpBoss
                        )
                        state = GameState.PLAYING
                    }
                }
            }
            ACT_TOGGLE_COOP_MODE -> {
                audio.hapticTick()
                coop.matchMode = if (coop.matchMode == CoopMatchMode.COOP_SURVIVAL) CoopMatchMode.PVP_HUNTER_VS_BOSS else CoopMatchMode.COOP_SURVIVAL
            }
            ACT_TOGGLE_PVP_ROLE -> {
                audio.hapticTick()
                coop.hostPvpRole = if (coop.hostPvpRole == PvpRole.HUNTER) PvpRole.BOSS else PvpRole.HUNTER
            }
            ACT_CYCLE_PVP_BOSS -> {
                audio.hapticTick()
                coop.selectedPvpBoss = BossArchetype.entries[(coop.selectedPvpBoss.ordinal + 1) % BossArchetype.entries.size]
            }
            ACT_PVP_SKILL -> {
                engine.triggerPvpBossSkill(argIndex)
            }
            ACT_PVP_SWAP_REMATCH -> {
                audio.hapticTick()
                if (engine.isCoopHost) {
                    coop.hostPvpRole = if (coop.hostPvpRole == PvpRole.HUNTER) PvpRole.BOSS else PvpRole.HUNTER
                    engine.startNewRun(coopHost = true, pvpMode = true, pvpBossArch = coop.selectedPvpBoss)
                } else {
                    coop.sendPvpRematch(swapRoles = true)
                }
            }
            ACT_COOP_CONTINUE_SOLO -> {
                audio.hapticTick()
                coop.continueSoloAfterTimeout()
                engine.isCoopActive = false
                engine.isCoopHost = false
            }
            ACT_COOP_EXIT_TIMEOUT -> {
                audio.hapticTick()
                coop.stop()
                engine.isCoopActive = false
                state = GameState.MENU
            }
            ACT_PICK_DRAFT -> {
                val card = draftCards.getOrNull(argIndex) ?: return
                audio.hapticTick()
                if (engine.isCoopActive && !engine.isCoopHost) {
                    engine.coopP2Picked = true
                    coop.sendClientPick(1, card.id)
                    state = GameState.PLAYING
                } else {
                    if (engine.isCoopActive) {
                        engine.coopP1Picked = true
                        engine.invulnTimer = max(engine.invulnTimer, 2.0f)
                        engine.p2InvulnTimer = max(engine.p2InvulnTimer, 2.0f)
                    }
                    state = GameState.PLAYING
                    engine.applyInRunUpgrade(card)
                }
            }
            ACT_REROLL_DRAFT -> {
                engine.rerollDraftCards()?.let { newCards ->
                    draftCards = newCards
                }
            }
            ACT_BANISH_DRAFT -> {
                val card = draftCards.getOrNull(argIndex) ?: return
                engine.banishDraftCard(card)?.let { newCards ->
                    draftCards = newCards
                }
            }
            ACT_CLOSE_CHEST -> {
                audio.hapticTick()
                state = GameState.PLAYING
            }
            ACT_PICK_APEX_RELIC -> {
                if (bossChestRewardOptions.isNotEmpty()) {
                    val chestOpt = bossChestRewardOptions.getOrNull(argIndex) ?: return
                    audio.hapticTick()
                    engine.bossChestSystem.applyReward(chestOpt, engine)
                    bossChestRewardOptions = emptyList()
                    if (engine.isCoopActive) {
                        if (!engine.isCoopHost) coop.sendClientPick(2, chestOpt.kind.id) else engine.coopP1Picked = true
                    }
                    state = GameState.PLAYING
                    return
                }
                val opt = apexRelicOptions.getOrNull(argIndex) ?: return
                audio.hapticTick()
                if (engine.isCoopActive && !engine.isCoopHost) {
                    engine.coopP2Picked = true
                    coop.sendClientPick(2, opt.type.name)
                } else {
                    if (engine.isCoopActive) engine.coopP1Picked = true
                    engine.applyApexRelic(opt)
                }
                state = GameState.PLAYING
            }
            ACT_RESUME_GAME -> state = GameState.PLAYING
            ACT_END_RUN -> {
                audio.notifyMenuOrRestState(true)
                val unlocked = upgrades.recordRunEnd(engine.runGold, engine.wave, engine.kills, engine.isBossRushRun, engine.bossesSlainThisRun)
                lastWave = engine.wave
                lastKills = engine.kills
                lastGold = engine.runGold
                lastUnlocked = unlocked
                state = GameState.GAME_OVER
            }
            ACT_REPLAY_RUN -> {
                audio.hapticTick()
                engine.startNewRun(dailyChallenge = engine.isDailyChallengeRun, bossRush = engine.isBossRushRun)
                if (state != GameState.LEVEL_UP) state = GameState.PLAYING
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            audio.startMusic()
        }

        if (isScrollableModalState()) {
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
                    if (abs(event.y - dragStartY) > 16f) isDraggingScroll = true
                    if (isDraggingScroll) modalScrollY = (modalScrollY - dy).coerceIn(0f, modalMaxScroll)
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

        val btnSize = uiMetrics.combatBtnSize
        val gap = uiMetrics.combatBtnGap
        val slop = uiMetrics.combatHitSlop
        val dashR = btnSize * 0.5f + slop
        val dashCx = width - btnSize * 0.5f - gap
        val dashCy = height - btnSize * 0.5f - gap - 28f
        val ultR = btnSize * 0.46f + slop
        val ultCx = width - btnSize * 1.5f - gap * 2f
        val ultCy = height - btnSize * 0.46f - gap - 22f

        when (action) {
            MotionEvent.ACTION_DOWN -> {
                if (triggerHitBox(event.x, event.y)) return true
                if (hypot(event.x - dashCx, event.y - dashCy) <= dashR) {
                    if (engine.isCoopActive && !engine.isCoopHost) {
                        coop.sendClientInput(engine.inputX, engine.inputY, dash = true)
                    } else {
                        engine.triggerDash()
                    }
                    return true
                }
                val hasUlt = if (engine.isCoopActive && !engine.isCoopHost) engine.clientP2UltRatio >= 0f else engine.ultimateLevel > 0
                if (hasUlt && hypot(event.x - ultCx, event.y - ultCy) <= ultR) {
                    if (engine.isCoopActive && !engine.isCoopHost) {
                        coop.sendClientInput(engine.inputX, engine.inputY, dash = false, ult = true)
                    } else {
                        engine.triggerUltimate()
                    }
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
                if (hypot(px - dashCx, py - dashCy) <= dashR) {
                    if (engine.isCoopActive && !engine.isCoopHost) {
                        coop.sendClientInput(engine.inputX, engine.inputY, dash = true)
                    } else {
                        engine.triggerDash()
                    }
                } else if ((if (engine.isCoopActive && !engine.isCoopHost) engine.clientP2UltRatio >= 0f else engine.ultimateLevel > 0) && hypot(px - ultCx, py - ultCy) <= ultR) {
                    if (engine.isCoopActive && !engine.isCoopHost) {
                        coop.sendClientInput(engine.inputX, engine.inputY, dash = false, ult = true)
                    } else {
                        engine.triggerUltimate()
                    }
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
        for (i in activeHitBoxCount - 1 downTo 0) {
            val hb = hitBoxPool[i]
            if (hb.rect.contains(x, y)) {
                dispatchAction(hb.actionId, hb.argIndex)
                return true
            }
        }
        return false
    }

    private fun drawPvpBossSkillButtons(canvas: Canvas, w: Float, h: Float) {
        val pvc = engine.pvpBoss
        val skills = PvpBossSkillSlot.entries
        val btnW = 166f
        val btnH = 54f
        val rightX = w - btnW - 22f
        val baseY = h - 300f
        for (i in skills.indices) {
            val sk = skills[i]
            val by = baseY + i * 64f
            val ready = pvc.canUseSkill(sk)
            val cd = pvc.skillCooldowns[i]
            val lbl = if (cd > 0.1f) "${sk.labelAr} (${cd.toInt()}ث)" else "${sk.labelAr} ${sk.energyCost.toInt()}"
            val border = if (ready) 0xFFFF2A4B.toInt() else 0xFF475569.toInt()
            val bg = if (ready) 0xDD2A0A12.toInt() else 0xAA0F172A.toInt()
            drawChamferedButton(canvas, rightX, by, btnW, btnH, lbl, bg, border, ACT_PVP_SKILL, i, 13f)
        }
    }

    private fun drawPvpOutcomeOverlay(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xCC050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)
        val winner = engine.pvpBoss.winnerRole ?: return
        val cw = min(560f, w - 56f)
        val cl = (w - cw) * 0.5f
        val top = h * 0.28f
        renderer.buildChamferedRect(panelPath, cl, top, cl + cw, top + 300f, 20f)
        uiFill.color = 0xEE0B1222.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = if (winner == PvpRole.HUNTER) 0xFF10B981.toInt() else 0xFFFF2A4B.toInt()
        uiStroke.strokeWidth = 3f
        canvas.drawPath(panelPath, uiStroke)

        val title = if (winner == PvpRole.HUNTER) " انتصار الصياد!" else " انتصار الزعيم!"
        renderer.drawShadowedText(canvas, title, w * 0.5f, top + 72f, 34f, uiStroke.color)
        drawChamferedButton(canvas, cl + 28f, top + 122f, cw - 56f, 68f, " تبديل الأدوار وإعادة المواجهة", 0xFF06B6D4.toInt(), Color.WHITE, ACT_PVP_SWAP_REMATCH, textSize = 20f, textColor = 0xFF050811.toInt())
        drawChamferedButton(canvas, cl + 28f, top + 208f, cw - 56f, 58f, "رجوع للقائمة", 0xFF152238.toInt(), 0xFF64748B.toInt(), ACT_BACK_TO_MENU, textSize = 19f)
    }

    private fun drawReconnectOverlay(canvas: Canvas, w: Float, h: Float) {
        uiFill.color = 0xCC050811.toInt()
        canvas.drawRect(0f, 0f, w, h, uiFill)
        val cw = min(580f, w - 56f)
        val cl = (w - cw) * 0.5f
        val top = h * 0.30f
        renderer.buildChamferedRect(panelPath, cl, top, cl + cw, top + 270f, 20f)
        uiFill.color = 0xEE0B1222.toInt()
        canvas.drawPath(panelPath, uiFill)
        uiStroke.color = if (coop.reconnectTimedOut) 0xFFFF2A4B.toInt() else 0xFFF59E0B.toInt()
        uiStroke.strokeWidth = 3f
        canvas.drawPath(panelPath, uiStroke)

        if (coop.isReconnecting) {
            val sec = kotlin.math.ceil(coop.reconnectRemainingSec.toDouble()).toInt().coerceIn(0, 8)
            renderer.drawShadowedText(canvas, " جاري إعادة الاتصال بالشريك... ($sec ث)", w * 0.5f, top + 96f, 24f, 0xFFFACC15.toInt())
            renderer.drawShadowedText(canvas, "تم حفظ حالة اللعب بالكامل لمدة 8 ثوانٍ", w * 0.5f, top + 148f, 18f, 0xFFCBD5E1.toInt())
        } else if (coop.reconnectTimedOut) {
            renderer.drawShadowedText(canvas, " انتهت مهلة إعادة الاتصال (8 ثوانٍ)", w * 0.5f, top + 72f, 24f, 0xFFFF2A4B.toInt())
            if (engine.isCoopHost) {
                drawChamferedButton(canvas, cl + 28f, top + 114f, cw - 56f, 62f, "متابعة اللعب منفرداً (Continue Solo)", 0xFF10B981.toInt(), Color.WHITE, ACT_COOP_CONTINUE_SOLO, textSize = 19f, textColor = 0xFF050811.toInt())
                drawChamferedButton(canvas, cl + 28f, top + 190f, cw - 56f, 54f, "خروج", 0xFF152238.toInt(), 0xFF64748B.toInt(), ACT_COOP_EXIT_TIMEOUT, textSize = 18f)
            } else {
                drawChamferedButton(canvas, cl + 28f, top + 146f, cw - 56f, 64f, "خروج آمن للقائمة", 0xFF152238.toInt(), 0xFF06B6D4.toInt(), ACT_COOP_EXIT_TIMEOUT, textSize = 20f)
            }
        }
    }
}
