# CarPlay Music

Lightweight Android car music player for low-end head units.

**Stack:** Kotlin, Jetpack Compose, Bluetooth (phone → car)

**How it works:** Play music on your **phone** (Apple Music, Spotify, etc.). Audio reaches the car over **Bluetooth A2DP**. This app is a head-unit Now Playing / remote-control UI — it does **not** require an Apple Developer account or MusicKit.

**UI:** Full-screen **Playing** (frosted cover Now Playing). **Settings** opens from the gear at the top right (Bluetooth status).

**Features:** Session artwork when notification access is granted; background media notification; translucent floating mini player (optional overlay permission). **Planned:** optional genre dancing cat (off by default).

## Setup

Playing seeds a **demo track** via FakePlayer when no phone is connected. For phone control over Bluetooth, see **[docs/SETUP_BLUETOOTH.md](docs/SETUP_BLUETOOTH.md)**.

Outfit font: SIL Open Font License — [docs/fonts/OFL_Outfit.txt](docs/fonts/OFL_Outfit.txt).
