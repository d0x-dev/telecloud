package com.darkk.tele

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.chaquo.python.Python
import com.darkk.tele.bridge.TelegramBridge
import com.chaquo.python.android.AndroidPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CloudBackupWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private fun createForegroundInfo(progress: Int, max: Int, phase: String = "Backing up"): ForegroundInfo {
        val title = "Tele Cloud Backup"
        val message = "$phase... ($progress / $max)"
        
        val cancelIntent = androidx.work.WorkManager.getInstance(applicationContext)
            .createCancelPendingIntent(id)
            
        val notification = NotificationCompat.Builder(applicationContext, "tele_cloud_status")
            .setContentTitle(title)
            .setTicker(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setOngoing(true)
            .setProgress(max, progress, false)
            .setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelIntent)
            .build()
            
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(1001, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(1001, notification)
        }
    }

    override suspend fun doWork(): Result {
        return withContext(Dispatchers.IO) {
            try {
                if (!Python.isStarted()) {
                    Python.start(AndroidPlatform(context))
                }

                val bridge = TelegramBridge(context)
                val prefs = context.getSharedPreferences(CLOUD_PREFS, Context.MODE_PRIVATE)
                val autoBackup = prefs.getBoolean(KEY_AUTO_BACKUP, false)
                
                // If this is not a manual backup request and auto-backup is off, skip.
                val isManual = inputData.getBoolean("manual", false)
                if (!autoBackup && !isManual) {
                    return@withContext Result.success()
                }

                val backupAll = inputData.getBoolean("backup_all", false)

                // ── PHASE 1: Fetch all existing captions from Saved Messages ──
                // This is ONE batch API call that gets everything already uploaded.
                setForeground(createForegroundInfo(0, 0, "Checking cloud"))
                val existingCaptions: Set<String> = try {
                    bridge.getAllCloudCaptions()
                } catch (e: Exception) {
                    e.printStackTrace()
                    emptySet()
                }

                // ── PHASE 2: Get all photos from the phone ──
                val lastBackup = if (backupAll) 0L else prefs.getLong(KEY_LAST_BACKUP, 0L)
                val allPhotos = context.findNewPhotos(lastBackup, limit = if (backupAll) 0 else 1000)
                
                if (allPhotos.isEmpty()) {
                    context.notifyBackground("Backup complete", "No new photos found")
                    return@withContext Result.success()
                }

                // ── PHASE 3: Filter out already backed-up photos ──
                // Get display names for all photos and check against cloud captions
                val photosToUpload = mutableListOf<Pair<android.net.Uri, Long>>()
                for ((uri, date) in allPhotos) {
                    val displayName = context.queryDisplayName(uri)
                    if (displayName.isNotBlank() && displayName in existingCaptions) {
                        // Already in cloud, skip
                        continue
                    }
                    photosToUpload.add(uri to date)
                }

                if (photosToUpload.isEmpty()) {
                    // Update timestamp since all are backed up
                    val maxDate = allPhotos.maxOfOrNull { it.second } ?: lastBackup
                    if (maxDate > lastBackup) {
                        prefs.edit().putLong(KEY_LAST_BACKUP, maxDate).apply()
                    }
                    context.notifyBackground("Backup complete", "All ${allPhotos.size} photos already backed up")
                    return@withContext Result.success()
                }

                // ── PHASE 4: Upload only the missing photos ──
                var uploaded = 0
                var maxDate = lastBackup
                val total = photosToUpload.size

                setForeground(createForegroundInfo(0, total, "Uploading"))

                for ((uri, date) in photosToUpload) {
                    val path = context.copyUriToCache(uri)
                    val displayName = context.queryDisplayName(uri)
                    val name = if (displayName.isNotBlank()) displayName else java.io.File(path).name
                    
                    bridge.uploadCloudFile(path, name)
                    if (date > maxDate) maxDate = date
                    uploaded += 1
                    
                    // Clean up cache file after upload
                    try { java.io.File(path).delete() } catch (_: Exception) {}
                    
                    setForeground(createForegroundInfo(uploaded, total, "Uploading"))
                }

                // Save timestamp
                if (maxDate > lastBackup) {
                    prefs.edit().putLong(KEY_LAST_BACKUP, maxDate).apply()
                }
                
                val alreadyBacked = allPhotos.size - photosToUpload.size
                context.notifyBackground(
                    "Backup complete", 
                    "$uploaded uploaded, $alreadyBacked already in cloud"
                )

                Result.success()
            } catch (e: Exception) {
                e.printStackTrace()
                Result.retry()
            }
        }
    }
}
