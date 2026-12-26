package dev.shulhi.rex

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility

/** Both control rows float above the terminal. Only Android's IME insets resize the viewport. */
@Composable
internal fun ExpressiveKeyboardTransition(typing: Boolean, content: @Composable (Boolean) -> Unit) {
    if (!ValueAnimator.areAnimatorsEnabled()) {
        content(typing)
        return
    }
    val motion = MaterialTheme.motionScheme
    val pivot = TransformOrigin(.5f, 1f)
    AnimatedContent(
        targetState = typing,
        contentAlignment = Alignment.BottomCenter,
        label = "Workspace keyboard controls",
        transitionSpec = {
            val direction = if (targetState) 1 else -1
            val enter = slideInVertically(motion.defaultSpatialSpec()) { direction * it / 4 } +
                scaleIn(motion.fastSpatialSpec(), initialScale = .94f, transformOrigin = pivot) +
                fadeIn(motion.fastEffectsSpec())
            val exit = slideOutVertically(motion.fastSpatialSpec()) { -direction * it / 4 } +
                scaleOut(motion.fastSpatialSpec(), targetScale = .94f, transformOrigin = pivot) +
                fadeOut(motion.fastEffectsSpec())
            (enter togetherWith exit).using(null)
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
        Box(input) { content(showKeys) }
    }
}
