package com.darkk.tele.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.darkk.tele.bridge.TelegramBridge
import com.darkk.tele.models.CloudItem
import com.darkk.tele.models.CloudStats
import com.darkk.tele.ui.components.CloudFileRow
import com.darkk.tele.ui.components.GlassCard
import com.darkk.tele.ui.components.Header
import com.darkk.tele.ui.components.PillButton
import com.darkk.tele.ui.theme.Blue
import com.darkk.tele.ui.theme.Ink
import com.darkk.tele.ui.theme.Mint
import com.darkk.tele.ui.theme.Muted
import com.darkk.tele.utils.formatBytes

@Composable
fun HomeScreen(
    loading: Boolean,
    stats: CloudStats,
    recentItems: List<CloudItem>,
    bridge: TelegramBridge,
    noteText: String,
    onNoteChange: (String) -> Unit,
    onUpload: () -> Unit,
    onRefresh: () -> Unit,
    onBackup: () -> Unit,
    onSaveNote: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Header("Tele Cloud", "Your Telegram Saved Messages, shaped like private cloud storage.", loading) }
        item {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(Color(0xFFE8F1FF), Color(0xFFFFFFFF))))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Cloud dashboard", color = Ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PillButton("Upload files", onUpload, Modifier.weight(1f), icon = Icons.Rounded.CloudUpload)
                            PillButton("Backup photos", onBackup, Modifier.weight(1f), Mint, icon = Icons.Rounded.Cloud)
                        }
                        OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Refresh cloud")
                        }
                    }
                }
            }
        }
        item { StatsBoard(stats) }
        item {
            GlassCard {
                Text("Quick note", color = Ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteText,
                    onValueChange = onNoteChange,
                    placeholder = { Text("Save text into Saved Messages") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent
                    )
                )
                Spacer(Modifier.height(10.dp))
                PillButton("Save note", onSaveNote, Modifier.fillMaxWidth(), icon = Icons.Rounded.Notes)
            }
        }
        item { SectionTitle("Recent cloud items") }
        items(recentItems, key = { it.id }) { 
            CloudFileRow(
                item = it, 
                bridge = bridge, 
                isSelected = false, 
                onClick = {}, 
                onLongClick = {}
            ) 
        }
    }
}

@Composable
private fun StatsBoard(stats: CloudStats) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = "Total Items",
                value = stats.count.toString(),
                icon = Icons.Rounded.Cloud,
                iconColor = Blue,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "Stored",
                value = formatBytes(stats.totalSize),
                icon = Icons.Rounded.Cloud,
                iconColor = Color(0xFF7B61FF),
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = "Photos",
                value = stats.photos.toString(),
                icon = Icons.Rounded.Image,
                iconColor = Color(0xFFFF6B6B),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "Videos",
                value = stats.videos.toString(),
                icon = Icons.Rounded.Movie,
                iconColor = Color(0xFFFF9500),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "Files",
                value = stats.documents.toString(),
                icon = Icons.Rounded.Folder,
                iconColor = Mint,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(value, color = Ink, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            Text(label, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = Ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
}
