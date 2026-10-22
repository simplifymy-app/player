package app.simplifymy.player.core.model

import androidx.annotation.StringRes
import app.simplifymy.player.R

/** One audio file. Everything else in the library is an aggregate over these. */
data class Track(
    val id: Long,
    val path: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val trackNumber: Int,
    val discNumber: Int,
    val year: Int,
    val size: Long,
    val dateAdded: Long,
    val favorite: Boolean = false,
) {
    val artistOrUnknown: String get() = artist.ifBlank { "" }
}

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val trackCount: Int,
    val durationMs: Long,
    val year: Int,
)

data class Artist(
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val durationMs: Long,
)

/** A folder on disk, and how many tracks it holds. It is only ever built from tracks. */
data class Folder(val path: String, val trackCount: Int) {
    val name: String get() = path.substringAfterLast('/').ifEmpty { path }
}

data class Playlist(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val durationMs: Long,
)

enum class LibraryTab(@StringRes val labelRes: Int) {
    Tracks(R.string.tab_tracks),
    Albums(R.string.tab_albums),
    Artists(R.string.tab_artists),
    Playlists(R.string.tab_playlists),
}

/** How much air a list row gets. All three come from the system's spacing set. */
enum class RowSpacing(@StringRes val labelRes: Int, val dp: Int) {
    Small(R.string.spacing_small, 4),
    Medium(R.string.spacing_medium, 12),
    Large(R.string.spacing_large, 16),
}

/** How one screen gives way to the next. No bounce, no overshoot, no spring. */
enum class ScreenMotion(@StringRes val labelRes: Int) {
    None(R.string.motion_none),
    Fade(R.string.motion_fade),
}

enum class BarPosition(@StringRes val labelRes: Int) {
    Top(R.string.position_top),
    Bottom(R.string.position_bottom),
}

enum class TabStyle(@StringRes val labelRes: Int) {
    Text(R.string.style_text),
    TextAndIcon(R.string.style_text_icon),
    Icon(R.string.style_icon),
}

enum class SortKey(@StringRes val labelRes: Int) {
    Title(R.string.sort_title),
    Artist(R.string.sort_artist),
    Album(R.string.sort_album),
    Duration(R.string.sort_duration),
    DateAdded(R.string.sort_date_added),
}

data class Sorting(val key: SortKey = SortKey.Title, val descending: Boolean = false)

/**
 * True when this path sits in [folder] or any folder below it. The separator matters: without it
 * ignoring `/Music` would also hide `/Music Videos`.
 */
fun String.isInsideFolder(folder: String): Boolean =
    this == folder || startsWith("$folder/")

fun List<Track>.sortedBy(sorting: Sorting): List<Track> {
    val ordered = when (sorting.key) {
        SortKey.Title -> sortedBy { it.title.lowercase() }
        SortKey.Artist -> sortedBy { it.artist.lowercase() }
        SortKey.Album -> sortedWith(compareBy({ it.album.lowercase() }, { it.discNumber }, { it.trackNumber }))
        SortKey.Duration -> sortedBy { it.durationMs }
        SortKey.DateAdded -> sortedBy { it.dateAdded }
    }
    return if (sorting.descending) ordered.reversed() else ordered
}

fun List<Track>.totalDurationMs(): Long = sumOf { it.durationMs }
