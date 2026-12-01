package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import com.etologic.mahjongtournamentsuite.presentation.components.keyboardInUse
import com.etologic.mahjongtournamentsuite.presentation.platform.GongSound
import com.etologic.mahjongtournamentsuite.presentation.platform.hideSystemPointer
import com.etologic.mahjongtournamentsuite.presentation.theme.GongPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * The big gong that starts a round (Ernesto, 2026-12-01). While the round waits for its start the gong hangs over the
 * time, which stays dim and small behind it. With a mouse the pointer is the mallet; a finger taps the gong; Enter or
 * Space strikes it from the keyboard. The mallet swings, the gong rings and sways, the round starts at the moment of
 * the strike, and then the gong shrinks away while the time grows into its place.
 *
 * A Timer that only shows the round (a projection run by its Timer control) plays the same strike when the control
 * starts the round, so the room sees and hears it there.
 */
@Stable
internal class GongStageState(waiting: Boolean, private val scope: CoroutineScope) {
    /** 0: the gong hangs and the time waits behind it. 1: the gong is gone and the time fills its place. */
    val reveal = Animatable(if (waiting) 0f else 1f)

    /** Seconds since the strike, to sway and ring the gong. Negative before any strike. */
    val sinceStrike = Animatable(-1f)

    /** The turn of the mallet around the hand, in degrees: 0 at the strike, more when it is drawn back. */
    val malletAngle = Animatable(0f)

    /** The size of the mallet: bigger when it is drawn back toward the room. */
    val malletScale = Animatable(1f)
    val malletAlpha = Animatable(1f)

    /** Where the mallet strikes, as a fraction of the gong's size from its center, or null while nobody strikes. */
    var hit by mutableStateOf<Offset?>(null)
        private set

    /** Where the mouse is over the gong, in pixels of the stage, or null. A finger has no such place. */
    var pointer by mutableStateOf<Offset?>(null)

    /** The side the gong swings to: away from the side that the mallet hit. */
    var swingSign by mutableStateOf(1f)
        private set

    var striking by mutableStateOf(false)
        private set

    private var job: Job? = null

    /** The gong shows while it waits for its strike or while it rings. */
    val visible: Boolean get() = reveal.value < 1f || striking

    /** The round waits for its gong again (a reset, or another round): the gong comes back. */
    fun comeBack(reduceMotion: Boolean) {
        if (striking) return
        scope.launch {
            sinceStrike.snapTo(-1f)
            reveal.animateTo(0f, tween(if (reduceMotion) 150 else 450, easing = FastOutSlowInEasing))
        }
    }

    /** The round started without a strike here (from the Timer control, or long ago): the time takes its place. */
    fun step(reduceMotion: Boolean) {
        if (striking) return
        scope.launch { reveal.animateTo(1f, tween(if (reduceMotion) 150 else 600, easing = FastOutSlowInEasing)) }
    }

    /**
     * Strikes the gong at [at] (a fraction of the gong's size from its center). [start] starts the round at the moment
     * of the strike; once it returns, [stillWaiting] tells whether the round really started, or the server refused it
     * and the gong stays.
     */
    fun strike(at: Offset, reduceMotion: Boolean, start: (suspend () -> Unit)?, stillWaiting: () -> Boolean) {
        if (striking) return
        striking = true
        hit = at
        swingSign = if (at.x <= 0f) 1f else -1f
        job = scope.launch {
            try {
                malletAngle.snapTo(0f)
                malletScale.snapTo(1f)
                malletAlpha.snapTo(1f)
                if (!reduceMotion) {
                    // The mallet is drawn back toward the room, then swings into the gong.
                    launch { malletScale.animateTo(1.18f, tween(WIND_UP_MS, easing = FastOutSlowInEasing)) }
                    malletAngle.animateTo(MALLET_WIND_UP_DEGREES, tween(WIND_UP_MS, easing = FastOutSlowInEasing))
                    launch { malletScale.animateTo(1f, tween(SWING_MS, easing = SWING_EASING)) }
                    malletAngle.animateTo(0f, tween(SWING_MS, easing = SWING_EASING))
                }
                launch { GongSound.play() }
                val started = async { start?.invoke() }
                if (!reduceMotion) {
                    launch {
                        sinceStrike.snapTo(0f)
                        sinceStrike.animateTo(RING_SECONDS, tween((RING_SECONDS * 1000).toInt(), easing = LinearEasing))
                    }
                    // The mallet bounces back off the gong and fades.
                    launch { malletAngle.animateTo(MALLET_RECOIL_DEGREES, tween(RECOIL_MS, easing = FastOutSlowInEasing)) }
                    launch { malletScale.animateTo(1.06f, tween(RECOIL_MS, easing = FastOutSlowInEasing)) }
                    launch { malletAlpha.animateTo(0f, tween(RECOIL_MS, delayMillis = 120)) }
                    // The room hears and sees the gong ring for a moment before the time takes its place.
                    snapshotFlow { sinceStrike.value }.first { it >= HOLD_SECONDS }
                }
                started.await()
                if (stillWaiting()) {
                    // The round did not start (the server refused it): the gong waits for another strike.
                    malletAlpha.snapTo(1f)
                    return@launch
                }
                hit = null
                reveal.animateTo(1f, tween(if (reduceMotion) 200 else REVEAL_MS, easing = FastOutSlowInEasing))
            } finally {
                hit = null
                striking = false
            }
        }
    }

