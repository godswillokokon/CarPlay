#!/usr/bin/env bash
# AVRCP Cover Art probe for F9211B (or any Android HU).
# Usage:
#   ./scripts/avrcp_cover_art_probe.sh              # default adb device
#   ./scripts/avrcp_cover_art_probe.sh <serial>     # specific device
#   OUT_DIR=docs/probes ./scripts/avrcp_cover_art_probe.sh
#
# Does NOT prove Cover Art from Developer Options alone. Captures stack
# identity, AVRCP props, media_session art keys, and Cover Art / BIP clues.

set -euo pipefail

SERIAL="${1:-}"
ADB=(adb)
if [[ -n "$SERIAL" ]]; then
  ADB=(adb -s "$SERIAL")
fi

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
STAMP="$(date +%Y%m%d_%H%M%S)"
OUT_DIR="${OUT_DIR:-$ROOT/docs/probes}"
mkdir -p "$OUT_DIR"
REPORT="$OUT_DIR/avrcp_probe_${STAMP}.txt"

run() {
  echo ""
  echo "### $*"
  "${ADB[@]}" "$@" 2>&1 || true
}

{
  echo "AVRCP Cover Art probe"
  echo "stamp=$STAMP"
  echo "adb=${ADB[*]}"
  echo ""

  echo "=== devices ==="
  adb devices -l

  echo ""
  echo "=== build / model ==="
  run shell getprop ro.product.model
  run shell getprop ro.build.display.id
  run shell getprop ro.build.version.release
  run shell getprop ro.build.version.security_patch
  run shell getprop ro.product.cpu.abi

  echo ""
  echo "=== bluetooth / avrcp props ==="
  run shell "getprop | grep -iE 'bluetooth|avrcp|fluoride|bt_' || true"
  run shell settings get global bluetooth_avrcp_version
  run shell getprop persist.bluetooth.avrcpversion
  run shell getprop persist.sys.bluetooth.avrcpversion
  run shell getprop persist.bluetooth.avrcp.version

  echo ""
  echo "=== bluetooth packages ==="
  run shell "pm list packages | grep -iE 'bt|bluetooth|music' || true"
  run shell pm path com.android.bluetooth
  run shell pm path com.google.android.bluetooth
  run shell "dumpsys package com.android.bluetooth | head -40"
  run shell "dumpsys package com.google.android.bluetooth | head -40"

  echo ""
  echo "=== bluetooth_manager (avrcp/cover/bip) ==="
  run shell "dumpsys bluetooth_manager | grep -iE 'avrcp|cover|bip|psm|feature|Artwork' || true"
  run shell "dumpsys bluetooth_manager" 

  echo ""
  echo "=== media_session (look for ART / ALBUM_ART / bluetooth browser) ==="
  run shell dumpsys media_session

  echo ""
  echo "=== brief logcat snapshot (last ~200 matching lines) ==="
  run logcat -d -v time | grep -iE 'avrcp|bip|cover.?art|Obex|image.?handle|AvrcpCoverArt|AvrcpBip|album.art|MediaMetadata' | tail -200 || true

  echo ""
  echo "=== done ==="
  echo "Play Apple Music on the phone, then re-run while audio is playing."
  echo "Positive CT Cover Art signals: AvrcpCoverArtManager, AvrcpBipClient, Cover Artwork Enabled, ART_URI on BluetoothMediaBrowserService."
} | tee "$REPORT"

echo ""
echo "Wrote $REPORT"
