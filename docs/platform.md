# Platform Notes

This page documents the platform-specific runtime requirements and behavior differences for Kadb.

## Build compatibility

The Android and JVM artifacts target Java 17 and use Kotlin 2.2 metadata.
Android apps need `compileSdk 36` or higher. Building Kadb from source
requires JDK 25.

## Support Matrix

| Area | Android | JVM | iOS 15+ |
| --- | --- | --- | --- |
| Direct `adbd` connection | Yes | Yes | Yes, TCP |
| Shell / shell v2 | Yes | Yes | Yes |
| File transfer | Yes | Yes | Yes, Okio `Path` / `Source` / `Sink` |
| APK install / uninstall | Yes | Yes | Yes, use `installMultiplePaths` for split APKs |
| TCP forward | Yes | Yes | Yes |
| Wireless pairing | Yes | Yes | Yes |
| Optional mDNS discovery | Yes | Yes | `KadbMdnsIos` |
| USB Host discovery / connection | Yes, `KadbUsb` | Yes, `KadbUsb` (Java 25+) | No |

## Android

Kadb requires Android 6.0 (API 23) or later. For [mDNS discovery](mdns.md#android),
pass an Android `Context` to `KadbMdnsAndroid`.

### Android packaging

If Gradle reports duplicate `META-INF/LICENSE.md` entries from Bouncy Castle,
merge the license files in the app module:

```kotlin
android {
    packaging.resources.merges += "META-INF/LICENSE.md"
}
```

### USB Host

See [Android USB](usb.md) for permission handling, connection ownership and device requirements.

### Pairing

Kadb uses the platform Conscrypt provider for wireless pairing on Android 10
and later. On Android 6 through 9, include `org.conscrypt:conscrypt-android`
in the app. Pairing requires TLS 1.3 and TLS key export.

## JVM

### USB

Desktop USB requires the [optional Java Does USB dependency](usb.md#desktop-jvm) on macOS, Linux, and Windows.
Run on Java 25+ with `--enable-native-access=ALL-UNNAMED` (or grant the named
`net.codecrete.usb` module native access when using the module path).
See [desktop USB](usb.md#desktop-jvm) for device access and driver requirements.

### Pairing

Add Conscrypt to the JVM runtime classpath for wireless pairing.

```kotlin
dependencies {
    implementation("com.flyfishxu:kadb:2.2.0")
    implementation("org.conscrypt:conscrypt-openjdk-uber:2.5.2")
}
```

## iOS

Kadb supports iOS 15+ on arm64 devices (`iosArm64`) and Apple Silicon simulators
(`iosSimulatorArm64`). Run shell commands, file transfers, and APK installations
off the main thread. Kadb bundles [BoringSSL](../kadb/third_party/boringssl/LICENSE) for wireless pairing.

In your app's `Info.plist`, configure local network access for the features you use.

- **LAN connections** — Set `NSLocalNetworkUsageDescription` to explain why the app connects to Android devices.
- **Bonjour discovery** — For `KadbMdnsIos`, add the [service types](mdns.md#service-types) to `NSBonjourServices`. The defaults are `_adb._tcp`, `_adb-tls-connect._tcp`, and `_adb-tls-pairing._tcp`.

## Identity and Host Auth

By default, Kadb keeps its host key in memory. Configure a
[persistent key store](kadbcert.md#configure) before pairing to reuse the
same identity across app restarts.

## Related Docs

- [Project README](../README.md)
- [mDNS Discovery](mdns.md)
- [KadbCert](kadbcert.md)
