package com.darkk.tele.models

data class CloudItem(
    val id: Int,
    val name: String,
    val caption: String,
    val mediaType: String,
    val size: Long,
    val date: String,
    val thumbPath: String = "",
)

data class CloudStats(
    val count: Int = 0,
    val totalSize: Long = 0,
    val photos: Int = 0,
    val videos: Int = 0,
    val documents: Int = 0,
    val audio: Int = 0,
    val notes: Int = 0,
)

enum class CloudTab { Home, Photos, Files, Settings }
