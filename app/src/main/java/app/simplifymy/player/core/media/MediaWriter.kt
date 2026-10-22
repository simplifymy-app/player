package app.simplifymy.player.core.media

import android.content.Context
import android.content.IntentSender
import android.provider.MediaStore
import app.simplifymy.player.core.model.Track

class MediaWriter(private val context: Context) {

    fun deleteRequest(tracks: List<Track>): IntentSender =
        MediaStore.createDeleteRequest(
            context.contentResolver,
            tracks.map { MediaStoreScanner.trackUri(it.id) },
        ).intentSender
}
