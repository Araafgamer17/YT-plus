package com.araafgamer17.yt

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.araafgamer17.yt.data.local.DownloadedVideoEntity
import com.araafgamer17.yt.data.local.SubscriptionEntity
import com.araafgamer17.yt.data.local.YtPlusDatabase
import com.araafgamer17.yt.data.newpipe.Formatters
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: YtPlusDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, YtPlusDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name is YT+`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("YT+", context.getString(R.string.app_name))
    }

    @Test
    fun `offline download storage persists and updates playback position`() = runTest {
        val dao = db.downloadDao()
        val videoUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        dao.upsert(
            DownloadedVideoEntity(
                videoUrl = videoUrl,
                title = "Sample Offline Video",
                channelName = "Creator",
                channelUrl = "https://www.youtube.com/@creator",
                localMediaPath = "/tmp/sample.mp4",
                localThumbPath = null,
                durationSeconds = 212L,
                fileSizeBytes = 15_728_640L,
                qualityLabel = "720p (MP4)",
                isAudioOnly = false
            )
        )

        dao.updatePosition(videoUrl, 45_000L)
        val saved = dao.getByUrl(videoUrl)
        assertEquals(45_000L, saved?.lastPlaybackPositionMs)
        assertEquals("15.0 MB", Formatters.formatFileSize(saved?.fileSizeBytes ?: 0L))
    }

    @Test
    fun `offline subscription management CRUD works`() = runTest {
        val dao = db.subscriptionDao()
        val channelUrl = "https://www.youtube.com/@mkbhd"
        dao.upsert(
            SubscriptionEntity(
                channelUrl = channelUrl,
                channelName = "MKBHD",
                avatarUrl = "",
                subscriberCount = 19_000_000L,
                description = "Tech videos",
                groupTag = "Tech"
            )
        )
        dao.updateGroup(channelUrl, "Reviews")
        assertEquals("Reviews", dao.getByUrl(channelUrl)?.groupTag)
    }
}
