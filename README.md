# Arca

A lightweight Android file manager that keeps files across multiple clouds (Telegram, Google Drive, Dropbox, MEGA) behind one clean interface.

## Status: v0.1.0 foundation

Working now:
- Home, Files (with search), Categories, Transfers, Accounts, Settings
- Room-backed unified index
- `StorageProvider` abstraction that every cloud plugs into
- `LocalDemoProvider` with sample files so every screen has content

Listed but not connected yet: Telegram, Dropbox, Google Drive, MEGA.

## Build the APK in the cloud (no Android Studio needed)

One-time setup (the connected token can't create workflow files, so this step is manual):

1. On GitHub, open this repo and click **Add file > Create new file**.
2. Name it exactly: `.github/workflows/android.yml`
3. Paste the block below and click **Commit changes**.

```yaml
name: Android CI

on:
  push:
    branches: [ "main" ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Set up Android SDK
        uses: android-actions/setup-android@v3

      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.10.2'

      - name: Build debug APK
        run: gradle :app:assembleDebug --stacktrace

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: arca-debug-apk
          path: app/build/outputs/apk/debug/*.apk
          if-no-files-found: error
```

Getting the APK:
1. Open the **Actions** tab. The build starts automatically and takes about 5 to 8 minutes.
2. A green tick means success. Open the run and download **arca-debug-apk** under **Artifacts**.
3. Unzip it, copy the `.apk` to your phone and install it (allow installs from unknown sources).

A red cross means the build failed. Open the run, click the failed step, and copy the first red error line.

## Roadmap

1. Dropbox (OAuth PKCE)
2. Google Drive (`drive.file` scope)
3. Telegram (TDLib, needs a native library)
4. MEGA (SDK, needs a native library)
5. Vault (AES-256-GCM encryption on the phone)
