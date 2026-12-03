package com.portofolio.mediagrabber.data.remote.vkr

import com.portofolio.mediagrabber.BuildConfig
import com.portofolio.mediagrabber.core.result.Resource
import com.portofolio.mediagrabber.data.remote.api.VkrApiService
import com.portofolio.mediagrabber.domain.model.DownloadOption
import com.portofolio.mediagrabber.domain.model.MediaItem
import com.portofolio.mediagrabber.domain.model.PlatformType
import java.util.UUID

class VkrMediaExtractor(
    private val vkrApiService: VkrApiService,
    private val apiKey: String = BuildConfig.VKR_API_KEY
) {
    suspend fun extract(url: String, platform: PlatformType): Resource<MediaItem> {
        return try {
            val response = vkrApiService.extractMedia(apiKey = apiKey, url = url)
            val data = response.data
            if (!response.success || data == null) {
                return Resource.Error("Could not resolve download link")
            }

            val options = data.downloads.mapIndexedNotNull { index, item ->
                val downloadUrl = item.url
                if (downloadUrl.isNullOrBlank() || !downloadUrl.startsWith("http")) {
                    null
                } else {
                    val ext = item.ext?.takeIf { it.isNotBlank() } ?: "mp4"
                    val qualityLabel = item.quality?.takeIf { it.isNotBlank() && it != "unknown" }
                        ?: "Option #${index + 1}"
                    DownloadOption(
                        id = UUID.randomUUID().toString(),
                        title = qualityLabel,
                        downloadUrl = downloadUrl,
                        isWatermarkFree = true,
                        quality = qualityLabel,
                        extension = ext
                    )
                }
            }.distinctBy { it.downloadUrl }

            if (options.isEmpty()) {
                return Resource.Error("Could not resolve download link")
            }

            Resource.Success(
                MediaItem(
                    id = UUID.randomUUID().toString(),
                    originalUrl = url,
                    title = data.title?.ifBlank { "Social Media Video" } ?: "Social Media Video",
                    author = if (platform == PlatformType.INSTAGRAM) "Instagram" else "User",
                    coverUrl = data.thumbnail ?: "",
                    durationSeconds = 0L,
                    platform = platform,
                    downloadOptions = options
                )
            )
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to extract media", e)
        }
    }
}
