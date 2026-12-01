package com.memento.ui.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.memento.core.model.PillAlignment
import com.memento.core.model.PillPosition
import com.memento.domain.diagnostics.AppDiagnostics

class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    init {
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun destroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}

class FloatingPillOverlayController(
    private val context: Context,
    private val hapticPerformer: HapticPerformer,
) : OverlayController {

    private val windowManager by lazy {
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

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

        AppDiagnostics.log("OverlayDiag", "showOrUpdate called at ${System.currentTimeMillis()} ms | activeViewExists=${activeView != null}")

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
            
            // Also dynamically update layout params for live calibration
            val layoutParams = activeView?.layoutParams as? WindowManager.LayoutParams
            if (layoutParams != null) {
                if (pillPosition == PillPosition.BOTTOM) {
                    layoutParams.y = (bottomMarginDp * context.resources.displayMetrics.density).toInt()
                } else {
                    layoutParams.y = 0
                }
                layoutParams.gravity = gravity
                try {
                    windowManager.updateViewLayout(activeView, layoutParams)
                } catch (_: Exception) {}
            }
            
            return
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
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
            "OverlayDiag",
            "Instantiating WindowParams | Type=${layoutParams.type}, Flags=0x${Integer.toHexString(layoutParams.flags)}, Gravity=${layoutParams.gravity}, Y=${layoutParams.y}"
        )

        @SuppressLint("ClickableViewAccessibility")
        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)

            addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    val loc = IntArray(2)
                    v.getLocationOnScreen(loc)
                    AppDiagnostics.log(
                        "OverlayDiag",
                        "View ATTACHED to window at ${System.currentTimeMillis()} ms | Loc=(${loc[0]}, ${loc[1]}), Size=(${v.width}x${v.height}), Visible=${v.visibility}, Shown=${v.isShown}, Enabled=${v.isEnabled}"
                    )
                }

                override fun onViewDetachedFromWindow(v: View) {
                    AppDiagnostics.log("OverlayDiag", "View DETACHED from window at ${System.currentTimeMillis()} ms")
                }
            })

            setOnTouchListener { v, event ->
                val actionStr = when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> "ACTION_DOWN"
                    MotionEvent.ACTION_MOVE -> "ACTION_MOVE"
                    MotionEvent.ACTION_UP -> "ACTION_UP"
                    MotionEvent.ACTION_CANCEL -> "ACTION_CANCEL"
                    MotionEvent.ACTION_OUTSIDE -> "ACTION_OUTSIDE"
                    else -> "ACTION_${event.actionMasked}"
                }
                val loc = IntArray(2)
                v.getLocationOnScreen(loc)
                AppDiagnostics.log(
                    "TouchDiag",
                    "Raw View.onTouch [$actionStr] at ${System.currentTimeMillis()} ms | local=(${event.x.toInt()}, ${event.y.toInt()}), raw=(${event.rawX.toInt()}, ${event.rawY.toInt()}), viewLoc=(${loc[0]}, ${loc[1]}), viewSize=(${v.width}x${v.height}), isShown=${v.isShown}"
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
            Log.d("MementoOverlay", "Overlay window attached")
        } catch (e: Exception) {
            Log.e("MementoOverlay", "Failed to attach overlay window", e)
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
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
            activeView = null
        }
        lifecycleOwner?.destroy()
        lifecycleOwner = null
    }
}
