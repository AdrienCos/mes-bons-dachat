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

## Releases

Every push to `main` that passes the build publishes a GitHub release with one
signed APK, unless it only changes Markdown files. Versions are
`YEAR.MONTH.COUNTER`, in Paris time: `2026.12.1`, `2026.12.2`, then `2027.1.1`.
The counter is one more than the highest release tag of the month, such as
`v2026.12.1`. Do not delete the latest release tag of the current month, or its
number would be reused.

The release job reads two repository secrets:

- `RELEASE_KEYSTORE_BASE64`: a PKCS12 keystore, base64 encoded, whose key has
  the alias `release`.
- `RELEASE_KEYSTORE_PASSWORD`: the password of both the keystore and the key.

**Keep a copy of the keystore and its password outside GitHub**, which never
shows a secret again. Android only accepts an update signed with the same key.
If the key is lost, the app can only be replaced by uninstalling it, which
deletes its data.

To sign a release locally, set `RELEASE_KEYSTORE_FILE` to the path of a
keystore and `RELEASE_KEYSTORE_PASSWORD`, then run
`./gradlew --no-configuration-cache assembleRelease`; the flag keeps the
password out of Gradle's cache on disk. Without these variables, the release
APK is unsigned and cannot be installed.

## Install with Obtainium

[Obtainium](https://obtainium.imranr.dev) installs the app from the releases
and offers each update. The repository is private, so it needs a token.

1. On GitHub, create a
   [fine-grained personal access token](https://github.com/settings/personal-access-tokens/new)
   with access to **only this repository** and the **Contents: Read-only**
   repository permission. When it expires, updates stop until you replace it.
2. In Obtainium, paste it in **Settings > Source-specific > GitHub access
   token**.
3. In **Add app**, enter `https://github.com/AdrienCos/mes-bons-dachat`.

A debug build is signed with another key, so uninstall it first. This deletes
its data.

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
