package pixelart.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pixelart.core.Argb
import pixelart.core.Background
import pixelart.core.DrawStroke
import pixelart.core.StrokePoint
import pixelart.core.EditorDocument
import pixelart.core.LayerKind
import pixelart.core.TextStyle
import pixelart.core.Transform

/**
 * PixelArt — Locked UI shell (beb approved 9/10, Rem #18 comments
 * 7859105148 / 7859118256 / 7859128379).
 *
 * 11 screens, design change na: 01 Splash, 02 Home (My Studio),
 * 03 Templates, 04 Editor, 05 Text, 06 Pixel Font, 07 Add Image,
 * 08 Shapes, 09 Draw, 10 Layers, 11 Export — plus Settings with
 * Appearance: light 3 (Cream Red / Sage Green / Rose Peach) +
 * dark 3 (Charcoal Amber / Midnight Blue / Mono Black) + System.
 *
 * Default theme is Cream Red: warm cream, charcoal ink, deep red,
 * soft peach, white cards, rounded corners, 8pt spacing. Every
 * screen edits the same hoisted [EditorDocument] as the editor, so
 * Apply/Add/Done buttons change the real design — no blank buttons.
 * Declared gaps stay honest in the status line: gallery bitmap load
 * and export file write are still Coming soon (phase gap, unchanged).
 */

data class AppPalette(
    val bg: Color,
    val surface: Color,
    val panel: Color,
    val ink: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    val outline: Color,
    val dark: Boolean,
)

enum class ThemeOption(val label: String, val group: String, val palette: AppPalette?) {
    SYSTEM("System", "System", null),
    CREAM_RED(
        "Cream Red", "Light 1",
        AppPalette(Color(0xFFF7EFE3), Color(0xFFFFFAF2), Color(0xFFFBE3D3), Color(0xFF2B211C), Color(0xFF7A6A61), Color(0xFFB3271E), Color(0xFFFFFFFF), Color(0xFFE5D5C3), false),
    ),
    SAGE_GREEN(
        "Sage Green", "Light 2",
        AppPalette(Color(0xFFF0F3EC), Color(0xFFFAFBF7), Color(0xFFDCE8D8), Color(0xFF22301F), Color(0xFF64705E), Color(0xFF3E6B4F), Color(0xFFFFFFFF), Color(0xFFD3DCCB), false),
    ),
    ROSE_PEACH(
        "Rose Peach", "Light 3",
        AppPalette(Color(0xFFFDF0EC), Color(0xFFFFF9F6), Color(0xFFFADCD2), Color(0xFF3A2320), Color(0xFF7D5F58), Color(0xFFB84A52), Color(0xFFFFFFFF), Color(0xFFF0D5CC), false),
    ),
    CHARCOAL_AMBER(
        "Charcoal Amber", "Dark 1",
        AppPalette(Color(0xFF17181A), Color(0xFF202124), Color(0xFF2A2C2F), Color(0xFFF2F3F5), Color(0xFFB8C0CC), Color(0xFFF2B544), Color(0xFF1A1405), Color(0xFF3A3D42), true),
    ),
    MIDNIGHT_BLUE(
        "Midnight Blue", "Dark 2",
        AppPalette(Color(0xFF0B1B33), Color(0xFF10263F), Color(0xFF17304F), Color(0xFFEAF2FF), Color(0xFFA9BED8), Color(0xFF2E6BDE), Color(0xFFFFFFFF), Color(0xFF27486B), true),
    ),
    MONO_BLACK(
        "Mono Black", "Dark 3",
        AppPalette(Color(0xFF000000), Color(0xFF111111), Color(0xFF1C1C1C), Color(0xFFFFFFFF), Color(0xFFBDBDBD), Color(0xFFFFFFFF), Color(0xFF000000), Color(0xFF333333), true),
    ),
}

private enum class Screen(val title: String) {
    SPLASH("Splash"), HOME("My Studio"), TEMPLATES("Templates"),
    EDITOR("Untitled_01"), TEXT("Text"), FONT("Pixel Font"),
    IMAGE("Add Image"), SHAPES("Shapes"), DRAW("Draw"),
    LAYERS("Layers"), EXPORT("Export"), SETTINGS("Settings"),
    PROJECTS("Projects"),
}

private val Swatches: List<Argb> = listOf(
    0xFFB3271E, 0xFF2B211C, 0xFF7A6A61, 0xFFF2B183, 0xFFFF8A3D,
    0xFF3E9B4F, 0xFF2E7FC2, 0xFFFFCC00, 0xFFFFFFFF,
)

