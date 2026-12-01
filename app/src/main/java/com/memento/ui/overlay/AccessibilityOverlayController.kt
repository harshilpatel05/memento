package com.memento.ui.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.memento.core.model.PillAlignment
import com.memento.core.model.PillPosition
import com.memento.domain.diagnostics.AppDiagnostics
import com.memento.platform.accessibility.MementoAccessibilityService

class AccessibilityOverlayController(
    private val context: Context,
    private val hapticPerformer: HapticPerformer,
) : OverlayController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeView: View? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null

    override val isVisible: Boolean
        get() = activeView != null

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
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post {
                showOrUpdate(screenshotCount, durationLabel, autoHideDelayMs, hapticsEnabled, pillPosition, pillAlignment, bottomMarginDp, pillWidthDp, callbacks)
            }
            return
        }

        val service = MementoAccessibilityService.instance
        if (service == null) {
            AppDiagnostics.log("AccessibilityOverlay", "Cannot show TYPE_ACCESSIBILITY_OVERLAY: MementoAccessibilityService is not connected!")
            return
        }

        val windowManager = service.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (windowManager == null) {
            AppDiagnostics.log("AccessibilityOverlay", "Failed to get WindowManager from AccessibilityService")
            return
        }

        val baseGravity = when (pillPosition) {
            PillPosition.BOTTOM -> Gravity.BOTTOM
            PillPosition.TOP -> Gravity.TOP
            PillPosition.CENTER_EDGE -> Gravity.CENTER_VERTICAL
        }
        val alignGravity = when (pillAlignment) {
            PillAlignment.LEFT -> Gravity.LEFT
            PillAlignment.CENTER -> Gravity.CENTER_HORIZONTAL
            PillAlignment.RIGHT -> Gravity.RIGHT
        }
        val gravity = baseGravity or alignGravity

        if (activeView != null) {
            updateContent(screenshotCount, durationLabel, autoHideDelayMs, hapticsEnabled, pillPosition, pillWidthDp, callbacks)
            
            val layoutParams = activeView?.layoutParams as? WindowManager.LayoutParams
            if (layoutParams != null) {
                layoutParams.y = if (pillPosition == PillPosition.BOTTOM) (bottomMarginDp * context.resources.displayMetrics.density).toInt() else 0
                layoutParams.gravity = gravity
                try {
                    windowManager.updateViewLayout(activeView, layoutParams)
                } catch (e: Exception) {
                    AppDiagnostics.log("AccessibilityOverlay", "Error updating layout: ${e.message}")
                }
            }
            return
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            this.gravity = gravity
            y = if (pillPosition == PillPosition.BOTTOM) (bottomMarginDp * context.resources.displayMetrics.density).toInt() else 0
        }

        val owner = OverlayLifecycleOwner()
        lifecycleOwner = owner

        AppDiagnostics.log(
            "AccessibilityOverlay",
            "Instantiating TYPE_ACCESSIBILITY_OVERLAY WindowParams | Type=${layoutParams.type}, Flags=0x${Integer.toHexString(layoutParams.flags)}"
        )

        @SuppressLint("ClickableViewAccessibility")
        val composeView = ComposeView(service).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)

            addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    val loc = IntArray(2)
                    v.getLocationOnScreen(loc)
                    AppDiagnostics.log(
                        "AccessibilityOverlay",
                        "View ATTACHED to window at ${System.currentTimeMillis()} ms | Loc=(${loc[0]}, ${loc[1]}), Size=(${v.width}x${v.height})"
                    )
                }

                override fun onViewDetachedFromWindow(v: View) {
                    AppDiagnostics.log("AccessibilityOverlay", "View DETACHED from window at ${System.currentTimeMillis()} ms")
                }
            })

            setOnTouchListener { v, event ->
                val actionStr = when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> "ACTION_DOWN"
                    MotionEvent.ACTION_MOVE -> "ACTION_MOVE"
                    MotionEvent.ACTION_UP -> "ACTION_UP"
                    MotionEvent.ACTION_CANCEL -> "ACTION_CANCEL"
                    else -> "ACTION_${event.actionMasked}"
                }
                val loc = IntArray(2)
                v.getLocationOnScreen(loc)
                AppDiagnostics.log(
                    "TouchDiag",
                    "Accessibility Overlay View.onTouch [$actionStr] at ${System.currentTimeMillis()} ms | local=(${event.x.toInt()}, ${event.y.toInt()}), raw=(${event.rawX.toInt()}, ${event.rawY.toInt()})"
                )
                false
            }

            setContent {
                FloatingPillSlider(
                    screenshotCount = screenshotCount,
                    durationLabel = durationLabel,
                    autoHideDelayMs = autoHideDelayMs,
                    hapticsEnabled = hapticsEnabled,
                    hapticPerformer = hapticPerformer,
                    pillPosition = pillPosition,
                    pillWidthDp = pillWidthDp,
                    callbacks = OverlayCallbacks(
                        onMarkTemporary = {
                            callbacks.onMarkTemporary()
                            hide()
                        },
                        onExclude = {
                            callbacks.onExclude()
                            hide()
                        },
                        onDismissKeep = {
                            callbacks.onDismissKeep()
                            hide()
                        },
                    ),
                )
            }
        }

        try {
            windowManager.addView(composeView, layoutParams)
            activeView = composeView
            AppDiagnostics.log("AccessibilityOverlay", "TYPE_ACCESSIBILITY_OVERLAY window attached successfully")
        } catch (e: Exception) {
            AppDiagnostics.log("AccessibilityOverlay", "Failed to attach TYPE_ACCESSIBILITY_OVERLAY window: ${e.message}")
            owner.destroy()
            lifecycleOwner = null
            activeView = null
        }
    }

    private fun updateContent(
        screenshotCount: Int,
        durationLabel: String,
        autoHideDelayMs: Long?,
        hapticsEnabled: Boolean,
        pillPosition: PillPosition,
        pillWidthDp: Int,
        callbacks: OverlayCallbacks,
    ) {
        val composeView = activeView as? ComposeView ?: return
        composeView.setContent {
            FloatingPillSlider(
                screenshotCount = screenshotCount,
                durationLabel = durationLabel,
                autoHideDelayMs = autoHideDelayMs,
                hapticsEnabled = hapticsEnabled,
                hapticPerformer = hapticPerformer,
                pillPosition = pillPosition,
                pillWidthDp = pillWidthDp,
                callbacks = OverlayCallbacks(
                    onMarkTemporary = {
                        callbacks.onMarkTemporary()
                        hide()
                    },
                    onExclude = {
                        callbacks.onExclude()
                        hide()
                    },
                    onDismissKeep = {
                        callbacks.onDismissKeep()
                        hide()
                    },
                ),
            )
        }
    }

    override fun hide() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { hide() }
            return
        }

        val view = activeView
        if (view != null) {
            val service = MementoAccessibilityService.instance
            val windowManager = service?.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            if (windowManager != null) {
                try {
                    windowManager.removeView(view)
                    AppDiagnostics.log("AccessibilityOverlay", "TYPE_ACCESSIBILITY_OVERLAY view removed")
                } catch (e: Exception) {
                    AppDiagnostics.log("AccessibilityOverlay", "Error removing view: ${e.message}")
                }
            } else {
                try {
                    (view.parent as? android.view.ViewGroup)?.removeView(view)
                    AppDiagnostics.log("AccessibilityOverlay", "TYPE_ACCESSIBILITY_OVERLAY parent view removed on disconnect")
                } catch (_: Exception) {}
            }
            activeView = null
        }
        lifecycleOwner?.destroy()
        lifecycleOwner = null
    }
}
