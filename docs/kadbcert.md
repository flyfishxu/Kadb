# Host identity with KadbCert

`KadbCert` manages the host identity shared by Kadb clients. The default store
keeps the private key in memory. To reuse the same identity after an app restart,
configure a persistent store before pairing or connecting.

## Configure

Pass an Okio path in your app's private storage.

```kotlin
import com.flyfishxu.kadb.cert.KadbCert
import com.flyfishxu.kadb.cert.OkioFilePrivateKeyStore
import okio.Path

fun configureIdentity(keyPath: Path) {
    KadbCert.configure(store = OkioFilePrivateKeyStore(keyPath))
}
```

For custom storage, implement `KadbPrivateKeyStore` with `readPrivateKeyPem()`,
`writePrivateKeyPemAtomic(...)`, and `clear()`.

## Manage the identity

| Method | Behavior |
| --- | --- |
| `ensureReady()` | Load the stored key or generate one and return the identity snapshot. |
| `rotate()` | Generate and save a new key. Devices may require authorization again. |
| `importPrivateKey(privateKeyPem)` | Save an existing PKCS#8 PEM private key. |
| `importIdentity(privateKeyPem, certificatePem)` | Use a valid matching certificate for the current session. Only the private key is saved. |
| `exportIdentityOrNull()` | Return the default identity snapshot, or `null` if no key exists. |
| `exportPrivateKeyOrNull()` | Return the default private key in PEM format, or `null` if absent. |
| `clear()` | Remove the stored key and reset the in-memory identity. |

Kadb generates a certificate when it loads a stored key. The certificate
fingerprint and expiration date can change even when the private key stays the same.

## Additional keys

Pass extra PEM keys to `KadbCert.configure(additionalPrivateKeysPem = ...)` alongside
the store. Kadb keeps them in memory and ignores malformed entries. Classic ADB
authentication tries the default key first, then the extra keys. TLS can select
a matching key requested by the device. Pairing and exports use the default key.

## Policy defaults

`KadbCertPolicy` supports RSA-2048 keys. Generated certificates default to
3,650 days of validity and the subject `C=US, O=Android, CN=Adb`.

By default, Kadb replaces a stored private key it cannot parse. Set
`autoHealInvalidPrivateKey = false` to report the error and preserve the stored data.
