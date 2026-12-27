package dev.shulhi.rex

import android.animation.ValueAnimator
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility

private val LocalDockMotion = staticCompositionLocalOf<SharedTransitionScope?> { null }
private val LocalDockVisibility = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

@Composable
internal fun DockMotionHost(enabled: Boolean, content: @Composable () -> Unit) {
    if (enabled) {
        SharedTransitionLayout(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalDockMotion provides this) {
                Box(Modifier.fillMaxSize()) { content() }
            }
        }
    } else content()
}

internal enum class DockPart { Title, Keyboard }

@Composable
internal fun Modifier.dockMorph(part: DockPart): Modifier {
    val scope = LocalDockMotion.current ?: return this
    val visibility = LocalDockVisibility.current ?: return this
    val spring = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.geometry.Rect>()
    return with(scope) {
        this@dockMorph.sharedBounds(
            rememberSharedContentState(part), visibility,
            boundsTransform = { _, _ -> spring },
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
        )
    }
}

/** Both control rows float above the terminal. Only Android's IME insets resize the viewport. */
@Composable
internal fun ExpressiveKeyboardTransition(typing: Boolean, content: @Composable (Boolean) -> Unit) {
    if (!ValueAnimator.areAnimatorsEnabled()) {
        content(typing)
        return
    }
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = typing,
        contentAlignment = Alignment.BottomCenter,
        label = "Workspace keyboard controls",
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()))
                .using(SizeTransform(clip = false) { _, _ -> motion.defaultSpatialSpec() })
        },
    ) { showKeys ->
        // A departing key can still be visible while the new controls accept input.
        val input = if (showKeys == typing) Modifier else Modifier
            .clearAndSetSemantics { hideFromAccessibility() }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            }
        CompositionLocalProvider(LocalDockVisibility provides this) { Box(input) { content(showKeys) } }
    }
}
