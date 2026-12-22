package app.pirannaal.ui

import android.content.Context
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withStateAtLeast
import app.pirannaal.ui.theme.LocalWorld
import app.pirannaal.ui.theme.lerpColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Whether the Calendar tab is what is on screen (home on top, the tab chosen and at rest). */
val LocalCalendarShown = staticCompositionLocalOf<() -> Boolean> { { false } }

/**
 * On someone's day, a small burst of confetti out of their lit tile: once that day, the first time the tile is
 * in view (at least half of it) with the app open and the Calendar tab at rest. Kept across launches, so opening
 * the app again later that day is quiet. Never plays when the phone's animations are turned off.
 */
@Composable
fun DayConfetti(day: LocalDate, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val shown = LocalCalendarShown.current
    var visible by remember { mutableFloatStateOf(0f) }
    var playing by remember { mutableStateOf(false) }
    LaunchedEffect(day) {
        if (playedOn(ctx, day) || animationsOff(ctx)) return@LaunchedEffect
        while (true) {
            owner.lifecycle.withStateAtLeast(Lifecycle.State.RESUMED) { }
            snapshotFlow { shown() && visible >= 0.5f }.first { it }
            // Once the screen has come to rest, so the burst is seen and not lost in a slide.
            delay(450)
            if (shown() && visible >= 0.5f && owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) break
        }
        markPlayed(ctx, day)
        playing = true
    }
    val w = LocalWorld.current
    // Paper in the colourway, gold and white (on white, a deeper gold and the plate itself).
    val colors = remember(w) {
        if (w.dark) listOf(Color.White, Color(0xFFFFD27A), w.accent, lerpColor(w.plate, Color.White, 0.2f))
        else listOf(w.plate, Color(0xFFE5A21F), lerpColor(w.plate, Color.White, 0.45f), Color(0xFFFFC94D))
    }
    val m = modifier.onGloballyPositioned { c ->
        val h = c.size.height
        visible = if (h > 0) c.boundsInWindow().height / h else 0f
    }
    if (playing) ConfettiBurst(colors, m) { playing = false } else androidx.compose.foundation.layout.Box(m)
}

private const val PREFS = "moments"
private const val KEY = "confettiOn"

private fun playedOn(ctx: Context, day: LocalDate) =
    ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) == day.toString()

private fun markPlayed(ctx: Context, day: LocalDate) =
    ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, day.toString()).apply()

private fun animationsOff(ctx: Context) =
    AndroidSettings.Global.getFloat(ctx.contentResolver, AndroidSettings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

private const val DURATION = 2.6f

/**
 * One piece of paper. It is thrown up and outward from the tile, slowed by the air (so it floats rather than
 * drops), falls at a paper's pace, sways, spins and flips, and fades out at the end. Its path is worked out
 * from the time alone, so every frame is only a draw.
 */
private class Piece(r: Random, val color: Int) {
    val x0 = 0.08f + r.nextFloat() * 0.84f            // across the tile
    val y0 = 0.18f + r.nextFloat() * 0.22f            // from the tile's upper part, around the count
    val vx = (x0 - 0.5f) * 520f + (r.nextFloat() - 0.5f) * 260f   // dp/s, outward from the middle
    val vy = -(480f + r.nextFloat() * 520f)           // dp/s, up
    val sway = 4f + r.nextFloat() * 10f               // dp
    val swayRate = 4f + r.nextFloat() * 5f            // rad/s
    val phase = r.nextFloat() * 6.28f
    val rot0 = r.nextFloat() * 360f
    val spin = (r.nextFloat() - 0.5f) * 900f          // deg/s
    val flipRate = 5f + r.nextFloat() * 8f            // rad/s
    val round = r.nextFloat() < 0.35f
    val delay = r.nextFloat() * 0.08f                 // a ragged burst, not one ring
}

private const val DRAG = 3.6f                         // 1/s
private const val GRAVITY = 820f                      // dp/s²

@Composable
private fun ConfettiBurst(colors: List<Color>, modifier: Modifier, onDone: () -> Unit) {
    val pieces = remember { val r = Random(System.nanoTime()); List(46) { Piece(r, it % colors.size) } }
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        do {
            t = (withFrameNanos { it } - start) / 1e9f
        } while (t < DURATION)
        onDone()
    }
    Canvas(modifier) {
        val time = t
        for (p in pieces) drawPiece(p, time - p.delay, colors[p.color])
    }
}

private fun DrawScope.drawPiece(p: Piece, t: Float, color: Color) {
    if (t <= 0f) return
    val dp = density
    // Linear air drag: dv/dt = g − k·v, so the speed eases from the throw towards a paper's falling pace
    // (g / k), and the distance travelled is v_end·t + (v0 − v_end)·(1 − e^(−k·t)) / k.
    val e = (1f - exp(-DRAG * t)) / DRAG
    val fall = GRAVITY / DRAG
    val x = p.x0 * size.width + (p.vx * e + p.sway * sin(p.swayRate * t + p.phase)) * dp
    val y = p.y0 * size.height + (fall * t + (p.vy - fall) * e) * dp
    val alpha = when {
        t < 0.06f -> t / 0.06f
        t > DURATION * 0.62f -> ((DURATION - t) / (DURATION * 0.38f)).coerceIn(0f, 1f)
        else -> 1f
    }
    if (alpha <= 0f) return
    val c = Offset(x, y)
    val flip = cos(p.flipRate * t + p.phase)
    rotate(p.rot0 + p.spin * t, c) {
        scale(scaleX = flip, scaleY = 1f, pivot = c) {
            if (p.round) drawCircle(color, 2.8f * dp, c, alpha = alpha)
            else drawRoundRect(color, Offset(x - 2.2f * dp, y - 5f * dp), Size(4.4f * dp, 10f * dp), CornerRadius(1.2f * dp), alpha = alpha)
        }
    }
}
