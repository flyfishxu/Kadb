# USB connections

## Android USB Host

Enable USB debugging on the target device and use a data-capable cable.
The controlling Android device must support USB Host (OTG).

Declare the optional feature in the application manifest:

```xml
<uses-feature android:name="android.hardware.usb.host" android:required="false" />
```

Enumerate and let the user choose a device:

```kotlin
val manager = requireNotNull(context.getSystemService(UsbManager::class.java))
val devices = KadbUsb.devices(manager)
```

Use `UsbManager.requestPermission(device, pendingIntent)` if permission is missing.
Handle the result in the application and verify `manager.hasPermission(device)`.
This permission is separate from the target device's “Allow USB debugging” prompt.
Kadb does not display either prompt itself and does not use wireless pairing for USB.

After permission is granted, perform blocking operations on an I/O dispatcher:

```kotlin
withContext(Dispatchers.IO) {
    KadbUsb.create(context, device).use { kadb ->
        val response = kadb.shell("echo hello")
        check(response.exitCode == 0)
    }
}
```

The first command opens the ADB interface and authenticates with the
[host identity](kadbcert.md). Share one Kadb client per device across concurrent
operations. Close each stream when its operation ends.

If the device is waiting for authorization, set a deadline in the app and close
the client on timeout or cancellation. A coroutine timeout alone cannot interrupt
a blocking USB call. After reconnecting the cable, enumerate devices and check
permission again.

## Desktop JVM

For desktop USB, add [Java Does USB](https://github.com/manuelbl/JavaDoesUSB/tree/v1.3.0)
to the JVM application. This dependency is optional so network ADB and mDNS can
run on Java 17. Android USB Host uses the platform API.

```kotlin
dependencies {
    runtimeOnly("net.codecrete.usb:java-does-usb:1.3.0")
}
```

Use Java 25+ and grant native access with `--enable-native-access=ALL-UNNAMED` on the
classpath, or `--enable-native-access=net.codecrete.usb` on the module path. Gradle
applications/Compose Desktop distributions must pass that option to their runtime JVM.

```kotlin
import com.flyfishxu.kadb.usb.KadbUsb

val devices = KadbUsb.devices()
// Display productName, manufacturer, serialNumber, vendorId and productId to the user.
val selected = devices.single { it.serialNumber == expectedSerial }
KadbUsb.create(selected).use { kadb ->
    check(kadb.shell("echo desktop-usb").output.trim() == "desktop-usb")
}
```

Use one client per device. The first command claims the ADB interface and may
trigger an authorization prompt for the [host identity](kadbcert.md). Closing
the client releases the interface. After unplugging a device, enumerate it again.
`isConnected` reports physical attachment only.

If another tool owns the ADB interface, release it before connecting.

- On macOS, check whether a running adb server holds the interface.
- On Linux, install libudev/systemd and grant USB device access, typically with a udev rule.
- On Windows, use a compatible WinUSB driver for the ADB interface.

These platform requirements follow the [backend documentation](https://github.com/manuelbl/JavaDoesUSB/tree/v1.3.0#platform-specific-considerations).
