package com.araafgamer17.yt.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.os.Build
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toRect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.araafgamer17.yt.R
import com.araafgamer17.yt.data.newpipe.ActiveDownload
import com.araafgamer17.yt.data.newpipe.Formatters
import com.araafgamer17.yt.data.newpipe.StreamDetail
import com.araafgamer17.yt.data.newpipe.StreamFormatOption
import com.araafgamer17.yt.data.newpipe.SubtitleTrackOption
import com.araafgamer17.yt.data.newpipe.VideoSummary
import com.araafgamer17.yt.playback.PipUtils
import com.araafgamer17.yt.playback.PlaybackUiState
import com.araafgamer17.yt.ui.components.VideoFeedCard
import com.araafgamer17.yt.ui.viewmodel.PlayerSheetState
import kotlinx.coroutines.delay

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun PlayerSheet(
    sheetState: PlayerSheetState,
    playbackState: PlaybackUiState,
    player: Player?,
    isSubscribed: Boolean,
    isLiked: Boolean = false,
    isAlreadyDownloaded: Boolean,
    activeDownload: ActiveDownload?,
    downloadedUrls: Set<String>,
    isInPipMode: Boolean = false,
    shouldAutoEnterPip: Boolean = false,
    onMinimize: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSelectSubtitle: (String?) -> Unit,
    onActivateBackgroundPlay: () -> Unit,
    onToggleAudioOnly: () -> Unit,
    onSelectFormat: (StreamFormatOption) -> Unit,
    onStartDownload: (StreamDetail, StreamFormatOption, String?) -> Unit,
    onCancelDownload: (String) -> Unit,
    onToggleSubscribe: (StreamDetail) -> Unit,
    onToggleLike: (StreamDetail) -> Unit = {},
    onAddToPlaylist: (VideoSummary) -> Unit,
    onOpenChannel: (String, String) -> Unit,
    onOpenRelatedVideo: (VideoSummary) -> Unit,
    onSelectPlaylistTrack: (Int) -> Unit,
    onRetry: (VideoSummary) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    var isFullscreen by remember { mutableStateOf(false) }
    var isZoomFill by remember { mutableStateOf(false) }
    var selectedDetailTab by remember { mutableIntStateOf(0) }
    var showDownloadDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var videoBoundsRect by remember { mutableStateOf<Rect?>(null) }

    val effectiveFullscreen = isFullscreen && !isInPipMode
    val nextSpeed = when (playbackState.playbackSpeed) {
        0.5f -> 0.75f
        0.75f -> 1.0f
        1.0f -> 1.25f
        1.25f -> 1.5f
        1.5f -> 2.0f
        else -> 0.5f
    }

    val enterPip: () -> Unit = {
        val activity = context.findActivity()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            activity != null &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            runCatching {
                val params = PipUtils.buildPipParams(
                    context = context,
                    player = player,
                    isPlaying = playbackState.isPlaying,
                    autoEnterEnabled = shouldAutoEnterPip,
                    sourceRect = videoBoundsRect
                )
                activity.enterPictureInPictureMode(params)
            }.onFailure {
                onShowMessage("Could not enter Picture-in-Picture mode.")
            }
        } else {
            onShowMessage("Picture-in-Picture requires Android 8.0+.")
        }
    }

    LaunchedEffect(player, playbackState.isPlaying, shouldAutoEnterPip, videoBoundsRect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val activity = context.findActivity()
            if (activity != null && context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
                runCatching {
                    val params = PipUtils.buildPipParams(
                        context = context,
                        player = player,
                        isPlaying = playbackState.isPlaying,
                        autoEnterEnabled = shouldAutoEnterPip,
                        sourceRect = videoBoundsRect
                    )
                    activity.setPictureInPictureParams(params)
                }
            }
        }
    }

    DisposableEffect(effectiveFullscreen, isInPipMode, view) {
        val activity = context.findActivity()
        val window = activity?.window
        if (effectiveFullscreen) {
            if (window != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                WindowCompat.getInsetsController(window, view).apply {
                    systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            if (window != null) {
                WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
                    }
                }
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            if (effectiveFullscreen) {
                if (window != null) {
                    WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        window.attributes = window.attributes.apply {
                            layoutInDisplayCutoutMode =
                                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
                        }
                    }
                }
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    if (!isInPipMode && !showDownloadDialog && !showQualityDialog && !showSubtitleDialog) {
        BackHandler {
            if (isFullscreen) {
                isFullscreen = false
            } else {
                onMinimize()
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = if (effectiveFullscreen || isInPipMode) Color.Black else MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!effectiveFullscreen && !isInPipMode) {
                        Modifier.statusBarsPadding().navigationBarsPadding()
                    } else {
                        Modifier
                    }
                )
        ) {
            if (!effectiveFullscreen && !isInPipMode) {
                // Clean NewPipe top bar inside player
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            isFullscreen = false
                            onMinimize()
                        },
                        modifier = Modifier.testTag("player_minimize_button")
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Minimize player")
                    }

                    val statusLabel = when {
                        playbackState.isOfflinePlayback -> "OFFLINE PLAYBACK"
                        playbackState.isAudioOnlyMode -> "BACKGROUND AUDIO"
                        else -> "YT+ PLAYER"
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        color = if (playbackState.isOfflinePlayback) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onActivateBackgroundPlay,
                            modifier = Modifier.testTag("player_background_play_top")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Headphones,
                                contentDescription = "Background Play",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            when (sheetState) {
                PlayerSheetState.Closed -> Unit
                is PlayerSheetState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(sheetState.summary.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Loading stream via NewPipe...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is PlayerSheetState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(
                                "Stream unavailable",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                sheetState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onRetry(sheetState.summary) },
                                shape = RectangleShape,
                                modifier = Modifier.testTag("player_retry_button")
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }

                is PlayerSheetState.Ready -> {
                    val detail = sheetState.detail
                    // Video viewport (TextureView-backed PlayerView)
                    Box(
                        modifier = (if (effectiveFullscreen || isInPipMode) {
                            Modifier.fillMaxSize().background(Color.Black)
                        } else {
                            Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)
                        }).onGloballyPositioned { coords ->
                            videoBoundsRect = coords.boundsInWindow().toAndroidRectF().toRect()
                        }
                    ) {
                        PlayerMediaViewport(
                            player = player,
                            playbackState = playbackState,
                            thumbnailUrl = detail.thumbnailUrl,
                            isOffline = sheetState.isOffline,
                            isFullscreen = effectiveFullscreen,
                            isInPipMode = isInPipMode,
                            isZoomFill = isZoomFill,
                            onSetFullscreen = { targetFullscreen -> isFullscreen = targetFullscreen },
                            onTogglePlayPause = onTogglePlayPause,
                            onSeekRelative = onSeekRelative,
                            onOpenSubtitles = {
                                if (playbackState.availableSubtitles.isNotEmpty()) {
                                    showSubtitleDialog = true
                                } else {
                                    onShowMessage("No subtitles available for this video.")
                                }
                            },
                            onEnterPip = enterPip,
                            onToggleZoomFill = { isZoomFill = !isZoomFill },
                            onCycleSpeed = {
                                onSetSpeed(nextSpeed)
                                onShowMessage("Speed: ${nextSpeed}x")
                            },
                            onOpenQuality = { showQualityDialog = true },
                            onSkipPrevious = onSkipPrevious,
                            onSkipNext = onSkipNext
                        )
                    }

                    if (!effectiveFullscreen && !isInPipMode) {
                        if (playbackState.errorMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Playback note: ${playbackState.errorMessage}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        // Simple NewPipe Title + Action Bar + Channel Row
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = detail.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            val meta = buildList {
                                if (detail.viewCount >= 0) add(Formatters.formatCount(detail.viewCount, "views"))
                                if (detail.likeCount >= 0) add(Formatters.formatCount(detail.likeCount, "likes"))
                                if (detail.uploadDateText.isNotBlank()) add(detail.uploadDateText)
                            }.joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Classic NewPipe Icon Action Bar (horizontally scrollable on narrow screens so labels never wrap)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NewPipeActionButton(
                                    icon = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                    label = when {
                                        isLiked -> "Liked"
                                        detail.likeCount >= 0L -> Formatters.formatCount(detail.likeCount)
                                        else -> "Like"
                                    },
                                    tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    onClick = { onToggleLike(detail) },
                                    testTag = "player_like_chip"
                                )
                                val activeSubtitle = playbackState.availableSubtitles.firstOrNull {
                                    it.id == playbackState.selectedSubtitleId
                                }
                                NewPipeActionButton(
                                    icon = if (activeSubtitle != null) Icons.Filled.ClosedCaption else Icons.Filled.ClosedCaptionOff,
                                    label = when {
                                        playbackState.availableSubtitles.isEmpty() -> "No CC"
                                        activeSubtitle != null -> activeSubtitle.languageTag.uppercase()
                                        else -> "Subtitles"
                                    },
                                    tint = if (activeSubtitle != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    onClick = {
                                        if (playbackState.availableSubtitles.isNotEmpty()) {
                                            showSubtitleDialog = true
                                        } else {
                                            onShowMessage("No subtitles available for this video.")
                                        }
                                    },
                                    testTag = "player_subtitles_chip"
                                )
                                NewPipeActionButton(
                                    icon = Icons.Filled.PictureInPictureAlt,
                                    label = "PiP",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    onClick = enterPip,
                                    testTag = "player_pip_chip"
                                )
                                NewPipeActionButton(
                                    icon = Icons.Filled.Headphones,
                                    label = "Background",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    onClick = onActivateBackgroundPlay,
                                    testTag = "player_background_play_chip"
                                )
                                NewPipeActionButton(
                                    icon = Icons.Filled.PlayArrow,
                                    label = if (playbackState.isAudioOnlyMode) "Video" else "Audio Only",
                                    tint = if (playbackState.isAudioOnlyMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    onClick = onToggleAudioOnly,
                                    testTag = "player_audio_only_chip"
                                )
                                NewPipeActionButton(
                                    icon = Icons.Filled.SkipPrevious,
                                    label = "Prev",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    onClick = onSkipPrevious,
                                    testTag = "player_prev_chip"
                                )
                                NewPipeActionButton(
                                    icon = Icons.Filled.SkipNext,
                                    label = "Next",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    onClick = onSkipNext,
                                    testTag = "player_next_chip"
                                )
                                if (!sheetState.isOffline) {
                                    val isDownloading = activeDownload != null
                                    NewPipeActionButton(
                                        icon = if (isAlreadyDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                        label = when {
                                            isDownloading -> activeDownload.statusText
                                            isAlreadyDownloaded -> "Offline"
                                            else -> "Download"
                                        },
                                        tint = if (isAlreadyDownloaded) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                                        onClick = {
                                            if (isDownloading) onCancelDownload(detail.url)
                                            else if (!isAlreadyDownloaded) showDownloadDialog = true
                                        },
                                        testTag = "player_download_chip"
                                    )
                                    NewPipeActionButton(
                                        icon = Icons.Filled.Tune,
                                        label = sheetState.selectedFormat?.resolution?.ifBlank { "Quality" } ?: "Quality",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        onClick = { showQualityDialog = true },
                                        testTag = "player_quality_chip"
                                    )
                                }
                                NewPipeActionButton(
                                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                                    label = "Playlist",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    onClick = {
                                        onAddToPlaylist(
                                            VideoSummary(
                                                url = detail.url,
                                                title = detail.title,
                                                channelName = detail.channelName,
                                                channelUrl = detail.channelUrl,
                                                channelAvatarUrl = detail.channelAvatarUrl,
                                                thumbnailUrl = detail.thumbnailUrl,
                                                durationSeconds = detail.durationSeconds,
                                                viewCount = detail.viewCount,
                                                uploadDateText = detail.uploadDateText
                                            )
                                        )
                                    },
                                    testTag = "player_playlist_chip"
                                )
                                NewPipeActionButton(
                                    icon = Icons.Filled.Speed,
                                    label = "${playbackState.playbackSpeed}x",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    onClick = { onSetSpeed(nextSpeed) },
                                    testTag = "player_speed_chip"
                                )
                            }

                            if (activeDownload != null) {
                                LinearProgressIndicator(
                                    progress = { activeDownload.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                )
                            }

                            // Channel Row + NewPipe Red Subscribe Button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (detail.channelUrl.isNotBlank()) {
                                            onOpenChannel(detail.channelName, detail.channelUrl)
                                        }
                                    }
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(38.dp),
                                    shape = RectangleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                    if (detail.channelAvatarUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = detail.channelAvatarUrl,
                                            contentDescription = detail.channelName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = detail.channelName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (detail.subscriberCount >= 0L) {
                                        Text(
                                            text = Formatters.formatCount(detail.subscriberCount, "subscribers"),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (detail.channelUrl.isNotBlank()) {
                                    Button(
                                        onClick = { onToggleSubscribe(detail) },
                                        colors = if (isSubscribed) {
                                            ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            )
                                        } else {
                                            ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        },
                                        shape = RectangleShape,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("player_subscribe_button")
                                    ) {
                                        if (isSubscribed) {
                                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = if (isSubscribed) "SUBSCRIBED" else "SUBSCRIBE",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        val hasActivePlaylist = playbackState.activePlaylistItems.isNotEmpty()
                        // NewPipe 3-Tab Strip below Video Header
                        TabRow(
                            selectedTabIndex = selectedDetailTab,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            listOf(
                                if (hasActivePlaylist) "Playlist" else "Up Next",
                                "Description",
                                "Streams"
                            ).forEachIndexed { idx, title ->
                                Tab(
                                    selected = selectedDetailTab == idx,
                                    onClick = { selectedDetailTab = idx }
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (selectedDetailTab) {
                                0 -> {
                                    if (hasActivePlaylist) {
                                        item {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RectangleShape,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = playbackState.activePlaylistName ?: "Playlist",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        val currentNum = (playbackState.activePlaylistIndex + 1)
                                                            .coerceIn(1, playbackState.activePlaylistItems.size)
                                                        Text(
                                                            text = "$currentNum / ${playbackState.activePlaylistItems.size} videos",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = onSkipPrevious,
                                                        enabled = playbackState.hasPrevious
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.SkipPrevious,
                                                            contentDescription = "Previous in playlist"
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = onSkipNext,
                                                        enabled = playbackState.hasNext
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.SkipNext,
                                                            contentDescription = "Next in playlist"
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        itemsIndexed(
                                            playbackState.activePlaylistItems,
                                            key = { idx, item -> "${idx}_${item.url}" }
                                        ) { index, item ->
                                            PlaylistQueueRow(
                                                index = index,
                                                video = item,
                                                isCurrent = index == playbackState.activePlaylistIndex,
                                                isDownloaded = downloadedUrls.contains(item.url),
                                                onClick = { onSelectPlaylistTrack(index) }
                                            )
                                        }
                                    } else if (detail.relatedVideos.isEmpty()) {
                                        item {
                                            Text(
                                                text = if (sheetState.isOffline) "Playing from offline storage." else "No related videos found.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    } else {
                                        items(detail.relatedVideos, key = { it.url }) { related ->
                                            VideoFeedCard(
                                                video = related,
                                                isDownloaded = downloadedUrls.contains(related.url),
                                                onClick = { onOpenRelatedVideo(related) },
                                                onChannelClick = { onOpenChannel(related.channelName, related.channelUrl) },
                                                onAddToPlaylistClick = { onAddToPlaylist(related) }
                                            )
                                        }
                                    }
                                }
                                1 -> {
                                    item {
                                        val cleanDesc = remember(detail.description) {
                                            Formatters.cleanDescription(detail.description)
                                        }
                                        if (cleanDesc.isBlank()) {
                                            Text(
                                                text = "No description provided.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        } else {
                                            val linkColor = MaterialTheme.colorScheme.primary
                                            val annotated = remember(cleanDesc, linkColor) {
                                                val urlRegex = Regex("https?://[^\\s]+")
                                                val timestampRegex = Regex("\\b(?:\\d{1,2}:)?\\d{1,2}:\\d{2}\\b")
                                                buildAnnotatedString {
                                                    append(cleanDesc)
                                                    urlRegex.findAll(cleanDesc).forEach { match ->
                                                        addLink(
                                                            url = LinkAnnotation.Url(
                                                                url = match.value,
                                                                styles = TextLinkStyles(
                                                                    style = SpanStyle(
                                                                        color = linkColor,
                                                                        textDecoration = TextDecoration.Underline
                                                                    )
                                                                )
                                                            ),
                                                            start = match.range.first,
                                                            end = match.range.last + 1
                                                        )
                                                    }
                                                    timestampRegex.findAll(cleanDesc).forEach { match ->
                                                        val ms = Formatters.parseTimestampToMs(match.value)
                                                        if (ms != null) {
                                                            addLink(
                                                                clickable = LinkAnnotation.Clickable(
                                                                    tag = "ts_${match.value}",
                                                                    styles = TextLinkStyles(
                                                                        style = SpanStyle(
                                                                            color = linkColor,
                                                                            fontWeight = FontWeight.SemiBold
                                                                        )
                                                                    ),
                                                                    linkInteractionListener = {
                                                                        onSeekTo(ms)
                                                                    }
                                                                ),
                                                                start = match.range.first,
                                                                end = match.range.last + 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            SelectionContainer {
                                                Text(
                                                    text = annotated,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                2 -> {
                                    val allStreams = detail.videoStreams + detail.audioStreams
                                    if (allStreams.isEmpty()) {
                                        item {
                                            Text(
                                                text = "Active format: ${sheetState.selectedFormat?.label ?: "Offline"}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    } else {
                                        items(allStreams, key = { it.id }) { format ->
                                            val isSelected = sheetState.selectedFormat?.id == format.id
                                            Surface(
                                                onClick = { onSelectFormat(format) },
                                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                                shape = RectangleShape,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = format.label,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = if (isSelected) "ACTIVE" else format.kind.name,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showDownloadDialog && !isInPipMode) {
                        val downloadableFormats = (detail.videoStreams + detail.audioStreams)
                            .filter { it.isDownloadable }
                        StreamPickerSheet(
                            title = "Download Video or Audio",
                            formats = downloadableFormats,
                            isDownloadMode = true,
                            onSelect = { format ->
                                showDownloadDialog = false
                                onStartDownload(detail, format, null)
                            },
                            onSelectWithContainer = { format, containerExt ->
                                showDownloadDialog = false
                                onStartDownload(detail, format, containerExt)
                            },
                            onDismiss = { showDownloadDialog = false }
                        )
                    }

                    if (showQualityDialog && !isInPipMode) {
                        StreamPickerSheet(
                            title = "Select Stream Quality",
                            formats = detail.videoStreams + detail.audioStreams,
                            onSelect = { format ->
                                showQualityDialog = false
                                onSelectFormat(format)
                            },
                            onDismiss = { showQualityDialog = false }
                        )
                    }

                    if (showSubtitleDialog && !isInPipMode) {
                        SubtitlePickerSheet(
                            subtitles = playbackState.availableSubtitles,
                            selectedSubtitleId = playbackState.selectedSubtitleId,
                            onSelect = { subId ->
                                showSubtitleDialog = false
                                onSelectSubtitle(subId)
                            },
                            onDismiss = { showSubtitleDialog = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewPipeActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .defaultMinSize(minWidth = 64.dp)
            .clip(RectangleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun PlaylistQueueRow(
    index: Int,
    video: VideoSummary,
    isCurrent: Boolean,
    isDownloaded: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        shape = RectangleShape,
        border = BorderStroke(
            width = if (isCurrent) 2.dp else 1.dp,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_playlist_item_$index")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.width(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isCurrent) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Now playing",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                if (video.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (video.durationSeconds > 0L) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.8f),
                        shape = RectangleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                    ) {
                        Text(
                            text = Formatters.formatDuration(video.durationSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildList {
                    if (video.channelName.isNotBlank()) add(video.channelName)
                    if (isDownloaded) add("Offline")
                }.joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private class FullscreenSyncGuard {
    var isSyncing: Boolean = false
}

@OptIn(UnstableApi::class)
@Composable
private fun PlayerMediaViewport(
    player: Player?,
    playbackState: PlaybackUiState,
    thumbnailUrl: String,
    isOffline: Boolean,
    isFullscreen: Boolean,
    isInPipMode: Boolean,
    isZoomFill: Boolean,
    onSetFullscreen: (Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekRelative: (Long) -> Unit,
    onOpenSubtitles: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleZoomFill: () -> Unit,
    onCycleSpeed: () -> Unit,
    onOpenQuality: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit
) {
    var seekBadge by remember { mutableStateOf<Pair<Boolean, Long>?>(null) }
    val fullscreenSyncGuard = remember { FullscreenSyncGuard() }

    val latestIsFullscreen by rememberUpdatedState(isFullscreen)
    val latestOnSetFullscreen by rememberUpdatedState(onSetFullscreen)
    val latestOnOpenSubtitles by rememberUpdatedState(onOpenSubtitles)
    val latestOnEnterPip by rememberUpdatedState(onEnterPip)
    val latestOnToggleZoomFill by rememberUpdatedState(onToggleZoomFill)
    val latestOnCycleSpeed by rememberUpdatedState(onCycleSpeed)
    val latestOnOpenQuality by rememberUpdatedState(onOpenQuality)
    val latestOnSkipPrevious by rememberUpdatedState(onSkipPrevious)
    val latestOnSkipNext by rememberUpdatedState(onSkipNext)
    val latestOnTogglePlayPause by rememberUpdatedState(onTogglePlayPause)
    val latestOnSeekRelative by rememberUpdatedState(onSeekRelative)

    val primaryTintArgb = MaterialTheme.colorScheme.primary.toArgb()

    LaunchedEffect(seekBadge) {
        if (seekBadge != null) {
            delay(750L)
            seekBadge = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (playbackState.isAudioOnlyMode || player == null) {
            if (thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = playbackState.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.85f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!isInPipMode) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            shape = RectangleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(56.dp)) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Toggle audio playback",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (playbackState.isAudioOnlyMode) "Background Audio Mode" else "Preparing video...",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        } else {
            val shouldKeepScreenOn = !playbackState.isAudioOnlyMode &&
                (playbackState.isPlaying || playbackState.isBuffering)
            AndroidView(
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx).inflate(
                        R.layout.yt_player_view,
                        FrameLayout(ctx),
                        false
                    ) as PlayerView
                    view.player = player
                    view.keepScreenOn = shouldKeepScreenOn
                    view.resizeMode = if (isZoomFill) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    view.subtitleView?.apply {
                        setApplyEmbeddedStyles(false)
                        setApplyEmbeddedFontSizes(false)
                        setStyle(
                            CaptionStyleCompat(
                                AndroidColor.WHITE,
                                AndroidColor.argb(180, 0, 0, 0),
                                AndroidColor.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                                AndroidColor.BLACK,
                                null
                            )
                        )
                    }
                    view.setFullscreenButtonClickListener { targetFullscreen ->
                        if (!fullscreenSyncGuard.isSyncing && targetFullscreen != latestIsFullscreen) {
                            latestOnSetFullscreen(targetFullscreen)
                        }
                    }
                    fullscreenSyncGuard.isSyncing = true
                    try {
                        view.setFullscreenButtonState(latestIsFullscreen)
                    } finally {
                        fullscreenSyncGuard.isSyncing = false
                    }
                    view.useController = !isInPipMode

                    view.findViewById<ImageButton>(R.id.yt_btn_prev)?.setOnClickListener {
                        latestOnSkipPrevious()
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_next)?.setOnClickListener {
                        latestOnSkipNext()
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_speed)?.setOnClickListener {
                        latestOnCycleSpeed()
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_quality)?.setOnClickListener {
                        latestOnOpenQuality()
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_cc)?.setOnClickListener {
                        latestOnOpenSubtitles()
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_pip)?.setOnClickListener {
                        latestOnEnterPip()
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_resize)?.setOnClickListener {
                        latestOnToggleZoomFill()
                    }

                    val gestureDetector = GestureDetector(
                        ctx,
                        object : GestureDetector.SimpleOnGestureListener() {
                            override fun onDoubleTap(e: MotionEvent): Boolean {
                                val width = view.width.coerceAtLeast(1)
                                val fraction = e.x / width.toFloat()
                                when {
                                    fraction < 0.38f -> {
                                        latestOnSeekRelative(-10_000L)
                                        seekBadge = false to System.currentTimeMillis()
                                    }
                                    fraction > 0.62f -> {
                                        latestOnSeekRelative(10_000L)
                                        seekBadge = true to System.currentTimeMillis()
                                    }
                                    else -> {
                                        latestOnTogglePlayPause()
                                    }
                                }
                                return true
                            }
                        }
                    )
                    @Suppress("ClickableViewAccessibility")
                    view.setOnTouchListener { _, event ->
                        if (view.useController) {
                            gestureDetector.onTouchEvent(event)
                        }
                        // Return false so PlayerView.onTouchEvent handles standard clicks and accessibility
                        false
                    }
                    view
                },
                update = { view ->
                    if (view.player !== player) {
                        view.player = player
                    }
                    if (view.keepScreenOn != shouldKeepScreenOn) {
                        view.keepScreenOn = shouldKeepScreenOn
                    }
                    if (view.useController != !isInPipMode) {
                        view.useController = !isInPipMode
                        if (isInPipMode) view.hideController()
                    }
                    val desiredResize = if (isZoomFill && !isInPipMode) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    if (view.resizeMode != desiredResize) {
                        view.resizeMode = desiredResize
                    }
                    fullscreenSyncGuard.isSyncing = true
                    try {
                        view.setFullscreenButtonState(isFullscreen)
                    } finally {
                        fullscreenSyncGuard.isSyncing = false
                    }

                    val showControls = !isInPipMode
                    val subActive = playbackState.selectedSubtitleId != null
                    val hasSubs = playbackState.availableSubtitles.isNotEmpty()

                    view.findViewById<ImageButton>(R.id.yt_btn_prev)?.apply {
                        visibility = if (showControls && isFullscreen) View.VISIBLE else View.GONE
                        isEnabled = playbackState.hasPrevious
                        alpha = if (playbackState.hasPrevious) 1f else 0.45f
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_next)?.apply {
                        visibility = if (showControls && isFullscreen) View.VISIBLE else View.GONE
                        isEnabled = playbackState.hasNext
                        alpha = if (playbackState.hasNext) 1f else 0.45f
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_speed)?.apply {
                        visibility = if (showControls && isFullscreen) View.VISIBLE else View.GONE
                        setColorFilter(if (playbackState.playbackSpeed != 1.0f) primaryTintArgb else AndroidColor.WHITE)
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_quality)?.apply {
                        visibility = if (showControls && isFullscreen && !isOffline) View.VISIBLE else View.GONE
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_cc)?.apply {
                        visibility = if (showControls) View.VISIBLE else View.GONE
                        setImageResource(
                            if (subActive) androidx.media3.ui.R.drawable.exo_ic_subtitle_on
                            else androidx.media3.ui.R.drawable.exo_ic_subtitle_off
                        )
                        setColorFilter(if (subActive) primaryTintArgb else AndroidColor.WHITE)
                        alpha = if (hasSubs) 1f else 0.45f
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_pip)?.apply {
                        visibility = if (showControls) View.VISIBLE else View.GONE
                    }
                    view.findViewById<ImageButton>(R.id.yt_btn_resize)?.apply {
                        visibility = if (showControls && isFullscreen) View.VISIBLE else View.GONE
                        setColorFilter(if (isZoomFill) primaryTintArgb else AndroidColor.WHITE)
                    }
                },
                onReset = { view ->
                    view.player = null
                    view.keepScreenOn = false
                },
                onRelease = { view ->
                    view.player = null
                    view.keepScreenOn = false
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        seekBadge?.let { (isForward, _) ->
            Surface(
                modifier = Modifier
                    .align(if (isForward) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = 28.dp),
                color = Color.Black.copy(alpha = 0.72f),
                shape = RectangleShape
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isForward) Icons.Filled.FastForward else Icons.Filled.FastRewind,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isForward) "+10s" else "-10s",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }

        if (playbackState.isBuffering && !isInPipMode) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitlePickerSheet(
    subtitles: List<SubtitleTrackOption>,
    selectedSubtitleId: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Subtitles / Captions (CC)",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close subtitles")
                }
            }
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val isOff = selectedSubtitleId == null
                    Surface(
                        onClick = { onSelect(null) },
                        color = if (isOff) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RectangleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Off (No Subtitles)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (isOff) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                items(subtitles, key = { it.id }) { sub ->
                    val isSelected = selectedSubtitleId == sub.id
                    Surface(
                        onClick = { onSelect(sub.id) },
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RectangleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sub.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (sub.isAutoGenerated) "Auto-generated • ${sub.languageTag}" else sub.languageTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = onDismiss,
                shape = RectangleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Close", maxLines = 1, softWrap = false)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamPickerSheet(
    title: String,
    formats: List<StreamFormatOption>,
    onSelect: (StreamFormatOption) -> Unit,
    onDismiss: () -> Unit,
    isDownloadMode: Boolean = false,
    onSelectWithContainer: ((StreamFormatOption, String) -> Unit)? = null
) {
    var filterTab by remember { mutableStateOf("all") }
    var selectedVideoContainer by remember { mutableStateOf("auto") }
    var selectedAudioContainer by remember { mutableStateOf("auto") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val filteredFormats = remember(formats, filterTab) {
        when (filterTab) {
            "video" -> formats.filter { !it.isAudioOnly }
            "audio" -> formats.filter { it.isAudioOnly }
            else -> formats
        }
    }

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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("stream_picker_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            if (formats.isEmpty()) {
                Text(
                    text = "No downloadable Video or Audio streams available for this item.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "all" to "All (${formats.size})",
                        "video" to "Video (${formats.count { !it.isAudioOnly }})",
                        "audio" to "Audio (${formats.count { it.isAudioOnly }})"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filterTab == key,
                            onClick = { filterTab = key },
                            shape = RectangleShape,
                            label = { Text(label, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                if (isDownloadMode) {
                    val hasVideo = formats.any { !it.isAudioOnly }
                    val hasAudio = formats.any { it.isAudioOnly }
                    if (hasVideo && filterTab != "audio") {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Video:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            listOf(
                                "auto" to "Auto",
                                "mp4" to "MP4",
                                "mkv" to "MKV",
                                "webm" to "WEBM",
                                "3gp" to "3GP"
                            ).forEach { (extKey, extLabel) ->
                                FilterChip(
                                    selected = selectedVideoContainer == extKey,
                                    onClick = { selectedVideoContainer = extKey },
                                    shape = RectangleShape,
                                    label = { Text(extLabel, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                    if (hasAudio && filterTab != "video") {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Audio:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            listOf(
                                "auto" to "Auto",
                                "mp3" to "MP3 (320k)",
                                "m4a" to "M4A",
                                "ogg" to "OGG",
                                "webm" to "WEBM",
                                "aac" to "AAC",
                                "wav" to "WAV"
                            ).forEach { (extKey, extLabel) ->
                                FilterChip(
                                    selected = selectedAudioContainer == extKey,
                                    onClick = { selectedAudioContainer = extKey },
                                    shape = RectangleShape,
                                    label = { Text(extLabel, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                }

                if (filteredFormats.isEmpty()) {
                    Text(
                        text = "No streams in this category.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredFormats, key = { it.id }) { format ->
                            val targetContainer = if (format.isAudioOnly) selectedAudioContainer else selectedVideoContainer
                            val kindText = when {
                                isDownloadMode && targetContainer == "mp3" -> "Audio • 320k MP3"
                                isDownloadMode && targetContainer != "auto" ->
                                    "${if (format.isAudioOnly) "Audio" else "Video"} • ${targetContainer.uppercase()}"
                                format.isAudioOnly -> "Audio"
                                else -> "Video"
                            }
                            Surface(
                                onClick = {
                                    if (isDownloadMode && onSelectWithContainer != null) {
                                        onSelectWithContainer(format, targetContainer)
                                    } else {
                                        onSelect(format)
                                    }
                                },
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RectangleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (format.isAudioOnly) Icons.Filled.Headphones else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = if (format.isAudioOnly) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = format.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = kindText,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RectangleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancel")
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
