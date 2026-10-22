package app.simplifymy.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import app.simplifymy.player.container
import app.simplifymy.player.playback.PlaybackPosition
import app.simplifymy.player.playback.PlaybackState
import app.simplifymy.player.playback.PlayerController

/** Playback is one StateFlow on one controller, so it needs a composition local, not a ViewModel. */
val LocalPlayback = staticCompositionLocalOf { PlaybackState() }

/** Kept separate because it ticks: read it as late as possible, ideally in the draw phase. */
val LocalPosition = staticCompositionLocalOf<State<PlaybackPosition>> {
    mutableStateOf(PlaybackPosition())
}

val playback: PlaybackState
    @Composable @ReadOnlyComposable get() = LocalPlayback.current

@Composable
fun rememberPlayer(): PlayerController = LocalContext.current.container.player
