package com.etologic.mahjongtournamentsuite.presentation.screen

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(message) => {
        if (typeof BroadcastChannel === 'undefined') return;
        if (!globalThis.__mtsRankingChannel) globalThis.__mtsRankingChannel = new BroadcastChannel('mts-ranking-display');
        globalThis.__mtsRankingChannel.postMessage(message);
    }""",
)
private external fun postRankingMessage(message: String)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(onMessage) => {
        if (typeof BroadcastChannel === 'undefined') return;
        if (!globalThis.__mtsRankingChannel) globalThis.__mtsRankingChannel = new BroadcastChannel('mts-ranking-display');
        globalThis.__mtsRankingChannel.addEventListener('message', (event) => {
            if (typeof event.data === 'string') onMessage(event.data);
        });
    }""",
)
private external fun listenRankingMessages(onMessage: (String) -> Unit)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("() => typeof document === 'undefined' || document.visibilityState !== 'hidden'")
private external fun documentVisible(): Boolean

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(onChange) => {
        if (typeof document === 'undefined') return () => {};
        const listener = () => onChange(document.visibilityState !== 'hidden');
        document.addEventListener('visibilitychange', listener);
        return () => document.removeEventListener('visibilitychange', listener);
    }""",
)
private external fun listenDocumentVisibility(onChange: (Boolean) -> Unit): JsAny

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun("(stop) => stop()")
private external fun callStop(stop: JsAny)

/** The projected ranking opens in another tab: the tabs of the app talk through a BroadcastChannel of the browser. */
internal actual object RankingDisplayCrossWindow {
    actual val betweenTabs: Boolean = true

    actual fun post(message: String) = postRankingMessage(message)

    actual fun listen(onMessage: (String) -> Unit) = listenRankingMessages(onMessage)

    actual fun pageVisible(): Boolean = documentVisible()

    @OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
    actual fun listenVisibility(onChange: (Boolean) -> Unit): () -> Unit {
        val stop = listenDocumentVisibility(onChange)
        return { callStop(stop) }
    }
}

actual val rankingControlsInSeparateScreen: Boolean = true
