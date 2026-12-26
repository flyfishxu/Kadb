package com.flyfishxu.kadb.transport

import com.flyfishxu.kadb.cert.HostKeySet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resumeWithException

internal actual suspend fun upgradeTls(
    channel: TransportChannel, host: String, port: Int, keys: HostKeySet, timeoutMs: Long
): TransportChannel {
    return try {
        withContext(Dispatchers.IO) {
            suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { channel.close() }
                try {
                    channel.startTls(keys.keyPairs, timeoutMs)
                    continuation.resume(channel, onCancellation = { _, value, _ -> value.close() })
                } catch (error: Throwable) {
                    continuation.resumeWithException(error)
                }
            }
        }
    } catch (error: Throwable) {
        channel.close()
        throw error
    }
}

internal actual fun mapInitialTlsReadError(error: Throwable): Throwable = error
