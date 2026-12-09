package com.iadigital.studio

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.ImageView
import android.widget.FrameLayout
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val StudioBackground = Color(0xFF090A12)
private val StudioSurface = Color(0xFF171927)
private val StudioViolet = Color(0xFF9B7BFF)
private val StudioCyan = Color(0xFF56D9E8)

/** Maps physical LEFT/RIGHT alignment using the paragraph's base direction. */
internal fun resolvePhotoTextParagraphAlignment(alignment: String, text: String): String {
    if (alignment.equals("CENTER", ignoreCase = true) || text.isBlank()) return "CENTER"
    val isRtl = !java.text.Bidi(text, java.text.Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT).baseIsLeftToRight()
    return when (alignment.uppercase()) {
        "LEFT" -> if (isRtl) "OPPOSITE" else "NORMAL"
        "RIGHT" -> if (isRtl) "NORMAL" else "OPPOSITE"
        else -> "CENTER"
    }
}

/** Accepts #RRGGBB or #AARRGGBB while keeping incomplete user input unapplied. */
internal fun normalizePhotoTextColorInput(value: String): String? {
    val hex = value.trim().removePrefix("#")
    if (!hex.matches(Regex("(?i)[0-9a-f]{6}([0-9a-f]{2})?"))) return null
    return if (hex.length == 6) "#FF${hex.uppercase()}" else "#${hex.uppercase()}"
}

internal data class MediaAsset(
    val uri: Uri,
    val name: String,
    val mimeType: String?
) {
    val isVideo: Boolean get() = mimeType?.startsWith("video/") == true
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = StudioBackground,
                    surface = StudioSurface,
                    primary = StudioViolet,
                    secondary = StudioCyan
                )
            ) {
                StudioApp()
            }
        }
    }
}

@Composable
private fun StudioApp() {
    val context = LocalContext.current
    val assets = remember { mutableStateListOf<MediaAsset>().apply { addAll(MediaSessionStore.restore(context)) } }
    val screen = remember { mutableStateOf("home") }
    val message = remember { mutableStateOf("Choose media to begin editing on your device.") }
    val editingAsset = remember { mutableStateOf<MediaAsset?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        addSelectedMedia(context, uris, assets)
        if (uris.isNotEmpty()) {
            screen.value = "workspace"
            message.value = "${uris.size} image(s) added to your studio."
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        addSelectedMedia(context, uris, assets)
        if (uris.isNotEmpty()) {
            screen.value = "workspace"
            message.value = "${uris.size} video(s) added to your studio."
        }
    }

    if (screen.value == "timeline") {
        VideoTimelineScreen(assets.filter { it.isVideo }, onBack = { screen.value = "workspace" })
    } else if (screen.value == "editor" && editingAsset.value != null) {
        PhotoEditorScreen(asset = editingAsset.value!!, onBack = { screen.value = "workspace" })
    } else if (screen.value == "videoEditor" && editingAsset.value != null) {
        VideoEditorScreen(asset = editingAsset.value!!, onBack = { screen.value = "workspace" })
    } else if (screen.value == "workspace") {
        WorkspaceScreen(
            assets = assets,
            message = message.value,
            onBack = { screen.value = "home" },
            onEditPhoto = { asset -> editingAsset.value = asset; screen.value = "editor" },
            onEditVideo = { asset -> editingAsset.value = asset; screen.value = "videoEditor" },
            onTimeline = { screen.value = "timeline" },
            onRemoveAsset = { asset ->
                assets.removeAll { it.uri == asset.uri }
                PhotoEditProjectStore.remove(context, asset.uri)
                VideoEditProjectStore.remove(context, asset.uri)
                MediaSessionStore.save(context, assets)
                message.value = "Media and its edit settings removed from this session."
            },
            onAddPhotos = {
                imagePicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onAddVideos = {
                videoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            }
        )
    } else {
        StudioHome(
            projectCount = assets.size,
            onPhoto = {
                imagePicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onVideo = {
                videoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            },
            onProjects = { screen.value = "workspace" }
        )
    }
}

private fun addSelectedMedia(
    context: Context,
    uris: List<Uri>,
    assets: MutableList<MediaAsset>
) {
    uris.forEach { uri ->
        MediaSessionStore.retainReadPermission(context, uri)
        if (assets.none { it.uri == uri }) {
            val mime = context.contentResolver.getType(uri)
            val name = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                        } else null
                    }
            }.getOrNull() ?: if (mime?.startsWith("video/") == true) "Video" else "Photo"
            assets.add(MediaAsset(uri, name, mime))
        }
    }
    MediaSessionStore.save(context, assets)
}

@Composable
private fun StudioHome(
    projectCount: Int,
    onPhoto: () -> Unit,
    onVideo: () -> Unit,
    onProjects: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = StudioBackground) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF17152B), StudioBackground, Color(0xFF080D17))
                    )
                )
                .padding(horizontal = 22.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("IA DIGITAL", color = StudioCyan, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("Studio", color = Color.White, fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold)
                }
                Icon(Icons.Rounded.Tune, contentDescription = "Settings",
                    tint = Color.White, modifier = Modifier.size(26.dp))
            }

            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF24213D)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF45316F), Color(0xFF202C4A), Color(0xFF153C4A))
                            )
                        )
                        .padding(22.dp)
                ) {
                    Text("YOUR CREATIVE SPACE", color = StudioCyan, fontSize = 11.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Make every frame\nlook extraordinary.",
                        color = Color.White, fontSize = 25.sp, lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Professional tools. Your device. Your creativity.",
                        color = Color(0xFFD4D2E5), fontSize = 13.sp)
                }
            }

            Text("CREATE NEW", color = Color(0xFFAAA9BD), fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 2.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioToolCard(
                    modifier = Modifier.weight(1f),
                    title = "Photo Editor",
                    subtitle = "Choose images",
                    icon = { Icon(Icons.Rounded.Photo, null, tint = StudioViolet, modifier = Modifier.size(27.dp)) },
                    onClick = onPhoto
                )
                StudioToolCard(
                    modifier = Modifier.weight(1f),
                    title = "Video Editor",
                    subtitle = "Choose videos",
                    icon = { Icon(Icons.Rounded.Movie, null, tint = StudioCyan, modifier = Modifier.size(27.dp)) },
                    onClick = onVideo
                )
            }

            Text("QUICK TOOLS", color = Color(0xFFAAA9BD), fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 2.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioToolCard(
                    modifier = Modifier.weight(1f),
                    title = "Crop",
                    subtitle = "Photo workspace",
                    icon = { Icon(Icons.Rounded.Crop, null, tint = StudioCyan, modifier = Modifier.size(25.dp)) },
                    onClick = onPhoto
                )
                StudioToolCard(
                    modifier = Modifier.weight(1f),
                    title = "Effects",
                    subtitle = "Photo workspace",
                    icon = { Icon(Icons.Rounded.AutoFixHigh, null, tint = StudioViolet, modifier = Modifier.size(25.dp)) },
                    onClick = onPhoto
                )
            }

            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onProjects)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Collections, null, tint = Color(0xFF77778D),
                    modifier = Modifier.size(16.dp))
                Text(
                    "  $projectCount media item(s) in this session — open studio",
                    color = Color(0xFFAAA9BD), fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun WorkspaceScreen(
    assets: List<MediaAsset>,
    message: String,
    onBack: () -> Unit,
    onEditPhoto: (MediaAsset) -> Unit,
    onEditVideo: (MediaAsset) -> Unit,
    onTimeline: () -> Unit,
    onRemoveAsset: (MediaAsset) -> Unit,
    onAddPhotos: () -> Unit,
    onAddVideos: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column {
                Text("Studio Workspace", color = Color.White, fontSize = 22.sp,
                    fontWeight = FontWeight.Bold)
                Text(message, color = Color(0xFFAAA9BD), fontSize = 12.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(vertical = 14.dp)) {
            Button(onClick = onAddPhotos, colors = ButtonDefaults.buttonColors(containerColor = StudioViolet)) {
                Icon(Icons.Rounded.AddPhotoAlternate, null)
                Text("  Add photos")
            }
            Button(onClick = onAddVideos, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF24515A))) {
                Icon(Icons.Rounded.Movie, null)
                Text("  Add videos")
            }
        }
        Button(
            onClick = onTimeline,
            enabled = assets.any { it.isVideo },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30304B))
        ) { Text("Open multi-clip timeline") }

        if (assets.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Your selected photos and videos will appear here.",
                    color = Color(0xFF9293A8))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(assets, key = { it.uri.toString() }) { asset ->
                    MediaCard(asset, onClick = { if (asset.isVideo) onEditVideo(asset) else onEditPhoto(asset) }, onRemove = { onRemoveAsset(asset) })
                }
            }
        }
    }
}

