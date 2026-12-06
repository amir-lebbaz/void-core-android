package com.unexus.voidcore.game

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.unexus.voidcore.R
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural 16-bit PCM SFX synthesizer + 3-track OGG MediaPlayer dynamic music controller
 * with smooth 600ms crossfading and 40% modal volume ducking.
 */
class ProceduralAudio(context: Context) {

    enum class BgmState {
        REST_OR_MENU,
        COMBAT,
        BOSS
    }

    companion object {
        private const val TAG = "VOID_AUDIO"
        private const val SAMPLE_RATE = 22050
        private const val PREFS_NAME = "void_core_prefs"
        private const val KEY_MUTED = "audio_muted"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_MUSIC = "music_enabled"
        private const val BASE_BGM_VOL = 0.75f
    }

    private class BgmPlayer(private val appContext: Context) {
        var player: MediaPlayer? = null
            private set
        var currentResId: Int = 0
            private set

        fun play(resId: Int, volume: Float) {
            val existing = player
            if (existing != null && currentResId == resId) {
                try {
                    existing.setVolume(volume, volume)
                    if (!existing.isPlaying) existing.start()
                    return
                } catch (e: Exception) {
                    Log.e(TAG, "BgmPlayer resume failed for resId=$resId", e)
                    release()
                }
            }
            release()
            try {
                val mp = MediaPlayer.create(appContext, resId)
                if (mp == null) {
                    Log.e(TAG, "MediaPlayer.create returned null for resId=$resId")
                    return
                }
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                mp.setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "BgmPlayer error what=$what extra=$extra resId=$resId")
                    release()
                    false
                }
                mp.isLooping = true
                mp.setVolume(volume, volume)
                mp.start()
                player = mp
                currentResId = resId
            } catch (e: Exception) {
                Log.e(TAG, "BgmPlayer failed to start resId=$resId", e)
                release()
            }
        }

        fun setVolume(volume: Float) {
            try {
                player?.setVolume(volume, volume)
            } catch (e: Exception) {
                Log.e(TAG, "BgmPlayer setVolume failed", e)
            }
        }

        fun pause() {
            try {
                if (player?.isPlaying == true) player?.pause()
            } catch (e: Exception) {
                Log.e(TAG, "BgmPlayer pause failed", e)
            }
        }

        fun release() {
            val mp = player ?: return
            player = null
            currentResId = 0
            try {
                if (mp.isPlaying) mp.stop()
            } catch (e: Exception) {
                Log.e(TAG, "BgmPlayer stop failed", e)
            }
            try {
                mp.release()
            } catch (e: Exception) {
                Log.e(TAG, "BgmPlayer release failed", e)
            }
        }
    }

    private val appContext: Context = context.applicationContext ?: context
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    var isMuted: Boolean = prefs.getBoolean(KEY_MUTED, false)
        private set
    var isHapticsEnabled: Boolean = prefs.getBoolean(KEY_HAPTICS, true)
        private set
    var isMusicEnabled: Boolean = prefs.getBoolean(KEY_MUSIC, true)
        private set
    var suppressSfx: Boolean = false

    private val soundPool: SoundPool
    private var sfxShoot = 0
    private var sfxHit = 0
    private var sfxShatter = 0
    private var sfxCoin = 0
    private var sfxXp = 0
    private var sfxLevelUp = 0
    private var sfxBoss = 0
    private var sfxUnlock = 0
    private var sfxHurt = 0
    private var sfxNova = 0
    private var sfxRailgun = 0
    private var sfxDash = 0
    private var sfxChest = 0

    // Single rock-solid active MP3 BgmPlayer (switches cleanly on state change)
    private val bgmPlayer = BgmPlayer(appContext)

    private var isMusicPlaying = false
    private var isDucked = false

    var currentBgmState: BgmState = BgmState.REST_OR_MENU
        private set

    var onBossPhaseStart: (() -> Unit)? = null
    var onBossPhaseEnd: (() -> Unit)? = null
    var onMenuOrRestState: ((Boolean) -> Unit)? = null

    private var coinCombo = 0
    private var lastCoinTimeMs = 0L
    private var lastShootTimeMs = 0L
    private var lastHitTimeMs = 0L
    private var lastXpTimeMs = 0L
    private var lastShatterTimeMs = 0L
    private var lastNovaTimeMs = 0L
    private var lastRailgunTimeMs = 0L
    private var lastHapticTimeMs = 0L

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(14)
            .setAudioAttributes(attrs)
            .build()

        synthesizeAll()
    }

    private fun resIdForState(state: BgmState): Int = when (state) {
        BgmState.REST_OR_MENU -> R.raw.bgm_rest
        BgmState.COMBAT -> R.raw.bgm_combat
        BgmState.BOSS -> R.raw.bgm_boss
    }

    private fun releaseActiveBgm() {
        bgmPlayer.release()
    }

    private fun ensureTrackPlaying() {
        if (!isMusicPlaying || isMuted || !isMusicEnabled) {
            return
        }
        val targetResId = resIdForState(currentBgmState)
        val vol = if (isDucked) BASE_BGM_VOL * 0.60f else BASE_BGM_VOL
        bgmPlayer.play(targetResId, vol)
    }

    fun toggleMute(): Boolean {
        isMuted = !isMuted
        prefs.edit().putBoolean(KEY_MUTED, isMuted).apply()
        if (isMuted) {
            applyImmediateSilence()
        } else if (isMusicEnabled) {
            startMusic()
        }
        return isMuted
    }

    fun toggleMusic(): Boolean {
        isMusicEnabled = !isMusicEnabled
        prefs.edit().putBoolean(KEY_MUSIC, isMusicEnabled).apply()
        if (!isMusicEnabled) {
            applyImmediateSilence()
        } else if (!isMuted) {
            startMusic()
        }
        return isMusicEnabled
    }

    fun toggleHaptics(): Boolean {
        isHapticsEnabled = !isHapticsEnabled
        prefs.edit().putBoolean(KEY_HAPTICS, isHapticsEnabled).apply()
        if (isHapticsEnabled) hapticTick()
        return isHapticsEnabled
    }

    fun setMusicDucked(ducked: Boolean) {
        if (isDucked != ducked) {
            isDucked = ducked
            if (isMusicPlaying && !isMuted && isMusicEnabled) {
                val vol = if (isDucked) BASE_BGM_VOL * 0.60f else BASE_BGM_VOL
                bgmPlayer.setVolume(vol)
            }
        }
    }

    fun startMusic() {
        isMusicPlaying = true
        ensureTrackPlaying()
    }

    fun syncBgmState(state: BgmState) {
        if (currentBgmState != state) {
            currentBgmState = state
            if (isMusicPlaying && !isMuted && isMusicEnabled) {
                ensureTrackPlaying()
            }
        }
    }

    fun pauseMusic() {
        isMusicPlaying = false
        bgmPlayer.pause()
    }

    private fun applyImmediateSilence() {
        bgmPlayer.setVolume(0f)
        bgmPlayer.pause()
    }

    fun setBossMusicMode(bossActive: Boolean) {
        if (bossActive && currentBgmState != BgmState.BOSS) {
            syncBgmState(BgmState.BOSS)
        } else if (!bossActive && currentBgmState == BgmState.BOSS) {
            syncBgmState(BgmState.COMBAT)
        }
    }

    fun notifyBossPhaseStart() {
        syncBgmState(BgmState.BOSS)
        onBossPhaseStart?.invoke()
    }

    fun notifyBossPhaseEnd() {
        syncBgmState(BgmState.COMBAT)
        onBossPhaseEnd?.invoke()
    }

    fun notifyMenuOrRestState(inMenuOrRest: Boolean) {
        syncBgmState(if (inMenuOrRest) BgmState.REST_OR_MENU else BgmState.COMBAT)
        onMenuOrRestState?.invoke(inMenuOrRest)
    }

    fun updateMusic(@Suppress("UNUSED_PARAMETER") dt: Float) {
        if (isMusicPlaying && !isMuted && isMusicEnabled && bgmPlayer.player == null) {
            ensureTrackPlaying()
        }
    }

    private fun synthesizeAll() {
        sfxShoot = loadPcm("vc_shoot.wav", synthSweep(0.07f, 980f, 240f, 0.26f, harmonic = 0.25f))
        sfxHit = loadPcm("vc_hit.wav", synthSweep(0.038f, 340f, 110f, 0.22f, noiseMix = 0.2f))
        sfxShatter = loadPcm("vc_shatter.wav", synthSweep(0.13f, 520f, 75f, 0.34f, noiseMix = 0.45f))
        sfxCoin = loadPcm("vc_coin.wav", synthDualTone(0.14f, 1318.5f, 1975.5f, 0.32f))
        sfxXp = loadPcm("vc_xp.wav", synthSweep(0.06f, 780f, 1180f, 0.18f))
        sfxLevelUp = loadPcm("vc_levelup.wav", synthArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 987.77f, 1174.66f), 0.085f, 0.38f))
        sfxBoss = loadPcm("vc_boss.wav", synthSiren(0.65f, 0.44f))
        sfxUnlock = loadPcm("vc_unlock.wav", synthArpeggio(floatArrayOf(440f, 554.37f, 659.25f, 880f), 0.10f, 0.40f))
        sfxHurt = loadPcm("vc_hurt.wav", synthSweep(0.16f, 175f, 45f, 0.45f, noiseMix = 0.35f))
        sfxNova = loadPcm("vc_nova.wav", synthSweep(0.26f, 260f, 38f, 0.45f, harmonic = 0.3f, noiseMix = 0.15f))
        sfxRailgun = loadPcm("vc_railgun.wav", synthSweep(0.16f, 1500f, 160f, 0.36f, harmonic = 0.4f, noiseMix = 0.25f))
        sfxDash = loadPcm("vc_dash.wav", synthSweep(0.12f, 320f, 1150f, 0.34f, noiseMix = 0.35f))
        sfxChest = loadPcm("vc_chest.wav", synthArpeggio(floatArrayOf(587.33f, 739.99f, 880f, 1174.66f, 1479.98f), 0.09f, 0.42f))
    }

    private fun loadPcm(fileName: String, samples: ShortArray): Int {
        val file = File(appContext.cacheDir, fileName)
        writeWavFile(file, samples)
        return soundPool.load(file.absolutePath, 1)
    }

    private fun writeWavFile(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1)
        header.putShort(1)
        header.putInt(SAMPLE_RATE)
        header.putInt(SAMPLE_RATE * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)

        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) pcmBytes.putShort(s)

        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(pcmBytes.array())
        }
    }

    private fun synthSweep(
        durationSec: Float,
        startFreq: Float,
        endFreq: Float,
        volume: Float,
        harmonic: Float = 0f,
        noiseMix: Float = 0f
    ): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        var phase2 = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startFreq + (endFreq - startFreq) * t.pow(0.75f)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            phase2 += 2.0 * PI * (freq * 2.0) / SAMPLE_RATE
            val env = (1f - t).pow(1.6f) * (i.coerceAtMost(40) / 40f)
            val tone = sin(phase).toFloat() + harmonic * sin(phase2).toFloat()
            val noise = (Random.nextFloat() * 2f - 1f)
            val mixed = tone * (1f - noiseMix) + noise * noiseMix
            out[i] = (mixed * env * volume * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthDualTone(durationSec: Float, f1: Float, f2: Float, volume: Float): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val time = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 5.5f) * (i.coerceAtMost(30) / 30f)
            val wave = 0.65f * sin(2.0 * PI * f1 * time).toFloat() +
                0.35f * sin(2.0 * PI * f2 * time).toFloat()
            out[i] = (wave * env * volume * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthArpeggio(notes: FloatArray, noteDurSec: Float, volume: Float): ShortArray {
        val noteSamples = (SAMPLE_RATE * noteDurSec).toInt()
        val tailSamples = (SAMPLE_RATE * 0.12f).toInt()
        val total = notes.size * noteSamples + tailSamples
        val out = ShortArray(total)
        for (idx in notes.indices) {
            val start = idx * noteSamples
            val freq = notes[idx]
            val len = noteSamples + tailSamples
            for (i in 0 until len) {
                val pos = start + i
                if (pos >= total) break
                val t = i.toFloat() / len
                val time = i.toFloat() / SAMPLE_RATE
                val env = (1f - t).pow(1.4f) * (i.coerceAtMost(35) / 35f)
                val wave = sin(2.0 * PI * freq * time).toFloat() +
                    0.3f * sin(2.0 * PI * freq * 1.5 * time).toFloat()
                val added = out[pos] + (wave * env * volume * 22000f).toInt()
                out[pos] = added.coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }

    private fun synthSiren(durationSec: Float, volume: Float): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val lfo = sin(2.0 * PI * 3.5 * t).toFloat()
            val freq = 140f + lfo * 65f
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = sin(PI * t).toFloat().pow(0.5f)
            val wave = sin(phase).toFloat() + 0.45f * sin(phase * 2.0).toFloat()
            out[i] = (wave * env * volume * 26000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun safePlay(soundId: Int, vol: Float, priority: Int, rate: Float = 1.0f) {
        if (isMuted || suppressSfx || soundId == 0) return
        try {
            soundPool.play(soundId, vol, vol, priority, 0, rate)
        } catch (_: Exception) {
        }
    }

    fun playShoot() {
        val now = System.currentTimeMillis()
        if (now - lastShootTimeMs < 50L) return
        lastShootTimeMs = now
        safePlay(sfxShoot, 0.50f, 1, 0.92f + Random.nextFloat() * 0.16f)
    }

    fun playHit() {
        val now = System.currentTimeMillis()
        if (now - lastHitTimeMs < 50L) return
        lastHitTimeMs = now
        safePlay(sfxHit, 0.42f, 1, 0.95f + Random.nextFloat() * 0.12f)
    }

    fun playShatter() {
        val now = System.currentTimeMillis()
        if (now - lastShatterTimeMs < 50L) return
        lastShatterTimeMs = now
        safePlay(sfxShatter, 0.62f, 2, 0.88f + Random.nextFloat() * 0.24f)
    }

    fun playCoin() {
        val now = System.currentTimeMillis()
        coinCombo = if (now - lastCoinTimeMs < 900L) (coinCombo + 1).coerceAtMost(14) else 0
        lastCoinTimeMs = now
        val pitch = (1.0f + coinCombo * 0.042f).coerceAtMost(1.65f)
        safePlay(sfxCoin, 0.70f, 2, pitch)
    }

    private var xpStreakPitch = 0.95f

    fun playXp() {
        val now = System.currentTimeMillis()
        val delta = now - lastXpTimeMs
        if (delta < 50L) return
        xpStreakPitch = if (delta < 450L) (xpStreakPitch + 0.06f).coerceAtMost(1.65f) else 0.95f
        lastXpTimeMs = now
        safePlay(sfxXp, 0.36f, 1, xpStreakPitch)
    }

    fun playLevelUp() {
        safePlay(sfxLevelUp, 0.88f, 3)
        hapticLevelUp()
    }

    fun playBossSiren() {
        safePlay(sfxBoss, 0.90f, 4)
        hapticBoss()
    }

    fun playBossEntrance() {
        safePlay(sfxBoss, 1.0f, 5)
        safePlay(sfxNova, 0.75f, 3)
        hapticBoss()
    }

    fun playUnlock() {
        safePlay(sfxUnlock, 0.90f, 4)
        hapticLevelUp()
    }

    fun playHurt() {
        safePlay(sfxHurt, 0.85f, 3)
        hapticHurt()
    }

    fun playNova() {
        val now = System.currentTimeMillis()
        if (now - lastNovaTimeMs < 60L) return
        lastNovaTimeMs = now
        safePlay(sfxNova, 0.78f, 2)
    }

    fun playRailgun() {
        val now = System.currentTimeMillis()
        if (now - lastRailgunTimeMs < 60L) return
        lastRailgunTimeMs = now
        safePlay(sfxRailgun, 0.72f, 2, 0.96f + Random.nextFloat() * 0.08f)
    }

    fun playMortar() = safePlay(sfxNova, 0.70f, 2, 0.78f)
    fun playTesla() = safePlay(sfxRailgun, 0.60f, 2, 1.45f)
    fun playBarricadeHit() = safePlay(sfxHit, 0.55f, 1, 0.72f)
    fun playParry() {
        safePlay(sfxRailgun, 0.85f, 4, 1.65f)
        hapticCrit()
    }
    fun playNemesisInvasion() {
        playBossSiren()
        hapticBoss()
    }

    fun playPlasmaRoar() {
        safePlay(sfxNova, 0.45f, 1, 1.15f + (Random.nextFloat() * 0.16f - 0.08f))
    }

    fun playArcCrack() {
        safePlay(sfxRailgun, 0.58f, 2, 1.55f + (Random.nextFloat() * 0.16f - 0.08f))
    }

    fun playMissileSalvo() {
        safePlay(sfxShoot, 0.55f, 2, 1.32f + (Random.nextFloat() * 0.16f - 0.08f))
    }

    fun playHijackPulse() {
        safePlay(sfxLevelUp, 0.72f, 3, 1.18f + (Random.nextFloat() * 0.16f - 0.08f))
        hapticCrit()
    }

    fun playDropPodSlam() {
        safePlay(sfxNova, 0.92f, 4, 0.65f + (Random.nextFloat() * 0.16f - 0.08f))
        hapticBoss()
    }

    fun playScrapChime(combo: Int = 0) {
        val pitch = (1.10f + (combo.coerceAtMost(6) * 0.06f)).coerceAtMost(1.55f)
        safePlay(sfxCoin, 0.55f, 1, pitch)
    }

    fun playDash() {
        safePlay(sfxDash, 0.75f, 3)
        hapticTick()
    }

    fun playChest() {
        safePlay(sfxChest, 0.92f, 4)
        hapticLevelUp()
    }

    fun hapticTick() = pulse(12L, 80)
    fun hapticCrit() = pulse(18L, 140)
    fun hapticLevelUp() = pulse(35L, 190)
    fun hapticBoss() = pulse(55L, 230)
    fun hapticHurt() = pulse(42L, 220)

    @Suppress("DEPRECATION")
    private fun pulse(durationMs: Long, amplitude: Int) {
        if (!isHapticsEnabled || suppressSfx) return
        val now = System.currentTimeMillis()
        if (now - lastHapticTimeMs < 50L) return
        lastHapticTimeMs = now
        try {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                v.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        soundPool.release()
        releaseActiveBgm()
    }
}
