package com.memento.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class DurationStep(val ms: Long, val labelNum: String, val labelUnit: String)

val durationSteps = listOf(
    DurationStep(15 * 60_000L, "15", "min"),
    DurationStep(30 * 60_000L, "30", "min"),
    DurationStep(45 * 60_000L, "45", "min"),
    DurationStep(60 * 60_000L, "1", "hr"),
    DurationStep(2 * 60 * 60_000L, "2", "hr"),
    DurationStep(3 * 60 * 60_000L, "3", "hr"),
    DurationStep(6 * 60 * 60_000L, "6", "hr"),
    DurationStep(12 * 60 * 60_000L, "12", "hr"),
    DurationStep(24 * 60 * 60_000L, "1", "day"),
    DurationStep(2 * 24 * 60 * 60_000L, "2", "day"),
    DurationStep(3 * 24 * 60 * 60_000L, "3", "day"),
    DurationStep(5 * 24 * 60 * 60_000L, "5", "day"),
    DurationStep(7 * 24 * 60 * 60_000L, "7", "day"),
)

@Composable
fun DurationPickerSlider(
    currentDurationMs: Long,
    onDurationSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    val trackHeightDp = 48.dp
    val thumbSizeDp = 40.dp
    val thumbInsetDp = 4.dp
    val dotRadiusDp = 2.dp

    val trackHeightPx = with(density) { trackHeightDp.toPx() }
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    val thumbInsetPx = with(density) { thumbInsetDp.toPx() }
    val dotRadiusPx = with(density) { dotRadiusDp.toPx() }

    // Find closest initial step index
    val initialIndex = durationSteps.indexOfFirst { it.ms >= currentDurationMs }.coerceAtLeast(0)
    val totalSteps = durationSteps.size - 1

    val animatedProgress = remember { Animatable(initialIndex.toFloat() / totalSteps) }

    val currentStepIndex = (animatedProgress.value * totalSteps).roundToInt().coerceIn(0, totalSteps)
    val currentStep = durationSteps[currentStepIndex]

    // Brand Logo Colors Gradient
    val startColor = Color(0xFF1B12E7) // Logo Deep Royal Blue
    val midColor = Color(0xFF2563EB)   // Vibrant Royal Blue
    val endColor = Color(0xFF38BDF8)   // Bright Sky Blue

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Auto-Delete Timer", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 48.sp, color = MaterialTheme.colorScheme.onSurface)) {
                    append(currentStep.labelNum)
                }
                append(" ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, color = MaterialTheme.colorScheme.onSurface)) {
                    append(currentStep.labelUnit)
                }
            }
        )

        Spacer(modifier = Modifier.height(32.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeightDp)
        ) {
            val maxDragPx = constraints.maxWidth.toFloat() - (thumbInsetPx * 2) - thumbSizePx
            val stepSpacingPx = maxDragPx / totalSteps

            val trackBgColor = MaterialTheme.colorScheme.surfaceVariant
            val thumbBgColor = MaterialTheme.colorScheme.inverseSurface

            Canvas(modifier = Modifier.fillMaxSize()) {
                val progress = animatedProgress.value

                // Background Track
                drawRoundRect(
                    color = trackBgColor,
                    size = size,
                    cornerRadius = CornerRadius(trackHeightPx / 2, trackHeightPx / 2)
                )

                // Filled Track (Snugly wraps around the 12dp rounded square thumb)
                val fillWidth = (thumbInsetPx + (progress * maxDragPx) + thumbSizePx + 2.dp.toPx()).coerceAtMost(size.width)
                val capRadius = if (fillWidth >= size.width - 4.dp.toPx()) {
                    CornerRadius(trackHeightPx / 2, trackHeightPx / 2)
                } else {
                    CornerRadius(14.dp.toPx(), 14.dp.toPx())
                }

                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        0f to startColor,
                        0.5f to midColor,
                        1f to endColor
                    ),
                    size = Size(width = fillWidth, height = size.height),
                    cornerRadius = capRadius
                )

                // Draw Step Dots
                for (i in 0..totalSteps) {
                    val dotX = thumbInsetPx + (thumbSizePx / 2f) + (i * stepSpacingPx)
                    if (dotX < fillWidth - (thumbSizePx / 2f)) {
                        drawCircle(
                            color = Color(0x55000000),
                            radius = dotRadiusPx,
                            center = Offset(x = dotX, y = size.height / 2f)
                        )
                    }
                }
            }

            // Interactive Thumb
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = thumbInsetPx + animatedProgress.value * maxDragPx
                        translationY = thumbInsetPx
                    }
                    .size(thumbSizeDp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(thumbBgColor)
                    .draggable(
                        orientation = Orientation.Horizontal,
                        state = rememberDraggableState { delta ->
                            coroutineScope.launch {
                                val nextProgress = (animatedProgress.value + delta / maxDragPx).coerceIn(0f, 1f)
                                animatedProgress.snapTo(nextProgress)
                            }
                        },
                        onDragStopped = {
                            val closestStepIndex = (animatedProgress.value * totalSteps).roundToInt().coerceIn(0, totalSteps)
                            val targetProgress = closestStepIndex.toFloat() / totalSteps
                            coroutineScope.launch {
                                animatedProgress.animateTo(targetProgress, spring(dampingRatio = 0.8f, stiffness = 400f))
                                onDurationSelected(durationSteps[closestStepIndex].ms)
                            }
                        }
                    )
            )
        }
    }
}
