package pixelart.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import pixelart.core.AlignX
import pixelart.core.AlignY
import pixelart.core.Argb
import pixelart.core.Background
import pixelart.core.BackgroundPattern
import pixelart.core.DrawStroke
import pixelart.core.EditorDocument
import pixelart.core.GradientStyle
import pixelart.core.Layer
import pixelart.core.LayerKind
import pixelart.core.MaskKind
import pixelart.core.Ranges
import pixelart.core.ShadowStyle
import pixelart.core.StrokePoint
import pixelart.core.TextureKind
import pixelart.core.Transform

/**
 * PixelArt — editor UI + tool implementation (issue #28, phase 3).
 *
 * Locked UI — Cream Red (beb approved 9/10, Rem #18 comments
 * 7859105148 / 7859128379): warm cream, deep red, soft peach.
 * Toolbar/panel/picker layout follows
 * Yor's approved references (knowledge/RESEARCH_LOG.md): canvas on top,
 * text tools strip under it, one working panel per tool below.
 *
 * Every control mutates [EditorDocument] from core/EditorCore.kt —
 * draw strokes included, as DRAW layers — so undo/redo covers all
 * tools. Sliders commit once per gesture (on release / stepper tap),
 * not per value change. No blank/highlight-only buttons: a control
 * that cannot finish its job in this phase (gallery bitmap load, export
 * file write, true path-text curve) says so in the status line instead
 * of pretending. Clean-room: own code, no base-app code or assets.
 */

// Locked UI tokens (Rem #18, 7859128379): default Cream Red — warm
// cream background, charcoal ink, deep-red primary, soft-peach
// container, white card. Tokens are snapshot state so the Settings
// Appearance themes (light 3 + dark 3 + system, see LockedUi.kt)
// retheme every editor panel live, not just the shell screens.
private var Bg by mutableStateOf(Color(0xFFF7EFE3))
private var Surface by mutableStateOf(Color(0xFFFFFAF2))
private var Panel by mutableStateOf(Color(0xFFFBE3D3))
private var Ink by mutableStateOf(Color(0xFF2B211C))
private var Muted by mutableStateOf(Color(0xFF7A6A61))
private var Accent by mutableStateOf(Color(0xFFB3271E))
private var OnAccent by mutableStateOf(Color(0xFFFFFFFF))
private var Outline by mutableStateOf(Color(0xFFE5D5C3))
private var EditorDark by mutableStateOf(false)
private val ErrorRed = Color(0xFFB3271E)

/** Apply a Settings Appearance palette to the editor panels. */
internal fun applyEditorPalette(
    bg: Color, surface: Color, panel: Color, ink: Color, muted: Color,
    accent: Color, onAccent: Color, outline: Color, dark: Boolean,
) {
    Bg = bg; Surface = surface; Panel = panel; Ink = ink; Muted = muted
    Accent = accent; OnAccent = onAccent; Outline = outline; EditorDark = dark
}

private fun Argb.toColor() = Color(this)

private val Palette: List<Argb> = listOf(
    0xFFFFFFFF, 0xFFE8EAED, 0xFF9AA0A6, 0xFF202124, 0xFF000000,
    0xFFFFCC00, 0xFFFF8A3D, 0xFFE5484D, 0xFF3E9B4F, 0xFF2E7FC2,
    0xFF7A5C3E, 0xFFF2C6C2,
)

private enum class MainTab { ADD, STYLE, BACKGROUND, LAYERS, DRAW }
private enum class StripPanel { NONE, STYLES, EDIT, POSITION, RELATIVE, SIZE, PADDING }
private enum class StyleTool { COLOR, FONT, STROKE, SHADOW, GRADIENT, TEXTURE, CURVE, DEPTH3D, MORE }

/** Ready design on open (checklist §1): never a blank canvas, no build history. */
fun readyDocument(): EditorDocument {
    var doc = EditorDocument(background = Background(color = 0xFFFFFAF2))
    doc = doc.addLayer(
        LayerKind.SHAPE, assetRef = "heart",
        transform = Transform(x = 430f, y = 240f, scale = 1f),
        textStyle = pixelart.core.TextStyle(color = 0xFFB3271E),
    )
    doc = doc.addLayer(
        LayerKind.TEXT, text = "Your design",
        transform = Transform(x = 250f, y = 520f),
        textStyle = pixelart.core.TextStyle(size = 84f, color = 0xFF2B211C),
    )
    return doc.clearedHistory()
}

private fun templateDocument(index: Int): EditorDocument = when (index) {
    0 -> readyDocument()
    1 -> EditorDocument(background = Background(color = 0xFF2E7FC2))
        .addLayer(LayerKind.TEXT, text = "Sale 50%", transform = Transform(x = 280f, y = 470f))
        .clearedHistory()
    2 -> EditorDocument(background = Background(color = 0xFF3E9B4F))
        .addLayer(LayerKind.STICKER, assetRef = "🌿", transform = Transform(x = 440f, y = 330f))
        .addLayer(LayerKind.TEXT, text = "Nature", transform = Transform(x = 360f, y = 620f))
        .clearedHistory()
    else -> EditorDocument(
        background = Background(
            gradient = GradientStyle(enabled = true, angleDeg = 45f, startColor = 0xFF202124, endColor = 0xFF7A5C3E),
        ),
    ).addLayer(LayerKind.TEXT, text = "Golden hour", transform = Transform(x = 240f, y = 470f))
        .clearedHistory()
}

/** Rendered layer size in canvas units, for relative-position alignment. */
private fun layerSize(layer: Layer): Pair<Float, Float> {
    val scale = layer.transform.scale
    val (width, height) = when (layer.kind) {
        LayerKind.TEXT -> {
            val style = layer.textStyle
            val textWidth = layer.text.length.coerceAtLeast(1) * style.size * 0.62f
            (textWidth + style.padding * 2f) to (style.size * 1.25f + style.padding * 2f)
        }
        LayerKind.SHAPE -> 220f to 220f
        LayerKind.STICKER -> 170f to 170f
        LayerKind.PHOTO -> 420f to 300f
        LayerKind.DRAW -> {
            val points = layer.drawStrokes.flatMap { it.points }
            if (points.isEmpty()) {
                0f to 0f
            } else {
                (points.maxOf { it.x } - points.minOf { it.x }) to
                    (points.maxOf { it.y } - points.minOf { it.y })
            }
        }
    }
    return (width * scale) to (height * scale)
}

