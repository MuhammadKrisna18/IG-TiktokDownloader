package com.portofolio.mediagrabber.ui.main

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.portofolio.mediagrabber.R
import com.portofolio.mediagrabber.core.util.MediaFileHelper
import com.portofolio.mediagrabber.ui.main.components.AppUpdateDialog
import com.portofolio.mediagrabber.ui.main.components.ClipboardPromptDialog
import com.portofolio.mediagrabber.ui.main.components.DownloadTabContent
import com.portofolio.mediagrabber.ui.main.components.HistoryTabContent
import com.portofolio.mediagrabber.ui.player.ImagePreviewDialog
import com.portofolio.mediagrabber.ui.player.VideoPlayerDialog
import com.portofolio.mediagrabber.ui.updater.AppUpdateViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = viewModel(factory = MainScreenViewModel.Factory),
    updateViewModel: AppUpdateViewModel = viewModel(factory = AppUpdateViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                MediaFileHelper.readClipboardUrl(context)?.let { url ->
                    viewModel.onClipboardUrlDetected(url)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                actions = {
                    IconButton(onClick = updateViewModel::checkForUpdate) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = stringResource(R.string.btn_update)
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = uiState.selectedTab == 0,
                    onClick = { viewModel.onTabSelected(0) },
                    icon = { Icon(Icons.Default.Download, contentDescription = null) },
                    label = { Text(text = stringResource(R.string.tab_download)) }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == 1,
                    onClick = { viewModel.onTabSelected(1) },
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text(text = stringResource(R.string.tab_history)) }
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Crossfade(targetState = uiState.selectedTab, label = "tab_crossfade") { tab ->
                if (tab == 0) {
                    DownloadTabContent(
                        uiState = uiState,
                        onUrlChange = viewModel::onUrlChanged,
                        onClearUrl = viewModel::onClearUrl,
                        onPasteUrl = {
                            MediaFileHelper.readClipboardUrl(context)?.let(viewModel::onUrlChanged)
                        },
                        onFetchMedia = viewModel::fetchMedia,
                        onDownloadOptionSelected = viewModel::startDownload,
                        onCancelDownload = viewModel::cancelDownload,
                        onDismissDownload = viewModel::dismissDownloadProgress,
                        onOpenInGallery = { uriString ->
                            MediaFileHelper.openInGallery(
                                context = context,
                                uriString = uriString,
                                filename = uiState.currentDownload?.filename
                            )
                        }
                    )
                } else {
                    HistoryTabContent(
                        historyList = uiState.historyList,
                        onPlay = viewModel::playVideo,
                        onDelete = viewModel::deleteDownloadedMedia,
                        onShare = { media -> MediaFileHelper.shareMedia(context, media) }
                    )
                }
            }
        }
    }

    uiState.activePlayingMedia?.let { media ->
        if (MediaFileHelper.isImageFilename(media.filename)) {
            ImagePreviewDialog(
                contentUri = media.contentUri,
                title = media.title,
                onDismiss = viewModel::dismissPlayer
            )
        } else {
            VideoPlayerDialog(
                contentUri = media.contentUri,
                title = media.title,
                onDismiss = viewModel::dismissPlayer
            )
        }
    }

    if (uiState.showClipboardDialog && uiState.clipboardCandidateUrl != null) {
        ClipboardPromptDialog(
            detectedUrl = uiState.clipboardCandidateUrl!!,
            onConfirm = viewModel::onAcceptClipboardUrl,
            onDismiss = viewModel::onDismissClipboardDialog
        )
    }

    if (updateState.showUpdateDialog && updateState.updateInfo != null) {
        AppUpdateDialog(
            updateState = updateState,
            onStartUpdate = updateViewModel::startAppUpdate,
            onDismiss = updateViewModel::dismissUpdateDialog
        )
    }
}
