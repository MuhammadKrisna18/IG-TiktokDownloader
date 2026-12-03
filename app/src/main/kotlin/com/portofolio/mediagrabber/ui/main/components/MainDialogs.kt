package com.portofolio.mediagrabber.ui.main.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.portofolio.mediagrabber.R
import com.portofolio.mediagrabber.ui.updater.AppUpdateUiState

@Composable
fun ClipboardPromptDialog(
    detectedUrl: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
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
            Button(onClick = onConfirm) {
                Text(text = stringResource(R.string.btn_paste_and_fetch))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.btn_ignore))
            }
        }
    )
}

@Composable
fun AppUpdateDialog(
    updateState: AppUpdateUiState,
    onStartUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    val info = updateState.updateInfo ?: return
    AlertDialog(
        onDismissRequest = {
            if (!updateState.isUpdatingApp) {
                onDismiss()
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
                if (updateState.isUpdatingApp) {
                    Text(
                        text = stringResource(R.string.status_updating, updateState.updateProgress),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { updateState.updateProgress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onStartUpdate,
                enabled = !updateState.isUpdatingApp
            ) {
                Text(text = stringResource(R.string.btn_update))
            }
        },
        dismissButton = {
            if (!updateState.isUpdatingApp) {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.btn_dismiss))
                }
            }
        }
    )
}

@Composable
fun DeleteConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.dialog_delete_title)) },
        text = { Text(text = stringResource(R.string.dialog_delete_message)) },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(text = stringResource(R.string.btn_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.btn_cancel))
            }
        }
    )
}
