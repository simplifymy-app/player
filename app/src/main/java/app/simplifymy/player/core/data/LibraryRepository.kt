package app.simplifymy.player.core.data

import app.simplifymy.player.core.db.AppDatabase
import app.simplifymy.player.core.db.FavoriteEntity
import app.simplifymy.player.core.db.IgnoredFolderEntity
import app.simplifymy.player.core.db.HistoryEntity
import app.simplifymy.player.core.db.PlaylistEntity
import app.simplifymy.player.core.db.TrackEntity
import app.simplifymy.player.core.media.MediaStoreScanner
import app.simplifymy.player.core.model.Album
import app.simplifymy.player.core.model.Artist
import app.simplifymy.player.core.model.Folder
import app.simplifymy.player.core.model.isInsideFolder
import app.simplifymy.player.core.model.Playlist
import app.simplifymy.player.core.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class LibraryRepository(
    private val database: AppDatabase,
    private val scanner: MediaStoreScanner,
) {

    val changes: Flow<Unit> get() = scanner.changes()
    private val tracksDao = database.trackDao()
    private val favoritesDao = database.favoriteDao()
    private val ignoredDao = database.ignoredFolderDao()
    private val playlistsDao = database.playlistDao()
    private val historyDao = database.historyDao()

    private val favoritePaths: Flow<Set<String>> = favoritesDao.paths().map(List<String>::toSet)

    val ignoredFolders: Flow<List<String>> = ignoredDao.paths()

    /** Every folder with tracks in it, ignored ones included: the screen shows the whole list. */
    val folders: Flow<List<Folder>> = tracksDao.all().map { tracks ->
        tracks.asSequence()
            .map { it.path.substringBeforeLast('/') }
            .groupingBy { it }
            .eachCount()
            .map { (path, count) -> Folder(path, count) }
            .sortedBy { it.path }
    }

    val tracks: Flow<List<Track>> = tracksDao.all().withFavorites()

    val albums: Flow<List<Album>> = tracks.map { tracks ->
        tracks.groupBy { it.albumId }.map { (id, group) ->
            val first = group.first()
            Album(id, first.album, first.artist, group.size, group.sumOf { it.durationMs }, first.year)
        }.sortedBy { it.title.lowercase() }
    }


    val artists: Flow<List<Artist>> = tracks.map { tracks ->
        tracks.groupBy { it.artist }.map { (name, group) ->
            Artist(name, group.size, group.map { it.albumId }.distinct().size, group.sumOf { it.durationMs })
        }.sortedBy { it.name.lowercase() }
    }


    val playlists: Flow<List<Playlist>> = playlistsDao.all().map { rows ->
        rows.map { Playlist(it.id, it.name, it.trackCount, it.durationMs) }
    }

    val favorites: Flow<List<Track>> = combine(tracksDao.all(), favoritePaths) { tracks, paths ->
        tracks.filter { it.path in paths }.map { it.toTrack(favorite = true) }
    }

    val history: Flow<List<Track>> = historyDao.recent().withFavorites()

    fun albumTracks(albumId: Long): Flow<List<Track>> = tracksDao.inAlbum(albumId).withFavorites()

    fun artistTracks(artist: String): Flow<List<Track>> = tracksDao.byArtist(artist).withFavorites()

    fun playlistTracks(playlistId: Long): Flow<List<Track>> =
        playlistsDao.tracks(playlistId).withFavorites()

    /** MediaStore is the truth; the table is a cache, so it is swapped rather than merged. */
    suspend fun sync(): Int {
        val scanned = scanner.scan()
        tracksDao.replaceAll(scanned)
        return scanned.size
    }

    suspend fun tracksForPaths(paths: List<String>): List<Track> {
        val byPath = tracksDao.byPaths(paths).associateBy { it.path }
        return paths.mapNotNull { byPath[it]?.toTrack() }
    }

    suspend fun setIgnoredFolders(paths: Collection<String>) = ignoredDao.replaceAll(paths)

    suspend fun setFavorite(path: String, favorite: Boolean) {
        if (favorite) favoritesDao.add(FavoriteEntity(path)) else favoritesDao.remove(path)
    }

    suspend fun createPlaylist(name: String): Long =
        playlistsDao.create(PlaylistEntity(name = name, createdAt = System.currentTimeMillis()))

    suspend fun renamePlaylist(playlistId: Long, name: String) = playlistsDao.rename(playlistId, name)

    suspend fun deletePlaylist(playlistId: Long) = playlistsDao.delete(playlistId)

    suspend fun addToPlaylist(playlistId: Long, paths: List<String>) =
        playlistsDao.append(playlistId, paths)

    suspend fun removeFromPlaylist(playlistId: Long, path: String) =
        playlistsDao.removeEntry(playlistId, path)


    suspend fun recordPlay(path: String) =
        historyDao.add(HistoryEntity(path = path, playedAt = System.currentTimeMillis()))

    suspend fun clearHistory() = historyDao.clear()

    /** Ignored folders are filtered here, so no list has to remember to do it. */
    private fun Flow<List<TrackEntity>>.withFavorites(): Flow<List<Track>> =
        combine(this, favoritePaths, ignoredFolders) { entities, favorites, ignored ->
            entities
                .filterNot { entity -> ignored.any { entity.path.isInsideFolder(it) } }
                .map { it.toTrack(favorite = it.path in favorites) }
        }
}


private fun TrackEntity.toTrack(favorite: Boolean = false) = Track(
    id = id,
    path = path,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    durationMs = durationMs,
    trackNumber = trackNumber,
    discNumber = discNumber,
    year = year,
    size = size,
    dateAdded = dateAdded,
    favorite = favorite,
)
