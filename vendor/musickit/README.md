# MusicKit Android AARs (local vendor drop)

Place Apple’s **MusicKit for Android** `.aar` files in this folder.

## Expected files

Download from [MusicKit → Android](https://developer.apple.com/musickit/) (Apple Developer account required). Filenames vary by SDK version; both of these roles are required for later steps:

| Role | Example filename |
|------|------------------|
| Authentication | `musickitauth-release-1.1.2.aar` |
| Media playback | `mediaplayback-release-1.1.1.aar` |

## Rules

- **Do not commit** `.aar` files — they are gitignored (`*.aar` / `vendor/musickit/*.aar`)
- Apple does not allow redistributing these binaries in public packages
- The app **builds without** any AARs here (FakePlayer path)

## After dropping AARs

```bash
./gradlew :app:assembleDebug
```

`BuildConfig.MUSICKIT_AVAILABLE` becomes `true` when at least one `.aar` is present. Auth and playback integration use that in Steps 9–11.

Full setup: [docs/SETUP_APPLE_MUSIC.md](../../docs/SETUP_APPLE_MUSIC.md)
