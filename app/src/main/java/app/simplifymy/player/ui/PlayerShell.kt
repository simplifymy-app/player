package app.simplifymy.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.simplifymy.player.R
import app.simplifymy.player.core.model.BarPosition
import app.simplifymy.player.core.prefs.Settings as AppSettings
import app.simplifymy.player.ui.component.Hairline
import app.simplifymy.player.ui.component.Icon
import app.simplifymy.player.ui.component.Icons
import app.simplifymy.player.ui.component.IconAction
import app.simplifymy.player.ui.component.MiniPlayer
import app.simplifymy.player.ui.component.SimplifyIcon
import app.simplifymy.player.ui.component.pressable
import app.simplifymy.player.ui.screen.album.AlbumScreen
import app.simplifymy.player.ui.screen.artist.ArtistScreen
import app.simplifymy.player.ui.screen.history.HistoryScreen
import app.simplifymy.player.ui.screen.library.LibraryScreen
import app.simplifymy.player.ui.screen.nowplaying.LyricsScreen
import app.simplifymy.player.ui.screen.nowplaying.NowPlayingScreen
import app.simplifymy.player.ui.screen.nowplaying.QueueScreen
import app.simplifymy.player.ui.screen.permission.AudioPermissionGate
import app.simplifymy.player.ui.screen.playlist.PlaylistScreen
import app.simplifymy.player.ui.screen.search.SearchScreen
import app.simplifymy.player.ui.screen.folders.FoldersScreen
import app.simplifymy.player.ui.screen.settings.SettingsScreen
import app.simplifymy.player.ui.theme.Motion
import app.simplifymy.player.ui.theme.RoleText
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.ui.theme.enterTween
import app.simplifymy.player.ui.theme.exitTween
import kotlinx.serialization.Serializable

@Serializable object Library
@Serializable object Search
@Serializable object Queue
@Serializable object Lyrics
@Serializable object History
@Serializable object Settings
@Serializable object Folders
@Serializable data class Album(val albumId: Long)
@Serializable data class Artist(val name: String)
@Serializable data class Playlist(val playlistId: Long, val name: String)

/**
 * The nav bar and the mini player sit outside the NavHost, so the bar never unmounts when a
 * screen changes and playback survives every navigation.
 */
@Composable
fun PlayerShell(settings: AppSettings, modifier: Modifier = Modifier) {
    AudioPermissionGate {
        val navController = rememberNavController()
        val entry by navController.currentBackStackEntryAsState()
        val destination = entry?.destination
        val onTab = destination?.hasRoute(Library::class) == true ||
            destination?.hasRoute(Search::class) == true
        // The player is a layer over the shell, not a destination: that way the library stays
        // composed behind it and shows through as the player is dragged away.
        var playerOpen by rememberSaveable { mutableStateOf(false) }
        val state = playback
        val position = LocalPosition.current
        val player = rememberPlayer()
        val playerRise = enterTween<IntOffset>(Motion.SCREEN)
        val playerFall = exitTween<IntOffset>(Motion.SCREEN)
        val goTo: (Any) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(Library) { inclusive = route == Library }
                launchSingleTop = true
            }
        }

        val onSearch = destination?.hasRoute(Search::class) == true
        // The screens place this group, so it travels with their own overflow.
        val navIcons: @Composable () -> Unit = {
            NavIcon(Icons.Playlist, R.string.nav_library, !onSearch) { goTo(Library) }
            NavIcon(Icons.Search, R.string.nav_search, onSearch) { goTo(Search) }
        }
        val chromeBelow = state.loaded

        Box(modifier) {
            Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .weight(1f)
                    // Whatever the shell draws below already owns that inset; screens must not re-add it.
                    .then(
                        if (chromeBelow) Modifier.consumeWindowInsets(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
                        ) else Modifier
                    )
            ) {
                PlayerNavHost(navController, Modifier.fillMaxSize(), settings, navIcons)
            }
            // Going fullscreen drops the bar outright: fading it left the layout to snap back
            // at the end of the fade, which is the jump. Loading a track still fades it in.
            AnimatedVisibility(
                visible = state.loaded,
                enter = fadeIn(enterTween(Motion.CHROME)),
                exit = fadeOut(exitTween(Motion.CHROME)),
            ) {
                state.track?.let { track ->
                    MiniPlayer(
                        track = track,
                        playing = state.playing,
                        progress = { position.value.progress },
                        onExpand = { playerOpen = true },
                        onToggle = player::toggle,
                        onNext = player::next,
                        onPrevious = player::previous,
                        onSeek = { player.seekTo((it * state.durationMs).toLong()) },
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
                        ),
                    )
                }
            }
            }

            AnimatedVisibility(
                visible = playerOpen && state.loaded,
                enter = slideInVertically(playerRise) { it },
                exit = slideOutVertically(playerFall) { it },
            ) {
                NowPlayingScreen(
                    onBack = { playerOpen = false },
                    onOpenQueue = { playerOpen = false; navController.navigate(Queue) },
                    onOpenLyrics = { playerOpen = false; navController.navigate(Lyrics) },
                    onOpenAlbum = { playerOpen = false; navController.navigate(Album(it)) },
                    onOpenArtist = { playerOpen = false; navController.navigate(Artist(it)) },
                )
            }
            BackHandler(enabled = playerOpen) { playerOpen = false }
        }
    }
}

