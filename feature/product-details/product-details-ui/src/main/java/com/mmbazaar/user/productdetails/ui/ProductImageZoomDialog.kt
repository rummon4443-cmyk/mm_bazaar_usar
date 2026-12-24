package com.mmbazaar.user.productdetails.ui

import android.content.Context
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import coil.load
import kotlin.math.abs

/** Full-screen product gallery with swipe, pinch and double-tap zoom. */
object ProductImageZoomDialog {
    fun show(context: Context, url: String, gallery: List<String>) {
        if (url.isBlank()) return
        val urls = gallery.filter(String::isNotBlank).distinct().ifEmpty { listOf(url) }
        var index = urls.indexOf(url).coerceAtLeast(0)
        val density = context.resources.displayMetrics.density
        val matrix = android.graphics.Matrix()
        val image = ImageView(context).apply {
            scaleType = ImageView.ScaleType.MATRIX
            setBackgroundColor(android.graphics.Color.BLACK)
            contentDescription = "বড় করে পণ্যের ছবি দেখুন"
            load(urls[index]) { crossfade(true) }
            imageMatrix = matrix
        }
        val counter = TextView(context).apply {
            setTextColor(android.graphics.Color.WHITE)
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding((12 * density).toInt(), (8 * density).toInt(), (12 * density).toInt(), (8 * density).toInt())
            setBackgroundColor(0x66000000)
        }
        val close = TextView(context).apply {
            text = "✕"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.WHITE)
            contentDescription = "ছবি বন্ধ করুন"
            setBackgroundColor(0x66000000)
        }
        val frame = FrameLayout(context).apply { setBackgroundColor(android.graphics.Color.BLACK) }
        frame.addView(image, FrameLayout.LayoutParams(-1, -1))
        frame.addView(counter, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            topMargin = (18 * density).toInt()
        })
        frame.addView(close, FrameLayout.LayoutParams((48 * density).toInt(), (48 * density).toInt(), Gravity.TOP or Gravity.END).apply {
            topMargin = (12 * density).toInt()
            marginEnd = (12 * density).toInt()
        })
        var scale = 1f
        fun fitImage() {
            val drawable = image.drawable ?: return
            val width = image.width.toFloat()
            val height = image.height.toFloat()
            if (width <= 0f || height <= 0f || drawable.intrinsicWidth <= 0 || drawable.intrinsicHeight <= 0) return
            val fit = minOf(width / drawable.intrinsicWidth, height / drawable.intrinsicHeight)
            matrix.reset()
            matrix.setScale(fit, fit)
            matrix.postTranslate((width - drawable.intrinsicWidth * fit) / 2f, (height - drawable.intrinsicHeight * fit) / 2f)
            image.imageMatrix = matrix
            scale = 1f
            image.invalidate()
        }
        fun showIndex() {
            image.load(urls[index]) {
                crossfade(true)
                listener(onSuccess = { _, _ -> image.post { fitImage() } })
            }
            counter.text = "${index + 1} / ${urls.size}"
            counter.visibility = if (urls.size > 1) View.VISIBLE else View.GONE
        }
        val dialog = AlertDialog.Builder(context).setView(frame).create()
        close.setOnClickListener { dialog.dismiss() }
        var downX = 0f
        var lastX = 0f
        var lastY = 0f
        var previousTap = 0L
        val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val next = (scale * detector.scaleFactor).coerceIn(1f, 5f)
                matrix.postScale(next / scale, next / scale, detector.focusX, detector.focusY)
                scale = next
                image.imageMatrix = matrix
                return true
            }
        })
        image.setOnTouchListener { _, event ->
            scaleDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    lastX = event.x
                    lastY = event.y
                    true
                }
                MotionEvent.ACTION_POINTER_DOWN -> true
                MotionEvent.ACTION_MOVE -> {
                    if (!scaleDetector.isInProgress && scale > 1.01f && event.pointerCount == 1) {
                        matrix.postTranslate(event.x - lastX, event.y - lastY)
                        image.imageMatrix = matrix
                    }
                    lastX = event.x
                    lastY = event.y
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (now - previousTap < 320L) {
                        if (scale > 1.01f) {
                            fitImage()
                        } else {
                            scale = 2.5f
                            matrix.postScale(2.5f, 2.5f, event.x, event.y)
                            image.imageMatrix = matrix
                        }
                        previousTap = 0L
                    } else {
                        previousTap = now
                        val dx = event.x - downX
                        if (scale <= 1.01f && urls.size > 1 && abs(dx) > 70f) {
                            index = (index + (if (dx < 0) 1 else -1) + urls.size) % urls.size
                            showIndex()
                        }
                    }
                    true
                }
                else -> true
            }
        }
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.black)
            setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
            decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                )
        }
        showIndex()
    }
}
