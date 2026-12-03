package com.araafgamer17.yt.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey val channelUrl: String,
    val channelName: String,
    val avatarUrl: String,
    val subscriberCount: Long,
    val description: String,
    val groupTag: String = "General",
    val notificationsEnabled: Boolean = true,
    val subscribedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_channel_videos")
data class CachedChannelVideoEntity(
    @PrimaryKey val videoUrl: String,
    val channelUrl: String,
    val channelName: String,
    val channelAvatarUrl: String,
    val title: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val uploadDateText: String,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloaded_videos")
data class DownloadedVideoEntity(
    @PrimaryKey val videoUrl: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val localMediaPath: String,
    val localThumbPath: String?,
    val durationSeconds: Long,
    val fileSizeBytes: Long,
    val qualityLabel: String,
    val isAudioOnly: Boolean,
    val downloadedAt: Long = System.currentTimeMillis(),
    val lastPlaybackPositionMs: Long = 0L
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val videoUrl: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val lastPositionMs: Long = 0L,
    val watchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val thumbnailUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "videoUrl"]
)
data class PlaylistItemEntity(
    val playlistId: Long,
    val videoUrl: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long = -1L,
    val uploadDateText: String = "",
    val positionIndex: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "liked_videos")
data class LikedVideoEntity(
    @PrimaryKey val videoUrl: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val tagsCsv: String = "",
    val isShort: Boolean = false,
    val likedAt: Long = System.currentTimeMillis()
)
