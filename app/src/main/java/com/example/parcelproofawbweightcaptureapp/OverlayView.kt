package com.example.parcelproofawbweightcaptureapp

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.camera.core.ImageProxy

class OverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs) {

    private var boundingBox: Rect? = null
    private var imageProxy: ImageProxy? = null

    private val paint = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.STROKE
        strokeWidth = 8.0f
    }

    fun update(box: Rect?, imageProxy: ImageProxy?) {
        this.boundingBox = box
        this.imageProxy = imageProxy
        invalidate() // Request a redraw
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val currentBox = boundingBox
        val currentProxy = imageProxy

        if (currentBox != null && currentProxy != null) {
            // Correctly scale the coordinates from the image to the view
            val scaleX = width.toFloat() / currentProxy.height.toFloat()
            val scaleY = height.toFloat() / currentProxy.width.toFloat()

            // The coordinates are for a rotated image, so we need to transform them
            val mappedBox = RectF().apply {
                left = currentBox.left * scaleX
                top = currentBox.top * scaleY
                right = currentBox.right * scaleX
                bottom = currentBox.bottom * scaleY
            }

            canvas.drawRect(mappedBox, paint)
        }
    }
}