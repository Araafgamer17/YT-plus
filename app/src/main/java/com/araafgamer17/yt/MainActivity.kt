package com.araafgamer17.yt

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.araafgamer17.yt.playback.PipUtils
import com.araafgamer17.yt.playback.PipUtils.findComponentActivity
import com.araafgamer17.yt.ui.components.MiniPlayerBar
import com.araafgamer17.yt.ui.screens.AddToPlaylistSheet
import com.araafgamer17.yt.ui.screens.ChannelSheet
import com.araafgamer17.yt.ui.screens.DownloadsScreen
import com.araafgamer17.yt.ui.screens.ExploreScreen
import com.araafgamer17.yt.ui.screens.HistoryScreen
import com.araafgamer17.yt.ui.screens.PlayerSheet
import com.araafgamer17.yt.ui.screens.PlaylistsScreen
import com.araafgamer17.yt.ui.screens.SearchScreen
import com.araafgamer17.yt.ui.screens.SettingsSheet
import com.araafgamer17.yt.ui.screens.ShortsScreen
import com.araafgamer17.yt.ui.screens.StreamPickerSheet
import com.araafgamer17.yt.ui.screens.SubscriptionsScreen
import com.araafgamer17.yt.ui.theme.YtPlusTheme
import com.araafgamer17.yt.ui.viewmodel.ChannelSheetState
import com.araafgamer17.yt.ui.viewmodel.DownloadPickerState
import com.araafgamer17.yt.ui.viewmodel.PlayerSheetState
import com.araafgamer17.yt.ui.viewmodel.YtPlusViewModel
import kotlinx.coroutines.launch

