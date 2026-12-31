# Mes bons d'achat

Android app to track supermarket purchase vouchers. It is made for one person
and one phone (Pixel 8, Android 16), has a French interface, and never uses the
network. Vouchers are added from their PDF or by hand; the home screen shows
their balances and expiry dates, and the till screen shows a barcode to scan
and records purchases. After a barcode was shown without a purchase, the home
screen asks how much was spent. Purchases and balance corrections can be changed
or deleted in the history of their voucher, and empty vouchers go to an archive.

Never commit real vouchers or their PDFs: their numbers can be spent like cash.

## Backup

Android backs up the vouchers, their purchases and their reminders to the Google
account of the phone, about once a day, and puts them back when the app is
installed again.

- It needs Google backup turned on in the settings of the phone, and a screen
  lock (PIN, pattern or password), which encrypts the backup. Without both,
  nothing is backed up.
- The original PDFs are not backed up. A restored voucher works without its PDF.
- A restore lacks the changes made since the last backup. Android ignores a
  backup made by a newer version of the app. Do not count on one made by an app
  signed with another key either.
- A direct transfer to a new phone copies the vouchers and their PDFs.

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

[Renovate](https://docs.renovatebot.com) proposes dependency updates on the
first day of each month. Merging one of its pull requests publishes a release.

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
and offers each update: in **Add app**, enter
`https://github.com/AdrienCos/mes-bons-dachat`.

A debug build is signed with another key, so uninstall it first. This deletes
its data.

## Test builds

Each push to an open pull request that passes the build publishes a pre-release
titled like `PR 9, build 57`, with one APK. It installs next to the real app as
**Bons (test)**, with its own ID (`io.cosson.bonsdachat.test`) and its own
vouchers. Closing the pull request deletes its test builds and their tags.

To follow them in Obtainium, add `https://github.com/AdrienCos/mes-bons-dachat`
a second time with **Add app**, and change these settings:

- **Include prereleases**: on.
- **Filter release titles by regex**: `^PR`.
- **Try inferring app ID from source code**: off, so that Obtainium reads the ID
  from the APK and does not take the test app for the real one.

Keep the default **Sort method**, **Release date**. Obtainium then offers the
newest test build, whichever pull request it comes from.

- When you share a PDF, both apps are listed under **Partager**. Check the name.
- Android refuses an older build. To go back to one, uninstall **Bons (test)**
  first, which deletes its vouchers.
- If a build does not open the vouchers saved by another pull request with a
  newer database, clear the storage of **Bons (test)** in the Android settings,
  which deletes its vouchers. Uninstalling may not help: the backup can bring the
  newer database back.

The builds are signed with a throwaway key, never the release key, from two
repository secrets: `TEST_KEYSTORE_BASE64` and `TEST_KEYSTORE_PASSWORD`. Without
them, as in a pull request from a fork, CI skips the test build and says so in a
notice. To create the key and set both secrets, run this in the development
shell, with `gh` logged in:

```sh
(
  set -e
  dir="$(mktemp -d)"
  trap 'rm -rf "$dir"' EXIT
  export TEST_KEYSTORE_PASSWORD="$(head -c 24 /dev/urandom | base64)"
  keytool -genkeypair -storetype PKCS12 -keystore "$dir/test.p12" \
    -storepass:env TEST_KEYSTORE_PASSWORD -alias test \
    -keyalg RSA -keysize 4096 -validity 36500 -dname 'CN=Bons test'
  base64 -w 0 "$dir/test.p12" |
    gh secret set TEST_KEYSTORE_BASE64 -R AdrienCos/mes-bons-dachat
  printf '%s' "$TEST_KEYSTORE_PASSWORD" |
    gh secret set TEST_KEYSTORE_PASSWORD -R AdrienCos/mes-bons-dachat
)
```

No copy of the key is kept. If it is lost, run the block again, then reinstall
the test app.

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

`nix run .#dummy-vouchers` writes fake vouchers to `dummy-vouchers/`, to test the
PDF import: `adb push dummy-vouchers /sdcard/Download/`.
