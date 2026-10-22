package app.simplifymy.player

import android.app.Application
import android.content.Context
import app.simplifymy.player.core.media.Artwork
import app.simplifymy.player.core.media.ArtworkFetcher
import app.simplifymy.player.core.media.ArtworkKeyer
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.crossfade

class PlayerApp : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.start()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(ArtworkFetcher.Factory(this@PlayerApp), Artwork::class)
                add(ArtworkKeyer(), Artwork::class)
            }
            .crossfade(true)
            .build()
}

val Context.container: AppContainer
    get() = (applicationContext as PlayerApp).container
