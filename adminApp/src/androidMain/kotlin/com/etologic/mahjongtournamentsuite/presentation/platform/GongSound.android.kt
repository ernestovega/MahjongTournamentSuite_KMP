package com.etologic.mahjongtournamentsuite.presentation.platform

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread

private var pcm: Pair<Int, ShortArray>? = null

internal actual fun prepareGongPlatform(wav: ByteArray) {
    if (pcm == null) pcm = GongSound.pcmOf(wav)
}

internal actual fun playGongPlatform(wav: ByteArray) {
    val (rate, samples) = pcm ?: GongSound.pcmOf(wav).also { pcm = it }
    if (samples.isEmpty()) return
    thread(isDaemon = true, name = "gong-sound") {
        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(samples.size * 1000L / rate + 300)
            track.release()
        }
    }
}
