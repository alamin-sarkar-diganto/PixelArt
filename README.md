<p align="center">
  <img src="assets/pixelart-banner.svg" alt="PixelArt — design text, shapes and posters on your phone" width="100%">
</p>

<p align="center">
  <a href="https://github.com/alamin-sarkar-diganto/PixelArt/releases/latest"><img src="https://img.shields.io/github/v/release/alamin-sarkar-diganto/PixelArt?label=release&color=b3271e" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/platform-Android%2024%2B-202124" alt="Android 24+">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-202228" alt="Kotlin + Jetpack Compose">
</p>

# PixelArt

A clean, minimal pixel-art & text-design editor for Android — built
phone-first, easy to see, easy to use. Warm cream + deep red locked UI
(11 screens: Splash, My Studio, Templates, Editor, Text, Pixel Font,
Add Image, Shapes, Draw, Layers, Export) with Settings Appearance themes —
light 3 (Cream Red, Sage Green, Rose Peach), dark 3 (Charcoal Amber,
Midnight Blue, Mono Black) and System. Open the app and a ready design is
already on the canvas: tap a template, move layers with four corner
handles, style your text, and make it yours.

<p align="center">
  <img src="docs/screenshot.png" alt="PixelArt editor on an emulator — ready design with selection handles" width="300">
</p>

## Download

Grab the APK from the [latest release](https://github.com/alamin-sarkar-diganto/PixelArt/releases/latest)
and install it on your phone. The release also carries the AAB bundle
(unsigned — signing is an owner-controlled step, no keystore lives in this repo).

## What's inside

- **Ready design on open** — no blank canvas; one-tap templates to start from
- **Layers** — text, shapes, stickers, drawing; reorder, hide, copy, delete,
  opacity, rotate, scale; undo/redo for every step
- **Text styling** — color, font, stroke, shadow, gradient, texture, curve,
  3D extrude, perspective, reflection, mask, emboss, neon — one working panel
  per tool, sliders with +/− steppers
- **Shapes & drawing** — drawn shapes with fill/stroke, brush + eraser layers
- **Backgrounds** — color, gradient and pattern fills
- **Themes** — Settings → Appearance: light 3 + dark 3 + System, applied live and saved
- **Selection** — four corner handles + rotate, drag to move

The full per-control checklist lives in
[`docs/CONTROL_CHECKLIST.md`](docs/CONTROL_CHECKLIST.md).

## Honest gaps (current release)

- Gallery/camera photo loading, crop, export file write and font import are
  not wired yet — those buttons are disabled and labelled "Coming soon"
  in the app, no broken promise
- Text curve is a bend approximation, not true path text
- Sliders update the canvas on release, not mid-drag
- Canvas is square for now
- Release AAB is unsigned

## Build it yourself

```bash
./gradlew :app:assembleDebug :app:bundleRelease
```

Requires JDK 17 and the Android SDK (compile/target SDK 35, min SDK 24).
CI builds the same outputs on every push — see
[`.github/workflows/build.yml`](.github/workflows/build.yml).

## Project layout

| Path | What |
| --- | --- |
| `core/EditorCore.kt` | Pure-Kotlin document model (layers, transform, styles, undo/redo) |
| `core/EditorCoreTest.kt` | Core checks (46 checks, plain `main`) |
| `ui/EditorScreen.kt` | Compose editor screen + tool panels |
| `ui/LockedUi.kt` | Locked 11-screen shell + Appearance themes |
| `app/` | Android app module hosting the editor |

---

Made by **Alamin Sarkar Diganto** · PixelArt v0.4.0