@Composable
private fun MediaCard(asset: MediaAsset, onClick: () -> Unit, onRemove: () -> Unit) {
    Card(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurface)
    ) {
        Column {
            if (asset.isVideo) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.15f)
                        .background(Color(0xFF202B40)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Movie, contentDescription = "Video",
                        tint = StudioCyan, modifier = Modifier.size(42.dp))
                }
            } else {
                AndroidView(
                    factory = { context ->
                        ImageView(context).apply {
                            scaleType = ImageView.ScaleType.CENTER_CROP
                        }
                    },
                    update = { imageView ->
                        imageView.setImageURI(asset.uri)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.15f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = asset.name,
                    color = Color.White,
                    fontSize = 12.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).padding(vertical = 7.dp)
                )
                IconButton(onClick = onRemove, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove from session",
                        tint = Color(0xFFAAA9BD), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun StudioToolCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(112.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(15.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(contentAlignment = Alignment.Center) { icon() }
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, color = Color(0xFF9293A8), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun PhotoEditorScreen(asset: MediaAsset, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val savedProject = remember(asset.uri) { PhotoEditProjectStore.load(context, asset.uri) }
    val overlays = remember(asset.uri) {
        mutableStateListOf<PhotoOverlayLayer>().apply { addAll(savedProject.overlays) }
    }
    val selectedOverlayId = remember(asset.uri) {
        mutableStateOf(savedProject.overlays.lastOrNull()?.id)
    }
    val selectedLayerKey = remember(asset.uri) {
        mutableStateOf(savedProject.overlays.lastOrNull()?.id?.let { "overlay:$it" })
    }
    val selectedLayerKeys = remember(asset.uri) { mutableStateOf<Set<String>>(emptySet()) }
    val layerOrder = remember(asset.uri) {
        mutableStateListOf<String>().apply {
            // Keep the saved bottom-to-top order, but discard stale/duplicate keys
            // and restore any layers missing from older or partially saved projects.
            val validKeys = buildSet {
                savedProject.brushStrokes.forEach { add("stroke:${it.id}") }
                savedProject.shapes.forEach { add("shape:${it.id}") }
                savedProject.overlays.forEach { add("overlay:${it.id}") }
            }
            val restoredKeys = savedProject.layerOrder.filter { it in validKeys }.distinct()
            addAll(restoredKeys)
            savedProject.brushStrokes.forEach {
                val key = "stroke:${it.id}"
                if (key !in this) add(key)
            }
            savedProject.shapes.forEach {
                val key = "shape:${it.id}"
                if (key !in this) add(key)
            }
            savedProject.overlays.forEach {
                val key = "overlay:${it.id}"
                if (key !in this) add(key)
            }
        }
    }
    val brushStrokes = remember(asset.uri) {
        mutableStateListOf<PhotoBrushStroke>().apply { addAll(savedProject.brushStrokes) }
    }
    val photoShapes = remember(asset.uri) {
        mutableStateListOf<PhotoShapeLayer>().apply { addAll(savedProject.shapes) }
    }
    val photoMaskState = remember(asset.uri) { mutableStateOf(savedProject.mask) }
    LaunchedEffect(layerOrder.toList()) {
        selectedLayerKeys.value = PhotoLayerSelection.prune(selectedLayerKeys.value, layerOrder)
    }
    LaunchedEffect(asset.uri) {
        val currentSelectionIsEditable = when {
            selectedLayerKey.value?.startsWith("overlay:") == true ->
                overlays.any { "overlay:${it.id}" == selectedLayerKey.value && it.visible && !it.locked }
            selectedLayerKey.value?.startsWith("shape:") == true ->
                photoShapes.any { "shape:${it.id}" == selectedLayerKey.value && it.visible && !it.locked }
            selectedLayerKey.value?.startsWith("stroke:") == true ->
                brushStrokes.any { "stroke:${it.id}" == selectedLayerKey.value && it.visible && !it.locked }
            else -> false
        }
        if (!currentSelectionIsEditable) {
            val topmostAvailable = layerOrder.asReversed().firstOrNull { key ->
                when {
                    key.startsWith("overlay:") -> overlays.any { "overlay:${it.id}" == key && it.visible && !it.locked }
                    key.startsWith("shape:") -> photoShapes.any { "shape:${it.id}" == key && it.visible && !it.locked }
                    key.startsWith("stroke:") -> brushStrokes.any { "stroke:${it.id}" == key && it.visible && !it.locked }
                    else -> false
                }
            }
            selectedLayerKey.value = topmostAvailable
            selectedOverlayId.value = topmostAvailable?.takeIf { it.startsWith("overlay:") }?.removePrefix("overlay:")
        }
    }
    val shapeMode = remember(asset.uri) { mutableStateOf("free") }
    val brushEnabled = remember(asset.uri) { mutableStateOf(false) }
    val brushEraser = remember(asset.uri) { mutableStateOf(false) }
    val brushColor = remember(asset.uri) { mutableStateOf("#FFFFFFFF") }
    val brushWidth = remember(asset.uri) { mutableStateOf(0.008f) }
    val eraserWidth = remember(asset.uri) { mutableStateOf(0.018f) }
    val brushOpacity = remember(asset.uri) { mutableStateOf(1f) }
    val maskEditing = remember(asset.uri) { mutableStateOf(false) }
    val maskStrokeMode = remember(asset.uri) { mutableStateOf(PhotoMaskStroke.HIDE) }
    val overlayInput = remember(asset.uri) { mutableStateOf("") }
    val brightness = remember(asset.uri) { mutableStateOf(savedProject.brightness) }
    val contrast = remember(asset.uri) { mutableStateOf(savedProject.contrast) }
    val saturation = remember(asset.uri) { mutableStateOf(savedProject.saturation) }
    val temperature = remember(asset.uri) { mutableStateOf(savedProject.temperature) }
    val tint = remember(asset.uri) { mutableStateOf(savedProject.tint) }
    val hue = remember(asset.uri) { mutableStateOf(savedProject.hue) }
    val vignette = remember(asset.uri) { mutableStateOf(savedProject.vignette) }
    val shadows = remember(asset.uri) { mutableStateOf(savedProject.shadows) }
    val highlights = remember(asset.uri) { mutableStateOf(savedProject.highlights) }
    val vibrance = remember(asset.uri) { mutableStateOf(savedProject.vibrance) }
    val exposure = remember(asset.uri) { mutableStateOf(savedProject.exposure) }
    val exportFormat = remember(asset.uri) { mutableStateOf(savedProject.exportFormat) }
    val jpegQuality = remember(asset.uri) { mutableStateOf(savedProject.jpegQuality) }
    val rotation = remember(asset.uri) { mutableStateOf(savedProject.rotation) }
    val cropRatio = remember(asset.uri) { mutableStateOf(savedProject.cropRatio) }
    val cropOffsetX = remember(asset.uri) { mutableStateOf(savedProject.cropOffsetX) }
    val cropOffsetY = remember(asset.uri) { mutableStateOf(savedProject.cropOffsetY) }
    val filterPreset = remember(asset.uri) { mutableStateOf(savedProject.filterPreset) }
    val flipHorizontal = remember(asset.uri) { mutableStateOf(savedProject.flipHorizontal) }
    val flipVertical = remember(asset.uri) { mutableStateOf(savedProject.flipVertical) }
    val status = remember(asset.uri) { mutableStateOf("Edits are saved automatically. Original image remains unchanged.") }
    val photoHistory = remember(asset.uri) { PhotoEditHistory(savedProject) }
    val historyRevision = remember(asset.uri) { mutableStateOf(0) }
    val canUndoPhotoEdit = remember(historyRevision.value) { photoHistory.canUndo }
    val canRedoPhotoEdit = remember(historyRevision.value) { photoHistory.canRedo }
    val applyHistorySnapshot: (PhotoEditProject) -> Unit = { snapshot ->
        brightness.value = snapshot.brightness
        contrast.value = snapshot.contrast
        saturation.value = snapshot.saturation
        temperature.value = snapshot.temperature
        tint.value = snapshot.tint
        hue.value = snapshot.hue
        vignette.value = snapshot.vignette
        shadows.value = snapshot.shadows
        highlights.value = snapshot.highlights
        vibrance.value = snapshot.vibrance
        exposure.value = snapshot.exposure
        rotation.value = snapshot.rotation
        cropRatio.value = snapshot.cropRatio
        cropOffsetX.value = snapshot.cropOffsetX
        cropOffsetY.value = snapshot.cropOffsetY
        filterPreset.value = snapshot.filterPreset
        flipHorizontal.value = snapshot.flipHorizontal
        flipVertical.value = snapshot.flipVertical
        exportFormat.value = snapshot.exportFormat
        jpegQuality.value = snapshot.jpegQuality
        overlays.clear()
        overlays.addAll(snapshot.overlays)
        brushStrokes.clear()
        brushStrokes.addAll(snapshot.brushStrokes)
        photoShapes.clear()
        photoShapes.addAll(snapshot.shapes)
        photoMaskState.value = snapshot.mask
        layerOrder.clear()
        layerOrder.addAll(snapshot.layerOrder)
        val restoredSelection = layerOrder.asReversed().firstOrNull { key ->
            when {
                key.startsWith("overlay:") -> overlays.any { "overlay:${it.id}" == key && it.visible && !it.locked }
                key.startsWith("shape:") -> photoShapes.any { "shape:${it.id}" == key && it.visible && !it.locked }
                key.startsWith("stroke:") -> brushStrokes.any { "stroke:${it.id}" == key && it.visible && !it.locked }
                else -> false
            }
        }
        selectedLayerKey.value = restoredSelection
        selectedOverlayId.value = restoredSelection?.takeIf { it.startsWith("overlay:") }?.removePrefix("overlay:")
    }
    LaunchedEffect(
        asset.uri, brightness.value, contrast.value, saturation.value,
        temperature.value, tint.value, hue.value, vignette.value, shadows.value, highlights.value, vibrance.value, exposure.value,
        rotation.value, cropRatio.value, cropOffsetX.value, cropOffsetY.value, filterPreset.value,
        flipHorizontal.value, flipVertical.value, exportFormat.value, jpegQuality.value, overlays.toList(), brushStrokes.toList(), photoShapes.toList(), layerOrder.toList(), photoMaskState.value
    ) {
        val snapshot = PhotoEditProject(
                brightness = brightness.value,
                contrast = contrast.value,
                saturation = saturation.value,
                temperature = temperature.value,
                tint = tint.value,
                hue = hue.value,
                vignette = vignette.value,
                shadows = shadows.value,
                highlights = highlights.value,
                vibrance = vibrance.value,
                exposure = exposure.value,
                rotation = rotation.value,
                cropRatio = cropRatio.value,
                cropOffsetX = cropOffsetX.value,
                cropOffsetY = cropOffsetY.value,
                filterPreset = filterPreset.value,
                flipHorizontal = flipHorizontal.value,
                flipVertical = flipVertical.value,
                exportFormat = exportFormat.value,
                jpegQuality = jpegQuality.value,
                overlays = overlays.toList(),
                brushStrokes = brushStrokes.toList(),
                shapes = photoShapes.toList(),
                layerOrder = layerOrder.toList(),
                mask = photoMaskState.value
            )
        // Persist every preview change immediately, but coalesce rapid slider
        // movements into one undo step after the user pauses editing.
        PhotoEditProjectStore.save(context, asset.uri, snapshot)
        delay(350)
        if (photoHistory.record(snapshot)) historyRevision.value++
    }
    val saving = remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(StudioBackground).verticalScroll(rememberScrollState()).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White) }
            Text("Photo Editor", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    photoHistory.undo()?.let {
                        applyHistorySnapshot(it)
                        historyRevision.value++
                    }
                },
                enabled = canUndoPhotoEdit
            ) { Text("Undo", color = if (canUndoPhotoEdit) Color.White else Color.Gray) }
            Button(
                onClick = {
                    photoHistory.redo()?.let {
                        applyHistorySnapshot(it)
                        historyRevision.value++
                    }
                },
                enabled = canRedoPhotoEdit
            ) { Text("Redo", color = if (canRedoPhotoEdit) Color.White else Color.Gray) }
        }
        AndroidView(factory = { ctx ->
            FrameLayout(ctx).apply {
                addView(TonePreviewImageView(ctx, asset.uri).apply { scaleType = ImageView.ScaleType.FIT_CENTER },
                    FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
                addView(VignetteOverlayView(ctx),
                    FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
                addView(PhotoBrushView(ctx),
                    FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            }
        }, update = { frame ->
            val image = frame.getChildAt(0) as ImageView
            (image as TonePreviewImageView).updateEditorPreview(
                shadows.value, highlights.value, vibrance.value,
                rotation.value, cropRatio.value, cropOffsetX.value, cropOffsetY.value,
                flipHorizontal.value, flipVertical.value,
                photoMaskState.value
            )
            image.rotation = 0f
            image.scaleX = 1f
            image.scaleY = 1f
            image.colorFilter = android.graphics.ColorMatrixColorFilter(editorMatrix(brightness.value, contrast.value, saturation.value, filterPreset.value, temperature.value, tint.value, hue.value, exposure.value))
            (frame.getChildAt(1) as VignetteOverlayView).intensity = vignette.value
            val brushView = frame.getChildAt(2) as PhotoBrushView
            brushView.setBrushState(
                enabled = brushEnabled.value,
                color = applyBrushOpacity(brushColor.value, brushOpacity.value),
                strokeWidth = if (brushEraser.value) eraserWidth.value else brushWidth.value,
                eraser = brushEraser.value,
                imageWidth = image.drawable?.intrinsicWidth ?: 0,
                imageHeight = image.drawable?.intrinsicHeight ?: 0,
                strokes = brushStrokes.toList(),
                shapes = photoShapes.toList(),
                overlays = overlays.toList(),
                layerOrder = layerOrder.toList(),
                selectedLayerKey = selectedLayerKey.value,
                onLayerSelected = { key ->
                    selectedLayerKey.value = key
                    selectedOverlayId.value = key?.takeIf { it.startsWith("overlay:") }?.removePrefix("overlay:")
                },
                onShapeUpdated = { updated ->
                    val index = photoShapes.indexOfFirst { it.id == updated.id }
                    if (index >= 0 && !photoShapes[index].locked) photoShapes[index] = updated
                },
                onStrokeUpdated = { updated ->
                    val index = brushStrokes.indexOfFirst { it.id == updated.id }
                    if (index >= 0 && !brushStrokes[index].locked) brushStrokes[index] = updated
                },
                backdrop = if (frame.width > 0 && frame.height > 0) {
                    android.graphics.Bitmap.createBitmap(
                        frame.width, frame.height, android.graphics.Bitmap.Config.ARGB_8888
                    ).also { bitmap ->
                        val backdropCanvas = android.graphics.Canvas(bitmap)
                        image.draw(backdropCanvas)
                        frame.getChildAt(1).draw(backdropCanvas)
                    }
                } else null,
                shapeMode = shapeMode.value,
                onStrokeFinished = { stroke ->
                    if (maskEditing.value) {
                        val mask = photoMaskState.value
                        if (mask.strokes.size < PhotoMaskOperations.MAX_STROKES) {
                            val maskStroke = PhotoMaskStroke(
                                points = stroke.points,
                                radius = (stroke.width / 2f).coerceIn(0.001f, 0.25f),
                                opacity = brushOpacity.value,
                                mode = maskStrokeMode.value
                            )
                            photoMaskState.value = mask.copy(
                                strokes = mask.strokes + PhotoMaskOperations.sanitize(
                                    PhotoLayerMask(strokes = listOf(maskStroke))
                                ).strokes
                            )
                        }
                    } else if (brushStrokes.size < 100) {
                        brushStrokes.add(stroke)
                        layerOrder.add("stroke:${stroke.id}")
                    }
                },
                onShapeFinished = { shape ->
                    if (photoShapes.size < 100) {
                        photoShapes.add(shape)
                        layerOrder.add("shape:${shape.id}")
                    }
                },
                renderLayers = true
            )
            while (frame.childCount > 3) frame.removeViewAt(frame.childCount - 1)
            layerOrder.filter { it.startsWith("overlay:") }.forEach { key ->
                val layer = overlays.firstOrNull { "overlay:${it.id}" == key && it.visible }
                    ?: return@forEach
                val label = android.widget.TextView(frame.context).apply {
                    text = truncatePhotoOverlayText(layer.text)
                    textSize = (22f * layer.scale).coerceIn(11f, 66f)
                    this.rotation = layer.rotation
                    setTextColor(android.graphics.Color.parseColor(layer.color))
                    typeface = resolvePhotoTypeface(frame.context, layer.fontFamily, layer.kind, layer.textStyle)
                    gravity = when (layer.textAlignment) {
                        "LEFT" -> android.view.Gravity.CENTER_VERTICAL or android.view.Gravity.LEFT
                        "RIGHT" -> android.view.Gravity.CENTER_VERTICAL or android.view.Gravity.RIGHT
                        else -> android.view.Gravity.CENTER
                    }
                    maxWidth = (frame.width * 0.84f).toInt().coerceAtLeast(1)
                    setShadowLayer(5f, 1f, 2f, android.graphics.Color.BLACK)
                    maxLines = 4
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setTextColor(android.graphics.Color.TRANSPARENT)
                    setShadowLayer(0f, 0f, 0f, android.graphics.Color.TRANSPARENT)
                    isClickable = true
                }
                val params = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    android.view.Gravity.CENTER
                )
                label.translationX = (layer.x.coerceIn(0f, 1f) - 0.5f) * frame.width
                label.translationY = (layer.y.coerceIn(0f, 1f) - 0.5f) * frame.height
                var dragStartRawX = 0f
                var dragStartRawY = 0f
                var dragStartLayerX = layer.x
                var dragStartLayerY = layer.y
                var draggedLayerX = layer.x
                var draggedLayerY = layer.y
                var dragStarted = false
                val touchSlop = android.view.ViewConfiguration.get(context).scaledTouchSlop
                label.setOnTouchListener { view, event ->
                    if (layer.locked) {
                        if (event.actionMasked == android.view.MotionEvent.ACTION_UP) {
                            selectedOverlayId.value = layer.id
                            selectedLayerKey.value = "overlay:${layer.id}"
                            view.performClick()
                        }
                        return@setOnTouchListener true
                    }
                    when (event.actionMasked) {
                        android.view.MotionEvent.ACTION_DOWN -> {
                            dragStartRawX = event.rawX
                            dragStartRawY = event.rawY
                            dragStartLayerX = layer.x
                            dragStartLayerY = layer.y
                            draggedLayerX = layer.x
                            draggedLayerY = layer.y
                            dragStarted = false
                            frame.parent?.requestDisallowInterceptTouchEvent(true)
                            true
                        }
                        android.view.MotionEvent.ACTION_MOVE -> {
                            val deltaX = event.rawX - dragStartRawX
                            val deltaY = event.rawY - dragStartRawY
                            if (!dragStarted && deltaX * deltaX + deltaY * deltaY >= touchSlop * touchSlop) {
                                dragStarted = true
                            }
                            if (dragStarted && frame.width > 0 && frame.height > 0) {
                                draggedLayerX = (dragStartLayerX + deltaX / frame.width).coerceIn(0f, 1f)
                                draggedLayerY = (dragStartLayerY + deltaY / frame.height).coerceIn(0f, 1f)
                                view.translationX = (draggedLayerX - 0.5f) * frame.width
                                view.translationY = (draggedLayerY - 0.5f) * frame.height
                            }
                            true
                        }
                        android.view.MotionEvent.ACTION_UP -> {
                            selectedOverlayId.value = layer.id
                            selectedLayerKey.value = "overlay:${layer.id}"
                            if (dragStarted) {
                                val currentIndex = overlays.indexOfFirst { it.id == layer.id }
                                if (currentIndex >= 0) {
                                    overlays[currentIndex] = overlays[currentIndex].copy(x = draggedLayerX, y = draggedLayerY)
                                }
                            }
                            dragStarted = false
                            frame.parent?.requestDisallowInterceptTouchEvent(false)
                            view.performClick()
                            true
                        }
                        android.view.MotionEvent.ACTION_CANCEL -> {
                            view.translationX = (dragStartLayerX - 0.5f) * frame.width
                            view.translationY = (dragStartLayerY - 0.5f) * frame.height
                            dragStarted = false
                            frame.parent?.requestDisallowInterceptTouchEvent(false)
                            true
                        }
                        else -> false
                    }
                }
                frame.addView(label, params)
            }
        }, modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(18.dp)))
        Text("Drawing & retouch", color = StudioCyan, fontWeight = FontWeight.Bold)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            Button(
                onClick = {
                    val enableMask = !maskEditing.value
                    maskEditing.value = enableMask
                    shapeMode.value = "free"
                    brushEraser.value = false
                    brushEnabled.value = enableMask
                    if (enableMask) brushColor.value = "#FFFF4968"
                },
                colors = ButtonDefaults.buttonColors(containerColor = if (maskEditing.value) StudioViolet else StudioSurface)
            ) { Text(if (maskEditing.value) "Mask brush ON" else "Photo mask") }
            Button(
                enabled = maskEditing.value,
                onClick = { maskStrokeMode.value = PhotoMaskStroke.HIDE },
                colors = ButtonDefaults.buttonColors(containerColor = if (maskStrokeMode.value == PhotoMaskStroke.HIDE) Color(0xFF9B4358) else StudioSurface)
            ) { Text("Hide") }
            Button(
                enabled = maskEditing.value,
                onClick = { maskStrokeMode.value = PhotoMaskStroke.REVEAL },
                colors = ButtonDefaults.buttonColors(containerColor = if (maskStrokeMode.value == PhotoMaskStroke.REVEAL) Color(0xFF267D88) else StudioSurface)
            ) { Text("Reveal") }
            Button(
                enabled = maskEditing.value && photoMaskState.value.strokes.isNotEmpty(),
                onClick = { photoMaskState.value = PhotoMaskOperations.removeLastStroke(photoMaskState.value) }
            ) { Text("Undo stroke") }
            Button(
                enabled = photoMaskState.value.strokes.isNotEmpty(),
                onClick = { photoMaskState.value = photoMaskState.value.copy(strokes = emptyList()) }
            ) { Text("Clear mask") }
            Button(
                enabled = photoMaskState.value.strokes.isNotEmpty(),
                onClick = { photoMaskState.value = photoMaskState.value.copy(inverted = !photoMaskState.value.inverted) }
            ) { Text(if (photoMaskState.value.inverted) "Invert: ON" else "Invert") }
        }
        if (maskEditing.value) {
            Text("Mask brush size: ${(brushWidth.value * 1000).toInt()}", color = Color.White, fontSize = 12.sp)
            Slider(value = brushWidth.value, onValueChange = { brushWidth.value = it }, valueRange = 0.004f..0.12f)
            Text("Mask opacity: ${(brushOpacity.value * 100).toInt()}%", color = Color.White, fontSize = 12.sp)
            Slider(value = brushOpacity.value, onValueChange = { brushOpacity.value = it }, valueRange = 0.05f..1f)
            Text("Edge softness: ${(photoMaskState.value.feather * 1000).toInt()}%", color = Color.White, fontSize = 12.sp)
            Slider(
                value = photoMaskState.value.feather,
                onValueChange = { photoMaskState.value = photoMaskState.value.copy(feather = it) },
                valueRange = 0f..0.08f
            )
            Text("Transparent mask output is preserved in PNG. JPEG cannot store transparency.", color = StudioCyan, fontSize = 11.sp)
        }
        Text("Shape tool", color = Color.White, fontSize = 12.sp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            listOf("free" to "Freehand", "line" to "Line", "rect" to "Rectangle", "ellipse" to "Ellipse").forEach { (mode, label) ->
                Button(
                    enabled = !maskEditing.value,
                    onClick = { shapeMode.value = mode; brushEraser.value = false; brushEnabled.value = true },
                    colors = ButtonDefaults.buttonColors(containerColor = if (shapeMode.value == mode) StudioViolet else StudioSurface),
                    modifier = Modifier.width(112.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) { Text(label, fontSize = 11.sp, maxLines = 1) }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            Button(
                enabled = !maskEditing.value,
                onClick = { brushEnabled.value = !brushEnabled.value },
                colors = ButtonDefaults.buttonColors(containerColor = if (brushEnabled.value) StudioViolet else StudioSurface),
                modifier = Modifier.width(150.dp)
            ) { Text(if (brushEnabled.value) "Drawing ON" else "Draw on photo") }
            Button(
                enabled = !maskEditing.value,
                onClick = { brushEraser.value = !brushEraser.value },
                colors = ButtonDefaults.buttonColors(containerColor = if (brushEraser.value) Color(0xFFB05A67) else StudioSurface),
                modifier = Modifier.width(112.dp)
            ) { Text(if (brushEraser.value) "Eraser ON" else "Eraser") }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            Button(
                enabled = brushStrokes.any { !it.locked },
                onClick = {
                    val removableIndex = brushStrokes.indexOfLast { !it.locked }
                    if (removableIndex >= 0) brushStrokes.removeAt(removableIndex)
                },
                modifier = Modifier.width(132.dp)
            ) { Text("Undo stroke") }
            Button(
                enabled = brushStrokes.any { !it.locked },
                onClick = { brushStrokes.removeAll { !it.locked } },
                modifier = Modifier.width(132.dp)
            ) { Text("Clear strokes") }
        }
        if (shapeMode.value != "free") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                Button(
                    enabled = photoShapes.isNotEmpty(),
                    onClick = { photoShapes.removeAt(photoShapes.lastIndex) },
                    modifier = Modifier.width(132.dp)
                ) { Text("Undo shape") }
                Button(
                    enabled = photoShapes.isNotEmpty(),
                    onClick = { photoShapes.clear() },
                    modifier = Modifier.width(132.dp)
                ) { Text("Clear shapes") }
            }
        }
        Text(if (shapeMode.value == "free") "Brush color" else "Shape color", color = Color.White, fontSize = 12.sp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            listOf("#FFFFFFFF", "#FFFF5252", "#FFFFD740", "#FF40C4FF", "#FF69F0AE").forEach { color ->
                Button(
                    onClick = { brushColor.value = color },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(android.graphics.Color.parseColor(color))),
                    modifier = Modifier.width(52.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp)
                ) { Text(if (brushColor.value == color) "✓" else " ") }
            }
        }
        Text(
            when {
                brushEraser.value -> "Eraser size"
                shapeMode.value != "free" -> "Shape outline width"
                else -> "Brush size"
            },
            color = Color.White,
            fontSize = 12.sp
        )
        Slider(
            value = if (brushEraser.value) eraserWidth.value else brushWidth.value,
            onValueChange = { if (brushEraser.value) eraserWidth.value = it else brushWidth.value = it },
            valueRange = 0.002f..0.05f
        )
        if (!brushEraser.value && shapeMode.value == "free") {
            Text("Brush opacity · ${(brushOpacity.value * 100f).toInt()}%", color = Color.White, fontSize = 12.sp)
            Slider(value = brushOpacity.value, onValueChange = { brushOpacity.value = it }, valueRange = 0.05f..1f)
        }
        Text(
            if (shapeMode.value == "free") "Draw directly over the preview." else "Drag on the photo to create the selected shape.",
            color = Color(0xFFAAA9BD),
            fontSize = 11.sp
        )
        Text("Unified layers · ${overlays.size + photoShapes.size + brushStrokes.size}", color = StudioCyan, fontWeight = FontWeight.Bold)
        TextField(
            value = overlayInput.value,
            onValueChange = { overlayInput.value = it.take(120) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Write text for your photo") }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = overlayInput.value.isNotBlank() && overlays.size < 40,
                onClick = {
                    val layer = PhotoOverlayLayer(text = overlayInput.value.trim())
                    overlays.add(layer)
                    layerOrder.add("overlay:${layer.id}")
                    selectedOverlayId.value = layer.id
                    selectedLayerKey.value = "overlay:${layer.id}"
                    overlayInput.value = ""
                },
                modifier = Modifier.weight(1f)
            ) { Text("Add text") }
            Button(
                enabled = overlays.size < 40,
                onClick = {
                    val layer = PhotoOverlayLayer(text = "✨", kind = "sticker", scale = 1.5f)
                    overlays.add(layer)
                    layerOrder.add("overlay:${layer.id}")
                    selectedOverlayId.value = layer.id
                    selectedLayerKey.value = "overlay:${layer.id}"
                },
                modifier = Modifier.weight(1f)
            ) { Text("Add ✨") }
            Button(
                enabled = overlays.size < 40,
                onClick = {
                    val layer = PhotoOverlayLayer(text = "❤️", kind = "sticker", scale = 1.5f)
                    overlays.add(layer)
                    layerOrder.add("overlay:${layer.id}")
                    selectedOverlayId.value = layer.id
                    selectedLayerKey.value = "overlay:${layer.id}"
                },
                modifier = Modifier.weight(1f)
            ) { Text("Add ❤️") }
        }
        val addTextTemplate: (String, Float, String, String, Float) -> Unit =
            { text, scale, style, alignment, backgroundOpacity ->
                if (overlays.size < 40) {
                    val layer = PhotoOverlayLayer(
                        text = text,
                        scale = scale,
                        textStyle = style,
                        textAlignment = alignment,
                        color = "#FFFFFFFF",
                        backgroundColor = "#FF17233F",
                        backgroundOpacity = backgroundOpacity,
                        backgroundPadding = 0.24f,
                        backgroundCornerRadius = 0.3f,
                        shadowStrength = 0.7f
                    )
                    overlays.add(layer)
                    layerOrder.add("overlay:${layer.id}")
                    selectedOverlayId.value = layer.id
                    selectedLayerKey.value = "overlay:${layer.id}"
                }
            }
        Text("Quick text templates", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                enabled = overlays.size < 40,
                onClick = { addTextTemplate("YOUR TITLE", 1.65f, "BOLD", "CENTER", 0.82f) },
                modifier = Modifier.weight(1f)
            ) { Text("Title", fontSize = 10.sp) }
            Button(
                enabled = overlays.size < 40,
                onClick = { addTextTemplate("Subtitle goes here", 1.05f, "NORMAL", "CENTER", 0.62f) },
                modifier = Modifier.weight(1f)
            ) { Text("Subtitle", fontSize = 10.sp) }
            Button(
                enabled = overlays.size < 40,
                onClick = { addTextTemplate("“Your quote”", 1.2f, "ITALIC", "CENTER", 0.78f) },
                modifier = Modifier.weight(1f)
            ) { Text("Quote", fontSize = 10.sp) }
            Button(
                enabled = overlays.size < 40,
                onClick = { addTextTemplate("NEW", 1.35f, "BOLD_ITALIC", "LEFT", 0.9f) },
                modifier = Modifier.weight(1f)
            ) { Text("Label", fontSize = 10.sp) }
        }
        overlays.forEachIndexed { index, layer ->
            val key = "overlay:${layer.id}"
            val selected = selectedLayerKey.value == key
            val customTextColor = remember(layer.id) { mutableStateOf(layer.color) }
            val customOutlineColor = remember(layer.id) { mutableStateOf(layer.outlineColor) }
            val customGradientStart = remember(layer.id) { mutableStateOf(layer.gradientStartColor) }
            val customGradientEnd = remember(layer.id) { mutableStateOf(layer.gradientEndColor) }
            LaunchedEffect(layer.color) { customTextColor.value = layer.color }
            LaunchedEffect(layer.outlineColor) { customOutlineColor.value = layer.outlineColor }
            LaunchedEffect(layer.gradientStartColor) { customGradientStart.value = layer.gradientStartColor }
            LaunchedEffect(layer.gradientEndColor) { customGradientEnd.value = layer.gradientEndColor }
            Card(
                modifier = Modifier.fillMaxWidth().clickable {
                    selectedLayerKey.value = key
                    selectedOverlayId.value = layer.id
                },
                colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFF30264A) else StudioSurface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${if (layer.visible) "" else "Hidden · "}${if (layer.kind == "sticker") "Sticker" else "Text"} · ${layer.text}", color = if (layer.visible) Color.White else Color(0xFF9293A8))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = { overlays[index] = layer.copy(visible = !layer.visible) }, modifier = Modifier.weight(1f)) {
                            Text(if (layer.visible) "Hide" else "Show")
                        }
                        Button(onClick = { overlays[index] = layer.copy(locked = !layer.locked) }, modifier = Modifier.weight(1f)) {
                            Text(if (layer.locked) "Unlock" else "Lock")
                        }
                        Button(enabled = layerOrder.indexOf(key) in 0 until (layerOrder.lastIndex), onClick = {
                            val stackIndex = layerOrder.indexOf(key)
                            if (stackIndex >= 0 && stackIndex < layerOrder.lastIndex) {
                                val item = layerOrder.removeAt(stackIndex)
                                layerOrder.add(stackIndex + 1, item)
                            }
                            selectedLayerKey.value = key
                            selectedOverlayId.value = layer.id
                        }, modifier = Modifier.weight(1f)) { Text("Forward") }
                        Button(enabled = layerOrder.indexOf(key) > 0, onClick = {
                            val stackIndex = layerOrder.indexOf(key)
                            if (stackIndex > 0) {
                                val item = layerOrder.removeAt(stackIndex)
                                layerOrder.add(stackIndex - 1, item)
                            }
                            selectedLayerKey.value = key
                            selectedOverlayId.value = layer.id
                        }, modifier = Modifier.weight(1f)) { Text("Back") }
                        Button(
                            enabled = overlays.size < 40,
                            onClick = {
                                val duplicate = layer.copy(
                                    id = java.util.UUID.randomUUID().toString(),
                                    x = (layer.x + 0.04f).coerceIn(0f, 1f),
                                    y = (layer.y + 0.04f).coerceIn(0f, 1f)
                                )
                                overlays.add(duplicate)
                                layerOrder.add("overlay:${duplicate.id}")
                                selectedOverlayId.value = duplicate.id
                                selectedLayerKey.value = "overlay:${duplicate.id}"
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Duplicate") }
                        Button(onClick = {
                            overlays.removeAt(index)
                            layerOrder.remove("overlay:${layer.id}")
                            if (selectedOverlayId.value == layer.id) {
                                selectedOverlayId.value = overlays.lastOrNull()?.id
                            }
                            if (selected) selectedLayerKey.value = null
                        }, modifier = Modifier.weight(1f)) { Text("Remove") }
                    }
                    if (selected) {
                        Text("Horizontal position", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                        Slider(value = layer.x, onValueChange = { overlays[index] = layer.copy(x = it) })
                        Text("Vertical position", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                        Slider(value = layer.y, onValueChange = { overlays[index] = layer.copy(y = it) })
                        Text("Layer size", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                        Slider(value = layer.scale, onValueChange = { overlays[index] = layer.copy(scale = it) }, valueRange = 0.5f..3f)
                        Text("Rotation · ${layer.rotation.toInt()}°", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                        Slider(value = layer.rotation, onValueChange = { overlays[index] = layer.copy(rotation = it) }, valueRange = -180f..180f)
                        Text("Opacity · ${(layer.opacity * 100f).toInt()}%", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                        Slider(value = layer.opacity, onValueChange = { overlays[index] = layer.copy(opacity = it) }, valueRange = 0f..1f)
                        if (layer.kind == "text") {
                            Text("Persian fonts · فونت فارسی", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    "VAZIRMATN" to "وزیرمتن",
                                    "NOTO_SANS_ARABIC" to "نوتو سنس",
                                    "NOTO_NASKH_ARABIC" to "نسخ عربی",
                                    "LALEZAR" to "لاله‌زار",
                                    "MARKAZI_TEXT" to "مرکزی"
                                ).forEach { (family, label) ->
                                    Button(
                                        onClick = { overlays[index] = layer.copy(fontFamily = family) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = if (layer.fontFamily == family) StudioViolet else StudioSurface)
                                    ) { Text(label, fontSize = 10.sp) }
                                }
                            }
                            Text("Other styles", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("SANS" to "Sans", "SERIF" to "Serif", "MONOSPACE" to "Mono", "CURSIVE" to "Cursive").forEach { (family, label) ->
                                    Button(
                                        onClick = { overlays[index] = layer.copy(fontFamily = family) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = if (layer.fontFamily == family) StudioViolet else StudioSurface)
                                    ) { Text(label, fontSize = 10.sp) }
                                }
                            }
                            Text("Font emphasis · ضخامت و حالت", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    "NORMAL" to "Regular",
                                    "BOLD" to "Bold",
                                    "ITALIC" to "Italic",
                                    "BOLD_ITALIC" to "Bold Italic"
                                ).forEach { (style, label) ->
                                    Button(
                                        onClick = { overlays[index] = layer.copy(textStyle = style) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = if (layer.textStyle == style) StudioViolet else StudioSurface)
                                    ) { Text(label, fontSize = 9.sp) }
                                }
                            }
                            Text("Paragraph alignment", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("LEFT" to "Left", "CENTER" to "Center", "RIGHT" to "Right").forEach { (alignment, label) ->
                                    Button(
                                        onClick = { overlays[index] = layer.copy(textAlignment = alignment) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = if (layer.textAlignment == alignment) StudioViolet else StudioSurface)
                                    ) { Text(label, fontSize = 10.sp) }
                                }
                            }
                            Text("Text color · رنگ متن", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(
                                    "#FFFFFFFF" to "White", "#FF111827" to "Ink",
                                    "#FFFFD166" to "Gold", "#FF56D9E8" to "Cyan",
                                    "#FF9B7BFF" to "Violet", "#FFFF6B9A" to "Rose"
                                ).forEach { (hex, label) ->
                                    Button(
                                        onClick = { overlays[index] = layer.copy(color = hex) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = if (layer.color.equals(hex, true)) StudioViolet else StudioSurface)
                                    ) { Text(label, fontSize = 8.sp, maxLines = 1) }
                                }
                            }
                            TextField(
                                value = customTextColor.value,
                                onValueChange = { input ->
                                    if (input.length <= 9) {
                                        customTextColor.value = input
                                        normalizePhotoTextColorInput(input)?.let { color ->
                                            overlays[index] = layer.copy(color = color)
                                        }
                                    }
                                },
                                label = { Text("Custom text color · HEX") },
                                placeholder = { Text("#RRGGBB or #AARRGGBB") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Text gradient · گرادیان نوشته", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    Triple("Solid", "", ""),
                                    Triple("Sunset", "#FFFF6B6B", "#FFFFD166"),
                                    Triple("Ocean", "#FF56D9E8", "#FF4568DC"),
                                    Triple("Neon", "#FF9B7BFF", "#FFFF6B9A"),
                                    Triple("Forest", "#FF80ED99", "#FF168B72")
                                ).forEach { (label, startHex, endHex) ->
                                    val selected = layer.gradientStartColor == startHex && layer.gradientEndColor == endHex
                                    Button(
                                        onClick = {
                                            overlays[index] = layer.copy(gradientStartColor = startHex, gradientEndColor = endHex)
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 1.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = if (selected) StudioViolet else StudioSurface)
                                    ) { Text(label, fontSize = 8.sp, maxLines = 1) }
                                }
                            }
                            TextField(
                                value = customGradientStart.value,
                                onValueChange = { input ->
                                    if (input.length <= 9) {
                                        customGradientStart.value = input
                                        normalizePhotoTextColorInput(input)?.let { color ->
                                            overlays[index] = overlays[index].copy(gradientStartColor = color)
                                        }
                                    }
                                },
                                label = { Text("Gradient start · HEX") },
                                placeholder = { Text("#RRGGBB or #AARRGGBB") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextField(
                                value = customGradientEnd.value,
                                onValueChange = { input ->
                                    if (input.length <= 9) {
                                        customGradientEnd.value = input
                                        normalizePhotoTextColorInput(input)?.let { color ->
                                            overlays[index] = overlays[index].copy(gradientEndColor = color)
                                        }
                                    }
                                },
                                label = { Text("Gradient end · HEX") },
                                placeholder = { Text("#RRGGBB or #AARRGGBB") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Text background", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    "Transparent" to "#FF000000",
                                    "Black" to "#FF000000",
                                    "White" to "#FFFFFFFF",
                                    "Violet" to "#FF7657FF",
                                    "Navy" to "#FF17233F"
                                ).forEach { (label, colorValue) ->
                                    Button(
                                        onClick = {
                                            overlays[index] = layer.copy(
                                                backgroundColor = colorValue,
                                                backgroundOpacity = if (label == "Transparent") 0f else 0.78f
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (layer.backgroundColor == colorValue && (layer.backgroundOpacity > 0f) == (label != "Transparent")) StudioViolet else StudioSurface
                                        )
                                    ) { Text(label, fontSize = 9.sp) }
                                }
                            }
                            Text("Background opacity · " + (layer.backgroundOpacity * 100f).toInt() + "%", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Slider(
                                value = layer.backgroundOpacity,
                                onValueChange = { overlays[index] = layer.copy(backgroundOpacity = it) },
                                valueRange = 0f..1f
                            )
                            Text("Background padding · " + (layer.backgroundPadding * 100f).toInt() + "%", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Slider(
                                value = layer.backgroundPadding,
                                onValueChange = { overlays[index] = layer.copy(backgroundPadding = it) },
                                valueRange = 0f..0.8f
                            )
                            Text("Background corner radius · " + (layer.backgroundCornerRadius * 100f).toInt() + "%", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Slider(
                                value = layer.backgroundCornerRadius,
                                onValueChange = { overlays[index] = layer.copy(backgroundCornerRadius = it) },
                                valueRange = 0f..1f
                            )
                            Text("Line spacing · " + (layer.lineSpacing * 100f).toInt() + "%", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Slider(
                                value = layer.lineSpacing,
                                onValueChange = { overlays[index] = layer.copy(lineSpacing = it) },
                                valueRange = -0.25f..1f
                            )
                            Text("Text outline · " + (layer.outlineWidth * 100f).toInt() + "%", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Slider(value = layer.outlineWidth, onValueChange = { overlays[index] = layer.copy(outlineWidth = it) }, valueRange = 0f..0.18f)
                            Text("Outline color · رنگ دورخط", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf("#FF000000" to "Black", "#FFFFFFFF" to "White", "#FF56D9E8" to "Cyan", "#FFFFD166" to "Gold").forEach { (hex, label) ->
                                    Button(
                                        onClick = { overlays[index] = layer.copy(outlineColor = hex) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = if (layer.outlineColor.equals(hex, true)) StudioViolet else StudioSurface)
                                    ) { Text(label, fontSize = 9.sp) }
                                }
                            }
                            TextField(
                                value = customOutlineColor.value,
                                onValueChange = { input ->
                                    if (input.length <= 9) {
                                        customOutlineColor.value = input
                                        normalizePhotoTextColorInput(input)?.let { color ->
                                            overlays[index] = layer.copy(outlineColor = color)
                                        }
                                    }
                                },
                                label = { Text("Custom outline color · HEX") },
                                placeholder = { Text("#RRGGBB or #AARRGGBB") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Shadow strength · " + (layer.shadowStrength * 100f).toInt() + "%", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Slider(value = layer.shadowStrength, onValueChange = { overlays[index] = layer.copy(shadowStrength = it) }, valueRange = 0f..1f)
                            Text("Shadow blur · " + (layer.shadowBlur * 100f).toInt() + "%", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Slider(value = layer.shadowBlur, onValueChange = { overlays[index] = layer.copy(shadowBlur = it) }, valueRange = 0f..0.5f)
                            Text("Shadow horizontal offset · " + (layer.shadowOffsetX * 100f).toInt() + "%", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Slider(value = layer.shadowOffsetX, onValueChange = { overlays[index] = layer.copy(shadowOffsetX = it) }, valueRange = -0.5f..0.5f)
                            Text("Shadow vertical offset · " + (layer.shadowOffsetY * 100f).toInt() + "%", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                            Slider(value = layer.shadowOffsetY, onValueChange = { overlays[index] = layer.copy(shadowOffsetY = it) }, valueRange = -0.5f..0.5f)
                        }
                        Text("Blend mode", color = Color(0xFFAAA9BD), fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            listOf(
                                listOf("NORMAL", "MULTIPLY", "SCREEN", "OVERLAY"),
                                listOf("DARKEN", "LIGHTEN", "ADD")
                            ).forEach { modeRow ->
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    modeRow.forEach { mode ->
                                        Button(
                                            onClick = { overlays[index] = layer.copy(blendMode = mode) },
                                            modifier = Modifier.weight(1f),
                                            enabled = layer.blendMode != mode
                                        ) {
                                            Text(
                                                when (mode) {
                                                    "MULTIPLY" -> "Mul"
                                                    "SCREEN" -> "Scr"
                                                    "OVERLAY" -> "Ovl"
                                                    "DARKEN" -> "Dark"
                                                    "LIGHTEN" -> "Light"
                                                    "ADD" -> "Add"
                                                    else -> "Norm"
                                                },
                                                fontSize = 9.sp
                                            )
                                        }
                                    }
                                    if (modeRow.size < 4) Spacer(Modifier.weight((4 - modeRow.size).toFloat()))
                                }
                            }
                        }
                    }
                }
            }
        }
        photoShapes.forEachIndexed { index, shape ->
            val key = "shape:${shape.id}"
            Card(
                modifier = Modifier.fillMaxWidth().clickable { selectedLayerKey.value = key },
                colors = CardDefaults.cardColors(containerColor = if (selectedLayerKey.value == key) Color(0xFF30264A) else StudioSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("${index + 1}. ${if (shape.visible) "" else "Hidden · "}Shape · ${shape.kind}", color = if (shape.visible) Color.White else Color(0xFF9293A8), modifier = Modifier.weight(1f))
                    Button(onClick = { photoShapes[index] = shape.copy(visible = !shape.visible) }) { Text(if (shape.visible) "Hide" else "Show") }
                    Button(onClick = { photoShapes[index] = shape.copy(locked = !shape.locked) }) { Text(if (shape.locked) "Unlock" else "Lock") }
                    Button(enabled = layerOrder.indexOf(key) < layerOrder.lastIndex, onClick = {
                        val stackIndex = layerOrder.indexOf(key)
                        if (stackIndex >= 0 && stackIndex < layerOrder.lastIndex) {
                            val item = layerOrder.removeAt(stackIndex)
                            layerOrder.add(stackIndex + 1, item)
                        }
                        selectedLayerKey.value = key
                    }) { Text("↑") }
                    Button(enabled = layerOrder.indexOf(key) > 0, onClick = {
                        val stackIndex = layerOrder.indexOf(key)
                        if (stackIndex > 0) {
                            val item = layerOrder.removeAt(stackIndex)
                            layerOrder.add(stackIndex - 1, item)
                        }
                        selectedLayerKey.value = key
                    }) { Text("↓") }
                    Button(enabled = !shape.locked, onClick = {
                        photoShapes.removeAt(index)
                        layerOrder.remove(key)
                        if (selectedLayerKey.value == key) selectedLayerKey.value = null
                    }) { Text("×") }
                }
            }
        }
        brushStrokes.forEachIndexed { index, stroke ->
            val key = "stroke:${stroke.id}"
            Card(
                modifier = Modifier.fillMaxWidth().clickable { selectedLayerKey.value = key },
                colors = CardDefaults.cardColors(containerColor = if (selectedLayerKey.value == key) Color(0xFF30264A) else StudioSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("${index + 1}. ${if (stroke.visible) "" else "Hidden · "}${if (stroke.isEraser) "Eraser stroke" else "Brush stroke"}", color = if (stroke.visible) Color.White else Color(0xFF9293A8), modifier = Modifier.weight(1f))
                    Button(onClick = { brushStrokes[index] = stroke.copy(visible = !stroke.visible) }) { Text(if (stroke.visible) "Hide" else "Show") }
                    Button(onClick = { brushStrokes[index] = stroke.copy(locked = !stroke.locked) }) { Text(if (stroke.locked) "Unlock" else "Lock") }
                    Button(enabled = layerOrder.indexOf(key) < layerOrder.lastIndex, onClick = {
                        val stackIndex = layerOrder.indexOf(key)
                        if (stackIndex >= 0 && stackIndex < layerOrder.lastIndex) {
                            val item = layerOrder.removeAt(stackIndex)
                            layerOrder.add(stackIndex + 1, item)
                        }
                        selectedLayerKey.value = key
                    }) { Text("↑") }
                    Button(enabled = layerOrder.indexOf(key) > 0, onClick = {
                        val stackIndex = layerOrder.indexOf(key)
                        if (stackIndex > 0) {
                            val item = layerOrder.removeAt(stackIndex)
                            layerOrder.add(stackIndex - 1, item)
                        }
                        selectedLayerKey.value = key
                    }) { Text("↓") }
                    Button(enabled = !stroke.locked, onClick = {
                        brushStrokes.removeAt(index)
                        layerOrder.remove(key)
                        if (selectedLayerKey.value == key) selectedLayerKey.value = null
                    }) { Text("×") }
                }
            }
        }
        val selectedOverlayIndex = overlays.indexOfFirst { "overlay:${it.id}" == selectedLayerKey.value }
        val selectedShapeIndex = photoShapes.indexOfFirst { "shape:${it.id}" == selectedLayerKey.value }
        val selectedStrokeIndex = brushStrokes.indexOfFirst { "stroke:${it.id}" == selectedLayerKey.value }
        val selectedLayerLocked = when {
            selectedOverlayIndex >= 0 -> overlays[selectedOverlayIndex].locked
            selectedShapeIndex >= 0 -> photoShapes[selectedShapeIndex].locked
            selectedStrokeIndex >= 0 -> brushStrokes[selectedStrokeIndex].locked
            else -> null
        }
        val selectedLayerVisible = when {
            selectedOverlayIndex >= 0 -> overlays[selectedOverlayIndex].visible
            selectedShapeIndex >= 0 -> photoShapes[selectedShapeIndex].visible
            selectedStrokeIndex >= 0 -> brushStrokes[selectedStrokeIndex].visible
            else -> null
        }
        if (selectedLayerLocked != null && selectedLayerVisible != null) {
            Text("Selected layer controls · کنترل لایه انتخاب‌شده", color = StudioCyan, fontWeight = FontWeight.Bold)
            Text(
                when {
                    selectedOverlayIndex >= 0 -> if (overlays[selectedOverlayIndex].kind == "sticker") "Sticker" else "Text"
                    selectedShapeIndex >= 0 -> "Shape · ${photoShapes[selectedShapeIndex].kind}"
                    else -> if (brushStrokes[selectedStrokeIndex].isEraser) "Eraser stroke" else "Brush stroke"
                },
                color = Color.White,
                fontSize = 12.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = {
                    when {
                        selectedOverlayIndex >= 0 -> {
                            val layer = overlays[selectedOverlayIndex]
                            overlays[selectedOverlayIndex] = layer.copy(locked = !layer.locked)
                        }
                        selectedShapeIndex >= 0 -> {
                            val layer = photoShapes[selectedShapeIndex]
                            photoShapes[selectedShapeIndex] = layer.copy(locked = !layer.locked)
                        }
                        selectedStrokeIndex >= 0 -> {
                            val layer = brushStrokes[selectedStrokeIndex]
                            brushStrokes[selectedStrokeIndex] = layer.copy(locked = !layer.locked)
                        }
                    }
                }, modifier = Modifier.weight(1f)) {
                    Text(if (selectedLayerLocked) "Unlock selected" else "Lock selected")
                }
                Button(onClick = {
                    when {
                        selectedOverlayIndex >= 0 -> {
                            val layer = overlays[selectedOverlayIndex]
                            overlays[selectedOverlayIndex] = layer.copy(visible = !layer.visible)
                        }
                        selectedShapeIndex >= 0 -> {
                            val layer = photoShapes[selectedShapeIndex]
                            photoShapes[selectedShapeIndex] = layer.copy(visible = !layer.visible)
                        }
                        selectedStrokeIndex >= 0 -> {
                            val layer = brushStrokes[selectedStrokeIndex]
                            brushStrokes[selectedStrokeIndex] = layer.copy(visible = !layer.visible)
                        }
                    }
                }, modifier = Modifier.weight(1f)) {
                    Text(if (selectedLayerVisible) "Hide selected" else "Show selected")
                }
                Button(
                    enabled = !selectedLayerLocked,
                    onClick = {
                        val key = selectedLayerKey.value.orEmpty()
                        when {
                            selectedOverlayIndex >= 0 -> {
                                val removed = overlays.removeAt(selectedOverlayIndex)
                                if (selectedOverlayId.value == removed.id) selectedOverlayId.value = null
                            }
                            selectedShapeIndex >= 0 -> photoShapes.removeAt(selectedShapeIndex)
                            selectedStrokeIndex >= 0 -> brushStrokes.removeAt(selectedStrokeIndex)
                        }
                        layerOrder.remove(key)
                        selectedLayerKey.value = null
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Delete selected") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    enabled = selectedLayerKey.value != null && layerOrder.size < 240 &&
                        (selectedOverlayIndex >= 0 && overlays.size < 40 ||
                         selectedShapeIndex >= 0 && photoShapes.size < 100 ||
                         selectedStrokeIndex >= 0 && brushStrokes.size < 100),
                    onClick = {
                        val newId = java.util.UUID.randomUUID().toString()
                        when {
                            selectedOverlayIndex >= 0 -> {
                                val duplicate = PhotoLayerOperations.duplicateOverlay(overlays[selectedOverlayIndex], newId)
                                overlays.add(duplicate)
                                val newKey = "overlay:$newId"
                                layerOrder.add(newKey)
                                selectedLayerKey.value = newKey
                                selectedOverlayId.value = newId
                            }
                            selectedShapeIndex >= 0 -> {
                                val duplicate = PhotoLayerOperations.duplicateShape(photoShapes[selectedShapeIndex], newId)
                                photoShapes.add(duplicate)
                                val newKey = "shape:$newId"
                                layerOrder.add(newKey)
                                selectedLayerKey.value = newKey
                                selectedOverlayId.value = null
                            }
                            selectedStrokeIndex >= 0 -> {
                                val duplicate = PhotoLayerOperations.duplicateStroke(brushStrokes[selectedStrokeIndex], newId)
                                brushStrokes.add(duplicate)
                                val newKey = "stroke:$newId"
                                layerOrder.add(newKey)
                                selectedLayerKey.value = newKey
                                selectedOverlayId.value = null
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Duplicate selected") }
                Button(
                    enabled = layerOrder.indexOf(selectedLayerKey.value.orEmpty()) > 0,
                    onClick = {
                        val stackIndex = layerOrder.indexOf(selectedLayerKey.value.orEmpty())
                        if (stackIndex > 0) {
                            val item = layerOrder.removeAt(stackIndex)
                            layerOrder.add(stackIndex - 1, item)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Send backward") }
                Button(
                    enabled = layerOrder.indexOf(selectedLayerKey.value.orEmpty()) in 0 until layerOrder.lastIndex,
                    onClick = {
                        val stackIndex = layerOrder.indexOf(selectedLayerKey.value.orEmpty())
                        if (stackIndex >= 0 && stackIndex < layerOrder.lastIndex) {
                            val item = layerOrder.removeAt(stackIndex)
                            layerOrder.add(stackIndex + 1, item)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Bring forward") }
            }
        }
        Text("Global layer stack · bottom to top", color = StudioCyan, fontWeight = FontWeight.Bold)
        Text("Move any text, sticker, shape or brush stroke across layer types.", color = Color(0xFFAAA9BD), fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                enabled = selectedLayerKeys.value.size >= 2,
                onClick = {
                    val lockedKeys = buildSet {
                        overlays.filter { it.locked }.forEach { add("overlay:${it.id}") }
                        photoShapes.filter { it.locked }.forEach { add("shape:${it.id}") }
                        brushStrokes.filter { it.locked }.forEach { add("stroke:${it.id}") }
                    }
                    val groupable = PhotoLayerSelection.unlockedOnly(selectedLayerKeys.value, lockedKeys)
                    if (groupable.size >= 2) {
                        val grouped = PhotoLayerOperations.assignGroup(
                            overlays.toList(), photoShapes.toList(), brushStrokes.toList(),
                            groupable, java.util.UUID.randomUUID().toString()
                        )
                        overlays.clear(); overlays.addAll(grouped.overlays)
                        photoShapes.clear(); photoShapes.addAll(grouped.shapes)
                        brushStrokes.clear(); brushStrokes.addAll(grouped.strokes)
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Group selected") }
            Button(
                enabled = selectedLayerKeys.value.isNotEmpty(),
                onClick = {
                    val ungrouped = PhotoLayerOperations.assignGroup(
                        overlays.toList(), photoShapes.toList(), brushStrokes.toList(),
                        selectedLayerKeys.value, null
                    )
                    overlays.clear(); overlays.addAll(ungrouped.overlays)
                    photoShapes.clear(); photoShapes.addAll(ungrouped.shapes)
                    brushStrokes.clear(); brushStrokes.addAll(ungrouped.strokes)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Ungroup") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { selectedLayerKeys.value = PhotoLayerSelection.selectAll(layerOrder.toList()) },
                enabled = layerOrder.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) { Text("Select all") }
            Button(
                onClick = { selectedLayerKeys.value = emptySet() },
                enabled = selectedLayerKeys.value.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) { Text("Clear") }
            Button(
                onClick = {
                    val lockedKeys = buildSet {
                        overlays.filter { it.locked }.forEach { add("overlay:${it.id}") }
                        photoShapes.filter { it.locked }.forEach { add("shape:${it.id}") }
                        brushStrokes.filter { it.locked }.forEach { add("stroke:${it.id}") }
                    }
                    val deletable = PhotoLayerSelection.unlockedOnly(selectedLayerKeys.value, lockedKeys)
                    overlays.removeAll { "overlay:${it.id}" in deletable }
                    photoShapes.removeAll { "shape:${it.id}" in deletable }
                    brushStrokes.removeAll { "stroke:${it.id}" in deletable }
                    layerOrder.removeAll { it in deletable }
                    if (selectedLayerKey.value?.let { it in deletable } == true) {
                        selectedLayerKey.value = null
                        selectedOverlayId.value = null
                    }
                    selectedLayerKeys.value = emptySet()
                },
                enabled = selectedLayerKeys.value.isNotEmpty(),
                modifier = Modifier.weight(1.2f)
            ) { Text("Delete unlocked") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                enabled = selectedLayerKeys.value.isNotEmpty(),
                onClick = {
                    val reordered = PhotoLayerSelection.moveInStack(layerOrder.toList(), selectedLayerKeys.value, -1)
                    layerOrder.clear()
                    layerOrder.addAll(reordered)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Send group back") }
            Button(
                enabled = selectedLayerKeys.value.isNotEmpty(),
                onClick = {
                    val reordered = PhotoLayerSelection.moveInStack(layerOrder.toList(), selectedLayerKeys.value, 1)
                    layerOrder.clear()
                    layerOrder.addAll(reordered)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Bring group forward") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                "←" to Pair(-0.01f, 0f),
                "→" to Pair(0.01f, 0f),
                "↑" to Pair(0f, -0.01f),
                "↓" to Pair(0f, 0.01f)
            ).forEach { (label, delta) ->
                Button(
                    enabled = selectedLayerKeys.value.isNotEmpty(),
                    onClick = {
                        val moved = PhotoLayerOperations.translateSelected(
                            overlays.toList(), photoShapes.toList(), brushStrokes.toList(),
                            selectedLayerKeys.value, delta.first, delta.second
                        )
                        overlays.clear(); overlays.addAll(moved.overlays)
                        photoShapes.clear(); photoShapes.addAll(moved.shapes)
                        brushStrokes.clear(); brushStrokes.addAll(moved.strokes)
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(label) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                "− Scale" to 0.9f,
                "+ Scale" to 1.1f
            ).forEach { (label, factor) ->
                Button(
                    enabled = selectedLayerKeys.value.isNotEmpty(),
                    onClick = {
                        val resized = PhotoLayerOperations.scaleSelected(
                            overlays.toList(), photoShapes.toList(), brushStrokes.toList(),
                            selectedLayerKeys.value, factor
                        )
                        overlays.clear(); overlays.addAll(resized.overlays)
                        photoShapes.clear(); photoShapes.addAll(resized.shapes)
                        brushStrokes.clear(); brushStrokes.addAll(resized.strokes)
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(label) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                "↶ Rotate" to -15f,
                "Rotate ↷" to 15f
            ).forEach { (label, degrees) ->
                Button(
                    enabled = selectedLayerKeys.value.isNotEmpty(),
                    onClick = {
                        val rotated = PhotoLayerOperations.rotateSelected(
                            overlays.toList(), photoShapes.toList(), brushStrokes.toList(),
                            selectedLayerKeys.value, degrees
                        )
                        overlays.clear(); overlays.addAll(rotated.overlays)
                        photoShapes.clear(); photoShapes.addAll(rotated.shapes)
                        brushStrokes.clear(); brushStrokes.addAll(rotated.strokes)
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(label) }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            listOf(
                "Left" to ("horizontal" to "start"),
                "H-Center" to ("horizontal" to "center"),
                "Right" to ("horizontal" to "end"),
                "Top" to ("vertical" to "start"),
                "V-Center" to ("vertical" to "center"),
                "Bottom" to ("vertical" to "end")
            ).forEach { (label, alignment) ->
                Button(
                    enabled = selectedLayerKeys.value.isNotEmpty(),
                    onClick = {
                        val aligned = PhotoLayerOperations.alignSelected(
                            overlays.toList(), photoShapes.toList(), brushStrokes.toList(),
                            selectedLayerKeys.value, alignment.first, alignment.second
                        )
                        overlays.clear(); overlays.addAll(aligned.overlays)
                        photoShapes.clear(); photoShapes.addAll(aligned.shapes)
                        brushStrokes.clear(); brushStrokes.addAll(aligned.strokes)
                    },
                    modifier = Modifier.width(88.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) { Text(label, fontSize = 11.sp, maxLines = 1) }
            }
        }
        Text(
            "${selectedLayerKeys.value.size} layer(s) selected · locked layers are protected",
            color = Color(0xFFAAA9BD), fontSize = 10.sp
        )
        layerOrder.forEachIndexed { orderIndex, key ->
            val label = when {
                key.startsWith("overlay:") -> overlays.firstOrNull { "overlay:${it.id}" == key }?.let {
                    "${if (it.kind == "sticker") "Sticker" else "Text"} · ${it.text}"
                }
                key.startsWith("shape:") -> photoShapes.firstOrNull { "shape:${it.id}" == key }?.let { "Shape · ${it.kind}" }
                key.startsWith("stroke:") -> brushStrokes.firstOrNull { "stroke:${it.id}" == key }?.let {
                    if (it.isEraser) "Eraser stroke" else "Brush stroke"
                }
                else -> null
            }
            if (label != null) {
                val layerVisible = when {
                    key.startsWith("overlay:") -> overlays.firstOrNull { "overlay:${it.id}" == key }?.visible ?: false
                    key.startsWith("shape:") -> photoShapes.firstOrNull { "shape:${it.id}" == key }?.visible ?: false
                    else -> brushStrokes.firstOrNull { "stroke:${it.id}" == key }?.visible ?: false
                }
                val layerLocked = when {
                    key.startsWith("overlay:") -> overlays.firstOrNull { "overlay:${it.id}" == key }?.locked ?: false
                    key.startsWith("shape:") -> photoShapes.firstOrNull { "shape:${it.id}" == key }?.locked ?: false
                    else -> brushStrokes.firstOrNull { "stroke:${it.id}" == key }?.locked ?: false
                }
                val layerGroupId = when {
                    key.startsWith("overlay:") -> overlays.firstOrNull { "overlay:${it.id}" == key }?.groupId
                    key.startsWith("shape:") -> photoShapes.firstOrNull { "shape:${it.id}" == key }?.groupId
                    else -> brushStrokes.firstOrNull { "stroke:${it.id}" == key }?.groupId
                }
                Row(Modifier.fillMaxWidth().background(if (selectedLayerKey.value == key || key in selectedLayerKeys.value) Color(0xFF30264A) else StudioSurface, RoundedCornerShape(10.dp)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("${orderIndex + 1}. $label", color = if (layerVisible) Color.White else Color(0xFF888899), fontSize = 12.sp)
                        Text(
                            (listOf(if (layerVisible) "Visible" else "Hidden", if (layerLocked) "Locked" else "Unlocked") +
                                listOfNotNull(layerGroupId?.let { "Group ${it.take(6)}" })).joinToString(" · "),
                            color = Color(0xFFAAA9BD), fontSize = 10.sp
                        )
                    }
                    Button(onClick = {
                        val groupId = when {
                            key.startsWith("overlay:") -> overlays.firstOrNull { "overlay:${it.id}" == key }?.groupId
                            key.startsWith("shape:") -> photoShapes.firstOrNull { "shape:${it.id}" == key }?.groupId
                            else -> brushStrokes.firstOrNull { "stroke:${it.id}" == key }?.groupId
                        }
                        val groupedKeys = if (groupId == null) listOf(key) else buildList {
                            overlays.filter { it.groupId == groupId }.forEach { add("overlay:${it.id}") }
                            photoShapes.filter { it.groupId == groupId }.forEach { add("shape:${it.id}") }
                            brushStrokes.filter { it.groupId == groupId }.forEach { add("stroke:${it.id}") }
                        }
                        selectedLayerKeys.value = PhotoLayerSelection.toggleMany(selectedLayerKeys.value, groupedKeys)
                    }) { Text(if (key in selectedLayerKeys.value) "Picked" else "Pick") }
                    Button(onClick = {
                        selectedLayerKey.value = key
                        selectedOverlayId.value = key.takeIf { it.startsWith("overlay:") }?.removePrefix("overlay:")
                    }) { Text("Select") }
                    Button(enabled = orderIndex > 0, onClick = {
                        val item = layerOrder.removeAt(orderIndex)
                        layerOrder.add(orderIndex - 1, item)
                    }) { Text("↑") }
                    Button(enabled = orderIndex < layerOrder.lastIndex, onClick = {
                        val item = layerOrder.removeAt(orderIndex)
                        layerOrder.add(orderIndex + 1, item)
                    }) { Text("↓") }
                }
            }
        }
        Text("Effects", color = Color.White, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("Original", "Mono", "Warm", "Cool").forEach { preset ->
                Button(onClick = { filterPreset.value = preset }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 1.dp)) { Text(preset, fontSize = 10.sp) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("Vintage", "Fade", "Vivid").forEach { preset ->
                Button(onClick = { filterPreset.value = preset }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 1.dp)) { Text(preset, fontSize = 10.sp) }
            }
            Spacer(Modifier.weight(1f))
        }
        Text("Transform", color = Color.White, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { flipHorizontal.value = !flipHorizontal.value }, modifier = Modifier.weight(1f)) { Text("Flip H") }
            Button(onClick = { flipVertical.value = !flipVertical.value }, modifier = Modifier.weight(1f)) { Text("Flip V") }
        }
        Text("Straighten: ${rotation.value.toInt()}°", color = Color.White, fontWeight = FontWeight.SemiBold)
        Slider(value = rotation.value, onValueChange = { rotation.value = it }, valueRange = -45f..45f)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { rotation.value = (rotation.value - 0.5f).coerceAtLeast(-45f) }, modifier = Modifier.weight(1f)) { Text("−0.5°") }
            Button(onClick = { rotation.value = 0f }, modifier = Modifier.weight(1f)) { Text("Level") }
            Button(onClick = { rotation.value = (rotation.value + 0.5f).coerceAtMost(45f) }, modifier = Modifier.weight(1f)) { Text("+0.5°") }
        }
        Text("Crop ratio", color = Color.White, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { cropRatio.value = 0f }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) { Text("Free") }
            Button(onClick = { cropRatio.value = 1f }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) { Text("1:1") }
            Button(onClick = { cropRatio.value = 4f / 5f }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) { Text("4:5") }
            Button(onClick = { cropRatio.value = 16f / 9f }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) { Text("16:9") }
        }
        if (cropRatio.value > 0f) {
            Text("Crop position · horizontal: ${(cropOffsetX.value * 100).toInt()}%", color = Color.White)
            Slider(value = cropOffsetX.value, onValueChange = { cropOffsetX.value = it }, valueRange = -1f..1f)
            Text("Crop position · vertical: ${(cropOffsetY.value * 100).toInt()}%", color = Color.White)
            Slider(value = cropOffsetY.value, onValueChange = { cropOffsetY.value = it }, valueRange = -1f..1f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { cropOffsetX.value = 0f; cropOffsetY.value = 0f }, modifier = Modifier.weight(1f)) { Text("Center crop") }
                Button(onClick = { cropOffsetX.value = -1f; cropOffsetY.value = -1f }, modifier = Modifier.weight(1f)) { Text("Top / left") }
                Button(onClick = { cropOffsetX.value = 1f; cropOffsetY.value = 1f }, modifier = Modifier.weight(1f)) { Text("Bottom / right") }
            }
        }
        Text("Live preview and export use the same crop framing.", color = StudioCyan, fontSize = 11.sp)
        Text("Brightness", color = Color.White)
        Slider(value = brightness.value, onValueChange = { brightness.value = it }, valueRange = -100f..100f)
        Text("Contrast", color = Color.White)
        Slider(value = contrast.value, onValueChange = { contrast.value = it }, valueRange = 0.5f..2f)
        Text("Saturation", color = Color.White)
        Slider(value = saturation.value, onValueChange = { saturation.value = it }, valueRange = 0f..2f)
        Text("Color temperature", color = Color.White)
        Slider(value = temperature.value, onValueChange = { temperature.value = it }, valueRange = -100f..100f)
        Text("Tint", color = Color.White)
        Slider(value = tint.value, onValueChange = { tint.value = it }, valueRange = -100f..100f)
        Text("Hue", color = Color.White)
        Slider(value = hue.value, onValueChange = { hue.value = it }, valueRange = -180f..180f)
        Text("Shadows: ${shadows.value.toInt()}", color = Color.White)
        Slider(value = shadows.value, onValueChange = { shadows.value = it }, valueRange = -100f..100f)
        Text("Highlights: ${highlights.value.toInt()}", color = Color.White)
        Slider(value = highlights.value, onValueChange = { highlights.value = it }, valueRange = -100f..100f)
        Text("Vibrance: ${vibrance.value.toInt()}", color = Color.White)
        Slider(value = vibrance.value, onValueChange = { vibrance.value = it }, valueRange = -100f..100f)
        Text("Exposure: ${if (exposure.value >= 0f) "+" else ""}${"%.1f".format(exposure.value)} EV", color = Color.White)
        Slider(value = exposure.value, onValueChange = { exposure.value = it }, valueRange = -3f..3f)
        Text("Vignette: ${(vignette.value * 100).toInt()}%", color = Color.White)
        Slider(value = vignette.value, onValueChange = { vignette.value = it }, valueRange = 0f..1f)
        Text("Export format", color = Color.White, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { exportFormat.value = "JPEG" }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = if (exportFormat.value == "JPEG") StudioViolet else StudioSurface)) { Text("JPEG") }
            Button(onClick = { exportFormat.value = "PNG" }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = if (exportFormat.value == "PNG") StudioViolet else StudioSurface)) { Text("PNG · transparency") }
        }
        if (exportFormat.value == "JPEG") {
            Text("JPEG quality: ${jpegQuality.value.toInt()}%", color = Color.White)
            Slider(value = jpegQuality.value, onValueChange = { jpegQuality.value = it }, valueRange = 60f..100f)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { rotation.value = (rotation.value + 90f) % 360f }, modifier = Modifier.weight(1f)) { Text("Rotate 90°") }
            Button(onClick = { brightness.value = 0f; contrast.value = 1f; saturation.value = 1f; temperature.value = 0f; tint.value = 0f; hue.value = 0f; vignette.value = 0f; shadows.value = 0f; highlights.value = 0f; vibrance.value = 0f; exposure.value = 0f; rotation.value = 0f; cropRatio.value = 0f; cropOffsetX.value = 0f; cropOffsetY.value = 0f; filterPreset.value = "Original"; flipHorizontal.value = false; flipVertical.value = false }, modifier = Modifier.weight(1f)) { Text("Reset") }
        }
        Button(enabled = !saving.value, onClick = {
            saving.value = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) { saveEditedImage(context, asset.uri, brightness.value, contrast.value, saturation.value, rotation.value, cropRatio.value, cropOffsetX.value, cropOffsetY.value, filterPreset.value, flipHorizontal.value, flipVertical.value, temperature.value, tint.value, hue.value, vignette.value, shadows.value, highlights.value, exportFormat.value, jpegQuality.value.toInt(), vibrance.value, exposure.value, overlays.toList(), brushStrokes.toList(), photoShapes.toList(), layerOrder.toList(), photoMaskState.value) }
                saving.value = false
                status.value = if (ok) "Saved in Pictures/IA Digital Studio" else "Export failed · check image size, format, and available memory"
            }
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = StudioViolet)) {
            Text(if (saving.value) "Saving…" else "Export edited photo")
        }
        Text(status.value, color = StudioCyan, fontSize = 12.sp)
    }
}


private class TonePreviewImageView(context: Context, uri: Uri) : ImageView(context) {
    private val pristine: android.graphics.Bitmap? = runCatching {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 900 || bounds.outHeight / sample > 900) sample *= 2
        val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, options) }
    }.getOrNull()
    private var rendered: android.graphics.Bitmap? = null

    init {
        setImageBitmap(pristine)
    }

    fun updateEditorPreview(
        shadows: Float,
        highlights: Float,
        vibrance: Float,
        rotation: Float,
        cropRatio: Float,
        cropOffsetX: Float,
        cropOffsetY: Float,
        flipHorizontal: Boolean,
        flipVertical: Boolean,
        mask: PhotoLayerMask = PhotoLayerMask()
    ) {
        val source = pristine ?: return
        var transformed: android.graphics.Bitmap = source
        if (rotation % 360f != 0f || flipHorizontal || flipVertical) {
            val matrix = android.graphics.Matrix().apply {
                postRotate(rotation)
                postScale(if (flipHorizontal) -1f else 1f, if (flipVertical) -1f else 1f)
            }
            transformed = android.graphics.Bitmap.createBitmap(
                source, 0, 0, source.width, source.height, matrix, true
            )
        }
        var cropped: android.graphics.Bitmap = transformed
        if (cropRatio > 0f) {
            val sourceRatio = transformed.width.toFloat() / transformed.height.toFloat()
            val cropWidth: Int
            val cropHeight: Int
            if (sourceRatio > cropRatio) {
                cropHeight = transformed.height
                cropWidth = (cropHeight * cropRatio).toInt().coerceIn(1, transformed.width)
            } else {
                cropWidth = transformed.width
                cropHeight = (cropWidth / cropRatio).toInt().coerceIn(1, transformed.height)
            }
            val maxLeft = (transformed.width - cropWidth) / 2
            val maxTop = (transformed.height - cropHeight) / 2
            val left = (maxLeft + cropOffsetX.coerceIn(-1f, 1f) * maxLeft)
                .toInt().coerceIn(0, transformed.width - cropWidth)
            val top = (maxTop + cropOffsetY.coerceIn(-1f, 1f) * maxTop)
                .toInt().coerceIn(0, transformed.height - cropHeight)
            cropped = android.graphics.Bitmap.createBitmap(transformed, left, top, cropWidth, cropHeight)
        }
        val toned = applyShadowHighlightTone(cropped, shadows, highlights)
        val output = applyVibrance(toned, vibrance)
        if (toned !== cropped && toned !== output && !toned.isRecycled) toned.recycle()
        if (cropped !== transformed && cropped !== output && !cropped.isRecycled) cropped.recycle()
        if (transformed !== source && transformed !== output && !transformed.isRecycled) transformed.recycle()
        val preview = if (mask.enabled && mask.strokes.isNotEmpty()) {
            android.graphics.Bitmap.createBitmap(output).also {
                PhotoMaskBitmapRenderer.apply(it, mask)
            }
        } else output
        if (preview !== output && output !== source && !output.isRecycled) output.recycle()
        val previous = rendered
        setImageBitmap(preview)
        rendered = preview.takeIf { it !== source }
        if (previous != null && previous !== preview && !previous.isRecycled) previous.recycle()
    }

    fun updateTone(shadows: Float, highlights: Float, vibrance: Float) {
        val source = pristine ?: return
        val toned = applyShadowHighlightTone(source, shadows, highlights)
        val output = applyVibrance(toned, vibrance)
        if (toned !== source && toned !== output && !toned.isRecycled) toned.recycle()
        val previous = rendered
        setImageBitmap(output)
        rendered = output.takeIf { it !== source }
        if (previous != null && previous !== output && !previous.isRecycled) previous.recycle()
    }
}

private fun applyVibrance(source: android.graphics.Bitmap, amount: Float): android.graphics.Bitmap {
    val strength = amount.coerceIn(-100f, 100f) / 100f
    if (kotlin.math.abs(strength) < 0.0001f) return source
    val width = source.width
    val height = source.height
    val pixels = IntArray(width * height)
    source.getPixels(pixels, 0, width, 0, 0, width, height)
    for (index in pixels.indices) {
        val color = pixels[index]
        val alpha = color ushr 24
        val red = (color shr 16) and 255
        val green = (color shr 8) and 255
        val blue = color and 255
        val luminance = 0.2126f * red + 0.7152f * green + 0.0722f * blue
        val maximum = maxOf(red, green, blue).toFloat()
        val minimum = minOf(red, green, blue).toFloat()
        val saturation = if (maximum <= 0f) 0f else (maximum - minimum) / maximum
        val factor = if (strength >= 0f) 1f + strength * (1f - saturation) else 1f + strength
        val nr = (luminance + (red - luminance) * factor).toInt().coerceIn(0, 255)
        val ng = (luminance + (green - luminance) * factor).toInt().coerceIn(0, 255)
        val nb = (luminance + (blue - luminance) * factor).toInt().coerceIn(0, 255)
        pixels[index] = (alpha shl 24) or (nr shl 16) or (ng shl 8) or nb
    }
    return android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888).also {
        it.setPixels(pixels, 0, width, 0, 0, width, height)
    }
}

private fun applyShadowHighlightTone(
    source: android.graphics.Bitmap,
    shadows: Float,
    highlights: Float
): android.graphics.Bitmap {
    val shadowAmount = shadows.coerceIn(-100f, 100f) / 100f * 0.75f
    val highlightAmount = highlights.coerceIn(-100f, 100f) / 100f * 0.75f
    if (kotlin.math.abs(shadowAmount) < 0.0001f && kotlin.math.abs(highlightAmount) < 0.0001f) return source
    val width = source.width
    val height = source.height
    val pixels = IntArray(width * height)
    source.getPixels(pixels, 0, width, 0, 0, width, height)
    for (i in pixels.indices) {
        val color = pixels[i]
        val a = color ushr 24
        val r = (color shr 16) and 255
        val g = (color shr 8) and 255
        val b = color and 255
        val luminance = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
        val shadowWeight = (1f - luminance) * (1f - luminance)
        val highlightWeight = luminance * luminance
        val delta = shadowAmount * shadowWeight * 110f - highlightAmount * highlightWeight * 110f
        val nr = (r + delta).toInt().coerceIn(0, 255)
        val ng = (g + delta).toInt().coerceIn(0, 255)
        val nb = (b + delta).toInt().coerceIn(0, 255)
        pixels[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
    }
    return android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888).also {
        it.setPixels(pixels, 0, width, 0, 0, width, height)
    }
}

private class VignetteOverlayView(context: Context) : View(context) {
    var intensity: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    private val vignettePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        drawVignette(canvas, width, height, intensity, vignettePaint)
    }
}

private fun drawVignette(
    canvas: android.graphics.Canvas,
    width: Int,
    height: Int,
    intensity: Float,
    paint: android.graphics.Paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
) {
    if (width <= 0 || height <= 0 || intensity <= 0f) return
    val radius = kotlin.math.hypot(width.toDouble(), height.toDouble()).toFloat() * 0.72f
    val centerX = width / 2f
    val centerY = height / 2f
    val edgeAlpha = (intensity.coerceIn(0f, 1f) * 210f).toInt()
    paint.shader = android.graphics.RadialGradient(
        centerX, centerY, radius,
        intArrayOf(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT, android.graphics.Color.argb(edgeAlpha, 0, 0, 0)),
        floatArrayOf(0f, 0.48f, 1f),
        android.graphics.Shader.TileMode.CLAMP
    )
    paint.color = android.graphics.Color.WHITE
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    paint.shader = null
}

private fun editorMatrix(brightness: Float, contrast: Float, saturation: Float, preset: String = "Original", temperature: Float = 0f, tint: Float = 0f, hue: Float = 0f, exposure: Float = 0f): android.graphics.ColorMatrix {
    val sat = android.graphics.ColorMatrix().apply { setSaturation(saturation) }
    val offset = (1f - contrast) * 128f + brightness
    val con = android.graphics.ColorMatrix(floatArrayOf(contrast,0f,0f,0f,offset, 0f,contrast,0f,0f,offset, 0f,0f,contrast,0f,offset, 0f,0f,0f,1f,0f))
    sat.postConcat(con)
    val effect = when (preset) {
        "Mono" -> android.graphics.ColorMatrix().apply { setSaturation(0f) }
        "Warm" -> android.graphics.ColorMatrix(floatArrayOf(1.08f,0f,0f,0f,8f, 0f,1.02f,0f,0f,2f, 0f,0f,0.88f,0f,-5f, 0f,0f,0f,1f,0f))
        "Cool" -> android.graphics.ColorMatrix(floatArrayOf(0.9f,0f,0f,0f,-4f, 0f,1.02f,0f,0f,0f, 0f,0f,1.12f,0f,8f, 0f,0f,0f,1f,0f))
        "Vintage" -> android.graphics.ColorMatrix(floatArrayOf(0.92f,0.18f,0.05f,0f,8f, 0.08f,0.86f,0.08f,0f,4f, 0.04f,0.12f,0.72f,0f,-4f, 0f,0f,0f,1f,0f))
        "Fade" -> android.graphics.ColorMatrix(floatArrayOf(0.88f,0f,0f,0f,18f, 0f,0.88f,0f,0f,18f, 0f,0f,0.88f,0f,18f, 0f,0f,0f,1f,0f))
        "Vivid" -> android.graphics.ColorMatrix().apply { setSaturation(1.45f) }
        else -> android.graphics.ColorMatrix()
    }
    sat.postConcat(effect)
    val whiteBalance = android.graphics.ColorMatrix(floatArrayOf(
        1f + temperature * 0.0015f, 0f, 0f, 0f, 0f,
        0f, 1f - tint * 0.0008f, 0f, 0f, tint * 0.12f,
        0f, 0f, 1f - temperature * 0.0015f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    ))
    sat.postConcat(whiteBalance)
    val radians = Math.toRadians(hue.toDouble())
    val cosHue = kotlin.math.cos(radians).toFloat()
    val sinHue = kotlin.math.sin(radians).toFloat()
    val hueMatrix = android.graphics.ColorMatrix(floatArrayOf(
        0.213f + cosHue * 0.787f - sinHue * 0.213f,
        0.715f - cosHue * 0.715f - sinHue * 0.715f,
        0.072f - cosHue * 0.072f + sinHue * 0.928f, 0f, 0f,
        0.213f - cosHue * 0.213f + sinHue * 0.143f,
        0.715f + cosHue * 0.285f + sinHue * 0.140f,
        0.072f - cosHue * 0.072f - sinHue * 0.283f, 0f, 0f,
        0.213f - cosHue * 0.213f - sinHue * 0.787f,
        0.715f - cosHue * 0.715f + sinHue * 0.715f,
        0.072f + cosHue * 0.928f + sinHue * 0.072f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    ))
    sat.postConcat(hueMatrix)
    val exposureGain = Math.pow(2.0, exposure.coerceIn(-3f, 3f).toDouble()).toFloat()
    val exposureMatrix = android.graphics.ColorMatrix(floatArrayOf(
        exposureGain, 0f, 0f, 0f, 0f,
        0f, exposureGain, 0f, 0f, 0f,
        0f, 0f, exposureGain, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    ))
    sat.postConcat(exposureMatrix)
    return sat
}

private val photoTypefaceCache = java.util.concurrent.ConcurrentHashMap<String, android.graphics.Typeface>()

private fun resolvePhotoTypeface(context: Context, fontFamily: String, kind: String, textStyle: String = "BOLD"): android.graphics.Typeface {
    val normalizedFamily = normalizePhotoTextFontFamily(fontFamily)
    val normalizedStyle = normalizePhotoTextStyle(textStyle)
    val cacheKey = "$normalizedFamily|$kind|$normalizedStyle"
    return photoTypefaceCache.computeIfAbsent(cacheKey) {
        val assetPath = photoTextFontAssetPath(normalizedFamily)
        val fallbackFamily = photoTextFallbackTypefaceFamily(normalizedFamily, kind)
        // Android's text renderer supplies per-glyph system fallback for characters
        // absent from a selected bundled font (for example emoji or Latin symbols).
        val base = assetPath?.let { path ->
            runCatching { android.graphics.Typeface.createFromAsset(context.assets, path) }.getOrNull()
        } ?: android.graphics.Typeface.create(fallbackFamily, android.graphics.Typeface.NORMAL)
        val style = when (normalizedStyle) {
            "NORMAL" -> android.graphics.Typeface.NORMAL
            "ITALIC" -> android.graphics.Typeface.ITALIC
            "BOLD_ITALIC" -> android.graphics.Typeface.BOLD_ITALIC
            else -> android.graphics.Typeface.BOLD
        }
        android.graphics.Typeface.create(base, style)
    }
}

private fun saveEditedImage(context: Context, uri: Uri, brightness: Float, contrast: Float, saturation: Float, rotation: Float, cropRatio: Float, cropOffsetX: Float, cropOffsetY: Float, preset: String, flipHorizontal: Boolean, flipVertical: Boolean, temperature: Float, tint: Float, hue: Float, vignette: Float, shadows: Float, highlights: Float, exportFormat: String, jpegQuality: Int, vibrance: Float, exposure: Float, overlays: List<PhotoOverlayLayer> = emptyList(), brushStrokes: List<PhotoBrushStroke> = emptyList(), shapes: List<PhotoShapeLayer> = emptyList(), layerOrder: List<String> = emptyList(), mask: PhotoLayerMask = PhotoLayerMask()): Boolean {
    return try {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it, null, bounds)
        } ?: return false
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        val pixelCount = bounds.outWidth.toLong() * bounds.outHeight.toLong()
        val bytesPerPixel = if (mask.enabled && mask.strokes.isNotEmpty()) 22L else 14L
        if (pixelCount > Long.MAX_VALUE / bytesPerPixel) return false
        val runtime = Runtime.getRuntime()
        val usedHeap = runtime.totalMemory() - runtime.freeMemory()
        val availableHeap = (runtime.maxMemory() - usedHeap).coerceAtLeast(0L)
        // Reserve headroom for source, transform, tone-map, mask and encoder buffers.
        val estimatedPeakBytes = pixelCount * bytesPerPixel
        if (estimatedPeakBytes > (availableHeap / 5L) * 4L) return false
        val source = context.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it)
        } ?: return false
    var rotated: android.graphics.Bitmap = source
    if (rotation % 360f != 0f || flipHorizontal || flipVertical) {
        val matrix = android.graphics.Matrix().apply { postRotate(rotation); postScale(if (flipHorizontal) -1f else 1f, if (flipVertical) -1f else 1f) }
        rotated = android.graphics.Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }
    var cropped: android.graphics.Bitmap = rotated
    if (cropRatio > 0f) {
        val sourceRatio = rotated.width.toFloat() / rotated.height.toFloat()
        val cropWidth: Int
        val cropHeight: Int
        if (sourceRatio > cropRatio) {
            cropHeight = rotated.height
            cropWidth = (cropHeight * cropRatio).toInt().coerceIn(1, rotated.width)
        } else {
            cropWidth = rotated.width
            cropHeight = (cropWidth / cropRatio).toInt().coerceIn(1, rotated.height)
        }
        val maxLeft = (rotated.width - cropWidth) / 2
        val maxTop = (rotated.height - cropHeight) / 2
        val left = (maxLeft + cropOffsetX.coerceIn(-1f, 1f) * maxLeft).toInt().coerceIn(0, rotated.width - cropWidth)
        val top = (maxTop + cropOffsetY.coerceIn(-1f, 1f) * maxTop).toInt().coerceIn(0, rotated.height - cropHeight)
        cropped = android.graphics.Bitmap.createBitmap(rotated, left, top, cropWidth, cropHeight)
    }
    val output = android.graphics.Bitmap.createBitmap(cropped.width, cropped.height, android.graphics.Bitmap.Config.ARGB_8888)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { colorFilter = android.graphics.ColorMatrixColorFilter(editorMatrix(brightness, contrast, saturation, preset, temperature, tint, hue, exposure)) }
    android.graphics.Canvas(output).drawBitmap(cropped, 0f, 0f, paint)
    // The full-resolution base render now owns the pixel data; release decode/transform
    // intermediates before allocating tone and vibrance buffers to reduce peak memory.
    if (cropped !== rotated && !cropped.isRecycled) cropped.recycle()
    if (rotated !== source && !rotated.isRecycled) rotated.recycle()
    if (!source.isRecycled) source.recycle()
    val shadowAdjusted = applyShadowHighlightTone(output, shadows, highlights)
    val toned = applyVibrance(shadowAdjusted, vibrance)
    if (shadowAdjusted !== output && shadowAdjusted !== toned && !shadowAdjusted.isRecycled) shadowAdjusted.recycle()
    drawVignette(android.graphics.Canvas(toned), toned.width, toned.height, vignette)
    // Mask the photo layer before compositing independent annotation/text layers.
    PhotoMaskBitmapRenderer.apply(toned, mask, flattenToWhite = exportFormat == "JPEG")
    drawPhotoLayerStack(
        android.graphics.Canvas(toned), toned.width, toned.height,
        brushStrokes, shapes, overlays, layerOrder, toned, context
    )
    var outputUri: Uri? = null
    var outputCommitted = false
    val values = android.content.ContentValues().apply {
        put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "IA_Studio_" + System.currentTimeMillis() + if (exportFormat == "PNG") ".png" else ".jpg")
        put(android.provider.MediaStore.Images.Media.MIME_TYPE, if (exportFormat == "PNG") "image/png" else "image/jpeg")
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/IA Digital Studio")
            put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    return try {
        val target = context.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        outputUri = target
        val written = context.contentResolver.openOutputStream(target)?.use { stream ->
            if (exportFormat == "PNG") toned.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
            else toned.compress(android.graphics.Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(60, 100), stream)
        } ?: false
        if (written) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val completed = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                }
                context.contentResolver.update(target, completed, null, null)
            }
            outputCommitted = true
            true
        } else {
            false
        }
    } catch (_: Exception) { false } finally {
        if (!outputCommitted) outputUri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
        if (cropped !== rotated && !cropped.isRecycled) cropped.recycle()
        if (rotated !== source && !rotated.isRecycled) rotated.recycle()
        if (!source.isRecycled) source.recycle()
        if (!output.isRecycled) output.recycle()
        if (toned !== output && !toned.isRecycled) toned.recycle()
    }
    } catch (_: OutOfMemoryError) {
        false
    }
}




private fun applyBrushOpacity(colorHex: String, opacity: Float): String {
    val color = runCatching { android.graphics.Color.parseColor(colorHex) }
        .getOrDefault(android.graphics.Color.WHITE)
    val alpha = (opacity.coerceIn(0f, 1f) * 255f).toInt()
    return String.format(
        java.util.Locale.US,
        "#%08X",
        android.graphics.Color.argb(
            alpha,
            android.graphics.Color.red(color),
            android.graphics.Color.green(color),
            android.graphics.Color.blue(color)
        )
    )
}

private class PhotoBrushView(context: Context) : View(context) {
    private var enabled = false
    private var color = "#FFFFFFFF"
    private var strokeWidth = 0.008f
    private var eraser = false
    private var imageWidth = 0
    private var imageHeight = 0
    private var strokes: List<PhotoBrushStroke> = emptyList()
    private var shapes: List<PhotoShapeLayer> = emptyList()
    private var overlays: List<PhotoOverlayLayer> = emptyList()
    private var layerOrder: List<String> = emptyList()
    private var selectedLayerKey: String? = null
    private var onLayerSelected: (String?) -> Unit = {}
    private var selectionTouchX = 0f
    private var selectionTouchY = 0f
    private var selectionDownRawX = 0f
    private var selectionDownRawY = 0f
    private var selectedShapeAtDown: PhotoShapeLayer? = null
    private var selectedStrokeAtDown: PhotoBrushStroke? = null
    private var strokeResizeCorner = -1
    private var strokeDragStarted = false
    private var strokeRotateStarted = false
    private var strokeRotateStartAngle = 0f
    private var onStrokeUpdated: (PhotoBrushStroke) -> Unit = {}
    private var shapeResizeCorner = -1
    private var shapeRotateStarted = false
    private var shapeRotateStartAngle = 0f
    private var shapeRotateInitial = 0f
    private var shapeDragStarted = false
    private var onShapeUpdated: (PhotoShapeLayer) -> Unit = {}
    private var shapeMode: String = "free"
    private var renderLayers: Boolean = true
    private var backdrop: android.graphics.Bitmap? = null
    private var onStrokeFinished: (PhotoBrushStroke) -> Unit = {}
    private var onShapeFinished: (PhotoShapeLayer) -> Unit = {}
    private var shapeStartX = 0f
    private var shapeStartY = 0f
    private var shapeEndX = 0f
    private var shapeEndY = 0f
    private var shapeInProgress = false
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }
    private val activePoints = mutableListOf<Float>()

    fun setBrushState(
        enabled: Boolean,
        color: String,
        strokeWidth: Float,
        eraser: Boolean,
        imageWidth: Int,
        imageHeight: Int,
        strokes: List<PhotoBrushStroke>,
        shapes: List<PhotoShapeLayer>,
        overlays: List<PhotoOverlayLayer>,
        layerOrder: List<String>,
        selectedLayerKey: String? = null,
        onLayerSelected: (String?) -> Unit = {},
        onShapeUpdated: (PhotoShapeLayer) -> Unit = {},
        onStrokeUpdated: (PhotoBrushStroke) -> Unit = {},
        shapeMode: String,
        onStrokeFinished: (PhotoBrushStroke) -> Unit,
        onShapeFinished: (PhotoShapeLayer) -> Unit,
        backdrop: android.graphics.Bitmap? = null,
        renderLayers: Boolean = true
    ) {
        this.enabled = enabled
        this.color = color
        this.strokeWidth = strokeWidth
        this.eraser = eraser
        this.imageWidth = imageWidth
        this.imageHeight = imageHeight
        this.strokes = strokes
        this.shapes = shapes
        this.overlays = overlays
        this.layerOrder = layerOrder
        this.selectedLayerKey = selectedLayerKey
        this.onLayerSelected = onLayerSelected
        this.onShapeUpdated = onShapeUpdated
        this.onStrokeUpdated = onStrokeUpdated
        this.shapeMode = shapeMode
        this.renderLayers = renderLayers
        if (this.backdrop !== backdrop) {
            this.backdrop?.takeUnless { it.isRecycled }?.recycle()
            this.backdrop = backdrop
        }
        this.onStrokeFinished = onStrokeFinished
        this.onShapeFinished = onShapeFinished
        isClickable = true
        invalidate()
    }

    private fun imageRect(): android.graphics.RectF? {
        if (width <= 0 || height <= 0 || imageWidth <= 0 || imageHeight <= 0) return null
        val scale = minOf(width.toFloat() / imageWidth, height.toFloat() / imageHeight)
        val displayedWidth = imageWidth * scale
        val displayedHeight = imageHeight * scale
        val left = (width - displayedWidth) / 2f
        val top = (height - displayedHeight) / 2f
        return android.graphics.RectF(left, top, left + displayedWidth, top + displayedHeight)
    }

    override fun onDetachedFromWindow() {
        backdrop?.takeUnless { it.isRecycled }?.recycle()
        backdrop = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val rect = imageRect() ?: return
        val saveCount = canvas.saveLayer(rect, null)
        canvas.clipRect(rect)
        if (renderLayers) drawAnnotationStack(canvas, rect, backdrop)
        if (activePoints.size >= 4 && shapeMode == "free") {
            drawStroke(canvas, PhotoBrushStroke(activePoints.toList(), color, strokeWidth, eraser), rect)
        }
        if (shapeInProgress && shapeMode != "free") {
            drawShape(canvas, PhotoShapeLayer(shapeMode, shapeStartX, shapeStartY, shapeEndX, shapeEndY, color, strokeWidth), rect)
        }
        canvas.restoreToCount(saveCount)
        drawSelectionMarker(canvas, rect)
    }

    private fun drawSelectionMarker(canvas: android.graphics.Canvas, rect: android.graphics.RectF) {
        val key = selectedLayerKey ?: return
        val marker = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(177, 130, 255)
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = (resources.displayMetrics.density * 1.8f).coerceAtLeast(2f)
            pathEffect = android.graphics.DashPathEffect(floatArrayOf(8f, 5f), 0f)
        }
        when {
            key.startsWith("shape:") -> shapes.firstOrNull { "shape:${it.id}" == key && it.visible }?.let { shape ->
                val left = rect.left + minOf(shape.startX, shape.endX) * rect.width()
                val top = rect.top + minOf(shape.startY, shape.endY) * rect.height()
                val right = rect.left + maxOf(shape.startX, shape.endX) * rect.width()
                val bottom = rect.top + maxOf(shape.startY, shape.endY) * rect.height()
                val pad = resources.displayMetrics.density * 7f
                val centerX = (left + right) / 2f
                val centerY = (top + bottom) / 2f
                val markerSave = canvas.save()
                canvas.rotate(shape.rotation.coerceIn(-180f, 180f), centerX, centerY)
                canvas.drawRect(left - pad, top - pad, right + pad, bottom + pad, marker)
                if (!shape.locked) {
                    val handleRadius = resources.displayMetrics.density * 6f
                    val rotateHandleY = top - resources.displayMetrics.density * 27f
                    canvas.drawLine(centerX, top, centerX, rotateHandleY + handleRadius, marker)
                    val handlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.rgb(177, 130, 255)
                        style = android.graphics.Paint.Style.FILL
                    }
                    val handleStroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        style = android.graphics.Paint.Style.STROKE
                        strokeWidth = resources.displayMetrics.density * 1.5f
                    }
                    listOf(left to top, right to top, left to bottom, right to bottom, centerX to rotateHandleY).forEach { (x, y) ->
                        canvas.drawCircle(x, y, handleRadius, handlePaint)
                        canvas.drawCircle(x, y, handleRadius, handleStroke)
                    }
                }
                canvas.restoreToCount(markerSave)
            }
            key.startsWith("stroke:") -> strokes.firstOrNull { "stroke:${it.id}" == key && it.visible }?.let { stroke ->
                if (stroke.points.size >= 4) {
                    var minX = 1f; var minY = 1f; var maxX = 0f; var maxY = 0f
                    var i = 0
                    while (i + 1 < stroke.points.size) {
                        minX = minOf(minX, stroke.points[i]); maxX = maxOf(maxX, stroke.points[i])
                        minY = minOf(minY, stroke.points[i + 1]); maxY = maxOf(maxY, stroke.points[i + 1])
                        i += 2
                    }
                    val left = rect.left + minX * rect.width()
                    val top = rect.top + minY * rect.height()
                    val right = rect.left + maxX * rect.width()
                    val bottom = rect.top + maxY * rect.height()
                    val pad = resources.displayMetrics.density * 7f
                    canvas.drawRect(left - pad, top - pad, right + pad, bottom + pad, marker)
                    if (!stroke.locked) {
                        val radius = resources.displayMetrics.density * 6f
                        val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = android.graphics.Color.rgb(177, 130, 255)
                            style = android.graphics.Paint.Style.FILL
                        }
                        val outline = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = android.graphics.Color.WHITE
                            style = android.graphics.Paint.Style.STROKE
                            strokeWidth = resources.displayMetrics.density * 1.5f
                        }
                        val rotateY = top - resources.displayMetrics.density * 27f
                        val centerX = (left + right) / 2f
                        canvas.drawLine(centerX, top, centerX, rotateY + radius, marker)
                        listOf(left to top, right to top, left to bottom, right to bottom, centerX to rotateY).forEach { (x, y) ->
                            canvas.drawCircle(x, y, radius, fill)
                            canvas.drawCircle(x, y, radius, outline)
                        }
                    }
                }
            }
        }
    }

    private fun drawAnnotationStack(
        canvas: android.graphics.Canvas,
        rect: android.graphics.RectF,
        backdrop: android.graphics.Bitmap?
    ) {
        val strokeByKey = strokes.associateBy { "stroke:${it.id}" }
        val shapeByKey = shapes.associateBy { "shape:${it.id}" }
        val overlayByKey = overlays.associateBy { "overlay:${it.id}" }
        val fallback = strokes.map { "stroke:${it.id}" } + shapes.map { "shape:${it.id}" } + overlays.map { "overlay:${it.id}" }
        val keys = layerOrder.filter { it in strokeByKey || it in shapeByKey || it in overlayByKey }.distinct() +
            fallback.filterNot { it in layerOrder }
        val saveCount = canvas.saveLayer(rect, null)
        canvas.clipRect(rect)
        backdrop?.takeUnless { it.isRecycled }?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        val layerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND
            strokeJoin = android.graphics.Paint.Join.ROUND
        }
        keys.forEach { key ->
            when {
                strokeByKey.containsKey(key) -> {
                    val stroke = strokeByKey.getValue(key)
                    if (!stroke.visible || stroke.points.size < 4) return@forEach
                    layerPaint.xfermode = if (stroke.isEraser) android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR) else null
                    layerPaint.alpha = 255
                    layerPaint.color = runCatching { android.graphics.Color.parseColor(stroke.color) }.getOrDefault(android.graphics.Color.WHITE)
                    layerPaint.strokeWidth = (minOf(rect.width(), rect.height()) * stroke.width.coerceIn(0.001f, 0.05f)).coerceAtLeast(1f)
                    val path = android.graphics.Path().apply {
                        moveTo(rect.left + stroke.points[0] * rect.width(), rect.top + stroke.points[1] * rect.height())
                        var index = 2
                        while (index + 1 < stroke.points.size) {
                            lineTo(rect.left + stroke.points[index] * rect.width(), rect.top + stroke.points[index + 1] * rect.height())
                            index += 2
                        }
                    }
                    canvas.drawPath(path, layerPaint)
                    layerPaint.xfermode = null
                }
                shapeByKey.containsKey(key) -> {
                    val shape = shapeByKey.getValue(key)
                    if (!shape.visible) return@forEach
                    layerPaint.xfermode = null
                    layerPaint.alpha = 255
                    layerPaint.color = runCatching { android.graphics.Color.parseColor(shape.color) }.getOrDefault(android.graphics.Color.WHITE)
                    layerPaint.strokeWidth = (minOf(rect.width(), rect.height()) * shape.width.coerceIn(0.001f, 0.05f)).coerceAtLeast(1f)
                    val x1 = rect.left + shape.startX * rect.width()
                    val y1 = rect.top + shape.startY * rect.height()
                    val x2 = rect.left + shape.endX * rect.width()
                    val y2 = rect.top + shape.endY * rect.height()
                    val bounds = android.graphics.RectF(minOf(x1, x2), minOf(y1, y2), maxOf(x1, x2), maxOf(y1, y2))
                    val centerX = bounds.centerX()
                    val centerY = bounds.centerY()
                    val shapeSave = canvas.save()
                    canvas.rotate(shape.rotation.coerceIn(-180f, 180f), centerX, centerY)
                    when (shape.kind) {
                        "line" -> canvas.drawLine(x1, y1, x2, y2, layerPaint)
                        "rect" -> canvas.drawRect(bounds, layerPaint)
                        "ellipse" -> canvas.drawOval(bounds, layerPaint)
                    }
                    canvas.restoreToCount(shapeSave)
                }
                overlayByKey.containsKey(key) -> {
                    val item = overlayByKey.getValue(key)
                    if (!item.visible || item.text.isBlank()) return@forEach
                    layerPaint.xfermode = null
                    layerPaint.style = android.graphics.Paint.Style.FILL
                    layerPaint.color = runCatching { android.graphics.Color.parseColor(item.color) }.getOrDefault(android.graphics.Color.WHITE)
                    layerPaint.alpha = (android.graphics.Color.alpha(layerPaint.color) * item.opacity.coerceIn(0f, 1f)).toInt()
                    layerPaint.xfermode = when (item.blendMode) {
                        "MULTIPLY" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.MULTIPLY)
                        "SCREEN" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN)
                        "OVERLAY" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.OVERLAY)
                        "DARKEN" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DARKEN)
                        "LIGHTEN" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.LIGHTEN)
                        "ADD" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.ADD)
                        else -> null
                    }
                    val textPaint = android.text.TextPaint(layerPaint)
                    textPaint.textAlign = android.graphics.Paint.Align.LEFT
                    textPaint.textSize = (minOf(rect.width(), rect.height()) * 0.065f * item.scale.coerceIn(0.5f, 3f)).coerceIn(11f, 66f)
                    textPaint.typeface = resolvePhotoTypeface(context, item.fontFamily, item.kind, item.textStyle)
                    val paragraphAlignment = when (resolvePhotoTextParagraphAlignment(item.textAlignment, item.text)) {
                        "NORMAL" -> android.text.Layout.Alignment.ALIGN_NORMAL
                        "OPPOSITE" -> android.text.Layout.Alignment.ALIGN_OPPOSITE
                        else -> android.text.Layout.Alignment.ALIGN_CENTER
                    }
                    val layoutWidth = (rect.width() * 0.84f).toInt().coerceAtLeast(1)
                    val overlayText = truncatePhotoOverlayText(item.text)
                    val textLayout = android.text.StaticLayout.Builder
                        .obtain(overlayText, 0, overlayText.length, textPaint, layoutWidth)
                        .setAlignment(paragraphAlignment)
                        .setTextDirection(android.text.TextDirectionHeuristics.FIRSTSTRONG_LTR)
                        .setLineSpacing(textPaint.textSize * item.lineSpacing.coerceIn(-0.25f, 1f), 1f)
                        .setIncludePad(false)
                        .setMaxLines(4)
                        .setEllipsize(android.text.TextUtils.TruncateAt.END)
                        .build()
                    val centerX = rect.left + item.x.coerceIn(0f, 1f) * rect.width()
                    val centerY = rect.top + item.y.coerceIn(0f, 1f) * rect.height()
                    val layoutTop = (centerY - textLayout.height / 2f)
                        .coerceIn(rect.top, (rect.bottom - textLayout.height).coerceAtLeast(rect.top))
                    val rotationSave = canvas.save()
                    canvas.rotate(item.rotation.coerceIn(-180f, 180f), centerX, centerY)
                    canvas.translate(centerX - layoutWidth / 2f, layoutTop)
                    if (item.backgroundOpacity > 0f) {
                        val backgroundColor = runCatching { android.graphics.Color.parseColor(item.backgroundColor) }
                            .getOrDefault(android.graphics.Color.BLACK)
                        textPaint.xfermode = null
                        textPaint.style = android.graphics.Paint.Style.FILL
                        textPaint.color = backgroundColor
                        textPaint.alpha = (android.graphics.Color.alpha(backgroundColor) *
                            item.backgroundOpacity.coerceIn(0f, 1f) * item.opacity.coerceIn(0f, 1f)).toInt()
                        val left = (0 until textLayout.lineCount).minOfOrNull { textLayout.getLineLeft(it) } ?: 0f
                        val right = (0 until textLayout.lineCount).maxOfOrNull { textLayout.getLineRight(it) } ?: 0f
                        val horizontalPadding = textPaint.textSize * item.backgroundPadding.coerceIn(0f, 0.8f)
                        val verticalPadding = horizontalPadding * 0.55f
                        val bounds = android.graphics.RectF(
                            left - horizontalPadding, -verticalPadding,
                            right + horizontalPadding, textLayout.height + verticalPadding
                        )
                        val radius = textPaint.textSize * item.backgroundCornerRadius.coerceIn(0f, 1f)
                        canvas.drawRoundRect(bounds, radius, radius, textPaint)
                    }
                    textPaint.xfermode = layerPaint.xfermode
                    if (item.kind == "text" && item.outlineWidth > 0f) {
                        textPaint.shader = null
                        textPaint.clearShadowLayer()
                        textPaint.style = android.graphics.Paint.Style.STROKE
                        textPaint.strokeJoin = android.graphics.Paint.Join.ROUND
                        textPaint.strokeWidth = textPaint.textSize * item.outlineWidth.coerceIn(0f, 0.18f)
                        textPaint.color = runCatching { android.graphics.Color.parseColor(item.outlineColor) }
                            .getOrDefault(android.graphics.Color.BLACK)
                        textLayout.draw(canvas)
                    }
                    textPaint.style = android.graphics.Paint.Style.FILL
                    textPaint.color = runCatching { android.graphics.Color.parseColor(item.color) }
                        .getOrDefault(android.graphics.Color.WHITE)
                    val textOpacity = item.opacity.coerceIn(0f, 1f)
                    val gradientStart = runCatching { android.graphics.Color.parseColor(item.gradientStartColor) }.getOrNull()
                    val gradientEnd = runCatching { android.graphics.Color.parseColor(item.gradientEndColor) }.getOrNull()
                    if (gradientStart != null && gradientEnd != null) {
                        fun applyTextOpacity(color: Int): Int = android.graphics.Color.argb(
                            (android.graphics.Color.alpha(color) * textOpacity).toInt(),
                            android.graphics.Color.red(color), android.graphics.Color.green(color), android.graphics.Color.blue(color)
                        )
                        textPaint.alpha = 255
                        textPaint.shader = android.graphics.LinearGradient(
                            0f, 0f, layoutWidth.toFloat(), 0f,
                            applyTextOpacity(gradientStart), applyTextOpacity(gradientEnd),
                            android.graphics.Shader.TileMode.CLAMP
                        )
                    } else {
                        textPaint.shader = null
                        textPaint.alpha = (android.graphics.Color.alpha(textPaint.color) * textOpacity).toInt()
                    }
                    val shadowAlpha = (255f * item.shadowStrength.coerceIn(0f, 1f)).toInt()
                    if (shadowAlpha > 0 && item.shadowBlur > 0f) {
                        textPaint.setShadowLayer(
                            textPaint.textSize * item.shadowBlur.coerceIn(0f, 0.5f),
                            textPaint.textSize * item.shadowOffsetX.coerceIn(-0.5f, 0.5f),
                            textPaint.textSize * item.shadowOffsetY.coerceIn(-0.5f, 0.5f),
                            android.graphics.Color.argb(shadowAlpha, 0, 0, 0)
                        )
                    } else textPaint.clearShadowLayer()
                    textLayout.draw(canvas)
                    textPaint.shader = null
                    canvas.restoreToCount(rotationSave)
                    textPaint.xfermode = null
                    textPaint.clearShadowLayer()
                    layerPaint.xfermode = null
                    layerPaint.clearShadowLayer()
                    layerPaint.style = android.graphics.Paint.Style.STROKE
                }
            }
        }
        layerPaint.xfermode = null
        canvas.restoreToCount(saveCount)
    }

    private fun drawShape(canvas: android.graphics.Canvas, shape: PhotoShapeLayer, rect: android.graphics.RectF) {
        val left = rect.left + minOf(shape.startX, shape.endX) * rect.width()
        val top = rect.top + minOf(shape.startY, shape.endY) * rect.height()
        val right = rect.left + maxOf(shape.startX, shape.endX) * rect.width()
        val bottom = rect.top + maxOf(shape.startY, shape.endY) * rect.height()
        paint.xfermode = null
        paint.color = runCatching { android.graphics.Color.parseColor(shape.color) }.getOrDefault(android.graphics.Color.WHITE)
        paint.strokeWidth = (minOf(rect.width(), rect.height()) * shape.width.coerceIn(0.001f, 0.05f)).coerceAtLeast(1f)
        val bounds = android.graphics.RectF(left, top, right, bottom)
        when (shape.kind) {
            "line" -> canvas.drawLine(
                rect.left + shape.startX * rect.width(), rect.top + shape.startY * rect.height(),
                rect.left + shape.endX * rect.width(), rect.top + shape.endY * rect.height(), paint
            )
            "rect" -> canvas.drawRect(bounds, paint)
            "ellipse" -> canvas.drawOval(bounds, paint)
        }
    }

    private fun drawStroke(canvas: android.graphics.Canvas, stroke: PhotoBrushStroke, rect: android.graphics.RectF) {
        if (stroke.points.size < 4) return
        paint.xfermode = if (stroke.isEraser) {
            android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        } else {
            null
        }
        paint.color = runCatching { android.graphics.Color.parseColor(stroke.color) }
            .getOrDefault(android.graphics.Color.WHITE)
        paint.strokeWidth = (minOf(rect.width(), rect.height()) * stroke.width.coerceIn(0.001f, 0.05f)).coerceAtLeast(1f)
        val path = android.graphics.Path()
        path.moveTo(rect.left + stroke.points[0] * rect.width(), rect.top + stroke.points[1] * rect.height())
        var index = 2
        while (index + 1 < stroke.points.size) {
            path.lineTo(
                rect.left + stroke.points[index] * rect.width(),
                rect.top + stroke.points[index + 1] * rect.height()
            )
            index += 2
        }
        canvas.drawPath(path, paint)
    }

    private fun distanceToSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val dx = bx - ax
        val dy = by - ay
        val lengthSquared = dx * dx + dy * dy
        val t = if (lengthSquared <= 0.000001f) 0f else
            (((px - ax) * dx + (py - ay) * dy) / lengthSquared).coerceIn(0f, 1f)
        val nearestX = ax + t * dx
        val nearestY = ay + t * dy
        return kotlin.math.hypot(px - nearestX, py - nearestY)
    }

    private fun hitTestLayer(x: Float, y: Float, rect: android.graphics.RectF): String? {
        val tolerance = (resources.displayMetrics.density * 18f / minOf(rect.width(), rect.height()).coerceAtLeast(1f))
            .coerceIn(0.012f, 0.06f)
        val fallback = strokes.map { "stroke:${it.id}" } + shapes.map { "shape:${it.id}" }
        val orderedKeys = (layerOrder.asReversed() + fallback.asReversed()).distinct()
        orderedKeys.forEach { key ->
            if (key.startsWith("stroke:")) {
                val stroke = strokes.firstOrNull { "stroke:${it.id}" == key && it.visible }
                    ?: return@forEach
                if (stroke.points.size < 4) return@forEach
                val radius = maxOf(tolerance, stroke.width * 1.8f)
                var i = 0
                while (i + 3 < stroke.points.size) {
                    if (distanceToSegment(x, y, stroke.points[i], stroke.points[i + 1], stroke.points[i + 2], stroke.points[i + 3]) <= radius) {
                        return key
                    }
                    i += 2
                }
            } else if (key.startsWith("shape:")) {
                val shape = shapes.firstOrNull { "shape:${it.id}" == key && it.visible }
                    ?: return@forEach
                val left = minOf(shape.startX, shape.endX)
                val right = maxOf(shape.startX, shape.endX)
                val top = minOf(shape.startY, shape.endY)
                val bottom = maxOf(shape.startY, shape.endY)
                val centerX = (left + right) / 2f
                val centerY = (top + bottom) / 2f
                val radians = Math.toRadians(-shape.rotation.toDouble())
                val cos = kotlin.math.cos(radians).toFloat()
                val sin = kotlin.math.sin(radians).toFloat()
                val offsetX = x - centerX
                val offsetY = y - centerY
                val localX = centerX + offsetX * cos - offsetY * sin
                val localY = centerY + offsetX * sin + offsetY * cos
                val hit = when (shape.kind) {
                    "line" -> distanceToSegment(localX, localY, shape.startX, shape.startY, shape.endX, shape.endY) <= maxOf(tolerance, shape.width * 1.8f)
                    "ellipse" -> {
                        val rx = maxOf((right - left) / 2f, tolerance)
                        val ry = maxOf((bottom - top) / 2f, tolerance)
                        val nx = (localX - centerX) / rx
                        val ny = (localY - centerY) / ry
                        kotlin.math.abs(kotlin.math.sqrt(nx * nx + ny * ny) - 1f) <= tolerance * 2f / minOf(rx, ry)
                    }
                    else -> localX >= left - tolerance && localX <= right + tolerance && localY >= top - tolerance && localY <= bottom + tolerance &&
                        (kotlin.math.abs(localX - left) <= tolerance * 1.5f || kotlin.math.abs(localX - right) <= tolerance * 1.5f ||
                         kotlin.math.abs(localY - top) <= tolerance * 1.5f || kotlin.math.abs(localY - bottom) <= tolerance * 1.5f)
                }
                if (hit) return key
            }
        }
        return null
    }

    override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
        val rect = imageRect() ?: return false
        fun normalizedX(x: Float) = ((x - rect.left) / rect.width()).coerceIn(0f, 1f)
        fun normalizedY(y: Float) = ((y - rect.top) / rect.height()).coerceIn(0f, 1f)
        if (!enabled) {
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    if (!rect.contains(event.x, event.y)) return false
                    selectionTouchX = normalizedX(event.x)
                    selectionTouchY = normalizedY(event.y)
                    selectionDownRawX = event.rawX
                    selectionDownRawY = event.rawY
                    shapeDragStarted = false
                    shapeResizeCorner = -1
                    shapeRotateStarted = false
                    selectedStrokeAtDown = null
                    strokeResizeCorner = -1
                    strokeDragStarted = false
                    val currentlySelectedStroke = selectedLayerKey?.takeIf { it.startsWith("stroke:") }
                        ?.let { selectedKey -> strokes.firstOrNull { ("stroke:" + it.id) == selectedKey && it.visible && !it.locked && it.points.size >= 4 } }
                    if (currentlySelectedStroke != null) {
                        var minX = 1f; var minY = 1f; var maxX = 0f; var maxY = 0f
                        var pointIndex = 0
                        while (pointIndex + 1 < currentlySelectedStroke.points.size) {
                            minX = minOf(minX, currentlySelectedStroke.points[pointIndex])
                            maxX = maxOf(maxX, currentlySelectedStroke.points[pointIndex])
                            minY = minOf(minY, currentlySelectedStroke.points[pointIndex + 1])
                            maxY = maxOf(maxY, currentlySelectedStroke.points[pointIndex + 1])
                            pointIndex += 2
                        }
                        val corners = listOf(minX to minY, maxX to minY, minX to maxY, maxX to maxY)
                        val handleTolerance = (resources.displayMetrics.density * 18f / minOf(rect.width(), rect.height()).coerceAtLeast(1f)).coerceAtLeast(0.018f)
                        val centerX = (minX + maxX) / 2f
                        val centerY = (minY + maxY) / 2f
                        val rotateHandleX = centerX
                        val rotateHandleY = minY - resources.displayMetrics.density * 27f / rect.height()
                        strokeRotateStarted = !currentlySelectedStroke.locked &&
                            kotlin.math.hypot(selectionTouchX - rotateHandleX, selectionTouchY - rotateHandleY) <= handleTolerance
                        if (strokeRotateStarted) {
                            strokeRotateStartAngle = Math.toDegrees(kotlin.math.atan2(
                                (selectionTouchY - centerY).toDouble(), (selectionTouchX - centerX).toDouble()
                            )).toFloat()
                        } else {
                            strokeResizeCorner = if (!currentlySelectedStroke.locked) corners.indexOfFirst { (x, y) ->
                                kotlin.math.hypot(selectionTouchX - x, selectionTouchY - y) <= handleTolerance
                            } else -1
                        }
                        val insideStrokeBounds = selectionTouchX >= minX - handleTolerance &&
                            selectionTouchX <= maxX + handleTolerance &&
                            selectionTouchY >= minY - handleTolerance &&
                            selectionTouchY <= maxY + handleTolerance
                        if (insideStrokeBounds || strokeResizeCorner >= 0 || strokeRotateStarted) {
                            selectedStrokeAtDown = currentlySelectedStroke
                        }
                    }
                    val currentlySelectedShape = selectedLayerKey?.takeIf { it.startsWith("shape:") }
                        ?.let { selectedKey -> shapes.firstOrNull { ("shape:" + it.id) == selectedKey && it.visible && !it.locked } }
                    if (currentlySelectedShape != null) {
                        val points = listOf(
                            minOf(currentlySelectedShape.startX, currentlySelectedShape.endX) to minOf(currentlySelectedShape.startY, currentlySelectedShape.endY),
                            maxOf(currentlySelectedShape.startX, currentlySelectedShape.endX) to minOf(currentlySelectedShape.startY, currentlySelectedShape.endY),
                            minOf(currentlySelectedShape.startX, currentlySelectedShape.endX) to maxOf(currentlySelectedShape.startY, currentlySelectedShape.endY),
                            maxOf(currentlySelectedShape.startX, currentlySelectedShape.endX) to maxOf(currentlySelectedShape.startY, currentlySelectedShape.endY)
                        )
                        val handleTolerance = (resources.displayMetrics.density * 18f / minOf(rect.width(), rect.height()).coerceAtLeast(1f)).coerceAtLeast(0.018f)
                        val centerX = (currentlySelectedShape.startX + currentlySelectedShape.endX) / 2f
                        val centerY = (currentlySelectedShape.startY + currentlySelectedShape.endY) / 2f
                        val rotateHandleX = centerX
                        val rotateHandleY = minOf(currentlySelectedShape.startY, currentlySelectedShape.endY) -
                            (resources.displayMetrics.density * 27f / rect.height())
                        val markerRadians = Math.toRadians(-currentlySelectedShape.rotation.toDouble())
                        val markerCos = kotlin.math.cos(markerRadians).toFloat()
                        val markerSin = kotlin.math.sin(markerRadians).toFloat()
                        val touchOffsetX = selectionTouchX - centerX
                        val touchOffsetY = selectionTouchY - centerY
                        val localTouchX = centerX + touchOffsetX * markerCos - touchOffsetY * markerSin
                        val localTouchY = centerY + touchOffsetX * markerSin + touchOffsetY * markerCos
                        if (kotlin.math.hypot(localTouchX - rotateHandleX, localTouchY - rotateHandleY) <= handleTolerance) {
                            shapeRotateStarted = true
                            shapeRotateStartAngle = Math.toDegrees(kotlin.math.atan2(
                                (selectionTouchY - centerY).toDouble(), (selectionTouchX - centerX).toDouble()
                            )).toFloat()
                            shapeRotateInitial = currentlySelectedShape.rotation
                            selectedShapeAtDown = currentlySelectedShape
                        } else {
                            shapeResizeCorner = points.indexOfFirst { (hx, hy) ->
                                kotlin.math.hypot(localTouchX - hx, localTouchY - hy) <= handleTolerance
                            }
                            if (shapeResizeCorner >= 0) selectedShapeAtDown = currentlySelectedShape
                        }
                    }
                    if (selectedShapeAtDown == null && selectedStrokeAtDown == null) {
                        val key = hitTestLayer(selectionTouchX, selectionTouchY, rect)
                        selectedShapeAtDown = key?.takeIf { it.startsWith("shape:") }
                            ?.let { shapeKey -> shapes.firstOrNull { ("shape:" + it.id) == shapeKey && it.visible && !it.locked } }
                        selectedStrokeAtDown = key?.takeIf { it.startsWith("stroke:") }
                            ?.let { strokeKey -> strokes.firstOrNull { ("stroke:" + it.id) == strokeKey && it.visible } }
                    }
                    selectedShapeAtDown?.let { onLayerSelected("shape:" + it.id) }
                    selectedStrokeAtDown?.let { onLayerSelected("stroke:" + it.id) }
                    parent?.requestDisallowInterceptTouchEvent(selectedShapeAtDown != null || selectedStrokeAtDown != null)
                    return true
                }
                android.view.MotionEvent.ACTION_MOVE -> {
                    val original = selectedShapeAtDown
                    if (original != null) {
                        val dxPx = event.rawX - selectionDownRawX
                        val dyPx = event.rawY - selectionDownRawY
                        val slop = android.view.ViewConfiguration.get(context).scaledTouchSlop
                        if (!shapeDragStarted && dxPx * dxPx + dyPx * dyPx >= slop * slop) shapeDragStarted = true
                        if (shapeDragStarted) {
                            val dx = dxPx / rect.width()
                            val dy = dyPx / rect.height()
                            if (shapeRotateStarted) {
                                val centerX = (original.startX + original.endX) / 2f
                                val centerY = (original.startY + original.endY) / 2f
                                val currentAngle = Math.toDegrees(kotlin.math.atan2(
                                    (normalizedY(event.y) - centerY).toDouble(),
                                    (normalizedX(event.x) - centerX).toDouble()
                                )).toFloat()
                                val delta = ((currentAngle - shapeRotateStartAngle + 540f) % 360f) - 180f
                                onShapeUpdated(original.copy(rotation = (shapeRotateInitial + delta).coerceIn(-180f, 180f)))
                            } else if (shapeResizeCorner >= 0) {
                                val left = minOf(original.startX, original.endX)
                                val right = maxOf(original.startX, original.endX)
                                val top = minOf(original.startY, original.endY)
                                val bottom = maxOf(original.startY, original.endY)
                                val opposite = when (shapeResizeCorner) {
                                    0 -> right to bottom
                                    1 -> left to bottom
                                    2 -> right to top
                                    else -> left to top
                                }
                                val resizeCenterX = (original.startX + original.endX) / 2f
                                val resizeCenterY = (original.startY + original.endY) / 2f
                                val resizeRadians = Math.toRadians(-original.rotation.toDouble())
                                val resizeCos = kotlin.math.cos(resizeRadians).toFloat()
                                val resizeSin = kotlin.math.sin(resizeRadians).toFloat()
                                val currentX = normalizedX(event.x) - resizeCenterX
                                val currentY = normalizedY(event.y) - resizeCenterY
                                val movingX = (resizeCenterX + currentX * resizeCos - currentY * resizeSin).coerceIn(0f, 1f)
                                val movingY = (resizeCenterY + currentX * resizeSin + currentY * resizeCos).coerceIn(0f, 1f)
                                val minSide = 0.008f
                                val newX = if (kotlin.math.abs(movingX - opposite.first) < minSide)
                                    opposite.first + if (movingX < opposite.first) -minSide else minSide else movingX
                                val newY = if (kotlin.math.abs(movingY - opposite.second) < minSide)
                                    opposite.second + if (movingY < opposite.second) -minSide else minSide else movingY
                                onShapeUpdated(original.copy(
                                    startX = opposite.first, startY = opposite.second,
                                    endX = newX.coerceIn(0f, 1f), endY = newY.coerceIn(0f, 1f)
                                ))
                            } else {
                                val minX = minOf(original.startX, original.endX)
                                val maxX = maxOf(original.startX, original.endX)
                                val minY = minOf(original.startY, original.endY)
                                val maxY = maxOf(original.startY, original.endY)
                                val safeDx = dx.coerceIn(-minX, 1f - maxX)
                                val safeDy = dy.coerceIn(-minY, 1f - maxY)
                                onShapeUpdated(original.copy(
                                    startX = original.startX + safeDx,
                                    endX = original.endX + safeDx,
                                    startY = original.startY + safeDy,
                                    endY = original.endY + safeDy
                                ))
                            }
                            invalidate()
                        }
                        return true
                    } else if (selectedStrokeAtDown != null) {
                        val originalStroke = selectedStrokeAtDown!!
                        val dxPx = event.rawX - selectionDownRawX
                        val dyPx = event.rawY - selectionDownRawY
                        val slop = android.view.ViewConfiguration.get(context).scaledTouchSlop
                        if (!strokeDragStarted && dxPx * dxPx + dyPx * dyPx >= slop * slop) strokeDragStarted = true
                        if (strokeDragStarted && !originalStroke.locked) {
                            val points = originalStroke.points
                            var minX = 1f; var minY = 1f; var maxX = 0f; var maxY = 0f
                            var pointIndex = 0
                            while (pointIndex + 1 < points.size) {
                                minX = minOf(minX, points[pointIndex]); maxX = maxOf(maxX, points[pointIndex])
                                minY = minOf(minY, points[pointIndex + 1]); maxY = maxOf(maxY, points[pointIndex + 1])
                                pointIndex += 2
                            }
                            val pointerX = normalizedX(event.x)
                            val pointerY = normalizedY(event.y)
                            val transformed = points.toMutableList()
                            if (strokeRotateStarted) {
                                val centerX = (minX + maxX) / 2f
                                val centerY = (minY + maxY) / 2f
                                val currentAngle = Math.toDegrees(kotlin.math.atan2(
                                    (pointerY - centerY).toDouble(), (pointerX - centerX).toDouble()
                                )).toFloat()
                                val delta = Math.toRadians((((currentAngle - strokeRotateStartAngle + 540f) % 360f) - 180f).toDouble())
                                val cos = kotlin.math.cos(delta).toFloat()
                                val sin = kotlin.math.sin(delta).toFloat()
                                var index = 0
                                while (index + 1 < transformed.size) {
                                    val offsetX = points[index] - centerX
                                    val offsetY = points[index + 1] - centerY
                                    transformed[index] = (centerX + offsetX * cos - offsetY * sin).coerceIn(0f, 1f)
                                    transformed[index + 1] = (centerY + offsetX * sin + offsetY * cos).coerceIn(0f, 1f)
                                    index += 2
                                }
                            } else if (strokeResizeCorner >= 0) {
                                val opposite = when (strokeResizeCorner) {
                                    0 -> maxX to maxY
                                    1 -> minX to maxY
                                    2 -> maxX to minY
                                    else -> minX to minY
                                }
                                val movingX = if (kotlin.math.abs(pointerX - opposite.first) < 0.008f)
                                    opposite.first + if (pointerX < opposite.first) -0.008f else 0.008f else pointerX
                                val movingY = if (kotlin.math.abs(pointerY - opposite.second) < 0.008f)
                                    opposite.second + if (pointerY < opposite.second) -0.008f else 0.008f else pointerY
                                val targetLeft = minOf(opposite.first, movingX)
                                val targetRight = maxOf(opposite.first, movingX)
                                val targetTop = minOf(opposite.second, movingY)
                                val targetBottom = maxOf(opposite.second, movingY)
                                val sourceWidth = (maxX - minX).coerceAtLeast(0.0001f)
                                val sourceHeight = (maxY - minY).coerceAtLeast(0.0001f)
                                var index = 0
                                while (index + 1 < transformed.size) {
                                    val tx = (transformed[index] - minX) / sourceWidth
                                    val ty = (transformed[index + 1] - minY) / sourceHeight
                                    transformed[index] = (targetLeft + tx * (targetRight - targetLeft)).coerceIn(0f, 1f)
                                    transformed[index + 1] = (targetTop + ty * (targetBottom - targetTop)).coerceIn(0f, 1f)
                                    index += 2
                                }
                            } else {
                                val dx = (dxPx / rect.width()).coerceIn(-minX, 1f - maxX)
                                val dy = (dyPx / rect.height()).coerceIn(-minY, 1f - maxY)
                                var index = 0
                                while (index + 1 < transformed.size) {
                                    transformed[index] = (transformed[index] + dx).coerceIn(0f, 1f)
                                    transformed[index + 1] = (transformed[index + 1] + dy).coerceIn(0f, 1f)
                                    index += 2
                                }
                            }
                            onStrokeUpdated(originalStroke.copy(points = transformed))
                            invalidate()
                        }
                        return true
                    }
                }
                android.view.MotionEvent.ACTION_UP -> {
                    if (selectedStrokeAtDown != null) {
                        if (!strokeDragStarted) onLayerSelected("stroke:" + selectedStrokeAtDown!!.id)
                        selectedStrokeAtDown = null
                        strokeResizeCorner = -1
                        strokeRotateStarted = false
                        strokeDragStarted = false
                        parent?.requestDisallowInterceptTouchEvent(false)
                        invalidate()
                        return true
                    }
                    if (selectedShapeAtDown != null) {
                        if (!shapeDragStarted) onLayerSelected("shape:" + selectedShapeAtDown!!.id)
                        selectedShapeAtDown = null
                        shapeResizeCorner = -1
                        shapeRotateStarted = false
                        shapeDragStarted = false
                        parent?.requestDisallowInterceptTouchEvent(false)
                        invalidate()
                        return true
                    }
                    val key = hitTestLayer(normalizedX(event.x), normalizedY(event.y), rect)
                        ?: hitTestLayer(selectionTouchX, selectionTouchY, rect)
                    onLayerSelected(key)
                    invalidate()
                    return true
                }
                android.view.MotionEvent.ACTION_CANCEL -> {
                    selectedShapeAtDown = null
                    selectedStrokeAtDown = null
                    strokeResizeCorner = -1
                    strokeRotateStarted = false
                    strokeDragStarted = false
                    shapeResizeCorner = -1
                    shapeRotateStarted = false
                    shapeDragStarted = false
                    parent?.requestDisallowInterceptTouchEvent(false)
                    return true
                }
            }
            return true
        }
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                if (!rect.contains(event.x, event.y)) return false
                parent?.requestDisallowInterceptTouchEvent(true)
                if (shapeMode != "free" && !eraser) {
                    shapeStartX = normalizedX(event.x)
                    shapeStartY = normalizedY(event.y)
                    shapeEndX = shapeStartX
                    shapeEndY = shapeStartY
                    shapeInProgress = true
                } else {
                    activePoints.clear()
                    activePoints.add(normalizedX(event.x))
                    activePoints.add(normalizedY(event.y))
                }
                invalidate()
                return true
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                if (shapeInProgress) {
                    shapeEndX = normalizedX(event.x)
                    shapeEndY = normalizedY(event.y)
                } else if (activePoints.isNotEmpty() && activePoints.size < 2000) {
                    activePoints.add(normalizedX(event.x))
                    activePoints.add(normalizedY(event.y))
                }
                invalidate()
                return shapeInProgress || activePoints.isNotEmpty()
            }
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                if (shapeInProgress && event.actionMasked == android.view.MotionEvent.ACTION_UP) {
                    shapeEndX = normalizedX(event.x)
                    shapeEndY = normalizedY(event.y)
                    onShapeFinished(PhotoShapeLayer(shapeMode, shapeStartX, shapeStartY, shapeEndX, shapeEndY, color, strokeWidth))
                } else if (activePoints.size >= 4 && event.actionMasked == android.view.MotionEvent.ACTION_UP) {
                    onStrokeFinished(PhotoBrushStroke(activePoints.toList(), color, strokeWidth, eraser))
                }
                val hadStroke = shapeInProgress || activePoints.isNotEmpty()
                shapeInProgress = false
                activePoints.clear()
                parent?.requestDisallowInterceptTouchEvent(false)
                invalidate()
                return hadStroke
            }
        }
        return shapeInProgress || activePoints.isNotEmpty()
    }
}

