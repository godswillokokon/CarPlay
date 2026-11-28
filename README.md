# CarPlay Music

Production-ready Android car music **remote** for low-end head units (`1.0.0`).

**Stack:** Kotlin, Jetpack Compose, Bluetooth (phone → car)

**How it works:** Play music on your **phone** (Apple Music, Spotify, YouTube Music, etc.). Audio reaches the car over **Bluetooth A2DP**. This app is a head-unit Now Playing / remote-control UI — it does **not** stream audio itself and does **not** create a second Bluetooth pairing.

**UI:** Full-screen **Playing**. **Settings** opens from the gear (Bluetooth, media access, overlay, dancing cat).

**Features**
- Session artwork when notification access is granted
- Background media notification (while playing / on Bluetooth)
- Optional floating mini player (display-over-apps)
- Optional genre dancing cat on Playing (off by default)
- Low-RAM friendly blur gate and artwork downsampling

## Quick start

```bash
./gradlew :app:assembleDebug          # installable debug (applicationId …debug)
./gradlew :app:assembleRelease        # minified release
./gradlew :app:testDebugUnitTest
```

Playing seeds a **demo queue paused** when no phone is connected (tap play to exercise the UI). For phone control, see **[docs/SETUP_BLUETOOTH.md](docs/SETUP_BLUETOOTH.md)**.

**Ship a signed build:** **[docs/RELEASE.md](docs/RELEASE.md)**.

Outfit font: SIL Open Font License — [docs/fonts/OFL_Outfit.txt](docs/fonts/OFL_Outfit.txt).
