package com.darkk.tele.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.darkk.tele.bridge.TelegramBridge
import com.darkk.tele.models.CloudItem
import com.darkk.tele.ui.components.GlassCard
import com.darkk.tele.ui.components.Header
import com.darkk.tele.ui.components.PillButton
import com.darkk.tele.ui.theme.Blue
import com.darkk.tele.ui.theme.Ink
import com.darkk.tele.ui.theme.Muted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PhotosScreen(
    loading: Boolean,
    items: List<CloudItem>,
    bridge: TelegramBridge,
    selectedItems: Set<Int>,
    onRefresh: () -> Unit,
    onUpload: () -> Unit,
    onItemClick: (CloudItem) -> Unit,
    onItemLongClick: (CloudItem) -> Unit,
    onClearSelection: () -> Unit,
    onBatchDownload: () -> Unit,
    onBatchDelete: () -> Unit,
) {
    val maxLineSpan = 3 // Assuming 3 columns as per GridCells.Fixed(3)
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { Header("Photos & Videos", "Your pictures and videos stored in Telegram Saved Messages.", loading) }
        item(span = { GridItemSpan(maxLineSpan) }) {
            if (selectedItems.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                    OutlinedButton(onClick = onClearSelection, modifier = Modifier.weight(0.9f).height(44.dp), shape = RoundedCornerShape(50)) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }
                    PillButton("Download (${selectedItems.size})", onBatchDownload, Modifier.weight(1.2f), Blue, minHeight = 44.dp)
                    PillButton("Delete", onBatchDelete, Modifier.weight(0.9f), Color(0xFFE53935), minHeight = 44.dp)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                    PillButton("Upload photo", onUpload, Modifier.weight(1f), icon = Icons.Rounded.CloudUpload)
                    OutlinedButton(onClick = onRefresh, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Refresh")
                    }
                }
            }
        }
        if (items.isEmpty() && !loading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                GlassCard {
                    Text("No photos or videos yet", color = Ink, fontWeight = FontWeight.Bold)
                    Text("Upload images or videos to see them here as a preview gallery.", color = Muted)
                }
            }
        }
        items(items, key = { it.id }) { item ->
            val isSelected = selectedItems.contains(item.id)
            PhotoGridItem(
                item = item, 
                bridge = bridge, 
                isSelected = isSelected,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoGridItem(
    item: CloudItem, 
    bridge: TelegramBridge, 
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val thumbDir = File(context.filesDir, "thumbs")
    val predictedThumb = File(thumbDir, "thumb_${item.id}_v2.jpg")
    var thumbPath by remember(item.id) { 
        mutableStateOf(if (predictedThumb.exists()) predictedThumb.absolutePath else item.thumbPath) 
    }
    LaunchedEffect(item.id) {
        if (thumbPath.isBlank()) {
            bridge.thumbSemaphore.withPermit {
                runCatching {
                    withContext(Dispatchers.IO) { bridge.getThumb(item.id) }
                }.onSuccess { path ->
                    if (path.isNotBlank()) thumbPath = path
                }
            }
        }
    }

    val hasThumb = thumbPath.isNotBlank() && File(thumbPath).exists()
    
    Surface(
        modifier = Modifier
            .aspectRatio(1f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        color = Color(0xFFDDE8F8),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (hasThumb) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(File(thumbPath))
                        .crossfade(true)
                        .build(),
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(if (item.mediaType == "video") Icons.Rounded.Movie else Icons.Rounded.Image, contentDescription = null, tint = Muted.copy(alpha = 0.5f))
            }
            if (item.mediaType == "video") {
                Icon(
                    Icons.Rounded.PlayCircleFilled,
                    contentDescription = "Video",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(20.dp)
                )
            }
            if (isSelected) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = Blue,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp)
                )
            }
        }
    }
}
