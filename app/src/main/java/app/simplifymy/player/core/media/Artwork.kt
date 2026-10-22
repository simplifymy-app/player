package app.simplifymy.player.core.media

import android.content.Context
import android.net.Uri
import android.os.CancellationSignal
import android.util.Size
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.request.Options
import coil3.size.pxOrElse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.coroutineContext

/** Album art, addressed by the album's own MediaStore row. */
data class Artwork(val uri: Uri)

fun albumArtwork(albumId: Long): Artwork? =
    albumId.takeIf { it > 0 }?.let { Artwork(MediaStoreScanner.albumArtUri(it)) }

class ArtworkFetcher(
    private val context: Context,
    private val data: Artwork,
    private val options: Options,
) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        val signal = CancellationSignal()
        coroutineContext[Job]?.invokeOnCompletion { signal.cancel() }
        val size = Size(
            options.size.width.pxOrElse { FALLBACK_PX },
            options.size.height.pxOrElse { FALLBACK_PX },
        )
        val bitmap = loadThumbnail(size, signal)
        bitmap?.let { ImageFetchResult(it.asImage(), isSampled = true, dataSource = DataSource.DISK) }
    }

    private fun loadThumbnail(size: Size, signal: CancellationSignal) = try {
        context.contentResolver.loadThumbnail(data.uri, size, signal)
    } catch (_: IOException) {
        null
    }

    class Factory(private val context: Context) : Fetcher.Factory<Artwork> {
        override fun create(data: Artwork, options: Options, imageLoader: ImageLoader): Fetcher =
            ArtworkFetcher(context, data, options)
    }
}

class ArtworkKeyer : Keyer<Artwork> {
    override fun key(data: Artwork, options: Options): String = data.uri.toString()
}

private const val FALLBACK_PX = 512
