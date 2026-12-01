package com.etologic.mahjongtournamentsuite.presentation.platform

import java.io.ByteArrayInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineEvent
import kotlin.concurrent.thread

internal actual fun prepareGongPlatform(wav: ByteArray) = Unit

internal actual fun playGongPlatform(wav: ByteArray) {
    thread(isDaemon = true, name = "gong-sound") {
        runCatching {
            val stream = AudioSystem.getAudioInputStream(ByteArrayInputStream(wav))
            val clip = AudioSystem.getClip()
            clip.addLineListener { event -> if (event.type == LineEvent.Type.STOP) clip.close() }
            clip.open(stream)
            clip.start()
        }
    }
}
