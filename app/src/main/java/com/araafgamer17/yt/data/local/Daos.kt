package com.araafgamer17.yt.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY subscribedAt DESC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions ORDER BY channelName ASC")
    suspend fun getAllOnce(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE channelUrl = :channelUrl LIMIT 1")
    suspend fun getByUrl(channelUrl: String): SubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subscription: SubscriptionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(subscriptions: List<SubscriptionEntity>)

    @Query("UPDATE subscriptions SET groupTag = :groupTag WHERE channelUrl = :channelUrl")
    suspend fun updateGroup(channelUrl: String, groupTag: String)

    @Query("UPDATE subscriptions SET notificationsEnabled = :enabled WHERE channelUrl = :channelUrl")
    suspend fun updateNotifications(channelUrl: String, enabled: Boolean)

    @Query("DELETE FROM subscriptions WHERE channelUrl = :channelUrl")
    suspend fun deleteByUrl(channelUrl: String)
}

@Dao
interface CachedChannelVideoDao {
    @Query("SELECT * FROM cached_channel_videos ORDER BY cachedAt DESC")
    fun observeAll(): Flow<List<CachedChannelVideoEntity>>

    @Query("SELECT * FROM cached_channel_videos ORDER BY cachedAt DESC")
    suspend fun getAllOnce(): List<CachedChannelVideoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(videos: List<CachedChannelVideoEntity>)

    @Query("DELETE FROM cached_channel_videos WHERE channelUrl = :channelUrl")
    suspend fun deleteForChannel(channelUrl: String)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloaded_videos ORDER BY downloadedAt DESC")
    fun observeAll(): Flow<List<DownloadedVideoEntity>>

    @Query("SELECT * FROM downloaded_videos WHERE videoUrl = :videoUrl LIMIT 1")
    suspend fun getByUrl(videoUrl: String): DownloadedVideoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(download: DownloadedVideoEntity)

    @Query("UPDATE downloaded_videos SET lastPlaybackPositionMs = :positionMs WHERE videoUrl = :videoUrl")
    suspend fun updatePosition(videoUrl: String, positionMs: Long)

    @Query("DELETE FROM downloaded_videos WHERE videoUrl = :videoUrl")
    suspend fun deleteByUrl(videoUrl: String)
}

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history ORDER BY watchedAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history ORDER BY watchedAt DESC LIMIT 50")
    suspend fun observeRecentOnce(): List<WatchHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WatchHistoryEntity)

    @Query("DELETE FROM watch_history")
    suspend fun clearAll()
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observeAllPlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    suspend fun getAllPlaylistsOnce(): List<PlaylistEntity>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getPlaylistById(playlistId: Long): PlaylistEntity?

    @Query("SELECT * FROM playlist_items ORDER BY positionIndex ASC, addedAt ASC")
    fun observeAllPlaylistItems(): Flow<List<PlaylistItemEntity>>

    @Query("SELECT * FROM playlist_items ORDER BY positionIndex ASC, addedAt ASC")
    suspend fun getAllPlaylistItemsOnce(): List<PlaylistItemEntity>

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY positionIndex ASC, addedAt ASC")
    suspend fun getItemsForPlaylistOnce(playlistId: Long): List<PlaylistItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :playlistId")
    suspend fun updatePlaylistName(playlistId: Long, name: String)

    @Query("UPDATE playlists SET thumbnailUrl = :thumbnailUrl WHERE id = :playlistId")
    suspend fun updatePlaylistThumbnail(playlistId: Long, thumbnailUrl: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun deleteItemsForPlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: PlaylistItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<PlaylistItemEntity>)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND videoUrl = :videoUrl")
    suspend fun removeItem(playlistId: Long, videoUrl: String)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 50")
    suspend fun getRecentOnce(): List<SearchHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE LOWER(query) = LOWER(:query)")
    suspend fun deleteCaseInsensitive(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface LikedVideoDao {
    @Query("SELECT * FROM liked_videos ORDER BY likedAt DESC")
    fun observeAll(): Flow<List<LikedVideoEntity>>

    @Query("SELECT * FROM liked_videos ORDER BY likedAt DESC")
    suspend fun getAllOnce(): List<LikedVideoEntity>

    @Query("SELECT * FROM liked_videos WHERE videoUrl = :videoUrl LIMIT 1")
    suspend fun getByUrl(videoUrl: String): LikedVideoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LikedVideoEntity)

    @Query("DELETE FROM liked_videos WHERE videoUrl = :videoUrl")
    suspend fun deleteByUrl(videoUrl: String)

    @Query("DELETE FROM liked_videos")
    suspend fun clearAll()
}