private fun drawPhotoBrushStrokes(
    canvas: android.graphics.Canvas,
    width: Int,
    height: Int,
    strokes: List<PhotoBrushStroke>
) {
    if (width <= 0 || height <= 0) return
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }
    val layerSaveCount = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
    strokes.take(100).filter { it.visible }.forEach { stroke ->
        if (stroke.points.size < 4) return@forEach
        paint.xfermode = if (stroke.isEraser) {
            android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        } else {
            null
        }
        paint.color = runCatching { android.graphics.Color.parseColor(stroke.color) }
            .getOrDefault(android.graphics.Color.WHITE)
        paint.strokeWidth = (minOf(width, height) * stroke.width.coerceIn(0.001f, 0.05f)).coerceAtLeast(1f)
        val path = android.graphics.Path()
        path.moveTo(stroke.points[0] * width, stroke.points[1] * height)
        var index = 2
        while (index + 1 < stroke.points.size) {
            path.lineTo(stroke.points[index] * width, stroke.points[index + 1] * height)
            index += 2
        }
        canvas.drawPath(path, paint)
    }
    paint.xfermode = null
    canvas.restoreToCount(layerSaveCount)
}

private fun drawPhotoShapes(canvas: android.graphics.Canvas, width: Int, height: Int, shapes: List<PhotoShapeLayer>) {
    if (width <= 0 || height <= 0) return
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }
    shapes.take(100).filter { it.visible }.forEach { shape ->
        paint.color = runCatching { android.graphics.Color.parseColor(shape.color) }.getOrDefault(android.graphics.Color.WHITE)
        paint.strokeWidth = (minOf(width, height) * shape.width.coerceIn(0.001f, 0.05f)).coerceAtLeast(1f)
        val x1 = shape.startX.coerceIn(0f, 1f) * width
        val y1 = shape.startY.coerceIn(0f, 1f) * height
        val x2 = shape.endX.coerceIn(0f, 1f) * width
        val y2 = shape.endY.coerceIn(0f, 1f) * height
        val bounds = android.graphics.RectF(minOf(x1, x2), minOf(y1, y2), maxOf(x1, x2), maxOf(y1, y2))
        when (shape.kind) {
            "line" -> canvas.drawLine(x1, y1, x2, y2, paint)
            "rect" -> canvas.drawRect(bounds, paint)
            "ellipse" -> canvas.drawOval(bounds, paint)
        }
    }
}

