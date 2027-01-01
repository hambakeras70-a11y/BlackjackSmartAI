package com.example.blackjacksmartai

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.max

class FloatingOverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var root: LinearLayout
    private lateinit var info: TextView
    private lateinit var params: WindowManager.LayoutParams
    private var startX = 0
    private var startY = 0
    private var touchX = 0f
    private var touchY = 0f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 10, 14, 10)
            setBackgroundColor(Color.argb(220, 12, 22, 18))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "♠ BLACKJACK AI"
            setTextColor(Color.WHITE)
            textSize = 14f
        }
        val smaller = Button(this).apply {
            text = "−"
            contentDescription = "Perkecil jendela"
            setOnClickListener { resize(-40) }
        }
        val larger = Button(this).apply {
            text = "+"
            contentDescription = "Perbesar jendela"
            setOnClickListener { resize(40) }
        }
        val close = Button(this).apply {
            text = "×"
            contentDescription = "Tutup jendela mengambang"
            setOnClickListener { stopSelf() }
        }
        val stop = Button(this).apply {
            text = "STOP"
            setOnClickListener {
                stopService(Intent(this@FloatingOverlayService, CardCaptureService::class.java))
                stopSelf()
            }
        }
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(smaller)
        header.addView(larger)
        header.addView(close)
        header.addView(stop)
        root.addView(header)

        info = TextView(this).apply {
            text = "Geser judul untuk memindahkan. Gunakan +/− atau tarik pegangan ↘ untuk mengubah ukuran. X menutup jendela; buka lagi dari aplikasi."
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(4, 8, 4, 8)
        }
        root.addView(info)

        val alphaLabel = TextView(this).apply {
            text = "Transparansi"
            setTextColor(Color.LTGRAY)
        }
        root.addView(alphaLabel)
        root.addView(SeekBar(this).apply {
            max = 90
            progress = 15
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    root.alpha = 1f - progress / 100f
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })

        val resizeHandle = TextView(this).apply {
            text = "        ↘"
            textSize = 22f
            gravity = Gravity.END
            setTextColor(Color.WHITE)
            setPadding(8, 0, 4, 0)
        }
        root.addView(resizeHandle, LinearLayout.LayoutParams(-1, -2))

        params = WindowManager.LayoutParams(
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            width = 310
            height = WindowManager.LayoutParams.WRAP_CONTENT
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 140
        }

        title.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()
                    if (root.isAttachedToWindow) wm.updateViewLayout(root, params)
                    true
                }
                else -> true
            }
        }

        resizeHandle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.width
                    startY = if (params.height == WindowManager.LayoutParams.WRAP_CONTENT) root.height else params.height
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.width = max(220, startX + (event.rawX - touchX).toInt())
                    params.height = max(130, startY + (event.rawY - touchY).toInt())
                    if (root.isAttachedToWindow) wm.updateViewLayout(root, params)
                    true
                }
                else -> true
            }
        }
        wm.addView(root, params)
    }

    private fun resize(delta: Int) {
        params.width = max(220, params.width + delta)
        if (root.isAttachedToWindow) wm.updateViewLayout(root, params)
    }

    fun showScan(text: String) {
        if (::info.isInitialized) info.text = text
    }

    override fun onDestroy() {
        if (::root.isInitialized && root.isAttachedToWindow) wm.removeView(root)
        instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile var instance: FloatingOverlayService? = null
    }
}
