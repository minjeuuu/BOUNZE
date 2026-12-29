package com.example.orng.ui.studio

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/**
 * Signature Tactile & Interactive Transition Choreography for BOUNZE!:
 * Gives each major navigation destination (Library, Hub, Equalizer, Search, Explore)
 * its own distinct spatial entry/exit motion instead of one repetitive slide.
 */
object BounzeChoreographedTransitions {

    fun tabTransition(initialTab: Int, targetTab: Int): ContentTransform {
        val dir = if (targetTab > initialTab) 1 else -1
        return when (targetTab) {
            // 0 = Library: tactile shelf-zoom + crisp directional slide
            0 -> (slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f)
            ) { dir * (it / 5) } + scaleIn(
                initialScale = 0.965f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 380f)
            ) + fadeIn(tween(210))) togetherWith (slideOutHorizontally(tween(180)) { -dir * (it / 6) } + scaleOut(
                targetScale = 0.98f,
                animationSpec = tween(180)
            ) + fadeOut(tween(150)))

            // 1 = Hub: editorial depth parallax reveal from bottom-side
            1 -> (slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.76f, stiffness = 340f)
            ) { dir * (it / 4) } + slideInVertically(
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f)
            ) { it / 28 } + fadeIn(tween(230))) togetherWith (slideOutHorizontally(tween(170)) { -dir * (it / 5) } + fadeOut(tween(140)))

            // 2 = Equalizer & Audio Processors: mechanical console rise-in from below
            2 -> (slideInVertically(
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 350f)
            ) { it / 14 } + scaleIn(
                initialScale = 0.95f,
                animationSpec = spring(dampingRatio = 0.76f, stiffness = 380f)
            ) + fadeIn(tween(220))) togetherWith (slideOutVertically(tween(170)) { -it / 22 } + fadeOut(tween(140)))

            // 3 = Search: crisp spotlight scale-focus pop
            3 -> (scaleIn(
                initialScale = 0.93f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
            ) + fadeIn(tween(190))) togetherWith (scaleOut(
                targetScale = 1.03f,
                animationSpec = tween(160)
            ) + fadeOut(tween(130)))

            // 4 = Explore Studio Hub: playful bouncy slide + slight spring overshoot
            else -> (slideInHorizontally(
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 330f)
            ) { dir * (it / 3) } + scaleIn(
                initialScale = 0.96f,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = 360f)
            ) + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(180)) { -dir * (it / 5) } + fadeOut(tween(140)))
        }
    }

    fun modalSheetEnter() = slideInVertically(
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 340f)
    ) { it / 8 } + scaleIn(
        initialScale = 0.96f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f)
    ) + fadeIn(tween(220, easing = FastOutSlowInEasing))

    fun modalSheetExit() = slideOutVertically(
        animationSpec = tween(190, easing = FastOutSlowInEasing)
    ) { it / 10 } + scaleOut(
        targetScale = 0.97f,
        animationSpec = tween(180)
    ) + fadeOut(tween(150))
}

/**
 * Staggered spring-lift entrance modifier for cards, album shelves, and studio panels.
 */
fun Modifier.bounzeStaggeredEntrance(
    index: Int,
    stepDelayMs: Long = 32L
): Modifier = composed {
    var revealed by remember(index) { mutableStateOf(false) }
    LaunchedEffect(index) {
        delay((index.coerceIn(0, 12) * stepDelayMs))
        revealed = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "bounze_stagger_a_$index"
    )
    val liftY by animateFloatAsState(
        targetValue = if (revealed) 0f else 22f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "bounze_stagger_y_$index"
    )
    val scale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.965f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f),
        label = "bounze_stagger_s_$index"
    )
    this.graphicsLayer {
        this.alpha = alpha
        translationY = liftY
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin(0.5f, 0.25f)
    }
}
