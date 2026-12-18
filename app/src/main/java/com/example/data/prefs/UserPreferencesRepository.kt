package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AlbumSortBy
import com.example.data.model.AppFontOption
import com.example.data.model.ProgressBarColorTheme
import com.example.data.model.ProgressBarStyle
import com.example.data.model.SortBy
import com.example.data.model.SortOrder
import com.example.data.model.StartupTab
import com.example.data.model.TileAspectRatio
import com.example.data.model.VideoEndBehavior
import com.example.ui.theme.AppearanceMode
import com.example.ui.theme.OneUiPalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.oneMediaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "onemedia_preferences"
)

data class OneMediaPreferences(
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val accentPalette: OneUiPalette = OneUiPalette.GALAXY_COBALT,
    val useCustomAccentColor: Boolean = false,
    val customAccentArgb: Int = 0xFF1B5EF7.toInt(),
    val gridColumnsCompact: Int = 2,
    val gridColumnsExpanded: Int = 4,
    val tileAspectRatio: TileAspectRatio = TileAspectRatio.STANDARD_16_9,
    val showDurationBadge: Boolean = true,
    val showFileSizeBadge: Boolean = true,
    val showCreationDate: Boolean = true,
    val showResolutionBadge: Boolean = true,
    val showVideoTitle: Boolean = true,
    val groupByDate: Boolean = false,
    val sortBy: SortBy = SortBy.DATE_CREATED,
    val sortOrder: SortOrder = SortOrder.DESCENDING,
    val defaultPlaybackSpeed: Float = 1.0f,
    val autoPlayNext: Boolean = true,
    val videoEndBehavior: VideoEndBehavior = VideoEndBehavior.PLAY_NEXT,
    val autoResumePlayback: Boolean = true,
    val enablePlayerGestures: Boolean = true,
    val showTabletopFilmstrip: Boolean = true,
    val defaultStartupTab: StartupTab = StartupTab.VIDEOS,
    val albumSortBy: AlbumSortBy = AlbumSortBy.DATE,
    val albumSortOrder: SortOrder = SortOrder.DESCENDING,
    val appFont: AppFontOption = AppFontOption.ONEMEDIA,
    val progressBarStyle: ProgressBarStyle = ProgressBarStyle.EXPRESSIVE_WAVY,
    val progressBarColorTheme: ProgressBarColorTheme = ProgressBarColorTheme.APP_THEME,
    val albumCoverUris: Map<String, String> = emptyMap(),
    val hiddenAlbums: Set<String> = emptySet()
)

class UserPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.oneMediaDataStore

    private object Keys {
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val GRID_COLUMNS_COMPACT = intPreferencesKey("grid_columns_compact")
        val GRID_COLUMNS_EXPANDED = intPreferencesKey("grid_columns_expanded")
        val TILE_ASPECT_RATIO = stringPreferencesKey("tile_aspect_ratio")
        val SHOW_DURATION = booleanPreferencesKey("show_duration")
        val SHOW_FILE_SIZE = booleanPreferencesKey("show_file_size")
        val SHOW_CREATION_DATE = booleanPreferencesKey("show_creation_date")
        val SHOW_RESOLUTION = booleanPreferencesKey("show_resolution")
        val SHOW_TITLE = booleanPreferencesKey("show_title")
        val GROUP_BY_DATE = booleanPreferencesKey("group_by_date")
        val SORT_BY = stringPreferencesKey("sort_by")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val VIDEO_END_BEHAVIOR = stringPreferencesKey("video_end_behavior")
        val AUTO_RESUME = booleanPreferencesKey("auto_resume")
        val ENABLE_GESTURES = booleanPreferencesKey("enable_gestures")
        val SHOW_TABLETOP_FILMSTRIP = booleanPreferencesKey("show_tabletop_filmstrip")
        val DEFAULT_STARTUP_TAB = stringPreferencesKey("default_startup_tab")
        val ALBUM_SORT_BY = stringPreferencesKey("album_sort_by")
        val ALBUM_SORT_ORDER = stringPreferencesKey("album_sort_order")
        val APP_FONT = stringPreferencesKey("app_font")
        val PROGRESS_BAR_STYLE = stringPreferencesKey("progress_bar_style")
        val PROGRESS_BAR_COLOR_THEME = stringPreferencesKey("progress_bar_color_theme")
        val ALBUM_COVER_URIS_JSON = stringPreferencesKey("album_cover_uris_json")
        val USE_CUSTOM_ACCENT_COLOR = booleanPreferencesKey("use_custom_accent_color")
        val CUSTOM_ACCENT_ARGB = intPreferencesKey("custom_accent_argb")
        val HIDDEN_ALBUMS = stringSetPreferencesKey("hidden_albums")
    }

    val preferencesFlow: Flow<OneMediaPreferences> = dataStore.data.map { p ->
        OneMediaPreferences(
            appearanceMode = p[Keys.APPEARANCE_MODE]?.let { runCatching { AppearanceMode.valueOf(it) }.getOrNull() }
                ?: AppearanceMode.SYSTEM,
            useDynamicColor = p[Keys.USE_DYNAMIC_COLOR] ?: true,
            accentPalette = p[Keys.ACCENT_PALETTE]?.let { runCatching { OneUiPalette.valueOf(it) }.getOrNull() }
                ?: OneUiPalette.GALAXY_COBALT,
            useCustomAccentColor = p[Keys.USE_CUSTOM_ACCENT_COLOR] ?: false,
            customAccentArgb = p[Keys.CUSTOM_ACCENT_ARGB] ?: 0xFF1B5EF7.toInt(),
            gridColumnsCompact = (p[Keys.GRID_COLUMNS_COMPACT] ?: 2).coerceIn(1, 4),
            gridColumnsExpanded = (p[Keys.GRID_COLUMNS_EXPANDED] ?: 4).coerceIn(2, 6),
            tileAspectRatio = p[Keys.TILE_ASPECT_RATIO]?.let { runCatching { TileAspectRatio.valueOf(it) }.getOrNull() }
                ?: TileAspectRatio.STANDARD_16_9,
            showDurationBadge = p[Keys.SHOW_DURATION] ?: true,
            showFileSizeBadge = p[Keys.SHOW_FILE_SIZE] ?: true,
            showCreationDate = p[Keys.SHOW_CREATION_DATE] ?: true,
            showResolutionBadge = p[Keys.SHOW_RESOLUTION] ?: true,
            showVideoTitle = p[Keys.SHOW_TITLE] ?: true,
            groupByDate = p[Keys.GROUP_BY_DATE] ?: false,
            sortBy = p[Keys.SORT_BY]?.let { runCatching { SortBy.valueOf(it) }.getOrNull() }
                ?: SortBy.DATE_CREATED,
            sortOrder = p[Keys.SORT_ORDER]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() }
                ?: SortOrder.DESCENDING,
            defaultPlaybackSpeed = (p[Keys.DEFAULT_SPEED] ?: 1.0f).coerceIn(0.25f, 2.0f),
            autoPlayNext = p[Keys.AUTO_PLAY_NEXT] ?: true,
            videoEndBehavior = p[Keys.VIDEO_END_BEHAVIOR]?.let {
                runCatching { VideoEndBehavior.valueOf(it) }.getOrNull()
            } ?: if (p[Keys.AUTO_PLAY_NEXT] == false) VideoEndBehavior.STOP else VideoEndBehavior.PLAY_NEXT,
            autoResumePlayback = p[Keys.AUTO_RESUME] ?: true,
            enablePlayerGestures = p[Keys.ENABLE_GESTURES] ?: true,
            showTabletopFilmstrip = p[Keys.SHOW_TABLETOP_FILMSTRIP] ?: true,
            defaultStartupTab = p[Keys.DEFAULT_STARTUP_TAB]?.let {
                runCatching { StartupTab.valueOf(it) }.getOrNull()
            } ?: StartupTab.VIDEOS,
            albumSortBy = p[Keys.ALBUM_SORT_BY]?.let {
                runCatching { AlbumSortBy.valueOf(it) }.getOrNull()
            } ?: AlbumSortBy.DATE,
            albumSortOrder = p[Keys.ALBUM_SORT_ORDER]?.let {
                runCatching { SortOrder.valueOf(it) }.getOrNull()
            } ?: SortOrder.DESCENDING,
            appFont = p[Keys.APP_FONT]?.let {
                runCatching { AppFontOption.valueOf(it) }.getOrNull()
            } ?: AppFontOption.ONEMEDIA,
            progressBarStyle = p[Keys.PROGRESS_BAR_STYLE]?.let {
                runCatching { ProgressBarStyle.valueOf(it) }.getOrNull()
            } ?: ProgressBarStyle.EXPRESSIVE_WAVY,
            progressBarColorTheme = p[Keys.PROGRESS_BAR_COLOR_THEME]?.let {
                runCatching { ProgressBarColorTheme.valueOf(it) }.getOrNull()
            } ?: ProgressBarColorTheme.APP_THEME,
            albumCoverUris = p[Keys.ALBUM_COVER_URIS_JSON]?.let { raw ->
                runCatching { Json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
            } ?: emptyMap(),
            hiddenAlbums = p[Keys.HIDDEN_ALBUMS] ?: emptySet()
        )
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) = dataStore.edit { it[Keys.APPEARANCE_MODE] = mode.name }
    suspend fun setUseDynamicColor(enabled: Boolean) = dataStore.edit {
        it[Keys.USE_DYNAMIC_COLOR] = enabled
        if (enabled) it[Keys.USE_CUSTOM_ACCENT_COLOR] = false
    }
    suspend fun setAccentPalette(palette: OneUiPalette) = dataStore.edit {
        it[Keys.ACCENT_PALETTE] = palette.name
        it[Keys.USE_DYNAMIC_COLOR] = false
        it[Keys.USE_CUSTOM_ACCENT_COLOR] = false
    }
    suspend fun setCustomAccentColor(argb: Int) = dataStore.edit {
        it[Keys.CUSTOM_ACCENT_ARGB] = argb or 0xFF000000.toInt()
        it[Keys.USE_CUSTOM_ACCENT_COLOR] = true
        it[Keys.USE_DYNAMIC_COLOR] = false
    }
    suspend fun setGridColumnsCompact(cols: Int) = dataStore.edit { it[Keys.GRID_COLUMNS_COMPACT] = cols.coerceIn(1, 4) }
    suspend fun setGridColumnsExpanded(cols: Int) = dataStore.edit { it[Keys.GRID_COLUMNS_EXPANDED] = cols.coerceIn(2, 6) }
    suspend fun setTileAspectRatio(ratio: TileAspectRatio) = dataStore.edit { it[Keys.TILE_ASPECT_RATIO] = ratio.name }
    suspend fun setShowDurationBadge(show: Boolean) = dataStore.edit { it[Keys.SHOW_DURATION] = show }
    suspend fun setShowFileSizeBadge(show: Boolean) = dataStore.edit { it[Keys.SHOW_FILE_SIZE] = show }
    suspend fun setShowCreationDate(show: Boolean) = dataStore.edit { it[Keys.SHOW_CREATION_DATE] = show }
    suspend fun setShowResolutionBadge(show: Boolean) = dataStore.edit { it[Keys.SHOW_RESOLUTION] = show }
    suspend fun setShowVideoTitle(show: Boolean) = dataStore.edit { it[Keys.SHOW_TITLE] = show }
    suspend fun setGroupByDate(group: Boolean) = dataStore.edit { it[Keys.GROUP_BY_DATE] = group }
    suspend fun setSort(sortBy: SortBy, order: SortOrder) = dataStore.edit {
        it[Keys.SORT_BY] = sortBy.name
        it[Keys.SORT_ORDER] = order.name
    }
    suspend fun setDefaultPlaybackSpeed(speed: Float) = dataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    suspend fun setAutoPlayNext(enabled: Boolean) = dataStore.edit {
        it[Keys.AUTO_PLAY_NEXT] = enabled
        it[Keys.VIDEO_END_BEHAVIOR] = if (enabled) VideoEndBehavior.PLAY_NEXT.name else VideoEndBehavior.STOP.name
    }
    suspend fun setVideoEndBehavior(behavior: VideoEndBehavior) = dataStore.edit {
        it[Keys.VIDEO_END_BEHAVIOR] = behavior.name
        it[Keys.AUTO_PLAY_NEXT] = (behavior == VideoEndBehavior.PLAY_NEXT)
    }
    suspend fun setAutoResumePlayback(enabled: Boolean) = dataStore.edit { it[Keys.AUTO_RESUME] = enabled }
    suspend fun setEnablePlayerGestures(enabled: Boolean) = dataStore.edit { it[Keys.ENABLE_GESTURES] = enabled }
    suspend fun setShowTabletopFilmstrip(show: Boolean) = dataStore.edit { it[Keys.SHOW_TABLETOP_FILMSTRIP] = show }
    suspend fun setDefaultStartupTab(tab: StartupTab) = dataStore.edit { it[Keys.DEFAULT_STARTUP_TAB] = tab.name }
    suspend fun setAlbumSort(sortBy: AlbumSortBy, order: SortOrder) = dataStore.edit {
        it[Keys.ALBUM_SORT_BY] = sortBy.name
        it[Keys.ALBUM_SORT_ORDER] = order.name
    }
    suspend fun setAppFont(font: AppFontOption) = dataStore.edit { it[Keys.APP_FONT] = font.name }
    suspend fun setProgressBarStyle(style: ProgressBarStyle) = dataStore.edit { it[Keys.PROGRESS_BAR_STYLE] = style.name }
    suspend fun setProgressBarColorTheme(theme: ProgressBarColorTheme) = dataStore.edit { it[Keys.PROGRESS_BAR_COLOR_THEME] = theme.name }
    suspend fun setAlbumCover(folderName: String, videoUri: String?) = dataStore.edit { prefs ->
        val current = prefs[Keys.ALBUM_COVER_URIS_JSON]?.let { raw ->
            runCatching { Json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
        }?.toMutableMap() ?: mutableMapOf()

        if (videoUri.isNullOrBlank()) {
            current.remove(folderName)
        } else {
            current[folderName] = videoUri
        }
        prefs[Keys.ALBUM_COVER_URIS_JSON] = Json.encodeToString<Map<String, String>>(current)
    }
    suspend fun setAlbumHidden(folderName: String, hidden: Boolean) = dataStore.edit { prefs ->
        val current = (prefs[Keys.HIDDEN_ALBUMS] ?: emptySet()).toMutableSet()
        if (hidden) {
            current.add(folderName)
        } else {
            current.remove(folderName)
        }
        prefs[Keys.HIDDEN_ALBUMS] = current
    }
}