@Composable
fun PixelArtApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("pixelart", Context.MODE_PRIVATE) }
    var themeOption by remember {
        mutableStateOf(
            runCatching { ThemeOption.valueOf(prefs.getString("theme", null) ?: "CREAM_RED") }
                .getOrDefault(ThemeOption.CREAM_RED),
        )
    }
    val systemDark = isSystemInDarkTheme()
    val palette = themeOption.palette
        ?: if (systemDark) ThemeOption.CHARCOAL_AMBER.palette!! else ThemeOption.CREAM_RED.palette!!

    // Retheme the editor panels with the same palette (live switch).
    LaunchedEffect(palette) {
        applyEditorPalette(
            palette.bg, palette.surface, palette.panel, palette.ink, palette.muted,
            palette.primary, palette.onPrimary, palette.outline, palette.dark,
        )
    }

    val documentState = remember { mutableStateOf(readyDocument()) }
    var document by documentState
    var screen by remember { mutableStateOf(Screen.SPLASH) }
    var status by remember { mutableStateOf("") }

    // Tool-screen working state (applied to the shared document).
    var textContent by remember { mutableStateOf("HELLO!") }
    var textColor by remember { mutableStateOf<Argb>(0xFFB3271E) }
    var textSize by remember { mutableStateOf(24f) }
    var textAlign by remember { mutableStateOf(1) }
    var fontId by remember { mutableStateOf("press-start") }
    var shape by remember { mutableStateOf("heart") }
    var shapeFilled by remember { mutableStateOf(true) }
    var strokeWidth by remember { mutableStateOf(2f) }
    var brushSize by remember { mutableStateOf(2f) }
    var brushColor by remember { mutableStateOf<Argb>(0xFFB3271E) }
    var brushOpacity by remember { mutableStateOf(1f) }
    var exportFormat by remember { mutableStateOf("PNG") }
    var exportScale by remember { mutableStateOf(4) }
    var exportTransparent by remember { mutableStateOf(true) }
    var exportGrid by remember { mutableStateOf(false) }
    var exportName by remember { mutableStateOf("Untitled_01") }
    var importScale by remember { mutableStateOf(true) }
    var importAspect by remember { mutableStateOf(true) }
    var templateQuery by remember { mutableStateOf("") }
    var templateCategory by remember { mutableStateOf("All") }
    var fontQuery by remember { mutableStateOf("") }
    var shapeCategory by remember { mutableStateOf("All") }
    var projectQuery by remember { mutableStateOf("") }
    var editorTool by remember { mutableStateOf("Brush") }
    // Functional fix (Rem #18 7863736917): photo, move offset and picked
    // color live in app state so leaving the editor does not reset them.
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var moveX by remember { mutableStateOf(0f) }
    var moveY by remember { mutableStateOf(0f) }
    var pickedLabel by remember { mutableStateOf("") }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.let { photoBitmap = it; status = "Photo loaded from gallery. Insert koro." }
                ?: run { status = "Photo load failed." }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview(),
    ) { bitmap ->
        if (bitmap != null) { photoBitmap = bitmap; status = "Photo captured. Insert koro." }
    }
    var gridOn by remember { mutableStateOf(true) }
    var zoomPercent by remember { mutableStateOf(100) }

    fun go(next: Screen) { screen = next; status = "" }

    BackHandler(enabled = screen != Screen.SPLASH) {
        go(
            when (screen) {
                Screen.TEXT, Screen.FONT, Screen.IMAGE, Screen.SHAPES,
                Screen.DRAW, Screen.LAYERS, Screen.EXPORT -> Screen.EDITOR
                Screen.HOME -> Screen.SPLASH
                else -> Screen.HOME
            },
        )
    }

    MaterialTheme(
        colorScheme = if (palette.dark) {
            darkColorScheme(
                primary = palette.primary, onPrimary = palette.onPrimary,
                background = palette.bg, onBackground = palette.ink,
                surface = palette.surface, onSurface = palette.ink,
                surfaceVariant = palette.panel, onSurfaceVariant = palette.muted,
                outline = palette.outline, error = Color(0xFFB3271E),
            )
        } else {
            lightColorScheme(
                primary = palette.primary, onPrimary = palette.onPrimary,
                background = palette.bg, onBackground = palette.ink,
                surface = palette.surface, onSurface = palette.ink,
                surfaceVariant = palette.panel, onSurfaceVariant = palette.muted,
                outline = palette.outline, error = Color(0xFFB3271E),
            )
        },
    ) {
        Column(modifier.fillMaxSize().background(palette.bg)) {
            if (screen != Screen.SPLASH && screen != Screen.HOME) {
                TopBar(palette, screen.title, back = screen !in listOf(Screen.HOME)) {
                    go(
                        when (screen) {
                            Screen.TEXT, Screen.FONT, Screen.IMAGE, Screen.SHAPES,
                            Screen.DRAW, Screen.LAYERS, Screen.EXPORT -> Screen.EDITOR
                            else -> Screen.HOME
                        },
                    )
                }
            }
            if (status.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().background(palette.panel)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(status, color = palette.ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(
                        "Close", color = palette.primary, fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { status = "" }.padding(8.dp),
                    )
                }
            }

            Box(Modifier.weight(1f)) {
                when (screen) {
                    Screen.SPLASH -> SplashScreen(palette, onStart = { go(Screen.HOME) }, onOpen = { go(Screen.PROJECTS) })
                    Screen.HOME -> HomeScreen(
                        palette, projectQuery, { projectQuery = it },
                        onCreate = { document = readyDocument(); go(Screen.EDITOR) },
                        onTemplates = { go(Screen.TEMPLATES) },
                        onImport = { go(Screen.IMAGE) },
                        onRecent = { go(Screen.PROJECTS) },
                        onProject = { go(Screen.EDITOR) },
                    )
                    Screen.TEMPLATES -> TemplatesScreen(
                        palette, templateQuery, { templateQuery = it },
                        templateCategory, { templateCategory = it },
                    ) { name ->
                        document = templateByName(name)
                        go(Screen.EDITOR)
                    }
                    Screen.EDITOR -> LockedEditorScreen(
                        palette = palette,
                        document = document,
                        tool = editorTool, onTool = { editorTool = it },
                        gridOn = gridOn, onGrid = { gridOn = it },
                        zoomPercent = zoomPercent,
                        onZoom = { zoomPercent = when (zoomPercent) { 50 -> 100; 100 -> 200; else -> 50 } },
                        brushColor = brushColor, onBrushColor = { brushColor = it },
                        brushSize = brushSize, brushOpacity = brushOpacity,
                        photoBitmap = photoBitmap,
                        moveX = moveX, moveY = moveY,
                        onMove = { dx, dy -> moveX += dx; moveY += dy },
                        pickedLabel = pickedLabel, onPicked = { pickedLabel = it },
                        onDocument = { document = it },
                        onOpen = { go(it) },
                        onDone = { go(Screen.HOME) },
                    )
                    Screen.TEXT -> TextScreen(
                        palette, textContent, { textContent = it },
                        textColor, { textColor = it },
                        textSize, { textSize = it },
                        textAlign, { textAlign = it },
                        onFont = { go(Screen.FONT) },
                        onApply = {
                            document = document.addLayer(
                                LayerKind.TEXT, text = textContent.ifBlank { "HELLO!" },
                                transform = Transform(x = 300f, y = 470f),
                                textStyle = TextStyle(
                                    color = textColor, fontId = fontId,
                                    size = textSize * 4f,
                                ),
                            )
                            go(Screen.EDITOR)
                        },
                    )
                    Screen.FONT -> FontScreen(
                        palette, fontQuery, { fontQuery = it }, fontId, { fontId = it },
                    ) {
                        val selected = document.selected()
                        if (selected != null && selected.kind == LayerKind.TEXT) {
                            document = document.setTextStyle(
                                selected.id, selected.textStyle.copy(fontId = fontId),
                            )
                        }
                        go(Screen.TEXT)
                    }
                    Screen.IMAGE -> ImageScreen(
                        palette, importScale, { importScale = it },
                        importAspect, { importAspect = it },
                        photoBitmap = photoBitmap,
                        onImport = { galleryLauncher.launch("image/*") },
                        onCamera = { cameraLauncher.launch(null) },
                        onCrop = {
                            photoBitmap?.let { bmp ->
                                val side = minOf(bmp.width, bmp.height)
                                photoBitmap = Bitmap.createBitmap(
                                    bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side,
                                )
                                status = "Cropped square ${side}x$side."
                            } ?: run { status = "Age photo load koro, tarpor crop." }
                        },
                        onInsert = {
                            document = document.addLayer(
                                LayerKind.PHOTO,
                                assetRef = if (photoBitmap != null) "gallery" else "placeholder",
                                transform = Transform(x = 330f, y = 390f),
                            )
                            go(Screen.EDITOR)
                            status = if (photoBitmap != null) "Photo inserted." else "Photo load — age gallery theke load koro."
                        },
                    )
                    Screen.SHAPES -> ShapesScreen(
                        palette, shapeCategory, { shapeCategory = it },
                        shape, { shape = it },
                        shapeFilled, { shapeFilled = it },
                        strokeWidth, { strokeWidth = it },
                    ) {
                        document = document.addLayer(
                            LayerKind.SHAPE, assetRef = shape,
                            transform = Transform(x = 430f, y = 430f),
                            textStyle = TextStyle(
                                color = 0xFFB3271E,
                                strokeWidth = if (shapeFilled) 0f else strokeWidth * 4f,
                                strokeColor = 0xFF2B211C,
                            ),
                        )
                        go(Screen.EDITOR)
                    }
                    Screen.DRAW -> DrawScreen(
                        palette, brushSize, { brushSize = it },
                        brushColor, { brushColor = it },
                        brushOpacity, { brushOpacity = it },
                        strokes = document.drawStrokes,
                        onClear = { document = document.clearDrawStrokes() },
                        onApply = { go(Screen.EDITOR) },
                    )
                    Screen.LAYERS -> LayersScreen(
                        palette, document,
                        onSelect = { document = document.select(it) },
                        onVisible = { id, visible -> document = document.setVisible(id, visible) },
                        onAdd = {
                            document = document.addLayer(
                                LayerKind.TEXT, text = "New layer",
                                transform = Transform(x = 330f, y = 470f),
                                textStyle = TextStyle(color = 0xFF2B211C, size = 64f),
                            )
                        },
                        onDuplicate = { document.selected()?.let { document = document.duplicateLayer(it.id) } },
                        onDelete = { document.selected()?.let { document = document.deleteLayer(it.id) } },
                        onDone = { go(Screen.EDITOR) },
                    )
                    Screen.EXPORT -> ExportScreen(
                        palette, exportFormat, { exportFormat = it },
                        exportScale, { exportScale = it },
                        exportTransparent, { exportTransparent = it },
                        exportGrid, { exportGrid = it },
                        exportName, { exportName = it },
                        layerCount = document.layers.size,
                    ) {
                        status = exportDesign(
                            context, document, photoBitmap, moveX, moveY,
                            exportName, exportFormat, exportScale,
                            exportTransparent, exportGrid,
                        )
                    }
                    Screen.SETTINGS -> SettingsScreen(palette, themeOption) { option ->
                        themeOption = option
                        prefs.edit().putString("theme", option.name).apply()
                    }
                    Screen.PROJECTS -> ProjectsScreen(palette) { go(Screen.EDITOR) }
                }
            }

            if (screen in listOf(Screen.HOME, Screen.TEMPLATES, Screen.PROJECTS, Screen.SETTINGS)) {
                BottomNav(palette, screen) { go(it) }
            }
        }
    }
}