private fun drawPhotoOverlays(
    canvas: android.graphics.Canvas,
    width: Int,
    height: Int,
    overlays: List<PhotoOverlayLayer>
) {
    if (width <= 0 || height <= 0) return
    overlays.take(40).filter { it.visible }.forEach { layer ->
        val text = layer.text.take(120)
        if (text.isBlank()) return@forEach
        val overlayColor = runCatching { android.graphics.Color.parseColor(layer.color) }
            .getOrDefault(android.graphics.Color.WHITE)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = overlayColor
            alpha = (android.graphics.Color.alpha(overlayColor) * layer.opacity.coerceIn(0f, 1f)).toInt()
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = (minOf(width, height) * 0.065f * layer.scale.coerceIn(0.5f, 3f))
                .coerceIn(18f, 240f)
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
            setShadowLayer(textSize * 0.12f, textSize * 0.025f, textSize * 0.04f, android.graphics.Color.BLACK)
        }
        val x = layer.x.coerceIn(0f, 1f) * width
        val metrics = paint.fontMetrics
        val baseline = (layer.y.coerceIn(0f, 1f) * height -
            (metrics.ascent + metrics.descent) / 2f)
            .coerceIn(-metrics.ascent, height.toFloat() - metrics.descent)
        canvas.drawText(text, x, baseline, paint)
    }
}

