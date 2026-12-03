package com.portofolio.mediagrabber.di

import android.content.Context
import com.portofolio.mediagrabber.core.notification.DownloadNotificationHelper
import com.portofolio.mediagrabber.core.updater.AppUpdateManager
import com.portofolio.mediagrabber.data.remote.NetworkModule
import com.portofolio.mediagrabber.data.remote.tiktok.TikTokExtractor
import com.portofolio.mediagrabber.data.remote.vkr.VkrMediaExtractor
import com.portofolio.mediagrabber.data.repository.AppUpdateRepositoryImpl
import com.portofolio.mediagrabber.data.repository.DownloadHistoryRepositoryImpl
import com.portofolio.mediagrabber.data.repository.MediaDownloaderRepositoryImpl
import com.portofolio.mediagrabber.data.repository.MediaExtractorRepositoryImpl
import com.portofolio.mediagrabber.data.storage.MediaStoreHelper
import com.portofolio.mediagrabber.domain.usecase.CheckAppUpdateUseCase
import com.portofolio.mediagrabber.domain.usecase.DeleteDownloadHistoryUseCase
import com.portofolio.mediagrabber.domain.usecase.DetectPlatformUseCase
import com.portofolio.mediagrabber.domain.usecase.DownloadMediaUseCase
import com.portofolio.mediagrabber.domain.usecase.ExtractMediaUseCase
import com.portofolio.mediagrabber.domain.usecase.GetDownloadHistoryUseCase
import com.portofolio.mediagrabber.domain.usecase.SaveDownloadHistoryUseCase

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val detectPlatformUseCase by lazy { DetectPlatformUseCase() }

    private val tikTokExtractor by lazy {
        TikTokExtractor(tikWmApiService = NetworkModule.tikWmApiService)
    }

    private val vkrMediaExtractor by lazy {
        VkrMediaExtractor(vkrApiService = NetworkModule.vkrApiService)
    }

    private val mediaExtractorRepository by lazy {
        MediaExtractorRepositoryImpl(
            tikTokExtractor = tikTokExtractor,
            fastDlDataSource = NetworkModule.fastDlDataSource,
            vkrMediaExtractor = vkrMediaExtractor,
            detectPlatformUseCase = detectPlatformUseCase
        )
    }

    private val mediaDownloaderRepository by lazy {
        MediaDownloaderRepositoryImpl(
            okHttpClient = NetworkModule.okHttpClient,
            mediaStoreHelper = MediaStoreHelper(appContext),
            notificationHelper = DownloadNotificationHelper(appContext)
        )
    }

    private val downloadHistoryRepository by lazy {
        DownloadHistoryRepositoryImpl.getInstance(appContext)
    }

    private val appUpdateRepository by lazy {
        AppUpdateRepositoryImpl(apiService = NetworkModule.githubReleaseApiService)
    }

    val extractMediaUseCase by lazy { ExtractMediaUseCase(mediaExtractorRepository) }
    val platformUseCase by lazy { detectPlatformUseCase }
    val checkAppUpdateUseCase by lazy { CheckAppUpdateUseCase(appUpdateRepository) }
    val downloadMediaUseCase by lazy { DownloadMediaUseCase(mediaDownloaderRepository) }
    val getDownloadHistoryUseCase by lazy { GetDownloadHistoryUseCase(downloadHistoryRepository) }
    val saveDownloadHistoryUseCase by lazy { SaveDownloadHistoryUseCase(downloadHistoryRepository) }
    val deleteDownloadHistoryUseCase by lazy { DeleteDownloadHistoryUseCase(downloadHistoryRepository) }
    val appUpdateManager by lazy { AppUpdateManager(appContext, NetworkModule.okHttpClient) }
}
