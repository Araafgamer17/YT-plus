package com.araafgamer17.yt.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.araafgamer17.yt.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ytplus_settings")

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.WHITE_MODE,
    val backgroundPlayEnabled: Boolean = true,
    val defaultAudioOnlyBackground: Boolean = false,
    val preferredQuality: String = "720p",
    val contentRegion: String = "US",
    val downloadTreeUri: String = "",
    val downloadFolderLabel: String = "",
    val showShortsSection: Boolean = true,
    val defaultOpenShorts: Boolean = false,
    val shortsAutoScrollDefault: Boolean = false
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BACKGROUND_PLAY = booleanPreferencesKey("background_play")
        val AUDIO_ONLY_BG = booleanPreferencesKey("audio_only_bg")
        val PREFERRED_QUALITY = stringPreferencesKey("preferred_quality")
        val CONTENT_REGION = stringPreferencesKey("content_region")
        val DOWNLOAD_TREE_URI = stringPreferencesKey("download_tree_uri")
        val DOWNLOAD_FOLDER_LABEL = stringPreferencesKey("download_folder_label")
        val SHOW_SHORTS_SECTION = booleanPreferencesKey("show_shorts_section")
        val DEFAULT_OPEN_SHORTS = booleanPreferencesKey("default_open_shorts")
        val SHORTS_AUTO_SCROLL_DEFAULT = booleanPreferencesKey("shorts_auto_scroll_default")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: AppThemeMode.WHITE_MODE.name
        val themeMode = runCatching { AppThemeMode.valueOf(themeName) }
            .getOrDefault(AppThemeMode.WHITE_MODE)
        val showShorts = prefs[Keys.SHOW_SHORTS_SECTION] ?: true
        val defaultOpenShorts = showShorts && (prefs[Keys.DEFAULT_OPEN_SHORTS] ?: false)
        UserPreferences(
            themeMode = themeMode,
            backgroundPlayEnabled = prefs[Keys.BACKGROUND_PLAY] ?: true,
            defaultAudioOnlyBackground = prefs[Keys.AUDIO_ONLY_BG] ?: false,
            preferredQuality = prefs[Keys.PREFERRED_QUALITY] ?: "720p",
            contentRegion = prefs[Keys.CONTENT_REGION] ?: "US",
            downloadTreeUri = prefs[Keys.DOWNLOAD_TREE_URI] ?: "",
            downloadFolderLabel = prefs[Keys.DOWNLOAD_FOLDER_LABEL] ?: "",
            showShortsSection = showShorts,
            defaultOpenShorts = defaultOpenShorts,
            shortsAutoScrollDefault = prefs[Keys.SHORTS_AUTO_SCROLL_DEFAULT] ?: false
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setBackgroundPlayEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKGROUND_PLAY] = enabled }
    }

    suspend fun setDefaultAudioOnlyBackground(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUDIO_ONLY_BG] = enabled }
    }

    suspend fun setPreferredQuality(quality: String) {
        context.dataStore.edit { it[Keys.PREFERRED_QUALITY] = quality }
    }

    suspend fun setDownloadFolder(treeUri: String, label: String) {
        context.dataStore.edit {
            it[Keys.DOWNLOAD_TREE_URI] = treeUri
            it[Keys.DOWNLOAD_FOLDER_LABEL] = label
        }
    }

    suspend fun setShowShortsSection(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.SHOW_SHORTS_SECTION] = enabled
            if (!enabled) {
                it[Keys.DEFAULT_OPEN_SHORTS] = false
            }
        }
    }

    suspend fun setDefaultOpenShorts(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.DEFAULT_OPEN_SHORTS] = enabled
            if (enabled) {
                it[Keys.SHOW_SHORTS_SECTION] = true
            }
        }
    }

    suspend fun setShortsAutoScrollDefault(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHORTS_AUTO_SCROLL_DEFAULT] = enabled }
    }
}
