package com.araafgamer17.yt.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.araafgamer17.yt.YtPlusApp
import com.araafgamer17.yt.data.download.VideoDownloadManager
import com.araafgamer17.yt.data.local.CachedChannelVideoEntity
import com.araafgamer17.yt.data.local.DownloadedVideoEntity
import com.araafgamer17.yt.data.local.LikedVideoEntity
import com.araafgamer17.yt.data.local.PlaylistEntity
import com.araafgamer17.yt.data.local.PlaylistItemEntity
import com.araafgamer17.yt.data.local.SearchHistoryEntity
import com.araafgamer17.yt.data.local.SubscriptionEntity
import com.araafgamer17.yt.data.local.UserPreferences
import com.araafgamer17.yt.data.local.WatchHistoryEntity
import com.araafgamer17.yt.data.newpipe.ActiveDownload
import com.araafgamer17.yt.data.newpipe.ChannelDetail
import com.araafgamer17.yt.data.newpipe.ChannelSummary
import com.araafgamer17.yt.data.newpipe.NewPipeSubscriptionExport
import com.araafgamer17.yt.data.newpipe.NewPipeSubscriptionItem
import com.araafgamer17.yt.data.newpipe.PlaylistExportItem
import com.araafgamer17.yt.data.newpipe.PlaylistVideoExportItem
import com.araafgamer17.yt.data.newpipe.StreamDetail
import com.araafgamer17.yt.data.newpipe.StreamFormatOption
import com.araafgamer17.yt.data.newpipe.StreamKind
import com.araafgamer17.yt.data.newpipe.VideoCommentItem
import com.araafgamer17.yt.data.newpipe.VideoCommentsBundle
import com.araafgamer17.yt.data.newpipe.VideoSummary
import com.araafgamer17.yt.data.newpipe.YtPlusPlaylistExport
import com.araafgamer17.yt.playback.PlaybackTrackEvent
import com.araafgamer17.yt.playback.PlaybackUiState
import com.araafgamer17.yt.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

sealed interface FeedUiState {
    data object Loading : FeedUiState
    data class Success(val videos: List<VideoSummary>) : FeedUiState
    data class Error(val message: String) : FeedUiState
}

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Success(
        val query: String,
        val videos: List<VideoSummary>,
        val channels: List<ChannelSummary>
    ) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

sealed interface PlayerSheetState {
    data object Closed : PlayerSheetState
    data class Loading(val summary: VideoSummary) : PlayerSheetState
    data class Ready(
        val detail: StreamDetail,
        val selectedFormat: StreamFormatOption?,
        val isOffline: Boolean,
        val offlineEntity: DownloadedVideoEntity? = null
    ) : PlayerSheetState
    data class Error(val summary: VideoSummary, val message: String) : PlayerSheetState
}

sealed interface ChannelSheetState {
    data object Closed : ChannelSheetState
    data class Loading(val channelName: String, val channelUrl: String) : ChannelSheetState
    data class Ready(val detail: ChannelDetail) : ChannelSheetState
    data class Error(val channelName: String, val channelUrl: String, val message: String) : ChannelSheetState
}

sealed interface DownloadPickerState {
    data object Closed : DownloadPickerState
    data class Loading(val summary: VideoSummary) : DownloadPickerState
    data class Ready(val detail: StreamDetail) : DownloadPickerState
    data class Error(val summary: VideoSummary, val message: String) : DownloadPickerState
}

sealed interface CommentsUiState {
    data object Idle : CommentsUiState
    data object Loading : CommentsUiState
    data class Ready(val videoUrl: String, val bundle: VideoCommentsBundle) : CommentsUiState
    data class Error(val videoUrl: String, val message: String) : CommentsUiState
}

class YtPlusViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as YtPlusApp
    private val db = app.database
    private val subscriptionDao = db.subscriptionDao()
    private val cachedVideoDao = db.cachedChannelVideoDao()
    private val downloadDao = db.downloadDao()
    private val historyDao = db.watchHistoryDao()
    private val playlistDao = db.playlistDao()
    private val searchHistoryDao = db.searchHistoryDao()
    private val likedVideoDao = db.likedVideoDao()
    private val prefsRepo = app.preferencesRepository
    private val newPipeRepo = app.newPipeRepository
    private val downloadManager = app.downloadManager
    val playbackController = app.playbackController

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val subscriptions: StateFlow<List<SubscriptionEntity>> = subscriptionDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cachedSubscriptionVideos: StateFlow<List<CachedChannelVideoEntity>> = cachedVideoDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedVideos: StateFlow<List<DownloadedVideoEntity>> = downloadDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchHistory: StateFlow<List<WatchHistoryEntity>> = historyDao.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = playlistDao.observeAllPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistItems: StateFlow<List<PlaylistItemEntity>> = playlistDao.observeAllPlaylistItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = searchHistoryDao.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedVideos: StateFlow<List<LikedVideoEntity>> = likedVideoDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeDownloads: StateFlow<Map<String, ActiveDownload>> = downloadManager.activeDownloads
    val playbackState: StateFlow<PlaybackUiState> = playbackController.uiState

    private val _feedState = MutableStateFlow<FeedUiState>(FeedUiState.Loading)
    val feedState: StateFlow<FeedUiState> = _feedState.asStateFlow()

    private val _shortsFeedState = MutableStateFlow<FeedUiState>(FeedUiState.Loading)
    val shortsFeedState: StateFlow<FeedUiState> = _shortsFeedState.asStateFlow()

    private val _shortsFocusTag = MutableStateFlow<String?>(null)
    val shortsFocusTag: StateFlow<String?> = _shortsFocusTag.asStateFlow()

    private val _shortsDetailCache = MutableStateFlow<Map<String, StreamDetail>>(emptyMap())
    val shortsDetailCache: StateFlow<Map<String, StreamDetail>> = _shortsDetailCache.asStateFlow()

    private val _shortsCommentsState = MutableStateFlow<CommentsUiState>(CommentsUiState.Idle)
    val shortsCommentsState: StateFlow<CommentsUiState> = _shortsCommentsState.asStateFlow()

    private val _isRefreshingShorts = MutableStateFlow(false)
    val isRefreshingShorts: StateFlow<Boolean> = _isRefreshingShorts.asStateFlow()

    private val _isLoadingMoreShorts = MutableStateFlow(false)
    val isLoadingMoreShorts: StateFlow<Boolean> = _isLoadingMoreShorts.asStateFlow()

    private val _shortsShuffleToken = MutableStateFlow(0L)
    val shortsShuffleToken: StateFlow<Long> = _shortsShuffleToken.asStateFlow()

    private val _initialPreferencesLoaded = MutableStateFlow(false)
    val initialPreferencesLoaded: StateFlow<Boolean> = _initialPreferencesLoaded.asStateFlow()

    private val _feedMode = MutableStateFlow("for_you")
    val feedMode: StateFlow<String> = _feedMode.asStateFlow()

    private val _hasPreferenceSignals = MutableStateFlow(false)
    val hasPreferenceSignals: StateFlow<Boolean> = _hasPreferenceSignals.asStateFlow()

    private val _searchState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _searchSuggestions = MutableStateFlow<List<String>>(emptyList())
    val searchSuggestions: StateFlow<List<String>> = _searchSuggestions.asStateFlow()

    private val _playerSheetState = MutableStateFlow<PlayerSheetState>(PlayerSheetState.Closed)
    val playerSheetState: StateFlow<PlayerSheetState> = _playerSheetState.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _channelSheetState = MutableStateFlow<ChannelSheetState>(ChannelSheetState.Closed)
    val channelSheetState: StateFlow<ChannelSheetState> = _channelSheetState.asStateFlow()

    private val _isRefreshingSubscriptions = MutableStateFlow(false)
    val isRefreshingSubscriptions: StateFlow<Boolean> = _isRefreshingSubscriptions.asStateFlow()

    private val _downloadPickerState = MutableStateFlow<DownloadPickerState>(DownloadPickerState.Closed)
    val downloadPickerState: StateFlow<DownloadPickerState> = _downloadPickerState.asStateFlow()

    private val _playlistPickerVideo = MutableStateFlow<VideoSummary?>(null)
    val playlistPickerVideo: StateFlow<VideoSummary?> = _playlistPickerVideo.asStateFlow()

    private val _isImportingPlaylist = MutableStateFlow(false)
    val isImportingPlaylist: StateFlow<Boolean> = _isImportingPlaylist.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages = _toastMessages.asSharedFlow()

    private var suggestionJob: Job? = null
    private var feedJob: Job? = null
    private var shortsJob: Job? = null
    private var shortsMoreJob: Job? = null
    private var commentsJob: Job? = null
    private val commentsCache = mutableMapOf<String, VideoCommentsBundle>()
    private val seenShortIds = LinkedHashSet<String>()
    private val inFlightShortPrefetches = mutableSetOf<String>()
    private var shortsShuffleGeneration = 0L
    private var shortsPageBatchIndex = 0

    init {
        loadTrendingFeed()
        observePlaybackTrackEvents()
        viewModelScope.launch {
            val initialPrefs = runCatching { prefsRepo.preferencesFlow.first() }
                .getOrDefault(UserPreferences())
            _initialPreferencesLoaded.value = true
            if (initialPrefs.showShortsSection) {
                loadShortsFeed()
            }
        }
    }

    private fun observePlaybackTrackEvents() {
        viewModelScope.launch {
            playbackController.trackEvents.collect { event ->
                when (event) {
                    is PlaybackTrackEvent.OnlineDetailLoaded -> {
                        _playerSheetState.value = PlayerSheetState.Ready(
                            detail = event.detail,
                            selectedFormat = event.format,
                            isOffline = false
                        )
                        historyDao.upsert(
                            WatchHistoryEntity(
                                videoUrl = event.detail.url,
                                title = event.detail.title,
                                channelName = event.detail.channelName,
                                channelUrl = event.detail.channelUrl,
                                thumbnailUrl = event.detail.thumbnailUrl,
                                durationSeconds = event.detail.durationSeconds
                            )
                        )
                    }
                    is PlaybackTrackEvent.OfflineSelected -> {
                        val entity = event.entity
                        val offlineMime = when {
                            entity.localMediaPath.endsWith(".mp3", ignoreCase = true) ||
                                entity.qualityLabel.contains("MP3", ignoreCase = true) -> "audio/mpeg"
                            entity.isAudioOnly -> "audio/mp4"
                            else -> "video/mp4"
                        }
                        val offlineFormat = StreamFormatOption(
                            id = "offline",
                            label = "Offline • ${entity.qualityLabel}",
                            mimeType = offlineMime,
                            url = entity.localMediaPath,
                            kind = if (event.audioOnly || entity.isAudioOnly) StreamKind.AUDIO_ONLY else StreamKind.PROGRESSIVE
                        )
                        val detail = StreamDetail(
                            url = entity.videoUrl,
                            title = entity.title,
                            channelName = entity.channelName,
                            channelUrl = entity.channelUrl,
                            channelAvatarUrl = "",
                            subscriberCount = -1L,
                            thumbnailUrl = entity.localThumbPath ?: "",
                            description = "Playing offline from device storage (${entity.qualityLabel}).",
                            durationSeconds = entity.durationSeconds,
                            viewCount = -1L,
                            likeCount = -1L,
                            uploadDateText = "Downloaded offline",
                            videoStreams = emptyList(),
                            audioStreams = emptyList(),
                            relatedVideos = emptyList()
                        )
                        _playerSheetState.value = PlayerSheetState.Ready(
                            detail = detail,
                            selectedFormat = offlineFormat,
                            isOffline = true,
                            offlineEntity = entity
                        )
                    }
                    PlaybackTrackEvent.ClosedFromNotification -> {
                        _playerSheetState.value = PlayerSheetState.Closed
                        _isPlayerExpanded.value = false
                    }
                }
            }
        }
    }

    fun setFeedMode(mode: String) {
        if (_feedMode.value == mode) return
        _feedMode.value = mode
        loadTrendingFeed()
    }

    fun loadTrendingFeed(silent: Boolean = false) {
        feedJob?.cancel()
        feedJob = viewModelScope.launch {
            if (!silent || _feedState.value !is FeedUiState.Success) {
                _feedState.value = FeedUiState.Loading
            }
            val country = preferences.value.contentRegion
            val subs = runCatching { subscriptionDao.getAllOnce() }.getOrDefault(emptyList())
            val history = runCatching { historyDao.observeRecentOnce() }.getOrDefault(emptyList())
            val allPlaylists = runCatching { playlistDao.getAllPlaylistItemsOnce() }.getOrDefault(emptyList())
            val savedSearches = runCatching { searchHistoryDao.getRecentOnce() }.getOrDefault(emptyList())
            val liked = runCatching { likedVideoDao.getAllOnce() }.getOrDefault(emptyList())
            val cachedSubVideos = runCatching { cachedVideoDao.getAllOnce() }.getOrDefault(emptyList())

            val subLatestVideos = if (subs.isNotEmpty()) {
                val freshChannels = runCatching {
                    newPipeRepo.fetchSubscriptionLatestChannels(subs.map { it.channelUrl }, maxChannels = 6)
                }.getOrDefault(emptyList())
                freshChannels.forEach { detail ->
                    runCatching { cacheChannelVideos(detail) }
                }
                val fromFresh = newPipeRepo.interleaveLatestChannelVideos(freshChannels, perChannelLimit = 3)
                val fromCached = cachedSubVideos
                    .filter { it.videoUrl.isNotBlank() && it.durationSeconds > 0L }
                    .map {
                        VideoSummary(
                            url = it.videoUrl,
                            title = it.title,
                            channelName = it.channelName,
                            channelUrl = it.channelUrl,
                            channelAvatarUrl = it.channelAvatarUrl,
                            thumbnailUrl = it.thumbnailUrl,
                            durationSeconds = it.durationSeconds,
                            viewCount = it.viewCount,
                            uploadDateText = it.uploadDateText
                        )
                    }
                (fromFresh + fromCached).distinctBy { it.url }.take(15)
            } else {
                emptyList()
            }

            val searchedQueries = savedSearches.map { it.query }.filter { it.isNotBlank() }
            val (likedQueries, likedTagSet, likedChUrls, likedChNames) = buildLikedSignals(liked)
            val likedUrlsSet = liked.map { it.videoUrl }.filter { it.isNotBlank() }.toSet()
            val seedUrls = (
                liked.take(3).map { it.videoUrl } +
                    history.take(2).map { it.videoUrl } +
                    subLatestVideos.take(1).map { it.url }
                ).filter { it.isNotBlank() }.distinct().take(4)

            val hasSignals = subs.isNotEmpty() ||
                history.isNotEmpty() ||
                allPlaylists.isNotEmpty() ||
                searchedQueries.isNotEmpty() ||
                liked.isNotEmpty()
            _hasPreferenceSignals.value = hasSignals

            runCatching {
                if (_feedMode.value == "for_you" && hasSignals) {
                    val prefUrls = (subs.map { it.channelUrl } + history.map { it.channelUrl } + allPlaylists.map { it.channelUrl } + likedChUrls)
                        .filter { it.isNotBlank() }
                        .toSet()
                    val prefNames = (subs.map { it.channelName } + history.map { it.channelName } + allPlaylists.map { it.channelName } + likedChNames)
                        .filter { it.isNotBlank() }
                        .toSet()
                    val watchedUrls = history.map { it.videoUrl }.toSet()
                    val keywords = extractPreferenceKeywords(
                        titles = liked.take(12).map { it.title } +
                            history.take(15).map { it.title } +
                            allPlaylists.take(15).map { it.title } +
                            searchedQueries.take(10) +
                            likedTagSet.toList(),
                        channelNames = subs.map { it.channelName } +
                            liked.take(8).map { it.channelName } +
                            history.take(8).map { it.channelName }
                    )
                    val queries = buildInterestQueries(
                        topChannels = (liked.map { it.channelName } + history.map { it.channelName } + subs.map { it.channelName }).filter { it.isNotBlank() },
                        keywords = keywords,
                        recentSearches = (likedQueries.take(2) + searchedQueries).distinct().take(3)
                    )
                    newPipeRepo.fetchPersonalizedFeed(
                        countryCode = country,
                        preferredChannelUrls = prefUrls,
                        preferredChannelNames = prefNames,
                        searchedQueries = searchedQueries,
                        likedTitlesAndTags = likedQueries,
                        likedTags = likedTagSet,
                        likedChannelUrls = likedChUrls,
                        likedChannelNames = likedChNames,
                        interestQueries = queries,
                        interestKeywords = keywords,
                        alreadyWatchedUrls = watchedUrls,
                        subscriptionLatest = subLatestVideos,
                        seedVideoUrls = seedUrls,
                        likedVideoUrls = likedUrlsSet
                    )
                } else {
                    newPipeRepo.fetchTrendingFeed(
                        countryCode = country,
                        subscriptionLatest = subLatestVideos,
                        searchedQueries = searchedQueries,
                        likedTitlesAndTags = likedQueries,
                        likedTags = likedTagSet,
                        likedChannelUrls = likedChUrls,
                        likedChannelNames = likedChNames,
                        seedVideoUrls = seedUrls,
                        likedVideoUrls = likedUrlsSet
                    )
                }
            }.onSuccess { videos ->
                _feedState.value = FeedUiState.Success(videos)
            }.onFailure { error ->
                if (subLatestVideos.isNotEmpty()) {
                    _feedState.value = FeedUiState.Success(subLatestVideos)
                } else if (!silent || _feedState.value !is FeedUiState.Success) {
                    _feedState.value = FeedUiState.Error(
                        error.localizedMessage ?: "Unable to fetch feed. Check internet or play Offline downloads."
                    )
                }
            }
        }
    }

    private data class LikedPreferenceSignals(
        val queries: List<String>,
        val tags: Set<String>,
        val channelUrls: Set<String>,
        val channelNames: Set<String>
    )

    private fun buildLikedSignals(liked: List<LikedVideoEntity>): LikedPreferenceSignals {
        if (liked.isEmpty()) {
            return LikedPreferenceSignals(emptyList(), emptySet(), emptySet(), emptySet())
        }
        val tagList = liked.flatMap { entity ->
            entity.tagsCsv.split("|").map { it.trim() }.filter { it.isNotBlank() }
        }.distinct()
        val titleQueries = liked.take(4).mapNotNull { entity ->
            entity.title
                .replace(Regex("#[A-Za-z0-9_]+"), "")
                .replace(Regex("[^A-Za-z0-9 ]+"), " ")
                .trim()
                .split(Regex("\\s+"))
                .filter { it.length >= 3 }
                .take(4)
                .joinToString(" ")
                .takeIf { it.isNotBlank() }
        }
        val queries = (tagList.take(3) + titleQueries).distinct().take(5)
        return LikedPreferenceSignals(
            queries = queries,
            tags = tagList.take(20).toSet(),
            channelUrls = liked.map { it.channelUrl }.filter { it.isNotBlank() }.toSet(),
            channelNames = liked.map { it.channelName }.filter { it.isNotBlank() }.toSet()
        )
    }

    fun markShortSeen(video: VideoSummary) {
        val shortId = video.id
        if (shortId.isBlank()) return
        seenShortIds.remove(shortId)
        seenShortIds.add(shortId)
        while (seenShortIds.size > 300) {
            val oldest = seenShortIds.firstOrNull() ?: break
            seenShortIds.remove(oldest)
        }
    }

    fun loadShortsFeed(
        silent: Boolean = false,
        shuffle: Boolean = false,
        focusTag: String? = _shortsFocusTag.value
    ) {
        shortsJob?.cancel()
        shortsMoreJob?.cancel()
        _isLoadingMoreShorts.value = false
        shortsPageBatchIndex = 0
        if (shuffle) {
            shortsShuffleGeneration++
        }
        val cleanFocus = focusTag?.trim()?.removePrefix("#")?.takeIf { it.isNotBlank() }
        _shortsFocusTag.value = cleanFocus

        shortsJob = viewModelScope.launch {
            val hasExisting = _shortsFeedState.value is FeedUiState.Success
            if (shuffle && hasExisting) {
                _isRefreshingShorts.value = true
            } else if (!silent || !hasExisting) {
                _shortsFeedState.value = FeedUiState.Loading
            }

            val country = preferences.value.contentRegion
            val subs = runCatching { subscriptionDao.getAllOnce() }.getOrDefault(emptyList())
            val history = runCatching { historyDao.observeRecentOnce() }.getOrDefault(emptyList())
            val savedSearches = runCatching { searchHistoryDao.getRecentOnce() }.getOrDefault(emptyList())
            val liked = runCatching { likedVideoDao.getAllOnce() }.getOrDefault(emptyList())

            val (likedQueries, likedTagSet, likedChUrls, likedChNames) = buildLikedSignals(liked)
            val searchedQueries = savedSearches.map { it.query }.filter { it.isNotBlank() }
            val likedUrlsSet = liked.map { it.videoUrl }.filter { it.isNotBlank() }.toSet()
            val seedShortUrls = (
                liked.filter { it.isShort }.map { it.videoUrl } +
                    liked.map { it.videoUrl } +
                    history.filter { it.videoUrl.contains("/shorts/", ignoreCase = true) || it.durationSeconds in 1L..75L }
                        .map { it.videoUrl }
                ).filter { it.isNotBlank() }.distinct().take(8)
            val seenSnapshot = seenShortIds.toSet()
            val seed = System.currentTimeMillis() + (shortsShuffleGeneration * 9973L)

            runCatching {
                newPipeRepo.fetchShortsFeed(
                    countryCode = country,
                    likedTitlesAndTags = likedQueries,
                    likedTags = likedTagSet,
                    likedChannelUrls = likedChUrls,
                    likedChannelNames = likedChNames,
                    searchedQueries = searchedQueries,
                    subscribedChannelUrls = subs.map { it.channelUrl },
                    alreadyWatchedUrls = history.map { it.videoUrl }.toSet(),
                    seedShortUrls = seedShortUrls,
                    likedVideoUrls = likedUrlsSet,
                    seenShortIds = seenSnapshot,
                    excludeShortIds = emptySet(),
                    shuffleSeed = seed,
                    pageBatchIndex = 0,
                    focusTagOrQuery = cleanFocus
                )
            }.onSuccess { shorts ->
                _isRefreshingShorts.value = false
                if (shorts.isNotEmpty()) {
                    _shortsFeedState.value = FeedUiState.Success(shorts)
                    if (shuffle) {
                        _shortsShuffleToken.value += 1L
                    }
                } else if (!silent || _shortsFeedState.value !is FeedUiState.Success) {
                    _shortsFeedState.value = FeedUiState.Error("No Shorts found right now. Pull or tap shuffle.")
                }
            }.onFailure { err ->
                _isRefreshingShorts.value = false
                if (!silent || _shortsFeedState.value !is FeedUiState.Success) {
                    _shortsFeedState.value = FeedUiState.Error(
                        err.localizedMessage ?: "Failed to load Shorts. Check your connection."
                    )
                }
            }
        }
    }

    fun loadMoreShorts() {
        val currentState = _shortsFeedState.value as? FeedUiState.Success ?: return
        if (_isLoadingMoreShorts.value || _isRefreshingShorts.value) return
        val currentVideos = currentState.videos
        if (currentVideos.isEmpty()) return

        shortsMoreJob?.cancel()
        _isLoadingMoreShorts.value = true
        shortsPageBatchIndex += 1
        val batchIdx = shortsPageBatchIndex
        val existingIds = currentVideos.map { it.id }.toSet()
        val seenSnapshot = (seenShortIds + existingIds).toSet()
        val cleanFocus = _shortsFocusTag.value

        shortsMoreJob = viewModelScope.launch {
            val country = preferences.value.contentRegion
            val subs = runCatching { subscriptionDao.getAllOnce() }.getOrDefault(emptyList())
            val history = runCatching { historyDao.observeRecentOnce() }.getOrDefault(emptyList())
            val savedSearches = runCatching { searchHistoryDao.getRecentOnce() }.getOrDefault(emptyList())
            val liked = runCatching { likedVideoDao.getAllOnce() }.getOrDefault(emptyList())

            val (likedQueries, likedTagSet, likedChUrls, likedChNames) = buildLikedSignals(liked)
            val searchedQueries = savedSearches.map { it.query }.filter { it.isNotBlank() }
            val likedUrlsSet = liked.map { it.videoUrl }.filter { it.isNotBlank() }.toSet()
            // Walk YouTube's recommendation graph using tail items of the current Shorts feed as fresh seeds
            val graphSeeds = (currentVideos.takeLast(4).map { it.url } + liked.take(2).map { it.videoUrl })
                .filter { it.isNotBlank() }
                .distinct()
            val seed = System.currentTimeMillis() + (shortsShuffleGeneration * 9973L) + (batchIdx * 4099L)

            runCatching {
                newPipeRepo.fetchShortsFeed(
                    countryCode = country,
                    likedTitlesAndTags = likedQueries,
                    likedTags = likedTagSet,
                    likedChannelUrls = likedChUrls,
                    likedChannelNames = likedChNames,
                    searchedQueries = searchedQueries,
                    subscribedChannelUrls = subs.map { it.channelUrl },
                    alreadyWatchedUrls = history.map { it.videoUrl }.toSet(),
                    seedShortUrls = graphSeeds,
                    likedVideoUrls = likedUrlsSet,
                    seenShortIds = seenSnapshot,
                    excludeShortIds = existingIds,
                    shuffleSeed = seed,
                    pageBatchIndex = batchIdx,
                    focusTagOrQuery = cleanFocus
                )
            }.onSuccess { incoming ->
                _isLoadingMoreShorts.value = false
                val latestList = (_shortsFeedState.value as? FeedUiState.Success)?.videos ?: return@onSuccess
                val latestIds = latestList.map { it.id }.toHashSet()
                val freshAdditions = incoming.filter { candidate ->
                    latestIds.add(candidate.id)
                }
                if (freshAdditions.isNotEmpty()) {
                    _shortsFeedState.value = FeedUiState.Success(latestList + freshAdditions)
                }
            }.onFailure {
                _isLoadingMoreShorts.value = false
            }
        }
    }

    fun filterShortsByTag(tag: String) {
        val clean = tag.trim().removePrefix("#")
        if (clean.isBlank()) return
        loadShortsFeed(silent = false, shuffle = true, focusTag = clean)
    }

    fun clearShortsFocusTag() {
        if (_shortsFocusTag.value == null) return
        loadShortsFeed(silent = false, shuffle = true, focusTag = null)
    }

    suspend fun resolveShortStreamDetail(video: VideoSummary): Result<StreamDetail> {
        _shortsDetailCache.value[video.url]?.let { return Result.success(it) }
        return runCatching {
            val detail = newPipeRepo.fetchStreamDetail(video.url)
            _shortsDetailCache.value = (_shortsDetailCache.value + (video.url to detail)).let { map ->
                if (map.size > 16) map.entries.drop(map.size - 16).associate { it.key to it.value } else map
            }
            detail
        }
    }

    fun prefetchShortStreamDetail(video: VideoSummary) {
        if (video.url.isBlank() ||
            _shortsDetailCache.value.containsKey(video.url) ||
            !inFlightShortPrefetches.add(video.url)
        ) {
            return
        }
        viewModelScope.launch {
            try {
                runCatching {
                    val detail = newPipeRepo.fetchStreamDetail(video.url)
                    _shortsDetailCache.value = (_shortsDetailCache.value + (video.url to detail)).let { map ->
                        if (map.size > 16) map.entries.drop(map.size - 16).associate { it.key to it.value } else map
                    }
                }
            } finally {
                inFlightShortPrefetches.remove(video.url)
            }
        }
    }

    fun loadShortComments(videoUrl: String) {
        if (videoUrl.isBlank()) return
        commentsCache[videoUrl]?.let { cached ->
            _shortsCommentsState.value = CommentsUiState.Ready(videoUrl, cached)
            return
        }
        commentsJob?.cancel()
        _shortsCommentsState.value = CommentsUiState.Loading
        commentsJob = viewModelScope.launch {
            runCatching {
                newPipeRepo.fetchVideoComments(videoUrl)
            }.onSuccess { bundle ->
                commentsCache[videoUrl] = bundle
                _shortsCommentsState.value = CommentsUiState.Ready(videoUrl, bundle)
            }.onFailure { err ->
                _shortsCommentsState.value = CommentsUiState.Error(
                    videoUrl,
                    err.localizedMessage ?: "Failed to load comments."
                )
            }
        }
    }

    fun clearShortComments() {
        commentsJob?.cancel()
        _shortsCommentsState.value = CommentsUiState.Idle
    }

    fun toggleLikeVideo(video: VideoSummary, tags: List<String> = emptyList()) {
        if (video.url.isBlank()) return
        viewModelScope.launch {
            val existing = likedVideoDao.getByUrl(video.url)
            if (existing != null) {
                likedVideoDao.deleteByUrl(video.url)
                _toastMessages.tryEmit("Removed like from \"${video.title.take(28)}\"")
                loadTrendingFeed(silent = true)
            } else {
                val cachedDetailTags = _shortsDetailCache.value[video.url]?.tags.orEmpty()
                val initialTags = (tags + cachedDetailTags + video.matchedTags)
                    .map { it.trim().removePrefix("#") }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(15)
                val entity = LikedVideoEntity(
                    videoUrl = video.url,
                    title = video.title,
                    channelName = video.channelName,
                    channelUrl = video.channelUrl,
                    thumbnailUrl = video.thumbnailUrl,
                    durationSeconds = video.durationSeconds,
                    tagsCsv = initialTags.joinToString("|"),
                    isShort = video.isShort
                )
                likedVideoDao.upsert(entity)
                _toastMessages.tryEmit("Liked! Loading more like \"${video.title.take(24)}\"")

                val resolvedTags = if (initialTags.isEmpty()) {
                    val fetched = newPipeRepo.fetchVideoTags(video.url)
                    if (fetched.isNotEmpty()) {
                        likedVideoDao.upsert(entity.copy(tagsCsv = fetched.joinToString("|")))
                    }
                    fetched
                } else {
                    initialTags
                }

                // Refresh Trending/For You and insert matching Shorts after current items without resetting current Short page
                loadTrendingFeed(silent = true)
                appendSimilarShortsAfter(video, resolvedTags)
            }
        }
    }

    fun toggleLikeDetail(detail: StreamDetail) {
        toggleLikeVideo(
            video = VideoSummary(
                url = detail.url,
                title = detail.title,
                channelName = detail.channelName,
                channelUrl = detail.channelUrl,
                channelAvatarUrl = detail.channelAvatarUrl,
                thumbnailUrl = detail.thumbnailUrl,
                durationSeconds = detail.durationSeconds,
                viewCount = detail.viewCount,
                uploadDateText = detail.uploadDateText,
                matchedTags = detail.tags.take(3),
                isShort = detail.isShort
            ),
            tags = detail.tags
        )
    }

    private fun appendSimilarShortsAfter(likedVideo: VideoSummary, tags: List<String>) {
        val currentState = _shortsFeedState.value as? FeedUiState.Success ?: return
        val existingList = currentState.videos
        val existingUrls = existingList.map { it.url }.toSet()
        viewModelScope.launch {
            val similar = runCatching {
                newPipeRepo.fetchSimilarShortsForLiked(
                    videoUrl = likedVideo.url,
                    title = likedVideo.title,
                    tags = tags,
                    channelName = likedVideo.channelName,
                    excludeUrls = existingUrls,
                    countryCode = preferences.value.contentRegion
                )
            }.getOrDefault(emptyList())
            if (similar.isNotEmpty()) {
                val latestState = _shortsFeedState.value as? FeedUiState.Success ?: return@launch
                val currentList = latestState.videos
                val currentIdx = currentList.indexOfFirst { it.url == likedVideo.url }
                val insertAt = if (currentIdx >= 0) (currentIdx + 1).coerceAtMost(currentList.size) else currentList.size
                val merged = (currentList.take(insertAt) + similar.take(6) + currentList.drop(insertAt))
                    .distinctBy { it.url }
                _shortsFeedState.value = FeedUiState.Success(merged)
            }
        }
    }

    private fun extractPreferenceKeywords(titles: List<String>, channelNames: List<String>): Set<String> {
        val stopWords = setOf(
            "the", "and", "for", "with", "this", "that", "from", "your", "you", "are", "was",
            "have", "has", "not", "but", "what", "when", "how", "why", "who", "all", "new",
            "video", "official", "full", "episode", "part", "live", "shorts", "2024", "2025", "2026"
        )
        val freq = mutableMapOf<String, Int>()
        titles.forEach { title ->
            title.lowercase()
                .split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 4 && !stopWords.contains(it) }
                .forEach { word -> freq[word] = (freq[word] ?: 0) + 1 }
        }
        channelNames.forEach { name ->
            name.lowercase()
                .split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 3 && !stopWords.contains(it) }
                .forEach { word -> freq[word] = (freq[word] ?: 0) + 2 }
        }
        return freq.entries
            .sortedByDescending { it.value }
            .take(8)
            .map { it.key }
            .toSet()
    }

    private fun buildInterestQueries(
        topChannels: List<String>,
        keywords: Set<String>,
        recentSearches: List<String> = emptyList()
    ): List<String> {
        val result = mutableListOf<String>()
        recentSearches.firstOrNull()?.takeIf { it.isNotBlank() }?.let { result.add(it) }
        val topChannel = topChannels.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
        if (!topChannel.isNullOrBlank()) result.add(topChannel)
        val kwList = keywords.toList()
        if (kwList.size >= 2) {
            result.add("${kwList[0]} ${kwList[1]}")
        } else if (kwList.size == 1) {
            result.add(kwList[0])
        }
        if (kwList.size >= 4) {
            result.add("${kwList[2]} ${kwList[3]}")
        }
        return result.distinct().take(3)
    }

    fun updateSearchQueryTyping(query: String) {
        suggestionJob?.cancel()
        if (query.isBlank()) {
            _searchSuggestions.value = emptyList()
            return
        }
        suggestionJob = viewModelScope.launch {
            kotlinx.coroutines.delay(250L)
            _searchSuggestions.value = newPipeRepo.fetchSearchSuggestions(query)
        }
    }

    fun clearSearch() {
        _searchSuggestions.value = emptyList()
        _searchState.value = SearchUiState.Idle
    }

    fun deleteSearchHistoryItem(query: String) {
        viewModelScope.launch {
            searchHistoryDao.deleteCaseInsensitive(query)
            loadTrendingFeed(silent = true)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            searchHistoryDao.clearAll()
            _toastMessages.tryEmit("Cleared saved search history.")
            loadTrendingFeed(silent = true)
        }
    }

    fun search(query: String, filter: String = "all") {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        _searchSuggestions.value = emptyList()
        viewModelScope.launch {
            searchHistoryDao.deleteCaseInsensitive(trimmed)
            searchHistoryDao.upsert(SearchHistoryEntity(query = trimmed, searchedAt = System.currentTimeMillis()))
            _hasPreferenceSignals.value = true
            _searchState.value = SearchUiState.Loading
            val filters = when (filter) {
                "videos" -> listOf("videos")
                "channels" -> listOf("channels")
                else -> emptyList()
            }
            runCatching {
                newPipeRepo.searchContent(trimmed, filters, preferences.value.contentRegion)
            }.onSuccess { bundle ->
                _searchState.value = SearchUiState.Success(
                    query = trimmed,
                    videos = bundle.videos,
                    channels = bundle.channels
                )
                // Keep home feed in sync with the user's latest saved search & tags
                loadTrendingFeed(silent = true)
                if (filter != "channels" && bundle.videos.isNotEmpty()) {
                    val refined = newPipeRepo.refineSearchResultsWithVideoTags(trimmed, bundle.videos)
                    val current = _searchState.value
                    if (current is SearchUiState.Success && current.query == trimmed) {
                        _searchState.value = current.copy(videos = refined)
                    }
                }
            }.onFailure { error ->
                _searchState.value = SearchUiState.Error(
                    error.localizedMessage ?: "Search failed. Check your connection."
                )
            }
        }
    }

    fun openVideo(
        summary: VideoSummary,
        startAudioOnly: Boolean = false,
        customQueue: List<VideoSummary>? = null,
        customQueueName: String? = null,
        customQueueStartIndex: Int = 0
    ) {
        _isPlayerExpanded.value = true
        viewModelScope.launch {
            if (customQueue == null) {
                val offline = downloadDao.getByUrl(summary.url)
                if (offline != null && VideoDownloadManager.isMediaAccessible(app, offline.localMediaPath)) {
                    playDownloadedVideo(offline, startAudioOnly = startAudioOnly || offline.isAudioOnly)
                    return@launch
                }
            }

            _playerSheetState.value = PlayerSheetState.Loading(summary)
            runCatching {
                newPipeRepo.fetchStreamDetail(summary.url)
            }.onSuccess { detail ->
                val useAudioOnly = startAudioOnly || preferences.value.defaultAudioOnlyBackground
                val chosenFormat = selectPreferredFormat(detail, useAudioOnly)
                if (chosenFormat == null) {
                    _playerSheetState.value = PlayerSheetState.Error(
                        summary,
                        "No playable stream formats were found for this video."
                    )
                    return@onSuccess
                }

                val fallbacks = buildFallbackFormats(detail, chosenFormat)
                _playerSheetState.value = PlayerSheetState.Ready(
                    detail = detail,
                    selectedFormat = chosenFormat,
                    isOffline = false
                )

                val fullPlaylist = customQueue.orEmpty()
                val queueUpNext = if (fullPlaylist.isNotEmpty()) emptyList() else detail.relatedVideos
                val resolvedStartIdx = if (fullPlaylist.isNotEmpty()) {
                    if (customQueueStartIndex in fullPlaylist.indices) {
                        customQueueStartIndex
                    } else {
                        fullPlaylist.indexOfFirst { it.url == detail.url || it.url == summary.url }.coerceAtLeast(0)
                    }
                } else {
                    0
                }
                playbackController.setOnlineQueue(
                    current = summary.copy(
                        url = detail.url,
                        title = detail.title,
                        channelName = detail.channelName,
                        channelUrl = detail.channelUrl,
                        thumbnailUrl = detail.thumbnailUrl
                    ),
                    upNext = queueUpNext,
                    qualityPref = preferences.value.preferredQuality,
                    playlistName = customQueueName,
                    fullPlaylist = fullPlaylist,
                    startIndex = resolvedStartIdx
                )
                playbackController.playRemoteStream(
                    videoUrl = detail.url,
                    format = chosenFormat,
                    fallbacks = fallbacks,
                    title = detail.title,
                    channelName = detail.channelName,
                    channelUrl = detail.channelUrl,
                    thumbnailUrl = detail.thumbnailUrl,
                    subtitles = detail.subtitles
                )

                historyDao.upsert(
                    WatchHistoryEntity(
                        videoUrl = detail.url,
                        title = detail.title,
                        channelName = detail.channelName,
                        channelUrl = detail.channelUrl,
                        thumbnailUrl = detail.thumbnailUrl,
                        durationSeconds = detail.durationSeconds
                    )
                )
            }.onFailure { error ->
                _playerSheetState.value = PlayerSheetState.Error(
                    summary,
                    error.localizedMessage ?: "Failed to extract video stream."
                )
            }
        }
    }

    fun playDownloadedVideo(entity: DownloadedVideoEntity, startAudioOnly: Boolean = entity.isAudioOnly) {
        if (!VideoDownloadManager.isMediaAccessible(app, entity.localMediaPath)) {
            _toastMessages.tryEmit("Offline file missing from storage.")
            return
        }
        _isPlayerExpanded.value = true
        val offlineMime = when {
            entity.localMediaPath.endsWith(".mp3", ignoreCase = true) ||
                entity.qualityLabel.contains("MP3", ignoreCase = true) -> "audio/mpeg"
            entity.isAudioOnly -> "audio/mp4"
            else -> "video/mp4"
        }
        val offlineFormat = StreamFormatOption(
            id = "offline",
            label = "Offline • ${entity.qualityLabel}",
            mimeType = offlineMime,
            url = entity.localMediaPath,
            kind = if (startAudioOnly || entity.isAudioOnly) StreamKind.AUDIO_ONLY else StreamKind.PROGRESSIVE
        )
        val detail = StreamDetail(
            url = entity.videoUrl,
            title = entity.title,
            channelName = entity.channelName,
            channelUrl = entity.channelUrl,
            channelAvatarUrl = "",
            subscriberCount = -1L,
            thumbnailUrl = entity.localThumbPath ?: "",
            description = "Playing offline from device storage (${entity.qualityLabel}).",
            durationSeconds = entity.durationSeconds,
            viewCount = -1L,
            likeCount = -1L,
            uploadDateText = "Downloaded offline",
            videoStreams = emptyList(),
            audioStreams = emptyList(),
            relatedVideos = emptyList()
        )
        _playerSheetState.value = PlayerSheetState.Ready(
            detail = detail,
            selectedFormat = offlineFormat,
            isOffline = true,
            offlineEntity = entity
        )
        playbackController.setOfflineQueue(entity.videoUrl, downloadedVideos.value)
        playbackController.playOfflineFile(
            videoUrl = entity.videoUrl,
            localFilePath = entity.localMediaPath,
            localThumbPath = entity.localThumbPath,
            title = entity.title,
            channelName = entity.channelName,
            channelUrl = entity.channelUrl,
            isAudioOnly = startAudioOnly || entity.isAudioOnly,
            startPositionMs = entity.lastPlaybackPositionMs
        )
    }

    fun switchFormat(format: StreamFormatOption) {
        val ready = _playerSheetState.value as? PlayerSheetState.Ready ?: return
        if (ready.isOffline) return
        val currentPos = playbackController.uiState.value.positionMs
        val currentSubId = playbackController.uiState.value.selectedSubtitleId
        _playerSheetState.value = ready.copy(selectedFormat = format)
        playbackController.playRemoteStream(
            videoUrl = ready.detail.url,
            format = format,
            fallbacks = buildFallbackFormats(ready.detail, format),
            title = ready.detail.title,
            channelName = ready.detail.channelName,
            channelUrl = ready.detail.channelUrl,
            thumbnailUrl = ready.detail.thumbnailUrl,
            subtitles = ready.detail.subtitles,
            selectedSubtitleId = currentSubId,
            startPositionMs = currentPos
        )
    }

    fun toggleAudioOnlyInPlayer() {
        val ready = _playerSheetState.value as? PlayerSheetState.Ready ?: return
        if (ready.isOffline) {
            val currentPos = playbackController.uiState.value.positionMs
            val nextAudioOnly = !playbackController.uiState.value.isAudioOnlyMode
            ready.offlineEntity?.let { entity ->
                playbackController.playOfflineFile(
                    videoUrl = entity.videoUrl,
                    localFilePath = entity.localMediaPath,
                    localThumbPath = entity.localThumbPath,
                    title = entity.title,
                    channelName = entity.channelName,
                    channelUrl = entity.channelUrl,
                    isAudioOnly = nextAudioOnly,
                    startPositionMs = currentPos
                )
            }
            return
        }
        val currentlyAudio = ready.selectedFormat?.isAudioOnly == true
        val target = if (currentlyAudio) {
            selectPreferredFormat(ready.detail, audioOnly = false)
        } else {
            ready.detail.audioStreams.firstOrNull()
        }
        if (target != null) {
            switchFormat(target)
        } else {
            _toastMessages.tryEmit("No alternate stream available for this video.")
        }
    }

    fun activateBackgroundPlayMode() {
        playbackController.setBackgroundPlayForced(true)
        viewModelScope.launch {
            prefsRepo.setBackgroundPlayEnabled(true)
        }
        _isPlayerExpanded.value = false
        _toastMessages.tryEmit("Background play active. Audio continues while minimized.")
    }

    fun expandPlayer() {
        if (playbackController.uiState.value.activeVideoUrl != null) {
            _isPlayerExpanded.value = true
        }
    }

    fun minimizePlayer() {
        _isPlayerExpanded.value = false
    }

    fun closePlayerCompletely() {
        saveOfflinePositionIfNeeded()
        playbackController.stopAndClear()
        _playerSheetState.value = PlayerSheetState.Closed
        _isPlayerExpanded.value = false
    }

    fun saveOfflinePositionIfNeeded() {
        val ready = _playerSheetState.value as? PlayerSheetState.Ready ?: return
        if (ready.isOffline) {
            val pos = playbackController.uiState.value.positionMs
            viewModelScope.launch {
                downloadDao.updatePosition(ready.detail.url, pos)
            }
        }
    }

    fun startDownload(detail: StreamDetail, format: StreamFormatOption, targetExtension: String? = null) {
        downloadManager.startDownload(detail, format, targetExtension = targetExtension) { result ->
            result.onSuccess {
                _toastMessages.tryEmit("Saved offline: ${detail.title}")
            }.onFailure { err ->
                _toastMessages.tryEmit("Download failed: ${err.localizedMessage ?: "Cancelled"}")
            }
        }
        val extSuffix = targetExtension?.takeIf { it != "auto" }?.uppercase()?.let { " -> $it" }.orEmpty()
        _toastMessages.tryEmit("Downloading ${detail.title} (${format.label}$extSuffix)")
    }

    fun openDownloadPicker(summary: VideoSummary) {
        if (activeDownloads.value.containsKey(summary.url)) {
            _toastMessages.tryEmit("Already downloading ${summary.title}")
            return
        }
        viewModelScope.launch {
            val existing = downloadDao.getByUrl(summary.url)
            if (existing != null && VideoDownloadManager.isMediaAccessible(app, existing.localMediaPath)) {
                _toastMessages.tryEmit("Already saved offline (${existing.qualityLabel})")
                return@launch
            }
            _downloadPickerState.value = DownloadPickerState.Loading(summary)
            runCatching {
                newPipeRepo.fetchStreamDetail(summary.url)
            }.onSuccess { detail ->
                if (_downloadPickerState.value is DownloadPickerState.Loading) {
                    _downloadPickerState.value = DownloadPickerState.Ready(detail)
                }
            }.onFailure { err ->
                if (_downloadPickerState.value is DownloadPickerState.Loading) {
                    _downloadPickerState.value = DownloadPickerState.Error(
                        summary,
                        err.localizedMessage ?: "Unable to fetch video download formats."
                    )
                }
            }
        }
    }

    fun closeDownloadPicker() {
        _downloadPickerState.value = DownloadPickerState.Closed
    }

    fun cancelDownload(videoUrl: String) {
        downloadManager.cancelDownload(videoUrl)
    }

    fun deleteDownload(entity: DownloadedVideoEntity) {
        viewModelScope.launch {
            if (playbackState.value.activeVideoUrl == entity.videoUrl && playbackState.value.isOfflinePlayback) {
                closePlayerCompletely()
            }
            downloadManager.deleteDownload(entity)
            _toastMessages.tryEmit("Deleted offline copy.")
        }
    }

    fun openChannel(channelName: String, channelUrl: String) {
        if (channelUrl.isBlank()) return
        _channelSheetState.value = ChannelSheetState.Loading(channelName, channelUrl)
        viewModelScope.launch {
            runCatching {
                newPipeRepo.fetchChannelDetail(channelUrl)
            }.onSuccess { detail ->
                _channelSheetState.value = ChannelSheetState.Ready(detail)
                if (subscriptionDao.getByUrl(detail.url) != null) {
                    cacheChannelVideos(detail)
                }
            }.onFailure { error ->
                _channelSheetState.value = ChannelSheetState.Error(
                    channelName,
                    channelUrl,
                    error.localizedMessage ?: "Unable to load channel."
                )
            }
        }
    }

    fun closeChannel() {
        _channelSheetState.value = ChannelSheetState.Closed
    }

    fun toggleSubscription(
        channelUrl: String,
        channelName: String,
        avatarUrl: String = "",
        subscriberCount: Long = -1L,
        description: String = "",
        groupTag: String = "General"
    ) {
        if (channelUrl.isBlank()) return
        viewModelScope.launch {
            val existing = subscriptionDao.getByUrl(channelUrl)
            if (existing != null) {
                subscriptionDao.deleteByUrl(channelUrl)
                cachedVideoDao.deleteForChannel(channelUrl)
                _toastMessages.tryEmit("Unsubscribed from $channelName")
            } else {
                subscriptionDao.upsert(
                    SubscriptionEntity(
                        channelUrl = channelUrl,
                        channelName = channelName.ifBlank { "Channel" },
                        avatarUrl = avatarUrl,
                        subscriberCount = subscriberCount,
                        description = description,
                        groupTag = groupTag
                    )
                )
                _toastMessages.tryEmit("Subscribed offline to $channelName")
                runCatching { newPipeRepo.fetchChannelDetail(channelUrl) }
                    .onSuccess { detail ->
                        subscriptionDao.upsert(
                            SubscriptionEntity(
                                channelUrl = detail.url,
                                channelName = detail.name,
                                avatarUrl = detail.avatarUrl.ifBlank { avatarUrl },
                                subscriberCount = detail.subscriberCount,
                                description = detail.description,
                                groupTag = groupTag
                            )
                        )
                        cacheChannelVideos(detail)
                    }
            }
        }
    }

    fun updateSubscriptionGroup(channelUrl: String, groupTag: String) {
        viewModelScope.launch {
            subscriptionDao.updateGroup(channelUrl, groupTag.ifBlank { "General" })
            _toastMessages.tryEmit("Moved to $groupTag")
        }
    }

    fun toggleSubscriptionNotifications(channelUrl: String, enabled: Boolean) {
        viewModelScope.launch {
            subscriptionDao.updateNotifications(channelUrl, enabled)
        }
    }

    fun refreshSubscriptionsFeed() {
        if (_isRefreshingSubscriptions.value) return
        viewModelScope.launch {
            _isRefreshingSubscriptions.value = true
            val subs = subscriptionDao.getAllOnce()
            var updatedCount = 0
            subs.forEach { sub ->
                runCatching { newPipeRepo.fetchChannelDetail(sub.channelUrl) }
                    .onSuccess { detail ->
                        cacheChannelVideos(detail)
                        updatedCount++
                    }
            }
            _isRefreshingSubscriptions.value = false
            if (subs.isEmpty()) {
                _toastMessages.tryEmit("Subscribe to channels first to build your offline feed.")
            } else {
                _toastMessages.tryEmit("Synced $updatedCount/${subs.size} channels for offline browsing.")
            }
        }
    }

    suspend fun exportSubscriptionsJson(): String = withContext(Dispatchers.IO) {
        val subs = subscriptionDao.getAllOnce()
        val export = NewPipeSubscriptionExport(
            subscriptions = subs.map {
                NewPipeSubscriptionItem(
                    url = it.channelUrl,
                    name = it.channelName,
                    avatarUrl = it.avatarUrl,
                    groupTag = it.groupTag,
                    subscriberCount = it.subscriberCount
                )
            }
        )
        json.encodeToString(NewPipeSubscriptionExport.serializer(), export)
    }

    fun importSubscriptionsJson(rawJson: String) {
        viewModelScope.launch {
            runCatching {
                val parsed = json.decodeFromString(NewPipeSubscriptionExport.serializer(), rawJson)
                val entities = parsed.subscriptions.map {
                    SubscriptionEntity(
                        channelUrl = it.url,
                        channelName = it.name,
                        avatarUrl = it.avatarUrl,
                        subscriberCount = it.subscriberCount,
                        description = "",
                        groupTag = it.groupTag.ifBlank { "General" }
                    )
                }
                subscriptionDao.upsertAll(entities)
                entities.size
            }.onSuccess { count ->
                _toastMessages.tryEmit("Imported $count subscriptions into offline storage.")
            }.onFailure { err ->
                _toastMessages.tryEmit("Import failed: ${err.localizedMessage ?: "Invalid JSON"}")
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setBackgroundPlayEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBackgroundPlayEnabled(enabled) }
    }

    fun setDefaultAudioOnlyBackground(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDefaultAudioOnlyBackground(enabled) }
    }

    fun setPreferredQuality(quality: String) {
        viewModelScope.launch { prefsRepo.setPreferredQuality(quality) }
    }

    fun setShowShortsSection(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setShowShortsSection(enabled)
            if (enabled && _shortsFeedState.value !is FeedUiState.Success) {
                loadShortsFeed()
            }
        }
    }

    fun setDefaultOpenShorts(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDefaultOpenShorts(enabled)
            if (enabled && _shortsFeedState.value !is FeedUiState.Success) {
                loadShortsFeed()
            }
        }
    }

    fun setShortsAutoScrollDefault(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShortsAutoScrollDefault(enabled) }
    }

    fun quickSaveWatchLater(video: VideoSummary) {
        if (video.url.isBlank()) return
        viewModelScope.launch {
            val allPlaylists = playlistDao.getAllPlaylistsOnce()
            val watchLater = allPlaylists.firstOrNull { it.name.equals("Watch Later", ignoreCase = true) }
            val playlistId = watchLater?.id ?: playlistDao.insertPlaylist(
                PlaylistEntity(name = "Watch Later", thumbnailUrl = video.thumbnailUrl)
            )
            val existingItems = playlistDao.getItemsForPlaylistOnce(playlistId)
            if (existingItems.any { it.videoUrl == video.url }) {
                _toastMessages.tryEmit("Already saved in Watch Later")
            } else {
                playlistDao.upsertItem(
                    PlaylistItemEntity(
                        playlistId = playlistId,
                        videoUrl = video.url,
                        title = video.title,
                        channelName = video.channelName,
                        channelUrl = video.channelUrl,
                        thumbnailUrl = video.thumbnailUrl,
                        durationSeconds = video.durationSeconds,
                        viewCount = video.viewCount,
                        uploadDateText = video.uploadDateText,
                        positionIndex = existingItems.size
                    )
                )
                if (watchLater != null && watchLater.thumbnailUrl.isBlank() && video.thumbnailUrl.isNotBlank()) {
                    playlistDao.updatePlaylistThumbnail(playlistId, video.thumbnailUrl)
                }
                _toastMessages.tryEmit("Saved to Watch Later")
            }
        }
    }

    fun setDownloadFolder(treeUri: Uri) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            app.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrDefault("")
        val label = docId.substringAfter(":", docId).ifBlank { "YT+" }
        viewModelScope.launch {
            prefsRepo.setDownloadFolder(treeUri.toString(), label)
            _toastMessages.tryEmit("Save folder set to $label/video & $label/audio")
        }
    }

    fun resetDownloadFolder() {
        viewModelScope.launch {
            prefsRepo.setDownloadFolder("", "")
            _toastMessages.tryEmit("Reset save folder to Download/YT+/video & audio")
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            historyDao.clearAll()
            _toastMessages.tryEmit("Cleared local watch history.")
        }
    }

    fun openPlaylistPicker(video: VideoSummary) {
        _playlistPickerVideo.value = video
    }

    fun closePlaylistPicker() {
        _playlistPickerVideo.value = null
    }

    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            playlistDao.insertPlaylist(PlaylistEntity(name = clean))
            _toastMessages.tryEmit("Created playlist \"$clean\"")
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            playlistDao.updatePlaylistName(playlistId, clean)
            _toastMessages.tryEmit("Renamed playlist to \"$clean\"")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            playlistDao.deleteItemsForPlaylist(playlistId)
            playlistDao.deletePlaylistById(playlistId)
            _toastMessages.tryEmit("Deleted playlist.")
        }
    }

    fun addVideoToPlaylist(playlistId: Long, video: VideoSummary) {
        viewModelScope.launch {
            val existing = playlistDao.getItemsForPlaylistOnce(playlistId)
            playlistDao.upsertItem(
                PlaylistItemEntity(
                    playlistId = playlistId,
                    videoUrl = video.url,
                    title = video.title,
                    channelName = video.channelName,
                    channelUrl = video.channelUrl,
                    thumbnailUrl = video.thumbnailUrl,
                    durationSeconds = video.durationSeconds,
                    viewCount = video.viewCount,
                    uploadDateText = video.uploadDateText,
                    positionIndex = existing.size
                )
            )
            val playlist = playlistDao.getPlaylistById(playlistId)
            if (playlist != null && playlist.thumbnailUrl.isBlank() && video.thumbnailUrl.isNotBlank()) {
                playlistDao.updatePlaylistThumbnail(playlistId, video.thumbnailUrl)
            }
            _toastMessages.tryEmit("Added to ${playlist?.name ?: "playlist"}")
        }
    }

    fun createPlaylistAndAddVideo(name: String, video: VideoSummary) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val newId = playlistDao.insertPlaylist(
                PlaylistEntity(name = clean, thumbnailUrl = video.thumbnailUrl)
            )
            playlistDao.upsertItem(
                PlaylistItemEntity(
                    playlistId = newId,
                    videoUrl = video.url,
                    title = video.title,
                    channelName = video.channelName,
                    channelUrl = video.channelUrl,
                    thumbnailUrl = video.thumbnailUrl,
                    durationSeconds = video.durationSeconds,
                    viewCount = video.viewCount,
                    uploadDateText = video.uploadDateText,
                    positionIndex = 0
                )
            )
            _toastMessages.tryEmit("Created \"$clean\" and added video.")
        }
    }

    fun removeVideoFromPlaylist(playlistId: Long, videoUrl: String) {
        viewModelScope.launch {
            playlistDao.removeItem(playlistId, videoUrl)
            _toastMessages.tryEmit("Removed video from playlist.")
        }
    }

    fun playPlaylist(items: List<PlaylistItemEntity>, startIndex: Int = 0, playlistName: String = "Playlist") {
        if (items.isEmpty()) return
        val queue = items.map {
            VideoSummary(
                url = it.videoUrl,
                title = it.title,
                channelName = it.channelName,
                channelUrl = it.channelUrl,
                thumbnailUrl = it.thumbnailUrl,
                durationSeconds = it.durationSeconds,
                viewCount = it.viewCount,
                uploadDateText = it.uploadDateText
            )
        }
        val clampedStart = startIndex.coerceIn(0, queue.lastIndex)
        val target = queue[clampedStart]
        openVideo(
            summary = target,
            startAudioOnly = false,
            customQueue = queue,
            customQueueName = playlistName,
            customQueueStartIndex = clampedStart
        )
    }

    fun selectPlaylistTrack(index: Int) {
        playbackController.jumpToOnlineQueueIndex(index)
    }

    suspend fun exportPlaylistsJson(playlistId: Long? = null): String = withContext(Dispatchers.IO) {
        val targetPlaylists = if (playlistId != null) {
            listOfNotNull(playlistDao.getPlaylistById(playlistId))
        } else {
            playlistDao.getAllPlaylistsOnce()
        }
        val exportItems = targetPlaylists.map { pl ->
            val items = playlistDao.getItemsForPlaylistOnce(pl.id)
            PlaylistExportItem(
                name = pl.name,
                thumbnailUrl = pl.thumbnailUrl,
                videos = items.map { item ->
                    PlaylistVideoExportItem(
                        url = item.videoUrl,
                        title = item.title,
                        channelName = item.channelName,
                        channelUrl = item.channelUrl,
                        thumbnailUrl = item.thumbnailUrl,
                        durationSeconds = item.durationSeconds,
                        viewCount = item.viewCount,
                        uploadDateText = item.uploadDateText
                    )
                }
            )
        }
        val bundle = YtPlusPlaylistExport(playlists = exportItems)
        json.encodeToString(YtPlusPlaylistExport.serializer(), bundle)
    }

    fun importPlaylistsInput(rawInput: String, customName: String = "") {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _isImportingPlaylist.value = true
            runCatching {
                when {
                    trimmed.startsWith("{") || trimmed.startsWith("[") -> {
                        importPlaylistsFromJson(trimmed, customName)
                    }
                    trimmed.startsWith("http://", ignoreCase = true) ||
                        trimmed.startsWith("https://", ignoreCase = true) ||
                        trimmed.startsWith("PL") -> {
                        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotBlank() }
                        if (lines.size == 1 && (lines.first().contains("list=") || lines.first().startsWith("PL"))) {
                            val url = if (lines.first().startsWith("PL")) {
                                "https://www.youtube.com/playlist?list=${lines.first()}"
                            } else {
                                lines.first()
                            }
                            val extracted = newPipeRepo.fetchPlaylistFromUrl(url)
                            val plName = customName.trim().ifBlank { extracted.name }
                            val plId = playlistDao.insertPlaylist(
                                PlaylistEntity(name = plName, thumbnailUrl = extracted.thumbnailUrl)
                            )
                            val entities = extracted.videos.mapIndexed { idx, v ->
                                PlaylistItemEntity(
                                    playlistId = plId,
                                    videoUrl = v.url,
                                    title = v.title,
                                    channelName = v.channelName,
                                    channelUrl = v.channelUrl,
                                    thumbnailUrl = v.thumbnailUrl,
                                    durationSeconds = v.durationSeconds,
                                    viewCount = v.viewCount,
                                    uploadDateText = v.uploadDateText,
                                    positionIndex = idx
                                )
                            }
                            playlistDao.upsertItems(entities)
                            "Imported \"$plName\" (${entities.size} videos)"
                        } else {
                            importVideoUrlsList(lines, customName)
                        }
                    }
                    else -> error("Enter valid playlist JSON or a YouTube playlist URL.")
                }
            }.onSuccess { message ->
                _toastMessages.tryEmit(message)
            }.onFailure { err ->
                _toastMessages.tryEmit("Playlist import failed: ${err.localizedMessage ?: "Invalid input"}")
            }
            _isImportingPlaylist.value = false
        }
    }

    private suspend fun importPlaylistsFromJson(rawJson: String, fallbackName: String): String {
        val parsedList: List<PlaylistExportItem> = runCatching {
            json.decodeFromString(YtPlusPlaylistExport.serializer(), rawJson).playlists
        }.recoverCatching {
            listOf(json.decodeFromString(PlaylistExportItem.serializer(), rawJson))
        }.recoverCatching {
            val videos = json.decodeFromString(
                kotlinx.serialization.builtins.ListSerializer(PlaylistVideoExportItem.serializer()),
                rawJson
            )
            listOf(
                PlaylistExportItem(
                    name = fallbackName.ifBlank { "Imported Playlist" },
                    thumbnailUrl = videos.firstOrNull()?.thumbnailUrl.orEmpty(),
                    videos = videos
                )
            )
        }.getOrThrow()

        var totalVideos = 0
        parsedList.forEach { pl ->
            val plName = pl.name.ifBlank { fallbackName.ifBlank { "Imported Playlist" } }
            val thumb = pl.thumbnailUrl.ifBlank { pl.videos.firstOrNull()?.thumbnailUrl.orEmpty() }
            val newId = playlistDao.insertPlaylist(PlaylistEntity(name = plName, thumbnailUrl = thumb))
            val items = pl.videos.filter { it.url.isNotBlank() }.mapIndexed { idx, v ->
                PlaylistItemEntity(
                    playlistId = newId,
                    videoUrl = v.url,
                    title = v.title.ifBlank { v.url },
                    channelName = v.channelName,
                    channelUrl = v.channelUrl,
                    thumbnailUrl = v.thumbnailUrl,
                    durationSeconds = v.durationSeconds,
                    viewCount = v.viewCount,
                    uploadDateText = v.uploadDateText,
                    positionIndex = idx
                )
            }
            playlistDao.upsertItems(items)
            totalVideos += items.size
        }
        return "Imported ${parsedList.size} playlist(s) with $totalVideos video(s)."
    }

    private suspend fun importVideoUrlsList(urls: List<String>, customName: String): String {
        val valid = urls.filter { it.startsWith("http://") || it.startsWith("https://") }
        if (valid.isEmpty()) error("No valid video URLs found.")
        val plName = customName.trim().ifBlank { "Imported URL Playlist" }
        val plId = playlistDao.insertPlaylist(PlaylistEntity(name = plName))
        val items = valid.mapIndexed { idx, url ->
            val fetched = runCatching { newPipeRepo.fetchStreamDetail(url) }.getOrNull()
            PlaylistItemEntity(
                playlistId = plId,
                videoUrl = fetched?.url ?: url,
                title = fetched?.title?.ifBlank { url } ?: url,
                channelName = fetched?.channelName.orEmpty(),
                channelUrl = fetched?.channelUrl.orEmpty(),
                thumbnailUrl = fetched?.thumbnailUrl.orEmpty(),
                durationSeconds = fetched?.durationSeconds ?: 0L,
                viewCount = fetched?.viewCount ?: -1L,
                uploadDateText = fetched?.uploadDateText.orEmpty(),
                positionIndex = idx
            )
        }
        playlistDao.upsertItems(items)
        items.firstOrNull { it.thumbnailUrl.isNotBlank() }?.let { firstWithThumb ->
            playlistDao.updatePlaylistThumbnail(plId, firstWithThumb.thumbnailUrl)
        }
        return "Imported \"$plName\" (${items.size} videos)."
    }

    private suspend fun cacheChannelVideos(detail: ChannelDetail) {
        val entities = detail.videos.take(15).map { video ->
            CachedChannelVideoEntity(
                videoUrl = video.url,
                channelUrl = detail.url,
                channelName = detail.name,
                channelAvatarUrl = detail.avatarUrl,
                title = video.title,
                thumbnailUrl = video.thumbnailUrl,
                durationSeconds = video.durationSeconds,
                viewCount = video.viewCount,
                uploadDateText = video.uploadDateText
            )
        }
        cachedVideoDao.upsertAll(entities)
    }

    private fun selectPreferredFormat(detail: StreamDetail, audioOnly: Boolean): StreamFormatOption? {
        if (audioOnly) {
            return detail.audioStreams.firstOrNull() ?: detail.videoStreams.lastOrNull()
        }
        val preferred = preferences.value.preferredQuality
        return detail.videoStreams.firstOrNull { it.resolution.contains(preferred, ignoreCase = true) }
            ?: detail.videoStreams.firstOrNull { it.kind == StreamKind.PROGRESSIVE }
            ?: detail.videoStreams.firstOrNull()
            ?: detail.audioStreams.firstOrNull()
    }

    private fun buildFallbackFormats(detail: StreamDetail, primary: StreamFormatOption): List<StreamFormatOption> {
        val list = mutableListOf<StreamFormatOption>()
        // Prioritize progressive MP4 fallback, then other video resolutions, then HLS/DASH, then audio
        detail.videoStreams.filter { it.id != primary.id && it.kind == StreamKind.PROGRESSIVE }.forEach { list.add(it) }
        detail.videoStreams.filter { it.id != primary.id && it.kind != StreamKind.PROGRESSIVE }.forEach { list.add(it) }
        if (detail.hlsUrl.isNotBlank()) {
            list.add(
                StreamFormatOption(
                    id = "fallback_hls",
                    label = "Auto (HLS)",
                    mimeType = "application/x-mpegURL",
                    url = detail.hlsUrl,
                    kind = StreamKind.HLS,
                    resolution = "Auto"
                )
            )
        }
        if (detail.dashMpdUrl.isNotBlank()) {
            list.add(
                StreamFormatOption(
                    id = "fallback_dash",
                    label = "Auto (DASH)",
                    mimeType = "application/dash+xml",
                    url = detail.dashMpdUrl,
                    kind = StreamKind.DASH,
                    resolution = "Auto"
                )
            )
        }
        detail.audioStreams.firstOrNull()?.let { list.add(it) }
        return list
    }
}
