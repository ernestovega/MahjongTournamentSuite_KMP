package com.etologic.mahjongtournamentsuite.presentation.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes

/** The players that ring now. A player that nobody holds stops at once. */
private val ringing = ArrayDeque<AVAudioPlayer>()

@OptIn(ExperimentalForeignApi::class)
private val gongData: NSData by lazy {
    val bytes = GongSound.wav
    bytes.usePinned { NSData.dataWithBytes(it.addressOf(0), bytes.size.toULong()) }
}

actual fun prepareGongSound() {
    gongData
}

@OptIn(ExperimentalForeignApi::class)
actual fun playGongSound() {
    runCatching {
        val player = AVAudioPlayer(data = gongData, error = null)
        player.prepareToPlay()
        player.play()
        ringing.addLast(player)
        while (ringing.size > 3) ringing.removeFirst()
    }
}
