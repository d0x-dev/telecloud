package com.darkk.tele.utils

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.darkk.tele.ui.theme.Blue

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1 -> String.format("%.1f GB", gb)
        mb >= 1 -> String.format("%.1f MB", mb)
        kb >= 1 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
    }
}

fun formatCloudDate(date: String): String =
    if (date.length >= 10) date.substring(0, 10) else ""

fun formatBackupTime(value: Long): String =
    if (value == 0L) "Never" else java.text.DateFormat.getDateTimeInstance().format(java.util.Date(value))

fun typeName(type: String): String = when (type) {
    "photo" -> "Photo"
    "video" -> "Video"
    "audio" -> "Audio"
    "note" -> "Note"
    else -> "File"
}

fun typeIcon(type: String): ImageVector = when (type) {
    "photo" -> Icons.Rounded.Image
    "video" -> Icons.Rounded.Movie
    "audio" -> Icons.Rounded.MusicNote
    "note" -> Icons.Rounded.Notes
    else -> Icons.Rounded.Description
}

fun typeColor(type: String): Color = when (type) {
    "photo" -> Color(0xFF20B486)
    "video" -> Color(0xFFFF7A59)
    "audio" -> Color(0xFF7D5FFF)
    "note" -> Color(0xFFFFB020)
    else -> Blue
}
