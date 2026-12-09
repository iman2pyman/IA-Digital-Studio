package com.iadigital.studio

import android.graphics.Bitmap

/**
 * Applies the non-destructive photo mask to the rendered export bitmap.
 * The editor's source bitmap is never modified; this function receives the
 * export-owned bitmap after all tone and annotation operations.
 */
internal object PhotoMaskBitmapRenderer {
    fun apply(bitmap: Bitmap, mask: PhotoLayerMask, flattenToWhite: Boolean = false) {
        if (!mask.enabled || mask.strokes.isEmpty() || bitmap.isRecycled) return
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val aspectRatio = width.toFloat() / height.toFloat()
        for (y in 0 until height) {
            val normalizedY = (y + 0.5f) / height
            val row = y * width
            for (x in 0 until width) {
                val index = row + x
                val color = pixels[index]
                val visibility = PhotoMaskOperations.visibilityAt(
                    mask,
                    (x + 0.5f) / width,
                    normalizedY,
                    aspectRatio
                )
                val oldAlpha = android.graphics.Color.alpha(color) / 255f
                val alpha = (oldAlpha * visibility).coerceIn(0f, 1f)
                if (flattenToWhite) {
                    val inverse = 1f - alpha
                    val red = (android.graphics.Color.red(color) * alpha + 255f * inverse).toInt()
                    val green = (android.graphics.Color.green(color) * alpha + 255f * inverse).toInt()
                    val blue = (android.graphics.Color.blue(color) * alpha + 255f * inverse).toInt()
                    pixels[index] = android.graphics.Color.rgb(red, green, blue)
                } else {
                    pixels[index] = android.graphics.Color.argb(
                        (alpha * 255f).toInt(),
                        android.graphics.Color.red(color),
                        android.graphics.Color.green(color),
                        android.graphics.Color.blue(color)
                    )
                }
            }
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }
}
