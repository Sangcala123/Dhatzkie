package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural PCM sound effects synthesizer for zero-dependency crisp combat audio.
 */
class SoundEngine {
    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050
    @Volatile
    var enabled: Boolean = true

    private val rifleSamples: ShortArray by lazy { makeShot(durationSec = 0.095f, baseFreq = 190f, noiseWeight = 0.8f, decay = 26f) }
    private val smgSamples: ShortArray by lazy { makeShot(durationSec = 0.065f, baseFreq = 260f, noiseWeight = 0.72f, decay = 36f) }
    private val shotgunSamples: ShortArray by lazy { makeShot(durationSec = 0.22f, baseFreq = 95f, noiseWeight = 0.92f, decay = 13f) }
    private val sniperSamples: ShortArray by lazy { makeShot(durationSec = 0.28f, baseFreq = 135f, noiseWeight = 0.85f, decay = 10f) }
    private val hitSamples: ShortArray by lazy { makeTone(durationSec = 0.045f, freqStart = 1280f, freqEnd = 740f, amp = 0.35f) }
    private val critHitSamples: ShortArray by lazy { makeTone(durationSec = 0.075f, freqStart = 1750f, freqEnd = 980f, amp = 0.45f) }
    private val killSamples: ShortArray by lazy { makeChord(floatArrayOf(523.25f, 659.25f, 783.99f), 0.18f, 0.35f) }
    private val lootSamples: ShortArray by lazy { makeTone(durationSec = 0.09f, freqStart = 660f, freqEnd = 990f, amp = 0.25f) }
    private val reloadSamples: ShortArray by lazy { makeTone(durationSec = 0.06f, freqStart = 420f, freqEnd = 280f, amp = 0.22f) }
    private val explosionSamples: ShortArray by lazy { makeShot(durationSec = 0.48f, baseFreq = 58f, noiseWeight = 0.95f, decay = 6f) }
    private val healSamples: ShortArray by lazy { makeChord(floatArrayOf(440f, 554.37f, 659.25f), 0.22f, 0.24f) }
    private val victorySamples: ShortArray by lazy { makeVictoryFanfare() }
    private val zoneWarnSamples: ShortArray by lazy { makeTone(durationSec = 0.16f, freqStart = 620f, freqEnd = 520f, amp = 0.22f) }

    fun playWeaponShot(weaponId: WeaponId, volume: Float = 0.55f) {
        if (!enabled) return
        val samples = when (weaponId) {
            WeaponId.MP5 -> smgSamples
            WeaponId.S12K -> shotgunSamples
            WeaponId.AWM -> sniperSamples
            WeaponId.PISTOL -> smgSamples
            WeaponId.M4A1, WeaponId.AK47 -> rifleSamples
        }
        playBuffer(samples, volume.coerceIn(0.05f, 0.85f))
    }

    fun playHit(isCrit: Boolean) {
        if (!enabled) return
        playBuffer(if (isCrit) critHitSamples else hitSamples, 0.5f)
    }

    fun playKill() {
        if (!enabled) return
        playBuffer(killSamples, 0.55f)
    }

    fun playLoot() {
        if (!enabled) return
        playBuffer(lootSamples, 0.42f)
    }

    fun playReload() {
        if (!enabled) return
        playBuffer(reloadSamples, 0.35f)
    }

    fun playExplosion(volume: Float = 0.8f) {
        if (!enabled) return
        playBuffer(explosionSamples, volume.coerceIn(0.1f, 0.95f))
    }

    fun playHeal() {
        if (!enabled) return
        playBuffer(healSamples, 0.45f)
    }

    fun playVictory() {
        if (!enabled) return
        playBuffer(victorySamples, 0.65f)
    }

    fun playZoneWarning() {
        if (!enabled) return
        playBuffer(zoneWarnSamples, 0.38f)
    }

    private fun playBuffer(samples: ShortArray, volume: Float) {
        executor.execute {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.setVolume(volume)
                track.play()
                val sleepMs = (samples.size * 1000L / sampleRate) + 40L
                Thread.sleep(sleepMs)
                track.release()
            } catch (_: Throwable) {
                // Gracefully ignore audio focus / hardware unavailability
            }
        }
    }

    private fun makeShot(
        durationSec: Float,
        baseFreq: Float,
        noiseWeight: Float,
        decay: Float,
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val buf = ShortArray(count)
        val rng = Random(baseFreq.toInt())
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-decay * t)
            val noise = (rng.nextFloat() * 2f - 1f) * noiseWeight
            val punch = sin(2.0 * PI * (baseFreq * exp(-9f * t)) * t).toFloat() * (1f - noiseWeight * 0.6f)
            val v = (noise + punch) * env * 0.85f
            buf[i] = (v.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return buf
    }

    private fun makeTone(
        durationSec: Float,
        freqStart: Float,
        freqEnd: Float,
        amp: Float,
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val buf = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toFloat() / count
            val freq = freqStart + (freqEnd - freqStart) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1f - p) * (if (p < 0.08f) p / 0.08f else 1f)
            val v = sin(phase).toFloat() * env * amp
            buf[i] = (v.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return buf
    }

    private fun makeChord(freqs: FloatArray, durationSec: Float, amp: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val p = i.toFloat() / count
            val env = exp(-5f * t) * (if (p < 0.05f) p / 0.05f else 1f)
            var sum = 0f
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t).toFloat()
            }
            val v = (sum / freqs.size) * env * amp
            buf[i] = (v.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return buf
    }

    private fun makeVictoryFanfare(): ShortArray {
        val notes = listOf(523.25f to 0.14f, 659.25f to 0.14f, 783.99f to 0.14f, 1046.50f to 0.36f)
        val totalSamples = notes.sumOf { (sampleRate * it.second).toInt() }
        val buf = ShortArray(totalSamples)
        var idx = 0
        for ((freq, dur) in notes) {
            val len = (sampleRate * dur).toInt()
            for (i in 0 until len) {
                if (idx >= totalSamples) break
                val t = i.toFloat() / sampleRate
                val p = i.toFloat() / len
                val env = (if (p < 0.08f) p / 0.08f else 1f) * exp(-3.2f * t)
                val v = (sin(2.0 * PI * freq * t) * 0.7 + sin(2.0 * PI * freq * 1.5 * t) * 0.2).toFloat() * env * 0.55f
                buf[idx++] = (v.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return buf
    }

    fun release() {
        executor.shutdownNow()
    }
}
