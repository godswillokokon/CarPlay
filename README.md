# CarPlay Music

Lightweight Android car music player for low-end head units.

**Stack:** Kotlin, Jetpack Compose, Apple Music (MusicKit)

**Features (planned):** Now Playing with cover art and seek controls, Up Next queue, background playback with media notification, translucent floating mini player, optional genre dancing cat (off by default).

## Apple Music setup

The UI runs on **FakePlayer** until MusicKit is configured. See **[docs/SETUP_APPLE_MUSIC.md](docs/SETUP_APPLE_MUSIC.md)** for developer tokens, AAR install under `vendor/musickit/`, and device requirements.