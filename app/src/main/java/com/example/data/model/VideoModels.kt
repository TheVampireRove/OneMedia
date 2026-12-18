package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "videos")
data class LocalVideoEntity(
    @PrimaryKey val uri: String,
    val title: String,
    val fileName: String,
    val folderName: String,
    val folderUri: String? = null,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val dateAddedMs: Long = System.currentTimeMillis(),
    val width: Int = 0,
    val height: Int = 0,
    val mimeType: String = "video/mp4",
    val bitrate: Long = 0L,
    val frameRate: Float = 0f,
    val isFavorite: Boolean = false,
    val lastPlayedPositionMs: Long = 0L,
    val lastPlayedAtMs: Long = 0L,
    val playCount: Int = 0
) {
    val progressFraction: Float
        get() = if (durationMs > 0L && lastPlayedPositionMs > 1_000L) {
            (lastPlayedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val resolutionTag: String
        get() {
            val maxDim = maxOf(width, height)
            val minDim = minOf(width, height)
            return when {
                maxDim >= 3840 || minDim >= 2160 -> "4K"
                maxDim >= 2560 || minDim >= 1440 -> "2K"
                maxDim >= 1920 || minDim >= 1080 -> "1080p"
                maxDim >= 1280 || minDim >= 720 -> "720p"
                maxDim > 0 -> "${minDim}p"
                else -> "HD"
            }
        }

    val isHighDefinition: Boolean
        get() = maxOf(width, height) >= 1920 || minOf(width, height) >= 1080
}

@Entity(tableName = "linked_folders")
data class LinkedFolderEntity(
    @PrimaryKey val treeUri: String,
    val displayName: String,
    val addedAtMs: Long = System.currentTimeMillis(),
    val lastScannedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_videos",
    primaryKeys = ["playlistId", "videoUri"]
)
data class PlaylistVideoCrossRef(
    val playlistId: Long,
    val videoUri: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "video_bookmarks")
data class VideoBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val videoUri: String,
    val positionMs: Long,
    val label: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class VideoFolderSummary(
    val folderName: String,
    val folderUri: String?,
    val videoCount: Int,
    val totalSizeBytes: Long,
    val totalDurationMs: Long,
    val latestDateMs: Long,
    val previewUris: List<String>
)

data class PlaylistSummary(
    val playlist: PlaylistEntity,
    val videos: List<LocalVideoEntity>
)

enum class SortBy(val label: String) {
    DATE_CREATED("Creation Date"),
    NAME("Title"),
    DURATION("Duration"),
    SIZE("File Size"),
    RECENTLY_WATCHED("Recently Watched")
}

enum class SortOrder(val label: String) {
    DESCENDING("Descending"),
    ASCENDING("Ascending")
}

enum class VideoFilter(val label: String) {
    ALL("All Videos"),
    FAVORITES("Favorites"),
    HD_4K("1080p / 4K"),
    SHORT_CLIPS("Short (<1m)"),
    LONG_VIDEOS("Long (>5m)"),
    UNWATCHED("Unwatched")
}

enum class TileAspectRatio(val label: String, val ratio: Float) {
    STANDARD_16_9("16:9 Cinema", 16f / 9f),
    CARD_4_3("4:3 Classic", 4f / 3f),
    SQUARE_1_1("1:1 Square", 1f)
}

enum class StartupTab(val id: String, val label: String) {
    VIDEOS("videos", "Videos"),
    ALBUMS("albums", "Albums"),
    COLLECTIONS("collections", "Collections"),
    SETTINGS("settings", "Settings")
}

enum class AlbumSortBy(val label: String) {
    DATE("Date"),
    NAME("Name"),
    SIZE("Size"),
    VIDEO_COUNT("Count")
}

enum class AppFontOption(val displayName: String, val tagline: String) {
    SYSTEM("System Font", "Matches your device's system font"),
    ONEMEDIA("OneMedia Sans", "Plus Jakarta Sans & Inter · Signature"),
    SORA("Sora", "Sleek modern geometric sans"),
    MANROPE("Manrope", "Clean contemporary professional"),
    DM_SANS("DM Sans", "Crisp minimalist editorial UI"),
    URBANIST("Urbanist", "Airy neo-grotesque modern"),
    POPPINS("Poppins", "Balanced friendly geometric"),
    OUTFIT("Outfit", "Smooth rounded contemporary sans"),
    SPACE_GROTESK("Space Grotesk", "Sharp technical neo-grotesk"),
    SYNE("Syne", "Bold avant-garde studio display"),
    BRICOLAGE("Bricolage Grotesque", "Expressive playful neo-grotesk"),
    FREDOKA("Fredoka", "Fun bubbly rounded display"),
    QUICKSAND("Quicksand", "Light friendly rounded curves"),
    COMFORTAA("Comfortaa", "Soft futuristic rounded geometric"),
    FRAUNCES("Fraunces", "Warm expressive modern serif"),
    PLAYFAIR("Playfair Display", "Refined high-contrast editorial serif"),
    JETBRAINS_MONO("JetBrains Mono", "Pro developer precision mono"),
    ROBOTO_MONO("Roboto Mono", "Clean technical monospace")
}

enum class VideoEndBehavior(val label: String, val tagline: String) {
    PLAY_NEXT("Play Next Video", "Automatically advance to the next video in the queue"),
    REPLAY("Replay Current Video", "Loop the current video automatically when it ends"),
    STOP("Stop at End", "Pause on the final frame and reveal controls")
}

enum class ProgressBarStyle(val displayName: String, val tagline: String) {
    EXPRESSIVE_WAVY("M3 Expressive Wave", "Animated sinusoidal wave with glowing ring"),
    EXPRESSIVE_PILL("M3 Expressive Capsule", "Bold rounded capsule with split vertical handle"),
    MODERN_GRADIENT("Modern Gradient Glow", "Sleek luminous gradient bar with soft bloom"),
    EXPRESSIVE_WAVEFORM("Expressive Bars", "Animated rhythmic bars across the timeline"),
    NEON_LASER("Neon Laser Beam", "Ultra-crisp glowing beam with diamond cursor"),
    MINIMAL_ONEUI("One UI Minimal", "Refined slim track with smooth tactile dot")
}

enum class ProgressBarColorTheme(
    val displayName: String,
    val startHex: Long?,
    val endHex: Long?,
    val midHex: Long? = null
) {
    APP_THEME("App Theme", null, null),
    SUNSET_CORAL("Sunset Coral", 0xFFFF5E7E, 0xFFFFB86C),
    AURORA_CYAN("Aurora Cyan", 0xFF00E5FF, 0xFF7C4DFF),
    EMERALD_MINT("Emerald Mint", 0xFF00E676, 0xFF1DE9B6),
    GALAXY_VIOLET("Galaxy Violet", 0xFFB388FF, 0xFFFF4081),
    SOLAR_GOLD("Solar Gold", 0xFFFFD54F, 0xFFFF6D00),
    CRIMSON_BLAZE("Crimson Blaze", 0xFFFF1744, 0xFFFF9100),
    OCEAN_DEEP("Ocean Deep", 0xFF2979FF, 0xFF00E5FF),
    CYBER_NEON("Cyber Neon", 0xFFFF00CC, 0xFF00F5FF, 0xFF7C4DFF),
    PRISM_SPECTRUM("Prism Spectrum", 0xFFFF5252, 0xFF7C4DFF, 0xFF00E5FF),
    ROSE_QUARTZ("Rose Quartz", 0xFFF48FB1, 0xFFCE93D8),
    LIME_ELECTRIC("Electric Lime", 0xFFC6FF00, 0xFF00E676),
    MIDNIGHT_IRIS("Midnight Iris", 0xFF536DFE, 0xFFE040FB),
    CHERRY_BLOOM("Cherry Bloom", 0xFFFF80AB, 0xFFFF1744),
    COPPER_DUSK("Copper Dusk", 0xFFFFAB91, 0xFFFF7043, 0xFFFFCA28),
    PURE_FROST("Pure Frost", 0xFFFFFFFF, 0xFFCFD8DC)
}