    companion object {
        const val WIND_UP_MS = 240
        const val SWING_MS = 120
        const val RECOIL_MS = 420
        const val REVEAL_MS = 800
        const val RING_SECONDS = 3.2f
        const val HOLD_SECONDS = 1.0f
        const val MALLET_WIND_UP_DEGREES = 38f
        const val MALLET_RECOIL_DEGREES = 14f
        private val SWING_EASING = CubicBezierEasing(0.55f, 0f, 1f, 0.6f)
    }
}

/** The state of the gong of one round. A new round starts with its own. */
@Composable
internal fun rememberGongStageState(key: Any, waiting: Boolean): GongStageState {
    val scope = rememberCoroutineScope()
    return remember(key) { GongStageState(waiting, scope) }
}

/**
 * Keeps the gong in step with the round: it comes back while the round waits, and when the round starts without a
 * strike here the gong rings anyway ([ringWhenStarted], a start just now) or simply makes way (a start long ago).
 */
@Composable
internal fun GongStageSync(
    gong: GongStageState,
    waiting: Boolean,
    reduceMotion: Boolean,
    ringWhenStarted: () -> Boolean,
) {
    val ring by rememberUpdatedState(ringWhenStarted)
    LaunchedEffect(gong, waiting) {
        if (waiting) {
            gong.comeBack(reduceMotion)
            GongSound.prepare()
        } else if (!gong.striking && gong.reveal.value < 1f) {
            if (ring()) {
                gong.strike(REMOTE_HIT, reduceMotion, start = null, stillWaiting = { false })
            } else {
                gong.step(reduceMotion)
            }
        }
    }
}

/** Where the control's strike lands: a little left of the boss, so the gong swings to the right. */
private val REMOTE_HIT = Offset(-0.1f, 0.06f)

