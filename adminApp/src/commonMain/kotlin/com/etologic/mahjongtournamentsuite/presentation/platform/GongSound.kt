package com.etologic.mahjongtournamentsuite.presentation.platform

import mahjongtournamentsuite.adminapp.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * The sound of the gong that starts a round (Ernesto, 2026-12-01): a recording of a real gong, its first 12 seconds
 * ("Gong or Bell, vibrant" by stephan, public domain, via Wikimedia Commons; see third_party/gong), as a WAV file in the resources. A sound that cannot play
 * (a browser that blocks it, a device without audio) is skipped without a word: the round starts anyway.
 */
object GongSound {
    private var loaded: ByteArray? = null

    /** Reads the recording once, so it rings at the very moment of the strike. */
    @OptIn(ExperimentalResourceApi::class)
    suspend fun prepare() {
        if (loaded != null) return
        val bytes = runCatching { Res.readBytes(GONG_FILE) }.getOrNull() ?: return
        loaded = bytes
        runCatching { prepareGongPlatform(bytes) }
    }

    /** Rings the gong. */
    suspend fun play() {
        prepare()
        loaded?.let { runCatching { playGongPlatform(it) } }
    }

    /** The sample rate and the 16-bit samples of a mono PCM WAV file, for the platforms that play raw samples. */
    fun pcmOf(wav: ByteArray): Pair<Int, ShortArray> {
        fun int(at: Int) = (wav[at].toInt() and 0xff) or ((wav[at + 1].toInt() and 0xff) shl 8) or
            ((wav[at + 2].toInt() and 0xff) shl 16) or ((wav[at + 3].toInt() and 0xff) shl 24)
        var rate = 44_100
        var at = 12
        while (at + 8 <= wav.size) {
            val id = wav.decodeToString(at, at + 4)
            val size = int(at + 4)
            if (id == "fmt ") rate = int(at + 12)
            if (id == "data") {
                val end = minOf(wav.size, at + 8 + size)
                val samples = ShortArray((end - at - 8) / 2) { index ->
                    val i = at + 8 + index * 2
                    ((wav[i].toInt() and 0xff) or (wav[i + 1].toInt() shl 8)).toShort()
                }
                return rate to samples
            }
            at += 8 + size + (size and 1)
        }
        return rate to ShortArray(0)
    }

    private const val GONG_FILE = "files/gong.wav"
}

/** Gets the platform ready to play [wav] without delay. */
internal expect fun prepareGongPlatform(wav: ByteArray)

/** Plays [wav], a mono 16-bit PCM WAV file. */
internal expect fun playGongPlatform(wav: ByteArray)
