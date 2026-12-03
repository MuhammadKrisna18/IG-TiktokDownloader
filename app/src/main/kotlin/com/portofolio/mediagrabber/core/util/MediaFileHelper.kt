package com.portofolio.mediagrabber.core.util

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.portofolio.mediagrabber.domain.model.DownloadedMedia

object MediaFileHelper {

    fun isImageFilename(filename: String): Boolean {
        val lower = filename.lowercase()
        return lower.endsWith(".jpg") ||
            lower.endsWith(".jpeg") ||
            lower.endsWith(".png") ||
            lower.endsWith(".webp")
    }

    fun openInGallery(context: Context, uriString: String, filename: String?) {
        val isImage = filename?.let(::isImageFilename) == true
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(uriString), if (isImage) "image/*" else "video/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun shareMedia(context: Context, media: DownloadedMedia) {
        val isImage = isImageFilename(media.filename)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (isImage) "image/*" else "video/*"
            putExtra(Intent.EXTRA_STREAM, Uri.parse(media.contentUri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, media.title))
        }
    }

    fun readClipboardUrl(context: Context): String? {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = clipboard?.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val rawText = clip.getItemAt(0).text?.toString() ?: ""
                rawText.takeIf { it.isNotBlank() }?.let(UrlExtractor::extractUrl)
            } else {
                null
            }
        }.getOrNull()
    }
}
