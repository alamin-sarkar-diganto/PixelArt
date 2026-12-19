#!/bin/bash
# Targeted evidence v2 (Anya REQUEST CHANGES 7865769887): only the
# UNPROVEN items, app code unchanged from 5c36408.
set -x
mkdir -p shots
LOG=shots/audit-log.txt
: > $LOG
echo "EVIDENCE_V2 targeted-only" >> $LOG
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

tap_text Wait || true
shot 01-splash
tap_text "Get Started  →"; shot 02-home
check home "My Studio"
# Templates -> Cat editor (mascot layer base)
tap_text Templates; shot 03-templates
tap_text Nature; check templates-nature Tree; shot 04-templates-nature
tap_text All
tap_text Cat; shot 05-editor-cat; check editor "32 × 32"
check_contains selected-cat "Selected: Pixel Cat"
# Mascot hide/show in Layers
tap_text Layers; shot 06-layers
tap_text "Pixel Cat"
tap_text Hide; shot 07-mascot-hidden; check mascot-hidden Hidden
tap_text Show; shot 08-mascot-shown; check mascot-shown Visible
tap_text Done; shot 09-editor-after-layers
# Move selected mascot + single undo + redo
scroll_up
tap_text Move
adb shell input swipe 540 700 760 900 700; sleep 1; shot 10-mascot-moved
scroll_down; tap_text Undo; shot 11-move-single-undo
tap_text Redo; shot 12-move-redo
# Draw: real stroke on Draw canvas, apply, save/reopen via Done+Projects later
scroll_up
tap_text Draw; shot 13-draw-empty
adb shell input swipe 250 620 830 620 800; sleep 1; shot 14-draw-stroke
tap_text "8 px"
adb shell input swipe 250 760 830 760 800; sleep 1; shot 15-draw-stroke2
tap_text Apply; shot 16-editor-draw-applied
# Eraser split across the draw strokes in editor
tap_text Eraser
adb shell input swipe 540 520 540 980 700; sleep 1; shot 17-eraser-split
scroll_down; tap_text Undo; shot 18-eraser-undo
# Font picker (button is "Choose Font", v1 script tapped wrong label)
scroll_up
tap_text Text; shot 19-text
tap_text "Choose Font"; shot 20-font-picker; check font-picker Silkscreen
tap_text Silkscreen; shot 21-font-silkscreen-picked
tap_text "Use This Font"; shot 22-back-to-text; check back-to-text "Apply Text"
tap_text "Apply Text"; shot 23-editor-font-applied
# Image insert with seeded gallery photo
tap_text Image; shot 24-image
tap_text "Import Image"; sleep 3; shot 25-gallery-picker
# Photo picker grid: tap first thumbnail area (try a few cells)
for XY in "180 700" "180 1000" "540 700" "180 500"; do
  if has_contains "Photo loaded"; then break; fi
  adb shell input tap $XY; sleep 3; shot 25b-picker-tap
done
check_contains photo-loaded "Photo loaded"
if ! has_contains "Photo loaded"; then back; shot 25c-picker-back; fi
tap_text "Crop Square"; shot 26-crop; check_contains crop-status "Cropped square"
tap_text "Insert Image"; shot 27-editor-photo-inserted; check_contains photo-inserted "Photo inserted"
# Mascot delete + undo restore
tap_text Layers; shot 28-layers-before-delete
tap_text "Pixel Cat"
tap_text Delete; shot 29-mascot-deleted; check_absent mascot-deleted "Pixel Cat"
tap_text Done; shot 30-editor-mascot-gone
scroll_down; tap_text Undo; shot 31-mascot-undo-restored
check_contains mascot-restored "Selected: Pixel Cat"
# Export order fix: PNG + Gallery BEFORE Share (v1 share sheet blocked rest)
scroll_up
tap_text Export; shot 32-export
tap_text PNG; tap_text "8x"; shot 33-export-png-8x; check export-name "Untitled_01.png"
scroll_down
tap_text "Export PNG"; shot 34-export-png-status; check_contains export-png-status "Saved:"
tap_text "Save to Gallery"; shot 35-save-gallery-status; check_contains save-gallery-status "Saved:"
adb shell ls -l /sdcard/Pictures/PixelArt/ >> $LOG 2>&1 || echo "GALLERY_DIR_LS_FAILED" >> $LOG
scroll_up
tap_text GIF; shot 36-export-gif
scroll_down
tap_text "Export GIF"; shot 37-export-gif-status; check_contains export-gif-status "Saved:"
adb shell ls -l /sdcard/Download/PixelArt/ >> $LOG 2>&1 || adb shell ls -l /sdcard/Downloads/PixelArt/ >> $LOG 2>&1 || echo "DOWNLOAD_DIR_LS_FAILED" >> $LOG
tap_text Share; sleep 2; shot 38-share-chooser
back; shot 39-after-share-back
# Back to editor, Done -> Home, saved-name search proof
back; shot 40-editor-before-done
scroll_down; tap_text Done; shot 41-home-saved; check_contains project-saved "Project saved"
check home-recent "Untitled_01"
tap_text "Search projects" || adb shell input tap 540 450; sleep 1
adb shell input text Untitled; sleep 1; shot 42-home-search-match; check home-search-match "Untitled_01"
adb shell input keyevent 4; sleep 1
# Draw save/reopen: Projects -> open -> editor still has design
tap_text Projects; shot 43-projects; check projects "Untitled_01"
tap_text "Untitled_01"; shot 44-editor-reopened
back; shot 45-home-again
# Settings themes (share sheet no longer blocking)
tap_text Settings; shot 46-settings
for T in "Sage Green" "Rose Peach" "Charcoal Amber" "Midnight Blue" "Mono Black" "System" "Cream Red"; do
  scroll_up; tap_text "$T"; shot "47-theme-$(echo $T | tr ' ' '-' | tr 'A-Z' 'a-z')"
  check_contains "theme-$T" "$T"
done
adb shell pidof pixelart.app > shots/pid.txt || echo PROCESS_NOT_RUNNING > shots/pid.txt
echo "--- counts ---" >> $LOG
grep -c CHECK_PASS $LOG >> $LOG || true
grep -c CHECK_FAIL $LOG >> $LOG || true
grep -c TAP_FAIL $LOG >> $LOG || true
cat $LOG
ls -lh shots
