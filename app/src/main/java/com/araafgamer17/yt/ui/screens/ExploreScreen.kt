package com.araafgamer17.yt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.araafgamer17.yt.data.local.DownloadedVideoEntity
import com.araafgamer17.yt.data.local.SearchHistoryEntity
import com.araafgamer17.yt.data.local.WatchHistoryEntity
import com.araafgamer17.yt.data.newpipe.VideoSummary
import com.araafgamer17.yt.ui.components.VideoFeedCard
import com.araafgamer17.yt.ui.viewmodel.FeedUiState

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    feedState: FeedUiState,
    feedMode: String,
    hasPreferenceSignals: Boolean,
    hasSubscriptions: Boolean,
    searchHistory: List<SearchHistoryEntity>,
    downloadedVideos: List<DownloadedVideoEntity>,
    watchHistory: List<WatchHistoryEntity>,
    onSelectFeedMode: (String) -> Unit,
    onQuickSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenVideo: (VideoSummary) -> Unit,
    onOpenChannel: (String, String) -> Unit,
    onDownloadVideo: (VideoSummary) -> Unit,
    onAddToPlaylist: (VideoSummary) -> Unit,
    onGoToDownloads: () -> Unit,
    modifier: Modifier = Modifier
) {
    val downloadedUrls = downloadedVideos.map { it.videoUrl }.toSet()
    var firstSearchText by rememberSaveable { mutableStateOf("") }
    var searchPromptDismissed by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RectangleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = feedMode == "for_you",
                            onClick = { onSelectFeedMode("for_you") },
                            shape = RectangleShape,
                            label = {
                                Text(
                                    text = "For You",
                                    fontWeight = if (feedMode == "for_you") FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.testTag("feed_mode_for_you")
                        )
                        FilterChip(
                            selected = feedMode == "trending",
                            onClick = { onSelectFeedMode("trending") },
                            shape = RectangleShape,
                            label = {
                                Text(
                                    text = "Trending",
                                    fontWeight = if (feedMode == "trending") FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.testTag("feed_mode_trending")
                        )
                    }
                    val subtitle = when {
                        searchHistory.isNotEmpty() ->
                            "Non-live songs & videos matching your searches, titles & tags"
                        feedMode == "for_you" && hasSubscriptions ->
                            "Non-live uploads from your subscriptions + personalized picks"
                        feedMode == "for_you" && hasPreferenceSignals ->
                            "Non-live videos ranked from your watch history & playlists"
                        feedMode == "for_you" ->
                            "Search a song or video first to match titles & tags (no live)"
                        hasSubscriptions ->
                            "Non-live subscription uploads + clean Trending (no live)"
                        else ->
                            "Clean Trending videos & songs (live streams excluded)"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        }

        if (searchHistory.isEmpty() && !searchPromptDismissed) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RectangleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "What do you want to search?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { searchPromptDismissed = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss search prompt",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "Search a title or topic first for better video tag matches and personalized feed picks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = firstSearchText,
                                onValueChange = { firstSearchText = it },
                                placeholder = { Text("Search title or tag...") },
                                singleLine = true,
                                shape = RectangleShape,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        if (firstSearchText.isNotBlank()) {
                                            onQuickSearch(firstSearchText.trim())
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_ask_search_input")
                            )
                            Button(
                                onClick = {
                                    if (firstSearchText.isNotBlank()) {
                                        onQuickSearch(firstSearchText.trim())
                                    }
                                },
                                enabled = firstSearchText.isNotBlank(),
                                shape = RectangleShape,
                                modifier = Modifier.testTag("home_ask_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Search",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else if (searchHistory.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    searchHistory.take(6).forEach { entry ->
                        FilterChip(
                            selected = false,
                            onClick = { onQuickSearch(entry.query) },
                            shape = RectangleShape,
                            label = { Text(entry.query, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }
        }

        when (feedState) {
            FeedUiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (feedMode == "for_you" && hasPreferenceSignals) {
                                    "Personalizing Feed..."
                                } else {
                                    "Loading Trending..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is FeedUiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RectangleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Offline or Connection Error",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = feedState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(onClick = onRefresh, shape = RectangleShape) {
                                    Text("Retry", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(onClick = onGoToDownloads, shape = RectangleShape) {
                                    Text("Downloads (${downloadedVideos.size})", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                if (watchHistory.isNotEmpty()) {
                    item {
                        Text(
                            text = "Recent Watch History",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    items(watchHistory, key = { it.videoUrl }) { hist ->
                        val summary = VideoSummary(
                            url = hist.videoUrl,
                            title = hist.title,
                            channelName = hist.channelName,
                            channelUrl = hist.channelUrl,
                            thumbnailUrl = hist.thumbnailUrl,
                            durationSeconds = hist.durationSeconds
                        )
                        VideoFeedCard(
                            video = summary,
                            isDownloaded = downloadedUrls.contains(hist.videoUrl),
                            onClick = { onOpenVideo(summary) },
                            onChannelClick = { onOpenChannel(hist.channelName, hist.channelUrl) },
                            onDownloadClick = { onDownloadVideo(summary) },
                            onAddToPlaylistClick = { onAddToPlaylist(summary) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }

            is FeedUiState.Success -> {
                items(feedState.videos, key = { it.url }) { video ->
                    VideoFeedCard(
                        video = video,
                        isDownloaded = downloadedUrls.contains(video.url),
                        onClick = { onOpenVideo(video) },
                        onChannelClick = { onOpenChannel(video.channelName, video.channelUrl) },
                        onDownloadClick = { onDownloadVideo(video) },
                        onAddToPlaylistClick = { onAddToPlaylist(video) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                }
            }
        }
    }
}
