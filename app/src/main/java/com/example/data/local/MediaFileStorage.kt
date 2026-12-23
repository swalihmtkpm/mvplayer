package com.example.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import com.example.util.MediaLinkSource
import com.example.util.MediaUrlResolution
import com.example.util.MediaUrlResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class DownloadedMediaResult(
    val localFilePath: String,
    val fileSizeBytes: Long,
    val durationMs: Long
)

data class MediaLinkCheckResult(
    val resolvedUrl: String,
    val source: MediaLinkSource,
    val contentType: String?,
    val contentLengthBytes: Long,
    val suggestedExtension: String?
)

class MediaFileStorage(private val context: Context) {

    private val offlineDir: File
        get() = File(context.filesDir, "offline").apply { mkdirs() }

    private fun buildClient(): OkHttpClient {
        val cookieStore = ConcurrentHashMap<String, MutableList<Cookie>>()
        val jar = object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                val hostCookies = cookieStore.getOrPut(url.host) { mutableListOf() }
                synchronized(hostCookies) {
                    cookies.forEach { incoming ->
                        hostCookies.removeAll { it.name == incoming.name }
                        hostCookies.add(incoming)
                    }
                }
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                return cookieStore[url.host]?.let { synchronized(it) { it.toList() } } ?: emptyList()
            }
        }
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .cookieJar(jar)
            .build()
    }

    suspend fun verifyMediaLink(rawUrl: String): Result<MediaLinkCheckResult> = withContext(Dispatchers.IO) {
        try {
            val resolved = when (val res = MediaUrlResolver.resolve(rawUrl)) {
                is MediaUrlResolution.Valid -> res.resolved
                is MediaUrlResolution.Invalid -> throw IllegalArgumentException(res.message)
            }
            val client = buildClient()
            val response = executeWithDriveConfirm(client, resolved.directUrl, peekOnly = true)
            response.use { res ->
                val contentType = res.header("Content-Type")
                val contentDisposition = res.header("Content-Disposition")
                if (MediaUrlResolver.isHtmlContentType(contentType)) {
                    throw IOException(htmlErrorMessage(resolved.source))
                }
                val contentLength = res.body?.contentLength()?.coerceAtLeast(-1L) ?: -1L
                val ext = MediaUrlResolver.inferExtensionFromHeadersOrUrl(
                    contentDisposition = contentDisposition,
                    contentType = contentType,
                    url = res.request.url.toString()
                )
                Result.success(
                    MediaLinkCheckResult(
                        resolvedUrl = resolved.directUrl,
                        source = resolved.source,
                        contentType = contentType?.substringBefore(';')?.trim(),
                        contentLengthBytes = contentLength,
                        suggestedExtension = ext
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadStreamForOffline(
        streamUrl: String,
        isVideo: Boolean,
        onProgress: (Float) -> Unit
    ): DownloadedMediaResult = withContext(Dispatchers.IO) {
        val resolved = when (val res = MediaUrlResolver.resolve(streamUrl)) {
            is MediaUrlResolution.Valid -> res.resolved
            is MediaUrlResolution.Invalid -> throw IllegalArgumentException(res.message)
        }
        val client = buildClient()
        var destination: File? = null

        try {
            executeWithDriveConfirm(client, resolved.directUrl, peekOnly = false).use { response ->
                val contentType = response.header("Content-Type")
                if (MediaUrlResolver.isHtmlContentType(contentType)) {
                    throw IOException(htmlErrorMessage(resolved.source))
                }
                val body = response.body ?: throw IOException("Empty response from server.")
                val ext = MediaUrlResolver.inferExtensionFromHeadersOrUrl(
                    contentDisposition = response.header("Content-Disposition"),
                    contentType = contentType,
                    url = response.request.url.toString()
                ) ?: if (isVideo) "mp4" else "mp3"

                val outFile = File(offlineDir, "${UUID.randomUUID()}.$ext")
                destination = outFile

                val totalBytes = body.contentLength()
                var downloaded = 0L
                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { output ->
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

            val finalFile = destination ?: throw IOException("Download failed before creating file.")
            if (finalFile.length() == 0L) {
                throw IOException("Downloaded file is empty.")
            }

            val durationMs = extractDurationMs(finalFile.absolutePath)
            onProgress(1f)
            DownloadedMediaResult(
                localFilePath = finalFile.absolutePath,
                fileSizeBytes = finalFile.length(),
                durationMs = durationMs
            )
        } catch (e: Exception) {
            destination?.delete()
            throw e
        }
    }

    private fun executeWithDriveConfirm(
        client: OkHttpClient,
        targetUrl: String,
        peekOnly: Boolean
    ): Response {
        val initialRequest = Request.Builder()
            .url(targetUrl)
            .header("User-Agent", USER_AGENT)
            .build()
        val initialResponse = client.newCall(initialRequest).execute()
        if (!initialResponse.isSuccessful) {
            val code = initialResponse.code
            initialResponse.close()
            throw IOException("Link returned HTTP $code. Check that the file is public and still exists.")
        }

        val contentType = initialResponse.header("Content-Type")
        if (!MediaUrlResolver.isHtmlContentType(contentType)) {
            return initialResponse
        }

        // Handle Google Drive's large-file virus-scan HTML confirmation page automatically.
        val html = initialResponse.use { res ->
            val raw = res.body?.string().orEmpty()
            if (raw.length > MAX_CONFIRM_HTML_BYTES) raw.take(MAX_CONFIRM_HTML_BYTES) else raw
        }
        val confirmUrl = MediaUrlResolver.extractGoogleDriveConfirmUrl(html)
            ?: throw IOException(
                if (targetUrl.contains("drive.google.com", ignoreCase = true) ||
                    targetUrl.contains("drive.usercontent.google.com", ignoreCase = true)
                ) {
                    htmlErrorMessage(MediaLinkSource.GOOGLE_DRIVE)
                } else {
                    htmlErrorMessage(MediaLinkSource.DIRECT_HTTPS)
                }
            )

        val confirmRequest = Request.Builder()
            .url(confirmUrl)
            .header("User-Agent", USER_AGENT)
            .build()
        val confirmResponse = client.newCall(confirmRequest).execute()
        if (!confirmResponse.isSuccessful) {
            val code = confirmResponse.code
            confirmResponse.close()
            throw IOException("Google Drive download failed (HTTP $code). Verify sharing is 'Anyone with the link'.")
        }
        if (peekOnly && MediaUrlResolver.isHtmlContentType(confirmResponse.header("Content-Type"))) {
            confirmResponse.close()
            throw IOException(htmlErrorMessage(MediaLinkSource.GOOGLE_DRIVE))
        }
        return confirmResponse
    }

    private fun htmlErrorMessage(source: MediaLinkSource): String {
        return when (source) {
            MediaLinkSource.GOOGLE_DRIVE ->
                "This Google Drive link returned a webpage instead of the file. In Google Drive, set sharing to 'Anyone with the link' (Viewer) and try again."
            MediaLinkSource.DROPBOX ->
                "This Dropbox link returned a webpage instead of the file. Make sure the file is shared publicly."
            MediaLinkSource.DIRECT_HTTPS ->
                "This link opened a webpage instead of an audio/video file. Paste a direct .mp3/.mp4 or public Google Drive file link."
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

    companion object {
        private const val USER_AGENT = "MVPlayer/1.0 (Android)"
        private const val MAX_CONFIRM_HTML_BYTES = 256 * 1024
    }
}
