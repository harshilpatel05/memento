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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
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

    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(initialIndex.toFloat() / totalSteps) }
    val animatedProgress = remember { Animatable(dragProgress) }

    LaunchedEffect(isDragging) {
        if (!isDragging) {
            animatedProgress.animateTo(dragProgress, spring(dampingRatio = 0.8f, stiffness = 400f))
        } else {
            animatedProgress.snapTo(dragProgress)
        }
    }

    val currentStepIndex = (animatedProgress.value * totalSteps).roundToInt().coerceIn(0, totalSteps)
    val currentStep = durationSteps[currentStepIndex]

    // Dynamic colors
    val startColor = Color(0xFFF59E0B) // Amber
    val midColor = Color(0xFFEC4899) // Pink
    val endColor = Color(0xFF8B5CF6) // Purple
    
    // Evaluate color based on progress
    val currentColor = when {
        animatedProgress.value < 0.5f -> {
            val p = animatedProgress.value * 2f
            Color(
                red = startColor.red + (midColor.red - startColor.red) * p,
                green = startColor.green + (midColor.green - startColor.green) * p,
                blue = startColor.blue + (midColor.blue - startColor.blue) * p,
                alpha = 1f
            )
        }
        else -> {
            val p = (animatedProgress.value - 0.5f) * 2f
            Color(
                red = midColor.red + (endColor.red - midColor.red) * p,
                green = midColor.green + (endColor.green - midColor.green) * p,
                blue = midColor.blue + (endColor.blue - midColor.blue) * p,
                alpha = 1f
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Auto-Delete Timer", fontSize = 14.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Medium)
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 48.sp, color = Color.White)) {
                    append(currentStep.labelNum)
                }
                append(" ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, color = Color.White)) {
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

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Background Track
                drawRoundRect(
                    color = Color(0xFF2D2D30),
                    size = size,
                    cornerRadius = CornerRadius(trackHeightPx / 2, trackHeightPx / 2)
                )

                // Filled Track
                val fillWidth = thumbInsetPx + (animatedProgress.value * maxDragPx) + (thumbSizePx / 2f)
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        0f to startColor,
                        0.5f to midColor,
                        1f to endColor
                    ),
                    size = Size(width = fillWidth, height = size.height),
                    cornerRadius = CornerRadius(trackHeightPx / 2, trackHeightPx / 2)
                )

                // Draw Dots
                for (i in 0..totalSteps) {
                    val dotX = thumbInsetPx + (thumbSizePx / 2f) + (i * stepSpacingPx)
                    // If dot is covered by filled track, draw it dark, else don't draw it or draw it light
                    if (dotX < fillWidth - (thumbSizePx / 2f)) {
                        drawCircle(
                            color = Color(0x66000000),
                            radius = dotRadiusPx,
                            center = Offset(x = dotX, y = size.height / 2f)
                        )
                    }
                }
            }

            // Interactive Thumb
            val currentThumbX = thumbInsetPx + animatedProgress.value * maxDragPx
            Box(
                modifier = Modifier
                    .offset { IntOffset(currentThumbX.roundToInt(), thumbInsetPx.roundToInt()) }
                    .size(thumbSizeDp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF111315))
                    .draggable(
                        orientation = Orientation.Horizontal,
                        state = rememberDraggableState { delta ->
                            dragProgress = (dragProgress + delta / maxDragPx).coerceIn(0f, 1f)
                        },
                        onDragStarted = { isDragging = true },
                        onDragStopped = { 
                            isDragging = false
                            val closestStepIndex = (dragProgress * totalSteps).roundToInt()
                            dragProgress = closestStepIndex.toFloat() / totalSteps
                            onDurationSelected(durationSteps[closestStepIndex].ms)
                        }
                    )
            )
        }
    }
}