@Composable
private fun PlayerNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    settings: AppSettings,
    navIcons: @Composable () -> Unit,
) {
    val openSettings = { navController.navigate(Settings) }
    val motion = rememberScreenTransitions(settings.screenMotion)
    val detail = rememberDetailTransitions(settings.screenMotion)
    NavHost(
        navController = navController,
        startDestination = Library,
        modifier = modifier,
        enterTransition = motion.enter,
        exitTransition = motion.exit,
        popEnterTransition = motion.popEnter,
        popExitTransition = motion.popExit,
    ) {
        composable<Library> {
            LibraryScreen(
                settings = settings,
                navIcons = navIcons,
                onOpenAlbum = { navController.navigate(Album(it)) },
                onOpenArtist = { navController.navigate(Artist(it)) },
                onOpenPlaylist = { navController.navigate(Playlist(it.id, it.name)) },
                onOpenHistory = { navController.navigate(History) },
                onOpenFolders = { navController.navigate(Folders) },
                onOpenSettings = { openSettings() },
            )
        }
        composable<Search> {
            SearchScreen(
                navIcons = navIcons,
                position = settings.navPosition,
                onOpenAlbum = { navController.navigate(Album(it)) },
                onOpenArtist = { navController.navigate(Artist(it)) },
            )
        }
        composable<Album>(
            enterTransition = detail.enter,
            exitTransition = detail.exit,
            popEnterTransition = detail.popEnter,
            popExitTransition = detail.popExit,
        ) { entry ->
            AlbumScreen(
                albumId = entry.toRoute<Album>().albumId,
                onBack = navController::popBackStack,
                onOpenArtist = { navController.navigate(Artist(it)) },
            )
        }
        composable<Artist>(
            enterTransition = detail.enter,
            exitTransition = detail.exit,
            popEnterTransition = detail.popEnter,
            popExitTransition = detail.popExit,
        ) { entry ->
            ArtistScreen(
                name = entry.toRoute<Artist>().name,
                onBack = navController::popBackStack,
                onOpenAlbum = { navController.navigate(Album(it)) },
            )
        }
        composable<Playlist>(
            enterTransition = detail.enter,
            exitTransition = detail.exit,
            popEnterTransition = detail.popEnter,
            popExitTransition = detail.popExit,
        ) { entry ->
            val route = entry.toRoute<Playlist>()
            PlaylistScreen(
                playlistId = route.playlistId,
                name = route.name,
                onBack = navController::popBackStack,
            )
        }
        composable<Queue> { QueueScreen(onBack = navController::popBackStack) }
        composable<Lyrics> { LyricsScreen(onBack = navController::popBackStack) }
        composable<History> { HistoryScreen(onBack = navController::popBackStack) }
        composable<Settings> {
            SettingsScreen(
                onBack = navController::popBackStack,
                onOpenFolders = { navController.navigate(Folders) },
            )
        }
        composable<Folders> { FoldersScreen(onBack = navController::popBackStack) }
    }
}


/** Accent marks the active one; there is no label either way up. */
@Composable
private fun NavIcon(icon: SimplifyIcon, labelRes: Int, active: Boolean, onClick: () -> Unit) {
    IconAction(
        icon = icon,
        onClick = onClick,
        tint = if (active) Simplify.colors.accent else Simplify.colors.textMuted,
        label = stringResource(labelRes),
    )
}

