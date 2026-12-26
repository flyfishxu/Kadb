/*
 * Copyright (c) 2024 Flyfish-Xu
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package com.flyfishxu.kadb.pair

import com.flyfishxu.kadb.cert.AdbKeyPair
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import okio.Buffer
import okio.IOException
import okio.use

private const val VERSION = 1
private const val SPAKE2_MSG = 0
private const val PEER_INFO = 1
private const val PEER_INFO_SIZE = 8192
private const val ADB_RSA_PUB_KEY: Byte = 0

internal suspend fun pairDevice(
    host: String, port: Int, code: ByteArray, keyPair: AdbKeyPair, deviceName: String
) {
    try {
        val publicKey = keyPair.encodeAdbPublicKey(deviceName)
        currentCoroutineContext().ensureActive()
        PairingTlsConnection(host, port, keyPair).use { transport ->
            suspendCancellableCoroutine<Unit> { continuation ->
                continuation.invokeOnCancellation { transport.cancel() }
                if (continuation.isActive) {
                    continuation.resumeWith(runCatching {
                        transport.start()
                        transport.exchangePeerInfo(code, publicKey)
                    })
                }
            }
        }
    } finally {
        code.fill(0)
    }
}

private fun PairingTlsConnection.exchangePeerInfo(code: ByteArray, publicKey: ByteArray) {
    // Bind SPAKE2 to this TLS session before exchanging the two ADB pairing frames.
    val binding = exportKeyingMaterial()
    val password = code + binding
    val auth = try {
        PairingAuthCtx.createAlice(password) ?: throw IOException("Unable to create PairingAuthCtx.")
    } finally {
        binding.fill(0)
        password.fill(0)
    }
    try {
        val peerMessage = exchangeFrame(SPAKE2_MSG, auth.msg)
        val initialized = try {
            auth.initCipher(peerMessage)
        } catch (error: Exception) {
            throw IOException("Invalid SPAKE2 message", error)
        }
        if (!initialized) throw IOException("Could not exchange SPAKE2 messages.")

        val info = ByteArray(PEER_INFO_SIZE)
        info[0] = ADB_RSA_PUB_KEY
        publicKey.copyInto(info, destinationOffset = 1, endIndex = minOf(publicKey.size, info.size - 1))
        val encrypted = auth.encrypt(info) ?: throw IOException("Could not encrypt peer info.")
        val peer = auth.decrypt(exchangeFrame(PEER_INFO, encrypted))
        if (peer?.size != PEER_INFO_SIZE) {
            throw IOException("Invalid pairing peer info.")
        }
    } finally {
        auth.destroy()
    }
}

private fun PairingTlsConnection.exchangeFrame(type: Int, payload: ByteArray): ByteArray {
    // ADB pairing header: version, type, big-endian payload length.
    val header = Buffer().writeByte(VERSION).writeByte(type).writeInt(payload.size).readByteArray()
    write(header)
    write(payload)
    readFully(header)
    val response = Buffer().write(header)
    if (response.readByte().toInt() != VERSION || response.readByte().toInt() != type) {
        throw IOException("Unexpected pairing frame header")
    }
    val size = response.readInt()
    if (size !in 1..(2 * PEER_INFO_SIZE)) throw IOException("Invalid pairing payload size: $size")
    return ByteArray(size).also { readFully(it) }
}
