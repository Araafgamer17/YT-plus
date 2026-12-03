package com.araafgamer17.yt.playback

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.source.SingleSampleMediaSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.araafgamer17.yt.data.local.DownloadedVideoEntity
import com.araafgamer17.yt.data.newpipe.NewPipeRepository
import com.araafgamer17.yt.data.newpipe.OkHttpDownloader
import com.araafgamer17.yt.data.newpipe.StreamDetail
import com.araafgamer17.yt.data.newpipe.StreamFormatOption
import com.araafgamer17.yt.data.newpipe.StreamKind
import com.araafgamer17.yt.data.newpipe.SubtitleTrackOption
import com.araafgamer17.yt.data.newpipe.VideoSummary
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackUiState(
    val activeVideoUrl: String? = null,
    val title: String = "",
    val channelName: String = "",
    val channelUrl: String = "",
    val thumbnailUrl: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val isOfflinePlayback: Boolean = false,
    val isAudioOnlyMode: Boolean = false,
    val isBackgroundPlayForced: Boolean = false,
    val availableSubtitles: List<SubtitleTrackOption> = emptyList(),
    val selectedSubtitleId: String? = null,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val activePlaylistName: String? = null,
    val activePlaylistItems: List<VideoSummary> = emptyList(),
    val activePlaylistIndex: Int = -1,
    val errorMessage: String? = null
)

sealed interface PlaybackTrackEvent {
    data class OnlineDetailLoaded(val detail: StreamDetail, val format: StreamFormatOption) : PlaybackTrackEvent
    data class OfflineSelected(val entity: DownloadedVideoEntity, val audioOnly: Boolean) : PlaybackTrackEvent
    data object ClosedFromNotification : PlaybackTrackEvent
}

