package com.portofolio.mediagrabber.data.remote.tiktok

import com.portofolio.mediagrabber.BuildConfig
import com.portofolio.mediagrabber.core.result.Resource
import com.portofolio.mediagrabber.data.remote.api.TikWmApiService
import com.portofolio.mediagrabber.data.remote.dto.TikWmDataDto
import com.portofolio.mediagrabber.domain.model.DownloadOption
import com.portofolio.mediagrabber.domain.model.MediaItem
import com.portofolio.mediagrabber.domain.model.PlatformType
import java.util.UUID

class TikTokExtractor(
    private val tikWmApiService: TikWmApiService,
    private val baseUrl: String = BuildConfig.TIKWM_API_BASE_URL.trimEnd('/')
) {
    suspend fun extract(url: String): Resource<MediaItem> {
        return try {
            val response = tikWmApiService.extractMedia(url)
            val data = response.data
            if (response.code != 0 || data == null) {
                return Resource.Error(response.msg ?: "TikWm extraction failed")
            }

            val options = buildOptions(data)
            if (options.isEmpty()) {
                return Resource.Error("No downloadable TikTok media found")
            }

            Resource.Success(
                MediaItem(
                    id = data.id ?: UUID.randomUUID().toString(),
                    originalUrl = url,
                    title = data.title?.ifBlank { "TikTok Video" } ?: "TikTok Video",
                    author = data.author?.nickname ?: data.author?.uniqueId ?: "TikTok User",
                    coverUrl = normalizeUrl(data.cover),
                    durationSeconds = data.duration ?: 0L,
                    platform = PlatformType.TIKTOK,
                    downloadOptions = options
                )
            )
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "TikTok extraction failed", e)
        }
    }

    private fun buildOptions(data: TikWmDataDto): List<DownloadOption> {
        val images = data.images.orEmpty()
        if (images.isNotEmpty()) {
            return images.mapIndexedNotNull { index, rawUrl ->
                rawUrl.takeIf { it.isNotBlank() }?.let {
                    DownloadOption(
                        id = UUID.randomUUID().toString(),
                        title = "Photo #${index + 1}",
                        downloadUrl = normalizeUrl(it),
                        isWatermarkFree = true,
                        quality = "Original",
                        extension = "jpg"
                    )
                }
            }
        }

        val options = mutableListOf<DownloadOption>()
        val primaryUrl = data.hdplay ?: data.play
        if (!primaryUrl.isNullOrBlank()) {
            options.add(
                DownloadOption(
                    id = UUID.randomUUID().toString(),
                    title = "HD (No Watermark)",
                    downloadUrl = normalizeUrl(primaryUrl),
                    isWatermarkFree = true,
                    quality = "1080p",
                    extension = "mp4"
                )
            )
        }
        if (!data.play.isNullOrBlank() && data.play != data.hdplay) {
            options.add(
                DownloadOption(
                    id = UUID.randomUUID().toString(),
                    title = "SD (No Watermark)",
                    downloadUrl = normalizeUrl(data.play),
                    isWatermarkFree = true,
                    quality = "720p",
                    extension = "mp4"
                )
            )
        }
        if (!data.wmplay.isNullOrBlank()) {
            options.add(
                DownloadOption(
                    id = UUID.randomUUID().toString(),
                    title = "With Watermark",
                    downloadUrl = normalizeUrl(data.wmplay),
                    isWatermarkFree = false,
                    quality = "Standard",
                    extension = "mp4"
                )
            )
        }
        return options
    }

    private fun normalizeUrl(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return if (raw.startsWith("http")) raw else "$baseUrl$raw"
    }
}
