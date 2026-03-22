package com.nowandthen.ui.components

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.nowandthen.data.model.DrawnRect

@Composable
fun DrawingCanvas(
    drawnRects: List<DrawnRect>,
    isDrawMode: Boolean,
    onRectDrawn: (RectF) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }

    Canvas(
        modifier = modifier
            .pointerInput(isDrawMode) {
                if (!isDrawMode) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        dragStart = offset
                        dragCurrent = offset
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        dragCurrent = change.position
                    },
                    onDragEnd = {
                        val start = dragStart
                        val current = dragCurrent
                        if (start != null && current != null) {
                            val left = minOf(start.x, current.x)
                            val top = minOf(start.y, current.y)
                            val right = maxOf(start.x, current.x)
                            val bottom = maxOf(start.y, current.y)
                            if (right - left > 5f && bottom - top > 5f) {
                                onRectDrawn(RectF(left, top, right, bottom))
                            }
                        }
                        dragStart = null
                        dragCurrent = null
                    },
                    onDragCancel = {
                        dragStart = null
                        dragCurrent = null
                    }
                )
            }
    ) {
        // Draw committed rectangles
        for (drawnRect in drawnRects) {
            val rect = drawnRect.rect
            // Filled with semi-transparent blue
            drawRect(
                color = Color(0x440D47A1),
                topLeft = Offset(rect.left, rect.top),
                size = Size(rect.width(), rect.height())
            )
            // Border
            drawRect(
                color = Color(0xFF1565C0),
                topLeft = Offset(rect.left, rect.top),
                size = Size(rect.width(), rect.height()),
                style = Stroke(width = 2f)
            )
        }

        // Draw current drag rectangle
        val start = dragStart
        val current = dragCurrent
        if (start != null && current != null) {
            val left = minOf(start.x, current.x)
            val top = minOf(start.y, current.y)
            val right = maxOf(start.x, current.x)
            val bottom = maxOf(start.y, current.y)
            drawRect(
                color = Color(0x440D47A1),
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top)
            )
            drawRect(
                color = Color(0xFF1565C0),
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top),
                style = Stroke(width = 2f)
            )
        }
    }
}
