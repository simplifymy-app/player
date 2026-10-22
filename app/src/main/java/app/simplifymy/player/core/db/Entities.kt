package app.simplifymy.player.core.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** MediaStore is the source of truth; this table is a pure cache and is replaced wholesale. */
@Entity(tableName = "tracks", indices = [Index("album_id"), Index("artist"), Index("path")])
data class TrackEntity(
    @PrimaryKey val id: Long,
    val path: String,
    val title: String,
    val artist: String,
    val album: String,
    @ColumnInfo(name = "album_id") val albumId: Long,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    @ColumnInfo(name = "track_number") val trackNumber: Int,
    @ColumnInfo(name = "disc_number") val discNumber: Int,
    val year: Int,
    val size: Long,
    @ColumnInfo(name = "date_added") val dateAdded: Long,
)

/** Keyed by path, not id, so it survives a rescan or a file move. */
@Entity(tableName = "favorites")
data class FavoriteEntity(@PrimaryKey val path: String)

/** A folder the library pretends is not there. Stored as its absolute path, no trailing slash. */
@Entity(tableName = "ignored_folders")
data class IgnoredFolderEntity(@PrimaryKey val path: String)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlist_id", "path"],
    indices = [Index("playlist_id")],
)
data class PlaylistTrackEntity(
    @ColumnInfo(name = "playlist_id") val playlistId: Long,
    val path: String,
    val position: Int,
)

@Entity(tableName = "history", indices = [Index("played_at")])
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val path: String,
    @ColumnInfo(name = "played_at") val playedAt: Long,
)



data class PlaylistRow(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "track_count") val trackCount: Int,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
)
