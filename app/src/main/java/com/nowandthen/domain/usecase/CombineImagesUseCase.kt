package com.nowandthen.domain.usecase

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import com.nowandthen.data.model.DrawnRect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class CombineImagesUseCase @Inject constructor() {

    suspend operator fun invoke(
        baseBitmap: Bitmap,
        overlayBitmap: Bitmap,
        drawnRects: List<DrawnRect>,
        overlayAlpha: Float,
        overlayRotation: Float,
        canvasWidth: Int,
        canvasHeight: Int
    ): Bitmap = withContext(Dispatchers.Default) {
        val width = baseBitmap.width
        val height = baseBitmap.height

        // Create the result bitmap starting from the base
        val result = baseBitmap.copy(Bitmap.Config.ARGB_8888, true)

        // Scale overlay to match base dimensions
        val scaledOverlay = Bitmap.createScaledBitmap(overlayBitmap, width, height, true)

        // Apply rotation to overlay if needed
        val transformedOverlay = if (overlayRotation != 0f) {
            val matrix = Matrix().apply {
                postRotate(overlayRotation, scaledOverlay.width / 2f, scaledOverlay.height / 2f)
            }
            Bitmap.createBitmap(
                scaledOverlay, 0, 0,
                scaledOverlay.width, scaledOverlay.height,
                matrix, true
            )
        } else {
            scaledOverlay
        }

        // Create mask bitmap from drawn rectangles
        val mask = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val maskCanvas = Canvas(mask)
        val maskPaint = Paint().apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        }

        // Scale rectangles from canvas coordinates to bitmap coordinates
        val scaleX = width.toFloat() / canvasWidth
        val scaleY = height.toFloat() / canvasHeight

        for (drawnRect in drawnRects) {
            val scaledRect = RectF(
                drawnRect.rect.left * scaleX,
                drawnRect.rect.top * scaleY,
                drawnRect.rect.right * scaleX,
                drawnRect.rect.bottom * scaleY
            )
            maskCanvas.drawRect(scaledRect, maskPaint)
        }

        // Offset for rotated overlay that may be larger than original
        val offsetX = (transformedOverlay.width - width) / 2
        val offsetY = (transformedOverlay.height - height) / 2

        // Pixel-by-pixel blend: where mask is non-transparent, use overlay pixel
        for (x in 0 until width) {
            for (y in 0 until height) {
                val maskPixel = mask.getPixel(x, y)
                if (maskPixel != 0) {
                    val overlayX = x + offsetX
                    val overlayY = y + offsetY
                    if (overlayX in 0 until transformedOverlay.width &&
                        overlayY in 0 until transformedOverlay.height
                    ) {
                        val overlayPixel = transformedOverlay.getPixel(overlayX, overlayY)
                        // Blend with alpha
                        val blended = blendPixel(
                            result.getPixel(x, y),
                            overlayPixel,
                            overlayAlpha
                        )
                        result.setPixel(x, y, blended)
                    }
                }
            }
        }

        // Clean up intermediate bitmaps
        if (transformedOverlay !== scaledOverlay) transformedOverlay.recycle()
        if (scaledOverlay !== overlayBitmap) scaledOverlay.recycle()
        mask.recycle()

        result
    }

    private fun blendPixel(base: Int, overlay: Int, alpha: Float): Int {
        val oa = ((overlay shr 24) and 0xFF) * alpha / 255f
        val or = (overlay shr 16) and 0xFF
        val og = (overlay shr 8) and 0xFF
        val ob = overlay and 0xFF

        val ba = ((base shr 24) and 0xFF) / 255f
        val br = (base shr 16) and 0xFF
        val bg = (base shr 8) and 0xFF
        val bb = base and 0xFF

        val outA = oa + ba * (1 - oa)
        if (outA == 0f) return 0

        val outR = ((or * oa + br * ba * (1 - oa)) / outA).toInt().coerceIn(0, 255)
        val outG = ((og * oa + bg * ba * (1 - oa)) / outA).toInt().coerceIn(0, 255)
        val outB = ((ob * oa + bb * ba * (1 - oa)) / outA).toInt().coerceIn(0, 255)
        val outAi = (outA * 255).toInt().coerceIn(0, 255)

        return (outAi shl 24) or (outR shl 16) or (outG shl 8) or outB
    }
}
