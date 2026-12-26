# Kadb

[![Maven Central](https://img.shields.io/maven-central/v/com.flyfishxu/kadb.svg)](https://central.sonatype.com/artifact/com.flyfishxu/kadb)

Kadb is a Kotlin Multiplatform ADB client for Android, JVM, and iOS. It connects
directly to `adbd` over TCP or, on Android and desktop JVM, over USB.
You can run shell commands, transfer files, install APKs, and forward ports
without starting an adb server.

## Powered by Kadb

Kadb powers [WearOS Toolbox](https://wearosbox.com/), an Android smartwatch toolbox
for connecting to watches, managing apps, and transferring files.
Both Kadb and WearOS Toolbox are developed by Flyfish Studio.

## Installation

Add Kadb to your app module. In a Kotlin Multiplatform project, place the
dependencies in `commonMain.dependencies`.

```kotlin
dependencies {
    implementation("com.flyfishxu:kadb:2.2.0")
}
```

To discover devices on the local network, add [kadb-mdns](docs/mdns.md).

```kotlin
dependencies {
    implementation("com.flyfishxu:kadb-mdns:2.2.0")
}
```

## Quick Start

To reuse a pairing across app restarts, configure a [persistent host identity](docs/kadbcert.md)
before pairing. See [platform setup](docs/platform.md) for pairing dependencies
and iOS local network permissions.

For Android 11+ wireless debugging, open **Pair device with pairing code** on
the target device. Call `Kadb.pair` from a coroutine with the displayed address,
pairing port, and code.

```kotlin
Kadb.pair("192.168.1.20", 37755, "643102")
```

For subsequent commands, use the **connection port** on the main Wireless
debugging screen. Run blocking operations off the main thread.

```kotlin
Kadb.create("192.168.1.20", 37123).use { kadb ->
    val response = kadb.shell("echo hello")
    check(response.exitCode == 0)
    println(response.output)
}
```

## API Overview

| Capability | API |
| --- | --- |
| Connect to `adbd` over TCP | `Kadb.create(...)` |
| USB discovery / connection | Platform-specific `KadbUsb.devices(...)`, `KadbUsb.create(...)` |
| Wireless pairing | `Kadb.pair(...)` |
| Shell | `shell(...)`, `openShell()`, `openPtyShellSession()` |
| File transfer | `push(...)`, `pull(...)`, `openSync()` |
| APK install | `install(...)`, `installMultiplePaths(...)`, `installMultiple(...)` (Android/JVM), `uninstall(...)` |
| Port forwarding | `tcpForward(...)` |
| Transport reuse | `resetConnection()` |
| Optional mDNS discovery | `KadbMdnsAndroid`, `KadbMdnsJvm`, `KadbMdnsIos` |

## Examples

Use Okio paths for local files on all platforms. Android and JVM also accept
`java.io.File`.

```kotlin
import okio.Path.Companion.toPath

Kadb.create(host, port).use { kadb ->
    kadb.install("app.apk".toPath())
    kadb.push("local.txt".toPath(), "/data/local/tmp/remote.txt")
}
```

Keep the client and the forwarder open while using the forwarded port.

```kotlin
Kadb.create(host, port).use { kadb ->
    kadb.tcpForward(hostPort = 7001, targetPort = 7001).use {
        // Connect to localhost:7001 here.
    }
}
```

## JVM pairing

Add Conscrypt to the JVM runtime classpath for wireless pairing.

```kotlin
dependencies {
    implementation("com.flyfishxu:kadb:2.2.0")
    implementation("org.conscrypt:conscrypt-openjdk-uber:2.5.2")
}
```

## Documentation

- [USB connections](docs/usb.md) — Android and desktop setup, permissions, and connection lifecycle
- [Platform notes](docs/platform.md) — runtime requirements and pairing dependencies
- [mDNS discovery](docs/mdns.md) — discovering wireless debugging endpoints
- [Host identity](docs/kadbcert.md) — managing and persisting ADB credentials
- [Security policy](SECURITY.md) — reporting vulnerabilities privately

## Acknowledgements

- [Dadb](https://github.com/mobile-dev-inc/dadb)
- [libadb-android](https://github.com/MuntashirAkon/libadb-android)
- [spake2-java](https://github.com/Flyfish233/spake2-java)
