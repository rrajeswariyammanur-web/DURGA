# DURGA Pickles & Dry Fruits

Android shopping app built with Kotlin and Jetpack Compose.

## Android package identity

- Release application ID: `com.durga.picklesdryfruits`
- Debug/testing application ID: `com.durga.picklesdryfruits.debug`
- Current version: `1.0.1` (versionCode `2`)
- Keep the release application ID unchanged after distribution.
- Increase versionCode for every new release.

## Permanent release signing — important

Android accepts an in-place app update only when the application ID matches, the signing certificate matches, and the incoming versionCode is higher. GitHub-hosted runners have temporary debug signing keys, so debug APKs are for testing only and must not be used as the customer release/update channel.

The release APK is signed using one persistent private keystore provided through GitHub Actions Secrets. Never commit the keystore or its passwords.

### Create the permanent keystore (Windows)

Run this once in a safe local folder using a JDK:

```powershell
keytool -genkeypair -v -keystore durga-release.jks -keyalg RSA -keysize 4096 -validity 10000 -alias durga-release
```

Keep the keystore and passwords backed up securely. Do not regenerate this keystore for later versions.

Create a Base64 value for GitHub Actions:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes(".\durga-release.jks")) | Set-Clipboard
```

In GitHub, open **Settings → Secrets and variables → Actions → New repository secret** and add these four secrets:

| Secret name | Value |
|---|---|
| `DURGA_KEYSTORE_BASE64` | Base64 value copied to clipboard |
| `DURGA_KEYSTORE_PASSWORD` | Keystore password entered when creating the key |
| `DURGA_KEY_ALIAS` | `durga-release` |
| `DURGA_KEY_PASSWORD` | Key password entered when creating the key |

Never paste these secrets into chat, issues, source files, or commits.

After all four secrets are configured, run **Actions → Android CI and Release → Run workflow**. Download the artifact named `durga-release-v...` for installation and future updates. The `durga-debug-testing-only` artifact is a separate `.debug` app and is not the release/update APK.

## Migration from old debug builds

Older GitHub Actions debug APKs use the `.debug` application ID and temporary debug signing. The first persistent release APK has the release ID `com.durga.picklesdryfruits`, so it installs as a separate app rather than updating the old debug app. Keep the old app until the signed release is installed and verified. Future signed releases using the same keystore will update the release app in place.

If a previous release with the same release application ID was signed by a different key, Android will reject the new release. Do not uninstall it until its data and signing identity have been assessed.

## Build

Open the repository in Android Studio and allow Gradle sync. GitHub Actions builds a debug test APK on pushes and pull requests. It builds a distributable signed release APK only after all four signing secrets are configured.
