# AVRCP Cover Art on F9211B (Apple Music / Bluetooth only)

Investigation guide and go/no-go for album artwork from **native Apple Music on iPhone** over **regular Bluetooth** (no Wi‑Fi, MusicKit, CarPlay, or cloud art lookup).

## Confirmed (platform) vs assumed (this HU)

### Confirmed

| Fact | Evidence |
|------|----------|
| AVRCP 1.6 Cover Art = attr `0x08` image handle + **BIP Image Pull** (OBEX UUID `7163DD54-4A7E-11E2-B47C-0050C2490048`) | Bluetooth AVRCP 1.6 §5.14 |
| Roles: **iPhone = AVRCP Target (TG)**; **head unit = AVRCP Controller (CT)** / BIP Imaging Initiator | Spec |
| iOS 13+ can serve Cover Art as TG when CT negotiates it | BlueKitchen / Apple timeline |
| AOSP Bluetooth implements **both** TG (`AvrcpCoverArtService`) and CT (`AvrcpBipClient`, `AvrcpCoverArtManager`, `AvrcpCoverArtProvider`) | AOSP `packages/modules/Bluetooth` |
| CT publishes art as `MediaMetadata` `*_ART` / `*_ART_URI` (often `content://…AvrcpCoverArtProvider`) | AOSP `AvrcpItem.toMediaMetadata()` |
| **Ordinary apps cannot BIP-pull Cover Art** | No public API; L2CAP/OBEX is system Bluetooth |
| This app only reads `MediaMetadata` bitmap/URI after notification access | [`ActiveMediaSessionSource`](../app/src/main/java/com/carplay/music/data/bluetooth/ActiveMediaSessionSource.kt) |

### Assumed until measured on F9211B

- Developer Options **“Bluetooth AVRCP Version: 1.6”** only sets a local stack property. On phones it mainly enables **Target** Cover Art. On a **sink HU** it does **not** prove CT BIP client, SDP Cover Art bits, or iPhone negotiation.
- F9211B “Android 14” + kernel `4.14.116` + security patch `2020-02-01` implies a **vendor Chinese HU image**, not stock Google Bluetooth Apex.

**Do not conclude Cover Art works because the AVRCP 1.6 menu item exists.**

---

## Phase 0 — Baseline checklist (on the F9211B)

Complete this matrix while audio is playing. Mark Y/N.

Prerequisites:

1. Developer Options → **Bluetooth AVRCP Version = 1.6** → Bluetooth off/on.
2. Forget pair on phone + HU → re-pair → enable **media audio**.
3. This app: Settings → **Allow media access**.

| Source | App | Audio | Title | Artist | Album art |
|--------|-----|-------|-------|--------|-----------|
| iPhone Apple Music | Stock BT Music | | | | |
| iPhone Apple Music | This app | | | | |
| Android phone (Spotify / YTM) | Stock BT Music | | | | |
| Android phone (Spotify / YTM) | This app | | | | |

Interpretation:

| Observation | Meaning |
|-------------|---------|
| Title+artist, no art (iPhone **and** Android) | Metadata CT OK; Cover Art CT / publish missing |
| Art from Android only | iPhone TG / BIP negotiation issue |
| Art in stock BT Music, not this app | App/NLS/URI gap — fixable in-app |
| No title anywhere | Broader AVRCP metadata / MediaSession publish broken |

**Status:** F9211B was **not** attached over ADB during this repo pass. Fill the table on-device; use Settings → **Dump now-playing metadata** while music plays.

---

## Phase 1 — ADB probe

```bash
chmod +x scripts/avrcp_cover_art_probe.sh
./scripts/avrcp_cover_art_probe.sh                 # default device
./scripts/avrcp_cover_art_probe.sh <serial>        # F9211B serial
```

Reports land in [`docs/probes/`](probes/). While Apple Music plays, re-run and also:

```bash
adb logcat -c
# play a track with known cover
adb logcat -v time | grep -iE 'avrcp|bip|cover.?art|Obex|AvrcpCoverArt|AvrcpBip|album.art'
adb shell dumpsys media_session
```

**Positive CT Cover Art signals:** `Cover Artwork Enabled: True`, `AvrcpCoverArtManager` / `AvrcpBipClient`, `ART_URI` / `ALBUM_ART_URI` on `BluetoothMediaBrowserService`.

