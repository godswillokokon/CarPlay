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
| Queue / Up Next | Usually **not** available over Bluetooth |
| Demo playlists | Work offline via FakePlayer when no Bluetooth session is active |

## Permissions (coming in Step 12+)

- `BLUETOOTH` / `BLUETOOTH_CONNECT` — see paired / connected device
- Notification listener / media control — read Now Playing metadata when the system exposes it

## Emulator

The emulator typically has **no** real phone A2DP link. Use **demo playlists** on the Library tab to exercise Now Playing UI without hardware.

## Troubleshooting

| Symptom | What to try |
|---------|-------------|
| No sound in car | Confirm phone Bluetooth **Media** is on; restart music app; re-pair |
| Controls do nothing | Ensure music is playing (or focused) on the phone; some OEMs block AVRCP |
| No title / artwork | Common on cheap head units — transport may still work |
| App shows demo only | Expected until Bluetooth connection UI and remote player are wired |
