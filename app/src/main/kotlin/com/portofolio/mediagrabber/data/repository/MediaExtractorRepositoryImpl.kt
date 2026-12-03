package com.portofolio.mediagrabber.data.repository

import com.portofolio.mediagrabber.core.result.Resource
import com.portofolio.mediagrabber.data.remote.instagram.FastDlDataSource
import com.portofolio.mediagrabber.data.remote.tiktok.TikTokExtractor
import com.portofolio.mediagrabber.data.remote.vkr.VkrMediaExtractor
import com.portofolio.mediagrabber.domain.model.MediaItem
import com.portofolio.mediagrabber.domain.model.PlatformType
import com.portofolio.mediagrabber.domain.repository.MediaExtractorRepository
import com.portofolio.mediagrabber.domain.usecase.DetectPlatformUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaExtractorRepositoryImpl(
    private val tikTokExtractor: TikTokExtractor,
    private val fastDlDataSource: FastDlDataSource,
    private val vkrMediaExtractor: VkrMediaExtractor,
    private val detectPlatformUseCase: DetectPlatformUseCase = DetectPlatformUseCase()
) : MediaExtractorRepository {

    override suspend fun extractMedia(url: String): Resource<MediaItem> = withContext(Dispatchers.IO) {
        val platform = detectPlatformUseCase(url)
        when (platform) {
            PlatformType.TIKTOK -> extractWithFallback(
                primary = { tikTokExtractor.extract(url) },
                fallback = { vkrMediaExtractor.extract(url, PlatformType.TIKTOK) }
            )
            PlatformType.INSTAGRAM -> extractWithFallback(
                primary = { fastDlDataSource.extract(url) },
                fallback = { vkrMediaExtractor.extract(url, PlatformType.INSTAGRAM) }
            )
            PlatformType.UNKNOWN -> vkrMediaExtractor.extract(url, PlatformType.UNKNOWN)
        }
    }

    private suspend fun extractWithFallback(
        primary: suspend () -> Resource<MediaItem>,
        fallback: suspend () -> Resource<MediaItem>
    ): Resource<MediaItem> {
        val primaryResult = primary()
        if (primaryResult is Resource.Success) {
            return primaryResult
        }
        val fallbackResult = fallback()
        return if (fallbackResult is Resource.Success) fallbackResult else primaryResult
    }
}
