# CarPlay Music

Android car music **remote** for low-end head units (`1.0.0`).

Built as a head-unit player for drives with a **toddler** — the optional dancing cat is there to keep little eyes interested on the road, while grown-ups keep control from the phone.

**Stack:** Kotlin, Jetpack Compose, Bluetooth (phone → car)

**How it works:** Play music on your **phone** (Apple Music, Spotify, YouTube Music, etc.). Audio reaches the car over **Bluetooth A2DP**. This app is a head-unit Now Playing / remote-control UI — it does **not** stream audio itself and does **not** create a second Bluetooth pairing.

**UI:** Full-screen **Playing**. **Settings** opens from the gear (Bluetooth, media access, overlay, dancing cat).

## Features

- Session artwork when notification access is granted
- Background media notification (while playing, or while a phone media session is active)
- Optional floating mini player (display-over-apps; off by default)
- Optional genre dancing cat on Playing (off by default; milk rest for last ~20s of a track, resumes ~10s into the next)
- Low-RAM friendly blur gate and artwork downsampling

## Requirements

- Android 8.0+ (`minSdk` 26), target SDK 34
- Phone paired to the head unit with **media audio** (A2DP) enabled
- Optional: notification access (title/art), display-over-apps (mini player), notifications (Android 13+)

## Quick start

```bash
./gradlew :app:assembleDebug          # installable debug (applicationId …debug)
./gradlew :app:assembleRelease        # minified release (R8)
./gradlew :app:testDebugUnitTest
```

Idle Playing stays empty until the phone publishes Now Playing (grant media access for title/art). For phone control, see **[docs/SETUP_BLUETOOTH.md](docs/SETUP_BLUETOOTH.md)**.

**Ship a signed build:** **[docs/RELEASE.md](docs/RELEASE.md)**.

## Docs

| Doc | Contents |
|-----|----------|
| [docs/SETUP_BLUETOOTH.md](docs/SETUP_BLUETOOTH.md) | Pairing, permissions, troubleshooting |
| [docs/AVRCP_COVER_ART.md](docs/AVRCP_COVER_ART.md) | Apple Music album art / AVRCP Cover Art probe + go-no-go |
| [docs/RELEASE.md](docs/RELEASE.md) | Versioning, signing, pre-flight checklist |
| [docs/fonts/OFL_Outfit.txt](docs/fonts/OFL_Outfit.txt) | Outfit font — SIL Open Font License |

## Project layout

```
app/src/main/java/com/carplay/music/
  data/bluetooth/   # A2DP monitor, media keys, session metadata
  domain/           # PlayerFacade, FakePlayer, BluetoothRemotePlayer
  playback/         # FGS + MediaStyle notification
  overlay/          # Optional floating mini player
  ui/               # Playing, Settings, theme, dancing cat
```

## Contributing

Issues and PRs welcome. Keep changes scoped; run unit tests before opening a PR.

## License

[MIT](LICENSE) © 2026 Godswill Okokon. Outfit font is separately licensed under the OFL (see above).
