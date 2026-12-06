package com.unexus.voidcore.game

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
import java.util.EnumMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class BgEnvironment {
    CHAPTER_1_SWARM,
    CHAPTER_2_SNIPER_BRIDGE,
    CHAPTER_3_TECH_LAB,
    CHAPTER_4_PHASE_RIFT,
    CHAPTER_5_ABYSS,
    VOID_BASTION,
    BOSS_RUSH_ARENA;

    companion object {
        fun forChapter(chapter: GameChapter, isBossRush: Boolean = false): BgEnvironment {
            if (isBossRush) return BOSS_RUSH_ARENA
            return when (chapter) {
                GameChapter.SECTOR_BREACH -> CHAPTER_1_SWARM
                GameChapter.KILLZONE_GRID -> CHAPTER_2_SNIPER_BRIDGE
                GameChapter.REPLICATION_FOUNDRY -> CHAPTER_3_TECH_LAB
                GameChapter.PHANTOM_RIFT -> CHAPTER_4_PHASE_RIFT
                GameChapter.THRONE_OF_ABYSS -> CHAPTER_5_ABYSS
                GameChapter.ENDLESS -> CHAPTER_5_ABYSS
            }
        }
    }
}

/**
 * Pre-baked neon bitmap sprite cache (v8.4).
 * Renders rigid vector silhouettes, 7 procedural backgrounds, and 21 Hero/Boss PFPs ONCE.
 * Zero BlurMaskFilter or Bitmap allocations ever occur inside onDraw().
 */
class SpriteCache {

    companion object {
        const val SKIN_SIZE = 96
        const val ENEMY_SIZE = 96
        const val BOSS_SIZE = 192
        const val XP_ORB_SIZE = 36
        const val BG_SIZE = 512
        const val INNER_CORE_COLOR = 0xFFF4FAFF.toInt()

        fun enemySilhouetteId(type: EnemyType): String = when (type) {
            EnemyType.SWARMER -> "E1_SWARMER_ARROWHEAD"
            EnemyType.SPITTER -> "E1_SPITTER_FUNNEL"
            EnemyType.BRUTE -> "E1_BRUTE_HEX_SHOULDERS"
            EnemyType.VOLATILE_RUNNER -> "E1_VOLATILE_NAVAL_MINE"
            EnemyType.LASER_SNIPER -> "E2_SNIPER_LONG_BARREL"
            EnemyType.SHIELD_LANCER -> "E2_LANCER_BUCKLER"
            EnemyType.MINE_LAYER -> "E2_MINELAYER_CARRIER"
            EnemyType.FIELD_MEDIC -> "E2_MEDIC_CROSS"
            EnemyType.MITOSIS_SPLITTER -> "E3_MITOSIS_DUMBBELL"
            EnemyType.STRIKER_DRONE -> "E3_DRONE_XQUAD"
            EnemyType.ARC_PYLON -> "E3_PYLON_3PRONG"
            EnemyType.MICRO_MISSILE_MECH -> "E3_MECH_MISSILE_PODS"
            EnemyType.BLINK_STALKER -> "E4_BLINK_DIAMOND_ECHO"
            EnemyType.CLOAK_PHANTOM -> "E4_CLOAK_CRESCENT"
            EnemyType.GRAVITY_ANCHOR -> "E4_GRAVITY_3HOOKS"
            EnemyType.RING_CASTER -> "E4_RING_TORUS"
            EnemyType.ABYSSAL_VANGUARD -> "E5_VANGUARD_HORNED_SPEAR"
            EnemyType.VOID_RAILGUNNER -> "E5_RAILGUNNER_H_TWIN"
            EnemyType.RIFT_SUMMONER -> "E5_SUMMONER_PYRAMID_ORBS"
            EnemyType.OBLIVION_REAVER -> "E5_REAVER_SCYTHE_WINGS"
            EnemyType.MINI_BOSS -> "UTIL_MINI_BOSS"
            EnemyType.MEGA_BOSS -> "UTIL_MEGA_BOSS"
            EnemyType.TREASURE_DRONE -> "UTIL_TREASURE_DRONE"
        }
    }

