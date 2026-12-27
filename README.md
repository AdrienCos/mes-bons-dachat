# Mes bons d'achat

Android app to track supermarket purchase vouchers. It is made for one person
and one phone (Pixel 8, Android 16), has a French interface, and never uses the
network. For now it only shows an empty home screen.

Never commit real vouchers or their PDFs: their numbers can be spent like cash.

## Development shell

You need x86_64 Linux and [Nix](https://nixos.org) with flakes enabled. The
shell provides the JDK, the Android SDK and `adb`; the Gradle wrapper downloads
Gradle.

```sh
nix develop
```

By entering it, you accept the Android SDK licence. Run the commands below
inside this shell.

## Build and test

```sh
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest   # unit tests
./gradlew lintDebug           # app/build/reports/lint-results-debug.html
```

## Install on a phone over Wi-Fi

The phone and the computer must be on the same network.

1. On the phone, enable **Developer options**, then **Wireless debugging**.
2. The first time, tap **Pair device with pairing code** and run
   `adb pair <ip>:<pairing port>` with the address and code shown.
3. Run `adb connect <ip>:<port>` with the address on the main
   **Wireless debugging** screen. Its port differs from the pairing port.
4. Run `./gradlew installDebug`.

## Emulator

`nix run .#emulator` starts a temporary Android 16 device. It needs `/dev/kvm`
and downloads a large system image the first time.
