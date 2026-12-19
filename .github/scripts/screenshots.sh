#!/bin/bash
# Evidence v8: zoom grid pan targeted proof only, app = PR #2 head 604d739
set -x
mkdir -p shots
LOG=shots/audit-log.txt
: > $LOG
echo "EVIDENCE_V8 zoom-grid-pan" >> $LOG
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
adb shell pm clear pixelart.app >> $LOG 2>&1
adb shell am start -n pixelart.app/.MainActivity; sleep 6
tap_text Wait || true
shot 01-splash
tap_text "Get Started  →"; shot 02-home; check home "My Studio"
tap_text Templates; shot 03-templates
tap_text Cat; shot 04-editor-100-grid-on; check editor "32 × 32"; check zoom100 "100%"; check grid-on "Grid On"
tap_text "Grid On"; shot 05-grid-off; check grid-off "Grid Off"
tap_text "Grid Off"; shot 06-grid-on-again; check grid-on-again "Grid On"
tap_text "100%"; shot 07-zoom-200; check zoom200 "200%"; check pan-chip "Pan"
tap_text Pan; shot 08-pan-on; check pan-on "Pan On"
dump_ui
python3 - <<'PYEOF' > /tmp/canvas.txt
import re
xml=open("ui.xml").read()
m=re.search(r'content-desc="Design canvas"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',xml)
print(" ".join(m.groups()) if m else "")
PYEOF
read CX1 CY1 CX2 CY2 < /tmp/canvas.txt
echo "CANVAS_BOUNDS $CX1 $CY1 $CX2 $CY2" >> $LOG
CX=$(( (CX1+CX2)/2 )); CY=$(( (CY1+CY2)/2 ))
adb shell input swipe $CX $CY $(( CX2 - 40 )) $CY 700; sleep 1; shot 09-zoom200-pan-right-edge
adb shell input swipe $CX $CY $CX $(( CY2 - 40 )) 700; sleep 1; shot 10-zoom200-pan-bottom-edge
adb shell input swipe $(( CX2 - 40 )) $CY $(( CX1 + 40 )) $CY 700; sleep 1
adb shell input swipe $(( CX2 - 40 )) $CY $(( CX1 + 40 )) $CY 700; sleep 1; shot 11-zoom200-pan-left-clamp
adb shell input swipe $CX $(( CY2 - 40 )) $CX $(( CY1 + 40 )) 700; sleep 1
adb shell input swipe $CX $(( CY2 - 40 )) $CX $(( CY1 + 40 )) 700; sleep 1; shot 12-zoom200-pan-top-clamp
tap_text "200%"; shot 13-zoom-50; check zoom50 "50%"
tap_text "50%"; shot 14-zoom-100-back; check zoom100back "100%"
adb shell pidof pixelart.app > shots/pid.txt || echo PROCESS_NOT_RUNNING > shots/pid.txt
echo "--- counts ---" >> $LOG
grep -c CHECK_PASS $LOG >> $LOG || true
grep -c CHECK_FAIL $LOG >> $LOG || true
grep -c TAP_FAIL $LOG >> $LOG || true
cat $LOG
ls -lh shots