enum class YtNavSection(val label: String) {
    TRENDING("Trending"),
    SHORTS("Shorts"),
    SUBSCRIPTIONS("Subscriptions"),
    PLAYLISTS("Playlists"),
    DOWNLOADS("Downloads"),
    HISTORY("History")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: YtPlusViewModel = viewModel()
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            YtPlusTheme(themeMode = preferences.themeMode) {
                YtPlusRoot(viewModel = viewModel)
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YtPlusRoot(viewModel: YtPlusViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val keyboard = LocalSoftwareKeyboardController.current

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val feedState by viewModel.feedState.collectAsStateWithLifecycle()
    val feedMode by viewModel.feedMode.collectAsStateWithLifecycle()
    val hasPreferenceSignals by viewModel.hasPreferenceSignals.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val suggestions by viewModel.searchSuggestions.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val cachedSubVideos by viewModel.cachedSubscriptionVideos.collectAsStateWithLifecycle()
    val downloadedVideos by viewModel.downloadedVideos.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val likedVideos by viewModel.likedVideos.collectAsStateWithLifecycle()
    val shortsFeedState by viewModel.shortsFeedState.collectAsStateWithLifecycle()
    val shortsFocusTag by viewModel.shortsFocusTag.collectAsStateWithLifecycle()
    val shortsDetailCache by viewModel.shortsDetailCache.collectAsStateWithLifecycle()
    val shortsCommentsState by viewModel.shortsCommentsState.collectAsStateWithLifecycle()
    val isRefreshingShorts by viewModel.isRefreshingShorts.collectAsStateWithLifecycle()
    val isLoadingMoreShorts by viewModel.isLoadingMoreShorts.collectAsStateWithLifecycle()
    val shortsShuffleToken by viewModel.shortsShuffleToken.collectAsStateWithLifecycle()
    val initialPreferencesLoaded by viewModel.initialPreferencesLoaded.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val player by viewModel.playbackController.playerState.collectAsStateWithLifecycle()
    val playerSheetState by viewModel.playerSheetState.collectAsStateWithLifecycle()
    val isPlayerExpanded by viewModel.isPlayerExpanded.collectAsStateWithLifecycle()
    val channelSheetState by viewModel.channelSheetState.collectAsStateWithLifecycle()
    val downloadPickerState by viewModel.downloadPickerState.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistItems by viewModel.playlistItems.collectAsStateWithLifecycle()
    val playlistPickerVideo by viewModel.playlistPickerVideo.collectAsStateWithLifecycle()
    val isImportingPlaylist by viewModel.isImportingPlaylist.collectAsStateWithLifecycle()
    val isRefreshingSubs by viewModel.isRefreshingSubscriptions.collectAsStateWithLifecycle()

    var activeSection by rememberSaveable { mutableStateOf(YtNavSection.TRENDING) }
    var appliedStartupSection by rememberSaveable { mutableStateOf(false) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var isInPipMode by remember { mutableStateOf(false) }

    val visibleTabs = remember(preferences.showShortsSection) {
        buildList {
            add(YtNavSection.TRENDING)
            if (preferences.showShortsSection) add(YtNavSection.SHORTS)
            add(YtNavSection.SUBSCRIPTIONS)
            add(YtNavSection.PLAYLISTS)
            add(YtNavSection.DOWNLOADS)
        }
    }

    LaunchedEffect(initialPreferencesLoaded, preferences) {
        if (initialPreferencesLoaded && !appliedStartupSection) {
            if (preferences.showShortsSection && preferences.defaultOpenShorts) {
                activeSection = YtNavSection.SHORTS
            }
            appliedStartupSection = true
        }
    }

    LaunchedEffect(preferences.showShortsSection) {
        if (!preferences.showShortsSection && activeSection == YtNavSection.SHORTS) {
            activeSection = YtNavSection.TRENDING
        }
    }

    val shouldAutoEnterPip = isPlayerExpanded &&
        playerSheetState is PlayerSheetState.Ready &&
        !playbackState.isAudioOnlyMode &&
        playbackState.isPlaying

    DisposableEffect(context) {
        val activity = context.findComponentActivity()
        if (activity != null) {
            isInPipMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activity.isInPictureInPictureMode
            } else {
                false
            }
            val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
                isInPipMode = info.isInPictureInPictureMode
            }
            activity.addOnPictureInPictureModeChangedListener(listener)
            onDispose { activity.removeOnPictureInPictureModeChangedListener(listener) }
        } else {
            onDispose { }
        }
    }

    val currentShouldAutoEnterPip by rememberUpdatedState(shouldAutoEnterPip)
    val currentPlayer by rememberUpdatedState(player)
    val currentIsPlaying by rememberUpdatedState(playbackState.isPlaying)

    if (Build.VERSION.SDK_INT in Build.VERSION_CODES.O until Build.VERSION_CODES.S) {
        DisposableEffect(context) {
            val activity = context.findComponentActivity()
            val listener = Runnable {
                if (currentShouldAutoEnterPip && activity != null) {
                    runCatching {
                        val params = PipUtils.buildPipParams(
                            context = context,
                            player = currentPlayer,
                            isPlaying = currentIsPlaying,
                            autoEnterEnabled = false,
                            sourceRect = null
                        )
                        activity.enterPictureInPictureMode(params)
                    }
                }
            }
            activity?.addOnUserLeaveHintListener(listener)
            onDispose { activity?.removeOnUserLeaveHintListener(listener) }
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isInPipMode) {
        DisposableEffect(context) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    if (intent?.action != PipUtils.ACTION_PIP_CONTROL) return
                    when (intent.getIntExtra(PipUtils.EXTRA_CONTROL_TYPE, 0)) {
                        PipUtils.CONTROL_PREVIOUS -> viewModel.playbackController.skipToPrevious()
                        PipUtils.CONTROL_PLAY_PAUSE -> viewModel.playbackController.togglePlayPause()
                        PipUtils.CONTROL_NEXT -> viewModel.playbackController.skipToNext()
                    }
                }
            }
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(PipUtils.ACTION_PIP_CONTROL),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            onDispose {
                runCatching { context.unregisterReceiver(receiver) }
            }
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {}
    )
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DisposableEffect(lifecycleOwner, preferences.backgroundPlayEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.saveOfflinePositionIfNeeded()
                val currentlyInPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                    (context.findComponentActivity()?.isInPictureInPictureMode == true)
                if (!currentlyInPip) {
                    viewModel.playbackController.onAppBackgrounded(preferences.backgroundPlayEnabled)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val hasTopOverlayOpen = isPlayerExpanded ||
        channelSheetState !is ChannelSheetState.Closed ||
        showSettings ||
        downloadPickerState !is DownloadPickerState.Closed ||
        playlistPickerVideo != null

    val subscribedUrls = remember(subscriptions) { subscriptions.map { it.channelUrl }.toSet() }
    val downloadedUrls = remember(downloadedVideos) { downloadedVideos.map { it.videoUrl }.toSet() }
    val likedUrls = remember(likedVideos) { likedVideos.map { it.videoUrl }.toSet() }

    Box(modifier = Modifier.fillMaxSize()) {
        // Return from any secondary tab/section (Shorts, Subscriptions, Playlists, Downloads, History) to Trending Home before exiting
        if (!isInPipMode &&
            !drawerState.isOpen &&
            !isSearchActive &&
            activeSection != YtNavSection.TRENDING &&
            !hasTopOverlayOpen
        ) {
            BackHandler {
                activeSection = YtNavSection.TRENDING
            }
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = !isInPipMode && !isPlayerExpanded && channelSheetState is ChannelSheetState.Closed,
            drawerContent = {
                ModalDrawerSheet(
                    drawerShape = RectangleShape,
                    drawerContainerColor = MaterialTheme.colorScheme.surface
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primary)
                            .statusBarsPadding()
                            .padding(start = 8.dp, end = 20.dp, top = 10.dp, bottom = 20.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.close() } },
                                    modifier = Modifier.testTag("drawer_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Close navigation drawer",
                                        tint = Color.White
                                    )
                                }
                                Text(
                                    text = "YT+",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "NewPipe Core • Offline & Background Play",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    NavigationDrawerItem(
                        label = { Text("Trending", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        selected = !isSearchActive && activeSection == YtNavSection.TRENDING,
                        shape = RectangleShape,
                        icon = { Icon(Icons.Filled.Whatshot, contentDescription = null) },
                        onClick = {
                            isSearchActive = false
                            activeSection = YtNavSection.TRENDING
                            scope.launch { drawerState.close() }
                        }
                    )
                    if (preferences.showShortsSection) {
                        NavigationDrawerItem(
                            label = { Text("Shorts", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            selected = !isSearchActive && activeSection == YtNavSection.SHORTS,
                            shape = RectangleShape,
                            icon = { Icon(Icons.Filled.Bolt, contentDescription = null) },
                            modifier = Modifier.testTag("drawer_shorts_item"),
                            onClick = {
                                isSearchActive = false
                                activeSection = YtNavSection.SHORTS
                                scope.launch { drawerState.close() }
                            }
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text("Subscriptions (Offline)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        selected = !isSearchActive && activeSection == YtNavSection.SUBSCRIPTIONS,
                        shape = RectangleShape,
                        icon = { Icon(Icons.Filled.Subscriptions, contentDescription = null) },
                        onClick = {
                            isSearchActive = false
                            activeSection = YtNavSection.SUBSCRIPTIONS
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text("Playlists", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        selected = !isSearchActive && activeSection == YtNavSection.PLAYLISTS,
                        shape = RectangleShape,
                        icon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null) },
                        onClick = {
                            isSearchActive = false
                            activeSection = YtNavSection.PLAYLISTS
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text("Downloads (Offline)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        selected = !isSearchActive && activeSection == YtNavSection.DOWNLOADS,
                        shape = RectangleShape,
                        icon = { Icon(Icons.Filled.Download, contentDescription = null) },
                        onClick = {
                            isSearchActive = false
                            activeSection = YtNavSection.DOWNLOADS
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text("Watch History", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        selected = !isSearchActive && activeSection == YtNavSection.HISTORY,
                        shape = RectangleShape,
                        icon = { Icon(Icons.Filled.History, contentDescription = null) },
                        onClick = {
                            isSearchActive = false
                            activeSection = YtNavSection.HISTORY
                            scope.launch { drawerState.close() }
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text("Settings", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        selected = false,
                        shape = RectangleShape,
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            showSettings = true
                        }
                    )
                }
            }
        ) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.navigationBarsPadding()
                    )
                },
                topBar = {
                    Column(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface)
                            .statusBarsPadding()
                    ) {
                        if (isSearchActive) {
                            // Classic NewPipe inline Top Search Bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = {
                                    isSearchActive = false
                                    searchQuery = ""
                                    viewModel.clearSearch()
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search")
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = {
                                        searchQuery = it
                                        viewModel.updateSearchQueryTyping(it)
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            keyboard?.hide()
                                            viewModel.search(searchQuery)
                                        }
                                    ),
                                    decorationBox = { inner ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = "Search YT+...",
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            inner()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 6.dp)
                                        .testTag("search_input")
                                )
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = {
                                        searchQuery = ""
                                        viewModel.updateSearchQueryTyping("")
                                    }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear")
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        keyboard?.hide()
                                        viewModel.search(searchQuery)
                                    },
                                    modifier = Modifier.testTag("search_submit_btn")
                                ) {
                                    Icon(Icons.Filled.Search, contentDescription = "Search")
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        } else {
                            TopAppBar(
                                windowInsets = WindowInsets(0, 0, 0, 0),
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    titleContentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                navigationIcon = {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("drawer_menu_button")
                                    ) {
                                        Icon(Icons.Filled.Menu, contentDescription = "Menu")
                                    }
                                },
                                title = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RectangleShape
                                        ) {
                                            Text(
                                                text = "YT+",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = activeSection.label,
                                            style = MaterialTheme.typography.titleLarge,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                actions = {
                                    if (activeSection == YtNavSection.TRENDING) {
                                        IconButton(
                                            onClick = { viewModel.loadTrendingFeed() },
                                            modifier = Modifier.testTag("explore_refresh_button")
                                        ) {
                                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                                        }
                                    } else if (activeSection == YtNavSection.SHORTS) {
                                        IconButton(
                                            onClick = { viewModel.loadShortsFeed(shuffle = true) },
                                            enabled = !isRefreshingShorts,
                                            modifier = Modifier.testTag("top_shorts_shuffle_button")
                                        ) {
                                            Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle Shorts")
                                        }
                                    }
                                    IconButton(
                                        onClick = { isSearchActive = true },
                                        modifier = Modifier.testTag("top_search_button")
                                    ) {
                                        Icon(Icons.Filled.Search, contentDescription = "Search")
                                    }
                                }
                            )

                            // Clean scrollable single-line Tab strip across all mobile DPIs
                            if (activeSection in visibleTabs) {
                                ScrollableTabRow(
                                    selectedTabIndex = visibleTabs.indexOf(activeSection).coerceAtLeast(0),
                                    edgePadding = 8.dp,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ) {
                                    visibleTabs.forEach { section ->
                                        val tabTag = when (section) {
                                            YtNavSection.TRENDING -> "nav_explore"
                                            YtNavSection.SHORTS -> "nav_shorts"
                                            YtNavSection.SUBSCRIPTIONS -> "nav_subs"
                                            YtNavSection.PLAYLISTS -> "nav_playlists"
                                            YtNavSection.DOWNLOADS -> "nav_offline"
                                            YtNavSection.HISTORY -> "nav_history"
                                        }
                                        val tabText = when (section) {
                                            YtNavSection.PLAYLISTS -> "Playlists (${playlists.size})"
                                            YtNavSection.DOWNLOADS -> "Downloads (${downloadedVideos.size})"
                                            else -> section.label
                                        }
                                        Tab(
                                            selected = activeSection == section,
                                            onClick = { activeSection = section },
                                            modifier = Modifier.testTag(tabTag)
                                        ) {
                                            Text(
                                                text = tabText,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        MiniPlayerBar(
                            state = playbackState,
                            onExpand = viewModel::expandPlayer,
                            onTogglePlayPause = viewModel.playbackController::togglePlayPause,
                            onClose = viewModel::closePlayerCompletely
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                    if (isSearchActive) {
                        SearchScreen(
                            query = searchQuery,
                            searchState = searchState,
                            suggestions = suggestions,
                            searchHistory = searchHistory,
                            subscribedUrls = subscribedUrls,
                            downloadedUrls = downloadedUrls,
                            onPickSuggestion = { picked, filter ->
                                searchQuery = picked
                                keyboard?.hide()
                                viewModel.search(picked, filter)
                            },
                            onSearchFilterChange = { filter ->
                                if (searchQuery.isNotBlank()) viewModel.search(searchQuery, filter)
                            },
                            onDeleteHistoryItem = viewModel::deleteSearchHistoryItem,
                            onClearSearchHistory = viewModel::clearSearchHistory,
                            onOpenVideo = { viewModel.openVideo(it) },
                            onDownloadVideo = viewModel::openDownloadPicker,
                            onAddToPlaylist = viewModel::openPlaylistPicker,
                            onOpenChannel = viewModel::openChannel,
                            onToggleSubscribeChannel = { ch ->
                                viewModel.toggleSubscription(
                                    channelUrl = ch.url,
                                    channelName = ch.name,
                                    avatarUrl = ch.avatarUrl,
                                    subscriberCount = ch.subscriberCount,
                                    description = ch.description
                                )
                            }
                        )
                    } else {
                        when (activeSection) {
                            YtNavSection.TRENDING -> ExploreScreen(
                                feedState = feedState,
                                feedMode = feedMode,
                                hasPreferenceSignals = hasPreferenceSignals,
                                hasSubscriptions = subscriptions.isNotEmpty(),
                                searchHistory = searchHistory,
                                downloadedVideos = downloadedVideos,
                                watchHistory = watchHistory,
                                onSelectFeedMode = viewModel::setFeedMode,
                                onQuickSearch = { quickQuery ->
                                    isSearchActive = true
                                    searchQuery = quickQuery
                                    keyboard?.hide()
                                    viewModel.search(quickQuery)
                                },
                                onRefresh = { viewModel.loadTrendingFeed() },
                                onOpenVideo = { viewModel.openVideo(it) },
                                onDownloadVideo = viewModel::openDownloadPicker,
                                onAddToPlaylist = viewModel::openPlaylistPicker,
                                onOpenChannel = viewModel::openChannel,
                                onGoToDownloads = { activeSection = YtNavSection.DOWNLOADS }
                            )
                            YtNavSection.SHORTS -> ShortsScreen(
                                shortsState = shortsFeedState,
                                focusTag = shortsFocusTag,
                                detailCache = shortsDetailCache,
                                likedUrls = likedUrls,
                                subscribedUrls = subscribedUrls,
                                downloadedUrls = downloadedUrls,
                                isScreenActive = !isSearchActive &&
                                    activeSection == YtNavSection.SHORTS &&
                                    preferences.showShortsSection &&
                                    !isPlayerExpanded &&
                                    channelSheetState is ChannelSheetState.Closed &&
                                    !showSettings &&
                                    downloadPickerState is DownloadPickerState.Closed &&
                                    playlistPickerVideo == null &&
                                    !isInPipMode,
                                defaultAutoScroll = preferences.shortsAutoScrollDefault,
                                isRefreshing = isRefreshingShorts,
                                isLoadingMore = isLoadingMoreShorts,
                                shuffleToken = shortsShuffleToken,
                                commentsState = shortsCommentsState,
                                onResolveStreamDetail = viewModel::resolveShortStreamDetail,
                                onPrefetchStreamDetail = viewModel::prefetchShortStreamDetail,
                                onMarkShortSeen = viewModel::markShortSeen,
                                onLoadMore = viewModel::loadMoreShorts,
                                onPauseMainPlayback = viewModel.playbackController::pauseIfPlaying,
                                onToggleLike = viewModel::toggleLikeVideo,
                                onToggleSubscribe = { video, detail ->
                                    val chUrl = detail?.channelUrl?.takeIf { it.isNotBlank() } ?: video.channelUrl
                                    val chName = detail?.channelName?.takeIf { it.isNotBlank() } ?: video.channelName
                                    val chAvatar = detail?.channelAvatarUrl?.takeIf { it.isNotBlank() } ?: video.channelAvatarUrl
                                    viewModel.toggleSubscription(
                                        channelUrl = chUrl,
                                        channelName = chName,
                                        avatarUrl = chAvatar,
                                        subscriberCount = detail?.subscriberCount ?: -1L
                                    )
                                },
                                onDownloadShort = { video, _ -> viewModel.openDownloadPicker(video) },
                                onAddToPlaylist = viewModel::openPlaylistPicker,
                                onQuickWatchLater = viewModel::quickSaveWatchLater,
                                onShareShort = { video ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, video.title)
                                        putExtra(Intent.EXTRA_TEXT, "${video.title}\n${video.url}")
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Short"))
                                    }
                                },
                                onOpenComments = viewModel::loadShortComments,
                                onCloseComments = viewModel::clearShortComments,
                                onOpenChannel = viewModel::openChannel,
                                onOpenInFullPlayer = { viewModel.openVideo(it) },
                                onSelectTag = viewModel::filterShortsByTag,
                                onClearFocusTag = viewModel::clearShortsFocusTag,
                                onRefresh = { viewModel.loadShortsFeed(shuffle = true) }
                            )
                            YtNavSection.SUBSCRIPTIONS -> SubscriptionsScreen(
                                subscriptions = subscriptions,
                                cachedVideos = cachedSubVideos,
                                downloadedUrls = downloadedUrls,
                                isRefreshing = isRefreshingSubs,
                                onRefreshFeed = viewModel::refreshSubscriptionsFeed,
                                onOpenChannel = viewModel::openChannel,
                                onOpenVideo = { viewModel.openVideo(it) },
                                onDownloadVideo = viewModel::openDownloadPicker,
                                onAddToPlaylist = viewModel::openPlaylistPicker,
                                onSubscribeByUrl = { url, name, group ->
                                    viewModel.toggleSubscription(
                                        channelUrl = url,
                                        channelName = name,
                                        groupTag = group
                                    )
                                },
                                onUpdateGroup = viewModel::updateSubscriptionGroup,
                                onToggleNotifications = viewModel::toggleSubscriptionNotifications,
                                onUnsubscribe = { sub ->
                                    viewModel.toggleSubscription(sub.channelUrl, sub.channelName)
                                },
                                onExportJson = viewModel::exportSubscriptionsJson,
                                onImportJson = viewModel::importSubscriptionsJson,
                                onGoToSearch = { isSearchActive = true }
                            )
                            YtNavSection.PLAYLISTS -> PlaylistsScreen(
                                playlists = playlists,
                                allPlaylistItems = playlistItems,
                                downloadedUrls = downloadedUrls,
                                isImporting = isImportingPlaylist,
                                allowBackHandling = !isInPipMode && !drawerState.isOpen && !isSearchActive && !hasTopOverlayOpen,
                                onCreatePlaylist = viewModel::createPlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onPlayPlaylist = viewModel::playPlaylist,
                                onRemoveVideoFromPlaylist = viewModel::removeVideoFromPlaylist,
                                onOpenChannel = viewModel::openChannel,
                                onDownloadVideo = viewModel::openDownloadPicker,
                                onExportJson = viewModel::exportPlaylistsJson,
                                onImportInput = viewModel::importPlaylistsInput,
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                            YtNavSection.DOWNLOADS -> DownloadsScreen(
                                downloadedVideos = downloadedVideos,
                                activeDownloads = activeDownloads,
                                downloadFolderLabel = preferences.downloadFolderLabel,
                                onChooseDownloadFolder = viewModel::setDownloadFolder,
                                onResetDownloadFolder = viewModel::resetDownloadFolder,
                                onPlayOffline = { entity, audioOnly ->
                                    viewModel.playDownloadedVideo(entity, startAudioOnly = audioOnly)
                                },
                                onDeleteDownload = viewModel::deleteDownload,
                                onCancelActiveDownload = viewModel::cancelDownload,
                                onGoToExplore = { activeSection = YtNavSection.TRENDING }
                            )
                            YtNavSection.HISTORY -> HistoryScreen(
                                watchHistory = watchHistory,
                                downloadedUrls = downloadedUrls,
                                onOpenVideo = { viewModel.openVideo(it) },
                                onDownloadVideo = viewModel::openDownloadPicker,
                                onAddToPlaylist = viewModel::openPlaylistPicker,
                                onOpenChannel = viewModel::openChannel,
                                onClearHistory = viewModel::clearWatchHistory
                            )
                        }
                    }
                    }
                }
            }
        }

        // Search back handler (takes priority over tab/playlist handlers, yields to drawer and top overlays)
        if (!isInPipMode && isSearchActive && !drawerState.isOpen && !hasTopOverlayOpen) {
            BackHandler {
                isSearchActive = false
                searchQuery = ""
                viewModel.clearSearch()
            }
        }

        // Side drawer back handler (takes priority over search, playlists, and tabs; yields to top overlays)
        if (!isInPipMode && drawerState.isOpen && !hasTopOverlayOpen) {
            BackHandler {
                scope.launch { drawerState.close() }
            }
        }

        // Channel Detail Overlay
        AnimatedVisibility(
            visible = channelSheetState !is ChannelSheetState.Closed,
            enter = slideInVertically(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                initialOffsetY = { it / 4 }
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                animationSpec = tween(200, easing = FastOutSlowInEasing),
                targetOffsetY = { it / 4 }
            ) + fadeOut(tween(160))
        ) {
            val currentChannelUrl = when (val st = channelSheetState) {
                is ChannelSheetState.Ready -> st.detail.url
                is ChannelSheetState.Loading -> st.channelUrl
                is ChannelSheetState.Error -> st.channelUrl
                ChannelSheetState.Closed -> ""
            }
            ChannelSheet(
                state = channelSheetState,
                isSubscribed = subscribedUrls.contains(currentChannelUrl),
                downloadedUrls = downloadedUrls,
                onBack = viewModel::closeChannel,
                onToggleSubscribe = { detail ->
                    viewModel.toggleSubscription(
                        channelUrl = detail.url,
                        channelName = detail.name,
                        avatarUrl = detail.avatarUrl,
                        subscriberCount = detail.subscriberCount,
                        description = detail.description
                    )
                },
                onOpenVideo = { video ->
                    viewModel.closeChannel()
                    viewModel.openVideo(video)
                },
                onDownloadVideo = viewModel::openDownloadPicker,
                onAddToPlaylist = viewModel::openPlaylistPicker,
                onRetry = viewModel::openChannel
            )
        }

        // Full Video & Background Player Overlay
        AnimatedVisibility(
            visible = isInPipMode || (isPlayerExpanded && playerSheetState !is PlayerSheetState.Closed),
            enter = slideInVertically(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                initialOffsetY = { it / 4 }
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                animationSpec = tween(200, easing = FastOutSlowInEasing),
                targetOffsetY = { it / 4 }
            ) + fadeOut(tween(160))
        ) {
            val activeUrl = when (val st = playerSheetState) {
                is PlayerSheetState.Ready -> st.detail.url
                is PlayerSheetState.Loading -> st.summary.url
                is PlayerSheetState.Error -> st.summary.url
                PlayerSheetState.Closed -> ""
            }
            val activeChannelUrl = (playerSheetState as? PlayerSheetState.Ready)?.detail?.channelUrl.orEmpty()
            PlayerSheet(
                sheetState = playerSheetState,
                playbackState = playbackState,
                player = player,
                isSubscribed = subscribedUrls.contains(activeChannelUrl),
                isLiked = likedUrls.contains(activeUrl),
                isAlreadyDownloaded = downloadedUrls.contains(activeUrl),
                activeDownload = activeDownloads[activeUrl],
                downloadedUrls = downloadedUrls,
                isInPipMode = isInPipMode,
                shouldAutoEnterPip = shouldAutoEnterPip,
                onMinimize = viewModel::minimizePlayer,
                onTogglePlayPause = viewModel.playbackController::togglePlayPause,
                onSeekTo = viewModel.playbackController::seekTo,
                onSeekRelative = viewModel.playbackController::seekRelative,
                onSetSpeed = viewModel.playbackController::setPlaybackSpeed,
                onSkipNext = viewModel.playbackController::skipToNext,
                onSkipPrevious = viewModel.playbackController::skipToPrevious,
                onSelectSubtitle = viewModel.playbackController::selectSubtitle,
                onActivateBackgroundPlay = viewModel::activateBackgroundPlayMode,
                onToggleAudioOnly = viewModel::toggleAudioOnlyInPlayer,
                onSelectFormat = viewModel::switchFormat,
                onStartDownload = viewModel::startDownload,
                onCancelDownload = viewModel::cancelDownload,
                onToggleSubscribe = { detail ->
                    viewModel.toggleSubscription(
                        channelUrl = detail.channelUrl,
                        channelName = detail.channelName,
                        avatarUrl = detail.channelAvatarUrl,
                        subscriberCount = detail.subscriberCount
                    )
                },
                onToggleLike = viewModel::toggleLikeDetail,
                onAddToPlaylist = viewModel::openPlaylistPicker,
                onOpenChannel = { name, url ->
                    viewModel.minimizePlayer()
                    viewModel.openChannel(name, url)
                },
                onOpenRelatedVideo = { viewModel.openVideo(it) },
                onSelectPlaylistTrack = viewModel::selectPlaylistTrack,
                onRetry = { viewModel.openVideo(it) },
                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
            )
        }

        if (showSettings && !isInPipMode) {
            SettingsSheet(
                preferences = preferences,
                onDismiss = { showSettings = false },
                onSelectTheme = viewModel::setThemeMode,
                onToggleBackgroundPlay = viewModel::setBackgroundPlayEnabled,
                onToggleAudioOnlyBg = viewModel::setDefaultAudioOnlyBackground,
                onSelectQuality = viewModel::setPreferredQuality,
                onToggleShowShorts = viewModel::setShowShortsSection,
                onToggleDefaultOpenShorts = viewModel::setDefaultOpenShorts,
                onToggleShortsAutoScroll = viewModel::setShortsAutoScrollDefault,
                onClearHistory = viewModel::clearWatchHistory
            )
        }

        when (val picker = downloadPickerState) {
            DownloadPickerState.Closed -> Unit
            is DownloadPickerState.Loading -> {
                val loadingSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = viewModel::closeDownloadPicker,
                    sheetState = loadingSheetState,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    containerColor = MaterialTheme.colorScheme.surface,
                    dragHandle = { BottomSheetDefaults.DragHandle() }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Loading Video & Audio Formats",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = picker.summary.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = viewModel::closeDownloadPicker,
                            shape = RectangleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancel", maxLines = 1, softWrap = false)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
            is DownloadPickerState.Error -> {
                val errorSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = viewModel::closeDownloadPicker,
                    sheetState = errorSheetState,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    containerColor = MaterialTheme.colorScheme.surface,
                    dragHandle = { BottomSheetDefaults.DragHandle() }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Could Not Load Formats",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = picker.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = viewModel::closeDownloadPicker,
                                shape = RectangleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Close", maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = { viewModel.openDownloadPicker(picker.summary) },
                                shape = RectangleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Retry", maxLines = 1, softWrap = false)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
            is DownloadPickerState.Ready -> {
                StreamPickerSheet(
                    title = "Download Video or Audio",
                    formats = (picker.detail.videoStreams + picker.detail.audioStreams).filter { it.isDownloadable },
                    isDownloadMode = true,
                    onSelect = { format ->
                        viewModel.closeDownloadPicker()
                        viewModel.startDownload(picker.detail, format)
                    },
                    onSelectWithContainer = { format, containerExt ->
                        viewModel.closeDownloadPicker()
                        viewModel.startDownload(picker.detail, format, containerExt)
                    },
                    onDismiss = viewModel::closeDownloadPicker
                )
            }
        }

        playlistPickerVideo?.let { targetVideo ->
            AddToPlaylistSheet(
                video = targetVideo,
                playlists = playlists,
                onAddToExisting = { playlistId ->
                    viewModel.addVideoToPlaylist(playlistId, targetVideo)
                },
                onCreateAndAdd = { newName ->
                    viewModel.createPlaylistAndAddVideo(newName, targetVideo)
                },
                onDismiss = viewModel::closePlaylistPicker
            )
        }
    }
}
