package com.iadigital.studio

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode

/**
 * Applies the non-destructive photo mask to the rendered export bitmap.
 * Stroke compositing is rasterized by Canvas, avoiding a per-pixel scan of
 * every path segment on large photos.
 */
internal object PhotoMaskBitmapRenderer {
    fun apply(bitmap: Bitmap, mask: PhotoLayerMask, flattenToWhite: Boolean = false) {
        if (!mask.enabled || mask.strokes.isEmpty() || bitmap.isRecycled) return
        val width = bitmap.width
        val height = bitmap.height
        val pixelCount = width.toLong() * height.toLong()
        if (width <= 0 || height <= 0 || pixelCount > Int.MAX_VALUE) return

        val maskBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(maskBitmap)
            canvas.drawColor(android.graphics.Color.WHITE)
            val brushWidth = minOf(width, height).toFloat()
            mask.strokes.take(PhotoMaskOperations.MAX_STROKES).forEach { stroke ->
                if (!stroke.visible || stroke.points.size < 2 || stroke.points.size % 2 != 0) return@forEach
                val radius = stroke.radius.takeIf { it.isFinite() }?.coerceIn(0.001f, 0.25f) ?: 0.018f
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    alpha = (stroke.opacity.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 1f)
                        .let { (it * 255f).toInt() }
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = (radius * 2f * brushWidth).coerceAtLeast(1f)
                    xfermode = when (stroke.mode) {
                        PhotoMaskStroke.HIDE -> PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                        PhotoMaskStroke.REVEAL -> PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                        else -> null
                    }
                }
                if (stroke.mode != PhotoMaskStroke.HIDE && stroke.mode != PhotoMaskStroke.REVEAL) return@forEach
                val path = Path()
                path.moveTo(stroke.points[0].coerceIn(0f, 1f) * width, stroke.points[1].coerceIn(0f, 1f) * height)
                var index = 2
                while (index + 1 < stroke.points.size) {
                    path.lineTo(
                        stroke.points[index].coerceIn(0f, 1f) * width,
                        stroke.points[index + 1].coerceIn(0f, 1f) * height
                    )
                    index += 2
                }
                if (stroke.points.size == 2) {
                    canvas.drawCircle(
                        stroke.points[0].coerceIn(0f, 1f) * width,
                        stroke.points[1].coerceIn(0f, 1f) * height,
                        paint.strokeWidth / 2f,
                        Paint(paint).apply { style = Paint.Style.FILL }
                    )
                } else {
                    canvas.drawPath(path, paint)
                }
                paint.xfermode = null
            }

            val pixels = IntArray(pixelCount.toInt())
            val maskPixels = IntArray(pixelCount.toInt())
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            maskBitmap.getPixels(maskPixels, 0, width, 0, 0, width, height)
            val strength = mask.opacity.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 1f
            for (index in pixels.indices) {
                val original = pixels[index]
                val alpha = android.graphics.Color.alpha(original) / 255f
                var visibility = android.graphics.Color.alpha(maskPixels[index]) / 255f
                if (mask.inverted) visibility = 1f - visibility
                visibility = (1f - (1f - visibility) * strength).coerceIn(0f, 1f)
                val outputAlpha = (alpha * visibility).coerceIn(0f, 1f)
                if (flattenToWhite) {
                    val inverse = 1f - outputAlpha
                    pixels[index] = android.graphics.Color.rgb(
                        (android.graphics.Color.red(original) * outputAlpha + 255f * inverse).toInt(),
                        (android.graphics.Color.green(original) * outputAlpha + 255f * inverse).toInt(),
                        (android.graphics.Color.blue(original) * outputAlpha + 255f * inverse).toInt()
                    )
                } else {
                    pixels[index] = android.graphics.Color.argb(
                        (outputAlpha * 255f).toInt(),
                        android.graphics.Color.red(original),
                        android.graphics.Color.green(original),
                        android.graphics.Color.blue(original)
                    )
                }
            }
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        } finally {
            maskBitmap.recycle()
        }
    }
}
