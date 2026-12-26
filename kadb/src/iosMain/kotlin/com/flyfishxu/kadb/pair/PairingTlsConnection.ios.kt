package com.flyfishxu.kadb.pair

import com.flyfishxu.kadb.cert.AdbKeyPair
import com.flyfishxu.kadb.transport.PosixTransportChannel
import okio.Closeable
import okio.EOFException

internal actual class PairingTlsConnection actual constructor(
    host: String, port: Int, private val keyPair: AdbKeyPair
) : Closeable {
    private val timeout = PAIRING_TIMEOUT_MS.toLong()
    private val channel = PosixTransportChannel.connect(host, port, timeout)

    actual fun start() = channel.startTls(listOf(keyPair), timeout)
    actual fun exportKeyingMaterial(): ByteArray = channel.exportPairingKey()

    actual fun readFully(bytes: ByteArray) {
        var offset = 0
        while (offset < bytes.size) {
            val count = channel.read(bytes, offset, bytes.size - offset, timeout)
            if (count < 0) throw EOFException("Pairing TLS connection ended")
            offset += count
        }
    }

    actual fun write(bytes: ByteArray) = channel.write(bytes, 0, bytes.size, timeout)
    actual fun cancel() = channel.close()
    actual override fun close() = channel.close()
}
