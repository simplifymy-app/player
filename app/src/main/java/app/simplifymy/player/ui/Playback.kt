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

val LocalPlayback = staticCompositionLocalOf { PlaybackState() }

val LocalPosition = staticCompositionLocalOf<State<PlaybackPosition>> {
    mutableStateOf(PlaybackPosition())
}

val playback: PlaybackState
    @Composable @ReadOnlyComposable get() = LocalPlayback.current

@Composable
fun rememberPlayer(): PlayerController = LocalContext.current.container.player
