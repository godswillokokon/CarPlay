package com.carplay.music.ui.player

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.carplay.music.playback.ArtworkBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Drawn cat box size on Playing (2× the original 112.dp). */
internal val DancingCatSize: Dp = 224.dp

/**
 * Foreground-only dancing cat from cover colors.
 * Rests with milk for the last ~20s of a track, then resumes ~10s into the next song.
 * Rest stops roam + full dance motion — cheaper than dancing on low-end HUs.
 */
@Composable
fun GenreDancingCat(
    genre: String?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    trackId: String?,
    palette: CoverPalette,
    artwork: Bitmap?,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> resumed = true
                Lifecycle.Event.ON_STOP -> resumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            resumed = false
        }
    }

    val active = isPlaying && resumed
    val params = remember(genre) { catDanceParamsFor(genre) }
    val artId = ArtworkBitmap.identity(artwork)
    val paletteFallback = remember(palette.primary, palette.secondary) {
        catColorsFromCover(null, palette)
    }
    val colors by produceState(
        initialValue = paletteFallback,
        artId,
        palette.primary,
        palette.secondary,
        palette.tertiary,
    ) {
        if (artwork == null || artwork.isRecycled) {
            value = paletteFallback
        } else {
            value = withContext(Dispatchers.Default) {
                catColorsFromCover(artwork, palette)
            }
        }
    }

    // Latch end-of-track rest across the next song's intro (cleared once dancing again).
    // Key on whole seconds so sub-second position ticks don't restart the effect.
    var carryRestAcrossTrack by remember { mutableStateOf(false) }
    val positionSec = positionMs / 1_000L
    LaunchedEffect(trackId, positionSec, durationMs, active) {
        if (!active) return@LaunchedEffect
        carryRestAcrossTrack = CatEnergy.shouldCarryRest(
            positionMs = positionMs,
            durationMs = durationMs,
            carryRestAcrossTrack = carryRestAcrossTrack,
        )
    }
    val energyPhase = if (!active) {
        CatEnergyPhase.Dancing
    } else {
        CatEnergy.phase(
            positionMs = positionMs,
            durationMs = durationMs,
            carryRestAcrossTrack = carryRestAcrossTrack,
        )
    }

    val dancing = active && energyPhase == CatEnergyPhase.Dancing
    val resting = active && energyPhase == CatEnergyPhase.Resting

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val catSize = DancingCatSize
        val catPx = with(density) { catSize.toPx() }
        val topPad = with(density) { 56.dp.toPx() }
        val edgePad = with(density) { 8.dp.toPx() }
        val maxX = (constraints.maxWidth - catPx - edgePad).coerceAtLeast(edgePad)
        val maxY = (constraints.maxHeight - catPx - edgePad).coerceAtLeast(topPad)

        val offsetX = remember { Animatable(edgePad) }
        val offsetY = remember { Animatable(maxY * 0.72f) }
        val minHopPx = with(density) { (DancingCatSize * 0.64f).toPx() }

        // Roam only while dancing — paused during milk rest (saves animation work).
        LaunchedEffect(dancing, params.roamIntervalMs, maxX, maxY, edgePad, topPad, minHopPx) {
            if (!dancing) return@LaunchedEffect
            var lastX = offsetX.value
            var lastY = offsetY.value
            while (true) {
                val (tx, ty) = randomRoamTarget(
                    edgePad = edgePad,
                    topPad = topPad,
                    maxX = maxX,
                    maxY = maxY,
                    lastX = lastX,
                    lastY = lastY,
                    minDistancePx = minHopPx,
                )
                val baseMs = Random.nextInt(1_100, 2_600)
                val xMs = (baseMs * Random.nextDouble(0.85, 1.2)).toInt().coerceIn(900, 3_200)
                val yMs = (baseMs * Random.nextDouble(0.85, 1.2)).toInt().coerceIn(900, 3_200)
                launch {
                    offsetX.animateTo(
                        targetValue = tx,
                        animationSpec = tween(durationMillis = xMs, easing = FastOutSlowInEasing),
                    )
                }
                offsetY.animateTo(
                    targetValue = ty,
                    animationSpec = tween(durationMillis = yMs, easing = FastOutSlowInEasing),
                )
                lastX = tx
                lastY = ty
                val center = params.roamIntervalMs
                val dwell = Random.nextLong(
                    (center * 0.45).toLong().coerceAtLeast(400L),
                    (center * 1.55).toLong().coerceAtLeast(900L),
                )
                delay(dwell)
            }
        }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = offsetX.value.roundToInt(),
                        y = offsetY.value.roundToInt(),
                    )
                }
                .size(catSize),
        ) {
            when {
                dancing -> AnimatedDrawnCat(
                    params = params,
                    fur = colors.fur,
                    accent = colors.accent,
                    catSize = catSize,
                )
                resting -> RestingMilkCat(
                    fur = colors.fur,
                    accent = colors.accent,
                    catSize = catSize,
                )
                else -> DrawnCat(
                    fur = colors.fur,
                    accent = colors.accent,
                    tailWagDeg = -12f,
                    phase = 0f,
                    pose = CatPose.Idle,
                    modifier = Modifier.size(catSize),
                )
            }
        }
    }
}