@Composable
fun EditorScreen(
    modifier: Modifier = Modifier,
    initialDocument: EditorDocument = readyDocument(),
    onExport: (EditorDocument) -> Unit = {},
    // Locked-UI shell hoists the document so the Text / Font / Image /
    // Shapes / Draw / Layers / Export screens edit the same design.
    documentState: MutableState<EditorDocument>? = null,
    embedded: Boolean = false,
) {
    // Opened design starts with empty history: Undo must not break it.
    val internalState = remember(initialDocument) { mutableStateOf(initialDocument.clearedHistory()) }
    var document by (documentState ?: internalState)
    var tab by remember { mutableStateOf(MainTab.ADD) }
    var stripPanel by remember { mutableStateOf(StripPanel.NONE) }
    var styleTool by remember { mutableStateOf(StyleTool.COLOR) }
    var status by remember { mutableStateOf(if (embedded) "" else "Export file write — Coming soon. Baki edit sob kaj kore.") }
    var drawMode by remember { mutableStateOf(false) }
    var eraser by remember { mutableStateOf(false) }
    var brushColor by remember { mutableStateOf<Argb>(0xFFB3271E) }
    var brushWidth by remember { mutableStateOf(16f) }
    var stylePreset by remember { mutableStateOf(0) }

    val selected = document.selected()
    var editText by remember(selected?.id) { mutableStateOf(selected?.text ?: "") }

    fun updateStyle(change: (pixelart.core.TextStyle) -> pixelart.core.TextStyle) {
        val layer = document.selected() ?: return
        document = document.setTextStyle(layer.id, change(layer.textStyle))
    }

    MaterialTheme(
        colorScheme = (if (EditorDark) darkColorScheme(
            primary = Accent,
            onPrimary = OnAccent,
            secondary = Muted,
            background = Bg,
            onBackground = Ink,
            surface = Surface,
            onSurface = Ink,
            surfaceVariant = Panel,
            onSurfaceVariant = Muted,
            outline = Outline,
            error = ErrorRed,
        ) else lightColorScheme(
            primary = Accent,
            onPrimary = OnAccent,
            secondary = Muted,
            background = Bg,
            onBackground = Ink,
            surface = Surface,
            onSurface = Ink,
            surfaceVariant = Panel,
            onSurfaceVariant = Muted,
            outline = Outline,
            error = ErrorRed,
        )),
    ) {
        Column(modifier.fillMaxSize().background(Bg)) {
            // Top bar: undo / redo / export always reachable.
            Row(
                Modifier.fillMaxWidth().background(Surface).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!embedded) Text("PixelArt", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                Spacer(Modifier.weight(1f))
                ToolButton("Undo", enabled = document.canUndo) { document = document.undo() }
                Spacer(Modifier.width(8.dp))
                ToolButton("Redo", enabled = document.canRedo) { document = document.redo() }
                Spacer(Modifier.width(8.dp))
                // Export file write not wired yet: disabled + reason in
                // the status line, no broken promise (Yor honesty rule).
                if (!embedded) Button(
                    onClick = { onExport(document) },
                    enabled = false,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Export", fontSize = 12.sp, fontWeight = FontWeight.Medium) }
            }
            if (status.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().background(Panel).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(status, color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    ToolButton("Close") { status = "" }
                }
            }

            EditorCanvas(
                document = document,
                drawMode = drawMode,
                eraser = eraser,
                brushColor = brushColor,
                brushWidth = brushWidth,
                onSelect = { document = document.select(it) },
                onMove = { id, dx, dy -> document = document.moveLayer(id, dx, dy) },
                onStroke = { stroke -> document = document.addDrawStroke(stroke) },
                onEraseAt = { point -> document = document.eraseDrawAt(point.x, point.y, radius = 48f) },
                onAddText = {
                    document = document.addLayer(
                        LayerKind.TEXT, text = "New text",
                        transform = Transform(x = 330f, y = 470f),
                    )
                },
                onTransform = { id, transform -> document = document.setTransform(id, transform) },
            )

            // Text tools strip, checklist order: styles, edit, delete, copy,
            // to front, to back, position, relative position, size, padding.
            if (selected != null && selected.kind == LayerKind.TEXT) {
                Row(
                    Modifier.fillMaxWidth().background(Surface)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ToolButton("Styles") { stripPanel = StripPanel.STYLES }
                    ToolButton("Edit") { editText = selected.text; stripPanel = StripPanel.EDIT }
                    ToolButton("Delete") { document = document.deleteLayer(selected.id) }
                    ToolButton("Copy") { document = document.duplicateLayer(selected.id) }
                    ToolButton("To front") { document = document.bringToFront(selected.id) }
                    ToolButton("To back") { document = document.sendToBack(selected.id) }
                    ToolButton("Position") { stripPanel = StripPanel.POSITION }
                    ToolButton("Relative") { stripPanel = StripPanel.RELATIVE }
                    ToolButton("Size") { stripPanel = StripPanel.SIZE }
                    ToolButton("Padding") { stripPanel = StripPanel.PADDING }
                }
                StripPanelContent(
                    panel = stripPanel,
                    layer = selected,
                    editText = editText,
                    onEditText = { editText = it },
                    onApplyText = { document = document.setText(selected.id, editText) },
                    onPreset = { index ->
                        stylePreset = index
                        updateStyle { style ->
                            when (index) {
                                0 -> style.copy(color = 0xFFFFFFFF, size = 84f, strokeWidth = 0f, neon = false)
                                1 -> style.copy(color = 0xFFFFCC00, size = 96f, strokeWidth = 4f, strokeColor = 0xFF000000)
                                2 -> style.copy(color = 0xFFFFFFFF, size = 72f, neon = true)
                                else -> style.copy(
                                    size = 80f,
                                    gradient = GradientStyle(enabled = true, angleDeg = 45f, startColor = 0xFFFFCC00, endColor = 0xFFFF8A3D),
                                )
                            }
                        }
                    },
                    presetIndex = stylePreset,
                    onTransform = { document = document.setTransform(selected.id, it) },
                    onAlign = { x, y ->
                        val (layerWidth, layerHeight) = layerSize(selected)
                        document = document.alignLayer(selected.id, x, y, layerWidth, layerHeight)
                    },
                    onStyle = { updateStyle { s -> it(s) } },
                )
            } else if (selected != null) {
                Row(
                    Modifier.fillMaxWidth().background(Surface)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ToolButton("Delete") { document = document.deleteLayer(selected.id) }
                    ToolButton("Copy") { document = document.duplicateLayer(selected.id) }
                    ToolButton("To front") { document = document.bringToFront(selected.id) }
                    ToolButton("To back") { document = document.sendToBack(selected.id) }
                    ToolButton(if (selected.visible) "Hide" else "Show") {
                        document = document.setVisible(selected.id, !selected.visible)
                    }
                }
            }

            // Main tool tabs.
            Row(
                Modifier.fillMaxWidth().background(Surface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MainTab.entries.forEach { entry ->
                    ChipButton(entry.name.lowercase().replaceFirstChar { it.uppercase() }, tab == entry) {
                        tab = entry
                        if (entry != MainTab.DRAW) drawMode = false
                    }
                }
            }

            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (tab) {
                    MainTab.ADD -> AddPanel(
                        onAddText = {
                            document = document.addLayer(
                                LayerKind.TEXT, text = "New text",
                                transform = Transform(x = 330f, y = 470f),
                            )
                        },
                        onAddShape = { shape ->
                            document = document.addLayer(
                                LayerKind.SHAPE, assetRef = shape,
                                transform = Transform(x = 430f, y = 430f),
                            )
                        },
                        onAddSticker = { sticker ->
                            document = document.addLayer(
                                LayerKind.STICKER, assetRef = sticker,
                                transform = Transform(x = 440f, y = 430f),
                            )
                        },
                        onAddPhoto = {
                            document = document.addLayer(
                                LayerKind.PHOTO, assetRef = "placeholder",
                                transform = Transform(x = 330f, y = 390f),
                            )
                            status = "Photo load — Coming soon."
                        },
                        // One undoable step: undo restores the previous
                        // design, draw strokes included.
                        onTemplate = { document = document.replaceWith(templateDocument(it)) },
                    )
                    MainTab.STYLE -> StylePanel(
                        layer = selected,
                        tool = styleTool,
                        onTool = { styleTool = it },
                        onStyle = { updateStyle { s -> it(s) } },
                    )
                    MainTab.BACKGROUND -> BackgroundPanel(
                        background = document.background,
                        onBackground = { document = document.setBackground(it) },
                        onPhotoBackground = {
                            document = document.setBackground(document.background.copy(photoRef = "placeholder"))
                            status = "Photo background — Coming soon."
                        },
                    )
                    MainTab.LAYERS -> LayersPanel(
                        document = document,
                        onSelect = { document = document.select(it) },
                        onVisible = { id, visible -> document = document.setVisible(id, visible) },
                        onReorder = { id, delta -> document = document.reorderLayer(id, delta) },
                        onDelete = { document = document.deleteLayer(it) },
                        onDuplicate = { document = document.duplicateLayer(it) },
                        onOpacity = { id, value -> document = document.setOpacity(id, value) },
                        onTransform = { id, transform -> document = document.setTransform(id, transform) },
                    )
                    MainTab.DRAW -> DrawPanel(
                        drawMode = drawMode,
                        eraser = eraser,
                        brushColor = brushColor,
                        brushWidth = brushWidth,
                        strokeCount = document.drawStrokes.size,
                        onDrawMode = { drawMode = it },
                        onEraser = { eraser = it },
                        onBrushColor = { brushColor = it },
                        onBrushWidth = { brushWidth = it },
                        onUndoStroke = { document = document.removeLastDrawStroke() },
                        onClear = { document = document.clearDrawStrokes() },
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorCanvas(
    document: EditorDocument,
    drawMode: Boolean,
    eraser: Boolean,
    brushColor: Argb,
    brushWidth: Float,
    onSelect: (Long?) -> Unit,
    onMove: (Long, Float, Float) -> Unit,
    onStroke: (DrawStroke) -> Unit,
    onEraseAt: (Offset) -> Unit,
    onAddText: () -> Unit,
    onTransform: (Long, Transform) -> Unit,
) {
    val density = LocalDensity.current
    val currentStroke = remember { mutableStateOf<List<Offset>>(emptyList()) }
    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
            .aspectRatio(1f).clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .border(1.dp, Outline, RoundedCornerShape(16.dp)),
    ) {
        val scaleDp = maxWidth.value / document.canvasSize.toFloat()
        val unitPx = with(density) { maxWidth.toPx() } / document.canvasSize.toFloat()
        val bg = document.background
        val bgBrush = if (bg.gradient.enabled) {
            val rad = Math.toRadians(bg.gradient.angleDeg.toDouble())
            Brush.linearGradient(
                listOf(bg.gradient.startColor.toColor(), bg.gradient.endColor.toColor()),
                start = Offset.Zero,
                end = Offset((cos(rad) * 1000).toFloat(), (sin(rad) * 1000).toFloat()),
            )
        } else {
            Brush.linearGradient(listOf(bg.color.toColor(), bg.color.toColor()))
        }
        Box(Modifier.fillMaxSize().background(bgBrush))
        if (bg.photoRef.isNotEmpty()) {
            Text(
                "Photo background — Coming soon",
                color = Muted, fontSize = 13.sp,
                modifier = Modifier.align(Alignment.TopCenter).padding(10.dp),
            )
        }
        if (bg.pattern != BackgroundPattern.NONE) {
            Canvas(Modifier.fillMaxSize()) {
                val step = 54f * unitPx
                val dot = Color.White.copy(alpha = 0.14f)
                when (bg.pattern) {
                    BackgroundPattern.DOTS -> {
                        var x = step / 2
                        while (x < size.width) {
                            var y = step / 2
                            while (y < size.height) {
                                drawCircle(dot, radius = 3f * unitPx, center = Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                    }
                    BackgroundPattern.STRIPES -> {
                        var x = -size.height
                        while (x < size.width) {
                            drawLine(dot, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 10f * unitPx)
                            x += step
                        }
                    }
                    BackgroundPattern.GRID -> {
                        var x = step
                        while (x < size.width) {
                            drawLine(dot, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f * unitPx)
                            x += step
                        }
                        var y = step
                        while (y < size.height) {
                            drawLine(dot, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f * unitPx)
                            y += step
                        }
                    }
                    BackgroundPattern.NONE -> Unit
                }
            }
        }

        // Layers render in z-order; DRAW layers render their strokes
        // from the document, so export/undo/template all include them.
        document.layers.filter { it.visible }.forEach { layer ->
            if (layer.kind == LayerKind.DRAW) {
                Canvas(Modifier.fillMaxSize().alpha(layer.opacity)) {
                    layer.drawStrokes.forEach { stroke ->
                        for (i in 1 until stroke.points.size) {
                            drawLine(
                                stroke.color.toColor(),
                                Offset(stroke.points[i - 1].x * unitPx, stroke.points[i - 1].y * unitPx),
                                Offset(stroke.points[i].x * unitPx, stroke.points[i].y * unitPx),
                                strokeWidth = stroke.width * unitPx,
                            )
                        }
                    }
                }
            } else {
                LayerView(
                    layer = layer,
                    selected = layer.id == document.selectedId,
                    scaleDp = scaleDp,
                    unitPx = unitPx,
                    onSelect = { onSelect(layer.id) },
                    onMove = { dx, dy -> onMove(layer.id, dx, dy) },
                    onTransform = { onTransform(layer.id, it) },
                )
            }
        }
        if (drawMode) {
            Box(
                Modifier.fillMaxSize().pointerInput(eraser, brushColor, brushWidth) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val point = Offset(offset.x / unitPx, offset.y / unitPx)
                            if (eraser) onEraseAt(point) else currentStroke.value = listOf(point)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val point = Offset(change.position.x / unitPx, change.position.y / unitPx)
                            if (eraser) onEraseAt(point) else currentStroke.value = currentStroke.value + point
                        },
                        onDragEnd = {
                            if (!eraser && currentStroke.value.size > 1) {
                                onStroke(
                                    DrawStroke(
                                        points = currentStroke.value.map { StrokePoint(it.x, it.y) },
                                        color = brushColor,
                                        width = brushWidth,
                                    ),
                                )
                            }
                            currentStroke.value = emptyList()
                        },
                    )
                },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    for (i in 1 until currentStroke.value.size) {
                        drawLine(
                            brushColor.toColor(),
                            Offset(currentStroke.value[i - 1].x * unitPx, currentStroke.value[i - 1].y * unitPx),
                            Offset(currentStroke.value[i].x * unitPx, currentStroke.value[i].y * unitPx),
                            strokeWidth = brushWidth * unitPx,
                        )
                    }
                }
            }
        }

        if (document.layers.isEmpty()) {
            Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("No layers yet", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Add text, shape or sticker to start.", color = Muted, fontSize = 13.sp)
                Button(onClick = onAddText) { Text("Add text") }
            }
        }
    }
}

@Composable
private fun LayerView(
    layer: Layer,
    selected: Boolean,
    scaleDp: Float,
    unitPx: Float,
    onSelect: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onTransform: (Transform) -> Unit,
) {
    val dragState = remember(layer.id) { mutableStateOf(Offset.Zero) }
    val drag = dragState.value
    // Handle drags (corner scale / rotate) preview transiently and
    // commit ONCE on drag end: one drag = one undo step, no history
    // flood (Anya major 1, #34 rework). Same rule as sliders.
    val preview = remember(layer.id) { mutableStateOf<Transform?>(null) }
    val t = preview.value ?: layer.transform
    Box(
        Modifier
            .offset {
                IntOffset(
                    ((t.x + drag.x) * unitPx).roundToInt(),
                    ((t.y + drag.y) * unitPx).roundToInt(),
                )
            }
            .graphicsLayer {
                rotationZ = t.rotationDeg +
                    if (layer.kind == LayerKind.TEXT) layer.textStyle.curveAmount / 4f else 0f
                rotationX = if (layer.kind == LayerKind.TEXT) layer.textStyle.perspectiveDeg else 0f
                scaleX = t.scale
                scaleY = t.scale
                alpha = layer.opacity
                cameraDistance = 24f * density
            }
            .clickable { onSelect() }
            .pointerInput(layer.id) {
                detectDragGestures(
                    onDragStart = { onSelect() },
                    onDrag = { change, amount ->
                        change.consume()
                        dragState.value += Offset(amount.x / unitPx, amount.y / unitPx)
                    },
                    onDragEnd = {
                        val total = dragState.value
                        if (total != Offset.Zero) onMove(total.x, total.y)
                        dragState.value = Offset.Zero
                    },
                    onDragCancel = { dragState.value = Offset.Zero },
                )
            }
            .then(
                if (selected) Modifier.border(2.dp, Accent, RoundedCornerShape(8.dp))
                else Modifier,
            )
            .padding(6.dp),
    ) {
        when (layer.kind) {
            LayerKind.TEXT -> StyledText(layer, scaleDp)
            LayerKind.SHAPE -> ShapeView(layer.assetRef, layer.textStyle.color.toColor(), scaleDp)
            LayerKind.STICKER -> Text(layer.assetRef, fontSize = (140f * scaleDp).sp)
            LayerKind.PHOTO -> Box(
                Modifier.size((420f * scaleDp).dp, (300f * scaleDp).dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Panel)
                    .border(1.dp, Muted, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("Photo\nComing soon", color = Muted, fontSize = 14.sp)
            }
            // DRAW layers render in EditorCanvas from document strokes.
            LayerKind.DRAW -> Text("Draw: ${layer.drawStrokes.size} strokes", color = Muted, fontSize = 12.sp)
        }
        if (selected) {
            // 4 corner handles: 16dp visual in 48dp touch area, drag = scale.
            // Rotate handle: 48dp touch, drag = rotate (Yor skeleton §5).
            listOf(
                Alignment.TopStart, Alignment.TopEnd,
                Alignment.BottomStart, Alignment.BottomEnd,
            ).forEach { alignment ->
                val startScale = remember(layer.id, alignment) { mutableStateOf(t.scale) }
                val totalDy = remember(layer.id, alignment) { mutableStateOf(0f) }
                val hx = if (alignment == Alignment.TopStart ||
                    alignment == Alignment.BottomStart) (-24).dp else 24.dp
                val hy = if (alignment == Alignment.TopStart ||
                    alignment == Alignment.TopEnd) (-24).dp else 24.dp
                Box(
                    Modifier.align(alignment).offset(x = hx, y = hy).size(48.dp)
                        .pointerInput(layer.id, alignment, layer.transform) {
                            detectDragGestures(
                                onDragStart = { startScale.value = layer.transform.scale; totalDy.value = 0f },
                                onDrag = { change, amount ->
                                    change.consume()
                                    totalDy.value += amount.y / unitPx
                                    val sign = if (alignment == Alignment.TopStart ||
                                        alignment == Alignment.TopEnd) -1f else 1f
                                    preview.value = layer.transform.copy(
                                            scale = (startScale.value +
                                                sign * totalDy.value / 220f).coerceIn(0.05f, 3f),
                                    )
                                },
                                onDragEnd = {
                                    preview.value?.let { if (it != layer.transform) onTransform(it) }
                                    preview.value = null
                                },
                                onDragCancel = { preview.value = null },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(16.dp)
                            .background(Accent, RoundedCornerShape(4.dp))
                            .border(1.dp, OnAccent, RoundedCornerShape(4.dp)),
                    )
                }
            }
            val startRot = remember(layer.id) { mutableStateOf(t.rotationDeg) }
            val totalDx = remember(layer.id) { mutableStateOf(0f) }
            Box(
                Modifier.align(Alignment.TopCenter).offset(y = (-40).dp).size(48.dp)
                    .pointerInput(layer.id, layer.transform) {
                        detectDragGestures(
                            onDragStart = { startRot.value = layer.transform.rotationDeg; totalDx.value = 0f },
                            onDrag = { change, amount ->
                                change.consume()
                                totalDx.value += amount.x / unitPx
                                preview.value = layer.transform.copy(
                                    rotationDeg = startRot.value + totalDx.value * 0.5f,
                                )
                            },
                            onDragEnd = {
                                preview.value?.let { if (it != layer.transform) onTransform(it) }
                                preview.value = null
                            },
                            onDragCancel = { preview.value = null },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(24.dp).background(Accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("↻", color = OnAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun StyledText(layer: Layer, scaleDp: Float) {
    val style = layer.textStyle
    val fontFamily = when (style.fontId) {
        "serif", "bundled-1" -> FontFamily.Serif
        "mono" -> FontFamily.Monospace
        "cursive" -> FontFamily.Cursive
        else -> FontFamily.SansSerif
    }
    val brush: Brush? = when {
        style.gradient.enabled -> {
            val rad = Math.toRadians(style.gradient.angleDeg.toDouble())
            Brush.linearGradient(
                listOf(style.gradient.startColor.toColor(), style.gradient.endColor.toColor()),
                start = Offset.Zero,
                end = Offset((cos(rad) * 600).toFloat(), (sin(rad) * 600).toFloat()),
            )
        }
        style.texture == TextureKind.GOLD ->
            Brush.linearGradient(listOf(Color(0xFFFFE08A), Color(0xFFB8860B), Color(0xFFFFE08A)))
        style.texture == TextureKind.DOTS ->
            Brush.linearGradient(listOf(Color.White, Color(0xFF9AA0A6), Color.White))
        style.texture == TextureKind.STRIPES ->
            Brush.linearGradient(listOf(Color.White, Color(0xFF5F6368), Color.White))
        else -> null
    }
    val shadow: Shadow? = when {
        style.neon -> Shadow(style.color.toColor(), Offset.Zero, blurRadius = 28f)
        style.shadow != null -> {
            val s = style.shadow
            val rad = Math.toRadians(s.directionDeg.toDouble())
            Shadow(
                s.color.toColor().copy(alpha = s.intensity / 255f),
                Offset((cos(rad) * s.distance).toFloat(), (sin(rad) * s.distance).toFloat()),
                blurRadius = s.blur,
            )
        }
        style.emboss -> Shadow(Color(0xFF5F6368), Offset(3f, 3f), blurRadius = 1f)
        else -> null
    }
    val textStyle = if (brush != null) {
        TextStyle(
            brush = brush,
            fontSize = (style.size * scaleDp).sp,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            shadow = shadow,
        )
    } else {
        TextStyle(
            color = style.color.toColor(),
            fontSize = (style.size * scaleDp).sp,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            shadow = shadow,
        )
    }
    val maskModifier = when (style.mask) {
        MaskKind.CIRCLE -> Modifier.clip(CircleShape)
        MaskKind.ROUNDED -> Modifier.clip(RoundedCornerShape(18.dp))
        MaskKind.NONE -> Modifier
    }
    Column(
        Modifier.then(maskModifier).padding((style.padding * scaleDp).dp),
    ) {
        Box {
            // 3D extrude copies behind the glyphs.
            if (style.depth3d.depth > 0f) {
                val steps = (style.depth3d.depth / 5f).roundToInt().coerceIn(1, 6)
                for (i in steps downTo 1) {
                    val dir = if (style.depth3d.angleDeg >= 0f) 1f else -1f
                    Text(
                        layer.text,
                        style = TextStyle(color = style.depth3d.color.toColor(), fontSize = textStyle.fontSize, fontFamily = fontFamily, fontWeight = FontWeight.Bold),
                        modifier = Modifier.offset(x = (i * 2f * dir).dp, y = (i * 2f).dp),
                    )
                }
            }
            if (style.strokeWidth > 0f) {
                Text(
                    layer.text,
                    style = TextStyle(
                        color = style.strokeColor.toColor(),
                        fontSize = textStyle.fontSize,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        drawStyle = Stroke(width = style.strokeWidth * scaleDp * 2f),
                    ),
                )
            }
            Text(layer.text, style = textStyle)
        }
        if (style.reflection) {
            Text(
                layer.text,
                style = textStyle,
                modifier = Modifier.graphicsLayer { scaleY = -1f }.alpha(0.32f),
            )
        }
    }
}

@Composable
private fun ShapeView(shape: String, color: Color, scaleDp: Float) {
    val sizeDp = (220f * scaleDp).dp
    Canvas(Modifier.size(sizeDp)) {
        when (shape) {
            "circle" -> drawCircle(color, radius = size.minDimension / 2f)
            "triangle" -> drawPath(
                Path().apply {
                    moveTo(size.width / 2f, 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                },
                color,
            )
            "star" -> drawPath(starPath(size.width, size.height), color)
            "heart" -> drawPath(heartPath(size.width, size.height), color)
            "line" -> drawLine(
                color, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f),
                strokeWidth = size.height / 10f,
            )
            else -> drawRect(color, size = size)
        }
    }
}

private fun starPath(w: Float, h: Float): Path {
    val path = Path()
    val cx = w / 2f
    val cy = h / 2f
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) w / 2f else w / 5f
        val angle = Math.toRadians((i * 36 - 90).toDouble())
        val x = cx + (cos(angle) * radius).toFloat()
        val y = cy + (sin(angle) * radius).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun heartPath(w: Float, h: Float): Path = Path().apply {
    moveTo(w / 2f, h * 0.92f)
    cubicTo(w * 0.05f, h * 0.55f, w * 0.08f, h * 0.12f, w * 0.30f, h * 0.10f)
    cubicTo(w * 0.42f, h * 0.09f, w * 0.50f, h * 0.18f, w / 2f, h * 0.30f)
    cubicTo(w * 0.50f, h * 0.18f, w * 0.58f, h * 0.09f, w * 0.70f, h * 0.10f)
    cubicTo(w * 0.92f, h * 0.12f, w * 0.95f, h * 0.55f, w / 2f, h * 0.92f)
    close()
}

@Composable
private fun StripPanelContent(
    panel: StripPanel,
    layer: Layer,
    editText: String,
    onEditText: (String) -> Unit,
    onApplyText: () -> Unit,
    onPreset: (Int) -> Unit,
    presetIndex: Int,
    onTransform: (Transform) -> Unit,
    onAlign: (AlignX?, AlignY?) -> Unit,
    onStyle: ((pixelart.core.TextStyle) -> pixelart.core.TextStyle) -> Unit,
) {
    if (panel == StripPanel.NONE) return
    Column(
        Modifier.fillMaxWidth().background(Panel).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (panel) {
            StripPanel.STYLES -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Plain", "Bold outline", "Neon", "Gradient").forEachIndexed { index, label ->
                    ChipButton(label, presetIndex == index) { onPreset(index) }
                }
            }
            StripPanel.EDIT -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = editText,
                        onValueChange = onEditText,
                        label = { Text("Text") },
                        isError = editText.isBlank(),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onApplyText, enabled = editText.isNotBlank()) { Text("Apply") }
                }
                if (editText.isBlank()) {
                    Text(
                        "Text khali rakha jabe na — khali text invisible layer hobe.",
                        color = Muted, fontSize = 12.sp,
                    )
                }
            }
            StripPanel.POSITION -> {
                SliderRow("X", layer.transform.x, -200f..1080f) {
                    onTransform(layer.transform.copy(x = it))
                }
                SliderRow("Y", layer.transform.y, -200f..1080f) {
                    onTransform(layer.transform.copy(y = it))
                }
                SliderRow("Rotate", layer.transform.rotationDeg, 0f..360f) {
                    onTransform(layer.transform.copy(rotationDeg = it))
                }
                SliderRow("Scale", layer.transform.scale, 0.05f..3f) {
                    onTransform(layer.transform.copy(scale = it))
                }
            }
            StripPanel.RELATIVE -> {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToolButton("Left") { onAlign(AlignX.LEFT, null) }
                    ToolButton("Center") { onAlign(AlignX.CENTER, null) }
                    ToolButton("Right") { onAlign(AlignX.RIGHT, null) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToolButton("Top") { onAlign(null, AlignY.TOP) }
                    ToolButton("Middle") { onAlign(null, AlignY.MIDDLE) }
                    ToolButton("Bottom") { onAlign(null, AlignY.BOTTOM) }
                }
            }
            StripPanel.SIZE -> SliderRow("Text size", layer.textStyle.size, Ranges.textSize) { value ->
                onStyle { it.copy(size = value) }
            }
            StripPanel.PADDING -> SliderRow("Padding", layer.textStyle.padding, Ranges.padding) { value ->
                onStyle { it.copy(padding = value) }
            }
            StripPanel.NONE -> Unit
        }
    }
}

@Composable
private fun AddPanel(
    onAddText: () -> Unit,
    onAddShape: (String) -> Unit,
    onAddSticker: (String) -> Unit,
    onAddPhoto: () -> Unit,
    onTemplate: (Int) -> Unit,
) {
    PanelTitle("Add")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onAddText, modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
        ) { Text("Add text", fontSize = 12.sp, fontWeight = FontWeight.Medium) }
        OutlinedButton(
            onClick = onAddPhoto, enabled = false,
            modifier = Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp),
        ) { Text("Add photo — Coming soon", fontSize = 12.sp, fontWeight = FontWeight.Medium) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = {}, enabled = false,
            modifier = Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp),
        ) { Text("Crop — Coming soon", fontSize = 12.sp, fontWeight = FontWeight.Medium) }
        OutlinedButton(
            onClick = {}, enabled = false,
            modifier = Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp),
        ) { Text("From camera — Coming soon", fontSize = 12.sp, fontWeight = FontWeight.Medium) }
    }
    PanelTitle("Shapes")
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf("rect", "circle", "triangle", "star", "heart", "line").forEach { shape ->
            ChipButton(shape.replaceFirstChar { it.uppercase() }, false) { onAddShape(shape) }
        }
    }
    PanelTitle("Stickers (own emoji set)")
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf("⭐", "🔥", "❤️", "😀", "🎉", "🌿", "⚡", "👑").forEach { sticker ->
            ChipButton(sticker, false) { onAddSticker(sticker) }
        }
    }
    PanelTitle("Templates")
    var selectedTemplate by remember { mutableStateOf(0) }
    val templateNames = listOf("Ready", "Sale", "Nature", "Golden")
    templateNames.chunked(2).forEach { rowNames ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            rowNames.forEach { label ->
                val index = templateNames.indexOf(label)
                Box(
                    Modifier.weight(1f).heightIn(min = 72.dp)
                        .clip(RoundedCornerShape(16.dp)).background(Panel)
                        .border(
                            if (index == selectedTemplate) 2.dp else 1.dp,
                            if (index == selectedTemplate) Accent else Outline,
                            RoundedCornerShape(16.dp),
                        )
                        .clickable { selectedTemplate = index }
                        .padding(16.dp),
                ) {
                    Text(label, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    Button(
        onClick = { onTemplate(selectedTemplate) },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent),
    ) { Text("Use template", fontSize = 12.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun StylePanel(
    layer: Layer?,
    tool: StyleTool,
    onTool: (StyleTool) -> Unit,
    onStyle: ((pixelart.core.TextStyle) -> pixelart.core.TextStyle) -> Unit,
) {
    if (layer == null) {
        Text(
            "Select a text or shape layer first — styling panel tar upor kaj korbe.",
            color = Muted, fontSize = 14.sp,
        )
        return
    }
    if (layer.kind == LayerKind.SHAPE) {
        // Shape fill colour (stored in textStyle.color, rendered by
        // ShapeView) — shapes are not stuck with fixed white.
        SwatchRow("Shape color", layer.textStyle.color) { color ->
            onStyle { it.copy(color = color) }
        }
        Text(
            "Shape-er aro style (3D/stroke) porer phase-e; ekhon fill color change hoy.",
            color = Muted, fontSize = 12.sp,
        )
        return
    }
    if (layer.kind != LayerKind.TEXT) {
        Text(
            "Select a text or shape layer first — styling panel tar upor kaj korbe.",
            color = Muted, fontSize = 14.sp,
        )
        return
    }
    val style = layer.textStyle
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StyleTool.entries.forEach { entry ->
            ChipButton(entry.name.lowercase().replaceFirstChar { it.uppercase() }, tool == entry) {
                onTool(entry)
            }
        }
    }
    when (tool) {
        StyleTool.COLOR -> SwatchRow("Text color", style.color) { color ->
            onStyle { it.copy(color = color) }
        }
        StyleTool.FONT -> {
            PanelTitle("Font")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "system" to "Sans", "serif" to "Serif", "mono" to "Mono",
                    "cursive" to "Cursive", "bundled-1" to "Bundled 1",
                ).forEach { (id, label) ->
                    ChipButton(label, style.fontId == id) { onStyle { it.copy(fontId = id) } }
                }
            }
            Text("Font import APK phase-e; bundled free font set tokhon add hobe.", color = Muted, fontSize = 12.sp)
        }
        StyleTool.STROKE -> {
            SliderRow("Stroke width", style.strokeWidth, Ranges.strokeWidth) { value ->
                onStyle { it.copy(strokeWidth = value) }
            }
            SwatchRow("Stroke color", style.strokeColor) { color ->
                onStyle { it.copy(strokeColor = color) }
            }
        }
        StyleTool.SHADOW -> {
            SwitchRow("Shadow on", style.shadow != null) { on ->
                onStyle { it.copy(shadow = if (on) ShadowStyle() else null) }
            }
            style.shadow?.let { shadow ->
                SliderRow("Direction", shadow.directionDeg, Ranges.shadowDirection) { value ->
                    onStyle { it.copy(shadow = shadow.copy(directionDeg = value)) }
                }
                SliderRow("Distance", shadow.distance, Ranges.shadowDistance) { value ->
                    onStyle { it.copy(shadow = shadow.copy(distance = value)) }
                }
                SliderRow("Blur", shadow.blur, Ranges.shadowBlur) { value ->
                    onStyle { it.copy(shadow = shadow.copy(blur = value)) }
                }
                SliderRow("Intensity", shadow.intensity.toFloat(), 0f..255f) { value ->
                    onStyle { it.copy(shadow = shadow.copy(intensity = value.roundToInt())) }
                }
                SwatchRow("Shadow color", shadow.color) { color ->
                    onStyle { it.copy(shadow = shadow.copy(color = color)) }
                }
            }
        }
        StyleTool.GRADIENT -> {
            SwitchRow("Gradient on", style.gradient.enabled) { on ->
                onStyle { it.copy(gradient = it.gradient.copy(enabled = on)) }
            }
            SliderRow("Angle", style.gradient.angleDeg, Ranges.gradientAngle) { value ->
                onStyle { it.copy(gradient = it.gradient.copy(angleDeg = value)) }
            }
            SwatchRow("Start color", style.gradient.startColor) { color ->
                onStyle { it.copy(gradient = it.gradient.copy(startColor = color, enabled = true)) }
            }
            SwatchRow("End color", style.gradient.endColor) { color ->
                onStyle { it.copy(gradient = it.gradient.copy(endColor = color, enabled = true)) }
            }
        }
        StyleTool.TEXTURE -> {
            PanelTitle("Texture (own generated)")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextureKind.entries.forEach { kind ->
                    ChipButton(kind.name.lowercase().replaceFirstChar { it.uppercase() }, style.texture == kind) {
                        onStyle { it.copy(texture = kind) }
                    }
                }
            }
        }
        StyleTool.CURVE -> {
            SliderRow("Curve", style.curveAmount, Ranges.curveAmount) { value ->
                onStyle { it.copy(curveAmount = value) }
            }
            Text("True path-text curve ekhono na — ekhon bend approximation; declare kora.", color = Muted, fontSize = 12.sp)
        }
        StyleTool.DEPTH3D -> {
            SliderRow("3D depth", style.depth3d.depth, Ranges.depth3d) { value ->
                onStyle { it.copy(depth3d = it.depth3d.copy(depth = value)) }
            }
            SliderRow("3D angle", style.depth3d.angleDeg, Ranges.angle3d) { value ->
                onStyle { it.copy(depth3d = it.depth3d.copy(angleDeg = value)) }
            }
            SwatchRow("3D color", style.depth3d.color) { color ->
                onStyle { it.copy(depth3d = it.depth3d.copy(color = color)) }
            }
        }
        StyleTool.MORE -> {
            SliderRow("Perspective", style.perspectiveDeg, Ranges.perspective) { value ->
                onStyle { it.copy(perspectiveDeg = value) }
            }
            SwitchRow("Reflection", style.reflection) { on -> onStyle { it.copy(reflection = on) } }
            SwitchRow("Emboss", style.emboss) { on -> onStyle { it.copy(emboss = on) } }
            SwitchRow("Neon", style.neon) { on -> onStyle { it.copy(neon = on) } }
            PanelTitle("Mask")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MaskKind.entries.forEach { kind ->
                    ChipButton(kind.name.lowercase().replaceFirstChar { it.uppercase() }, style.mask == kind) {
                        onStyle { it.copy(mask = kind) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundPanel(
    background: Background,
    onBackground: (Background) -> Unit,
    onPhotoBackground: () -> Unit,
) {
    SwatchRow("Background color", background.color) { color ->
        // Colour pick must be visible: gradient off, photo placeholder off.
        onBackground(
            background.copy(
                color = color,
                photoRef = "",
                gradient = background.gradient.copy(enabled = false),
            ),
        )
    }
    SwitchRow("Gradient background", background.gradient.enabled) { on ->
        onBackground(background.copy(gradient = background.gradient.copy(enabled = on)))
    }
    if (background.gradient.enabled) {
        SliderRow("Gradient angle", background.gradient.angleDeg, Ranges.gradientAngle) { value ->
            onBackground(background.copy(gradient = background.gradient.copy(angleDeg = value)))
        }
        SwatchRow("Gradient start", background.gradient.startColor) { color ->
            onBackground(background.copy(gradient = background.gradient.copy(startColor = color)))
        }
        SwatchRow("Gradient end", background.gradient.endColor) { color ->
            onBackground(background.copy(gradient = background.gradient.copy(endColor = color)))
        }
    }
    PanelTitle("Pattern (own generated)")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        BackgroundPattern.entries.forEach { pattern ->
            ChipButton(pattern.name.lowercase().replaceFirstChar { it.uppercase() }, background.pattern == pattern) {
                onBackground(background.copy(pattern = pattern))
            }
        }
    }
    OutlinedButton(
        onClick = onPhotoBackground, enabled = false,
        modifier = Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp),
    ) { Text("Photo background — Coming soon", fontSize = 12.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun LayersPanel(
    document: EditorDocument,
    onSelect: (Long) -> Unit,
    onVisible: (Long, Boolean) -> Unit,
    onReorder: (Long, Int) -> Unit,
    onDelete: (Long) -> Unit,
    onDuplicate: (Long) -> Unit,
    onOpacity: (Long, Float) -> Unit,
    onTransform: (Long, Transform) -> Unit,
) {
    if (document.layers.isEmpty()) {
        Text("No layers. Add tab theke text/shape add koro.", color = Muted, fontSize = 14.sp)
        return
    }
    // Front layer first, like a layer stack list.
    document.layers.asReversed().forEach { layer ->
        val label = when (layer.kind) {
            LayerKind.TEXT -> "Text: ${layer.text}"
            LayerKind.SHAPE -> "Shape: ${layer.assetRef}"
            LayerKind.STICKER -> "Sticker: ${layer.assetRef}"
            LayerKind.PHOTO -> "Photo"
            LayerKind.DRAW -> "Draw: ${layer.drawStrokes.size} strokes"
        }
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (layer.id == document.selectedId) Panel else Surface)
                .border(
                    if (layer.id == document.selectedId) 2.dp else 1.dp,
                    if (layer.id == document.selectedId) Accent else Outline,
                    RoundedCornerShape(16.dp),
                )
                .clickable { onSelect(layer.id) }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(label, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolButton(if (layer.visible) "Hide" else "Show") { onVisible(layer.id, !layer.visible) }
                ToolButton("Up") { onReorder(layer.id, +1) }
                ToolButton("Down") { onReorder(layer.id, -1) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolButton("Copy") { onDuplicate(layer.id) }
                ToolButton("Delete") { onDelete(layer.id) }
            }
            if (layer.id == document.selectedId) {
                SliderRow("Opacity", layer.opacity, Ranges.opacity) { onOpacity(layer.id, it) }
                SliderRow("Rotate", layer.transform.rotationDeg, 0f..360f) {
                    onTransform(layer.id, layer.transform.copy(rotationDeg = it))
                }
                SliderRow("Scale", layer.transform.scale, 0.05f..3f) {
                    onTransform(layer.id, layer.transform.copy(scale = it))
                }
            }
        }
    }
}

@Composable
private fun DrawPanel(
    drawMode: Boolean,
    eraser: Boolean,
    brushColor: Argb,
    brushWidth: Float,
    strokeCount: Int,
    onDrawMode: (Boolean) -> Unit,
    onEraser: (Boolean) -> Unit,
    onBrushColor: (Argb) -> Unit,
    onBrushWidth: (Float) -> Unit,
    onUndoStroke: () -> Unit,
    onClear: () -> Unit,
) {
    SwitchRow("Draw on canvas", drawMode, onDrawMode)
    SwitchRow("Eraser (stroke remove)", eraser, onEraser)
    SliderRow("Brush width", brushWidth, 2f..80f, onBrushWidth)
    SwatchRow("Brush color", brushColor, onBrushColor)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ToolButton("Undo stroke", enabled = strokeCount > 0, onClick = onUndoStroke)
        ToolButton("Clear drawing", enabled = strokeCount > 0, onClick = onClear)
    }
    Text(
        if (drawMode) "Canvas-e finger drag kore ako." else "Draw on kore canvas-e ako.",
        color = Muted, fontSize = 12.sp,
    )
}

@Composable
private fun PanelTitle(text: String) {
    Text(text, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun ToolButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
    ) { Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun ChipButton(text: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Accent else Panel,
            contentColor = if (selected) OnAccent else Ink,
        ),
    ) { Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/**
 * Slider with +/- steppers (beb's rule: easy to hit exact values).
 * One commit per gesture: dragging updates only the local draft (and
 * its value label); [onChange] fires once on release, so a drag is a
 * single undo step instead of flooding history (Anya major 3, PR #29).
 * Steppers commit immediately, one step per tap.
 */
@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val step = (range.endInclusive - range.start) / 20f
    // Draft resets whenever the committed value changes (release,
    // stepper, undo, layer switch); during a drag value is unchanged,
    // so the draft survives the gesture.
    var draft by remember(label, value) { mutableStateOf(value) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(if (range.endInclusive - range.start <= 3f) "%.2f".format(draft) else draft.roundToInt().toString(), color = Muted, fontSize = 13.sp)
            Spacer(Modifier.width(8.dp))
            ToolButton("-") { onChange((value - step).coerceIn(range)) }
            Spacer(Modifier.width(6.dp))
            ToolButton("+") { onChange((value + step).coerceIn(range)) }
        }
        Slider(
            value = draft.coerceIn(range),
            onValueChange = { draft = it },
            onValueChangeFinished = { if (draft != value) onChange(draft.coerceIn(range)) },
            valueRange = range,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                .semantics { contentDescription = label },
        )
    }
}

@Composable
private fun SwatchRow(label: String, selected: Argb, onPick: (Argb) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PanelTitle(label)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Palette.forEach { color ->
                Box(
                    Modifier.size(48.dp)
                        .clip(CircleShape)
                        .background(color.toColor())
                        .border(
                            if (color == selected) 3.dp else 1.dp,
                            if (color == selected) Accent else Muted,
                            CircleShape,
                        )
                        .clickable { onPick(color) }
                        .semantics {
                            contentDescription = "$label ${color.toString(16)}"
                        },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditorScreenPreview() {
    EditorScreen()
}
