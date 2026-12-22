package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

object MediaType {
    const val AUDIO = "AUDIO"
    const val VIDEO = "VIDEO"
}

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val mediaType: String = MediaType.AUDIO,
    val sourceUri: String,
    val localFilePath: String? = null,
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val isDownloaded: Boolean = false,
    val isRemoteStream: Boolean = false,
    val accentIndex: Int = 0,
    val dateAddedMs: Long = System.currentTimeMillis()
) {
    val isVideo: Boolean
        get() = mediaType == MediaType.VIDEO

    fun playableUri(): String {
        val local = localFilePath
        return if (isDownloaded && !local.isNullOrBlank()) {
            "file://$local"
        } else {
            sourceUri
        }
    }
}