/** Uniform random point in the playable rect, rejecting hops that are too short. */
internal fun randomRoamTarget(
    edgePad: Float,
    topPad: Float,
    maxX: Float,
    maxY: Float,
    lastX: Float,
    lastY: Float,
    minDistancePx: Float,
    random: Random = Random.Default,
    maxAttempts: Int = 24,
): Pair<Float, Float> {
    val spanX = (maxX - edgePad).coerceAtLeast(0f)
    val spanY = (maxY - topPad).coerceAtLeast(0f)
    if (spanX <= 1f || spanY <= 1f) {
        return edgePad to topPad
    }
    var bestX = edgePad + random.nextFloat() * spanX
    var bestY = topPad + random.nextFloat() * spanY
    var bestDist = -1f
    repeat(maxAttempts) {
        val x = edgePad + random.nextFloat() * spanX
        val y = topPad + random.nextFloat() * spanY
        val dx = x - lastX
        val dy = y - lastY
        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
        if (dist >= minDistancePx) {
            return x to y
        }
        if (dist > bestDist) {
            bestDist = dist
            bestX = x
            bestY = y
        }
    }
    return bestX to bestY
}

enum class CatPose {
    Idle,
    Dancing,
    Drinking,
}

@Composable
private fun AnimatedDrawnCat(
    params: CatDanceParams,
    fur: Color,
    accent: Color,
    catSize: Dp,
) {
    val transition = rememberInfiniteTransition(label = "genre-cat")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = params.periodMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "cat-phase",
    )
    val angle = phase * 2f * PI.toFloat()
    // Motion amplitudes scale with cat size (params tuned for the original 112.dp).
    val motionScale = catSize / 112.dp
    val bounce = sin(angle.toDouble()).toFloat() * params.bounceDp * motionScale
    val sway = when (params.style) {
        GenreCatStyle.HipHop, GenreCatStyle.Jazz, GenreCatStyle.Ambient ->
            sin((angle * 0.5f).toDouble()).toFloat() * params.swayDp * motionScale
        else ->
            sin((angle * 1.2f).toDouble()).toFloat() * params.swayDp * motionScale
    }
    val spin = when (params.style) {
        GenreCatStyle.Rock -> sin(angle.toDouble()).toFloat() * 8f
        GenreCatStyle.Pop -> sin((angle * 2f).toDouble()).toFloat() * 6f
        else -> sin(angle.toDouble()).toFloat() * 3f
    }
    val tailWag = when (params.style) {
        GenreCatStyle.Rock -> sin((angle * 2f).toDouble()).toFloat() * 28f
        GenreCatStyle.Pop -> sin((angle * 1.6f).toDouble()).toFloat() * 22f
        GenreCatStyle.HipHop -> sin((angle * 0.8f).toDouble()).toFloat() * 18f
        else -> sin(angle.toDouble()).toFloat() * 14f
    }

    DrawnCat(
        fur = fur,
        accent = accent,
        tailWagDeg = tailWag,
        phase = phase,
        pose = CatPose.Dancing,
        modifier = Modifier
            .size(catSize)
            .graphicsLayer {
                translationY = -bounce
                translationX = sway
                rotationZ = spin
            },
    )
}

