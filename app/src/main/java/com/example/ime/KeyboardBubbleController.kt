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

/**
 * Manages the user-activated "minimize keyboard to floating circular bubble" state.
 * When minimized, LexBoardImeService returns false from onEvaluateInputViewShown()
 * so tapping text fields never pops the keyboard back up until the user taps the bubble.
 */
object KeyboardBubbleController {

  private val mainHandler = Handler(Looper.getMainLooper())
  private val _isMinimized = MutableStateFlow(false)
  val isMinimized: StateFlow<Boolean> = _isMinimized.asStateFlow()

  private var bubbleView: View? = null
  private var bubbleParams: WindowManager.LayoutParams? = null
  private var lastX: Int = 24
  private var lastY: Int = 360

  /** Registered by LexBoardImeService while alive to pop the keyboard back up immediately on tap. */
  var onRestoreRequested: (() -> Unit)? = null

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
    _isMinimized.value = true
    onHideIme?.invoke()
    mainHandler.post { showBubbleInternal(appContext) }
    return true
  }

  /** Removes the floating bubble and re-enables normal keyboard popup on text fields. */
  fun restore(context: Context) {
    val appContext = context.applicationContext
    _isMinimized.value = false
    mainHandler.post {
      removeBubbleInternal(appContext)
      onRestoreRequested?.invoke()
    }
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun showBubbleInternal(appContext: Context) {
    if (bubbleView != null) return
    val windowManager = runCatching {
      appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }.getOrNull() ?: return

    val density = appContext.resources.displayMetrics.density
    val sizePx = (56f * density).toInt()
    val iconPadPx = (14f * density).toInt()
    val strokePx = (2f * density).toInt().coerceAtLeast(2)
    val touchSlopPx = (10f * density)

    val bg = GradientDrawable().apply {
      shape = GradientDrawable.OVAL
      setColor(Color.parseColor("#E617191E"))
      setStroke(strokePx, Color.parseColor("#FF4A90E2"))
    }

    val bubble = ImageView(appContext).apply {
      background = bg
      setImageDrawable(ContextCompat.getDrawable(appContext, R.drawable.ic_bubble_keyboard))
      setPadding(iconPadPx, iconPadPx, iconPadPx, iconPadPx)
      elevation = 10f * density
      contentDescription = "Réactiver le clavier LexBoard"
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

    bubble.setOnTouchListener { _, event ->
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          startRawX = event.rawX
          startRawY = event.rawY
          startX = params.x
          startY = params.y
          moved = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (startRawX - event.rawX) // Gravity.END inverts horizontal delta
          val dy = (event.rawY - startRawY)
          if (abs(dx) > touchSlopPx || abs(dy) > touchSlopPx) {
            moved = true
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
          if (!moved) {
            restore(appContext)
          }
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
      bubbleParams = params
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
    bubbleParams = null
  }
}
