package com.example

import com.example.util.MediaLinkSource
import com.example.util.MediaUrlResolution
import com.example.util.MediaUrlResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaUrlResolverTest {

    @Test
    fun `converts Google Drive file share link to direct download URL`() {
        val shareUrl = "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz12345/view?usp=sharing"
        val result = MediaUrlResolver.resolve(shareUrl) as MediaUrlResolution.Valid
        assertEquals(MediaLinkSource.GOOGLE_DRIVE, result.resolved.source)
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOpQrStUvWxYz12345",
            result.resolved.directUrl
        )
        assertTrue(result.resolved.wasConverted)
    }

    @Test
    fun `converts Google Drive open id link`() {
        val openUrl = "https://drive.google.com/open?id=1AbCdEfGhIjKlMnOpQrStUvWxYz12345"
        val result = MediaUrlResolver.resolve(openUrl) as MediaUrlResolution.Valid
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOpQrStUvWxYz12345",
            result.resolved.directUrl
        )
    }

    @Test
    fun `rejects Google Drive folder link with helpful message`() {
        val folderUrl = "https://drive.google.com/drive/folders/1AbCdEfGhIjKlMnOpQrStUvWxYz12345?usp=sharing"
        val result = MediaUrlResolver.resolve(folderUrl)
        assertTrue(result is MediaUrlResolution.Invalid)
        assertTrue((result as MediaUrlResolution.Invalid).message.contains("folder", ignoreCase = true))
    }

    @Test
    fun `normalizes Dropbox share link dl=0 to dl=1`() {
        val dropboxUrl = "https://www.dropbox.com/scl/fi/abc123/nasheed.mp3?rlkey=xyz&dl=0"
        val result = MediaUrlResolver.resolve(dropboxUrl) as MediaUrlResolution.Valid
        assertEquals(MediaLinkSource.DROPBOX, result.resolved.source)
        assertTrue(result.resolved.directUrl.endsWith("dl=1"))
        assertTrue(result.resolved.wasConverted)
    }

    @Test
    fun `keeps Archive org direct HTTPS link unchanged`() {
        val archiveUrl = "https://archive.org/download/sample/nasheed.mp3"
        val result = MediaUrlResolver.resolve(archiveUrl) as MediaUrlResolution.Valid
        assertEquals(MediaLinkSource.DIRECT_HTTPS, result.resolved.source)
        assertEquals(archiveUrl, result.resolved.directUrl)
        assertFalse(result.resolved.wasConverted)
    }

    @Test
    fun `rejects insecure http link`() {
        val result = MediaUrlResolver.resolve("http://example.com/song.mp3")
        assertTrue(result is MediaUrlResolution.Invalid)
    }

    @Test
    fun `extracts modern Google Drive download confirmation form URL`() {
        val html = """
            <html><body>
            <form id="download-form" action="https://drive.usercontent.google.com/download" method="get">
              <input type="hidden" name="id" value="1AbCdEfGhIjKlMnOpQrStUvWxYz12345">
              <input type="hidden" name="export" value="download">
              <input type="hidden" name="confirm" value="t">
              <input type="hidden" name="uuid" value="abc-123-def">
            </form>
            </body></html>
        """.trimIndent()
        val confirmUrl = MediaUrlResolver.extractGoogleDriveConfirmUrl(html)
        assertNotNull(confirmUrl)
        assertTrue(confirmUrl!!.startsWith("https://drive.usercontent.google.com/download?"))
        assertTrue(confirmUrl.contains("id=1AbCdEfGhIjKlMnOpQrStUvWxYz12345"))
        assertTrue(confirmUrl.contains("confirm=t"))
        assertTrue(confirmUrl.contains("uuid=abc-123-def"))
    }

    @Test
    fun `returns null when HTML has no Google Drive confirmation form`() {
        val html = "<html><body>Sign in to continue to Google Drive</body></html>"
        assertNull(MediaUrlResolver.extractGoogleDriveConfirmUrl(html))
    }

    @Test
    fun `infers file extension from Content-Disposition or Content-Type`() {
        assertEquals(
            "mp3",
            MediaUrlResolver.inferExtensionFromHeadersOrUrl(
                contentDisposition = "attachment; filename=\"madinah_nasheed.mp3\"",
                contentType = "application/octet-stream",
                url = "https://drive.google.com/uc?export=download&id=1234567890"
            )
        )
        assertEquals(
            "mp4",
            MediaUrlResolver.inferExtensionFromHeadersOrUrl(
                contentDisposition = null,
                contentType = "video/mp4",
                url = "https://drive.usercontent.google.com/download?id=1234567890"
            )
        )
        assertTrue(MediaUrlResolver.isHtmlContentType("text/html; charset=utf-8"))
        assertFalse(MediaUrlResolver.isHtmlContentType("audio/mpeg"))
    }
}
