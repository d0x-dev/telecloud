package com.darkk.tele.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.darkk.tele.bridge.TelegramBridge
import com.darkk.tele.models.CloudItem
import com.darkk.tele.ui.components.CloudFileRow
import com.darkk.tele.ui.components.GlassCard
import com.darkk.tele.ui.components.Header
import com.darkk.tele.ui.components.PillButton
import com.darkk.tele.ui.theme.Blue
import com.darkk.tele.ui.theme.Ink
import com.darkk.tele.ui.theme.Muted

@Composable
fun FilesScreen(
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
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Header("Documents", "Files and documents stored in Telegram Saved Messages.", loading) }
        item {
            if (selectedItems.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onClearSelection, modifier = Modifier.weight(0.9f).height(44.dp), shape = RoundedCornerShape(50)) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }
                    PillButton("Download (${selectedItems.size})", onBatchDownload, Modifier.weight(1.2f), Blue, minHeight = 44.dp)
                    PillButton("Delete", onBatchDelete, Modifier.weight(0.9f), Color(0xFFE53935), minHeight = 44.dp)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("Upload file", onUpload, Modifier.weight(1f), icon = Icons.Rounded.CloudUpload)
                    OutlinedButton(onClick = onRefresh, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Refresh")
                    }
                }
            }
        }
        if (items.isEmpty() && !loading) {
            item {
                GlassCard {
                    Text("No documents yet", color = Ink, fontWeight = FontWeight.Bold)
                    Text("Upload files, documents, or audio to see them here.", color = Muted)
                }
            }
        }
        items(items, key = { it.id }) { item -> 
            val isSelected = selectedItems.contains(item.id)
            CloudFileRow(
                item = item, 
                bridge = bridge, 
                isSelected = isSelected,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) }
            ) 
        }
    }
}
