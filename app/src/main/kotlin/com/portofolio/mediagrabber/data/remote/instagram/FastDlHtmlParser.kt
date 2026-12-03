package com.portofolio.mediagrabber.data.remote.instagram

import com.portofolio.mediagrabber.domain.model.DownloadOption
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.decodeBase64
import java.util.UUID

data class FastDlTokens(
    val kExp: String,
    val kToken: String
)

data class FastDlParsedMedia(
    val thumbnailUrl: String,
    val options: List<DownloadOption>
)

@Serializable
private data class SnapCdnTokenPayload(
    @SerialName("url") val url: String? = null,
    @SerialName("filename") val filename: String? = null
)

object FastDlHtmlParser {

    private val kExpRegex = Regex("""k_exp\s*=\s*"([^"]+)"""")
    private val kTokenRegex = Regex("""k_token\s*=\s*"([^"]+)"""")
    private val imgSrcRegex = Regex("""<img[^>]+src="([^"]+)"""")
    private val anchorRegex = Regex("""<a[^>]+href="([^"]+)"[^>]*title="([^"]*)"[^>]*>""")
    private val tokenParamRegex = Regex("""[?&]token=([^&]+)""")
    private val htmlTagRegex = Regex("""<[^>]+>""")

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun extractTokens(html: String): FastDlTokens? {
        val exp = kExpRegex.find(html)?.groupValues?.getOrNull(1) ?: return null
        val tok = kTokenRegex.find(html)?.groupValues?.getOrNull(1) ?: return null
        return FastDlTokens(kExp = exp, kToken = tok)
    }

    fun stripHtml(input: String): String {
        return htmlTagRegex.replace(input, "").replace("&amp;", "&").trim()
    }

    fun parseMediaHtml(html: String): FastDlParsedMedia {
        val rawThumb = imgSrcRegex.find(html)?.groupValues?.getOrNull(1)?.replace("&amp;", "&") ?: ""
        val thumbUrl = resolveDirectUrl(rawThumb)

        val options = mutableListOf<DownloadOption>()
        var itemIndex = 1

        anchorRegex.findAll(html).forEach { match ->
            val rawHref = match.groupValues.getOrNull(1)?.replace("&amp;", "&") ?: ""
            val title = match.groupValues.getOrNull(2) ?: ""
            if (rawHref.startsWith("http") && !title.contains("Thumbnail", ignoreCase = true)) {
                val resolvedUrl = resolveDirectUrl(rawHref)
                val isPhoto = title.contains("Photo", ignoreCase = true) ||
                    title.contains("Image", ignoreCase = true) ||
                    resolvedUrl.contains(".jpg", ignoreCase = true) ||
                    resolvedUrl.contains(".webp", ignoreCase = true)

                val ext = if (isPhoto) "jpg" else "mp4"
                val label = if (isPhoto) "Photo #$itemIndex" else if (itemIndex == 1) "HD Video" else "Video #$itemIndex"
                options.add(
                    DownloadOption(
                        id = UUID.randomUUID().toString(),
                        title = label,
                        downloadUrl = resolvedUrl,
                        isWatermarkFree = true,
                        quality = if (isPhoto) "Original" else "HD",
                        extension = ext
                    )
                )
                itemIndex++
            }
        }

        return FastDlParsedMedia(
            thumbnailUrl = thumbUrl,
            options = options
        )
    }

    fun resolveDirectUrl(url: String): String {
        if (url.isBlank()) return url
        val token = tokenParamRegex.find(url)?.groupValues?.getOrNull(1) ?: return url
        val parts = token.split(".")
        if (parts.size < 2) return url

        return runCatching {
            val base64 = parts[1].replace('-', '+').replace('_', '/')
            val padded = when (base64.length % 4) {
                2 -> "$base64=="
                3 -> "$base64="
                else -> base64
            }
            val decoded = padded.decodeBase64()?.utf8() ?: return url
            val payload = json.decodeFromString<SnapCdnTokenPayload>(decoded)
            payload.url?.takeIf { it.startsWith("http") } ?: url
        }.getOrDefault(url)
    }
}
