package com.memento.ui.overlay

import android.content.Context
import com.memento.core.model.OverlayTestMode
import com.memento.core.model.PillAlignment
import com.memento.core.model.PillPosition
import com.memento.data.settings.SettingsRepository
import com.memento.domain.diagnostics.AppDiagnostics
import com.memento.platform.accessibility.MementoAccessibilityService
import kotlinx.coroutines.runBlocking

class CompositeOverlayController(
    private val context: Context,
    private val hapticPerformer: HapticPerformer,
    private val settingsRepository: SettingsRepository,
) : OverlayController {

    private val applicationOverlayController by lazy {
        FloatingPillOverlayController(context, hapticPerformer)
    }

    private val accessibilityOverlayController by lazy {
        AccessibilityOverlayController(context, hapticPerformer)
    }

    private var activeController: OverlayController? = null

    override val isVisible: Boolean
        get() = activeController?.isVisible ?: false

    override fun showOrUpdate(
        screenshotCount: Int,
        durationLabel: String,
        autoHideDelayMs: Long?,
        hapticsEnabled: Boolean,
        pillPosition: PillPosition,
        pillAlignment: PillAlignment,
        bottomMarginDp: Int,
        pillWidthDp: Int,
        callbacks: OverlayCallbacks,
    ) {
        val settings = runBlocking { settingsRepository.getCurrent() }
        val targetController = if (settings.overlayTestMode == OverlayTestMode.EXPERIMENTAL_ACCESSIBILITY_OVERLAY && MementoAccessibilityService.isConnected) {
            AppDiagnostics.log("CompositeOverlay", "Routing to EXPERIMENTAL_ACCESSIBILITY_OVERLAY")
            accessibilityOverlayController
        } else {
            if (settings.overlayTestMode == OverlayTestMode.EXPERIMENTAL_ACCESSIBILITY_OVERLAY) {
                AppDiagnostics.log("CompositeOverlay", "Accessibility Mode selected but service not connected; falling back to TYPE_APPLICATION_OVERLAY")
            } else {
                AppDiagnostics.log("CompositeOverlay", "Routing to STANDARD_APPLICATION_OVERLAY")
            }
            applicationOverlayController
        }

        if (activeController != null && activeController != targetController) {
            activeController?.hide()
        }

        activeController = targetController
        targetController.showOrUpdate(
            screenshotCount = screenshotCount,
            durationLabel = durationLabel,
            autoHideDelayMs = autoHideDelayMs,
            hapticsEnabled = hapticsEnabled,
            pillPosition = pillPosition,
            pillAlignment = pillAlignment,
            bottomMarginDp = bottomMarginDp,
            pillWidthDp = pillWidthDp,
            callbacks = callbacks,
        )
    }

    override fun hide() {
        activeController?.hide()
        activeController = null
    }
}