/**
 * Draws every annotation on one transparent layer in persisted bottom-to-top order.
 * Eraser strokes clear annotation pixels only and never erase the source photograph.
 */
private fun drawPhotoLayerStack(
    canvas: android.graphics.Canvas,
    width: Int,
    height: Int,
    strokes: List<PhotoBrushStroke>,
    shapes: List<PhotoShapeLayer>,
    overlays: List<PhotoOverlayLayer>,
    order: List<String>,
    backdrop: android.graphics.Bitmap,
    context: Context
) {
    if (width <= 0 || height <= 0 || backdrop.isRecycled) return
    val strokeById = strokes.associateBy { "stroke:${it.id}" }
    val shapeById = shapes.associateBy { "shape:${it.id}" }
    val overlayById = overlays.associateBy { "overlay:${it.id}" }
    val allKeys = order.filter { it in strokeById || it in shapeById || it in overlayById }.distinct() +
        (strokes.map { "stroke:${it.id}" } + shapes.map { "shape:${it.id}" } + overlays.map { "overlay:${it.id}" })
            .filterNot { it in order }
    val layerSaveCount = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
    // Blend modes sample the photo inside this offscreen layer. CLEAR erasers
    // remove only this copied backdrop, revealing the untouched photo below.
    canvas.drawBitmap(backdrop, 0f, 0f, null)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }
    allKeys.forEach { key ->
        when {
            strokeById.containsKey(key) -> {
                val stroke = strokeById.getValue(key)
                if (!stroke.visible || stroke.points.size < 4) return@forEach
                paint.xfermode = if (stroke.isEraser) {
                    android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
                } else null
                paint.alpha = 255
                paint.color = runCatching { android.graphics.Color.parseColor(stroke.color) }
                    .getOrDefault(android.graphics.Color.WHITE)
                paint.strokeWidth = (minOf(width, height) * stroke.width.coerceIn(0.001f, 0.05f)).coerceAtLeast(1f)
                val path = android.graphics.Path().apply {
                    moveTo(stroke.points[0] * width, stroke.points[1] * height)
                    var index = 2
                    while (index + 1 < stroke.points.size) {
                        lineTo(stroke.points[index] * width, stroke.points[index + 1] * height)
                        index += 2
                    }
                }
                canvas.drawPath(path, paint)
                paint.xfermode = null
            }
            shapeById.containsKey(key) -> {
                val shape = shapeById.getValue(key)
                if (!shape.visible) return@forEach
                paint.xfermode = null
                paint.alpha = 255
                paint.color = runCatching { android.graphics.Color.parseColor(shape.color) }
                    .getOrDefault(android.graphics.Color.WHITE)
                paint.strokeWidth = (minOf(width, height) * shape.width.coerceIn(0.001f, 0.05f)).coerceAtLeast(1f)
                val x1 = shape.startX.coerceIn(0f, 1f) * width
                val y1 = shape.startY.coerceIn(0f, 1f) * height
                val x2 = shape.endX.coerceIn(0f, 1f) * width
                val y2 = shape.endY.coerceIn(0f, 1f) * height
                val bounds = android.graphics.RectF(minOf(x1, x2), minOf(y1, y2), maxOf(x1, x2), maxOf(y1, y2))
                when (shape.kind) {
                    "line" -> canvas.drawLine(x1, y1, x2, y2, paint)
                    "rect" -> canvas.drawRect(bounds, paint)
                    "ellipse" -> canvas.drawOval(bounds, paint)
                }
            }
            overlayById.containsKey(key) -> {
                val item = overlayById.getValue(key)
                if (!item.visible || item.text.isBlank()) return@forEach
                val textPaint = android.text.TextPaint(paint)
                textPaint.xfermode = null
                textPaint.style = android.graphics.Paint.Style.FILL
                textPaint.color = runCatching { android.graphics.Color.parseColor(item.color) }
                    .getOrDefault(android.graphics.Color.WHITE)
                textPaint.alpha = (android.graphics.Color.alpha(textPaint.color) * item.opacity.coerceIn(0f, 1f)).toInt()
                textPaint.xfermode = when (item.blendMode) {
                    "MULTIPLY" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.MULTIPLY)
                    "SCREEN" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN)
                    "OVERLAY" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.OVERLAY)
                    "DARKEN" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DARKEN)
                    "LIGHTEN" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.LIGHTEN)
                    "ADD" -> android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.ADD)
                    else -> null
                }
                textPaint.textAlign = android.graphics.Paint.Align.LEFT
                textPaint.textSize = (minOf(width, height) * 0.065f * item.scale.coerceIn(0.5f, 3f)).coerceIn(18f, 240f)
                textPaint.typeface = resolvePhotoTypeface(context, item.fontFamily, item.kind, item.textStyle)
                val paragraphAlignment = when (resolvePhotoTextParagraphAlignment(item.textAlignment, item.text)) {
                    "NORMAL" -> android.text.Layout.Alignment.ALIGN_NORMAL
                    "OPPOSITE" -> android.text.Layout.Alignment.ALIGN_OPPOSITE
                    else -> android.text.Layout.Alignment.ALIGN_CENTER
                }
                val layoutWidth = (width * 0.84f).toInt().coerceAtLeast(1)
                val overlayText = truncatePhotoOverlayText(item.text)
                val textLayout = android.text.StaticLayout.Builder
                    .obtain(overlayText, 0, overlayText.length, textPaint, layoutWidth)
                    .setAlignment(paragraphAlignment)
                    .setTextDirection(android.text.TextDirectionHeuristics.FIRSTSTRONG_LTR)
                    .setLineSpacing(textPaint.textSize * item.lineSpacing.coerceIn(-0.25f, 1f), 1f)
                    .setIncludePad(false)
                    .setMaxLines(4)
                        .setEllipsize(android.text.TextUtils.TruncateAt.END)
                    .build()
                val centerX = item.x.coerceIn(0f, 1f) * width
                val centerY = item.y.coerceIn(0f, 1f) * height
                val layoutTop = (centerY - textLayout.height / 2f)
                    .coerceIn(0f, (height - textLayout.height).coerceAtLeast(0).toFloat())
                val rotationSave = canvas.save()
                canvas.rotate(item.rotation.coerceIn(-180f, 180f), centerX, centerY)
                canvas.translate(centerX - layoutWidth / 2f, layoutTop)
                if (item.backgroundOpacity > 0f) {
                    val backgroundColor = runCatching { android.graphics.Color.parseColor(item.backgroundColor) }
                        .getOrDefault(android.graphics.Color.BLACK)
                    textPaint.xfermode = null
                    textPaint.style = android.graphics.Paint.Style.FILL
                    textPaint.color = backgroundColor
                    textPaint.alpha = (android.graphics.Color.alpha(backgroundColor) * item.backgroundOpacity.coerceIn(0f, 1f) * item.opacity.coerceIn(0f, 1f)).toInt()
                    val left = (0 until textLayout.lineCount).minOfOrNull { textLayout.getLineLeft(it) } ?: 0f
                    val right = (0 until textLayout.lineCount).maxOfOrNull { textLayout.getLineRight(it) } ?: 0f
                    val horizontalPadding = textPaint.textSize * item.backgroundPadding.coerceIn(0f, 0.8f)
                    val verticalPadding = textPaint.textSize * item.backgroundPadding.coerceIn(0f, 0.8f) * 0.55f
                    val backgroundBounds = android.graphics.RectF(
                        left - horizontalPadding,
                        -verticalPadding,
                        right + horizontalPadding,
                        textLayout.height + verticalPadding
                    )
                    val cornerRadius = textPaint.textSize * item.backgroundCornerRadius.coerceIn(0f, 1f)
                    canvas.drawRoundRect(backgroundBounds, cornerRadius, cornerRadius, textPaint)
                }
                if (item.kind == "text" && item.outlineWidth > 0f) {
                    textPaint.shader = null
                    textPaint.clearShadowLayer()
                    textPaint.style = android.graphics.Paint.Style.STROKE
                    textPaint.strokeJoin = android.graphics.Paint.Join.ROUND
                    textPaint.strokeWidth = textPaint.textSize * item.outlineWidth.coerceIn(0f, 0.18f)
                    textPaint.color = runCatching { android.graphics.Color.parseColor(item.outlineColor) }
                        .getOrDefault(android.graphics.Color.BLACK)
                    textLayout.draw(canvas)
                }
                textPaint.style = android.graphics.Paint.Style.FILL
                textPaint.color = runCatching { android.graphics.Color.parseColor(item.color) }.getOrDefault(android.graphics.Color.WHITE)
                val textOpacity = item.opacity.coerceIn(0f, 1f)
                val gradientStart = runCatching { android.graphics.Color.parseColor(item.gradientStartColor) }.getOrNull()
                val gradientEnd = runCatching { android.graphics.Color.parseColor(item.gradientEndColor) }.getOrNull()
                if (gradientStart != null && gradientEnd != null) {
                    fun applyTextOpacity(color: Int): Int = android.graphics.Color.argb(
                        (android.graphics.Color.alpha(color) * textOpacity).toInt(),
                        android.graphics.Color.red(color),
                        android.graphics.Color.green(color),
                        android.graphics.Color.blue(color)
                    )
                    textPaint.alpha = 255
                    textPaint.shader = android.graphics.LinearGradient(
                        0f, 0f, layoutWidth.toFloat(), 0f,
                        applyTextOpacity(gradientStart), applyTextOpacity(gradientEnd),
                        android.graphics.Shader.TileMode.CLAMP
                    )
                } else {
                    textPaint.shader = null
                    textPaint.alpha = (android.graphics.Color.alpha(textPaint.color) * textOpacity).toInt()
                }
                val shadowAlpha = (255f * item.shadowStrength.coerceIn(0f, 1f)).toInt()
                if (shadowAlpha > 0 && item.shadowBlur > 0f) {
                    textPaint.setShadowLayer(
                        textPaint.textSize * item.shadowBlur.coerceIn(0f, 0.5f),
                        textPaint.textSize * item.shadowOffsetX.coerceIn(-0.5f, 0.5f),
                        textPaint.textSize * item.shadowOffsetY.coerceIn(-0.5f, 0.5f),
                        android.graphics.Color.argb(shadowAlpha, 0, 0, 0)
                    )
                } else textPaint.clearShadowLayer()
                textLayout.draw(canvas)
                textPaint.shader = null
                canvas.restoreToCount(rotationSave)
                textPaint.xfermode = null
                textPaint.clearShadowLayer()
                textPaint.style = android.graphics.Paint.Style.STROKE
            }
        }
    }
    paint.xfermode = null
    canvas.restoreToCount(layerSaveCount)
}

