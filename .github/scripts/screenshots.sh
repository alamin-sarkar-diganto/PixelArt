#!/bin/bash
set -x
mkdir -p shots
LOG=shots/audit-log.txt
: > $LOG
APK=$(ls dist/*debug.apk | head -1)
adb install -r "$APK" | tee -a $LOG
adb shell am start -n pixelart.app/.MainActivity
sleep 8
dump_ui() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml ui.xml >/dev/null 2>&1; }
has_text() { dump_ui; grep -q "text=\"$1\"" ui.xml; }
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
back() { adb shell input keyevent 4; sleep 1; }
scroll_up() { adb shell input swipe 540 700 540 1900 400; sleep 1; }

tap_text Wait || true
shot 01-splash
tap_text "Get Started  →"; shot 02-home
check home "My Studio"
# Home search
tap_text "Search projects" || adb shell input tap 540 450; sleep 1; adb shell input text Cat; sleep 1; shot 03-home-search; check home-search "Cat Portrait"
adb shell input keyevent 4; sleep 1
# Templates: category + search + pick Cat (design base)
tap_text Templates; shot 04-templates
tap_text Nature; shot 05-templates-nature; check templates-nature Tree
tap_text All
tap_text Cat; shot 06-editor-from-template; check editor "32 × 32"
# Editor tools: grid, zoom, brush stroke, eraser, fill, pick, move
tap_text "Grid On"; shot 07-grid-off; check grid-off "Grid Off"
tap_text "Grid Off"
tap_text "100%"; shot 08-zoom-200; check zoom200 "200%"
tap_text "200%"; check zoom50 "50%"; shot 09-zoom-50
tap_text "50%"; check zoom100 "100%"
# brush swipe across canvas (center approx)
tap_text Brush
adb shell input swipe 300 700 780 700 600; sleep 1
adb shell input swipe 300 900 780 900 600; sleep 1
shot 10-brush-stroke
tap_text Eraser; adb shell input swipe 300 700 500 700 400; sleep 1; shot 11-eraser
tap_text Fill; adb shell input tap 540 750; sleep 1; shot 12-fill
adb shell input swipe 540 750 560 770 400; sleep 1; shot 12b-fill-drag
tap_text Pick; adb shell input tap 540 750; sleep 1; shot 13-pick
adb shell input swipe 540 750 560 770 400; sleep 1; shot 13b-pick-drag
tap_text Move; adb shell input swipe 540 750 700 850 600; sleep 1; shot 14-move
scroll_up; shot 15-editor-after-tools
tap_text Undo; shot 16-undo
tap_text Redo; shot 17-redo
# Text: edit content, color via apply, size/align chips, font
scroll_up
tap_text Text; shot 18-text
shot 19-text-edited
tap_text Left; tap_text Center
tap_text "Add Text  +"; shot 20-font
tap_text Silkscreen; shot 21-font-picked
tap_text "Use This Font"; shot 22-back-to-text
tap_text "Apply Text"; shot 23-editor-after-text
# Image insert
tap_text Image; shot 24-image
tap_text "Import Image"; sleep 2; shot 25-gallery-picker
adb shell input tap 540 1500; sleep 2; shot 25b-after-picker
tap_text "Crop Square"; shot 25d-crop-status
tap_text "From Camera"; sleep 2; shot 25c-camera
adb shell am start -n pixelart.app/.MainActivity; sleep 3; shot 25e-back-in-app
tap_text "Insert Image" || { tap_text "Get Started  →"; tap_text Templates; tap_text Cat; tap_text Image; tap_text "Insert Image"; }
shot 26-editor-after-image; check image-insert-status "Photo load — age gallery theke load koro."
# Shapes
tap_text Shapes; shot 27-shapes
tap_text Star; tap_text Outline; tap_text Filled; shot 28-shape-picked
tap_text "Add Shape"; shot 29-editor-after-shape
# Draw settings
tap_text Draw; shot 30-draw
tap_text "8 px"; shot 31-draw-brush8
tap_text Apply; shot 32-editor-after-draw
# Layers: add, duplicate, hide/show, delete
tap_text Layers; shot 33-layers
tap_text "+  Add Layer"; shot 34-layer-added; check layer-added "New layer"
tap_text Duplicate; shot 35-layer-duplicated
tap_text Hide; shot 36-layer-hidden; check layer-hidden Hidden
tap_text Show; shot 37-layer-shown
tap_text Delete; shot 38-layer-deleted
tap_text Done; shot 39-editor-final-design
# Export options
tap_text Export; shot 40-export
tap_text GIF; tap_text "8x"; shot 41-export-gif-8x; check export-name "Untitled_01.gif"
tap_text "Export GIF"; shot 42-export-status
dump_ui; grep -o 'text="Export file write[^"]*"' ui.xml >> $LOG || echo "EXPORT_STATUS_NOT_FOUND" >> $LOG
tap_text Share; shot 43-export-share
tap_text "Save to Gallery"; shot 44-export-save
scroll_up; tap_text PNG; tap_text "Export PNG"; shot 44b-export-png-status
dump_ui; grep -o 'text="Exported:[^"]*"' ui.xml >> $LOG || echo "EXPORT_PNG_STATUS_NOT_FOUND" >> $LOG
adb shell ls -l /sdcard/Pictures/PixelArt/ >> $LOG 2>&1 || echo "EXPORT_DIR_LS_FAILED" >> $LOG
back
# Done to home, projects, settings all themes
scroll_up; tap_text Done; shot 45-home-after-done
tap_text Projects; shot 46-projects
tap_text Settings; shot 47-settings
for T in "Sage Green" "Rose Peach" "Charcoal Amber" "Midnight Blue" "Mono Black" "System" "Cream Red"; do
  scroll_up; tap_text "$T"; shot "48-theme-$(echo $T | tr ' ' '-' | tr 'A-Z' 'a-z')"
done
adb shell pidof pixelart.app > shots/pid.txt || echo PROCESS_NOT_RUNNING > shots/pid.txt
cat $LOG
ls -lh shots
