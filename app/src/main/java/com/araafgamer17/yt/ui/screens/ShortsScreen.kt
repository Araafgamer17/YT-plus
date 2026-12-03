package com.araafgamer17.yt.ui.screens

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.araafgamer17.yt.R
import com.araafgamer17.yt.data.newpipe.Formatters
import com.araafgamer17.yt.data.newpipe.StreamDetail
import com.araafgamer17.yt.data.newpipe.StreamFormatOption
import com.araafgamer17.yt.data.newpipe.StreamKind
import com.araafgamer17.yt.data.newpipe.VideoCommentItem
import com.araafgamer17.yt.data.newpipe.VideoSummary
import com.araafgamer17.yt.playback.ShortsMediaCache
import com.araafgamer17.yt.ui.viewmodel.CommentsUiState
import com.araafgamer17.yt.ui.viewmodel.FeedUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ShortsTopScrimBrush = Brush.verticalGradient(
    listOf(Color.Black.copy(alpha = 0.56f), Color.Transparent)
)

private val ShortsBottomScrimBrush = Brush.verticalGradient(
    listOf(
        Color.Transparent,
        Color.Black.copy(alpha = 0.55f),
        Color.Black.copy(alpha = 0.88f)
    )
)

internal enum class ShortQualityTier(
    val label: String,
    val maxWidth: Int,
    val maxHeight: Int,
    val maxBitrate: Int
) {
    HD_720("720p HD", 1280, 1280, 2_400_000),
    FHD_1080("1080p", 1920, 1920, 4_500_000),
    SAVER_480("480p", 854, 854, 1_100_000)
}

internal fun nextShortQuality(current: ShortQualityTier): ShortQualityTier = when (current) {
    ShortQualityTier.HD_720 -> ShortQualityTier.FHD_1080
    ShortQualityTier.FHD_1080 -> ShortQualityTier.SAVER_480
    ShortQualityTier.SAVER_480 -> ShortQualityTier.HD_720
}

@OptIn(UnstableApi::class)
private class PooledPlayerEntry(
    val player: ExoPlayer,
    val trackSelector: DefaultTrackSelector,
    var listener: Player.Listener? = null,
    @Volatile var isReleased: Boolean = false,
    @Volatile var isPrepared: Boolean = false,
    var fallbackFormats: List<StreamFormatOption> = emptyList(),
    val attemptedUrls: MutableSet<String> = HashSet(),
    var isPortraitVideo: Boolean = true
)

