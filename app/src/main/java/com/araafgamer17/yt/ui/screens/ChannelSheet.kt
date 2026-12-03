package com.araafgamer17.yt.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.araafgamer17.yt.data.newpipe.ChannelDetail
import com.araafgamer17.yt.data.newpipe.Formatters
import com.araafgamer17.yt.data.newpipe.VideoSummary
import com.araafgamer17.yt.ui.components.VideoFeedCard
import com.araafgamer17.yt.ui.viewmodel.ChannelSheetState

@Composable
fun ChannelSheet(
    state: ChannelSheetState,
    isSubscribed: Boolean,
    downloadedUrls: Set<String>,
    onBack: () -> Unit,
    onToggleSubscribe: (ChannelDetail) -> Unit,
    onOpenVideo: (VideoSummary) -> Unit,
    onDownloadVideo: (VideoSummary) -> Unit,
    onAddToPlaylist: (VideoSummary) -> Unit,
    onRetry: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state is ChannelSheetState.Closed) return
    BackHandler(onBack = onBack)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("channel_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                val headerName = when (state) {
                    is ChannelSheetState.Loading -> state.channelName
                    is ChannelSheetState.Ready -> state.detail.name
                    is ChannelSheetState.Error -> state.channelName
                    ChannelSheetState.Closed -> ""
                }
                Text(
                    text = headerName,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            when (state) {
                ChannelSheetState.Closed -> Unit
                is ChannelSheetState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                is ChannelSheetState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(state.message, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onRetry(state.channelName, state.channelUrl) },
                                shape = RectangleShape
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }
                is ChannelSheetState.Ready -> {
                    val detail = state.detail
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RectangleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(56.dp),
                                            shape = RectangleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (detail.avatarUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = detail.avatarUrl,
                                                        contentDescription = detail.name,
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
                                                text = detail.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (detail.subscriberCount >= 0L) {
                                                Text(
                                                    text = Formatters.formatCount(detail.subscriberCount, "subscribers"),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = { onToggleSubscribe(detail) },
                                            shape = RectangleShape,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            colors = if (isSubscribed) {
                                                ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    contentColor = MaterialTheme.colorScheme.onSurface
                                                )
                                            } else {
                                                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                            },
                                            modifier = Modifier.testTag("channel_subscribe_button")
                                        ) {
                                            if (isSubscribed) {
                                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                                            }
                                            Text(
                                                text = if (isSubscribed) " SUBSCRIBED" else "SUBSCRIBE",
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    if (detail.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = detail.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        items(detail.videos, key = { it.url }) { video ->
                            VideoFeedCard(
                                video = video,
                                isDownloaded = downloadedUrls.contains(video.url),
                                onClick = { onOpenVideo(video) },
                                onChannelClick = {},
                                onDownloadClick = { onDownloadVideo(video) },
                                onAddToPlaylistClick = { onAddToPlaylist(video) }
                            )
                        }
                    }
                }
            }
        }
    }
}
