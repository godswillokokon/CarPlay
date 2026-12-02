# Bluetooth phone → car setup

This app does **not** stream Apple Music (or any service) itself. Your **phone** plays the music; the head unit receives audio over Bluetooth and this app remote-controls playback.

## Requirements

1. Android head unit (or phone/emulator for UI-only demo)
2. A phone with a music app (Apple Music, Spotify, YouTube Music, etc.)
3. Bluetooth pairing between phone and head unit
4. Phone connected as the **A2DP audio source** (normal “Bluetooth audio” / media profile)

## Pairing (device)

1. On the head unit, open system **Bluetooth** settings and make the unit discoverable (or start pairing).
2. On the phone, pair with the head unit and enable **media audio** / A2DP.
3. Start playback in a music app **on the phone**.
4. Confirm sound comes from the car speakers.

## What this app does

| Feature | Notes |
|---------|--------|
| Transport (play / pause / next / prev) | Sent as media keys over AVRCP when the phone is the active Bluetooth audio source |
| Title / artist / artwork | Shown when Android exposes an active media session (varies by OEM) |
| Shade / lock-screen controls | Foreground media notification while playing, or while a phone media session is active (same transport; no second audio stream) |
| Floating mini player | Optional “Display over other apps” (off by default) — translucent bar while playing in background |
| Dancing cat | Optional (Settings / paw icon); genre-based motion on Playing only; default off; milk rest for last ~20s of a track, resumes ~10s into the next |
| Queue / Up Next | Usually **not** available over Bluetooth |
| Idle Now Playing | Empty until the phone publishes a media session (grant media access for title/art) |

## Permissions

- `BLUETOOTH` / `BLUETOOTH_ADMIN` (API ≤ 30) and `BLUETOOTH_CONNECT` (API 31+) — list paired devices and connection status
- On Android 12+, grant **Nearby devices** / Bluetooth when the app asks (Settings → Allow Bluetooth)
- **Notification access** (Settings → Allow media access) — lets the app read Now Playing title/artist/artwork from the phone’s media session. Transport keys still work without it.
- **Display over other apps** (Settings → Allow display over apps) — optional floating mini player while music plays in the background. Without it, use the media notification only.

## Remote player (library)

`BluetoothRemotePlayer` implements `PlayerFacade`:

- Play / pause / next / previous → media keys (`AudioManager.dispatchMediaKeyEvent`)
- Metadata / position / seek → active `MediaSession` when notification access is granted
- Queue / shuffle / repeat → phone-owned (no-ops locally)

## In-app status

Settings (gear on Playing) shows:

- Bluetooth off / permission needed / unsupported
- Paired devices
- Best-effort **Connected** when ACL or A2DP reports a link (OEM-dependent on head units)

Use **Open system Bluetooth** in Settings to pair. **Refresh status** after connecting.

## Emulator

The emulator typically has **no** real phone A2DP link. Expect “no paired phones” or adapter quirks. Open **Playing** — idle stays empty until a phone media session appears.

## Apple Music album artwork (AVRCP Cover Art)

Cover art from iPhone over Bluetooth is fetched by the **system AVRCP Controller** (BIP), not by this app. This app only displays art already published in `MediaMetadata`.

- Field proof: Settings → **Dump now-playing metadata** (logcat tag `CarPlayArtProbe`)
- ADB probe: [`scripts/avrcp_cover_art_probe.sh`](../scripts/avrcp_cover_art_probe.sh)
- Full investigation / go-no-go: [AVRCP_COVER_ART.md](AVRCP_COVER_ART.md)

## Troubleshooting

| Symptom | What to try |
|---------|-------------|
| Permission banner | Settings → Allow Bluetooth, then Refresh status |
| No sound in car | Confirm phone Bluetooth **Media** is on; restart music app; re-pair |
| Shows paired but not connected | Reconnect media audio on the phone; pull app to foreground and Refresh |
| Controls do nothing | Music focused on phone? Some OEMs block AVRCP; try another music app |
| No title / artwork | Settings → Allow media access; then Dump now-playing metadata |
| Title but no cover | Often OEM stack lacks AVRCP CT Cover Art — see [AVRCP_COVER_ART.md](AVRCP_COVER_ART.md). App also tries shade media-notification icons. |
| Scrubber snaps back / seek ignored | Many Bluetooth/iPhone links have no absolute AVRCP seek (`ACTION_SEEK_TO`). Play/pause/skip still work. Dump metadata and check `actionsAllowSeek`. |
