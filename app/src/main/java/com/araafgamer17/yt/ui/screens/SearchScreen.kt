package com.araafgamer17.yt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.araafgamer17.yt.data.local.SearchHistoryEntity
import com.araafgamer17.yt.data.newpipe.ChannelSummary
import com.araafgamer17.yt.data.newpipe.Formatters
import com.araafgamer17.yt.data.newpipe.VideoSummary
import com.araafgamer17.yt.ui.components.VideoFeedCard
import com.araafgamer17.yt.ui.viewmodel.SearchUiState

@Composable
fun SearchScreen(
    query: String,
    searchState: SearchUiState,
    suggestions: List<String>,
    searchHistory: List<SearchHistoryEntity>,
    subscribedUrls: Set<String>,
    downloadedUrls: Set<String>,
    onPickSuggestion: (String, String) -> Unit,
    onSearchFilterChange: (String) -> Unit,
    onDeleteHistoryItem: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onOpenVideo: (VideoSummary) -> Unit,
    onOpenChannel: (String, String) -> Unit,
    onDownloadVideo: (VideoSummary) -> Unit,
    onAddToPlaylist: (VideoSummary) -> Unit,
    onToggleSubscribeChannel: (ChannelSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by rememberSaveable { mutableStateOf("all") }
    val trimmedQuery = query.trim()
    val matchingHistory = if (trimmedQuery.isNotEmpty() && suggestions.isNotEmpty()) {
        searchHistory
            .filter {
                it.query.contains(trimmedQuery, ignoreCase = true) &&
                    !it.query.equals(trimmedQuery, ignoreCase = true)
            }
            .take(3)
    } else if (trimmedQuery.isNotEmpty() && searchState !is SearchUiState.Success && searchState !is SearchUiState.Loading) {
        searchHistory
            .filter { it.query.contains(trimmedQuery, ignoreCase = true) }
            .take(4)
    } else {
        emptyList()
    }
    val historySet = matchingHistory.map { it.query.lowercase() }.toSet()
    val filteredSuggestions = suggestions.filterNot { historySet.contains(it.lowercase()) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("all" to "All", "videos" to "Videos", "channels" to "Channels").forEach { (key, label) ->
                FilterChip(
                    selected = activeFilter == key,
                    onClick = {
                        activeFilter = key
                        onSearchFilterChange(key)
                    },
                    shape = RectangleShape,
                    label = { Text(label, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("search_filter_$key")
                )
            }
        }

        if (matchingHistory.isNotEmpty() || filteredSuggestions.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RectangleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    matchingHistory.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPickSuggestion(entry.query, activeFilter) }
                                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = entry.query,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteHistoryItem(entry.query) }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove search history item",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                    filteredSuggestions.forEach { suggestion ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPickSuggestion(suggestion, activeFilter) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }

        when (searchState) {
            SearchUiState.Idle -> {
                if (searchHistory.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Type a title or topic above to search via NewPipe",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Recent Searches",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = onClearSearchHistory,
                                    shape = RectangleShape,
                                    modifier = Modifier.testTag("clear_search_history_btn")
                                ) {
                                    Text("Clear All", maxLines = 1, softWrap = false)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                        items(searchHistory, key = { it.query }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPickSuggestion(entry.query, activeFilter) }
                                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                    .testTag("search_history_item"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = entry.query,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteHistoryItem(entry.query) },
                                    modifier = Modifier.testTag("delete_search_history_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove from search history",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                    }
                }
            }

            SearchUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is SearchUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Text(searchState.message, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onPickSuggestion(query, activeFilter) },
                            shape = RectangleShape
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }

            is SearchUiState.Success -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    if (searchState.channels.isNotEmpty()) {
                        items(searchState.channels, key = { it.url }) { ch ->
                            val isSub = subscribedUrls.contains(ch.url)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenChannel(ch.name, ch.url) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(44.dp),
                                    shape = RectangleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (ch.avatarUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = ch.avatarUrl,
                                                contentDescription = ch.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Outlined.Person, contentDescription = null)
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ch.subscriberCount >= 0L) {
                                        Text(
                                            text = Formatters.formatCount(ch.subscriberCount, "subscribers"),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onToggleSubscribeChannel(ch) },
                                    shape = RectangleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    colors = if (isSub) {
                                        ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    } else {
                                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    },
                                    modifier = Modifier.testTag("search_subscribe_btn")
                                ) {
                                    if (isSub) {
                                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        text = if (isSub) " Subscribed" else "Subscribe",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                    }

                    items(searchState.videos, key = { it.url }) { video ->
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
}