/** The gong and its mallet, over the whole stage. The time is drawn under it by the Timer. */
@Composable
internal fun GongStage(
    gong: GongStageState,
    /** True while a strike can start the round here. A projection of a finished tournament only shows. */
    enabled: Boolean,
    reduceMotion: Boolean,
    contentDescription: String,
    focusRequester: FocusRequester,
    /** The whole Timer, which darkens around the gong. */
    shadeArea: GongShadeArea,
    onStrike: suspend () -> Unit,
    stillWaiting: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    if (!gong.visible) return
    val strikeAction by rememberUpdatedState(onStrike)
    val waitingNow by rememberUpdatedState(stillWaiting)
    var size by remember { mutableStateOf(IntSize.Zero) }
    var focused by remember { mutableStateOf(false) }
    val keyboard = keyboardInUse()
    val ringColor = MaterialTheme.colorScheme.tertiary
    val scrim = MaterialTheme.colorScheme.scrim
    val stage = remember { GongShadeArea() }
    val canStrikeHere by rememberUpdatedState(enabled)

    // Read when the strike comes, not when the gong was composed: the gong may still be coming in then.
    fun strikeAt(fraction: Offset) {
        if (!canStrikeHere || gong.striking || gong.reveal.value > 0.05f) return
        gong.strike(fraction, reduceMotion, start = { strikeAction() }, stillWaiting = { waitingNow() })
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .onPlaced { stage.root = it }
            .hideSystemPointer(enabled && gong.reveal.value < 1f)
            .pointerInput(gong, enabled) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        val mouse = change.type == PointerType.Mouse
                        when (event.type) {
                            PointerEventType.Enter, PointerEventType.Move -> if (mouse && enabled) gong.pointer = change.position
                            PointerEventType.Exit -> gong.pointer = null
                            PointerEventType.Press -> {
                                if (mouse && enabled) gong.pointer = change.position
                                val geometry = GongGeometry.of(Size(size.width.toFloat(), size.height.toFloat()))
                                val fraction = geometry.fractionOf(change.position)
                                if (enabled && fraction.getDistance() <= 1.05f) {
                                    change.consume()
                                    strikeAt(fraction)
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
            .then(
                if (enabled) {
                    Modifier
                        .semantics {
                            role = Role.Button
                            this.contentDescription = contentDescription
                            onClick {
                                strikeAt(Offset(-0.12f, 0.05f))
                                true
                            }
                        }
                        .focusRequester(focusRequester)
                        .onFocusChanged { focused = it.isFocused }
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && (event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.Spacebar)) {
                                strikeAt(Offset(-0.12f, 0.05f))
                                true
                            } else {
                                false
                            }
                        }
                        .focusable()
                } else {
                    Modifier
                },
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val geometry = GongGeometry.of(this.size)
            val reveal = gong.reveal.value
            val t = gong.sinceStrike.value
            val alpha = (1f - reveal).coerceIn(0f, 1f)
            drawShade(shadeArea, stage, scrim, alpha)
            // With no room left (a huge font on a small phone) there is no gong to draw: a gong of size 0 draws garbage.
            if (geometry.s < 1f) return@Canvas
            val gongScale = if (reduceMotion) 1f else 1f - 0.45f * reveal
            withTransform({
                scale(gongScale, gongScale, pivot = geometry.discCenter)
                translate(top = if (reduceMotion) 0f else -geometry.s * 0.08f * reveal)
            }) {
                drawGong(geometry, t = if (reduceMotion) -1f else t, swingSign = gong.swingSign, hit = gong.hit, alpha = alpha)
                if (focused && keyboard && enabled && gong.hit == null) {
                    drawCircle(ringColor, radius = geometry.r * 1.06f, center = geometry.discCenter, style = Stroke(width = geometry.s * 0.008f), alpha = alpha)
                }
            }
            // The mallet: at the strike while it swings, else under the mouse.
            val hit = gong.hit
            val head = when {
                hit != null && !reduceMotion -> geometry.pointOf(hit)
                hit == null && enabled && gong.pointer != null && reveal < 1f -> gong.pointer
                else -> null
            }
            if (head != null) {
                drawMallet(
                    head = head,
                    s = geometry.s,
                    angle = gong.malletAngle.value,
                    scale = gong.malletScale.value,
                    alpha = (if (hit != null) gong.malletAlpha.value else alpha).coerceIn(0f, 1f),
                )
            }
        }
    }
}

/** The layout of the Timer that darkens behind the gong, as the gong's stage finds it at draw time. */
internal class GongShadeArea {
    var root: LayoutCoordinates? = null
}

/**
 * Darkens the whole Timer behind the gong, as behind the alerts of the Timer: a dim scrim with a soft light in the
 * middle, light at the center and dark at the edges (Ernesto, 2026-12-01). [amount] fades it with the gong.
 */
private fun DrawScope.drawShade(area: GongShadeArea, stage: GongShadeArea, scrim: Color, amount: Float) {
    if (amount <= 0f) return
    val root = area.root?.takeIf { it.isAttached } ?: return
    val self = stage.root?.takeIf { it.isAttached } ?: return
    val topLeft = self.localPositionOf(root, Offset.Zero)
    val whole = Size(root.size.width.toFloat(), root.size.height.toFloat())
    drawRect(scrim, topLeft = topLeft, size = whole, alpha = GONG_SCRIM_ALPHA * amount)
    drawRect(
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = GONG_SPOTLIGHT_ALPHA * amount), Color.Transparent),
            center = topLeft + Offset(whole.width / 2f, whole.height / 2f),
            radius = whole.maxDimension * 0.45f,
        ),
        topLeft = topLeft,
        size = whole,
    )
}

