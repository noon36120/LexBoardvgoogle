package com.example.ime

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

enum class BubbleVoiceVisualState {
  IDLE,
  LISTENING,
  PROCESSING,
}

/**
 * Manages the user-activated "minimize keyboard to floating circular bubble" state.
 * - Short tap on the bubble: starts/stops voice dictation directly (auto-inserts text into active field).
 * - Long press (~550 ms) on the bubble: restores the full LexBoard keyboard.
 * - Drag on the bubble: moves it anywhere on screen.
 */
object KeyboardBubbleController {

  private const val LONG_PRESS_TIMEOUT_MS = 550L

  private val mainHandler = Handler(Looper.getMainLooper())
  private val _isMinimized = MutableStateFlow(false)
  val isMinimized: StateFlow<Boolean> = _isMinimized.asStateFlow()

  private var bubbleView: ImageView? = null
  private var bubbleBg: GradientDrawable? = null
  private var bubbleParams: WindowManager.LayoutParams? = null
  private var lastX: Int = 24
  private var lastY: Int = 360
  private var currentStrokePx: Int = 4
  private var currentVisualState: BubbleVoiceVisualState = BubbleVoiceVisualState.IDLE
  private var appContextRef: Context? = null

  /** Registered by LexBoardImeService while alive to pop the keyboard back up on long press. */
  var onRestoreRequested: (() -> Unit)? = null

  /** Registered by LexBoardImeService while alive to start/stop dictation on short tap. */
  var onDictationToggleRequested: (() -> Unit)? = null

