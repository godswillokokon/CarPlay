# Release / production build

## Version

Configured in `app/build.gradle.kts`:

- `versionName` — user-facing (currently `1.0.0`)
- `versionCode` — integer for installers / stores (bump on every release)

## Debug vs release

| | Debug | Release |
|--|--------|---------|
| Application id | `com.carplay.music.debug` | `com.carplay.music` |
| Minify / shrink | Off | On (R8) |
| StrictMode | On | Off |
| Demo queue | Seeded **paused** | Seeded **paused** |
| Foreground service | Only while playing (demo) or Bluetooth session | Same |

## Sign a release APK / AAB

1. Create a keystore (once):

```bash
keytool -genkey -v -keystore release.keystore -alias carplay \
  -keyalg RSA -keysize 2048 -validity 10000
```

2. Add to **`local.properties`** (never commit):

```properties
RELEASE_STORE_FILE=release.keystore
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=carplay
RELEASE_KEY_PASSWORD=...
```

3. Build:

```bash
./gradlew :app:assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk

./gradlew :app:bundleRelease
# AAB: app/build/outputs/bundle/release/app-release.aab
```

Without signing properties, AGP still builds a release artifact (unsigned / debug-signed depending on AGP). Prefer setting the four properties above for installable releases.

## Pre-flight checklist

- [ ] Pair phone once in **system** Bluetooth (media audio on)
- [ ] Grant Nearby devices / Bluetooth if prompted
- [ ] Optional: notification access for title/art
- [ ] Optional: display-over-apps for floating mini
- [ ] Optional: POST_NOTIFICATIONS on Android 13+
- [ ] Confirm no second Bluetooth pairing is required
- [ ] Smoke-test on the target ~2 GB / Android 14 head unit

See also [SETUP_BLUETOOTH.md](SETUP_BLUETOOTH.md).