/** The same darkness as behind the alerts of the Timer. */
private const val GONG_SCRIM_ALPHA = 0.5f
private const val GONG_SPOTLIGHT_ALPHA = 0.16f

/** Darkens what is drawn here (a logo of the Timer) with the shade of the gong, [shade] from 0 to 1. */
@Composable
internal fun Modifier.shadedBy(shade: MutableFloatState): Modifier {
    val scrim = MaterialTheme.colorScheme.scrim
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val amount = shade.floatValue
            if (amount > 0f) drawRect(scrim, alpha = GONG_SCRIM_ALPHA * amount, blendMode = BlendMode.SrcAtop)
        }
}

/** Where the parts of the gong go on a stage: [s] is the side of the square that holds the frame. */
internal class GongGeometry(val origin: Offset, val s: Float) {
    val discCenter: Offset get() = p(0.5f, 0.52f)
    val r: Float get() = s * 0.30f
    val pivot: Offset get() = p(0.5f, 0.15f)

    fun p(x: Float, y: Float) = Offset(origin.x + x * s, origin.y + y * s)

    /** A point of the stage as a fraction of the radius of the disc from its center. */
    fun fractionOf(point: Offset) = Offset((point.x - discCenter.x) / r, (point.y - discCenter.y) / r)

    fun pointOf(fraction: Offset) = Offset(discCenter.x + fraction.x * r, discCenter.y + fraction.y * r)

    companion object {
        fun of(size: Size): GongGeometry {
            val s = min(size.width, size.height) * 0.98f
            return GongGeometry(Offset((size.width - s) / 2f, (size.height - s) / 2f), s)
        }
    }
}

