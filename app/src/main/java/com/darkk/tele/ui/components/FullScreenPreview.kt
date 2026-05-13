package com.darkk.tele.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.darkk.tele.bridge.TelegramBridge
import com.darkk.tele.models.CloudItem
import com.darkk.tele.ui.theme.Blue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FullScreenPreview(
    items: List<CloudItem>,
    initialItem: CloudItem,
    bridge: TelegramBridge,
    onClose: () -> Unit,
    onDownload: (CloudItem) -> Unit,
    onDelete: (CloudItem) -> Unit
) {
    val initialIndex = items.indexOfFirst { it.id == initialItem.id }.coerceAtLeast(0)
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(initialPage = initialIndex) { items.size }
    var controlsVisible by remember { mutableStateOf(true) }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        androidx.compose.foundation.pager.HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            // Disable pager swiping when zoomed in
            userScrollEnabled = true
        ) { page ->
            val item = items[page]
            
            val context = LocalContext.current
            val thumbDir = java.io.File(context.filesDir, "thumbs")
            val predictedThumb = java.io.File(thumbDir, "thumb_${item.id}_v2.jpg")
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
            val hasThumb = thumbPath.isNotBlank() && java.io.File(thumbPath).exists()

            var scale by remember { mutableStateOf(1f) }
            var offset by remember { mutableStateOf(Offset.Zero) }

            // Reset zoom when page changes
            LaunchedEffect(pagerState.currentPage) {
                if (pagerState.currentPage != page) {
                    scale = 1f
                    offset = Offset.Zero
                }
            }

            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                if (hasThumb) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(java.io.File(thumbPath))
                            .crossfade(true)
                            .build(),
                        contentDescription = item.name,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                while (true) {
                                    awaitPointerEventScope {
                                        do {
                                            val event = awaitPointerEvent()
                                            var anyPressed = false
                                            for (change in event.changes) {
                                                if (change.pressed) anyPressed = true
                                            }
                                            if (!anyPressed) break
                                            
                                            val zoom = event.calculateZoom()
                                            val pan = event.calculatePan()
                                            
                                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                                            scale = newScale
                                            val changes = event.changes
                                            if (scale > 1f) {
                                                offset += pan
                                                for (change in changes) {
                                                    if (change.positionChanged()) change.consume()
                                                }
                                            } else {
                                                offset = Offset.Zero
                                                if (zoom != 1f) {
                                                    for (change in changes) {
                                                        if (change.positionChanged()) change.consume()
                                                    }
                                                }
                                            }
                                        } while (true)
                                    }
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { controlsVisible = !controlsVisible },
                                    onDoubleTap = {
                                        if (scale > 1f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2.5f
                                        }
                                    }
                                )
                            }
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            ),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
                
                if (item.mediaType == "video") {
                    Icon(
                        Icons.Rounded.PlayCircleFilled,
                        contentDescription = "Video",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.align(Alignment.Center).size(64.dp)
                    )
                }

                // Dim overlay when controls are visible
                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsVisible,
                    enter = androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.4f))
                    )
                }
            }
        }
        
        val currentItem = items[pagerState.currentPage]
        androidx.compose.animation.AnimatedVisibility(
            visible = controlsVisible,
            enter = androidx.compose.animation.slideInVertically(initialOffsetY = { it }) + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { it }) + androidx.compose.animation.fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp, start = 48.dp, end = 48.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onDelete(currentItem) }
                        .padding(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Delete",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("Delete", color = Color.White, style = MaterialTheme.typography.bodySmall)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onDownload(currentItem) }
                        .padding(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.Download,
                        contentDescription = "Download",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("Download", color = Color.White, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
