package com.darkk.tele.bridge

import android.content.Context
import com.chaquo.python.Python
import com.darkk.tele.models.CloudItem
import com.darkk.tele.models.CloudStats
import org.json.JSONArray
import org.json.JSONObject

class TelegramBridge(context: Context) {
    private val module = Python.getInstance().getModule("telegram_bridge")
    val thumbSemaphore = kotlinx.coroutines.sync.Semaphore(2)

    init {
        module.callAttr("configure", context.applicationContext.filesDir.absolutePath)
    }

    fun isAuthorized(apiId: String, apiHash: String): JSONObject =
        call("is_authorized", apiId, apiHash)

    fun startLogin(apiId: String, apiHash: String, phone: String): JSONObject =
        call("start_login", apiId, apiHash, phone)

    fun completeLogin(code: String, password: String): JSONObject =
        call("complete_login", code, password)

    fun listCloud(): Pair<List<CloudItem>, CloudStats> {
        val response = call("list_cloud_files", 200).also { it.throwIfError() }
        return response.getJSONArray("items").toCloudItems() to response.getJSONObject("stats").toCloudStats()
    }

    fun uploadCloudFile(path: String, caption: String, onProgress: ((Long, Long) -> Unit)? = null): CloudItem {
        val response = if (onProgress != null) {
            call("upload_cloud_file", path, caption, onProgress).also { it.throwIfError() }
        } else {
            call("upload_cloud_file", path, caption).also { it.throwIfError() }
        }
        return response.getJSONObject("item").toCloudItem()
    }

    fun uploadCloudNote(text: String): CloudItem {
        val response = call("upload_cloud_note", text).also { it.throwIfError() }
        return response.getJSONObject("item").toCloudItem()
    }

    fun downloadCloudFile(messageId: Int, onProgress: ((Long, Long) -> Unit)? = null): String {
        val response = if (onProgress != null) {
            call("download_cloud_file", messageId.toString(), onProgress).also { it.throwIfError() }
        } else {
            call("download_cloud_file", messageId.toString()).also { it.throwIfError() }
        }
        return response.optString("path")
    }

    fun getThumb(messageId: Int): String {
        val response = call("get_thumb", messageId.toString())
        return response.optString("path")
    }

    fun searchCloudFile(name: String): Boolean {
        val response = call("search_cloud_file", name).also { it.throwIfError() }
        return response.optBoolean("exists", false)
    }

    fun getAllCloudCaptions(): Set<String> {
        val response = call("get_all_cloud_captions").also { it.throwIfError() }
        val arr = response.getJSONArray("captions")
        val set = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            val cap = arr.getString(i)
            if (cap.isNotBlank()) set.add(cap)
        }
        return set
    }

    fun deleteCloudFiles(messageIds: List<Int>) {
        val jsonArray = JSONArray(messageIds)
        call("delete_cloud_files", jsonArray.toString()).also { it.throwIfError() }
    }

    fun deleteAllCloudFiles(): Int {
        val response = call("delete_all_cloud_files").also { it.throwIfError() }
        return response.optInt("deleted_count", 0)
    }

    fun logout(): JSONObject = call("logout")

    private fun call(name: String, vararg args: Any): JSONObject =
        JSONObject(module.callAttr(name, *args).toString())
}

fun JSONObject.throwIfError() {
    if (!optBoolean("ok")) throw IllegalStateException(optString("error", "Request failed"))
}

private fun JSONArray.toCloudItems(): List<CloudItem> =
    (0 until length()).map { getJSONObject(it).toCloudItem() }

private fun JSONObject.toCloudItem(): CloudItem =
    CloudItem(
        id = optInt("id"),
        name = optString("name").ifBlank { optString("caption").ifBlank { "Cloud item" } },
        caption = optString("caption"),
        mediaType = optString("media_type", "document"),
        size = optLong("size"),
        date = optString("date"),
        thumbPath = optString("thumb_path"),
    )

private fun JSONObject.toCloudStats(): CloudStats =
    CloudStats(
        count = optInt("count"),
        totalSize = optLong("total_size"),
        photos = optInt("photos"),
        videos = optInt("videos"),
        documents = optInt("documents"),
        audio = optInt("audio"),
        notes = optInt("notes"),
    )
