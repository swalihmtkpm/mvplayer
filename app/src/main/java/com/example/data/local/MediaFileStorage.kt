package com.example.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class DownloadedMediaResult(
    val localFilePath: String,
    val fileSizeBytes: Long,
    val durationMs: Long
)

class MediaFileStorage(private val context: Context) {

    private val offlineDir: File
        get() = File(context.filesDir, "offline").apply { mkdirs() }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun downloadStreamForOffline(
        streamUrl: String,
        isVideo: Boolean,
        onProgress: (Float) -> Unit
    ): DownloadedMediaResult = withContext(Dispatchers.IO) {
        val cleanUrl = streamUrl.trim()
        require(cleanUrl.startsWith("https://", ignoreCase = true)) {
            "Only HTTPS URLs can be downloaded."
        }
        val ext = inferExtensionFromUrl(cleanUrl) ?: if (isVideo) "mp4" else "mp3"
        val destination = File(offlineDir, "${UUID.randomUUID()}.$ext")

        try {
            val request = Request.Builder().url(cleanUrl).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Download failed (HTTP ${response.code})")
                }
                val body = response.body ?: throw IOException("Empty response from server")
                val totalBytes = body.contentLength()
                var downloaded = 0L
                body.byteStream().use { input ->
                    FileOutputStream(destination).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f))
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (destination.length() == 0L) {
                throw IOException("Downloaded file is empty")
            }

            val durationMs = extractDurationMs(destination.absolutePath)
            onProgress(1f)
            DownloadedMediaResult(
                localFilePath = destination.absolutePath,
                fileSizeBytes = destination.length(),
                durationMs = durationMs
            )
        } catch (e: Exception) {
            destination.delete()
            throw e
        }
    }

    fun fileExists(filePath: String?): Boolean {
        if (filePath.isNullOrBlank()) return false
        return runCatching { File(filePath).exists() }.getOrDefault(false)
    }

    fun deleteFileSafely(filePath: String?) {
        if (filePath.isNullOrBlank()) return
        runCatching {
            val file = File(filePath)
            val canonicalFilesDir = context.filesDir.canonicalPath
            if (file.exists() && file.canonicalPath.startsWith(canonicalFilesDir)) {
                file.delete()
            }
        }
    }

    private fun extractDurationMs(filePath: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L)
                ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun inferExtensionFromUrl(url: String): String? {
        val path = Uri.parse(url).path ?: return null
        val ext = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext.takeIf { it in ALLOWED_EXTENSIONS }
    }

    companion object {
        private val ALLOWED_EXTENSIONS = setOf(
            "mp3", "m4a", "wav", "flac", "ogg", "aac", "opus",
            "mp4", "mkv", "webm", "mov"
        )
    }
}
