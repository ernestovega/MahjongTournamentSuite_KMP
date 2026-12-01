package com.etologic.mahjongtournamentsuite.presentation.platform

import java.io.ByteArrayInputStream
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineEvent
import kotlin.concurrent.thread

actual fun prepareGongSound() {
    thread(isDaemon = true, name = "gong-sound") { GongSound.wav }
}

actual fun playGongSound() {
    thread(isDaemon = true, name = "gong-sound") {
        runCatching {
            val bytes = GongSound.wav
            val format = AudioFormat(GongSound.SAMPLE_RATE.toFloat(), 16, 1, true, false)
            val stream = AudioInputStream(ByteArrayInputStream(bytes, 44, bytes.size - 44), format, ((bytes.size - 44) / 2).toLong())
            val clip = AudioSystem.getClip()
            clip.addLineListener { event -> if (event.type == LineEvent.Type.STOP) clip.close() }
            clip.open(stream)
            clip.start()
        }
    }
}
