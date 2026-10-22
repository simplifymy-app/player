package app.simplifymy.player

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.simplifymy.player.core.prefs.Settings
import app.simplifymy.player.playback.PlaybackPosition
import app.simplifymy.player.playback.PlaybackState
import app.simplifymy.player.ui.LocalLocalizedContext
import app.simplifymy.player.ui.LocalPlayback
import app.simplifymy.player.ui.LocalPosition
import app.simplifymy.player.ui.PlayerShell
import app.simplifymy.player.ui.component.LocalRowSpacing
import app.simplifymy.player.ui.theme.Simplify
import app.simplifymy.player.ui.theme.SimplifyTheme
import app.simplifymy.player.ui.theme.forScript
import app.simplifymy.player.util.AppIcon
import app.simplifymy.player.util.AppIcons
import app.simplifymy.player.util.Language
import app.simplifymy.player.util.Locales
import app.simplifymy.player.util.usesCyrillic

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val container = LocalContext.current.container
            val settings by container.settings.settings.collectAsStateWithLifecycle(Settings())
            val state by container.player.state.collectAsStateWithLifecycle(PlaybackState())
            val position = container.player.position.collectAsStateWithLifecycle(PlaybackPosition())
            val localized = rememberLocalized(settings.language)
            SimplifyTheme(
                themeMode = settings.themeMode,
                accent = settings.accent,
                customAccent = settings.customAccent?.let { Color(it) },
                contrast = settings.contrast,
                family = settings.family.forScript(
                    localized.resources.configuration.locales[0].usesCyrillic()
                ),
                textScale = settings.textScale,
                cornerRadius = settings.cornerRadius,
            ) {
                SystemBars()
                ApplyIconOnLeave(settings.appIcon)
                CompositionLocalProvider(
                    LocalPlayback provides state,
                    LocalPosition provides position,
                    LocalRowSpacing provides settings.rowSpacing,
                    LocalContext provides localized,
                    LocalLocalizedContext provides localized,
                    LocalConfiguration provides localized.resources.configuration,
                ) {
                    PlayerShell(settings, Modifier.fillMaxSize().background(Simplify.colors.background))
                }
            }
        }
    }
}

@Composable
private fun rememberLocalized(language: Language): Context {
    val context = LocalContext.current
    return remember(context, language) { Locales.wrap(context, language) }
}

/**
 * The launcher entry is swapped once the app is off screen: doing it while the task is visible
 * tears the task down, which is why the setting says it applies when you leave.
 */
@Composable
private fun ApplyIconOnLeave(icon: AppIcon) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, icon) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) AppIcons.apply(context, icon)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

/** The status and navigation icons follow the app's theme, not the platform's. */
@Composable
private fun SystemBars() {
    val light = Simplify.colors.isLight
    val view = LocalView.current
    val window = (view.context as ComponentActivity).window
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }
}
