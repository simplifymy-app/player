package app.simplifymy.player.core.media

import android.content.Context
import android.content.IntentSender
import android.provider.MediaStore
import app.simplifymy.player.core.model.Track

/**
 * Deleting audio the app does not own needs the user's own confirmation, so MediaStore builds the
 * request and the system shows the dialog. No extra permission, and Play-safe.
 */
class MediaWriter(private val context: Context) {

    fun deleteRequest(tracks: List<Track>): IntentSender =
        MediaStore.createDeleteRequest(
            context.contentResolver,
            tracks.map { MediaStoreScanner.trackUri(it.id) },
        ).intentSender
}
