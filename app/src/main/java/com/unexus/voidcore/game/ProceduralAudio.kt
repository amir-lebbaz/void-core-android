package com.unexus.voidcore.game

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
class ProceduralAudio(private val context: Context) {

    enum class BgmState {
        REST_OR_MENU,
        COMBAT,
        BOSS
    }

    companion object {
        private const val SAMPLE_RATE = 22050
        private const val PREFS_NAME = "void_core_prefs"
        private const val KEY_MUTED = "audio_muted"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_MUSIC = "music_enabled"
        private const val BASE_BGM_VOL = 0.68f
        private const val CROSSFADE_SEC = 0.60f
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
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

    // 3-Track Dynamic OGG MediaPlayers (Menu/Rest, Combat, Boss Phase)
    private var restPlayer: MediaPlayer? = null
    private var combatPlayer: MediaPlayer? = null
    private var bossPlayer: MediaPlayer? = null

    private var volRest = 0f
    private var volCombat = 0f
    private var volBoss = 0f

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
            .setMaxStreams(14)
            .setAudioAttributes(attrs)
            .build()

        synthesizeAll()
        initMusicPlayers()
    }

    private fun initMusicPlayers() {
        restPlayer = createLoopPlayer(R.raw.bgm_rest)
        combatPlayer = createLoopPlayer(R.raw.bgm_combat)
        bossPlayer = createLoopPlayer(R.raw.bgm_boss)
    }

    private fun createLoopPlayer(resId: Int): MediaPlayer? {
        return try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val afd = context.resources.openRawResourceFd(resId)
            if (afd != null) {
                MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    isLooping = true
                    prepare()
                    setVolume(0f, 0f)
                }
            } else {
                MediaPlayer.create(context, resId)?.apply {
                    setAudioAttributes(attrs)
                    isLooping = true
                    setVolume(0f, 0f)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("ProceduralAudio", "Failed to create MediaPlayer for resId=$resId", e)
            null
        }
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
        isDucked = ducked
    }

    fun startMusic() {
        isMusicPlaying = true
        if (!isMuted && isMusicEnabled) {
            updateMusic(0.05f)
        }
    }

    fun syncBgmState(state: BgmState) {
        if (currentBgmState != state) {
            currentBgmState = state
        }
    }

    fun pauseMusic() {
        isMusicPlaying = false
        try {
            if (restPlayer?.isPlaying == true) restPlayer?.pause()
            if (combatPlayer?.isPlaying == true) combatPlayer?.pause()
            if (bossPlayer?.isPlaying == true) bossPlayer?.pause()
        } catch (_: Exception) {
        }
    }

    private fun applyImmediateSilence() {
        volRest = 0f
        volCombat = 0f
        volBoss = 0f
        try {
            restPlayer?.setVolume(0f, 0f)
            combatPlayer?.setVolume(0f, 0f)
            bossPlayer?.setVolume(0f, 0f)
            if (restPlayer?.isPlaying == true) restPlayer?.pause()
            if (combatPlayer?.isPlaying == true) combatPlayer?.pause()
            if (bossPlayer?.isPlaying == true) bossPlayer?.pause()
        } catch (_: Exception) {
        }
    }

    fun setBossMusicMode(bossActive: Boolean) {
        if (bossActive && currentBgmState != BgmState.BOSS) {
            currentBgmState = BgmState.BOSS
        } else if (!bossActive && currentBgmState == BgmState.BOSS) {
            currentBgmState = BgmState.COMBAT
        }
    }

    fun notifyBossPhaseStart() {
        currentBgmState = BgmState.BOSS
        onBossPhaseStart?.invoke()
    }

    fun notifyBossPhaseEnd() {
        currentBgmState = BgmState.COMBAT
        onBossPhaseEnd?.invoke()
    }

    fun notifyMenuOrRestState(inMenuOrRest: Boolean) {
        currentBgmState = if (inMenuOrRest) BgmState.REST_OR_MENU else BgmState.COMBAT
        onMenuOrRestState?.invoke(inMenuOrRest)
    }

    /**
     * Smooth 600ms crossfade & 40% modal ducking tick called from GameView's 60 FPS loop.
     */
    fun updateMusic(dt: Float) {
        if (!isMusicPlaying || isMuted || !isMusicEnabled) {
            return
        }
        val activeTarget = BASE_BGM_VOL * (if (isDucked) 0.60f else 1.0f)
        val tRest = if (currentBgmState == BgmState.REST_OR_MENU) activeTarget else 0f
        val tCombat = if (currentBgmState == BgmState.COMBAT) activeTarget else 0f
        val tBoss = if (currentBgmState == BgmState.BOSS) activeTarget else 0f

        val step = (BASE_BGM_VOL / CROSSFADE_SEC) * dt.coerceIn(0.001f, 0.1f)
        volRest = approachVolume(restPlayer, volRest, tRest, step)
        volCombat = approachVolume(combatPlayer, volCombat, tCombat, step)
        volBoss = approachVolume(bossPlayer, volBoss, tBoss, step)
    }

    private fun approachVolume(player: MediaPlayer?, current: Float, target: Float, step: Float): Float {
        val mp = player ?: return 0f
        val next = when {
            abs(target - current) <= step -> target
            target > current -> min(target, current + step)
            else -> max(target, current - step)
        }
        try {
            if (target > 0f && !mp.isPlaying) {
                mp.start()
            }
            mp.setVolume(next, next)
            if (target == 0f && next <= 0.002f && mp.isPlaying) {
                mp.pause()
            }
        } catch (_: Exception) {
        }
        return next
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

    fun playXp() {
        val now = System.currentTimeMillis()
        if (now - lastXpTimeMs < 50L) return
        lastXpTimeMs = now
        safePlay(sfxXp, 0.36f, 1, 0.95f + Random.nextFloat() * 0.15f)
    }

    fun playLevelUp() {
        safePlay(sfxLevelUp, 0.88f, 3)
        hapticLevelUp()
    }

    fun playBossSiren() {
        safePlay(sfxBoss, 0.90f, 4)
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
        listOf(restPlayer, combatPlayer, bossPlayer).forEach { mp ->
            try {
                mp?.stop()
                mp?.release()
            } catch (_: Exception) {
            }
        }
        restPlayer = null
        combatPlayer = null
        bossPlayer = null
    }
}
