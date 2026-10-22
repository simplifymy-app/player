package app.simplifymy.player.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.navigation.NavBackStackEntry
import app.simplifymy.player.core.model.ScreenMotion
import app.simplifymy.player.ui.theme.LocalReduceMotion
import app.simplifymy.player.ui.theme.Motion
import app.simplifymy.player.ui.theme.enterTween
import app.simplifymy.player.ui.theme.exitTween

private typealias Scope = AnimatedContentTransitionScope<NavBackStackEntry>

/** The four NavHost slots, resolved once so the host just hands them over. */
@Immutable
data class ScreenTransitions(
    val enter: Scope.() -> EnterTransition,
    val exit: Scope.() -> ExitTransition,
    val popEnter: Scope.() -> EnterTransition,
    val popExit: Scope.() -> ExitTransition,
)

/** Opening a record should feel like stepping into it, so detail screens grow very slightly. */
private const val DETAIL_FROM = 0.94f
private const val DETAIL_TO = 1.04f

/**
 * Albums, artists and playlists get their own way in: the same fade, plus a small scale that
 * reverses on the way back. Under None — or reduce-motion — they cut like everything else.
 */
@Composable
fun rememberDetailTransitions(motion: ScreenMotion): ScreenTransitions {
    val plain = rememberScreenTransitions(motion)
    if (LocalReduceMotion.current || motion == ScreenMotion.None) return plain
    val appear = enterTween<Float>(Motion.SCREEN)
    val vanish = exitTween<Float>(Motion.SCREEN)
    return ScreenTransitions(
        enter = { fadeIn(appear) + scaleIn(appear, initialScale = DETAIL_FROM) },
        exit = { fadeOut(vanish) + scaleOut(vanish, targetScale = DETAIL_TO) },
        popEnter = { fadeIn(appear) + scaleIn(appear, initialScale = DETAIL_TO) },
        popExit = { fadeOut(vanish) + scaleOut(vanish, targetScale = DETAIL_FROM) },
    )
}

@Composable
fun rememberScreenTransitions(motion: ScreenMotion): ScreenTransitions {
    // Reduce-motion is the system's rule, not a preference to weigh against this one.
    val reduceMotion = LocalReduceMotion.current
    val appear = enterTween<Float>(Motion.SCREEN)
    val vanish = exitTween<Float>(Motion.SCREEN)

    return when {
        reduceMotion || motion == ScreenMotion.None -> ScreenTransitions(
            enter = { EnterTransition.None },
            exit = { ExitTransition.None },
            popEnter = { EnterTransition.None },
            popExit = { ExitTransition.None },
        )

        else -> ScreenTransitions(
            enter = { fadeIn(appear) },
            exit = { fadeOut(vanish) },
            popEnter = { fadeIn(appear) },
            popExit = { fadeOut(vanish) },
        )
    }
}

