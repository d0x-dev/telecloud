package com.darkk.tele.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.darkk.tele.ui.theme.Blue
import com.darkk.tele.ui.theme.Ink
import com.darkk.tele.ui.theme.Muted

@Composable
fun Header(title: String, subtitle: String, loading: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
        if (loading) CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 3.dp, color = Blue)
    }
}
