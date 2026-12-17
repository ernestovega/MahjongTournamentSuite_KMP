package com.etologic.mahjongtournamentsuite.presentation.platform

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** The samples of the gong for the platforms that play raw samples: the rate of the "fmt " chunk and the "data" chunk. */
class GongSoundPcmTest {
    private fun le32(value: Int) = byteArrayOf(value.toByte(), (value shr 8).toByte(), (value shr 16).toByte(), (value shr 24).toByte())

    private fun chunk(id: String, body: ByteArray) = id.encodeToByteArray() + le32(body.size) + body

    private val header = "RIFF".encodeToByteArray() + le32(0) + "WAVE".encodeToByteArray()

    // The rate sits 4 bytes into the "fmt " body: format and channels come first.
    private fun fmt(rate: Int) = chunk("fmt ", byteArrayOf(1, 0, 1, 0) + le32(rate) + ByteArray(8))

    @Test
    fun readsTheRateAndTheSamplesAfterAnOddChunk() {
        // A chunk of odd size has one byte of padding after it.
        val wav = header + fmt(22_050) + chunk("LIST", byteArrayOf(7, 7, 7)) + 0 + chunk("data", byteArrayOf(1, 0, -1, -1, 0, -128))
        val (rate, samples) = GongSound.pcmOf(wav)
        assertEquals(22_050, rate)
        assertContentEquals(shortArrayOf(1, -1, Short.MIN_VALUE), samples)
    }

    @Test
    fun aFileWithoutDataHasNoSamplesAndTheUsualRate() {
        val (rate, samples) = GongSound.pcmOf(header + chunk("LIST", byteArrayOf(1, 2)))
        assertEquals(44_100, rate)
        assertEquals(0, samples.size)
    }

    @Test
    fun aCutDataChunkKeepsTheSamplesThatAreThere() {
        val wav = header + fmt(8_000) + "data".encodeToByteArray() + le32(100) + byteArrayOf(2, 0, 3, 0)
        assertContentEquals(shortArrayOf(2, 3), GongSound.pcmOf(wav).second)
    }
}
