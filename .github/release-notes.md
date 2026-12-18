## PixelArt v0.4.0

First public release of **PixelArt** — a clean, minimal poster & text-design
editor for Android, built with Kotlin + Jetpack Compose.

### Download
- **PixelArt-v0.4.0-debug.apk** — install this on your phone
- **PixelArt-v0.4.0-release.aab** — Android App Bundle (unsigned; signing is
  an owner-controlled step, no keystore in the repo)
- **SHA256SUMS.txt** — checksums for both files

### What's inside
- Ready design on open + one-tap templates
- Layers: text, shapes, stickers, drawing — reorder/hide/copy/delete,
  opacity, rotate, scale, undo/redo
- Text styling panels: color, font, stroke, shadow, gradient, texture,
  curve, 3D, perspective, reflection, mask, emboss, neon
- Backgrounds: color, gradient, pattern
- Four corner handles + rotate selection

### Honest gaps
- Gallery/camera photo loading, export file write and font import not wired yet
- Text curve is a bend approximation, not true path text
- Sliders update the canvas on release, not mid-drag
- Square canvas for now; release AAB unsigned

Made by Alamin Sarkar Diganto.
