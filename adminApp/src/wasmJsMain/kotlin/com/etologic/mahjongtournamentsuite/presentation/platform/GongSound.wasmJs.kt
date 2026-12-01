package com.etologic.mahjongtournamentsuite.presentation.platform

import kotlin.io.encoding.Base64

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """(base64) => {
        if (window.__mtsGong) return;
        window.__mtsGong = 'data:audio/wav;base64,' + base64;
        try { new Audio(window.__mtsGong).load(); } catch (e) {}
    }""",
)
private external fun keepGong(base64: String)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@JsFun(
    """() => {
        try {
            if (!window.__mtsGong) return;
            const audio = new Audio(window.__mtsGong);
            const played = audio.play();
            if (played && played.catch) played.catch(() => {});
        } catch (e) {}
    }""",
)
private external fun ringGong()

private var prepared = false

internal actual fun prepareGongPlatform(wav: ByteArray) {
    if (prepared) return
    prepared = true
    keepGong(Base64.Default.encode(wav))
}

internal actual fun playGongPlatform(wav: ByteArray) {
    prepareGongPlatform(wav)
    ringGong()
}
