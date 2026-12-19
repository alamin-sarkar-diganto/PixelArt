#!/bin/bash
# Targeted evidence v6: Anya REQUEST CHANGES export red-line proof only - photo insert then export PNG and pull exported file, app code unchanged from 5c36408.
set -x
mkdir -p shots
LOG=shots/audit-log.txt
: > $LOG
echo "EVIDENCE_V7 4-deviation" >> $LOG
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
# v7: 4 deviation targeted proof (template overlap, chip clipping, contrast, zoom/grid/pan) + export final
canvas_bounds() {
  dump_ui
  python3 - <<'PYEOF' > /tmp/canvas.txt
import re
xml=open("ui.xml").read()
m=re.search(r'content-desc="Design canvas"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',xml)
print(" ".join(m.groups()) if m else "")
PYEOF
  read CX1 CY1 CX2 CY2 < /tmp/canvas.txt
  echo "CANVAS_BOUNDS $CX1 $CY1 $CX2 $CY2" >> $LOG
}
tap_canvas_center() {
  canvas_bounds
  if [ -n "$CX1" ]; then adb shell input tap $(( (CX1+CX2)/2 )) $(( (CY1+CY2)/2 )); sleep 2; echo "TAP_CANVAS_CENTER" >> $LOG; fi
}
# Scroll editor column by swiping BELOW the canvas so Brush never draws on it.
scroll_editor_down() {
  canvas_bounds
  local start=$(( CY2 + 500 )); if [ $start -gt 2250 ]; then start=2250; fi
  adb shell input swipe 540 $start 540 900 400; sleep 1
}
scroll_editor_up() {
  adb shell input swipe 540 900 540 2100 400; sleep 1
}
chip_bounds() {
  dump_ui
  python3 - "$1" <<'PYEOF' >> $LOG
import re,sys,html
xml=open("ui.xml").read()
for m in re.finditer(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',xml):
    if html.unescape(m.group(1))==sys.argv[1]:
        x1,y1,x2,y2=map(int,m.groups()[1:])
        ok = 0 <= x1 and x2 <= 1080
        print(f"CHIP_BOUNDS {sys.argv[1]} [{x1},{y1}][{x2},{y2}] {'CHECK_PASS' if ok else 'CHECK_FAIL'} chip-inside-screen")
        break
else:
    print(f"CHECK_FAIL chip-bounds : {sys.argv[1]} not found")
PYEOF
}

tap_text Wait || true
shot 01-splash
tap_text "Get Started  →"; shot 02-home; check home "My Studio"
tap_text Templates; shot 03-templates-grid; check templates "Cat"
tap_text Cat; shot 04-editor-cat-template; check editor "32 × 32"; check_contains selected-cat "Pixel Cat"
# 2. chip row: initial + scrolled, Layers/Export fully inside screen
chip_bounds Layers; chip_bounds Export
scroll_editor_down; shot 05-editor-chips-scrolled
chip_bounds Layers; chip_bounds Export; chip_bounds Text; chip_bounds Draw
check chips-layers "Layers"; check chips-export "Export"
# 1. template layers separate
tap_text Layers; shot 06-layers-cat; check layers-mascot "Pixel Cat"; check layers-text "Cat"
tap_text Done; shot 07-editor-back; check editor-back "32 × 32"
# 3. contrast: Fill red background, then red HELLO text + red star shape
scroll_editor_down; tap_text Fill; scroll_editor_up; scroll_editor_up
shot 08-editor-before-fill
tap_canvas_center; shot 09-editor-red-fill
scroll_editor_down; tap_text Text; shot 10-text-red; check text-screen "Apply Text"
tap_text "Apply Text"; shot 11-editor-contrast-text; check_contains contrast-warning "contrast color use korlam"
scroll_editor_down; tap_text Shapes; shot 12-shapes; check shapes "Add Shape"
tap_text Star || true
tap_text "Add Shape"; shot 13-editor-contrast-shape; check_contains shape-contrast-warning "contrast color use korlam"
# 4. zoom/grid/pan
scroll_editor_up; scroll_editor_up
shot 14-zoom-100-grid-on; check zoom100 "100%"; check grid-on "Grid On"
tap_text "Grid Off" || tap_text "Grid On"; shot 15-grid-off; check grid-off "Grid Off"
tap_text "Grid Off"; shot 16-grid-on-again; check grid-on-again "Grid On"
tap_text "100%"; shot 17-zoom-200; check zoom200 "200%"; check pan-chip "Pan"
tap_text Pan; shot 18-pan-on; check pan-on "Pan On"
canvas_bounds
adb shell input swipe $(( (CX1+CX2)/2 )) $(( (CY1+CY2)/2 )) $(( CX2 - 60 )) $(( (CY1+CY2)/2 )) 600; sleep 1
shot 19-zoom200-pan-edge
adb shell input swipe $(( CX2 - 60 )) $(( (CY1+CY2)/2 )) $(( CX1 + 60 )) $(( (CY1+CY2)/2 )) 600; sleep 1
adb shell input swipe $(( CX2 - 60 )) $(( (CY1+CY2)/2 )) $(( CX1 + 60 )) $(( (CY1+CY2)/2 )) 600; sleep 1
shot 20-zoom200-pan-other-edge
tap_text "200%"; shot 21-zoom-50; check zoom50 "50%"
tap_text "50%"; shot 22-zoom-100-back; check zoom100back "100%"
# final export proof (no canvas scroll with brush: scroll below canvas)
scroll_editor_down; tap_text Export; shot 23-export; check export "Export PNG"
tap_text PNG; tap_text "8x"; shot 24-export-png-8x; check export-name "Untitled_01.png"
scroll_down
tap_text "Export PNG"; shot 25-export-png-status; check_contains export-png-status "Saved:"
tap_text "Save to Gallery"; shot 26-save-gallery-status; check_contains save-gallery-status "Saved:"
adb shell ls -lR /sdcard/Pictures/PixelArt/ >> $LOG 2>&1 || echo "GALLERY_DIR_LS_FAILED" >> $LOG
adb shell ls -lR /sdcard/Download/PixelArt/ >> $LOG 2>&1 || true
adb pull /sdcard/Pictures/PixelArt/Untitled_01.png shots/exported-Untitled_01.png >> $LOG 2>&1 || adb pull /sdcard/Download/PixelArt/Untitled_01.png shots/exported-Untitled_01.png >> $LOG 2>&1 || echo "EXPORT_PULL_FAILED" >> $LOG
ls -lh shots/exported-Untitled_01.png >> $LOG 2>&1 || true
adb shell pidof pixelart.app > shots/pid.txt || echo PROCESS_NOT_RUNNING > shots/pid.txt
echo "--- counts ---" >> $LOG
grep -c CHECK_PASS $LOG >> $LOG || true
grep -c CHECK_FAIL $LOG >> $LOG || true
grep -c TAP_FAIL $LOG >> $LOG || true
cat $LOG
ls -lh shots
