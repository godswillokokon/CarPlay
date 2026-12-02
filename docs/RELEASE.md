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
| Foreground service | While playing, or while a phone media session is active | Same |
| Floating mini | Off by default | Off by default |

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

Without signing properties, **release is signed with the debug keystore** so you can sideload onto a head unit (`app-release.apk`). Prefer setting the four `RELEASE_*` properties above for a real production key before wider distribution.

## R8 mapping (crash deobfuscation)

After each shipped release, archive:

```
app/build/outputs/mapping/release/mapping.txt
```

Keep it keyed by `versionCode` / `versionName` (e.g. `mappings/1-1.0.0.txt`). Do not commit the file to a public repo if you treat stack traces as sensitive; store it with your release artifacts.

## Play Store note

This project targets **API 34** for sideload / OEM head units. Google Play currently requires a higher `targetSdk` for new apps and updates — bump `compileSdk` / `targetSdk` and retest BT / FGS / overlay before a Play upload.

## Pre-flight checklist

- [ ] Pair phone once in **system** Bluetooth (media audio on)
- [ ] Grant Nearby devices / Bluetooth if prompted
- [ ] Optional: notification access for title/art (also enables media FGS while the phone session is active)
- [ ] Optional: display-over-apps + enable floating mini in Settings
- [ ] Optional: POST_NOTIFICATIONS on Android 13+
- [ ] Confirm no second Bluetooth pairing is required
- [ ] Archive `mapping.txt` for this `versionCode`
- [ ] Smoke-test on the target ~2 GB / Android 14 head unit

See also [SETUP_BLUETOOTH.md](SETUP_BLUETOOTH.md).
