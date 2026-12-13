package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class RetroSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isMuted: Boolean = false

    private val sampleRate = 22050

    fun playKick() = playTone(freqStart = 180f, freqEnd = 70f, durationMs = 75, wave = Wave.SQUARE, vol = 0.25f)
    fun playPass() = playTone(freqStart = 280f, freqEnd = 150f, durationMs = 55, wave = Wave.TRIANGLE, vol = 0.22f)
    fun playPowerShot() = playTone(freqStart = 420f, freqEnd = 90f, durationMs = 150, wave = Wave.SAW, vol = 0.32f)
    fun playDirectShot() {
        playArpeggio(floatArrayOf(523f, 659f, 784f, 1046f), noteMs = 42, wave = Wave.SQUARE, vol = 0.30f)
    }
    fun playDash() = playTone(freqStart = 240f, freqEnd = 520f, durationMs = 75, wave = Wave.TRIANGLE, vol = 0.20f)
    fun playDribble() {
        playArpeggio(floatArrayOf(360f, 540f), noteMs = 36, wave = Wave.TRIANGLE, vol = 0.24f)
    }
    fun playPurchase() {
        playArpeggio(floatArrayOf(587f, 880f, 1174f), noteMs = 55, wave = Wave.SQUARE, vol = 0.26f)
    }
    fun playTackle() = playTone(freqStart = 140f, freqEnd = 55f, durationMs = 90, wave = Wave.NOISE, vol = 0.24f)
    fun playPostHit() = playTone(freqStart = 880f, freqEnd = 660f, durationMs = 120, wave = Wave.SQUARE, vol = 0.24f)
    fun playWhistle() = playTone(freqStart = 1650f, freqEnd = 1720f, durationMs = 220, wave = Wave.SINE, vol = 0.22f)
    fun playUiClick() = playTone(freqStart = 660f, freqEnd = 880f, durationMs = 40, wave = Wave.SQUARE, vol = 0.16f)

    fun playFlowAwaken() {
        playArpeggio(floatArrayOf(330f, 440f, 554f, 659f, 880f), noteMs = 55, wave = Wave.SQUARE, vol = 0.28f)
    }

    fun playGoal() {
        playArpeggio(floatArrayOf(523f, 659f, 784f, 1046f, 784f, 1046f), noteMs = 80, wave = Wave.SQUARE, vol = 0.32f)
    }

    private enum class Wave { SINE, SQUARE, TRIANGLE, SAW, NOISE }

    private fun playTone(
        freqStart: Float,
        freqEnd: Float,
        durationMs: Int,
        wave: Wave,
        vol: Float
    ) {
        if (isMuted) return
        scope.launch {
            val count = (sampleRate * durationMs) / 1000
            if (count <= 0) return@launch
            val pcm = ShortArray(count)
            var phase = 0.0
            var seed = 1337
            for (i in 0 until count) {
                val t = i.toFloat() / count
                val freq = freqStart + (freqEnd - freqStart) * t
                phase += 2.0 * PI * freq / sampleRate
                val env = exp(-t * 3.5f)
                val raw = when (wave) {
                    Wave.SINE -> sin(phase).toFloat()
                    Wave.SQUARE -> if (sin(phase) >= 0) 1f else -1f
                    Wave.TRIANGLE -> (2.0 / PI * kotlin.math.asin(sin(phase))).toFloat()
                    Wave.SAW -> ((phase / PI) % 2.0 - 1.0).toFloat()
                    Wave.NOISE -> {
                        seed = (seed * 1664525 + 1013904223)
                        ((seed and 0xFFFF) / 32768f) - 1f
                    }
                }
                pcm[i] = (raw * env * vol * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writePcm(pcm)
        }
    }

    private fun playArpeggio(freqs: FloatArray, noteMs: Int, wave: Wave, vol: Float) {
        if (isMuted) return
        scope.launch {
            val samplesPerNote = (sampleRate * noteMs) / 1000
            val total = samplesPerNote * freqs.size
            val pcm = ShortArray(total)
            var phase = 0.0
            for (n in freqs.indices) {
                val freq = freqs[n]
                for (i in 0 until samplesPerNote) {
                    val idx = n * samplesPerNote + i
                    val t = i.toFloat() / samplesPerNote
                    phase += 2.0 * PI * freq / sampleRate
                    val env = 1f - t * 0.45f
                    val raw = if (wave == Wave.SQUARE) {
                        if (sin(phase) >= 0) 1f else -1f
                    } else sin(phase).toFloat()
                    pcm[idx] = (raw * env * vol * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            writePcm(pcm)
        }
    }

    private fun writePcm(pcm: ShortArray) {
        try {
            val bufferBytes = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = (pcm.size * 1000L / sampleRate) + 40L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Safe no-op if audio device is unavailable
        }
    }
}
