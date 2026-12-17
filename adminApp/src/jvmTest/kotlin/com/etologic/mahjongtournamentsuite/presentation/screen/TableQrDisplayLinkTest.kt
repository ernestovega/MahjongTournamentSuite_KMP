package com.etologic.mahjongtournamentsuite.presentation.screen

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The messages of the other tabs about the projections of the QR of a table (the web shares them between tabs). */
class TableQrDisplayLinkTest {
    @AfterTest
    fun forget() = TableQrDisplayLink.reset()

    @Test
    fun aProjectionOpenInAnotherTabCountsAndItsThemeArrives() {
        TableQrDisplayLink.receive("""{"qrLink":"https://x.test/q","dark":true,"open":true}""")
        assertTrue(TableQrDisplayLink.isOpen("https://x.test/q"))
        assertEquals(true, TableQrDisplayLink.dark.value["https://x.test/q"])
    }

    @Test
    fun aThemeAloneDoesNotOpenAndOtherMessagesAreIgnored() {
        TableQrDisplayLink.receive("""{"qrLink":"https://x.test/q","dark":false}""")
        assertFalse(TableQrDisplayLink.isOpen("https://x.test/q"))
        assertEquals(false, TableQrDisplayLink.dark.value["https://x.test/q"])
        // A message of the ranking on the same channel, a message without a link and text that is no message.
        TableQrDisplayLink.receive("""{"tournamentId":"t1"}""")
        TableQrDisplayLink.receive("""{"qrLink":"","open":true}""")
        TableQrDisplayLink.receive("not json")
        assertEquals(mapOf("https://x.test/q" to false), TableQrDisplayLink.dark.value)
    }

    @Test
    fun aPingIsAnsweredWithTheProjectionsOfThisWindowAndForgetsTheOthers() {
        TableQrDisplayLink.receive("""{"qrLink":"https://x.test/other","open":true}""")
        TableQrDisplayLink.opened("https://x.test/q", dark = false)
        TableQrDisplayLink.receive("""{"qrLink":"","ping":true}""")
        TableQrDisplayLink.ping()
        assertTrue(TableQrDisplayLink.isOpen("https://x.test/q"))
        assertFalse(TableQrDisplayLink.isOpen("https://x.test/other"))
        TableQrDisplayLink.closed("https://x.test/q")
        assertFalse(TableQrDisplayLink.isOpen("https://x.test/q"))
    }
}
