package com.etologic.mahjongtournamentsuite.presentation.screen

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The theme of the projected QR windows, by the link they show (Ernesto, 2026-11-29). The QR control sets it
 * ([TableQrControlScreen]), and an open window follows it at once, without opening another one. Like [RankingDisplayLink], nothing goes
 * through the server: on the desktop, Android and iOS the windows share this object, and on the web the tabs talk
 * through the BroadcastChannel of [RankingDisplayCrossWindow].
 */
object TableQrDisplayLink {
    private val json = Json { ignoreUnknownKeys = true }
    private val themes = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    /** The windows open in this process, by link, with how many show each one. */
    private val localWindows = MutableStateFlow<Map<String, Int>>(emptyMap())

    /** The windows open in other tabs of the browser, as they answered the last [ping]. */
    private val remoteWindows = MutableStateFlow<Set<String>>(emptySet())
    private var listening = false

    /** True when the window of [link] shows white on dark. */
    val dark: StateFlow<Map<String, Boolean>> get() = start().let { themes.asStateFlow() }

    fun isOpen(link: String): Boolean = (localWindows.value[link] ?: 0) > 0 || link in remoteWindows.value

    /** Whether a window of [link] is open, here or in another tab, as it changes. */
    fun openFlow(link: String): Flow<Boolean> {
        start()
        return combine(localWindows, remoteWindows) { local, remote -> (local[link] ?: 0) > 0 || link in remote }
    }

    fun setDark(link: String, dark: Boolean) {
        start()
        themes.update { it + (link to dark) }
        send(TableQrDisplayMessage(link, dark = dark))
    }

    /** A projection of [link] opened in this process. */
    fun opened(link: String, dark: Boolean) {
        start()
        themes.update { it + (link to dark) }
        localWindows.update { it + (link to (it[link] ?: 0) + 1) }
        send(TableQrDisplayMessage(link, open = true))
    }

    fun closed(link: String) {
        localWindows.update { windows ->
            val left = (windows[link] ?: 0) - 1
            if (left > 0) windows + (link to left) else windows - link
        }
    }

    /** Asks the other tabs which projections they show, so a tab closed since then no longer counts. */
    fun ping() {
        start()
        remoteWindows.value = emptySet()
        send(TableQrDisplayMessage("", ping = true))
    }

    /** Forgets everything, between tests. */
    internal fun reset() {
        themes.value = emptyMap()
        localWindows.value = emptyMap()
        remoteWindows.value = emptySet()
    }

    internal fun receive(text: String) {
        val message = runCatching { json.decodeFromString<TableQrDisplayMessage>(text) }.getOrNull() ?: return
        if (message.ping) {
            localWindows.value.keys.forEach { send(TableQrDisplayMessage(it, open = true)) }
            return
        }
        if (message.qrLink.isBlank()) return
        message.dark?.let { dark -> themes.update { it + (message.qrLink to dark) } }
        if (message.open) remoteWindows.update { it + message.qrLink }
    }

    private fun send(message: TableQrDisplayMessage) = RankingDisplayCrossWindow.post(json.encodeToString(message))

    private fun start() {
        if (listening) return
        listening = true
        RankingDisplayCrossWindow.listen(::receive)
    }
}

/** A message between the tabs. It shares the channel of the ranking, whose messages it does not decode. */
@Serializable
internal data class TableQrDisplayMessage(
    val qrLink: String,
    val dark: Boolean? = null,
    val open: Boolean = false,
    val ping: Boolean = false,
)
