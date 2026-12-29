package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.example.brain.models.AiSentiment
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Generates and plays a calm, crystalline dual-harmonic chime for AI sculpture taps.
 * Pure waveform synthesis is kept independent of Android audio APIs so it can be
 * verified directly in JVM unit tests. Honors device ringer mode and fails silently
 * on devices or emulators without audio output.
 */
object SculptureChimeSynthesizer {

    const val DEFAULT_SAMPLE_RATE = 44_100
    const val DEFAULT_DURATION_MS = 260

    private val pentatonicOffsetsSemitones = intArrayOf(0, 2, 4, 7, 9)

    fun frequencyForSentiment(sentiment: AiSentiment, tapCount: Int): Double {
        val baseHz = when (sentiment) {
            AiSentiment.CALM -> 523.25      // C5
            AiSentiment.POSITIVE -> 587.33  // D5
            AiSentiment.CURIOUS -> 659.25   // E5
            AiSentiment.FOCUSED -> 493.88   // B4
            AiSentiment.CAUTION -> 392.00   // G4
        }
        val step = pentatonicOffsetsSemitones[(tapCount.coerceAtLeast(0)) % pentatonicOffsetsSemitones.size]
        return baseHz * Math.pow(2.0, step / 12.0)
    }

    fun synthesizePulseSamples(
        baseFrequencyHz: Double,
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        durationMs: Int = DEFAULT_DURATION_MS,
    ): ShortArray {
        val safeSampleRate = sampleRate.coerceAtLeast(8_000)
        val safeDurationMs = durationMs.coerceIn(60, 800)
        val totalSamples = (safeSampleRate * safeDurationMs) / 1000
        val attackSamples = (safeSampleRate * 0.012).toInt().coerceAtLeast(1)
        val samples = ShortArray(totalSamples)
        val twoPi = 2.0 * PI
        val peakAmplitude = 0.16 * Short.MAX_VALUE

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / safeSampleRate
            val attack = if (i < attackSamples) {
                0.5 * (1.0 - kotlin.math.cos(PI * i / attackSamples))
            } else {
                1.0
            }
            val decay = exp(-t * 11.5)
            // Soft glass chord: fundamental + airy fifth + whisper of upper octave
            val fundamental = sin(twoPi * baseFrequencyHz * t)
            val fifth = sin(twoPi * (baseFrequencyHz * 1.498) * t) * 0.28 * exp(-t * 16.0)
            val shimmer = sin(twoPi * (baseFrequencyHz * 2.0) * t) * 0.18 * exp(-t * 22.0)
            val mixed = (fundamental + fifth + shimmer) * attack * decay
            val scaled = (mixed * peakAmplitude).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = scaled.toShort()
        }
        return samples
    }

    fun playSoftChime(
        context: Context,
        sentiment: AiSentiment,
        tapCount: Int,
    ) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        if (audioManager.getStreamVolume(AudioManager.STREAM_SYSTEM) <= 0) return

        val freq = frequencyForSentiment(sentiment, tapCount)
        val samples = synthesizePulseSamples(freq)
        val bufferBytes = samples.size * 2

        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(DEFAULT_SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(min(DEFAULT_DURATION_MS + 90L, 450L))
            track.stop()
            track.release()
        }
    }
}
