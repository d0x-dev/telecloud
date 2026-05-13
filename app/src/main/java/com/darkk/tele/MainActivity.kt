package com.darkk.tele

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.darkk.tele.ui.theme.*
import com.darkk.tele.ui.components.CloudLoadingAnimation
import com.darkk.tele.ui.screens.*
import com.darkk.tele.ui.components.*
import com.darkk.tele.models.*
import com.darkk.tele.bridge.*
import com.darkk.tele.utils.*

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.workDataOf
import androidx.work.WorkManager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import java.util.concurrent.TimeUnit
import android.os.Environment
import java.io.FileInputStream
import java.io.FileOutputStream

const val PREFS = "telegram_settings"
const val CLOUD_PREFS = "cloud_settings"
const val KEY_API_ID = "api_id"
const val KEY_API_HASH = "api_hash"
const val KEY_PHONE = "phone"
const val KEY_AUTO_BACKUP = "auto_backup"
const val KEY_LAST_BACKUP = "last_backup"
private const val CHANNEL_ID = "tele_cloud_status"
// Fixed notification IDs so new progress notifications replace old ones (prevents spam)
private const val NOTIF_ID_UPLOAD = 1001
private const val NOTIF_ID_DOWNLOAD = 1002
private const val NOTIF_ID_GENERAL = 1003

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        createNotificationChannel()
        if (!Python.isStarted()) Python.start(AndroidPlatform(this))
        setContent {
            TeleTheme(darkTheme = false, dynamicColor = false) {
                CloudRoot(TelegramBridge(this))
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Tele Cloud",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

data class GithubRelease(val tagName: String, val htmlUrl: String, val downloadUrl: String?)

suspend fun checkUpdate(): GithubRelease? {
    return withContext(Dispatchers.IO) {
        try {
            val url = java.net.URL("https://api.github.com/repos/d0x-dev/telecloud/releases/latest")
            val connection = url.openConnection() as java.net.HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            if (connection.responseCode == 200) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val json = org.json.JSONObject(response)
                val tagName = json.getString("tag_name")
                val htmlUrl = json.getString("html_url")
                var downloadUrl: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null && assets.length() > 0) {
                    val asset = assets.getJSONObject(0)
                    downloadUrl = asset.getString("browser_download_url")
                }
                GithubRelease(tagName, htmlUrl, downloadUrl)
            } else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}


@Composable
fun CloudRoot(bridge: TelegramBridge) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val loginPrefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val cloudPrefs = remember { context.getSharedPreferences(CLOUD_PREFS, Context.MODE_PRIVATE) }
    val snackbar = remember { SnackbarHostState() }

    var apiId by remember { mutableStateOf("YOUR_API_ID_HERE") } // Replace with your API ID
    var apiHash by remember { mutableStateOf("YOUR_API_HASH_HERE") } // Replace with your API Hash
    var phone by remember { mutableStateOf(loginPrefs.getString(KEY_PHONE, "") ?: "") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var codeSent by remember { mutableStateOf(false) }
    var passwordRequired by remember { mutableStateOf(false) }
    var authorized by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var isCheckingAuth by remember { mutableStateOf(true) }
    var tab by remember { mutableStateOf(CloudTab.Home) }
    var showDeleteAllConfirmation by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf<List<CloudItem>>(emptyList()) }
    var stats by remember { mutableStateOf(CloudStats()) }
    var noteText by remember { mutableStateOf("") }
    var autoBackup by remember { mutableStateOf(cloudPrefs.getBoolean(KEY_AUTO_BACKUP, false)) }
    var uploadProgress by remember { mutableStateOf<Float?>(null) }
    var downloadProgress by remember { mutableStateOf<Float?>(null) }
    var downloadingName by remember { mutableStateOf("") }
    
    var selectedItems by remember { mutableStateOf(emptySet<Int>()) }
    var previewItem by remember { mutableStateOf<CloudItem?>(null) }
    var updateRelease by remember { mutableStateOf<GithubRelease?>(null) }

    LaunchedEffect(Unit) {
        val release = checkUpdate()
        if (release != null) {
            try {
                val currentVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName
                val currentVersionTag = if (currentVersion?.startsWith("v") == true) currentVersion else "v$currentVersion"
                val releaseTag = if (release.tagName.startsWith("v")) release.tagName else "v${release.tagName}"
                if (releaseTag != currentVersionTag) {
                    updateRelease = release
                }
            } catch (e: Exception) {}
        }
    }

    if (updateRelease != null) {
        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { updateRelease = null },
            title = { Text("New version available") },
            text = { Text("A new version (${updateRelease!!.tagName}) of Tele Cloud is available.") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        val url = updateRelease!!.downloadUrl ?: updateRelease!!.htmlUrl
                        uriHandler.openUri(url)
                        updateRelease = null
                    }
                ) {
                    Text("Download")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { updateRelease = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteAllConfirmation) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteAllConfirmation = false },
            title = { Text("Delete All Data?") },
            text = { Text("This will delete all files uploaded by this app from your Saved Messages. This action cannot be undone. Your Telegram account will be safe.") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showDeleteAllConfirmation = false
                        scope.launch {
                            loading = true
                            val deleted = withContext(Dispatchers.IO) { bridge.deleteAllCloudFiles() }
                            loading = false
                            items = emptyList()
                            stats = CloudStats()
                            context.notifyBackground("Success", "Deleted $deleted files")
                        }
                    }
                ) {
                    Text("Delete", color = androidx.compose.ui.graphics.Color.Red)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDeleteAllConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}
    val mediaPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {}

    fun notify(title: String, message: String, id: Int = NOTIF_ID_GENERAL) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .build()
        // Use fixed ID so the same notification slot is reused, preventing spam
        ContextCompat.getSystemService(context, NotificationManager::class.java)
            ?.notify(id, notification)
    }

    fun show(message: String?) {
        scope.launch { snackbar.showSnackbar(message ?: "Something went wrong") }
    }

    fun saveLogin() {
        loginPrefs.edit()
            .putString(KEY_API_ID, apiId.trim())
            .putString(KEY_API_HASH, apiHash.trim())
            .putString(KEY_PHONE, phone.trim())
            .apply()
    }

    fun refreshCloud() {
        scope.launch {
            loading = true
            runCatching {
                withTimeout(45_000L) { withContext(Dispatchers.IO) { bridge.listCloud() } }
            }.onSuccess {
                items = it.first
                stats = it.second
            }.onFailure { show(it.message) }
            loading = false
        }
    }

    fun backupNewPhotos(backupAll: Boolean = false) {
        val workManager = WorkManager.getInstance(context)
        val data = workDataOf("manual" to true, "backup_all" to backupAll)
        val request = OneTimeWorkRequestBuilder<CloudBackupWorker>()
            .setInputData(data)
            .build()
        workManager.enqueueUniqueWork("ManualBackup", ExistingWorkPolicy.REPLACE, request)
        show("Backup started in background. Check notifications for progress.")
    }

    val uploadPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            loading = true
            runCatching {
                var uploaded = 0
                for (uri in uris) {
                    val path = withContext(Dispatchers.IO) { context.copyUriToCache(uri) }
                    withContext(Dispatchers.IO) { 
                        bridge.uploadCloudFile(path, "") { current, total ->
                            uploadProgress = if (total > 0L) current.toFloat() / total.toFloat() else 0f
                        } 
                    }
                    uploaded += 1
                }
                uploaded
            }.onSuccess { uploaded ->
                uploadProgress = null
                notify("Upload complete", "$uploaded item(s) stored in Telegram Saved Messages", NOTIF_ID_UPLOAD)
                show("$uploaded item(s) uploaded")
                refreshCloud()
            }.onFailure { 
                uploadProgress = null
                show(it.message) 
            }
            loading = false
        }
    }

    fun requestUsefulPermissions() {
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            mediaPermission.launch(
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO
                )
            )
        } else {
            mediaPermission.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE))
        }
    }

    LaunchedEffect(Unit) {
        if (apiId.isNotBlank() && apiHash.isNotBlank()) {
            loading = true
            runCatching {
                withContext(Dispatchers.IO) { bridge.isAuthorized(apiId, apiHash) }
            }.onSuccess {
                authorized = it.optBoolean("authorized")
                if (authorized) refreshCloud()
            }.onFailure { show(it.message) }
            loading = false
        }
        isCheckingAuth = false
    }

    LaunchedEffect(autoBackup, authorized) {
        while (autoBackup && authorized) {
            val workManager = WorkManager.getInstance(context)
            val data = workDataOf("manual" to false, "backup_all" to false)
            val request = OneTimeWorkRequestBuilder<CloudBackupWorker>()
                .setInputData(data)
                .build()
            workManager.enqueueUniqueWork("AutoBackup", ExistingWorkPolicy.KEEP, request)
            delay(10 * 60 * 1000L)
        }
    }

    fun batchDownload(itemsToDownload: List<CloudItem>) {
        if (itemsToDownload.isEmpty()) return
        scope.launch {
            loading = true
            var downloaded = 0
            for (item in itemsToDownload) {
                downloadingName = item.name
                runCatching {
                    withContext(Dispatchers.IO) {
                        bridge.downloadCloudFile(item.id) { current, total ->
                            downloadProgress = if (total > 0L) current.toFloat() / total.toFloat() else 0f
                        }
                    }
                }.onSuccess { path ->
                    val exportedPath = exportToPublicDirectory(path, item.mediaType)
                    downloaded++
                    notify("Download ready", exportedPath.ifBlank { item.name }, NOTIF_ID_DOWNLOAD)
                }
            }
            downloadProgress = null
            downloadingName = ""
            selectedItems = emptySet()
            show("$downloaded items saved")
            loading = false
        }
    }

    fun batchDelete(itemsToDelete: List<CloudItem>) {
        if (itemsToDelete.isEmpty()) return
        scope.launch {
            loading = true
            runCatching {
                val ids = itemsToDelete.map { it.id }
                withContext(Dispatchers.IO) { bridge.deleteCloudFiles(ids) }
            }.onSuccess {
                selectedItems = emptySet()
                show("${itemsToDelete.size} items deleted")
                refreshCloud()
            }.onFailure {
                show(it.message)
            }
            loading = false
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = CloudBg,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .background(CloudBg)
        ) {
            if (isCheckingAuth) {
                CloudLoadingAnimation()
            } else if (!authorized) {
                CloudLoginScreen(
                    phone = phone,
                    code = code,
                    password = password,
                    codeSent = codeSent,
                    passwordRequired = passwordRequired,
                    loading = loading,
                    onPhoneChange = { phone = it },
                    onCodeChange = { code = it },
                    onPasswordChange = { password = it },
                    onSendCode = {
                        saveLogin()
                        scope.launch {
                            loading = true
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    bridge.startLogin(apiId.trim(), apiHash.trim(), phone.trim()).also { it.throwIfError() }
                                }
                            }.onSuccess {
                                if (it.optString("status") == "authorized") {
                                    authorized = true
                                    refreshCloud()
                                } else {
                                    codeSent = true
                                }
                            }.onFailure { show(it.message) }
                            loading = false
                        }
                    },
                    onLogin = {
                        scope.launch {
                            loading = true
                            runCatching {
                                withContext(Dispatchers.IO) { bridge.completeLogin(code.trim(), password).also { it.throwIfError() } }
                            }.onSuccess {
                                when (it.optString("status")) {
                                    "password_required" -> passwordRequired = true
                                    "authorized" -> {
                                        authorized = true
                                        refreshCloud()
                                    }
                                }
                            }.onFailure { show(it.message) }
                            loading = false
                        }
                    }
                )
            } else {
                BackHandler(enabled = previewItem != null || selectedItems.isNotEmpty() || tab != CloudTab.Home) {
                    if (previewItem != null) {
                        previewItem = null
                    } else if (selectedItems.isNotEmpty()) {
                        selectedItems = emptySet()
                    } else if (tab != CloudTab.Home) {
                        tab = CloudTab.Home
                    }
                }
                when (tab) {
                    CloudTab.Home -> HomeScreen(
                        loading = loading,
                        stats = stats,
                        recentItems = items.take(6),
                        bridge = bridge,
                        onUpload = { uploadPicker.launch("*/*") },
                        onRefresh = { refreshCloud() },
                        onBackup = { requestUsefulPermissions(); backupNewPhotos() },
                        noteText = noteText,
                        onNoteChange = { noteText = it },
                        onSaveNote = {
                            val text = noteText.trim()
                            if (text.isBlank()) return@HomeScreen
                            scope.launch {
                                loading = true
                                runCatching { withContext(Dispatchers.IO) { bridge.uploadCloudNote(text) } }
                                    .onSuccess {
                                        noteText = ""
                                        notify("Note saved", "Text note stored in Saved Messages")
                                        refreshCloud()
                                    }.onFailure { show(it.message) }
                                loading = false
                            }
                        }
                    )

                    CloudTab.Photos -> PhotosScreen(
                        loading = loading,
                        items = items.filter { it.mediaType == "photo" || it.mediaType == "video" },
                        bridge = bridge,
                        selectedItems = selectedItems,
                        onRefresh = { refreshCloud() },
                        onUpload = { uploadPicker.launch("image/*") },
                        onItemClick = { item ->
                            if (selectedItems.isNotEmpty()) {
                                if (selectedItems.contains(item.id)) selectedItems -= item.id
                                else selectedItems += item.id
                            } else {
                                previewItem = item
                            }
                        },
                        onItemLongClick = { item ->
                            if (!selectedItems.contains(item.id)) selectedItems += item.id
                        },
                        onClearSelection = { selectedItems = emptySet() },
                        onBatchDownload = {
                            val itemsToDownload = items.filter { selectedItems.contains(it.id) }
                            batchDownload(itemsToDownload)
                        },
                        onBatchDelete = {
                            val itemsToDelete = items.filter { selectedItems.contains(it.id) }
                            batchDelete(itemsToDelete)
                        }
                    )
                    CloudTab.Files -> FilesScreen(
                        loading = loading,
                        items = items.filter { it.mediaType != "photo" && it.mediaType != "video" },
                        bridge = bridge,
                        selectedItems = selectedItems,
                        onRefresh = { refreshCloud() },
                        onUpload = { uploadPicker.launch("*/*") },
                        onItemClick = { item ->
                            if (selectedItems.isNotEmpty()) {
                                if (selectedItems.contains(item.id)) selectedItems -= item.id
                                else selectedItems += item.id
                            } else {
                                scope.launch {
                                    loading = true
                                    downloadingName = item.name
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            bridge.downloadCloudFile(item.id) { current, total ->
                                                downloadProgress = if (total > 0L) current.toFloat() / total.toFloat() else 0f
                                            }
                                        }
                                    }.onSuccess { path ->
                                        val exportedPath = exportToPublicDirectory(path, item.mediaType)
                                        downloadProgress = null
                                        downloadingName = ""
                                        notify("Download ready", exportedPath.ifBlank { item.name }, NOTIF_ID_DOWNLOAD)
                                        show("Saved: $exportedPath")
                                    }.onFailure {
                                        downloadProgress = null
                                        downloadingName = ""
                                        show(it.message)
                                    }
                                    loading = false
                                }
                            }
                        },
                        onItemLongClick = { item ->
                            if (!selectedItems.contains(item.id)) selectedItems += item.id
                        },
                        onClearSelection = { selectedItems = emptySet() },
                        onBatchDownload = {
                            val itemsToDownload = items.filter { selectedItems.contains(it.id) }
                            batchDownload(itemsToDownload)
                        },
                        onBatchDelete = {
                            val itemsToDelete = items.filter { selectedItems.contains(it.id) }
                            batchDelete(itemsToDelete)
                        }
                    )
                    CloudTab.Settings -> SettingsScreen(
                        autoBackup = autoBackup,
                        loading = loading,
                        lastBackup = cloudPrefs.getLong(KEY_LAST_BACKUP, 0L),
                        onAutoBackup = {
                            requestUsefulPermissions()
                            autoBackup = it
                            cloudPrefs.edit().putBoolean(KEY_AUTO_BACKUP, it).apply()
                            val workManager = WorkManager.getInstance(context)
                            if (it) {
                                // Request battery optimization ignore
                                val powerManager = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !powerManager.isIgnoringBatteryOptimizations(context.packageName)) {
                                    val intent = android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = android.net.Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                }
                                
                                val request = PeriodicWorkRequestBuilder<CloudBackupWorker>(15, TimeUnit.MINUTES).build()
                                workManager.enqueueUniquePeriodicWork("CloudBackup", ExistingPeriodicWorkPolicy.UPDATE, request)
                                backupNewPhotos()
                            } else {
                                workManager.cancelUniqueWork("CloudBackup")
                            }
                        },
                        onBackupNow = { requestUsefulPermissions(); backupNewPhotos() },
                        onBackupAll = { requestUsefulPermissions(); backupNewPhotos(backupAll = true) },
                        onLogout = {
                            scope.launch {
                                loading = true
                                runCatching { withContext(Dispatchers.IO) { bridge.logout() } }
                                authorized = false
                                items = emptyList()
                                stats = CloudStats()
                                loading = false
                            }
                        },
                        onDeleteAllData = {
                            showDeleteAllConfirmation = true
                        }
                    )
                }
            }

            // Floating nav + progress overlay — no Scaffold background artifact
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                // Download progress bar
                downloadProgress?.let { progress ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFEAF2FF),
                        shadowElevation = 4.dp
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Downloading ${downloadingName.take(28).let { if (downloadingName.length > 28) "$it…" else it }}",
                                    color = Ink,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "${(progress * 100).toInt()}%",
                                    color = Blue,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = Blue,
                                trackColor = Color(0xFFBFD8FF)
                            )
                        }
                    }
                }
                // Upload progress bar
                uploadProgress?.let { progress ->
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = Mint,
                        trackColor = Color(0xFFD0F7F0)
                    )
                }
                if (authorized) CloudNav(tab = tab, onTab = { tab = it })
            }
            
            previewItem?.let { item ->
                val photoItems = items.filter { it.mediaType == "photo" || it.mediaType == "video" }
                FullScreenPreview(
                    items = photoItems,
                    initialItem = item,
                    bridge = bridge,
                    onClose = { previewItem = null },
                    onDownload = { currentItem ->
                        previewItem = null
                        batchDownload(listOf(currentItem))
                    },
                    onDelete = { currentItem ->
                        previewItem = null
                        batchDelete(listOf(currentItem))
                    }
                )
            }
        }
    }
}






