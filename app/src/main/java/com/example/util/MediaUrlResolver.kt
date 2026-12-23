package com.example.util

import java.net.URI
import java.net.URLEncoder
import java.util.Locale

enum class MediaLinkSource(val label: String) {
    GOOGLE_DRIVE("Google Drive"),
    DROPBOX("Dropbox"),
    DIRECT_HTTPS("Direct HTTPS")
}

data class ResolvedMediaUrl(
    val originalUrl: String,
    val directUrl: String,
    val source: MediaLinkSource,
    val fileId: String? = null,
    val wasConverted: Boolean = false
)

sealed class MediaUrlResolution {
    data class Valid(val resolved: ResolvedMediaUrl) : MediaUrlResolution()
    data class Invalid(val message: String) : MediaUrlResolution()
}

object MediaUrlResolver {

    private val DRIVE_FILE_PATH_REGEX = Regex("""/file/d/([a-zA-Z0-9_-]{10,})""")
    private val DRIVE_FOLDER_REGEX = Regex("""/drive/(?:u/\d+/)?folders/""")
    private val DRIVE_ID_QUERY_REGEX = Regex("""[?&]id=([a-zA-Z0-9_-]{10,})""")
    private val HTML_FORM_ACTION_REGEX = Regex(
        """<form[^>]+action=["']([^"']+)["'][^>]*>(.*?)</form>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val HTML_INPUT_TAG_REGEX = Regex(
        """<input\b[^>]*>""",
        RegexOption.IGNORE_CASE
    )
    private val HTML_ATTR_NAME_REGEX = Regex("""name=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val HTML_ATTR_VALUE_REGEX = Regex("""value=["']([^"']*)["']""", RegexOption.IGNORE_CASE)
    private val CONFIRM_HREF_REGEX = Regex(
        """href=["']([^"']*(?:confirm=|drive\.usercontent\.google\.com/download)[^"']*)["']""",
        RegexOption.IGNORE_CASE
    )
    private val CONTENT_DISPOSITION_FILENAME_REGEX = Regex(
        """filename\*?=(?:UTF-8'')?["']?([^"';\r\n]+)["']?""",
        RegexOption.IGNORE_CASE
    )

    private val ALLOWED_EXTENSIONS = setOf(
        "mp3", "m4a", "wav", "flac", "ogg", "aac", "opus",
        "mp4", "mkv", "webm", "mov"
    )

    fun resolve(rawInput: String): MediaUrlResolution {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return MediaUrlResolution.Invalid("Paste a Google Drive share link or direct HTTPS media URL.")
        }
        if (trimmed.length > 2048) {
            return MediaUrlResolution.Invalid("Link is too long (maximum 2048 characters).")
        }
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return MediaUrlResolution.Invalid("That link format is not valid. Check for extra spaces.")
        }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "https") {
            return MediaUrlResolution.Invalid("Only secure https:// links are allowed.")
        }
        val host = uri.host?.lowercase(Locale.ROOT)
            ?: return MediaUrlResolution.Invalid("Link is missing a valid website address.")

        // Google Drive detection & automatic direct download conversion
        if (isGoogleDriveHost(host)) {
            if (DRIVE_FOLDER_REGEX.containsMatchIn(trimmed)) {
                return MediaUrlResolution.Invalid(
                    "That is a Google Drive folder link. Open the audio/video file itself, tap Share -> Copy link, and paste it here."
                )
            }
            val fileId = extractGoogleDriveFileId(trimmed)
                ?: return MediaUrlResolution.Invalid(
                    "Could not find a Google Drive file ID in this link. Use Share -> Copy link on the audio or MP4 file."
                )
            val directUrl = "https://drive.google.com/uc?export=download&id=$fileId"
            return MediaUrlResolution.Valid(
                ResolvedMediaUrl(
                    originalUrl = trimmed,
                    directUrl = directUrl,
                    source = MediaLinkSource.GOOGLE_DRIVE,
                    fileId = fileId,
                    wasConverted = trimmed != directUrl
                )
            )
        }

        // Dropbox share link normalization (?dl=0 -> ?dl=1)
        if (host == "dropbox.com" || host == "www.dropbox.com") {
            val directUrl = normalizeDropboxUrl(trimmed)
            return MediaUrlResolution.Valid(
                ResolvedMediaUrl(
                    originalUrl = trimmed,
                    directUrl = directUrl,
                    source = MediaLinkSource.DROPBOX,
                    wasConverted = directUrl != trimmed
                )
            )
        }

        return MediaUrlResolution.Valid(
            ResolvedMediaUrl(
                originalUrl = trimmed,
                directUrl = trimmed,
                source = MediaLinkSource.DIRECT_HTTPS,
                wasConverted = false
            )
        )
    }

    fun isGoogleDriveHost(host: String): Boolean {
        val h = host.lowercase(Locale.ROOT)
        return h == "drive.google.com" ||
            h == "docs.google.com" ||
            h == "drive.usercontent.google.com"
    }

    fun extractGoogleDriveFileId(url: String): String? {
        DRIVE_FILE_PATH_REGEX.find(url)?.groupValues?.getOrNull(1)?.let { return it }
        DRIVE_ID_QUERY_REGEX.find(url)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }

    /**
     * Parses Google Drive's large-file virus-scan HTML warning page and returns
     * the direct confirmation URL if present.
     */
    fun extractGoogleDriveConfirmUrl(html: String): String? {
        // Preferred modern format: <form id="download-form" action="https://drive.usercontent.google.com/download">
        HTML_FORM_ACTION_REGEX.findAll(html).forEach { match ->
            val rawAction = decodeHtmlEntities(match.groupValues[1])
            val body = match.groupValues[2]
            if (rawAction.contains("drive.usercontent.google.com/download", ignoreCase = true) ||
                rawAction.contains("drive.google.com/uc", ignoreCase = true)
            ) {
                val params = linkedMapOf<String, String>()
                HTML_INPUT_TAG_REGEX.findAll(body).forEach { inputMatch ->
                    val tag = inputMatch.value
                    val name = HTML_ATTR_NAME_REGEX.find(tag)?.groupValues?.getOrNull(1)
                    val value = HTML_ATTR_VALUE_REGEX.find(tag)?.groupValues?.getOrNull(1)
                    if (!name.isNullOrBlank() && value != null) {
                        params[name] = decodeHtmlEntities(value)
                    }
                }
                if (params.isNotEmpty()) {
                    val query = params.entries.joinToString("&") { (k, v) ->
                        "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
                    }
                    val separator = if (rawAction.contains("?")) "&" else "?"
                    return "$rawAction$separator$query"
                }
            }
        }

        // Legacy fallback: <a href="...confirm=...">
        val hrefMatch = CONFIRM_HREF_REGEX.find(html)?.groupValues?.getOrNull(1) ?: return null
        val decoded = decodeHtmlEntities(hrefMatch)
        return when {
            decoded.startsWith("https://", ignoreCase = true) -> decoded
            decoded.startsWith("/") -> "https://drive.google.com$decoded"
            else -> null
        }
    }

    fun inferExtensionFromHeadersOrUrl(
        contentDisposition: String?,
        contentType: String?,
        url: String
    ): String? {
        if (!contentDisposition.isNullOrBlank()) {
            val fileName = CONTENT_DISPOSITION_FILENAME_REGEX.find(contentDisposition)
                ?.groupValues?.getOrNull(1)
                ?.trim()
            val ext = fileName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)
            if (ext in ALLOWED_EXTENSIONS) return ext
        }

        val mime = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)
        val mimeExt = when (mime) {
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/mp4", "audio/x-m4a", "audio/aac" -> "m4a"
            "audio/ogg", "application/ogg" -> "ogg"
            "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
            "audio/flac", "audio/x-flac" -> "flac"
            "audio/opus" -> "opus"
            "video/mp4" -> "mp4"
            "video/webm" -> "webm"
            "video/quicktime" -> "mov"
            "video/x-matroska" -> "mkv"
            else -> null
        }
        if (mimeExt != null) return mimeExt

        return try {
            val path = URI(url).path ?: return null
            val ext = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
            ext.takeIf { it in ALLOWED_EXTENSIONS }
        } catch (_: Exception) {
            null
        }
    }

    fun isHtmlContentType(contentType: String?): Boolean {
        val mime = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT) ?: return false
        return mime == "text/html" || mime == "application/xhtml+xml"
    }

    private fun normalizeDropboxUrl(url: String): String {
        return when {
            url.contains("dl=0") -> url.replace("dl=0", "dl=1")
            url.contains("dl=1") -> url
            url.contains("?") -> "$url&dl=1"
            else -> "$url?dl=1"
        }
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }
}
