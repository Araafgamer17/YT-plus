package com.araafgamer17.yt.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.araafgamer17.yt.data.newpipe.OkHttpDownloader
import java.io.File

@OptIn(UnstableApi::class)
object ShortsMediaCache {
    private const val MAX_CACHE_BYTES = 96L * 1024L * 1024L // 96 MB bounded disk LRU cache

    @Volatile
    private var simpleCache: SimpleCache? = null

    fun createDataSourceFactory(context: Context): DataSource.Factory {
        val appContext = context.applicationContext
        val okHttpFactory = OkHttpDataSource.Factory(OkHttpDownloader.sharedClient)
            .setUserAgent(OkHttpDownloader.USER_AGENT)
        val upstreamFactory = DefaultDataSource.Factory(appContext, okHttpFactory)

        val cache = getOrCreateCache(appContext) ?: return upstreamFactory
        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    private fun getOrCreateCache(appContext: Context): SimpleCache? {
        simpleCache?.let { return it }
        return synchronized(this) {
            simpleCache ?: runCatching {
                val cacheDir = File(appContext.cacheDir, "ytplus_shorts_media_cache")
                if (!cacheDir.exists()) cacheDir.mkdirs()
                SimpleCache(
                    cacheDir,
                    LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
                    StandaloneDatabaseProvider(appContext)
                )
            }.getOrNull()?.also { created ->
                simpleCache = created
            }
        }
    }
}
