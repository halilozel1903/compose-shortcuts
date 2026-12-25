#!/usr/bin/env bash
# Captures README screenshots of the Fieldbook sample on a running tablet emulator with a hardware keyboard.
# Everything after the launch is done with real key presses, so this also tests the shortcuts on a device.
set -euo pipefail
source "$(dirname "$0")/screenshot-lib.sh"

G=35 P=44 F=34 SLASH=76 CTRL=113

keys() {
  adb shell input keycombination "$@"
  sleep 2
}

install_sample
ensure_landscape
# The emulator shows a keyboard on the screen although a real one is connected, so this takes them away, together with
# the voice input that would come up in their place.
for method in $(adb shell ime list -s | tr -d '\r'); do
  adb shell pm disable-user --user 0 "${method%%/*}"
done

set_night_mode light
fresh_launch
wait_for_scene notes 60
# Leaves touch mode the way a first key press does.
adb shell input keyevent $G $P
sleep 3
capture tablet-notes "Pinned, 3"
keys $CTRL $SLASH
capture tablet-sheet "Go to archive"

set_night_mode dark
fresh_launch
wait_for_scene notes 60
# Opens the sheet while a text field has the focus.
keys $CTRL $F
adb shell input text owl
keys $CTRL $SLASH
adb shell input text go
sleep 2
capture tablet-search "Go to archive"