@OptIn(UnstableApi::class)
private class ShortPlayerPool(
    private val context: Context,
    private val dataSourceFactory: DataSource.Factory,
    private val onBufferingChanged: (shortId: String, buffering: Boolean) -> Unit,
    private val onReady: (shortId: String, isPortrait: Boolean) -> Unit,
    private val onEnded: (shortId: String) -> Unit,
    private val onError: (shortId: String, message: String) -> Unit
) {
    private val entries = LinkedHashMap<String, PooledPlayerEntry>()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
        .build()

    // Lean buffer sizes: crisp start without pre-downloading 50s of data if user flicks away quickly
    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(2000, 8000, 400, 1000)
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    fun get(shortId: String): ExoPlayer? = entries[shortId]?.takeIf { !it.isReleased }?.player

    fun isPrepared(shortId: String): Boolean = entries[shortId]?.let { !it.isReleased && it.isPrepared } == true

    fun isPortrait(shortId: String): Boolean = entries[shortId]?.isPortraitVideo ?: true

    fun updateTrackConstraints(tier: ShortQualityTier) {
        entries.values.forEach { entry ->
            if (!entry.isReleased) {
                runCatching {
                    entry.trackSelector.setParameters(
                        entry.trackSelector.buildUponParameters()
                            .setMaxVideoSize(tier.maxWidth, tier.maxHeight)
                            .setMaxVideoBitrate(tier.maxBitrate)
                            .setForceHighestSupportedBitrate(false)
                    )
                }
            }
        }
    }

    private fun getOrCreateEntry(shortId: String, qualityTier: ShortQualityTier): PooledPlayerEntry {
        entries[shortId]?.takeIf { !it.isReleased }?.let { return it }

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setMaxVideoSize(qualityTier.maxWidth, qualityTier.maxHeight)
                    .setMaxVideoBitrate(qualityTier.maxBitrate)
                    .setForceHighestSupportedBitrate(false)
            )
        }

        val player = ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        val entry = PooledPlayerEntry(player = player, trackSelector = trackSelector)
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (entry.isReleased) return
                onBufferingChanged(shortId, playbackState == Player.STATE_BUFFERING)
                when (playbackState) {
                    Player.STATE_READY -> onReady(shortId, entry.isPortraitVideo)
                    Player.STATE_ENDED -> onEnded(shortId)
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (entry.isReleased) return
                if (videoSize.width > 0 && videoSize.height > 0) {
                    entry.isPortraitVideo = videoSize.height >= videoSize.width
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (entry.isReleased) return
                val nextFallback = entry.fallbackFormats.firstOrNull { fmt ->
                    fmt.url.isNotBlank() && !entry.attemptedUrls.contains(fmt.url)
                }
                if (nextFallback != null) {
                    val preparedFallback = prepareFormatOnEntry(entry, nextFallback, 0L)
                    if (preparedFallback) {
                        onBufferingChanged(shortId, true)
                        return
                    }
                }
                onBufferingChanged(shortId, false)
                onError(shortId, error.localizedMessage ?: "Unable to play Short stream")
            }
        }
        player.addListener(listener)
        entry.listener = listener
        entries[shortId] = entry
        return entry
    }

    private fun prepareFormatOnEntry(
        entry: PooledPlayerEntry,
        format: StreamFormatOption,
        resumePositionMs: Long
    ): Boolean {
        if (entry.isReleased) return false
        entry.attemptedUrls.add(format.url)
        val source = buildShortMediaSourceSafely(format, dataSourceFactory) ?: return false
        return runCatching {
            entry.player.setMediaSource(source, resumePositionMs.coerceAtLeast(0L))
            entry.player.prepare()
            entry.isPrepared = true
            true
        }.getOrDefault(false)
    }

    fun prepareIfNeeded(
        shortId: String,
        orderedFormats: List<StreamFormatOption>,
        qualityTier: ShortQualityTier,
        resumePositionMs: Long,
        playWhenReady: Boolean,
        muted: Boolean,
        speed: Float,
        repeatOne: Boolean
    ): ExoPlayer? {
        val validFormats = orderedFormats.filter { it.url.isNotBlank() }
        if (validFormats.isEmpty()) return null
        val entry = getOrCreateEntry(shortId, qualityTier)
        if (entry.isReleased) return null

        entry.fallbackFormats = validFormats
        if (!entry.isPrepared) {
            entry.attemptedUrls.clear()
            var preparedOk = false
            for (fmt in validFormats) {
                if (prepareFormatOnEntry(entry, fmt, resumePositionMs)) {
                    preparedOk = true
                    break
                }
            }
            if (!preparedOk) return null
        }

        runCatching {
            entry.player.volume = if (muted) 0f else 1f
            entry.player.setPlaybackSpeed(speed)
            entry.player.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            entry.player.playWhenReady = playWhenReady
        }
        return entry.player
    }

    fun invalidatePrepared(shortId: String) {
        val entry = entries[shortId] ?: return
        entry.isPrepared = false
        entry.attemptedUrls.clear()
        if (!entry.isReleased) {
            runCatching { entry.player.stop() }
        }
    }

    fun pauseAllExcept(activeShortId: String?) {
        entries.forEach { (id, entry) ->
            if (!entry.isReleased && id != activeShortId) {
                runCatching {
                    entry.player.playWhenReady = false
                    if (entry.player.isPlaying) entry.player.pause()
                    entry.player.volume = 0f
                }
            }
        }
    }

    fun pauseAll() {
        pauseAllExcept(null)
    }

    fun trimToWindow(keepIds: Set<String>): List<String> {
        val toRemove = entries.keys.filter { it !in keepIds }
        toRemove.forEach { id ->
            entries.remove(id)?.let { entry -> disposeEntrySafely(entry) }
        }
        return toRemove
    }

    fun releaseAll() {
        val allIds = entries.keys.toList()
        allIds.forEach { id ->
            entries.remove(id)?.let { entry -> disposeEntrySafely(entry) }
        }
    }

    private fun disposeEntrySafely(entry: PooledPlayerEntry) {
        entry.isReleased = true
        entry.isPrepared = false
        val player = entry.player
        entry.listener?.let { listener ->
            runCatching { player.removeListener(listener) }
        }
        entry.listener = null
        runCatching {
            player.playWhenReady = false
            player.stop()
            player.clearVideoSurface()
        }
        // Defer native release to next main-loop frame so Compose AndroidView.onRelease detaches view.player first
        mainHandler.post {
            runCatching { player.release() }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun ShortsScreen(
    shortsState: FeedUiState,
    focusTag: String?,
    detailCache: Map<String, StreamDetail>,
    likedUrls: Set<String>,
    subscribedUrls: Set<String>,
    downloadedUrls: Set<String>,
    isScreenActive: Boolean,
    defaultAutoScroll: Boolean = false,
    isRefreshing: Boolean = false,
    isLoadingMore: Boolean = false,
    shuffleToken: Long = 0L,
    commentsState: CommentsUiState = CommentsUiState.Idle,
    onResolveStreamDetail: suspend (VideoSummary) -> Result<StreamDetail>,
    onPrefetchStreamDetail: (VideoSummary) -> Unit,
    onMarkShortSeen: (VideoSummary) -> Unit = {},
    onLoadMore: () -> Unit = {},
    onPauseMainPlayback: () -> Unit,
    onToggleLike: (VideoSummary, List<String>) -> Unit,
    onToggleSubscribe: (VideoSummary, StreamDetail?) -> Unit,
    onDownloadShort: (VideoSummary, StreamDetail?) -> Unit,
    onAddToPlaylist: (VideoSummary) -> Unit,
    onQuickWatchLater: (VideoSummary) -> Unit = {},
    onShareShort: (VideoSummary) -> Unit = {},
    onOpenComments: (String) -> Unit = {},
    onCloseComments: () -> Unit = {},
    onOpenChannel: (String, String) -> Unit,
    onOpenInFullPlayer: (VideoSummary) -> Unit,
    onSelectTag: (String) -> Unit,
    onClearFocusTag: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val cacheDataSourceFactory = remember(context) {
        ShortsMediaCache.createDataSourceFactory(context)
    }

    // Saveable state so playback position, speed, quality, framing, and clean HUD survive screen rotation
    var savedShortId by rememberSaveable { mutableStateOf<String?>(null) }
    var savedPositionMs by rememberSaveable { mutableLongStateOf(0L) }
    var isMuted by rememberSaveable { mutableStateOf(false) }
    var isZoomFill by rememberSaveable { mutableStateOf(false) } // RESIZE_MODE_FIT default: full vertical Shorts framing without cropping
    var qualityTierName by rememberSaveable { mutableStateOf(ShortQualityTier.HD_720.name) }
    var lastDefaultAutoScroll by rememberSaveable { mutableStateOf(defaultAutoScroll) }
    var isAutoScrollEnabled by rememberSaveable { mutableStateOf(defaultAutoScroll) }
    var playbackSpeed by rememberSaveable { mutableFloatStateOf(1.0f) }
    var isCleanMode by rememberSaveable { mutableStateOf(false) }
    var isUserPaused by rememberSaveable { mutableStateOf(false) }

    val qualityTier = remember(qualityTierName) {
        ShortQualityTier.entries.firstOrNull { it.name == qualityTierName } ?: ShortQualityTier.HD_720
    }

    LaunchedEffect(defaultAutoScroll) {
        if (defaultAutoScroll != lastDefaultAutoScroll) {
            isAutoScrollEnabled = defaultAutoScroll
            lastDefaultAutoScroll = defaultAutoScroll
        }
    }

    var readyShortIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var bufferingShortIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var errorByShortId by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var preparedVersion by remember { mutableIntStateOf(0) }
    var showTapPlayBadge by remember { mutableStateOf(false) }
    var showDoubleTapLikeBurst by remember { mutableStateOf(false) }
    var clipEndedTick by remember { mutableIntStateOf(0) }
    var commentsSheetVideo by remember { mutableStateOf<VideoSummary?>(null) }
    var descriptionSheetDetail by remember { mutableStateOf<Pair<VideoSummary, StreamDetail?>?>(null) }

    val playerPool = remember(context, cacheDataSourceFactory) {
        ShortPlayerPool(
            context = context,
            dataSourceFactory = cacheDataSourceFactory,
            onBufferingChanged = { shortId, buffering ->
                bufferingShortIds = if (buffering) bufferingShortIds + shortId else bufferingShortIds - shortId
            },
            onReady = { shortId, _ ->
                readyShortIds = readyShortIds + shortId
                bufferingShortIds = bufferingShortIds - shortId
                if (errorByShortId.containsKey(shortId)) {
                    errorByShortId = errorByShortId - shortId
                }
            },
            onEnded = { shortId ->
                if (savedShortId == shortId) {
                    clipEndedTick++
                }
            },
            onError = { shortId, message ->
                bufferingShortIds = bufferingShortIds - shortId
                errorByShortId = errorByShortId + (shortId to message)
            }
        )
    }

    LaunchedEffect(qualityTier) {
        playerPool.updateTrackConstraints(qualityTier)
    }

    DisposableEffect(playerPool) {
        onDispose {
            val activeId = savedShortId
            val pos = activeId?.let { id ->
                runCatching { playerPool.get(id)?.currentPosition?.coerceAtLeast(0L) }.getOrNull()
            } ?: 0L
            if (pos > 0L) savedPositionMs = pos
            playerPool.releaseAll()
        }
    }

    DisposableEffect(lifecycleOwner, playerPool, isScreenActive, isUserPaused) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    val activeId = savedShortId
                    val pos = activeId?.let { id ->
                        runCatching { playerPool.get(id)?.currentPosition?.coerceAtLeast(0L) }.getOrNull()
                    } ?: 0L
                    if (pos > 0L) savedPositionMs = pos
                    playerPool.pauseAll()
                }
                Lifecycle.Event.ON_RESUME -> {
                    val activeId = savedShortId
                    val player = activeId?.let { playerPool.get(it) }
                    if (isScreenActive && !isUserPaused && activeId != null && player != null && playerPool.isPrepared(activeId)) {
                        onPauseMainPlayback()
                        runCatching {
                            player.playWhenReady = true
                            player.play()
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(showTapPlayBadge) {
        if (showTapPlayBadge) {
            delay(650L)
            showTapPlayBadge = false
        }
    }

    LaunchedEffect(showDoubleTapLikeBurst) {
        if (showDoubleTapLikeBurst) {
            delay(750L)
            showDoubleTapLikeBurst = false
        }
    }

    LaunchedEffect(isScreenActive) {
        val activeId = savedShortId
        val activePlayer = activeId?.let { playerPool.get(it) }
        if (!isScreenActive) {
            val pos = activePlayer?.let { p ->
                runCatching { p.currentPosition.coerceAtLeast(0L) }.getOrNull()
            } ?: 0L
            if (pos > 0L) savedPositionMs = pos
            playerPool.pauseAll()
        } else if (activeId != null && activePlayer != null && playerPool.isPrepared(activeId) && !isUserPaused) {
            onPauseMainPlayback()
            runCatching {
                activePlayer.playWhenReady = true
                activePlayer.play()
            }
        }
    }

    val nextSpeed = remember(playbackSpeed) {
        nextShortSpeed(playbackSpeed)
    }

    val deduplicatedVideos = remember(shortsState) {
        (shortsState as? FeedUiState.Success)?.videos?.distinctBy { it.id }.orEmpty()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        when (shortsState) {
            FeedUiState.Loading -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
                    Text(
                        text = if (focusTag != null) "Loading #$focusTag Shorts..." else "Loading Shorts...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            is FeedUiState.Error -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Whatshot,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = shortsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Button(
                        onClick = onRefresh,
                        shape = RectangleShape,
                        modifier = Modifier.testTag("shorts_retry_button")
                    ) {
                        Text("Retry Shorts")
                    }
                }
            }

            is FeedUiState.Success -> {
                val videos = deduplicatedVideos
                if (videos.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "No Shorts available right now.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                        Button(
                            onClick = onRefresh,
                            shape = RectangleShape,
                            modifier = Modifier.testTag("shorts_empty_refresh_button")
                        ) {
                            Text("Shuffle Shorts")
                        }
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { videos.size })
                    val currentPage = pagerState.currentPage.coerceIn(0, videos.lastIndex)
                    val currentVideo = videos.getOrNull(currentPage)
                    val nextVideo = videos.getOrNull(currentPage + 1)

                    var lastHandledShuffleToken by remember { mutableLongStateOf(shuffleToken) }
                    LaunchedEffect(shuffleToken) {
                        if (shuffleToken != lastHandledShuffleToken && videos.isNotEmpty()) {
                            lastHandledShuffleToken = shuffleToken
                            savedShortId = videos.first().id
                            savedPositionMs = 0L
                            isUserPaused = false
                            readyShortIds = emptySet()
                            bufferingShortIds = emptySet()
                            errorByShortId = emptyMap()
                            playerPool.pauseAll()
                            playerPool.trimToWindow(emptySet())
                            preparedVersion++
                            pagerState.scrollToPage(0)
                        }
                    }

                    LaunchedEffect(clipEndedTick) {
                        if (clipEndedTick > 0 && isAutoScrollEnabled && isScreenActive) {
                            val next = currentPage + 1
                            if (next < videos.size) {
                                pagerState.animateScrollToPage(next)
                            }
                        }
                    }

                    // Trigger pagination cleanly before reaching the tail of the list
                    LaunchedEffect(currentPage, videos.size, isScreenActive) {
                        if (isScreenActive && videos.isNotEmpty() && currentPage >= (videos.size - 3).coerceAtLeast(0)) {
                            onLoadMore()
                        }
                    }

                    // Single active player + windowed cleanup (currentPage + nextPage)
                    LaunchedEffect(currentVideo?.id, nextVideo?.id, isScreenActive, qualityTier) {
                        val activeVideo = currentVideo ?: return@LaunchedEffect
                        val keepWindowIds = setOfNotNull(activeVideo.id, nextVideo?.id)
                        playerPool.pauseAllExcept(activeVideo.id)
                        val evicted = playerPool.trimToWindow(keepWindowIds)
                        if (evicted.isNotEmpty()) {
                            val evictedSet = evicted.toSet()
                            readyShortIds = readyShortIds - evictedSet
                            bufferingShortIds = bufferingShortIds - evictedSet
                            errorByShortId = errorByShortId - evictedSet
                            preparedVersion++
                        }

                        if (!isScreenActive) return@LaunchedEffect

                        onPauseMainPlayback()
                        onMarkShortSeen(activeVideo)

                        val isRestoringSameClip = savedShortId == activeVideo.id
                        val resumePositionMs = if (isRestoringSameClip) savedPositionMs.coerceAtLeast(0L) else 0L
                        if (!isRestoringSameClip) {
                            savedShortId = activeVideo.id
                            savedPositionMs = 0L
                            isUserPaused = false
                        }

                        if (playerPool.isPrepared(activeVideo.id)) {
                            val existingPlayer = playerPool.get(activeVideo.id)
                            if (existingPlayer != null) {
                                val shouldPlay = !isUserPaused && !pagerState.isScrollInProgress
                                runCatching {
                                    existingPlayer.volume = if (isMuted) 0f else 1f
                                    existingPlayer.setPlaybackSpeed(playbackSpeed)
                                    existingPlayer.repeatMode = if (isAutoScrollEnabled) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
                                    existingPlayer.playWhenReady = shouldPlay
                                    if (shouldPlay) existingPlayer.play() else existingPlayer.pause()
                                }
                                preparedVersion++
                                return@LaunchedEffect
                            }
                        }

                        bufferingShortIds = bufferingShortIds + activeVideo.id
                        val detailResult = detailCache[activeVideo.url]?.let { Result.success(it) }
                            ?: runCatching { onResolveStreamDetail(activeVideo) }.getOrElse { Result.failure(it) }

                        detailResult.onSuccess { detail ->
                            if (videos.getOrNull(pagerState.currentPage)?.id != activeVideo.id) return@onSuccess
                            val orderedFormats = selectOrderedShortFormats(detail, qualityTier)
                            if (orderedFormats.isEmpty()) {
                                bufferingShortIds = bufferingShortIds - activeVideo.id
                                errorByShortId = errorByShortId + (activeVideo.id to "No playable video stream for this Short")
                                return@onSuccess
                            }
                            errorByShortId = errorByShortId - activeVideo.id
                            val shouldPlay = isScreenActive && !isUserPaused && !pagerState.isScrollInProgress
                            val prepared = playerPool.prepareIfNeeded(
                                shortId = activeVideo.id,
                                orderedFormats = orderedFormats,
                                qualityTier = qualityTier,
                                resumePositionMs = resumePositionMs,
                                playWhenReady = shouldPlay,
                                muted = isMuted,
                                speed = playbackSpeed,
                                repeatOne = !isAutoScrollEnabled
                            )
                            if (prepared == null) {
                                bufferingShortIds = bufferingShortIds - activeVideo.id
                                errorByShortId = errorByShortId + (activeVideo.id to "Unable to initialize Short stream")
                                return@onSuccess
                            }
                            if (shouldPlay) {
                                runCatching { prepared.play() }
                            } else {
                                runCatching { prepared.pause() }
                            }
                            preparedVersion++
                        }.onFailure { err ->
                            bufferingShortIds = bufferingShortIds - activeVideo.id
                            errorByShortId = errorByShortId + (
                                activeVideo.id to (err.localizedMessage ?: "Failed to load Short")
                            )
                        }
                    }

                    // Delay 1-ahead preload cleanly so fast flicks do NOT download streams for skipped Shorts
                    LaunchedEffect(
                        currentVideo?.id,
                        nextVideo?.id,
                        readyShortIds.contains(currentVideo?.id),
                        detailCache[nextVideo?.url],
                        isScreenActive,
                        pagerState.isScrollInProgress,
                        qualityTier
                    ) {
                        val activeVideo = currentVideo ?: return@LaunchedEffect
                        val upcoming = nextVideo ?: return@LaunchedEffect
                        if (!isScreenActive || pagerState.isScrollInProgress) return@LaunchedEffect
                        val currentResolved = readyShortIds.contains(activeVideo.id) ||
                            errorByShortId.containsKey(activeVideo.id)
                        if (!currentResolved) return@LaunchedEffect

                        delay(450L)
                        if (!isScreenActive || pagerState.isScrollInProgress) return@LaunchedEffect

                        onPrefetchStreamDetail(upcoming)
                        if (playerPool.isPrepared(upcoming.id)) return@LaunchedEffect
                        val nextDetail = detailCache[upcoming.url] ?: return@LaunchedEffect
                        val orderedFormats = selectOrderedShortFormats(nextDetail, qualityTier)
                        if (orderedFormats.isEmpty()) return@LaunchedEffect
                        playerPool.prepareIfNeeded(
                            shortId = upcoming.id,
                            orderedFormats = orderedFormats,
                            qualityTier = qualityTier,
                            resumePositionMs = 0L,
                            playWhenReady = false,
                            muted = true,
                            speed = playbackSpeed,
                            repeatOne = !isAutoScrollEnabled
                        )
                        preparedVersion++
                    }

                    // Sync play/pause, scroll-drag pause, mute, speed, and repeat mode cleanly for the single active player
                    val shouldPlayCurrent = isScreenActive && !isUserPaused && !pagerState.isScrollInProgress
                    LaunchedEffect(
                        currentVideo?.id,
                        shouldPlayCurrent,
                        isMuted,
                        playbackSpeed,
                        isAutoScrollEnabled,
                        preparedVersion
                    ) {
                        val activeId = currentVideo?.id ?: return@LaunchedEffect
                        playerPool.pauseAllExcept(activeId)
                        val active = playerPool.get(activeId) ?: return@LaunchedEffect
                        runCatching {
                            active.volume = if (isMuted) 0f else 1f
                            active.setPlaybackSpeed(playbackSpeed)
                            active.repeatMode = if (isAutoScrollEnabled) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
                            if (playerPool.isPrepared(activeId)) {
                                active.playWhenReady = shouldPlayCurrent
                                if (shouldPlayCurrent) {
                                    onPauseMainPlayback()
                                    active.play()
                                } else {
                                    active.pause()
                                }
                            }
                        }
                    }

                    // Enforce authentic vertical 9:16 portrait stage on wider/tablet screens while filling portrait phones edge-to-edge
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val isWideStage = maxWidth > maxHeight * 0.72f
                        val stageModifier = if (isWideStage) {
                            val portraitWidth = (maxHeight * 9f / 16f).coerceIn(340.dp, maxWidth)
                            Modifier
                                .width(portraitWidth)
                                .fillMaxHeight()
                        } else {
                            Modifier.fillMaxSize()
                        }

                        Box(modifier = stageModifier.background(Color.Black)) {
                            VerticalPager(
                                state = pagerState,
                                beyondViewportPageCount = 1,
                                key = { index -> videos.getOrNull(index)?.id ?: "short_idx_$index" },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("shorts_vertical_pager")
                            ) { pageIndex ->
                                val video = videos.getOrNull(pageIndex) ?: return@VerticalPager
                                val isCurrentPage = pageIndex == currentPage
                                val detail = detailCache[video.url]
                                val isLiked = likedUrls.contains(video.url)
                                val resolvedChannelUrl = detail?.channelUrl?.takeIf { it.isNotBlank() } ?: video.channelUrl
                                val resolvedChannelName = detail?.channelName?.takeIf { it.isNotBlank() } ?: video.channelName
                                val isSubscribed = resolvedChannelUrl.isNotBlank() && subscribedUrls.contains(resolvedChannelUrl)
                                val isDownloaded = downloadedUrls.contains(video.url)
                                val displayTags = remember(detail?.tags, video.matchedTags) {
                                    (detail?.tags.orEmpty() + video.matchedTags)
                                        .map { it.trim().removePrefix("#") }
                                        .filter { it.isNotBlank() }
                                        .distinct()
                                        .take(5)
                                }
                                var isTitleExpanded by remember(video.id) { mutableStateOf(false) }

                                // Safe unconditional lookups (no remember inside conditional branches)
                                val activePlayer = if (isCurrentPage) playerPool.get(video.id) else null
                                val isCurrentPrepared = isCurrentPage && playerPool.isPrepared(video.id)
                                val isCurrentReady = readyShortIds.contains(video.id)
                                val isCurrentBuffering = isCurrentPage && bufferingShortIds.contains(video.id)
                                val currentStreamError = errorByShortId[video.id]

                                val thumbnailRequest = remember(video.thumbnailUrl, context) {
                                    ImageRequest.Builder(context)
                                        .data(video.thumbnailUrl)
                                        .size(720, 1280)
                                        .crossfade(false)
                                        .allowHardware(true)
                                        .build()
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black)
                                        .pointerInput(video.id, isLiked, displayTags) {
                                            detectTapGestures(
                                                onTap = {
                                                    if (!isCurrentPage) return@detectTapGestures
                                                    val p = playerPool.get(video.id)
                                                    if (p != null) {
                                                        val currentlyPlaying = runCatching { p.isPlaying }.getOrDefault(false)
                                                        if (currentlyPlaying) {
                                                            runCatching {
                                                                p.playWhenReady = false
                                                                p.pause()
                                                            }
                                                            isUserPaused = true
                                                        } else {
                                                            onPauseMainPlayback()
                                                            isUserPaused = false
                                                            runCatching {
                                                                p.playWhenReady = true
                                                                p.play()
                                                            }
                                                        }
                                                        showTapPlayBadge = true
                                                    }
                                                },
                                                onDoubleTap = {
                                                    if (!isCurrentPage) return@detectTapGestures
                                                    showDoubleTapLikeBurst = true
                                                    if (!isLiked) {
                                                        onToggleLike(video, displayTags)
                                                    }
                                                }
                                            )
                                        }
                                ) {
                                    if (isCurrentPage && activePlayer != null && isCurrentPrepared && currentStreamError == null) {
                                        AndroidView(
                                            factory = { ctx ->
                                                (LayoutInflater.from(ctx).inflate(
                                                    R.layout.yt_shorts_player_view,
                                                    FrameLayout(ctx),
                                                    false
                                                ) as PlayerView).apply {
                                                    player = activePlayer
                                                    keepScreenOn = isScreenActive && !isUserPaused
                                                    resizeMode = if (isZoomFill) {
                                                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                                    } else {
                                                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                                                    }
                                                }
                                            },
                                            update = { view ->
                                                val safePlayer = playerPool.get(video.id)
                                                if (view.player !== safePlayer) {
                                                    view.player = safePlayer
                                                }
                                                val desiredKeepOn = isScreenActive && !isUserPaused && safePlayer != null
                                                if (view.keepScreenOn != desiredKeepOn) {
                                                    view.keepScreenOn = desiredKeepOn
                                                }
                                                val desiredResize = if (isZoomFill) {
                                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                                } else {
                                                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                                                }
                                                if (view.resizeMode != desiredResize) {
                                                    view.resizeMode = desiredResize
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

                                    if (!isCurrentPage || !isCurrentReady || !isCurrentPrepared || currentStreamError != null) {
                                        if (video.thumbnailUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = thumbnailRequest,
                                                contentDescription = video.title,
                                                contentScale = if (isZoomFill) ContentScale.Crop else ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }

                                    if (!isCleanMode) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(112.dp)
                                                .align(Alignment.TopCenter)
                                                .background(ShortsTopScrimBrush)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(264.dp)
                                                .align(Alignment.BottomCenter)
                                                .background(ShortsBottomScrimBrush)
                                        )
                                    }

                                    if (isCurrentPage && isCurrentBuffering && currentStreamError == null) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 3.dp,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(38.dp)
                                        )
                                    }

                                    if (isCurrentPage && currentStreamError != null) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.82f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .padding(24.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = currentStreamError,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = Color.White
                                                )
                                                Button(
                                                    onClick = {
                                                        errorByShortId = errorByShortId - video.id
                                                        readyShortIds = readyShortIds - video.id
                                                        bufferingShortIds = bufferingShortIds + video.id
                                                        playerPool.invalidatePrepared(video.id)
                                                        scope.launch {
                                                            val res = runCatching { onResolveStreamDetail(video) }
                                                                .getOrElse { Result.failure(it) }
                                                            res.onSuccess { d ->
                                                                val formats = selectOrderedShortFormats(d, qualityTier)
                                                                if (formats.isNotEmpty()) {
                                                                    val p = playerPool.prepareIfNeeded(
                                                                        shortId = video.id,
                                                                        orderedFormats = formats,
                                                                        qualityTier = qualityTier,
                                                                        resumePositionMs = 0L,
                                                                        playWhenReady = isScreenActive && !isUserPaused,
                                                                        muted = isMuted,
                                                                        speed = playbackSpeed,
                                                                        repeatOne = !isAutoScrollEnabled
                                                                    )
                                                                    if (p != null) {
                                                                        if (isScreenActive && !isUserPaused) runCatching { p.play() }
                                                                        preparedVersion++
                                                                    } else {
                                                                        bufferingShortIds = bufferingShortIds - video.id
                                                                        errorByShortId = errorByShortId + (video.id to "Unable to play stream")
                                                                    }
                                                                } else {
                                                                    bufferingShortIds = bufferingShortIds - video.id
                                                                    errorByShortId = errorByShortId + (video.id to "No playable video stream")
                                                                }
                                                            }.onFailure { err ->
                                                                bufferingShortIds = bufferingShortIds - video.id
                                                                errorByShortId = errorByShortId + (
                                                                    video.id to (err.localizedMessage ?: "Failed to retry")
                                                                )
                                                            }
                                                        }
                                                    },
                                                    shape = RectangleShape
                                                ) {
                                                    Text("Retry")
                                                }
                                            }
                                        }
                                    }

                                    // Center play/pause badge on tap
                                    AnimatedVisibility(
                                        visible = isCurrentPage && (showTapPlayBadge || isUserPaused),
                                        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.82f),
                                        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.82f),
                                        modifier = Modifier.align(Alignment.Center)
                                    ) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.55f),
                                            shape = CircleShape,
                                            modifier = Modifier.size(64.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isUserPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                                    contentDescription = if (isUserPaused) "Paused" else "Playing",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(34.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Double-tap animated heart burst
                                    AnimatedVisibility(
                                        visible = isCurrentPage && showDoubleTapLikeBurst,
                                        enter = fadeIn(tween(120)) + scaleIn(
                                            initialScale = 0.5f,
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                        ),
                                        exit = fadeOut(tween(240)) + scaleOut(targetScale = 1.25f),
                                        modifier = Modifier.align(Alignment.Center)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Favorite,
                                            contentDescription = "Liked Short",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(88.dp)
                                        )
                                    }

                                    // Right-hand YouTube Shorts vertical action rail
                                    AnimatedVisibility(
                                        visible = !isCleanMode,
                                        enter = fadeIn(tween(160)),
                                        exit = fadeOut(tween(160)),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 8.dp, bottom = 52.dp)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val likeLabel = when {
                                                isLiked -> "Liked"
                                                detail != null && detail.likeCount >= 0L -> Formatters.formatCount(detail.likeCount)
                                                else -> "Like"
                                            }
                                            ShortsRailButton(
                                                icon = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                                label = likeLabel,
                                                tint = if (isLiked) MaterialTheme.colorScheme.primary else Color.White,
                                                animatePop = isLiked,
                                                onClick = { onToggleLike(video, displayTags) },
                                                testTag = "shorts_like_button"
                                            )
                                            ShortsRailButton(
                                                icon = Icons.Outlined.ChatBubbleOutline,
                                                label = "Comments",
                                                tint = Color.White,
                                                onClick = {
                                                    commentsSheetVideo = video
                                                    onOpenComments(video.url)
                                                },
                                                testTag = "shorts_comments_button"
                                            )
                                            ShortsRailButton(
                                                icon = Icons.Filled.Share,
                                                label = "Share",
                                                tint = Color.White,
                                                onClick = { onShareShort(video) },
                                                testTag = "shorts_share_button"
                                            )
                                            ShortsRailButton(
                                                icon = Icons.Filled.WatchLater,
                                                label = "Watch Later",
                                                tint = Color.White,
                                                onClick = { onQuickWatchLater(video) },
                                                testTag = "shorts_watch_later_button"
                                            )
                                            ShortsRailButton(
                                                icon = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                                label = if (isDownloaded) "Saved" else "Download",
                                                tint = if (isDownloaded) Color(0xFF6EE7B7) else Color.White,
                                                onClick = { onDownloadShort(video, detail) },
                                                testTag = "shorts_download_button"
                                            )
                                        }
                                    }

                                    // Bottom-left creator channel, subscribe, title/description & clickable #tag chips
                                    AnimatedVisibility(
                                        visible = !isCleanMode,
                                        enter = fadeIn(tween(160)),
                                        exit = fadeOut(tween(160)),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 80.dp, bottom = 46.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier
                                                        .weight(1f, fill = false)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable(enabled = resolvedChannelUrl.isNotBlank()) {
                                                            playerPool.pauseAll()
                                                            onOpenChannel(resolvedChannelName, resolvedChannelUrl)
                                                        }
                                                        .padding(vertical = 2.dp)
                                                ) {
                                                    Surface(
                                                        modifier = Modifier.size(34.dp),
                                                        shape = CircleShape,
                                                        color = Color.White.copy(alpha = 0.16f),
                                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            val avatar = detail?.channelAvatarUrl?.takeIf { it.isNotBlank() }
                                                                ?: video.channelAvatarUrl
                                                            if (avatar.isNotBlank()) {
                                                                val avatarReq = remember(avatar, context) {
                                                                    ImageRequest.Builder(context)
                                                                        .data(avatar)
                                                                        .size(128, 128)
                                                                        .crossfade(false)
                                                                        .build()
                                                                }
                                                                AsyncImage(
                                                                    model = avatarReq,
                                                                    contentDescription = resolvedChannelName,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize()
                                                                )
                                                            } else {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Person,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = "@${resolvedChannelName.ifBlank { "Creator" }}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                if (resolvedChannelUrl.isNotBlank()) {
                                                    Surface(
                                                        onClick = { onToggleSubscribe(video, detail) },
                                                        color = if (isSubscribed) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primary,
                                                        shape = RoundedCornerShape(18.dp),
                                                        modifier = Modifier
                                                            .defaultMinSize(minHeight = 34.dp)
                                                            .testTag("shorts_subscribe_button")
                                                    ) {
                                                        Text(
                                                            text = if (isSubscribed) "Subscribed" else "Subscribe",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = Color.White,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = video.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White,
                                                maxLines = if (isTitleExpanded) 5 else 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.clickable { isTitleExpanded = !isTitleExpanded }
                                            )

                                            val cleanDesc = remember(detail?.description) {
                                                detail?.description?.let { Formatters.cleanDescription(it) }.orEmpty()
                                            }
                                            if (cleanDesc.isNotBlank()) {
                                                Text(
                                                    text = "Description • ${cleanDesc.replace('\n', ' ')}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.78f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .clickable { descriptionSheetDetail = video to detail }
                                                        .padding(vertical = 2.dp)
                                                        .testTag("shorts_description_button")
                                                )
                                            }

                                            if (displayTags.isNotEmpty()) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    displayTags.forEach { tag ->
                                                        Surface(
                                                            onClick = { onSelectTag(tag) },
                                                            color = Color.White.copy(alpha = 0.16f),
                                                            shape = RoundedCornerShape(14.dp),
                                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                                                        ) {
                                                            Text(
                                                                text = "#$tag",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color.White,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Isolated interactive Shorts scrubber so position polling never recomposes the pager or video surface
                                    if (isCurrentPage && !isCleanMode) {
                                        ShortsScrubberOverlay(
                                            videoId = video.id,
                                            player = activePlayer,
                                            isPlayerPrepared = isCurrentPrepared,
                                            fallbackDurationMs = (video.durationSeconds * 1000L).coerceAtLeast(1000L),
                                            viewCount = video.viewCount,
                                            isBuffering = isCurrentBuffering,
                                            isVideoReady = isCurrentReady,
                                            isScreenActive = isScreenActive,
                                            onSavePosition = { pos -> savedPositionMs = pos },
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            if (isLoadingMore && currentPage >= videos.lastIndex) {
                                LinearProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = Color.Transparent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isRefreshing) {
            LinearProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.White.copy(alpha = 0.15f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.TopCenter)
            )
        }

        // Top HUD: Tag/Audio Indicator + YouTube Plus Quick Controls OR minimal Restore HUD button
        if (isCleanMode) {
            Surface(
                color = Color.Black.copy(alpha = 0.42f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                IconButton(
                    onClick = { isCleanMode = false },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("shorts_restore_hud_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = "Show Shorts controls",
                        tint = Color.White
                    )
                }
            }
        } else {
            val activeCurrentVideo = deduplicatedVideos.firstOrNull {
                it.id == savedShortId
            } ?: deduplicatedVideos.firstOrNull()

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!focusTag.isNullOrBlank()) {
                            Surface(
                                onClick = onClearFocusTag,
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("shorts_clear_tag_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "#$focusTag",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear tag filter",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = Color.Black.copy(alpha = 0.48f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Whatshot,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Shorts",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Audio / Sound indicator chip (tap to toggle mute)
                        Surface(
                            onClick = { isMuted = !isMuted },
                            color = Color.Black.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isMuted) Color(0xFFFCA5A5).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.testTag("shorts_mute_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isMuted) "Unmute audio" else "Mute audio",
                                    tint = if (isMuted) Color(0xFFFCA5A5) else Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isMuted) "Muted" else "Sound",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.48f),
                            shape = CircleShape
                        ) {
                            IconButton(
                                onClick = { isCleanMode = true },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("shorts_clean_mode_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VisibilityOff,
                                    contentDescription = "Hide Shorts HUD",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.48f),
                            shape = CircleShape
                        ) {
                            IconButton(
                                onClick = {
                                    if (!isRefreshing) onRefresh()
                                },
                                enabled = !isRefreshing,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("shorts_refresh_button")
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Shuffle,
                                        contentDescription = "Shuffle and refresh Shorts",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // YT+ Quick Enhancement Pill Row (Quality, Speed, Loop/Auto-Scroll, Fit/Fill, Playlist, Full Player)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShortsPlusPill(
                        icon = Icons.Filled.HighQuality,
                        label = qualityTier.label,
                        isActive = qualityTier != ShortQualityTier.HD_720,
                        onClick = {
                            val nextTier = nextShortQuality(qualityTier)
                            qualityTierName = nextTier.name
                            val activeId = activeCurrentVideo?.id
                            if (activeId != null) {
                                val currentPos = runCatching {
                                    playerPool.get(activeId)?.currentPosition?.coerceAtLeast(0L)
                                }.getOrNull() ?: 0L
                                if (currentPos > 0L) savedPositionMs = currentPos
                                readyShortIds = readyShortIds - activeId
                                playerPool.invalidatePrepared(activeId)
                                preparedVersion++
                            }
                        },
                        testTag = "shorts_quality_button"
                    )
                    ShortsPlusPill(
                        icon = Icons.Filled.Speed,
                        label = "${playbackSpeed}x",
                        isActive = playbackSpeed != 1.0f,
                        onClick = { playbackSpeed = nextSpeed },
                        testTag = "shorts_speed_button"
                    )
                    ShortsPlusPill(
                        icon = if (isAutoScrollEnabled) Icons.AutoMirrored.Filled.PlaylistPlay else Icons.Filled.RepeatOne,
                        label = if (isAutoScrollEnabled) "Auto-Next" else "Loop",
                        isActive = isAutoScrollEnabled,
                        onClick = { isAutoScrollEnabled = !isAutoScrollEnabled },
                        testTag = "shorts_autoscroll_button"
                    )
                    ShortsPlusPill(
                        icon = if (isZoomFill) Icons.Filled.Fullscreen else Icons.Filled.FitScreen,
                        label = if (isZoomFill) "Fill" else "Fit",
                        isActive = isZoomFill,
                        onClick = { isZoomFill = !isZoomFill },
                        testTag = "shorts_resize_button"
                    )
                    if (activeCurrentVideo != null) {
                        ShortsPlusPill(
                            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                            label = "Playlist",
                            isActive = false,
                            onClick = { onAddToPlaylist(activeCurrentVideo) },
                            testTag = "shorts_playlist_button"
                        )
                        ShortsPlusPill(
                            icon = Icons.Filled.OpenInFull,
                            label = "Player",
                            isActive = false,
                            onClick = {
                                playerPool.pauseAll()
                                onOpenInFullPlayer(activeCurrentVideo)
                            },
                            testTag = "shorts_open_player_button"
                        )
                    }
                }
            }
        }
    }

    commentsSheetVideo?.let { targetVideo ->
        ShortsCommentsBottomSheet(
            video = targetVideo,
            commentsState = commentsState,
            onRetry = { onOpenComments(targetVideo.url) },
            onDismiss = {
                commentsSheetVideo = null
                onCloseComments()
            }
        )
    }

    descriptionSheetDetail?.let { (video, detail) ->
        ShortsDescriptionBottomSheet(
            video = video,
            detail = detail,
            onSelectTag = { tag ->
                descriptionSheetDetail = null
                onSelectTag(tag)
            },
            onDismiss = { descriptionSheetDetail = null }
        )
    }
}

@Composable
private fun ShortsScrubberOverlay(
    videoId: String,
    player: ExoPlayer?,
    isPlayerPrepared: Boolean,
    fallbackDurationMs: Long,
    viewCount: Long,
    isBuffering: Boolean,
    isVideoReady: Boolean,
    isScreenActive: Boolean,
    onSavePosition: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var positionMs by remember(videoId) { mutableLongStateOf(0L) }
    var durationMs by remember(videoId, fallbackDurationMs) { mutableLongStateOf(fallbackDurationMs) }
    var isScrubbing by remember(videoId) { mutableStateOf(false) }
    var scrubPosMs by remember(videoId) { mutableLongStateOf(0L) }

    LaunchedEffect(videoId, player, isPlayerPrepared, isScreenActive) {
        if (player == null || !isPlayerPrepared || !isScreenActive) return@LaunchedEffect
        while (true) {
            if (!isScrubbing) {
                val pos = runCatching { player.currentPosition.coerceAtLeast(0L) }.getOrNull()
                if (pos != null) {
                    positionMs = pos
                    if (pos > 0L) onSavePosition(pos)
                }
                val d = runCatching { player.duration }.getOrNull() ?: 0L
                if (d > 0L) durationMs = d
            }
            delay(250L)
        }
    }

    val effectiveDuration = durationMs.coerceAtLeast(1000L)
    val displayPos = if (isScrubbing) scrubPosMs else positionMs

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${Formatters.formatMillis(displayPos)} / ${Formatters.formatMillis(effectiveDuration)}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f)
            )
            if (viewCount >= 0L) {
                Text(
                    text = Formatters.formatCount(viewCount, "views"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
        if (isBuffering && !isVideoReady) {
            LinearProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )
        } else {
            Slider(
                value = (displayPos.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f),
                onValueChange = { fraction ->
                    isScrubbing = true
                    scrubPosMs = (fraction * effectiveDuration).toLong()
                },
                onValueChangeFinished = {
                    if (player != null && isPlayerPrepared) {
                        runCatching { player.seekTo(scrubPosMs) }
                    }
                    positionMs = scrubPosMs
                    onSavePosition(scrubPosMs)
                    isScrubbing = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            )
        }
    }
}

@Composable
private fun ShortsPlusPill(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.48f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (isActive) 0.65f else 0.24f)),
        modifier = Modifier
            .defaultMinSize(minHeight = 32.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ShortsRailButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    animatePop: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(animatePop) {
        if (animatePop) {
            scale.animateTo(1.22f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy))
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag(testTag)
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.42f),
            shape = CircleShape,
            modifier = Modifier
                .size(40.dp)
                .scale(scale.value)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShortsCommentsBottomSheet(
    video: VideoSummary,
    commentsState: CommentsUiState,
    onRetry: () -> Unit,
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
                .heightIn(min = 260.dp, max = 520.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val countText = when (commentsState) {
                    is CommentsUiState.Ready -> {
                        val total = commentsState.bundle.totalCount
                        if (total >= 0) "Comments (${Formatters.formatCount(total.toLong())})" else "Comments"
                    }
                    else -> "Comments"
                }
                Text(
                    text = countText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close comments")
                }
            }
            Text(
                text = video.title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (commentsState) {
                CommentsUiState.Idle, CommentsUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.5.dp)
                    }
                }
                is CommentsUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = commentsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onRetry, shape = RectangleShape) {
                            Text("Retry")
                        }
                    }
                }
                is CommentsUiState.Ready -> {
                    val bundle = commentsState.bundle
                    if (bundle.isDisabled) {
                        Text(
                            text = "Comments are turned off for this Short.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else if (bundle.comments.isEmpty()) {
                        Text(
                            text = "No comments yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(bundle.comments, key = { it.id }) { comment ->
                                CommentItemRow(comment)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentItemRow(comment: VideoCommentItem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            modifier = Modifier.size(32.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (comment.authorAvatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = comment.authorAvatarUrl,
                        contentDescription = comment.authorName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (comment.isPinned) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = "Pinned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = comment.authorName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (comment.publishedText.isNotBlank()) {
                    Text(
                        text = comment.publishedText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = comment.text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (comment.likeCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ThumbUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = Formatters.formatCount(comment.likeCount.toLong()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (comment.isHeartedByCreator) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Hearted by creator",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                }
                if (comment.replyCount > 0) {
                    Text(
                        text = "${comment.replyCount} replies",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShortsDescriptionBottomSheet(
    video: VideoSummary,
    detail: StreamDetail?,
    onSelectTag: (String) -> Unit,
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
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Description",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close description")
                }
            }
            Text(
                text = video.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            val meta = buildList {
                if (video.channelName.isNotBlank()) add(video.channelName)
                if ((detail?.viewCount ?: video.viewCount) >= 0L) {
                    add(Formatters.formatCount(detail?.viewCount ?: video.viewCount, "views"))
                }
                if (!detail?.uploadDateText.isNullOrBlank()) add(detail!!.uploadDateText)
            }.joinToString(" • ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val descText = Formatters.cleanDescription(detail?.description.orEmpty())
            Text(
                text = descText.ifBlank { "No description available." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            val tags = (detail?.tags.orEmpty() + video.matchedTags)
                .map { it.trim().removePrefix("#") }
                .filter { it.isNotBlank() }
                .distinct()
                .take(10)
            if (tags.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.forEach { tag ->
                        Surface(
                            onClick = { onSelectTag(tag) },
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

internal fun nextShortSpeed(currentSpeed: Float): Float = when (currentSpeed) {
    0.5f -> 0.75f
    0.75f -> 1.0f
    1.0f -> 1.25f
    1.25f -> 1.5f
    1.5f -> 2.0f
    else -> 0.5f
}

private fun parseShortResolutionHeight(resolution: String): Int {
    return Regex("^(\\d+)").find(resolution.trim())?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
}

/**
 * Selects high-clarity portrait-friendly streams while avoiding excessive mobile data spikes:
 * - Default HD_720 prioritizes crisp 720p (PROGRESSIVE or ADAPTIVE_MERGED) ahead of blurry 360p progressive
 *   and skips 1440p/2160p 4K streams unless no <=1080p stream exists.
 */
internal fun selectOrderedShortFormats(
    detail: StreamDetail,
    qualityTier: ShortQualityTier = ShortQualityTier.HD_720
): List<StreamFormatOption> {
    val tierTargets = when (qualityTier) {
        ShortQualityTier.HD_720 -> listOf(720, 1080, 480, 360)
        ShortQualityTier.FHD_1080 -> listOf(1080, 720, 480, 360)
        ShortQualityTier.SAVER_480 -> listOf(480, 720, 360)
    }

    val validVideos = detail.videoStreams.filter { it.url.isNotBlank() }
    val ordered = mutableListOf<StreamFormatOption>()

    for (targetRes in tierTargets) {
        val bucket = validVideos
            .filter { parseShortResolutionHeight(it.resolution) == targetRes }
            .sortedWith(
                compareByDescending<StreamFormatOption> { it.kind == StreamKind.PROGRESSIVE }
                    .thenByDescending { it.kind == StreamKind.ADAPTIVE_MERGED }
                    .thenByDescending { it.mimeType.contains("mp4", ignoreCase = true) }
            )
        ordered.addAll(bucket)
    }

    // Add remaining <= 1080p video streams before ever considering 1440p/4K
    val remainingUnder1080 = validVideos
        .filter { opt ->
            val h = parseShortResolutionHeight(opt.resolution)
            h in 1..1080 && opt !in ordered
        }
        .sortedByDescending { parseShortResolutionHeight(it.resolution) }
    ordered.addAll(remainingUnder1080)

    if (detail.hlsUrl.isNotBlank()) {
        ordered.add(
            StreamFormatOption(
                id = "short_hls",
                label = "HLS Auto",
                mimeType = "application/x-mpegURL",
                url = detail.hlsUrl,
                kind = StreamKind.HLS,
                resolution = "Auto"
            )
        )
    }
    if (detail.dashMpdUrl.isNotBlank()) {
        ordered.add(
            StreamFormatOption(
                id = "short_dash",
                label = "DASH Auto",
                mimeType = "application/dash+xml",
                url = detail.dashMpdUrl,
                kind = StreamKind.DASH,
                resolution = "Auto"
            )
        )
    }

    // Fallback to higher-res (>1080p) or audio-only only if no standard streams worked
    val remainingAny = validVideos.filter { it !in ordered }
    ordered.addAll(remainingAny)
    ordered.addAll(detail.audioStreams.filter { it.url.isNotBlank() })

    return ordered.distinctBy { "${it.kind}_${it.url}" }
}

@OptIn(UnstableApi::class)
private fun buildShortMediaSourceSafely(
    format: StreamFormatOption,
    dataSourceFactory: DataSource.Factory
): MediaSource? {
    if (format.url.isBlank()) return null
    return runCatching {
        val primaryItem = MediaItem.Builder()
            .setUri(format.url.toUri())
            .build()
        when (format.kind) {
            StreamKind.ADAPTIVE_MERGED -> {
                val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(primaryItem)
                val audioUrl = format.pairedAudioUrl
                if (!audioUrl.isNullOrBlank()) {
                    val audioItem = MediaItem.Builder().setUri(audioUrl.toUri()).build()
                    val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(audioItem)
                    MergingMediaSource(true, true, videoSource, audioSource)
                } else {
                    videoSource
                }
            }
            StreamKind.HLS, StreamKind.DASH, StreamKind.PROGRESSIVE, StreamKind.AUDIO_ONLY -> {
                DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(primaryItem)
            }
        }
    }.getOrNull()
}
