package com.araafgamer17.yt

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.araafgamer17.yt.data.download.VideoDownloadManager
import com.araafgamer17.yt.data.local.PreferencesRepository
import com.araafgamer17.yt.data.local.YtPlusDatabase
import com.araafgamer17.yt.data.newpipe.NewPipeRepository
import com.araafgamer17.yt.playback.PlaybackController

class YtPlusApp : Application(), ImageLoaderFactory {
    val database by lazy { YtPlusDatabase.getInstance(this) }
    val preferencesRepository by lazy { PreferencesRepository(this) }
    val newPipeRepository by lazy { NewPipeRepository() }
    val downloadManager by lazy { VideoDownloadManager(this, database.downloadDao(), preferencesRepository) }
    val playbackController by lazy { PlaybackController(this, newPipeRepository) }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .crossfade(180)
            .respectCacheHeaders(false)
            .build()
    }
}