  fun canDrawOverlays(context: Context): Boolean =
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Settings.canDrawOverlays(context)
      } else {
        true
      }
    }.getOrDefault(false)

  fun openOverlayPermissionSettings(context: Context): Boolean =
    runCatching {
      val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    }.getOrDefault(false)

  /**
   * Hides the keyboard and shows the draggable floating circular bubble.
   * Returns false if SYSTEM_ALERT_WINDOW permission has not been granted yet.
   */
  fun minimize(context: Context, onHideIme: (() -> Unit)? = null): Boolean {
    if (!canDrawOverlays(context)) return false
    val appContext = context.applicationContext
    appContextRef = appContext
    _isMinimized.value = true
    onHideIme?.invoke()
    mainHandler.post { showBubbleInternal(appContext) }
    return true
  }

  /** Removes the floating bubble and re-enables normal keyboard popup on text fields. */
  fun restore(context: Context) {
    val appContext = context.applicationContext
    _isMinimized.value = false
    currentVisualState = BubbleVoiceVisualState.IDLE
    mainHandler.post {
      removeBubbleInternal(appContext)
      onRestoreRequested?.invoke()
    }
  }

  /** Updates the bubble border/icon to reflect idle, listening (red stop), or Whisper processing (amber). */
  fun updateVisualState(state: BubbleVoiceVisualState) {
    currentVisualState = state
    mainHandler.post { applyVisualState() }
  }

  private fun applyVisualState() {
    val view = bubbleView ?: return
    val bg = bubbleBg ?: return
    val ctx = appContextRef ?: view.context
    when (currentVisualState) {
      BubbleVoiceVisualState.IDLE -> {
        bg.setColor(Color.parseColor("#E617191E"))
        bg.setStroke(currentStrokePx, Color.parseColor("#FF4A90E2"))
        view.setImageDrawable(ContextCompat.getDrawable(ctx, R.drawable.ic_bubble_mic))
        view.contentDescription = "Dicter avec LexBoard (appui long pour réafficher le clavier)"
      }
      BubbleVoiceVisualState.LISTENING -> {
        bg.setColor(Color.parseColor("#EE3D1A1E"))
        bg.setStroke(currentStrokePx, Color.parseColor("#FFEF4444"))
        view.setImageDrawable(ContextCompat.getDrawable(ctx, R.drawable.ic_bubble_stop))
        view.contentDescription = "Arrêter la dictée et transcrire"
      }
      BubbleVoiceVisualState.PROCESSING -> {
        bg.setColor(Color.parseColor("#EE242B3D"))
        bg.setStroke(currentStrokePx, Color.parseColor("#FFF59E0B"))
        view.setImageDrawable(ContextCompat.getDrawable(ctx, R.drawable.ic_bubble_mic))
        view.contentDescription = "Transcription vocale en cours"
      }
    }
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun showBubbleInternal(appContext: Context) {
    if (bubbleView != null) {
      applyVisualState()
      return
    }
    val windowManager = runCatching {
      appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }.getOrNull() ?: return

    val density = appContext.resources.displayMetrics.density
    val sizePx = (56f * density).toInt()
    val iconPadPx = (14f * density).toInt()
    currentStrokePx = (2.5f * density).toInt().coerceAtLeast(2)
    val touchSlopPx = (10f * density)

    val bg = GradientDrawable().apply {
      shape = GradientDrawable.OVAL
      setColor(Color.parseColor("#E617191E"))
      setStroke(currentStrokePx, Color.parseColor("#FF4A90E2"))
    }

    val bubble = ImageView(appContext).apply {
      background = bg
      setImageDrawable(ContextCompat.getDrawable(appContext, R.drawable.ic_bubble_mic))
      setPadding(iconPadPx, iconPadPx, iconPadPx, iconPadPx)
      elevation = 10f * density
      contentDescription = "Dicter avec LexBoard (appui long pour réafficher le clavier)"
    }

    val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
      @Suppress("DEPRECATION")
      WindowManager.LayoutParams.TYPE_PHONE
    }

    val params = WindowManager.LayoutParams(
      sizePx,
      sizePx,
      windowType,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.TOP or Gravity.END
      x = lastX
      y = lastY
    }

    var startRawX = 0f
    var startRawY = 0f
    var startX = 0
    var startY = 0
    var moved = false
    var longPressTriggered = false

    val longPressRunnable = Runnable {
      if (!moved) {
        longPressTriggered = true
        runCatching { bubble.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
        restore(appContext)
      }
    }

    bubble.setOnTouchListener { _, event ->
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          startRawX = event.rawX
          startRawY = event.rawY
          startX = params.x
          startY = params.y
          moved = false
          longPressTriggered = false
          mainHandler.postDelayed(longPressRunnable, LONG_PRESS_TIMEOUT_MS)
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (startRawX - event.rawX) // Gravity.END inverts horizontal delta
          val dy = (event.rawY - startRawY)
          if (abs(dx) > touchSlopPx || abs(dy) > touchSlopPx) {
            moved = true
            mainHandler.removeCallbacks(longPressRunnable)
          }
          val metrics = appContext.resources.displayMetrics
          params.x = (startX + dx.toInt()).coerceIn(0, (metrics.widthPixels - sizePx).coerceAtLeast(0))
          params.y = (startY + dy.toInt()).coerceIn(0, (metrics.heightPixels - sizePx).coerceAtLeast(0))
          lastX = params.x
          lastY = params.y
          runCatching { windowManager.updateViewLayout(bubble, params) }
          true
        }
        MotionEvent.ACTION_UP -> {
          mainHandler.removeCallbacks(longPressRunnable)
          if (!moved && !longPressTriggered) {
            runCatching { bubble.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
            val dictationAction = onDictationToggleRequested
            if (dictationAction != null) {
              dictationAction.invoke()
            } else {
              // Fallback if IME service is not attached yet
              restore(appContext)
            }
          }
          true
        }
        MotionEvent.ACTION_CANCEL -> {
          mainHandler.removeCallbacks(longPressRunnable)
          true
        }
        else -> false
      }
    }

    val added = runCatching {
      windowManager.addView(bubble, params)
    }.isSuccess
    if (added) {
      bubbleView = bubble
      bubbleBg = bg
      bubbleParams = params
      applyVisualState()
    } else {
      _isMinimized.value = false
    }
  }

  private fun removeBubbleInternal(appContext: Context) {
    val view = bubbleView ?: return
    val windowManager = runCatching {
      appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }.getOrNull()
    if (windowManager != null) {
      runCatching { windowManager.removeView(view) }
    }
    bubbleView = null
    bubbleBg = null
    bubbleParams = null
  }
}
