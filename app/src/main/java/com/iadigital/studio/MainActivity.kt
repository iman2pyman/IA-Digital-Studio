package com.iadigital.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val StudioBackground = Color(0xFF090A12)
private val StudioSurface = Color(0xFF171927)
private val StudioViolet = Color(0xFF9B7BFF)
private val StudioCyan = Color(0xFF56D9E8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = StudioBackground,
                surface = StudioSurface,
                primary = StudioViolet,
                secondary = StudioCyan
            )) {
                StudioHome()
            }
        }
    }
}

@Composable
private fun StudioHome() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = StudioBackground
    ) {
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
                    Text(
                        text = "IA DIGITAL",
                        color = StudioCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    )
                    Text(
                        text = "Studio",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Settings",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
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
                    Text(
                        text = "YOUR CREATIVE SPACE",
                        color = StudioCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Make every frame
look extraordinary.",
                        color = Color.White,
                        fontSize = 25.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Professional tools. Your device. Your creativity.",
                        color = Color(0xFFD4D2E5),
                        fontSize = 13.sp
                    )
                }
            }

            Text(
                text = "CREATE NEW",
                color = Color(0xFFAAA9BD),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioToolCard(
                    modifier = Modifier.weight(1f),
                    title = "Photo Editor",
                    subtitle = "Edit images",
                    icon = { Icon(Icons.Rounded.Photo, null, tint = StudioViolet, modifier = Modifier.size(27.dp)) }
                )
                StudioToolCard(
                    modifier = Modifier.weight(1f),
                    title = "Video Editor",
                    subtitle = "Create videos",
                    icon = { Icon(Icons.Rounded.Movie, null, tint = StudioCyan, modifier = Modifier.size(27.dp)) }
                )
            }

            Text(
                text = "QUICK TOOLS",
                color = Color(0xFFAAA9BD),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioToolCard(
                    modifier = Modifier.weight(1f),
                    title = "Crop",
                    subtitle = "Resize & frame",
                    icon = { Icon(Icons.Rounded.Crop, null, tint = StudioCyan, modifier = Modifier.size(25.dp)) }
                )
                StudioToolCard(
                    modifier = Modifier.weight(1f),
                    title = "Effects",
                    subtitle = "Looks & filters",
                    icon = { Icon(Icons.Rounded.AutoFixHigh, null, tint = StudioViolet, modifier = Modifier.size(25.dp)) }
                )
            }

            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Collections, null, tint = Color(0xFF77778D), modifier = Modifier.size(16.dp))
                Text(
                    text = "  Your projects will appear here",
                    color = Color(0xFF77778D),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun StudioToolCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit
) {
    Card(
        modifier = modifier.height(112.dp),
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