fun Context.copyUriToCache(uri: Uri): String {
    val name = queryDisplayName(uri).ifBlank { "cloud_upload_${System.currentTimeMillis()}" }
    val safeName = name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
    val target = File(cacheDir, safeName)
    contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input) { "Cannot open selected file" }
        target.outputStream().use { output -> input.copyTo(output) }
    }
    return target.absolutePath
}

fun Context.queryDisplayName(uri: Uri): String {
    contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) return cursor.getString(index) ?: ""
    }
    return uri.lastPathSegment ?: ""
}

fun Context.findNewPhotos(afterMillis: Long, limit: Int = 100): List<Pair<Uri, Long>> {
    val collection = if (Build.VERSION.SDK_INT >= 29) {
        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    }
    val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_ADDED)
    val afterSeconds = afterMillis / 1000L
    val selection = "${MediaStore.Images.Media.DATE_ADDED} > $afterSeconds"
    val sort = "${MediaStore.Images.Media.DATE_ADDED} DESC"
    val result = mutableListOf<Pair<Uri, Long>>()
    contentResolver.query(collection, projection, selection, null, sort)?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
        val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
        while (cursor.moveToNext() && (limit == 0 || result.size < limit)) {
            val id = cursor.getLong(idColumn)
            val date = cursor.getLong(dateColumn) * 1000L
            result += Uri.withAppendedPath(collection, id.toString()) to date
        }
    }
    return result
}

fun Context.notifyBackground(title: String, message: String, id: Int = NOTIF_ID_UPLOAD) {
    if (Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return
    val notification = NotificationCompat.Builder(this, "tele_cloud_status")
        .setSmallIcon(android.R.drawable.stat_sys_upload_done)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setAutoCancel(true)
        .build()
    ContextCompat.getSystemService(this, NotificationManager::class.java)
        ?.notify(id, notification)
}



fun exportToPublicDirectory(sourcePath: String, mediaType: String): String {
    val sourceFile = File(sourcePath)
    if (!sourceFile.exists()) return sourcePath

    val publicDir = if (mediaType == "photo" || mediaType == "video") {
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Tele Cloud")
    } else {
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Tele Cloud")
    }

    if (!publicDir.exists()) publicDir.mkdirs()

    val cleanName = sourceFile.name.replaceFirst(Regex("^dl_\\d+_"), "")
    val destFile = File(publicDir, cleanName)
    try {
        FileInputStream(sourceFile).use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        }
        return destFile.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        return sourcePath
    }
}