    private val skinBitmaps = EnumMap<ShipSkin, Bitmap>(ShipSkin::class.java)
    private val enemyBitmaps = EnumMap<EnemyType, Bitmap>(EnemyType::class.java)
    private val bossBitmaps = EnumMap<BossArchetype, Bitmap>(BossArchetype::class.java)
    private val heroPortraits = EnumMap<HeroClass, Bitmap>(HeroClass::class.java)
    private val bossPortraits = EnumMap<BossArchetype, Bitmap>(BossArchetype::class.java)
    private val envBitmaps = EnumMap<BgEnvironment, Bitmap>(BgEnvironment::class.java)
    private val xpBitmaps = Array<Bitmap?>(3) { null }

    private var baked = false

    fun ensureBaked() {
        if (baked) return
        baked = true

        val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = INNER_CORE_COLOR
        }
        val path = Path()
        val rect = RectF()
        val canvas = Canvas()

        for (skin in ShipSkin.entries) {
            skinBitmaps[skin] = bakeSkin(skin, canvas, bloomPaint, fillPaint, strokePaint, corePaint, path, rect)
        }
        for (enemy in EnemyType.entries) {
            enemyBitmaps[enemy] = bakeEnemy(enemy, canvas, bloomPaint, fillPaint, strokePaint, corePaint, path, rect)
        }
        for (boss in BossArchetype.entries) {
            bossBitmaps[boss] = bakeBoss(boss, canvas, bloomPaint, fillPaint, strokePaint, corePaint, path)
            bossPortraits[boss] = PortraitRenderer.bakeBossPortrait(boss)
        }
        for (hc in HeroClass.entries) {
            heroPortraits[hc] = PortraitRenderer.bakeHeroPortrait(hc)
        }
        for (env in BgEnvironment.entries) {
            envBitmaps[env] = bakeEnvironment(env, canvas, fillPaint, strokePaint, path)
        }
        val xpColors = intArrayOf(0xFF06B6D4.toInt(), 0xFF10B981.toInt(), 0xFFFACC15.toInt())
        for (tier in 0 until 3) {
            xpBitmaps[tier] = bakeXpOrb(xpColors[tier], canvas, bloomPaint, fillPaint, corePaint)
        }
    }

    fun getHeroPortrait(hc: HeroClass): Bitmap {
        ensureBaked()
        return heroPortraits[hc] ?: heroPortraits.values.first()
    }

    fun getBossPortrait(arch: BossArchetype): Bitmap {
        ensureBaked()
        return bossPortraits[arch] ?: bossPortraits.values.first()
    }

    fun getEnvironmentBitmap(env: BgEnvironment): Bitmap {
        ensureBaked()
        return envBitmaps[env] ?: envBitmaps.values.first()
    }

    fun getSkinBitmap(skin: ShipSkin): Bitmap {
        ensureBaked()
        return skinBitmaps[skin] ?: skinBitmaps.values.first()
    }

    fun getEnemyBitmap(type: EnemyType): Bitmap {
        ensureBaked()
        return enemyBitmaps[type] ?: enemyBitmaps.values.first()
    }

    fun getBossBitmap(archetype: BossArchetype): Bitmap {
        ensureBaked()
        return bossBitmaps[archetype] ?: bossBitmaps.values.first()
    }

    fun getXpOrbBitmap(tier: Int): Bitmap {
        ensureBaked()
        val idx = tier.coerceIn(0, 2)
        return xpBitmaps[idx] ?: xpBitmaps[0]!!
    }

    fun memoryBudgetBytes(): Long {
        var total = 0L
        for (b in skinBitmaps.values) total += b.allocationByteCount.toLong()
        for (b in enemyBitmaps.values) total += b.allocationByteCount.toLong()
        for (b in bossBitmaps.values) total += b.allocationByteCount.toLong()
        for (b in xpBitmaps) if (b != null) total += b.allocationByteCount.toLong()
        return total
    }

    fun release() {
        for (b in skinBitmaps.values) if (!b.isRecycled) b.recycle()
        for (b in enemyBitmaps.values) if (!b.isRecycled) b.recycle()
        for (b in bossBitmaps.values) if (!b.isRecycled) b.recycle()
        for (i in xpBitmaps.indices) {
            val b = xpBitmaps[i]
            if (b != null && !b.isRecycled) b.recycle()
            xpBitmaps[i] = null
        }
        skinBitmaps.clear()
        enemyBitmaps.clear()
        bossBitmaps.clear()
        baked = false
    }

    private fun bakeSkin(
        skin: ShipSkin,
        canvas: Canvas,
        bloomPaint: Paint,
        fillPaint: Paint,
        strokePaint: Paint,
        corePaint: Paint,
        path: Path,
        rect: RectF
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SKIN_SIZE, SKIN_SIZE, Bitmap.Config.ARGB_8888)
        canvas.setBitmap(bmp)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val cx = SKIN_SIZE * 0.5f
        val cy = SKIN_SIZE * 0.5f
        canvas.save()
        canvas.translate(cx, cy)

        // Rigid hull pointing right (+X)
        path.reset()
        path.moveTo(26f, 0f)
        path.lineTo(-14f, 18f)
        path.lineTo(-8f, 5f)
        path.lineTo(-20f, 0f)
        path.lineTo(-8f, -5f)
        path.lineTo(-14f, -18f)
        path.close()

        // Outer neon bloom (baked once)
        bloomPaint.color = skin.primaryColor
        bloomPaint.maskFilter = BlurMaskFilter(11f, BlurMaskFilter.Blur.OUTER)
        canvas.drawPath(path, bloomPaint)
        bloomPaint.maskFilter = null

        // Main hull fill & crisp rim
        fillPaint.color = 0xFF10192D.toInt()
        canvas.drawPath(path, fillPaint)
        strokePaint.color = skin.primaryColor
        strokePaint.strokeWidth = 2.8f
        canvas.drawPath(path, strokePaint)

        // Skin accent wings
        strokePaint.color = skin.trailColor
        strokePaint.strokeWidth = 2.0f
        when (skin) {
            ShipSkin.CYBER_SAMURAI -> {
                canvas.drawLine(-10f, -20f, 12f, -10f, strokePaint)
                canvas.drawLine(-10f, 20f, 12f, 10f, strokePaint)
            }
            ShipSkin.PLASMA_ANGEL -> {
                rect.set(-24f, -24f, 24f, 24f)
                canvas.drawArc(rect, -135f, 90f, false, strokePaint)
                canvas.drawArc(rect, 45f, 90f, false, strokePaint)
            }
            ShipSkin.GOLDEN_SOVEREIGN, ShipSkin.UNMATCHED_TITAN -> {
                canvas.drawCircle(0f, 0f, 24f, strokePaint)
            }
            else -> Unit
        }

        // Bright off-white inner core (#F4FAFF)
        path.reset()
        path.moveTo(16f, 0f)
        path.lineTo(1f, 6f)
        path.lineTo(-5f, 0f)
        path.lineTo(1f, -6f)
        path.close()
        canvas.drawPath(path, corePaint)

        canvas.restore()
        return bmp
    }

    private fun bakeEnemy(
        type: EnemyType,
        canvas: Canvas,
        bloomPaint: Paint,
        fillPaint: Paint,
        strokePaint: Paint,
        corePaint: Paint,
        path: Path,
        rect: RectF
    ): Bitmap {
        val bmp = Bitmap.createBitmap(ENEMY_SIZE, ENEMY_SIZE, Bitmap.Config.ARGB_8888)
        canvas.setBitmap(bmp)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val cx = ENEMY_SIZE * 0.5f
        val cy = ENEMY_SIZE * 0.5f
        val r = 24f
        canvas.save()
        canvas.translate(cx, cy)

        // Build each of the 20 Era Enemies with an unmistakable unique silhouette
        path.reset()
        when (type) {
            // Ch.1
            EnemyType.SWARMER -> { // Sleek 3-pronged swept insect arrowhead
                path.moveTo(r * 1.15f, 0f); path.lineTo(-r * 0.85f, r * 0.78f)
                path.lineTo(-r * 0.35f, 0f); path.lineTo(-r * 0.85f, -r * 0.78f); path.close()
            }
            EnemyType.SPITTER -> { // Pear/funnel cannon mouth + glowing rear sac
                path.moveTo(r * 1.05f, -r * 0.25f); path.lineTo(r * 1.05f, r * 0.25f)
                path.lineTo(0f, r * 0.45f); path.lineTo(-r * 0.8f, r * 0.75f)
                path.lineTo(-r * 1.05f, 0f); path.lineTo(-r * 0.8f, -r * 0.75f)
                path.lineTo(0f, -r * 0.45f); path.close()
            }
            EnemyType.BRUTE -> { // Wide heavy hexagon with flat armored shoulders
                path.moveTo(r * 0.75f, -r * 0.85f); path.lineTo(r * 1.05f, 0f)
                path.lineTo(r * 0.75f, r * 0.85f); path.lineTo(-r * 0.75f, r * 0.95f)
                path.lineTo(-r * 1.0f, 0f); path.lineTo(-r * 0.75f, -r * 0.95f); path.close()
            }
            EnemyType.VOLATILE_RUNNER -> { // Spiked naval-mine star with pulsing orange core
                buildStarOrPoly(path, 16, r * 1.18f, r * 0.54f)
            }
            // Ch.2
            EnemyType.LASER_SNIPER -> { // Elongated narrow rail-hull + long protruding rifle barrel
                path.moveTo(r * 1.45f, -3.5f); path.lineTo(r * 1.45f, 3.5f)
                path.lineTo(r * 0.1f, 5f); path.lineTo(-r * 0.95f, r * 0.48f)
                path.lineTo(-r * 0.75f, 0f); path.lineTo(-r * 0.95f, -r * 0.48f)
                path.lineTo(r * 0.1f, -5f); path.close()
            }
            EnemyType.SHIELD_LANCER -> { // Compact rectangle behind wide curved front buckler shield
                path.addRect(-r * 0.7f, -r * 0.45f, r * 0.2f, r * 0.45f, Path.Direction.CW)
            }
            EnemyType.MINE_LAYER -> { // Wide square carrier with rear drop chute & 4 side struts
                path.addRect(-r * 0.72f, -r * 0.72f, r * 0.72f, r * 0.72f, Path.Direction.CW)
            }
            EnemyType.FIELD_MEDIC -> { // Geometric medical cross +
                val w = r * 0.34f; val l = r * 0.96f
                path.moveTo(-w, -l); path.lineTo(w, -l); path.lineTo(w, -w); path.lineTo(l, -w)
                path.lineTo(l, w); path.lineTo(w, w); path.lineTo(w, l); path.lineTo(-w, l)
                path.lineTo(-w, w); path.lineTo(-l, w); path.lineTo(-l, -w); path.lineTo(-w, -w); path.close()
            }
            // Ch.3
            EnemyType.MITOSIS_SPLITTER -> { // Twin fused figure-8 / dumbbell cells
                path.addCircle(-r * 0.45f, 0f, r * 0.56f, Path.Direction.CW)
                path.addCircle(r * 0.45f, 0f, r * 0.56f, Path.Direction.CW)
            }
            EnemyType.STRIKER_DRONE -> { // X-Quad 4-arm quadcopter
                for (i in 0 until 4) {
                    val a = i * (PI.toFloat() / 2f) + PI.toFloat() / 4f
                    path.addCircle(cos(a) * r * 0.85f, sin(a) * r * 0.85f, r * 0.36f, Path.Direction.CW)
                }
                path.addCircle(0f, 0f, r * 0.42f, Path.Direction.CW)
            }
            EnemyType.ARC_PYLON -> { // Vertical octagonal tower with 3 protruding electric prongs
                buildStarOrPoly(path, 8, r * 0.78f, r * 0.78f)
            }
            EnemyType.MICRO_MISSILE_MECH -> { // Dual-shouldered chassis with 2 rectangular side missile pods
                path.addRect(-r * 0.55f, -r * 0.5f, r * 0.55f, r * 0.5f, Path.Direction.CW)
                path.addRect(-r * 0.45f, -r * 1.02f, r * 0.45f, -r * 0.62f, Path.Direction.CW)
                path.addRect(-r * 0.45f, r * 0.62f, r * 0.45f, r * 1.02f, Path.Direction.CW)
            }
            // Ch.4
            EnemyType.BLINK_STALKER -> { // Sharp forward-tilted diamond blade
                path.moveTo(r * 1.25f, 0f); path.lineTo(0f, r * 0.55f)
                path.lineTo(-r * 0.95f, 0f); path.lineTo(0f, -r * 0.55f); path.close()
            }
            EnemyType.CLOAK_PHANTOM -> { // Crescent spectral cloak with tattered tail
                path.moveTo(r * 0.9f, 0f); path.lineTo(-r * 0.3f, r * 0.95f)
                path.lineTo(-r * 0.95f, r * 0.4f); path.lineTo(-r * 0.35f, 0f)
                path.lineTo(-r * 0.95f, -r * 0.4f); path.lineTo(-r * 0.3f, -r * 0.95f); path.close()
            }
            EnemyType.GRAVITY_ANCHOR -> { // Dark core + 3 inward-curving hooks
                path.addCircle(0f, 0f, r * 0.52f, Path.Direction.CW)
            }
            EnemyType.RING_CASTER -> { // Hollow segmented geometric torus
                path.fillType = Path.FillType.EVEN_ODD
                path.addCircle(0f, 0f, r * 0.98f, Path.Direction.CW)
                path.addCircle(0f, 0f, r * 0.48f, Path.Direction.CW)
            }
            // Ch.5
            EnemyType.ABYSSAL_VANGUARD -> { // Heavy armored spearhead with twin side horns
                path.moveTo(r * 1.2f, 0f); path.lineTo(r * 0.1f, r * 0.92f)
                path.lineTo(-r * 0.95f, r * 0.55f); path.lineTo(-r * 0.65f, 0f)
                path.lineTo(-r * 0.95f, -r * 0.55f); path.lineTo(r * 0.1f, -r * 0.92f); path.close()
            }
            EnemyType.VOID_RAILGUNNER -> { // H-shaped twin-rail chassis with 2 parallel sniper barrels
                path.addRect(-r * 0.55f, -r * 0.38f, r * 0.35f, r * 0.38f, Path.Direction.CW)
                path.addRect(-r * 0.85f, -r * 0.85f, r * 1.25f, -r * 0.48f, Path.Direction.CW)
                path.addRect(-r * 0.85f, r * 0.48f, r * 1.25f, r * 0.85f, Path.Direction.CW)
            }
            EnemyType.RIFT_SUMMONER -> { // Inverted pyramid
                path.moveTo(r * 0.95f, -r * 0.85f); path.lineTo(r * 0.95f, r * 0.85f)
                path.lineTo(-r * 0.95f, 0f); path.close()
            }
            EnemyType.OBLIVION_REAVER -> { // Aggressive winged hull with twin long scythe-blades
                path.moveTo(r * 1.25f, -r * 0.45f); path.lineTo(r * 0.5f, 0f); path.lineTo(r * 1.25f, r * 0.45f)
                path.lineTo(-r * 0.4f, r * 1.05f); path.lineTo(-r * 1.1f, r * 0.35f)
                path.lineTo(-r * 0.55f, 0f); path.lineTo(-r * 1.1f, -r * 0.35f); path.lineTo(-r * 0.4f, -r * 1.05f); path.close()
            }
            else -> buildStarOrPoly(path, 6, r, r * 0.72f)
        }

        bloomPaint.color = type.color
        bloomPaint.maskFilter = BlurMaskFilter(10f, BlurMaskFilter.Blur.OUTER)
        canvas.drawPath(path, bloomPaint)
        bloomPaint.maskFilter = null

        fillPaint.color = 0xFF141B2D.toInt()
        canvas.drawPath(path, fillPaint)
        strokePaint.color = type.color
        strokePaint.strokeWidth = 2.8f
        canvas.drawPath(path, strokePaint)

        // Extra silhouette accents baked into Bitmap
        when (type) {
            EnemyType.SHIELD_LANCER -> {
                rect.set(r * 0.05f, -r * 0.95f, r * 0.95f, r * 0.95f)
                strokePaint.color = INNER_CORE_COLOR
                canvas.drawArc(rect, -70f, 140f, false, strokePaint)
            }
            EnemyType.ARC_PYLON -> {
                for (p in 0 until 3) {
                    val pa = p * (2f * PI.toFloat() / 3f)
                    canvas.drawLine(cos(pa) * r * 0.6f, sin(pa) * r * 0.6f, cos(pa) * r * 1.22f, sin(pa) * r * 1.22f, strokePaint)
                }
            }
            EnemyType.GRAVITY_ANCHOR -> {
                for (h in 0 until 3) {
                    val ha = h * (2f * PI.toFloat() / 3f)
                    rect.set(-r * 1.05f, -r * 1.05f, r * 1.05f, r * 1.05f)
                    canvas.drawArc(rect, Math.toDegrees(ha.toDouble()).toFloat(), 55f, false, strokePaint)
                }
            }
            EnemyType.RIFT_SUMMONER -> {
                canvas.drawCircle(-r * 0.6f, -r * 0.8f, 5f, corePaint)
                canvas.drawCircle(-r * 0.6f, r * 0.8f, 5f, corePaint)
            }
            EnemyType.FIELD_MEDIC -> {
                strokePaint.color = 0xFF10B981.toInt()
                canvas.drawCircle(0f, 0f, r * 1.15f, strokePaint)
            }
            else -> Unit
        }

        // Bright off-white inner core (or fiery orange for Volatile Runner)
        if (type == EnemyType.VOLATILE_RUNNER) {
            fillPaint.color = 0xFFFF7A00.toInt()
            canvas.drawCircle(0f, 0f, 7.5f, fillPaint)
        } else if (type != EnemyType.RING_CASTER) {
            canvas.drawCircle(0f, 0f, 5.5f, corePaint)
        }

        canvas.restore()
        return bmp
    }

    private fun bakeBoss(
        archetype: BossArchetype,
        canvas: Canvas,
        bloomPaint: Paint,
        fillPaint: Paint,
        strokePaint: Paint,
        corePaint: Paint,
        path: Path
    ): Bitmap {
        val bmp = Bitmap.createBitmap(BOSS_SIZE, BOSS_SIZE, Bitmap.Config.ARGB_8888)
        canvas.setBitmap(bmp)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val cx = BOSS_SIZE * 0.5f
        val cy = BOSS_SIZE * 0.5f
        canvas.save()
        canvas.translate(cx, cy)

        val points = 6 + (archetype.ordinal % 5)
        buildStarOrPoly(path, points * 2, 58f, 38f)

        bloomPaint.color = archetype.color
        bloomPaint.maskFilter = BlurMaskFilter(18f, BlurMaskFilter.Blur.OUTER)
        canvas.drawPath(path, bloomPaint)
        bloomPaint.maskFilter = null

        fillPaint.color = 0xFF12182B.toInt()
        canvas.drawPath(path, fillPaint)
        strokePaint.color = archetype.color
        strokePaint.strokeWidth = 4.0f
        canvas.drawPath(path, strokePaint)

        // Inner armor ring + #F4FAFF core
        canvas.drawCircle(0f, 0f, 24f, strokePaint)
        canvas.drawCircle(0f, 0f, 11f, corePaint)

        canvas.restore()
        return bmp
    }

    private fun bakeXpOrb(
        color: Int,
        canvas: Canvas,
        bloomPaint: Paint,
        fillPaint: Paint,
        corePaint: Paint
    ): Bitmap {
        val bmp = Bitmap.createBitmap(XP_ORB_SIZE, XP_ORB_SIZE, Bitmap.Config.ARGB_8888)
        canvas.setBitmap(bmp)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val c = XP_ORB_SIZE * 0.5f
        bloomPaint.color = color
        bloomPaint.maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.OUTER)
        canvas.drawCircle(c, c, 8f, bloomPaint)
        bloomPaint.maskFilter = null

        fillPaint.color = color
        canvas.drawCircle(c, c, 7f, fillPaint)
        canvas.drawCircle(c, c, 3.2f, corePaint)
        return bmp
    }

    private fun buildStarOrPoly(path: Path, count: Int, outerR: Float, innerR: Float) {
        path.reset()
        for (i in 0 until count) {
            val a = i * (2f * PI.toFloat() / count)
            val rad = if (i % 2 == 0) outerR else innerR
            val px = cos(a) * rad
            val py = sin(a) * rad
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
    }

    private fun bakeEnvironment(
        env: BgEnvironment,
        canvas: Canvas,
        fill: Paint,
        stroke: Paint,
        path: Path
    ): Bitmap {
        val bmp = Bitmap.createBitmap(BG_SIZE, BG_SIZE, Bitmap.Config.RGB_565)
        canvas.setBitmap(bmp)
        val s = BG_SIZE.toFloat()

        when (env) {
            BgEnvironment.CHAPTER_1_SWARM -> {
                canvas.drawColor(0xFF090F1C.toInt())
                // Warship deck plating & beveled steel seams
                stroke.color = 0xFF162338.toInt(); stroke.strokeWidth = 2f
                for (i in 0..4) {
                    val p = i * (s / 4f)
                    canvas.drawLine(p, 0f, p, s, stroke)
                    canvas.drawLine(0f, p, s, p, stroke)
                }
                // Bolted corner plates & recessed vents
                fill.color = 0xFF111B2E.toInt()
                canvas.drawRect(24f, 24f, 112f, 68f, fill)
                canvas.drawRect(s - 112f, s - 68f, s - 24f, s - 24f, fill)
                stroke.color = 0x3300E5FF; stroke.strokeWidth = 2.5f
                canvas.drawLine(0f, s * 0.5f, s, s * 0.5f, stroke)
            }
            BgEnvironment.CHAPTER_2_SNIPER_BRIDGE -> {
                canvas.drawColor(0xFF080E1A.toInt())
                // Gunmetal platform + calibration grid ticks
                fill.color = 0xFF10192B.toInt()
                canvas.drawRect(0f, 32f, s, s - 32f, fill)
                stroke.color = 0x2238BDF8; stroke.strokeWidth = 1.5f
                for (i in 0..8) {
                    val p = i * (s / 8f)
                    canvas.drawLine(p, 32f, p, s - 32f, stroke)
                }
                stroke.color = 0x4438BDF8; stroke.strokeWidth = 2f
                canvas.drawCircle(s * 0.5f, s * 0.5f, 140f, stroke)
            }
            BgEnvironment.CHAPTER_3_TECH_LAB -> {
                canvas.drawColor(0xFF071219.toInt())
                // Recessed reactor pipes & emerald replication cells
                stroke.color = 0x2810B981; stroke.strokeWidth = 8f
                canvas.drawLine(0f, s * 0.25f, s, s * 0.25f, stroke)
                canvas.drawLine(0f, s * 0.75f, s, s * 0.75f, stroke)
                fill.color = 0x1E10B981
                canvas.drawRect(64f, 64f, s - 64f, s - 64f, fill)
                stroke.color = 0x3300FF9C; stroke.strokeWidth = 2f
                canvas.drawRect(64f, 64f, s - 64f, s - 64f, stroke)
            }
            BgEnvironment.CHAPTER_4_PHASE_RIFT -> {
                canvas.drawColor(0xFF0B0A1F.toInt())
                // Cosmic nebula chasm + hexagonal slabs + temporal rift fractures
                fill.color = 0x1A6366F1
                canvas.drawCircle(s * 0.5f, s * 0.5f, 210f, fill)
                stroke.color = 0x33818CF8; stroke.strokeWidth = 2f
                buildStarOrPoly(path, 6, 180f, 180f)
                canvas.save(); canvas.translate(s * 0.5f, s * 0.5f); canvas.drawPath(path, stroke); canvas.restore()
                stroke.color = 0x44C084FC; stroke.strokeWidth = 2.5f
                canvas.drawLine(40f, 90f, 210f, 240f, stroke)
                canvas.drawLine(210f, 240f, 440f, 380f, stroke)
            }
            BgEnvironment.CHAPTER_5_ABYSS -> {
                canvas.drawColor(0xFF0A0614.toInt())
                // Concentric geometric circuit runes around muted deep violet void core
                stroke.color = 0x33A855F7; stroke.strokeWidth = 2.2f
                canvas.drawCircle(s * 0.5f, s * 0.5f, 220f, stroke)
                canvas.drawCircle(s * 0.5f, s * 0.5f, 140f, stroke)
                fill.color = 0x22C832FF
                canvas.drawCircle(s * 0.5f, s * 0.5f, 70f, fill)
            }
            BgEnvironment.VOID_BASTION -> {
                // Twilight cyber sky + armored bridge deck
                fill.color = 0xFF0A0F1E.toInt(); canvas.drawRect(0f, 0f, s, s * 0.35f, fill)
                fill.color = 0xFF151D2E.toInt(); canvas.drawRect(0f, s * 0.35f, s, s, fill)
                stroke.color = 0x3300E5FF; stroke.strokeWidth = 2f
                canvas.drawLine(0f, s * 0.35f, s, s * 0.35f, stroke)
            }
            BgEnvironment.BOSS_RUSH_ARENA -> {
                canvas.drawColor(0xFF070A14.toInt())
                // Circular obsidian-and-steel duel arena platform
                fill.color = 0xFF111829.toInt()
                canvas.drawCircle(s * 0.5f, s * 0.5f, s * 0.44f, fill)
                stroke.color = 0x4400E5FF; stroke.strokeWidth = 2.5f
                canvas.drawCircle(s * 0.5f, s * 0.5f, s * 0.44f, stroke)
                canvas.drawCircle(s * 0.5f, s * 0.5f, s * 0.28f, stroke)
            }
        }
        return bmp
    }
}
