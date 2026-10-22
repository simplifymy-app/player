package app.simplifymy.player.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import app.simplifymy.player.R
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Sizes

/** One 20x20 viewport, 1.5 stroke, round caps and joins. Fill only on Play and More. */
data class SimplifyIcon(val path: String, @StringRes val label: Int, val filled: Boolean = false)

private const val VIEWPORT = 20f
private const val STROKE = 1.5f

object Icons {
    val Back = SimplifyIcon("M12.5 4L6.5 10L12.5 16", R.string.icon_back)
    val Close = SimplifyIcon("M5 5L15 15M15 5L5 15", R.string.icon_close)
    val ChevronDown = SimplifyIcon("M5.5 8L10 12.5L14.5 8", R.string.icon_expand)
    val Search = SimplifyIcon(
        "M8.5 3A5.5 5.5 0 1 0 8.5 14A5.5 5.5 0 1 0 8.5 3M12.6 12.6L16.5 16.5",
        R.string.icon_search,
    )
    val More = SimplifyIcon(
        "M11.5 4.5A1.5 1.5 0 1 1 8.5 4.5A1.5 1.5 0 1 1 11.5 4.5" +
            "M11.5 10A1.5 1.5 0 1 1 8.5 10A1.5 1.5 0 1 1 11.5 10" +
            "M11.5 15.5A1.5 1.5 0 1 1 8.5 15.5A1.5 1.5 0 1 1 11.5 15.5",
        R.string.icon_more, filled = true,
    )

    val Play = SimplifyIcon("M6.5 4.5L15.5 10L6.5 15.5Z", R.string.icon_play, filled = true)
    val Pause = SimplifyIcon("M7.5 4.5V15.5M12.5 4.5V15.5", R.string.icon_pause)
    val Next = SimplifyIcon("M5.5 5L13 10L5.5 15ZM15.5 5V15", R.string.icon_next)
    val Previous = SimplifyIcon("M14.5 5L7 10L14.5 15ZM4.5 5V15", R.string.icon_previous)

    val Shuffle = SimplifyIcon(
        "M3 6.5H6L14 13.5H17M3 13.5H6L14 6.5H17M14.5 4L17 6.5L14.5 9M14.5 11L17 13.5L14.5 16",
        R.string.icon_shuffle,
    )

    val Queue = SimplifyIcon("M3.5 5.5H16.5M3.5 10H16.5M3.5 14.5H11", R.string.icon_queue)
    val Sort = SimplifyIcon("M4 5.5H15M4 10H11.5M4 14.5H8", R.string.icon_sort)
    val Settings = SimplifyIcon(
        "M3.5 6.5H16.5M3.5 13.5H16.5M8 4.5V8.5M13 11.5V15.5",
        R.string.icon_settings,
    )

    val Track = SimplifyIcon(
        "M8 12.5V4.5L16 3V11" +
            "M8 12.5A2 2 0 1 1 4 12.5A2 2 0 1 1 8 12.5" +
            "M16 11A2 2 0 1 1 12 11A2 2 0 1 1 16 11",
        R.string.icon_track,
    )
    val Album = SimplifyIcon(
        "M10 3.5A6.5 6.5 0 1 0 10 16.5A6.5 6.5 0 1 0 10 3.5" +
            "M10 8.5A1.5 1.5 0 1 0 10 11.5A1.5 1.5 0 1 0 10 8.5",
        R.string.icon_album,
    )
    val Artist = SimplifyIcon(
        "M10 4A2.75 2.75 0 1 0 10 9.5A2.75 2.75 0 1 0 10 4" +
            "M4.5 16.5V15.5A4 4 0 0 1 8.5 11.5H11.5A4 4 0 0 1 15.5 15.5V16.5",
        R.string.icon_artist,
    )
    val Playlist = SimplifyIcon(
        "M3.5 5.5H16.5M3.5 9.5H16.5M3.5 13.5H10M13.5 12V17M11 14.5H16",
        R.string.icon_playlist,
    )

    val Heart = SimplifyIcon(
        "M10 16.4L4.3 10.9A3.7 3.7 0 0 1 10 6.2A3.7 3.7 0 0 1 15.7 10.9Z",
        R.string.icon_favorite,
    )

    val Plus = SimplifyIcon("M10 4.5V15.5M4.5 10H15.5", R.string.icon_add)
    val Check = SimplifyIcon("M4.5 10.5L8 14L15.5 5.5", R.string.icon_check)
    val Trash = SimplifyIcon(
        "M4.5 6H15.5M8 6V4.5H12V6M6 6L6.8 16.5H13.2L14 6M9 9V13.5M11 9V13.5",
        R.string.icon_delete,
    )
    val Folder = SimplifyIcon("M3 15.5V5.5H8.5L10 7.5H17V15.5Z", R.string.icon_folder)
}

@Composable
fun Icon(
    icon: SimplifyIcon,
    modifier: Modifier = Modifier,
    tint: Color = Simplify.colors.text,
    size: Dp = Sizes.icon,
    decorative: Boolean = false,
    label: String? = null,
) {
    val path: Path = remember(icon.path) { PathParser().parsePathString(icon.path).toPath() }
    val description = label ?: stringResource(icon.label)
    Canvas(
        modifier
            .size(size)
            .then(if (decorative) Modifier else Modifier.semantics { contentDescription = description })
    ) {
        val factor = this.size.minDimension / VIEWPORT
        scale(factor, factor, pivot = Offset.Zero) {
            if (icon.filled) drawPath(path, tint, style = Fill)
            else drawPath(path, tint, style = Stroke(STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
