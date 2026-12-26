package com.flyfishxu.kadb.pair

import com.flyfishxu.kadb.cert.AdbKeyPair
import java.io.DataInputStream
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.SSLException
import javax.net.ssl.SSLSocket
import okio.Closeable
import okio.IOException

internal actual class PairingTlsConnection actual constructor(
    private val host: String, private val port: Int, keyPair: AdbKeyPair
) : Closeable {
    private val sslContext = SslUtils.getSslContext(keyPair)
    private val tcp = Socket()
    private lateinit var socket: SSLSocket
    private lateinit var input: DataInputStream

    actual fun start() {
        tcp.connect(InetSocketAddress(host, port), PAIRING_TIMEOUT_MS)
        tcp.tcpNoDelay = true
        socket = sslContext.socketFactory.createSocket(tcp, host, port, true) as SSLSocket
        socket.soTimeout = PAIRING_TIMEOUT_MS
        socket.startHandshake()
        input = DataInputStream(socket.inputStream)
    }

    actual fun exportKeyingMaterial(): ByteArray {
        return try {
            val method = getConscryptClass().getMethod(
                "exportKeyingMaterial", SSLSocket::class.java, String::class.java,
                ByteArray::class.java, Int::class.javaPrimitiveType
            )
            method.invoke(null, socket, "adb-label\u0000", null, 64) as ByteArray
        } catch (error: SSLException) {
            throw error
        } catch (error: Throwable) {
            throw SSLException(error)
        }
    }

    actual fun readFully(bytes: ByteArray) = input.readFully(bytes)
    actual fun write(bytes: ByteArray) = socket.outputStream.write(bytes)

    // Closing the underlying socket interrupts connect and blocking Conscrypt I/O.
    actual fun cancel() {
        try {
            tcp.close()
        } catch (_: IOException) {
        }
    }

    actual override fun close() {
        try {
            if (::socket.isInitialized) socket.close()
        } catch (_: IOException) {
        } finally {
            cancel()
        }
    }
}

internal expect fun PairingTlsConnection.getConscryptClass(): Class<*>
