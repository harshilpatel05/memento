package com.memento.ui.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
    import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
    import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import com.memento.core.model.PillPosition
import com.memento.domain.diagnostics.AppDiagnostics
import kotlinx.coroutines.delay
    import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun FloatingPillSlider(
    screenshotCount: Int,
    durationLabel: String,
    autoHideDelayMs: Long?,
    hapticsEnabled: Boolean,
    hapticPerformer: HapticPerformer,
    pillPosition: PillPosition = PillPosition.BOTTOM,
    pillWidthDp: Int = 332,
    callbacks: OverlayCallbacks,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    val pillHeightDp = 76.dp
    val thumbSizeDp = 60.dp
    val thumbInsetDp = 8.dp

    val pillWidthPx = with(density) { pillWidthDp.dp.toPx() }
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    val thumbInsetPx = with(density) { thumbInsetDp.toPx() }
    val maxDragY = with(density) { 72.dp.toPx() }
    val dismissThresholdY = with(density) { 40.dp.toPx() }

    val dragProgress = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    val thumbScale = remember { Animatable(1f) }

    var lastHapticBucket by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    var isExiting by remember { mutableStateOf(false) }

    // Entry & Exit Animations
    val entryOffsetY = remember { Animatable(300f) }
    val entryAlpha = remember { Animatable(0f) }

    val exitTargetY = when (pillPosition) {
        PillPosition.BOTTOM -> 300f
        PillPosition.TOP -> -300f
        PillPosition.CENTER_EDGE -> if (dragOffsetY.value < 0f) -300f else 300f
    }

    val animateExitAndInvoke: (() -> Unit) -> Unit = { action ->
        if (!isExiting) {
            isExiting = true
            coroutineScope.launch {
                launch {
                    entryOffsetY.animateTo(
                        targetValue = exitTargetY,
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f)
                    )
                }
                launch {
                    entryAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 300, easing = LinearEasing)
                    )
                }
                delay(250)
                action()
            }
        }
    }

    LaunchedEffect(Unit) {
        launch {
            entryOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = 120f)
            )
        }
        launch {
            entryAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 400, easing = LinearEasing)
            )
        }
    }

    // Auto-hide timer disabled per configuration (pill stays until dismissed via gesture)
    /* LaunchedEffect(screenshotCount, isDragging, autoHideDelayMs) {
        if (!isDragging && autoHideDelayMs != null && autoHideDelayMs > 0L) {
            delay(autoHideDelayMs)
            animateExitAndInvoke { callbacks.onDismissKeep() }
        }
    } */

    // Particle System for continuous random streaks
    val particles = remember { Array(120) { StreakParticle() } }
    var time by remember { mutableLongStateOf(0L) }
    var latestThumbX by remember { mutableFloatStateOf(pillWidthPx) }

    LaunchedEffect(Unit) {
        val random = kotlin.random.Random(System.currentTimeMillis())
        val maxDropY = with(density) { 18.dp.toPx() }
        
        particles.forEach { it.reset(random, latestThumbX, maxDropY) }
        
        var lastTime = withFrameNanos { it }
        while(isActive) {
            val currentTime = withFrameNanos { it }
            val dtSec = (currentTime - lastTime) / 1_000_000_000f
            lastTime = currentTime
            
            val limitLeft = with(density) { thumbInsetDp.toPx() }
            
            particles.forEach { p ->
                if (p.delayRemainingMs > 0) {
                    p.delayRemainingMs -= dtSec * 1000f
                } else if (p.active) {
                    p.headX -= p.speedPxPerSec * dtSec
                    if (p.headX < limitLeft) {
                        p.reset(random, latestThumbX, maxDropY)
                    }
                }
            }
            time = currentTime
        }
    }

    val minY = when (pillPosition) {
        PillPosition.BOTTOM -> 0f
        PillPosition.TOP -> -maxDragY
        PillPosition.CENTER_EDGE -> -maxDragY
    }
    val maxY = when (pillPosition) {
        PillPosition.BOTTOM -> maxDragY
        PillPosition.TOP -> 0f
        PillPosition.CENTER_EDGE -> maxDragY
    }

    BoxWithConstraints(
        modifier = modifier
            .testTag("floating_pill_root")
            .zIndex(9999f)
            .width(pillWidthDp.dp)
            .height(pillHeightDp)
            .graphicsLayer {
                translationY = dragOffsetY.value + entryOffsetY.value
                alpha = (1f - (kotlin.math.abs(dragOffsetY.value) / maxDragY)).coerceIn(0.2f, 1f) * entryAlpha.value
            }
            .clip(CircleShape)
            .background(Color(0xFF000000))
            .border(1.dp, Color(0xFF1F242D), CircleShape)
            .semantics {
                contentDescription = "Temporary screenshot slider"
                customActions = listOf(
                    CustomAccessibilityAction("Mark Temporary") {
                        animateExitAndInvoke { callbacks.onMarkTemporary() }
                        true
                    },
                    CustomAccessibilityAction("Exclude Screenshot") {
                        animateExitAndInvoke { callbacks.onExclude() }
                        true
                    },
                    CustomAccessibilityAction("Keep Screenshot") {
                        animateExitAndInvoke { callbacks.onDismissKeep() }
                        true
                    },
                )
            }
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    val nextY = (dragOffsetY.value + delta).coerceIn(minY, maxY)
                    if (nextY != dragOffsetY.value) {
                        isDragging = true
                        coroutineScope.launch { 
                            dragOffsetY.snapTo(nextY) 
                        }
                    }
                },
                onDragStopped = { velocity ->
                    isDragging = false
                    val isDismissed = when (pillPosition) {
                        PillPosition.BOTTOM -> dragOffsetY.value >= dismissThresholdY || (velocity > 1000f && dragOffsetY.value > 0f)
                        PillPosition.TOP -> dragOffsetY.value <= -dismissThresholdY || (velocity < -1000f && dragOffsetY.value < 0f)
                        PillPosition.CENTER_EDGE -> kotlin.math.abs(dragOffsetY.value) >= dismissThresholdY || kotlin.math.abs(velocity) > 1000f
                    }

                    if (isDismissed) {
                        if (hapticsEnabled) hapticPerformer.performDismissTick()
                        animateExitAndInvoke { callbacks.onExclude() }
                    } else {
                        coroutineScope.launch {
                            dragOffsetY.animateTo(
                                targetValue = 0f, 
                                animationSpec = spring(
                                    dampingRatio = 0.8f, 
                                    stiffness = 300f, 
                                    visibilityThreshold = 0.1f
                                ),
                                initialVelocity = velocity
                            )
                        }
                    }
                },
            ),
    ) {
        val actualPillWidthPx = constraints.maxWidth.toFloat()
        val maxDragX = (actualPillWidthPx - thumbSizePx - thumbInsetPx * 2).coerceAtLeast(1f)
        
        // Push state reads to drawing phase where possible
        SideEffect {
            latestThumbX = thumbInsetPx + dragProgress.value * maxDragX + (thumbSizePx * 0.2f)
        }

        // Streak Canvas Engine
        val currentTick = time // Trigger recomposition continuously
        
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION") currentTick // Read tick to force canvas recomposition
            val progress = dragProgress.value
            val streakIntensity = (progress * 1.5f).coerceIn(0f, 1f)
            val centerY = size.height / 2f
            val limitLeft = thumbInsetPx + 4.dp.toPx()
            
            // Number of particles starts at a base amount and increases as drag progress increases
            val baseParticles = (particles.size * 0.60f).toInt()
            val activeParticleCount = if (progress > 0.01f) {
                (baseParticles + (particles.size - baseParticles) * progress).toInt()
            } else {
                0
            }.coerceIn(0, particles.size)
            
            particles.take(activeParticleCount).forEach { p ->
                if (p.delayRemainingMs <= 0 && p.active) {
                    val headX = p.headX
                    val y = centerY + p.yOffsetPx
                    
                    if (headX > limitLeft && headX < latestThumbX) {
                        val distance = latestThumbX - headX
                        val fadeRange = 220.dp.toPx()
                        val distanceAlpha = (1f - (distance / fadeRange)).coerceIn(0f, 1f)
                        
                        val finalAlpha = distanceAlpha * streakIntensity
                        
                        if (finalAlpha > 0.01f) {
                            val colorSky = Color(0xFF1B12E7)   // Logo Deep Royal Blue
                            val colorLight = Color(0xFF2563EB) // Vibrant Royal Blue
                            val colorWhite = Color(0xFFE0E7FF) // Soft White Blue
                            
                            val center = Offset(headX, y)
                            val radius = p.thicknessPx * 0.8f

                            // Wide subtle glow
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0f to colorSky.copy(alpha = 0.6f * finalAlpha),
                                    1f to Color.Transparent,
                                    center = center,
                                    radius = radius * 5f
                                ),
                                radius = radius * 5f,
                                center = center
                            )
                            
                            // Inner bright glow
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0f to colorLight.copy(alpha = 0.9f * finalAlpha),
                                    1f to Color.Transparent,
                                    center = center,
                                    radius = radius * 2.5f
                                ),
                                radius = radius * 2.5f,
                                center = center
                            )
                            
                            // Core dot
                            drawCircle(
                                color = colorWhite.copy(alpha = finalAlpha),
                                radius = radius * 0.6f,
                                center = center
                            )
                        }
                    }
                }
            }
        }

        // Revealed timer label at the end (always in tree, animated via graphicsLayer to avoid recomposition)
        Text(
            text = durationLabel,
            color = Color(0xFF94A3B8),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 22.dp)
                .graphicsLayer {
                    val p = dragProgress.value
                    alpha = (p * 1.5f).coerceIn(0f, 1f)
                },
        )

        // Interactive Circular Thumb with Arrow
        Box(
            modifier = Modifier
                .testTag("floating_pill_thumb")
                .graphicsLayer {
                    translationX = thumbInsetPx + dragProgress.value * maxDragX
                    translationY = thumbInsetPx
                    scaleX = thumbScale.value
                    scaleY = thumbScale.value
                }
                .size(thumbSizeDp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFFDCDCDC))
                    .pointerInput(Unit) {
                        detectTapGestures {
                            if (hapticsEnabled) hapticPerformer.performCompletionThud()
                            animateExitAndInvoke { callbacks.onMarkTemporary() }
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isDragging = true
                                coroutineScope.launch { thumbScale.animateTo(1.08f, spring(dampingRatio = 0.6f, stiffness = 400f)) }
                            },
                            onDragEnd = {
                                isDragging = false
                                coroutineScope.launch { thumbScale.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 400f)) }
                                if (dragProgress.value >= 0.75f) {
                                    coroutineScope.launch {
                                        dragProgress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 200f))
                                        if (hapticsEnabled) hapticPerformer.performCompletionThud()
                                        animateExitAndInvoke { callbacks.onMarkTemporary() }
                                    }
                                } else {
                                    coroutineScope.launch {
                                        dragProgress.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 300f))
                                    }
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                coroutineScope.launch {
                                    thumbScale.animateTo(1f)
                                    dragProgress.animateTo(0f)
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                isDragging = true
                                coroutineScope.launch {
                                    val newProgress = (dragProgress.value + dragAmount / maxDragX).coerceIn(0f, 1f)
                                    dragProgress.snapTo(newProgress)

                                    val bucket = (newProgress * 4).toInt()
                                    if (bucket != lastHapticBucket) {
                                        if (hapticsEnabled) hapticPerformer.performDragTick()
                                        lastHapticBucket = bucket
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(24.dp)) {
                    val arrowPath = Path().apply {
                        val midY = size.height / 2f
                        moveTo(4.dp.toPx(), midY)
                        lineTo(size.width - 4.dp.toPx(), midY)
                        moveTo(size.width - 10.dp.toPx(), midY - 6.dp.toPx())
                        lineTo(size.width - 4.dp.toPx(), midY)
                        lineTo(size.width - 10.dp.toPx(), midY + 6.dp.toPx())
                    }
                    drawPath(
                        path = arrowPath,
                        color = Color(0xFF111315),
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            // Burst Count Badge if count > 1
            if (screenshotCount > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-2).dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF2563EB))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "×$screenshotCount",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

private class StreakParticle {
    var headX: Float = 0f
    var yOffsetPx: Float = 0f
    var speedPxPerSec: Float = 0f
    var lengthPx: Float = 0f
    var thicknessPx: Float = 0f
    var delayRemainingMs: Float = 0f
    var active: Boolean = false

    fun reset(random: kotlin.random.Random, spawnX: Float, maxDropY: Float) {
        headX = spawnX
        yOffsetPx = (random.nextFloat() * 2f - 1f) * maxDropY
        speedPxPerSec = random.nextFloat() * 400f + 150f
        lengthPx = random.nextFloat() * 20f + 10f
        thicknessPx = random.nextFloat() * 1.0f + 0.5f
        delayRemainingMs = random.nextFloat() * 350f
        active = true
    }
}