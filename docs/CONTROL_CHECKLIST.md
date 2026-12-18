# PixelArt — expanded per-control checklist (issue #24, phase 2)

Owner: Mikasa (Senior Developer) | Type: feature | Status: in-progress

Rem lead (#19, 2026-12-18): PR #21 + #23 merged, style anchor approved —
muted dark-grey, toolbar/panel and picker from the approved references,
no purple-neon. This checklist expands the summary inventory in
[RE_AUDIT.md](RE_AUDIT.md) per control, per Anya's minor finding on PR #21.
It is the phase-8 button-parity gate: a control is only "done" when its
acceptance check passes in our own app, verified by Anya.

Clean-room rule stands: feature behaviour matched, own code/assets/name,
no proprietary fonts/stickers/backgrounds/code copied, no ads/premium.

## How to read this

- **Base** = observed in PixelLab 2.2.3 (emulator walkthrough + RE inventory).
- **Ours (v1.4)** = PosterLab v1.4 baseline status from the tool audit.
- **Range** = our control range. Where the base sub-panel was blocked by
  the exit dialog (Font/Stroke/Shadow), the base range is **unverified** —
  our range is our own choice, not a copied value, and must be re-checked
  against the base app in the audit phase before any parity claim.
- **Acceptance** = the check Anya runs (emulator + rendered-output diff
  where a visual effect is involved; a button that only highlights fails).

## 1. Canvas / home

| Control | Base | Ours (v1.4) | Acceptance |
|---|---|---|---|
| Ready design on open | start screen | ready design + 4 one-tap templates | fresh install opens editable design, no blank canvas |
| Templates | themes/templates | 4 templates | tap applies full design, all layers editable |
| Background: color | yes | color panel | canvas color changes, export matches |
| Background: gradient | yes | gradient bg | start/end color + angle change render |
| Background: pattern | themes (32 bg, theirs) | own patterns + 8 themes | pattern tiles without seams at export size |
| Background: gallery photo | yes | gallery pick | photo fills canvas, survives save/load |
| Background: camera | yes | camera capture | captured photo becomes background |
| Canvas size | multiple ratios | square 1080 fixed — **gap** | ratio picker (phase TBD by Rem) |

## 2. Text tools strip (order matters)

Base order: styles, edit, delete, copy, to front, to back, position,
relative position, size, padding.

| Control | Ours (v1.4) | Acceptance |
|---|---|---|
| Styles (presets) | preset styles | tap applies full style set to selected text |
| Edit | edit text | keyboard edit updates layer text live |
| Delete | delete layer | layer removed, undo restores it |
| Copy | duplicate layer | copy offset from original, independently editable |
| To front / To back | z-order move | overlap order visibly flips both ways |
| Position | X/Y position panel | numeric/slider move matches canvas |
| Relative position | align relative to canvas | align left/center/right/top/middle/bottom exact |
| Size | text size control | size change re-renders, handles follow |
| Padding | text padding control | padding changes text box, not glyph size |

## 3. Text styling panels (one working panel per tool)

| Tool | Controls (our range) | Base range | Acceptance |
|---|---|---|---|
| Color | palette + custom picker | observed | glyph color changes; picker is dark muted-grey sheet |
| Font | 19 bundled free + 4 system + import | 103 fonts — **unverified list, theirs not copied** | each font renders distinctly; import loads a user font file |
| Stroke | width 0–30, color | **unverified** (sub-panel blocked) | outline width/color visible at 0, mid, max |
| Shadow | direction 0–360, distance 0–60, blur 0–60, intensity 0–255, color | **unverified** (sub-panel blocked) | direction rotates shadow around glyph; blur softens; intensity fades |
| Gradient | on/off, angle 0–360, start color, end color | observed presets | angle rotates gradient across glyphs |
| Texture | None/Gold/Dots/Stripes (own generated) | their texture assets, not copied | pattern fills glyphs, None restores flat color |
| Curve | amount −60..60 | observed | positive/negative bend opposite ways, 0 = straight |
| 3D (text + shape) | depth 0–30, angle −60..60, color | observed extrude | depth adds extruded side, angle flips side |
| Perspective | angle −60..60 (own range, defined phase 3) | inventory only | text skews, reset returns flat |
| Reflection | on/off | inventory only | mirrored copy below, aligned to baseline |
| Mask | None/Circle/Rounded | inventory only | text clipped to mask shape |
| Emboss | present | inventory only | raised-edge lighting visible, off restores |
| Neon | present | inventory only | glow around glyphs, color follows text color |

## 4. Selection / transform

| Control | Base | Ours (v1.4) | Acceptance |
|---|---|---|---|
| Handles | 2 dots + rotate arc | 4 corner squares + rotate (beb asked 4 corners) | drag each corner scales; no extra dots |
| Drag move | yes | yes | layer follows finger, no jump on grab |
| Rotate | arc handle | rotate handle | rotation about layer centre, snap-free |
| Pinch scale | yes | via handles | scale keeps aspect unless corner drag says otherwise |

## 5. Stickers / shapes / drawing

| Control | Base | Ours (v1.4) | Acceptance |
|---|---|---|---|
| Stickers | 400+ (theirs) | 36 emoji stickers (own content) — **gap: count** | sticker adds as layer, transformable |
| Shapes | shapes panel | 10 drawn shapes | each shape renders, fill/stroke editable |
| Shape 3D | — | depth/angle/color (same panel as text 3D) | extrude visible on shape |
| Brush/draw | drawing | draw layer | stroke follows finger, width/color controls work |
| Eraser | eraser | paints background color on draw layer — **gap** | true erase to transparency (phase TBD) |

## 6. Photo effects

| Control | Our range | Acceptance |
|---|---|---|
| Brightness / Contrast / Saturation / Hue | sliders | each slider changes only its channel, 0 = original |
| Vignette / Noise / Stripes | sliders | effect strength scales, 0 = off |
| Filters B&W / Sepia / Vivid | presets | one-tap applies, original recoverable via undo |
| Rotate photo | rotate control | 90° steps, canvas refits |

## 7. Layers / history / project

| Control | Ours (v1.4) | Acceptance |
|---|---|---|
| Layer list | layers panel | select/reorder/hide from list matches canvas |
| Undo / Redo | history | every control above is undoable step by step |
| Project save/load | save/load, photo bitmap **not embedded — gap** | reopen restores layers incl. photo |
| Export PNG/JPEG | export popup: Share/Save, developer credit, version, GitHub link, close | file written at canvas size, share sheet opens |

## 8. Known gaps carried forward (honest, not hidden)

- Their 103 fonts / 400+ stickers / 32 theme photos: not copied (own assets only).
- No AI remove-background, no bezier path text, no true 3D rotate.
- Canvas square 1080 fixed; eraser not true-transparency; project save
  does not embed the photo layer bitmap.
- Font/Stroke/Shadow base ranges unverified (exit-dialog block) — re-check
  in audit phase before parity claims.

## Phase 3 editor UI (issue #28)

`ui/EditorScreen.kt` implements the editor screen on the phase 2 core:
muted dark-grey anchor (no purple-neon), canvas with drag-move layers and
4-corner + rotate selection, text tools strip in checklist order
(styles/edit/delete/copy/to front/to back/position/relative/size/padding),
one working panel per styling tool (color/font/stroke/shadow/gradient/
texture/curve/3D/perspective/reflection/mask/emboss/neon), add
text/shape/sticker/photo-placeholder, templates, background
color/gradient/pattern/photo-placeholder, layers panel
(select/hide/reorder/copy/delete/opacity/rotate/scale), draw + eraser,
undo/redo, empty state, export summary state. Anya's PR #25 minors are
fixed in core: reject-vs-clamp doc, negative rotation normalization,
perspective range defined above.

Anya PR #29 rework (3 major + 4 minor) fixed on the same branch: draw
strokes live in the document as DRAW layers (undo/redo/export/template
undo cover them), relative align uses the layer box (right/bottom stay
inside the canvas, centre/middle centre the layer), sliders commit once
per gesture (no undo flood) and ready/template designs open with empty
history while template switch is one undoable step, 48dp touch targets,
rotate indicator is decorative (no false semantics), background colour
pick turns gradient off, opacity clamp documented in core, shape fill
colour control in the Style panel, blank text rejected with an error.

Declared limits: Compose file not compiled in this repo yet (no Android
project here; APK phase wires the build), gallery/camera bitmap load and
export file write are APK-phase, curve is a bend approximation not true
path text, font import is APK-phase. Slider drag shows the value label
live and commits on release (canvas updates on release, not mid-drag).

## Phase 2 code start

`core/EditorCore.kt` implements the document model these controls act on:
layers (text/shape/sticker/photo/draw), transform, text style with the
ranges above clamped in one place, z-order ops, duplicate/delete, and
undo/redo history. Pure Kotlin, no Android dependency, so Anya can verify
it with the included test main before any UI phase. UI follows the
approved muted dark-grey anchor when Rem assigns the UI phase.

— Mikasa (Senior Developer)

## Phase 4 Android project + APK/AAB (issue #31)

Real Android Compose project scaffolded in this folder: Gradle
(settings/build/wrapper, AGP 8.7.3, Kotlin 2.0.21, Compose BOM
2024.12.01), `app/` module with manifest, `MainActivity` hosting the
phase 3 `EditorScreen`, muted dark-grey theme. The app module wires the
existing `core/` + `ui/` sources in place via `sourceSets` (single
copy, core test main excluded) — no duplicated editor code.

Build evidence (this phase): Compose + core + MainActivity compile
clean with the Kotlin 2.0.21 Compose compiler against the pinned
Compose 1.7.6 / Material3 1.3.1 / activity-compose 1.9.3 artifacts;
core checks ALL 46 PASSED. The author VM cannot run the Gradle daemon
(proxy-blocked, confirmed again this phase), so the debug APK +
release AAB and the emulator screenshot are produced by the
`pixelart-phase4` GitHub Actions workflow on the PR (Gradle
`assembleDebug` + `bundleRelease`, API 34 emulator, ready-design
screenshot artifact). Release AAB is unsigned — signing stays an
owner-controlled step, no keystore in this repo.

Still declared gaps (not hidden): gallery/camera bitmap load, export
file write, font import, true path-text curve (bend approximation),
slider canvas updates on release not mid-drag. No proprietary
PixelLab assets/code; no secrets in the project.
