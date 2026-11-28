# Apple Music (MusicKit) setup

This app plays Apple Music on Android via **MusicKit**. Until the MusicKit AARs and tokens are configured, the app uses **FakePlayer** and still builds normally.

## Prerequisites

- [Apple Developer](https://developer.apple.com) account
- Active **Apple Music** subscription for the test Apple ID
- **Apple Music** app installed on the test device
- **Physical ARM Android device** (MusicKit playback AARs typically lack reliable emulator/x86 support)
- Network access on the device

## 1. Enable MusicKit

1. Open [Certificates, Identifiers & Profiles](https://developer.apple.com/account/resources/identifiers/list)
2. Create or select an **App ID**
3. Enable **MusicKit** under App Services
4. Create a **MusicKit** key (Keys → create key → enable MusicKit)
5. Download the `.p8` private key once; note **Key ID** and **Team ID**

Never commit the `.p8` file (see `.gitignore`).

## 2. Developer token (JWT)

Apple Music API and MusicKit auth require a **developer token** (JWT signed with the MusicKit key).

For local debug (v1):

1. Generate a JWT (many teams use a small script with `ES256`, Team ID, Key ID, and the `.p8`)
2. Put it in `local.properties` (gitignored):

```properties
sdk.dir=/path/to/Android/sdk
MUSICKIT_DEVELOPER_TOKEN=eyJhbGciOi...
```

Rebuild after changing the token so `BuildConfig.MUSICKIT_DEVELOPER_TOKEN` updates.

Or keep it out of the project and paste only into a secure local env when wiring Steps 9–11.

Production apps should serve short-lived tokens from your backend — not ship a long-lived JWT in the APK. That backend is **out of scope for v1**.

## 3. Download MusicKit SDK for Android

1. Visit [MusicKit](https://developer.apple.com/musickit/) → Android section
2. Download the SDK archive (Apple Developer sign-in required)
3. Copy the auth and media-playback `.aar` files into:

```text
vendor/musickit/
```

Typical names (versions may differ):

- `musickitauth-release-*.aar`
- `mediaplayback-release-*.aar`

See [vendor/musickit/README.md](../vendor/musickit/README.md).

AARs are **gitignored**. Do not commit them.

## 4. Gradle behavior

`app/build.gradle.kts` picks up every `*.aar` under `vendor/musickit/` when present.

- **No AARs:** app builds; `BuildConfig.MUSICKIT_AVAILABLE == false`; FakePlayer only
- **AARs present:** they are on the compile/runtime classpath; `MUSICKIT_AVAILABLE == true` for later MusicKit wiring (Steps 9–11)

Verify without AARs:

```bash
./gradlew :app:assembleDebug
```

## 5. Device checklist before auth/playback steps

- [ ] Physical ARM device (not only emulator)
- [ ] Apple Music app installed and you can sign in
- [ ] Valid Apple Music subscription on that account
- [ ] Developer JWT available for debug
- [ ] Auth + playback AARs in `vendor/musickit/`
- [ ] Internet connectivity

## 6. What comes next in this project

| Step | Work |
|------|------|
| 9 | MusicKit auth + Music User Token storage |
| 10 | Apple Music API library browse |
| 11 | MusicKit playback behind `PlayerFacade` |
| 12 | Wire library → queue → Now Playing / Up Next |

## References

- [MusicKit](https://developer.apple.com/musickit/)
- [Apple Music API](https://developer.apple.com/documentation/applemusicapi)
- [User authentication for MusicKit](https://developer.apple.com/documentation/applemusicapi/user-authentication-for-musickit)
- [Generating developer tokens](https://developer.apple.com/documentation/applemusicapi/generating-developer-tokens)
