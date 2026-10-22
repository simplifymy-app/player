package app.simplifymy.player.ui.screen.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.simplifymy.player.R
import app.simplifymy.player.container
import app.simplifymy.player.core.data.LyricLine
import app.simplifymy.player.core.data.activeIndexAt
import app.simplifymy.player.ui.component.DetailBar
import app.simplifymy.player.ui.component.EmptyState
import app.simplifymy.player.ui.LocalPosition
import app.simplifymy.player.ui.playback
import app.simplifymy.player.ui.theme.Radius
import app.simplifymy.player.ui.theme.RoleText
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Space

@Composable
fun LyricsScreen(onBack: () -> Unit) {
    val state = playback
    val reader = LocalContext.current.container.lyrics
    val path = state.track?.path
    var lines by remember(path) { mutableStateOf<List<LyricLine>>(emptyList()) }
    val listState = rememberLazyListState()

    LaunchedEffect(path) { lines = path?.let { reader.read(it) } ?: emptyList() }

    val active = lines.activeIndexAt(LocalPosition.current.value.positionMs)
    LaunchedEffect(active) {
        if (active >= 0 && lines.isNotEmpty()) {
            listState.animateScrollToItem(active, scrollOffset = -CENTRE_OFFSET_PX)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        DetailBar(
            title = stringResource(R.string.lyrics_title),
            onBack = onBack,
            meta = state.track?.title,
        )
        if (lines.isEmpty()) {
            EmptyState(
                stringResource(R.string.empty_lyrics_title),
                stringResource(R.string.empty_lyrics_message),
                Modifier.padding(top = Space.section),
            )
            return@Column
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = Space.screen),
        ) {
            itemsIndexed(lines) { index, line ->
                val current = index == active
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = Space.gutter)
                        .clip(Radius.control)
                        .background(
                            if (current) Simplify.colors.surfaceAlt
                            else androidx.compose.ui.graphics.Color.Transparent
                        )
                        .padding(horizontal = Space.base, vertical = Space.base),
                ) {
                    RoleText(
                        line.text,
                        if (current) Simplify.type.title else Simplify.type.body,
                        color = if (current) Simplify.colors.text else Simplify.colors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private const val CENTRE_OFFSET_PX = 400
