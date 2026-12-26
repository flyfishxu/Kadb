package com.flyfishxu.kadb.pair

import com.flyfishxu.kadb.cert.AdbKeyPair
import okio.Closeable

internal const val PAIRING_TIMEOUT_MS = 10_000

/** Cancellation interrupts I/O only. The pairing worker owns cleanup. */
internal expect class PairingTlsConnection(host: String, port: Int, keyPair: AdbKeyPair) : Closeable {
    fun start()
    fun cancel()
    fun exportKeyingMaterial(): ByteArray
    fun readFully(bytes: ByteArray)
    fun write(bytes: ByteArray)
    override fun close()
}
