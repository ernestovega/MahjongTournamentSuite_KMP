package com.etologic.mahjongtournamentsuite.presentation.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes

/** The players that ring now. A player that nobody holds stops at once. */
private val ringing = ArrayDeque<AVAudioPlayer>()
private var gongData: NSData? = null

@OptIn(ExperimentalForeignApi::class)
internal actual fun prepareGongPlatform(wav: ByteArray) {
    if (gongData == null) gongData = wav.usePinned { NSData.dataWithBytes(it.addressOf(0), wav.size.toULong()) }
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun playGongPlatform(wav: ByteArray) {
    prepareGongPlatform(wav)
    val data = gongData ?: return
    val player = AVAudioPlayer(data = data, error = null)
    player.prepareToPlay()
    player.play()
    ringing.addLast(player)
    while (ringing.size > 3) ringing.removeFirst()
}
