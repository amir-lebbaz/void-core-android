package com.unexus.voidcore

import android.graphics.Bitmap
import android.graphics.Canvas
import com.unexus.voidcore.game.ArenaProp
import com.unexus.voidcore.game.Enemy
import com.unexus.voidcore.game.EnemyBullet
import com.unexus.voidcore.game.EnemyType
import com.unexus.voidcore.game.FloatingText
import com.unexus.voidcore.game.GameEngine
import com.unexus.voidcore.game.GridRipple
import com.unexus.voidcore.game.LightningArc
import com.unexus.voidcore.game.MysteryWeapon
import com.unexus.voidcore.game.Particle
import com.unexus.voidcore.game.Pickup
import com.unexus.voidcore.game.ProceduralAudio
import com.unexus.voidcore.game.Projectile
import com.unexus.voidcore.game.PropType
import com.unexus.voidcore.game.RailBeam
import com.unexus.voidcore.game.ScorchDecal
import com.unexus.voidcore.game.UpgradeSystem
import com.unexus.voidcore.game.VectorRenderer
import com.unexus.voidcore.game.WeaponEvolution
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShowcaseScreenshotTest {

    private fun resolveScreenshotsDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val root = if (cwd.name == "app") cwd.parentFile else cwd
        val dir = File(root, "screenshots")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    @Test
    fun generateShowcaseScreenshots() {
        val context = RuntimeEnvironment.getApplication()
        val audio = ProceduralAudio(context)
        val upgrades = UpgradeSystem(context)
        val renderer = VectorRenderer()
        val outDir = resolveScreenshotsDir()

        // 1. Intense mid-wave combat (1080x1920)
        run {
            val engine = GameEngine(upgrades, audio)
            engine.viewWidth = 1080f
            engine.viewHeight = 1920f
            engine.startNewRun()
            engine.wave = 4
            engine.level = 9
            engine.kills = 142
            engine.runGold = 385
            engine.xp = 135
            engine.xpToNext = 180
            engine.comboCount = 14
            engine.overdriveTimer = 3.6f
            engine.overdriveMeter = 72f
            engine.playerAngle = -0.9f
            engine.cannonAngle = -1.2f
            engine.cannonRecoil = 0.6f
            engine.muzzleFlashTimer = 0.04f
            engine.shieldActive = true
            engine.evolvedWeapons.add(WeaponEvolution.SAWSTORM)
            engine.evolvedWeapons.add(WeaponEvolution.TESLA_STORM)
            engine.activeWeapons[MysteryWeapon.PLASMA_AURA] = 3
            engine.auraRadius = 210f

            // Populate diverse articulated enemies
            engine.enemies.add(Enemy(1, EnemyType.SWARMER, -160f, -260f, 30f, 40f, 165f, 20f).apply { angle = 0.9f })
            engine.enemies.add(Enemy(2, EnemyType.SWARMER, -95f, -310f, 35f, 40f, 165f, 20f).apply { angle = 1.1f; hitFlash = 0.05f })
            engine.enemies.add(Enemy(3, EnemyType.DASHER, 220f, -220f, 60f, 60f, 125f, 24f).apply {
                actionState = 1; stateTimer = 0.25f; targetX = 10f; targetY = -10f; angle = 2.4f
            })
            engine.enemies.add(Enemy(4, EnemyType.TANK, -240f, 180f, 90f, 220f, 75f, 38f).apply {
                angle = -0.6f
                isElite = true
            })
            engine.enemies.add(Enemy(5, EnemyType.SPLITTER, 210f, 210f, 75f, 90f, 110f, 28f).apply {
                spawnAnim = 0.22f
            })
            engine.scorchDecals.add(ScorchDecal(-120f, -180f, 54f, 0xFFFB923C.toInt(), 3.2f, 4.2f))
            engine.enemies.add(Enemy(6, EnemyType.SHIELDBEARER, 40f, -390f, 90f, 110f, 95f, 27f).apply { shieldAngle = 1.57f })
            engine.enemies.add(Enemy(7, EnemyType.SNIPER, -310f, -90f, 50f, 60f, 95f, 23f).apply { shootCooldown = 0.25f })

            engine.arenaProps.add(ArenaProp(1, PropType.PLASMA_BARREL, 150f, -60f))
            engine.projectiles.add(Projectile(20f, -55f, 240f, -700f, 48f, 9f, 1, 0, true, color = 0xFFF59E0B.toInt()))
            engine.projectiles.add(Projectile(-25f, -75f, -180f, -720f, 32f, 7f, 1, 0, false, color = 0xFF06B6D4.toInt()))
            engine.lightningArcs.add(LightningArc(listOf(0f to 0f, -160f to -260f, -95f to -310f, 40f to -390f), color = 0xFFF59E0B.toInt()))
            engine.pickups.add(Pickup(-110f, 120f, isGold = false, value = 5))
            engine.pickups.add(Pickup(95f, 140f, isGold = true, value = 10))
            engine.floatingTexts.add(FloatingText(-95f, -345f, -60f, "148!", 0xFFF59E0B.toInt(), 0.45f, 0.55f, true))
            engine.floatingTexts.add(FloatingText(210f, 170f, -60f, "64", 0xFFFFFFFF.toInt(), 0.45f, 0.55f, false))
            engine.particles.add(Particle(-160f, -260f, 0f, 0f, 110f, 0xFFF59E0B.toInt(), 0.22f, 0.35f, isRing = true))
            engine.gridRipples.add(GridRipple(0f, 0f, 280f, 0.25f, 0.42f))

            val bmp = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            renderer.renderWorld(canvas, engine, 1080f, 1920f, 1.4f)
            renderer.renderJoystick(canvas, true, 240f, 1540f, 295f, 1470f)
            renderer.renderDashButton(canvas, engine, 1080f, 1920f)
            renderer.renderHud(canvas, engine, 1080f, 42f, audio)

            val f1 = File(outDir, "void-core-1-combat.png")
            FileOutputStream(f1).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue(f1.exists() && f1.length() > 10_000L)
        }

        // 2. Mega-Boss Encounter (1080x1920)
        run {
            val engine = GameEngine(upgrades, audio)
            engine.viewWidth = 1080f
            engine.viewHeight = 1920f
            engine.startNewRun()
            engine.wave = 10
            engine.level = 16
            engine.kills = 418
            engine.runGold = 1240
            engine.xp = 90
            engine.xpToNext = 240
            engine.comboCount = 7
            engine.dashCooldown = 1.4f
            engine.playerX = 0f
            engine.playerY = 220f
            engine.camX = 0f
            engine.camY = 0f
            engine.playerAngle = -1.57f
            engine.cannonAngle = -1.57f
            engine.evolvedWeapons.add(WeaponEvolution.VOID_LASER)

            val boss = Enemy(100, EnemyType.MEGA_BOSS, 0f, -320f, 1950f, 4900f, 72f, 76f).apply {
                enraged = true
                displayHp = 2700f
                angle = 0.65f
                cannonRecoil = 0.7f
            }
            engine.enemies.add(boss)
            engine.enemies.add(Enemy(101, EnemyType.BOMBER, -220f, 40f, 80f, 80f, 135f, 24f).apply {
                actionState = 1; stateTimer = 0.30f
            })
            engine.enemies.add(Enemy(102, EnemyType.SWARMER, 250f, -60f, 45f, 45f, 165f, 20f).apply { angle = 2.1f })

            engine.railBeams.add(RailBeam(0f, 220f, 0f, -720f, life = 0.24f, isVoidLaser = true))
            for (k in 0 until 8) {
                val a = k * (Math.PI.toFloat() / 4f) + 0.3f
                engine.enemyBullets.add(EnemyBullet(Math.cos(a.toDouble()).toFloat() * 190f, -320f + Math.sin(a.toDouble()).toFloat() * 190f, 0f, 0f, 20f, 11f))
            }
            engine.particles.add(Particle(0f, -320f, 0f, 0f, 260f, 0xFFEF4444.toInt(), 0.24f, 0.40f, isRing = true))
            engine.gridRipples.add(GridRipple(0f, -320f, 380f, 0.24f, 0.42f))
            engine.floatingTexts.add(FloatingText(0f, -410f, -60f, "420!", 0xFFF59E0B.toInt(), 0.45f, 0.55f, true))

            val bmp = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            renderer.renderWorld(canvas, engine, 1080f, 1920f, 2.8f)
            renderer.renderDashButton(canvas, engine, 1080f, 1920f)
            renderer.renderHud(canvas, engine, 1080f, 42f, audio)

            val f2 = File(outDir, "void-core-2-boss.png")
            FileOutputStream(f2).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue(f2.exists() && f2.length() > 10_000L)
        }

        audio.release()
    }
}