@Composable
private fun VideoTimelineScreen(videoAssets: List<MediaAsset>, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val rendering = remember { mutableStateOf(false) }
    val projectId = "main_timeline"
    val restoredProject = remember(projectId) { VideoTimelineProjectStore.load(context, projectId) }
    val clips = androidx.compose.runtime.remember(projectId, videoAssets.map { it.uri.toString() }) {
        mutableStateListOf<VideoTimelineClip>().apply {
            val restored = restoredProject?.clips.orEmpty()
            if (restored.isNotEmpty()) addAll(restored.filter { clip -> videoAssets.any { it.uri == clip.uri } })
            if (isEmpty()) videoAssets.forEach { asset ->
                add(VideoTimelineClip(asset.uri.toString(), asset.uri, asset.name))
            }
        }
    }
    val fps = remember { mutableStateOf(restoredProject?.framesPerSecond ?: 30) }
    val canvasWidth = remember { mutableStateOf(restoredProject?.canvasWidth ?: 1920) }
    val canvasHeight = remember { mutableStateOf(restoredProject?.canvasHeight ?: 1080) }
    val status = remember { mutableStateOf("Arrange clips and adjust each source range. Changes save automatically.") }
    fun persist() {
        VideoTimelineProjectStore.save(
            context, projectId,
            VideoTimelineProject(clips.toList(), fps.value, canvasWidth.value, canvasHeight.value)
        )
        status.value = "Timeline saved on this device · ${clips.size} clip(s)"
    }
    Column(
        Modifier.fillMaxSize().background(StudioBackground).padding(18.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White) }
            Text("Multi-clip Timeline", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        Text("Clip order", color = StudioCyan, fontWeight = FontWeight.Bold)
        if (clips.isEmpty()) Text("Add videos to the workspace to begin a timeline.", color = Color(0xFFAAA9BD))
        clips.forEachIndexed { index, clip ->
            Card(colors = CardDefaults.cardColors(containerColor = StudioSurface), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${index + 1}. ${clip.sourceName}", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Source range: ${(clip.startFraction * 100).toInt()}% – ${(clip.endFraction * 100).toInt()}%", color = Color(0xFFAAA9BD), fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = index > 0, onClick = {
                            val previous = clips[index - 1]
                            clips[index - 1] = clip
                            clips[index] = previous
                            persist()
                        }, modifier = Modifier.weight(1f)) { Text("Move up") }
                        Button(enabled = index < clips.lastIndex, onClick = {
                            val next = clips[index + 1]
                            clips[index + 1] = clip
                            clips[index] = next
                            persist()
                        }, modifier = Modifier.weight(1f)) { Text("Move down") }
                        Button(onClick = { clips.removeAt(index); persist() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF633849))) { Text("Remove") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = clip.startFraction <= clip.endFraction - 0.05f, onClick = {
                            clips[index] = clip.copy(startFraction = (clip.startFraction + 0.05f).coerceAtMost(clip.endFraction - 0.01f))
                            persist()
                        }, modifier = Modifier.weight(1f)) { Text("Trim start +") }
                        Button(enabled = clip.startFraction >= 0.05f, onClick = {
                            clips[index] = clip.copy(startFraction = (clip.startFraction - 0.05f).coerceAtLeast(0f))
                            persist()
                        }, modifier = Modifier.weight(1f)) { Text("Trim start −") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = clip.endFraction - clip.startFraction >= 0.05f, onClick = {
                            clips[index] = clip.copy(endFraction = (clip.endFraction - 0.05f).coerceAtLeast(clip.startFraction + 0.01f))
                            persist()
                        }, modifier = Modifier.weight(1f)) { Text("Trim end −") }
                        Button(enabled = clip.endFraction < 1f, onClick = {
                            clips[index] = clip.copy(endFraction = (clip.endFraction + 0.05f).coerceAtMost(1f))
                            persist()
                        }, modifier = Modifier.weight(1f)) { Text("Trim end +") }
                    }
                    Button(
                        onClick = {
                            clips[index] = clip.copy(muted = !clip.muted)
                            persist()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = if (clip.muted) Color(0xFF633849) else Color(0xFF24515A))
                    ) { Text(if (clip.muted) "Clip audio: MUTED" else "Clip audio: ON") }
                }
            }
        }
        Button(
            onClick = {
                videoAssets.filter { asset -> clips.none { it.uri == asset.uri } }.forEach { asset ->
                    clips.add(VideoTimelineClip(asset.uri.toString(), asset.uri, asset.name))
                }
                persist()
            },
            enabled = videoAssets.any { asset -> clips.none { it.uri == asset.uri } },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = StudioViolet)
        ) { Text("Add remaining workspace videos") }
        Text("Canvas", color = Color.White, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { canvasWidth.value = 1920; canvasHeight.value = 1080; persist() }, modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = if (canvasWidth.value == 1920 && canvasHeight.value == 1080) StudioViolet else StudioSurface)) { Text("16:9") }
            Button(onClick = { canvasWidth.value = 1080; canvasHeight.value = 1920; persist() }, modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = if (canvasWidth.value == 1080 && canvasHeight.value == 1920) StudioViolet else StudioSurface)) { Text("9:16") }
            Button(onClick = { canvasWidth.value = 1080; canvasHeight.value = 1080; persist() }, modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = if (canvasWidth.value == 1080 && canvasHeight.value == 1080) StudioViolet else StudioSurface)) { Text("1:1") }
        }
        Text("Frame rate", color = Color.White, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(24, 30, 60).forEach { rate ->
                Button(onClick = { fps.value = rate; persist() }, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = if (fps.value == rate) StudioViolet else StudioSurface)) { Text("$rate FPS") }
            }
        }
        Button(
            enabled = clips.size >= 2 && !rendering.value,
            onClick = {
                rendering.value = true
                val projectSnapshot = VideoTimelineProject(clips.toList(), fps.value, canvasWidth.value, canvasHeight.value)
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        VideoTimelineRenderer.render(context, projectSnapshot)
                    }
                    rendering.value = false
                    status.value = result.fold(
                        { "Rendered video saved: Movies/IA Digital Studio" },
                        { "Render failed: ${it.message ?: "incompatible source clips"}" }
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = StudioViolet)
        ) { Text(if (rendering.value) "Rendering timeline…" else "Render combined MP4") }
        Text("Stream-copy requires matching source formats. Trim points align to keyframes; source resolution and FPS are preserved. Canvas/FPS selections are project settings only.", color = Color(0xFFAAA9BD), fontSize = 12.sp)
        Text(status.value, color = StudioCyan, fontSize = 12.sp)
    }
}