/** Slow sip animation + milk bowl; no roam, low invalidation rate. */
@Composable
private fun RestingMilkCat(
    fur: Color,
    accent: Color,
    catSize: Dp,
) {
    val transition = rememberInfiniteTransition(label = "milk-cat")
    // ~1.2s period — far fewer frames of work than dance (~0.3–0.7s).
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sip-phase",
    )
    val sip = sin((phase * 2f * PI).toDouble()).toFloat()
    val motionScale = catSize / 112.dp
    DrawnCat(
        fur = fur,
        accent = accent,
        tailWagDeg = -18f + sip * 4f,
        phase = phase,
        pose = CatPose.Drinking,
        modifier = Modifier
            .size(catSize)
            .graphicsLayer {
                translationY = (4f + sip * 2.5f) * motionScale
                rotationZ = -6f + sip * 3f
            },
    )
}

@Composable
fun DrawnCat(
    fur: Color,
    accent: Color,
    tailWagDeg: Float,
    phase: Float,
    modifier: Modifier = Modifier,
    pose: CatPose = CatPose.Idle,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val sit = pose == CatPose.Drinking
        val dancing = pose == CatPose.Dancing
        val bodyTop = if (sit) s * 0.50f else s * 0.46f
        val bodyH = if (sit) s * 0.30f else s * 0.34f
        val bodyLeft = s * 0.28f
        val bodyW = s * 0.40f
        val bodyRight = bodyLeft + bodyW
        val bodyMidY = bodyTop + bodyH * 0.55f
        val headY = if (sit) s * 0.40f else s * 0.36f
        val headX = if (sit) s * 0.42f else s * 0.48f
        val angle = phase * 2f * PI.toFloat()
        val bob = if (dancing) sin(angle.toDouble()).toFloat() else 0f

        drawOval(
            color = Color.Black.copy(alpha = 0.18f),
            topLeft = Offset(s * 0.22f, s * 0.86f),
            size = Size(s * 0.56f, s * 0.10f),
        )

        if (sit) {
            drawMilkBowl(s)
        }

        // Tail first — root inside rump; body draws over the join (2D “behind”).
        // Length ≈ 0.7× body height; thickness ≈ 0.14× body width (reads as limb, not a second torso).
        drawTail(
            fur = fur,
            origin = Offset(bodyRight - s * 0.05f, bodyTop + bodyH * 0.48f),
            wagDeg = tailWagDeg,
            length = bodyH * 0.70f,
            thickness = bodyW * 0.14f,
        )

        // Hind legs (behind / under body).
        drawRoundRect(
            color = fur,
            topLeft = Offset(s * 0.30f, s * 0.72f),
            size = Size(s * 0.12f, s * 0.14f),
            cornerRadius = CornerRadius(s * 0.06f, s * 0.06f),
        )
        drawRoundRect(
            color = fur,
            topLeft = Offset(s * 0.54f, s * 0.72f),
            size = Size(s * 0.12f, s * 0.14f),
            cornerRadius = CornerRadius(s * 0.06f, s * 0.06f),
        )
        val hindLift = if (dancing) bob * s * 0.012f else 0f
        drawOval(
            color = fur,
            topLeft = Offset(s * 0.32f, s * 0.70f - hindLift),
            size = Size(s * 0.11f, s * 0.08f),
        )
        drawOval(
            color = fur,
            topLeft = Offset(s * 0.52f, s * 0.70f + hindLift),
            size = Size(s * 0.11f, s * 0.08f),
        )

        // Body covers the tail root so the join reads as behind the cat.
        drawRoundRect(
            color = fur,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(s * 0.18f, s * 0.18f),
        )
        // Soft hip/rump so the covered tail base feels attached.
        drawOval(
            color = fur,
            topLeft = Offset(bodyRight - s * 0.16f, bodyTop + bodyH * 0.28f),
            size = Size(s * 0.16f, s * 0.18f),
        )
        drawOval(
            color = accent.copy(alpha = 0.55f),
            topLeft = Offset(s * 0.36f, bodyTop + s * 0.10f),
            size = Size(s * 0.24f, s * 0.16f),
        )

        // Front arms + hands (in front of the torso).
        drawArms(
            fur = fur,
            accent = accent,
            s = s,
            bodyLeft = bodyLeft,
            bodyRight = bodyRight,
            shoulderY = bodyMidY - s * 0.04f,
            pose = pose,
            phase = phase,
        )

        val headCenter = Offset(headX, headY)
        val headR = s * 0.20f
        drawCircle(color = fur, radius = headR, center = headCenter)

        val earSpread = if (sit) 0.04f else 0f
        drawEar(
            fur = fur,
            inner = accent.copy(alpha = 0.7f),
            tip = Offset(headX - s * (0.14f - earSpread), headY - s * 0.24f),
            baseL = Offset(headX - s * 0.18f, headY - s * 0.06f),
            baseR = Offset(headX - s * 0.06f, headY - s * 0.08f),
        )
        drawEar(
            fur = fur,
            inner = accent.copy(alpha = 0.7f),
            tip = Offset(headX + s * (0.14f - earSpread), headY - s * 0.24f),
            baseL = Offset(headX + s * 0.06f, headY - s * 0.08f),
            baseR = Offset(headX + s * 0.18f, headY - s * 0.06f),
        )

        val blink = when {
            pose == CatPose.Drinking && phase in 0.35f..0.65f -> 0.2f
            phase in 0.47f..0.53f -> 0.25f
            else -> 1f
        }
        val eyeH = s * 0.045f * blink
        val eyeY = headCenter.y - s * 0.02f
        drawOval(
            color = Color(0xFF1A1A1A),
            topLeft = Offset(headCenter.x - s * 0.09f, eyeY - eyeH / 2f),
            size = Size(s * 0.055f, eyeH),
        )
        drawOval(
            color = Color(0xFF1A1A1A),
            topLeft = Offset(headCenter.x + s * 0.035f, eyeY - eyeH / 2f),
            size = Size(s * 0.055f, eyeH),
        )
        if (blink > 0.6f) {
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = s * 0.012f,
                center = Offset(headCenter.x - s * 0.07f, eyeY - s * 0.008f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = s * 0.012f,
                center = Offset(headCenter.x + s * 0.055f, eyeY - s * 0.008f),
            )
        }

        val nose = Offset(headCenter.x, headCenter.y + s * 0.04f)
        drawPath(
            path = Path().apply {
                moveTo(nose.x, nose.y - s * 0.012f)
                lineTo(nose.x - s * 0.02f, nose.y + s * 0.014f)
                lineTo(nose.x + s * 0.02f, nose.y + s * 0.014f)
                close()
            },
            color = Color(0xFFE89AA8),
        )
        drawLine(
            color = Color(0xFF2A2A2A),
            start = Offset(nose.x, nose.y + s * 0.014f),
            end = Offset(nose.x, nose.y + s * 0.035f),
            strokeWidth = s * 0.012f,
            cap = StrokeCap.Round,
        )
        drawArc(
            color = Color(0xFF2A2A2A),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(nose.x - s * 0.04f, nose.y + s * 0.02f),
            size = Size(s * 0.04f, s * 0.03f),
            style = Stroke(width = s * 0.012f, cap = StrokeCap.Round),
        )
        drawArc(
            color = Color(0xFF2A2A2A),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(nose.x, nose.y + s * 0.02f),
            size = Size(s * 0.04f, s * 0.03f),
            style = Stroke(width = s * 0.012f, cap = StrokeCap.Round),
        )

        val whiskerY = nose.y + s * 0.01f
        drawLine(Color(0xFF2A2A2A), Offset(nose.x - s * 0.04f, whiskerY), Offset(nose.x - s * 0.16f, whiskerY - s * 0.02f), s * 0.01f, StrokeCap.Round)
        drawLine(Color(0xFF2A2A2A), Offset(nose.x - s * 0.04f, whiskerY + s * 0.01f), Offset(nose.x - s * 0.16f, whiskerY + s * 0.02f), s * 0.01f, StrokeCap.Round)
        drawLine(Color(0xFF2A2A2A), Offset(nose.x + s * 0.04f, whiskerY), Offset(nose.x + s * 0.16f, whiskerY - s * 0.02f), s * 0.01f, StrokeCap.Round)
        drawLine(Color(0xFF2A2A2A), Offset(nose.x + s * 0.04f, whiskerY + s * 0.01f), Offset(nose.x + s * 0.16f, whiskerY + s * 0.02f), s * 0.01f, StrokeCap.Round)
    }
}

