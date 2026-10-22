package app.simplifymy.player.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.simplifymy.player.R
import app.simplifymy.player.core.media.albumArtwork
import app.simplifymy.player.core.model.RowSpacing
import app.simplifymy.player.ui.theme.Radius
import app.simplifymy.player.ui.theme.RoleText
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Sizes
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.ui.theme.States
import coil3.compose.rememberAsyncImagePainter
import coil3.compose.AsyncImagePainter

/** Row spacing is a setting, so every list reads it here rather than being handed it. */
val LocalRowSpacing = staticCompositionLocalOf { RowSpacing.Medium }

/** Album art on a surface tile, with the note glyph showing through when there is none. */
@Composable
fun Artwork(albumId: Long, modifier: Modifier = Modifier, corner: Dp? = null) {
    val shape = corner?.let(::RoundedCornerShape) ?: Radius.content(Simplify.radius)
    val painter = rememberAsyncImagePainter(
        model = albumArtwork(albumId),
        contentScale = ContentScale.Crop,
    )
    val state by painter.state.collectAsState()
    // The last cover that loaded, held so it stays on screen until the next one is opaque.
    // Without it the crossfade reveals the empty tile, and the glyph flashed between tracks.
    var held by remember { mutableStateOf<Painter?>(null) }
    LaunchedEffect(state) {
        when (val current = state) {
            is AsyncImagePainter.State.Success -> held = current.painter
            is AsyncImagePainter.State.Error -> held = null
            else -> Unit
        }
    }

    Box(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Simplify.colors.surfaceAlt),
        contentAlignment = Alignment.Center,
    ) {
        if (held == null) {
            Icon(Icons.Track, tint = Simplify.colors.textFaint, size = 18.dp, decorative = true)
        }
        held?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Image(painter, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

/** One track. The row the whole library is made of. */
@Composable
fun TrackRow(
    title: String,
    subline: String,
    duration: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    albumId: Long = 0,
    number: String? = null,
    current: Boolean = false,
    playing: Boolean = false,
    favorite: Boolean = false,
    menu: (() -> List<MenuItem>)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = Simplify.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(if (current) colors.accent.copy(alpha = States.ROW_WASH) else Color.Transparent)
            .pressable(onClick, shape = RoundedCornerShape(0.dp))
            .padding(horizontal = Space.screen, vertical = LocalRowSpacing.current.dp.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.rowGap),
    ) {
        when {
            number != null -> RoleText(number, Simplify.type.value, color = colors.textFaint)
            current -> Box(
                Modifier.size(Sizes.playBlock).clip(Radius.control).background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (playing) Icons.Pause else Icons.Play,
                    tint = colors.onAccent, size = 14.dp, decorative = true,
                )
            }
            else -> Artwork(albumId, Modifier.size(Sizes.playBlock), corner = 4.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            RoleText(title, Simplify.type.body, color = if (current) colors.accent else colors.text, maxLines = 1)
            RoleText(subline, Simplify.type.meta, color = colors.textMuted, maxLines = 1)
        }
        if (favorite) Icon(Icons.Heart, tint = colors.accent, size = 14.dp, decorative = true)
        RoleText(duration, Simplify.type.value, color = colors.textMuted)
        trailing?.invoke()
        menu?.let { RowMenu(title, it, colors.textFaint) }
    }
}

/** A grid tile: art, then a sans name over a mono meta line. */
@Composable
fun ArtworkCard(
    albumId: Long,
    name: String,
    meta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    Column(
        modifier
            .pressable(onClick, shape = Radius.card, onLongClick = onLongClick)
            .padding(Space.gutter),
        verticalArrangement = Arrangement.spacedBy(Space.base),
    ) {
        Artwork(albumId, Modifier.fillMaxWidth())
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            RoleText(name, Simplify.type.body, maxLines = 1)
            RoleText(meta, Simplify.type.meta, color = Simplify.colors.textMuted, maxLines = 1)
        }
    }
}

/** Artists and playlists have no art of their own, so they read as rows with a glyph. */
@Composable
fun GlyphRow(
    icon: SimplifyIcon,
    name: String,
    meta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    trailing: String? = null,
    menu: (() -> List<MenuItem>)? = null,
) {
    val colors = Simplify.colors
    Row(
        modifier
            .fillMaxWidth()
            .pressable(onClick, shape = RoundedCornerShape(0.dp))
            .padding(horizontal = Space.screen, vertical = LocalRowSpacing.current.dp.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.rowGap),
    ) {
        Box(
            Modifier
                .size(Sizes.playBlock)
                .clip(Radius.control)
                .background(tint?.copy(alpha = States.SELECTED) ?: colors.surfaceAlt),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, tint = tint ?: colors.textMuted, size = 16.dp, decorative = true)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            RoleText(name, Simplify.type.body, maxLines = 1)
            RoleText(meta, Simplify.type.meta, color = colors.textMuted, maxLines = 1)
        }
        trailing?.let { RoleText(it, Simplify.type.value, color = colors.textMuted) }
        menu?.let { RowMenu(name, it, colors.textFaint) }
    }
}

/** Every row carries a "More" button, so each one names the item it belongs to. */
@Composable
private fun RowMenu(subject: String, menu: () -> List<MenuItem>, tint: Color) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconAction(
            Icons.More,
            { open = true },
            tint = tint,
            label = stringResource(R.string.action_more_for, subject),
        )
        if (open) Menu(true, menu(), { open = false })
    }
}

data class MenuItem(val label: String, val danger: Boolean = false, val onClick: () -> Unit)


@Composable
internal fun MenuLine(item: MenuItem, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(Space.settingsRow)
            .pressable(onClick, shape = RoundedCornerShape(0.dp))
            .padding(horizontal = Space.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoleText(
            item.label,
            Simplify.type.body,
            color = if (item.danger) Simplify.colors.danger else Simplify.colors.text,
            maxLines = 1,
        )
    }
}
