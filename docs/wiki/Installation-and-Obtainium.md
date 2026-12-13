# Installation and Obtainium

## Signed Release APK

1. Open [GitHub Releases](https://github.com/minjeuuu/BOUNZE/releases/latest).
2. Download `BOUNZE-release.apk` along with `SHA256SUMS.txt`.
3. Verify the checksum before installing:
   ```bash
   sha256sum -c SHA256SUMS.txt
   ```
4. Open the APK on Android 8.0 or newer and allow installation from your browser or file manager.

The universal signed APK ships native libraries for `arm64-v8a`, `armeabi-v7a`, and `x86_64` with 16 KB ELF page alignment.

## Automatic Updates with Obtainium

1. Install Obtainium on your Android device.
2. Tap **Add App** and paste `https://github.com/minjeuuu/BOUNZE` (or tap **Add to Obtainium** on [minjeuuu.github.io/BOUNZE](https://minjeuuu.github.io/BOUNZE/)).
3. Obtainium tracks new signed releases automatically without needing an app store.

## Built-In GitHub Updater

Open **Settings -> Vault & About -> Check for Updates** to inspect release notes and install newer signed APKs from inside BOUNZE!.
