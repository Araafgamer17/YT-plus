package com.araafgamer17.yt.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.araafgamer17.yt.data.local.PlaylistEntity
import com.araafgamer17.yt.data.local.PlaylistItemEntity
import com.araafgamer17.yt.data.newpipe.VideoSummary
import com.araafgamer17.yt.ui.components.VideoFeedCard
import kotlinx.coroutines.launch

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistEntity>,
    allPlaylistItems: List<PlaylistItemEntity>,
    downloadedUrls: Set<String>,
    isImporting: Boolean,
    allowBackHandling: Boolean = true,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onPlayPlaylist: (List<PlaylistItemEntity>, Int, String) -> Unit,
    onRemoveVideoFromPlaylist: (Long, String) -> Unit,
    onOpenChannel: (String, String) -> Unit,
    onDownloadVideo: (VideoSummary) -> Unit,
    onExportJson: suspend (Long?) -> String,
    onImportInput: (rawInput: String, customName: String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var outputPreviewText by remember { mutableStateOf<String?>(null) }
    var pendingExportPlaylistId by remember { mutableStateOf<Long?>(null) }

    val selectedPlaylist = remember(playlists, selectedPlaylistId) {
        playlists.firstOrNull { it.id == selectedPlaylistId }
    }

    if (selectedPlaylist != null &&
        allowBackHandling &&
        !showCreateDialog &&
        !showImportDialog &&
        outputPreviewText == null
    ) {
        BackHandler { selectedPlaylistId = null }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val targetId = pendingExportPlaylistId
            scope.launch {
                val jsonText = onExportJson(targetId)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray())
                }
                onShowMessage("Exported playlist JSON file.")
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                onImportInput(content, "")
                showImportDialog = false
            } else {
                onShowMessage("Selected file is empty.")
            }
        }
    }

    val itemsByPlaylist = remember(allPlaylistItems) {
        allPlaylistItems.groupBy { it.playlistId }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (selectedPlaylist != null) {
            val items = itemsByPlaylist[selectedPlaylist.id].orEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { selectedPlaylistId = null },
                    modifier = Modifier.testTag("playlist_detail_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to playlists")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedPlaylist.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${items.size} video(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            pendingExportPlaylistId = selectedPlaylist.id
                            outputPreviewText = onExportJson(selectedPlaylist.id)
                        }
                    },
                    modifier = Modifier.testTag("playlist_single_output_btn")
                ) {
                    Icon(Icons.Filled.Code, contentDescription = "View playlist output JSON")
                }
                IconButton(
                    onClick = {
                        pendingExportPlaylistId = selectedPlaylist.id
                        val safeName = selectedPlaylist.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "playlist" }
                        exportFileLauncher.launch("${safeName}_playlist.json")
                    },
                    modifier = Modifier.testTag("playlist_single_export_btn")
                ) {
                    Icon(Icons.Filled.FileUpload, contentDescription = "Export playlist JSON")
                }
                IconButton(
                    onClick = {
                        val toDelete = selectedPlaylist.id
                        selectedPlaylistId = null
                        onDeletePlaylist(toDelete)
                    },
                    modifier = Modifier.testTag("playlist_single_delete_btn")
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete playlist",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No videos in this playlist yet. Add videos from any feed or player.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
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
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onPlayPlaylist(items, 0, selectedPlaylist.name) },
                                shape = RectangleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("playlist_play_all_btn")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play All", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        pendingExportPlaylistId = selectedPlaylist.id
                                        outputPreviewText = onExportJson(selectedPlaylist.id)
                                    }
                                },
                                shape = RectangleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Output / Export", maxLines = 1, softWrap = false)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    itemsIndexed(items, key = { _, it -> "${it.playlistId}_${it.videoUrl}" }) { index, item ->
                        val summary = VideoSummary(
                            url = item.videoUrl,
                            title = item.title,
                            channelName = item.channelName,
                            channelUrl = item.channelUrl,
                            thumbnailUrl = item.thumbnailUrl,
                            durationSeconds = item.durationSeconds,
                            viewCount = item.viewCount,
                            uploadDateText = item.uploadDateText
                        )
                        Column(modifier = Modifier.fillMaxWidth()) {
                            VideoFeedCard(
                                video = summary,
                                isDownloaded = downloadedUrls.contains(item.videoUrl),
                                onClick = { onPlayPlaylist(items, index, selectedPlaylist.name) },
                                onChannelClick = { onOpenChannel(item.channelName, item.channelUrl) },
                                onDownloadClick = { onDownloadVideo(summary) }
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { onRemoveVideoFromPlaylist(selectedPlaylist.id, item.videoUrl) },
                                    shape = RectangleShape
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Remove",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${playlists.size} Playlists",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isImporting) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(18.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("playlists_new_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "New playlist")
                    }
                    IconButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.testTag("playlists_import_btn")
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = "Import playlist")
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                pendingExportPlaylistId = null
                                outputPreviewText = onExportJson(null)
                            }
                        },
                        modifier = Modifier.testTag("playlists_output_btn")
                    ) {
                        Icon(Icons.Filled.Code, contentDescription = "Playlist output")
                    }
                    IconButton(
                        onClick = {
                            pendingExportPlaylistId = null
                            exportFileLauncher.launch("ytplus_playlists.json")
                        },
                        modifier = Modifier.testTag("playlists_export_btn")
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = "Export all playlists")
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (playlists.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No Playlists Yet",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Create local playlists, add videos from anywhere, or import/export playlists as JSON or YouTube playlist URLs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showCreateDialog = true },
                            shape = RectangleShape,
                            modifier = Modifier.testTag("playlists_empty_create")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Playlist", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            shape = RectangleShape,
                            modifier = Modifier.testTag("playlists_empty_import")
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import Playlist", maxLines = 1, softWrap = false)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        val items = itemsByPlaylist[pl.id].orEmpty()
                        val thumb = pl.thumbnailUrl.ifBlank { items.firstOrNull()?.thumbnailUrl.orEmpty() }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPlaylistId = pl.id }
                                .testTag("playlist_card"),
                            color = MaterialTheme.colorScheme.surface,
                            shape = RectangleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.32f)
                                        .widthIn(min = 96.dp, max = 148.dp)
                                        .aspectRatio(16f / 9f)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (thumb.isNotBlank()) {
                                        AsyncImage(
                                            model = thumb,
                                            contentDescription = pl.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pl.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${items.size} video(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (items.isNotEmpty()) {
                                        IconButton(onClick = { onPlayPlaylist(items, 0, pl.name) }) {
                                            Icon(
                                                Icons.Filled.PlayArrow,
                                                contentDescription = "Play playlist",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                pendingExportPlaylistId = pl.id
                                                outputPreviewText = onExportJson(pl.id)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Code, contentDescription = "Output JSON")
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }
        }
    }

    if (showCreateDialog) {
        var nameInput by remember { mutableStateOf("") }
        val createSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCreateDialog = false },
            sheetState = createSheetState,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Create New Playlist", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = { showCreateDialog = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Playlist Name") },
                    placeholder = { Text("Watch Later, Music, Tech...") },
                    shape = RectangleShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showCreateDialog = false },
                        shape = RectangleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            if (nameInput.isNotBlank()) {
                                onCreatePlaylist(nameInput)
                                showCreateDialog = false
                            }
                        },
                        shape = RectangleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Create", maxLines = 1, softWrap = false)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showImportDialog) {
        var rawInput by remember { mutableStateOf("") }
        var customName by remember { mutableStateOf("") }
        val importSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showImportDialog = false },
            sheetState = importSheetState,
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Import Playlist", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = { showImportDialog = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                OutlinedButton(
                    onClick = { importFileLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                    shape = RectangleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick .JSON File from Device", maxLines = 1, softWrap = false)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Or paste Playlist JSON, YouTube Playlist URL, or video URLs:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Playlist Name (optional)") },
                    shape = RectangleShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rawInput,
                    onValueChange = { rawInput = it },
                    label = { Text("JSON Output or Playlist URL") },
                    placeholder = { Text("https://www.youtube.com/playlist?list=... or {\"playlists\":...}") },
                    shape = RectangleShape,
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showImportDialog = false },
                        shape = RectangleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            if (rawInput.isNotBlank()) {
                                onImportInput(rawInput, customName)
                                showImportDialog = false
                            }
                        },
                        shape = RectangleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Import", maxLines = 1, softWrap = false)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    outputPreviewText?.let { jsonText ->
        val exportSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { outputPreviewText = null },
            sheetState = exportSheetState,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Playlist Output / Export", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = { outputPreviewText = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RectangleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 260.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                text = jsonText,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("YT+ Playlist Output", jsonText))
                            onShowMessage("Copied playlist JSON output.")
                        },
                        shape = RectangleShape
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Output", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, jsonText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Playlist Output"))
                        },
                        shape = RectangleShape
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            val fileName = if (pendingExportPlaylistId != null) {
                                "ytplus_playlist.json"
                            } else {
                                "ytplus_playlists.json"
                            }
                            exportFileLauncher.launch(fileName)
                        },
                        shape = RectangleShape
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save .json", maxLines = 1, softWrap = false)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    video: VideoSummary,
    playlists: List<PlaylistEntity>,
    onAddToExisting: (Long) -> Unit,
    onCreateAndAdd: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newPlaylistName by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Add to Playlist",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }
            Text(
                text = video.title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (playlists.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        Surface(
                            onClick = {
                                onAddToExisting(pl.id)
                                onDismiss()
                            },
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RectangleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            OutlinedTextField(
                value = newPlaylistName,
                onValueChange = { newPlaylistName = it },
                label = { Text("Or Create New Playlist") },
                placeholder = { Text("New playlist name") },
                shape = RectangleShape,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RectangleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Close", maxLines = 1, softWrap = false)
                }
                if (newPlaylistName.isNotBlank()) {
                    Button(
                        onClick = {
                            onCreateAndAdd(newPlaylistName)
                            onDismiss()
                        },
                        shape = RectangleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Create & Add", maxLines = 1, softWrap = false)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