@Composable
private fun VideoEditorScreen(asset: MediaAsset, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val savedProject = remember(asset.uri) { VideoEditProjectStore.load(context, asset.uri) }
    val duration = remember(asset.uri) { mutableStateOf(1f) }
    val start = remember(asset.uri) { mutableStateOf(0f) }
    val end = remember(asset.uri) { mutableStateOf(1f) }
    val includeAudio = remember(asset.uri) { mutableStateOf(savedProject.includeAudio) }
    val ready = remember(asset.uri) { mutableStateOf(false) }
    val busy = remember(asset.uri) { mutableStateOf(false) }
    val playing = remember(asset.uri) { mutableStateOf(false) }
    val status = remember(asset.uri) { mutableStateOf("Loading video…") }
    val player = remember(asset.uri) { mutableStateOf<android.widget.VideoView?>(null) }

    LaunchedEffect(asset.uri, ready.value, duration.value, start.value, end.value, includeAudio.value) {
        if (ready.value) {
            val total = duration.value.coerceAtLeast(1f)
            VideoEditProjectStore.save(
                context,
                asset.uri,
                VideoEditProject(
                    startFraction = (start.value / total).coerceIn(0f, 0.999f),
                    endFraction = (end.value / total).coerceIn(0.001f, 1f),
                    includeAudio = includeAudio.value
                )
            )
        }
    }

    Column(Modifier.fillMaxSize().background(StudioBackground).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White) }
            Text("Video Editor", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        AndroidView(factory = { ctx ->
            android.widget.VideoView(ctx).apply {
                setVideoURI(asset.uri)
                setOnPreparedListener {
                    val total = it.duration.coerceAtLeast(1).toFloat()
                    duration.value = total
                    start.value = (savedProject.startFraction * total).coerceIn(0f, total - 1f)
                    end.value = (savedProject.endFraction * total).coerceIn(start.value + 1f, total)
                    ready.value = true
                    status.value = "Preview ready · trim range restored"
                    start()
                    playing.value = true
                }
                setOnCompletionListener { playing.value = false }
                setOnErrorListener { _, _, _ -> playing.value = false; status.value = "Cannot preview this video"; true }
                player.value = this
            }
        }, modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp)))

        val minimumGap = (duration.value * 0.1f).coerceAtMost(500f).coerceAtLeast(1f)
        Text("Start: ${(start.value / 1000).toInt()} sec", color = Color.White)
        Slider(
            value = start.value.coerceIn(0f, duration.value),
            onValueChange = { start.value = it.coerceIn(0f, (end.value - minimumGap).coerceAtLeast(0f)) },
            valueRange = 0f..duration.value
        )
        Text("End: ${(end.value / 1000).toInt()} sec", color = Color.White)
        Slider(
            value = end.value.coerceIn(1f, duration.value),
            onValueChange = { end.value = it.coerceIn((start.value + minimumGap).coerceAtMost(duration.value), duration.value) },
            valueRange = 1f..duration.value
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val video = player.value
                if (video != null) {
                    if (video.isPlaying) {
                        video.pause()
                        playing.value = false
                    } else {
                        if (video.currentPosition < start.value.toInt() || video.currentPosition >= end.value.toInt()) {
                            video.seekTo(start.value.toInt())
                        }
                        video.start()
                        playing.value = true
                    }
                }
            }, modifier = Modifier.weight(1f)) { Text(if (playing.value) "Pause" else "Play") }
            Button(onClick = { start.value = 0f; end.value = duration.value }, modifier = Modifier.weight(1f)) { Text("Reset") }
        }
        Button(onClick = { includeAudio.value = !includeAudio.value }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = if (includeAudio.value) Color(0xFF24515A) else StudioSurface)) {
            Text(if (includeAudio.value) "Original audio: ON" else "Original audio: OFF · Export muted")
        }
        Button(enabled = ready.value && !busy.value && end.value > start.value, onClick = {
            busy.value = true
            status.value = "Exporting…"
            val exportStartUs = start.value.toLong() * 1000L
            val exportEndUs = end.value.toLong() * 1000L
            val exportIncludeAudio = includeAudio.value
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    trimVideo(context, asset.uri, exportStartUs, exportEndUs, exportIncludeAudio)
                }
                busy.value = false
                status.value = result ?: "Export failed"
            }
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = StudioViolet)) {
            Text(if (busy.value) "Exporting…" else "Export trimmed video")
        }
        Text("Trim selection is saved automatically.", color = Color(0xFFAAA9BD), fontSize = 11.sp)
        Text(status.value, color = StudioCyan, fontSize = 12.sp)
    }
}

