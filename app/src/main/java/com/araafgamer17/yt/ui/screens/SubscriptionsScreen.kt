package com.araafgamer17.yt.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.araafgamer17.yt.R
import com.araafgamer17.yt.data.local.CachedChannelVideoEntity
import com.araafgamer17.yt.data.local.SubscriptionEntity
import com.araafgamer17.yt.data.newpipe.VideoSummary
import com.araafgamer17.yt.ui.components.IllustratedEmptyState
import com.araafgamer17.yt.ui.components.VideoFeedCard
import kotlinx.coroutines.launch

@kotlin.OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
    subscriptions: List<SubscriptionEntity>,
    cachedVideos: List<CachedChannelVideoEntity>,
    downloadedUrls: Set<String>,
    isRefreshing: Boolean,
    onRefreshFeed: () -> Unit,
    onOpenChannel: (String, String) -> Unit,
    onOpenVideo: (VideoSummary) -> Unit,
    onDownloadVideo: (VideoSummary) -> Unit,
    onAddToPlaylist: (VideoSummary) -> Unit,
    onSubscribeByUrl: (channelUrl: String, name: String, group: String) -> Unit,
    onUpdateGroup: (channelUrl: String, group: String) -> Unit,
    onToggleNotifications: (channelUrl: String, enabled: Boolean) -> Unit,
    onUnsubscribe: (SubscriptionEntity) -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onGoToSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedGroup by rememberSaveable { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }
    var managingChannel by remember { mutableStateOf<SubscriptionEntity?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonText = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray())
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                onImportJson(content)
            }
        }
    }

    val groups = remember(subscriptions) {
        listOf("All") + subscriptions.map { it.groupTag }.distinct().sorted()
    }

    val filteredSubs = remember(subscriptions, selectedGroup) {
        if (selectedGroup == "All") subscriptions else subscriptions.filter { it.groupTag == selectedGroup }
    }

    val filteredChannelUrls = remember(filteredSubs) { filteredSubs.map { it.channelUrl }.toSet() }
    val filteredVideos = remember(cachedVideos, filteredChannelUrls, selectedGroup) {
        if (selectedGroup == "All") cachedVideos else cachedVideos.filter { it.channelUrl in filteredChannelUrls }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${subscriptions.size} Channels",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("subs_add_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add channel")
                    }
                    IconButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.testTag("subs_import_button")
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = "Import JSON")
                    }
                    IconButton(
                        onClick = { exportLauncher.launch("ytplus_subscriptions.json") },
                        modifier = Modifier.testTag("subs_export_button")
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = "Export JSON")
                    }
                    IconButton(
                        onClick = onRefreshFeed,
                        modifier = Modifier.testTag("subs_refresh_button")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = "Sync feed")
                        }
                    }
                }
            }
        }

        if (subscriptions.isEmpty()) {
            item {
                IllustratedEmptyState(
                    drawableRes = R.drawable.img_empty_subscriptions,
                    title = "No Subscriptions Yet",
                    subtitle = "Subscribe offline without an account. Organize channels in groups and export/import NewPipe JSON anytime.",
                    actionLabel = "Search Channels",
                    onAction = onGoToSearch
                )
            }
        } else {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(groups) { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = { selectedGroup = group },
                            shape = RectangleShape,
                            leadingIcon = if (group != "All") {
                                { Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            label = { Text(group, maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("subs_group_chip_$group")
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredSubs, key = { it.channelUrl }) { sub ->
                        Surface(
                            modifier = Modifier
                                .width(102.dp)
                                .clickable { onOpenChannel(sub.channelName, sub.channelUrl) }
                                .testTag("subs_channel_card"),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RectangleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    modifier = Modifier.size(44.dp),
                                    shape = RectangleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (sub.avatarUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = sub.avatarUrl,
                                                contentDescription = sub.channelName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Outlined.Person, contentDescription = null)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = sub.channelName,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    onClick = { managingChannel = sub },
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RectangleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = sub.groupTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }

            if (filteredVideos.isEmpty()) {
                item {
                    Text(
                        text = "Tap the Sync icon above to fetch latest videos for this group.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(filteredVideos, key = { it.videoUrl }) { item ->
                    val summary = VideoSummary(
                        url = item.videoUrl,
                        title = item.title,
                        channelName = item.channelName,
                        channelUrl = item.channelUrl,
                        channelAvatarUrl = item.channelAvatarUrl,
                        thumbnailUrl = item.thumbnailUrl,
                        durationSeconds = item.durationSeconds,
                        viewCount = item.viewCount,
                        uploadDateText = item.uploadDateText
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

    if (showAddDialog) {
        var urlInput by remember { mutableStateOf("") }
        var nameInput by remember { mutableStateOf("") }
        var groupInput by remember { mutableStateOf("General") }
        val addSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddDialog = false },
            sheetState = addSheetState,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add Offline Subscription", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = { showAddDialog = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Channel URL or @handle") },
                    placeholder = { Text("https://www.youtube.com/@mkbhd") },
                    shape = RectangleShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Channel Label (optional)") },
                    shape = RectangleShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = groupInput,
                    onValueChange = { groupInput = it },
                    label = { Text("Group / Folder") },
                    shape = RectangleShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAddDialog = false },
                        shape = RectangleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val normalized = urlInput.trim().let { raw ->
                                when {
                                    raw.startsWith("@") -> "https://www.youtube.com/$raw"
                                    raw.startsWith("http") -> raw
                                    raw.isNotBlank() -> "https://www.youtube.com/@$raw"
                                    else -> ""
                                }
                            }
                            if (normalized.isNotBlank()) {
                                onSubscribeByUrl(
                                    normalized,
                                    nameInput.trim().ifBlank { normalized.substringAfterLast("/") },
                                    groupInput.trim().ifBlank { "General" }
                                )
                                showAddDialog = false
                            }
                        },
                        shape = RectangleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Offline")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    managingChannel?.let { sub ->
        var customGroup by remember(sub) { mutableStateOf(sub.groupTag) }
        val manageSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { managingChannel = null },
            sheetState = manageSheetState,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Manage ${sub.channelName}",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { managingChannel = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                Text("Assign Group", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("General", "Tech", "Music", "Gaming", "Education").forEach { preset ->
                        FilterChip(
                            selected = customGroup == preset,
                            onClick = { customGroup = preset },
                            shape = RectangleShape,
                            label = { Text(preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customGroup,
                    onValueChange = { customGroup = it },
                    label = { Text("Group Name") },
                    shape = RectangleShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Feed Notifications", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = sub.notificationsEnabled,
                        onCheckedChange = { onToggleNotifications(sub.channelUrl, it) }
                    )
                }
                TextButton(
                    onClick = {
                        onUnsubscribe(sub)
                        managingChannel = null
                    },
                    shape = RectangleShape
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Unsubscribe", color = MaterialTheme.colorScheme.error)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { managingChannel = null },
                        shape = RectangleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Close")
                    }
                    Button(
                        onClick = {
                            onUpdateGroup(sub.channelUrl, customGroup.trim())
                            managingChannel = null
                        },
                        shape = RectangleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
