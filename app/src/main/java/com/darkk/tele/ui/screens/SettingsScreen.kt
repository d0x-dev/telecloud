package com.darkk.tele.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.darkk.tele.ui.components.GlassCard
import com.darkk.tele.ui.components.Header
import com.darkk.tele.ui.components.PillButton
import com.darkk.tele.ui.theme.Blue
import com.darkk.tele.ui.theme.Ink
import com.darkk.tele.ui.theme.Mint
import com.darkk.tele.ui.theme.Muted
import com.darkk.tele.utils.formatBackupTime

@Composable
fun SettingsScreen(
    autoBackup: Boolean,
    loading: Boolean,
    lastBackup: Long,
    onAutoBackup: (Boolean) -> Unit,
    onBackupNow: () -> Unit,
    onBackupAll: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAllData: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Header("Settings", "Cloud behavior, backups, notifications, and account controls.", loading) }
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto backup new photos", color = Ink, fontWeight = FontWeight.Bold)
                        Text("While the app is active or in background, new gallery photos are copied to Saved Messages.", color = Muted)
                    }
                    Switch(checked = autoBackup, onCheckedChange = onAutoBackup)
                }
                Divider(Modifier.padding(vertical = 12.dp), color = Color(0xFFE1E8F5))
                Text("Last backup: ${formatBackupTime(lastBackup)}", color = Muted)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("Backup new", onBackupNow, Modifier.weight(1f), Mint, icon = Icons.Rounded.Cloud)
                    PillButton("Backup all", onBackupAll, Modifier.weight(1f), Blue, icon = Icons.Rounded.CloudUpload)
                }
            }
        }
        item {
            val uriHandler = LocalUriHandler.current
            GlassCard {
                Text("Developer", color = Ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { uriHandler.openUri("https://darkboy.pro") }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = "https://avatars.githubusercontent.com/u/218248866?s=400&u=7d12b7d4c3f4cbb804fd5080d26623e7c94f6821&v=4",
                        contentDescription = "Developer Profile",
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("⏤𝑫ꫝ𝒓𝒌𝒃𝒐𝒚 𖠌𐎙ꭙ⁷", color = Ink, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Lead developer", color = Muted)
                    }
                }
                Divider(Modifier.padding(vertical = 8.dp), color = Color(0xFFE1E8F5))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { uriHandler.openUri("http://dxv.ispro.in") }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = Muted)
                    Spacer(Modifier.width(12.dp))
                    Text("Visit Website", color = Ink, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            GlassCard {
                Text("Notifications", color = Ink, fontWeight = FontWeight.Bold)
                Text("The app posts upload, download, and backup completion notifications when Android permission is granted.", color = Muted)
            }
        }
        item {
            GlassCard {
                Text("Danger Zone", color = Color.Red, fontWeight = FontWeight.Bold)
                Text("Delete all files uploaded by this app from your Saved Messages. This action cannot be undone.", color = Muted)
                Spacer(Modifier.height(10.dp))
                PillButton("Delete All Data", onDeleteAllData, Modifier.fillMaxWidth(), Color.Red, icon = Icons.Rounded.Delete)
            }
        }
        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                enabled = !loading
            ) {
                Icon(androidx.compose.material.icons.Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Log out Telegram session")
            }
        }
    }
}
