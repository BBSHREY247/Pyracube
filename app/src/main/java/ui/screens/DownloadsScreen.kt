package com.pyracube.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pyracube.music.data.DownloadTaskEntity
import com.pyracube.music.data.DownloadRepository
import com.pyracube.music.ui.theme.PyracubeAccent
import com.pyracube.music.ui.theme.PyracubeBackground
import com.pyracube.music.ui.theme.PyracubeDivider
import com.pyracube.music.ui.theme.PyracubeError
import com.pyracube.music.ui.theme.PyracubeSurface
import com.pyracube.music.ui.theme.PyracubeSurfaceInput
import com.pyracube.music.ui.theme.PyracubeSurfaceVariant
import com.pyracube.music.ui.theme.PyracubeTextMuted
import com.pyracube.music.ui.theme.PyracubeTextPrimary
import com.pyracube.music.ui.theme.PyracubeTextSecondary
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

import com.pyracube.music.data.PlaylistResult

@Composable
fun DownloadsScreen(
    downloads: List<DownloadTaskEntity>,
    downloadRepository: DownloadRepository,
    modifier: Modifier = Modifier
) {
    var url by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isFeedbackError by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(PyracubeBackground)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        item {
            Text(
                text = "Downloads",
                color = PyracubeTextPrimary,
                style = MaterialTheme.typography.headlineLarge
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Download music from URLs or YouTube playlists",
                color = PyracubeTextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        item {
            OutlinedTextField(
                value = url,
                onValueChange = {
                    url = it
                    feedbackMessage = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                label = {
                    Text("Media URL", color = PyracubeTextMuted)
                },
                placeholder = {
                    Text("Paste a URL here", color = PyracubeTextMuted)
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = null,
                        tint = PyracubeTextMuted
                    )
                },
                trailingIcon = {
                    if (url.isNotEmpty()) {
                        IconButton(onClick = { url = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = PyracubeTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = PyracubeSurfaceVariant,
                    focusedBorderColor = PyracubeAccent,
                    unfocusedContainerColor = PyracubeSurfaceInput,
                    focusedContainerColor = PyracubeSurfaceInput,
                    cursorColor = PyracubeAccent,
                    focusedTextColor = PyracubeTextPrimary,
                    unfocusedTextColor = PyracubeTextPrimary
                )
            )
        }

        item {
            Button(
                onClick = {
                    val trimmedUrl = url.trim()

                    if (trimmedUrl.isBlank()) {
                        feedbackMessage = "Please enter a URL."
                        isFeedbackError = true
                        return@Button
                    }

                    isLoading = true
                    feedbackMessage = null

                    scope.launch {
                        try {
                            if (downloadRepository.isPlaylist(trimmedUrl)) {
                                when (val result = downloadRepository.addPlaylistToQueue(trimmedUrl)) {
                                    is PlaylistResult.Success -> {
                                        val parts = mutableListOf<String>()
                                        parts.add("Added ${result.tasksCreated} song(s) to queue")
                                        if (result.duplicatesSkipped > 0) {
                                            parts.add("${result.duplicatesSkipped} duplicate(s) skipped")
                                        }
                                        if (result.unavailableSkipped > 0) {
                                            parts.add("${result.unavailableSkipped} unavailable skipped")
                                        }
                                        feedbackMessage = parts.joinToString(", ")
                                        isFeedbackError = false
                                        url = ""
                                    }
                                    is PlaylistResult.Error -> {
                                        feedbackMessage = "Playlist error: ${result.message}"
                                        isFeedbackError = true
                                    }
                                }
                            } else {
                                val taskId = downloadRepository.addDownload(
                                    sourceUrl = trimmedUrl,
                                    title = "Pending metadata",
                                    artist = "Unknown Artist",
                                    fileName = "pending_download"
                                )

                                downloadRepository.startDownload(taskId)

                                feedbackMessage = "Added song to queue"
                                isFeedbackError = false
                                url = ""
                            }
                        } catch (e: Exception) {
                            feedbackMessage = "Error: ${e.message}"
                            isFeedbackError = true
                        } finally {
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PyracubeAccent,
                    contentColor = PyracubeBackground
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = PyracubeBackground
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    if (isLoading) "Processing..." else "Add to Queue",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        feedbackMessage?.let { msg ->
            item {
                Text(
                    text = msg,
                    color = if (isFeedbackError) PyracubeError else PyracubeAccent,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Download Queue",
                color = PyracubeTextPrimary,
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        if (downloads.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(PyracubeSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = PyracubeTextMuted,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "No downloads yet",
                        color = PyracubeTextPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Paste a URL above to start downloading",
                        color = PyracubeTextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(
                items = downloads,
                key = { it.id }
            ) { download ->
                DownloadCard(
                    download = download,
                    onCancel = { id ->
                        scope.launch {
                            downloadRepository.cancel(id)
                        }
                    },
                    onRetry = { id ->
                        scope.launch {
                            downloadRepository.retry(id)
                        }
                    },
                    onDelete = { id ->
                        scope.launch {
                            downloadRepository.delete(id)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DownloadCard(
    download: DownloadTaskEntity,
    onCancel: (Long) -> Unit,
    onRetry: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PyracubeSurface)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = download.title,
                    color = PyracubeTextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = download.artist,
                    color = PyracubeTextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1
                )
            }

            DownloadStatusBadge(status = download.status)
        }

        Text(
            text = download.sourceUrl,
            color = PyracubeTextMuted,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            modifier = Modifier.padding(top = 8.dp)
        )

        if (download.status == DownloadTaskEntity.STATUS_DOWNLOADING) {
            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { download.progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50)),
                color = PyracubeAccent,
                trackColor = PyracubeSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${download.progress}%",
                color = PyracubeTextSecondary,
                style = MaterialTheme.typography.labelSmall
            )
        }

        if (!download.errorMessage.isNullOrBlank() && download.status == DownloadTaskEntity.STATUS_FAILED) {
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Error,
                    contentDescription = null,
                    tint = PyracubeError,
                    modifier = Modifier.size(14.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = download.errorMessage,
                    color = PyracubeError,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (download.status) {
                DownloadTaskEntity.STATUS_DOWNLOADING,
                DownloadTaskEntity.STATUS_PENDING -> {
                    OutlinedButton(
                        onClick = { onCancel(download.id) },
                        shape = RoundedCornerShape(10.dp),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true)
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }
                }

                DownloadTaskEntity.STATUS_FAILED,
                DownloadTaskEntity.STATUS_CANCELLED -> {
                    OutlinedButton(
                        onClick = { onDelete(download.id) },
                        shape = RoundedCornerShape(10.dp),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Remove", style = MaterialTheme.typography.labelMedium)
                    }

                    Button(
                        onClick = { onRetry(download.id) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PyracubeAccent,
                            contentColor = PyracubeBackground
                        )
                    ) {
                        Text("Restart", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadStatusBadge(status: String) {
    val (backgroundColor, textColor, label) = when (status) {
        DownloadTaskEntity.STATUS_PENDING -> Triple(
            PyracubeSurfaceVariant,
            PyracubeTextSecondary,
            "Pending"
        )
        DownloadTaskEntity.STATUS_DOWNLOADING -> Triple(
            PyracubeAccent.copy(alpha = 0.15f),
            PyracubeAccent,
            "Downloading"
        )
        DownloadTaskEntity.STATUS_COMPLETED -> Triple(
            PyracubeAccent.copy(alpha = 0.15f),
            PyracubeAccent,
            "Done"
        )
        DownloadTaskEntity.STATUS_FAILED -> Triple(
            PyracubeError.copy(alpha = 0.15f),
            PyracubeError,
            "Failed"
        )
        DownloadTaskEntity.STATUS_CANCELLED -> Triple(
            PyracubeSurfaceVariant,
            PyracubeTextMuted,
            "Cancelled"
        )
        else -> Triple(PyracubeSurfaceVariant, PyracubeTextSecondary, status)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