private fun templateByName(name: String): EditorDocument {
    val (bg, label, color) = when (name) {
        "Cat" -> Triple(0xFFFBE3D3L, "Cat", 0xFFB3271EL)
        "Hero" -> Triple(0xFFFFFAF2L, "Hero", 0xFF2B211CL)
        "Tree" -> Triple(0xFFDCE8D8L, "Tree", 0xFF3E6B4FL)
        "Mushroom" -> Triple(0xFFFADCD2L, "Mushroom", 0xFFB84A52L)
        "Spaceship" -> Triple(0xFF2B211CL, "Spaceship", 0xFFFFFFFFL)
        else -> Triple(0xFFFBE3D3L, "Heart", 0xFFB3271EL)
    }
    return EditorDocument(background = Background(color = bg))
        .addLayer(
            LayerKind.SHAPE, assetRef = if (name == "Heart") "heart" else "star",
            transform = Transform(x = 430f, y = 300f),
            textStyle = TextStyle(color = color),
        )
        .addLayer(
            LayerKind.TEXT, text = label, transform = Transform(x = 420f, y = 620f),
            textStyle = TextStyle(color = color, size = 84f),
        )
        .clearedHistory()
}

// ---------- shared pieces ----------

@Composable
private fun TopBar(palette: AppPalette, title: String, back: Boolean, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (back) {
            Text(
                "‹", color = palette.ink, fontSize = 28.sp,
                modifier = Modifier.clickable { onBack() }.padding(horizontal = 8.dp),
            )
        }
        Text(
            title, color = palette.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(36.dp))
    }
}

