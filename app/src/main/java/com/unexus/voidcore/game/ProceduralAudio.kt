package com.unexus.voidcore.game

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes 16-bit PCM sound effects in memory at startup, loads them into SoundPool,
 * and provides low-latency tactile haptic feedback. Zero external audio assets required.
 */
class ProceduralAudio(private val context: Context) {

    companion object {
        private const val SAMPLE_RATE = 22050
        private const val PREFS_NAME = "void_core_prefs"
        private const val KEY_MUTED = "audio_muted"
        private const val KEY_HAPTICS = "haptics_enabled"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    var isMuted: Boolean = prefs.getBoolean(KEY_MUTED, false)
        private set
    var isHapticsEnabled: Boolean = prefs.getBoolean(KEY_HAPTICS, true)
        private set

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

    private var coinCombo = 0
    private var lastCoinTimeMs = 0L
    private var lastShootTimeMs = 0L
    private var lastHitTimeMs = 0L
    private var lastXpTimeMs = 0L

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()

        synthesizeAll()
    }

    fun toggleMute(): Boolean {
        isMuted = !isMuted
        prefs.edit().putBoolean(KEY_MUTED, isMuted).apply()
        return isMuted
    }

    fun toggleHaptics(): Boolean {
        isHapticsEnabled = !isHapticsEnabled
        prefs.edit().putBoolean(KEY_HAPTICS, isHapticsEnabled).apply()
        if (isHapticsEnabled) hapticTick()
        return isHapticsEnabled
    }

    private fun synthesizeAll() {
        sfxShoot = loadPcm("vc_shoot.wav", synthSweep(0.075f, 960f, 230f, 0.28f, harmonic = 0.25f))
        sfxHit = loadPcm("vc_hit.wav", synthSweep(0.04f, 340f, 110f, 0.22f, noiseMix = 0.2f))
        sfxShatter = loadPcm("vc_shatter.wav", synthSweep(0.13f, 520f, 75f, 0.34f, noiseMix = 0.45f))
        sfxCoin = loadPcm("vc_coin.wav", synthDualTone(0.14f, 1318.5f, 1975.5f, 0.32f))
        sfxXp = loadPcm("vc_xp.wav", synthSweep(0.065f, 780f, 1180f, 0.20f))
        sfxLevelUp = loadPcm("vc_levelup.wav", synthArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 987.77f, 1174.66f), 0.085f, 0.38f))
        sfxBoss = loadPcm("vc_boss.wav", synthSiren(0.65f, 0.44f))
        sfxUnlock = loadPcm("vc_unlock.wav", synthArpeggio(floatArrayOf(440f, 554.37f, 659.25f, 880f), 0.10f, 0.40f))
        sfxHurt = loadPcm("vc_hurt.wav", synthSweep(0.16f, 175f, 45f, 0.45f, noiseMix = 0.35f))
        sfxNova = loadPcm("vc_nova.wav", synthSweep(0.26f, 260f, 38f, 0.45f, harmonic = 0.3f, noiseMix = 0.15f))
        sfxRailgun = loadPcm("vc_railgun.wav", synthSweep(0.16f, 1500f, 160f, 0.36f, harmonic = 0.4f, noiseMix = 0.25f))
    }

    private fun loadPcm(fileName: String, samples: ShortArray): Int {
        val file = File(context.cacheDir, fileName)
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
        header.putInt(16) // PCM chunk size
        header.putShort(1) // AudioFormat = PCM
        header.putShort(1) // NumChannels = Mono
        header.putInt(SAMPLE_RATE)
        header.putInt(SAMPLE_RATE * 2) // ByteRate
        header.putShort(2) // BlockAlign
        header.putShort(16) // BitsPerSample
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)

        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            pcmBytes.putShort(s)
        }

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
            val sample = (mixed * env * volume * 32767f).toInt().coerceIn(-32767, 32767)
            out[i] = sample.toShort()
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

    fun playShoot() {
        if (isMuted || sfxShoot == 0) return
        val now = System.currentTimeMillis()
        if (now - lastShootTimeMs < 45L) return
        lastShootTimeMs = now
        val pitch = 0.92f + Random.nextFloat() * 0.16f
        soundPool.play(sfxShoot, 0.55f, 0.55f, 1, 0, pitch)
    }

    fun playHit() {
        if (isMuted || sfxHit == 0) return
        val now = System.currentTimeMillis()
        if (now - lastHitTimeMs < 40L) return
        lastHitTimeMs = now
        soundPool.play(sfxHit, 0.45f, 0.45f, 1, 0, 0.95f + Random.nextFloat() * 0.12f)
    }

    fun playShatter() {
        if (isMuted || sfxShatter == 0) return
        soundPool.play(sfxShatter, 0.65f, 0.65f, 2, 0, 0.88f + Random.nextFloat() * 0.24f)
    }

    fun playCoin() {
        if (isMuted || sfxCoin == 0) return
        val now = System.currentTimeMillis()
        if (now - lastCoinTimeMs < 900L) {
            coinCombo = (coinCombo + 1).coerceAtMost(14)
        } else {
            coinCombo = 0
        }
        lastCoinTimeMs = now
        val pitch = (1.0f + coinCombo * 0.042f).coerceAtMost(1.65f)
        soundPool.play(sfxCoin, 0.72f, 0.72f, 2, 0, pitch)
    }

    fun playXp() {
        if (isMuted || sfxXp == 0) return
        val now = System.currentTimeMillis()
        if (now - lastXpTimeMs < 35L) return
        lastXpTimeMs = now
        soundPool.play(sfxXp, 0.40f, 0.40f, 1, 0, 0.95f + Random.nextFloat() * 0.15f)
    }

    fun playLevelUp() {
        if (!isMuted && sfxLevelUp != 0) {
            soundPool.play(sfxLevelUp, 0.88f, 0.88f, 3, 0, 1.0f)
        }
        hapticLevelUp()
    }

    fun playBossSiren() {
        if (!isMuted && sfxBoss != 0) {
            soundPool.play(sfxBoss, 0.90f, 0.90f, 4, 0, 1.0f)
        }
        hapticBoss()
    }

    fun playUnlock() {
        if (!isMuted && sfxUnlock != 0) {
            soundPool.play(sfxUnlock, 0.90f, 0.90f, 4, 0, 1.0f)
        }
        hapticLevelUp()
    }

    fun playHurt() {
        if (!isMuted && sfxHurt != 0) {
            soundPool.play(sfxHurt, 0.85f, 0.85f, 3, 0, 1.0f)
        }
        hapticHurt()
    }

    fun playNova() {
        if (!isMuted && sfxNova != 0) {
            soundPool.play(sfxNova, 0.80f, 0.80f, 2, 0, 1.0f)
        }
    }

    fun playRailgun() {
        if (!isMuted && sfxRailgun != 0) {
            soundPool.play(sfxRailgun, 0.75f, 0.75f, 2, 0, 0.96f + Random.nextFloat() * 0.08f)
        }
    }

    fun hapticTick() = pulse(12L, 80)
    fun hapticCrit() = pulse(18L, 140)
    fun hapticLevelUp() = pulse(35L, 190)
    fun hapticBoss() = pulse(55L, 230)
    fun hapticHurt() = pulse(42L, 220)

    @Suppress("DEPRECATION")
    private fun pulse(durationMs: Long, amplitude: Int) {
        if (!isHapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
        } else {
            v.vibrate(durationMs)
        }
    }

    fun release() {
        soundPool.release()
    }
}
