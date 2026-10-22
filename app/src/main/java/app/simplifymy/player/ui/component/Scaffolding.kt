package app.simplifymy.player.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.simplifymy.player.R
import app.simplifymy.player.ui.Localized
import app.simplifymy.player.ui.theme.Motion
import app.simplifymy.player.ui.theme.Radius
import app.simplifymy.player.ui.theme.RoleText
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.Sizes
import app.simplifymy.player.ui.theme.Space
import app.simplifymy.player.ui.theme.States
import app.simplifymy.player.ui.theme.enterTween
import app.simplifymy.player.ui.theme.exitTween

/** Top level: display title flush left, then icon actions. No chips, no density controls. */
@Composable
fun TopLevelBar(title: String, modifier: Modifier = Modifier, actions: BarActions = {}) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = Space.screen, end = Space.toolbarInset, top = Space.section, bottom = Space.base),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoleText(title, Simplify.type.display, modifier = Modifier.weight(1f), maxLines = 1)
        actions()
    }
}

/** Detail level: back chevron, title with a mono meta sub-line, then actions. */
@Composable
fun DetailBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    meta: String? = null,
    actions: BarActions = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.toolbarInset, vertical = Space.base),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(Icons.Back, onBack)
        Column(Modifier.weight(1f).padding(start = Space.gutter)) {
            RoleText(title, Simplify.type.headline, maxLines = 1)
            meta?.let { RoleText(it, Simplify.type.meta, color = Simplify.colors.textMuted, maxLines = 1) }
        }
        actions()
    }
}

typealias BarActions = @Composable () -> Unit

/** The bar that carries the transport; one hairline above it, nothing else. */
@Composable
fun BottomBar(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().background(Simplify.colors.background),
        content = { Hairline(); content() },
    )
}

/** The row inside a bottom bar, at the bar's own inset. */
@Composable
fun BarRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screen, vertical = Space.base + Space.gutter),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** The action group when it sits at the foot of a screen rather than in the toolbar. */
@Composable
fun BottomActions(content: @Composable RowScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Simplify.colors.background)) {
        Hairline()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Space.toolbarInset),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** The accent circle that carries play and pause — the only filled control on a screen. */
@Composable
fun TransportButton(
    playing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.playerButton,
) {
    val icon = if (playing) Icons.Pause else Icons.Play
    val description = stringResource(icon.label)
    Box(
        modifier
            .size(size)
            .semantics { contentDescription = description }
            .pressable(onClick, shape = Radius.pill, base = Simplify.colors.accent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, tint = Simplify.colors.onAccent, size = size * 3 / 8, decorative = true)
    }
}


/** Sheets enter from the edge they belong to and leave the same way. */
@Composable
fun BottomSheet(visible: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    if (!visible) return
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Localized {
        // A sheet enters from the edge it belongs to, so it sits on that edge, full width.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(Radius.sheet)
                .background(Simplify.colors.surfaceAlt)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = Space.screen),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .padding(vertical = Space.base + Space.gutter)
                    .width(36.dp)
                    .heightIn(min = 4.dp)
                    .clip(Radius.pill)
                    .background(Simplify.colors.hairline)
            )
            content()
        }
        }
      }
    }
}

@Composable
fun SimplifyDialog(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (!visible) return
    Dialog(onDismissRequest = onDismiss) {
      Localized {
        Column(
            Modifier
                .clip(Radius.card)
                .background(Simplify.colors.surfaceAlt)
                .padding(Space.screen),
            verticalArrangement = Arrangement.spacedBy(Space.rowGap),
        ) {
            RoleText(title, Simplify.type.title)
            content()
        }
      }
    }
}

@Composable
fun Snackbar(message: String?, modifier: Modifier = Modifier) {
    // Hold the last message so the text does not vanish before the panel finishes fading.
    var shown by remember { mutableStateOf("") }
    if (message != null) shown = message
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(enterTween(Motion.CHROME)),
        exit = fadeOut(exitTween(Motion.CHROME)),
        modifier = modifier,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(Space.screen)
                .clip(Radius.control)
                .background(Simplify.colors.surfaceAlt)
                .padding(horizontal = Space.rowGap, vertical = Space.base + Space.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoleText(shown, Simplify.type.body)
        }
    }
}

/** Deleting a file is not undoable, so it is always asked for first. */
@Composable
fun ConfirmDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    SimplifyDialog(visible, title, onDismiss) {
        RoleText(message, Simplify.type.body, color = Simplify.colors.textMuted)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.base)) {
            SimplifyButton(
                stringResource(R.string.action_cancel), onDismiss, Modifier.weight(1f), ButtonKind.Ghost,
            )
            SimplifyButton(
                confirm, { onConfirm(); onDismiss() }, Modifier.weight(1f), ButtonKind.Danger,
            )
        }
    }
}

/** A one-field dialog: new project, rename project. */
@Composable
fun TextFieldDialog(
    visible: Boolean,
    title: String,
    hint: String,
    confirm: String,
    initial: String = "",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember(visible) { mutableStateOf(initial) }
    SimplifyDialog(visible, title, onDismiss) {
        Box(Modifier.fillMaxWidth().padding(vertical = Space.base)) {
            if (value.isEmpty()) {
                RoleText(hint, Simplify.type.body, color = Simplify.colors.textFaint)
            }
            BasicTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                textStyle = Simplify.type.body.copy(color = Simplify.colors.text),
                cursorBrush = SolidColor(Simplify.colors.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.base)) {
            SimplifyButton(
                stringResource(R.string.action_cancel), onDismiss, Modifier.weight(1f), ButtonKind.Ghost,
            )
            SimplifyButton(
                confirm, { onConfirm(value); onDismiss() }, Modifier.weight(1f), ButtonKind.Primary,
                enabled = value.isNotBlank(),
            )
        }
    }
}
