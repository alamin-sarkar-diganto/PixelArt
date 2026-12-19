package pixelart.core

/**
 * PixelArt — editor core model (issue #24 phase 2, #28 phase 3).
 *
 * Pure Kotlin, no Android/UI dependency: this is the document model the
 * per-control checklist (../CONTROL_CHECKLIST.md) acts on. The UI phase
 * (muted dark-grey anchor approved by Rem) renders this state; every
 * control mutates it through [EditorDocument] so undo/redo covers all
 * tools uniformly. Clean-room: own code, no base-app code or assets.
 *
 * Control ranges live in [Ranges] as the single source of truth;
 * out-of-range values are rejected on construction (require), so a bad
 * panel value can never reach the renderer. Only continuous gestures
 * clamp instead of rejecting, so they never crash mid-gesture: scale
 * (pinch / corner drag) and opacity (slider, [EditorDocument.setOpacity]).
 */

object Ranges {
    val strokeWidth = 0f..30f
    val shadowDirection = 0f..360f
    val shadowDistance = 0f..60f
    val shadowBlur = 0f..60f
    val shadowIntensity = 0..255
    val gradientAngle = 0f..360f
    val curveAmount = -60f..60f
    val depth3d = 0f..30f
    val angle3d = -60f..60f
    val textSize = 8f..400f
    val padding = 0f..100f
    val opacity = 0f..1f
    val scale = 0.05f..20f
    /** Own choice (base range inventory-only): perspective skew, degrees. */
    val perspective = -60f..60f
}

private fun Float.clamp(r: ClosedFloatingPointRange<Float>) = coerceIn(r.start, r.endInclusive)

/** ARGB color packed in a Long so the core stays platform-free. */
typealias Argb = Long