private fun DrawScope.drawGong(g: GongGeometry, t: Float, swingSign: Float, hit: Offset?, alpha: Float) {
    if (alpha <= 0f) return
    val s = g.s
    val ringing = t >= 0f
    // Sound waves leave the gong after the strike.
    if (ringing) {
        for (i in 0 until 3) {
            val p = ((t - i * 0.28f) / 1.5f)
            if (p in 0f..1f) {
                drawCircle(
                    color = GongPalette.Brass,
                    radius = g.r * (1.05f + 0.9f * p),
                    center = g.discCenter,
                    style = Stroke(width = s * 0.014f * (1f - p)),
                    alpha = alpha * 0.55f * (1f - p),
                )
            }
        }
    }

    // The stand: two posts on their feet, a bar low between them and a beam with upturned ends.
    fun post(x: Float) {
        drawRect(
            brush = Brush.horizontalGradient(listOf(GongPalette.WoodLight, GongPalette.WoodMid, GongPalette.WoodDark), startX = g.p(x, 0f).x, endX = g.p(x + 0.055f, 0f).x),
            topLeft = g.p(x, 0.12f),
            size = Size(0.055f * s, 0.83f * s),
            alpha = alpha,
        )
    }
    post(0.10f)
    post(0.845f)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(GongPalette.WoodLight, GongPalette.WoodDark), startY = g.p(0f, 0.885f).y, endY = g.p(0f, 0.915f).y),
        topLeft = g.p(0.15f, 0.885f),
        size = Size(0.70f * s, 0.03f * s),
        cornerRadius = CornerRadius(s * 0.008f),
        alpha = alpha,
    )
    for (x in floatArrayOf(0.045f, 0.775f)) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(GongPalette.WoodMid, GongPalette.WoodDark), startY = g.p(0f, 0.94f).y, endY = g.p(0f, 0.99f).y),
            topLeft = g.p(x, 0.94f),
            size = Size(0.18f * s, 0.05f * s),
            cornerRadius = CornerRadius(s * 0.015f),
            alpha = alpha,
        )
    }
    drawRect(
        brush = Brush.verticalGradient(listOf(GongPalette.WoodLight, GongPalette.WoodDark), startY = g.p(0f, 0.105f).y, endY = g.p(0f, 0.15f).y),
        topLeft = g.p(0.07f, 0.105f),
        size = Size(0.86f * s, 0.045f * s),
        alpha = alpha,
    )
    val cap = Path().apply {
        moveTo(g.p(0.005f, 0.025f))
        quadraticTo(g.p(0.07f, 0.082f), g.p(0.17f, 0.082f))
        lineTo(g.p(0.83f, 0.082f))
        quadraticTo(g.p(0.93f, 0.082f), g.p(0.995f, 0.025f))
        lineTo(g.p(0.99f, 0.06f))
        quadraticTo(g.p(0.93f, 0.112f), g.p(0.83f, 0.112f))
        lineTo(g.p(0.17f, 0.112f))
        quadraticTo(g.p(0.07f, 0.112f), g.p(0.01f, 0.06f))
        close()
    }
    drawPath(cap, Brush.verticalGradient(listOf(GongPalette.Lacquer, GongPalette.LacquerShadow), startY = g.p(0f, 0.03f).y, endY = g.p(0f, 0.112f).y), alpha = alpha)
    for (x in floatArrayOf(0.1275f, 0.8725f)) {
        drawCircle(GongPalette.Brass, radius = s * 0.016f, center = g.p(x, 0.13f), alpha = alpha)
    }

    // The gong sways from its cords like a pendulum, and shivers as it rings.
    val sway = if (ringing) swingSign * 6.5f * exp(-t / 1.1f) * sin(2f * PI.toFloat() * 0.8f * t) else 0f
    val shiver = if (ringing) 1f + 0.03f * exp(-t / 0.28f) * sin(2f * PI.toFloat() * 12f * t) else 1f
    val jitter = if (ringing) s * 0.007f * exp(-t / 0.22f) * sin(2f * PI.toFloat() * 21f * t) else 0f
    rotate(sway, pivot = g.pivot) {
        // The cords, from the beam to the rim.
        for ((from, angle) in listOf(0.40f to -116f, 0.60f to -64f)) {
            val rad = angle * PI.toFloat() / 180f
            val rim = Offset(g.discCenter.x + g.r * 0.96f * cos(rad), g.discCenter.y + g.r * 0.96f * sin(rad))
            drawLine(GongPalette.Cord, g.p(from, 0.15f), rim, strokeWidth = s * 0.009f, cap = StrokeCap.Round, alpha = alpha)
        }
        translate(left = jitter) {
            scale(shiver, shiver, pivot = g.discCenter) {
                drawDisc(g, t, hit, alpha)
            }
        }
    }
}

private fun DrawScope.drawDisc(g: GongGeometry, t: Float, hit: Offset?, alpha: Float) {
    val c = g.discCenter
    val r = g.r
    val s = g.s
    drawCircle(Color.Black, radius = r, center = c + Offset(s * 0.012f, s * 0.02f), alpha = alpha * 0.22f)
    drawCircle(
        brush = Brush.radialGradient(
            0f to GongPalette.BronzeLight,
            0.35f to GongPalette.BronzeMid,
            0.78f to GongPalette.BronzeDeep,
            1f to GongPalette.BronzeEdge,
            center = c + Offset(-r * 0.22f, -r * 0.25f),
            radius = r * 1.25f,
        ),
        radius = r,
        center = c,
        alpha = alpha,
    )
    // The hammered rings of the bronze.
    for (k in 1..6) {
        drawCircle(GongPalette.BronzeEdge, radius = r * (0.2f + 0.105f * k), center = c, style = Stroke(width = s * 0.0025f), alpha = alpha * 0.16f)
    }
    drawCircle(GongPalette.BronzeEdge, radius = r * 0.975f, center = c, style = Stroke(width = s * 0.03f), alpha = alpha * 0.9f)
    drawCircle(GongPalette.BronzeLight, radius = r * 0.92f, center = c, style = Stroke(width = s * 0.006f), alpha = alpha * 0.45f)
    // The boss in the middle, raised.
    drawCircle(
        brush = Brush.radialGradient(listOf(GongPalette.BossLight, GongPalette.BronzeMid, GongPalette.BossShadow), center = c + Offset(-r * 0.05f, -r * 0.06f), radius = r * 0.3f),
        radius = r * 0.27f,
        center = c,
        alpha = alpha,
    )
    drawCircle(GongPalette.BronzeEdge, radius = r * 0.27f, center = c, style = Stroke(width = s * 0.005f), alpha = alpha * 0.6f)
    // The shine of the light on the bronze.
    drawArc(
        color = Color.White,
        startAngle = 200f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = c - Offset(r * 0.78f, r * 0.78f),
        size = Size(r * 1.56f, r * 1.56f),
        style = Stroke(width = s * 0.018f, cap = StrokeCap.Round),
        alpha = alpha * 0.35f,
    )
    if (t < 0f) return
    // The bronze flashes and glints while it rings, and waves run out from where the mallet hit.
    val disc = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    clipPath(disc) {
        val glint = exp(-t / 0.6f) * (0.5f + 0.5f * sin(2f * PI.toFloat() * 5f * t))
        drawCircle(Color.White, radius = r, center = c, alpha = alpha * 0.22f * glint)
        val origin = hit?.let { Offset(c.x + it.x * r, c.y + it.y * r) } ?: c
        drawCircle(Color.White, radius = r * 0.35f * (0.4f + t * 3f).coerceAtMost(1f), center = origin, alpha = alpha * 0.7f * exp(-t / 0.12f))
        for (i in 0 until 4) {
            val p = (t - i * 0.11f) / 0.9f
            if (p in 0f..1f) {
                drawCircle(
                    color = GongPalette.Ripple,
                    radius = r * 2.1f * p,
                    center = origin,
                    style = Stroke(width = s * 0.01f * (1f - p)),
                    alpha = alpha * 0.75f * (1f - p),
                )
            }
        }
    }
}

