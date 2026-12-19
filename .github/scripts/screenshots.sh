#!/bin/bash
set -x
mkdir -p shots
APK=$(ls dist/*debug.apk | head -1)
adb install -r "$APK"
adb shell am start -n pixelart.app/.MainActivity
sleep 8
tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml ui.xml >/dev/null 2>&1
  python3 - "$1" <<'PYEOF' > /tmp/tap.txt
import re,sys
xml=open("ui.xml").read()
for m in re.finditer(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',xml):
    if m.group(1)==sys.argv[1]:
        print((int(m.group(2))+int(m.group(4)))//2,(int(m.group(3))+int(m.group(5)))//2); break
PYEOF
  read X Y < /tmp/tap.txt
  if [ -n "$X" ]; then adb shell input tap $X $Y; sleep 2; fi
}
shot() { adb shell screencap -p /sdcard/$1.png; adb pull /sdcard/$1.png shots/$1.png; }
# Emulator launcher ANR dialog can cover the app (run 50433192528):
# dismiss it if present before the first shot.
tap_text Wait
sleep 2
# Locked UI flow (Rem #18, 7859128379): 11 screens + Settings themes.
shot 01-splash
tap_text "Get Started  →"; shot 02-home
tap_text Templates; shot 03-templates
tap_text Home
tap_text "+  Create"; shot 04-editor
tap_text Text; shot 05-text
tap_text "Add Text  +"; shot 06-font
adb shell input keyevent 4; sleep 1
# BackHandler: tool screens return to Editor, Editor returns Home.
tap_text Image; shot 07-image
adb shell input keyevent 4; sleep 1
tap_text Shapes; shot 08-shapes
adb shell input keyevent 4; sleep 1
tap_text Draw; shot 09-draw
adb shell input keyevent 4; sleep 1
tap_text Layers; shot 10-layers
adb shell input keyevent 4; sleep 1
tap_text Export; shot 11-export
adb shell input keyevent 4; sleep 1
adb shell input keyevent 4; sleep 1
tap_text Settings; shot 12-settings-appearance
adb shell input swipe 540 1900 540 900 400; sleep 1
tap_text "Midnight Blue"; shot 13-theme-midnight-blue
adb shell input swipe 540 900 540 1900 400; sleep 1
tap_text "Cream Red"; shot 14-theme-cream-red
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml shots/settings-ui.xml >/dev/null 2>&1
grep -o 'text="Cream Red"[^>]*' shots/settings-ui.xml > shots/cream-red-bounds.txt || echo NOT_FOUND > shots/cream-red-bounds.txt
cat shots/cream-red-bounds.txt
adb shell pidof pixelart.app > shots/pid.txt || echo PROCESS_NOT_RUNNING > shots/pid.txt
ls -lh shots
