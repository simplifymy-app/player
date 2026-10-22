package app.simplifymy.player.playback

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Size
import androidx.annotation.OptIn
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import java.util.concurrent.Executors

/**
 * Media3's default loader reads the URI as a file, which the album-art provider does not serve.
 * Album art comes from `loadThumbnail`, the same call the in-app images use.
 */
@OptIn(UnstableApi::class)
class ThumbnailBitmapLoader(private val context: Context) : BitmapLoader {

    private val delegate = DataSourceBitmapLoader(context)
    private val executor =
        MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "artwork").apply { isDaemon = true }
        })

    override fun supportsMimeType(mimeType: String): Boolean = delegate.supportsMimeType(mimeType)

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = delegate.decodeBitmap(data)

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = executor.submit<Bitmap> {
        context.contentResolver.loadThumbnail(uri, SIZE, null)
    }

    private companion object { val SIZE = Size(512, 512) }
}
