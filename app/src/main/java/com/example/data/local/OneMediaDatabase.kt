package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.LinkedFolderEntity
import com.example.data.model.LocalVideoEntity
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistVideoCrossRef
import com.example.data.model.VideoBookmarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OneMediaDao {
    @Query("SELECT * FROM videos WHERE sizeBytes > 0 AND fileName NOT LIKE '.%' AND title NOT LIKE '.%' ORDER BY dateAddedMs DESC")
    fun observeAllVideos(): Flow<List<LocalVideoEntity>>

    @Query("SELECT * FROM videos WHERE uri = :uri LIMIT 1")
    suspend fun getVideoByUri(uri: String): LocalVideoEntity?

    @Query("SELECT * FROM videos WHERE uri = :uri LIMIT 1")
    fun observeVideoByUri(uri: String): Flow<LocalVideoEntity?>

    @Query("SELECT * FROM videos WHERE isFavorite = 1 AND sizeBytes > 0 AND fileName NOT LIKE '.%' AND title NOT LIKE '.%' ORDER BY dateAddedMs DESC")
    fun observeFavoriteVideos(): Flow<List<LocalVideoEntity>>

    @Query("SELECT * FROM videos WHERE lastPlayedAtMs > 0 AND sizeBytes > 0 AND fileName NOT LIKE '.%' AND title NOT LIKE '.%' ORDER BY lastPlayedAtMs DESC LIMIT 20")
    fun observeRecentlyWatched(): Flow<List<LocalVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideos(videos: List<LocalVideoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideo(video: LocalVideoEntity)

    @Query("UPDATE videos SET isFavorite = :isFavorite WHERE uri = :uri")
    suspend fun setFavorite(uri: String, isFavorite: Boolean)

    @Query("UPDATE videos SET isFavorite = :isFavorite WHERE uri IN (:uris)")
    suspend fun setFavoritesBatch(uris: List<String>, isFavorite: Boolean)

    @Query(
        "UPDATE videos SET lastPlayedPositionMs = :positionMs, lastPlayedAtMs = :playedAtMs, " +
            "playCount = playCount + :incrementPlayCount WHERE uri = :uri"
    )
    suspend fun updatePlaybackProgress(
        uri: String,
        positionMs: Long,
        playedAtMs: Long,
        incrementPlayCount: Int
    )

    @Query("DELETE FROM videos WHERE uri IN (:uris)")
    suspend fun deleteVideosByUris(uris: List<String>)

    @Query("DELETE FROM videos WHERE folderUri = :folderUri")
    suspend fun deleteVideosByFolderUri(folderUri: String)

    @Query("DELETE FROM videos WHERE sizeBytes <= 0 OR fileName LIKE '.%' OR title LIKE '.%'")
    suspend fun deleteInvalidVideos()

    @Query("SELECT * FROM videos")
    suspend fun getAllVideosSnapshot(): List<LocalVideoEntity>

    @Query("SELECT uri FROM videos WHERE uri LIKE 'content://media/%'")
    suspend fun getMediaStoreVideoUris(): List<String>

    @Query("SELECT uri FROM videos WHERE folderUri = :folderUri")
    suspend fun getVideoUrisByFolderUri(folderUri: String): List<String>

    // Linked SAF folders
    @Query("SELECT * FROM linked_folders ORDER BY addedAtMs DESC")
    fun observeLinkedFolders(): Flow<List<LinkedFolderEntity>>

    @Query("SELECT * FROM linked_folders")
    suspend fun getLinkedFolders(): List<LinkedFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLinkedFolder(folder: LinkedFolderEntity)

    @Query("DELETE FROM linked_folders WHERE treeUri = :treeUri")
    suspend fun deleteLinkedFolder(treeUri: String)

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_videos ORDER BY addedAtMs DESC")
    fun observeAllPlaylistRefs(): Flow<List<PlaylistVideoCrossRef>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_videos WHERE playlistId = :playlistId")
    suspend fun deletePlaylistRefs(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistRefs(refs: List<PlaylistVideoCrossRef>)

    @Query("DELETE FROM playlist_videos WHERE playlistId = :playlistId AND videoUri = :videoUri")
    suspend fun removeVideoFromPlaylist(playlistId: Long, videoUri: String)

    // Bookmarks
    @Query("SELECT * FROM video_bookmarks WHERE videoUri = :videoUri ORDER BY positionMs ASC")
    fun observeBookmarksForVideo(videoUri: String): Flow<List<VideoBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: VideoBookmarkEntity): Long

    @Query("DELETE FROM video_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)
}

@Database(
    entities = [
        LocalVideoEntity::class,
        LinkedFolderEntity::class,
        PlaylistEntity::class,
        PlaylistVideoCrossRef::class,
        VideoBookmarkEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OneMediaDatabase : RoomDatabase() {
    abstract fun dao(): OneMediaDao

    companion object {
        @Volatile
        private var INSTANCE: OneMediaDatabase? = null

        fun getInstance(context: Context): OneMediaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OneMediaDatabase::class.java,
                    "onemedia_local_library.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
