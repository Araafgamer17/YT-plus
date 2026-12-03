package com.araafgamer17.yt.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.araafgamer17.yt.data.local.WatchHistoryEntity
import com.araafgamer17.yt.data.newpipe.VideoSummary
import com.araafgamer17.yt.ui.components.VideoFeedCard

@Composable
fun HistoryScreen(
    watchHistory: List<WatchHistoryEntity>,
    downloadedUrls: Set<String>,
    onOpenVideo: (VideoSummary) -> Unit,
    onOpenChannel: (String, String) -> Unit,
    onDownloadVideo: (VideoSummary) -> Unit,
    onAddToPlaylist: (VideoSummary) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Watch History (${watchHistory.size})",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (watchHistory.isNotEmpty()) {
                TextButton(onClick = onClearHistory, shape = RectangleShape) {
                    Text("Clear All", maxLines = 1, softWrap = false)
                }
            }
        }

        if (watchHistory.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No watch history yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                items(watchHistory, key = { it.videoUrl }) { item ->
                    val summary = VideoSummary(
                        url = item.videoUrl,
                        title = item.title,
                        channelName = item.channelName,
                        channelUrl = item.channelUrl,
                        thumbnailUrl = item.thumbnailUrl,
                        durationSeconds = item.durationSeconds
                    )
                    VideoFeedCard(
                        video = summary,
                        isDownloaded = downloadedUrls.contains(item.videoUrl),
                        onClick = { onOpenVideo(summary) },
                        onChannelClick = { onOpenChannel(item.channelName, item.channelUrl) },
                        onDownloadClick = { onDownloadVideo(summary) },
                        onAddToPlaylistClick = { onAddToPlaylist(summary) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                }
            }
        }
    }
}