@OptIn(UnstableApi::class)
class PlaybackController(
    private val context: Context,
    private val newPipeRepository: NewPipeRepository
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var exoPlayerInstance: ExoPlayer? = null
    private var sessionControllerFuture: ListenableFuture<MediaController>? = null
    private var progressJob: Job? = null
    private var skipJob: Job? = null
    private var fallbackQueue: MutableList<StreamFormatOption> = mutableListOf()

    private var onlineQueue: List<VideoSummary> = emptyList()
    private var onlineQueueIndex: Int = -1
    private var offlineQueue: List<DownloadedVideoEntity> = emptyList()
    private var offlineQueueIndex: Int = -1
    private var preferredQuality: String = "720p"

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private val _playerState = MutableStateFlow<Player?>(null)
    val playerState: StateFlow<Player?> = _playerState.asStateFlow()

    private val _trackEvents = MutableSharedFlow<PlaybackTrackEvent>(extraBufferCapacity = 8)
    val trackEvents = _trackEvents.asSharedFlow()

    private val okHttpDataSourceFactory by lazy {
        OkHttpDataSource.Factory(OkHttpDownloader.sharedClient)
            .setUserAgent(OkHttpDownloader.USER_AGENT)
    }

    private val dataSourceFactory by lazy {
        DefaultDataSource.Factory(context, okHttpDataSourceFactory)
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val p = exoPlayerInstance
            _uiState.update {
                it.copy(
                    isPlaying = isPlaying,
                    positionMs = p?.currentPosition?.coerceAtLeast(0L) ?: it.positionMs,
                    durationMs = p?.duration?.coerceAtLeast(0L) ?: it.durationMs,
                    hasNext = hasNextItem(),
                    hasPrevious = hasPreviousItem()
                )
            }
            if (isPlaying) startProgressTicker() else stopProgressTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val p = exoPlayerInstance
            val buffering = playbackState == Player.STATE_BUFFERING
            val dur = p?.duration?.coerceAtLeast(0L) ?: 0L
            _uiState.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = if (dur > 0) dur else it.durationMs,
                    errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage
                )
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            applySubtitleSelectionToPlayer(exoPlayerInstance ?: return, _uiState.value.selectedSubtitleId)
        }

        override fun onPlayerError(error: PlaybackException) {
            val nextFallback = fallbackQueue.removeFirstOrNull()
            if (nextFallback != null) {
                val state = _uiState.value
                playFormatInternal(
                    videoUrl = state.activeVideoUrl.orEmpty(),
                    format = nextFallback,
                    title = state.title,
                    channelName = state.channelName,
                    channelUrl = state.channelUrl,
                    thumbnailUrl = state.thumbnailUrl,
                    subtitles = state.availableSubtitles,
                    selectedSubtitleId = state.selectedSubtitleId,
                    startPositionMs = state.positionMs
                )
            } else {
                _uiState.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = error.localizedMessage ?: "Stream playback error"
                    )
                }
            }
        }
    }

    fun getOrCreatePlayer(): ExoPlayer {
        exoPlayerInstance?.let { return it }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val player = ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.addListener(playerListener)
        exoPlayerInstance = player
        _playerState.value = player
        return player
    }

    private fun ensureBackgroundMediaSessionStarted() {
        if (sessionControllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        sessionControllerFuture = future
        future.addListener({}, ContextCompat.getMainExecutor(context))
    }

    fun setOnlineQueue(
        current: VideoSummary,
        upNext: List<VideoSummary>,
        qualityPref: String,
        playlistName: String? = null,
        fullPlaylist: List<VideoSummary> = emptyList(),
        startIndex: Int = 0
    ) {
        preferredQuality = qualityPref
        if (fullPlaylist.isNotEmpty()) {
            onlineQueue = fullPlaylist
            onlineQueueIndex = startIndex.coerceIn(0, fullPlaylist.lastIndex)
            _uiState.update {
                it.copy(
                    hasNext = hasNextItem(),
                    hasPrevious = hasPreviousItem(),
                    activePlaylistName = playlistName?.takeIf { n -> n.isNotBlank() } ?: "Playlist",
                    activePlaylistItems = fullPlaylist,
                    activePlaylistIndex = onlineQueueIndex
                )
            }
        } else {
            val combined = buildList {
                add(current)
                upNext.forEach { item ->
                    if (item.url != current.url) add(item)
                }
            }
            onlineQueue = combined
            onlineQueueIndex = 0
            _uiState.update {
                it.copy(
                    hasNext = hasNextItem(),
                    hasPrevious = hasPreviousItem(),
                    activePlaylistName = null,
                    activePlaylistItems = emptyList(),
                    activePlaylistIndex = -1
                )
            }
        }
    }

    fun setOfflineQueue(currentUrl: String, downloads: List<DownloadedVideoEntity>) {
        offlineQueue = downloads
        offlineQueueIndex = downloads.indexOfFirst { it.videoUrl == currentUrl }.coerceAtLeast(0)
        _uiState.update {
            it.copy(
                hasNext = hasNextItem(),
                hasPrevious = hasPreviousItem(),
                activePlaylistName = null,
                activePlaylistItems = emptyList(),
                activePlaylistIndex = -1
            )
        }
    }

    fun jumpToOnlineQueueIndex(index: Int) {
        if (index !in onlineQueue.indices) return
        loadOnlineQueueIndex(index, keepAudioOnly = _uiState.value.isAudioOnlyMode)
    }

    fun hasNextItem(): Boolean {
        return if (_uiState.value.isOfflinePlayback) {
            offlineQueue.size > 1
        } else {
            onlineQueue.size > 1 && onlineQueueIndex in 0 until onlineQueue.lastIndex
        }
    }

    fun hasPreviousItem(): Boolean {
        return if (_uiState.value.isOfflinePlayback) {
            offlineQueue.size > 1 || (_uiState.value.positionMs > 0L)
        } else {
            onlineQueueIndex > 0 || (_uiState.value.positionMs > 0L)
        }
    }

    fun skipToNext() {
        val state = _uiState.value
        if (state.isOfflinePlayback) {
            if (offlineQueue.isEmpty()) return
            offlineQueueIndex = (offlineQueueIndex + 1) % offlineQueue.size
            val nextEntity = offlineQueue[offlineQueueIndex]
            val audioOnly = state.isAudioOnlyMode || nextEntity.isAudioOnly
            playOfflineFile(
                videoUrl = nextEntity.videoUrl,
                localFilePath = nextEntity.localMediaPath,
                localThumbPath = nextEntity.localThumbPath,
                title = nextEntity.title,
                channelName = nextEntity.channelName,
                channelUrl = nextEntity.channelUrl,
                isAudioOnly = audioOnly,
                startPositionMs = nextEntity.lastPlaybackPositionMs
            )
            _trackEvents.tryEmit(PlaybackTrackEvent.OfflineSelected(nextEntity, audioOnly))
            return
        }

        if (onlineQueue.isEmpty()) return
        val nextIdx = (onlineQueueIndex + 1).takeIf { it < onlineQueue.size } ?: return
        loadOnlineQueueIndex(nextIdx, keepAudioOnly = state.isAudioOnlyMode)
    }

    fun skipToPrevious() {
        val player = exoPlayerInstance
        if (player != null && player.currentPosition > 5000L) {
            seekTo(0L)
            return
        }
        val state = _uiState.value
        if (state.isOfflinePlayback) {
            if (offlineQueue.isEmpty()) {
                seekTo(0L)
                return
            }
            offlineQueueIndex = if (offlineQueueIndex > 0) offlineQueueIndex - 1 else offlineQueue.lastIndex
            val prevEntity = offlineQueue[offlineQueueIndex]
            val audioOnly = state.isAudioOnlyMode || prevEntity.isAudioOnly
            playOfflineFile(
                videoUrl = prevEntity.videoUrl,
                localFilePath = prevEntity.localMediaPath,
                localThumbPath = prevEntity.localThumbPath,
                title = prevEntity.title,
                channelName = prevEntity.channelName,
                channelUrl = prevEntity.channelUrl,
                isAudioOnly = audioOnly,
                startPositionMs = prevEntity.lastPlaybackPositionMs
            )
            _trackEvents.tryEmit(PlaybackTrackEvent.OfflineSelected(prevEntity, audioOnly))
            return
        }

        if (onlineQueueIndex > 0 && onlineQueue.isNotEmpty()) {
            loadOnlineQueueIndex(onlineQueueIndex - 1, keepAudioOnly = state.isAudioOnlyMode)
        } else {
            seekTo(0L)
        }
    }

    private fun loadOnlineQueueIndex(index: Int, keepAudioOnly: Boolean) {
        val target = onlineQueue.getOrNull(index) ?: return
        onlineQueueIndex = index
        skipJob?.cancel()
        _uiState.update {
            it.copy(
                activeVideoUrl = target.url,
                title = target.title,
                channelName = target.channelName,
                channelUrl = target.channelUrl,
                thumbnailUrl = target.thumbnailUrl,
                isBuffering = true,
                availableSubtitles = emptyList(),
                selectedSubtitleId = null,
                hasNext = hasNextItem(),
                hasPrevious = hasPreviousItem(),
                activePlaylistIndex = if (it.activePlaylistItems.isNotEmpty()) index else -1,
                errorMessage = null
            )
        }
        skipJob = scope.launch {
            runCatching {
                newPipeRepository.fetchStreamDetail(target.url)
            }.onSuccess { detail ->
                val chosen = if (keepAudioOnly) {
                    detail.audioStreams.firstOrNull() ?: detail.videoStreams.lastOrNull()
                } else {
                    detail.videoStreams.firstOrNull { it.resolution.contains(preferredQuality, ignoreCase = true) }
                        ?: detail.videoStreams.firstOrNull { it.kind == StreamKind.PROGRESSIVE }
                        ?: detail.videoStreams.firstOrNull()
                        ?: detail.audioStreams.firstOrNull()
                }
                if (chosen != null) {
                    val fallbacks = detail.videoStreams.filter { it.id != chosen.id } + detail.audioStreams
                    playRemoteStream(
                        videoUrl = detail.url,
                        format = chosen,
                        fallbacks = fallbacks,
                        title = detail.title,
                        channelName = detail.channelName,
                        channelUrl = detail.channelUrl,
                        thumbnailUrl = detail.thumbnailUrl,
                        subtitles = detail.subtitles
                    )
                    _trackEvents.tryEmit(PlaybackTrackEvent.OnlineDetailLoaded(detail, chosen))
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isBuffering = false, errorMessage = err.localizedMessage ?: "Failed to load track")
                }
            }
        }
    }

    fun playRemoteStream(
        videoUrl: String,
        format: StreamFormatOption,
        fallbacks: List<StreamFormatOption>,
        title: String,
        channelName: String,
        channelUrl: String,
        thumbnailUrl: String,
        subtitles: List<SubtitleTrackOption> = emptyList(),
        selectedSubtitleId: String? = null,
        startPositionMs: Long = 0L
    ) {
        fallbackQueue = fallbacks.filter { it.id != format.id }.toMutableList()
        playFormatInternal(
            videoUrl = videoUrl,
            format = format,
            title = title,
            channelName = channelName,
            channelUrl = channelUrl,
            thumbnailUrl = thumbnailUrl,
            subtitles = subtitles,
            selectedSubtitleId = selectedSubtitleId,
            startPositionMs = startPositionMs
        )
    }

    private fun playFormatInternal(
        videoUrl: String,
        format: StreamFormatOption,
        title: String,
        channelName: String,
        channelUrl: String,
        thumbnailUrl: String,
        subtitles: List<SubtitleTrackOption>,
        selectedSubtitleId: String?,
        startPositionMs: Long
    ) {
        val player = getOrCreatePlayer()
        ensureBackgroundMediaSessionStarted()

        _uiState.update {
            it.copy(
                activeVideoUrl = videoUrl,
                title = title,
                channelName = channelName,
                channelUrl = channelUrl,
                thumbnailUrl = thumbnailUrl,
                isOfflinePlayback = false,
                isAudioOnlyMode = format.isAudioOnly,
                isBuffering = true,
                availableSubtitles = subtitles,
                selectedSubtitleId = selectedSubtitleId,
                hasNext = hasNextItem(),
                hasPrevious = hasPreviousItem(),
                errorMessage = null
            )
        }

        val metadata = buildMetadata(title, channelName, thumbnailUrl)
        val mediaSource = buildMediaSource(format, metadata, subtitles)

        applySubtitleSelectionToPlayer(player, selectedSubtitleId)
        player.setMediaSource(mediaSource, startPositionMs.coerceAtLeast(0L))
        player.prepare()
        player.playWhenReady = true
        player.play()
    }

    fun playOfflineFile(
        videoUrl: String,
        localFilePath: String,
        localThumbPath: String?,
        title: String,
        channelName: String,
        channelUrl: String,
        isAudioOnly: Boolean,
        startPositionMs: Long = 0L
    ) {
        val mediaUri = if (localFilePath.startsWith("content://")) {
            val uri = localFilePath.toUri()
            val accessible = runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
            }.getOrDefault(false)
            if (!accessible) {
                _uiState.update { it.copy(errorMessage = "Offline file missing or permission revoked") }
                return
            }
            uri
        } else {
            val file = File(localFilePath)
            if (!file.exists()) {
                _uiState.update { it.copy(errorMessage = "Offline file missing on device") }
                return
            }
            Uri.fromFile(file)
        }
        fallbackQueue.clear()
        val player = getOrCreatePlayer()
        ensureBackgroundMediaSessionStarted()

        val artwork = localThumbPath?.takeIf { File(it).exists() }?.let { Uri.fromFile(File(it)).toString() } ?: ""
        _uiState.update {
            it.copy(
                activeVideoUrl = videoUrl,
                title = title,
                channelName = channelName,
                channelUrl = channelUrl,
                thumbnailUrl = artwork,
                isOfflinePlayback = true,
                isAudioOnlyMode = isAudioOnly,
                isBuffering = true,
                availableSubtitles = emptyList(),
                selectedSubtitleId = null,
                hasNext = hasNextItem(),
                hasPrevious = hasPreviousItem(),
                errorMessage = null
            )
        }

        val item = MediaItem.Builder()
            .setMediaId(videoUrl)
            .setUri(mediaUri)
            .setMediaMetadata(buildMetadata(title, channelName, artwork))
            .build()

        val source = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
        applySubtitleSelectionToPlayer(player, null)
        player.setMediaSource(source, startPositionMs.coerceAtLeast(0L))
        player.prepare()
        player.playWhenReady = true
        player.play()
    }

    fun selectSubtitle(subtitleId: String?) {
        _uiState.update { it.copy(selectedSubtitleId = subtitleId) }
        val player = exoPlayerInstance ?: return
        applySubtitleSelectionToPlayer(player, subtitleId)
    }

    private fun applySubtitleSelectionToPlayer(player: ExoPlayer, subtitleId: String?) {
        if (subtitleId == null) {
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .build()
            return
        }

        val sub = _uiState.value.availableSubtitles.firstOrNull { it.id == subtitleId }
        val builder = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)

        if (sub != null) {
            builder.setPreferredTextLanguage(sub.languageTag)
            for (group in player.currentTracks.groups) {
                if (group.type == C.TRACK_TYPE_TEXT) {
                    for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        if (fmt.id == sub.id || fmt.label == sub.label) {
                            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                            player.trackSelectionParameters = builder.build()
                            return
                        }
                    }
                }
            }
        }
        player.trackSelectionParameters = builder.build()
    }

    private fun buildMediaSource(
        format: StreamFormatOption,
        metadata: MediaMetadata,
        subtitles: List<SubtitleTrackOption>
    ): MediaSource {
        val subtitleConfigs = subtitles.map { sub ->
            MediaItem.SubtitleConfiguration.Builder(sub.url.toUri())
                .setId(sub.id)
                .setMimeType(sub.mimeType)
                .setLanguage(sub.languageTag)
                .setLabel(sub.label)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
        }

        val primaryItem = MediaItem.Builder()
            .setUri(format.url.toUri())
            .setMediaMetadata(metadata)
            .apply {
                if (format.kind != StreamKind.ADAPTIVE_MERGED && subtitleConfigs.isNotEmpty()) {
                    setSubtitleConfigurations(subtitleConfigs)
                }
            }
            .build()

        return when (format.kind) {
            StreamKind.HLS, StreamKind.DASH, StreamKind.PROGRESSIVE, StreamKind.AUDIO_ONLY -> {
                DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(primaryItem)
            }
            StreamKind.ADAPTIVE_MERGED -> {
                val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(primaryItem)
                val sources = mutableListOf<MediaSource>(videoSource)
                val audioUrl = format.pairedAudioUrl
                if (!audioUrl.isNullOrBlank()) {
                    val audioItem = MediaItem.Builder().setUri(audioUrl.toUri()).build()
                    sources.add(ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(audioItem))
                }
                val singleSampleFactory = SingleSampleMediaSource.Factory(dataSourceFactory)
                    .setTreatLoadErrorsAsEndOfStream(true)
                subtitleConfigs.forEach { cfg ->
                    sources.add(singleSampleFactory.createMediaSource(cfg, C.TIME_UNSET))
                }
                if (sources.size == 1) {
                    videoSource
                } else {
                    MergingMediaSource(true, true, *sources.toTypedArray())
                }
            }
        }
    }

    private fun buildMetadata(title: String, channelName: String, thumbnailUrl: String): MediaMetadata {
        val builder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(channelName)
        if (thumbnailUrl.isNotBlank()) {
            builder.setArtworkUri(thumbnailUrl.toUri())
        }
        return builder.build()
    }

    fun togglePlayPause() {
        val player = exoPlayerInstance ?: return
        if (player.isPlaying) player.pause() else player.play()
    }

    fun pauseIfPlaying() {
        val player = exoPlayerInstance ?: return
        if (player.isPlaying) {
            player.pause()
        }
    }

    fun seekTo(positionMs: Long) {
        exoPlayerInstance?.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun seekRelative(deltaMs: Long) {
        val player = exoPlayerInstance ?: return
        val dur = player.duration.coerceAtLeast(0L)
        val target = if (dur > 0L) {
            (player.currentPosition + deltaMs).coerceIn(0L, dur)
        } else {
            (player.currentPosition + deltaMs).coerceAtLeast(0L)
        }
        player.seekTo(target)
        _uiState.update { it.copy(positionMs = target) }
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayerInstance?.setPlaybackSpeed(speed)
        _uiState.update { it.copy(playbackSpeed = speed) }
    }

    fun setBackgroundPlayForced(forced: Boolean) {
        _uiState.update { it.copy(isBackgroundPlayForced = forced) }
    }

    fun onAppBackgrounded(globalBackgroundPlayEnabled: Boolean) {
        val player = exoPlayerInstance ?: return
        val state = _uiState.value
        if (!globalBackgroundPlayEnabled && !state.isBackgroundPlayForced && player.isPlaying) {
            player.pause()
        }
    }

    fun requestFullClose() {
        stopAndClear()
        _trackEvents.tryEmit(PlaybackTrackEvent.ClosedFromNotification)
    }

    fun stopAndClear() {
        skipJob?.cancel()
        stopProgressTicker()
        fallbackQueue.clear()
        exoPlayerInstance?.let { player ->
            player.playWhenReady = false
            player.pause()
            player.stop()
            player.clearMediaItems()
        }
        sessionControllerFuture?.let { future ->
            MediaController.releaseFuture(future)
            sessionControllerFuture = null
        }
        context.stopService(Intent(context, PlaybackService::class.java))
        _uiState.value = PlaybackUiState()
    }

    fun releaseAll() {
        skipJob?.cancel()
        stopProgressTicker()
        fallbackQueue.clear()
        exoPlayerInstance?.let { player ->
            player.playWhenReady = false
            player.pause()
            player.stop()
            player.clearMediaItems()
            player.removeListener(playerListener)
            player.release()
        }
        exoPlayerInstance = null
        _playerState.value = null
        sessionControllerFuture?.let { future ->
            MediaController.releaseFuture(future)
            sessionControllerFuture = null
        }
        _uiState.value = PlaybackUiState()
    }

    private fun startProgressTicker() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                val player = exoPlayerInstance
                if (player != null) {
                    val dur = player.duration.coerceAtLeast(0L)
                    _uiState.update {
                        it.copy(
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            durationMs = if (dur > 0) dur else it.durationMs
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }
}
