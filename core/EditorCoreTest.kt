package pixelart.core

/**
 * Plain-assert test main for EditorCore (no test framework dependency).
 * Run: kotlinc EditorCore.kt EditorCoreTest.kt -include-runtime -d test.jar
 *      java -jar test.jar
 * Exits non-zero on the first failed check.
 */
private var checks = 0
private fun check(name: String, cond: Boolean) {
    checks++
    if (!cond) throw AssertionError("FAILED: $name")
    println("ok $checks - $name")
}

fun main() {
    var doc = EditorDocument()
    check("empty doc, nothing selected", doc.layers.isEmpty() && doc.selected() == null)
    check("default background is muted dark-grey anchor", doc.background.color == 0xFF202124L)

    doc = doc.addLayer(LayerKind.TEXT, text = "Hello")
    val textId = doc.selectedId!!
    doc = doc.addLayer(LayerKind.SHAPE, assetRef = "star")
    val shapeId = doc.selectedId!!
    check("add layers selects newest, front last", doc.layers.map { it.id } == listOf(textId, shapeId))

    // z-order controls
    doc = doc.bringToFront(textId)
    check("to front", doc.layers.last().id == textId)
    doc = doc.sendToBack(textId)
    check("to back", doc.layers.first().id == textId)

    // copy control: duplicate is offset and independent
    doc = doc.duplicateLayer(textId)
    val copyId = doc.selectedId!!
    check("duplicate new id + offset", copyId != textId &&
        doc.selected()!!.transform.x == doc.layers.first { it.id == textId }.transform.x + 24f)
    doc = doc.setText(copyId, "Copy")
    check("duplicate edit does not touch original",
        doc.layers.first { it.id == textId }.text == "Hello")

    // transform controls
    doc = doc.moveLayer(textId, 10f, -5f).rotateLayer(textId, 370f).scaleLayer(textId, 2f)
    val t = doc.layers.first { it.id == textId }.transform
    check("move/rotate wraps/scale", t.x == 10f && t.y == -5f && t.rotationDeg == 10f && t.scale == 2f)
    val clamped = Transform().scaled(1000f)
    check("scale clamps to range", clamped.scale == Ranges.scale.endInclusive)

    // text style panels: every checklist control round-trips
    val style = TextStyle(
        color = 0xFFFFCC00, fontId = "bundled-1", size = 72f, padding = 12f,
        strokeWidth = 4f, strokeColor = 0xFF000000,
        shadow = ShadowStyle(directionDeg = 90f, distance = 20f, blur = 10f, intensity = 200),
        gradient = GradientStyle(enabled = true, angleDeg = 45f),
        texture = TextureKind.GOLD, curveAmount = -30f,
        depth3d = Depth3dStyle(depth = 12f, angleDeg = 20f),
        perspectiveDeg = 15f, reflection = true, mask = MaskKind.CIRCLE,
        emboss = true, neon = true,
    )
    doc = doc.setTextStyle(textId, style)
    check("text style round-trips", doc.layers.first { it.id == textId }.textStyle == style)

    // out-of-range panel values are rejected, never silently stored
    check("stroke range enforced", runCatching { TextStyle(strokeWidth = 31f) }.isFailure)
    check("shadow direction range enforced", runCatching { ShadowStyle(directionDeg = 361f) }.isFailure)
    check("curve range enforced", runCatching { TextStyle(curveAmount = 61f) }.isFailure)
    check("3d depth range enforced", runCatching { Depth3dStyle(depth = 31f) }.isFailure)
    check("perspective range enforced", runCatching { TextStyle(perspectiveDeg = 61f) }.isFailure &&
        TextStyle(perspectiveDeg = -60f).perspectiveDeg == -60f)
    check("negative rotation normalizes", Transform().rotated(-10f).rotationDeg == 350f &&
        Transform(rotationDeg = 350f).rotated(20f).rotationDeg == 10f)

    // delete + undo/redo across ops
    val beforeDelete = doc
    doc = doc.deleteLayer(shapeId)
    check("delete removes layer", doc.layers.none { it.id == shapeId })
    doc = doc.undo()
    check("undo restores deleted layer", doc.layers.any { it.id == shapeId })
    doc = doc.redo()
    check("redo re-deletes", doc.layers.none { it.id == shapeId })
    check("undo stack depth sane", beforeDelete.canUndo && !EditorDocument().canUndo)
    var fresh = EditorDocument().addLayer(LayerKind.TEXT, text = "x")
    fresh = fresh.undo()
    check("undo to empty, redo available", fresh.layers.isEmpty() && fresh.canRedo)
    check("new op clears redo", !fresh.addLayer(LayerKind.SHAPE).canRedo)

    // phase 3 UI ops: absolute transform, opacity clamp, reorder, align
    var ui = EditorDocument().addLayer(LayerKind.TEXT, text = "a")
    val aId = ui.selectedId!!
    ui = ui.addLayer(LayerKind.SHAPE, assetRef = "star")
    val bId = ui.selectedId!!
    ui = ui.setTransform(aId, Transform(x = 100f, y = 200f)).setOpacity(aId, 2f)
    check("setTransform + opacity clamps", ui.layers.first { it.id == aId }.let {
        it.transform.x == 100f && it.transform.y == 200f && it.opacity == 1f })
    ui = ui.reorderLayer(aId, +1)
    check("reorder toward front", ui.layers.last().id == aId)
    ui = ui.reorderLayer(aId, +1)
    check("reorder at front is no-op step", ui.layers.last().id == aId)
    // align uses the layer box (200x100), not just its top-left corner:
    // centre/middle centre the layer, right/bottom stay inside the canvas
    ui = ui.alignLayer(bId, AlignX.CENTER, AlignY.MIDDLE, layerWidth = 200f, layerHeight = 100f)
    check("align centre/middle centres the layer box", ui.layers.first { it.id == bId }.transform.let {
        it.x == 440f && it.y == 490f })
    ui = ui.alignLayer(bId, AlignX.RIGHT, AlignY.BOTTOM, layerWidth = 200f, layerHeight = 100f)
    check("align right/bottom keeps layer inside canvas", ui.layers.first { it.id == bId }.transform.let {
        it.x == 880f && it.y == 980f })
    ui = ui.alignLayer(bId, AlignX.LEFT, AlignY.TOP, layerWidth = 200f, layerHeight = 100f)
    check("align left/top", ui.layers.first { it.id == bId }.transform.let {
        it.x == 0f && it.y == 0f })

    ui = ui.setBackground(Background(pattern = BackgroundPattern.DOTS))
    check("background pattern round-trips", ui.background.pattern == BackgroundPattern.DOTS)

    // blank text never creates / leaves an invisible layer
    check("blank text add is no-op", EditorDocument().addLayer(LayerKind.TEXT, text = "  ").layers.isEmpty())
    check("blank setText is no-op", ui.setText(aId, "").layers.first { it.id == aId }.text == "a")

    // draw strokes live in the document (DRAW layer): undo/redo/erase/clear
    var draw = EditorDocument().addLayer(LayerKind.TEXT, text = "base")
    val baseId = draw.selectedId!!
    val stroke1 = DrawStroke(listOf(StrokePoint(10f, 10f), StrokePoint(50f, 50f)), color = 0xFFFFCC00, width = 12f)
    val stroke2 = DrawStroke(listOf(StrokePoint(500f, 500f), StrokePoint(560f, 540f)))
    draw = draw.addDrawStroke(stroke1)
    check("stroke stored in document, selection preserved",
        draw.drawStrokes == listOf(stroke1) && draw.selectedId == baseId &&
            draw.layers.any { it.kind == LayerKind.DRAW })
    draw = draw.addDrawStroke(stroke2)
    check("second stroke appends to same draw layer",
        draw.drawStrokes.size == 2 && draw.layers.count { it.kind == LayerKind.DRAW } == 1)
    draw = draw.undo()
    check("top-bar undo removes last stroke", draw.drawStrokes == listOf(stroke1))
    draw = draw.redo()
    check("redo restores stroke", draw.drawStrokes.size == 2)
    draw = draw.eraseDrawAt(30f, 30f, radius = 48f)
    check("eraser removes only the stroke it touches", draw.drawStrokes == listOf(stroke2))
    check("eraser on empty area is no-op", draw.eraseDrawAt(0f, 1000f, radius = 10f) == draw)
    draw = draw.removeLastDrawStroke()
    check("undo-stroke removes last stroke and empty draw layer",
        draw.drawStrokes.isEmpty() && draw.layers.none { it.kind == LayerKind.DRAW })
    draw = draw.addDrawStroke(stroke1).clearDrawStrokes()
    check("clear drawing is one undoable step",
        draw.drawStrokes.isEmpty() && draw.undo().drawStrokes == listOf(stroke1))
    check("degenerate stroke rejected",
        runCatching { DrawStroke(listOf(StrokePoint(1f, 1f))) }.isFailure)

    // ready/template history: opened design cannot be undone away,
    // template switch is one undoable step back to the previous design
    var built = EditorDocument().addLayer(LayerKind.TEXT, text = "ready")
    built = built.setTransform(built.selectedId!!, Transform(x = 100f, y = 100f))
    check("built doc has history before clear", built.canUndo)
    val ready = built.clearedHistory()
    check("cleared history: undo does not break the opened design",
        !ready.canUndo && ready.undo() == ready && ready.layers.size == 1)
    val previous = ready.addDrawStroke(stroke1)
    val templated = previous.replaceWith(built)
    check("template switch drops template build history, keeps design",
        templated.layers.none { it.kind == LayerKind.DRAW } && templated.canUndo)
    check("undo after template switch restores previous design incl. strokes",
        templated.undo().drawStrokes == listOf(stroke1))
    check("redo re-applies template", templated.undo().redo().drawStrokes.isEmpty())

    // unknown ids are no-ops, not crashes
    check("unknown id no-op", doc.deleteLayer(9999L) == doc && doc.select(9999L).selectedId == doc.selectedId)

    // targeted fix (Rem #18 7865256809): eraser splits, never wipes;
    // live drag move closes as one undo step
    val longStroke = DrawStroke(
        (0..10).map { StrokePoint(it * 100f, 500f) }, color = 0xFFB3271E, width = 12f,
    )
    var splitDoc = EditorDocument().addDrawStroke(longStroke)
    splitDoc = splitDoc.eraseDrawAt(500f, 500f, radius = 60f)
    check("eraser splits stroke, both sides survive",
        splitDoc.drawStrokes.size == 2 &&
            splitDoc.drawStrokes.all { stroke -> stroke.points.none { it.x == 500f } } &&
            splitDoc.drawStrokes.sumOf { it.points.size } == 10)
    check("eraser split is one undoable step",
        splitDoc.undo().drawStrokes == listOf(longStroke))
    var moveDoc = EditorDocument().addLayer(LayerKind.SHAPE, assetRef = "heart",
        transform = Transform(x = 540f, y = 540f)).clearedHistory()
    val moveId = moveDoc.selectedId!!
    val beforeDrag = moveDoc
    repeat(20) { moveDoc = moveDoc.moveLayerLive(moveId, 5f, -2f) }
    check("live move adds no undo steps", !moveDoc.canUndo &&
        moveDoc.selected()!!.transform.x == 640f)
    moveDoc = moveDoc.withUndoSnapshot(beforeDrag)
    check("drag closes as one undo step back to start",
        moveDoc.canUndo && moveDoc.undo().selected()!!.transform.x == 540f &&
            moveDoc.undo().redo().selected()!!.transform.x == 640f)

    println("ALL $checks CHECKS PASSED")
}
