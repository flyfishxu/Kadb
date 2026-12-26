# mDNS Discovery

The optional `com.flyfishxu:kadb-mdns` module discovers ADB services on the local
network. Use the core `kadb` module to pair with or connect to a discovered device.

## Installation

```kotlin
dependencies {
    implementation("com.flyfishxu:kadb-mdns:2.2.0")
}
```

To pair or connect to a device, include the core library as well.

```kotlin
dependencies {
    implementation("com.flyfishxu:kadb:2.2.0")
    implementation("com.flyfishxu:kadb-mdns:2.2.0")
}
```

## Service Types

| Bonjour service | Discovery state | Use with |
| --- | --- | --- |
| `_adb._tcp`, `_adb-tls-connect._tcp` | `connectDevices` | `Kadb.create(host, port)` |
| `_adb-tls-pairing._tcp` | `pairDevices` | `Kadb.pair(host, port, code)` |

Use the connection port after pairing. It can differ from the pairing port.

## Android

Pass an Android `Context` to `KadbMdnsAndroid`.

```kotlin
val mdns = KadbMdnsAndroid(context)
```

## JVM

```kotlin
val mdns = KadbMdnsJvm()
```

## iOS

Configure [local network access and Bonjour](platform.md#ios) in the app's
`Info.plist` before starting discovery.

```kotlin
val mdns = KadbMdnsIos()
```

## Lifecycle

Call `start()` and collect `state` in a coroutine. Each update includes the
discovery status and the current connection and pairing endpoints.

```kotlin
mdns.start()
try {
    mdns.state.collect { state ->
        state.connectDevices.forEach { println("Connect: ${it.host}:${it.port}") }
        state.pairDevices.forEach { println("Pair: ${it.host}:${it.port}") }
    }
} finally {
    mdns.close()
}
```

Use `stop()` to pause discovery and clear the results. Call `start()` to resume.
Call `close()` when you are finished with the instance.
