package app.simplifymy.player.core.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {

    @Query("SELECT * FROM tracks")
    fun all(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE album_id = :albumId ORDER BY disc_number, track_number")
    fun inAlbum(albumId: Long): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE artist = :artist ORDER BY album, disc_number, track_number")
    fun byArtist(artist: String): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE path IN (:paths)")
    suspend fun byPaths(paths: List<String>): List<TrackEntity>



    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tracks: List<TrackEntity>)

    @Query("DELETE FROM tracks")
    suspend fun clear()

    @Transaction
    suspend fun replaceAll(tracks: List<TrackEntity>) {
        clear()
        insertAll(tracks)
    }
}

@Dao
interface FavoriteDao {

    @Query("SELECT path FROM favorites")
    fun paths(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE path = :path")
    suspend fun remove(path: String)
}

@Dao
interface IgnoredFolderDao {

    @Query("SELECT path FROM ignored_folders ORDER BY path")
    fun paths(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(folder: IgnoredFolderEntity)

    @Query("DELETE FROM ignored_folders WHERE path = :path")
    suspend fun remove(path: String)

    @Query("DELETE FROM ignored_folders")
    suspend fun clear()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addAll(folders: List<IgnoredFolderEntity>)

    /** The screen edits the whole set at once, so it is saved the same way. */
    @Transaction
    suspend fun replaceAll(paths: Collection<String>) {
        clear()
        addAll(paths.map(::IgnoredFolderEntity))
    }
}

@Dao
interface PlaylistDao {

    @Query(
        """
        SELECT p.id, p.name, COUNT(t.path) AS track_count,
               COALESCE(SUM(t.duration_ms), 0) AS duration_ms
        FROM playlists p
        LEFT JOIN playlist_tracks pt ON pt.playlist_id = p.id
        LEFT JOIN tracks t ON t.path = pt.path
        GROUP BY p.id ORDER BY p.created_at DESC
        """
    )
    fun all(): Flow<List<PlaylistRow>>

    @Query(
        """
        SELECT t.* FROM playlist_tracks pt
        JOIN tracks t ON t.path = pt.path
        WHERE pt.playlist_id = :playlistId ORDER BY pt.position
        """
    )
    fun tracks(playlistId: Long): Flow<List<TrackEntity>>

    @Insert
    suspend fun create(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :playlistId")
    suspend fun rename(playlistId: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun delete(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlist_id = :playlistId")
    suspend fun clearEntries(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlist_id = :playlistId AND path = :path")
    suspend fun removeEntry(playlistId: Long, path: String)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlist_id = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addEntries(entries: List<PlaylistTrackEntity>)

    @Transaction
    suspend fun append(playlistId: Long, paths: List<String>) {
        val start = nextPosition(playlistId)
        addEntries(paths.mapIndexed { offset, path -> PlaylistTrackEntity(playlistId, path, start + offset) })
    }

}

@Dao
interface HistoryDao {

    @Query(
        """
        SELECT t.* FROM history h JOIN tracks t ON t.path = h.path
        GROUP BY h.path ORDER BY MAX(h.played_at) DESC LIMIT :limit
        """
    )
    fun recent(limit: Int = 100): Flow<List<TrackEntity>>

    @Insert
    suspend fun add(entry: HistoryEntity)

    @Query("DELETE FROM history")
    suspend fun clear()
}
