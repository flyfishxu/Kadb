@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.flyfishxu.kadb.pair

import com.flyfishxu.kadb.cert.CertUtils
import com.flyfishxu.kadb.cert.KadbCertPolicy
import kotlinx.coroutines.runBlocking
import kotlinx.cinterop.toKString
import okio.IOException
import platform.posix.getenv
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class JvmPairingInteropTest {
    /** Opt-in via KADB_PAIRING_PEER_PORT; ordinary tests require no external process. */
    @Test fun pairsWithJvmPeerAndRejectsWrongCode() {
        val port = getenv("KADB_PAIRING_PEER_PORT")?.toKString()?.toInt() ?: return
        val identity = CertUtils.generateNewIdentity(KadbCertPolicy())
        for (wrongCode in listOf(false, true)) {
            val password = (if (wrongCode) "654321" else "123456").encodeToByteArray()
            runBlocking {
                suspend fun pair() = pairDevice("127.0.0.1", port, password, identity.keyPair, "kadb-ios-interop")
                if (wrongCode) assertFailsWith<IOException> { pair() } else pair()
            }
            assertTrue(password.all { it == 0.toByte() }, "Closing pairing must erase the supplied code")
        }
    }
}
