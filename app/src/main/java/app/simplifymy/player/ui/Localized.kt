package app.simplifymy.player.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/** The context whose resources speak the chosen language, carried across window boundaries. */
val LocalLocalizedContext = staticCompositionLocalOf<Context?> { null }

/**
 * A dialog, sheet or popup composes into its own window, and that window re-provides LocalContext
 * with the platform locale. Every one of them wraps its content in this to get the language back.
 */
@Composable
fun Localized(content: @Composable () -> Unit) {
    val localized = LocalLocalizedContext.current
    if (localized == null) {
        content()
    } else {
        CompositionLocalProvider(
            LocalContext provides localized,
            LocalConfiguration provides localized.resources.configuration,
            content = content,
        )
    }
}