private fun DrawScope.drawMilkBowl(s: Float) {
    val bowlLeft = s * 0.18f
    val bowlTop = s * 0.68f
    val bowlW = s * 0.28f
    val bowlH = s * 0.12f
    // Saucer
    drawOval(
        color = Color(0xFFE8E0D5),
        topLeft = Offset(bowlLeft - s * 0.02f, bowlTop + bowlH * 0.35f),
        size = Size(bowlW + s * 0.04f, bowlH * 0.55f),
    )
    // Bowl
    drawOval(
        color = Color(0xFFF5F0E8),
        topLeft = Offset(bowlLeft, bowlTop),
        size = Size(bowlW, bowlH),
    )
    // Milk surface
    drawOval(
        color = Color(0xFFFFFBF2),
        topLeft = Offset(bowlLeft + bowlW * 0.12f, bowlTop + bowlH * 0.18f),
        size = Size(bowlW * 0.76f, bowlH * 0.42f),
    )
    // Soft highlight
    drawOval(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(bowlLeft + bowlW * 0.22f, bowlTop + bowlH * 0.22f),
        size = Size(bowlW * 0.28f, bowlH * 0.18f),
    )
}

private fun DrawScope.drawEar(
    fur: Color,
    inner: Color,
    tip: Offset,
    baseL: Offset,
    baseR: Offset,
) {
    val outer = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(baseL.x, baseL.y)
        lineTo(baseR.x, baseR.y)
        close()
    }
    drawPath(outer, fur)
    val mid = Offset((baseL.x + baseR.x) / 2f, (baseL.y + baseR.y) / 2f)
    val innerPath = Path().apply {
        moveTo(tip.x * 0.35f + mid.x * 0.65f, tip.y * 0.35f + mid.y * 0.65f)
        lineTo(baseL.x * 0.55f + tip.x * 0.45f, baseL.y * 0.55f + tip.y * 0.45f)
        lineTo(baseR.x * 0.55f + tip.x * 0.45f, baseR.y * 0.55f + tip.y * 0.45f)
        close()
    }
    drawPath(innerPath, inner)
}

