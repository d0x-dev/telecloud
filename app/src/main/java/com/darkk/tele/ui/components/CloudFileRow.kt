package com.darkk.tele.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.darkk.tele.bridge.TelegramBridge
import com.darkk.tele.models.CloudItem
import com.darkk.tele.ui.theme.Blue
import com.darkk.tele.ui.theme.Glass
import com.darkk.tele.ui.theme.Ink
import com.darkk.tele.ui.theme.Muted
import com.darkk.tele.utils.formatBytes
import com.darkk.tele.utils.formatCloudDate
import com.darkk.tele.utils.typeColor
import com.darkk.tele.utils.typeIcon
import com.darkk.tele.utils.typeName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CloudFileRow(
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
    val isMedia = item.mediaType == "photo" || item.mediaType == "video"
    LaunchedEffect(item.id) {
        if (isMedia && thumbPath.isBlank()) {
            bridge.thumbSemaphore.acquire()
            try {
                val path = withContext(Dispatchers.IO) {
                    try { bridge.getThumb(item.id) } catch (e: Exception) { "" }
                }
                if (path.isNotBlank()) thumbPath = path
            } finally {
                bridge.thumbSemaphore.release()
            }
        }
    }

    val hasThumb = thumbPath.isNotBlank() && File(thumbPath).exists()
    if (isMedia) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            color = if (isSelected) Color(0xFFD3E3FD) else Glass,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, if (isSelected) Blue else Color.White.copy(alpha = 0.6f)),
            shadowElevation = 3.dp
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(Color(0xFFDDE8F8)),
                    contentAlignment = Alignment.Center
                ) {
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
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            strokeWidth = 3.dp,
                            color = Blue
                        )
                    }
                }
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.name,
                            color = Ink,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            listOf(typeName(item.mediaType), formatBytes(item.size), formatCloudDate(item.date))
                                .filter { it.isNotBlank() }.joinToString(" • "),
                            color = Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isSelected) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = Blue,
                            modifier = Modifier.padding(start = 12.dp).size(24.dp)
                        )
                    }
                }
            }
        }
    } else {
        GlassCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) Blue else typeColor(item.mediaType)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (isSelected) Icons.Rounded.CheckCircle else typeIcon(item.mediaType), contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.name, color = Ink, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOf(typeName(item.mediaType), formatBytes(item.size), formatCloudDate(item.date))
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.caption.isNotBlank() && item.caption != item.name) {
                        Text(item.caption, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
