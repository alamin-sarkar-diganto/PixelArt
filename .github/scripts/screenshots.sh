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
shot 01-editor-add
tap_text Close
tap_text Style; shot 02-style
tap_text Background; shot 03-background
tap_text Layers; shot 04-layers
tap_text Draw; shot 05-draw
tap_text Add
# Templates is at the bottom of the Add panel: scroll the panel fully
# down so the full 2x2 grid + "Use template" primary are in frame
# (Anya major 2, #34 rework).
for i in 1 2 3 4; do adb shell input swipe 540 2150 540 1350 400; sleep 1; done
sleep 2
shot 06-templates
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml shots/templates-ui.xml >/dev/null 2>&1
grep -o 'text="Use template"[^>]*' shots/templates-ui.xml > shots/use-template-bounds.txt || echo NOT_FOUND > shots/use-template-bounds.txt
cat shots/use-template-bounds.txt
adb shell pidof pixelart.app > shots/pid.txt || echo PROCESS_NOT_RUNNING > shots/pid.txt
ls -lh shots