/**
 * Side-view 2D tail: single mild arc, stroke thickness matched to the body,
 * root tucked under the rump (draw order), tip capped so it doesn’t balloon.
 */
private fun DrawScope.drawTail(
    fur: Color,
    origin: Offset,
    wagDeg: Float,
    length: Float,
    thickness: Float,
) {
    rotate(degrees = wagDeg, pivot = origin) {
        val tip = Offset(
            origin.x + length * 0.92f,
            origin.y - length * 0.08f,
        )
        val path = Path().apply {
            moveTo(origin.x, origin.y)
            cubicTo(
                origin.x + length * 0.32f,
                origin.y - length * 0.16f,
                origin.x + length * 0.62f,
                origin.y - length * 0.24f,
                tip.x,
                tip.y,
            )
        }
        drawPath(
            path = path,
            color = fur,
            style = Stroke(width = thickness, cap = StrokeCap.Round),
        )
        // Tip ≈ half stroke so it blends with Round cap instead of a chubby ball.
        drawCircle(color = fur, radius = thickness * 0.52f, center = tip)
    }
}

private fun DrawScope.drawArms(
    fur: Color,
    accent: Color,
    s: Float,
    bodyLeft: Float,
    bodyRight: Float,
    shoulderY: Float,
    pose: CatPose,
    phase: Float,
) {
    val angle = phase * 2f * PI.toFloat()
    val wave = sin(angle.toDouble()).toFloat()
    val (leftLift, rightLift, leftOut, rightOut) = when (pose) {
        CatPose.Dancing -> Quadruple(
            wave * s * 0.04f,
            -wave * s * 0.04f,
            s * 0.02f + wave * s * 0.01f,
            s * 0.02f - wave * s * 0.01f,
        )
        CatPose.Drinking -> Quadruple(
            s * 0.02f,
            s * 0.055f,
            -s * 0.01f,
            -s * 0.04f,
        )
        CatPose.Idle -> Quadruple(0f, 0f, s * 0.01f, s * 0.01f)
    }

    // Left arm (viewer left).
    val leftShoulder = Offset(bodyLeft + s * 0.02f, shoulderY)
    val leftHand = Offset(
        bodyLeft - s * 0.02f - leftOut,
        shoulderY + s * 0.14f + leftLift,
    )
    drawArmLimb(fur = fur, accent = accent, shoulder = leftShoulder, hand = leftHand, s = s)

    // Right arm.
    val rightShoulder = Offset(bodyRight - s * 0.02f, shoulderY)
    val rightHand = Offset(
        bodyRight + s * 0.02f + rightOut,
        shoulderY + s * 0.14f + rightLift,
    )
    drawArmLimb(fur = fur, accent = accent, shoulder = rightShoulder, hand = rightHand, s = s)
}

