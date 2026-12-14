package com.etologic.mahjongtournamentsuite.presentation.screen

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The form takes the same web sites as the server: empty, or an http(s) link to a host with a dot. */
class OrganizationWebsiteTest {
    @Test
    fun takesEmptyAndHttpLinks() {
        listOf("", "  ", "mahjongmadrid.com", "www.mahjong-valencia.es/", "https://www.mahjongmadrid.com/", "http://los3dragones.boards.net/", "HTTPS://femj.es/clubes.php")
            .forEach { assertTrue(isOrganizationWebsite(it), it) }
    }

    @Test
    fun refusesOtherLinks() {
        listOf("javascript:alert(1)", "ftp://club.es", "localhost", "https://localhost/", "https://user@club.es", "not a link", "mailto:club@club.es")
            .forEach { assertFalse(isOrganizationWebsite(it), it) }
    }
}
