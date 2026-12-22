package com.example.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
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

data class ImportedMediaFile(
    val filePath: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val displayFileName: String
)

class MediaFileStorage(private val context: Context) {

    private val catalogDir: File
        get() = File(context.filesDir, "catalog").apply { mkdirs() }

    private val offlineDir: File
        get() = File(context.filesDir, "offline").apply { mkdirs() }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun importFromUri(uri: Uri, isVideo: Boolean): ImportedMediaFile =
        withContext(Dispatchers.IO) {
            val displayName = queryDisplayName(uri) ?: if (isVideo) "video.mp4" else "audio.mp3"
            val ext = resolveSafeExtension(uri, displayName, isVideo)
            val destination = File(catalogDir, "${UUID.randomUUID()}.$ext")

            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Could not open selected file.")

            inputStream.use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }

            if (destination.length() == 0L) {
                destination.delete()
                throw IOException("Selected file is empty.")
            }

            val durationMs = extractDurationMs(destination.absolutePath)
            ImportedMediaFile(
                filePath = destination.absolutePath,
                fileSizeBytes = destination.length(),
                durationMs = durationMs,
                displayFileName = displayName
            )
        }

    suspend fun downloadForOffline(
        sourceUri: String,
        isRemoteStream: Boolean,
        isVideo: Boolean,
        onProgress: (Float) -> Unit
    ): Pair<String, Long> = withContext(Dispatchers.IO) {
        val ext = if (isVideo) "mp4" else inferExtensionFromUrl(sourceUri) ?: "mp3"
        val destination = File(offlineDir, "${UUID.randomUUID()}.$ext")

        try {
            if (isRemoteStream) {
                val request = Request.Builder().url(sourceUri).build()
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
            } else {
                val sourcePath = Uri.parse(sourceUri).path
                    ?: throw IOException("Invalid local media path")
                val sourceFile = File(sourcePath)
                if (!sourceFile.exists()) {
                    throw IOException("Source media file is missing")
                }
                val totalBytes = sourceFile.length().coerceAtLeast(1L)
                var copied = 0L
                sourceFile.inputStream().use { input ->
                    FileOutputStream(destination).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            copied += read
                            onProgress((copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f))
                        }
                        output.flush()
                    }
                }
            }

            if (destination.length() == 0L) {
                throw IOException("Downloaded file is empty")
            }
            onProgress(1f)
            destination.absolutePath to destination.length()
        } catch (e: Exception) {
            destination.delete()
            throw e
        }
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

    fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }

    fun queryFileSize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0) cursor.getLong(idx) else 0L
                    } else 0L
                } ?: 0L
        }.getOrDefault(0L)
    }

    fun extractDurationMs(filePath: String): Long {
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

    private fun resolveSafeExtension(uri: Uri, displayName: String, isVideo: Boolean): String {
        val fromName = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (fromName in ALLOWED_EXTENSIONS) return fromName

        val mime = context.contentResolver.getType(uri)
        val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase(Locale.ROOT)
        if (fromMime != null && fromMime in ALLOWED_EXTENSIONS) return fromMime

        return if (isVideo) "mp4" else "mp3"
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
