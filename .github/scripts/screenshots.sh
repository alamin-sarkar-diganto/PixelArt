#!/bin/bash
# Targeted evidence v4: run3 remaining UNPROVEN only - home search match (dismiss keyboard) + photo insert (picker node regex fixed, no leading space), app code unchanged from 5c36408.
set -x
mkdir -p shots
LOG=shots/audit-log.txt
: > $LOG
echo "EVIDENCE_V4 targeted-only" >> $LOG
APK=$(ls dist/*debug.apk | head -1)
adb install -r "$APK" | tee -a $LOG
# Seed a real gallery image for the photo-insert proof.
python3 - <<'PYEOF'
import struct, zlib
w=h=64
raw=b"".join(b"\x00"+bytes([179,39,30,255])*w for _ in range(h))
def chunk(t,d):
    c=struct.pack(">I",len(d))+t+d
    return c+struct.pack(">I",zlib.crc32(t+d)&0xffffffff)
png=b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",w,h,8,6,0,0,0))+chunk(b"IDAT",zlib.compress(raw))+chunk(b"IEND",b"")
open("seed-photo.png","wb").write(png)
PYEOF
adb shell mkdir -p /sdcard/Pictures
adb push seed-photo.png /sdcard/Pictures/seed-photo.png >> $LOG 2>&1
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/seed-photo.png >> $LOG 2>&1
sleep 2
adb shell am start -n pixelart.app/.MainActivity
sleep 8
dump_ui() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml ui.xml >/dev/null 2>&1; }
has_text() { dump_ui; grep -q "text=\"$1\"" ui.xml; }
has_contains() { dump_ui; grep -q "$1" ui.xml; }
tap_text() {
  local target="$1" tries=0
  while [ $tries -lt 4 ]; do
    dump_ui
    python3 - "$target" <<'PYEOF' > /tmp/tap.txt
import re,sys,html
xml=open("ui.xml").read()
for m in re.finditer(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',xml):
    if html.unescape(m.group(1))==sys.argv[1]:
        print((int(m.group(2))+int(m.group(4)))//2,(int(m.group(3))+int(m.group(5)))//2); break
PYEOF
    read X Y < /tmp/tap.txt
    if [ -n "$X" ]; then echo "TAP_OK $target $X $Y" >> $LOG; adb shell input tap $X $Y; sleep 2; return 0; fi
    adb shell input swipe 540 1800 540 800 400; sleep 1; tries=$((tries+1))
  done
  echo "TAP_FAIL $target" >> $LOG; return 1
}
shot() { adb shell screencap -p /sdcard/$1.png; adb pull /sdcard/$1.png shots/$1.png >/dev/null 2>&1; dump_ui; cp ui.xml shots/$1.xml; echo "SHOT $1" >> $LOG; }
check() { if has_text "$2"; then echo "CHECK_PASS $1 : $2" >> $LOG; else echo "CHECK_FAIL $1 : $2 not found" >> $LOG; fi; }
check_contains() { if has_contains "$2"; then echo "CHECK_PASS $1 : $2" >> $LOG; else echo "CHECK_FAIL $1 : $2 not found" >> $LOG; fi; }
check_absent() { if has_text "$2"; then echo "CHECK_FAIL $1 : $2 still present" >> $LOG; else echo "CHECK_PASS $1 : $2 absent" >> $LOG; fi; }
back() { adb shell input keyevent 4; sleep 2; }
scroll_up() { adb shell input swipe 540 700 540 1900 400; sleep 1; }
scroll_down() { adb shell input swipe 540 1900 540 700 400; sleep 1; }


ensure_app() { dump_ui; if ! grep -q "pixelart.app" ui.xml; then echo "RELAUNCH_APP" >> $LOG; adb shell am start -n pixelart.app/.MainActivity; sleep 5; fi; }
tap_text Wait || true
shot 01-splash
tap_text Wait || true
shot 01-splash
tap_text "Get Started  →"; shot 02-home; check home "My Studio"
tap_text Templates; shot 03-templates
tap_text Cat; shot 04-editor-cat; check editor "32 × 32"
scroll_down; tap_text Done; shot 05-home-saved; check_contains project-saved "Project saved"
check home-recent "Untitled_01"
tap_text "Search projects"; sleep 1
adb shell input text Untitled; sleep 1; shot 06-home-search-typed
adb shell input keyevent 4; sleep 1; shot 07-home-search-match; check home-search-match "Untitled_01"
check_contains home-search-query "Untitled"
tap_text Projects; shot 08-projects; check projects "Untitled_01"
tap_text "Untitled_01"; shot 09-editor-reopened; check editor-reopened "32 × 32"
scroll_up
tap_text Image; shot 10-image
tap_text "Import Image"; sleep 3; shot 11-gallery-picker
dump_ui
python3 - <<'PYEOF' > /tmp/photo_tap.txt
import re
xml=open("ui.xml").read()
for m in re.finditer(r'content-desc="Photo taken on[^"]*"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',xml):
    print((int(m.group(1))+int(m.group(3)))//2,(int(m.group(2))+int(m.group(4)))//2); break
PYEOF
read PX PY < /tmp/photo_tap.txt
echo "PHOTO_TAP $PX $PY" >> $LOG
if [ -n "$PX" ]; then adb shell input tap $PX $PY; sleep 3; fi
shot 12-photo-picked; check_contains photo-loaded "Photo loaded"
ensure_app
tap_text "Crop Square"; shot 13-crop; check_contains crop-status "Cropped square"
tap_text "Insert Image"; shot 14-editor-photo-inserted; check_contains photo-inserted "Photo inserted"
adb shell pidof pixelart.app > shots/pid.txt || echo PROCESS_NOT_RUNNING > shots/pid.txt
echo "--- counts ---" >> $LOG
grep -c CHECK_PASS $LOG >> $LOG || true
grep -c CHECK_FAIL $LOG >> $LOG || true
grep -c TAP_FAIL $LOG >> $LOG || true
cat $LOG
ls -lh shots