@Composable
private fun BottomNav(palette: AppPalette, current: Screen, onGo: (Screen) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(palette.surface)
            .border(1.dp, palette.outline).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        listOf(
            "Home" to Screen.HOME, "Templates" to Screen.TEMPLATES,
            "Projects" to Screen.PROJECTS, "Settings" to Screen.SETTINGS,
        ).forEach { (label, target) ->
            val selected = current == target
            Column(
                Modifier.clip(RoundedCornerShape(16.dp))
                    .background(if (selected) palette.panel else Color.Transparent)
                    .clickable { onGo(target) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(10.dp).clip(CircleShape)
                        .background(if (selected) palette.primary else palette.muted),
                )
                Text(
                    label, fontSize = 12.sp,
                    color = if (selected) palette.primary else palette.muted,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun PrimaryButton(palette: AppPalette, text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.primary, contentColor = palette.onPrimary,
        ),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun Chip(palette: AppPalette, text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(50))
            .background(if (selected) palette.primary else palette.surface)
            .border(1.dp, if (selected) palette.primary else palette.outline, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, fontSize = 14.sp, maxLines = 1,
            color = if (selected) palette.onPrimary else palette.ink,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun Card(palette: AppPalette, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(palette.surface)
            .border(1.dp, palette.outline, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun SectionLabel(palette: AppPalette, text: String) {
    Text(text, color = palette.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun SearchField(palette: AppPalette, value: String, hint: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true,
        placeholder = { Text(hint, color = palette.muted) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    )
}

@Composable
private fun SwatchRow(palette: AppPalette, selected: Argb, onPick: (Argb) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Swatches.forEach { argb ->
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(Color(argb))
                    .border(
                        if (argb == selected) 3.dp else 1.dp,
                        if (argb == selected) palette.primary else palette.outline,
                        CircleShape,
                    )
                    .clickable { onPick(argb) },
                contentAlignment = Alignment.Center,
            ) {
                if (argb == selected) {
                    Text("✓", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(palette: AppPalette, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = palette.ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = palette.primary, checkedThumbColor = palette.onPrimary,
            ),
        )
    }
}

/** Own pixel-art heart, drawn from a grid — no copied assets. */
@Composable
private fun PixelHeart(modifier: Modifier = Modifier, main: Color, light: Color) {
    val rows = listOf(
        ".XX...XX.",
        "XLLX.XMMX",
        "XLLXXXXMX",
        ".XXXXXXX.",
        "..XXXXX..",
        "...XXX...",
        "....X....",
    )
    Canvas(modifier) {
        val cell = size.minDimension / 9f
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, c ->
                if (c != '.') {
                    drawRect(
                        if (c == 'L') light else main,
                        topLeft = Offset(x * cell, y * cell),
                        size = Size(cell, cell),
                    )
                }
            }
        }
    }
}

@Composable
private fun PixelCat(modifier: Modifier = Modifier) {
    val rows = listOf(
        "XX......XX",
        "XPX....XPX",
        "XXXXXXXXXX",
        "XXKXXXXKXX",
        "XXXXXXXXXX",
        "XXXXPPXXXX",
        ".XXXXXXXX.",
        ".XX.XX.XX.",
    )
    Canvas(modifier) {
        val cell = size.minDimension / 10f
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, c ->
                if (c != '.') {
                    drawRect(
                        when (c) {
                            'K' -> Color(0xFF2B211C)
                            'P' -> Color(0xFFF2B183)
                            else -> Color(0xFFF2A65A)
                        },
                        topLeft = Offset(x * cell, y * cell),
                        size = Size(cell, cell),
                    )
                }
            }
        }
    }
}

@Composable
private fun scrollColumn() = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    .padding(horizontal = 16.dp, vertical = 8.dp)

// ---------- 01 Splash ----------

@Composable
private fun SplashScreen(palette: AppPalette, onStart: () -> Unit, onOpen: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(140.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xFF2B211C)),
            contentAlignment = Alignment.Center,
        ) {
            PixelHeart(Modifier.size(96.dp), Color(0xFFB3271E), Color(0xFFF2B183))
        }
        Spacer(Modifier.height(24.dp))
        Row {
            Text("Pixel", color = palette.ink, fontSize = 44.sp, fontWeight = FontWeight.Bold)
            Text("Art", color = palette.primary, fontSize = 44.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Create pixel art.\nAnywhere, beautifully simple.",
            color = palette.muted, fontSize = 16.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PixelCat(Modifier.size(56.dp))
            PixelHeart(Modifier.size(48.dp), Color(0xFFB3271E), Color(0xFFF2B183))
            Canvas(Modifier.size(56.dp)) {
                drawCircle(Color(0xFF3E6B4F), radius = size.minDimension / 3f, center = Offset(size.width / 2, size.height / 3))
                drawRect(Color(0xFF7A5C3E), Offset(size.width / 2 - 4f, size.height / 2), Size(8f, size.height / 2))
            }
        }
        Spacer(Modifier.height(32.dp))
        PrimaryButton(palette, "Get Started  →", onStart)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onOpen,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text("Open Project", color = palette.ink, fontSize = 16.sp) }
        Spacer(Modifier.height(24.dp))
        Text("Version 1.0.0", color = palette.muted, fontSize = 13.sp)
    }
}

// ---------- 02 Home ----------

@Composable
private fun HomeScreen(
    palette: AppPalette, query: String, onQuery: (String) -> Unit,
    onCreate: () -> Unit, onTemplates: () -> Unit, onImport: () -> Unit,
    onRecent: () -> Unit, onProject: () -> Unit,
) {
    Column(scrollColumn(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Good morning", color = palette.muted, fontSize = 14.sp)
        Text("My Studio", color = palette.ink, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        SearchField(palette, query, "Search projects", onQuery)
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(palette.primary)
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("New Canvas", color = palette.onPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Start a fresh 32 × 32 artwork", color = palette.onPrimary, fontSize = 14.sp)
                    Button(
                        onClick = onCreate, shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surface, contentColor = palette.primary,
                        ),
                    ) { Text("+  Create", fontWeight = FontWeight.Bold) }
                }
                PixelCat(Modifier.size(88.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(palette, "Quick Actions")
            Spacer(Modifier.weight(1f))
            Text("See all", color = palette.primary, fontSize = 14.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(
                "Blank" to onCreate, "Template" to onTemplates,
                "Import" to onImport, "Recent" to onRecent,
            ).forEach { (label, action) ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(palette.surface)
                        .border(1.dp, palette.outline, RoundedCornerShape(20.dp))
                        .clickable { action() }.padding(horizontal = 8.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(palette.panel),
                        contentAlignment = Alignment.Center,
                    ) { QuickActionIcon(palette, label) }
                    Text(label, color = palette.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(palette, "Recent Projects")
            Spacer(Modifier.weight(1f))
            Text(
                "See all", color = palette.primary, fontSize = 14.sp,
                modifier = Modifier.clickable { onRecent() }.padding(4.dp),
            )
        }
        listOf(
            Triple("Cat Portrait", "32 × 32  •  2h ago", true),
            Triple("8-Bit Heart", "48 × 48  •  May 12", false),
        ).filter { query.isBlank() || it.first.contains(query, ignoreCase = true) }
            .forEach { (name, meta, isCat) ->
                Card(palette, Modifier.fillMaxWidth().clickable { onProject() }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isCat) PixelCat(Modifier.size(52.dp))
                        else PixelHeart(Modifier.size(52.dp), Color(0xFFB3271E), Color(0xFFF2B183))
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(name, color = palette.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text(meta, color = palette.muted, fontSize = 13.sp)
                        }
                    }
                }
            }
        Spacer(Modifier.height(8.dp))
    }
}

// ---------- 03 Templates ----------

@Composable
private fun TemplatesScreen(
    palette: AppPalette, query: String, onQuery: (String) -> Unit,
    category: String, onCategory: (String) -> Unit, onPick: (String) -> Unit,
) {
    val items = listOf(
        Triple("Cat", "16 × 16", "Characters"), Triple("Hero", "16 × 16", "Characters"),
        Triple("Tree", "16 × 16", "Nature"), Triple("Mushroom", "16 × 16", "Nature"),
        Triple("Spaceship", "24 × 24", "Objects"), Triple("Heart", "16 × 16", "Icons"),
    ).filter {
        (category == "All" || it.third == category) &&
            (query.isBlank() || it.first.contains(query, ignoreCase = true))
    }
    Column(scrollColumn(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SearchField(palette, query, "Search templates", onQuery)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("All", "Characters", "Nature", "Objects", "Icons").forEach {
                Chip(palette, it, category == it) { onCategory(it) }
            }
        }
        items.chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowItems.forEach { (name, size, _) ->
                    Card(palette, Modifier.weight(1f).clickable { onPick(name) }) {
                        Box(
                            Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(16.dp))
                                .background(palette.panel),
                            contentAlignment = Alignment.Center,
                        ) {
                            TemplateArt(name, Modifier.size(64.dp))
                        }
                        Text(name, color = palette.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(size, color = palette.muted, fontSize = 13.sp)
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (items.isEmpty()) Text("No templates found", color = palette.muted, fontSize = 15.sp)
    }
}

// ---------- 05 Text ----------

@Composable
private fun TextScreen(
    palette: AppPalette, content: String, onContent: (String) -> Unit,
    color: Argb, onColor: (Argb) -> Unit,
    size: Float, onSize: (Float) -> Unit,
    align: Int, onAlign: (Int) -> Unit,
    onFont: () -> Unit, onApply: () -> Unit,
) {
    Column(scrollColumn(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(palette, Modifier.fillMaxWidth()) {
            Text(
                content.ifBlank { "HELLO!" }, color = Color(color), fontSize = size.sp,
                fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
                textAlign = when (align) { 0 -> TextAlign.Start; 2 -> TextAlign.End; else -> TextAlign.Center },
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            )
        }
        SectionLabel(palette, "Text Content")
        OutlinedTextField(
            value = content, onValueChange = onContent, singleLine = true,
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        )
        SectionLabel(palette, "Color")
        SwatchRow(palette, color, onColor)
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(palette, "Size")
            Spacer(Modifier.weight(1f))
            Text("${size.toInt()} px", color = palette.muted, fontSize = 14.sp)
        }
        Slider(
            value = size, onValueChange = onSize, valueRange = 12f..48f,
            colors = SliderDefaults.colors(thumbColor = palette.primary, activeTrackColor = palette.primary, inactiveTrackColor = palette.panel),
        )
        SectionLabel(palette, "Alignment")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Left", "Center", "Right").forEachIndexed { index, label ->
                Box(Modifier.weight(1f)) {
                    Chip(palette, label, align == index, modifier = Modifier.fillMaxWidth()) { onAlign(index) }
                }
            }
        }
        OutlinedButton(
            onClick = onFont, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text("Add Text  +", color = palette.ink, fontSize = 16.sp) }
        PrimaryButton(palette, "Apply Text", onApply)
    }
}

// ---------- 06 Pixel Font ----------

@Composable
private fun FontScreen(
    palette: AppPalette, query: String, onQuery: (String) -> Unit,
    selected: String, onSelect: (String) -> Unit, onUse: () -> Unit,
) {
    val fonts = listOf(
        Triple("press-start", "Press Start", "Pixel  •  8px"),
        Triple("silkscreen", "Silkscreen", "Clean  •  8px"),
        Triple("vt323", "VT323", "Retro  •  8px"),
        Triple("minecraftia", "Minecraftia", "Blocky  •  8px"),
        Triple("dotgothic16", "DotGothic16", "Japanese  •  16px"),
        Triple("small-pixel", "Small Pixel", "Tiny  •  8px"),
    ).filter { query.isBlank() || it.second.contains(query, ignoreCase = true) }
    Column(scrollColumn(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SearchField(palette, query, "Search fonts", onQuery)
        fonts.forEach { (id, name, meta) ->
            val isSelected = selected == id
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) palette.panel else palette.surface)
                    .border(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) palette.primary else palette.outline,
                        RoundedCornerShape(20.dp),
                    )
                    .clickable { onSelect(id) }.padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PixelHeart(Modifier.size(40.dp), palette.primary, Color(0xFFF2B183))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            name, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                            color = if (isSelected) palette.primary else palette.ink,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(meta, color = palette.muted, fontSize = 13.sp)
                    }
                    Text(
                        if (isSelected) "✓" else "○",
                        color = if (isSelected) palette.primary else palette.muted, fontSize = 22.sp,
                    )
                }
            }
        }
        PrimaryButton(palette, "Use This Font", onUse)
    }
}

// ---------- 07 Add Image ----------

@Composable
private fun ImageScreen(
    palette: AppPalette, scale: Boolean, onScale: (Boolean) -> Unit,
    aspect: Boolean, onAspect: (Boolean) -> Unit,
    photoBitmap: Bitmap?,
    onImport: () -> Unit, onCamera: () -> Unit, onCrop: () -> Unit, onInsert: () -> Unit,
) {
    var picked by remember { mutableStateOf(0) }
    Column(scrollColumn(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(palette.primary)
                    .clickable { onImport() }.padding(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Import Image", color = palette.onPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("PNG, JPG, GIF", color = palette.onPrimary, fontSize = 13.sp)
                }
            }
            Card(palette, Modifier.weight(1f).clickable { onImport() }) {
                Text("From Gallery", color = palette.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Device storage", color = palette.muted, fontSize = 13.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(palette, "Recent Images")
            Spacer(Modifier.weight(1f))
            Text("See all", color = palette.primary, fontSize = 14.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("Cat", "Tree", "Ship", "Shroom").forEachIndexed { index, name ->
                Box(
                    Modifier.weight(1f).height(88.dp).clip(RoundedCornerShape(16.dp))
                        .background(palette.panel)
                        .border(
                            if (picked == index) 2.dp else 1.dp,
                            if (picked == index) palette.primary else palette.outline,
                            RoundedCornerShape(16.dp),
                        )
                        .clickable { picked = index },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (index == 0) PixelCat(Modifier.size(44.dp))
                        else PixelHeart(Modifier.size(44.dp), palette.primary, Color(0xFFF2B183))
                        Text(name, color = palette.ink, fontSize = 12.sp)
                    }
                }
            }
        }
        if (photoBitmap != null) {
            Image(
                photoBitmap.asImageBitmap(), contentDescription = "Loaded photo",
                modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop,
            )
            Text(
                "Loaded photo ${photoBitmap.width}x${photoBitmap.height}",
                color = palette.muted, fontSize = 13.sp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onCamera, modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("From Camera", color = palette.ink) }
            OutlinedButton(
                onClick = onCrop, modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Crop Square", color = palette.ink) }
        }
        SectionLabel(palette, "Import Settings")
        Card(palette, Modifier.fillMaxWidth()) {
            ToggleRow(palette, "Scale to fit canvas", scale, onScale)
            ToggleRow(palette, "Keep aspect ratio", aspect, onAspect)
        }
        PrimaryButton(palette, "Insert Image", onInsert)
    }
}

// ---------- 08 Shapes ----------

@Composable
private fun ShapesScreen(
    palette: AppPalette, category: String, onCategory: (String) -> Unit,
    shape: String, onShape: (String) -> Unit,
    filled: Boolean, onFilled: (Boolean) -> Unit,
    stroke: Float, onStroke: (Float) -> Unit, onAdd: () -> Unit,
) {
    val shapes = listOf(
        "rectangle" to "Rectangle", "circle" to "Circle", "triangle" to "Triangle",
        "line" to "Line", "star" to "Star", "heart" to "Heart",
    )
    Column(scrollColumn(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("All", "Basic", "Arrows", "Decor").forEach {
                Chip(palette, it, category == it) { onCategory(it) }
            }
        }
        shapes.chunked(3).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowItems.forEach { (id, label) ->
                    val selected = shape == id
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                            .background(if (selected) palette.panel else palette.surface)
                            .border(
                                if (selected) 2.dp else 1.dp,
                                if (selected) palette.primary else palette.outline,
                                RoundedCornerShape(20.dp),
                            )
                            .clickable { onShape(id) }.padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Canvas(Modifier.size(44.dp)) {
                                val c = if (selected) palette.primary else palette.ink
                                val style = if (filled) null else androidx.compose.ui.graphics.drawscope.Stroke(4f)
                                when (id) {
                                    "circle" -> if (style == null) drawCircle(c) else drawCircle(c, style = style)
                                    "triangle" -> {
                                        val path = Path().apply {
                                            moveTo(size.width / 2, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close()
                                        }
                                        if (style == null) drawPath(path, c) else drawPath(path, c, style = style)
                                    }
                                    "line" -> drawLine(c, Offset(0f, size.height), Offset(size.width, 0f), strokeWidth = 5f)
                                    "heart" -> drawPath(
                                        Path().apply {
                                            moveTo(size.width / 2, size.height * 0.92f)
                                            cubicTo(size.width * 0.05f, size.height * 0.55f, size.width * 0.08f, size.height * 0.12f, size.width * 0.3f, size.height * 0.1f)
                                            cubicTo(size.width * 0.42f, size.height * 0.09f, size.width / 2, size.height * 0.18f, size.width / 2, size.height * 0.3f)
                                            cubicTo(size.width / 2, size.height * 0.18f, size.width * 0.58f, size.height * 0.09f, size.width * 0.7f, size.height * 0.1f)
                                            cubicTo(size.width * 0.92f, size.height * 0.12f, size.width * 0.95f, size.height * 0.55f, size.width / 2, size.height * 0.92f)
                                            close()
                                        }, c,
                                    )
                                    "star" -> drawCircle(c, radius = size.minDimension / 3f)
                                    else -> if (style == null) drawRect(c) else drawRect(c, style = style)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(label, color = palette.ink, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
        SectionLabel(palette, "Fill")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(palette, "Outline", !filled) { onFilled(false) }
            Chip(palette, "Filled", filled) { onFilled(true) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(palette, "Stroke Width")
            Spacer(Modifier.weight(1f))
            Text("${stroke.toInt()} px", color = palette.muted, fontSize = 14.sp)
        }
        Slider(
            value = stroke, onValueChange = onStroke, valueRange = 1f..8f,
            colors = SliderDefaults.colors(thumbColor = palette.primary, activeTrackColor = palette.primary, inactiveTrackColor = palette.panel),
        )
        PrimaryButton(palette, "Add Shape", onAdd)
    }
}

// ---------- 09 Draw ----------

@Composable
private fun DrawScreen(
    palette: AppPalette, brushSize: Float, onBrushSize: (Float) -> Unit,
    brushColor: Argb, onBrushColor: (Argb) -> Unit,
    opacity: Float, onOpacity: (Float) -> Unit,
    strokes: List<DrawStroke>, onClear: () -> Unit, onApply: () -> Unit,
) {
    Column(scrollColumn(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(palette, Modifier.fillMaxWidth()) {
            Box(
                Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp))
                    .background(palette.bg).border(1.dp, palette.outline, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(140.dp)) {
                        if (strokes.isEmpty()) {
                            // Live brush preview: size + color + opacity, not static art.
                            drawCircle(
                                Color(brushColor).copy(alpha = opacity),
                                radius = brushSize * 4f,
                                center = Offset(size.width / 2, size.height / 2),
                            )
                        } else {
                            strokes.forEach { stroke ->
                                for (i in 1 until stroke.points.size) {
                                    drawLine(
                                        Color(stroke.color),
                                        Offset(stroke.points[i - 1].x / 1080f * size.width, stroke.points[i - 1].y / 1080f * size.height),
                                        Offset(stroke.points[i].x / 1080f * size.width, stroke.points[i].y / 1080f * size.height),
                                        strokeWidth = stroke.width / 1080f * size.width,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (strokes.isEmpty()) "Brush preview — draw on the Editor canvas"
                        else "Draw on the Editor canvas — ${strokes.size} strokes saved",
                        color = palette.muted, fontSize = 13.sp, textAlign = TextAlign.Center,
                    )
                }
            }
        }
        SectionLabel(palette, "Brush Size")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(2f, 4f, 8f, 16f).forEach { size ->
                Chip(palette, "${size.toInt()} px", brushSize == size) { onBrushSize(size) }
            }
        }
        Slider(
            value = brushSize, onValueChange = onBrushSize, valueRange = 1f..16f,
            modifier = Modifier.padding(horizontal = 8.dp),
            colors = SliderDefaults.colors(thumbColor = palette.primary, activeTrackColor = palette.primary, inactiveTrackColor = palette.panel),
        )
        SwatchRow(palette, brushColor, onBrushColor)
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(palette, "Opacity")
            Spacer(Modifier.weight(1f))
            Text("${(opacity * 100).toInt()}%", color = palette.muted, fontSize = 14.sp)
        }
        Slider(
            value = opacity, onValueChange = onOpacity, valueRange = 0.1f..1f,
            modifier = Modifier.padding(horizontal = 8.dp),
            colors = SliderDefaults.colors(thumbColor = palette.primary, activeTrackColor = palette.primary, inactiveTrackColor = palette.panel),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onClear, modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Clear Canvas", color = palette.ink) }
            Button(
                onClick = onApply, modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary, contentColor = palette.onPrimary,
                ),
            ) { Text("Apply", fontWeight = FontWeight.SemiBold) }
        }
    }
}

// ---------- 10 Layers ----------

@Composable
private fun LayersScreen(
    palette: AppPalette, document: EditorDocument,
    onSelect: (Long) -> Unit, onVisible: (Long, Boolean) -> Unit,
    onAdd: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit, onDone: () -> Unit,
) {
    Column(scrollColumn(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (document.layers.isEmpty()) {
            Text("No layers yet", color = palette.muted, fontSize = 15.sp)
        }
        document.layers.asReversed().forEach { layer ->
            val selected = layer.id == document.selectedId
            val name = when (layer.kind) {
                LayerKind.TEXT -> layer.text.ifBlank { "Text Layer" }
                LayerKind.SHAPE -> layer.assetRef.replaceFirstChar { it.uppercase() }
                LayerKind.STICKER -> "Sticker"
                LayerKind.PHOTO -> "Photo"
                LayerKind.DRAW -> "Draw"
            }
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(if (selected) palette.panel else palette.surface)
                    .border(
                        if (selected) 2.dp else 1.dp,
                        if (selected) palette.primary else palette.outline,
                        RoundedCornerShape(20.dp),
                    )
                    .clickable { onSelect(layer.id) }.padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PixelHeart(Modifier.size(40.dp), palette.primary, Color(0xFFF2B183))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, color = palette.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (layer.visible) "Visible" else "Hidden", color = palette.muted, fontSize = 13.sp)
                    }
                    Text(
                        if (layer.visible) "Hide" else "Show",
                        color = palette.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onVisible(layer.id, !layer.visible) }.padding(8.dp),
                    )
                    if (selected) Text("✓", color = palette.primary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onAdd, modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("+  Add Layer", color = palette.ink) }
            OutlinedButton(
                onClick = onDuplicate, modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Duplicate", color = palette.ink) }
            Button(
                onClick = onDelete, modifier = Modifier.heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary, contentColor = palette.onPrimary,
                ),
            ) { Text("Delete") }
        }
        PrimaryButton(palette, "Done", onDone)
    }
}


// ---------- 04 Editor (locked layout, Anya rework 7859963716) ----------

@Composable
private fun LockedEditorScreen(
    palette: AppPalette, document: EditorDocument,
    tool: String, onTool: (String) -> Unit,
    gridOn: Boolean, onGrid: (Boolean) -> Unit,
    zoomPercent: Int, onZoom: () -> Unit,
    brushColor: Argb, onBrushColor: (Argb) -> Unit,
    brushSize: Float, brushOpacity: Float,
    photoBitmap: Bitmap?,
    moveX: Float, moveY: Float, onMove: (Float, Float) -> Unit,
    pickedLabel: String, onPicked: (String) -> Unit,
    onDocument: (EditorDocument) -> Unit,
    onOpen: (Screen) -> Unit, onDone: () -> Unit,
) {
    var livePoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }
    // WYSIWYG: the canvas shows the same rendered bitmap export writes,
    // so text/shape/photo layers and layer visibility are real on screen.
    val rendered = remember(document, photoBitmap, moveX, moveY) {
        renderDesignBitmap(document, photoBitmap, moveX, moveY, 1080, false, false)
    }
    fun pickAt(point: StrokePoint) {
        val x = point.x.toInt().coerceIn(0, 1079)
        val y = point.y.toInt().coerceIn(0, 1079)
        val pixel = rendered.getPixel(x, y)
        onBrushColor(pixel.toLong() and 0xFFFFFFFFL)
        onPicked("Picked #${String.format("%06X", pixel and 0xFFFFFF)}")
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Chip(palette, if (gridOn) "Grid On" else "Grid Off", gridOn) { onGrid(!gridOn) }
            Text("32 × 32", color = palette.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Chip(palette, "$zoomPercent%", false) { onZoom() }
        }
        Box(
            Modifier.fillMaxWidth(0.92f)
                .aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                .background(Color(document.background.color))
                .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
                .pointerInput(tool, brushColor, document, zoomPercent) {
                    fun toDoc(o: Offset): StrokePoint {
                        // Undo the visual zoom scale around the centre.
                        val scale = zoomPercent / 100f
                        val cx = size.width / 2f; val cy = size.height / 2f
                        val ux = cx + (o.x - cx) / scale
                        val uy = cy + (o.y - cy) / scale
                        return StrokePoint(
                            (ux / size.width * 1080f).coerceIn(0f, 1080f),
                            (uy / size.height * 1080f).coerceIn(0f, 1080f),
                        )
                    }
                    detectDragGestures(
                        onDragStart = { offset ->
                            when (tool) {
                                "Brush" -> livePoints = listOf(toDoc(offset))
                                "Eraser" -> toDoc(offset).let {
                                    onDocument(document.eraseDrawAt(it.x, it.y, 90f))
                                }
                                "Fill" -> onDocument(
                                    document.setBackground(document.background.copy(color = brushColor)),
                                )
                                "Pick" -> pickAt(toDoc(offset))
                            }
                        },
                        onDragEnd = {
                            if (tool == "Brush" && livePoints.size >= 2) {
                                val alpha = (brushOpacity * 255).toInt().coerceIn(0, 255)
                                val color = (alpha.toLong() shl 24) or (brushColor and 0x00FFFFFFL)
                                onDocument(
                                    document.addDrawStroke(
                                        DrawStroke(livePoints, color, (brushSize * 6f).coerceIn(2f, 96f)),
                                    ),
                                )
                            }
                            livePoints = emptyList()
                        },
                        onDragCancel = { livePoints = emptyList() },
                    ) { change, drag ->
                        change.consume()
                        when (tool) {
                            "Brush" -> livePoints = livePoints + toDoc(change.position)
                            "Eraser" -> toDoc(change.position).let {
                                onDocument(document.eraseDrawAt(it.x, it.y, 90f))
                            }
                            "Move" -> onMove(drag.x, drag.y)
                        }
                    }
                }
                .pointerInput(tool, brushColor, document, zoomPercent) {
                    // Fill/Pick must also work on a plain tap, not only drag.
                    detectTapGestures { offset ->
                        val scale = zoomPercent / 100f
                        val cx = size.width / 2f; val cy = size.height / 2f
                        val point = StrokePoint(
                            ((cx + (offset.x - cx) / scale) / size.width * 1080f).coerceIn(0f, 1080f),
                            ((cy + (offset.y - cy) / scale) / size.height * 1080f).coerceIn(0f, 1080f),
                        )
                        when (tool) {
                            "Fill" -> onDocument(
                                document.setBackground(document.background.copy(color = brushColor)),
                            )
                            "Pick" -> pickAt(point)
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                rendered.asImageBitmap(), contentDescription = "Design canvas",
                modifier = Modifier.fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoomPercent / 100f,
                        scaleY = zoomPercent / 100f,
                    ),
                contentScale = ContentScale.FillBounds,
            )
            if (livePoints.size >= 2) {
                Canvas(Modifier.fillMaxSize()) {
                    for (i in 1 until livePoints.size) {
                        drawLine(
                            Color(brushColor),
                            Offset(livePoints[i - 1].x / 1080f * size.width, livePoints[i - 1].y / 1080f * size.height),
                            Offset(livePoints[i].x / 1080f * size.width, livePoints[i].y / 1080f * size.height),
                            strokeWidth = brushSize * 6f / 1080f * size.width,
                        )
                    }
                }
            }
            if (gridOn) {
                Canvas(Modifier.fillMaxSize()) {
                    val step = size.width / 32f
                    for (i in 1 until 32) {
                        drawLine(palette.outline.copy(alpha = 0.55f), Offset(i * step, 0f), Offset(i * step, size.height), 1f)
                        drawLine(palette.outline.copy(alpha = 0.55f), Offset(0f, i * step), Offset(size.width, i * step), 1f)
                    }
                }
            }
        }
        if (pickedLabel.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape).background(Color(brushColor))
                        .border(1.dp, palette.outline, CircleShape),
                )
                Text(pickedLabel, color = palette.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        SwatchRow(palette, brushColor, onBrushColor)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Brush", "Eraser", "Fill", "Pick", "Move").forEach { name ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .background(if (tool == name) palette.primary else palette.surface)
                        .border(1.dp, if (tool == name) palette.primary else palette.outline, RoundedCornerShape(16.dp))
                        .clickable { onTool(name) }.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ToolIcon(if (tool == name) palette.onPrimary else palette.primary, name)
                    Text(
                        name, fontSize = 12.sp, maxLines = 1,
                        color = if (tool == name) palette.onPrimary else palette.ink,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "Text" to Screen.TEXT, "Font" to Screen.FONT, "Image" to Screen.IMAGE,
                "Shapes" to Screen.SHAPES, "Draw" to Screen.DRAW,
                "Layers" to Screen.LAYERS, "Export" to Screen.EXPORT,
            ).forEach { (label, target) ->
                Chip(palette, label, false) { onOpen(target) }
            }
        }
        Row(
            Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = { onDocument(document.undo()) },
                enabled = document.canUndo,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Undo", color = palette.ink) }
            OutlinedButton(
                onClick = { onDocument(document.redo()) },
                enabled = document.canRedo,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Redo", color = palette.ink) }
            Button(
                onClick = onDone,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFB3271E), contentColor = Color.White,
                ),
            ) { Text("Done", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun ToolIcon(color: Color, name: String) {
    Canvas(Modifier.size(22.dp)) {
        when (name) {
            "Brush" -> {
                drawLine(color, Offset(size.width * 0.2f, size.height * 0.85f), Offset(size.width * 0.75f, size.height * 0.25f), 5f)
                drawCircle(color, size.minDimension * 0.16f, Offset(size.width * 0.82f, size.height * 0.18f))
            }
            "Eraser" -> drawRect(color, Offset(size.width * 0.15f, size.height * 0.35f), Size(size.width * 0.7f, size.height * 0.4f))
            "Fill" -> {
                drawCircle(color, size.minDimension * 0.34f, Offset(size.width / 2, size.height * 0.62f))
                drawLine(color, Offset(size.width / 2, size.height * 0.05f), Offset(size.width / 2, size.height * 0.35f), 5f)
            }
            "Pick" -> {
                drawCircle(color, size.minDimension * 0.3f, Offset(size.width / 2, size.height / 2))
                drawCircle(Color.White, size.minDimension * 0.12f, Offset(size.width / 2, size.height / 2))
            }
            else -> {
                drawLine(color, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), 4f)
                drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 4f)
            }
        }
    }
}

@Composable
private fun QuickActionIcon(palette: AppPalette, label: String) {
    Canvas(Modifier.size(24.dp)) {
        val c = palette.primary
        when (label) {
            "Blank" -> {
                drawLine(c, Offset(size.width / 2, size.height * 0.15f), Offset(size.width / 2, size.height * 0.85f), 6f)
                drawLine(c, Offset(size.width * 0.15f, size.height / 2), Offset(size.width * 0.85f, size.height / 2), 6f)
            }
            "Template" -> {
                val cell = size.minDimension / 2.4f
                drawRect(c, Offset(0f, 0f), Size(cell, cell))
                drawRect(c.copy(alpha = 0.55f), Offset(cell * 1.4f, 0f), Size(cell, cell))
                drawRect(c.copy(alpha = 0.55f), Offset(0f, cell * 1.4f), Size(cell, cell))
                drawRect(c, Offset(cell * 1.4f, cell * 1.4f), Size(cell, cell))
            }
            "Import" -> {
                drawCircle(c, size.minDimension * 0.16f, Offset(size.width * 0.72f, size.height * 0.28f))
                drawPath(Path().apply {
                    moveTo(0f, size.height); lineTo(size.width * 0.4f, size.height * 0.45f)
                    lineTo(size.width * 0.62f, size.height * 0.72f)
                    lineTo(size.width * 0.8f, size.height * 0.55f); lineTo(size.width, size.height); close()
                }, c)
            }
            else -> {
                drawCircle(c, size.minDimension * 0.42f, Offset(size.width / 2, size.height / 2))
                drawCircle(palette.panel, size.minDimension * 0.34f, Offset(size.width / 2, size.height / 2))
                drawLine(c, Offset(size.width / 2, size.height / 2), Offset(size.width / 2, size.height * 0.28f), 5f)
                drawLine(c, Offset(size.width / 2, size.height / 2), Offset(size.width * 0.68f, size.height / 2), 5f)
            }
        }
    }
}

@Composable
private fun TemplateArt(name: String, modifier: Modifier = Modifier) {
    when (name) {
        "Cat" -> PixelCat(modifier)
        "Heart" -> PixelHeart(modifier, Color(0xFFB3271E), Color(0xFFF2B183))
        else -> {
            val (rows, colors) = when (name) {
                "Hero" -> listOf(
                    "...XXXX...", "..XXXXXX..", "..XKXXKX..", "..XXXXXX..",
                    ".RRXXXXRR.", "RRRXXXXRRR", ".RR.XX.RR.", "...X..X...",
                ) to mapOf('X' to Color(0xFFF2B183), 'K' to Color(0xFF2B211C), 'R' to Color(0xFFB3271E))
                "Tree" -> listOf(
                    "....XX....", "...XXXX...", "..XXXXXX..", ".XXXXXXXX.",
                    "..XXXXXX..", "....TT....", "....TT....", "...TTTT...",
                ) to mapOf('X' to Color(0xFF3E6B4F), 'T' to Color(0xFF7A5C3E))
                "Mushroom" -> listOf(
                    "..XXXXXX..", ".XWXXXXWX.", "XXXXXXXXXX", ".XXXXXXXX.",
                    "...SSSS...", "...SKKS...", "...SSSS...", "..SSSSSS..",
                ) to mapOf('X' to Color(0xFFB3271E), 'W' to Color.White, 'S' to Color(0xFFF2B183), 'K' to Color(0xFF2B211C))
                else -> listOf(
                    "....XX....", "...XXXX...", "...XKKX...", "..XXXXXX..",
                    ".RXXXXXXR.", "RRXXXXXXRR", "...FFFF...", "..F.FF.F..",
                ) to mapOf('X' to Color(0xFFB8C0CC), 'K' to Color(0xFF2E7FC2), 'R' to Color(0xFFB3271E), 'F' to Color(0xFFFF8A3D))
            }
            Canvas(modifier) {
                val cell = size.minDimension / 10f
                rows.forEachIndexed { y, row ->
                    row.forEachIndexed { x, ch ->
                        colors[ch]?.let { drawRect(it, Offset(x * cell, y * cell), Size(cell, cell)) }
                    }
                }
            }
        }
    }
}

// ---------- 11 Export ----------

@Composable
private fun ExportScreen(
    palette: AppPalette, format: String, onFormat: (String) -> Unit,
    scale: Int, onScale: (Int) -> Unit,
    transparent: Boolean, onTransparent: (Boolean) -> Unit,
    grid: Boolean, onGrid: (Boolean) -> Unit,
    name: String, onName: (String) -> Unit,
    layerCount: Int, onExport: () -> Unit,
) {
    Column(scrollColumn(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(palette, Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PixelCat(Modifier.size(80.dp))
                Spacer(Modifier.height(8.dp))
                Text("$name.${format.lowercase()}", color = palette.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("32 × 32  •  $layerCount layers", color = palette.muted, fontSize = 13.sp)
            }
        }
        SectionLabel(palette, "Format")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("PNG", "GIF", "JPEG").forEach {
                Chip(palette, it, format == it) { onFormat(it) }
            }
        }
        SectionLabel(palette, "Scale")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 4, 8).forEach {
                Chip(palette, "${it}x", scale == it) { onScale(it) }
            }
        }
        Card(palette, Modifier.fillMaxWidth()) {
            ToggleRow(palette, "Transparent Background", transparent, onTransparent)
            ToggleRow(palette, "Include Grid", grid, onGrid)
        }
        SectionLabel(palette, "File Name")
        OutlinedTextField(
            value = name, onValueChange = onName, singleLine = true,
            suffix = { Text(".${format.lowercase()}", color = palette.muted) },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        )
        PrimaryButton(palette, "Export $format", onExport)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onExport, modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Share", color = palette.ink) }
            OutlinedButton(
                onClick = onExport, modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Save to Gallery", color = palette.ink) }
        }
    }
}

// ---------- Settings / Appearance ----------

@Composable
private fun SettingsScreen(
    palette: AppPalette, selected: ThemeOption, onSelect: (ThemeOption) -> Unit,
) {
    Column(scrollColumn(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel(palette, "Appearance")
        Text(
            "Light 3 + dark 3 themes, plus System. Pick korlei sathe sathe apply hobe.",
            color = palette.muted, fontSize = 14.sp,
        )
        ThemeOption.entries.forEach { option ->
            val isSelected = selected == option
            val swatch = option.palette ?: palette
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) palette.panel else palette.surface)
                    .border(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) palette.primary else palette.outline,
                        RoundedCornerShape(20.dp),
                    )
                    .clickable { onSelect(option) }.padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(swatch.bg, swatch.primary, swatch.panel).forEach { color ->
                            Box(
                                Modifier.size(28.dp).clip(CircleShape).background(color)
                                    .border(1.dp, palette.outline, CircleShape),
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(option.label, color = palette.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            when (option) {
                                ThemeOption.SYSTEM -> "System theme"
                                else -> "${option.group}  •  ${if (swatch.dark) "Dark theme" else "Light theme"}"
                            },
                            color = palette.muted, fontSize = 13.sp,
                        )
                    }
                    Text(
                        if (isSelected) "✓" else "○",
                        color = if (isSelected) palette.primary else palette.muted, fontSize = 22.sp,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("PixelArt Editor v1.0", color = palette.muted, fontSize = 13.sp)
    }
}

// ---------- Projects ----------

@Composable
private fun ProjectsScreen(palette: AppPalette, onOpen: () -> Unit) {
    Column(scrollColumn(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(
            Triple("Cat Portrait", "32 × 32  •  2h ago", true),
            Triple("8-Bit Heart", "48 × 48  •  May 12", false),
            Triple("Untitled_01", "32 × 32  •  Today", true),
        ).forEach { (name, meta, isCat) ->
            Card(palette, Modifier.fillMaxWidth().clickable { onOpen() }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCat) PixelCat(Modifier.size(52.dp))
                    else PixelHeart(Modifier.size(52.dp), Color(0xFFB3271E), Color(0xFFF2B183))
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(name, color = palette.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(meta, color = palette.muted, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ---------- design rendering + real export (Rem #18 7863736917) ----------

/** Render the document exactly as the editor shows it (WYSIWYG). */
private fun renderDesignBitmap(
    document: EditorDocument, photoBitmap: Bitmap?,
    moveX: Float, moveY: Float, size: Int,
    transparent: Boolean, includeGrid: Boolean,
): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val scale = size / 1080f
    fun paint(color: Argb, style: Paint.Style = Paint.Style.FILL) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toInt(); this.style = style
    }
    if (!transparent) {
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint(document.background.color))
    }
    // Pixel cat mascot, offset by the persisted Move tool position.
    run {
        val rows = listOf(
            "XX......XX", "XPX....XPX", "XXXXXXXXXX", "XXKXXXXKXX",
            "XXXXXXXXXX", "XXXXPPXXXX", ".XXXXXXXX.", ".XX.XX.XX.",
        )
        val cell = 42f * scale
        val originX = size / 2f - 5 * cell + moveX * scale * 1.1f
        val originY = size / 2f - 4 * cell + moveY * scale * 1.1f
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, c ->
                if (c != '.') {
                    val color = when (c) {
                        'K' -> 0xFF2B211C; 'P' -> 0xFFF2B183; else -> 0xFFF2A65A
                    }
                    canvas.drawRect(
                        originX + x * cell, originY + y * cell,
                        originX + (x + 1) * cell, originY + (y + 1) * cell,
                        paint(color),
                    )
                }
            }
        }
    }
    document.layers.filter { it.visible }.forEach { layer ->
        val x = layer.transform.x * scale
        val y = layer.transform.y * scale
        when (layer.kind) {
            LayerKind.TEXT -> {
                val textPaint = paint(layer.textStyle.color).apply {
                    textSize = layer.textStyle.size * scale
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(layer.text, x, y, textPaint)
            }
            LayerKind.SHAPE, LayerKind.STICKER -> {
                val fill = paint(layer.textStyle.color)
                val r = 110f * scale
                when (layer.assetRef) {
                    "circle" -> canvas.drawCircle(x, y, r, fill)
                    "rectangle" -> canvas.drawRect(x - r, y - r * 0.7f, x + r, y + r * 0.7f, fill)
                    "triangle" -> canvas.drawPath(AndroidPath().apply {
                        moveTo(x, y - r); lineTo(x + r, y + r); lineTo(x - r, y + r); close()
                    }, fill)
                    "line" -> canvas.drawLine(x - r, y + r, x + r, y - r, paint(layer.textStyle.color, Paint.Style.STROKE).apply { strokeWidth = 14f * scale })
                    "star" -> canvas.drawPath(AndroidPath().apply {
                        for (i in 0 until 10) {
                            val angle = -Math.PI / 2 + i * Math.PI / 5
                            val radius = if (i % 2 == 0) r else r * 0.45f
                            val px = x + (radius * kotlin.math.cos(angle)).toFloat()
                            val py = y + (radius * kotlin.math.sin(angle)).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }, fill)
                    else -> canvas.drawPath(AndroidPath().apply { // heart
                        moveTo(x, y + r * 0.85f)
                        cubicTo(x - r * 1.1f, y, x - r * 0.7f, y - r, x, y - r * 0.35f)
                        cubicTo(x + r * 0.7f, y - r, x + r * 1.1f, y, x, y + r * 0.85f)
                        close()
                    }, fill)
                }
            }
            LayerKind.PHOTO -> {
                val dst = RectF(x - 180f * scale, y - 180f * scale, x + 180f * scale, y + 180f * scale)
                if (photoBitmap != null) {
                    canvas.drawBitmap(photoBitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                } else {
                    canvas.drawRect(dst, paint(0xFFFBE3D3))
                    canvas.drawText(
                        "PHOTO", x, y,
                        paint(0xFF7A6A61).apply {
                            textSize = 44f * scale; textAlign = Paint.Align.CENTER
                            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        },
                    )
                }
            }
            LayerKind.DRAW -> layer.drawStrokes.forEach { stroke ->
                val strokePaint = paint(stroke.color, Paint.Style.STROKE).apply {
                    strokeWidth = stroke.width * scale
                    strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
                }
                val path = AndroidPath()
                stroke.points.forEachIndexed { index, point ->
                    if (index == 0) path.moveTo(point.x * scale, point.y * scale)
                    else path.lineTo(point.x * scale, point.y * scale)
                }
                canvas.drawPath(path, strokePaint)
            }
        }
    }
    if (includeGrid) {
        val gridPaint = paint(0x33000000, Paint.Style.STROKE).apply { strokeWidth = 1f }
        val step = size / 32f
        for (i in 1 until 32) {
            canvas.drawLine(i * step, 0f, i * step, size.toFloat(), gridPaint)
            canvas.drawLine(0f, i * step, size.toFloat(), i * step, gridPaint)
        }
    }
    return bitmap
}

/** Write a real PNG/JPEG file to Pictures/PixelArt via MediaStore. */
private fun exportDesign(
    context: Context, document: EditorDocument, photoBitmap: Bitmap?,
    moveX: Float, moveY: Float, name: String, format: String, scaleFactor: Int,
    transparent: Boolean, includeGrid: Boolean,
): String {
    val size = 1080 * scaleFactor.coerceIn(1, 4) / 4 * 4 // cap render at 1080*scale/… keep sane
    val renderSize = (270 * scaleFactor).coerceIn(270, 2160)
    val bitmap = renderDesignBitmap(document, photoBitmap, moveX, moveY, renderSize, transparent, includeGrid)
    val isJpeg = format.equals("JPEG", ignoreCase = true)
    val ext = if (isJpeg) "jpg" else "png"
    val fileName = "${name.ifBlank { "Untitled_01" }}.$ext"
    val mime = if (isJpeg) "image/jpeg" else "image/png"
    return runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PixelArt")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("MediaStore insert failed")
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(
                if (isJpeg) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG,
                95, out,
            )
        } ?: error("openOutputStream failed")
        val gifNote = if (format.equals("GIF", ignoreCase = true)) " (GIF animation na, PNG save hoise)" else ""
        "Exported: Pictures/PixelArt/$fileName ${renderSize}x$renderSize$gifNote"
    }.getOrElse { "Export failed: ${it.message}" }
}