/**
 * The mallet: a wooden handle with a head padded in red cloth. [head] is the center of the head; the handle goes down
 * and right to the hand, around which the mallet turns [angle] degrees.
 */
private fun DrawScope.drawMallet(head: Offset, s: Float, angle: Float, scale: Float, alpha: Float) {
    if (alpha <= 0f) return
    val length = s * 0.36f
    val rad = 50f * PI.toFloat() / 180f
    val grip = Offset(head.x + length * cos(rad), head.y + length * sin(rad))
    withTransform({
        rotate(angle, pivot = grip)
        scale(scale, scale, pivot = grip)
    }) {
        val headRadius = s * 0.052f
        val dir = Offset(cos(rad), sin(rad))
        val handleStart = head + dir * (headRadius * 0.6f)
        drawLine(GongPalette.HandleOutline, handleStart, grip, strokeWidth = s * 0.024f, cap = StrokeCap.Round, alpha = alpha)
        drawLine(
            brush = Brush.linearGradient(listOf(GongPalette.HandleLight, GongPalette.HandleDark), start = handleStart, end = grip),
            start = handleStart,
            end = grip,
            strokeWidth = s * 0.016f,
            cap = StrokeCap.Round,
            alpha = alpha,
        )
        drawCircle(GongPalette.GripEnd, radius = s * 0.014f, center = grip, alpha = alpha)
        // The shadow of the head, its cloth and the cord that binds it.
        drawCircle(Color.Black, radius = headRadius, center = head + Offset(s * 0.006f, s * 0.01f), alpha = alpha * 0.25f)
        drawCircle(
            brush = Brush.radialGradient(listOf(GongPalette.ClothLight, GongPalette.Lacquer, GongPalette.ClothShadow), center = head + Offset(-headRadius * 0.35f, -headRadius * 0.4f), radius = headRadius * 1.5f),
            radius = headRadius,
            center = head,
            alpha = alpha,
        )
        val perpendicular = Offset(-dir.y, dir.x)
        val band = head + dir * (headRadius * 0.55f)
        drawLine(
            GongPalette.ClothBand,
            band + perpendicular * (headRadius * 0.78f),
            band - perpendicular * (headRadius * 0.78f),
            strokeWidth = s * 0.008f,
            cap = StrokeCap.Round,
            alpha = alpha,
        )
    }
}

private fun Path.moveTo(point: Offset) = moveTo(point.x, point.y)
private fun Path.lineTo(point: Offset) = lineTo(point.x, point.y)
private fun Path.quadraticTo(control: Offset, end: Offset) = quadraticTo(control.x, control.y, end.x, end.y)
