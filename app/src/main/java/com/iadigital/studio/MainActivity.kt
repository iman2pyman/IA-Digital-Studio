package com.iadigital.studio

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.ImageView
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Collections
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
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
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

private val StudioBackground = Color(0xFF090A12)
private val StudioSurface = Color(0xFF171927)
private val StudioViolet = Color(0xFF9B7BFF)
private val StudioCyan = Color(0xFF56D9E8)

private data class MediaAsset(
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
    val assets = remember { mutableStateListOf<MediaAsset>() }
    val screen = remember { mutableStateOf("home") }
    val message = remember { mutableStateOf("Choose media to begin editing on your device.") }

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

    if (screen.value == "workspace") {
        WorkspaceScreen(
            assets = assets,
            message = message.value,
            onBack = { screen.value = "home" },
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
                    MediaCard(asset)
                }
            }
        }
    }
}

@Composable
private fun MediaCard(asset: MediaAsset) {
    Card(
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
            Text(
                text = asset.name,
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
            )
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