private fun trimVideo(context: Context, source: Uri, startUs: Long, endUs: Long, includeAudio: Boolean): String? {
    require(startUs >= 0L && endUs > startUs) { "Invalid video trim range" }
    val resolver = context.contentResolver
    val values = android.content.ContentValues().apply {
        put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, "IA_Studio_" + System.currentTimeMillis() + ".mp4")
        put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, "Movies/IA Digital Studio")
            put(android.provider.MediaStore.Video.Media.IS_PENDING, 1)
        }
    }
    val target = resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
    var extractor: android.media.MediaExtractor? = null
    var muxer: android.media.MediaMuxer? = null
    var outputCommitted = false
    try {
        resolver.openFileDescriptor(source, "r").use { input ->
            requireNotNull(input)
            extractor = android.media.MediaExtractor()
            extractor!!.setDataSource(input.fileDescriptor)
            resolver.openFileDescriptor(target, "w").use { output ->
                requireNotNull(output)
                muxer = android.media.MediaMuxer(output.fileDescriptor, android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val tracks = mutableMapOf<Int, Int>()
                var hasVideoTrack = false
                var videoOutputTrack = -1
                var maxInputSize = 4 * 1024 * 1024
                var metadataRotation: Int? = null
                var orientationHint = 0
                val metadataRetriever = android.media.MediaMetadataRetriever()
                try {
                    metadataRetriever.setDataSource(context, source)
                    metadataRotation = metadataRetriever
                        .extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                        ?.toIntOrNull()
                        ?.takeIf { it in setOf(0, 90, 180, 270) }
                    orientationHint = metadataRotation ?: 0
                } catch (_: Exception) {
                    // Fall back to rotation metadata exposed by the selected video track.
                } finally {
                    metadataRetriever.release()
                }
                for (i in 0 until extractor!!.trackCount) {
                    val format = extractor!!.getTrackFormat(i)
                    val mime = format.getString(android.media.MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/") || (includeAudio && mime.startsWith("audio/"))) {
                        extractor!!.selectTrack(i)
                        tracks[i] = muxer!!.addTrack(format)
                        if (format.containsKey(android.media.MediaFormat.KEY_MAX_INPUT_SIZE)) {
                            maxInputSize = maxOf(maxInputSize, format.getInteger(android.media.MediaFormat.KEY_MAX_INPUT_SIZE))
                        }
                        if (mime.startsWith("video/")) {
                            hasVideoTrack = true
                            videoOutputTrack = tracks.getValue(i)
                            if (metadataRotation == null &&
                                format.containsKey(android.media.MediaFormat.KEY_ROTATION)
                            ) {
                                orientationHint = format.getInteger(android.media.MediaFormat.KEY_ROTATION)
                            }
                        }
                    }
                }
                require(hasVideoTrack && tracks.isNotEmpty())
                require(maxInputSize in 1..(128 * 1024 * 1024)) { "Source sample buffer size is outside the supported range" }
                if (orientationHint in setOf(0, 90, 180, 270)) muxer!!.setOrientationHint(orientationHint)
                muxer!!.start()
                val buffer = java.nio.ByteBuffer.allocate(maxInputSize)
                val info = android.media.MediaCodec.BufferInfo()
                extractor!!.seekTo(startUs, android.media.MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                val syncStartUs = extractor!!.sampleTime.coerceAtLeast(0L)
                val lastPtsByTrack = mutableMapOf<Int, Long>()
                var wroteVideo = false
                while (true) {
                    val track = extractor!!.sampleTrackIndex
                    if (track < 0 || extractor!!.sampleTime >= endUs) break
                    val time = extractor!!.sampleTime
                    buffer.clear()
                    val size = extractor!!.readSampleData(buffer, 0)
                    if (size < 0) break
                    require(size <= buffer.capacity()) { "A video sample exceeds its declared input buffer size" }
                    val outputTrack = tracks[track] ?: error("Unexpected media track")
                    // Keep the preceding sync video samples needed for decoding, but never leak audio before the requested in-point.
                    if (outputTrack != videoOutputTrack && time < startUs) {
                        if (!extractor!!.advance()) break
                        continue
                    }
                    val outputPts = (time - syncStartUs).coerceAtLeast(0L)
                    val previousPts = lastPtsByTrack[outputTrack]
                    require(previousPts == null || outputPts > previousPts) {
                        "Source contains non-monotonic timestamps; export the source video again."
                    }
                    buffer.position(0)
                    buffer.limit(size)
                    info.set(0, size, outputPts, extractorSampleToCodecFlags(extractor!!.sampleFlags))
                    muxer!!.writeSampleData(outputTrack, buffer, info)
                    lastPtsByTrack[outputTrack] = outputPts
                    if (outputTrack == videoOutputTrack) wroteVideo = true
                    if (!extractor!!.advance()) break
                }
                require(wroteVideo) { "No video samples were found in the selected trim range" }
                muxer!!.stop()
                muxer!!.release()
                muxer = null
            }
        }
        muxer?.release()
        muxer = null
        extractor?.release()
        extractor = null
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val completed = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Video.Media.IS_PENDING, 0)
            }
            resolver.update(target, completed, null, null)
        }
        outputCommitted = true
        return "Saved in Movies/IA Digital Studio"
    } catch (_: Exception) {
        runCatching { muxer?.stop() }
        runCatching { muxer?.release() }
        runCatching { extractor?.release() }
        return null
    } finally {
        if (!outputCommitted) runCatching { resolver.delete(target, null, null) }
    }
}


/**
 * MediaExtractor and MediaCodec use different flag contracts.
 * Translate only flags that MediaMuxer can safely write; encrypted samples
 * require decryption and therefore cannot be copied by this stream-copy path.
 */
private fun extractorSampleToCodecFlags(sampleFlags: Int): Int {
    check(sampleFlags and android.media.MediaExtractor.SAMPLE_FLAG_ENCRYPTED == 0) {
        "Encrypted media samples cannot be copied without decryption."
    }
    var codecFlags = 0
    if (sampleFlags and android.media.MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
        codecFlags = codecFlags or android.media.MediaCodec.BUFFER_FLAG_KEY_FRAME
    }
    if (sampleFlags and android.media.MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME != 0) {
        codecFlags = codecFlags or android.media.MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
    }
    return codecFlags
}
