package com.etologic.mahjongtournamentsuite.domain.repository

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import kotlin.concurrent.Volatile
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/**
 * Marks the first reads of a screen that opens: a read with [RefreshMode.IF_CHANGED] or [RefreshMode.CACHED] gives the
 * value the device already holds at once, also an old one or one saved before the app started, and does not ask the
 * server. Only a read with nothing held, or with a value that a write made old, loads. The screen shows that value at
 * once and, when [CacheFirstRead.usedCache] says something came from the device, checks for changes right after.
 */
class CacheFirst private constructor() : AbstractCoroutineContextElement(Key) {
    /** A read gave a held value without asking the server, so it can be old. */
    @Volatile
    var usedCache: Boolean = false
        private set

    internal fun noteUsedCache() {
        usedCache = true
    }

    companion object Key : CoroutineContext.Key<CacheFirst> {
        internal fun create() = CacheFirst()
    }
}

/** The answer of [cacheFirst], and whether some of it came from the device without asking the server. */
data class CacheFirstRead<T>(val value: T, val usedCache: Boolean)

/** Runs [block] with [CacheFirst]: its reads give what the device holds at once. */
suspend fun <T> cacheFirst(block: suspend () -> T): CacheFirstRead<T> {
    val element = CacheFirst.create()
    val value = withContext(element) { block() }
    return CacheFirstRead(value, element.usedCache)
}

/** True inside [cacheFirst]: a read gives what the device holds and asks the server nothing it can avoid. */
suspend fun isCacheFirst(): Boolean = currentCoroutineContext()[CacheFirst] != null

/** A read inside [cacheFirst] gave a held value without asking the server, so the screen checks for changes after. */
suspend fun noteCachedRead() {
    currentCoroutineContext()[CacheFirst]?.noteUsedCache()
}

/**
 * The first read of a screen: [read] runs inside [cacheFirst], so what the device holds shows at once, and runs again
 * as a normal check right after when some of it came from the device.
 */
suspend fun showCachedThenCheck(read: suspend () -> Unit) {
    if (cacheFirst(read).usedCache) read()
}
