package com.focusbattle.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.focusbattle.app.MainActivity

/**
 * Displays a crisp system-level floating banner over other apps when the user leaves
 * FocusBattle during Strict Mode (requires user-granted SYSTEM_ALERT_WINDOW permission).
 */
class StrictOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HIDE) {
            removeOverlay()
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val clubColor = intent?.getIntExtra(EXTRA_COLOR, Color.parseColor("#C8102E"))
            ?: Color.parseColor("#C8102E")

        if (overlayView == null) {
            showOverlay(clubColor)
        }
        return START_NOT_STICKY
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    private fun showOverlay(clubColor: Int) {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable().apply {
                setColor(clubColor)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(2), Color.WHITE)
            }
        }

        val title = TextView(this).apply {
            text = "You left FocusBattle!"
            setTextColor(Color.WHITE)
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Strict Mode is active.\nReturn to give up the session."
            setTextColor(Color.parseColor("#EEFFFFFF"))
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(12))
        }

        val backBtn = Button(this).apply {
            text = "Back to FocusBattle"
            setTextColor(clubColor)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(18), dp(8), dp(18), dp(8))
            setOnClickListener {
                val launch = Intent(this@StrictOverlayService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(launch)
                removeOverlay()
                stopSelf()
            }
        }

        card.addView(title)
        card.addView(subtitle)
        card.addView(backBtn)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(48)
        }

        overlayView = card
        runCatching { wm.addView(card, params) }
    }

    private fun removeOverlay() {
        overlayView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        overlayView = null
    }

    override fun onDestroy() {
        removeOverlay()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SHOW = "com.focusbattle.app.action.SHOW_OVERLAY"
        const val ACTION_HIDE = "com.focusbattle.app.action.HIDE_OVERLAY"
        const val EXTRA_COLOR = "extra_club_color"

        fun show(context: Context, clubColor: Int) {
            if (!Settings.canDrawOverlays(context)) return
            val i = Intent(context, StrictOverlayService::class.java).apply {
                action = ACTION_SHOW
                putExtra(EXTRA_COLOR, clubColor)
            }
            runCatching { context.startService(i) }
        }

        fun hide(context: Context) {
            val i = Intent(context, StrictOverlayService::class.java).apply {
                action = ACTION_HIDE
            }
            runCatching { context.startService(i) }
        }
    }
}
