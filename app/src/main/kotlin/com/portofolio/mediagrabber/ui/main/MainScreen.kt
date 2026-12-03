package com.portofolio.mediagrabber.ui.main

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.portofolio.mediagrabber.R
import com.portofolio.mediagrabber.core.util.UrlExtractor
import com.portofolio.mediagrabber.domain.model.DownloadOption
import com.portofolio.mediagrabber.domain.model.DownloadStatus
import com.portofolio.mediagrabber.domain.model.DownloadTask
import com.portofolio.mediagrabber.domain.model.DownloadedMedia
import com.portofolio.mediagrabber.domain.model.MediaItem
import com.portofolio.mediagrabber.domain.model.PlatformType
import com.portofolio.mediagrabber.ui.player.ImagePreviewDialog
import com.portofolio.mediagrabber.ui.player.VideoPlayerDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = viewModel(factory = MainScreenViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                runCatching {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val clip = clipboard?.primaryClip
                    if (clip != null && clip.itemCount > 0) {
                        val text = clip.getItemAt(0).text?.toString() ?: ""
                        if (text.isNotBlank()) {
                            viewModel.onClipboardUrlDetected(text)
                        }
                    }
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
                    IconButton(onClick = { viewModel.checkForUpdate() }) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = stringResource(R.string.btn_update)
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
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
            if (uiState.selectedTab == 0) {
                DownloadTabContent(
                    uiState = uiState,
                    onUrlChange = viewModel::onUrlChanged,
                    onClearUrl = viewModel::onClearUrl,
                    onPasteUrl = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = clipboard.primaryClip
                        if (clip != null && clip.itemCount > 0) {
                            val text = clip.getItemAt(0).text?.toString() ?: ""
                            val cleanUrl = UrlExtractor.extractUrl(text)
                            viewModel.onUrlChanged(cleanUrl)
                        }
                    },
                    onFetchMedia = viewModel::fetchMedia,
                    onDownloadOptionSelected = viewModel::startDownload,
                    onCancelDownload = viewModel::cancelDownload,
                    onDismissDownload = viewModel::dismissDownloadProgress,
                    onOpenInGallery = { uriString ->
                        val isImage = uiState.currentDownload?.filename?.let(::isImageFilename) == true
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(Uri.parse(uriString), if (isImage) "image/*" else "video/*")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    }
                )
            } else {
                HistoryTabContent(
                    historyList = uiState.historyList,
                    onPlay = viewModel::playVideo,
                    onDelete = viewModel::deleteDownloadedMedia,
                    onShare = { media ->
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
                )
            }
        }
    }

    uiState.activePlayingMedia?.let { media ->
        if (isImageFilename(media.filename)) {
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
        val detectedUrl = uiState.clipboardCandidateUrl!!
        AlertDialog(
            onDismissRequest = { viewModel.onDismissClipboardDialog() },
            title = { Text(text = stringResource(R.string.dialog_clipboard_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.dialog_clipboard_message,
                        detectedUrl
                    )
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.onAcceptClipboardUrl() }) {
                    Text(text = stringResource(R.string.btn_paste_and_fetch))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onDismissClipboardDialog() }) {
                    Text(text = stringResource(R.string.btn_ignore))
                }
            }
        )
    }

    if (uiState.showUpdateDialog && uiState.updateInfo != null) {
        val info = uiState.updateInfo!!
        AlertDialog(
            onDismissRequest = {
                if (!uiState.isUpdatingApp) {
                    viewModel.dismissUpdateDialog()
                }
            },
            title = { Text(text = stringResource(R.string.dialog_update_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(
                            R.string.dialog_update_message,
                            info.latestVersionName
                        ) + if (info.releaseNotes.isNotBlank()) "\n\n${info.releaseNotes}" else ""
                    )
                    if (uiState.isUpdatingApp) {
                        Text(
                            text = stringResource(R.string.status_updating, uiState.updateProgress),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LinearProgressIndicator(
                            progress = { uiState.updateProgress / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.startAppUpdate() },
                    enabled = !uiState.isUpdatingApp
                ) {
                    Text(text = stringResource(R.string.btn_update))
                }
            },
            dismissButton = {
                if (!uiState.isUpdatingApp) {
                    TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
                        Text(text = stringResource(R.string.btn_dismiss))
                    }
                }
            }
        )
    }
}

@Composable
private fun DownloadTabContent(
    uiState: MainUiState,
    onUrlChange: (String) -> Unit,
    onClearUrl: () -> Unit,
    onPasteUrl: () -> Unit,
    onFetchMedia: () -> Unit,
    onDownloadOptionSelected: (DownloadOption) -> Unit,
    onCancelDownload: () -> Unit,
    onDismissDownload: () -> Unit,
    onOpenInGallery: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        UrlInputSection(
            url = uiState.inputUrl,
            onUrlChange = onUrlChange,
            onClear = onClearUrl,
            onPaste = onPasteUrl
        )

        PlatformBadge(platform = uiState.detectedPlatform)

        Button(
            onClick = onFetchMedia,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            enabled = uiState.inputUrl.isNotBlank() && !uiState.isLoading,
            shape = RoundedCornerShape(12.dp)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.5.dp
                )
            } else {
                Icon(imageVector = Icons.Default.Download, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_fetch),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        AnimatedVisibility(visible = uiState.errorMessage != null) {
            uiState.errorMessage?.let { errorText ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = errorText,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        AnimatedVisibility(visible = uiState.currentDownload != null) {
            uiState.currentDownload?.let { task ->
                DownloadProgressCard(
                    task = task,
                    onCancel = onCancelDownload,
                    onDismiss = onDismissDownload,
                    onOpenInGallery = {
                        task.destinationUri?.let { onOpenInGallery(it) }
                    }
                )
            }
        }

        AnimatedVisibility(visible = uiState.mediaItem != null) {
            uiState.mediaItem?.let { item ->
                MediaPreviewCard(
                    mediaItem = item,
                    onDownloadOptionSelected = onDownloadOptionSelected
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun HistoryTabContent(
    historyList: List<DownloadedMedia>,
    onPlay: (DownloadedMedia) -> Unit,
    onShare: (DownloadedMedia) -> Unit,
    onDelete: (String) -> Unit
) {
    var candidateIdToDelete by remember { mutableStateOf<String?>(null) }

    if (candidateIdToDelete != null) {
        AlertDialog(
            onDismissRequest = { candidateIdToDelete = null },
            title = { Text(text = stringResource(R.string.dialog_delete_title)) },
            text = { Text(text = stringResource(R.string.dialog_delete_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        candidateIdToDelete?.let(onDelete)
                        candidateIdToDelete = null
                    }
                ) {
                    Text(text = stringResource(R.string.btn_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { candidateIdToDelete = null }) {
                    Text(text = stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    if (historyList.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VideoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                )
                Text(
                    text = stringResource(R.string.history_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.history_empty_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(historyList, key = { it.id }) { item ->
                HistoryItemCard(
                    item = item,
                    onPlay = { onPlay(item) },
                    onShare = { onShare(item) },
                    onDelete = { candidateIdToDelete = item.id }
                )
            }
        }
    }
}

@Composable
private fun HistoryItemCard(
    item: DownloadedMedia,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                if (item.coverUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.coverUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onPlay, modifier = Modifier.size(36.dp)) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = stringResource(R.string.btn_play))
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = stringResource(R.string.btn_share))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = stringResource(R.string.btn_delete))
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadProgressCard(
    task: DownloadTask,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    onOpenInGallery: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    when (task.status) {
                        DownloadStatus.DOWNLOADING -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        DownloadStatus.COMPLETED -> Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        DownloadStatus.FAILED -> Icon(imageVector = Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        else -> Unit
                    }
                    Text(
                        text = when (task.status) {
                            DownloadStatus.DOWNLOADING -> stringResource(R.string.status_downloading, task.progressPercent)
                            DownloadStatus.COMPLETED -> stringResource(R.string.status_success)
                            DownloadStatus.FAILED -> stringResource(R.string.error_download_failed)
                            DownloadStatus.CANCELLED -> stringResource(R.string.btn_cancel)
                            DownloadStatus.IDLE -> stringResource(R.string.status_idle)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null)
                }
            }

            if (task.status == DownloadStatus.DOWNLOADING) {
                LinearProgressIndicator(
                    progress = { task.progressPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(text = stringResource(R.string.btn_cancel))
                    }
                }
            } else if (task.status == DownloadStatus.COMPLETED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onOpenInGallery,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.btn_open_gallery))
                    }
                }
            }
        }
    }
}

@Composable
private fun UrlInputSection(
    url: String,
    onUrlChange: (String) -> Unit,
    onClear: () -> Unit,
    onPaste: () -> Unit
) {
    OutlinedTextField(
        value = url,
        onValueChange = onUrlChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(text = stringResource(R.string.input_placeholder)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        trailingIcon = {
            Row {
                if (url.isNotBlank()) {
                    IconButton(onClick = onClear) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.btn_clear)
                        )
                    }
                }
                IconButton(onClick = onPaste) {
                    Icon(
                        imageVector = Icons.Default.ContentPaste,
                        contentDescription = stringResource(R.string.btn_paste)
                    )
                }
            }
        }
    )
}

@Composable
private fun PlatformBadge(platform: PlatformType) {
    val label = when (platform) {
        PlatformType.TIKTOK -> stringResource(R.string.label_platform_tiktok)
        PlatformType.INSTAGRAM -> stringResource(R.string.label_platform_instagram)
        PlatformType.UNKNOWN -> stringResource(R.string.label_platform_unknown)
    }

    FilterChip(
        selected = platform != PlatformType.UNKNOWN,
        onClick = {},
        label = { Text(text = label) }
    )
}

@Composable
private fun MediaPreviewCard(
    mediaItem: MediaItem,
    onDownloadOptionSelected: (DownloadOption) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (mediaItem.coverUrl.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    AsyncImage(
                        model = mediaItem.coverUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Text(
                text = mediaItem.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = mediaItem.author,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                mediaItem.downloadOptions.forEach { option ->
                    Button(
                        onClick = { onDownloadOptionSelected(option) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = option.title)
                    }
                }
            }
        }
    }
}

private fun isImageFilename(filename: String): Boolean {
    val lower = filename.lowercase()
    return lower.endsWith(".jpg") ||
        lower.endsWith(".jpeg") ||
        lower.endsWith(".png") ||
        lower.endsWith(".webp")
}
