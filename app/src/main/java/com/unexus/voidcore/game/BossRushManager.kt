package com.unexus.voidcore.game

import android.content.Context
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import kotlin.math.floor
import kotlin.math.min

/**
 * 1v1 Boss Rush ("Void Instinct") + 120ms Perfect Dodge + Zero-GC FloatArray Ghost Replay.
 * Memory budget: 2 x FloatArray(1800 * 4) = 57.6 KB static pre-allocated RAM.
 */
class BossRushManager(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "void_boss_rush_v1"
        private const val KEY_GHOST_ENABLED = "ghost_enabled"
        const val SAMPLE_INTERVAL = 0.1f // 10 Hz
        const val MAX_FRAMES = 1800 // 3 minutes @ 10 Hz
        const val STRIDE = 4 // x, y, angle, isDashing
        const val PERFECT_DODGE_WINDOW_SEC = 0.120f // 120ms
        const val BULLET_TIME_DURATION_SEC = 0.35f
        const val BULLET_TIME_SCALE = 0.25f
    }

    var active = false
    var isGauntlet = false
    var currentBossIndex = 0
    var currentBoss: BossArchetype = BossArchetype.JUGGERNAUT
    var trialElapsed = 0f
    var perfectDodgeCount = 0

    // Pre-allocated Zero-GC Ghost Buffers (57.6 KB total)
    private val recordBuf = FloatArray(MAX_FRAMES * STRIDE)
    private var recordFrames = 0
    private var sampleAccum = 0f

    private val playbackBuf = FloatArray(MAX_FRAMES * STRIDE)
    private var playbackFrames = 0

    var ghostEnabled: Boolean = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getBoolean(KEY_GHOST_ENABLED, true)
        private set

    var ghostX = 0f
    var ghostY = 0f
    var ghostAngle = 0f
    var ghostDashing = false
    var hasGhostData = false
        private set

    fun toggleGhost(): Boolean {
        ghostEnabled = !ghostEnabled
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_GHOST_ENABLED, ghostEnabled).apply()
        return ghostEnabled
    }

    fun startTrial(boss: BossArchetype, gauntlet: Boolean) {
        active = true
        isGauntlet = gauntlet
        currentBoss = boss
        currentBossIndex = boss.ordinal
        trialElapsed = 0f
        perfectDodgeCount = 0
        recordFrames = 0
        sampleAccum = 0f
        loadGhost(boss)
    }

    fun stop() {
        active = false
    }

    fun getBestTime(boss: BossArchetype): Float {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getFloat("best_time_${boss.name}", -1f)
    }

    fun liveSplitDelta(): Float? {
        val best = getBestTime(currentBoss)
        if (best <= 0f) return null
        return trialElapsed - best
    }

    fun recordSample(dt: Float, x: Float, y: Float, angle: Float, isDashing: Boolean) {
        if (!active) return
        trialElapsed += dt
        sampleAccum += dt
        while (sampleAccum >= SAMPLE_INTERVAL && recordFrames < MAX_FRAMES) {
            sampleAccum -= SAMPLE_INTERVAL
            val base = recordFrames * STRIDE
            recordBuf[base] = x
            recordBuf[base + 1] = y
            recordBuf[base + 2] = angle
            recordBuf[base + 3] = if (isDashing) 1f else 0f
            recordFrames++
        }
        updateGhostPlayback()
    }

    private fun updateGhostPlayback() {
        if (!ghostEnabled || playbackFrames <= 0) {
            hasGhostData = false
            return
        }
        val fPos = (trialElapsed / SAMPLE_INTERVAL).coerceIn(0f, (playbackFrames - 1).toFloat())
        val idx0 = floor(fPos).toInt().coerceIn(0, playbackFrames - 1)
        val idx1 = min(playbackFrames - 1, idx0 + 1)
        val frac = fPos - idx0
        val b0 = idx0 * STRIDE
        val b1 = idx1 * STRIDE

        ghostX = playbackBuf[b0] + (playbackBuf[b1] - playbackBuf[b0]) * frac
        ghostY = playbackBuf[b0 + 1] + (playbackBuf[b1 + 1] - playbackBuf[b0 + 1]) * frac
        ghostAngle = playbackBuf[b0 + 2]
        ghostDashing = playbackBuf[b0 + 3] > 0.5f
        hasGhostData = true
    }

    /**
     * Finalizes boss clear, saves new personal best & binary ghost stream if faster.
     * Returns true if a new Personal Best was set.
     */
    fun onBossDefeated(): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevBest = prefs.getFloat("best_time_${currentBoss.name}", -1f)
        val isNewBest = prevBest <= 0f || trialElapsed < prevBest
        if (isNewBest) {
            prefs.edit().putFloat("best_time_${currentBoss.name}", trialElapsed).apply()
            saveGhost(currentBoss)
        }
        return isNewBest
    }

    private fun ghostFile(boss: BossArchetype): File {
        return File(context.filesDir, "ghost_boss_${boss.ordinal}.bin")
    }

    fun saveGhost(boss: BossArchetype) {
        try {
            DataOutputStream(ghostFile(boss).outputStream().buffered()).use { dos ->
                dos.writeInt(recordFrames)
                val limit = recordFrames * STRIDE
                for (i in 0 until limit) {
                    dos.writeFloat(recordBuf[i])
                }
            }
        } catch (_: Exception) {
        }
    }

    fun loadGhost(boss: BossArchetype) {
        playbackFrames = 0
        hasGhostData = false
        val f = ghostFile(boss)
        if (!f.exists()) return
        try {
            DataInputStream(f.inputStream().buffered()).use { dis ->
                val count = dis.readInt().coerceIn(0, MAX_FRAMES)
                val limit = count * STRIDE
                for (i in 0 until limit) {
                    playbackBuf[i] = dis.readFloat()
                }
                playbackFrames = count
                hasGhostData = count > 0
            }
        } catch (_: Exception) {
            playbackFrames = 0
            hasGhostData = false
        }
    }
}
