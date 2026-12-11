package com.aura.music.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val uri: String,
    val artworkUri: String?,
    val durationMs: Long,
    val isLocal: Boolean,
    val addedAt: Long
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long
)

@Entity(tableName = "playlist_tracks", indices = [Index("playlistId")])
data class PlaylistTrackEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val playlistId: Long,
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val uri: String,
    val artworkUri: String?,
    val durationMs: Long,
    val isLocal: Boolean,
    val addedAt: Long
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val uri: String,
    val artworkUri: String?,
    val durationMs: Long,
    val isLocal: Boolean,
    val playedAt: Long
)

data class PlaylistInfo(val id: Long, val name: String, val createdAt: Long, val trackCount: Int)

fun FavoriteEntity.toTrack() = Track(id, title, artist, album, uri, artworkUri, durationMs, isLocal)
fun PlaylistTrackEntity.toTrack() = Track(trackId, title, artist, album, uri, artworkUri, durationMs, isLocal)
fun HistoryEntity.toTrack() = Track(trackId, title, artist, album, uri, artworkUri, durationMs, isLocal)

fun Track.toFavorite() = FavoriteEntity(id, title, artist, album, uri, artworkUri, durationMs, isLocal, System.currentTimeMillis())
fun Track.toPlaylistTrack(playlistId: Long) =
    PlaylistTrackEntity(0, playlistId, id, title, artist, album, uri, artworkUri, durationMs, isLocal, System.currentTimeMillis())
fun Track.toHistory() = HistoryEntity(0, id, title, artist, album, uri, artworkUri, durationMs, isLocal, System.currentTimeMillis())

@Dao
interface AppDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun favorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun removeFavorite(id: String)

    @Query("SELECT p.id AS id, p.name AS name, p.createdAt AS createdAt, (SELECT COUNT(*) FROM playlist_tracks t WHERE t.playlistId = p.id) AS trackCount FROM playlists p ORDER BY p.createdAt DESC")
    fun playlists(): Flow<List<PlaylistInfo>>

    @Insert
    suspend fun insertPlaylist(entity: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id")
    suspend fun deletePlaylistTracks(id: Long)

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :id ORDER BY rowId ASC")
    fun playlistTracks(id: Long): Flow<List<PlaylistTrackEntity>>

    @Insert
    suspend fun insertPlaylistTrack(entity: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE rowId = :rowId")
    suspend fun removePlaylistTrack(rowId: Long)

    @Query("SELECT * FROM history ORDER BY playedAt DESC LIMIT 200")
    fun history(): Flow<List<HistoryEntity>>

    @Insert
    suspend fun insertHistory(entity: HistoryEntity)

    @Query("DELETE FROM history WHERE trackId = :trackId")
    suspend fun deleteHistoryByTrack(trackId: String)

    @Query("DELETE FROM history")
    suspend fun clearHistory()
}

@Database(
    entities = [FavoriteEntity::class, PlaylistEntity::class, PlaylistTrackEntity::class, HistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "aura.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
