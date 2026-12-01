package com.etologic.mahjongtournamentsuite.presentation.platform

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/**
 * The sound of the gong that starts a round (Ernesto, 2026-12-01). Each platform plays [GongSound.wav]. A sound that
 * cannot play (a browser that blocks it, a device without audio) is skipped without a word: the round starts anyway.
 */
expect fun playGongSound()

/** Gets the sound ready while the gong waits, so it rings at the very moment of the strike. */
expect fun prepareGongSound()

/**
 * A gong made of numbers, so the apps carry no recording: inharmonic partials that ring and fade at their own pace,
 * each one doubled a hair out of tune so it beats like bronze, a pitch that sinks a little as the gong calms, and the
 * soft thud of the padded mallet.
 */
object GongSound {
    const val SAMPLE_RATE = 22_050
    private const val SECONDS = 4.6

    /** The samples, from -1 to 1. */
    val samples: FloatArray by lazy { synthesize() }

    /** The samples as 16-bit PCM, little-endian, mono. */
    val pcm: ShortArray by lazy { ShortArray(samples.size) { (samples[it] * Short.MAX_VALUE).toInt().toShort() } }

    /** The whole sound as a WAV file. */
    val wav: ByteArray by lazy { wavOf(pcm) }

    // Hz, loudness, seconds to fade to a third, seconds to bloom (the upper partials swell a moment after the strike).
    private val partials = listOf(
        Partial(92.0, 1.00, 3.6, 0.0),
        Partial(137.5, 0.55, 3.0, 0.0),
        Partial(187.0, 0.60, 2.7, 0.02),
        Partial(236.8, 0.38, 2.2, 0.05),
        Partial(301.0, 0.34, 1.9, 0.08),
        Partial(367.5, 0.26, 1.6, 0.10),
        Partial(446.0, 0.22, 1.3, 0.14),
        Partial(531.0, 0.17, 1.1, 0.16),
        Partial(643.0, 0.13, 0.9, 0.18),
        Partial(782.0, 0.10, 0.7, 0.20),
        Partial(951.0, 0.07, 0.55, 0.22),
        Partial(1187.0, 0.05, 0.40, 0.22),
    )

    private class Partial(val hz: Double, val gain: Double, val decay: Double, val bloom: Double)

    private fun synthesize(): FloatArray {
        val count = (SAMPLE_RATE * SECONDS).toInt()
        val out = FloatArray(count)
        val dt = 1.0 / SAMPLE_RATE
        for (partial in partials) {
            for (detune in doubleArrayOf(0.0, 0.6 + partial.hz / 400.0)) {
                var phase = 0.0
                for (i in 0 until count) {
                    val t = i * dt
                    // The pitch sinks by about half a percent as the gong calms.
                    val hz = (partial.hz + detune) * (1.0 + 0.006 * exp(-t / 0.6))
                    phase += 2 * PI * hz * dt
                    val attack = if (t < 0.006) t / 0.006 else 1.0
                    val bloom = if (partial.bloom <= 0.0) 1.0 else 0.45 + 0.55 * (1 - exp(-t / partial.bloom))
                    val envelope = attack * bloom * exp(-t / partial.decay)
                    out[i] += (sin(phase) * partial.gain * envelope * 0.5).toFloat()
                }
            }
        }
        // The thud of the padded mallet: a short, low, dull knock.
        var seed = 12345
        var low = 0.0
        val thudSamples = (SAMPLE_RATE * 0.06).toInt()
        for (i in 0 until thudSamples) {
            seed = seed * 1_103_515_245 + 12_345
            val noise = ((seed ushr 16) and 0x7fff) / 16_384.0 - 1.0
            low += (noise - low) * 0.08
            out[i] += (low * 2.2 * exp(-i * dt / 0.012)).toFloat()
        }
        // The tail fades to silence, and the loudest point sits at 85 %.
        val fade = (SAMPLE_RATE * 0.4).toInt()
        for (i in 0 until fade) out[count - 1 - i] *= i.toFloat() / fade
        var peak = 0f
        for (value in out) peak = max(peak, kotlin.math.abs(value))
        if (peak > 0f) for (i in out.indices) out[i] = out[i] / peak * 0.85f
        return out
    }

    private fun wavOf(pcm: ShortArray): ByteArray {
        val dataBytes = pcm.size * 2
        val bytes = ByteArray(44 + dataBytes)
        fun text(at: Int, value: String) = value.forEachIndexed { index, c -> bytes[at + index] = c.code.toByte() }
        fun int(at: Int, value: Int) = repeat(4) { bytes[at + it] = (value shr (8 * it)).toByte() }
        fun short(at: Int, value: Int) = repeat(2) { bytes[at + it] = (value shr (8 * it)).toByte() }
        text(0, "RIFF")
        int(4, 36 + dataBytes)
        text(8, "WAVE")
        text(12, "fmt ")
        int(16, 16)
        short(20, 1)
        short(22, 1)
        int(24, SAMPLE_RATE)
        int(28, SAMPLE_RATE * 2)
        short(32, 2)
        short(34, 16)
        text(36, "data")
        int(40, dataBytes)
        pcm.forEachIndexed { index, value -> short(44 + index * 2, value.toInt()) }
        return bytes
    }
}