data class Transform(
    val x: Float = 0f,
    val y: Float = 0f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
) {
    init { require(scale in Ranges.scale) { "scale $scale outside ${Ranges.scale}" } }
    fun moved(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    fun rotated(deltaDeg: Float) = copy(rotationDeg = ((rotationDeg + deltaDeg) % 360f + 360f) % 360f)
    fun scaled(factor: Float) = copy(scale = (scale * factor).clamp(Ranges.scale))
}

enum class TextureKind { NONE, GOLD, DOTS, STRIPES }
enum class MaskKind { NONE, CIRCLE, ROUNDED }

data class ShadowStyle(
    val directionDeg: Float = 45f,
    val distance: Float = 8f,
    val blur: Float = 8f,
    val intensity: Int = 160,
    val color: Argb = 0xFF000000,
) {
    init {
        require(directionDeg in Ranges.shadowDirection)
        require(distance in Ranges.shadowDistance)
        require(blur in Ranges.shadowBlur)
        require(intensity in Ranges.shadowIntensity)
    }
}

data class GradientStyle(
    val enabled: Boolean = false,
    val angleDeg: Float = 90f,
    val startColor: Argb = 0xFFFFFFFF,
    val endColor: Argb = 0xFF888888,
) {
    init { require(angleDeg in Ranges.gradientAngle) }
}

data class Depth3dStyle(
    val depth: Float = 0f,
    val angleDeg: Float = 0f,
    val color: Argb = 0xFF444444,
) {
    init {
        require(depth in Ranges.depth3d)
        require(angleDeg in Ranges.angle3d)
    }
}

/** Every text-styling panel from the checklist, one field per control. */
data class TextStyle(
    val color: Argb = 0xFFFFFFFF,
    val fontId: String = "system",
    val size: Float = 48f,
    val padding: Float = 0f,
    val strokeWidth: Float = 0f,
    val strokeColor: Argb = 0xFF000000,
    val shadow: ShadowStyle? = null,
    val gradient: GradientStyle = GradientStyle(),
    val texture: TextureKind = TextureKind.NONE,
    val curveAmount: Float = 0f,
    val depth3d: Depth3dStyle = Depth3dStyle(),
    val perspectiveDeg: Float = 0f,
    val reflection: Boolean = false,
    val mask: MaskKind = MaskKind.NONE,
    val emboss: Boolean = false,
    val neon: Boolean = false,
) {
    init {
        require(size in Ranges.textSize)
        require(padding in Ranges.padding)
        require(strokeWidth in Ranges.strokeWidth)
        require(curveAmount in Ranges.curveAmount)
        require(perspectiveDeg in Ranges.perspective)
    }
}

enum class AlignX { LEFT, CENTER, RIGHT }
enum class AlignY { TOP, MIDDLE, BOTTOM }

enum class LayerKind { TEXT, SHAPE, STICKER, PHOTO, DRAW }

/** One freehand point in canvas coordinates (0..canvasSize). */
data class StrokePoint(val x: Float, val y: Float)

/**
 * One freehand draw stroke, stored inside a DRAW [Layer] so it is part of
 * the document: undo/redo, export and template-switch undo all cover it
 * (Anya rework finding 1 on PR #29 — strokes must not live in UI state).
 */
data class DrawStroke(
    val points: List<StrokePoint>,
    val color: Argb = 0xFFFFFFFF,
    val width: Float = 16f,
) {
    init {
        require(points.size >= 2) { "a stroke needs at least 2 points" }
        require(width > 0f) { "stroke width must be positive" }
    }
}

data class Layer(
    val id: Long,
    val kind: LayerKind,
    val transform: Transform = Transform(),
    val opacity: Float = 1f,
    val visible: Boolean = true,
    val text: String = "",
    val textStyle: TextStyle = TextStyle(),
    /** Shape name, sticker id, or photo uri. */
    val assetRef: String = "",
    /** Freehand strokes; only meaningful for [LayerKind.DRAW] layers. */
    val drawStrokes: List<DrawStroke> = emptyList(),
) {
    init { require(opacity in Ranges.opacity) }
}

enum class BackgroundPattern { NONE, DOTS, STRIPES, GRID }

data class Background(
    val color: Argb = 0xFF202124, // muted dark-grey anchor (Rem-approved)
    val gradient: GradientStyle = GradientStyle(),
    val photoRef: String = "",
    val pattern: BackgroundPattern = BackgroundPattern.NONE,
)

/**
 * Immutable document + undo/redo. Each mutating op returns a new
 * [EditorDocument] with the previous state pushed onto the undo stack,
 * so the UI can hold one value and history can never desync.
 */
data class EditorDocument(
    val canvasSize: Int = 1080,
    val background: Background = Background(),
    val layers: List<Layer> = emptyList(), // index 0 = back, last = front
    val selectedId: Long? = null,
    private val undoStack: List<EditorDocument> = emptyList(),
    private val redoStack: List<EditorDocument> = emptyList(),
    private val nextId: Long = 1L,
) {
    private fun snapshot() = copy(undoStack = emptyList(), redoStack = emptyList())
    private fun commit(next: EditorDocument): EditorDocument =
        next.copy(undoStack = undoStack + snapshot(), redoStack = emptyList(), nextId = next.nextId)

    val canUndo get() = undoStack.isNotEmpty()
    val canRedo get() = redoStack.isNotEmpty()
    fun selected(): Layer? = layers.firstOrNull { it.id == selectedId }

    /**
     * Same document with empty history. Ready designs and templates are
     * built through committing ops, but the user must not be able to undo
     * the design they just opened (Anya rework finding 3 on PR #29).
     */
    fun clearedHistory(): EditorDocument =
        copy(undoStack = emptyList(), redoStack = emptyList())

    /**
     * Replace this document with [next] (template switch) as ONE undoable
     * step: undo brings the previous design back, draw strokes included.
     * [next]'s own build history is discarded.
     */
    fun replaceWith(next: EditorDocument): EditorDocument =
        next.clearedHistory().copy(
            undoStack = undoStack + snapshot(),
            redoStack = emptyList(),
            nextId = maxOf(nextId, next.nextId),
        )

    fun undo(): EditorDocument {
        val prev = undoStack.lastOrNull() ?: return this
        return prev.copy(
            undoStack = undoStack.dropLast(1),
            redoStack = redoStack + snapshot(),
            nextId = nextId,
        )
    }

    fun redo(): EditorDocument {
        val next = redoStack.lastOrNull() ?: return this
        return next.copy(
            undoStack = undoStack + snapshot(),
            redoStack = redoStack.dropLast(1),
            nextId = nextId,
        )
    }

    fun addLayer(
        kind: LayerKind,
        text: String = "",
        assetRef: String = "",
        transform: Transform = Transform(),
        textStyle: TextStyle = TextStyle(),
    ): EditorDocument {
        // Blank text would be an invisible layer (Anya minor 7 on PR #29).
        if (kind == LayerKind.TEXT && text.isBlank()) return this
        val layer = Layer(
            id = nextId, kind = kind, text = text, assetRef = assetRef,
            transform = transform, textStyle = textStyle,
        )
        return commit(copy(layers = layers + layer, selectedId = layer.id, nextId = nextId + 1))
    }

    /** All draw strokes in the document, back layer first. */
    val drawStrokes: List<DrawStroke>
        get() = layers.filter { it.kind == LayerKind.DRAW }.flatMap { it.drawStrokes }

    /**
     * Append one finished stroke to the top DRAW layer (creating it if
     * needed) as one undoable step. Selection is preserved so drawing
     * does not steal the layer the user was styling.
     */
    fun addDrawStroke(stroke: DrawStroke): EditorDocument {
        val drawLayer = layers.lastOrNull { it.kind == LayerKind.DRAW }
        return if (drawLayer == null) {
            val layer = Layer(id = nextId, kind = LayerKind.DRAW, drawStrokes = listOf(stroke))
            commit(copy(layers = layers + layer, nextId = nextId + 1))
        } else {
            commit(copy(layers = layers.map {
                if (it.id == drawLayer.id) it.copy(drawStrokes = it.drawStrokes + stroke) else it
            }))
        }
    }

    /** Remove the most recent stroke (Draw panel "Undo stroke"), undoable. */
    fun removeLastDrawStroke(): EditorDocument {
        val drawLayer = layers.lastOrNull { it.kind == LayerKind.DRAW && it.drawStrokes.isNotEmpty() }
            ?: return this
        val remaining = drawLayer.drawStrokes.dropLast(1)
        return commit(copy(
            layers = if (remaining.isEmpty()) {
                layers.filterNot { it.id == drawLayer.id }
            } else {
                layers.map { if (it.id == drawLayer.id) it.copy(drawStrokes = remaining) else it }
            },
            selectedId = if (remaining.isEmpty() && selectedId == drawLayer.id) null else selectedId,
        ))
    }

    /**
     * Eraser: remove only the points within [radius] of (x, y), splitting
     * a stroke into its surviving segments. Deleting the whole stroke for
     * one touched point wiped the drawing (beb bug list, Rem #18
     * 7865256809). Segments shorter than 2 points are dropped.
     */
    fun eraseDrawAt(x: Float, y: Float, radius: Float): EditorDocument {
        fun near(point: StrokePoint): Boolean {
            val dx = point.x - x
            val dy = point.y - y
            return dx * dx + dy * dy < radius * radius
        }
        if (drawStrokes.none { stroke -> stroke.points.any(::near) }) return this
        fun split(stroke: DrawStroke): List<DrawStroke> {
            val segments = mutableListOf<DrawStroke>()
            var current = mutableListOf<StrokePoint>()
            fun flush() {
                if (current.size >= 2) segments += stroke.copy(points = current)
                current = mutableListOf()
            }
            stroke.points.forEach { point -> if (near(point)) flush() else current += point }
            flush()
            return segments
        }
        val nextLayers = layers.mapNotNull { layer ->
            if (layer.kind != LayerKind.DRAW) {
                layer
            } else {
                val kept = layer.drawStrokes.flatMap(::split)
                if (kept.isEmpty()) null else layer.copy(drawStrokes = kept)
            }
        }
        return commit(copy(
            layers = nextLayers,
            selectedId = if (nextLayers.none { it.id == selectedId }) null else selectedId,
        ))
    }

    /** Live drag move: same layer move without pushing an undo step. */
    fun moveLayerLive(id: Long, dx: Float, dy: Float): EditorDocument =
        if (layers.none { it.id == id }) this
        else copy(layers = layers.map {
            if (it.id == id) it.copy(transform = it.transform.moved(dx, dy)) else it
        })

    /**
     * Close a live gesture (drag move) as ONE undo step back to
     * [previous], instead of one undo step per drag event.
     */
    fun withUndoSnapshot(previous: EditorDocument): EditorDocument =
        copy(undoStack = previous.undoStack + previous.snapshot(), redoStack = emptyList())

    /** Clear all drawing (Draw panel), as one undoable step. */
    fun clearDrawStrokes(): EditorDocument {
        if (layers.none { it.kind == LayerKind.DRAW }) return this
        val nextLayers = layers.filterNot { it.kind == LayerKind.DRAW }
        return commit(copy(
            layers = nextLayers,
            selectedId = if (nextLayers.none { it.id == selectedId }) null else selectedId,
        ))
    }

    fun select(id: Long?): EditorDocument =
        if (id == null || layers.any { it.id == id }) copy(selectedId = id) else this

    private fun updateLayer(id: Long, change: (Layer) -> Layer): EditorDocument {
        if (layers.none { it.id == id }) return this
        return commit(copy(layers = layers.map { if (it.id == id) change(it) else it }))
    }

    fun deleteLayer(id: Long): EditorDocument {
        if (layers.none { it.id == id }) return this
        return commit(copy(
            layers = layers.filterNot { it.id == id },
            selectedId = if (selectedId == id) null else selectedId,
        ))
    }

    /** Copy control: duplicate offset from the original, independently editable. */
    fun duplicateLayer(id: Long): EditorDocument {
        val src = layers.firstOrNull { it.id == id } ?: return this
        val copyLayer = src.copy(
            id = nextId,
            transform = src.transform.moved(24f, 24f),
        )
        return commit(copy(layers = layers + copyLayer, selectedId = copyLayer.id, nextId = nextId + 1))
    }

    fun bringToFront(id: Long): EditorDocument {
        val layer = layers.firstOrNull { it.id == id } ?: return this
        if (layers.last().id == id) return this
        return commit(copy(layers = layers.filterNot { it.id == id } + layer))
    }

    fun sendToBack(id: Long): EditorDocument {
        val layer = layers.firstOrNull { it.id == id } ?: return this
        if (layers.first().id == id) return this
        return commit(copy(layers = listOf(layer) + layers.filterNot { it.id == id }))
    }

    fun moveLayer(id: Long, dx: Float, dy: Float) =
        updateLayer(id) { it.copy(transform = it.transform.moved(dx, dy)) }

    fun rotateLayer(id: Long, deltaDeg: Float) =
        updateLayer(id) { it.copy(transform = it.transform.rotated(deltaDeg)) }

    fun scaleLayer(id: Long, factor: Float) =
        updateLayer(id) { it.copy(transform = it.transform.scaled(factor)) }

    /** Blank text is a no-op: it would leave an invisible layer. */
    fun setText(id: Long, text: String): EditorDocument =
        if (text.isBlank()) this else updateLayer(id) { it.copy(text = text) }

    fun setTextStyle(id: Long, style: TextStyle) = updateLayer(id) { it.copy(textStyle = style) }

    fun setVisible(id: Long, visible: Boolean) = updateLayer(id) { it.copy(visible = visible) }

    fun setTransform(id: Long, transform: Transform) =
        updateLayer(id) { it.copy(transform = transform) }

    fun setOpacity(id: Long, opacity: Float) =
        updateLayer(id) { it.copy(opacity = opacity.coerceIn(Ranges.opacity)) }

    /** Move one step in z-order: delta +1 = toward front, -1 = toward back. */
    fun reorderLayer(id: Long, delta: Int): EditorDocument {
        val from = layers.indexOfFirst { it.id == id }
        if (from < 0) return this
        val to = (from + delta).coerceIn(0, layers.lastIndex)
        if (to == from) return this
        val next = layers.toMutableList()
        next.add(to, next.removeAt(from))
        return commit(copy(layers = next))
    }

    /**
     * Relative-position control: align the layer box to the canvas
     * left/centre/right, top/middle/bottom. [layerWidth]/[layerHeight]
     * are the layer's rendered size in canvas units (transform x/y is
     * the top-left corner), so RIGHT/BOTTOM keep the layer fully inside
     * the canvas and CENTER/MIDDLE centre the layer, not its corner
     * (Anya rework finding 2 on PR #29).
     */
    fun alignLayer(
        id: Long,
        horizontal: AlignX?,
        vertical: AlignY?,
        layerWidth: Float,
        layerHeight: Float,
    ): EditorDocument {
        require(layerWidth >= 0f && layerHeight >= 0f) { "layer size must not be negative" }
        return updateLayer(id) { layer ->
            val x = when (horizontal) {
                AlignX.LEFT -> 0f
                AlignX.CENTER -> (canvasSize - layerWidth) / 2f
                AlignX.RIGHT -> canvasSize - layerWidth
                null -> layer.transform.x
            }
            val y = when (vertical) {
                AlignY.TOP -> 0f
                AlignY.MIDDLE -> (canvasSize - layerHeight) / 2f
                AlignY.BOTTOM -> canvasSize - layerHeight
                null -> layer.transform.y
            }
            layer.copy(transform = layer.transform.copy(x = x, y = y))
        }
    }

    fun setBackground(bg: Background): EditorDocument = commit(copy(background = bg))
}