private fun DrawScope.drawArmLimb(
    fur: Color,
    accent: Color,
    shoulder: Offset,
    hand: Offset,
    s: Float,
) {
    val mid = Offset(
        (shoulder.x + hand.x) * 0.5f,
        (shoulder.y + hand.y) * 0.5f + s * 0.01f,
    )
    val arm = Path().apply {
        moveTo(shoulder.x - s * 0.025f, shoulder.y)
        quadraticTo(mid.x - s * 0.03f, mid.y, hand.x - s * 0.02f, hand.y)
        lineTo(hand.x + s * 0.02f, hand.y)
        quadraticTo(mid.x + s * 0.03f, mid.y, shoulder.x + s * 0.025f, shoulder.y)
        close()
    }
    drawPath(arm, fur)
    // Hand / front paw.
    drawOval(
        color = fur,
        topLeft = Offset(hand.x - s * 0.045f, hand.y - s * 0.02f),
        size = Size(s * 0.09f, s * 0.07f),
    )
    drawOval(
        color = accent.copy(alpha = 0.45f),
        topLeft = Offset(hand.x - s * 0.028f, hand.y - s * 0.005f),
        size = Size(s * 0.055f, s * 0.035f),
    )
}

/** Tiny local tuple so arm pose math stays readable without an extra file. */
private data class Quadruple(
    val a: Float,
    val b: Float,
    val c: Float,
    val d: Float,
)

/** Tiny cat mark for the Playing toggle. */
@Composable
fun CatToggleGlyph(
    enabled: Boolean,
    palette: CoverPalette,
    artwork: Bitmap? = null,
    modifier: Modifier = Modifier,
) {
    val disabledColors = remember {
        CatCoverColors(
            fur = Color.White.copy(alpha = 0.55f),
            accent = Color.White.copy(alpha = 0.8f),
        )
    }
    val artId = ArtworkBitmap.identity(artwork)
    val colors by produceState(
        initialValue = if (enabled) catColorsFromCover(null, palette) else disabledColors,
        enabled,
        artId,
        palette.primary,
        palette.secondary,
    ) {
        if (!enabled) {
            value = disabledColors
        } else if (artwork == null || artwork.isRecycled) {
            value = catColorsFromCover(null, palette)
        } else {
            value = withContext(Dispatchers.Default) {
                catColorsFromCover(artwork, palette)
            }
        }
    }
    DrawnCat(
        fur = colors.fur,
        accent = colors.accent,
        tailWagDeg = if (enabled) 8f else -8f,
        phase = 0f,
        pose = CatPose.Idle,
        modifier = modifier,
    )
}
