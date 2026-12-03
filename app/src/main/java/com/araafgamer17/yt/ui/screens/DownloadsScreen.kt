package com.araafgamer17.yt.ui.screens

import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.araafgamer17.yt.data.download.VideoDownloadManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.araafgamer17.yt.R
import com.araafgamer17.yt.data.local.DownloadedVideoEntity
import com.araafgamer17.yt.data.newpipe.ActiveDownload
import com.araafgamer17.yt.data.newpipe.Formatters
import com.araafgamer17.yt.ui.components.IllustratedEmptyState
import com.araafgamer17.yt.ui.components.OfflineDownloadCard

@Composable
fun DownloadsScreen(
    downloadedVideos: List<DownloadedVideoEntity>,
    activeDownloads: Map<String, ActiveDownload>,
    downloadFolderLabel: String,
    onChooseDownloadFolder: (Uri) -> Unit,
    onResetDownloadFolder: () -> Unit,
    onPlayOffline: (DownloadedVideoEntity, Boolean) -> Unit,
    onDeleteDownload: (DownloadedVideoEntity) -> Unit,
    onCancelActiveDownload: (String) -> Unit,
    onGoToExplore: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by rememberSaveable { mutableStateOf("all") }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onChooseDownloadFolder(uri)
        }
    }

    val totalBytes = remember(downloadedVideos) { downloadedVideos.sumOf { it.fileSizeBytes } }
    val filteredDownloads = remember(downloadedVideos, filter) {
        when (filter) {
            "video" -> downloadedVideos.filter { !it.isAudioOnly }
            "audio" -> downloadedVideos.filter { it.isAudioOnly }
            else -> downloadedVideos
        }
    }

    val activeSavePathLabel = remember(downloadFolderLabel) {
        VideoDownloadManager.resolveSavePathLabel(downloadFolderLabel)
    }
    val initialSafUri = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:YT+")
        } else {
            null
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RectangleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OfflinePin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${downloadedVideos.size} Downloaded",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Saved: $activeSavePathLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = Formatters.formatFileSize(totalBytes),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Text(
                        text = "Temp: 0/Android/data/com.araafgamer17.yt/files/temp",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { folderPickerLauncher.launch(initialSafUri) },
                            shape = RectangleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("downloads_pick_folder_btn")
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Choose 0/YT+ Folder", maxLines = 1, softWrap = false)
                        }
                        if (downloadFolderLabel.isNotBlank()) {
                            TextButton(
                                onClick = onResetDownloadFolder,
                                shape = RectangleShape
                            ) {
                                Text("Reset Default", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        if (activeDownloads.isNotEmpty()) {
            items(activeDownloads.values.toList(), key = { it.videoUrl }) { active ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RectangleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(active.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${active.qualityLabel} • ${active.statusText} (${Formatters.formatFileSize(active.bytesDownloaded)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onCancelActiveDownload(active.videoUrl) },
                                modifier = Modifier.testTag("cancel_download_btn")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Cancel download")
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { active.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                        )
                    }
                }
            }
        }

        if (downloadedVideos.isEmpty() && activeDownloads.isEmpty()) {
            item {
                IllustratedEmptyState(
                    drawableRes = R.drawable.img_empty_downloads,
                    title = "No Offline Downloads",
                    subtitle = "Tap Download on any video to save video or audio files into YT+/video or YT+/audio.",
                    actionLabel = "Browse Trending",
                    onAction = onGoToExplore
                )
            }
        } else if (downloadedVideos.isNotEmpty()) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "All", "video" to "Videos", "audio" to "Audio").forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            shape = RectangleShape,
                            label = { Text(label, maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("downloads_filter_$key")
                        )
                    }
                }
            }

            items(filteredDownloads, key = { it.videoUrl }) { item ->
                OfflineDownloadCard(
                    item = item,
                    onPlayVideo = { onPlayOffline(item, item.isAudioOnly) },
                    onPlayBackgroundAudio = { onPlayOffline(item, true) },
                    onDelete = { onDeleteDownload(item) }
                )
            }
        }
    }
}
