package app.pirannaal.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.State
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Motion tokens. Routine changes are quick (150–250 ms); the one authored moment is the add button
 * opening into the new-person form (a Material container transform). Compose follows the system
 * "Remove animations" setting on its own: every animation here jumps to its end.
 */
object Motion {
    /** Material 3 emphasized: quick start, long settle. */
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    /** Standard (fast out, slow in): even enough that a shrinking card is easy to follow. */
    val Standard = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    const val ADD_OPEN = 420
    const val ADD_CLOSE = 340
    const val QUICK = 180
}

/** The SharedTransitionLayout around the navigation host, and the scope of the screen being shown. */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalNavScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

private const val ADD_KEY = "add-person"
private val AddCorner = 20.dp
private val AddSize = 40.dp

/**
 * Corner radius that follows the container's width: the add button's circle at its own size, square at
 * full screen width. Used both as the button's shape and as the overlay clip, so the two always agree.
 */
internal class MorphCorners(private val startPx: Float, private val fullPx: Float, private val radiusPx: Float) :
    Shape, SharedTransitionScope.OverlayClip {

    fun radius(width: Float): Float {
        val t = ((width - startPx) / (fullPx - startPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
        return radiusPx * (1f - t)
    }

    /** 0 at button size, 1 at full width: how far the container has opened. */
    fun progress(width: Float): Float = ((width - startPx) / (fullPx - startPx).coerceAtLeast(1f)).coerceIn(0f, 1f)

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(Rect(0f, 0f, size.width, size.height), CornerRadius(radius(size.width))))

    private val path = Path()
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        path.rewind()
        path.addRoundRect(RoundRect(bounds, CornerRadius(radius(bounds.width))))
        return path
    }
}

@Composable
private fun rememberMorphCorners(): MorphCorners {
    val density = LocalDensity.current
    val widthDp = LocalConfiguration.current.screenWidthDp
    return remember(density, widthDp) {
        with(density) { MorphCorners(AddSize.toPx(), widthDp.dp.toPx(), AddCorner.toPx()) }
    }
}

/**
 * Opening leaps out of the button and settles (emphasized). Closing is more even, so the card can be
 * followed all the way into the button instead of collapsing in the first few frames.
 */
private val AddBounds = BoundsTransform { initial, target ->
    if (target.width < initial.width) tween(Motion.ADD_CLOSE, easing = Motion.Standard)
    else tween(Motion.ADD_OPEN, easing = Motion.Emphasized)
}

/** What the add button needs to take part in the transform: its modifier, shape, and whether the form is opening from it. */
class AddContainer internal constructor(
    val modifier: Modifier,
    val shape: Shape,
    val morphing: Boolean,
    private val corners: MorphCorners?,
    private val veil: State<Float>?,
) {
    /** 0 at rest, 1 when the button has grown to full width (for fading its contour as it grows). */
    fun progress(width: Float) = corners?.progress(width) ?: 0f

    /** How opaque the button's colour is over the form: 1 at rest, 0 once the form shows through. */
    fun veil() = veil?.value ?: 1f
}

/**
 * The add button's side of the container transform. It is drawn over the form, and its colour stands
 * in for the form's fade: the form never fades itself, because a fading full-screen layer is drawn
 * offscreen on every frame. Its colour lifts off the form as it opens, and covers it fast on close.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun rememberAddButtonContainer(): AddContainer {
    val shared = LocalSharedScope.current
    val nav = LocalNavScope.current
    val corners = rememberMorphCorners()
    if (shared == null || nav == null) return AddContainer(Modifier, corners, false, null, null)
    val veil = nav.transition.animateFloat(
        transitionSpec = {
            if (EnterExitState.Visible isTransitioningTo EnterExitState.PostExit) tween(220, delayMillis = 90, easing = LinearOutSlowInEasing)
            else tween(90, easing = FastOutLinearInEasing)
        },
        label = "veil",
    ) { if (it == EnterExitState.Visible) 1f else 0f }
    with(shared) {
        val state = rememberSharedContentState(ADD_KEY)
        val m = Modifier.sharedBounds(
            state, nav,
            enter = EnterTransition.None, exit = ExitTransition.None,
            boundsTransform = AddBounds,
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            zIndexInOverlay = 1f,
            clipInOverlayDuringTransition = corners,
        )
        return AddContainer(m, corners, state.isMatchFound, corners, veil)
    }
}

/**
 * The new-person form's side: laid out once at full size and scaled with the container (no
 * re-layout per frame). It is drawn under the button, whose colour veils it (rememberAddButtonContainer).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.addFormContainer(enabled: Boolean): Modifier {
    val shared = LocalSharedScope.current
    val nav = LocalNavScope.current
    val corners = rememberMorphCorners()
    if (!enabled || shared == null || nav == null) return this
    return with(shared) {
        this@addFormContainer.sharedBounds(
            rememberSharedContentState(ADD_KEY), nav,
            enter = EnterTransition.None, exit = ExitTransition.None,
            boundsTransform = AddBounds,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop, Alignment.TopCenter),
            zIndexInOverlay = 0f,
            clipInOverlayDuringTransition = corners,
        ).graphicsLayer {
            // The form holds still inside the moving container: drawn once into a layer, then only scaled.
            compositingStrategy = if (isTransitionActive) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        }
    }
}

/**
 * Shows or hides a section by unfolding it downward from its top edge, so what follows slides to make
 * room instead of jumping. Quick, because it answers a tap.
 */
@Composable
fun Reveal(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible, modifier,
        enter = fadeIn(tween(Motion.QUICK, delayMillis = 40)) + expandVertically(tween(240, easing = Motion.Emphasized), expandFrom = Alignment.Top),
        exit = fadeOut(tween(100)) + shrinkVertically(tween(200, easing = Motion.Emphasized), shrinkTowards = Alignment.Top),
    ) { content() }
}

/** A chevron that turns to show whether its section is open, instead of swapping icons. */
@Composable
fun ExpandChevron(expanded: Boolean, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current, size: Dp = 24.dp) {
    val turn by animateFloatAsState(if (expanded) 180f else 0f, tween(220, easing = Motion.Emphasized), label = "chevron")
    Icon(Icons.Outlined.ExpandMore, null, modifier.size(size).graphicsLayer { rotationZ = turn }, tint = tint)
}
