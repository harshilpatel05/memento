package com.memento.ui.overlay

import com.memento.core.model.PillAlignment
import com.memento.core.model.PillPosition

interface HapticPerformer {
    fun performDragTick()
    fun performCompletionThud()
    fun performDismissTick()
}

interface OverlayController {
    fun showOrUpdate(
        screenshotCount: Int,
        durationLabel: String,
        autoHideDelayMs: Long?,
        hapticsEnabled: Boolean,
        pillPosition: PillPosition,
        pillAlignment: PillAlignment,
        bottomMarginDp: Int,
        pillWidthDp: Int,
        callbacks: OverlayCallbacks,
    )

    fun hide()
    val isVisible: Boolean
}

data class OverlayCallbacks(
    val onMarkTemporary: () -> Unit,
    val onExclude: () -> Unit,
    val onDismissKeep: () -> Unit,
)