**Negative but informative:** track/title AVRCP lines with **zero** BIP/cover-art → CT Cover Art not present or not entered.

Optional HCI snoop: Developer Options → Enable Bluetooth HCI snoop → reproduce → `adb bugreport`. Look for AVRCP attr `0x08` and OBEX Connect to the Cover Art UUID.

---

## Phase 2 — Stack / package inspection

Identify who owns Now Playing:

```bash
adb shell pm list packages | grep -iE 'bt|bluetooth|music'
adb shell pm path com.android.bluetooth
adb shell pm path com.google.android.bluetooth
adb shell dumpsys bluetooth_manager | grep -iE 'avrcp|cover|bip|Artwork'
```

Pull the Bluetooth APK/Apex when readable and search for:

- `AvrcpBipClient`, `AvrcpCoverArtManager`, `AvrcpCoverArtProvider`
- UUID / string `7163DD54`
- `Cover Artwork Enabled`

### Emulator reference (ran in this investigation)

Connected device was **Android Automotive emulator** (`emulator-5554`), **not** F9211B.

| Check | Result |
|-------|--------|
| `bluetooth.profile.avrcp.controller.enabled` | `true` |
| Package | `com.google.android.bluetooth` → `/apex/com.android.btservices/.../BluetoothGoogle.apk` |
| `dumpsys bluetooth_manager` | `Profile: AvrcpControllerService` → **`Cover Artwork Enabled: True`** |
| APK symbols | Contains `AvrcpBipClient`, `AvrcpCoverArtManager`, `AvrcpCoverArtProvider`, `AvrcpCoverArtService` |
| Media session | `BluetoothMediaBrowserService` present (disconnected when no phone) |

**Confirmed for AOSP Automotive emulator:** CT Cover Art code exists and reports enabled.  
**Not confirmed for F9211B:** re-run `scripts/avrcp_cover_art_probe.sh` on the head unit.

---

## Phase 3 — In-app field proof

Settings → **Dump now-playing metadata**:

- Reads active `MediaController` art bitmaps / URI keys
- Shows dump on screen, copies to clipboard, logs tag **`CarPlayArtProbe`**
- Ends with a **VERDICT** line (see go/no-go)

This proves whether the **system already published** art. It does **not** fetch BIP Cover Art itself.

---

## Phase 4 — Go / no-go

```text
IF notification access off
  → grant media access; retest

ELSE IF dump / media_session shows ALBUM_ART / ART bitmap OR *_ART_URI
  → GO: APP_SUFFICIENT
  → Install this APK; cover should appear when URI/bitmap is present
  → No firmware change for Cover Art fetch

ELSE IF title/artist present but all art keys empty
  → NO-GO for app-only Cover Art
  → SYSTEM_BT_REQUIRED: enable/port AOSP AVRCP Controller Cover Art (BIP client)
    into the HU Bluetooth package / firmware
  → Ordinary or privileged third-party app cannot open Cover Art L2CAP/OBEX

ELSE IF no session / empty metadata
  → Fix AVRCP metadata path / MediaSession publish first (OEM BT Music / stack)
  → Artwork is blocked until title path works
```

### Firmware escalation (only if SYSTEM_BT_REQUIRED)

1. Confirm Fluoride vs MediaTek/Spreadtrum/vendor fork on F9211B.
2. Port AOSP `avrcpcontroller` BIP client + provider; advertise Cover Art in CT feature mask.
3. Replace `Bluetooth.apk` / Bluetooth Apex with backup first — **root or unlocked flash required**.
4. Risk: incompatible BT/MCU image. Prefer APK swap over full MCU flash when possible.

### Explicitly out of scope

Wi‑Fi art lookup, MusicKit, CarPlay / iAP2, iPhone companion apps, cloud cover databases.

---

## Mapping to this app

| Goal | Owner |
|------|--------|
| Play / pause / next / prev + title when session exists | `BluetoothRemotePlayer` |
| Display art **if** system published it | `ActiveMediaSessionSource` bitmap + URI |
| Fetch art from iPhone via BIP | **System Bluetooth CT only** |
| Prove publish path on HU | Settings dump + `scripts/avrcp_cover_art_probe.sh` |

See also [SETUP_BLUETOOTH.md](SETUP_BLUETOOTH.md).
